package dev.elide.doclet;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnnotationContractsTest {
  @Test
  void rendersAnnotationsAndNullnessScopes(@TempDir Path directory) throws Exception {
    var theme =
        Files.writeString(
            directory.resolve("theme.json"),
            """
            {
                  "tokens":{"light":{"annotation-label":"#7541a8"},"dark":{"annotation-label":"#dab6ff"}},
                  "annotations":{
                    "net.jcip.annotations.ThreadSafe":{"label":"safe for concurrent use","light":"#14683b","dark":"#9be5b5"},
                    "org.jspecify.annotations.NullMarked":{"label":"non-null by default"},
                    "sample.HotPath":{"label":"latency-sensitive","dark":"#ffc980"}
                  }
                }
            """);
    var result =
        Javadoc.run(
            directory,
            Map.of(
                "org/jspecify/annotations/NullMarked.java",
                """
                package org.jspecify.annotations;
                public @interface NullMarked {}
                """,
                "org/jspecify/annotations/NullUnmarked.java",
                """
                package org.jspecify.annotations;
                public @interface NullUnmarked {}
                """,
                "org/jspecify/annotations/Nullable.java",
                """
                package org.jspecify.annotations;
                @java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE_USE)
                public @interface Nullable {}
                """,
                "net/jcip/annotations/ThreadSafe.java",
                """
                package net.jcip.annotations;
                public @interface ThreadSafe {}
                """,
                "sample/package-info.java",
                """
                /** Sample API. */
                @org.jspecify.annotations.NullMarked
                package sample;
                """,
                "sample/HotPath.java",
                """
                package sample;
                @java.lang.annotation.Target({java.lang.annotation.ElementType.METHOD,
                    java.lang.annotation.ElementType.PARAMETER})
                public @interface HotPath {
                  Class<?> value();
                }
                """,
                "sample/Trace.java",
                """
                package sample;
                @java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE_USE)
                public @interface Trace { String value(); }
                """,
                "sample/Example.java",
                """
                package sample;
                import org.jspecify.annotations.Nullable;
                import org.jspecify.annotations.NullUnmarked;
                import java.util.List;
                @net.jcip.annotations.ThreadSafe
                public class Example<T extends @Nullable Object> {
                  @HotPath(String.class)
                  public List<String> map(@Trace("receiver") Example<T> this,
                      @HotPath(String.class) String input, String @Nullable [] @Trace("varargs") ... args) {
                    return List.of(input);
                  }
                  public T variable() { return null; }
                  public <U> U bounded() { throw new UnsupportedOperationException(); }
                  @NullUnmarked public String unmarked() { return null; }
                  public record Sample(String name) {}
                }
                """),
            List.of(
                "--problems",
                "warning",
                "--signature-formatter",
                "none",
                "--special-annotation",
                "sample.HotPath=hot path",
                "--show-all-annotations",
                "--theme",
                theme.toString()));
    assertTrue(result.ok(), result::toString);
    var model = result.model();
    var html = result.page("sample/Example.html");
    var markdown = result.page("sample/Example.md");
    var record = result.page("sample/Example.Sample.md");
    assertTrue(
        model.contains("\"id\":\"sample.Example#map(java.lang.String,java.lang.String[]...)\""),
        model);
    assertTrue(html.contains("badge badge-annotation\""), html);
    assertTrue(html.contains(">safe for concurrent use</span>"), html);
    assertTrue(html.contains(">latency-sensitive</span>"), html);
    assertTrue(html.contains(">non-null by default</span>"), html);
    assertTrue(
        markdown.contains("Annotation contracts include safe for concurrent use."), markdown);
    assertTrue(markdown.contains("Annotation contracts include latency-sensitive."), markdown);
    assertTrue(html.contains("badge badge-annotation-null-marked"), html);
    var css = result.page("assets/apidocs.css");
    assertTrue(css.contains("--apidocs-annotation-label:light-dark(#7541a8,#dab6ff)"));
    assertTrue(
        css.contains(
            "[data-annotation=\"net.jcip.annotations.ThreadSafe\"]"
                + "{--apidocs-annotation-light:#14683b;--apidocs-annotation-dark:#9be5b5;}"));
    assertTrue(
        css.contains("[data-annotation=\"sample.HotPath\"]{--apidocs-annotation-dark:#ffc980;}"));
    assertTrue(html.contains("Non-null by default through @NullMarked on package sample"), html);
    assertTrue(html.contains("receiver"), html);
    assertTrue(markdown.contains("String @Nullable [] @Trace(\"varargs\") ..."), markdown);
    assertTrue(
        markdown.contains("input` `String` (non-null, implied by @NullMarked on package sample)"),
        markdown);
    assertTrue(model.contains("\"varargs\":true,\"nullness\":\"nullable\""));
    assertTrue(markdown.contains("implied by the non-null bound of U"), markdown);
    assertFalse(markdown.contains("Returns `String` (non-null"), markdown);
    assertFalse(markdown.contains("Returns `T` (non-null"), markdown);
    assertTrue(record.contains("nullable, implied by JSpecify"), record);
  }

  @Test
  void resolvesModuleDefaultsAndKeepsNestedTypeAnnotations(@TempDir Path directory)
      throws Exception {
    var result =
        Javadoc.run(
            directory,
            Map.of(
                "module-info.java",
                    """
                    @org.jspecify.annotations.NullMarked
                    module sample.library { exports sample; }
                    """,
                "org/jspecify/annotations/NullMarked.java",
                    """
                    package org.jspecify.annotations;
                    public @interface NullMarked {}
                    """,
                "sample/Example.java",
                    """
                    package sample;
                    import java.util.Map;
                    import java.lang.annotation.*;
                    public class Example {
                      @Target(ElementType.TYPE_USE)
                      public @interface Trace {}
                      @Documented @Target(ElementType.TYPE_USE)
                      public @interface Visible {}
                      public Map.@Visible Entry<@Trace String, String> entry() { return null; }
                    }
                    """),
            List.of("--problems", "warning"));
    assertTrue(result.ok(), result::toString);
    var model = result.model();
    var markdown = result.page("sample/Example.md");
    assertTrue(model.contains("\"javaModule\":\"sample.library\""));
    assertTrue(result.page("index.html").contains("@NullMarked"));
    assertTrue(markdown.contains("Map.@Example.Visible Entry<String, String>"), markdown);
    assertTrue(markdown.contains("implied by @NullMarked on module sample.library"), markdown);
    assertFalse(model.contains("\"text\":\"@Example.Trace\""));
  }
}
