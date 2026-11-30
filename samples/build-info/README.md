# Runtime Kit build outputs

The gallery compiles its API as a modular multi-release JAR, a JMOD, and a Java 21 class directory. The manifest comes from the generated JAR. The JUnit, JaCoCo, and ProGuard mapping files are illustrative fixtures.

The checked-in HTML report and CycloneDX SBOM come from an Oracle GraalVM 25.3.4.1 build of the sample entry point on macOS arm64. The report is stored as gzip and decompressed without changes before the doclet stages its preview and download.

The Native Image build used these options with the sample classes and the metadata under `native/` packaged into the application JAR.

```sh
native-image -O0 --parallelism=4 --emit build-report=runtime-kit-build-report.html \
  --enable-sbom=export -jar runtime-kit-1.0.jar
```
