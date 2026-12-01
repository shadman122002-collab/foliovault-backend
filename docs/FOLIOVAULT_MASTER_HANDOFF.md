# FolioVault — Master Status & Handoff
**Updated:** 1 December 2026  
**Purpose:** One short source of truth for the user and any future ChatGPT conversation. Read this before continuing FolioVault work.

## Simple summary
FolioVault has substantial backend and Android implementation. It is **not finished or release-ready yet**. Do not restart from scratch and do not tell the user it is complete until the remaining checks below are actually done.

## Current GitHub state
- Repository: `SH55052/foliovault-backend`
- PR #4: Draft / Open / Unmerged
- PR #7: Draft / Open / Unmerged
- UI-first branch: `ui-first-messenger-profile-20261201`
- Latest PR #7 head at this update: `985115643ce78bd89181b60845fa7bd1e95fe9e7`
- Latest CI run: **617**, run ID `46604534850`; Android unit tests were still running when checked.
- Previous run 616: unit tests failed; debug APK assembly, artifact verification and upload succeeded. This means an APK artifact exists from that run, but tests did not pass.
- Do not merge, deploy to production, apply production migrations, or perform destructive storage actions without the user's explicit approval.

## What has been implemented (not all fully verified)
- Owner identity/profile: “FolioVault Owner”, “FOUNDER & SOLE OWNER”; Owner profile/session dialog.
- Recipient PDF library, activation flow, device-bound access and notification UI.
- Server-rendered protected PDF viewer with watermark and resource limits.
- Owner dashboard, PDF registration/upload/listing, grants and management controls.
- Messenger request/chat flows, search, draft isolation, block/report/close/reopen UI/API wiring.
- Folder management, renewal requests, upload progress and duplicate-upload checks.
- Session persistence, device-key proof-of-possession and backend security controls.
- UI improvements: empty states, responsive width, message status, long fingerprint wrapping, notification read binding correction.
- Regression tests have been added and corrected repeatedly; **latest-head test pass is not yet confirmed**.

## Main work still incomplete
1. Finish latest Android CI run 617. If it fails, read the exact failing test/log and fix only the real current-head issue. Do not treat old run failures as latest.
2. Obtain a passing unit-test/build validation on the current source checkpoint.
3. Install and test on a real Android device: Owner and Recipient workflows, activation/device binding, PDF viewing, chat, notification, screen recording warning, keyboard/insets, accessibility and large text.
4. Complete server-authoritative screen-capture strike/ban policy. `FLAG_SECURE` blocks screenshots; Android 15+ recording visibility can show a warning, but client-side warning/counter is not authoritative enforcement.
5. Repair Render staging service configuration (previously missing Dockerfile/root-directory configuration); validate the current PR against staging.
6. Resolve or explicitly document SQLite migration 0014 limitation: SQLite constraint alteration raised `NotImplementedError`; PostgreSQL migration validation had passed earlier.
7. Configure Firebase/FCM before push notifications can work.
8. Implement and validate Android Key Attestation if it remains a required security feature.
9. Complete the earlier Sections 1–11 checklist and extra features as an integrated release—not merely as separate code in draft PRs.
10. Only after all validation and user approval: prepare merge/release/production steps.

## Important product/security requirements
- A document grant is for one recipient and one approved cryptographic device key. Rebinding requires Owner reset/approval.
- Do not use IMEI or hidden hardware fingerprinting.
- Never send PDF bytes, document keys, activation/share codes, tokens, credentials or private keys to AI.
- AI chat remains **off/not configured** until provider age eligibility, privacy and safety requirements are satisfied.
- No fake upload progress; show real per-file and total progress.
- Owner library should show registered PDFs; do not expose raw object keys by default or auto-delete unregistered storage objects.
- Keep PRs Draft/Open until validation is actually complete.

## Next action for the next chat
**Resume from PR #7 head `6dcac037d32fde460115d0a2054e36392fdf9f42`.** A source correction replaced deprecated/incompatible `fetchSemanticsNodes()` assertions with Compose `assertExists()` / `assertCountEquals(0)` assertions. No CI result has yet been returned for this fix. Check the normal validation triggered by this new commit; do not rerun the failed run 618. Continue remaining work in the prescribed order and update this handoff.

## Honest completion rule
Mark a task DONE only when its implementation and required verification are confirmed. Mark it PARTIAL when code exists but tests/integration/device acceptance remain. Mark it BLOCKED with the exact reason when an external dependency or error prevents progress. The project is not complete while latest CI, staging and physical-device acceptance remain unresolved.


## Continuation — Compose test API correction (2026-12-01)

- Run 616 exposed a Kotlin test-compilation issue: the current Compose test API returns `SelectionResult` from `fetchSemanticsNodes()` and requires an argument. Replaced the five affected assertions in `app/src/test/java/com/example/FolioVaultRobolectricTest.kt` with supported `assertExists()` / `assertCountEquals(0)` assertions.
- Commit: `6dcac037d32fde460115d0a2054e36392fdf9f42`.
- Run 618 was already validating the prior docs-only head; its unit-test step failed and log retrieval returned `BlobNotFound`. Its APK assembly was still running at the latest check. It is not a validation of the correction and will not be rerun.
- Current source fix is committed but not verified. PR #7 remains Draft/Open/Unmerged; no device acceptance, merge, production migration/deploy or destructive storage action was performed.
