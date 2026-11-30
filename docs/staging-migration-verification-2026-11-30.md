# FolioVault staging migration verification — 2026-11-30

Scope: non-device release work only. Premium UI redesign and physical-device acceptance are intentionally deferred.

## Staging environment

- Neon project: `foliovault` (PostgreSQL 18, AWS us-east-2)
- Staging branch: `folio-release-staging-2026-11-30` (`br-wandering-bar-bdcqxgki`)
- Parent: production branch `br-mute-moon-bd1hilky`
- Staging compute: `ep-proud-frog-bd8ak379`, 0.25 CU; suspended after verification to avoid unnecessary compute use.
- Staging inherits the private `uploads` object-storage bucket.
- Production branch was not migrated, deployed, or changed by this staging exercise.

## Migration validation

The staging branch was cloned from production at Alembic revision `0005_device_access_expiry`. The schema changes represented by migrations `0006_chat_foundation` through `0013_device_policy_state` were applied to the staging clone in a transaction, then checked:

- `alembic_version` reports `0013_device_policy_state`.
- Existing 3 device-binding fingerprints were converted from 16-character legacy prefixes to full 64-character SHA-256 SPKI fingerprints.
- Chat tables, request/message links, read receipts, presence, moderation tables, and global device-policy state table exist.
- No chat messages, conversations, or policy-state rows existed in the cloned data at validation time.
- Private `uploads` bucket remained present.

Important qualification: this was a staging-schema rehearsal using SQL equivalent to the repository migration definitions, not execution of the Alembic CLI against the staging branch. The CI workflow separately validates the Alembic chain through `0013_device_policy_state` on disposable PostgreSQL 18 and SQLite databases. A production backup/restore rehearsal and production migration remain release gates.

## Still pending before APK/device acceptance

- Complete non-device code review and release checklist.
- Reconcile this staging rehearsal with the exact Alembic execution path and inspect data-preservation/backfill behavior.
- Production encrypted backup stored independently, plus restore rehearsal.
- Independent security review and hosting/backup decision.
- Production migration/deploy only after explicit Owner release approval.
- AI writing assistance remains disabled pending an eligible, privacy-reviewed provider or tested on-device model.
- Physical-device tests remain deferred until the Owner confirms all non-device work is complete.

This document records only the checks actually performed; it is not a release approval.
