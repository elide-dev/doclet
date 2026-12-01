# Elide Doclet

Publish a Java or Kotlin API as a static site. Readers can follow a method from its signature to its nullness contract, the JMOD that ships its class, and the guide that shows how to call it. The same build produces searchable HTML, Markdown, and a JSON model. Open the site from disk or deploy the output directory to a static host.

[Try the Runtime Kit feature tour](https://elide-dev.github.io/doclet/elide/guides/feature-tour.html) · [Browse the theme gallery](https://elide-dev.github.io/doclet/) · [Release notes](CHANGELOG.md)

## See what ships with your API

**Annotation contracts.** In the sample below, the package’s JSpecify `@NullMarked` default makes the lookup key non-null, while `@Nullable` on the result tells callers to handle a miss. The doclet tracks nested type uses and `@NullUnmarked` scopes, recognizes JCIP thread safety, Android thread restrictions and Error Prone return-value contracts, and lets you label your own annotations. Here, `@HotPath` appears as “latency-sensitive.”

[![Expanded PlanCatalog.find declaration with its implied non-null input, nullable return, and latency-sensitive badge](docs/previews/nullness.png)](https://elide-dev.github.io/doclet/elide/example/runtime/PlanCatalog.html#find%28java.lang.String%29)

**JARs, JMODs, and class directories.** Inspect a module’s exports and requirements, then follow a type’s artifact links to see exactly which bytecode ships. The sample maps the same API to a JMOD and a multi-release JAR with Java 17 base classes and Java 21 entries.

[![Runtime Kit JMOD descriptor expanded to show its java.base requirement and example.runtime export, below the multi-release JAR entry](docs/previews/jmod.png)](https://elide-dev.github.io/doclet/field-notes/build-info/jvm-artifacts.html#artifact-2)

**GraalVM Native Image.** Trace reachability registrations back to documented types, inspect `native-image.properties`, and open the original build report inside the reference. Attach the build’s CycloneDX SBOM, JUnit results, or coverage report alongside it.

[![Embedded GraalVM build report with its environment, code area, image heap, resources, and SBOM tabs](docs/previews/native-image.png)](https://elide-dev.github.io/doclet/graalvm/build-info/native-image.html)

## Generate your first site

Set `JAVA_HOME` to **JDK 21+** (**23+** for `///` Markdown comments) and put **Node.js or Bun** on PATH. The JAR includes the renderer. Your library can target an older Java release. [Gradle and Maven toolchains](docs/reference.md#build-tool-compatibility)

From this checkout, generate a complete reference for the example library with the released JAR. In your project, substitute your Java source path and root package.

```sh
version=0.7.0 # x-release-please-version
curl -fL "https://maven.elide.dev/dev/elide/elide-doclet/$version/elide-doclet-$version.jar" -o elide-doclet.jar
"$JAVA_HOME/bin/javadoc" -doclet dev.elide.doclet.ElideDoclet -docletpath elide-doclet.jar \
  -d build/docs --module-name catalogue --theme elide \
  -sourcepath tests/consumer/src/main/java -subpackages example
```

Open `build/docs/index.html` to browse the site. To look up an overload from the shell, search the Markdown or select its record from the declaration index. The record’s `href` points to that exact member.

```sh
rg 'Finds a book' build/docs/example/Example.md
jq 'select(.symbol == "example.Example.find(String)") | {signature, returns, href}' build/docs/contracts.ndjson
```

## Build plugins

### Gradle

Add the Elide Maven repository to `settings.gradle.kts` so Gradle can resolve the plugin.

```kotlin
pluginManagement {
    repositories {
        maven { url = uri("https://maven.elide.dev") }
        gradlePluginPortal()
    }
}
```

Apply the plugin in `build.gradle.kts`. It configures the Java plugin’s Javadoc tasks and supports Gradle’s configuration cache.

```kotlin
plugins {
    java
    id("dev.elide.doclet") version "0.7.0" // x-release-please-version
}
```

Run `./gradlew javadoc` and open `build/docs/javadoc/index.html`. To include your branding and Markdown guides, set `elideDoclet.theme=docs/theme.json` and `elideDoclet.guides=docs/guides` in `gradle.properties`.

### Maven

Add these elements to your POM. Run `mvn elide-doclet:javadoc` and open `target/reports/apidocs/index.html`. The execution below also generates the site during `mvn package`.

```xml
<pluginRepositories>
  <pluginRepository>
    <id>elide</id>
    <url>https://maven.elide.dev</url>
  </pluginRepository>
</pluginRepositories>
<build>
  <plugins>
    <plugin>
      <groupId>dev.elide</groupId>
      <artifactId>elide-doclet-maven-plugin</artifactId>
      <version>0.7.0</version><!-- x-release-please-version -->
      <executions>
        <execution><goals><goal>javadoc</goal></goals></execution>
      </executions>
    </plugin>
  </plugins>
</build>
```

### Dokka and Elide

For Kotlin/JVM, add `dev.elide:elide-doclet-dokka-plugin` at the doclet release version to Dokka’s plugin classpath from the Elide Maven repository. Use it with `dokka-base` and `analysis-kotlin-symbols` 2.3.0. It renders KDoc and Kotlin declarations into the same site formats as the Java frontend. The runnable example wires a JVM source set to the `reference` task. [Dokka build example](tests/dokka/build.gradle) · [Combined Java and Kotlin handbook](https://elide-dev.github.io/doclet/catalog/latest/guides/handbook/guides/runtime-greetings.html)

Elide users can pass the standalone JAR and doclet options through `elide javadoc --`. [Tested Elide invocation](scripts/smoke-test-elide)

## Add your build outputs

Once your build has produced its artifacts, pass their paths to Javadoc. For example, append these options to the standalone command, substituting paths from your build.

```sh
--jvm-artifact build/libs/catalogue.jar \
--jvm-artifact build/jmods/catalogue.jmod \
--attachment native-image build/native/build-report.html \
--attachment sbom build/reports/bom.cdx.json
```

The generator reads reachability metadata under `META-INF/native-image/` in the supplied JAR. Use `--graalvm-metadata` for a separate metadata file. Gradle, Maven, and Dokka also accept artifact and attachment lists. [Build input options and plugin examples](docs/reference.md#build-information)

## Customize and publish

- **Write guides** in Markdown and link directly to an overload. The type page links readers back to the guide. [Guide syntax](docs/reference.md#guides-and-signature-layout)
- **Brand the site** with light and dark colors, company and library logos, source links, and per-page social cards. [Themes](docs/reference.md#themes) · [Link previews](docs/reference.md#link-previews)
- **Publish a catalog** of modules and versions with shared guides and cross-module links. [Catalog manifest](docs/reference.md#multiple-modules-and-releases)
- **Support programmatic readers** with Markdown twins, `llms.txt`, declaration contracts, and `api.json`. For data pipelines, `--model-only` exports the model directly. [Agent retrieval benchmarks](docs/climb/README.md#2026-11-29--six-models-over-http)

## Regenerate the previews

The images above come from the checked-in Runtime Kit sources, themes, and build report. From the repository root, use JDK 25, Node.js, and Google Chrome with the project’s Mise tools installed.

```sh
mise exec -- scripts/build-samples
npm ci --prefix samples/browser
node samples/browser/readme-previews.mjs
```

The last command opens the generated pages locally, expands the documented method, module descriptor, and report, and writes three PNGs to `docs/previews/`. [Sample sources](samples/java/example/runtime/) · [Build fixtures](samples/build-info/) · [Build and verification commands](docs/reference.md#build-and-verify)
