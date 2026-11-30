# FolioVault — Remaining-Only Master Checklist

Updated: 30 November 2026  
Branch: `work/nonerror-batch-20261130`

This is the filtered checklist only. Completed items are intentionally omitted. Use the detailed execution ledger for implementation context. Do not retry recorded ERROR items during this pass. Stop before APK build.

## Section 1 — Owner Profile & Identity
- [ ] [PENDING] Physical-device identity-card, accessibility and compact-screen acceptance.

## Section 2 — Folder Management & Upload
- [ ] [ERROR] Byte-weighted overall Folder upload percentage.
- [ ] [ERROR] Failed-PDF retry/resume.
- [ ] [ERROR] Expected Folder PDF-count guard wired through schema, model, creation and assignment.
- [ ] [ERROR/BLOCKED] Owner Folder rename/add/remove/delete ViewModel and UI integration.
- [ ] [PENDING] Folder delete confirmation UI.
- [ ] [PARTIAL] Verify the new per-Folder object-storage reconciliation against live staging and ensure inventory refresh after add/remove operations.
- [ ] [PENDING] Verify duplicate upload/assignment idempotency.

## Section 3 — Recipient Folder & Viewer
- [ ] [PENDING] Physical-device Folder expand/collapse, PDF navigation and return-to-list acceptance.
- [ ] [PARTIAL] Verify empty, revoked, disabled and unavailable document states end-to-end.

## Section 4 — Owner Folder Dashboard
- [ ] [PARTIAL] Complete per-Folder object-store reconciliation and refresh after add/remove operations.

## Section 5 — 24-Hour Renewal
- [ ] [PARTIAL] End-to-end consistency for expired, pending, rejected and failed renewal states.
- [ ] [PENDING] Physical-device Recipient request → Owner approve/reject → device-bound refresh acceptance.

## Section 6 — Notifications
- [ ] [BLOCKED] Configure Firebase/FCM; Firebase configuration and `google-services.json` are unavailable.
- [ ] [PENDING] Android notification permission and closed-app push acceptance.
- [ ] [PARTIAL] Dedicated Chat report-review inbox/action navigation.

## Section 7 — Chat
- [ ] [ERROR/BLOCKED] Android Repository, ViewModel and UI integration for report/block.
- [ ] [PARTIAL] Separate Sent/Delivered/Seen delivery state; current read/Seen timestamps are not a full delivery-state model.
- [ ] [PARTIAL] Review moderation rules for false positives and missed cases.
- [ ] [PENDING] Physical-device reconnect and Recipient-start/Owner decision/messaging acceptance.

## Section 8 — UI, Fonts & Text Layout
- [ ] [PENDING] Full-screen text-overlap audit.
- [ ] [PENDING] Bangla, English and Banglish rendering acceptance.
- [ ] [PENDING] Large-font/dynamic-font acceptance.
- [ ] [PENDING] 360dp compact-screen acceptance.
- [ ] [PENDING] Dark-theme acceptance for Folder, Upload and Notification screens.
- [ ] [PENDING] Physical keyboard, IME and bottom-navigation acceptance.

## Section 9 — Protected PDF Viewer
- [ ] [ERROR] Continuous-viewer regression test failure.
- [ ] [PENDING] Long-PDF fast-scroll and multiple-PDF physical-device tests.
- [ ] [PENDING] Low-memory stability acceptance.
- [ ] [PENDING] Physical viewer performance acceptance.

## Section 10 — Owner Session & Access Security
- [ ] [ERROR] Revoke-all confirmation test failure.
- [ ] [ERROR] Credential-rotation confirmation test failure.
- [ ] [PENDING] Physical process-death/restart, session expiry and device-bound access acceptance.

## Section 11 — Neon, Render & Storage
- [ ] [ERROR] Neon staging migration; prior multi-statement prepared execution failed. No retry in this pass.
- [ ] [BLOCKED] Render service/configuration; no Render workspace was selected.
- [ ] [PENDING] Verify staging schema and live API integration.
- [ ] [PENDING] Render staging Dockerfile/root-directory and health verification.
- [ ] [PENDING] Verify Render-to-Neon PostgreSQL and private object-storage connectivity.
- [ ] [PENDING] Live upload failure/retry and per-Folder object-size reconciliation.

## Section 12 — CI & APK Verification
- [ ] [ERROR] Android CI run 46415288538: revoke-all confirmation, credential-rotation confirmation and continuous-viewer tests failed; not rerun.
- [ ] [ERROR] Backend run 46451452940: Folder-detach test failed with `NameError: Document is not defined`; not rerun.
- [ ] [PENDING] Verify current working-branch Android/backend CI after the separate error-resolution phase.
- [ ] [PENDING] APK artifact, size/SHA-256, installability and final-commit match — do not start until explicitly reaching the APK-build phase.

## Section 13 — Physical Device Acceptance
- [ ] [PENDING] Owner login/profile/session.
- [ ] [PENDING] Folder create, multi-PDF upload, progress and retry.
- [ ] [PENDING] Folder assignment, Recipient display and PDF selection.
- [ ] [PENDING] Protected continuous viewer and return-to-list.
- [ ] [PENDING] Individual and Folder-wide revoke.
- [ ] [PENDING] Renewal request, Owner approval and rejection.
- [ ] [PENDING] Notifications and chat.
- [ ] [PENDING] Different-device rejection and approved-device continuity.
- [ ] [PENDING] Compact screen, large fonts, keyboard, dark theme.
- [ ] [PENDING] Network interruption, low-memory and process restart.

## Section 14 — Release Blockers
- [ ] [PENDING] Android Key Attestation implementation and server-side validation policy.
- [ ] [PENDING] Final release/security policy.
- [ ] [PENDING] Hostile/malformed PDF review.
- [ ] [PENDING] API rate-limiting and abuse-protection review.
- [ ] [PENDING] Independent security review.
- [ ] [PENDING] Backup/recovery plan and approved restore rehearsal.
- [ ] [PENDING] Verify rate-limit behavior through the deployed reverse proxy and confirm shared/distributed enforcement requirements.
- [ ] [PENDING] Final review/merge decision for Draft PR #5 and #6; no merge without Owner approval.

## Security Acceptance
- [x] Server-issued, Owner-approved, device-bound renewal and no raw API key exposure are already implemented in code; Recipient self-approval is blocked server-side. Physical/staging acceptance remains tracked in Sections 5, 10 and 13.
