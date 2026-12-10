# FolioVault Security Requirements Addendum
**Date:** 2026-12-09  
**Repository:** shadman122007/foliovault-backend  
**Target branch:** work/folio-ui-source-completion-20261209  
**Status:** Requirements recorded; implementation and verification pending.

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
- Removing the global ban removes the policy block only; previously revoked bindings remain revoked and require a fresh Owner-issued one-time activation code and a newly registered device key. It does not revive old access tokens.
- Challenge and token-exchange paths check the active global-ban record before the per-binding revoked state so the ban reason remains explicit while the policy ban is active.

Still outstanding: managed server-verified bot/challenge integration for Owner login and Recipient activation (requires provider configuration and Android client integration); privileged-action step-up/MFA; full audit coverage for issue/redeem/expiry/revocation/renewal; runtime tests, concurrency tests, migration validation, security review and deployment verification. A client-only CAPTCHA or a server-generated nonce alone is not accepted as bot protection.
