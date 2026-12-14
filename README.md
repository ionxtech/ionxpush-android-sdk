# ionXpush Android SDK

**0.2.0-beta01 is a public beta for Android 6.0 (API 23) and later.** The SDK enrolls installations, handles FCM token rotation, renders notifications and reports device receipts. [Maven Central](https://repo.maven.apache.org/maven2/in/ionxtech/push-android-sdk/0.2.0-beta01/) ? [Verified release build](https://github.com/ionxtech/ionxpush-android-sdk/actions/runs/49382797448)

1. Set up a Firebase Android client and obtain the app-scoped enrollment configuration. [Firebase setup](docs/FIREBASE_SETUP.md)
2. Install `in.ionxtech:push-android-sdk:0.2.0-beta01` from Maven Central. [Installation](docs/INSTALLATION.md)
3. Register one messaging service. To opt into data-only delivery, configure the SDK renderer, small icon and routes. [Getting started](docs/GETTING_STARTED.md) · [Rich notifications](docs/RICH_NOTIFICATIONS.md) · [Action buttons](docs/ACTION_BUTTONS.md)
4. Consume taps in the launcher activity. Use the sample to check permissions, channel state, enrollment and queued receipts. [Sample app](sample-app/README.md) · [Analytics](docs/ANALYTICS.md)

Existing installations keep their installation UUID on upgrade. Hosts select system rendering by default. An opted-in host advertises SDK rendering on each enrollment, including token refresh.

[Configuration](docs/CONFIGURATION.md) · [API reference](docs/API_REFERENCE.md) · [Troubleshooting](docs/TROUBLESHOOTING.md) · [Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Publishing](docs/PUBLISHING.md)

The SDK, sample source and documentation are licensed under the [Apache License, Version 2.0](LICENSE).
