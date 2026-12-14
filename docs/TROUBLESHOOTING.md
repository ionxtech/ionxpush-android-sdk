# Troubleshooting Android push

## Installation

| Symptom | What to check |
| --- | --- |
| Could not find the SDK | Use `in.ionxtech:push-android-sdk:0.2.0-beta01` exactly. Check the [published POM](https://repo.maven.apache.org/maven2/in/ionxtech/push-android-sdk/0.2.0-beta01/push-android-sdk-0.2.0-beta01.pom). The older `0.1.0` setup used local Maven. |
| Old code or duplicate classes after migration | Remove local AARs, duplicate SDK dependencies and SDK repository overrides. Run [dependencyInsight](INSTALLATION.md#verify-resolution). |
| Standalone sample looks for `build/maven` | Use [the Central sample command](../sample-app/README.md#verify-the-published-aar) with `-PsdkRepository=central`, or build a local repository first. |
| Sample shows **Missing sample registration** | Confirm the package in `sample-app/google-services.json` and set all three [build properties](CONFIGURATION.md). Rebuild and reinstall. The local fixture works without enrollment. |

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
- **Background works, foreground silent.** Check the merged manifest for a single host messaging service. [Delegate once](API_REFERENCE.md#existing-firebase-service) with `PushRenderer.receive` or call the `IonXMessagingService` superclass callback.
- **Template silent, buttons absent, or tap opens the launcher.** Verify that the installed SDK is 0.2.0-beta01, that the host opts into SDK rendering, and that each action destination matches its allowlist. [Payload behavior](RICH_NOTIFICATIONS.md)
- **FCM accepted, dashboard has no opens.** Check the receipt ID, queue depth, connectivity, current enrollment key and launcher tap handler. Local fixtures do not send receipts. [Analytics](ANALYTICS.md)
- **USB phone cannot reach localhost.** Check `adb devices`, start the local server, and run `adb reverse tcp:8787 tcp:8787` after connecting. Match the debug origin and Control Center environment. [Local API](CONFIGURATION.md#local-api)

For release failures, check the actual GitHub job and [deployment recovery procedure](RELEASE_APPROVAL.md#resume-or-recover). Routine successful tests no longer generate Slack messages.
