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
7. **No local bypass:** unlink, per-document removal, and local encrypted-data reset must never clear the global-ban marker. While that marker exists, activation must use the existing Keystore key; it must never call the key-generation path. The server-side required fingerprint remains authoritative even if app preferences are cleared.

## Data and API changes required

- `Document.global_ban_recovery_fingerprint`: nullable 32-character recovery identity lock.
- `ActivationCode.required_key_fingerprint`: nullable fingerprint for Owner-issued recovery codes.
- `DeviceBinding.is_global_ban_recovery_pending`: explicit pending state; pending rows remain revoked until proof-of-possession finalizes recovery.
- `ActivateResponse.global_ban_recovery_pending` and `TokenExchangeResponse.global_ban_recovery_confirmed`: explicit protocol state, default false for ordinary activation/renewal.
- Additive Alembic migration after `0011_chat_management`; migration is not executed in Gate 2.
- Challenge/token-exchange paths must allow only a pending recovery binding whose document lock and activation-code fingerprint both match, while continuing to reject an active GlobalDeviceBan.
- Successful confirmation must leave all pre-ban DeviceBinding rows revoked.

## Client persistence rules

- The durable marker is a non-secret policy flag, not an access token or credential. It must survive ordinary app restarts and must remain independent of encrypted grant-list deletion.
- The device signing private key and recipient tokens are never written to preferences. Tokens remain RAM-only.
- Marker restoration must occur before normal Recipient workspace routing. A malformed marker fails closed.
- Atomic local completion must verify server URL and fingerprint equality before removing the marker.

## Android identity limitation

The current app sends the P-256 public key and uses its SHA-256 fingerprint as the device signing identity. This design binds recovery to that *same cryptographic key*. It does not, by itself, prove a unique physical handset or guarantee that a missing/unavailable Keystore key can be reconstructed.

Android's official key-attestation guidance requires the app to send the certificate chain to a separate trusted server for verification, validate the chain/root, and check certificate revocation. That is a separate capability from merely sending the public-key SPKI. See:
- https://developer.android.com/privacy-and-security/security-key-attestation
- https://source.android.com/docs/security/features/keystore/attestation

The AOSP documentation describes hardware key attestation separately from ID attestation; device identifiers are optional and should not be assumed to exist on every device. Stronger physical-device assurance would require a separately designed, server-verified attestation flow with a fresh server challenge and privacy review. It is not silently claimed by this recovery change.

## Gate 3 verification matrix (not executed)

- Device ban is restored after process death and full app restart.
- App-wide ban marker survives unlink and local grant-data reset.
- Wrong key fingerprint cannot redeem a recovery code; the code remains unconsumed after mismatch.
- A still-banned fingerprint cannot redeem even a correctly bound recovery code.
- Correct same-key activation creates only a pending, unusable binding until signed proof-of-possession.
- Local-save failure leaves the marker and does not grant protected access.
- Process interruption after local save resumes the pending confirmation without minting a new key.
- Successful confirmation clears the local marker only after encrypted binding persistence.
- Pre-ban grants remain revoked after successful recovery.
- Chat-policy restrictions remain separate from Global Device Ban.
- Owner recovery-code issuance is unavailable while the GlobalDeviceBan row is still active.
