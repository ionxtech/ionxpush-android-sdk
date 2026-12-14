# Connect Firebase and ionXpush

Use the exact `applicationId` of the build you will install, including any debug suffix. Your Android client configuration and the server dispatch credential must belong to the same Firebase project. The Maven dependency supplies the messaging library. Each host app supplies its own client configuration.

| Input | Where it belongs | How to check it |
| --- | --- | --- |
| Android `google-services.json` | Android app module | Find a client whose `client_info.android_client_info.package_name` matches the installed application ID. |
| Firebase service account JSON | Private server configuration | The owner checks the Firebase project used for sending. Keep the file on the server. |
| ionXpush mobile enrollment key | Host build input | Use the key issued for the selected ionXpush app and environment. |

## Configure the host

1. In Firebase, register an Android app with that package. Download its `google-services.json` into the Android app module (the directory containing its `build.gradle.kts`). A project with an existing matching FCM registration can reuse it.
2. Declare the Google Services Gradle plugin in the host project and apply it in the app module. The standalone sample uses version `4.4.2`.

   ```kotlin
   // Root build.gradle.kts, inside plugins
   id("com.google.gms.google-services") version "4.4.2" apply false

   // App build.gradle.kts, inside plugins
   id("com.google.gms.google-services")
   ```

3. Ask the app owner to confirm the same package, Firebase project and environment in Control Center. Enable enrollment only on first setup. Reuse the existing enrollment configuration on upgrades.
4. Obtain the API origin, ionXpush app ID and app-scoped mobile enrollment key from the owner. Supply these to the host app through its build configuration. [Configure the Android build](CONFIGURATION.md)

For the [sample](../sample-app/README.md#genuine-fcm-delivery), use `com.ionxtech.push.sample` and `sample-app/google-services.json`. The sample conditionally applies the plugin when the file exists. Without the file, you can still build the sample and use local previews.

Next, [connect the messaging service](GETTING_STARTED.md#connect-the-messaging-service). For Firebase Console setup and Android notification permission guidance, see [Get started with FCM on Android](https://firebase.google.com/docs/cloud-messaging/android/get-started).
