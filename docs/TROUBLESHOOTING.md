# Troubleshooting Android push

## Enrollment

Start with the correct environment's **Send Test Push → Refresh devices**. If the phone is missing, inspect the output for work named `ionxpush-device-enrollment`. A completed worker can carry an error. A `subscriberId` confirms enrollment. [Worker result contract](API_REFERENCE.md#enrollment-request-and-result)

| Symptom or output | What to check |
| --- | --- |
| `init` throws immediately | Check the origin, returned app ID and enrollment key format. Local HTTP requires a debuggable app. A storage exception means the SDK could not read or save its configuration. |
| `ENROLLMENT_NOT_CONFIGURED` | A token callback can run before the first `init`. Initialize with the current build's values. |
| `ENROLLMENT_CONFIGURATION_UNREADABLE` | The worker could not read its saved settings. On a disposable test install, clearing app data resets the installation UUID and requires fresh enrollment. |
| `FIREBASE_NOT_CONFIGURED` | Check the installed variant's Firebase client file, package and applied Google Services plugin. |
| `FCM_TOKEN_UNAVAILABLE` or `ENROLLMENT_UNAVAILABLE` | Confirm connectivity and availability of Firebase/Google Play services, then check the API origin and local device routing. |
| `ENROLLMENT_HTTP_401` | Verify the app, environment and current mobile key. Rebuild or reconfigure after a key rotation. |
| `ENROLLMENT_HTTP_200` | The body failed the SDK's response contract. Check that the origin serves the API and returns `success: true` with a nonempty string `data.subscriberId`. |
| Repeated 429 or server errors | The worker backs off. Inspect backend rate limits and availability before triggering another refresh. |

## Notification delivery

- **Device enrolled, no notification.** Send a plain title and body to the selected device. Check permission on Android 13+, app notification settings and channel settings. Verify the server credential belongs to the same Firebase project as the installed build.
- **Background works, foreground silent.** Check the merged manifest for your host's registered messaging service. A host overriding `onMessageReceived` must call the SDK superclass for the basic renderer or display the notification itself.
- **Template silent, buttons absent, or tap opens the launcher.** Verify that the installed SDK is 0.2.0-beta01, that the host opts into SDK rendering, and that each action destination matches its allowlist. [Payload behavior](RICH_NOTIFICATIONS.md)
- **FCM accepted, dashboard has no opens.** Check the receipt ID, queue depth, connectivity, current enrollment key and launcher tap handler. Local fixtures do not send receipts. [Analytics](ANALYTICS.md)
- **USB phone cannot reach localhost.** Check `adb devices`, start the local server, and run `adb reverse tcp:8787 tcp:8787` after connecting. Match the debug origin and Control Center environment. [Local API](CONFIGURATION.md#local-api)
