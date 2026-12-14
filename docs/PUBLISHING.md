# Publish the Android SDK to Maven Central

**Current release** · [`in.ionxtech:push-android-sdk:0.2.0-beta01`](https://repo.maven.apache.org/maven2/in/ionxtech/push-android-sdk/0.2.0-beta01/) · [Source tag](https://github.com/ionxtech/ionxpush-android-sdk/tree/v0.2.0-beta01) · [Successful deployment](https://github.com/ionxtech/ionxpush-android-sdk/actions/runs/49382797448)

For app integration, follow [Installation](INSTALLATION.md). Maintainers use [SDK release](../.github/workflows/release.yml) for new versions. Published Central coordinates are immutable.

## Prepare a new version

1. Confirm a new version is unused. The [candidate script](../release/candidate.py) accepts `X.Y.Z` or `X.Y.Z-betaNN` with two beta digits. The Git tag must be the exact version prefixed with `v`. Use the same version in the [library](../build.gradle.kts), both standalone dependency declarations in the [sample](../sample-app/build.gradle.kts) and candidate examples. Keep published hashes tied to their original versions.
2. Move the relevant **Unreleased** entries into a version section in [docs/CHANGELOG.md](CHANGELOG.md). Update the integration guides and review [attribution](ATTRIBUTION.md). The candidate archive includes this changelog as `release-notes.md`.
3. Run the [release checks](RELEASE_CHECKS.md). Obtain the approved sample and host app [phone results](../sample-app/README.md#genuine-fcm-delivery) before a stable release. Record the scope and outstanding checks for a beta.
4. Follow the [approval procedure](RELEASE_APPROVAL.md) to tag, validate, publish and verify. Use the release run's own candidate manifest when reviewing each upload.
5. After the public consumer passes, link the published version, source tag, verification run and AAR checksum in the README, installation guide, sample instructions and changelog.

## Choose the right artifact

| Output | Intended use |
| --- | --- |
| `build/distributions/ionxpush-android-sdk-<version>-maven.zip` | Local Maven development repository. It can contain earlier local versions. |
| `release-candidate-<run ID>-<attempt>` | GitHub artifact with the five unsigned files, `candidate.json` and release notes. The job signs the tested bytes after approval. |
| `build/distributions/push-android-sdk-<version>-central.zip` | Locally signed bundle for separately approved manual publication. |

## Manual recovery

First [check the existing deployment](RELEASE_APPROVAL.md#resume-or-recover). Start a manual upload only if the owner approves that path and there is no deployment to resume.

1. Use the reviewed revision and the [release toolchain](RELEASE_CHECKS.md). Select an authorized publisher for the [Central namespace](https://central.sonatype.org/register/namespace/). Confirm the approved public GPG key is discoverable and verify its full fingerprint. Keep private material outside the checkout. [Signing requirements](https://central.sonatype.org/publish/requirements/gpg/)
2. Set `signing.gnupg.keyName` to the approved fingerprint and `signing.gnupg.executable` to `gpg` or its absolute path in user-level Gradle properties. Unlock the key with the local GPG agent.
3. Build the signed bundle from the SDK root. The Gradle tasks use local GnuPG and do not require a Portal token.

```powershell
.\gradlew.bat --no-scan :testReleaseUnitTest :lintRelease :bundleSdkRepository
.\gradlew.bat --no-scan -p sample-app assembleDebug
.\gradlew.bat --no-scan -PcentralRelease=true :bundleMavenCentral
```

4. Extract the Central ZIP and inspect the version directory. Verify each detached signature with `gpg --verify <file>.asc <file>`. Check the AAR, POM, module metadata, sources and Javadoc against the reviewed digests and [Central requirements](https://central.sonatype.org/publish/requirements/). If a rebuild changes bytes, repeat review and consumer verification for those exact files.
5. Use the [Portal upload guide](https://central.sonatype.org/publish/publish-portal-upload/). Record the deployment ID and wait for `VALIDATED`. Obtain separate publication approval before promotion. After `PUBLISHED`, verify the exact AAR and launch the standalone sample from Central.
