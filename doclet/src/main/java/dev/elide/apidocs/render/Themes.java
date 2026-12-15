/*
 * Copyright (c) 2026 Elide Technologies, Inc.
 * SPDX-License-Identifier: Apache-2.0 OR MIT
 */

package dev.elide.apidocs.render;

import dev.elide.apidocs.model.Json;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The themes carried in the jar under {@value #PREFIX}. Wherever a theme file is accepted (the
 * doclet's {@code --theme}, the Gradle and Maven plugins, the Dokka plugin), the bare name of a
 * built-in theme selects it instead. A path to an existing file always wins over a name.
 *
 * <p>A theme file can also start from a built-in theme with {@code "extends": "<name>"}. Its own
 * members replace the built-in theme's, except that {@code tokens.light}, {@code tokens.dark},
 * {@code annotations} and {@code links} merge member by member, the way the renderer merges its own
 * presets. A file that extends a renderer preset ({@code neutral} or {@code elide}) is passed to
 * the renderer unchanged.
 */
public final class Themes {
  /** Where the built-in themes live on the class path. */
  public static final String PREFIX = "dev/elide/apidocs/themes/";

  /** The built-in themes, by the name that selects them. */
  private static final List<String> BUILT_IN = List.of("graalvm");

  /** The renderer's own presets, which it resolves and merges itself. */
  private static final List<String> PRESETS = List.of("elide", "neutral");

  private Themes() {}

  /** The names of the built-in themes. */
  public static List<String> names() {
    return java.util.stream.Stream.concat(BUILT_IN.stream(), PRESETS.stream()).toList();
  }

  /** Whether {@code value} names a built-in theme. */
  public static boolean isBuiltIn(String value) {
    return value != null && (BUILT_IN.contains(value) || PRESETS.contains(value));
  }

  /**
   * The theme file to render with.
   *
   * @param theme a theme file, the name of a built-in theme, or {@code null} for none
   * @param directory a directory to write the resolved theme into
   * @return {@code theme} itself when it is a file that extends no built-in theme, otherwise a file
   *     in {@code directory}; {@code null} when {@code theme} is
   * @throws NoSuchFileException when {@code theme} is neither a file nor a built-in theme
   */
  public static Path resolve(Path theme, Path directory) throws IOException {
    if (theme == null) return null;
    if (Files.isRegularFile(theme)) {
      var text = Files.readString(theme, StandardCharsets.UTF_8);
      if (!text.contains("\"extends\"")) return theme;
      Object parsed;
      try {
        parsed = Json.read(text);
      } catch (IllegalArgumentException e) {
        throw new IOException("Cannot read the theme " + theme + ": " + e.getMessage(), e);
      }
      if (!(parsed instanceof Map<?, ?> map)
          || !(map.get("extends") instanceof String base)
          || !BUILT_IN.contains(base)) {
        return theme;
      }
      @SuppressWarnings("unchecked")
      var own = (Map<String, Object>) map;
      var merged = merge(builtIn(base), own);
      return Files.writeString(
          directory.resolve("theme.json"), write(merged), StandardCharsets.UTF_8);
    }
    var name = theme.toString();
    if (PRESETS.contains(name)) {
      // The renderer carries the preset: a theme that extends it and changes nothing selects it.
      return Files.writeString(
          directory.resolve("theme-" + name + ".json"),
          "{\"extends\":\"" + name + "\"}",
          StandardCharsets.UTF_8);
    }
    if (BUILT_IN.contains(name)) {
      try (var in = open(name)) {
        var file = directory.resolve("theme-" + name + ".json");
        Files.copy(in, file);
        return file;
      }
    }
    throw new NoSuchFileException(
        theme.toString(),
        null,
        "no such theme file or built-in theme; the built-in themes are "
            + String.join(", ", names()));
  }

  private static InputStream open(String name) {
    var in = Themes.class.getClassLoader().getResourceAsStream(PREFIX + name + ".json");
    if (in == null) {
      throw new IllegalStateException("This build carries no " + name + " theme");
    }
    return in;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> builtIn(String name) throws IOException {
    try (var in = open(name)) {
      return (Map<String, Object>) Json.read(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }
  }

  /** {@code own} over {@code base}; {@code own}'s {@code extends} is used up. */
  @SuppressWarnings("unchecked")
  static Map<String, Object> merge(Map<String, Object> base, Map<String, Object> own) {
    var merged = new LinkedHashMap<>(base);
    for (var entry : own.entrySet()) {
      var key = entry.getKey();
      if (key.equals("extends")) continue;
      var value = entry.getValue();
      if ((key.equals("tokens") || key.equals("annotations") || key.equals("links"))
          && value instanceof Map<?, ?> ownGroup
          && base.get(key) instanceof Map<?, ?> baseGroup) {
        var group = new LinkedHashMap<>((Map<String, Object>) baseGroup);
        for (var member : ((Map<String, Object>) ownGroup).entrySet()) {
          if ((key.equals("tokens") || key.equals("annotations"))
              && member.getValue() instanceof Map<?, ?> ownMembers
              && group.get(member.getKey()) instanceof Map<?, ?> baseMembers) {
            var members = new LinkedHashMap<>((Map<String, Object>) baseMembers);
            members.putAll((Map<String, Object>) ownMembers);
            group.put(member.getKey(), members);
          } else {
            group.put(member.getKey(), member.getValue());
          }
        }
        merged.put(key, group);
      } else {
        merged.put(key, value);
      }
    }
    return merged;
  }

  /** {@code value} as JSON, keeping {@code null} and {@code false} members. */
  static String write(Object value) {
    var out = new StringBuilder();
    write(value, out);
    return out.append('\n').toString();
  }

  private static void write(Object value, StringBuilder out) {
    if (value == null || value instanceof Boolean || value instanceof Number) {
      out.append(value);
    } else if (value instanceof String s) {
      out.append('"');
      for (int i = 0; i < s.length(); i++) {
        char c = s.charAt(i);
        switch (c) {
          case '"' -> out.append("\\\"");
          case '\\' -> out.append("\\\\");
          case '\n' -> out.append("\\n");
          case '\r' -> out.append("\\r");
          case '\t' -> out.append("\\t");
          default -> {
            if (c < 0x20) out.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
            else out.append(c);
          }
        }
      }
      out.append('"');
    } else if (value instanceof List<?> list) {
      out.append('[');
      for (int i = 0; i < list.size(); i++) {
        if (i > 0) out.append(',');
        write(list.get(i), out);
      }
      out.append(']');
    } else if (value instanceof Map<?, ?> map) {
      out.append('{');
      boolean first = true;
      for (var entry : map.entrySet()) {
        if (!first) out.append(',');
        first = false;
        write(entry.getKey(), out);
        out.append(':');
        write(entry.getValue(), out);
      }
      out.append('}');
    } else {
      throw new IllegalArgumentException("Not a JSON value: " + value.getClass().getName());
    }
  }
}
