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
