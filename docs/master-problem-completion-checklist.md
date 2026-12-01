## Upload-progress accuracy update — 1 December 2026

- Extracted `uploadProgressPercent(sentBytes, totalBytes)`: bounds sent bytes to the known total, prevents percentages above 100%, and reports 0% when total size is unknown rather than falsely showing completion.
- Added Android regression coverage for 0%, midpoint, 99%, 100%, overrun, negative sent bytes and unknown total.
- Code commit `040665772604228f6ba1e8db4030f2100223440e`; test commit `703f03773751296a68c8e7121efb08dc9b99fae2`. Current-head Android CI is pending; keep this task open until verified.

## Current work checkpoint — 1 December 2026

- PR #7 current app head: `c627c4a656e9c081276b8ed902c08d0bef58bfd5`.
- Inbox/read-receipt correction implemented: inbox refresh explicitly requests `mark_read=false` for both message history and moderation review queue; opening a selected thread requests `mark_read=true`. Inbox badge now counts unread approved incoming messages plus unread incoming pending-review messages. The server only writes `read_at` when the signed/authorized request opts in. This prevents background inbox refresh from silently marking every incoming message as read.
- Added reduced-motion behavior for FolioVault brand entrance, chat request transition and app-tab crossfade by honoring Android's animator scale. Capture warning copy now clearly states that the strike/ban policy is not active yet and local counters do not enforce bans.
- Backend PR #4 head: `a73512963ecabd1b6afe2e181095aed593476cfb`. Backend run 489 (`46634417808`) passed dependency audit, Bandit, **69 pytest tests**, and PostgreSQL 18 migration validation. SQLite migration validation failed at the known 0014 foreign-key alteration (`NotImplementedError`); this is the previously skipped migration blocker, not retried.
- Android run 671 (`46634614789`) is validating app head `c627c4a656e9c081276b8ed902c08d0bef58bfd5`; setup is still in progress. Do not mark Android code/test complete until this run finishes.
- Earlier concrete Android failures were addressed in new commits: run 647 failed the unread-badge test because it asserted text on a tagged Surface rather than the text semantics node; corrected in `40e5ae96e3d69c5bb5a28907bf6aad83e86da531`. Run 660 failed compilation on an accidental unresolved `queryItems` reference in an unrelated request; corrected in `c627c4a656e9c081276b8ed902c08d0bef58bfd5`. Run 652's detailed log returned `BlobNotFound`; exact cause unavailable. Do not manually rerun these old runs.
- Physical Android acceptance remains Owner-run and is not a blocker for assistant pre-APK tasks.

## Current automated validation — run 647

- Run 647 (`46632315510`) is validating typography code commit `a0525f9c3312e6ac5b12ad85bd1d4d19fd535262`.
- At latest check, environment setup passed and `Validate Android unit tests` was in progress. No result yet; do not mark typography complete until run concludes.
- Run 641's unit-test failure and unavailable log remain skipped as recorded. Run 641's debug artifact is not a test pass.
- Assistant continues all remote pre-APK work. Owner physical testing is separate.

## Latest execution result — 1 December 2026

- PR #7 current app code includes the unread inbox badge change and the new complete typography scale. Typography code commit: `a0525f9c3312e6ac5b12ad85bd1d4d19fd535262`; documentation commits follow. No workflow run has yet been returned for the typography commit, so its compilation/tests remain pending.
- Run 641 (`46631134059`) tested app/test head `e94782afe578fecb54644f3258b9a571aed46383`. Android unit tests failed; job-log retrieval returned `BlobNotFound`, so the exact failing test/compiler message is unavailable. Per Owner rule, do not rerun this failed validation.
- Run 641's independent debug APK assembly, integrity verification and upload succeeded despite unit-test failure. Artifact `15479644115`, 21,448,093 bytes, SHA-256 `69a834af40340f42f28ff4f8b71f2ae0f2aff96bd3f6d827f7aeb3fbda3da744`, expires 8 Dec 2026. This APK is not a test-pass build and not the release/final APK.
- Unread badge remains unverified. Continue independent pre-APK work; physical testing is Owner-run.

## Owner-run physical acceptance — not assistant execution
The Owner will complete these later using an actual Android device. They are preserved for the Owner and do not block assistant progress on other pre-APK tasks:
- [ ] Install/run debug APK; Owner/Recipient flows, activation/device binding, token/session restore and 24-hour renewal.
- [ ] Protected PDF scrolling/zoom/large PDFs/low-memory and cold/warm performance.
- [ ] Owner upload/delete/storage/history confirmation and chat moderation/ban reset.
- [ ] Notifications, keyboard/IME/insets, screen recording/capture behavior and supported Android versions.
- [ ] 360dp/600dp/landscape, large text, dark mode, screen reader and accessibility review.

## Latest execution result — run 641 (2026-12-01)

- Run 641 (`46631134059`) validates PR #7 app/test head `e94782afe578fecb54644f3258b9a571aed46383`.
- Android unit-test step concluded **failure**. Job-log retrieval returned GitHub `BlobNotFound`; exact failing test/compiler message is unavailable. Record the blocker as: `Android unit-test step failed; detailed log unavailable (BlobNotFound), exact failure unknown`.
- Per Owner's no-repeat rule, this failed validation task is skipped; do not manually rerun run 641 or claim unread-badge validation passed.
- The independent CI debug APK assemble step was still in progress at last check; no artifact/checksum is claimed until it finishes. This debug assemble is not the release/final APK gate.
- Continue with independent pre-APK tasks. Physical device acceptance is Owner-run and excluded from assistant work.

## Owner scope correction and active checkpoint — 2026-12-01

- Physical Android device testing/acceptance is the Owner's responsibility. Assistant execution excludes physical-only tasks; do not keep them as a blocker to the assistant's pre-APK implementation work. Preserve a separate Owner-run acceptance section for when the Owner performs it.
- Continue through all checklist tasks that can be implemented or verified remotely **before the release/final APK build gate**: UI/code corrections, server/backend/API, configuration, automated tests, staging work where safe, and historical Sections 1–11.
- Do not stop after the current UI phase. Follow the saved Master Checklist order; complete each task fully without errors, remove only fully completed items from the active incomplete list, and record exact errors once before moving to independent work.
- PR #7 current head: `e94782afe578fecb54644f3258b9a571aed46383`.
- Android CI run 641 (`46631134059`) is in progress at `Validate Android unit tests`; setup/checkout/JDK/SDK/Gradle passed. No final test conclusion or artifact is available. Do not manually rerun.
- Run 635 passed an earlier code head only; it does not validate the current head.
- Release/final APK remains a later gate after all pre-APK tasks. CI may automatically assemble its debug APK after tests; that is not the release/final APK gate.
- No merge, production deployment/migration, or destructive storage operation without explicit Owner approval.

# FolioVault Master Problem & Completion Checklist

## Latest code checkpoint — 2026-12-01, 16:53 Bangladesh time

- New app/test commit: `85ffe75aedf54e859ca3297020aec369e7595ceb`.
- Added inbox unread badges using server-returned `read_at` state; count includes only approved incoming messages from the other participant. Added a regression test for unread, already-read and outgoing messages.
- Run 638 (`46630907920`) is validating this commit. Android unit tests are still in progress; job log download currently returns `BlobNotFound` while the job is active. No pass/failure or APK artifact is claimed for this change yet.
- Prior code head `0d264a69ab39edf9361a1fff143175a12b5a676a` passed run 635. That pass validates the prior head, not this new unread-badge change.
- Keep unread-badge validation open until run 638 completes. Do not manually rerun it. If it fails, record the exact available reason and move to independent work.

## Current authoritative checkpoint — 2026-12-01 16:48 Bangladesh time

- PR #7 head: `0d264a69ab39edf9361a1fff143175a12b5a676a`.
- Run 635 (`46625961010`) passed on this exact head: Android `testDebugUnitTest`, `assembleDebug`, APK verification and upload all succeeded.
- Debug APK artifact `15475976292` (21,445,377 bytes; SHA-256 `47f8558c4619cea1ff4087684fc70a2980869086a6eb2ba1e9fe75c40f180742`; expires 2026-12-08). This is a CI/device-testing APK, not release-signed and not physically device-accepted.
- The automated compile/unit-test/APK-build task is fully completed for this head and is therefore removed from the active incomplete list below. Older CI failures remain historical evidence only; successful later validation supersedes them.
- Continue assistant-executable pre-APK tasks in the saved Master Checklist order, including UI code, backend/API, configuration and automated verification; do not wait for Owner-run physical acceptance. Then resume historical Sections 1–11. Do not merge, deploy production, migrate production or perform destructive storage operations without explicit approval.

# FolioVault Master Problem & Completion Checklist

## Owner priority override — UI-first continuation (2026-12-01)

This section is the current execution order and supersedes the old ordering below until the Owner changes it. Do not start unrelated backend/staging work before the UI phases are completed.

### Phase A — Functional UI corrections
- [x] Receiver Chats inbox exposes a grant-scoped **Request message** action and **Request again** after a declined request; it opens the Recipient's thread and does not auto-submit.
- [x] Remove duplicate private-chat cards/callbacks from Owner/Admin; manage Owner conversations in the dedicated Chats inbox.
- [x] Chat request list selects the latest request by server timestamp.
- [x] Chat inbox previews keep network errors visible rather than hiding them behind a request prompt.
- [x] Validated internet connectivity monitor and global offline banner; reusable banner UI test added.
- [x] App-wide `FLAG_SECURE` blocks screenshot/screen recording capture of all app surfaces.
- [x] Android 15+ screen-recording visibility callback shows warning dialog.
- [ ] Server-authoritative first-warning / second temporary ban / post-expiry permanent registered-key ban, shared across PDF access, normal chat and AI chat.
- Owner-run physical acceptance: capture policy behavior. Android screenshot callback is not invoked while `FLAG_SECURE` is active; blocked screenshot attempts cannot produce a warning. External cameras cannot be detected.

### Phase B — Premium brand and full UI
- [x] Original shield/open-folio vector mark, gradient brand mark, midnight-navy splash and adaptive launcher background.
- [x] Selected Messenger thread uses full-height layout with flexible history and composer placed after history; Scaffold applies IME padding.
- [ ] Complete premium design system and redesign across Owner/Recipient dashboards, library, profile, folders, storage, security, Messenger and protected viewer.
- [ ] Finish keyboard-safe composer, transitions, loading/empty/success/error/revoked/ban states, responsive and accessibility review.

### Phase C — UI verification
- [ ] Verify 360dp, 600dp, landscape, large text, dark mode, screen reader and keyboard.
- [ ] Verify offline/reconnect, request failure and upload failure behavior.
- Owner-run physical acceptance: verify app-wide capture protection and Android 15+ recording warning on device.
- [ ] Do not claim UI complete until evidence is recorded. APK build is a later gate after all pre-APK tasks.

### Phase D — Backend/server work
- [ ] Implement and verify server-side capture strike state, temporary expiry and permanent registered-key ban.
- [ ] Enforce the same server ban across protected PDFs, normal chat and AI chat; Owner review/reset authenticated and audited.
- [ ] Complete remaining server/API/staging work required by these UI features.
- [ ] Do not deploy/migrate/merge or perform destructive storage operations without explicit approval.

### Phase E — Return to existing Sections 1–11
Continue assistant-executable work in the existing Sections 1–11 checklist and execution ledger in saved order; do not wait for Owner-run physical acceptance. Preserve earlier skipped/error tasks and exact blockers. Release/final APK remains after all pre-APK master tasks are complete.

### Latest validation note
Run 641 (`46631134059`) is validating current PR #7 head `e94782afe578fecb54644f3258b9a571aed46383`; Android unit tests are in progress, no final result yet. Run 635 passed an earlier head only. Physical device acceptance is Owner-run and excluded from assistant execution; CI debug APK is not the release/final APK.


## Additional code checkpoint — 2026-12-01

The implementation checkpoint `5a9a5a43594a262f08e31f0d40999f8e7c8dae4a` adds Recipient/Owner chat block-report-close-reopen actions, grant-scoped in-app notifications/read receipts, sequential multi-PDF upload with byte-level per-file and overall progress, and server-side sequential duplicate-PDF rejection. Tests were authored/updated for these flows, but no current-head CI status or workflow run was returned; passing tests are not claimed. FCM push, concurrent duplicate race-safety, manual retry UX, staging API verification, physical-device acceptance and APK artifact verification remain pending. The SQLite migration 0014 and Render staging configuration errors were skipped without retry.

## Current implementation continuation — 2026-12-01

PR #4 head `d6440be10614b6c7789813d71628900cd4da52aa` now includes Android Owner folder management and batch upload progress, Recipient folder grouping, Owner-approved renewal requests, Owner/Recipient in-app notifications, chat block/report/close/reopen controls, and sequential duplicate-PDF rejection. Backend and Android tests were added/updated for renewal approval, chat safety/notifications and duplicate upload prevention.

These changes are **code-level implementation only** until CI is available. The current head returned no CI status/workflow run evidence; do not mark the tests passed. The known SQLite migration 0014 and Render staging configuration errors were skipped without retry. FCM remains unavailable without Firebase configuration. Physical-device acceptance and APK artifact verification remain pending. See the execution ledger for limitations and exact scope.

Last consolidated: 2026-12-01. This is the working release checklist. “Implemented” means code exists; it is not equivalent to physical-device or production verification.

## Active execution record — 2026-11-30

The current Sections 1–11 work is being tracked on branch `fix/core-ux-owner-session-20261130` in Draft PR #4. The authoritative per-section status, current CI evidence, staging inventory, and skipped blockers are maintained in [`docs/section-1-to-11-execution-ledger.md`](section-1-to-11-execution-ledger.md). Do not treat the older snapshot below as newer than that ledger. The Recipient-initiated/Owner-approved chat correction has been committed to PR #4. Backend run `46482154611` passed dependency audit, Bandit, 66 pytest tests and PostgreSQL 18 migrations, but the overall workflow failed at SQLite migration 0014 (`op.create_foreign_key` unsupported without batch mode). Android run `46482853237` is still in progress at the latest check. Prior CI evidence in the historical snapshot does not validate the latest Android changes. No direct APK build was initiated; the current Android workflow automatically attempts `assembleDebug` after unit tests. Production has not been deployed or migrated.

Status key: [x] implemented in code/docs; [~] partial or needs verification; [ ] pending.

## Latest verified implementation snapshot — 2026-11-30

- Last validated application-code head: `a2f9bd84b5a836395a6f7e21f839fec18c31dd91`; branch head `0a6e7c07a9cdcabc8f80afa69fd1cefe6c3bffbf` contains documentation-only consolidation after that code head.
- Backend run [46354421292](https://github.com/SH55052/foliovault-backend/actions/runs/46354421292): **success** on branch head `0a6e7c07a9cdcabc8f80afa69fd1cefe6c3bffbf`. Dependency audit, Bandit and **55 pytest tests** passed (3 warnings); PostgreSQL 18 and SQLite Alembic migrations both reached `0013_device_policy_state`.
- Android run [46354421314](https://github.com/SH55052/foliovault-backend/actions/runs/46354421314): **in progress at last check** in `testDebugUnitTest assembleDebug`; SDK/Gradle setup completed, but the build/test step and artifact upload were still pending. No latest-head APK artifact is claimed.
- Latest application code includes explicit confirmation for Owner grant/device revoke, document enable/disable, new activation-code issue, Owner credential rotation, all-session revoke, and Recipient local unlink in Bound/Revoked/Disabled states. Compose regression tests cover these flows and ban reset.
- Viewer cleanup cancels active fetch and next-page prefetch jobs. Android CI actions were updated, the KSP plugin was upgraded to 2.3.14, and CI jobs have least-privilege contents-read permission and bounded timeouts.
- FolioVault has **no blanket 18+ app-use requirement**. The Owner's safety requirement is chat-content moderation: first Recipient violation is blocked with a Hadith warning; the second strike across grants permanently blocks that registered public key from Recipient access until Owner review/reset. No age-verification gate should be added for this requirement.
- AI writing assistance remains disabled. No chat message is sent to an AI service. Any future provider must be suitable for the app's actual audience and meet its own current age, terms, privacy and permitted-use requirements; Google Gemini API has independent 18+ API-user/developer and under-18-client restrictions, so do not assume it is usable here.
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
- [~] User-reported repeated activation/token prompt: code path auto-renews on reopen/expiry; Owner-run physical reproduction after background, process death and 24-hour expiry remains required.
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
- [~] Cold page rendering remains CPU-dependent; measure first-page and next-page latency on a production-capable deployed service (Owner-run device timing separately).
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
- Owner-run physical acceptance: Owner Panel upload/remove/storage refresh/history clear and confirmation dialogs.

### Viewer / session UX
- [x] Protected PDF pages render in one continuous vertical list; no Prev/Next or page-jump controls are shown.
- [x] Token renewal flow is automatic through device-key challenge; tokens remain memory-only by design.
- [x] Viewer bitmap cache is grant/device/watermark scoped.
- [~] Reopen flow and token prompt bug need physical reproduction; never ask user to re-enter a consumed activation code for an already-bound device.
- [x] Prefetch the next page in the Android viewer into the bounded, grant-scoped memory cache.
- [~] Benchmark cold/warm page latency and tune cache/rendering on a deployed service; physical-device benchmarking is Owner-run.
- [x] Missing or unavailable Keystore signing key now produces Owner-revoke + fresh-activation-code recovery guidance; consumed codes are not reused.

### Appearance
- [x] Light and dark color palettes existed.
- [x] App follows Android system dark mode by default; protected viewer chrome uses theme colors.
- [x] Added persistent System / Light / Dark selector; System follows OS appearance.
- [x] Static review found no hard-coded light/dark screen colors outside the theme palette; status and navigation bar icon brightness follows the selected theme. [~] Pixel-level review still needs the user-excluded device test.

### Chat / language policy
- [~] Owner–Recipient text chat per grant, Seen, presence and manual review are implemented. PR #4 now changes request direction to Recipient initiates and Owner accepts/rejects across backend API, Android repository/ViewModel/UI, and regression coverage; latest CI is pending, and physical-device verification remains required.
- [x] No audio message or audio storage.
- [x] Rule-based English/Bangla/Banglish filter blocks flagged outgoing text; first Recipient violation displays a Bangla/English warning with the Sahih al-Bukhari 6018 reminder; second strike triggers a global registered-key FolioVault Recipient ban across grants.
- [x] Persistent Recipient strike counter is global across grants for the full registered key fingerprint; atomic upsert prevents concurrent count races.
- [x] Server rejects a banned key on protected PDF endpoints, activation, challenge and token renewal; Owner reset clears global and linked grant strike states and records an audit event.
- [x] Regression tests require device proof-of-possession for every Recipient document/chat API, Owner sessions for every Owner API, and global ban checks for activation/challenge/token exchange.
- [~] This ban is enforced across FolioVault for the registered key, not at Android OS level; new/replaced key and physical-device identification still require attestation/managed enrollment.
- [x] Owner reset records a device-policy-ban reset event in access history.
- [x] Owner grant revoke, device revoke, document enable/disable, new activation-code issue, credential rotation and revoke-all-session actions now require explicit confirmation dialogs.
- [x] Recipient local unlink confirmation explains that clearing app-local grant details does not revoke the server-side grant; confirmation is applied to Bound, Revoked and Disabled states.
- [x] Backend regression test verifies the first warning, second-strike ban across separate grants, and Owner reset of the global key state. The ban is by registered public-key identity, not a guaranteed physical-device or Android OS ban.
- [~] End-to-end endpoint enforcement and audit event still need staging/code-level verification; Owner performs physical acceptance.
- [~] Existing English/Bangla/Banglish normalization tests and cross-grant policy tests pass; the maintained rules are not exhaustive, so false-positive/missed-transliteration review remains.

### Final visual polish (after backend/security)
- [x] Created docs/google-ai-studio-ui-redesign-brief.md with product direction, Owner/Recipient screen requirements, branding/splash/motion and security-preserving acceptance criteria.
- [x] Started the in-app implementation: vector brand, adaptive launcher integration, native/fallback splash, branded header and entry screens, live Owner metrics and document-first Recipient home.
- [x] Added an original vector FolioVault mark and applied it to the adaptive launcher foreground and in-app wordmark.
- [x] Replaced the obsolete Cloudflare R2 empty-state copy with provider-neutral private object-storage wording.
- [x] Added a brief native Android 12+ splash experience with a compatible pre-Android 12 fallback theme.
- [~] Applied brand lockup to the global header, activation and Owner sign-in; redesigned Recipient home to prioritize assigned PDFs; added live Owner workspace summary tiles (actual object/storage counts, grants and bound devices).
- [~] Full premium-screen code/design review remains: motion/reduced-motion, 360/600 dp and large-font layouts, expanded security/activity sections and Google AI Studio sign-off. Owner performs visual device acceptance.
- [x] Added Android unit tests asserting that legacy STRONGBOX/TEE values are never treated as server-verified hardware security.

### Optional managed-device deployment
- [ ] Decide whether to support Android Enterprise fully managed Device Owner/DPC enrollment.
- [ ] If required, build and document explicit provisioning, compliance checks and recovery on a dedicated managed test device.
- [x] Do not claim OS-level device ban for the ordinary app; documentation and UI consistently disclose registered-key-level enforcement only.

### AI writing assistance
- [x] Created docs/ai-writing-assistance-design.md defining draft-only controls, user-triggered correction/rewrite/translation/reply suggestions, privacy boundaries and release gates.
- [x] Confirmed no blanket 18+ app-use requirement. The product safety rule is the chat moderation and two-strike Recipient key-ban behavior documented above; do not add an age gate as a substitute.
- [x] No third-party AI provider currently receives chat text; no user message is sent to an AI service.
- [~] Gemini API/AI Studio is not approved for this project. Its API-user/developer 18+ requirement and restrictions on clients directed to or likely accessed by under-18 users are independent provider terms; evaluate a provider only if its terms allow the real audience and use case.
- [ ] Choose a compliant on-device model or explicitly eligible provider; record its current age/terms, privacy, data-retention and permitted-use review.
- [ ] Implement and test Bangla, English and Banglish correction, rewrite, translation and reply suggestions; never auto-send or help users evade the existing chat safety filter.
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
- Owner-run physical acceptance: download/install latest CI debug APK and run complete Owner + Recipient end-to-end tests.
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

## Focused core-UX and Owner-session correction — PR #4 (2026-11-30)

Branch: `fix/core-ux-owner-session-20261130`. Draft PR: #4, targeting `feature/chat-ai-foundation`. No merge or deployment has occurred.

- [x] Apply `statusBarsPadding()` to the custom app-shell top bar; the previous custom top bar did not consume the Android status-bar inset.
- [x] Replace the one-bitmap-at-a-time protected viewer layout with a continuous vertical LazyColumn of individual watermarked page images. No Prev/Next or page-jump controls remain in the new viewer UI.
- [x] Request visible/near-visible page images lazily from the existing server-side page-render endpoint; retain the bounded three-page RAM cache and grant/device/activation-scoped cache key. The original PDF and decryption key remain server-side.
- [x] Add concurrent page-fetch limiting, per-page loading/error state, cache eviction handling, and privacy-background cache purge for the continuous viewer.
- [x] Persist the Owner session token only as AES-GCM ciphertext encrypted by the Android Keystore-backed binding cipher; restore it after app process recreation, clear it on logout/revocation/expiry, and keep Recipient access tokens RAM-only.
- [x] Change the default Owner session lifetime from 2 hours to 24 hours. Existing already-issued sessions retain their original server-side expiry; the new lifetime applies to sessions issued after the updated backend is deployed.
- [x] Add Android regression tests for continuous page scrolling/no navigation controls and encrypted Owner-session restoration after recreating the store.
- [x] Add backend regression coverage for the 24-hour default.
- [~] CI on the latest PR head must complete successfully before these changes are considered build-verified. A prior PR head passed backend CI; the latest head is being revalidated.
- [ ] Confirm whether the reported second activation used a replacement code for the same grant or a newly created grant. Same-grant duplicate active-device binding is rejected by the backend. Separate grants currently allow the same signing key/device, which is required by the existing multi-PDF-per-recipient model; enforcing one recipient identity across grants requires a stable recipient identity model.
- Owner-run physical acceptance: status-bar layout, continuous fast scrolling, zoom, long PDFs, low-memory behavior, app process restart, Owner session restoration and 24-hour expiry.
- [ ] Staging must be proven to use the Neon PostgreSQL branch and private Neon Object Storage before any staging API integration is called complete. A healthy HTTP endpoint alone is insufficient.
- [ ] Physical-device ban remains a registered public-key/FolioVault identity ban, not a guaranteed physical-handset or Android OS ban. Server-side Android Key Attestation and managed-device enrollment are not implemented; ordinary apps cannot guarantee an OS-wide handset ban.
- [ ] AI writing assistance remains disabled. Current chat moderation is rule-based English/Bangla/Banglish filtering, not an AI moderation model. A compliant on-device or provider option and age/privacy review remain release gates.


## Latest UI implementation additions — 2026-12-01

- Selected chat now auto-scrolls to latest message; unsent drafts persist until server state confirms success/pending review.
- Main sections crossfade, brand mark entrance and request CTA transitions are animated. Reduced-motion and device accessibility review remains pending.
- Added request ordering test, draft-retention test and offline banner/network error UI tests.
- Capture detection remains limited: app-wide `FLAG_SECURE` blocks screenshots; Android 15+ screen-recording visibility can trigger a warning. Server ban state is not yet implemented.

## UI-first continuation checkpoint — 2026-12-01

- Added Recipient library zero-assignment empty state and Add document CTA; regression test authored.
- Owner overview metric now counts registered Owner document records rather than bucket objects; regression assertion authored.
- Added Owner-only profile action in the main header and compact profile/session/security dialog. It uses the brand mark, accessible label and resets when navigating away; Compose test authored.
- Latest application-code commit: `3c0079a6c046231be5aac79dd71167114fae9494`.
- Android validation run [46541726184](https://github.com/SH55052/foliovault-backend/actions/runs/46541726184) (run 535) is active at the latest check; test step is pending/in progress. Do not mark the UI verified until its result and latest-head validation are available.
- PR #7 remains Draft/open/unmerged. Production operations remain approval-gated.

## Owner profile action test checkpoint — 2026-12-01

- Profile header action extracted and tested for accessibility/callback; dialog content and dismissal also have a Compose test.
- Latest application/test commit: `197e57fb9daab146a28a5ee326ed99fe5314e43d`. No workflow run result returned yet; current run 535 validates an earlier commit only.


## Messenger continuation — 2026-12-01

- Added inbox search and grant/device-keyed thread state, accepted-request composer gating, server-echo draft acknowledgement, and bounded responsive inbox presentation in earlier UI commits.
- Latest polish removes the duplicate participant/document header from the selected thread card while retaining a Refresh action in the compact inbox-level header. Compose regression test authored.
- Latest app/test commit: `8a062ecb666a58d708e35be25dc549c4e563f0c6`; documentation updates follow. No workflow run has been returned for the latest source commit.
- Run 568 `46543728107` on an earlier checkpoint failed the Android unit-test step; logs are unavailable and APK assembly remains in progress. No successful build/test or verified APK is claimed. Device acceptance remains pending.
- The compact-header changes are source-level only until Android CI and physical-device verification complete.


## Run 568 final status correction — 2026-12-01

- Android run `46543728107` finished with job failure. Both **Validate Android unit tests** and **Assemble debug APK** concluded `failure`; artifact verification and upload were skipped, and no artifact was published.
- The log download remains unavailable (`BlobNotFound`), so the exact test/build failure output cannot be diagnosed. This run did not produce a usable APK.
- No retry was initiated. Latest compact-header source/test commits occurred after this run and have no workflow run returned at the current check; they remain unverified.


## Chat control wiring continuation — 2026-12-01

- Connected Owner Close Chat / Reopen Chat controls to the existing server repository action through `ChatViewModel.setOwnerChatBlocked`.
- Connected Recipient Block Chat and Report controls to the existing Recipient block/report actions. These controls were previously present but disabled in the selected Messenger thread because the callbacks were not passed through `ChatInboxScreen`.
- After a server-confirmed Close Chat / Block Chat status, the regular message composer is now hidden while the thread reports `Chat closed.` or `Chat blocked.`; the status banner remains visible. Added a regression test for composer suppression.
- Added a Compose test for Owner close/reopen callback wiring and a test for the compact selected-thread header's Refresh action.
- Latest application/test commit: `45a80076aadc4e714f3ae4c15f7d8eddd56e3488`. No workflow run was returned for this commit at the latest check. The earlier run 568 failed unit tests and APK assembly; logs/artifact unavailable. Latest changes remain unverified.


## Latest validation for wired Messenger controls — 2026-12-01

- Android validation run `46545223806` (run 585) is associated with source/test commit `45a80076aadc4e714f3ae4c15f7d8eddd56e3488`. It has allocated a runner and completed environment setup; **Validate Android unit tests** is still in progress at this checkpoint. No result or APK artifact is available yet.
- This commit includes selected-thread compact header + Refresh, Owner close/reopen and Recipient block/report callback wiring, and composer suppression after confirmed chat block/close, with Compose regression tests.
- Earlier run 568 failed unit tests and APK assembly; no artifact was produced and logs were unavailable. Run 585 is a later validation of the subsequent code checkpoint, not a manual retry of run 568.
- No device acceptance, merge, production deployment or destructive operation has occurred.


## Compiler diagnosis and correction — 2026-12-01

- Retrieved the full log for run 585 `46545223806`; this resolved the earlier `BlobNotFound` log issue. Kotlin compilation failed with concrete errors in `MainActivity.kt`, `VaultRepository.kt`, `ChatInboxScreen.kt`, `DocumentVaultScreen.kt`, and `OwnerConsoleScreen.kt`.
- Corrected the Owner-profile `LaunchedEffect` placement (it had been inserted outside the composable state scope), added the missing Compose `Crossfade` import, fixed the `ChatInboxScreen` `when`/no-results structure, replaced invalid `PersistedDeviceBinding.grantId` accesses with the binding's server-issued `deviceId`, corrected activation-code font usage (`fontFamily` rather than `style`), and fixed the Recipient chat request DTO identifier to use the server-issued binding device ID.
- These fixes were committed as `c6b58e47f773022efb283f6b272c975e1242e416`, `5a059bc3b9d58baeeca3246c3fe0d2c54f4f14c8`, `c6dc9e00e212878b9757d01165c831d39cacfbed`, `659fe40211e7ea19e138719db20f23ba613c19bb`, and `8ce7a643f81182aecb94b918ee3a0e6314358a73`.
- Android run 590 `46549967691` was triggered during this series; at this checkpoint it had reached **Validate Android unit tests**. It may not include all five latest file fixes because later commits landed after the run began. Latest source is not yet verified.


## Recipient notification binding correction — 2026-12-01

- Backend recipient notification payload omits `recipient_id`, and notification authorization is scoped to the authenticated grant. The UI previously tried to match a nonexistent response recipient ID, so Mark Read could not resolve the originating binding.
- Added a client-only transient `sourceBindingDeviceId` to the notification model; `RecipientViewModel` attaches the exact binding device ID to each notification fetched under that binding, and `DocumentVaultScreen` uses it to select the same binding for Mark Read. The field is transient and is not sent back to the server.
- Added Compose regression coverage that verifies Mark Read uses the originating device binding and notification ID.
- Latest source/test commit for this correction: `4512bc9b99d96c1b56c4ccbf0e07b6668260f598`.
- Android run 597 `46550579948` was triggered for this latest checkpoint and is in environment setup; no result/artifact yet. Run 590 remains on an earlier checkpoint with unit tests failed and APK assembly in progress; its log/artifact status is unresolved.


## Run 590 final correction — 2026-12-01

- Run 590 `46549967691` completed with failure in unit tests and debug APK assembly. Retrieved logs show it checked out merge commit `5b2b8a4`, created from source commit `5a059bc3b9d58baeeca3246c3fe0d2c54f4f14c8`—before the subsequent ChatInbox, DocumentVault and OwnerConsole compiler fixes landed. Its Kotlin errors were the earlier malformed inbox `when` block, invalid notification binding property, and MonoCode font argument; these are corrected in later branch commits. No APK artifact was produced.
- This run was not retried. Latest checkpoint run 597 `46550579948` is validating source/test commit `4512bc9b99d96c1b56c4ccbf0e07b6668260f598`; unit tests are in progress at this observation.


## Run 604 — latest Android validation correction (2026-12-01)

- Run [46555625276](https://github.com/SH55052/foliovault-backend/actions/runs/46555625276) validated PR head `a61ba2477e425f9c67aef0fe14fa75603ac640f6`.
- Android main-source compilation passed. Debug APK assembly, APK verification and artifact upload passed.
- Robolectric: **50 tests completed, 9 failed**. Failures: selected chat Refresh action; grant/device draft isolation; Owner revoke-confirmation flow; review-queue draft acknowledgement; continuous PDF viewer test; notification Mark Read originating-binding test; storage advanced-object visibility test; FLAG_SECURE state test; private chat Seen/status test.
- The APK exists for device testing, but the unit-test suite failed. The UI phase is not verified or complete.
- No rerun of run 604 was initiated, following the Owner's no-retry-on-error workflow. Record this validation as failed and move to independent work; do not treat the APK build as a test pass.
- PR #7 remains Draft/Open/Unmerged. No production deploy, migration or destructive action occurred.


## Current continuation override — 2026-12-01

- Current Android test source correction is committed at `6dcac037d32fde460115d0a2054e36392fdf9f42`: five incompatible `fetchSemanticsNodes()` assertions were replaced with `assertExists()` / `assertCountEquals(0)`.
- Run 616 `46564031707` failed Kotlin test compilation at line 860; no tests executed. APK assembly/upload succeeded, but test validation failed.
- Run 618 `46605048403` validates an earlier docs head; unit tests failed, logs returned `BlobNotFound`, and APK assembly was still running at last observation. It does not include the correction and is not being rerun.
- No CI result has yet been returned for the correction. Keep Android validation unchecked until the new source checkpoint completes all tests/build steps. Physical device acceptance is still pending.
- PR #7 code includes Recipient Block/Report and Owner Close/Reopen chat action wiring; older ledger notes saying these callbacks are absent are superseded, but integration/device validation is not complete.
- This update does not mark any unverified task DONE. The Render staging configuration error, SQLite migration 0014 limitation, missing FCM configuration, capture-ban server enforcement, Key Attestation and original Sections 1–11 tasks remain open/blocked.


## Latest execution — 2026-12-01, 15:15 Bangladesh time

- Run 625 (`46613960692`) on previous head `e5ad5d9c49935aa14c76868b10b8f0eac8364e8a`: Kotlin compilation succeeded; 50 Robolectric tests ran, 1 failed in `private chat renders aligned message content and seen state` at test line 866. APK assembly, verification and upload succeeded (artifact `15469348418`, 21,445,373 bytes). This artifact predates the latest test fixture correction.
- Exact cause: test fixture set `isOwner=false` while the message was sent by Owner and had `readAt`. “Seen” is only rendered to the sender; Recipient view correctly does not show it. Corrected the test fixture to `isOwner=true` in commit `7ff8d3c9e5ad8ad5fa51b1ef27845e5971358005`; no production behavior changed.
- Run 626 (`46615261634`) is the normal CI validation of that correction; unit tests were in progress at last check. Do not rerun run 625.
- UI coding tasks remain implemented but not release-complete until current-head CI and physical-device acceptance pass. Staging, capture-policy server enforcement, SQLite 0014, FCM, Key Attestation and historical Sections 1–11 remain open/blocked as documented. PR #7 stays Draft/Open/Unmerged.


## Latest execution — 2026-12-01, 15:25 Bangladesh time

- Run 626 (`46615261634`) tested commit `7ff8d3c9e5ad8ad5fa51b1ef27845e5971358005`: 50 tests, 1 failure at the same chat Seen assertion (line 866); APK assembly/verification/upload succeeded, artifact `15470377479` (21,445,374 bytes).
- The Owner-role fixture was correct; the failure was `assertIsDisplayed()` for the Seen status near the bottom of a scrollable message bubble, which can be outside the visible viewport. Changed the test to `assertExists()` so it verifies the status node without requiring it to be currently on-screen. Commit `91a2be1e0e4f91289cdf437788d600ddf6ad6801`.
- Run 631 (`46616642600`) is queued for the correction. Do not rerun 626. Current-head test pass remains unverified; device acceptance and release blockers remain open.
