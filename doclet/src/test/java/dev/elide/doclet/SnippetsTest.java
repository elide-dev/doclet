package dev.elide.doclet;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SnippetsTest {
  private static final Map<String, String> SOURCES =
      Map.of(
          "shelf/Book.java",
          """
          package shelf;

          /**
           * A book.
           *
           * {@snippet file="examples/Usage.java" region="open"}
           * {@snippet class="examples.Usage" region="close"}
           */
          public interface Book {}
          """);

  private static Path snippets(Path directory) throws Exception {
    var root = Files.createDirectories(directory.resolve("snippets/examples"));
    Files.writeString(
        root.resolve("Usage.java"),
        """
        class Usage {
          void run(Book book) {
            // @start region="open"
            book.open(); // @highlight substring="open"
            // @end
            // @start region="close"
            book.close();
            // @end
          }
        }
        """);
    return directory.resolve("snippets");
  }

  @Test
  void rendersExternalSnippets(@TempDir Path directory) throws Exception {
    var result =
        Javadoc.run(directory, SOURCES, List.of("--snippet-path", snippets(directory).toString()));
    assertTrue(result.ok(), result::toString);
    var model = result.model();
    assertTrue(model.contains("book.open();"), model);
    assertTrue(model.contains("book.close();"), model);
    assertFalse(model.contains("@highlight"), model);
    assertFalse(model.contains("@start"), model);
  }

  @Test
  void acceptsTheEqualsForm(@TempDir Path directory) throws Exception {
    var result = Javadoc.run(directory, SOURCES, List.of("--snippet-path=" + snippets(directory)));
    assertTrue(result.ok(), result::toString);
  }

  @Test
  void missingSnippetIsAProblem(@TempDir Path directory) throws Exception {
    var result = Javadoc.run(directory, SOURCES, List.of());
    assertFalse(result.ok());
    assertTrue(result.errors().stream().allMatch(e -> e.endsWith("[snippet]")), result::toString);
    assertTrue(
        result.errors().stream().anyMatch(e -> e.contains("examples/Usage.java")),
        result::toString);
  }
}
