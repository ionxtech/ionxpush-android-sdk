# Enroll a phone and send the first push

Install [`in.ionxtech:push-android-sdk:0.2.0-beta01`](INSTALLATION.md) from Maven Central. Use the [Kotlin sample](../sample-app/README.md#local-fixture) to try Inbox, History and Dismiss without enrollment. For real delivery, match the [Firebase client](FIREBASE_SETUP.md) and the three [build properties](CONFIGURATION.md) to the installed app and environment.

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

If the app already owns a messaging service, register only that service and [delegate messages and token refresh](API_REFERENCE.md#existing-firebase-service).

Keep the default system mode for basic FCM notifications. To support data-only messages, add the [renderer metadata and host icon](RICH_NOTIFICATIONS.md) and wire the [tap handler](ACTION_BUTTONS.md) before enrollment. Declare each manifest entry once.

## Initialize after enabling push

The library manifest contributes `INTERNET`, `ACCESS_NETWORK_STATE` and `POST_NOTIFICATIONS`. Request notification permission in an Activity on Android 13+. Permission controls display. Call `init` when the user opts in and at startup while push remains enabled. The [sample application](../sample-app/src/main/java/com/ionxtech/push/sample/SampleApp.kt) remembers this choice.

```kotlin
import com.ionxtech.push.IonXPush

// Inside your Activity or Application, after the app has enabled push
IonXPush.init(applicationContext, BuildConfig.IONXPUSH_API_ORIGIN,
    BuildConfig.IONXPUSH_APP_ID, BuildConfig.IONXPUSH_ENROLLMENT_KEY)
```

Returning from `init` means enrollment was queued. Leave the phone online while WorkManager retrieves its token and contacts the API. Check the [worker output](API_REFERENCE.md#enrollment-request-and-result) for `subscriberId` or `enrollmentError`.

## Verify the first phone

1. Open **Send Test Push** for the same app and environment in Control Center and refresh devices. Look for `sdkEnrolled: true` and `status: "fcm_valid"`. If opted in, also check `notificationRenderer: "sdk"`.
2. Select that device and send a title and body while the app is open. Look for the notification and tap it to open the launcher.
3. Press Home, send a second push, and check the tray. An FCM message ID confirms gateway acceptance. Seeing the message on the phone confirms display.
4. In SDK mode, send the [two-route example](ACTION_BUTTONS.md) with destinations approved by the host. Verify cold and warm launches, then follow the [receipt checklist](ANALYTICS.md#verify-analytics). Use the [local USB setup](CONFIGURATION.md#local-api) only for a debug backend.
