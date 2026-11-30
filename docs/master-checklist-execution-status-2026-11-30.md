# FolioVault — Master Checklist Execution Status

Updated: 30 November 2026  
Working branch: `work/nonerror-batch-20261130`  
Documentation commit: `0592ec8571c4902c72d70d46ea4057638e9fd7cd`  
Latest code/test commit under validation: `41e6258363760057857fff4535ec353f7157dd3d`

## Execution summary

The original 14-section backlog was re-audited against the current working branch. Multiple items previously listed as ERROR/PENDING have since been implemented in code and are no longer part of the remaining checklist. This ledger distinguishes source implementation, automated validation, live staging evidence and physical-device/release acceptance; they are not interchangeable.

### Completed implementation batches

**Folder and upload**
- Owner Folder create, rename, attach existing PDF, detach/remove PDF, safe Folder delete and Folder-wide access revoke are present across backend API, Android repository/ViewModel and Owner UI confirmation flows.
- Multi-PDF Folder upload, per-file progress and byte-weighted aggregate progress are implemented. The 5-PDF picker cap was removed; server/client limits remain 20 MB per PDF and 100 MB per batch.
- Failed PDFs are retained for explicit retry; successful PDFs remain in the Folder. The upload id/content-hash guard recovers when the server committed an upload but the client lost the response.
- Expected Folder document count is created, migrated and checked before assignment. Removing/deleting/moving PDFs adjusts the target without falsely marking an incomplete batch complete.
- Repeated Folder assignment to the same active Recipient is rejected instead of creating duplicate grants.
- Folder cards reconcile registered source bytes against the actual encrypted object-store inventory, display matched counts and warn about missing registered objects.
- Folder revoke preserves encrypted PDFs while revoking active grants/devices and invalidating unused activation codes.

**Grant/device concurrency and access**
- Owner document, Folder, grant, device and activation-code changes use a consistent Folder → Document → Grant → ActivationCode lock order where applicable.
- Activation and Owner disable/revoke/reissue paths serialize against Folder revoke and other Owner mutations.
- ORM lock queries refresh already-loaded rows using `populate_existing=True`; regression test added to verify a preloaded Document reflects a concurrent committed change after the mutation lock.
- Renewal is server-issued and device-bound after Owner approval. Recipient self-approval is blocked. No raw API key is exposed to Recipient.

**Chat and notifications**
- Recipient starts the private chat request; Owner accepts/rejects. Backend, Android API, repository, ViewModel, screens, MainActivity and regression tests use that direction.
- Recipient report submission, Owner report inbox/review, dismiss/block-chat actions, audit state and notifications are implemented. Blocking closes only the chat; PDF grant/device access remains unchanged.
- Sent/Delivered/Seen receipts have a migration, backend endpoints, DTO/Retrofit/Repository, ViewModel and UI state. Message fetch marks Delivered; explicit Chat-view action marks Seen.
- Owner chat/report in-memory state is cleared when the Owner session ends. Owner Chat/report jobs are tracked and cancelled when that private state is cleared, preventing an in-flight response from repopulating the old session's cache.

**PDF and Android UI**
- PDF worker request cancellation kills and reaps the child process; corrupt-PDF upload rejection regression coverage was added.
- Owner header column width is constrained so security/refresh/sign-out actions remain visible on compact screens.
- Owner security-dialog selectors use unmerged semantics; latest completed Android tests validate the revoke-all and credential-rotation confirmation UI.
- Temporary upload copies are zeroed on early token/URL failure and in the request `finally` path. Retained retry copies are separate from request copies.
- Owner session-expiry cleanup clears failed-upload buffers and Owner-only state; ViewModel destruction also zeroes retained retry buffers.

**API and operations**
- All application API routes have explicit route-level rate limits except intentionally public health probes. Owner logout is limited to 10/minute and revoke-all sessions to 5/hour.
- Rate-limit limitations are documented: current SlowAPI counters are in-memory/process-local; shared/distributed enforcement and proxy client-IP behavior still require production deployment validation.
- Encrypted backup/restore utility, safe restore checks and PostgreSQL integration tests exist in source.
- CI now checks the triggering commit SHA, includes Android source paths for pull-request triggers, and does not cancel an in-progress validation run when a newer commit arrives.

## Automated validation

| Run | Commit SHA | Backend | Android no-APK unit tests | Result |
|---|---|---|---|---|
| `46477752222` | `1ee4cd399ae696de27f02f1d3b28ccdf39959ae5` | pytest, dependency audit, Bandit, PostgreSQL 18 migration validation and SQLite migration validation passed | `testDebugUnitTest` passed | Success |
| `46478847155` | `9f56df28138eec3a1b61a39c0eb277a6bf002662` | pytest, dependency audit, Bandit and both migration validations passed; pytest reported 72 passed, 4 warnings | `testDebugUnitTest` passed | Success |
| `46479125553` | `41e6258363760057857fff4535ec353f7157dd3d` | Includes new ORM identity-map freshness regression test | No-APK unit-test job queued/running | Pending at this ledger update |

Earlier Owner confirmation/continuous-viewer test failures were superseded by later source/test fixes; completed run `46477752222` passed both Android and backend jobs. The earlier Folder-detach import failure is also superseded; later backend pytest runs passed.

**No APK was assembled.** The workflow runs only `gradle --no-daemon testDebugUnitTest`; it does not call `assembleDebug`.

## Live environment — read-only checks only

### Neon
- Project: `foliovault`; PostgreSQL 18; AWS us-east-2 Ohio.
- Staging branch `folio-release-staging-2026-11-30` (`br-wandering-bar-bdcqxgki`) is at Alembic revision `0019_chat_message_delivery`.
- Staging schema contains `folders.expected_document_count`, `chat_messages.delivered_at/read_at` and `chat_reports` columns.
- Production branch `production` (`br-mute-moon-bd1hilky`) remains at `0005_device_access_expiry`. No production migration was executed.
- Staging and production `uploads` buckets are private and object storage is enabled.
- Staging currently has three registered PDF documents, all unassigned to Folders; each has a matching encrypted object. The staging `folders` table is empty, so per-Folder reconciliation has no live Folder sample to validate.
- Staging also contains eight encrypted document-key objects without matching Document rows, plus a separate storage-test marker. These are untracked candidates, not proven orphans. No object was deleted.

### Render
- Workspace and two staging services were inspected read-only; no service settings or deployments were changed.
- `foliovault-staging-test-api` is Live on an older feature branch, with no health-check path configured; working-branch code is not deployed there.
- `foliovault-staging-api` has a failed deploy caused by a Dockerfile-path problem.
- Both staging services use old branch/configuration state. The working branch is not deployed to either service. The production service was not changed.

## Remaining work — condensed 14-section status

Use `docs/remaining-only-master-checklist-2026-11-30.md` as the authoritative remaining-only list. In summary, the outstanding items are:
1. Owner identity/accessibility physical acceptance.
2. One upload edge case: if Owner authorization expires mid-Folder batch, `uploadFolderFiles` still treats that error as retryable. A targeted update attempt failed to match its source anchor and was not retried; failed-PDF bytes could therefore remain in the retry list until session cleanup.
3. Physical Folder CRUD/progress/retry acceptance; staging has no Folder-assigned sample.
4. Recipient Folder/viewer physical acceptance.
5. Owner Folder object reconciliation against a realistic staging Folder sample; review eight untracked encrypted object candidates and the storage-test marker before any cleanup.
6. Physical renewal approval/rejection and device-bound refresh acceptance.
7. Firebase/FCM setup is blocked on Owner-supplied project configuration.
8. Physical Chat/report/Delivered/Seen/reconnect acceptance.
9. Bangla/English/Banglish, large-font, 360dp, dark-theme, keyboard/IME and TalkBack acceptance.
10. Long-PDF, low-memory and physical viewer performance acceptance.
11. Physical Owner process-death/restart/session-expiry/device-binding acceptance.
12. Live Render staging configuration repair and approved current-SHA staging deployment; staging-to-production migration still requires backup/restore rehearsal and explicit approval.
13. Complete latest run `46479125553`; later APK artifact/build verification is a separate phase and is not started.
14. Android Key Attestation, shared/distributed rate limiting, independent security review, backup retention/restore, release policy and explicit PR/merge approval.

## Error rule and newly recorded error

- The Folder upload-on-session-expiry update attempt encountered a source-anchor mismatch. It was not retried; keep this as the single newly recorded code-update error in this pass.
- Other previous errors were re-audited against later commits and passing CI and were removed from the active error list where the implementation/test failures were demonstrably resolved.
- Any new failure must be recorded and the same failed task must not be retried in this phase.

## Release safety

- PR #5 and PR #6 remain Draft/Open/Unmerged; neither was merged.
- No production migration, deployment, secret change, object deletion, database cleanup, destructive operation or APK assembly was performed.
- Keep production at `0005_device_access_expiry` until the approved backup, restore, staging and release gates are complete.
