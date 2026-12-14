# Device receipts

Version 0.2.0-beta01 persists events for messages carrying `ionxReceiptId`. An SDK callback records `received` even if display is blocked. A successful initial post records `displayed`. Image updates do not create events. `IonXPush.consumeOpen` handles real notification taps and legacy system-rendered launcher extras. Button opens carry the original `actionId`. The first open determines attribution. Messages without receipt IDs and local previews generate no telemetry.

The client uses the enrollment Bearer key and the original `installationKey`. Fresh single events can use `POST /v1/sdk/apps/:id/receipts`. Durable replay uses `POST /v1/sdk/apps/:id/receipts/batch` with an `events` array. WorkManager requires a connection. The private no-backup database partitions records by endpoint and installation. It retains up to 512 pending events across partitions, dropping the oldest on overflow. Each request reads oldest-first in groups of at most ten, limited to 16 KiB.

The client matches results by index, removes confirmed and unmatched events, and retains unacknowledged entries. On malformed or oversized batches it splits the request to isolate individual bad events. Network errors, 429s and server failures back off. A 401 pauses the affected credentials until updated. Replay sends receipts only.

Use `IonXPush.lastEvent(context)` and `IonXPush.pendingEvents(context)` to inspect the current installation locally. The last event indicates local capture. Control Center confirms server counts. For a clean test, deliver two fresh messages and open one using a button. Once reported, expect two received, two displayed, one open, one button click and 50% CTR. This is a test expectation; keep physical measurements separate from fixtures.
