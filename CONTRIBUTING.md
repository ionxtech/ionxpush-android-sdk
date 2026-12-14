# Contributing

The published library lives in `src/main`. The [Kotlin sample](sample-app/README.md) is a separate Gradle project that resolves the release from `build/maven`. Use Android SDK Platform 36 and the repository's Gradle wrapper.

Maintainers can build and sign the release for the Central Publisher Portal using the [publishing guide](docs/PUBLISHING.md).

## Verify a change

From the repository root with `ANDROID_HOME` set, run:

```powershell
.\gradlew.bat testReleaseUnitTest lintRelease bundleSdkRepository
.\gradlew.bat -p sample-app assembleDebug
```

Use `./gradlew` on macOS or Linux. The JVM tests exercise enrollment, receipt replay, image bounds and action routing. Run the sample instrumentation fixtures with `:sample:connectedDebugAndroidTest`. For changes to service callbacks, permission handling or enrollment identity, also run the [physical-device check](docs/GETTING_STARTED.md#verify-the-first-phone) and describe the build variant, Android version, app state and observed result.

Update the affected guide and changelog when changing an integration contract. For backend-dependent features, state the payload or endpoint, which Android code implements it and how a consuming app can verify it. Use placeholders in examples and omit credentials, tokens and device identifiers from issue reports.

## Public SDK scope

Publish the Android client, sample, and the request and response formats an installed app needs. Use example values in source, documentation and test fixtures. SDK 0.2.0-beta01 calls installation enrollment and scoped device receipt endpoints.

Keep Firebase service account credentials, encryption keys, database credentials, campaign execution, billing, subscription logic and administrative APIs in the private backend. Keep release signing keys and Maven Central credentials in the maintainer's keyring or release secret store. Public release artifacts may include detached signatures and checksums.
