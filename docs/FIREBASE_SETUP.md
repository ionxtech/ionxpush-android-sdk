# Connect Firebase and ionXpush

Use the exact `applicationId` of the build you will install, including any debug suffix. Your Android client configuration and the server dispatch credential must belong to the same Firebase project.

1. In Firebase, register an Android app with that package. Download its `google-services.json` into the Android app module (the directory containing its `build.gradle.kts`). A project with an existing matching FCM registration can reuse it.
2. Declare the Google Services Gradle plugin in the host project and apply it in the app module. The standalone sample uses version `4.4.2`.

   ```kotlin
   // Root build.gradle.kts, inside plugins
   id("com.google.gms.google-services") version "4.4.2" apply false

   // App build.gradle.kts, inside plugins
   id("com.google.gms.google-services")
   ```

3. Ask the app owner to enable push in Control Center for the same package, Firebase project and environment. The owner manages Firebase service account credentials on the server.
4. Obtain the API origin, ionXpush app ID and app-scoped mobile enrollment key from the owner. Supply these to the host app through its build configuration. [Configure the Android build](CONFIGURATION.md)

For Firebase Console setup and Android notification permission guidance, see [Get started with FCM on Android](https://firebase.google.com/docs/cloud-messaging/android/get-started).
