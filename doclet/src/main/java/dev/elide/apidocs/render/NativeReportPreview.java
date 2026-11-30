package dev.elide.apidocs.render;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Keeps the report inside a sandbox even when a reader opens the preview URL directly. */
final class NativeReportPreview {
  private NativeReportPreview() {}

  private static final String START =
      """
      <!doctype html>
      <html lang="en">
      <meta charset="utf-8">
      <meta name="viewport" content="width=device-width, initial-scale=1">
      <meta http-equiv="Content-Security-Policy" content="default-src 'none'; frame-src about:;
      base-uri 'none'; form-action 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline';
      img-src data: blob:; font-src data:; worker-src blob:">
      <title>Native Image build report</title>
      <style>body{margin:0}iframe{display:block;border:0;width:100%;height:100vh}</style>
      <iframe title="Native Image build report" sandbox="allow-scripts" srcdoc=\
      """
          + '\'';

  static void write(Path input, Path output) throws IOException {
    // Keep the report inert in the outer document. Single quotes avoid expanding the many
    // double quotes in GraalVM's embedded JSON.
    try (var source = Files.newBufferedReader(input);
        var target = Files.newBufferedWriter(output)) {
      target.write(START);
      var buffer = new char[8192];
      for (int count; (count = source.read(buffer)) != -1; ) {
        int start = 0;
        for (int i = 0; i < count; i++) {
          String escaped =
              switch (buffer[i]) {
                case '&' -> "&amp;";
                case '\'' -> "&#39;";
                case '<' -> "&lt;";
                case '>' -> "&gt;";
                default -> null;
              };
          if (escaped != null) {
            target.write(buffer, start, i - start);
            target.write(escaped);
            start = i + 1;
          }
        }
        target.write(buffer, start, count - start);
      }
      target.write('\'');
      target.write("></iframe>\n");
    }
  }
}
