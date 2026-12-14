# Contributing

The published library lives in `src/main`. The [Kotlin sample](sample-app/README.md) uses the working SDK as `:sample`. Its standalone build uses `build/maven` by default or Maven Central with `-PsdkRepository=central`. Use JDK 21, Android SDK Platform 36 and the Gradle wrapper.

Maintainers can build and sign the release for the Central Publisher Portal using the [publishing guide](docs/PUBLISHING.md).

## Verify a change

From the repository root with `ANDROID_HOME` set, run:

```powershell
python release/check_wrapper.py
python release/test_gates.py
python release/test_slack.py
.\gradlew.bat --no-scan :testReleaseUnitTest :lintRelease :bundleSdkRepository :sample:assembleDebug
.\gradlew.bat -p sample-app assembleDebug
```

Use `./gradlew` on macOS or Linux. The JVM tests exercise enrollment, receipt replay, image bounds and action routing. Run the sample instrumentation fixtures with `:sample:connectedDebugAndroidTest`. For changes to service callbacks, permission handling or enrollment identity, also run the [physical-device check](docs/GETTING_STARTED.md#verify-the-first-phone) and describe the build variant, Android version, app state and observed result.

Add changes under **Unreleased** in [docs/CHANGELOG.md](docs/CHANGELOG.md). The [candidate script](release/candidate.py) copies it to `release-notes.md` in the candidate archive. Update the affected guide for any contract change. Describe the payload or endpoint, the Android implementation and how a consuming app can verify it. Use placeholders and omit credentials, tokens and device identifiers from reports.

See [release checks](docs/RELEASE_CHECKS.md) for the emulator matrix and clean consumer. [Slack notifications](docs/RELEASE_APPROVAL.md#slack-alerts) run inside the existing jobs. Test message changes with the mock webhook in `release/test_slack.py`.

## Public SDK scope

Publish the Android client, sample, and the request and response formats an installed app needs. Use example values in source, documentation and test fixtures. SDK 0.2.0-beta01 calls installation enrollment and scoped device receipt endpoints.

Keep Firebase service account credentials, encryption keys, database credentials, campaign execution, billing, subscription logic and administrative APIs in the private backend. Keep release signing keys and Maven Central credentials in the maintainer's keyring or release secret store. Public release artifacts may include detached signatures and checksums.
