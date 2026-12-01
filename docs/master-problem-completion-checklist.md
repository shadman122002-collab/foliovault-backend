# FolioVault — Master Incomplete Task Checklist

**Updated:** 1 December 2026, 20:03 Bangladesh time  
**Repository:** `SH55052/foliovault-backend`  
**PR #7:** Draft / Open / Unmerged — `ui-first-messenger-profile-20261201`  
**Latest app/test commit:** `ab1255be1983357b75e2b7f018980cacc5e1a365` (run 744 queued after the Kotlin compile fix).

## Verified progress

- [x] Android run **735** (`46650679025`) passed unit tests, debug APK assembly, artifact verification and upload for app/test commit `aef42def6b03935dbfa06ef486d443c83cbc7314`.
- [x] Debug device-test artifact: [foliovault-debug-apk](https://github.com/SH55052/foliovault-backend/actions/runs/46650679025/artifacts/15490560391), **21,456,350 bytes**, artifact SHA-256 `4cf754ab748705b2486fb191fdd2cde21a991684a40dd2e78e0f16ba009c14cb`. Not release-signed and not physical-device accepted.
- [x] Android run **732** (`46647551669`) also passed unit tests, assemble, verification and upload on an earlier app/test commit.
- [x] Backend run **525** (`46648686439`) passed **73 pytest tests**, dependency audit, Bandit, PostgreSQL 18 migration validation and SQLite migrations through `0015_capture_policy_state`.
- [x] Backend run **517** verified persisted capture-policy behavior and migration path. Migration 0014 SQLite foreign-key change was corrected using Alembic batch mode; migration 0015 added capture-policy state.
- [x] Read receipts: signed `mark_read=false/true` contract and query canonicalization passed integration coverage across four message/review endpoints. Inbox refresh does not mark read; opening the thread does.
- [x] Capture-policy implementation: signed Android 15+ recording-visibility report; first report warning, second 24-hour temporary registered-key ban, next report after expiry permanent registered-key ban; authorization enforcement and authenticated/audited Owner reset.
- [x] Earlier Android failures were corrected/superseded: run 733 compilation error (`composeRule` unresolved because test was outside test class) fixed in subsequent code; run 735 passed. Do not rerun old failures/cancellations.

- [ ] Run **743** (`46662240264`) failed Kotlin compilation at `OwnerConsoleScreen.kt:459` because a comment line lacked `//` (`updates on the launcher's main coroutine` was parsed as code). Corrected in commit `ab1255be1983357b75e2b7f018980cacc5e1a365`; run **744** (`46662893781`) is queued for the corrected current head. Run 742 was cancelled; do not retry old runs. Do not mark current code verified until tests, APK assemble, artifact verification and upload all finish successfully.
- [ ] Recent code changes awaiting run 743: per-page isolated viewer zoom/pan; propagate coroutine cancellation instead of swallowing it; reset Owner upload Busy/progress state on cancellation; overflow-safe upload percentage with 100% only at exact completion; propagate cancellation during batch PDF metadata/read preparation; move ContentResolver metadata queries and bounded PDF reads off the UI thread.

## Active assistant-executable work (continue in order)

### 1. Premium UI and code-level quality
- [ ] Review Owner and Recipient flows consistently: activation, library, Owner dashboard/profile, folders/storage/security, Messenger and protected PDF viewer.
- [ ] Complete remaining state coverage: loading, empty, success, warning, error, revoked, disabled, renewal pending, temporary/permanent ban and recovery; ensure copy is truthful and retry actions are real.
- [ ] Finish automated/static responsive and accessibility checks beyond the narrow 360dp inbox regression: 360dp/600dp/landscape, dark theme, large text, semantics/content descriptions and keyboard/insets where testable without a physical device.
- [ ] Verify request accept/reject, block/report/close/reopen, review queue, ban review/reset, unread badges and read receipts on current code.
- [ ] Verify sequential batch upload: real per-file/overall progress, unknown total, exact failed filename, stop-on-failure, previous successes retained, no automatic retry; test failure/offline/reconnect/session-error states.
- [ ] Continue remaining assistant-executable Section 1–11 tasks; do not stop after UI phase.

### 2. Staging and backend integration
- [ ] Repair Render staging configuration and verify current PR code against staging/Neon, without changing production. Existing blocker: `failed to read dockerfile: open Dockerfile: no such file or directory` (service root/context/Dockerfile mismatch); available controls previously could not correct it. Do not repeat the same failed service action; resume only if a new safe configuration path is available.
- [ ] Perform staging hostile-PDF/low-memory/storage roundtrip/rate-limit/service-stability checks after current code is deployed to staging.
- [ ] Review current backend PR #4 and its integration with PR #7; keep all changes unmerged until explicitly approved.

### 3. Remaining dependencies / limitations
- [ ] Firebase configuration absent; FCM push is inactive. Enable only after a valid project/config is provided and safely configured.
- [ ] Android Key Attestation trusted-root, revocation and challenge verification is not implemented. Do not claim hardware attestation or immutable physical handset identity.
- [ ] AI runtime remains disabled until eligibility/age, privacy/retention, provider terms, data region, safety, multilingual quality and cost gates are reviewed and approved. Never send PDFs, page images, document keys, activation/share codes, tokens, credentials or private keys to AI.
- [ ] Moderation is a reviewed token/phrase filter, not comprehensive coercion/threat/suspicious-link classification.

## Owner-run physical Android acceptance (not remote assistant tasks)

- [ ] Full Owner/Recipient flow, activation, one-grant/one-device binding, key loss/reinstall/restore, session renewal and different-device rejection.
- [ ] Protected PDF continuous scroll/zoom, long files, low-memory, cold/warm rendering and process restart.
- [ ] Owner upload/storage/history, chat moderation and capture-policy reset.
- [ ] Notifications, keyboard/IME/insets, capture behavior on supported Android versions.
- [ ] 360dp/600dp/landscape, large text, dark mode, screen reader and accessibility review.

## Final release gate — not started

- [ ] Only after all assistant-executable pre-APK tasks are implemented and verified: prepare release/final APK, verify release signing/configuration/integrity and release checklist.
- [ ] Owner completes physical acceptance and separately approves merge/release/deployment.

## Safety and execution rules

- Remove completed tasks from the active list only after implementation and required verification pass.
- On an error, record the exact available reason once, skip that task without repeated retries, and continue independent work.
- One grant = one recipient + one approved cryptographic device key; rebind only through Owner reset/approval. No IMEI or hidden hardware fingerprinting.
- Do not expose raw object keys by default or auto-delete unregistered objects. Real upload progress only.
- No merge, production deploy/migration, production secret change or destructive storage action without explicit Owner approval.
