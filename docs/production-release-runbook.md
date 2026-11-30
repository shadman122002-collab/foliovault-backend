# FolioVault Production Release Runbook

This document is a controlled release procedure. It is not permission to deploy. PR #3 remains Draft until the Owner explicitly approves the release.

## Current environment facts

- Backend PR target: `feature/multi-recipient-grants`.
- Feature work: `feature/chat-ai-foundation`.
- Current live Render service: `foliovault-api`, Free plan, Oregon, branch `feature/multi-recipient-grants`, auto-deploy off, health route `/api/v1/health`.
- Current Neon production branch: `production`, PostgreSQL 18, AWS us-east-2 Ohio, private Object Storage bucket `uploads`.
- At the last read-only inventory, production Alembic revision was `0005_device_access_expiry`; PR migrations through `0013_device_policy_state` were not yet applied.
- No production secret values are recorded in this repository or this runbook.

## Pre-release gates

- [ ] Current PR head is identified and PR changes are reviewed.
- [ ] Backend CI passes: dependency audit, Bandit, pytest, and SQLite Alembic upgrade through `0013_device_policy_state`.
- [ ] Android CI passes: unit tests and debug APK assemble.
- [ ] Create a passphrase-encrypted database backup using `docs/database-backup-recovery.md`; store it independently from both GitHub and Neon.
- [ ] Restore that backup into a new disposable PostgreSQL database and verify row counts, Alembic version and representative document/grant records.
- [ ] Clone/create a Neon staging branch and validate migration `0006` through `0013` there. Do not apply the chain directly to production as the first run.
- [ ] Confirm Neon Object Storage bucket `uploads` is private and service credentials have only the permissions required for upload/list/read/delete.
- [ ] Verify Render environment-variable names and presence without copying secret values into logs, issues or chat. At minimum review database URL, owner bootstrap secret, token-signing secret, activation pepper, master encryption key, storage credentials, CORS and public API base URL.
- [ ] Verify all existing encrypted blobs can still be read with the configured master encryption key. Never rotate that key without a rewrap/migration plan.
- [ ] Choose a production-capable hosting plan. Render Free is not a production availability guarantee, has a 512 MB memory limit, idle spin-down and an ephemeral filesystem.
- [ ] Agree on backup retention and a second storage destination. The manual script does not automatically upload or schedule backups.
- [ ] Approve supported Android client policy, production app signing identity, and whether Android Key Attestation is required. The current ban is registered-key identity, not immutable hardware identity.
- [ ] Explicitly approve the release window and rollback owner.

## Release sequence (only after approval)

1. Freeze the release commit and confirm the target branch and exact Git SHA.
2. Capture and independently store the encrypted backup.
3. Run a restore rehearsal on a clean disposable database.
4. Apply migrations through `0013_device_policy_state` to Neon staging and inspect:
   - `alembic_version` equals `0013_device_policy_state`.
   - `device_bindings.key_fingerprint` is 64 characters.
   - legacy 16-character fingerprints were recomputed from registered SPKI keys.
   - Recipient strike counts from older per-grant rows were combined into `device_policy_states` and old bans remain active.
5. Deploy the approved backend SHA to a staging Render service with the chosen non-Free production-like plan and private object storage.
6. Verify health, Owner authentication, upload/list/read/delete of a disposable test object, device activation/challenge/token exchange, protected PDF metadata/page responses, chat request/review and policy-ban behavior using automated tests.
7. Promote the staging database migration and deploy only the matching backend commit in the approved release window.
8. Verify service health, error logs, object-store access, storage inventory and DB migration version. Do not print environment values.
9. If a migration or service failure occurs, stop traffic/deployment and follow the tested rollback plan. Do not blindly downgrade migration 0013: it intentionally refuses to discard active Recipient policy state.
10. Keep the previous deploy and independent backup until post-release acceptance is complete.

## Important operational rules

- The Docker start command runs `alembic upgrade head`; deploying the feature code against production will therefore apply migrations automatically at startup. This must not happen before backup and staging validation.
- Render auto-deploy is currently disabled. A manual trigger or branch change can change the live service; neither is performed by this task.
- Never place `.env`, raw PostgreSQL connection strings, admin passphrases, activation codes, signing secrets or encryption keys in Git.
- Do not use Render ephemeral disk as backup storage.
- Do not set an IP allowlist that blocks recipients when their mobile/cellular IP changes. Keep the public API protected by signed device authorization rather than assuming an IP is a stable identity.
- An ordinary Android app cannot lock the Android OS. Device Owner/DPC is a separately provisioned managed-device deployment.
- Physical-device tests remain a required release acceptance step, but are intentionally outside this non-device work.

## Rollback

- Prefer restoring traffic to the previous known-good backend deployment while retaining the new DB migration if it is backward compatible.
- Never delete the production DB, reset the production branch, overwrite storage objects or rotate master encryption keys as a quick rollback.
- If a full DB restore is necessary, restore into a new branch/database first, validate it, then approve an explicit cutover. Do not finalize/swap a Neon branch without a separately approved recovery plan.
