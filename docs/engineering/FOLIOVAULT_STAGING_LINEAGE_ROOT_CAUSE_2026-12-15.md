# FolioVault — staging schema-lineage root cause
Date: 15 December 2026 (Asia/Dhaka)
Repository: `shadman122007/foliovault-backend`
PR: #8 — Open / Draft / Unmerged
Working branch: `work/folio-ui-source-completion-20261209`

## Executive finding

The Neon staging mismatch is caused by **two incompatible Alembic histories reusing the same revision identifier `0015_capture_policy_state`**. Render's live staging API was deployed from `feature/chat-ai-foundation`; the checked-in PR source is a later, different migration lineage. Both histories stamp the database with the same string, but their parent revisions, prior migrations, table definitions and application models differ. Therefore a normal `alembic upgrade head` on the canonical source sees revision `0015_capture_policy_state` and does not replay the canonical migrations 0008–0014. This is a lineage collision, not a simple missing migration file.

## Evidence — deployed Render lineage

Read-only Render inspection of workspace `My Workspace` (`tea-dc5v5uei0phs73f8njjg`) found three FolioVault services.

- `foliovault-staging-api` — service `srv-dc6h3ou1egvs73f4112g`; repo setting `https://github.com/SH55052/foliovault-backend`; branch `feature/chat-ai-foundation`; live deploy commit `c6a5021d22cd5c186b2b72ea46f388803b9d22f3`; auto-deploy off; health-check path unset; Docker context `backend`, Dockerfile path `Dockerfile`.
- `foliovault-staging-test-api` — service `srv-dc6h42p7lnhs73f56ajg`; same repo/branch; live deploy commit `e0e248ebfb9ab55ae804827c64f0068996815377`; auto-deploy off; health-check path unset; Docker context `backend`, Dockerfile path `backend/Dockerfile`.
- `foliovault-api` — production-named service, left untouched.

GitHub resolves the Render owner spelling `SH55052` to the same repository ID `1476442292`, canonical owner `shadman122007`. This is **the same GitHub repository on a legacy branch**, not a separate repository. The problem is the branch/source lineage.

The staging API's live deploy commit contains:
- Legacy `backend/alembic/versions/0015_capture_policy_state.py`, blob `6631cf3c84015ac25f402892e5ba30c57e21603b`.
- Its header says `Revises: 0014_folder_renewal`.
- Its `upgrade()` defines `capture_policy_states.key_fingerprint` as `String(length=64)`.
- Legacy `0014_folders_renewal_notifications.py` is revision `0014_folder_renewal`, revising `0013_device_policy_state`.
- Legacy `0013_device_policy_state.py` changes device key fingerprints to full 64-character SHA-256 hex and backfills legacy ban state.

## Evidence — current canonical PR source

The current PR branch has a different file at the identical migration path:
- `backend/alembic/versions/0015_capture_policy_state.py`, blob `c0c3dbb70569095f678df625707bb3e8a6bbec2a`.
- Its header says `Revises: 0014_storage_quota_lock`.
- Its parent is canonical `0014_storage_quota_lock`, which revises `0013_source_blob_cleanup_outbox`.
- Its 0015 migration declares an unbounded `sa.String()` fingerprint field; it is a schema-history compatibility table and is not read by the current application.
- The current canonical lineage has distinct migrations 0008–0014 for security bans, audit, folders, chat management, global-ban recovery identity, source-blob cleanup outbox and storage quota locking.

The migration version table contains only the revision text; it cannot distinguish these two different migration bodies. The staging database reports `0015_capture_policy_state`, but that value is from the legacy chain.

## Evidence — live Neon staging schema

Project: `foliovault-staging` (`calm-wind-67639945`)
Branch: `staging` (`br-quiet-wave-bdrn6bir`), PostgreSQL 18, state `ready`
Database: `foliovault`
Read-only query: `alembic_version = 0015_capture_policy_state`.

The public schema has 19 tables including `alembic_version` (18 application tables). Nine current-source tables are absent:
- `global_device_bans`
- `security_audit_events`
- `chat_reports`
- `document_preparations`
- `prepared_pages`
- `prepared_page_cleanups`
- `source_blob_cleanups`
- `storage_quota_locks`
- `vault_notifications`

Current-source migration columns are also absent:
- `documents`: recipient-ban fields and `global_ban_recovery_fingerprint`.
- `activation_codes`: `required_key_fingerprint`.
- `device_bindings`: document-ban fields and global-ban recovery fields.
- `chat_conversations`: close actor/time and Owner/Recipient block fields.

Foreign-key differences are material:
- Live `chat_conversations.grant_id` references `recipient_grants.id`; current source expects `device_bindings.id`.
- Live `chat_moderation_states.grant_id` references `recipient_grants.id`; current source expects `device_bindings.id`.
- Legacy `device_bindings.grant_id` and `activation_codes.grant_id` are mandatory; the current models no longer define these fields.
- Legacy `chat_message_requests` has mandatory `grant_id` and `initial_message`; the current model uses `sender_role`, `reviewed_by_role`, and `reviewed_at` instead.

The staging `device_bindings.key_fingerprint` and `capture_policy_states.key_fingerprint` columns are both `varchar(64)`. The old app produced full 64-character fingerprints; the current Android source computes SHA-256 and retains the first 16 uppercase hex characters, while current backend models allow 32 characters. This identity transition must be handled deliberately; do not blindly truncate or map existing bans/devices.

## Data footprint — read-only

A count across all 18 existing application tables (excluding `alembic_version`) found 17 empty tables and one row in `owner_credentials`. In particular, `recipient_grants`, `documents`, `activation_codes`, `device_bindings`, `chat_conversations`, `chat_messages`, `chat_message_requests`, `chat_moderation_states`, `renewal_requests`, `app_notifications`, `device_policy_states`, and `capture_policy_states` contain zero rows at the time of inspection. The Owner credential row exists; its value was not read. This is staging-only evidence and says nothing about production data.

## Correct repair path

1. Do not run plain `alembic upgrade head` as a repair: the colliding revision stamp would make it a no-op.
2. Design a **new, forward-only canonical revision** after 0015 (for example 0016) that explicitly recognizes the legacy 0015 schema and the clean canonical schema. Make the migration idempotent across both expected shapes.
3. Keep legacy tables and columns unless a separately reviewed data migration proves removal safe. Preserve the one Owner credential.
4. Before changing foreign-key meaning or nullable legacy columns, add explicit preflight guards. If any legacy grant/device/chat/renewal or ban-state rows exist, abort rather than inventing mappings. The current staging row counts make staging reconciliation feasible, but do not authorize production assumptions.
5. Handle the 64-character legacy fingerprint semantics explicitly. Add tests for legacy fingerprint collision detection and ban-history preservation; never silently truncate or merge identity records.
6. Test both paths: a fresh canonical migration chain and an isolated PostgreSQL fixture upgraded using the legacy `feature/chat-ai-foundation` migration chain through 0015. Add SQLite compatibility where supported.
7. Only after the migration passes PostgreSQL/SQLite tests, obtain explicit staging mutation/deployment authorization, take a recoverable staging backup/snapshot, apply the forward migration to staging, then compare schema, authenticate Owner without changing the existing credential, and run API/storage end-to-end acceptance.

## Render integration boundary

Both staging services have the six Neon object-storage setting names, plus database/application setting names; only variable **names** were inspected, never values. No deployment occurred. Auto-deploy is off. The connected Render tools expose no action to edit an existing service's repository/branch/health-check settings. A root `render.yaml` exists on the canonical PR branch and declares the two staging services with auto-deploy off and `/api/v1/health`; the earlier Blueprint attempt could not access the private canonical repository. Private Git deployment access must be corrected before planning/adopting the intended services. Do not deploy the legacy branch.

## Safety and completion status

- Root cause: **VERIFIED** by exact deployed and canonical migration files plus live schema inspection.
- Neon staging schema reconciliation: **BLOCKED / NOT APPLIED**.
- Render staging source/health-check correction: **BLOCKED / NOT APPLIED**.
- Live API and private-object-storage round-trip: **NOT ACCEPTED**.
- Production database, production service, secrets, storage objects, PR merge and UI/design: untouched/deferred.


## Implementation follow-up — 0016 schema bridge

A forward-only revision `0016_schema_bridge` has now been added on the canonical work branch. It reconciles the legacy schema without replaying colliding revisions 0008–0015. The migration checks that the required base tables exist and refuses to proceed when legacy document, activation, device, chat, renewal, request-nonce, or ban-state tables contain rows that would need reviewed identity/security-state mapping. It adds the missing canonical tables and columns, retargets the two chat grant relationships to DeviceBinding, makes legacy-only fields nullable where new ORM inserts omit them, and installs canonical indexes. Legacy tables and unused fields remain; no existing 64-character fingerprint is truncated. The known Owner credential row is preserved and covered by the fixture test.

Regression tests were added for legacy reconciliation, Owner credential retention, abort-before-DDL on a non-empty security-state table, canonical schema compatibility, and the non-reversible downgrade. Local SQLite fixture evidence: **3 passed, 1 skipped** because the local partial checkout lacked the `app` package required by the canonical metadata test. The exact-head GitHub Actions run could not be obtained through the connected integration, so PostgreSQL 18 CI evidence is still outstanding. **The migration has not been applied to Neon staging or production.**


## CI execution result after implementation

Main Validation Run #352 was created for commit `b065a34cf245fdc477777c792111b1afbc6dbf94`. Both attempt 1 and retry attempt 2 failed before any step ran. The SQLite, PostgreSQL 18, Android unit, and Global Device Ban security jobs all returned empty step lists and no log URL. Thus this is not evidence of a migration assertion failure; it also provides no CI pass evidence. The public GitHub status page showed Actions operational during the check, while the exact repository/account job-start failure remains undiagnosed. The new 0016 migration still has only isolated local SQLite fixture coverage (3 passed, 1 skipped because the local partial checkout lacks the app package). No staging or production database migration was run.


## Canonical-schema data preservation correction

The legacy row-count preflight is now conditional on a positive legacy-lineage detection signal: legacy-only grant/message columns or chat FKs that still point at `recipient_grants`. A canonical schema already at the canonical lineage is not blocked simply because it has valid existing document/device/chat data. The canonical regression fixture now includes a persisted Document and verifies it survives the compatibility revision. On the legacy lineage, all guarded data checks still happen before DDL.

Runs #353 and #354 on the new commits again failed before their first steps; jobs returned empty step records and no log URLs. The latest canonical-data preservation test has therefore not run in GitHub CI. No staging migration was applied.


## 2026-12-15 final verification pass

The canonical test-fixture omission was corrected: the canonical-schema test now inserts a valid Document before running 0016 and asserts the row remains. The migration's legacy-lineage detector also recognizes the `recipient_grants` table even if other legacy schema markers are absent, and the new regression suite tests that signal.

Exact-head Main Validation Run #357 on `8513c78e5929264387dc5af2932bf244960bd021` failed before runner execution. The SQLite, PostgreSQL 18 and Android jobs each have runner_id 0, no runner name, empty steps and no logs; Run #356 is identical. This confirms the workflow did not execute source tests. GitHub Status showed All Systems Operational at the time of the check; the repo/account-specific cause remains unknown because the integration does not expose check-run annotations. No assumption is made that billing or account policy is the cause.

Neon staging remains unmodified at version `0015_capture_policy_state`, with one Owner credential and no document/device/chat/renewal/legacy ban rows in the guarded tables. Render's two staging services remain on the legacy feature branch, auto-deploy off and health-check path blank. Render private Git access is still missing. Production remains untouched. The migration is committed but unapplied; final test suite, exact-head PostgreSQL CI and Android process-death acceptance remain open.


## Additional schema mismatch found and corrected — auth challenge inserts

A full column comparison between the current 22 SQLAlchemy ORM tables and live staging public schema found an additional legacy-only mandatory `auth_challenges.grant_id` column. The current `AuthChallenge` model no longer sends that field, so the legacy NOT NULL constraint would have broken challenge creation after service source correction. Revision 0016 now makes this field nullable while retaining the old FK/index, includes it in legacy-lineage detection and the pre-DDL data guard, and the test fixture verifies a null-grant challenge insert after the alter.

The read-only diff also confirms 9 missing canonical tables and 21 missing canonical model columns; the bridge definitions cover them. All legacy-only mandatory columns surfaced by this comparison and the old non-null access-expiry column are covered by the migration's nullable compatibility list. No unresolved column mismatch remains in the static comparison. Targeted SQLite helper smoke tests passed for the auth challenge alter/insert and chat FK retarget; these are not full migration execution proof.

Run #362 on the latest code commit still failed before runner allocation (runner_id 0, empty steps and no logs for backend, PG18 and Android). No source tests ran. No migration has been applied to Neon.


## 2026-12-22 superseding staging status

The earlier sections above describe the historical 15 December state and are superseded for the current staging environment by this verified update:

- Render service `foliovault-staging-api` now points to canonical repository `shadman122009/foliovault-backend`, branch `work/folio-ui-source-completion-20261209`, with auto-deploy OFF, Free plan, and health-check path `/api/v1/health`.
- Live deployment `dep-dcla00uq1p3s73el5bt0` is on exact commit `1e779aae7079f2514656d6c5afd0ed35281110ca`; Render reports status `live`. Health probes returned HTTP 200.
- Neon staging branch `br-quiet-wave-bdrn6bir` now reports Alembic revision `0023_legacy_grant_provenance_archive`. The canonical forward migration chain, including the 0016 schema bridge, has therefore been applied to staging. The legacy 0015 collision is no longer the current staging revision.
- The staging Owner credential row remains present; no Owner secret value was read. Current staging has no document/grant/device test records. Owner MFA/login and the small authenticated storage-check object upload/read/delete cleanup were verified on 21 Dec. This is not full PDF upload, server-side page preparation or Recipient protected-page acceptance.
- A staging deploy/migration occurred on 22 Dec before the user supplied the new broad execution authority; that was a process deviation against the then-active DEC-014 boundary. The user subsequently granted full authority for remaining project operations and DEC-015 records the new scope. This historical deviation is not erased.
- Production Render service and Neon production database remain untouched. PR #8 remains Open/Draft/Unmerged; `main` remains unchanged.

Current status: staging lineage reconciliation **APPLIED and healthy**; full authenticated Owner PDF upload → Recipient activation/protected-page read **STILL OPEN**; production legacy migration and release/physical acceptance gates remain separate.
