# FolioVault — Remaining Task Checklist

**Updated:** 1 December 2026, Bangladesh time  
**Repository:** `SH55052/foliovault-backend`  
**PR #7:** Draft / Open / Unmerged — `ui-first-messenger-profile-20261201`  
**Current code/test head:** `ec6f8351f4e3d640cf45cc454f7a065a54b24082`

## Completed implementation — removed from active work

- Owner and Recipient UI review: identity/profile, folder inventory, protected document actions, security states, chat controls, and PDF viewer.
- Responsive/accessibility regression coverage: 360dp and 600dp/landscape, dark theme, enlarged text, semantics/content descriptions, Owner header bounds, Recipient folder row bounds.
- Recipient states: empty library, revoked/disabled access, temporary/permanent device-key policy blocks, recovery actions, and assigned-folder item visibility.
- Chat: request accept/reject, report/block/close/reopen, review queues and approve/reject callbacks, notifications, unread/read-receipt paths.
- Folder backend: recipient/device-scoped inventory, per-PDF grant/code creation, atomic multi-PDF assignment/rollback, and safe folder deletion/unassignment.
- Owner batch upload: sequential stop-on-failure, bounded/overflow-safe progress, cancellation propagation/reset, and busy-state lock preventing overlapping batches while retaining sign-out cancellation.
- Backend regression tests for duplicate renewal requests, rejected renewal, rejected chat request, chat message moderation, folder assignment/deletion, and device-bound folder access.

## Verification checkpoint

- Backend validation run **46688472026** passed **78 tests** for the current backend changes, including dependency audit, Bandit and migration checks.
- Android validation run **46692746733** is the current-head verification. It must finish unit tests, debug APK assembly, artifact verification and upload before the Android work is marked verified.
- Android run **46691250428** failed with four newly added UI assertions; those assertions were corrected in commit `ec6f8351f4e3d640cf45cc454f7a065a54b24082`. Do not treat the failed run as current validation.
- Current debug APK artifact is not yet confirmed. Release signing/build has not started.

## Remaining assistant-executable work

- [ ] Complete current Android run **46692746733**. If successful, verify the debug APK artifact and record its SHA-256/size. If it fails, record the exact failure and proceed according to the no-repeat task workflow.
- [ ] Staging validation remains blocked: Render `staging-api` previously failed with `failed to read dockerfile: open Dockerfile: no such file or directory`. The available Render connector does not expose a safe service build-context/Dockerfile update action. Do not change production.
- [x] Folder item-to-grant activation-reference mapping inspected and confirmed: assignment returns each PDF's grant and activation reference; recipient inventory joins the exact grant to its bound device and returns that device's activation reference. Added a regression assertion comparing recipient-folder references to each activation response in commit `230acdefe4fc2a13071b5ad0cb3c49290860a705`. The new assertion still requires CI execution before verification is marked passed.

## Backend PR integration — reviewed, not merged

- PR #4 targets `feature/chat-ai-foundation`; PR #7 targets `fix/core-ux-owner-session-20261130`. Their branches diverged after the common base.
- The read-receipt and capture-policy/migration work from PR #4 has been ported into PR #7 and covered by current backend validation.
- Keep PR #4 and PR #7 Draft/Open/Unmerged. No merge, deployment or production migration without explicit Owner approval.

## Owner-run physical Android acceptance

- [ ] Owner/Recipient activation, one-grant/one-device binding, different-device rejection, key loss/reinstall/restore, session renewal and revocation.
- [ ] Protected PDF continuous scroll/zoom, long files, low-memory behavior, cold/warm render and process restart.
- [ ] Owner upload/storage/history, folder assignment, chat moderation and capture-policy reset.
- [ ] Notifications, keyboard/IME/insets, capture behavior on supported Android versions.
- [ ] 360dp/600dp/landscape, large text, dark theme, screen reader and accessibility review.

## Remaining dependencies and limitations

- [ ] Firebase project/config is absent; FCM push is inactive.
- [ ] Android Key Attestation trusted-root, revocation and challenge verification is not implemented. Do not claim hardware attestation or immutable handset identity.
- [ ] AI runtime remains disabled until age/eligibility, privacy/retention, provider terms, region, safety, multilingual quality and cost gates are reviewed and approved. Never send PDFs, page images, document keys, activation/share codes, tokens, credentials or private keys to AI.
- [ ] Moderation is a reviewed token/phrase filter, not comprehensive coercion/threat/suspicious-link classification.

## Final release gate — not started

- [ ] Only after all assistant-executable pre-APK tasks pass: prepare release/final APK, verify release signing/configuration/integrity and release checklist.
- [ ] Owner completes physical acceptance and separately approves merge/release/deployment.

## Execution rules

- Remove completed tasks from the active list only after implementation and required verification pass.
- On an error, record the exact available reason once, skip that task without repeated retries, and continue independent work.
- One grant = one recipient + one approved cryptographic device key; rebind only through Owner reset/approval. No IMEI or hidden hardware fingerprinting.
- No raw object keys by default, no automatic orphan deletion, and no fabricated upload progress.
