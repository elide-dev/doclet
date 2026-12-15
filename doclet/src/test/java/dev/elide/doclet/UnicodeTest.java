package dev.elide.doclet;

import static org.junit.jupiter.api.Assertions.*;

import dev.elide.apidocs.model.Json;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UnicodeTest {
  @Test
  void escapesOnlyUnpairedSurrogates() {
    assertEquals("\"\\ud800😀\\udfff\"", Json.write("\ud800😀\udfff", false));
    assertEquals("\"\\udc00\\ud800\"\n", Json.write("\udc00\ud800", true));
  }

  @Test
  void unpairedSurrogateInSourceComment(@TempDir Path directory) throws Exception {
    var result =
        Javadoc.run(
            directory,
            Map.of(
                "demo/Unicode.java",
                "package demo; /** Unpaired \\uD800 and \\uDFFF with 😀. */ public class Unicode"
                    + " {}"),
            List.of());
    assertTrue(result.ok(), result::toString);
    assertTrue(result.model().contains("Unpaired \\ud800 and \\udfff with 😀"));
    for (var suffix : List.of(".html", ".md")) {
      assertTrue(result.page("demo/Unicode" + suffix).contains("Unpaired � and � with 😀"));
    }
  }
}
