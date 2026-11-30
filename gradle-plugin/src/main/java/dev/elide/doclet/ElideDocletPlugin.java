package dev.elide.doclet;

import dev.elide.apidocs.model.Api;
import dev.elide.apidocs.render.Themes;
import java.io.File;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.component.ModuleComponentIdentifier;
import org.gradle.api.initialization.dsl.ScriptHandler;
import org.gradle.api.tasks.javadoc.Javadoc;
import org.gradle.external.javadoc.StandardJavadocDocletOptions;
import org.gradle.util.GradleVersion;

/** Applies the shared doclet to existing and future Javadoc tasks. */
public final class ElideDocletPlugin implements Plugin<Project> {

  @Override
  public void apply(Project project) {
    var jar = docletJar(project);
    project
        .getTasks()
        .withType(Javadoc.class)
        .configureEach(task -> {
          var options = (StandardJavadocDocletOptions) task.getOptions();
          options.setDoclet("dev.elide.doclet.ElideDoclet");
          options.addStringOption("-module-name", project.getName());
          if (!"unspecified".equals(project.getVersion().toString())) {
            options.addStringOption("-module-version", project.getVersion().toString());
          }
          var theme = project.getProviders().gradleProperty("elideDoclet.theme");
          if (theme.isPresent()) {
            var file = project.file(theme.get());
            if (!file.exists() && Themes.isBuiltIn(theme.get())) {
              // A built-in theme travels in the doclet jar, which is already an input.
              options.addStringOption("-theme", theme.get());
            } else {
              options.addStringOption("-theme", file.getAbsolutePath());
              task.getInputs().file(file);
            }
          }
          var standalone = project.getProviders().gradleProperty("elideDoclet.standalone");
          if (standalone.isPresent() && Boolean.parseBoolean(standalone.get())) {
            options.addBooleanOption("-standalone", true);
          }
          var precompress = project.getProviders().gradleProperty("elideDoclet.precompress");
          if (precompress.isPresent() && Boolean.parseBoolean(precompress.get())) {
            options.addBooleanOption("-precompress", true);
          }
          var guides = project.getProviders().gradleProperty("elideDoclet.guides");
          if (guides.isPresent()) {
            var dir = project.file(guides.get());
            options.addStringOption("-guides", dir.getAbsolutePath());
            task.getInputs().dir(dir);
          }
          var formatter = project.getProviders().gradleProperty("elideDoclet.signatureFormatter");
          if (formatter.isPresent()) {
            String value = formatter.get();
            if (value.contains("/") || value.contains(File.separator)) {
              var executable = project.file(value);
              task.getInputs().file(executable);
              value = executable.getAbsolutePath();
            }
            options.addStringOption("-signature-formatter", value);
          }
          var problems = project.getProviders().gradleProperty("elideDoclet.problems");
          if (problems.isPresent()) {
            options.addStringOption("-problems", problems.get());
          }
          var metadata = configuredFiles(project, "graalvmMetadata");
          if (!metadata.isEmpty()) {
            options
                .addMultilineStringsOption("-graalvm-metadata")
                .setValue(
                    metadata.stream()
                        .map(File::getAbsolutePath)
                        .collect(Collectors.toCollection(ArrayList::new)));
            task.getInputs().files(metadata);
          }
          var artifacts = configuredFiles(project, "jvmArtifacts");
          if (!artifacts.isEmpty()) {
            options
                .addMultilineStringsOption("-jvm-artifact")
                .setValue(
                    artifacts.stream()
                        .map(File::getAbsolutePath)
                        .collect(Collectors.toCollection(ArrayList::new)));
            task.getInputs().files(artifacts);
          }
          var attachments = configuredValues(project, "attachments");
          if (!attachments.isEmpty()) {
            var values =
                attachments.stream()
                    .<List<String>>map(value -> {
                      int separator = value.indexOf('=');
                      if (separator <= 0 || separator == value.length() - 1) {
                        throw new IllegalArgumentException(
                            "Expected elideDoclet.attachments entries as kind=path");
                      }
                      var file = project.file(value.substring(separator + 1).strip());
                      task.getInputs().file(file);
                      return new ArrayList<>(
                          List.of(value.substring(0, separator).strip(), file.getAbsolutePath()));
                    })
                    .collect(Collectors.toCollection(ArrayList::new));
            options.addMultilineMultiValueOption("-attachment").setValue(values);
          }
          var special = project.getProviders().gradleProperty("elideDoclet.specialAnnotations");
          if (special.isPresent()) {
            options
                .addMultilineStringsOption("-special-annotation")
                .setValue(new ArrayList<>(Arrays.asList(special.get().split(","))));
          }
          var all = project.getProviders().gradleProperty("elideDoclet.showAllAnnotations");
          if (all.isPresent() && Boolean.parseBoolean(all.get())) {
            options.addBooleanOption("-show-all-annotations", true);
          }
          // Older Gradle configuration caches cannot restore JDK immutable lists in Javadoc
          // options.
          var docletPath = new ArrayList<>(options.getDocletpath());
          if (!docletPath.contains(jar)) docletPath.add(0, jar);
          options.setDocletpath(docletPath);
          task.getInputs().file(jar);
        });
  }

  private static List<File> configuredFiles(Project project, String key) {
    return configuredValues(project, key).stream()
        .map(project::file)
        .collect(Collectors.toCollection(ArrayList::new));
  }

  private static List<String> configuredValues(Project project, String key) {
    return project
        .getProviders()
        .gradleProperty("elideDoclet." + key)
        .map(value ->
            java.util.Arrays.stream(value.split(","))
                .map(String::strip)
                .filter(entry -> !entry.isEmpty())
                .toList())
        .getOrElse(List.of());
  }

  private static File docletJar(Project project) {
    // Older Gradle versions load an instrumented buildscript JAR. The forked Javadoc VM needs
    // the original artifact, since it has no Gradle runtime.
    if (GradleVersion.current().getBaseVersion().compareTo(GradleVersion.version("8.7")) < 0) {
      for (var owner = project; owner != null; owner = owner.getParent()) {
        var classpath =
            owner
                .getBuildscript()
                .getConfigurations()
                .getByName(ScriptHandler.CLASSPATH_CONFIGURATION);
        var files =
            classpath
                .getIncoming()
                .artifactView(view ->
                    view.componentFilter(id ->
                        id instanceof ModuleComponentIdentifier module
                            && module.getGroup().equals("dev.elide")
                            && module.getModule().equals("elide-doclet")))
                .getFiles();
        if (!files.isEmpty()) return files.getSingleFile();
      }
    }
    try {
      return new File(Api.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException("Cannot locate the Elide doclet", e);
    }
  }
}
