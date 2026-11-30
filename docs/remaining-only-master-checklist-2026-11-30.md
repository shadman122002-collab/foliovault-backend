# FolioVault — Remaining Master Checklist

Updated: 30 November 2026  
Working branch: `work/nonerror-batch-20261130`

Completed code-level work is intentionally omitted. This list retains only work that still needs an external dependency, physical acceptance, independent review, or a recorded error-resolution phase. Do not start APK assembly, production deployment, production migration, merge, or destructive storage cleanup without explicit Owner approval.

## Section 1 — Owner Profile & Identity
- [ ] [PENDING] Physical-device profile-card, accessibility, TalkBack and compact-screen acceptance.

## Section 2 — Folder Management & Upload
- [ ] [ERROR] If the Owner session expires during an active Folder batch, the upload loop still treats the returned auth failure as an ordinary retryable PDF failure. A dedicated update script did not match its source anchor and was not retried; inspect and resolve this in the Error-only phase.
- [ ] [PENDING] Physical acceptance of Folder create/rename/add/remove/delete, byte-weighted progress and failed-PDF retry.
- [ ] [PENDING] Validate the Folder reconciliation UI against a staging dataset containing actual Folder-assigned PDFs.

## Section 3 — Recipient Folder & Viewer
- [ ] [PENDING] Physical-device expand/collapse, PDF selection, back navigation and return-to-list acceptance.
- [ ] [PENDING] Verify empty, disabled, revoked and unavailable document states end-to-end.

## Section 4 — Owner Folder Dashboard & Storage
- [ ] [PENDING] Staging Folder-to-object size/missing-object reconciliation; the current staging `folders` table is empty and its three registered PDFs are all unassigned.
- [ ] [PENDING] Owner review of eight encrypted bucket objects with no matching Document record and the separate storage-test marker. They are untracked candidates, not confirmed orphans; do not delete without review.

## Section 5 — 24-Hour Renewal
- [ ] [PENDING] Physical-device Recipient request → Owner approve/reject → same approved device token refresh/rejection acceptance.

## Section 6 — Notifications
- [ ] [BLOCKED] Configure Firebase/FCM using Owner-supplied Firebase project settings and `google-services.json`.
- [ ] [PENDING] Android notification permission and closed-app push acceptance.

## Section 7 — Chat
- [ ] [PENDING] Physical-device Recipient-start/Owner-decision, messaging, report/review/block, reconnect and Sent/Delivered/Seen acceptance. Backend/API/Android integration is present; Owner-job cancellation on sign-out is implemented, with current-branch CI coverage pending.

## Section 8 — UI, Fonts & Text Layout
- [ ] [PENDING] Physical acceptance for Bangla, English and Banglish; large fonts; 360dp; dark theme; keyboard/IME; bottom navigation; TalkBack and text-overlap checks.

## Section 9 — Protected PDF Viewer
- [ ] [PENDING] Long-PDF fast-scroll, multi-PDF navigation, low-memory, network interruption and physical-device performance acceptance. Continuous-viewer regression tests passed in the latest completed Android unit-test run.

## Section 10 — Owner Session & Access Security
- [ ] [PENDING] Physical process-death/restart, session expiry, sign-out and device-bound access acceptance. Owner revoke-all and credential-rotation confirmation tests passed in the latest completed Android unit-test run.

## Section 11 — Neon, Render & Storage
- [ ] [PENDING] Promote the already-validated schema from Neon staging to production only after independent backup/restore rehearsal and explicit Owner approval. Staging is at `0019_chat_message_delivery`; production remains at `0005_device_access_expiry`.
- [ ] [BLOCKED] Repair/approve Render staging configuration. One staging service is live on an older feature branch with no health-check path; the other has a failed Dockerfile-path deployment. The working branch is not deployed to either service.
- [ ] [PENDING] Deploy the exact approved SHA to a correctly configured staging service, then verify health, PostgreSQL connectivity, private object storage and live upload/view/revoke/renewal/chat flows.

## Section 12 — CI & APK Verification
- [ ] [PENDING] Complete the latest current-branch run `46479125553` for SHA `41e6258363760057857fff4535ec353f7157dd3d`, including the new ORM identity-map freshness regression test.
- [ ] [PENDING] After all error-resolution and staging/device gates, run the explicitly authorized APK build, then verify artifact SHA-256, size, installability and exact source commit. **Do not start APK assembly in this phase.**

## Section 13 — Physical Device Acceptance
- [ ] [PENDING] Complete the Owner, Recipient, Folder, protected viewer, device mismatch, renewal, notifications, chat, revoke, offline/reconnect, process-restart and accessibility scenarios on supported Android hardware.

## Section 14 — Release & Security Blockers
- [ ] [PENDING] Implement and independently validate Android Key Attestation on the server; do not trust client-reported StrongBox/TEE values.
- [ ] [PENDING] Configure a shared/distributed rate-limit store and verify proxy/client-IP handling for multi-instance production.
- [ ] [PENDING] Create an independently stored encrypted database backup and perform a restore rehearsal against a disposable PostgreSQL target.
- [ ] [PENDING] Complete independent security review, hostile/malformed PDF review, release policy, incident/rollback and backup-retention decisions.
- [ ] [PENDING] Review Draft PR #5 and #6 and approve an explicit merge/release SHA. Neither PR is to be merged without Owner approval.

## Security invariants — already implemented in code
- [x] Server-issued, Owner-approved, device-bound access renewal.
- [x] Recipient cannot self-approve renewal.
- [x] No raw API key is exposed to Recipient.
- [x] Recipient PDF access is tied to the approved grant/device proof-of-possession.
- [x] Folder-wide revoke preserves encrypted PDF objects while revoking grants/devices and invalidating unused activation codes.
