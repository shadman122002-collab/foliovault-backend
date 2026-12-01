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

# Current checkpoint — 1 December 2026, 18:43 Bangladesh time

**PR #7:** Draft / Open / Unmerged  
**Latest PR source:** `21ca36ac82c3499f2f52646803a3500de91ed2af`

## Verified validation
- Android run 732 (`46647551669`) passed unit tests, debug APK assembly, artifact verification and upload.
- Artifact: `foliovault-debug-apk`, 21,456,348 bytes; SHA-256 `29cb793245996540b1ea50c0ada4923de12f6abb013b307d237bdf57256af633`.
- Download artifact from GitHub Actions: https://github.com/SH55052/foliovault-backend/actions/runs/46647551669/artifacts/15489240890
- Backend run 525 (`46648686439`) passed **73 tests**, dependency audit, Bandit, PostgreSQL 18 and SQLite migrations through `0015_capture_policy_state`.
- Read receipt is now opt-in via signed `mark_read` query on all four message/review-queue endpoints. Inbox refresh does not mark read; selected-thread refresh does. Integration tests and query canonicalization passed.

## Remaining assistant work
- Complete remaining responsive/accessibility UI checks beyond the 360dp inbox regression.
- Verify batch upload failure/stop behavior and additional error/edge states through tests/code review.
- Continue the remaining assistant-executable Sections 1–11 tasks and safe staging work.
- Final/release APK remains gated. This CI APK is only for device testing; Owner physical acceptance is separate.

## Preserved blockers
- Render staging API Dockerfile/context mismatch; current-code-to-Neon staging remains unverified.
- FCM inactive without Firebase config.
- Android Key Attestation not implemented.
- AI runtime disabled pending privacy, eligibility, terms, safety, multilingual and cost review.
- No production changes, merge, or destructive storage operations without explicit Owner approval.

## Resume checkpoint — 1 December 2026, 18:36 Bangladesh time

- PR #7 head: `dd67fa2951084a22a6cf2ca577afdf466e766bac`; PR remains Draft/Open/Unmerged.
- Android run 732 (`46647551669`): **Validate Android unit tests passed**. Debug APK assembly is in progress; artifact verification/upload and integrity are not yet confirmed.
- Android run 730 failed at test compilation because one `onRefreshOwnerChat` test lambda had the wrong arity. Fixed in commit `c7f828a448020a313bcfb9f3c72646d54f09bd99`; run 732 includes that fix. Do not rerun old failed run 730.
- Backend run 523 (`46647551719`) passed dependency audit, Bandit, **71 pytest tests**, PostgreSQL 18 migration validation and SQLite migration upgrade through `0015_capture_policy_state`. It validated the `mark_read` backend implementation, but predates the newly added read-receipt integration/canonical-query regression tests.
- Found and fixed a real read-receipt contract mismatch: Android sends signed `mark_read=false/true`, but the four backend messages/review-queue GET endpoints previously ignored it and always marked items read. The backend now accepts the query flag and only marks approved messages/review-queue items when `mark_read=true`. The signed query uses the existing sorted percent-encoded canonicalization.
- Added an integration test for all four read-receipt endpoints and signed `mark_read` query verification, plus a canonical query ordering/encoding regression test. These latest tests are **not yet validated by a backend run**; preserve that status.
- Continue all assistant-executable pre-APK work. Owner physical acceptance is separate. Debug APK, if produced, is for device testing only—not release/final APK.

# Current checkpoint — 1 December 2026, 18:25 Bangladesh time

**PR #7:** Draft / Open / Unmerged  
**Android head under validation:** `cfe4c50eead5271bdf6054e48be70948d38c04c3`  
**Android run 726:** unit-test step in progress; no APK artifact/pass claimed.

**Backend run 517:** passed 71 tests, dependency audit, Bandit, PostgreSQL 18 and SQLite migration upgrades through `0015_capture_policy_state`.

**Resolved backend work:** SQLite migration 0014 foreign-key batch-mode fix; migration 0015 persisted capture policy; first-warning / second 24-hour temporary ban / post-expiry next-report permanent registered-key ban; device authorization enforcement; Owner reset and audit trail. Android 15+ recording visibility reports are signed and connected; external cameras and universal screenshot capture are not detectable.

# Current checkpoint — 1 December 2026, 18:05 Bangladesh time

**PR #7:** Draft / Open / Unmerged — `ui-first-messenger-profile-20261201`  
**Latest source/test head:** `78a96f396cc3f35a567d0b23dbe2b5db81e2accc`

## Latest validation
- Android run 709 (`46641375746`) failed at `Validate Android unit tests`.
- Job-log retrieval returned Azure `BlobNotFound`; exact failing assertion cannot be determined. Run 709 was not rerun.
- APK assemble, verification and upload were skipped after unit-test failure. No current-head APK artifact or passing test/build is claimed.
- Earlier runs cancelled by newer commits are superseded, not failures.

## Latest code changes
- Bounded PDF ingestion rejects oversize files and avoids a second full-size byte-array allocation for exact-size input.
- Added a narrow 360dp inbox layout regression assertion.
- Latest app/test commit is the source/test head above.

# FolioVault UI-First Current Status

**Updated:** 1 December 2026, 17:53 Bangladesh time  
**PR #7:** Draft / Open / Unmerged — `ui-first-messenger-profile-20261201`  
**Current code head:** `ba8b48f60a58fc1ed2a43d22496fda24e96eab37`

## Latest code work
- Hardened bounded PDF ingestion so a known-length file can transfer the exact-sized accumulator buffer directly to the upload caller instead of allocating a second full-size copy. Short streams still return a trimmed copy; the accumulator's cleanup wipes only its own buffer.
- This reduces peak memory for large uploads while retaining the existing 20 MiB cap and caller-side wipe after upload.
- Commit: `ba8b48f60a58fc1ed2a43d22496fda24e96eab37`.

## Current validation
- Run **704** (`46640751109`) is queued for the exact current head above. Run 703 was superseded by this code commit; no current-head test/build/artifact result yet.
- Run 703 had passed runner, checkout, Java, Android SDK, Gradle and signing setup; unit tests were in progress before supersession.
- Do not claim current tests or build passed until run 704 completes. CI debug APK, if produced, is for Owner device testing only—not release APK or physical acceptance.

## Completed code areas (validation still required where noted)
- Messenger inbox/thread, request actions, Owner/Recipient moderation controls, scoped drafts, read receipts/unread badge, notification read binding.
- Owner profile/session dialog, registered-PDF count, storage inventory with raw object names hidden by default.
- Recipient empty library state and activation CTA.
- Continuous protected PDF page viewer; device-level viewer/capture behavior remains Owner-tested.
- Offline banner/connectivity monitor; system animation-scale support.
- Sequential PDF batch upload with per-file and aggregate byte progress, bounded 20 MiB input, stop-on-failure and payload wiping.
- Complete Material 3 typography slots, brand mark/splash, restrained motion.

## Assistant work still open
1. Finish current-head Android test/build/artifact validation and correct only concrete current failures.
2. Complete UI polish and automated responsive/accessibility checks: 360dp/600dp/landscape, large text, dark mode, semantics, keyboard/insets and state coverage.
3. Verify batch upload, Messenger actions/read receipts, offline/reconnect and Owner session error states through tests.
4. Implement server-authoritative capture warning/temporary-ban/permanent registered-key-ban policy, shared across PDF/chat/AI, with authenticated Owner reset and migration.
5. Verify backend read-receipt changes on current backend PR head; continue safe staging/API work where not blocked.
6. Continue every assistant-executable item in Sections 1–11 ledger.
7. Prepare final/release APK only after all assistant-executable pre-APK tasks are implemented and verified.

## Preserved blockers / Owner-run tasks
- SQLite migration 0014: `NotImplementedError` altering a foreign key in SQLite batch validation; PostgreSQL 18 migration path passed. Do not retry.
- Render staging API: missing Dockerfile at configured context; current code-to-staging API/Neon is not verified. Do not repeat same failed service action.
- Firebase config absent; FCM push inactive.
- Android Key Attestation not implemented; do not claim hardware attestation or immutable handset identity.
- AI runtime remains disabled pending eligibility, privacy, terms, safety, multilingual and cost review.
- Owner performs physical device acceptance. No merge, production migration/deploy, secret change or destructive storage cleanup without explicit approval.

Historical validation notes remain in the master checklist and handoff document.
