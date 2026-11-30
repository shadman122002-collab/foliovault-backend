# FolioVault Controlled Release Runbook

This is a release procedure, not permission to deploy. Production migration, service configuration changes, deployment, storage cleanup, PR merge and release cutover require explicit Owner approval.

## Current environment facts — read-only inventory

### Source and CI
- Working branch: `work/nonerror-batch-20261130`.
- PR #5 and PR #6 are Draft/Open/Unmerged. PR #6 is an older backend-validation snapshot and is not synced to the latest working branch.
- Latest code/test commit at this runbook update: `41e6258363760057857fff4535ec353f7157dd3d`. Documentation commits may follow; freeze the exact SHA again before any approved release.
- Android CI is deliberately limited to `gradle --no-daemon testDebugUnitTest`; it does not assemble an APK. Runs `46477752222` and `46478847155` passed Android and backend checks. Latest run `46479125553` adds an ORM freshness regression test and was pending at last observation.
- No APK was assembled by this workflow or this task.

### Neon
- Project: `foliovault`; PostgreSQL 18; AWS us-east-2 Ohio.
- Production branch: `production` (`br-mute-moon-bd1hilky`), current Alembic revision `0005_device_access_expiry`.
- Staging branch: `folio-release-staging-2026-11-30` (`br-wandering-bar-bdcqxgki`), Alembic revision `0019_chat_message_delivery`.
- Staging has the expected-count, delivery/Seen and chat-report schema. The production branch does not yet contain this later schema.
- Both branches report the `uploads` object-storage bucket as private and enabled.
- Staging has three registered PDF documents, all currently unassigned to Folders, and three corresponding encrypted objects. Its `folders` table is empty, so live Folder-to-object reconciliation has no Folder sample.
- Staging has eight encrypted object keys without matching Document rows, plus a storage-test marker. They are untracked candidates, not proven orphans. Do not remove them without Owner review and backup.

### Render
- Production service `foliovault-api` remains on the old `feature/multi-recipient-grants` branch; no deployment/configuration was changed.
- Staging service `foliovault-staging-test-api` is Live on old branch `feature/chat-ai-foundation`, with auto-deploy off and no health-check path configured. The current working branch is not deployed there.
- Staging service `foliovault-staging-api` has a failed deployment due to a Dockerfile-path problem; its health-check path is also empty.
- Neither staging service was changed, reconfigured or redeployed by this task.

## Pre-release gates — all required

- [ ] Freeze and review the exact current source SHA; reconcile Draft PR #5/#6 and target branches.
- [ ] Latest backend validation is green: dependency audit, Bandit, pytest, PostgreSQL 18 migration chain through `0019_chat_message_delivery`, and SQLite migration chain through `0019_chat_message_delivery`.
- [ ] Latest Android `testDebugUnitTest` is green for the same exact source SHA. The workflow must not run APK assembly during this gate.
- [ ] Resolve the remaining Folder upload/session-expiry edge case and rerun the current-branch validation suite.
- [ ] Create a passphrase-encrypted database backup using `docs/database-backup-recovery.md`; store it independently of GitHub and Neon.
- [ ] Restore that backup to a new disposable PostgreSQL target; verify row counts, Alembic version and representative Folder/document/grant/device/notification/chat records.
- [ ] Inspect encrypted object-storage inventory and explicitly review the eight untracked staging candidates plus storage-test marker. Never assume that absence of a Document row alone authorizes deletion.
- [ ] Validate the staging database and object-storage behavior with a disposable Folder containing multiple PDFs, including upload retry/idempotency, Folder assignment/device binding, revoke, access renewal, reports and Sent/Delivered/Seen.
- [ ] Repair Render staging root/context/Dockerfile/health-check settings and deploy the exact approved SHA to a staging service. Verify health and confirm that staging is no longer on an old feature branch.
- [ ] Verify Render-to-Neon PostgreSQL connectivity and private object-storage upload/list/read/delete using disposable test objects.
- [ ] Verify all existing encrypted blobs remain readable with the configured master encryption key. Never rotate the master key without a rewrap/migration plan.
- [ ] Verify Render environment-variable names/presence without logging values: DB URL, Owner bootstrap secret, token-signing secret, activation pepper, master encryption key, object-storage credentials, CORS and public API base URL.
- [ ] Select production-capable hosting. Render Free is a test/hobby tier, not a production availability guarantee.
- [ ] Choose backup retention and a second storage destination. The current backup script does not schedule or independently upload backups.
- [ ] Decide whether Android Key Attestation is a production requirement and complete independent security review.
- [ ] Complete physical-device acceptance: Owner/Recipient, 360dp, accessibility, protected viewer, network interruption, low-memory, process restart, renewal and chat.
- [ ] Explicitly approve supported Android client policy, production signing identity, release window, rollback owner and merge/deployment actions.

## Controlled release sequence — only after all gates and approvals

1. Freeze the exact release SHA and review all source changes.
2. Capture and independently store the encrypted database backup.
3. Restore it into a clean disposable PostgreSQL database; verify the data and migration history.
4. Use the existing staging Neon branch already at `0019_chat_message_delivery` to validate the exact production migration path from `0005_device_access_expiry` through `0019_chat_message_delivery`. Do not use production as the first migration test.
5. Reconcile staging storage objects and verify that all registered PDFs map to the expected encrypted objects. Review untracked objects before any deletion.
6. Repair the Render staging service configuration and deploy only the approved backend SHA. Confirm the service points to the staging DB and private staging bucket.
7. Run automated and physical acceptance on staging: Owner login, Folder create/upload/retry/assignment/revoke, Recipient activation and device mismatch, PDF rendering, renewal approval/rejection, notifications, chat/report and Sent/Delivered/Seen.
8. Capture a fresh encrypted backup immediately before production cutover.
9. In the explicitly approved release window, apply the tested migration chain to production and deploy only the matching backend SHA. The service start command may run `alembic upgrade head`; therefore the deployment must not start before the migration/backup gate.
10. Verify service health, DB revision, object-store access, error logs, storage inventory and representative end-to-end flows. Do not print secret values.
11. If any check fails, stop rollout and follow the tested rollback/recovery plan. Do not blindly downgrade migrations or delete storage objects.
12. Retain the previous deploy and independent backup until post-release acceptance is complete.

## Operational rules

- Render auto-deploy is currently disabled on the inventoried services. Do not alter branch, root directory, Dockerfile path, health-check path, environment variables, plan or deployment state without explicit approval.
- Production Neon remains at `0005_device_access_expiry`; do not run migration commands against it as an exploratory test.
- Never put `.env`, raw database URLs, Owner passphrases, activation codes, signing secrets, encryption keys or object-store credentials in Git, logs or chat.
- Do not use Render ephemeral disk as backup storage.
- Do not set an IP allowlist that blocks recipients when mobile/cellular IPs change. Protected API access relies on signed device authorization, not a stable public IP.
- An ordinary Android app cannot lock the Android OS. Device Owner/DPC is a separately provisioned managed-device deployment.
- Hardware-backed key attestation is not currently implemented. Do not describe client-reported StrongBox/TEE levels as server-verified attestation.

## Rollback and recovery

- Prefer restoring traffic to the previous known-good backend deployment while retaining a backward-compatible database migration.
- Never delete/reset the production DB, reset the production branch, overwrite storage objects or rotate master encryption keys as a quick rollback.
- If full database restore is necessary, restore to a new branch/database first, validate it, then obtain explicit approval for cutover. Do not finalize/swap a Neon branch without a separately approved recovery plan.
