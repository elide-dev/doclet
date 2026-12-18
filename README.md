<h1 align="center">Elide Doclet</h1>

<p align="center">Java and Kotlin API docs for the browser, the terminal, and coding agents.</p>

<p align="center">
  <a href="https://github.com/elide-dev/doclet/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/elide-dev/doclet"></a>
  <a href="https://github.com/elide-dev/doclet/actions/workflows/on.push.yml"><img alt="CI on main" src="https://github.com/elide-dev/doclet/actions/workflows/on.push.yml/badge.svg?branch=main"></a>
  <a href="https://app.codecov.io/gh/elide-dev/doclet"><img alt="Test coverage on main" src="https://codecov.io/gh/elide-dev/doclet/branch/main/graph/badge.svg"></a>
</p>

<br>

[![Explore the live reference. Hovering over Target reveals its role without leaving the BuildPlan page.](docs/previews/hovercard.png)](https://elide-dev.github.io/doclet/elide/example/runtime/BuildPlan.html)

## Highlights

- 🔍 **Browse the API.** Hovercards, keyboard search, and expandable signatures for Java records, sealed types, and Kotlin nullable, generic, and suspend function types.

- 🏷️ **Inspect the contract.** See where JSpecify nullness comes from, which types are thread-safe, and which calls carry your own annotation.

- 🤖 **Fetch one declaration.** Markdown twins, `llms.txt`, `llms-full.txt`, and `contracts.ndjson` give agents a path from a question to the exact overload.

- 📦 **Explore the build.** Follow a type into its JMOD or multi-release JAR. Open GraalVM Native Image reports, reachability metadata, and SBOMs alongside the source docs.

- 🎨 **Publish in your colors.** Themes and generated social cards carry your branding. Browse offline, embed styles with `--standalone`, or precompress for a CDN.

<details>
<summary>See the themes, annotation badges, and build reports</summary>

| 🏷️ JSpecify · implied input, nullable result | 📦 JMOD · requirements and exports |
| :---: | :---: |
| [![Expanded find method with non-null and nullable badges](docs/previews/nullness.png)](https://elide-dev.github.io/doclet/elide/example/runtime/PlanCatalog.html#find%28java.lang.String%29) | [![Runtime Kit module descriptor with requirements and exports](docs/previews/jmod.png)](https://elide-dev.github.io/doclet/field-notes/build-info/jvm-artifacts.html#artifact-2) |
| **🔥 GraalVM · embedded build report** | **🎨 Social card · generated at build time** |
| [![Native Image report showing the build environment and analysis tabs](docs/previews/native-image.png)](https://elide-dev.github.io/doclet/graalvm/build-info/native-image.html) | [![BuildPlan social card in the library’s colors](https://elide-dev.github.io/doclet/link-previews/social/example/runtime/BuildPlan.png)](https://elide-dev.github.io/doclet/link-previews/example/runtime/BuildPlan.html) |

[Browse the interactive theme gallery](https://elide-dev.github.io/doclet/)

</details>

<br>

## Results: six models over HTTP

On ten Apache Commons Codec questions, six models used **4.5% fewer input tokens** and **9.8% fewer output tokens** with Elide. A grounded answer identifies the behavior and cites the exact overload.

| Documentation | Grounded answers | Input tokens | Output tokens | Est. cost | Wall time |
| --- | ---: | ---: | ---: | ---: | ---: |
| Stock Javadoc | 77/80 | 5.14M | 45,589 | $3.32 | 1,085 s |
| **Elide Doclet** | **80/80** | **4.91M** | **41,132** | **$3.23** | **1,036 s** |

<details>
<summary>📊 Results by model and benchmark setup</summary>

Each cell reads **stock Javadoc → Elide Doclet**. Each agent started at `index.html` over HTTP and had 60 seconds to explain the behavior and cite the exact overload. Both sites used the same sources and JDK 25. Each model answered ten questions, with three runs for Sol. Input includes cached tokens.

| Model | Grounded | Input tokens | Output tokens | Est. cost | Wall time |
| --- | --- | --- | --- | --- | --- |
| GPT-6 Luna | 8/10 → 10/10 | 1.30M → 1.24M | 6,558 → 5,599 | $0.032 → $0.030 | 202 s → 178 s |
| GPT-6.2 Sol | 30/30 → 30/30 | 2.25M → 2.26M | 9,245 → 9,236 | $0.93 → $0.94 | 375 s → 381 s |
| GPT-6.2 Astra | 10/10 → 10/10 | 760K → 673K | 3,320 → 3,083 | $1.00 → $0.90 | 167 s → 155 s |
| Claude Sonnet 5.5 | 10/10 → 10/10 | 297K → 216K | 8,382 → 6,974 | $0.20 → $0.19 | 103 s → 88 s |
| Claude Opus 5.5 | 9/10 → 10/10 | 236K → 215K | 8,656 → 7,490 | $0.33 → $0.32 | 124 s → 126 s |
| Claude Fable 5.2 | 10/10 → 10/10 | 293K → 294K | 9,428 → 8,750 | $0.81 → $0.85 | 115 s → 107 s |

Native HTML popovers, CSS anchor positioning, and `light-dark()` handle presentation. Shared CSS and JavaScript supply controls and navigation, keeping repeated UI markup out of each type page. In a replay of 201 agent commands, putting the signature, summary, and citation on one Markdown line cut command output by 28%. [Read the experiments](docs/climb/README.md#2026-11-29--six-models-over-http)

</details>

<br>

## Generate your first site

> [!TIP]
> Set `JAVA_HOME` to **JDK 21+** (**23+** for `///` comments) and put **Node.js or Bun** on PATH. From this checkout, run the example below and open `build/docs/index.html`.

```sh
version=0.10.0 # x-release-please-version
curl -fL "https://maven.elide.dev/dev/elide/elide-doclet/$version/elide-doclet-$version.jar" -o elide-doclet.jar
"$JAVA_HOME/bin/javadoc" -doclet dev.elide.doclet.ElideDoclet -docletpath elide-doclet.jar \
  -d build/docs --module-name catalogue --theme elide \
  -sourcepath tests/consumer/src/main/java -subpackages example
```

<details>
<summary>Verify a GitHub release with SHA256SUMS</summary>

For releases that include a checksum manifest, download the artifacts and verify them in an empty directory.
The JARs and POMs are also available anonymously from [Elide Maven](https://maven.elide.dev/).

```sh
gh release download "v$version" -R elide-dev/doclet -p '*.jar' -p '*.pom' -p SHA256SUMS
sha256sum -c SHA256SUMS
```

</details>

<details>
<summary>🔬 Query the generated site</summary>

```sh
rg 'Finds a book' build/docs/example/Example.md
jq 'select(.symbol == "example.Example.find(String)") | {signature, returns, href}' build/docs/contracts.ndjson
```

</details>

## Build plugins

<details>
<summary>🐘 Gradle · ./gradlew javadoc</summary>

In `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        maven { url = uri("https://maven.elide.dev") }
        gradlePluginPortal()
    }
}
```

In `build.gradle.kts`:

```kotlin
plugins {
    java
    id("dev.elide.doclet") version "0.10.0" // x-release-please-version
}
```

Open `build/docs/javadoc/index.html`. The plugin supports the configuration cache.

</details>

<details>
<summary>🪶 Maven · mvn elide-doclet:javadoc</summary>

Add to your POM. The execution also builds docs during `mvn package`. Open `target/reports/apidocs/index.html`.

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
      <version>0.10.0</version><!-- x-release-please-version -->
      <executions>
        <execution><goals><goal>javadoc</goal></goals></execution>
      </executions>
    </plugin>
  </plugins>
</build>
```

</details>

<details>
<summary>🟣 Kotlin/JVM · Dokka</summary>

Add `dev.elide:elide-doclet-dokka-plugin` at the doclet release version from `https://maven.elide.dev` to Dokka’s plugin classpath alongside `dokka-base` and `analysis-kotlin-symbols` 2.3.1. [Runnable Gradle example](tests/dokka/build.gradle) · [Mixed Java and Kotlin handbook](https://elide-dev.github.io/doclet/catalog/latest/guides/handbook/guides/runtime-greetings.html)

</details>

<details>
<summary>Elide CLI</summary>

Pass the standalone JAR and doclet options through `elide javadoc --`. [Example invocation](scripts/smoke-test-elide)

</details>

<br>

## Reference

<details>
<summary>Configuration and examples</summary>

- [Build attachments and Native Image reports](docs/reference.md#build-information)
- [Themes and social cards](docs/reference.md#branding)
- [Offline and CDN options](docs/reference.md#output-options)
- [Multi-version catalogs](docs/reference.md#multiple-modules-and-releases)

</details>

<details>
<summary>📸 Regenerate the four screenshots</summary>

From the repository root with JDK 25, Node.js, Google Chrome, and the project’s Mise tools installed:

```sh
mise exec -- scripts/build-samples
npm ci --prefix samples/browser
node samples/browser/readme-previews.mjs
```

</details>
