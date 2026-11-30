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

   Each item includes `request_id`, `conversation_id`, `status`, and `initial_message` preview.

3. Recipient accepts or rejects:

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

Both review endpoints accept `{ "approve": true }`. Rejected messages remain visible to their sender with moderation status `rejected`.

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


## Multilingual AI writing assistance (optional)

AI assistance is user-invoked and stays off until a server administrator configures `GEMINI_API_KEY`. The optional `GEMINI_MODEL` defaults to `gemini-3.5-flash-lite`. The API key is kept only in the backend environment; it is never sent to the Android app.

Owner and Recipient endpoints:

- Recipient: `POST /api/v1/chat/conversations/{conversation_id}/ai-assist`
- Owner: `POST /api/v1/owner/chat/conversations/{conversation_id}/ai-assist`

Request example:

```json
{
  "operation": "correct",
  "text": "ami kalke asbo na karon amar class ase",
  "target_language": null,
  "consent_to_google_processing": true
}
```

Supported operations: `correct`, `improve`, `translate`, and `suggest_reply`. Corrections and improvements preserve the language/script where practical, including Banglish. Translation accepts a target language such as `English` or `Bengali`. Reply suggestions use only the last 8 approved messages and return drafts; the app never sends an AI suggestion automatically.

Every AI request requires explicit `consent_to_google_processing=true`. For correction/improvement/translation, only the selected draft is sent. For reply suggestions, up to 8 approved message texts are sent. Pending and rejected messages, PDFs, audio, and activation/device secrets are not sent. Prompts and AI responses are not stored by FolioVault.

**Privacy notice:** Google states that content submitted on its Gemini API free tier may be used to improve its products. Do not send passwords, confidential document details, or sensitive personal information to this optional feature. The user must review every generated suggestion before sending. The app displays this notice at each AI action. See the official [Gemini API pricing and data-use details](https://ai.google.dev/gemini-api/docs/pricing).
