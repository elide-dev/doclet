# Elide Doclet

Elide Doclet turns Java and Kotlin source into a static API reference for developers and the agents they work with. Hover over a type to learn what it does without leaving the signature. Give an agent the same page and it can find one overload, read its contract, and cite it.

[Explore the live reference](https://elide-dev.github.io/doclet/elide/example/runtime/BuildPlan.html) · [Try the theme gallery](https://elide-dev.github.io/doclet/) · [Generate your first site](#generate-your-first-site)

- **Give agents a choice of reading depth.** Every API page has a Markdown twin. `llms.txt` maps the site, `llms-full.txt` collects it in one file, and `contracts.ndjson` gives tools one record per declaration with its signature, documented behavior, and exact citation. [Open the sample’s llms.txt](https://elide-dev.github.io/doclet/elide/llms.txt)
- **Browse without losing your place.** Hovercards explain linked types in context. Expand a member to see its parameters, return value, exceptions, and a copyable signature. Keyboard search takes you straight to a type or member.
- **Keep the language in the signature.** Javadoc handles Java records, sealed types, and type-use annotations. Dokka preserves Kotlin nullable types, generic variance, and suspend function types. A shared guide can link to declarations in either language. [Java and Kotlin handbook](https://elide-dev.github.io/doclet/catalog/latest/guides/handbook/guides/runtime-greetings.html)
- **See where nullness comes from.** Trace a parameter’s implied nullness to its JSpecify scope, spot an explicitly nullable result, or label a project annotation such as `@HotPath`. Thread-safety and return-value annotations appear alongside the declarations they govern.
- **Follow source through to the build.** See which JAR or JMOD contains a class, compare bytecode versions in a multi-release JAR, inspect GraalVM reachability metadata, and open the Native Image build report alongside the API.
- **Give the reference your library’s identity.** Themes control light and dark palettes, typography, logos, and source links. Add a public base URL to generate a distinct social preview card for each type, package, guide, and overview. [See a generated card](https://elide-dev.github.io/doclet/link-previews/social/example/runtime/BuildPlan.png)
- **Open it offline or serve it from a CDN.** Search and navigation work from disk. `--standalone` embeds the navigation, styles, and scripts in each page. Keep the adjacent assets for full-site search and bundled fonts. `--precompress` writes Brotli and Zstandard variants for a CDN or origin configured to serve them. [Output options](docs/reference.md#output-options)

[![BuildPlan in the Elide theme with a hovercard explaining the Target enum in place](docs/previews/hovercard.png)](https://elide-dev.github.io/doclet/elide/example/runtime/BuildPlan.html)

## What an agent reads

Search the sample Markdown for `defaults(java.lang.String)` and one matching line gives you the signature, the summary, and the address to cite. The alphabetical index splits declarations by first letter so a reader looking for `defaults` can fetch just `D.md`. HTML pages advertise their Markdown twins in the document head, and the generated `.ignore` keeps duplicate formats out of recursive source searches. [BuildPlan in Markdown](https://elide-dev.github.io/doclet/elide/example/runtime/BuildPlan.md) · [Index for D](https://elide-dev.github.io/doclet/elide/index-all/D.md)

The HTML carries the declaration and its prose. Shared JavaScript builds the navigation tree and expands small custom elements into search and theme controls. CSS draws the icons and styles the signatures. The browser uses native HTML popovers and CSS anchor positioning for hovercards, `<details>` for expandable members, and `light-dark()` for theme colors. A client fetching one type page can read its API directly, without executing JavaScript or parsing a copy of the library’s navigation tree.

We tested those layout decisions against recorded agent behavior. In one ablation we replayed **201 agent commands** against three Markdown layouts. Keeping the anchor, signature, summary, and citation together, with additional prose on subsequent lines, **cut command output by 28%** while keeping a plain text match citable. [Optimization rounds and ablation results](docs/climb/README.md#2026-11-29--six-models-over-http)

## Results: six models over HTTP

On ten Apache Commons Codec questions, agents using the generated reference gave **80/80 grounded answers**, up from **77/80** with stock Javadoc, using **4.5% fewer input tokens** and **9.8% fewer output tokens** in aggregate. A grounded answer had to explain the behavior correctly and cite the exact overload.

Each cell reads **stock Javadoc → Elide Doclet**. Both sites came from the same sources on JDK 25. Each question started a fresh agent at `index.html` over HTTP with a 60-second budget. Five models ran once and Sol ran three times. Input tokens include cached reads. Costs are estimates at the benchmark’s API list prices.

| Model | Grounded | Input tokens | Output tokens | Est. cost | Wall time |
| --- | --- | --- | --- | --- | --- |
| GPT-6 Luna | 8/10 → 10/10 | 1.30M → 1.24M | 6,558 → 5,599 | $0.032 → $0.030 | 202 s → 178 s |
| GPT-6.2 Sol | 30/30 → 30/30 | 2.25M → 2.26M | 9,245 → 9,236 | $0.93 → $0.94 | 375 s → 381 s |
| GPT-6.2 Astra | 10/10 → 10/10 | 760K → 673K | 3,320 → 3,083 | $1.00 → $0.90 | 167 s → 155 s |
| Claude Sonnet 5.5 | 10/10 → 10/10 | 297K → 216K | 8,382 → 6,974 | $0.20 → $0.19 | 103 s → 88 s |
| Claude Opus 5.5 | 9/10 → 10/10 | 236K → 215K | 8,656 → 7,490 | $0.33 → $0.32 | 124 s → 126 s |
| Claude Fable 5.2 | 10/10 → 10/10 | 293K → 294K | 9,428 → 8,750 | $0.81 → $0.85 | 115 s → 107 s |
| **Total** | 77/80 → 80/80 | 5.14M → 4.91M | 45,589 → 41,132 | $3.32 → $3.23 | 1085 s → 1036 s |

[Benchmark questions](samples/evals/codec/questions.json) · [Run and report scripts](docs/climb/experiments/six-model/) · [Grading notes](docs/climb/experiments/six-model/GRADER.md)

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

A link to `BuildPlan` can show the record’s signature and summary in a chat preview. The doclet draws a 1200 × 630 PNG at build time with a bundled WebAssembly renderer and writes its URL into the page’s Open Graph metadata. To get cards in your library’s colors, save a theme like this as `docs/theme.json`, set `baseUrl` to the public site root, and pass `--theme docs/theme.json`.

```json
{
  "extends": "elide",
  "library": { "name": "Catalogue SDK" },
  "baseUrl": "https://docs.example.org/catalogue/"
}
```

<a href="https://elide-dev.github.io/doclet/link-previews/example/runtime/BuildPlan.html"><img src="https://elide-dev.github.io/doclet/link-previews/social/example/runtime/BuildPlan.png" alt="Generated social card for BuildPlan showing its record signature and summary" width="480"></a>

- **Write guides** in Markdown and link directly to an overload. The type page links readers back to the guide. [Guide syntax](docs/reference.md#guides-and-signature-layout)
- **Ship a theme** with separate company and library logos, light and dark palettes, local fonts, and links back to source. Start from the bundled `neutral`, `elide`, or `graalvm` theme. [Theme options](docs/reference.md#themes) · [Sample theme files](samples/themes/)
- **Publish a catalog** of modules and versions with shared guides and cross-module links. [Catalog manifest](docs/reference.md#multiple-modules-and-releases)
- **Export the API model** with `--model-only` to write `api.json` for your own tooling. [Model and output options](docs/reference.md#output-options)

## Regenerate the previews

The images above come from the checked-in Runtime Kit sources, themes, and build report. From the repository root, use JDK 25, Node.js, and Google Chrome with the project’s Mise tools installed.

```sh
mise exec -- scripts/build-samples
npm ci --prefix samples/browser
node samples/browser/readme-previews.mjs
```

The last command loads the generated pages locally, opens the type hovercard, expands the documented method, module descriptor, and report, and writes four PNGs to `docs/previews/`. [Sample sources](samples/java/example/runtime/) · [Build fixtures](samples/build-info/) · [Build and verification commands](docs/reference.md#build-and-verify)
