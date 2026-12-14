# Rich notifications

SDK 0.2.0-beta01 reads FCM string data containing `title` and `body` in foreground and background. For foreground messages with an FCM notification block it can also use that block's title and body. Hosts using system rendering continue to receive automatic background notification messages from FCM.

## Opt into data-only delivery

Use a single Firebase messaging service. Register `IonXMessagingService` or delegate each message from a host service to `PushRenderer.receive(this, message)` and each token rotation to `IonXPush.refreshEnrollment(this)`. Calling both the superclass renderer and the delegate posts the same message twice.

After [installing the beta](INSTALLATION.md), add these entries under the host's `<application>`. Keep a single channel metadata entry if you followed [Getting started](GETTING_STARTED.md). Use a monochrome drawable with a transparent background for the status-bar icon. See the [sample manifest](../sample-app/src/main/AndroidManifest.xml) and [icon](../sample-app/src/main/res/drawable/ic_push.xml).

```xml
<meta-data android:name="com.ionxtech.push.sdkRenderer" android:value="true" />
<meta-data android:name="com.google.firebase.messaging.default_notification_icon"
    android:resource="@drawable/ic_push" />
<meta-data android:name="com.google.firebase.messaging.default_notification_channel_id"
    android:value="@string/ionxpush_channel" />
```

Set the channel string to `ionxpush_default`. The worker sends `notificationRenderer: "sdk"` on every installation PUT when opted in, otherwise `"system"`. Existing saved enrollment configurations use their original UUID. Verify the selected renderer in Control Center after initialization and token refresh.

## Preview without enrollment

From an Activity with notification permission, pass string values to the preview API. It strips receipt IDs and skips analytics. For a real data-only message, provide both `title` and `body`. The service records a valid receipt on arrival even when incomplete data prevents rendering.

```kotlin
com.ionxtech.push.PushRenderer.preview(
    this,
    mapOf("title" to "Order ready", "body" to "Collect at the front desk", "badgeCount" to "1")
)
```

## Presentation

The SDK posts text first. Optional `badgeCount` sets the notification number on launchers that display it. A `sound` of `default` requests the default sound before API 26. From API 26 the user controls sound through channel settings. Permission, app-level notification settings, channel importance and blocked channel groups can prevent posting.

For `imageUrl`, supply a direct HTTPS image URL. The image worker rejects redirects, limits reads to 1 MiB, checks image dimensions before decoding and downsamples the image. It checks that the original tagged notification and generation are still active before applying big-picture style with the same ID. A failed download leaves the text visible. Android controls expansion and the final appearance.

The optional `deepLink`, `actionButtons` and `ionxReceiptId` fields affect navigation and attribution. [Action buttons](ACTION_BUTTONS.md) · [Analytics](ANALYTICS.md)
