# Changelog

## Unreleased

- GitHub Actions now sends Slack alerts from existing jobs for failures, release approval requests and verified publication. Routine progress runs silently. [Alert behavior](RELEASE_APPROVAL.md#slack-alerts)
- Release candidates take their archived `release-notes.md` from this file, `docs/CHANGELOG.md`.

## 0.2.0-beta01 · 15 December 2026 · public beta

[Maven Central](https://repo.maven.apache.org/maven2/in/ionxtech/push-android-sdk/0.2.0-beta01/) · [Source tag](https://github.com/ionxtech/ionxpush-android-sdk/tree/v0.2.0-beta01) · [Release checks](https://github.com/ionxtech/ionxpush-android-sdk/actions/runs/49382797448)

- Published `in.ionxtech:push-android-sdk:0.2.0-beta01` to Maven Central. [Migrate from a local Maven build](INSTALLATION.md#install-from-maven-central).
- Added opt-in data-only notifications with pictures, a host small icon and up to three allowlisted actions. System rendering remains the default.
- Added `received`, `displayed` and `opened` receipts, button attribution and installation-scoped offline replay.
- Added the Kotlin `:sample` module with two navigation destinations and a debug fixture. API 23 remains the minimum supported version.
- Passed device checks on API 23, 33 and 36. A fresh consumer resolved the published AAR, verified its checksum and launched the sample. Live Firebase delivery and host app acceptance remain open for the stable release.

Published AAR SHA-256 · `440b1767f19630cd36bc76755bd1097064be0d28fb3e141aaeb26d7333c672df`

## 0.1.0 · local Maven distribution

- Registered Android installations and FCM tokens through the ionXpush enrollment API.
- Kept a stable installation UUID for the configured endpoint in app-private, no-backup storage.
- Serialized token updates through WorkManager with network constraints and retry backoff.
- Displayed foreground FCM notification titles and bodies on the default channel with a tap to open the host app.
- Packaged the AAR, sources and Javadoc with Apache-2.0 license metadata. The build produced a local Maven repository and supported signed Central bundles. Minimum Android API level was 23.

Version 0.1.0 required host implementation of data-only rendering, template buttons and receipt reporting. The beta provides these features through the [SDK renderer](RICH_NOTIFICATIONS.md).
