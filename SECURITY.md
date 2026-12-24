# FolioVault Security Architecture & Honest Threat Model

FolioVault provides **practical, best-effort PDF sharing protection** for one Owner who assigns separate documents to recipients. In the current application model, each Document carries one Owner-supplied recipient_label and may have at most one active DeviceBinding; one recipient may receive multiple separate documents. The label is display/watermark metadata, not identity verification. **Perfect DRM is impossible** on general-purpose consumer devices where the owner of the physical hardware controls the OS, screen, and external cameras. This document describes the current source-level controls and residual limitations; it must not be read as proof that a live database or deployment has been migrated to this model.

---

## 1. Threat Model & Implemented Controls

| Threat | Mitigation Implemented | Residual Risk / Honest Limitation |
|---|---|---|
| **Public URL / Object-Store Leak** | Original PDFs are encrypted server-side with unique per-document 256-bit AES-256-GCM DEKs wrapped by `MASTER_ENCRYPTION_KEY`. The configured R2 or Neon Object Storage bucket must be private; raw PDF bytes are not sent to Android. | Server compromise exposing `MASTER_ENCRYPTION_KEY` + DB + object-store access allows offline decryption. |
| **Activation Code Reuse or Interception** | Each document has separate 60-bit random activation codes (`SAFE_ALPHABET` 12 chars), stored server-side solely as HMAC-SHA256 digests and consumed atomically (`UPDATE ... WHERE is_consumed = false`). A partial unique index allows only one active device binding per document. | Anyone who intercepts an unused code *before* the intended recipient activates can claim that one document binding; the owner must revoke it before reissuing access. The activation code alone does not independently verify a person's identity. |
| **Stolen 24-Hour Token Replay** | Bearer tokens are held in Android RAM only and expire in 24h. Every document and page-image call requires `X-Request-Signature` (`SHA256withECDSA`) over a 7-field length-prefixed UTF-8 canonical payload using the device's non-exportable Android Keystore `EC P-256` private key. | If an attacker has root/instrumentation inside the authorized Android device itself, they can invoke the Keystore key while authorized. |
| **Concurrent / Sequential Request Replay** | Canonical payload includes `X-Request-Timestamp` (±60s) and `X-Request-Nonce`, persisted atomically inside a PostgreSQL transaction via `UNIQUE(device_id, nonce)` (`INSERT ... ON CONFLICT DO NOTHING`). | Replays within 0ms concurrently are serialized by the DB unique index; exactly one succeeds. |
| **Client-Side Plaintext PDF Extraction** | Android never receives the PDF file, DEK, or `PdfRenderer` streams. Only server-rendered, diagonally watermarked PNG page images are delivered over HTTPS with `Cache-Control: no-store`, `cache(null)` in OkHttp, RAM-only bitmap decoding, and zeroing of byte buffers. | An adversary with rooted memory inspection can dump decoded `Bitmap` pixel buffers while a page is open. |
| **Screenshots & Screen Recording** | `WindowManager.LayoutParams.FLAG_SECURE` is unconditionally applied before displaying viewer content (no toggle). On `ON_PAUSE` / `ON_STOP` / focus loss, an opaque privacy veil replaces the viewport and RAM bitmaps are cleared/recycled. | `FLAG_SECURE` is OS-enforced best-effort. It **cannot** stop an external camera photographing the screen or rooted Xposed/Magisk hooks disabling `FLAG_SECURE`. |
| **Leak Attribution (Watermarking)** | Server paints a repeating moderate diagonal watermark (`recipient_label • activation_ref • Page X/Y`) directly into every rasterized PNG page via `Pillow` before transmission. Never embeds tokens, codes, or keys. | Watermarks deter and help trace leaks after the fact; they do not prevent copying and could be cropped/inpainted by a determined attacker. |
| **Unauthorized Owner Access / Mode Switching** | Switching to Owner Console in the UI grants zero privileges. Owner endpoints require a server-verified OwnerSession (bounded Argon2id v19 credential verification, 24-hour TTL, DB session hash, explicit revocation and atomic credential rotation). When mandatory MFA is enabled, Owner sign-in also requires a non-replayed TOTP code or one-time recovery code; MFA seeds are AES-GCM encrypted at rest, and enabling MFA revokes all pre-existing Owner sessions. | Anyone possessing the Owner Admin Passphrase and enrolled second factor (or an unused recovery code) can manage documents and rotate credentials. A compromised server-side MFA/bootstrap secret or Owner account remains a high-impact risk. |
| **Malicious / Resource-Bomb PDFs** | Uploads enforce `%PDF-` magic header, 20 MB size limit, 100-page limit, and render inside a child subprocess (`env` sanitized, `close_fds=True`, stdin-only PDF pipe, `RLIMIT_AS=512MB`, `RLIMIT_CPU=15s`, `25s` parent timeout, one-worker semaphore). | Complex PDFs can still hit the configured timeout (`504`) or memory/CPU limits. The child process is resource-bounded, but PaaS hosting does not provide a guaranteed kernel network namespace or complete sandbox. |

---

## 1A. Document and Device Grant Scope

- A current Document has at most one active DeviceBinding; this is enforced in application logic and by the database partial unique index uq_device_bindings_one_active_per_document.
- Different Document records are independent. A recipient can activate multiple separate PDFs on the same Android installation; Android stores each binding separately and keeps each access token in RAM under that binding's device_id.
- Android's local “Remove” action only deletes local binding metadata and its RAM token. It does not revoke the server record; the Owner must revoke the document's device binding in the Owner Console.
- recipient_label is Owner-supplied display/watermark metadata, not proof of a real-world identity. The system does not validate that an activation-code recipient is the named person.
- Legacy database branches from the prior multi-recipient-grant schema may contain a separate recipient_grants table and grant_id foreign keys. The current ORM no longer models that entity. Those databases must not be treated as migrated: the current migration bridge deliberately refuses populated legacy authorization tables until a reviewed, lossless identity/access mapping exists.

## 2. Hosting-Platform Enforcement Limits (Render / Fly.io Free Tiers)

When deploying the stateless FastAPI backend to Render Free or Fly.io Free:
1. **No Kernel Network-Namespace / `seccomp` Sandboxing**: Unprivileged PaaS containers typically prohibit `unshare(CLONE_NEWNET)` and custom `seccomp` profiles (`CAP_SYS_ADMIN` unavailable). While the rendering worker runs in a separate child process with `RLIMIT_AS`, `RLIMIT_CPU`, closed file descriptors, and zero env secrets, kernel-enforced network-namespace isolation of the child process cannot be guaranteed on Render Free.
2. **No Confidential Computing / Host RAM Enclave**: Free PaaS VMs do not provide hardware memory encryption (Nitro Enclaves / SEV-SNP); the cloud host hypervisor has technical access to server memory during the brief window a PDF is decrypted and rendered.
3. **Ephemeral In-Memory Rate Limits & Cold Starts**: The current SlowAPI limiter uses get_remote_address and in-memory counters. Render cold starts clear container RAM and reset those counters. These route limits are useful baseline throttles, not durable account-level anti-abuse controls or managed bot/challenge verification. A managed server-verified bot/challenge integration remains an unconfigured acceptance item; no provider or external data flow should be implied by this document. Neon Free suspends compute after 5m idle.

---

## 3. Honest Disclosure on Keystore, 24h Tokens & Revocation

- **Hardware Backing**: `StrongBox` is attempted on Android 9+ (`API 28+`), falling back to `TEE` or `SOFTWARE` Keystore. FolioVault inspects `KeyInfo` and reports the exact observed `key_security_level` (`STRONGBOX`, `TEE`, `SOFTWARE`, `UNKNOWN`) rather than claiming hardware protection unconditionally.
- **24-Hour Tokens & Revocation**: Every protected page-image request checks `device.is_revoked` and `document.is_enabled` in real time. However, neither 24-hour token expiry nor instant device revocation can retrieve or delete page images, screenshots, or camera photos already captured from a compromised device prior to revocation.

### 3A. Device-key fingerprint format compatibility

- The current Android client keeps a compact 16-character uppercase hexadecimal fingerprint derived from the leading bytes of SHA-256 over the canonical DER SubjectPublicKeyInfo (SPKI). Earlier server records may contain the full 64-character SHA-256 hexadecimal digest for the same SPKI.
- The backend derives both representations from the exact submitted or stored SPKI and accepts a stored value only when it matches one of those cryptographically derived aliases. It does not trust an arbitrary common prefix: malformed or mismatched stored fingerprint/SPKI pairs fail closed.
- Global Device Ban checks and the PostgreSQL advisory lock normalize both representations to the same 16-character lock key. This prevents old full-length records and new compact client values from racing through separate policy locks.
- Migration `0021_device_fingerprint_compatibility` widens the six affected fingerprint columns to 64 characters without rewriting or truncating existing values: `device_bindings.key_fingerprint`, `global_device_bans.key_fingerprint`, `security_audit_events.key_fingerprint`, `documents.global_ban_recovery_fingerprint`, `activation_codes.required_key_fingerprint`, and `chat_moderation_states.device_key_fingerprint`. It is forward-only because narrowing these columns could destroy historical identity evidence.
- Compatibility logic covers activation/recovery, global-ban application and removal, protected API authorization, chat moderation, and Owner device inventory. It does not require automatic key rotation and does not claim a permanent physical-handset identity.
- The migration and alias behavior have automated SQLite/PostgreSQL CI coverage. This is not evidence of a live Neon migration: staging and production databases remain untouched pending their separate lineage review and authorization.

## 4. Owner Authentication and API Response Handling

- Owner sessions are capped at 24 hours. The API stores only a one-way session-token hash; session expiry, credential status and explicit revocation are checked server-side.
- Owner password verification accepts only the application's bounded Argon2id v19 parameter policy. Encoded database hashes outside the supported memory, time, parallelism, salt, hash-size or encoded-length bounds are rejected before the Argon2 KDF runs.
- When OWNER_MFA_REQUIRED is active, an Owner who has not enrolled cannot sign in or continue using a legacy passphrase-only session. First-time MFA confirmation revokes the Owner's previous sessions. Subsequent logins require a fresh TOTP counter or an unused recovery code.
- Owner TOTP secrets are encrypted at rest using AES-GCM. Corrupt enabled-MFA state fails closed; it does not silently fall back to passphrase-only authentication. One-time recovery codes are stored as hashes and are consumed atomically.
- All /api/v1/* responses carry Cache-Control: no-store, no-cache, must-revalidate, max-age=0, Pragma: no-cache and Expires: 0. Request-body limiter responses are generated before FastAPI and independently set no-store/no-cache plus X-Content-Type-Options: nosniff.
- Owner authentication and unauthenticated activation/challenge POST bodies are bounded before JSON parsing. Current limits: Owner-auth 8 KiB; activation 256 KiB; challenge 8 KiB. The 20 MiB PDF upload bound remains separate.
- These are source-level controls. They are not equivalent to passed current-head CI, deployed runtime configuration, staging acceptance or an independent security assessment.
### 3B. Private Object-Storage Transport and Resource Bounds

- Neon Object Storage and Cloudflare R2 adapters use S3 Signature Version 4. The Neon adapter uses path-style addressing as required by its S3-compatible endpoint.
- S3 client connections use a 5-second connect timeout, 25-second read timeout, standard bounded retries (three maximum attempts), and a four-connection pool. These limits prevent a stalled object-store request from holding a backend worker indefinitely.
- Every successful or failed object download closes the response body in a finally block so the underlying HTTP connection can be returned to the pool.
- In production, an object-storage endpoint must use HTTPS and must not embed a username or password in its URL. Local/development providers may use an HTTP endpoint when explicitly configured for local testing.
- The configured object bucket must remain private. A provisioned private bucket or passing mocked adapter tests do not prove that the deployed API can authenticate and complete upload/read/delete operations. Live integration acceptance remains a separate deployment gate.

### 4A. Optional Managed Challenge Verification

- The backend supports an opt-in Cloudflare Turnstile Siteverify adapter for `/api/v1/owner/auth/login`, `/api/v1/activate/challenge`, and `/api/v1/activate`. The feature flag `TURNSTILE_ENABLED` defaults to `false`; it is not automatically enabled in production.
- When enabled, startup requires a valid backend-only `TURNSTILE_SECRET_KEY` and exact expected hostname. The backend checks the provider's `success` value, returned hostname and route-specific action before entering Owner-authentication or activation business logic.
- Siteverify requests do not forward the client's IP address, do not follow redirects, use bounded network timeouts and response size, and do not automatically retry a one-use token. Invalid tokens return a generic 403; provider/network/malformed-response failures return a generic 503.
- Android must obtain a fresh token for each protected action. The public site key is client-side configuration; it is not a secret. The Android WebView presentation and site-key distribution remain deferred with the UI phase.
- No Turnstile widget, Cloudflare account, secret, DNS/WAF rule or live provider connection has been configured or tested. The adapter code and mocked tests are not proof of an active anti-bot service.
