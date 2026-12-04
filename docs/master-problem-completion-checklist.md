# Superseding current UI checkpoint — 4 December 2026

**Canonical repository:** `shadman122001/foliovault-backend`  
**Active branch:** `foliovault-full-ui-redesign-20261204`  
**Active priority:** finish all Owner + Recipient UI/UX implementation before verification. Preserve all Section 1–12 and deferred backlog requirements below.

## Implemented in this UI continuation
- Mutually exclusive Owner/Recipient workspace navigation for phone and tablet. Owner sign-in is a separate entry action; Owner stays in the authenticated workspace until sign-out/session expiry.
- Owner chat notification deep links are gated behind Owner authentication and resume after sign-in.
- Recipient Home dashboard with assigned PDF, unread notification and active-session summaries, recent protected documents and quick access to Library/activation.
- Owner Dashboard navigation, storage quota progress, improved Owner PDF/folder cards, centered Owner sign-in with passphrase visibility, and consistent live Owner photo/default avatar across app identity and messaging.
- Distinct pearl/cool-blue Light and obsidian/warm-gold Dark palettes, warm-gold procedural 3D vault geometry, shared liquid-glass treatments, PDF preparation card and protected-reader toolbar refinements.
- Reconciled the execution ledger, source audit, master checklist, master handoff, current status, UI-first plan, Owner handoff and Google AI Studio design brief.

## Remaining before any verification
- Complete the full source-level comparison and refinement of every Owner and Recipient section, including all folders, upload/progress, activity, storage, profile, inbox/thread, reader and every loading/empty/error/revoked/disabled state.
- Finish compact phone, regular phone, tablet, landscape, large-text, keyboard/IME, semantics, contrast, touch-target and reduced-motion source review.
- Owner visual/device acceptance remains separate and cannot be claimed by code changes.
- **No CI, build, unit test, UI test, Android test or APK operation has been run in this continuation.** Keep every verification gate deferred until the complete UI/UX implementation is finished and the Owner explicitly authorizes final A-to-Z verification.

---

# Current execution checkpoint — 2 December 2026

**Superseding Owner priority (2 December 2026):** Complete the six foundational workstreams before returning to minor UI refinements: (1) full premium Owner/Recipient UI/UX redesign and information architecture; (2) full-screen 3D Vault onboarding with server-authorized unlock; (3) complete protected PDF preparation/reader/performance/recovery; (4) core backend, folder/document assignment, staging integration and device-bound authorization; (5) reliability and security; (6) remaining responsive UI, accessibility and physical-device acceptance. Work sequentially within these workstreams and preserve every existing Section 1–12 requirement below. The previously proposed small UI refinement batch is explicitly deferred until all six workstreams are complete. Do not remove checklist items to reduce counts. Complete implementation/configuration/documentation first; do not run tests, audits, migration validation or CI test stages until the final A-to-Z phase. AI chat, expanded moderation, violation handling and banning remain OFF/DEFERRED but must stay listed.

## Section 1 — Owner Profile & Identity
- [x] Removed duplicate Owner name/role from the profile-card header; the shared identity card is the canonical name, role and static avatar.
- [x] Owner/Recipient identity regression and compact-layout test cases added.
- [x] Run 818 (`46789851483`) on `729f7b0...` failed at `:app:compileDebugUnitTestKotlin`; exact delegated-state import error and cascading unresolved selected-binding properties were identified.
- [x] Added Compose `getValue`/`setValue` imports in fix commit `5b81f157454789141cd3b3fb0efd5e4b77269be7`.
- [x] Historical run 823 failed two Recipient access-state assertions; the follow-up semantic-tag/scroll-target fix was validated by Android run **46813521378**, which completed successfully. Section 1 remains open for the later premium-UI build and final A-to-Z verification.

## Section 2 — Folder-Based PDF Management
- [x] Folder create/rename validation regression added (trimmed names, duplicate name, blank rename).
- [x] Upload progress uses real bounded byte counts; 100% is reserved for confirmed batch success.
- [x] Per-PDF grant and activation-reference mapping regression expanded to three PDFs in one folder.
- [x] Backend validation run **541** (`46731518202`) passed backend tests, dependency/security checks, PostgreSQL 18 and SQLite migration validation through `0015_capture_policy_state`; this covers the folder/storage backend changes already on the branch.
- [x] Folder API regression tests present for create/list/rename, add-document/inventory, delete preserving PDF/grant, per-PDF activation grants, remove preserving grant, device-bound recipient listing and empty-folder assignment rejection.
- [x] Historical Android run **46813521378** completed successfully before the testing freeze. Build-only run **46823527782** uploaded the pre-premium-UI debug APK; unit tests were skipped.

## Section 3 — Recipient Folder Interface
- [x] Folder PDF rows show explicit device access status; access issue disables Open and displays the reason.
- [x] Exact activation-reference-to-binding mapping preserved.
- [x] Continuous viewer retry/close, multi-PDF folder open/return, and long-document scroll tests added.
- [x] Historical Android run **46813521378** completed successfully before the current testing freeze. Latest premium-UI build and final A-to-Z verification remain separate open tasks.

## Section 4 — Owner Folder Dashboard
- [x] Folder/PDF inventory shows PDF count, enabled/disabled state, recipient grant state, and approved-device status.
- [x] Per-folder storage object count and actual object size are mapped by document ID.
- [x] Advanced storage inventory shows Folder name while keeping raw object keys hidden in the default view.
- [x] Upload/delete/rename/move/remove operations refresh the relevant folder/storage inventory.
- [x] Removed duplicate refresh calls: upload/delete/folder assignment rely on one refreshDocuments() cascade instead of repeating folder/storage requests.
- [x] Historical Android run **46813521378** completed successfully before the current testing freeze; backend run 541 passed its then-current validation.

## Section 5 — 24-Hour Access Renewal with Owner Approval
- [x] Expired-session UI explains Owner approval; action label distinguishes Request Renewal from Renew Access.
- [x] Owner renewal notification Open action presents the exact request in an approval dialog.
- [x] Backend regression asserts repeated pending renewal attempts do not duplicate the Owner notification.
- [ ] Final A-to-Z test verification is deferred; historical backend run 541 passed its then-current validation.

## Section 6 — Notification System (in-app bell + Android system push)
- [x] Recipient notification bell/inbox and Owner notification bell/inbox remain in-app surfaces; notification Open routing is preserved.
- [x] Android app declares POST_NOTIFICATIONS, creates a dedicated FolioVault access-update channel, requests runtime notification permission on Android 13+, and includes an FCM message receiver that displays server-originated messages in the Android system tray. These source changes are committed but require a build-only CI pass before they are considered compile-verified.
- [x] Backend FCM token foundation added: new `FcmDeviceToken` table stores token ciphertext encrypted with AES-256-GCM and associated data binding it to the approved device + grant; authenticated proof-of-possession recipient endpoints register/rotate and unregister tokens; token digest uniqueness prevents one token being registered to multiple devices. Migration `0017_fcm_device_tokens` added. **Not compile/test/migration-verified yet.**
- [x] Android integration now retrieves the current Firebase Messaging token when recipient bindings initialize and after a new grant is activated, then registers it through the repository's existing device-key proof-of-possession signed request. Refreshing the current token at app launch covers token rotations while the app was inactive; compile/device verification remains pending.
- [x] Added secret-backed Firebase FCM HTTP v1 sender (service-account OAuth assertion; no token/credential logging) and recipient grant delivery helper. Owner-approved/rejected renewal decisions now enqueue best-effort background system pushes to the matching recipient grant after the DB commit.
- [x] Added durable PostgreSQL-backed schedule jobs for 10-minute, 5-minute and expiry notifications when a device is activated or renewed; stale jobs are invalidated against the current server expiry. Added a separate worker command that persists the in-app notification and continues daily reminders while the access remains expired. **Code added; no build/test/migration validation run yet.**
- [x] Added encrypted Owner FCM token storage/migration, Owner-session-authenticated token registration endpoint, Android OwnerViewModel registration after session restore/sign-in, and Owner system push dispatch for newly created renewal requests. Code is committed but not compile/test-verified.
- [ ] FCM project/service-account secrets and an actual Render Background Worker must be configured by Owner; app-closed physical delivery remains unverified. Owner token refresh/pruning and end-to-end notification acceptance remain in final A-to-Z/physical acceptance.
- [ ] App-closed/background system push remains BLOCKED until Firebase project configuration (google-services.json) and backend FCM service credentials are supplied and configured. Do not repeat the prior failed configuration attempt; keep secrets out of Git.
- [x] Durable/deduplicated PostgreSQL scheduling for 10-minute and 5-minute warnings, expiry, and once-daily post-expiry reminders is implemented in `backend/app/notification_worker.py`; jobs are grant/device/expiry-scoped and stale expiry jobs are cancelled. Worker backfills existing grants and avoids sending stale 10m/5m warning labels. **Not run or deployment-verified; Owner must provision the Render Background Worker and Firebase secrets.**
- [ ] Owner/Recipient physical permission prompt, Android system-tray delivery, tap/deep-link routing, background/terminated-app delivery, and device acceptance are Owner-run after the final APK.

## Section 7 — Chat System Remaining Tasks
- Existing core text-chat/request flow remains in scope.
- AI-integrated chat, violation handling/moderation and banning remain OFF/DEFERRED per Owner instruction; retain them on the checklist and do not implement during current core pass.

## Section 8 — Mobile UI, Fonts & Text Layout
- [x] Long Recipient folder titles wrap/ellipsize without pushing the PDF-count pill out of bounds.
- [x] 360dp large-text/dark-theme and 600dp landscape folder/Owner dashboard regression coverage added/expanded.
- [x] Code-level premium UI pass completed at the end of the non-test work: shared premium workspace hero for Owner, Recipient library and Chats; refined status chips/cards and Owner overview metrics. [ ] Latest UI edits still need final A-to-Z compile/test and Owner visual/device acceptance before release.
- [x] Historical Android run **46813521378** completed successfully. Latest premium-UI build, keyboard/IME and physical-device acceptance remain pending.

## Section 9 — Protected PDF Viewer
- [x] Continuous vertical list with no Prev/Next paging buttons; direct navigation is provided by the bounded Go to page dialog and page-range slider.
- [x] Exact failed-page retry and close-to-caller tests added.
- [x] 250-page fast-scroll and multi-PDF folder open/return tests added.
- [x] Double-tap zoom/reset has an accessible page zoom state and regression test.
- [x] Backend revoke/disabled-device authorization remains enforced by existing tests.
- [x] Historical Android run **46813521378** completed successfully. Latest premium-UI build and low-memory, process restart, long-document and performance acceptance on physical device remain pending.

## Section 10 — Owner Session & Access Security
- [x] Existing 24-hour Owner session, encrypted persisted session metadata, RAM-only Recipient token, session revoke/rotation and one-grant/one-device controls remain implemented/tested.
- [ ] Android Key Attestation trusted-root/revocation/challenge validation is BLOCKED/not implemented; complete only after trusted verifier hosting, production signing identity, and supported-device policy are selected. Do not claim hardware attestation.
- [ ] Reinstall/key-loss/rebind and physical access acceptance are Owner-run.

## Section 11 — Neon, Render & Storage Integration
- [x] Owner folder and document inventory endpoints changed from per-item N+1 reads to bounded batch queries.
- [x] Query-count regression added using three PDFs/grants/devices.
- [x] Storage inventory returns Folder name for registered objects; folder count/size summary maps to real object inventory.
- [x] Neon private uploads bucket upload/list/read was previously verified.
- [x] Historical backend run 541 passed its then-current backend suite and migration/security stages; no backend tests are being run during the current freeze.
- [x] Render staging service is Live on separate Neon staging project `foliovault-staging`; private Neon Object Storage `uploads` bucket and staging config are connected. **Staging DB remains at migration 0015_capture_policy_state while source migration head is 0020_reader_presence**; apply/validate the remaining migrations only in the final authorized A-to-Z staging phase. This is staging only; no production change.

## Section 12 — Android CI & APK Verification
- [x] Run 818 (`46789851483`, source `729f7b0...`) failed unit-test compilation; exact Kotlin errors are documented in Section 1.
- [x] Corrected Compose state delegate imports in commit `5b81f157454789141cd3b3fb0efd5e4b77269be7`.
- [x] Historical Android run **46813521378** completed successfully. Build-only run **46823527782** verified and uploaded a pre-premium-UI debug APK. Latest UI commit still needs a build and final acceptance.
- [ ] Release/final APK remains gated; physical acceptance, PR merge and production actions are separate and not authorized by this checkpoint.

---

# FolioVault — Remaining Task Checklist

**Updated:** 2 December 2026, Bangladesh time  
**Testing policy:** all testing/audits/migration validation are frozen until final A-to-Z testing. CI workflow stages are gated accordingly.  
**Repository:** `SH55052/foliovault-backend`  
**PR #7:** Draft / Open / Unmerged — `ui-first-messenger-profile-20261201`  
**Current code/test head:** `3da37e2867b018b2bfab89acaebf0354459a9b02`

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
- Android validation run **46811785465** failed two access-state UI assertions. Follow-up commit `1f6c817` adds stable semantic test tags and scroll-targeted assertions; run **46813521378** must complete unit tests, debug APK assembly, artifact verification and upload before Android work is marked verified.
- Android run **46691250428** failed with four newly added UI assertions; those assertions were corrected in commit `ec6f8351f4e3d640cf45cc454f7a065a54b24082`. Do not treat the failed run as current validation.
- Current debug APK artifact is not yet confirmed. Release signing/build has not started.

## Remaining assistant-executable work

- [x] Debug APK assembled, verified and uploaded in run **46814806387**. Its tests ran before the current testing freeze; no additional test run is authorized until final A-to-Z.
- [x] Render staging Dockerfile/build-context issue resolved; staging service is Live and connected to separate Neon staging project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket configured.
- [ ] Staging integration/authorization/PDF roundtrip verification remains deferred until final A-to-Z testing.
- [x] Folder item-to-grant activation-reference mapping inspected and confirmed: assignment returns each PDF's grant and activation reference; recipient inventory joins the exact grant to its bound device and returns that device's activation reference. Added a regression assertion comparing recipient-folder references to each activation response in commit `230acdefe4fc2a13071b5ad0cb3c49290860a705`. The new assertion still requires CI execution before verification is marked passed.

## Backend PR integration — reviewed, not merged

- PR #4 targets `feature/chat-ai-foundation`; PR #7 targets `fix/core-ux-owner-session-20261130`. Their branches diverged after the common base.
- The read-receipt and capture-policy/migration work from PR #4 has been ported into PR #7 and covered by current backend validation.
- Keep PR #4 and PR #7 Draft/Open/Unmerged. No merge, deployment or production migration without explicit Owner approval.

## Owner-run physical Android acceptance

- [ ] Owner/Recipient activation, one-grant/one-device binding, different-device rejection, key loss/reinstall/restore, session renewal and revocation.
- [ ] **Final A-to-Z acceptance:** protected PDF continuous scroll/zoom, long files, low-memory behavior, cold/warm render and process restart. Source implementation is complete; this is runtime/physical validation only.
- [ ] Owner upload/storage/history, folder assignment, chat moderation and capture-policy reset.
- [ ] Notifications, keyboard/IME/insets, capture behavior on supported Android versions.
- [ ] 360dp/600dp/landscape, large text, dark theme, screen reader and accessibility review.

## Remaining dependencies and limitations

- [ ] Firebase project/config is absent; FCM push is inactive until Owner provides Firebase configuration.
- [ ] Android Key Attestation trusted-root, revocation and challenge verification is not implemented; requires approved trusted verifier hosting, production signing identity and supported-device policy. Do not claim hardware attestation or immutable handset identity.
- [ ] AI runtime remains disabled until age/eligibility, privacy/retention, provider terms, region, safety, multilingual quality and cost gates are reviewed and approved. Never send PDFs, page images, document keys, activation/share codes, tokens, credentials or private keys to AI.
- [ ] Moderation is a reviewed token/phrase filter, not comprehensive coercion/threat/suspicious-link classification.

## Final release gate — not started

- [ ] Only after all assistant-executable pre-APK tasks pass: prepare release/final APK, verify release signing/configuration/integrity and release checklist.
- [ ] Owner completes physical acceptance and separately approves merge/release/deployment.

## Execution rules

- Testing freeze: do not run tests, audits, security scans or migration validation until the final A-to-Z phase. Use `.github/workflows/final-a-to-z-verification.yml` only when the Owner explicitly authorizes final testing.
- Remove completed tasks from the active list only after implementation and required verification pass.
- On an error, record the exact available reason once, skip that task without repeated retries, and continue independent work.
- One grant = one recipient + one approved cryptographic device key; rebind only through Owner reset/approval. No IMEI or hidden hardware fingerprinting.
- No raw object keys by default, no automatic orphan deletion, and no fabricated upload progress.


## Current execution checkpoint — 2 December 2026, 12:21 Bangladesh time

- **Owner instruction:** complete all non-testing work first; run the complete A-to-Z test phase only at the end. No new unit/integration tests, audits, security scans, or migration validation were started in this checkpoint.
- The Android and backend validation workflows are configured so test stages run only through explicit final-verification dispatch/call with `run_final_tests=true`. The final orchestrator defaults to `false` and runs backend before Android.
- Android run **46823527782** completed successfully as build/artifact-only: APK verified and uploaded; unit-test and test-report steps were skipped.
- Current PR head: `35a1c42b5c9dabc726d42e629e2a0337bb41bff7`; PR #7 remains Draft/Open/Unmerged.
- Render staging is Live on separate Neon staging project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket. This is staging only.
- Remaining non-testing blockers/dependencies: Firebase config for FCM; approved trusted verifier/signing/device policy for full Key Attestation; Google AI Studio premium UI design output/review; Owner physical Android acceptance. AI chat, extended moderation/violation handling and banning remain OFF/DEFERRED in the checklist.
- No merge, release APK, production deployment/migration, production secret change, or destructive storage cleanup is authorized.


## Superseding checkpoint — 2 December 2026, after non-test implementation + premium UI pass

- Owner instruction: complete all non-testing work first; perform one comprehensive A-to-Z test phase at the end. No new tests, audits, security scans or migration validation were started during this continuation.
- Android run **46823527782** completed successfully as a **build/artifact-only** run: debug APK assembled, artifact verified and uploaded; unit-test and test-report steps were **skipped**. Artifact: `foliovault-debug-apk`, 21,486,765 bytes, SHA-256 `d8560083abd56561ee3a3665646902386ee16e5dda6e3fce88c3a95cd8d617f3`. [Actions run](https://github.com/SH55052/foliovault-backend/actions/runs/46823527782). This artifact is from commit `2a3292ea16b9f8b748c4fd050c23173650d6e7c9`, before the premium UI edits; it is not the latest UI build or a release APK.
- **Premium UI code pass completed last:** shared premium workspace hero added to Owner, Recipient library and Chats; Owner dashboard actions simplified around the hero; status chips/cards refined; Owner overview metric tiles polished. Changes are committed on PR #7. The latest UI edits have not been compiled or visually/device verified yet; that belongs in the final A-to-Z phase.
- PR #7 remains Draft/Open/Unmerged. No merge, release APK, production deployment/migration, production secret change or destructive storage action.
- Staging remains Live on separate Neon project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket. Staging roundtrip/integration validation is deferred to final A-to-Z.
- External/Owner dependencies: Firebase config for FCM; approved trusted verifier/signing identity/device policy for full Key Attestation; Owner physical Android acceptance. AI chat, extended moderation/violation handling and banning remain OFF/DEFERRED.


## Documentation correction — 2 December 2026

- Superseded stale references to Android run 823 / run `46813521378` being pending: run `46813521378` had completed successfully before the current testing freeze.
- Confirmed build-only run `46823527782` completed successfully and uploaded the pre-premium-UI debug APK; unit-test/report steps were skipped in that run.
- Current PR #7 head is `35a1c42b5c9dabc726d42e629e2a0337bb41bff7` (Draft/Open/Unmerged). Latest premium UI code is committed but has not yet been built or visually/device verified.
- All final A-to-Z tests remain deferred; no new testing was started while correcting this checklist.


## Final non-test continuation — 2 December 2026

- Premium UI code pass is complete for the assistant-executable scope: Owner, Recipient library and Chats use the shared premium workspace hero; Owner action row and overview metrics are refined; status chips/cards have subtle borders/elevation; hero titles are marked as accessible headings.
- Latest UI commit: `debd0481f4197330e860e71a7c14472e7fc66572`. No tests were run. A build-only Android CI run should compile/package the latest UI; final visual/device verification remains in the A-to-Z phase.
- Build-only run **46823527782** succeeded for the earlier pre-premium-UI commit; its unit-test/report steps were skipped. Do not treat that APK as the latest UI build or release APK.
- Documentation has been corrected to remove stale "run 46813521378 pending" and "no APK" claims. Historical run `46813521378` succeeded before the current freeze.
- Current PR #7 head after the latest documentation checkpoint: `aec167407971ad5dba41910217fe8513660fb5f0`; Draft/Open/Unmerged.
- Non-test work is complete to the extent possible without Owner/external inputs. Remaining blockers: Firebase config for FCM; approved verifier/signing/device policy for complete Key Attestation; Owner physical Android acceptance; final A-to-Z testing. AI chat, extended moderation/violation handling and banning remain OFF/DEFERRED.
- No merge, release APK, production deployment, production migration, secret rotation or destructive storage action was performed.


## Owner priority reset — 2 December 2026 (supersedes older UI-first notes)

### P0 — Complete premium product UI/UX before remaining server backlog
- Replace the current fragmented/cluttered screen structure with one coherent, clean, premium commercial-app design system; this is a complete information-architecture and visual/interaction redesign, not a few cosmetic cards.
- Redesign Owner and Recipient dashboards/library, navigation, profile/avatar, upload, folders, storage, notifications, Messenger inbox/thread and protected PDF reader. Remove unnecessary visible sections and avoid adding deferred features to the active UI. Preserve previously accepted overflow/layout fixes.
- Owner upload must show truthful byte-based upload progress plus clear uploading/processing/ready/failed states.
- Complete the incomplete folder workflows and ensure folder membership, document/grant mapping, and owner/recipient views remain coherent.

### P0 — Full-document PDF preparation before Reader
- Recipient Open must start a server-side full-document preparation job: watermark/render every page before opening the reader. The reader must not progressively trigger page generation during reading.
- Show a premium preparation/loading screen. Display a numeric percentage only when backend progress is real and measured; otherwise show indeterminate progress. Open only after all pages are prepared and verified ready.
- Add bounded automatic retries with backoff for transient page-render failures, retry only failed page work where safe, and prevent duplicate/inconsistent prepared output. Exhausted retries must produce a clear recoverable error.
- Reader is read-only and reading-focused: clean professional layout, zoom in/out, page-specific zoom, page navigation, smooth continuous reading and a reading-break mode. Do not add PDF editing tools.

### P1 — Remaining backend/server work
- After P0 UI, full-PDF readiness/retry, upload and folder work, continue all remaining assistant-executable server tasks from this master checklist.
- External dependencies (Firebase configuration, approved attestation verifier/signing/device policy, Owner physical acceptance) remain clearly marked as Owner-blocked; do not claim complete.

### Deferred feature set — keep in master checklist, not current UI
- AI auto-reply/AI chat, expanded violation/moderation and banning, and other extra features remain OFF/DEFERRED until the main product experience and server backlog are complete. Do not delete their checklist scope.

### Final verification
- No interim test runs. Perform the complete A-to-Z testing phase only after all non-test implementation work is finished, as explicitly instructed by Owner.
- Report code changes, build status, test status and physical/device acceptance separately. Never call code/build completion visual or device acceptance.
- PR remains Draft/Open/Unmerged; no production deployment, merge, release, production secret change or destructive storage operation without explicit approval.



## Execution checkpoint — 2 December 2026 (implementation in progress; not final verified)

### Implemented in the continuation branch (not yet synced to PR #7)
- Added bounded backend retries for transient renderer capacity/timeouts and worker render failures, plus bounded Android retries for transient page-fetch/preparation API failures.
- Added Alembic revision `0016_pdf_preparation` and persisted preparation state scoped to document + recipient grant + approved device.
- Added full-document preparation worker: decrypts the source server-side, watermarks/renders every page, encrypts each prepared page with AES-GCM bound to document/grant/device/activation reference/page, and stores artifacts in private object storage. The API reports measured page-count progress and only serves page images after the job is READY.
- Added authenticated start/status endpoints, restart recovery on authenticated status polling, and prepared-page retrieval. Revocation/disable/delete paths attempt scoped prepared-artifact cleanup.
- Android Recipient Open now waits for preparation progress to reach READY, then loads the first prepared page before revealing the Reader. Added a premium preparation/retry screen.
- Reader controls now include page-scoped zoom in/out and Reading Break mode; system Back resumes reading from Break mode.
- Owner workspace now separates Overview, Documents, Activity, and Storage; the Documents workspace separates Folders and PDFs. AI auto-reply is no longer shown in the active Owner UI but remains in the deferred feature scope.
- Recipient workspace now separates Library and Notifications; duplicate chat cards were removed from the library because chat remains in the dedicated Chat area. Unfiled documents are separated from folder-assigned documents.
- App defaults to the clean light editorial theme rather than inheriting the device's near-black system theme.
- Added/updated backend test code for readiness gating and prepared-page encryption/scope. **No tests have been run**, per Owner instruction.

### Verification and blockers
- Android build-only run **46829608704** succeeded for the earlier Reader-toolbar commit `fc8ccc90`; its unit-test stage was skipped. It does **not** verify the continuation branch changes listed above.
- The continuation branch has not yet been built or tested, and no physical-device visual acceptance has occurred.
- New migration head is `0016_pdf_preparation`. The backend validation workflow still contains its old hard-coded `0015_capture_policy_state` head assertion. Attempted workflow-file update was blocked by repository-tool safety; this must be corrected before final A-to-Z migration validation.
- Continuation branch: `work-continuation-pdf-prep-20261202`. PR #7 remains Draft/Open/Unmerged until the continuation is safely synced; no production deployment or release performed.

### Next work
- Review/fix static issues in the continuation code without running tests.
- Continue premium UI cleanup and remaining folder/server implementation.
- Sync continuation to the existing PR branch only after the active build run is finished.
- Run complete A-to-Z testing only after all non-test implementation is complete and the migration-head assertion is updated.


## Follow-on implementation checkpoint — 2 December 2026

- Full-PDF preparation now resumes from the last persisted successfully stored page after a failed page or process restart; the progress value is based on persisted page completion. Access is rechecked before/after rendering and before marking READY. Disable/revoke/delete paths invalidate preparation state and purge scoped encrypted artifacts where possible.
- The Android preparation flow now retries transient start/status API failures, waits for server READY, fetches the first prepared page while the preparation screen remains visible, and only then reveals the Reader. A bounded network retry was added to protected page retrieval.
- Reader now has page-specific zoom controls, direct “Go to page” navigation, and Reading Break mode; system Back from Break resumes reading.
- Owner workspace has Overview/Documents/Activity/Storage tabs; the Documents area has Folders/PDFs sub-tabs and folder list/detail navigation. Folder action buttons wrap into separate rows on narrow screens. Unfiled PDF-to-folder assignment was preserved.
- Recipient workspace has Library/Notifications tabs and folder list/detail navigation. Foldered PDFs are shown inside their selected folder; unfiled PDFs remain in the library. Duplicate chat cards were removed from the library because Chat is a dedicated top-level workspace.
- Added a branded Owner avatar card and made the clean light editorial palette the default. Existing upload progress and its busy/processing indicator are preserved.
- PR #7 was fast-forwarded to checkpoint commit `cc4fc0ec38beca750893fa52671661279ba668a6`; Android build-only run `46831580036` is still active for that checkpoint. The continuation branch contains additional changes after that commit and must not be pushed to PR #7 until that run finishes.
- The continuation code has not been built or tested yet. No final A-to-Z tests or physical-device acceptance have been performed.
- **Blocked repository action:** updating `.github/workflows/backend-validation.yml` from expected Alembic head `0015_capture_policy_state` to `0016_pdf_preparation` was rejected by the GitHub tool's safety check. Do not run final migration tests until that assertion is updated through an authorized repository edit.


## Latest continuation details — implementation remains unverified

- Preparation retries now also cover transient private-object-storage reads/writes. The persisted page count resumes at the last successful page rather than re-rendering completed pages. Progress is page-completion-based, not an estimated timer.
- Prepared artifacts are invalidated on Owner disable/revoke/delete; cleanup is scoped by document/grant/device. The worker rechecks authorization before storing and before READY. Prepared page retrieval no longer renders on demand.
- Reader has direct page-jump dialog in addition to zoom and Break mode. First page is fetched behind the preparation screen before Reader display.
- Owner folder workspace now has a folder-list/detail view and retains the move-unfiled-PDF workflow without wide overflowing button rows. Recipient folders also have list/detail navigation. Recipient Chat is kept in its dedicated top-level workspace rather than duplicated in the library.
- Added renderer retry tests and prepared-page encryption/scope tests, and updated existing API tests to prepare the full PDF before expecting page access. **These tests remain unrun** until the final A-to-Z phase.
- Latest continuation commits are on `work-continuation-pdf-prep-20261202`; PR #7 has not yet been advanced past checkpoint `2cb4ba02a26643a41c02548aad13be3a1ce91129` because its Android build-only run `46832707483` is still active. Do not push to the PR branch until that run completes.
- Migration workflow head assertion remains blocked from editing by the GitHub tool safety check (`0015_capture_policy_state` must be changed to `0016_pdf_preparation` before final backend migration tests).


## Build feedback — 2 December 2026

- Android build-only run `46832707483` failed at Kotlin compilation because recipient folder navigation referenced `openedRecipientFolderId` without declaring its remembered state. Added the missing state on continuation commit `26a99809c9728af12460a54f035d2150dd0d3258`.
- This was a build failure, not a test run. Unit tests remain deferred. The corrected continuation must be built again after the active run is finished.


## Superseding branch/build status — 2 December 2026

- PR #7 was fast-forwarded through corrected continuation commit `b4ecb2fe9a7cc05ba7f1dbc26404e42f3932f5bc`. Android build-only run `46833607543` is currently active for this head; do not update PR #7 again until it finishes.
- The prior build failure `46832707483` was due solely to the missing `openedRecipientFolderId` state declaration. The state fix `26a99809c9728af12460a54f035d2150dd0d3258` is included in `b4ec...`.
- No tests have run in this implementation phase. The active workflow's unit-test stage remains deferred/skipped by the final-testing gate.
- Earlier checkpoint statements naming PR head `cc4fc...` or `2cb4...` are historical; the current PR head is `b4ec...`.


## Latest verification and continuation — 2 December 2026

- Android build-only run `46833607543` on PR head `b4ecb2fe9a7cc05ba7f1dbc26404e42f3932f5bc` succeeded: `assembleDebug`, APK artifact verification, and artifact upload succeeded. Android unit tests were skipped by the final-testing gate. This is a build success, not visual/device acceptance.
- The continuation branch is ahead of that built PR head. Additional backend changes reserve 100% progress for the committed READY state, use a thread-safe preparation task registry across TestClient event loops, and retain the document ID safely for post-delete artifact cleanup. These changes still need a build-only run after sync.
- Current continuation branch head: `b879d675637a6b2121fca2e45654226ad3cfa7e1`. PR #7 remains Draft/Open/Unmerged; no merge/release/production deployment performed.
- No tests/audits/migration validation have been run in this implementation phase. Final A-to-Z testing remains deferred.
- The backend workflow's migration-head assertion update remains BLOCKED by repository-tool safety: `.github/workflows/backend-validation.yml` still expects `0015_capture_policy_state`, while the new migration is `0016_pdf_preparation`. This needs an authorized repository edit before final backend validation.


## Debug APK artifact and build evidence — 2 December 2026

- Android build-only run `46833607543` succeeded for commit `b4ecb2fe9a7cc05ba7f1dbc26404e42f3932f5bc`; assemble, artifact verification, and upload succeeded; unit tests were skipped.
- GitHub artifact `15581286862` (`foliovault-debug-apk`) was downloaded and verified as an Android APK. SHA-256: `742baaca6aef753399f71ad685e457d1a384795ee463239c771c7e2286b900a8`.
- The Android source did not change after `b4ec...`; the later continuation commits are backend/docs only. Therefore this artifact covers the current Android UI/PDF preparation client code. Physical device installation and visual acceptance remain pending.
- Current PR/continuation head: `ed46e3154b773b03ba51512702928a0693ee37d1`. Backend-only changes after the successful Android build remain untested until final A-to-Z.



## Owner-confirmed product redesign requirements — 2 December 2026 (supersedes any prior visual direction)

### P0 — Full UI replacement; previous UI is not the base
- The current UI is explicitly **not accepted as final**. Small visual updates, extra cards, or new features placed into the old screen structure do not satisfy the requirement.
- Replace the existing UI/UX with a coherent, enterprise/commercial-grade FolioVault design system, navigation architecture, layouts, interaction patterns, branding and logo. Treat this as a complete redesign, not a polish pass.
- Visual target: polished international consumer-product quality comparable to highly refined mainstream apps; attractive, colorful, organized, premium, readable and consistent—not generic admin panels or clutter.
- Light mode: clean white/light surfaces with deliberate, coordinated color accents and strong hierarchy. Dark mode must be designed to the same quality with its own harmonious colors and surface hierarchy; do not simply invert the light theme.
- Redesign Owner and Recipient dashboard/workspaces, navigation, profile/avatar, folders, document library, upload/progress, notifications, storage, chat inbox/thread and PDF Reader. Remove old UI patterns that conflict with the new design.
- Do not claim visual completion from a successful compile. Require owner visual/device acceptance.

### P0 — Full-screen 3D digital vault onboarding
- After server URL setup, present a dedicated full-screen vault experience—not a popup, dialog, flat card or small vault illustration.
- The primary screen object is a realistic, premium, bank-style **3D vault door**, with a digital display/keypad integrated into the vault itself.
- User enters the existing server-generated one-time activation code on the vault's integrated digital keypad. This is the only server-verified credential currently approved; do not invent a separate reusable passcode/setup API. Only after the server accepts the code and returns the device-bound binding may the vault animate open and reveal identity.
- After verification, show the vault label, a non-secret vault/activation reference and the person/device assignment. Never reveal private assignment labeling before successful verification; never display or retain the consumed one-time activation code in the reveal.
- On entering the vault, show folder navigation when the assigned content is foldered; otherwise open the single assigned document view.
- Preserve existing server authorization, recipient/device binding and security contracts; this UI does not replace server-side validation.

### P0 — PDF reader night/bedtime reading
- Add a real Bedtime/Night Reading mode for low-light reading: surrounding reader chrome/background becomes dark and the PDF page/text is presented with a comfortable warm, luminous reading appearance.
- The mode must remain readable and visually controlled, not merely a generic dark-theme toggle. Preserve read-only access and protected-page handling.
- Keep all previously approved PDF requirements in scope: complete server-side document preparation and watermarking before Reader opens; truthful measured progress; retry/recovery; polished reader; continuous reading; page-specific zoom; direct page navigation where applicable; Reading Break mode; and remaining previously recorded PDF features.
- The user mentioned examples only as reminders, not as an exhaustive feature list. The existing master checklist and prior PDF requirements remain binding.

### Deferred features (retain, do not activate)
- AI-integrated chat/AI auto-reply, expanded violation/moderation handling and banning remain OFF/DEFERRED until core UI, PDF, folders and server work are complete. Do not delete their checklist entries.
- Bedtime/Night Reading and the 3D vault onboarding are **not** deferred; they are required core product work.


## Owner's A-to-Z execution directive — 2 December 2026

- The owner requires all assistant-executable work to be completed before returning a final deliverable. Do not send intermediate completion reports or interim APK download links.
- Historical status superseded on 2 December: Point 1's assistant-executable full Owner/Recipient UI source implementation has now been closed for sequencing. Point 2 is active; the current procedural OpenGL ES vault source includes interactive 3D geometry, integrated keypad/display, server-authorized reveal and reader flow, but still requires further implementation/runtime/physical visual acceptance. Bedtime/Night Reading remains required in the PDF workstream and must not be marked complete until the final acceptance pass.
- PR #7 remains Draft/Open/Unmerged. Its title and body were updated to state the complete release gate and explicitly prohibit an interim APK. No merge/release/production action is authorized.
- Latest documentation commit: `fc9e6fa13379afe4e832e67f47582d46ac2418ae`. No Android code was changed in that commit; no new APK was built or offered.
- Work cannot run in the background after the active ChatGPT turn ends. Do not represent a future/background completion as guaranteed. Continue only with tasks that can actually be executed and verified in the active session, and never label blocked or unimplemented work as complete.


## Additional Owner-approved access monitoring, renewal and violation policy — 2 December 2026

These are additional requirements. They do **not** replace, reduce, or reorder the previously approved full UI redesign, 3D vault, PDF preparation/reader, folder, server, security, reliability or final acceptance work. Keep all prior checklist items.

### P0/P1 — Owner live access monitoring and grant countdown
- Owner dashboard must list each recipient/device/document (or assigned folder grant) and its access state: actively viewing in the protected PDF reader, not currently viewing, expired, revoked/blocked, and last-seen/connection status.
- Implement server-authoritative reader presence using authenticated heartbeat/session state. Show active only while the server has a fresh heartbeat; after connection loss, mark stale/last seen rather than claiming the recipient is still reading.
- Show each grant's remaining time as a live countdown and its exact expiry date/time, using the server's canonical expiry timestamp and the owner's local timezone for display.
- A grant remains valid for the agreed 24-hour window. Countdown/presence display must not extend access; authorization is always checked server-side.
- [x] Reader-presence table and authenticated recipient heartbeat endpoint added; Android sends a session-bound heartbeat every 15 seconds while the protected reader is open and clears presence on pause/close. Server Owner document summaries calculate active only from a heartbeat within 45 seconds and unexpired/non-revoked access.
- [x] Owner bound-device UI displays active/not-active reader status, last reader heartbeat, exact expiry, and remaining-time countdown; OwnerViewModel refreshes access-monitoring document summaries every 15 seconds.
- [ ] Code is not yet compile/test/device-verified. Final physical acceptance must confirm heartbeat stops on pause/close/process death, stale status after lost network, countdown accuracy and timezone presentation.

### P0/P1 — Recipient renewal request and expiry reminders
- Recipient can request renewal for the specific PDF/document or assigned folder grant. Owner receives a renewal request and can approve or decline; approval creates a new server-authorized 24-hour grant according to the established access policy. A request alone must not extend access.
- Send an in-app notification (and supported OS notification where permission is granted) shortly before expiry; support 10-minute and 5-minute warning thresholds. Avoid duplicate warnings for the same grant/threshold.
- At expiry, immediately revoke server access and notify the recipient that the document/folder has expired and renewal is required.
- If the owner has not renewed/regranted and the recipient has not renewed access, send a once-per-day expired reminder until renewal, revocation or permanent restriction. Keep reminders deduplicated and respect notification permissions/preferences.
- Owner can see request status and the grant's expiry/renewal history.

### P0/P1 — Escalating screenshot/screen-capture violation enforcement
- Preserve Android protected-window screenshot/screen-recording prevention (including FLAG_SECURE where applicable). Do not claim the app can reliably detect every attempted screenshot: Android OS/device versions may block capture without delivering a dependable attempt event. Use supported platform signals only and record detection limitations accurately.
- When a screen-capture violation is reliably detected, record a server-side event scoped to the recipient, approved device and grant. First detected violation: show a clear warning explaining that another detected attempt will cause a temporary device restriction.
- Second detected violation: server blocks protected-content access on that approved device for the configured temporary period (owner/product policy may select 3 or 7 days; preserve the user's stated one-week/three-day policy choice). The app may still launch and show the restriction/appeal status, but protected server content and APIs must deny access.
- Third detected violation: permanent server-side ban for the recipient/device according to the violation policy. Denial must be enforced by the backend, not merely hidden or disabled UI.
- Restriction/ban must be device-bound and tamper-resistant; reinstalling or clearing app data must not bypass server enforcement. Preserve audit history and provide owner-visible violation/restriction status.
- Keep broader violation handling/moderation and banning marked OFF/DEFERRED until the core UI, PDF, folders and server work is complete; do not delete this requirement. When activated, implement this specified staged policy with clear notice and auditable server enforcement.



## Live continuation checkpoint — 2 December 2026

- **Current PR #7 head:** `65bfcbf826230ef57bc66d7660de0ff627126c56` — Draft/Open/Unmerged. No merge, release or production deployment.
- **Latest committed work in this continuation:** Android declares `POST_NOTIFICATIONS`, creates the FolioVault access-update notification channel and requests Android 13+ runtime permission; Firebase Messaging dependency alias and app dependency were added; `FolioVaultMessagingService` was added to display incoming FCM payloads in Android's system tray.
- **Verification state:** no workflow run is associated with this exact head yet. These notification Android changes are not compile-verified. Earlier successful build artifacts are from older commits and must not be treated as verification of this head.
- **Next implementation tasks:** device-bound FCM token registration/refresh and secure persistence; backend FCM sender/configuration; durable scheduled/deduplicated expiry warnings and reminders; notification deep-link routing; complete Owner live reader presence and grant countdown; finish remaining core UI/backend/security tasks before final A-to-Z verification.
- **Owner-required setup, parked without blocking independent work:** Firebase project/app configuration and server credentials; keep all secrets out of Git. Later physical Android permission and app-closed system push acceptance.
- Continue from this checkpoint; do not restart the checklist from Section 1. Preserve all previous checklist items and deferred features.


## Live continuation checkpoint — 2 December 2026, current code head

- **PR #7 head:** `6788aa3b45282c886dbe6ff3b49fc9c7bf8b6558` (Draft/Open/Unmerged). No merge, release or production deployment.
- Added encrypted per-approved-device FCM token persistence and proof-of-possession authenticated register/rotate/unregister endpoints. Added Alembic migration `0017_fcm_device_tokens` and advanced PostgreSQL/SQLite migration-head assertions plus FCM table existence assertion in backend validation workflow.
- **Verification remains pending:** no tests, audit, migration validation, or CI run was launched during this work; testing freeze is respected. New backend/Android notification code and migration are not yet verified.
- **Next:** integrate FCM token refresh on Android with existing device-authenticated API signing; implement credential-backed FCM sender and durable/deduplicated reminder scheduling; then continue the remaining core checklist and final A-to-Z testing only at the final stage.
- Owner-provided Firebase app config/server credentials remain parked as a physical/configuration dependency. Never commit credentials or secrets.


## Live continuation checkpoint — 2 December 2026, FCM registration integration

- **Current PR #7 head:** `5165c7cf208ac77a121f521152435ad0f990cea3` — Draft/Open/Unmerged.
- Android RecipientViewModel now registers the current Firebase Messaging token after bindings initialize and after activation; VaultRepository uses its existing signed recipient request path, and FolioVaultApi/DTO support the authenticated registration endpoint.
- Corrected token storage design for the app's multi-PDF grants: the same installation FCM token may be registered against multiple distinct approved grant/device bindings; digest is indexed but not globally unique, while each binding's token record remains unique and encrypted.
- Migration CI assertions now expect `0017_fcm_device_tokens` and check the new table on PostgreSQL and SQLite. **No CI/test/audit/migration run was started**; all new changes remain unverified pending the final A-to-Z phase.
- **Next:** implement secure FCM delivery + durable deduplicated schedule, and continue other remaining checklist work. Firebase credentials/project setup and physical system-tray acceptance remain Owner-required and parked.


## Live continuation checkpoint — 2 December 2026, durable expiry worker added

- **PR #7 latest known head before this checkpoint:** `dec26436048e072f71192748a51d0a5189f48776` (Draft/Open/Unmerged; new checklist commit will advance the head).
- Added `backend/app/push_notifications.py` (FCM HTTP v1 OAuth sender), `backend/app/push_delivery.py` (encrypted token decrypt + grant/device-scoped delivery), and `backend/app/notification_worker.py` (durable due-job claim/retry, 10m/5m/expiry notifications and daily reminders). Added `0018_scheduled_access_notifications` and a deployment guide for the separate Render worker.
- Activation and Owner-approved renewal already schedule jobs for the exact server-authoritative 24h expiry. Renewal makes old jobs stale; worker checks expected expiry and cancels stale jobs. Recipient renewal decisions trigger best-effort system push after commit.
- Migration validation workflow now expects revision `0018_scheduled_access_notifications` and checks the FCM and schedule tables on PostgreSQL/SQLite.
- **Unverified:** no CI, tests, audits, or migration validation were run during this implementation period. Firebase secrets/project, actual Render background-worker provisioning, Owner-side system push and physical app-closed acceptance remain Owner setup/acceptance tasks.


## Live continuation checkpoint — 2 December 2026, Owner push path added

- **Current PR #7 head:** `d39ff645c48cf396c463e308131aacce0cc749cf` (Draft/Open/Unmerged).
- Added encrypted Owner FCM token storage and migration `0019_owner_fcm_tokens`; Owner-authenticated backend registration; Android OwnerViewModel registers the current FCM token after session restoration/sign-in; renewal-request creation now dispatches a best-effort system push to registered Owner devices after the database commit.
- Migration CI assertions now expect `0019_owner_fcm_tokens` and check the Owner token table in PostgreSQL/SQLite. No CI or tests were launched.
- **Next:** continue remaining backend/UI requirements, then final A-to-Z verification. Owner still needs Firebase Android/server configuration and a Render Background Worker; system notification permission and app-closed delivery require final physical acceptance.


## Live continuation checkpoint — 2 December 2026, reader monitoring implementation

- **Current PR #7 head:** `39bfd072f6ad6322128299c76800f62ca437f384` (Draft/Open/Unmerged).
- Added `0020_reader_presence` migration, authenticated session-specific reader heartbeat API, Android 15-second heartbeat while PDF reader is open, stop-on-pause/close behavior, server freshness calculation (45-second window), Owner device status fields, and 15-second Owner monitoring refresh.
- Owner bound-device panel now displays actively-reading status, last reader heartbeat, exact UTC expiry and remaining countdown. This is code-level UI; physical visual acceptance is pending.
- Migration validation workflow expects revision `0020_reader_presence` and checks the new table on PostgreSQL/SQLite. No CI/tests/audits/migration validation were run.
- **Next:** continue remaining UI/backend/security tasks; keep all prior checklist entries and deferred items. Final A-to-Z validation remains at the end.


## Live continuation checkpoint — 2 December 2026, Owner push + live monitoring

- **Current PR #7 head:** `7c628ac7ed134abf4b5384710e6038ceb104a7b4` (Draft/Open/Unmerged).
- Owner system push path added: encrypted Owner token table/migration `0019_owner_fcm_tokens`, Owner-session token registration, Android OwnerViewModel registration after sign-in/session restore, and post-commit push dispatch for recipient renewal requests.
- Reader monitoring path added: `0020_reader_presence`, recipient PoP heartbeat endpoint, Android 15-second reader heartbeat/stop-on-pause-close, server-side 45-second freshness, Owner document response status, Owner UI heartbeat/expiry/countdown, and 15-second monitoring refresh.
- Worker backfills expiry schedules for existing active device grants at startup, not only new activations.
- Migration CI is advanced through `0020_reader_presence` with table checks. **No CI/test/audit/migration validation has been run during this continuation.**
- [x] Added notification tap routing: FCM payload carries notification/grant IDs; Android handles cold-start and onNewIntent; Recipient expiry/renewal taps select the matching bound PDF, and Owner renewal-request taps open the matching approval dialog after Owner authentication.
- **Still pending:** compile and final A-to-Z verification; Firebase project/service-account secrets; provisioning the Render Background Worker; physical system-tray, reader presence and countdown acceptance. Continue from this checkpoint; do not restart completed work.


## Live continuation checkpoint — 2 December 2026, notification tap routing

- **Current PR #7 head:** `6016db9ecf46ea06aeb4394b62f03d1725d0fa0a` (Draft/Open/Unmerged).
- FCM system notification tap now carries notification/grant context into Android Activity intents, including cold-start and `onNewIntent`. App shell routes Owner renewal request to Owner Activity/approval dialog and Recipient renewal/expiry notifications to the exact matching grant's protected PDF. The notification bell/in-app list remains available.
- Code is committed; no CI/build/test was run. Deep-link routing and Android behavior remain unverified until final A-to-Z and physical acceptance.


## Live continuation checkpoint — 2 December 2026, notification + access monitor integration

- **Current PR #7 head:** `74a8814fc9fc02a29937f60c74d79bb4f5f6e174` (Draft/Open/Unmerged).
- FCM tap routing now selects the correct Owner/Recipient workflow, Owner renewal request can open its approval dialog, and Firebase initialization is guarded so absent `google-services.json` does not crash app startup; push registration is safely skipped until Firebase config exists.
- Owner monitor now includes active reader state, last connection, last reader heartbeat, local-time exact expiry and countdown. Owner polling runs after either restored session or fresh sign-in.
- **No CI/build/tests/audits/migration validation were run.** Current source and migrations through `0020_reader_presence` remain unverified pending final A-to-Z.
- Owner setup/physical acceptance still parked: Firebase Android/server credentials, Render Background Worker service, system notification permission, app-closed push, and live reader/countdown behavior on a real phone.


## Latest live checkpoint — 2 December 2026

- Latest code commit before this checklist checkpoint: `74a8814fc9fc02a29937f60c74d79bb4f5f6e174`.
- Fixed Owner monitoring polling so it starts after either restored Owner session or fresh sign-in. Owner UI now includes last connection and reader heartbeat, with expiry/heartbeat timestamps converted to the device's local timezone and a remaining countdown.
- The GitHub PR metadata endpoint may lag the branch Contents API; continue from the latest branch file/commit checkpoint, not the older PR head snapshot. Branch remains `ui-first-messenger-profile-20261201`, PR #7 Draft/Open/Unmerged.
- No build/CI/tests/audits/migration validation were run. Next tasks remain final implementation and then final A-to-Z verification; Owner Firebase/Render-worker setup and physical acceptance are parked.


## Superseding implementation checkpoint — 2 December 2026, non-test work continues

- **PR #7 current head:** `ea31b41a30a4d00ba7e36112a48cea219c340d53` — Draft/Open/Unmerged. No merge, release, production deployment or production migration.
- Android FCM notification intent metadata scope was corrected: grant and notification IDs are passed into the notification builder explicitly rather than referencing an out-of-scope `data` map.
- Notification worker backfill now skips late 10-minute/5-minute warnings rather than emitting misleading warning text after the warning time has passed; expiry event is still scheduled for due grants.
- FCM delivery now prunes a stored registration token only when Firebase explicitly returns the `NOT_FOUND/UNREGISTERED` provider error. Network/transient errors remain retryable and do not delete token records.
- **No tests, builds, CI, audits, security scans or migration validation have been run.** Continue non-test implementation only. Final A-to-Z remains deferred until the implementation checklist is complete.
- **Outstanding Owner/physical dependencies:** Firebase Android config and backend service-account secrets; actual Render Background Worker provisioning; physical system notification permission/app-closed delivery; visual/device acceptance. Never commit secrets.
- **Still incomplete/blocked:** capture escalation duration must be selectable between 3 and 7 days (current backend temporary ban is 24 hours and does not yet match Owner policy); the procedural 3D Vault/reveal source is implemented but still needs GL build/runtime/visual acceptance and any remaining realism polish; Key Attestation verifier is blocked on approved trusted verifier/signing/device policy. Keep these open and do not call the app ready.


## Superseding non-test checkpoint — 2 December 2026

- **PR #7 current head before this checkpoint:** `b8ad1315ed271bf7c3d3a9191d64332f471d469c` — Draft/Open/Unmerged.
- Added Recipient folder-level renewal action: the selected folder now lists its expired, locally bound PDFs and can submit renewal requests for those grants sequentially; Owner receives the existing individual grant requests and approves each grant. The UI does not silently extend unexpired access. This source change is unverified.
- Capture policy reports are now scoped to the exact active protected PDF binding instead of arbitrarily selecting the first valid recipient binding. The Android UI displays the backend's response message instead of hardcoding a 24-hour duration.
- FCM Android HTTP v1 payloads now target the FolioVault private/high-priority notification channel. Android notification-intent metadata scope was fixed in the messaging service.
- FCM token pruning only occurs on Firebase's explicit `NOT_FOUND/UNREGISTERED` response; worker backfill skips late 10m/5m warning messages.
- **Testing remains frozen:** no tests, build, CI, audits, security scans or migration validation were run. All these source changes remain compile/runtime-unverified.
- **Historical remaining-work note (superseded):** the server-authorized one-time activation-code vault entry/reveal and procedural OpenGL ES door source have since been implemented in Point 2; no separate reusable passcode API was invented. Still open: GL runtime/visual acceptance, any remaining realism polish, selectable 3-or-7-day capture restriction policy (backend still uses 24h), remaining server review and final validation.
- **Owner dependencies:** Firebase Android config + server service-account credentials; Render Background Worker provisioning; physical permission/app-closed notification and visual/device acceptance. Keep secrets out of Git. Key Attestation verifier still requires an approved trusted verifier/signing/device policy.


## Superseding implementation checkpoint — 2 December 2026, folder renewal + capture policy

- **PR #7 current head before this checklist update:** `eaa8218fc61e28f2190425278138b6e253cc0016` — Draft/Open/Unmerged.
- Recipient selected-folder view now offers a batch request for expired, bound PDFs. Requests are sent sequentially per grant; the server remains authoritative and Owner approval is still per PDF/grant. No automatic extension is performed for unexpired grants.
- Capture report endpoint now applies `CAPTURE_TEMPORARY_BAN_DAYS` (allowed values 3 or 7; code default is 3, Owner can set 7 in backend environment). Second report applies that configured period; third report permanently bans the registered key. The server returns the selected duration and exact expiry.
- Owner document/device summaries now expose capture report count, temporary restriction expiry and permanent capture restriction status. Recipient access error includes the server's exact temporary restriction expiry.
- Capture reports are bound to the currently open protected PDF's exact device/grant, not the first available local binding. Android shows the server response message rather than a hardcoded 24-hour statement.
- Activation screen's vault door received a layered metallic/perspective treatment and the numeric keypad/display is integrated into the door surface. This is a code-level visual approximation, not yet physical visual acceptance or a true rendered 3D asset.
- **No tests/build/CI/audit/security scan/migration validation were run.** Continue non-test work only.
- **Vault passcode flow remains incomplete:** previous context specified server URL → vault passcode → reveal vault number/label/assignee → folder or document, but did not specify who creates the passcode or its scope. Do not invent a new credential/security contract; this needs a product decision. Key Attestation trusted verifier remains Owner/architecture blocked.


## Superseding implementation checkpoint — 2 December 2026, FCM token rotation

- **PR #7 current head before this checklist update:** `a0477275f9ed4d2207f7281f0eda9ff3c2002e0d` — Draft/Open/Unmerged.
- Added a challenge-signed Recipient FCM token refresh endpoint. It verifies a fresh server challenge with the exact approved device's Keystore key, encrypts/upserts the token, and does not issue an access token or extend the grant; therefore it can refresh push registration even after PDF access expires.
- Android `FolioVaultMessagingService.onNewToken` now attempts Owner registration using the persisted Owner session and Recipient registration for each locally saved binding using the new challenge flow. This is best-effort source code; runtime delivery is unverified.
- Added the challenge registration DTO/API/repository flow. No new migration is required.
- **No tests/build/CI/audits/security scans/migration validation were run.** Continue non-test work. Firebase credentials, Worker/runtime service, and physical app-closed push remain Owner dependencies.


## Superseding implementation checkpoint — 2 December 2026, recipient FCM rotation path

- **PR #7 current head before this checklist update:** `6d70ee45b1b98c8cd714d166b689e9987916c058` — Draft/Open/Unmerged.
- Added challenge-signed Recipient FCM token registration: server creates a fresh auth challenge, validates device-key signature and approved grant/device association, encrypts/upserts token, and consumes the challenge. It deliberately does not issue/extend the PDF access token; it can refresh push token even when the 24-hour grant has expired.
- Android Firebase service now handles `onNewToken`: attempts Owner token refresh with the stored Owner session and challenge-based registration for each saved Recipient grant. This is best-effort and not runtime-verified.
- Notification worker deployment guide updated. No database migration was needed.
- **No tests/build/CI/audits/security scans/migration validation were run.** Continue non-test work only.


## Latest non-test checkpoint — 2 December 2026

- **PR #7 current head:** `22fe6bd0ba9a15bbeb56ebd1c9040af3d894b970` — Draft/Open/Unmerged.
- Static correction: both bearer-authenticated and challenge-signed FCM registration paths now trim and validate the normalized token length before encryption; challenge refresh consumes a fresh challenge and does not extend document access.
- Current capture-policy duration is deployment-configurable as 3 or 7 days (`CAPTURE_TEMPORARY_BAN_DAYS`; code default 3). Owner device summary includes report count and restriction status. No testing was run.
- **No tests, build, CI, audits, security scans or migration validation have been run.** Continue non-test implementation only.


## Superseding implementation checkpoint — 2 December 2026, Owner capture reset

- **Latest app commit:** `b88d3c6db7ebd60d1904ee337a0ff5bea65ef00c`.
- Added a dedicated Owner capture-restriction reset path, separate from chat moderation reset. It clears only capture-policy state for the approved device key, records an access-history event, and is exposed through Owner API/repository/ViewModel and a confirmation action in Owner's bound-device card.
- **Build-only Android workflow:** run `46849683924` is pending for the latest app commit. Do not push further `app/**` or Gradle changes until this run finishes. Earlier run `46848756102` was cancelled by a subsequent app-source push before completion; preserve this exact record and avoid repeating the interruption. Unit-test stage remains gated off.
- No backend tests, audits, security scans or migration validation were run.


## Continuation checkpoint — 2 December 2026, 15:20 Bangladesh time

- Resumed from the latest recorded PR #7 branch state and continued on the existing branch; no new branch or release was created.
- Activation UI commits: `7063994130fdc478d6086b8bd07a0bd1d3cb4521` (staged server URL → full-screen vault access UI with integrated keypad) and `eacbbf644883868aefc4faa62ad74c957adb8cc8` (Compose import/color-literal correction).
- The server URL is entered first, then the Recipient sees a full-screen vault door composition with integrated digital code entry. The existing one-time activation code, server verification, and cryptographic device binding remain the authorization path; no client-side unlock or new passcode backend was invented.
- This is an implementation step only. It is **not** a verified realistic 3D asset, final vault experience, build success, test success, or Owner visual acceptance.
- No build, tests, audits, migration validation, APK generation/download, merge, release, or production action was performed. Continue implementation from this point and keep final A-to-Z validation at the end.


## Latest server checkpoint — 2 December 2026

- **Current branch head:** `5b9045781903e7a2c27663777b234b66d3924691` — PR #7 Draft/Open/Unmerged.
- Added capture-policy reset as a dedicated Owner action that does not clear chat moderation state; Owner confirmation button is wired in the latest Android source.
- Added Owner access-history events for renewal requested and renewal rejected (including requests auto-rejected after grant/device invalidation).
- Added FCM challenge-signature binding to the token hash on the backend and Kotlin canonical signer. **Android repository still needs to switch to the new payload builder**; do not treat token-rotation registration as complete until that wiring is committed.
- Static review identified a compile issue in notification routing: MainActivity currently refers to `PersistedDeviceBinding.grantId`, but the persisted binding has no such field. Fix by carrying the exact `device_id` in recipient FCM payload/intents and matching `binding.deviceId` (fallback to document ID) in one atomic Android commit.
- **Build-only Android run 46850219588** is still in progress at commit `eacbbf644883868aefc4faa62ad74c957adb8cc8`; wait for it to finish before any app/Gradle commit. Earlier build-only runs 46849683924 and 46849921985 were cancelled by subsequent app pushes; do not repeat this.
- No tests, backend tests, audits, security scans or migration validation were run. Android workflow's unit-test step remains gated off; only its automatic debug assembly is in progress.


## Superseding server checkpoint — 2 December 2026, exact notification binding

- **Current branch head:** `04bee4e0e9a59bd99e7bb3550eb610f1ed51aa1f` — PR #7 Draft/Open/Unmerged.
- Recipient FCM payload now carries exact `device_id`; Recipient in-app notification API returns the authenticated device ID. This removes ambiguous routing for a recipient with multiple PDF grants.
- Owner access history now records renewal-requested, renewal-approved and renewal-rejected events (including auto-rejected requests). Owner UI refresh after a decision remains to be wired in the next Android batch.
- FCM challenge signature now binds the SHA-256 URL-safe hash of the exact normalized token. Android canonical signer has the matching helper; repository must use it instead of the generic challenge payload in the next atomic app update.
- **No tests/build/CI/audits/security scans/migration validation were run.** Android build-only run 46850219588 remains the latest app-source validation attempt and was cancelled; keep testing freeze and avoid repeated app commits during active builds.

## Current continuation checkpoint — 2 December 2026, after Android run 902

- Android validation run **46850219588 / run 902** completed with **FAILURE** at `:app:compileDebugKotlin` for commit `eacbbf644883868aefc4faa62ad74c957adb8cc8`. Debug APK assembly failed; artifact verification/upload and the gated unit-test stage were skipped. This run did not produce an APK.
- The failure log included Recipient library scope/syntax errors, MainActivity class-scope and notification-device lookup errors, missing Owner capture-reset state, and a missing coroutine `isActive` import. Later branch commits through `483f39fd8976240d52f364fbac110d5e986bf27c` corrected these source issues and exact Recipient device notification routing. **Those corrections remain unverified by a build.**
- Commit `436fc793bbfa49d5d578c72a9f1afe43ad4942c4` disabled automatic Android builds during implementation to avoid cancelling active runs. Continue the testing freeze: no build, tests, audits, security scans or migration validation until final A-to-Z verification.
- Owner renewal approval/decline now refreshes the Owner document summary and dependent storage, folder, renewal-request, notification and access-history views via one refresh cascade. Duplicate access-history refresh was removed. Commit: `6f42694302b8be4566dbd3c7c95a087c43bcaaa1`.
- Current branch remains `ui-first-messenger-profile-20261201`, PR #7 Draft/Open/Unmerged. No interim APK delivery, merge, release or production action.

## Continuation — protected PDF preparation failure recovery

- Recipient PDF preparation start/poll failures now clear the app-wide busy flag before returning to the failed preparation screen. This allows the existing Retry preparation / Back to library controls to remain usable after exhausted transient retries or a terminal service error.
- Owner renewal decision refresh was consolidated through `refreshDocuments()`, which refreshes the current document summary and dependent Owner panels; duplicate access-history refresh was removed. Commits: `6f42694302b8be4566dbd3c7c95a087c43bcaaa1` and `e5412d2df2e642c113b9a4478726233b30f5531a`.
- Source changes are implementation-only and unverified. Continue the no-test/no-build freeze until final A-to-Z verification.

## Continuation — verified vault identity reveal

- After the server accepts the existing one-time activation code and returns the device-bound binding, Recipient now remains in a full-screen vault reveal stage. The vault door animates open and then reveals the Owner label/note, vault reference, assigned recipient, document title and abbreviated approved-device identifier. The consumed activation code is not retained or displayed again.
- The reveal is gated by successful server activation; failed activation never sets the reveal binding. “Enter vault” clears the reveal state and proceeds to the Recipient library. This uses the existing one-time activation/device-binding contract; no separate passcode credential or new backend passcode API was invented.
- Historical description at that checkpoint: this was Compose-drawn. The current source has been replaced with a procedural OpenGL ES 3D vault scene with geometry, camera orbit, mounted keypad/display, door and wheel animation. It is still not an imported photoreal asset and remains uncompiled/unverified pending final acceptance.
- Implementation commits: `2d91d88fb015a8b39065ac2072df14df061c7188`, `ef39f3a04295af4b49040367749d30e72ec7dc0d`, `b296b6ca3ac4c7ddae51ffb570f5c46d15e85d53`. Testing/build freeze remains in effect until final A-to-Z verification.

## Continuation — unlock reveal interaction refinements

- The one-time activation code is now visually masked while entered on the integrated vault keypad. The unlock animation rotates the vault door from a left-side hinge; the verified assignment reveal remains server-gated.
- Commit `0a7f6fa7b9099bb542d202a7302f7699a9320184` is historical. Subsequent Point 2 commits replaced the Compose-only scene with the current OpenGL ES 3D implementation. No compile, GL runtime or physical visual acceptance has been performed.

## Latest non-test source correction — 2 December 2026

- Fixed two missing closing parentheses in the animated vault-door ring `drawCircle(... Stroke(...))` calls in `ActivationScreen.kt`, identified during source review after the server-verified reveal implementation. Commit: `7057abc330ead69df801a51b43c6c86514d0d4a8`.
- This was a historical source-level correction only; no build/test was run. The full UI source implementation is now closed for sequencing; the OpenGL ES Vault is being completed in Point 2 and remains unvalidated. Reserve all build, tests, audits, security scans and migration validation for final A-to-Z. Firebase/Render setup, Key Attestation verifier and physical acceptance remain external/blocked.

## Current continuation — vault drawing source review

- Reviewed the complete `ActivationScreen.kt` drawing section after the vault reveal work. Corrected mismatched parentheses in the keypad's steel-ring and reveal-door ring drawing calls across commits `7057abc330ead69df801a51b43c6c86514d0d4a8`, `bafe0e77a4cebccf38fdf8340fb887954dd19253`, and `b4586f95996820cbd148186501bef89ff5ef9b0f`.
- Static delimiter count for `ActivationScreen.kt` now matches for parentheses and braces. This is **not a Kotlin compile or build result**; no build/tests were run. Final verification remains at the end.
- Latest branch head: `b4586f95996820cbd148186501bef89ff5ef9b0f`. Full premium UI and rendered 3D asset, unresolved passcode ownership/scope, external Firebase/Render/attestation dependencies, and physical acceptance remain open.

## Active checkpoint — 2 December 2026, current continuation

- PR #7 remains **Open/Draft/Unmerged**. Branch head at checkpoint: `1b1b5d58b7f44239935d68aab07809e128e4f23a`. No active CI run was found; automatic Android builds remain disabled during implementation to prevent cancellation loops.
- The latest source review corrected the vault drawing call delimiters; the full `ActivationScreen.kt` has equal raw delimiter counts (407 parentheses pairs, 67 brace pairs). This is only a basic static sanity check, not Kotlin compilation.
- No build, tests, audit, security scan or migration validation has been run in this continuation. Final A-to-Z validation remains reserved until implementation work is complete.
- Historical status superseded by source continuation: the full premium UI implementation is closed for sequencing, and the Vault scene is now a procedural OpenGL ES 3D model (not a Compose-drawn perspective approximation) with camera orbit, door/wheel animation, mounted keypad/display geometry and server-authorized reveal. It is not an imported photoreal model and still requires runtime/physical visual acceptance. The existing one-time activation code remains the only server-verified credential; no separate passcode API is invented. Firebase/Render setup and trusted Key Attestation verifier remain external/blocked.

## Implementation continuation — redesigned mobile navigation dock

- Replaced the standard Android Material bottom navigation bar with a FolioVault floating dock: rounded inset surface, selected-state capsule, consistent icon/label hierarchy, tab accessibility semantics, and preserved Recipient/Chats/Owner navigation/test tags. Commit: `9f442fbfb96d70fa0731726da5efab068b4a274f` (follow-up layout-scope correction: `861b495294874530889416a86ed157ad3e7db0f9`).
- This is a real source change but remains uncompiled and not visually accepted. No tests/build were run; final A-to-Z validation remains reserved.

## Reader enhancement — adjustable bedtime warmth

- Protected PDF reader now exposes a warm-page-tone Slider only while Bedtime mode is active. It interpolates the page surface from neutral white toward a soft parchment tone and scales the existing page color filter by the selected warmth. This makes the night-reading treatment adjustable rather than a fixed tint; the secure read-only page rendering path remains unchanged.
- Commits: `bfefe8fecc884d262e560c681149d94c0995e4c4`, `ba54e1e5f74247f07daaf74bb2838fd32cf1c344`. Source only; no build or visual acceptance has been run. Final A-to-Z verification remains reserved.

## UI implementation continuation — 2 December 2026

- Owner profile card now uses the FolioVault brand mark as its profile/avatar visual instead of the generic admin glyph. Commit: `d95571447dd06b41bb807521cbe62f6f9cb379c7`.
- Private chat thread header now has a compact initials avatar derived from the displayed conversation title, while preserving the existing title, presence/message states and refresh action. Commit: `4700993996479561ab5dd98c836f4afec35c2c3d`.
- The mobile floating dock now respects Android navigation-bar insets; obsolete Material navigation imports were removed. Commits: `f07274c8ece163744d374b1eb0e198e9f27eb5f3`, `9e4e9c3648b72c5ecaa422447c0e1ce4fd577e28`.
- Source-only changes; no build/tests/visual acceptance. Full premium redesign and final A-to-Z remain open.

## Source-review correction — vault door and UI layout

- Follow-up source review found the two reveal-door ring calls still had one excess closing parenthesis each in the current branch. Corrected them in commit `d7478b3b49e9115f77a39ca51c46a5d7c4340819`; latest `ActivationScreen.kt` raw parentheses/braces counts are balanced. This is static source inspection only, not compilation.
- The floating dock now applies `navigationBarsPadding()` to avoid overlapping Android's gesture/navigation area; obsolete Material bottom-navigation imports removed. Commits: `f07274c8ece163744d374b1eb0e198e9f27eb5f3`, `9e4e9c3648b72c5ecaa422447c0e1ce4fd577e28`.
- No build/tests/audits/migration validation were run. Keep final A-to-Z testing at the final stage.

## Recipient profile workspace

- Added a dedicated Recipient **Profile** workspace tab alongside Library and Notifications. It shows the local encrypted-binding profile, FolioVault avatar, assigned PDF labels/Owner notes, abbreviated grant/device identifiers, and the reported Keystore backing label with explicit wording that StrongBox/TEE is not server-verified. It does not claim current access status or add a new credential/API.
- Commits: `4ce3eaadbc2eacad0da9f505157ca94202732ce8`, `7d0e95b621ea1b60c932c93fdd1dac1cfad26e81`. Source-only; no build/test/visual acceptance.

## Shared workspace navigation system

- Added `FolioWorkspaceTabs`, a reusable horizontally scrollable, accessible pill-tab component with selected/unselected surface hierarchy and preserved navigation/test tags. Owner and Recipient workspaces now use the same custom navigation instead of the default Material tab indicator.
- Commits: `88bca5eb1e6241d546f1fcfd3fa9873a4ecca54c`, `b724bddb0ae816417d5c7e9eda90572104f5a999`, `5deef226561ccaed2f5476610bb4d8b808319b20`, `e59eaf5c0b3d1eb9a743b6743cba75375b36d5d3`, `96ec0ceeefe8992f94bc581519dc3d4b66068e90`.
- Source only; no build, tests, or visual acceptance.

## Workspace UI continuation — shared pill navigation

- Owner and Recipient now use the shared `FolioWorkspaceTabs` component: rounded selectable pill surfaces, clear selected color/border, horizontal scrolling on narrow screens, tab semantics and the original automation tags. This replaces the standard Material tab indicator in both workspaces and aligns their navigation visual language.
- Latest implementation commits: `88bca5eb1e6241d546f1fcfd3fa9873a4ecca54c`, `b724bddb0ae816417d5c7e9eda90572104f5a999`, `5deef226561ccaed2f5476610bb4d8b808319b20`, `e59eaf5c0b3d1eb9a743b6743cba75375b36d5d3`, `96ec0ceeefe8992f94bc581519dc3d4b66068e90`.
- Source-only and uncompiled; final A-to-Z validation remains deferred.

## Owner access countdown refinement

- Owner grant countdown now receives a local epoch timestamp that updates once per second while the Owner is viewing the Documents workspace. Under one hour, it displays minutes and seconds; server expiry timestamp remains the source of truth and is still shown alongside the countdown. This display never extends/re-authorizes access.
- Commits: `fe845def0bd903560fb6c7ff5a503391f663dac5`, `a472091c5609d541bb84d211e809abdc4da8775e`. Source-only; no build/test/physical acceptance.

## Owner dashboard live-summary refinement

- Owner Overview now includes live reader count from fresh server heartbeat state and pending renewal-request count, alongside PDF/grant/device/storage metrics. The UI does not infer activity from local client state; it uses the server-returned `isActivelyReading` status.
- Commit: `8222b419651fff42346e3e368f31059cc6e9a4c1`. Source-only; no build/tests or physical acceptance.

- Follow-up guard: Owner “Reading now” metric excludes disabled documents and revoked devices; commit `2893a0326b221e7733f946cc18b92e36e2193d1e`. It remains a source-only change pending final verification.

## Vault visual refinement

- Sealed vault Canvas now uses a layered outer steel frame, inset door leaf/bevel, barrel hinges, and a subtle perspective rotation; the keypad remains integrated on the door surface and the reveal animation stays server-gated.
- Commits: `cc8c7f0d4b57af10437db8cbcc2aac6e5b2c9bdc`, `09c9c89f5fe5cd128c8c43c649633271e919fbbc`. This improves the Compose-rendered 3D-style approximation; it is still not a true imported 3D model or physical visual acceptance.

## Server-clock alignment for Owner countdown

- Owner document summaries now include a canonical `server_epoch_seconds` field (no migration required). Android parses it and estimates a server/client clock offset, then advances the live countdown using that offset rather than trusting the device wall clock alone. Exact server expiry timestamp remains visible.
- Commits: `95b08499e81ddd75b299d871026beb7dc80565ec`, `0419dbc0eef819d4dfc2268f458cf77877b917a9`, `2bb7c054f77e5deef9b7c94e98c765e155caacdf`, `34d309e4bab514240d3649088c330770983b5e11`. Source-only; no backend tests, build, or migration validation.

## Owner clock + dashboard final implementation notes

- Owner countdown uses the server epoch supplied in the same Owner document-summary response and a locally maintained offset. It updates once per second while the Documents workspace is visible; under one hour it displays minutes and seconds. Commits: `95b08499e81ddd75b299d871026beb7dc80565ec`, `0419dbc0eef819d4dfc2268f458cf77877b917a9`, `2bb7c054f77e5deef9b7c94e98c765e155caacdf`, `34d309e4bab514240d3649088c330770983b5e11`.
- Owner Overview includes active-reader and pending-renewal metrics; active-reader count excludes disabled documents and revoked devices. Commits: `8222b419651fff42346e3e368f31059cc6e9a4c1`, `2893a0326b221e7733f946cc18b92e36e2193d1e`.
- No backend test, Android build, audit, security scan or migration validation was run. All verification remains for final A-to-Z.

## Consolidated implementation checkpoint — 2 December 2026

- **PR #7:** Draft/Open/Unmerged. Branch `ui-first-messenger-profile-20261201`; checkpoint head `a0558c6dc7d39410387b811fcd3e117308118f48`. No active GitHub Actions run; latest workflow runs for this branch were skipped by the final-testing gate.
- Implemented in this continuation: custom floating mobile navigation dock with Android navigation insets; shared premium Owner/Recipient pill tabs; Recipient Profile workspace; branded Owner avatar and chat-thread initials avatar; adjustable warm Bedtime page tone; layered steel vault frame/hinges and subtle perspective; Owner live-reader/pending-renewal metrics; server-epoch-aligned per-second Owner countdown.
- Static source review only: changed Kotlin files have balanced raw parentheses/braces. This is not compilation. No build, tests, audit, security scan, migration validation, APK generation or physical acceptance was performed.
- **Still not complete/blocked:** Owner visual acceptance of the full premium redesign; true imported/photorealistic 3D vault asset; product decision for any separate reusable passcode (existing one-time activation code remains the only server-verified credential); Firebase project/FCM credentials and actual worker deployment; trusted Key Attestation verifier and signing/device policy; Owner-run physical Android acceptance; final A-to-Z CI/build/tests and APK verification. Keep AI chat/auto-reply and expanded moderation/banning OFF/DEFERRED.
- No merge, release, production deployment, production secret change or APK delivery.

## Final A-to-Z validation findings — 2 December 2026

- First final backend run: dependency audit and Bandit passed; 81 backend tests passed and 3 failed due stale test expectations. Updated tests to match current contract: page access succeeds after the helper observes full PDF READY; capture-ban reset event is `capture_policy_ban_reset`; a challenge alone does not grant access and remains allowed for device-bound notification-token refresh, while activation/token exchange/protected routes enforce the global key ban. Commits `4bc692ec6db17d0d05b1ef58d0e6d73cb003c7f0` and `375f9ab1599edd02d2a7e3f311dff6d217093f35`.
- Next backend run passed the backend tests and reached PostgreSQL migration validation, then failed because Alembic's default `alembic_version.version_num` is `VARCHAR(32)` while revision `0018_scheduled_access_notifications` exceeded 32 characters. Shortened the revision ID to `0018_scheduled_notifs` and updated its dependent migration reference; the migration filename remains unchanged. This is a compatibility fix with no schema change.
- Final workflow orchestration was corrected so the final backend and Android jobs are actually invoked on this implementation branch and the direct backend workflow no longer cancels the final workflow through a shared concurrency group.
- No final successful build/test/migration validation yet. Do not merge/release/deploy or deliver APK until the next final run succeeds and remaining external/physical acceptance gates are resolved.


## Implementation continuation — 2 December 2026

- [x] Connected the Owner and Recipient operation-result states to the app-wide SnackbarHost. Successful operations now show a checkmark-prefixed confirmation; failures show a warning-prefixed message. Chat thread status/error results are included. This is in-app feedback, not FCM/OS push.
- [ ] No tests, audits, build validation or CI test stage were run for this implementation continuation, per Owner instruction. Compile and final visual/physical acceptance remain in the single final A-to-Z phase.


## Completed implementation item — protected PDF gesture state

- [x] Fixed page-local pinch zoom and pan state handling in `ProtectedPageViewerScreen.kt`: long-lived gesture handlers now read the latest page scale/offset instead of stale values captured when the page's pointer input first started. Double-tap reset/zoom uses the same latest scale. No reader architecture, page bytes or authorization behavior changed.
- [ ] Source implementation only; no Android build or test was run, per Owner instruction. Final A-to-Z compile/device verification remains open.


## Completed implementation item — final verification workflow safety

- [x] Corrected `.github/workflows/final-a-to-z-verification.yml`: final backend/Android verification is manual-dispatch only, requires the explicit `run_final_tests=true` input, and no longer starts the full test workflow on every implementation push. This prevents ordinary code pushes from automatically launching the final test phase against the Owner's testing freeze.
- [x] Existing run `46869368022` finished before the branch update (conclusion: failure); it was not cancelled or modified. No new test run was started by the workflow correction.


## Completed implementation item — compact chat header overflow

- [x] Owner/Recipient chat thread header title and subtitle now each constrain to one line with ellipsis. Long recipient/document labels no longer expand the header vertically or compete with the avatar and Refresh action on narrow screens.
- [ ] Source-only UI correction; no build/test or device visual acceptance run. Final A-to-Z remains pending.


## Completed implementation item — Owner renewal-card text bounds

- [x] Owner pending-renewal cards now constrain long document titles to two lines and recipient/device labels to one line with ellipsis. This keeps lengthy names from expanding the card or pushing approval/rejection actions into an awkward layout on narrow screens.
- [ ] Source-only UI refinement; no build/test or physical visual acceptance. Final A-to-Z remains pending.


## Completed implementation item — compact workspace hero and chat search recovery

- [x] The shared Owner/Recipient workspace hero now adapts its spacing, brand mark and headline typography below 380dp; long brand/kicker/title/status text is bounded with ellipsis where appropriate, while the explanatory subtitle remains readable.
- [x] Shared status pills now keep labels on one line with ellipsis to prevent long status text from expanding narrow cards.
- [x] Chat inbox search no-results state is now a clear editorial empty state with a one-tap **Clear search** action; existing search filtering and conversation routing are unchanged.
- [ ] Source-only implementation; no build, tests or device visual acceptance run. Final A-to-Z verification remains pending.


## Completed implementation item — Recipient notification empty state

- [x] Replaced the bare empty-notification sentence with a styled editorial state and clear explanation of which access, renewal and document updates appear in the inbox. Notification routing and read-state behavior are unchanged.
- [ ] Source-only UI change; no build/tests/device acceptance run. Final A-to-Z verification remains pending.


## Completed implementation item — profile and chat identity text bounds

- [x] Recipient profile identity bounds long recipient labels to one line and document titles to two lines with ellipsis, preserving the profile card layout for long names.
- [x] Shared ChatThreadCard header constrains title and document subtitle to one line with ellipsis when rendered with its own header.
- [x] Owner identity card bounds the Owner display name and role label to one line so narrow layouts do not push presence information out of the card.
- [ ] Source-only layout refinement; no build, tests or device visual acceptance run. Final A-to-Z verification remains pending.


## Completed implementation item — Recipient folder and notification text bounds

- [x] Recipient folder PDF titles are limited to two lines with ellipsis; page-count/file-size metadata stays on one line on compact cards.
- [x] Notification titles are limited to two lines and notification bodies to four lines with ellipsis, preventing unusually long server-provided text from dominating the activity feed.
- [ ] Source-only UI change; no build, tests or physical-device acceptance run. Final A-to-Z verification remains pending.


## Foundational implementation item — responsive full-screen vault keypad

- [x] The full-screen vault activation surface now detects compact portrait/short-landscape windows and centers a wider, more usable integrated keypad instead of pinning it to the right edge. The secondary server footer is suppressed in this compact state to prevent collision with the keypad; server verification and device-key binding remain communicated in the main vault flow. This is a layout adaptation within foundational workstream 2, not completion of the 3D Vault requirement.
- [x] PDF preparation task-registry reads and completion-callback cleanup now use the same lock as task registration, preventing unsynchronized access to the in-process task map while requests poll and task callbacks complete.
- [ ] Both changes are source-only and unverified. No build, tests, audits, migration validation or CI run was started. The actual 3D asset/door experience, full onboarding acceptance, cross-process worker coordination and final A-to-Z verification remain open.


## Foundational implementation item — protected reader position and lazy-page reuse

- [x] Added a slim, accessible reading-position rail to the protected continuous PDF reader. It tracks the current visible page against total pages without adding a competing card or changing page authorization, navigation, or rendering behavior.
- [x] Added a stable LazyColumn content type for protected PDF pages so Compose can reuse like-for-like page item compositions while preserving the existing stable per-page keys and three-bitmap ViewModel cache.
- [ ] Source-only change; no Android build, tests, performance benchmark or physical-device visual acceptance was run. This does not complete long-document acceptance or PDF performance validation.


## Foundational implementation item — shared Owner/Recipient hero surface

- [x] Upgraded the shared Owner/Recipient workspace hero with a restrained theme-aware linear surface treatment. The same component now carries a cohesive visual signature in both light and dark palettes without introducing separate screen-specific colors or changing navigation/status behavior.
- [ ] Source-only design-system change; no build, screenshot comparison, contrast audit or physical-device visual acceptance was run. Full premium UI/UX redesign remains open.


## Foundational implementation item — dual-mode PDF page navigation

- [x] Expanded the protected reader's Go to page dialog with a bounded page-range explanation, selected-page feedback, and a slider for visual navigation alongside the existing numeric page entry. Both controls share the same validated page value; the Go action remains disabled for invalid/out-of-range input and retains the existing page-scroll behavior.
- [ ] Source-only change; no Android build, UI test, accessibility audit or physical-device acceptance was run. Reader performance, full document acceptance and final A-to-Z validation remain open.


## Foundational implementation item — Android low-memory PDF recovery

- [x] Connected Android's foreground low-memory callback to the Recipient ViewModel. When Android reports running-low or more severe memory pressure, the protected reader cancels in-flight page fetches, drops decoded page bitmaps and its small RAM cache, then requests the current page again through the existing signed device-bound API. The viewer remains open and does not persist PDF bytes locally.
- [x] If the viewer is not open, the callback only purges the bounded in-memory page cache.
- [ ] Source-only lifecycle change; no Android build, memory-pressure instrumentation, UI test or physical-device acceptance was run. Verify callback behavior, bitmap lifecycle and page restoration in final A-to-Z/device validation.


## Foundational implementation item — shared Owner/Recipient profile avatar primitive

- [x] Historical shared-avatar implementation: the reusable theme-aware initials avatar remains the Recipient/participant avatar primitive. Owner identity was subsequently changed to the fixed Vault Guardian brand mark per the Owner-confirmed profile requirement.
- [ ] This component is not completion of profile/avatar redesign. Owner profile imagery is intentionally static (no image upload); remaining profile information architecture and final visual acceptance stay open. No build, screenshot, contrast audit or physical-device acceptance was run.


## Point 1 — Premium UI/UX redesign (sequential implementation)

- [x] **Historical profile identity slice (superseded):** an earlier version used initials in Owner profile action/dialog. On 2 December this was replaced by the fixed Vault Guardian mark, canonical name and verified Owner identity; do not restore the editable/initials Owner profile.
- [x] **Primary navigation labels (historical):** the global destinations were previously **Library / Chats / Owner**. This was superseded by the current explicit role label **Recipient / Chats / Owner** on compact bottom navigation and the wide-screen rail; navigation IDs, role state and notification routing remain unchanged.
- [ ] This is a completed implementation slice within Point 1, not completion of the full redesign. Full Owner/Recipient dashboards, profile editing, library/folder/upload/inbox/thread and reader visual architecture remain in this same workstream; Point 2 will not start until Point 1 is complete.
- [ ] Source-only change. No build, tests, CI, screenshots, accessibility audit or physical-device acceptance was run; final A-to-Z validation remains reserved.


- [x] **Messenger hierarchy slice:** the inbox now presents its workspace title/status and refresh action first, then search, then Owner/presence identity. This establishes a clear page → search → relationship hierarchy without changing conversation routing, request handling or message state.
- [ ] Point 1 remains in progress; this does not complete the full premium redesign. Source-only; final compile/test and visual acceptance remain pending.


- [x] **Owner overview hierarchy slice:** the dashboard now places its live workspace metrics before the profile identity card, and each metric has a clear, consistent icon/label/value/detail hierarchy with bounded text for compact widths. Metric values and server-derived data sources are unchanged.
- [ ] Point 1 remains active. This improves the Owner dashboard but does not complete the full Owner/Recipient redesign. Source-only; no build/tests/CI or device acceptance.


- [x] **Responsive Owner metric grid:** Owner overview now uses a two-column metric grid on compact widths and a three-column grid on wider workspace widths, while preserving the same six server-derived metrics and their order. No values or authorization behavior changed.
- [ ] Source-only responsive layout change; no build, screenshot, accessibility or physical-device acceptance. Point 1 remains in progress.


- [x] **Recipient library search:** added an accessible search field that filters unfiled PDFs and folders by folder/document title, and filters documents inside an opened folder. Search is local to the existing metadata already loaded; it does not fetch or expose PDF bytes and does not change device authorization.
- [ ] Point 1 still active; search is one functional library slice, not completion of the entire UI/UX redesign. Source-only, compile and interaction testing deferred to final validation.


- [x] **Owner library search:** added independent searchable folder and PDF library views. Folder search matches folder names and contained PDF titles; document search matches PDF title, recipient label and Owner note. Search filters the already-loaded metadata only and leaves grant/device controls unchanged.
- [ ] Point 1 remains active; the Owner and Recipient search experiences are implemented, but the full dashboard/profile/upload/folder/chat/reader redesign and final acceptance still need completion. Source-only, no build or visual testing.


- [x] **Search-state scope and opened-folder behavior correction:** Recipient empty-result detection no longer references a local list outside its Kotlin scope; it derives the match from the source binding/folder metadata. Owner folder search also filters the PDF rows inside an opened folder and shows a no-match state for unmatched folder queries.
- [ ] Source-only correction; compile and interaction tests remain deferred to final A-to-Z.


- [x] **Messenger thread declutter and identity consistency:** replaced the thread header's duplicate hand-built initials circle with the shared FolioVault profile avatar component. Removed the visible “FolioVault AI — Off / Unavailable” placeholder from accepted chats because AI chat is explicitly deferred; no AI functionality or backend scope was removed from the master checklist.
- [ ] Point 1 remains in progress; this completes a thread presentation slice only. Source-only; build and visual review remain pending.


- [x] **Search usability finish:** Owner and Recipient library search fields now expose a visible Clear action only when a query exists. Owner PDF search has an explicit no-results state instead of leaving a zero-count heading with an empty list.
- [ ] Point 1 remains active; source-only, no compile or device interaction test.


- [x] **Opened-folder search feedback:** both Owner and Recipient folder views now distinguish a genuinely empty folder from a folder whose documents are simply filtered out by the current search.
- [ ] Source-only; interaction and visual acceptance remain deferred.


- [x] **Upload metadata field bounds:** Owner upload title (120 chars), recipient label (80 chars), and note (500 chars) are capped at the input boundary. This is a UI guardrail only; backend validation remains authoritative.
- [ ] Point 1 remains active; source-only change, no build/picker/upload interaction test performed.


- [x] **Messenger composer polish:** message and opening-request drafts now show their 2,000-character limit while typing; the active message composer has a Clear action. Existing pending-send tracking remains intact, so the draft is not automatically lost before server confirmation.
- [ ] Point 1 remains active; source-only change, no build or live chat interaction test.


- [x] **Owner dashboard quick navigation:** the overview now includes direct actions to the PDF library, Activity and Storage sections. Actions switch the existing workspace tab state (no duplicate screen state or altered backend calls).
- [ ] Point 1 remains active; source-only change. Build and navigation interaction tests remain in final A-to-Z.


- [x] **Owner profile information architecture:** moved the Owner identity/security profile out of the Overview card into a dedicated **Profile** workspace section. Profile now has a first-class navigation destination; Overview remains focused on metrics and quick actions.
- [ ] Point 1 remains active. This is source-only; navigation, layout and accessibility acceptance are pending final validation.


- [x] **Owner Activity empty state:** Activity now provides an explicit “You're all caught up” state when there are no notifications, with a brief explanation of what will appear in the feed.
- [ ] Point 1 remains active; source-only change, no build or visual acceptance.


- [x] **Recipient profile grant visibility correction:** profile cards now deduplicate by device **and activation reference**, rather than device alone. A single approved device can hold separate document grants; the profile no longer accidentally hides the other PDF binding cards for that same device.
- [ ] Point 1 remains active; source-only change, no runtime/profile regression test yet.


- [x] **Recipient Profile structure:** added a clear Document Bindings section with count and a compact Bound status pill on each grant card, while retaining the device/key and document-specific references.
- [ ] Point 1 remains active; source-only profile layout change, visual/accessibility testing pending.


- [x] **Owner Profile security action:** the dedicated Profile section now exposes the existing Security & Sessions dialog directly, including credential rotation and active-session revocation. The same protected dialog and callbacks are reused; no duplicate security state was introduced.
- [ ] Point 1 remains active; source-only, no interaction/build test.


- [x] **Messenger inbox search affordance:** the inbox search now has an inline Clear action, matching the Owner/Recipient library search controls. Search filtering and thread routing are unchanged.
- [ ] Point 1 remains active; source-only, no live conversation test.


- [x] **Recipient notification hierarchy:** the Notifications view now shows an unread-count status pill beside its section title, with a neutral “0 unread” state when all notifications are read. Read/open actions are unchanged.
- [ ] Point 1 remains active; source-only change, no notification runtime test.


- [x] **Compact Owner quick-action layout:** quick actions now stack vertically below 380dp and use a three-column row on wider layouts, preventing clipped action labels on narrow phones.
- [ ] Source-only responsive adjustment; no screenshot or device acceptance.


- [x] **Upload form feedback:** Owner metadata fields now show live character counters matching their enforced limits (120 title / 80 recipient label / 500 note), so the user sees the input bounds before submitting.
- [ ] Source-only form polish; picker and upload interaction testing remains deferred to final A-to-Z.


- [x] **Owner Overview profile shortcut:** added a Profile quick action alongside PDFs, Activity and Storage, wired to the dedicated Profile workspace section; responsive compact/wide behavior is preserved.
- [ ] Source-only, no navigation test yet; Point 1 remains active.


- [x] **Owner navigation terminology:** the Owner workspace's top-level “Documents” tab now reads “Library”, consistent with the global Library destination and Recipient workspace vocabulary. Navigation enum/test IDs remain stable.
- [ ] Source-only label change; final visual and UI test validation pending.


## Android compile-error correction — 2 December 2026

- Latest final A-to-Z run `46884742798` failed Android `:app:compileDebugKotlin` with two source errors: `OwnerConsoleScreen.kt:1706` (`maxWidth` referenced from a nested receiver context) and `ProtectedPageViewerScreen.kt:193` (missing semantics `contentDescription` property import). Backend job passed; Android tests/artifact verification were skipped after compilation failed.
- Corrected the Owner compact-layout check by capturing `isCompactLayout` within `BoxWithConstraints` before the nested `repeat` and using the captured Boolean in that nested scope. Added the Compose semantics `contentDescription` import in the protected reader.
- Fix commit: `2daebf2af82004b2bfd46c28898a6a5e23ad294e`. Source correction only; **not yet compile-verified**. Keep build/tests/audits/migration validation reserved for final A-to-Z; do not claim APK success until that run passes.


## Source continuation after Android compile failure — 2 December 2026

- `2daebf2af82004b2bfd46c28898a6a5e23ad294e`: corrected the two Kotlin compile errors reported by final A-to-Z run `46884742798` (Owner compact quick-action nested `maxWidth` access; missing Compose reader semantics `contentDescription` import). These source fixes remain uncompiled until the final validation phase.
- `ff097632cb49b6cf7065102e4e0619b0e6e15d58` is historical: the Owner Profile dialog formerly read saved display name/avatar palette. This behavior was superseded on 2 December by the immutable Vault Guardian identity; saved name/palette preferences are no longer authoritative.
- `8e4e2c0d636534bac1e6b91ea592ff97e051ce89`: light theme surface tokens now follow the warm editorial palette (alabaster `#FAF9F6`, neutral stone surfaces, ink typography) while retaining the cobalt primary accent and the independently composed dark scheme.
- `ec7d0847af3632754e20f808095df1c35f96a73a`: protected reader progress rail now exposes a bounded 0–1 progress range to assistive technology in addition to its spoken percentage.
- `833c3d3b48fac3248b1902c4fba44f436b38042a`: server-connection screen background now follows the selected light/dark theme instead of remaining hard-coded light.
- These are implementation/source-review changes only. No Android build, tests, audit, security scan, migration validation, CI test stage, APK generation or physical-device acceptance was run. Keep the final A-to-Z phase at the end; do not mark compile/visual acceptance passed.


## Vault renderer implementation — 2 December 2026

- `4556de0b25237890694bec69334b5b3206265678`: added a procedural OpenGL ES 2 scene using 3D mesh geometry, perspective projection, directional/specular lighting, a steel frame, hinged door, wheel/torus, spokes, hinges and armored bolts. This is a real 3D renderer rather than the previous Compose Canvas drawing; no access logic is contained in the renderer.
- `9586778ce1ec752e2deecf65645fab45f7b2422a`, `2118073bbf68933abff87b0c3186714fc7357ecb`: connected the GL view to Compose lifecycle, added initial frame request, and corrected the lifecycle owner import/buffer writes.
- `cef2cf287650588fb0a074353ea6a0a1f6b1a657`: replaced both the static activation door and server-verified reveal door Canvas drawings with the OpenGL scene. The reveal animation is triggered only when the already-server-verified binding exists; the UI identity reveal waits for the door animation.
- `c1e914f0037550fe0b6a2951545e6f97b02cc706` removed obsolete Canvas imports; `a0b4a5ae615166595361c6ae00823b9547dccd71` declares optional GLES 2.0 support.
- **Not verified:** no Android compile/runtime, GL surface overlay, lifecycle, GPU/performance, screenshot or physical-device acceptance has been run. The scene is procedural metallic 3D geometry, not a photorealistic imported 3D asset; final visual review is still required. Keep the server authorization/device-binding flow unchanged and validate only in final A-to-Z.


## Follow-up Android compile corrections and 3D viewport fit — 2 December 2026

- Final A-to-Z run `46891124554` (head `29bd823ea59d886cebcf80d4a566cd161beaba6b`) completed: backend job **success**; Android **failure** at Kotlin compilation. New errors were `MainActivity.kt:1000` unresolved `MODE_PRIVATE` in the top-level Owner profile dialog, and `ActivationScreen.kt:208` unresolved `graphicsLayer`/its `rotationY`, `cameraDistance`, and `density` scope in the integrated keypad modifier.
- Fixed the preference mode to `Context.MODE_PRIVATE` with the required Context import and restored the `graphicsLayer` import in commit `34fac253c47c60476ee7839d7826052a1afeb946`. These fixes are not yet compile-verified.
- `b775b5abe6e04f28980956d4b9f5afb5d987041c` adapts the OpenGL camera distance to viewport aspect ratio so the vault frame is not cropped on narrow portrait screens and passes the camera position to the lighting shader.
- `45ca7437b1d6621cb7d520db5eb7bc19c36f8abc` selects an 8-bit RGBA/depth EGL configuration for smoother metallic gradients and depth rendering.
- No new build/test was run after these fixes. The final A-to-Z workflow has not validated the current branch head; current source changes remain unverified. Keep the final workflow for the final phase, and do not provide an APK or mark the Android build successful.


## Source continuation — Owner profile and resilient full-document preparation (2 December 2026)

- [x] Owner profile display name is now shared between the profile editor and the Owner workspace hero; edits persist locally and update the overview identity immediately.
- [x] Recipient profile presentation no longer displays a partial device identifier. It explains that access is bound to the registered key and shows the key-protection level, while preserving document-specific grant references.
- [x] PDF preparation now retries a failed page render with a bounded backoff (three retry delays; four total attempts maximum for that page). Cancellation is propagated immediately. Completed pages remain durable, and a later retry resumes from the first unfinished page rather than restarting the document.
- [x] Preparation UI explains automatic page-render retries and that manual retry resumes from the first unfinished page. Numeric progress remains based on server-reported completed pages.
- [ ] Source-only implementation. No build or tests were run in this continuation; the new retry tests are added but unexecuted. Point 1 and final A-to-Z validation remain open.

## GitHub Actions runner-dispatch blocker — 2 December 2026

- Latest final A-to-Z run 46906657872 on commit 3437cf0645ce52edee7fbc250d5a3d6bfdfd2641 failed before execution: both jobs report runner_id 0, steps [], and a roughly three-second job window. No runner was assigned and no job logs were produced.
- The same pre-runner signature occurred on earlier final-verification runs. This is not an Android Kotlin compile/test failure, and source edits cannot correct a job that never starts. The final workflow was restored to its established reusable-workflow configuration after the direct-workflow change did not resolve runner dispatch.
- [ ] Final build/test verification is blocked until GitHub Actions runner allocation is available. Do not mark Point 1 complete or claim a passing build from these runs.


## Selective color and liquid-glass refinement — 2 December 2026

- [x] Reconfirmed the premium direction: purposeful colorful accents and clean solid editorial surfaces; no blanket gradient/glass treatment and no copied macOS interface.
- [x] Commit `75e3af81732a52431bbbf695c061fa46961ad337` corrects the final A-to-Z workflow job conditions so both backend and Android jobs run only when the manual `run_final_tests` input is explicitly true. A push can no longer start the final test workflow.
- [x] Commit `9c55671ed389f1cc42f78e8273e9f872ac8569ed` restores shared `EditorialCard` to a clean solid Material surface and introduces a separate `LiquidGlassSurface` for focused interactions.
- [x] Commit `d8fc9ffa2016e7828003aa667ddf0690fd645b0a` applies the glass surface only to the integrated Vault keypad, not to every card or screen.
- [x] Commit `2ee0e9fdcfc71d6d6987ed2c59981c3c97294f66` adds restrained oval specular/drop highlights to the Vault glass surface while keeping the keypad's dark readable backing.
- [ ] Source-only implementation. No build, tests, visual capture, contrast audit, GL overlay review or physical-device acceptance was run. Point 1 remains open; final A-to-Z verification is still reserved for the end.

## Implementation batch — 2 December 2026 (source-only; verification deferred)

- [x] PDF preparation progress now exposes a normalized progress range and descriptive semantics to screen readers.
- [x] Owner single-file and batch upload progress now expose bounded progress ranges and descriptive semantics to screen readers.
- [x] Owner's empty folder library now includes an actionable first-folder creation card.
- [x] Owner folder search, Owner PDF search and Recipient library search now provide explicit no-result recovery with a one-tap Clear search action.
- [x] Chat inbox search label now reflects the active role and its actual search scope (recipient/document/message for Owner; document/message for Recipient).
- [x] Protected Reader zoom controls disable at their actual minimum/maximum scale, use one consistent active-page zoom value, and announce page/zoom percentage to screen readers.
- [x] Reader page-position text and progress rail use a normalized safe page range, avoiding an invalid “page 0 of 0” presentation during empty/transitional state.
- [x] Final A-to-Z fresh-database migration expectation is corrected to source head `0020_reader_presence`; staging's deployed migration revision remains separate.
- [ ] These are source/documentation changes only. No build, tests, audit, CI, migration validation or physical-device acceptance was run. Point 1 remains in progress; final A-to-Z remains reserved.

## Point 1 continuation — navigation, server URL validation and folder/preparation concurrency

- [x] Protected Reader now has a bounded **Go to page** dialog with numeric input, validation against the document page count, and a page-range slider; navigation scrolls the continuous reader to the selected page.
- [x] Page-jump confirmation is disabled while the viewer has no valid page list and does not attempt to scroll an empty LazyColumn.
- [x] Activation server URL validation now parses the URL and checks the actual scheme/host. HTTPS is accepted; plain HTTP is limited to exact localhost development hosts. Prefix lookalikes such as `http://localhost.attacker.example` are no longer accepted.
- [x] Server URL input also rejects embedded user-info, query/fragment data, whitespace and invalid ports before entering the activation flow.
- [x] Added an Android UI regression case for the `localhost.attacker.example` prefix lookalike; the test is added but unexecuted.
- [x] Activation code entry now normalizes accepted characters to uppercase, bounds the field to the generated 12-character code plus separators, and provides meaningful screen-reader labels for keypad clear/backspace/digit actions.
- [x] The Vault touch keypad now supports the full generated activation-code alphabet (2–9 plus non-ambiguous letters) using a compact letter-key pager; it no longer forces users to rely on the software keyboard for alphabetic code characters.
- [x] Added stable UI tags and updated the Android regression test to exercise letter-key mode and alphabetic character entry; the test has not been run.
- [x] Activation code field now has an explicit accessible label and a concise format hint.
- [x] Vault unlock reveal now skips its staged delays when Android system animations are disabled; the GL door renderer already honors the same system setting.
- [x] Chat inbox search now matches all loaded conversation and moderation-review message bodies plus the opening-request message, not only the last-message preview.
- [x] Chat search empty-state guidance now explicitly lists recipient, document-title and message-text search.
- [x] Owner folder create/rename now maps a concurrent unique-name collision to the same clear HTTP 409 response as the pre-check, rather than surfacing a database integrity error.
- [x] Owner and Recipient folder search now keeps all PDFs visible when the query matches the opened folder name, and only filters the contents when the query is a PDF-title search.
- [x] Full-document preparation now uses a PostgreSQL session-level advisory lock per preparation job so separate app instances cannot render the same grant/device job concurrently. The lock is released on completion, failure or connection teardown.
- [x] Preparation status now probes the PostgreSQL advisory lock before attempting restart recovery, so a different app instance's active worker is recognized and polling does not repeatedly launch competing worker tasks.
- [x] Advisory-lock connections use a separate NullPool engine, so long-running document preparation does not occupy the normal application DB connection pool needed for progress and authorization queries.
- [x] Worker restart lock probing now occurs outside the in-process task-registry mutex, avoiding a network wait while blocking local task callbacks/registration.
- [x] Preparation worker now performs a second grant/device-scoped prepared-object cleanup after it observes revocation/disable/delete, closing the race where a final encrypted page write could finish after the Owner endpoint's first cleanup sweep.
- [ ] Source implementation only. No build, test, audit, CI, staging validation, screenshot or physical-device acceptance was run. Point 1 remains in implementation; final A-to-Z validation is still deferred.

## Point 1 implementation continuation — 2 December 2026

- [x] Added bounded Reader page navigation with numeric input and slider, preserving the continuous LazyColumn reader and its page-scoped zoom state.
- [x] Updated the existing Android UI regression test to assert continuous scrolling remains and the bounded page-jump dialog/input/slider are present; test code was updated but not executed.
- [x] Hardened the activation server-address gate using strict URI parsing: exact scheme/host, exact localhost-only HTTP development exceptions, and rejection of user-info, query/fragment, whitespace and invalid ports.
- [x] Completed the activation keypad for the full generated non-ambiguous code alphabet; letters are available through a compact two-page touch keypad, with input normalization and accessible control labels.
- [x] Vault reveal animation now respects Android's disabled-system-animations setting.
- [x] Chat inbox search covers loaded message bodies and pending-review text in addition to recipient/document/request preview.
- [x] In-app and system chat notification routing now carries grant/device/conversation context into the inbox and opens the matching conversation thread; Owner and Recipient notification paths select the correct role.
- [x] Owner and Recipient message-send endpoints now enqueue generic, privacy-preserving FCM review alerts after the message commit; no message body or PDF metadata is included in the push. Delivery remains dependent on Owner Firebase configuration.
- [x] Recipient chat-request creation and Owner accept/reject decisions now enqueue generic role-appropriate FCM updates after commit; request text is not included in push content.
- [x] Recipient block/report and Owner block/reopen actions now enqueue generic role-appropriate push status updates after their state changes commit; report reason is not included in push content.
- [x] Owner/Recipient message moderation decisions now enqueue generic review-result pushes to the opposite participant after commit; message text is not included.
- [x] Added an Android regression case that supplies a conversation ID and verifies the matching Owner grant/thread is selected and marked-read refresh is requested; test remains unexecuted.
- [x] Owner/Recipient folder search behavior corrected for queries matching the folder name itself.
- [x] Added PostgreSQL cross-instance PDF preparation locking and lock probing using a dedicated NullPool connection engine; normal app DB pool remains available for page progress and auth queries.
- [x] Preparation worker re-sweeps prepared-page objects after it observes revocation/disable/delete, covering a final-write race after the Owner's initial cleanup.
- [x] Folder create/rename maps unique-name races to a clear 409 response; folder metadata fields are bounded in the Owner UI.
- [x] Folder assignment action is disabled while any contained PDF is disabled, and the folder card explains the exact enablement requirement.
- [ ] Implementation is source-reviewed only. No build/test/audit/CI/staging validation was run during the testing freeze. Point 1 remains open until assistant-executable implementation is complete; external configuration and physical acceptance remain Owner-blocked.

## Superseded Point 1 closure note — historical, not accepted — 2 December 2026

- [x] Recorded the earlier implementation checkpoint for traceability; its claim that Point 1 was complete was incorrect and is superseded by the Owner-confirmed full-replacement requirement below.
- [x] The profile-photo picker was removed because the approved design requires the static Vault Guardian avatar; no profile image upload/storage is part of the Owner identity.
- [ ] Point 1 remains ACTIVE. The full redesign is not accepted or closed, and Point 2 must not begin until Point 1 is truly implementation-complete.
- [ ] Build, tests, accessibility/contrast audit, screenshots and physical-device visual acceptance remain reserved for final A-to-Z and Owner-run acceptance.

## Point 1 continuation — honest Activity empty states

- [x] Full Access History now distinguishes a truly empty server history (total count zero) from a response that reports existing events but returns no event rows; the latter offers a refresh rather than falsely claiming no events exist.
- [ ] Source-only UI correction; no build/test run. Point 1 remains active.

## Point 1 continuation — Owner grant/device detail hierarchy

- [x] Owner grant status distinguishes Active, Paused (document disabled) and Revoked.
- [x] Expanded per-grant device details now show device label, abbreviated public-key fingerprint, key backing/security label, accurate access-expiry countdown/unknown state, and last-seen timestamp when the server reports one.
- [x] Added source assertions for key backing and unknown expiry states. No new endpoint or hardware-attestation claim was introduced.
- [ ] Source-only UI/test changes; no build/tests or device acceptance. Point 1 remains active.

## Point 1 continuation — batch upload control

- [x] Active Owner batch upload now exposes an explicit **Stop batch** control beside truthful overall/current-file progress. Stopping clears the local progress presentation and explains that files completed before cancellation remain uploaded; no automatic retry or false rollback is claimed.
- [ ] Source-only implementation; no upload/cancellation runtime test or build run. Point 1 remains active.

## Point 1 continuation — Recipient device profile clarity

- [x] Recipient Profile binding cards now show the first 16 characters of the local public-key fingerprint in a monospace treatment, alongside the reported key-protection label and assigned-document binding.
- [x] Added source regression coverage for the Recipient profile's document-binding count and fingerprint display.
- [ ] Source-only update; no build/test or physical-device acceptance. Point 1 remains active.

## Point 1 continuation — global Owner avatar verification cue

- [x] Global Owner profile action now overlays the verified badge on the fixed Vault Guardian mark, matching the Owner profile workspace and Recipient-side Guardian identity card.
- [x] The badge is decorative within the button; the parent action retains the canonical accessible profile label.
- [ ] Source-only UI update; no build or screenshot/device acceptance. Point 1 remains active.

## Point 1 continuation — verified Owner profile surfaces

- [x] Global Owner profile dialog now shows the same fixed canonical name/role, original brand avatar, and verified identity status as the Owner profile workspace.
- [x] Header profile action exposes the canonical accessible label “Open Owner profile for FolioVault Owner”.
- [x] Source regression assertions cover the verified badge and canonical header action semantics.
- [ ] Source-only updates; no build/test or visual acceptance. Point 1 remains active.

## Point 1 continuation — explicit global role switching

- [x] Global bottom navigation and wide-screen rail now label the Recipient destination **Recipient** rather than only “Library”, making Owner ↔ Recipient role switching unmistakable while the Recipient workspace itself continues to use “Library” as its content section.
- [x] Existing navigation IDs, role state and notification routing are unchanged.
- [ ] Source-only label change; no build or visual/device acceptance. Point 1 remains active.

## Point 1 continuation — compact protected-reader controls

- [x] The protected reader's zoom, page navigation, Bedtime and Reading Break control rail now supports horizontal scrolling on narrow widths instead of letting the controls compete for the same row and clip/overlap.
- [x] Added a stable accessibility/test tag for the control rail and updated the reader UI regression assertion.
- [ ] Source-only update; no build, UI tests or narrow-device screenshot review run. Point 1 remains active.

## Point 1 continuation — Activity/Storage information architecture

- [x] Moved the full Access History surface from Storage into Activity alongside renewal requests and notifications. Storage now focuses on object inventory, registered/orphan distinction and storage operations.
- [x] Owner Overview's “View all” recent-security-activity action now opens Activity, where the full history has refresh and clear-with-confirmation controls. Clearing history still explicitly does not revoke access.
- [x] Added source regression coverage for the Overview → Activity → Access History navigation path.
- [ ] Source-only UI/test update; no build or tests run. Point 1 remains active.

## Point 1 continuation — Owner overview security feed

- [x] Owner Overview now includes the three latest server-returned access/security events, with event type, document title, recipient/device context and timestamp; it distinguishes history still loading, truly empty history and an empty event response with a nonzero total.
- [x] Added a direct “View all” action from the overview preview to the existing Storage/Access History section; no new endpoint or fabricated event data.
- [x] Event labels are humanized with PDF/FCM/API acronym casing.
- [x] Added source regression coverage for the recent-event preview using a server-shaped DTO.
- [ ] Source-only implementation/test changes. No build/tests run; Point 1 remains active.

## Point 1 continuation — global Vault Guardian avatar consistency

- [x] The shared Recipient-side Vault Guardian identity card now uses the original FolioVault brand mark beneath the verified badge, matching Owner profile and chat surfaces; the server-reported presence/last-active text remains unchanged.
- [x] The Owner PDF grant section is now compact by default, with active/total count and explicit disclosure for detailed per-grant controls.
- [x] Updated regression source for the Owner grant disclosure; no test run performed.
- [ ] Source-only. No build, screenshot or physical-device review; Point 1 remains active.

## Point 1 continuation — Owner document grant decluttering

- [x] Owner PDF cards now show a compact recipient-access summary with active/total grant counts; individual activation/device controls are tucked behind a per-document **Manage / Hide** disclosure instead of stacking all grant controls on every library card.
- [x] Added source regression coverage that grant actions are collapsed initially and become available after the Manage disclosure is opened.
- [ ] Source-only UI/test update; no build or tests run. Point 1 remains active.

## Point 1 continuation — consistent Vault Guardian and touch/motion polish

- [x] Global Owner profile dialog and header avatar now use the same original FolioVault Vault Guardian mark as the Owner profile workspace.
- [x] Recipient-facing chat inbox and selected thread use the fixed Vault Guardian brand avatar for Owner identity; recipient avatars remain participant initials.
- [x] Workspace tab touch targets now meet the 48dp minimum, and avatar palette selection targets are 48dp.
- [x] FolioVault brand-mark alpha and scale entrance both honor Android's disabled system animator setting.
- [x] Owner workspace hero title no longer uses the obsolete editable profile name; it is the concise fixed “Your secure library” title.
- [ ] Source-only updates. No build, tests, screenshots, accessibility audit or physical-device acceptance was run; Point 1 remains active.

## Point 1 continuation — fixed Owner identity and navigation hierarchy

- [x] Removed the legacy saved display-name/avatar-palette dependency from the Owner profile dialog and header action. The canonical Vault Guardian identity is now consistent across the Owner workspace, global profile dialog, profile header action and Recipient-facing chat identity.
- [x] Owner profile and Owner chat now use the original FolioVault brand mark as the fixed Vault Guardian avatar; Recipient participants retain their own initials/avatar treatment.
- [x] Added source regression assertions that the Owner profile states the identity is fixed and no editable display-name label remains.
- [x] Avoided duplicate navigation: the app-level Library/Chats/Owner bottom bar (and wide-screen rail) remains the single global destination switch; Owner/Recipient internal workspace tabs remain compact top pill tabs.
- [ ] Source-only implementation/test updates; no build or tests run. Point 1 remains active until the full replacement scope is complete.

## Point 1 implementation batch — 2 December 2026

- [x] Owner profile now uses the canonical fixed identity **FolioVault Owner** / **FOUNDER & SOLE OWNER**, original FolioVault Vault Guardian brand mark, and a verified-identity status; name/avatar photo replacement and avatar-color editing are removed from Owner identity.
- [x] Owner and Recipient inner workspace tabs were restored to the top pill navigation to avoid stacking a second bottom bar on top of the app-level Owner/Recipient/Chats bottom navigation (which already switches to a NavigationRail on wider layouts).
- [x] Removed the unused duplicate inner bottom-navigation component. Navigation hierarchy remains one clear app-level role bar/rail plus role-specific workspace tabs.
- [ ] Source-only changes. No build, tests, CI, audit, screenshots or physical-device acceptance were run.


## Current sequencing correction — 2 December 2026

- The earlier checkpoint that labeled Point 1 implementation closed and Point 2 started was premature and is superseded by the Owner-confirmed **full UI replacement** requirement above. Point 1 remains active until the full Owner/Recipient redesign is implemented; Point 2 must not be treated as started or complete yet.
- The local profile-photo picker was removed because the approved redesign brief explicitly keeps the static FolioVault/Vault Guardian avatar and does not authorize profile-image upload/storage.
- The interactive vault orbit, visible inspection cue and responsive server-authorized reveal are limited preparatory UI source changes; they do not close Point 1 or advance the sequence.
- Final build/tests and physical visual acceptance remain at the end; no validation was run in this correction.

## Point 2 continuation — accessible mounted-display state

- [x] The 3D vault semantics now announce the display state (Sealed, Entering access code, Verifying with server, Door opening, Unlocked, Access error) in addition to the drag-to-inspect instruction.
- [x] Added source regression assertions for the sealed and server-authorized unlocked states.
- [ ] Source-only semantics/test update; no build or runtime test. Point 2 remains active.

## Point 2 continuation — accessible 3D inspection affordance

- [x] The embedded GL vault scene exposes the accessible instruction “Interactive three-dimensional vault. Drag to rotate the view.” and the visual “DRAG TO INSPECT” cue.
- [x] Added a source regression assertion for the interaction description.
- [ ] Source-only; native gesture and GL scene still require runtime/physical-device validation. Point 2 remains active.

## Point 2 continuation — mounted keypad/camera coherence

- [x] The sealed activation stage now holds the front-facing vault camera steady while the integrated Compose keypad is in use, preventing the 3D mounted plate from drifting away from its screen overlay during rotation.
- [x] Camera orbit becomes available on the server-authorized reveal/open stage, where the user can drag to inspect the opened vault. The reveal stage carries the “DRAG TO INSPECT” cue and accessible orbit semantics.
- [x] Added source assertions for the sealed keypad stage and unlocked orbit affordance.
- [ ] Source-only interaction update; native GL gesture, camera alignment and physical visual acceptance remain unverified. Point 2 remains active.

## Point 2 continuation — keypad ergonomics and short-screen layout

- [x] The integrated keypad now uses a larger 220–250dp panel on standard phone layouts, with a 180–220dp compact panel on narrow/short windows; the panel is height-constrained and vertically scrollable when needed.
- [x] Activation keypad keys, toggle, clear, backspace and Unlock now have at least 48dp touch targets. The panel retains the mounted glass treatment and readable code/status display.
- [x] Added source assertion for the keypad key touch-target size.
- [ ] Source-only layout/test update; no build, keyboard/IME, short-landscape screenshot or physical-device acceptance. Point 2 remains active.

## Point 2 continuation — live mounted vault display

- [x] Added a renderer-owned display-state contract (sealed, entering, verifying, opening, unlocked, error). The physical segmented strip on the door changes state from the Compose activation flow and server-returned binding reveal.
- [x] The display uses status colors only and never draws or stores the one-time activation code.
- [ ] Source-only OpenGL/Compose change; no runtime GL test, screenshot, animation test or physical-device acceptance. Point 2 remains active.

## Point 2 continuation — activation code keypad correctness

- [x] The server-generated activation code is formatted as **XXXX-XXXX-XXXX**. Vault text entry and integrated keypad now canonicalize the 12 safe characters and insert separators automatically, so the keypad can enter the exact code format without a missing hyphen key.
- [x] The display count reports 12 actual code characters rather than counting formatting separators; Backspace re-normalizes the code safely.
- [x] Added source unit assertions for separator formatting, invalid-character filtering and the 12-character cap.
- [ ] Source-only change; no build/test or server roundtrip validation. Point 2 remains active.

## Point 2 continuation — repeat-document activation flow

- [x] When an already configured Recipient adds another PDF, ActivationScreen now opens directly to the integrated vault keypad and retains the saved server address instead of re-showing the initial server-setup step.
- [x] The keypad stage still provides an explicit Back to documents action, and activation remains the same server-verified one-time code bound to the current device key.
- [x] Added source regression coverage for the repeat-document path (no server setup screen, integrated keypad and back action).
- [ ] Source-only implementation/test; no build/test or physical device run. Point 2 remains active.

## Point 2 continuation — mechanical lock motion

- [x] The central steel wheel now rotates as the vault reveal animates, using its own local transform so the wheel/spokes move together while the door leaf swings on its hinge.
- [x] The native GL renderer continues to use dirty rendering and reused transform matrices; wheel motion follows the server-triggered door-open animation only.
- [ ] Source-only change; no GL runtime, animation smoothness, device performance or screenshot test. Point 2 remains active.

## Point 2 implementation continuation — 3D Vault scene and reveal

- [x] The procedural OpenGL ES Vault now includes a surrounding chamber/floor, raised armored door bevel rails, perimeter lock fasteners, a recessed electronic access module, segmented non-secret status display and raised keypad geometry. Compose's server-gated keypad is mounted visually over the corresponding door module.
- [x] Vault lighting now combines key/fill illumination, tighter metal specular highlights and a subtle rim/Fresnel edge; the shader camera position follows the actual orbit yaw/pitch.
- [x] Native GLSurfaceView touch handling now receives drag gestures directly and rotates the camera, avoiding reliance on Compose pointer interception over the embedded GL surface.
- [x] The door reveal swings to a wider 95-degree angle and retains the server-authorized animation path.
- [x] Vault reveal animation state is keyed by device + document + activation reference, so a second PDF on the same device receives a fresh reveal instead of reusing the previous grant's visible state.
- [x] GL renderer transform matrices are reused per frame to reduce repeated matrix allocations during the multi-part door render.
- [ ] This is source-only. No GL build, runtime frame/performance test, screenshots or physical-device acceptance run. Point 2 remains active.

## Point 1 implementation closure — 2 December 2026

- [x] Completed the assistant-executable source implementation pass for the full Owner/Recipient UI replacement: global role navigation, Owner and Recipient workspace information architecture, canonical fixed Vault Guardian profile/avatar, Owner overview/live metrics/recent security activity, document/folder library and assignment surfaces, upload/progress/stop-batch feedback, Activity/Storage separation, inbox/thread identity and hierarchy, recipient binding profile, and protected-reader visual/control layout.
- [x] Removed clutter in Owner grant cards with a Manage/Hide disclosure and exposed the meaningful device/key/expiry details when expanded.
- [x] Reconciled the app-level navigation to one explicit Recipient/Chats/Owner bottom bar or wide-screen rail; inner workspace tabs remain top pills to avoid duplicate stacked navigation.
- [x] Source regression tests were updated for the fixed Owner identity, profile semantics, grant disclosure, Owner overview recent events/Activity navigation, Recipient fingerprint and reader control rail.
- [x] Point 1 is now **implementation-complete for sequencing**. Point 2 may begin. This is not a claim of build/test pass, final screenshot acceptance, contrast/accessibility audit or physical-device acceptance; those remain in Point 6/final A-to-Z.
- [ ] No build, tests, CI, audit, migration validation, screenshots or physical-device acceptance were run in this implementation pass.

## Point 2 implementation closure — 2 December 2026

- [x] Completed the assistant-executable source implementation pass for the server-authorized Vault onboarding: separate server URL setup, full-screen procedural OpenGL ES vault geometry, mounted glass keypad/display, 12-character code formatting, sealed/verify/open/unlocked/error display states, wider door swing and rotating lock wheel, native orbit on the authorized reveal stage, exact-binding reveal reset, and folder/single-document routing after the reveal.
- [x] The only server-verified credential remains the Owner-issued one-time activation code; it is cleared from UI state after success and is never shown again in the reveal. No separate reusable passcode API was invented.
- [x] Point 2 is now **implementation-complete for sequencing**. Point 3 may begin. This does not claim photoreal imported assets, GL runtime/performance validation, screenshots or physical-device acceptance; those remain in Point 6/final A-to-Z.
- [ ] No build, tests, CI, audits, migration validation, GL runtime or physical-device acceptance was run in this implementation pass.

## Point 3 implementation closure — 2 December 2026

- [x] Completed the assistant-executable source implementation pass for full-document server-side PDF preparation and protected reader: persistent job state/progress, cross-process advisory lock, resumable per-page encrypted prepared artifacts, retry/backoff, revoke/disable invalidation, bounded renderer concurrency, worker memory/CPU/time limits, encrypted page storage, watermarked page output, authenticated page fetch, and cold/warm cache handling.
- [x] Android source includes continuous page rendering, page-specific zoom, direct page navigation, Reading Break, Bedtime/warm tone, long-document slider scalability, retry/reopen recovery, bounded bitmap cache and memory-pressure handling.
- [x] Point 3 is now **implementation-complete for sequencing**. Point 4 may begin. Long-document, low-memory, cold/warm, process-restart, screenshot and physical acceptance remain final A-to-Z/Point 6 validation—not claimed as passed.
- [ ] No build, tests, benchmark, CI, audit, migration validation or physical-device acceptance was run during this implementation pass.

## Point 5 implementation continuation — preparation expiry safety

- [x] PDF preparation worker now checks the exact device binding's access expiry before starting, before each page render, after rendering, after encrypted object write, and before marking the job READY.
- [x] If access expires during preparation, the job fails with an expiry-specific code, resets ready-page count and purges only that document/grant/device's prepared-page objects. A job can no longer finish READY after the bound access window has expired.
- [x] Added backend source regression coverage for aware UTC, naive SQLite UTC, future/past and missing expiry timestamps.
- [ ] Source-only security correction/test; no backend tests, migration validation, build or staging verification run. Point 5 remains active.

## Point 4 implementation closure — 2 December 2026

- [x] Completed the assistant-executable source implementation pass for Owner/Recipient folder and document assignment, recipient/device-scoped inventory, per-grant activation references, atomic multi-PDF assignment/rollback, safe folder deletion/unassignment, staging auth and signed device-proof endpoints, private encrypted storage, server-side preparation/page endpoints, and source migration consistency.
- [x] Source migration head remains **0020_reader_presence**. Staging remains at **0015_capture_policy_state** and is intentionally not upgraded during the implementation/testing freeze.
- [x] Point 4 is now **implementation-complete for sequencing**. Point 5 may begin. Staging migration execution, auth/PDF roundtrip, integration tests and any deployment are deferred to final A-to-Z; no production changes are authorized.
- [ ] No tests, build, CI, migration validation, staging roundtrip or deployment was run during this implementation pass.



## Point 5 continuation — device-local reader recovery and bounded vault inspection

- [x] Protected Reader now saves the last visible page per document/device-binding identity using a compact SHA-256-derived preference key; the raw activation reference is not used as a preference key. On a later Reader session, the saved page is restored after the document page count becomes available.
- [x] Restore/save ordering is guarded so the initial LazyColumn page observation cannot overwrite a previously saved page before restoration completes.
- [x] The 3D vault reveal supports pinch-to-zoom with camera-distance bounds; camera updates are queued on the GL thread alongside orbit updates to avoid cross-thread matrix/camera mutation.
- [x] Protected PDF page panning is clamped to the visible zoom bounds; returning to 1× clears page offset.
- [ ] Source-only reliability/interaction changes. No build, tests, GL runtime, process-restart, memory, benchmark or physical-device acceptance was run. Point 5 remains in implementation; final A-to-Z verification is still reserved for the end.

## Point 5 implementation closure — 2 December 2026

- [x] Completed the assistant-executable source implementation pass for revocation/expiry/restart/low-memory/error handling: device-bound access checks, Owner session/token rotation/revoke paths, exact grant/device prepared-page invalidation, post-revoke cleanup sweep, PDF preparation expiry enforcement, page retry/resume, bounded renderer/page caches, memory-pressure recovery, access renewal and safe UI failure states.
- [x] Existing capture restriction/reset and Owner review paths remain source-implemented. AI chat, expanded moderation/violation classification and banning remain OFF/DEFERRED and retained on the checklist.
- [x] Point 5 is now **implementation-complete for sequencing**. Point 6 (final A-to-Z verification/build/APK and Owner acceptance) is active.
- [ ] Android Key Attestation trusted-root/revocation/challenge verification remains BLOCKED pending Owner-approved trusted verifier, signing identity and supported-device policy. FCM/background delivery remains Owner-config dependent. Do not claim hardware attestation or app-closed push acceptance.
- [ ] No final build/tests/audits/migration validation have been run yet; those start now in Point 6.



## Point 5 continuation — permanent device-key invalidation

- [x] Android Keystore signing now distinguishes a permanently invalidated P-256 key from a generic signing failure. It does not silently generate a replacement key for an existing device binding.
- [x] The repository returns an explicit DEVICE_KEY_INVALIDATED failure for signed API/chat/FCM registration requests; Recipient handling clears the unusable local access token and directs the user to have the Owner revoke the old binding and issue a fresh activation code.
- [ ] Source-only security handling. No Android build, Keystore invalidation simulation, tests or device acceptance was run. Point 5 remains active; final A-to-Z validation is reserved for the end.


## Point 5/6 continuation — key lifecycle and reader/vault ergonomics

- [x] Permanently invalidated Keystore keys are now detected both when retrieving an existing key entry and when signing. The app never silently replaces the key associated with an existing binding.
- [x] All repository signing paths (activation challenge, authenticated requests, chat proof and FCM registration) map invalidation to the explicit rebind-required error; the Recipient clears the unusable local access token and receives Owner-directed recovery guidance.
- [x] Reader resume preference identity now depends on the activation reference rather than document title, so an Owner title edit does not discard the saved page position.
- [ ] Source-only changes. No build, Keystore simulation, test, accessibility audit, GL runtime or physical-device acceptance was run. Point 5/6 implementation and final A-to-Z verification remain in progress.


## Point 6 implementation closure — 2 December 2026

- [x] Assistant-executable source pass for responsive/accessibility completion is closed for sequencing: compact/wide layouts, tablet/landscape content width, keyboard/inset-aware screens, independent light/dark themes, bounded progress semantics, screen-reader labels/state, 48dp keypad targets, animation-scale respect, accessible Reader navigation/zoom/bedtime controls, and Vault inspection semantics/gestures.
- [x] Latest source refinements add bounded PDF page pan, binding-stable Reader resume, GL-thread-safe pinch zoom in the unlocked Vault reveal, and explicit handling of permanently invalidated device signing keys.
- [x] Point 6 source implementation is complete for sequencing. Visual quality, contrast, keyboard/IME, screen-reader behavior, animation smoothness, GL/GPU performance, process restart, memory pressure and physical-device acceptance remain unverified.
- [ ] Final A-to-Z build/tests/audits/migration validation and APK assembly are not complete. Previous final workflow attempts failed before runner assignment (runner_id 0, no steps/logs); that blocked workflow has not been retried. No current workflow run is attached to the latest source head.
- [ ] Current source head at this checkpoint: 10cc626e5889951d7d69f58ccc97537d26fa9924. PR #7 remains Draft/Open/Unmerged. No final APK until successful build/artifact verification and Owner physical UI acceptance.

## Point 6 final A-to-Z checkpoint — blocked by GitHub runner allocation — 2 December 2026

- **Current PR #7 head:** `bcc9d4242b109ea0351f35f4f164ed8cc07ab46f` — Draft/Open/Unmerged.
- **Latest observed Final A-to-Z run:** `46914839307`, commit `a1b3db74952f406fc5b132646ebdf6971f3236b5`, completed **failure** before runner assignment. Backend and Android jobs both returned `runner_id: 0`, empty runner name, zero steps and no logs. This is a GitHub Actions runner allocation/account/repository setting blocker, not a source compile/test failure.
- The same runner-allocation failure pattern occurred in earlier run `46906657872`; do not repeatedly rerun a task that failed before execution.
- Current head `bcc9d4242b109ea0351f35f4f164ed8cc07ab46f` has **no workflow run** and no verified APK artifact. The connector's contents update did not trigger a run for this head; the available GitHub Actions connector exposes run/artifact reads and reruns, but no workflow-dispatch action.
- Final workflow is configured for an explicit final A-to-Z dispatch with `run_final_tests=true`; user/Owner must start it from GitHub Actions after runner allocation is restored. Do not merge, deploy, migrate staging/production or claim a final APK before a successful current-head run.
- [ ] Backend tests/audit/migration validation and Android build/unit tests remain unexecuted for the current head.
- [ ] No current-head APK artifact exists to provide.



## Section 1–2 execution update — 3 December 2026

- Section 1 — Owner Profile & Identity: current Owner profile/identity implementation reviewed. The fixed FolioVault/Vault Guardian identity, static brand avatar, sole-owner role and separate authenticated-session state are retained. Source implementation is present; final compile, accessibility/device review and A-to-Z verification remain open.
- Section 2 — Folder-Based PDF Management: fixed stale Owner inventory after folder mutations. Rename, delete, move-to-folder and remove-from-folder now use the unified `refreshDocuments()` cascade so the PDF/unfiled list, folder list, storage inventory, access history and related Owner panels refresh coherently.
- No tests, builds, audits, CI, staging checks or migration validation were run. Preserve the final A-to-Z testing freeze.
- Canonical repository: `shadman122001/foliovault-backend`. PR #7 remains Draft/Open/Unmerged. No merge, release, production deployment/migration, production secret change or destructive storage operation.

## CI and source-correction checkpoint — 3 December 2026

- The unintended automatic Final A-to-Z push runs 46959086718 and 46959236046 both completed with failure. Backend: 85 passed, 3 async tests failed because pytest-asyncio was not installed/configured; dependency audit and Bandit passed; migration checks were skipped. Android debug APK compilation failed in ActivationScreen, ChatInboxScreen, CommonComponents and ProtectedPageViewerScreen; see `docs/ci-checkpoint-2026-12-03.md` for exact compiler diagnostics.
- Corrected the Final A-to-Z workflow to manual `workflow_dispatch` only, with `run_final_tests=false` by default. Ordinary pushes no longer trigger this full suite.
- Source-only fixes for all reported Kotlin compile diagnostics and async pytest plugin configuration were committed. These corrections have not yet been compiled or tested; final A-to-Z verification remains pending.
- No APK artifact is available from these runs. PR #7 remains Draft/Open/Unmerged. Do not merge, release, deploy or run migrations without explicit authorization.


## Latest CI and Owner workspace correction checkpoint — 3 December 2026

- Final-verification run **47072759348** on `033a986968fbcaaacf92dfeca361934b321f2603`: backend job passed; Android debug APK assembled, verified and uploaded; Android unit tests completed **83 tests with 2 failures**. The failures were the 600dp landscape dashboard assertion (the test navigated away from the dashboard before asserting its title) and duplicate selected-folder title semantics.
- The pre-fix debug APK artifact is recorded in `docs/ci-checkpoint-2026-12-03.md`; it is not the latest source build and is not a final/release APK.
- Source corrections are now committed: `9f37e9ae46b358b8932b36b50e8afe8d50e5a0a8` (Owner workspace saveable navigation state, scroll reset and duplicate selected-folder heading); `ec170456592939491b1f1bdce5bed3b5fef3f7b2` (workspace transition/test semantics); `2288ef6442cb692aeaaa272f9d99873287dd450e` (landscape test now asserts the Owner dashboard hero/overview without navigating away).
- These changes have **not** been rebuilt or rerun. The next full A-to-Z run remains deferred until all assistant-executable implementation and documentation work is complete; do not start an intermediate run.
- Remaining external/Owner gates are unchanged: Firebase project/config and service credentials for FCM; approved trusted verifier/signing identity/device policy for full Key Attestation; physical-device visual, interaction, notification, performance and accessibility acceptance. These are not silently marked complete.
- PR #7 remains Draft/Open/Unmerged. No release APK, merge, production deployment/migration, production secret change or destructive storage operation.


## Staging integration ownership/configuration audit — 3 December 2026

- Read-only Render inspection confirms `foliovault-staging-api` currently points to repository `SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`, not the canonical repository `shadman122001/foliovault-backend` / PR #7 branch. Its latest Live deployment is commit `c6a5021d22cd5c186b2b72ea46f388803b9d22f3`. The service is not evidence that the current PR source is deployed.
- Read-only Neon inspection confirms the separate `foliovault-staging` PostgreSQL 18 branch `staging` is ready but its Alembic revision remains `0015_capture_policy_state`; current source migration head is `0020_reader_presence`.
- Do not claim staging integration is current-head verified. Updating Render's connected repository/branch and applying migrations 0016–0020 are staging changes and remain in the final A-to-Z phase; the available Render connector exposes no service repository/branch update operation. Do not change production.
- The source implementation and current-head CI corrections remain unverified until the single final A-to-Z run. PR #7 remains Draft/Open/Unmerged.


## Current handoff gate — 3 December 2026

- Current PR #7 branch head: `ab1147bedcee4860b11f441e8aa32f241ed12857`. The latest push-triggered runs were correctly **skipped** because the final workflow is now manual-only; there is no A-to-Z run attached to this current head.
- The previous run `47072759348` is pinned to old commit `033a986...`; it cannot verify the current corrections. Its backend passed, APK assembly/artifact verification passed, and 2 of 83 Android UI tests failed. Both identified issues have source/test corrections committed after that run; those corrections remain unverified.
- The next verification must be a new `workflow_dispatch` on the current head with `run_final_tests=true`. The available GitHub connector does not provide a workflow-dispatch operation, so it cannot launch that new run from this session. Do not rerun the old SHA.
- Staging also remains a handoff blocker: Render `foliovault-staging-api` is connected to the old `SH55052/foliovault-backend` repository/branch, and the separate Neon staging DB is at `0015_capture_policy_state` while source head is `0020_reader_presence`. Repointing the Render service requires a supported Render configuration action or Owner-side change; apply migrations only during the authorized final staging validation.
- All assistant-executable source corrections and documentation updates in this pass are committed. Remaining Owner/external gates are Firebase credentials/config for app-closed FCM, approved Key Attestation trust/signing policy and verifier hosting, Render staging source reconnection/migration, and physical-device acceptance. These remain explicitly open; no release/merge/production change is authorized.

## Owner-confirmed additions — 3 December 2026 (preserve as active scope)

- [ ] Use the Owner-supplied complete FolioVault multi-screen collage as the minimum visual-quality reference across Vault, Owner/Recipient dashboards, PDF reader, profile and messaging. The collage contains distinct panels; assess each panel individually. The accepted design direction is ultra-clean, macOS-inspired, premium enterprise product design with selective realistic liquid-glass/refraction/reflection and subtle water-drop material details. Light and dark themes must both be intentionally designed and equally polished. No visual downgrade to generic card dashboards or minor polish of the old layout.
- [ ] Improve the visual direction beyond the supplied reference where useful, without adding clutter, excessive gradients/glow, or animation that causes frame drops. Respect Android animator scale and device performance.
- [ ] Owner profile: premium royal default avatar; optional personal photo; 2 MiB configurable client-side image intake cap; explicit user-adjustable crop/position before save; bounded resize/compression; private local storage by default. Photo is cosmetic and must not modify fixed Owner identity or authorization. This supersedes earlier brief text that prohibited Owner photo upload; reconcile stale documentation accordingly.
- [ ] Simplify Owner Overview and Chats. Remove redundant panels/repeated information while retaining PDF/document lifecycle, folder management, recipient/user management, device-bound grants/revocation, required security/audit controls, notifications and essential server/storage visibility such as actual object-storage usage/capacity. Do not delete deferred AI chat/moderation/violation/banning checklist items; keep them OFF/DEFERRED.
- [ ] Add Android Storage Access Framework directory selection and safe recursive enumeration for folder upload. Upload supported PDFs as a controlled batch; preserve directory/subfolder organization in the library where supported by the data model; explicitly report unsupported file types and partial batch outcomes. Retain single-PDF and multi-PDF selection.
- [ ] Replace the fixed 20 MiB whole-file upload design with a bounded streaming/resumable upload architecture before raising/removing the cap. Include server-side configurable limits based on actual deployment capacity, storage quota enforcement, per-chunk integrity, idempotent upload sessions, cancellation/resume, incomplete-upload expiry/cleanup, PDF page/render resource limits and real byte progress. Do not use unbounded memory reads or advertise unlimited upload size.
- [ ] Improve server connection establishment and transient-failure recovery using bounded retry/backoff only for safe/idempotent operations. Never blindly retry a non-idempotent document/folder creation or upload without an idempotency key. Preserve clear error codes and truthful preparation progress.
- [ ] PDF preparation remains server-side and must finish for the entire document before the reader opens; progress must reflect persisted server state and page counts, with retry/recovery after transient failures or worker restart. All previous PDF reader requirements remain active.
- [ ] Resolve the active staging source/repository mismatch and validate the staging API against the same canonical branch before claiming PDF/server integration is working. No production configuration, secrets, destructive cleanup or migrations without explicit authorization.

This section is additive and supersedes conflicting older brief statements only where explicitly stated above. All prior Sections 1–12 and their deferred requirements remain preserved.
