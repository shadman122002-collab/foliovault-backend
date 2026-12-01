# FolioVault UI-first current status

Updated: 2026-12-01

## Active branch / PR

- Branch: `ui-first-messenger-profile-20261201`
- PR #7: https://github.com/SH55052/foliovault-backend/pull/7
- State: Draft / Open / Unmerged
- No production deploy, migration, merge, or destructive storage operation has been performed.

## Implemented in source

- Recipient library empty state and Add document entry point.
- Owner overview metric counts registered PDF records, not bucket objects.
- Owner-only profile entry and session/security dialog: **FolioVault Owner / FOUNDER & SOLE OWNER**.
- Messenger inbox-first navigation, local search, responsive width, empty/error states, per-grant/device state isolation, request/message draft acknowledgement, bounded review queue, and compact selected-thread header with Refresh.
- Recipient Request message / Request again entry point.
- Owner Close Chat / Reopen Chat and Recipient Block / Report actions wired to existing server calls.
- Composer is hidden after server-confirmed chat close/block.
- Notification Mark Read now retains the originating binding locally because the recipient notification response omits recipient_id; the transient binding field is not serialized.
- App-wide FLAG_SECURE, Android 15+ screen-recording visibility warning, validated-connectivity banner, and existing Owner storage/profile polish remain in the branch.
- AI remains off/not configured; no third-party AI provider is wired.

## Regression coverage authored

Compose tests cover inbox search, request CTA/draft behavior, composer gating, moderation review queue, grant/device draft isolation, compact header/refresh, Owner close/reopen, chat block composer suppression, and notification read binding.

## Validation

- Run 585 `46545223806`: failed compile. Retrieved logs identified errors in earlier versions of MainActivity, VaultRepository, ChatInboxScreen, DocumentVaultScreen, and OwnerConsoleScreen.
- Run 590 `46549967691`: failed compile and produced no APK. It checked out merge snapshot `5b2b8a4`, before the later ChatInbox/DocumentVault/OwnerConsole corrections. No retry was initiated.
- Run 597 `46550579948`: validates code/test checkpoint `4512bc9b99d96c1b56c4ccbf0e07b6668260f598`; Android unit tests were in progress at the last observation. No result or artifact yet.
- Latest code is not yet verified by a completed successful Android run. No APK is claimed.

## Remaining, in order

1. Complete latest CI result; diagnose any available failure output and update the checklist.
2. Physical device acceptance: keyboard/IME, 360dp, large fonts, landscape, screen reader, reduced motion, screen recording warning, and PDF/chat transitions.
3. Finish full premium UI/branding pass and accessibility/responsive review.
4. Server-authoritative capture strike/temporary/permanent registered-key policy shared across PDF/chat/AI; client counter is not enforcement.
5. Resolve notification/read receipt and chat-closed state persistence contracts where server response fields are incomplete.
6. Complete backend/staging work.
7. Resume the prior Sections 1–11 backlog.

## Explicit limitations

- FLAG_SECURE blocks screenshots but suppresses Android's screenshot callback; no screenshot-attempt warning can be guaranteed. External cameras cannot be detected.
- AI remains disabled until provider/model age eligibility, terms, privacy, safety and multilingual review are satisfied.
- Device acceptance has not been performed.
