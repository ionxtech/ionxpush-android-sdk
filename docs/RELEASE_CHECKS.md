# Reproduce SDK release checks

Use JDK 21, Python 3.10+, Android SDK Platform 36, Build Tools 35.0.0 and the checked-in Gradle 8.13 wrapper. Set `ANDROID_HOME` and put `adb` on PATH. Run from the SDK root. On Windows use `python` and `.\gradlew.bat`.

## Build and test

```sh
python3 release/check_wrapper.py
python3 release/test_gates.py
python3 release/test_slack.py
./gradlew --no-scan :lintRelease :testReleaseUnitTest :assembleRelease :sample:assembleDebug
```

[SDK checks](../.github/workflows/checks.yml) runs these checks for pull requests, pushes to `main` and release runs. The gate tests cover beta and stable versions, mismatched tags, failed tests, failed consumers, Windows cleanup and the release-notes archive. Slack tests use a mocked webhook. The reports include JVM XML and release lint XML.

## Device matrix

Use one clean Google APIs x86_64 emulator at a time for API 23, 33 and 36. These checks run on trusted branch and release builds.

```sh
./gradlew --no-scan :sample:connectedDebugAndroidTest :sample:assembleRelease
python3 release/denied_permission.py
```

The debug tests exercise notification rendering, distinct action intents, dismissal, enrollment identity and replay with simulated transport. The second command runs a separate denied-permission check on API 33+. The release task builds the R8-minified sample. Live Firebase and minified phone acceptance follow the [sample checklist](../sample-app/README.md#genuine-fcm-delivery).

## Rehearse a candidate

Use a new output directory and the version from `build.gradle.kts`. For example, with the beta checkout run the following.

```sh
python3 release/candidate.py v0.2.0-beta01 build/rehearsal --rehearsal
```

This command produces local evidence without creating a tag or uploading anything. A real candidate requires a clean checkout at the exact matching tag. Rehearsal manifests cannot pass the protected upload check.

The [candidate builder](../release/candidate.py) publishes to a temporary Maven directory, inspects the files and builds a standalone sample with an empty Gradle home. The sample resolves only that repository for the SDK and checks the expected AAR digest. CI can use Google's Maven Central mirror for other dependencies. The public consumer uses `google()` and `mavenCentral()` with no SDK fallback.

| Candidate output | Evidence |
| --- | --- |
| `repository/` | AAR, POM, Gradle module metadata, sources and Javadoc |
| `candidate.json` | Revision, tag, coordinate, rehearsal flag, consumer result and SHA-256 values |
| `release-notes.md` | Exact copy of [docs/CHANGELOG.md](CHANGELOG.md) |

For the published beta, [verify the Central AAR](../sample-app/README.md#verify-the-published-aar). For a new release, follow [approvals and recovery](RELEASE_APPROVAL.md).
