# FolioVault Master Problem & Completion Checklist

Last consolidated: 2026-11-30. This is the working release checklist. “Implemented” means code exists; it is not equivalent to physical-device or production verification.

Status key: [x] implemented in code/docs; [~] partial or needs verification; [ ] pending.

## Step 1 — Existing security and access-control problems

### Device identity, binding and tokens
- [x] Android Keystore EC P-256 signing key; StrongBox attempt with fallback to TEE/software, with security level reported.
- [x] One app-wide default signing-key alias is used across grant bindings; recipient requests use per-request ECDSA proof-of-possession.
- [x] Server binds each grant to one active device binding; DB uniqueness closes concurrent activation races.
- [x] Token is scoped to device, document, grant and activation reference.
- [x] Request timestamp, canonical request signing, nonce uniqueness and replay rejection.
- [x] Access token is RAM-only; encrypted binding metadata persists.
- [x] 24-hour grant window and signed on-demand renewal using the original device key.
- [~] User-reported repeated activation/token prompt: code path auto-renews on reopen/expiry, but must be reproduced on physical device after app background, process death and 24-hour expiry.
- [x] Device identity is the full 256-bit SHA-256 digest of the registered EC P-256 public key, shared consistently by Android and server.
- [~] This is still an app-key identity, not proof of an immutable physical handset. A reinstall/new key may evade a fingerprint-only ban.
- [ ] Add and validate Android Key Attestation / stronger enrolled-device identity, and define supported-device policy (StrongBox/TEE requirements).
- [ ] Test same handset, multiple grants, multiple key aliases, reinstall, backup/restore, key deletion and different handset.

### Protected PDF
- [x] Server-side decrypt/render; Android receives watermarked page images, not original PDF bytes or DEK.
- [x] FLAG_SECURE, privacy veil, no export/share/print controls.
- [x] Bounded server page/decrypted-PDF caches and bounded Android memory page cache.
- [x] Render Free-friendly defaults: 320 MB worker address-space cap, 2,800-pixel render dimension, 32 MiB page cache, 16 MiB decrypted-PDF cache, and one concurrent worker.
- [x] Authorization dependency runs before server cache access; cache responses are no-store.
- [x] Android page cache now includes device binding and activation reference to prevent cross-grant/watermark reuse.
- [~] Cold page rendering remains CPU-dependent; measure first-page and next-page latency on deployed Render service.
- [ ] Optimize slow page-wise watermark rendering without weakening per-recipient watermarking.
- [ ] Verify fast scrolling, page jump, large PDFs, low-memory phones and cold/warm cache.
- [ ] Recheck temporary plaintext handling, bitmap cleanup, malicious PDF and worker resource limits.

### Owner, activation and infrastructure security
- [x] Owner bootstrap, credential rotation, session revoke and logout paths.
- [x] Activation code expiry, one-time consumption, invalidation and grant/device association.
- [x] Owner document disable/delete revokes grants/devices and purges relevant caches.
- [~] Verify root policy, IP allowlist policy and Windows Viewer scope; no release decision yet.
- [ ] Verify every production secret, HTTPS, PostgreSQL migration, private storage access and Render restart/sleep behavior.
- [x] Confirmed Render Free plan exposes 512 MB RAM; reduced default worker/cache budgets to reserve headroom.
- [~] Actual memory headroom, large-file behavior and service stability still require deployed performance/load checks.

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
- [x] Page number controls and page jump.
- [x] Token renewal flow is automatic through device-key challenge; tokens remain memory-only by design.
- [x] Viewer bitmap cache is grant/device/watermark scoped.
- [~] Reopen flow and token prompt bug need physical reproduction; never ask user to re-enter a consumed activation code for an already-bound device.
- [x] Prefetch the next page in the Android viewer into the bounded, grant-scoped memory cache.
- [~] Benchmark cold/warm page latency and tune cache/rendering using physical-device measurements.
- [ ] Add clear, non-activation-loop error/recovery for missing or invalidated Keystore key.

### Appearance
- [x] Light and dark color palettes existed.
- [x] App follows Android system dark mode by default; protected viewer chrome uses theme colors.
- [ ] Add an explicit Light / Dark / System setting and persist preference.
- [ ] Review every Owner/Recipient/Chat component in dark mode, including dialogs, text fields, status bars and privacy veil.

### Chat / language policy
- [x] Owner–Recipient text chat per grant, request accept/reject, Seen, presence and manual review.
- [x] No audio message or audio storage.
- [x] Rule-based English/Bangla/Banglish filter; first two warnings, third strike triggers device-key-bound FolioVault ban for Recipient.
- [x] Persistent Recipient strike counter is global across grants for the full registered key fingerprint; atomic upsert prevents concurrent count races.
- [x] Server rejects a banned key on protected PDF endpoints, activation, challenge and token renewal; Owner reset clears global and linked grant strike states and records an audit event.
- [~] This ban is enforced across FolioVault for the registered key, not at Android OS level; new/replaced key and physical-device identification still require attestation/managed enrollment.
- [x] Owner reset records a device-policy-ban reset event in access history.
- [x] Backend regression test verifies the first two warnings, third-strike ban across three separate grants, and Owner reset of the global key state.
- [~] End-to-end endpoint enforcement and audit event still need production/physical verification.
- [ ] Review moderation list for false positives/missed transliterations and ensure warning text is accurate.

### Final visual polish (after backend/security)
- [ ] Create final FolioVault brand/logo treatment.
- [ ] Add polished animated splash/loading experience.
- [ ] Smooth screen transitions and interaction states.
- [ ] Redesign separate Owner and Recipient dashboards to the requested premium/commercial-app standard.
- [ ] Do this after backend/security completion; then hand the final UI brief to Google AI Studio without disturbing backend work.

### Optional managed-device deployment
- [ ] Decide whether to support Android Enterprise fully managed Device Owner/DPC enrollment.
- [ ] If required, build and document explicit provisioning, compliance checks and recovery on a dedicated managed test device.
- [ ] Do not claim OS-level device ban for the ordinary app; current enforcement is registered-key-level within FolioVault.

### AI writing assistance
- [ ] Bangla, English and Banglish understanding; auto-reply; rewrite/improve; spelling/grammar correction; translation.
- [x] No third-party AI provider currently receives chat text.
- [ ] Choose a provider/on-device model only after current terms, age requirements, data handling and privacy review; then implement opt-in suggestion UI.
- [x] Audio messages remain excluded due storage/free-tier constraints.

## Step 3 — Build, deployment and release verification
- [~] Neon PostgreSQL and private uploads Object Storage exist; prior upload/list/read test reported complete.
- [~] Render API configured; verify health, HTTPS, environment variables, production migrations and storage permissions.
- [ ] Apply migrations through 0013_device_policy_state before deploying the updated API.
- [~] Latest Backend CI and Android CI are running on the newest PR head; final results must be checked before release.
- [ ] Build/install latest APK and run complete Owner + Recipient end-to-end tests on physical device.
- [ ] Test device ban -> all FolioVault recipient endpoints denied; Owner review/reset -> access restored only after approval.
- [ ] Test same-device reopen, process death, token renewal, 24-hour boundary and different-device rejection.
- [ ] Verify storage inventory/deletion, access-history clear, PDF performance, page jump and dark mode.
- [ ] Final security review; PR stays Draft until user explicitly approves; no merge/deploy without explicit instruction.

## Current working notes
- Owner storage inventory, file add/remove, storage-byte display and access-history clear already exist in the codebase; validate on live server rather than reimplementing blindly.
- Server and Android page caches already exist. The Android cache-key correction prevents reuse of a page image across different grant/device/activation-reference contexts; next-page prefetch is implemented, but performance still needs physical-device benchmarking
- The latest policy-ban implementation is key-fingerprint-bound. It must not be described as guaranteed physical-device/OS-wide blocking until attestation or managed-device enrollment is implemented.
- Android Enterprise Device Owner/DPC is a separate opt-in managed-device deployment; an ordinary app cannot lock or control the whole Android OS.
- PR #3 remains Draft, unmerged and undeployed. Live Neon production currently remains at migration 0005_device_access_expiry, and Render still points at the base branch with auto-deploy disabled; do not apply the new migrations or switch the service without explicit release approval.


## Current non-device verification snapshot — 2026-11-30
- Neon project FolioVault has a private uploads bucket. Read-only inventory showed the production Alembic revision is 0005_device_access_expiry; PR migrations through 0013_device_policy_state have not been applied there. The project API reports a 6-hour history-retention window (matching Neon Free Instant Restore); no manual snapshot objects or scheduled snapshot jobs were configured at inspection time.
- Render service foliovault-api is on the base branch feature/multi-recipient-grants, Free plan, region Oregon, and auto-deploy is off. The currently live deploy is from the base branch; the PR was not deployed.
- Neon Free plan now lists 1 GB PostgreSQL storage per project, 5 GB object storage per project, and up to 6 hours of Instant Restore; the UI's 5 GB label applies only as an Object Storage reference, not database storage. Beyond the 6-hour restore window, no independent encrypted off-site database backup was configured.
- The Owner storage inventory reports actual bucket object sizes/counts but its free-plan quota is a reference/configuration estimate, not a live billing/quota API. Render Free is a testing/hobby tier, not recommended for production use.
- The PDF worker uses a separate subprocess, sanitized environment, 320 MB address-space limit, 15-second CPU limit, 25-second parent timeout and a single-worker semaphore; caches are capped at 48 MiB total. Render Free has a 512 MB service RAM limit and 15-minute idle spin-down, so maximum-size PDF performance and OOM headroom still require a deployed benchmark.
- Current PR includes migration 0013_device_policy_state, which expands device fingerprint storage to the full 64-character SHA-256 hex digest and adds global per-key Recipient strike state.
