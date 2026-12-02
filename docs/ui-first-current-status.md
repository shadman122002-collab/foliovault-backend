# FolioVault — Current Status

**Updated:** 1 December 2026, 20:03 Bangladesh time  
**PR #7:** Draft / Open / Unmerged  
**Latest app/test commit:** `ab1255be1983357b75e2b7f018980cacc5e1a365` (run 744 queued after compile correction)

## Latest verified validation

- Current Android run **743** (`46662240264`) is queued for the latest commit. Run 742 (`46661155180`) was still in unit-test validation on the prior commit; current code is not verified yet. Latest upload fix moves provider metadata queries and bounded file reads to Dispatchers.IO to avoid blocking the Compose UI.


- Android run **735** (`46650679025`) passed: unit tests, debug APK assemble, artifact verification and upload.
- Artifact: [Download from GitHub Actions](https://github.com/SH55052/foliovault-backend/actions/runs/46650679025/artifacts/15490560391) — `foliovault-debug-apk`, 21,456,350 bytes; uploaded artifact SHA-256 `4cf754ab748705b2486fb191fdd2cde21a991684a40dd2e78e0f16ba009c14cb`. Debug/device-testing build only; not a release APK or device acceptance.
- Android run 732 also passed on an earlier app/test commit.
- Backend run **525** passed 73 tests, dependency audit, Bandit, PostgreSQL 18 and SQLite migrations through `0015_capture_policy_state`.
- Capture policy and read-receipt behavior are implemented and backend-tested; they are no longer open implementation tasks in the active checklist.

## Implemented and validated

- Messenger inbox/thread, request/review actions, scoped drafts, moderation controls, read receipts/unread state.
- Owner profile/session dialog; Recipient library/activation; Owner grant/document/folder/storage/history controls.
- Continuous server-rendered watermarked PDF viewer; PDF bytes and document keys remain server-side.
- Sequential bounded PDF upload (20 MiB cap), actual byte progress, batch stop-on-failure and payload wiping.
- Offline banner/connectivity monitor, typography/brand/splash/motion, app-wide `FLAG_SECURE`.
- Backend capture policy, signed Android 15+ recording-visibility event, temporary/permanent registered-key ban enforcement and Owner reset/audit.
- SQLite migration 0014 correction and migration 0015 capture-policy state.

## Still open

See [Master Incomplete Task Checklist](master-problem-completion-checklist.md). Main remaining assistant work:
1. Finish premium UI state/responsive/accessibility review and automated regression coverage.
2. Verify upload batch failure/stop behavior and offline/reconnect/session-error states.
3. Continue all remaining assistant-executable Sections 1–11 tasks.
4. Repair Render staging configuration if a new safe path is available; current PR-to-staging/Neon verification remains incomplete.
5. FCM, Key Attestation and AI remain gated by missing configuration/implementation/approval.
6. Owner performs physical Android acceptance separately.
7. Release/final APK remains gated until assistant-executable work is complete and Owner acceptance/approval is obtained.

## Preserved known failures / limitations

- Run 733 failed test compilation because the enlarged-font test was outside the Robolectric test class (`composeRule` unresolved). Corrected/superseded; run 735 passed.
- Render staging build previously failed: `failed to read dockerfile: open Dockerfile: no such file or directory`; do not repeat the same service action.
- Android 15+ recording visibility is an OS-provided signal only; external cameras and universal screenshot capture cannot be detected.
- No merge, production deployment/migration, production secret change or destructive storage action has been performed.


## Current execution checkpoint — 2 December 2026, 12:21 Bangladesh time

- Owner's latest instruction is to finish all non-testing work before one final A-to-Z testing phase. No new tests, audits, security scans or migration validation were started in this checkpoint.
- Android/backend test stages are gated behind explicit final-verification dispatch/call with `run_final_tests=true`; the final workflow input defaults to false.
- Android run **46823527782** remains in progress at **Assemble debug APK**. APK verification/upload are pending; no artifact is listed yet. The unit-test step has not started.
- PR #7 head at the last inspection: `64a8dbf9f0fd14a4ee48883eed8c9955034e494f`; Draft/Open/Unmerged.
- Render staging is Live on the separate Neon staging project, migration head `0015_capture_policy_state`, private `uploads` bucket. No production environment was changed.
- Remaining external/Owner dependencies: Firebase config for FCM; approved trusted verifier/signing/device policy for complete Key Attestation; Google AI Studio premium UI design output/review; physical Android acceptance.
- AI chat, extended moderation/violation handling and banning remain OFF/DEFERRED. No release APK, merge or production deployment is authorized.
