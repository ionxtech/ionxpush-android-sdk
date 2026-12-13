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

Declare `com.ionxtech.push.routes` as manifest metadata pointing to a string-array resource containing exact approved app URIs or HTTPS destinations. The SDK opens the host launcher directly and hands it the approved route. The host maps each route to its own screen. The SDK skips malformed entries, duplicate IDs and unapproved destinations, and displays up to three valid actions. `open_app` and an empty legacy action open the launcher. `dismiss` removes only that message. A missing or unsupported body route opens the app.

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
