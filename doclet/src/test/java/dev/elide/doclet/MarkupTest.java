package dev.elide.doclet;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MarkupTest {
  @Test
  void structuredCommentsSurviveBothRenderers(@TempDir Path directory) throws Exception {
    var result =
        Javadoc.run(
            directory,
            Map.of(
                "demo/Markup.java",
                """
                package demo;
                /**
                 * An <strong>example</strong> with <em>emphasis</em>.
                 * <section><h3>Instructions</h3>
                 * <p>Before<br>after &amp; <a href="https://example.com/">more</a>
                 * <ol><li>First<li>Next<ul><li>Nested</li></ul></ol>
                 * <dl><dt>Term<dd>Definition<dt>Second<dd>Explanation</dl>
                 * <blockquote>Quoted text</blockquote>
                 * <pre><code class="sample language-java">int value = 42;</code></pre>
                 * <pre lang="sh">echo done</pre>
                 * <p><code>See {@link Markup}</code> and <span title="sample">inline</span>.
                 * <hr></section>
                 * @see Markup
                 * @see "Reference manual"
                 * @since 1.2
                 * @author Example Team
                 * @version 1.5
                 */
                public class Markup {}
                """),
            List.of());
    assertTrue(result.ok(), result::toString);
    var html = result.page("demo/Markup.html");
    var md = result.page("demo/Markup.md");
    for (var word :
        List.of(
            "Instructions",
            "Nested",
            "Definition",
            "Explanation",
            "Quoted text",
            "https://example.com/",
            "inline")) {
      assertTrue(html.contains(word), word);
      assertTrue(md.contains(word), () -> md);
    }
    for (var token : List.of("<blockquote", "<ol", "<strong>Term", "<em>emphasis"))
      assertTrue(html.contains(token), token);
    for (var token : List.of("**Term**", "int value = 42;", "echo done", "*emphasis*"))
      assertTrue(md.contains(token), () -> md);
  }

  @Test
  void tableHeadersAndFooters(@TempDir Path directory) throws Exception {
    var result =
        Javadoc.run(
            directory,
            Map.of(
                "demo/Data.java",
                """
                package demo;
                /**
                 * Results.
                 * <table>
                 * <caption>Measurements</caption>
                 * <thead><tr><th>Item</th><th>Count</th></tr></thead>
                 * <tbody><tr><td>Blue</td><td>12</td></tr></tbody>
                 * <tfoot><tr><td>Total</td><td>12</td></tr></tfoot>
                 * </table>
                 * <table><tbody><tr><th>Inferred</th></tr><tr><td>Result</td></tr></tbody></table>
                 * <table><tr><td>Ordinary</td></tr></table>
                 */
                public class Data {}
                """),
            List.of());
    assertTrue(result.ok(), result::toString);
    var html = result.page("demo/Data.html");
    var md = result.page("demo/Data.md");
    for (var token :
        List.of("<caption>Measurements", "<th scope=col>Inferred", "<td>Ordinary", "<td>Total"))
      assertTrue(html.contains(token), token);
    for (var token : List.of("Blue", "Total", "Inferred", "Ordinary"))
      assertTrue(md.contains(token), () -> md);
  }
}
