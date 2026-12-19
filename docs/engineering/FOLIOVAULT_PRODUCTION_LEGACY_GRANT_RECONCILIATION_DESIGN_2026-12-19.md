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
