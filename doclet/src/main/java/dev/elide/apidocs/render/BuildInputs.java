package dev.elide.apidocs.render;

import dev.elide.apidocs.model.Api;
import dev.elide.apidocs.model.BuildInfo;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.jar.Manifest;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Reads explicitly configured build outputs without loading or executing any classes. */
public final class BuildInputs {
  private static final String DOWNLOADS = "build-info/downloads";
  private static final String PREVIEWS = "build-info/previews";
  private static final String NATIVE_ROOT = "META-INF/native-image/";
  private static final String FEATURE_SERVICE =
      "com.oracle.svm.core.feature.AutomaticallyRegisteredFeatureServiceRegistration";
  private static final String FEATURE_SERVICE_PATH = "META-INF/services/" + FEATURE_SERVICE;
  private static final Set<String> NATIVE_FILES =
      Set.of(
          "native-image.properties",
          "reachability-metadata.json",
          "reflect-config.json",
          "reflection-config.json",
          "jni-config.json",
          "resource-config.json",
          "proxy-config.json",
          "serialization-config.json",
          "serialization-deny-config.json",
          "predefined-classes-config.json",
          "foreign-config.json");
  private static final Pattern VERSIONED = Pattern.compile("META-INF/versions/([1-9][0-9]*)/(.+)");
  private static final Pattern FEATURE =
      Pattern.compile("(?:^|\\s)(?:--features(?:=|\\s+)|-H:Features=)([^\\s]+)");
  private static final Pattern SAFE_KIND = Pattern.compile("[a-z][a-z0-9]*(?:-[a-z0-9]+)*");

  private final List<Path> metadata = new ArrayList<>();
  private final List<Path> artifacts = new ArrayList<>();
  private final List<Sidecar> sidecars = new ArrayList<>();

  public void metadata(Path file) {
    metadata.add(file);
  }

  public void artifact(Path file) {
    artifacts.add(file);
  }

  public void attachment(String kind, Path file) {
    if (!SAFE_KIND.matcher(kind).matches()) {
      throw new IllegalArgumentException("Expected an attachment kind such as junit or sbom");
    }
    sidecars.add(new Sidecar(kind, file));
  }

  /** Adds build facts and portable attachment paths to the model. */
  public Api.Model apply(Api.Model model) throws IOException {
    if (metadata.isEmpty() && artifacts.isEmpty() && sidecars.isEmpty()) return model;
    var nativeConfigs = new ArrayList<BuildInfo.NativeConfig>();
    for (Path file : metadata) {
      try (var stream = Files.newInputStream(file)) {
        nativeConfigs.add(nativeConfig(file.getFileName().toString(), null, stream));
      } catch (IOException | IllegalArgumentException e) {
        throw new IOException("Cannot read GraalVM metadata " + file + ": " + e.getMessage(), e);
      }
    }

    var documented = new LinkedHashMap<String, String>();
    for (var pkg : model.packages()) {
      String prefix = pkg.name().isEmpty() ? "" : pkg.name().replace('.', '/') + "/";
      for (var type : pkg.types()) {
        documented.put(prefix + type.name().replace('.', '$') + ".class", type.id());
      }
    }
    var indexed = new TreeMap<String, List<BuildInfo.ClassFile>>();
    var archives = new ArrayList<BuildInfo.Artifact>();
    for (Path file : artifacts) {
      try {
        inspect(
            file,
            "artifact-" + (archives.size() + 1),
            documented,
            indexed,
            archives,
            nativeConfigs);
      } catch (IOException | IllegalArgumentException e) {
        throw new IOException("Cannot inspect JVM artifact " + file + ": " + e.getMessage(), e);
      }
    }

    var order = new HashMap<String, Integer>();
    for (int i = 0; i < archives.size(); i++) order.put(archives.get(i).id(), i);
    var classOrder =
        Comparator.comparingInt((BuildInfo.ClassFile c) -> order.get(c.artifact()))
            .thenComparingInt(c -> c.release() == null ? 0 : c.release());
    indexed.values().forEach(entries -> entries.sort(classOrder));

    var attachments = new ArrayList<BuildInfo.Attachment>();
    for (Sidecar sidecar : sidecars) {
      if (!Files.isRegularFile(sidecar.file())) {
        throw new IOException("Attachment is not a regular file: " + sidecar.file());
      }
      var summary = AttachmentSummary.read(sidecar.kind(), sidecar.file());
      int index = attachments.size();
      attachments.add(
          new BuildInfo.Attachment(
              sidecar.kind(),
              sidecar.name(),
              attachmentFile(index),
              summary,
              sidecar.hasPreview() ? previewFile(index) : null));
    }
    return model.withBuild(new BuildInfo(nativeConfigs, attachments, archives, indexed));
  }

  /**
   * Packages each sidecar with its original filename and bytes, including active formats like HTML.
   */
  void stageAttachments(Path assets) throws IOException {
    for (int i = 0; i < sidecars.size(); i++) {
      var sidecar = sidecars.get(i);
      var target = assets.resolve(attachmentFile(i));
      Files.createDirectories(target.getParent());
      try (var zip = new ZipOutputStream(Files.newOutputStream(target))) {
        String name = sidecar.name().replace('\\', '_');
        var entry = new ZipEntry(name);
        entry.setTimeLocal(java.time.LocalDateTime.of(1980, 1, 1, 0, 0));
        zip.putNextEntry(entry);
        Files.copy(sidecar.file(), zip);
        zip.closeEntry();
      }
      if (sidecar.hasPreview()) {
        Path preview = assets.resolve(previewFile(i));
        Files.createDirectories(preview.getParent());
        NativeReportPreview.write(sidecar.file(), preview);
      }
    }
  }

  private static String attachmentFile(int index) {
    return DOWNLOADS + "/attachment-" + (index + 1) + ".zip";
  }

  private static String previewFile(int index) {
    return PREVIEWS + "/report-" + (index + 1) + ".html";
  }

  private record Sidecar(String kind, Path file) {
    boolean hasPreview() {
      String filename = name().toLowerCase(java.util.Locale.ROOT);
      return kind.equals("native-image")
          && (filename.endsWith(".html") || filename.endsWith(".htm"));
    }

    String name() {
      return file.getFileName().toString();
    }
  }

  private static BuildInfo.NativeConfig nativeConfig(String name, String artifact, InputStream in)
      throws IOException {
    if (name.endsWith(".json")) {
      return new BuildInfo.NativeConfig(
          name,
          artifact,
          new String(in.readAllBytes(), StandardCharsets.UTF_8),
          Map.of(),
          List.of(),
          List.of());
    }
    if (!name.endsWith(".properties")) {
      throw new IOException("Expected a .json or .properties file");
    }
    var props = new Properties();
    props.load(in);
    var values = new TreeMap<String, String>();
    props.stringPropertyNames().forEach(key -> values.put(key, props.getProperty(key)));
    var features = new TreeSet<String>();
    var matcher = FEATURE.matcher(values.getOrDefault("Args", ""));
    while (matcher.find()) {
      for (String feature : matcher.group(1).replace("\"", "").replace("'", "").split(",")) {
        if (!feature.isBlank()) features.add(feature);
      }
    }
    return new BuildInfo.NativeConfig(
        name, artifact, null, values, List.copyOf(features), List.of());
  }

  private static void inspect(
      Path file,
      String id,
      Map<String, String> documented,
      Map<String, List<BuildInfo.ClassFile>> indexed,
      List<BuildInfo.Artifact> artifacts,
      List<BuildInfo.NativeConfig> nativeConfigs)
      throws IOException {
    var filename = file.toAbsolutePath().normalize().getFileName();
    String name = filename == null ? file.toString() : filename.toString();
    var modules = new ArrayList<BuildInfo.JavaModule>();
    var releases = new TreeSet<Integer>();
    if (Files.isDirectory(file)) {
      for (var entry : documented.entrySet()) {
        Path target = file.resolve(entry.getKey());
        if (Files.isRegularFile(target)) {
          try (var stream = Files.newInputStream(target)) {
            index(stream, id, null, entry.getValue(), indexed);
          }
        }
      }
      var descriptor = file.resolve("module-info.class");
      if (Files.isRegularFile(descriptor)) {
        try (var stream = Files.newInputStream(descriptor)) {
          modules.add(module(stream, id, null, nativeConfigs));
        }
      }
      Path nativeRoot = file.resolve(NATIVE_ROOT);
      if (Files.isDirectory(nativeRoot)) {
        try (var contents = Files.walk(nativeRoot)) {
          for (Path entry :
              contents
                  .filter(Files::isRegularFile)
                  .filter(path -> NATIVE_FILES.contains(path.getFileName().toString()))
                  .sorted()
                  .toList()) {
            try (var stream = Files.newInputStream(entry)) {
              nativeConfigs.add(
                  nativeConfig(
                      file.relativize(entry).toString().replace(java.io.File.separatorChar, '/'),
                      id,
                      stream));
            }
          }
        }
      }
      Path service = file.resolve(FEATURE_SERVICE_PATH);
      if (Files.isRegularFile(service)) {
        try (var stream = Files.newInputStream(service)) {
          addFeatureService(stream, id, nativeConfigs);
        }
      }
      artifacts.add(new BuildInfo.Artifact(id, name, "classes", modules, false, List.of()));
      return;
    }

    boolean jmod = name.endsWith(".jmod");
    if (!jmod && !name.endsWith(".jar"))
      throw new IOException("Expected a JAR, JMOD or class directory");
    try (var zip = new ZipFile(file.toFile())) {
      boolean multiRelease = !jmod && isMultiRelease(zip);
      for (var entry :
          zip.stream()
              .filter(e -> !e.isDirectory())
              .sorted(Comparator.comparing(ZipEntry::getName))
              .toList()) {
        String path = entry.getName();
        if (!jmod && path.equals(FEATURE_SERVICE_PATH)) {
          try (var stream = zip.getInputStream(entry)) {
            addFeatureService(stream, id, nativeConfigs);
          }
          continue;
        }
        if (!jmod && path.startsWith(NATIVE_ROOT)) {
          if (NATIVE_FILES.contains(path.substring(path.lastIndexOf('/') + 1))) {
            try (var stream = zip.getInputStream(entry)) {
              nativeConfigs.add(nativeConfig(path, id, stream));
            }
          }
          continue;
        }
        Integer release = null;
        if (jmod) {
          if (!path.startsWith("classes/")) continue;
          path = path.substring("classes/".length());
        } else {
          var versioned = VERSIONED.matcher(path);
          if (versioned.matches()) {
            try {
              release = Integer.valueOf(versioned.group(1));
            } catch (NumberFormatException e) {
              continue;
            }
            if (release < 9) continue;
            releases.add(release);
            if (!multiRelease) continue;
            path = versioned.group(2);
          }
        }
        if (path.equals("module-info.class")) {
          try (var stream = zip.getInputStream(entry)) {
            modules.add(module(stream, id, release, nativeConfigs));
          }
        } else if (documented.containsKey(path)) {
          try (var stream = zip.getInputStream(entry)) {
            index(stream, id, release, documented.get(path), indexed);
          }
        }
      }
      modules.sort(Comparator.comparingInt(m -> m.release() == null ? 0 : m.release()));
      artifacts.add(
          new BuildInfo.Artifact(
              id, name, jmod ? "jmod" : "jar", modules, multiRelease, List.copyOf(releases)));
    }
  }

  private static boolean isMultiRelease(ZipFile zip) throws IOException {
    var entry = zip.getEntry("META-INF/MANIFEST.MF");
    if (entry == null) return false;
    try (var stream = zip.getInputStream(entry)) {
      return "true"
          .equalsIgnoreCase(new Manifest(stream).getMainAttributes().getValue("Multi-Release"));
    }
  }

  private static void index(
      InputStream in,
      String artifact,
      Integer release,
      String type,
      Map<String, List<BuildInfo.ClassFile>> indexed)
      throws IOException {
    var header = new DataInputStream(new BufferedInputStream(in));
    if (header.readInt() != 0xCAFEBABE) throw new IOException("Invalid class file for " + type);
    int minor = header.readUnsignedShort();
    int major = header.readUnsignedShort();
    if (major < 45) throw new IOException("Invalid class-file major version for " + type);
    indexed
        .computeIfAbsent(type, unused -> new ArrayList<>())
        .add(new BuildInfo.ClassFile(artifact, release, major, minor));
  }

  private static void addFeatureService(
      InputStream in, String artifact, List<BuildInfo.NativeConfig> nativeConfigs)
      throws IOException {
    var providers =
        new String(in.readAllBytes(), StandardCharsets.UTF_8)
            .lines()
            .map(line -> line.split("#", 2)[0].strip())
            .filter(line -> !line.isEmpty())
            .distinct()
            .toList();
    if (!providers.isEmpty()) {
      nativeConfigs.add(
          new BuildInfo.NativeConfig(
              FEATURE_SERVICE_PATH, artifact, null, Map.of(), List.of(), providers));
    }
  }

  private static BuildInfo.JavaModule module(
      InputStream in, String artifact, Integer release, List<BuildInfo.NativeConfig> nativeConfigs)
      throws IOException {
    var descriptor = ModuleDescriptor.read(in);
    for (var provider : descriptor.provides()) {
      if (provider.service().equals(FEATURE_SERVICE)) {
        String name =
            release == null
                ? "module-info.class"
                : "META-INF/versions/" + release + "/module-info.class";
        nativeConfigs.add(
            new BuildInfo.NativeConfig(
                name, artifact, null, Map.of(), List.of(), provider.providers()));
      }
    }
    return new BuildInfo.JavaModule(
        descriptor.name(),
        release,
        descriptor.rawVersion().orElse(null),
        descriptor.isOpen(),
        descriptor.mainClass().orElse(null),
        descriptor.requires().stream().map(Object::toString).sorted().toList(),
        descriptor.exports().stream()
            .map(e ->
                e.source()
                    + (e.isQualified()
                        ? " to " + String.join(", ", new TreeSet<>(e.targets()))
                        : ""))
            .sorted()
            .toList(),
        descriptor.opens().stream()
            .map(e ->
                e.source()
                    + (e.isQualified()
                        ? " to " + String.join(", ", new TreeSet<>(e.targets()))
                        : ""))
            .sorted()
            .toList(),
        descriptor.uses().stream().sorted().toList(),
        descriptor.provides().stream()
            .map(p -> p.service() + " with " + String.join(", ", p.providers()))
            .sorted()
            .toList());
  }
}
