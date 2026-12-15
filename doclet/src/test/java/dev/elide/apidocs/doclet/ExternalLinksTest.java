package dev.elide.apidocs.doclet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.elide.apidocs.model.Api;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExternalLinksTest {
  @Test
  void modularElementList() {
    assertEquals(
        List.of(
            new Api.External("java.io.", "https://docs/api/java.base/"),
            new Api.External("java.lang.", "https://docs/api/java.base/"),
            new Api.External("java.util.logging.", "https://docs/api/java.logging/")),
        ExternalLinks.parse(
            "https://docs/api/",
            "module:java.base\njava.io\njava.lang\n\nmodule:java.logging\r\njava.util.logging\n"));
  }

  @Test
  void packageList() {
    assertEquals(
        List.of(
            new Api.External("org.example.", "../lib/"),
            new Api.External("org.example.util.", "../lib/")),
        ExternalLinks.parse("../lib/", "org.example\norg.example.util\nunnamed package\n"));
  }

  @Test
  void modulePrefixedPackageList() {
    assertEquals(
        List.of(new Api.External("java.awt.", "http://docs/api/java.desktop/")),
        ExternalLinks.parse("http://docs/api/", "java.desktop/java.awt\n"));
  }

  @Test
  void staticIndexOverridesModuleAndStaleModel(@TempDir Path dir) throws Exception {
    Files.writeString(dir.resolve("element-list"), "module:demo.sdk\ndemo\n");
    Files.writeString(
        dir.resolve("api.json"),
        """
        {"schema":"apidocs/1","packages":[]}
        """);
    Files.writeString(
        dir.resolve("apidocs-links.json"),
        """
        {"schema":"apidocs-links/1","layout":"static","types":["demo.Outer$Inner"]}
        """);
    var target = ExternalLinks.read("../sdk", dir.toUri().toString()).get(0);
    assertEquals(new Api.External("demo.", "../sdk/"), target.external());
    assertEquals(
        new ExternalLinks.Inventory(Set.of("demo.Outer$Inner"), false), target.inventory());
  }

  @Test
  void optionalFilesDoNotBreakJavadoc(@TempDir Path dir) throws Exception {
    assertThrows(java.io.IOException.class, () -> ExternalLinks.read("../sdk", dir.toString()));
    Files.writeString(dir.resolve("element-list"), "module:demo.sdk\ndemo\n");
    Files.writeString(dir.resolve("apidocs-links.json"), "<html>not found</html>");
    Files.writeString(dir.resolve("api.json"), "[".repeat(10000));
    var expected = new ExternalLinks.Target(new Api.External("demo.", "../sdk/demo.sdk/"), null);
    assertEquals(List.of(expected), ExternalLinks.read("../sdk", dir.toString()));
    Files.delete(dir.resolve("element-list"));
    Files.writeString(dir.resolve("package-list"), "demo.sdk/demo\n");
    assertEquals(List.of(expected), ExternalLinks.read("../sdk", dir.toUri().toString()));
  }
}
