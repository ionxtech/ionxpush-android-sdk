# Buttons and deep links

The renderer interprets `actionButtons` as a JSON array encoded **inside a string**. This example is an FCM data map for the sample. Body and button destinations are independent.

```json
{
  "title": "New message",
  "body": "Review activity",
  "deepLink": "sample://inbox",
  "actionButtons": "[{\"id\":\"inbox\",\"label\":\"Inbox\",\"action\":\"sample://inbox\"},{\"id\":\"history\",\"label\":\"History\",\"action\":\"sample://history\"},{\"id\":\"close\",\"label\":\"Dismiss\",\"action\":\"dismiss\"}]"
}
```

## Declare approved destinations

Enable the [SDK renderer](RICH_NOTIFICATIONS.md#opt-into-data-only-delivery). In the host manifest, add this entry inside `<application>`.

```xml
<meta-data android:name="com.ionxtech.push.routes" android:resource="@array/push_routes" />
```

Define the route list in `res/values/routes.xml`. Replace the two sample destinations with exact app URIs or HTTPS URLs that your host handles.

```xml
<resources>
    <string-array name="push_routes" translatable="false">
        <item>sample://inbox</item>
        <item>sample://history</item>
    </string-array>
</resources>
```

The SDK skips malformed entries, duplicate IDs and unapproved destinations, and displays up to three valid actions. `open_app` and an empty legacy action open the launcher. `dismiss` removes only that message. A missing or unsupported body route opens the app.

## Handle a tap once

In the launcher, handle a fresh launch and a new intent. Restore your own navigation state when Android recreates the activity.

```kotlin
override fun onCreate(state: Bundle?) {
    super.onCreate(state)
    if (state == null) IonXPush.consumeOpen(this, intent)?.let(::showScreen)
}

override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    IonXPush.consumeOpen(this, intent)?.let(::showScreen)
}
```

Implement `showScreen` for the host's allowlist. An attributed button open carries the original ID. Body opens omit it. A swipe or dismiss action generates no open. [Runnable implementation](../sample-app/src/main/java/com/ionxtech/push/sample/MainActivity.kt)

Post two [sample fixtures](../sample-app/README.md#local-fixture). Dismiss one and check the other is still present. Tap History on the remaining notification and confirm the correct screen opens. Repeat after closing the app and while it is running. For button attribution, use the [real delivery test](ANALYTICS.md#verify-analytics).
