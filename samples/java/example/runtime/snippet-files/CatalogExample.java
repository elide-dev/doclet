import example.runtime.BuildPlan;
import example.runtime.PlanCatalog;
import java.util.Map;

class CatalogExample {
  void lookup() {
    // @start region="lookup"
    var catalog = new PlanCatalog(Map.of("app", BuildPlan.defaults("example.Main")));
    var plan = catalog.find("app");
    // @end region="lookup"
  }
}
