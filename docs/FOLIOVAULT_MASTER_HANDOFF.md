# FolioVault — Master Status & Handoff
**Updated:** 1 December 2026, latest checkpoint

## Owner scope and execution order
- Physical Android device acceptance is Owner-run; it is not assistant execution and does not block remote pre-APK work.
- Continue the GitHub Master Checklist in its saved order through all assistant-executable UI/code, backend/API, configuration, automated-test and safe staging tasks before the release/final APK gate; then resume historical Sections 1–11 as specified.
- Remove checklist items only after full completion and required verification. On error, record exact available reason once and continue independent work; do not retry a failed task.
- PR #7 latest code commit: `a0525f9c3312e6ac5b12ad85bd1d4d19fd535262` (complete typography scale). Documentation commits follow. No CI run has yet been returned for this code commit.
- Run 641 (`46631134059`) validated earlier app head `e94782afe578fecb54644f3258b9a571aed46383`: Android unit tests failed; log retrieval returned `BlobNotFound`, exact test failure unavailable. Do not rerun.
- Run 641 debug APK assemble, integrity verification and upload succeeded despite test failure. Artifact `15479644115`, 21,448,093 bytes, SHA-256 `69a834af40340f42f28ff4f8b71f2ae0f2aff96bd3f6d827f7aeb3fbda3da744`, expires 8 Dec 2026. Not a test-pass or release/final APK.
- Unread inbox badge remains unverified. The new typography scale also awaits current-head CI.
- No merge, production deploy/migration or destructive storage action without explicit approval.

## Owner-run physical acceptance — excluded from assistant task queue
The Owner will perform these later on an actual Android device: full Owner/Recipient flows; activation/device binding/session renewal; protected PDF scroll/zoom/low-memory; upload/storage/history; chat/moderation/ban reset; notifications/IME/insets; capture warning; accessibility, dark mode, responsive widths and large text. Keep these in the Owner section of the checklist, not as a blocker to assistant pre-APK work.

## Latest code checkpoint — 2026-12-01, 16:53 Bangladesh time

- New app/test commit: `85ffe75aedf54e859ca3297020aec369e7595ceb`.
- Added inbox unread badges using server-returned `read_at` state; count includes only approved incoming messages from the other participant. Added a regression test for unread, already-read and outgoing messages.
- Run 638 (`46630907920`) is validating this commit. Android unit tests are still in progress; job log download currently returns `BlobNotFound` while the job is active. No pass/failure or APK artifact is claimed for this change yet.
- Prior code head `0d264a69ab39edf9361a1fff143175a12b5a676a` passed run 635. That pass validates the prior head, not this new unread-badge change.
- Keep unread-badge validation open until run 638 completes. Do not manually rerun it. If it fails, record the exact available reason and move to independent work.

## Current state
- Repository: `SH55052/foliovault-backend`
- PR #7: Draft / Open / Unmerged; branch `ui-first-messenger-profile-20261201`
- PR #4: Draft / Open / Unmerged
- Latest PR #7 head at verification: `0d264a69ab39edf9361a1fff143175a12b5a676a`
- **Latest-head Android CI passed.** Run 635 (`46625961010`) validates head `0d264a69ab39edf9361a1fff143175a12b5a676a`: `testDebugUnitTest` and `assembleDebug` both completed successfully; APK verification and upload succeeded.
- Debug APK artifact: `15475976292`, 21,445,377 bytes, SHA-256 `47f8558c4619cea1ff4087684fc70a2980869086a6eb2ba1e9fe75c40f180742`; expires 8 December 2026. Device-testing build only, not release-signed or device-accepted.
- Earlier CI failures were superseded by subsequent source/test corrections and the successful current-head run; no failed run was manually rerun.
- Earlier run 626 failed one Seen-state assertion; it was superseded by the corrected test and passing later CI. No manual rerun was made.
- No merge, production migration/deploy, or destructive storage action was performed.

## Implemented in code (CI-validated at latest head; device validation still pending)
- Owner identity/profile and Owner-only session/security dialog.
- Recipient library, activation and device-bound access.
- Server-rendered protected PDF pages; no original PDF/key sent to Android.
- Owner document/grant management, folders and renewal approval.
- Messenger request/chat, grant-scoped drafts, search, block/report/close/reopen wiring and read receipts.
- Sequential multi-PDF upload with real per-file/overall byte progress; sequential duplicate-content rejection.
- Recipient notification read binding, offline banner and validated network monitor.
- App-wide `FLAG_SECURE`, Android 15+ recording visibility warning (limitations below).
- Original shield/open-folio vector mark, midnight-navy splash/adaptive icon, motion and crossfade.
- Continuous vertical PDF viewer; no Prev/Next or page-jump controls.
- Current-head Android validation and debug APK artifact succeeded.

## Remaining work — only open tasks
1. Physical Android device acceptance: Owner/Recipient, activation/device binding, PDF scroll/render, chat/request/moderation, notifications, keyboard/IME/insets, capture warning, accessibility and large text.
2. Finish premium UI review across Owner/Recipient: 360dp/600dp/landscape, dark mode, screen reader, large font, loading/error/empty/revoked/ban states, motion and keyboard-safe composer.
3. Implement and verify server-authoritative capture policy: first confirmed attempt warning; second confirmed attempt temporary ban (configured duration); after expiry, next confirmed attempt permanent registered-key ban; shared across protected PDF/chat/AI endpoints; Owner-approved authenticated/audited reset.
4. Repair Render staging configuration (previous missing Dockerfile/root path) and verify the current PR against staging.
5. Resolve SQLite migration 0014 constraint alteration error (`NotImplementedError` on SQLite); PostgreSQL migration validation passed earlier.
6. Configure Firebase/FCM; push notifications are inactive without project/configuration.
7. If Android Key Attestation remains required, implement trusted roots, certificate/revocation checks, server challenge and device policy.
8. Return to historical Sections 1–11 ledger after UI-first Phases A–D; preserve old skipped/error tasks and exact reasons.
9. Merge/release/production operations only with explicit approval.

## Security invariants
- One grant = one recipient + one approved cryptographic device key; rebind only by Owner reset/approval.
- No IMEI or hidden hardware fingerprinting.
- Never send PDF bytes, document keys, activation/share codes, tokens, credentials or private keys to AI.
- AI remains disabled until audience eligibility, privacy, safety, provider terms, multilingual quality and cost are validated.
- Do not expose raw object keys by default; never auto-delete unregistered storage objects.
- Real upload progress only.
- Mark DONE only after implementation plus required verification.

## Detection limitations
- `FLAG_SECURE` blocks Android screenshots, but screenshot-attempt callbacks do not fire while it is active; do not promise screenshot warning events.
- Android 15+ screen-recording visibility callback can warn when the app is visible in a recording session; external cameras cannot be detected.
- A local warning/counter is not authoritative and cannot enforce a server-wide ban.

## Resume
Continue assistant-executable pre-APK tasks from the GitHub Master Checklist; do not wait for Owner-run physical acceptance. Run 641 failed unit tests with unavailable logs, and the current typography commit has no CI result yet. Do not claim current-head validation. Then resume Sections 1–11 in saved order. No merge, production deploy/migration or destructive storage action without approval.
