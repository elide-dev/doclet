package dev.elide.apidocs.render;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

/** Extracts totals from common test and coverage reports. */
final class AttachmentSummary {
  private AttachmentSummary() {}

  static Map<String, String> read(String kind, Path file) throws IOException {
    if (!file.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".xml")
        || !(kind.equals("junit") || kind.equals("coverage"))) {
      return Map.of();
    }
    var factory = DocumentBuilderFactory.newInstance();
    try (var input = Files.newInputStream(file)) {
      factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
      factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
      factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
      factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
      factory.setExpandEntityReferences(false);
      var builder = factory.newDocumentBuilder();
      builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler());
      var root = builder.parse(input).getDocumentElement();
      return kind.equals("junit") ? junit(root) : coverage(root);
    } catch (ParserConfigurationException | SAXException | NumberFormatException e) {
      throw new IOException(
          "Cannot summarize " + kind + " attachment " + file + ": " + e.getMessage(), e);
    }
  }

  private static Map<String, String> junit(Element root) {
    if (!root.getTagName().equals("testsuite") && !root.getTagName().equals("testsuites")) {
      return Map.of();
    }
    return Map.of(
        "Tests", Long.toString(total(root, "tests", null)),
        "Failures", Long.toString(total(root, "failures", "failure")),
        "Errors", Long.toString(total(root, "errors", "error")),
        "Skipped", Long.toString(total(root, "skipped", "skipped")));
  }

  private static long total(Element suite, String attribute, String marker) {
    if (suite.hasAttribute(attribute)) return Long.parseLong(suite.getAttribute(attribute));
    return children(suite)
        .mapToLong(child ->
            switch (child.getTagName()) {
              case "testsuite" -> total(child, attribute, marker);
              case "testcase" ->
                  marker == null || children(child).anyMatch(e -> e.getTagName().equals(marker))
                      ? 1
                      : 0;
              default -> 0;
            })
        .sum();
  }

  private static Map<String, String> coverage(Element root) {
    if (root.getTagName().equals("coverage")
        && root.hasAttribute("lines-covered")
        && root.hasAttribute("lines-valid")) {
      return Map.of(
          "Lines covered",
          root.getAttribute("lines-covered") + " / " + root.getAttribute("lines-valid"));
    }
    var metrics = new TreeMap<String, String>();
    if (root.getTagName().equals("report")) {
      children(root)
          .filter(e -> e.getTagName().equals("counter"))
          .forEach(counter -> {
            String label =
                switch (counter.getAttribute("type")) {
                  case "LINE" -> "Lines covered";
                  case "BRANCH" -> "Branches covered";
                  case "INSTRUCTION" -> "Instructions covered";
                  default -> null;
                };
            if (label != null) {
              long covered = Long.parseLong(counter.getAttribute("covered"));
              long missed = Long.parseLong(counter.getAttribute("missed"));
              metrics.put(label, covered + " / " + (covered + missed));
            }
          });
    }
    return metrics;
  }

  private static Stream<Element> children(Element element) {
    return Stream.iterate(element.getFirstChild(), node -> node != null, Node::getNextSibling)
        .filter(Element.class::isInstance)
        .map(Element.class::cast);
  }
}
