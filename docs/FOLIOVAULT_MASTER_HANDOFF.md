# FolioVault — Master Handoff

**Updated:** 1 December 2026, 20:03 Bangladesh time  
**Repository:** `SH55052/foliovault-backend`  
**PR #7:** Draft/Open/Unmerged — `ui-first-messenger-profile-20261201`  
**Current branch:** `ui-first-messenger-profile-20261201` (app code has new fixes awaiting current-head CI)  
**Latest app/test commit:** `ab1255be1983357b75e2b7f018980cacc5e1a365`

## Latest status

Android run **735** (`46650679025`) passed unit tests, debug APK assembly, verification and upload for commit `aef42def6b03935dbfa06ef486d443c83cbc7314`. Run 743 (`46662240264`) failed Kotlin compilation at OwnerConsoleScreen.kt:459 because a comment line lacked `//`; corrected in `ab1255be1983357b75e2b7f018980cacc5e1a365`. Run 744 (`46662893781`) is queued; run 742 was cancelled. Do not treat new code fixes as verified until current-head CI succeeds. Artifact: [foliovault-debug-apk](https://github.com/SH55052/foliovault-backend/actions/runs/46650679025/artifacts/15490560391), 21,456,350 bytes, uploaded artifact SHA-256 `4cf754ab748705b2486fb191fdd2cde21a991684a40dd2e78e0f16ba009c14cb`. This is a debug/device-testing artifact, not a release APK and not physically accepted.

Backend run **525** passed 73 pytest tests, dependency audit, Bandit, PostgreSQL 18 migration validation and SQLite migration upgrade through `0015_capture_policy_state`.

- New app code awaiting run 742 validation: per-page isolated viewer zoom/pan; cancellation propagation; Owner upload Busy/progress cleanup; overflow-safe progress percentage; cancellation-safe batch file metadata/read.

## Completed work removed from active task list

- SQLite migration 0014 fixed with Alembic batch mode; migration 0015 capture-policy state validated.
- Capture policy implemented: signed Android 15+ recording-visibility report; first warning, second 24-hour temporary registered-key ban, next report after expiry permanent registered-key ban; shared authorization enforcement and authenticated/audited Owner reset.
- Read-receipt contract verified: signed `mark_read` query on all four message/review endpoints; inbox refresh leaves items unread, selected thread marks them read.
- Android run 735 passed current app/test code; earlier run 733 compilation error corrected/superseded.
- Existing UI and backend implementation details are summarized in the master checklist and Sections 1–11 ledger.

## Remaining work

Use `docs/master-problem-completion-checklist.md` as the active source of truth:
- Premium UI consistency, state completeness, responsive/accessibility checks and regression tests.
- Batch upload failure/stop/progress and offline/reconnect/session error coverage.
- Remaining assistant-executable tasks in Sections 1–11.
- Render staging configuration and current-code-to-Neon verification (blocked by prior missing Dockerfile/context mismatch; do not repeat same failed action unless a new safe route exists).
- FCM configuration, Android Key Attestation and AI provider gates remain unresolved.
- Owner-run physical Android acceptance.
- Release/final APK only after all assistant-executable tasks pass and Owner acceptance/approval.

## Security and release boundaries

One grant remains bound to one recipient and one approved cryptographic device key; rebind requires Owner reset/approval. No IMEI or hidden hardware fingerprinting. Never send PDF bytes, keys, activation/share codes, tokens, credentials or private keys to AI. Raw object keys remain hidden by default; do not auto-delete unregistered objects. No merge, production deploy/migration, production secret change or destructive storage cleanup without explicit Owner approval.
