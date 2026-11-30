# FolioVault — Sections 1–11 Execution Ledger

Updated: 2026-11-30  
Branch: `fix/core-ux-owner-session-20261130`  
Latest branch head at this ledger update: `d10b94b0cbefb6db1d326425b3595707c87cc847`  
Last code-validation head: `ec3894e5d2436b17d035b51577cc67805fc0054d`

This ledger records work that can be verified without physical-device acceptance or production release. A code implementation is not treated as proof of real-device correctness. Blocked work is skipped temporarily and retained in the unresolved list.

## Section 1 — Owner identity and profile

**Status: In Progress**

- [x] Canonical display name: FolioVault Owner.
- [x] Role: FOUNDER & SOLE OWNER.
- [x] Static management avatar with decorative verified mark; no profile-image upload flow.
- [x] Future UI redesign brief corrected to use canonical display name and role.
- [x] Shared identity card used across Owner and Recipient surfaces.
- [x] New Owner chat messages use the canonical sender label; historical Owner messages are normalized by the API response serializer.
- [x] Chat API documentation updated to the canonical identity.
- [ ] Physical-screen consistency and accessibility acceptance.

Evidence: Android identity regression is not among the four failures in Android run `46382641266`; backend CI passed on code head `ec3894e5d2436b17d035b51577cc67805fc0054d`.

## Section 2 — Chat system

**Status: In Progress**

- [x] Separate Owner and Recipient chat views, per-grant conversations, text messaging, moderation queues, timestamps and Seen receipts.
- [ ] Request direction does not match the requested workflow: current backend lets Owner create a request and Recipient accept/reject it. Required workflow is Recipient creates a request and Owner accepts/rejects. This needs a coordinated API, ViewModel, UI and regression-test change; skipped as a separate high-impact workflow correction rather than making a partial API/UI change.
- [x] Server-backed presence timestamps; Android refreshes chat data/presence every 45 seconds while the Activity is STARTED. Server online window is 120 seconds.
- [x] English/Bangla/Banglish local rule-based language filter and cross-grant registered-key strike policy have backend regression coverage.
- [ ] The filter is a reviewed token/phrase list, not a threat, coercion, or suspicious-link classifier; comprehensive threat/link moderation is not implemented.
- [ ] Message delivery is not a distinct server state; current UI shows moderation/pending state and Seen receipts (`read_at`).
- [x] AI writing assistance remains disabled.
- [ ] Push notifications are not configured: Android manifest has no notification permission and the Android build reports missing `google-services.json`; no FCM integration is present.
- [x] System dark-theme support exists through `isSystemInDarkTheme()` and a dedicated dark color scheme.
- [ ] No in-app bedtime mode/schedule is implemented.
- [ ] Block/report workflow was not found in the current API/UI implementation.
- [ ] Audio/voice messages are intentionally excluded from this free-tier scope; API is text-only and no audio storage route exists.
- [ ] Review reconnect and end-to-end chat flows on a physical device.

Evidence: backend CI run `46382641171` passed all backend checks; chat API and UI source reviewed. No physical chat test has been run.

## Section 3 — Protected PDF viewer

**Status: In Progress**

- [x] Continuous vertical `LazyColumn` page viewer; no Prev/Next or page-jump controls in the current viewer screen.
- [x] Lazy per-page fetching, per-page loading/error/retry UI, zoom gestures and bounded client memory cache.
- [x] Server-side decrypt/render and watermarked page-image responses; original PDF and document encryption key remain server-side.
- [ ] Android regression test currently fails: `protected PDF viewer presents pages in one continuous vertical list without navigation controls`, `IllegalStateException` at `FolioVaultRobolectricTest.kt:378` in run `46382641266`.
- [ ] Physical fast-scroll, long-document, low-memory and cold/warm rendering checks.

## Section 4 — Android layout and system insets

**Status: In Progress**

- [x] Main app scaffold uses `WindowInsets.safeDrawing`; custom top bar applies `statusBarsPadding()`.
- [x] Owner credential-rotation dialog now has bounded height and vertical scrolling on compact screens.
- [x] Scaffold now applies IME insets so the chat and Owner input area moves above the soft keyboard.
- [ ] Physical keyboard/input, bottom navigation and small-screen layout acceptance remains pending.
- [ ] The Owner revoke-all confirmation test and credential-rotation confirmation test failed in Android run `46382641266`; details are in the unresolved list.

## Section 5 — Owner authentication and session

**Status: In Progress**

- [x] Owner session persisted as AES-GCM ciphertext using the Android Keystore-backed cipher.
- [x] Restore checks session expiry; logout, revoke-all and expiry clear persisted session state.
- [x] Default new Owner session lifetime is 24 hours; Recipient token lifecycle remains separate.
- [x] Backend regression test for the 24-hour default passed in backend CI.
- [ ] Physical process-death/restart, navigation and 24-hour expiry acceptance.

## Section 6 — Activation and device binding

**Status: In Progress**

- [x] Grant/document/device-scoped authorization, EC P-256 proof-of-possession, timestamped signed requests and nonce replay checks exist in code.
- [x] One active device binding per grant and support for multiple independent grants on one approved device.
- [x] Access renewal uses the existing device key; revoked/disabled grants are rejected.
- [x] Server does not treat client-reported TEE/StrongBox labels as attestation evidence; current server security level is UNKNOWN until trusted attestation is implemented.
- [ ] Same-device multi-grant, reinstall, key-loss, backup/restore, different-device and expiry acceptance.
- [ ] Android Key Attestation is not implemented.

## Section 7 — Warning, global ban and security policy

**Status: In Progress**

- [x] First Recipient violation warning and second-strike global FolioVault access restriction by registered public-key fingerprint.
- [x] Global ban checks cover protected access, activation, challenge and token renewal; Owner reset path and audit event exist.
- [x] Backend regression tests for cross-grant strike aggregation and Owner reset passed.
- [ ] This is not an immutable physical-handset ban or Android OS lockdown. New/replaced keys can evade fingerprint-only enforcement until trusted attestation or managed-device enrollment is implemented.
- [ ] Physical end-to-end ban/review/reset test.

## Section 8 — Owner dashboard and controls

**Status: In Progress**

- [x] Document upload/list/delete, recipient grant assignment, activation-code generation/reissue, device/grant revoke, document enable/disable, credential rotation and revoke-all session controls exist.
- [x] Storage inventory, orphan-object endpoint and access-history view/clear path exist.
- [x] Destructive Owner actions have confirmation dialogs in the current UI.
- [ ] Four UI assertions are currently failing in the Android suite; Owner revoke-all and credential-rotation confirmation tests are among them.
- [ ] Physical Owner dashboard, upload/remove, storage refresh, confirmation and audit-history checks.

## Section 9 — Backend, Neon and Render

**Status: Blocked for live staging API; Neon staging data/schema verified**

- [x] Neon project `foliovault`, staging branch `br-wandering-bar-bdcqxgki`, database `neondb` is PostgreSQL; Alembic revision is `0013_device_policy_state`.
- [x] Neon Object Storage is enabled on staging and production branches; `uploads` is explicitly `private` on both, in `us-east-2`, with path-style S3 endpoint. No bucket permissions or objects were changed.
- [x] Staging data counts read without modification: 3 documents (2 enabled), 7 recipient grants (2 active), 3 device bindings.
- [x] All 3 staging device fingerprints are 64-character hexadecimal SHA-256 values; no malformed fingerprints were found.
- [x] Staging `device_policy_states` currently contains 0 rows (no recorded global strikes/bans in this cloned snapshot).
- [x] Production branch was read-only checked: revision remains `0005_device_access_expiry`; 0 documents, 0 grants and 0 device bindings were present at this inspection.
- [x] Storage objects were inventoried read-only: 12 total (3 match the 3 registered document blob keys; 8 unregistered `documents/*.enc` objects and 1 storage-test text object are untracked/orphan candidates). No object was deleted; each candidate needs Owner review before cleanup.
- [ ] Render staging service `foliovault-staging-api` cannot build. Build logs show `failed to read dockerfile: open Dockerfile: no such file or directory`. Its service configuration has an empty root directory, Docker context `backend`, and Dockerfile path `Dockerfile`; the service-level setting mismatch cannot be changed with the available Render controls. The repository Blueprint defines `rootDir: backend` and `dockerfilePath: ./Dockerfile`, but no Blueprint sync was applied.
- [ ] Staging API health and actual Render-to-Neon connection cannot be verified until that service configuration is corrected.
- [ ] Render secret presence cannot be inspected through the available read-only service response; no secret values were printed or changed.
- [ ] Production Render service and production Neon branch were not changed.

## Section 10 — PDF protection and backend security

**Status: In Progress**

- [x] Server-side PDF decryption/rendering, per-recipient watermarking, bounded subprocess/cache resources and authorization before page-cache access.
- [x] Android OkHttp has no disk cache and no sensitive header/body logging; protected page requests force network. Manifest disables app backup and cleartext HTTP except explicit localhost/emulator development hosts.
- [x] Android `FLAG_SECURE` enforcement is present in the app shell; the active-viewer flag is now applied synchronously via Compose `SideEffect` before the next frame rather than asynchronously via `LaunchedEffect`.
- [x] Backend CI passed dependency audit, Bandit, pytest and PostgreSQL 18 + SQLite migration validation.
- [ ] Hostile-PDF, low-memory, real storage roundtrip through the deployed API, rate-limit behavior under load and service stability need staging runtime verification.
- [ ] Independent security review remains pending.

## Section 11 — Pre-APK build and verification

**Status: Blocked pending latest CI/artifact evidence**

- [x] Latest backend validation run `46386800438` succeeded on backend/config head `8f08b16ede1a9aead0429e70f9d45b78c2f236e0`: dependency audit found no known vulnerabilities, Bandit passed, 57 pytest tests passed (3 warnings), and PostgreSQL 18 + SQLite Alembic migrations passed.
- [x] The 57-test suite includes a disposable PostgreSQL 18 encrypted backup/restore integration test: it creates an encrypted backup, restores into a new empty test database and verifies restored rows; the test cleans up its disposable resources.
- [x] Android Kotlin main/test compilation and `assembleDebug` completed in run `46382641266`.
- [ ] Android run `46382641266` failed 4 of 30 unit tests; 26 passed. Failures: Owner revoke-all confirmation (`FolioVaultRobolectricTest.kt:544`), Owner credential rotation confirmation (`:630`), continuous PDF viewer test (`:378`), private chat Seen-state test (`:735`).
- [ ] APK artifact upload was skipped because the combined Gradle step failed at unit tests. The build log shows `assembleDebug` completed, but no artifact from this run is available.
- [x] Android workflow was split so unit-test failure does not prevent a separate debug APK assembly and artifact-upload attempt.
- [x] Added a pre-upload APK integrity step: require a non-empty APK and record its byte size and SHA-256 in the GitHub Actions job summary.
- [x] Changed Android CI concurrency to be commit-scoped so an old stuck build cannot block validation of a newer commit.
- [x] `backend/.env.example` now documents the actual 24-hour Owner session default (`86400` seconds).
- [x] `backend/render.yaml` now aligns PDF worker memory with the reviewed 320 MB Free-plan-safe default rather than 512 MB.
- [ ] Android run `46386450225` (code head `654360a6bf15ab95298da54746f0e23bb19bad9b`) remained stuck in `assembleDebug` after its unit-test step was cancelled. Run `46387424387` for the keyboard-inset change at code head `27056aec349ddabd42ccb143344f90e3231f890b` was also queued behind it. Commit-scoped concurrency has now been configured. Fresh run `46387746094` is active independently on workflow/code head `9481b71f0a4668297009a69aac7b53e59ae39098`; SDK and Gradle setup succeeded, but `testDebugUnitTest` was still in progress at the last check. No APK artifact has yet been verified.

## Unresolved issues to revisit after independent work is complete

1. Android test failures listed under Sections 3, 4, 8 and 11.
2. Obtain a fresh CI run after the Android workflow split and verify the uploaded APK artifact checksum/size.
3. Correct the Render staging service Dockerfile/root-directory configuration; then verify environment variable presence without exposing values, health and Neon PostgreSQL connection.
4. Chat request direction is currently reversed (Owner initiates, Recipient accepts/rejects) and must be corrected as a coordinated change. Push notifications and block/report workflow are also not implemented; audio remains intentionally excluded from this release scope.
5. Physical-device checks: chat, session restore, viewer scrolling/zoom, multiple grants, key binding, token renewal, moderation and low-memory behavior.
6. Android Key Attestation and immutable physical-device identity are not implemented; do not claim hardware-level or OS-level bans.
7. Production migration, production deployment, production backup/restore, PR merge and destructive data operations remain outside this work and require separate release approval.

## Release safety

- No production deploy, production migration, production backup/restore, PR merge, production environment update, or staging data/object deletion was performed.
- Section 12 physical-device acceptance remains separate and must not be started until the non-device pre-APK work is ready.

## New-feature batch — Folder sharing, upload progress, renewal approval, notifications and typography (30 Nov 2026)

Executed separately from remaining Sections 1–11 cleanup under Draft PR #5:
https://github.com/SH55052/foliovault-backend/pull/5

### Implemented in code
- Owner Folder create/list/rename, add existing PDF, delete Folder while preserving PDF records/objects, and Folder inventory APIs.
- Folder-aware PDF upload and Folder metadata in protected document responses.
- Owner multi-PDF picker (up to 5 PDFs per batch), Folder creation during upload, per-file and overall Folder progress, current filename/count, completion/failure status.
- Owner Folder inventory displays PDFs, assigned Recipient names and active device labels.
- Folder assignment issues a separate one-time code per PDF; activation enforces the same device public-key fingerprint across PDFs for the same Folder/Recipient.
- Recipient Folder cards open/collapse to reveal PDFs; selecting a PDF opens the existing continuous protected viewer. No Prev/Next or page-jump controls.
- Expired 24-hour access no longer renews automatically. A signed renewal request creates pending Owner approval and an in-app Owner notification. Owner can approve/reject; approval renews the exact bound device for 24 hours, rejection issues no credential.
- Owner notification center, unread count, mark-read action and renewal approval cards; Owner screen polls while active.
- Responsive metadata text weighting/alignment and improved small-label typography.

### Verification evidence
- Backend validation run 46394042615 passed: dependency audit, Bandit, backend tests, PostgreSQL 18 migration validation and SQLite migration validation. Tested backend code is commit 1861031a824810952face2e0c24d1316956d178a; subsequent changes were Android-only.
- Folder and Owner-approval regression tests are included in the backend suite.
- Android run 46393720072 tested Android source commit f64fc57657e362e2c1f71201b0546c337cd38a96: unit-test task failed; assembleDebug was still in progress at the last check, so no APK artifact/checksum was verified.
- Earlier Android compile error in Folder expansion state was corrected in f64fc576; latest Android validation is still required to confirm the correction and produce a verified artifact.

### Parked blockers / not yet complete
1. One Folder activation code for the whole Folder is not implemented. Current model issues one code per PDF; same device key is enforced across the Folder's PDF grants.
2. Android OS push/FCM delivery is not configured. Owner receives in-app notifications while the Owner section is active; no push delivery claim.
3. Recipient notification API is not yet wired into a notification screen/push flow. Recipient sees pending approval status and must request/refresh again after approval.
4. Android unit-test failures and APK build/artifact verification remain open; physical-device acceptance is not complete.
5. No Render staging deployment or Neon staging migration was performed in this feature batch. Existing Render Dockerfile/root-directory blocker remains.
6. No production migration, production deploy, production data/object deletion, or PR merge.

Remaining pre-existing Sections 1–11 cleanup tasks are intentionally not started in this batch.

## Feature-batch verification update — 30 Nov 2026

- Recipient renewal notifications are now wired through the device-proof authenticated API into the Recipient Vault notification card list, including unread count and Mark read; the Recipient tab refreshes them on its 45-second foreground polling cycle.
- Android unit-test compilation and execution succeeded far enough to run Robolectric tests on commit `6c22b6b12574aadca9583c6cc1bd8c688507838f`. The only four failures reported are pre-existing Section 1–11 cleanup items: Owner revoke-all confirmation, Owner credential-rotation confirmation, continuous PDF viewer test, and chat Seen-state test. These were deliberately not changed in this new-feature batch, per the user's sequencing instruction.
- Backend CI run `46396354572` passed.
- Android CI run `46396354555`: unit tests failed only on the four above; separate APK assemble/verify/upload job was still running at this update.
- Android workflow now separates unit tests from APK assembly so an existing test failure does not prevent the debug APK job from building and uploading independently.
- Notifications implemented here are in-app notifications with foreground polling. OS push/FCM is not configured and requires Firebase project/app configuration; no push delivery is claimed.
- Folder assignment currently produces a separate activation code for each PDF; all PDFs in a Folder/Recipient assignment are enforced to the same device key. A single shared Folder activation code remains out of scope for this implementation.
- Physical-device acceptance and final APK artifact/checksum verification remain pending. No production deployment/migration or PR merge.

## APK and Android test result — 30 Nov 2026

- Android run `46396354555` built, verified and uploaded the debug APK from app-code commit `6c22b6b12574aadca9583c6cc1bd8c688507838f`.
- APK artifact: `foliovault-debug-apk`, size `21,337,959 bytes`; Verify debug APK artifact and Upload debug APK steps both succeeded.
- Unit-test task compiled and executed, then failed only on the four known pre-existing tests: revoke-all Owner confirmation, credential rotation confirmation, continuous PDF viewer, and private chat Seen-state. No Folder/notification API or UI compile errors were reported.
- The APK is a debug artifact for device acceptance, not a production release. Physical-device testing remains pending.
