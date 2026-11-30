package example.runtime;

import java.util.List;
import java.util.Map;
import net.jcip.annotations.ThreadSafe;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullUnmarked;
import org.jspecify.annotations.Nullable;

/**
 * Looks up immutable build plans by name.
 *
 * {@snippet file="CatalogExample.java" region="lookup"}
 *
 * @see BuildPlan
 * @since 1.0
 */
@ThreadSafe
public final class PlanCatalog {
  /** The catalog format version. */
  public static final int FORMAT_VERSION = 1;

  private final Map<String, BuildPlan> plans;

  /**
   * Creates a catalog from a snapshot of the supplied plans.
   *
   * @param plans the named plans to copy
   */
  public PlanCatalog(Map<String, BuildPlan> plans) {
    this.plans = Map.copyOf(plans);
  }

  /// Looks up the plan associated with a name.
  ///
  /// @param name the catalog key
  /// @return the matching plan, or null on a miss
  /// @apiNote Use {@link #names()} to list the available keys.
  /// @implSpec Lookup does not modify the catalog.
  /// @implNote Keys are compared using {@link String#equals(Object)}.
  @HotPath
  public @Nullable BuildPlan find(String name) {
    return plans.get(name);
  }

  /**
   * Returns the available keys in sorted order.
   *
   * @return the keys, which are non-null
   */
  public List<@NonNull String> names() {
    return plans.keySet().stream().sorted().toList();
  }

  /**
   * Returns a plan through the legacy lookup contract.
   *
   * @param name the catalog key
   * @return the lookup result
   * @deprecated Use {@link #find(String)} for an explicit nullness contract.
   */
  @NullUnmarked
  @Deprecated(since = "1.0", forRemoval = true)
  public BuildPlan lookup(String name) {
    return find(name);
  }
}
