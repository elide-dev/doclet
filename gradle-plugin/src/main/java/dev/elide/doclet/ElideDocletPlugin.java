package dev.elide.doclet;

import dev.elide.apidocs.model.Api;
import dev.elide.apidocs.render.Themes;
import java.io.File;
import java.net.URISyntaxException;
import java.util.List;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.javadoc.Javadoc;
import org.gradle.external.javadoc.StandardJavadocDocletOptions;

/** Applies the shared doclet to existing and future Javadoc tasks. */
public final class ElideDocletPlugin implements Plugin<Project> {

  @Override
  public void apply(Project project) {
    File jar;
    try {
      jar = new File(Api.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException("Cannot locate the Elide doclet", e);
    }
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
                .setValue(metadata.stream().map(File::getAbsolutePath).toList());
            task.getInputs().files(metadata);
          }
          var artifacts = configuredFiles(project, "jvmArtifacts");
          if (!artifacts.isEmpty()) {
            options
                .addMultilineStringsOption("-jvm-artifact")
                .setValue(artifacts.stream().map(File::getAbsolutePath).toList());
            task.getInputs().files(artifacts);
          }
          var attachments = configuredValues(project, "attachments");
          if (!attachments.isEmpty()) {
            var values =
                attachments.stream()
                    .map(value -> {
                      int separator = value.indexOf('=');
                      if (separator <= 0 || separator == value.length() - 1) {
                        throw new IllegalArgumentException(
                            "Expected elideDoclet.attachments entries as kind=path");
                      }
                      var file = project.file(value.substring(separator + 1).strip());
                      task.getInputs().file(file);
                      return List.of(value.substring(0, separator).strip(), file.getAbsolutePath());
                    })
                    .toList();
            options.addMultilineMultiValueOption("-attachment").setValue(values);
          }
          var special = project.getProviders().gradleProperty("elideDoclet.specialAnnotations");
          if (special.isPresent()) {
            options
                .addMultilineStringsOption("-special-annotation")
                .setValue(List.of(special.get().split(",")));
          }
          var all = project.getProviders().gradleProperty("elideDoclet.showAllAnnotations");
          if (all.isPresent() && Boolean.parseBoolean(all.get())) {
            options.addBooleanOption("-show-all-annotations", true);
          }
          task.getOptions().setDocletpath(List.of(jar));
          task.getInputs().file(jar);
        });
  }

  private static List<File> configuredFiles(Project project, String key) {
    return configuredValues(project, key).stream().map(project::file).toList();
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
}
