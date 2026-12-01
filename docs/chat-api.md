# FolioVault Text Chat API

This document describes the Owner–Recipient text-chat contract for Android integration.

## Security and scope

- Owner endpoints require a valid Owner session.
- Recipient endpoints require the device-bound authorization context and proof-of-possession.
- A Recipient conversation is scoped to the exact active recipient grant/device.
- Owner identity is always server-labelled as **FolioVault Owner**.
- Messages are text-only and limited to 2,000 characters. There are no audio upload fields or audio-object routes.

## Chat request

1. Recipient initiates a request from the device bound to the active grant:

   `POST /api/v1/chat/requests`

   `{ "grant_id": "...", "initial_message": "..." }`

   The initial message is checked by the local server-side language policy and is not sent to a third-party AI service. A grant can have only one pending request.

2. Owner restores request state for one grant:

   `GET /api/v1/owner/chat/grants/{grant_id}/requests`

   The Owner sees the Recipient's opening message and can accept or reject it.

3. Owner accepts or rejects:

   `POST /api/v1/owner/chat/requests/{request_id}/decision`

   `{ "accept": true }`

   The request is bound to its recipient grant. Only an authenticated Owner session can decide it. On acceptance, the opening message is added to the conversation and messaging/presence become available. Rejection closes that request without granting chat access.

4. Recipient lists request state:

   `GET /api/v1/chat/requests`

   Each item includes `request_id`, `conversation_id`, `status`, and `initial_message`. The Recipient can see pending, accepted or rejected state. The old Recipient decision endpoint returns `OWNER_DECISION_REQUIRED`; the Owner-only initiation endpoint returns `RECIPIENT_INITIATES_CHAT`.

## Messages and review

- Recipient sends: `POST /api/v1/chat/conversations/{conversation_id}/messages`
- Owner sends: `POST /api/v1/owner/chat/conversations/{conversation_id}/messages`
- Recipient timeline: `GET /api/v1/chat/conversations/{conversation_id}/messages`
- Owner timeline: `GET /api/v1/owner/chat/grants/{grant_id}/messages`

New messages start as `pending_review`. The sender can see their own pending or rejected messages in the timeline; the other participant cannot see those messages in the normal timeline until approved.

Review queues are separate:

- Recipient queue: `GET /api/v1/chat/conversations/{conversation_id}/review-queue`
- Recipient approves/rejects Owner message: `POST /api/v1/chat/messages/{message_id}/review`
- Owner queue: `GET /api/v1/owner/chat/grants/{grant_id}/review-queue`
- Owner approves/rejects Recipient message: `POST /api/v1/owner/chat/messages/{message_id}/review`

Both review endpoints accept `{ "approve": true }`. Rejected messages remain visible to their sender with moderation status `rejected`. Timeline and review-queue endpoints return the latest 200 records in chronological display order.

## Online / offline presence

Presence uses REST heartbeats; there is no WebSocket or push-notification transport in this foundation.

- Owner heartbeat: `POST /api/v1/owner/chat/conversations/{conversation_id}/presence`
- Recipient heartbeat: `POST /api/v1/chat/conversations/{conversation_id}/presence`

The response includes `owner_online`, `recipient_online`, `owner_last_active_at`, `recipient_last_active_at`, and `online_window_seconds`.

An account is online when its last activity is within the 120-second server-side window. Android should send the relevant heartbeat while the chat screen is foregrounded, roughly every 30–60 seconds, and also when the user opens the chat or sends/reads a message. Stop heartbeats when leaving the screen; the other participant will see Offline after the window expires. Timestamps are server-generated UTC values.

## Seen receipts

Every message includes `read_at` (nullable UTC timestamp). It is set when the other participant fetches an approved message in the normal timeline or opens the corresponding pending message in the review queue. Android should show **Seen** when `read_at` is non-null. This is a read receipt, not a separate transport-level delivery receipt.

## UI implementation notes

- Poll presence while the chat screen is active; do not poll continuously in the background.
- Render pending messages in the sender's own timeline with a pending label.
- Render the opposite participant's pending messages only inside the review queue.
- Show approved messages in the normal timeline.
- Keep request acceptance separate from message approval.
- Use server timestamps for last-active and Seen indicators; do not infer them from the device clock.


## AI writing assistance

AI writing assistance is intentionally not enabled in this build. FolioVault does not send chat drafts or conversation messages to a third-party AI provider. A provider may be considered only after its current terms, age requirements, data handling, and suitability for the intended audience have been verified.


## Language safety

- A local deterministic filter checks outgoing Owner opening messages and Owner/Recipient chat messages. Message text is not sent to an external AI service.
- The filter normalizes case, Unicode, and common punctuation/digit obfuscation and checks a maintained English/Bangla/Banglish term list. It is not exhaustive and may produce false positives; review the list and test cases before release.
- A flagged message is not saved or delivered. The first Recipient violation returns a warning with a Hadith reminder. A second violation permanently blocks that registered key across FolioVault protected API access, including PDF page/meta access, activation, challenge and token renewal. The strike counter is shared across every grant for the same registered public-key fingerprint, so using another grant does not reset the count.
- Owner can review/reset the key-bound FolioVault ban with POST /api/v1/owner/chat/grants/{grant_id}/language-ban/reset; the Android Owner chat card requires confirmation. Reset clears the global key counter and every linked per-grant strike/ban state for that registered key, and records an access-history event.
- This is an app-level key ban, not Android OS Device Owner lockdown or guaranteed physical-handset identity. A new/replaced key can evade fingerprint-only enforcement until key attestation or managed-device enrollment is implemented and tested. Owner-sent message violations remain tracked per grant/role because Owner sessions are not bound to the Recipient device key.


## Capture-event policy (Android 15+ recording visibility)

Recipient devices may submit a signed event:

- `POST /api/v1/security/capture-event`
- Requires the normal recipient bearer token, device ID, timestamp, nonce and ECDSA proof-of-possession headers.
- First report: warning.
- Second report: 24-hour temporary ban for that registered key.
- After the temporary period expires, a subsequent report: permanent registered-key ban.
- The ban is checked by the common recipient device authorization dependency, so it applies to protected PDF and other recipient API routes.
- Owner reset: `POST /api/v1/owner/grants/{grant_id}/capture-ban/reset` (Owner session required). Reset and escalation events are written to Owner access history.

Limitations: this is a signed client report triggered by Android 15+ screen-recording visibility. Android does not provide universal screenshot detection, and external cameras cannot be detected. A registered public-key fingerprint is not immutable physical-device identity; trusted hardware attestation is not implemented.
