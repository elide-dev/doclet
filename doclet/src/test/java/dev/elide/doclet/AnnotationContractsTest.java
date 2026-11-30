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
    var guides = Files.createDirectory(directory.resolve("guides"));
    Files.writeString(guides.resolve("index.md"), "# Sample library\n\nModule overview.\n");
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
            List.of("--problems", "warning", "--guides", guides.toString()));
    assertTrue(result.ok(), result::toString);
    var model = result.model();
    var markdown = result.page("sample/Example.md");
    assertTrue(model.contains("\"javaModule\":\"sample.library\""));
    assertTrue(result.page("index.html").contains("@NullMarked"));
    assertTrue(markdown.contains("Map.@Example.Visible Entry<String, String>"), markdown);
    assertTrue(markdown.contains("implied by @NullMarked on module sample.library"), markdown);
    assertFalse(model.contains("\"text\":\"@Example.Trace\""));
  }

  @Test
  void documentsLexicalDefaultsFieldsAndAnnotatedInnerTypes(@TempDir Path directory)
      throws Exception {
    var sources =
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
            "org/jspecify/annotations/NonNull.java",
                """
                package org.jspecify.annotations;
                @java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE_USE)
                public @interface NonNull {}
                """,
            "sample/Scope.java",
                """
                package sample;
                import java.io.IOException;
                import org.jspecify.annotations.*;
                @NullMarked
                public class Scope<T> {
                  public static final String VERSION = "v1";
                  public T value;
                  @NullUnmarked public static class Unmarked {
                    @NullMarked public Unmarked(String name) {}
                    @NullMarked public String marked() throws IOException { return ""; }
                    public <U extends @NonNull Object> @NonNull U explicit(U value) { return value; }
                    public String unspecified() { return null; }
                  }
                  public Scope<String>.Inner<String>.Deep nested() { return null; }
                  public class Inner<U> {
                    public class Deep {}
                  }
                  public enum Choice { FIRST }
                }
                """);
    var result = Javadoc.run(directory, sources, List.of("--problems", "warning"));
    assertTrue(result.ok(), result::toString);
    var page = result.page("sample/Scope.md");
    var child = result.page("sample/Scope.Unmarked.md");
    assertTrue(page.contains("Constant value: `\"v1\"`."), page);
    assertTrue(page.contains("Value (non-null, implied by @NullMarked on sample.Scope)."), page);
    assertTrue(page.contains("Scope<String>.Inner<String>.Deep nested()"), page);
    assertTrue(
        child.contains(
            "implied by @NullMarked on sample.Scope.Unmarked.Unmarked(java.lang.String)"),
        child);
    assertTrue(child.contains("implied by @NullMarked on sample.Scope.Unmarked.marked()"), child);
    assertTrue(child.contains("throws IOException"), child);
    assertTrue(child.contains("@NonNull U explicit"), child);
    assertFalse(child.contains("implied by @NullMarked on sample.Scope)"), child);
  }

  @Test
  void rendersNestedAnnotationValuesAndDefaults(@TempDir Path directory) throws Exception {
    var result =
        Javadoc.run(
            directory,
            Map.of(
                "sample/Rules.java",
                """
                package sample;
                import java.lang.annotation.Documented;

                /** A declaration that carries structured metadata. */
                @Rules.Config(value = {@Rules.Item(String.class), @Rules.Item(int.class)}, mode = Rules.Mode.SAFE)
                public class Rules {
                  @Documented
                  public @interface Config {
                    Item[] value() default {@Item(Object.class)};
                    Mode mode();
                  }
                  public @interface Item { Class<?> value(); }
                  public enum Mode { SAFE }
                }
                """),
            List.of("--problems", "warning"));
    assertTrue(result.ok(), result::toString);
    var page = result.page("sample/Rules.md");
    var config = result.page("sample/Rules.Config.md");
    assertTrue(
        page.contains(
            "@Rules.Config(value = {@Rules.Item(String.class), @Rules.Item(int.class)}, mode ="
                + " Rules.Mode.SAFE)"),
        page);
    assertTrue(config.contains("default {@Rules.Item(Object.class)}"), config);
    assertTrue(config.contains("implied by Java’s rules for annotation elements"), config);
  }

  @Test
  void rejectsInvalidSpecialAnnotationOptions(@TempDir Path directory) throws Exception {
    var sources = Map.of("sample/Example.java", "package sample; public class Example {}");
    for (var entry :
        List.of(
            "missing-separator",
            "Unqualified=label",
            "sample.Bad-Name=label",
            "sample.Empty=",
            "sample.Multiline=first\nsecond")) {
      var result =
          Javadoc.run(directory, sources, List.of("--model-only", "--special-annotation", entry));
      assertFalse(result.ok(), entry);
    }
  }

  @Test
  void readsExplicitDeclarationQualifiersForKotlinMetadata(@TempDir Path directory)
      throws Exception {
    var result =
        Javadoc.run(
            directory,
            Map.of(
                "org/jspecify/annotations/NullMarked.java",
                    """
                    package org.jspecify.annotations;
                    public @interface NullMarked {}
                    """,
                "kotlin/Metadata.java",
                    """
                    package kotlin;
                    public @interface Metadata {}
                    """,
                "org/jetbrains/annotations/Nullable.java",
                    """
                    package org.jetbrains.annotations;
                    @java.lang.annotation.Target({java.lang.annotation.ElementType.METHOD,
                        java.lang.annotation.ElementType.PARAMETER})
                    public @interface Nullable {}
                    """,
                "org/jetbrains/annotations/NotNull.java",
                    """
                    package org.jetbrains.annotations;
                    @java.lang.annotation.Target(java.lang.annotation.ElementType.METHOD)
                    public @interface NotNull {}
                    """,
                "sample/package-info.java",
                    """
                    @org.jspecify.annotations.NullMarked
                    package sample;
                    """,
                "sample/KotlinApi.java",
                    """
                    package sample;
                    import org.jetbrains.annotations.*;
                    @kotlin.Metadata
                    public interface KotlinApi {
                      /** @return a platform value */
                      String platform();
                      /**
                       * @param input an optional value
                       * @return the input or null
                       */
                      @Nullable String lookup(@Nullable String input);
                      /** @return a known value */
                      @NotNull String known();
                    }
                    """),
            List.of("--problems", "warning"));
    assertTrue(result.ok(), result::toString);
    var page = result.page("sample/KotlinApi.md");
    assertTrue(page.contains("Returns `String` (nullable):"), page);
    assertTrue(page.contains("`input` `String` (nullable):"), page);
    assertTrue(page.contains("Returns `String` (non-null):"), page);
    assertFalse(page.contains("implied by") || page.contains("in this null-marked scope"), page);
  }
}
