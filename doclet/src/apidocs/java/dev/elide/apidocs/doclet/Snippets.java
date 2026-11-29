package dev.elide.apidocs.doclet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import javax.lang.model.element.PackageElement;
import javax.tools.JavaFileManager;
import javax.tools.StandardLocation;

/**
 * External {@code {@snippet}} sources and snippet markup, as the standard doclet reads them.
 *
 * <p>A {@code file} or {@code class} attribute names a file in the {@code snippet-files} directory
 * of the documented package's source, or below a {@code --snippet-path} root. {@code class=a.b.C}
 * is {@code a/b/C.java}. A {@code region} selects the lines between {@code @start region=name} and
 * its {@code @end}. Markup comments ({@code // @start}, {@code @end}, {@code @highlight}, {@code
 * @replace}, {@code @link}) are removed from the text; {@code @replace} applies its replacement.
 */
final class Snippets {
  private static final Pattern MARKUP =
      Pattern.compile("(?://|#)\\s*(@(?:start|end|highlight|replace|link)\\b.*)$");
  private static final Pattern TAG =
      Pattern.compile("@([a-z]+)((?:\\s+[a-zA-Z]+\\s*=\\s*" + "(?:\"[^\"]*\"|'[^']*'|[^\\s@]+))*)");
  private static final Pattern ATTRIBUTE =
      Pattern.compile("([a-zA-Z]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s@]+))");

  private final JavaFileManager files;
  private final List<Path> path;

  /**
   * @param files the file manager that finds {@code snippet-files} beside the sources, or {@code
   *     null}
   * @param path the {@code --snippet-path} roots
   */
  Snippets(JavaFileManager files, List<Path> path) {
    this.files = files;
    this.path = List.copyOf(path);
  }

  /** {@code --snippet-path}'s value as roots. */
  static List<Path> parsePath(String value) {
    List<Path> roots = new ArrayList<>();
    for (var entry : value.split(Pattern.quote(java.io.File.pathSeparator))) {
      if (!entry.isBlank()) roots.add(Path.of(entry));
    }
    return roots;
  }

  /** The path below a root that {@code class=name} names. */
  static String classFile(String name) {
    return name.replace('.', '/') + ".java";
  }

  /**
   * The text of the external snippet {@code file} for a declaration in {@code pkg}.
   *
   * @return the file's text, or {@code null} when no root has it
   */
  String read(PackageElement pkg, String file) throws IOException {
    if (file.isBlank() || file.startsWith("/") || List.of(file.split("/")).contains("..")) {
      return null;
    }
    if (files != null && pkg != null) {
      try {
        var object =
            files.getFileForInput(
                StandardLocation.SOURCE_PATH,
                pkg.getQualifiedName().toString(),
                "snippet-files/" + file);
        if (object != null) return object.getCharContent(true).toString();
      } catch (IOException | IllegalArgumentException | IllegalStateException e) {
        // Not in the source path's snippet-files; try the snippet path.
      }
    }
    for (var root : path) {
      try {
        var candidate = root.resolve(file);
        if (Files.isRegularFile(candidate)) {
          return Files.readString(candidate, StandardCharsets.UTF_8);
        }
      } catch (InvalidPathException e) {
        return null;
      }
    }
    return null;
  }

  /** The language a file name suggests, or {@code null}. */
  static String language(String file) {
    int dot = file.lastIndexOf('.');
    if (dot < 0 || dot == file.length() - 1) return null;
    var extension = file.substring(dot + 1);
    return extension.equals("java") || extension.equals("properties") ? extension : null;
  }

  /**
   * {@code text} with its markup applied, restricted to {@code region} when it is not null.
   *
   * @throws IllegalArgumentException when the region does not exist
   */
  static String process(String text, String region) {
    List<String> out = new ArrayList<>();
    List<String> open = new ArrayList<>();
    boolean found = region == null;
    boolean inside = region == null;
    List<Map<String, String>> pendingReplacements = new ArrayList<>();
    for (var raw : text.replace("\r\n", "\n").split("\n", -1)) {
      var line = raw;
      List<Map<String, String>> replacements = new ArrayList<>(pendingReplacements);
      pendingReplacements.clear();
      boolean markupOnly = false;
      boolean endsRegion = false;
      Matcher markup = MARKUP.matcher(line);
      if (markup.find()) {
        var comment = markup.group(1).strip();
        boolean nextLine = comment.endsWith(":");
        if (nextLine) comment = comment.substring(0, comment.length() - 1);
        var tags = TAG.matcher(comment);
        while (tags.find()) {
          var name = tags.group(1);
          var attributes = attributes(tags.group(2));
          switch (name) {
            case "start" -> {
              var started = attributes.get("region");
              open.add(started);
              if (region != null && region.equals(started)) {
                found = true;
                inside = true;
              }
            }
            case "end" -> {
              var ended = attributes.get("region");
              String closed;
              if (ended == null) {
                closed = open.isEmpty() ? null : open.removeLast();
              } else {
                closed = ended;
                open.remove(ended);
              }
              if (region != null && region.equals(closed)) endsRegion = true;
            }
            case "replace" -> (nextLine ? pendingReplacements : replacements).add(attributes);
            default -> {
              // @highlight and @link only change presentation.
            }
          }
        }
        line = line.substring(0, markup.start());
        markupOnly = line.isBlank();
        line = line.stripTrailing();
      }
      if (inside && !markupOnly) {
        boolean emptied = false;
        for (var replacement : replacements) {
          var before = line;
          line = replace(line, replacement);
          if (!before.isEmpty()
              && line.isBlank()
              && replacement.getOrDefault("replacement", "").isEmpty()) {
            emptied = true;
          }
        }
        if (!emptied) out.add(line);
      }
      if (endsRegion) inside = false;
    }
    if (!found) throw new IllegalArgumentException("no region named " + region);
    return Comments.dedent(String.join("\n", out));
  }

  private static String replace(String line, Map<String, String> attributes) {
    var replacement = attributes.getOrDefault("replacement", "");
    if (attributes.containsKey("substring")) {
      return line.replace(attributes.get("substring"), replacement);
    }
    try {
      var regex = attributes.getOrDefault("regex", ".*");
      return Pattern.compile(regex).matcher(line).replaceAll(Matcher.quoteReplacement(replacement));
    } catch (PatternSyntaxException e) {
      return line;
    }
  }

  private static Map<String, String> attributes(String text) {
    Map<String, String> map = new LinkedHashMap<>();
    var matcher = ATTRIBUTE.matcher(text);
    while (matcher.find()) {
      var value =
          matcher.group(2) != null
              ? matcher.group(2)
              : matcher.group(3) != null ? matcher.group(3) : matcher.group(4);
      map.put(matcher.group(1), value);
    }
    return map;
  }
}
