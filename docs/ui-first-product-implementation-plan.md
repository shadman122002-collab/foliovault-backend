# Superseding execution plan checkpoint — 4 December 2026

**Canonical repository:** `shadman122001/foliovault-backend`  
**Active UI branch:** `foliovault-full-ui-redesign-20261204`  
**Current execution phase:** Point 1 — full Owner + Recipient UI/UX implementation.  
**Verification gate:** no CI, build, unit test, UI test, Android test or APK until every UI section is implemented and the Owner explicitly authorizes final verification.

## Current implementation state
- Separate Owner/Recipient workspace navigation is implemented for mobile and tablet. Owner sign-in is an explicit entry action; authenticated Owner remains in Owner workspace until sign-out or session expiry. Owner chat notification deep links wait for authentication.
- Recipient Home dashboard, Owner Dashboard/storage summaries, Owner PDF/folder card refinements, shared Owner profile photo/medallion propagation, distinct Light/Dark palettes, warm-gold 3D vault geometry, shared liquid-glass surfaces and preparation/reader refinements are committed.
- The two approved Library reference boards were retrieved and inspected. The full-app board governs all roles/screens; only the white/light sections of the second board govern Light mode.
- The implementation ledger, source audit, master checklist, master handoff, current status and Google AI Studio brief have been updated.

## Remaining implementation work before verification
1. Complete the source-level comparison/refinement of every Owner Dashboard, Library, folder, upload, Activity, Storage and Profile section.
2. Complete the same pass for Recipient Home, Library/folder states, Notifications and Profile.
3. Finish Inbox/thread visual and interaction review, including empty/loading/error/request/review states and consistent Owner identity avatar.
4. Finish protected reader toolbar, page canvas, preparation, retry, privacy veil, reading break, zoom and long-document state review without changing the server-rendered/no-client-PDF-bytes contract.
5. Finish onboarding/vault sequence and unlock reveal visual pass while retaining server-authorized activation.
6. Review every dialog, menu, toast/banner, loading/empty/error/revoked/disabled state and both theme variants.
7. Review compact phone, regular phone, tablet, landscape, large font, keyboard/IME, semantics, contrast, touch targets and reduced motion in source. Physical visual acceptance remains Owner-run.

Do not mark the UI complete merely because code has been committed. Do not run CI/build/tests/APK before the above implementation is complete. Preserve all backend/API/security contracts and keep AI chat/auto-reply and expanded moderation/banning OFF/DEFERRED.

---

# FolioVault — UI-First Product Implementation Plan

**Status:** Active pre-release work  
**Current source of truth:** [Master Incomplete Task Checklist](master-problem-completion-checklist.md)  
**PR #7:** Draft/Open/Unmerged — `ui-first-messenger-profile-20261201`  
**Latest app/test commit:** `aef42def6b03935dbfa06ef486d443c83cbc7314`  
**Owner physical acceptance:** separate.

## Latest verified checkpoint

- Android run **735** (`46650679025`) passed unit tests, debug APK assembly, verification and upload.
- Artifact: [foliovault-debug-apk](https://github.com/SH55052/foliovault-backend/actions/runs/46650679025/artifacts/15490560391), 21,456,350 bytes; uploaded artifact SHA-256 `4cf754ab748705b2486fb191fdd2cde21a991684a40dd2e78e0f16ba009c14cb`. Debug/device-test build only.
- Backend run **525** passed 73 tests, dependency audit, Bandit, PostgreSQL 18 and SQLite migrations through `0015_capture_policy_state`.
- Read-receipt integration and signed-query canonicalization passed.
- Capture-policy persistence, enforcement, Owner reset/audit and migration 0015 are implemented and backend-validated. These are completed, not open implementation tasks.

## Active priorities

1. Finish premium UI consistency and state completeness across Owner/Recipient activation, library, dashboard/profile, folders/storage/security, Messenger and PDF viewer.
2. Finish automated responsive/accessibility checks beyond the 360dp inbox smoke test: 360dp/600dp/landscape, dark mode, large text, semantics and keyboard/insets where remote verification is reliable.
3. Verify Messenger request/moderation/review/reset, unread badge/read receipts and accurate error states.
4. Verify upload progress and batch failure/stop behavior, exact failed filename, retained earlier successes, offline/reconnect and Owner-session errors. No fake progress or automatic retries.
5. Continue all remaining assistant-executable items in Sections 1–11; the checklist is authoritative.
6. Render staging API remains unverified due to prior `failed to read dockerfile: open Dockerfile: no such file or directory` root/context mismatch. Do not repeat the same failed service action; proceed only if a new safe configuration path is available.
7. FCM remains inactive without Firebase configuration. Android Key Attestation is not implemented. AI runtime remains disabled pending eligibility/age, privacy, terms, safety, multilingual and cost approval.

## Owner-run physical acceptance

Owner must test activation/device binding and key-loss/reinstall scenarios; PDF scroll/zoom/low-memory; upload/storage/history; chat moderation and capture reset; notifications; IME/insets; responsive, dark, large-text and screen-reader accessibility on a real Android device.

## Release gate

Final/release APK is not started. Prepare it only after assistant-executable pre-APK tasks are complete and verified. Owner physical acceptance and explicit approval for merge/release/deployment remain separate.

## Security boundaries

One grant = one recipient + one approved cryptographic key; rebind requires Owner reset/approval. No IMEI or hidden hardware fingerprinting. Never send PDF bytes, page images, document keys, activation/share codes, tokens, credentials or private keys to AI. Hide raw object keys by default and never auto-delete unregistered objects. No production changes, merge or destructive storage action without explicit approval.


## Current execution checkpoint — 2 December 2026, 12:21 Bangladesh time

- Owner instruction: finish all non-testing work first; execute one complete A-to-Z testing phase only at the end. No new tests, audits, security scans or migration validation were started.
- Android/backend test stages are manually gated and require explicit `run_final_tests=true`. The final workflow defaults to false.
- Existing Android run **46823527782** is still at debug APK assembly according to the latest job status. APK verification/upload are pending; unit tests have not started. Job logs were unavailable from GitHub (BlobNotFound), so the build step's detailed progress/failure cannot be determined. Do not claim an APK from this run yet.
- Render staging Dockerfile issue is resolved: `foliovault-staging-api` is Live on separate Neon staging project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket. Staging integration/roundtrip checks remain deferred to final A-to-Z testing.
- Assistant-executable code/UI work must not interrupt the active Android workflow because its branch concurrency setting cancels in-progress runs. Documentation-only checkpoints were updated safely; wait for this run to finish before changing app/Gradle/workflow files on the same branch.
- External/Owner dependencies remain: Firebase config for FCM; approved trusted verifier/signing/device policy for complete Key Attestation; Google AI Studio premium UI design output/review; physical Android acceptance.
- Keep AI chat, extended moderation/violation handling and banning OFF/DEFERRED. PR #7 remains Draft/Open/Unmerged. No release APK, merge, production deployment or destructive storage operation is authorized.


## Superseding checkpoint — 2 December 2026, after non-test implementation + premium UI pass

- Owner instruction: complete all non-testing work first; perform one comprehensive A-to-Z test phase at the end. No new tests, audits, security scans or migration validation were started during this continuation.
- Android run **46823527782** completed successfully as a **build/artifact-only** run: debug APK assembled, artifact verified and uploaded; unit-test and test-report steps were **skipped**. Artifact: `foliovault-debug-apk`, 21,486,765 bytes, SHA-256 `d8560083abd56561ee3a3665646902386ee16e5dda6e3fce88c3a95cd8d617f3`. [Actions run](https://github.com/SH55052/foliovault-backend/actions/runs/46823527782). This artifact is from commit `2a3292ea16b9f8b748c4fd050c23173650d6e7c9`, before the premium UI edits below; it is not the latest UI build or a release APK.
- **Premium UI code pass completed last:** shared premium workspace hero added to Owner, Recipient library and Chats; Owner dashboard actions simplified around the hero; status chips/cards refined; Owner overview metric tiles polished. Changes are committed on PR #7. The latest UI edits have not been compiled or visually/device verified yet; that belongs in the final A-to-Z phase.
- PR #7 remains Draft/Open/Unmerged. No merge, release APK, production deployment/migration, production secret change or destructive storage action.
- Staging remains Live on separate Neon project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket. Staging roundtrip/integration validation is deferred to final A-to-Z.
- External/Owner dependencies: Firebase config for FCM; approved trusted verifier/signing identity/device policy for full Key Attestation; Owner physical Android acceptance. AI chat, extended moderation/violation handling and banning remain OFF/DEFERRED.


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


## Latest verification and continuation — 2 December 2026

- Android build-only run `46833607543` on PR head `b4ecb2fe9a7cc05ba7f1dbc26404e42f3932f5bc` succeeded: `assembleDebug`, APK artifact verification, and artifact upload succeeded. Android unit tests were skipped by the final-testing gate. This is a build success, not visual/device acceptance.
- The continuation branch is ahead of that built PR head. Additional backend changes reserve 100% progress for the committed READY state, use a thread-safe preparation task registry across TestClient event loops, and retain the document ID safely for post-delete artifact cleanup. These changes still need a build-only run after sync.
- Current continuation branch head: `b879d675637a6b2121fca2e45654226ad3cfa7e1`. PR #7 remains Draft/Open/Unmerged; no merge/release/production deployment performed.
- No tests/audits/migration validation have been run in this implementation phase. Final A-to-Z testing remains deferred.
- The backend workflow's migration-head assertion update remains BLOCKED by repository-tool safety: `.github/workflows/backend-validation.yml` still expects `0015_capture_policy_state`, while the new migration is `0016_pdf_preparation`. This needs an authorized repository edit before final backend validation.
