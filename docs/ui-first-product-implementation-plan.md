## Fresh checkpoint — 2026-12-01 11:40 UTC

- Current PR #7 head: `7e6b13b658f633db22ffd789915c3df658848aed`; Android run 696 (`46638530994`) is pending. Earlier runs 692–695 were cancelled by superseding commits, not test failures.
- PDF upload now uses a bounded stream reader (20 MiB maximum plus one detection byte), with regression tests for boundary, oversized, empty and short streams. Provider size metadata is checked before opening the stream, then actual bytes are checked against the expected size.
- The upload byte array is zeroed in `finally` after the upload coroutine returns or throws.
- CI is not yet verified for these changes; wait for run 696 before marking the task complete.

## Resume checkpoint — 2026-12-01

- Oversized PDF upload now checks provider-reported size against the 20 MiB per-file limit before reading the stream into a ByteArray; post-read byte-count and limit checks remain in place.
- Android PR #7 run 690 (`46637362003`) is validating head `29864a916fdd29bbdeefaaa309933c6acb3a48de`; Android SDK setup was in progress at last check. No pass claimed.
- Android CI concurrency is grouped by PR/branch; cancelled runs no longer proceed to assemble/verify/upload debug APK artifacts.
- Backend PR #4 run 489 passed 69 pytest tests, dependency audit, Bandit and PostgreSQL 18 migration validation. Overall failure is the known SQLite migration 0014 foreign-key alteration blocker; no retry.

# FolioVault — UI-First Product Implementation Plan

**Status:** Active assistant workstream before the release/final APK gate.  
**PR #7:** Draft/Open/Unmerged — `ui-first-messenger-profile-20261201`  
**Owner physical acceptance:** separate; Owner performs it later.

## Execution rules
- Follow the GitHub Master Checklist in saved order; do not stop after a single priority.
- Complete assistant-executable code/backend/configuration/test tasks before release/final APK.
- Remove a task from the active list only after implementation and required verification pass.
- On error, record exact available reason once, skip that failed task, and continue independent work.
- CI debug APK may be produced automatically; it is not a release APK or device acceptance.

## Current code checkpoint
- PR #7 app/test head before this documentation rewrite: `703f03773751296a68c8e7121efb08dc9b99fae2`; later docs-only commits are on top.
- Android run 677 (`46634977403`) was validating that code/test commit; unit tests remained in progress at last check. Run 679 validates a later docs-only head with the same app code. No passing current-head result or APK artifact is claimed.
- Backend PR #4 run 489 (`46634417808`): dependency audit, Bandit, 69 pytest tests and PostgreSQL 18 migration validation passed; SQLite migration validation failed at known migration 0014 (`NotImplementedError`).
- Inbox read receipt correction, reduced-motion support and upload-progress bounds/test are implemented in code; current Android verification is pending.

## Active priorities

### Priority 1 — Messenger and read receipts
- [ ] Verify current Android CI for unread badge/read receipt behavior.
- [ ] Keep unread count correct for approved incoming messages and pending-review incoming messages; exclude outgoing/already-read messages.
- [ ] Verify inbox/background refresh uses `mark_read=false`; opening the selected thread uses `mark_read=true` for message history and review queue. Recipient query parameters must be included in the signed PoP canonical request.
- [ ] Verify request accept/reject, report/block, close/reopen, message review and Owner ban reset remain present and correctly wired.
- [ ] Moderation is currently a token/phrase filter, not a full threat/coercion/suspicious-link classifier.

### Priority 2 — Owner profile and identity
- [ ] Verify avatar, verified mark, typography, accessible labels and identity consistency across Owner, Recipient and chat screens in current Android tests.
- [ ] Finish remaining code-level profile/dialog semantics and responsive layout checks.

### Priority 3 — Upload and storage presentation
- [ ] Verify current-head upload-progress regression test: start, midpoint, 99%, complete, overrun, negative bytes and unknown total.
- [ ] Verify per-file and total batch percentage, exact failed filename, stop-on-failure, prior successful files retained, and no automatic retry.
- [ ] Ensure any folder upload/assignment network operation displays actual progress; no fake progress.
- [ ] Registered document library must not expose raw encrypted object keys; storage inventory separately distinguishes registered, unregistered and test objects.
- [ ] Never auto-delete unregistered/orphan objects.

### Priority 4 — Premium UI and accessible states
- [ ] Apply one consistent visual system across activation, Recipient home/library, protected viewer, Messenger, Owner dashboard/profile, folders, storage and security.
- [ ] Complete loading, empty, success, warning, error, revoked, disabled, renewal-pending, banned and recovery states with accurate copy.
- [ ] Complete code/Compose checks for light/dark, 360dp/600dp, landscape, large font, screen-reader semantics and keyboard/insets where remote verification is possible.
- [ ] Brand, request CTA and app-tab motion now honor Android animator scale; verify current-head CI.
- [ ] Ensure composer stays visible above IME and message list scrolls independently; physical confirmation is Owner-run.

### Priority 5 — Capture policy and backend integration
- [ ] Implement server-authoritative capture policy: first confirmed warning, second temporary registered-key ban, after expiry the next confirmed attempt permanent registered-key ban. Apply across PDF/chat/AI and require authenticated/audited Owner reset.
- [ ] Capture policy is blocked on persisted state: migration 0014 SQLite foreign-key alteration currently raises `NotImplementedError`; do not retry it under current workflow. Keep capture ban enforcement inactive and warning text truthful.
- [ ] Verify backend chat read-receipt query behavior against PR #4 run 489 evidence; current backend tests passed, PostgreSQL migrations passed.

### Priority 6 — AI chat safety and scope
- [ ] AI provider remains disabled. Do not connect an external provider until current eligibility/terms, age, privacy/retention, data region, safety, multilingual quality and cost gates are approved.
- [ ] Never send PDFs, page images, keys, activation/share codes, tokens, credentials, passphrases or unrelated recipient data to AI.
- [ ] Before enabling AI: Bangla/English/Banglish tests, refusal/uncertainty behavior, rate limits, budget controls, moderation and explicit Owner opt-in/auto-reply controls.
- [ ] AI must never silently perform grant, approval, revoke, delete, ban reset or other security-sensitive action.

## Blocked or skipped
- **Render staging:** `foliovault-staging-api` build failed with `failed to read dockerfile: open Dockerfile: no such file or directory`; service root/context/Dockerfile mismatch could not be changed with available controls. Current PR code is not staging verified. Do not repeat the same failed service action.
- **SQLite migration 0014:** `NotImplementedError` during foreign-key alteration. PostgreSQL migration path passed; SQLite task skipped, no retry.
- **FCM:** Firebase config/`google-services.json` absent; push is inactive.
- **Key Attestation:** trusted-root/challenge/revocation verification not implemented; do not claim hardware attestation or immutable handset identity.
- **Old Android CI diagnostics:** run 647 unread badge test assertion fixed in `40e5ae96e3d69c5bb5a28907bf6aad83e86da531`; run 660 accidental `queryItems` compile error fixed in `c627c4a656e9c081276b8ed902c08d0bef58bfd5`; run 652 log unavailable (`BlobNotFound`). Do not manually rerun those old runs.

## Owner-run physical acceptance — not assistant tasks
Owner later tests full Owner/Recipient flow, activation/device binding/session renewal, PDF scroll/zoom/low-memory, upload/storage/history, chat moderation/ban reset, notifications, keyboard/IME/insets, capture behavior, responsive/dark/large-font/screen-reader/accessibility.

## Release/final APK gate
- [ ] After all assistant-executable pre-APK tasks and CI verification are complete, prepare and verify release/final APK signing, configuration, integrity and release checklist.
- [ ] Owner completes physical acceptance and separately approves merge/release/deployment.
