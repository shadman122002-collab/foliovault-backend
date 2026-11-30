# FolioVault Master Problem & Completion Checklist

Last consolidated: 2026-11-30. This is the working release checklist. “Implemented” means code exists; it is not equivalent to physical-device or production verification.

Status key: [x] implemented in code/docs; [~] partial or needs verification; [ ] pending.

## Latest verified implementation snapshot — 2026-11-30

- Last validated application-code head: `a2f9bd84b5a836395a6f7e21f839fec18c31dd91`; branch head `0a6e7c07a9cdcabc8f80afa69fd1cefe6c3bffbf` contains documentation-only consolidation after that code head.
- Backend run [46354421292](https://github.com/SH55052/foliovault-backend/actions/runs/46354421292): **success** on branch head `0a6e7c07a9cdcabc8f80afa69fd1cefe6c3bffbf`. Dependency audit, Bandit and **55 pytest tests** passed (3 warnings); PostgreSQL 18 and SQLite Alembic migrations both reached `0013_device_policy_state`.
- Android run [46354421314](https://github.com/SH55052/foliovault-backend/actions/runs/46354421314): **in progress at last check** in `testDebugUnitTest assembleDebug`; SDK/Gradle setup completed, but the build/test step and artifact upload were still pending. No latest-head APK artifact is claimed.
- Latest application code includes explicit confirmation for Owner grant/device revoke, document enable/disable, new activation-code issue, Owner credential rotation, all-session revoke, and Recipient local unlink in Bound/Revoked/Disabled states. Compose regression tests cover these flows and ban reset.
- Viewer cleanup cancels active fetch and next-page prefetch jobs. Android CI actions were updated, the KSP plugin was upgraded to 2.3.14, and CI jobs have least-privilege contents-read permission and bounded timeouts.
- FolioVault's product requirement is **strictly adults-only (18+)**, as confirmed by the Owner. However, reliable age-assurance and server-side enforcement are **not implemented**; this is a release blocker. A UI-only checkbox is not sufficient.
- AI writing assistance remains disabled. Gemini API/AI Studio is not currently an approved integration: its API-user/developer age and professional/business-use requirements are separate from the app's adults-only audience requirement. No chat message is sent to an AI service.
- Backend/Android CI is automated validation, not physical-device acceptance. No physical-device test, production migration, production backup/restore, deployment or PR merge was performed.
- PR #3 remains Draft/open/unmerged. Render remains on its base branch with auto-deploy off; Neon production remains at `0005_device_access_expiry`. Production is untouched pending independent review and explicit release approval.

## Step 1 — Existing security and access-control problems

### Device identity, binding and tokens
- [x] Android Keystore EC P-256 signing key; StrongBox attempt with fallback to TEE/software, with security level reported.
- [x] One app-wide default signing-key alias is used across grant bindings; recipient requests use per-request ECDSA proof-of-possession.
- [x] Server binds each grant to one active device binding; DB uniqueness closes concurrent activation races.
- [x] Token is scoped to device, document, grant and activation reference.
- [x] Request timestamp, canonical request signing, nonce uniqueness and replay rejection.
- [x] Access token is RAM-only; encrypted binding metadata persists.
- [x] 24-hour grant window and signed on-demand renewal using the original device key.
- [~] User-reported repeated activation/token prompt: code path auto-renews on reopen/expiry; physical reproduction after background, process death and 24-hour expiry remains required.
- [x] Device identity is the full 256-bit SHA-256 digest of the registered EC P-256 public key, shared consistently by Android and server.
- [~] This is still an app-key identity, not proof of an immutable physical handset. A reinstall/new key may evade a fingerprint-only ban.
- [~] Server-side Android Key Attestation is not implemented. It needs trusted Google roots, certificate-chain and revocation-list validation, a server challenge bound to the key, and a supported-device policy; a new/reinstalled key also cannot prove the same physical handset without managed enrollment.
- [x] Activation no longer trusts the app-supplied TEE/StrongBox label: the server stores EC_P256_SHA256 and UNKNOWN until attestation is verified. The request field is retained only for client compatibility.
- [ ] Test same handset, multiple grants, multiple key aliases, reinstall, backup/restore, key deletion and different handset.

### Protected PDF
- [x] Server-side decrypt/render; Android receives watermarked page images, not original PDF bytes or DEK.
- [x] FLAG_SECURE, privacy veil, no export/share/print controls.
- [x] Bounded server page/decrypted-PDF caches and bounded Android memory page cache.
- [x] Render Free-friendly defaults: 320 MB worker address-space cap, 2,800-pixel render dimension, 32 MiB page cache, 16 MiB decrypted-PDF cache, and one concurrent worker.
- [x] Authorization dependency runs before server cache access; cache responses are no-store.
- [x] Android page cache now includes device binding and activation reference to prevent cross-grant/watermark reuse.
- [~] Cold page rendering remains CPU-dependent; measure first-page and next-page latency on a production-capable deployed service.
- [~] Added grant-scoped Android next-page prefetch and reduced render dimensions/cache budgets for memory safety. Further watermark/render algorithm changes need cold/warm latency and memory benchmarks to avoid trading speed for weaker watermarking.
- [ ] Verify fast scrolling, page jump, large PDFs, low-memory phones and cold/warm cache.
- [x] Code review confirms isolated PDF subprocess, sanitized environment, bounded memory/CPU/time, input limits and RAM-only Android page cache; [~] hostile-PDF and low-memory behavior still need runtime verification.

### Owner, activation and infrastructure security
- [x] Owner bootstrap, credential rotation, session revoke and logout paths.
- [x] Activation code expiry, one-time consumption, invalidation and grant/device association.
- [x] Owner document disable/delete revokes grants/devices and purges relevant caches.
- [x] Release policy documented: no unreliable heuristic root-blocking; keep API reachable for changing mobile IPs and rely on activation + per-request key proof; first client scope is Android only, with no Windows viewer claim. [~] Stronger integrity still needs attestation/managed enrollment.
- [~] Live Render secret values were not exposed for verification; public HTTPS configuration and private Neon bucket exist, but production migration and restart/sleep behavior remain deployment checks.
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
- [~] Benchmark cold/warm page latency and tune cache/rendering on a deployed service and physical device.
- [x] Missing or unavailable Keystore signing key now produces Owner-revoke + fresh-activation-code recovery guidance; consumed codes are not reused.

### Appearance
- [x] Light and dark color palettes existed.
- [x] App follows Android system dark mode by default; protected viewer chrome uses theme colors.
- [x] Added persistent System / Light / Dark selector; System follows OS appearance.
- [x] Static review found no hard-coded light/dark screen colors outside the theme palette; status and navigation bar icon brightness follows the selected theme. [~] Pixel-level review still needs the user-excluded device test.

### Chat / language policy
- [x] Owner–Recipient text chat per grant, request accept/reject, Seen, presence and manual review.
- [x] No audio message or audio storage.
- [x] Rule-based English/Bangla/Banglish filter; first violation warns, second strike triggers device-key-bound FolioVault ban for Recipient.
- [x] Persistent Recipient strike counter is global across grants for the full registered key fingerprint; atomic upsert prevents concurrent count races.
- [x] Server rejects a banned key on protected PDF endpoints, activation, challenge and token renewal; Owner reset clears global and linked grant strike states and records an audit event.
- [x] Regression tests require device proof-of-possession for every Recipient document/chat API, Owner sessions for every Owner API, and global ban checks for activation/challenge/token exchange.
- [~] This ban is enforced across FolioVault for the registered key, not at Android OS level; new/replaced key and physical-device identification still require attestation/managed enrollment.
- [x] Owner reset records a device-policy-ban reset event in access history.
- [x] Owner grant revoke, device revoke, document enable/disable, new activation-code issue, credential rotation and revoke-all-session actions now require explicit confirmation dialogs.
- [x] Recipient local unlink confirmation explains that clearing app-local grant details does not revoke the server-side grant; confirmation is applied to Bound, Revoked and Disabled states.
- [x] Backend regression test verifies the first warning, second-strike ban across separate grants, and Owner reset of the global key state.
- [~] End-to-end endpoint enforcement and audit event still need production/physical verification.
- [~] Existing English/Bangla/Banglish normalization tests and cross-grant policy tests pass; the maintained rules are not exhaustive, so false-positive/missed-transliteration review remains.

### Final visual polish (after backend/security)
- [x] Created docs/google-ai-studio-ui-redesign-brief.md with product direction, Owner/Recipient screen requirements, branding/splash/motion and security-preserving acceptance criteria.
- [x] Started the in-app implementation: vector brand, adaptive launcher integration, native/fallback splash, branded header and entry screens, live Owner metrics and document-first Recipient home.
- [x] Added an original vector FolioVault mark and applied it to the adaptive launcher foreground and in-app wordmark.
- [x] Replaced the obsolete Cloudflare R2 empty-state copy with provider-neutral private object-storage wording.
- [x] Added a brief native Android 12+ splash experience with a compatible pre-Android 12 fallback theme.
- [~] Applied brand lockup to the global header, activation and Owner sign-in; redesigned Recipient home to prioritize assigned PDFs; added live Owner workspace summary tiles (actual object/storage counts, grants and bound devices).
- [~] Full premium-screen acceptance remains: motion/reduced-motion review, 360/600 dp and large-font visual review, expanded security/activity sections and Google AI Studio sign-off. No physical-device test has been performed.
- [x] Added Android unit tests asserting that legacy STRONGBOX/TEE values are never treated as server-verified hardware security.

### Optional managed-device deployment
- [ ] Decide whether to support Android Enterprise fully managed Device Owner/DPC enrollment.
- [ ] If required, build and document explicit provisioning, compliance checks and recovery on a dedicated managed test device.
- [x] Do not claim OS-level device ban for the ordinary app; documentation and UI consistently disclose registered-key-level enforcement only.

### AI writing assistance
- [x] Created docs/ai-writing-assistance-design.md defining draft-only controls, user-triggered correction/rewrite/translation/reply suggestions, privacy boundaries and release gates.
- [x] Owner confirmed FolioVault is intended exclusively for adults aged 18+; this replaces the earlier assumption that the product might include minors.
- [~] Strict age assurance and server-side enforcement are not implemented. The product must block Owner access, Recipient activation and all protected/chat use until a trusted age-verification result is present; a self-declared checkbox alone is not an assurance control.
- [~] Gemini API terms were reviewed. An adults-only audience resolves only the audience-direction concern if it is genuinely enforced; API-user/developer age and professional/business-use eligibility remain independent requirements. Do not configure Gemini API/AI Studio under the current project/operator circumstances.
- [x] No third-party AI provider currently receives chat text; no user message is sent to an AI service.
- [ ] Select and approve a privacy-minimizing age-assurance method suitable for launch jurisdictions; do not collect/store government ID images or full date of birth unless a documented legal/privacy review shows it is necessary.
- [ ] Implement authoritative server-side age-verification enforcement across Owner bootstrap/sign-in, Recipient activation and chat/protected endpoints; test that absent, failed, expired or under-18 verification is denied.
- [ ] Choose a permitted on-device model or eligible provider; record its current age, terms, privacy and data-retention review before enabling AI.
- [ ] Implement and test Bangla, English and Banglish correction, rewrite, translation and reply suggestions; never auto-send.
- [x] Audio messages remain excluded due storage/free-tier constraints.
## Step 3 — Build, deployment and release verification
- [x] Added backend/scripts/backup_database.py for passphrase-encrypted manual PostgreSQL backup and safe restore into a new empty database; encryption, tamper, wrong-passphrase, truncation and connection-option tests are included.
- [x] Added a GitHub Actions PostgreSQL 18 service integration test that creates an encrypted pg_dump, restores it into a fresh disposable database, verifies restored rows and cleans up both test databases.
- [x] Added docs/database-backup-recovery.md. [~] No production dump or restore was executed; no automatic schedule/off-site destination is configured.
- [~] Neon PostgreSQL and private uploads Object Storage exist; prior upload/list/read test reported complete. Free-plan history retention is 6 hours; no manual snapshot schedule or independent encrypted off-site backup is configured.
- [~] Render API is configured on Free plan, on base branch with auto-deploy off. Production health and environment secrets are not fully verified; Free is a test/hobby tier, not production-grade.
- [x] Added docs/production-release-runbook.md for backup, restore rehearsal, staging migration, Render staging, promotion and rollback.
- [ ] Apply migrations through 0013_device_policy_state only after explicit release approval; live production is intentionally still at 0005.
- [x] Backend CI run 46344715060 on code head 638506eec551d1ef59a84395927993b8dbc232cf passed: dependency audit, Bandit, 55 pytest tests (including real PostgreSQL encrypted backup/restore integration) and SQLite Alembic upgrade through 0013_device_policy_state.
- [x] Historical note: Android CI run 46344715573 was still running at that earlier checkpoint. The later final-head run 46351331319 succeeded; see the latest verified build snapshot above.
- [ ] Download/install the latest CI debug APK and run complete Owner + Recipient end-to-end tests on a physical device.
- [ ] Test device ban -> all FolioVault recipient endpoints denied; Owner review/reset -> access restored only after approval.
- [ ] Test same-device reopen, process death, token renewal, 24-hour boundary and different-device rejection.
- [x] Added route-level regression checks requiring device proof-of-possession on all Recipient PDF/chat routes, Owner sessions on all Owner routes, and global ban checks on activation/challenge/token exchange.
- [~] Owner storage/history, page controls, cache scoping and theme code are implemented; live storage behavior and latency still need approved deployment/device tests.
- [x] Added docs/android-key-attestation-design.md documenting complete server-side trust-root, CRL, challenge, app-id and key-binding requirements; attestation itself remains unimplemented.
- [x] Added docs/google-ai-studio-ui-redesign-brief.md, docs/ai-writing-assistance-design.md, docs/database-backup-recovery.md and docs/production-release-runbook.md.
- [ ] Final independent security review, production-grade hosting/backup decision, staged migration/restore rehearsal and explicit Owner approval; PR stays Draft, with no merge/deploy without explicit instruction.
- [x] Added confirmation dialogs before Owner grant revocation, device revocation, document enable/disable changes and revocation of all Owner sessions; regression UI tests cover these confirmations and Owner ban reset.

## Current working notes
- Owner storage inventory, file add/remove, storage-byte display and access-history clear already exist in the codebase; validate on live server rather than reimplementing blindly.
- Server and Android page caches already exist. The Android cache-key correction prevents reuse of a page image across different grant/device/activation-reference contexts; next-page prefetch is implemented, but performance still needs physical-device benchmarking
- The policy ban is enforced within FolioVault for the registered full SHA-256 public-key fingerprint; a new key can bypass it until attestation or managed enrollment is implemented. It does not lock or manage Android OS.
- Android Enterprise Device Owner/DPC is a separate opt-in managed-device deployment; an ordinary app cannot lock or control the whole Android OS.
- PR #3 remains Draft, unmerged and undeployed. Live Neon production remains at migration 0005_device_access_expiry, and Render still points at the base branch with auto-deploy disabled; do not apply migrations or switch the service without explicit release approval.


## Current non-device verification snapshot — 2026-11-30
- Neon project FolioVault has a private uploads bucket. Read-only inventory showed the production Alembic revision is 0005_device_access_expiry; PR migrations through 0013_device_policy_state have not been applied there. The project API reports a 6-hour history-retention window (matching Neon Free Instant Restore); no manual snapshot objects or scheduled snapshot jobs were configured at inspection time.
- Render service foliovault-api is on the base branch feature/multi-recipient-grants, Free plan, region Oregon, and auto-deploy is off. The currently live deploy is from the base branch; the PR was not deployed.
- Neon Free plan now lists 1 GB PostgreSQL storage per project, 5 GB object storage per project, and up to 6 hours of Instant Restore; the UI's 5 GB label applies only as an Object Storage reference, not database storage. Beyond the 6-hour restore window, no independent encrypted off-site database backup was configured.
- The Owner storage inventory reports actual bucket object sizes/counts but its free-plan quota is a reference/configuration estimate, not a live billing/quota API. Render Free is a testing/hobby tier, not recommended for production use.
- The PDF worker uses a separate subprocess, sanitized environment, 320 MB address-space limit, 15-second CPU limit, 25-second parent timeout and a single-worker semaphore; caches are capped at 48 MiB total. Render Free has a 512 MB service RAM limit and 15-minute idle spin-down, so maximum-size PDF performance and OOM headroom still require a deployed benchmark.
- Manual encrypted database backup utility, tests, backup/recovery guide and production release runbook were added to the repo; a backup has not been executed against production.
- Current PR includes migration 0013_device_policy_state, which expands device fingerprint storage to the full 64-character SHA-256 hex digest and adds global per-key Recipient strike state.


## Release decisions and non-device blockers
- Android is the initial supported Recipient client. There is no Windows viewer in this release scope.
- Do not add IP allowlists that would lock out recipients whose mobile/cellular IP changes; keep the API publicly reachable but require signed device-key authorization for protected routes.
- Rooted-device detection based only on files/process names is not a reliable security boundary. Current behavior documents residual risk rather than pretending it is blocked.
- Key Attestation remains a security enhancement, not implemented: Android's official guidance requires server-side certificate-chain trust validation, checking the current trusted roots and revocation status, and binding the attestation challenge to the requested key. The backend does not yet do that.
- Neon Free provides a six-hour Instant Restore window. No snapshot schedule or independent encrypted off-site backup was set because that could add usage/storage costs; a longer-term backup destination/retention policy needs a cost-approved target.
- Render Free is not suitable for production. Keep the current service untouched until a durable production hosting/availability plan is approved.
- AI writing assistance remains disabled. No third-party provider receives Recipient messages; provider choice, age eligibility, data transfer and privacy review are prerequisites.
- Premium branding, splash, transitions and dashboard redesign remain intentionally deferred until the backend/security release path is approved.


## Latest non-device implementation additions — 2026-11-30
- [x] Migration 0013 backfills legacy 16-hex device fingerprints to the full SHA-256 SPKI digest, merges per-grant Recipient strikes into one persistent per-key counter, and preserves legacy bans; migration tests cover this upgrade.
- [x] Migration 0013 refuses destructive downgrade while device policy rows exist.
- [x] Recipient moderation UI warning matches server semantics: second Recipient strike blocks that registered key across all FolioVault Recipient access, including PDFs and chats, until Owner review/reset.
- [x] Owner API route authentication and Recipient proof-of-possession route coverage have regression tests.
- [x] Manual encrypted database backup helper preserves TLS/channel-binding/connection options, writes encrypted backup files only, and refuses non-private output folders. It has not been used against production.
- [x] UI redesign, AI writing assistance, Android Key Attestation, database recovery and controlled production release guides are documented.
- [x] Backend and Android workflows were checked against current head 797fad76936d23af789b4bf2591f60e0a38c638e; both completed successfully and Android APK artifact 15346722282 was uploaded.


## Validation update — 2026-11-30 (latest code head 638506eec551d1ef59a84395927993b8dbc232cf)
- Backend run 46344715060: success. Python dependency audit reported no known vulnerabilities; Bandit reported no issues; pytest reported 55 passed, 3 warnings; Alembic upgraded SQLite through 0013_device_policy_state.
- The 55-test run includes the new PostgreSQL 18 integration test for encrypted backup creation and restoration into an empty disposable database, with restored rows verified.
- Android run 46344715573: still in progress at the last check during `testDebugUnitTest assembleDebug`; no APK artifact is claimed until the upload step completes.
- The previous Android attempt on SHA 4851bb6 failed because `postSplashScreenTheme` was incorrectly namespaced as an Android framework attribute. The style item was corrected and the latest run uses that fix.
- No production database migration, backup/restore, Render deployment, merge or physical-device test was run.

- Backend GitHub Actions run 46340011991, head 719d1d0e871469608e6eeeb261eed1967039a9c5: success. Dependency audit, Bandit, 54 pytest tests, and SQLite migration upgrade through 0013 all passed.
- Android GitHub Actions run 46340011989: attempt 1 failed only because Maven Central returned HTTP 429 while fetching org.robolectric:nativeruntime-dist-compat:1.0.18; not a source compilation or test assertion failure. Attempt 2 was manually retried and remained in progress at last check.
- pypdfium2 is pinned to 5.15.2 to avoid the yanked 4.30.1 release; its PDF rendering/watermark tests passed in the current successful backend run.
- No production database migration, backup/restore, Render deployment, merge, or physical-device test was run.


## Latest pre-device work — 2026-11-30
- [x] Original vector FolioVault mark, adaptive launcher foreground, native Android 12+ splash and pre-12 fallback theme.
- [x] Applied the branded wordmark to the global app bar and activation/Owner sign-in screens.
- [x] Recipient home now prioritizes its assigned PDFs and puts per-grant private chats in a separate section.
- [x] Owner workspace overview reads actual object inventory size/count, active grant count and distinct active bound devices; quota text remains a reference/estimate.
- [x] Removed obsolete Cloudflare R2 copy from the Owner empty state; current storage implementation is private object storage.
- [x] Backend activation ignores client-supplied TEE/StrongBox labels and stores UNKNOWN until server-side Key Attestation exists.
- [x] Legacy client-reported hardware values are presented in Android as reported/not server-verified; regression tests added.
- [x] Encrypted backup/recovery tested end-to-end in disposable PostgreSQL 18 CI: 55 pytest tests passed, dependency audit and Bandit passed, Alembic SQLite upgrade through 0013 passed on code head 638506eec551d1ef59a84395927993b8dbc232cf.
- [x] Final-head Android unit tests and debug APK build passed in run 46351331319; artifact 15346722282 is available for the later device-testing phase. [ ] Physical APK installation/acceptance is still intentionally deferred.
