# FolioVault — Final A-to-Z Verification Plan

**Status:** Prepared only; NOT RUN.  
**Execution gate:** Run only after all implementation, configuration, integration and documentation work is complete and the Owner explicitly starts final testing.  

**Migration note:** The source migration chain currently ends at `0020_reader_presence`; staging is separately recorded at its deployed revision and must be upgraded only during the authorized final validation/deployment process.
**Repository:** `SH55052/foliovault-backend`  
**Current staging:** Render `foliovault-staging-api` → separate Neon project `foliovault-staging`; migrations through `0015_capture_policy_state`; private Object Storage bucket `uploads`.

## Phase 0 — Freeze and test environment

- [ ] Confirm final source commit and PR branch; freeze code changes for the test window.
- [ ] Confirm all CI test stages are manually gated and no unrelated test workflow is active.
- [ ] Confirm staging secrets/configuration exist without printing secret values.
- [ ] Confirm test database and object-storage bucket are staging-only; never point tests at production.
- [ ] Record test commit, workflow run IDs, artifact digests and exact failures.
- [ ] Do not repeat a failed test automatically; record its first failure, fix only if authorized within final test phase, then use the defined rerun policy.

## Phase 1 — Backend build, dependency and static security

- [ ] Install pinned backend dependencies in clean Python 3.11 environment.
- [ ] Run dependency vulnerability audit.
- [ ] Run Bandit static security scan.
- [ ] Run the full backend pytest suite against PostgreSQL 18.
- [ ] Run Alembic upgrade on a fresh PostgreSQL 18 database; assert head is `0020_reader_presence` (current source migration head).
- [ ] Verify schema invariants: device fingerprint length, device/capture policy tables, indexes, foreign keys and unique constraints.
- [ ] Run Alembic upgrade on SQLite and assert the same head revision.
- [ ] Confirm no test writes to production database, production bucket or production secrets.

## Phase 2 — Owner Profile & Identity

- [ ] Owner identity/profile and canonical identity-card presentation.
- [ ] Owner authentication, invalid credential, bootstrap, session expiry, logout and credential rotation.
- [ ] Recipient role does not expose Owner-only actions or Owner identity secrets.
- [ ] Compact/narrow layout and accessibility semantics.

## Phase 3 — Folder-Based PDF Management

- [ ] Create/list/rename folders; reject blank, duplicate and invalid names.
- [ ] Add/remove/move documents and preserve grants where required.
- [ ] Delete folder without unintended PDF/grant deletion.
- [ ] Multi-PDF folder: independent grant and activation reference per PDF.
- [ ] Upload batches: bounded real progress, stop-on-failure, cancellation, reset and busy-state lock.
- [ ] Validate file size/page limits, encrypted storage and cleanup behavior.

## Phase 4 — Recipient Folder Interface

- [ ] Assigned-folder inventory includes only documents authorized for that Recipient/device.
- [ ] Activation reference maps to the exact grant and approved device.
- [ ] Disabled/revoked/expired/blocked states disable protected Open action and explain recovery.
- [ ] Empty library, long titles, multiple PDFs and return-to-folder navigation.

## Phase 5 — Owner Folder Dashboard

- [ ] Folder/document/grant/device counts and state match server records.
- [ ] Storage inventory reports actual object count/bytes and folder association.
- [ ] Raw object keys remain hidden in default UI.
- [ ] Upload/delete/rename/move/assignment refreshes one coherent inventory.
- [ ] Destructive actions require confirmation and preserve grant/revoke invariants.

## Phase 6 — 24-Hour Access Renewal with Owner Approval

- [ ] Recipient request when access expires; no client-side self-renewal.
- [ ] Owner sees exact grant/document and approves or rejects.
- [ ] Repeated pending requests do not duplicate notifications.
- [ ] Renewal updates only the intended grant/device; other grants remain unchanged.

## Phase 7 — Notification System

- [ ] In-app notification open routes to correct PDF, renewal dialog or Chat.
- [ ] Owner renewal notification opens the matching approval request.
- [ ] FCM/app-closed push: execute only after Owner supplies Firebase project and valid configuration.
- [ ] Verify generic CHAT_MESSAGE_PENDING_REVIEW push opens the exact Owner/Recipient conversation and contains no message body, PDF title, activation code or token.
- [ ] Verify CHAT_REQUEST_PENDING and CHAT_REQUEST_ACCEPTED/REJECTED pushes open the exact conversation in the correct role without exposing request text.
- [ ] Verify CHAT_BLOCKED_BY_RECIPIENT, CHAT_REPORT, CHAT_BLOCKED_BY_OWNER and CHAT_REOPENED pushes route to the exact conversation; report reason stays out of push payload.
- [ ] Verify CHAT_MESSAGE_REVIEWED pushes route to the exact conversation after either participant's moderation decision and contain no message body.
- [ ] Android notification permission and physical push acceptance.
- [ ] Confirm no notification leaks PDF contents, tokens or activation codes.

## Phase 8 — Chat System Remaining Tasks

- [ ] Core text chat request, accept/reject, send/receive, read receipt, report/block/close/reopen and review queue.
- [ ] Server-side moderation blocks flagged outgoing messages before save/delivery.
- [ ] First/second strike state and Owner reset/audit behavior according to current documented policy.
- [ ] AI-integrated chat, extended violation handling and banning remain OFF/DEFERRED unless separately authorized; do not silently expand scope.

## Phase 9 — Mobile UI, Fonts & Text Layout

- [ ] 360dp portrait, 600dp/wide, landscape, large font scale, dark/light/system themes.
- [ ] Owner/Recipient dashboard layout, role switching, navigation and state preservation.
- [ ] Keyboard/IME, window insets, dialogs, loading/error/empty states.
- [ ] Touch targets, content descriptions, screen reader and contrast.
- [ ] Review the code-level premium UI pass: shared workspace hero on Owner, Recipient library and Chats; refined status chips/cards; Owner overview metric tiles.
- [ ] Confirm premium hierarchy, spacing, typography, contrast, touch targets and no clipping/overlap at 360dp, 600dp/wide, landscape and enlarged font scale.
- [ ] Check light/dark themes, screen reader semantics, keyboard/IME, loading/empty/error states and motion with system animations disabled.
- [ ] Owner reviews the visual direction and requests any final refinements before release.

## Phase 10 — Protected PDF Viewer

- [ ] Continuous vertical scroll with no Prev/Next paging buttons; verify bounded Go to page dialog/slider navigates to the selected page.
- [ ] Server-rendered watermarked page images; no raw PDF/page bitmap persisted on device.
- [ ] FLAG_SECURE and privacy veil; no share/export/print/download controls.
- [ ] Retry failed page, close-to-caller, multi-document navigation, zoom/reset.
- [ ] Long document, low memory, network interruption, process restart and cold/warm rendering.
- [ ] Very long document page-jump slider remains smooth and screen reader announces current page/total without creating per-page slider ticks.
- [ ] Revoked/disabled grant cannot fetch any page; response caching is disabled.

## Phase 11 — Owner Session & Access Security

- [ ] 24-hour Owner session, encrypted persisted session metadata, revocation and rotation.
- [ ] Recipient token remains memory-only; request proof-of-possession and nonce/timestamp replay protection.
- [ ] One grant binds to one Recipient and one approved key; other device rejected.
- [ ] Rebind only through Owner reset/approval; key loss/reinstall recovery.
- [ ] Key Attestation: test only after complete trusted-root, revocation, challenge and app-signing validation is implemented and production verifier hosting/policy is approved. Until then, do not claim hardware attestation.

## Phase 12 — Neon, Render & Storage Integration

- [ ] Staging API starts with production-like configuration and migration head.
- [ ] Owner bootstrap/login and authorized API flows against staging.
- [ ] Neon PostgreSQL and private Object Storage upload/list/read/delete behavior.
- [ ] PDF encryption/render/watermark roundtrip and access revocation.
- [ ] Rate limits, error responses, service logs and stability under expected student-scale load.
- [ ] Verify no secret values or document content appear in logs.
- [ ] Do not run destructive orphan cleanup or production operations.

## Phase 13 — Android CI & APK Verification

- [ ] Run Android unit tests after backend phase passes.
- [ ] Assemble debug APK; verify nonempty artifact, SHA-256 and upload.
- [ ] Record test reports and exact workflow run.
- [ ] Owner installs APK on physical Android device and completes the Owner-run acceptance checklist.
- [ ] Release signing, final/release APK, PR merge and production deployment are separate gates requiring explicit Owner approval.

## Final acceptance record

- [ ] Backend workflow result and commit:
- [ ] Android workflow result and commit:
- [ ] Debug APK artifact and SHA-256:
- [ ] Physical-device acceptance:
- [ ] Open blockers / first-failure notes:
- [ ] Owner approval for release actions:


## Prior attempt and current rerun gate — 3 December 2026

- Prior run **47072759348** (commit `033a986968fbcaaacf92dfeca361934b321f2603`) completed: backend passed; Android APK assembled/verified/uploaded; Android UI suite had 83 tests with 2 failures. Exact details and artifact digest are in `docs/ci-checkpoint-2026-12-03.md`.
- UI/test corrections after that run are committed on the current PR branch, but have not been built or tested. The prior APK does not represent those changes.
- Do not rerun that historical run: it is pinned to the old commit. The final A-to-Z rerun must be a **new manual workflow_dispatch** on the then-current PR branch head, with `run_final_tests=true`, after all source/configuration/documentation work is frozen.
- The GitHub connector currently supports reading workflow runs/artifacts and rerunning existing jobs, but does not expose workflow_dispatch. Therefore the new current-head run must be started from the repository's GitHub Actions UI unless a dispatch-capable authorized tool becomes available. Do not substitute a rerun of the old commit.


## Staging drift discovered before final execution

- Render service `foliovault-staging-api` is Live but is connected to `SH55052/foliovault-backend` branch `feature/chat-ai-foundation`, not the canonical PR #7 source repository/branch. Its latest live commit is `c6a5021d22cd5c186b2b72ea46f388803b9d22f3`.
- Neon staging project `foliovault-staging` is ready on PostgreSQL 18, but its `staging` branch is at Alembic revision `0015_capture_policy_state`; current source head is `0020_reader_presence`.
- Before claiming current-head staging integration, the Owner must reconnect/repoint the Render staging service to the canonical repository and PR branch, confirm the correct staging environment variables, and only then run migrations 0016–0020 against the staging database as part of the final A-to-Z phase. No production environment is involved or authorized.
- The current Render connector has no repository/branch update operation. Do not create a replacement service, change credentials, or deploy a different branch without explicit approval.
