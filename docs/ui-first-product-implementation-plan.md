# FolioVault — UI-First Product Implementation Plan

**Status:** Active pre-release work  
**Current source of truth:** [Master Incomplete Task Checklist](master-problem-completion-checklist.md)  
**PR #7:** Draft/Open/Unmerged — `ui-first-messenger-profile-20261201`  
**Latest app/test commit:** `aef42def6b03935dbfa06ef486d443c83cbc7314`  
**Owner physical acceptance:** separate.

## Latest verified checkpoint

- Android run **735** (`46650679025`) passed unit tests, debug APK assembly, verification and upload.
- Artifact: [foliovault-debug-apk](https://github.com/SH55052/foliovault-backend/actions/runs/46650679025/artifacts/15490560391), 21,456,350 bytes; uploaded artifact SHA-256 `4cf754ab748705b2486fb191fdd2cde21a991684a40dd2e78e0f16ba009c14cb`. Debug/device-test build only.
- Backend run **525** passed 73 tests, dependency audit, Bandit, PostgreSQL 18 and SQLite migrations through `0015_capture_policy_state`.
- Read-receipt integration and signed-query canonicalization passed.
- Capture-policy persistence, enforcement, Owner reset/audit and migration 0015 are implemented and backend-validated. These are completed, not open implementation tasks.

## Active priorities

1. Finish premium UI consistency and state completeness across Owner/Recipient activation, library, dashboard/profile, folders/storage/security, Messenger and PDF viewer.
2. Finish automated responsive/accessibility checks beyond the 360dp inbox smoke test: 360dp/600dp/landscape, dark mode, large text, semantics and keyboard/insets where remote verification is reliable.
3. Verify Messenger request/moderation/review/reset, unread badge/read receipts and accurate error states.
4. Verify upload progress and batch failure/stop behavior, exact failed filename, retained earlier successes, offline/reconnect and Owner-session errors. No fake progress or automatic retries.
5. Continue all remaining assistant-executable items in Sections 1–11; the checklist is authoritative.
6. Render staging API remains unverified due to prior `failed to read dockerfile: open Dockerfile: no such file or directory` root/context mismatch. Do not repeat the same failed service action; proceed only if a new safe configuration path is available.
7. FCM remains inactive without Firebase configuration. Android Key Attestation is not implemented. AI runtime remains disabled pending eligibility/age, privacy, terms, safety, multilingual and cost approval.

## Owner-run physical acceptance

Owner must test activation/device binding and key-loss/reinstall scenarios; PDF scroll/zoom/low-memory; upload/storage/history; chat moderation and capture reset; notifications; IME/insets; responsive, dark, large-text and screen-reader accessibility on a real Android device.

## Release gate

Final/release APK is not started. Prepare it only after assistant-executable pre-APK tasks are complete and verified. Owner physical acceptance and explicit approval for merge/release/deployment remain separate.

## Security boundaries

One grant = one recipient + one approved cryptographic key; rebind requires Owner reset/approval. No IMEI or hidden hardware fingerprinting. Never send PDF bytes, page images, document keys, activation/share codes, tokens, credentials or private keys to AI. Hide raw object keys by default and never auto-delete unregistered objects. No production changes, merge or destructive storage action without explicit approval.


## Current execution checkpoint — 2 December 2026, 12:21 Bangladesh time

- Owner instruction: finish all non-testing work first; execute one complete A-to-Z testing phase only at the end. No new tests, audits, security scans or migration validation were started.
- Android/backend test stages are manually gated and require explicit `run_final_tests=true`. The final workflow defaults to false.
- Existing Android run **46823527782** is still at debug APK assembly according to the latest job status. APK verification/upload are pending; unit tests have not started. Job logs were unavailable from GitHub (BlobNotFound), so the build step's detailed progress/failure cannot be determined. Do not claim an APK from this run yet.
- Render staging Dockerfile issue is resolved: `foliovault-staging-api` is Live on separate Neon staging project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket. Staging integration/roundtrip checks remain deferred to final A-to-Z testing.
- Assistant-executable code/UI work must not interrupt the active Android workflow because its branch concurrency setting cancels in-progress runs. Documentation-only checkpoints were updated safely; wait for this run to finish before changing app/Gradle/workflow files on the same branch.
- External/Owner dependencies remain: Firebase config for FCM; approved trusted verifier/signing/device policy for complete Key Attestation; Google AI Studio premium UI design output/review; physical Android acceptance.
- Keep AI chat, extended moderation/violation handling and banning OFF/DEFERRED. PR #7 remains Draft/Open/Unmerged. No release APK, merge, production deployment or destructive storage operation is authorized.


## Superseding checkpoint — 2 December 2026, after non-test implementation + premium UI pass

- Owner instruction: complete all non-testing work first; perform one comprehensive A-to-Z test phase at the end. No new tests, audits, security scans or migration validation were started during this continuation.
- Android run **46823527782** completed successfully as a **build/artifact-only** run: debug APK assembled, artifact verified and uploaded; unit-test and test-report steps were **skipped**. Artifact: `foliovault-debug-apk`, 21,486,765 bytes, SHA-256 `d8560083abd56561ee3a3665646902386ee16e5dda6e3fce88c3a95cd8d617f3`. [Actions run](https://github.com/SH55052/foliovault-backend/actions/runs/46823527782). This artifact is from commit `2a3292ea16b9f8b748c4fd050c23173650d6e7c9`, before the premium UI edits below; it is not the latest UI build or a release APK.
- **Premium UI code pass completed last:** shared premium workspace hero added to Owner, Recipient library and Chats; Owner dashboard actions simplified around the hero; status chips/cards refined; Owner overview metric tiles polished. Changes are committed on PR #7. The latest UI edits have not been compiled or visually/device verified yet; that belongs in the final A-to-Z phase.
- PR #7 remains Draft/Open/Unmerged. No merge, release APK, production deployment/migration, production secret change or destructive storage action.
- Staging remains Live on separate Neon project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket. Staging roundtrip/integration validation is deferred to final A-to-Z.
- External/Owner dependencies: Firebase config for FCM; approved trusted verifier/signing identity/device policy for full Key Attestation; Owner physical Android acceptance. AI chat, extended moderation/violation handling and banning remain OFF/DEFERRED.
