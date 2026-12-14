# Device receipts

Version 0.2.0-beta01 persists events for messages carrying `ionxReceiptId`. An SDK callback records `received` even if display is blocked. A successful initial post records `displayed`. Image updates do not create events. `IonXPush.consumeOpen` handles real notification taps and legacy system-rendered launcher extras. Button opens carry the original `actionId`. The first open determines attribution. Messages without receipt IDs and local previews generate no telemetry.

The client uses the enrollment Bearer key and the original `installationKey`. Fresh single events can use `POST /v1/sdk/apps/:id/receipts`. Durable replay uses `POST /v1/sdk/apps/:id/receipts/batch` with an `events` array. WorkManager requires a connection. The private no-backup database partitions records by endpoint and installation. It retains up to 512 pending events across partitions, dropping the oldest on overflow. Each request reads oldest-first in groups of at most ten, limited to 16 KiB.

The client matches `data.results` by index. It removes acknowledged entries and explicit `NOT_FOUND` results. Missing or incomplete results remain queued. For HTTP 400 or 413, the client splits batches and discards an isolated rejected event. Network errors, 429s and server failures back off. The worker honors `Retry-After` on retryable responses. A 401 pauses replay until the host supplies updated credentials and calls `init` again. Replay sends receipts only.

## Verify analytics

Use an [enrolled phone](GETTING_STARTED.md#verify-the-first-phone) in SDK mode. Inspect local capture with `IonXPush.lastEvent(context)` and `IonXPush.pendingEvents(context)`. Verify server counts separately in Control Center.

1. Deliver two new messages with distinct receipt IDs and [navigation buttons](ACTION_BUTTONS.md). Open one by button and leave the other displayed.
2. Once receipts arrive, expect **2 received, 2 displayed, 1 opened, 1 button click and 50% CTR** for that isolated test. Recreating the activity should leave counts unchanged.
3. Test a body tap, dismissal and blocked channel separately. A body tap has no `actionId`. A blocked notification can record receipt without display.
4. Receive a new message online. Disconnect before tapping, restart the app, then reconnect. Confirm the pending queue drains and the open is counted once.

These are live acceptance targets. The [published beta checks](CHANGELOG.md) verified local fixtures and the sample launch. They did not measure live campaign CTR.
