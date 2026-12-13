# Configure each Android build

| Input | Value |
| --- | --- |
| `IONXPUSH_API_ORIGIN` | HTTPS API origin, optionally with a port. Leave out credentials, query, fragment and any path such as `/v1`. |
| `IONXPUSH_APP_ID` | App ID returned by Control Center. Valid characters are letters, digits, underscores and hyphens. |
| `IONXPUSH_ENROLLMENT_KEY` | Mobile key for this app and environment, formatted as `ix_enroll_` followed by 64 lowercase hexadecimal characters. |

Supply the three values via user-level Gradle properties or CI's `ORG_GRADLE_PROJECT_` environment variables. The sample compiles them into the host APK, where someone with a copy can read them. Use the app-scoped mobile enrollment key for that reason. Keep Firebase service account credentials and administrative access on the backend.

For a host using generated `BuildConfig` fields, add the following to the app's `build.gradle.kts`. This example requires the properties at build time. The [sample build](../sample-app/build.gradle.kts) also supports compiling an unconfigured demo.

```kotlin
import groovy.json.JsonOutput

android {
    buildFeatures { buildConfig = true }
    defaultConfig {
        for (name in listOf("IONXPUSH_API_ORIGIN", "IONXPUSH_APP_ID", "IONXPUSH_ENROLLMENT_KEY")) {
            buildConfigField("String", name, JsonOutput.toJson(providers.gradleProperty(name).get()))
        }
    }
}
```

Use matching Firebase client files, origins, app IDs and enrollment keys for each build environment. After key rotation, distribute the replacement and call `init` with it. At the same endpoint the SDK retains the installation UUID. Token refresh also reuses it. Changing the endpoint or clearing app data creates a new identity on the next initialization.

## Local API

For a USB-connected test phone, start the backend on port 8787 and run `adb reverse tcp:8787 tcp:8787`. Use `http://127.0.0.1:8787` as the debug origin. An Android emulator can use `http://10.0.2.2:8787`. Android also needs a debug cleartext allowance for the selected host. The [sample debug network policy](../sample-app/src/debug/res/xml/local_api.xml) covers those two addresses. Use HTTPS in release builds.

The app owns its opt-in flow and notification settings. Permission controls display. Enrollment runs when the host calls `init` and is independent of Android's runtime notification permission.
