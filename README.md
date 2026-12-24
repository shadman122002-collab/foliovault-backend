# FolioVault — Best-Effort Private PDF Protection System

FolioVault lets one owner assign separate PDFs to separate recipients. Each uploaded document has its own independent, single-use activation grant and may have **only one active bound Android device at a time**. One recipient/device may hold multiple separate document grants; the same PDF is not simultaneously shareable to multiple devices. The original PDF stays encrypted at rest in a private object store (Cloudflare R2 or Neon Object Storage). After activation, a bounded server worker prepares the recipient/device-specific watermarked PNG pages, encrypts every prepared image with AES-256-GCM at rest, and records real page-by-page preparation progress before the Android reader opens. The protected Jetpack Compose reader receives only the authorized prepared image, uses memory-only page handling and zero disk cache, and is protected by `FLAG_SECURE`.

---

## Architecture Overview

1. **Android Client (`app/`)**:
   - **Dual-Role UI**: **Recipient Mode** (default) and **Owner Console** (server-authenticated admin session).
   - **Android Keystore EC P-256**: Generates a non-exportable signing keypair (`StrongBox` -> `TEE` -> `SOFTWARE` fallback, reported honestly via `KeyInfo`).
   - **Per-Request Proof-of-Possession (PoP)**: Every protected API request pairs a memory-only JWT with `X-Device-Id`, `X-Request-Timestamp`, `X-Request-Nonce`, and `X-Request-Signature` (`SHA256withECDSA` over the 7-field length-prefixed UTF-8 canonical payload). The server owns the 24-hour access window; a device-key proof can refresh only the remaining approved time. After expiry, a fresh Owner approval is required before the next 24-hour window is issued.
   - **Zero Client PDF Handling**: No PDF bytes, decryption keys, `PdfRenderer`, or temp PDF files exist on Android. The Recipient sees a real server preparation percentage and can retry or continue later; the continuous reader opens only when all prepared pages are ready. Page PNGs bypass OkHttp disk caching, decode directly in memory, veil on background/focus loss, and recycle on close.
   - **Multiple Encrypted Local Grants**: A recipient can keep multiple independent document bindings on one device. The encrypted DataStore list is protected by an Android Keystore AES-256-GCM key (v1 single-binding records migrate to v2); access tokens are held in RAM only and keyed by each server `device_id` so one PDF's token is never reused for another PDF.

2. **Cloud API (`backend/`)**:
   - **FastAPI + Alembic + PostgreSQL (Neon-supported)**: Stores document metadata, wrapped DEKs, salted HMAC-SHA256 activation-code hashes, bound device public keys (`key_security_level`), atomic single-use request nonces (`UNIQUE(device_id, nonce)`), owner credentials (Argon2id), and revocable owner sessions. A partial unique database index enforces one active device binding per document, including concurrent activation races.
   - **Envelope Encryption + Private Object Storage**: Each uploaded PDF gets a fresh 256-bit DEK (`AES-256-GCM`), wrapped by `MASTER_ENCRYPTION_KEY`, with ciphertext stored in configured private Cloudflare R2 or Neon Object Storage (or local encrypted directory for offline dev/tests).
   - **Bounded Rendering Worker (`app/pdf_worker.py`)**: Per-page child process with sanitized environment, closed inherited file descriptors, and a stdin-only PDF pipe. The current defaults are `RLIMIT_AS=512MB`, `RLIMIT_CPU=15s`, a `25s` parent timeout, and one concurrent worker. `pypdfium2` + `Pillow` rasterize each page and bake a diagonal watermark (`recipient_label • activation_ref • Page X/Y`) directly into the PNG. The resulting PNG is encrypted with AES-256-GCM using document/device/page-bound associated data before private object storage. A database-backed preparation lease records status, per-page progress, retries and cancellation; the lease token fences stale workers after Owner revoke/disable. This is process/resource isolation, not a kernel network namespace or a full sandbox.

---

## Dependency License Audit (100% Free & Permissive/Open-Source)

### Android
- **Jetpack Compose / Material 3 / Navigation / DataStore / Lifecycle** — Apache-2.0 (Free)
- **Android Keystore / `WindowManager.LayoutParams.FLAG_SECURE` / SAF `OpenDocument`** — AOSP / Apache-2.0 (Built-in, Free)
- **OkHttp 4 / Retrofit 2 / Moshi / Kotlinx Serialization & Coroutines** — Apache-2.0 (Free)
- **JUnit 4** (EPL-1.0) & **Robolectric** (MIT) — Free

### Backend (Python)
- **FastAPI / Pydantic / SQLAlchemy / Alembic / Uvicorn / SlowAPI / `argon2-cffi`** — MIT (Free)
- **`cryptography` / `boto3`** — Apache-2.0 / BSD (Free)
- **`pypdfium2` (PDFium bindings)** — Apache-2.0 / BSD-3-Clause (Free; chosen specifically to avoid AGPL-3.0 PyMuPDF licensing constraints)
- **`Pillow`** — HPND Permissive (Free)
- **`PyJWT` / `httpx` / `pytest`** — MIT / BSD (Free)

---

## Local Setup & Running Tests

### 1. Android Build & Robolectric Tests
The Android source uses the versions declared in `gradle/libs.versions.toml` and the checked-in Gradle wrapper. From the repository root, run:

```bash
./gradlew --no-daemon :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
```

For full emulator coverage, use the repository's Android validation workflow after the source/UI gate is complete. A successful debug APK build is not a substitute for physical-device acceptance.

For local emulator testing, point the server URL to `http://10.0.2.2:8000`; for a deployed backend, use its actual HTTPS URL.

### 2. Backend Setup, Migrations & `pytest`
```bash
cd backend
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt

# Copy and populate secrets in .env (for local dev/run)
cp .env.example .env

# Run database migrations
alembic upgrade head

# Run automated backend security test suite
pytest -v

# Start local API server
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

---

## Per-Document Recipient and Device Rules

- Every uploaded PDF is a separate `Document` record with its own recipient label and activation-code history.
- A document can have only one active `DeviceBinding` at once. The owner must revoke that binding before a replacement device can activate the same PDF.
- Different documents are independent: one recipient may receive several PDFs, and one physical Android device may hold a separate grant for each of them.
- The Android client keeps an encrypted list of local grants and separates their short-lived RAM tokens by server `device_id`. Removing a grant from the local app does **not** revoke it on the server; the owner must use the Owner Console to revoke server authorization.
- The server stores each grant's approved access expiry. After 24 hours, device-key challenge-response creates an Owner renewal request; the Owner must approve or deny it in Owner Activity. In-app activity notifications are available to both roles. OS push alerts are not enabled until a Firebase project and Android push configuration are supplied.
- Prepared page images are separate encrypted objects per document/device/page, in addition to the encrypted source PDF. Storage usage therefore grows with the number and resolution of prepared pages; monitor the actual provider quota and egress before scaling.
- Migration `0002_one_active_device_per_document` creates the partial unique index. If an existing database already contains multiple active bindings for one document, migration intentionally stops and identifies the affected document IDs; revoke all but the intended binding before retrying.

## Cloud Deployment (Render or Fly.io + Neon Postgres + Neon Object Storage)

1. **Create Neon PostgreSQL Database**: Create a free Neon project and copy the `postgresql+psycopg://...sslmode=require` connection string into `DATABASE_URL`.
2. **Provision the private Neon Object Storage bucket**: The existing `neon.ts` declares a private `uploads` bucket. Deploy the Neon configuration and pull its S3-compatible environment values using the Neon CLI (`neon deploy`, then `neon env pull`). Keep `AWS_ENDPOINT_URL_S3`, `AWS_ACCESS_KEY_ID`, and `AWS_SECRET_ACCESS_KEY` private; the backend uses path-style S3 addressing and SigV4. Set `STORAGE_BACKEND=neon` and `NEON_STORAGE_BUCKET=uploads`. Cloudflare R2 remains an optional alternative by selecting `STORAGE_BACKEND=r2` and configuring the `R2_*` variables.
3. **Generate Server Secrets**:
   - `MASTER_ENCRYPTION_KEY`: `python3 -c "import os, base64; print(base64.b64encode(os.urandom(32)).decode())"`
   - `ACTIVATION_HMAC_PEPPER` & `TOKEN_SIGNING_SECRET`: `python3 -c "import secrets; print(secrets.token_urlsafe(32))"`
   - `OWNER_BOOTSTRAP_SECRET`: Strong unique passphrase (>= 14 chars). Once the database bootstraps `version = 1` (or after you rotate via `/api/v1/owner/auth/rotate`), you may remove `OWNER_BOOTSTRAP_SECRET` from environment variables; the server never overwrites an existing DB credential.
4. **Deploy Compute**:
   - **Render**: Connect the repository using `backend/render.yaml` (`rootDir: backend`), enter the database URL, owner bootstrap secret, encryption/signing secrets, and Neon Object Storage credentials in the Render Dashboard, and deploy. The Docker startup command applies Alembic migrations before starting Uvicorn. The free instance may need a larger plan for memory-intensive PDFs; verify real workloads before relying on it.
   - **Fly.io**: From `backend/`, run `fly launch --no-deploy`, set secrets via `fly secrets set ...`, and `fly deploy`. The Fly release command applies Alembic migrations before machines are updated. The included machine is configured with 1 GB memory because the isolated PDF worker is allowed up to 512 MB.
   - Production startup deliberately fails when PostgreSQL, a supported cloud object store, encryption/signing secrets, or an active Owner Console credential are missing. This prevents accidental production use of SQLite or ephemeral local storage.

---

## Free-Tier Limitations & Operational Realities

Free cloud hosting is **neither permanent nor unlimited**:
- **Render Free Web Service**: Spins down after **15 minutes of inactivity** (~50–60s cold-start delay on the next request), provides **750 free instance hours/month**, and has an **ephemeral local filesystem** wiped on every sleep/redeploy (which is why FolioVault stores zero persistent state on disk).
- **Fly.io Free Allowance**: New accounts without a card receive limited trial credit; adding a card provides a small monthly free allowance (`shared-cpu-1x` small machines/volumes). Exceeding limits pauses or bills Pay-As-You-Go.
- **Neon Postgres Free**: Capped at **1 GB storage per project**, **100 Compute Unit (CU) hours/month**, **5 GB egress/month**, and auto-suspends compute after **5 minutes of inactivity** (adding brief wake-up latency). Exceeding CU-hours or egress suspends the DB until the next billing cycle; exceeding 1 GB blocks writes.
- **Cloudflare R2 Free**: Includes **10 GB-month** standard storage, **1 million Class A** (write/list) and **10 million Class B** (read) requests/month, with **zero egress fees**. Note that R2 requires a billing method on file and bills overages automatically at standard Pay-As-You-Go rates rather than hard-blocking traffic.
