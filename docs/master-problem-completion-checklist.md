# Current execution checkpoint — 2 December 2026

**Execution order:** Section 1 → Section 12, sequentially, with exact Section/Subsection titles. Do not restart from Section 1 after an isolated error; record the reason once, skip that blocked task, and continue. Nonessential items remain on this master checklist but stay OFF/DEFERRED until the priority core work is complete.

## Section 1 — Owner Profile & Identity
- [x] Removed duplicate Owner name/role from the profile-card header; the shared identity card is the canonical name, role and static avatar.
- [x] Owner/Recipient identity regression and compact-layout tests added; fixed run 817 test-compilation imports in commit `729f7b0f94037480501ea28941c469408bcaf217`.
- [ ] Current-head CI verification BLOCKED: workflow run list has no run for commit `729f7b0f94037480501ea28941c469408`, although the workflow includes `push` on `ui-*`; available GitHub action only reruns a job on its old SHA, not dispatch a fresh current-head run. Do not rerun run 817 against stale source or claim the tests passed.

## Section 2 — Folder-Based PDF Management
- [x] Folder create/rename validation regression added (trimmed names, duplicate name, blank rename).
- [x] Upload progress uses real bounded byte counts; 100% is reserved for confirmed batch success.
- [x] Per-PDF grant and activation-reference mapping regression expanded to three PDFs in one folder.
- [ ] Backend run 540 pending for current folder/storage/performance changes.

## Section 3 — Recipient Folder Interface
- [x] Folder PDF rows show explicit device access status; access issue disables Open and displays the reason.
- [x] Exact activation-reference-to-binding mapping preserved.
- [x] Continuous viewer retry/close, multi-PDF folder open/return, and long-document scroll tests added.
- [ ] Android run 815 pending.

## Section 4 — Owner Folder Dashboard
- [x] Folder/PDF inventory shows PDF count, enabled/disabled state, recipient grant state, and approved-device status.
- [x] Per-folder storage object count and actual object size are mapped by document ID.
- [x] Advanced storage inventory shows Folder name while keeping raw object keys hidden in the default view.
- [x] Upload/delete/rename/move/remove operations refresh the relevant folder/storage inventory.
- [x] Removed duplicate refresh calls: upload/delete/folder assignment rely on one refreshDocuments() cascade instead of repeating folder/storage requests.
- [ ] Android run 815 and backend run 540 pending.

## Section 5 — 24-Hour Access Renewal with Owner Approval
- [x] Expired-session UI explains Owner approval; action label distinguishes Request Renewal from Renew Access.
- [x] Owner renewal notification Open action presents the exact request in an approval dialog.
- [x] Backend regression asserts repeated pending renewal attempts do not duplicate the Owner notification.
- [ ] Android run 815 and backend run 540 pending.

## Section 6 — Notification System
- [x] Recipient notification Open routes renewal notifications to the matching PDF and chat notifications to Chats.
- [x] Owner renewal notification Open routes to the matching approval dialog.
- [x] Duplicate pending-renewal notification regression added.
- [ ] FCM/app-closed push is BLOCKED: Firebase project/config (google-services.json) is absent; do not repeat the prior failed configuration attempt.
- [ ] Android notification permission and physical push acceptance are Owner-run.

## Section 7 — Chat System Remaining Tasks
- Existing core text-chat/request flow remains in scope.
- AI-integrated chat, violation handling/moderation and banning remain OFF/DEFERRED per Owner instruction; retain them on the checklist and do not implement during current core pass.

## Section 8 — Mobile UI, Fonts & Text Layout
- [x] Long Recipient folder titles wrap/ellipsize without pushing the PDF-count pill out of bounds.
- [x] 360dp large-text/dark-theme and 600dp landscape folder/Owner dashboard regression coverage added/expanded.
- [ ] Premium UI redesign and final Owner/Recipient dashboard visual pass remain in the Google AI Studio handoff brief; not complete and must precede final/release APK.
- [ ] Android run 815 pending; keyboard/IME and physical-device acceptance remain Owner-run.

## Section 9 — Protected PDF Viewer
- [x] Continuous vertical list with no Prev/Next/page-jump controls.
- [x] Exact failed-page retry and close-to-caller tests added.
- [x] 250-page fast-scroll and multi-PDF folder open/return tests added.
- [x] Double-tap zoom/reset has an accessible page zoom state and regression test.
- [x] Backend revoke/disabled-device authorization remains enforced by existing tests.
- [ ] Android run 815 pending; low-memory, process restart, long-document and performance acceptance on physical device are Owner-run.

## Section 10 — Owner Session & Access Security
- [x] Existing 24-hour Owner session, encrypted persisted session metadata, RAM-only Recipient token, session revoke/rotation and one-grant/one-device controls remain implemented/tested.
- [ ] Android Key Attestation trusted-root/revocation/challenge validation is BLOCKED/not implemented; do not claim hardware attestation.
- [ ] Reinstall/key-loss/rebind and physical access acceptance are Owner-run.

## Section 11 — Neon, Render & Storage Integration
- [x] Owner folder and document inventory endpoints changed from per-item N+1 reads to bounded batch queries.
- [x] Query-count regression added using three PDFs/grants/devices.
- [x] Storage inventory returns Folder name for registered objects; folder count/size summary maps to real object inventory.
- [x] Neon private uploads bucket upload/list/read was previously verified.
- [ ] Current backend run 540 pending.
- [ ] Render staging remains BLOCKED by the previously recorded Dockerfile/build-context mismatch; no repeated attempt and no production change.

## Section 12 — Android CI & APK Verification
- [x] Android run 815 (46730708047) failed Kotlin compilation: duplicate FolderDeviceDto import and missing Boolean return after upload refresh. Fixed in commit 1590cbdb4a516e7515dec26d9e154fd3786c8c83.
- [x] Android run 816 (46731650523) was cancelled when the current-source refresh cleanup was committed; no result is claimed.
- [ ] Android run 817 (46732378919) remains IN_PROGRESS at Validate Android unit tests for current source head 35ca57981cb7b35baf665738d7a5a6e348afa5fe. The job-log fetch returned BlobNotFound; no completion or APK artifact is claimed. Do not start another run while this one is active.
- [x] Backend run 541 (46731518202) passed current backend tests, dependency/security checks and PostgreSQL 18/SQLite migration validation through 0015; bounded query-count regression passed.
- [x] Backend run 540 failed because a duplicate renewal-test block referenced undefined trusted_private; removed the two erroneous blocks in commit dfb497ea142d28d6400941024181277972af0ffb. Do not rerun run 540.
- [ ] Do not claim current debug APK/artifact until run 815 finishes and artifact verification succeeds.
- [ ] Release/final APK remains gated; physical acceptance, PR merge and production actions are separate and not authorized by this checkpoint.

---

# FolioVault — Remaining Task Checklist

**Updated:** 1 December 2026, Bangladesh time  
**Repository:** `SH55052/foliovault-backend`  
**PR #7:** Draft / Open / Unmerged — `ui-first-messenger-profile-20261201`  
**Current code/test head:** `ec6f8351f4e3d640cf45cc454f7a065a54b24082`

## Completed implementation — removed from active work

- Owner and Recipient UI review: identity/profile, folder inventory, protected document actions, security states, chat controls, and PDF viewer.
- Responsive/accessibility regression coverage: 360dp and 600dp/landscape, dark theme, enlarged text, semantics/content descriptions, Owner header bounds, Recipient folder row bounds.
- Recipient states: empty library, revoked/disabled access, temporary/permanent device-key policy blocks, recovery actions, and assigned-folder item visibility.
- Chat: request accept/reject, report/block/close/reopen, review queues and approve/reject callbacks, notifications, unread/read-receipt paths.
- Folder backend: recipient/device-scoped inventory, per-PDF grant/code creation, atomic multi-PDF assignment/rollback, and safe folder deletion/unassignment.
- Owner batch upload: sequential stop-on-failure, bounded/overflow-safe progress, cancellation propagation/reset, and busy-state lock preventing overlapping batches while retaining sign-out cancellation.
- Backend regression tests for duplicate renewal requests, rejected renewal, rejected chat request, chat message moderation, folder assignment/deletion, and device-bound folder access.

## Verification checkpoint

- Backend validation run **46688472026** passed **78 tests** for the current backend changes, including dependency audit, Bandit and migration checks.
- Android validation run **46692746733** is the current-head verification. It must finish unit tests, debug APK assembly, artifact verification and upload before the Android work is marked verified.
- Android run **46691250428** failed with four newly added UI assertions; those assertions were corrected in commit `ec6f8351f4e3d640cf45cc454f7a065a54b24082`. Do not treat the failed run as current validation.
- Current debug APK artifact is not yet confirmed. Release signing/build has not started.

## Remaining assistant-executable work

- [ ] Complete current Android run **46692746733**. If successful, verify the debug APK artifact and record its SHA-256/size. If it fails, record the exact failure and proceed according to the no-repeat task workflow.
- [ ] Staging validation remains blocked: Render `staging-api` previously failed with `failed to read dockerfile: open Dockerfile: no such file or directory`. The available Render connector does not expose a safe service build-context/Dockerfile update action. Do not change production.
- [x] Folder item-to-grant activation-reference mapping inspected and confirmed: assignment returns each PDF's grant and activation reference; recipient inventory joins the exact grant to its bound device and returns that device's activation reference. Added a regression assertion comparing recipient-folder references to each activation response in commit `230acdefe4fc2a13071b5ad0cb3c49290860a705`. The new assertion still requires CI execution before verification is marked passed.

## Backend PR integration — reviewed, not merged

- PR #4 targets `feature/chat-ai-foundation`; PR #7 targets `fix/core-ux-owner-session-20261130`. Their branches diverged after the common base.
- The read-receipt and capture-policy/migration work from PR #4 has been ported into PR #7 and covered by current backend validation.
- Keep PR #4 and PR #7 Draft/Open/Unmerged. No merge, deployment or production migration without explicit Owner approval.

## Owner-run physical Android acceptance

- [ ] Owner/Recipient activation, one-grant/one-device binding, different-device rejection, key loss/reinstall/restore, session renewal and revocation.
- [ ] Protected PDF continuous scroll/zoom, long files, low-memory behavior, cold/warm render and process restart.
- [ ] Owner upload/storage/history, folder assignment, chat moderation and capture-policy reset.
- [ ] Notifications, keyboard/IME/insets, capture behavior on supported Android versions.
- [ ] 360dp/600dp/landscape, large text, dark theme, screen reader and accessibility review.

## Remaining dependencies and limitations

- [ ] Firebase project/config is absent; FCM push is inactive.
- [ ] Android Key Attestation trusted-root, revocation and challenge verification is not implemented. Do not claim hardware attestation or immutable handset identity.
- [ ] AI runtime remains disabled until age/eligibility, privacy/retention, provider terms, region, safety, multilingual quality and cost gates are reviewed and approved. Never send PDFs, page images, document keys, activation/share codes, tokens, credentials or private keys to AI.
- [ ] Moderation is a reviewed token/phrase filter, not comprehensive coercion/threat/suspicious-link classification.

## Final release gate — not started

- [ ] Only after all assistant-executable pre-APK tasks pass: prepare release/final APK, verify release signing/configuration/integrity and release checklist.
- [ ] Owner completes physical acceptance and separately approves merge/release/deployment.

## Execution rules

- Remove completed tasks from the active list only after implementation and required verification pass.
- On an error, record the exact available reason once, skip that task without repeated retries, and continue independent work.
- One grant = one recipient + one approved cryptographic device key; rebind only through Owner reset/approval. No IMEI or hidden hardware fingerprinting.
- No raw object keys by default, no automatic orphan deletion, and no fabricated upload progress.
