# FolioVault Master Problem & Completion Checklist

Last consolidated: 2026-12-07. This is the working release checklist. “Implemented” means code exists; it is not equivalent to physical-device or production verification.

Status key: [x] implemented in code/docs; [~] partial or needs verification; [ ] pending.

## Step 1 — Existing security and access-control problems

### Device identity, binding and tokens
- [x] Android Keystore EC P-256 signing key; StrongBox attempt with fallback to TEE/software, with security level reported.
- [x] One app-wide default signing-key alias is used across grant bindings; recipient requests use per-request ECDSA proof-of-possession.
- [x] Server binds each grant to one active device binding; DB uniqueness closes concurrent activation races.
- [x] Token is scoped to device, document, grant and activation reference.
- [x] Request timestamp, canonical request signing, nonce uniqueness and replay rejection.
- [x] Access token is RAM-only; encrypted binding metadata persists.
- [x] Server-owned 24-hour access window; refreshing an in-memory token cannot extend the approved window.
- [x] After expiry, original device-key proof creates a single pending Owner renewal request; the Owner can approve or deny it, and the next 24-hour period is recorded server-side.
- [~] User-reported repeated activation/token prompt: the new approval flow and app-reopen behavior still require physical-device verification after backgrounding, process death and the 24-hour boundary.
- [~] Device key fingerprint is an app-key identity, not proof of an immutable physical handset. Key attestation/device enrollment is not yet verified end-to-end; a reinstall or new key may evade a fingerprint-only ban.
- [ ] Add and validate Android Key Attestation / stronger enrolled-device identity, and define supported-device policy (StrongBox/TEE requirements).
- [ ] Test same handset, multiple grants, multiple key aliases, reinstall, backup/restore, key deletion and different handset.

### Protected PDF
- [x] Server-side decrypt/render; Android receives watermarked page images, not original PDF bytes or DEK.
- [x] FLAG_SECURE, privacy veil, no export/share/print controls.
- [x] Bounded server page/decrypted-PDF caches and bounded Android memory page cache.
- [x] Authorization dependency runs before server cache access; cache responses are no-store.
- [x] Android page cache now includes device binding and activation reference to prevent cross-grant/watermark reuse.
- [x] Activation starts server-side, per-device pre-preparation of every watermarked page; each page image is AES-256-GCM encrypted at rest and progress is persisted page by page.
- [x] Recipient reader is gated on the real server preparation status; the UI reports actual percent/page counts and exposes retry/continue-later behavior.
- [x] Preparation uses a database-backed fencing token, retry limit and cancellation checks so stale workers cannot commit after a newer retry or Owner revoke/disable.
- [~] Measure total preparation time, first-page readiness and storage growth for 1–100 page PDFs on the deployed Render/object-storage configuration.
- [ ] Verify fast scrolling, page jump, large PDFs, low-memory phones and cold/warm cache.
- [ ] Recheck temporary plaintext handling, bitmap cleanup, malicious PDF and worker resource limits.

### Owner, activation and infrastructure security
- [x] Owner bootstrap, credential rotation, session revoke and logout paths.
- [x] Activation code expiry, one-time consumption, invalidation and grant/device association.
- [x] Owner document disable/delete revokes grants/devices and purges relevant caches.
- [~] Verify root policy, IP allowlist policy and Windows Viewer scope; no release decision yet.
- [ ] Verify every production secret, HTTPS, PostgreSQL migration, private storage access and Render restart/sleep behavior.
- [ ] Confirm rendering worker resource caps and actual free-tier limits.

## Step 2 — User testing issues and requested additions

### Admin / Owner Panel
- [x] Upload/add PDF; registered document list; delete registered PDF through safe revoke/delete flow.
- [x] Storage object inventory with file size, total bytes, object count and configured/reference quota.
- [x] Orphan storage object removal; raw deletion rejects registered document objects.
- [x] Access history view and clear action (clears audit rows only, not access).
- [~] Storage quota is a configured or plan-reference estimate, not a live billing meter; verify current provider/account quota.
- [x] Owner Panel displays estimated remaining bytes when a quota reference/configuration is available.
- [~] Remaining-space value is based on configured/plan-reference quota, not a live billing meter; provider quota clarification remains.
- [ ] Physical Owner Panel test for upload/remove/storage refresh/history clear and confirmation dialogs.

### Viewer / session UX
- [x] Continuous vertical PDF reader, per-page tap zoom, pinch/drag zoom, reset and next-page prefetch; no discrete Previous/Next or page-jump controls in the current design.
- [x] Device-key challenge refreshes only the remaining server-approved access window; after the 24-hour period expires, Owner approval is mandatory. Tokens remain memory-only by design.
- [x] Viewer bitmap cache is grant/device/watermark scoped.
- [~] Reopen flow and token prompt bug need physical reproduction; never ask user to re-enter a consumed activation code for an already-bound device.
- [x] Prefetch the next page in the Android viewer into the bounded, grant-scoped memory cache.
- [~] Benchmark cold/warm page latency and tune cache/rendering using physical-device measurements.
- [ ] Add clear, non-activation-loop error/recovery for missing or invalidated Keystore key.

### Appearance
- [x] Current product direction is Light-only: pearl/porcelain foundation, milky opalescent functional glass, restrained rose/lilac/cyan reflections and natural atmosphere.
- [x] Application theme and system bars stay light regardless of Android system dark mode; forced-dark rendering is disabled.
- [x] G0 nature atmosphere, G1/G2 functional glass/acrylic, G3 readable information surfaces and G4 matte PDF canvas are separated by role.
- [~] Combined scenery + opalescent gradient + glass finish has source-level implementation; validate visual balance, measured contrast, font scaling, reduced-motion and rendering performance on actual screen sizes.
- [ ] Complete phone, tablet, landscape, split-screen and physical foldable screenshot/accessibility acceptance.

### Chat / language policy
- [x] Owner–Recipient text chat per grant, request accept/reject, Seen, presence and manual review.
- [x] No audio message or audio storage.
- [x] Rule-based English/Bangla/Banglish filter; first two warnings, third strike triggers device-key-bound FolioVault ban for Recipient.
- [x] New server check rejects the banned key on protected PDF endpoints, activation, challenge and token renewal; Owner reset clears that key’s linked ban states.
- [~] This ban is enforced across FolioVault for the registered key, not at Android OS level; new/replaced key and physical-device identification still require attestation/managed enrollment.
- [ ] Test all endpoints and other grants on the same key; verify Owner reset and auditability.
- [ ] Review moderation list for false positives/missed transliterations and ensure warning text is accurate.

### Notifications and AI writing assistance
- [x] Server-backed in-app Owner and Recipient activity feeds; renewal-request, renewal-decision, PDF-prepared, document-access and device-revocation events are persisted and can be marked read.
- [~] Periodic/manual Activity refresh is implemented; Android OS push alerts remain disabled until Firebase project credentials and `google-services.json`/FCM configuration are supplied.
- [ ] Bangla, English and Banglish AI writing assistance (auto-reply, rewrite/improve, spelling/grammar correction and translation).
- [x] No third-party AI provider currently receives chat text.
- [ ] Choose a provider/on-device model only after current terms, age requirements, data handling and privacy review; then implement opt-in suggestion UI.
- [x] Audio messages remain excluded due storage/free-tier constraints.

## Step 3 — Build, deployment and release verification
- [~] Neon PostgreSQL and private uploads Object Storage exist; prior upload/list/read test reported complete.
- [~] Render API configured; verify health, HTTPS, environment variables, production migrations and storage permissions.
- [ ] Apply the current Alembic chain through `0006_preparation_worker_lease` on the production database before deploying the updated API.
- [ ] Latest Backend CI and Android CI must pass on current PR head; fix any failures.
- [ ] Build/install latest APK and run complete Owner + Recipient end-to-end tests on physical device.
- [ ] Test device ban -> all FolioVault recipient endpoints denied; Owner review/reset -> access restored only after approval.
- [ ] Test same-device reopen, process death, token renewal, 24-hour boundary and different-device rejection.
- [ ] Verify storage inventory/deletion, access-history clear, prepared-page storage growth/performance, 24-hour approval, continuous reader and Light-only UI.
- [ ] Final security review; PR stays Draft until user explicitly approves; no merge/deploy without explicit instruction.

## Current working notes
- Owner storage inventory, file add/remove, storage-byte display and access-history clear already exist in the codebase; validate on live server rather than reimplementing blindly.
- Server and Android page caches already exist. The Android cache-key correction prevents reuse of a page image across different grant/device/activation-reference contexts; next-page prefetch is implemented, but performance still needs physical-device benchmarking.
- The latest policy-ban implementation is key-fingerprint-bound. It must not be described as guaranteed physical-device/OS-wide blocking until attestation or managed-device enrollment is implemented.
- Android Enterprise Device Owner/DPC is a separate opt-in managed-device deployment; an ordinary app cannot lock or control the whole Android OS.
- This PR remains Draft, unmerged and undeployed.

## 2026-12-07 source implementation update

- [x] Added server-side Owner approval for expired 24-hour access, with persistent renewal requests and in-app activity notifications.
- [x] Added encrypted per-device prepared PDF pages, a server progress/retry API, Recipient preparation screen and a reader-open gate.
- [x] Added a database fencing token to prevent stale preparation workers from committing after retry/revoke/disable.
- [x] Added Owner renewal approval cards, Recipient and Owner notification feeds, mark-as-read actions, activity badges and periodic refresh.
- [x] Added the combined nature-photo + rose/lilac/cyan opalescent gradient pass to the approved Welcome and Owner scenery scenes; the protected Reader remains scenery-free.
- [~] Source updates and tests are not yet build/CI verified. Migrations `0004`, `0005` and `0006` must be applied in order; no production migration or deployment has been run in this work session.
- [ ] Backend pytest, Android compile/lint/unit/UI/instrumented verification, APK generation, rendered screenshots and physical-device acceptance remain outstanding.


---

## 2026-12-16 — superseding engineering status (current head 14d2636b2b86de9eca3b28505799c2f81a4e3d85)

This section supersedes earlier release, migration and UI statements where they conflict. Historical entries are retained for traceability.

### Current scope and priority
- UI redesign remains deferred until core functionality is stable. Older pearl/opalescent light-only appearance notes are not active instructions and must not be used as a basis for new UI work.
- Future UI direction is Liquid Glass. No current-head screenshot or physical-device visual acceptance is claimed.
- Source implementation or CI success alone does not make this product release-ready.

### Owner history restored as two separate features
- [x] Security-policy audit history: Owner-only paginated read and clear endpoints for SecurityAuditEvent.
- [x] Clearing security audit records creates an AUDIT_HISTORY_CLEARED event so the clear action itself remains traceable.
- [x] PDF access history: restored legacy access_events as the AccessEvent ORM model, with Owner-only paginated read and clear endpoints.
- [x] Successful activation, original-key recovery confirmation and document metadata opens create separate access-history events.
- [x] PDF access history clear removes only historical snapshots, leaves documents, activation codes, active grants, bans and Owner sessions untouched, and writes an ACCESS_HISTORY_CLEARED security audit event.
- [x] Owner Activity displays the two history feeds separately; PDF access history includes Load More pagination.
- [x] Sign-out, revoke-all-sessions and server-origin changes clear both history feeds from in-memory Owner UI state.
- [x] Backend tests cover Owner-only access, activation/open events, pagination, clear semantics, clear-audit marker and preservation of live document/grant state.

### Schema and migration
- [x] Forward-only Alembic revision 0018_access_history follows 0017_folder_name_casefold.
- [x] Migration creates access_events on a fresh schema; preserves an existing legacy table and rows; adds only missing nullable snapshot fields; validates required columns; creates the timestamp index when absent.
- [x] Migration regression tests cover legacy-row preservation, fresh schema creation and refusal of destructive downgrade.
- [x] Current-head CI successfully upgraded fresh SQLite and PostgreSQL 18 schemas through 0018_access_history.
- [~] Neon staging remains at 0015_capture_policy_state; revisions 0016–0018 have NOT been applied to staging. No staging or production migration/write has been performed.
- [~] Older references to migration 0006_preparation_worker_lease as the required migration target are obsolete. Current source migration head is 0018_access_history.

### Exact-current-head validation checkpoint
- Source head under validation: 14d2636b2b86de9eca3b28505799c2f81a4e3d85.
- Main Validation run 49736066569:
  - SQLite backend: **136 passed, 7 skipped, 2 warnings**.
  - PostgreSQL 18 backend: **143 passed, 2 warnings**.
  - Fresh SQLite and PostgreSQL 18 Alembic chains through 0018_access_history: passed.
  - Production Docker image start, Alembic startup and API health smoke: passed.
  - Android lint/Robolectric/debug APK stage was still running at this checklist update; do not mark Android complete until its job is terminal and logs/artifacts are inspected.
- Dedicated Android 16 Global Device Ban fresh-process run 49736066503 was still running at this update. A prior run on the unchanged Global Device Ban code path passed seed → force-stop → fresh-process verification, but the current-head run must still be checked to terminal.
- Android UI visual acceptance remains deferred with the UI redesign.

### Remaining release and external gates
- [ ] Finish current-head Android lint/Robolectric/debug APK job and inspect logs plus artifacts.
- [ ] Finish current-head Global Device Ban process-death run and inspect seed, force-stop and fresh-process verification results.
- [ ] Apply the validated migration chain to Neon staging only after explicit authorization; no staging write is authorized by this checklist update.
- [ ] Resolve Render legacy repo/branch deployment configuration and private-repository credential requirement; no Render configuration or deploy change is authorized.
- [ ] Physical-device Owner/Recipient acceptance and visual UI acceptance remain outstanding.
- [ ] Independent security review, hardware-backed device-attestation validation and release-key custody remain outstanding.
- [ ] A final release-signed APK is not available. CI debug signing is ephemeral and must not be represented as a release-signed APK.
- [ ] PR #8 remains Open/Draft/Unmerged. No merge, production deploy, production data/schema change, secret mutation or release-signing operation without separate explicit authorization.


## 2026-12-16 — superseding verification and release status

The following terminal evidence supersedes the earlier in-progress Android checklist items above:

### Passed on validated source head 14d2636b (source-equivalent to PR head 82374c78; only a documentation-only commit separates them)
- [x] SQLite backend suite: **136 passed, 7 skipped**.
- [x] PostgreSQL 18 backend suite: **143 passed**.
- [x] Fresh SQLite and PostgreSQL 18 migration chain through `0018_access_history`.
- [x] Production Docker image startup, Alembic startup and API health smoke.
- [x] Android lint, Robolectric/unit test, instrumentation-source compile and Debug APK assembly job; terminal Gradle `BUILD SUCCESSFUL`.
- [x] Android 16 Global Device Ban seed → force-stop/package verification → fresh-process verification; seed and verify instrumentation each report `OK (1 test)`.
- [x] CI debug APK and Android/process-death diagnostics artifacts were uploaded. Debug signing is ephemeral CI-only; this is not a release-signed APK.

### Still open / not accepted
- [ ] Exact PR-head workflow run on 82374c78 itself (the only delta from the validated code SHA was documentation; current code is source-equivalent, but the exact SHA distinction must remain recorded).
- [ ] Neon staging migration/reconciliation from 0015_capture_policy_state to source head 0018_access_history. No staging write was authorized or performed.
- [ ] Render canonical repository/branch/root/health-check correction and private Git deployment credentials.
- [ ] Deployed API ↔ Neon PostgreSQL ↔ private uploads round-trip and Owner/Recipient end-to-end integration.
- [ ] Physical handset Owner/Recipient workflow and device-key/reinstall acceptance.
- [ ] Android hardware-backed Key Attestation / TEE / StrongBox policy and validation.
- [ ] Independent professional security assessment and retest.
- [ ] Production App ID, release signer/key custody, release-signed APK and backup/recovery readiness.
- [ ] Full UI redesign and rendered visual, responsive, accessibility/TalkBack, reduced-motion, PDF-reader and physical-device acceptance. UI remains deliberately deferred until core functionality is accepted.
- [ ] Final authorized production release and user acceptance.

No merge, deployment, live migration, production data/secret mutation or destructive storage operation is authorized by this checklist update.
