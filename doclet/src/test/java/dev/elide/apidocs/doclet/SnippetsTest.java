package dev.elide.apidocs.doclet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SnippetsTest {
  private static final String SOURCE =
      """
      class Example {
          // @start region="setup"
          int x = 1; // @highlight substring="x"
          // @start region=inner
          int y = 2;
          // @end region=inner
          // @end
          // @formatter:off // @replace regex='.*' replacement=''
          String s = "http://example.com"; // @replace substring="example" replacement="host"
          // @replace substring="old" replacement="new":
          old();
      }
      """;

  @Test
  void selectsRegionAndStripsMarkup() {
    assertEquals("int x = 1;\nint y = 2;", Snippets.process(SOURCE, "setup"));
    assertEquals("int y = 2;", Snippets.process(SOURCE, "inner"));
  }

  @Test
  void appliesReplacementsToTheWholeFile() {
    var text = Snippets.process(SOURCE, null);
    assertEquals(
        """
        class Example {
            int x = 1;
            int y = 2;
            String s = "http://host.com";
            new();
        }\
        """,
        text);
  }

  @Test
  void rejectsMissingRegion() {
    assertThrows(IllegalArgumentException.class, () -> Snippets.process(SOURCE, "nope"));
  }

  @Test
  void readsFromTheSnippetPath(@TempDir Path directory) throws Exception {
    var second = Files.createDirectories(directory.resolve("b/q"));
    Files.writeString(second.resolve("Ex.java"), "class Ex {}");
    var snippets =
        new Snippets(
            null,
            Snippets.parsePath(
                directory.resolve("a") + java.io.File.pathSeparator + directory.resolve("b")));
    assertEquals("class Ex {}", snippets.read(null, "q/Ex.java"));
    assertNull(snippets.read(null, "q/Missing.java"));
    assertNull(snippets.read(null, "../b/q/Ex.java"));
    assertEquals("q/Ex.java", Snippets.classFile("q.Ex"));
    assertEquals("java", Snippets.language("q/Ex.java"));
    assertNull(Snippets.language("notes.txt"));
    assertEquals(List.of(), Snippets.parsePath(""));
  }
}
