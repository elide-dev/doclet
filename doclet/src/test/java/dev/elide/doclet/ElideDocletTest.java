package dev.elide.doclet;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ElideDocletTest {
  @Test
  void generatesStyledApiPage(@TempDir Path directory) throws Exception {
    var docs = generate(directory, List.of());
    var page = Files.readString(docs.resolve("default-package/Book.html"));
    assertTrue(page.contains("Catalogue entry."));
    assertTrue(page.contains("assets/apidocs.css"));
    assertTrue(
        Files.readString(docs.resolve("default-package/Book.md")).contains("Catalogue entry."));
  }

  @Test
  void rendersBrandedSite(@TempDir Path directory) throws Exception {
    var theme =
        Files.writeString(
            directory.resolve("theme.json"),
            """
            {"productName":"Catalogue SDK","tokens":{"light":{"accent":"#315723"}}}
            """);
    var docs =
        generate(directory, List.of("--module-name", "catalogue", "--theme", theme.toString()));
    assertTrue(Files.readString(docs.resolve("index.html")).contains("Catalogue SDK"));
    // The theme's tokens are the end of the site's one stylesheet.
    assertTrue(Files.readString(docs.resolve("assets/apidocs.css")).contains("#315723"));
    var model = Files.readString(docs.resolve("api.json"));
    assertTrue(model.contains("\"schema\":\"apidocs/1\""));
    assertTrue(model.contains("\"name\":\"catalogue\""));
    assertTrue(model.contains("Catalogue entry."));
  }

  @Test
  void drawsLinkPreviewCards(@TempDir Path directory) throws Exception {
    var theme =
        Files.writeString(
            directory.resolve("theme.json"),
            """
            {"extends":"elide","baseUrl":"https://docs.example.dev/catalogue/"}
            """);
    var docs =
        generate(directory, List.of("--module-name", "catalogue", "--theme", theme.toString()));
    // A page someone may share has its own card, which its head names; Takumi draws it as a PNG.
    var card = docs.resolve("social/default-package/Book.png");
    var bytes = Files.readAllBytes(card);
    assertTrue(bytes.length > 1000 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G');
    assertTrue(
        Files.readString(docs.resolve("default-package/Book.html"))
            .contains("https://docs.example.dev/catalogue/social/default-package/Book.png"));
    assertTrue(Files.isRegularFile(docs.resolve("social/index.png")));
  }

  @Test
  void rendersBuiltInThemeByName(@TempDir Path directory) throws Exception {
    var docs = generate(directory, List.of("--module-name", "catalogue", "--theme", "graalvm"));
    assertTrue(Files.readString(docs.resolve("assets/apidocs.css")).contains("#246785"));
    assertTrue(Files.isRegularFile(docs.resolve("assets/logo-light.svg")));
    var index = Files.readString(docs.resolve("index.html"));
    assertTrue(index.contains("catalogue"));
    assertFalse(index.contains("Example API"));
    assertFalse(index.contains("Theme gallery"));
  }

  @Test
  void leavesOutTheOptionalFilesItIsToldTo(@TempDir Path directory) throws Exception {
    var docs = generate(directory, List.of("--no-markdown", "--no-llms", "--no-model"));
    var page = Files.readString(docs.resolve("default-package/Book.html"));
    assertTrue(page.contains("Catalogue entry."));
    assertTrue(Files.isRegularFile(docs.resolve("assets/nav.js")));
    for (var omitted :
        List.of("default-package/Book.md", "llms.txt", "llms-full.txt", "api.json")) {
      assertFalse(Files.exists(docs.resolve(omitted)), omitted);
    }
    assertFalse(page.contains("Book.md"));
    assertFalse(page.contains("llms.txt"));
    assertFalse(page.contains("api.json"));
  }

  @Test
  void sharesTheNavigatorBetweenPages(@TempDir Path directory) throws Exception {
    var docs = generate(directory, List.of());
    // Pages end a line inside each block tag, so the tag name and its attributes may be a line
    // apart.
    assertTrue(
        Pattern.compile("<script\\s+src=\"?\\.\\./assets/nav\\.js\"?></script>")
            .matcher(Files.readString(docs.resolve("default-package/Book.html")))
            .find());
    assertTrue(Files.readString(docs.resolve("assets/nav.js")).startsWith("window.apidocsNav="));
  }

  private Path generate(Path directory, List<String> extraOptions) throws Exception {
    var source =
        Files.writeString(
            directory.resolve("Book.java"), "/** Catalogue entry. */ public interface Book {}");
    var docs = directory.resolve("docs");
    var options = new java.util.ArrayList<>(List.of("-quiet", "-d", docs.toString()));
    options.addAll(extraOptions);
    var tool = ToolProvider.getSystemDocumentationTool();
    try (var files = tool.getStandardFileManager(null, null, null)) {
      var task =
          tool.getTask(
              null, files, null, ElideDoclet.class, options, files.getJavaFileObjects(source));
      assertTrue(task.call());
    }
    return docs;
  }
}
