package dev.elide.doclet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BuildInformationTest {
  private static final String WIDGET =
      """
      package example;
      /** A widget. */
      public class Widget {
        /** A nested widget. */
        public static class Nested {}
      }
      """;
  private static final Map<String, String> SOURCES = Map.of("example/Widget.java", WIDGET);
  private static final String NATIVE = "META-INF/native-image/example/widgets/";
  private static final String FEATURE_SERVICE =
      "com.oracle.svm.core.feature.AutomaticallyRegisteredFeatureServiceRegistration";
  private static final String SERVICE = "META-INF/services/" + FEATURE_SERVICE;
  private static final String REACHABILITY =
      """
      {"reflection":[{"type":"example.Widget$Nested","allDeclaredMethods":true}]}
      """;

  @Test
  void linksNativeRegistrationsAndClassVersionsToTheirArtifacts(@TempDir Path root)
      throws Exception {
    var source = write(root, "compile/example/Widget.java", WIDGET);
    var base = compile(root.resolve("base"), "11", source);
    var versioned = compile(root.resolve("versioned"), "17", source);
    byte[] module = moduleDescriptor(root, source);

    var jarEntries = new LinkedHashMap<String, byte[]>();
    jarEntries.put("META-INF/MANIFEST.MF", bytes("Manifest-Version: 1.0\nMulti-Release: true\n\n"));
    jarEntries.put(
        "example/Widget$Nested.class",
        Files.readAllBytes(base.resolve("example/Widget$Nested.class")));
    jarEntries.put(
        "META-INF/versions/17/example/Widget$Nested.class",
        Files.readAllBytes(versioned.resolve("example/Widget$Nested.class")));
    jarEntries.put("META-INF/versions/17/module-info.class", module);
    jarEntries.put("META-INF/versions/8/example/Widget.class", new byte[0]);
    jarEntries.put("META-INF/versions/99999999999999999/example/Widget.class", new byte[0]);
    jarEntries.put("unrelated.class", new byte[0]);
    jarEntries.put(NATIVE + "ignored.json", bytes("this is not native metadata"));
    jarEntries.put(
        NATIVE + "native-image.properties",
        bytes(
            "Args = --features=example.Widget$Nested,,example.Widget -H:Features=example.Widget\n"
                + "JavaArgs = -Xmx1g\n"));
    jarEntries.put(SERVICE, bytes("# comment\nexample.Widget # duplicate below\nexample.Widget\n"));
    var jar = zip(root.resolve("widgets.jar"), jarEntries);
    var disabled =
        zip(
            root.resolve("plain.jar"),
            Map.of("META-INF/versions/17/example/Widget.class", new byte[0]));
    var jmod =
        zip(
            root.resolve("widgets.jmod"),
            Map.of(
                "classes/module-info.class",
                module,
                "classes/example/Widget.class",
                Files.readAllBytes(base.resolve("example/Widget.class")),
                "legal/readme",
                new byte[0]));
    var classes = root.resolve("classes");
    Files.createDirectories(classes);
    Files.copy(
        base.resolve("example/Widget.class"),
        Files.createDirectories(classes.resolve("example")).resolve("Widget.class"));
    Files.write(classes.resolve("module-info.class"), module);
    write(classes, NATIVE + "reachability-metadata.json", REACHABILITY);
    write(classes, SERVICE, "# no providers in this descriptor\n");
    var explicit = write(root, "reachability-metadata.json", REACHABILITY);
    write(root, "guides/usage.md", "# Usage\n\nUse a widget.\n");

    var run =
        Javadoc.run(
            root,
            SOURCES,
            List.of(
                "--signature-formatter",
                "none",
                "--guides",
                root.resolve("guides").toString(),
                "--graalvm-metadata",
                explicit.toString(),
                "--jvm-artifact",
                jar.toString(),
                "--jvm-artifact",
                disabled.toString(),
                "--jvm-artifact",
                jmod.toString(),
                "--jvm-artifact",
                classes.toString()));
    assertTrue(run.ok(), run::toString);
    var nativePage = run.page("build-info/native-image.html");
    assertIncludes(
        nativePage,
        "allDeclaredMethods",
        "../example/Widget.Nested.html",
        "Native Image features",
        "Automatic feature service providers",
        "-Xmx1g",
        "META-INF/versions/17/module-info.class",
        "jvm-artifacts.html#artifact-4");
    assertFalse(nativePage.contains("ignored.json"));
    var artifacts = run.page("build-info/jvm-artifacts.html");
    assertIncludes(
        artifacts,
        "example.widgets",
        "example to friend.one, friend.two",
        "example.spi to friend.one",
        "example.spi.Probe with example.spi.Probe",
        "META-INF/versions/17/",
        "Versioned entries without Multi-Release: true");
    assertFalse(artifacts.contains("META-INF/versions/8/"));
    assertIncludes(
        run.page("example/Widget.Nested.html"),
        "type-release",
        "Java 11 · bytecode 55.0 in widgets.jar",
        "Java 17 · bytecode 61.0 in widgets.jar (Java 17 entry)",
        ">11</span>",
        "build-info/jvm-artifacts.html");
    assertIncludes(run.page("example/Widget.Nested.md"), "jvm-artifacts.html#artifact-1");
    assertIncludes(
        run.page("example/Widget.html"),
        "bytecode 55.0 in widgets.jmod",
        "bytecode 55.0 in classes");
    assertIncludes(
        run.page("example/Widget.md"),
        "jvm-artifacts.html#artifact-3",
        "jvm-artifacts.html#artifact-4");
    assertIncludes(run.page("guides/usage.html"), "Use a widget.");
    assertFalse(Files.exists(run.docs().resolve("build-info/attachments.html")));
  }

  @Test
  void publishesReportSummariesAndAnIsolatedHtmlPreview(@TempDir Path root) throws Exception {
    String report = "<script>document.title = 'Native & JVM';</script>";
    var html = write(root, "build report.HTM", report);
    var json = write(root, "build-output.json", "{}");
    var junit =
        write(
            root,
            "tests.xml",
            """
            <testsuites><testsuite tests="4" failures="1" errors="0" skipped="0">
              <testcase/><properties/>
            </testsuite><testsuite>
              <testcase><error/></testcase><testcase><skipped/></testcase><properties/>
            </testsuite></testsuites>
            """);
    var jacoco =
        write(
            root,
            "jacoco.xml",
            """
            <!DOCTYPE report SYSTEM "file:///nonexistent/jacoco.dtd">
            <report>
              <package><counter type="LINE" missed="20" covered="40"/></package>
              <counter type="LINE" missed="1" covered="3"/>
              <counter type="BRANCH" missed="1" covered="2"/>
              <counter type="INSTRUCTION" missed="0" covered="7"/>
              <counter type="CLASS" missed="0" covered="1"/>
            </report>
            """);
    var cobertura = write(root, "cobertura.xml", "<coverage lines-covered='8' lines-valid='10'/>");
    var unknown = write(root, "unknown.xml", "<unknown/>");
    var options =
        List.of(
            "--signature-formatter",
            "none",
            "--attachment",
            "native-image",
            html.toString(),
            "--attachment",
            "native-image",
            json.toString(),
            "--attachment",
            "junit",
            junit.toString(),
            "--attachment",
            "coverage",
            jacoco.toString(),
            "--attachment",
            "coverage",
            cobertura.toString(),
            "--attachment",
            "junit",
            unknown.toString(),
            "--attachment",
            "coverage",
            unknown.toString());
    var run = Javadoc.run(root, SOURCES, options);
    assertTrue(run.ok(), run::toString);
    assertIncludes(
        run.model(),
        "\"Tests\":\"6\"",
        "\"Errors\":\"1\"",
        "\"Skipped\":\"1\"",
        "\"Failures\":\"1\"",
        "\"Lines covered\":\"3 / 4\"",
        "\"Branches covered\":\"2 / 3\"",
        "\"Instructions covered\":\"7 / 7\"",
        "\"Lines covered\":\"8 / 10\"");
    assertFalse(run.model().contains("40 / 60"));
    var preview = "build-info/previews/report-1.html";
    var nativePage = run.page("build-info/native-image.html");
    assertIncludes(nativePage, "<template><iframe", "Preview report", preview, "build-output.json");
    assertFalse(nativePage.contains("document.title"));
    assertFalse(Files.exists(run.docs().resolve("build-info/previews/report-2.html")));
    assertFalse(run.page("build-info/attachments.html").contains(preview));
    assertIncludes(
        run.page(preview),
        "Content-Security-Policy",
        "sandbox=\"allow-scripts\"",
        "&lt;script&gt;document.title = &#39;Native &amp; JVM&#39;;");
    try (var zip =
            new ZipFile(run.docs().resolve("build-info/downloads/attachment-1.zip").toFile());
        var contents = zip.getInputStream(zip.getEntry("build report.HTM"))) {
      assertEquals(
          report, new String(contents.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
    }
  }

  @Test
  void reportsUnusableConfiguredFiles(@TempDir Path root) throws Exception {
    var unsupported = write(root, "metadata.txt", "unexpected");
    var malformedProps = write(root, "bad.properties", "Args=\\uBADX");
    var brokenXml = write(root, "bad.xml", "<testsuite tests='many'/>");
    var truncatedXml = write(root, "truncated.xml", "<report>");
    var badMagic = zip(root.resolve("bad-magic.jar"), Map.of("example/Widget.class", new byte[8]));
    var badMajor =
        zip(
            root.resolve("bad-major.jar"),
            Map.of(
                "example/Widget.class",
                new byte[] {(byte) 0xca, (byte) 0xfe, (byte) 0xba, (byte) 0xbe, 0, 0, 0, 44}));
    assertDiagnostic(
        root, "Cannot read GraalVM metadata", "--graalvm-metadata", unsupported.toString());
    assertDiagnostic(
        root, "Cannot read GraalVM metadata", "--graalvm-metadata", malformedProps.toString());
    assertDiagnostic(root, "Cannot inspect JVM artifact", "--jvm-artifact", unsupported.toString());
    assertDiagnostic(
        root, "Invalid class file for example.Widget", "--jvm-artifact", badMagic.toString());
    assertDiagnostic(
        root,
        "Invalid class-file major version for example.Widget",
        "--jvm-artifact",
        badMajor.toString());
    assertDiagnostic(
        root,
        "Attachment is not a regular file",
        "--attachment",
        "sbom",
        root.resolve("absent.json").toString());
    assertDiagnostic(
        root, "Cannot summarize junit attachment", "--attachment", "junit", brokenXml.toString());
    assertDiagnostic(
        root,
        "Cannot summarize coverage attachment",
        "--attachment",
        "coverage",
        truncatedXml.toString());
    assertFalse(
        Javadoc.run(
                root,
                SOURCES,
                List.of("--model-only", "--attachment", "../junit", brokenXml.toString()))
            .ok());
  }

  private static void assertDiagnostic(Path root, String expected, String... args)
      throws IOException {
    var options =
        new java.util.ArrayList<>(List.of("--model-only", "--signature-formatter", "none"));
    options.addAll(List.of(args));
    var run = Javadoc.run(root, SOURCES, options);
    assertFalse(run.ok());
    assertTrue(
        run.errors().stream().anyMatch(message -> message.contains(expected)), run::toString);
  }

  private static byte[] moduleDescriptor(Path root, Path source) throws IOException {
    var moduleInfo =
        write(
            root,
            "compile/module-info.java",
            """
            module example.widgets {
              exports example to friend.two, friend.one;
              opens example.spi to friend.one;
              uses example.spi.Probe;
              provides example.spi.Probe with example.spi.Probe;
              uses %s;
              provides %s with example.spi.Probe;
            }
            """
                .formatted(FEATURE_SERVICE, FEATURE_SERVICE));
    var service =
        write(
            root,
            "compile/" + FEATURE_SERVICE.replace('.', '/') + ".java",
            """
            package com.oracle.svm.core.feature;
            public interface AutomaticallyRegisteredFeatureServiceRegistration {}
            """);
    var probe =
        write(
            root,
            "compile/example/spi/Probe.java",
            "package example.spi; public class Probe implements " + FEATURE_SERVICE + " {}");
    var compiled = compile(root.resolve("module"), "17", moduleInfo, service, probe, source);
    return Files.readAllBytes(compiled.resolve("module-info.class"));
  }

  private static Path compile(Path output, String release, Path... sources) {
    var args =
        new java.util.ArrayList<>(
            List.of("--release", release, "-Xlint:-module", "-d", output.toString()));
    for (Path source : sources) args.add(source.toString());
    assertEquals(
        0, ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new)));
    return output;
  }

  private static Path zip(Path path, Map<String, byte[]> entries) throws IOException {
    try (var zip = new ZipOutputStream(Files.newOutputStream(path))) {
      for (var entry : entries.entrySet()) {
        zip.putNextEntry(new ZipEntry(entry.getKey()));
        zip.write(entry.getValue());
        zip.closeEntry();
      }
    }
    return path;
  }

  private static byte[] bytes(String value) {
    return value.getBytes(java.nio.charset.StandardCharsets.UTF_8);
  }

  private static Path write(Path root, String relative, String text) throws IOException {
    var file = root.resolve(relative);
    Files.createDirectories(file.getParent());
    return Files.writeString(file, text);
  }

  private static void assertIncludes(String value, String... fragments) {
    for (String fragment : fragments)
      assertTrue(value.contains(fragment), () -> "Missing " + fragment);
  }
}
