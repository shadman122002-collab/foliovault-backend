# FolioVault production legacy RecipientGrant reconciliation design

**Date:** 19 December 2026 (Asia/Dhaka)  
**Scope:** Read-only design for the populated production-era `feature/multi-recipient-grants` schema. This is not a migration implementation, approval request or execution record.  
**Status:** BLOCKED — design inputs, data mapping and acceptance evidence still require review.

## 1. Verified source and aggregate facts

The legacy source has a first-class `RecipientGrant` row with a stable grant ID, document ID, recipient label, revocation state and creation time. `ActivationCode`, `DeviceBinding` and `AuthChallenge` each carry that `grant_id`. Device-binding uniqueness is per grant, not per document. The legacy `Document` stores the encrypted PDF envelope and one document-level recipient label.

The current canonical source has no `RecipientGrant` ORM entity. It stores one `recipient_label` on `Document` and enforces one active `DeviceBinding` per document. The current 0016 schema bridge intentionally refuses to proceed when populated legacy grant/activation/device/chat/request tables require identity mapping. That pre-DDL guard must remain fail-closed.

The last read-only production aggregate snapshot recorded 9 RecipientGrant rows across 6 documents, 6 DeviceBinding rows (4 active, 2 revoked), 8 ActivationCode rows (6 consumed, 2 invalidated), 8 AuthChallenge rows and 47 used-request nonce rows. These are aggregate counts only; no recipient labels, activation material, key values, credentials or message contents were read. The counts are a historical snapshot and must be refreshed under separately approved read-only access before any future rehearsal.

## 2. Product invariant and mapping consequence

The current product invariant recorded in the Master Work Record is: **one grant = one PDF + one Recipient + one approved cryptographic device key; PDFs are independently allocated and are not shared across recipients.**

Consequently, two legacy grants attached to one legacy document cannot simply be collapsed into the single current `Document.recipient_label`. Nor can the same encrypted blob key be referenced from two new Document rows: PDF envelope encryption binds both the wrapped DEK and PDF ciphertext to the document ID as authenticated additional data. Reusing ciphertext under a different document ID would fail integrity verification; sharing one blob key would also make cleanup/quota/reference counting unsafe.

A viable conversion therefore needs one independently encrypted current Document allocation per legacy grant. For a document with one grant, its current document/object can remain in place after exact mapping. For a document with multiple grants, one grant can retain the legacy document identity and each additional grant needs a new document ID, a new encrypted object key and a newly encrypted envelope bound to that new ID. The deterministic choice of which grant keeps the original document ID must be specified and recorded before execution (for example, matching the legacy document recipient label, otherwise a stable oldest-grant order). No such choice has been executed.

## 3. Required grant-to-document mapping

Before any DDL or data write, create a deterministic, durable mapping relation containing at minimum:

- legacy `document_id`, `grant_id`, and the original recipient label/revocation timestamps;
- target `document_id`, target object key, and whether the source document/object is retained or cloned;
- every `activation_code_id` and its target document;
- every `device_binding.id`, its target document, grant provenance, active/revoked state and access-expiry state;
- every `auth_challenge.id`, `device_id`, one-time-use state and target document;
- a migration batch ID, source revision/schema signature, object checksums and completion/verification state.

Keep the legacy grant ID in a dedicated migration-provenance/archive table even after current runtime tables no longer carry `grant_id`. This makes the transformation auditable and avoids reusing a legacy ID for a different entity.

## 4. Authorization and history mapping rules

1. **Activation codes:** preserve every original activation-code ID, hash, activation reference, consumption/invalidation state and expiry. Reassign its `document_id` to the unique target document selected by its `grant_id`; never merge codes between grants.
2. **Device bindings:** preserve binding IDs, SPKI/public-key bytes, fingerprint, key-attestation classification, security level, device label, revocation state, timestamps and access expiry. Reassign each binding to its grant's target document. Verify that the target document has at most one active binding before installing the current per-document uniqueness index.
3. **Challenges and request nonces:** preserve challenge IDs, nonce hashes/values, expiry and consumed/used state. Challenges follow their binding/grant target. Used-request nonce rows follow their unchanged DeviceBinding IDs. Do not reset replay-protection state during migration.
4. **Chat:** legacy conversation and moderation foreign keys may point to `recipient_grants.id`, whereas current canonical relationships use `device_bindings.id`. Map each conversation/moderation state to an exact binding only where the source relation is unambiguous and the binding exists. A grant with no binding, multiple candidate historical bindings, or an unresolved first-contact/request history must be preserved in an explicit read-only legacy archive or cause preflight abort; do not guess a binding and do not silently drop chat/message-request/report history.
5. **Renewals and notifications:** retain stable IDs, status/decision/audit fields and their exact device/document relation. Repoint only through the approved grant map; preserve rejected, expired, cancelled and pending states.
6. **Access history and security audit:** preserve immutable snapshots. Use a stable device/grant mapping where event rows contain one; otherwise keep the source document-level event and label provenance in the archive rather than fabricating a recipient attribution.
7. **Owner credentials and sessions:** preserve existing credential IDs, session records, MFA state and recovery-code usage. Do not reset or re-bootstrap the Owner as a migration shortcut.

## 5. Encrypted-object and quota plan

Any additional per-grant Document requires a new authenticated envelope. The approved implementation must:

1. read the source ciphertext only through the existing private storage adapter;
2. decrypt in bounded memory using the currently provisioned master key and original document ID AAD;
3. generate a fresh DEK and nonces, encrypt a distinct envelope using the target document ID AAD, and wrap the DEK with the master key using the target ID AAD;
4. write to a deterministic, unique, non-public target object key and verify by reading it back, decrypting it with the target ID, and comparing the plaintext SHA-256 and page count;
5. keep the source object intact until all target database rows and cross-reference checks commit successfully;
6. reconcile object inventory, retryable cleanup outbox and SQL quota accounting before any source object is deleted.

Calculate worst-case additional bytes and temporary double-storage before copying. The hard managed-storage cap is 4,000,000,000 bytes; a rehearsal must stop before writes if the target plus temporary objects and safety headroom exceed it. Object writes/deletes, master-key access, and any quota reservation are explicit approval gates.

## 6. Mandatory preflight and abort conditions

Run the following only against a sanitized, isolated copy of production, after a recoverable backup/snapshot and explicit authorization:

- verify exact source Alembic revision and migration-file hashes; do not trust a revision string alone;
- count and checksum all documents, grants, activation codes, bindings, challenges, used nonces, chat conversations/messages/requests/reports/moderation, renewal requests, notifications, access events, audit rows and Owner authentication records;
- validate every foreign key and orphan count, and produce a complete one-to-one grant map;
- identify any multi-active-binding-per-grant or duplicate device identity, malformed SPKI, unknown ban/attestation state, or recovery lock with no exact source binding;
- verify chat and access-history attribution is deterministic;
- inventory encrypted objects, byte totals, duplicate references, prepared-page objects and outstanding cleanup rows;
- calculate all target object copies and ensure storage quota/headroom is sufficient.

Abort before DDL/data/object writes if any source row has no deterministic target, if multiple grants cannot be represented independently, if a challenge/nonce/ban/recovery identity would be changed, if chat history cannot be attributed safely, if an object checksum/decryption fails, or if the post-copy inventory would exceed quota. No fallback may silently delete or merge rows.

## 7. Rehearsal and cutover acceptance

A successful isolated rehearsal must demonstrate:

- exact before/after aggregate and per-ID reconciliation, with every source grant represented exactly once;
- all activation-code, binding, challenge, nonce, renewal, notification, chat, audit and Owner-authentication identities/states preserved or explicitly archived under a reviewed rule;
- independent PDF decrypt/read verification for every target recipient allocation, using the target document ID AAD and matching plaintext hash/page count;
- no active device collision under the current one-active-device-per-document constraint;
- valid Owner login/MFA and Recipient activation/recovery semantics after conversion;
- complete storage inventory, quota reconciliation and cleanup-outbox consistency;
- restart/failure injection at each upload/SQL commit boundary, with safe retry and rollback/restore proof.

Only after independent review of the rehearsal and a separate explicit production change approval may a production migration/cutover be scheduled. The live production branch, database, Render service and object store remain untouched until then.

## 8. Current evidence boundary

This document is a source-derived design and set of required checks. It does **not** claim that the production mapping has been built, that any production row has been migrated, that any PDF object has been copied, that a rehearsal passed, or that the current application supports every legacy grant. No production SQL, schema DDL, service configuration, secret access, object write, object read or object delete was performed for this design.

## 9. Planner and re-encryption helper implementation (20 December 2026)

- Added `backend/app/legacy_grant_mapping.py` and `backend/tests/test_legacy_grant_mapping.py`. The planner is deliberately pure: it accepts rows from one consistent read snapshot and performs no database, filesystem, object-storage or network I/O.
- The planner creates deterministic UUID5 target document IDs and `documents/{target_id}.enc` keys per legacy grant. The original document/key is retained only by the one grant whose recipient label exactly matches the legacy Document.recipient_label. Zero or multiple matches abort; the planner does not guess an owner.
- It validates source IDs and foreign keys, unique source blob ownership, deterministic target document-ID and object-key collisions, document metadata (title, owner note, declared byte length, page count, SHA-256, enabled state and creation timestamp), grant revocation metadata, activation-code consumed/invalidated state, device binding and challenge links, request nonce device references and access-event attribution.
- Effective authorization mapping preserves the legacy revoke contract: source-invalidated codes remain invalidated; a revoked grant invalidates any still-unconsumed activation code; already-consumed activation codes remain consumed and are not newly classified as invalidated. Any device binding belonging to a revoked grant is revoked in the target plan; when an active binding is force-revoked, revoked_at falls back to the grant's revoked_at.
- Optional chat/renewal inputs are mapped against the actual current ORM contract: `ChatConversation.grant_id` and `ChatModerationState.grant_id` contain `device_bindings.id`; message requests, messages and reports are linked by conversation/message IDs; current `RenewalRequest` rows use device_id + document_id. The production schema catalog currently has no chat_* or renewal_requests tables, so these inputs are only applicable to other snapshots that actually contain them.
- Added `reencrypt_legacy_document_envelope(...)`: it authenticates/decrypts with the source document ID as AES-GCM AAD, checks the source plaintext SHA-256, re-encrypts under the target document ID AAD, and verifies the new envelope hash. Tests verify correct target-ID decrypt, rejection under old-ID AAD, hash mismatch and tampered source ciphertext.
- Main Validation #711 / run `50629902138` includes the planner, tests and Turnstile backend changes on application/test source SHA `943b66e57beabce736f267d6f3fc9d568f48d631`. SQLite: 388 passed / 8 skipped / 2 warnings; PostgreSQL 18: 396 passed / 2 warnings; fresh Alembic chains passed; Docker image build/startup/Alembic/API health HTTP 200 passed. Android lint/Robolectric/debug-build remained in progress at last poll; `android-security-runtime` was skipped. The current PR head `0c27bf53c61f0c1e002c091f3cff891fa39c354e` includes only project-control documentation after the tested source SHA.
- This is not a migration executor or rehearsal. No production row values, PDF objects or keys were read; no object copied/deleted/written; no DDL/SQL migration was run. Required next implementation before a real rehearsal: an idempotent, bounded streaming object-copy executor; target-side decrypt/hash/page-count verification; extra-storage/4 GB quota preflight; transaction/checkpoint/retry manifest; failure-injection rollback/restore rehearsal on a sanitized copy; and explicit authorization before any DDL or object write.

## 10. Legacy chat identity correction and source-scope distinction (20 December 2026)

Read-only inspection of the old staging schema fixture confirms that chat_conversations.grant_id, chat_moderation_states.grant_id and the legacy chat_message_requests.grant_id reference recipient_grants.id. The current canonical ORM reuses the grant_id column name for device_bindings.id. These identities must not be treated as interchangeable.

The planner now resolves a legacy conversation/moderation grant to a DeviceBinding only when exactly one historical binding exists for that RecipientGrant. If there are zero or multiple bindings, preflight aborts. It must not select the newest or active binding as a guess. For each legacy message request, a present grant_id must match the source grant of its parent conversation. Message/report history remains attached by exact conversation/message IDs.

Production and staging schemas are different. The read-only production Neon inventory currently contains only access_events, activation_codes, alembic_version, auth_challenges, device_bindings, documents, owner_credentials, owner_sessions, recipient_grants and used_request_nonces; it has no chat, renewal, notification, folder or legacy policy-state tables. The chat mapping branch therefore applies only to a snapshot that actually contains those legacy tables.

Production itself is stamped 0005_device_access_expiry, not the staging legacy 0015_capture_policy_state lineage. The canonical 0016_schema_bridge requires folders, chat and renewal tables that do not exist in production, so it is not a production migration path. A separate production-lineage bridge and complete table/schema reconciliation are required before any executor or data write. No production migration or rehearsal has been performed.

## 11. Refreshed production aggregate, explicit attribution decisions and exact-current-source evidence (22 December 2026)

This section supersedes the 19–20 December aggregate snapshot for the production branch described here. It uses read-only Neon metadata, aggregate SQL and object inventory only; no recipient labels, activation material, SPKI/public-key bytes, nonce values, messages, credentials, secrets or raw object keys were retrieved.

**Live production lineage:** Neon project `foliovault` (`cool-mouse-92330544`), branch `production` (`br-mute-moon-bd1hilky`), database `neondb`, PostgreSQL 18. `alembic_version` is `0005_device_access_expiry`. The production branch exposes ten public base tables: `access_events`, `activation_codes`, `alembic_version`, `auth_challenges`, `device_bindings`, `documents`, `owner_credentials`, `owner_sessions`, `recipient_grants` and `used_request_nonces`.

**Grant shape:** 8 Documents and 11 RecipientGrants: five Documents have one grant and three Documents have two grants. All 11 grants were non-revoked in this aggregate snapshot. For each of the three multi-grant Documents, both grants' recipient labels match the Document-level label. The label cannot determine which grant keeps the existing Document ID/object. The planner requires an explicit `document_id -> grant_id` keeper selection for each ambiguous Document; no production keeper choice has been supplied or applied. Do not fall back to oldest/newest grant or another inferred rule.

**Security-state aggregates:** 12 ActivationCodes (6 consumed, 5 invalidated, 1 pending), zero document/grant mismatches; 6 DeviceBindings (4 active, 2 revoked), zero device/document or device/grant mismatches; 8 AuthChallenges (all used), zero grant/document/device mismatches; 47 UsedRequestNonces across four device IDs, all expired at query time. These counts do not replace row-level checks in a sanitized rehearsal.

**Access history:** 40 AccessEvents. 29 point to currently existing Documents. Of those, 26 are device-linked and resolve to a DeviceBinding whose document matches; three have no device, of which one has a unique recipient-label match and two are ambiguous. Those two need explicit per-event grant attribution independent of the keeper decision. The other 11 events point to Documents no longer present (five carry stale historical device IDs, six have no device). Preserve them as historical snapshots, without assigning them to a current grant or resolving stale device IDs against current bindings.

**Private object inventory:** production `uploads` is private with 17 objects / 1,428,194 bytes. Eight current Document rows each have an exact matching object; no Document row is missing its referenced object. Nine bucket objects have no exact current `Document.blob_key` reference. Their purpose has not been established; they may be historical/prepared/other retained objects. Do not delete, move or classify them as disposable without a reviewed inventory.

**Source implementation and tests:** `explicit_keeper_grant_by_document` records the selected keeper and is replayed by the materializer; `explicit_access_event_grant_by_event` records independent no-device event attribution; stable DeviceBinding links remain authoritative; events for deleted source Documents are preserved with no target Document. The plan fingerprint includes these choices. Main Validation #793 / run `51069874406` completed SUCCESS on exact source/test SHA `34179480dccea7c5d96f8a2c709f85838f02417d`: SQLite 540 passed / 8 skipped / 2 warnings, PostgreSQL 18 548 passed / 2 warnings, both migration chains through `0023_legacy_grant_provenance_archive`, Docker startup/Alembic/API health HTTP 200, Android standard lint/Robolectric/Android-test Kotlin compilation/debug build successful. Android 16 instrumentation and `android-security-runtime` were skipped; GitHub Actions artifact quota prevented APK/diagnostics upload.

**Production bridge is not implemented or approved:** the live production `0005_device_access_expiry` revision is not present in the current canonical migration graph. `0016_schema_bridge` is downstream of staging `0015_capture_policy_state` and requires tables (including folders, chat and renewal) absent from this ten-table production schema. Current Docker startup invokes `alembic upgrade head`; it must not be pointed at production until a separately designed `0005` lineage bridge and exact schema/data/hash preflight exist.

**Required unresolved choices and gates:** obtain a reviewed keeper grant for each of the three ambiguous Documents; obtain reviewed grant attribution for each of the two ambiguous live-document/no-device AccessEvents; classify the nine unreferenced private objects without deleting them; inspect remaining relationship/device-history edge cases on a sanitized copy; implement a production-specific `0005` bridge; prove true worker termination/restart, PostgreSQL parallel-worker contention, whole-batch object compensation and restore; complete an authorized sanitized isolated rehearsal with independent review. Only separate explicit production change approval can authorize live DDL/data/object writes.

**Evidence boundary:** no production database rows were written, updated, deleted or migrated; no object contents were accessed or object changed; no Render deployment/configuration/environment change or secret access occurred. This is a refreshed aggregate design checkpoint, not migration approval or rehearsal.
