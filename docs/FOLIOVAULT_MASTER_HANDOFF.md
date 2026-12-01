# Latest handoff checkpoint — 1 December 2026, 18:25 Bangladesh time

- PR #7 backend validation run 517 passed: 71 pytest tests, dependency audit, Bandit, PostgreSQL 18 and SQLite migrations through `0015_capture_policy_state`.
- Resolved SQLite migration 0014 foreign-key alteration with batch mode; added migration 0015 capture policy.
- Capture policy implemented and tested: first signed report warning, second 24-hour temporary registered-key ban, next report after expiry permanent ban; shared device authorization enforcement; Owner reset authenticated/audited; event history recorded.
- Android 15+ recording-visibility callback submits signed report, deduplicated across Activity recreation. This is not external-camera detection or universal screenshot detection.
- Android run 726 is validating head `cfe4c50eead5271bdf6054e48be70948d38c04c3`; unit tests in progress. No Android pass or APK artifact claimed.
- Active pre-APK items remain in `docs/master-problem-completion-checklist.md` and `docs/section-1-to-11-execution-ledger.md`.
- No merge, production deploy/migration, production secret change or destructive storage action without Owner approval.

---

# Latest handoff checkpoint — 1 December 2026, 18:05 Bangladesh time

- PR #7 latest source/test head: `78a96f396cc3f35a567d0b23dbe2b5db81e2accc`.
- Android run 709 (`46641375746`) failed at unit-test validation. Logs returned Azure `BlobNotFound`, so exact failing assertion is unknown; the run was not retried.
- APK assemble/verify/upload were skipped. No current-head APK or test pass is established.
- Recent code: bounded PDF read and lower peak memory for exact-sized input; 360dp inbox layout regression test.
- Active incomplete tasks are recorded in `docs/master-problem-completion-checklist.md`; concise state in `docs/ui-first-current-status.md`.
- Continue assistant-executable tasks in order. Owner physical acceptance is separate. No merge, production deploy/migration, production secret change or destructive storage action without explicit approval.

---

# Latest handoff checkpoint — 1 December 2026, 17:53 Bangladesh time

- PR #7 current application commit: `ba8b48f60a58fc1ed2a43d22496fda24e96eab37`.
- PDF bounded-reader now transfers its exact-sized internal buffer to avoid a second full-size byte-array allocation; short streams are trimmed. The upload caller wipes the payload after completion/failure.
- Run 704 (`46640751109`) was queued for that code commit. The subsequent handoff/checklist documentation commits may trigger a newer validation run; always inspect the latest PR head and matching workflow run.
- No latest-head Android test/build pass is established. Continue remaining assistant-executable pre-APK tasks; physical device acceptance is Owner-run.
- Current concise status: `docs/ui-first-current-status.md`. Master active checklist: `docs/master-problem-completion-checklist.md`.

---

# FolioVault — Master Status & Handoff
**Updated:** 1 December 2026, 11:40 UTC

## Latest work
- PR #7 head: `7e6b13b658f633db22ffd789915c3df658848aed`.
- Android validation run 696 (`46638530994`) is pending for that head. Runs 692–695 were cancelled by newer commits. No current-head tests/build/artifact pass is claimed.
- Upload security hardening: pre-check known provider size; bounded stream read rejects content exceeding 20 MiB even if metadata lies; compare actual byte count with expected size; zero the upload byte array in `finally`.
- Added regression tests for at-limit, oversized, empty and short input streams.
- Commits: `07b88fdec13a97b67097642e4d32b90581ba0626`, `52c90a0bb37d0148811ecdeb17c6601033589125`, `efe7c80b42c0b8189b0cccbba65756e01db6ed9f`, `7e6b13b658f633db22ffd789915c3df658848aed`.
- Continue pre-APK assistant tasks. Owner physical acceptance is separate. No merge, production deployment/migration or destructive storage action.

# FolioVault — Master Status & Handoff
**Updated:** 1 December 2026

## Resume checkpoint
- PR #7 app head: `29864a916fdd29bbdeefaaa309933c6acb3a48de`.
- Android run 690 (`46637362003`) is validating that head; SDK setup in progress at last check. Do not claim tests/build/artifact passed yet.
- Upload memory-safety fix: reject a PDF above 20 MiB using provider-reported size before reading bytes; retain post-read size checks. Code commit: `29864a916fdd29bbdeefaaa309933c6acb3a48de`.
- CI concurrency now groups by branch/PR identity and skips artifact assembly/verification/upload after cancellation.
- Backend PR #4 run 489: 69 pytest tests, dependency audit, Bandit and PostgreSQL 18 migration validation passed; SQLite migration validation failed at known migration 0014 (`NotImplementedError` altering foreign key). No retry.
- Owner-run physical acceptance remains separate; assistant continues all remote pre-release tasks.
- No merge, production deployment/migration, or destructive storage action.

# FolioVault — Master Status & Handoff
**Updated:** 1 December 2026, current checkpoint

## Current execution
- Owner performs physical Android acceptance; assistant continues remote pre-APK work.
- PR #7 current Android head: `c627c4a656e9c081276b8ed902c08d0bef58bfd5`. Run 671 (`46634614789`) is validating this head; Android SDK setup is in progress, no test/build result yet.
- Read receipt/inbox bug fix: inbox refresh marks nothing read (`mark_read=false`) for approved history and moderation queue; selected-thread open opts in (`mark_read=true`). Inbox badge counts unread approved incoming and unread pending-review incoming messages. Server changes read_at only when the authorized request opts in.
- System animator scale is honored by brand entrance, request CTA and app-tab transition. Capture warning text accurately states that server strike/ban enforcement is not currently active.
- Backend PR #4 run 489 (`46634417808`) passed dependency audit, Bandit, 69 pytest tests and PostgreSQL 18 migrations; SQLite validation failed at existing migration 0014 with `NotImplementedError`. That migration blocker remains skipped.
- Run 647 failed the unread badge test due to a semantics-node assertion; corrected in `40e5ae96e3d69c5bb5a28907bf6aad83e86da531`. Run 660 failed compile due to accidental `queryItems` reference in unrelated request; corrected in `c627c4a656e9c081276b8ed902c08d0bef58bfd5`. Run 652 logs unavailable (`BlobNotFound`). Do not rerun these old runs.
- Release/final APK remains gated after all assistant-executable pre-APK checklist tasks. CI debug APKs are not release artifacts. No merge/production/destructive operation without explicit approval.

## Owner-run physical acceptance
Owner will later verify full Owner/Recipient flows, device binding/session renewal, PDF viewer, upload/storage, chat moderation/ban reset, notifications, IME/insets, capture behavior, responsive layouts, dark mode, large text and accessibility on a real Android device. These do not block assistant work.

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
