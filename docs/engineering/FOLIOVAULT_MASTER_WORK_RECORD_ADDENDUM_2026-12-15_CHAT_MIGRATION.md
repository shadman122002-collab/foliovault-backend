# FolioVault Master Work Record — Addendum
Date: 15 December 2026 (Asia/Dhaka)
Canonical detailed record: [FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md](FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md)
PR: #8 — Open / Draft / Unmerged
Branch: `work/folio-ui-source-completion-20261209`

## Core engineering changes

### First-chat conversation creation race

Source commit: `b71824e0c4f4683593db6c73e066c556b2675502`

The first Recipient chat request used `SELECT ... FOR UPDATE` to find a conversation, then inserted when no row existed. A missing row cannot be row-locked. Simultaneous first requests could therefore collide on the unique `chat_conversations.grant_id` constraint and let one request fail with an unhandled integrity error.

The losing insert now catches `IntegrityError`, rolls back the losing transaction, reloads the winning conversation under a row lock, and continues into the existing pending-request guard. If no winning conversation exists, the original error is re-raised; unrelated integrity faults are not hidden.

Regression test source commit: `950986314d0e8024f18d6c327754c4a775ddb500`
- PostgreSQL-only concurrent test sends two first requests for one device.
- Expected result: one `201`, one `409 CHAT_REQUEST_PENDING`, one conversation and one pending request.
- The test module explicitly imports `ChatConversation` and `ChatMessageRequest`.

### Migration 0016 regression fixture hardening

Test source commit: `91f80b4346c5dcd8248854d7a740b202996a8388`

The previous auth-challenge insert used a nonexistent `device_id`. SQLite's default foreign-key-off setting allowed this invalid insert, so it did not prove the parent DeviceBinding existed. The fixture now enables SQLite FK enforcement and inserts a valid Document → ActivationCode → DeviceBinding chain before inserting AuthChallenge with `grant_id=NULL`. Owner credential retention is asserted afterward.

### PostgreSQL legacy-schema migration coverage

Test source commit: `5ce12d85a007ada42d7b31ce3fed891211c73ffb`

Added a PostgreSQL-only integration test that creates a uniquely named disposable schema in the CI PostgreSQL database, constructs the legacy 0015 table shape, invokes the actual `0016_schema_bridge` revision, checks the new tables and retargeted chat FKs, verifies `auth_challenges.grant_id` is nullable and the Owner credential is preserved, then inserts through the migrated FK chain. The schema is removed in a `finally` cleanup path. This test does not connect to Neon staging or production.

## Validation boundary

- These newly added tests have not yet executed.
- Main Run #366 on `950986314d0e8024f18d6c327754c4a775ddb500` failed before runner allocation. Backend SQLite, PostgreSQL 18 and Android jobs had no steps or logs. This is not a source test failure and not a pass.
- No workflow run was returned for `5ce12d85a007ada42d7b31ce3fed891211c73ffb` at the last lookup.
- PR #8 remains Open / Draft / Unmerged.
- Migration 0016 remains unapplied. No Neon staging/production mutation, Render deployment/config mutation, merge, secret change, production action, or UI work occurred.

## Current remaining gates

1. Execute the migration regression suite on SQLite and PostgreSQL 18, including the new disposable legacy-schema test.
2. Execute the PostgreSQL concurrent first-chat regression and the full backend suite.
3. Resolve GitHub Actions runner allocation, then execute Global Device Ban fresh-process emulator acceptance.
4. Resolve Render private Git Deployment Credentials and canonical staging service source lineage.
5. Only after tests and separate authorization, perform staging migration/API/storage end-to-end acceptance.
6. Independent security assessment, release signing and physical-device acceptance remain open.
7. UI/design/appearance remains deferred behind core functionality.


Follow-up regression assertion (test commit `0442ad60785b05895fa3d39cd27e7725e49e9a60`): both SQLite and PostgreSQL legacy-schema bridge tests now assert that `device_bindings.key_fingerprint` remains 64 characters wide. This guards against silently narrowing the legacy fingerprint storage representation during reconciliation. The assertion is source-only until the tests execute.


## Chat moderation reset/violation concurrency

Source commit: `de0d384e9081bbb8001c4a3bdde4cf763f1aaa20`
Regression source commit: `30623c71959a2a106e7252fc518ededca5df1ce0`

Recipient/Owner prohibited-message handling now loads its `ChatModerationState` row with `SELECT FOR UPDATE` and `populate_existing=True`. This serializes an in-flight violation counter update with the Owner's policy-reset bulk UPDATE. Without the lock, a violation that read the old count could commit after the reset and unexpectedly re-ban the chat policy. The existing moderation test now compiles the query with the PostgreSQL dialect and asserts `FOR UPDATE`.

Validation remains pending. Main Run #370 on commit `30623c71959a2a106e7252fc518ededca5df1ce0` failed before runner allocation; the backend SQLite, PostgreSQL 18 and Android jobs had no steps/logs. No test assertion ran.


## 2026-12-15 — exact-source SQLite execution for migration 0016

- Retrieved the current GitHub blobs for `backend/alembic/versions/0016_schema_bridge.py` and `backend/tests/test_migration_0016_reconciliation.py` from the work branch and reproduced them in an isolated local validation workspace.
- Verified byte-for-byte Git blob identity before execution:
  - Migration source: `6c7b2b870f69e7f9bee7a105158265a722cd73f7`.
  - Regression test source: `a62fcaea4f23fa58d61449d913e658fd91faf070`.
- Executed the checked-in test module against its SQLite legacy fixture:
  `pytest -q tests/test_migration_0016_reconciliation.py -k 'legacy_lineage_is_reconciled or legacy_security_rows_abort or recipient_grants_table_alone or bridge_is_forward_only'`
  Result: **4 passed, 2 deselected**.
- Passed coverage includes actual 0016 schema reconciliation, preservation of legacy tables/Owner credential/64-char fingerprint, FK retargeting to DeviceBinding, nullable legacy grant insertion with SQLite FK enforcement enabled, abort-before-DDL when legacy security rows exist, detection by recipient_grants table, and forward-only downgrade guard.
- The two deselected tests are the canonical-model compatibility test and PostgreSQL isolated-schema test. The local checkout did not contain the application `app` package or a PostgreSQL server. This is **SQLite local execution evidence only**, not PostgreSQL CI validation.
- GitHub Main Runs #367/#370 remain pre-runner failures: job payloads report `runner_id=0`, empty steps and no logs. The backend job's check-run metadata exposes one annotation, but the connected GitHub fetch interface rejects the annotations subresource; exact platform rejection text remains unavailable. Do not infer billing/quota as its cause.
- Migration 0016 remains unapplied to Neon. No staging/production DB write, Render change/deploy, PR merge, production action or UI work occurred.


## 2026-12-15 — disposable Neon PostgreSQL 18 bridge validation

- Created a temporary child branch `br-wild-tooth-bdp75zm4` of staging branch `br-quiet-wave-bdrn6bir` in Neon project `foliovault-staging` (`calm-wind-67639945`), database `foliovault`. No SQL was written to the staging parent.
- Executed a PostgreSQL DDL-equivalent translation of the current 0016 bridge on the disposable branch. Neon returned success for all DDL statements and advanced the temporary branch's `alembic_version` to `0016_schema_bridge`.
- Temporary-branch inspection verified all nine canonical tables were present; the seven legacy-only grant/access fields were nullable; `chat_conversations.grant_id` and `chat_moderation_states.grant_id` now reference `device_bindings.id`; renewal `document_id` references documents and `decided_by_owner_session_id` references owner_sessions; `device_bindings.key_fingerprint` remains `character varying(64)`; and `storage_quota_locks` contains the id=1 seed row.
- Exercised real PostgreSQL FK inserts on the temporary branch: Document → ActivationCode (NULL legacy grant) → DeviceBinding (NULL legacy grant/access expiry) → AuthChallenge (NULL legacy grant), plus ChatConversation, ChatModerationState and RenewalRequest. The final SELECT returned one row for each of the seven inserted objects.
- Owner credential preservation was checked by count only: the temporary branch contained exactly one `owner_credentials` row. No credential content was selected.
- Temporary branch was discarded with `apply_changes=false`; Neon reports it deleted. Re-read confirms the project now has only the original `staging` branch, parent `alembic_version` remains `0015_capture_policy_state`, and parent row counts remain unchanged (one Owner credential; zero documents/devices/chat/grants/device-policy/capture-policy rows).
- Validation boundary: this proves PostgreSQL 18 execution of the translated DDL and representative FK/insert paths on a disposable Neon branch. It is **not** execution of the Alembic Python migration itself, not GitHub PostgreSQL CI, and not authorization to apply 0016 to staging. The exact Alembic/PostgreSQL test remains pending runner allocation.
- GitHub Main Runs #367/#370 still failed before runner assignment (runner_id 0, empty steps/logs); no test process ran. The backend check reported one annotation but the connected GitHub read endpoint does not expose it. The runner-start root cause remains undetermined.


## 2026-12-15 — minimal hosted-runner control experiment

- Added `.github/workflows/runner-allocation-probe.yml` (`ef25bc6a90d69dfdde96811e21117bd735e7224b`). It uses only `ubuntu-latest`, empty permissions, no checkout, no third-party actions, and a single shell `echo` step.
- The workflow is registered/active (workflow ID `455030150`) and the push event was recorded as Run `49534695457`, job `152507827629`.
- This control job also failed before execution: completed in about two seconds, `runner_id=0`, blank runner name, empty steps, no logs. Check-run metadata contains one annotation, but the connected GitHub integration does not expose the annotation body.
- Because the minimal workflow has no app build, checkout, secrets or third-party actions, the failure is not attributable to FolioVault build/test commands. It is a hosted-runner assignment/orchestration rejection affecting this private repo/account context. The exact rejection (billing/account policy/repository policy/platform side) is not determined. Do not assume billing/quota or change payment settings without the annotation.
- Related current GitHub community reports describe the same `runner_id=0` / empty-steps pre-runner pattern and recommend inspecting the run annotation to distinguish billing/policy from other dispatch failures; community reports do not establish this account's cause. The current run and job IDs are available for GitHub Support if the annotation is inaccessible.
