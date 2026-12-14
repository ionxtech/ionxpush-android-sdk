# Changelog

## 0.2.0-beta01 · 15 December 2026 - public beta

- Opt in to data-only notifications with pictures, a host small icon and up to three allowlisted actions.
- Record received, displayed and attributed opens with installation-scoped, offline replay.
- Run the Kotlin `:sample` module with two navigation destinations and a debug fixture. API 23 remains the minimum supported version.

## 0.1.0

- Register an Android installation and its current FCM token with the ionXpush enrollment API.
- Keep a stable installation UUID for the configured endpoint in app-private, no-backup storage.
- Serialize token updates through WorkManager with network constraints and retry backoff.
- Display foreground FCM notification titles and bodies on the default channel, with a tap to open the host app.
- Package the release AAR, sources and Javadoc with Apache-2.0 license metadata. The build produces a local Maven repository and supports a signed Maven Central upload bundle. Minimum Android API level is 23.

Custom data-only rendering, template buttons and receipt reporting require additional Android implementation.
