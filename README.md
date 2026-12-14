# ionXpush Android SDK

**Android 6.0+ (API 23) · [0.2.0-beta01 on Maven Central](https://repo.maven.apache.org/maven2/in/ionxtech/push-android-sdk/0.2.0-beta01/) · [Changelog](docs/CHANGELOG.md)**

ionXpush enrolls Android installations, handles Firebase Cloud Messaging (FCM) token changes, renders notifications and reports device receipts.

## Add the SDK

Use `google()` and `mavenCentral()` in [repository settings](docs/INSTALLATION.md). Add the dependency in the app module's `build.gradle.kts`.

```kotlin
dependencies {
    implementation("in.ionxtech:push-android-sdk:0.2.0-beta01")
}
```

1. Match the [Firebase Android client](docs/FIREBASE_SETUP.md) to your app. Supply the API origin, app ID and mobile enrollment key through [build properties](docs/CONFIGURATION.md).
2. [Register one messaging service and initialize the SDK](docs/GETTING_STARTED.md). Upgrades at the same enrollment endpoint keep the installation UUID.
3. System rendering is the default. To opt into [rich notifications](docs/RICH_NOTIFICATIONS.md), configure the icon, [routes and tap handling](docs/ACTION_BUTTONS.md) before enabling the SDK renderer.
4. [Verify a real device](docs/GETTING_STARTED.md#verify-the-first-phone) and [check receipts](docs/ANALYTICS.md). To try the UI without credentials, use the [sample's local fixture](sample-app/README.md#local-fixture).

The [release workflow](https://github.com/ionxtech/ionxpush-android-sdk/actions/runs/49382797448) verified the Central AAR checksum and launched the sample in a fresh consumer. Live delivery and analytics acceptance remain open for the stable release.

## Documentation

| Task | Guide |
| --- | --- |
| Upgrade from a local Maven build | [Installation and verification](docs/INSTALLATION.md) |
| Integrate with an existing app | [API reference](docs/API_REFERENCE.md) · [Developer handoff](docs/CONFIGURATION.md#developer-handoff) |
| Diagnose build, delivery or analytics issues | [Troubleshooting](docs/TROUBLESHOOTING.md) |
| Contribute and reproduce CI | [Contributing](CONTRIBUTING.md) · [Release checks](docs/RELEASE_CHECKS.md) |
| Review and publish a release | [Publishing](docs/PUBLISHING.md) · [Approvals and Slack alerts](docs/RELEASE_APPROVAL.md) · [Attribution](docs/ATTRIBUTION.md) |

The SDK, sample source and documentation are licensed under the [Apache License, Version 2.0](LICENSE).
