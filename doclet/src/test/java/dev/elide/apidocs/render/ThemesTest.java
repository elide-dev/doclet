package dev.elide.apidocs.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ThemesTest {
  @Test
  void resolvesBuiltInThemeByName(@TempDir Path directory) throws Exception {
    var file = Themes.resolve(Path.of("graalvm"), directory);
    var theme = read(file);
    assertEquals("GraalVM", theme.get("name"));
    assertTrue(theme.containsKey("logo"));
    assertTrue(theme.containsKey("tokens"));
  }

  @Test
  void packagedThemeCarriesNoDemonstrationChrome(@TempDir Path directory) throws Exception {
    var theme = read(Themes.resolve(Path.of("graalvm"), directory));
    for (var key : List.of("footer", "links", "homeUrl", "productName", "brand")) {
      assertFalse(theme.containsKey(key), key);
    }
  }

  @Test
  void prefersAnExistingFileOverTheName(@TempDir Path directory) throws Exception {
    var file = Files.writeString(directory.resolve("graalvm"), "{\"productName\":\"Mine\"}");
    assertEquals(file, Themes.resolve(file, directory));
  }

  @Test
  void passesThroughPlainThemeFiles(@TempDir Path directory) throws Exception {
    var file = Files.writeString(directory.resolve("theme.json"), "{\"extends\":\"elide\"}");
    assertEquals(file, Themes.resolve(file, directory.resolve("unused")));
    assertNull(Themes.resolve(null, directory));
  }

  @Test
  @SuppressWarnings("unchecked")
  void extendsBuiltInTheme(@TempDir Path directory) throws Exception {
    var file =
        Files.writeString(
            directory.resolve("site.json"),
            """
            {"extends": "graalvm", "footer": "Built by Elide.", "socialImage": null,
             "tokens": {"light": {"accent": "#123456"}},
             "links": {"footer": [{"label": "Source", "url": "https://example.com/"}]}}
            """);
    var out = Files.createDirectory(directory.resolve("out"));
    var resolved = Themes.resolve(file, out);
    assertTrue(resolved.startsWith(out));
    var theme = read(resolved);
    assertFalse(theme.containsKey("extends"));
    assertEquals("Built by Elide.", theme.get("footer"));
    assertTrue(theme.containsKey("socialImage"));
    assertNull(theme.get("socialImage"));
    assertTrue(theme.containsKey("logo"));
    var tokens = (Map<String, Map<String, Object>>) theme.get("tokens");
    assertEquals("#123456", tokens.get("light").get("accent"));
    assertEquals("#195c7e", tokens.get("light").get("link"));
    assertEquals("#86cce8", tokens.get("dark").get("accent"));
    var links = (Map<String, List<Map<String, Object>>>) theme.get("links");
    assertEquals("Source", links.get("footer").get(0).get("label"));
  }

  @Test
  void mergesAnnotationThemeFieldsByName() {
    var base =
        Map.<String, Object>of(
            "annotations",
            Map.of(
                "example.Contract", Map.of("label", "contract", "light", "#123456"),
                "example.Other", Map.of("label", "other")));
    var own =
        Map.<String, Object>of(
            "annotations",
            Map.of("example.Contract", Map.of("label", "API contract", "dark", "#abcdef")));
    assertEquals(
        Map.of(
            "example.Contract",
                Map.of("label", "API contract", "light", "#123456", "dark", "#abcdef"),
            "example.Other", Map.of("label", "other")),
        Themes.merge(base, own).get("annotations"));
  }

  @Test
  void keepsFalseMembersWhenMerging() {
    var merged =
        Themes.merge(Map.of("footer", "x", "css", "a{}"), Map.of("footer", false, "extends", "x"));
    assertEquals(Boolean.FALSE, merged.get("footer"));
    assertEquals("a{}", merged.get("css"));
    assertFalse(merged.containsKey("extends"));
    assertTrue(Themes.write(merged).contains("\"footer\":false"));
  }

  @Test
  void roundTripsJson() {
    var text = "{\"a\":[1,2.5,true,null,\"q\\\"\\u00e9\\n\"],\"b\":{}}";
    var value = new Themes.Reader(text).document();
    assertEquals(value, new Themes.Reader(Themes.write(value)).document());
  }

  @Test
  void rejectsUnknownThemes(@TempDir Path directory) {
    var missing =
        assertThrows(NoSuchFileException.class, () -> Themes.resolve(Path.of("nope"), directory));
    assertTrue(missing.getMessage().contains("graalvm"), missing.getMessage());
    assertThrows(
        NoSuchFileException.class,
        () -> Themes.resolve(directory.resolve("missing.json"), directory));
  }

  @Test
  void listsBuiltInThemes() {
    assertTrue(Themes.names().contains("graalvm"));
    assertTrue(Themes.isBuiltIn("graalvm"));
    assertFalse(Themes.isBuiltIn("graalvm.json"));
    assertFalse(Themes.isBuiltIn(null));
  }

  @Test
  void selectsRendererPresetsByName(@TempDir Path directory) throws Exception {
    assertTrue(Themes.names().containsAll(List.of("graalvm", "elide", "neutral")));
    assertTrue(Themes.isBuiltIn("elide"));
    // The renderer resolves its own presets: the name becomes a theme that extends the preset.
    assertEquals(Map.of("extends", "elide"), read(Themes.resolve(Path.of("elide"), directory)));
    // A file that extends a renderer preset is the renderer's to merge, so it passes unchanged.
    var own =
        Files.writeString(
            directory.resolve("mine.json"),
            "{\"extends\": \"elide\", \"library\": {\"name\": \"Mine\"}}");
    assertEquals(own, Themes.resolve(own, directory));
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> read(Path file) throws Exception {
    return (Map<String, Object>) new Themes.Reader(Files.readString(file)).document();
  }
}
