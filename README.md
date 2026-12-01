# Elide Doclet

Generate a static API reference for a Java library through Javadoc, Gradle, or Maven. Every build extracts the library’s public API into `api.json` and renders HTML and Markdown from that model. Open `index.html` directly or publish the output directory. Pages, styles, search, and navigation work offline.

Run Javadoc with **JDK 21 or newer**. Use **JDK 23 or newer** for Markdown documentation comments (`///`). The build also needs **Node.js or Bun** on PATH to execute the renderer bundled in the JAR. Readers only need a browser. The documentation JDK can be newer than the library’s Java target.

## Standalone Javadoc

```sh
javadoc -doclet dev.elide.doclet.ElideDoclet -docletpath tools/elide-doclet.jar \
  -d build/docs --module-name catalogue --module-version 1.0 \
  -sourcepath src/main/java -subpackages com.example
```

The name and version are optional. A named Java module supplies the default title. Gradle and Maven supply the project’s name and version.

Besides the HTML pages, a site has a Markdown twin of every page, `llms.txt` and `llms-full.txt` for AI agents, and `api.json`, the model. Leave any of them out with `--no-markdown`, `--no-llms`, or `--no-model`; the pages then link only to the files the site has. In Gradle, add them to the Javadoc task with `options.addBooleanOption("-no-markdown", true)`.

Each HTML page advertises its Markdown twin with one `rel="alternate" type="text/markdown"` link. Clients can also discover the alphabetical index, `llms.txt`, and the declaration contracts from the HTML head without running scripts.

In a type’s Markdown page, each member is one line under its heading: its anchor, signature, version and deprecation notes, full description, parameters, result, exceptions, and the address to cite. A text search of the page for a name or for any word of the documentation returns the whole declaration. A parameter or result without documentation is left to the signature. Example code and tables follow the line as blocks. Links to other pages of the reference are reduced to their labels on these lines; `index-all.md` and the HTML pages keep the links.

The output is shaped for `rg` and `grep` as well as for browsers. HTML pages end a line inside each block element’s opening tag, so a match returns one short line instead of a whole page and rendering is unchanged. A page’s head lists no member names, and a member’s own link is a fragment, so a search for a member or for the type’s name matches the declarations and not the page furniture. A `.ignore` file at the root keeps recursive ripgrep, ag and fd searches out of the bundled copies (`api.json`, `llms-full.txt`, `contracts.ndjson`, assets) and, when Markdown is generated, out of the HTML pages, so each declaration is listed and matched once; naming a file still searches it. For a module with more than 32 types, the landing page lists each package’s types by name, as links in HTML, and leaves signatures and summaries to the package pages.

Search `index-all.md` for a name such as `BuildPlan.defaults` or for words describing the behavior you need. Each member row shows its declaring type, parameter types, and documented summary when available. Follow the matching overload for the full declaration.

For structured lookups, API modules publish `contracts.ndjson` alongside `llms.txt`. Each JSON line has a qualified `symbol`, the declaration’s `signature` and canonical HTML `href`, plus its documented summary, parameters, return value, exceptions and deprecation details.

```sh
jq -c 'select(.symbol | contains("BuildStep.prepare(")) | {symbol, href, signature}' contracts.ndjson
jq -c 'select(.symbol == "example.runtime.BuildPlan.defaults(String)")' contracts.ndjson
```

Lookup symbols use compact parameter types. Two overloads can share a display spelling when parameter types come from different packages. The canonical `href` identifies each overload and carries the same fragment as its Markdown twin. When a record has `detailsOmitted: true`, open that fragment for the full prose. `--no-llms` disables the declaration index along with the other agent outputs.

From this checkout, use the same links to look up a declaration from a generated site. The reader reports a matching answer with its supporting clause when available, plus the selected declaration and excerpt.

```sh
python3 scripts/query_docs.py https://elide-dev.github.io/doclet/graalvm/ 'What compiler arguments does BuildPlan.defaults use?'
python3 scripts/query_docs.py build/docs 'What does Client.connect return?' --html-entry
```

A local HTML file also works. Use `--site-root` for an entry below the documentation root. The generated-site reader expects Markdown or a declaration contract index. To query standard Javadoc, pass `--format html`. For an ambiguous lookup, `--candidates 3` returns up to three citable declarations sharing the same excerpt budget.

Pages are outlined by default: each holds its own content and leaves everything every page shares to files under `assets/`, all of which work from `file://` too.

- The navigation tree comes from `assets/nav.js`. Without JavaScript the navigator is one link to the overview, which lists every package and type.
- Script-only controls are short custom elements (`<api-search>`, `<api-theme>`, `<api-toggle>`, `<api-filter>`, `<api-formats>`) that `assets/boot.js` expands as the page is parsed, before first paint.
- Icons, kind glyphs and "No description." come from the stylesheet, and the theme's tokens are the end of the one stylesheet.
- Markup is minified: attributes are unquoted where HTML allows, and end tags HTML infers are left out. An `id` and an `href` keep their quotes, as agents search for `id="name(params)"` and list links with `grep -o 'href="[^"]*"'`. Each block element still starts a new line, so the head, the breadcrumbs and each declaration can be read a line at a time.
- The overview lists each package's types by name, and its script links them; a note at the top of the page tells an agent the path rule (`org/example/Type.html`, with `Type.md` beside it) and how to read one declaration.
- Search engines get structured data on every page when the theme sets `baseUrl`, which its absolute URLs need. Without one, pages carry none.

A page’s size follows its own content rather than the size of the library. On TruffleCEL, the 68 HTML pages total about 600 KB with the default theme (56 KB gzipped, 140 KB of text), against 1.63 MB for stock Javadoc’s 75 (116 KB gzipped, 247 KB of text).

A page states each fact once. A member’s row is its one signature: closed, it shows the return type, name and parameter types; open, the whole declaration, with a button that copies it. A type in the signature shows its card on hover and goes to its page on a click. The row’s summary sentence is drawn from the first sentence of the description it opens to. Parameters and results list only what the signature does not say: their documentation, nullness and defaults. Members are styled by their place in the page, not by classes.

In Markdown, a member's first line holds its anchor, signature, first sentence and the address to cite, so a search for its name or summary returns all four; the rest of its description follows a sentence per line, so a search with lines of context shows that member and not the ones after it. `index-all.md` names one file per first letter (`index-all/D.md` for `decode`), each a few kilobytes of declarations with their summaries and addresses.

For pages that work as single files, pass `--standalone` (Gradle `elideDoclet.standalone=true`, Maven `<standalone>true</standalone>`). Each page then carries the whole navigator, its stylesheets and its scripts, and its favicon and logos as data URLs. Fonts and the search index stay in `assets/`, and a page opened by itself falls back to the reader’s fonts.

For a server that sends precompressed files, pass `--precompress` (Gradle `elideDoclet.precompress=true`, Maven `<precompress>true</precompress>`). Each text file then gets its Brotli (`.br`) and zstd (`.zst`) forms beside it. `.ignore` keeps them out of recursive searches.

External `{@snippet file=...}` and `{@snippet class=...}` examples resolve as they do in the standard doclet: from the documented package's `snippet-files` directory, or from the roots of `--snippet-path <dir>[:<dir>...]`. A `region` selects the lines between `@start region=...` and its `@end`. Markup comments (`@start`, `@end`, `@highlight`, `@replace`, `@link`) are removed, and `@replace` applies its replacement. A snippet file or region that cannot be found is a `snippet` problem (see `--problems`).

For a standalone model export, use `--model-only`. It writes `api.json` into the output directory and skips the JavaScript runtime. Use an empty directory for a model-only build.

### Java annotation contracts

The Javadoc frontend renders `@Documented` annotations on declarations and type uses, including packages, modules, type parameters, record components, parameters and explicit receivers. It also highlights recognized contract annotations even when their types lack `@Documented`. These include JCIP and JSR-305 concurrency annotations, Android thread restrictions, blocking and non-blocking annotations, and Error Prone return-value contracts.

Register a project-specific annotation with the repeatable `--special-annotation` option. Match the annotation by its fully qualified Java name and supply the label to show in the docs.

```sh
javadoc ... --special-annotation 'com.example.HotPath=hot path' \
  --special-annotation 'com.example.RequiresLock=requires lock'
```

Use `--show-all-annotations` to include other annotations visible to Javadoc, including annotations without `@Documented`.

Set `annotation-label` under `tokens.light` and `tokens.dark` in your theme JSON for the shared badge color. Use `annotations` to override individual annotations by fully qualified name. This works for built-ins such as `@ThreadSafe` and `@NullMarked`, as well as annotations registered with `--special-annotation`. Each entry can set `label`, `light`, or `dark` independently. Label text also appears in Markdown.

```json
{
  "tokens": {
    "light": { "annotation-label": "#7541a8" },
    "dark": { "annotation-label": "#dab6ff" }
  },
  "annotations": {
    "net.jcip.annotations.ThreadSafe": {
      "label": "safe for concurrent use",
      "light": "#14683b",
      "dark": "#9be5b5"
    },
    "org.jspecify.annotations.NullMarked": { "label": "non-null by default" },
    "com.example.HotPath": { "dark": "#ffc980" }
  }
}
```

For Gradle, set `elideDoclet.specialAnnotations=com.example.HotPath=hot path,com.example.RequiresLock=requires lock` and optionally `elideDoclet.showAllAnnotations=true` in `gradle.properties`. For Maven, set the equivalent options in the plugin's `<configuration>`.

```xml
<specialAnnotations>
  <annotation>com.example.HotPath=hot path</annotation>
  <annotation>com.example.RequiresLock=requires lock</annotation>
</specialAnnotations>
<showAllAnnotations>true</showAllAnnotations>
```

The doclet uses the nearest JSpecify `@NullMarked` or `@NullUnmarked` declaration to resolve defaults. Implied nullness for parameters, record components, returns and fields includes the source of the rule in the model and Markdown, and in the HTML badge's tooltip. Nested type uses carry their defaults in the model and in HTML signature tooltips. An explicit qualifier can override the default, and an unqualified type-variable use can depend on the substituted type argument. [JSpecify nullness specification](https://jspecify.dev/docs/spec/)

## Gradle

For a released version, add the public Elide Maven repository to the top-level `pluginManagement` block in `settings.gradle.kts`.

```kotlin
pluginManagement {
    repositories {
        maven {
            url = uri("https://maven.elide.dev")
        }
        gradlePluginPortal()
    }
}
```

Apply the plugin in `build.gradle.kts` and run `./gradlew javadoc`. The plugin configures existing and future Javadoc tasks, including their doclet path.

```kotlin
plugins {
    java
    id("dev.elide.doclet") version "0.7.0" // x-release-please-version
}
```

The plugin supports Gradle's configuration cache and is tested back to Gradle 7.6.4. Run Gradle on a JVM supported by that Gradle version and use JDK 21 or newer for Javadoc. On Gradle 7.6.4, for example, run Gradle on JDK 17 and point the Javadoc task at JDK 21.

```kotlin
tasks.withType<Javadoc>().configureEach {
    executable = "/path/to/jdk-21/bin/javadoc"
}
```

## Maven

Add the repository and plugin to the consuming POM, then run `mvn elide-doclet:javadoc`. To generate docs during `mvn package`, add an execution for the `javadoc` goal. Its default phase is `prepare-package`.

```xml
<pluginRepositories>
  <pluginRepository>
    <id>elide-doclet</id>
    <url>https://maven.elide.dev</url>
  </pluginRepository>
</pluginRepositories>
<build>
  <plugins>
    <plugin>
      <groupId>dev.elide</groupId>
      <artifactId>elide-doclet-maven-plugin</artifactId>
      <version>0.7.0</version><!-- x-release-please-version -->
    </plugin>
  </plugins>
</build>
```

Maven 3.6.3 and later can run the plugin on JDK 17 or newer. Run Maven on JDK 21 or newer, or select a separate JDK 21 or newer Javadoc through Maven toolchains or `-DjavadocExecutable=/path/to/jdk-21/bin/javadoc`. The goal supports parallel reactor builds and reuses Javadoc's up-to-date checks. It reads sources using `project.build.sourceEncoding` or UTF-8 by default. Set `<encoding>` in the plugin configuration to override it.


## Elide

The [Elide integration sample](tests/elide) pins Elide 1.6.4 through Mise. It runs `elide javadoc` with the local doclet JAR and checks the Markdown comment in the generated HTML, Markdown, and API model.

```sh
elide build
scripts/smoke-test-elide
```


## Build information

Supply build outputs when generating the docs to add Native Image, JVM artifacts, and Attachments
pages. Each area appears only when its inputs are present. All three Javadoc options are repeatable.

```sh
javadoc -doclet dev.elide.doclet.ElideDoclet -docletpath tools/elide-doclet.jar \
  --graalvm-metadata config/reachability-metadata.json \
  --jvm-artifact build/libs/catalogue.jar \
  --attachment sbom build/bom.cdx.json \
  --attachment native-image "build/native image/build-report.html" \
  --attachment junit build/test-results/TEST-catalogue.xml \
  --attachment coverage build/reports/jacoco.xml \
  -d build/docs -sourcepath src/main/java -subpackages com.example
```

- **Native Image** shows reachability registrations from combined `reachability-metadata.json`
  and legacy files such as `reflect-config.json`, `jni-config.json`, and `resource-config.json`.
  Open a registration to see its conditions, members, or other details. Documented types link
  back to their API pages. `native-image.properties` shows `Args`, `JavaArgs`, and other declared
  properties, including feature names from `--features` and `-H:Features`. Recognized metadata
  files under `META-INF/native-image/` and automatic feature service providers are also read
  from the supplied JARs or class directories. Supply a self-contained HTML build report as
  `--attachment native-image <path>` to add a sandboxed preview to the Native Image page. It
  loads when opened, and **Open full report** provides a dedicated view. The original report is
  available as a ZIP download.
- **JVM artifacts** reads an explicit list of JARs, JMODs, or class directories. It shows JPMS
  descriptors and multi-release JAR roots, including whether the manifest enables them.
  A type page links to each matching artifact and shows the class-file version from its header,
  including per-release versions and the preview marker when present.
- **Attachments** links to SBOMs, Native Image reports, JUnit XML, coverage reports, or any other
  file supplied as a lowercase kind and path. JUnit XML, JaCoCo XML, and Cobertura XML show
  totals when available. Each download is a ZIP containing the original file, so HTML reports
  can be opened locally after extraction. For multi-file reports, supply an archive of the
  complete report. The caller is responsible for generating these inputs and choosing which
  reports to publish. The generator uses `build-info/` for these pages and downloads.

For Gradle, set the following project properties. Values are comma-separated, and paths are
relative to the project. Wire the Javadoc task to depend on the tasks that produce the inputs.

```properties
elideDoclet.graalvmMetadata=config/reachability-metadata.json
elideDoclet.jvmArtifacts=build/libs/catalogue.jar
elideDoclet.attachments=sbom=build/bom.cdx.json,junit=build/test-results/TEST-catalogue.xml
```

For Maven, add lists to the Elide Doclet plugin's configuration. Paths are relative to the
project. Schedule documentation after the goals that write the configured files.

```xml
<configuration>
  <graalvmMetadata><file>config/reachability-metadata.json</file></graalvmMetadata>
  <jvmArtifacts><file>target/catalogue.jar</file></jvmArtifacts>
  <attachments>
    <attachment>junit=target/surefire-reports/TEST-catalogue.xml</attachment>
  </attachments>
</configuration>
```

Dokka accepts `graalvmMetadata`, `jvmArtifacts`, and `attachments` as JSON arrays of strings.
Use `kind=path` for each attachment and absolute paths if the working directory varies.
Model-only builds record build facts and attachment paths in `api.json`. Download files
are written during a full site build.

## Themes

Without a theme the site uses the neutral built-in look. Pass `--theme` with a theme JSON file to set the logo, colors, CSS, footer and links, or with the name of a theme packaged in the doclet jar. A path to an existing file wins over a name.

| Built-in theme | Look |
| --- | --- |
| `graalvm` | GraalVM logo, favicon and colors, with no footer text or links |
| `elide` | Elide's colors, JetBrains Mono, logo and mark, and footer links to elide.dev and elide.help ([company and library brands](#company-and-library-brands)) |
| `neutral` | The default look, named |

| Entry point | Theme |
| --- | --- |
| Javadoc | `--theme graalvm` or `--theme site-theme.json` |
| Gradle properties | `elideDoclet.theme=graalvm` |
| Maven plugin configuration | `<theme>graalvm</theme>` |
| Dokka plugin configuration | `"theme": "graalvm"` |

To change part of a built-in theme, name it under `extends` in your theme file. Your members replace the built-in ones; `tokens.light`, `tokens.dark`, `annotations` and `links` merge member by member.

```json
{
  "extends": "graalvm",
  "footer": "Example SDK reference.",
  "links": {"footer": [{"label": "Source", "url": "https://github.com/example/sdk"}]}
}
```

## Guides and signature layout

Pass a directory of Markdown files to publish narrative pages with the API. For example, `docs/guides/lookup.md` generates `guides/lookup.html` and its Markdown twin.

```markdown
# Look up a book

Use [the catalog](api/example.Example) to [find a title](api/example.Example#find(java.lang.String)).
```

Start each file with a level-one title. The first paragraph supplies the summary for listings and search. Use lowercase letters, digits, and hyphens for file and directory names. An optional root `index.md` supplies the module overview. An `api/` link uses the exact type or member ID from `api.json`, including `$` for nested types. The linked type lists the guide under **See also**. A missing API target fails the build and names the guide to fix.

| Entry point | Guide directory | Signature formatter |
| --- | --- | --- |
| Javadoc | `--guides docs/guides` | `--signature-formatter <executable-or-none>` |
| Gradle properties | `elideDoclet.guides=docs/guides` | `elideDoclet.signatureFormatter=none` |
| Maven plugin configuration | `<guides>docs/guides</guides>` | `<signatureFormatter>none</signatureFormatter>` |

By default the generator looks for `elide` on PATH and uses it to wrap long declarations while preserving type links. If Elide is unavailable, or you select `none`, declarations keep their single-line layout. Formatting and guide references are part of the shared API model, so HTML and Markdown use the same declarations and links.

## Kotlin and Dokka

Add `dev.elide:elide-doclet-dokka-plugin:<version>` from the public Elide Maven repository to Dokka's plugins classpath alongside `dokka-base` and `analysis-kotlin-symbols` 2.3.0. Include its transitive core dependency. The plugin reads a JVM source set and renders the same reference from Kotlin declarations and KDoc. Set its JSON configuration under `dev.elide.apidocs.dokka.ApiDocsPlugin`. Options include `theme`, `moduleVersion`, `signatureFormatter`, and `modelOnly`. See the [runnable Dokka consumer](tests/dokka/build.gradle).

## Multiple modules and releases

Build each module's standalone site with its model and search index. List the sites in a JSON manifest, newest version first. Module paths are relative to the manifest.

```json
{
  "title": "Library documentation",
  "latest": "v2",
  "versions": [
    {"id": "v2", "modules": {"core": "build/v2/core", "sdk": "build/v2/sdk"},
     "suites": {"handbook": {"title": "Developer handbook", "directory": "docs/handbook"}}},
    {"id": "v1", "modules": {"core": "build/v1/core"}}
  ]
}
```

```sh
java -cp elide-doclet.jar dev.elide.apidocs.render.Catalog build catalog.json build/reference
java -cp elide-doclet.jar dev.elide.apidocs.render.Catalog serve build/reference 8080
```

Build into a new output directory, then publish its contents to any static host. The catalog offers version and module navigation, cross-module guide and API search, a `latest/` copy of the selected release, and API changes against each older release. Version links preserve the current page when it exists. The optional loopback HTTP server serves standalone sites too. Request an HTML URL with `Accept: text/markdown` to receive its Markdown twin, or use the explicit `.md` URL on GitHub Pages.

A guide suite is a directory of Markdown files using the same title and first-paragraph summary format as module guides. In a suite, write links as `[label](api/<module>/<declaration-id>)`. Kotlin types also accept their qualified name. The catalog validates links against that version’s Java and Kotlin models, adds backlinks on the declaration pages, and makes all suites and modules searchable from the reference search box. Keep drafts under a `drafts/` directory. Set `"includeDrafts": true` on a preview version to include them. [Shared Java and Kotlin sample](https://elide-dev.github.io/doclet/catalog/latest/guides/handbook/guides/runtime-greetings.html)

## Release quality checks

CI builds the shared catalog from real Javadoc and Dokka output. Mobile Lighthouse checks the guide and both linked API pages for performance (90), accessibility (100), best practices (95), SEO (95), and layout shift (at most 0.05). Stylelint checks authored gallery, theme and catalog CSS against selected [Good CSS](https://good-css.com/) practices for logical properties, focus outlines and transitions.

AFDocs scans a specific Java type, Kotlin type, and cross-module guide before release. Each must pass index validity, Markdown availability, HTML/Markdown content parity, and HTTP negotiation checks. The build also resolves relative index links and checks guide backlinks, member anchors, JSON-LD, and the API model. After deployment, Pages repeats the content checks and reports how the host handles Markdown negotiation. GitHub Pages serves HTML for that header, so clients can follow the explicit Markdown link. CI saves candidate reports in the `quality-reports` artifact.

### Evaluating documentation for agents

Run the benchmark locally with JDK 25 on PATH after `scripts/build-samples` and `scripts/build-shared-sample`. The offline run needs no model account. CI continues to enforce AFDocs and the generated-site checks.

```sh
python3 scripts/eval-docs.py --chars 600
python3 scripts/eval-docs.py --account codex --model gpt-6-luna --effort low --chars 600 --output .dev/luna.json
```

Routine comparisons use GPT-6 Luna at low effort through the locally signed-in Codex CLI. Reserve GPT-6.2 Astra at ultra effort for a separate, explicitly selected full verification round. Each question gets a fresh CLI process in a temporary directory with the question and one retrieved document excerpt. Paired mode alternates which format runs first across ten questions (20 calls). Use `--all-variants` for the full three-index by two-format ablation (60 calls).

The JDK builds standard Javadoc from the same Java sources. Each variant uses the same lexical retriever and maximum reading budget. Reports include the chosen page, evidence and answer checks, and per-question elapsed time. Timing includes local retrieval, CLI startup, and the hosted turn; it excludes building the two sites. Account runs record provider input, cached input, cache writes, and output tokens. Cached counts are subsets of input; the local lexical index is read by Python and never sent to the model. Timing varies with provider load and cache state.

The offline run measures page and evidence retrieval across all six variants. Account runs also check the answer against the fixture's expected pattern and require the expected evidence in the retrieved page. Inspect the recorded answers when comparing models. To use a different reader, pass `--reader './your-wrapper'` and `--reader-label 'model and settings'`; the wrapper reads a prompt on stdin and writes an answer to stdout. The default report is `.dev/quality/doc-evals.json`.

### Results: six models over HTTP

Each answer is a cold agent: a fresh CLI process with an empty working directory, one of ten [Commons Codec questions](samples/evals/codec/questions.json), a 60-second budget, and the site served over local HTTP, so it can only fetch pages, as it would from a hosted reference. It starts at `index.html` and must quote the declaration and cite its exact address (`Page.html#anchor`). An answer is grounded when it states the right behavior and cites the right overload. Both sites are built from the same sources with JDK 25: stock Javadoc, and this doclet with its defaults. Costs are at API list prices; Claude cache writes are taken at 1.25× input.

| Model | Grounded | Input tokens | Output tokens | Est. cost | Wall time |
| --- | --- | --- | --- | --- | --- |
| GPT-6 Luna | 🟢 8/10 → 10/10 | 🟢 1.30M → 1.24M | 🟢 6,558 → 5,599 | 🟢 $0.032 → $0.030 | 🟢 202 s → 178 s |
| GPT-6.2 Sol | ⚪ 30/30 → 30/30 | ⚪ 2.25M → 2.26M | 🟢 9,245 → 9,236 | ⚪ $0.93 → $0.94 | ⚪ 375 s → 381 s |
| GPT-6.2 Astra | ⚪ 10/10 → 10/10 | 🟢 760K → 673K | 🟢 3,320 → 3,083 | 🟢 $1.00 → $0.90 | 🟢 167 s → 155 s |
| Claude Sonnet 5.5 | ⚪ 10/10 → 10/10 | 🟢 297K → 216K | 🟢 8,382 → 6,974 | 🟢 $0.20 → $0.19 | 🟢 103 s → 88 s |
| Claude Opus 5.5 | 🟢 9/10 → 10/10 | 🟢 236K → 215K | 🟢 8,656 → 7,490 | 🟢 $0.33 → $0.32 | ⚪ 124 s → 126 s |
| Claude Fable 5.2 | ⚪ 10/10 → 10/10 | ⚪ 293K → 294K | 🟢 9,428 → 8,750 | ⚪ $0.81 → $0.85 | 🟢 115 s → 107 s |
| **Total** | 🟢 77/80 → 80/80 | 🟢 5.14M → 4.91M | 🟢 45,589 → 41,132 | 🟢 $3.32 → $3.23 | 🟢 1085 s → 1036 s |

🟢 ours better · ⚪ equal or at most 5% worse (a pass) · 🔴 ours worse by more

| Model | Docs | Grounded | Input tokens | Cached input | Output tokens | Est. cost | Wall time |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| GPT-6 Luna | Stock Javadoc | 8/10 | 1,304,464 | 1,128,448 | 6,558 | $0.03 | 202 s |
| GPT-6 Luna | Elide doclet | 10/10 | 1,243,426 | 1,080,576 | 5,599 | $0.03 | 178 s |
| GPT-6.2 Sol | Stock Javadoc | 30/30 | 2,250,141 | 1,925,760 | 9,245 | $0.93 | 375 s |
| GPT-6.2 Sol | Elide doclet | 30/30 | 2,263,528 | 1,936,256 | 9,236 | $0.94 | 381 s |
| GPT-6.2 Astra | Stock Javadoc | 10/10 | 759,578 | 685,568 | 3,320 | $1.00 | 167 s |
| GPT-6.2 Astra | Elide doclet | 10/10 | 673,202 | 606,464 | 3,083 | $0.90 | 155 s |
| Claude Sonnet 5.5 | Stock Javadoc | 10/10 | 296,640 | 258,847 | 8,382 | $0.20 | 103 s |
| Claude Sonnet 5.5 | Elide doclet | 10/10 | 216,300 | 176,694 | 6,974 | $0.19 | 88 s |
| Claude Opus 5.5 | Stock Javadoc | 9/10 | 235,521 | 211,980 | 8,656 | $0.33 | 124 s |
| Claude Opus 5.5 | Elide doclet | 10/10 | 214,838 | 189,261 | 7,490 | $0.32 | 126 s |
| Claude Fable 5.2 | Stock Javadoc | 10/10 | 293,045 | 254,439 | 9,428 | $0.81 | 115 s |
| Claude Fable 5.2 | Elide doclet | 10/10 | 293,865 | 248,427 | 8,750 | $0.85 | 107 s |

One trial per model, except GPT-6.2 Sol, whose cost was within a cache miss of stock and was run three times. Token counts include cached input. Wall time includes CLI startup, tool calls and hosted inference. Changes to the grader, each accepting a correct answer its pattern had missed, are listed in [GRADER.md](docs/climb/experiments/six-model/GRADER.md).

```sh
scripts/build-eval-codec
python3 docs/climb/experiments/six-model/run.py .dev/eval-codec/markdown .dev/eval-codec/javadoc .dev/six-model --http
python3 docs/climb/experiments/six-model/report.py .dev/six-model --compare
```

## Branding

The default theme uses the library name. Supply a JSON theme to change the header, light and dark colors, logos, navigation, footer, and source links. For example, save this as `docs/theme.json`:

```json
{
  "productName": "Field Guide SDK",
  "brand": "Field Guide",
  "tokens": {
    "light": { "accent": "#345b84" },
    "dark": { "accent": "#99c4ed" }
  },
  "footer": "Field Guide developer documentation"
}
```

| Entry point | Theme configuration |
| --- | --- |
| Javadoc | Add `--theme docs/theme.json` to the command |
| Gradle | Set `elideDoclet.theme=docs/theme.json` in `gradle.properties` |
| Maven | Add `<configuration><theme>${project.basedir}/docs/theme.json</theme></configuration>` to the plugin |

For a logo, set `logo.light` and `logo.dark` to SVG markup and `logo.alt` to its accessible name. Set `baseUrl` to generate canonical URLs and a sitemap. The renderer accepts the complete [theme definition](https://github.com/elide-dev/components/blob/84a7ea0c8aedf0fa3ee36a40be6c03afbe542671/packages/apidocs/src/theme.ts).

### Company and library brands

A theme can name two brands. `company` is the maker of many libraries: its `name`, `logo`, square `mark` and `url`. `library` is one library's own `name`, `logo` and `mark`. Without a library brand, pages carry the company's logo and use its mark as the favicon. With one, the top bar shows the company's mark, linked to the company's `url`, then the library's logo and name, and the library's mark becomes the favicon. A logo or mark may be SVG markup or the path of an `.svg` file, relative to the theme file.

The `elide` preset is Elide's company brand: Elide's colors, JetBrains Mono, the Elide lockup and mark, and footer links to elide.dev and elide.help. Pass `--theme elide` (Gradle `elideDoclet.theme=elide`, Maven `<theme>elide</theme>`) to use it as is, or extend it for one of Elide's libraries:

```json
{
  "extends": "elide",
  "library": {
    "name": "TruffleCEL",
    "logo": { "light": "trufflecel-logo-light.svg", "dark": "trufflecel-logo-dark.svg", "alt": "" },
    "mark": "trufflecel-mark.svg"
  }
}
```

Leave `logo.alt` empty when the library's name follows the logo, so screen readers do not hear it twice.

### Link previews

With `baseUrl` set, the overview and each guide, package and type page get their own link-preview card: a 1200 by 630 PNG at `social/<page>.png`, which the page's `og:image` names. A card shows the page's kind as the navigator's glyph, its name, its declaration in the theme's syntax colors and its summary, in the theme's colors, with its accent as the card's one bold field. Members share their type's card, since an anchor does not change the URL a preview fetches. Index pages use the theme's `socialImage`.

Cards are drawn during the build, without a browser, by [Takumi](https://github.com/kane50613/takumi)'s WebAssembly renderer, which the doclet carries. Commons Codec's 118 cards take under a second, at 23 to 33 KB each. The `elide` preset draws them on its dark colors; another theme can pick with `"socialCard": { "scheme": "dark" }`, or turn them off with `"socialCard": false`.

### Fonts

A theme may ship font files (`fonts`, as the `elide` preset ships JetBrains Mono) or load families from a font service with `fontStylesheets`, such as Google Fonts:

```json
{
  "fontStylesheets": ["https://fonts.googleapis.com/css2?family=Inter:wght@400..700&display=swap"],
  "tokens": { "light": { "font-sans": "\"Inter\", system-ui, sans-serif" } }
}
```

Pages load these stylesheets only when served. Opened from disk, they make no outside requests and use the fallbacks in each family's stack.

## Standard doclet options

The doclet accepts the standard doclet's common options, so an existing Javadoc configuration keeps working:

- `-link <url>` and `-linkoffline <url> <dir-or-url>` read another Javadoc site's `element-list` (or `package-list`). Types, members and packages from that site link to its pages in signatures and in `{@link}`. Modular sites get a directory per module. For example, `-linkoffline https://docs.oracle.com/en/java/javase/25/docs/api/ <dir with the JDK's element-list>` links JDK types. If a list cannot be read, javadoc prints a warning and the run continues.
- `-tag <name>:<locations>:<header>` defines a custom block tag. Its content follows the description under the header. A tag whose locations include `X` is left out.
- `-windowtitle`, `-doctitle`, `-notimestamp` and `-quiet` work as before.
- Javadoc accepts these options and prints a warning that they have no effect: `-header`, `-bottom`, `-footer`, `-top`, `-use`, `-author`, `-version`, `-splitindex`, `-nonavbar`, `-nodeprecated`, `-nodeprecatedlist`, `-nohelp`, `-noindex`, `-nosince`, `-notree`, `-linksource`, `-stylesheetfile`, `-overview`, `-group`, `-charset`, `-docencoding` and similar presentation options. To change branding and the footer, use a theme.

## Comment problems

By default, any comment the API model cannot represent stops the run with an error, so the reference never silently loses content. Examples are an unknown inline tag, a reference that does not resolve, or `{@inheritDoc}` with nothing to inherit. Each error ends with its category, such as `[reference]`.

To publish while you fix comments, report problems as warnings instead. The affected parts are simplified or left out. `--problems` takes `error` or `warning` and accepts per-category overrides. Later entries win.

```sh
--problems warning                           # every problem is a warning
--problems error,inline-tag=warning          # only unknown inline tags are warnings
--problems warning,reference=error           # everything but unresolved references is a warning
```

Categories: `inheritdoc`, `block-tag`, `inline-tag`, `snippet`, `reference`, `html`, `url`, `value`, `param`, `malformed`, `unsupported`.

| Entry point | Problem severity |
| --- | --- |
| Javadoc | Add `--problems warning` to the command |
| Gradle | Set `elideDoclet.problems=warning` in `gradle.properties` |
| Maven | Add `<configuration><problems>warning</problems></configuration>` to the plugin, or pass `-DelideDoclet.problems=warning` |

## Build and verify

```sh
mise trust
mise install
mise exec -- hk install
elide build
(cd doclet && elide test --coverage --reporter=junit)
scripts/smoke-test
scripts/build-samples && scripts/check-size .dev/pages/signal
elide publish --dry-run
scripts/smoke-test-plugins
```

The standalone test loads the published JAR through Javadoc. `scripts/check-size` holds every sample theme’s site to a size budget: each page’s navigator, shell, and inline SVG, the HTML per page, and the site’s text files. The plugin tests build [one example API](tests/consumer/) with each tool, verify its model, HTML, Markdown, and search assets, then render it again with a custom theme. Run one consumer with `scripts/smoke-test-plugins gradle` or `scripts/smoke-test-plugins maven`.

The shared model and `DocumentationSite.write` have no Javadoc dependencies. Another frontend can produce an `Api.Model` and use the same renderer. The renderer distribution is checked in so building the doclet or using it offline requires no frontend dependency installation. To refresh it from a components checkout, run `scripts/update-renderer /path/to/components`.

To try the plugins before a release, run `elide publish` from the workspace root. Maven uses the local repository automatically. In Gradle, add `mavenLocal()` to `pluginManagement.repositories`. The standalone core remains available as `dev.elide:elide-doclet:<version>` for direct use with `javadoc -doclet dev.elide.doclet.ElideDoclet -docletpath <jar>`.

## Releases

Release Please updates the workspace members together from Conventional Commits on `main`. On release, CI publishes the tested JARs and POMs with checksums to the public Elide Maven repository on R2 and attaches them to the GitHub release.

## Theme gallery

[Browse the sample gallery](https://elide-dev.github.io/doclet/) or edit the [sample themes](samples/themes/). Run `scripts/build-samples` and open `.dev/pages/index.html` to compare the module overview, package, guides, and Java declarations across all eight themes. The gallery links to each rendered reference and its complete JSON configuration. The GraalVM sample uses artwork from the [official brand resources](https://www.graalvm.org/graalvm-brand-guidelines/). The Micronaut sample embeds the [Micronaut wordmark](https://micronaut.io/micronaut-assets/logos/micronaut-horizontal-black.svg). Goggle and Rider use original marks. The Elide theme includes a [feature tour](samples/gallery-guides/feature-tour.md) with annotation contracts, JVM artifact mappings, and [sample build outputs](samples/build-info/README.md).

For an interactive preview, serve the generated folder with `python3 -m http.server 8787 --bind 127.0.0.1 --directory .dev/pages` and open `http://127.0.0.1:8787/preview.html`. Rerun `scripts/build-samples` after editing a theme and reload the preview.
