package example;

/// Generates a **greeting** through the Elide Javadoc launcher.
public interface Greeting {
  /// Returns a greeting for the supplied name.
  ///
  /// @param name the person to greet
  /// @return the greeting text
  String greet(String name);
}
