# Feature tour

Follow the Runtime Kit sample from its API contracts through the build artifacts and generated documentation formats.

## API contracts

- [PlanCatalog](api/example.runtime.PlanCatalog) shows a thread-safety badge, a package-wide nullness default, a custom hot-path annotation, and a linked snippet.
- [find](api/example.runtime.PlanCatalog#find(java.lang.String)) has an implied non-null input and an explicitly nullable result. Its Markdown Javadoc includes an API note, implementation requirements, and implementation notes.
- [names](api/example.runtime.PlanCatalog#names()) shows an explicit qualifier inside a generic type. [lookup](api/example.runtime.PlanCatalog#lookup(java.lang.String)) opts out of the package default and is deprecated for removal.
- [BuildPlan](api/example.runtime.BuildPlan), [Planner](api/example.runtime.Planner), [BuildStep](api/example.runtime.BuildStep), [Target](api/example.runtime.Target), [HotPath](api/example.runtime.HotPath), and [PlanException](api/example.runtime.PlanException) exercise records, sealed types, generic interfaces, enums, annotations, and checked exceptions.

## Build information

- [Native Image](../build-info/native-image.html) shows reachability registrations sourced from the JAR and the Oracle GraalVM report in a sandboxed preview.
- [JVM artifacts](../build-info/jvm-artifacts.html) maps API types to a modular multi-release JAR, a JMOD, and a class directory. Follow a type's artifact badges to compare its Java 17 and 21 bytecode entries.
- [Attachments](../build-info/attachments.html) contains the generated CycloneDX SBOM, the full Native Image report, a JAR manifest, and example JUnit, JaCoCo, and ProGuard mapping reports.

## Read and query the reference

- Use the navigator, search, type hover cards, and member signatures in HTML. [The alphabetical index](../index-all.html) and [deprecated API index](../deprecated.html) provide alternate entry points.
- Read the [Markdown reference](../example/runtime/PlanCatalog.md), download the [API model](../api.json), or query [declaration contracts](../contracts.ndjson). The [llms.txt index](../llms.txt) points to the other Markdown pages.
- See the [shared Java and Kotlin handbook](https://elide-dev.github.io/doclet/catalog/latest/guides/handbook/guides/runtime-greetings.html) for the Dokka frontend, Kotlin signatures, and cross-module links.
