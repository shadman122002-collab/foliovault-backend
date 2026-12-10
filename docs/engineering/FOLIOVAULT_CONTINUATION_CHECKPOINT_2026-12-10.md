# FolioVault continuation checkpoint — 2026-12-10

## Canonical project state
- Repository: `shadman122007/foliovault-backend`
- Working branch: `work/folio-ui-source-completion-20261209`
- PR: #8 (open, draft, unmerged; verify current state before continuing)
- `main` remains untouched.
- Latest recorded branch commit at checkpoint creation: verify the branch ref before continuing.
- Do not merge or deploy to production without explicit approval.

## User's completion rule
Do not send routine/intermediate progress reports or announce partial completion. Only call the app complete when every required UI, functionality, backend, storage, deployment, security and verification gate is actually complete. Provide the final APK only after the full acceptance workflow. Never claim a build, test, deployment or inspection was performed unless it was.

## Source-library inspection
The Library folder `/FolioVault/Source Materials/` contains 13 files, including `refimg.zip`, `Pasted text(2).txt`, the Engineering Charter, zero-based UI research/design spec, research addenda, implementation/audit records, and 2026-12-08 completion-gate DOCX/PDF. The ZIP passed integrity validation and contains 29 JPEG images; all 29 were opened individually. Image 19 is `fav.jpeg`, the FAV Natural Glass Gradient reference. All 13 listed files were read; note that `Pasted text(2).txt` ends with the literal truncation marker “Context window full”, so its source itself is incomplete and must not be described as a complete A-to-Z transcript.

## Current source changes made on the working branch
1. Added migration `0010_owner_folders`, a `folders` table, optional `documents.folder_id`, and a Folder model.
2. Added server-backed Owner folder routes: create/list/rename/delete, move document into/out of folder, issue one single-use 24-hour activation code per PDF in a folder. Folder deletion preserves PDFs. Folder-level code issuance requires every PDF in the folder to share one Recipient label and rejects disabled/banned/already-bound documents.
3. Added server-side permanent document deletion: disable access, revoke device bindings, invalidate unused activation codes, cancel preparation, remove original and prepared-page storage objects, and delete grant-scoped chat/renewal/notification/preparation records. Document-ban and full-device-ban semantics remain separate.
4. Added Android API DTOs/Retrofit/repository and Owner ViewModel/UI wiring for folders, moving PDFs, folder assignment codes and server deletion.
5. Added Recipient folder metadata to persisted bindings and grouped the Recipient library by folder.
6. Added explicit copy controls for single-document and folder-batch one-time activation codes.
7. Increased natural-scene visibility and applied a restrained scene-matched fern/moss/mist gradient; made glass and porcelain surfaces more translucent. Added the opalescent 3D vault to Owner sign-in and a Recipient post-activation vault-opening reveal.
8. Changed UI acceptance workflow to manual dispatch only so the frozen CI gate is not run before the full UI/source work is ready.

## Known production deployment blocker
Render production service `foliovault-api` was read-only inspected and still points to the old repository `SH55052/foliovault-backend`, branch `feature/multi-recipient-grants`, with auto-deploy disabled and a 2026-11-29 live deploy. Staging services also point to the old repository. This deployment drift is a likely cause of the reported 404s, but it has not been proven to be the only cause. No production configuration was changed. The available Render connector actions did not expose a safe existing-service repository/branch update. Do not create a new production service or rotate production secrets/master encryption keys; this could strand existing encrypted PDFs. Resolve the deployment source safely while preserving the existing database, object storage and encryption keys, with explicit production-change approval.

## Verification status
- Source reads and image inspection: performed as described above.
- GitHub source changes: committed to the isolated working branch.
- Gradle build, lint, Android tests, backend tests, APK build/install, live staging integration, and production endpoint verification: NOT RUN at this checkpoint.
- No final APK exists.
- The 404s for health/server status, chat and Recipient PDF opening remain unverified/fixed in the live production service.

## Next continuation steps
1. Verify branch head and PR state.
2. Static-review the newly added backend routes, migration, Kotlin DTOs/repository/ViewModels and Compose UI for compile/runtime issues; correct them before tests.
3. Add backend tests for folder CRUD/move/assignment, Recipient isolation, document deletion, storage cleanup failure/retry, chat cascade and ban-scope invariants.
4. Finish cross-OS UI/reference traceability and inspect all screen states, especially Owner sign-in vault, Recipient activation reveal, Owner/Recipient folder management, chat, PDF reader and profile.
5. Resolve safe staging deployment using non-production data and secrets; test health, chat, upload, PDF preparation/open, folder CRUD and deletion end-to-end.
6. Only after source/UI completion, manually run full CI/Android acceptance and build APK. Do not change production service or production data without explicit approval.
