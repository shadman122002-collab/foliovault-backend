# FolioVault Security Architecture & Honest Threat Model

FolioVault provides **practical, best-effort PDF sharing protection** for one owner who assigns separate documents to separate recipients. Each recipient grant may have only one active device binding at a time, while one recipient/device may hold multiple independent grants for different PDFs. **Perfect DRM is impossible** on general-purpose consumer devices where the owner of the physical hardware controls the OS, screen, and external cameras. This document describes the controls and residual limitations; verification status must be read alongside the project's test results.

---

## 1. Threat Model & Implemented Controls

| Threat | Mitigation Implemented | Residual Risk / Honest Limitation |
|---|---|---|
| **Public URL / Object-Store Leak** | Original PDFs are encrypted server-side with unique per-document 256-bit AES-256-GCM DEKs wrapped by `MASTER_ENCRYPTION_KEY`. The configured R2 or Neon Object Storage bucket must be private; raw PDF bytes are not sent to Android. | Server compromise exposing `MASTER_ENCRYPTION_KEY` + DB + object-store access allows offline decryption. |
| **Activation Code Reuse or Interception** | Each document has separate 60-bit random activation codes (`SAFE_ALPHABET` 12 chars), stored server-side solely as HMAC-SHA256 digests and consumed atomically (`UPDATE ... WHERE is_consumed = false`). A partial unique index allows only one active device binding per recipient grant. | Anyone who intercepts an unused code *before* the intended recipient activates can claim that one document binding; the owner must revoke it before reissuing access. The activation code alone does not independently verify a person's identity. |
| **Stolen 24-Hour Token Replay** | Bearer tokens are held in Android RAM only and expire in 24h. Every document and page-image call requires `X-Request-Signature` (`SHA256withECDSA`) over a 7-field length-prefixed UTF-8 canonical payload using the device's non-exportable Android Keystore `EC P-256` private key. | If an attacker has root/instrumentation inside the authorized Android device itself, they can invoke the Keystore key while authorized. |
| **Concurrent / Sequential Request Replay** | Canonical payload includes `X-Request-Timestamp` (±60s) and `X-Request-Nonce`, persisted atomically inside a PostgreSQL transaction via `UNIQUE(device_id, nonce)` (`INSERT ... ON CONFLICT DO NOTHING`). | Replays within 0ms concurrently are serialized by the DB unique index; exactly one succeeds. |
| **Client-Side Plaintext PDF Extraction** | Android never receives the PDF file, DEK, or `PdfRenderer` streams. Only server-rendered, diagonally watermarked PNG page images are delivered over HTTPS with `Cache-Control: no-store`, `cache(null)` in OkHttp, RAM-only bitmap decoding, and zeroing of byte buffers. | An adversary with rooted memory inspection can dump decoded `Bitmap` pixel buffers while a page is open. |
| **Screenshots & Screen Recording** | `WindowManager.LayoutParams.FLAG_SECURE` is unconditionally applied before displaying viewer content (no toggle). On `ON_PAUSE` / `ON_STOP` / focus loss, an opaque privacy veil replaces the viewport and RAM bitmaps are cleared/recycled. | `FLAG_SECURE` is OS-enforced best-effort. It **cannot** stop an external camera photographing the screen or rooted Xposed/Magisk hooks disabling `FLAG_SECURE`. |
| **Leak Attribution (Watermarking)** | Server paints a repeating moderate diagonal watermark (`recipient_label • activation_ref • Page X/Y`) directly into every rasterized PNG page via `Pillow` before transmission. Never embeds tokens, codes, or keys. | Watermarks deter and help trace leaks after the fact; they do not prevent copying and could be cropped/inpainted by a determined attacker. |
| **Unauthorized Owner Access / Mode Switching** | Switching to Owner Console in the UI grants zero privileges. Owner endpoints require a server-verified `OwnerSession` (Argon2id credential verification, 24h default TTL, DB session hash, explicit revocation, and atomic credential rotation). Bootstrap secret is used **once** when `owner_credentials` is empty and never overwrites DB state. | Anyone possessing the Owner Admin Passphrase can manage documents and rotate credentials. |
| **Repeated Recipient language-policy violations** | The server increments an atomic persistent strike counter against the full SHA-256 fingerprint of the registered EC P-256 public key, shared across all grants. The first flagged message is blocked with a warning; the second violation bans that key across FolioVault Recipient APIs. Owner reset clears the global counter and linked grant states and records an audit event. | This is registered-key enforcement, not immutable physical-device identity or Android OS lockdown. Without verified Android Key Attestation or managed-device enrollment, a newly enrolled key can evade a key-based ban. |
| **Malicious / Resource-Bomb PDFs** | Uploads enforce `%PDF-` magic header, 20 MB size limit, 100-page limit, and render inside a child subprocess (`env` sanitized, `close_fds=True`, stdin-only PDF pipe, `RLIMIT_AS=320MB`, `RLIMIT_CPU=15s`, `25s` parent timeout, one-worker semaphore). | Complex PDFs can still hit the configured timeout (`504`) or memory/CPU limits. The child process is resource-bounded, but PaaS hosting does not provide a guaranteed kernel network namespace or complete sandbox. |

---

## 1A. Document and Device Grant Scope

- Each `RecipientGrant` has at most one active `DeviceBinding`; this is enforced in application logic and by the database partial unique index `uq_device_bindings_one_active_per_grant`.
- Different `Document` records are independent. A recipient can activate multiple separate PDFs on the same Android installation; Android stores each binding separately and keeps each access token in RAM under that binding's `device_id`.
- Android's local “Remove” action only deletes local binding metadata and its RAM token. It does not revoke the server record; the owner must revoke the document's device grant in the Owner Console.
- `recipient_label` is owner-supplied display/watermark metadata, not proof of a real-world identity. The system does not validate that a code recipient is the named person.

## 2. Current Render Free Hosting Limitations

For the currently configured Render Free service:
1. **Worker isolation is process-level, not a container boundary**: The PDF worker runs in a separate child process with a sanitized environment, closed file descriptors, `RLIMIT_AS`, `RLIMIT_CPU`, a timeout, and a concurrency semaphore. A dedicated network namespace, custom seccomp profile, or confidential-computing enclave is not configured or claimed.
2. **Host trust**: PDF plaintext exists briefly in server memory during decrypt/render. This design does not claim protection from a compromised hosting provider or host administrator.
3. **Ephemeral in-memory rate limits and cold starts**: Render Free spins down after 15 minutes without inbound traffic and loses local filesystem changes on restart/spin-down. In-memory `slowapi` counters reset with the process. Neon compute can also suspend while idle.

---

## 2A. Free-tier memory and runtime constraints

- The deployed Render service is configured on the Free plan. Render's published Free web-service limit is 512 MB RAM; it also spins down after 15 minutes without inbound traffic and has an ephemeral filesystem.
- The application defaults one PDF worker at a time, with a 320 MB worker address-space limit, 2,800-pixel maximum render dimension, 32 MiB page-cache budget and 16 MiB decrypted-PDF cache budget to leave headroom for the API process.
- These are best-effort process/cache limits, not a guarantee that the whole service can render every 20 MB / 100-page PDF within Free-tier memory. Large/complex documents may be rejected or time out. Render's own documentation says Free instances are for testing/hobby use and not production applications.

## 3. Honest Disclosure on Keystore, 24h Tokens & Revocation

- **Hardware Backing**: `StrongBox` is attempted on Android 9+ (`API 28+`), falling back to `TEE` or `SOFTWARE` Keystore. FolioVault inspects `KeyInfo` and reports the exact observed `key_security_level` (`STRONGBOX`, `TEE`, `SOFTWARE`, `UNKNOWN`) rather than claiming hardware protection unconditionally.
- **24-Hour Tokens & Revocation**: Every protected page-image request checks `device.is_revoked` and `document.is_enabled` in real time. However, neither 24-hour token expiry nor instant device revocation can retrieve or delete page images, screenshots, or camera photos already captured from a compromised device prior to revocation.


## 4. Initial Release Scope and Policy Decisions

- **Supported client:** Android only for the initial recipient app. No Windows viewer or desktop client is included or claimed.
- **Network allowlist:** the API remains publicly reachable because recipients can use changing mobile/cellular IP addresses. Protected routes still require a valid grant token and signed proof-of-possession request. Do not mistake a public HTTPS API for anonymous document access.
- **Rooted devices:** FolioVault does not claim to reliably detect or block every rooted/instrumented device. File-name/process-name heuristics are not a dependable security boundary. `FLAG_SECURE` and key use are best-effort controls; hardware-backed attestation is the stronger future path.
- **Registered-key ban:** the global language-policy ban is keyed by the full SHA-256 fingerprint of the registered EC P-256 public key. A different newly enrolled key is a different identity; this is not an immutable hardware ID and does not lock the Android operating system.
- **Android Key Attestation:** not yet implemented. A production verifier must validate the certificate chain against trusted Google roots, check certificate revocation status, bind a fresh server challenge to the requested key, and inspect attested security/boot properties on the server. Do not trust a client-reported StrongBox/TEE value as server proof.
- **AI and message privacy:** no third-party AI provider receives chat messages. Writing assistance stays disabled until an age-appropriate provider or local model, data handling and explicit opt-in design are reviewed.
- **Backups:** Neon Free currently provides a six-hour Instant Restore history. No manual snapshot schedule or independent encrypted off-site database backup is configured; longer-term recovery requires an approved destination and retention/cost policy.
- **Production hosting:** the currently configured Render Free service is suitable for testing/hobby use, not a production availability guarantee. Do not deploy the PR as production on that plan.

## 4. API Request Rate-Limiting Baseline

The application enables SlowAPI route limits by default through `RATE_LIMIT_ENABLED=true` and uses the remote client address as the limiter key. Every application API route has an explicit route-level limit except the public health probes, which remain unmetered for platform health checks. Owner logout is limited to 10 requests/minute and Owner-wide session revocation to 5 requests/hour; login, credential rotation, activation, token exchange, upload, Folder assignment/revocation, notification and chat/report routes also have explicit limits in `backend/app/main.py`.

**Important deployment limitation:** current SlowAPI counters are process-local and in-memory. They reset when a worker restarts and are not shared across multiple application workers/instances. Because the key uses the remote address, reverse-proxy forwarding and trusted-client-IP behavior must be verified in the deployed Render topology. These limits are a baseline abuse-control layer, not a replacement for account/device-level controls or a shared distributed limiter. A production deployment with multiple workers should use a shared rate-limit store and test spoofed forwarding headers, IPv4/IPv6 behavior, and legitimate users behind carrier-grade NAT before increasing traffic.
