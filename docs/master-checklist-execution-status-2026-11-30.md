# FolioVault — Master Checklist Execution Status

Updated: 30 November 2026  
Scope: User's 14-section Master Incomplete Task Checklist, including Folder, real upload progress, renewal approval, notifications, mobile UI and release requirements.

## Execution record

- Working branch: `work/nonerror-batch-20261130`
- Additional application-code commits from this A–Z follow-up: Folder object-storage reconciliation UI `b608584873302bb1722b1ae1a240e93b4aaf8b2f`; Owner logout/revoke-session rate limiting `59824151a74341cd66708d7392c0302df52b5271`; chat delivery/Seen API and receipt work is recorded as a new source-integration error because `ChatViewModel.kt` was corrupted during a later replacement and was not retried; PDF worker cancellation cleanup is in `472a332d9a52882421a2eba44c0d891fafddadd3` with an unexecuted regression test in `a9d2d39b987d7bc015cbce7b1b4e84918b84dc53`. Subsequent commits update checklists/security documentation.
- Existing feature PR #5: Draft / open / unmerged.
- Backend-only validation PR #6: Draft / open / unmerged. It is not synced to the latest working-branch commits.
- No production deployment, production migration, merge, destructive operation or new APK build was performed.
- Work was stopped before APK build.
- After the filtered-list response, resumed the A–Z audit and committed two independent code changes: actual per-Folder bucket-object reconciliation in the Owner UI (`b608584`) and route-level rate limits for Owner logout/revoke-all (`5982415`). These changes have not been CI/build verified; the prior ERROR items were not retried.

**Status meanings:** DONE = code-level implementation is present; PARTIAL = some work is present but integration or acceptance remains; ERROR = a task encountered an error and was not retried; BLOCKED = external configuration or access is missing; PENDING = not complete or requires physical-device/independent verification.

A code-level DONE is not equivalent to passing CI, physical-device acceptance or production verification.

## SECTION 1 — OWNER PROFILE & IDENTITY

- [x] Canonical Owner display name, role and static identity implementation.
- [x] Shared Owner identity card is used across Owner and Recipient surfaces.
- [~] Profile layout consistency has code-level coverage; complete screen/accessibility review remains.
- [ ] Accessibility and compact-screen physical acceptance.

## SECTION 2 — FOLDER-BASED PDF MANAGEMENT

### 2.1 Owner Folder Creation

- [x] Owner Dashboard Folder upload/create entry point and Folder name input.
- [x] Multiple PDFs can be uploaded into one Folder.
- [x] Picker's five-PDF ceiling was removed; the existing per-file 20 MB and batch 100 MB limits remain.
- [x] Folder name and PDF list are shown in the Owner Dashboard.
- [~] Backend rename endpoint and Android API/repository methods exist; Owner UI/ViewModel wiring is incomplete.
- [~] Backend endpoint and Android API/repository support adding a PDF to an existing Folder; UI/ViewModel wiring is incomplete.
- [~] Backend PDF-detach endpoint and Android API/repository support exist; UI/ViewModel wiring is incomplete.
- [ ] Folder delete confirmation UI is not complete.
- [x] Backend Folder deletion preserves PDF records, grants and encrypted objects; it removes Folder organization only.

### 2.2 Upload Progress — Percentage-Based

- [x] Visible Folder upload progress card and progress bars.
- [x] Current PDF filename and per-PDF percentage are displayed.
- [x] Completed/total PDF count is displayed.
- [x] Per-file progress callback uses actual upload-byte callbacks.
- [~] Progress remains visible after upload and the UI distinguishes successful completion from failed batches.
- [ERROR] Overall Folder percentage is not weighted by actual total bytes; the ViewModel update script failed before a commit.
- [ERROR] Failed-PDF retry is not complete. The current upload path clears the failed file's bytes; the attempted ViewModel update failed before a commit.
- [ERROR] Server-side guard preventing assignment until every expected PDF succeeds is not connected. The schema update failed with GitHub 409 Conflict; the expected-count migration file exists but is not wired into the model/API.
- [ ] A request-level idempotency key is not implemented for upload/Folder assignment. Source review confirms each repeated Folder-assignment request creates fresh grants; define retry/duplicate-submit semantics before enabling automatic resubmission.

### 2.3 Folder Assignment & Device Binding

- [x] Owner can assign a Folder to a Recipient.
- [x] Server creates separate PDF grants for the Folder's included documents.
- [x] All PDFs in one assignment must activate against the same approved device key.
- [x] Owner inventory shows Recipient and device relationships.
- [x] PDF list and assignment codes are returned in assignment details.
- [x] Per-PDF enabled state and grant/device state are represented in Owner inventory.
- [x] Folder-wide revoke endpoint and Owner confirmation action were added. It revokes included grants/devices and invalidates unused activation codes while preserving PDFs and storage objects.
- [x] Individual PDF access can be disabled/revoked without disabling unrelated PDFs.
- [x] Server activation checks prevent device-key mismatch across PDFs assigned in the same Folder.

## SECTION 3 — RECIPIENT FOLDER INTERFACE

### 3.1 Recipient Home

- [x] Assigned PDFs are grouped by Folder on Recipient Home.
- [x] Folder name and PDF count are shown.
- [x] Recipient can expand a Folder to see its PDFs.
- [x] PDF titles are displayed in the list.
- [x] Empty state added when no Folder/PDF is assigned to the approved device.
- [~] Existing disabled/revoked device/document states are shown; full Folder-state physical acceptance remains.

### 3.2 PDF Opening & Reading

- [x] Recipient opens an assigned Folder and selects a PDF.
- [x] Existing protected viewer is reused.
- [x] Continuous vertical scrolling remains; no Prev/Next or page-jump controls were added.
- [x] Existing per-page loading, error and retry UI remains.
- [x] Server-side rendering, watermarking and device-bound access remain.
- [~] Return-to-list behavior exists in the app flow; physical navigation across multiple Folder PDFs remains to be verified.

## SECTION 4 — OWNER FOLDER DASHBOARD & INVENTORY

- [x] Folder inventory, Folder name, PDF list and PDF count displayed.
- [x] Assigned Recipient and device information displayed.
- [x] Per-PDF enabled/disabled status displayed.
- [x] Backend Folder inventory now returns explicit Recipient grant → device-binding relationships, rather than only separate flattened lists.
- [x] Android DTO and Owner Dashboard display paired Recipient/device rows, including grant/device revoked status.
- [x] Storage inventory API returns Folder ID and Folder name for each registered document object; Android shows the mapping.
- [x] Folder cards show registered source-file bytes separately from actual encrypted object-storage bytes, with the registered-object match count and missing-object warning derived from the latest bucket inventory.
- [~] Live staging reconciliation and automatic refresh after add/remove operations remain unverified; add/remove UI wiring is still blocked by the previously recorded Owner Folder CRUD integration error.
- [~] Inventory refresh is wired after Folder assignment/revocation; full refresh after add/remove operations awaits Owner Folder UI/ViewModel wiring.

## SECTION 5 — 24-HOUR ACCESS RENEWAL WITH OWNER APPROVAL

### 5.1 Recipient Renewal Request

- [x] Recipient request/refresh action exists.
- [x] Expired access causes a pending Owner approval request rather than self-renewal.
- [x] Recipient receives pending/rejected status messages.
- [x] Duplicate pending requests are blocked server-side.

### 5.2 Owner Approval Notification

- [x] Owner receives persisted in-app approval notification.
- [x] Owner renewal list shows Recipient, Folder/document and device.
- [x] Approve and Reject actions exist.
- [x] No approval means no access renewal.
- [x] Rejection does not extend access or issue a new credential.
- [x] Recipient approval/rejection notifications and server audit fields exist.

### 5.3 Credential Generation After Approval

- [x] Server controls renewal credential/token issuance after Owner approval.
- [x] Renewal remains bound to the original approved device key.
- [x] Requests from another device are rejected by proof-of-possession/device binding.
- [x] Existing backend tests cover expiry, pending approval, approval and rejection flows.
- [~] Approval updates the server-side access expiry and the approved device subsequently exchanges for a fresh short-lived token; end-to-end failure-state consistency still needs acceptance testing.

## SECTION 6 — NOTIFICATION SYSTEM

- [x] In-app notification lists and unread/read state exist.
- [x] Owner renewal approval and Recipient renewal result notifications are persisted server-side.
- [x] Chat request/decision and Chat report notifications are generated server-side.
- [x] Notification cards have Open and Mark read actions.
- [x] Owner renewal notifications route to the approval list; Recipient renewal approval triggers a device-bound access refresh; Chat notifications route to the Chat tab.
- [~] Chat report notification routes to Chat, but a dedicated Android report-review inbox/action UI is not integrated.
- [x] Pending requests remain in server storage and in-app flows independently of push delivery.
- [BLOCKED] Push/FCM is not configured; `google-services.json` is missing.
- [ ] Android notification permission behavior and closed-app push delivery remain untested.

## SECTION 7 — CHAT SYSTEM REMAINING TASKS

- [x] Backend request direction changed: Recipient creates; Owner accepts/rejects.
- [x] Android API client, ViewModel, screens and MainActivity were updated to the new direction.
- [x] Backend regression tests were added for Recipient request and Owner approval/rejection notifications.
- [x] Chat request/decision notifications route to Chat.
- [ERROR] Sent/Delivered/Seen receipt implementation is incomplete: migration `0019_chat_message_delivery`, backend routes, Android API/repository/UI receipt changes and regression-test changes were added, but the `ChatViewModel.kt` replacement introduced a duplicate `package` declaration mid-file. No retry was made; the Android app source is currently build-blocked on this branch.
- [~] Recipient report and Owner chat-only block APIs, persistence, notifications and backend regression test were added. The Android repository/UI integration attempt failed before a commit and was skipped.
- [~] Existing moderation rules remain rule-based; review for false positives/missed cases remains.
- [ ] Physical-device reconnect and end-to-end chat acceptance.

## SECTION 8 — MOBILE UI, FONTS & TEXT LAYOUT

- [~] Recipient access badges stack vertically to reduce compact-screen overflow.
- [~] Folder titles/PDF labels and assignment rows use wrapping text; complete 360 dp acceptance remains.
- [~] Folder inventory shows byte size and access status; upload progress shows per-file and Folder summary.
- [~] Existing custom Editorial/Sans/Mono font families remain.
- [ ] Full text-overlap audit across every screen.
- [ ] Bangla, English and Banglish rendering acceptance.
- [ ] Android large-font/dynamic-font acceptance.
- [ ] 360 dp and compact-screen physical tests.
- [~] Existing safe drawing/IME handling remains; physical keyboard and bottom-navigation tests are pending.
- [ ] Dark-theme acceptance for every new Folder/Upload/Notification screen.

## SECTION 9 — PROTECTED PDF VIEWER

- [x] Continuous vertical viewer implementation.
- [x] Lazy page loading, page errors/retry and zoom implementation.
- [ERROR] Previous Android CI continuous-viewer regression test failed; it was not rerun.
- [ ] Fast scrolling through long PDFs.
- [ ] Low-memory behavior.
- [ ] Opening multiple PDFs from one Folder and returning to its list on a physical device.
- [x] Backend Folder/PDF revoke denies access through revoked grants/device bindings.
- [ ] Physical-device viewer performance acceptance.

## SECTION 10 — OWNER SESSION & ACCESS SECURITY

- [x] Encrypted Owner session storage and session-expiry checks.
- [x] Logout/revoke-all/expiry handling exists in code.
- [x] Renewal decision requires Owner authentication.
- [x] Device proof-of-possession is retained.
- [x] Credentials are only renewed after Owner approval.
- [x] Folder/PDF grants remain separate and device-bound.
- [ERROR] Previous Android UI tests for revoke-all confirmation and credential-rotation confirmation failed; they were not rerun.
- [ ] Physical process-death/restart and expiry acceptance.

## SECTION 11 — NEON, RENDER & STORAGE

- [x] Folder, document, grant, renewal and notification models/APIs exist in source.
- [x] Folder-to-document relationship migration exists.
- [x] Folder assignment and Recipient/device binding are implemented.
- [x] Folder create/list/rename/delete/attach/detach/revoke backend endpoints exist.
- [x] Multi-PDF client workflow uploads PDFs individually to private object storage.
- [x] Storage inventory mapping exposes Folder metadata.
- [~] New chat uniqueness, expected Folder count and Chat report migrations were added to the working branch; not applied to staging.
- [ERROR] Neon staging migration attempt returned a prepared-statement error when multiple SQL statements were submitted; no retry was made. Last verified staging revision remains `0015_pending_renewal_unique`.
- [~] Private Neon Object Storage bucket had previously passed list/upload/read checks; the new multi-PDF workflow has not been verified against live staging API.
- [BLOCKED] Render service/configuration could not be inspected because no Render workspace was selected; no second attempt was made.
- [ ] Render staging Dockerfile/root-directory correction and API health verification.
- [ ] Verify Render-to-Neon PostgreSQL and private object-storage connectivity.
- [ ] Live upload failure/retry and per-Folder object-size reconciliation.

## SECTION 12 — ANDROID CI & APK VERIFICATION

- [x] Previous Android CI run was inspected.
- [ERROR] Previous Android run `46415288538` had three failures: revoke-all confirmation, credential-rotation confirmation and continuous PDF viewer regression. No rerun was made.
- [~] Backend regression tests were added for Recipient-started chat, Folder detach, Folder revoke and Chat report.
- [ERROR] Backend validation run `46451452940` failed at `test_owner_can_remove_pdf_from_folder_without_deleting_pdf_record`: the test references `Document` without importing it. Result: 1 failed, 61 passed, 3 warnings. This run was not rerun.
- [ ] Current working-branch Android tests and new UI tests remain unverified.
- [ ] `assembleDebug`, APK artifact upload, size/SHA-256, installability and final-commit match are pending.
- [x] New APK build was intentionally not started; execution stopped before APK build.

## SECTION 13 — PHYSICAL DEVICE ACCEPTANCE

- [ ] Owner login and identity.
- [ ] Folder creation and multiple-PDF upload.
- [ ] Real Folder percentage and retry behavior.
- [ ] Folder assignment and Recipient display.
- [ ] Folder-to-PDF selection and continuous viewer.
- [ ] Renewal approval and rejection behavior.
- [ ] Push while app is closed.
- [ ] Compact screen, large font, keyboard and dark theme.
- [ ] Multiple grants, approved device and different-device rejection.
- [ ] Low-memory and process-restart behavior.

## SECTION 14 — EXISTING RELEASE BLOCKERS

- [ERROR] Previous Android UI test failures remain unresolved; no rerun.
- [BLOCKED] Render workspace/service configuration remains unavailable.
- [ERROR] Neon staging migration attempt failed; staging was not advanced.
- [ ] Trusted Android Key Attestation remains unimplemented and requires release-policy decision.
- [x] Enforcement is registered public-key identity-based; do not claim an immutable handset-level ban.
- [~] PDF worker source review: existing upload/page limits, subprocess resource bounds, sanitized worker environment, timeout and concurrency controls were inspected; cancellation now kills/waits for the child process and a corrupt-PDF upload regression test was added. Neither new test was executed; hostile corpus, low-memory and independent security review remain pending.
- [~] Code-level API rate-limit audit completed: every API route except intentionally public health probes has a route limit; Owner logout (10/minute) and revoke-all sessions (5/hour) were added to the limited routes. Reverse-proxy client identity and shared/distributed limiter behavior still require deployment verification.
- [ ] Final production backup/recovery plan and independent review.
- [x] No production migration/deployment was applied.
- [x] Draft PR #5 and backend-only Draft PR #6 remain unmerged.

## SECURITY REQUIREMENT

- [x] Renewal is server-issued and device-bound.
- [x] Owner approval is required before renewal.
- [x] No raw API key is exposed to the Recipient.
- [x] Recipient cannot self-approve a renewal.
- [x] No production deployment, production migration, merge or destructive operation was performed.

## Error/Blocked items — recorded for a separate phase

1. Overall Folder progress weighting and failed-PDF retry: ViewModel update script failed before commit; failed file bytes are currently cleared.
2. Expected Folder document-count guard: schema update failed with GitHub 409 Conflict; not retried.
3. Owner Folder CRUD ViewModel/UI wiring: update script failed before commit; rename/add/remove/delete UI remains incomplete.
4. Chat report Android repository/UI integration: expected repository anchor was not found; no second attempt.
5. Neon staging migration: multi-command prepared statement rejected; no second attempt.
6. Render: no workspace selected; no second attempt.
7. Firebase/FCM: missing `google-services.json` and Firebase setup.
8. Android CI failures from run `46415288538`: three failed tests; no rerun.
9. Backend validation run `46451452940`: one failing Folder-detach test due to missing `Document` import; no rerun.
10. New chat receipt Sent/Delivered/Seen integration: source update to `ChatViewModel.kt` introduced a duplicate mid-file `package` declaration after the backend/API/DTO/repository/UI changes had been committed. No retry was made; Android build is blocked by this source error.
11. SECURITY.md Owner-session disclosure: the file still says 2-hour TTL while the configured default is 24 hours. A documentation correction attempt did not match the source anchor; no retry was made.

The above failures are intentionally retained for the separate Error-only phase. All other independent code-level items that could be completed without retrying those failures were continued on the working branch.
