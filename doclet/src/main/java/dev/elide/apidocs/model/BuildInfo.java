package dev.elide.apidocs.model;

import java.util.List;
import java.util.Map;

/** Optional build inputs published alongside the API reference. */
public record BuildInfo(
    List<NativeConfig> nativeConfigs,
    List<Attachment> attachments,
    List<Artifact> artifacts,
    Map<String, List<ClassFile>> classes) {

  public record NativeConfig(
      String name,
      String artifact,
      String json,
      Map<String, String> properties,
      List<String> features,
      List<String> featureProviders) {}

  public record Attachment(
      String kind, String name, String file, Map<String, String> summary, String preview) {}

  public record Artifact(
      String id,
      String name,
      String format,
      List<JavaModule> modules,
      boolean multiRelease,
      List<Integer> releases) {}

  public record JavaModule(
      String name,
      Integer release,
      String version,
      boolean open,
      String mainClass,
      List<String> requires,
      List<String> exports,
      List<String> opens,
      List<String> uses,
      List<String> provides) {}

  /** The class-file header for one occurrence of a documented type. */
  public record ClassFile(String artifact, Integer release, int major, int minor) {}
}
