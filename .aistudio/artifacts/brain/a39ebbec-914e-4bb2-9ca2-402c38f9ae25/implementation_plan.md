# FolioVault — Final Architecture & Implementation Plan

FolioVault is a best-effort private PDF sharing system enabling one document owner to share one PDF with one authorized Android recipient. The original PDF stays encrypted at rest in Cloudflare R2, is decrypted and rendered into watermarked raster page images strictly inside an isolated server worker, and is viewed only on a cryptographically bound Android device inside a `FLAG_SECURE` Compose viewer with memory-only page images and no disk cache.

## User Review & Critical Decisions

> [!IMPORTANT]
> All nine prior architectural corrections and all five final security clarifications are integrated below. Review the canonical signing specification, atomic nonce model, owner credential bootstrap/rotation transactions, worker isolation bounds, and **Hosting-Platform Enforcement Limits** before approving implementation.

- **Confirmed Dual-Role App + Clean Light Editorial UI**: Recipient Reader and Owner Console in one Kotlin/Compose app (`#FAF9F6` warm paper canvas, `#141821` obsidian ink, `#1D4ED8` cobalt security accents, local bundled `Newsreader` + `Plus Jakarta Sans` + `JetBrains Mono`).
- **Final Clarification 1 — Atomic Nonce Consumption**: Single-use request nonces are enforced atomically inside PostgreSQL transactions via `UNIQUE(device_id, nonce)` (`INSERT ... ON CONFLICT DO NOTHING RETURNING id`) after ±60s timestamp validation, preventing concurrent replay races.
- **Final Clarification 2 — Unambiguous Canonical Signing Spec**: Shared UTF-8 length-prefixed canonical format (`<byte_len>:<utf8_value>\n`) covering HTTP method, path, sorted query parameters, `device_id`, `SHA-256(Bearer token)`, timestamp, and nonce.
- **Final Clarification 3 — Zero Disk Cache & Lifecycle Bitmap Purge**: Protected page images bypass all HTTP/image disk caches (`CacheControl.FORCE_NETWORK`, no OkHttp cache), decode strictly into bounded memory, zero intermediate byte arrays, veil immediately on background/pause, and purge/recycle bitmaps on viewer close/backgrounding with zero sensitive data in logs.
- **Final Clarification 4 — Hardened Owner Auth Lifecycle**: Zero default or hardcoded credentials; one-time transactional bootstrap from environment secret only when the `owner_credentials` table is empty (never silently overwriting an existing DB credential); atomic transactional credential rotation and session revocation.
- **Final Clarification 5 — Concrete Worker Isolation Bounds**: Per-page isolated subprocess (`max_tasks_per_child=1` / spawn), `RLIMIT_AS` 256 MB, `RLIMIT_CPU` 8s, 10s wall-clock `SIGKILL` timeout, `Semaphore(2)` concurrency cap, sanitized empty environment + stdin-only PDF pipe, and explicit documentation of controls unenforceable on Render/Fly.io free tiers.

---

## 1. Overview & Honest Security Posture

- **What It Does**: Owner uploads a PDF over HTTPS -> Server validates and encrypts it with AES-256-GCM envelope encryption into Cloudflare R2 -> Owner generates a one-time activation code (stored only as a salted HMAC-SHA256 hash) -> Recipient activates once, binding a non-exportable Android Keystore `EC P-256` keypair (honestly reporting `STRONGBOX`, `TEE`, or `SOFTWARE` via `KeyInfo`) -> Recipient views server-rendered, diagonally watermarked page images using a memory-only 24-hour device-bound token paired with per-request ECDSA Proof-of-Possession.
- **Honest Limitations**: FolioVault deters casual forwarding, stolen-token replay, request replay, unauthenticated access, and ordinary screenshots/screen recordings. It is **not** unbreakable DRM: external cameras, rooted/modified OS framebuffer or memory extraction during active viewing, and retention of content captured before revocation cannot be prevented.

---

## 2. User Experience & Visual Design

- **Role Separation**:
  - **Recipient Mode (Default)**: Activation Screen -> Authorized Document Vault -> Protected Page Viewer.
  - **Owner Console**: Guarded by an Owner Sign-In gate requiring a server-verified admin passphrase and server-issued memory-only `OwnerSession` token. Switching UI modes confers zero privileges without server session validation.
- **Key User Flows**:
  1. **Owner Sign-In, Rotation & Session Management**: Owner enters server URL and admin passphrase (`POST /api/v1/owner/auth/login`). Inside the console, the owner can rotate the admin credential (`POST /api/v1/owner/auth/rotate`), revoke all active sessions (`POST /api/v1/owner/auth/revoke-sessions`), or sign out (`POST /api/v1/owner/auth/logout`).
  2. **Owner Upload & One-Time Activation Code**: Owner picks a PDF via zero-permission `ActivityResultContracts.OpenDocument`, sets title/recipient label, and uploads over HTTPS. Server validates `%PDF-`, 20 MB cap, and 100-page cap, encrypts to R2, and stores metadata in Neon Postgres. Owner generates a single-use code (`XXXX-XXXX-XXXX`), displayed once.
  3. **Owner Device Inspection & Revocation**: Owner views document status (`Pending`, `Active`, `Disabled`), non-sensitive device info (`device_id`, `activation_ref`, `key_security_level`, `key_fingerprint`, `last_seen_at`), and one-tap **Revoke Device** or **Disable Document** actions.
  4. **Recipient Activation**: Recipient enters server URL (`https://` enforced for non-local hosts) and activation code -> Android creates an `EC P-256` Keystore keypair (attempting StrongBox, falling back to TEE/software, recording exact `KeyInfo` level), submits SPKI public key + code -> Server verifies code hash, atomically consumes the code (`409` on reuse), binds device, and returns an initial 24h token held **in memory only**.
  5. **Protected Re-Entry & Viewer**: On reopen, Android loads Keystore AES-256-GCM encrypted binding metadata (never tokens) from private storage, runs silent Keystore challenge-response (`/auth/challenge` + `/auth/token`) to mint a memory-only 24h token, and opens the `FLAG_SECURE` viewer. Every page fetch signs a canonical PoP header. Viewer blanks immediately on pause/background, disables share/print/export/copy, and releases all bitmaps on close/background.
  6. **Explicit Error & Lifecycle States**: Distinct editorial state views for Loading / Cold-Start Wakeup, Token Renewing, Expired Session, Revoked Device (`403`), Document Disabled (`403`), Clock Skew / Replay Rejected (`401`/`409`), and Network/Server Error (`503`/`504`)—with zero stack traces, paths, tokens, or secrets in UI or logs.

---

## 3. Key Product Decisions & Trade-Offs

- **Server-Side Rendering (`pypdfium2` Apache-2.0/BSD + `Pillow` HPND)**: Chosen over client-side `PdfRenderer` so plaintext PDF bytes and DEKs never touch the Android device, and over PyMuPDF (AGPL-3.0) to avoid copyleft licensing conflicts. Trade-off: server CPU/RAM per page view requires strict concurrency and timeout caps.
- **Per-Request ECDSA PoP + Atomic PostgreSQL Nonces**: Chosen over standalone 24h Bearer tokens so a stolen token cannot be used from another device and a captured signed request cannot be replayed concurrently or sequentially. Trade-off: requires an atomic DB write per protected read, adding minor Neon Postgres latency.
- **Custom Keystore AES-256-GCM Wrapper + RAM-Only Tokens**: Chosen over raw `MODE_PRIVATE` (unencrypted) and deprecated `androidx.security:security-crypto`. Tokens stay strictly in RAM; persisted device binding metadata is encrypted under a Keystore AES-256-GCM master key.
- **Stateless Cloud Architecture (Render/Fly.io + Neon Postgres + Cloudflare R2)**: Avoids Render's ephemeral disk wipe. Free-tier realities: Render Free sleeps after 15m idle (~50–60s cold start, 750 hrs/mo); Fly.io Free restricts active machines/volumes/credits; Neon Free caps at 1 GB storage, 100 CU-hrs/mo, 5 GB egress, and suspends after 5m idle; Cloudflare R2 Free allows 10 GB-month storage, 1M Class A / 10M Class B ops, and zero egress (paid overages apply if exceeded).

---

## 4. Technical Architecture, Security Specs & Data Model *(Technical Reference)*

### System Architecture Diagram

```
┌───────────────────────────────────────────────────────────────────────────────┐
│                      ANDROID APP (Kotlin + Jetpack Compose)                   │
│                                                                               │
│  ┌──────────────────────┐   ┌─────────────────────────┐   ┌────────────────┐  │
│  │   Recipient Flow     │   │ Protected Image Viewer  │   │ Owner Console  │  │
│  │  • Activation UI     │   │ • FLAG_SECURE (Always)  │   │ • Server Login │  │
│  │  • Document Vault    │   │ • Veil on Pause/Focus   │   │ • Key Rotation │  │
│  │  • Silent Keystore   │   │ • No Disk/Coil Cache    │   │ • SAF PDF Pick │  │
│  │    Token Renewal     │   │ • RAM-Only LRU Bitmaps  │   │ • 1x Code Gen  │  │
│  │  • Revoked/Disabled  │   │ • Wipe/Recycle on Exit  │   │ • Revoke/Toggle│  │
│  └──────────┬───────────┘   └───────────┬─────────────┘   └───────┬────────┘  │
│             └───────────────┬───────────┴─────────────────────────┘           │
│                             ▼                                                 │
│  ┌─────────────────────────────────────────────────────────────────────────┐  │
│  │  Android Security Layer (Zero PDF Bytes, Zero PDF Keys, Zero Disk Cache)│  │
│  │ • Keystore EC P-256 Signing Key (Exact StrongBox/TEE/Software Reported) │  │
│  │ • Length-Prefixed Canonical Request PoP Signer                          │  │
│  │ • Keystore AES-256-GCM Encrypted Binding Store (Tokens in RAM Only)     │  │
│  │ • OkHttp (CacheControl.FORCE_NETWORK, cache(null), HTTPS Enforced)      │  │
│  └─────────────────────────────────────┬───────────────────────────────────┘  │
└────────────────────────────────────────┼──────────────────────────────────────┘
                                         │ HTTPS + Bearer + Canonical PoP Headers
                                         ▼
┌───────────────────────────────────────────────────────────────────────────────┐
│                    FASTAPI CLOUD BACKEND (Stateless Compute)                  │
│                                                                               │
│  ┌───────────────────────┐  ┌──────────────────────┐  ┌────────────────────┐  │
│  │ Auth & Atomic Replay  │  │ Owner Auth & Admin   │  │ Upload Validation  │  │
│  │ • HMAC Code Hash      │  │ • Env Bootstrap Once │  │ • %PDF- Magic Check│  │
│  │ • ±60s Clock Window   │  │ • Never Overwrite DB │  │ • 20MB / 100p Caps │  │
│  │ • Atomic DB Nonce     │  │ • Atomic Rotate +    │  │ • Rate Limiter &   │  │
│  │   INSERT ON CONFLICT  │  │   Session Revocation │  │   Sanitized Errors │  │
│  └──────────┬────────────┘  └──────────┬───────────┘  └─────────┬──────────┘  │
│             └──────────────────────────┼────────────────────────┘             │
│                                        ▼                                      │
│  ┌─────────────────────────────────────────────────────────────────────────┐  │
│  │  Controlled Decryption & Isolated Page Render Subprocess                │  │
│  │ • Unwrap DEK -> Decrypt PDF in Parent RAM -> Pipe Bytes via Stdin Only  │  │
│  │ • Child Worker: Empty Env, Closed FDs, RLIMIT_AS 256MB, RLIMIT_CPU 8s   │  │
│  │ • Parent: Semaphore(2), 10s Wall Timeout + SIGKILL, Watermark via Pillow│  │
│  └──────────────────┬───────────────────────────────────┬──────────────────┘  │
└─────────────────────┼───────────────────────────────────┼─────────────────────┘
                      ▼                                   ▼
      ┌───────────────────────────────┐   ┌───────────────────────────────────┐
      │   Neon PostgreSQL (Alembic)   │   │  Cloudflare R2 (S3-Compatible)    │
      │  • Documents & Wrapped DEKs   │   │  • AES-256-GCM Encrypted PDF      │
      │  • Hashed 1x Activation Codes │   │    Ciphertext Objects Only        │
      │  • Device Keys & Sec Levels   │   └───────────────────────────────────┘
      │  • Unique (device_id, nonce)  │
      │  • Owner Credentials/Sessions │
      └───────────────────────────────┘
```

### Canonical Request-Signing Specification (Shared Android & FastAPI)

Every protected document and page-image request carries:
- `Authorization: Bearer <token>`
- `X-Device-Id: <device_id>`
- `X-Request-Timestamp: <unix_epoch_seconds>`
- `X-Request-Nonce: <128bit_random_url_safe_or_hex>` (min 16 chars, max 128 chars)
- `X-Request-Signature: <standard_base64_asn1_der_ecdsa_sha256>`

Canonical message bytes signed with `SHA256withECDSA`:
1. Build ordered field list of 7 UTF-8 strings:
   - `method`: uppercase HTTP verb (e.g., `GET`)
   - `path`: exact URL path beginning with `/` (e.g., `/api/v1/documents/{id}/pages/1`)
   - `canonical_query`: empty string `""` if no query parameters; otherwise RFC 3986 percent-encoded `key=value` pairs sorted lexicographically by `(key, value)` and joined with `&`
   - `device_id`: exact `X-Device-Id` value
   - `token_sha256_b64url`: unpadded Base64url of `SHA-256(UTF-8(raw_bearer_token))`
   - `timestamp`: exact ASCII decimal string from `X-Request-Timestamp`
   - `nonce`: exact `X-Request-Nonce` value
2. Length-prefix every field in UTF-8 byte length and join with `\n`:
   - `payload = "\n".join(f"{len(v.encode('utf-8'))}:{v}" for v in fields).encode("utf-8")`

### Atomic Per-Request Nonce Consumption & Cleanup

1. Server validates `abs(now_utc - timestamp) <= 60` seconds (`401 clock_skew_or_expired`).
2. Server verifies Bearer token signature/expiry/binding, `device_bindings.is_revoked == false`, `documents.is_enabled == true`, and ECDSA `X-Request-Signature` against the stored `public_key_spki_b64`.
3. Inside an explicit database transaction (`BEGIN`), server executes:
   - `INSERT INTO used_request_nonces (id, device_id, nonce, expires_at, created_at) VALUES (:id, :device_id, :nonce, :expires_at, :now) ON CONFLICT (device_id, nonce) DO NOTHING RETURNING id` (with `IntegrityError` catch fallback on SQLite in local tests).
4. If no row is inserted, transaction rolls back and request immediately returns `401` (`request_replay_detected`). Under concurrent identical requests, database unique-index locking guarantees at most one request succeeds.
5. `expires_at = now + 180s`. Periodic/probabilistic bounded cleanup (`DELETE` of rows where `expires_at < now` in batches of 500) prevents unbounded table growth without locking active inserts.

### Owner Credential Bootstrap, Rotation & Session Revocation

- **Bootstrap**: Zero default or hardcoded passwords anywhere in repo or APK. Server reads `OWNER_BOOTSTRAP_SECRET_HASH` or `OWNER_BOOTSTRAP_SECRET` from environment. If `owner_credentials` is empty on startup/bootstrap inside a locked transaction (`SELECT ... FOR UPDATE` / unique `version = 1` constraint), it hashes and inserts `version = 1` once. If *any* row already exists in `owner_credentials` (active or rotated), environment bootstrap secrets are **ignored** and never overwrite database state. If no env secret exists and the table is empty, owner login fails closed (`503 owner_auth_not_configured`).
- **Transactional Rotation (`POST /api/v1/owner/auth/rotate`)**: Inside one atomic DB transaction: verify active session + current passphrase -> validate new passphrase length (>= 14 chars) -> mark current credential `is_active = false, revoked_at = now` -> mark all `owner_sessions` `is_revoked = true` -> insert new credential (`version + 1`) -> issue one fresh `OwnerSession` token -> commit.
- **Session Revocation**: `logout` revokes current session token hash; `revoke-sessions` atomically marks all `owner_sessions` revoked.

### Rendering-Worker Isolation Limits

- **Process & State Isolation**: Spawns a fresh isolated child Python process (`max_tasks_per_child=1` / direct `subprocess.Popen` per page render) with `env={}`, `close_fds=True`, and no database, R2, or master encryption secrets passed to the child.
- **Data Pipe**: Parent decrypts PDF in RAM and streams PDF bytes + page number + watermark text (`recipient_label`, `activation_ref`) via anonymous stdin pipe; child writes PNG bytes to stdout. Zero plaintext PDF temp files.
- **Resource Limits**: Child sets `RLIMIT_AS = 256 MB` (and `RLIMIT_DATA = 256 MB`) and `RLIMIT_CPU = 8s` before parsing (`resource.setrlimit` on POSIX); DPI capped at `150` and max raster output dimension capped at `2480x3508`.
- **Execution Timeout & Concurrency**: Parent enforces `asyncio.Semaphore(2)` (5s wait -> `503 server_busy`) and `10s` wall-clock timeout with immediate `SIGKILL` on expiration.
- **Network Restrictions**: Child receives empty environment (no proxy vars), holds no network credentials, and runs strictly pure in-memory parsing/rasterization (`pypdfium2` + `Pillow`).
- **Safe Failure Handling**: Corrupted PDFs, OOM kills, or timeouts return sanitized `422` / `503` errors without exposing paths, tracebacks, or keys.

### Security Controls Unenforceable on Render / Fly.io Free Tiers

> [!WARNING]
> Be transparent about what the selected free cloud hosting platform **cannot** enforce at the infrastructure layer:

1. **Kernel Network-Namespace & `seccomp` Sandboxing inside Containers**: Render Free and standard Fly.io unprivileged containers do not grant `CAP_SYS_ADMIN` / `unshare(CLONE_NEWNET)` to user processes. Therefore, while the worker runs in an isolated child process with `RLIMIT_AS`, `RLIMIT_CPU`, closed FDs, and no secrets/env, true kernel-level network-namespace blocking (`unshare`) cannot be enforced on Render Free (unlike a dedicated root VM or Kubernetes pod with custom `seccomp`).
2. **Confidential Computing / Host RAM Protection**: Render Free and Fly.io Free run on standard multi-tenant cloud VMs without hardware memory enclaves (e.g., AWS Nitro Enclaves / AMD SEV-SNP); the hosting provider hypervisor can technically inspect server RAM during the brief window a PDF is decrypted/rendered.
3. **Persistent Distributed Rate Limiting Across Restarts/Replicas**: Render Free wipes container RAM on 15-minute idle spin-downs (~50–60s cold start), resetting in-memory rate-limit counters unless backed by an external store like Redis (and Neon Free suspends compute after 5m idle, adding wake latency to nonce/auth checks).

### Core API Contracts & Data Model

- **Routes**:
  - `GET /api/v1/health` (public time sync)
  - `POST /api/v1/activate`, `POST /api/v1/auth/challenge`, `POST /api/v1/auth/token` (device activation & renewal)
  - `GET /api/v1/documents/{document_id}`, `GET /api/v1/documents/{document_id}/pages/{page_number}` (Bearer + PoP signed + `Cache-Control: no-store`)
  - `POST /api/v1/owner/auth/login`, `POST /api/v1/owner/auth/logout`, `POST /api/v1/owner/auth/revoke-sessions`, `POST /api/v1/owner/auth/rotate`
  - `POST /api/v1/owner/documents`, `GET /api/v1/owner/documents`, `POST /api/v1/owner/documents/{id}/activation-code`, `POST /api/v1/owner/devices/{id}/revoke`, `PATCH /api/v1/owner/documents/{id}`
- **Neon PostgreSQL Tables (Alembic)**: `owner_credentials`, `owner_sessions`, `documents`, `activation_codes`, `device_bindings` (with `key_security_level`), `auth_challenges`, `used_request_nonces` (`UNIQUE(device_id, nonce)`).

### Verification Plan (Automated Tests & Docs)

- **Backend `pytest` Suite**:
  - Atomic concurrent nonce replay test (simultaneous async/threaded requests with identical signed nonce -> exactly one succeeds, others return `401`)
  - Canonical request-signing & query-parameter validation (modified query/path/method/timestamp/nonce fails)
  - Stolen-token replay rejection from a second device keypair (`401`)
  - Device revocation & document disable enforcement on both page-image fetches and token renewals (`403`)
  - Watermark presence pixel-diff assertion on rendered PNG pages (never containing secrets/tokens)
  - Owner bootstrap (no default credential, never overwrites existing DB row), transactional credential rotation, session expiration, and session revocation
  - Rendering worker timeout/limit handling, malformed PDF rejection, and 20 MB / 100-page cap enforcement
  - AES-256-GCM envelope encryption/decryption & tamper detection
- **Android JUnit + Robolectric Suite**:
  - Length-prefixed canonical PoP signing matching backend specification byte-for-byte
  - Honest `KeySecurityLevel` classification (`STRONGBOX`, `TEE`, `SOFTWARE`)
  - Keystore AES-256-GCM storage encryption + verification that tokens remain in memory only
  - Viewer memory-only page cache purge on close/background + `FLAG_SECURE` enforcement + zero OkHttp disk cache
  - Recipient & Owner UI state transitions (Loading, Active, Renewing, Revoked, Disabled, Owner Auth Error)
- **Deliverables**: Complete Android Studio project, FastAPI backend + Alembic migrations + Dockerfile/`render.yaml`/`fly.toml`, `.env.example`, `README.md` (with licensing audit and free-tier constraints), and `SECURITY.md` (updated threat model and hosting enforcement boundaries).
