# Reproduce SDK release checks

Use JDK 21, Python 3.10 or newer and Android SDK Platform 36 with Build Tools 35.0.0. Set `ANDROID_HOME` to the SDK path. From the checkout root:

```sh
python3 release/check_wrapper.py
./gradlew --no-scan :lintRelease :testReleaseUnitTest :assembleRelease :sample:assembleDebug
./gradlew --no-scan :sample:assembleRelease
./gradlew --no-scan :sample:connectedDebugAndroidTest
python3 release/denied_permission.py
```

On Windows use `python` and `.\gradlew.bat`. For the trusted-branch matrix, run the final command with one clean Google APIs x86_64 emulator connected at a time, on API 23, 33 and 36. The tests grant notification permission on API 33+ and exercise its denied state. Offline replay uses a deterministic failed transport followed by an acknowledgment. Each CI device job runs the minified build. PRs use fixture builds with no release secrets or live client configuration.

To exercise the three fail-closed paths, run `python release/test_gates.py`. For an unsigned rehearsal, set `ANDROID_HOME` and run `python release/candidate.py v0.2.0-beta01 build/rehearsal --rehearsal` using a new output directory. The tag gate requires an exact version and a clean tagged commit for an actual candidate. The consumer starts from copied sample source with an empty Gradle user home and an exclusive SDK repository. Its AAR digest must match the candidate. The output contains the five publication files, their SHA-256 values, source revision, consumer result and release notes. CI archives test XML separately.

The release workflow also runs these checks on its selected tag. Device and JVM XML reports and the lint report are workflow evidence. Protect the default branch and release tags before enabling these jobs. Follow the [physical-device procedure](../sample-app/README.md) for separate live acceptance.
