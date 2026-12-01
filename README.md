# Elide Doclet

**Java and Kotlin API docs you can browse offline, grep by signature, or hand to a coding agent.**

[**🔎 Live API**](https://elide-dev.github.io/doclet/elide/example/runtime/BuildPlan.html) · [**🎨 Theme gallery**](https://elide-dev.github.io/doclet/) · [**🚀 Quickstart**](#generate-your-first-site)

- 🤖 **Agent editions** — Markdown for every page, `llms.txt` for discovery, `llms-full.txt` for the whole site, and `contracts.ndjson` for exact overload citations.
- 🔍 **Interactive signatures** — hover over a type, expand a method, copy its declaration, or jump to a symbol with keyboard search.
- 🧬 **Java + Kotlin** — Java records and sealed types, Kotlin nullable types, variance and suspend function types. Link KDoc and Javadoc from one shared guide.
- 🏷️ **Annotation contracts** — see where JSpecify nullness comes from, which types are thread-safe, and which calls carry your own `@HotPath` badge.
- 📦 **Build artifacts** — inspect JMOD exports, multi-release JAR bytecode, GraalVM reachability metadata, Native Image reports, and SBOMs.
- 🎨 **Themes + social cards** — brand light and dark modes, link to source, and generate a shareable preview for each type, package, guide, and overview.
- 🌐 **Offline + CDN** — open `index.html` from disk with search intact. Use `--standalone` to embed page controls and styles, or `--precompress` for Brotli and Zstandard on your CDN.

[![Hovering over Target in BuildPlan reveals the enum’s purpose without leaving the record](docs/previews/hovercard.png)](https://elide-dev.github.io/doclet/elide/example/runtime/BuildPlan.html)

## Inside the generated site

| 🏷️ JSpecify · implied input, nullable result | 📦 JMOD · requirements and exports |
| :---: | :---: |
| [![Expanded find method with non-null and nullable badges](docs/previews/nullness.png)](https://elide-dev.github.io/doclet/elide/example/runtime/PlanCatalog.html#find%28java.lang.String%29) | [![Runtime Kit module descriptor with requirements and exports](docs/previews/jmod.png)](https://elide-dev.github.io/doclet/field-notes/build-info/jvm-artifacts.html#artifact-2) |
| **🔥 GraalVM · embedded build report** | **🎨 Social card · generated at build time** |
| [![Native Image report showing the build environment and analysis tabs](docs/previews/native-image.png)](https://elide-dev.github.io/doclet/graalvm/build-info/native-image.html) | [![BuildPlan social card in the library’s colors](https://elide-dev.github.io/doclet/link-previews/social/example/runtime/BuildPlan.png)](https://elide-dev.github.io/doclet/link-previews/example/runtime/BuildPlan.html) |

## Results: six models over HTTP

> [!IMPORTANT]
> **80/80 correct, cited answers** on the Commons Codec benchmark, up from **77/80** with stock Javadoc. Across six models, agents used **4.5% fewer input tokens** and **9.8% fewer output tokens**.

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

[Questions](samples/evals/codec/questions.json) · [Harness](docs/climb/experiments/six-model/) · [Grading notes](docs/climb/experiments/six-model/GRADER.md)

</details>

**Why the pages are small.** Native popovers, CSS anchor positioning, `<details>`, and `light-dark()` power the UI. Shared CSS and JavaScript supply icons, controls, and navigation. An agent fetching one type gets the declaration and prose without loading the UI.

**Why the Markdown looks this way.** One matching line gives you the signature, summary, and citation. Replaying **201 agent commands** across three layouts showed **28% less command output** with this layout. [Read the ablation](docs/climb/README.md#2026-11-29--six-models-over-http) · [Inspect the Markdown](https://elide-dev.github.io/doclet/elide/example/runtime/BuildPlan.md) · [Open llms.txt](https://elide-dev.github.io/doclet/elide/llms.txt)

## Generate your first site

> [!TIP]
> Set `JAVA_HOME` to **JDK 21+** (**23+** for `///` comments) and put **Node.js or Bun** on PATH. From this checkout, run the example below and open `build/docs/index.html`.

```sh
version=0.7.0 # x-release-please-version
curl -fL "https://maven.elide.dev/dev/elide/elide-doclet/$version/elide-doclet-$version.jar" -o elide-doclet.jar
"$JAVA_HOME/bin/javadoc" -doclet dev.elide.doclet.ElideDoclet -docletpath elide-doclet.jar \
  -d build/docs --module-name catalogue --theme elide \
  -sourcepath tests/consumer/src/main/java -subpackages example
```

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
    id("dev.elide.doclet") version "0.7.0" // x-release-please-version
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
      <version>0.7.0</version><!-- x-release-please-version -->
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

Add `dev.elide:elide-doclet-dokka-plugin` at the doclet release version from `https://maven.elide.dev` to Dokka’s plugin classpath alongside `dokka-base` and `analysis-kotlin-symbols` 2.3.0. [Runnable Gradle example](tests/dokka/build.gradle) · [Mixed Java and Kotlin handbook](https://elide-dev.github.io/doclet/catalog/latest/guides/handbook/guides/runtime-greetings.html)

</details>

[Elide CLI example](scripts/smoke-test-elide) · [Build attachments](docs/reference.md#build-information) · [Themes and social cards](docs/reference.md#branding) · [Offline and CDN options](docs/reference.md#output-options) · [Multi-version catalogs](docs/reference.md#multiple-modules-and-releases)

<details>
<summary>📸 Regenerate the four screenshots</summary>

From the repository root with JDK 25, Node.js, Google Chrome, and the project’s Mise tools installed:

```sh
mise exec -- scripts/build-samples
npm ci --prefix samples/browser
node samples/browser/readme-previews.mjs
```

</details>
