package dev.elide.doclet;

import static org.twdata.maven.mojoexecutor.MojoExecutor.*;

import dev.elide.apidocs.model.Api;
import dev.elide.apidocs.render.Themes;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.inject.Inject;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.BuildPluginManager;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.project.MavenProject;

/** Runs Maven's Javadoc goal with the doclet from this plugin's class path. */
public final class DocletMojo extends AbstractMojo {
  private File theme;
  private String encoding;
  private boolean standalone;
  private boolean precompress;

  private File guides;
  private List<String> graalvmMetadata = List.of();
  private List<String> jvmArtifacts = List.of();
  private List<String> attachments = List.of();
  private String signatureFormatter;
  private String problems;
  private List<String> specialAnnotations;
  private boolean showAllAnnotations;
  private MavenProject project;
  private MavenSession session;
  private final BuildPluginManager pluginManager;

  @Inject
  public DocletMojo(BuildPluginManager pluginManager) {
    this.pluginManager = pluginManager;
  }

  @Override
  public void execute() throws MojoExecutionException {
    try {
      File jar = new File(Api.class.getProtectionDomain().getCodeSource().getLocation().toURI());
      var arguments =
          new ArrayList<>(
              List.of(
                  "--module-name",
                  project.getArtifactId(),
                  "--module-version",
                  project.getVersion()));
      if (problems != null && !problems.isBlank()) {
        arguments.add("--problems");
        arguments.add(problems.strip());
      }
      if (theme != null && !theme.exists() && Themes.isBuiltIn(theme.getName())) {
        // Maven resolves the parameter as a file below the project; a missing file with a built-in
        // theme's name selects that theme from the doclet jar or the renderer.
        arguments.add("--theme");
        arguments.add(theme.getName());
      } else if (theme != null) {
        arguments.add("--theme");
        arguments.add(quoted(theme.getAbsolutePath()));
        // Maven fingerprints the Javadoc argument file but does not track theme file contents.
        byte[] digest =
            MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(theme.toPath()));
        arguments.add("# Theme SHA-256: " + HexFormat.of().formatHex(digest));
      }
      if (specialAnnotations != null) {
        for (var entry : specialAnnotations) {
          arguments.add("--special-annotation");
          arguments.add(quotedArgument(entry));
        }
      }
      if (showAllAnnotations) arguments.add("--show-all-annotations");
      if (standalone) arguments.add("--standalone");
      if (precompress) arguments.add("--precompress");
      if (guides != null) {
        arguments.add("--guides");
        arguments.add(quoted(guides.getAbsolutePath()));
        var digest = MessageDigest.getInstance("SHA-256");
        try (var files = Files.walk(guides.toPath())) {
          for (var file :
              files
                  .filter(f ->
                      Files.isRegularFile(f, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                          && f.toString().endsWith(".md"))
                  .sorted()
                  .toList()) {
            digest.update(
                guides.toPath().relativize(file).toString().getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            digest.update(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
          }
        }
        arguments.add("# Guides SHA-256: " + HexFormat.of().formatHex(digest.digest()));
      }
      for (String path : graalvmMetadata) {
        addBuildInput(arguments, "--graalvm-metadata", null, path);
      }
      for (String path : jvmArtifacts) {
        addBuildInput(arguments, "--jvm-artifact", null, path);
      }
      for (String value : attachments) {
        int separator = value.indexOf('=');
        if (separator <= 0 || separator == value.length() - 1) {
          throw new IOException("Expected an attachment as kind=path: " + value);
        }
        addBuildInput(
            arguments,
            "--attachment",
            value.substring(0, separator).strip(),
            value.substring(separator + 1).strip());
      }
      if (signatureFormatter != null && !signatureFormatter.isBlank()) {
        arguments.add("--signature-formatter");
        var value = signatureFormatter;
        if (value.contains("/") || value.contains(File.separator))
          value = project.getBasedir().toPath().resolve(value).toString();
        arguments.add(quoted(value));
      }
      var options =
          configuration(
              element("doclet", "dev.elide.doclet.ElideDoclet"),
              element("docletPath", jar.getAbsolutePath()),
              element("useStandardDocletOptions", "false"),
              element(
                  "encoding",
                  encoding == null || encoding.isBlank()
                      ? StandardCharsets.UTF_8.name()
                      : encoding),
              element(
                  "additionalOptions",
                  arguments.stream()
                      .map(arg -> element("additionalOption", arg))
                      .toArray(Element[]::new)));
      executeMojo(
          plugin(
              groupId("org.apache.maven.plugins"),
              artifactId("maven-javadoc-plugin"),
              version("3.11.2")),
          goal("javadoc"),
          options,
          executionEnvironment(project, session, pluginManager));
    } catch (IOException | NoSuchAlgorithmException e) {
      throw new MojoExecutionException("Cannot read documentation inputs: " + e.getMessage(), e);
    } catch (URISyntaxException e) {
      throw new MojoExecutionException("Cannot locate the Elide doclet", e);
    }
  }

  private void addBuildInput(List<String> arguments, String option, String kind, String value)
      throws IOException, NoSuchAlgorithmException {
    Path path = project.getBasedir().toPath().resolve(value).toAbsolutePath().normalize();
    arguments.add(option);
    if (kind != null) arguments.add(quoted(kind));
    arguments.add(quoted(path.toString()));

    var digest = MessageDigest.getInstance("SHA-256");
    var contents = MessageDigest.getInstance("SHA-256");
    // The Javadoc plugin caches by argument file, so include a digest of the input contents there.
    if (Files.isDirectory(path)) {
      try (var files = Files.walk(path)) {
        for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
          digest.update(path.relativize(file).toString().getBytes(StandardCharsets.UTF_8));
          digest.update((byte) 0);
          digest.update(fileDigest(file, contents));
        }
      }
    } else {
      digest.update(fileDigest(path, contents));
    }
    arguments.add("# Build input SHA-256: " + HexFormat.of().formatHex(digest.digest()));
  }

  private static byte[] fileDigest(Path file, MessageDigest digest) throws IOException {
    try (var input = new DigestInputStream(Files.newInputStream(file), digest)) {
      input.transferTo(java.io.OutputStream.nullOutputStream());
    }
    return digest.digest();
  }

  private static String quoted(String value) {
    return quotedArgument(value.replace(File.separatorChar, '/'));
  }

  private static String quotedArgument(String value) {
    return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }
}
