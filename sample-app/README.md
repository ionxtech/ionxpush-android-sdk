# Run the ionXpush sample

The sample package is `com.ionxtech.push.sample`. Use JDK 21, Android SDK Platform 36 and a device running API 23 or newer. Set `ANDROID_HOME`. The following Windows commands run from the SDK root. Use `./gradlew` on macOS or Linux.

## Verify the published AAR

Build the standalone sample against [0.2.0-beta01 on Maven Central](../docs/INSTALLATION.md). The verification task checks the downloaded AAR against the [release run](https://github.com/ionxtech/ionxpush-android-sdk/actions/runs/49382797448).

```powershell
.\gradlew.bat -p sample-app -PsdkRepository=central -PexpectedSdkSha256=440b1767f19630cd36bc76755bd1097064be0d28fb3e141aaeb26d7333c672df verifySdkAar assembleDebug
```

To install this build on a connected phone, run `.\gradlew.bat -p sample-app -PsdkRepository=central installDebug`. The digest above applies only to this published beta.

## Test local SDK changes

The root project's `:sample` module depends on the SDK source in this checkout.

```powershell
.\gradlew.bat :sample:installDebug
.\gradlew.bat :sample:connectedDebugAndroidTest
.\gradlew.bat :sample:assembleRelease
```

To test a local Maven package, run `.\gradlew.bat bundleSdkRepository` and then `.\gradlew.bat -p sample-app assembleDebug`. Without `-PsdkRepository=central`, the standalone sample resolves the SDK exclusively from `../build/maven`. Release builds enable R8.

## Local fixture

Open **ionXpush sample** and press **Post local fixture (no analytics)**. Allow notifications if prompted. Expand the notification. Inbox and History open separate local screens. Dismiss removes this notification. Post two fixtures and try both actions. Use **Refresh status** to inspect permission, channel availability, enrollment, renderer, last event and queue depth. The debug fixture requires no account and strips receipt IDs.

## Genuine FCM delivery

1. In Firebase Console, open Project settings → Your apps. Register the exact sample application ID and download the matching Android client configuration to `sample-app/google-services.json`. The client entry's `android_client_info.package_name` must match. Use a separate ionXpush registration for this package.
2. Ask the app owner for the corresponding API origin, app ID and mobile enrollment key. Supply the following user-level Gradle properties or their `ORG_GRADLE_PROJECT_` environment equivalents. Replace all placeholders locally and rebuild.

   ```properties
   IONXPUSH_API_ORIGIN=https://api.example.com
   IONXPUSH_APP_ID=your-sample-registration
   IONXPUSH_ENROLLMENT_KEY=your-issued-mobile-enrollment-key
   ```

3. For an approved local debug environment use `adb reverse tcp:8787 tcp:8787` and `http://127.0.0.1:8787`. Use HTTPS outside debug builds. Tap **Enable push on this device**, refresh devices in the matching Control Center and verify the SDK renderer and enrolled status.
4. Send plain text and an image with Inbox and History actions. Check foreground, background and cold-launch destinations. Send an unreachable image and a delayed workflow step. Check that the text survives image failure, a dismissed notification stays dismissed and token refresh preserves the subscriber ID.
5. Send two fresh pushes and open one by button. Record observed receives, displays, opens, button clicks and CTR. Test body taps, a blocked channel and dismissal independently. For offline replay, receive online, disconnect, tap, restart and reconnect. Verify queue drain and deduplication. Test denied runtime permission on API 33+.

## Testing a host app

Confirm the host registration, environment and notification routes with the app owner. Register only the routes the host can open. Follow the [renderer manifest instructions](../docs/RICH_NOTIFICATIONS.md) and [tap handler guide](../docs/ACTION_BUTTONS.md). Run the phone checks separately for each app and keep screenshots cropped to the test notification or sample screen.
