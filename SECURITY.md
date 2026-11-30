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
| **Unauthorized Owner Access / Mode Switching** | Switching to Owner Console in the UI grants zero privileges. Owner endpoints require a server-verified `OwnerSession` (Argon2id credential verification, 2h TTL, DB session hash, explicit revocation, and atomic credential rotation). Bootstrap secret is used **once** when `owner_credentials` is empty and never overwrites DB state. | Anyone possessing the Owner Admin Passphrase can manage documents and rotate credentials. |
| **Repeated Recipient language-policy violations** | The server increments an atomic persistent strike counter against the full SHA-256 fingerprint of the registered EC P-256 public key, shared across all grants. The first two flagged messages are blocked with a warning; the third bans that key across FolioVault Recipient APIs. Owner reset clears the global counter and linked grant states and records an audit event. | This is registered-key enforcement, not immutable physical-device identity or Android OS lockdown. Without verified Android Key Attestation or managed-device enrollment, a newly enrolled key can evade a key-based ban. |
| **Malicious / Resource-Bomb PDFs** | Uploads enforce `%PDF-` magic header, 20 MB size limit, 100-page limit, and render inside a child subprocess (`env` sanitized, `close_fds=True`, stdin-only PDF pipe, `RLIMIT_AS=320MB`, `RLIMIT_CPU=15s`, `25s` parent timeout, one-worker semaphore). | Complex PDFs can still hit the configured timeout (`504`) or memory/CPU limits. The child process is resource-bounded, but PaaS hosting does not provide a guaranteed kernel network namespace or complete sandbox. |

---

## 1A. Document and Device Grant Scope

- Each `RecipientGrant` has at most one active `DeviceBinding`; this is enforced in application logic and by the database partial unique index `uq_device_bindings_one_active_per_grant`.
- Different `Document` records are independent. A recipient can activate multiple separate PDFs on the same Android installation; Android stores each binding separately and keeps each access token in RAM under that binding's `device_id`.
- Android's local “Remove” action only deletes local binding metadata and its RAM token. It does not revoke the server record; the owner must revoke the document's device grant in the Owner Console.
- `recipient_label` is owner-supplied display/watermark metadata, not proof of a real-world identity. The system does not validate that a code recipient is the named person.

## 2. Hosting-Platform Enforcement Limits (Render / Fly.io Free Tiers)

When deploying the stateless FastAPI backend to Render Free or Fly.io Free:
1. **No Kernel Network-Namespace / `seccomp` Sandboxing**: Unprivileged PaaS containers typically prohibit `unshare(CLONE_NEWNET)` and custom `seccomp` profiles (`CAP_SYS_ADMIN` unavailable). While the rendering worker runs in a separate child process with `RLIMIT_AS`, `RLIMIT_CPU`, closed file descriptors, and zero env secrets, kernel-enforced network-namespace isolation of the child process cannot be guaranteed on Render Free.
2. **No Confidential Computing / Host RAM Enclave**: Free PaaS VMs do not provide hardware memory encryption (Nitro Enclaves / SEV-SNP); the cloud host hypervisor has technical access to server memory during the brief window a PDF is decrypted and rendered.
3. **Ephemeral In-Memory Rate Limits & Cold Starts**: Render Free spins down after 15m idle (~50–60s cold start) and clears container RAM, resetting `slowapi` in-memory rate-limit counters. Neon Free suspends compute after 5m idle.

---

## 2A. Free-tier memory and runtime constraints

- The deployed Render service is configured on the Free plan. Render's published Free web-service limit is 512 MB RAM; it also spins down after 15 minutes without inbound traffic and has an ephemeral filesystem.
- The application defaults one PDF worker at a time, with a 320 MB worker address-space limit, 2,800-pixel maximum render dimension, 32 MiB page-cache budget and 16 MiB decrypted-PDF cache budget to leave headroom for the API process.
- These are best-effort process/cache limits, not a guarantee that the whole service can render every 20 MB / 100-page PDF within Free-tier memory. Large/complex documents may be rejected or time out. Render's own documentation says Free instances are for testing/hobby use and not production applications.

## 3. Honest Disclosure on Keystore, 24h Tokens & Revocation

- **Hardware Backing**: `StrongBox` is attempted on Android 9+ (`API 28+`), falling back to `TEE` or `SOFTWARE` Keystore. FolioVault inspects `KeyInfo` and reports the exact observed `key_security_level` (`STRONGBOX`, `TEE`, `SOFTWARE`, `UNKNOWN`) rather than claiming hardware protection unconditionally.
- **24-Hour Tokens & Revocation**: Every protected page-image request checks `device.is_revoked` and `document.is_enabled` in real time. However, neither 24-hour token expiry nor instant device revocation can retrieve or delete page images, screenshots, or camera photos already captured from a compromised device prior to revocation.
