# FolioVault — Current Source Handoff

**Review date:** 2026-11-29  
**Base used:** `foliovault_reviewed_source.zip`  
**Original archive compared:** `foliovault.zip`

This file supersedes the earlier checkpoint where details differ. It separates source-level findings from live-account and physical-device verification. It does **not** certify FolioVault as production-secure or release-ready.

## 1. Source comparison

- Original archive: 125 files.
- Reviewed archive: 129 files.
- Reviewed archive adds `PROJECT_STATUS.md`, `backend/.dockerignore`, `backend/Dockerfile`, and Alembic migration `0002_one_active_device_per_document.py`.
- 17 shared files differ between the two archives.
- No original-only files were missing from the reviewed archive.
- The reviewed archive is the current working base; the original archive is retained as comparison/reference.

## 2. Source components present

### Android

- Existing Kotlin / Jetpack Compose Android app with Owner Console and Recipient flow.
- Per-document local binding records and RAM-only per-grant access-token storage.
- Editable server URL in both Recipient and Owner UI. The default URL is deliberately a placeholder until the real API host exists.
- App ID: `com.aistudio.foliovault.x7m4k9`.
- Android source is present, but this archive does not contain a final APK.

### Backend

- FastAPI service, SQLAlchemy models, Alembic migrations, encryption, PDF inspection/rendering, watermarked image delivery, owner sessions, activation, device binding, and request-proof validation.
- Neon Object Storage S3-compatible adapter is present. `render.yaml` and `fly.toml` both default to `STORAGE_BACKEND=neon` and bucket `uploads`; this is not an R2-default mismatch.
- Dockerfile installs `backend/requirements.txt`, runs Alembic migrations at startup, then starts Uvicorn.
- The backend's live database and object-storage credentials are intentionally not included in the archive.

### Not present

- **Windows Viewer:** no Windows desktop client/project exists in either archive. If Windows viewing remains part of the product scope, it is a separate development item; it is not created by the Android APK build.

## 3. Verification performed in this review

| Check | Result | Important limitation |
|---|---|---|
| Python `compileall` for backend app and migrations | Passed | Syntax/bytecode check only |
| Backend pytest suite | 9 passed | Run with a temporary, test-only SlowAPI import shim because `slowapi` is not installed in this review runtime. Rate-limit middleware behavior itself was not tested. The real dependency is pinned in `backend/requirements.txt`. |
| Neon Object Storage adapter unit test | Passed as part of the 9 tests | Uses a mocked S3 client; it does not contact the live Neon bucket. |
| Alembic migration chain | Previously recorded as passing in the earlier checkpoint | The current review did not run it against the user's live Neon database. |
| Android compile / Robolectric tests | Not run | No Android SDK/build environment was available here; wrapper scripts and `gradle-wrapper.jar` are absent from the archive. |
| APK build / install | Not run | To be performed in Google AI Studio as requested. |
| Live FastAPI deployment / HTTPS URL | Not verified | Hosting account action is still required. |
| Live Neon PostgreSQL + backend S3 adapter upload/read | Not verified here | Previous user-side Neon CLI / Files SDK setup and storage check were reported successful, but that is separate from a live test through this backend's boto3 adapter. |

## 4. Android build compatibility notes

The project declares Android Gradle Plugin `9.1.1`, Gradle `9.3.1`, and Kotlin `2.4.21`. The Android Gradle Plugin release notes list Gradle `9.3.1` and JDK 17 for AGP 9.1.1. JetBrains' Kotlin compatibility table lists Kotlin Gradle Plugin 2.4.20–2.4.21 as supporting AGP 8.5.2–9.3.1 and Gradle 7.6.3–9.7.0. The declared versions therefore fall within those published ranges; do not upgrade them merely to attempt a build.

Official references checked 2026-11-29:
- https://developer.android.com/build/releases/agp-9-1-0-release-notes
- https://kotlinlang.org/docs/gradle-configure-project.html
- https://neon.com/blog/building-neon-object-storage

## 5. Deployment facts and remaining account actions

- Neon project/database and private `uploads` bucket setup were already completed by the owner in the prior setup workflow, according to the prior project history.
- The Android UI can accept the eventual API base URL; the current placeholder must not be mistaken for a deployed server.
- A public FastAPI API host still needs to be deployed and its HTTPS URL obtained.
- The hosting environment must receive the production environment variables listed in `BACKEND_DEPLOYMENT_HANDOFF.md`. Secret values must be entered directly into the provider's secret manager and must never be pasted into chat or committed to Git.
- Keep the deployment at zero cost. Render documents a Free web-service tier, but also documents outbound-bandwidth limits and possible charges for usage beyond included amounts; stop if the dashboard asks for a paid plan/payment method or any cost is shown. Free instances also spin down after 15 minutes idle and can take about a minute to wake.

Official Render references:
- https://render.com/docs/free
- https://render.com/docs/faq

## 6. Work intentionally deferred to the separate Security Audit phase

No new security controls were implemented as part of this handoff pass. The separate security review still needs to map the user's full criteria to code, tests, and residual risks. The existing `SECURITY.md` is a threat-model document, not proof that every control has passed live testing.

## 7. Release gate

Do not describe the app as complete or production-ready until:

1. A zero-cost backend host is successfully deployed and provides a real HTTPS URL.
2. The production PostgreSQL and Neon Object Storage paths are verified through the FastAPI service itself.
3. Google AI Studio completes Android compile/tests and produces the requested APK.
4. The APK is installed and the owner-upload / recipient-activation / viewing / revoke flow is checked on a real phone.
5. The separate Security Audit phase and all agreed security fixes/verification are completed.
6. The Windows Viewer requirement is either implemented and tested or explicitly removed from the release scope by the owner.
