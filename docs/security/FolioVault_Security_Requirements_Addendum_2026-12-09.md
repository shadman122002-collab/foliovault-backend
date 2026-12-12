# FolioVault Security Requirements Addendum
**Date:** 2026-12-09  
**Repository:** shadman122007/foliovault-backend  
**Target branch:** work/folio-ui-source-completion-20261209  
**Status:** Requirements recorded; partial source implementation exists on the isolated Gate 2 branch; platform/device identity assurance and all verification remain pending.

## 1. Separate ban scopes

### 1.1 Document-level recipient ban
- Owner/admin can revoke one recipient's access to one assigned document without banning the recipient from unrelated documents.
- A document-banned recipient cannot open, download, preview, request renewal for, or otherwise access that document.
- Enforce the ban server-side on every relevant API operation, not only in the Android UI.
- Revocation must invalidate active document-scoped grants/sessions as appropriate and be auditable.
- Renewal must not override a document ban. Only an explicit authorized unban may restore eligibility.

### 1.2 Device-level ban
- Provide a separate administrative action to ban a device, independent of a document ban.
- A banned device must be denied protected app/API access even if the person signs in with another account.
- Enforce device-ban status server-side on authentication, token refresh, session validation, and every protected API request.
- Revoke sessions, refresh tokens, and device-bound credentials associated with the banned device.
- Use platform-backed device/app attestation where available and a server-registered device public key/key pair. Do not rely on a mutable client-supplied device ID or fingerprint as the sole security control.
- Treat device identifiers as privacy-sensitive; document retention, recovery, false-positive review, and authorized unban procedures.
- A device ban must not silently become a user-wide or document-wide ban; keep scopes explicit and separately auditable.

## 2. One-time access code and 24-hour validity
- Each issued access code is single-use: after one successful redemption, it is permanently invalid.
- An unused code expires 24 hours after issuance.
- Redemption must be atomic/transactional so concurrent requests cannot redeem the same code more than once.
- Store only a secure hash of the code where feasible; apply rate limits and generic failure responses to reduce enumeration.
- Expired, consumed, revoked, or otherwise invalid codes cannot be revived by renewal. A fresh authorized issuance is required.
- Bind redemption to the intended recipient/document grant and enforce all ban and authorization checks before issuing access.

## 3. Renewal workflow
- Protected access validity is 24 hours, according to the existing product rule.
- On expiry, the recipient may submit a renewal request if not blocked or banned.
- Renewal remains pending until the Owner explicitly approves it.
- Approval creates a new time-bounded grant/code under the one-time-code rules; it must not reactivate revoked or banned access.
- Record request, decision, actor, timestamps, and reason in the audit trail.

## 4. Modern bot and automated-abuse protection
- Apply protections to Owner/admin and recipient authentication flows, plus sensitive actions such as code redemption and renewal requests.
- Do not depend on a static CAPTCHA alone. Use layered, risk-based controls: rate limits, credential-stuffing detection, suspicious automation signals, progressive challenges, and bot-management/CAPTCHA challenges when risk warrants.
- Use stronger step-up verification for high-risk administrative actions, including ban/unban and security-setting changes; require MFA for privileged accounts.
- Ensure challenge failure, provider outage, and accessibility fallback behavior are explicit and fail safely without locking out legitimate users unnecessarily.
- Keep secrets and challenge verification on the server. Never trust a client-side "challenge passed" flag.
- Log security-relevant outcomes without storing passwords, raw access codes, or unnecessary device data.

## 5. Enforcement and audit invariants
- Backend authorization is authoritative; UI visibility is not an access-control boundary.
- Check account status, device status, document grant status, code status, expiry, and renewal state on every protected operation.
- Use consistent UTC timestamps and transactional state changes for redemption, revocation, and renewal approval.
- Maintain tamper-resistant audit events for issue/redeem/expire/revoke/ban/unban/renewal decisions.
- Add tests for concurrency, replay, expiry boundaries, cross-account attempts from banned devices, document-ban isolation, and renewal bypass attempts.

## 6. Implementation and release gate
- These requirements are a security addendum, not evidence of implementation.
- Implement backend data model, API enforcement, migrations, admin/owner controls, Android UX, and audit logging before release.
- Verify with automated tests, security review, CI, and end-to-end checks before producing the final APK.
- Preserve existing authentication, cryptography, and backend business logic unless a reviewed change is necessary.


## 7. Implementation checkpoint — 10 December 2026

The following backend enforcement is now present on the isolated working branch (source change only; tests and deployment still pending):

- Activation-code issuance now hard-codes the product's 24-hour expiry window so an environment override cannot extend it. Codes remain HMAC-hashed at rest and redemption uses a conditional atomic consume update.
- A global device-key ban now revokes every existing device binding registered with that exact cryptographic key fingerprint across documents, expires each binding's server-owned access window, consumes outstanding authentication challenges, cancels pending/processing PDF preparation, and sends a recipient notification. The action remains audited.
- Removing the global ban removes the policy block only; previously revoked bindings remain revoked. Recovery for each document previously assigned to the banned signing key requires a fresh Owner-issued one-time code bound to that same original signing-key fingerprint. Recovery never revives pre-ban grants or tokens.
- Challenge and token-exchange paths check the active global-ban record before the per-binding revoked state so the ban reason remains explicit while the policy ban is active.

Still outstanding: managed server-verified bot/challenge integration for Owner login and Recipient activation (requires provider configuration and Android client integration); privileged-action step-up/MFA; full audit coverage for issue/redeem/expiry/revocation/renewal; runtime tests, concurrency tests, migration validation, security review and deployment verification. A client-only CAPTCHA or a server-generated nonce alone is not accepted as bot protection.

## 8. Global Device Ban persistence and same-key recovery — 12 December 2026

Partial Gate 2 source implementation has now been added on `work/folio-ui-source-completion-20261209`:

- Android persists a non-secret installation restriction marker (server origin + 16-character SPKI SHA-256 fingerprint prefix) in Preferences DataStore and restores the blocked state before Recipient workspace routing.
- While that marker exists, the Android activation path uses only the existing Keystore signing key. It does not generate a replacement key. In-app unlink/local grant-data reset must preserve both marker and signing alias.
- Global ban now stamps every affected document with the original key fingerprint, revokes all matching device grants, invalidates outstanding unused activation codes/challenges and cancels pending preparation.
- After Owner unban, a recovery activation code is issued only for a document whose GlobalDeviceBan record is confirmed unbanned; the code is bound to the document's prior key fingerprint.
- A different key is rejected before the activation code is consumed. A matching code creates a revoked/pending DeviceBinding with no access token and no page-preparation task.
- The Android client persists that pending binding in encrypted local storage before requesting a fresh server challenge. The existing Keystore key signs the challenge. Server confirmation then activates only the pending binding, clears that document's recovery lock and schedules preparation. The Android client subsequently stores the confirmed binding and removes its local marker in one DataStore edit; the RAM access token is published only after that local edit succeeds.
- A durable server confirmation timestamp allows a same-key client retry to finish local finalization if the process stopped after server confirmation. Pre-ban device grants remain revoked.
- Additive migration source: `backend/alembic/versions/0012_global_ban_recovery_identity.py` (down-revision `0011_chat_management`); not executed.

**Important scope limitation:** this uses a signing-key identity, not a verified physical-handset identity. The Android marker is not hardware-tamper-resistant and may not survive app-data clearing/reinstall. Existing document locks reject a replacement key for previously affected documents, but preventing the same handset from reinstalling with a new key and using unrelated/new grants requires a separately designed, server-verified Android key/device attestation and identity policy. No attestation chain is currently submitted or verified. The client orders local persistence before proof-of-possession, but the backend cannot independently prove that local encrypted storage actually completed.

**Verification boundary:** source fetch/read-back only. No compile, lint, test, CI, migration validation/execution, DB operation, emulator, APK, deployment or physical-device acceptance was performed. Gate 2 remains open and Gate 3 remains frozen. Required later tests include process-death restoration, wrong-key non-consumption, active-ban rejection, same-key recovery, interrupted local save/finalization, old-grant non-restoration, cross-document isolation, concurrency and reinstall/key-replacement attempts.

## 12 December 2026 — Global Device Ban concurrency/reassignment follow-up

The source audit added a PostgreSQL transaction-scoped advisory lock per normalized signing-key fingerprint and applies it to activation, challenge/token exchange, proof-of-possession authorization and post-auth renewal mutation. Global-ban processing serializes same-key operations, locks affected Documents in deterministic order, then re-queries every document binding so a different-key activation cannot be missed.

Recovery locking now distinguishes current/pending same-key grants from historical revoked grants that have since been reassigned. A later ban of the historical key must not re-lock a document to the old key or revoke a different active device. A document recovery lock owned by another fingerprint is preserved. Pending renewal requests for affected bindings are cancelled and audited; API status permits cancelled.

The shared row-lock order is Document -> DeviceBinding -> DocumentPreparation / RenewalRequest across ban, preparation, renewal and document deletion paths. Owner global-unban avoids locking the DeviceBinding row. SQLite does not provide PostgreSQL advisory lock semantics; no equivalent concurrency guarantee is claimed for SQLite.

Residual/verification boundary: this is a source-level serialization design, not proof of race-free runtime behavior. In-flight protected requests whose authorization transaction committed before the ban may complete; requests after the ban commit are denied. PostgreSQL and SQLite concurrency tests, concurrent activation/ban/renewal/preparation simulations, deadlock checks, replay checks, migration validation and physical-device recovery acceptance remain unrun under the Gate 3 hold.
## 12 December 2026 — orphaned GlobalDeviceBan management

GlobalDeviceBan may outlive every DeviceBinding/Document that originally referenced the key. Owner management must therefore not depend solely on device_id. Added an Owner-authenticated fingerprint inventory and unban route. The inventory reports active fingerprint, reason, timestamp and document recovery-lock count; the unban route serializes on the fingerprint advisory lock, records an audit event and clears only the global policy. It does not restore revoked bindings or tokens.

Owner Security shows that inventory separately from the current bound-device list and can clear a ban even after the last document/device record was deleted. Owner session/server reset clears the inventory state and stale list results are ignored.

When the Owner has cleared the global ban and all previous recovery-locked documents have been removed/reassigned, a fresh normal activation on a new document may reconcile a local marker. The app must use the original Android Keystore key, rely on the server's current ban check, persist the new encrypted binding and remove the local marker atomically; only then may it publish the access token. Old grants remain revoked. This does not provide reinstall-safe physical handset identity; Android Key Attestation remains an independent gap.

## 12 December 2026 — fixed 24-hour activation-code and Owner-session windows

- Activation-code issuance in `backend/app/main.py` sets expiry to `now + timedelta(hours=24)`; it does not use an environment-configurable hours setting. The unused `ACTIVATION_CODE_TTL_HOURS` Settings field has been removed so operators are not misled into thinking the value can be extended.
- Owner login and Owner credential rotation now both set `expires_at = now + timedelta(hours=24)` directly. The configurable `OWNER_SESSION_TTL_SECONDS` Settings field has been removed so a deployment environment variable cannot silently extend a privileged Owner session.
- Existing Owner client auto-logout continues to use the server-provided absolute `expires_at`; it is not a client-selected lifetime.
- `TOKEN_TTL_SECONDS` remains a separate configuration field whose current default is 86,400 seconds (24 hours). This change deliberately does not alter its deployment configurability.
- Source-only verification confirms the old Owner-session and activation-code TTL Settings fields are no longer present and both Owner session issuance sites use a fixed 24-hour duration. No test, compile, config load, environment simulation or runtime session-expiry check was run.


## 12 December 2026 — local tombstones for grants revoked by a global ban

The encrypted local Recipient binding model now records `isGlobalBanRevoked` separately from the server-recovery-pending flag. The installation marker is persisted first; a second transaction best-effort marks existing records matching the server origin and SPKI fingerprint. A failure in that optional relabel step never clears the installation marker.

After the Owner unbans the key, old grants remain locally labelled revoked, Library actions are disabled and old grants are excluded from chat and notification operations. A newly issued activation code replaces only that document's local record with a fresh active grant. Unban never restores any old server binding or token.

This is source-only. Existing serialized records rely on the default-false field; DataStore backwards-compatibility and local-failure behavior still require Gate 3 tests.


## 12 December 2026 — atomic tombstone reconciliation at global-ban finalization

The final DataStore transaction that persists a fresh same-key binding and removes the global-ban marker now re-labels every existing matching binding (same normalized server origin and SPKI fingerprint) as globally revoked before inserting the new active binding. This closes the case where the initial best-effort tombstone update failed but a later activation succeeded. Failure to decrypt, encrypt or validate the marker aborts the transaction, leaving the marker in place.

Source commit: `226e52154c715dd8532af4209f63c4c6a5fd79f2`. Runtime DataStore failure/serialization verification remains pending.
