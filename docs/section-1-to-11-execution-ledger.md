## Read receipts and inbox badge — implementation/verification update (2026-12-01)

- PR #7 code now separates inbox polling from read acknowledgement for both approved message history and moderation review queues. `mark_read=false` is used for inbox/background refresh; `mark_read=true` only when opening/refreshing the selected thread. Recipient query parameters are included in the signed canonical request.
- Unread badge counts unread approved incoming messages and pending-review incoming messages; already-read and outgoing items are excluded.
- Backend PR #4 run 489: 69 pytest passed; dependency audit, Bandit and PostgreSQL 18 migrations passed. SQLite migration validation remains failed at known migration 0014 (`NotImplementedError`); do not retry under Owner's workflow.
- Android PR #7 run 671 is pending validation on head `c627c4a656e9c081276b8ed902c08d0bef58bfd5`. Run 647's unread badge assertion and run 660's accidental unresolved queryItems reference were fixed in subsequent commits. No current-head Android pass claimed.
- Added system animator-scale handling for brand, request CTA and tab transitions; capture warning disclosure now states server bans are not yet active.

# FolioVault — Sections 1–11 Execution Ledger

## Further implementation checkpoint — 2026-12-01

Code/test checkpoint before this documentation update: PR #4 head `5a9a5a43594a262f08e31f0d40999f8e7c8dae4a`.

Additional code completed after the prior ledger note:
- Recipient and Owner chat block/close/reopen controls, Recipient report form, persistent Owner report notification, and Owner reopen route.
- Sequential multi-PDF picker with one-file-at-a-time memory use, byte-counted per-file upload and overall batch progress; batch stops on first failure and does not retry automatically.
- Exact-content duplicate upload rejection before encrypted object storage write, with backend regression test.
- Recipient notification read UI and grant-scoped read endpoint; Owner renewal/chat notifications are shown in the Owner inbox.
- Updated backend integration/regression tests for renewal approval, report/block/reopen, notifications, and duplicate uploads.

No current-head CI checks or workflow runs were returned by GitHub status/run queries. The test changes are authored but **not verified as passing**. No APK artifact is verified and no direct APK build was initiated. Known SQLite 0014 and Render staging blockers remain skipped without retry; physical-device testing, FCM push, and release gates remain unresolved.

## Execution update — 2026-12-01 (code added; verification pending)

Current PR #4 head: `1fac744b55ae7e580b5299708e96b1c35869f6ed`. PR remains Draft/open/unmerged.

Implemented in the current continuation:
- Android Owner folder organizer now calls the existing folder API for create, rename, delete, move/remove PDF and assign a folder to a recipient. Folder deletion explicitly preserves documents and grants; assignment displays each PDF's separate one-time activation code.
- Recipient vault now fetches assigned folders using device proof-of-possession and groups assigned PDFs under folder cards; unfiled PDFs remain available in the existing document list.
- Owner-approved 24-hour renewal replaces the former automatic expiry extension. A device-key-signed renewal attempt creates one pending request and an Owner in-app notification; Owner approve/reject is available in the Owner panel. Approval extends only the requested grant/device by 24 hours; the original device key must complete a fresh signed token exchange. Rejection is surfaced to the Recipient and repeated requests are not silently re-created after a rejection.
- Owner and Recipient in-app notification endpoints and UI are wired, including read receipts. FCM push delivery remains unconfigured because the Firebase project/configuration is not available.
- Chat report, Recipient block, Owner close/reopen routes and UI controls were added using the existing closed-conversation state. Reports create Owner notifications.
- Owner upload now reports byte-level request-body progress and supports sequential multi-PDF selection with per-file and overall byte progress. The server rejects sequential duplicate PDF uploads by plaintext SHA-256 before writing another object.
- Added backend tests for Owner-approved renewal, original-key enforcement, chat report/block/reopen/notification flow, and duplicate upload rejection.

Verification limitations:
- These newly authored commits have no CI status/checks returned by the available GitHub status/run queries; no test result is claimed for the current head.
- Local repository access was attempted once and failed with `Could not resolve host: github.com`; no retry was made.
- The known SQLite migration 0014 foreign-key alteration failure and Render staging Dockerfile/root-path configuration error were not retried.
- Duplicate prevention is application-level for sequential uploads; no unique database constraint/idempotency key was added, so concurrent duplicate requests are not proven race-safe.
- Batch upload stops on the first failed file and does not automatically retry. Earlier successful files remain uploaded.
- No physical-device acceptance, APK artifact verification, production migration/deploy, PR merge, or destructive data operation was performed.

Updated: 2026-12-01  
Branch: `fix/core-ux-owner-session-20261130`  
Latest branch head at this ledger update: `20017146f217790a73c592cb6baabd54cfd5fee1`  
Last code-validation head: `ec3894e5d2436b17d035b51577cc67805fc0054d`

This ledger records work that can be verified without physical-device acceptance or production release. A code implementation is not treated as proof of real-device correctness. Blocked work is skipped temporarily and retained in the unresolved list.


## Latest execution update — 2026-12-01

- Backend code head with the chat-direction correction: `e1a70f4c012f7d2170b5993cb03321ef2ef962f6`; Android UI/test head: `853e839f724bc704b671e7170969899bcdf57e79`.
- Implemented Recipient initiation at `POST /api/v1/chat/requests`, Owner decision at `POST /api/v1/owner/chat/requests/{request_id}/decision`, and explicit rejection of the former Owner-initiation/Recipient-decision flow.
- Android Owner and Recipient chat cards, repository calls and ViewModel actions were updated to match the new request direction.
- Added a backend API regression test for recipient request creation, rejection of self-approval/Owner initiation, Owner acceptance, and opening-message visibility.
- Backend validation run `46482154611` completed with a failed overall result: dependency audit, Bandit, all 66 pytest tests (including the new chat-flow integration test), and PostgreSQL 18 migration validation passed; SQLite migration validation failed at migration 0014 with `NotImplementedError: No support for ALTER of constraints in SQLite dialect` at `op.create_foreign_key`. This was a previously encountered blocker and was skipped without retry. Android validation run `46482853237` on head `853e839f724bc704b671e7170969899bcdf57e79` remained in progress at last check; no test conclusion or artifact is claimed. The workflow automatically proceeds to `assembleDebug` after unit tests. No direct local APK build was initiated; I could not cancel the already-triggered workflow from the available GitHub controls, so it may attempt assembly if tests pass.
- Known blockers from prior checks remain: SQLite Alembic migration validation fails at migration 0014 because SQLite cannot apply the foreign-key alteration directly; Render staging service configuration points to a missing Dockerfile/root path; FCM configuration and physical-device acceptance are not available. Production migration/deployment, PR merge and destructive operations remain prohibited without approval.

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
- [~] PR #4 now implements Recipient-created requests and Owner-only accept/reject across the backend API, Android Retrofit/repository/ViewModel/Compose UI, and an API integration regression test. Owner initiation and Recipient self-decision routes fail closed with explicit error codes. The current head's backend/Android CI results are pending; physical-device verification remains open.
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

- [x] Neon project `foliovault`, staging branch `br-wandering-bar-bdcqxgki` (`folio-release-staging-2026-11-30`), database `neondb` is PostgreSQL; read-only query now reports Alembic revision `0019_chat_message_delivery`. This branch has advanced beyond the PR branch's migration set; do not apply or reconcile migrations automatically.
- [x] Neon Object Storage is enabled on staging and production branches; `uploads` is explicitly `private` on both, in `us-east-2`, with path-style S3 endpoint. Latest read-only bucket listing confirms `uploads` is private on both. No bucket permissions or objects were changed.
- [x] Staging data counts read without modification: 3 documents (2 enabled), 7 recipient grants (2 active), 3 device bindings.
- [x] All 3 staging device fingerprints are 64-character hexadecimal SHA-256 values; no malformed fingerprints were found.
- [x] Staging `device_policy_states` currently contains 0 rows (no recorded global strikes/bans in this cloned snapshot).
- [x] Production branch was read-only checked: revision remains `0005_device_access_expiry`; 0 documents, 0 grants and 0 device bindings were present at this inspection.
- [x] Storage objects were inventoried read-only again: 12 total (3 match the 3 registered document blob keys; 8 unregistered `documents/*.enc` objects and 1 storage-test text object are untracked/orphan candidates). No object was deleted; each candidate needs Owner review before cleanup.
- [ ] Render staging service `foliovault-staging-api` cannot build. Build logs show `failed to read dockerfile: open Dockerfile: no such file or directory`. Its service configuration has an empty root directory, Docker context `backend`, and Dockerfile path `Dockerfile`; the service-level setting mismatch cannot be changed with the available Render controls. The repository Blueprint defines `rootDir: backend` and `dockerfilePath: ./Dockerfile`, but no Blueprint sync was applied. The separate `foliovault-staging-test-api` service is live but deploys the old base branch `feature/chat-ai-foundation` at commit `e0e248ebfb9ab55ae804827c64f0068996815377`, not PR #4. Therefore, current PR code is not staging-verified.
- [ ] Staging API health and actual Render-to-Neon connection cannot be verified until that service configuration is corrected.
- [ ] Render secret presence cannot be inspected through the available read-only service response; no secret values were printed or changed.
- [ ] Production Render service and production Neon branch were not changed.

## Section 10 — PDF protection and backend security

**Status: In Progress**

- [x] Server-side PDF decryption/rendering, per-recipient watermarking, bounded subprocess/cache resources and authorization before page-cache access.
- [x] Android OkHttp has no disk cache and no sensitive header/body logging; protected page requests force network. Manifest disables app backup and cleartext HTTP except explicit localhost/emulator development hosts.
- [x] Android `FLAG_SECURE` enforcement is present in the app shell; the active-viewer flag is now applied synchronously via Compose `SideEffect` before the next frame rather than asynchronously via `LaunchedEffect`.
- [x] Backend CI on PR #4 code head `e1a70f4c012f7d2170b5993cb03321ef2ef962f6`: dependency audit, Bandit, 66 pytest tests and PostgreSQL 18 migrations passed; full workflow failed only at SQLite migration 0014 (`op.create_foreign_key` unsupported by SQLite without batch mode). This known task was skipped per the no-retry rule.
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


## UI-first continuation override — 2026-12-01

This checkpoint supersedes older CI notes in Sections 3, 8 and 11 where they refer to earlier run numbers or failures.

- Latest Android application/test source commit: `6dcac037d32fde460115d0a2054e36392fdf9f42`. Latest PR #7 branch head at this update: `12b718969c2367b1286dfb3fde726e485c0d3e61` (documentation commits follow the code fix).
- Run 616 `46564031707` failed Kotlin test compilation at `FolioVaultRobolectricTest.kt:860`: `fetchSemanticsNodes()` requires `atLeastOneRootRequired` and returns `SelectionResult`. No Robolectric tests ran. APK assembly/upload succeeded, but this is not a passing test run.
- Corrected all five `fetchSemanticsNodes()` calls in `FolioVaultRobolectricTest.kt` to `assertExists()` or `assertCountEquals(0)` in commit `6dcac037d32fde460115d0a2054e36392fdf9f42`. Validation for this correction has not been returned.
- Run 618 `46605048403` validated the earlier docs commit `4bb1d9da4c07beba3bdc53e5d9b8f07f3054cf13`; the unit-test step failed, log retrieval returned `BlobNotFound`, and APK assembly remained in progress at last observation. It does not include the test correction. Do not rerun run 618.
- PR #7 includes code-level Owner Close/Reopen and Recipient Block/Report wiring in `ChatInboxScreen`/`ChatViewModel`; this supersedes the older Section 2 note that those controls were absent. End-to-end CI/device acceptance remains pending.
- Physical device acceptance, full premium UI review, server-authoritative capture-ban policy, Render staging configuration repair, SQLite migration 0014 resolution, FCM setup, Android Key Attestation and the historical Sections 1–11 backlog remain incomplete or blocked as previously recorded. No merge, production migration/deployment or destructive storage operation occurred.
