# Configure each Android build

| Input | Value |
| --- | --- |
| `IONXPUSH_API_ORIGIN` | HTTPS API origin, optionally with a port. Leave out credentials, query, fragment and any path such as `/v1`. |
| `IONXPUSH_APP_ID` | App ID returned by Control Center. Valid characters are letters, digits, underscores and hyphens. |
| `IONXPUSH_ENROLLMENT_KEY` | Mobile key for this app and environment, formatted as `ix_enroll_` followed by 64 lowercase hexadecimal characters. |

Supply these values in `~/.gradle/gradle.properties` (Windows `%USERPROFILE%\.gradle\gradle.properties`) or through CI variables such as `ORG_GRADLE_PROJECT_IONXPUSH_ENROLLMENT_KEY`. User-level values apply across projects. Check which app and environment they select before building a different app.

```properties
IONXPUSH_API_ORIGIN=https://api.example.com
IONXPUSH_APP_ID=your-app-id
IONXPUSH_ENROLLMENT_KEY=replace-locally
```

The sample compiles these properties into the host APK, where someone with a copy can read them. Use only the scoped mobile key. Keep workspace sessions, server credentials and publishing keys out of Android builds.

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

## Developer handoff

The app owner signs in to Control Center to register the app and manage enrollment. If enrollment is active, use the existing key from the owner's private configuration. Enabling push again rotates the key and can interrupt enrollment and receipt delivery for installed clients. Coordinate any replacement with a client update.

A developer or AI coding assistant can integrate the SDK using the [published dependency](INSTALLATION.md), the property names above and approved routes. Let the owner populate the values privately and provide the [matching Firebase client](FIREBASE_SETUP.md). Keep actual keys and session cookies out of prompts, commits, logs and screenshots. Building the local fixture requires no workspace login.

## Local API

For a USB-connected test phone, start the backend on port 8787 and run `adb reverse tcp:8787 tcp:8787`. Use `http://127.0.0.1:8787` as the debug origin. An Android emulator can use `http://10.0.2.2:8787`. Android also needs a debug cleartext allowance for the selected host. The [sample debug network policy](../sample-app/src/debug/res/xml/local_api.xml) covers those two addresses. Use HTTPS in release builds.

The app owns its opt-in flow and notification settings. Permission controls display. Enrollment runs when the host calls `init` and is independent of Android's runtime notification permission.
