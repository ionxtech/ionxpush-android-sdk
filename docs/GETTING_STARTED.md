# Enroll a phone and send the first push

Start with the [Maven dependency](INSTALLATION.md), [Firebase setup](FIREBASE_SETUP.md) and the three [build properties](CONFIGURATION.md). For a runnable implementation of this flow, see the [Kotlin sample](../sample-app/README.md).

## Connect the messaging service

Add this inside the host manifest's `<application>`. Define `<string name="ionxpush_channel" translatable="false">ionxpush_default</string>` in `res/values/strings.xml`. The resource lets FCM find the channel created by the SDK on Android 8+.

```xml
<meta-data
    android:name="com.google.firebase.messaging.default_notification_channel_id"
    android:value="@string/ionxpush_channel" />
<service android:name="com.ionxtech.push.IonXMessagingService" android:exported="false">
    <intent-filter>
        <action android:name="com.google.firebase.MESSAGING_EVENT" />
    </intent-filter>
</service>
```

If the app already owns a messaging service, keep a single host entry point and use the [token refresh example](API_REFERENCE.md#existing-firebase-service).

Add the [renderer metadata and host icon](RICH_NOTIFICATIONS.md) to receive data-only pushes. Wire the [activity tap handler](ACTION_BUTTONS.md) before selecting SDK mode.

## Initialize after enabling push

The library manifest contributes `INTERNET`, `ACCESS_NETWORK_STATE` and `POST_NOTIFICATIONS`. Request notification permission in an Activity on Android 13+. Once granted, or on an earlier Android version, use the values from your build:

```kotlin
import com.ionxtech.push.IonXPush

// Inside your Activity or Application, after the app has enabled push
IonXPush.init(applicationContext, BuildConfig.IONXPUSH_API_ORIGIN,
    BuildConfig.IONXPUSH_APP_ID, BuildConfig.IONXPUSH_ENROLLMENT_KEY)
```

Returning from `init` means enrollment was queued. Leave the phone online while WorkManager retrieves its token and contacts the API.

## Verify the first phone

1. Open **Send Test Push** for the same app and environment in Control Center and refresh devices. The subscriber should have `sdkEnrolled: true` and `status: "fcm_valid"`.
2. Select that device and send a title and body while the app is open. Look for the notification and tap it to open the launcher.
3. Press Home, send a second push, and check the tray. An FCM message ID confirms gateway acceptance. Seeing the message on the phone confirms display.
4. Use the app ID and enrollment key for the selected environment. The sample has its own package and needs its own registration. [Local USB setup](CONFIGURATION.md#local-api)
