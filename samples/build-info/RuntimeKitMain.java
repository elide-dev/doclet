package example.runtime;

import java.util.Map;

/** Runs the gallery's Native Image sample. */
public final class RuntimeKitMain {
  private RuntimeKitMain() {}

  /**
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    var catalog = new PlanCatalog(Map.of("demo", BuildPlan.defaults("example.Main")));
    System.out.println(catalog.find("demo").mainClass());
  }
}
