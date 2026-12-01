## Resume checkpoint — 1 December 2026, 18:55 Bangladesh time

- PR #7 head: `aef42def6b03935dbfa06ef486d443c83cbc7314`; Draft/Open/Unmerged.
- Android run 732 passed unit tests and debug APK assembly/verification/upload. Artifact: `foliovault-debug-apk`, 21,456,348 bytes; SHA-256 `29cb793245996540b1ea50c0ada4923de12f6abb013b307d237bdf57256af633`.
- Run 733's test was appended outside the test class; fixed in `3b4a1c5dadf2132df963866cdfda81f6acf6b613`. Run 734 was superseded/cancelled when the font-scale variant was simplified; no manual retry.
- Current Android run 735 (`46650679025`) is validating a dark-theme 360dp inbox regression. Result pending. Large-font accessibility remains Owner physical acceptance because the font-scale test could not be validated reliably in CI.
- Backend run 525 passed **73 tests**, dependency audit, Bandit and PostgreSQL 18/SQLite migrations through `0015_capture_policy_state`; read-receipt integration and signed query canonicalization are verified.
- Continue remaining assistant-executable pre-APK tasks; no release/final APK, merge or production deployment is claimed.

## Resume checkpoint — 1 December 2026, 18:51 Bangladesh time

- PR #7 head: `3b4a1c5dadf2132df963866cdfda81f6acf6b613`; Draft/Open/Unmerged.
- Android run 732 passed unit tests, debug APK assembly, artifact verification and upload. Artifact digest/size are recorded below and in the prior checkpoint.
- Added a large-font (1.5x) dark-theme 360dp inbox accessibility regression. Android run 733 failed at test compilation because the new test was appended outside the Robolectric test class (`composeRule` unresolved); fixed by moving it inside the class in commit `3b4a1c5dadf2132df963866cdfda81f6acf6b613`. Run 734 is validating the correction; no result yet.
- Backend run 525 passed **73 tests**, dependency audit, Bandit and PostgreSQL 18/SQLite migrations through `0015_capture_policy_state`. Read-receipt integration and signed query canonicalization are verified.
- Added `ui-*` feature-branch push validation to both backend and Android workflows so subsequent UI branch commits receive CI.
- Continue assistant-executable pre-APK work; no release/final APK, merge or production deployment is claimed.

## Resume checkpoint — 1 December 2026, 18:43 Bangladesh time

- PR #7 head: `21ca36ac82c3499f2f52646803a3500de91ed2af`; PR remains Draft/Open/Unmerged.
- Android run 732 (`46647551669`) completed successfully: Android unit tests, debug APK assembly, artifact verification and upload all passed. Artifact: `foliovault-debug-apk`, 21,456,348 bytes; SHA-256 `29cb793245996540b1ea50c0ada4923de12f6abb013b307d237bdf57256af633`. This is a **debug/device-testing APK**, not a release APK.
- Backend run 525 (`46648686439`) passed dependency audit, Bandit, **73 pytest tests**, PostgreSQL 18 migration validation and SQLite migration upgrade through `0015_capture_policy_state`.
- The read-receipt integration test passed for all four GET endpoints. Inbox/review-queue refreshes with `mark_read=false` leave items unread; opening a thread with `mark_read=true` updates read state. Signed query canonicalization is verified. A test expectation initially had the wrong lexical sort order; corrected in commit `21ca36ac82c3499f2f52646803a3500de91ed2af`.
- Continue remaining assistant-executable pre-APK tasks. Owner physical acceptance remains separate; no final/release APK, merge or production deployment is claimed.

## Resume checkpoint — 1 December 2026, 18:36 Bangladesh time

- PR #7 head: `dd67fa2951084a22a6cf2ca577afdf466e766bac`; PR remains Draft/Open/Unmerged.
- Android run 732 (`46647551669`): **Validate Android unit tests passed**. Debug APK assembly is in progress; artifact verification/upload and integrity are not yet confirmed.
- Android run 730 failed at test compilation because one `onRefreshOwnerChat` test lambda had the wrong arity. Fixed in commit `c7f828a448020a313bcfb9f3c72646d54f09bd99`; run 732 includes that fix. Do not rerun old failed run 730.
- Backend run 523 (`46647551719`) passed dependency audit, Bandit, **71 pytest tests**, PostgreSQL 18 migration validation and SQLite migration upgrade through `0015_capture_policy_state`. It validated the `mark_read` backend implementation, but predates the newly added read-receipt integration/canonical-query regression tests.
- Found and fixed a real read-receipt contract mismatch: Android sends signed `mark_read=false/true`, but the four backend messages/review-queue GET endpoints previously ignored it and always marked items read. The backend now accepts the query flag and only marks approved messages/review-queue items when `mark_read=true`. The signed query uses the existing sorted percent-encoded canonicalization.
- Added an integration test for all four read-receipt endpoints and signed `mark_read` query verification, plus a canonical query ordering/encoding regression test. These latest tests are **not yet validated by a backend run**; preserve that status.
- Continue all assistant-executable pre-APK work. Owner physical acceptance is separate. Debug APK, if produced, is for device testing only—not release/final APK.

## Updated checkpoint — 1 December 2026, 18:25 Bangladesh time

- PR #7 backend validation run 517 passed: **71 pytest tests**, dependency audit, Bandit, PostgreSQL 18 migration upgrade and SQLite migration upgrade through `0015_capture_policy_state`.
- Migration 0014 SQLite foreign-key alteration is fixed with Alembic batch mode; migration 0015 adds persisted capture policy.
- Capture policy is implemented and backend-tested: signed registered-key recording-visibility reports; first warning, second 24-hour temporary ban, third after expiry permanent key ban; authorization enforcement and authenticated/audited Owner reset; escalation/reset audit events.
- Android run 726 is still validating the latest Android head `cfe4c50eead5271bdf6054e48be70948d38c04c3`; unit-test step remains in progress. No Android pass or APK artifact is claimed yet.
- Capture reporting is limited to Android 15+ OS recording-visibility signal; it does not detect external cameras or guarantee screenshot detection on all versions.

## Current checkpoint — 1 December 2026, 18:05 Bangladesh time

- PR #7 latest source/test head: `78a96f396cc3f35a567d0b23dbe2b5db81e2accc`.
- Android run 709 (`46641375746`) completed **failed** at `Validate Android unit tests`. Job-log retrieval returned Azure `BlobNotFound`; exact failing assertion is unavailable. Per Owner's no-retry rule, run 709 was not rerun.
- APK assemble, verification and upload did not execute after the test failure. No current-head APK artifact or pass is claimed.
- Latest code/test changes include bounded PDF read and exact-size buffer transfer to reduce peak memory, and a 360dp inbox layout regression test.
- Active incomplete list below remains applicable. The earlier run 704 checkpoint is historical and superseded.

## Latest checkpoint — 1 December 2026, 17:53 Bangladesh time

- PR #7 current application commit: `ba8b48f60a58fc1ed2a43d22496fda24e96eab37`.
- Reduced peak PDF upload memory by transferring the exact-sized bounded-reader buffer instead of making a second full-size copy. Short streams remain trimmed; cleanup wipes the accumulator or caller-owned upload bytes as appropriate.
- Run 704 (`46640751109`) was queued for that code commit. Current-head tests/build/artifact remain pending; do not claim a pass.
- Current-status summary: `docs/ui-first-current-status.md`. Continue assistant-executable pre-APK tasks; Owner physical acceptance remains separate.

## Fresh checkpoint — 1 December 2026, 11:40 UTC

- PR #7 head: `7e6b13b658f633db22ffd789915c3df658848aed`.
- Android validation run 696 (`46638530994`) is pending for that exact head. The earlier runs 692–695 were cancelled by newer commits (not test failures). No current test/build/artifact pass is claimed.
- Upload input is now bounded even if a content provider lies about its declared file size: `readPdfBytesBounded` reads no more than 20 MiB plus one detection byte, rejects oversize streams, and has tests for exactly-at-limit, oversize, empty and short streams.
- The selected PDF byte buffer is cleared in a `finally` block after upload completion/failure. Existing metadata pre-check and post-read size consistency checks remain.
- Changes: `07b88fdec13a97b67097642e4d32b90581ba0626` (bounded reader), `52c90a0bb37d0148811ecdeb17c6601033589125` (integrate), `efe7c80b42c0b8189b0cccbba65756e01db6ed9f` (tests), `7e6b13b658f633db22ffd789915c3df658848aed` (clear payload).
- Continue assistant-executable tasks; physical device tests remain Owner-run. Do not retry cancelled/failed CI runs manually.

## Resume checkpoint — 1 December 2026

- PR #7 latest app head: `29864a916fdd29bbdeefaaa309933c6acb3a48de`.
- Android run 690 (`46637362003`) is validating that head. At last check, checkout and Java setup passed; Android SDK setup was in progress. No current-head test/build/artifact result is claimed.
- Added pre-read PDF size rejection: files whose provider-reported size exceeds 20 MiB are now rejected before opening/reading the stream, preventing a known oversized PDF from being fully loaded into memory. The existing post-read size check remains as a defensive consistency check.
- Android workflow concurrency now groups by PR/branch rather than commit SHA, so newer commits supersede older runs. Assemble, verify and upload steps are guarded against cancellation.
- Backend PR #4 run 489: dependency audit, Bandit, **69 pytest tests**, and PostgreSQL 18 migration validation passed; overall run failed only at SQLite migration validation 0014 with `NotImplementedError` for foreign-key alteration. Do not retry the skipped SQLite migration task.
- Previous run 688/689 were cancelled by newer commits; they are not test failures and must not be treated as current validation.

## Android CI concurrency correction — 1 December 2026

- Found why superseded Android runs accumulated: workflow concurrency group included `github.sha`, making every commit a different group despite `cancel-in-progress: true`.
- Changed group to branch/PR identity (`github.head_ref || github.ref_name`) in commit `cdafe93e0ac5b79da3e050497687383f9138fcde`; guarded assemble/verify/upload against cancellation in `b62eff1a012d448483825e76923875a2951e6c34`.
- Superseded run 682 (`46635568281`) was cancelled during setup; its always-run debug assemble failed and produced no verified artifact. Run 686 was cancelled by the subsequent checklist commit; run 687 is the active validation. Do not manually rerun old runs.

# FolioVault — Master Incomplete Task Checklist

**Last updated:** 1 December 2026  
**Source of truth:** this checklist + `docs/section-1-to-11-execution-ledger.md`  
**PR #7:** Draft / Open / Unmerged — `ui-first-messenger-profile-20261201`  
**PR #4:** Draft / Open / Unmerged — `fix/core-ux-owner-session-20261130`

## Execution rules
- Continue in saved checklist order through every assistant-executable task before the release/final APK gate. Do not stop at the UI phase.
- Physical Android testing is Owner-run and must not block assistant work.
- Remove an item from the active incomplete list only after implementation and required verification are complete without error.
- If a task errors, record the exact available error once, skip it without repeated retries, and continue the next independent task.
- Do not merge, deploy production, run production migrations, change production secrets, or delete storage objects without explicit Owner approval.
- CI may automatically assemble a debug APK. That is a device-testing artifact, not the release/final APK gate.

## Current checkpoint
- PR #7 current head at this checkpoint: `92d2877d79aca267faf8ed2a0d140a37116170ab` (subsequent checklist/status-only commits may follow).
- Android run 687 (`46636589329`) is validating PR #7 head `90144e3c35d33c3d3ae548ef826ed7b40ed44eb6`. Setup, checkout, Java, Android SDK, Gradle and temporary debug signing passed; `Validate Android unit tests` is in progress. No test/build/artifact result is claimed yet.
- Current code includes the unread-message/read-receipt correction, system animator-scale support, truthful capture-policy warning text, and upload-progress bounds/unknown-total behavior. Regression tests were added; current Android validation remains pending.
- Backend PR #4 run 489 (`46634417808`): dependency audit, Bandit, **69 pytest tests**, and PostgreSQL 18 migration validation passed. SQLite migration validation failed at migration 0014 (`NotImplementedError` while altering a foreign key). Keep this blocker skipped; do not retry it under the current workflow.

## Active assistant pre-APK tasks

### 1. Current Android validation
- [x] Android run 732 (`46647551669`) passed unit tests, debug APK assembly, artifact verification and upload. Artifact is a debug/device-testing APK only; Owner physical acceptance remains separate.
- [x] Run 730's callback-arity compile failure was corrected in commit `c7f828a448020a313bcfb9f3c72646d54f09bd99`; current run 732 passed. Do not retry old failed run 730.
- [x] Backend run 525 passed 73 tests and both PostgreSQL 18/SQLite migration validations through `0015_capture_policy_state`, including the new read-receipt integration and signed-query tests.
- [ ] Continue independent pre-APK tasks; do not treat the successful debug APK as the final/release APK.

### 2. UI/product implementation and code-level verification
- [ ] Complete the premium design system consistently across Owner and Recipient dashboards, library, profile, folders, storage, security, Messenger and protected PDF viewer.
- [ ] Finish loading, empty, success, warning, error, revoked, disabled, renewal-pending and device-ban states; ensure error/retry copy is accurate and no fake progress is shown.
- [ ] Complete remote Compose/static accessibility checks: semantics/content descriptions, large-font wrapping, responsive 360dp/600dp/landscape layouts, dark mode and keyboard/insets where testable without a device.
- [ ] Verify chat request/accept/reject, block/report/close/reopen, message review, ban review/reset and unread badge/read receipts through current-head automated tests.
- [ ] Verify upload progress and batch states: per-file and overall percentage, exact failed filename, earlier successful files retained, stop-on-failure, no automatic retry. Upload percentage helper and tests are implemented; current-head CI verification is pending.
- [ ] Verify offline/reconnect, network failure, upload failure and Owner session error states in automated tests/code review.
- [ ] Continue any remaining assistant-executable Section 1–11 items listed in the execution ledger; do not discard historical unresolved items.

### 3. Backend/security work that can proceed after current UI verification
- [ ] Capture policy is implemented in backend and Android 15+ signed recording-visibility reporting is connected. Continue current-head Android verification; do not claim external-camera or universal screenshot detection.
- [ ] Verify the current backend read-receipt changes on the backend PR head, including signed query canonicalization and non-marking inbox/review-queue refresh.
- [ ] Continue safe staging/API work only where not blocked by the recorded Render configuration error. No production changes.

## Blocked/skipped tasks — preserve, do not repeatedly retry
- [x] **SQLite migration 0014:** fixed foreign-key alteration with Alembic batch mode; migration 0015 adds capture policy. Backend run 525 passed PostgreSQL 18 and SQLite upgrades through `0015_capture_policy_state`.
- [ ] **Render staging API:** `foliovault-staging-api` build failed with `failed to read dockerfile: open Dockerfile: no such file or directory`; service root/context/Dockerfile settings mismatch. Available Render controls did not permit correcting the service config. The separate test API deploys an old base-branch commit, not current PR code. Staging API/Neon connection is not current-code verified. Do not repeat the same failed service action.
- [ ] **FCM push notifications:** Firebase project configuration/`google-services.json` is absent; push delivery is inactive. Do not claim notifications are pushed.
- [ ] **Android Key Attestation:** trusted root/revocation/challenge validation is not implemented. Device key security level is not verified hardware attestation; do not claim an immutable handset or OS-level ban.
- [ ] **AI chat/provider:** runtime AI remains disabled. Do not connect an external provider until product eligibility, terms, age, privacy/retention, data region, safety, multilingual quality and cost gates are approved. Never send PDFs, keys, activation/share codes, tokens or credentials to AI.
- [ ] **Current Android CI diagnostic failures:** run 647 failed the unread-badge test at line 925 because the test asserted text on a tagged Surface instead of its text semantics node; corrected in commit `40e5ae96e3d69c5bb5a28907bf6aad83e86da531`. Run 660 failed compile with an accidental unresolved `queryItems` reference in an unrelated request; corrected in `c627c4a656e9c081276b8ed902c08d0bef58bfd5`. Run 652 detailed logs returned `BlobNotFound`, exact cause unavailable. Run 729 failed because the test callbacks had incorrect arity; corrected in commits `edfa96c` and `c7f828a`. Run 730 exposed one remaining callback arity error, corrected in `c7f828a`. Run 732 passed Android unit tests and debug artifact verification/upload. Old failed/cancelled runs are not manually rerun.

## Owner-run physical Android acceptance — separate from assistant work
The Owner will perform these after the assistant completes pre-APK work:
- [ ] Full Owner/Recipient flows, activation, one-grant/one-device binding, session restore and 24-hour renewal.
- [ ] Protected PDF continuous scroll/zoom, long files, low memory, cold/warm rendering and process restart.
- [ ] Owner upload/delete/storage/history confirmation; chat moderation/block/report/ban reset.
- [ ] Notifications, keyboard/IME/insets, screen-recording warning/capture behavior on supported Android versions.
- [ ] 360dp/600dp/landscape, large text, dark mode, screen reader and accessibility review.

## Final release gate — not started
- [ ] Only after all assistant-executable pre-APK tasks are complete and verified: prepare the release/final APK, verify signing/configuration, artifact integrity and release checklist.
- [ ] Owner performs physical acceptance and explicitly approves release/merge/deployment separately.

## Implemented code/features (not active checklist items)
These are no longer open implementation tasks; current-head CI or physical confirmation is still required where stated:
- Owner profile/session dialog; Recipient library/activation/device binding; server-rendered protected PDF pages and continuous vertical viewer.
- Owner document/grant/folder controls, renewal approval, confirmation dialogs, storage inventory and access history.
- Messenger inbox/thread, request CTA, Owner/Recipient block/report/close/reopen, review queues, presence/read receipts, notifications and scoped drafts.
- Sequential multi-PDF upload, real byte-level progress, duplicate-content rejection, offline banner and validated connectivity monitor.
- App-wide `FLAG_SECURE`, Android 15+ recording-visibility warning (informational only), original shield/open-folio brand, splash/adaptive icon, complete typography scale and restrained motion.
- Backend PR #4 run 489 verified 69 tests and PostgreSQL 18 migration path; SQLite migration 0014 remains the documented failure.

