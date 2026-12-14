# Install SDK 0.2.0-beta01

## Install from Maven Central

The [public beta](https://repo.maven.apache.org/maven2/in/ionxtech/push-android-sdk/0.2.0-beta01/) supports Android 6.0 (API 23) and later. When upgrading from local `0.1.0` or a beta build, remove SDK repository overrides, local AAR dependencies, project dependencies and SDK substitutions. Keep these repositories in the project's `settings.gradle.kts`.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

Add the dependency to your app module's `build.gradle.kts`.

```kotlin
dependencies {
    implementation("in.ionxtech:push-android-sdk:0.2.0-beta01")
}
```

Gradle resolves the dependencies declared in the [POM](https://repo.maven.apache.org/maven2/in/ionxtech/push-android-sdk/0.2.0-beta01/push-android-sdk-0.2.0-beta01.pom), including Firebase Messaging, AndroidX Core, WorkManager and Gson. Continue with [Firebase setup](FIREBASE_SETUP.md). Existing system-rendered integrations can opt into [SDK rendering](RICH_NOTIFICATIONS.md) separately.

## Verify resolution

From your app's project root, check the selected version. Replace `app` and `debugRuntimeClasspath` if your module or variant differs.

```sh
./gradlew :app:dependencyInsight --dependency push-android-sdk --configuration debugRuntimeClasspath
```

The result should include `in.ionxtech:push-android-sdk:0.2.0-beta01`. To verify the actual AAR against the approved SHA-256, use the [standalone sample](../sample-app/README.md#verify-the-published-aar). See the [changelog](CHANGELOG.md) for version history.

## Install from a local bundle for development

To test SDK source changes, use JDK 21 and Android SDK Platform 36. Set `ANDROID_HOME` or set `sdk.dir` in an uncommitted `local.properties`. Run these tasks from the SDK root on Windows.

```powershell
.\gradlew.bat testReleaseUnitTest bundleSdkRepository
```

On macOS or Linux use `./gradlew`. The repository is in `build/maven`. To distribute it, extract `build/distributions/ionxpush-android-sdk-0.2.0-beta01-maven.zip` and use the directory containing `in/` as the Maven root. Make that directory available on CI as well.

In the consuming project's `settings.gradle.kts`, reserve the SDK coordinate for the local repository. This prevents Gradle from silently selecting the published version when both have the same coordinate. Adjust the path for your checkout.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        exclusiveContent {
            forRepository {
                maven { url = uri("../ionxpush-android-sdk/build/maven") }
            }
            filter { includeModule("in.ionxtech", "push-android-sdk") }
        }
    }
}
```

Use the same app dependency shown above. Remove the `exclusiveContent` block to return to the published release.
