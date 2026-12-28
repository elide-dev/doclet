# Elide Doclet reference

## Java annotation contracts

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
  The HTML type header shows the lowest Java release targeted by the matching class files.
  Hover over the release number for each artifact’s bytecode version, multi-release entry and
  preview status. The Markdown page lists these details with direct links to the artifacts.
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
| `elide` | Elide's colors, Inter, Instrument Sans, JetBrains Mono, logo and mark, and footer links to elide.dev and elide.help ([company and library brands](#company-and-library-brands)) |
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

On a version's module list, press `/` to search across modules. Use the arrow keys to select a result, Enter to follow it and Escape to clear the query. Search ranks exact names ahead of partial matches. The catalog bundles the search element locally, so it also works over `file:` URLs.

A guide suite is a directory of Markdown files using the same title and first-paragraph summary format as module guides. In a suite, write links as `[label](api/<module>/<declaration-id>)`. Kotlin types also accept their qualified name. The catalog validates links against that version’s Java and Kotlin models, adds backlinks on the declaration pages, and makes all suites and modules searchable from the reference search box. Keep drafts under a `drafts/` directory. Set `"includeDrafts": true` on a preview version to include them. [Shared Java and Kotlin sample](https://elide-dev.github.io/doclet/catalog/latest/guides/handbook/guides/runtime-greetings.html)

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

For a logo, set `logo.light` and `logo.dark` to SVG markup and `logo.alt` to its accessible name. Set `baseUrl` to generate canonical URLs and a sitemap. The renderer accepts the complete [theme definition](https://github.com/elide-dev/components/blob/e187fa79c46c5ae00536f7606adf68c9f3f4b690/packages/apidocs/src/theme.ts).

### Company and library brands

A theme can name two brands. `company` is the maker of many libraries: its `name`, `logo`, square `mark` and `url`. `library` is one library's own `name`, `logo` and `mark`. Without a library brand, pages carry the company's logo and use its mark as the favicon. With one, the top bar shows the company's mark, linked to the company's `url`, then the library's logo and name, and the library's mark becomes the favicon. A logo or mark may be SVG markup or the path of an `.svg` file, relative to the theme file.

The `elide` preset is Elide's company brand: Elide's colors, Inter, Instrument Sans, JetBrains Mono, the Elide lockup and mark, and footer links to elide.dev and elide.help. Pass `--theme elide` (Gradle `elideDoclet.theme=elide`, Maven `<theme>elide</theme>`) to use it as is, or extend it for one of Elide's libraries:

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

### Symbol links

Use **Link** on a package, type or member to copy its URL. For an overloaded method the URL includes the parameter types. Browsers with rich clipboard support also copy an HTML link with `data-apidocs-symbol="apidocs-symbol/1"`, the qualified name and the declaration kind. Plain-text destinations receive the URL.

### Link previews

With `baseUrl` set, the overview and each guide, package and type page get a 1200 by 630 PNG at `social/<page>.png`, named by the page's `og:image`. The overview shows package, type and member counts. Type cards break members down by kind and show release or deprecation information when available. Members share their type's card. Index pages use the theme's `socialImage`.

The bundled [Takumi](https://github.com/kane50613/takumi) WebAssembly renderer draws cards during the build without a browser. Cards default to light. Set `"socialCard": { "scheme": "dark" }` for dark cards or `"socialCard": false` to disable them.

### Fonts

A theme may ship font files (`fonts`, as the `elide` preset ships Inter, Instrument Sans and JetBrains Mono) or load families from a font service with `fontStylesheets`, such as Google Fonts:

```json
{
  "fontStylesheets": ["https://fonts.googleapis.com/css2?family=Inter:wght@400..700&display=swap"],
  "tokens": { "light": { "font-sans": "\"Inter\", system-ui, sans-serif" } }
}
```

Pages load these stylesheets only when served. Opened from disk, they make no outside requests and use the fallbacks in each family's stack.

## Build tool compatibility

The Gradle plugin supports the configuration cache and is tested back to Gradle 7.6.4. Gradle and Javadoc can run on separate JDKs. For example, run Gradle 7.6.4 on JDK 17 and select JDK 21 for its documentation tasks in `build.gradle.kts`.

```kotlin
tasks.withType<Javadoc>().configureEach {
    executable = "/path/to/jdk-21/bin/javadoc"
}
```

Maven 3.6.3+ can run the plugin on JDK 17+. Select JDK 21+ for Javadoc through Maven toolchains or `-DjavadocExecutable=/path/to/jdk-21/bin/javadoc`. The plugin supports parallel reactor builds and uses `project.build.sourceEncoding` or UTF-8. Override it with `<encoding>` in the plugin configuration.

## Output options

Omit the Markdown pages, agent indexes, or JSON model with `--no-markdown`, `--no-llms`, or `--no-model`. In Gradle, pass boolean switches through the Javadoc task, for example `options.addBooleanOption("-no-markdown", true)`.

Open `index-all.md` and follow the first letter of the declaration name. For example, look for `decode` in `index-all/D.md`. Each record in `contracts.ndjson` gives its signature and canonical member link. When a record has `detailsOmitted: true`, follow that link for the full prose. From this checkout, pass a local directory to search its full index or use `--html-entry` to follow links from the overview. When a question names one top-level type, the HTML reader can read its Markdown page directly. Check the returned path, anchor and excerpt before relying on an answer.

```sh
python3 scripts/query_docs.py build/docs --html-entry 'What does Example.find(String) return?'
python3 scripts/query_docs.py https://elide-dev.github.io/doclet/graalvm/ 'What compiler arguments does BuildPlan.defaults use?'
```

For pages that work as single files, pass `--standalone` (Gradle `elideDoclet.standalone=true`, Maven `<standalone>true</standalone>`). Each page then carries the whole navigator, its stylesheets and its scripts, and its favicon and logos as data URLs. Fonts and the search index stay in `assets/`, and a page opened by itself falls back to the reader’s fonts.

For a server that sends precompressed files, pass `--precompress` (Gradle `elideDoclet.precompress=true`, Maven `<precompress>true</precompress>`). Each text file then gets its Brotli (`.br`) and zstd (`.zst`) forms beside it. `.ignore` keeps them out of recursive searches.

External `{@snippet file=...}` and `{@snippet class=...}` examples resolve as they do in the standard doclet: from the documented package's `snippet-files` directory, or from the roots of `--snippet-path <dir>[:<dir>...]`. A `region` selects the lines between `@start region=...` and its `@end`. Markup comments (`@start`, `@end`, `@highlight`, `@replace`, `@link`) are removed, and `@replace` applies its replacement. A snippet file or region that cannot be found is a `snippet` problem (see `--problems`).

For a standalone model export, use `--model-only`. It writes `api.json` into the output directory and skips the JavaScript runtime. Use an empty directory for a model-only build.

## Standard doclet options

The doclet accepts the standard doclet's common options, so an existing Javadoc configuration keeps working:

- `-link <url>` and `-linkoffline <url> <dir-or-url>` read another Javadoc site's `element-list` (or `package-list`). Types, members and packages from that site link to its pages in signatures and in `{@link}`. Standard modular Javadoc sites get a directory per module. For Doclet sites, keep `apidocs-links.json` (or the older `api.json`) alongside `element-list` when linking offline. This lets the doclet select the package URL and skip unpublished types. The compact index also identifies Astro URLs. For example, `-linkoffline https://docs.oracle.com/en/java/javase/25/docs/api/ <dir with the JDK's element-list>` links JDK types. If a list cannot be read, javadoc prints a warning and the run continues.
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
(cd doclet && elide test --coverage --report html,junit --report-dir .dev/reports/ci)
scripts/smoke-test
scripts/build-samples && scripts/check-size .dev/pages/signal
elide publish --dry-run
scripts/smoke-test-plugins
```

The standalone test loads the published JAR through Javadoc. `scripts/check-size` holds every sample theme’s site to a size budget: each page’s navigator, shell, and inline SVG, the HTML per page, and the site’s text files. The plugin tests build [one example API](../tests/consumer/) with each tool, verify its model, HTML, Markdown, and search assets, then render it again with a custom theme. Run one consumer with `scripts/smoke-test-plugins gradle` or `scripts/smoke-test-plugins maven`.

The shared model and `DocumentationSite.write` have no Javadoc dependencies. Another frontend can produce an `Api.Model` and use the same renderer. The renderer distribution is checked in so building the doclet or using it offline requires no frontend dependency installation.

To refresh it, run `scripts/update-renderer /path/to/components` with a checkout containing the pinned commit. The script extracts that commit into a temporary directory, builds the private `@elide-dev/apidocs` workspace and verifies the matching `@elide-dev/code-core` npm archive before bundling search. When the code-core version changes, update the checksum in `scripts/renderer-code-core` using `npm view @elide-dev/code-core@VERSION dist.integrity`.

The renderer uses [Components commit `e187fa7`](https://github.com/elide-dev/components/commit/e187fa79c46c5ae00536f7606adf68c9f3f4b690). [Components PR #212](https://github.com/elide-dev/components/pull/212) connects the `eld-docs-catalog-search` Web Component to the standalone catalog. Its controls and results live in Shadow DOM. API articles and module links remain readable without JavaScript.

The refresh checks generated CSS classes and their use in markup with `bun run styles:check`. Turborepo runs strict TypeScript checks, React Doctor and the renderer build. Catalog and unused CSS tests run before copying the distribution.

The refresh uses the pinned workspace's Turborepo build graph. Its local cache survives the temporary checkout under `/build/caches/turbo/doclet` when the shared Turbo cache is writable, otherwise under `$XDG_CACHE_HOME/elide-doclet/turbo` (default `~/.cache/elide-doclet/turbo`). Set `TURBO_CACHE_DIR` to an absolute path to override it. For Elide Cloud, supply a short-lived `BUILD_LEASE_TOKEN` for the `elide-dev-components` project. Remote access defaults to reads. Only trusted builds with a writable lease should set `BUILD_CACHE_PUSH=true`. Ordinary `elide build` uses the bundled files and needs no lease.

To try the plugins before a release, run `elide publish` from the workspace root. Maven uses the local repository automatically. In Gradle, add `mavenLocal()` to `pluginManagement.repositories`. The standalone core remains available as `dev.elide:elide-doclet:<version>` for direct use with `javadoc -doclet dev.elide.doclet.ElideDoclet -docletpath <jar>`.
