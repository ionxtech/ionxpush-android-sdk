# Install SDK 0.2.0-beta01

## Install from Maven Central

The release coordinate is `in.ionxtech:push-android-sdk:0.2.0-beta01`. Remove local SDK Maven repositories and dependency substitutions when upgrading from a local build. Keep these repositories in the project's `settings.gradle.kts`.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

Add the dependency to your app module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("in.ionxtech:push-android-sdk:0.2.0-beta01")
}
```

## Install from a local bundle for development

Use the Maven repository supplied by ionXtech or build it from the SDK checkout. From the root on Windows, run the following with a Gradle-compatible JDK (17 works) and Android SDK Platform 36 installed. Set `ANDROID_HOME` or set `sdk.dir` in an uncommitted `local.properties`.

```powershell
.\gradlew.bat testReleaseUnitTest bundleSdkRepository
```

On macOS or Linux use `./gradlew`. The repository is in `build/maven`. To distribute it, extract `build/distributions/ionxpush-android-sdk-0.2.0-beta01-maven.zip` and use the directory containing `in/` as the Maven root. Make that directory available on CI as well.

In the consuming project's `settings.gradle.kts`, add the local repository alongside Google and Maven Central. Adjust the path for your checkout.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("../ionxpush-android-sdk/build/maven")
            content { includeModule("in.ionxtech", "push-android-sdk") }
        }
    }
}
```

Use the same app dependency shown above. The minimum supported API level is 23. The publication includes the AAR, sources, Javadoc, and metadata for Firebase Messaging 24.1.0, WorkManager 2.10.0 and Gson 2.11.0. Using the Maven artifact brings these dependencies into the consuming app. Continue with [Firebase setup](FIREBASE_SETUP.md).
