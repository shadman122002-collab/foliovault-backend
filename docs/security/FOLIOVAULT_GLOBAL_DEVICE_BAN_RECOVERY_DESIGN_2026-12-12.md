# Global Device Ban Recovery — Security Design Note

**Date:** 2026-12-12  
**Repository:** `shadman122007/foliovault-backend`  
**Branch:** `work/folio-ui-source-completion-20261209`  
**Gate:** Gate 2 — source-only; no build, tests, CI, deployment, migration execution, or APK.

## Problem confirmed in the current source

The Android client currently presents `DEVICE_POLICY_BANNED` as an installation-wide in-memory state, clears RAM recipient tokens and protected UI data, but does not persist a durable ban marker for startup restoration. The backend stores the global ban by signing-key fingerprint and checks it before activation and protected authorization, but Owner-issued activation codes are not tied to the fingerprint that was banned. After the Owner unbans the key, a generic code could otherwise be redeemed with a different public key.

A client-only preference is therefore insufficient. Recovery identity must be bound and enforced at the API/database boundary.

## Required recovery state machine

1. **Ban:** persist the server-side global ban for the normalized public-key fingerprint; revoke all grants using that fingerprint; stamp each affected document with a recovery fingerprint; invalidate stale, unbound activation codes for those documents. The Android client stores a durable installation-level marker (server origin + fingerprint) before presenting the ban screen.
2. **Owner unban:** mark only the GlobalDeviceBan row as unbanned. Do not reactivate old DeviceBinding rows and do not clear the per-document recovery fingerprint.
3. **Issue recovery code:** only after the global ban is cleared, allow the Owner to issue a single-use code that carries the document's required key fingerprint. A wrong-key activation returns a stable identity-mismatch error before consuming the code.
4. **Pending activation:** a matching key may redeem the recovery code, but the newly created binding remains revoked/pending. It cannot access document metadata, pages, preparation, chat, or other protected routes yet. No page-preparation job is started at this stage.
5. **Local persistence then proof of possession:** the Android app first writes the new binding into encrypted local storage, retaining the ban marker. It then requests a server challenge and signs it with the existing Android Keystore key. The server validates the same fingerprint, pending state, document recovery fingerprint, and unbanned policy before atomically activating the new binding, clearing the document recovery fingerprint, invalidating outstanding recovery codes, issuing the normal token, and scheduling document preparation.
6. **Marker removal:** only after the token-exchange confirmation succeeds does the client atomically update the encrypted binding record and remove the durable marker in the same DataStore edit. If the process stops before local save, the Owner can issue another code; if it stops after local save but before confirmation, startup can retry proof-of-possession from the saved binding. Any failure leaves the marker in place.
7. **No in-app key-rotation bypass:** while the local marker exists, activation must use the existing Keystore key and must never call the key-generation path. Local unlink and local grant-data reset must not clear the marker or delete the signing alias. The server-side per-document recovery fingerprint remains authoritative if the client-side marker is removed. The Preferences marker is not tamper-resistant or guaranteed to survive app-data clearing/reinstall; this is a residual limitation, not a claim of physical-device identity enforcement.

## Data and API changes required

- `Document.global_ban_recovery_fingerprint`: nullable column sized to 32 characters; it stores the current 16-character uppercase hexadecimal prefix of the SHA-256 SPKI fingerprint.
- `ActivationCode.required_key_fingerprint`: nullable fingerprint for Owner-issued recovery codes (same 16-character normalized value).
- `DeviceBinding.is_global_ban_recovery_pending`: explicit pending state; pending rows remain revoked until proof-of-possession finalizes recovery.
- `ActivateResponse.global_ban_recovery_pending` and `TokenExchangeResponse.global_ban_recovery_confirmed`: explicit protocol state, default false for ordinary activation/renewal.
- Additive Alembic migration after `0011_chat_management`; migration is not executed in Gate 2.
- Challenge/token-exchange paths must allow only a pending recovery binding whose document lock and activation-code fingerprint both match, while continuing to reject an active GlobalDeviceBan.
- Successful confirmation activates only the newly redeemed pending binding; all pre-ban DeviceBinding rows remain revoked.
- Migration `0012_global_ban_recovery_identity` is additive after `0011_chat_management`; it has not been applied to any database.

## Client persistence rules

- The marker is a non-secret policy flag stored in the app's Preferences DataStore, not an access token or credential. It is separate from encrypted grant-list deletion and should survive ordinary process/app restarts when app data remains intact. It is not encrypted or hardware-tamper-resistant.
- The device signing private key and recipient tokens are never written to preferences. Tokens remain RAM-only.
- Marker restoration must occur before normal Recipient workspace routing. A malformed marker fails closed.
- Atomic local completion verifies server URL and fingerprint equality, encrypts the confirmed binding, and removes the marker in the same DataStore edit.
- The official Android source orders encrypted pending-binding persistence before its signed token-exchange request. The server can verify proof of possession of the original private key, but **cannot independently prove** that the client actually completed the local encrypted write before requesting the challenge.

## Android identity limitation

The current app sends the P-256 public key and uses the first 16 uppercase hexadecimal characters of its SHA-256 SPKI fingerprint as the device signing identity. This design binds recovery to that *same cryptographic key*. It does not prove a unique physical handset, guarantee that the Keystore key survives uninstall/device migration, or prevent a clean reinstall from creating a new key on the same physical handset. The server-side document lock rejects that new key for documents previously locked to the old fingerprint, but a truly installation-wide/physical-device ban across app-data reset and reinstallation remains incomplete.

Android's official key-attestation guidance requires the app to send the certificate chain to a separate trusted server for verification, validate the chain/root, and check certificate revocation. That is a separate capability from merely sending the public-key SPKI. See:
- https://developer.android.com/privacy-and-security/security-key-attestation
- https://source.android.com/docs/security/features/keystore/attestation

The AOSP documentation describes hardware key attestation separately from ID attestation; device identifiers are optional and should not be assumed to exist on every device. Stronger physical-device assurance would require a separately designed, server-verified attestation flow with a fresh server challenge and privacy review. It is not silently claimed by this recovery change.

## Source implementation checkpoint — 12 December 2026

The following source paths have been edited on the working branch; this records implementation, not runtime proof.

- Android `SecureBindingStore.kt`: persistent server-origin + original key fingerprint marker; encrypted pending binding flag; atomic encrypted-binding write + marker removal after server confirmation.
- Android `VaultRepository.kt`: marker-first activation policy; no key generation while marker exists; exact existing-key fingerprint check; pending activation save before signed challenge; no RAM token publication before local save; marker protection in unlink and reset.
- Android `RecipientViewModel.kt` and `FolioVaultRoot.kt`: marker-first startup restoration; app-wide blocked state; Owner recovery-code entry; local-key/data errors remain blocked rather than exposing reset/key rotation.
- Backend `models.py`, `schemas.py`, `main.py`: per-document recovery locks, key-bound one-time codes, pending revoked binding, proof-of-possession confirmation, per-document lock release and background preparation only after confirmation.
- Migration: `backend/alembic/versions/0012_global_ban_recovery_identity.py`, down-revision `0011_chat_management`.
- This migration is source-only and has not been applied. No build, tests, CI, APK, deployment or database operation was performed.

## Gate 3 verification matrix (not executed)

- Device ban is restored after process death and full app restart after the client has persisted the marker.
- Marker remains after in-app unlink, local grant-data reset attempt and marker-read corruption.
- Wrong key fingerprint cannot redeem a recovery code; mismatch does not consume the code.
- A still-banned fingerprint cannot redeem a correctly bound recovery code.
- Same-key activation creates only a pending, unusable binding until signed proof-of-possession.
- Local encrypted-save failure leaves the marker and no usable token/preparation job.
- Process interruption after pending local save retries confirmation without minting a new key.
- Process interruption after server confirmation but before local finalization can reconcile using server's durable confirmation timestamp.
- Successful local finalization clears the marker only in the same transaction that stores the encrypted confirmed binding.
- Pre-ban grants remain revoked after successful recovery.
- Chat-policy restrictions remain separate from Global Device Ban.
- Owner recovery-code issuance is unavailable while the GlobalDeviceBan row is still active.
- Concurrency: simultaneous first ban, activation-code issuance/redemption, challenge and token exchange cannot leave an unrevoked bypass grant.
- Reinstall/app-data-clear and signing-key replacement: verify the residual device-identity limitation and determine whether a verified Android key/device attestation layer is required.

## Verification and residual risk

- GitHub source read-back only. No Kotlin compile, Python import/type/lint, backend test, Android test, migration execution, DB inspection, emulator, screenshot, APK, CI, staging, deployment or physical-device verification occurred.
- The 16-character SPKI fingerprint is a cryptographic key identity, not a unique handset identifier. Existing code does not yet submit or server-verify an Android Key Attestation certificate chain or stable device identity.
- Owner unban and per-document recovery-code renewal are source-defined only; their concurrent behavior and the atomicity of the real database/provider transactions remain unverified.

## 12 December 2026 — concurrency and reassignment hardening (source-only follow-up)

### Problems found during the resumed audit

1. A same-key activation or signed challenge could begin just before an Owner global ban and race the ban's initial binding query.
2. A different key could win a concurrent activation on a document while the ban was waiting for that document's lock. The ban needed to re-query all device bindings after locking each affected document.
3. Lock order differed between global-ban, preparation-worker, renewal and document deletion paths, creating potential row-lock inversion/deadlock.
4. A historical, already-revoked binding could cause a document that had since been reassigned to another key to be re-locked to the old key on a later global ban.
5. A pending 24-hour renewal request could remain pending after a global ban and appear approvable even though the device grant was revoked.

### Source changes now present

- Added lock_device_key_policy(db, fingerprint) in backend/app/security.py. On PostgreSQL it acquires a transaction-scoped advisory lock based on a SHA-256-derived 64-bit value for the normalized 16-character SPKI fingerprint. Activation, challenge, signed token exchange, ordinary proof-of-possession authorization and post-auth renewal mutation all acquire this same key lock before mutating protected state.
- A request whose authorization transaction obtains the lock before the ban can finish as an already-authorized in-flight request. The ban waits for that transaction, then commits revocation. New authorization/activation/renewal attempts after the ban transaction commits observe the ban/revoked state. This is the serialization boundary; it does not retroactively cancel an already-authorized HTTP response in flight.
- Global-ban processing no longer locks the selected DeviceBinding before the document rows. It gathers document IDs, locks each Document in deterministic order, then re-queries and locks all bindings for that document. This catches a different-key activation that committed while the ban was waiting for the document.
- Recovery locks are now scoped to a key that is currently active, has a pending same-key recovery, or already owns that document's recovery lock. A historical revoked grant that was later replaced by another device does not cause that current grant/document to be re-locked to the old key. A recovery lock already owned by a different fingerprint is never overwritten.
- Where a current active binding must be contained as part of a document recovery lock, it is revoked at document scope; a different key is not globally banned merely because its grant was revoked.
- Pending renewal requests for affected bindings are transitioned to cancelled, timestamped and recorded in the SecurityAuditEvent stream. API schema now permits the cancelled value.
- Lock order was normalized to Document -> DeviceBinding -> DocumentPreparation / RenewalRequest for global/document ban, challenge/token exchange, preparation cleanup/publication, renewal and server-side document deletion. The Owner global-unban path no longer row-locks DeviceBinding; its fingerprint advisory lock and GlobalDeviceBan row lock serialize policy changes.

### Explicit lock-order boundaries

- require_authorized_device_with_pop acquires the key advisory lock and then locks the DeviceBinding row; it does not take a Document row lock inside the auth dependency. Its transaction commits the nonce/last-seen update and releases the policy lock before the endpoint body runs. Endpoints requiring a second security-sensitive mutation (notably token renewal) reacquire the policy lock before document/device row locks.
- SQLite does not provide PostgreSQL transaction-scoped advisory locks, and SQLite FOR UPDATE behavior is not equivalent. The concurrency serialization described above is designed for the production PostgreSQL/Neon backend; SQLite sequential-development behavior is not claimed as equivalent.

### New Gate 3 concurrency acceptance cases (not run)

- Same-key activation racing first global ban: exactly one serial outcome; no active same-key binding survives the committed ban.
- Same-key challenge/token exchange racing a ban: requests ordered before the ban may complete; post-commit requests are denied.
- Different-key activation racing the ban on a document formerly assigned to the banned key: if activation commits first, the ban re-queries and revokes/locks the affected document; if ban commits first, activation fails the recovery fingerprint check.
- Historical key A revoked and document reassigned to key B; later ban A must not revoke B or overwrite a different document recovery lock.
- Existing recovery lock for key B followed by ban A: preserve B's lock while containing only A's own active identity.
- Pending renewal request racing global ban: it is cancelled when the ban obtains the document/device locks; later Owner approval must fail.
- Preparation page publication racing ban/revoke/delete: document-first lock order and worker-token fencing prevent a new page row being committed after the ban's revocation transaction.
- Concurrent Owner ban/unban for the same fingerprint: advisory lock produces a total order; old grants never become active on unban.
- PostgreSQL production behavior and SQLite development behavior must be tested separately.

### Verification status

This is static source work and source read-back only. No PostgreSQL/SQLite runtime, concurrent request simulation, Python import/type/lint, backend test, database migration, build, CI, APK, deployment or device test was run. Advisory lock behavior, row-level lock order, deadlock absence, cancellation correctness and the reassignment cases remain unverified until Gate 3.
## 12 December 2026 — persistent Owner ban inventory and orphaned-ban recovery

A global ban is stored independently in GlobalDeviceBan. A later Owner delete of the last document can cascade-delete the DeviceBinding rows that were previously used to reach the device_id-based unban endpoint. The ban record remains active, while an Owner would no longer have a binding ID with which to clear it.

Source correction:
- Added Owner-authenticated GET /api/v1/owner/device-key-bans. It returns active fingerprint records, reason, ban timestamp and the count of Documents still carrying the matching recovery fingerprint. The result is bounded to 200 most recent active records; this is a small administrative inventory, not a paginated full audit export.
- Added Owner-authenticated POST /api/v1/owner/device-key-bans/{fingerprint}/unban. It validates the exact 16-character uppercase hexadecimal SPKI fingerprint, takes the same PostgreSQL advisory lock used by activation and proof-of-possession, locks the GlobalDeviceBan row, clears unbanned_at and writes a SecurityAuditEvent. It does not need a surviving DeviceBinding or Document.
- Owner Security now loads this independent inventory and shows separate loading/empty/error/refresh states. Each row can be unbanned through an explicit confirmation. The confirmation warns that old grants remain revoked and fresh activation codes are required.
- OwnerViewModel exposes refreshGlobalDeviceBans and unbanGlobalDeviceKey. The inventory is cleared on sign-out, session revocation/expiry and server-origin change; stale results are ignored when the authenticated/server snapshot changes.
- If the Owner has removed the ban but all old recovery-locked documents have been deleted/reassigned, a new ordinary same-key activation for a different document can reconcile the local marker: the current server activation check must succeed; then SecureBindingStore.saveBindingAfterGlobalBanRecovery atomically persists the encrypted new binding and removes the saved marker. The RAM access token is published only after that transaction succeeds. The original Keystore key remains mandatory while the marker exists; this does not create a replacement key or restore pre-ban grants.

Relevant source commits:
- 1a93a607ad471d993f72d34417277d8acd8aef56 — GlobalDeviceBanItem schema.
- 1e8b7977152475aab2dfa70b71a0b9da281b845a — Owner active-ban inventory and fingerprint-unban endpoints.
- 0d1d998e8fe78a6f5a5699bb58a6ba999708d690 — SQLAlchemy func import for recovery-document aggregation.
- 68ed6320928204804bc85639d5f2dfe71abbcb13 — Android DTO.
- 54fea4c97b2cf88ef1885b062beabb6a02f8fbb4 — Retrofit endpoints.
- 43ec726caab14d78b997df41285238a48dd8a8e7 — VaultRepository methods.
- d0327077fce6e351375cce903f402ac5ce1b6bb9 — Owner ViewModel inventory/unban actions.
- 373619417b88b40bbe3d4659aca0a8f2a4d9f19b — Owner Security inventory and unban dialog.
- e25d1ddf3c5222ee6050e3d29c2321cb4079dec5 — Owner session/server reset clears inventory.
- 51d7cfc2e6552faaa2adf3d88b801ea48e1e3947 — stale result/server/session guards.
- 77e5a5566b6047aeb28ce6ce2cc3494e074b7373 — same-key fresh-document activation atomically reconciles a stale marker after unban.

Acceptance remains unverified: test global ban then delete the last document and binding, list the orphaned active ban, unban by fingerprint, issue a fresh code on another document, activate with the original key and verify local marker removal only after encrypted persistence. Also test wrong key, missing key, server mismatch, local DataStore failure, session expiry and concurrent re-ban/unban. No runtime, DB, build, test or migration was run.

## 12 December 2026 — 24-hour Owner and activation-code policy hardening

The source review found that Owner session expiry used an environment-overridable `OWNER_SESSION_TTL_SECONDS` despite the product's fixed 24-hour session rule. Both Owner login and credential rotation now set exactly 24 hours in the backend; the corresponding Settings field is removed. Activation-code issuance already hard-coded 24 hours and ignored the old `ACTIVATION_CODE_TTL_HOURS` override; that unused Settings field is now removed as well. The server-provided absolute Owner `expires_at` remains the client auto-logout source. The separate `TOKEN_TTL_SECONDS` field remains configurable with a current default of 24 hours.


## 12 December 2026 — local grant tombstones after global ban

A follow-up screen/state audit found that after Owner unban plus one successful fresh activation, older local Recipient bindings could remain in the encrypted local grant list without a visible indication that the server had revoked them as part of the prior installation-wide ban. The global marker protected the whole app before recovery, but clearing it did not itself label every old local row.

Source correction:
- `PersistedDeviceBinding` now has an additive, default-false `isGlobalBanRevoked` flag. Older encrypted JSON records decode with false, preserving compatibility.
- `markGlobalDeviceBan` commits the authoritative installation-wide marker first, then in a separate DataStore transaction best-effort marks all existing local bindings matching the same normalized server origin and signing-key fingerprint as `isGlobalBanRevoked=true`.
- If old encrypted grant data cannot be decrypted or the metadata relabel operation fails, the durable global-ban marker remains. The optional relabel operation cannot roll back the app-wide block or lose the original key identity.
- `saveBindingAfterGlobalBanRecovery` clears the flag only on the newly activated/recovered binding while preserving flags on all other pre-ban local grants. A fresh activation code for another old document similarly replaces that document's local record with a new active binding.
- Recipient Library continues to show old records with an explicit notice that a previous installation-wide ban revoked them; Open PDF and Renew are disabled until the Owner issues a fresh activation code.
- Recipient Messages excludes these revoked bindings from the grant selector and expanded list/detail pane. Recipient Notifications refresh/read actions use only non-revoked local bindings.
- Removing an old row remains a local-only unlink and does not attempt to revive or revoke server access.

Source commits:
- `a9604bdd7a45934173acab2e9c14c9c04e91a829` — encrypted local binding tombstone and marker-first update.
- `d95a97c0f60bd28189d78a6e2881e14f84facf0b` — Recipient Library and messages/notifications filtering.
- `2060912f2f261d22bbbb9617e981b6c89b4ead22` — corrected expanded Reader action and chat pane list to use active grants only.

This remains source-level behavior. No DataStore migration/runtime test, Android compile, UI render, API, backend, device or accessibility test was run.


## 12 December 2026 — finalization re-applies old-grant tombstones atomically

A final failure-path review found that the initial best-effort tombstone pass could fail after the durable ban marker was committed. A later fresh activation/recovery might then successfully write the new grant and remove the marker while leaving some old local bindings' revoked flags false.

The atomic `saveBindingAfterGlobalBanRecovery` transaction now re-reads the encrypted list and, before adding the new active binding and removing the installation marker, marks **every existing binding with the same normalized server origin and key fingerprint** as globally revoked. It then replaces only the newly activated document row with `isGlobalBanRevoked=false` and `isGlobalBanRecoveryPending=false`. All of this happens in the same DataStore edit that encrypts the updated list and removes the marker. If decryption/encryption or marker validation fails, the whole transaction aborts and the marker remains.

Source commit: `226e52154c715dd8532af4209f63c4c6a5fd79f2`.

No DataStore fault-injection or serialization test was run; this is source-only hardening.
