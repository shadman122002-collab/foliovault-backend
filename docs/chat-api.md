# FolioVault Text Chat API

This document describes the Owner–Recipient text-chat contract for Android integration.

## Security and scope

- Owner endpoints require a valid Owner session.
- Recipient endpoints require the device-bound authorization context and proof-of-possession.
- A Recipient conversation is scoped to the exact active recipient grant/device.
- Owner identity is always server-labelled as **Vault Guardian**.
- Messages are text-only and limited to 2,000 characters. There are no audio upload fields or audio-object routes.

## Chat request

1. Owner creates a request:

   `POST /api/v1/owner/chat/requests`

   `{ "grant_id": "...", "initial_message": "..." }`

2. Owner can restore request state for one grant:

   `GET /api/v1/owner/chat/grants/{grant_id}/requests`

   This returns the latest request records, including accepted/rejected state, so the Owner UI can restore the conversation after reopening the app.

3. Recipient lists requests:

   `GET /api/v1/chat/requests`

   Each item includes `request_id`, `conversation_id`, `status`, and `initial_message` preview. Fetching the preview marks the linked opening message as read, so the Owner can see its Seen status.

4. Recipient accepts or rejects:

   `POST /api/v1/chat/requests/{request_id}/decision`

   `{ "accept": true }`

   Messaging and presence require an accepted request.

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
- A flagged message is not saved or delivered. The first two Recipient violations return a warning with a hadith reminder. The Recipient strike counter is shared across every grant for the same registered public-key fingerprint, so using another grant does not reset the count. On the third violation, the server permanently blocks that key across FolioVault protected API access, including PDF page/meta access, activation, challenge and token renewal.
- Owner can review/reset the key-bound FolioVault ban with POST /api/v1/owner/chat/grants/{grant_id}/language-ban/reset; the Android Owner chat card requires confirmation. Reset clears the global key counter and every linked per-grant strike/ban state for that registered key, and records an access-history event.
- This is an app-level key ban, not Android OS Device Owner lockdown or guaranteed physical-handset identity. A new/replaced key can evade fingerprint-only enforcement until key attestation or managed-device enrollment is implemented and tested. Owner-sent message violations remain tracked per grant/role because Owner sessions are not bound to the Recipient device key.
