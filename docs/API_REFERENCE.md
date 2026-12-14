# Android SDK 0.2.0-beta01 API reference

Package `com.ionxtech.push` in [the published Android library](INSTALLATION.md). Kotlin calls the Java static methods with positional arguments.

| API | Contract |
| --- | --- |
| `IonXPush.init(Context, String apiBaseUrl, String appId, String enrollmentKey)` | Returns `void`. Validates and saves configuration, creates the channel on API 26+, then enqueues enrollment. Invalid arguments throw `IllegalArgumentException`. A configuration storage I/O failure throws `IllegalStateException`. |
| `IonXPush.refreshEnrollment(Context)` | Returns `void`. Queues a network-constrained worker that reads the saved configuration and fetches the current Firebase token. Call after initialization if you handle token changes yourself. |
| `IonXPush.ENROLLMENT_WORK_NAME` | Unique WorkManager chain name `ionxpush-device-enrollment`. Each call appends work. |
| `IonXMessagingService` | Firebase messaging service supplied by the library. Register it in the host manifest for basic notifications and token updates. Its callbacks are `onNewToken(String)` and `onMessageReceived(RemoteMessage)`. |
| `IonXMessagingService.NOTIFICATION_CHANNEL_ID` | Default channel ID `ionxpush_default`. |
| `IonXMessagingService.createNotificationChannel(Context)` | Create the default notification channel on API 26+. Called during initialization and rendering. |
| `PushRenderer.enabled(Context)` | Returns a boolean for notification permission, app settings and channel availability. On API 26+, a missing channel returns false. |
| `PushRenderer.receive(Context, RemoteMessage)` | Delegate a genuine FCM callback from a custom service. |
| `IonXPush.consumeOpen(Context, Intent)` | Consume a notification tap once and return an approved route or `open_app`. Returns null for unrelated or repeated intents. |
| `IonXPush.pendingEvents(Context)` and `IonXPush.lastEvent(Context)` | Return the current enrollment's queue depth (`int`) and last captured event (`String`). With no configuration they return zero and null respectively. |
| `PushRenderer.preview(Context, Map<String,String>)` | Display a local fixture with receipt reporting disabled. |

## Existing Firebase service

If your app already has a service, keep that service registered. Delegate each ionXpush message once. The worker reads the current token from Firebase. Keep any existing host token handling and route unrelated messages to their usual handler.

```kotlin
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.ionxtech.push.IonXPush
import com.ionxtech.push.PushRenderer

class AppMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        IonXPush.refreshEnrollment(this)
    }
    override fun onMessageReceived(message: RemoteMessage) {
        PushRenderer.receive(this, message)
    }
}
```

Alternatively extend `IonXMessagingService` and call `super` for the SDK callbacks you want to retain. Register only the chosen host service for `com.google.firebase.MESSAGING_EVENT`.

## Enrollment request and result

The worker sends `PUT /v1/sdk/apps/:id/installations` with the enrollment key in the Bearer authorization header. The body includes `installationKey` (UUID), `fcmToken` and `notificationRenderer` (`system` or `sdk`) on startup and token refresh. It includes `deviceModel` and `osVersion` when supplied. The SDK declines redirects. A successful 2xx response has this shape.

```json
{"success":true,"data":{"subscriberId":"dev_example"}}
```

Use WorkManager's `getWorkInfosForUniqueWorkLiveData(IonXPush.ENROLLMENT_WORK_NAME)` to observe work from a lifecycle owner if your app depends on `androidx.work:work-runtime:2.10.0`. Each completed attempt's `WorkInfo.outputData` contains `subscriberId` on confirmed enrollment or `enrollmentError` on a terminal SDK error. Inspect the output even when the state is `SUCCEEDED`. This keeps later refreshes in the chain eligible to run.

Network failures, token timeouts and HTTP 408, 429 and 5xx responses use exponential backoff starting at 30 seconds, with up to five attempts on these paths. Other HTTP rejections finish immediately. [Error codes](TROUBLESHOOTING.md)

## Find and test the subscriber

After the worker returns a `subscriberId`, open **Send Test Push** in Control Center for that app and environment, refresh the device list, and select the enrolled phone. Check delivery once with the app open and once with it in the background. [First-phone test](GETTING_STARTED.md#verify-the-first-phone)
