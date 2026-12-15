# Maven Central

This workflow publishes the core `dev.elide:elide-doclet` artifact under **Apache-2.0 OR MIT**.
The [Apache license](../doclet/src/main/resources/META-INF/licenses/extractor-APACHE.txt)
and [MIT license](../doclet/src/main/resources/META-INF/licenses/extractor-MIT.txt)
travel in the JAR. Bundled third-party assets retain their own licenses. Plugin artifacts
continue to ship via Elide Maven and GitHub Releases.

## One-time setup

Verify the `dev.elide` namespace in [Central Portal](https://central.sonatype.com/).
Publish the signing key's public half to a [supported keyserver](https://central.sonatype.org/publish/requirements/gpg/).
Restrict the GitHub environment `maven-central` to main, configure release reviewers and
provision the following environment secrets.

| Secret | Value |
| --- | --- |
| `PUBLISH_USER_CENTRAL` and `PUBLISH_TOKEN_CENTRAL` | Central Portal user token pair |
| `SIGNING_KEY` | ASCII-armored private OpenPGP signing key |
| `SIGNING_PASSPHRASE` | Signing key passphrase |

## Publish a release

1. Wait for the normal release workflow to attach the tested JAR and `SHA256SUMS`.
2. Run **Maven Central** from main with the stable version (without `v`) and `stage`.
   The job verifies the GitHub release checksum, takes sources from the matching tag,
   renders Javadoc with the released Doclet, and resolves the staged JAR with Maven and Gradle.
   It signs the four artifacts and submits a [user-managed deployment](https://central.sonatype.org/publish/publish-portal-api/).
3. Review the deployment ID in Central Portal and publish it there. Check any existing
   deployment before retrying a failed or timed-out upload. Published versions are immutable.
4. Once Central has synced, run the workflow with the same version and `verify`.
   Both consumers use empty caches and Central alone. Their downloaded JARs must match
   the tested GitHub release byte for byte.

## Test without publishing

Run `elide publish --dry-run`, then `scripts/test-central path/to/elide-doclet-VERSION.jar`
with the versioned core JAR under `doclet/.dev/staging/publish/maven/`. The test creates
a disposable signing identity, signs and unpacks the bundle, and verifies local resolution
with both clients. It needs a JDK, Node.js, GnuPG, zip, unzip, Maven and Gradle.
