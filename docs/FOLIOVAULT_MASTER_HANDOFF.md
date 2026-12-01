# FolioVault — Master Status & Handoff
**Updated:** 1 December 2026, 15:15 Bangladesh time  
**Read this first in a new chat.** This is the compact, current source of truth; older entries in the long execution ledger are historical unless this document says otherwise.

## Current state
- Repository: `SH55052/foliovault-backend`
- PR #7: Draft / Open / Unmerged; branch `ui-first-messenger-profile-20261201`
- PR #4: Draft / Open / Unmerged
- Latest code/test correction: `7ff8d3c9e5ad8ad5fa51b1ef27845e5971358005`
- Android validation run 625 (`46613960692`) tested previous head `e5ad5d9c49935aa14c76868b10b8f0eac8364e8a`: Kotlin compilation succeeded; 50 Robolectric tests ran, 1 failed. Failure: `private chat renders aligned message content and seen state`, assertion at test line 866.
- Root cause confirmed from test fixture: the message is sent by Owner (`senderRole="owner"`) and has `readAt`, but the test rendered the thread as Recipient (`isOwner=false`). Recipient should not see Owner's own message as “Seen”; the status is shown to the sender.
- Corrected the fixture to `isOwner=true` in commit `7ff8d3c9e5ad8ad5fa51b1ef27845e5971358005`. This is a test expectation/role correction, not a production UI behavior change.
- Run 626 (`46615261634`) is the normal CI validation for that commit; it was still in Android SDK setup at the last check. Do not rerun older failed runs.
- Run 625 debug APK assembly, verification and upload succeeded. Artifact ID `15469348418`, 21,445,373 bytes, retained until 8 Dec 2026. This artifact predates the latest test-only correction and is not a passing-test release build.
- No merge, production migration/deploy, or destructive storage action was performed.

## Implemented in code (not yet all validated)
- Owner identity/profile and Owner-only session/security dialog.
- Recipient library, activation and device-bound access.
- Server-rendered protected PDF pages; no original PDF/key sent to Android.
- Owner document/grant management, folder management and renewal approval flow.
- Messenger request/chat, grant-scoped drafts, search, block/report/close/reopen wiring and read receipts.
- Sequential multi-PDF upload with real per-file/overall byte progress; server rejects sequential duplicate content.
- Recipient notification read binding, offline banner and validated network monitor.
- App-wide `FLAG_SECURE`, Android 15+ recording visibility warning (detection limitations noted below).
- Original shield/open-folio vector mark, midnight-navy splash/adaptive icon, motion and crossfade.
- Continuous vertical PDF viewer; do not reintroduce Prev/Next or page-jump controls.
- Compose regression tests exist for the above; latest full run has not passed yet.

## Remaining work — keep these open until verified
1. Check run 626 on the latest code; fix only a concrete failure and wait for the normal CI triggered by the new commit.
2. Achieve a passing current-head Android unit/Robolectric run and successful debug APK assemble/verify/upload.
3. Physical Android device acceptance: Owner/Recipient, activation/device binding, PDF scroll/render, chat/request/moderation, notifications, keyboard/IME/insets, capture warning, accessibility and large text.
4. Finish premium UI design/review across Owner and Recipient surfaces; responsive 360dp/600dp/landscape, dark mode, screen reader, loading/error/empty/revoked/ban states.
5. Server-authoritative capture policy: first warning, second confirmed attempt temporary ban, post-expiry next attempt permanent registered-key ban, shared across PDF/chat/AI endpoints and Owner-reviewed reset. Client counter is not security enforcement.
6. Render staging configuration repair (previous missing Dockerfile/root path) and current-PR staging API verification.
7. Resolve SQLite migration 0014 constraint alteration error (`NotImplementedError` on SQLite); PostgreSQL migration validation passed earlier.
8. Configure Firebase/FCM; push notifications are not active without project/config.
9. Android Key Attestation if retained as a required security feature; verify trusted roots/revocation/challenge/device policy.
10. Return to the historical Sections 1–11 ledger after UI-first Phases A–D; preserve old skipped/error tasks and their reasons.
11. Only after approval: merge/release/production operations.

## Security/product invariants
- One grant = one recipient + one approved cryptographic device key; rebind only by Owner reset/approval.
- No IMEI or hidden hardware fingerprinting.
- Never send PDF bytes, document keys, activation/share codes, tokens, credentials or private keys to AI.
- AI remains disabled/unconfigured until audience eligibility, privacy, safety, provider terms and cost are validated.
- Do not expose raw object keys by default; never auto-delete unregistered storage objects.
- Real upload progress only; do not invent percentages.
- Mark DONE only after implementation plus required verification. Keep partial code/test tasks open.

## Detection limitations
- `FLAG_SECURE` blocks Android screenshots, but Android's screenshot-attempt callback is not fired while the flag is active; cannot promise a screenshot-warning event.
- Android 15+ screen-recording visibility callback can warn when the app is visible in a recording session; external cameras cannot be detected.
- Local warning/counter is not authoritative and cannot impose a server-wide ban.

## Resume instruction
Start from PR #7 latest head and run 626. Continue through the remaining open tasks in order; skip an error once, record its exact reason, and move to independent work. Do not repeat completed work or ask the user to re-explain FolioVault.
