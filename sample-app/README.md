# Run the ionXpush sample

The package is `com.ionxtech.push.sample`. From the SDK root with Android SDK 36 and a device connected:

```powershell
.\gradlew.bat :sample:installDebug
.\gradlew.bat :sample:connectedDebugAndroidTest
.\gradlew.bat :sample:assembleRelease
```

The root build uses the working SDK project. To test the published AAR and POM locally, run `.\gradlew.bat bundleSdkRepository` and then `.\gradlew.bat -p sample-app assembleDebug` with `ANDROID_HOME` set. This standalone build resolves 0.2.0-beta01 from `../build/maven`. Release builds enable R8.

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
