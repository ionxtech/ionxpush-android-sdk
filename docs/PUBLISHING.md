# Publish the Android SDK to Maven Central

The Gradle release publication builds an Android AAR with coordinates `in.ionxtech:push-android-sdk:0.2.0-beta01`. Its POM identifies ionXtech as the developer, Apache-2.0 as the license and the [SDK repository](https://github.com/ionxtech/ionxpush-android-sdk) as its source. This procedure uses the Central Publisher Portal's browser upload.

The [protected release procedure](RELEASE_APPROVAL.md) describes the repeatable CI path and separate upload and publication approvals. The commands below support local packaging and authorized manual recovery.

## Set up the publisher

1. Sign in to Central Publisher Portal with a publisher account authorized for `in.ionxtech`. To claim that namespace, verify ownership of `ionxtech.in` using the DNS TXT record supplied by the portal. An existing namespace administrator can grant publisher access. [Namespace registration](https://central.sonatype.org/register/namespace/)
2. Install GnuPG and select the ionXtech release signing key. Use `gpg --list-secret-keys --keyid-format long` to find its fingerprint. Keep the private key in your keyring and unlock it with your GPG agent when signing. Publish the **public** key to a Central-supported keyserver, for example with `gpg --keyserver keyserver.ubuntu.com --send-keys FINGERPRINT`. [Central signing requirements](https://central.sonatype.org/publish/requirements/gpg/)
3. In your user-level `~/.gradle/gradle.properties`, set `signing.gnupg.keyName=FINGERPRINT` to the full release fingerprint. Set `signing.gnupg.executable=gpg` or the absolute executable path if needed. On Windows use forward slashes in that path.

## Build the release

Use the SDK repository at the revision you intend to release. Set the version in `build.gradle.kts` and match the README, installation guide, changelog and sample dependency to it. Each published Central version is immutable. [Central requirements](https://central.sonatype.org/publish/requirements/)

From the repository root on Windows with a JDK and Android SDK Platform 36 installed, run:

```powershell
.\gradlew.bat testReleaseUnitTest lintRelease bundleSdkRepository
.\gradlew.bat -p sample-app assembleDebug
.\gradlew.bat -PcentralRelease=true bundleMavenCentral
```

On macOS or Linux use `sh gradlew` in place of `.\gradlew.bat`. The first two commands check the library and build a consumer against the local Maven release. The third signs the publication through GnuPG and writes `build/distributions/push-android-sdk-0.2.0-beta01-central.zip`. No Central token is required to create this file.

Inside the Central ZIP, `in/ionxtech/push-android-sdk/0.2.0-beta01/` contains the AAR, POM, Gradle module metadata, sources JAR and Javadoc JAR, with their detached signatures and checksums. To check the signer before upload, extract the ZIP and run `gpg --verify push-android-sdk-0.2.0-beta01.aar.asc push-android-sdk-0.2.0-beta01.aar` in that directory. Compare the reported fingerprint with the release key.

## Upload and verify availability

1. Open **Publish Component** in the portal, enter the release coordinates as the deployment name, and upload the **-central.zip**. The separate **-maven.zip** is for local development. [Portal upload guide](https://central.sonatype.org/publish/publish-portal-upload/)
2. Review the deployment's validation result. For an error, open its details, correct the reported issue and replace the failed deployment. Publish the validated deployment when ready for public distribution.
3. After publication, confirm that the [0.2.0-beta01 POM](https://repo.maven.apache.org/maven2/in/ionxtech/push-android-sdk/0.2.0-beta01/push-android-sdk-0.2.0-beta01.pom) resolves. Build a consumer using only `google()` and `mavenCentral()` with the dependency from the [installation guide](INSTALLATION.md). Update the README's availability note once the artifact resolves.
