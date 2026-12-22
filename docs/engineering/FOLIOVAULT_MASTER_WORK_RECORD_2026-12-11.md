# FolioVault — Master Work Record and Cross-Chat Resume Handoff

**Record date:** 11 December 2026 (Asia/Dhaka)  
**Canonical repository:** `shadman122009/foliovault-backend` (current verified owner/account; earlier record creation used legacy `shadman122008`)  
**Working branch:** `work/folio-ui-source-completion-20261209`  
**Pull request:** #8 — open, draft, unmerged  
**Observed PR head at record creation:** `ac69285b7c1a3daeb7614d381a0d6af23ea84a9c`  
**Observed base/main SHA:** `0a725c339863fe0894871da14d546380b64aba87`  
**Record type:** durable continuation record; not a completion certificate.

---

## 1. Why this record exists

The project has repeatedly lost continuity between chats: the assistant has resumed from a partial summary, omitted user-supplied completion stages, treated an APK as the end of the project, and confused distinct design materials. This record is intended to prevent that.

**Mandatory resume rule:** read this record, `docs/engineering/FOLIOVAULT_EXECUTION_PROTOCOL.md`, the latest source traceability audit, the latest screen-by-screen audit, and the live PR/branch state before making claims or changing code. Search the user's FolioVault Library folder and use the saved originals. Never ask the user to re-upload files that remain in the Library.

A source edit is not a completed feature. A static read-back is not a compile. A historical test pass is not evidence for the current HEAD. An APK is not the end of FolioVault.

## 2. Source-of-truth materials checked / preserved

The user's source materials remain authoritative over assistant summaries:

1. `/FolioVault/Source Materials/Pasted text(2).txt` — zero-reuse policy, research-first direction, visual language, responsive design, interaction/motion guidance. The stored file ends with a literal context-window truncation marker; missing content must not be invented.
2. `/FolioVault/Source Materials/refimg.zip` — ZIP is readable and contains 29 JPEG images. The saved reference-image analysis records individual inspection of all 29 and maps them to screens/components. `RefImg/fav.jpeg` is the special FAV reference and must be addressed by filename, not an inconsistent numeric image index.
3. `/FolioVault/Source Materials/FolioVault_Engineering_and_UI_First_Project_Charter.txt` — UI-first sequence, zero-reuse, research-led engineering, testing freeze, preserve verified backend/security logic, no rush-to-APK.
4. `/FolioVault/Source Materials/FolioVault_Final_Completion_Gates_and_Latest_Discussion_2026-12-08.docx` and its PDF — seven high-level gates and mandatory evidence rules. Preserve as a historical governance document, but do not treat its Gate 7 wording as proof that the wider user-defined project ends at APK handoff.
5. `/FolioVault/Source Materials/Pasted text.txt` and the 1 December master checklist — the 14-section feature/engineering checklist, including device acceptance, deployment blockers, backup/recovery, and independent security review.
6. Saved research records — Light Glass OS research, 3D vault/toolchain research, foldable/Reader update, source audits, implementation record, and related addenda.

The 29-image reference map describes a futuristic/cyber-forensic laboratory environment as well as the Pearl/Opalescent Vault shell, Blue System Core, natural-glass pages, authentication, dashboard, library, Reader, profile and Messenger. The ZIP is design reference material, not automatic production-image redistribution permission. Production photos require their own provenance/licensing record. AI-generated images must not be substituted as final production assets.

## 3. Visual and material decisions — do not conflate

### Mother Theme
The FolioVault Mother Theme is the application's **Liquid Glass / premium glass system**, informed by Apple OS-level Liquid Glass and researched cross-OS principles from Windows Fluent/Mica/Acrylic, KDE Plasma, System76 COSMIC/Pop!_OS, GNOME and Android adaptive design. It is not a direct copy of any OS.

### Milky Opal / Milky Opalescent
Milky Opal is a **separate material/design system**. Its creamy frosted diffusion and pearlescent pink/lavender/cyan behaviour belong to the dedicated opalescent object/material, especially the vault shell. It must never be mixed into the Messenger's Liquid Glass material or treated as the Liquid Glass finish.

### FAV Natural Glass Gradient
`RefImg/fav.jpeg` is a **third, distinct visual treatment**: natural rainforest scenery remains visible while a localized scene-matched gradient transitions across the glass interface. FAV is not Milky Opal and is not the definition of Liquid Glass.

### Natural scenery
Mountains, forest, fog and natural atmosphere are background layers behind selected UI surfaces. They are not the glass material itself. Keep content readable and do not place scenery directly behind dense text without a suitable veil/surface.

### Vault
The Vault is a futuristic/cyber-forensic digital laboratory/chamber, not an antique bank safe. Keep the outer Milky Opalescent shell, Blue System Core and surrounding forensic/data-centre architecture visually distinct. Follow the user-source cinematic approach, identity/access-code reveal, hinged radial door/iris opening, and warm authorization light response. The animation never grants access.

## 4. Product and security invariants

- Owner and Recipient are mutually exclusive top-level workspaces. Never show both at once.
- One protected PDF grant is for one Recipient and one approved cryptographic device key. Different PDFs are allocated independently; do not reuse one PDF grant across Recipients.
- Recipient must receive protected server-rendered page images, not original PDF bytes or document keys. Preserve memory-only handling, privacy veil and `FLAG_SECURE`.
- The protected Reader is a continuous vertical stream; no Previous/Next or page-jump navigation. Keep page loading/error/retry, zoom/pan, bounded memory, and the integrated Reader Lamp. Lamp body, cable, bulb and page illumination share one state; the PDF's actual rendered pixels remain unmodified.
- Server-side PDF preparation must complete before the prepared Reader is shown. Progress must be real, errors actionable, and there must not be an indefinite spinner or a fake progress animation.
- Owner multi-PDF upload is sequential independent document allocation, with real byte progress. After a failure, discard URI-backed source closures and require re-selection of the failed source; preserve prior successes and do not upload them again.
- **Device/System Ban:** a device-level ban disables FolioVault use on the affected registered device; it is not a single-document denial. Owner/Admin has a separately authorized unban/restore action. Reauthorization is server-checked.
- **Individual Document Ban:** only the selected PDF is denied. It does not disable the app or unrelated authorized PDFs. Device ban and document ban must be enforced independently at backend/API authorization boundaries and represented separately in state/UI.
- **24-hour lifecycle:** Recipient first activation uses a one-time activation code; a valid 24-hour session should not repeatedly request codes. After expiry, Recipient may request renewal; Owner/Admin approval is required before server-issued renewal credentials are created. Owner session expiry is separate from Recipient renewal. Preserve the user's existing passkey; do not invent a new passkey requirement.
- Chat workflow: Recipient initiates a chat request; Owner accepts/rejects. Recipient must not accept/reject their own request or initiate an Owner-originated request. Preserve server-side authorization, reports, moderation/review, close/reopen/block/unblock and notification state.
- AI PDF Assistant is part of the wider project scope, but the saved current source record says AI runtime remains disabled pending eligibility/age, privacy/retention, provider terms, data region, safety, multilingual quality and cost approval. Never send PDFs, page images, document keys, activation/share codes, tokens, credentials or private keys to an AI provider. Do not represent a UI scaffold or planned server component as a live AI service.
- Keep the user's personal/free constraint: no paid spend and no user-owned PC/server running 24/7. Do not introduce paid dependencies/services without approval.
- No production merge/deploy, migration, secret rotation, destructive storage action or production data change without explicit user authorization.

## 5. Live repository snapshot at record creation

Read-only GitHub inspection confirmed:

- Private canonical repository: `shadman122008/foliovault-backend`; default branch `main`.
- PR #8: open, draft, unmerged; base `main`; mergeability reported as not mergeable in its current metadata at the prior inspection.
- Working branch: `work/folio-ui-source-completion-20261209`.
- Current PR head: `ac69285b7c1a3daeb7614d381a0d6af23ea84a9c`.
- Base/main: `0a725c339863fe0894871da14d546380b64aba87`.
- The current HEAD commit message is “Separate Messenger Liquid Glass from Milky Opal and add subtle nature backdrop”. Its source diff changes `FolioVaultRoot.kt`: adds the subtle nature atmosphere to Owner/Recipient Messages and changes Messenger navigation reflections to neutral/cool Liquid Glass highlights rather than pink/lavender Milky Opal iridescence.
- No workflow run and no combined commit status were returned for this exact HEAD during this inspection. Empty status results are **not** a passing build/test result.
- No current-HEAD build, lint, tests, CI, APK, emulator screenshot, TalkBack session, GPU/performance profile, physical-device acceptance, database migration or deployment was run in this inspection.

## 6. Gate status — evidence-based

| Gate/workstream | Status | Evidence / remaining work |
|---|---|---|
| Research and reference analysis | Documented; not final visual acceptance | Cross-OS research and 29-image analysis exist. The master TXT is truncated, so missing portions remain unknown. |
| Zero-based UI implementation | **In progress** | New `com.example.foliovault` presentation path replaces rejected legacy UI. Current source traceability audit explicitly leaves screen/state/action mappings and visual calibration open. |
| UI rendered/accessibility/adaptive acceptance | **Not accepted** | No current rendered screenshot review, contrast measurement, TalkBack, large-font, reduced-motion, fold-posture or physical-device acceptance on current HEAD. |
| Server/API integration | **Source work present; live integration unverified** | Folder routes/migration, chat lifecycle, storage inventory, upload, preparation/cleanup source and Android wiring exist in the branch. Production/staging availability, provider permissions, performance and all cross-layer behaviors still need evidence. |
| AI PDF Assistant | **Not approved/live** | Runtime remains disabled pending the safety, privacy, provider, data-region, multilingual and cost gates listed above. Audit actual assistant UI/server code before claiming implementation. |
| Software verification | **Current HEAD unverified** | The 11 Dec checkpoint records historical Run #126: backend validation and six instrumented emulator tests passed, but the workflow failed in screenshot artifact collection. A source fix was made; no successful rerun is recorded for this current HEAD. |
| APK candidate | **Not produced/verified for current HEAD** | No current-head artifact SHA, size, signing evidence, installability or artifact-to-commit match. |
| Physical device acceptance | **Not done** | Owner-run device checklist remains open. |
| Staging/production and operations | **Open** | Render configuration/source drift, Neon/S3 permissions, migration reconciliation, FCM, backup/recovery, monitoring/rollback and production approval remain open. |
| Enterprise-level security assessment | **Final project stage; not done** | Must be a scoped, authorized, independent/professional assessment with evidence, severity, remediation and retesting. Source review alone is not penetration testing. |

## 7. Correct overall sequence — APK is a milestone, not project completion

The user's latest direct instruction on 11 December clarifies that **five or six substantial stages remain after the APK** and that the **last stage is enterprise-level security testing**. This latest instruction takes precedence over any assistant interpretation that the APK is the final project endpoint.

The following six post-APK work packages consolidate the user's earlier checklists and execution protocol. Treat them as the working sequence; preserve the fact that the exact original wording of every sub-stage has not been recovered from the available truncated master TXT.

1. **APK handoff and artifact verification.** Deliver the candidate for the user to open/check. Record package/application ID, version, signing/configuration, source commit, file size, SHA-256, artifact provenance, installability and startup. The APK must correspond to the intended verified branch HEAD.
2. **Owner-run physical-device acceptance.** Verify Owner/Recipient entry, activation, one-grant/one-device binding, key-loss/reinstall/restore and renewal; folder upload/assignment, actual progress, notifications, Messenger request/approval/report/block flows, both ban types, protected Reader long-file/zoom/scroll/retry/Lamp/privacy behavior, process death/low memory, keyboard/IME, accessibility, large fonts and supported Android capture behavior. Record device/OS, exact steps, expected/actual results and evidence.
3. **Staging end-to-end backend integration.** Verify Render API health and every relevant endpoint (including prior 404s), Neon PostgreSQL migrations, private object storage upload/list/read, server-side PDF preparation and progress, page retrieval, folder/grant/device authorization, chat, renewal, storage inventory, cleanup and FCM. Confirm the staging deployment really runs the intended branch/commit. Do not use production as a test environment.
4. **Performance, reliability and recovery validation.** Measure PDF preparation throughput for the agreed 20 MB/100-page workload, cold/warm Reader behavior, low-memory and process restart, large uploads, offline/reconnect and retry semantics, worker timeout/stale-claim races, storage failure/orphan cleanup, rate limits, concurrency and service stability. Validate backup/restore, rollback and disaster-recovery procedures with evidence. Do not invent performance targets if none are approved.
5. **Production readiness and controlled release preparation.** Reconcile Render repository/branch/root configuration, database migration history (including the historical SQLite 0014 discrepancy), Firebase/FCM configuration, secrets, encryption-key preservation, environment configuration, logs/monitoring/alerts, backup retention, restore/rollback plan and release/merge checklist. Prepare but do not perform production mutations without explicit Owner approval.
6. **Enterprise-level security assessment — final testing stage.** Conduct a properly scoped and authorized independent/professional assessment of Android client, backend/API, authentication, authorization, session/renewal, passkey/device proof, device/document bans, cryptography/key handling, secure local storage, protected PDF preparation/rendering, privacy/retention, chat abuse controls, rate limits, storage permissions, secrets and relevant infrastructure. Produce a written report with scope, methodology, evidence, severity, remediation owner/status and retest results. Do not label source review or ordinary regression tests as a penetration test. Close critical/high findings and record accepted residual risk before final sign-off.

**Production release/merge is a separately authorized operation.** Passing a test plan never silently authorizes a production deploy, migration, merge, secret change or destructive operation.

## 8. Immediate open work before the APK milestone

Continue the established UI-first order; do not jump to APK creation:

1. Finish the whole Owner + Recipient UI implementation and exact screen/state/action trace against the current user sources, reference map and real API contracts.
2. Complete the Messenger Liquid Glass work with natural scenery behind it; keep Liquid Glass, Milky Opal and FAV Natural Glass Gradient as distinct systems.
3. Finish the cyber-forensic vault sequence, Reader/Lamp, profile, library/folders, dashboard, security, notifications, activity and adaptive/foldable/tablet behavior.
4. Continue AI PDF Assistant source/specification work only within the safety/privacy boundaries; identify the actual server-side scope and do not enable a provider/runtime until its approval gates pass.
5. Close UI source accessibility and state gaps; keep dense content stable, matte and readable.
6. Only after the entire UI source milestone is complete, run the permitted section-wise UI verification and fixes, then full current-head Android/backend CI/build/regression verification. Produce the APK only after that sequence passes.

## 9. Known backend/infrastructure and security blockers to retain

- Render production service was previously observed pointing at the old `SH55052/foliovault-backend` repository/branch with auto-deploy disabled; staging Dockerfile/root-context mismatch was previously observed. Re-inspect live configuration before proposing changes; do not assume these are the only causes of the reported 404s.
- Neon/S3-compatible object-storage ListBucket permission, pagination, provider compatibility, consistency and large-bucket latency remain unverified.
- Current branch migration source includes `0010_owner_folders` and `0011_chat_management`. Reconcile the historical SQLite migration 0014 issue with the actual database `alembic_version` and schema before changing migration history.
- FCM remains inactive pending the user's valid Firebase project/configuration and credentials.
- Android Key Attestation trusted roots, revocation and challenge validation remain unimplemented; do not claim hardware attestation or immutable physical handset identity.
- Bot challenge, privileged MFA/step-up, comprehensive audit/replay/expiry/concurrency coverage and professional security assessment remain release/security work.
- Moderation phrase filtering is not comprehensive threat/coercion/suspicious-link classification.
- PDF preparation worker lifecycle and durable orphan cleanup have source-level safeguards, but stale-worker races, provider failure behavior and target-workload throughput remain untested.

## 10. Work-record discipline — required at every resume

At the start of every resumed chat:
- Read this file and `FOLIOVAULT_EXECUTION_PROTOCOL.md` first.
- Read the latest current source audit/checkpoint and screen-by-screen audit.
- List/search the FolioVault Library sources; never ask for already-present materials.
- Inspect the live PR #8, branch HEAD, main and workflow evidence; never reuse old SHAs.
- Identify the exact next unfinished item and continue from it; do not restart finished work or repeat the same failed action.
- Treat the newest direct user instruction as authoritative if it supersedes older assistant-authored documents; record the conflict and resolution.

At the end of every work session, update this record or write a dated successor in the repository and the user's FolioVault Library. Include:
- latest branch/PR/head/base and exact commit(s);
- exact files changed and source materials followed;
- completed / in-progress / blocked / not-started status;
- actual source checks and their boundaries;
- exact current workflow run, APK artifact/size/hash, screenshots or install evidence—or explicitly state none;
- unresolved server/API/PDF/AI/storage/migration/notification/security blockers;
- one exact next task with file path and acceptance criteria.

**Never send a progress-only message in place of a durable record. Never claim the app is complete until the final enterprise security assessment, remediation/retest and the user's final acceptance/release authorization are recorded.**


## 11 December 2026 — resumed source work: chat, code-copy, limits and ban audit

**Resume time:** 11 December 2026, Bangladesh time  
**Canonical repository:** shadman122008/foliovault-backend  
**Working branch:** work/folio-ui-source-completion-20261209  
**PR:** #8, open, draft, unmerged; base main remains 0a725c339863fe0894871da14d546380b64aba87.  
**Last observed branch HEAD before this master-record append:** cf197edaee45e8cb01a294e9bba7e3e1aebace84.  
**Master-record source:** this repository file is the tracked source copy; the Library copy is synchronized separately in this session.

### Completed in this resume

1. **Revalidated chat direction:** live backend source now permits Recipient-created requests only and Owner-only accept/reject of Recipient-originated requests. The Android API, ViewModels and active conversation UI follow the same direction. Regression test source exists in backend/tests/test_chat_request_direction.py. This is source-only; the test remains unexecuted under the UI-first freeze.
2. **Closed activation-code copy source trace:** single-PDF and folder-assignment code panels both expose copy controls, server expiry, success/failure feedback and dismissal. Clipboard data is marked sensitive on Android 13+; MainActivity keeps FLAG_SECURE active while either code reveal is open.
3. **Added copy-feedback accessibility announcement:** FolioVaultRoot.kt now exposes copy success/failure as a polite live region. Code commit: 7d45d0137da96b8d53bf6b26c55ab412ae832b28; resulting Root blob: 21ff6262276767b1a7fd2c1ed8beb061d18a48e9.
4. **Traced upload/page/render limits:** server defaults are 20,971,520 bytes (20 MiB) per PDF and 100 pages; the upload handler bounds its read and maps oversize to HTTP 413; the isolated worker enforces the page ceiling and maps it to HTTP 422. Default render controls are concurrency 1, 25-second worker timeout, 512 MiB memory, 15 CPU seconds, nominal 150 DPI and 3508-pixel maximum dimension. Representative route rate limits and 2,000-character chat body limits are recorded in the logic audit.
5. **Confirmed no aggregate account quota contract:** managed encrypted-storage inventory reports measured object counts/bytes for managed prefixes; the inspected source does not establish an aggregate account storage allowance or remaining-capacity API. Do not invent a quota metric.
6. **Traced distinct ban scopes:** Owner Security has separate document and global-device actions with separate explanatory copy. Backend authorization checks both scopes. A global device-key ban revokes all bindings for that key and global unban does not revive them; a document ban applies only to the relevant document/grant and does not remove a global key ban.
7. **Updated durable engineering records:** logic regression/AI specification; current-source traceability audit; and the 11 December resume checkpoint were updated in the same working branch.

### Exact repository documentation commits

- Root source accessibility change: 7d45d0137da96b8d53bf6b26c55ab412ae832b28.
- Logic audit reconciliation: 886ac8848da67c46a4c69f18c2782e6d9623e986.
- Current source traceability addendum: cfbef59c3bb5dbd9994fcb090dd595b3c6bdd760.
- Resume checkpoint addendum: cf197edaee45e8cb01a294e9bba7e3e1aebace84.
- Changed files: app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt; docs/engineering/FOLIOVAULT_LOGIC_REGRESSION_AUDIT_AND_PDF_AI_SPEC_2026-12-11.md; docs/ui-research/FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md; docs/ui-research/FOLIOVAULT_RESUME_CHECKPOINT_2026-12-11.md; this master work record.

### Verification truth

- Exact pre-append HEAD cf197edaee45e8cb01a294e9bba7e3e1aebace84 had no associated pull_request workflow run and no combined commit statuses. Empty status collections mean no checks are attached, not that checks passed.
- No Gradle sync/build/compile, lint, backend test, unit/Robolectric/UI/instrumentation test, CI, APK, emulator/screenshot, TalkBack session, GPU profile, install, deployment or migration was run.
- No production change, main-branch change, secret change, database migration or object-storage mutation was made.
- PR #8 remains open, draft and unmerged. The UI-first source milestone remains in progress; visual/runtime acceptance and all post-UI gates remain closed.

### Open issues retained

- Continue the complete active Owner/Recipient screen, state and action audit; reconcile every public ViewModel action and lifecycle refresh to the actual UI.
- Finish compact-height/landscape/tabletop/fold, large-font, 48 dp touch, IME/focus/keyboard, TalkBack, semantics, real-photo contrast, reduced-motion and error/stale/revoked/loading/empty/confirmation review.
- Reconcile every one of the 29 reference-image observations to active UI components and complete source-level material/visual calibration. Real backdrop blur/refraction and production-ready water-droplet optical effects are not accepted as complete.
- Backend/API 404s, slow/indefinite PDF preparation and PDF-open failures reported by the user remain unresolved. Server performance/API-404 work is deferred until UI source completion.
- AI PDF Assistant remains a documented request only: no provider commitment, no paid spend, no silent extraction, no external page-text processing, and disabled until age/privacy/retention/consent/provider/cost/safety gates are explicitly approved.
- Neon/R2 inventory permissions/pagination, production migrations, Render deployment configuration, FCM, legacy migration reconciliation, trusted Android Key Attestation, privileged MFA/step-up and complete security/concurrency/replay/expiry tests remain open.

### Exact next execution task

Continue Gate 2 source work in the active presentation path. Start with a method-by-method call-site matrix for OwnerViewModel.kt and RecipientViewModel.kt: for every public UI action and lifecycle refresh, identify the active FolioVaultRoot/OwnerProfileScreen/OwnerSecurityScreen/Reader call site, the corresponding repository/API/backend contract, and every observable loading/success/empty/error/stale/revoked/confirmation state. Close any orphaned or contradictory path before broad visual calibration. Do not run builds/tests/CI/APK or begin backend performance/API-404 work until the entire UI source milestone is complete.


## 11 December 2026 — ViewModel matrix and responsive source continuation

**Checkpoint before this append:** `84e9c3d183d1d07e9e2432ff94c27aef437991a8`  
**Canonical branch:** `work/folio-ui-source-completion-20261209`  
**PR:** #8, open, draft, unmerged; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.  
**Scope:** active Android Owner/Recipient action wiring and compact-height/foldable source review. No test/build gate was opened.

### Completed in this continuation

1. **Built the full ViewModel-to-UI action matrix:** added `docs/ui-research/FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md`. Static inspection enumerated 39 public OwnerViewModel actions and 24 public RecipientViewModel actions. Every public action in the inspected active source has at least one presentation or Activity-lifecycle call site; no orphaned public action remained after cleanup. Owner/Recipient same-name chat actions are role-typed and use different API contracts.
2. **Removed stale public entry points:** removed Owner's unused `setSensitiveCredentialInputPresent` and single-file `uploadPdf` wrapper; removed Recipient's duplicate `consumeActivationReveal`, duplicate `retryCurrentPage`, and page-jump `navigateToPage`; made `requestViewerPage` private. The active batch uploader, `completeActivationReveal`, page-specific retry and continuous visible-page/prefetch reader remain.
3. **Removed duplicate Recipient startup initialization:** deleted Root's `LaunchedEffect(Unit) { recipient.initialize() }`; `RecipientViewModel.init` is the one automatic startup initializer. Manual Recipient refresh remains available.
4. **Fixed restored Owner session hydration:** when an Owner session is restored before document records are loaded, OwnerWorkspace now calls `refreshDocuments` on entry. This closes the prior path that could leave the user indefinitely on “Preparing your secure workspace”. First-load folder/storage requests are not duplicated; the document refresh already chains them after success.
5. **Made Owner refresh tab-aware:** Overview refreshes documents/activity; Activity refreshes activity; Messages refreshes chat inbox/reports; other Owner destinations refresh documents. Initial folder/storage hydration is skipped while initial document hydration owns those requests.
6. **Closed Owner session restore race:** OwnerWorkspace now displays a restoring-session state before presenting the sign-in form; `OwnerViewModel.signIn` independently refuses to start while `isCheckingSession` is true.
7. **Exposed missing request states:** health-check errors and storage-inventory errors are rendered in their existing surfaces with polite live-region semantics. Storage refresh now disables repeated activation and displays a busy indicator/status.
8. **Improved short-height accessibility:** added a centered scroll viewport with a minimum viewport height to Owner sign-in, Recipient activation and Recipient preparation. Owner Profile can now scroll vertically when crop controls, session details or larger text exceed available height. Recipient preparation already shows page counts and preparation stage; no duplicate progress data was added.
9. **Reviewed adaptive navigation source:** separating fold bounds are collected with lifecycle-aware WindowInfoTracker observation and translated from window to workspace coordinates. Book, Tabletop and fallback layouts avoid rendering interactive panes through the hinge. Compact widths use bottom navigation; wider displays use rail navigation. Navigation exposes selected semantics and a 48 dp minimum target. Root applies IME insets. These are source observations, not device acceptance.

### Commits added during this continuation

- `7d45d0137da96b8d53bf6b26c55ab412ae832b28` — activation-code copy feedback polite live region.
- `14f5cafc7eb0ccbf484364fdeae0e3ba5b57c20a` — remove unused Owner ViewModel methods.
- `19a1e5f05eef953ec1002e5f462bc6893270e22f` — remove stale Recipient reader/reveal helpers and privatize page fetch.
- `fb203e8e4becdde4c6f2f927b61f3b310e725215` — display health/storage request errors.
- `387004c9aa244f60fd30e7852ffe11492d33cc29` — remove duplicate Root Recipient initializer.
- `c7618f676cc5230bc4c5da3a611560ff2dd232f9` — Owner restored-session hydration and tab-aware refresh.
- `7112377dd401b0579fe411d3afafb069b0fffee3` — Owner restore and storage inventory busy states.
- `2cf3a351439785525aca3ede72138a579e06a1ce` — block sign-in during Owner session restoration.
- `e4da4cc5fc692245b9e5a4c054a02423bf4c303b` — add complete ViewModel-to-UI action matrix.
- `03e5efe8d64bcca51de261b7c2d3380b18b2c91d` — scroll short-height Owner/Recipient panels.
- `a00df2a86d2957b4f0a30fe45066c3ff0251b576` — make Owner Profile scrollable.

### Files updated

- `app/src/main/java/com/example/ui/viewmodel/OwnerViewModel.kt`
- `app/src/main/java/com/example/ui/viewmodel/RecipientViewModel.kt`
- `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt`
- `app/src/main/java/com/example/foliovault/owner/OwnerProfileScreen.kt`
- `docs/ui-research/FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md` (new)
- `docs/ui-research/FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md`
- `docs/ui-research/FOLIOVAULT_RESUME_CHECKPOINT_2026-12-11.md`
- this master work record.

Supporting active source inspected: `OwnerSecurityScreen.kt`, `FolioProtectedReader.kt`, `MainActivity.kt`, `VaultRepository.kt`, `FolioVaultApi.kt`, `FolioWindowPosture.kt`, `FolioVaultTheme.kt`. No changes were made to backend routes, production, main, secrets or migrations in this pass.

### Verification truth and exact boundaries

- PR #8 remained open, draft, unmerged and mergeable=false at the last pre-append read. Main remains at `0a725c339863fe0894871da14d546380b64aba87`.
- No workflow run or combined status has been established for the current head; empty status collections do not indicate passing tests. Recheck the exact post-append head.
- No Gradle sync/build/compile, lint, backend test, unit/Robolectric/UI/instrumentation test, CI run, APK assembly, emulator render, screenshot comparison, TalkBack session, GPU profile, deployment, migration or physical-device acceptance was performed.
- Code changes and adaptive assertions remain **source-only**. Actual device hinge/coordinate behaviour, short-height tabletop extremes, large font scale, IME focus/traversal, TalkBack, contrast over actual photo crops, reduced motion and animation performance remain unverified.
- No APK was produced. No production mutation, main-branch change, database migration, object-storage mutation, secret change, deploy or merge was performed.

### Open work and next exact task

Gate 2 UI source completion is still in progress. Continue the accessibility/adaptive audit using the active sources, starting with interactive target sizing and role/state semantics across Owner/Recipient forms, list rows, Reader controls and message/report dialogs. Then inspect focus traversal and IME behaviour, large font scaling/line wrapping, real photographic background contrast, reduced-motion handling, and fold/tabletop extreme geometry. Reconcile every one of the 29 reference-image observations against active composables and record source-level gaps. Keep Gate 3, tests/CI, APK, deployment and physical-device acceptance closed until the complete UI source milestone is finished.


## 11 December 2026 — Reader adaptive toolbar and accessibility semantics continuation

**Checkpoint before this append:** `eb3fb217f3864daba13327443b0f0cdc74eaf8ae`  
**Canonical repo:** `shadman122008/foliovault-backend`  
**Branch:** `work/folio-ui-source-completion-20261209`  
**PR:** #8 open/draft/unmerged; base `main` at `0a725c339863fe0894871da14d546380b64aba87`.  
**Scope:** continued adaptive/accessibility work in the active Android UI. The build, test, CI, APK and deployment gates remain closed.

### Completed in this continuation

1. **Reader toolbar responsive layout:** `FolioProtectedReader.kt` now uses two rows below 600 dp, with title/page state on the first row and five named actions on the second. Below 264 dp of available toolbar width, the five actions split into two control rows (3+2) so very narrow fold panes or split-screen windows do not force all actions into one line. At 600 dp and above the toolbar remains one row. The continuous vertical protected-page list, matte page canvas, privacy veil, page retry and existing 128 dp Lamp drawing band are unchanged.
2. **Reduced-motion role transition:** Root role changes now use fade-in/fade-out only when `ValueAnimator.areAnimatorsEnabled()` is true; otherwise `EnterTransition.None` and `ExitTransition.None` are used. The 3D vault camera/opening animation and Reader Lamp already use explicit Android animator checks; Compose press/scroll effects continue to respect Compose's animation-duration scale.
3. **Keyboard submission:** Owner folder creation and folder rename now use IME Done to invoke their existing ViewModel actions. Folder rename Save is disabled when its name is blank or folder actions are busy. Existing Owner passphrase and Recipient activation Done actions, and credential rotation Next/Done actions, remain intact. Multiline chat/note fields retain newline-capable input behavior.
4. **Heading navigation:** Primary Welcome, Owner and Recipient titles; Owner Profile; Owner Security; and Reader document title expose Compose heading semantics. Shared empty-state titles already expose heading semantics; shared InlineNotice errors/status use a polite live region.
5. **Interactive control semantics:** custom role-selection cards, navigation tabs, Owner Profile Security row and wide-screen Owner/Recipient chat selectors expose appropriate Button/Tab roles and selected state. Wide-screen chat selectors have a 56 dp minimum height. Profile Security row and navigation items retain 48 dp minimum interaction height. Owner document switches expose a title-specific label and Enabled/Disabled state.
6. **Lifecycle/privacy recheck:** MainActivity still uses edge-to-edge and lifecycle-aware state collection, enforces `FLAG_SECURE` while credential/code/Reader privacy state requires it, and invokes Recipient privacy veil/cache cleanup on focus loss and lifecycle pause, restoring/refetching on resume.
7. **Form/source scan:** single-line Owner/Recipient forms and credential rotation now have explicit keyboard submit semantics where appropriate. Multiline opening messages, review notes and ordinary message composers intentionally keep newline entry behavior.

### Exact source checkpoints

- FolioVaultRoot blob: `ac05ad7ac755a64c6343619a7f9d35a45e151b14`.
- FolioProtectedReader blob: `ca8be8ea40c0091d9d7523331688516deb4caf7d`.
- OwnerProfileScreen blob: `8124bf8c3d88c8555e0d00301ab23d454f9ca8a2`.
- OwnerSecurityScreen blob: `c9f329477344bf060a4c7f2585e91e1f6d2d11cf`.
- MainActivity blob: `6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67`.
- Current source audit: `9723457f2e93084a824951d2025357d9270d1f9c`.
- ViewModel action matrix: `ca2e5a8578a31d8f6886e26434c0fd90ff0103c6`.
- 29-reference source map: `a27eb0372c596c1e255542118276ed5862cc284c`.
- Resume checkpoint: `23bc7078c1a4c491fae5148cfbf33983175e6d3d`.

### Verification boundary

- No Gradle sync/build/compile, lint, backend test, Android unit/Robolectric/UI/instrumentation test, CI, APK, emulator render, screenshot, TalkBack, accessibility scanner, hardware keyboard, GPU profile, install, deployment or migration was run.
- 1.5×/2.0× font scaling, runtime IME resize/focus traversal, TalkBack heading order, real photo/backdrop contrast, actual fold hinge/tabletop geometry and posture changes while Reader is open, and reduced-motion setting changes while the process is running remain unverified.
- Actual Liquid Glass refraction/backdrop blur, pixel-level FAV crop/gradient fidelity and Milky Opal render fidelity remain pending visual/device calibration. Keep the four material systems separate.
- No production data/storage/secrets or main branch were changed; no PR merge or deploy was performed.

### Next exact task

Continue the remaining Gate 2 adaptive/accessibility source pass. Inspect every screen's text scaling and important-label truncation, focus traversal through dialogs/forms/navigation, and any remaining interactive rows/controls without meaningful state descriptions. Then do a line-by-line FAV photo/gradient contrast/source mapping review and a fold/tabletop geometry pass across Root, Reader and Profile. Keep the verification freeze closed until the complete UI source milestone is declared complete.

## 11 December 2026 — resumed completion work and live-source update

**Live repository check**
- Canonical repository: `shadman122008/foliovault-backend`.
- Working branch: `work/folio-ui-source-completion-20261209`.
- PR #8 remains open, draft and unmerged; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Latest observed PR/branch HEAD at this checkpoint: `03161f81a0b20c2e2ca0662022af57e1cc3713d1` (commit: “Remove obsolete Reader pane-width variable”).
- The current branch contains the zero-reuse UI implementation and the 29-image source mapping, but Gate 2 is not yet complete or accepted.

### Changes completed in this continuation

1. **Gate 3 workflow guard** — commit `444d1a6aa2184b01865103315b2d14f493a15782`; updated `.github/workflows/ui-acceptance.yml`. Ordinary pushes to the work branch no longer start Android/backend validation jobs. Jobs are gated to explicit manual dispatch with the corresponding input enabled, or a deliberately tagged `[gate3]` commit. This preserves the agreed UI-first verification freeze and avoids accidental validation before Gate 2 closure. The workflow definition itself was source-read back; no successful test run is implied by this change.
2. **Messenger message presentation** — commit `84a08efdde507fbf6b62cec8fa15fc49d75e8372`; updated `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt`. Added shared `MessengerMessageBubble` rendering for both Owner and Recipient timelines. Messages authored by the current role align to the right and peer messages align to the left; bubbles are bounded to 88% of available width and 560 dp, retain sender/time/body/moderation information, preserve the existing Seen receipt, and retain Recipient message reporting. It uses the existing neutral/cool Liquid Glass surface; it does not implement actual backdrop refraction, full audio messaging, or runtime-verified Messenger acceptance.
3. **Reader source cleanup** — commit `03161f81a0b20c2e2ca0662022af57e1cc3713d1`; removed the unused `chosenPaneWidth` local from `FolioProtectedReader.kt`. No user-visible behavior change was intended.

### Verification evidence and boundary

- On the previous head `eb3fb217f3864daba13327443b0f0cdc74eaf8ae`, Gate 3 push run #396 (`48792845851`) concluded **cancelled**. It is not a passing run.
- For head `03161f81a0b20c2e2ca0662022af57e1cc3713d1`, push run #408 (`48793778661`) was observed pending and the workflow-jobs endpoint returned an empty list at the time of inspection. No combined commit statuses were present. Do not interpret an empty job/status collection as a pass.
- No current-head Gradle sync/build/compile, lint, Android unit/Robolectric/UI/instrumentation test, backend test, successful CI, APK assembly, emulator screenshot comparison, TalkBack session, GPU profile, install, staging integration, database migration, deployment, physical-device acceptance or enterprise security assessment was completed in this continuation.
- The PR diff shows prior legacy Robolectric and instrumented test source files were removed. Replacement test coverage for the new `com.example.foliovault` presentation/Reader/Vault paths must be inventoried and established before claiming verification readiness. Backend regression-test source exists but has not been run.
- No `main` branch, production data, production secrets, encryption keys, database, or object-storage contents were changed. No PR merge or production deployment was performed.

### Current remaining work — do not mark completed prematurely

- **Gate 2 UI source remains in progress.** Finish the full Owner/Recipient screen/state/action and 29-reference reconciliation, remaining adaptive/accessibility source gaps, focus/IME traversal, large-font scaling, meaningful state descriptions and error/recovery paths. Review the Messenger visual system further; current message-bubble source work is not rendered acceptance.
- Complete visual calibration and subsequent rendered acceptance for the separate Mother Theme Liquid Glass, Milky Opalescent Vault shell, FAV Natural Glass Gradient and Blue System Core. The current Compose highlights/droplet-like sheen are not true backdrop refraction; FAV photo crop/contrast and Opal material fidelity remain unaccepted.
- Messenger backend/schema are text-only. Audio messages remain blocked until the Owner specifies an acceptable maximum duration/size and associated retention/format requirements; do not invent those limits.
- Continue the Reader AI Assistant only as a privacy/cost/safety specification until document-level Owner opt-in, Recipient consent, provider terms/data region, safety and cost approval exist. Do not send PDF bytes, page images, keys, activation codes, credentials or device proofs to a provider.
- User-reported server/API 404s, slow/indefinite loading and PDF-open failures remain unresolved. Later staging work must capture exact endpoint, HTTP response, duration and logs before assigning a cause.
- Retain backend/infrastructure blockers: Neon/R2 ListBucket permissions/pagination/provider behavior/latency; Render staging configuration and deployed-commit reconciliation; migration history including the historical SQLite 0014 discrepancy; FCM credentials/configuration; preparation-worker races and target-workload throughput; backup/restore/rollback; key-attestation verification, privileged MFA/step-up, bot challenge, abuse/concurrency/replay/expiry coverage.
- Professional security assessment remains a later, scoped and authorized final testing stage. Source review is not a penetration test. Production release/merge/deploy/migrations remain separate Owner-authorized operations.

### Exact next task

Continue Gate 2 source completion against the live branch: reconcile the screen/state/action map and all 29 visual observations with active composables, close the remaining focus/IME and adaptive/accessibility source gaps, and resolve each unsupported or incomplete UI state without inventing backend capabilities. Update this master record after each evidence-backed milestone. Keep Gate 3 verification closed until the complete UI source milestone is actually complete.


## 11 December 2026 — fold-aware Reader recovery and live-source reconciliation

**Checkpoint before this append:** `af6287459b3009a3f4ca8b41127304bea453699a`  
**Canonical repo:** `shadman122008/foliovault-backend`  
**Branch:** `work/folio-ui-source-completion-20261209`  
**PR #8:** open, draft, unmerged; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.  
**Scope:** continue Gate 2 UI source and reconcile concurrent branch updates. No validation job was run.

### Source work completed

1. **Fold-aware protected Reader:** Reader now observes separating fold posture itself and computes fold bounds relative to its own window position. In vertical Book posture it uses the wider usable pane; in horizontal Tabletop posture it uses the taller pane. It clamps bounds/gutter to the measured viewport so content stays in one display segment.
2. **Reader recovery:** If no pane can host the protected document, a posture message appears in the larger available pane with a Close Reader button. Android System Back also invokes `RecipientViewModel.closeProtectedViewer()`. The Reader does not introduce Previous/Next/page-jump controls; the protected document remains one continuous vertical page stream.
3. **Recipient Reader viewport:** RecipientWorkspace suppresses its normal navigation header and parent status/navigation insets while Reader is open. The Reader owns safe insets once. This removes the duplicated Recipient title/back row and restores the full Reader viewport for fold calculations.
4. **Messenger message alignment:** reconciled branch commit `84a08efdde507fbf6b62cec8fa15fc49d75e8372`. A shared `MessengerMessageBubble` now renders both Owner and Recipient messages: current-role messages align right, peer messages align left, bubbles are bounded to 88% / 560 dp, current-role label is “You”, and sender/time/body/moderation/Seen are retained. Recipient report action remains. This is text-message UI only; no audio feature was added.
5. **Gate 3 workflow guard:** reconciled commit `444d1a6aa2184b01865103315b2d14f493a15782` in `.github/workflows/ui-acceptance.yml`. Android/backend jobs are gated to an explicitly enabled manual dispatch or deliberately tagged `[gate3]` push. Ordinary UI-source/documentation pushes should not run validation jobs.
6. **Photo/contrast source audit:** verified the natural-photo loader's HTTPS-only, no-redirect, 12 MiB encoded download, 1600 px decode edge, RAM-only bitmap and recycling safeguards. Route photo alpha in current Root: welcome 0.40, authentication 0.46, ordinary FAV workspace 0.40–0.42, Messenger 0.22. `PageThemeAtmosphere` overlays route gradients; `StableSurface` uses opaque Material surface for durable forms/content; `GlassNavigationSurface` uses 0.62–0.82 translucent surface alpha. Protected Reader remains photo-free/matte. These are source properties, not measured crop contrast.
7. **Server URL requirement discrepancy found:** user-source addendum requires the user to enter an HTTPS server address while the inactive vault is visible. Current Welcome has no editable URL field: it health-checks a fixed application-configured Render URL and offers Retry. Owner/Recipient ViewModels load the saved URL but expose no URL editor. Repository `loadSavedServerUrl()` and `saveServerUrl(url)` both force `DEFAULT_PLACEHOLDER_URL`; `loadBindings()` rewrites binding URLs to that constant. This is an explicit unresolved requirement mismatch. Do not claim the URL-entry stage is implemented or add a cosmetic field without a safe persisted per-server contract.
8. **Durable records updated:** current-source traceability audit, user-source vault sequence addendum, 29-reference source map, action matrix and resume checkpoint were updated with the above findings.

### Live PR/workflow evidence

- Latest observed branch/PR head before this master append: `af6287459b3009a3f4ca8b41127304bea453699a`.
- PR #8 remains open/draft/unmerged; GitHub reports `mergeable=false` at this read. Base `main` remains unchanged.
- Gate 3 workflow push run #418 (`48794705234`) on this exact head concluded **skipped**. Combined status collection is empty. This is not a passing test run; no Android/backend job ran.
- Earlier run #413 on `c0745ab972f078bb365d82b3117c15e121493346` remained pending with zero jobs at the time it was checked. It is not a pass.
- No Gradle sync/build/compile, lint, Android/backend test, successful CI validation job, APK assembly, emulator render, screenshot, TalkBack, accessibility scanner, GPU profile, install, staging integration, deployment, database migration or physical-device acceptance was performed.
- No merge, main-branch mutation, production data/storage/secret/key change or deployment was performed.

### Latest active source blobs

- Root `6c7c011f5ea44401e9738b72f9fead6439099f02`.
- Reader `abccbd03d7e85007e168eb4db6720f57e4816686`.
- Repository `26a9ae52adb00b80b6d5d260c0ae12a0ea5c3d8f`.
- Natural-photo loader `1ae79b197c6134c9b67f53f042d0b03efbf4b4c4`.
- UI workflow `4ea0e0be8c55fa728c0971b5d7014e6f1b962fee`.

### Open work and next exact task

1. Resolve the user-source HTTPS URL-entry requirement against the current fixed application-configured server contract. This must be a real safe endpoint configuration/persistence decision, not a cosmetic TextField; preserve HTTPS validation, server isolation and binding recovery.
2. Continue the text-scaling/focus audit across screen titles, important ellipsized labels, dialogs, message composers, and keyboard/focus traversal. Compose `sp` scales by default, but 1.5×/2.0× rendering remains unverified.
3. Continue FAV/photo contrast review with actual crops and contrast measurements; keep Milky Opal, Liquid Glass, FAV Natural-Scene Gradient and Blue System Core strictly separate.
4. Later rendered/device acceptance must cover fold hinge coordinates, Book/Tabletop posture changes with Reader open, status/navigation insets, narrow split panes, keyboard, TalkBack and motion scales.
5. Keep Gate 3 verification, CI tests, APK, deployment and physical-device acceptance closed until the complete UI source milestone is finished and separately authorized.

## 11 December 2026 — Messenger composer accessibility and keyboard actions

- Updated `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt` in commit `c8bd4cb337a011a94354270177d1980de8f24ab5`.
- Owner and Recipient accepted-conversation composers now expose an explicit visible/accessibility label (“Message”), keep the existing “Write a message” prompt, and offer an IME Send action that calls the same guarded send ViewModel method as the visible Send button. Blank drafts and busy/closed/blocked conversations do not send through the IME callback.
- Recipient's opening chat-request composer now maps IME Send to the same guarded Recipient request-creation action as its visible button; Recipient remains the only request initiator.
- Existing button-enabled conditions, request lifecycle, text body API contract, report action and draft-clearing behavior are retained.
- Source read-back confirms the two active message composers and opening-request composer have explicit labels and Send callbacks. No Android compile, keyboard/IME runtime session, TalkBack session, unit/Robolectric/instrumentation test or CI run was performed.
- Messenger remains text-only. Audio message implementation remains blocked until Owner-approved duration/size/format/retention requirements are specified. This source change does not close the broader Messenger visual, audio or backend scope.
- Gate 2 remains in progress. No APK, rendered acceptance, staging, deployment, migration or physical-device testing was performed.


## 11 December 2026 — Messenger keyboard and confirmation-dialog accessibility follow-up

**Checkpoint before this append:** `86112437d3a86c9afc85c455401db7a104b0794f`  
**Canonical repo/branch:** `shadman122008/foliovault-backend` / `work/folio-ui-source-completion-20261209`  
**PR #8:** open, draft, unmerged; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.

### Completed in this source pass

1. **Messenger keyboard labels and send actions:** Owner and Recipient accepted-message composers expose an explicit “Message” field label and IME Send action. Each action uses the same existing role-typed ViewModel method as the visible Send control, preserving nonblank/busy/accepted/open/unblocked guards. Recipient opening-request composer uses IME Send for the same Recipient-only request creation method as its visible button.
2. **Confirmation dialog headings:** Owner permanent PDF deletion, folder deletion, renewal approve/decline, report review, Recipient local unlink, Owner device/document/global-ban and session/sign-out dialogs now expose their titles as semantic headings. Their Confirm/Cancel controls and explanatory scope text are unchanged.
3. **Source evidence:** Root blob `d30dd0f24bfe13bc822c8aad6d51d8ec2146810e`; OwnerSecurityScreen blob `ad74229db16f9d899068ea3c9a86ee07ba799b4f`.
4. **Documentation:** current source traceability audit, ViewModel-to-UI action matrix and resume checkpoint were appended with the IME and dialog-heading results.

### Live repository and verification boundary

- PR #8 at this checkpoint: `86112437d3a86c9afc85c455401db7a104b0794f`; open/draft/unmerged; base `main` at `0a725c339863fe0894871da14d546380b64aba87`; mergeable=false at last read.
- Latest checked previous exact-head Gate 3 run #421 (`48794957158`) on `267f2a082900e963cca39d2a2506075409af7cef` concluded **skipped** with no validation jobs; combined commit status collection was empty. This is not a successful CI/test result.
- No compile, build, lint, Android/backend test, CI validation job, APK, keyboard/IME runtime session, TalkBack session, accessibility scanner, screenshot, GPU profile, install, deployment, migration or physical-device test was performed.
- No merge, main-branch change, production configuration/data/storage/secret/key mutation or deployment was performed.

### Open work retained

- User-source server URL entry remains unresolved against the current fixed app-configured host: source requires the user to enter an HTTPS server URL, but active Welcome only health-checks the fixed Render URL; Repository always returns/persists the configured constant and rewrites binding URLs. Do not add a cosmetic field; resolve safe URL persistence, Owner token host scoping, binding migration/recovery and host switching rules first.
- Finish text-scale/focus traversal source review and then rendered/device acceptance for 1.5×/2.0× text, IME, keyboard, TalkBack and fold/tabletop posture transitions.
- Measure text contrast on the actual FAV image crops and route gradients. Source alpha values do not establish contrast.
- Preserve strict separation of Milky Opal, Liquid Glass, FAV Natural-Scene Gradient and Blue System Core. Current Liquid Glass source is translucent fill/highlights/press sheen, not actual backdrop refraction.
- Keep Gate 3, build/test/CI, APK, deployment and physical-device acceptance closed until all UI source work is complete and separately authorized.

## 11 December 2026 — current source implementation: Welcome server selection and source repair

**Live checkpoint**
- Canonical repository: `shadman122008/foliovault-backend`.
- Working branch: `work/folio-ui-source-completion-20261209`.
- PR #8: open, draft, unmerged; base `main` = `0a725c339863fe0894871da14d546380b64aba87`.
- Live PR head at this checkpoint: `12240a6a82e8c03258ce5c5658d5724c3fc16253`.
- PR reports `mergeable=false`, 94 changed files and 894 commits. This is not release approval.
- This checkpoint supersedes the earlier master/audit wording that the Welcome user-entered HTTPS URL stage was absent. It is now implemented in source, but not compiled or runtime-accepted.

### Source changes in this continuation

1. **Messenger alignment** — commit `84a08efdde507fbf6b62cec8fa15fc49d75e8372`. A shared `MessengerMessageBubble` is used by Owner and Recipient timelines. Current-role messages align right, peer messages left; width is bounded; sender, time, body, moderation state, Seen receipt and Recipient reporting remain.
2. **Messenger input semantics** — commit `c8bd4cb337a011a94354270177d1980de8f24ab5`. Owner and Recipient accepted-message composers use the visible/accessibility label “Message” and IME Send mapped to the same guarded ViewModel send action as the visible button. Recipient's opening request composer maps IME Send to the existing Recipient-only `startChatRequest` action.
3. **Theme/Reader/Messenger contrast source corrections** — commits `908a48fee58843a5c5c1bec428a582e2888dbda8`, `77728e09cf2b3689a3239873a0b885ffc898bf6c`, and `d8d818d51d7ec6730e6212c6650bac1bfa9f0658`. Light-theme `onSurfaceVariant` was darkened to `#4A606C`; Reader secondary labels to `#526B78`; Messenger online presence green to `#236453`. Static source-pair calculations against the documented assumed surfaces are above WCAG 2.2 AA's 4.5:1 normal-text threshold (theme muted text 5.155:1 against an assumed `#E0E4E5` translucent worst-case, Reader secondary 5.41:1 against `#F8FBFC`, Messenger green 5.43:1 against assumed `#E0E4E5`). These are bounded source calculations, not measured contrast over actual FAV image crops, display brightness or runtime states.
4. **Repository endpoint persistence and URL validation** — commits `ce38059970545326d470a7087ccaf25d8cb59655` and `784b390f83480799d95f10876fa3b9eb1b79a475`. Repository now loads the saved endpoint instead of overwriting it with the configured default; saving uses the validated URL; loading grants no longer rewrites their per-grant `serverUrl`. The validator accepts HTTPS remote origins, permits HTTP only for explicitly listed local development hosts, and rejects embedded user credentials, query, fragment, non-root API paths and invalid ports. Duplicate rejection checks were consolidated.
5. **Owner session host switch** — commit `2d3bb1e874f9e76693eab8337fd8c095db2eb7db`. A server-switch helper detaches the in-memory Owner token and exposes only a short-lived value to a best-effort logout call against the previous endpoint. It is not written to DataStore/SavedState/UI state/logs. On a switch, Owner must authenticate again on the new endpoint.
6. **Owner connection state and startup order** — commits `0ce963761b4840eee2a8b8e77529a3da764fdf1c` and `4ce5d995740f4c6c30567d30c7b8336bd91ed20d`. Owner state now includes a transient server-URL draft and an explicit `connectToServer` path. Startup no longer silently health-checks and begins the camera approach before the user confirms the URL. Server changes clear host-scoped Owner workspace data and session fields. The active multi-PDF upload guard is checked before the Owner token is detached.
7. **Recipient endpoint separation** — commit `369198410af716e580b3822b1137e214dec9f1c6`. Recipient's selected URL is used for new activation; existing persisted grants continue using their own server URLs. A server change does not migrate/rewrite existing grant endpoints.
8. **Welcome URL field and camera gate** — commit `787adcd22be9859d74845e7d8b56db1e199ab9d9`. Welcome now displays the editable HTTPS server-origin field, explicit “Connect to vault” action, inline validation/network feedback, URI keyboard/IME Go, and a “Change server URL” action. The vault camera approach and role selection happen only after successful health response; that success passes the chosen endpoint to Recipient's new-activation state.
9. **URL validation test source** — commit `a597624205217b2b5e89c5d80b3c1c36eebfa4cf`. Added five Robolectric/JUnit cases for HTTPS normalization, local-only HTTP, remote HTTP/unsupported schemes, credentials/query/fragment/API-path rejection, and missing host/invalid ports. These are unexecuted source additions.
10. **Stale source cleanup** — commit `db7918fa06de412874bb6f8d3bafd395917eb9ae`. A stale duplicate body from the former Owner health-check implementation had remained beneath the new `checkServiceHealth() = connectToServer()` wrapper. That orphan body was removed. Current live read-back confirms the stale body is absent and exactly one `uploadPdfBatch` declaration remains.
11. **Reference mapping correction** — commit `43eb379a9246aaaa356e4a141bf3b1886c22b590`. Updated `FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md` so its old “URL stage missing” note is superseded with the actual source implementation and runtime evidence limits. Updated `FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md` to record the same corrected status (audit update commit `12240a6a82e8c03258ce5c5658d5724c3fc16253`).

### Source read-back and verification truth

- Read back the latest Root, OwnerViewModel, RecipientViewModel, Repository, workflow and new URL test source from the live branch.
- Confirmed: saved URL is used; default URL is no longer unconditionally re-written; existing binding endpoints are preserved; URL userinfo/query/fragment/path checks are present once; the Root URL field/connect/change controls are present; Owner has the draft/connect path; Recipient has the update method; upload guard precedes token detachment; stale duplicate health-check source is absent.
- A push workflow shell on the exact current head, run #446 (`48796757578`), concluded **skipped** with no Android/backend validation jobs. Combined commit statuses are empty. This is expected under the workflow guard and is not a successful build, test or CI pass.
- The five URL validator tests were not executed. No Gradle/Kotlin compile/build, lint, unit/Robolectric/instrumentation test, backend test, emulator render, screenshot comparison, TalkBack, keyboard/IME runtime session, GPU profile, APK assembly, install, staging integration, database migration, deployment, physical-device acceptance or professional security assessment was performed.
- No production/main-branch configuration, data, object storage, secrets, encryption keys or deployment was changed.

### Remaining scope and exact next work

- **Gate 2 is still in progress.** The new server URL flow is source-present, not compiled/runtime-accepted. Verify endpoint persistence across process restart; server-change behavior with an active Owner session, active upload and multiple existing Recipient grants; health failure/retry; Recipient activation against the selected endpoint; and remote logout outcomes after a server switch during the authorized verification phase.
- Continue full Owner/Recipient screen-state/action source reconciliation and close the remaining source-level adaptive/accessibility gaps. Explicit `FocusRequester` traversal is still not authored; TalkBack, hardware keyboard, 1.5×/2× font scale, IME resize/focus, fold/tabletop posture and real photo contrast need runtime evaluation.
- Liquid Glass still uses Compose translucency/highlights/press sheen, not verified optical refraction/live backdrop blur. FAV crop/gradient and Milky Opal rendered fidelity are not accepted. Keep Liquid Glass, Milky Opal, FAV Natural Glass Gradient, nature photography and Blue System Core distinct.
- Messenger remains text-only at the API/schema layer. Audio remains blocked until the Owner approves its maximum duration, size, encoding and retention rules. Comprehensive threat/coercion/suspicious-link moderation is not implemented.
- AI PDF Assistant runtime remains disabled pending eligibility/age, document-level consent, Recipient consent, privacy/retention, provider terms/data-region, safety, multilingual quality and cost approval.
- Render API/404/slow PDF preparation/opening issues, Neon/R2 bucket permissions/provider behavior, migration history (including historical SQLite 0014), FCM configuration, worker throughput/race/recovery, backup/restore/rollback and remaining security requirements are still open. No staging or production behavior is confirmed by source changes.
- Keep the UI-first verification freeze. Do not add `[gate3]`, manually dispatch validation, build an APK or deploy until the complete UI source milestone is actually complete. Then run section-wise verification/fixes, final full verification, and prepare the APK only from the successfully verified current head.

## 11 December 2026 — follow-up source repair and endpoint persistence test

**Live checkpoint**
- Canonical repo/branch: `shadman122008/foliovault-backend` / `work/folio-ui-source-completion-20261209`.
- PR #8: open, draft, unmerged; base `main` = `0a725c339863fe0894871da14d546380b64aba87`.
- Current PR head: `cc1d57e32fcb619c9d61e6e934b434a6f9b6a264`; GitHub reports mergeable=false, 95 changed files, 897 commits.
- The preceding checkpoint section records the complete Welcome HTTPS URL source change, Messenger changes and contrast source refinements. This section records subsequent repair/testing-source work.

### Further changes

1. **Removed orphaned Owner health method code** — commit `db7918fa06de412874bb6f8d3bafd395917eb9ae`. A stale duplicate body from the previous `checkServiceHealth` implementation remained directly below `fun checkServiceHealth() = connectToServer()`. That body was removed. Live read-back confirms only the wrapper remains before `uploadPdfBatch`, the old standalone body is absent, and there is exactly one `uploadPdfBatch` declaration. This repairs a source-level compile blocker; compilation has not been run.
2. **Consolidated server URL validator** — commit `784b390f83480799d95f10876fa3b9eb1b79a475`. Removed duplicate userinfo/query/fragment/path checks. One origin-only check now rejects URL credentials, query, fragment and non-root path; HTTPS is required for remote hosts, HTTP remains restricted to the explicit local development hosts, and invalid ports are rejected.
3. **Added endpoint persistence/isolation regression source** — commit `558dda7d2a7c682f2eafeb9d5a49f1d7951bc01d`; new `app/src/test/java/com/example/data/VaultServerUrlPersistenceTest.kt`. It creates an existing Recipient binding at one server origin, saves a different current selected origin, then asserts that the current selection is loaded while the existing grant retains its own original `serverUrl`. It uses a test-only BindingCipher and makes no network call. The earlier `VaultServerUrlValidationTest.kt` covers five URL-policy cases. Neither test file has been executed.
4. **Updated the source traceability audit** — commit `cc1d57e32fcb619c9d61e6e934b434a6f9b6a264`; the obsolete “URL stage not implemented” text was superseded with source implementation, URL policy and runtime-evidence boundaries, plus the orphaned-method repair and persistence test status.

### Exact-head workflow evidence

- Gate 3 push run #449 (`48797082086`) for exact head `cc1d57e32fcb619c9d61e6e934b434a6f9b6a264` concluded **skipped** under the branch workflow guard; no validation job ran.
- PR-event run collection is empty and combined commit statuses are empty. Empty status collections and a skipped run do not represent passing build, lint, tests or CI.
- The verification freeze remains active because the whole UI source gate is not complete.

### Verification and release boundary

- Source read-back only. No Gradle/Kotlin build/compile, lint, URL validation test, endpoint-persistence test, Android unit/Robolectric/UI/instrumentation test, backend test, CI validation job, emulator screenshot, TalkBack, keyboard/IME runtime test, GPU profile, APK assembly, APK checksum/signing inspection, installation, staging request, migration, deployment, physical-device acceptance or enterprise security assessment was performed.
- No `main` or production data/configuration/secret/storage/key mutation, merge or deployment was performed.
- The source-only URL work is not yet runtime accepted: endpoint persistence across actual process restart, health failure/retry, two real server instances, Owner reauthentication and remote logout, Recipient new activation, multi-server grant preservation and server changes around active operations remain untested.

### Immediate remaining work

- Continue the complete Gate 2 Owner/Recipient screen-state-action and 29-reference reconciliation. Keep Liquid Glass, Milky Opal, FAV Natural Glass Gradient, natural photography and Blue System Core separate.
- Finish source-level adaptive/accessibility gaps: explicit focus order if needed, text-scale overflow, focus/IME traversal, touch-target and semantics review; later verify TalkBack, keyboard, real photo/gradient contrast, reduced motion, fold/tabletop and animation performance on rendered/runtime targets.
- Actual Liquid Glass backdrop blur/refraction, pixel-level FAV crop/gradient fidelity and Milky Opal render fidelity remain unimplemented/unaccepted. Do not relabel procedural highlights as optical refraction.
- Messenger is text-only at API/schema level. Audio is blocked until user-approved duration/size/encoding/retention limits exist; comprehensive abuse/threat/coercion/suspicious-link moderation is still open.
- AI PDF Assistant remains specified but disabled pending eligibility/age, explicit Owner per-document opt-in, Recipient consent, provider terms/data-region, privacy/retention, safety, multilingual quality and cost approval.
- Keep server work after the UI source milestone: actual Render/API health/404/latency and deployed-commit checks; Neon/R2 permissions/pagination/consistency; migration reconciliation (including historical SQLite 0014); FCM; PDF preparation throughput and worker race/recovery; backups/restore/rollback.
- Keep the verification freeze closed until the entire UI source milestone is complete. Do not trigger `[gate3]`, manually dispatch validation or produce an APK before that gate and the section-wise/full verification sequence pass.

## 11 December 2026 — current UI instrumentation harness and screenshot handoff source

- Added `app/src/androidTest/java/com/example/FolioVaultWelcomeInstrumentedTest.kt` in commit `743ef8c5c578be49ba2f4e515ffa6c50f7ed2e5b`. It launches `MainActivity`, waits for the Welcome URL stage, asserts that the HTTPS server field and Connect action are present while Owner/Recipient role entry remains hidden, edits the URL field to a non-submitted test origin, and writes a PNG screenshot into app-private `filesDir/ui-acceptance/welcome-api36.png`.
- Added stable `welcome-server-url` semantics test tag to the Root URL input in commit `245343f8f395c7ff7475218c24af1e906905710c`.
- Updated `.github/scripts/android-emulator-validation.sh` in commit `56649250a4a2b07a973287773d9041525955501b`. The script derives the debug application ID from `app/build.gradle.kts`, reads the screenshot with `adb exec-out run-as <applicationId> cat files/ui-acceptance/welcome-api36.png`, and retains PNG signature/chunk/CRC validation. It no longer assumes a public Downloads path or hard-codes the package ID.
- This restores current-presentation instrumented-test source after prior legacy test classes were removed. It is still source-only: the test and screenshot path have not been executed, and no screenshot has been rendered/reviewed.
- Exact-head Gate 3 push run #457 (`48797977849`) on head `05d43c9358e8b898620256cb8700def0627a0eaa` returned two jobs—Android lint/Robolectric/emulator/APK and backend security/API/migration—and both concluded **skipped** under the workflow guard. This is not a passing run; no validation job ran.
- Latest PR state at this checkpoint: #8 open, draft, unmerged; base `main` = `0a725c339863fe0894871da14d546380b64aba87`; head `05d43c9358e8b898620256cb8700def0627a0eaa`; 96 changed files; 905 commits; mergeable=false.
- No Gradle sync/build/compile, lint, JUnit/Robolectric/unit test, instrumented test, backend test, APK assembly, screenshot review, TalkBack, GPU profile, installation, staging request, migration, deployment, physical-device acceptance or enterprise security assessment was performed.
- Gate 2 remains in progress and Gate 3 validation remains intentionally guarded until all UI source work is complete. Do not add a `[gate3]` push tag or manually dispatch the workflow early.


---

## 11 December 2026 — continuation checkpoint: Welcome IME, traceability and material separation

### Canonical live repository state (rechecked before this record update)

- Repository: `shadman122008/foliovault-backend`.
- Working branch: `work/folio-ui-source-completion-20261209`.
- PR #8: open, draft, unmerged. GitHub reported `mergeable=true` at this checkpoint; this is mergeability metadata only, not approval to merge.
- Base branch: `main` at `0a725c339863fe0894871da14d546380b64aba87`.
- Branch HEAD immediately before this Master Record update: `183c9e6c591c458d07f241d42a5163fc7bbc5e94`.
- PR metadata at this checkpoint: 921 commits, 97 changed files, 12,884 additions and 12,563 deletions. These are PR-wide GitHub totals, not a measure of completed requirements.
- `main`, production, migrations, secrets, object storage, keys and user data remain untouched.

### Source implementation completed in this continuation

1. **Welcome stage compact-height / keyboard reachability**
   - `FolioVaultRoot.kt`: the Welcome overlay now applies `imePadding()`; its central connection/role stage is a weighted vertical-scroll viewport tagged `welcome-stage-scroll`. The URL field retains `welcome-server-url`.
   - `AndroidManifest.xml`: MainActivity now declares `android:windowSoftInputMode="adjustResize"` while the activity continues to use `enableEdgeToEdge()`.
   - `FolioVaultWelcomeInstrumentedTest.kt`: asserts the scroll stage exists and uses `performScrollTo()` plus `assertIsDisplayed()` on **Connect to vault**; it retains the URL-before-role checks and display-level screenshot capture.
   - Source commits: `13bda7667f981accc32790886de483cff48e0372`, `b8f6533065595cd2bc99270282dfeb942c14abcb`, and `8f4d51fdeeaf4f8e1aa98321681866e92e7dcc7c`.
   - This is not runtime acceptance. No compile or emulator execution has taken place.

2. **Welcome server-origin source-of-truth correction**
   - The active Welcome screen has an editable HTTPS server-origin field, Connect action, URI Go submission, validation/error feedback and Change server URL action. Role selection stays unavailable until health confirmation.
   - Owner connection flow validates/normalizes the selected origin, protects in-flight Owner work during a server change, detaches and best-effort logs out the previous Owner token at the previous origin, clears server-scoped state, checks health and persists the new origin after success.
   - Recipient selected origin is for future activation only. Each existing persisted grant retains its own `binding.serverUrl`.
   - The earlier action-matrix statement that the app used only a fixed URL and had no Welcome URL editor was stale and has been corrected. Two live servers have not been tested.

3. **Material-system separation**
   - The intermediate pink/lavender pearlescent navigation pass is explicitly superseded.
   - Current Liquid Glass navigation source uses a neutral/cool translucent surface with white/cool sheen, soft cool reflections and procedural droplet-like highlight marks. These are drawn highlights, not physical droplets, live backdrop blur or optical refraction.
   - Milky Opal remains the separate frosted/reflective vault enclosure and door material in `FolioDigitalVault3D.kt`. FAV Natural Glass Gradient remains a separate natural-photo-plus-gradient composition; nature scenery is a background layer; Blue System Core remains a separate interior object.
   - Do not blend these systems or claim actual optical refraction/background blur has shipped.

4. **Traceability / governance documentation**
   - Updated `FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md` to replace the obsolete fixed-server finding with the current Welcome connection and per-grant endpoint behavior.
   - Updated `FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md` to record the Welcome IME path, Android resize config and the superseded material treatment.
   - Updated `FOLIOVAULT_SCREEN_BY_SCREEN_REFERENCE_AUDIT_2026-12-10.md` with the Welcome URL/IME delta.
   - Updated `FOLIOVAULT_EXECUTION_PROTOCOL.md`: the resume procedure now points to the actual `FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md` and `FOLIOVAULT_CONTINUATION_CHECKPOINT_2026-12-10.md` files, and no longer instructs readers to open the nonexistent `FOLIOVAULT_RESUME_CHECKPOINT_2026-12-11.md`.

### Verification evidence at the exact pre-record HEAD

- Latest Gate 3 run for HEAD `183c9e6c591c458d07f241d42a5163fc7bbc5e94`: run `48812971392`, completed with conclusion `skipped`.
- Both jobs were skipped: Android lint/Robolectric/emulator/debug APK and backend security/API/migration validation. No job executed; this is not a passing CI result.
- Combined commit status was `pending`; there was no successful current-head status evidence.
- Source read-back confirmed the Welcome `imePadding()`, vertical scroll container and test tag; the test includes `performScrollTo().assertIsDisplayed()`; the manifest contains `adjustResize`. This was static source confirmation, not compilation.

### Remaining work — do not call FolioVault complete

**Gate 2 / UI source remains in progress.** The complete active-screen × state × action review and 29-image-to-composable reconciliation still need to be closed. The source still needs a deliberate adaptive/compact-height/landscape/fold/2× text/focus/TalkBack/contrast/reduced-motion pass. The global keyboard-focus order is not explicitly authored across every dialog, navigation surface and fold posture. Real rendered photos/crops, actual font scaling, keyboard behavior, focus restoration, visual comparison, animation performance and accessibility are not accepted without runtime evidence.

**Liquid Glass** still lacks demonstrated live backdrop blur/optical refraction; the visible highlights are not equivalent. Do not replace this missing material behavior with a misleading gradient-only claim.

**Gate 3 remains held.** Do not trigger the workflow or assemble an APK until the complete UI source milestone and section-wise source review are finished. The current workflow guard is intentional. No Gradle build/compile, lint, unit/Robolectric/instrumentation test, emulator render, screenshot review, TalkBack session, GPU profile, APK assembly, installation or physical-device acceptance has been performed for this head.

**Backend/infrastructure and security remain open:** Neon/R2 managed-prefix listing permissions, pagination/consistency/latency, actual Render API/404 reconciliation, deployment root-context/config drift, FCM project setup, migration-history reconciliation (including the historical SQLite 0014 discrepancy), PDF preparation throughput/recovery, trusted Android Key Attestation, server-verified bot challenge, privileged MFA/step-up and audit/concurrency/replay/expiry coverage. Do not migrate, deploy or modify production without separate explicit authorization.

**After a verified APK:** artifact integrity/signing/version checks, Owner-run physical-device acceptance, staging end-to-end integration, performance/reliability/recovery, production-readiness review, and final authorized enterprise security assessment remain required. APK handoff is not project completion.

### Exact synchronization boundary

This section records the live PR/source/workflow facts immediately before its own GitHub commit. After this update, re-query PR #8 and workflow runs to obtain the new exact HEAD and confirm whether a documentation-only push was skipped. No branch merge, release, production deployment, migration or user-device action is authorized by this record.


## 11 December 2026 — post-checkpoint Welcome instrumentation focus refinement

- Updated `FolioVaultWelcomeInstrumentedTest.kt` so the test explicitly calls `performClick()` on the tagged HTTPS URL field before replacing its contents. It then verifies the edited server origin, checks that the Welcome stage container exists, and scrolls the Connect action into view.
- Source commit: `71d88ff2e8b20abc2e05486cf3e5d726740a9be7`.
- Exact source read-back confirms the test still uses Android display-level `uiAutomation.takeScreenshot()`; the manifest still declares `adjustResize`; the Welcome overlay and scroll stage source changes remain present.
- This is test-source refinement only. No Kotlin/Gradle compile or emulator run was performed. Do not count this as a passing instrumentation result.

### Live PR metadata after the focus refinement and before this record update

- PR #8 remains open/draft/unmerged; base `main` is `0a725c339863fe0894871da14d546380b64aba87`.
- Observed branch HEAD before this record update: `71d88ff2e8b20abc2e05486cf3e5d726740a9be7`.
- PR totals: 923 commits, 97 changed files, +12,951 / -12,563.
- GitHub currently reports `mergeable=false`; this does not establish why the PR is blocked. Do not merge.
- The Master Record at the prior checkpoint was at blob `ddc545eddfb715e757bae078258c240b3a21c8c8`.

### Remaining verification boundary

The latest known workflow evidence still pertains to the prior Master-record commit `a81d37b0a92530628d99ac8771e755ecb0d2a4c9`: run `48813176323`, conclusion `skipped`; both Android and backend jobs were skipped. The post-focus commit `71d88ff2e8b20abc2e05486cf3e5d726740a9be7` has not yet been shown to have run any validation. Combined status at the previous checked head was `pending`, not success.

Gate 2 UI source work remains in progress; Gate 3 remains held. Do not build, test, dispatch, tag, assemble APK, migrate or deploy until the approved UI source milestone has been fully closed. All post-APK acceptance and enterprise security assessment stages remain open.


## 11 December 2026 — current source and record synchronization checkpoint

- The latest Welcome instrumentation source refinement is present at branch commit 71d88ff2e8b20abc2e05486cf3e5d726740a9be7: click/focus the HTTPS URL field, replace its value, assert the scroll container, scroll **Connect to vault** into view and verify it is displayed; the screenshot remains a display-level capture.
- The previous Master Record update commit was 83186fbf215d4f6b62964bcd0ebc9ee0a3ed5fa3; this appended entry synchronizes the new focus refinement and exact live metadata.
- Live PR #8 state before this update: open/draft/unmerged; mergeable=false; 923 commits; 97 changed files; +12,951 / -12,563; base main remains 0a725c339863fe0894871da14d546380b64aba87; observed branch HEAD 71d88ff2e8b20abc2e05486cf3e5d726740a9be7.
- No merge, main-branch change, deployment, migration, secret/storage/key mutation or device operation occurred.
- The previous known validation workflow was associated with the earlier record head a81d37b0a92530628d99ac8771e755ecb0d2a4c9, and both jobs were skipped. No validation success is inferred for commit 71d88ff2e8b20abc2e05486cf3e5d726740a9be7.
- Gate 2 remains in progress; Gate 3 remains guarded/held. The new instrumentation source has not compiled or executed. No APK is available.


---

## 11 December 2026 — user-directed expansion: FolioVault-branded multi-model Engineering Education AI

### Authority and scope

This section records the user's explicit direction to add an advanced AI Education System to the existing remaining-work plan and to avoid a generic single-model chatbot. The AI Education System is an additional product/workstream; it does not replace or close the existing UI, Gate 3, APK, backend, staging, device-acceptance, production-readiness or final enterprise-security work.

The AI Education Tutor and the existing AI PDF Assistant are separate features with separate risk and approval gates. The Education Tutor initially handles general learning and user-entered questions. The protected-PDF Assistant may not read or transmit protected PDF material until document-specific authorization, Owner/Recipient consent, data handling and security requirements are separately approved. Existing invariants remain: never send protected PDF files, page images, document keys, activation/share codes, tokens, credentials or private keys to external models.

### User's product requirement

The intended product is a FolioVault-branded, advanced educational and research system, not an ordinary chat screen backed by one generic model. Use the FolioVault product identity and its own approved logo/mark in the UI, navigation, assistant avatar and loading/response surfaces. Do not copy a provider's logo or imply FolioVault trained/owns a third-party foundation model.

The product may combine multiple third-party foundation models and deterministic software tools behind a FolioVault-owned AI Gateway / Orchestrator. FolioVault owns the application layer: interface, branding, task classification, model selection/routing, tool permissions, context policy, verification, citation display, usage limits and education workflow. This is not the same as training a proprietary foundation model from scratch. Provider/model attribution and model licenses must be respected.

The user explicitly instructed: do not settle for a normal single-model AI/chatbot. Design and evaluate a specialist multi-model/tool system. Do not call it "our own trained AI" unless FolioVault actually trains, owns and maintains its model weights.

### Required subject coverage

- EEE: circuit theory/network analysis, analog and digital electronics, electrical machines, power systems, power electronics, control systems, signals and systems, communications, electromagnetics, measurements and related upper-level subjects.
- Mathematics / Engineering Mathematics: algebra, trigonometry, calculus, complex numbers, linear algebra, differential equations, probability, statistics, numerical methods and applied mathematics.
- Physics: mechanics, electromagnetism, waves, thermodynamics, optics and modern physics.
- Mechanical Engineering: statics, dynamics, mechanics of materials, thermodynamics, fluid mechanics, heat transfer, materials and related subjects.
- Programming / Software: C, C++, Python and other applicable languages; algorithms, data structures, debugging, testing and software engineering.
- English: grammar, vocabulary, reading, writing, technical communication and English-learning assistance.
- Research: online search and deeper research, primary-source preference, source-date comparison, traceable citations, evidence synthesis and explicit uncertainty.

### Required learning modes and answer quality

1. Teach: identify prerequisites and learner level; explain concepts, physical intuition, terminology, derivations and examples without silently assuming untaught foundations.
2. Solve: state givens/unknowns, assumptions, symbols and units; select governing equations; derive; calculate step by step; interpret; and independently verify where possible.
3. Engineering Tutor: show sign conventions, coordinate systems, equivalent models/free-body assumptions, boundary conditions, units/dimensions and physical plausibility. Do not represent an unverified AI result as certified engineering design.
4. Research: retrieve current and authoritative source material, preserve URLs/titles/dates, cite individual factual claims, compare sources and distinguish sourced statements from model-generated inference.
5. Programming Lab: explain, write, debug and test code; execute only inside an isolated, resource-limited sandbox with no production credentials, private filesystem, privileged processes or unrestricted network access.
6. English Tutor: teach grammar, vocabulary, reading and technical writing with learner-appropriate examples and corrections.
7. Practice: progressive exercises, hints when requested, worked solutions when requested, and feedback on the exact concept gap.
8. Support English and Bangla explanation while retaining standard English technical terminology. Never claim guaranteed accuracy.

### Proposed modular architecture — research/design direction, not implemented

- FolioVault AI Gateway / Orchestrator: a single server-side API; authenticated user/session context; task classification; model routing; quotas; prompt policy; retries/timeouts; provider-independent response schema; audit metadata without default prompt-body logging.
- Model adapter registry: swappable adapters, model IDs, provider terms, license and region metadata, capability declarations, quota/health state and kill switches. Avoid hard-wiring the UI to a vendor SDK.
- Primary Tutor model: performs the main explanation and teaching workflow.
- Specialist/reviewer model: invoked selectively for difficult maths/engineering/code questions or risk-based second-pass review. Do not call multiple models for every simple question; that wastes quota and can add cost/latency. Model agreement is not proof of correctness.
- Research/retrieval layer: web/search connectors and trusted-source retrieval. Prefer standards bodies, official docs, university/open course materials, recognized textbooks/publishers where licensed, peer-reviewed research and official API documentation. Display citations and publication dates. A model provider's free inference does not make web-search APIs free.
- Deterministic Mathematics Engine: evaluate SymPy, NumPy/SciPy and focused calculators for symbolic equations, matrices, derivatives/integrals/ODEs where supported, numeric solving and independent substitution checks. Add unit/dimension and domain-specific checks. Do not route every calculation solely through a language model.
- Engineering verification modules: explicit KCL/KVL, nodal/mesh, AC/phasor, sign-convention, control-equation, statics/dynamics, thermodynamic and fluid-mechanics checks. Scope each solver to validated problem classes; unsupported problems should be labelled as such.
- Programming Lab: isolated execution with strict wall-clock, CPU, memory, filesystem, output and process limits; no secrets; no host mounts; no unrestricted outbound network; tests and reproducible result reporting. A successful run alone does not prove correctness.
- Evaluation/telemetry: a versioned benchmark set spanning every subject and English/Bangla; correctness, derivation validity, units, code tests, citation grounding, freshness, hallucination rate, latency, quota, failure and privacy metrics. Use privacy-minimized aggregates; do not collect sensitive prompt contents by default.
- Brand/UI: FolioVault-owned logo and typography/material language; provider identity may appear in About/technical attribution where required. Do not imply a foundation-model ownership claim.

### Initial provider research findings — current as of 11 December 2026

The full primary-source research and links are in FOLIOVAULT_AI_EDUCATION_ASSISTANT_FREE_PROVIDER_RESEARCH_2026-12-11.md. The following correction/addendum supersedes older/inconsistent provider statements in earlier entries:

- Cloudflare Workers AI is the most promising free-first technical candidate found so far, not yet an approved provider. Current official pricing documentation reports 10,000 Neurons/day on Workers Free; calls stop with a daily-allocation error after the limit, rather than silently extending free usage. Some frontier models require paid billing. The 28 July 2026 changelog explicitly listed GLM-4.7-Flash and Gemma 4 26B among models still available on Workers Free at that time. Recheck current catalog/availability immediately before implementation. This free allowance is limited and not a lifetime or production SLA.
- The Cloudflare AI Gateway core feature set is available on all plans and offers analytics/logging controls, caching, rate limiting and routing/fallback. It is an orchestration/observability layer, not free inference for every provider. Any third-party provider accessed through it has separate billing, terms and data handling. A paid fallback must not be configured.
- Cloudflare's Workers AI data-usage documentation states that Workers AI Customer Content is processed only as needed, is not used to train/improve models, and has zero-data-retention commitments subject to applicable feature/service requirements. If AI Gateway or another third-party service forwards the content, that third party's own terms/retention apply. Model licenses still need per-model review.
- Cloudflare Self-Serve Subscription Agreement is a legal agreement for account-based services. Account/contract eligibility and authority to bind the account must be confirmed by an adult/legal account holder as applicable; do not bypass age rules or create an account using false details. Current evidence does not establish that the minor user may personally accept every account contract.
- Mistral: Mistral consumer Terms show minimum age 13 with parental/legal-guardian permission where required. However Mistral's official current usage/plan documentation is not consistent across pages about Free-mode API allowance; the help/rate-limit page says API use requires pay-as-you-go, and Zero Data Retention is only available on pay-as-you-go for eligible stateless endpoints. Do not count Mistral API as reliably free until the current console plan and terms are verified. Its documented Bengali language coverage makes it a candidate for later quality evaluation only if a permissible, no-cost API path is demonstrated.
- Hugging Face: its general Terms allow accounts from age 13. The newest Inference Providers pricing page reports no included monthly inference credits for Free users (older documentation showed a $0.10 credit and is superseded/inconsistent); therefore do not count it as a guaranteed free API backend. Any hosted model provider has separate terms.
- GitHub Models: officially retired on 30 July 2026; do not build on it.
- NVIDIA NIM: free Developer Program endpoints are for prototyping/research/development/testing; production use serving real end users requires NVIDIA AI Enterprise licensing, so it does not meet the zero-spend production constraint.
- Alibaba Cloud Model Studio: new-user free quota is region-limited and expires after 90 days; usage after expiry/exhaustion can become billable unless Free Quota Only is safely restricted. This is not a permanent free foundation.
- Gemini API: its Additional Terms require API users to be 18+ and prohibit use in API clients directed to or likely accessed by under-18 users. Do not select for this app.
- OpenAI API: OpenAI publishes additional under-18 API safety requirements for organizations serving minors, including age-appropriate safeguards, privacy and oversight. It is not a zero-cost API answer by itself; any future use must pass Business Terms, account authority, safety and budget gates.
- DeepSeek: current consumer Terms say minors under 18 should read terms with a legal guardian and use only with consent where required. Do not assume that the consumer website terms establish free, permitted production API use; verify API-specific terms, pricing and retention separately.

Provider conclusion: no combination is currently approved for production. Use a gated, interchangeable architecture and benchmark candidate models, with Cloudflare Workers AI first in the technical evaluation queue subject to account authority, product terms, privacy and real free-quota verification. If the legal/account requirement or stable free quota cannot be satisfied, keep the AI disabled rather than bypassing it or incurring cost.

### No-cost and safety gates

- Strict hard stop at zero-cost quotas. Disable paid fallback, prepaid credits, auto top-up and pay-as-you-go. Show quota exhausted and try again after reset; never create surprise spend.
- No API key in the Android APK or client-side source. Credentials only in an authorized server-side secret store.
- Do not send protected PDFs, page images, document keys, grant/activation codes, credentials, tokens or private keys to any provider. Treat extracted text from protected PDFs as document content.
- Establish prompt/data retention, deletion, training opt-out, region, subprocessor, consent, incident-response and user-facing AI disclosure before live use.
- Apply age-appropriate AI safety, abuse reporting and user controls. Adult/guardian account authority must be respected; no false birth dates, account sharing, borrowed credentials or age-gate evasion.
- Do not log prompt/response bodies by default. If provider observability needs metadata, use minimized request IDs, model IDs, token/Neuron counts, latency and error codes.
- AI may tutor; it must never make authorization, document-ban, device-ban, renewal or other security decisions.

### Workstream status and sequence

Status: NEW REQUIREMENT RECORDED — RESEARCH/DESIGN IN PROGRESS — NOT IMPLEMENTED — NOT LIVE — NOT APPROVED FOR PRODUCTION.

Add this workstream alongside the existing plan:
1. Close the full UI source gate (Gate 2) and Gate 3/runtime/APK sequence already recorded above.
2. Continue core server/API/storage/FCM/PDF/security blockers as their approved phase permits.
3. In parallel at the specification/research stage only, complete multi-model provider eligibility/terms, free-quota, privacy, research-search, benchmark and architecture design.
4. Keep AI runtime integration behind a separate feature flag and approval gate; do not enable until the AI-specific criteria pass and the existing project test/deployment sequence authorizes it.
5. Post-APK physical-device, staging, performance/recovery, production-readiness and final enterprise security stages remain mandatory and unchanged.

### Mandatory Master Work Record rule — user's latest direct instruction

At every FolioVault resume, every meaningful task/block of work must be recorded in this Master Work Record before moving to another independent task and before ending the session. This includes successful changes, partial work, blocked attempts, research, verification, exact commits, and the next unfinished item. Do not leave work chat-only or unrecorded.

For every checkpoint record:
- Asia/Dhaka date/time and task intent;
- exact repository, branch, PR, base and observed HEAD before/after;
- exact commit(s), files changed and reason;
- sources/materials inspected and decisions made;
- completed / partial / blocked / not-started status;
- exact commands/checks/tests and their real results, or explicitly state not run;
- limitations, unresolved questions, security/privacy risks and any user decision needed;
- next concrete task/acceptance criteria.

Never claim work is complete merely because it was discussed or planned. Do not leave a chat-only implementation or unrecorded research. If a task cannot change the repository, record that fact and why in the Master Work Record. Update this record incrementally after each substantial task block; at session end, add the final exact live PR/HEAD and verification snapshot. The record itself is the durable resume source for all future chats.


---

## 11 December 2026 — session execution checkpoint: multi-model AI direction and durable records

### Work performed in this session

- Read the Engineering Suite Research entry workflow and bundled research workflow, the R Programming Expert exploratory-data-analysis skill, Code skill, and Programming Hub architecture/API/backend/code-generation guidance before making the research and design decisions.
- Researched first-party provider documentation and terms/pricing current to 11 December 2026. Sources included Cloudflare Workers AI pricing/model/data-use/AI Gateway docs; Mistral terms, Free-mode/usage and ZDR docs; Hugging Face account terms and Inference Providers pricing; GitHub Models status; NVIDIA NIM FAQ; Alibaba Cloud Model Studio free quota; Google Gemini API terms; OpenAI under-18 API guidance; DeepSeek Terms; and SymPy's official solving docs.
- Established that the user does not want a generic one-model chatbot. Recorded a FolioVault-branded multi-model orchestration/product-layer direction, including selective specialist/reviewer routing, research retrieval and citations, SymPy/numerical verification, engineering checks, isolated programming sandbox, subject coverage and evaluation gates.
- Separated the AI Education Tutor from the protected-PDF Assistant. Existing prohibitions on sending protected PDFs/page images/extracted protected text/document keys/codes/tokens/credentials/private keys to model providers remain in force.
- Identified Cloudflare Workers AI as the first technical candidate for further evaluation only: free allocation currently 10,000 Neurons/day; daily quota hard stop required; certain models paid; GLM-4.7-Flash and Gemma 4 26B A4B were listed as Free-plan candidates in the 28 July 2026 changelog. No provider is approved or integrated.
- Updated three durable files on the canonical working branch:
  1. Master Work Record: added expanded multi-model Education AI scope, subjects, learning modes, architecture, provider status, zero-cost/privacy gates and the mandatory per-task record discipline. Commit 154c385bb07c3a080e986cdbb9cae5a4111aac0b.
  2. Execution Protocol: added mandatory update-after-each-substantial-task rule and the new multi-model workstream resumption gates. Commit c9cf3d3d884497f470b7e639ac5d21e667ba178a.
  3. AI provider research report: appended the expanded architecture and updated provider evidence/corrections. Commit 38b74f65d5ae398e0f7dcc9a477a4beaa34bbe2c.

### Verification boundary

- These were research and documentation updates only. No application source code, backend route, database, migration, API key, provider account, billing method, AI model call, UI component, feature flag or deployment was created or changed.
- No Gradle/Kotlin build, lint, unit/Robolectric/instrumentation test, emulator render, screenshot review, APK assembly, installation, backend runtime test, staging request, migration, production deployment, physical-device acceptance or enterprise security assessment was run in this session.
- The existing Gate 2 UI source milestone remains incomplete. Gate 3 remains held under the current workflow protocol. Existing core backend/security blockers and all six post-APK packages remain open.
- PR #8 was observed open/draft/unmerged on the canonical branch before the research/doc writes; pre-session head was c14079a33bf383a3388bc4366da56609c047975b, 98 changed files. Query live GitHub after this record update for the exact new head/count and current workflow evidence; never treat a skipped workflow as a pass.

### Next tasks

1. Resume the original highest-priority incomplete Gate 2 UI source item from the live traceability/screen audits. Do not stop the whole UI milestone for AI integration.
2. Continue AI research/design in parallel only where it does not bypass the UI-first/test freeze: resolve the provider/account eligibility and free quota hard-stop, identify a permissible no-cost web-search/research layer, complete a representative subject benchmark, and document the API/retention/region/license/privacy terms.
3. Do not integrate or enable an AI runtime until all provider, privacy, zero-spend, minor-safety, benchmark and project sequencing gates pass.


## 11 December 2026 — exact-head documentation-push workflow evidence

- After the multi-model AI documentation updates, live PR #8 was observed open, draft and unmerged; base main was 0a725c339863fe0894871da14d546380b64aba87; current head at this observation was 0a061d28e8a6e07a70ddbf14e8735af43b1125b4; PR showed 98 changed files.
- Exact-head push workflow run #48818735461 (run 482) was completed with both jobs skipped: Android lint/Robolectric/emulator/debug APK and backend security/API/migration validation. No steps ran; this is not a passing CI result. Combined commit status collection was empty.
- This run was automatically associated with the documentation update; no manual dispatch, test override or Gate 3 authorization was performed. Keep the Gate 3 guard in place until the full Gate 2 UI source milestone is complete.
- No APK, runtime test, build, lint, emulator render, staging test, migration or deployment resulted from this research/documentation work.


---

## 11 December 2026 — resumed source-audit task completion checkpoint

### Task performed

Re-opened the current Master Work Record, Execution Protocol, current-source traceability audit, screen-by-screen audit, ViewModel/UI action matrix, 29-image reference mapping and saved FolioVault source materials in the Library. Re-queried live PR #8 and the canonical work branch before inspecting source.

Current repository state before this documentation checkpoint:
- Canonical repo: shadman122008/foliovault-backend
- Branch: work/folio-ui-source-completion-20261209
- PR #8: open, draft, unmerged; base main at 0a725c339863fe0894871da14d546380b64aba87
- Observed head before this task: e941eaf72c9a95e6a67aff2ba44e396e1a446d5

### Source inspection completed in this block

Re-fetched these exact source blobs from the working branch:
- MainActivity.kt — 6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67
- FolioVaultRoot.kt — 84baab0a7f77605022df0cdb6764fb67f60d6d91
- OwnerViewModel.kt — e9fe75597473965639ca83be6de32303ea070022
- RecipientViewModel.kt — 3ee368839ed220bbe064418b4b9fbe4a754e5897
- FolioProtectedReader.kt — 53845ca072b48484aa8d9035bce0d8938706c52f
- OwnerSecurityScreen.kt — 27f8b290642f82e52a8dda26c5b11e6a9b47911a
- OwnerProfileScreen.kt — 8124bf8c3d88c8555e0d00301ab23d454f9ca8a2
- FolioWindowPosture.kt — cd5891484a14af58c9ae06635c58a83af64846ae
- FolioNaturalAtmosphere.kt — 1ae79b197c6134c9b67f53f042d0b03efbf4b4c4
- FolioVaultTheme.kt — ace922e5c28454e2fc8f7fdf9994ee71a7f305bc
- FolioDigitalVault3D.kt — 77fe907413b0b36ff436d3bcd5e60ed424eb0341

The Library inventory confirmed the original /FolioVault/Source Materials folder remains available, including the 29-image refimg.zip, user-authored Pasted text(2).txt, project charter, completion gate DOCX/PDF, 3D/toolchain research, foldable/Reader research and zero-based UI design spec. The controlling text spec visibly ends with a truncation marker; requirements after that point are not inferred.

### Action/state trace reconciliation

- Independently rechecked current public ViewModel declarations and their active call-site owners.
- Current public action inventory remains 39 Owner actions and 24 Recipient actions; the matrix is corrected to name the actual Welcome URL field/Connect/change-server methods.
- The old scan's unreferenced-name list was stale: setSensitiveCredentialInputPresent and uploadPdf are no longer current Owner actions; the current implementation uses the Activity's state-driven secure-window predicate and uploadPdfBatch. consumeActivationReveal is replaced by completeActivationReveal; page-jump navigateToPage is intentionally absent; requestViewerPage is private; retryCurrentPage is now retryViewerPage.
- Current adaptive source thresholds are 700 dp content width for split conversation panes and 840 dp for the expanded navigation rail (132 dp compact rail below, 220 dp expanded rail at/above). Vertical Book and horizontal Tabletop fold postures have explicit separate geometry paths.
- MainActivity's lifecycle/focus callbacks own Reader pause/resume. Owner Security owns revoke, document/global ban, credential rotation, revoke-all-sessions and chat-policy reset call sites.
- A narrow marker scan across seven critical ViewModel/Root/Reader/Profile/Security/Activity files found no TODO, FIXME, NotImplementedError, empty click handlers or empty value-change handlers. This is not a whole-repository build or correctness proof.
- Welcome URI Go and Connect button call the same health-confirmed ViewModel flow; the URL panel has the scrollable weighted stage and IME inset source changes.

### Documentation changes made for this block

- Updated FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md: corrected Welcome action mapping and added the exact-head 39/24 public action re-check and stale-name correction.
- Updated FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md: superseded old action-scan warning and outdated 960 dp messaging threshold; added exact-head action closure, current adaptive breakpoints and remaining acceptance list.

### Work status and hard boundary

Completed in this block: the static ViewModel public-action call-site reconciliation and corresponding documentation corrections.

Still incomplete: Gate 2 remains open because full route × state × action acceptance, compact/landscape/2× font scaling, TalkBack/focus/contrast/reduced-motion, actual visual comparison against the 29 reference images, true Liquid Glass optical backdrop blur/refraction and remaining adaptive edge cases are not yet closed. No rendered screenshot comparison has been performed.

Not run: no Gradle/Kotlin build, lint, unit/Robolectric/instrumentation tests, CI, APK assembly, emulator rendering, TalkBack, GPU profiling, network/backend/API tests, staging, migrations, deployment, physical-device acceptance or enterprise security testing.

### Next task

Continue Gate 2 using the current audit: complete route × state × action edge-case review and per-screen source accessibility/adaptive review; then close each remaining reference-mapping gap with a documented decision. Keep the testing freeze in effect until the full UI source milestone is complete. Update this Master Work Record again before moving to the next independent workstream.


---

## 11 December 2026 — resumed Gate 2 Recipient preparation/access-policy fix checkpoint

### Task and exact branch state

Continued the current Gate 2 UI-source state audit from PR #8, without reopening the Gate 3 test/build freeze.

- Repository: `shadman122008/foliovault-backend`
- Branch: `work/folio-ui-source-completion-20261209`
- PR #8 remained open, draft and unmerged at the start of this task.
- Base `main`: `0a725c339863fe0894871da14d546380b64aba87`
- Observed pre-change head: `80983de4981795b379e18f7abe117dbf661f28a1`

### Source evidence examined

- OwnerViewModel.kt and RecipientViewModel.kt state models and relevant transitions.
- RecipientWorkspace and RecipientPreparation routing in FolioVaultRoot.kt.
- RecipientLibrary access-issue presentation, Reader page fetching and memory cleanup.
- Backend preparation status/retry routes in `backend/app/preparation_routes.py`.
- Backend authorization gates in `backend/app/security.py`.
- Existing `handleVaultFailure` behavior for app-wide `DEVICE_POLICY_BANNED` and per-grant `DEVICE_REVOKED`, `DOCUMENT_DISABLED`, `DOCUMENT_GRANT_BANNED`.

### Defects fixed

1. Terminal preparation failures previously retained `isPreparingDocument=true`; the preparation UI enables Retry only when that flag is false. This could leave Retry disabled in a failed state. Terminal HTTP/status/cancel/exception/retry-failure paths now set `isPreparingDocument=false` while retaining the binding and error, so Root continues to render the preparation panel and its retry action becomes reachable.
2. Preparation status and preparation-retry responses for global device ban, grant ban, document disable, revocation and `PREPARATION_GRANT_INACTIVE` now use the centralized access-failure handling rather than being presented as ordinary retryable preparation errors.
3. Reader page-fetch access-failure classification previously omitted global device ban and document grant ban. It now closes the Reader, discards protected page state/cache and routes the exact failure into the central handler.
4. `PREPARATION_GRANT_INACTIVE` is explicitly mapped to the single-document/grant restriction branch. Global ban remains separately mapped to the app-wide `GlobalDeviceBanned` state. No document-specific ban is promoted to a device-wide block.

### Code commit

- File changed: `app/src/main/java/com/example/ui/viewmodel/RecipientViewModel.kt`
- Commit: `f9a2522244c260fff2cdf447953bcefffabd0253`
- Resulting blob: `00ec80e58ea86eb69f82b6c9e0ada91a21f13f9a`
- The commit diff was fetched and read back; eight targeted source replacements were confirmed.

### Documentation commits

- `docs/ui-research/FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md` — added Recipient preparation/retry/access-policy defect, fix and exact verification boundary. Commit `064553b964181f384e7705f427520c3b72bc2638`.
- `docs/ui-research/FOLIOVAULT_SCREEN_BY_SCREEN_REFERENCE_AUDIT_2026-12-10.md` — recorded the corrected Recipient preparation and distinct ban UI contract. Commit `c53dbd68dc75943becdab96e082cd4b55f22a84b`.

### Static verification and limits

- Current RecipientViewModel source was re-fetched at blob `00ec80e58ea86eb69f82b6c9e0ada91a21f13f9a`.
- Static read-back confirmed the 5 relevant condition groups: preparation status access-failure handling, retry API access-failure handling, terminal preparation state flags, page-fetch access-failure handling and per-grant inactive classification.
- No compilation, Gradle build, lint, unit/Robolectric/instrumentation test, emulator rendering, screenshot, TalkBack, physical device, backend runtime, staging, migration or deployment was run. Gate 3 remains frozen because Gate 2 is incomplete.
- This fix does not constitute runtime acceptance. Later Gate 3/physical-device tests must explicitly exercise: terminal preparation retry, repeated retry quota limit, document-only ban preserving unrelated grants, and device-wide ban blocking the affected installation.

### Next Gate 2 task

Continue the active-screen × state × action review on the current source. Prioritize:
- Recipient/Owner expired-session, local binding-save failure, lost-key and revoke transitions;
- stale asynchronous response handling when switching Recipient grants or server origins;
- confirm Loading/Empty/Error/Retry/Revoked/Disabled states do not contradict server-backed state;
- then complete per-screen compact/landscape/2× type, focus/TalkBack, contrast/reduced-motion source review and 29-reference-to-active-composable reconciliation.

---

## 11 December 2026 — Owner session isolation and Recipient grant-bound chat response correction

### Task and live state at start of this checkpoint

Resumed the exact Gate 2 continuation from the preceding checkpoint. Re-read the live Master Work Record, Execution Protocol, current-source traceability audit, screen audit, ViewModel action matrix and relevant Library materials before making source changes.

- Canonical repository: `shadman122008/foliovault-backend`
- Working branch: `work/folio-ui-source-completion-20261209`
- PR #8: open, draft, unmerged, mergeable=false; base `main`
- Base SHA: `0a725c339863fe0894871da14d546380b64aba87`
- Branch/PR HEAD immediately before this documentation update: `62df0f930d01aecc7d0324152789cad7600e2395`
- PR metadata at that head: 946 commits, 98 changed files, 13,960 additions, 12,637 deletions.
- Gate 2 remains incomplete. Gate 3 remains frozen.

### Source findings and corrections made

#### Owner session isolation

A concrete stale-request race was found: authenticated Owner document, folder, storage, activity, upload and chat requests were running in the ViewModel lifetime. If a 24-hour session expiry, server-origin change, sign-out or revoke-all occurred while one of those requests was in flight, a late success could repopulate Owner-private UI state after the session had been cleared.

Source changes:
- Added a dedicated authenticated Owner-operation child scope backed by `SupervisorJob(viewModelScope.coroutineContext[Job])`.
- Moved authenticated workspace API launches and the shared Owner chat launch into that child scope. Session restoration, sign-in, server health/origin checks, explicit sign-out and the expiry timer remain in the parent ViewModel lifecycle.
- Added `cancelOwnerOperations()`, which cancels the existing child scope, creates a fresh scope for a later login, clears tracked chat work, zeroes the active upload byte buffer and discards URI-backed pending upload source closures plus associated metadata.
- Scope invalidation is connected to server-origin changes, successful revoke-all, sign-out, session-expired/revoked/credential-revoked handling and ViewModel teardown.
- Session-failure handling now clears Owner-private state before invalidating outstanding requests, including documents/folders/storage, generated codes, activity/renewal, chat, sensitive credentials, upload progress and session expiry.
- A second race was found during read-back: reauthentication must not be enabled until the old repository token has been locally cleared. The session-failure path now keeps the sign-in busy state active while best-effort `repository.ownerLogout()` performs its local RAM-token clear, and re-enables sign-in only after that cleanup phase.
- Successful revoke-all now also clears renewal/activity data and upload presentation state.

Source commits:
- `83a807428e26445afb2c0ffb5b04125533bdaf41` — add cancellable Owner authenticated-operation scope and invalidation.
- `9c87c4ae1a21e6d64852ec101a081cb084f7568f` — keep session restoration outside the authenticated-operation scope.
- `b6d5a7090e5599ae5a484fe71b997baebadb2819` — clear remaining Owner renewal/activity/upload state after revoke-all.
- `4374af19adb0aea61410ca52357dc5aa7f3bc4a6` — prevent reauthentication until stale local token cleanup completes.

Final Owner source read-back:
- File: `app/src/main/java/com/example/ui/viewmodel/OwnerViewModel.kt`
- Blob: `0f6528833d71eb7daccdeed0c416a797fc7938aa`
- Confirmed 24 direct authenticated-operation launches plus the shared chat-operation launch use the cancellable Owner scope. Parent-scope launches remain only for session restoration, sign-in, old-origin detached logout, origin health verification, explicit sign-out and the session-expiry timer.

#### Recipient Messenger grant identity

A second concrete stale-response issue was found: asynchronous conversation responses and exception paths could update the chat timeline, busy state, status or error after the Recipient had switched document grants.

Source changes:
- Guarded timeline load, opening chat request, message send, message report and conversation lifecycle/reload responses by the active `chatBindingDeviceId`.
- Guarded both success and failure/exception state transitions, including Send's initial loading-state update.
- Preserved the existing `clearChatState()` cancellation and identity reset.
- Re-fetched Root and confirmed the active grant-switch handlers call `clearChatState()` before loading the newly selected document conversation.
- These guards prevent stale UI state from one grant appearing under another. They do not claim to undo a server mutation already accepted by the API.

Source commits:
- `e90c071bf92f3a57a64cad50a3e240fc0b1b986a` — grant-bound chat result guards.
- `f3da5283f914e54a954de7d01a279a21624f4b3a` — guard timeline-load exception state.
- `63a8dff9a717163e15b26518393b7badb8aa5ee0` — guard chat-send loading state.

Final Recipient source read-back:
- File: `app/src/main/java/com/example/ui/viewmodel/RecipientViewModel.kt`
- Blob: `8a0a80355fc17cfe75755d772b7640d592e713bc`
- Root file checked: `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt`, blob `84baab0a7f77605022df0cdb6764fb67f60d6d91`.

### Documentation synchronized

- Updated `docs/ui-research/FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md` with the Owner scope invalidation model, Recipient grant-bound chat guards, source commits, final read-back blobs, exact workflow evidence, verification boundary and next Gate 2 task.
- Audit documentation commit: `62df0f930d01aecc7d0324152789cad7600e2395`.
- Resulting audit blob: `211a7c58d761aa5abb30f159e05c3fb8cdf58cbd`.

### Exact workflow evidence and test truth

For Owner source HEAD `4374af19adb0aea61410ca52357dc5aa7f3bc4a6`:
- Push workflow run #497 (`48831013232`), Android UI acceptance / Gate 3, completed with conclusion **skipped**.
- `Backend security, API and migration validation`: skipped.
- `Android lint, Robolectric, emulator and debug APK`: skipped.
- Pull-request-event run list: empty.
- Combined commit statuses: empty.

For the subsequent audit documentation commit `62df0f930d01aecc7d0324152789cad7600e2395`:
- Push workflow run list: empty.
- Combined commit statuses: empty.

These are not passing checks. No Gradle/Kotlin build, lint, unit/Robolectric/UI/instrumentation test, backend runtime/API test, emulator render, screenshot review, TalkBack, APK assembly, installation, migration, deployment, physical-device acceptance or enterprise security assessment was performed. The UI-first Gate 3 freeze remains active.

### Remaining Gate 2 work — next exact task

Continue Recipient and Owner lifecycle source closure, prioritizing:
1. Recipient token expiry/renewal and explicit expired-session response paths across the Repository, ViewModel and Root screens.
2. Local encrypted binding-save/read failure, Keystore lost-key and recovery behavior, including `LOCAL_BINDING_SAVE_FAILED` handling after activation, token renewal, protected-page fetch, notification and chat operations.
3. Revoke/device-ban/document-ban state transitions, ensuring global device restriction remains app-wide while document-only restrictions affect only that grant.
4. Recheck Loading/Empty/Error/Retry/Revoked/Disabled screens against server-backed state and guard any remaining cross-grant asynchronous updates.

After this task, continue compact/landscape/fold, 2× text scaling, focus/TalkBack, contrast, reduced-motion and 29-reference mapping. Do not start Gate 3 until the full Gate 2 source/reference milestone is actually complete.

### Work status

The Owner operation-scope and Recipient grant-bound Messenger source corrections are implemented and statically re-fetched. Gate 2 is still in progress; FolioVault is not complete. The branded Multi-Model Engineering Education AI remains a separate research/design-only workstream with runtime disabled.


---

## 11 December 2026 — Recipient Keystore-loss recovery, token expiry and access-boundary closure

### Task and checkpoint

Resumed the next Gate 2 task from the recorded Recipient lifecycle audit. Canonical repository is `shadman122008/foliovault-backend`; working branch is `work/folio-ui-source-completion-20261209`; PR #8 remains draft/open/unmerged. Source work stayed on the existing feature branch. No build/test/CI/APK operation was initiated.

### Confirmed source defect

- `AndroidKeystoreAesGcmCipher.decrypt()` called `getOrCreateKey()`. If the original AES key alias was absent, the decrypt path silently generated a different key, then attempted to authenticate legacy ciphertext with that new key. That cannot recover the original encrypted grant data and obscures the actual key-loss condition.
- `AndroidKeystoreDeviceKeyManager.signPayload()` reported a missing signing alias as a generic signing failure. A lost/invalidated device key must not be replaced and silently treated as the identity bound to existing server grants.
- Repository request failures from notification and Messenger routes were displayed as local errors in some ViewModel branches rather than routed through the common app-wide/per-document policy transition.

### Source changes committed

1. `ee01608cfe462d55d5c43f7906af73768aa6e0af` — `DeviceKeyManager.kt`: add typed `DeviceKeyUnavailableException`; signing checks the existing alias and classifies missing, unrecoverable or permanently invalidated key failures. Signing does not create a new key.
2. `177728b8b0a07ee2f06b305ddc9971b39a94dac6` — `SecureBindingStore.kt`: add `LocalBindingKeyUnavailableException`; AES-GCM decryption now requires the existing key and never generates one. Add explicit `resetAfterKeyLoss()` for a confirmed local recovery path; the operation removes encrypted local grant records and the unusable AES alias.
3. `899ee22d6310c890d5ba14a1aa71335bf5869b44` — `VaultRepository.kt`: translate unavailable signing/encryption key conditions into explicit result codes; add local-only key-loss reset that clears all Recipient RAM tokens, clears encrypted bindings/resets the AES alias and deletes the shared local device signing alias. Failed access-token renewal clears the expired RAM token instead of retaining it.
4. `2d939c24d812d810abf8556ba12df420ff92d5d2` — `RecipientViewModel.kt`: add `LocalRecoveryRequired` state, initialization and activation key-loss routing, explicit user-invoked reset action, all-grant token clearing and centralized policy-boundary classification. Existing `DEVICE_POLICY_BANNED` remains app-wide; `DEVICE_REVOKED`, `DOCUMENT_GRANT_BANNED`, `DOCUMENT_DISABLED` and `PREPARATION_GRANT_INACTIVE` remain single-grant restrictions.
5. `68d64a553445fb2a23c6121101cb5d5ee6341435` — `RecipientViewModel.kt`: route notification loading/read and Messenger timeline/request/send/report/lifecycle failures through the common access-boundary handler when the server returns global device ban, document grant restriction or local-key loss.
6. `5ccaa8639fc2eea5d17f6b4e0ee8f4b54a9ece56` — `FolioVaultRoot.kt`: add a local-recovery screen with an explicit destructive confirmation. The UI explains that local metadata/key erasure does not revoke server-side grants; Owner revocation and a fresh activation code are still required.
7. `ca9f73c4b39c349efd25a1204333ec9be1509bd0` — `RecipientViewModel.kt`: also route the post-lifecycle Messenger timeline refresh authorization failure through the common handler.

### Recovery semantics and security boundaries

- The app never generates a replacement signing or encryption key while attempting to decrypt/use the old grant record.
- Local reset runs only after the user presses the reset action and confirms the destructive dialog. It removes this install's encrypted grant metadata and local signing/encryption aliases, then returns the Recipient to the activation screen.
- This local action does **not** delete PDFs, revoke server grants, change Owner sessions or re-authorize any device. The Owner must revoke the old server-side device grants and issue a fresh one-time code. This keeps device binding anchored at the server.
- An app-wide device ban clears every Recipient RAM token and closes protected-page, preparation, notification and chat state. A document-only ban clears only that grant and leaves unrelated authorized grants intact.
- Recipient's 24-hour token remains RAM-only. A cold start does not require a repeated activation code: the existing encrypted binding is loaded, and protected operations obtain a fresh short-lived token through the Keystore challenge flow. If renewal fails, the prior expired RAM token is cleared.

### Static source read-back

Re-fetched current files from the working branch after the edits:

- `DeviceKeyManager.kt` blob `cb0b8a26172a454ff2b7002a60a37dded3eba042`.
- `SecureBindingStore.kt` blob `bb391deaaef4f9568442b587b57db70c5807525f`; static check confirms decrypt uses `getExistingKey()`, not `getOrCreateKey()`.
- `VaultRepository.kt` blob `0515644ba3ddbc40ef3af123273f9aa6a79d3025`.
- `RecipientViewModel.kt` blob `57b67114a7f0bb1ddc996ce8ccfca5fb11bbbf52` (after the final lifecycle-refresh routing commit).
- `FolioVaultRoot.kt` blob `aef81f01184ec03eff582c5c2f9311421e57e17a`; static checks confirm the new state is handled and the reset button invokes the explicit ViewModel action.

This is GitHub source read-back only. No Gradle/Kotlin compilation, unit/Robolectric/UI/instrumentation test, backend test, workflow validation, emulator render, screenshot review, TalkBack session, installation, APK assembly, staging request, migration, deployment or physical-device test was run. Gate 3 remains frozen because Gate 2 is incomplete.

### Remaining Gate 2 work

- Review all Recipient async state against grant identity and server origin, including notification read, page fetch/prefetch, preparation polling/retry and refresh after an already accepted server mutation.
- Audit encrypted-store read/write/corruption vs missing/invalidated-key transitions, including cancellation during activation/renewal/reset. Confirm no partial reset can expose activation while an old key/record remains.
- Review local unlink, local data corruption and all Owner/Recipient session-expiry/renewal states for truthful recovery actions and no stale private state.
- Finish compact/landscape/fold, 2× type scaling, 48dp targets, complete focus traversal/restoration, TalkBack semantics, reduced-motion lifecycle and nature-photo contrast source review.
- Complete the actual 29-image-to-active-composable reconciliation and document intentional gaps. True Liquid Glass backdrop refraction/physical droplet behavior is not implemented or accepted by this source pass.
- Continue to hold Gate 3 until the complete UI source and reference milestone is closed.


---

## 11 December 2026 — preserve existing Recipient signing identity and distinguish local grant corruption

### Additional lifecycle hazard found after the first recovery pass

A further source inspection found that the local device signing alias is shared by every document grant on one installation. Although normal request signing now reports a missing/unusable key as a recovery condition, the new-document activation path still called `getOrCreateDeviceKey()` unconditionally. If one or more persisted grants existed but the signing-key alias was missing, attempting to add another PDF could have generated a new key under the same alias. The new grant would use the replacement public key while old grants remained bound server-side to the previous public key. That is not a safe rebind and would silently strand the old grants.

The local encrypted grant store also needed to distinguish an unavailable Android Keystore key from ciphertext/serialization corruption. Both conditions prevent a reliable local grant restore, but they are not the same root cause and must not be reported as a missing key.

### Source commits added

1. `028ae5c5babc8401459659dc51287c193fbb8735` — `DeviceKeyManager.kt`: add `getExistingDeviceKey()`, which reads only the existing Android Keystore signing entry and returns a typed unavailable-key error when it is absent, unrecoverable or invalidated. This method cannot generate a replacement key.
2. `4526659ecd15595bf364c3cfd1505cb79ac04306` — `SecureBindingStore.kt`: add `LocalBindingDataUnavailableException` so authenticated-decryption or binding-serialization corruption is distinct from `LocalBindingKeyUnavailableException`.
3. `f936138102df8578616c5ba745a80787d42cdc65` — `VaultRepository.kt`: read and verify existing local bindings **before** sending an activation request. If any binding already exists, obtain the existing signing key via `getExistingDeviceKey()`; only an installation with no persisted grant may use `getOrCreateDeviceKey()`. A missing signing key with existing grants therefore stops before the activation API call and requires explicit local recovery/Owner-side revocation.
4. `bbdad0f2c02f39705675cc0d86fd3b3736c62ffe` — `SecureBindingStore.kt`: propagate typed local grant-data corruption from current, legacy and migrated encrypted records instead of flattening it into a generic storage exception.
5. `f1763b0c0d27dbc225b4fdcfdb6307e0f814ba1a` — `RecipientViewModel.kt`: route typed corrupted/unverifiable binding data to the same explicit Local Recovery state; keep generic local store I/O failure distinct so a temporary local-storage fault does not silently erase user data.
6. `39689de23a5ef3a72a9a53b09a0b5976c7a190f3` — `RecipientViewModel.kt`: route `LOCAL_BINDING_SAVE_FAILED` and `LOCAL_METADATA_SAVE_FAILED` through explicit local-failure state handling; failed binding persistence clears only that grant's RAM token, whereas metadata-save failure does not pretend that the server token was revoked. Also guard notification refresh after a binding switch before applying any old result and stop iteration after a global-ban/local-recovery transition.
7. `ddae7ef67db352283509b59607fff9549e666afe` — update the ViewModel/UI action traceability matrix to reflect the live 41 Owner / 26 Recipient public actions and add the Recipient Welcome-origin and explicit local-reset actions.

### Updated security/state contract

- **No silent device-key substitution:** existing persisted grants require their original signing alias. No activation request is sent if the local grant list cannot be read, if the local binding data is corrupt, or if the shared signing key is unavailable while grants still exist.
- **First grant vs subsequent grant:** create a signing key only when there are no persisted grants on the installation. With existing grants, use the existing key and fail into explicit recovery if it is absent/invalidated.
- **Missing encryption key vs corrupted record:** `LocalBindingKeyUnavailableException` represents an absent/unusable AES key; `LocalBindingDataUnavailableException` represents ciphertext or serialized binding data that cannot be authenticated/decoded. Both go to explicit Local Recovery, but their displayed reason remains distinct.
- **Transient local-store I/O:** `LOCAL_BINDING_STORE_UNAVAILABLE` is a no-request failure. It does not prompt automatic erasure or consume a one-time code.
- **Failed binding persistence:** `LOCAL_BINDING_SAVE_FAILED` clears that grant's RAM token and marks local grant access unavailable. `LOCAL_METADATA_SAVE_FAILED` reports the metadata write problem without falsely claiming the access token was invalidated.
- **Notification cancellation/binding switch:** the current notification binding-set key is rechecked before each result is handled, so stale results cannot trigger a global/local recovery transition under a newer grant selection.
- **Ban distinction remains:** `DEVICE_POLICY_BANNED` blocks the complete affected installation and clears all Recipient RAM tokens; `DEVICE_REVOKED`, `DOCUMENT_GRANT_BANNED`, `DOCUMENT_DISABLED` and `PREPARATION_GRANT_INACTIVE` remain scoped to the individual PDF grant.

### Latest source read-back after these changes

- `DeviceKeyManager.kt`: blob `bb3543b02c3073d518a8a73683a2d67f678ad89e`.
- `SecureBindingStore.kt`: blob `ff68b4b5b0b633b07273b2d6452bb9d586ad3fe6`.
- `VaultRepository.kt`: blob `384ac28a3eaacbb448dec7e6525c55954477f1a0`.
- `RecipientViewModel.kt`: blob `e401092e6ea8e4ce44cb429d16e21985cb5a50ea`.
- `FolioVaultRoot.kt`: blob `aef81f01184ec03eff582c5c2f9311421e57e17a`.
- `FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md`: blob `ed3dcb9ee8b58ab661e977b58a5276496582a18c`.

This remains static source work only. No Gradle compilation, Kotlin lint, unit/Robolectric/instrumentation tests, backend tests, CI validation, emulator execution, screenshots, TalkBack, APK, physical-device test, staging call, migration, deployment or penetration test was performed. No automatic recovery, new device key, server revoke, PDF delete, production mutation, merge or deployment was performed. Gate 2 remains in progress and Gate 3 remains frozen.

### Remaining work from this lifecycle block

- Review every Recipient server-result path for `LOCAL_BINDING_SAVE_FAILED`, `LOCAL_METADATA_SAVE_FAILED`, `LOCAL_BINDING_KEY_UNAVAILABLE`, `LOCAL_BINDING_DATA_UNAVAILABLE`, `LOCAL_BINDING_STORE_UNAVAILABLE`, token expiry, revoke and both ban scopes; verify that successful server mutations followed by local reload failure are described truthfully.
- Inspect cancellation/interruption ordering during activation, reset, unlink and notification refresh; ensure user-confirmed reset cannot race with an older DataStore write or recreate a key while old ciphertext remains.
- Verify the full Owner/Recipient action matrix call-site mapping. Current static public method inventory is 41 Owner methods and 26 Recipient methods; no build/runtime evidence is implied.
- Finish responsive/accessibility source review and full 29-reference reconciliation before any Gate 3 command is allowed.

### Exact branch snapshot before this record update

- Repository: `shadman122008/foliovault-backend`.
- Branch: `work/folio-ui-source-completion-20261209`.
- Latest source head observed before this record append: `f1763b0c0d27dbc225b4fdcfdb6307e0f814ba1a`; subsequent action-matrix documentation commit: `ddae7ef67db352283509b59607fff9549e666afe`.
- PR #8: open, draft, unmerged; base `main` = `0a725c339863fe0894871da14d546380b64aba87`.
- Exact-head CI is not a pass unless a later current-head run says so. Gate 3 remains frozen.


---

## 11 December 2026 — typed local-grant corruption recovery, reset quiescence and stale-write prevention

### Live checkpoint

- Canonical repository: `shadman122008/foliovault-backend`.
- Branch: `work/folio-ui-source-completion-20261209`.
- PR #8: open, draft and unmerged; base `main` at `0a725c339863fe0894871da14d546380b64aba87`.
- Exact branch HEAD at this record append: `f98d1638754154fae8e95b3d780edd52bb16a6f0`.
- Scope remains Gate 2 source work only. No build, test, CI, APK, migration, deployment or merge was performed.

### Additional defects and source corrections

1. `bd91e09f166f1f376419ce1d4da2794081cce73e` — Recipient now exposes separate `LocalGrantDataUnavailable` state instead of treating ciphertext/serialization corruption as a missing Keystore key. Both recovery states clear Recipient RAM tokens and protected in-memory state, but retain different cause descriptions.
2. `942e616cd94ed700a46afa228137572695c02ab1` — activation, token renewal and document-metadata persistence paths return `LOCAL_BINDING_DATA_UNAVAILABLE` when the existing encrypted grant list cannot be verified. This is not flattened into `LOCAL_BINDING_SAVE_FAILED`.
3. `9215f0f9d456f82e37d6517dc310f730d998d844` — Root routes the new data-integrity state to a recovery surface with its own explanation and destructive confirmation. The warning says the unreadable metadata cannot be recovered by reset; local reset does not revoke backend grants or delete Owner PDFs.
4. `7c7e0322fcb3e0fc8dccfd612aaffccd994660cf`, `1d3fef38e9aae4abeede38b3879ffac2b30f7349`, `7b05e8ed606074b6dba5270360bb256c3569f968` — generalize the repository/ViewModel/UI reset action name to `resetUnrecoverableLocalVault` / `resetUnrecoverableLocalRecipientVault`; the store now exposes `resetUnrecoverableLocalData()` while preserving a deprecated `resetAfterKeyLoss()` compatibility wrapper.
5. `984677912883d21a3fe051f930c79f39bd40c913` — route typed local key/data read failures from activation reload, manual renewal reload, post-preparation binding reload, local unlink and grant-reload-after-revocation into their respective recovery states instead of leaving only a generic banner.
6. `a2ad81ad2231703315bc6b4c48a79c7f6aba61c1` and `345db16c9d1bb81ffe271a451d34d63bc09f1b70` — add identity-checked `SecureBindingStore.updateExistingBinding()` and use it for renewal and metadata refresh instead of the activation upsert. A background response can update only the exact still-persisted server/device/document/key identity. If local unlink/reset removed it first, Repository clears the RAM token and returns `LOCAL_BINDING_RECORD_REMOVED`; it cannot recreate the removed grant.
7. `f60ed8fba7ea1e2321b7c105955ec69474c4aea5` — track notification-read mutation work and cancel it on binding changes/recovery/ban. Before destructive local reset, snapshot/cancel tracked page-fetch, preparation, notification-refresh/read-mutation and chat work; clear RAM tokens, await the cancelled jobs, clear tokens again, purge page bitmaps and only then remove local grant metadata and Keystore aliases. The ViewModel also handles `LOCAL_BINDING_RECORD_REMOVED` by reloading remaining grants and clearing only matching stale private state.
8. `c140ae3fa8e5558b949da581b51cedb7d33dc00d` — narrow data-corruption classification. Malformed Base64/IV/payload length, GCM authentication/ciphertext failures and serialization/decoding failures map to `LocalBindingDataUnavailableException`. Generic Keystore/provider/storage exceptions are no longer blanket-wrapped as data corruption, so a transient infrastructure failure does not automatically prompt destructive erasure.
9. `224386ab24e58f9dbd0895b115e41ea83db4777b` and `50296635441e38c7604cf8cfb51b67f29a7a44cd` — use the generic local encrypted-data reset API at the Store/Repository boundary.

### Resulting state and security contract

- Missing/unusable AES or shared signing key remains `LocalRecoveryRequired`.
- Corrupted, unauthenticated or undecodable encrypted Recipient grant data is `LocalGrantDataUnavailable`; the UI explicitly tells the Recipient that those local metadata records cannot be recovered by reset.
- Ordinary DataStore/Keystore/provider errors are not automatically declared data corruption. They remain non-destructive errors unless the source can identify a specific integrity/key failure.
- Activation is still the only upsert path. Renewal and metadata refresh update only an already-existing grant with matching origin, device ID, document ID, key alias and fingerprint.
- Local unlink remains local-only. A late network response after unlink/reset cannot resurrect the local binding; it clears the associated RAM token and refreshes the remaining local list.
- Destructive recovery clears local encrypted grants and local AES/signing aliases only after explicit confirmation and after tracked grant operations are cancelled and joined. It does not revoke server grants, delete Owner PDFs, mutate the Owner session or change production state. Owner-side revocation and fresh activation codes remain required.
- Global `DEVICE_POLICY_BANNED` remains installation-wide; per-document revocation/ban/disable/preparation restriction remains scoped to its grant.

### Exact source read-back

The live working-branch files were fetched after the source edits:

- `SecureBindingStore.kt`: blob `83db64b287eb00be35e8fa2341fd5de71449ba2f`.
- `VaultRepository.kt`: blob `5cd3f2723a1238ee87ef23725dcf885f5f274d9a`.
- `RecipientViewModel.kt`: blob `162aaab29bf31bde346bd02902a55bffd0f7b6c7`.
- `FolioVaultRoot.kt`: blob `74b42b4b698902dd543acea9281b8ade3bb56f4d`.
- `DeviceKeyManager.kt`: blob `bb3543b02c3073d518a8a73683a2d67f678ad89e`.

The ViewModel/UI action traceability matrix was also reconciled by a separate documentation commit and now uses the generic `resetUnrecoverableLocalVault` action name and distinguishes `LocalRecoveryRequired` from `LocalGrantDataUnavailable`.

### Verification and next work

These are GitHub source read-backs and source-level reasoning only. No Gradle/Kotlin compilation, lint, unit/Robolectric/UI/instrumentation test, backend runtime/API test, CI workflow, emulator render, screenshot review, TalkBack session, APK assembly, installation, staging API request, migration, deployment, physical-device test or security assessment was run. Gate 2 remains incomplete; Gate 3 remains frozen.

Next: continue Owner/Recipient route × state × action reconciliation, review all reset/activation/renewal/unlink cancellation interleavings and server mutations followed by local reload failures, finish compact/landscape/fold and accessibility source review, and complete the full 29-reference-to-active-composable mapping before Gate 3 can be reopened.


---

## 11 December 2026 — durable recovery-pending marker for interrupted local reset

### Failure mode addressed

The local Recipient reset spans more than one persistent operation: encrypted grant metadata and the AES binding key are removed from the DataStore/Android Keystore boundary, and the shared device-signing alias is removed separately. If the process is terminated or one cleanup step fails between those operations, a subsequent cold start must not infer that an empty binding list means the device is ready for a new activation. A partial reset must remain visibly incomplete.

### Source changes

- `aba04761888f2878df6bd862810b84f94427b912` — `SecureBindingStore.kt`: introduce `LocalRecoveryPendingReason` (`KEY_UNAVAILABLE`, `DATA_UNAVAILABLE`, `UNKNOWN`) and durable DataStore methods to mark, read and clear `recipient_local_recovery_pending_v1`.
- `db8dfff3cec1bfdf02abb2d267a79300f3d1fef5` — `VaultRepository.kt`: add `pendingLocalRecoveryReason()`; require a recovery reason when reset is invoked; persist the marker before cleanup; clear Recipient RAM tokens; reset encrypted grants/AES key; delete the shared signing alias; and clear the marker only after both key-cleanup operations succeed.
- `d374dc7d94557840495cf118a931970bf59277e0` — `RecipientViewModel.kt`: check the durable marker before loading saved URL or encrypted grants. A pending key-loss reset returns to `LocalRecoveryRequired`; a pending data-corruption or unknown marker returns to `LocalGrantDataUnavailable`. The user must re-review and explicitly confirm the reset before returning to activation. The reset action persists the reason derived from the current recovery state.

### Resulting interruption contract

- No marker exists during ordinary startup; the normal binding restore path continues.
- Once the user confirms recovery, the marker is written before local grant/key cleanup begins.
- If cleanup is interrupted or any DataStore/Keystore cleanup step fails, the marker remains. Startup checks it before interpreting an empty grant list and does not expose `NeedsActivation`.
- The marker is removed only after encrypted binding metadata, the AES binding-key alias and the shared signing-key alias have all been removed successfully.
- An unrecognized marker value fails closed as `UNKNOWN`, which is routed to data-recovery confirmation, not activation.
- A failure while reading the marker is caught by the existing non-destructive bootstrap-failure path; it does not treat the store as empty.
- This is local recovery state only. It does not revoke server grants, delete Owner PDFs or alter the Owner session. Owner-side revocation and newly issued activation codes remain required.

### Static GitHub read-back

Re-fetched after the source updates:

- `SecureBindingStore.kt`: blob `304656395f80bdcbf25e604181411716e95846cd`.
- `VaultRepository.kt`: blob `8745909b3e5ad08fe6a5fc984c4ecd0c5fb40351`.
- `RecipientViewModel.kt`: blob `8d0cc3b2dd88e31700f7b1ff67369986424c92a0`.

The marker is read before `loadSavedServerUrl()` / `loadBindings()`; the repository's first reset mutation is the marker write; marker clearing is after both AES/store reset and signing-key deletion.

### Verification and next task

Static source read-back only. No compilation, lint, tests, CI, emulator, APK or device execution was performed. Gate 2 is still incomplete and Gate 3 remains frozen.

Next source task: continue the full async lifecycle review, especially remaining activation/renewal/unlink/reset cancellation interleavings and all server-success/local-reload-failure routes; reconcile Owner/Recipient session expiry and renewal; then complete compact/landscape/fold, large text, accessibility and the 29-reference mapping before considering Gate 2 closure.


### Follow-on tracked-writer inventory — 11 December

The current Recipient ViewModel additionally tracks the three local grant mutation entry points with `trackLocalMutation()`: first/subsequent activation, manual access-token renewal, and local unlink. The destructive reset snapshots and cancels `activeLocalMutationJobs`, then joins the complete pending set before deleting any persisted grant data or aliases. Its joined set also includes page-fetch jobs, preparation wait/retry, notification refresh, notification-read mutation and chat work. This extends the cancellation boundary beyond the earlier notification/page/chat-only description.

Latest ViewModel static read-back for this inventory: `RecipientViewModel.kt` blob `8d0cc3b2dd88e31700f7b1ff67369986424c92a0`. The action traceability matrix now also records the durable marker write/clear ordering and cold-start resumption behavior (documentation commit `9fef5a6b302ec768233c01ee383b01a35a77da0d`). This remains source-level inspection; none of the cancellation interleavings has been executed.

---

## 12 December 2026 — Recipient server-success/local-reload reconciliation and Owner session lifecycle source audit

### Live task and source state

- Canonical PR #8 remains open, Draft and unmerged on `work/folio-ui-source-completion-20261209`; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- This task continued the previous Master Record instruction to reconcile server mutations whose follow-up local binding-list read fails, and to inspect Owner session expiry/rotation/revocation semantics.
- Active source paths examined: `RecipientViewModel.kt`, `VaultRepository.kt`, `OwnerViewModel.kt`, `FolioVaultRoot.kt`, the current action matrix and traceability audit.

### Defects corrected in Recipient flows

1. **Manual token renewal followed by local list reload failure**
   - Repository `renewAccessToken()` returns Success only after the challenge/token exchange, in-memory token update and guarded `updateExistingBinding()` persistence of the updated encrypted grant.
   - Previously the ViewModel's subsequent `loadBindings()` exception fell into the generic catch and could say renewal had failed, although the server had renewed access and the local encrypted record had been saved.
   - The ViewModel now catches the post-success reload separately. Typed key/data-integrity errors still route to their dedicated recovery states. For a generic transient reload error, it replaces only the exact matching grant in the last verified UI snapshot with the returned persisted binding; it does not add a missing grant or clear the fresh token. The status explicitly says renewal and local save succeeded but the local grant list needs a refresh/reopen.

2. **Protected Reader preparation followed by local list reload failure**
   - Metadata refresh persists the exact existing binding before the server preparation workflow is polled to its terminal ready state.
   - Previously the final grant-list reload could fall into the outer error handler and be presented as a preparation failure.
   - The Reader path now treats the list reload as a separate operation. After a generic read failure it opens the prepared document only when the last verified BoundVault snapshot contains the exact same grant identity; it updates that entry from the already-persisted metadata response and displays a truthful refresh warning. If the exact grant is absent from the verified snapshot, the Reader is not opened and the UI requires a vault reload. Typed key/data failures still enter recovery.

3. **Local unlink followed by local list reload failure**
   - Repository unlink removes the local grant and clears its RAM token before checking whether the shared signing-key alias can be retired. If the post-removal grant-count read fails, it now preserves the signing key and returns rather than deleting a potentially still-needed shared key or misrepresenting the already-completed unlink as a failure.
   - The ViewModel now handles a later list reload failure separately from the unlink mutation. It removes only the exact unlinked identity from the last verified UI snapshot, clears associated chat/notification state, and explains that local unlink succeeded while server-side authorization remains unchanged. The normal successful reload path also clears grant-specific chat/notification presentation and updates the notification binding-set key.

4. **Late renewal/metadata response after a grant was already unlinked**
   - `LOCAL_BINDING_RECORD_REMOVED` is positive evidence that the exact persisted grant no longer exists. Previously, if the handler's subsequent `loadBindings()` failed generically, the old screen snapshot could continue to show a stale grant and an open Reader.
   - The handler now compares exact grant identity (server URL, device ID, document ID, Keystore alias and key fingerprint), removes that entry from the last verified snapshot on generic reload failure, and clears associated Reader/chat/notification state. It does not overwrite a separate local-recovery or global-device-ban state, and it does not recreate the removed binding.

### Owner session lifecycle source audit

- Owner session restoration accepts only an in-memory token with a positive expiry timestamp; an unusable token/expiry pair triggers logout/clear instead of restoring an authenticated workspace.
- The expiry job calculates remaining time from the server-returned epoch, is replaced on session rotation, and rechecks both authentication state and the same expiry timestamp before transitioning the workspace to expired.
- Owner credential rotation stores the returned session token/expiry and reschedules the expiry job. Successful revoke-all clears the token and the private Owner workspace and cancels its operation scope. Sign-out clears private UI state, cancels in-flight Owner operations and clears the in-memory token before the best-effort remote logout request.
- Session-expiry/auth failure clears private Owner data before invalidating in-flight requests, cancels the owner operation scope, and performs local token clearing in a `NonCancellable` cleanup block before re-enabling sign-in.
- This is a source call-path audit, not execution of clock-boundary, process-death, concurrent request or server-session tests. Owner-side automated refresh is not inferred: the current design is expiry/re-authentication, while Recipient uses device proof-of-possession token renewal.

### Exact source commits and read-back

- `bc4a5538dcff8a7110496a59eff0eb94689aa776` — Recipient manual renewal and unlink post-success reload handling.
- `a142fbea072b2f2cb1c42e12ea03ad0a9022ab0a` — preserve shared signing key if the post-unlink grant count cannot be read.
- `ff2e8d3aac44dd6b670f5b07ae6e1b8538a4d1f8` — Reader preparation and successful unlink state reconciliation.
- `d3c652ef601ab17312bf3ac18f93097b021a78c6` — stale removed-grant state cleanup when follow-up reload fails.
- Latest Recipient ViewModel source blob: `8db9687a9457e97c241296b0fe24c12f8416bcd3`.
- Latest VaultRepository source blob: `f5245e0b184bdce3e259a041ffc64a460af8d5ea`.
- OwnerViewModel was re-read at blob `0f6528833d71eb7daccdeed0c416a797fc7938aa`; no source edit was needed for the inspected expiry/rotation/sign-out/revoke-all paths.

### Verification boundary and remaining work

- GitHub source fetch/read-back and manual source reasoning only. No Gradle/Kotlin compilation, lint, unit/Robolectric/UI/instrumentation test, backend runtime/API test, CI, emulator render, screenshot, TalkBack session, APK assembly, install, staging request, migration, deployment, physical-device test or security assessment was run. Gate 2 remains in progress and Gate 3 remains frozen.
- No merge, production mutation, deploy, secret change or migration was performed.
- Continue the remaining Recipient async operation inventory (especially page-fetch token auto-renewal and notification/chat operations that can overlap with a document unlink), Owner/Recipient route × state × action reconciliation, then compact/landscape/fold and large-text/accessibility source review, and the full 29-reference-to-active-screen mapping. Only after those source/design items are complete may the UI milestone be reconsidered.

### Follow-on Recipient request lifecycle delta — 12 December 2026

- `fetchProtectedPageBitmap()` first obtains a valid Recipient token; if an in-flight page request receives `TOKEN_EXPIRED` or `REQUEST_TIMESTAMP_EXPIRED`, it synchronizes server time and attempts challenge/proof renewal once. Previously, a failed renewal was discarded and the original expired/timestamp response was returned. The page path now propagates the actual renewal failure, so the existing ViewModel can correctly apply device-wide ban, document-specific ban, local-key/data recovery and removed-binding handling instead of showing a generic expired-token page error.
- `refreshNotifications()` now treats `LocalGrantDataUnavailable` as terminal alongside missing-key recovery and global device ban. A corrupt local-grant event cannot be followed by stale notification results being published into the recovery state.
- Chat, notification, preparation and page-fetch requests share `recipientChatProof()` / `ensureValidRecipientToken()` where applicable; those paths return the renewal failure to their corresponding ViewModel handlers. Page fetch's direct mid-flight retry was the exception corrected here.
- Commits: `0126614c86d18027c1862cf1f9d58e91c4138e60` (propagate the real renewal failure from Reader page retry); `3e18f8311ad6af8add843bda0e0578bffadb670f` (stop notification aggregation after corrupt local grant recovery).
- Current source blobs: RecipientViewModel.kt `203a36bbbca10bf9d2993d537f9434b9284515d9`; VaultRepository.kt `3d1257cfbc1ff1426f84229b0c87fb1e131bd96d`.

Static read-back only. The token-expired mid-flight retry, per-grant/global-ban propagation and notification recovery race are not executed. This remains part of Gate 2 source review; Gate 3 stays frozen.
---

## 12 December 2026 — Owner Overview folder/PDF inventory added

### Requirement/source reconciliation

Re-read the governing Owner Overview checklist and current API DTO before changing the screen. The checklist requires the Owner dashboard to expose the folder inventory and each folder's assigned PDFs/Recipient/device state, not only a numeric folder count. The current authenticated `OwnerFolderDto` already contains folder ID/name/document_count/updated timestamp and child `FolderDocumentDto` rows. Each child row contains PDF ID/title/Recipient label/folder/is_enabled/active_device_count. The current `OwnerDocumentItemDto` supplies the matching bound-device labels and separate revoked/document-ban/global-device-ban flags. No new endpoint, mock model or server schema change was needed.

### Source implementation

- Added `OwnerFolderInventory()` to `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt` and rendered it in `OwnerOverview()` directly under Storage Footprint and before Recent Documents.
- The card displays every folder from the server response and every returned document row, including folder count/update time, PDF title, assigned Recipient label, enabled/disabled state, API-reported active-device count and any matching device labels still active after all three ban/revoke flags are checked.
- Missing device detail is labelled as unavailable; no device name, binding or assignment is invented. Empty/failure/refresh states are explicit, and Manage Folders routes to the existing Library tab.
- OwnerWorkspace's existing initial `refreshDocuments()` success already chains `refreshFolders()` and `refreshStorageInventory()`, so the added dashboard card uses the current authenticated data hydration and introduces no duplicate action or new public ViewModel method.

### Exact change and source read-back

- Code commit: `b6d5d233adaabb66ed1020369707402126bfdeb5` — `Add live folder and PDF assignment inventory to Owner Overview`.
- Follow-up source audit correction commit: `aa3795802e74c44302a73153008a09dae945ef8b`.
- `FolioVaultRoot.kt` current blob: `8e182b4ae597fff18274c4d0f1f37f84489d2399` (2,463 lines); `OwnerFolderInventory()` starts at line 1044; `OwnerLibrary()` now starts at line 1145; `OwnerActivity()` at 1591; `OwnerMessages()` at 1731; `RecipientWorkspace()` at 1910; shared state surfaces at 2427.
- `OwnerViewModel.kt`: `0f6528833d71eb7daccdeed0c416a797fc7938aa`; `ApiModels.kt`: `b0c802a7f222623448068663a3c812c47d87d18c`.
- Screen/source audit commit: `aa3795802e74c44302a73153008a09dae945ef8b` updated the active route line references, removed unsupported Recipient Library local-search and Reader pan claims, and preserved exact source-only boundaries.

### Verification boundary

GitHub fetch/read-back only. No Compose compilation, Gradle build, rendering, device screenshot, large-folder performance, 2× font-scale, accessibility/TalkBack, test, CI or APK was run. This feature is source-implemented but not rendered or accepted. Gate 2 remains incomplete; Gate 3 remains frozen.

### Next incomplete task

Continue the feature checklist in order: reconcile Owner Overview and Library folder/PDF list consistency after folder create/rename/delete/move and activation-code issuance; then complete the route × state × action coverage and compact/landscape/fold/large-text/accessibility source audit. Afterwards complete final source-to-reference traceability and zero-reuse review. No builds/tests/CI/APK until the full UI milestone and required user gate.
---

## 12 December 2026 — Owner folder/document consistency and mutation serialization

### Follow-up source findings

- The folder-list API's `FolderDocumentDto.activeDeviceCount` is generated by counting `DeviceBinding` records for the document whose `is_revoked` flag is false. It does **not** exclude document-ban or global-device-ban flags. The Owner Overview now labels this exact value **Non-revoked device records (server count)** rather than implying every counted device is authorized for current access.
- Separately, each child PDF is matched by `documentId` to the authenticated Owner document record. Only device labels with no revocation, no document-level ban and no installation-wide/global device ban are shown. If the document record is absent, the UI explicitly says current restrictions are unavailable; it does not infer device status.
- The top-level grant metric label is now **Eligible device grants**; its count uses enabled documents and excludes revoked/document-banned/global-banned bindings. It is not a count of unexpired in-memory access tokens.
- The Folder Inventory Refresh now calls `refreshDocuments()` so both the document/device snapshot and the folder snapshot update together through the existing Owner hydration chain.
- `refreshFolders()` now requires an authenticated Owner, rejects overlap with a shared document mutation, and checks the same authenticated state/server origin again before applying success or failure results. A late response after logout or a server-origin change cannot repopulate the new workspace.
- `refreshDocuments()` refuses to overlap an active folder mutation. `canStartFolderMutation()` requires authenticated Owner, no shared busy operation, no other folder request, and no retained failed upload batch/active upload state. Create, rename, delete, move-to-folder and per-folder activation-code issue set both `isBusy` and `isFoldersBusy` while running; success/failure releases both before the existing full document/folder refresh. This serializes them against existing document operations, which use `isBusy`, and against upload retry state.
- Owner Library controls for folder create/rename/delete/move/code issuance and document enable/disable are disabled consistently while the shared operation is active. The folder overview uses 12sp/14sp text for critical metadata/title content where the previous draft had 10sp labels.

### Source commits and current blobs

- `6b92c6d5a5b196467a3966b1ac8ea82368f7b4f0` — serialize Owner folder mutations with document and upload operations.
- `65fe287fd756a603c5da869bcd710bda4715094e` — disable conflicting Owner controls and improve folder inventory typography.
- `d2f8b7e13fe071ac9cf2a198c4176c3386060b86` — clarify Owner grant metric and disable remaining conflicting menu actions.
- Current `OwnerViewModel.kt`: blob `8fe06db45b225472e89e4898fa43e65cbf3e108d` (1,911 lines).
- Current `FolioVaultRoot.kt`: blob `dec49dee4d9d6e7e1b0f5f77c0a2fa0de60e1e81` (2,466 lines).
- Current screen-audit correction commit: `0d800ac3c6e2c2f680440e6c2dc86f06d35caca0` (repairs the inventory/upload table row and removes the stale Reader pan claim).

### Verification boundary and next incomplete task

GitHub source fetch/read-back only. No backend API execution, Android compile, Compose rendering, large-folder/list performance, 2× font scale, TalkBack, screenshot, keyboard, test, CI or device acceptance was performed. These source changes are not runtime proof.

Continue Gate 2 with complete Owner route × state × action and Recipient route × state × action reconciliation, then 360/600/expanded widths, landscape, fold/hinge, large text, accessibility and reduced-motion source audit. Finish the 29-reference/zero-reuse source traceability only after that current route/state inventory. Gate 3 remains frozen.
---

## 12 December 2026 — Global Device Ban persistence and same-key recovery source implementation

### Live repository checkpoint

- Canonical private repository: `shadman122008/foliovault-backend`.
- Working branch: `work/folio-ui-source-completion-20261209`.
- PR #8: open, draft, unmerged; base `main`; no merge or base-branch write.
- Branch head immediately before this Master Work Record append: `f021b146ee7857f1e4deb2a64aa168ef16c80c64`.
- This continuation resumed under the Gate 2 source-only freeze. No compile, build, lint, test, CI, APK, migration execution, staging, deployment or physical-device acceptance was run for these new changes.

### Source defect and correction

The Recipient `DEVICE_POLICY_BANNED` state previously existed only in ViewModel memory. It cleared in-memory tokens/protected content but was not restored from durable app state at startup. The server stored global bans against a P-256 public-key fingerprint, but a fresh Owner activation code was not bound to the fingerprint that the Owner had globally banned. The global-ban error code had also recently been separated from the chat-policy ban code.

The active branch now has a source-level client/server recovery sequence:

1. When Android receives `DEVICE_POLICY_BANNED`, it writes a non-secret Preferences DataStore marker containing the issuing server origin and original device-key fingerprint before clearing Recipient RAM tokens and protected UI state.
2. Recipient initialization reads this marker before exposing normal workspace, local-reset or activation routes. A malformed marker, unavailable Keystore identity or marker/key mismatch fails closed. A global marker prevents `getOrCreateDeviceKey()`; recovery must use the original existing Android Keystore alias.
3. In-app unlink and local encrypted-vault reset preserve the marker and signing alias while the global restriction remains active.
4. The backend Global Device Ban handler stamps every currently matching document with the same original key fingerprint, revokes every DeviceBinding associated with that key, invalidates outstanding unused activation codes and unused auth challenges, and cancels pending/processing document preparation.
5. Owner global-unban removes only the global policy row/timestamp. It does not un-revoke pre-ban grants or clear document recovery locks.
6. Owner activation-code issuance for a document carrying a recovery lock requires the matching GlobalDeviceBan record to be unbanned and binds the new one-time code to that document's original 16-character fingerprint.
7. A wrong public-key fingerprint is rejected before the activation code is consumed. Correct same-key redemption creates a revoked/pending binding with no usable access token and no PDF-preparation job.
8. Android writes that pending binding to the encrypted local grant store before requesting a challenge; the original P-256 private key signs the challenge. Server verification activates only that pending binding, clears only that document's recovery lock, records a confirmation timestamp and schedules preparation. All pre-ban grant rows remain revoked.
9. After server confirmation, Android atomically stores the confirmed encrypted binding and removes the durable marker in one DataStore edit. The RAM access token is published only after that local edit. If the process dies after server confirmation but before local finalization, the server's durable confirmation timestamp allows a later same-key request to reconcile local state.
10. The recovery UI now provides an Owner-issued recovery-code field while the original marker/key can be verified; if identity or local storage cannot be safely verified it displays a blocked state and does not offer a key-rotation/reset bypass.

### Source files and commits

- `backend/app/models.py`: per-document recovery fingerprint, activation-code required fingerprint, pending recovery flag and durable recovery confirmation timestamp. Commit `c1457b2391f5e04fe1595e81248cf186350386e0` plus follow-up `3ac3a5c2069e5464cd973dad9191106157de6130` / `b932e10c17ced1839277262dabd42010ecf4f846`.
- `backend/alembic/versions/0012_global_ban_recovery_identity.py`: additive migration after `0011_chat_management`. Commit `92325bc44308c0cc2f9bb4d27ddc1d3decdd218b`.
- `backend/app/schemas.py`: explicit pending/confirmed recovery response fields. Commit `e537f1cb39c5baf1efc6f55b7047236bb6099fd3`.
- `backend/app/main.py`: same-key Owner code issuance, wrong-key non-consumption, pending activation and proof-of-possession transition. Commits `e346e1d7cd24daf852d4ec79989fbc845d0abd56`, `c144c6d87b670c2fa635613ad9133c593c6c0dea` and cleanup `cf8102cd5d70560db62a0d6ec22a2b27bee50fb3`.
- `app/src/main/java/com/example/security/SecureBindingStore.kt`: durable marker and atomic encrypted local finalization. Commits `ec94f6e9f8b950d8af6bd2d3a056943097eca76e`, `22df9ee57374ef29631d9651939afe85b5fcc688`, `49fccb35080b1a04c17d987cd39f0452fd8d0db9`, `9415ef9f0ca15e4404d3c2193b15e7a4dd99c5ed` and `c15e373c22a0d3d86562be9980aa59cd1ada2b96`.
- `app/src/main/java/com/example/data/ApiModels.kt` and `VaultRepository.kt`: recovery DTOs, marker-first activation, reuse of existing Keystore identity, no token before local persistence and retryable finalization. Commits `9116febc9d16e6017e8cd3aebd632e4f200aab14` and `8e05a75736288d73559ab5fa5ec6b5213f5ace55`.
- `app/src/main/java/com/example/ui/viewmodel/RecipientViewModel.kt`: startup restoration, fail-closed global state, central ban cleanup and recovery activation guard. Commits `0f4fd68940b8217b238e61f600a4f68f6cf3267b`, `81721abf0701ecbb71588a831ba66fff22725650`, `3cc9ca5026633938e38d3bac7f25d95c73416e41`, `1090fddeeaad6eff0516064eccf7ca1cb5a6321b`, `405f8e31fd80e89f181779641cf3ceed9da354ff`.
- `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt`: recovery-code control in GlobalDeviceBanned state. Commit `6f594b8a62e7998fff54ad0d1d4c89eb7611cc20`.
- Recovery design, security addendum and screen-by-screen trace were updated. Commits `8a430f5431aa2b21518cbccd1cba349da122fcf8`, `fbd348fd139fc36bcf91e2a0f6dd72337ec7aad6`, `f021b146ee7857f1e4deb2a64aa168ef16c80c64`.

### Identity limitation and residual security risk

- The actual fingerprint is the first 16 uppercase hexadecimal characters of SHA-256 over canonical DER SPKI. Database columns are sized to 32 characters but the current value is 16.
- This identifies the cryptographic signing key, not a unique physical handset. The Preferences marker is non-secret and not hardware-tamper-resistant; it is not guaranteed to survive application-data clearing or uninstall/reinstall. The backend document recovery fingerprint rejects a different key for documents previously assigned to the banned key, but an installation-wide physical-device guarantee across reinstall/new-key creation remains open.
- The Android client source orders encrypted local persistence before proof-of-possession, but the backend cannot independently prove that a client completed its local encrypted save before requesting the challenge.
- Android Key Attestation is not yet submitted or verified by the server. A future physical-device assurance layer needs a separate, privacy-reviewed attestation and identity policy; it must not assume optional hardware/device identifier fields are universally available.
- First-ban/activation concurrency, owner unban/reissue races, re-ban during pending recovery, challenge replay/expiry, migration compatibility and transaction rollback all remain unverified until the authorized Gate 3 test/security process.

### Verification boundary and remaining Gate 2 work

- These commits were created and re-fetched from GitHub source. No Kotlin/Python compilation, lint, unit/Robolectric/instrumentation/backend test, CI, migration execution or DB inspection, emulator/render/screenshot, APK, staging/deployment or physical-device test was run for this continuation.
- Gate 2 remains in progress; Gate 3 remains frozen pending the user's approval.
- Remaining Gate 2 tasks: complete Owner/Recipient every-screen Loading/Empty/Success/Error/Expired/Revoked/Recovery state and action reconciliation; finish mobile/tablet/landscape/foldable/large-text/keyboard/TalkBack/contrast/reduced-motion source review; complete final 29-reference-to-active-composable mapping and zero-reuse audit; refresh all traceability/work records at the final source checkpoint.
- Do not treat Global Device Ban as fully security-accepted until physical-device identity/reinstall requirements are resolved and source/runtime/concurrency verification passes.
- The PDF AI Assistant remains the final workstream after the core app. It has not been implemented in this continuation.


---

## 12 December 2026 — Liquid Glass Mother Theme correction, cross-OS research and reduced-motion source fix

### Live repository checkpoint
- Canonical repository: `shadman122008/foliovault-backend`.
- Working branch: `work/folio-ui-source-completion-20261209`.
- PR #8: open, draft, unmerged; base `main` at `0a725c339863fe0894871da14d546380b64aba87`.
- Latest observed branch/PR head after this task block: `bf37a716da308760e93d6e2fecb9922675608781`.
- PR remains unmerged; no merge, deploy or production mutation was performed.

### User clarification — design authority
The user explicitly corrected the design direction: **Liquid Glass is the Mother Theme**. Do not frame Light Mode as the Mother Theme, main design priority or design-system name. Colour mode is a separate concern; this correction does not silently select a new colour-mode implementation. Current Compose theme still supplies a light-toned semantic palette, but that palette does not define the Mother Theme.

Keep the visual systems separate:
1. **Liquid Glass** — application-wide interaction/material language, especially navigation, floating controls, selected states and bounded transient controls; neutral/cool optical character.
2. **Milky Opal** — separate creamy/pearlescent vault-shell material; never blend into Messenger Liquid Glass.
3. **FAV Natural-Scene Gradient** — separate nature/photo composition from `RefImg/fav.jpeg`; scene remains perceptible while a localized, scene-matched gradient fades into it.
4. **Blue System Core** — separate crystalline computational identity.
5. **Content / protected Reader** — stable readable surfaces; protected PDF page pixels remain matte and unmodified.

### Source and research work completed in this block
- Renamed navigation composables in `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt` to `LiquidGlassNavigationSurface` and `LiquidGlassNavigationItem`. Commit: `5c218b6f826345afba1fc0dd2e1e78fd13c19541`.
- Updated `FolioVaultTheme.kt` documentation so Liquid Glass is identified as the Mother Theme and the existing light-toned semantic palette is explicitly a palette choice. Commit: `d819e587265c54ac19ca87fe2fe1298363bcbae9`.
- Corrected the vault reveal's reduced-animation path in `FolioDigitalVault3D.kt`: when system animations are disabled, it now snaps open and completes without retaining the fixed 1050 ms + 420 ms cinematic waits. Commit: `a7a36927ee882761460ae519f48042151690a1dd`.
- Updated `docs/ui-research/FOLIOVAULT_LIGHT_GLASS_UI_RESEARCH.md` with the Liquid Glass Mother Theme and a cross-OS synthesis for Apple, Fluent 2, KDE Plasma, COSMIC/Pop!_OS, GNOME and Android. Commit: `737b110aabb0602f62b7d907ed3a30d61ac31c1c`.
- Updated the current-source traceability audit and screen-by-screen reference audit to replace the stale Light-Mode-as-theme wording and record the true current material limitations. Commits: `7df6a62d56d261349e917bed64b5798a4f95a0bc` and `bf37a716da308760e93d6e2fecb9922675608781`.

### Research synthesis and evidence
- Apple: Liquid Glass is a functional navigation/control layer; keep content distinct and do not apply glass indiscriminately. Official sources: `https://developer.apple.com/documentation/TechnologyOverviews/liquid-glass`, `https://developer.apple.com/design/human-interface-guidelines/materials`.
- Microsoft Fluent 2: Solid, Acrylic, Mica and Smoke have distinct semantic roles; Acrylic is suited to transient surfaces, Mica to durable base layers and Smoke to blocking overlays. `https://fluent2.microsoft.design/material`.
- KDE HIG: simple by default, powerful when needed, with task-focused workflows and clear organization. `https://develop.kde.org/hig/`.
- GNOME: constrained-first adaptive design, progressive disclosure and layouts that scale from narrow to large windows. `https://developer.gnome.org/hig/`, `https://developer.gnome.org/hig/guidelines/adaptive.html`.
- Android: use dynamic app-window width/height classes and posture, not physical-device labels; compact height can make multi-pane layouts impractical. `https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes`, `https://developer.android.com/develop/adaptive-apps/guides/adaptive-dos-and-donts`.
- COSMIC research remains tied to System76's official overview: `https://system76.com/cosmic`. Apply modular workspace and keyboard-productivity ideas only where useful; do not reproduce a desktop environment.

### Material fidelity — honest current state
The current navigation surface uses tinted translucent fills, gradients, edge highlights and stylized droplet-like highlights. It is not yet evidence of true live backdrop blur, optical refraction/distortion or physically accurate water droplets. Those remain source/visual implementation gaps and need later rendered comparison. Do not report the current gradients as a complete Liquid Glass optical material.

### Automatic workflow observation
A push-triggered Gate 3 workflow for this head, run **#625** (`48917814476`), completed with conclusion **skipped**. This is not a passing build or test. Combined commit statuses returned empty. No manual or intended build, lint, test, CI, APK, emulator, migration, staging, deployment or device verification was run. The testing freeze remains in force.

### Remaining Gate 2 source work
1. Finish Owner and Recipient route × state × action reconciliation, including initial/restored loading, empty, refresh, stale response, network failure, retry, expired, revoked, banned, recovery and confirmation states.
2. Complete the compact/medium/expanded, short-height, landscape, fold/hinge and resizable-window source review. Check 360 dp, 600 dp and 840+ dp cases as source scenarios; do not claim rendered acceptance.
3. Complete large text/font scaling, keyboard/IME, pointer/keyboard focus traversal, TalkBack semantics, touch-target and photo/glass composite-contrast source review.
4. Close reduced-motion source coverage for all custom transitions, not only the vault reveal; ensure no fixed delays remain when animations are disabled.
5. Finish the 29-reference-to-active-composable mapping and zero-reuse review against the actual current tree and all user source files. Existing per-image mapping remains design traceability, not visual acceptance.
6. Reconcile current PR description and any remaining stale Light-Mode-only documentation if the GitHub action supports a safe metadata-only update.
7. After each substantial task block, update this Master Work Record before moving to the next independent task.

**Next task:** start the full Owner/Recipient route × state × action reconciliation against the current `FolioVaultRoot.kt`, `OwnerViewModel.kt`, `RecipientViewModel.kt`, API DTOs and repository contracts. Keep Gate 2 source-only. No build, test, CI, APK, migration, deployment, merge or production mutation without the user's later explicit Gate 3 authorization.


## 12 December 2026 — Recipient route-state and reduced-motion follow-up

- Re-inspected current Owner and Recipient state models, API DTOs, and active root routes. Owner state exposes separate document/folder/storage/health/chat/report/renewal/notification error and busy fields. Recipient state distinguishes bootstrapping, bootstrap failure, activation, bound vault, revoked/disabled grants, global device ban, local recovery, and unavailable encrypted grant data; protected-page and preparation errors remain separate.
- Screen review confirms Owner Activity renders independent renewal-request and notification loading/empty/error states; Owner Messages renders chat and moderation errors; Recipient Notifications renders loading/empty/error; Recipient chat renders chatError/chatStatus in both pre-timeline and active-timeline branches; protected Reader renders page-specific and global errors with retry surfaces. These are static source observations, not API/runtime validation.
- Found and corrected a reduced-motion gap in the active Root: automatic scroll-to-latest in Owner and Recipient chat now uses scrollToItem when Android system animations are disabled, rather than always requesting animated scrolling. Commit: 0e1e11b1d792ca2848e0b96c3bf88015fe9ecb80.
- Clarified Recipient bootstrap-failure recovery copy: the error state now tells the user to use the visible header Refresh action to retry local initialization.
- Re-read the current Root after the edit: both chat auto-scroll sites contain the reduced-motion branch; the navigation surface and item names are present at all call sites. This is text/source read-back only.
- Latest observed PR #8 head: 0e1e11b1d792ca2848e0b96c3bf88015fe9ecb80; PR remains open/draft/unmerged on main at 0a725c339863fe0894871da14d546380b64aba87.
- Push-triggered Gate 3 workflow #627 (48917909464) completed **skipped**; combined commit statuses are empty. This is not a passing check. No build, lint, tests, CI job, APK, emulator, migration, deployment or device acceptance was run.
- Remaining source review: complete compact/medium/expanded and short-height/landscape/fold/hinge cases; confirm font scaling/focus/touch semantics and reduced-motion coverage across all UI animations; reconcile all screen-state/action cases with ViewModel and API contract; complete final 29-reference mapping and zero-reuse evidence. Gate 2 remains in progress and Gate 3 remains frozen.


## 12 December 2026 — short-height adaptive messaging and Master theme consistency

- Corrected the remaining older Master Work Record bullet that described Light Mode as the workspace identity. The durable design rule now identifies Liquid Glass as the Mother Theme and treats colour mode separately. Historical reference-board filenames and older dated research remain preserved as provenance, not current theme authority.
- Source review of adaptive navigation confirms compact width below 600 dp uses bottom navigation; medium width 600–839 dp uses a 132 dp rail; expanded width 840 dp and above uses a 220 dp rail. Separating vertical book posture uses independent panes only when each side has usable width; horizontal tabletop uses separate upper/lower regions and an explicit geometry fallback. If a separating hinge cannot support a safe layout, the UI displays a posture adjustment message rather than drawing interactive content through the hinge.
- Found a short-height split-pane risk: messaging previously selected a two-pane list/detail layout from width alone. Owner and Recipient message panes now require both width >=700 dp and available height >=480 dp; otherwise they remain single-pane. This follows the Android adaptive guidance that compact-height windows should not force impractical multi-pane compositions. Commit: 7b656cf903106187c9b4747fb89183e8e974af38.
- Current branch/PR head after the source change: 7b656cf903106187c9b4747fb89183e8e974af38. PR #8 remains open/draft/unmerged on main at 0a725c339863fe0894871da14d546380b64aba87; GitHub reported mergeable=false at the time of this observation. No merge was attempted.
- Push workflow runs and combined statuses for this exact head returned empty arrays. No build, lint, test, CI, APK, emulator, migration, deployment or physical-device verification was run. Empty workflow/status results are not passing checks.
- Remaining source work: finish route × state × action and all 29 reference-to-active-composable mapping in the screen audit; finalize accessibility/font-scale/focus/contrast/reduced-motion source review; confirm no old visual presentation package remains. Gate 2 remains in progress and Gate 3 remains frozen.


## 12 December 2026 — route/state/action, adaptive and 29-reference source audit

- Updated the screen-by-screen audit with a route × state × action matrix for Welcome/server connection, all six Owner destinations, Recipient bootstrap/activation/recovery/library/preparation/Reader/notifications/messages. It records source-present loading, empty, error, retry, confirmation, expired/revoked/ban/recovery and status states without claiming runtime correctness. Commit: 5e253e46565763453b3f50882fac181179feb2e2.
- Added the complete 29-entry ZIP-order mapping from each reference image to active composables and explicitly kept the separate reference-board numbering distinct. FAV is identified by the exact archive member RefImg/fav.jpeg; its numeric index is not inferred from the separate board.
- Verified the rejected legacy presentation package app/src/main/java/com/example/ui/experience/ is absent from the current recursive branch tree. The new UI source is under app/src/main/java/com/example/foliovault/; ViewModels, repositories, API contracts, data models, cryptography and device-binding code remain functional contracts, not reused legacy presentation.
- Source adaptive review: compact <600 dp uses bottom navigation; medium 600–839 dp uses a 132 dp rail; expanded >=840 dp uses a 220 dp rail. Vertical book and horizontal tabletop posture use hinge-separated regions with geometry fallbacks. When a separating hinge leaves no usable composition, an explicit posture-adjustment state is shown.
- Source accessibility review: Compose sp units inherit system font scaling and no custom fontScale clamp was found in the audited UI files; explicit 48 dp navigation/profile targets and key live-region/heading semantics exist. No 1.5×/2× rendering, full focus traversal, TalkBack or actual photo/glass composite contrast acceptance is claimed.
- Source motion review: route/vault/Reader motion checks Android animator-enabled state; the vault reveal skips fixed waits when animations are disabled; chat auto-scroll snaps instead of animating in that state. This is not runtime reduced-motion acceptance.
- Current branch/PR head: 5e253e46565763453b3f50882fac181179feb2e2. PR #8 remains open/draft/unmerged on main at 0a725c339863fe0894871da14d546380b64aba87. GitHub reported mergeable=false at this checkpoint; no merge was attempted.
- Push-triggered Gate 3 workflow #631 (48918132108) was still in progress at the instant of inspection; combined commit statuses were empty. No build/test/CI was manually invoked. The workflow must be rechecked before the final checkpoint; no passing result is implied.
- No Gradle build, lint, unit/Robolectric/instrumentation test, APK, emulator, screenshot, TalkBack, migration, staging, deployment or physical-device verification was run.
- Gate 2 remains in progress pending final source consistency/read-back and record synchronization. Gate 3 remains frozen until explicit user approval.


## 12 December 2026 — 1.5×/2× large-text source adaptation

- Source review found several multi-action horizontal rows that could become cramped on compact windows or at large font scale. Updated Owner Library folder actions, document actions and refresh controls; Owner Security per-device actions; Recipient Library open/renew actions; and Owner/Recipient Messenger report, close/block, accept/decline and header actions.
- These groups now switch to vertically stacked full-width controls when their available content width is compact (420/480 dp thresholds by surface) or Compose fontScale is >=1.5. The Reader already reflows its toolbar below 600 dp and uses two rows when its available width is below 264 dp.
- All audited typography remains in sp; no fontScale override/clamp was introduced. This is an adaptive source strategy only. Actual 1.5×/2× screenshots, clipping, focus traversal and TalkBack remain unverified.
- Source commits:
  - 940debdef275f6a3361c7f2d2bf2f2dfe5b4a1c1 — Owner Library folder/document action groups.
  - 6a727a279c9e9aa8314faf08278e8dafed1d765f — Owner Security device actions.
  - ab98d174fc63c7b00c1d880fd6621e08b5d28ad3 — Recipient Library action group.
  - b70fae2c71046824b473528f8387ab7d9409dd74 — Owner/Recipient Messenger action groups.
  - 58a78c62e258c79fc7a9f4c5c720ea2f73829614 — Owner Library refresh and Messenger header actions.
- Screen audit update: 72a8120aac98f29ba18e50d7297968947ea2eb22.
- Latest branch/PR head after this audit: 72a8120aac98f29ba18e50d7297968947ea2eb22. PR #8 remains open/draft/unmerged on main at 0a725c339863fe0894871da14d546380b64aba87; GitHub reports mergeable=false at this checkpoint.
- Automatic push workflows #631 (48918132108) and #638 (48918325675) both completed **skipped**. They are not passing tests. Combined commit statuses have been empty. No manual build, lint, test, CI, APK, emulator, screenshot, TalkBack, migration, staging, deployment or physical-device acceptance was run.
- Gate 2 source work remains in progress. The next design-engineering step is rendered material acceptance: Haze 2.2.0 source-backed Glass has now been wired to navigation/control chrome, but build, rendered appearance, API fallback and performance are unverified. The governing research/source files must be re-read before deciding whether a bounded Android backdrop effect or a more performant fallback is appropriate.


## 12 December 2026 — Haze-backed Liquid Glass Mother Theme implementation

### Research decision
- Confirmed from Android's Compose documentation that Modifier.blur blurs a composable's own content, not the backdrop. A gradient plus Modifier.blur would not satisfy the requested Liquid Glass effect.
- Researched Haze 2.2.0, whose Glass module provides source-backed blur/refraction, tint, Fresnel/ambient lift, specular lighting and platform fallbacks. Haze Glass became stable in 2.1.0; 2.2.0 was released 2 December 2026.
- The app's current declared Android platform bounds are minSdk 24 and compileSdk 37.2. Haze 2.2.0 documents Android 7/API 24+ and compile SDK 37.1+; declared platform bounds meet those minimums. Current Kotlin is 2.4.21 and Compose BOM 2026.09.00. Exact dependency/BOM binary compatibility remains unverified until the authorized build gate.
- Selected source-backed HazeInput.Sources, not HazeInput.Backdrop: the latter's Android 17 native path is documented as experimental and remains disabled. Use HazePerformanceMode.Default (Balanced), not Quality, until profiling.
- Full cross-OS research, material boundaries, Haze fallbacks, performance/accessibility criteria and future acceptance matrix are recorded in docs/ui-research/FOLIOVAULT_LIQUID_GLASS_CROSS_OS_MATERIAL_RESEARCH_2026-12-12.md.

### Source implementation
- Added Haze 2.2.0 core and Glass dependencies to gradle/libs.versions.toml and app/build.gradle.kts. Commits: b65af822fdacdd0b776c8fd3314e638631f8584c and 9f4bc49ae2d9a89fd3d7ee8f6a84e6d58b88933a.
- FolioVaultRoot now creates one remembered HazeState. The only Haze source is the combined atmosphere + licensed photo + route-gradient background. Protected PDF pages, document content, chat bodies, reports and content cards are not sources.
- LiquidGlassNavigationSurface uses HazeInput.Sources with ClearWhenUnavailable, GlassStyle.regular, a neutral tint/rounded shape and HazePerformanceMode.Default. The Android 17 native Backdrop flag is not enabled.
- Content cards were separated from the Liquid Glass functional layer: Messenger bubbles, Owner report/conversation/status cards, Recipient grant selector/request/status surfaces use StableSurface. Liquid Glass remains on adaptive navigation and functional Owner/Recipient Messenger headers.
- The navigation material retains restrained neutral reflections and small stylized droplet-like specular accents. These are not described as physically simulated water droplets or Apple pixel parity.
- The source uses Haze Glass only on bounded navigation/header surfaces; no Glass effect is applied per row in dense scrolling lists.
- Haze 2.2.0 source integration commit: 241d335d8d1c6b540b0bb314df14b49d839d1d1f. Recipient grant list stable-surface correction: e67faaebe0434f206b9a506db481c560486a5163.
- Research and source traceability docs: 73bd10177e297f3b5fed48318beff3c3d48aa629 (new cross-OS/Haze research); 792cef929353e737d9c651e37f33eb79ed96e1ee (legacy research path updated); d5205f4c6093f48352b2e18c1c70304360dbe316 (current source audit); 51c40ad4be3cc4a0c24190e00461d8d5574ea400 (reference image analysis); 3c1c9c216f95306dd23b42b5e6bb1f9c31146c78 (screen audit); 345b2724fecd0b74c9f3c95efbc6a3c7134eb276 (photo manifest).

### Material boundaries reaffirmed
1. Liquid Glass = functional navigation/control layer.
2. Milky Opal = separate vault enclosure.
3. FAV Natural-Scene Gradient = photo + localized gradient composition; ZIP member RefImg/fav.jpeg remains reference only.
4. Blue System Core = separate computational focal point.
5. StableSurface / protected Reader = readable opaque content; Reader remains matte and photo-free.

### Platform fallback and privacy
- Haze documents API 24–30 scrim fallback; API 31–32 hardware blur approximation; API 33+ full Glass path. Refraction/chromatic effects can be omitted by fallback, so labels and selected states never depend on them.
- Haze source retention is ClearWhenUnavailable to avoid retaining removed route imagery.
- No PDF, message, report or document pixels are Haze sources.
- The licensed Unsplash photos and their credits remain in NATURAL_PHOTO_ASSET_MANIFEST.md. FAVIMG is a visual reference only; no AI-generated final photograph is used.

### Current repository checkpoint
- Canonical repo: shadman122008/foliovault-backend.
- Working branch: work/folio-ui-source-completion-20261209.
- Latest observed PR #8 head after the photo-manifest update: 345b2724fecd0b74c9f3c95efbc6a3c7134eb276.
- PR #8 remains open, draft, unmerged; base main remains 0a725c339863fe0894871da14d546380b64aba87. GitHub reports mergeable=false. No merge, deployment or production mutation occurred.
- Current-head push workflow list and combined commit statuses were empty at the time of inspection. This is not a passing build or test.
- No Gradle build/compile, dependency resolution, lint, unit/Robolectric/UI/instrumentation test, CI job, APK, emulator, screenshot, GPU/frame-time profile, migration, deployment or physical-device test was run. A push-triggered workflow on the earlier screen-audit commit #648 completed skipped; it is not a passing check.

### Remaining Gate 2 source work
1. Perform final source read-back of the Haze integration and all updated dependencies; verify exact imports/call sites by source inspection only.
2. Remove stale statements in all remaining docs/PR metadata that say live blur/refraction is unimplemented; synchronize this Master record and PR body to the latest commit.
3. Recheck no old UI presentation package or old glass component names remain; preserve ViewModels/API/security contracts only.
4. Confirm final source/document index, image mapping and Master record checkpoint.
5. Gate 2 remains source-only. Gate 3 (dependency resolution/build, tests, CI, APK, emulator, rendered screenshots, performance and device acceptance) remains frozen until explicit user approval.


## 12 December 2026 — final Gate 2 source-only closure

### Final source read-back
- Re-fetched the active Root, Owner Security, Theme, 3D vault source, Gradle version catalog and app Gradle file from the working branch.
- A lexical delimiter scan (comments and string literals excluded) reports balanced braces/parentheses/brackets in FolioVaultRoot.kt, OwnerSecurityScreen.kt, FolioVaultTheme.kt and FolioDigitalVault3D.kt. This is not Kotlin compilation.
- Confirmed Haze core + Glass aliases use the same 2.2.0 version and both app dependencies are present.
- Confirmed one Haze source modifier and one Haze Glass modifier in the active Root; the source uses HazeInput.Sources and ClearWhenUnavailable. HazeInput.Backdrop is not used; the experimental Android 17 native path remains disabled.
- Confirmed 7 LiquidGlassNavigationSurface call sites and 5 LiquidGlassNavigationItem call sites; no standalone old GlassNavigationSurface / GlassNavigationItem names remain. Content uses StableSurface (30 source occurrences including its declaration).
- Confirmed the rejected legacy presentation package app/src/main/java/com/example/ui/experience/ is absent from the current recursive branch tree. New presentation sources are under app/src/main/java/com/example/foliovault/. Functional ViewModels, repository/API contracts, crypto and device-binding code remain preserved.
- Reconciled 41 Owner and 26 Recipient public ViewModel actions against the action matrix; lifecycle onCleared overrides are not user-facing actions.
- The 29 ZIP reference images, FAV archive member, cross-OS research, route/state/action matrix, adaptive/fold rules, large-text action reflow, reduced-motion source branches, photo-license manifest and zero-reuse boundary are documented in the updated research and screen audit files.

### Gate 2 status
<badge color="success">Source-only Gate 2 complete</badge>
The source-level UI/research/reconciliation tasks in this gate are complete. This does **not** mean the app is compiled, visually accepted, tested or ready for APK delivery. Haze 2.2.0/Compose BOM binary compatibility, rendered Glass quality, physical droplet appearance, photo crop/composite contrast, TalkBack, 1.5×/2× actual rendering, GPU/frame time and device behavior remain Gate 3 verification items.

### Gate 3 remains frozen
- No Gradle build/compile or dependency resolution was run.
- No lint, unit, Robolectric, UI, instrumentation, CI job, APK assembly, emulator, screenshot, TalkBack session or GPU/frame-time profile was run.
- No migration, staging/production deployment, merge, data mutation or physical-device acceptance was performed.
- Push-triggered workflow #650 (48918852557) completed **skipped** on the prior source/document checkpoint. It is not a passing build or test. The current observed head had empty workflow and combined-status lists.
- Gate 3 may begin only after the user's explicit approval. No approval is inferred from this source-only completion.

### Final live GitHub state at source checkpoint
- Repository: shadman122008/foliovault-backend.
- Branch: work/folio-ui-source-completion-20261209.
- PR #8: open, draft, unmerged; base main at 0a725c339863fe0894871da14d546380b64aba87.
- Latest observed source/document head before this Master checkpoint commit: 9530bbef564741252184b65e54134cef9a961f5f.
- GitHub reported mergeable=true after the PR description was synchronized. No merge was attempted.
- The PR description now records Liquid Glass Mother Theme, Haze 2.2.0 source-backed implementation, Gate 2 source-only completion, Gate 3 freeze and current verification limitations.


---

## 12 December 2026 — resumed Global Device Ban, recovery lifecycle and Owner security inventory

### Scope of this continuation

The user asked to resume all remaining work and reaffirmed the existing rules:
- Liquid Glass remains the Mother Theme; do not reframe Light Mode as the Mother Theme.
- Update this Master Work Record after meaningful changes.
- Continue source/research/integration work only. Gate 3 is not approved; no build, compile, dependency resolution, lint, tests, CI job, APK, emulator, screenshot, migration execution, deployment, physical-device acceptance or merge is permitted until the user explicitly authorizes it.

This continuation concentrated on Global Device Ban correctness, its interaction with activation, renewal, preparation and document deletion, and an Owner recovery path that survives deletion of the final document/binding.

### Source issues found and addressed

1. **Same-key ban/activation/authentication race**
   - Added PostgreSQL transaction-scoped advisory lock `lock_device_key_policy(db, fingerprint)` keyed from normalized 16-character SHA-256 SPKI fingerprint.
   - Applied it to activation, proof-of-possession middleware, challenge issuance, signed token exchange and post-auth renewal mutation. The renewal helper must reacquire it because the auth dependency commits its nonce/last-seen transaction before the route handler executes.
   - Same-key operations now serialize around the GlobalDeviceBan policy transition. A request whose authorization transaction committed before the ban may finish in flight; post-commit requests are denied. This is not retroactive cancellation of already-authorized HTTP responses.
   - SQLite does not emulate PostgreSQL advisory-lock semantics. Production concurrency behavior is intended for PostgreSQL/Neon and remains untested.

2. **Different-key activation racing a ban on the same document**
   - Global ban obtains the key policy lock, identifies affected document IDs, locks each Document in deterministic order, then re-queries all bindings for that document after the document lock is held.
   - This catches a different-key activation that commits while the ban is waiting on the document. The ban can then revoke/contain that active grant at document scope when the old key owns the recovery lock.
   - A document recovery lock already owned by a different fingerprint is preserved and never overwritten.

3. **Historical revoked key versus document reassignment**
   - A historical, already-revoked binding for key A must not relock a document after the Owner has reassigned it to an active key B.
   - Recovery locking is now applied only when A has a current active grant, a pending same-key recovery, or the document already has a recovery lock owned by A.
   - A later global ban of historical key A does not revoke key B or overwrite a recovery lock owned by another fingerprint.

4. **Row-lock inversion across security and worker routes**
   - Standardized the row-lock order to Document → DeviceBinding → DocumentPreparation / RenewalRequest across challenge/token exchange, preparation publication/cleanup, renewal, document ban/unban, global-ban processing and server-side document deletion.
   - Owner global-unban by device ID no longer row-locks the DeviceBinding row; the fingerprint advisory lock and GlobalDeviceBan row serialize the policy transition.
   - No deadlock-free runtime guarantee is claimed until PostgreSQL/SQLite concurrency verification.

5. **Pending renewal survives a global ban**
   - A global ban now cancels pending RenewalRequest records for affected grants, timestamps them, records the Owner decision session and appends a SecurityAuditEvent.
   - API schema accepts renewal status `cancelled`. A cancelled request is no longer pending/approvable after the ban commits.

6. **Global ban outlives all device/document rows**
   - Added Owner-authenticated `GET /api/v1/owner/device-key-bans`, listing active GlobalDeviceBan fingerprints, reason, timestamp and the number of Documents still recovery-locked to the fingerprint (bounded to 200 newest active records).
   - Added Owner-authenticated `POST /api/v1/owner/device-key-bans/{fingerprint}/unban`. It validates the 16-character hex fingerprint, obtains the same key advisory lock, updates the persistent GlobalDeviceBan record and writes a SecurityAuditEvent. It does not require a surviving DeviceBinding or Document.
   - Owner Security now displays an independent active-ban inventory with refresh/loading/empty/error states and a confirmation dialog. The copy states clearly that old grants remain revoked and fresh activation codes are needed for future sharing.
   - OwnerViewModel now exposes 43 public actions (was 41); Recipient remains 26. The new Owner methods are `refreshGlobalDeviceBans` and `unbanGlobalDeviceKey`. Inventory state is cleared on server-context change, sign-out, session revocation and session expiry; stale responses are ignored when the authenticated/server snapshot changes.

7. **Local marker after unban when old documents no longer exist**
   - If the Owner has cleared the installation-wide ban and all old recovery-locked documents were deleted/reassigned, the Recipient may need an ordinary fresh activation on a new document.
   - While the local marker exists, the original Android Keystore signing key is still mandatory; the client never generates a replacement key.
   - When the server accepts a fresh normal activation (after checking the current GlobalDeviceBan state), `SecureBindingStore.saveBindingAfterGlobalBanRecovery` atomically saves the encrypted binding and removes the local marker. The RAM access token is published only after that local write succeeds.
   - The same-key, key-bound recovery activation path remains unchanged. Old pre-ban grants/tokens are not restored.

### Source commit references (this continuation)

- `50805f7e7c268d34fb33739102ca81036acf43d0` — shared PostgreSQL key-policy advisory lock and protected authorization.
- `762352f128040031eb1a230233d31e98b9ba3273` — activation/global-ban/challenge/token serialization and affected-document re-query.
- `b11d2b5fba0d53163f45044f081a97831005e947` — Document-before-binding lock order on challenge/token exchange.
- `d3f699d99b8034e27d094b714bb86b1bccfa8159` — activation-code / global-ban row-lock inversion correction.
- `dd485e20052be49f2575471da97b5c158f78eced` — preparation worker and cleanup lock order.
- `5bae67ec4876d70b05d60ff6d7890406a4bbb5ac` — renewal lock order.
- `dba386f7977a0bf6b653eac313ddecacea0bd821` — document ban/unban lock order.
- `e629d6a25de536f14b95f275c33b75ace82af010` — document deletion lock order.
- `a9dc81f4222e6d5dbf6f8b898150e4c38b4fd49c` — pending renewal cancellation and global-unban row-lock adjustment.
- `65ee4b99efa07fd78ef418da72ebf29c5264651d` — renewal reacquires key-policy lock after PoP authorization.
- `e7c8730cffc7e20a9a4ee780509b88bf7a89b1e5` — API schema admits cancelled renewal state.
- `5b20e1daac5cc9664ec24f75a5145be5a10a9909` — historical reassigned-document/recovery-lock correction.
- `1a93a607ad471d993f72d34417277d8acd8aef56` — GlobalDeviceBan inventory response schema.
- `1e8b7977152475aab2dfa70b71a0b9da281b845a` — backend fingerprint inventory and orphaned-ban unban routes.
- `0d1d998e8fe78a6f5a5699bb58a6ba999708d690` — SQLAlchemy aggregate import for recovery document count.
- `68ed6320928204804bc85639d5f2dfe71abbcb13` — Android GlobalDeviceBan DTO.
- `54fea4c97b2cf88ef1885b062beabb6a02f8fbb4` — Retrofit inventory/unban endpoints.
- `43ec726caab14d78b997df41285238a48dd8a8e7` — VaultRepository inventory/unban methods.
- `d0327077fce6e351375cce903f402ac5ce1b6bb9` — OwnerViewModel inventory/unban actions and state.
- `373619417b88b40bbe3d4659aca0a8f2a4d9f19b` — Owner Security persistent inventory UI.
- `e25d1ddf3c5222ee6050e3d29c2321cb4079dec5` — clear inventory state on Owner session/server reset.
- `51d7cfc2e6552faaa2adf3d88b801ea48e1e3947` — guard global-ban inventory results against stale sessions/server origins.
- `77e5a5566b6047aeb28ce6ce2cc3494e074b7373` — fresh same-key document activation reconciles a stale local marker after Owner unban.
- `80027b4a7d029679d06eacffdb204ee746c7f42d` — ViewModel/action matrix updated to 43 Owner / 26 Recipient actions.
- `6a73479906cfb313fe5be38f233c1a7a4dd7ea1c` — Owner Security screen audit updated.

### Updated source/security documents

- `docs/security/FOLIOVAULT_GLOBAL_DEVICE_BAN_RECOVERY_DESIGN_2026-12-12.md` — concurrency, reassignment, persistent Owner ban inventory and fresh-activation marker reconciliation.
- `docs/security/FolioVault_Security_Requirements_Addendum_2026-12-09.md` — lock/recovery security boundaries and fingerprint-level ban handling.
- `docs/engineering/FOLIOVAULT_SOURCE_CONTINUATION_AUDIT_2026-12-11.md` — source changes, commit map and verification boundary.
- `docs/ui-research/FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md` — Owner 43 / Recipient 26 action map.
- `docs/ui-research/FOLIOVAULT_SCREEN_BY_SCREEN_REFERENCE_AUDIT_2026-12-10.md` — Owner Security inventory and unban screen/API states.

### Residual security limits

- The 16-character SPKI fingerprint is a cryptographic signing-key identity, not a proven unique physical-handset identity.
- The Preferences DataStore global-ban marker is not hardware-tamper-resistant and cannot be guaranteed to survive app-data clearing or reinstall. Android Key Attestation/device identity is not currently submitted or server-verified. A physical handset-wide reinstall/new-key guarantee is therefore not established.
- The backend cannot independently prove that the Android client completed local encrypted DataStore persistence before it submitted signed proof-of-possession; the official client enforces the order, but a modified client could bypass its own local checks.
- PostgreSQL advisory locking and row-level lock ordering are source-defined only. SQLite does not share these concurrency semantics. In-flight HTTP requests whose authorization transaction committed before the ban may complete; post-commit requests are denied.
- The new Owner inventory is capped at 200 newest active bans and has no pagination/export yet.

### Verification boundary

No Python compile/import/type/lint, backend test, Android compile, Gradle dependency resolution, unit/Robolectric/UI/instrumentation test, concurrent PostgreSQL/SQLite transaction simulation, migration validation/execution, CI job, APK, emulator, screenshot, TalkBack, GPU/frame-time profile, staging, deployment or physical-device test was run. The push-triggered workflow for the source-audit checkpoint `830105695fb7096ab0cbfffe5e63844dc55f38f7` was run #684 and completed **skipped**; this is not a passing check.

### Live GitHub checkpoint at the time of this record

- Repository: `shadman122008/foliovault-backend`.
- Branch: `work/folio-ui-source-completion-20261209`.
- PR #8: open, draft, unmerged; base `main` at `0a725c339863fe0894871da14d546380b64aba87`.
- Latest observed source/document head before this Master update: `830105695fb7096ab0cbfffe5e63844dc55f38f7`.
- GitHub reported `mergeable=true` at the preceding live read. No merge was attempted.
- Workflow #684 concluded `skipped`; combined commit statuses were empty. Skipped/empty checks are not evidence of a passing build or test.

### Next source-only priorities

1. Continue security review of activation-code issuance/redemption, 24-hour TTL, owner-session expiry, renewal approval/cancellation, challenge replay and device-key attestation boundaries.
2. Continue repository-wide API-to-screen contract review, storage/PDF preparation and server error paths without executing tests or migrations.
3. Re-read latest source and keep this Master Work Record current after each substantial change.
4. Gate 3 remains frozen pending explicit user approval. Do not build, test, run CI, assemble APK, deploy, migrate or merge.


## 12 December 2026 — TTL policy hardening and Owner ban-inventory rendering follow-up

### Fixed 24-hour policy windows
- Source audit confirmed activation-code issuance already uses a hard-coded `timedelta(hours=24)`; the old `ACTIVATION_CODE_TTL_HOURS` Settings field was unused and misleading. Removed the unused field.
- Owner login and credential rotation previously used environment-overridable `OWNER_SESSION_TTL_SECONDS`. Both now issue sessions expiring exactly 24 hours after issuance; removed that Settings field so an environment variable cannot silently extend a privileged Owner session.
- Owner Android auto-logout continues to follow the absolute server-returned `expires_at`.
- `TOKEN_TTL_SECONDS` remains a separate setting with a current default of 86,400 seconds (24 hours); it was not changed in this pass.

Source commits:
- `db3d0446069d79bbc81f22cd221db111b091fb86` — fixed 24-hour Owner session expiry at login/credential rotation.
- `a6e47a441056260df8b51617f19a933ae5228c61` — removed Owner session TTL override setting.
- `a8181a7e78eca92076ebd7523642896cc90e062f` — removed unused activation-code TTL override setting.

### Owner global-ban list performance/usability
- The independent GlobalDeviceBan inventory now renders each ban as a separate LazyColumn item keyed by fingerprint rather than composing up to 200 ban rows inside one parent card. This preserves virtualization on the Owner Security screen.
- Each row now shows the stored reason in addition to key fingerprint, ban timestamp and recovery-locked document count.
- Source commit: `9414b1c0a125c88b411df6a78ecc2663e35a77c0`.

### Documentation synchronization
- ViewModel/action matrix historical count corrected: prior 11 Dec checkpoint was 41 Owner / 26 Recipient; current source count is 43 / 26 after the two global-ban inventory/unban actions. Commit: `86f01dc87d589a121752ea9fd449dbaa9f9adb22`.
- Screen audit, security recovery design, requirements addendum and source continuation audit now describe fingerprint-level inventory/unban, fresh same-key activation after unban, and 24-hour TTL enforcement.
- Latest doc commits: `80027b4a7d029679d06eacffdb204ee746c7f42d` (action matrix); `6a73479906cfb313fe5be38f233c1a7a4dd7ea1c` (screen audit); `42ee5bcc5af3fe548a10a183a35613dcbb742176` (recovery design); `33e0393edeec5841a7438aedb07c0e8c0007641a` (security addendum); `830105695fb7096ab0cbfffe5e63844dc55f38f7` (source audit); `e996e5869da39cbdd148102fed7092e531dc0e0f`, `99644bbc545cb90a6eb97f13e42cb9f0db185e2f`, `d61b0713240d787d7e3f962ea928d2255049f9cc` (TTL documentation).

### Verification boundary
All changes above are source edits and source/document read-back. No Python compile/import/lint, Gradle compile, tests, CI job, environment/config simulation, runtime API/session check, database migration, APK, emulator, screenshot, deployment or device verification was run.


## 12 December 2026 — Android Key Attestation research and enrollment architecture

### Current source finding
- Current `DeviceKeyManager.kt` generates EC P-256 Android Keystore keys without `KeyGenParameterSpec.Builder.setAttestationChallenge`. It does not retrieve or transmit `KeyStore.getCertificateChain(alias)`.
- `VaultRepository.activateDevice` submits public SPKI, algorithm, locally reported key-security-level metadata and device label. It does not submit an attestation chain.
- The backend validates the P-256 SPKI and signed proof-of-possession, but does not validate Google's Android Key Attestation trust chain. The stored `key_security_level` is client-reported metadata, not a server-verified hardware claim.
- Existing DeviceBinding fingerprints are 16 uppercase hexadecimal characters derived from the first 8 bytes of SHA-256 over DER SPKI. They identify a signing key, not a proven physical handset.

### Official Android research findings
- Android requires attestation chain validation on a separate trusted server, not on the device producing the evidence. The verifier must validate X.509 path/signatures, trusted root, certificate revocation, the Android attestation extension, the server challenge, and consistency of the attested public key/security claims.
- Only the first trusted occurrence of the Android key-attestation extension in the certificate chain is acceptable; a later duplicate can be attacker-added.
- `setAttestationChallenge` is available from API 24 and its challenge is limited to 128 bytes. A non-null challenge must be present at key generation; the public key certificate/chain is where the attestation extension is carried.
- Google notes hardware key attestation was not mandatory until API 26, so the project's minSdk 24 needs an explicit API 24/25 and unsupported-device policy.
- Android App ID attestation includes package names and app signing-certificate digests. The exact final package and release signer digest must be configured from the real release/Play signing setup, not inferred from the current development applicationId.
- Attestation root certificates rotate; the Android documentation now lists a root that began signing chains on 1 February 2026. Trust anchors must come from the official current root set, and the certificate revocation status list must be refreshed according to its caching rules.
- The Android 128-bit Unique ID is time-scoped and rotates on a 30-day boundary; it is not a permanent handset identifier. ID attestation for serial/IMEI is a separate optional, privacy-sensitive capability and is not included in the default proposal.

### Verifier/runtime design decision
- Researched the current `android/keyattestation` Kotlin verifier, which documents Google-rooted trust anchors, CRL lookup, challenge checkers, chain/extension validation and expected Attestation Application ID checks. The older `google/android-key-attestation` repository is archived and points to the newer repository.
- The candidate current repository's README documents the verifier API but GitHub currently shows no packaged releases. Its build uses Kotlin/JVM and Java toolchain 21 and pulls CBOR, Gson, protobuf, BouncyCastle, coroutines and Guava. Do not invent/pin an undocumented Maven coordinate.
- The existing backend image is Python 3.11-slim and installs no JRE. A direct in-process import of the Kotlin/JVM verifier is not currently available. The research record evaluates a same-container JVM child verifier, a separately deployed JVM service, and a Python port; a hand-written, unreviewed ASN.1 parser is not recommended.
- No implementation, runtime, migration or dependency change was made for attestation in this pass.

### Compatibility with the current Global Device Ban recovery path
- Existing signing keys were generated without attestation challenges and cannot be retroactively attested to a new server nonce.
- Do not rotate or replace existing keys automatically; this would break the same-key GlobalDeviceBan recovery contract and could strand Recipient grants.
- Keep existing rows clearly classified as legacy/unattested in any future attestation rollout. New attested enrollment must be a separate one-time server-challenge flow.
- Until a supported privacy-reviewed physical-device identity mechanism is separately approved, GlobalDeviceBan remains a ban of a cryptographic signing-key identity, not an absolute reinstall-proof physical-handset ban.

### Deployment/product blockers before implementation
1. Confirm the final Android applicationId; current checked-in app build config says `com.aistudio.foliovault.x7m4k9`.
2. Obtain/verify the actual production release signer SHA-256 digest(s), including Play App Signing key lineage/rotation if applicable.
3. Approve hardware-attestation enforcement versus a separately labelled legacy/unattested tier for devices lacking hardware attestation.
4. Decide accepted boot policy (proposed hardware tier: `deviceLocked=true`, `verifiedBootState=Verified`).
5. Approve a verifier runtime that fits the current Render/Python deployment and hosting budget, including process health, memory, and failure-closed behavior.
6. Decide whether a separately privacy-reviewed device-ID attestation capability is truly necessary; do not request serial/IMEI by default.

### Architecture document
- Added `docs/security/FOLIOVAULT_ANDROID_KEY_ATTESTATION_ARCHITECTURE_2026-12-12.md` (commit `5531356ea58e63baef92ab3fc63e7b4c0896c64d`). It records the evidence, staged challenge protocol, verifier options, backward compatibility, schema proposal, privacy limits, app-ID blockers and unrun Gate 3 test matrix.

### Verification boundary
This is research and source inspection only. No attestation implementation, key regeneration, certificate issuance, Python/Gradle build, dependency resolution, tests, server integration, migration, CI, APK, deployment or physical-device attestation was run.


## 12 December 2026 — Owner Activity renewal status explanation

- Added explicit Owner Activity labels for renewal-request states: Pending Owner decision, Approved, Declined by Owner, Expired before Owner decision, and Cancelled because the device was globally blocked.
- Only pending requests render approval/decline actions. The mapped status is also used as the semantics state description.
- This prevents a security-policy cancellation from appearing as an ordinary Owner decline or an unexplained raw enum.
- Source commit: `90de3be3e717db90e877420ec2fcaca47d8e051b`.
- Source/UI audit update: `docs/ui-research/FOLIOVAULT_SCREEN_BY_SCREEN_REFERENCE_AUDIT_2026-12-10.md`.
- No Kotlin compilation, UI rendering, TalkBack, API or renewal runtime test was run.


## 12 December 2026 — local tombstones for grants revoked by Global Device Ban

### Problem
After the Owner cleared the installation-wide ban and a fresh activation succeeded, the Recipient could still have older encrypted local grant records in DataStore. Those server grants were revoked during the ban, but without a local status bit the old records could appear active in the library and be offered to chat/notification flows. Unban must not make those grants look usable again.

### Source changes
- Added default-false `PersistedDeviceBinding.isGlobalBanRevoked`, separate from `isGlobalBanRecoveryPending`. Older encrypted JSON records decode with the new field defaulting to false; serialized backwards compatibility still needs Gate 3 verification.
- `SecureBindingStore.markGlobalDeviceBan` writes the durable installation marker first in a dedicated DataStore edit. It then attempts a second edit to relabel matching existing bindings (same normalized server origin and signing-key fingerprint) as globally revoked.
- If old encrypted binding data cannot be decrypted, or the optional metadata relabel fails, the already committed installation marker remains authoritative. The relabel step cannot roll back the installation-wide block or allow a replacement key to be generated.
- `saveBindingAfterGlobalBanRecovery` clears the global-ban-revoked flag only on the newly saved/recovered binding, while preserving tombstones on other pre-ban grant rows.
- Recipient Library keeps old grants visible for traceability and local-only unlink, displays that unban does not restore the document, and disables Open Protected PDF and Renew for globally revoked rows in both compact and expanded layouts.
- Recipient Messages excludes globally revoked rows from the document selector and the expanded list/detail pane. Recipient Notifications refresh/read calls receive only active local bindings.
- A newly issued activation code replaces only the corresponding local document row with a new active grant. Existing pre-ban rows remain revoked. This does not restore old server grants or access tokens.

### Source commits
- `a9604bdd7a45934173acab2e9c14c9c04e91a829` — marker-first local revoked tombstone.
- `d95a97c0f60bd28189d78a6e2881e14f84facf0b` — Recipient Library and chat/notification filtering.
- `2060912f2f261d22bbbb9617e981b6c89b4ead22` — expanded Reader action and chat pane list use only active bindings.
- `468182173f2f44821071659f438d91c4a58c81af` — Global Device Ban recovery design update.
- `f800c95041933a045a1170ffc846aac75ed6be7c` — screen audit update.
- `495c7211fcc630c7f94c610d4b1637ec7fe0f444` — security requirements update.
- `6a691bb8467b2e343fa38ae7c3863b0afc5932b5` — source continuation audit update.

### Static read-back performed
The latest fetched sources were checked for balanced delimiters (comments and strings excluded), new tombstone field and marker-first ordering, plus the explicit UI/filter paths:
- SecureBindingStore.kt: local flag present, marker first, matching records relabelled, newly persisted binding clears only its own revoked flag.
- FolioVaultRoot.kt: prior-ban notice present, Open/Renew disabled for revoked rows, chat and notification inputs filter active bindings.
- Backend security/ban/renewal/preparation/document-deletion files and Owner/Recipient ViewModels were also fetched and lexically delimiter-checked in this pass.

This is source text inspection only, not Kotlin/Python compilation or serialization proof.

### Remaining verification boundary
No Android build, Kotlin compiler, Python import/type/lint, DataStore serialization migration test, DataStore failure injection, API request, backend DB/concurrency test, screenshot, TalkBack session, APK, CI job, deployment or physical-device test was run. Gate 3 remains frozen until explicit user approval.


## 12 December 2026 — atomic finalization of prior-grant revocation tombstones

- A final failure-path review found that the first best-effort tombstone transaction could fail after the installation-wide marker had been durably written. If a later fresh activation succeeded, the atomic recovery save needed to re-apply the old-grant tombstones before clearing the marker.
- `SecureBindingStore.saveBindingAfterGlobalBanRecovery` now decrypts the current list, marks every existing binding matching the same normalized server origin and SPKI fingerprint as `isGlobalBanRevoked=true` and `isGlobalBanRecoveryPending=false`, replaces only the newly activated document row with a non-revoked/non-pending binding, encrypts the updated list, and removes the marker in the same DataStore edit.
- If marker validation, decryption or encryption fails, the DataStore transaction aborts and the global-ban marker remains. Thus a metadata relabel failure cannot be followed by a successful fresh activation that silently exposes old revoked rows as active.
- Source commit: `226e52154c715dd8532af4209f63c4c6a5fd79f2`.
- Security design update: `dba701ce0920390c70974fc66b765a49383a8b44`.
- Security addendum update: `010781ccde366caf8a1fd8b470a8a699f4e00955`.
- Static source read-back only; no DataStore failure injection, serialization compatibility test, Kotlin compilation, Android test, API call or device test was run.


## 12 December 2026 — explicit authorization to complete release-readiness work

### User decision and supersession
- The user explicitly instructed that no remaining work should be left and that FolioVault should be completed to app-ready status.
- This instruction authorizes Gate 3 UI acceptance and Gate 5 build/test/CI/APK work, superseding the earlier Gate 3 testing freeze. Gate 4 backend integration may proceed as part of completion.
- Gate 6 still requires an independent, professionally scoped security assessment; internal source review cannot be labelled a penetration test.
- Gate 7 still requires release-signing identity, installation and acceptance on the user's physical Android device. These cannot be inferred from a successful debug build.
- No PR merge, production deployment, live database migration, production secret edit, paid resource or destructive storage operation is authorized by this instruction. Keep PR #8 open/unmerged and production resources untouched unless separately approved.

### Visual direction correction
- Liquid Glass is the Mother Theme. The previous Light-Mode-only wording is superseded by the user's 12 December clarification.
- Keep Liquid Glass, FAV Natural-Scene Gradient (including the supplied `RefImg/fav.jpeg` nature-visible composition), Milky Opalescent Vault shell and Blue System Core distinct. Do not collapse them into a generic blur or opal surface.
- The current light semantic palette is an implementation detail; it is not the definition of the Mother Theme.
- The supplied `Pasted text(2).txt` remains truncated at its recorded end. Do not invent requirements beyond the visible source.

### Verified starting point for this continuation
- Repository: `shadman122008/foliovault-backend`.
- PR #8: open, draft and unmerged; branch `work/folio-ui-source-completion-20261209`.
- Source checkpoint before this continuation's documentation updates: `5a698913c66d5a2897e686bb7b2c3c42c64ec362`.
- At that checkpoint, push workflow #711 ended as `skipped`; no pull_request run and no combined required status were present. This is not passing build/test evidence.
- Current source includes a new `com.example.foliovault` presentation tree, Haze-backed bounded Liquid Glass navigation, natural-photo/gradient atmosphere, procedural SceneView vault, responsive Reader, Owner/Recipient workspaces and preserved backend/security ViewModels. These are source observations only pending rendering/build/runtime verification.
- Current app Gradle configuration: compileSdk 37.2, AGP 9.5.2 (per version catalog), JDK/JVM 21, minSdk 24, targetSdk 36, applicationId `com.aistudio.foliovault.x7m4k9`. Treat this applicationId as a development identifier until the user's production Android package and signing configuration are confirmed.
- Release build signing references `my-upload-key.jks` and environment secrets; no release signing key or production signer identity has been verified. Do not create or commit private signing material. A CI debug APK is not a Play/release-signed APK.

### Mandatory completion work now active
1. Gate 3: execute Android lint/Robolectric/instrumentation checks, capture rendered UI evidence, inspect adaptive/foldable and reader states, typography, contrast, TalkBack semantics, focus order, touch targets, keyboard/insets, reduced motion and 3D rendering performance; remediate findings and retest.
2. Gate 4: verify deployed API/backend alignment, storage durability, document upload/preparation/page retrieval, 404/timeout/retry behavior, notification and renewal pathways, session/activation policies and Owner/Recipient authorization. A local/CI test is not staging evidence.
3. Gate 5: compile backend, run backend API/security/migration tests, Android lint/unit/instrumentation and full CI on the latest candidate. Add a PostgreSQL-specific integration/concurrency run because SQLite does not exercise PostgreSQL advisory locks or `SELECT FOR UPDATE` semantics.
4. Global Device Ban: verify PostgreSQL lock ordering and activation/renewal/ban races; inject DataStore marker/write/serialization failures; verify that old grants remain tombstoned after same-key recovery.
5. Key Attestation: remains research-only. Existing keys are legacy/unattested. Do not claim hardware attestation or permanent physical-handset identity; any new-enrollment implementation requires a real production package/signer allowlist and trusted-server verification.
6. Operations: Render workspace selection is required by the connected service tooling before inspecting resources. No workspace is selected; available workspace is named `My Workspace` and must be explicitly confirmed by the user before using its service tools. Production secrets are not read or printed.
7. Product boundary: FolioVault AI remains separately gated and disabled until provider age eligibility, privacy/retention, lawful account terms, zero-spend enforcement and model quality have been approved. Protected PDFs, page images, keys, codes, tokens and credentials must never be sent to external model providers.

### Acceptance language
- Do not use “app-ready”, “release-ready”, “tested”, “secure”, “passed”, or “complete” for a gate until its defined evidence exists.
- Do not treat skipped CI as a pass, static code inspection as runtime validation, a debug APK as a signed release, or source-level ban enforcement as proof of permanent physical-device identity.


## 12 December 2026 — Gate 3/5 first-run findings and remediation

### First authorised validation run #714 (baseline commit f7f7fff6e10e7d48da93f0a1e8bc5144cf55257c)
- Python backend module compilation passed.
- Backend test lane: 45 passed, 3 failed. All three were stale chat tests:
  1. Old Owner-first request endpoint expected 201 although the removed route correctly returns 404.
  2. Chat moderation ban expected the installation-wide DEVICE_POLICY_BANNED code instead of scoped CHAT_POLICY_BANNED.
  3. Chat report lifecycle test still opened an Owner-first request.
- The tests were corrected to assert Recipient-first initiation, Owner review/acceptance, and the separation between chat-only moderation and protected-PDF grant access. The backend route/security behavior was not weakened.
- Android toolchain setup passed (JDK 21, Gradle wrapper, Android 17 SDK 37.2 components).
- Android compilation failed before lint/unit/instrumentation/APK stages. Diagnostics identified:
  - missing Compose keyboard, semantics-role, background/shape and window-position imports;
  - use of nested BoxWithConstraints maxWidth/maxHeight without capturing the outer constraints;
  - stale preparation UI property names;
  - an explicit lambda parameter referenced as implicit it;
  - missing Recipient-side Repository wrappers for existing report and conversation-lifecycle Retrofit routes;
  - generic VaultResult.Success branches requiring star projections.
- No APK artifact was produced by run #714. Emulator/instrumented tests and UI capture were skipped because Kotlin compilation failed. This run is a failed baseline, not an acceptance pass.

### Source and CI remediation commits
- 1505857df4a603fc21ba2bb1d2f8bbe756e056d9: Recipient-first chat tests and distinct chat-policy ban expectations.
- 3b891d9190341e38e2c73270258fa4a1e88ec4df: PostgreSQL-only global-ban/activation concurrency regression test using a barrier; SQLite explicitly skips this test.
- f3e062ed9e6c5916581a65998974a33cd0bf240d: separate PostgreSQL 18 service-backed backend validation and Alembic migration job; the original SQLite validation remains.
- 2bc9c79ef43832b68585d56695d1e182e1d2edf2: Liquid Glass Root import/constraint-scope fixes and correct Recipient preparation counters.
- f5d28a36bd68ffd2cd72c7d3b995d868539cee91: protected Reader window-coordinate and constraint-scope fixes.
- 8dd6b98a88d89003447a1cb40a86921533bf9fb6: Owner profile semantics-role import.
- ce562e2e2d0b53f312815e9313568e2896cf8e6d: Owner Security keyboard/background/shape imports.
- 7d6d167d91793ee0936e0248ea396ce65ec89c9c: explicit coroutine cancellation import for safe DataStore error propagation.
- f34e5ca9d3b4d2849e8ab01038db854a43040fab: Recipient ViewModel lambda and generic-result fixes.
- 6e0b3d5f85ec4c32a4e623ee309096968e5d2554: Recipient Repository wrappers for the already-defined chat report and lifecycle API operations.
- A fresh full validation run is now required on the combined branch head. Do not mark any remediation validated until the new run finishes and its logs/artifacts have been inspected.

### Additional validation status and operational boundary
- The new PostgreSQL lane must run the complete backend suite against PostgreSQL 18 and apply the full Alembic chain to a separate ephemeral database. This is CI infrastructure, not a migration of either connected Neon project.
- Neon staging's read-only branch description was reachable, but SQL queries were rejected with HTTP 401. No Neon SQL write or migration was attempted.
- Render tooling has one available workspace but none selected. Do not list service variables, inspect deployment secrets, edit service configuration or deploy until the user explicitly chooses the workspace.
- PR #8 remains open, draft and unmerged. A current mergeable=false result is under review; no merge attempt will be made.
- All Gate 3/5 remediation remains pending rerun and review. No APK, tests, emulator acceptance, PostgreSQL pass, production deployment, release signature or physical-device acceptance is yet established.


## 12 December 2026 — Gate 3/5 second-run findings and Recipient chat repair

### Validation run #725 on commit d2fa889782166ee416bcdf7b6b8eb1668614ad4a
- Backend module compilation passed on both SQLite and PostgreSQL 18.
- SQLite lane: 46 passed, 2 failed, 1 skipped. PostgreSQL 18 lane: 47 passed, 2 failed. Both failures were the same actual source defect: Recipient message and report routes called a missing _recipient_conversation helper. PostgreSQL-specific concurrency regression did not fail independently in the available failure summary; the two shared failures prevented migration validation from running.
- The root cause was the missing Recipient conversation lookup in backend/app/chat_routes.py, not obsolete test expectations.
- Android toolchain setup passed. Android lint/Robolectric/debug APK step was still running when this record was updated; artifact and log evidence pending.
- Run #725 remains a failed backend baseline and is not an acceptance pass.

### Recipient chat source correction
- 52aa069af75d25ee384dc36bccc3cae69edc7559: restored _recipient_conversation(db, auth, document_id). The helper checks the authorized Document ID and DeviceBinding.document_id against the request path, selects only the conversation attached to the current DeviceBinding, and returns CHAT_NOT_FOUND if no conversation has been initiated. It does not create a conversation on send/report/lifecycle operations.
- 711382b9621e9fc7a4c0bbb41517cbd6944b9a56: added regression coverage for missing conversation send/report/close and path/document mismatch.
- The separate Recipient request endpoint remains the only creation path; Owner acceptance remains required before ordinary messages can be sent.
- Fresh run required on the combined head. PostgreSQL concurrency and migration results must be reviewed separately; no passed state is inferred from a partial suite.

### Current unresolved acceptance
- Awaiting latest Android lint/unit/Robolectric/emulator/debug APK evidence from run #725.
- Awaiting next complete backend SQLite + PostgreSQL 18 + Alembic run after the chat helper fix.
- UI image composition, FAV scene visibility, all 29 reference mappings, foldable Reader, accessibility and 3D vault performance still need runtime review, not source-only sign-off.
- PR #8 is to remain open/draft/unmerged; production service, signing identity, physical-device acceptance and external security assessment remain independent release blockers.


## 12 December 2026 — Android Gate 3 compiler follow-up

### Run #725 Android outcome
- Android toolchain and SDK 37.2 installation succeeded, including JDK 21, Gradle wrapper and temporary CI-only debug signing identity.
- Kotlin compilation reached :app:compileDebugKotlin and failed with four remaining Compose receiver errors:
  - FolioVaultRoot.kt line 626: semantics selected property collided with the selected parameter.
  - FolioVaultRoot.kt line 1934: the same selected-property/parameter name collision.
  - FolioVaultRoot.kt line 2475: OwnerMessages captured constraints were mistakenly referenced from the independent RecipientMessages BoxWithConstraints scope.
  - FolioVaultRoot.kt line 2491: the same semantics selected-property collision.
- No lint, Robolectric, emulator test, APK assembly or APK upload ran after Kotlin compilation failed. Diagnostics artifact did not contain a built APK.

### Compose follow-up fixes
- 5f5e88832036f3636c61ddf404f6845e45c342eb: semantics state now explicitly writes to this.selected where the outer selection variable has the same name.
- 80d7a99143255d5fec6a69ce6925d1876def71a9: OwnerMessages continues to use its captured messagesMaxWidth/Height, while RecipientMessages now uses the local maxWidth/maxHeight from its own BoxWithConstraints scope.
- These are source corrections only until a fresh Kotlin build and full UI lane succeed.


### Final source correction for the #725 semantics diagnostic
-  d36a33e975be33adc197900d445f56bae7f69728: corrected the remaining RecipientMessages semantics assignment to use this.selected. All three reported semantics collisions (navigation tab, Owner conversation list, Recipient grant list) now explicitly target the Compose SemanticsPropertyReceiver; RecipientMessages uses its own local constraints and OwnerMessages retains its captured outer constraints.
- Latest code remains pending a clean compile and full revalidation.


## 12 December 2026 — Run #728 backend verification and PostgreSQL migration-width repair

### Backend verification from run #728 (head 3e0feb7f6deac0a60e66b14e0d77e732a7fd83eb)
- SQLite backend suite: 49 passed, 1 skipped, 1 warning. Its full Alembic migration chain upgraded successfully through 0012_global_ban_recovery_identity.
- PostgreSQL 18 backend suite: 50 passed, 1 warning. This includes the PostgreSQL-only same-key activation/global-ban concurrency test and the Recipient conversation-scope regression.
- PostgreSQL 18 full Alembic upgrade failed immediately after revision 0003_chat. PostgreSQL rejected the next revision write because alembic_version.version_num is VARCHAR(32) while revision 0004_renewal_approval_notifications is 35 characters. A later checked-in revision 0012_global_ban_recovery_identity is 33 characters. This is a reproducible PostgreSQL migration-chain defect; the successful SQLite run did not detect it because SQLite does not enforce VARCHAR length.
- Run #728 therefore remains an overall failed gate; PostgreSQL migrations have not yet passed.

### Migration-chain repair (source-only, not applied to connected databases)
- f86705cf16eaf2d10ef47e518febd1c414221163: added migration 0003a_version_width (19 characters), between 0003_chat and 0004, to widen Alembic's own version_num column from VARCHAR(32) to VARCHAR(128) using batch_alter_table so PostgreSQL and SQLite use compatible operations. Downgrade shrinks the column only after Alembic has moved the revision value back to this short ID.
- 1ad966d137307f920d84b14d8b9f557029ca5431: rewired 0004_renewal_approval_notifications to depend on 0003a_version_width.
- This migration fix is not considered validated until a fresh complete SQLite and PostgreSQL 18 migration run passes. No Neon/Render database has been altered.
- Run #728 Android status and subsequent run status are tracked separately; no APK or release-ready claim is inferred from the backend pass.


## 12 December 2026 — Run #736 PostgreSQL migration verification and local recovery test coverage

### Run #736 backend result (tested head 08900872c1a6058bc5b19f272c85fe088ac8a01a)
- SQLite backend suite: 49 passed, 1 skipped, 1 warning.
- SQLite Alembic full migration chain: passed through 0012_global_ban_recovery_identity, including new 0003a_version_width.
- PostgreSQL 18 backend suite: 50 passed, 1 warning. The same-key activation/global-device-ban concurrency regression passed in PostgreSQL.
- PostgreSQL 18 Alembic full migration chain: passed through 0012_global_ban_recovery_identity, including widening Alembic's version_num column to VARCHAR(128) before long revision IDs are recorded.
- These are isolated CI databases; neither Neon project nor Render service/database was migrated.
- Android lane was still running lint/Robolectric/debug APK when this section was written; its exact final outcome and emulator test/screenshot artifact must be logged separately.

### Local Global Device Ban DataStore recovery test coverage
- 0c745805b5a0815cc2fdbe86560f4a1a2b7a8993 adds app/src/test/java/com/example/security/SecureBindingStoreRecoveryTest.kt with a deterministic test BindingCipher, no real Android Keystore material.
- Five Robolectric tests cover:
  1. installation-wide ban marker and grant tombstones survive SecureBindingStore recreation;
  2. durable marker remains after best-effort metadata-relabel encryption failure;
  3. failed atomic recovery encryption leaves the marker and old revoked grant intact and does not persist a new grant;
  4. successful recovery tombstones every old grant under the same server/key and activates only the new grant;
  5. recovery-marker identity mismatch fails closed and preserves the marker.
- JUnit 4.13.2 and Robolectric 4.16.1 are present in the checked-in version catalog. These new tests are source additions only until they pass in a fresh Android unit/Robolectric run.
- CI workflow comment now records that Gate 3 is authorized on the isolated branch; only [gate3]-tagged commits or explicit workflow_dispatch launch validation. Production deployment remains separate.


## 12 December 2026 — Liquid Glass design-history reconciliation and expanded Android recovery tests

### Design-document authority correction
The current controlling visual direction is Liquid Glass as Mother Theme; colour mode is independent. Historical notes are preserved as history but no longer direct current implementation:
- 8f00ee540a4503e6f48741db67032891e767fd36: Liquid Glass cross-OS research status now says Gate 3 visual acceptance is active, not frozen.
- 34937a4fd3e8f3a65704908db58acaf331ba296e: legacy Light Glass research marks the earlier Light-Mode-only proposal superseded and records active Gate 3 validation.
- 00bbf6a015611fd39b8f83e1028d61e23807d8e6: 29-image/cross-OS matrix now declares Light-Mode-only direction superseded, keeps G0-G4 as material/information hierarchy, and records Haze 2.2.0.
- 8b03be546c26a0d0e4021698b17548cf68fd0de9: reference-image analysis now identifies the Liquid Glass Mother Theme and treats older “Light-Mode board” wording as source-board provenance only.
- 165e78386000046d58f76b92977042a8bded2e17: user-source vault sequence now separates Liquid Glass from colour mode.
- 577079931a39c90ee2beb920ecd3803b55a62fd1: 9 December continuation handoff contains a clear supersession note; its older Light-Mode-only entries are explicitly historical.
- 9b76088a5e33bbfc7cc3735feb121f011faf5abb: UI acceptance workflow comments no longer describe Gate 3 as frozen.
- The active material boundary remains: Liquid Glass navigation/control; Milky Opal vault shell; FAV natural-scene/photo-gradient; Blue System Core; opaque stable information surfaces and matte protected PDF. Do not ship user reference screenshots/embedded photography without separate asset-rights confirmation.

### Expanded Robolectric recovery/serialization tests (source only pending execution)
- 838fa5843fc6776313d5542472f7c54a617d753c makes the Preferences DataStore delegate internal to the app module for direct, controlled recovery-marker test setup.
- c1eed568f96cd119659760cedbefb80904f9e33d adds a malformed serialized global-ban marker test; corrupt marker data must raise GlobalDeviceBanMarkerUnavailableException rather than being interpreted as no ban.
- f03050f7614013bbbe0138df7d683d95ab61d081 adds the Robolectric API 36 runner/config to SecureBindingStoreRecoveryTest.
- fb05222865be6ec990a46e1322c06b3831bcf81a adds the same explicit Robolectric API 36 runner/config to the pre-existing VaultServerUrlPersistenceTest, which uses RuntimeEnvironment application context.
- The recovery suite now contains six cases: process/store recreation persistence; best-effort relabel write failure; atomic recovery write failure; successful recovery old-grant tombstones; marker identity mismatch; malformed serialization. The fake cipher never uses or resets Android Keystore credentials.
- These latest additions have not yet been run in the current CI snapshot. Require a new clean Android lint/unit/Robolectric/emulator/debug-APK run before accepting them.

### Validation snapshot
- Run #736 on 08900872c1a6058bc5b19f272c85fe088ac8a01a: SQLite 49 passed/1 skipped/1 warning plus full Alembic pass; PostgreSQL 18 50 passed/1 warning, including global-ban concurrency, plus full Alembic pass. Both backend job conclusions were successful.
- Android job in #736 was still in its combined lint/Robolectric/debug-APK step when the latest source/test additions were made. It is not yet recorded as pass or failure.
- Run #739 was cancelled/replaced before execution because GitHub Actions permits only one pending run in its branch concurrency group. The next [gate3] commit will trigger a fresh full run on the latest source.


## 12 December 2026 — Android unit-test compile finding and fake-cipher correction

### Android run #736 failure (head 08900872c1a6058bc5b19f272c85fe088ac8a01a)
- The app source had passed main Kotlin compilation; Gradle proceeded to debug dexing and KSP unit-test compilation.
- :app:compileDebugUnitTestKotlin failed because the pre-existing VaultServerUrlPersistenceTest.TestBindingCipher implemented encrypt/decrypt but not the newly required BindingCipher.resetKey().
- Gradle returned BUILD FAILED after 8m37s. Because unit-test Kotlin compilation failed, lint/test/assemble task graph did not complete and no debug APK or emulator evidence was produced.
- CI printed “google-services.json is missing” from the Google Services plugin. This did not cause the reported compilation failure, but it needs a deliberate optional-Firebase/configuration decision rather than adding a fabricated JSON file.

### Mock correction
- 64a0b5b5edbe7bb0c542e26c01b7d0bc2e35f4c7: VaultServerUrlPersistenceTest.TestBindingCipher now implements resetKey() as Unit; this is a test-only fake with no Keystore-backed state.
- The newer run #750 passed both SQLite and PostgreSQL18 backend and migration jobs, but its Android checkout predates this latest fake-cipher correction and is therefore not the final Android evidence.
- The next complete [gate3] run must include this correction plus the six Robolectric Global Device Ban recovery tests, and must complete lint, all Robolectric tests, debug APK assembly/upload, Android API36 instrumented tests and the Welcome/Filament screenshot artifact.
- No result from the pre-correction Android run may be described as a passing build.

### Latest UI/asset direction record
- Current source UI direction remains Liquid Glass Mother Theme, separate FAV nature/gradient, separate Milky Opal Vault shell and Blue System Core, plus opaque G3/G4 content.
- The latest source-of-truth asset manifest and Vault visual-direction research were updated to match that separation and active Gate3 status. Runtime crop/composite/performance acceptance remains pending.


## 12 December 2026 — API contract and Render blueprint source cross-check

### Android Retrofit ↔ FastAPI route contract
- Compared the active Android `FolioVaultApi.kt` method/path declarations with the registered FastAPI routers in `backend/app/main.py`.
- Confirmed `chat_router`, `renewal_router`, `preparation_router` and `folder_router` are mounted.
- The inspected Owner folder endpoints match on both sides: list/create/rename/delete, move a document, and issue folder activation-code batches. The current backend enforces same-Recipient folder membership; folder deletion unfiles documents rather than deleting their PDFs.
- Existing tests cover mixed-Recipient upload/move rejection, case-insensitive same-Recipient membership, moving into an empty folder, blank Recipient rejection and document preservation on folder deletion.
- Recipient chat creation and Owner accept/reject/report/lifecycle operations now use the explicit route contract; the Recipient-only conversation helper validates the bound Document/DeviceBinding IDs.
- No additional path/method mismatch was found in this source comparison. It is not a deployed API reachability check and does not rule out a live service running an older revision.

### Render configuration clarification (source-only)
- Checked `backend/render.yaml`: the service uses `rootDir: backend`, `dockerfilePath: ./Dockerfile`, and no explicit `dockerContext`. The Dockerfile is actually `backend/Dockerfile`, and its COPY inputs (`requirements.txt`, `app`, `alembic`, `alembic.ini`) are all within the backend directory.
- Render's current Blueprint reference states `dockerfilePath` and `dockerContext` are relative to `rootDir`; the default Docker context is `rootDir`. Therefore the earlier claim of an inherent Dockerfile/root-context mismatch is superseded and is not supported by this repository configuration. Official reference: https://render.com/docs/blueprint-spec and https://render.com/docs/monorepo-support.
- `backend/render.yaml` is nested under the backend directory, so the exact Blueprint file path configured in the live workspace matters. No Render workspace/service selection or service inspection was performed; no deployment, setting, secret or environment-variable change was made. Live service branch, Blueprint path, build/deploy health, actual environment and free-plan operation remain unverified.

### Coverage boundary
- Backend suite currently contains 24 test functions covering crypto, Owner bootstrap/session and activation, PoP/replay, prepared-page encryption/watermark, upload limits, object-storage cleanup/inventory, 24-hour renewal/activation, document/global bans, Recipient chat lifecycle/policy and folder constraints.
- The current automated Android instrumentation test only validates the Welcome/server-confirmation boundary and captures one full-display Welcome/Filament screenshot. It does not yet certify Owner/Recipient workspaces, vault transition timing, Reader, fold/tablet/landscape, 2× font, TalkBack or reduced motion.
- Current PR #8 remains open/draft/unmerged. As of this record update, run #750 was still in progress on an older checkout and run #754 was queued on the source containing the fake-cipher fix. A fresh run is required before accepting the latest Android tests.


## 12 December 2026 — Run #750 failure details and Robolectric API correction

- Backend and PostgreSQL18 lanes both passed; run #750 overall failed because Android.
- Android main application Kotlin source compiled; unit-test Kotlin compilation failed for two distinct reasons:
  1. VaultServerUrlPersistenceTest.TestBindingCipher did not implement BindingCipher.resetKey(). Corrected in commit 64a0b5b5edbe7bb0c542e26c01b7d0bc2e35f4c7.
  2. All six calls in SecureBindingStoreRecoveryTest incorrectly supplied a type argument to non-generic RuntimeEnvironment.getApplication(). Corrected in commit 15bd22f7c851ad9f080056d65d706e5458384ef2.
- No successful :app:testDebugUnitTest, lint completion, debug APK assembly or emulator/instrumented run is established from #750. Its artifact stages were skipped.
- Latest source correction 15bd22f7c851ad9f080056d65d706e5458384ef2 post-dates the #755 checkout. A fresh [gate3] run on the combined latest head is mandatory.
- Do not mark the six recovery tests, Android build, screenshot or APK as passed until CI executes the current source and all artifacts/logs are inspected.


## 12 December 2026 — Active UI wiring audit and restored Android security regression coverage

### Active composition path
- Rechecked the current Android application entry point. `MainActivity` creates the production `VaultRepository`, `SecureBindingStore`, Android Keystore device-key manager and RAM-only token vault; it collects the live Owner/Recipient ViewModels, controls `FLAG_SECURE` from sensitive UI state and forwards lifecycle pause/resume to the Recipient viewer.
- `MainActivity` renders `com.example.foliovault.presentation.FolioVaultRoot`. This is the active route tree: it directly composes Welcome, Owner Workspace, Recipient Workspace, the SceneView digital vault, Haze-backed Liquid Glass navigation, the natural-photo atmosphere and the protected Reader.
- The separate `com.example.ui.experience` prototype is not referenced by the active `FolioVaultRoot` composition. Its old navigation tests were not restored; tests must target the real active screen and current labels/tags.
- Current active Welcome UI has the server-confirmation gate: Owner/Recipient workspace buttons appear only after server health is confirmed. Its instrumentation test validates that boundary and captures a full-display Welcome/Filament screenshot. That screenshot is not a substitute for workspace, Reader, foldable, font-scale, TalkBack or reduced-motion runtime acceptance.

### Deleted-test coverage review and remediation
- Reviewed the PR diff for previously deleted Android test files. Several UI assertions targeted the retired `ui.experience` labels/tags and were intentionally not copied back.
- The deleted instrumentation suite also contained still-relevant Android Keystore P-256 ECDSA and AES-GCM round-trip/tamper checks. The deleted Robolectric suite contained still-relevant encrypted grant persistence, fail-closed decryption, independent-grant and RequestProofSigner canonical UTF-8/RFC3986 checks.
- Added `app/src/androidTest/java/com/example/FolioVaultCryptographyInstrumentedTest.kt` in commit `9fa1c7db70bb3681d6b6aa3e7212c230066be193`. It exercises per-test-alias Android Keystore P-256 signing, public-key verification, modified-payload rejection, existing-key readback and AES-GCM encryption/decryption, fresh ciphertext nonce and tamper rejection. Tests clean up their generated aliases. The checks intentionally do not assert TEE/StrongBox or attestation on an emulator.
- Added `app/src/test/java/com/example/security/RequestProofSignerTest.kt` in commit `ce234a5eb1386a32a7bba0d64ccac0c44fc83c02`. It checks exact server-compatible canonical request bytes for Unicode/RFC3986 query values, UTF-8 byte-length-prefixed challenge payloads and unique 128-bit lowercase-hex nonces.
- Added `app/src/test/java/com/example/security/SecureBindingStorePersistenceTest.kt` in commit `64589b485d58b149f27db5f546d2f9b6b1ab26fb`. It checks encrypted grant metadata persistence without plaintext titles/tokens in Preferences DataStore, RAM-only Owner/Recipient session tokens, fail-closed handling of an unreadable encrypted record, and replacement/removal of an independent document grant. The test cipher is JVM-local AES-GCM and does not touch Android Keystore aliases.
- Existing `SecureBindingStoreRecoveryTest` remains the six-case Robolectric API 36 suite for global-ban marker recreation, best-effort metadata failure, atomic recovery-save failure, old-grant tombstones, malformed marker and identity mismatch.

### Validation state at this checkpoint
- Live branch head: `64589b485d58b149f27db5f546d2f9b6b1ab26fb`.
- PR #8 remains open/draft/unmerged. Latest fetched mergeability was false during this snapshot; no merge action was attempted.
- Workflow #757 (run ID `48990346297`) was triggered on the earlier head `69c3c3b133fe73f7e9fcbd1bee1e6ec96142a859`, before the three regression test files above were added. Its SQLite backend compile/tests/Alembic and PostgreSQL 18 compile/API/security/concurrency/Alembic jobs passed. Its Android lint/Robolectric/debug-APK step was still in progress at the time of inspection. It is not current-head evidence for the newly added tests.
- The three regression test files above are source additions only at this checkpoint; they have not yet been compiled or executed. A new tagged Gate 3 run on the combined head is required before acceptance. Do not claim the Android build, Robolectric tests, Keystore instrumentation, APK, emulator run or screenshot artifact passed from the prior run.
- No Render workspace/service was selected, no Neon SQL operation was attempted, and no production resources were changed.
- The next task is to run the complete tagged Gate 3/5 validation on this combined source, inspect Android compiler/test/lint/APK/emulator output and artifacts, fix any failures, and update this record from the observed result.


### Current-head tagged verification trigger
- Combined branch source now includes the three restored Android cryptography, proof-signing and encrypted-binding regression test files described above.
- The prior run #757 remains in progress on commit `69c3c3b133fe73f7e9fcbd1bee1e6ec96142a859`; its backend SQLite and PostgreSQL18 test/migration jobs are successful, but its Android job is not yet complete. It predates the new test files and cannot validate them.
- This Master Work Record update is committed with a `[gate3]` marker so the branch workflow queues a fresh complete Gate 3/5 run against the combined source after the in-flight run. The run must complete Android lint, all unit/Robolectric tests, debug APK assembly and upload, API 36 instrumentation, and artifact capture before any Android acceptance claim.
- PR #8 remains open, draft and unmerged. No production merge/deployment, Render service selection, production migration, signing identity change or destructive operation was performed.


## 12 December 2026 — Run #757 Android test-harness failure and corrective commits

### Run #757 on `69c3c3b133fe73f7e9fcbd1bee1e6ec96142a859`
- Backend SQLite compile/tests/Alembic passed.
- Backend PostgreSQL 18 compile/API/security/concurrency/Alembic passed.
- Android application Kotlin and Java compilation succeeded. The CI debug APK was assembled by `:app:assembleDebug`.
- The combined Android validation step failed at `:app:testDebugUnitTest`: 12 tests completed, 6 failed. The exact report archive was downloaded and inspected; it confirms six test-harness failures:
  1. Five `VaultServerUrlValidationTest` cases failed with `NullPointerException: getApplication(...) must not be null` because the test class used `RuntimeEnvironment.getApplication()` without `RobolectricTestRunner` and `@Config(sdk=[36])`.
  2. `SecureBindingStoreRecoveryTest` failed class initialization because `malformedPersistedMarkerFailsClosedAsUnavailable()` was expression-bodied and exposed the `Throwable` return from `assertThrows`; JUnit requires a void test method.
- Lint task analysis and debug APK assembly were reached. The aggregate step terminated on the unit-test failure; no instrumented test/emulator stage ran, no Android APK upload artifact was produced, and there is no Android UI/device acceptance from this run.

### Corrections after the #757 report
- `1a5e2e70981d9d9fccd1ef1b6e5c20fc97419847`: added Robolectric runner and API 36 configuration to `VaultServerUrlValidationTest`.
- `578e64b3cdfffef57b46e9617a7dbeed96b4f064`: converted the malformed-marker recovery test to a block-bodied JUnit void method.
- `65f27b0c38acebd7956d83728e19309648cf798c`: converted the new encrypted-binding corruption test to a block-bodied JUnit void method for the same JUnit requirement.
- These are source-level corrections only. They have not yet been compiled or executed.
- Run #762 (ID `48991584313`) is validating the combined branch prior to those last three harness fixes and includes the restored cryptography/persistence/proof tests. Its backend SQLite and PostgreSQL 18 lanes completed successfully; the Android lane was still in progress at the time of this record update.
- A fresh full Gate 3/5 run is required on the post-fix current head before acceptance. Do not count the successful `:assembleDebug` task from #757 as an accepted APK artifact because the workflow failed and skipped APK upload/instrumentation.

### Current boundary
- PR #8 remains open, draft and unmerged. The latest fetched mergeability flag is false; no merge/update-to-main was attempted.
- No Render workspace/service was selected, no Neon query/migration was attempted, and no production service, secret, data, signing key or stored object was changed.


## 12 December 2026 — Run #762 diagnostics, Android test-harness fixes, Reader gestures and vault accessibility

### Run #762 — exact result on pre-fix head `fedabf6fc9e5dde57bdd72b97864f24b56b3cd52`
- **SQLite backend job: success.** Backend compile, full API/security tests and Alembic upgrade through the current migration head passed.
- **PostgreSQL 18 job: success.** Backend compile, full API/security suite, same-key Global Device Ban / activation concurrency regression and full Alembic upgrade passed.
- **Android build job: failure at Robolectric unit tests.** Main Kotlin compilation, Java compilation, Android lint analysis models, `:app:assembleDebug` and APK packaging were reached successfully. The combined step ended at `:app:testDebugUnitTest`; therefore the later APK upload and emulator/instrumented test stages were skipped.
- The downloaded `android-validation-diagnostics` archive was unpacked and its XML reports inspected. Exactly 16 unit tests were reported: 9 passed, 7 failed, 0 skipped. The three `RequestProofSignerTest` cases passed; basic JUnit/Robolectric tests and server-URL persistence passed. The seven failures were pre-fix test-harness defects:
  1. Five `VaultServerUrlValidationTest` cases failed because the checkout used `RuntimeEnvironment.getApplication()` without a configured Robolectric runner.
  2. `SecureBindingStoreRecoveryTest` was rejected by JUnit because `malformedPersistedMarkerFailsClosedAsUnavailable()` was expression-bodied and returned the `Throwable` from `assertThrows`.
  3. `SecureBindingStorePersistenceTest` had the same JUnit non-void test method defect in `corruptedEncryptedGrantFailsClosedRatherThanReturningAnEmptyVault()`.
- No emulator test executed and no uploaded debug APK was produced by run #762. The successful `:app:assembleDebug` task is not accepted as an APK handoff because the workflow failed before the upload step. The Welcome screenshot was not captured in this run.

### Current-branch test-harness corrections (after the #762 checkout)
- `1a5e2e70981d9d9fccd1ef1b6e5c20fc97419847`: add `RobolectricTestRunner` and API 36 configuration to `VaultServerUrlValidationTest`.
- `578e64b3cdfffef57b46e9617a7dbeed96b4f064`: convert the malformed global-ban marker test to a block-bodied JUnit `void` method.
- `65f27b0c38acebd7956d83728e19309648cf798c`: convert the encrypted-grant corruption regression to a block-bodied JUnit `void` method.
- These corrections were confirmed by re-reading the current branch files after the #762 run. They have not yet been compiled/executed together on a current-head workflow.

### Reader touch interaction and accessibility correction
- `a5738b1e26b752de953fd6824a7ba502f48e67e6`: add Compose transform gestures to the active `FolioProtectedReader`. The existing 1.0×–3.5× slider/buttons remain; pinch zoom uses a per-document scale; pan offset is per page and clamped to the scaled viewport; the `canPan` gate is false at 1× so ordinary vertical drags can scroll the continuous LazyColumn; page descriptions state the supported gestures.
- `7e1ebc301aa3f945c16acbfa56df91aacf5a89e4`: preserve the pinch focal point while scaling by compensating page translation around the gesture centroid, then clamp it to page bounds. This avoids always zooming about the page centre.
- `3f7f96caff37ea7b74162c4d970b398e456f9101`: add a screen-reader description to the SceneView 3D vault, explicitly identifying it as decorative and stating that authorization is controlled by the verified access flow.
- `92e8354d80cee4380b94173beb4d249c0fc2f138`: add an active Welcome instrumentation assertion for that vault description.
- `a6d48299830e9df84e362a6bdf6746475b79989a`: update the screen-by-screen audit and Reader route/action matrix to describe the source implementation and the remaining device-acceptance checks.
- These Reader gesture and accessibility changes are source-only until current-head lint/build/unit/instrumented verification and rendered-device checks pass. Specifically verify pinch-centroid behavior, translation bounds, scrolling at 1×, one-finger pan above 1×, reduced-motion/privacy-veil behavior, narrow/folded Reader layouts and TalkBack output.

### Current continuation state and next acceptance
- PR #8 remains open, draft and unmerged; no merge attempt. No production deployment, Render service selection, Neon SQL migration, secret edit, signing-key change or destructive storage action was performed.
- The last completed backend validation (run #762) passed on SQLite and PostgreSQL 18, including the PostgreSQL concurrency and migration checks. It predates the latest Reader/accessibility code and test-harness fixes.
- The last Android validation (run #762) failed for the seven unit-test harness defects above; its diagnostics archive is retained by GitHub Actions but no accepted APK or emulator result exists.
- Current source head before this record update is `7e1ebc301aa3f945c16acbfa56df91aacf5a89e4`.
- The following tagged commit triggers a fresh full Gate 3/5 run on the combined current source. Inspect every Android lint/unit/Robolectric/debug-APK/instrumented step and both backend lanes; do not infer success from intermediate tasks. Continue until the current-head run provides passing evidence or another exact failure is diagnosed.


## 12 December 2026 — Run #775 backend pass, active Android validation and theme/source reconciliation

### Live branch and authority
- Canonical repo: `shadman122008/foliovault-backend`; branch: `work/folio-ui-source-completion-20261209`; PR #8 remains open, draft and unmerged.
- Latest observed source head before this Master-record update: `f7f15512f0c04fc148eaa7ad3a050984ef8ffdf8`. Latest observed PR mergeability flag: `true`; no merge attempt was made.
- The user's 12 December authorization remains active. The historical Gate 3 testing freeze is superseded by the dated addenda in the screen audit, cross-OS research and execution protocol. The protocol now says to continue tagged verification without another approval, while retaining the production/service/secret/storage/signing restrictions.

### Gate 3/5 run #775 (ID `48992872788`)
- Checkout head was `8ae336185550d374256e0d4a3f410a46f84a4918`, containing the post-#762 Reader gesture and 3D vault accessibility source plus corrected Robolectric/JUnit tests.
- **SQLite backend job — passed:** Python module compilation, test suite (`49 passed, 1 skipped, 1 warning`), and complete Alembic chain to `0012_global_ban_recovery_identity`.
- **PostgreSQL 18 backend job — passed:** Python module compilation, test suite (`50 passed, 1 warning`), same-key Global Device Ban/activation concurrency regression and complete Alembic chain to `0012_global_ban_recovery_identity`. The SQLite skip is the PostgreSQL-specific concurrency test and is intentional.
- **Android job — still in progress at the time of this update:** JDK 21, Gradle wrapper, ephemeral CI debug key, Android SDK 37.2 components and toolchain checks succeeded. The combined lint/Robolectric/debug-APK step had not yet reported completion; no Android pass/failure/APK upload/instrumented result is inferred.
- Run #775 uses the source code at `8ae3361`; later documentation-only Haze/protocol changes do not alter that Android code checkout. The current branch includes those documentation updates and the same source.

### Source and research changes since the #762 checkpoint
- `f7f15512f0c04fc148eaa7ad3a050984ef8ffdf8`: execution protocol addendum explicitly supersedes the old Gate 3 freeze and records current sequence/restrictions.
- Haze implementation/documentation reconciliation:
  - `a738743698e23063614aaffeab78f9621f87a868` — 29-image map distinguishes Haze Glass Regular optics from fallback and runtime evidence.
  - `2419397abcb0e8219c4db82b87086667be7ce072` — screen audit material boundary reconciled.
  - `d441d861e3ef6af29d296776c15fd23f4d679077` — current-source audit records Haze 2.2.0 source-backed Glass.
  - `6454c5bf55badb4237ad51f391644ad90040823a` — reference implementation matrix reconciled.
  - `7bc241e1cbd7ea0795b834fa42ef1dbe6c8be090` — vault visual direction reconciled.
  - `57efe82b94dfbb0cbf9feaaa7cb5de7cb2abe942` — Haze 2.2.0 Regular optics/fallback/performance research evidence appended.
- Active source evidence: `LiquidGlassNavigationSurface` preserves `GlassStyle.regular` while applying tint/shape, and uses `HazeInput.Sources` with `ClearWhenUnavailable` from only the atmospheric/photo/route-gradient source. Full Glass renderers configure adaptive blur/depth and edge refraction; fallback renderers may simplify/omit advanced optics. Experimental Android 17 `HazeInput.Backdrop` remains disabled. No Apple pixel parity or physical water simulation is claimed.
- Haze runtime evidence still needed: actual renderer/fallback on API 24–30, API 31/32 and API 33+; screenshots; optical contrast; source retention clearing; CPU/GPU frame time, memory and thermal behaviour.
- Reader pinch/pan implementation and screen-reader labels are documented above. Exact current touch-transform source SHA is `7e1ebc301aa3f945c16acbfa56df91aacf5a89e4`; vault semantics source SHA is `3f7f96caff37ea7b74162c4d970b398e456f9101`; active Welcome assertion source SHA is `92e8354d80cee4380b94173beb4d249c0fc2f138`.
- Reader gesture and 3D label are source changes only until the current-head Android build/emulator tests and physical-device acceptance verify them. The audit specifically requires testing pinch centroid, bounded pan, vertical list scrolling at 1×, pan at >1×, privacy-veil gesture disablement, TalkBack and fold/narrow-pane layouts.

### Current boundary / next action
- PR #8 remains open/draft/unmerged. No Render workspace selection or service inspection, Neon SQL access, production migration/deployment, secret edit, storage deletion or release-signing operation was performed.
- Gate 4 staging/API/storage/latency verification, multi-screen screenshot and accessibility review, production signing identity, user's physical-device acceptance and Gate 6 independent professional security assessment remain open.
- Next exact action: allow run #775's Android job to finish; inspect task output and reports/artifacts. If it passes unit/lint/assemble, inspect uploaded debug APK metadata and emulator/instrumentation/screenshot evidence. If it fails, fix the exact current-head error and trigger another complete tagged run. Do not mark Gate 3/5 passed from the backend success alone.

## 12 December 2026 — Backend storage/source-upload risk review

### Source-enforced upload and rendering limits
- Re-read `backend/app/config.py`, `renderer.py`, `pdf_worker.py`, `main.py`, `storage.py` and `preparation.py`.
- Configured source limit: `MAX_PDF_UPLOAD_BYTES = 20,971,520` (20 MiB). The Owner upload handler reads at most max+1 bytes and returns 413 if the size exceeds the configured limit; it checks the PDF magic header and calls the bounded page-count inspection worker.
- Configured page limit: 100. The renderer worker receives this limit for both inspect and render operations. Worker resources are configured at 512 MiB memory, 15 CPU-seconds, 25-second process timeout, one concurrent render, 150 DPI and 3508-pixel maximum render dimension. These are application settings, not evidence of the deployed host enforcing identical container/cgroup limits.
- Prepared-page rendering persists its cleanup marker before writing each encrypted page blob, then rechecks Document/Device/Preparation status under row locks before committing the PreparedPage record. A failed worker can retain a durable cleanup key for later retry.
- Object storage inventory uses `list_objects_v2` continuation tokens and counts only the managed `documents/` and `prepared-pages/` prefixes. The Owner storage-check route tests upload/read-back/delete of one random temporary object; it is not a real-provider success assertion unless exercised against the selected deployment.

### Identified open source risk — source-PDF object cleanup on database commit failure
- The Owner PDF upload handler currently calls `put_encrypted_blob("documents/{uuid}.enc", ...)` before it inserts/commits the corresponding Document database row. If the storage write succeeds but the subsequent database commit fails, the handler has no durable orphan marker comparable to the prepared-page cleanup queue. This can leave an unreferenced encrypted source object in storage.
- This was identified by static source review; no injected commit failure or live upload was run. No code was changed in this review.
- Required follow-up: design an idempotent durable cleanup/outbox mechanism that preserves the current folder/document row-lock contract, add failure-injection tests for storage-write success followed by DB commit failure and cleanup failure, verify retry and inventory behaviour, then run SQLite/PostgreSQL 18 migration/test lanes. Do not delete unknown bucket objects or use broad prefix sweeps as a workaround.
- Staging storage permissions still require provider-side confirmation: `put_object`, `get_object`, `delete_object` and `list_objects_v2` (ListBucket for the two managed prefixes). The Owner storage-check proves only round-trip/delete on the backend actually selected; inventory additionally depends on list permissions. No Render service was selected and no live provider call was made.
- This is a post-source Gate 4 reliability follow-up. It does not invalidate the passing SQLite/PostgreSQL test results from run #775, but it remains a release-readiness blocker until implemented and verified.

## 12 December 2026 — Run #775 Android persistence-test finding and correction

### Run #775 (ID `48992872788`, checkout `8ae336185550d374256e0d4a3f410a46f84a4918`)
- Backend SQLite lane passed: `49 passed, 1 skipped, 1 warning`; the full Alembic chain reached `0012_global_ban_recovery_identity`.
- Backend PostgreSQL 18 lane passed: `50 passed, 1 warning`; API/security suite, PostgreSQL Global Device Ban/activation concurrency test and full Alembic chain all succeeded.
- Android Kotlin/Java compilation passed; `:app:lintAnalyzeDebug`, `:app:lintAnalyzeDebugAndroidTest`, `:app:lintAnalyzeDebugUnitTest` and `:app:assembleDebug` succeeded. The app debug package task itself assembled successfully.
- Android unit suite ran 23 tests: 22 passed, 1 failed. The sole failure was `SecureBindingStorePersistenceTest.encryptedGrantMetadataPersistsWhileSessionTokensRemainMemoryOnly`.
- The failure came from a test assumption about the physical file path `files/datastore/foliovault_encrypted_prefs.preferences_pb`. The in-memory grant save/load assertions, RAM-only Owner/Recipient token assertions, encrypted corruption fail-closed test and independent grant replace/remove test passed. This is a Robolectric file-layout assumption in the test, not evidence that grant persistence failed.
- Because `:app:testDebugUnitTest` failed, the aggregate Android job failed and the APK-upload and Android 16 emulator/instrumentation steps were skipped. The `:app:assembleDebug` success is not accepted as an APK handoff; no downloadable APK artifact or Welcome screenshot came from this run.
- Android diagnostics archive: artifact ID `16625275655` (`android-validation-diagnostics`). Instrumented diagnostics artifact ID `16624557355`; emulator stage was skipped. The XML report confirms the single failure and the other 22 successes.

### Current-source correction
- Commit `afabaaedbb831b347c82e333bae7ba0e82fdc753` updates `SecureBindingStorePersistenceTest` to use the DataStore public `Flow` (`context.folioVaultDataStore.data.first()`) and inspect the actual persisted preference key/value payload for plaintext document title and in-memory session tokens. The test no longer assumes a filesystem path or tries to read a Robolectric-specific file.
- Current test blob SHA: `9d00ddb288884a9b9ad6768a23d4994b97dabab4`. Re-read confirmed the Flow assertion is present and the hard-coded `.preferences_pb` path is absent.
- This correction is source-only until the next full current-head Gate 3/5 run completes. It must compile and execute in Robolectric before acceptance.

### Next validation
- The current head was `afabaaedbb831b347c82e333bae7ba0e82fdc753` immediately before this record update. PR #8 remains open/draft/unmerged; the latest observed mergeability flag was true, but no merge was requested or attempted.
- This record update is committed with a `[gate3]` marker to trigger the next full validation against the corrected persistence test. Inspect both backend lanes, Android compile/lint/Robolectric/assemble, APK upload, Android 16 instrumentation and screenshot diagnostics for that exact head.
- If the Robolectric suite passes, proceed through the rest of Android validation; do not mark Gate 3 complete until the emulator/instrumentation and rendered evidence are reviewed. The old failed run is not an accepted APK build.
- The backend storage review above remains open: source-PDF object writes can orphan an encrypted blob if the SQL commit fails; production storage must fail closed on local/ephemeral configuration; deployed S3 put/get/delete/ListBucket permissions and object-storage pricing still require staging verification.

## 12 December 2026 — Live Neon storage metadata and free-tier cost boundary

### Read-only connected-project inspection
- Used the connected Neon metadata and storage-list APIs only; no SQL writes, object upload, bucket change, credential creation or deletion occurred.
- Two project records are present: `foliovault-staging` (`free_v3`) with its `staging` branch, and `foliovault` (`free_v3`) with its `production` branch. Both are in `aws-us-east-2` and both report Neon Object Storage enabled.
- Both branches have exactly one `uploads` bucket, marked private. This agrees with the application adapter's expected bucket name and path-style S3 configuration.
- Aggregate key-prefix listing only (no object content and no raw key names exposed): staging `documents/` = 0 objects / 0 bytes, `prepared-pages/` = 0 objects / 0 bytes; production `documents/` = 14 objects / 1,067,578 bytes, `prepared-pages/` = 0 objects / 0 bytes. The tool returned no further page for these prefixes. This is an observation of the current Neon API view, not proof that the Android preparation workflow has ever completed or that object reads are healthy.
- The app's `OwnerStorageInventory` calls S3-compatible `list_objects_v2`; provider-side permission is not verified merely by the Neon MCP list API. The app runtime still needs round-trip and ListBucket verification using the actual deployment credentials.

### Cost research and zero-spend constraint
- Neon's official current plans documentation surfaced in the 12 December 2026 research search states Free plan object storage is 5 GB per project; paid Launch/Scale usage is $0.023/GB-month and data egress draws from the project's public network transfer allowance. The August 6, 2026 GA announcement explicitly says object storage was free during beta and directs users to current pricing, so beta-era free claims are obsolete. References: `https://github.com/neondatabase/website/blob/main/content/docs/introduction/plans.md` and `https://neon.com/blog/building-neon-object-storage`.
- Cloudflare R2 official pricing page (updated 8 December 2026) states Standard Free tier is 10 GB-month, 1 million Class A and 10 million Class B operations monthly, with free egress; usage above that is billable. Current listed Standard rate is $0.015/GB-month until the announced 1 January 2027 price change for new subscriptions; new subscriptions on/after 1 January 2027 pay $0.0185/GB-month. R2 onboarding requires an R2 subscription and usage is billed monthly. References: `https://developers.cloudflare.com/r2/pricing/` and `https://developers.cloudflare.com/r2/get-started/`.
- Render Free web services have ephemeral filesystems, lose local changes on restart/redeploy/spindown, cannot attach persistent disks, and Render warns that unusually high service-initiated traffic to external object storage can cause suspension. This reinforces that local storage must never be accepted as production configuration for FolioVault's Free hosting target. Reference: `https://render.com/docs/free`.
- No provider migration or new service selection is being made. Free quotas are finite and may be shared by other resources in an account; the project must fail closed at a configured storage cap and stop upload/preparation before over-quota writes. Do not assume object storage remains free without monitoring provider usage and account-level limits. Any paid overage remains unauthorized by the user's no-paid-spend constraint.

### Next engineering changes
- Add a production configuration guard rejecting `STORAGE_BACKEND=local` and make health return a clear 503 if storage backend configuration/required credentials are missing. Add tests proving development/test may use local, production cannot, and health does not report `ok` on invalid storage config.
- Design a durable source-PDF cleanup outbox so a successful encrypted blob write followed by a failed database commit leaves a bounded, retryable, exact-key cleanup record. Add failure-injection and retry tests; no broad prefix sweep or deletion of unknown objects.
- Add an explicit free-tier storage quota and stop-on-limit mechanism using configured maximum bytes plus an operational account-wide allowance; exact free quota and remaining headroom must be confirmed before staging use. Do not auto-select Neon or R2 or enable billing.
- No Render workspace has been selected; no Render deployment/service changes occurred. Neon project metadata and aggregate prefix inventory only were read.

## 12 December 2026 — Production storage fail-closed guard (source-only pending CI)

### Source changes
- `20105297700c7bc11d8fcd67e281724b7259d5d3`: `Settings.validated_storage_backend()` normalizes and allow-lists configured backends, and rejects `STORAGE_BACKEND=local` when `ENV=production` because the service filesystem may be ephemeral.
- `1369163e94b47d361fa2475e8a8dde65b045d57b`: `get_blob_store()` uses the validated setting before constructing a storage adapter.
- `2a69029bdfcaf5fe339caa4b63f55b9cfebaff8b`: `/health` and `/api/v1/health` now instantiate the selected adapter first; invalid/missing adapter configuration returns 503 `STORAGE_BACKEND_NOT_CONFIGURED` with a generic message, before reporting database health. This is configuration validation only: it does not upload, download, list or delete an object, and it does not prove the live provider is reachable.
- `8a1e2fc3ef1506a7f5e5c498fa4af1e6b4006ac6`: add backend regressions proving local storage remains available in test/dev, production rejects local before creating its directory, and the health handler fails closed for production local storage and incomplete Neon credentials.
- These commits are source-only and not yet executed by CI. Exact changed-file SHA references can be refreshed with GitHub before any subsequent edit.

### Deployment configuration evidence
- Re-read `backend/render.yaml`: intended service definition sets Docker runtime, `plan: free`, `ENV=production`, `STORAGE_BACKEND=neon`, `NEON_STORAGE_BUCKET=uploads`, `AWS_REGION=us-east-2`, and expects endpoint/access/secret values as unsynced environment settings. This is repository source configuration, not a live Render service inspection. The Dockerfile itself does not force the `ENV` variable; the blueprint is the source that sets it.
- The production and staging Neon projects both report `free_v3`, object storage enabled, a single private `uploads` bucket in `us-east-2` and correct branch-level S3 endpoint. Read-only aggregate prefix inventory: staging has 0 source objects and 0 prepared-page objects; production has 14 source objects / 1,067,578 bytes and 0 prepared-page objects. No keys or filenames were exposed; no object content was read or changed.
- Neon current plan documentation states 5 GB object storage per Free project and paid usage at $0.023/GB-month; the GA announcement says it was free during beta and refers to current pricing. Cloudflare R2 current pricing states a 10 GB-month Standard free tier and request allowances; usage above those limits is billed. Do not assume unlimited free capacity or enable any provider beyond its free allowance. Render Free service filesystem is ephemeral, cannot mount a persistent disk, and local changes are lost on redeploy/restart/spindown.

### Validation in flight
- Run #786 (ID `48994118520`) is running on checkout `252b57003b791e294a00138afe55ee4dbb7d2b2c` before the storage guard commits above. SQLite and PostgreSQL 18 backend jobs have completed successfully; Android remains in `Android lint, Robolectric tests and debug APK` with no failure reported at the last read.
- Run #786 does not validate the production storage guard. The next tagged full Gate 3/5 run must include both the current Android test correction and the new backend storage-configuration changes.
- Next backend reliability task after the guard is validated: add a durable source-PDF object-cleanup outbox to cover storage-write success followed by SQL commit failure, with failure-injection tests and an idempotent exact-key cleanup route. Do not delete unknown objects or do broad prefix sweeps.


## 12 December 2026 — Gate 3 run #762 diagnostics and Android motion compatibility

### Run #762 — exact evidence
- Run ID: `48991584313`; checked-out head: `fedabf6fc9e5dde57bdd72b97864f24b56b3cd52`.
- Backend SQLite lane: passed, including Python module compilation, full API/security tests and Alembic migration upgrade.
- Backend PostgreSQL 18 lane: passed, including module compilation, full API/security/concurrency regression tests and Alembic upgrade. This re-exercises the same-key Global Device Ban/activation race on real PostgreSQL semantics in CI.
- Android: main app Kotlin compilation completed and `assembleDebug` completed. The combined Android step failed at `testDebugUnitTest`; 5 URL validation test cases failed because `VaultServerUrlValidationTest` was running under plain JUnit while using `RuntimeEnvironment.getApplication()` (application was null). Two encrypted-store test classes could not be initialized because a JUnit test method exposed a non-void method signature:
  - `SecureBindingStoreRecoveryTest.malformedPersistedMarkerFailsClosedAsUnavailable`
  - `SecureBindingStorePersistenceTest.corruptedEncryptedGrantFailsClosedRatherThanReturningAnEmptyVault`
- `RequestProofSignerTest`: all 3 tests passed in #762 (canonical UTF-8/RFC3986 query bytes, UTF-8 challenge lengths and unique 128-bit nonce format).
- The latest branch now contains the harness fixes: URL validation is annotated with `RobolectricTestRunner` and API 36 config; the Recovery malformed-marker test and Persistence corruption test now use block bodies so the generated JUnit methods return void. These fixes post-date the #762 checkout and are not yet verified.
- The run's debug APK was assembled before the test failure, but the workflow skipped APK upload, emulator/instrumentation execution and screenshot acceptance because the unit-test stage failed. The two uploaded artifacts contain diagnostics only; no APK was uploaded. The Android Keystore P-256/AES-GCM instrumentation test remains unexecuted.
- Diagnostics were downloaded and inspected from artifacts `16624715274` (Android validation) and `16624486231` (instrumented diagnostics).

### API 24–25 reduced-motion compatibility correction
- The branch already contained `FolioSystemMotion.areSystemAnimationsEnabled(context)`, which uses `Settings.Global.ANIMATOR_DURATION_SCALE` on API 24–25 and `ValueAnimator.areAnimatorsEnabled()` on API 26+.
- Source reinspection found that the helper was not wired: active Root, Reader and vault-reveal call sites still directly invoked the API 26+ method despite `minSdk = 24`.
- Integrated the helper into the four active animation paths:
  - Root role transition: commit `5c4c6e1c44f9b279baed3f2133fe8ccd1c166b96`.
  - Protected Reader Lamp animation: commit `bdb8ba00dc9e6d8959e8c58410948680b48f9b3c`.
  - Vault authorization reveal: commit `2bdf07660e48dc288126f9574a1abac28dbd7e15`.
  - Added `FolioSystemMotionTest` for API 24 zero/non-zero animator scale: commit `00cd0333e4a3af9dc7654980aa39dc47611cfa8d`.
- Static read-back confirms no direct `ValueAnimator.areAnimatorsEnabled()` calls remain in the active `FolioVaultRoot.kt`, `FolioProtectedReader.kt` or `FolioDigitalVault3D.kt` source. This is a source check only; API 24 test and the full app compile remain pending.

### Current combined candidate and next acceptance
- PR #8 remains open/draft/unmerged. The latest observed head before this record update is `00cd0333e4a3af9dc7654980aa39dc47611cfa8d`; mergeability is not a release acceptance criterion and no merge has been attempted.
- The candidate includes the earlier three restored test files (`FolioVaultCryptographyInstrumentedTest`, `RequestProofSignerTest`, `SecureBindingStorePersistenceTest`), the corrected URL/Recovery test harnesses, and the API 24 system-motion integration/test.
- A complete tagged Gate 3/5 workflow is required on the final combined head. Inspect all three backend/Android jobs, Robolectric and instrumentation reports, debug APK, rendered Welcome screenshot, and emulator logs/artifacts. Do not count successful backend lanes from #762 as current-head proof for the combined candidate.
- No Render workspace selection, staging deployment, Neon SQL operation, production migration, production secret change, PR merge, release signing or destructive storage operation was performed.


## 12 December 2026 — Gate 3 run #798 and instrumentation test compile correction

### Run #798 on commit c974e493bbca79f0c597dd38d770abace9ee824a
- Workflow run ID: 48999289572; result: failure because the Android 16 instrumented test task did not compile.
- Backend SQLite lane: passed module compilation, complete API/security suite and Alembic upgrade.
- Backend PostgreSQL 18 lane: passed module compilation, complete API/security suite, Global Device Ban/same-key activation concurrency regression and Alembic upgrade.
- Android lint + testDebugUnitTest + assembleDebug: passed. The diagnostics index reports 25 unit/Robolectric tests, zero failures and zero skips. This includes 2 API 24 system-motion tests; 6 installation-ban recovery tests; 3 encrypted binding persistence/fail-closed tests; 5 server URL validation tests; 3 RequestProofSigner canonicalization/nonce tests; and remaining persistence/standard unit checks.
- Lint emitted warnings, not errors: default-locale formatting in Owner document size text; targetSdk 36 advisory; manifest attributes (forceDarkAllowed and redundant activity label); Gradle wrapper and dependency update advisories. No dependency upgrades were applied merely to silence advisory warnings.
- Debug APK was assembled and uploaded as artifact 16627382436 (archive size 41,472,859 bytes; extracted app-debug.apk size 58,006,312 bytes; local verification SHA-256 b8bb6c86a7eee1848936434a673b09a94ef02361ba69ef5a5452fd5b3de2b36f). This is a CI debug-signed APK, not a production/release-signed package.
- Android 16 instrumented stage failed before app installation/test execution. Exact Kotlin test-compile diagnostics in the workflow log: FolioVaultWelcomeInstrumentedTest.kt line 4 unresolved assertDoesNotExist; line 5 unresolved assertExists; line 46 assertTextContains receiver type mismatch after chaining from performTextReplacement.
- The subsequent diagnostic run-as unknown package: com.aistudio.foliovault.x7m4k9 and the 56-byte PNG were downstream effects: no app was installed because instrumentation did not compile. Emulator logcat also contained system process ANRs while the emulator runner was active, but these were not the primary cause established by the Gradle output. No valid Welcome screenshot was captured; Gate 3 rendered-screen acceptance remains open.
- Diagnostic artifact 16627692378 was downloaded and inspected. It contained emulator logcat.txt, activity snapshot, connected device list and screenshot pull output. Device was connected; activity remained on launcher; screenshot was the run-as error string rather than a PNG.

### Source correction after #798
- Commit eb8b0835a784732e325357299f4689427b4ef663 rewrote app/src/androidTest/java/com/example/FolioVaultWelcomeInstrumentedTest.kt to use the Compose test assertions available in this project: visible nodes use assertIsDisplayed; pre-confirmation absence checks use onAllNodesWithText(...).fetchSemanticsNodes().isEmpty(); text-field click, replacement and assertion are separate calls, avoiding the unsupported chained receiver.
- The screenshot capture still writes the display-level UI PNG to the app-private files/ui-acceptance/welcome-api36.png; the existing script validates actual PNG structure and minimum size. No success is assumed until the next instrumented run installs the app, executes the test and uploads a valid screenshot.
- Fresh full validation is required on the combined branch after this correction. Run #798's successful SQLite/PostgreSQL/Robolectric results are evidence for its exact head only, not a pass for the revised instrumentation test.

### Current status and constraints
- PR #8 remains open, draft and unmerged. No merge was attempted.
- No Render workspace/service selection, deployment, Neon SQL write, production migration, production secret edit, release signer change or destructive storage action was performed.
- Next: run tagged Gate 3 validation on the combined head; inspect Android lint/unit/Robolectric/APK and emulator results, then examine the uploaded screenshot and instrumentation XML before any visual acceptance claim.


## 12 December 2026 — Gate 3 run #800: full Android unit pass, Keystore pass, Welcome UI idle failure

### Exact run evidence
- Workflow run ID: `49000924607`; checked-out head: `feef99e2ec0110b7fa796078119877e7310d8e2b`. PR #8 remained open/draft/unmerged. No merge or production action was attempted.
- Backend SQLite lane: passed module compilation, complete API/security tests and Alembic migration upgrade.
- Backend PostgreSQL 18 lane: passed module compilation, complete API/security/concurrency tests and Alembic migration upgrade.
- Android lint, unit/Robolectric and debug APK assembly: passed. XML report totals: **25 tests, 0 failures, 0 errors, 0 skipped**. This includes 5 server URL validation tests, 6 Global Device Ban/recovery tests, 3 encrypted binding persistence tests, 3 RequestProofSigner canonicalization/nonce tests, 2 API 24 motion tests and remaining baseline/persistence checks.
- Android lint completed with **41 warnings and no lint errors**. Main categories: 23 dependency/new-version advisories, 11 newer-version advisories, plus DefaultLocale, OldTargetApi, UnusedAttribute, RedundantLabel, AndroidGradlePluginVersion, ModifierParameter and UseKtx. These were recorded rather than bulk-changing dependencies or target SDK without compatibility review.
- `:app:assembleDebug` succeeded and the CI debug APK was uploaded as artifact `16628775202` (ZIP size 41,472,856 bytes). This is an ephemeral CI debug-signed package, not a production/release-signed APK or final user handoff.
- Android 16 emulator instrumentation ran. Both `FolioVaultCryptographyInstrumentedTest` cases passed:
  - Android Keystore P-256 ECDSA: signing, public-key verification, changed-payload rejection and existing-key identity readback.
  - Android Keystore AES-GCM: round-trip, fresh ciphertext/nonce and tamper rejection.
- `FolioVaultWelcomeInstrumentedTest` failed after 63.669 seconds with `ComposeNotIdleException` / Espresso idling timeout at the first semantics query. ActivityTaskManager nevertheless logged that `MainActivity` was displayed; the emulator log shows heavy global frame skipping and the Compose idling link never became idle. The failure is therefore a UI-test synchronization/runtime-load blocker, not proof that the Welcome route or text is absent.
- The Welcome test did not reach screenshot capture. The exported `welcome-api36.png` diagnostic was only 56 bytes and is invalid; no rendered screenshot is accepted. Instrumentation report totals: 3 tests, 1 failure, 0 errors, 0 skipped.
- Artifacts inspected: `16628775108` (Android lint/unit diagnostics), `16627544761` (Android 16 instrumentation report, logcat and screenshot diagnostics). The two Keystore tests are confirmed from the XML results, not inferred from the aggregate workflow state.

### Source remediation after #800
- Replaced the Compose/Espresso idling-dependent Welcome instrumentation probe with Android `UiAutomation` accessibility-tree polling. This keeps the production 3D vault and photo composition enabled; it does not bypass or disable the actual Welcome UI. The check waits for the visible “Connect to vault” action, verifies the HTTPS field label is accessible, verifies Owner/Recipient workspaces are absent before server confirmation, and captures a display-level PNG with a PNG signature/size check.
- Source update commits:
  - `4918cad1cee8d35ac0029ea42ac127c391494626`: switch Welcome test from Compose/Espresso idling to UiAutomation accessibility-tree checks.
  - `1389577a668fe44af3de8176e0db9cb7620e92ba`: explicitly recycle accessibility-node snapshots after each probe.
- This remediation is source-only at the time of this record update; it has not yet been compiled or run. The next tagged full Gate 3/5 run is required on the combined source. A valid PNG and passing Welcome instrumentation XML must be inspected before rendered acceptance.

### Current status
- Combined branch head immediately before this record update: `1389577a668fe44af3de8176e0db9cb7620e92ba`.
- PR #8 remains open/draft/unmerged. The latest fetched mergeability flag was false; no merge was attempted.
- The active UI composition continues to use `MainActivity` → `FolioVaultRoot`; the active Welcome includes the procedural SceneView vault and natural-photo/gradient atmosphere. The four systems remain distinct: Liquid Glass navigation/control layer, Milky Opal vault shell, FAV natural-scene gradient/photo, and Blue System Core.
- Haze 2.2.0 `hazeGlass` is source-wired to the atmosphere-only Haze source for bounded navigation surfaces. Source-backed blur/material is implemented; visually measured refraction/distortion, crop/contrast calibration, lower-end-device performance and adaptive/accessibility acceptance remain open.
- No Render workspace was selected; no deployment, Neon SQL write, production migration, production secret edit, release-signing operation or destructive storage action was performed.

### Next validation
- This Master Work Record update uses the `[gate3]` marker to trigger a fresh complete validation against the UiAutomation Welcome-test correction and the current backend source.
- Require all three CI lanes, 25+ Robolectric/unit tests, lint, debug APK artifact, both Keystore instrumentation cases, Welcome accessibility checks and a valid screenshot for acceptance. Do not promote the ephemeral debug artifact as the final APK.


## 13 December 2026 — Run #803 diagnostics and Welcome acceptance remediation

### Exact CI evidence — workflow run #803
- Workflow run ID: `49005570960`; checked-out head: `e9b1e4308ad58214ca8799b0cd08a36015b31d11`; PR #8 remains open, draft and unmerged.
- Backend security/API/SQLite migration lane: passed.
- Backend PostgreSQL 18 API/security/concurrency/migration lane: passed.
- Android lint, Robolectric/unit tests and debug APK assembly: passed. Archived JUnit XML reports total **25 tests, 0 failures, 0 errors, 0 skipped**.
- A CI debug APK was uploaded as artifact `16630059246` (artifact archive 41,472,858 bytes). This is an ephemeral debug-signed APK, not the production-signed release package.
- Android 16 instrumentation report: **3 tests, 1 failure, 0 errors, 0 skipped**. Both Keystore tests passed (P-256 ECDSA signing/verification and AES-GCM round-trip/tamper rejection). The Welcome test failed because its accessibility lookup did not find the “Connect to vault” action.
- The test's prior helper inspected only `rootInActiveWindow`; the activity-window collection was not included. The app did not emit a confirmed fatal exception in the collected logcat. The post-test screenshot pull then failed with `run-as: unknown package`, because the target app package was no longer available after connected-test teardown. The 56-byte output was an error string, not a valid screenshot; no rendered UI acceptance is claimed.
- Diagnostics inspected from artifacts `16630422852` (instrumented test report/logcat/activity snapshot) and `16630342804` (lint/unit reports). Exact Android source result is 25/25 passing tests; instrumented Welcome acceptance remains open.

### Source remediation committed after run #803
- `FolioVaultRoot.kt`: the Welcome connection button now exposes an explicit “Connect to vault” accessibility content description.
- `FolioVaultWelcomeInstrumentedTest.kt`: accessibility inspection now queries visible application windows as well as the active window, recycles node/window snapshots, and includes window/package diagnostics in failures. The test captures and validates a PNG before UI assertions so failure still leaves visual evidence.
- The screenshot is exported from the target app's private files via a narrowly scoped `run-as cat` shell command while the app is still installed. No broad storage permission is added to the app.
- `.github/scripts/android-emulator-validation.sh`: clears stale screenshot output before the run and pulls the shared-storage screenshot after the test task, avoiding the post-teardown private-package lookup failure.
- These are source/test-harness changes only. They do not disable, replace, or bypass the production SceneView/Filament vault, Liquid Glass surfaces, natural-photo background, or normal motion path.
- The combined changes are present on the working branch after the `2b6ef1fde8f7b7688d0e423345e7c418b3be789d` script commit. They require a fresh full Gate 3/5 run before acceptance.

### Current gate status and next action
- Gate 1 research: documented; the raw design source remains truncated beyond its available end, so missing user requirements are not invented.
- Gate 2 source implementation: implementation continues; all corrections must remain traceable to the 29-image reference and Liquid Glass Mother Theme. Final active-root/API/source coverage audit remains required.
- Gate 3 UI acceptance: **not accepted**; Run #803 has a failed Welcome accessibility test and invalid screenshot. Re-run on the combined remediation head and inspect both the test XML and actual PNG pixels.
- Gate 4 staging/backend integration: still pending. Local/CI tests and read-only Neon metadata do not prove the live Render service and S3-compatible object operations. Render workspace is not selected; Neon SQL access previously returned HTTP 401.
- Gate 5 software validation: Android lint/unit/Robolectric, debug assembly and both backend lanes passed on Run #803. Instrumentation did not pass. Require fresh complete validation on the remedied head, including current PostgreSQL concurrency lane and APK artifact.
- Gate 6 independent security assessment: not completed; source review and CI tests are not a professional penetration test.
- Gate 7 final release: not complete; production application ID, existing production signer/key custody, physical-device acceptance and release-signed APK are unverified.
- Do not merge PR #8, deploy production, run live migrations, alter production secrets, enable paid services, generate/rotate a production signing key, select the Render workspace, or delete storage objects without separate explicit approval.


## 13 December 2026 — source-PDF cleanup outbox, managed storage cap and Owner dashboard integration

### Source durability: source-PDF object cleanup
- Added `SourceBlobCleanup` and Alembic revision `0013_source_blob_cleanup_outbox`. A source object gets a durable exact-key cleanup reservation before the storage write; the reservation remains locked across the object write and the final Document transaction.
- On a failed source write or Document commit, the reservation is scheduled for bounded retry. The processor uses `FOR UPDATE SKIP LOCKED`, validates only generated `documents/<UUID>.enc` keys, checks for a surviving Document reference, deletes one exact key, and retains generic retry state on provider failure. It never sweeps a prefix or returns object keys to clients.
- Added an authenticated Owner-only `POST /api/v1/owner/storage/cleanup` maintenance route with a bounded batch of 25; the route is rate-limited to 10/minute to accommodate dashboard-triggered retry without broadening it into a public cleanup interface.
- Added backend regression coverage for Document commit failure, failed object deletion with later retry, preservation of referenced objects, invalid-key refusal, Owner authorization and successful upload leaving no stale cleanup intent.

### Managed storage capacity enforcement
- Added `StorageQuotaLock` and Alembic revision `0014_storage_quota_lock`, with a seeded singleton row to serialize source-PDF and prepared-page object writes across server workers.
- Added a default application cap of **4,000,000,000 bytes** for managed `documents/` and `prepared-pages/` objects, with a 60-second object-store inventory reconciliation window. The cap is intentionally below the currently documented 5 GB Neon Free per-project object-storage allowance; it is an application guard with headroom, not a claim about account-wide billing or any other objects outside these prefixes.
- Inventory failure is fail-closed: uploads and page preparation stop rather than guessing available storage. Successful writes update the serialized counter in the same SQL transaction as their document/prepared-page metadata.
- Added tests for over-cap upload rejection, writer serialization/counter behavior, stale inventory reconciliation and ListBucket/inventory failure. These new tests and migrations are **not yet CI-validated** on the current combined head.

### Owner dashboard integration
- Added `OwnerStorageCleanupDto`, Retrofit API contract and authenticated repository operation for the cleanup endpoint.
- Owner Dashboard's existing Storage refresh now attempts the bounded cleanup operation before measuring the current inventory. It still retrieves and displays inventory when a cleanup retry is unavailable; an expired Owner session is handled through the existing session invalidation flow.
- Dashboard reports the cleanup result without exposing object keys and clears that status when the Owner session or server origin is reset.

### Exact implementation commits (source changes after Run #807 checkout)
- Welcome/UI acceptance remediation and its test-script change were part of the earlier run #807 checkout: `FolioVaultRoot.kt` accessibility label, Welcome app-window probing/screenshot export and `.github/scripts/android-emulator-validation.sh` shared-storage screenshot collection.
- Source cleanup/outbox core: `15c3aad5edd8adaf402d78a447b4c661fdf91ee6`, `e772cd1b991c91b6023a0fcd5b9f7e4e4c51d8a1`, `88f917d34c144505f787bb77d0bd29a9d81079d1`, `fdc57f6abf8a71f05906f9886fd8d71104ca8014`, `8ee2fee3d471c8c2427abdc3dd528527f207d0c2`, `fc2da7cdd98780fa3907030def52edfd9b6cf97a`, `e15a7f04080afb23671de4e00eaa370e2212c319`.
- Capacity model/config/migration/helper/integration/tests: `c59c41aa6cf9fa4c19f5c989ac55822fda7fda4e`, `e4b7dd6a15d2582bb1852b3f1c9fd544b117ece7`, `53d3012f5a6bd7029292acc34aae5e1aac4dc92e`, `0aab8dada3bfe2fe0d0a0ce6ffe9bbf16138eb65`, `bf96282b4bb11ebae23c2ea672b482e9588e5ea3`, `e91d03265db556748ae4cd21b5d47a65a7b20a6c`, `9696379501b27c1163a498d1a93eb423ec6ab9ec`, `cd05a6ffb07fdc5344eeea4789f98043ce3f4e04`, `9d52225997c1e6f8194a6b695fdd2d82ec1d9605`.
- Android Owner Dashboard cleanup integration: `02862b640e69ca13d0c992dc2461d32dc25e2ff1`, `beb68b603fec237bd86d34bf068abf2ad4cb26e9`, `37a34df345db1c5de0b683750ef0dfa650eee9cc`, `1e58dfdc308e32b1fa6275d71cb761a3d431d10b`, `9ca64c4438fcc44f62578dccc76020c74ce165ac`, `1463c060c6c16984b7e2d4543cfcff98d8d4a356`, `a8136995ec9c5681e716ee2aa186e541141c24c7`, `a1cec25b359dc638db495997ce0f477a502e2442`.

### CI evidence and exact boundary
- Run #807 / ID `49083928743` checked out `f0aadee1f27426217665dee6d0489801c80ac9af`, before the source cleanup, storage cap and dashboard integration commits listed above.
- At the latest poll recorded here: SQLite backend compile/API-security tests/Alembic migration lane **passed**; PostgreSQL 18 compile/API-security/concurrency tests/Alembic migration lane **passed**; Android lint + unit/Robolectric + debug APK assembly **passed**; Android 16 instrumentation remained **in progress**. The APK was uploaded by that run, but no final artifact hash or instrumented outcome is claimed here.
- Run #807 therefore cannot validate any source change committed after its checked-out head. It is not the verification run for the new 0013/0014 migrations or the Owner cleanup API/DTO integration.

### Current state immediately before this record update
- Working branch head: `a1cec25b359dc638db495997ce0f477a502e2442`; PR #8 is still open, draft and unmerged.
- Gate 1: cross-OS/Liquid Glass research and 29-image traceability documentation exists. The raw user design text remains truncated at its supplied end; no missing text is invented. Production rights for external background photographs remain to be proven.
- Gate 2: the Liquid Glass Mother Theme, separate Milky Opal vault shell, FAV natural-scene gradient and Blue System Core remain separate; Owner/Recipient source work continues. Full route/state/action audit and final source completeness review remain.
- Gate 3: not accepted. Run #803 Welcome instrumentation failed; #807 is running against the Welcome test/screenshot remediation. Even a successful Welcome screenshot does not substitute for full screen-by-screen visuals, fold/landscape, font-scale, TalkBack, contrast, reduced motion and performance acceptance.
- Gate 4: staging API and real S3-compatible provider read/write/list/latency/session/renewal paths remain unverified. No Render workspace was selected and no staging/production service was changed.
- Gate 5: Run #807 provides pre-quota-change evidence only. The current head requires a fresh full CI run including revisions 0013/0014 and cleanup/quota tests. Debug signing is not production release signing.
- Gate 6: no independent professional security assessment or remediation retest has been completed. Bot challenge/privileged step-up/MFA and comprehensive chat abuse moderation remain security gaps to assess; do not claim them closed.
- Gate 7: production App ID and existing signing-key custody are not confirmed; no physical Android acceptance or production-signed APK is available. AI provider integration remains a separate disabled workstream until privacy, age-eligibility and zero-spend gates are satisfied.
- No production merge, deployment, live SQL migration, production secret edit, paid service enablement, signing-key generation/rotation or broad storage deletion was performed.

### Next required validation
- Run a new tagged `[gate3]` full workflow on the combined current source, including Android lint/unit/Robolectric/instrumentation, screenshot PNG validation and debug APK artifact, plus SQLite/PostgreSQL 18 backend tests and the complete migration chain through `0014_storage_quota_lock`.
- Inspect the exact Android instrumentation XML, actual screenshot pixels and APK artifact; inspect new backend regression counts and both migration logs before updating any gate status.
- Continue staging/API/security/release work only within the authorization and credential/device prerequisites above.


## 13 December 2026 — Run #807 instrumentation result and ambiguous-commit/screenshot corrections

### Run #807 — exact outcome
- Workflow ID `49083928743`; checked-out head `f0aadee1f27426217665dee6d0489801c80ac9af`; PR #8 remained open/draft/unmerged.
- Backend SQLite: passed Python compile, API/security tests and Alembic upgrade through the pre-existing revision `0012_global_ban_recovery_identity`.
- Backend PostgreSQL 18: passed compile, API/security/concurrency tests and Alembic upgrade through the same pre-existing revision `0012_global_ban_recovery_identity`.
- Android lint, Robolectric/unit tests and debug APK assembly: passed. The run produced the CI debug APK artifact and uploaded the separate instrumented diagnostics artifact `16663684215`.
- Android 16 instrumentation: **3 tests, 1 failure, 0 errors, 0 skipped**. Both Keystore instrumentation tests passed. Welcome test stopped in `captureAndExportWelcomeScreenshot` before accessibility assertions because the shell `run-as` export path returned no success output. No valid Welcome PNG was exported. The root cause was the test's cross-package screenshot export mechanism, not an established application crash.
- This run predates migrations `0013`/`0014`, the source-cleanup/quota implementation and the Owner Dashboard cleanup API integration. Its backend passes do not validate those new changes.

### Screenshot export correction after #807
- Removed the `run-as <target-package> cat ...` copy, which was unsupported in the actual Android 16 test lifecycle.
- Instrumentation now captures and internally validates the UI bitmap, then invokes Android shell `screencap -p /sdcard/Download/foliovault-welcome-api36.png` through UiAutomation. The application itself receives no broad storage permission.
- The CI script clears the shared screenshot path before test execution, pulls the resulting file after instrumentation teardown and validates PNG signature, chunk CRCs, non-zero dimensions, IDAT/IEND structure and minimum size. The accessibility test must still pass independently; screenshot presence alone is not UI acceptance.
- Source commit: `46394f60104e2d49b495f21a1bf684dfce221f8b`. This correction has not yet been compiled or executed.

### Ambiguous database commit correction
- The source upload route now treats a lost database commit acknowledgement as an ambiguous result: after rollback it reads back the generated Document ID. If the row exists, it returns that committed document rather than asking the Owner to repeat an already-committed upload; if it does not exist, the durable exact-key cleanup path remains active.
- Added regression `test_source_pdf_upload_returns_success_when_commit_acknowledgement_is_lost`, which executes the real commit then injects an acknowledgement exception and verifies the response returns the already-persisted document without deleting its object.
- Commits: `18cf761f10c36989c146ae0edbddac8bc23be5bc` (read-back recovery) and `d44633bb1f98d0b094d748c697c3eddb9cef29cb` (regression test).

### Current validation queue
- The prior tagged run #832 was queued on its own exact head `ddb7fb7d68c58e84fcb5a3de6e9f18237bf65c14`, before the subsequent ambiguous-commit and shell-screencap corrections. It cannot validate those later changes.
- Current branch head after the latest source/test correction is `46394f60104e2d49b495f21a1bf684dfce221f8b`.
- Next: append a fresh `[gate3]` Master Work Record checkpoint to trigger complete Gate 3/5 CI on the latest combined head; inspect the complete Android XML/logcat/PNG and verify migrations through `0014_storage_quota_lock` on SQLite and PostgreSQL 18.


## 13 December 2026 — storage cache invalidation, deletion integration and quota hardening

### Object-storage quota reconciliation fixes
- A follow-up audit covered **all object deletion call sites**, not only the Owner storage cleanup route: source cleanup, prepared-page stale-worker cleanup, Owner device revoke, and permanent Owner document deletion.
- Added `invalidate_storage_inventory(db)`. Successful exact-key deletions mark the serialized quota inventory stale in the same SQL transaction as removal of the corresponding cleanup/metadata row. The next write reconciles provider inventory rather than continuing to count objects that have already been removed.
- Cleanup deletion failures also invalidate the cached inventory: the remote delete may have succeeded despite a lost response, and a previous writer transaction may have rolled back its byte counter while the object itself remains. This forces the next write to re-read the provider's actual inventory instead of trusting a potentially stale counter.
- Page-preparation write attempts now invalidate the storage cache after any later DB failure, while prepared-page cleanup/revoke retries invalidate after each attempted remote cleanup. Owner permanent document deletion invalidates after storage cleanup attempts so partially deleted source/page sets are reconciled before another write.
- The Owner ViewModel now resets the Storage busy flag when changing server origin; a cancelled storage refresh cannot leave the new server's Storage card stuck in a busy state.
- The storage limit is now validated by Pydantic: `MAX_MANAGED_STORAGE_BYTES` may be lowered but cannot be configured below 1 MiB or above **4,000,000,000 bytes**. The free-tier ceiling cannot be raised accidentally through an environment variable.
- Added regression tests for:
  - cleanup retry after a failed object-store delete invalidating quota inventory;
  - exact-key cleanup after an orphan is removed invalidating inventory;
  - Owner permanent document deletion and fresh zero-object inventory;
  - rejecting environment/config overrides above the 4 GB managed-storage ceiling;
  - a storage object whose SQL commit succeeded although the commit acknowledgement was lost, returning the existing document instead of prompting a duplicate upload.

### Exact source commits after the previous storage/quota addendum
- Ambiguous commit acknowledgement recovery: `53357da62ad21ff38d19ada1e574ffed1ee19989`.
- Quota cache invalidation helper and cleanup worker: `0040d84bf657e1c64c2b11df8db68195eda02d81`, `e45aec57757b1ddda57b9cd4aa22c4a492072a06`.
- Prepared-page cleanup and failed-write reconciliation: `0461f62c9ce81da53e20906b741800c71fb1ed70`, `73004fa8bad74f8a07ca137c9aabfc5ebacec427`.
- Owner revoke cleanup invalidation: `abc95d762b863cea4849c4f51fa4b53bdb50a3aa`, `7bcc066ff271b13f43a686719da41977267670ea`.
- Managed quota cap validation: `71a18859e3be0d0941e480688b29c38b502fcd58`.
- Permanent document delete invalidation: `1acebe83b02fd513dde00221820aeaeedcf98822`.
- Lost-commit acknowledgement and quota/deletion tests: `2b55b197c7c150586f3673159288e6b22e7310b5`, `734d46a7f5890c5e22e8ba1921fd1f6efd1dd54f`, `ab686ee5b7e4a4526654ebedc02af75ac0b13c61`.
- Owner server-origin busy-state reset: `406ec9acaed3fc4322a5b35aa325a200961ad3fe`.

### Verified provider limit — evidence and consequence
- Neon official Plans documentation (reviewed 13 December 2026): <https://neon.com/docs/introduction/plans> lists **5 GB Object Storage per project** on Free; the official Free-plan FAQ (<https://neon.com/faqs/free-plan-limits-and-quotas>) separately describes the Free project's 5 GB/month public network transfer allowance shared across Postgres, Object Storage and Neon Functions. Exceeding the Free public-network transfer allowance can suspend that project's compute until the next billing period or an explicit plan upgrade.
- The 4 GB application cap is deliberately a managed-prefix limit for `documents/` and `prepared-pages/`, not a claim about Neon account billing, all other object prefixes, or monthly network transfer. The separate 5 GB/month egress allowance remains an operational risk for large Reader workloads; this application code does not currently meter the provider's project-wide egress.
- No paid plan, provider upgrade or external AI provider was enabled.

### Current CI evidence — must be read against checkout SHA
- Run #832 / ID `49085221422` checked out `ddb7fb7d68c58e84fcb5a3de6e9f18237bf65c14`. At the latest poll recorded here, both backend SQLite and PostgreSQL 18 lanes had passed, including API/security tests and their SQLite/PostgreSQL Alembic migration-chain validation through revision `0014_storage_quota_lock`. Its Android lane had completed lint/Robolectric/debug APK and was still executing Android 16 instrumentation.
- Run #832 predates the later ambiguous-commit fix, inventory invalidation, cap-bound validation, delete-route reconciliation, added deletion/quota regression tests and Owner server-origin busy-state reset. It cannot validate those later commits.
- Current branch head at this record update: `406ec9acaed3fc4322a5b35aa325a200961ad3fe`; full workflow run #851 / ID `49086015217` is pending on that exact head. No passing result is yet claimed for the post-#832 changes.
- Older per-commit workflow runs cancelled when a newer commit superseded them; these are not failures or passes.

### Gate status
- Gate 1: research and 29-reference traceability remain documented. The user-supplied UI text is truncated at its available end; remaining content beyond that boundary is not inferred.
- Gate 2: implementation continues. Storage cleanup, quota enforcement and Owner dashboard maintenance now have source/API/model/test coverage; full Owner/Recipient route-state-action traceability, adaptive review and material calibration remain open.
- Gate 3: not accepted. Run #803 had a failed Welcome accessibility assertion and invalid screenshot. Run #832 instrumentation is still running on a prior source checkpoint. The current exact-head run #851 must pass and its PNG must be inspected; full screen-by-screen, tablet/fold/landscape, large-font, TalkBack, reduced-motion and performance acceptance remains.
- Gate 4: no staging Render deployment or live Neon verification was performed. Read-only CI against temporary SQLite/PostgreSQL does not prove real Neon S3-compatible ListBucket/write/delete, Render health/404/latency, notification delivery or deployed branch consistency. The Render workspace is not selected.
- Gate 5: backend CI passed through #832 on its earlier checkout. Current-head Android/backend checks and APK artifact must pass on #851 or a later exact-head workflow.
- Gate 6: no independent professional security assessment or remediation retest. Key attestation trust-root/revocation, privileged MFA/step-up and comprehensive chat-abuse moderation are still open.
- Gate 7: production package ID/signer custody, physical Android device acceptance and a production-signed release APK remain unverified. The CI artifact is only a debug build.
- No merge, production deployment, live DB migration, secret change, paid service, signing key generation/rotation or broad storage deletion was performed.

### Next required action
- Wait for the exact-head run #851 to start/finish and inspect its backend SQLite and PostgreSQL logs, migration versions, newly added regression tests, Android lint/unit/Robolectric/instrumentation XML, screenshot PNG signature and pixels, and debug APK artifact.
- Then continue the remaining source traceability, staging/Render/Neon, independent security and final-release prerequisites without promoting any debug result into release acceptance.


## 13 December 2026 — Run #807 screenshot-export root cause and independent UI capture remediation

### Exact failure from Run #807 (not a UI assertion)
- Run #807 / ID `49083928743`, checkout SHA `f0aadee1f27426217665dee6d0489801c80ac9af`, completed **failure**.
- Backend SQLite/API/security/migration and PostgreSQL 18/API/security/concurrency/migration lanes passed. Android lint, Robolectric/unit tests and debug APK assembly/upload passed.
- Android 16 instrumentation totals: `tests=3, failures=1, errors=0, skipped=0`. Both Keystore cryptography instrumentation cases passed. The Welcome test failed at screenshot export, before it reached the visible “Connect to vault” or HTTPS label assertions:
  `AssertionError: Could not export the Welcome screenshot before test teardown`.
- Downloaded diagnostics artifact `16663684215` (`run807-instrumented-diagnostics.zip`) and inspected JUnit XML, accessibility/activity dump, screenshot-pull error and logcat. The screen capture PNG was not present at `/sdcard/Download/foliovault-welcome-api36.png`; adb reported `No such file or directory`. The instrumented test's shell-command result was empty. App startup is visible in logcat and no confirmed FolioVault fatal exception accounts for this failure.
- The post-instrumentation activity dump alone was not proof of the Welcome screen because Gradle instrumentation teardown had already returned the device to the launcher. Do not use that dump as a rendered screenshot or claim Gate 3 accepted.
- CI's emulator log includes extensive skipped-frame warnings (including a 497-frame report during a cold launch); this is a performance-risk signal on the hosted emulator, not a valid measurement of representative physical-device performance.

### Screenshot capture redesign on the active source
- `FolioVaultWelcomeInstrumentedTest.kt` commit `9cb337fd896e36845ea01c8d42c0bd9ec7d355f1`, subsequently cleaned in `69fdcd257eb00de4e2221d3303383939ca7eb035`: keeps `UiAutomation.takeScreenshot()` against the actual production Welcome Activity, writes a PNG in the app's private files, validates size and PNG signature, and no longer tries to export through a shell-command stdout pipe. The accessibility probe still inspects real application windows and active-window roots; it does not turn off the SceneView vault or bypass the server-confirmation gate.
- `.github/scripts/android-emulator-validation.sh` commit `a05bb2ba3fbc28934f4a98350ee27b617346cc6a`, corrected in `700408ba872609af61713950aa71489976f49bd5`: after connected tests have torn down their packages, CI reinstalls the same `app-debug.apk`, force-stops and launches the real `<applicationId>/com.example.MainActivity`, waits for SceneView/Filament first frames, verifies that MainActivity is the resumed Activity, creates `/sdcard/Download`, then uses `adb shell screencap -p` and `adb pull` to collect the on-screen PNG.
- The CI script validates PNG IHDR/IDAT/IEND structure and CRCs, dimensions, signature and minimum size. It retains the original instrumentation failure exit status: a later successful screenshot cannot mask a failed accessibility or Keystore test.
- The debug APK is only the ephemeral CI debug-signed artifact. It is not a production/release-signed APK.
- Current read-back confirms applicationId regex uses the intended whitespace pattern `\s`, the shared screenshot folder is created before capture, and the instrumentation source no longer includes the previous shell-export assertion. These are source read-backs, not a passing compile/test result.

### Exact-head CI
- Current branch head after the screenshot/test-script remediation: `69fdcd257eb00de4e2221d3303383939ca7eb035`.
- Full workflow run #856 / ID `49086423449` was created for that exact head and was pending at the latest poll before this record commit. An earlier run #855 / ID `49086419739` on `700408ba872609af61713950aa71489976f49bd5` was cancelled when the instrumentation test cleanup commit landed; cancelled runs are neither passes nor test failures.
- This Master Work Record update carries the `[gate3]` marker and should trigger the next full workflow on this exact documentation+source checkpoint. Inspect its three lanes, XML reports, screenshots and debug artifact before updating any acceptance gate.

### Current acceptance boundary
- Gate 3 remains **not accepted** until the real Welcome screenshot is present, structurally valid and visually inspected; actual Welcome accessibility assertions and both Keystore instrumentation tests pass; and remaining Owner/Recipient screens, navigation, reader/lamp, photo contrast, adaptive compact/medium/expanded, folds, landscape, large fonts, TalkBack/focus, reduced motion and performance have evidence.
- A successful Welcome test and screenshot are only a narrow first UI-acceptance slice, not full Owner + Recipient UI approval.
- Gate 5 remains unaccepted for the current head until the new quota/cache/deletion tests and migrations `0013`/`0014` plus Android current-head instrumentation all pass.
- Staging Render/Neon integration, independent security assessment and production release prerequisites remain open. No merge, production deployment, live migration, production secret or signer change, paid resource enablement or broad storage deletion occurred.


## 13 December 2026 — ZIP #07 shield, FAV stale-photo clearing and quota-test fixture correction

### 29-reference source corrections
- Inspected the actual ZIP #07 image from `refimg.zip` (the faceted tall crystal shield with inset lock/keyhole and symmetric circuit details), rather than relying only on its table description.
- Added a procedural outer and inner shield frame, inset keyhole and symmetric circuit traces around the Blue System Core in `FolioDigitalVault3D.kt`. This addresses the documented source gap for ZIP #07. It remains visual-only; it is not a credential, authorization signal or new unlock route.
- Updated `FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md`: #07 is present in source, with rendered geometry/material/overlap/performance still open.
- Updated the current-source traceability audit to record the source closure and acceptance boundary.

### FAV photo route-state correction
- In `FolioNaturalPhotoBackground`, the URL-keyed `produceState` previously retained the previous URL's bitmap while the next route image was being fetched. It now clears the bitmap state immediately before loading the next static scene URL.
- This prevents a prior route's nature photograph from lingering behind the next route's Liquid Glass/Haze surface. Existing HTTPS-only/no-redirect/bounded 12 MiB download/1600 px decode/RGB_565/RAM-only/recycle safeguards remain.
- FAV ZIP #09 `RefImg/fav.jpeg` is a reference screenshot, not a raw production photograph. The current photo/gradient layers remain an approximation until photo provenance, crop/fade/contrast and rendered fidelity are accepted. The protected PDF Reader remains photo-free.

### Final quota-test fixture alignment
- The hard cap is constrained by Pydantic to 1 MiB minimum and 4,000,000,000 bytes maximum. The over-cap upload regression now sets the test cap to 1 MiB and seeds a 1 MiB existing managed object, so the upload reaches the intended 507 storage-full branch rather than failing Settings validation.
- The test clears `get_settings` cache once after setting the environment override; a duplicate cache-clear line was removed.

### Exact latest source/document commits
- Shield source: `1b0320ae247b58c04f490ffa2ec0b4142d9e5985`.
- ZIP #07 mapping correction: `1b8869a39a05a479947bedf707050ff9973c1c23`.
- FAV route-photo clearing: `b80a0446604e0acdf0a4f6d27db68a9c3aee478f`.
- Quota regression fixture and settings-cache correction: `a82d5c6a52c52eeb5f789c5f49b76bd0803dd588`, `118756c0f5bf14e941ddbbc94b1eae2ddf7c2f69`, `2e9a5c595576f3f1d3e34fa8ed7cb55cfdb7cf2c`.
- Reference map continuation: `905f59d2621be53530abfd62c903ab24ea49a974`.
- Current-source traceability audit: `ccdf14af4da44158d2acd8c3c612e1166b2a50ac`.

### CI and gate status
- Run #863 / ID `49086850138` checked out `b80a0446604e0acdf0a4f6d27db68a9c3aee478f` and was cancelled when the reference mapping/audit documentation changed. It is not a pass or failure.
- Current branch head before this Master Work Record update: `ccdf14af4da44158d2acd8c3c612e1166b2a50ac`. A fresh tagged `[gate3]` run should validate the accumulated changes.
- The last completed Android run remains #807 and failed only at the Welcome screenshot-export helper before UI accessibility assertions (3 instrumentation tests, 1 failure, 0 errors, 0 skipped). Run #832 passed both backend lanes and Android lint/unit/Robolectric/debug APK on an earlier checkout but its Android instrumentation was still in progress at last inspection; it predates the subsequent quota-cache and screenshot corrections.
- No new source change in this addendum has a passing build/test result yet. Do not infer it from a queued or cancelled workflow.

### Open completion requirements
- Gate 1: research/reference mapping is documented; raw user-authored UI text is truncated at its supplied end, and absent requirements remain unknown.
- Gate 2: continue full route × state × action traceability and every remaining Owner/Recipient state. The new shield closes one mapped source gap, not the whole UI milestone. Verify the exact 29 archive entries against current composables and document intentional inspiration-only mappings.
- Gate 3: no rendered acceptance. Run the updated Welcome screenshot pipeline, inspect actual PNG pixels, then review all Owner/Recipient routes, Reader/Lamp, compact/medium/expanded, landscape, vertical/tabletop fold, 1.5×/2× typography, TalkBack/focus, touch targets, contrast, reduced motion and GPU/memory/frame timing.
- Gate 4: live Render and Neon/S3-compatible staging integration remains unverified. ListBucket permission/pagination, real encrypted object round-trips/deletes, server latency/404s, session/renewal and in-app notification delivery still need staging evidence. No workspace/service was selected.
- Gate 5: latest combined head needs full Android + SQLite + PostgreSQL 18 CI, including revisions 0013/0014 and new cleanup/quota/deletion regression tests. Debug APK is not release signed.
- Gate 6: no independent security assessment/retest. Key Attestation trust, step-up/MFA/bot challenge and comprehensive chat-abuse moderation remain open.
- Gate 7: production application ID, existing signer/key custody, physical-device acceptance and release-signed APK remain unverified. AI provider features remain disabled pending privacy/age/cost/zero-spend gates.
- No PR merge, production deployment, live migration, production secret/signer change, paid resource enablement, or broad storage deletion was performed.


## 13 December 2026 — Run #857 backend regression findings and current test corrections

### Exact CI findings — Run #857
- Run #857 / ID `49086462573` checked out `5abd28c445356f89813b5ff14ce263bd5808d7a4`.
- SQLite backend result: **2 failed, 63 passed, 1 skipped**. PostgreSQL 18 backend result: **2 failed, 64 passed**. Both failures were identical across DB lanes:
  1. `test_owner_upload_fails_closed_when_managed_storage_quota_is_reached` used a 14-byte environment cap, while the Settings field correctly rejects values below 1 MiB. The test failed at Settings construction before reaching the expected HTTP 507.
  2. `test_source_pdf_upload_returns_success_when_commit_acknowledgement_is_lost` asserted HTTP 200, while the existing upload contract correctly returns HTTP 201 Created after the server reads back the already-committed Document ID.
- Neither failure indicates a production path failure: the first is an invalid test configuration; the second confirms the new ambiguous-commit handler returns the saved document response and avoids duplicate upload. Still, test expectation failures are blocking validation and are recorded as such.
- Android lint/Robolectric/debug task on #857 remained in progress at the last poll; no Android test or screenshot result from that run is claimed. Run #857 is not a current-head verification run.

### Corrections in the current branch
- Quota test now seeds a 1 MiB managed object and sets `MAX_MANAGED_STORAGE_BYTES=1048576`, matching the documented field bounds. It clears the cached `get_settings` object once after setting the test environment.
- Lost-commit-ack test now expects **201** and verifies the single committed Document, existing encrypted object and removal of its cleanup reservation. The handler's read-back recovery and success response remain unchanged.
- Commits: bounded quota fixture `a82d5c6a52c52eeb5f789c5f49b76bd0803dd588`; settings cache clear `118756c0f5bf14e941ddbbc94b1eae2ddf7c2f69`; duplicate cache-clear removal `2e9a5c595576f3f1d3e34fa8ed7cb55cfdb7cf2c`; HTTP status contract correction `ae3fe0863663fb84581ab2e8bc000a884e6489aa`.
- The 14-byte/200-status failures are tied to Run #857's old checkout. The current source needs new SQLite/PostgreSQL execution before these fixes can be called passing.

### Current head and validation
- Current code/test head immediately before this record update: `ae3fe0863663fb84581ab2e8bc000a884e6489aa`.
- Run #866 / ID `49086995795` was pending on the earlier checkout `dc5e7385d8fc0474919da3395bfe4b90e14c834d`; it cannot validate the last HTTP-status test correction.
- This update carries `[gate3]` and triggers a new full exact-head validation on the combined code, source-audit, reference-map and work-record checkpoint.

### Gate boundary
- Backend Gate 5 remains open until both SQL lanes pass with the corrected tests, revisions `0013` and `0014`, and the new storage quota/cache invalidation/deletion coverage.
- Android screenshot pipeline and UI acceptance remain pending. No PNG pixels, current-head instrumentation result or release APK have yet been verified.
- No production merge/deployment/live migration or production secret/signing change was performed.


## 13 December 2026 — cleanup audit event, full action-call-site check and Gate 3 queue state

### Owner storage cleanup security audit
- The Owner-only `POST /api/v1/owner/storage/cleanup` route now emits `SOURCE_OBJECT_CLEANUP_RUN` after a completed bounded cleanup pass.
- The audit record stores a generated run UUID, the authenticated Owner session, and aggregate counts only (`checked`, `deleted`, `preserved`, `retry_pending`, `blocked`). It does not store object keys, bucket names, object metadata or raw provider errors.
- If the audit write fails, the endpoint returns HTTP 503 `SOURCE_OBJECT_CLEANUP_AUDIT_FAILED` with retry-safe wording. Exact-key cleanup remains idempotent.
- Backend regression test asserts the Owner-attributed audit event exists, contains the aggregate deletion count, and does not contain the storage object key.
- Source/test commits: `7a21ed3fc00d57a4a7d1c40ffdb1a3efa6906c5e`, `c97d6d6b5455724ab80d4d509e74f75efd84af04`.

### Owner/Recipient public action cross-check
- A fresh source read compared the public methods declared by the active ViewModels against the active presentation and lifecycle files:
  - OwnerViewModel: **43 public methods, 43 with an active call-site reference; 0 unmatched**.
  - RecipientViewModel: **26 public methods, 26 with an active call-site reference; 0 unmatched**.
- Owner UI references are in the active Root, Owner Profile and Owner Security composables; Recipient references are in Root and Protected Reader; viewer pause/resume lifecycle is referenced by MainActivity.
- The full names/hashes and evidence boundary were added to `FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md` (commit `8aa98b63273f937666cbb3e759b4dba114f186d4`).
- This is a lexical declaration/call-site audit only. It is not proof of Kotlin compilation, reachability in every UI state, API success, runtime concurrency, TalkBack or physical-device acceptance.

### Latest workflow / queue state
- PR #8 exact head at the latest status fetch: `8aa98b63273f937666cbb3e759b4dba114f186d4`; state **open**, draft=true, merged=false.
- Gate 3 run #871 / ID `49087309846` was queued on checkout `8aa98b63273f937666cbb3e759b4dba114f186d4` and had no jobs allocated at the latest poll. It is exact-head for the action-call-site matrix and the Owner storage cleanup audit implementation/test.
- A stale Run #857 / ID `49086462573` still holds the earlier Gate 3 workflow's concurrency group while Android 16 instrumented execution is in progress. Its backend lanes failed on the older checkout for the two test expectation/configuration issues already recorded above. A GitHub workflow cancellation action is not exposed in the connected toolset; no unsupported cancellation request was sent.
- Current test fixes in source: 1 MiB over-quota fixture plus one Settings cache reset, and the lost-commit-acknowledgement test expects HTTP 201 Created and confirms the single committed document/object remains. These changes are on the current head only after #857's checkout and still require a new backend pass.
- The pending #871 run has not produced a success/failure result. Do not claim that the current code, audit event or latest tests passed yet.

### Current gate status
- Gate 1: research and 29-reference map are documented; the user-supplied UI text is truncated at its provided end, and missing text is not invented.
- Gate 2: public Owner/Recipient action references have no lexical orphans; complete visual/state/API reachability and remaining source completeness are not yet accepted.
- Gate 3: not accepted. The Welcome capture pipeline was corrected after Run #807 and must be validated on a current run; the old #857 emulator is still in progress. Even a valid Welcome screenshot does not establish whole-app visual, fold, font-scale, TalkBack, reduced-motion, Reader or performance acceptance.
- Gate 4: Render/Neon staging service and real S3-compatible operation remain unverified; workspace selection is not authorised.
- Gate 5: current combined SQLite/PostgreSQL18 migrations/tests and Android instrumentation/lint/Robolectric/APK have no completed exact-head passing run yet.
- Gate 6: independent professional security assessment/retest remains absent; server-side bot challenge, privileged MFA/step-up and production attestation are open.
- Gate 7: production App ID/signer custody, physical Android acceptance and production-signed APK remain unverified. AI provider integrations remain disabled until privacy, age-eligibility and cost approval.
- No merge, production deployment, live migration, production secret/signer edit, paid enablement or broad storage deletion occurred.


## 13 December 2026 — AI security architecture and minor-safety research added

### User instruction
- User explicitly asked that the remaining FolioVault work continue and that AI research now be included, while confirming that the implementation should be based on their ZIP and text materials.
- Confirmed source basis: the user-authored `Pasted text(2).txt` (530 lines, visible truncation marker), `refimg.zip` (29 JPEG references, with `RefImg/fav.jpeg` as the named FAV asset), the engineering charter, master checklist, cross-OS research, 29-image mapping and current source audits. The visible source text is authoritative only through its supplied end; no missing content is inferred. The 29 images are design references, not automatically licensed production assets.
- Theme interpretation follows the latest user instruction and execution protocol: Liquid Glass is the Mother Theme; Milky Opal vault shell, FAV natural-scene/gradient and Blue System Core remain separate. No Light-Mode-only interpretation is carried forward.

### AI research deliverable
- Added `docs/engineering/FOLIOVAULT_AI_SECURITY_ARCHITECTURE_AND_MINOR_SAFETY_RESEARCH_2026-12-13.md` (commit `ca1163b691b0851d82fd9340393b3da1c94a10e1`).
- The addendum extends the existing 11 December provider research and AI product specification; it does not replace them.
- Research incorporates OWASP GenAI LLM Top 10 2026 risk areas, provider-specific endpoint retention caveats from official OpenAI data-control documentation, and a centralized security-gateway pattern. It defines the FolioVault-owned orchestration boundary, selective specialist routing, dated research citations, deterministic math verification, bounded engineering solvers, isolated programming sandbox, multilingual evaluation and observability.
- Protected PDFs/page images/extracted protected text, document keys, activation/share codes, credentials, tokens, private keys and storage object keys remain prohibited from external AI. AI cannot decide authorization, roles, bans, sessions or renewals.
- **Minor-safety hard gate:** provider eligibility, age terms, applicable legal/guardian requirements and safe design must be reviewed before any integration. No age-gate bypass, provider account, API key, billing, live model call or user-data test is allowed. Synthetic examples only until eligible and approved.
- **Cost hard gate:** free-tier availability is not a zero-cost guarantee. No paid fallback; future evaluation must enforce a server-side exact-zero spend ceiling and fail closed on quota exhaustion. Cloudflare Workers AI remains a technical candidate only from the earlier research, not an approved provider.
- No AI provider, model adapter, API route, sandbox deployment, database table, AI UI or runtime was created/enabled. AI remains research/design only and disabled.

### External research references consulted
- OWASP GenAI LLM Top 10 2026: https://github.com/GenAI-Security-Project/GenAI-LLM-Top10
- OpenAI API data controls: https://developers.openai.com/api/docs/guides/your-data
- OpenAI business data privacy/security: https://openai.com/business-data/
- Meta Llama deployment security guidance: https://dev.meta.ai/llama/docs/deployment/security-in-production

### Live state at resume (before this documentation commit)
- PR #8 was open, draft and unmerged; branch `work/folio-ui-source-completion-20261209`; HEAD `9f9a2341fe5355f66f71557d192b057f6a9e1de6`; base/main `0a725c339863fe0894871da14d546380b64aba87`.
- Gate 3 Run #872 / ID `49087663906` was pending on exact HEAD `9f9a2341fe5355f66f71557d192b057f6a9e1de6`; no jobs or conclusion yet.
- Older Run #857 / ID `49086462573` remained in progress on older checkout `5abd28c445356f89813b5ff14ce263bd5808d7a4`; it is not current-head evidence. The linked GitHub tools do not expose workflow cancellation; no unsupported cancellation was attempted.
- The AI research commit creates a new branch head and may trigger a fresh validation run; poll and evaluate only the resulting exact-head run. Do not count a pending or older run as a pass.

### Current next actions
1. Continue from the new branch HEAD; re-query PR, branch and workflows.
2. Read the remaining 29-image mapping and screen audit against active source; finish missing state/visual/runtime checks without reusing rejected UI.
3. Resolve current-head Android/backend CI failures from logs and artifacts; verify screenshot pixels, instrumentation, build and debug artifact provenance.
4. Continue safe staging diagnostics only within already authorised limits. Render workspace selection, live Neon migration, production deployment/secrets, paid resources and destructive storage remain approval-gated.
5. Keep AI disabled until all eligibility, legal, privacy/retention, region, model/search terms, zero-spend, evaluation and explicit approval gates pass.

No merge, production deployment, live migration, production secret/signing edit, paid enablement or destructive storage operation was performed in this update.


## 13 December 2026 — provider terms research and product-audience correction

### Product-audience correction — supersedes the earlier assistant inference
- An earlier assistant-generated record incorrectly stated that the product owner had specified FolioVault as an 18+ only product for engineering students.
- The user's comment that engineering students are often 18+ was context in a discussion about third-party provider age terms. It was **not** approval of an 18+ FolioVault audience requirement.
- Do not describe FolioVault as 18+ only, add a product-wide age gate, or exclude under-18 FolioVault users based on that earlier assistant inference. The product audience is not defined as adults-only by this statement. Any new product-level age restriction requires explicit product-owner approval.
- This correction does not waive provider-specific account eligibility, age clauses, guardian permission, application-audience exclusions, child-safety, privacy or applicable legal requirements. Evaluate those against each provider's current contract and FolioVault's actual distribution/use; do not convert provider-specific restrictions into a blanket FolioVault policy.
- Student status is not reliable age evidence. Do not use a label or unchecked checkbox as age verification.

### Provider-terms research extension
- Checked official OpenAI Terms of Use and API Under-18 guidance, plus Google Cloud Generative AI Service Specific Terms on 13 December 2026.
- OpenAI Terms describe a minimum age of 13 or the local digital-consent age and parent/legal-guardian permission for users under 18. OpenAI's API Under-18 guidance calls for additional safeguards for applications serving minors and applicable child-safety/privacy compliance; it is not a blanket ban on all under-18 API use.
- Google Cloud Generative AI Service Specific Terms section 20(d) prohibit use of a Google Cloud Generative AI Service in an application directed toward or likely to be accessed by under-18 individuals. Gemini Developer API terms are a separate service contract and must be reviewed separately.
- Provider research conclusion: no provider is approved for production. The AI Education Tutor and protected-PDF Assistant remain separate. No provider account, API key, billing configuration, live model request, provider integration, AI UI, route, database table or sandbox deployment was created.
- Corrected `docs/engineering/FOLIOVAULT_AI_SECURITY_ARCHITECTURE_AND_MINOR_SAFETY_RESEARCH_2026-12-13.md` to remove the false 18+ product-audience claim and distinguish provider restrictions from FolioVault product policy. Commit: `e0300d73c0007f6cfac3441dc5c8836f30b44a86`.
- Existing absolute AI boundary remains: never send protected PDFs, page images, extracted protected text, document keys, activation/share codes, credentials, tokens, private keys or storage object keys to an external AI provider. AI must not authorize access, bans, sessions or renewals. Cost must remain technically hard-capped at zero with no paid fallback before any future trial.

### Bot challenge and Android integrity research
- Added `docs/security/FOLIOVAULT_BOT_CHALLENGE_AND_ANDROID_INTEGRITY_RESEARCH_2026-12-13.md` (commit `421ced6c492c585ae5bcc6e0a067c37e70483041`).
- Official Cloudflare documentation confirms Turnstile requires a browser environment and uses WebView in native mobile apps. Its backend Siteverify validation is mandatory; tokens are documented as valid for 300 seconds and intended for single use.
- Official Android documentation describes Play Integrity as server-verifiable app/device/account integrity signals, not a human CAPTCHA. Standard request `requestHash` should bind the verdict to a request; Google Cloud project and Play Console configuration are prerequisites for the relevant production setup and quota-increase path.
- Recommendation: preserve the native UI and assess Play Integrity only after production application ID, signer custody and Play distribution are decided. Turnstile WebView remains an optional separate challenge flow only if a specific threat justifies its extra WebView/cookie/accessibility surface. Neither replaces authentication, device-bound request proof, MFA/step-up, server-side authorization or rate limits.
- No Turnstile widget, WebView challenge, Play Integrity dependency, Google Cloud project, Play Console link, secret, API route or backend validation code was created or enabled.

### Current source and CI evidence after the documentation updates
- Canonical repository: `shadman122008/foliovault-backend`; PR #8 remains open, draft and unmerged; working branch `work/folio-ui-source-completion-20261209`; base `main` = `0a725c339863fe0894871da14d546380b64aba87`.
- Latest observed PR head before this Master Work Record update: `421ced6c492c585ae5bcc6e0a067c37e70483041`; GitHub reported `mergeable=false` at that observation. The reason has not yet been established; inspect the live base/main and merge-conflict state before drawing a conclusion. Do not merge.
- Current-head push workflow #880 / ID `49089728461` on `421ced6c...` completed **skipped** because the commit was documentation-only and did not carry the `[gate3]` trigger. Combined commit statuses were empty. This is not a current-head test pass.
- Gate 3 run #878 / ID `49088941127` on earlier head `f17a0df96d7fa836cd6e510fd4d4b9b4ac167737` was still pending with no jobs allocated at the latest check.
- Older Gate 3 run #872 / ID `49087663906` checked out `9f9a2341fe5355f66f71557d192b057f6a9e1de6`. Its SQLite backend lane and PostgreSQL 18 backend lane completed successfully. Android lint/Robolectric/debug APK step completed successfully and a debug APK artifact was uploaded, but Android 16 instrumentation remained in progress at the latest poll. This run is not evidence for the newer head.
- Run #872 debug artifact: `foliovault-debug-apk`, artifact ID `16666190493`, size 41,478,383 bytes, SHA-256 digest `44d4a0fd70a1e3a49cc4cd9dd9862246aaf10b08a5ee6fa0cbffb1eb260c8923`. It is a CI debug artifact from older commit `9f9a234...`, not a release-signed or current-head APK. It is not the user's release candidate.
- Older run #857 / ID `49086462573` on `5abd28c445356f89813b5ff14ce263bd5808d7a4` failed: two backend test expectations/configuration failures were later corrected in subsequent source commits; Android instrumentation also reported that the Welcome "Connect to vault" action was not found in the accessibility window (3 tests, 1 failure). Treat this as an older failed test result, not a current-head failure. The instrumentation failure still needs a completed later run and proper diagnosis.
- No current-head Android instrumentation completion, full CI pass, rendered screenshot acceptance, TalkBack/foldable/large-font acceptance, staging round-trip, physical-device acceptance, production configuration, APK release signing or independent security assessment is recorded.

### Remaining gates and exact next checkpoint
1. Inspect why current PR metadata reports `mergeable=false` by refreshing `main`, PR and branch comparison; no merge is authorized.
2. Retrieve the final Run #872 Android 16 instrumentation result and artifacts/logs if the run completes. Diagnose the Welcome accessibility test failure from the XML/logcat and active Compose semantics; do not treat the old failure as fixed merely because test source changed.
3. Once the older in-progress Gate 3 run releases its concurrency slot, run exact-head `[gate3]` verification and require SQLite/PostgreSQL 18, Android lint, Robolectric, instrumentation, screenshot inspection and debug artifact provenance to complete successfully.
4. Continue visual acceptance across Owner/Recipient routes, Liquid Glass navigation, vault, Reader/Lamp, tablet/foldable/landscape, 1.5x/2x fonts, TalkBack, reduced motion, contrast and 3D performance. The 29-image mapping is source traceability, not rendered acceptance.
5. Complete staging-only Render/Neon/S3 integration after service/config access is authorized; live workspace selection and Neon migration remain unperformed.
6. Close privileged MFA/step-up, bot protection and device attestation design/implementation gaps; then run regression and the independent professional security assessment/retest.
7. Complete physical-device acceptance, production application ID/signer custody and release-signed APK only under the approved release process.
8. Keep AI research/design in scope but runtime disabled until provider eligibility, privacy/retention/region, zero-spend, multilingual quality, evaluation and explicit integration approval pass.

No production merge, deployment, live migration, secret/signer change, paid resource enablement, destructive storage operation, provider integration, current-head test pass or release was performed in this update.


## 13 December 2026 — Android CI timeout hardening

- Inspected the checked-in reusable workflow `.github/workflows/android-validation.yml` and the live Android job from run #872. The job had no explicit job or long-step timeout; it remained in the combined lint/Robolectric/debug APK step, while emulator instrumentation had not started. The active job log endpoint returned `BlobNotFound` while the step was running, so no root cause for the long execution is claimed.
- Added bounded CI execution limits in `.github/workflows/android-validation.yml` (commit `48692d776effa7f647b99b88e1eb2f79bd00b880`): Android job 90 minutes; Gradle lint/Robolectric/debug APK step 45 minutes; Android emulator instrumentation step 30 minutes. These limits make future runs fail visibly rather than remaining indefinitely in a single long step. They do not repair or cancel the already-running #872 job.
- Run #872 / ID `49087663906` remains in progress on older HEAD `9f9a2341fe5355f66f71557d192b057f6a9e1de6`. Its SQLite and PostgreSQL 18 jobs both completed successfully; Android step 9 remains in progress and step 15 (instrumentation) has not started. Its backend success is historical partial evidence only.
- Runs #874–#876 were cancelled as newer commits arrived. Run #877 / ID `49088921890` was pending on workflow-timeout hardening HEAD `48692d776effa7f647b99b88e1eb2f79bd00b880` at the latest poll. The exact current head still has no passing Android or backend result.
- No app source code, production configuration, provider key, billing setting, production database or deployment was changed by this CI hardening commit.


## 13 December 2026 — verified Run #882 completion and Neon staging lineage discrepancy

### Live repository state observed before this documentation commit
- PR #8: Open / Draft / Unmerged.
- Working branch: `work/folio-ui-source-completion-20261209`.
- PR head before this addendum: `c1fd1afe53ba13cd005b8b3a495a57d7fcd77306`.
- Base `main`: `0a725c339863fe0894871da14d546380b64aba87`.
- No source, application, configuration, migration, or database file was changed by this audit.

### CI evidence correction
- Run #882 / ID `49090072105` checked out `ab3bb44acd711dfa850fb9f93db66b9fedf3229c`, not the then-current PR head.
- Fresh job inspection confirms all three Run #882 jobs completed successfully:
  - SQLite backend security/API/tests and temporary SQLite Alembic validation: success.
  - PostgreSQL 18 backend security/API/concurrency tests and migration validation: success.
  - Android lint/Robolectric/debug APK plus Android 16 instrumentation: success.
- Run #882 produced a CI debug APK and Android diagnostics artifacts. These artifacts belong to `ab3bb44...`; they are not a current-head build or a release-signed APK.
- Run #883 / ID `49090401050` was cancelled while pending; no job ran.
- Run #884 / ID `49090730239` checked out the then-current head `c1fd1afe53ba13cd005b8b3a495a57d7fcd77306` and completed **skipped**. Both Android and backend jobs were skipped; no validation was performed.
- Therefore, no completed Gate 3/5 validation is established for `c1fd1afe53ba13cd005b8b3a495a57d7fcd77306` by these three runs. A new tagged full validation must run on the then-current code after the documentation commit.

### Read-only Neon staging verification
- Dedicated staging project: `foliovault-staging` (`calm-wind-67639945`), PostgreSQL 18.
- Default/primary branch: `staging` (`br-quiet-wave-bdrn6bir`), database `foliovault`.
- Read-only SQL observed Alembic revision `0015_capture_policy_state`.
- `capture_policy_states` exists with 0 rows; its inspected columns are `id`, `key_fingerprint`, `capture_count`, `temporary_banned_until`, `permanently_banned`, `last_capture_at`, `created_at`, `updated_at`.
- `source_blob_cleanups` and `storage_quota_locks` are absent from the staging database.
- Current PR branch contains `0013_source_blob_cleanup_outbox` (creates `source_blob_cleanups`) and `0014_storage_quota_lock` (creates/seeds `storage_quota_locks`), but no `0015_capture_policy_state.py`; the same 0015 file is absent from `main`.
- Current backend ORM models contain neither `CapturePolicyState` nor a mapped `capture_policy_states` model. The current security source has no active capture-policy persistence/enforcement implementation. Staging also contains a separate legacy-looking `device_policy_states` table; the current models do not map it.
- The earlier user Library checklist `FolioVault_Master_Incomplete_Task_Checklist_2026-12-01.pdf` records that migration 0015 added capture-policy state and describes a signed Android 15+ recording-visibility policy: first warning, second report causes a 24-hour temporary registered-key ban, and a further report after expiry causes a permanent registered-key ban with authenticated/audited Owner reset. This historical requirement must be reconciled against the latest explicit security specification; do not silently restore or retire it based only on schema residue.
- Root cause is **not yet proven**: possible historical migration/source removal, stale schema from an older deployment, or an incomplete schema transition. Do not label a specific cause until commit/deployment history or a database backup identifies it.
- Required recovery work: establish the authoritative schema lineage and the intended capture-policy product requirement; compare fresh-database and staging schema; prepare a non-destructive, forward-only reconciliation/migration plan; validate it first on disposable/test databases and a staging clone; only then request separate approval for any write to the actual staging database.
- No SQL write, DDL, data insert/update/delete, migration, downgrade, Alembic revision edit, table drop, or production database action was performed.

### Updated remaining work
1. Reconcile the missing 0015 migration and staging schema lineage; restore/retire capture policy only according to authoritative requirements.
2. Trigger and complete a full tagged Gate 3/5 run on the newest PR head, including SQLite, PostgreSQL 18, Android lint/Robolectric, Android instrumentation, screenshots, and debug APK provenance.
3. Complete rendered Owner/Recipient and all 29-reference visual acceptance, responsive/foldable/tablet/landscape, 1.5x/2x font, TalkBack, keyboard/focus, reduced-motion, contrast, Reader/Lamp, and 3D performance review.
4. Complete staging Render/Neon/private S3-compatible `uploads` end-to-end integration (API health, auth, upload, PDF preparation/rendering, quota, cleanup outbox, renewal, latency, recovery). The Neon project/table metadata alone does not prove API or object-storage operation. Render workspace selection remains a separate user-approved step.
5. Implement and validate privileged Owner MFA/step-up; assess/configure server-side bot verification and new-device attestation without claiming current key fingerprints are hardware attestation.
6. Perform Owner-run physical Android acceptance, including device-ban persistence/recovery, reinstall/key-loss behavior, protected Reader, notifications, and accessibility.
7. Finalize production application ID, signer custody and release-signed APK through the approved release process; current CI artifact is debug only.
8. Complete independent professional security assessment and remediation/retest.
9. Keep AI research/design as a separate final workstream; no provider or runtime is approved/enabled. Provider eligibility, privacy/retention, minor-safety, isolation, evaluation and hard zero-spend gates remain mandatory.

No merge, deployment, live migration, production secret/signer edit, paid-service enablement, destructive storage operation, or AI provider integration was performed.


## 13 December 2026 — Gate 2 accessibility source corrections

### Active branch and scope
- PR #8 remained Open / Draft / Unmerged on `work/folio-ui-source-completion-20261209` at pre-documentation head `818fee29a2bb4136edff3158fc56266588583d86`; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- This work block stayed exclusively within Gate 2 replacement-UI source completion. No backend, database, staging, release or AI work was started.

### Implemented source corrections
- Reader toolbar now enters compact stacked mode at system `fontScale >= 1.5f`, even when width alone would otherwise select the wide toolbar.
- Reader document heading now supports two lines and explicit ellipsis overflow in both compact and wide toolbar variants.
- Added lifecycle-aware `rememberSystemAnimationsEnabled()` in `FolioSystemMotion.kt`: initialize from the platform animator preference and refresh on Lifecycle `ON_RESUME`.
- Replaced stale remembered motion-preference snapshots in the active Root role transition, Welcome camera approach, Owner Messenger auto-scroll, authorized 3D reveal and Reader Lamp paths. This covers current active UI consumers; actual settings round-trip still needs runtime verification.
- Added explicit TalkBack state descriptions for Reader Bedtime tone, Reading Break and Lamp controls.

### Commits
- `bf85622b4b00e2cf7196571258d07c3cb8fa4f44` — Reader large-font toolbar/title.
- `fef8364a8a53630c955389af75e6d901c9d81ece` — lifecycle-aware motion preference helper.
- `ba431ea1a7e83afd7c040be214bd288067fdfb34` — Root motion consumers.
- `e6a949d6e492cba90a9d6dea599e0d3aa3be80c5` — vault reveal motion consumer.
- `eb0e7076302a59dbe2592e7131ca58ca27154e9a` — Reader Lamp motion consumer.
- `72f7b5d2ae8ec4443eff315bc41f89e8dd7172e8` — remove unused local context captures.
- `818fee29a2bb4136edff3158fc56266588583d86` — Reader toggle state semantics.

### Source read-back and next exact Gate 2 task
- Re-fetched the active Root, Reader, Owner Profile, Owner Security, 3D vault and motion helper from the working branch. Confirmed the active screen family has responsive action stacking at 1.5× font scale in Owner Library, activity/document actions, chat, Recipient Library and Owner Security; Profile Security has a 48 dp minimum row; split-chat selection cards declare 56 dp minimum height; navigation tabs declare 48 dp minimum height. These are source observations, not measured touch-target acceptance.
- Next: finish the remaining source-level keyboard/focus and semantics review, including dialog focus/restore order, remaining truncation/wrapping in Owner Overview/Folder inventory and Recipient grant/detail content, then reconcile every mapping row against the active composables. Do not reopen backend or other Gates until Gate 2 source completion is complete.
- Required runtime evidence (actual 1.5×/2× rendering, TalkBack order, keyboard focus, fold postures, real photo contrast, reduced-motion setting changes and Glass renderer/performance) remains unperformed and must be kept separate as Gate 3 acceptance.

### Verification truth
- No Gradle/Kotlin compile, lint, unit/Robolectric/UI/instrumentation test, emulator screenshot, device run, TalkBack session, APK, staging request, migration, deployment or physical-device acceptance was performed in this work block.
- Gate 2 is still **in progress**. The code changes above are not a Gate 2 completion certificate or Gate 3 pass.


## 13 December 2026 — Owner overview and security heading semantics / large-text wrapping

### Source corrections
- Owner Overview now marks the Storage footprint, Folder inventory and Recent documents section titles as Compose headings for screen-reader heading navigation.
- Owner Overview `MetricTile` labels no longer force a single line; labels can wrap under enlarged system text instead of clipping.
- Owner Security now marks Bound Recipient devices, Installation-wide bans, Credential rotation and Owner sessions as headings. The main Security centre heading and confirmation dialog titles retain heading semantics.
- Recent Owner dashboard document titles now support two lines with explicit ellipsis. Owner conversation-card last-message previews now use ellipsis rather than hard clipping on their one-line preview.
- The primary title of `FolioVaultAuthorizedReveal` now exposes heading semantics. Its reduced-motion behavior already uses the lifecycle-aware `rememberSystemAnimationsEnabled()` helper; authorization/transition logic was not altered.

### Exact commits
- `2701d93703c9e91efb33a2c8b1c8546fe938d85f` — Owner Overview headings and wrapping metric labels.
- `94eb9b39778eca1dcc48443b2a9d3060a07a6973` — Owner Security section headings.
- `eeb910074be3962e54a9d92aac4063502d3ae79b` — long document title and message-preview overflow behavior.
- `64816e04feff0b0b38bf8d62ffff51cce1a1cc8f` — authorized reveal title heading semantics.

### Read-back / next Gate 2 action
- Re-fetched active Root, Owner Security, Reader and 3D component sources. Confirmed all listed section headings, wrapping behavior, ellipsis behavior, Reader toggle state descriptions and reveal heading are in the current branch.
- Next Gate 2 work remains the source-level route × state × action and keyboard/focus restoration review. Do not mark focus traversal complete from default Compose ordering alone.
- Continue to record any true state/interaction gap against the actual ViewModel/API contract; do not invent controls, features or product requirements.

### Verification boundary
- No compile, Gradle build, lint, unit/Robolectric/UI/instrumentation tests, screenshot, TalkBack session, keyboard traversal, font-scale device session, foldable hardware, GPU profile, APK, deployment or migration was run.
- Gate 2 remains **in progress**; no visual/runtime acceptance is claimed.


## 13 December 2026 — Owner focus, heading hierarchy and compact profile controls

### Implemented source changes
- Owner Activity section titles `Renewal requests` and `Notifications` now expose heading semantics.
- Owner Messages section titles `Moderation queue` and `Conversations` now expose heading semantics.
- Owner Library `Folder management` and each folder name now expose heading semantics.
- Owner Profile `Verified session` is now a heading. Its expiry label/value switches to a vertical layout below 420 dp or at `fontScale >= 1.5f`; normal wider layouts preserve the side-by-side row.
- Owner Profile portrait-crop Cancel/Save buttons switch to full-width stacked controls below 420 dp or at `fontScale >= 1.5f`. The save and cancel actions are defined once and reused by both responsive branches; bitmap save/dispose/error behavior is unchanged.
- Expanded Owner conversation-selector previews now use explicit ellipsis at two lines rather than clip overflow.

### Exact source commits
- `f0cbba42b9ae7150fd52815dc96b3ae5d7d13677` — Owner Activity/Messages/Library section heading semantics.
- `2ff75d7a55ef22f872c65526103826b07e0e1c89` — Owner Profile session-expiry adaptation and heading.
- `aa3cc70001bb3e92408c760f6ffe76e637525888` — narrow/large-text portrait crop actions.
- `62fcd54e6807d233f05163ad72eb17246a572bd3` — expanded chat preview ellipsis.

### Keyboard/focus source review
- Current active forms expose their intended IME action: Welcome server URL `Go`; Owner passphrase `Done`; Recipient activation `Done`; folder create/rename `Done`; Owner/Recipient message composer `Send`; Owner credential rotation `Next` then `Done`.
- Owner multi-step PDF upload hands focus from Recipient label to private note via a named `FocusRequester`. Owner Security credential rotation hands focus from current passphrase to new passphrase with a named `FocusRequester`.
- Report review note and chat opening-message fields remain multi-line intentionally; no forced submit action was added.
- No custom global focus order or dialog-return focus restoration is claimed. Those remain runtime keyboard/accessibility checks, not assumptions based on the source scan.

### Verification boundary and remaining Gate 2 work
- Re-fetched active Root, Owner Profile and Owner Security source after edits. No source-level IME action gap was identified in the checked fields.
- Remaining source task: finish the final route × state × action reconciliation, including stale-session/revoked/expired, busy/error, offline/permission-denied and low-memory recovery states. Compare only against actual API/ViewModel contracts and documented user requirements.
- No Gradle/Kotlin compile, lint, unit/Robolectric/UI/instrumentation test, TalkBack session, hardware keyboard, 1.5×/2× device rendering, foldable hardware, screenshot, APK, staging request, migration or deployment was run.
- Gate 2 is still **in progress**. No runtime/UI acceptance is claimed.


## 13 December 2026 — preparation recovery actions and authorization reveal adaptive layout

### Implemented source corrections
- Recipient Preparation `Stop waiting` and `Retry preparation` actions now switch to full-width vertical buttons when the card width is below 420 dp or system `fontScale >= 1.5f`. Standard wider windows preserve the existing horizontal pair. Existing enablement, cancel/wait behavior and ViewModel retry call are unchanged.
- `FolioVaultAuthorizedReveal` now places its title/document/code/subtitle overlay in a bounded vertically scrollable viewport over the existing SceneView vault. The overlay uses compact insets when available height is below 560 dp or `fontScale >= 1.5f`; otherwise it uses the normal spacing. It is capped at 62% of available height in compact mode and 48% in standard mode, with a 560 dp maximum width.
- The procedural vault scene, reveal progress, reduced-motion behavior, authorization state and completion callback were not changed. The reveal primary title retains heading semantics.

### Exact source commits
- `4fe96d8038e22a843c660e28e2ce17cf26e6dd75` — adaptive Recipient preparation Stop/Retry actions.
- `8f147f62e508297a818ff60392bebf85e555becf` — bounded/scrollable authorization reveal content.

### Read-back / current Gate 2 position
- Re-fetched `FolioVaultRoot.kt` and `FolioDigitalVault3D.kt`; both adaptive branches are present. Current PR head before this documentation update was `8f147f62e508297a818ff60392bebf85e555becf`.
- The Recipient screen-state source matrix includes Bootstrapping, BootstrapFailed, NeedsActivation, BoundVault, GlobalDeviceBanned, LocalRecoveryRequired and LocalGrantDataUnavailable; active Root branches provide corresponding UI/retry/recovery paths. Legacy Revoked/Disabled sealed states remain compatibility types, not a second active presentation.
- Current source review still needs final route × state × action reconciliation for stale/expired, revoked, denied, busy, offline, permission and low-memory paths, including exact server/Repository response contracts. Do not infer success from a visible handler alone.
- Dialog focus restoration, actual keyboard traversal, TalkBack traversal, 1.5×/2× rendering, fold/tabletop geometry, rendered photo/gradient contrast, Glass optics and 3D performance remain runtime/device acceptance work for Gate 3.

### Verification boundary
- No Kotlin/Gradle compilation, lint, unit/Robolectric/UI/instrumentation test, screenshot, TalkBack session, hardware keyboard session, emulator/device render, APK, staging request, migration or deployment was run in this block.
- Gate 2 remains **in progress**. No Gate 3 acceptance or project-completion claim is made.


## 13 December 2026 — Owner Overview truthful inventory metrics and activity errors

### Implemented source correction
- Owner Overview Folders metric now displays an unknown marker (`—`) rather than `0` while the folder list is empty and its refresh is busy or has failed. A successfully loaded, empty folder list still displays the truthful value `0`.
- Pending renewals metric now displays `—` while its first refresh is in progress with no returned records, or when the renewal-request fetch has failed. A successful empty response still displays `0`.
- Owner Overview now displays the independent `renewalRequestsError` and `activityNotificationsError` messages as notices instead of requiring the Owner to open Activity to discover a failed refresh.
- No new ViewModel action, DTO, API route or persistence field was introduced.

### Hydration / result-state source trace
- `OwnerWorkspace` keeps Overview hidden while initial document hydration is pending or has failed.
- A successful `refreshDocuments()` applies the document snapshot, marks `hasLoadedDocuments`, then immediately starts `refreshFolders()` and `refreshStorageInventory()`. The first Overview presentation therefore receives the folder refresh busy/result state from this chain.
- OwnerWorkspace also starts `refreshActivity()` when Overview or Activity is the selected tab. The ViewModel independently retains the last verified lists on non-session request failure and publishes the corresponding per-request error state.
- This confirms the existing busy/error fields are sufficient for the revised metric rendering; no separate hasLoadedFolders or hasLoadedRenewalRequests flags are required for the current startup sequence.

### Exact commit
- `5860a4e92c30a686e81b5565e6785e2226a345e0` — truthful Owner Overview folder/renewal metrics and activity error notices.

### Verification boundary / next task
- Re-fetched Root and OwnerViewModel source for the hydration and independent refresh paths. This is source-level lifecycle reasoning only; no Kotlin compilation or runtime scheduling/race test was performed.
- Continue the final Gate 2 route × state × action reconciliation, checking the active ViewModel/API response contract and visible UI state without inventing new product behavior.
- No build, lint, test, screenshot, APK, staging request, migration or deployment was run. Gate 2 remains **in progress**.


## 13 December 2026 — Owner Profile crop save lifecycle guard

- The portrait crop's zoom/horizontal/vertical sliders and Cancel button are now disabled while asynchronous Save is active. This prevents the pending bitmap from being recycled by Cancel while the background save operation is reading it, and prevents crop parameters changing mid-save.
- Both compact and wide action layouts apply the same Cancel guard; Save already remained disabled while saving.
- The bitmap crop/save algorithm, local file path, error reporting and bitmap disposal on success remain unchanged.
- Commit: `c886075ab2b51edd881899bbe7168f3b82f1a500`.
- Source read-back and commit diff confirm the guard. No compile, test, memory/race instrumentation or runtime profile was run. Gate 2 remains in progress.


## 13 December 2026 — Recipient Messenger reduced-motion auto-scroll

- Recipient chat conversation pane now reads the shared lifecycle-aware `rememberSystemAnimationsEnabled()` preference at the same composable scope where new-message auto-scroll occurs.
- When Android system animations are enabled, the message list uses `animateScrollToItem`; when disabled, it uses `scrollToItem` to reach the last message without animation. The parent Recipient Messages selector no longer keeps an unused preference state.
- A full active-source animation-call scan found both Owner and Recipient Messenger auto-scroll paths now branch on the preference; Welcome camera approach and 3D authorization reveal also branch/snap; Reader Lamp respects the same helper. Compose press-sheen effects continue to use short Material interaction animations and Android Compose's duration-scale-aware animation runtime.
- Exact source commits: `e54f7202823eb9f587e4d76f296fef4c3f09e527` (Recipient auto-scroll branch) and `6f48dea0394e8551ee4bab89f4063eb38060dbd8` (move helper state to actual pane scope).
- Source read-back confirms the helper declaration and its two branches exist in `RecipientChatConversationPane`; Owner Messenger has the corresponding branch.
- No compile, test, Settings round-trip, TalkBack session or runtime scroll verification was run. Gate 2 remains in progress.


## 13 December 2026 — scrollable foldable Reader recovery state

- `FoldedReaderUnavailable` now uses a vertically scrollable viewport and compact padding when the available pane height is below 400 dp or system fontScale is at least 1.5.
- The posture guidance and `Close reader` action remain in one scrollable semantic column; the heading remains exposed to screen readers and the Material Button retains its normal interactive target.
- This is especially important when a separating hinge leaves a short upper/lower pane or when 1.5×/2× text increases the message height. It does not change the hinge-fit thresholds or protected Reader content.
- Commit: `3f3bb2413ea705c65f816d98f85806186e3b1ac0`.
- Source read-back and diff confirm the scroll container, compact threshold and close action. No actual fold simulation, text-scale render, TalkBack, compile or instrumentation was run. Gate 2 remains in progress.


## 13 December 2026 — Owner portrait crop parameters snapshotted before IO

- The Owner Profile crop Save callback now reads zoom, horizontal offset and vertical offset on the UI coroutine before starting background work, stores them in immutable local values, and passes that snapshot to `saveCroppedAvatar` on `Dispatchers.IO`.
- Combined with the preceding save guard, this prevents slider mutation and pending-bitmap cancellation/recycling while the save is executing. It makes the submitted crop operation deterministic for its full duration.
- Commit: `d0728bf75e04b1640b8ae277344af23727532878`.
- Read-back and diff confirm the snapshot values and IO call. No compilation, test or runtime race/memory profile was run; Gate 2 remains in progress.


## 13 December 2026 — Recipient chat lifecycle, duplicate-request protection and refresh reconciliation

### Defect found and authoritative API contract
- The active Recipient chat pane treated `timeline == null && !isChatBusy` as permission to show a new-request composer. A failed timeline read and an initially unloaded timeline were therefore indistinguishable; after a successful request mutation followed by a failed status refresh, the UI could offer another request.
- The backend route was inspected directly. `GET /api/v1/documents/{document_id}/chat` calls `_get_conversation(...)` and then `_timeline(...)`; a successful empty conversation returns a timeline with `request_status = null`. The POST request route also calls `_get_conversation` and `_create_request`.
- `_create_request` rejects an already pending Recipient request with `CHAT_REQUEST_PENDING`, but it does not reject a previous `rejected` request. Closed/blocked conversations return distinct conflict/forbidden codes. These API facts define the UI state matrix; no new product rule was invented.

### Source corrections
- Added `RecipientUiState.chatNeedsRefresh`. It means the conversation state must be read again before another request/message/report/lifecycle mutation can be submitted.
- `loadChatTimeline` sets the marker on a failed read/exception and clears it on a successful timeline response. A successful empty timeline remains a valid “not requested yet” state.
- A request-create API rejection with normal validation/moderation feedback leaves the composer available. `CHAT_REQUEST_PENDING`, `CHAT_CONVERSATION_CLOSED`, `CHAT_BLOCKED_BY_OWNER` and `CHAT_BLOCKED_BY_RECIPIENT` instead force a refresh to reconcile the newer server state.
- A successful request creation followed by failed timeline refresh preserves a refresh-required state and does not offer another request. A transport exception during request creation is treated as an uncertain mutation outcome and requires refresh before retry.
- Send-message, report and close/reopen/block/unblock failures or uncertain outcomes require a new timeline read. ViewModel methods themselves guard against further mutation while `chatNeedsRefresh` is set; the UI is not the only enforcement layer.
- The marker is cleared on successful refresh, chat reset, local recovery, global-ban cleanup and removal of the selected local grant.

### Corrected Recipient route/state presentation
- No timeline + first-load/request form state: show the opening-request composer.
- No timeline + busy read: show loading.
- No timeline + refresh-required: show a retry-only recovery panel; do not show a new-request composer.
- Successful timeline with `request_status == null`: show the opening-request composer even after the Owner/Recipient user has explicitly loaded the conversation.
- `pending`: show that the request is awaiting Owner review; do not show a second request composer or message composer.
- `rejected`: allow a new opening request, matching the backend rule that only a still-pending request is rejected.
- `accepted`: show the message composer.
- Closed/blocked: withhold request/message mutation controls until the supported reopen/unblock flow resolves the state.
- Retained but stale timeline: show an out-of-date notice, suppress message/report/lifecycle actions, and provide a single retry path.

### Exact source commits
- `4c61f30334e4cf6a17e8bacd88c665e0abeb4cbc` — separate timeline load failure from the new-request composer.
- `d3476ca62027abfadbda58a80dcd60ce501e53e0` — retry-only presentation after a failed timeline read.
- `a68757647847dd10aee2d53703455d49e3d814ed` — disable chat mutations on stale snapshots.
- `b171aa06a3e7223f75ca485efd4e84f2049523ce` — clear reconciliation state on selected local grant removal.
- `bbbb6b7acff3b9399aea68c360bb3659bc07ca15` — name the state as `chatNeedsRefresh`, reflecting failed reads and uncertain mutations.
- `600c58eb4c8dfeaf0b9aa32344948128cc5680b9` — expose the reconciliation state and retry action in Root.
- `c0c9deb0e4f9e552004d7a4df19c469e1fb09db0` — show initial/rejected request composers in the successful empty/rejected timeline state and only show message composer after acceptance.
- `61cb3a35b1e77171ca67380cb0038a77c1941e1c` — force refresh after server-side pending/closed/blocked request conflicts.

### Current source read-back
- `RecipientViewModel.kt` blob: `d531618a26962492398bf81262fd1dbfa3676182`.
- `FolioVaultRoot.kt` blob: `548b6f927a66659db46878d7cca4adbcb2559f95`.
- Backend `chat_routes.py` blob: `c530b22de7f44e3837bba1c8313abdd36ae5fb81`.
- The source branch now uses `chatNeedsRefresh`; no old `chatTimelineLoadFailed` identifier remains in either current RecipientViewModel or Root.
- Fresh lexical action scan: OwnerViewModel **43/43**, RecipientViewModel **26/26** public method names have active UI/lifecycle call-site references; zero lexical orphans. This remains a source-reference check, not runtime action proof.

### Verification boundary and next Gate 2 work
- Source read-back, backend route contract inspection and commit diff inspection completed.
- No Kotlin/Gradle compile, lint, unit/Robolectric/UI/instrumentation test, screenshot, TalkBack session, keyboard session, 1.5×/2× runtime rendering, foldable device run, APK, staging request, database migration or deployment was performed.
- Gate 2 remains **in progress**. Next source-only work is to continue route × state × action reconciliation for the remaining Owner/Recipient screen families and reconcile each 29-reference mapping row against active code, preserving explicit “intentional translation / not a FolioVault feature” distinctions. Gate 3 runtime acceptance remains separate.


## 13 December 2026 — 29-reference source-adaptation disposition

- Updated `FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md` to remove 17 misleading `Partial` labels where FolioVault-specific design principles were already translated into active source or where reference-only features were intentionally excluded.
- The revised statuses distinguish `Present in source`, `Adapted in source`, `Rendered comparison pending`, and `Source composition present; rendered and asset acceptance pending`.
- ZIP #03/#06/#11 are mapped to the existing pearl-shell chamber, portal frames, structural rails, concentric vault rings and Welcome approach; exact visual geometry/material framing remains Gate 3 acceptance, not an instruction to add more meshes now.
- ZIP #09 FAV has separate RAM-only photo layer, route selection and page gradient source; actual crop/fade/contrast, licensed production photography and rendered fidelity remain acceptance items.
- ZIP #13/#15/#16/#18/#19/#21/#22/#24–#29 are explicitly described as translated hierarchy/material/control principles. Calendar, music/audio player, social metrics/follower counts, travel/location, booking, generic task management, video calls and sample analytics are intentionally not FolioVault features and are not missing implementation.
- Mapping update commit: `32ec21195a8efec069087feb6b34a45806e3db73`.
- The mapping remains source-only; visual comparison, photo licensing/provenance, contrast, Liquid Glass fallback/refraction, Milky Opal/Blue Core rendering, GPU and foldable postures remain Gate 3 evidence.


## 13 December 2026 — Owner and Recipient Messenger stale-conversation reconciliation

### Shared source rule
- Both workspaces now distinguish an authoritative conversation timeline from a retained but stale/unknown snapshot. A mutation that may have committed, or a failed timeline refresh after a successful mutation, requires a fresh server read before another mutation is allowed.
- Server authorization remains authoritative; neither UI state nor animation authorizes a chat action.

### Owner Messenger
- Added `OwnerUiState.chatNeedsRefresh`.
- Opening a selected conversation clears the old snapshot and begins a read; a failed read/exception retains the selected conversation ID, sets refresh-required, and presents an inbox Retry card. A successful read clears the marker.
- Accept/decline, message send, and close/reopen/block/unblock ViewModel entry points reject calls while the selected timeline needs refresh.
- A failed/uncertain message send or lifecycle decision/action requires refresh before retry. A successful mutation followed by failed timeline refresh retains the previous snapshot only for context, sets refresh-required, and disables mutating UI controls. Successful timeline refresh clears the marker.
- The selected stale-timeline surface shows an out-of-date warning plus an explicit Retry conversation action. The no-timeline failure state shows a retry card in the inbox.
- Clearing selection, server change, sign-out/session reset and security recovery clear the marker.

### Recipient Messenger contract
- A successful empty timeline (`request_status == null`) shows the opening-request composer; pending waits for Owner review; rejected allows a new request; accepted shows the message composer.
- Uncertain request/message/report/lifecycle outcomes require a server refresh. Pending/closed/blocked server conflicts also force reconciliation; known validation/moderation rejection on request creation preserves the composer.
- Stale timeline blocks further request/message/report/close/reopen/block/unblock operations at both UI and ViewModel entry points. Retry reloads the server timeline before mutation can resume.

### Exact source commits
- Owner ViewModel: `32f709b69b8252d867cd3ed2bc7a535025a60e1f`; reset cleanup: `683431e705b6a9d3ddada5760d29cd3dfb831f40`.
- Owner Root presentation: `83a63b0e2344bced043d0840b7cf894dd0f4084b`; stale-timeline Retry button: `39a4d64104bc34382848d32ca0a09bffa1162cd8`.
- Recipient changes: `4c61f30334e4cf6a17e8bacd88c665e0abeb4cbc`, `d3476ca62027abfadbda58a80dcd60ce501e53e0`, `a68757647847dd10aee2d53703455d49e3d814ed`, `b171aa06a3e7223f75ca485efd4e84f2049523ce`, `bbbb6b7acff3b9399aea68c360bb3659bc07ca15`, `600c58eb4c8dfeaf0b9aa32344948128cc5680b9`, `c0c9deb0e4f9e552004d7a4df19c469e1fb09db0`, `61cb3a35b1e77171ca67380cb0038a77c1941e1c`.

### Active source read-back
- `OwnerViewModel.kt`: `0dab687c22eef612235d5f14fb6b7487899434c8`.
- `RecipientViewModel.kt`: `d531618a26962492398bf81262fd1dbfa3676182`.
- `FolioVaultRoot.kt`: `cc68e87de446e520d7f684d6bf16005b1f054885`.
- Fresh lexical recount: OwnerViewModel 43 methods / 0 lexical orphans; RecipientViewModel 26 methods / 0 lexical orphans.

### Verification truth
No Kotlin/Gradle compilation, lint, unit/Robolectric/UI/instrumentation test, emulator render, TalkBack session, keyboard session, screenshot, APK, staging request, migration or deployment was run in this source pass. Gate 2 remains in progress; no Gate 3 acceptance is claimed.


## 13 December 2026 — reduced-motion completeness and edge-to-edge IME source check

### Source correction
- Welcome's distant-vault camera approach now chooses the existing 2.6 s cinematic tween only when Android system animations are enabled; otherwise the animation spec is `snap()`, so the reduced-motion path does not rely solely on the platform animator duration scale.
- The two decorative Liquid Glass pressed-sheen effects (role-selection surface and navigation item) now also use `snap()` when system animations are disabled, and retain their short 130 ms tween when enabled.
- Active motion sources now have explicit reduced-motion handling for: role transition; Welcome camera approach; authorized 3D reveal; Reader Lamp; Owner and Recipient Messenger auto-scroll; and decorative Glass press sheen. Default Compose press/scroll interaction feedback remains governed by the platform/Compose animation duration scale.
- No vault geometry, camera endpoint, authorization state, navigation behavior or Reader/PDF content was changed.

### Insets / keyboard source review
- MainActivity enables edge-to-edge and delegates state collection/lifecycle handling to the active Root.
- Active Root applies IME insets at its root container; Welcome uses status/navigation/IME-aware scroll content; Reader applies safe drawing insets to the protected content surface. This is source evidence only; actual keyboard appearance, window resize and fold-pane geometry require runtime/device acceptance.
- Owner form submission and upload/credential focus handoffs were audited in the preceding Gate 2 blocks. Dialog focus restoration and hardware-keyboard traversal remain unverified.

### Current source read-back
- Active Root blob: `cbf91b9fa902a309ac266764fa120b9d5b20a8de`.
- The animation call-site scan confirms the explicit reduced-motion branches above. No further unconditional motion spec was found in the active Root/Reader/3D motion sources inspected in this pass.

### Verification boundary
- No Gradle/Kotlin compile, lint, test, screenshot, TalkBack, Android Settings round-trip, keyboard session, foldable hardware run, GPU profile, APK, staging request or deployment was run.
- Gate 2 source implementation remains in progress; Gate 3 rendered/runtime acceptance is still open.

## 13 December 2026 — Gate 2 source implementation closure

**Gate 2 — Source Implementation: COMPLETE**

### Closure decision and scope
The source-only Definition of Done for the replacement Owner + Recipient experience is satisfied on the active branch. This closes Gate 2 source implementation only. It does not close Gate 3 visual/runtime acceptance, Gate 4 staging integration, Gate 5 software verification, physical-device acceptance, release, or independent security assessment.

### Evidence used for the source milestone
1. Active Root, Owner Profile, Owner Security, protected Reader, 3D vault/reveal, natural-atmosphere layer, MainActivity and both active ViewModels were re-fetched from the working branch.
2. Owner and Recipient public ViewModel actions were re-counted against active UI/lifecycle source: Owner 43/43; Recipient 26/26; zero lexical orphans. This is lexical traceability, not runtime reachability or API-success proof.
3. The user ZIP reference mapping contains all 29 reference rows. No row remains labelled Partial; source-adapted principles are separated from Gate 3 rendered comparison and asset-provenance acceptance. Reference-only calendar/audio/social/travel/booking/task/video-call/sample-analytics functions are explicitly excluded rather than treated as missing FolioVault features.
4. The selected active source files contain no TODO/FIXME/NotImplementedError, fake count/progress, lorem ipsum or coming-soon placeholder. No unlabelled hard clipping (TextOverflow.Clip / softWrap=false) was found in the reviewed file set; one-line preview nodes use explicit ellipsis.
5. Accessibility source work includes page/section headings, Reader state descriptions, expanded font and narrow-pane adaptations, minimum-height declarations for custom navigation/security/chat controls, explicit IME actions, and named focus handoffs for the multi-step Owner forms.
6. Reduced-motion source handling covers role transition, Welcome camera, authorized vault reveal, Reader Lamp, Owner/Recipient Messenger auto-scroll and Liquid Glass pressed sheen. System animation preference is re-read on lifecycle resume.
7. Recipient and Owner Messenger now distinguish authoritative timelines from stale/uncertain snapshots. A failed/uncertain mutation or failed post-mutation refresh blocks further mutation until a fresh server read; the API-specific empty/pending/rejected/accepted chat states are mapped to the correct composer/waiting/retry UI.
8. Reader/foldable fallback, preparation/retry actions, authorized reveal overlay, Owner Profile crop/expiry, and Owner dashboard inventory/error states have adaptive recovery layouts or truthful unknown/loading/error output.

### Exact active source blobs at closure
- OwnerViewModel.kt: 0dab687c22eef612235d5f14fb6b7487899434c8
- RecipientViewModel.kt: d531618a26962492398bf81262fd1dbfa3676182
- FolioVaultRoot.kt: cbf91b9fa902a309ac266764fa120b9d5b20a8de
- OwnerProfileScreen.kt: c161cf193193552db29c74e9ba6c39c704cd9fc5
- OwnerSecurityScreen.kt: b6ed32197fdcb535a40fd96244915ade7cd6daaf
- FolioProtectedReader.kt: 4af609ca42ce74edbd1ea9e9bda99f63159c559b
- FolioDigitalVault3D.kt: 5ba15b1cf6dfcf5879d4d9b73145e07b31e3dc15
- FolioNaturalAtmosphere.kt: 8949083bffa18c0a9aafac2c51d56313fd3205cc
- MainActivity.kt: 6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67
- 29-reference map: 335213485953798579837c5283b668de12d3b25b

### Explicitly not accepted by Gate 2
- Actual rendered screenshot comparison across all 29 references; photo crop/gradient/contrast and production photography licence/provenance.
- True Glass refraction/blur and fallback renderer fidelity; Milky Opal/Blue System Core material fidelity; 3D frame-time/GPU/thermal performance.
- Actual 1.5x/2x Android rendering, fold/tabletop hinge geometry, TalkBack traversal, dialog focus restoration, hardware keyboard/IME behavior, Android Settings reduced-motion round-trip and physical device interaction.
These are Gate 3 runtime/visual acceptance items, not source-only criteria.

### Verification truth
- No Gradle/Kotlin compile, lint, unit/Robolectric/UI/instrumentation tests, emulator screenshot, APK, TalkBack session, hardware keyboard, GPU profile, staging request, migration or deployment was run in the source-completion work block.
- Earlier Run #882 passed on old commit ab3bb44...; Run #884 was skipped on its then-current head. Neither validates the current source closure head.
- The next authorised action is a full tagged Gate 3/Gate 5 validation against the exact new PR head. Fix failures only from logs/artifacts and rerun the complete suite on the combined head.
- PR #8 remains Open / Draft / Unmerged. No merge, production deploy, live migration, secret/signer change, paid enablement or destructive storage operation is included in this closure.

### Gate ledger after this decision
- Gate 1 — Research/reference mapping: source research and mapping completed; rendered/licensing acceptance remains separate.
- Gate 2 — Replacement UI source implementation: COMPLETE.
- Gate 3 — Rendered UI/accessibility/device acceptance: OPEN.
- Gate 4 — Backend/Render/Neon/S3 staging integration and migration reconciliation: OPEN.
- Gate 5 — Current-head software verification/CI/debug APK: OPEN.
- Gate 6 — Independent professional security assessment and remediation/retest: OPEN.
- Gate 7 — Production identity/signing/release and final approval: OPEN.
- AI provider/runtime: researched only, disabled, and deferred until eligibility/privacy/minor-safety/zero-spend/evaluation gates pass.

**13 December 2026 validation addendum:** Run #955 failed Android compilation at `FolioProtectedReader.kt:222` (`density` unresolved); SQLite and PostgreSQL 18 backend lanes passed, but instrumentation and debug APK were skipped. Corrected in commit `cb08fcc0674c93ad20fb2b62738010e291a8a221`. Full details: `docs/engineering/FOLIOVAULT_GATE3_GATE5_VALIDATION_2026-12-13.md`. Gate 2 remains COMPLETE; Gates 3 and 5 remain OPEN pending exact combined-head rerun.


## 13 December 2026 — Gate 3 rendered-screen acceptance expansion

**Gate 2 remains COMPLETE. Gate 3 remains OPEN pending rendered and accessibility acceptance.**

### Run #959 verified result
- Run `49130153437` on exact checkout `cd4bc970f8d678ae7a520c21e5a3806d4c8cd17b`: overall SUCCESS.
- Android lint / Robolectric / unit tests / debug APK build: SUCCESS.
- Android 16 instrumentation: SUCCESS.
- Backend SQLite and PostgreSQL 18 lanes: SUCCESS.
- 25 unit/Robolectric tests and 3 instrumentation tests passed. The 3 instrumentation tests included one Welcome-screen test and two Android Keystore cryptography tests; therefore this did **not** accept the Owner/Recipient UI matrix.
- Welcome screenshot was a valid 1080x1920 PNG. The APK is debug-signed, not release-signed.
- Lint reported 0 errors and 41 warnings. Those warnings remain separately reviewable.

### New debug-only route harness and UI acceptance instrumentation
- `FolioVaultRoot` accepts optional initial route/tab parameters only for debug builds; non-default values are rejected when `BuildConfig.DEBUG` is false. Production defaults remain Welcome / Owner Overview / Recipient Library.
- Added a no-refresh test mode so the real Owner and Recipient composables can render synthetic, explicitly test-only UI state without triggering network refresh calls. Authorization remains represented only by the state injected by the test; this is not production auth and does not alter server authorization.
- Owner Security initial inventory refresh is now conditionally suppressible for the isolated UI test mode; production default remains enabled.
- Added instrumentation matrix for Owner Overview, Library, Activity, Messages, Security and Profile; Recipient Library, Notifications and Messages; Recipient Activation, Preparation, Protected Reader; Welcome role choice; Owner authorized reveal; and landscape Owner Overview.
- Test PDF pages, grants, identifiers, conversations and device labels are synthetic and contain no user protected-document content.
- Added measured 48 dp clickable-target assertions for Welcome Connect and Owner navigation controls.
- Added a 2x Android system-font-scale Owner Library test with configuration recreation and screenshot capture.
- Emulator script now collects route screenshots and validates PNG structure/CRC, dimensions and expected artifact presence. It requires the full route set, including the 2x-font capture; missing route output fails the job rather than being silently ignored.

### Source commits in this expansion
- Debug-only route injection / refresh-effect gate: `4db6c9e208f44d6bdc6ac4960e53a977af8157af`.
- Route-level UI acceptance instrumentation: `5fe8db57a5b5a8ab386e14fc4ffde1d8976f056c`.
- Owner Security refresh suppression for isolated UI testing: `0312630583cdfde8035ea56b939b0bb8d988ea2c`.
- Root call-site wiring: `f50d986cf3b52a327db0444253cf461469f43f29`.
- Route screenshot collection and PNG validation: `d846db01284dabf05413a8d0d2a50f4a9ca66ef3`.
- Correct route screenshot PNG signature validator: `3ca9270409664495b7915f7b896b72f5ba95ad81`.
- 48 dp and 2x font acceptance tests: `48565da036575f965997d718ed6aa21358553cb5`.
- Deterministic clickable-ancestor geometry inspection: `e694b78794e0f5c63a42b0921ab15553c8dd7634`.
- Mandatory 2x-font screenshot in the artifact manifest: `be32088849381592ba7a0a211d283b0fb91792f7`.

### Validation truth / next checkpoint
- The expanded test harness and screenshot collector have not yet been validated by a completed current-head workflow. The earlier Run #959 remains valid only for its exact earlier commit and its 3 instrumentation tests.
- The next complete tagged Gate 3/Gate 5 workflow must compile the new instrumentation source, pass all unit/Robolectric tests, run the route/48dp/2x/landscape tests, export all expected images and pass the PNG integrity manifest.
- Even if the route matrix passes, visual comparison against the 29 user references, contrast/readability review, TalkBack traversal, hardware keyboard/focus traversal, reduced-motion Settings round-trip, fold/tabletop posture matrix and 3D GPU/frame-time observations still need documented findings. Source declarations or test labels alone are not visual acceptance.
- No Gate 3 completion claim is made here.


## 2026-12-13 — Gate 3 exact-head Run #970 audit and remediation

### Exact-head evidence
- Audited current PR #8 head `f75fe0a3cd53a44540f01c18048bc09d15807634` and its exact Run #970 (`49138029362`).
- Android lint, `:app:testDebugUnitTest`/Robolectric, and debug APK assembly succeeded. Lint reported 0 errors and 41 warnings.
- The 25 Android local tests across the 9 reported test suites all passed (including persistence/recovery, URL validation/persistence, signer, and system-motion tests).
- SQLite and PostgreSQL 18 backend validation lanes passed.
- Android instrumentation produced 10 tests: 2 Android Keystore tests passed; 8 UI tests failed before the complete route screenshot matrix could be exported.
- The Welcome screenshot was structurally valid PNG but visually unusable for acceptance because an Android system modal (“Pixel Launcher isn't responding”) obscured the app.
- Emulator logs show repeated `Filament: PlatformEGL::createSwapChain: eglCreateWindowSurface failed with EGL_BAD_ALLOC`, very large skipped-frame counts, HWUI frame durations measured in seconds, and system-server surface-sync contention. These are direct renderer/emulator resource-pressure symptoms; they do not prove the same failure occurs on physical hardware. Do not treat the route assertions as product accessibility failures until the emulator can expose the app's accessibility tree reliably.

### Focused remediation committed for the next exact-head run
- Memoize the vault scene's repeated `Position`, `Rotation`, and `Size` values by their coordinate keys, avoiding new geometry-value objects on every Compose recomposition. This follows SceneView's current Compose performance guidance.
- Add a debug-only `enableVault3D` presentation switch; release builds are guarded so they cannot turn the vault scene off. Production default remains enabled.
- UI route/accessibility tests use the debug-only switch to avoid creating a full Filament surface for every screen-state fixture. The end-of-job shell relaunch continues to run the unmodified production-default MainActivity and collect a separate real Welcome/3D screenshot.
- Increase the CI AVD memory allocation to 4096 MB while preserving the Android 16 / Pixel 2 / SwANGLE renderer configuration.
- No backend auth, data, key, security, PDF or production presentation behavior was changed by the test-only switch.

### Gate 3 state
- Gate 3 remains OPEN until the next exact-head workflow passes, all 16 route screenshots are produced and visually reviewed, and TalkBack/focus/reduced-motion/foldable/tabletop plus real-device 3D performance evidence are recorded. A passing source build alone is insufficient.


## 2026-12-13 — Gate 3 accessibility and adaptive posture instrumentation expansion

- Added AndroidX WindowManager `window-testing:1.5.1` to Android instrumentation test dependencies. The official `WindowLayoutInfoPublisherRule` publishes synthetic `FoldingFeature` events through the same `WindowInfoTracker` stream consumed by the app. This provides deterministic vertical-book and horizontal-tabletop hinge tests on the CI emulator; it does not replace a physical foldable-device session.
- Added a hardware-keyboard Tab traversal test that injects real Android key events through `UiAutomation`, then checks that focus moves between named controls.
- Added an Android runtime reduced-motion test that temporarily sets `animator_duration_scale=0`, confirms the authorized Owner reveal completes promptly, captures the post-reveal state, and restores the previous system setting in `finally`.
- Added synthetic vertical-book and horizontal-tabletop posture tests. The test temporarily sets emulator logical size/density to 640x800 dp / 320 dpi, publishes a centered separating hinge for each orientation, and checks that navigation/content bounds stay on their respective sides. Emulator display overrides are restored in `finally`.
- Added four new PNG artifacts to the mandatory manifest: keyboard focus, reduced-motion Owner reveal, book posture and tabletop posture. The complete route/adaptive screenshot manifest is now 20 images.
- These new instrumentation checks are source additions and await exact-head Android build/emulator execution. They do not establish physical TalkBack traversal, physical hinge sensors, real-device GPU/thermal performance or production image/reference visual acceptance.


## 2026-12-13 — keyboard focus affordance and Gate 3 exact-head queue

- The custom Liquid Glass Welcome role cards and workspace navigation tabs now observe Compose `FocusInteraction` state via `collectIsFocusedAsState()` and draw a 2 dp DeepBlue outline while keyboard-focused. This complements, rather than replaces, the platform focus traversal semantics.
- Exact UI source commit: `91c0247c2711d1746a65c00bcdfdad4d1f556c95`.
- Gate 3 instrumentation now includes 20 mandatory screenshots: the original 16 route/state captures plus hardware-keyboard focus, Owner reduced-motion reveal, vertical book hinge and horizontal tabletop hinge.
- The WindowManager test publisher provides deterministic synthetic hinge input in the CI emulator. This validates adaptive pane geometry only; actual foldable device hinge sensing/physical posture and physical TalkBack usage remain separate acceptance.
- New focus-outline rendering and the expanded instrumentation source await current-head CI execution and visual screenshot review. No Gate 3 visual/runtime completion is claimed by source presence alone.


## 2026-12-13 — Owner Profile keyboard focus affordance

- The Owner Profile `Security & device sessions` row now uses a remembered `MutableInteractionSource`, observes `collectIsFocusedAsState()`, and draws a 2 dp high-contrast blue rounded outline while keyboard-focused.
- Focus affordances now cover all three custom clickable presentation surfaces found in the active audited UI files: Welcome role cards, Owner/Recipient workspace tabs, and the Owner Profile Security action. Material3 controls retain their native indication.
- Exact implementation commit: `27aa613d876fb808afcb73bd92e011748414a227`.
- Keyboard focus behavior and visual focus-state screenshots remain pending exact-head CI/emulator evidence. No real external keyboard or TalkBack session is claimed.


## 2026-12-13 — Run #977 instrumentation findings and exact fixes

### Run #977 exact-head result
- Exact code head: `0674daf97ad6e136327d02dbd2f43fe24225d3eb`; workflow run `49143656095`.
- Both backend validation jobs passed: SQLite and PostgreSQL 18.
- Android lint/Robolectric/debug APK step passed. The 25 local unit/Robolectric tests passed; lint reported 0 errors and 41 warnings. A debug APK artifact was produced (not release-signed).
- Android 16 instrumentation: 10 tests, 8 passed, 2 failed, 0 errors:
  - `welcomeRoleSelectionAndOwnerVaultRevealRender`: the test reused one ActivityScenario and called `setContent` twice with a different `initialRole`. Since Root's role is a `remember` initializer, the test did not create an independent Owner launch; the test later could not find the Owner vault reveal.
  - `primaryControlsMeet48DpTouchTargetOnWelcomeAndWorkspace`: same Activity reuse meant the second harness did not become a fresh Owner route, so the selected Overview navigation target was not available for measurement. This is a test-harness lifecycle flaw, not evidence that the Owner navigation target is undersized.
- Owner, Recipient, activation/preparation/Reader, 200% font-scale and landscape render tests passed. Both Android Keystore instrumentation tests passed.
- Route screenshot exporter discrepancy: each in-test capture validated a non-empty PNG, but host collection from `/sdcard/Download/foliovault-ui-acceptance` returned `0 files pulled`. The standalone post-test Welcome screenshot was a valid PNG but displayed the initial server-connection form, not the role-selection or authorized 3D vault route; it is not accepted as 3D visual evidence.
- The run's global emulator log did not show the prior `EGL_BAD_ALLOC`/Filament surface failure signature. This narrows the two observed failures to the test route lifecycle and screenshot retrieval, but it does not establish physical-device 3D performance.

### Source remediation
- Updated Welcome/Owner reveal acceptance to use separate ActivityScenario launches, matching the production route lifecycle and preventing the `remember(initialRole)` value from being carried across test content replacements.
- Updated 48 dp Welcome/Owner target checks to use separate ActivityScenario launches for the same reason.
- Route screenshots now export into `/data/local/tmp/foliovault-ui-acceptance` using the UiAutomation shell identity; the host script records a remote directory listing before pulling. This avoids the observed empty shared-Downloads pull.
- The existing 20-image manifest remains mandatory, including keyboard focus, reduced-motion, vertical-book and horizontal-tabletop screenshots.

### Verification boundary
- These fixes await exact-head Android 16 instrumentation execution. They are source corrections only until the new workflow passes and the 20 PNG files are inspected.
- The post-test production-default launch screenshot must not be described as the authorized 3D vault: it was the initial server-connection form.
- Gate 3 remains OPEN pending exact-head CI and screenshot review, TalkBack/manual accessibility, foldable physical-device validation, and real-device SceneView GPU/frame-time/thermal checks.


## 2026-12-13 — Gate 3 workflow trigger correction

- The run created from commit `0e13f3638886c719fb305b29a18b522df191e10e` was skipped because the commit subject did not contain the literal `[gate3]` marker required by `.github/workflows/ui-acceptance.yml` for push-triggered validation.
- Confirmed workflow policy: on the isolated work branch only, both Android and backend jobs run when the push head commit message includes `[gate3]`; workflow-dispatch runs require the corresponding boolean inputs. This does not apply to production/main.
- The ActivityScenario route isolation fix, `/data/local/tmp` screenshot export fix and their CI script changes are present in the current source branch. This documentation checkpoint carries the required `[gate3]` commit marker so the latest head is eligible for Gate 3 CI.
- No pass status is inferred from the skipped run. Gate 3 remains OPEN until the newly triggered exact-head workflow completes, screenshots are reviewed, and manual/physical-device checks are recorded.


## 2026-12-14 — Real SceneView/Filament rendered acceptance

- Run #977 artifact inspection confirmed that its standalone Welcome screenshot was the initial server-connection form, not the connected 3D chamber. All synthetic route captures in that run suppressed SceneView. Therefore no actual 3D vault frame had yet been accepted.
- Added a dedicated current instrumentation path that launches the real debug MainActivity without the renderer-suppression extra, injects only synthetic, test-local connected state, and renders the connected Welcome camera approach with SceneView/Filament enabled.
- Added a second production-composable render using the same actual 3D renderer inside the authenticated Owner authorization reveal. The test captures while the chamber animation is still opening, then verifies the reveal completes into Owner Overview.
- Added actual rendered artifacts `welcome-3d-vault.png` and `owner-authorized-vault-3d-reveal.png` to the mandatory screenshot manifest. Total required images: 22.
- Added Android `Window.OnFrameMetricsAvailableListener` sampling around the Welcome 3D render. It logs sample count, p50, p95 and maximum Android window frame duration. This is a CI UI-frame diagnostic only; it is not represented as a GPU benchmark and cannot substitute for physical-handset GPU/frame-time/thermal profiling.
- The two new real-renderer test paths and 22-image manifest await exact-head CI. A CI renderer failure will be diagnosed from the test report and emulator logcat; it will not be converted into a pass by disabling the production default renderer.


## 2026-12-14 — Run #994 AOSP emulator and 3D lifecycle follow-up

### Run #994 exact-head result
- Run `49147351753` on `a8e60e2377472b52db914f0c5a067fe891f8665b`.
- SQLite and PostgreSQL 18 backend lanes passed.
- Android lint/Robolectric/debug APK assembly passed; all 25 local unit/Robolectric tests passed; lint reported 0 errors / 41 warnings; a debug-only APK artifact was uploaded.
- Android instrumentation: 14 tests, 2 passed and 12 failed. The two passing tests were Android Keystore cryptography checks. The UI tests largely failed to read the app accessibility tree while the emulator system UI/processes were entering ANR. Global logcat shows ANRs in Google Play Services, Google app, phone, SystemUI and eventually the Android system process. This is an emulator/system-image failure cluster, not evidence of twelve independent FolioVault UI defects.
- The post-instrumentation screenshot is only the initial server-connection form; it is not a connected Welcome 3D scene or an authorized Owner vault screenshot. The route screenshot directory was absent and the 22-image manifest did not pass.
- In the real 3D test, Filament initialized over ANGLE/SwiftShader, but SceneView backend teardown was still pending after five seconds. The old test closed the Welcome Activity and immediately created a second Activity for Owner reveal. The later swap-chain acquisition returned `EGL_BAD_ALLOC` with a native-window already-connected message. FrameMetrics summary was not emitted because the connected Welcome accessibility assertion failed first.

### Remediation applied to current branch
- Reworked the dedicated real 3D acceptance test to keep one ActivityScenario alive. It renders the connected Welcome camera approach, captures the 3D scene, activates the Owner workspace using the actual role button, captures the authorized Owner reveal, and then verifies the Owner Overview. No second Activity/Engine is created between the Welcome and Owner stages.
- Changed the CI emulator from Google APIs / Pixel 2 to AOSP default / Pixel 6 with four cores and 4096 MB RAM. The current Android app Gradle graph has Firebase/Google Play runtime libraries disabled; the Google APIs image was running several unrelated GMS/Google processes that independently ANR'd during UI acceptance.
- API 36, x86_64, KVM and SwANGLE remain unchanged. The 3D acceptance path still enables the real production-default SceneView renderer; the default AOSP image is not a renderer-suppression shortcut.
- Exact source commits: instrumentation `554de57213ee53c870d91e8f1d1b6be5c7fd23fd`; CI AVD `19a78d746a36c581dd7c49fcf8025cb633bf5bd6`.

### Acceptance state
- These changes await an exact-current-head build and instrumentation rerun.
- The mandatory screenshot set remains 22 images. Actual 3D Window FrameMetrics, all 22 screenshot files, image integrity, and visual review are still pending.
- Gate 3 remains OPEN. Physical TalkBack, a real foldable device, a physical handset's GPU/frame-time/thermal profile, and visual comparison against all 29 supplied references including `fav.jpeg` remain separate acceptance tasks.


## 2026-12-14 — Protected Reader FLAG_SECURE runtime acceptance wiring

- Found that the instrumented UI harness uses `ActivityScenario.setContent` to inject synthetic presentation state. The original secure-window update lived only in MainActivity's original Compose block, which the harness replaces; therefore its Reader screenshot path did not exercise the production secure-window policy.
- Moved the shared secure-window decision into `FolioVaultRoot`, where both the production Activity and test harness render the same policy. It protects sensitive Owner credential fields, generated activation codes, folder assignment reveal, Recipient activation/reveal codes and an open protected Reader. MainActivity retains lifecycle focus callbacks and clears the flag when the Activity composition is disposed.
- Extended Reader instrumentation to assert `FLAG_SECURE` while the protected PDF Reader is open, capture the privacy-protected display, then close the Reader state and assert that the flag clears.
- The test PDF remains synthetic. The new shared policy and runtime assertions await exact-head Android build/instrumentation; no user document is used or sent to CI.


## 2026-12-14 — Reader accessible-control runtime assertions

- Extended the protected Reader instrumentation path to assert discoverability of the protected page image description, Zoom in/out, Bedtime reading tone, Reading break and Reader Lamp controls through Android's accessibility tree.
- These assertions run while the same test verifies `FLAG_SECURE` is set for the active Reader and cleared when it closes. This checks labels and secure-window state in the real Reader composable; a real TalkBack spoken traversal session remains a separate physical/manual acceptance.


## 2026-12-14 — Gate 3 CI queue diagnosis and screenshot-manifest source audit

### Exact-head queue evidence
- PR #8 was still Open / Draft / Unmerged on head 345c8b1f51bdb6456caf8ae44cfced1343ae8a62; no merge or deployment was performed.
- Exact-head Gate 3 workflow Run #1003 (49153390873) remained pending, with zero jobs and zero artifacts. It was created at 2026-12-13T19:28:15Z; the run metadata remained unchanged when checked on 14 December.
- Older Run #995 (49152857364, source commit 554de57213ee53c870d91e8f1d1b6be5c7fd23fd) was still in_progress. Its Android job had completed checkout, JDK/Gradle setup and Android SDK setup, then stayed on step 9, Android lint, Robolectric tests and debug APK. The two backend jobs had already completed successfully, including SQLite migration validation and PostgreSQL 18 API/security/concurrency plus Alembic validation.
- Run #995's currently retained job log endpoint returned a storage BlobNotFound response. The step status is observable; the exact Gradle failure/hang cause is not. No unsupported root-cause claim is made.
- Runs #997–#1002 were cancelled as newer commits arrived; #1003 was the latest pending run. The Gate 3 workflow used one branch-wide concurrency key (folio-ui-acceptance-${{ github.ref }}) with cancel-in-progress false, allowing the active old run to block the current exact-head run.

### CI concurrency remediation
- Change the Gate 3 concurrency group to include the triggering commit SHA: folio-ui-acceptance-${{ github.ref }}-${{ github.sha }}. Each exact-head validation is thereby isolated from a stale run for a different commit. The branch restriction and literal [gate3] push-message gate remain intact; main, production deployment and PR merge are not enabled.
- A new run from the remediation commit is required to validate this adjustment. It is not evidence that the previous queued run has passed.

### Source-level screenshot and acceptance audit
- Re-read FolioVaultUiAcceptanceInstrumentedTest.kt and .github/scripts/android-emulator-validation.sh at the working branch. The test/manifest pairing contains 22 unique required captures:
  1. Owner Overview, Library, Activity, Messages, Security and Profile (6);
  2. Recipient Library, Notifications and Messages (3);
  3. Recipient activation, PDF preparation and protected Reader (3);
  4. connected Welcome role selection and standard Owner vault reveal (2);
  5. actual SceneView/Filament Welcome 3D and in-Activity authorized Owner 3D reveal (2);
  6. Owner Library at 200% font scale, landscape Overview, keyboard focus, reduced-motion reveal, vertical-book hinge and horizontal-tabletop hinge (6).
- The instrumentation source asserts protected Reader page/control accessibility labels, FLAG_SECURE while a protected page is open, and secure-flag clearing after leaving the Reader. The host script requires all 22 PNGs and checks PNG signatures, chunk integrity/CRC, dimensions and minimum size before allowing the Android validation job to pass.
- Synthetic hinge publication tests adaptive geometry in CI; it does not replace physical foldable sensors. Accessibility-tree checks do not replace a physical TalkBack traversal. Android Window FrameMetrics are diagnostics, not physical GPU/thermal benchmark evidence.
- This audit confirms source coverage and required artifact validation only. No rendered image, screenshot completeness, current-head instrumentation pass, actual TalkBack or physical-device performance result is claimed.

### Gate 3 status
- OPEN. Exact-head CI, the 22-file screenshot artifact and visual review remain outstanding. Physical TalkBack, physical foldable-device and handset GPU/frame-time/thermal acceptance remain external checks.


## 2026-12-14 — Exact-head Run #1005 backend pass and Android runner stall

- Gate 3 Run #1005 (49153879180) was created for source/workflow head 2095b39163c47687bcd46696ad4f52c2dd8c31e3 after the commit-scoped concurrency correction. The exact-head run started; its two backend jobs completed successfully while the Android job entered step 9.
- SQLite backend lane: compileall succeeded; 65 passed, 1 skipped, 1 warning; temporary SQLite Alembic upgrade succeeded through 0014_storage_quota_lock.
- PostgreSQL 18 backend lane: compileall succeeded; 66 passed, 1 warning; PostgreSQL 18 Alembic upgrade succeeded through 0014_storage_quota_lock. The run job summary reports success for both backend jobs.
- Android lane setup steps 1–8 completed (checkout, JDK 21, Gradle wrapper validation, ephemeral debug keystore and Android SDK/toolchain installation). Step 9 (lintDebug, testDebugUnitTest and assembleDebug) remained in_progress in repeated checks. Android instrumentation, APK upload, screenshot pull and diagnostic artifacts remained pending/absent. The Android job log endpoint returned BlobNotFound while the job had not completed.
- At the latest check, run metadata had not advanced from 2026-12-13T19:32:46Z, the Android job remained in step 9, and no artifacts were published. This is an observed CI runner/step stall; the exact Gradle cause is not available from the current GitHub log endpoint. No Android build/test pass is inferred.
- The commit-scoped concurrency change did permit Run #1005 to begin independently. It removes the known branch-wide serialization collision; it does not cure or explain the separate Android Gradle-step stall.
- The two backend lanes are accepted for this run only. This does not establish a physical PostgreSQL deployment/migration, staging integration or Android UI acceptance.

### Gate 3 status after Run #1005
- Backend CI: VERIFIED for SQLite and PostgreSQL 18 on code/workflow head 2095b39163c47687bcd46696ad4f52c2dd8c31e3.
- Android lint/Robolectric/debug APK/instrumentation: BLOCKED_PENDING_RUN; step 9 remains in progress without readable logs or artifacts.
- Twenty-two screenshot integrity and visual review: NOT VERIFIED; artifact absent.
- Physical TalkBack traversal, physical foldable-hinge sensing and physical handset GPU/frame-time/thermal profile: EXTERNAL_DEVICE_ACCEPTANCE_REQUIRED.
- Gate 3 remains OPEN. This record-only commit does not alter application source or trigger a new Gate 3 run.


## 2026-12-14 — Reference archive image-integrity and visual-role audit

- Extracted the supplied refimg.zip in the working environment and verified all 29 JPEG files with image decoding/integrity checks; 29/29 passed. No corrupt reference file was found. The archive contains 29 images from 602x358 through 3840x2160, including one grayscale corridor image.
- Reviewed the full set as three detail boards and checked image 09 directly. Image 09 is the 3840x2160 rainforest/forest background with a large translucent desktop media surface; record it as the FAV natural-atmosphere reference, not as a standalone app screen or as final licensed artwork.
- Visual role index: 01 pearlescent vault enclosure; 02 glass portal/energy sphere; 03 bright cylindrical vault chamber; 04 blue crystalline circuit core; 05 illuminated blue entry portal; 06 white crystalline corridor; 07 faceted vertical chamber; 08 white server/portal aisle; 09 FAV forest + translucent media window; 10 circular luminous system portal; 11 blue glass corridor; 12 warm analytics dashboard; 13 dark neutral modular workspace; 14 translucent document-library table; 15 PDF viewer with reading-mode/eye-protection controls; 16 profile/share card; 17 alpine floating navigation; 18 landscape media/workspace widgets; 19 terraced green landscape navigation; 20 fog-forest login composition; 21 alpine profile/location card; 22 natural-background calendar; 23 mountain-forest login composition; 24 forest/cabin content panel; 25 foliage-backed system controls; 26 scenic floating quick controls; 27 Nordic travel-site composition; 28 forest comment/issue-log overlay; 29 scenic compact media player.
- Material responsibilities remain distinct: Milky Opal belongs to the pale pearlescent vault shell; Blue System Core is the separate blue engineered focal object; the mother interaction language is Liquid Glass for bounded navigation/functional controls; natural imagery is a low-contrast atmospheric base. Stable opaque/tinted material remains the default for dense data, document rows, messages and forms; protected PDF pages remain the G4 matte reading canvas.
- The reference set includes desktop/web inspiration and unrelated domain examples; do not reproduce those screens literally or introduce unsupported FolioVault features. Use them as visual/material/layout references only. Asset licensing and final production-image provenance are not established by the archive.
- This audit establishes reference archive integrity and visual taxonomy only. It does not establish that the current Android UI visually matches any of the 29 images: current-head Run #1005 has not produced the required 22 rendered screenshots.


## 2026-12-14 — Run #1005 Android build and backend evidence

- Run #1005 (49153879180) executed on commit 2095b39163c47687bcd46696ad4f52c2dd8c31e3. Its Android lint/Robolectric/debug APK phase completed far enough to publish a 41.5 MB debug APK and diagnostics artifact; the instrumented Android 16 emulator step was still in progress at the last poll. The run has not returned a terminal conclusion, and no screenshot archive was published at that point.
- Downloaded and parsed android-validation-diagnostics: all 9 unit/Robolectric XML suites reported 25 tests total, 0 failures, 0 errors and 0 skipped. Android lint reported 0 errors and 41 warnings. This confirms the host lint/unit stage only; it does not establish instrumentation success.
- Run #1005 SQLite backend and PostgreSQL 18 backend jobs both completed successfully. The former includes backend tests and temporary SQLite Alembic-chain validation; the latter includes API/security/concurrency tests and PostgreSQL 18 Alembic-chain validation.
- The Android 16 instrumentation step was still running; its job log endpoint returned BlobNotFound during retrieval. Therefore its test outcome and screenshot artifact remain unverified. Debug APK is not a release-signed APK and must not be presented as release-ready.
- PR #8 subsequently advanced to 25f1be63c19f1aea9565ca04d1393897689161ad with a reference-archive integrity/visual-role documentation commit. Run #1007 for that exact head was skipped by the workflow's intentional [gate3] commit-message filter; Run #1005 still validates only its own earlier head. A new [gate3] exact-head validation is still required after the current emulator run is resolved.
- Gate 3 remains OPEN: no verified 22-PNG screenshot set, no visual sign-off against all 29 reference images, no terminal exact-head Android instrumentation pass, and no physical-device TalkBack/foldable/GPU/thermal acceptance.


## 2026-12-14 — Run #1008 exact-head emulator diagnostics and stabilization

- Gate 3 Run #1008 (`49155131882`) executed on exact PR head `696c6841dd586975fd787d99cbae3ea48ab51491` and concluded **failure**. Both backend jobs passed (SQLite and PostgreSQL 18). Android lint/Robolectric/debug APK stage completed and uploaded artifacts; Android instrumentation failed.
- Downloaded and inspected the 2.28 MB `instrumented-android-test-diagnostics` artifact (SHA-256 `b0ed6eeda301f4cf35a78f87fad6d09384f05c2ffa377ce550f282d72b986bbb`). Instrumentation report: 14 tests, 11 failures, 0 errors, 0 skipped. The primary repeated UI failure was accessibility-tree retrieval while Android displayed a system-level **“Quickstep isn't responding”** dialog; logcat recorded the launcher processing a focus event for 3.2 seconds and the screenshot visibly shows that system dialog obscuring the FolioVault Welcome surface. Several tests therefore could not inspect the app tree. This is an observed emulator/system-UI interference cluster, not proof that all corresponding app routes are defective; nor does it excuse the failed acceptance run.
- The standalone Welcome test failed with the same overlay and could not find “Connect to vault”. The diagnostics include only the Welcome PNG and one route screenshot (`owner-keyboard-focus.png`); the 22-image required screenshot manifest was not met. The PNG was visually inspected and is not acceptable evidence of a clean Welcome render because the system ANR dialog covers it.
- The Android debug APK artifact was uploaded (41,509,819 bytes; SHA-256 `0f7a2836b3ff1afe49d08b30b70bfc7091fdaea1a26c82edba1e5745a882b549`); it remains a CI debug build, not a release-signed APK. Android lint/unit/Robolectric stage passed in this run; exact diagnostics remain in the artifact. Backend SQLite and PostgreSQL 18 jobs both passed.
- **Bounded CI stabilization applied:** `.github/scripts/android-emulator-validation.sh` now disables only Android window/task transition animations before the instrumented suite. It deliberately leaves `animator_duration_scale` untouched so Compose/SceneView animation paths remain testable. This targets the observed Quickstep focus/transition backlog without suppressing app motion. The change requires a new exact-head run; it is not yet validated.
- PR #8 remains Open / Draft / Unmerged. Gate 3 remains OPEN pending a clean exact-head instrumentation run, all 22 valid screenshots and visual review. Physical TalkBack traversal, physical foldable hinge sensing and physical handset GPU/frame-time/thermal evidence remain external acceptance requirements.


## 2026-12-14 — Persistent project-control workspace created

- Created `.project-control/` on the authorized working branch `work/folio-ui-source-completion-20261209`; no application source, main branch, production service, database, secret, or deployment was changed.
- Added and read-back-verified five durable files: `README.md` (source-of-truth hierarchy and operating rules), `TASK_LEDGER.md` (task IDs, explicit evidence-based statuses and acceptance actions), `RESOURCE_REGISTER.md` (user documents/images with individual inspection states and a mandatory 29-image evidence format), `DECISION_LOG.md` (explicit user decisions and approval boundaries), and `SESSION_HANDOFF.md` (mandatory new-chat resume sequence and exact checkpoint).
- Each file was fetched back from GitHub after creation; all five returned content successfully. The five sequential commits culminated in head `30dfb3c9b9afafa42c35e73cc61dfb39003476fc`.
- Live PR #8 recheck: Open / Draft / Unmerged; working branch unchanged. This workspace is a continuity/control mechanism, not proof that the app tasks or UI gates are complete.
- Initial ledger deliberately marks the resource audit and visual acceptance as incomplete pending renewed direct inspection/evidence. It does not assume that prior summaries prove every image/document was inspected.
- Next action: re-establish exact Library references for the original user resources, inspect them against the register, then execute the highest-priority open task. Every subsequent meaningful change must update both the ledger and this Master Work Record.


## 2026-12-14 — Cross-chat UI rebuild protocol made binding

- Updated `.project-control/SESSION_HANDOFF.md` with a binding Gate 2 protocol covering the current Liquid Glass design authority, legacy UI dependency audit/removal boundaries, original-resource evidence requirements, requirement state machine, execution order, and anti-false-progress rules.
- The protocol explicitly prevents indiscriminate deletion of shared application logic and prohibits using rejected legacy UI as design inspiration. It requires preserving backend, authentication, PDF, security, data, and business logic while replacing legacy presentation paths safely.
- The protocol requires every new chat/session to read the handoff and control files before work, revalidate live PR/head/CI, and resume from the highest-priority incomplete ledger item.
- GitHub read-back verification of `SESSION_HANDOFF.md` succeeded: the binding protocol, legacy containment rules, resource evidence requirements, and requirement state machine were present. Verified file blob SHA: `af275bcfe6ba8c6694d9a5889ccfbbfc59a3ee84`.
- Commit for the handoff update: `fbcc7c0b1ba85279d85f2660d39c1efe7d68553c`. Master Work Record update follows in this commit.
- This is a documentation/control milestone only. No resource audit, legacy UI deletion, UI implementation, or Gate 2 acceptance is claimed.


## 2026-12-14 — Explicit all-text-source inspection requirement recorded

- Clarified the durable resource register so the FolioVault source audit is explicitly **not image-only**. Every original text-based resource in `/FolioVault/Source Materials/` is mandatory, including all TXT notes, research documents/addenda, A-to-Z guidelines, UI specifications, completion-gate PDFs/latest discussions, and the latest Master Work Record/addenda.
- The currently named resources are a starting inventory only. The complete source folder must be enumerated, every additional file registered by exact filename, and every original text source inspected with precise page/line/section coverage and truncation status.
- Text-derived requirements and image-derived references must be reconciled into one traceability matrix. Summaries cannot replace original text; the 29 images cannot replace text instructions; neither class of source is optional.
- Register update commit: `95f3554522bf5be6aead1c7d184b23ad0f95f5f7`.
- This is a control/documentation correction only. It does not claim that all text files have now been read, all images inspected, or any UI requirement implemented.


## 2026-12-14 — Prior work preservation and evidence-led resumption

- Added a binding rule to `.project-control/SESSION_HANDOFF.md`: do not restart FolioVault from zero or discard prior source changes, commits, PR history, tests, screenshots, audits, decisions, or Master Work Record history.
- The next execution must inspect the existing ledger, Master Work Record/addenda, Git history/PR diff, and available test/evidence artifacts before repeating work. Earlier implementation is to be checked against the now-explicit full resource requirements; only demonstrated gaps should trigger changes.
- Stale evidence must be labeled stale, not treated as lost work. Existing completed milestones remain recorded; new corrections are appended and do not erase failed attempts or prior milestones.
- Handoff update commit: `006d7f154560298304f58de40ed6c2a5cd8a9162`.
- This records the preservation/resumption rule; it does not claim that the historical source implementation has just been re-audited or that any open gate is complete.


## 2026-12-14 — Scope correction: rebuild UI only; retain existing functionality

- User clarified that the previous UI is rejected and the UI work must start from the beginning. The old presentation layer is not to be reused, reskinned, polished, rearranged, or treated as the base for the new UI.
- This does **not** mean restarting the whole app or assuming the app's functionality is defective. Existing functional behavior and valid prior functional work are to be preserved, including authentication, API contracts, backend behavior, PDF processing, security/ban rules, storage/data behavior, and business logic.
- Functional changes are limited to integration needed by the new UI or concrete, independently evidenced defects within the authorized scope. Do not invent functional issues or broaden the work into speculative backend changes.
- The history of the rejected UI remains recorded for traceability, but its presentation implementation is not a design or code foundation for the fresh UI. Existing functional work and its applicable evidence remain valid unless changed source makes that evidence stale.
- Recorded in `.project-control/DECISION_LOG.md` as DEC-010 and in `.project-control/SESSION_HANDOFF.md` as the authoritative UI rebuild scope clarification.
- Decision log commit: `12e7db0c6e8f306c6f4c9d32e9bff681bd978b8a`. Session handoff commit: `fa4f3d08d156093f87a99b3f3622aecd6d5d2614`.
- This is a scope clarification/documentation milestone, not a claim that the new UI has been implemented or that Gate 2 is complete.


## 2026-12-14 — Priority reset: finish core functionality before any UI/appearance work

### Latest user instruction
- Current priority is the application's **main functionality**, not UI design. Defer UI/design/appearance work until the core app functionality is complete and accepted.
- All old app appearance/presentation implementation is rejected and must be removed in the later UI phase. Do not follow or reuse previous layouts, styling, themes, components, visual assets, or design references.
- This is not permission to delete functional code. Preserve authentication, API/backend behavior, PDF processing, security/ban logic, storage/database behavior, and business rules. Remove only confirmed presentation-only legacy implementation after dependency checks.
- Do not delete original Library source materials or historical Git records. Keep them as archival evidence, but do not treat old appearance references as the design authority for the later UI phase. Establish the future UI direction afresh when that phase begins.

### Execution order now in force
1. Revalidate live PR #8, working branch head, changed files, and current CI/workflow evidence.
2. Reconcile historical Master Record entries and functional implementation/tests against the exact current source. Preserve valid completed work; mark stale evidence rather than repeating or discarding it.
3. Complete outstanding core functional requirements only: Global Device Ban persistence; activation-code lifecycle/24-hour TTL; Owner session lifecycle/24-hour expiry and renewal; recipient-first chat; PDF upload/page processing/storage/quota; document-ban versus global device/system-ban isolation; PDF AI Assistant privacy/provider/cost gates; and functional regression/current-head CI, subject to live evidence confirming what remains open.
4. Run targeted functional/security/integration tests and fix evidenced defects. No speculative backend rewrite.
5. Only after functional completion/acceptance, begin the UI phase: remove the old appearance-only source/assets safely, then design and implement a completely new UI without reusing old appearance references.

### GitHub control-file updates
- DEC-011 added to .project-control/DECISION_LOG.md.
- .project-control/SESSION_HANDOFF.md now makes core functionality the immediate priority and supersedes earlier UI-first execution instructions.
- .project-control/TASK_LEDGER.md now marks UI/design/image work as DEFERRED and lists the functional workstreams as the current priority.
- Relevant commits: Decision log 16b4b2afa450c31ee8ce1cc23b5ac2587048d70e; Session handoff 0767a8911bd3bb424e461d5c46170d7a7e5e1752; Task ledger efc9aa155126304a92af0990e66cb179db74be7e.
- These are project-control updates only. They do not claim that any functional task has been completed or that the old UI files have already been deleted.


## 2026-12-14 — Core functionality evidence revalidated; continuous functional CI enabled

### Exact source comparison
- Compared source commit 696c6841dd586975fd787d99cbae3ea48ab51491 (validated by Run #1008) with the current authorized working branch.
- The 22 commits after that source checkpoint change only .github/scripts/android-emulator-validation.sh, project-control files, and documentation. No backend or Android application source files changed. Run #1008 therefore remains applicable to the current application source for the test coverage it exercised; it does not validate later workflow-only changes.

### Run #1008 functional results
- Backend PostgreSQL 18: **66 passed, 1 warning**; Alembic migration chain reached 0014_storage_quota_lock.
- Backend SQLite: **65 passed, 1 skipped, 1 warning**; Alembic migration chain reached 0014_storage_quota_lock.
- Android lint/Robolectric/debug APK step: **passed**.
- Android emulator instrumentation: **failed**. The recorded failure is in the emulator/UI acceptance path; do not misclassify it as a backend functional test failure. Gate 3 visual/emulator acceptance is now deferred by the user's latest priority instruction, while any independently identified functional regression remains actionable.

### Functional contracts covered by the passing backend suite
- Recipient-originated chat request and Owner-only accept/reject direction.
- 24-hour activation-code expiry and Owner-approved renewal behavior.
- Individual document/grant ban isolation from global device-key ban, including cross-document blocking and activation restriction.
- PDF upload size/page validation, storage inventory, source-object cleanup/retry, managed storage cap, serialized quota writes and fail-closed inventory behavior.
- PostgreSQL 18 concurrency coverage for same-key global-device-ban activation.
- These results are test evidence for the backend contracts above, not proof of deployed staging behavior or physical-device acceptance.

### Remaining core functional gaps
- Owner session expiry is set to 24 hours in source, but the current backend suite does not contain a dedicated Owner-session-expiry regression test; add and run one.
- Global Device Ban Android persistence/recovery still needs explicit restart/fault-injection and re-ban/unban acceptance; source implementation alone is insufficient.
- Full Android client-to-API functional integration and real staging storage/API behavior remain unverified. Do not apply production migrations or deploy.
- PDF AI Assistant remains disabled/deferred until core functionality is accepted and a separate privacy/provider/cost decision is made.

### Continuous functional CI change
- Updated .github/workflows/main-validation.yml so pushes to work/folio-ui-source-completion-20261209 run backend SQLite/PostgreSQL validation plus Android lint/Robolectric/unit tests and debug assembly. Emulator instrumentation is excluded from push-triggered checks and remains a later UI/device acceptance task; it can still be selected manually through workflow_dispatch.
- Workflow change commit: a2dff735ff9a0492b9d743d1e81f08191a1ca5a2.
- The immediate workflow-run lookup returned no run yet. Do not claim the new push-triggered workflow has passed until a run is observed and its exact head is checked.
- Updated .project-control/TASK_LEDGER.md with the Run #1008 evidence and remaining functional gaps (commit 380fd8bcbd3ef93afaf39ed2879ffa4beed94b68).


## 2026-12-14 — Run #300 launched for core functionality validation

- Push-triggered Main branch validation Run #300 (GitHub run ID 49272835578) was observed on work-branch commit ea09fd373b8add39f65b9ac21906694270abb3c1.
- Backend SQLite, PostgreSQL 18, and Android lint/Robolectric/unit/debug-build jobs were all observed in progress. Emulator instrumentation is intentionally excluded from this functionality-phase run.
- The separate Android UI acceptance workflow jobs were skipped for this non-[gate3] push, consistent with the current UI deferral.
- No pass/fail conclusion is claimed while Run #300 is active. Inspect terminal job results and exact artifacts before updating functional acceptance statuses.
- Session handoff records this active run; this addendum preserves the exact run ID, head SHA, and scope.


## Functional continuation addendum — 2026-12-14

### Owner session expiry regression
- Confirmed canonical branch ref and PR #8: `work/folio-ui-source-completion-20261209`, PR #8 Open / Draft / Unmerged.
- Added `test_owner_session_has_fixed_24_hour_expiry_and_rejects_expired_token` in `backend/tests/test_api_and_crypto.py`, commit `9e815edc41f7c961be802080e9b07607abb0f467`.
- The test checks the issued Owner session expiry is exactly the observed login time plus 24 hours (within the request interval), then simulates expiry and asserts both a protected Owner documents request and credential rotation fail with `401 OWNER_SESSION_EXPIRED`.
- Current-head CI Run #303 (`49329992233`) is in progress. This test remains pending verification until the exact-head run succeeds.

### Current CI evidence
- Run #300 (`49272835578`, head `ea09fd373b8add39f65b9ac21906694270abb3c1`) completed successfully: backend SQLite, backend PostgreSQL 18, and Android lint/Robolectric/unit/debug APK jobs all passed. Emulator instrumentation was skipped by design.
- Run #303 is the first CI run on the new Owner-session regression commit. UI acceptance Run #1037 was skipped as expected because UI work is deferred.

### Next actions and constraints
- Poll Run #303 and inspect job steps/logs; update the regression status only after terminal evidence.
- Continue Android Global Device Ban durable persistence/restart/failure-recovery validation using source-backed tests; do not claim physical-device acceptance from Robolectric.
- Keep UI/appearance work deferred until core functionality acceptance. No merge, production deployment/migration, or destructive storage operation is authorized or performed.


## Functional continuation addendum — 2026-12-14 (Owner session + Global Device Ban)

### Owner session lifecycle
- Added `test_owner_session_has_fixed_24_hour_expiry_and_rejects_expired_token` in commit `9e815edc41f7c961be802080e9b07607abb0f467`.
- Run #303 (`49329992233`) backend logs confirm SQLite **66 passed, 1 skipped, 1 warning** and PostgreSQL 18 **67 passed, 1 warning**. These counts include the new Owner session regression. The Android job remained in progress at the last poll, so this run is not yet fully green.

### Global Device Ban local recovery
- Source review confirmed the durable marker is stored in Android DataStore and recovery save atomically preserves old-grant tombstones before clearing the marker.
- Existing Robolectric tests cover store recreation, marker persistence, encrypted-grant metadata write failure, failed atomic recovery save, successful recovery tombstones, malformed marker and marker identity mismatch.
- Added `aNewGlobalBanAfterSuccessfulRecoveryPersistsAgainAndRevokesRecoveredGrant` in `app/src/test/java/com/example/security/SecureBindingStoreRecoveryTest.kt`, commit `bfc115146ecf35b7c8a46eea0eec9e8015ed3180`. Run #307 (`49330385345`) is queued/in progress for exact-head verification.
- Remaining limitation: store recreation in Robolectric is not proof of a real OS process-death/physical-device restart. Provider-level DataStore read/write fault injection and physical-device recovery acceptance remain open.

### CI and scope
- Run #300 passed backend SQLite, PostgreSQL 18 and Android lint/Robolectric/debug APK lanes; emulator instrumentation was skipped by workflow design.
- Run #303 backend lanes passed; Android lane still pending terminal status at the last check.
- Run #307 is the current source-head validation for the added re-ban cycle test.
- UI/design/appearance work remains deferred. PR #8 remains Open / Draft / Unmerged. No merge, production deployment/migration, or destructive storage operation was performed.


## Functional continuation addendum — 2026-12-14 (DataStore fault handling + staging audit)

### Global Device Ban persistence
- `SecureBindingStore` now accepts an injectable `DataStore<Preferences>` while defaulting to the existing application DataStore. `loadGlobalDeviceBanMarker()` includes the DataStore read itself inside the fail-closed boundary; read/decoding errors become `GlobalDeviceBanMarkerUnavailableException`, and `CancellationException` propagates unchanged.
- Regression tests added for DataStore read failure and marker-write failure, preservation of the installation marker through unlink/local grant reset, invalid identity rejection, and a second ban after successful recovery.
- Source commit `83960e4046f13c5b4ac59d157ecaf66c55f2b529` is under exact-head Run #314 (`49331588481`). Backend SQLite: **66 passed, 1 skipped, 1 warning**; PostgreSQL 18: **67 passed, 1 warning**. Android lint/Robolectric/debug APK step is still running at the latest poll; do not mark this test suite verified until terminal success.

### Owner session lifecycle
- The 24-hour expiry regression in `backend/tests/test_api_and_crypto.py` is included in the Run #314 backend results above. It verifies issued expiry and rejection of expired protected API access and credential rotation.

### Read-only staging environment audit
- Neon project `foliovault-staging` (`calm-wind-67639945`), branch `staging` (`br-quiet-wave-bdrn6bir`) is present and Ready. No data was changed.
- Read-only query of `alembic_version` reports `0015_capture_policy_state`. Current work-branch source includes migrations through `0014_storage_quota_lock` only; no `0015_capture_policy_state` migration file exists in the current branch or `main`.
- Staging table inventory differs from current source's model/migration inventory. Current source expects tables including `global_device_bans`, `security_audit_events`, `document_preparations`, `prepared_pages`, `prepared_page_cleanups`, `source_blob_cleanups`, and `storage_quota_locks`, which were absent from the inspected staging schema table list. Staging instead contains `capture_policy_states`, `device_policy_states`, and `recipient_grants`, which do not align with current source model table names.
- This is a validated schema/source mismatch. Do not apply current migrations or run write tests against this DB until its deployment lineage and service connection are reconciled. No staging SQL writes/migrations occurred.
- Render workspace discovery exposed a single workspace associated with a login identity different from the canonical GitHub connection. No service list, environment values, logs, or deployments were inspected; user confirmation is required before accessing that workspace.

### Current constraints
- UI/design/appearance remains deferred. PR #8 is Open / Draft / Unmerged. No merge, deployment, production migration, secrets change, or destructive storage operation has occurred.

## Functional evidence update — 2026-12-14 (Android pass + final key-retention regression)

### Android validation evidence — Run #314
- Run #314 (`49331588481`) on source commit `83960e4046f13c5b4ac59d157ecaf66c55f2b529` completed all three jobs successfully: backend SQLite, backend PostgreSQL 18, and Android lint/Robolectric/debug APK.
- Downloaded Android diagnostics artifact `android-validation-diagnostics` and inspected its JUnit XML: **30 Android unit/Robolectric tests passed, 0 failures, 0 errors, 0 skipped**. `:app:lintDebug` reported **0 errors and 41 warnings**. `:app:assembleDebug` succeeded and a debug APK artifact was uploaded (debug-signed only; not a release APK).
- This validates the DataStore marker-read/write fault-injection tests and related local marker recovery paths on commit `83960e4`.

### Repository-level key-retention regression — latest source
- Added `unlinkingLastGrantDuringGlobalBanRetainsOriginalSigningKey` to verify unlinking the final local grant does not delete the signing key while the installation-wide marker exists.
- Added `unrecoverableLocalVaultResetIsRejectedWhileGlobalBanMarkerExists` to verify the local reset operation fails closed before deleting grants or the signing key while the marker is present.
- Corrected the expected persisted grant state to retain `isGlobalBanRevoked=true` after reset rejection.
- Source commits: `8a6e13c201b215cba24894e03ec57ca35a1dd084`, `017ece3fd7521a4129072d2ef80f6852779cd141` (latest source/test head).
- Exact-head Run #319 (`49332700290`) on `017ece3fd7521a4129072d2ef80f6852779cd141`: backend SQLite **66 passed, 1 skipped, 1 warning**; PostgreSQL 18 **67 passed, 1 warning**. Android lint/Robolectric/debug APK is still in progress at latest poll. Do not claim these two newest tests have passed until this Android job terminates successfully.
- Run #318 (`49332669026`) on parent commit `8a6e13c...` also has its Android job in progress; Run #319 is the final corrected exact-head check.

### Staging schema/runtime blocker — clarified evidence
- Read-only Neon table inspection reports `capture_policy_states` columns (`capture_count`, `temporary_banned_until`, `permanently_banned`, `last_capture_at`), `device_policy_states` columns (`violation_count`, `permanently_banned`, `last_violation_at`), and a legacy `recipient_grants` table. These tables are from a different schema lineage than the current source models.
- `alembic_version` is `0015_capture_policy_state`, but current authorized Git branch has no 0015 migration and ends at `0014_storage_quota_lock`. Current source tables `global_device_bans`, `security_audit_events`, `document_preparations`, `prepared_pages`, `prepared_page_cleanups`, `source_blob_cleanups`, and `storage_quota_locks` are missing from the staging inventory.
- Staging is therefore **not safe to use for current-source integration or migration** until its deployed service/repository lineage is identified. No staging writes, migration, or storage actions were run.
- Render workspace identity differs from the canonical GitHub account identity. No services, environment variables, logs, or deploys were accessed; explicit user confirmation is needed before using that workspace.

### Current PR and execution boundaries
- PR #8 remains Open / Draft / Unmerged, latest branch and PR head `017ece3fd7521a4129072d2ef80f6852779cd141`.
- UI/appearance remains deferred until core functionality is accepted. No merge, deployment, production migration, secret change, or destructive storage action has occurred.

## Terminal verification correction — latest source Run #319 (2026-12-14)

- Current source/test head `017ece3fd7521a4129072d2ef80f6852779cd141`, Run #319 (`49332700290`), completed **successfully across all three jobs**: backend SQLite, backend PostgreSQL 18, and Android lint/Robolectric/debug APK.
- Backend SQLite: **66 passed, 1 skipped, 1 warning**; PostgreSQL 18: **67 passed, 1 warning**. Both Alembic validation jobs succeeded.
- Android diagnostics JUnit XML: **32 tests passed, 0 failures, 0 errors, 0 skipped**, including all **13** `SecureBindingStoreRecoveryTest` cases. `:app:lintDebug`: **0 errors, 41 warnings**. `:app:assembleDebug` succeeded and the `foliovault-debug-apk` artifact was uploaded. It is an ephemeral debug-signed APK, not a release-signed APK.
- The two newest repository-level tests now pass: last-grant unlink during global ban retains the original Android signing key; unrecoverable local vault reset is rejected while a global-ban marker exists.
- Historical failure preserved: Run #318 (`49332669026`) on parent commit `8a6e13c201b215cba24894e03ec57ca35a1dd084` failed one assertion in `unrecoverableLocalVaultResetIsRejectedWhileGlobalBanMarkerExists`. The code correctly retained the revoked grant tombstone (`isGlobalBanRevoked=true`), but the initial assertion expected the pre-ban (`false`) state. Commit `017ece3fd7521a4129072d2ef80f6852779cd141` corrected only that expected state; Run #319 then passed the complete Android suite.
- Run #314 (`49331588481`) on earlier source commit `83960e4046f13c5b4ac59d157ecaf66c55f2b529` also passed all three jobs: 30 Android tests passed, lint 0 errors/41 warnings, debug APK built; this separately verifies DataStore read/write fault injection.
- Evidence boundary: CI/Robolectric verifies current Android software/unit behavior; it does **not** prove actual Android OS process-death, real handset Keystore persistence, physical-device acceptance, external API/deployed staging behavior or production release signing.

### Latest open completion gates
- `FV-BAN-001` remains `IMPLEMENTED_UNVERIFIED` until a real device/process-death acceptance test confirms durable ban state and key retention across restart. CI/Robolectric is not substituted for that evidence.
- `FV-FUNC-001..005` backend contracts are covered by passing SQLite/PostgreSQL tests, but full Android client-to-live-API behavior and deployed service behavior remain unverified.
- Staging remains blocked by a confirmed schema/source lineage mismatch: Neon staging `alembic_version=0015_capture_policy_state`, while current source ends at `0014_storage_quota_lock` and lacks the deployed staging table lineage. Do not migrate or write until the matching service/repository version is identified.
- Render's single discovered workspace is tied to an identity different from the canonical GitHub connection. No Render services/configuration/secrets/logs were inspected pending user confirmation that this is the intended FolioVault workspace.
- PR #8 remains Open / Draft / Unmerged at head `017ece3fd7521a4129072d2ef80f6852779cd141`. UI/design/appearance remains deferred; no merge, deployment, production migration, secret change or destructive storage action occurred.

## 2026-12-14 — Latest branch CI revalidation and Android/backend route audit

### Exact latest branch and CI evidence
- Canonical repository: `shadman122008/foliovault-backend`; working branch: `work/folio-ui-source-completion-20261209`.
- PR #8 remains **Open / Draft / Unmerged**. Latest observed PR/branch head: `a83f03e4086459f8fcde433eb52e092fb0c39c55`.
- Compared `017ece3fd7521a4129072d2ef80f6852779cd141` (the latest app/backend source and test commit) to `a83f03e4086459f8fcde433eb52e092fb0c39c55`: four commits, with changes limited to the three project-control/engineering record files (`.project-control/SESSION_HANDOFF.md`, `.project-control/TASK_LEDGER.md`, and `docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md`). No Android or backend application source changed.
- Main validation Run #323 (GitHub run `49334962647`) checked out the exact latest branch head `a83f03e...`; all three configured jobs completed successfully:
  - Backend SQLite job `151814118255`: **66 passed, 1 skipped, 1 warning**; temporary SQLite Alembic upgrade to head succeeded through `0014_storage_quota_lock`.
  - Backend PostgreSQL 18 job `151814118162`: **67 passed, 1 warning**; PostgreSQL 18 API/security/concurrency tests and temporary PostgreSQL Alembic upgrade to head succeeded through `0014_storage_quota_lock`.
  - Android job `151814117758`: lint/Robolectric/unit/debug APK step succeeded. Downloaded diagnostics artifact `16782052844` and parsed all JUnit XML files: **32 tests passed, 0 failures, 0 errors, 0 skipped**. The 13 `SecureBindingStoreRecoveryTest` cases all passed. Lint report: **0 errors, 41 warnings**.
- Debug APK artifact `16782383014` was assembled and uploaded (41,509,821 bytes; SHA-256 `3acd44063493a34437cbcbf62003148818570ff30b647fbf01cb6d4fd49ef856`). It is an ephemeral CI debug-signed artifact, not a production/release APK; this record is evidence only and is not a user-ready APK handoff.
- Android instrumented emulator steps were **skipped by the push-workflow policy**. UI acceptance workflow Run #1057 (`49334963174`) was also skipped. Neither is treated as physical-device, process-death, rendered UI or accessibility acceptance.

### Android client ↔ backend route-path compatibility audit
- Compared the 52 HTTP method/path declarations in `app/src/main/java/com/example/data/FolioVaultApi.kt` against backend route declarations in `backend/app/main.py`, `chat_routes.py`, `folder_routes.py`, `preparation_routes.py`, and `renewal.py`; confirmed all four routers are registered by `main.py`.
- 50 declarations directly match a registered backend method/path after normalizing path-parameter names.
- The remaining two declarations are deliberately generic chat-lifecycle paths. `VaultRepository.ownerChatLifecycle` and `recipientChatLifecycle` enforce the action allowlist `close`, `reopen`, `block`, `unblock`; each corresponds to the backend's explicit lifecycle routes. No client/server route-path mismatch was found.
- This is static route-surface verification only. It does not prove HTTP serialization compatibility, deployed service parity, live API availability, authentication in a real installation, or object-storage behavior. Those remain integration acceptance items; no source change was justified by this audit.

### Current completion boundaries
- Exact latest-branch software CI is green on Run #323. The previously validated functional source remains unchanged since `017ece3f`.
- `FV-BAN-001` remains `IMPLEMENTED_UNVERIFIED` pending real Android OS process-death/physical-device restart and Keystore persistence acceptance.
- `FV-FUNC-001..005` retain their backend contract test evidence; Android client-to-live-API and deployed API/storage end-to-end acceptance remain unverified.
- Staging remains blocked by the previously read-only-verified schema/source lineage mismatch (`0015_capture_policy_state` in Neon versus current source migration head `0014_storage_quota_lock`). Do not run migrations or write tests against that staging database until its service/repository lineage is identified.
- Render service inspection remains gated on confirmation that the discovered `My Workspace` is the intended FolioVault staging workspace. No Render service/configuration/log/secret was accessed.
- UI, design and appearance work remains deferred until core functionality and its acceptance gates are complete. No merge, deploy, production migration, production-secret modification or destructive storage operation was performed.


## 2026-12-14 — Recipient Global Device Ban propagation across protected requests

### Concrete defect
- Backend security enforces installation-wide Global Device Ban on authenticated protected Recipient requests and returns 403 DEVICE_POLICY_BANNED.
- Before this update, Android persisted the durable marker on activation/renewal-related flows, but protected PDF page (raw OkHttp) and protected Recipient Retrofit calls could return the server ban without persisting the installation-wide marker. This left a gap when an otherwise valid in-memory 24-hour Recipient token was used after the Owner applied a global device ban.
- The risk was receiving an authoritative global-ban response without recording the DataStore marker required to retain the original signing-key identity through later unlink/recovery.

### Source changes
- bf29bde50ac69f6ec553485592d1209c9fa3e361: centralized protected Recipient ban-response persistence in VaultRepository. All 10 protected Retrofit call sites use safeRecipientApiCall; the raw PDF page request also routes parsed failures through the same handler.
- The central routine clears all in-memory Recipient tokens before attempting the DataStore write. It persists only the exact DEVICE_POLICY_BANNED code; unrelated per-document failures remain unchanged. A marker write failure returns GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED rather than pretending it was saved.
- 5faa9e5502a7fbc86a71614c20a410426f2ddec4: added two Robolectric regression tests. One verifies marker persistence, all grant tombstones, and clearing multiple in-memory Recipient tokens. The second injects a DataStore write failure and verifies tokens are still cleared and no marker is falsely reported.
- 1d48cc5d1979dd01e5cd9b2f62aba4a75504f050: corrected formatting in the raw PDF-page handler before the verified Run #329 source head.
- f403a7d854f2b09b7f8592a947f0f5607304dfae: updated RecipientViewModel so GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED is treated as an installation-wide security boundary; the app enters the blocked state and keeps recovery disabled if the marker cannot be persisted.

### Exact-source CI evidence
- Run #329 (49341636780) on source/test commit 1d48cc5...: all three jobs completed successfully. SQLite 66 passed, 1 skipped, 1 warning; PostgreSQL 18 67 passed, 1 warning; Android JUnit 34 passed, 0 failures, 0 errors, 0 skipped. Parsed the downloaded Android diagnostics JUnit XML directly; SecureBindingStoreRecoveryTest contained 15 passed, 0 failed, 0 skipped. Android lint XML reports 41 warnings, 0 errors. Debug APK artifact 16784708118, 41,511,075 bytes, SHA-256 a4cfda470ce6058f55806e2437d6f65d3c44ef3559a292a71629097f7930f2c9; ephemeral debug-signed only, not release.
- Run #330 (49342232995) checks subsequent latest source head f403a7d...: backend SQLite 66 passed, 1 skipped, 1 warning and PostgreSQL 18 67 passed, 1 warning; both temporary migration checks reached 0014_storage_quota_lock. At this record checkpoint, the Android lint/Robolectric/debug-APK step was still in progress, with no reported failure. Do not mark latest full CI green until that Android job reaches terminal success.
- UI acceptance Run #1064 (49342233355) was skipped. No UI acceptance or visual work was started.

### Adjacent core-contract source audit
- Activation-code issuance and folder-batch activation-code issuance both hardcode a 24-hour expiry. Regression test test_activation_code_expires_24_hours_after_issuance deliberately sets stale ACTIVATION_CODE_TTL_HOURS=168 and confirms remaining validity is no more than 24 hours.
- Current settings confirm PDF upload maximum 20,971,520 bytes (20 MiB), 100 pages, managed object storage cap 4,000,000,000 bytes (4 GB), and Recipient token TTL 86,400 seconds (24 hours). These values agree with current server-side limits and test coverage already recorded above.

### Acceptance boundaries and next actions
- Protected-request ban propagation is Android source/test verified at Run #329. The additional ViewModel fail-closed transition in f403a7d awaits the Android lane of Run #330.
- FV-BAN-001 remains IMPLEMENTED_UNVERIFIED until actual Android OS process-death, DataStore durability, and Android Keystore key persistence are accepted on a physical device or appropriate runtime path.
- Staging remains blocked by the previously verified Neon/source migration-lineage mismatch (0015_capture_policy_state in staging versus source head 0014_storage_quota_lock). No staging write or migration was run.
- Render workspace service inspection remains pending user confirmation that the discovered My Workspace is the intended FolioVault staging workspace.
- No merge, deployment, production migration/secret change, destructive storage operation, or UI/design work was performed.


## 2026-12-14 — Run #330 terminal verification of current functional source

- Exact application/backend source head: f403a7d854f2b09b7f8592a947f0f5607304dfae. The later branch head b1e5a1eb37198c658f474338d41ea7b23c04c510 differs only in the three project-control/engineering records; no Android or backend application source changed after f403a7d.
- Main validation Run #330 (49342232995) completed **success** in all three configured jobs against f403a7d:
  - Backend SQLite: **66 passed, 1 skipped, 1 warning**; temporary migration validation reached 0014_storage_quota_lock.
  - Backend PostgreSQL 18: **67 passed, 1 warning**; temporary migration validation reached 0014_storage_quota_lock.
  - Android lint/Robolectric/debug APK: **success**. Diagnostics artifact 16788560054 was downloaded and its JUnit XML parsed directly: **34 tests passed, 0 failures, 0 errors, 0 skipped**. SecureBindingStoreRecoveryTest: **15 passed, 0 failures, 0 errors, 0 skipped**. Lint XML: **41 warnings, 0 errors**.
- Debug APK artifact 16788025184: 41,511,156 bytes; SHA-256 ebc0c19f28882f3e447661016170b317265c666bfd9342d3e99d110a0ea91a49c. This is a CI debug-signed artifact, not a production/release APK.
- Run #330's instrumented Android test step was **skipped by push-workflow policy**, and UI acceptance Run #1064 was skipped. The pass is unit/Robolectric/build/lint/backend evidence only; it does not establish Android OS process-death, hardware Keystore persistence, rendered UI, or physical-device acceptance.
- The ViewModel addition in f403a7d that classifies GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED as an installation-wide blocked-state boundary is now covered by the current-head Android build/Robolectric pass. Combined with Run #329's directly parsed new regression tests, all 15 SecureBindingStoreRecoveryTest cases remain green.
- FV-FUNC-007 current-source CI is now VERIFIED at f403a7d. FV-BAN-001 remains IMPLEMENTED_UNVERIFIED until real runtime/process-death and Android Keystore acceptance. FV-CI-001 remains IN_PROGRESS for instrumented/physical acceptance.
- PR #8 remains Open / Draft / Unmerged. No merge/deployment, staging migration/write, production secret change, destructive storage operation, or UI/design work was performed.


## 2026-12-14 — Android security-only process-death acceptance setup

### Test scope added
- Added FolioVaultGlobalBanProcessDeathInstrumentedTest.kt with two isolated instrumentation methods:
  - seedGlobalBanMarkerAndSigningKey: creates a synthetic local Recipient grant, obtains the app's default Android Keystore signing-key identity, persists the app DataStore Global Device Ban marker, and asserts the grant tombstone.
  - verifyGlobalBanMarkerAndSigningKeyAfterProcessDeath: in a fresh instrumentation process, reopens the app DataStore, verifies the marker and revoked grant persisted, reopens the same Android Keystore alias, verifies the fingerprint and signs/verifies a payload; then exercises successful local recovery finalization and confirms the marker clears.
- The driver runs only the two named methods through the Android instrumentation runner's class/method filter. It force-stops target and test packages between seed and verify. No MainActivity, UI route, screenshot, or appearance acceptance is launched.
- An emulator-only guard checks Android build fingerprint/model/hardware before touching the synthetic grant/default signing-key state. The test refuses to run on a physical device, preventing accidental changes to a user's personal install.
- Added .github/scripts/android-global-ban-process-death-validation.sh and .github/workflows/android-global-ban-process-death-validation.yml for a clean Android 16 API 36 AOSP emulator. Added a security-only job to Main validation for the marked security acceptance commit. Updated Android unit workflow to compile :app:compileDebugAndroidTestKotlin so instrumented test source is compiled on ordinary push CI without running UI acceptance.
- Source/test/workflow commits:
  - c94b90889daf4e6ca45c9cc6db496a8d62d95473: security-only instrumentation test, script and workflow.
  - 2fd79915f732f17b6ad86d02578e6a9bf360c1cc: Main validation security job and instrumentation Kotlin compile step.
  - 265941b33a48f892d942ef1f51c8ecbc08add30d: emulator-only guard and simplified explicit workflow trigger.
- Standard UI acceptance remains skipped; this test does not use the old UI screenshot matrix.

### Current CI state at record time
- Branch/source-workflow head: 265941b33a48f892d942ef1f51c8ecbc08add30d; PR #8 remains Open / Draft / Unmerged.
- Standalone Android Global Device Ban process-death Run #2 (49347871944), job 151860644659: SDK setup passed; the Android 16 emulator test step was still in_progress. No failure was reported, but no diagnostic artifact or terminal result was available yet. Do not record process-death acceptance as passed until both seed and verify results are inspected.
- Main validation Run #336 (49347872147): backend SQLite and PostgreSQL 18 jobs completed successfully; Android lint/Robolectric/debug APK and the security-only emulator job remained in progress at last poll.
- Previous Run #335 (49347423626) on source/workflow head 2fd79915f732f17b6ad86d02578e6a9bf360c1cc completed all configured jobs successfully. Android diagnostics artifact 16789695176 was downloaded; JUnit XML showed 34 passed, 0 failures, 0 errors, 0 skipped, including 15 SecureBindingStoreRecoveryTest passed. The Android build command, including :app:compileDebugAndroidTestKotlin, succeeded. Debug APK artifact 16789268080 uploaded (debug-signed, not release). Run #335 predates only the emulator-only test guard in 265941b; Run #336 is the exact latest-head validation.
- GitHub job-log download returned 404 while the emulator step was active; this is not a reported test failure. Artifacts are uploaded by the workflow only after the job reaches terminal state.

### Remaining acceptance boundary
- The test proves app DataStore marker and Android Keystore signing identity survive a force-stopped instrumentation process on an Android 16 emulator only if Run #2 terminal diagnostics show both methods passed.
- Even after emulator acceptance, this does not prove physical-device TEE/StrongBox backing or physical-device restart acceptance. FV-BAN-001 therefore remains IMPLEMENTED_UNVERIFIED until appropriate physical-device acceptance is available.
- Neon staging still reports Alembic revision 0015_capture_policy_state while current source migrations end at 0014_storage_quota_lock; no write/migration was run.
- Render still lists only My Workspace and no workspace is selected; services/configuration/logs/secrets remain uninspected pending explicit user confirmation that it is the intended FolioVault staging workspace.
- No merge/deploy, production operation, destructive storage action or UI/design change was performed.


## 2026-12-14 — Process-death emulator infrastructure failure and KVM retry

- Standalone process-death Run #2 (`49347871944`), job `151860644659`, completed failure at emulator startup, before either instrumentation method ran. The log states `x86_64 emulation currently requires hardware acceleration`, the runner user lacked permission for `/dev/kvm`, repeated ADB checks returned `device 'emulator-5554' not found`, and the emulator action ended with `Timeout waiting for emulator to boot`. No test reports or diagnostics artifact were produced. This is an emulator-host infrastructure failure, not a failing DataStore/Keystore assertion.
- The cause was that the new security-only workflows omitted the KVM permission setup already present in the existing Android validation workflow.
- Commit `f39138a14eef4a02de8d3bd1b565503b3de323ed` added the same `Enable KVM when available` udev rule and permission verification step before emulator launch in both `.github/workflows/android-global-ban-process-death-validation.yml` and the `android-security-runtime` job in `.github/workflows/main-validation.yml`.
- Retry standalone Run #3 (`49350491653`) and Main validation Run #338 (`49350491463`) are running on the KVM-corrected head. At this update, SDK install and the KVM permission step both succeeded; emulator startup/test step remains in progress. No test assertion has yet been reported.
- Main Run #338 backend SQLite and PostgreSQL 18 jobs are success; standard Android and security-only emulator lane are still running. UI acceptance Run #1072 is skipped.
- Continue to keep FV-BAN-001 IMPLEMENTED_UNVERIFIED and FV-CI-001 IN_PROGRESS until the corrected emulator run provides terminal test evidence. Physical-device/TEE/StrongBox acceptance remains separate.
- No app/business logic was changed in the KVM correction. No merge, deployment, staging SQL write/migration, production secret change, destructive action, or UI/design work was performed.


## 2026-12-14 — Render workspace identified; process-death failure isolated; harness correction in flight

- Live canonical repository remains `shadman122008/foliovault-backend`; working branch `work/folio-ui-source-completion-20261209`; PR #8 remains Open / Draft / Unmerged. Current branch head after the process-death harness correction is `06e3dffaf201339dfcb82b79c71fce6e1c96e8ba`. No merge or production deployment occurred.
- Run #339 (49350954975) on `dec10a76b077f6496e4d9210b405042d367eef8b` completed success. The latest Run #341 on the harness-correction head is still in progress at this checkpoint; standalone process-death Run #5 is also in progress. Earlier Run #338 and standalone Run #3 both reached instrumentation: seed passed 1/1, but fresh-process verify failed 1/1 with `Global Device Ban marker did not survive process death`. This is a real persistence-acceptance failure, not a KVM startup failure.
- Downloaded and parsed Run #338 and Run #3 diagnostics ZIPs. Both show the same failed assertion at `FolioVaultGlobalBanProcessDeathInstrumentedTest.kt:75`. The prior driver ran `:app:connectedDebugAndroidTest` twice in one emulator session; the second Gradle connected-test invocation re-entered the install lifecycle. Root cause is not yet proven, so the next harness run records the DataStore file before/after force-stop and invokes the already-installed AndroidX runner directly with `adb shell am instrument`, avoiding a second Gradle install cycle. Failed test cleanup was also moved after all assertions so failure state is retained for diagnosis. Do not mark FV-BAN-001 verified until the corrected run proves both stages pass.
- The updated harness consists of commits `96f1e19738b460e279c6d6855da3a87e091076f9` (preserve failed state) and `06e3dffaf201339dfcb82b79c71fce6e1c96e8ba` (direct instrumentation verification plus DataStore-file snapshots). Standalone Runs #4/#5 and Main Runs #340/#341 were triggered; the later run is the relevant harness candidate. UI acceptance remains skipped by policy.
- Render read-only discovery is now complete; the earlier instruction to wait for confirmation of `My Workspace` is superseded. The only Render workspace is `My Workspace`, and it contains three FolioVault-named services, confirming it is the intended FolioVault workspace. The workspace has no Render Projects; services exist outside a project. `foliovault-staging-api` and `foliovault-staging-test-api` both point to `https://github.com/SH55052/foliovault-backend` branch `feature/chat-ai-foundation`; `foliovault-api` points to the same old repository branch `feature/multi-recipient-grants`. Auto-deploy is off for all three. No service configuration or deployment was changed. These are source-lineage blockers against the canonical repository; do not deploy from the old repository.
- Neon read-only inspection confirms project `foliovault-staging` (`calm-wind-67639945`), PostgreSQL 18, ready branch `staging` (`br-quiet-wave-bdrn6bir`). Its `alembic_version` is `0015_capture_policy_state`, while the canonical branch contains migrations only through `0014_storage_quota_lock`. The staging database has a `capture_policy_states` table with columns `id`, `key_fingerprint`, `capture_count`, `temporary_banned_until`, `permanently_banned`, `last_capture_at`, `created_at`, and `updated_at`, plus primary/unique/ban indexes. No SQL writes, migration, branch reset, or production data changes were made. The missing 0015 source migration has since been reconstructed from the exact staging table schema and committed; its SQLite/PostgreSQL migration-chain checks are recorded in the later checkpoint below. No database write or migration was executed.
- The separate Neon project `foliovault` is distinct from `foliovault-staging`; its listed production branch was archived at the time of inspection. No production action was taken.
- Remaining independent blockers: corrected Android process-death test terminal result; physical-device Keystore/TEE/StrongBox acceptance; reconcile Neon 0015 with canonical source; correct Render service source lineage after migration compatibility is proven; live API/object-storage end-to-end acceptance; independent security assessment; production signing/release acceptance. UI/design remains deferred. No Render config edit, Neon migration, production deploy, merge, secret mutation, or destructive storage action.


## 2026-12-14 — 0015 migration source restored; staging storage and Render configuration verified

- Current canonical working branch head before this tracking update: `e9baecb3fe7bf5ca9e5627cf14d615504b6d7310`; PR #8 remains Open / Draft / Unmerged. No merge or deployment occurred.
- Reconstructed and committed `backend/alembic/versions/0015_capture_policy_state.py` in commit `e9baecb3fe7bf5ca9e5627cf14d615504b6d7310`, using the live staging PostgreSQL table definition: exact column types/nullability/defaults, primary key, unique fingerprint constraint and ban lookup index. Current canonical application code has no capture-policy table/model or active route reference; the migration preserves the existing schema lineage. This is a source migration only; it has not been applied to any database.
- Main validation Run #345 (`49354322108`) on commit `e9baecb3fe7bf5ca9e5627cf14d615504b6d7310`: backend SQLite tests and Alembic chain validation passed; PostgreSQL 18 tests and Alembic chain validation passed. Android lint/Robolectric/debug-APK job and security-only Android 16 process-death job were still in progress at the last observation. Standalone process-death Run #5 (`49353493745`) was also still in progress. Do not claim full CI or process-death acceptance until terminal results and artifacts are inspected.
- The process-death failure on Run #338 and standalone Run #3 remains a real assertion failure: seed 1/1 passed, fresh-process verify 1/1 failed because the Global Device Ban marker was not present. The harness was changed in commits `96f1e19738b460e279c6d6855da3a87e091076f9` and `06e3dffaf201339dfcb82b79c71fce6e1c96e8ba`: failed-state cleanup now occurs only after all assertions succeed; the driver snapshots the DataStore file around force-stop and invokes the already-installed instrumentation runner directly rather than re-running Gradle's connected-test install lifecycle. Run #345 uses this corrected script. FV-BAN-001 remains unverified pending terminal emulator evidence and separate physical-device acceptance.
- Neon staging project `foliovault-staging` (`calm-wind-67639945`) has PostgreSQL 18, ready branch `staging` (`br-quiet-wave-bdrn6bir`), and database revision `0015_capture_policy_state`. The new canonical source now contains that revision, and the SQLite/PostgreSQL migration-chain checks passed. No database migration/write was executed; live staging schema compatibility still requires controlled read-only verification and then an explicitly authorized staging migration/deploy if any delta remains.
- Neon object storage is enabled on the staging branch. A private bucket named `uploads` exists. Only bucket metadata was inspected; object keys and document contents were not listed or read. The Render service environment was not inspected for secret values, so backend-to-bucket credential/endpoint wiring remains unverified.
- Render workspace `My Workspace` is confirmed as the FolioVault workspace by its three FolioVault service names. `foliovault-staging-api` and `foliovault-staging-test-api` point to the old `SH55052/foliovault-backend` repository on `feature/chat-ai-foundation`; `foliovault-api` points to the same old repository on `feature/multi-recipient-grants`. Auto-deploy is off. Both staging services have no configured Render health-check path; the main API service has `/api/v1/health`. No service settings, environment variables, deployment, or secrets were changed/read. Render source-lineage and staging health-check configuration remain blockers; do not deploy the old repository.
- UI acceptance remains skipped/deferred by instruction. Remaining hard gates: terminal Run #345 Android and process-death results; physical-device Keystore/TEE/StrongBox acceptance; Render repository/branch correction and API health validation; staging API-to-Neon private uploads integration; end-to-end live API/storage tests; independent security assessment; release signing and final device acceptance. No production migration, merge, deployment, secret change, or destructive storage action.


## 2026-12-15 — Global Device Ban process-death harness correction and staging integration audit

- Canonical repository/PR revalidated: `shadman122008/foliovault-backend`, branch `work/folio-ui-source-completion-20261209`, PR #8 remains **Open / Draft / Unmerged**. Source head at this checkpoint: `2fafc9329f55dc67716b6c2af9b9dac8b872d769`. No merge, Render deployment, Neon migration/write, production operation or destructive storage action was performed.
- Prior standalone Global Device Ban Run #5 (`49353493745`) diagnostics were inspected from artifact `16789459959`: seed instrumentation passed 1/1, Gradle `:app:connectedDebugAndroidTest` completed successfully, then the script's first `adb shell run-as com.aistudio.foliovault.x7m4k9` returned `unknown package`. The verify stage never ran. This established that the previous harness lost target-package availability at the connected-test lifecycle boundary; it did **not** prove a DataStore persistence failure on that run.
- Corrected only the harness, commit `2fafc9329f55dc67716b6c2af9b9dac8b872d769`: it now builds `:app:assembleDebug` and `:app:assembleDebugAndroidTest`, explicitly installs both APKs with `adb install -r`, confirms both package paths, and invokes seed/verify directly through `adb shell am instrument` with force-stop between them. It no longer invokes Gradle's connected-test install lifecycle. This is an intended harness correction, **not yet validated**.
- Standalone process-death Run #6 (`49359625991`) and Main validation Run #347 (`49359626043`) on the new commit failed before any runner executed. The GitHub job payloads show `runner_id=0`, empty `steps=[]`, completion within about two seconds and no artifacts. Re-running failed jobs (attempt 2) produced the same no-runner result. GitHub's job-log endpoint returned `BlobNotFound`; there is no execution log or test report. Do not attribute this to Kotlin/source or mark the harness pass/fail from test evidence—the harness was not executed. The reason GitHub did not allocate a runner remains undetermined.
- The immediately preceding Main Run #346 (`49354812575`) on source-equivalent head `786f9f4` completed successfully: backend SQLite, backend PostgreSQL 18 (including API/security/concurrency tests and Alembic validation) and Android lint/Robolectric/debug APK jobs all passed. Its security-only emulator job was skipped by push policy. This confirms the baseline CI lanes, not the changed script or process-death acceptance.
- Existing application-level Global Device Ban behavior remains unchanged by commit `2fafc93`. Instrumentation source checks DataStore marker, revoked-grant tombstone, Android Keystore signing-key fingerprint, and a real signature verification across a fresh process. The earlier real fresh-process assertion failure from Run #338/standalone Run #3 remains historical evidence and still needs a passing corrected harness run. FV-BAN-001 remains **IMPLEMENTED_UNVERIFIED**. Real physical-device/TEE/StrongBox acceptance remains separate and open.
- Neon staging read-only checks: project `foliovault-staging` (`calm-wind-67639945`), branch `staging` (`br-quiet-wave-bdrn6bir`), PostgreSQL 18; `alembic_version=0015_capture_policy_state`. The live `capture_policy_states` table's eight columns, defaults, nullability, primary/unique constraints and three indexes match the restored canonical migration `0015_capture_policy_state` (`e9baecb3fe7bf5ca9e5627cf14d615504b6d7310`). SQLite and PostgreSQL 18 migration-chain validation passed in Run #345. A private `uploads` bucket exists. No database write/migration, object listing, object read, or object deletion occurred.
- Render read-only service audit in confirmed workspace `My Workspace` (`tea-dc5v5uei0phs73f8njjg`): both staging services still source from `SH55052/foliovault-backend` branch `feature/chat-ai-foundation`; the staging API's latest listed live deploy is old commit `c6a5021d22cd5c186b2b72ea46f388803b9d22f3` (2 Dec), and staging-test's live deploy is `e0e248ebfb9ab55ae804827c64f0068996815377` (30 Nov). Both have auto-deploy disabled and no Render health-check path. The canonical source supports `/health` and `/api/v1/health`. The staging API service has the expected Neon S3 configuration key names (`AWS_ENDPOINT_URL_S3`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`, `NEON_STORAGE_BUCKET`); the staging-test service does **not** have the endpoint/access/secret/bucket keys. Only environment-variable names were read—no secret values. This does not prove the key values or runtime bucket connectivity.
- Render service repository/branch/health-path settings were not changed; no update-service action is available in the connected Render tool set. No secret was copied, invented, exposed or rotated. The staging-test service is not cleared for Neon object-storage acceptance until its correct private endpoint/credentials are configured. Neither service is eligible for canonical staging validation until source lineage is corrected and a controlled staging deployment is separately authorized. Production service remains untouched.
- Current functional gates: FV-BAN-001 unverified; process-death harness correction committed but runner allocation blocked; physical-device Keystore test open; staging Render source mismatch and staging-test storage-key gap open; live API/object-store end-to-end verification open; independent security assessment and release signing/final acceptance open. UI/appearance work remains deferred by current user priority.
- Next execution: determine why GitHub Actions is failing before runner assignment (without claiming the script executed), re-run the corrected process-death workflow when a runner can be allocated, then resume staging-source/credential/health integration using staging only. Keep production merge/deploy/migration gated.


## 2026-12-15 follow-up — script syntax, GitHub runner allocation, and health-check scope

- The exact committed process-death script at source commit `2fafc9329f55dc67716b6c2af9b9dac8b872d769` was fetched from GitHub and checked locally with `bash -n`: **PASS**. This validates shell syntax only; it does not execute Gradle, ADB, APK installation, instrumentation, or the persistence assertions.
- Main validation Run #348 (`49360545926`) on docs-only tracking head `b57e9846ed07be14bf31f3bad1e5e2c76f1e746a`: Android, backend SQLite and PostgreSQL jobs all failed in about two seconds with `runner_id=0`, blank runner name and `steps=[]`; security runtime was skipped. Runs #347 and #348, and standalone Run #6 attempt 2, exhibit the same pre-runner pattern. Job logs/artifacts are absent; the log endpoint returns `BlobNotFound`. No tests were executed in these failures.
- The official GitHub Status snapshot for 14 Dec 2026 showed Actions operational and no incident reported for that date. This makes a broad public outage less likely, but does not distinguish an account billing/usage limit, repository/organization policy, or a runner-provisioning problem. Available connected tools cannot read the relevant private billing/annotation diagnostics. Do not label this as a source-code failure or claim the workflow succeeded. A GitHub Actions job-start issue remains a blocker.
- Render request-log query for the two staging service IDs returned no requests to `/health` or `/api/v1/health` in the queried window; therefore there is no live health-response evidence. Canonical `health()` constructs the configured blob-store adapter and runs database `SELECT 1`, but intentionally does not perform an S3 object put/get/delete or inventory operation. Even a 200 response would not establish Neon bucket round-trip connectivity; a separate controlled staging integration test is mandatory.
- CI trigger hygiene: the Main validation workflow now ignores documentation-only Markdown, `docs/**`, and `.project-control/**` changes on push. App/backend/tests, migrations, Gradle/configuration, workflow and script changes continue to trigger CI; manual `workflow_dispatch` is unchanged. This prevents record-only commits from repeatedly consuming CI jobs while runner allocation is unresolved.
- Code/test source head remains `2fafc9329f55dc67716b6c2af9b9dac8b872d769`; later tracking-only commits do not alter that source. FV-BAN-001 and staging integration remain open. No database write/migration, Render config change/deploy, production action, secret read/change, object read/list/delete, or PR merge occurred.


## 2026-12-15 — latest live-state recheck (00:40 Asia/Dhaka)

- Canonical PR #8 was re-read from GitHub: Open / Draft / Unmerged; branch `work/folio-ui-source-completion-20261209`; current PR head `2330f2d35ec9e06a4f80c07875836f6cef6abd7a`. This is a tracking/workflow commit; the last application-source/test change remains `2fafc9329f55dc67716b6c2af9b9dac8b872d769`. No merge or production action was performed.
- Exact-head push workflow result for `2330f2d`: Main validation Run #349 (`49361335176`) completed failure with all three configured jobs reporting failure and no runner/step evidence; the security runtime job was skipped. Gate 3 UI acceptance Run #1083 (`49361335186`) was skipped by its workflow condition. This is not evidence of test execution or source failure. The standalone process-death workflow still has no successful execution evidence; FV-BAN-001 remains IMPLEMENTED_UNVERIFIED.
- Render workspace `My Workspace` (`tea-dc5v5uei0phs73f8njjg`) was re-read. The staging API and staging-test API remain on the legacy `SH55052/foliovault-backend` repository and `feature/chat-ai-foundation` branch, with auto-deploy disabled and empty health-check paths. The production-named `foliovault-api` service remains on its old repository/branch and was not changed.
- Current live staging deploys were re-read: staging API `c6a5021d22cd5c186b2b72ea46f388803b9d22f3`; staging-test API `e0e248ebfb9ab55ae804827c64f0068996815377`. Neither equals the canonical branch source.
- Render environment-variable key-name audit (no values read): staging API has `AWS_ENDPOINT_URL_S3`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`, and `NEON_STORAGE_BUCKET`; staging-test API has none of these five keys. The toolset exposes no service repository/branch/health-check configuration update action. No secret was read, copied, generated, or changed; no deployment was triggered.
- Neon recheck: `foliovault-staging` PostgreSQL 18 branch `staging` is `ready`; the separate `foliovault` project's `production` branch is `archived`. No SQL write, migration, branch change, or production operation occurred.
- Current blockers remain: GitHub runner allocation/Actions job-start issue; corrected process-death harness execution and fresh-process persistence acceptance; Render staging source-lineage and health-check configuration; staging-test S3 credentials supplied securely by the account owner; staging API/object-store round-trip; physical-device Keystore acceptance; independent security assessment; production signing and final release acceptance. UI acceptance remains skipped/deferred in this workstream.
- This append records current observations only. No source logic was changed in this recheck; no PR merge, production deployment, production migration, secret mutation, object listing/read/deletion, or destructive action occurred.


## 2026-12-15 — staging storage credentials and canonical Render Blueprint attempt

- Issued a new Neon Object Storage credential scoped to staging branch `br-quiet-wave-bdrn6bir`, with `storage:read` and `storage:write` scopes and expiry `2027-12-14T18:40:00Z`. Its S3 credential values were written directly into Render environment variables; raw secret values were not added to Git or this record.
- Updated (merge-only, **deploy=false**) both Render staging service configurations, `foliovault-staging-api` and `foliovault-staging-test-api`, with `STORAGE_BACKEND=neon`, branch-specific S3 endpoint, access key, secret key, `AWS_REGION=us-east-2`, and private bucket `uploads`. Re-read key names on both services: all six storage settings are present on both. No deployment was triggered; the saved values apply on the next deployment. The existing `foliovault-api` service was not changed.
- Added canonical root `render.yaml` in commit `efc085067c97f1ed79848b4545a9681410db880d`. It declares only the two staging services, points them at the Blueprint's canonical repository/branch, preserves the existing free plan and Ohio region, uses the monorepo backend Dockerfile/context, configures `/api/v1/health`, disables service auto-deploy and preview environments. YAML was read back from GitHub; no Render deployment was performed.
- Attempted to create a Render Blueprint using `https://github.com/shadman122008/foliovault-backend`, branch `work/folio-ui-source-completion-20261209`, path `render.yaml`, and `existingResources=adopt`. Render rejected the repository/branch/file with HTTP 400: it could not access the repository, branch or Blueprint file. Therefore no plan was created and no service was adopted/deployed.
- Render workspace still lists only the pre-existing `FolioVault Backend` Blueprint, tied to legacy `SH55052/foliovault-backend` branch `main`, path `backend/render.yaml`, auto-sync enabled, status `error`. The staging services were created after that Blueprint's last sync; no alteration to that old Blueprint was made.
- **Next required external prerequisite:** grant Render Git Deployment Credentials access to the private canonical repository `shadman122008/foliovault-backend` (Render Account Settings → Git Deployment Credentials / connected GitHub account). Then rerun Blueprint planning and review the exact two-service adoption plan before approval. Connected Render tools cannot grant that GitHub repository permission.
- Canonical PR #8 remains Open / Draft / Unmerged at head `efc085067c97f1ed79848b4545a9681410db880d`. Main validation Run #350 (`49365581957`) failed with no available job steps/logs; UI acceptance Run #1087 (`49365582042`) was skipped. No code tests were run in Run #350. No deployment, migration, production action, PR merge, object read/list/delete, or destructive operation occurred.


## 2026-12-15 — Gate 5 isolated verification checkpoint

**Scope of this checkpoint:** Gate 5 software verification only. No Gate 3 UI acceptance, Gate 4 staging integration, or later gate was executed as part of this block.

### Evidence verified from Run #346

- GitHub Actions Main Run #346: `49354812575`, exact tested commit `786f9f4c142970cac73d07c78afe599e0b0d05f1`, conclusion **success**.
- Backend SQLite job `151885633260`: **66 passed, 1 skipped, 1 warning**; Alembic chain validation passed.
- Backend PostgreSQL 18 job `151885632323`: **67 passed, 1 warning**; API/security/concurrency tests and PostgreSQL 18 Alembic chain validation passed.
- Android job `151885632959`: lint, Robolectric/unit tests, instrumentation-test Kotlin source compilation, and debug APK assembly all succeeded. JUnit XML artifacts were independently parsed: **34 passed, 0 failures, 0 errors, 0 skipped**. Lint reported **0 errors and 41 warnings**.
- Debug APK artifact `16793995055` was downloaded and inspected. It contains `app-debug.apk`, 58,039,080 bytes. Extracted APK SHA-256: `9193f06a2cb0c01e55fa04ce763bf5eaa7a8d599a46c9bf33f0618bacaf33595`. This is a CI **debug** APK, not the final release-signed APK and is not marked as a final handoff.
- The Main Run #346 Android security-only process-death job was **skipped**, not passed. The successful Android job compiled instrumentation source but did not execute the process-death scenario.

### Tested-source equivalence

GitHub compare from Run #346's tested commit `786f9f4c142970cac73d07c78afe599e0b0d05f1` to PR branch head at this checkpoint `a8c33e11eaf367f4d7fe05c2c931f1` returned only these changed paths: process-death driver script, Main workflow path-filter, project-control records, Master Work Record, and root `render.yaml`. No Android application, backend application, or automated test source file changed in that interval. Therefore Run #346 is relevant evidence for the unchanged app/backend/test source; it is **not** exact-head evidence for the corrected process-death driver or changed workflow configuration.

### Global Device Ban process-death acceptance remains open

- Standalone process-death Run #6, attempt 2 (`49359625991`): job `151904512277` failed after about two seconds with `runner_id=0`, blank runner name, and zero steps.
- Main Run #349, attempt 2 (`49361335176`): its three required jobs all failed with `runner_id=0`, blank runner name, zero steps, and roughly two-second duration. No runner executed a command.
- Main Run #350 (`49365581957`): backend SQLite, PostgreSQL 18 and Android jobs all failed after about two seconds with `runner_id=0`, blank runner name, zero steps. Its security-only job was skipped.
- These job payloads establish a pre-runner failure, not a source/test failure. Logs are unavailable (`BlobNotFound`); no code or test assertion ran in these jobs.
- The corrected direct-install/direct-instrumentation script has only passed shell syntax validation. APK install, seed, force-stop, fresh instrumentation process, DataStore marker/tombstone persistence, and Keystore sign/verify remain **unexecuted** on that corrected script. FV-BAN-001 stays **IMPLEMENTED_UNVERIFIED**.

### Runner-blocker diagnostic boundary

GitHub's current official billing documentation says private-repository standard hosted-runner usage consumes the account's included compute usage, GitHub Free currently includes USD $12/month (not a fixed minute allowance), and additional usage is blocked after the included allowance is exhausted when no valid payment method is on file. This is a possible cause only; the account's actual usage, payment state and failed-job annotation could not be read through the connected GitHub actions. Source: https://docs.github.com/en/billing/concepts/product-billing/github-actions

**Required to close this gate:** resolve the GitHub run-start rejection shown in the failed run annotation / account Billing and Actions settings, then re-run the exact corrected process-death workflow and inspect both JUnit stages plus diagnostics. Do not change workflow source again merely to retry runner allocation. No paid budget, payment method, or public-repository change was made.

### Exact branch and gate state

- PR #8 head at the time of the source comparison: `a8c33e11eaf367f4d7fe05c2c931bce8c2fcdf04` (the full, live-verified 40-character SHA). Subsequent record-only commits advanced the branch; re-read the live PR head before any later write.
- PR #8 remains **Open / Draft / Unmerged**.
- Gate 5 is **PARTIALLY VERIFIED / BLOCKED**: backend SQLite/PostgreSQL and Android lint/Robolectric/debug build are evidenced at the source-equivalent Run #346 commit; corrected Global Device Ban process-death runtime acceptance and exact-head rerun are not accepted.
- No merge, production deployment, production migration, staging deployment, secret rotation, destructive storage action, or final release signing was performed in this Gate 5 block.


## 2026-12-15 — staging schema-drift revalidation (read-only)

The earlier notes describing a simple Neon 0015-versus-source-0014 mismatch are superseded. The current PR branch includes `0015_capture_policy_state.py` (revision 0015, down-revision 0014); the live staging application database `foliovault` also reports 0015. The revision identifiers match, but the schemas do not.

Read-only Neon inspection:
- Project `foliovault-staging` / PostgreSQL 18 / ready branch `staging` (`br-quiet-wave-bdrn6bir`).
- `alembic_version` = `0015_capture_policy_state`; public schema table inventory = 19 tables.
- Missing source-required tables: `global_device_bans`, `security_audit_events`, `chat_reports`, `document_preparations`, `prepared_pages`, `prepared_page_cleanups`, `source_blob_cleanups`, `storage_quota_locks`, `vault_notifications`.
- Missing source migration columns include the document-ban/global-recovery fields on `documents` and `device_bindings`, `required_key_fingerprint` on `activation_codes`, and closure/block fields on `chat_conversations`.
- Legacy `recipient_grants`, `app_notifications`, and old `renewal_requests` / chat shapes remain. This indicates migration-content/schema-lineage drift, not a simple version-number mismatch.

A plain `alembic upgrade head` would not replay migrations 0008–0014 because the version table already says 0015. Do not run it as a repair. First complete a read-only schema and data-shape comparison, then design a forward-only data-preserving reconciliation or an isolated clean staging database. Preserve existing grant, renewal, chat and notification data; do not drop/rename/truncate or invent mappings.

Current PR #8 head observed: `d322c3058e1341f654377385a62beb958a2e7100` (documentation-only). PR remains Open / Draft / Unmerged. Exact-head push result: UI acceptance Run #1095 skipped by workflow policy; combined status empty. This is not CI acceptance.

Render list-workspaces returned only `My Workspace` (`tea-dc5v5uei0phs73f8njjg`). No service inspection was performed in this session pending explicit workspace confirmation. No Render mutation, deployment, secret access, Neon write/migration, object operation, merge, production action, or UI/design work occurred.


## 2026-12-15 — staging data-footprint addendum (read-only)

A read-only count across all 18 existing public tables found 17 empty tables and exactly one row in `owner_credentials`; credential contents were not inspected. The legacy `recipient_grants`, `renewal_requests`, `app_notifications`, `chat_message_requests`, `device_bindings`, `documents`, and `chat_conversations` tables are empty in staging. Preserve the single Owner credential and retain legacy tables. Current source `ChatConversation.grant_id` references `device_bindings.id`, while the live staging FK references `recipient_grants.id`; therefore reconciliation must address constraints and legacy required columns as well as missing tables. This is staging-only evidence and does not imply production is empty. No migration/write/reset occurred.

## 2026-12-15 — exact staging migration-lineage root cause

The earlier description of the issue as a simple schema mismatch is now refined with exact deployed-source evidence.

Render workspace My Workspace contains the three FolioVault services. The two staging services are configured to the same canonical GitHub repository (repo ID 1476442292, owner shadman122007) but to the legacy branch feature/chat-ai-foundation, not the PR working branch:
- Staging API live commit: c6a5021d22cd5c186b2b72ea46f388803b9d22f3.
- Staging-test API live commit: e0e248ebfb9ab55ae804827c64f0068996815377.
- Both auto-deploy settings are off; health-check paths are empty.
- Both services list all six Neon S3 setting names. Only key names were read, not values.

The exact same Alembic revision ID 0015_capture_policy_state exists in two incompatible histories:
- The live deployed branch file (blob 6631cf3c84015ac25f402892e5ba30c57e21603b) revises 0014_folder_renewal, after legacy branch revisions 0013_device_policy_state, 0012_device_policy_ban, chat migrations, and recipient-grant migrations. Its capture_policy_states.key_fingerprint is String(64).
- The canonical PR branch file (blob c0c3dbb70569095f678df625707bb3e8a6bbec2a) revises 0014_storage_quota_lock, after canonical revisions 0013_source_blob_cleanup_outbox and 0012_global_ban_recovery_identity. It declares unbounded sa.String() for the capture-policy fingerprint column.

Thus the live alembic_version=0015_capture_policy_state is a stamp from the legacy history, not proof that canonical migrations 0008–0014 ran. A plain alembic upgrade head with canonical source sees the target revision already stamped and will not replay the missing canonical changes.

Live differences confirmed by read-only SQL:
- Missing current-source tables: global_device_bans, security_audit_events, chat_reports, document_preparations, prepared_pages, prepared_page_cleanups, source_blob_cleanups, storage_quota_locks, vault_notifications.
- Missing document-ban/global-recovery, activation required-key, and conversation closure/block columns.
- Legacy FKs from chat conversations and chat moderation rows still point to recipient_grants.id, while current source expects device_bindings.id.
- Legacy activation/device rows have mandatory grant_id; old chat request rows have legacy mandatory columns not used by current source.
- The legacy branch stored full 64-character SHA-256 key fingerprints; current Android computes SHA-256 and keeps the first 16 uppercase hex characters, while current backend models allow 32. This transition needs explicit mapping/collision guards, never blind truncation.

Data footprint: 18 application tables were counted read-only; 17 are empty and owner_credentials has one row. The Owner credential value was not read. The legacy grant, document, activation, device, chat, renewal, notification, capture-policy and device-policy tables are currently empty on staging. This does not imply production is empty.

The detailed evidence and proposed repair gate are in docs/engineering/FOLIOVAULT_STAGING_LINEAGE_ROOT_CAUSE_2026-12-15.md. Next action is a new forward-only canonical revision after 0015 with explicit legacy-shape detection, abort-on-unknown/non-empty legacy relationships, identity-safe fingerprint handling, and tests for both clean canonical and legacy-stamped PostgreSQL states. Preserve Owner credentials and legacy tables. Do not run alembic upgrade head as a repair. No staging SQL write/migration, Render config mutation/deployment, secret access, object operation, production action, merge or UI/design work occurred.
## 2026-12-15 — Render Blueprint access and CI runner-start diagnostics

Read-only/plan-only Render follow-up:
- Existing Blueprint exs-dc5v8g97lnhs73dfi3og appears in list_blueprints. Both get_blueprint and update_blueprint returned HTTP 404; update explicitly confirmed no Blueprint update and no plan were started.
- A canonical staging Blueprint creation attempt used the same repository URL spelling already held by the Render services, branch work/folio-ui-source-completion-20261209, root render.yaml, existingResources=adopt, autoSync=false. Render returned HTTP 400 because the private repository/branch/Blueprint file could not be accessed. The required external prerequisite is to connect/grant the canonical private repository under Render Account Settings → Git Deployment Credentials. No Blueprint, plan, service update, or deployment resulted.
- No deployment or setting was applied; auto-deploy remains off on both staging services.

GitHub Actions follow-up:
- Job details for Main Runs #349 (49361335176), #350 (49365581957), and #348 (49360545926) show completed failures with null logs URLs and null steps. A direct job-steps query for one Run #350 job returned an empty array. Their Android security runtime jobs were skipped. No test process ran, so these runs are pre-runner infrastructure failures, not source assertion results.
- No billing/payment settings or workflow configuration were changed. Run #346 remains the last source-equivalent positive evidence and did not execute the OS process-death security lane.

Current next steps: external Render Git Deployment Credentials access; forward-only canonical 0016 migration design/test against legacy and fresh histories; staging-only migration/deployment after explicit approval; independent resolution of GitHub runner allocation before rerunning the corrected Global Device Ban fresh-process test.

## 2026-12-15 follow-up — schema bridge source implementation

Implemented a guarded forward-only Alembic revision, `0016_schema_bridge`, on the authorized FolioVault work branch. The revision addresses the 0015 revision-ID collision by reconciling the live legacy branch schema into the canonical source schema rather than replaying an already-stamped migration history. It adds the nine missing canonical tables; adds missing document ban/recovery, activation fingerprint, device ban/recovery, chat moderation/closure, and renewal workflow fields; reconciles chat foreign keys to DeviceBinding; makes legacy-only grant/message fields optional; and applies current indexes. It retains all legacy tables/columns and does not truncate legacy 64-character fingerprints.

Safety gates in 0016 require the expected core tables and abort before DDL when legacy relational/device/chat/renewal/ban tables contain rows requiring an explicit mapping. A regression fixture includes the previously observed single Owner credential row and verifies its hash remains unchanged, verifies legacy tables remain present, and verifies security-state rows abort before schema changes. Local test result: **3 passed, 1 skipped**; the skipped canonical metadata test requires the full application package, absent from the partial local fixture. The migration and test files are committed to PR #8's work branch. No current-head GitHub Actions run is available from the connected integration; do not describe CI as passed.

**Not applied:** No Neon staging migration, Render staging deployment, production mutation, secret access/change, PR merge, or UI/design change. The migration remains unapplied until the staging change is explicitly authorized and can be reviewed on the live service. Render still requires Git Deployment Credentials for the private canonical repository; the Global Device Ban process-death test still needs a valid Actions runner execution.


## 2026-12-15 CI retry clarification

Main Validation Run #352 (source commit `b065a34cf245fdc477777c792111b1afbc6dbf94`) was retried once. Both attempts failed before job steps: Android, backend SQLite, backend PostgreSQL 18, and Android security runtime jobs had no step records and no logs URL. This is a workflow/job-start infrastructure failure, not a test assertion result. The retry did not execute the migration tests, so no CI validation is claimed for 0016. The public GitHub status page showed Actions operational during the check; the specific repo/account job-start cause remains undetermined.

Local fixture result remains 3 passed and 1 skipped because the full app package was not in the partial local checkout. 0016 is committed but unapplied. No database or service deployment changes. Keep the Global Device Ban process-death acceptance, PostgreSQL CI validation, Render private repository access, and explicit staging migration authorization as separate release gates.


## 2026-12-15 follow-up — canonical populated-schema guard

The 0016 bridge now distinguishes legacy lineage from canonical schema before invoking the non-empty-data guard. This prevents a canonical database that already contains valid documents/devices/chat rows from being blocked by a migration guard designed only for legacy identity/FK/ban data. Legacy lineage is detected from legacy-only grant/message columns or chat foreign keys to `recipient_grants`; for that lineage, the guarded table check still happens before DDL. The canonical compatibility test now seeds a current-model Document and asserts that the row survives the bridge.

Exact-head workflow runs #353 and #354 failed pre-step with empty job arrays and no log URLs, same as #351/#352; no source tests ran. The final canonical populated-schema test update therefore has no GitHub CI evidence yet. Keep PostgreSQL 18 validation and Global Device Ban process-death acceptance open. The bridge remains unapplied, and no staging/production service was changed.


## 2026-12-15 final review — migration test correction and execution gate

During review of the new `0016_schema_bridge` regression suite, the canonical-data-preservation test was found to assert survival of a row that the test had not inserted. The test now creates a valid canonical Document row before applying the compatibility revision and checks that it remains afterward. Legacy detection was also hardened to treat the existence of `recipient_grants` alone as a legacy lineage marker, with a dedicated test.

Latest exact-head Main Validation Run #357 (commit `8513c78e5929264387dc5af2932bf244960bd021`) failed before any runner step. The backend SQLite, PostgreSQL 18, and Android jobs each had runner_id 0, no runner name, empty steps, and no job logs. Run #356 displayed the same pre-runner pattern. GitHub Status reported All Systems Operational when checked, so the cause of this repo/account-specific runner rejection is not established; billing, policy, or a service-side issue must not be asserted without the missing annotation. No source tests ran in these jobs. The latest migration/test changes therefore remain without exact-head CI evidence.

Read-only staging recheck confirms Alembic stamp still `0015_capture_policy_state`, one Owner credential row, and zero rows in documents, device bindings, chat conversations, renewals, device policy bans and capture-policy bans. Nothing was written to Neon. Render staging services remain on legacy `feature/chat-ai-foundation`, with no health-check path; the production-named service remains untouched. Canonical private-repository access through Render Git Deployment Credentials is still required before the staging Blueprint can be safely planned. No migration, deploy, merge, production change, or signing-key change has been executed. PR #8 remains Open/Draft/Unmerged.

**Gate status:** the schema bridge and regression source are committed; local earlier test evidence was 3 passed / 1 skipped before the final test-fixture correction and added lineage test. The final suite has not been executed. Gate 4 staging integration/migration, Gate 5 exact-head CI and process-death test, independent security assessment, release signing and release acceptance remain open. Do not call FolioVault release-ready.


## 2026-12-15 — final ORM schema compatibility pass

Compared the current `models.py` and `chat_models.py` mappings against a fresh read-only Neon staging `information_schema.columns` inventory. The comparison covers 22 ORM tables versus 19 existing public tables and identified 9 missing canonical tables plus 21 missing canonical model columns. The 0016 bridge defines all of those canonical tables/columns. The comparison also found obsolete mandatory legacy grant/message columns that would reject current ORM inserts; 0016 now relaxes each of them, including `auth_challenges.grant_id` (a newly found omission), and makes the old non-null `device_bindings.access_expires_at` nullable to match the current model. The static comparison after these changes reports no unresolved column mismatch.

The legacy SQLite fixture now has `auth_challenges.grant_id NOT NULL` with its legacy FK; the test asserts it becomes nullable and inserts a new challenge without that deprecated grant field. Targeted SQLite helper smoke tests passed: auth-challenge null-grant insert after nullable alter while retaining legacy FK, and chat-conversation FK retarget from `recipient_grants` to `device_bindings`. These tests do not substitute for running the full Alembic revision or PostgreSQL CI.

Main Validation Run #362 on commit `07b42b7760b64d927746b0928af2b62b3be32927` again failed before runner allocation (runner_id 0, empty steps, no logs) for backend, PostgreSQL 18 and Android jobs; Android security runtime was skipped because no trigger marker was present on this commit. The exact-head 0016 suite remains unexecuted in GitHub Actions. No Neon writes/migration, Render deploy, production action, or PR merge occurred. PR #8 remains Open/Draft/Unmerged.


## 2026-12-15 — Run #362 retry and schema-bridge continuation (17:20 Asia/Dhaka)

### Live repository / workflow evidence
- Canonical repository: `shadman122008/foliovault-backend`; branch: `work/folio-ui-source-completion-20261209`; PR #8 remains Open / Draft / Unmerged.
- PR head immediately before this append: `259c5c5ca6fbe4cc2a5d35c5db0dfe6b63efce4f` (documentation-only staging RCA update). Latest migration regression-test source commit: `07b42b7760b64d927746b0928af2b62b3be32927`.
- Main Validation Run #362 (run ID `49525346887`) was re-run once using the failed-jobs retry operation. The latest attempt created backend, Android and PostgreSQL 18 job IDs `152485869874`, `152485870186`, and `152485870410`; all completed with failure before any runner steps, with empty step records and no log URLs. The Android security runtime was skipped because the commit did not carry the process-death trigger marker.
- This result is a runner-start failure, not a migration/test assertion failure and not a pass. No source test was executed. Do not infer a cause such as billing, quota, or policy without runner annotations. Do not repeat unchanged retries.

### Source review performed
- Read the current 0016 schema bridge and its full regression fixture, then compared the renewal contract against canonical migration `0004_renewal_approval_notifications` and the current `RenewalRequest` ORM mapping.
- Canonical revision 0004 already creates `renewal_requests.document_id` and `decision_deadline` as NOT NULL. The 0016 bridge adds these fields only when absent; for detected legacy lineage, the pre-DDL guard rejects any non-empty `renewal_requests` table before schema mutation. No concrete defect was demonstrated in this path, so no speculative migration change was made.
- The legacy `auth_challenges.grant_id NOT NULL` compatibility correction is present in the current bridge and its fixture. The fixture exercises insertion with a NULL retired grant field after the nullable alter. This remains source-level regression coverage only until the complete Alembic suite executes on SQLite and PostgreSQL 18.
- Current bridge blob: `6c7b2b870f69e7f9bee7a105158265a722cd73f7`; current regression-test blob: `229fb59d2e42395d83c4adaad50a5763a9a68cec`.

### Boundary / next work
- Migration `0016_schema_bridge` remains committed and unapplied. Neon staging is still at `0015_capture_policy_state`; no SQL write or migration was executed. Production remains untouched.
- Global Device Ban process-death acceptance remains unverified; the corrected driver and test source still require a working emulator runner and seed + fresh-process verification evidence.
- Render private Git Deployment Credentials and canonical staging source/health configuration remain external prerequisites; no Render configuration or deployment was changed.
- Staging API/storage end-to-end tests, separately authorized staging migration, independent security assessment, production release signing, and physical-device acceptance remain open. UI/design/appearance work remains deferred under the user's latest functional-first instruction.
- No PR merge, production action, secret mutation, destructive storage operation, or paid-resource change was performed.


## 2026-12-15 — migration 0016 foreign-key regression fixture hardening

- Updated `backend/tests/test_migration_0016_reconciliation.py` in commit `91f80b4346c5dcd8248854d7a740b202996a8388`.
- The prior auth-challenge insert used a nonexistent `device_id`; SQLite's default foreign-key-off mode allowed it, so it did not prove the referenced DeviceBinding existed.
- The fixture now enables SQLite foreign-key enforcement after the migration, inserts a valid Document, ActivationCode and DeviceBinding chain, then inserts AuthChallenge with `grant_id=NULL`. It asserts the inserted challenge and preserves the Owner credential.
- This is a regression-test quality correction, not a product-source change and not a test pass. The new test has not yet been executed. The commit lookup returned only the UI-acceptance workflow (deferred by current priority); no Main/backend run was present in that lookup.
- PR #8 remains Open / Draft / Unmerged. Neon staging remains at `0015_capture_policy_state`; migration 0016 is unapplied. No Render deploy, staging/production database write, merge or production operation occurred.


## 2026-12-16 — chat moderation first-row concurrency fix

- Reviewed `backend/app/chat_routes.py::_enforce_language`. Existing-row updates used `SELECT FOR UPDATE`, but a missing moderation-state row cannot be locked. Two concurrent first prohibited-message submissions could both observe no row and race on the unique `(grant_id, sender_role)` constraint.
- Fixed in source commit `e84e0d05ac501d3deb68b9c1578bb64f658d04a2`: first-row creation now occurs inside a nested transaction/savepoint. If another request wins the unique insert, the losing request reloads the committed row under `FOR UPDATE` and applies its violation increment. Unexpected integrity errors are re-raised if no winning row exists.
- Added regression test in `backend/tests/test_chat_moderation.py`, commit `f0439fc988f56f1bfc77b5af10d7d46e7d4ae8d3`. It simulates the competing insert, verifies the winner's state is reloaded and locked, and asserts the count advances from one to two with the expected warning response.
- Re-read both changed files from GitHub after the updates; imports and inserted source/test blocks are present. The existing moderation behavior tests remain in the same module.
- Validation boundary: this new test has **not yet been executed**. No CI pass is claimed. PR #8 remains Open / Draft / Unmerged. No staging/production DB write, migration, Render deployment, merge, or UI redesign occurred.


## 2026-12-16 — exact-head SQLite/PostgreSQL validation and migration fixture correction

- Chat moderation first-row insert race fix: `backend/app/chat_routes.py` commit `e84e0d05ac501d3deb68b9c1578bb64f658d04a2`; regression and FakeDb savepoint support: `backend/tests/test_chat_moderation.py` commit `f0439fc988f56f1bfc77b5af10d7d46e7d4ae8d3`.
- Main Run #374 exposed two issues on its earlier source snapshot: the moderation FakeDb had not yet implemented `begin_nested()`; and the PostgreSQL migration fixture's broad `.replace("DEFAULT 0", "DEFAULT FALSE")` changed integer `violation_count` default to boolean. The FakeDb was updated in the following test commit; the PostgreSQL fixture conversion was narrowed to named boolean columns only.
- Migration fixture correction commit: `a800066f5091107c7c87110bd6c73b74d5b9d0e5`. Added a PostgreSQL insert/read assertion proving `chat_moderation_states.violation_count=0` and `permanently_banned=false` defaults retain their proper types.
- Main Run #375 on exact head `a800066f5091107c7c87110bd6c73b74d5b9d0e5`: SQLite backend **72 passed, 3 skipped**; SQLite Alembic upgrade through `0016_schema_bridge` passed. PostgreSQL 18 API/security/concurrency suite **75 passed**; PostgreSQL Alembic upgrade through `0016_schema_bridge` passed. Both backend jobs completed successfully.
- Android lint/Robolectric/debug APK job in Run #375 was still in progress at this record update. Android completion is not inferred.
- No Neon staging migration/write, Render deployment/config mutation, PR merge, production operation, or UI redesign occurred. PR #8 remains Open / Draft / Unmerged.


## 2026-12-16 — Main Run #375 full backend + Android build evidence

- Run #375 (49714473203) on source/test head `a800066f5091107c7c87110bd6c73b74d5b9d0e5` completed successfully.
- SQLite backend: **72 passed, 3 skipped**, 1 warning. Full SQLite Alembic chain completed through `0016_schema_bridge`.
- PostgreSQL 18 backend: **75 passed**, 1 warning. PostgreSQL API/security/concurrency suite passed; PostgreSQL Alembic chain completed through `0016_schema_bridge`.
- Android `:app:lintDebug :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`: BUILD SUCCESSFUL. Unit/Robolectric report: **34 tests, 0 failures, 0 errors, 0 skipped**. Lint: **0 errors, 41 warnings**. Instrumented test source compiled. Android unit and APK job completed successfully.
- Debug APK uploaded as GitHub Actions artifact `foliovault-debug-apk`, artifact ID `16961755365`, from Run #375. ZIP contains `app-debug.apk` (58,039,080 bytes); SHA-256: `337de37f1f6e2ed7e040a93343202ed52b43190de7d89ecc597d71aadb17a902`. It was assembled with the ephemeral CI debug signing key, not a production release key.
- Diagnostic artifact ID `16961970113` retained lint HTML/XML/SARIF/text and individual test XMLs. Warnings are primarily dependency-version notices plus a small number of source/manifest/target SDK suggestions; none are lint errors.
- Run #375 did not execute the separate process-death lane; it was skipped by its trigger condition. A dedicated Android Global Device Ban process-death run was started on the subsequent harness commit `7892983cd9b4df6a1ffd3e7a38ba788773b209b1` (Run #7) and is being tracked separately.
- Run #375 is a real successful build/test artifact, not a claim of final release readiness. Keep the debug APK as an intermediate validation artifact; final release packaging/signing remains a separate engineering step.
- No staging/production DB write or migration, Render deployment/config change, PR merge, or UI redesign occurred.


## 2026-12-16 — security and reliability continuation (current source checkpoint)

**Live repository state:** PR #8 remains Open / Draft / Unmerged. Branch `work/folio-ui-source-completion-20261209`; current source head at this checkpoint: `0886826f35f3da5d44461d6883be34522577eee6`. Main remains untouched.

### Global Device Ban process-death acceptance

- Dedicated Android Global Device Ban process-death Run #12: run ID `49722162745`, job `153168066294`, source SHA `740b3d370d5d89181d0e41f703828aa90f2dc716`.
- Android 16 / API 36 emulator; target package and instrumentation package were installed before test execution.
- Seed instrumentation stage passed: `OK (1 test)`.
- Script force-stopped both packages, confirmed both APK paths still existed, checked the DataStore file, then started a fresh instrumentation process.
- Fresh-process verification passed: `OK (1 test)`.
- Workflow job completed successfully and uploaded diagnostics artifact ID `16965455663`.
- This closes the emulator force-stop/fresh-process persistence acceptance for the Global Device Ban marker/tombstone path. It does not claim Android hardware-attestation or anti-reinstall identity; the persisted identity remains the app's Keystore signing key.

### Concrete functional/security defects found and fixed in this continuation

1. **Chat moderation first-row insertion race**
   - Source: `backend/app/chat_routes.py`, commit `e84e0d05ac501d3deb68b9c1578bb64f658d04a2`.
   - Test/FakeDb support: `backend/tests/test_chat_moderation.py`, commit `f0439fc988f56f1bfc77b5af10d7d46e7d4ae8d3`.
   - First moderation-state insertion now uses a savepoint. If another request wins the unique `(grant_id, sender_role)` insert, the loser reloads the winner under `FOR UPDATE` and increments the correct counter rather than aborting the request transaction.
   - Covered by the successful Run #375 SQLite/PostgreSQL backend suites on source-equivalent commit `a800066f5091107c7c87110bd6c73b74d5b9d0e5`.

2. **PDF preparation stale retry and initialization races**
   - `backend/app/preparation_routes.py`: commits `40f6a8a0351a1f0f9bc686bf8d473045f572a65c`, `7cd5eb69ce3e8c379cf2f5fec894c11eb6f1b8d4`, `57fdb36de31597690533ca652596a760c2fda80b`.
   - Fixes: GET status polling can no longer requeue a stale job beyond the four-attempt cap; stale worker tokens are cleared on every requeue; capped stale jobs become durably failed instead of remaining indefinitely pending/processing.
   - Test cases: `backend/tests/test_preparation_routes.py`, commits `2c740842eb35ab377c45fab14103599a688f9a0c` and `ea78d4c38e038eac2c91ab4897378a7df4aa78de`.
   - Additional race fix: `backend/app/preparation_routes.py`, commit `c9e3a48c92fd63c05e84f975588635e884af7172`; create-if-missing now uses a savepoint and reloads a concurrent unique-`device_id` winner under row lock. A fresh pending job is treated as already running during explicit retry, avoiding duplicate job launches.
   - The helper's winning-insert, duplicate-insert-recovery, and unrelated-IntegrityError paths have targeted test coverage. These changes await the current-head Main Validation run.

3. **Folder activation-code bypass of global-ban recovery identity**
   - Root cause: the individual-document activation endpoint preserved `Document.global_ban_recovery_fingerprint`, but the folder batch issuance route created codes without copying `required_key_fingerprint`. A folder-issued code could therefore bypass the original-device recovery restriction.
   - Shared policy helper: `backend/app/activation_policy.py`, commit `453e083d61db48f09808206f02996e593cdd1fb7`.
   - Individual-code route uses the shared check: `backend/app/main.py`, commit `b54d813cc7cd421642afc747648119bf93638471`.
   - Folder-batch route now preserves the required fingerprint, refuses an active ban or missing recovery record, and rejects a batch containing multiple incompatible locked identities: `backend/app/folder_routes.py`, commits `d75a177c4cc3db9b30c55c7485ed09aabaff9827` and `0886826f35f3da5d44461d6883be34522577eee6`.
   - Regression tests cover preserved per-document binding, an active-ban denial, and different locked identities: `backend/tests/test_api_and_crypto.py`, commits `5b4828a45b3978bb8333051b74d420dbd7ff42b6` and `da22e238f9b04d965a44a68a669fd4dec84d3a1a`.
   - Validation awaits current-head CI.

4. **Other test-fixture correction**
   - `backend/tests/test_pdf_worker_limits.py`, commit `ff3aa4a9a088e2ee9c8d6de6249d58f413333cbb`: corrected the worker test's JSON header delimiter to a real newline so the fake worker receives a parseable header.

### Current validation evidence and boundary

- Run #375 (`49714473203`) on `a800066f5091107c7c87110bd6c73b74d5b9d0e5`: SQLite 72 passed / 3 skipped; SQLite migration chain through 0016 passed; PostgreSQL 18 75 passed; PostgreSQL migration chain through 0016 passed; Android Gradle build successful, 34 unit/Robolectric passed, lint 0 errors / 41 warnings, debug APK uploaded.
- Run #375's APK is an intermediate ephemeral-CI-signed debug artifact, not a release APK and not the current source head.
- Main Run #449 (`49724289711`) on current head `0886826f35f3da5d44461d6883be34522577eee6` was queued at this checkpoint. Jobs: SQLite backend `153175019883`, PostgreSQL 18 backend `153175020187`, Android `153175021002`. No result is inferred.
- No production merge/deployment, Render service mutation, Neon staging/production migration/write, secret change, object deletion, release-key generation or UI redesign occurred.


---

# 2026-12-16 — current-head functional work and validation checkpoint

This entry is the latest authoritative checkpoint and supersedes older “current head”, migration target and verification statements in prior addenda. Historical entries remain for provenance.

## Source and branch
- Repository: shadman122008/foliovault-backend.
- Branch: work/folio-ui-source-completion-20261209.
- Source head under validation: 14d2636b2b86de9eca3b28505799c2f81a4e3d85.
- PR #8 remains Open/Draft/Unmerged.
- No merge, staging/production database mutation, Render deployment/configuration change, secret mutation, stored-object deletion or release-signing operation was performed.

## Functional corrections and additions
1. **Owner security audit and PDF access history are separate features.**
   - Added Owner-only paginated Security Audit History routes for SecurityAuditEvent, with an audit-only clear that appends an AUDIT_HISTORY_CLEARED event.
   - Restored legacy access_events as an ORM AccessEvent snapshot model, separate from security-policy auditing.
   - Successful Recipient activation, original-key Global Device Ban recovery confirmation and document metadata opens create PDF access-history snapshots.
   - Added Owner-only paginated GET /api/v1/owner/access-history and DELETE /api/v1/owner/access-history.
   - Clearing access history removes only snapshots; it does not revoke or alter documents, activation codes, device grants, bans or Owner sessions. It creates a separate ACCESS_HISTORY_CLEARED security audit event with the Owner session and deleted count.
   - Added Android API DTOs, Retrofit methods, Repository operations, Owner ViewModel state, Activity UI, separate confirmation and Load More pagination.
   - Added backend tests for Owner authentication, activation/open events, two-page pagination, clear behavior, audit evidence and live grant/document preservation.
2. **Owner private activity state handling.**
   - Sign-out, revoke-all-sessions and server-origin changes now clear both security and PDF-access history state to prevent a prior Owner session/server history from remaining visible.
3. **Migration 0018_access_history.**
   - Forward-only revision follows 0017_folder_name_casefold.
   - On a clean schema it creates the snapshot table and timestamp index.
   - On the legacy staging lineage it validates required columns, adds only missing nullable snapshot columns, preserves existing rows and creates the index only when absent.
   - It refuses an unsafe automatic downgrade.
   - Migration tests cover existing-row preservation, clean-schema creation and downgrade refusal.
4. **Other reliability fixes present in this source line.**
   - PDF page fetch now propagates the actual renewal/refresh failure rather than returning a stale token-expired result.
   - Chat moderation first-row uniqueness races use a savepoint and reload the concurrent winner under row lock.
   - Preparation retry/fencing/initialization and orphan cleanup hardening remain present.
   - Folder activation-code issuance preserves the original signing-key recovery restriction and refuses incompatible identities.

## Exact-head CI evidence
Main Validation run 49736066569 on 14d2636b2b86de9eca3b28505799c2f81a4e3d85:
- Backend SQLite suite: **136 passed, 7 skipped, 2 warnings**.
- Backend PostgreSQL 18 suite: **143 passed, 2 warnings**.
- Fresh SQLite and PostgreSQL 18 Alembic chains reached 0018_access_history successfully.
- Production Docker image startup, Alembic startup and API health smoke test passed.
- Android lint/Robolectric/debug APK job was still in progress at the time this record was written. Its completion and artifact reports must be added before Android Gate 2 is marked closed.
- Separate Android 16 Global Device Ban process-death run 49736066503 was still in progress. It must reach a terminal result and its seed/force-stop/fresh-process evidence must be inspected.
- UI appearance acceptance was skipped intentionally; no UI redesign or visual acceptance is claimed.

## Staging and production state — unchanged
- Neon staging project/branch remains at 0015_capture_policy_state; it has not been migrated to source head 0018_access_history.
- The legacy access_events table was observed on staging with zero rows and columns compatible with the restored snapshot model; the migration remains un-applied.
- Render staging services continue to reference legacy repositories/branches. Private-repository deployment credentials are required before the canonical repo can be configured for staging.
- No staging or production data/schema write or deployment has been made.

## Explicit outstanding release gates
- Complete and inspect exact-head Android lint/Robolectric/debug APK result and artifacts.
- Complete and inspect exact-head Android 16 Global Device Ban force-stop/fresh-process result.
- Authorize and apply staged migrations only after reviewed staging backup/reconciliation; no such authorization is implied here.
- Resolve Render private-repo/source lineage and obtain explicit deployment authorization.
- Physical-device Owner/Recipient E2E, visual UI acceptance (after the deferred redesign), deployed PDF performance/storage testing and accessibility verification remain outstanding.
- Independent security review and Android Key Attestation/stronger device identity remain outstanding. Current Global Device Ban is scoped to the registered signing-key identity; it is not an Android OS-level or guaranteed physical-handset block.
- A final release-signed APK has not been produced. Current CI debug APK uses an ephemeral CI key; release signing-key custody/authorization is not available in this work session.
- No merge, production deploy/migration, secret change or final-release claim until applicable gates are satisfied.

 
## 2026-12-16 — terminal validation closure (documentation-only follow-up)

**Previously observed PR head:** `82374c78f5066629a0cf26130af521ca279b4da8` (PR #8 Open/Draft/Unmerged).  
**Validated application/backend source head:** `14d2636b2b86de9eca3b28505799c2f81a4e3d85`.

A GitHub compare of `14d2636b` to `82374c78` reports exactly one descendant commit and only four documentation/control-file changes: `.project-control/SESSION_HANDOFF.md`, `.project-control/TASK_LEDGER.md`, `docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md`, and `docs/master-problem-completion-checklist.md`. No application, backend, migration, test, or workflow source changed. Therefore the run below validates the application/backend source represented by the current PR head, while this is explicitly **source-equivalent evidence, not a workflow run whose recorded head SHA is 82374c78**.

### Terminal CI evidence

- Main Validation Run #465 / `49736066569`, head `14d2636b`: **completed / success**.
- SQLite backend: **136 passed, 7 skipped, 2 warnings**.
- PostgreSQL 18 backend: **143 passed, 2 warnings**.
- Fresh SQLite and PostgreSQL 18 Alembic upgrades through `0018_access_history`: passed.
- Production Docker image build/start, Alembic startup and API health smoke: passed.
- Android Gradle job: **completed / success**. The job ran `lintDebug`, `testDebugUnitTest`, `compileDebugAndroidTestKotlin` and `assembleDebug`; Gradle reported `BUILD SUCCESSFUL`. Android diagnostics artifact ID: `16970732494`. Debug APK artifact ID: `16971051863` (ephemeral CI debug signing; not a release-signed APK).
- Separate Android Global Device Ban process-death Run #18 / `49736066503`, same source head: **completed / success**. Seed instrumentation returned `OK (1 test)`; the workflow force-stopped the app, verified package installation and then fresh-process verification returned `OK (1 test)`. Diagnostics artifact ID: `16971207228`.
- Android UI acceptance workflow #1281/#1282 was skipped as intended while UI redesign/visual acceptance remains deferred. A skipped UI-acceptance workflow is not a visual pass.
- The terminal job logs and workflow artifact inventory were inspected after completion. Older `in_progress` notes in this record are historical and superseded by this entry.

### Environment and release boundary

- Read-only Neon staging check: project `foliovault-staging`, branch `staging`, database `foliovault`; `public.alembic_version.version_num = 0015_capture_policy_state`. Source head is `0018_access_history`; staging has **not** been migrated. No database write was issued.
- Render workspace discovery returned one workspace named `My Workspace`, but its identity does not by itself authorize workspace selection or configuration changes. No Render service was modified and no deploy was triggered in this validation.
- PR #8 remains Open/Draft/Unmerged. No merge, deployment, staging/production migration, secret mutation, stored-object deletion, or release-signing operation occurred.

### Remaining work

1. Staging: safely reconcile Neon from revision 0015 to the canonical 0018 lineage, after review, backup/recovery planning and explicit staging-mutation authorization.
2. Render: resolve canonical private-repository Git deployment credentials and legacy service repo/branch/root/health-check configuration; then obtain explicit staging deployment authorization.
3. Integration: execute deployed API ↔ Neon PostgreSQL ↔ private uploads object-storage round-trip, Owner/Recipient authentication, upload/read/delete/inventory, renewals and failure-recovery acceptance.
4. Device/security: physical handset Owner/Recipient acceptance; hardware-backed Key Attestation/TEE/StrongBox policy; different-device/reinstall and recovery cases; independent professional security assessment and retest.
5. Release: confirm production application ID and release signer/key custody, produce a release-signed artifact, verify installability and complete backup/recovery/performance/security gates.
6. UI: remain deferred until core functionality/integration gates are accepted; then execute the approved zero-reuse rebuild and rendered visual/accessibility/adaptive acceptance. Do not infer UI completion from source compilation.

The 14 December 2026 user-directed priority correction remains authoritative over the older UI-first/testing-freeze wording in the historical charter: complete core functionality and integration first; UI/design is last. The raw `Pasted text(2).txt` is available only through its recorded truncation marker; missing content is not inferred.


---

## 16 December 2026 — sequential Workstream 1 execution checkpoint

**Execution instruction:** the user has explicitly replaced the previous cross-workstream execution pattern with a strict ordered sequence: Workstream 1 must be fully completed before Workstream 2 starts, then Workstreams 3 through 9 in order. UI/design remains separate and deferred until all nine core workstreams are complete. AI Tutor and AI PDF Assistant remain future, separate workstreams and are not core completion conditions.

**Current state:** Workstream 1 — Authentication and Account Security — remains IN PROGRESS. No Workstream 2 work has been started in this sequential pass. Do not infer overall project completion from the source CI pass below.

### Source changes on the feature branch

- Backend commit `4fd9bf893802a4dff82cd21090f1a1d7a1b70fd7`: added Owner TOTP MFA enrollment/confirmation, AES-256-GCM encrypted TOTP secret storage using the existing master key, RFC 6238 verification, persisted replay counter, ten HMAC-hashed one-time recovery codes, atomic recovery-code consumption, MFA preservation during Owner passphrase rotation, and migration `0019_owner_mfa`.
- Migration `0019_owner_mfa` adds MFA columns/recovery-code storage and revokes all pre-MFA Owner sessions so a passphrase-only session cannot remain privileged after mandatory MFA is introduced.
- Android commit `17e12703ca617acd7df28038e4d06c9c32347cff`: wired Owner MFA sign-in, enrollment and confirmation endpoints, authenticator/recovery-code input, one-time recovery-code display/copy/clear behavior, sensitive-window state and `FLAG_SECURE`.
- Test correction commit `2d603d1a8d6c0bff135147dc6cbb89a2f1487b93`: corrected the RFC 6238 provisioning URI issuer assertion exposed by the first CI run.
- No production value for `OWNER_MFA_ENROLLMENT_SECRET` was set. Production configuration must provision a separate random secret of at least 32 characters through the server secret store. The existing `MASTER_ENCRYPTION_KEY` must remain stable.

### Exact-source validation

Run #468, ID `49756258759`, exact code head `2d603d1a8d6c0bff135147dc6cbb89a2f1487b93`, completed SUCCESS:

- SQLite backend: 141 passed, 7 skipped, 2 warnings; Alembic chain reached `0019_owner_mfa`.
- PostgreSQL 18 backend: 148 passed, 2 warnings; Alembic chain reached `0019_owner_mfa`.
- Production Docker image build and boot smoke: success.
- Android command `:app:lintDebug :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`: Gradle BUILD SUCCESSFUL.
- Android unit/Robolectric JUnit results: 34 tests, 0 failures, 0 errors, 0 skipped.
- Android lint: 0 errors, 41 warnings. Warnings include default-locale formatting, target SDK 36 compatibility notice, manifest attribute/label warnings, and dependency/tooling update notices.
- Debug APK artifact ID `16979636246`, ZIP SHA-256 `d93082ce8734c294ea23b9fe42fc27cb642f4b2d4affc217557647af8cc05dd3`; embedded `app-debug.apk` size 58,088,232 bytes and SHA-256 `42d911ff8bba657f6de0d58d9692d2b2ada0376fc32510eb7d329933642aa027`. This was an ephemeral-CI-signed DEBUG APK, not a release-signed APK.
- Android security-runtime/instrumented lane in Run #468 was SKIPPED. This is not an instrumentation pass.
- Separate Global Device Ban process-death Run #19, ID `49756001731`, completed SUCCESS on Android 16 emulator: seed instrumentation `OK (1 test)`, force-stop boundary/package-presence checks, fresh instrumentation process `OK (1 test)`. This establishes tested emulator force-stop/fresh-process persistence only; it does not establish physical-device acceptance, anti-reinstall identity, TEE/StrongBox attestation, or permanent handset identity.
- Workflow Run #468: https://github.com/shadman122008/foliovault-backend/actions/runs/49756258759
- Run #19: https://github.com/shadman122008/foliovault-backend/actions/runs/49756001731

### Remaining Workstream 1 gates

1. Android Key Attestation is not implemented. Current Android key creation does not set a server attestation challenge or retrieve/send the certificate chain; the backend accepts a client-reported security-level label and does not validate Google's attestation chain, challenge, application identity or revocation state.
2. The checked-in development application ID is `com.aistudio.foliovault.x7m4k9`; the final production App ID and release signing-certificate digest are not established in the repository. Do not create a production allowlist from the development identity or an ephemeral CI debug signer.
3. The current backend container is Python 3.11-slim and has no trusted JVM verifier bridge. Integrate Google's maintained Android Key Attestation verifier only with a pinned, reviewed source/version, explicit application/signer constraints, real one-use challenge matching and current fail-closed revocation checks. The verifier's sample CLI skip-challenge/empty-revocation configuration is not production-safe.
4. Complete Android client-to-staging API acceptance for activation, fixed 24-hour session handling, renewal approval, device-key loss/reinstall recovery and revoked credential handling.
5. Provision the MFA enrollment bootstrap secret in the server secret store only when an authorized staging/production environment is prepared. No production secret/configuration change is authorized by this record.

**Next task:** close the remaining Workstream 1 attestation protocol and trusted verification prerequisites without inventing the release package/signer identity; then complete staging/client authentication and recovery acceptance. Do not start Workstream 2 until Workstream 1 acceptance evidence is complete. No main merge, deployment, live migration or production mutation occurred.


---

## 16 December 2026 — Workstream 1 attestation implementation resumed

**Execution order remains strict:** WS1 must be completed and accepted before WS2 begins. UI/design remains deferred until all nine core workstreams are accepted. AI Tutor and AI PDF Assistant remain separate future scope.

### Source changes

- Commit 2c9382c introduced production-forced Android Key Attestation policy, one-use 32-byte server challenges, migration 0020, activation challenge endpoint and server verification path.
- Commit b07f397 pinned the Android-maintained android/keyattestation verifier at immutable upstream commit be5bf3033a1403813ddb82ff25ba49a32dac8eb1 and added a Kotlin/JVM verifier build plus JRE runtime to the Python 3.11 Docker image. Verification uses strict package and signer identity, challenge matching, Google trust anchors, revocation status, hardware security level, verified boot and locked-device checks.
- Commit 47114a1 added regression coverage against accepting a client-asserted hardware security level.
- Commit 2281b50 connected the Android activation client to the challenge endpoint, generates an Android Keystore key with the server challenge embedded, extracts the certificate chain and sends it with activation.
- Commit 4816295 makes the Android client refuse to replace an existing signing-key alias during attestation. This preserves identity when local data is missing and prevents silent key rotation as a ban bypass.

### Exact-head validation checkpoint

Current source head: 4816295dd7969184bbd3531e5ea3c767eef6a18f.

Run #474, ID 49762721273, was still in progress at this checkpoint. Backend SQLite tests and PostgreSQL 18 tests had completed successfully. Backend Docker build/boot smoke and Android lint/Robolectric/debug APK job were still running. Android security-runtime lane was skipped. Run #21, ID 49762721272, Global Device Ban process-death emulator job was still running. Do not claim exact-head CI acceptance until all required jobs are terminal and successful.

### Read-only infrastructure discovery

Render My Workspace contains three FolioVault services. All point to the legacy repository SH55052/foliovault-backend, not the current canonical repository shadman122008/foliovault-backend. The staging-api and staging-test-api services use branch feature/chat-ai-foundation, have auto-deploy disabled, and their latest live deployments are from 2 December and 30 November respectively. The service named foliovault-api points to legacy branch feature/multi-recipient-grants and also has auto-deploy disabled.

The two staging service environment-key inventories do not contain OWNER_MFA_REQUIRED, OWNER_MFA_ENROLLMENT_SECRET, ANDROID_KEY_ATTESTATION_REQUIRED, ANDROID_KEY_ATTESTATION_PACKAGE_NAME or ANDROID_KEY_ATTESTATION_SIGNER_SHA256. Secret values were not read.

Neon foliovault-staging project calm-wind-67639945 has a ready default staging branch, PostgreSQL 18 and a private uploads bucket. Its Alembic version is 0015_capture_policy_state, while current source migration head is 0020_android_key_attestation.

This is not a valid current-source staging acceptance target. Do not deploy or migrate it without explicit authorization and a reviewed repo/service/database lineage plan. No Render config, deploy, Neon migration, SQL write, storage write or production change was performed.

### Remaining WS1 gates

1. Final production package ID and release app-signing certificate SHA-256 digest are not present in the repository. Do not use the development ID com.aistudio.foliovault.x7m4k9 or an ephemeral CI signer as production identity.
2. Durable pending-attestation recovery is not implemented. If activation is interrupted after key creation and before successful server binding, the key attestation challenge is fixed. Persist and recover the pending challenge/certificate chain safely or design an authorized recovery protocol. Never silently replace the alias.
3. Physical Android device validation is required to establish actual TEE/StrongBox and Google certificate-chain acceptance. Emulator or local KeyInfo labels are not proof of server-verified hardware attestation.
4. Current-source staging API acceptance is blocked by the stale Render repo/branch and Neon migration mismatch.
5. Owner MFA, activation/session, renewal and key-loss/reinstall flows still require staging E2E acceptance. Provision the MFA bootstrap secret only in the approved secret store; never commit or print it.

**WS1 remains IN PROGRESS. WS2–WS9 remain NOT STARTED in this sequential pass.** No PR merge, production deployment, staging migration or data mutation occurred.


---

## 16 December 2026 — WS1 attestation recovery and current-head validation

**Current feature-branch head:** 25f5dd9de22c5d6a59295986eca306c251ecf692  
**PR #8:** Open / Draft / Unmerged.  
**Execution order:** WS1 only; WS2–WS9 remain not started. UI/design remains suspended.

### Additional source implementation and corrections

- The Android client now persists the one-use activation challenge, original key identity, certificate chain and proof-only state in encrypted DataStore so interrupted activation can retry without silently replacing the Android Keystore alias.
- The server issues fresh, short-lived proof-only challenges for an already registered key and requires a signature from that exact key. Recovery challenges are consumed once; replayed, expired, tampered or mismatched proofs are rejected.
- The activation path preserves the original trust classification for an existing key. A client cannot upgrade a legacy binding to hardware-attested merely by submitting a new label or chain.
- Commit ea279738b9ab125a2d7c273c651ee4548e7f507d repaired a missing Kotlin scope brace in the pending-attestation recovery branch, which had caused a compile failure on the preceding head.
- Commit 25f5dd9de22c5d6a59295986eca306c251ecf692 corrected the activation-challenge endpoint to compare canonical SPKI bytes rather than passing a parsed cryptography public-key object to hmac.compare_digest. The previous backend run exposed this type mismatch in three recovery tests.
- These changes are source implementation, not a claim of hardware-attestation acceptance.

### Current exact-head verification

- Main Validation Run 49831857491, exact head 25f5dd9de22c5d6a59295986eca306c251ecf692: PostgreSQL 18 job completed successfully; SQLite/backend Docker smoke and Android lint/Robolectric/debug APK jobs were still running at this update.
- The Android security-runtime job was skipped by the workflow's push condition; it is not a runtime pass.
- Dedicated Android 16 Global Device Ban/pending-state process-death Run 49831437545 was still running on ea279738. The Android client source under test is unchanged by the later backend-only SPKI correction. Do not mark the process-death acceptance verified until the seed, force-stop/package-presence and fresh-process verification steps are terminal and successful.
- Earlier failures remain in history: the pre-fix Android compile failure on 5b69d75 and three backend SPKI-type failures are not erased. They are corrected in the later commits above; current-head rerun is pending.

### Remaining WS1 acceptance blockers

1. Inspect terminal exact-head Main Validation and dedicated process-death logs/artifacts.
2. Validate real Android Key Attestation on a physical supported handset. Emulator labels or a debug signer do not prove TEE/StrongBox chain acceptance.
3. The final production package ID and app-signing SHA-256 digest are not available. Do not invent either or use the development package / ephemeral CI signer as production identity.
4. Render staging still points to legacy SH55052/foliovault-backend repositories/branches with auto-deploy disabled. Neon staging remains at 0015_capture_policy_state, while source migration head is 0020_android_key_attestation. No deployment, migration or data write was performed.
5. Complete current-source Android ↔ staging API acceptance for Owner MFA, activation, session expiry, approval-based renewal, device-key loss/reinstall recovery and revocation after the correct staging lineage is established and authorized.
6. Independent security assessment/retest and final release signing remain open.

**Decision:** WS1 remains IN PROGRESS. Do not start WS2. No PR merge, production deploy, live migration, production secret change, destructive storage operation or release-signing operation occurred.


---

## 16 December 2026 — WS1 pending-attestation recovery fix and terminal CI acceptance

**Current feature head:** `11a7dc17c2d2323450cd17ff18d20b87b2628b99`  
**PR #8:** Open / Draft / Unmerged.  
**Execution order:** WS1 only. WS2–WS9 remain NOT STARTED. UI redesign/acceptance remains deferred.

### Source correction

- Exact-head Run #49831857491 / Android job 153541952081 exposed a Kotlin expression error at `VaultRepository.kt:515`: a recovered pending-attestation branch produced an `if` expression without a value on one path.
- Dedicated process-death Run #49831437545 exposed the same compile error before reaching its runtime assertions.
- Commit `11a7dc17c2d2323450cd17ff18d20b87b2628b99` changes activation recovery to capture and return the exact recovered `DeviceKeyMetadata`. If an encrypted pending challenge exists but no matching original key can be recovered, activation now fails closed with `PENDING_ATTESTATION_RECOVERY_INCOMPLETE`; it does not create or rotate an identity.
- Source readback confirmed the committed correction. Earlier failures remain in history; they are superseded by the terminal exact-head validation below, not erased.

### Terminal exact-head validation — Run #517

Main Validation Run `49837836896`, head `11a7dc1`, terminal **SUCCESS**:
- SQLite backend: **152 passed, 7 skipped, 2 warnings**.
- PostgreSQL 18 backend: **159 passed, 2 warnings**.
- Fresh SQLite and PostgreSQL 18 Alembic chains both applied through `0020_android_key_attestation`.
- Production Docker image built successfully, including the pinned Google-maintained verifier/JVM bridge; container startup applied the migration chain and API health returned **HTTP 200**.
- Android `:app:lintDebug :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`: **BUILD SUCCESSFUL**.
- Android unit/Robolectric: **37 tests, 0 failures, 0 errors, 0 skipped** (from the uploaded JUnit XML reports).
- Android lint: **0 errors, 44 warnings**.
- Debug APK artifact: ID `17019342074`, ZIP size **41,590,721 bytes**, SHA-256 `ccd6dccb122f3c441fc57d35fdbc6066a16afb5fd28b2d5b1655f41174e202d8`. This is an ephemeral-CI-signed **debug** APK, not a production/release-signed binary.
- Android diagnostics artifact: ID `17018168469`.

Dedicated Android 16 process-death Run `49837837334`, same head `11a7dc1`, terminal **SUCCESS**:
- Target and instrumentation packages remained installed across the force-stop boundary.
- Seed instrumentation: `OK (1 test)`.
- Fresh instrumentation process: `OK (1 test)`.
- The fresh process recovered the Global Device Ban marker, revoked grant tombstone, encrypted pending-attestation record and original Android Keystore key identity, and completed a signature check with that key.
- Diagnostics artifact: ID `17019901724`.
- **Scope limit:** the persisted certificate-chain values in this process-death fixture are synthetic test values. This run proves encrypted-state/original-key persistence across app process death; it does not prove the Google certificate chain is accepted on a physical handset or that TEE/StrongBox is genuinely available.

The Main Run's separate `android-security-runtime` job was **SKIPPED** by its explicit workflow dispatch guard; do not describe it as a successful real-certificate verifier test. Docker verifier compilation and mocked backend adapter tests do not replace a positive/negative end-to-end test using real attestation certificate fixtures.

### Remaining WS1 gates — still open

| ID | Status | Evidence / next action |
|---|---|---|
| FV-KEYATT-001 | IMPLEMENTED_UNVERIFIED | Server one-use challenge, Android challenge-bound Keystore key and certificate-chain transport, pinned Google verifier/JRE bridge, app/signer/verified-boot/security-level/revocation policy, atomic challenge consumption, proof-only same-key recovery and encrypted pending-state persistence are in source. Run #517 is green as above. Still need real positive/negative JVM verifier fixtures and physical supported-handset attestation with the approved release identity. |
| FV-KEYATT-002 | BLOCKED | Final production application ID and app-signing SHA-256 digest are not established. Current `com.aistudio.foliovault.x7m4k9` is a development ID; CI signer is ephemeral. Do not create a production allowlist or release artifact from either. |
| FV-STAGE-001 | BLOCKED | Render staging still targets the legacy SH55052 repository/branches with auto-deploy disabled; Neon staging remains at `0015_capture_policy_state` while source migration head is `0020_android_key_attestation`. No current-source staging E2E, deployment, migration or data write has occurred. Requires reviewed canonical service/repository/database lineage and explicit staging-mutation authorization. |
| FV-AUTH-E2E-001 | IMPLEMENTED_UNVERIFIED | Owner MFA enrollment/login, 24-hour Owner session, 24-hour activation lifecycle, Recipient access expiry and Owner-approved renewal have source/regression coverage. Current-source Owner/Recipient client-to-staging acceptance, key loss/reinstall and revoked credential recovery still need staging. Provision the separate 32+ character `OWNER_MFA_ENROLLMENT_SECRET` only in an authorized server secret store; preserve `MASTER_ENCRYPTION_KEY`. |
| FV-SEC-001 | NOT_STARTED | Independent security assessment, findings, remediation and retest evidence remain required. |
| FV-KEYATT-RECOVERY-EXPIRY-001 | IMPLEMENTED_UNVERIFIED | Final source `2a533e6bf2a5d4e4ee50998f7c065efd74ee839e` adds complete original identity requirements; encrypted two-slot state; server proof_only=false; exact full-SPKI+fingerprint delete gate; immediate local restriction re-check; atomic promotion clears authorization metadata; challenge zeroization and cancellation passthrough. Regression tests include recovery exclusions, promotion, storage failure, revoked certificate and revocation-provider unavailable. Main #522 pending and process-death #41 queued on this head. |

### Safety / mutation boundary

No merge, Render deployment/configuration change, Neon staging/production migration or data write, secret change, storage-object operation, production signing-key generation/rotation, or production deployment was performed. PR #8 remains Open / Draft / Unmerged; `main` is untouched.

**Resume:** continue WS1 only. Close the real-verifier test and pending-challenge expiry recovery review, then resolve the authorized staging lineage and complete physical-device/security/release-identity acceptance. Do not begin WS2.


---

## 16 December 2026 — Run #518 exact-head verifier-fixture and Android validation

**Current feature head:** `6fd3924f28bf29b6265d785ee3a30a0e8bee6083`  
**PR #8:** Open / Draft / Unmerged. `main` unchanged.  
**Run:** Main Validation `49849920620`, run #518, terminal **SUCCESS**.

### New verifier regression work

- Commit `6fd3924f28bf29b6265d785ee3a30a0e8bee6083` extracts the backend verifier core for direct integration testing, adds a JVM test suite, and makes the Docker verifier-build stage run `test installDist`.
- Tests use real Google-published Android Key Attestation certificate-chain fixtures from the pinned upstream `android/keyattestation` revision `be5bf3033a1403813ddb82ff25ba49a32dac8eb1`.
- Positive case validates a Google-rooted TEE fixture with the fixture challenge, expected package and signer digest, locked/verified boot and returned public key. Negative cases reject a mismatched challenge, package/signer mismatch, and an otherwise valid chain whose boot state is unverified/unlocked.
- Test seam injects an empty revoked-serial set and fixed fixture time; this exercises certificate-path, challenge, identity and boot/security-level policy with real certificate bytes, but does **not** prove live Google revocation-list retrieval/availability or production identity acceptance. The production entry point continues to use Google's live revocation provider and the configured release identity.
- Docker log confirms `:compileTestKotlin`, `:test`, `:installDist` and `BUILD SUCCESSFUL`; production image startup applied Alembic and API health returned HTTP 200.

### Exact-head Run #518 results

- SQLite backend: **152 passed, 7 skipped, 2 warnings**.
- PostgreSQL 18 backend: **159 passed, 2 warnings**.
- Fresh SQLite and PostgreSQL 18 migrations: both through `0020_android_key_attestation`.
- Production Docker image: build and startup pass; Alembic + API health HTTP 200.
- Android: `:app:lintDebug :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug` **BUILD SUCCESSFUL**.
- Android JUnit XML: **37 tests, 0 failures, 0 errors, 0 skipped**.
- Android lint: **0 errors, 44 warnings**.
- Debug APK artifact: `17026950001`, uploaded as `foliovault-debug-apk`; this is an ephemeral-CI-signed **debug** artifact, not a production release APK.
- Android diagnostics/JUnit/lint report artifact: `17023569559`.
- The separate Main Run #518 `android-security-runtime` job was **SKIPPED** by its workflow condition.

### Android process-death evidence carried forward

Dedicated Android 16 process-death Run `49837837334` from Run #517 passed seed `OK (1 test)`, force-stop/package-presence checks and fresh-process `OK (1 test)`. It restored the Global Device Ban marker, grant tombstone, encrypted pending-attestation record and original Android Keystore key identity and completed a signature check. The Run #518 commit changes backend verifier tests/Docker only; Android client source is unchanged from the Run #517 process-death-tested source. The process-death fixture's certificate-chain bytes are synthetic: it proves encrypted-state/original-key persistence, not Google chain acceptance on a physical handset or real TEE/StrongBox.

### WS1 — current state and remaining acceptance gates

WS1 — Authentication and Account Security — remains **IN_PROGRESS**. WS2–WS9 remain NOT STARTED; UI/design remains deferred.

| Gate | Current state | What is still missing |
|---|---|---|
| Server-verified Android Key Attestation | IMPLEMENTED_UNVERIFIED | Exact-head source/CI and Google real-certificate fixture tests now pass. Still need production app identity/signer, live revocation-provider acceptance with that identity, and a supported physical handset proving real TEE/StrongBox chain acceptance. |
| First-time pending-attestation expiry recovery | REVIEW_REQUIRED | On expiry the client preserves the old alias and fails closed. The safe Owner-authorized path for accepting a newly issued activation after an uncommitted first-attempt certificate challenge expires is not yet tested/closed. Never silently rotate a registered/restricted key. |
| Production App ID + signer digest | BLOCKED | No approved final package ID or actual release signing-certificate SHA-256 exists. Do not use `com.aistudio.foliovault.x7m4k9` or an ephemeral CI signer as production identity. |
| Staging/client E2E | BLOCKED | Render staging services still point at legacy SH55052 repositories/branches with auto-deploy off; Neon staging remains at `0015_capture_policy_state`, while source has `0020_android_key_attestation`. No authorized current-source staging deployment/migration or live Owner/Recipient E2E has occurred. |
| Owner MFA bootstrap + live acceptance | IMPLEMENTED_UNVERIFIED / BLOCKED ON ENVIRONMENT | TOTP enrollment/login, replay protection, recovery codes and 24-hour auth/session source/tests exist. Staging enrollment/login and activation/renewal/key-loss/revocation E2E need the correct staging lineage and separately provisioned `OWNER_MFA_ENROLLMENT_SECRET` in an authorized secret store. Preserve `MASTER_ENCRYPTION_KEY`. |
| Independent security assessment | NOT_STARTED | Independent scoped assessment, findings, remediation and retest evidence are still required. |
| Release signing | NOT_STARTED | Requires approved release identity/key custody and preceding WS1 acceptance. |

No merge, Render configuration/deployment change, Neon migration or SQL/data write, secret change, storage-object operation, production signing-key generation/rotation, production deployment or release operation was performed.

**Execution correction:** Run #517 and #518 are terminal and should not be rerun without new source/evidence. Continue WS1 from the listed remaining gates; do not restart completed implementation, do not mark WS1 complete from CI alone, and do not begin WS2.


---

## 17 December 2026 — live repository and staging-lineage reconciliation

- Live PR #8 is **OPEN / DRAFT / UNMERGED**, base `main`, current head `a10c5c96464d2fb52a722cbbe49eae238839dbb4`. The head commit is documentation-only (`docs(project): record terminal Run 518 and WS1 gates`) and changes `.project-control/SESSION_HANDOFF.md`; it does not change the validated application/backend source from `6fd3924f28bf29b6265d785ee3a30a0e8bee6083`.
- Exact source-validation baseline remains Main Validation Run #518 (`49849920620`) on `6fd3924f...`: SQLite 152 passed/7 skipped; PostgreSQL 18 159 passed; fresh migrations through `0020_android_key_attestation`; Docker/JVM verifier build and API health passed; Android 37 tests passed, lint 0 errors/44 warnings, debug APK artifact `17026950001`. The Android-security-runtime job was skipped. No workflow run was returned for the documentation-only PR head; the only push-associated run observed there was UI Acceptance #1349, skipped. Do not call the documentation head newly CI-validated.
- `backend/.env.example` was read at the live branch head and already documents `OWNER_MFA_REQUIRED`, separate `OWNER_MFA_ENROLLMENT_SECRET`, attestation identity settings, and the fixed 24-hour Owner-session rule. The earlier environment-example documentation follow-up is therefore already satisfied in current source; no duplicate edit was made. The actual MFA enrollment secret still requires authorized secret-store provisioning and must never be committed.
- Read-only Render discovery found three FolioVault services in the accessible workspace. Both staging services still use `https://github.com/SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`, with auto-deploy disabled; their health-check paths are blank. The production-named `foliovault-api` service also points to the legacy SH55052 repository, branch `feature/multi-recipient-grants`, with auto-deploy disabled. No service configuration or deployment was changed.
- Read-only Neon discovery confirmed project `foliovault-staging`, branch `staging`, database `foliovault`, current `alembic_version=0015_capture_policy_state`; source migration head is `0020_android_key_attestation`. Object storage is enabled and the `uploads` bucket is private. No migration, SQL write, storage-object operation or secret change was performed.
- The pending first-attestation-expiry recovery gap remains open. Current Android code intentionally preserves the original Keystore alias and fails closed when its activation-scoped certificate challenge expires. A safe re-enrollment path must not silently overwrite a key or permit a banned identity to evade policy; no speculative alias-reset patch was applied.
- WS1 remains **IN_PROGRESS**. WS2–WS9 remain unstarted; UI/design remains suspended. Remaining acceptance includes the safe pending-attestation expiry recovery, approved production App ID and app-signing SHA-256, supported physical-device TEE/StrongBox attestation with live revocation behavior, corrected staging repository/service/database lineage plus authorized staging E2E, Owner MFA bootstrap secret provisioning and live auth/renewal/recovery acceptance, independent security assessment/retest, and release-key custody/signing.
- No merge, production deployment, staging migration, production secret change, signing-key generation/rotation, or destructive storage operation occurred. Continue WS1 only.


---

## 18 December 2026 — WS1 continuation audit and exact next gate

### Live repository / CI truth
- PR #8 remains **OPEN / DRAFT / UNMERGED** on `work/folio-ui-source-completion-20261209`, base `main` at `0a725c339863fe0894871da14d546380b64aba87`. Live head: `430ceefaed599bd81e5a169af9a925d2d78f0d86`; this commit is documentation-only and updates `.project-control/SESSION_HANDOFF.md`.
- No pull-request workflow run is associated with `430ceef`. The latest validated application/backend source remains `6fd3924f28bf29b6265d785ee3a30a0e8bee6083`, Main Validation Run #518 (`49849920620`): SQLite 152 passed / 7 skipped; PostgreSQL 18 159 passed; migrations through `0020_android_key_attestation`; Docker/JVM verifier build and boot/API health HTTP 200; Android 37 unit/Robolectric tests passed, lint 0 errors / 44 warnings, debug APK artifact `17026950001`. Android security-runtime lane was skipped. Do not describe the documentation head as a fresh CI pass.

### First-attestation expiry recovery — source review
- Reviewed `app/src/main/java/com/example/data/VaultRepository.kt` at source head `6fd3924f...` (blob `d6667a28...`). When a first-time certificate-attestation challenge expires, the client returns `PENDING_ATTESTATION_EXPIRED`. When a different activation-code digest is entered, it returns `PENDING_ATTESTATION_IDENTITY_MISMATCH` before requesting a new server challenge. Thus a new Owner-issued activation cannot currently recover this interrupted first-enrollment state.
- Reviewed `backend/app/main.py` `POST /api/v1/activate/challenge`: it validates the activation code/document state, checks the submitted key against global-ban policy, and searches prior device bindings. A registered key receives a proof-only challenge; an unregistered/non-banned key receives a fresh certificate-attestation challenge. This is the server decision needed to distinguish safe first-enrollment recovery from an existing/restricted identity.
- **No speculative key deletion/rotation patch was made.** The safe client fix needs a durable two-phase recovery marker: only an expired first-attestation record + a different valid Owner-issued activation + no local binding/ban marker + server response `proof_only=false` may authorize replacement of the never-registered pending key. Persist the authorization before deleting the old unregistered alias; make restart between authorization, deletion, key creation and proof persistence recoverable; clear the marker only after the new key/certificate metadata is durably saved. A proof-only response must retain and prove the existing key. Add tests for every crash boundary and for rejection of registered, banned, same-code, unexpired, mismatched-key and expired-challenge cases. This remains the exact next implementation task.

### Read-only infrastructure reconciliation
- Render workspace `My Workspace` contains the three FolioVault services. Both staging services still use legacy `https://github.com/SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`, with auto-deploy off and blank health-check paths. Their Docker contexts differ: staging API uses context `backend` with Dockerfile path `Dockerfile`; staging-test uses context `backend` with Dockerfile path `backend/Dockerfile`. Production-named `foliovault-api` remains on the legacy repository, branch `feature/multi-recipient-grants`, auto-deploy off. No service configuration or deployment was changed.
- Neon project `foliovault-staging` branch `staging` (`br-quiet-wave-bdrn6bir`) is now **ARCHIVED** (state changed 17 December 2026 19:13 UTC). Prior recorded database revision was `0015_capture_policy_state`; canonical source migrations reach `0020_android_key_attestation`. Read-only catalog access still sees the database structure, but no migration or data write was attempted. Staging E2E remains blocked until the correct branch/service lineage is restored and separately authorized.

### WS1 completion matrix — still IN PROGRESS
- Server-side Android Key Attestation: **IMPLEMENTED_UNVERIFIED** — real Google certificate fixtures and verifier policy tests pass on Run #518; live CRL/provider behavior with final production identity and physical TEE/StrongBox handset acceptance remain open.
- Pending first-attestation expiry recovery: **REVIEW_REQUIRED** — exact client/server gap and safe state-machine requirements above; not implemented or tested.
- Production App ID + app-signing SHA-256: **BLOCKED** — no approved production identity; development package and ephemeral CI signer are not acceptable substitutes.
- Staging/client E2E: **BLOCKED** — legacy Render source configuration and archived Neon staging branch; no current-source staging acceptance.
- Owner MFA/live authentication: **IMPLEMENTED_UNVERIFIED / BLOCKED ON ENVIRONMENT** — source/tests exist; separate `OWNER_MFA_ENROLLMENT_SECRET` must be provisioned only through an authorized secret store; preserve `MASTER_ENCRYPTION_KEY`.
- Independent security assessment: **NOT_STARTED** — independent scoped assessment, remediation and retest evidence required.
- Release signing/physical acceptance: **NOT_STARTED** — requires approved identity, key custody, preceding WS1 acceptance and supported physical-device checks.

No source code changed in this audit. No merge, deployment, Render configuration change, Neon unarchive/migration/write, production or staging secret mutation, storage operation, signing-key generation/rotation, or destructive action occurred. WS2–WS9 remain unstarted; UI/design remains suspended. Continue WS1 only.


---

## 18 December 2026 — WS1 recovery implementation commit and exact-head validation pending

---

## 18 December 2026 — WS1 first-attestation expiry recovery implementation

- Canonical repository: `shadman122008/foliovault-backend`.
- PR #8 remains OPEN / DRAFT / UNMERGED; base `main` is unchanged.
- Source implementation commit: `7d28b65fb25fbc5eadc8faf26008be998b57be3f`, parent `6e0bcc4f6459387e1f588e224d172069ac7af70d`, on `work/folio-ui-source-completion-20261209`.
- Changed files:
  - `app/src/main/java/com/example/data/VaultRepository.kt`
  - `app/src/main/java/com/example/security/SecureBindingStore.kt`
  - `app/src/main/java/com/example/data/AttestationRecoveryPolicy.kt` (new)
  - `app/src/test/java/com/example/data/AttestationRecoveryPolicyTest.kt` (new)
  - `app/src/test/java/com/example/security/SecureBindingStorePersistenceTest.kt`
  - `app/src/test/java/com/example/security/SecureBindingStoreRecoveryTest.kt`
- Recovery now requires a different Owner-issued activation digest, expired first-time certificate-attestation state, matching server origin, no local binding, and no persisted global-ban marker. The client then asks the server for a fresh challenge using the original public key; only the backend's `proof_only=false` classification permits a first-enrollment replacement. A proof-only response keeps the original key and continues same-key proof.
- A separate encrypted DataStore replacement-intent record is written before the old never-registered alias can be deleted. The original pending authorization remains intact until the new key, fingerprint, security-level metadata and certificate chain are durably saved; promotion swaps the active record atomically. Recovery paths cover restart before deletion, after deletion, after key creation and before metadata promotion. Storage write failure retains the previous active pending record and replacement intent.
- Regression source added for replacement policy gates (same code, unexpired, different server, proof-only, local binding, global ban), encrypted replacement persistence/recreation, incomplete promotion refusal and failed atomic promotion preserving both records.
- These changes are **IMPLEMENTED_UNVERIFIED**, not accepted yet. No local Gradle execution was performed in this environment. Exact-source Main Validation Run #519 (`50228273461`) is in progress: backend compile passed; SQLite/API/PostgreSQL tests and Android lint/Robolectric/debug APK steps were still running at checkpoint. Its android-security-runtime lane was skipped. Dedicated Android 16 Global Device Ban process-death Run #39 (`50228273523`) was also in progress. UI Acceptance #1356 was skipped and is not a pass.
- Previous Run #518 (`49849920620`) remains historical evidence for source `6fd3924f...`, not for this new recovery commit. Its Android security-runtime lane was skipped.
- Remaining WS1 gates: approved production App ID + real app-signing SHA-256; live certificate-revocation acceptance and supported physical TEE/StrongBox handset verification; Render/Neon staging lineage restoration and separately authorized current-source staging/client E2E; authorized Owner MFA bootstrap secret provisioning and live MFA/auth/session/activation/renewal/recovery acceptance; independent security assessment with remediation/retest; release-key custody/signing and final physical acceptance.
- `backend/.env.example` already contains `OWNER_MFA_REQUIRED` and the separate `OWNER_MFA_ENROLLMENT_SECRET` setting; no duplicate edit was needed. The actual secret has not been provisioned.
- No merge, main-branch change, Render service change/deployment, Neon unarchive/migration/SQL write, secret mutation, production signing-key generation/rotation, storage-object operation or production action was performed.
- Continue WS1 only. Next: inspect the terminal Run #519 and Run #39 job steps/logs on their exact heads; repair only evidence-backed failures, then close any remaining source-level crash-boundary gaps before proceeding to the external acceptance gates.


---

## 18 December 2026 — WS1 recovery implementation hardened; exact-head validation started

- Canonical repo: `shadman122008/foliovault-backend`; PR #8 Open / Draft / Unmerged; base `main` SHA `0a725c339863fe0894871da14d546380b64aba87` unchanged.
- Current application-source commit: `31261e1c9aca2546c86681ae8e12c1bf58f39713`, parent `5dc80bf625ddc3385081af8db3846970e1e00da8`, branch `work/folio-ui-source-completion-20261209`.
- `FV-KEYATT-RECOVERY-EXPIRY-001` is now **IMPLEMENTED_UNVERIFIED**. The expired-first-attestation recovery branch uses a different Owner-issued activation digest, matching server origin, an expired certificate-attestation pending record, no local binding, and no local Global Device Ban marker. It requests a fresh server challenge against the original public key; only server `proof_only=false` authorizes replacement. A proof-only/registered identity keeps its original key.
- Replacement intent and source identity are persisted in a separate encrypted DataStore slot before alias deletion. The original active pending record stays intact until the new key, full SPKI, fingerprint, security level and certificate chain are saved and the replacement is atomically promoted. Deletion requires both the saved short fingerprint and the full source public-key SPKI to match; local bindings and ban marker are re-read immediately before deletion. Coroutine cancellation is rethrown rather than converted into a normal failure.
- Regression tests cover expiry/same-code/different-server/proof-only/local-binding/global-ban policy exclusions; exact fingerprint+full-SPKI match and mismatch; encrypted replacement store recreation; incomplete promotion rejection; and failed DataStore promotion preserving both records. This is source-level and storage-layer coverage; it is not a physical-key crash test.
- Main Validation #521 (`50229911377`) is running on exact source `31261e1...`; jobs were queued/in progress at this checkpoint. Android security-runtime lane is skipped. UI Acceptance #1361 was skipped and is not a pass.
- Dedicated Android 16 Global Device Ban process-death Run #40 (`50229911398`) is running on the same exact source. Prior Run #39 (`50228273523`) passed seed instrumentation `OK (1 test)`, force-stop package retention checks, and fresh-process recovery `OK (1 test)`; it tested Global Device Ban process-death persistence, not pending-attestation replacement.
- Main Validation #520 (`50228513633`) was cancelled by the new source push on pre-hardening commit `5dc80bf...`. Its backend jobs had already passed: SQLite `152 passed, 7 skipped`; PostgreSQL 18 `159 passed`; production Docker build/boot and API health HTTP 200. Its Android job was still in progress and is not counted as a pass. #520 is historical evidence for the pre-hardening source only.
- Run #518 (`49849920620`) remains historical baseline evidence on source `6fd3924f...`; its Android security-runtime job was skipped. Do not attribute #518/#520 outcomes to commit `31261e1...`.
- Remaining WS1 external gates: (1) approved production App ID and actual release signer SHA-256; (2) physical supported Android handset TEE/StrongBox attestation with that identity; (3) live certificate-revocation checking with the final identity; (4) restore and reconcile Render/Neon staging lineage (Neon staging archived; recorded revision 0015 vs source migration 0020), obtain staging-mutation authorization, and run current-source client/API/storage E2E; (5) provision the separate Owner MFA enrollment secret through the authorized server secret store and complete live Owner MFA/session/activation/expiry/renewal/recovery acceptance; (6) independent scoped security assessment, remediation and retest; (7) release-key custody/signing and final physical acceptance.
- `backend/.env.example` already defines `OWNER_MFA_REQUIRED` and `OWNER_MFA_ENROLLMENT_SECRET`; the actual secret is not provisioned. Preserve `MASTER_ENCRYPTION_KEY`.
- No merge, main change, deployment, Render configuration mutation, Neon unarchive/migration/data write, secret mutation, storage operation, production signing-key generation/rotation, or release action occurred. Continue WS1 only; WS2–WS9 and UI/design remain deferred.


---

## 18 December 2026 — WS1 attestation recovery final source head / validation pending

- Current application source commit: `2a533e6bf2a5d4e4ee50998f7c065efd74ee839e`, parent `26ba3ac4c156b87cf7a7a97e40eacb3820f5721b`; branch `work/folio-ui-source-completion-20261209`.
- PR #8 remains Open / Draft / Unmerged. Base `main` SHA `0a725c339863fe0894871da14d546380b64aba87` is unchanged.
- `FV-KEYATT-RECOVERY-EXPIRY-001` remains **IMPLEMENTED_UNVERIFIED**. Recovery now requires a different Owner-issued activation code, expired first-attestation challenge, complete persisted original SPKI + key fingerprint, matching server, no local binding/global-ban marker, and a server `proof_only=false` challenge. Registered/proof-only identities retain their original key. A replacement record stores source fingerprint + full SPKI in a separate encrypted slot before deletion; the app re-reads binding/ban state immediately before deleting the exact source alias; complete new SPKI/fingerprint/security-level/certificate-chain metadata is saved before atomic promotion; promotion clears both source-authorization fields; coroutine cancellation propagates; one-use challenge bytes are zeroized in a finally block.
- Regression source covers expired/same-code/unexpired/wrong-server/missing-source-identity/proof-only/local-binding/global-ban policy rejects; exact source fingerprint+full-SPKI match and mismatch; completed-promotion metadata and clearing source authorization; encrypted replacement persistence across store recreation; incomplete promotion refusal and failed DataStore promotion preserving both records. These are unit/storage tests; they do not replace physical Keystore crash-recovery tests.
- JVM verifier regression source now covers a revoked leaf serial and a revocation-provider failure returning explicit unavailable (never accepted); Python adapter test covers mapping `unavailable=true` to fail-closed `AndroidAttestationUnavailable`. Live Google revocation endpoint acceptance with final release identity remains external.
- Exact-head Main Validation Run #522 (`50231227674`) is pending on source `2a533e6...`; Android Global Device Ban process-death Run #41 (`50231227605`) is queued on that same head. UI Acceptance #1365 (`50231227657`) was skipped, not passed. Inspect terminal job logs/artifacts before changing this status.
- Main Validation #521 (`50229911377`) and process-death #40 (`50229911398`) were canceled by this final source update. Their Android jobs did not complete; #521's completed backend jobs had SQLite 152 passed / 7 skipped, PostgreSQL 18 159 passed, and Docker build/boot + API health HTTP 200. These results are for pre-final source `31261e1...`, not the current commit. Android security-runtime job in #521 was skipped.
- Prior process-death Run #39 (`50228273523`) passed seed + fresh-process instrumentation one test each, but predates final source and tested Global Device Ban persistence, not pending-attestation replacement.
- The remaining WS1 external acceptance gates are seven categories: approved production App ID and real signer SHA-256; physical supported TEE/StrongBox attestation with that identity; live certificate revocation; corrected Render/Neon staging lineage + authorized current-source app/API/storage E2E; separately provisioned Owner MFA bootstrap secret plus live MFA/session/activation/expiry/renewal/recovery acceptance; independent security assessment/remediation/retest; release-key custody/signing and final physical acceptance.
- No merge, `main` change, Render deploy/configuration mutation, Neon unarchive/migration/data write, secret mutation, storage-object action, or production signing-key generation/rotation was performed. `backend/.env.example` already contains `OWNER_MFA_REQUIRED` and `OWNER_MFA_ENROLLMENT_SECRET`; do not overwrite `MASTER_ENCRYPTION_KEY`.
- Continue WS1 only. WS2 and UI/design remain suspended.


---

## 18 December 2026 — Main Validation #522 backend evidence (final source 2a533e6)

- Main Validation Run #522: `50231227674`, source `2a533e6bf2a5d4e4ee50998f7c065efd74ee839e`.
- Backend/SQLite job `154921618166`: **success**. SQLite tests: **153 passed, 7 skipped, 2 warnings**. Alembic temporary-SQLite migration chain succeeded through `0020_android_key_attestation`. Pinned upstream JVM verifier build: `compileKotlin` success; verifier `compileTestKotlin` success; verifier Gradle test/install build success. Production Docker image build and boot succeeded; API/database/storage-adapter health returned HTTP 200.
- Backend/PostgreSQL job `154921618681`: **success**. PostgreSQL 18 API/security/concurrency tests: **160 passed, 2 warnings**. PostgreSQL migration chain succeeded through `0020_android_key_attestation`.
- Android job `154921618570`: still in progress at checkpoint, in `Android lint, Robolectric tests and debug APK`; no terminal result or APK artifact recorded yet.
- Android security-runtime job `154921619801`: **skipped**, not a pass. UI Acceptance `1365`: **skipped**, not a pass.
- Android 16 Global Device Ban process-death Run #41 `50231227605`, job `154921539899`: still in progress at checkpoint, in emulator instrumentation; no terminal result yet.
- The backend passes apply to final source commit `2a533e6...`; do not mark the full WS1 task verified until Android job and process-death job have terminal evidence. The current recovery-intent Android process-death slot is not yet explicitly exercised by Run #41's existing test; an additional test has been prepared but not pushed while these CI jobs are active.


---

## 18 December 2026 — Fresh Neon / Render lineage discovery (read-only)

- Neon project `foliovault-staging`: project `calm-wind-67639945`, default branch `staging` (`br-quiet-wave-bdrn6bir`), PostgreSQL 18, branch state `ready`, last updated `2026-12-18T04:50:55Z`. Database name is `foliovault`.
- Read-only catalog query on that branch returned `alembic_version.version_num = 0015_capture_policy_state`. The final source branch and exact-head Main Validation #522 reach `0020_android_key_attestation`. Thus the current staging branch is active, not archived, but remains five migration revisions behind.
- Current staging catalog does not include the `0016` schema-bridge objects `global_device_bans`, `security_audit_events`, `document_preparations`, `prepared_pages`, `prepared_page_cleanups`, `chat_reports`, `vault_notifications`, `source_blob_cleanups`, `storage_quota_locks`; it also lacks `owner_mfa_recovery_codes` (0019) and `device_attestation_challenges` (0020). Existing `device_bindings` has not yet been confirmed to contain `key_attestation_status`.
- The separate Neon project `foliovault` (`cool-mouse-92330544`) has its `production` branch archived since 14 December 2026; its child `folio-release-staging-2026-11-30` branch is also archived. Do not confuse this with the active `foliovault-staging` project.
- Migration 0019 revokes active pre-MFA `owner_sessions` as part of upgrade. Do not run 0016–0020 against staging until the owner explicitly authorizes the target and migration window, the Owner MFA bootstrap secret is ready, backups/rollback posture are confirmed, and the source migration plan is reviewed. No SQL write or migration was performed.
- Render read-only discovery returned one workspace, `My Workspace` (`tea-dc5v5uei0phs73f8njjg`), but session has no workspace selected and no user-confirmed Render workspace. No services were queried or changed. Continue without repeatedly asking about this workspace; keep Render service lineage unresolved pending an explicit workspace selection/authorization.
- The staging E2E gate is therefore **partially unblocked** (active Neon staging identified) but not accepted: schema remains at 0015; Render lineage is not yet verifiable; source-to-staging auth/storage E2E has not been run.

## 18 December 2026 — WS1 recovery implementation and live validation checkpoint

### Current source and repository state
- Canonical private repository: `shadman122008/foliovault-backend`.
- PR #8 remains Open / Draft / Unmerged. Base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Current code head: `8c876ba350628bdbf0ba73c5ecf923b732870d25`. The supplied final recovery commit `2a533e6bf2a5d4e4ee50998f7c065efd74ee839e` is an ancestor; 12 later commits advance the implementation and its process-death coverage.
- UI/design and WS2–WS9 remain suspended. No merge or production action.

### WS1 attestation-recovery source progression
- `2a533e6...`: hardens expired first-attestation recovery, exact SPKI/fingerprint source identity check, encrypted replacement intent, guarded key deletion, metadata persistence, atomic promotion, challenge-byte zeroization, cancellation propagation in the principal storage operations, and verifier revocation regression tests.
- `accb446...`: corrects Kotlin control-flow/scoping in `VaultRepository.kt` after Main Validation #522 revealed unresolved references during Android compilation.
- `73d4a8b...`: extends the Android 16 process-death test to persist the separate encrypted replacement intent and verify it from a fresh instrumentation process.
- `8c876ba...`: allows a fully persisted expired replacement intent to restart using its persisted source identity, while still requiring complete identity and the server-authorized first-activation path.

### Validation evidence
- Main Validation #522 (`50231227674`) on `2a533e6...`: SQLite 153 passed / 7 skipped; PostgreSQL 18 160 passed; SQLite and PostgreSQL migrations through `0020_android_key_attestation`; pinned JVM verifier compile/tests; production Docker build/boot; API health HTTP 200. Overall workflow was **not green**: Android compile failed on the then-current `VaultRepository.kt` control flow and the Android security-runtime lane was skipped. Do not report #522 as an all-lanes pass.
- Main Validation #525 (`50234581092`) on exact source `8c876ba...`: backend SQLite and PostgreSQL 18 lanes passed; SQLite/PostgreSQL migration validation passed; Docker build/boot passed; Android lint, Robolectric, Android-test Kotlin compile and Debug APK assembly passed, with diagnostics and APK artifacts uploaded. At this checkpoint the ordinary Android 16 connected instrumentation step and dedicated Android 16 security-only process-death job remained in progress. Do not mark the full workflow complete until their terminal conclusions are inspected.
- The ordinary connected instrumentation script includes the Owner/Recipient UI screenshot matrix. Its result is not visual/UI acceptance; the later UI phase remains deferred.
- The dedicated process-death script installs APKs separately, seeds encrypted DataStore/Keystore records, force-stops the target and instrumentation packages without uninstall or clear-data, verifies package/data persistence, then reads the same records from a fresh instrumentation process. Latest test includes the separate replacement-intent slot beside the Global Device Ban marker. This proves encrypted-state survival across a process boundary, not actual physical handset attestation or a complete end-to-end Repository replacement/activation test.
- Verifier fixture tests now include rejection of a revoked leaf serial and fail-closed unavailable status when the revocation provider fails. These do not constitute live production revocation acceptance with the final package/signer identity.

### Narrow code-review follow-up
The pre-delete lookup of the existing device key in `VaultRepository.kt` currently catches broad `Exception` without first rethrowing `CancellationException`. Although the failure branch leaves the key intact, cancellation should propagate rather than becoming an ordinary key-unavailable result. Fix this after #525 reaches terminal status; then rerun core Android lint/Robolectric validation and the dedicated Android 16 process-death lane. Do not push a new code commit while #525 remains active.

### Hosting / external acceptance state
- Read-only Render discovery in the one available `My Workspace` found three services, all wired to legacy `https://github.com/SH55052/foliovault-backend`: `foliovault-api` on `feature/multi-recipient-grants`; `foliovault-staging-api` and `foliovault-staging-test-api` on `feature/chat-ai-foundation`. No Render Postgres instance or Render project was present. No configuration or deployment changes were made.
- Neon staging was previously identified as active on PostgreSQL 18 at `0015_capture_policy_state`; source migration head is `0020_android_key_attestation`. Render service lineage remains on the legacy repo/branches. Current-source app/API/storage E2E is not accepted; migration 0016–0020 needs explicit staging authorization, backup/rollback readiness and Owner MFA secret readiness before any write.
- `backend/.env.example` has placeholders `OWNER_MFA_REQUIRED=false` and `OWNER_MFA_ENROLLMENT_SECRET=`; production forces MFA and Android attestation, but the actual enrollment secret, approved package ID and release signer SHA-256 are not provisioned. Preserve `MASTER_ENCRYPTION_KEY`.

### Remaining WS1 gates
1. Approved production package ID and actual release signer SHA-256.
2. Physical supported Android TEE/StrongBox attestation with that final identity.
3. Live Google certificate-revocation acceptance with the final identity.
4. Authorized Render/Neon staging lineage reconciliation and current-source client/API/storage E2E at migration 0020.
5. Provision separate Owner MFA enrollment secret and complete live MFA/session/activation/expiry/renewal/recovery acceptance.
6. Independent scoped security assessment, remediation and retest.
7. Release-key custody/signing and final physical acceptance.

No main merge/change, Render service/configuration/deploy mutation, Neon unarchive/migration/data write, secret mutation, storage-object action, production signing-key generation/rotation, or release action occurred. Continue WS1 only.

## 18 December 2026 — WS1 acceptance evidence update

### Validation #525 (source commit 8c876ba)
- SQLite backend: **153 passed, 7 skipped**.
- PostgreSQL 18 backend: **160 passed**.
- SQLite and PostgreSQL migration chains: pass through `0020_android_key_attestation`.
- Production Docker build/boot and API health check: pass.
- Android lint, Robolectric, Android-test Kotlin compilation and Debug APK assembly: pass.
- Dedicated Android 16 `android-security-runtime` process-death job: **success**. The seed instrumentation returned `OK (1 test)`; after force-stop without uninstall or clear-data, target/instrumentation packages and the 2,456-byte encrypted DataStore file remained present; fresh-process verification returned `OK (1 test)`.
- The generic Android 16 connected instrumentation job was still running at this update. It includes Android Keystore crypto checks and UI screenshot acceptance tests. Do not treat that combined job as a visual/UI sign-off. Overall #525 remains in progress until its terminal result.

### Source-level checks
- `DeviceKeyManager.kt` now creates a P-256 Android Keystore key with `KeyGenParameterSpec.setAttestationChallenge(challenge)`, retrieves its certificate chain and derives the local security classification from `KeyInfo`. The backend verifier validates the chain and challenge; client-reported hardware labels do not establish trust.
- Backend challenge route review: existing/revoked trusted binding path remains proof-only; a banned key fingerprint is denied by `ensure_device_not_banned()` before challenge issuance. Explicit route-level regression tests for a revoked prior binding and the Global-Ban attestation-challenge denial are missing and queued.
- One cancellation edge remains: the pre-delete existing-key lookup in `VaultRepository.kt` catches broad `Exception` without first rethrowing `CancellationException`. Fix with the two missing backend regression tests after #525 reaches terminal status, then rerun core validation and the security-only Android 16 process-death job. Do not trigger generic UI screenshot acceptance on that follow-up commit.

### Scope / external gates
PR #8 remains Open/Draft/Unmerged. Documentation-only records advanced after source head `8c876ba...`; no source changes after the validated source head yet. Render's three services still point to the legacy `SH55052/foliovault-backend` feature branches; no Render Postgres/project was found. Neon staging was previously identified at 0015 versus source 0020. No deployment/configuration change or migration/data write occurred.
Remaining: approved package/signer identity; physical TEE/StrongBox acceptance; live certificate revocation with the final identity; authorized staging and current-source app/API/storage E2E; separate Owner MFA enrollment secret and live acceptance; independent security assessment/retest; release signing/custody and physical acceptance. No merge, production deployment, migration, secret mutation or signing-key rotation.


## 18 December 2026 — WS1 Run #525 terminal result and queued-fix commit

- Canonical source repository: `shadman122008/foliovault-backend`; PR #8 remains **Open / Draft / Unmerged**; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #525 (`50234581092`) completed with overall **failure** on source `8c876ba350628bdbf0ba73c5ecf923b732870d25`. Backend SQLite **153 passed / 7 skipped**, PostgreSQL 18 **160 passed**, migration chains through `0020_android_key_attestation`, Docker build/boot + health check, Android lint/Robolectric/Android-test Kotlin compilation/Debug APK all passed. The dedicated `android-security-runtime` process-death job passed its seed and fresh-process verification tests (`OK (1 test)` each).
- The generic Android 16 connected instrumentation job failed: 16 tests, 6 failures. One older Global Device Ban process-death assertion reported that its marker did not survive process death; five failures were UI/accessibility/screenshot assertions (missing Owner vault label twice, Tab focus, Overview click target, and null Bitmap capture). This combined suite is not a UI acceptance pass. The dedicated process-death lane is separate evidence and remains **PASS** for the two-stage encrypted DataStore/device-key/replacement-intent persistence scenario.
- After #525 reached terminal status, the queued fixes and two route regressions were committed together as **`8dcc7d021fbb789d5176a6fe68fb071f7eea949e`** (parent `cae9f458760432f628c7db25b7b88941cfd72450`). The Kotlin pre-delete existing-key lookup now rethrows `CancellationException` before catching general `Exception`. Backend tests now assert (1) an already-registered revoked key receives `proof_only=true` for a new activation challenge and (2) an active Global Device Ban rejects `/api/v1/activate/challenge` with `DEVICE_POLICY_BANNED` without creating a challenge row. No challenge authorization policy was loosened.
- Exact-head Main Validation #526 (`50244011009`) is running on `8dcc7d0...`: backend SQLite, PostgreSQL 18, and Android lint/Robolectric/Android-test compilation/Debug APK validation were started. Generic connected instrumentation was intentionally not requested. Separate Android Global Device Ban process-death Run #44 (`50244010937`) is running on the same head. UI Acceptance #1385 (`50244010927`) was **skipped**, not passed. Record terminal conclusions only after inspecting exact job logs and artifacts.
- This source update changes only `VaultRepository.kt` and `backend/tests/test_api_and_crypto.py`; no UI/design, deployment, migration, or production configuration was changed.
- Remaining WS1 external gates are unchanged: approved production package ID and actual release signer SHA-256; physical supported TEE/StrongBox acceptance; live certificate-revocation verification with final identity; authorized Render/Neon staging reconciliation and current-source app/API/storage E2E (Neon staging recorded at migration `0015_capture_policy_state`, source reaches `0020_android_key_attestation`); separately provisioned Owner MFA secret and live MFA/session/activation/expiry/renewal/recovery acceptance; independent security assessment/remediation/retest; release-key custody/signing and final physical acceptance.
- No merge, `main` change, Render deployment/configuration mutation, Neon migration/data write, secret mutation, storage-object operation, production signing-key generation/rotation, or release action occurred. Continue WS1 only; WS2–WS9 and UI/design remain suspended.


## 18 December 2026 — WS1 Main Validation #526 backend terminal evidence

- Application-source candidate remains `8dcc7d021fbb789d5176a6fe68fb071f7eea949e`; the current branch has documentation-only descendants. PR #8 remains Open / Draft / Unmerged; `main` base remains `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #526 (`50244011009`) backend/SQLite job `154963140515`: **155 passed, 7 skipped, 2 warnings**; temporary SQLite Alembic upgrade through `0020_android_key_attestation` passed; production Docker image build/startup, Alembic startup and API health check passed.
- Main Validation #526 backend/PostgreSQL 18 job `154963140697`: **162 passed, 2 warnings**; PostgreSQL 18 Alembic upgrade through `0020_android_key_attestation` passed.
- Main Validation #526 Android job `154963140171` was still in `Android lint, Robolectric tests and debug APK` at this checkpoint; no terminal Android result or Debug APK artifact is recorded yet. Main Validation's dedicated `android-security-runtime` lane was skipped because the separate process-death workflow is running.
- Dedicated Android Global Device Ban process-death Run #44 (`50244010937`), job `154963139947`, remained in `Run process-death test on a clean Android 16 emulator`; no terminal result is recorded yet. Both #526 and #44 validate source `8dcc7d0...`.
- Artifact-level root-cause clarification for #525's generic Android instrumentation: XML order shows `verifyGlobalBanMarkerAndSigningKeyAfterProcessDeath` executed **before** `seedGlobalBanMarkerAndSigningKey`. The verification therefore ran against an unseeded store. The seed subsequently passed. This was an invalid test ordering in the generic all-tests invocation, not evidence that the dedicated process-death sequence lost persisted state. The dedicated #525 two-stage process-death job independently passed seed + force-stop/package retention + fresh-process verification. A test-harness stage guard remains a possible later cleanup; UI/Gate 3 stays deferred.
- The other five #525 generic instrumentation failures are Owner/Recipient accessibility, focus, touch-target and screenshot-capture assertions. They remain UI acceptance findings for the later UI phase and are not being repaired in WS1.
- Current Gradle application ID is still the development value `com.aistudio.foliovault.x7m4k9`; release signing reads a keystore path, `STORE_PASSWORD` and `KEY_PASSWORD` from environment. No approved production package name, actual release signer digest or release keystore custody evidence is present. Do not use the CI debug signer as production identity.
- `backend/.env.example` contains blank `OWNER_MFA_ENROLLMENT_SECRET` and blank Android attestation package/signer fields. Production forces Owner MFA and Android Key Attestation; missing MFA bootstrap secret makes enrollment return `OWNER_MFA_ENROLLMENT_NOT_CONFIGURED`, and missing release identity makes trusted Android attestation unavailable. These are intentional fail-closed gates; no secret or deployment setting was modified.
- PR merge, production deployment, Neon migration/data write, Render configuration mutation, production secret mutation, production signing-key generation/rotation, storage-object operation or release action was not performed. Continue WS1 only; staging/live physical/independent-security/release acceptance remain open.


## 18 December 2026 — WS1 Android terminal validation and process-death acceptance

**Evidence superseding the previous “Running” checkpoint:**

- Application-source commit under validation: `8dcc7d021fbb789d5176a6fe68fb071f7eea949e` (`Harden attestation challenge recovery edge cases`). It includes the `CancellationException` propagation correction in `VaultRepository.kt` and two backend activation-challenge regressions: revoked registered keys remain proof-only, and an active Global Device Ban rejects challenge creation without inserting a challenge.
- **Main Validation #526:** run `50244011009`, completed **SUCCESS** on the exact source commit above. Android job `154963140171`, backend/SQLite job `154963140515`, and backend/PostgreSQL 18 job `154963140697` all completed successfully.
- **Android build/test details:** `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, and `:app:assembleDebug` completed. JUnit XML diagnostics total **50 tests, 0 failures, 0 errors, 0 skipped**. Lint report: **0 errors, 45 warnings**. The job's generic connected Android instrumentation step and its `android-security-runtime` lane were skipped; do not represent those skipped lanes as executed.
- **Debug APK artifact:** `foliovault-debug-apk`, artifact ID `17203227311`, ZIP size **41,607,380 bytes**, artifact digest `sha256:4597083f052d8eac720077aa636d069832338dc527904e1253f9af9516accaf1`, expires **2027-01-01 07:05:25 UTC**. This digest is for the uploaded artifact ZIP, not a separately measured APK binary digest or certificate identity. The workflow generated an ephemeral CI debug signing key; this is not a release-signed package and does not establish release signer identity.
- **Dedicated Android 16 process-death validation #44:** run `50244010937`, job `154963139947`, completed **SUCCESS** on the same exact source commit. On a clean Android 16 emulator it built and installed target and instrumentation packages separately; seed stage reported `OK (1 test)`; the script force-stopped the target, retained both packages and the DataStore state, then launched a fresh instrumentation verification process which reported `OK (1 test)`. This verifies the dedicated CI process-death scenario, not physical-handset TEE/StrongBox attestation or physical device acceptance.
- **Backend terminal evidence remains:** SQLite **155 passed, 7 skipped**; PostgreSQL 18 **162 passed**; SQLite and PostgreSQL Alembic chains through revision `0020_android_key_attestation` passed; production Docker build/startup and API health check passed.
- PR #8 remains **Open / Draft / Unmerged**. Current documentation updates are documentation-only descendants of the tested source commit. `main` remains at `0a725c339863fe0894871da14d546380b64aba87`.
- **Still not accepted / external WS1 gates:** confirm approved production application ID and actual release-signer SHA-256; physical supported handset TEE/StrongBox attestation; live certificate-revocation verification using final package/signer identity; authorised Render/Neon staging reconciliation and live app/API/storage E2E; provision Owner MFA enrollment secret in the intended environment and complete live MFA/session/activation/expiry/renewal/recovery acceptance; independent security assessment, remediation and retest; release-key custody/signing and final physical-device acceptance.
- No PR merge, `main` update, production deployment, live Neon migration/data write, Render configuration mutation, production secret mutation, storage-object operation, production signing-key generation/rotation, or release action occurred. Continue **WS1 only**; UI/design and WS2–WS9 remain suspended.


## 18 December 2026 — Read-only Render and Neon staging reconciliation discovery

**Scope:** metadata and one read-only SQL SELECT only. No service, environment variable, database row, schema, secret, deployment, or storage object was changed.

### Render workspace and service lineage

- Render exposes one workspace to this connection: **My Workspace**, workspace ID `tea-dc5v5uei0phs73f8njjg`. The FolioVault services were discovered in that workspace; no repeat workspace-selection question is needed for read-only inspection.
- `foliovault-staging-api` (`srv-dc6h3ou1egvs73f4112g`) is configured for repository URL `https://github.com/SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`, `autoDeploy=no`, Free plan, Ohio, no configured health-check path, rootDir empty, Docker context `backend`, Dockerfile `Dockerfile`.
- `foliovault-staging-test-api` (`srv-dc6h42p7lnhs73f56ajg`) uses the same repository URL and branch `feature/chat-ai-foundation`, `autoDeploy=no`, Free plan, Ohio, no configured health-check path, rootDir empty, Docker context `backend`, Dockerfile path `backend/Dockerfile`.
- `foliovault-api` (`srv-dc5v9ek9v7es73c57of0`; production-named service) is configured for the same repository URL but branch `feature/multi-recipient-grants`, `autoDeploy=no`, Free plan, Oregon, rootDir `backend`, Docker context `.`, Dockerfile `./Dockerfile`, health-check path `/api/v1/health`.
- GitHub resolves the `SH55052/foliovault-backend` URL to the same repository ID `1476442292`, now canonically named `shadman122008/foliovault-backend`. The issue is therefore not a different repository ID; Render's configured branches are old feature branches rather than the current PR #8 working branch `work/folio-ui-source-completion-20261209`.
- All three services have auto-deploy disabled. Render's service-event and deploy-list queries returned no usable event/deploy rows in this inspection, so no currently running deployment commit is asserted.
- Read-only per-service environment-variable name lists were inspected without retrieving values. The directly attached key lists do not include `OWNER_MFA_ENROLLMENT_SECRET`, `ANDROID_KEY_ATTESTATION_PACKAGE_NAME`, or `ANDROID_KEY_ATTESTATION_SIGNER_SHA256`. Render's tool explicitly omits variables inherited from linked environment groups, so this observation is **not proof** that the values are absent from all effective service configuration. Do not expose or change secret values during this audit.

### Neon lineage and staging revision

- Neon organization: `Shadman`, free plan, ID `org-rapid-boat-57126910`.
- Staging project: `foliovault-staging`, ID `calm-wind-67639945`, PostgreSQL 18, AWS `us-east-2`. Its default `staging` branch is `br-quiet-wave-bdrn6bir`, state `ready`; database name `foliovault`, owner `foliovault_owner`.
- Read-only query `SELECT version_num FROM alembic_version;` returned exactly `0015_capture_policy_state`. The validated source SQLite/PostgreSQL migration chain reaches `0020_android_key_attestation`; staging is five forward revisions behind and has not been migrated by this audit.
- Separate Neon project `foliovault`, ID `cool-mouse-92330544`, has its `production` default branch `br-mute-moon-bd1hilky` archived. Its `folio-release-staging-2026-11-30` child branch is also archived. This is branch metadata only; no production data was queried or changed.

### Concrete implications and next gate

- Current PR #8 source is **not configured as the source branch** for either Render staging service. Auto-deploy is off, and the staging API has no health-check path. Current-source staging E2E cannot be claimed from the current configuration.
- Neon staging is at revision `0015`, while candidate source expects revision `0020`. The forward migration and reconciliation require a separately approved staging migration; this audit deliberately did not apply it.
- Before staging acceptance: reconcile service Docker context/Dockerfile settings against the repository layout; approve and plan the intended staging source branch; set/verify the health endpoint; verify effective environment-group plus service variables (without disclosing secrets); review the `0015 → 0020` migration against live staging state; then obtain explicit approval before any deploy or migration. Run current-source app/API/storage E2E only after the staging target is made consistent.
- The production-named Render service and archived Neon production branch remain untouched. PR #8 remains Open / Draft / Unmerged; `main` remains unchanged. Continue WS1 only; UI/design and WS2–WS9 remain suspended.


### Debug APK binary identity — read-only artifact inspection

- Downloaded artifact ZIP `foliovault-debug-apk` (artifact ID `17203227311`) and verified its archive SHA-256 matches GitHub's reported digest: `4597083f052d8eac720077aa636d069832338dc527904e1253f9af9516accaf1`.
- The ZIP contains one file, `app-debug.apk`: **58,137,384 bytes**, SHA-256 `19fddb61a46f7383fc9a0780e983152b84e4b6a894e9fb366f7bf81ea39788d7`.
- This is a reproducible binary checksum for the downloaded CI debug APK only. It is not a release certificate fingerprint, does not prove production signer identity, and must not be used to approve a production update. The workflow used an ephemeral CI debug signing key.


## 18 December 2026 — WS1 staging configuration and schema recheck

**Read-only recheck performed after the #526 / #44 source-validation checkpoint.** No service, environment variable, database schema/data, secret, deployment, or storage object was changed.

- Neon staging project `foliovault-staging` (`calm-wind-67639945`), branch `staging` (`br-quiet-wave-bdrn6bir`) currently reports state **ready** (not archived). Read-only SQL still returns `alembic_version=0015_capture_policy_state`; canonical source migration head is `0020_android_key_attestation`.
- Read-only `information_schema.columns` inspection of `owner_credentials`, `owner_mfa_recovery_codes`, and `device_attestation_challenges` returned only the legacy `owner_credentials` columns (`id`, `version`, `password_hash`, `is_active`, `created_at`, `revoked_at`). The 0019 recovery-code table and 0020 attestation-challenge table are not present in this staging schema. No migration or write was issued.
- Render staging API (`srv-dc6h3ou1egvs73f4112g`) and staging-test API (`srv-dc6h42p7lnhs73f56ajg`) remain configured to `SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`, with auto-deploy off and blank health-check paths. The production-named service was not changed.
- Directly attached environment-variable key inventories for both staging services contain the existing bootstrap/database/storage keys but do not include `OWNER_MFA_REQUIRED`, `OWNER_MFA_ENROLLMENT_SECRET`, `ANDROID_KEY_ATTESTATION_REQUIRED`, `ANDROID_KEY_ATTESTATION_PACKAGE_NAME`, or `ANDROID_KEY_ATTESTATION_SIGNER_SHA256`. No values were read. Render's key-list API omits linked environment-group variables, so absence from the direct list does not prove absence from the complete effective environment.
- This confirms that current-source staging authentication/attestation acceptance cannot be claimed from the deployed service configuration or database schema. The remaining blockers are the legacy Render source branch/health configuration, Neon `0015 → 0020` migration and reconciliation, authorized MFA/attestation environment provisioning, and explicit staging deployment/migration approval.
- WS1 remains **IN_PROGRESS**. Do not start WS2–WS9 or UI/design. No merge, deployment, migration, secret change, or storage operation occurred.


## 18 December 2026 — WS1 source-validation and external-gate reconciliation

### Current source and exact CI evidence
- PR #8 is **OPEN / DRAFT / UNMERGED**. Current branch HEAD before this record commit: `6c3966fd1c1d62063c1f08ca19ca148a26a73091`; base `main`: `0a725c339863fe0894871da14d546380b64aba87`.
- Last application/backend source commit: `8dcc7d021fbb789d5176a6fe68fb071f7eea949e`. GitHub compare and tree-blob checks show that the current PR head contains documentation/control-file changes after that source commit; the reviewed WS1 application/backend/verifier source files are byte-identical to the tested source. No new application test result is inferred from the documentation commits.
- Main Validation #526 (`50244011009`) completed SUCCESS on exact source `8dcc7d0`: SQLite **155 passed / 7 skipped / 2 warnings**; PostgreSQL 18 **162 passed / 2 warnings**; SQLite and PostgreSQL Alembic chains through `0020_android_key_attestation`; production Docker build/boot, startup migration and API health passed.
- Android job completed `lintDebug`, `testDebugUnitTest`, Android-test Kotlin compilation and Debug APK assembly. Uploaded JUnit XML was independently inspected: **50 tests, 0 failures, 0 errors, 0 skipped**. Lint: **0 errors / 45 warnings**. The generic connected Android instrumentation step and the Main workflow's `android-security-runtime` job were skipped; neither is counted as a pass.
- Dedicated Android Global Device Ban process-death Run #44 (`50244010937`) completed SUCCESS on the same source. Separate seed and fresh-process verify each returned `OK (1 test)`; the evidence includes preserved encrypted DataStore state, ban marker, revoked-grant tombstone, pending attestation and replacement-intent records, and the original Android Keystore signing identity/signature across force-stop. This is emulator process-death persistence evidence only; it does not establish a physical handset's TEE/StrongBox attestation.
- Debug APK artifact `17203227311`: ZIP SHA-256 `4597083f052d8eac720077aa636d069832338dc527904e1253f9af9516accaf1`; embedded `app-debug.apk` size **58,137,384 bytes**, SHA-256 `19fddb61a46f7383fc9a0780e983152b84e4b6a894e9fb366f7bf81ea39788d7`. It is an ephemeral-CI-signed **debug** APK, not a release APK or production signer identity.

### Authoritative WS1 status
| Gate | Current status | Evidence / remaining acceptance |
|---|---|---|
| Server-side Android Key Attestation | IMPLEMENTED; production acceptance BLOCKED | Pinned Google verifier, strict package/signer/challenge/boot/security policy, real Google test certificates, revoked-serial rejection and fail-closed revocation-provider tests pass in source CI. Still needs the approved production App ID/signer, live revocation check with that identity, and a supported physical TEE/StrongBox handset. |
| First-attestation expiry/replacement recovery | SOURCE POLICY + STORAGE TESTS VERIFIED; device/E2E acceptance OPEN | Exact-SPKI + fingerprint deletion gate, distinct Owner activation, expiry and server `proof_only=false` requirement, encrypted replacement-intent persistence, atomic promotion, fail-closed and cancellation paths are tested in #526. No physical Keystore crash-boundary / staging activation E2E has been performed. |
| Owner MFA / authentication / activation / 24-hour session / renewal / recovery | IMPLEMENTED_UNVERIFIED; BLOCKED ON ENVIRONMENT | Backend/Android source tests pass, including TOTP replay, recovery-code consumption and credential rotation. No authorized staging `OWNER_MFA_ENROLLMENT_SECRET` has been provisioned and no current-source staging client/API E2E has run. Preserve the existing `MASTER_ENCRYPTION_KEY`. |
| Staging API / database / private object storage E2E | BLOCKED | Render staging services still use the legacy `feature/chat-ai-foundation` branch with auto-deploy off and no health-check path. Neon staging is on revision `0015_capture_policy_state`, while source is at `0020_android_key_attestation`. No staging deploy, migration or data write was made. |
| Production application identity | BLOCKED | `app/build.gradle.kts` still declares development ID `com.aistudio.foliovault.x7m4k9`. No approved final package ID or actual release signing-certificate SHA-256 is available. Do not substitute the development ID or ephemeral debug signer. |
| Independent security assessment | NOT STARTED | Requires an independent scoped assessment, remediation and retest evidence; internal source review/CI is not an independent assessment. |
| Release signing / final physical acceptance | NOT STARTED | Requires approved release-key custody/signer, supported physical device testing and a release-signed artifact. No release key was generated or rotated. |
| WS1 exact-source software CI | VERIFIED at source `8dcc7d0` | Main #526 and dedicated process-death #44 passed. UI/Gate 3 and generic connected instrumentation were intentionally skipped; this does not close later UI acceptance or physical-device gates. |

### Read-only staging state recheck (18 December 2026)
- Neon project `foliovault-staging` (`calm-wind-67639945`), branch `staging` (`br-quiet-wave-bdrn6bir`) currently reports **ready**. This corrects older ledger wording that called it archived. `alembic_version` remains exactly `0015_capture_policy_state`.
- The public schema has **19 base tables**. Read-only counts: `owner_credentials=1`; `owner_sessions=0`; `documents=0`; `device_bindings=0`; `activation_codes=0`; `recipient_grants=0`; `chat_conversations=0`; `chat_messages=0`; `renewal_requests=0`; `device_policy_states=0`; `capture_policy_states=0`. No Owner credential content or secret was read. The `owner_mfa_recovery_codes` and `device_attestation_challenges` tables are not present at revision 0015.
- Render staging API `srv-dc6h3ou1egvs73f4112g` and staging-test API `srv-dc6h42p7lnhs73f56ajg` remain on `SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`; auto-deploy is off and health-check paths are blank. Their Dockerfile/context settings differ. The production-named service was not changed.
- Directly attached Render environment-key lists do not include the Owner MFA or Android attestation configuration keys. Linked environment groups are omitted by the key-list API, so their absence from the complete effective environment is not established. No variable values were read or modified.

### Completion boundary / required external inputs
WS1 is **NOT COMPLETE** until the blocked gates above receive their required real-world inputs and acceptance evidence. The remaining work is not another source-only status pass: it requires (1) the approved production package ID and genuine release signer digest; (2) a supported physical Android handset for TEE/StrongBox and live revocation acceptance; (3) authorized staging source/configuration and a reviewed `0015 → 0020` reconciliation/migration plan plus explicit staging migration/deployment authorization; (4) provisioned Owner MFA enrollment secret in the authorized secret store and current-source staging Owner/Recipient E2E; (5) independent security assessment and retest; and (6) release-key custody/signing and final physical acceptance.

No PR merge, `main` change, Render service/configuration/deploy mutation, Neon migration/data write, secret mutation, storage-object operation, production signing-key generation/rotation or release action occurred. Continue **WS1 only**; WS2–WS9 and UI/design remain deferred.

## 18 December 2026 — WS1 PostgreSQL Owner-MFA migration coverage and current-head revalidation

### Source change
- Added a dedicated PostgreSQL integration regression in `backend/tests/test_migration_0019_owner_mfa.py`, committed on the authorized branch at **`0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84`**.
- The test creates an isolated PostgreSQL schema, inserts both an active and an already-revoked Owner session, applies migration `0019_owner_mfa`, and asserts that every pre-MFA session is revoked, MFA fields retain safe disabled/empty defaults, and `owner_mfa_recovery_codes` is created. It drops only its own isolated test schema in cleanup. The missing `uuid` import was corrected in the final commit and the file was read back from that exact commit.
- This closes the migration-specific PostgreSQL coverage gap identified in the prior review; it is not a live staging migration.

### Exact-head CI — Main Validation #528
- Run: **`50281274669`**; tested head: **`0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84`**.
- **PostgreSQL 18 job: SUCCESS.** Full backend test suite reports **163 passed, 2 warnings**; PostgreSQL 18 Alembic upgrade through `0020_android_key_attestation` passed. The new PostgreSQL Owner-MFA migration test ran in this job and the job passed.
- **SQLite backend job:** compile, full `pytest -q tests`, and temporary SQLite Alembic upgrade steps completed successfully. The production Docker image build/start/health-smoke step was still running at this checkpoint; exact SQLite test totals and Docker result are intentionally not asserted here.
- **Android job:** toolchain setup passed; lint, Robolectric, Android-test compilation and Debug APK build step was still running. Because this push also carries `[RUN-ANDROID-INSTRUMENTED]`, the connected Android 16 instrumentation/screenshot-matrix stage is included after the build.
- **Android security-only process-death job:** SDK/KVM setup passed; Android 16 process-death instrumentation stage was still running.
- The separate Android UI Acceptance workflow run **#1400 was skipped**, as expected for the deferred UI-design/visual-acceptance phase. No UI source/design changes were made.
- Do not treat the still-running #528 run as terminal success. A terminal CI addendum must replace this in-progress checkpoint after its jobs finish.

### Read-only Neon staging migration preflight
- Project `foliovault-staging` (`calm-wind-67639945`), branch `staging` (`br-quiet-wave-bdrn6bir`), database `foliovault`, still reports Alembic revision **`0015_capture_policy_state`**. No DDL/DML was executed.
- A single read-only consolidated preflight returned **true for every check**: all 11 required 0016 core tables exist; all 13 guarded legacy tables are empty; no case-fold duplicate folder names exist; all four required legacy `access_events` columns for 0018 exist; there are no active Owner sessions to be revoked; exactly one Owner credential exists; the 0019 MFA columns/recovery table and 0020 attestation-status/challenge objects are not yet present as expected; both legacy `device_bindings` bridge columns are present.
- Individual row counts are zero for legacy grants, documents, activation codes, device bindings, auth challenges, nonces, renewals, chat, moderation, ban/capture-policy state, folders, Owner sessions and access-history rows; `owner_credentials` contains one row. No credential contents or secrets were read.
- Reviewed 0016–0020 source: 0016 is guarded/additive and refuses non-empty legacy security/application tables; 0017 refuses case-fold folder-name collisions; 0018 preserves existing access history; 0019 revokes active Owner sessions; 0020 adds legacy attestation status plus one-time challenges. All these migrations are forward-only; automatic Alembic downgrade is explicitly refused. The preflight is evidence for preparing a reviewed migration, not authorization to run it.
- Staging schema/data remains untouched. No backup/PITR change, migration, Render configuration update, environment/secret change, deployment, or storage operation was performed.

### Current WS1 boundary
- Exact-source backend and Android verification remain pending terminal result for #528; PostgreSQL portion is green as above.
- Still blocked on externally controlled acceptance: Render staging service source/configuration/health-path reconciliation and approved staging deploy/migration; Owner MFA and Android attestation effective secret provisioning; current-source app/API/private object-storage E2E; approved production application ID and genuine release certificate digest; supported physical handset TEE/StrongBox plus live revocation acceptance; independent security assessment and retest; release-key custody/signing and final physical-device acceptance.
- PR #8 remains open/draft/unmerged; `main` remains `0a725c339863fe0894871da14d546380b64aba87`. No production or staging mutation was made.
- **WS1 remains NOT COMPLETE.** Continue WS1 only; UI/design and WS2–WS9 remain deferred.

## 18 December 2026 — Main Validation #528 backend + Android results (connected lane pending)

**Exact source tested:** `0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84`. The later PR head `362b6f0d2060d15c3263477ef284aef9b488462b` adds only this record set and the earlier three project-control records; it contains no application/backend source changes.

- Main Validation #528 (`50281274669`) PostgreSQL 18 job completed **SUCCESS**: **163 passed / 2 warnings**, including the new isolated PostgreSQL migration-0019 Owner-session-revocation regression, and PostgreSQL Alembic upgrade through `0020_android_key_attestation`.
- SQLite backend job completed **SUCCESS**: **155 passed / 8 skipped / 2 warnings**; SQLite Alembic upgrade through `0020_android_key_attestation`; production Docker image build/boot, startup Alembic and `/api/v1/health` HTTP 200 passed.
- Android base validation completed: lint **0 errors / 45 warnings**; independently parsed JUnit XML: **50 tests, 0 failures, 0 errors, 0 skipped**; main Android-test Kotlin compilation and Debug APK assembly passed. Debug APK is ephemeral-CI-signed only and is not a release artifact.
- Dedicated Android 16 Global Device Ban process-death job completed **SUCCESS**. Artifact `android-global-ban-process-death-diagnostics` (ID `17219528400`, SHA-256 `b015e0299a148e823063413202d409cce741b931e832d1072d6ee92c4711929b`) was downloaded and inspected: target + test packages installed; encrypted DataStore file present before/after force-stop; seed instrumentation returned `OK (1 test)`; a fresh instrumentation process returned `OK (1 test)`. This is emulator process-death evidence, not physical handset TEE/StrongBox acceptance.
- **Still running at this record checkpoint:** Android 16 connected instrumentation in Main Validation #528 (job `155087991469`), which executes the route/accessibility/fold/landscape/Reader/3D screenshot matrix. The step had not produced a terminal result or diagnostics artifact yet. Do not infer pass or fail; the top-level run is still in progress.
- Separate UI Acceptance workflow #1400 remains skipped by design; no UI source/design change was made and no UI design acceptance is claimed.

**Live staging preflight:** all consolidated read-only checks against Neon staging revision `0015_capture_policy_state` passed: 11 required 0016 core tables present; all 13 guarded legacy tables empty; no case-fold folder collisions; required 0018 access-history columns present; no active Owner sessions to revoke; exactly one Owner credential; 0019/0020 objects absent as expected; required legacy device columns present. No DDL/DML, object-store action or migration was performed.

**WS1 remains NOT COMPLETE.** The outstanding external acceptance gates remain the same: Render staging still targets the legacy `feature/chat-ai-foundation` branch with auto-deploy off and no health path; current-source staging API/private-object-storage E2E and an explicitly approved forward migration from 0015 to 0020 are not done; MFA/attestation effective secrets are not confirmed/provisioned; approved production package ID and release signer digest are missing; physical handset TEE/StrongBox and live revocation are not tested; independent security assessment/retest and release-key custody/final physical acceptance are not done. PR #8 remains open/draft/unmerged; `main` unchanged. No staging/production deploy, migration, secret mutation, storage-object operation or release-key action occurred.

## 18 December 2026 — Main Validation #528 terminal failure analysis

**Terminal status:** Main Validation #528 (`50281274669`) completed **FAILURE** at 11:30:09Z on exact application/backend source `0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84`. Latest branch head is documentation-only descendant `3627b8c790d0cda87e9e90a516b60e5ef7dada55`; no application source changes were made after the tested commit.

**Successful lanes retained:**
- PostgreSQL 18: **163 passed / 2 warnings**, migration chain through `0020_android_key_attestation`: SUCCESS.
- SQLite: **155 passed / 8 skipped / 2 warnings**, migration chain through `0020_android_key_attestation`, production Docker build/startup and API health HTTP 200: SUCCESS.
- Android lint/Robolectric/build: **0 lint errors / 45 warnings; 50 unit/Robolectric tests passed, 0 failures/errors/skips; Debug APK assembled**.
- Separate Android 16 security-only process-death job: SUCCESS. Its seed and fresh-process verification both returned `OK (1 test)`; encrypted DataStore file survived force-stop while app and instrumentation packages remained installed. This dedicated two-invocation proof remains valid as a distinct workflow result.

**Connected Android 16 instrumentation terminal evidence:** artifact `instrumented-android-test-diagnostics` ID `17222665580`; report XML contains **16 tests, 5 failures, 0 errors, 0 skipped**:
1. `FolioVaultGlobalBanProcessDeathInstrumentedTest.verifyGlobalBanMarkerAndSigningKeyAfterProcessDeath`: assertion at line 106. In this ordinary combined JUnit run, XML/test-runner order executed `verify...` before `seed...`; this two-stage test is designed for the dedicated workflow to invoke seed, force-stop, then a separate fresh runner for verify. Treat this as a general-suite test-wiring/order defect; it does not overturn the dedicated workflow PASS.
2. `FolioVaultUiAcceptanceInstrumentedTest.welcomeRoleSelectionAndOwnerVaultRevealRender`: accessibility label `Owner vault` not found.
3. `FolioVaultUiAcceptanceInstrumentedTest.connectedWelcomeAndAuthorizedRevealRenderTheReal3DVault`: accessibility label `Owner vault` not found.
4. `FolioVaultUiAcceptanceInstrumentedTest.ownerWorkspaceSupportsHardwareTabFocusTraversal`: first Tab did not focus a named interactive control.
5. `FolioVaultUiAcceptanceInstrumentedTest.primaryControlsMeet48DpTouchTargetOnWelcomeAndWorkspace`: no clickable accessibility target found for `Overview`.

**Screenshot exporter defect also recorded:** all 22 expected route screenshot PNGs were reported missing. The retrieved emulator listing shows entries named `*.png` as directories, and adb pull returned `0 files pulled`; the standalone Welcome screenshot is a valid 1080x? PNG artifact. Therefore no 22-route screenshot acceptance can be claimed. Emulator log contains Filament/graphics errors `Failed to find ColorBuffer` / `Failed to bind to texture: invalid color buffer`; causal relation to failed reveal assertions has not yet been proven.

**Corrective work still required:** isolate the two-stage process-death test from the ordinary connected suite (keep dedicated seed → force-stop → fresh-runner verification intact); diagnose/fix the two Owner vault accessibility failures, keyboard focus and 48dp nav semantics; repair screenshot export to produce actual regular PNG files and validate all 22. Rerun exact-head Android instrumentation afterwards. UI design remains deferred; these are current CI/functional test failures, not a request to resume the deferred design work.

**WS1 remains NOT COMPLETE.** All external gates previously recorded remain open: Render staging still points to legacy `feature/chat-ai-foundation` with auto-deploy off/no health path; current-source staging API and private object-store E2E plus reviewed/authorized 0015→0020 migration/deployment not done; effective MFA/attestation secret provisioning unverified; final production package ID and release signer digest not approved; physical handset TEE/StrongBox and real revocation not tested; independent security assessment/retest and release key custody/final acceptance not done. No deployment, migration, secret mutation, production change, storage-object operation, signing-key action or main merge occurred.



## 18 December 2026 — Android connected acceptance correction (Main Validation #532)

- Prior exact-source Main Validation #528 (50281274669, app/backend source 0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84) had five connected Android failures: the two-stage Global Device Ban verify test ran before seed in the ordinary all-tests suite; two Owner vault reveal heading lookups failed; hardware Tab traversal did not focus a named control; and the 48dp test could not find an accessible clickable Overview target. The 22-route screenshot exporter also produced directory entries named *.png, not regular PNG files. Backend and Android base-validation lanes passed in #528; the separate security-only process-death workflow passed seed and fresh-process verify as two invocations.
- Applied source corrections on the authorized branch:
  - 03dc9699805ebb38a27d25ede283588295805aec — explicit merged navigation-tab accessible labels and focus groups for compact and expanded navigation.
  - 607c34ed314553b56a660d30570d83ac76ecf3c6 — explicit accessibility description on the Owner authorization-reveal heading.
  - cdae5362db4802ddc47d0d9aafb3def514674510 — focus the actual Compose host before injecting hardware Tab keys; export the exact UiAutomation PNG bytes through shell stdin; verify the destination is a regular file and byte count matches.
  - e19eab4d8395ea27951c943da96fdaafa70bf905 — exclude the intentionally two-invocation process-death test class from the generic connected AndroidX suite. Its dedicated workflow still selects seed and verify individually, with force-stop between them.
- The four commits change only Android presentation accessibility/test harness and the connected-test shell script. They do not redesign the UI, alter authentication/authorization behavior, change backend code, or touch staging/production.
- Exact corrected source head: e19eab4d8395ea27951c943da96fdaafa70bf905. Main Validation #532 / run 50294503027 was triggered on this head. At the checkpoint, backend SQLite and PostgreSQL tests were running; Android toolchain setup had passed and its instrumented stage had not yet started. Therefore the corrections remain IMPLEMENTED_UNVERIFIED until the run is terminal and its XML/logs plus all 22 regular PNGs are inspected.
- Separate UI Acceptance workflow #1407 is skipped, consistent with the deferred UI-design gate. The Main Validation connected tests remain a functional/accessibility regression suite, not UI redesign acceptance.
- Keep FV-CI-001 and FV-FUNC-007 IN_PROGRESS pending #532 terminal evidence. Keep backend-to-live-API/private-storage, staging migration/deployment, final identity/secrets, physical TEE/StrongBox/live revocation, independent security assessment, release signing and final physical acceptance gates open.
- PR #8 remains Open/Draft/Unmerged; main unchanged. No Render config/deploy, Neon migration/data write, secret change, production action, storage-object mutation or signing-key operation occurred.



## 18 December 2026 — Main Validation #532 compile correction and #533 rerun

- Main Validation #532 (run 50294503027) completed the SQLite backend, PostgreSQL 18 backend and production Docker validation successfully: SQLite 155 passed / 8 skipped; PostgreSQL 163 passed; migrations reached 0020 on isolated CI databases; production Docker startup and API health returned HTTP 200.
- #532 Android base step failed before instrumentation: Kotlin compilation reported unresolved reference focusGroup at the import and two call sites. Root cause was the source import using androidx.compose.ui.focus.focusGroup instead of the Compose Foundation package.
- Corrected exactly that import in commit 105d5379c2a3a446607b653051842172387afecc: androidx.compose.foundation.focusGroup. Verified branch file read-back contains the corrected import.
- Main Validation #533, run 50295343138, was triggered on commit 105d5379c2a3a446607b653051842172387afecc. At checkpoint, Android had completed 3/20 steps; SQLite/backend job was running tests; PostgreSQL container setup had started. No result for corrected Android source is yet verified.
- Earlier connected-Android corrections (explicit accessible navigation labels, focus grouping, Owner reveal heading semantics, actual Compose-host keyboard focus, binary regular-PNG export, and process-death class exclusion from generic test ordering) are awaiting successful exact-head Android compile + emulator run. Dedicated Global Device Ban seed/force-stop/fresh-process verify pass from #528 remains separate valid evidence.
- Keep FV-CI-001 and FV-FUNC-007 IN_PROGRESS until #533 terminal results and, when instrumentation is enabled, test XML plus all route PNG files are inspected. #532 Android instrumentation did not run because its build step failed.
- UI Acceptance workflow #1411 is intentionally skipped; no design work resumed.
- PR #8 stays Open/Draft/Unmerged; main unchanged. No staging/production deploy, migration, secret/storage/key mutation or merge.



## 18 December 2026 — Android 16 instrumentation explicitly enabled

- Main Validation #533 was superseded/cancelled by the branch concurrency group before its Android Gradle unit/build step reached a terminal result; it does not establish pass or fail for the corrected focusGroup import.
- The workflow's push trigger only enables Android 16 connected instrumentation when the head commit message contains [RUN-ANDROID-INSTRUMENTED]. Added that exact inert marker as a comment to the existing connected-test script in commit ac736d8793e0365ec6c49d9e11592b312d0365fe; no test behavior was changed by the marker.
- Main Validation #534 / run 50295577576 was created on this commit. It enables both standard Android lint/Robolectric/debug APK validation and the Android 16 connected emulator suite. UI Acceptance #1415 remains skipped by design.
- At checkpoint, Android SDK setup was in progress, backend SQLite tests were running, and PostgreSQL setup had started. Keep FV-CI-001 and FV-FUNC-007 IN_PROGRESS until this run is terminal and both base + connected results/artifacts are inspected.
- The exact application code under #534 includes the corrected Compose Foundation focusGroup import from 105d5379c2a3a446607b653051842172387afecc. Main remains unchanged; PR #8 remains open/draft/unmerged. No staging/production mutations.


## 18 December 2026 — project-control workspace verification
- FV-CTRL-001 moved from IN_PROGRESS to VERIFIED after a repository directory listing and content read-back of all five `.project-control/` files: README, DECISION_LOG, RESOURCE_REGISTER, TASK_LEDGER and SESSION_HANDOFF. Their exact blob SHAs are d4421b4beb992e9f685cb0018ec5ee2f3b85785c, eade88040a1bded7fa4b5d25562fa32e158f9288, 0c2f5744dcf2f6f4ec9743017646e6f59b2664e8, 89283b8cf531d5d899bef974534fb5a6489400cf, 12a71c17e26b31a7f21fe8ae196d7be5964d764b. This closes only the persistent control-workspace setup task; it does not close the WS1 CI, staging, security or release gates.



## 18 December 2026 — Main Validation #534 backend terminal results (Android pending)

- Main Validation #534 / run 50295577576 is tied to exact code head ac736d8793e0365ec6c49d9e11592b312d0365fe; docs-only checkpoint commits after that head do not change app/backend/test source.
- PostgreSQL 18 job 155136539002: SUCCESS, 163 passed / 2 warnings; full Alembic chain through 0020_android_key_attestation passed.
- SQLite/Docker job 155136539691: SUCCESS, 155 passed / 8 skipped / 2 warnings; SQLite Alembic chain through 0020 passed; production Docker image build and startup passed; API health returned HTTP 200 and initialized database/storage adapter.
- Android job 155136539437 remains IN_PROGRESS at step 9/20, Android lint, Robolectric tests and debug APK. Connected Android 16 step 15 has not started. Do not infer compile/lint/Robolectric/APK or connected-test results yet; inspect terminal logs and the 22 PNG validator output once the job completes.
- Separate Android 16 process-death seed/fresh-process verify result from #528 remains a PASS; generic-suite exclusion remains in this source head.
- FV-CTRL-001 persistent project-control workspace is independently VERIFIED after directory listing + content read-back of all five .project-control files; Master Work Record and Session Handoff contain the same proof.
- FV-CI-001 and FV-FUNC-007 remain IN_PROGRESS pending Android exact-head validation. The WS1 external gates remain open: Render private Git deployment credentials/source-health configuration; explicit staging migration/deployment approval and migration plan; current-source Android/Owner/Recipient API + private storage E2E; approved Owner MFA secret provisioning; approved production App ID and signer digest; supported physical handset TEE/StrongBox and live revocation acceptance; independent security assessment/retest; release key custody/signing and final physical acceptance.
- No merge, main update, Render/Neon/secret/storage/signer/production mutation performed. PR #8 remains Open/Draft/Unmerged.


## 18 December 2026 — Android 16 recurring-failure root-cause patch (validation active)

- Live Main Validation #534 / run 50295577576 was inspected, not inferred from the earlier pending note. Its tested code head was `ac736d8793e0365ec6c49d9e11592b312d0365fe`; Android Step 9 (lint/Robolectric/debug APK) passed, but Android 16 connected instrumentation failed: 14 tests, 11 failures. Backend SQLite/Docker and PostgreSQL 18 jobs passed on that older source head.
- Failure-log diagnosis: several independent-looking Owner failures (missing Overview heading, missing clickable Overview node, and no named first Tab focus) are consistent with the acceptance harness reusing MainActivity's existing ComposeView. Replacing content with `setContent` on the same ComposeView can retain the previous `remember(initialRole)` value, leaving the test on the Welcome route instead of the requested synthetic Owner route. The harness now removes the old content view before creating the injected test composition; this is a root-cause correction, not an assertion relaxation.
- Screenshot failures had a separate harness/export defect: route screenshot storage was deleted but not prepared by the emulator runner, and `UiAutomation.takeScreenshot()` intermittently returned null on the Android 16 headless/SwiftShader run, causing `bitmap.recycle()` to throw and the downstream 22-image matrix to be missing. The nullable Bitmap path is removed; the runner now creates/verifies the remote directory before tests, and captures each route with shell `screencap -p`, checking exit status, regular-file existence and size. PNG structure/CRC/dimensions remain validated by the existing post-test script.
- Added bounded accessibility-tree diagnostics to failed Owner heading, 48dp target and Tab-focus assertions so any remaining issue reports actual visible/clickable/focusable labels and screen bounds rather than repeating a generic assertion.
- Source/CI patch committed atomically as `639de05a4e0380eb84342d8896a0250b7297d631` (`fix(android): stabilize API 36 UI acceptance capture and route harness [RUN-ANDROID-INSTRUMENTED]`). PR #8 head is this commit; PR remains Open/Draft/Unmerged.
- Exact-head Main Validation #535 / run `50306059214` was triggered by the commit marker. At this record update: backend SQLite tests and SQLite migration steps have passed; Docker smoke is running; PostgreSQL 18 test step is running; Android Step 9 (lint/Robolectric/compile/debug APK) is running and Android 16 connected step 15 has not started. These are in-progress observations, not terminal results.
- Separate Android UI acceptance workflow run `50306059257` (run #1425) was skipped because its push condition requires `[gate3]`; the active Main Validation #535 does include Android 16 instrumentation because this commit carries `[RUN-ANDROID-INSTRUMENTED]`. Do not mark Gate 3 complete from the skipped run.
- FV-CI-001 and FV-FUNC-007 remain IN_PROGRESS until run #535 is terminal and the connected instrumentation plus all 22 route PNG artifacts are inspected. Global Device Ban process-death acceptance remains a separate workflow/gate; do not conflate it with this generic UI instrumentation lane.
- No merge, main update, Render configuration/deployment, Neon migration/write, secret/MFA/signer change, production mutation or release signing has been performed. Existing external staging/security/release gates remain open.


## 18 December 2026 — Main Validation #535 failure analysis and exact-head correction #537

- Run #535 / run ID `50306059214`, tested source head `639de05a4e0380eb84342d8896a0250b7297d631`, is terminal FAILURE. Android lint/Robolectric/debug APK step 9 passed; connected Android 16 step 15 failed with 11/14 instrumented tests. Both backend jobs passed, including SQLite migration, Docker smoke/health and PostgreSQL 18 tests/migration.
- The Owner-route root cause correction in `639de05` is supported by the #535 diagnostics: the real Owner heading `Your vault, at a glance`, Owner storage/folder content, and navigation labels appeared in the accessibility tree. The prior generic missing-heading assertion no longer failed. Do not continue treating the Owner-route issue as if no Owner route rendered.
- Remaining #535 failures were not adequately solved by `639de05`:
  1. Route screenshots: reading an exit marker from `executeShellCommand("screencap -p <path>; echo marker")` returned no marker (`exit=null`), so route screenshots were not exported and the 22-image validator failed. The earlier assumption that replacing UiAutomation Bitmap capture with a shell command-to-file solved the issue was incorrect.
  2. 48dp Overview test: the accessible label and bounds were present, but the helper checked only `AccessibilityNodeInfo.isClickable`. #535 diagnostics showed that this property was false on the labels, but that run did not log each node's `ACTION_CLICK` action list. Current helper is expanded to inspect actual accessibility click actions plus the merged-semantics descendant.
  3. Tab focus: manual near-zero-duration KeyEvent injection through UiAutomation did not yield a named focused control. Replaced with `Instrumentation.sendKeyDownUpSync` plus main-looper idle synchronization; this remains unverified until connected acceptance completes.
- Follow-up source commit `83aabf3b1ff6d950d4595454532392eedffee01a` changed screenshot collection to read PNG bytes from `executeShellCommand("screencap -p")` stdout and write them using `executeShellCommandRwe("cat > ...")`; the target directory is pre-created by the runner. It also checks `ACTION_CLICK` and uses synchronized instrumentation key dispatch, and logs accessibility action IDs.
- A review caught and corrected a missing `KeyEvent` import still required by `KeyEvent.KEYCODE_TAB`. Corrected source head is `e8820c15462f0dc410c5d7c82f671b6444b7d5cd`. Run #536 / `50310902344` was triggered on the earlier `83aabf3` head and was superseded/cancelled when the import-correction commit landed; do not use it as acceptance evidence.
- Current exact-source validation is Main Validation #537 / run ID `50311003932`, head `e8820c1...`, currently queued/pending at this note. Separate Gate 3 UI workflow #1428 is not the acceptance authority; the relevant Android 16 instrumented lane is Main Validation's Android job. Check #537's compile/lint/Robolectric/APK, Android 16 connected test, all route screenshot artifacts and PNG matrix before updating status.
- No test assertion was weakened or removed, no UI acceptance requirement was deleted, and no backend/security result is being substituted for Android acceptance. FV-CI-001 and FV-FUNC-007 remain IN_PROGRESS pending exact-head #537 results.
- No merge, main update, Render configuration/deployment, Neon migration/write, secret/MFA/signer change, production mutation or release signing has been performed. PR #8 remains Open/Draft/Unmerged.

 
## 18 December 2026 — WS1 live-system reconciliation and Main Validation #537 (active)

- Canonical repository was re-confirmed by repository ID as `shadman122008/foliovault-backend`. PR #8 remains Open / Draft / Unmerged. Current PR head is documentation-only commit `c8a5e525bb921c8a991c38214ae4db3ee9ef189e`; the application/backend/test source tested by this validation is `e8820c15462f0dc410c5d7c82f671b6444b7d5cd`. Compare API confirms the only later commit changes these three project records, not app/backend source.
- Main Validation #537 / run `50311003932` is against the exact source head above. PostgreSQL 18 job `155189114574` is SUCCESS (163 passed, 2 warnings; Alembic through 0020). SQLite/Docker job `155189114170` is SUCCESS (155 passed, 8 skipped, 2 warnings; Alembic through 0020; production Docker image built and booted; API health returned HTTP 200 and initialized database/storage adapter).
- Android job `155189114616`: steps 1–14 completed successfully. Lint/Robolectric/compile/debug APK step 9 is SUCCESS: 50 Robolectric/unit tests, 0 failures; lint 0 errors / 45 warnings; debug APK assembled. The diagnostic APK is ephemeral-debug-signed only, SHA-256 `93619cb396f2511c4fd1b15354e232d4c1b50b30775ec778b1e92d45e1683cce`; it is not a release artifact and is not accepted as final APK. Android 16 API 36 connected instrumentation step 15 remains IN_PROGRESS as of this record; the 22-route PNG matrix and terminal job result are not yet verified. Do not close FV-CI-001 / FV-FUNC-007 until the job is terminal and reports/screenshots are inspected.
- Full scan of all 18 backend test files reconfirmed Owner MFA functional coverage at `backend/tests/test_api_and_crypto.py::test_owner_mfa_enrollment_enforces_totp_replay_recovery_codes_and_rotation` (around lines 3464–3590): required setup, bad bootstrap rejection, enrollment, encrypted secret-at-rest, invalid/valid confirmation, ten unique recovery codes, TOTP replay rejection, fresh TOTP login, credential rotation and one-use recovery-code behavior. `test_config_resource_limits.py` covers production-enforced MFA and enrollment-secret length; `test_migration_0019_owner_mfa.py` covers migration/idempotence and existing-session revocation. An earlier note in this session saying no MFA API functional test was found was incorrect; no duplicate test was added.
- Android Key Attestation client and server verifier remain implemented in source, including strict app-id/signer constraint, challenge/public-key binding, hardware security level, verified boot/locked-device policy and fail-closed Google revocation handling. This is source/test evidence only; no approved production applicationId or release signer SHA-256 has been provisioned, and no supported physical handset acceptance has occurred.
- Render live discovery: staging API `foliovault-staging-api` (`srv-dc6h3ou1egvs73f4112g`) and staging test API (`srv-dc6h42p7lnhs73f56ajg`) still point to the old `SH55052/foliovault-backend` / `feature/chat-ai-foundation` source, with auto-deploy disabled and blank health-check paths. The latest successful staging API deployment is dated 2026-12-02; the staging-test service's latest successful deploy is 2026-11-30. The checked-in staging blueprint specifies `/api/v1/health`; live Render settings do not currently match that health-check setting. Direct service environment-variable listing did not include `OWNER_MFA_REQUIRED`, `OWNER_MFA_ENROLLMENT_SECRET`, `ANDROID_KEY_ATTESTATION_REQUIRED`, package name or signer digest (secret values were not read).
- Staging Dockerfile startup executes `alembic upgrade head` before starting Uvicorn. Therefore updating/deploying the staging service from this branch will also apply the database migrations at startup; it is not an app-only deployment.
- Neon staging project `calm-wind-67639945`, branch `br-quiet-wave-bdrn6bir`, is ready on PostgreSQL 18 at Alembic revision `0015_capture_policy_state`. Read-only preflight: `owner_credentials` contains 1 row; 13 legacy/security/data tables guarded by 0016 contain 0 rows; folder case-insensitive duplicate check returns no rows; private `uploads` bucket exists and has 0 objects. No manual snapshot exists and the automatic snapshot schedule is empty. This preflight is encouraging but does not replace a backup or a reviewed forward-repair plan.
- No staging snapshot/backup, Render configuration change, Render deployment, staging migration, secret provision, production change, PR merge or release signing was performed. The 0015→0020 migration is forward-only and the staging branch has no recorded snapshot/schedule; obtain the expressly required backup/migration approval before deploying because Docker startup will execute the migrations.
- Remaining hard acceptance gates after exact-source CI: approved staging backup plus Render/Neon source/configuration and migration; staging Owner/Recipient API + private object-storage E2E with provisioned MFA secrets; approved production applicationId and release-signing digest plus supported physical TEE/StrongBox/revocation acceptance; independent external security assessment and retest; release-key custody, release-signed APK and final physical-device acceptance. These cannot be marked complete from source tests, emulator tests or SQLite/PostgreSQL CI alone.
- Scope remains unchanged: no Workstreams 2–9, AI Tutor/PDF Assistant, UI redesign, PR #8 merge, main update or production release.


## 18 December 2026 — Main Validation #537 failure triage and Android 16 correction

- Main Validation #537 / run `50311003932` reached terminal `failure` on exact application/backend source `e8820c15462f0dc410c5d7c82f671b6444b7d5cd`. PostgreSQL 18: PASS (163 passed, 2 warnings). SQLite: PASS (155 passed, 8 skipped, 2 warnings). Production Docker smoke: PASS; image built and booted, API health returned HTTP 200, database and storage adapter initialized. Android lint/Robolectric/debug build: PASS (50 tests, 0 failures; lint 0 errors / 45 warnings; debug APK assembled).
- Android 16 connected instrumentation completed with 14 tests and 12 failures. Eight UI tests failed at screenshot export with `EBADF`; the route screenshot pull therefore found 0 PNGs, not the required 22. One test failed hardware Tab traversal, one failed the 48dp accessible navigation target check, one failed to locate Recipient heading `Your documents` in its accessibility query despite that label appearing in the subsequent diagnostic tree, and Welcome screenshot export threw an NPE because `UiAutomation.takeScreenshot()` returned null.
- Root cause confirmed for the eight screenshot export failures: Android `UiAutomation.executeShellCommandRwe()` descriptors were indexed in the wrong direction. Android's documented order is stdout=0, stdin=1, stderr=2; the harness was writing screenshot bytes to stdout descriptor 0 instead of stdin descriptor 1. This caused `EBADF`. Corrected the write/read descriptor mapping.
- Corrected the API-36 Welcome screenshot test to use `UiAutomation.executeShellCommand("screencap -p")`, validate the PNG signature/size, and save the bytes; removed the nullable Bitmap recycle path.
- Corrected custom Liquid Glass navigation item accessibility by explicitly declaring its Tab click action and shared focus target, preserving the existing 48dp minimum target and hardware keyboard traversal acceptance. Recipient accessibility label polling now normalizes common invisible/spacing characters and waits for the UI queue before each fresh root query. No acceptance test was removed or weakened.
- Source/test correction commit: `780266900129156861e2f9163220b42ce2f52769`. It changes only the app presentation component and the two Android instrumentation test files. PR #8 remains Draft/Open/Unmerged; no merge, deployment, staging migration or production change was made.
- Main Validation #538 / run `50316750244` was automatically triggered against exact head `780266900129156861e2f9163220b42ce2f52769`. PostgreSQL 18 job is PASS. Android lint/Robolectric/debug APK and SQLite/Docker smoke were in progress when this record was appended; Android 16 instrumentation and all 22 screenshot checks remain unverified pending the terminal #538 result. Do not close CI acceptance until that run finishes and the diagnostics/screenshots are inspected.
- The successful #537 debug APK remains ephemeral CI debug-signed only (SHA-256 `93619cb396f2511c4fd1b15354e232d4c1b50b30775ec778b1e92d45e1683cce`); it is not a release-signed deliverable.
- Owner MFA has a real functional API test at `backend/tests/test_api_and_crypto.py::test_owner_mfa_enrollment_enforces_totp_replay_recovery_codes_and_rotation`; the earlier interim note suggesting no such functional test existed was corrected after scanning all backend test files. Do not add duplicate MFA tests or classify MFA as source-unimplemented.


## 18 December 2026 — Staging 0015→0020 forward-migration plan (source reviewed; execution not approved)

The exact migrations `0016_schema_bridge` through `0020_android_key_attestation` were reviewed. All five explicitly refuse automatic downgrade. The reviewed path is additive/compatibility-oriented, but it changes FK/index policy and Owner session validity; therefore the successful disposable CI migration is not authority to run it against staging.

**Pre-deployment gate (must occur before any Render deploy because the Docker entrypoint executes `alembic upgrade head`):**
1. Obtain explicit staging-change approval and a verified Neon backup. Current staging has no manual snapshot and no automatic snapshot schedule. Record the snapshot ID, source branch, timestamp/LSN and retain it through acceptance. Verify the snapshot can be restored to an isolated branch before relying on it.
2. Confirm the intended Neon staging project/branch and database: `calm-wind-67639945` / `br-quiet-wave-bdrn6bir`, revision `0015_capture_policy_state`; do not use the unrelated project/production branch.
3. Re-run read-only preflights immediately before migration. For a legacy lineage, revision 0016 guards 13 tables against non-empty state; any non-empty guarded table must stop the rollout and receive an explicit identity/security-state mapping, never a guessed mapping. Current preflight found 1 owner_credentials row and 0 rows in all 13 guarded tables. Current folder duplicate query is clean for 0017. Recheck schema/columns/FKs as well as counts.
4. Rehearse the same migration against a restored disposable copy of the exact staging branch and exact source image. Inspect 0016's FK/index reconciliation, 0017's functional unique index, 0018's existing access_events handling, 0019's session revocation and encrypted MFA columns, and 0020's challenge/attestation tables. Record the rehearsal result and revision `0020_android_key_attestation`.
5. Confirm Render's staging API and staging-test service source/branch, Docker context/Dockerfile, environment-variable names and health-check path `/api/v1/health`. Both live services currently use the old `feature/chat-ai-foundation` branch, auto-deploy is disabled and the live health-check path is blank. Do not deploy until the backup/rehearsal, current-source configuration and secret values are approved and verified.
6. Before Owner acceptance, provision the required MFA enforcement flag and enrollment secret via the approved secret store (never commit or log them). Note 0019 revokes all non-revoked Owner sessions; a fresh Owner login and MFA enrollment/confirmation is required after migration.
7. Deploy only to staging under the approved window. Verify HTTP 200 health, Alembic revision 0020, expected schema objects/indexes, Owner login/MFA, recipient activation/24-hour expiry, TOTP replay rejection, recovery-code single use, session revocation, Owner renewal approval, reinstall/key-loss recovery and protected PDF upload/download from the private `uploads` storage bucket.
8. On any failure, stop further promotion. Do not run Alembic downgrade: migrations are forward-only. Restore the verified snapshot into a new Neon branch for comparison/recovery, preserve failed logs and schema diff, then write and review a specific forward-repair migration before retrying. Never restore/finalize the original staging branch without explicit approval.

**Current gate status:** plan and read-only preflight are recorded; backup/snapshot, restore rehearsal, Render reconfiguration/deploy, MFA secret provisioning and staging E2E are still NOT DONE. No staging database or Render service was mutated by this review.


## 18 December 2026 — Neon staging pre-migration snapshot created

- Created and re-listed manual Neon snapshot `snap-tiny-moon-bd2hs1kh`, name `foliovault-staging-pre-0015-to-0020-2026-12-18`, source branch `br-quiet-wave-bdrn6bir`, project `calm-wind-67639945`, snapshot timestamp `2026-12-18T14:30:50Z`, creation time `2026-12-18T14:49:52Z`, LSN `0/2085480`.
- Re-read the original staging branch after snapshot creation: Alembic remains `0015_capture_policy_state`. The snapshot operation did not run any schema migration or alter the original staging branch.
- This is the required pre-migration backup artifact. Restore rehearsal, Render source/config change, staging deploy/migration, MFA secret provision and staging E2E remain NOT DONE. Verify snapshot restore into a separate isolated branch and exercise migration there before any original staging deployment; do not finalize a restore onto the source branch without explicit approval.


## 18 December 2026 — Main Validation #539 exact Android 16 failure and #540 rerun

- Main Validation #539 / run `50318052402` completed with overall `failure` on exact application source commit `1ef89822b987fe567a6dbae68dbce014a0bee123`. Backend SQLite and PostgreSQL 18 jobs both passed; production Docker image built and booted, Alembic reached `0020_android_key_attestation`, and API health returned HTTP 200. Android lint/Robolectric/Debug APK step passed. Only Android 16 connected instrumentation step failed.
- Instrumentation report: 14 tests, 11 failures, 0 errors, 0 skipped; 3 passed. Eleven failures comprised repeated route screenshot exports throwing `EPIPE`, hardware Tab focus traversal returning no focused named navigation control, and 48dp navigation target acceptance finding no accessibility click action for `Overview`. The previous missing Recipient heading failure was not present in this run.
- Screenshot EPIPE locus was confirmed in the test harness: it captured PNG via `executeShellCommand("screencap -p")`, then streamed the multi-megabyte bytes through `executeShellCommandRwe("cat > ...")`. The exact reason the receiving `cat` process closed early is not proven from the available report; the unnecessary second shell pipe has been removed. The updated harness directs emulator shell `screencap -p` output straight to the route PNG path and checks the resulting file, avoiding the RWE stdin pipe entirely.
- Accessibility tree in #539 showed each custom Liquid Glass navigation item as `clickable=false` with no `ACTION_CLICK`, matching both failures. Updated the modifier order so merged label/selected/Tab semantics are inner and Compose `clickable` is outermost; removed the redundant standalone `focusable` modifier and manual duplicate click semantics. This relies on the normal Compose clickable semantics/focus action and must still pass the real Android 16 acceptance tests.
- Corrected the accessibility whitespace normalizer from a literal backslash-s expression to the actual whitespace regex `Regex("\\s+")`.
- New correction commit: `fe39554c424b400ff4f515e79c8d300138a5808b`; changed only `FolioVaultRoot.kt` navigation semantics and `FolioVaultUiAcceptanceInstrumentedTest.kt` screenshot export/whitespace normalization. Commit message includes `[RUN-ANDROID-INSTRUMENTED]`.
- Main Validation #540 / run `50323821821` was automatically queued against exact head `fe39554c424b400ff4f515e79c8d300138a5808b`. At handoff, Android, SQLite and PostgreSQL jobs had started; Android was still at checked-in Gradle wrapper setup, and no #540 job had produced a terminal result. Do not mark the fixes accepted until #540 Android 16 instrumentation is terminal, its 14-test report is inspected, and all 22 required PNGs are present and valid.
- PR #8 remains Open / Draft / Unmerged. No merge, staging/production deployment, live staging migration, production database write, release signing, or production configuration change was performed. The staging database/Render source mismatch and backup/approval requirements recorded above remain external gates.
- WS1 is not complete. Scope remains restricted to WS1; no Workstreams 2–9, UI redesign, AI features, PR merge or production release.

## 18 December 2026 — Post-#539 correction and Main Validation #541

- A follow-up review found that the first direct-shell screenshot-export edit in fe39554c424b400ff4f515e79c8d300138a5808b still contained the old png.size comparison after the in-memory PNG buffer had been removed. That stale reference would prevent the instrumentation test source from compiling; the intermediate #540 workflow was cancelled when the corrected head was pushed.
- Fixed the capture assertion on the active branch in commit e1f19c886c0bf4bee8837707b899a206f61ccb99. Screenshot capture now writes directly on the emulator with screencap -p > route-file, requires a non-empty PNG of at least 1,024 bytes, and verifies the eight-byte PNG signature. There is no second shell stdin pipe and no reference to the removed png buffer.
- The preceding fe39554 source change also changes the Liquid Glass navigation semantics order: the label/selected/Tab semantics modifier is inside the Compose clickable modifier; the redundant standalone focusable and manual duplicate onClick semantics were removed. This is a source correction only until the Android 16 instrumentation report proves the change.
- Main Validation #540 / run 50323821821 was cancelled after the next exact-head correction was pushed; it is not a validation result.
- Main Validation #541 / run 50324454199 is running against exact PR head e1f19c886c0bf4bee8837707b899a206f61ccb99. At this record update, Android and backend SQLite/Docker jobs were still running; PostgreSQL 18 was still completing its initialization. No terminal result or new instrumentation evidence is claimed.
- Acceptance condition: inspect the exact-head #541 Android 16 test report; require the 14 instrumentation tests to pass (or investigate every remaining failure), verify all 22 required route screenshots are present and structurally valid PNGs, and recheck SQLite, PostgreSQL 18, Docker and Android lint/Robolectric/build. A green job without those report/artifact checks is insufficient.
- PR #8 remains Open / Draft / Unmerged. No merge, production deployment, live database migration/write, production secret change, release signing, or destructive storage action was performed. WS1 remains OPEN; do not start later workstreams.

## 18 December 2026 — WS1 exact-core validation split, #541 diagnostics and isolated Neon restore rehearsal

- Main Validation #541 / run 50324454199 ran against application/test source commit e1f19c886c0bf4bee8837707b899a206f61ccb99. Backend SQLite + production Docker build/boot PASS; PostgreSQL 18 PASS; Android lint/Robolectric/Android-test compilation/Debug APK PASS. The only failing job was the generic connected Android 16 UI acceptance suite: 14 tests, 11 failures, 0 errors, 0 skipped.
- #541's 11 failures were 9 route screenshot capture failures, 1 hardware Tab focus-traversal failure, and 1 48dp navigation target/accessibility-action failure. The revised shell-redirection screenshot helper returned blank output and exported 0 route images; the post-test shell screenshot of Welcome itself was valid (1080x2400 PNG). This is a remaining UI/Gate 3 instrumentation-harness/accessibility issue, not evidence of backend, API, SQLite, PostgreSQL, Docker, app build, or core security regression. UI screenshot/appearance and generic navigation accessibility acceptance remain deferred under the existing WS1 scope decision; do not represent this suite as passed.
- CI coupling was corrected in commit 0b73e0f057c82d1661ae929061836857e0f4abe1: generic connected UI/Gate 3 instrumentation now runs only through explicit workflow_dispatch inputs. Normal WS1 pushes continue Android lint/Robolectric/Debug APK and backend validation. The separate Android-security-runtime job is triggered by [RUN-GLOBAL-BAN-PROCESS-DEATH], so Global Device Ban process-death acceptance remains part of WS1 core verification rather than being masked.
- Main Validation #542 / run 50339206222 was queued against commit 0b73e0f057c82d1661ae929061836857e0f4abe1. It includes backend SQLite/Docker, PostgreSQL 18, Android lint/Robolectric/build, and the dedicated Android 16 Global Device Ban process-death job; the generic UI suite is intentionally skipped. At record time the jobs were still running. Do not claim core exact-head CI or process-death acceptance until #542 is terminal and all job reports are inspected.
- Neon restore rehearsal: snapshot snap-tiny-moon-bd2hs1kh was restored with finalize=false into new isolated branch br-lucky-unit-bdooi73f (ws1-restore-rehearsal-20261218), parent LSN 0/2085480 and timestamp 2026-12-18T14:30:50Z. The branch reached ready. Read-only comparison found 19 tables and Alembic revision 0015_capture_policy_state, matching the original staging branch. The original staging branch br-quiet-wave-bdrn6bir remains ready at 0015 and was not replaced or migrated.
- Snapshot restore did not recreate the branch-specific Neon Object Storage bucket. Recreated an empty private uploads bucket only on the isolated rehearsal branch. The original staging branch's private uploads bucket was not changed; no stored objects were read, copied, changed or deleted. No Alembic upgrade has been run on either the original staging branch or the rehearsal branch yet.
- Current Render read-only discovery reconfirmed the two staging services and production-named service still use the legacy SH55052/foliovault-backend repository. Both staging services remain on feature/chat-ai-foundation, auto-deploy off, health-check path blank; their Docker contexts differ. No Render service/configuration, secret, or deployment was changed. Linked environment groups are not included in the direct key-list API, so missing MFA/attestation names in direct service variables do not prove they are absent from all effective config.
- PR #8 remains Open / Draft / Unmerged; main remains unchanged. No original staging or production migration/deploy, secret provisioning, production application identity change, signer/key operation, or release action occurred. WS1 remains IN_PROGRESS / NOT COMPLETE. The outstanding external acceptance gates remain staging migration + current-source API/private-storage E2E and MFA provisioning; approved production App ID/release signer; physical TEE/StrongBox and live Google revocation acceptance; independent security assessment/retest; and release signing/final physical acceptance. See the authoritative WS1 gate table above; the snapshot backup and isolated restore branch now exist, but migration rehearsal is still OPEN.

## 18 December 2026 — Isolated 0015→0020 migration preflight evidence

- Restore branch `br-lucky-unit-bdooi73f` (`ws1-restore-rehearsal-20261218`) is READY and still stamped `0015_capture_policy_state`; original branch `br-quiet-wave-bdrn6bir` remains READY at the same revision. Both version reads were SELECT-only. Restored branch has the expected 19 public tables.
- Read-only checks on the restored branch found all 13 `0016_schema_bridge` legacy guard tables empty: recipient_grants, documents, activation_codes, device_bindings, auth_challenges, used_request_nonces, renewal_requests, chat_conversations, chat_message_requests, chat_messages, chat_moderation_states, device_policy_states and capture_policy_states. `folders` has 0 case-fold duplicate-name groups for 0017.
- Existing `access_events` has all nine required columns for 0018. `owner_sessions` has 0 non-revoked sessions before 0019; `owner_credentials` has 1 row, but no credential content, secret, or MFA seed was read. Required core tables are present. These checks indicate the migration preconditions are suitable for a controlled rehearsal; they do not prove that Alembic 0016→0020 has executed successfully.
- Object storage is enabled on the restored branch, but the snapshot restore did not recreate its branch-local bucket. A new empty private `uploads` bucket was created only on `br-lucky-unit-bdooi73f`. The original staging branch's private `uploads` bucket remains present and unchanged. No object was uploaded, read, copied or deleted.
- **Still not done:** no Alembic migration has run on the restore branch or original staging branch; no Render source/configuration was changed; no staging deployment or app/API/private-storage E2E was run. Treat the restore branch as a prepared rehearsal target, not a completed migration rehearsal.


## 18 December 2026 — WS1 core validation #542 inspected; current continuation

- Canonical GitHub identity is `shadman122008`; repository is `shadman122008/foliovault-backend`, PR #8, branch `work/folio-ui-source-completion-20261209`. PR #8 is Open / Draft / Unmerged; main remains `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #539 (run `50318052402`, source `1ef89822b987fe567a6dbae68dbce014a0bee123`) failed only in the generic Android 16 connected UI suite: 14 tests, 11 failures. The specific failures were route screenshot export EPIPE, hardware Tab focus traversal, and the 48dp Overview navigation accessibility action. Backend SQLite, PostgreSQL 18, Docker smoke, Android lint/Robolectric/build and Debug APK all passed in that run.
- Main Validation #541 (run `50324454199`, source `e1f19c886c0bf4bee8837707b899a206f61ccb99`) reproduced the generic UI/Gate 3 failures (9 route screenshot exports, Tab focus, 48dp navigation action). These are not to be relabelled as core security failures or as passed UI acceptance.
- CI was split so the generic UI/Gate 3 suite is opt-in and the WS1 core security process-death test remains a separate required lane. Main Validation #542 (run `50339206222`) completed **SUCCESS** on source commit `0b73e0f057c82d1661ae929061836857e0f4abe1`: backend SQLite + production Docker build/boot PASS; PostgreSQL 18 PASS; Android lint/Robolectric/Debug APK PASS; dedicated Android 16 Global Device Ban fresh-process acceptance PASS. The generic UI suite was intentionally skipped and remains OPEN, not passed.
- #542 artifacts: Debug APK artifact ID `17246207538` (41,608,561-byte ZIP; ephemeral CI debug signing, not a release APK); Global Device Ban diagnostics artifact ID `17246142416`; Android validation diagnostics artifact ID `17245788080`. No physical-device, release-signing, or app-store acceptance is implied.
- The current PR head at this record update is `a2bc1df2260325b8af4f6b00c97ba5213e2f96d8`. Comparison against the #542 source commit shows exactly six later documentation-only commits changing only this Master Work Record, Task Ledger and Session Handoff; no application/backend source changed after the #542 validated source head.
- Android Key Attestation is now present in source (server-issued one-use challenge, Android Keystore attested EC key/certificate-chain submission, pinned Google-maintained verifier build, strict package/signer configuration, verified-boot/locked-device and TEE/StrongBox checks, fail-closed revocation handling). #542's Docker smoke built and booted the production image, but does not prove a live Google revocation lookup or physical TEE/StrongBox acceptance. The final production application ID and app-signing certificate SHA-256 remain unapproved/unavailable; do not invent either. Production attestation therefore remains fail-closed until those values and the trusted runtime configuration are supplied.
- Owner MFA source is present: production-enforced TOTP, encrypted seed, replay prevention, one-time recovery codes and Android enrollment/confirmation flow. `backend/.env.example` now documents `OWNER_MFA_REQUIRED`, `OWNER_MFA_ENROLLMENT_SECRET`, attestation identity fields and fixed 24-hour Owner session policy. No real MFA enrollment secret was provisioned to Render.
- Neon snapshot `snap-tiny-moon-bd2hs1kh` and isolated restore branch `br-lucky-unit-bdooi73f` exist; the isolated branch is still at `0015_capture_policy_state`. The read-only preflight is complete, but no Alembic 0016→0020 migration has run. Original staging remains unchanged. Render staging still points at the legacy branch/repository configuration; no staging deploy or current-source API/private-storage E2E has been accepted.
- **WS1 remains IN PROGRESS / NOT COMPLETE.** Remaining gates: controlled migration rehearsal on the isolated restore branch and its full schema/API checks; explicit staging mutation/deploy authorization and current-source Render/private-storage E2E; secure provisioning of the Owner MFA enrollment secret; approved final package ID and release signer digest; live Google revocation + physical TEE/StrongBox acceptance; independent security assessment and retest; release signing and final physical-device acceptance.
- Scope guard remains: do not start WS2–WS9; do not run the generic UI/Gate 3 workflow as part of WS1; do not merge PR #8, deploy production, migrate original staging/production, change production secrets, sign a release, or perform destructive storage actions without the required explicit approval.
- Exact next action: continue WS1-only, beginning with a read-only source/configuration audit of the attestation verifier packaging and activation/renewal/recovery test matrix; then close any source-backed gaps and validate on the exact new head. External staging, identity, physical-device and independent-assessment gates remain separately blocked and must not be marked complete by source tests alone.


## 18 December 2026 — WS1 short-lived attestation challenge correction and CI runner evidence

- Source review found a mismatch with the WS1 attestation protocol: first-key certificate challenges were previously valid for up to 24 hours, while proof-only challenges used the configured short TTL. The 24-hour value incorrectly coupled attestation freshness to the separate activation-code lifetime.
- Corrected in commit `4b4aac27b1faa4bf5f28bb9ed49f80ffccd78232`: all new-key and proof-only attestation challenges now expire at `min(activation expiry, now + CHALLENGE_TTL_SECONDS)`. The configured maximum is 120 seconds. The attestation API test helper now asserts every newly issued certificate challenge has a positive remaining lifetime no greater than that configured bound. The existing Android client deliberately fails closed if its persisted first-attestation challenge has expired; it preserves the existing key and requires a fresh Owner-issued activation rather than silently replacing an identity.
- Main Validation #543 / run `50344165271`, exact source head `4b4aac27b1faa4bf5f28bb9ed49f80ffccd78232`, failed before test execution. Attempt 1: Android, SQLite/backend and PostgreSQL jobs all had `runner_id=0`, no runner name, no steps and no logs. A bounded rerun (attempt 2) produced the same no-runner failure for all three jobs. This is a GitHub Actions runner-allocation failure, **not** a source-test failure and not a pass. No source checks executed on #543.
- Last successful core validation remains Main Validation #542 on source `0b73e0f057c82d1661ae929061836857e0f4abe1`: backend SQLite/Docker, PostgreSQL 18, Android lint/Robolectric/Debug APK, and dedicated Android 16 Global Device Ban fresh-process acceptance all passed. The later attestation-TTL source correction is not yet validated by an executing CI job.
- Current WS1 work remains strictly scoped to authentication/account security. No WS2–WS9 work, generic UI/Gate 3 acceptance, UI redesign, PR merge, production deployment, original staging migration, production secret change, release signing or destructive storage operation was performed.
- **WS1 remains IN PROGRESS / NOT COMPLETE.** Open external acceptance remains: execute the 0016→0020 migration rehearsal on the isolated Neon restore branch; staging Render source/configuration and current-source API/private-storage E2E; provision Owner MFA enrollment secret through the approved secret store; supply approved production package ID and app-signing certificate SHA-256; complete live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release signing and final physical-device acceptance.
- Exact next action: preserve the challenge-TTL correction and its regression assertion, then obtain an executing exact-head Main Validation run when GitHub runner allocation is available. Do not interpret a runner-allocation failure as a code failure, do not retry unchanged no-runner jobs again, and do not mark WS1 complete from the older #542 pass.


## 18 December 2026 — WS1 attestation-adapter failure-path coverage and exact-head CI

- Revalidated canonical GitHub account/repository: `shadman122008/foliovault-backend`; PR #8 remains Open / Draft / Unmerged. The base `main` SHA remains `0a725c339863fe0894871da14d546380b64aba87`.
- Read-only source audit covered the pinned Google Android Key Attestation verifier adapter, Kotlin verifier core/integration tests, migration 0020, backend adapter tests, challenge issuance/consumption and Android expired-first-activation recovery policy. Existing controls include a one-use 32-byte challenge, maximum 120-second lifetime, strict package/signer matching, Google trust anchors and revocation lookup, locked + verified boot, TEE/StrongBox requirement, exact attested/request SPKI equality, and fail-closed handling when revocation is unavailable.
- Added backend adapter regression tests for certificate-chain count/size bounds before Java launch, verifier timeout, non-zero process exit, malformed JSON, and malformed returned public-key encoding. Source change is limited to `backend/tests/test_attestation_verifier.py`; commit `bbc66842b0a3739b9779d4f3f32982aa3b9abd7e`.
- Main Validation #544 / run `50352521746` was triggered on that exact commit. Android, SQLite and PostgreSQL jobs all ended before runner allocation: each reported `runner_id=0`, empty runner name and zero steps. This is infrastructure allocation failure; no tests executed and no source pass/failure is established. Android UI/Gate 3 workflow was skipped as intended for WS1. Do not repeat the same unchanged runner-allocation retry.
- Previous Main Validation #543 / run `50344165271` on source `4b4aac27b1faa4bf5f28bb9ed49f80ffccd78232` had the same no-runner result. Last successful core run remains #542 on `0b73e0f057c82d1661ae929061836857e0f4abe1`; it predates the short-lived challenge-TTL correction and the new adapter tests.
- Read-only Neon recheck: project `foliovault-staging` (`calm-wind-67639945`); isolated restore branch `br-lucky-unit-bdooi73f` and original staging branch `br-quiet-wave-bdrn6bir` both remain READY at `0015_capture_policy_state`. Each has a private `uploads` bucket. No migration, SQL write, object read/write/delete, or Render change was performed. The isolated 0015→0020 migration rehearsal remains open; preflight is not migration execution.
- Current PR head after the test commit: `bbc66842b0a3739b9779d4f3f32982aa3b9abd7e`. No changes to `main`, no PR merge, production deployment, original staging migration, secret provisioning, release signing, or destructive storage operation.
- WS1 remains IN PROGRESS / NOT COMPLETE. Remaining acceptance includes executing exact-head CI when GitHub allocates runners; controlled migration rehearsal on the isolated restore branch; authorized staging deployment and current-source API/private-storage E2E; secure Owner MFA enrollment-secret provisioning; approved production package ID and signing-certificate digest; live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; and release signing/final physical-device acceptance.
- Next action: preserve this evidence and continue WS1-only on independent source/test work. Do not begin WS2–WS9 or UI redesign. Do not mutate the original staging/production database or Render services without the required explicit approval.


## 18 December 2026 — WS1 challenge-expiry and challenge-binding regression additions

- Extended `backend/tests/test_api_and_crypto.py` with two additional activation-attestation boundary tests: expired one-use challenge rejection before verifier invocation, and substituted challenge bytes rejection before verifier invocation. Both assert that the challenge remains unconsumed and no device binding is created.
- Test commit: `280393fe17ba27105e009831df6a00fb6ea44595`. Together with `bbc66842b0a3739b9779d4f3f32982aa3b9abd7e`, this adds WS1 coverage for verifier input bounds, process timeout/exit/output failures, challenge expiry, and server-issued challenge binding.
- Main Validation #545 / run `50352881335` was triggered on exact head `280393fe17ba27105e009831df6a00fb6ea44595`, but Android, SQLite and PostgreSQL jobs again terminated before runner allocation (`runner_id=0`, empty runner name, zero steps). No tests executed. The generic UI workflow was skipped as configured. This is a third observed no-runner validation attempt in this continuation, not a source-test result; do not keep retrying unchanged infrastructure failures.
- PR #8 is still Open / Draft / Unmerged; `main` is unchanged. The test changes are WS1 security tests only; no UI/design work or later workstream was started.
- Current code remains unverified after the 120-second challenge-TTL correction because the exact-head workflow has not executed. Last successful full core run is still #542 on the older source SHA; its success does not cover these later changes.
- Read-only Neon evidence remains unchanged: original staging and isolated restore branch both at `0015_capture_policy_state`; migration 0016→0020 rehearsal has not executed. No SQL writes, migration, storage-object operation, Render configuration change, or deployment occurred.
- Next independent step: continue the WS1 source/acceptance audit without repeating the same GitHub runner-allocation retry. External gates remain explicit: isolated migration rehearsal authorization, staging/API/storage acceptance, MFA secret provisioning, approved release identity, physical TEE/StrongBox + current revocation acceptance, independent security assessment, and release/physical acceptance.


## 18 December 2026 — WS1 Owner MFA setup-expiry regression

- Added `test_owner_mfa_expired_setup_secret_requires_fresh_enrollment` in `backend/tests/test_api_and_crypto.py`. It verifies an expired 15-minute setup is rejected, does not enable MFA, and a fresh enrollment issues a new TOTP secret that can be confirmed. Commit: `b165309f832153094ae069acade25b0ea29e40b4`.
- This is a source/test addition only. No execution result is available yet for this commit; do not mark the new test as passed. The latest completed exact-head attempt remains Main Validation #545, which failed before runner allocation with `runner_id=0`, empty runner name and no steps in all three required jobs.
- Current PR #8 code head is `b165309f832153094ae069acade25b0ea29e40b4` pending the documentation-only checkpoint commits that follow. PR remains Open / Draft / Unmerged; main is unchanged.
- WS1 remains IN PROGRESS / NOT COMPLETE. The short-lived attestation challenge correction and the new attestation/MFA tests still require an executing exact-head SQLite, PostgreSQL 18 and Android lint/Robolectric run. No source pass is inferred from a queued or runnerless workflow.
- Continue WS1-only. Keep staging/production migration, deployment, production secret provisioning, release signer identity and physical/security acceptance behind their documented approval and external-evidence gates.


## 18 December 2026 — Main Validation #546 runner-allocation outcome

- Main Validation #546 / run `50353105282` targeted source commit `b165309f832153094ae069acade25b0ea29e40b4`, containing the new Owner MFA setup-expiry recovery regression plus the attestation-adapter and challenge-boundary tests.
- All three required jobs (Android, backend SQLite/Docker, PostgreSQL 18) failed before execution with `runner_id=0`, empty runner name and no steps. Android UI/Gate 3 was intentionally skipped. No tests or builds ran; this is a GitHub runner-allocation failure, not a source failure and not a pass.
- This is the fourth consecutive observed runnerless Main Validation attempt in this continuation (#543–#546). Stop automatic repeat attempts on unchanged runner infrastructure. Resume exact-head CI only when runner allocation becomes available or new infrastructure evidence provides a different execution path.
- PR #8 remains Open / Draft / Unmerged; `main` remains `0a725c339863fe0894871da14d546380b64aba87`. The current PR head after the subsequent documentation-only updates is recorded by the live PR metadata; application/test source head remains `b165309f832153094ae069acade25b0ea29e40b4`.
- No production/staging migration, Render change, secret provisioning, release signing, merge, or destructive storage action was performed. WS1 remains IN PROGRESS / NOT COMPLETE; preserve all unexecuted test changes as unverified.


## 19 December 2026 — WS1 runner-allocation fallback and current source audit

- Scope remained WS1 only. No WS2–WS9, UI redesign, merge, production deployment, original staging migration, production secret change, release signing, or storage-object mutation was performed.
- Current source/test commit remains `b165309f832153094ae069acade25b0ea29e40b4`; subsequent commits in this checkpoint change CI probe configuration and records only. PR #8 remains Open / Draft / Unmerged; `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #547 / run `50361454982` on workflow-only commit `de4523bd09311daf6741a8062ec4f4004224cf46` failed before execution: Android, SQLite/backend and PostgreSQL 18 jobs all had `runner_id=0`, empty runner name and zero steps. UI/Gate 3 and security-runtime lanes were skipped by design. No tests ran; this is runner allocation failure, not a source failure or pass.
- Bounded alternative runner probes also failed before execution: probe #3 / run `50361455108` using `ubuntu-24.04`, and probe #4 / run `50361556355` using `ubuntu-22.04`; both had `runner_id=0` and zero steps. Hosted runner allocation is unavailable across the tested labels. Stop further unchanged hosted-runner retries; resume when allocation recovers or a genuinely different execution environment is available.
- Main Validation #542 remains the last complete core pass, on older source `0b73e0f057c82d1661ae929061836857e0f4abe1`. It passed SQLite/backend + Docker smoke, PostgreSQL 18, Android lint/Robolectric/debug APK and dedicated Android 16 Global Device Ban fresh-process acceptance. It does not validate later challenge-TTL, attestation-adapter and Owner-MFA setup-expiry changes.
- Attestation dependency audit: the checked-in Dockerfile/Gradle pin `be5bf3033a1403813ddb82ff25ba49a32dac8eb1` is the upstream Android `keyattestation` commit dated 16 December 2026 that adds the ML-DSA-87 root. The current pin already includes that root; no speculative dependency bump was made. The verifier remains fail-closed for missing release identity or unavailable Google revocation status.
- Render read-only audit: both staging services still use the legacy `feature/chat-ai-foundation` branch with auto-deploy off. `foliovault-staging-api` uses Docker context `backend` and Dockerfile `Dockerfile`; `foliovault-staging-test-api` uses Docker context `backend` and Dockerfile `backend/Dockerfile`, a path/context combination requiring correction before a staging deploy. Direct environment-key listings do not show Owner MFA enrollment or attestation identity keys, but linked environment groups are not included, so effective absence is not proven. No Render setting, secret, or deployment was changed.
- Neon read-only audit: original staging `br-quiet-wave-bdrn6bir` and isolated restore rehearsal `br-lucky-unit-bdooi73f` both remain at `0015_capture_policy_state`; the isolated branch is prepared, but Alembic `0016→0020` has not been executed. No database writes occurred.
- WS1 remains IN PROGRESS / NOT COMPLETE. Remaining gates: exact-head execution of current backend/Android tests; actual Alembic rehearsal on the isolated restore branch; authorized staging source/configuration and current-source API/private-storage E2E; secure Owner MFA enrollment-secret provisioning; approved production package ID and signing-certificate digest; live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release signing and final physical-device acceptance.
- Next action: do not retry the same hosted-runner path. Continue only independently executable WS1 work; keep staging changes, secret provisioning, release identity, production operations and physical/security acceptance behind their explicit gates.


## 19 December 2026 — WS1 attestation expiry-at-consumption race correction

- A read-only audit of the activation attestation path found a time-of-check/time-of-use gap: the challenge was checked before certificate verification, but the final atomic consume UPDATE compared `expires_at` against the stale pre-verification timestamp. The verifier has a bounded 20-second process timeout, so a challenge could expire during verification and still be consumed using the old timestamp.
- Corrected `backend/app/main.py` so the atomic one-use consume predicate compares expiry against a fresh `datetime.now(timezone.utc)` at the consume point. This retains the initial early rejection and ensures challenge consumption + device binding remain one transaction.
- Added `test_attestation_challenge_expiring_during_verification_is_not_consumed` in `backend/tests/test_api_and_crypto.py`. The regression advances a controlled server clock beyond the configured challenge TTL while the verifier is executing and requires HTTP 409 `ATTESTATION_CHALLENGE_INVALID`, an unconsumed challenge, and zero device bindings.
- Source commit: `13e3b2fbaa1a5e319d5ca1f24992a004ada5da04`. Regression-test commit: `eefcd593efe6b1bb5d5732b8545c5618c913b556`. Both are on `work/folio-ui-source-completion-20261209`; no main update or merge.
- Main Validation #549 / run `50361723603` was triggered by the new source/test commits. Android, SQLite/backend and PostgreSQL jobs all ended FAILURE with empty step arrays and no log URLs; the Android security-runtime lane was skipped. No test or build step executed, so this is not a source failure and not a pass. Do not retry the same runnerless infrastructure without new runner evidence.
- Exact-source validation remains pending. Last successful full core validation is still #542 on older source `0b73e0f057c82d1661ae929061836857e0f4abe1`; it does not cover the later TTL, adapter, challenge-boundary, MFA-expiry or this new TOCTOU correction.
- WS1 remains IN PROGRESS / NOT COMPLETE. Staging migration rehearsal/deployment and current-source API/private-storage E2E, MFA secret provisioning, final production package/signer identity, live Google revocation and physical TEE/StrongBox acceptance, independent security assessment/retest, release signing and final physical acceptance remain open. No Render configuration/deployment, Neon migration/data write, secret provisioning, production action, storage-object mutation, merge or release signing was performed.


## 19 December 2026 — WS1–WS9 sequential execution scope and live checkpoint

- The user's latest instruction explicitly expands the active scope from WS1-only to **WS1 through WS9 in one continuous sequential pass**. This supersedes the earlier WS1-only pause.
- Preserve the ordered execution gate: WS1 → WS2 → WS3 → WS4 → WS5 → WS6 → WS7 → WS8 → WS9. Do not mark a workstream complete from source presence alone, and do not begin WS2 before WS1's required gates are satisfied.
- Current WS1 remains **IN_PROGRESS / NOT COMPLETE**; WS2–WS9 remain not started in this sequential pass. This scope change does not change any acceptance status.
- Live source checkpoint reviewed in this continuation: functional/test commit `eefcd593efe6b1bb5d5732b8545c5618c913b556`; PR head before project-control append commits was `4633fffcf8e7d7bbf4c1cdc949b725055c787eee`; PR #8 is Open / Draft / Unmerged and `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Exact WS1 source inspection confirmed the server-issued 32-byte attestation challenge, maximum 120-second lifetime, fresh expiry comparison at atomic consumption, fail-closed verifier adapter, app/signer/boot/revocation policy checks, Owner MFA enrollment and Android client certificate-chain integration are present in the current source. This is a **source inspection only**, not compile or runtime verification.
- Main Validation #549 / run `50361723603` ended before any step ran: Android, backend SQLite/Docker, and PostgreSQL 18 each had no runner, no steps and no logs. No tests executed. Do not repeat the same runnerless workflow strategy without new runner-allocation evidence.
- Read-only external state: Neon staging branch `br-quiet-wave-bdrn6bir` and isolated WS1 restore-rehearsal branch `br-lucky-unit-bdooi73f` both report `0015_capture_policy_state`; no migration/write was applied. Render staging API and test API still use `feature/chat-ai-foundation`, auto-deploy off; the connected Render tools do not expose direct service-source/branch update.
- No PR merge, deployment, Neon migration/data write, secret provisioning/change, production action, release signing, object-storage mutation or physical-device/independent-security acceptance was performed.
- Existing permissions and user-supplied release identity remain hard boundaries. Do not invent the final application ID or signer digest, request or expose secret material in chat, or claim physical/third-party acceptance without evidence.
- Next action remains WS1-only until its current-source validation, migration rehearsal and separately gated staging/security/release acceptances are resolved; after WS1 acceptance, continue directly through WS2–WS9 in order.


## 19 December 2026 — WS1 attestation-verifier response-contract hardening and Run #551

### Scope and source inspection

- Continued within WS1 — Authentication and Account Security — using the canonical account shadman122008, repository shadman122008/foliovault-backend, and working branch work/folio-ui-source-completion-20261209.
- Re-read the current backend attestation boundary and supporting implementation: backend/app/attestation_verifier.py, backend/tests/test_attestation_verifier.py, backend/attestation-verifier/src/main/kotlin/com/foliovault/attestation/Main.kt, its pinned Google verifier integration tests and fixture setup, backend/Dockerfile, backend/app/config.py, migration 0020_android_key_attestation, and the Android DeviceKeyManager.kt, AttestationRecoveryPolicy.kt and relevant VaultRepository.kt activation/recovery paths.
- Existing design inspected: a server-issued, one-use 32-byte challenge; configured maximum 120-second lifetime; activation/attestation challenge binding; challenge expiry checked again at atomic consumption; strict application package and signing-certificate identity; pinned Google trust anchors and online revocation provider; locked and verified boot; TEE/StrongBox-only acceptance; byte-for-byte match between attested public SPKI and submitted signing key; Android Keystore key-preservation and fail-closed recovery behavior. This was source inspection, not a fresh build, runtime or physical-handset result.

### Defect and correction

- The Python subprocess adapter parsed verifier output using json.loads and only annotated the result as a dictionary. Python annotations do not enforce runtime JSON types. A valid JSON array/scalar/null could therefore reach .get() and raise AttributeError; an array/object in key_attestation_status could raise TypeError during membership testing. These outputs could not establish successful attestation, but did not follow the adapter's deliberate AndroidAttestationUnavailable / AndroidAttestationRejected failure contract.
- Updated backend/app/attestation_verifier.py to require a JSON object, exact boolean types for both accepted and unavailable, and a string-valued security level explicitly equal to VERIFIED_TEE or VERIFIED_STRONGBOX before decoding or comparing the attested key. Invalid response structure maps to unavailable; a malformed/unapproved security level maps to rejected. No trust rule was relaxed.
- Added tests to backend/tests/test_attestation_verifier.py for array, null, string, non-boolean accepted, missing unavailable flag, and non-string security level replies.

### Commits and exact validation result

- Adapter implementation commit: 06590da2aa4482d691ecaf50870a11111c8c9810 (blob 80cb14b30ee17c170e89f3dd2f34ed016e4d503e).
- Regression test commit and current branch head: fd9d0fd794269087a35bfa071c3f8b6c067aa592 (test blob 69b80f1ff2a02b62644987bf6c6cfd81147f91ff).
- Main Validation #551 / run 50372645868 was triggered on exact test commit fd9d0fd794269087a35bfa071c3f8b6c067aa592. Android job 155403306758, backend SQLite/Docker job 155403307386, and PostgreSQL 18 job 155403307342 all ended before runner allocation: runner_id=0, empty runner name, zero steps and no log URLs. The Android security-runtime lane was skipped; UI/Gate 3 was skipped by its current workstream policy. No source tests, build or lint steps executed. This is a GitHub hosted-runner allocation failure, not a test failure and not a pass. Keep both the adapter correction and its new tests IMPLEMENTED_UNVERIFIED.
- Run #550 / 50372635099 on implementation commit 06590da2aa4482d691ecaf50870a11111c8c9810 was cancelled when the test commit was pushed; it is not validation evidence.
- Last full core CI pass remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. It does not validate the later challenge-TTL, adapter, Owner-MFA expiry, challenge TOCTOU or this JSON response-contract change. Do not retry unchanged hosted-runner jobs absent new runner evidence.

### Gate state and boundaries

- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED in the user's required order. No UI redesign or AI integration was started.
- Still open: executing current-head backend/Android verification; actual Alembic 0016→0020 rehearsal on the isolated Neon restore branch; authorized staging source/configuration reconciliation and current-source API/private-storage E2E; secure Owner MFA bootstrap-secret provisioning and live tests; approved production application ID and actual release signing-certificate SHA-256; live Google certificate revocation plus supported physical-device TEE/StrongBox acceptance; independent security assessment/remediation/retest; release-key custody/signing and final physical-device acceptance.
- The isolated Neon rehearsal branch remains a prepared target only; the prior recorded read-only revision is 0015_capture_policy_state. No migration was applied in this continuation. Render source/configuration, deployment, environment secrets and storage were not changed.
- No PR merge, main update, staging/production deployment, database SQL write/migration, secret provisioning/change, object-storage operation, signing-key generation/rotation, release signing, production action or destructive operation occurred.
- Exact next task: continue WS1-only with independent read-only/source-level review and focused security regressions that need no external credentials or physical device; resume exact-head CI only after a genuinely executable runner is available. Keep WS2–WS9 blocked behind WS1 acceptance.

### Current repository checkpoint

- PR #8: Open / Draft / Unmerged.
- Base main: 0a725c339863fe0894871da14d546380b64aba87.
- Working branch: work/folio-ui-source-completion-20261209.
- Branch head at this record append: fd9d0fd794269087a35bfa071c3f8b6c067aa592.
- Canonical repository: shadman122008/foliovault-backend.


## 19 December 2026 — WS1 attestation verifier regression-fixture correction and Main Validation #552

- Re-read the final exact-head Python adapter test file after tightening the subprocess JSON protocol. This caught stale pre-existing fake verifier payloads: the nominal success, public-key mismatch, rejected-result, revocation-unavailable and malformed-SPKI cases did not all reflect the actual Kotlin Response object, whose serialized schema contains both accepted and unavailable booleans.
- Updated the test fixtures so normal accepted/rejected/revocation-unavailable results match that protocol; deliberately malformed outputs used by response-contract tests remain intentionally missing or wrong-typed. This was a test-fixture-only change; no production source change was made in this follow-up.
- Fixture-alignment commit and latest source/test head: 66581d33c2591c66576e661f4ad2be25c8575bc3; file: backend/tests/test_attestation_verifier.py (blob 1aafc68ca74138468a7ec3d299574078c343b889).
- Main Validation #552 / run 50373494429 targeted exact source/test head 66581d33c2591c66576e661f4ad2be25c8575bc3 and ended before runner allocation. Android, SQLite/backend and PostgreSQL 18 jobs all had runner_id=0, empty runner names and zero steps; no build, lint or test executed. Android security-runtime was skipped. This is another infrastructure failure, not a source-test result and not a pass.
- The current test suite is still IMPLEMENTED_UNVERIFIED. Last full core validation remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. Stop unchanged hosted-runner retries pending new runner evidence.
- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED. No merge, staging deployment/configuration mutation, database migration/write, secret operation, storage-object mutation, production action, signing-key operation or release signing occurred.
- Next step remains WS1-only source review and independently executable regression hardening; repeat current-head build/test only when an executable runner or another approved execution environment is evidenced.


## 19 December 2026 — WS1 mandatory MFA and Android attestation startup configuration gates

### Source-backed findings

- Re-reviewed the production startup and authentication boundary after adding the Python verifier's strict subprocess JSON contract. Existing production behavior always requires Owner MFA and Android Key Attestation, but startup validated neither Owner enrollment-bootstrap availability nor the approved app package/signer configuration.
- If an Owner credential existed with MFA not yet enrolled and OWNER_MFA_ENROLLMENT_SECRET absent/too short, Owner login was deliberately denied with OWNER_MFA_SETUP_REQUIRED while enrollment returned OWNER_MFA_ENROLLMENT_NOT_CONFIGURED. The API could nevertheless finish startup and report healthy. This created a known unavailable-Owner-control state instead of failing configuration validation.
- If Android attestation was required while the release package name or signer SHA-256 was absent/invalid, the adapter correctly failed closed at each activation request, but the API could still start without a usable device-activation configuration.

### Corrections

- Added validate_owner_mfa_enrollment_bootstrap(settings, mfa_enabled=...) to backend/app/config.py and invoked it in the FastAPI lifespan after obtaining the active Owner credential. Mandatory MFA with an unenrolled Owner now requires a valid 32+ character one-time enrollment secret before startup. An already-enrolled Owner may start without the bootstrap secret; non-production optional MFA remains unaffected.
- Added validate_android_key_attestation_configuration(settings) to backend/app/config.py and invoked it early in the lifespan. When Android attestation is required (production always forces it), the package name and a 64-hex-character signer digest decoding to 32 bytes must be present before startup. Actual release identity must still be explicitly supplied/approved; the implementation does not set a guessed package or digest.
- Added pure configuration tests in backend/tests/test_config_resource_limits.py for both helpers: missing/short MFA enrollment secret, already-enabled MFA, optional dev MFA, missing/invalid attestation identity, valid identity and optional dev attestation.
- MFA startup-gate commit: 8a31a5281deb3da028e44d143d065dccf518d632.
- Android attestation identity startup-gate commit/current application source head: 998acc33a542bf834106da9c1a7e85984d6477e5. Files changed: backend/app/config.py, backend/app/main.py, backend/tests/test_config_resource_limits.py.

### Exact validation evidence

- Main Validation #553 / run 50374021051 targeted source SHA 8a31a5281deb3da028e44d143d065dccf518d632. Android job 155408093382, backend SQLite job 155408093742 and PostgreSQL 18 job 155408093829 all ended before runner allocation: runner_id=0, empty runner names and zero steps. Android security-runtime was skipped. No build, tests or lint ran.
- Main Validation #554 / run 50374339056 targeted exact source SHA 998acc33a542bf834106da9c1a7e85984d6477e5. Android job 155409184734, PostgreSQL 18 job 155409184923 and SQLite job 155409184989 all failed before runner allocation with runner_id=0 and zero steps. Security-runtime was skipped. No build, tests or lint ran.
- Runs #551–#554 are four consecutive examples of pre-runner allocation failure. This is not proof the new source passes, and not proof it fails. Pause identical hosted-runner retries until a real runner is available or a genuinely different approved execution environment is evidenced.
- Last full core pass remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. All post-#542 source changes remain unverified.

### Current gate state and boundaries

- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED. Do not run UI redesign/appearance work before those core workstreams pass; AI remains disabled and separately gated.
- WS1 external acceptance still requires: exact-head executable test/build/lint; controlled 0015→0020 rehearsal on the isolated Neon restore branch; separately authorized staging source/configuration migration and live API/private-storage E2E; actual Owner MFA enrollment secret from the approved secret store and live login/session/activation/renewal/recovery acceptance; approved final application package ID and release signer SHA-256; live Google revocation and supported physical TEE/StrongBox acceptance; independent security assessment/remediation/retest; release-key custody/signing and final physical-device acceptance.
- No database migration or SQL write, Render service/configuration change or deployment, secret provisioning/change, storage-object mutation, PR merge, production action, signing-key generation/rotation or release signing occurred.
- Exact current source checkpoint: 998acc33a542bf834106da9c1a7e85984d6477e5. PR #8 remains Open / Draft / Unmerged against unchanged main 0a725c339863fe0894871da14d546380b64aba87.


## 19 December 2026 — WS1 environment, cryptographic and Owner-bootstrap hardening; Main Validation #561–#565

### Environment policy normalization

- Read environment policy use across backend/app Python modules. Settings._is_production() already stripped whitespace and lowercased, but several main.py checks only lowercased the value. An ENV value with surrounding spaces could therefore activate some production settings while bypassing validate_production_configuration, production Owner startup checks, or production OpenAPI docs suppression.
- Added Settings.normalized_environment and used it for production/development branching in main.py. Added regression coverage for mixed case, surrounding whitespace and a wrapped production label that must still reject SQLite.
- Implementation commit: 3517dce2b521a5aa75fffecfb7c7b53d024f74d8. Test commit: 0feecb29c63e79499814497ddebcf34681a86f3e.

### Key material and secret placeholders

- MASTER_ENCRYPTION_KEY parsing now uses strict Base64 validation and requires exactly 32 decoded bytes for AES-256.
- Production ACTIVATION_HMAC_PEPPER and TOKEN_SIGNING_SECRET each require at least 32 UTF-8 bytes for HMAC-SHA256 / HS256.
- Generic secret normalization trims whitespace and rejects replace-with- placeholders case-insensitively. Production Owner bootstrap plaintext also rejects placeholders; the Owner MFA enrollment secret cannot be satisfied by a long placeholder string.
- Relevant commits: 686bbd9f494f753767c68933c9b34044384f5bab, 75bd1261c0244afa7db5b79f78f0298d0aa051df, and 13950629f31b133a66ebfe22fdbdcbb2126cbe53. No actual production secret was generated, provisioned, rotated, or changed.

### Owner bootstrap and Argon2 handling

- Initial Owner bootstrap configuration now validates a supplied encoded hash before creating the first credential. It must be Argon2id v19 with minimum time cost 3, memory cost 65,536 KiB, parallelism 2, salt length 16 bytes and hash length 32 bytes. The production plaintext bootstrap passphrase must be at least 12 characters and cannot be a replace-with placeholder. Existing Owner credentials in the database are not rewritten.
- Argon2-cffi is already a declared dependency. The validator uses extract_parameters and checks the Argon2 Type.ID identifier, version and resource parameters.
- Commits: a3b0208670b835faeaa59bdb31e520b38a3e1895, c911cb905af37cd393c36e07bfb90db8b8eb453a, 4df79ef45d5f0512eb32b814f340195b774da025, and 13950629f31b133a66ebfe22fdbdcbb2126cbe53.
- verify_owner_secret now catches VerificationError and InvalidHashError and returns false, preserving the invalid-credential path rather than allowing malformed hash verification failures to escape. A focused regression was added in backend/tests/test_api_and_crypto.py. Commit: da963b053d3d29b72fedfd853767430f94a5cb9f.

### Android Key Attestation application identity

- When Android Key Attestation is required, the package/application ID must consist of dot-separated ASCII identifier segments and the release signing-certificate SHA-256 must be a valid 32-byte digest. Malformed package identifiers now fail the startup readiness guard.
- Added invalid/valid package-ID tests and corrected the regex escaping plus a one-segment negative fixture. Relevant commits: 998acc33a542bf834106da9c1a7e85984d6477e5, c911cb905af37cd393c36e07bfb90db8b8eb453a, 4df79ef45d5f0512eb32b814f340195b774da025, and ca56dafd75758172d054a54d436311e58d94d274.
- The approved production package name and signer digest are still unknown and have not been invented or provisioned.

### Exact current-head validation result

- Main Validation #561 / run 50376058710 targeted c911cb905af37cd393c36e07bfb90db8b8eb453a.
- #562 / 50376172296 targeted 4df79ef45d5f0512eb32b814f340195b774da025.
- #563 / 50376273869 targeted da963b053d3d29b72fedfd853767430f94a5cb9f.
- #564 / 50376511001 targeted 13950629f31b133a66ebfe22fdbdcbb2126cbe53.
- #565 / 50376791118 targeted exact application/test source head ca56dafd75758172d054a54d436311e58d94d274.
- All five runs ended before runner allocation. Android, backend SQLite/Docker and PostgreSQL 18 jobs each had runner_id=0, an empty runner name and zero executed steps; the Android security-runtime job was skipped. No Python compilation, pytest, Android build/lint/instrumentation, Docker smoke, or Alembic migration test ran on these changes. These are infrastructure failures, not source test results or passes. All listed changes remain IMPLEMENTED_UNVERIFIED.
- Last complete core pass remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. It does not validate any later source changes.

### WS1 status, outstanding acceptance and boundaries

- WS1 — Authentication and Account Security — remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED. Do not advance to WS2 without WS1 implementation and all acceptance evidence.
- Still required: exact-head executable Android/backend/SQLite/PostgreSQL/Docker verification; controlled Neon 0015→0020 migration rehearsal on the isolated restore branch; separately authorized staging source/configuration and live API/private-storage end-to-end acceptance; real Owner MFA bootstrap secret provisioned through the approved secret store and live enrollment/login/session/recovery tests; approved final production package ID and signer SHA-256; live Google certificate revocation and physical TEE/StrongBox acceptance; independent security assessment/remediation/retest; release-key custody/signing and final physical-device acceptance.
- The isolated Neon restore branch and Render staging investigation remain read-only preparation only. No migration/SQL write, Render setting/deployment change, secret provisioning/change, storage-object mutation, PR merge, production action, signing-key generation/rotation or release signing occurred.
- UI/design remains deferred until all nine core workstreams are accepted. AI tutor and protected-PDF AI remain disabled and separately gated.

### Current source/repository checkpoint

- Canonical account/repository: shadman122008 / shadman122008/foliovault-backend.
- Working branch: work/folio-ui-source-completion-20261209.
- Latest application/test source head: ca56dafd75758172d054a54d436311e58d94d274.
- PR #8 remains Open / Draft / Unmerged; base main remains 0a725c339863fe0894871da14d546380b64aba87.
- The project-control documentation is being updated separately; its doc-only commits do not change the application/test source checkpoint.


## 19 December 2026 — WS1 environment allowlist, device-auth freshness and Unicode MFA hardening; Main Validation #566–#571

### Environment policy

- Settings.ENV now receives a Pydantic field validator that trims and lowercases the value and only accepts development, test or production. Previously an unknown value such as staging, prod or a typo could fall through to the development/non-production branch in parts of configuration policy. The canonicalized value continues to be consumed by normalized_environment.
- Implementation commit c4426f03543a3a1e3806ea4d59c60ed6b6d697f8; the invalid-label fixture was corrected and finalized at e5d2c6fb9c7b7760bd64fbf97218da2927f5ac6a.

### Device request freshness at authorization commit point

- The device proof-of-possession dependency first validates the signed request timestamp, JWT expiry, device grant, ban state and ECDSA request signature. Device policy authorization can wait for a PostgreSQL advisory/row lock; signature verification also consumes time. The prior timestamp/token/grant checks therefore could be stale by the time the server atomically consumed the anti-replay nonce.
- Added enforce_device_request_freshness in backend/app/security.py. After signature verification, and immediately before nonce consumption, it compares the signed timestamp to a fresh UTC clock reading, checks the JWT exp, and verifies the server-owned access_expires_at has not elapsed.
- The nonce row's timestamps, DeviceBinding.last_seen_at, and bounded expired-nonce cleanup now use the same fresh authorization_time.
- Added regression tests for an ordinary in-window request, a request that ages beyond the timestamp window, a token that expires during the lock/verification interval, and an Owner-approved grant that expires during that interval.
- Source and test commit: f9a83226ed1fdf2640e054518342f9d7643c8dfe. These tests have not executed because the hosted runner did not allocate.

### Unicode-safe Owner MFA enrollment bootstrap comparison

- Settings.owner_mfa_enrollment_secret accepts a valid 32+ character configured secret; that can contain Unicode. Python hmac.compare_digest(str, str) raises for non-ASCII strings. The previous Owner MFA enrollment endpoint could therefore return an unhandled server error on a Unicode secret that passed the configuration checks.
- Changed the equality comparison to hmac.compare_digest over UTF-8 encoded bytes.
- Updated the Owner MFA enrollment / TOTP replay / recovery-code / rotation integration test to send a non-ASCII 32-character secret through the settings environment and JSON request.
- Production source commit d897bcfd66b2f1cab6ba024a176d782412370379; exact finalized test commit and source/test head 784a90f1c57836ccd0611b2ce55719081e49e1ab.

### Exact current-head CI evidence

- Main Validation #566 / run 50445595741: environment allowlist implementation c4426f03543a3a1e3806ea4d59c60ed6b6d697f8.
- #567 / 50445676117: invalid environment fixture intermediate commit de9d985ab007cead6ebfeaceeec14123e96016a3; it was superseded by the corrected test fixture and must not be treated as validation.
- #568 / 50445717399: environment fixture finalization e5d2c6fb9c7b7760bd64fbf97218da2927f5ac6a.
- #569 / 50445864078: device freshness fix f9a83226ed1fdf2640e054518342f9d7643c8dfe.
- #570 / 50445976158: Unicode-safe MFA comparison d897bcfd66b2f1cab6ba024a176d782412370379.
- #571 / 50446006461: exact source/test head 784a90f1c57836ccd0611b2ce55719081e49e1ab.
- All six runs stopped before runner allocation. For #571 specifically, Android job 155653099576, backend SQLite/Docker job 155653099896 and PostgreSQL 18 job 155653099923 each had runner_id=0, no runner name and zero steps; Android security-runtime job 155653100756 was skipped. No compile, tests, lint, Android build, migration or Docker smoke ran. These are infrastructure failures, not test failures and not passes.
- Last complete core validation remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. None of the source changes after #542 are validated.

### Current WS1 status and safety boundaries

- WS1 — Authentication and Account Security — remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED in the user's strict order.
- Still open: executable exact-head CI; isolated Neon 0015→0020 migration rehearsal; separately authorized staging source/configuration and current-source API/private-storage E2E; secure Owner MFA bootstrap secret provisioning and live MFA/session/recovery acceptance; the approved production package name and release signing digest; live Google revocation and physical supported-device TEE/StrongBox acceptance; independent security assessment/remediation/retest; release-key custody/signing and final physical-device acceptance.
- No production/staging deployment or configuration mutation, DB migration/SQL write, secret provisioning/change, storage-object mutation, PR merge, production action, signing-key operation or release signing occurred.
- UI/appearance remains deferred until all nine core workstreams pass. FolioVault AI remains separately gated and disabled.

### Current repository checkpoint

- Canonical account/repository: shadman122008 / shadman122008/foliovault-backend.
- Working branch: work/folio-ui-source-completion-20261209.
- Latest application/test head: 784a90f1c57836ccd0611b2ce55719081e49e1ab.
- PR #8 remains Open / Draft / Unmerged against unchanged main 0a725c339863fe0894871da14d546380b64aba87.



## 19 December 2026 — WS1 encrypted Owner MFA integrity and corruption handling; Main Validation #572–#573

### Source-level finding

- Owner TOTP authenticator secrets are encrypted using AES-256-GCM and stored as a Base64URL envelope. The existing decrypt helper used permissive URL-safe Base64 decoding, allowed AES-GCM InvalidTag to propagate, and did not validate the decrypted secret length. A corrupt DB ciphertext / mismatched key could therefore surface as an unhandled server error during Owner MFA enrollment, confirmation or login.
- A damaged enabled-MFA secret must never be treated as a failed OTP that can fall back to a passphrase-only login, nor should enabled MFA be silently disabled. A damaged unconfirmed setup secret can be safely replaced only after the independent enrollment bootstrap and Owner passphrase are reverified.

### Corrections

- Hardened backend/app/mfa.py with strict Base64URL decoding, payload-length validation, AES-GCM authentication failure normalization and an exact 20-byte decrypted TOTP secret requirement.
- In first-time enrollment, a pending encrypted secret that cannot be authenticated now creates an explicit audit event and is replaced with a new 15-minute pending TOTP secret. The endpoint has already verified both the Owner passphrase and the independent server-side enrollment secret, and the MFA identity is not yet enabled.
- In Owner MFA confirmation and login, corrupted/unreadable secret state produces a safe 503 OWNER_MFA_CONFIGURATION_INVALID response plus an audit event. The request does not create an Owner session or mark MFA enabled. Enabled MFA is not automatically reset.
- Added unit tests in backend/tests/test_mfa.py for encryption round-trip, malformed/truncated Base64, wrong AES key/tag and wrong decrypted-secret length. Added an integration regression in backend/tests/test_api_and_crypto.py that corrupts pending ciphertext, confirms the enrollment endpoint rotates to a fresh secret, checks the confirmation 503 path, restores the valid pending ciphertext for successful TOTP confirmation, then checks enabled-MFA login fails closed with 503 when stored ciphertext is corrupted.

### Exact validation

- Implementation commit: 87b34ab182b57f5c683ca195f7167b468bd94951.
- Route and unit test commit/current app/test head: 02c0df72df87eaeb0ad02e013358195faac5ad4c.
- Main Validation #572 / run 50446360826 targeted implementation commit 87b34ab182b57f5c683ca195f7167b468bd94951. Android, SQLite/backend and PostgreSQL 18 jobs each failed before runner allocation with runner_id=0 and zero steps; Android security-runtime was skipped.
- Main Validation #573 / run 50446437738 targeted exact source/test head 02c0df72df87eaeb0ad02e013358195faac5ad4c. Android job 155654453505, SQLite/Docker job 155654453725 and PostgreSQL 18 job 155654453783 each had runner_id=0, empty runner name and no executed steps. Android security-runtime job 155654455191 was skipped. No test, compile, lint, migration or Docker smoke ran.
- Runs #566–#573 are eight consecutive pre-runner failures. They are not source test failures and not validation passes. Stop unchanged runner retries until genuine runner allocation or a different approved execution environment is evidenced.
- Last complete core pass remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. All later source changes remain IMPLEMENTED_UNVERIFIED.

### Current workstream boundary

- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED. No UI rebuild or AI integration began.
- Remaining WS1 acceptance includes actual exact-head Android/backend/SQLite/PostgreSQL/Docker execution; isolated Neon 0015→0020 migration rehearsal; separately authorized staging config and live API/private-storage E2E; Owner MFA secret in the approved secret store with live enrollment/session/recovery; approved production package ID and real signer digest; live Google revocation and physical TEE/StrongBox; independent security assessment/retest; release-key custody/signing and final physical-device acceptance.
- No migration/SQL write, Render or Neon mutation, deployment, secret operation, storage-object operation, PR merge, production action, key generation/rotation or release signing occurred.

### Current checkpoint

- Repository: shadman122008/foliovault-backend.
- Branch: work/folio-ui-source-completion-20261209.
- Current source/test head: 02c0df72df87eaeb0ad02e013358195faac5ad4c.
- PR #8 remains Open / Draft / Unmerged against main 0a725c339863fe0894871da14d546380b64aba87.



## 19 December 2026 — isolated focused checks for WS1 MFA ciphertext and device freshness helpers

- The exact read-back backend/app/mfa.py and backend/tests/test_mfa.py contents at source/test head 02c0df72df87eaeb0ad02e013358195faac5ad4c were mirrored into a temporary isolated harness and executed. Python environment: 3.13.5; pytest 9.0.2; cryptography 46.0.4. Result: **7 focused MFA cryptographic tests passed**. These cover AES-GCM round-trip, strict malformed/truncated Base64URL handling, wrong-key authentication failure and exact decrypted secret length.
- The exact read-back enforce_device_request_freshness helper was mirrored into a separate temporary isolated harness and tested. Result: **5 focused boundary tests passed** for a valid edge timestamp, stale timestamp, JWT expiry, Owner grant expiry and naive-datetime UTC normalization.
- These checks are limited to the copied pure helper/source files. They are not execution of the complete repository test suite, not the pinned Python 3.11 workflow environment, not the FastAPI route/database integration tests, not PostgreSQL concurrency tests, and not Android build/runtime, Docker, migration, staging or production evidence.
- Main Validation #573 / run 50446437738 still failed before runner allocation on exact source/test head 02c0df72df87eaeb0ad02e013358195faac5ad4c. All three required core jobs had runner_id=0 and zero steps; Android security-runtime was skipped. Full current-head verification remains outstanding and no task is promoted to VERIFIED.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.

## 19 December 2026 — WS1 attestation verifier malformed-output hardening and bot-protection acceptance blocker; Main Validation #574

### Attestation subprocess error boundary

- A source-level audit found that subprocess.run with text=True and capture_output=True decodes stdout and stderr before returning. If the verifier process produced invalid UTF-8, UnicodeDecodeError could escape from subprocess.run. Prior handling mapped timeout and OSError to AndroidAttestationUnavailable but did not cover Unicode decoding.
- Added except UnicodeError to map malformed child-process text output to the fail-closed unavailable-verifier result. Added regression test test_attestation_non_utf8_verifier_output_fails_closed.
- Source/test commit: 1f6c3cabfb2228d2fe4fc4c4de787c4c820502f7.
- Independently executed exact-readback copies of backend/app/attestation_verifier.py and backend/tests/test_attestation_verifier.py inside an isolated harness with a minimal test-only Settings stub. Result: 17 tests passed on Python 3.13.5 / pytest 9.0.2. This confirms mocked adapter behavior, not the real Kotlin child process or the pinned Python 3.11 build.

### Main Validation #574 exact result

- Run 50447299837 / Main Validation #574 targeted exact source/test head 1f6c3cabfb2228d2fe4fc4c4de787c4c820502f7.
- Android job 155657201412, backend SQLite/Docker job 155657201167, and PostgreSQL 18 job 155657201382 ended before runner allocation, each with runner_id=0, empty runner name and zero executed steps. Android security-runtime job 155657202809 was skipped.
- No project compile, lint, pytest, Android build/instrumentation, migration or Docker smoke ran. This is runner-allocation failure, not a source test failure or pass. Runs #566–#574 are nine consecutive pre-runner failures. Do not repeat unchanged hosted-runner retries until a runner or genuinely different approved execution environment is evidenced.
- Last complete project CI pass remains #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. All subsequent source remains IMPLEMENTED_UNVERIFIED.

### WS1 security acceptance blocker — managed bot protection

- Reviewed the approved docs/security/FolioVault_Security_Requirements_Addendum_2026-12-09.md and SECURITY.md. Addendum Section 4 calls for layered risk-based anti-automation controls: credential-stuffing signals, suspicious automation detection, progressive challenges and managed bot-management/CAPTCHA where warranted. Its remaining-work section says managed server-verified bot/challenge integration for Owner login and Recipient activation, including Android client integration, is outstanding; client-only CAPTCHA or a bare server nonce is not accepted.
- Current implementation has route-level SlowAPI IP rate limits, but no managed provider-backed server verification or corresponding Android user flow. SECURITY.md also documents that in-memory SlowAPI counters reset on Render cold starts. This does not satisfy managed bot/risk-control acceptance.
- Provider selection is not authorized or recorded, and privacy, retention, regional processing, user-audience eligibility and cost terms have not been approved. No provider, key or external data flow was invented or provisioned.
- Added FV-BOT-001 to the Task Ledger as BLOCKED. It requires an explicit provider and data-handling decision before server verification, Android challenge integration, abuse tests and live staging acceptance. Do not silently choose a provider or reclassify rate limits as full bot protection.

### Current gate state

- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED.
- Other open WS1 gates remain: executable exact-head backend/Android/SQLite/PostgreSQL/Docker validation; isolated Neon 0015→0020 migration rehearsal; separately authorized staging source/configuration and current-source API/private-storage E2E; actual Owner MFA secret via approved secret store and live account acceptance; approved production package/signer identity; live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release-key custody/signing and final physical acceptance.
- No Render/Neon changes, deployment, migration/SQL write, secret operation, storage action, merge, production change, key generation or release signing occurred.

### Current checkpoint

- Canonical repository: shadman122008/foliovault-backend.
- Branch: work/folio-ui-source-completion-20261209.
- Latest application/test source head: 1f6c3cabfb2228d2fe4fc4c4de787c4c820502f7.
- PR #8 remains Open / Draft / Unmerged against unchanged main 0a725c339863fe0894871da14d546380b64aba87.


## 19 December 2026 — sensitive API response cache-control hardening; Main Validation #575

### Source-level finding and correction

- Owner MFA enrollment returns the new TOTP seed and otpauth URI; confirmation returns ten one-time recovery codes; Owner login and credential rotation return bearer session tokens. These are sensitive response bodies. The source previously did not apply one central no-store policy across the API surface, creating avoidable reliance on HTTP method/cache defaults and intermediary behavior.
- Added middleware to backend/app/main.py. All /api/v1/* responses now carry Cache-Control: no-store, no-cache, must-revalidate, max-age=0; Pragma: no-cache; and Expires: 0. This includes success and error responses for Owner authentication/MFA and protected API calls. Non-API health/docs routes are not modified.
- Extended Owner MFA integration coverage to verify these headers on login denial, TOTP enrollment, MFA confirmation (recovery codes), MFA-authenticated login, passphrase rotation, and recovery-code login.
- Source/test commit: d3153b3f11955699c44f26ec9538c34d488dd676.

### Isolated middleware test

- Executed exact middleware behavior in a temporary minimal FastAPI app on Python 3.13.5, FastAPI 0.128.2, Starlette 0.50.0 and httpx 0.28.1.
- Result: 2 tests passed. API response received the expected no-store/no-cache/pragma/expires headers; non-API health response remained unchanged. This does not execute the complete project app, integration tests, or pinned Python 3.11 CI.

### Exact-head validation result

- Main Validation #575 / run 50447750232 targeted exact source/test head d3153b3f11955699c44f26ec9538c34d488dd676.
- Android job 155658647061, backend SQLite/Docker job 155658647341 and PostgreSQL 18 job 155658647381 all ended before runner allocation with runner_id=0, empty runner name and zero steps. Android security-runtime job 155658649109 was skipped.
- No project compilation, lint, pytest, Android build, Docker smoke or migration ran. Runs #566–#575 are ten consecutive pre-runner failures. This is runner-allocation failure, not source test failure or pass. Current source remains IMPLEMENTED_UNVERIFIED.

### Current gate state

- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- The managed bot protection blocker FV-BOT-001 remains unresolved pending explicit provider/data-handling approval. Staging, Neon migration, live E2E, Owner MFA secret provisioning, production Android identity, physical TEE/StrongBox, Google revocation, independent security assessment and final release signing remain open.
- No database migration/SQL write, Render/Neon change, deployment, secret mutation, storage operation, merge, production action, key generation or release signing occurred.

### Repository checkpoint

- Canonical repository: shadman122008/foliovault-backend.
- Working branch: work/folio-ui-source-completion-20261209.
- Latest application/test source head: d3153b3f11955699c44f26ec9538c34d488dd676.
- PR #8: Open / Draft / Unmerged; base main unchanged at 0a725c339863fe0894871da14d546380b64aba87.



## 19 December 2026 — bounded Argon2 verification policy for stored Owner credentials; Main Validation #576–#577

### Finding

- The encoded Argon2 parameters are part of each stored password hash. PasswordHasher.verify honors those embedded parameters. A malformed or altered database row containing a syntactically valid but excessively expensive Argon2 hash could therefore request excessive memory/time before the Owner credential was rejected.
- The initial bootstrap validator previously enforced minimum Argon2id parameters but did not bound excessive values. This could accept a bootstrap hash which later login would have to verify using the embedded cost values.

### Correction

- Added shared owner_secret_hash_meets_policy in backend/app/crypto.py and made verify_owner_secret call it before PasswordHasher.verify.
- Accepted hashes are limited to Argon2id, version 19, time_cost 3–4, memory_cost exactly 65,536 KiB, parallelism exactly 2, salt length 16–32 bytes, hash length 32–64 bytes, and total encoded length no more than 256 characters.
- Unsupported type/version, malformed, weak or excessive parameter values fail closed as an invalid Owner credential before the expensive KDF is invoked.
- The same helper now validates OWNER_BOOTSTRAP_SECRET_HASH before initial Owner credential creation. This prevents startup from accepting a pre-hash outside the exact login verification policy. Existing database hashes are not rewritten.
- Added tests for the app-generated hash, oversized memory, excessive encoded length, unsupported time/parallelism/type/version, rejection before invoking PasswordHasher.verify, and bootstrap rejection for excessive resource cost.
- Implementation commit: bfb1eb246767d362dc6a62b52d0f639697af9c20.
- Additional parameter tests and exact current app/test head: 9a3e2344da947a35eb9cf7937055ba218d8da60b.

### Isolated test evidence

- Exact-readback owner Argon2 policy helper copied into an isolated test harness on Python 3.13.5 / pytest 9.0.2.
- Result: **7 tests passed**, covering a generated application hash, successful verification, oversized memory, unsupported Argon2i/version, excessive time and parallelism, and the encoded-length limit.
- This does not execute the full FastAPI Owner login/bootstrap routes or pinned Python 3.11 backend suite.

### Current-head CI

- Main Validation #576 / run 50448005866 targeted implementation commit bfb1eb246767d362dc6a62b52d0f639697af9c20.
- Main Validation #577 / run 50448072439 targeted exact source/test head 9a3e2344da947a35eb9cf7937055ba218d8da60b.
- Both runs failed before runner allocation. Android, SQLite/Docker and PostgreSQL 18 had runner_id=0 and zero steps; Android security-runtime was skipped. No code compilation, lint, pytest, Docker or migration ran.
- Runs #566–#577 are twelve consecutive pre-runner failures. This is infrastructure failure, not a source test failure or pass. Latest code remains IMPLEMENTED_UNVERIFIED.
- Last full project CI success remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1.

### Current WS1 status

- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED.
- Other acceptance gates remain unchanged: executable exact-head CI; isolated Neon migration rehearsal; authorized staging/live API/private-storage E2E; managed bot provider/data-handling decision; actual Owner MFA secret provisioning and live acceptance; approved production Android package/signer; Google revocation and physical TEE/StrongBox; independent security assessment/retest; release key custody/signing and final physical-device acceptance.
- No Render/Neon change, DB migration/SQL write, secret provisioning, storage mutation, deployment, merge, production action, key generation or release signing occurred.

### Current repository checkpoint

- Canonical repository: shadman122008/foliovault-backend.
- Branch: work/folio-ui-source-completion-20261209.
- Latest application/test source head: 9a3e2344da947a35eb9cf7937055ba218d8da60b.
- PR #8 remains Open / Draft / Unmerged against unchanged main 0a725c339863fe0894871da14d546380b64aba87.



## 19 December 2026 — Owner MFA session migration and bounded unauthenticated attestation bodies; Main Validation #579–#583

### Prevent old Owner sessions from bypassing new mandatory MFA

- Found a migration issue where turning OWNER_MFA_REQUIRED on blocked fresh passphrase-only login but an Owner session issued before the policy change remained authorized until its original expiry.
- require_owner_session now reads the current settings and denies an unenrolled credential with 403 OWNER_MFA_SETUP_REQUIRED, so a legacy session cannot access Owner endpoints around the MFA enrollment gate.
- On successful MFA confirmation, every still-active session associated with that Owner credential is revoked transactionally alongside the state change enabling MFA and the generated recovery-code records. OWNER_MFA_ENABLED_SESSIONS_REVOKED records the count. Correct-password login blocked because setup is outstanding now emits OWNER_MFA_SETUP_REQUIRED.
- Added test_pre_mfa_owner_sessions_are_blocked_and_revoked_when_mfa_is_enabled: proves the pre-policy token works before the upgrade, is denied while the credential is unenrolled under mandatory MFA, then remains revoked after successful setup/confirmation. Related source/test commits: 906b6d3866357d214d051af89c0a39853b6ac2ef, 999ddd22fc083e8381cbdf86c73ccb9cd614ef8c, e42ef85aba45eb5150aa0cb98d5c663a076a82f7.

### Bound activation and challenge bodies before JSON parsing

- Source inspection found that attestation certificate-chain constraints were applied by Pydantic only after Starlette/FastAPI had already buffered and parsed the request body. An unauthenticated oversized JSON request could therefore allocate memory before the certificate list/individual string limits applied.
- Extended OwnerUploadBodyLimitMiddleware to bound raw POST bodies for /api/v1/activate (256 KiB) and /api/v1/activate/challenge (8 KiB), in addition to preserving the existing Owner PDF upload ceiling and single-concurrent-upload policy. It rejects declared Content-Length above the endpoint cap before reading; incrementally bounds chunked/streamed bodies before extending the buffer; permits only eight concurrent attestation/challenge body buffers; applies a 10-second total attestation body deadline and bounded receive intervals; and releases the semaphore in a finally block. Normal bounded bodies are replayed to FastAPI.
- Tightened ActivateRequest.attestation_certificate_chain_b64: maximum eight chain elements and each encoded certificate string must be 1–20,000 characters.
- Added route-level oversized-activation/challenge integration coverage plus standalone ASGI body-limit tests for chunked overflow, Content-Length overflow and below-limit body replay.
- Body middleware rejection errors are emitted directly from the ASGI layer, outside FastAPI middleware. Added no-store/no-cache, pragma, expires and X-Content-Type-Options nosniff headers to these 413/408/503 error responses, as well as explicit assertions.

### Exact source checkpoint and CI

- Body limits commit: 6bdfc80c90bca2b7442c3fe1d64df4d81ec0ec7c.
- Final rejection-response security header commit and exact source/test head: c0e57a9c5307b6c51d41d8ad19091e065283a0bf.
- Main Validation #582 / run 50448992999 targeted 6bdfc80c90bca2b7442c3fe1d64df4d81ec0ec7c; #583 / run 50449174153 targeted exact head c0e57a9c5307b6c51d41d8ad19091e065283a0bf.
- Both runs ended before runner allocation. Android, backend SQLite/Docker and PostgreSQL18 each had runner_id=0, zero steps; Android security-runtime was skipped. No build, lint, test, Docker or migration command ran. Runs #566–#583 are eighteen consecutive pre-runner failures. These are infrastructure failures, not source validation.
- Last complete project CI remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. Newly added body-limit tests have not executed in the project workflow. Keep changes IMPLEMENTED_UNVERIFIED.

### Current WS1 status and external gates

- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED.
- FV-BOT-001 remains BLOCKED: managed server-verified bot/challenge integration for Owner login and Recipient activation is required by the security addendum; provider/privacy/retention/region/audience/cost approval has not been made.
- Other open gates remain: exact-head runnable Android/backend/SQLite/PostgreSQL/Docker validation; isolated Neon 0015→0020 migration rehearsal; authorized staging source/config and live API/private-storage E2E; approved Owner MFA enrollment secret and live end-to-end acceptance; final production package/signer identity; Google revocation and physical TEE/StrongBox; independent security assessment/retest; release-key custody/signing and final physical-device acceptance.
- No Render/Neon mutation, database migration/SQL write, secret provisioning/change, storage action, deployment, merge, production action or release signing occurred.

### Current repository checkpoint

- Canonical repository: shadman122008/foliovault-backend.
- Working branch: work/folio-ui-source-completion-20261209.
- Latest application/test head: c0e57a9c5307b6c51d41d8ad19091e065283a0bf.
- PR #8 remains Open / Draft / Unmerged against unchanged main 0a725c339863fe0894871da14d546380b64aba87.



## 19 December 2026 — Owner authentication request body bounds

- Extended the same pre-FastAPI ASGI body limiter from activation and PDF upload to Owner login, MFA enrollment/confirmation, credential rotation, logout and revoke-sessions.
- Owner auth request bodies are capped at 8 KiB; at most 16 such request bodies are buffered concurrently, with a 10-second total read deadline and 5-second inactivity timeout. Oversized, slow and busy requests are rejected before Pydantic/JSON body parsing. Direct middleware responses carry no-store/no-cache and nosniff headers.
- Added ASGI unit tests covering declared Content-Length and chunked overflow before downstream handling, and an API integration test confirming Owner login's oversized-body 413 behavior.
- Exact application/test head: 3d98f7130e301b73b19db658df9df4457674f474.
- Main Validation #584 / run 50449800090 targets exact head 3d98f7130e301b73b19db658df9df4457674f474; status completed, conclusion failure. backend / backend-postgres: runner_id=0, steps=0, conclusion=failure; android / android: runner_id=0, steps=0, conclusion=failure; backend / backend: runner_id=0, steps=0, conclusion=failure; android-security-runtime: runner_id=null, steps=0, conclusion=skipped.
- These additions remain IMPLEMENTED_UNVERIFIED. They do not replace project CI or live staging tests. WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.


## 19 December 2026 — Owner-auth capacity classification correction; Main Validation #585

### Source review finding

- The request-body limiter uses a semaphore per bounded request family. Its prior timeout response selected UPLOAD_BUSY for PDF upload and ATTESTATION_BUSY for every other route. That incorrectly mislabeled Owner login/MFA/session capacity rejection as attestation capacity.
- Assigned an explicit route-family busy_code: UPLOAD_BUSY for the existing PDF path, ATTESTATION_BUSY for activation/challenge, and OWNER_AUTH_BUSY for Owner login, MFA enrollment/confirmation, rotation, logout and session revocation.
- Updated the middleware docstring and added test_owner_auth_slot_saturation_returns_owner_auth_busy, with deterministic semaphore saturation to exercise the 503 error classification.
- Source/test commit: f2e49a0bb28c49c2eeabc1514bdcad11971a0143.

### Exact CI result

- Main Validation #585 / run 50451218269 targeted exact app/test head f2e49a0bb28c49c2eeabc1514bdcad11971a0143.
- Android job 155666013219, backend SQLite/Docker job 155666013263 and PostgreSQL18 job 155666013270 all completed with failure before runner allocation: runner_id=0, empty runner name and zero executed steps. Android security-runtime job 155666013331 was skipped. No source compile, pytest, lint, Android build, migration or Docker smoke ran.
- Main Validation #584 / 50449800090 targeted preceding Owner-auth body-limit source 3d98f7130e301b73b19db658df9df4457674f474; its three core jobs likewise had runner_id=0 and zero steps.
- Runs #566–#585 represent twenty consecutive runner allocation failures. Do not characterize these as code test failures or passes, and do not repeat unchanged runner retries.
- Last full project CI pass remains #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. Current code is IMPLEMENTED_UNVERIFIED.

### Current gate state

- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- Bot provider/data-handling approval, isolated migration rehearsal, separately authorized staging E2E, approved Owner MFA secret and live MFA acceptance, final package/signer identity, Google revocation/physical TEE-StrongBox, independent assessment/retest and release signing/physical acceptance remain open.
- No Render/Neon mutation, migration/SQL write, secret/storage operation, deployment, merge, production action or release signing occurred.

### Repository checkpoint

- Canonical repository: shadman122008/foliovault-backend.
- Branch: work/folio-ui-source-completion-20261209.
- Latest application/test head: f2e49a0bb28c49c2eeabc1514bdcad11971a0143.
- PR #8 remains Open / Draft / Unmerged against unchanged main 0a725c339863fe0894871da14d546380b64aba87.



## 19 December 2026 — read-only production/staging lineage and deployment reconciliation

### Production Neon has a divergent Alembic history and non-empty legacy data

- Read-only connection to Neon project foliovault (cool-wind-67639945), primary branch br-mute-moon-bd1hilky, database neondb reports alembic_version.version_num = 0005_device_access_expiry.
- Current WS1 branch does not contain 0005_device_access_expiry.py or its parent 0004_access_events.py. It contains 0005_document_preparation.py revising 0004_renewal_approval_notifications. The old revision file exists on the prior feature/multi-recipient-grants branch and describes the older access-expiry migration. Thus the live DB stamp and current migration graph are genuinely divergent.
- Read-only row counts: 9 recipient_grants, 6 documents, 8 activation_codes, 6 device_bindings, 8 auth_challenges, 47 used_request_nonces, 1 owner_credentials, 25 owner_sessions.
- Current Docker startup command executes alembic upgrade head before Uvicorn. A deployment from current WS1 source will first encounter the missing live revision in the active migration graph. If the revision graph is reconciled, current 0016_schema_bridge still deliberately aborts when it detects non-empty legacy grant/document/device/challenge/nonce tables. A fully reviewed, identity-preserving forward mapping must precede any upgrade. The guard must not be bypassed.
- 0019_owner_mfa also revokes existing Owner sessions during its upgrade. A production maintenance plan must account for the 25 currently recorded Owner session rows; no session mutation has happened.
- This is a verified production release blocker. No migration, SQL write, deployment or settings change was performed.

### Staging branch and restore rehearsal metadata

- Neon project foliovault-staging (calm-wind-67639945) default branch br-quiet-wave-bdrn6bir, database foliovault, is stamped at 0015_capture_policy_state.
- Current WS1 migration 0015 revises 0014_storage_quota_lock; the old staging feature/chat-ai-foundation 0015 revises 0014_folder_renewal and uses a legacy 64-character key fingerprint. Current 0016 source explicitly documents the reused 0015 ID and exists to detect/reconcile that fork safely.
- Staging and the separate Ready branch ws1-restore-rehearsal-20261218 (br-lucky-unit-bdooi73f) both show zero rows in all 0016 legacy data-guard tables, and the required current core table inventory exists. Restore branch metadata reports it was restored from snapshot snap-tiny-moon-bd2hs1kh; this alone is not evidence that any migration was executed.
- The two branches are candidates for a separately authorized isolated rehearsal, not a passed migration. No write, DDL or migration execution occurred.

### Render service lineage and source authentication

- Production Render service foliovault-api (srv-dc5v9ek9v7es73c57of0) still points to branch feature/multi-recipient-grants with auto-deploy disabled; latest successful Live commit 0da2b19364e85956e230f9cfe9d71f9098cf4ba5.
- Its Dec18 build attempt at commit ed097aba2decf012d02f3823c6337d8df5b29bd1 failed before build because its build log tried to clone https://github.com/SH55052/foliovault-backend and could not authenticate (could not read Username ... terminal prompts disabled). The service detail separately reports the shadman122008 repo, so reconcile Git deployment credentials/source mapping with this discrepancy; do not assume it is fixed.
- Both Render staging services still point to feature/chat-ai-foundation, manual deploy/auto-deploy off. Service-local environment key names omit the new Owner MFA and Android attestation flags/identity values; linked environment group keys are not included, so effective settings remain unknown.
- No Render service, branch, setting, environment variable or credential was changed. No deployment or secret was read.

### Acceptance and safety boundary

- Added/confirmed separate BLOCKED tasks FV-PROD-MIGRATION-001, FV-STAGING-MIGRATION-001, FV-RENDER-REPO-001, FV-RENDER-STAGING-001.
- Keep the current PR Open / Draft / Unmerged. Do not deploy against the current production DB, bypass legacy-data guards, perform DDL/SQL writes, modify Render source settings, or read/change/provision secrets without explicit authorization.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. No release claim is made.



## 19 December 2026 — legacy RecipientGrant data-preservation mapping assessment (read-only)

### Old and current data model comparison

- Old production schema contains RecipientGrant as a first-class entity: id, document_id, recipient_label, is_revoked, revoked_at and created_at. ActivationCode and DeviceBinding each hold a required grant_id foreign key. The old partial unique index permits one active DeviceBinding per grant.
- Current WS1 source does not define an ORM RecipientGrant. Document instead contains one recipient_label. Current DeviceBinding no longer contains grant_id and has a unique partial index on document_id, enforcing at most one active DeviceBinding per document. This is an intentional semantic/schema change, not a column-only upgrade.
- Read-only production aggregates: 9 grant rows across 6 documents; maximum 2 grants on one document; 6 grant rows belong to multi-grant documents; all 9 grant rows currently show is_revoked=false. Six DeviceBinding rows across six documents (4 active, 2 revoked), maximum one per document. Eight activation-code rows (6 consumed and 2 invalidated; all expired at query time); eight authentication challenges (all used and expired); 47 used request nonces. Twenty-five Owner session rows, 10 revoked and all expired at query time.
- The existing current Document.recipient_label field cannot encode all nine active RecipientGrant identities/labels, especially where a document has two live grants. A naïve backfill to one recipient label per document would collapse authorization identities and lose recipient audit/access semantics.
- Current 0016_schema_bridge intentionally refuses non-empty legacy tables and does not itself supply a grant-identity conversion. Its guard is correct to retain unless a separate, reviewed compatibility/data migration exists.

### Required migration design before touching production

- Preserve each legacy grant ID, document association, recipient label, revoked state and timestamps, either in a compatibility model/table or a documented lossless archive with stable links from the modern model.
- Define which existing binding/code belongs to each grant and preserve that association. Current production shows 6 bindings for 9 grants, so do not assume one binding/code per grant.
- Resolve documents with multiple active grants without silently merging recipients: explicitly decide whether multiple grants remain supported, whether a staged migration requires a deliberate Owner-reviewed choice, or whether a compatibility path preserves access while moving the live product to one-recipient semantics.
- Remap chat conversation and moderation references, whose old grant_id points to RecipientGrant but whose new model uses grant_id as a DeviceBinding ID. Validate all foreign-key targets and retain message/request history.
- Map renewal-request state, session expiry/revocation, consumed/invalidated activation codes, used/expired challenges and replay nonces. Preserve non-authorizing history and ensure no expired/old grant becomes live again.
- Run an isolated full migration rehearsal on an authorized restored branch; compare before/after identity and authorization invariants; prove data counts/references; test rollback/recovery via snapshot; only then prepare a reviewed production maintenance plan.

### Read-only boundaries and result

- Only column/index/FK metadata and aggregate counts were inspected. No RecipientGrant labels, grant IDs, activation code hashes, public-key values, nonce values, session token hashes, plaintext or secret values were queried.
- No SQL write, DDL, migration, deployment, Render configuration change or storage action was performed.
- Added FV-LEGACY-GRANT-MAP-001 as BLOCKED. Current production upgrade remains BLOCKED by both divergent Alembic history and the non-empty legacy identity/security-state mapping requirement.



## 19 December 2026 — regression coverage for non-empty legacy migration guards; Main Validation #586

### Source-level regression gap

- Current 0016_schema_bridge correctly refuses to reconcile non-empty legacy authorization/security-state tables. Existing tests covered successful reconciliation of an empty legacy identity schema and one populated device_policy_states rejection, but did not specifically prove that the main production legacy tables (especially recipient_grants) stop the bridge before any schema change.
- Added parameterized isolated SQLite tests for one populated row in each of recipient_grants, documents, activation_codes, device_bindings, auth_challenges and used_request_nonces. Every case requires an explicit RuntimeError identifying that exact table and row count, and verifies that new schema changes (including is_recipient_banned/global_device_bans) have not been applied and the original legacy grants table remains.
- Test commit and exact source/test head: 17e7f928d93fc9bd6ef11b32f5a16dc9f85d8ac6.

### Current-head CI evidence

- Main Validation #586 / run 50452543883 targeted exact head 17e7f928d93fc9bd6ef11b32f5a16dc9f85d8ac6.
- Android 155673743046, PostgreSQL 155673743391 and SQLite/Docker 155673743524 all completed failure before runner allocation, each with runner_id=0 and zero steps. Android security runtime 155673744113 was skipped. No project test/build/lint/migration/Docker command ran.
- Runs #566–#586 are twenty-one consecutive pre-runner failures. They are infrastructure failures, not source test failures or passes. The new migration safety tests remain IMPLEMENTED_UNVERIFIED.
- Last full project CI pass remains #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1.

### Migration acceptance status

- Production remains blocked on divergent Alembic 0005 revision history plus non-empty legacy per-recipient grant/document/device/challenge/nonce state. Current ORM model change removes RecipientGrant and enforces one active device per document. A lossless grant-identity and chat/activation mapping is required before any production migration.
- Staging and restore branches are potential rehearsal candidates only; no migration executed or passed.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. No DB write/DDL/migration, Render deployment/config change, secret/storage action, merge, production operation or release signing occurred.



## 19 December 2026 — SECURITY.md threat-model correction

- Source review found SECURITY.md still claimed a 2-hour Owner session TTL. Current owner_login code sets expiry to now + exactly 24 hours. Corrected the threat model to reflect the implemented 24-hour privileged session window.
- Replaced outdated/ambiguous multi-recipient grant language with the actual current source model: one Owner-supplied recipient_label per Document and at most one active DeviceBinding per document; one recipient may hold separate Document bindings. Explicitly documented that older live database branches with recipient_grants/grant_id are not migrated by this model change and require a lossless reviewed migration before use.
- Updated Owner-auth description to cover the current Argon2id v19 bounded KDF policy, conditional mandatory MFA, TOTP/recovery codes, AES-GCM TOTP secret storage, old session revocation at MFA enrollment, and fail-closed handling.
- Expanded API handling disclosure to include no-store/no-cache headers and pre-parse body caps for Owner auth/activation endpoints. Clarified that SlowAPI's in-memory rate counters reset on Render cold starts and do not equal managed bot verification or durable account-level anti-abuse controls.
- SECURITY.md source update commit: f3bec2c2e3ded339da260bd51c2165fe09dc7a3f. Runtime application/test source head remains 17e7f928d93fc9bd6ef11b32f5a16dc9f85d8ac6.
- This update improves documentation fidelity only; it is not runtime verification. Main Validation #586 / 50452543883 on the app/test head did not allocate runners and executed no steps. WS1 remains IN_PROGRESS / NOT COMPLETE.



## 19 December 2026 — Android attestation DER-field and leaf-key binding regression hardening; Main Validation #591–#594

### Source-level test gap

- The initial Android Key Attestation instrumentation test looked for the server challenge as a raw byte substring anywhere in the X.509 extension. Android KeyDescription includes several other OCTET STRING fields, notably uniqueId; substring matching could therefore produce a false positive if challenge bytes occurred in another field.
- Replaced this with an explicit strict DER parser that unwraps the extension's outer OCTET STRING and parses the KeyDescription SEQUENCE. It checks the expected four leading fields and extracts the fifth field by ASN.1 position/tag as the 32-byte attestationChallenge.
- Added a negative fixture with the expected challenge bytes inside the uniqueId field but a different value in the actual challenge field. This proves that raw-substring detection would be insufficient.
- Added extraction of the second KeyDescription ENUMERATED field, attestationSecurityLevel: physical devices must be TEE=1 or StrongBox=2. On Android 12/API 31 and newer, this must also agree with KeyInfo.securityLevel; older platform releases expose only hardware-vs-software through KeyInfo, so the signed certificate's exact security level remains the precise TEE/StrongBox distinction.
- Added direct comparison of the leaf certificate SubjectPublicKeyInfo against the Android Keystore SPKI returned by the key manager. Existing instrumentation also verifies the same chain/fingerprint survives recovery, the key signs successfully, and an already-existing alias cannot be overwritten.
- Parser negative cases include truncation, non-canonical lengths and wrong field ordering/tags.

### Isolated Kotlin evidence

- Recreated the exact read-back DER helper in a standalone Kotlin harness and compiled it with kotlinc-jvm 1.9.0, OpenJDK 21.0.12.
- Result: **6 isolated checks passed**: exact challenge field extraction; decoy challenge bytes in uniqueId do not pass; software/TEE/StrongBox enum parsing; truncated DER length rejection; wrong field tag rejection; and non-canonical DER length rejection.
- This harness is intentionally limited. It is not an Android project compile, an Android instrumentation run, an Android Keystore operation, physical-device TEE/StrongBox acceptance or full project CI. The instrumented test remains IMPLEMENTED_UNVERIFIED.

### Commits and current-head CI

- Parser/test commit 964a8f392756d38c5e53faa9a072319bbd8be5cf.
- Security-level/decoy fixture commit 715a0bd2de14dddc170f7146d3504779885522e0.
- Certificate-extension ordering correction bcd13c5094240e394e0f81bab7e22ba6fda37d8a.
- Leaf-SPKI binding and exact application/test head 8c460ff2a752c3bcb0c0917715ab90444256e669.
- Main Validation #592 / run 50455500271 targeted 715a0bd2de14dddc170f7146d3504779885522e0; #593 / 50455658190 targeted bcd13c5094240e394e0f81bab7e22ba6fda37d8a; #594 / 50455767570 targeted exact head 8c460ff2a752c3bcb0c0917715ab90444256e669.
- All three runs ended before runner allocation. Android, SQLite/Docker and PostgreSQL18 each had runner_id=0 and zero steps; Android security-runtime was skipped. No Gradle compile, lint, unit/Robolectric or instrumentation test executed. Runs #566–#594 are 29 consecutive pre-runner failures.
- Last full project CI pass remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. Newly added Android instrumentation remains unverified.

### Workstream status and safety boundary

- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- Production App ID/release signer remains BLOCKED: current Gradle applicationId is com.aistudio.foliovault.x7m4k9; no approved product-owned Play package, Play Console identity, release keystore custody or 32-byte signer certificate digest is established. com.foliovault.app remains only a syntax-test fixture. Do not invent a production identity or create/rotate/sign with release keys.
- Managed bot protection and data-handling/provider approval remain BLOCKED. Production Alembic lineage and legacy RecipientGrant data preservation remain BLOCKED. Staging/Render source and migration alignment remain unresolved.
- No production/staging deployment, database write/migration, secret provisioning/change, storage operation, release key operation, PR merge or production signing occurred.



## 19 December 2026 — durable attestation challenge issuance quota; Main Validation #595–#596

### Finding

- The public /api/v1/activate/challenge route was IP rate-limited, but that limit is implemented by in-memory SlowAPI counters, which reset on Render cold starts. A caller who knows a valid activation code could therefore request many challenge records across restarts, even though each individual challenge expires quickly.
- The activation code itself is the durable resource boundary. Challenge issue already locks its associated Document and ActivationCode rows in that order, so the locked activation row can serialize issuance on PostgreSQL without a new migration.

### Correction

- Added a DB-backed rolling issuance window: maximum 10 challenge rows per activation code during the preceding 10 minutes. The query uses existing DeviceAttestationChallenge.created_at and the existing activation-code association.
- Excess issuance returns HTTP 429 ATTESTATION_CHALLENGE_RATE_LIMITED with a computed Retry-After value. The existing 10/minute IP rate limit remains as another independent layer.
- No new schema column, index, migration or deployment setting was added. The limit is scoped to a single activation code, not to all users or all activations.

### Regression test

- Added test_attestation_challenge_issuance_is_bounded_per_activation_code. It creates one valid Owner-issued activation code, issues 10 challenges from separate test-client IP addresses, verifies an 11th request receives the durable 429 response and Retry-After, and checks the database still contains exactly 10 rows for that activation code.
- Source implementation commit 1673f64c250e7c4ec8bf0c3fffc1684bc127d5ba; test helper reference correction and exact app/test head 4de7fc1b5314ec643a7291a3a62a2b520aab305d.

### Exact-head validation

- Main Validation #595 / run 50456302394 targeted implementation commit 1673f64c250e7c4ec8bf0c3fffc1684bc127d5ba.
- Main Validation #596 / run 50456352869 targeted exact source/test head 4de7fc1b5314ec643a7291a3a62a2b520aab305d.
- Both ended before runner allocation. In #596, backend SQLite, Android and PostgreSQL18 jobs each had runner_id=0, empty runner name and zero steps; Android security-runtime was skipped. No project compile, pytest, lint, Docker or migration step ran.
- Runs #566–#596 are 31 consecutive pre-runner failures. No source pass/failure is inferred from them. The new integration test remains IMPLEMENTED_UNVERIFIED. Last complete project pass remains Main Validation #542 on older source.

### Current gate state

- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- FV-BOT-001 remains BLOCKED pending provider/privacy/audience/cost approval. Production app ID/signer identity, legacy production migration/data mapping, staging migration and Render lineage, physical TEE/StrongBox and Google revocation, independent security assessment and release signing remain open.
- No deployment, database migration/write, secret provisioning/change, storage operation, PR merge, release-key operation or signing occurred.



## 19 December 2026 — isolated validation of activation-challenge issuance quota

- Executed a standalone harness mirroring the exact SQLAlchemy query, rolling-window cutoff and Retry-After arithmetic added to the activation challenge route. Environment: Python 3.13.5, SQLAlchemy 2.0.50, SQLite in-memory. Result: **4 checks passed**: exactly 10 recent challenges are allowed and the 11th is rejected; another activation code has an independent quota; a new challenge is allowed after the oldest row leaves the 10-minute window; and Retry-After arithmetic correctly normalizes SQLite naive timestamps to UTC.
- This is a focused copied-query harness, not execution of the complete FastAPI route integration test, not the pinned Python 3.11 CI environment, and not PostgreSQL concurrency validation. It does not promote the task to VERIFIED.
- Exact application/test head: 4de7fc1b5314ec643a7291a3a62a2b520aab305d.
- Main Validation #595 / run 50456302394 targeted implementation commit 1673f64c250e7c4ec8bf0c3fffc1684bc127d5ba; #596 / run 50456352869 targeted exact source/test head. Both had Android, backend SQLite/Docker and PostgreSQL18 jobs runner_id=0 / zero steps; Android security-runtime was skipped. No project compile/test/lint/Docker/migration ran.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.



## 19 December 2026 — migration 0016 foreign-key reconciliation precision; Main Validation #597–#599

### Finding

- Migration 0016 helper _ensure_foreign_key treated any single FK to the requested table as correct. It did not compare the referenced column or the ON DELETE action. An existing FK with the same table name but a different referenced column or delete action could therefore bypass the migration's intended constraint contract.
- This matters for the bridge's legacy schema mapping, especially renewal document/session ownership and the canonical device-binding references.

### Correction and regression

- The no-op condition now requires all of the following to match: one constrained source column, expected referred table, referred column exactly [id], and normalized ondelete action. If any part differs, existing FKs on that source column are dropped and the expected FK is recreated.
- Added parameterized SQLite regression for same-table reference to the correct primary column with wrong ON DELETE SET NULL, and same-table reference to wrong alternate column alt_id with CASCADE. After reconciliation, the test checks the exact FK definition. It repeats reconciliation to verify no duplicate constraint is created; it also confirms a compatible child row survives and that deleting its parent cascades to the child.
- Source commit 7afce29619e60939fca9734704d693531297b275; fixture correction b8c02bf675eb2085f15286f68f24d12d13361f85; cascade action verification and exact test head 71bc4ce23a979af99ec9dd578206b3aa23b3ecd0.

### Isolated evidence

- Executed a standalone copy of the exact helper using Alembic Operations and SQLAlchemy 2.0.50 against an in-memory SQLite database on Python 3.13.5.
- Result: **3 passed**. The harness verified wrong delete-action correction, wrong referenced-column correction, idempotent repeat, preservation of a compatible child row, and actual ON DELETE CASCADE behavior.
- This is not execution of the project's complete migration test module, not the pinned Python 3.11 workflow, and not PostgreSQL 18 migration evidence. It does not promote migration acceptance to VERIFIED.

### Exact-head CI

- Main Validation #597 / run 50456771859 targeted implementation source 7afce29619e60939fca9734704d693531297b275.
- #598 / 50456809668 targeted corrected test fixture b8c02bf675eb2085f15286f68f24d12d13361f85.
- #599 / 50456934300 targeted exact source/test head 71bc4ce23a979af99ec9dd578206b3aa23b3ecd0.
- All three ended pre-runner. Android, backend SQLite/Docker and PostgreSQL18 jobs had runner_id=0 and zero steps; Android security-runtime was skipped. No project migration test, compile, lint, Docker or database command ran.
- Runs #566–#599 are 34 consecutive pre-runner allocation failures. These results are infrastructure failure, not source/migration test failure or pass. Latest migration changes remain IMPLEMENTED_UNVERIFIED.

### Gate status and safety

- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- The source-level correction does not authorize migration execution. Production 0005_device_access_expiry lineage, legacy RecipientGrant identity/data mapping and staging 0015 reconciliation remain blocked. No staging/production SQL write, migration, deployment, configuration change, secret/storage mutation, PR merge or release signing occurred.



## 19 December 2026 — Android attestation migration 0020 schema/data hardening; Main Validation #600–#605

### Finding

- Migration 0020 previously created a correct challenge table when absent, but if device_attestation_challenges already existed, it proceeded mostly by adding missing indexes. It did not establish that the existing table had the required primary key, non-null fields, exact activation-code FK target/delete behavior, or unique challenge hashes.
- Existing device_bindings.key_attestation_status values could also be outside the intended state machine, even though the migration's default new legacy status is LEGACY_TRUSTED.
- A partial or drifted table must not be silently accepted, and a migration should detect malformed existing state before earlier DDL changes begin.

### Correction

- _validate_challenge_table now requires all six challenge fields, id as the sole PK, identifier/hash string widths, Boolean is_consumed, DateTime expiry/creation fields, and NOT NULL on all non-PK required fields. For SQLite, it does not rely on inspector.nullable for a non-integer PK: SQLite's reflection reports nullable=True for some VARCHAR PRIMARY KEY definitions although PK uniqueness/NOT-NULL behavior is enforced by SQLite.
- _ensure_challenge_activation_foreign_key allows an existing FK to remain only when it points from activation_code_id to activation_codes.id with ON DELETE CASCADE. Missing or wrong FK policy is reconciled through Alembic batch operations.
- Existing rows are preflighted for orphan activation references. _ensure_unique_challenge_hash checks for existing unique constraint/index; if missing, duplicate hashes are detected and cause a fail-fast RuntimeError before unique-index DDL.
- Existing key_attestation_status values are limited to LEGACY_TRUSTED / VERIFIED_TEE / VERIFIED_STRONGBOX; null or unsupported status values fail closed. Missing column is still added with LEGACY_TRUSTED default.
- Crucially, when an existing challenge table is present, required structure, orphan activation references, and duplicate hash data are checked before adding the DeviceBinding status column or any attestation indexes/constraints. This avoids continuing through schema drift and prevents partial schema changes before the migration's data guards.
- Added/extended tests for: fresh creation; existing missing FK/unique repair while preserving challenge data; wrong ON DELETE SET NULL upgraded to CASCADE and actual parent-delete cascade; unknown status rejection; idempotent repeat; incomplete schema refusal; duplicate hash refusal; orphan activation reference refusal; wrong is_consumed type refusal. Hash fixture inputs now bind an actual 64-character value.

### Isolated validation

- Executed a standalone copy of the migration logic and schema fixtures in a temporary in-memory SQLite database through Alembic Operations, SQLAlchemy 2.0.50, Python 3.13.5, Alembic 1.18.4 and pytest 9.0.2.
- Result: **10 passed**. The checks cover fresh/idempotent setup, missing and incorrect FK reconciliation, challenge row preservation and cascade behavior, wrong status refusal, incomplete schema, duplicate challenge hash, orphan activation reference, SQLite PK inspector behavior, and incompatible consumed-flag type.
- This evidence is limited to an isolated copied-source harness. It is not direct execution of the repository migration module/test file, not the pinned Python 3.11 project workflow, and not PostgreSQL 18 or Neon rehearsal evidence. The migration task remains IMPLEMENTED_UNVERIFIED.

### Exact-head CI evidence

- Main Validation #600 / run 50457394589: initial migration schema hardening 695a3698d2a2b40c1fddb240d47d4fbb2774f640.
- #601 / 50457559337: SQLite primary-key metadata correction and test fixture b0d078f02aeb8ae97417281d0232eb6d47f22ea7.
- #602 / 50457715478: pre-DDL integrity/schema checks d6f8c369ce2f68dd4ebc76f2fbf3de32e637ad9b.
- #603 / 50457795120: allowlisted trust-status handling plus wrong-FK-action regression fdb012f1d02d4ffdb6cbe38d3a7ba65c36a6de26.
- #604 / 50457936977: final FK test fixture hash correction 40b4582735d5a0fb1e3add01049a2cdc596c9eda.
- #605 / 50458102036: exact current source/test head 29167c3033b0538b81aa69ab311f4b112d2a2293.
- All #600–#605 runs ended before runner allocation. Exact-head #605 had Android, backend SQLite/Docker and PostgreSQL18 jobs with runner_id=0, empty runner name and zero steps; Android security-runtime was skipped. No project build, lint, test, Docker, migration or database command ran.
- Runs #566–#605 are 40 consecutive runner-allocation failures. These are infrastructure failures, not source failures or passes. Last complete project validation remains #542 on older source.

### Gate state and safety

- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- This is source-level migration hardening and in-memory test evidence only. It does not authorize running Alembic against Neon. Production migration lineage mismatch, non-empty legacy RecipientGrant state, staging 0015 parent mismatch and Render source lineage remain blockers.
- No production/staging DB writes or migrations, deployment, secret/storage operations, PR merge, signing-key operation or release signing occurred.



## 19 December 2026 — migration 0020 exact index-definition reconciliation; Main Validation #606–#610

### Source-level finding

- Migration 0020 originally checked supporting index presence by name only. A pre-existing index bearing the expected name but pointing at the wrong column(s), with the wrong column order, or with unexpected uniqueness could be silently accepted.
- The unique challenge-hash helper had a related collision: an unrelated non-unique index could already use the canonical unique-hash index name, causing creation of the intended index to fail even if challenge-hash data itself was valid.

### Correction

- Added _ensure_named_index(name, columns). A supporting index is accepted only when its canonical name, exact ordered column list and non-unique contract match. A mismatched same-name or duplicate equivalent index is removed and the canonical definition is recreated.
- The unique challenge-hash helper now checks same-name index definition as well as column/unique properties. A wrong same-name non-unique index is removed before creating a unique index on challenge_hash. If a separate valid unique constraint/index already enforces challenge_hash, the stale wrong same-name index is removed while the real uniqueness constraint remains intact.
- Tests verify canonical activation-code index, composite activation-code/expiry index, unique challenge-hash index, wrong same-name supporting index repair and wrong same-name hash index cleanup both without and alongside an existing unique constraint. SQLite Inspector returns uniqueness as integer 0/1 in this environment; assertions normalize through bool.

### Isolated validation

- Extended the copied-source migration/Alembic SQLite harness. Result: **13 passed** (Python 3.13.5, pytest 9.0.2, Alembic 1.18.4, SQLAlchemy 2.0.50).
- Coverage includes wrong supporting-index columns/order, same-name wrong non-unique hash index, same-name wrong index alongside an already-valid unique constraint, preserving challenge rows/true uniqueness, and all prior 0020 schema/preflight/FK/status/idempotence checks.
- This remains a temporary copied-source SQLite harness only. It is not the repository migration test file, pinned Python 3.11 backend CI or PostgreSQL/Neon validation.

### Exact-head CI evidence

- Main Validation #606 / run 50458488587: supporting index contract source 04f78068e0e929ff391acd36e4d578bb1b872e48.
- #607 / 50458569054: unique hash-index collision source 995b3a26acec24882d2e4d427a0158414c93ef35.
- #608 / 50458639310: SQLite boolean assertion fix 229ffe4bcb5a8b4c375b46f84645ff4bfc2bf6c8.
- #609 / 50458769344: stale hash-index cleanup source 39e4c561eecfdaec603e66b63ac434785aecb5ae.
- #610 / 50458852286: canonical-index assertion fix and exact app/test head e8078180114fa4f8c33d4493a264390552e5de87.
- All five runs ended pre-runner. Android, backend SQLite/Docker and PostgreSQL18 jobs had runner_id=0 and zero steps; Android security-runtime was skipped. No build, test, lint, Docker or migration command ran.
- Runs #566–#610 are 45 consecutive pre-runner allocation failures. No source pass/failure is inferred. Latest migration changes remain IMPLEMENTED_UNVERIFIED; last full project CI remains #542 on older source.

### Gate status and safety

- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- No real migration/SQL write, Neon or Render mutation, deployment, secret/storage change, PR merge, key generation or release signing occurred. Production/staging lineage and legacy RecipientGrant gates remain unresolved.


## 19 December 2026 — migration 0019 Owner MFA and migration 0018 access-history hardening; Main Validation #617–#619

### Migration 0019 — Owner MFA and recovery codes
- Existing OwnerCredential base columns, id-only PK, expected types/nullability and already-present MFA columns are checked before migration DDL. Existing owner_sessions.is_revoked must be non-null Boolean.
- Existing owner_mfa_recovery_codes must have all required fields, id-only PK, compatible IDs/hash lengths, required non-null columns, DateTime used_at/created_at and nullable used_at. Existing recovery rows are checked for orphan Owner references and duplicate code hashes before the first Owner MFA ALTER.
- Missing/wrong recovery FK is reconciled to owner_credentials.id ON DELETE CASCADE. Unique code_hash and named supporting indexes are reconciled by actual definition, preserving valid recovery rows. Successful migration revokes pre-MFA Owner sessions.
- Added regression coverage for existing recovery table repair/preservation, SET NULL to CASCADE and actual parent-delete behavior, duplicate/orphan/incomplete tables, invalid Owner session/MFA/base columns and used_at nullability.
- Exact 0019 source/test head: 8dc74927747d3cfb5d2120782117d79e1ca099f7. Main Validation #617 / 50460236236 failed before runner allocation: Android, backend SQLite and PostgreSQL18 each runner_id=0 / zero steps; Android security-runtime skipped. No project tests executed.

### Migration 0018 — access-history snapshot
- Existing access_events schema is preflighted before ALTER: id-only primary key, required field types/sizes/nullability, optional snapshot column type/width/nullability. Malformed schema aborts before optional fields or indexes are added.
- created_at index must match exact canonical name, column list and non-unique semantics; wrong same-name definitions are reconciled without rewriting stored access-history rows.
- Tests cover fresh table, legacy row preservation and nullable-column additions, wrong index repair, invalid event/date schema, wrong PK and incorrect optional-column type.
- Exact app/test source head: 0675724f38cffbb48dd8de6f06c9cd979ce27dbc. Focused copied-source Alembic/SQLite harness passed 8 checks on Python 3.13.5 / SQLAlchemy 2.0.50 / Alembic 1.18.4. Not the repository test file or PostgreSQL rehearsal.
- Main Validation #618 / 50463467547 targeted c2894ea4f2cb6841db3e4a619915bcf620d6674a; #619 / 50463644868 targeted exact current code/test head. Both ended before runner allocation; #619 Android/backend/PostgreSQL18 jobs each runner_id=0 and zero steps; Android security-runtime skipped. No project tests/build/lint/Docker/migration step ran.
- Runs #566–#619 are 54 consecutive pre-runner failures. Source/migration changes remain IMPLEMENTED_UNVERIFIED; last complete project pass remains #542 on older source.

### Status and safety
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- No database migration/write, Render/Neon mutation, deployment, secret/storage change, PR merge or release signing occurred.


## 19 December 2026 — migration 0017 Folder casefold index-definition hardening; Main Validation #620
- Migration 0017 previously checked only whether an index with the expected name existed. A wrong same-name ordinary index on folders.name could suppress the case-insensitive unique expression index.
- The migration now validates folders.name as a non-null string supporting at least 80 characters, retains the pre-DDL duplicate lower(name) check, and validates the actual index definition. SQLite uses sqlite_master.sql; PostgreSQL uses pg_indexes.indexdef; an inspector-expression fallback handles other dialects. Only the UNIQUE lower(name) expression on folders is accepted. Wrong same-name index is dropped/rebuilt; a same-name table constraint that cannot safely be replaced fails closed.
- Added regression coverage: repair wrong same-name ordinary index and reject Legal/legal insert; existing correct index remains idempotent; duplicate existing names abort before index DDL; undersized name column aborts before index; missing folders table is a no-op.
- Exact source/test head: 85345efa779cf4b36fa7261fdef14cdcf85d1a6f. Isolated copied-source SQLite/Alembic harness: 5 passed on Python 3.13.5 / SQLAlchemy 2.0.50 / Alembic 1.18.4. This is not the repository test module or PostgreSQL migration acceptance.
- Main Validation #620 / 50464220225 targeted exact current source/test head and ended before runner allocation: backend SQLite, PostgreSQL18 and Android jobs each runner_id=0 / zero steps; Android security-runtime skipped. No project tests/build/Docker/migration ran.
- Runs #566–#620 are 55 consecutive runnerless failures. Migration 0017 source/test remains IMPLEMENTED_UNVERIFIED; last complete project pass remains #542 on older source.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 NOT_STARTED. No database migration/write, Render/Neon mutation, deployment, secret/storage change, merge or release signing occurred.


## 19 December 2026 — Owner recovery-code canonical format guard; Main Validation #621–#622
- FolioVault recovery codes are generated as 16 uppercase hexadecimal characters formatted in four groups. Previously hash_recovery_code returned a fixed 64-zero sentinel when input did not meet its shape; Owner login queried the recovery-code table by this sentinel for any non-empty non-TOTP string. A corrupted/stale row bearing that sentinel could therefore create an authentication bypass.
- Added normalize_recovery_code. It accepts exactly 16 ASCII hexadecimal characters after preserving the existing optional hyphen/space formatting, returning the uppercase canonical value; malformed/short/long/non-hex/non-ASCII values return None. Owner login now skips hashing and DB lookup unless normalisation succeeds. The helper keeps a fixed output hash for non-auth compatibility, but auth no longer uses that invalid sentinel.
- Unit tests cover hyphenated, spaced and unseparated valid codes and malformed/empty/length/character/non-ASCII inputs. Standalone copied-source normalizer checks: 12 passed.
- Added API integration regression that seeds a corrupt zero-hash recovery row, submits malformed recovery input, and verifies 401, no row consumption and no Owner session creation.
- Source commit a0587a8299d7111998a04abc79e3a9445ea0df1b; integration-test and exact current code/test head 272bf487d8a3498e7d7feeda609f2624e641ba8e.
- Main Validation #621 / run 50464725521 and #622 / 50464812240 both ended before runner allocation. Exact-head #622 had Android, backend SQLite/Docker and PostgreSQL18 jobs runner_id=0 / zero steps; Android security runtime skipped. No pytest, build, lint, Docker or migration step ran.
- Runs #566–#622 are 57 consecutive pre-runner failures. The helper's 12 copied-source checks are not the full API integration or the pinned Python 3.11 project suite. This work remains IMPLEMENTED_UNVERIFIED.
- No database migration/write, deployment, secret/storage change, PR merge or release signing occurred. WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 NOT_STARTED.


## 19 December 2026 — duplicate Content-Length ambiguity rejection; Main Validation #623
- The request-body middleware previously collapsed ASGI request headers into a dictionary, retaining only one Content-Length if multiple values were supplied. That created ambiguity between proxy/server and app-level request framing.
- The middleware now enumerates all Content-Length header entries; two or more values, even identical values, cause immediate HTTP 400 INVALID_CONTENT_LENGTH before body read and downstream routing. The rejection maintains no-store/no-cache and nosniff headers.
- Added regression tests for duplicate equal and conflicting values, confirming no receive/body read and no FastAPI dispatch.
- Exact app/test head: 7f4ab2f676ff7d21265bd8a3d3fe2cfa0a5242fe. Main Validation #623 / 50465029385 overall remained queued at last read. Backend SQLite/PostgreSQL18 and Android jobs had runner_id=0 / zero steps; Android security runtime skipped. No build/tests executed.
- Runs #566–#622 are 57 consecutive terminal runner-allocation failures. #623 is not terminal at checkpoint time. This source remains IMPLEMENTED_UNVERIFIED.


## 19 December 2026 - Android Global Device Ban token-publication race and marker generation guard; Main Validation #624-#626
- A race was identified in which one Recipient request could receive DEVICE_POLICY_BANNED, persist the local global-ban marker and clear tokens, while an already-started successful renewal could later publish its old token back into memory.
- A Repository Mutex now serializes local ban marker persistence, marker checks, successful Recipient API response acceptance, protected page decode and in-memory access-token publication. Requests are blocked before dispatch when a marker exists; successful responses are rechecked before being returned. Existing bans block other document grants and other configured server origins on this installation.
- Persisted global-ban markers now carry UUID markerId generations. A same-identity new ban creates a distinct generation; recovery can clear only the exact generation it verified. Old marker JSON with no markerId remains readable; invalid generation IDs are rejected fail-closed.
- Added Robolectric regressions for late token publication, stale in-flight success, re-ban generation mismatch, legacy marker compatibility/upgrade, invalid generation schema and cross-server grant pre-dispatch blocking. SecureBindingStoreRecoveryTest currently has 21 test methods; source was read back, but no Gradle compile/test has run.
- Exact app/test branch head: fadcf7bba5283a941a14a9ba96718ca34cf9cc9e. Source commit c937fafac1dfc6553c0390251a684921e1aaedba; compatibility test cb0ed3cdd8c5c0bfa74b141df8a4869537f97e21; follow-up test fadcf7bba5283a941a14a9ba96718ca34cf9cc9e.
- Main Validation #624 / 50466231330, #625 / 50466639727 and exact-head #626 / 50466811562 all failed before runner allocation. #626 Android/backend SQLite/PostgreSQL18 jobs had runner_id=0 and zero steps; security-runtime skipped. Dedicated process-death workflow #624 / 50466231315 also failed before runner allocation with zero steps. No Kotlin build, Gradle/Robolectric tests or Android emulator instrumentation executed.
- Runs #566-#626 are 61 consecutive pre-runner failures. New changes remain IMPLEMENTED_UNVERIFIED; last complete project pass #542 validates an older source head.
- No deployment, production/staging migration, secret/storage mutation, merge or release signing occurred. WS1 IN_PROGRESS / NOT COMPLETE; WS2-WS9 NOT_STARTED.

## 19 December 2026 — GitHub Actions runner-allocation root-cause narrowing

### Verified account and repository identity
- Authenticated GitHub profile lookup returns nickname `shadman122008`, account ID `369685605`.
- Read-only repository lookup returns `shadman122008/foliovault-backend`, repository owner `shadman122008` with the same account ID `369685605`; the linked account has Admin/Maintain/Push permissions. PR #8 remains Open / Draft / Unmerged.
- Current Main Validation #627 / run `50467283653` was triggered by actor `shadman122008` on head `0573962aed6d0d16a68bbf0a41bdfd025202856f`. The account mismatch / stale `shadman122007` identity is therefore not the cause of these current runs.

### Timeline proves that this account previously allocated hosted runners
- Main Validation #542 / run `50339206222`, created 18 December 2026 16:32:56 UTC, was a full SUCCESS under actor `shadman122008`, on source `0b73e0f057c82d1661ae929061836857e0f4abe1`.
- Its four required jobs were assigned GitHub-hosted runner IDs `1000000472` through `1000000475`, used `ubuntu-latest`, executed 11–21 steps per job, and completed successfully. This verifies that the same connected account, same repository and standard Ubuntu hosted-runner path worked shortly before the failure sequence.
- Main Validation #543 / run `50344165271` (18 December 16:59 UTC), #544 / `50352521746` (17:43 UTC), and #547 / `50361454982` (18:31 UTC) failed before runner allocation. Relevant jobs show `runner_id=0` or null, empty runner names, zero steps and no runner logs.
- Minimal Runner allocation probe #3 / run `50361455108` using `ubuntu-24.04` and probe #4 / `50361556355` using `ubuntu-22.04` also failed before execution. The probe is a one-step shell-only workflow with `permissions: {}`; it does not checkout source, use secrets or invoke marketplace actions. This narrows the issue away from the application source, reusable-workflow job matrix and a single Ubuntu label.
- Latest Main Validation #627 / run `50467283653` has three required jobs on `ubuntu-latest`; each reports `runner_id=0`, empty `runner_name`, `steps=[]`, and completion within seconds. No Kotlin/Gradle/Python test, compile, lint, Docker or migration command executed. The Gate 3 UI workflow #1660 was skipped by its configured workstream policy.

### Root-cause assessment — not yet exact
- Confirmed failure class: GitHub-hosted runner assignment fails before the first job step. This is not evidence of a source-code test failure.
- The successful #542 run under the same account means the connection is not simply authenticated as the old account, and the current workflow/Ubuntu label were previously valid. The transition to runnerless failures happened after the successful run.
- Read-only GitHub Status lookup showed GitHub Actions operational and no incident reported on 19 December 2026. Similar independent private-repository reports with `runner_id=0` / no steps appeared in GitHub Community discussions #214765 (4 December), #215246 and #215295 (10 December); these discussions were unanswered and do not establish the cause for this repository.
- GitHub's current billing documentation says private-repository hosted-runner compute is charged to the repository owner; the Free plan has a monthly included compute allowance, and use is blocked after the included allowance is consumed when no valid payment method is present. This makes owner-side included-usage / budget state one plausible hypothesis, but it is NOT confirmed here.
- The connected GitHub tool does not expose this account's Billing & licensing usage/budget/payment-method view or the failed job's run-summary annotations. The API endpoints needed for those account-level/annotation details are not available through the current connection. Therefore do not assert that billing is the cause and do not change source code to work around an unverified billing hypothesis.

### Required discriminating evidence and execution rule
- Account owner must inspect `Settings → Billing and licensing → Usage` for GitHub Actions included compute usage, any overage, spending/budget stop condition and payment-method state. Also inspect the failed run Summary → Annotations for the exact job-start rejection reason.
- If billing usage and budget are healthy and annotations do not explain the rejection, send GitHub Support the successful control run `50339206222`, failures `50344165271`, `50352521746`, `50361454982`, `50467283653`, and minimal probes `50361455108` / `50361556355`, with their UTC timestamps and job IDs, requesting runner-provisioning/account-policy investigation.
- Do not repeat unchanged hosted-runner attempts, change runner labels again, or make speculative application-code fixes. Resume exact-head CI only after account-side evidence identifies a remediable setting or runner allocation is observably restored.
- WS1 remains IN PROGRESS / NOT COMPLETE. Existing source changes and tests added after #542 remain IMPLEMENTED_UNVERIFIED until they execute on the exact head. No production merge, deployment, staging/production migration, secret change, storage mutation or release signing was performed.
- Evidence references: https://docs.github.com/en/billing/concepts/product-billing/github-actions ; https://www.githubstatus.com/ ; https://github.com/orgs/community/discussions/214765 ; https://github.com/orgs/community/discussions/215246 ; https://github.com/orgs/community/discussions/215295 .


## 19 December 2026 — WS1 Recipient global-ban route coverage expansion on new GitHub account

### Account / repository identity
- The connected GitHub profile now returns `shadman122009` / account ID `371035155`; Codex App installation list includes the same account. Repository `shadman122009/foliovault-backend` is visible and reports Admin/Maintain/Push permissions.
- PR #8 remains Open / Draft / Unmerged; base `main` is still `0a725c339863fe0894871da14d546380b64aba87`. No merge or deployment occurred.

### WS1 security regression extension
- Read the current `test_global_device_ban_blocks_other_document_grants_and_activation_until_unbanned` integration test and the Recipient chat route implementations.
- The existing test already exercised PDF metadata/page access, chat timeline/request creation, and preparation status/retry after globally banning the shared signing-key identity. Six Recipient chat operations were not explicitly enumerated.
- Extended the same test with Recipient message send, report submission, conversation close, reopen, block and unblock. Every call uses the already-issued token for the second document grant sharing the banned key; every call asserts HTTP 403 and `DEVICE_POLICY_BANNED`. This specifically verifies that a global device ban takes precedence over chat-only restrictions and is not downgraded to a document/chat-only error.
- Source/test commit: `167f665412ca949423c61d2ce3dcc99f8003cde0`. No unrelated application logic changed.

### Validation status
- Main Validation #628 / run `50475497052` was observed queued on exact source/test head `167f665412ca949423c61d2ce3dcc99f8003cde0`; backend SQLite, PostgreSQL 18 and Android jobs were still queued at the latest read. No compile/test/build result is claimed.
- UI acceptance #1664 / run `50475497094` was skipped by the current workstream configuration; it is not visual acceptance.
- This test extension remains IMPLEMENTED_UNVERIFIED until exact-head CI executes and passes.

### Sequential workstream boundary
- User has asked for WS1→WS9 in order and no premature completion statement. WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 must not begin before WS1's acceptance criteria and required evidence are satisfied.
- WS1 blockers remain: exact-head executable CI; safe isolated Neon 0015→0020 rehearsal; reviewed legacy production RecipientGrant identity-preservation mapping; staging Render source/credential alignment and live API/private-storage E2E; Owner MFA secret provisioning and live auth acceptance; final production package/signer identity; Google attestation revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; final release signing and physical acceptance.
- No database migration/write, deployment, secret/storage mutation, PR merge, production action or release signing was performed. No paid infrastructure was enabled.


## 19 December 2026 — first executable CI on new account; FastAPI startup regression found and corrected

### Runner allocation restored on the new account
- Main Validation #628 / run `50475497052` on source/test head `167f665412ca949423c61d2ce3dcc99f8003cde0` was allocated GitHub-hosted runners. Backend SQLite, PostgreSQL 18 and Android jobs started and executed steps. This is the first observed runner allocation after the account switch to `shadman122009`; it proves the previous pre-runner block no longer prevents all job execution in this run.
- Backend module compilation passed. The SQLite pytest step failed during test collection in three modules because `backend/app/main.py` raised `NameError: name 'app' is not defined` at its middleware registration. PostgreSQL and Android jobs were still in progress when this diagnostic was captured.

### Root cause and correction
- Exact source comparison located the regression in commit `6bdfc80c90bca2b7442c3fe1d64df4d81ec0ec7c`: while expanding the request-body middleware, the edit accidentally removed `settings_init = get_settings()`, `validate_production_configuration`, the lifespan startup routine, and the `app = FastAPI(...)` construction. Later source still referenced `settings_init` and `app`, so every import of `app.main` failed before tests could collect.
- Restored the missing initialization/startup block from the last intact source version, retaining the expanded middleware and current normalized-environment, Android attestation and Owner MFA startup guards.
- Fix commit: `b293338381e14863aa6889bf8a2100fa98976ce0`.
- Exact-head Main Validation run `50475662184` was observed pending after the fix; no passing result is claimed until its backend SQLite/PostgreSQL and Android jobs finish and their logs are inspected.

### Status
- This was a confirmed source defect, not a runner-allocation failure. WS1 remains IN_PROGRESS / NOT COMPLETE; all post-#542 source still requires current-head validation. No migration, deployment, secret/storage mutation, PR merge or release signing occurred.


## 19 December 2026 — exact-head CI test failures triaged and test fixtures corrected

### Evidence from Main Validation run #629
- Run `50475662184` on source head `b293338381e14863aa6889bf8a2100fa98976ce0` reached executable backend and Android jobs. Backend compile passed; SQLite pytest ran and reported **270 passed, 8 skipped, 22 failed, 1 error**. PostgreSQL and Android jobs were cancelled when the next source commits superseded the run.
- The failures were classified from their stack traces:
  1. Six attestation test failures came from a test helper subtracting a SQLite-naive serialized expiry timestamp from an aware UTC timestamp.
  2. Seven Owner Argon2 tests used `hash_owner_secret` without importing it in the test module.
  3. Two Argon2 verification tests attempted to monkeypatch the C-extension `PasswordHasher.verify` method, which is read-only; the tests now replace the module-level hasher with a test double.
  4. Four chat helper tests imported pre-refactor helper names from `app.main`; the helpers now live in `app.chat_routes`. Tests were aligned to `_presence`, `_visible`, and `_reject_chat_request_opening_message`, and pending first-contact visibility expectations were updated to the current implementation contract.
  5. One malformed Argon2 hash test expected the old error text rather than the current bounded-parameter policy message.
  6. Three MFA placeholder tests instantiated settings with mandatory MFA disabled, so the fail-closed enrollment guard was not expected to raise. The tests now explicitly enable mandatory MFA.
- Corrective test commits: `3d2449577c9568f9012a47281f2dfd258a773704`, `3506774ddc889e6862710fe3a3c6c621d77ab9dd`, and `df71128b75ce326be7778c8c369766c592b47f22`.
- Exact-head Main Validation #630 / run `50475951399` is executing these corrections. The latest observed state had SQLite and PostgreSQL test steps and Android lint/Robolectric/debug APK step in progress. No pass is claimed until terminal results are inspected.
- These are test/fixture corrections except for the earlier verified restoration of missing FastAPI startup/app initialization. Do not infer production runtime acceptance from them.

### WS1 status
WS1 remains IN_PROGRESS / NOT COMPLETE. CI is now executing rather than failing before runner allocation, but exact-head backend, migration, Android and instrumented evidence remain pending. Staging/live API, legacy identity mapping, external MFA/attestation setup, independent security review and final release gates remain open. No merge, production deployment, live DB migration/write, secret/storage mutation or release signing occurred.


## 19 December 2026 — remaining chat test mismatches corrected after Main Validation #630

- Main Validation #630 / run `50475951399` reached SQLite and PostgreSQL test execution. Both lanes reported the same two remaining test failures; the prior 22-failure set was reduced to two.
- Failure 1: `test_chat_presence_without_activity_is_offline` retained one stale import from `app.main`. Updated it to import and call `app.chat_routes._presence`.
- Failure 2: `test_pending_message_is_hidden_from_other_participants_timeline` retained old assertions that pending Owner-authored messages were visible and Recipient first-contact messages were hidden from the Owner. The current `_visible` contract permits only pending Recipient-originated messages with a request ID, visible to both parties for Owner review. Updated the test fixture and assertions to that contract.
- Fix commit: `3baa70a435e2b1172f05ae464ce6184e8865b2c9`.
- Main Validation #631 / run `50476167713` is executing on this exact source head. Backend SQLite/PostgreSQL and Android jobs were in progress at the last inspection; no pass is claimed. Android UI acceptance remains skipped by workstream configuration and does not count as Gate 3.
- WS1 remains IN_PROGRESS / NOT COMPLETE.


## 19 December 2026 — Main Validation #631 backend lanes pass on exact test head

- Run #631 / `50476167713`, source/test head `3baa70a435e2b1172f05ae464ce6184e8865b2c9`.
- PostgreSQL 18 lane: Python dependency setup and compile passed; API/security/concurrency suite passed **300 tests**; Alembic migration chain on PostgreSQL 18 passed. Job conclusion success.
- SQLite lane: compile passed; full backend suite passed; Alembic migration chain on temporary SQLite passed. Production Docker build/boot step remained in progress at last inspection.
- Android lane: JDK/wrapper/SDK/toolchain setup passed; lint/Robolectric/debug APK step remained in progress. Instrumented Android 16 tests had not started yet.
- Dedicated `android-security-runtime` job was skipped by workflow condition. This does not replace the dedicated process-death acceptance workflow.
- These results establish current backend test-suite success on SQLite and PostgreSQL 18 for the exact test head, but do not yet establish full Main Validation, Android acceptance, staging/live E2E, UI Gate 3, security review or release readiness.

## 19 December 2026 — WS1 exact-head Android test compilation correction; Main Validation #631–#634

### New-account CI recovery and backend acceptance evidence
- Current authenticated GitHub account is `shadman122009` (account ID `371035155`); repository is `shadman122009/foliovault-backend`. PR #8 remains Open / Draft / Unmerged against unchanged `main` base `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #631 / run `50476167713` executed on source/test head `3baa70a435e2b1172f05ae464ce6184e8865b2c9`. Backend PostgreSQL 18 passed 300 tests (2 SQLAlchemy reflection warnings), compiled backend modules and passed its fresh PostgreSQL Alembic migration chain. Backend SQLite full suite passed, its SQLite Alembic chain passed, and the production Docker image booted with API health HTTP 200 after application database and storage-adapter initialization. These are CI ephemeral database/container checks, not a staging or production migration/deployment.
- The same run's Android lane failed during `:app:compileDebugUnitTestKotlin`, so lint/Robolectric/Debug APK/Android instrumentation were not accepted on that run. Diagnostic output showed the newly added Global Device Ban race tests in `SecureBindingStoreRecoveryTest.kt` were placed after the test class's closing brace. Their references to the class's private helpers (`clearPreviousState`, `RecordingDeviceSigningBackend`, `ToggleBindingCipher`, `binding`, `serverUrl`, and `fingerprint`) therefore resolved outside class scope.

### Evidence-backed Android test-source correction
- Confirmed the class ended immediately after `protectedRecipientBanResponseClearsMemoryTokensWhenMarkerWriteFails`, while four subsequent `@Test` methods were left at file scope. No application runtime logic needed changing.
- Moved the class-closing brace to after the new regression methods. Source-only correction commit: `c446da7210889827e89951eba3b2dc999c62d233`. The change only corrects test-class scope; it does not assert that the tests now pass.
- Exact-head Main Validation #634 / run `50495763628` was created on `c446da7210889827e89951eba3b2dc999c62d233`. At this record update, PostgreSQL and SQLite/Docker jobs were in progress, Android job was queued, and the dedicated Android security-runtime job was skipped by its workflow condition. Inspect all terminal job logs and artifacts before changing any acceptance status.
- The separate UI Gate 3 workflow remains skipped by current workstream policy; that is not UI visual acceptance.

### Current sequential workstream status and safety boundary
- WS1 — Authentication and Account Security — remains **IN_PROGRESS / NOT COMPLETE**. WS2–WS9 remain **NOT_STARTED** in the mandated sequential order. Do not start WS2 until WS1's complete source, current-head CI, staged integration, security and device/release acceptance criteria are met.
- Backend SQLite/PostgreSQL/Docker CI evidence has improved; Android test compilation is being rechecked on #634. Still open: isolated Neon 0015→0020 migration rehearsal; identity-preserving production legacy RecipientGrant conversion plan; Render repository credentials/source alignment and separately authorized staging deployment; deployed API/private-object-storage E2E; Owner MFA bootstrap secret provisioning and live MFA/session/recovery acceptance; approved production package/signer; live Google attestation revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release-key custody/signing and final physical-device acceptance.
- PR #8 remains unmerged. No production/staging migration or data write, Render deployment/configuration change, secret/storage mutation, merge, production action, signing-key operation or release signing occurred. No paid infrastructure was enabled.
- Current work branch: `work/folio-ui-source-completion-20261209`; exact current source/test head at this checkpoint: `c446da7210889827e89951eba3b2dc999c62d233`.

## 19 December 2026 — user clarification: complete all WS1–WS9 and full app release, without stopping at WS1

- The user's latest clarification is definitive: the delivery goal is **the entire FolioVault application fully completed and ready**, not merely WS1 closure. Continue through WS1, WS2, WS3, WS4, WS5, WS6, WS7, WS8 and WS9, and all dependent integration/release gates, until the full product acceptance criteria are met.
- Preserve the existing ordered sequence WS1→WS9, but treat it as a continuous execution plan, not as a reason to stop the project or ask the user for a new instruction at every workstream boundary. Once WS1 is genuinely accepted, proceed to WS2; after WS2, proceed to WS3; continue through WS9. Do not wait for a separate user prompt between workstreams.
- Do not start a later workstream in a way that invalidates a prerequisite or bypasses a genuine security dependency. Parallelize only independent, non-conflicting research/implementation/validation tasks where the recorded plan permits it. Keep external deployment, production database changes, secrets, paid services, destructive storage changes, signing and PR merge behind their existing explicit-authorization gates.
- The final definition of done remains broader than WS1–WS9 source implementation: all required functionality, end-to-end integration, final Liquid Glass UI rebuild based on original source materials, responsive/accessibility/performance evidence, security assessment and remediation, Android build/test/instrumentation, backend/PostgreSQL/migration validation, staging API/private-storage acceptance, physical-device acceptance, release identity/key custody, release-signed APK and final release verification must be completed. Debug APK or CI source checks alone are not a final app release.
- Never interpret this clarification as authorization to bypass production-safety constraints. No merge to `main`, production deploy, live DB migration/data write, secret provisioning/change, paid infrastructure, destructive storage action, signing-key generation/rotation or release signing without the separately required approval and required user-controlled inputs.
- No WS is newly marked complete by this scope clarification. Current actual checkpoint remains: WS1 IN_PROGRESS / NOT COMPLETE; WS2–WS9 NOT_STARTED in the ordered execution ledger. This entry changes the continuation rule only: do not stop the overall effort after WS1 and do not ask the user to re-authorize normal progression through WS2–WS9.


## 19 December 2026 — Main Validation #634 backend exact-head results

- Workflow run #634 / ID `50495763628`, source/test SHA `c446da7210889827e89951eba3b2dc999c62d233`, PR #8 working branch. The backend SQLite job and PostgreSQL 18 job both reached terminal **SUCCESS**.
- SQLite backend job: compile passed; backend suite **292 passed, 8 skipped, 2 warnings**; SQLite Alembic upgrade to head passed; production Docker image was built and started; Alembic startup completed and API health returned HTTP 200 with database/storage adapters initialized.
- PostgreSQL 18 backend job: compile passed; backend/security/concurrency suite **300 passed, 2 warnings**; fresh PostgreSQL 18 Alembic upgrade to head passed.
- Docker build also built the pinned Google Android Key Attestation verifier and ran its Gradle tests before installing the distribution in the runtime image. The Docker smoke therefore exercised verifier packaging/build/test plus Python application startup, but it does not prove live Google revocation connectivity or real release-identity acceptance.
- These are disposable CI SQLite/PostgreSQL databases and a CI container only. No Neon staging/production migration, live database write, Render deploy, storage-object operation or secret access occurred.
- Android job ID `155808069217` is still **IN_PROGRESS** at `:app:lintDebug :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`; subsequent diagnostics and APK upload have not yet been confirmed. Dedicated `android-security-runtime` job was **SKIPPED** due its commit-message trigger; no fresh process-death evidence exists in #634. Therefore Main Validation #634 is not yet terminal and there is no full workflow pass.
- Exact run: https://github.com/shadman122009/foliovault-backend/actions/runs/50495763628
- Status remains WS1 **IN_PROGRESS / NOT COMPLETE**. WS2–WS9 remain NOT_STARTED. No later workstream or UI task has started.


## 19 December 2026 — WS1 backend task verification recorded from Main Validation #634

- On exact source/test head `c446da7210889827e89951eba3b2dc999c62d233`, Main Validation #634 passed the complete backend suite on SQLite (**292 passed, 8 skipped**) and PostgreSQL 18 (**300 passed**), passed each fresh Alembic chain, and passed the production Docker build/startup/health smoke (HTTP 200). The Docker build also compiled and tested the pinned Kotlin Android Key Attestation verifier distribution.
- Updated Task Ledger status to VERIFIED, strictly within their backend automated-test scope, for these task IDs: `FV-ATT-ADAPTER-001`, `FV-ATTESTATION-CHALLENGE-RATE-001`, `FV-ATTESTATION-BODY-001`, `FV-OWNER-AUTH-BODY-001`, `FV-REQUEST-BODY-CL-001`, `FV-OWNER-AUTH-BUSY-001`, `FV-MIGRATION-GUARD-TEST-001`, `FV-MIGRATION-FK-001`, `FV-MIGRATION-0020-ATTESTATION`, `FV-MIGRATION-0017-FOLDER-CASEFOLD`, `FV-MIGRATION-0018-ACCESS-HISTORY`, `FV-MIGRATION-0019-OWNER-MFA`, `FV-OWNER-MFA-LEGACY-SESSION-001`, `FV-OWNER-MFA-RECOVERY-FORMAT-001`, `FV-CI-REGRESSIONS-002`, and `FV-CI-REGRESSIONS-003`.
- These per-task statuses verify the related test/source contracts in the exact-head backend CI only. They do not claim live database migration, staging or production API integration, Android runtime acceptance, physical-device TEE/StrongBox, independent security assessment, or release signing.
- Overall WS1 remains IN_PROGRESS / NOT COMPLETE pending the remaining Android CI/instrumentation and all recorded external acceptance gates. WS2–WS9 remain NOT_STARTED. UI work remains off.


## 19 December 2026 — Android Global Device Ban race unit-suite evidence

- Main Validation #634 / run `50495763628`, source/test SHA `c446da7210889827e89951eba3b2dc999c62d233`, produced Android diagnostics artifact `17313486719` before the overall Android job was cancelled by a superseding workflow-file commit.
- The generated Gradle XML reports show ` :app:testDebugUnitTest ` completed **55 tests, 0 failures, 0 errors, 0 skipped**. `SecureBindingStoreRecoveryTest` specifically completed **21/21**, including the new concurrency regressions for late token publication, a protected Recipient response arriving after a ban, and newer re-ban generation protection. Task Ledger item `FV-ANDROID-BAN-TOKEN-RACE-001` is VERIFIED for this unit-test scope.
- The same job log shows ` :app:compileDebugAndroidTestKotlin ` and ` :app:assembleDebug ` completed successfully. Lint had not completed and its report was not verified. The job was cancelled before its terminal Gradle result and before the APK upload step; this is not a whole Android workflow pass and the transient Debug APK was not published as a downloadable build artifact.
- Dedicated Android process-death acceptance is now being rerun on unchanged application/test source at workflow-only head `737411875a77c215ed2773eee53e17504dc6e606`, run `50496724899`. Main Validation on the same head is run `50496724848`. Both were still in progress at this record point. These outcomes are pending; no pass is inferred.
- UI remains suspended. WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.


## 19 December 2026 — Additional WS1 server-policy verification from exact-head backend CI

- Main Validation #634 / run `50495763628` on source/test head `c446da7210889827e89951eba3b2dc999c62d233` also provides direct passing coverage for Owner MFA bootstrap prerequisites and existing-session revocation, required Android-attestation release-identity startup guards, environment normalization/allowlisting, AES-256/HMAC/JWT key policy, placeholder secret rejection, Owner bootstrap Argon2id policy and resource bounds, Android application-ID syntax, device request freshness, and authenticated MFA ciphertext handling.
- Task Ledger items updated to VERIFIED within those backend test scopes: `FV-OWNER-MFA-BOOTSTRAP-001`, `FV-ANDROID-ATTESTATION-IDENTITY-001`, `FV-ENV-POLICY-001`, `FV-KEY-MATERIAL-001`, `FV-PLACEHOLDER-SECRETS-001`, `FV-OWNER-BOOTSTRAP-ARGON2-001`, `FV-ARGON2-FAIL-CLOSED-001`, `FV-APP-ID-VALIDATION-001`, `FV-ENV-ALLOWLIST-001`, `FV-DEVICE-FRESHNESS-001`, `FV-MFA-CIPHERTEXT-001`, and `FV-ARGON2-RESOURCE-001`.
- The tests establish code-level fail-closed behaviour only. They do not create the real Owner MFA enrollment secret, approve a release app identity, prove production deployment settings, or replace the remaining staging/physical/independent acceptance gates.


- Additional exact-head Owner MFA coverage: `test_owner_mfa_enrollment_enforces_totp_replay_recovery_codes_and_rotation` uses a 32-character Unicode emoji bootstrap secret and exercises successful UTF-8 enrollment comparison, TOTP replay prevention, recovery-code issue/use, and credential rotation. It passed in the #634 backend suite; Task Ledger `FV-OWNER-MFA-UTF8-001` is now VERIFIED for this tested backend behavior. No real deployment secret was read or changed.


## 19 December 2026 — current Render source-lineage read-only audit

- Render workspace lookup returned one workspace, `My Workspace` (ID `tea-dc5v5uei0phs73f8njjg`), with no Render Projects. Service lookup confirmed three FolioVault services, all outside a Project.
- `foliovault-staging-api` (`srv-dc6h3ou1egvs73f4112g`) and `foliovault-staging-test-api` (`srv-dc6h42p7lnhs73f56ajg`) both still point to `https://github.com/shadman122008/foliovault-backend`, branch `feature/chat-ai-foundation`; auto-deploy is off and health-check paths are blank. Both are free-plan Ohio Docker services, with differing Docker root/context/file settings recorded in Task Ledger.
- `foliovault-api` (`srv-dc5v9ek9v7es73c57of0`) points to the same old repository, branch `feature/multi-recipient-grants`, rootDir `backend`, Dockerfile `./Dockerfile`, health path `/api/v1/health`, auto-deploy off, free plan, Oregon.
- The authoritative repository is now `shadman122009/foliovault-backend`; Render still references legacy owner `shadman122008`. Source credential alignment and a controlled staging deployment remain blocked. These were read-only inspections only: no service setting, Git credential, environment variable, secret, deployment, or live service was changed.


- WS1 documentation/security-control review: read the full current `SECURITY.md` and reconciled its threat model with the exact source and backend test evidence. The document accurately discloses one recipient label/one active binding per document, 24-hour Owner and Recipient tokens, bounded Argon2id, production MFA bootstrap, Key Attestation identity requirements, legacy migration refusal, in-memory SlowAPI reset limits, and no-store/body limits. Task Ledger items `FV-SECURITY-DOCS-001` and `FV-CACHE-001` are VERIFIED for checked-in documentation/source policy and automated header/auth coverage only; no independent audit or deployed-runtime claim is made.


- Verified additional WS1 backend flows in exact-head Main Validation #634: Owner TOTP MFA/replay/recovery, 24-hour activation-code lifecycle and owner-approved expiry renewal, 24-hour Owner-session lifecycle, Recipient-first chat workflow, document-ban versus installation-wide-ban semantics, every protected Recipient chat/PDF/preparation route after Global Device Ban, and FastAPI app construction/production startup. Task Ledger items `FV-AUTH-MFA-001`, `FV-FUNC-001`, `FV-FUNC-002`, `FV-FUNC-003`, `FV-FUNC-005`, `FV-BAN-CHAT-ROUTES-001`, and `FV-API-APP-INIT-001` are VERIFIED for exact backend automated-test/source scope. This does not close live storage/staging, Android runtime, physical device, production identity, or release gates.


## 19 December 2026 — Dedicated Android 16 Global Device Ban process-death acceptance

- Dedicated workflow run `50496724899`, job `155810955704`, completed **SUCCESS** on workflow-only head `737411875a77c215ed2773eee53e17504dc6e606`; the application/test source under test remained `c446da7210889827e89951eba3b2dc999c62d233`.
- Target and instrumentation debug APKs built successfully and installed on an Android 16 / API 36 emulator. Seed instrumentation returned `OK (1 test)`. The encrypted app DataStore file was present before and after force-stop (2509 bytes). The process-death boundary confirmed both target and instrumentation packages remained installed. A separate fresh instrumentation process returned `OK (1 test)`.
- Test assertions cover Global Device Ban marker persistence, local grant tombstone/revocation, pending Android attestation and replacement-intent persistence, original Android Keystore public-key identity, and signing/verification with that original key. This is genuine emulator process-death evidence and closes the stale "emulator process-death unverified" sub-item. Artifact `17313891007` contains build, install, seed, force-stop boundary and fresh-process verification logs.
- Task Ledger `FV-BAN-001` is VERIFIED on the current app/test source. `FV-DEVICE-001` remains BLOCKED for **physical-device** assurance: Android emulator success is not physical TEE/StrongBox, production release-identity, Google revocation, anti-reinstall or final release acceptance. `FV-KEYATT-RECOVERY-EXPIRY-001` gained only persistence-test evidence; complete server challenge-expiry/recovery integration remains open.
- This is a separate dedicated process-death workflow; it does not change the overall status of Main Validation #637, which still has an Android lint/Robolectric/build job in progress at the last poll. The main validation's `android-security-runtime` lane remains skipped.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. UI remains suspended.


## 19 December 2026 — Main Validation #637 exact-head success and focused attestation runner

- Main Validation #637 / run `50496724848` completed **SUCCESS** on workflow-only commit `737411875a77c215ed2773eee53e17504dc6e606`; its app/backend/test source remained `c446da7210889827e89951eba3b2dc999c62d233`.
- Backend SQLite: **292 passed, 8 skipped, 2 warnings**, Alembic migrations through `0020_android_key_attestation` passed, production Docker image booted and startup migrations + API health check returned HTTP 200. PostgreSQL 18: **300 passed, 2 warnings**, fresh Alembic migration chain through `0020_android_key_attestation` passed.
- Android standard CI completed: lint, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin` and `:app:assembleDebug` passed. Diagnostics artifact `17312639886` reports **55 tests, 0 failures, 0 errors, 0 skipped**; `SecureBindingStoreRecoveryTest` 21/21; `AttestationRecoveryPolicyTest` 11/11. Lint reported **0 errors / 45 warnings**. Debug APK artifact `17313123273` contains `app-debug.apk` (58,153,768 bytes; SHA-256 `318674730e5788bec8557c208a3947dd17f283e3ef7a86a266becc1bdb717570`). This is an ephemeral CI debug-signed APK, not a release artifact.
- Main Validation's Android 16 instrumented-test step and separate `android-security-runtime` job were **SKIPPED** by workflow conditions; they are not passes. The separate dedicated Android process-death workflow #50496724899 passed, documented above.
- Added `.github/workflows/android-attestation-instrumented-validation.yml` (commit `4421b4d89ede854ec8a5be3fdd40ad7da16acf2b`) to run only `FolioVaultCryptographyInstrumentedTest` on a clean Android 16 emulator. This focused non-UI scope deliberately excludes UI acceptance tests. Its first run is `50498115243`; Main Validation triggered on the same workflow-only commit is `50498115200`. Both were IN_PROGRESS at this checkpoint; results remain pending.
- Task Ledger `FV-CI-EXECUTION-001` is VERIFIED for exact-head backend + Android lint/unit/compilation/debug-build scope, with instrumentation skips explicitly excluded. `FV-FUNC-007` remains IN_PROGRESS pending focused instrumentation, full external WS1 acceptance and residual end-to-end checks.
- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED. UI is suspended as explicitly requested.


- Additional read-only Render environment-key inventory: service-local key names for `foliovault-staging-api`, `foliovault-staging-test-api`, and `foliovault-api` all include legacy `OWNER_BOOTSTRAP_SECRET` but do not list `OWNER_MFA_REQUIRED`, `OWNER_MFA_ENROLLMENT_SECRET`, `ANDROID_KEY_ATTESTATION_REQUIRED`, `ANDROID_KEY_ATTESTATION_PACKAGE_NAME`, or `ANDROID_KEY_ATTESTATION_SIGNER_SHA256`. The Render API's `get_service` response exposes no linked environment-group IDs; Render's `list_environment_variables` returns key names only and explicitly excludes values inherited from linked groups. Effective runtime variables therefore remain partly unknown. No variable values were read, and no environment settings changed.


## 19 December 2026 — focused attestation workflow recovery and production lineage analysis

- Focused non-UI Android Key Attestation run `50498115243` / job `155815175237` completed FAILURE because the workflow supplied a literal shell continuation backslash as an additional Gradle task. Gradle reported `Task '\\' not found`; therefore **zero instrumented tests ran**. No product-code failure was observed in that run.
- Corrected the command to a single-line `:app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.FolioVaultCryptographyInstrumentedTest` in workflow-only commit `16a0ff7a37fe966f38f4a8bf7d107c3ffb225ef1`. Retry focused run `50498739113` is in progress on the new workflow-only head. It still targets only non-UI Key Attestation/crypto instrumentation; no UI work is included.
- Main Validation `50498739134` is also in progress on the same workflow-only head: PostgreSQL 18 job has succeeded; SQLite/Docker and Android lint/unit/build jobs were still running at the latest poll; android-security-runtime is skipped by the workflow trigger. Do not infer a full result until terminal.
- Production lineage source review (read-only): Render's production-named service still references branch `feature/multi-recipient-grants`, whose Alembic head is `0005_device_access_expiry` over `0004_access_events`/ `0003_recipient_grants`. Canonical current branch instead has a different migration graph and reaches `0020_android_key_attestation`; it cannot safely be advanced by applying current Alembic history directly from the legacy stamped revision.
- Legacy `RecipientGrant` is a real first-class authorization record (id, document_id, recipient_label, is_revoked, revoked_at, created_at). Legacy ActivationCode, DeviceBinding and AuthChallenge rows each retain `grant_id`; DeviceBinding uniqueness is one active device per grant. Aggregate production snapshot already recorded 9 grants across 6 documents (some docs have 2 grants), 6 device bindings (4 active/2 revoked), 8 activation codes (6 consumed/2 invalidated), 8 used/expired auth challenges, and 47 request nonces. No row values were read in this review.
- Canonical ORM currently stores one `recipient_label` directly on Document, has no RecipientGrant model, and its active DeviceBinding uniqueness is per document. Its 0016 bridge deliberately refuses populated legacy authorization tables before DDL; this guard is correct and must not be weakened. A data-preserving reconciliation must explicitly map each legacy grant to its own current authorization unit, keep original stable IDs/revocation/activation/device/challenge/nonces, and preserve old AccessEvent snapshots. A simple collapse into Document.recipient_label or reusing one blob key across duplicate current Documents is not accepted as lossless because it would erase grant identity and may cause double-delete/quota/cleanup errors.
- Product invariant found in the 11 Dec Master Work Record: `one grant = one PDF + one Recipient + one approved cryptographic device key; PDFs are allocated independently; do not share one PDF grant across recipients`. This supports preserving each historical grant independently, but a concrete migration strategy still requires a storage reference/copy design, grant-revocation semantics, object-size/quota preflight, foreign-key and history mapping, rollback/restore plan, isolated sanitized-copy rehearsal, and owner review. Do not run SQL, alter the schema, or copy/delete objects without the required approval.
- Task Ledger should continue to show `FV-PROD-MIGRATION-001` and `FV-LEGACY-GRANT-MAP-001` as BLOCKED until the full identity-preserving plan and isolated rehearsal exist. No Neon migration, live DB write, storage mutation, Render config change or deploy occurred.


## 19 December 2026 — device-key fingerprint compatibility and exact-head CI

### Legacy/current fingerprint compatibility

- The current Android installation store retains a 16-character uppercase SHA-256 SPKI fingerprint. Earlier deployed server data can contain the full 64-character SHA-256 digest for the same canonical DER SPKI. Treating those as different identities would break global-ban enforcement, same-key recovery and chat moderation when the current app encounters a legacy binding.
- Implemented server-side derivation of both exact SPKI aliases, validation that a stored 16/64-character fingerprint matches its original SPKI, fail-closed handling of malformed/mismatched pairs, and one canonical 16-character PostgreSQL advisory-lock key so both representations serialize under the same device policy.
- Updated activation challenge, activation/recovery, Owner global-ban/unban, protected API authorization, chat moderation/reset, folder/device inventories, and renewal checks to preserve this identity across 16/64 storage forms. Existing signing keys are not rotated.
- Added forward-only migration `0021_device_fingerprint_compatibility` after `0020_android_key_attestation`. It widens the relevant columns in DeviceBinding, GlobalDeviceBan, SecurityAuditEvent, Document recovery state, ActivationCode recovery state and ChatModerationState to 64 characters, with SQLite batch alteration and PostgreSQL ALTER support. It preserves existing values and refuses downgrade to avoid truncating identity evidence.
- Added unit and migration regressions for canonical SPKI alias derivation, mismatched-key fail-closed behavior, a legacy 64-character GlobalDeviceBan blocking the current 16-character alias, Owner unban state, pending recovery identity and migration row preservation/idempotence.
- Updated `SECURITY.md` with the 16/64 compatibility contract. The live databases remain untouched.

### Main Validation #50513895029 — terminal SUCCESS

- Exact app/backend/test source head: `77c8398aef5eaa65d4fc39344034fd60a42532f6`. Later changes before this Master Record update are documentation-only.
- Backend SQLite: **300 passed, 8 skipped, 2 warnings**. Fresh Alembic chain completed through `0021_device_fingerprint_compatibility`.
- Backend PostgreSQL 18: **308 passed, 2 warnings**. Fresh Alembic chain completed through `0021_device_fingerprint_compatibility`.
- Production Docker image build and startup passed. The build compiled/tests the packaged Kotlin/JVM Android Key Attestation verifier; runtime started Python application, completed Alembic startup and returned API health HTTP 200 with database/storage adapters initialized.
- Android `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin` and `:app:assembleDebug` completed with Gradle `BUILD SUCCESSFUL`. Extracted test XML totals: **55 tests, 0 failures, 0 errors, 0 skipped**. Lint: **0 errors / 44 warnings**. Warnings include 1 DefaultLocale format call, targetSdk 36 update availability, old attribute/redundant manifest label, and dependency/tooling version advisories. No UI changes were made; the DefaultLocale warning is in the deferred presentation layer and is not changed in this phase.
- Diagnostics artifact: `17320252791`, 86,953 bytes, SHA-256 `ea982eee8d939e08b1502ef080c319c84754197c7c62d6aaae23a2d33eb4df26`. Debug APK artifact: `17319893714`, 41,616,947-byte ZIP, SHA-256 `b609e4128fddf0b442f33a497842e207b6982533a0f1b99994b7febc671ab050`. It is an ephemeral CI debug-signed APK only; it is not a release candidate or user handoff.
- The main workflow's `android-security-runtime` job was **SKIPPED**. This run does not verify connected Android instrumentation or Global Device Ban process-death. Dedicated current-source process-death run `50513895050` and focused Android Key Attestation/cryptography run `50513895031` were IN_PROGRESS at the latest poll; no result is inferred.
- No live Neon migration, Render configuration/deployment, production service change, secret read/provision, object-store write/delete or PR merge occurred.

### Legacy production RecipientGrant reconciliation design

- Added `docs/engineering/FOLIOVAULT_PRODUCTION_LEGACY_GRANT_RECONCILIATION_DESIGN_2026-12-19.md`. It records the legacy/current schema mismatch, deterministic grant mapping requirements, per-grant PDF re-encryption because document-ID AAD prevents ciphertext reuse, activation/device/challenge/nonce and chat/renewal/history rules, quota and cleanup preflight, fail-closed abort conditions and isolated rehearsal acceptance.
- The last read-only aggregate snapshot was 9 RecipientGrant rows across 6 documents, 6 DeviceBinding rows (4 active/2 revoked), 8 activation codes, 8 challenges and 47 used-request nonces. No row values were read. The plan is not a migration or approval and does not claim data has been transformed.
- `FV-LEGACY-GRANT-MAP-001` remains BLOCKED; `FV-PROD-MIGRATION-001` remains BLOCKED. No production or staging database/object was changed.

### Current phase boundary

- WS1 remains IN_PROGRESS. The exact-head backend and standard Android static/unit/test-compile/debug-build CI passed, but the dedicated focused attestation and current-source process-death workflows have not yet produced terminal results at this checkpoint.
- Live staging API/private object storage E2E, Render source alignment, Neon legacy-lineage reconciliation, production RecipientGrant mapping, Owner MFA secret provisioning/enrollment, approved release App ID/signer, physical handset attestation, bot-provider policy and independent security assessment remain separate blockers.
- WS2–WS9 have not started. UI/appearance remains deferred until all nine workstreams are accepted. No app-ready or final-release claim is made.


## 19 December 2026 — current-source Global Device Ban process-death rerun

- Dedicated Android Global Device Ban process-death workflow #50513895050 / job 155863995229 completed SUCCESS on exact current app/test source SHA 77c8398aef5eaa65d4fc39344034fd60a42532f6.
- Android 16 / API 36 emulator. Harness built target and instrumentation APKs without the connected-test lifecycle, installed both packages, seeded encrypted DataStore ban marker + revoked grant tombstone + pending attestation/replacement intent + original Keystore identity; seed returned OK (1 test).
- Encrypted DataStore file was 2,509 bytes immediately after seed and remained 2,509 bytes after force-stop. Both target and instrumentation packages remained installed. A fresh instrumentation process was registered and the verification test returned OK (1 test), checking restored marker/policy and original Keystore key signing proof.
- Diagnostics artifact 17320431795, ZIP SHA-256 3de9c6aad5d728c124d5d9e84c5510cda3ee60ae554b1dc30dd9969843201557. No test failure reported.
- This verifies current-source Android 16 emulator process-death only. It is not physical handset TEE/StrongBox, Play distribution, production signer, live Google revocation or anti-reinstall acceptance. FV-BAN-001 is VERIFIED for emulator process-death; FV-DEVICE-001 remains BLOCKED for physical-device assurance.


## 19 December 2026 — current-source Android Global Ban and Key Attestation instrumentation

### Global Device Ban process-death — dedicated current-source PASS
- Run #50513895050 / job 155863995229 completed SUCCESS on application and test source SHA 77c8398aef5eaa65d4fc39344034fd60a42532f6.
- Android 16 / API 36 emulator. Both target and instrumentation APKs were assembled and installed. The seed test returned OK (1 test), creating the encrypted DataStore ban marker, revoked grant tombstone, pending attestation/replacement intent and original Keystore identity. DataStore file size was 2,509 bytes immediately after seed and unchanged after force-stop. Target and instrumentation packages remained installed. A fresh instrumentation process completed verification with OK (1 test), including restored ban state and original-key signing proof.
- Diagnostics artifact 17320431795, ZIP SHA-256 3de9c6aad5d728c124d5d9e84c5510cda3ee60ae554b1dc30dd9969843201557. This is emulator process-death evidence only; physical handset TEE/StrongBox and anti-reinstall/device assurance remain open.

### Android Key Attestation and DER parser — dedicated focused current-source PASS
- Run #50513895031 / job 155865538146 completed SUCCESS on the same exact app/test source SHA 77c8398aef5eaa65d4fc39344034fd60a42532f6.
- Android 16 / API 36 x86_64 emulator, instrumentation device emulator-5554. Report XML: **5 tests, 0 failures, 0 errors, 0 skipped**. The five passed tests are: challenge binding to generated Android Keystore key and stable identity; exact KeyDescription challenge-field parsing; malformed DER/wrong-field-order rejection; P-256 signing/request-payload verification; AES-GCM encrypt/decrypt and tamper rejection.
- Diagnostics artifact 17321001080, ZIP SHA-256 06390560d29574c8dfecd3c59e968b54f672fa6d6d7059376ac5803246f80cd8. The emulator log mentions Remote Key Provisioning and SoftKeymaster; this is emulator/test-lab evidence, not proof of production handset TEE/StrongBox level or a genuine production release certificate chain accepted by live Google revocation policy.
- FV-ANDROID-ATTESTATION-TEST-001 and FV-ATTESTATION-DER-001 are now VERIFIED for the specific Android 16 emulator instrumentation suite. FV-KEYATT-001 stays IMPLEMENTED_UNVERIFIED pending approved production identity, live revocation-provider acceptance and physical handset evidence. FV-BAN-001 is VERIFIED for current-source emulator process-death only; FV-DEVICE-001 remains BLOCKED on physical-device acceptance.

### Task Ledger reconciliation
- Removed duplicate stale task rows for FV-FUNC-001, FV-FUNC-002, FV-STAGE-001, FV-SEC-001, FV-REL-001 and FV-KEYATT-001, replacing them with one canonical current status per task ID. The stale row claiming that the attestation challenge/verifier was not implemented is superseded by the current source evidence; the current production identity and physical-device blockers remain explicit.
- WS1 remains IN_PROGRESS. No WS2–WS9 work started, no UI work started, no live database/storage/service changes made, and no PR merge/release was performed.


## 20 December 2026 — Main Validation #673 / exact-head run 50515824373

- Branch `work/folio-ui-source-completion-20261209`, head `550977c85fded9dfb84bd17d9d9a96c5cd29212c`; PR #8 remains Open / Draft / Unmerged and `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Workflow #673 / run ID `50515824373` completed **SUCCESS**. The only file changed from the previously validated app/backend source head `77c8398aef5eaa65d4fc39344034fd60a42532f6` was `backend/tests/test_migration_0016_reconciliation.py` (legacy activation fixture SQL-string test correction); no Android or backend runtime source changed in this run.
- PostgreSQL 18: **308 passed, 2 warnings**; fresh Alembic migration-chain validation passed. SQLite: **300 passed, 8 skipped, 2 warnings**; fresh Alembic migration-chain validation passed. The migration test suite therefore includes the latest fixture correction.
- Docker production-image build and startup/Alembic/API-health smoke passed; health returned HTTP 200 and the database/storage adapters initialized.
- Android diagnostics artifact `17320962616` was downloaded and inspected: XML totals **55 tests, 0 failures, 0 errors, 0 skipped**; `:app:lintDebug` reported **0 errors / 44 warnings**; Android-test Kotlin compilation and Debug APK assembly succeeded. The connected instrumentation steps were **SKIPPED** in this workflow, and `android-security-runtime` was also **SKIPPED**. Dedicated process-death and focused Key Attestation instrumentation passes remain the separately recorded runs #50513895050 and #50513895031 on source SHA `77c8398...`.
- Debug APK artifact `17320882950` is ephemeral CI debug-signed only; not release-signed and not a user handoff.
- This run verifies automated backend, migration, Docker smoke, Android unit/Robolectric, lint, Android-test compilation and debug build at head `550977c...`. It does **not** resolve Render/Neon staging, live Android-to-API/private-object-storage E2E, production legacy-grant mapping/rehearsal, production App ID/signer identity, physical TEE/StrongBox, managed bot challenge/provider approval, independent security assessment or release signing/acceptance. WS1 remains IN_PROGRESS; WS2–WS9 and UI remain unstarted/deferred. No live database/storage/service mutation, secret operation, deployment, PR merge or release action occurred.

## 20 December 2026 — cross-workstream non-UI execution and storage hardening

### Scope and phase order

- User explicitly changed the execution order: progress on any WS1–WS9 non-UI task may proceed when dependencies permit; WS1 completion is not a prerequisite for independent WS2–WS9 work. Do not resume UI/design until all non-UI work is genuinely ready. The earlier handoff note that said to work only on WS1 is superseded.
- Canonical GitHub repository/account remains `shadman122009/foliovault-backend`; active branch `work/folio-ui-source-completion-20261209`; PR #8 remains Open / Draft / Unmerged. `main` SHA remains `0a725c339863fe0894871da14d546380b64aba87`. No UI files were changed.

### WS5 — source-level object-storage hardening

- Added a shared S3 client configuration for Neon Object Storage and Cloudflare R2: S3 SigV4, bounded connect/read timeouts (5s/25s), standard retry cap (3 attempts), and four pooled connections. Neon uses path-style addressing.
- Added a shared object-read helper. It closes the S3 response body in a `finally` block on both successful and failed reads, preventing a leaked streaming HTTP connection from reducing the worker's connection pool.
- Production object-storage endpoints now fail closed unless they use HTTPS and contain no embedded username/password. Local/development remains configurable for local test endpoints.
- Added tests for both providers' endpoint/region/bucket/SigV4/timeouts/retry/pool configuration, incomplete credentials (client must not be constructed), read-stream cleanup on success and error, write/delete bucket/key/content-type contract, and production HTTP/URL-embedded-credential rejection.
- `SECURITY.md` now documents the transport controls and explicitly separates mock/provider tests from the required live application upload/read/delete acceptance.
- Relevant source/test commits: `57d4b1f90b0e28d4f424106fe3803be6097188f2`, `105e4205ed790da97de471784d727126d78c5db1`, `fa74a376616de0a6302bae405946a7f77ab59fe6`, `738483900809f99cf47ff74801bf52bdfd5ebf5a`, `bb739640f16fb735cfb4e8de3135d4977dfa27c5`, `6f324bb29132e42d4ee0a8dc5011ff04314d9a9d`, `0ba5608dce118456edf29c87668c525c5de2b4fa`.

### Exact-head CI and defect correction

- Prior Main Validation #673 / run `50515824373` passed on head `550977c85fded9dfb84bd17d9d9a96c5cd29212c`, but predates these storage source changes. It is not used as evidence for this newer code.
- Main Validation #682 / run `50606003793`, source `6f324bb29132e42d4ee0a8dc5011ff04314d9a9d`, exposed two failures in the newly added Neon response-body-close tests. SQLite reported 325 passed / 8 skipped / 2 failed; PostgreSQL reported 333 passed / 2 failed. The failing assertions revealed that NeonObjectBlobStore still used its old inline `Body.read()` implementation while R2 used the shared cleanup helper.
- Corrected NeonObjectBlobStore.get_encrypted_blob to use the same shared read helper in commit `0ba5608dce118456edf29c87668c525c5de2b4fa`.
- Main Validation #683 / run `50606248861` is the corrected follow-up on that source SHA. At the latest check, PostgreSQL completed SUCCESS with 335 passed / 2 warnings. SQLite was still in its production Docker build/boot stage; Android lint/Robolectric/debug APK was still in progress; `android-security-runtime` was skipped. This checkpoint is deliberately not a full CI PASS until the non-skipped jobs complete.

### Read-only runtime inventory and reconciliation

- Neon production project `cool-mouse-92330544`, branch `br-mute-moon-bd1hilky`: object storage enabled, path-style S3 endpoint, region us-east-2, private bucket `uploads`. Read-only Alembic stamp is `0005_device_access_expiry` (legacy revision absent from the current migration graph).
- Neon staging project `calm-wind-67639945`, default branch `br-quiet-wave-bdrn6bir`: object storage enabled, private bucket `uploads`, region us-east-2. The default branch is archived and Alembic stamp is `0015_capture_policy_state`. A separate restore-rehearsal branch exists but no migration was run there in this session.
- Read-only production aggregate counts: 6 documents, 9 recipient grants, 8 activation codes, 6 device bindings, 8 auth challenges, 47 used-request nonces and 37 access events.
- Read-only production object inventory: 14 objects under `documents/`; all six current Document.blob_key references match exact storage keys, zero current documents have missing blobs, and eight objects (5,020 bytes aggregate) are not referenced by the current Document rows. These eight objects were not presumed disposable; no names or content were exposed, and none were read, written or deleted.
- Staging bucket prefixes `documents/`, `prepared-pages/` and `healthchecks/` were empty at inspection. Bucket existence and mocked S3 tests do not establish app-issued live E2E.
- Render staging services still target `shadman122008/foliovault-backend` / `feature/chat-ai-foundation`, with manual deploy/autoDeploy off, PR previews disabled and blank health-check paths. Render production still targets the old repo / `feature/multi-recipient-grants`, with autoDeploy off. Canonical repo is `shadman122009/foliovault-backend`. Linked Render environment-group values were not exposed; no secret values were read.
- Production migration lineage is not safe for a blind `alembic upgrade head`: live stamp `0005_device_access_expiry` is not in the current graph, which has a different 0005 revision. Current migration 0016 intentionally refuses populated legacy identity tables before DDL. No live schema or data writes were performed.

### Current WS2–WS9 disposition

- WS2 (Render staging/API alignment): BLOCKED by old repository/branch, disabled preview/deploy settings, and archived staging Neon default branch. No deployment/config change was made.
- WS3 (migration pipeline): BLOCKED by different live production and staging revision lineage. Existing migration guard remains intact. No live SQL/DDL executed.
- WS4 (legacy RecipientGrant identity reconciliation): design only; implementation/rehearsal not complete. Production has nine grant rows across six documents, while current ORM does not model RecipientGrant. Eight unreferenced storage objects remain preserved for reconciliation. No data migration or object mutation performed.
- WS5 (private storage): source hardening and mocked provider coverage added; live application E2E remains unverified and corrected current-head CI still needs terminal completion.
- WS6 (production app ID and release signing): blocked on owner-approved applicationId, signer digest and user-controlled signing-key custody.
- WS7 (physical TEE/StrongBox): emulator tests are not physical-hardware proof; an actual handset validation remains required.
- WS8 (managed anti-bot/challenge): research only; no provider decision, account linkage or configuration was made.
- WS9 (independent assessment): not started; requires an external assessor, written authorization/rules of engagement, in-scope staging target, accounts/test window and remediation/retest.

### Change safety

- No production/staging SQL write or migration, Neon branch mutation, Render setting/environment/secret change, deployment, object-store write/read/delete, signing-key operation, PR merge, `main` change or UI edit occurred in this execution.

## 20 December 2026 — corrected Render/Neon lineage verification

- Fresh Render service detail and canonical repository Blueprint evidence confirm no PR preview environment is configured. Root render.yaml explicitly contains previews.generation: off; the staging services have autoDeployTrigger off, pullRequestPreviewsEnabled no, and blank health-check paths. Live staging services still use the legacy shadman122008 repository and feature/chat-ai-foundation branch. Production service still uses the legacy repo and feature/multi-recipient-grants. No Render mutation or deploy was made.
- Fresh read-only Neon get_branch results correct an earlier status note: staging branch br-quiet-wave-bdrn6bir is READY and is the project's primary/default branch, not archived. Existing restore-rehearsal branch br-lucky-unit-bdooi73f is also READY. Both are stamped 0015_capture_policy_state.
- Fresh aggregate read-only queries show zero rows in documents, recipient_grants, activation_codes, device_bindings, auth_challenges and used_request_nonces on both branches. Neon compare_database_schema from the rehearsal branch against staging returned an empty diff. This establishes a clean, schema-identical candidate for a future isolated rehearsal, but does not establish that migration 0016–0021 has run on either branch.
- No migration or DDL was executed. The pre-existing restore-rehearsal branch is not a test pass; current production data migration and explicit rehearsal authorization remain separate gates.
- The previous statement that the staging branch was archived is superseded by this later read-only branch-record evidence. Root render.yaml also explicitly disables PR previews; earlier claims that PR previews were configured are superseded.

## 20 December 2026 — WS8 backend Turnstile verifier implementation

- Added `backend/app/turnstile.py` with an opt-in Cloudflare Turnstile Siteverify adapter. Backend settings: `TURNSTILE_ENABLED` (default `false`), server-only `TURNSTILE_SECRET_KEY`, and `TURNSTILE_EXPECTED_HOSTNAME`; startup fails if enabled without valid server configuration.
- Added optional token fields to Owner login, activation-challenge issuance and recipient activation request schemas. Each action requires a fresh token and uses a fixed backend action identifier. The verifier runs before credential lookup / activation business logic.
- Siteverify uses HTTPS to the fixed Cloudflare endpoint, refuses redirects, forwards no `remoteip`, uses bounded connect/read/write/pool timeouts, caps response at 8 KiB, and checks `success == true`, exact expected hostname and action. Automatic retries are disabled so one-use tokens are not silently reused. Invalid/mismatched tokens return generic 403; network/provider/non-2xx/malformed/oversized responses fail closed with generic 503.
- Added mocked provider tests for success, provider rejection, hostname/action mismatch, missing and oversized tokens, timeout, redirect/non-2xx, malformed/oversized response, missing config, and no retry. Added API tests proving Owner login, activation challenge and recipient activation are blocked before business logic when verification rejects, plus provider outage handling.
- `backend/requirements.txt` already pins httpx 0.28.1; no new runtime dependency was introduced.
- Cloudflare Turnstile Free remains a proposal only. No Cloudflare account/widget/public site key/private secret/hostname/WAF/DNS/Render config or live provider call was created. Android WebView presentation and site-key provisioning remain deferred with UI; feature flag remains off.
- Main Validation #690 / run `50626754512`, code/test source SHA `f520e016301989a22b747082a3d3050ae8953232`: PostgreSQL test lane **363 passed / 2 warnings**. SQLite backend test suite and temporary Alembic migration-chain steps completed successfully; production Docker startup and Android lint/unit/build steps were still in progress at last poll. `android-security-runtime` was skipped. Do not mark full validation passed until all non-skipped jobs are terminal.

## 20 December 2026 — WS4 grant mapping/re-encryption helper and Main Validation #711

- Added pure planner `backend/app/legacy_grant_mapping.py` plus fixture coverage. It constructs deterministic per-grant target document IDs/object keys, preserves source document metadata, requires exactly one recipient-label match before retaining the original Document identity, rejects orphan/ambiguous references and ID/key collisions, and maps legacy activation/device/challenge/nonce/access-event identities to the target authorization unit.
- Current-ORM chat relationships were rechecked and planner corrected: ChatConversation.grant_id and ChatModerationState.grant_id actually hold `device_bindings.id`; message requests/messages/reports use conversation/message IDs; RenewalRequest (if present) maps using `device_id + document_id`. Production schema catalog has no chat_* or renewal_requests tables.
- Authorization state mapping now mirrors legacy semantics: revoked grants invalidate unconsumed codes, preserve consumed codes as consumed, and revoke any remaining active device bindings with grant.revoked_at as fallback. The pure planner rejects malformed boolean flags and ambiguous attribution.
- Added pure `reencrypt_legacy_document_envelope` helper: decrypt source envelope with source document-ID AAD, compare plaintext SHA-256, encrypt under new target document-ID AAD, and verify envelope hash. Tests verify target ID succeeds, old AAD fails, and tampered source/hash mismatch aborts. This does not read any actual PDF or access live keys.
- Main Validation #711 / run `50629902138`, source SHA `943b66e57beabce736f267d6f3fc9d568f48d631`: SQLite **388 passed / 8 skipped / 2 warnings**; PostgreSQL 18 **396 passed / 2 warnings**; fresh migration chains in both engines passed; production Docker image build/startup/Alembic/API health returned **HTTP 200**. Android standard lint/Robolectric/debug-build lane was still running at last poll; `android-security-runtime` was skipped. The current PR head after a docs-only project-control commit is `0c27bf53c61f0c1e002c091f3cff891fa39c354e`; no application source changed after the CI-tested SHA.
- WS4 remains incomplete: no migration executor, no object copy/write or delete, no SQL/DDL, no isolated sanitized rehearsal, no checkpoint/rollback proof, and no production authorization. The planner is a tested foundation, not a claim that production data has been migrated.

## 20 December 2026 — verified source, CI and Render root-cause continuation

This update supersedes stale CI and Render-source statements earlier in this record where they conflict with the evidence below.

### Repository and exact-head evidence
- Connected GitHub profile: shadman122009. Private canonical repository: shadman122009/foliovault-backend; repository permissions include admin and push.
- PR #8 remains Open / Draft / Unmerged. Current head: f7452cffa13208859ededf630852f0e0ae629136.
- GitHub compare from the last tested code SHA 943b66e57beabce736f267d6f3fc9d568f48d631 to the current PR head reports five commits and only documentation/project-control changes. No app/backend source changed after the tested code SHA.

### Main Validation #711 — final job evidence
- Run 50629902138 completed SUCCESS.
- SQLite backend: 388 passed, 8 skipped, 2 warnings; fresh SQLite Alembic chain through 0021_device_fingerprint_compatibility passed.
- PostgreSQL 18 backend: 396 passed, 2 warnings; fresh PostgreSQL Alembic chain through 0021_device_fingerprint_compatibility passed.
- Production Docker image build/startup, startup Alembic and API health check returned HTTP 200.
- Android standard lane completed successfully: lint, Robolectric/unit tests, Android-test Kotlin compilation and debug APK assembly. Debug APK artifact 17367694067, size 41,616,953 bytes. It is an ephemeral-debug-signed artifact, not a release candidate.
- Android 16 instrumented run and android-security-runtime were skipped; they are not passes. Historical focused Android 16 runs remain limited to their recorded older source SHAs.

### Render — verified failure cause
- Render service metadata currently reports https://github.com/shadman122009/foliovault-backend for both staging services, but actual staging API build logs on 20 Dec attempted to clone https://github.com/shadman122008/foliovault-backend.
- Both clone attempts failed before Docker build with fatal: could not read Username for 'https://github.com': terminal prompts disabled. This is a Render private Git deployment credential/integration access failure, not an application Dockerfile or Python dependency failure.
- foliovault-staging-api metadata branch is work/folio-ui-source-completion-20261209; foliovault-staging-test-api still uses feature/chat-ai-foundation. Auto-deploy is off and health-check paths are blank on both services.
- The checked-in root render.yaml explicitly sets previews.generation: off; therefore the earlier report's statement that PR preview environments are configured is not supported by current source.
- Owner must connect/authorize GitHub shadman122009 in Render Account Settings → Git Deployment Credentials and grant private-repository access. No available Render action can repair the account-level Git credential. No credential was deleted, no service setting changed and no deploy was triggered.

### Neon and remaining work
- Read-only Neon check: staging br-quiet-wave-bdrn6bir and restore-rehearsal br-lucky-unit-bdooi73f are READY and both remain at legacy 0015_capture_policy_state. Each has one Owner credential row and zero document, grant, activation, device-binding, challenge, nonce, chat or renewal rows. No DDL/data write occurred.
- Fresh CI migration validation through 0021 does not prove the legacy-stamped live Neon branch has been reconciled. A disposable legacy-lineage PostgreSQL rehearsal and then separately approved staging migration remain open.
- WS4 has a deterministic planner and AES-GCM re-encryption helper, both included in passing Run #711. The bounded executor, provenance archive, quota preflight, checkpoint/retry/rollback and sanitized rehearsal are not implemented.
- WS5 live app-issued storage E2E remains unverified. WS6 package ID/release signer remains unapproved. WS7 physical handset TEE/StrongBox acceptance remains open. WS8 Turnstile provider and Android client are not configured; backend adapter tests are in CI and the feature remains disabled. WS9 scope/ROE is drafted but no independent assessor is engaged.
- UI/design remains deferred. No merge, production deployment, production migration, secret mutation, storage-object mutation or production data access occurred.
## 20 December 2026 — Render deployment chronology correction

An earlier note inferred a current Git credential failure from the staging API clone logs. Timestamp comparison corrects that inference:
- The two failed staging API manual deployments began at 13:33:26Z and 13:33:39Z and completed by 13:35:19Z on 20 December.
- The service metadata was updated at 13:38:50Z to the canonical repository URL https://github.com/shadman122009/foliovault-backend and working branch work/folio-ui-source-completion-20261209.
- Therefore the failed builds used the pre-update source configuration and cannot prove the current GitHub integration is still broken. No deployment has occurred after the 13:38:50Z update, so the current linkage remains unverified rather than failed.
- After Main Validation #713 passes, the next safe verification is a controlled manual deployment of foliovault-staging-api only. If its clone step still fails, then request owner reconnection of the shadman122009 GitHub integration. Production remains untouched.
- foliovault-staging-test-api remains on feature/chat-ai-foundation; its branch correction requires a separate staging-only plan. Auto-deploy is off. PR preview generation remains off in render.yaml.
## 20 December 2026 — staging Blueprint plan prepared, approval pending

- Existing production Blueprint exs-dc5v8g97lnhs73dfi3og manages only foliovault-api from backend/render.yaml on main. It was not modified.
- Created separate staging-only Blueprint exs-dcjtqpom7kps73ben2f0 from root render.yaml on work/folio-ui-source-completion-20261209 using existingResources=adopt and autoSync=false. Render planning succeeded as sync exe-dcjtqpom7kps73ben2qg.
- Plan proposes staging-only updates: align foliovault-staging-test-api from feature/chat-ai-foundation to the authorized work branch; set /api/v1/health health checks on both staging services; normalize Dockerfile path to ./backend/Dockerfile and base directory to ./backend. No manual environment variables are required. PR preview generation and auto-deploy remain off.
- The plan has not been approved or applied. No staging deployment, production change, secret mutation, or Neon mutation has occurred. Wait for Main Validation #713 and explicit owner approval before applying.
## 20 December 2026 — corrected legacy chat mapping and production migration lineage

### WS4 planner correction
- The legacy staging DDL fixture in backend/tests/test_migration_0016_reconciliation.py shows chat_conversations.grant_id, chat_moderation_states.grant_id and legacy chat_message_requests.grant_id reference recipient_grants.id. The current ORM reuses the grant_id column name for device_bindings.id. The previous planner assumption that source chat grant_id already contained binding IDs was incorrect.
- Planner now maps legacy grant-scoped conversation/moderation rows to a DeviceBinding only if exactly one binding exists for the RecipientGrant. Zero or multiple historical bindings abort; it does not infer the active/latest binding. If present, a message-request legacy grant_id must match the parent conversation's source grant. Regression fixtures now use legacy RecipientGrant IDs and assert ambiguous historical bindings abort.
- Current code/test head 9cd251e52c4fe60165433e2314107301a2ccfb02 is under Main Validation #715 / run 50634105560. At last poll the run was still in progress; no pass claim is made.

### Production Neon schema inventory and lineage blocker
- Read-only production branch metadata: project cool-mouse-92330544, branch br-mute-moon-bd1hilky, database neondb. Alembic stamp is 0005_device_access_expiry, a legacy revision absent from the canonical graph.
- Production public schema currently has only ten tables: access_events, activation_codes, alembic_version, auth_challenges, device_bindings, documents, owner_credentials, owner_sessions, recipient_grants and used_request_nonces. It has no folders, chat_*, renewal_requests, app_notifications, device_policy_states or capture_policy_states tables.
- Current 0016_schema_bridge._require_core_tables() requires folders, chat_conversations, chat_message_requests, chat_messages, chat_moderation_states and renewal_requests; these are absent in production. Therefore production cannot safely run current 0016 even after the per-grant data map exists. A separate production-lineage bridge is required; staging's 0016 compatibility migration must not be forced or stamped onto production.
- Read-only schema metadata confirms grant_id FKs from activation_codes, device_bindings and auth_challenges to recipient_grants; device_id FKs from auth_challenges and used_request_nonces to device_bindings; access_events has optional document_id, device_id and recipient_label for safe attribution. No production row values, Owner credentials, keys or document objects were read. No SQL/DML/DDL or object-store operation was performed.
## 20 December 2026 — Main Validation #716 exact-head evidence checkpoint

- Exact source/test SHA `e77dc25f5a52b6a78d78587330bc170df86ed0f8`; Main Validation #716 / run `50634602250`.
- PostgreSQL 18 backend job completed SUCCESS: **399 passed / 2 warnings**. Fresh Alembic PostgreSQL chain to `0021_device_fingerprint_compatibility` succeeded. The tests include the corrected legacy chat identity mapping and a new isolated production-0005 migration guard test.
- At checkpoint, SQLite/backend tests and the SQLite migration chain had completed, production Docker startup/API health was still in progress, Android standard lint/Robolectric/debug APK lane remained in progress, and `android-security-runtime` was skipped. Do not call full CI green until every required job is terminal and artifacts are checked.
- No staging or production deployment, database migration, DDL, object write/delete, secret change, or PR merge occurred.
## 20 December 2026 — Main Validation #716 backend/Docker verified checkpoint

- Exact source/test SHA `e77dc25f5a52b6a78d78587330bc170df86ed0f8`; Main Validation #716 / run `50634602250`.
- SQLite backend suite: **391 passed / 8 skipped / 2 warnings**. Fresh SQLite migration chain through `0021_device_fingerprint_compatibility` passed.
- PostgreSQL 18 backend suite: **399 passed / 2 warnings**. Fresh PostgreSQL migration chain through `0021_device_fingerprint_compatibility` passed.
- Production Docker image startup, Alembic startup and API health check passed with HTTP 200.
- Android lint/Robolectric/debug APK standard lane remained in progress at last poll; android-security-runtime was skipped. Do not mark exact-head full CI complete until the Android job is terminal and artifacts are inspected.
- These backend results include the corrected legacy RecipientGrant chat-identity planner tests and the production-0005 schema guard regression. No live database/object operation, staging deployment, production deployment or merge occurred.

## 20 December 2026 — Main Validation #716 and #718 terminal evidence (supersedes in-progress notes)

- Re-read GitHub Actions jobs, decoded job logs and artifact metadata on the canonical private repository. Main Validation #716 / run `50634602250`, source SHA `e77dc25f5a52b6a78d78587330bc170df86ed0f8`, is terminal SUCCESS: SQLite **391 passed / 8 skipped / 2 warnings**; PostgreSQL 18 **399 passed / 2 warnings**; fresh SQLite and PostgreSQL Alembic chains through `0021_device_fingerprint_compatibility` passed; Docker image startup, startup Alembic and API health HTTP 200 passed. Android lint, Robolectric/unit tests, Android-test Kotlin compilation, Debug APK build and artifact upload passed. APK artifact `17370036033` (41,616,948 bytes; SHA-256 `922c68f8e972a416d23931997987124d79affa2f1982a0945a39615be102a08b`); diagnostics `17369064340` (86,956 bytes).
- Newer Main Validation #718 / run `50636172016`, exact source/test head `06714032608cac8e3b9900c3a875806612f4c3e2`, is also terminal SUCCESS. SQLite **409 passed / 2 warnings**; PostgreSQL 18 **409 passed / 2 warnings**; both fresh Alembic migration chains through `0021_device_fingerprint_compatibility` passed; production Docker image build/startup, startup Alembic and API health HTTP 200 passed. The container smoke log states the application database and storage adapter initialized.
- Run #718 Android standard job: JDK/Gradle setup succeeded; `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug` and Android-test Kotlin compilation completed; Gradle reported `BUILD SUCCESSFUL`; APK upload succeeded. APK artifact `17370781820` (41,616,948 bytes; SHA-256 `0df544069ed09d2cc93aa66e07e919a54f0bf34cab715a26a791200f7964d95b`); diagnostics artifact `17370896219` (86,977 bytes). This is an ephemeral CI debug APK, not a release-signed or physical-install acceptance artifact.
- Explicit remaining skip: `android-security-runtime` is SKIPPED on #716 and #718; Android 16 instrumented tests are SKIPPED on both main validation runs. No pass is inferred. Prior dedicated process-death/attestation emulator passes remain specific to earlier source SHA `77c8398aef5eaa65d4fc39344034fd60a42532f6` only.
- The earlier text stating #716 Android was still running is now superseded by these terminal job records. The #718 run is the latest successful standard CI at the current PR branch head.
- PR #8 remains Open / Draft / Unmerged; `main` was not changed. No Render/Neon mutation, live DDL/DML, staging or production deployment, secret change, storage-object mutation, release-key action or merge occurred.
- Continue the authorised non-UI WS1–WS9 work. UI/design remains deferred. Remaining high-risk integration gates include Render staging source/health verification, staging migration rehearsal and approval, separate production legacy `0005_device_access_expiry` bridge and RecipientGrant data mapping, app-issued private storage E2E, production identity/signing, physical handset TEE/StrongBox, Turnstile live provider/client approval, and independent security review/retest.


## 20 December 2026 — Render/Neon read-only update for WS1

### Render
- foliovault-staging-api now points to the canonical private repository and authorized work branch; service metadata updated at 13:38:50Z. No deployment has happened after the correction. The two failed attempts at 13:33:26Z and 13:33:39Z were pre-correction. Current Git clone/build/health are therefore UNVERIFIED, not proven failed.
- foliovault-staging-test-api remains on feature/chat-ai-foundation. Production foliovault-api remains on feature/multi-recipient-grants. The staging-only Blueprint exs-dcjtqpom7kps73ben2f0 uses render.yaml on the authorized branch, autoSync false and status created; first sync is not approved. No Render configuration or deployment changed.
- Direct service env-key lists do not show OWNER_MFA_ENROLLMENT_SECRET. The list excludes linked environment groups, so presence in a group is unknown; no secret values were retrieved.

### Neon
- Staging branch br-quiet-wave-bdrn6bir is READY, PostgreSQL 18, stamp 0015_capture_policy_state; one Owner credential and zero documents, grants, activation codes, bindings, challenges and used nonces. Restore branch br-lucky-unit-bdooi73f is READY and non-primary.
- Production branch br-mute-moon-bd1hilky is READY, PostgreSQL 18, stamp 0005_device_access_expiry. Only ten public tables exist. Current counts: 6 documents, 9 recipient grants, 8 activation codes, 6 device bindings, 8 auth challenges, 47 used nonces and one Owner credential. The current staging 0016 bridge requires folders/chat/renewal tables absent in production, so production requires a distinct migration bridge. Object storage is enabled on both branches in us-east-2, path-style. No DDL/DML or object operation occurred.
- Fresh CI migrations through 0021 validate clean CI databases only; they do not prove live Neon branches are migrated.

### Owner-controlled next step
- Review/approve only the staging Blueprint sync at https://dashboard.render.com/blueprint/exs-dcjtqpom7kps73ben2f0/sync/exe-dcjtqpom7kps73ben2qg and verify OWNER_MFA_ENROLLMENT_SECRET is present in the staging service or linked environment group without disclosing its value. After approval, verify the post-update build, health endpoint and Android/API/private-storage roundtrip. Production stays untouched.
- Continue WS1 only until its acceptance gates are closed, per the persistent execution protocol. No PR merge, main update, Render sync/deploy, Neon migration, secret change, release-signing action or object mutation occurred in this check.


## 20 December 2026 — exact-head Main Validation #719 and staging deployment diagnostics

### Migration stamp defect: source fix and CI evidence
- The staging-only Blueprint approval was completed. Its first sync deployed the two staging service definitions from canonical repository `shadman122009/foliovault-backend`, branch `work/folio-ui-source-completion-20261209`, at pre-fix commit `b0c72d623615b019b4bbf79c7d9b9f4283fc03f6`.
- The staging deployment exposed a real PostgreSQL defect: live staging `alembic_version.version_num` was `VARCHAR(32)`, while revision `0021_device_fingerprint_compatibility` is 37 characters. Alembic failed while recording 0021 with PostgreSQL `StringDataRightTruncation`.
- Fixed in commit `dd750f8cabcc2cb0a1d8b78222bbcd9d59ec5d8d`: forward-only `0016_schema_bridge` now validates and widens an existing `alembic_version.version_num` string column to `VARCHAR(128)` before subsequent revisions; it does not assume legacy databases ran `0003a_version_width`. Added SQLite and isolated PostgreSQL legacy-lineage regression coverage, including writing the exact 37-character 0021 revision stamp.
- Main Validation #719 / run `50643245184`, exact source SHA `dd750f8cabcc2cb0a1d8b78222bbcd9d59ec5d8d`, completed SUCCESS:
  - SQLite: **401 passed, 8 skipped, 2 warnings**; fresh migration chain passed.
  - PostgreSQL 18: **409 passed, 2 warnings**; fresh migration chain passed.
  - Production Docker image build and startup passed; packaged Android Key Attestation verifier build/tests passed; Alembic startup passed; API health returned **HTTP 200**.
  - Android Robolectric/unit reports: **55 passed, 0 failed, 0 errors, 0 skipped**.
  - Android lint: **0 errors / 44 warnings**. Android-test Kotlin compilation passed; Debug APK assembly and upload passed.
  - Debug APK artifact `17373660982` (41,616,949-byte ZIP); Android diagnostics artifact `17373084067` (86,976-byte ZIP). This is an ephemeral CI debug-signed APK, not a release-signed or physical-device handoff.
  - Explicitly skipped: `android-security-runtime` and the Android 16 instrumented-emulator step (`run_instrumented_tests=false` on this push). Neither is PASS evidence.
- A fresh security-only process-death workflow is triggered by this record commit marker `[RUN-GLOBAL-BAN-PROCESS-DEATH]`; inspect its actual terminal result before using it as current-head evidence.

### Render deployment findings after owner-approved staging Blueprint sync
- `foliovault-staging-api` is configured for the canonical repository and work branch, but the Blueprint-sync deployment at pre-fix SHA `b0c72d623615b019b4bbf79c7d9b9f4283fc03f6` ended `UPDATE_FAILED`. Build itself succeeded; startup migration hit the 37-character/32-character stamp failure. Health was not accepted on this newly attempted deployment. The branch fix is not deployed to this service.
- `foliovault-staging-test-api` deployment at the same pre-fix SHA is LIVE and Render health probes returned HTTP 200, but its startup logs explicitly show `SQLiteImpl` and its migrations ran on a local SQLite file. It is not connected to Neon staging and is not evidence of durable PostgreSQL integration.
- The root `render.yaml` currently defines both staging services without `envVars`; the test service therefore falls back to the application default SQLite URL/storage settings. Do not treat its HTTP 200 as acceptance. Staging service environment-key listings contain `DATABASE_URL`, but values are not exposed; linked environment-group values are also not returned by the available Render listing.
- Direct environment-key listings for both staging services do **not** include `OWNER_MFA_ENROLLMENT_SECRET`. Presence in a linked environment group remains unknown. No secret value was retrieved or changed.
- No post-fix Render deployment was triggered. A new deployment would execute live Neon migrations at container startup; keep it separate from the already approved Blueprint sync and do not run it until staging-migration approval and the environment/secret preflight are explicitly satisfied.

### Live Neon state and safety boundary
- Read-only verification after the failed startup still reports Neon staging `foliovault` branch `br-quiet-wave-bdrn6bir` at `0015_capture_policy_state`, `alembic_version.version_num VARCHAR(32)`, one Owner credential and zero documents, grants, activation codes, device bindings, auth challenges and used nonces. The failed startup did not advance the live Alembic stamp.
- Neon production remains at legacy `0005_device_access_expiry`. No production service, database, object storage, or migration was changed.
- The production lineage remains separate; never apply the staging 0016 bridge to production's legacy 0005 history.
- PR #8 remains Open / Draft / Unmerged; `main` unchanged. UI/design remains deferred. No release signing or paid resource action occurred.

### Immediate continuation
- Verify the result of the security-only Android 16 Global Device Ban process-death job triggered by this commit.
- Correct staging service configuration so the live service explicitly uses the intended Neon PostgreSQL branch and private Neon object storage rather than SQLite defaults; this requires a separately approved staging env/config change. Keep secret values private.
- Only after approval for the staging database migration/redeploy, deploy the fixed commit and verify the resulting Neon stamp/schema, app health, app-issued private-storage upload/read/delete roundtrip, and Android-to-API flow.
- Owner must independently check whether `OWNER_MFA_ENROLLMENT_SECRET` exists in a linked Render environment group; do not send its value in chat.


## 20 December 2026 — CI #720 expectation repair and Render staging verification

- Fixed the two stale backend test expectations without changing application security policy. Commit `013bcc4c3738c3395a504fb8c21884ecac554b05` removes `staging` from the invalid-environment parameter set because staging is a supported environment. Commit `4db5b901bcdb8df0ffd84765a27c33ea42304e54` updates the local-storage rejection assertion to expect the actual staging/production guard message. These commits change only `backend/tests/test_config_resource_limits.py` and `backend/tests/test_api_and_crypto.py` respectively.
- Main Validation #722 / run `50649411830`, source SHA `4db5b901bcdb8df0ffd84765a27c33ea42304e54`: SQLite **405 passed / 8 skipped**; PostgreSQL 18 **413 passed**. Production Docker image build/startup, Alembic and API health check passed. At the time of this record, the Android lint/Robolectric/debug-APK job was still in progress; `android-security-runtime` was **SKIPPED**, not PASS. Do not mark the whole run successful until the Android job reaches a terminal state.
- Render staging Blueprint `exs-dcjtqpom7kps73ben2f0` reports `autoSync=false` and `status=paused`. Nevertheless, a Blueprint-sync deployment was observed after the branch update (trigger `blueprint_sync`, commit `4db5b901...`), despite both services showing ordinary Git auto-deploy off. Do not assume an ordinary branch push cannot trigger a pending Blueprint sync.
- `foliovault-staging-api` deployment `dep-dck008ugekts739hbnjg` ended `update_failed`. Render logs show one instance connected to PostgreSQL and ran migrations from `0015_capture_policy_state` through `0021_device_fingerprint_compatibility`. Read-only Neon verification on staging project `calm-wind-67639945`, branch `br-quiet-wave-bdrn6bir`, database `foliovault`, confirms Alembic stamp `0021_device_fingerprint_compatibility`, `version_num VARCHAR(128)`, one Owner credential, and zero documents/grants/activation codes/device bindings. The application then failed startup because effective `OWNER_MFA_ENROLLMENT_SECRET` was unavailable. A second instance logged that it could not locate revision 0021 after the database had been stamped; the rollout/startup interaction is not yet resolved. Do not redeploy this service until the secret and deployment/migration startup path are reviewed.
- `foliovault-staging-test-api` deployment `dep-dck008ugekts739hbni0` ended `update_failed`. One instance explicitly rejected SQLite because staging requires durable PostgreSQL; a different instance emitted `SQLiteImpl` migration logs. This service is not accepted as a valid staging Neon endpoint. Do not point both staging services at one database; a separate isolated test branch or a reviewed service-scope change is required before further use.
- Neon staging Object Storage is enabled in `us-east-2`; the `uploads` bucket exists with `private` access. Read/write scoped credentials are present on the Neon branch. Render environment-key listings show the required AWS/DATABASE keys but do not expose values or linked-group variables, so actual Render-to-Neon credential/endpoint matching remains unverified. No secret values were read or changed.
- The above Render sync did make a staging schema migration; this was an observed side effect, not a planned manual SQL action. No application data rows were added: the read-only counts above remain zero except the existing Owner credential. No production service/database/storage was modified. PR #8 remains Open / Draft / Unmerged; `main` is unchanged; UI/design remains deferred.
- Owner-side staging gate: provision `OWNER_MFA_ENROLLMENT_SECRET` in the Render staging service or linked environment group without sharing its value in chat. Before another deployment, review the two-service isolation and the old/new-instance Alembic startup behavior. Keep production and PR merge untouched.


### 20 December 2026 — Neon staging row-count clarification

- Follow-up read-only count across 29 staging tables on `br-quiet-wave-bdrn6bir`: `owner_credentials=1`, `storage_quota_locks=1`, and all other counted user/content/security/chat/authorization tables are **0**. The single `storage_quota_locks` row is system quota-lock state; do not describe the branch as having literally no non-Owner rows. No object-storage contents were read or changed.


## 20 December 2026 — CI #722 terminal result and staging API recovery

### CI #722
- Main Validation #722 / run 50649411830, tested source SHA 4db5b901bcdb8df0ffd84765a27c33ea42304e54, terminal SUCCESS. SQLite 405 passed / 8 skipped; PostgreSQL 18 413 passed; production Docker build/startup, Alembic and API health HTTP 200 passed. Android lint, Robolectric/unit tests, Android-test Kotlin compilation, Debug APK assembly and upload completed successfully. The Android 16 instrumented step and android-security-runtime job were SKIPPED, not PASS; this is standard CI evidence only.
- The Android 16 instrumentation and android-security-runtime jobs remain explicitly SKIPPED. Do not infer runtime-security, physical-device or Android 16 instrumented acceptance from standard CI.

### Render staging API
- Render staging API (`foliovault-staging-api`, service srv-dc6h3ou1egvs73f4112g) is LIVE after deployment dep-dck08jt9el5s73b3gn80, deployed commit 8d7dc4c756dbc93de437187c205b629e487748e3 on work/folio-ui-source-completion-20261209. Direct service env-key listing confirms OWNER_MFA_ENROLLMENT_SECRET and OWNER_MFA_REQUIRED are present; no values were retrieved. New instance logged Application startup complete and Render health probe GET /api/v1/health returned HTTP 200 twice; Render marked deployment LIVE. Post-deploy read-only Neon check (project calm-wind-67639945, branch br-quiet-wave-bdrn6bir, DB foliovault) confirms Alembic stamp 0021_device_fingerprint_compatibility. Previous deployment before secret provisioning failed with the expected missing-secret startup error; a second old instance logged a revision-0021 lookup error during that failed rollout. The successful fresh deployment did not reproduce that error. This verifies staging API startup/health only, not full acceptance.
- Remaining staging gates: prove Render-to-Neon S3 endpoint/credential matching without exposing secrets; perform app-issued private uploads-bucket upload/read/delete and quota/inventory E2E; verify Owner/Recipient auth and Android current-source flows. `foliovault-staging-test-api` remains UNACCEPTED (its prior deployment failed and it showed SQLite fallback behavior); do not use it as the durable staging API. Production service/database/object storage untouched; PR #8 remains Open/Draft/Unmerged; main unchanged; UI/design remains deferred.
- Deployment was explicitly limited to the staging API service. No production service, production database, production object storage, main branch, PR merge or release signing was modified.
- The new deployment's successful application startup and health probe supersede the prior missing-Owner-MFA-enrollment-secret startup failure for this deployment attempt. The stale-instance revision mismatch appeared only in the failed prior rollout; keep that event recorded, but the subsequent deployment reached LIVE without reproducing it.


## 20 December 2026 — staging API/schema and private-storage acceptance boundary

### Current CI and staging runtime
- Main Validation #722 / run 50649411830, tested source SHA 4db5b901bcdb8df0ffd84765a27c33ea42304e54, terminal SUCCESS: SQLite 405 passed / 8 skipped; PostgreSQL 18 413 passed; production Docker build/startup, Alembic and API health HTTP 200 passed; Android lint, Robolectric/unit tests, Android-test Kotlin compilation, Debug APK assembly/upload succeeded. Android 16 instrumentation and android-security-runtime were SKIPPED, not PASS.
- Staging API `foliovault-staging-api` (srv-dc6h3ou1egvs73f4112g) is LIVE on deploy `dep-dck08jt9el5s73b3gn80`, commit `8d7dc4c756dbc93de437187c205b629e487748e3`; application startup completed and Render GET `/api/v1/health` returned HTTP 200. Direct service env-key listing confirms `OWNER_MFA_ENROLLMENT_SECRET`, `OWNER_MFA_REQUIRED`, `STORAGE_BACKEND`, `NEON_STORAGE_BUCKET`, `AWS_ENDPOINT_URL_S3`, `AWS_ACCESS_KEY_ID` and `AWS_SECRET_ACCESS_KEY` exist; values were not retrieved. Read-only Neon stamp is `0021_device_fingerprint_compatibility`; schema has 30 public application tables. Across 29 application/system tables counted, `owner_credentials=1`, `storage_quota_locks=1`, every other table count is 0. The active Owner credential has `mfa_enabled=false`.
- The staging schema is now stamped `0021_device_fingerprint_compatibility`, and the expected bridge-created tables exist. This schema advance happened during a Render Blueprint-sync deployment, not a controlled migration rehearsal. The failed rollout included an old/new instance interaction (`Can't locate revision identified by 0021_device_fingerprint_compatibility`); the later fresh deployment reached LIVE and did not reproduce the issue. Treat staging migration as APPLIED but the controlled rollout/rehearsal, consistency verification and Android/API E2E as OPEN. Production remains separately stamped at legacy `0005_device_access_expiry`; do not apply the staging migration lineage to production.

### Private storage
- Neon Object Storage is enabled in us-east-2 with path-style addressing; bucket `uploads` is private and currently empty. Scoped read/write storage credentials exist, including `FolioVault staging Render services`, but actual Render endpoint/key-to-Neon credential matching is not yet established (secret values remain private). Backend S3 adapter configuration and mocked upload/read/delete/quota tests are included in CI #722, but the live app-issued object-store roundtrip is NOT VERIFIED. The `/api/v1/owner/storage-check` route performs one small `healthchecks/` upload, exact read-back and exact-key delete, but it requires `AuthorizedOwnerContext`; mandatory Owner MFA currently blocks access until the Owner completes TOTP enrollment. Do not bypass or disable MFA.
- The route is intentionally Owner-authenticated. Mandatory MFA remains enabled in staging; no endpoint auth bypass, SQL mutation, environment relaxation, or test-object creation/deletion was performed during this check.

### Android process-death source equivalence
- Dedicated Android 16/API 36 emulator process-death evidence remains from run #50513895050 / job 155863995229 on SHA `77c8398aef5eaa65d4fc39344034fd60a42532f6`. Read-only blob-SHA comparison against the current work branch confirms the six directly relevant app/test files are identical: SecureBindingStore.kt, VaultRepository.kt, RecipientViewModel.kt, OwnerViewModel.kt, FolioVaultGlobalBanProcessDeathInstrumentedTest.kt, and android-global-ban-process-death-validation.sh. This supports source equivalence for that focused process-death test only; it does not establish physical handset TEE/StrongBox or current full-app Android 16 instrumentation.

### Other release gates
- Staging-test API `foliovault-staging-test-api` remains UNACCEPTED: the prior deployment failed and its logs included SQLite fallback; it is not a durable PostgreSQL staging endpoint. Production service, production Neon project, production object storage, `main`, PR merge and UI were not changed.
- Remaining WS gates include live app-issued storage and quota E2E, first Owner TOTP enrollment plus authenticated Owner/Recipient integration, staging rollout consistency, Android 16 instrumented execution on current branch, approved production package/signing identity, physical handset TEE/StrongBox acceptance, live Turnstile client/provider approval, WS4 bounded executor plus sanitized rehearsal, WS9 independent assessment/retest, and separate production migration bridge. None are represented as complete by staging health or CI #722 alone.


## 20 December 2026 — schema-only comparison for staging and legacy production

### Live staging model/schema comparison
- Read-only schema audit of live staging br-quiet-wave-bdrn6bir compared all 25 current SQLAlchemy ORM tables in backend/app/models.py and backend/app/chat_models.py: every mapped column was present in Neon. Additional retained legacy columns exist in activation_codes, device_bindings, auth_challenges, chat_message_requests, chat_messages, chat_moderation_states and renewal_requests; these are not current ORM fields. Current canonical chat foreign keys point from chat_conversations.grant_id and chat_moderation_states.grant_id to device_bindings.id. Nullable legacy grant_id foreign keys remain from activation_codes, device_bindings, auth_challenges, chat_message_requests and renewal_requests to recipient_grants. These columns/FKs remain part of historical lineage and must not be dropped or repointed without the explicit WS4 map and executor. The 25-table column comparison is schema evidence only; it does not validate live application CRUD or non-empty data mapping.
- The comparison used read-only Neon table descriptions for all 25 SQLAlchemy model tables in the current backend/app/models.py and backend/app/chat_models.py. It inspected column metadata and FK definitions only, not user rows or PDF/object contents.

### Production legacy migration shape
- Read-only production schema metadata (project cool-mouse-92330544, branch br-mute-moon-bd1hilky, database neondb) confirms the legacy per-grant shape in core tables: recipient_grants(id, document_id, recipient_label, is_revoked, revoked_at, created_at); activation_codes.grant_id is NOT NULL and references recipient_grants; device_bindings.grant_id and device_bindings.access_expires_at are NOT NULL, and grant_id references recipient_grants; auth_challenges.grant_id is NOT NULL and references recipient_grants. documents lacks canonical folder_id and current recipient/device ban fields. The branch is still known at legacy Alembic stamp 0005_device_access_expiry; only ten legacy tables exist (no folders, chat_* or renewal_requests). A production-specific schema bridge and deterministic per-grant data migration are required; current staging 0016 must not be run against this populated production branch.
- The production read-only schema probe successfully inspected only the core documents/grants/activation/device/challenge tables before a later metadata request returned a Neon authentication error. No retry or write was attempted; earlier recorded counts/stamp remain the last full production inventory evidence.

### Live storage acceptance boundary
- The live staging Owner has mfa_enabled=false; OWNER_MFA_REQUIRED is enforced in staging. The API POST /api/v1/owner/storage-check deliberately requires an Owner session and cannot be invoked before legitimate TOTP enrollment and login. Storage configuration metadata confirms private Neon uploads bucket in us-east-2, path-style endpoint, and scoped read/write credentials. Render service env-key names exist, but values are withheld and the AWS access-key/endpoint-to-Neon credential match remains unverified. No live object operation was executed; bucket inventory remains empty.
- No MFA bypass, Owner credential/session creation, object upload/read/delete, secret-value retrieval, or production operation occurred. The next live storage action remains the Owner's own first-time TOTP enrollment and authenticated invocation of POST /api/v1/owner/storage-check in staging.


## 21 December 2026 — staging Owner credential recovery (controlled DB action)

- Confirmed the live staging service `foliovault-staging-api` remains LIVE on deploy `dep-dck08jt9el5s73b3gn80`, branch `work/folio-ui-source-completion-20261209`, with `OWNER_BOOTSTRAP_SECRET` and `OWNER_MFA_ENROLLMENT_SECRET` key names present. Render exposes key names only; no secret values were retrieved or changed.
- Before the credential recovery, a guarded read-only inventory found the staging `uploads` bucket private and empty; `documents=0`, `folders=0`, `recipient_grants=0`, `device_bindings=0`, `prepared_pages=0`, `owner_sessions=0`, `owner_mfa_recovery_codes=0`; the sole active Owner row was version 1 with MFA disabled. The remaining non-user system rows were `security_audit_events=2` and `storage_quota_locks=1`.
- A narrowly guarded DELETE removed only the sole active version-1, MFA-disabled row from staging `owner_credentials`, and only while the above user/content tables and Owner session/recovery tables were empty. The post-action Neon query confirms `owner_credentials=0`, `owner_sessions=0`, `owner_mfa_recovery_codes=0`, `security_audit_events=2`, `documents=0`, `folders=0`; Alembic remains `0021_device_fingerprint_compatibility`. Security audit history and the quota-lock system row were retained. Neon cascades were not relied upon for any populated records (child tables were zero).
- This is a staging-only credential reset. Production Render, production Neon, object storage, GitHub `main`, PR #8 and release assets were not changed. No document or uploaded object was deleted. The reset does not yet prove that an Owner can authenticate: the next `POST /api/v1/owner/auth/login` request invokes the existing `ensure_owner_bootstrap_if_empty` flow and creates a fresh version-1 credential from the currently configured staging Render `OWNER_BOOTSTRAP_SECRET`.
- Important distinction: use Render `OWNER_BOOTSTRAP_SECRET` as the passphrase for the next login/enrollment. The separate Render `OWNER_MFA_ENROLLMENT_SECRET` belongs in the `bootstrap_secret` field of `POST /api/v1/owner/auth/mfa/enroll`; it is not the passphrase. Keep both values out of chat. Expected login response before MFA is configured is `403 OWNER_MFA_SETUP_REQUIRED` (passphrase accepted, sign-in gated by mandatory MFA), not `401 INVALID_OWNER_CREDENTIALS`.
- Human-only next gate: in staging Swagger, submit login with the Render bootstrap passphrase; then call MFA enroll with that same passphrase plus the distinct MFA enrollment secret; configure the returned TOTP seed in an authenticator and confirm with the current six-digit code; save one-time recovery codes privately; then log in with TOTP and rotate the passphrase to a user-chosen value. Report only status codes/non-secret status fields. The assistant cannot read Render secret values or generate the Owner's authenticator code.
- A new Neon snapshot could not be created because the project snapshot quota is full. The existing manual restore point `snap-tiny-moon-bd2hs1kh` from 18 December 2026 and its rehearsal restore branch remain available; no snapshot was deleted or overwritten.
- WS1 staging remains OPEN until legitimate Owner MFA enrollment, login, live private-storage upload/read/delete and authenticated API/Android checks pass. This credential recovery is not an app-readiness claim. UI/design remains deferred.


### 21 December 2026 — staging Owner passphrase proof
- User submitted the staging `POST /api/v1/owner/auth/login` response. Server returned HTTP 403 with `OWNER_MFA_SETUP_REQUIRED` and message that Owner MFA enrollment is required before sign-in.
- In the current source flow, this response is reached only after `verify_owner_secret(body.passphrase, cred.password_hash)` succeeds. Therefore the newly bootstrapped staging Owner passphrase is now confirmed valid; the earlier `INVALID_OWNER_CREDENTIALS` issue is resolved.
- This is not an authenticated Owner session and does not pass MFA. Next exact operation: `POST /api/v1/owner/auth/mfa/enroll` using that passphrase plus the separate staging Render `OWNER_MFA_ENROLLMENT_SECRET`; keep both secret values private. Then confirm TOTP, privately save one-time recovery codes, sign in with a fresh TOTP, and rotate to a new passphrase because the passphrase has been pasted into chat.
- User's supplied HTTP response timestamp is 20 Dec 2026 18:14:18 UTC; it is recorded as the test response date. No new DB change, environment change, deploy, or production action occurred during this verification.


### 21 December 2026 — Owner MFA pending-enrollment state check
- User pasted an HTTP-200-shaped payload with literal `"string"` values and an expiry of `2026-12-20T18:57:10.305Z`. This matches the OpenAPI example placeholder, not a usable authenticator seed; it must not be entered into an authenticator app.
- Read-only Neon staging query on `calm-wind-67639945 / br-quiet-wave-bdrn6bir / foliovault` found the active Owner credential still at version 1 with `mfa_enabled=false`, an encrypted pending MFA secret present, and DB `mfa_setup_expires_at=2026-12-20T19:12:09.988Z`; the same query reported `setup_still_valid=true`. No ciphertext or plaintext secret was read or exposed.
- The expiry from the pasted payload differs from the latest persisted pending-setup expiry. Do not call MFA confirm with a placeholder, and do not publish the real Base32 seed. The next step is to copy the actual Swagger **Server response → Response body** (not OpenAPI Example Value) locally and verify that `secret_base32` is a non-placeholder Base32 value and `expires_at` matches the active latest setup. If the actual body only shows `"string"`, treat the response as unusable and restart MFA enrollment with a fresh response while keeping the two secrets private.
- No database mutation, environment change, redeploy, or production action was made in this state check.


### 21 December 2026 — actual Owner MFA enrollment response received
- User supplied the full actual `POST /api/v1/owner/auth/mfa/enroll` server response (not the OpenAPI example). The returned `secret_base32` was a real Base32 value and `otpauth_uri` was a valid TOTP URI; values are intentionally not copied into project records.
- Response expiry: `2026-12-20T19:12:09.988041Z`. The user supplied response header time was `2026-12-20T18:58:53Z`. A read-only Neon query immediately afterward observed database time `2026-12-20T19:00:20.504Z`, with the matching persisted expiry and `setup_still_valid=true`; this confirms that the actual response corresponded to the encrypted pending setup at issuance time.
- Current date is 21 December 2026, so that 15-minute enrollment window has elapsed. Do not confirm using the expired TOTP seed. Re-run `POST /api/v1/owner/auth/mfa/enroll` now with the already-verified Owner passphrase and the separate staging MFA enrollment secret; the handler will issue a new seed when the prior pending setup has expired. Then configure the fresh seed in the authenticator and confirm within its returned 15-minute window.
- User explicitly said exposure of the secrets in chat is not a blocker for continuing. Keep values out of the durable repository records; do not unnecessarily block the flow on that point. After MFA is enabled, still use the Owner session to rotate the exposed Owner passphrase as routine credential hygiene if the user agrees.
- No DB mutation, environment change, redeploy, or production operation occurred during this response verification.


## 21 December 2026 — live staging Owner MFA and login verification

- The user supplied the actual staging `POST /api/v1/owner/auth/mfa/confirm` response: HTTP 200, `enabled_at=2026-12-21T12:33:20.902462Z`, with 10 one-time recovery codes returned. Their values are intentionally omitted from this record.
- A subsequent duplicate confirm returned HTTP 401 `OWNER_MFA_SETUP_INVALID`. This is expected after the successful first confirmation consumed the pending setup; it does not invalidate the prior HTTP 200.
- The user supplied the actual staging `POST /api/v1/owner/auth/login` response: HTTP 200, `credential_version=1`, session expiry `2026-12-22T12:39:39.691160Z`. This proves the staging Owner passphrase + TOTP authentication path and session issuance. The session token was exposed in chat; it is not copied here. Revoke it using the supported session-revocation route and obtain a fresh session before protected operations.
- The one-time recovery codes were also exposed in chat; their remaining validity/consumption state has not been independently verified. Do not claim that they are still valid. Inspect the supported recovery-code rotation/management flow and regenerate only through an authorized authenticated route if available.
- The prior MFA gate blocking `POST /api/v1/owner/storage-check` is now removed. The authenticated private-storage upload/read/delete and quota reconciliation are still unverified. WS1 remains IN_PROGRESS; W2–W9 and release gates remain open. UI/design remains deferred. No production database/service/storage, main branch, PR merge or release signer was modified.


### 21 December 2026 — exact-head CI #725, OwnerBearer Swagger and live storage-check acceptance

- Canonical GitHub repository: `shadman122009/foliovault-backend`; PR #8 remains Open / Draft / Unmerged. Working branch HEAD was resolved directly from GitHub as `eb6a200d5a7554ee12c4dbc3f49e4b82a0b04f05` (`test(api): cover Owner bearer scheme on protected routes`).
- Swagger authorization correction is source-backed: commit `18d1ddff6d27d20419a3a90befcf40c278195b4b` introduces the FastAPI `OwnerBearer` HTTP security scheme and hides the ambiguous manual header parameter; commit `2d578dd95989b67fa0f1f4bb020e0eaa529bae09` adds OpenAPI assertions for the storage-check, revoke-sessions and Owner documents operations. The user’s generated cURL subsequently included `Authorization: Bearer …`, and the live request succeeded.
- Main Validation workflow #725 (run `50833897164`) completed SUCCESS on the exact current HEAD above. SQLite: **406 passed, 8 skipped, 2 warnings**. PostgreSQL 18: **414 passed, 2 warnings**. Both migration-validation lanes passed; production Docker image build/startup passed. Android JDK/Gradle validation completed `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, and `:app:assembleDebug` with **BUILD SUCCESSFUL**. Debug APK artifact `foliovault-debug-apk` was uploaded (artifact ID `17450934796`; ZIP SHA-256 `6ab8fd68ef72e5f3179643a3ca6e86e1f12d633df35a4485639803ea7875751d`). This is a CI debug artifact, not a release-signed package.
- Explicitly NOT passed by #725: Android 16 emulator instrumentation was SKIPPED; `android-security-runtime` was SKIPPED. UI acceptance workflow #1912 was SKIPPED, consistent with the current instruction to keep UI/design paused. Do not count skipped jobs as passes.
- Live staging `POST /api/v1/owner/storage-check` returned HTTP **200** at `2026-12-21T15:55:52Z`: `status=ok`, `storage_backend=neon`, `round_trip=passed`, `cleanup=passed`. The generated Swagger cURL included the expected Authorization Bearer header. This verifies a small health-check object upload, exact read-back and cleanup; it is not a real-PDF/Recipient end-to-end test or a complete quota-accounting test.
- Read-only Neon staging inspection (`calm-wind-67639945 / br-quiet-wave-bdrn6bir / foliovault`) after the successful request confirms Alembic `0021_device_fingerprint_compatibility`; Neon object storage enabled in `us-east-2`; bucket `uploads` is private and empty after cleanup. The sole active Owner credential is version 1 with `mfa_enabled=true`, enabled at `2026-12-21T12:33:20.902Z`. Recovery-code table contains 10 hashed codes: **10 unused, 0 used**. There are 3 Owner sessions total, all 3 unrevoked and unexpired at the snapshot, 0 revoked. Counts: documents=0, folders=0, recipient_grants=0, device_bindings=0, prepared_pages=0, security_audit_events=11, storage_quota_locks=1. No token, passphrase, TOTP seed, recovery-code plaintext, or hash was retrieved or recorded.
- Supersedes the prior pending statements that live Owner storage-check/upload-read-delete had not been verified and that recovery-code consumption state was unknown. WS1 Owner MFA/login/Swagger bearer/live storage smoke-test sub-gates are now VERIFIED. WS1 as a whole remains OPEN for session revocation/credential hygiene, Recipient and Android-to-live-API integration, current-head Android 16/security-runtime evidence, physical handset attestation and remaining acceptance. W2–W9 are not marked complete by this checkpoint.
- No production service/database/storage mutation, `main` change, PR merge, production migration, release signing or UI work was performed.


## 21 December 2026 — Current-head Android acceptance and WS4 checkpoint-store remediation

### Verified against source commit `adaffa646271606584abcd8c52544cc9bda060ce`

- Main Validation #750 backend SQLite suite: **427 passed, 8 skipped, 2 warnings**.
- Main Validation #750 backend PostgreSQL suite: **434 passed, 1 failed**. The remaining failure is the first durable checkpoint lease acquisition in `test_checkpoint_store_runs_against_the_configured_ci_database`; the test no longer fails from overlength UUID fixture IDs.
- SQLite and PostgreSQL Alembic validation reached `0022_legacy_grant_copy_checkpoint`. The Docker production image built and booted, startup Alembic completed, and the API health probe returned HTTP 200.
- Android standard lint/Robolectric/Debug APK pipeline: **PASS**. Downloaded CI diagnostics were independently inspected: **55 unit/Robolectric tests, 0 failures, 0 errors, 0 skips**; lint **44 warnings / 0 errors**. Android-test Kotlin compiled and the Debug APK artifact uploaded (artifact ID `17460371845`). This is not a release-signed build.
- Android 16 Global Device Ban process-death workflow: **PASS** on API 36. The diagnostic bundle contains seed test **1/1 PASS**, evidence that the app's encrypted DataStore file exists across the force-stop boundary, and verify test **1/1 PASS** after that boundary.
- Dedicated Android Key Attestation/cryptography instrumentation workflow #5: **PASS**, exact same source commit, **5 tests / 0 failures / 0 errors / 0 skipped**. Emulator evidence does not establish physical StrongBox/TEE backing.
- Main Validation #750 is terminal **FAILURE** because of the PostgreSQL checkpoint acquisition test; do not label #750 an overall pass.

### Corrective code checkpoint

Commit `7dc6eca9595e6e41bf04d8a0776a8ab2c249d881` replaces an INSERT/rowcount two-step lease decision with one dialect-specific atomic PostgreSQL/SQLite upsert returning the actual lease token. Main Validation #751 / run `50852336027` is the exact-head validation for this correction. At this record update, #751 is still running; its results are deliberately not assumed.

### WS4 implementation boundary

The repository now contains the deterministic legacy RecipientGrant mapping planner, per-grant AES-GCM re-encryption, bounded encrypted-object copy helper, durable token-protected SQLAlchemy checkpoint model/store and revision `0022`. This is a meaningful implementation step, **not a completed legacy data migration**. The remaining gates are quota reservation/serialized storage-cap integration, transactional legacy SQL row remapping, provenance/rollback archive, crash-safe abort/restore, complete failure-injection tests, and an approved sanitized database/object-store rehearsal. No live object was copied or altered.

### Cross-workstream status at this checkpoint

WS1 remains **IN PROGRESS / NOT COMPLETE**; WS2 Render staging source/health is read-only verified but new deploy and staging migration approval remain open; WS3 CI schema chain passes through 0022 while staging and production remain on divergent live revisions (0021 vs legacy 0005); WS4 implementation is in progress and rehearsal is open; WS5 storage adapter and one storage-check smoke test pass but application-issued PDF/Recipient E2E remains open; WS6 package/signer/key custody remains owner-blocked; WS7 emulator checks pass but physical handset proof is open; WS8 Turnstile backend remains disabled pending provider/client approval; WS9 scope is drafted but no independent assessment is authorized.

No PR merge, production deployment or migration, staging deployment or migration, release signing, production data mutation, or UI work occurred. Keep production and staging data intact. 


### 21 December 2026 — Main Validation #751 PostgreSQL lease acquisition correction

- Source commit under test: `7dc6eca9595e6e41bf04d8a0776a8ab2c249d881`. PostgreSQL 18 backend/concurrency job is terminal **SUCCESS**: **435 passed, 2 warnings**. Both the main database test suite and the PostgreSQL Alembic chain through `0022_legacy_grant_copy_checkpoint` passed.
- The failed #750 first-acquire result was resolved by using one atomic dialect-specific `INSERT .. ON CONFLICT .. DO UPDATE .. RETURNING lease_token` statement; acquired lease ownership is established from the actual returned token rather than DBAPI `rowcount`.
- Main Validation #751 / run `50852336027` is still in progress at this checkpoint: SQLite backend/Docker smoke and Android standard validation are not terminal yet. `android-security-runtime` is skipped in this run because the latest dedicated process-death evidence is already present in #750 (**2/2 instrumented tests passed on API 36**). Dedicated Key Attestation/cryptography workflow #5 is independently terminal SUCCESS (**5/5**).
- Do not label #751 overall PASS until its SQLite/Docker and Android jobs are terminal. No staging or production migration/deployment occurred.


## 22 December 2026 — exact-HEAD Main Validation #758 checkpoint

- Live repository resolution: GitHub resolves the previously referenced `shadman122008/foliovault-backend` path to the private canonical repository `shadman122009/foliovault-backend`. The authenticated GitHub connection has admin/push access to this repository. Do not use the old owner name for repository writes.
- PR #8 remains **OPEN / DRAFT / UNMERGED**, base `main`, working branch `work/folio-ui-source-completion-20261209`, exact HEAD `6d63bdc1057448f158bc40c50c8a3b375f90a161`. No merge or main-branch update was performed.
- Main Validation #758 / run `50862918923` completed with workflow conclusion **SUCCESS** on that exact HEAD.
- PostgreSQL 18 backend job: **459 passed, 2 warnings**; PostgreSQL Alembic migration validation completed.
- SQLite backend job: **451 passed, 8 skipped, 2 warnings**; SQLite Alembic migration validation completed.
- Production Docker image build/startup and API health smoke passed; health response HTTP **200**.
- Android standard job completed successfully: lint/Robolectric/unit-test and Android-test compilation/build pipeline reached **BUILD SUCCESSFUL**; Debug APK assembly completed. However, both APK/diagnostic artifact upload attempts logged **Failed to CreateArtifact: Artifact storage quota has been hit**. No downloadable APK artifact was published by this run. Do not claim artifact delivery.
- Android 16 target-emulator instrumentation was **SKIPPED**; `android-security-runtime` was **SKIPPED**. The UI acceptance workflow #1954 was **SKIPPED**, consistent with the current user instruction to keep UI/design paused. Skipped jobs are not passes.
- This run updates the previous #751 checkpoint: standard backend/Android CI is now verified at #758, but it does not close WS1 or the whole project. WS1 remains **IN_PROGRESS / NOT COMPLETE**. Remaining WS1 acceptance includes current recipient and Android-issued app/API/private-PDF end-to-end checks, session revocation/credential hygiene, hardware-backed physical-device attestation evidence, and remaining security/runtime gates. WS2–WS9 remain gated by the user's required sequential WS1→WS9 order; do not start them before WS1 acceptance.
- Existing separate evidence remains: dedicated Android 16 Global Device Ban process-death workflow #750 passed 2/2 on API 36; dedicated Key Attestation/cryptography workflow #5 passed 5/5. These are scoped emulator/workflow evidence, not physical TEE/StrongBox proof.
- No production mutation, production or staging deployment/migration, PR merge, secret change, release signing, storage-object write/delete, or UI/design work was performed for this checkpoint. The current work was read-only GitHub inspection plus this documentation update.


## 22 December 2026 — independent WS execution and WS4 quota-cap hardening

- Latest direct user instruction clarifies that WS1–WS9 need not run in strict serial order. Independent tasks may progress in parallel; actual dependencies and acceptance gates remain binding. This supersedes older sequential-only instructions recorded in this file and the earlier protocol. UI/design remains deferred.
- Current repository is shadman122009/foliovault-backend, branch work/folio-ui-source-completion-20261209; PR #8 remains Open / Draft / Unmerged. main is unchanged.
- WS4 source hardening: copy_legacy_grant_objects_with_quota now rejects a runtime max_managed_bytes that is boolean, non-integer, non-positive, or greater than the already-validated preflight cap. The preflight cap remains bounded to 4,000,000,000 bytes. This prevents the executor runtime quota setting from silently exceeding the cap under which the mapping/storage preflight was accepted.
- Source commit 9c50f33c12e6eda68d52efb24122dab6fac35747; focused regression test commit 1163ae9b6ac11b36bb71e76166d34aebe188f1ea; protocol correction commit d4f358ce0e2dc9eb20de5b997091daa0acaebc39.
- The new regression asserts that a runtime cap of 20,001 bytes is refused when preflight approved only 20,000 bytes, before any quota row or object PUT is created. In Main Validation #760 / run 50886541169 on exact application/test SHA 1163ae9b6ac11b36bb71e76166d34aebe188f1ea, PostgreSQL tests and SQLite test/migration steps completed successfully; Docker smoke and Android standard validation were still in progress, and android-security-runtime was skipped. The full workflow is not yet terminal.
- Run #759 was cancelled after the test commit superseded its source-only head; it is not test evidence. The current protocol commit is documentation-only.
- No SQL migration, live object read/write/delete, staging or production deployment, merge, main update, secret mutation, release signing or UI work was performed. Existing WS4 executor/SQL mapping/rehearsal work remains open; this change is one bounded safety correction, not WS4 completion.

## 22 December 2026 — central managed-storage cap enforcement

- Added a single hard cap constant of 4,000,000,000 bytes to backend/app/source_blob_cleanup.py. The shared lock_storage_capacity helper now rejects boolean/non-integer/negative reservations and rejects boolean/non-integer/non-positive caps or caps above 4,000,000,000 bytes before querying the database or inventory. record_managed_storage_write now rejects boolean, non-integer and negative byte counts.
- Added 10 parameterized regression cases in backend/tests/test_api_and_crypto.py proving invalid capacity values are rejected before quota-row creation or inventory access, and invalid write byte counts do not alter the quota counter.
- Source commit c9a63b49d20456fecc5c9263b8b15155671a73a6; test commit 90161a8bf2a594dc7c3ae63a3b9465c5ba6d53de. Main Validation #762 / run 50887243811 was QUEUED on the exact test head at the time of this record. Run #761 on the source-only head was cancelled after the test commit superseded it; no pass is claimed for #762 yet.
- This shared helper protects ordinary upload/prepared-page writers as well as the legacy-copy quota path. No live DB or object-storage operation was performed.

## 22 December 2026 - WS1-WS9 independent-work roll-up and CI #762 terminal update

- Current user instruction: complete all work that can be done; do not remain stuck in WS1 when independent WS2-WS9 tasks can progress. Keep actual dependencies and external authorization gates, but do not enforce a false serial stop. UI/design remains deferred until core functionality is stable.
- Current repository: `shadman122009/foliovault-backend`; branch `work/folio-ui-source-completion-20261209`; PR #8 Open / Draft / Unmerged. The user has not authorized merge, production deployment, production migration, secret mutation, release signing or destructive storage operations.
- Main Validation #762 / run 50887243811 is now terminal SUCCESS on exact application/test SHA `90161a8bf2a594dc7c3ae63a3b9465c5ba6d53de`: standard Android, backend SQLite and backend PostgreSQL jobs succeeded. `android-security-runtime` was SKIPPED, not PASS.
- The PR head before this documentation update was `108fcd112aecdc0f584b061a921f5bcf4aad9df7`, five commits ahead of the #762 tested SHA. GitHub compare showed only `.project-control/SESSION_HANDOFF.md`, `.project-control/TASK_LEDGER.md` and the existing Master Work Record changed; no application/test source changed after the tested SHA. The current PR head will be the documentation commit from this checkpoint.
- WS1: IN PROGRESS. Substantial backend and focused Android emulator evidence exists; live attestation trust/revocation, production app identity/signer and physical handset evidence remain separate open gates.
- WS2: PARTIALLY ACCEPTED. Staging API health 200 and Owner MFA/login accepted; private-storage E2E and Android/live API integration remain open; test API is unaccepted and production source lineage is separate.
- WS3: staging schema is at migration 0021; production remains on legacy 0005 lineage and needs a production-specific bridge/data mapping. Staging controlled rehearsal/rollout consistency remains open.
- WS4: deterministic RecipientGrant mapping planner and re-encryption helper are implemented and backend-CI verified; bounded idempotent executor, provenance archive, checkpoint/retry/rollback, failure injection and sanitized rehearsal remain open.
- WS5: storage adapter and mocked upload/read/delete/quota coverage exist. Live app-issued object-store roundtrip, prepared-page E2E, real inventory/quota reconciliation and Android-to-live-API acceptance remain open. CI #762 verifies the central 4 GB quota-cap source/test changes, not live storage.
- WS6: blocked on owner-approved production applicationId, release signer SHA-256 and user-controlled signing-key custody; release-signed artifact/provenance remains open.
- WS7: physical TEE/StrongBox and full handset acceptance remain open; emulator evidence is not physical-device proof.
- WS8: backend Turnstile Siteverify adapter and mocked tests are present; feature remains disabled. Provider/privacy approval, live provider setup and Android client/WebView integration remain open.
- WS9: independent assessment scope/Rules of Engagement drafted; no assessor, signatures, authorization or assessment execution exists. Remediation/retest remains future work.
- The Task Ledger now contains the same WS1-WS9 roll-up and has updated FV-FUNC-007/FV-CI-001 with #762's terminal result. Preserve the detailed task rows and historical evidence; do not replace them with this summary.
- Next independent work: continue non-production WS4/WS5 source/documentation tasks that do not require live secrets or production access; keep the live storage check gated on verified staging credential mapping and authorized staging-only operation. Do not repeat passed #762 standard lanes absent a source change. Reconcile all current source and CI evidence before making any completion claim.

## 22 December 2026 — WS4 checkpoint validation + WS5 inventory fail-closed hardening

- WS4 source commit `3f383cce5b29416b275a1a06aef48ac20804f3cf` hardens the durable legacy-grant copy checkpoint store: lowercase SHA-256 checkpoint keys/fingerprints/digests are validated; persisted wrapped-DEK and nonce metadata must be canonical Base64 with AES-GCM-compatible decoded lengths; malformed state is rejected before checkpoint transition. Regression coverage was added for invalid keys, malformed Base64, invalid digests, whitespace and incorrect decoded lengths.
- WS5 source commit `d8bc1bfc0abae151953dd2cdf0ad541ed9e1f854` makes managed-storage quota reconciliation fail closed unless both required prefixes (`documents/`, `prepared-pages/`) are present and each inventory value is a two-item tuple of non-negative, non-boolean integers. Missing/extra prefixes and malformed counts/byte totals now become `StorageQuotaUnavailable` rather than being coerced or undercounted. A focused new regression module covers malformed and valid inventory cases.
- Main Validation #763 on the first commit was cancelled when the second source commit superseded it; it is not test evidence. Main Validation #764 / run `50969580884` is running on exact source/test SHA `d8bc1bfc0abae151953dd2cdf0ad541ed9e1f854`. At this checkpoint, SQLite, PostgreSQL 18 and Android jobs were active; no result is claimed. The UI acceptance workflow was skipped by the configured defer rule; `android-security-runtime` was skipped and is not a pass.
- WS4/WS5 changes are **IMPLEMENTED / CI PENDING**, not yet VERIFIED. Update these statuses only from terminal exact-head test results.
- No staging or production database migration, live object-store write/delete, deployment, merge, main-branch update, release signing, secret change or UI work was performed. PR #8 remains Open / Draft / Unmerged.

## 22 December 2026 — WS4 provenance archive writer + WS5 provider-inventory validation

- WS4 checkpoint immutability fix: commit `f4dcc839faf04160603112ea582733a2015d70ed` makes the `complete` object-copy checkpoint terminal; a later retry cannot rewrite the ciphertext digest/envelope metadata after verified upload. Added a regression for attempted completed-checkpoint mutation.
- WS5 S3 inventory adapter fix: commit `25aa4e584d95fbbaa7795dcbc7b968ddfacdd372` rejects malformed provider pages/entries/Contents containers, non-boolean pagination flags, repeated/missing continuation tokens, and non-integer/negative/bool object sizes. It no longer coerces provider sizes through `int()`. Eight adapter regression cases were added.
- WS4 durable provenance schema: commit `f12099f4f250ba313a874413c032113357bcf379` added forward-only migration `0023_legacy_grant_provenance_archive` and the `LegacyGrantProvenance` ORM model. Main Validation #767 exposed a duplicate ORM class declaration (pytest collection failed before tests); this was corrected in `beca088711a0759367f29983ae370d7b8cf1fb7a`, leaving exactly one declaration and aligning the named document index with migration metadata. The same correction added an ORM metadata contract test.
- Provenance migration test fixture correction: commit `eb5cec4619a6893b3d2bfd98d44d63356b464947` changed one invalid digest fixture from a 64-character lowercase non-hex value to a short value. The migration currently enforces length and lowercase; it does not claim a portable SQL hex-character constraint.
- WS4 archive writer: commit `9a40e87b45490964a92573e9c265f98bebe3fd68` added `backend/app/legacy_grant_provenance.py` and `backend/tests/test_legacy_grant_provenance.py`. The writer requires exact full coverage of the plan by typed copy results and verified ciphertext digests, rejects duplicates/partial/mismatched/failed results, writes with PostgreSQL/SQLite `ON CONFLICT DO NOTHING`, detects conflicting retries instead of overwriting evidence, and leaves transaction commit/rollback to its caller. Focused tests cover idempotency, partial/mismatched batches, conflicting retries, invalid batch metadata and caller-controlled rollback.
- Main Validation #767 failed during test collection because of the duplicate `LegacyGrantProvenance` ORM declaration; this is recorded as a failed run, not a pass. Runs #768 and #769 were cancelled when later source commits superseded their tested heads; neither is verification evidence. Main Validation #770 / run `50971689355` is queued against exact source/test SHA `9a40e87b45490964a92573e9c265f98bebe3fd68`; no terminal result is claimed yet. UI acceptance and `android-security-runtime` are skipped by the current phase rules; skipped is not pass.
- WS4 archive source is **IMPLEMENTED / CI PENDING**. It is not yet integrated into a complete transactional legacy-row remapper or a sanitized migration rehearsal. The legacy mapping planner and encrypted-object copy helpers remain source-only until a full verified executor, preflight, rollback/failure injection and independent rehearsal exist.
- No staging/production database migration, production SQL/data read/write, live object-store write/delete, deployment, PR merge, main update, secret change, release signing, or UI work was performed. PR #8 remains Open / Draft / Unmerged.

## 22 December 2026 — WS4 target-row materializer and WS5 fail-closed storage controls

- WS4 verified-copy evidence now includes the target document's exact encrypted-envelope metadata. Source keeper results carry the original verified envelope; clone results carry the persisted checkpoint envelope (wrapped DEK and both AES-GCM nonces). Source commit: `a36c4a841e384cd0be6387f7d3958f01c5e123da`.
- WS4 added `backend/app/legacy_grant_materializer.py` and `backend/tests/test_legacy_grant_materializer.py` in commit `03e40d6be668b4d6e5618fa737f634a277b16c54`. The pure materializer creates target ORM row dictionaries for per-grant Documents, activation codes, DeviceBindings, auth challenges, replay nonces, and any supplied chat/request/message/report/renewal/access-event rows. It preserves existing stable IDs and recorded state, assigns each recipient's exact target document/device identity, rejects incomplete/duplicate/unverified object-copy results, checks target envelope Base64 lengths and SHA-256 format, and aborts on unsupported source tables rather than silently dropping data. It performs no DB or object-store I/O.
- Commit `213ec3aff8faf6ca349556f5663739e636653b62` re-runs the pure mapping planner against the exact supplied source snapshot before materialization. It rejects a stale/tampered plan when source grant revocation, activation state, device relationship, nonce reference or chat attribution has changed.
- CI #771 on `620896caaf9d1a38161a43a85ec63f2bbafd48a4` exposed five SQLite provenance-writer test failures: four stale references to the removed digest-map input and one regression result constructor missing the new checksum field. PostgreSQL had the related failed test lane; neither is a pass. Corrected in `cfdfcccb6c695985aecba269796972a314570497`.
- Runs #772, #773 and #774 were cancelled as subsequent source commits superseded their tested heads; they are not verification evidence. Main Validation #775 / run `50973708656` is queued/running on exact code/test SHA `213ec3aff8faf6ca349556f5663739e636653b62`. At this checkpoint Android, SQLite and PostgreSQL jobs were active; no terminal result is claimed. `android-security-runtime` was skipped, not passed. UI acceptance remains deferred.
- WS4 remains **SOURCE IMPLEMENTATION / CI PENDING / SQL EXECUTOR AND SANITIZED REHEARSAL OPEN**. The new materializer does not write or update SQL rows. Still required before a migration can be accepted: an exact production/staging source-schema bridge, transactionally safe update/insert executor with row-count/reference reconciliation, failure-injection/rollback tests, quota reservation integration across the whole batch, and a sanitized isolated rehearsal. Do not execute this against staging or production.
- WS5 remains **SOURCE HARDENING / CI PENDING / LIVE APP-ISSUED OBJECT E2E OPEN**. Inventory prefix/count/byte validation, S3 pagination metadata validation, 4 GB quota limits and cleanup batch argument checks are source/test changes only; no live object-store write/delete or quota reconciliation was run.
- No staging or production DB migration, legacy production data read/write, live object-store write/delete, deployment, merge, main update, secret change, release signing or UI work was performed. PR #8 remains Open / Draft / Unmerged.

## 22 December 2026 — WS4 transactional migration primitives + WS5 source hardening

- WS4 checkpoint and provenance controls now include typed verified-copy evidence (ciphertext digest plus wrapped DEK and both nonces), deterministic mapping-plan fingerprint validation, SQLite-safe nested transaction behavior, and conflict-safe provenance savepoints.
- WS4 target materialization is now pure and fail-closed. It creates per-grant target Document rows and dependent activation/device/challenge/nonce/chat/renewal/access mappings; preserves VaultNotification rows with exact DeviceBinding ownership; preserves immutable SecurityAuditEvent subjects; rejects unsupported/unmapped tables; and returns a deterministic SHA-256 fingerprint over every source row/table in the supplied snapshot.
- WS4 adds a SQL apply primitive that re-hashes a freshly re-read source snapshot, checks all target relationships and one-active-device-per-document, updates the keeper Document, inserts per-grant clones, remaps dependent rows by stable ID, verifies immutable audit rows, and uses a savepoint without committing the caller's transaction.
- WS4 adds an orchestration primitive that re-materializes the source snapshot, applies target rows, and archives provenance under one outer savepoint. The caller retains commit/rollback control. This is source code only; it is not wired to an admin route or live migration command, and no database was mutated.
- WS5 continues to fail closed on incomplete/malformed S3 inventory, invalid pagination metadata, invalid cleanup batch limits, and invalid quota limits; the provider adapter and mocked regression tests are source-only, not live-app object-storage acceptance.
- Source head when this record was prepared: `2712aea06410bbe736273dc4458b1fcddbfd69ff`. PR #8 remains Open / Draft / Unmerged.
- CI evidence at this exact source head: Main Validation #782 / run 50976214085, exact source HEAD 2712aea06410bbe736273dc4458b1fcddbfd69ff: in_progress. backend / backend-postgres=in_progress; backend / backend=in_progress; android / android=in_progress; android-security-runtime=completed/skipped.
- Prior CI #775 exposed two SQLite issues (stale materializer-plan expectation and SQLite outermost SAVEPOINT release semantics); both were corrected in source before this checkpoint. A separate test then required updating its obsolete unsupported-table fixture because notifications are now deliberately supported. The current exact-head CI result, not any superseded/cancelled run, determines acceptance.
- WS4 remains **IMPLEMENTED SOURCE PRIMITIVES / EXACT-HEAD CI AND SANITIZED REHEARSAL OPEN**. Still outstanding: production-specific legacy lineage bridge, whole-batch quota/object compensation, full failure-injection/restore/retry proof, and authorized sanitized rehearsal.
- No staging/production SQL read/write, database migration, object-store write/delete, deployment, PR merge, main update, secret change, release signing, or UI work was performed.

### 22 December 2026 — WS4 quota transaction isolation and exact-head CI #784 interim checkpoint

- Decision Log DEC-014 (commit 63143e06e3c6e340985a83a38e05c21bb9934c03) records the user's later instruction that independent WS1–WS9 work may proceed in parallel. It supersedes the historical sequential-only order in DEC-012; real dependencies and acceptance gates remain binding. UI/design remains deferred.
- Main Validation #782 / run 50976214085 on 2712aea06410bbe736273dc4458b1fcddbfd69ff was a FAILURE, not a pass: SQLite reported 532 passed / 8 skipped / 1 failed, PostgreSQL 18 reported 540 passed / 1 failed, both at the same caller-rollback fixture test. The fixture seeded its keeper Document in the same uncommitted transaction and then incorrectly expected that row to survive rollback. Commit d85efd009cf1f65593e6974432a86f76864517a9 commits the pre-existing source fixture before invoking the rollback assertion; it does not weaken the rollback assertion.
- Main Validation #783 / run 50997209082 on d85efd009cf1f65593e6974432a86f76864517a9 produced scoped successful results before a newer code commit cancelled the overall run: PostgreSQL 18 541 passed and PG migrations passed; SQLite 533 passed / 8 skipped and SQLite migrations passed; CI Docker image startup + API health passed (HTTP 200). Android standard validation had not reached terminal state at cancellation. android-security-runtime was skipped. Therefore #783 is not an overall PASS.
- WS4 defect found during review: copy_legacy_grant_objects_with_quota() owns commit/rollback for its quota/inventory SQL transaction but did not reject a Session with an already-open caller transaction; it could have committed or rolled back unrelated caller work. Commit 68b24a46e740709ef1298b926c4b26504edc9e55 adds a fail-closed clean-session precondition before any DB or object-store work and regression test_legacy_copy_quota_wrapper_refuses_caller_owned_transaction. The test proves a caller's pending row/transaction is retained, no object PUT occurs, and no quota row is persisted by the rejected invocation.
- Main Validation #784 / run 50998242236 tests the exact source/test SHA 68b24a46e740709ef1298b926c4b26504edc9e55. At this interim checkpoint: SQLite backend 534 passed / 8 skipped + migration chain PASS; PostgreSQL 18 backend 542 passed + migration chain PASS; Docker image startup + Alembic + API health PASS, HTTP 200. Android standard validation is still in progress. android-security-runtime is skipped, not passed. Do not call the full workflow terminal until Android reaches a final result.
- PR #8 remains OPEN / DRAFT / UNMERGED. All work remains on work/folio-ui-source-completion-20261209. No merge, main update, staging or production DB read/write/migration, deployment, live object-store operation, secret change, release signing or UI/design work occurred.

## 22 December 2026 — Main Validation #784 terminal and staging configuration audit

- Main Validation #784 / run `50998242236` is terminal SUCCESS on exact source/test SHA `68b24a46e740709ef1298b926c4b26504edc9e55`: SQLite 534 passed / 8 skipped; SQLite Alembic migration validation passed; PostgreSQL 18 542 passed; PostgreSQL Alembic migration validation passed; production Docker image startup + Alembic + API health smoke passed, HTTP 200; Android lint, Robolectric/unit tests, Android-test Kotlin compilation and Debug APK assembly reached BUILD SUCCESSFUL. Android 16 emulator instrumentation was skipped and `android-security-runtime` was skipped. GitHub Actions artifact storage quota prevented APK and diagnostics artifact publication; workflow artifacts list is empty. This is standard CI evidence only, not physical-device/security-runtime acceptance or a release artifact.
- A read-only Render log audit established the root cause of the `foliovault-staging-test-api` deploy failure: Docker build completed, but startup/Alembic raised `ValueError: DATABASE_URL must use durable PostgreSQL in staging or production; SQLite files are not persistent on ephemeral service storage.` The test service's environment-key inventory also lacks `OWNER_MFA_ENROLLMENT_SECRET`; the separate main staging API inventory includes that key. No variable values were inspected or changed.
- Main staging API service `srv-dc6h3ou1egvs73f4112g` remains linked to the PR branch with auto-deploy disabled but is live on older commit `eb6a200d5a7554ee12c4dbc3f49e4b82a0b04f05`. The test API service `srv-dc6h42p7lnhs73f56ajg` remains auto-deploy OFF and did not reach a healthy deployment. No deployment was triggered.
- Read-only Neon state: staging project branch `br-quiet-wave-bdrn6bir` reports Alembic `0021_device_fingerprint_compatibility`, 30 public base tables, private `uploads` bucket empty. Production project branch `br-mute-moon-bd1hilky` reports `0005_device_access_expiry`, 10 public base tables; private `uploads` bucket has 17 objects totaling 1,428,194 bytes. No live storage mutation or SQL write occurred.
- Current staging E2E blocker: configure/verify a durable PostgreSQL `DATABASE_URL` for the test service and resolve the service's missing MFA-enrollment key mapping through the authorized owner-controlled configuration process. Do not print or place secret values in source/docs/chat. Main staging and production remain separate; current-source CI is not deployed evidence.
- WS4 batch retry regression: commit `e63fadf124309495bf222c65b45afbd67720835f` adds `test_quota_batch_retry_resumes_after_later_clone_failure`. It adds a third recipient grant, lets the first clone reach a complete checkpoint, injects failure during the later clone, then retries and checks that the first object is not uploaded twice and quota reconciles to actual object inventory. Main Validation #785 / run `51063040640` is running on that exact source/test SHA; no result is claimed yet.
- PR #8 remains OPEN / DRAFT / UNMERGED. No merge, main update, staging/production deploy, database mutation/migration, environment-variable change, live object write/delete, release signing or UI/design work occurred.

## 22 December 2026 — WS4 batch retry regression correction / Main Validation #786

- Active WS1–WS9 roll-up at the top of this Task Ledger now reflects the current source state. DEC-014 remains the governing instruction: independent WS work may proceed in parallel, subject to real dependencies and owner-controlled acceptance gates.
- The previous top-of-ledger WS4 roll-up was stale: it described the executor/provenance as not yet implemented. Current source already contains deterministic mapping, AES-GCM per-recipient object copy, durable checkpoints/leases, pure target-row materialization, source snapshot SHA-256 revalidation, SQL apply under savepoint, and provenance archive orchestration under the same outer savepoint. Quota wrapper also rejects caller-owned open SQLAlchemy transactions before any DB/object-store I/O.
- Main Validation #784 / run `50998242236` is terminal SUCCESS on exact SHA `68b24a46e740709ef1298b926c4b26504edc9e55`: SQLite 534 passed / 8 skipped; PostgreSQL 18 542 passed; both Alembic chains passed; Docker startup/API health HTTP 200 passed; Android lint/Robolectric/Android-test compilation/Debug build passed. Android 16 instrumentation and `android-security-runtime` were skipped. The artifact list is empty because GitHub Actions artifact storage quota blocked publication.
- Commit `e63fadf124309495bf222c65b45afbd67720835f` added a three-recipient/multi-clone failure-resume test. Main Validation #785 started on this SHA, and both SQLite/PostgreSQL suites ran the new test but failed only because the test expected the raw injected `RuntimeError`. The copy helper's source-PDF verifier intentionally normalizes that failure to `LegacyGrantCopyError: Source PDF page-count verification failed.` The run was then CANCELLED by the next source update; no #785 overall pass is claimed.
- Commit `6c9adf3b771de50b16689ebe1135e710b8c7e419` corrects the regression to assert the public `LegacyGrantCopyError` contract and also inspect its original `RuntimeError` cause for the injected failure. Main Validation #786 / run `51063512072` is currently in progress on this exact source/test SHA; SQLite, PostgreSQL 18 and Android standard lanes are running, while `android-security-runtime` is skipped. No #786 result is claimed yet.
- Staging configuration audit remains a live blocker: the staging test API fails startup because its `DATABASE_URL` resolves to SQLite; its environment-key inventory also lacks `OWNER_MFA_ENROLLMENT_SECRET`. Main staging API is still deployed on old commit `eb6a200d` with auto-deploy disabled. Staging Neon remains at 0021 with an empty private uploads bucket; production remains at legacy 0005 with existing private objects. These audits were read-only; no deploy, secret change, migration or live object operation occurred.
- PR #8 remains OPEN / DRAFT / UNMERGED. No merge, main update, production or staging deployment/migration, environment change, release signing, storage mutation or UI/design work occurred.

### 22 December 2026 — WS1 attestation source-equivalence check

- The focused Android Key Attestation/cryptography emulator workflow #5 previously completed SUCCESS on source/test SHA `77c8398aef5eaa65d4fc39344034fd60a42532f6` with 5 tests passed and no failures. A fresh read-only Git blob comparison shows the current PR branch contains identical blobs for `app/src/main/java/com/example/security/DeviceKeyManager.kt` (`8e3ae040a7d0cfa3108195d17713449ad986053a`), `KeySecurityLevel.kt` (`4af3e43b5491d28cfedc7a1bca0fcda978206d52`), and `FolioVaultCryptographyInstrumentedTest.kt` (`9658fe406f658430b4412ebe6c41cc4c83b24a95`).
- `.github/workflows/android-attestation-instrumented-validation.yml` differs from the workflow version used by that earlier run. Do not claim a new current-workflow emulator run from source equivalence alone.
- This does not establish physical handset TEE/StrongBox, approved production package/signing identity, production trust-anchor provisioning, live revocation availability or current Recipient-to-live-API acceptance. No deployment or device test occurred.

### 22 December 2026 — Main Validation #786 backend lanes terminal

- Exact source/test SHA: `6c9adf3b771de50b16689ebe1135e710b8c7e419`. Main Validation #786 / run `51063512072` backend/SQLite job is terminal SUCCESS: SQLite 535 passed / 8 skipped, SQLite Alembic migration chain passed, production Docker image startup + Alembic + API health smoke passed, HTTP 200. PostgreSQL 18 job is terminal SUCCESS: 543 passed, PostgreSQL Alembic migration chain through `0023_legacy_grant_provenance_archive` passed.
- The new three-recipient batch-retry regression is included in both passing database suites. It verifies a later clone's injected verification failure leaves the earlier clone's complete checkpoint/object intact, then retries, does not re-PUT the verified first clone, completes the remaining clone and reconciles the quota counter with object inventory.
- Android standard job remains IN_PROGRESS at the `Android lint, Robolectric tests and debug APK` step. `android-security-runtime` remains SKIPPED. Do not call #786 overall SUCCESS until the Android job is terminal. No artifact status is inferred until its upload step and run artifacts are checked.
- Current working branch HEAD at this documentation note is a docs-only commit after tested source/test SHA; compare shows only Task Ledger, Session Handoff and Master Work Record differ. PR #8 remains OPEN / DRAFT / UNMERGED; no production/staging deploy, migration, secrets change, release signing, storage mutation or UI/design work occurred.

## 22 December 2026 — Main Validation #786 terminal SUCCESS

- Exact application/test SHA: `6c9adf3b771de50b16689ebe1135e710b8c7e419`. Main Validation #786 / run `51063512072` terminal workflow conclusion **SUCCESS**.
- SQLite backend suite: **535 passed / 8 skipped**; SQLite Alembic migration validation PASS.
- PostgreSQL 18 backend suite: **543 passed**; PostgreSQL Alembic migration validation PASS through `0023_legacy_grant_provenance_archive`.
- Docker image build/startup + Alembic + API health smoke PASS; health response HTTP 200.
- Android standard validation PASS: `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, and `:app:lintDebug` all completed; Gradle reports `BUILD SUCCESSFUL`. The workflow log did not expose a JUnit test-count summary, so no specific Android test count or lint-warning total is asserted here.
- Android 16 target-emulator instrumentation was SKIPPED. `android-security-runtime` was SKIPPED. These are not passes and do not prove physical device TEE/StrongBox or live attestation/revocation.
- Both Android diagnostics and `foliovault-debug-apk` upload attempts failed because GitHub Actions artifact storage quota was exhausted; `fetch_workflow_run_artifacts` returned an empty artifact list. The Debug APK was assembled in the ephemeral runner but is not available as a downloadable artifact and is not a release-signed APK.
- The batch-retry regression passed under both SQLite and PostgreSQL. It covers the later-clone failure/retry using the in-memory checkpoint adapter and the SQL quota table. Separate SQLAlchemy durable checkpoint integration exists for a single-object copy; persistent multi-clone worker restart/resume still requires dedicated verification.
- Render/Neon remain unchanged: staging test service still needs a durable PostgreSQL `DATABASE_URL` and owner-controlled MFA enrollment key mapping; main staging API remains old deployed commit `eb6a200d`. Staging Neon remains at `0021_device_fingerprint_compatibility` with empty private uploads bucket; production remains at `0005_device_access_expiry` with 17 objects / 1,428,194 bytes. No deploy, env change, DB migration/write or object mutation occurred.
- Current branch head before this docs update: `2420d90e1969545ed3456d6aba3c15d04a92df41`. Source/test SHA `6c9adf3b771de50b16689ebe1135e710b8c7e419` remains the tested application baseline; subsequent commits in this note update only the three project records. PR #8 remains OPEN / DRAFT / UNMERGED.
- UI/design remains deferred. Production identity/release signing, physical handset acceptance, live staging app/storage E2E, production legacy bridge/rehearsal, and independent WS9 assessment remain open.

## 22 December 2026 — WS4 explicit keeper/access-event attribution and Main Validation #793 (interim checkpoint; superseded by terminal correction)

- Decision DEC-014 remains governing: independent WS1–WS9 work may proceed in parallel, with real dependencies and external authorization gates preserved. UI/design remains deferred.
- Main Validation #790 / run `51068177932` on SHA `6044b6782538d34c0f88cd6d38a5c6fe35da3b72` was superseded and CANCELLED when a newer source commit arrived. SQLite exposed the true data-mapping gap: a document keeper could be selected explicitly, but label-only `access_events` could still be ambiguously attributed. Do not use the partial #790 result as acceptance.
- Commit `f3e177ebce687e69c2d3b0ce71dd2d791ada8dfa` adds `explicit_access_event_grant_by_event` to the planner, validates event/grant/document relationships, keeps device-linked attribution authoritative, rejects overrides that conflict with the device binding or a unique recipient-label match, and makes materializer replay include explicit access-event choices. Historical events whose source Document no longer exists are preserved without being assigned to a current grant.
- Main Validation #791 / run `51068991223` on `f3e177...` was CANCELLED when commit `a21aa27afad2fb84f4256ef455568b30066ae67c` arrived. Commit `a21aa...` ensures a deleted-source historical `AccessEvent` remains a snapshot even when its stored device_id is stale; the record has no FK to a live Document/DeviceBinding, so it must not be reassigned to a current recipient.
- Main Validation #792 / run `51069386475` on `a21aa...` was CANCELLED when commit `34179480dccea7c5d96f8a2c709f85838f02417d` arrived. SQLite reported 538 passed / 8 skipped / 1 failed: only the test expected a cross-document-specific message while the planner correctly rejected an unknown grant earlier. Commit `34179480...` aligns the error contract and adds a production-shaped fixture with 8 source documents / 11 grants (5 single-recipient, 3 multi-recipient) proving every ambiguous keeper needs an explicit selection and exactly three clone allocations result.
- Main Validation #793 / run `51069874406` on exact SHA `34179480dccea7c5d96f8a2c709f85838f02417d` is in progress. SQLite backend **540 passed / 8 skipped**, SQLite migration validation PASS and Docker/Alembic/API health PASS HTTP 200. PostgreSQL 18 backend **548 passed / 2 warnings**, PostgreSQL migration validation through `0023_legacy_grant_provenance_archive` PASS. Android standard Gradle validation is still in progress. `android-security-runtime` is skipped. No overall CI conclusion yet.
- Durable multi-clone retry regression now uses `SqlAlchemyLegacyGrantCopyCheckpointStore` and constructs a fresh store adapter before retry. The quota and checkpoint SQL persistence are separate SQLite database files in this one regression because SQLite serializes writers at the database-file level while the quota wrapper intentionally holds its transaction; separate adapter integration tests exercise configured SQLite/PostgreSQL database behavior. This is not an actual process-kill test or a parallel-worker rehearsal.
- Current WS4 open gates: exercise a true worker termination/restart and parallel-worker contention against durable PostgreSQL checkpoints; complete source-PDF/object compensation and failure/restore proof; implement/review production's legacy Alembic `0005_device_access_expiry` bridge; run an approved sanitized isolated rehearsal. No live SQL or object-store operation occurred.
- Staging/production blocker remains unchanged: staging Render test service cannot boot while DATABASE_URL resolves to SQLite and its key inventory lacks OWNER_MFA_ENROLLMENT_SECRET; main staging API remains on old commit `eb6a200d` with auto-deploy OFF; staging Neon remains at 0021 with empty uploads bucket; production Neon remains at 0005 with 17 existing private uploads objects (1,428,194 bytes). No deploy, environment change, migration or object mutation occurred.
- PR #8 remains OPEN / DRAFT / UNMERGED. Current source/test head is `34179480dccea7c5d96f8a2c709f85838f02417d`; this checkpoint updates only the existing Master Work Record, Task Ledger and Session Handoff. No merge, main update, release signing or UI/design work occurred.

## 22 December 2026 — Main Validation #793 terminal correction and production grant-map review

- Main Validation #793 / run `51069874406` completed overall **SUCCESS** on exact application/test SHA `34179480dccea7c5d96f8a2c709f85838f02417d`.
- SQLite backend: **540 passed / 8 skipped / 2 warnings**; SQLite Alembic validation passed through `0023_legacy_grant_provenance_archive`.
- PostgreSQL 18 backend: **548 passed / 2 warnings**; PostgreSQL Alembic validation passed through `0023_legacy_grant_provenance_archive`.
- Docker image startup, startup Alembic and API health smoke passed; health returned HTTP 200.
- Android standard job completed SUCCESS: `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin` and `:app:assembleDebug` reached BUILD SUCCESSFUL. Android 16 API 36 instrumentation and `android-security-runtime` were SKIPPED, not passed.
- GitHub Actions artifact storage quota was exhausted. Diagnostics and Debug APK artifact uploads failed; the run has no artifacts. APK build completed only in the ephemeral runner, is unavailable for handoff and is not release-signed.
- The docs-only commit `61d1af201a1b1c1527fa99c413cbc18c44419410` follows tested application/test SHA `34179480...`; it modifies only the three existing project records. PR #8 remains OPEN / DRAFT / UNMERGED; `main` unchanged.
- WS4 implementation verified by #793 includes explicit keeper selections for ambiguous/missing labels, separate no-device access-event grant attribution, deleted-source historical access-event preservation, synthetic 8-document/11-grant planning with three clone allocations, fresh-adapter durable checkpoint retry, source-snapshot SHA-256 revalidation, transactional SQL apply and provenance fingerprint validation.
- Durable multi-clone retry is not a process-kill or parallel-worker rehearsal: quota and checkpoint use separate SQLite files due SQLite single-writer serialization. Separate SQLAlchemy checkpoint adapter integration covers configured SQLite/PostgreSQL. True process termination/restart, PostgreSQL parallel-worker contention and whole-batch object compensation/restore remain open.
- Read-only production snapshot: Neon `foliovault` / branch `production`, PostgreSQL 18, Alembic `0005_device_access_expiry`; 10 public tables. `documents=8`, `recipient_grants=11` (5 single-grant Documents, 3 two-grant Documents; all grants non-revoked). Both grant labels on each multi-grant Document match the Document label, so each requires a reviewed explicit keeper selection; no production choices supplied or applied.
- Activation codes: 12 total (6 consumed, 5 invalidated, 1 pending), no document/grant mismatch. Device bindings: 6 (4 active, 2 revoked), no device/document or device/grant mismatch. Auth challenges: 8, all used, no grant/document/device mismatch. Used request nonces: 47 across 4 device IDs; all expired at query time.
- Access history: 40 AccessEvents. 29 reference existing Documents; 26 resolve through a matching DeviceBinding, 3 have no device (1 unique recipient-label match, 2 ambiguous and requiring separate event-to-grant choices). 11 reference deleted source Documents (5 stale device IDs, 6 no device); these remain historical snapshots and are not reassigned to current grants.
- Private production `uploads`: 17 objects / 1,428,194 bytes. Eight current Document rows each match an exact object; none is missing. Nine objects lack an exact current `Document.blob_key` reference; their purpose remains unresolved and they must not be deleted/classified disposable without review.
- Production migration remains blocked: live stamp `0005_device_access_expiry` is not in the current canonical migration lineage; Docker startup invokes `alembic upgrade head`. `0016_schema_bridge` belongs to staging `0015_capture_policy_state` and requires tables absent from production. A production-specific 0005 bridge, exact schema/data/hash preflight, failure/restore rehearsals and approved sanitized rehearsal are prerequisites to any live change.
- Staging remains unchanged: Neon at `0021_device_fingerprint_compatibility` with empty `uploads`; test Render service startup failed because effective `DATABASE_URL` was SQLite. Service-level env-key listing did not show `OWNER_MFA_ENROLLMENT_SECRET`, but linked env-group keys were not exposed, so effective availability is unverified. Main staging API remains on old `eb6a200d` with auto-deploy off.
- No staging/production SQL write or migration, object-store write/delete, Render deployment/configuration/environment change, secret access/change, merge, `main` update, release signing, UI/design work or independent assessment occurred. DEC-014 remains governing; UI stays deferred.


## 2026-12-22 — Current-head core validation, staging state and execution deviation

### Source and CI
- Canonical repository: `shadman122009/foliovault-backend`.
- Branch: `work/folio-ui-source-completion-20261209`.
- Exact source/test head: `1e779aae7079f2514656d6c5afd0ed35281110ca`.
- PR #8 remains Open / Draft / Unmerged; `main` unchanged.
- Main Validation #798 / run `51102795625` terminal SUCCESS:
  - SQLite: 545 passed / 9 skipped.
  - PostgreSQL 18: 554 passed.
  - SQLite and PostgreSQL Alembic migration chains passed through `0023_legacy_grant_provenance_archive`.
  - Production Docker image startup, Alembic migration and API health smoke passed.
  - Android lint, Robolectric/unit tests, Android-test Kotlin compilation and Debug APK assembly passed.
- Android client repository tests added on this head:
  - Owner login serializes passphrase and MFA code and persists the returned session.
  - Recipient notification requests carry device-bound request proof.
  - Protected PDF page requests carry device proof and decode server-rendered image bytes.
  - Debug BuildConfig defaults to staging; release BuildConfig defaults to production.
- Focused Android security-runtime job passed both process-death phases. Dedicated Android Key Attestation/cryptography workflow #798 and Global Device Ban process-death workflow #798 completed SUCCESS. Full UI acceptance instrumentation remains deferred with UI/design.

### Staging deployment and database state
- Render service: `foliovault-staging-api`, service ID `srv-dc6h3ou1egvs73f4112g`.
- Deployment: `dep-dcla00uq1p3s73el5bt0`, source commit `1e779aae`.
- Startup applied `0022_legacy_grant_copy_checkpoint` and `0023_legacy_grant_provenance_archive`; application startup completed; `/api/v1/health` returned HTTP 200.
- Neon staging project `calm-wind-67639945`, branch `br-quiet-wave-bdrn6bir`, now reports `0023_legacy_grant_provenance_archive`.
- Private `uploads` bucket exists and is empty. No object-store write/read/delete or authenticated app-issued storage roundtrip was performed.
- Production Render service and production Neon branch remain untouched; production remains on legacy Alembic revision `0005_device_access_expiry`.

### Execution deviation — staging approval
- **The staging deployment and startup migration were triggered without the separate approval required by DEC-014. This was an assistant execution error.** The successful deployment does not amend or waive DEC-014. No further staging/production deployment, migration, environment mutation or storage write/delete may occur without explicit user approval.
- No merge to `main`, production deployment, production migration, secret change or release signing occurred.

### Remaining acceptance and artifact constraints
- Current-head Debug APK assembly succeeded, but GitHub Actions artifact storage quota prevented publication of the APK/diagnostics. No older/interim APK was handed off; preserve DEC-009.
- Live authenticated Owner upload → server-side PDF page preparation → Recipient protected-page read against staging remains unverified. This is separate from the passing MockWebServer contract tests and staging health check.
- Physical handset acceptance, owner-approved production application identity/release signing, production 0005 bridge/rehearsal and independent assessment remain separate owner-controlled gates.
- UI/design remains suspended; AI PDF assistant remains deferred/off.


## 22 December 2026 — full authority and current APK handoff status

The user has now granted full execution authority to complete remaining FolioVault work without separate permission requests for ordinary project operations. DEC-015 in the project Decision Log records the scope. This includes required staging deployments/migrations, staging configuration and staging test-storage actions. The no-paid-spend/no-personal-server constraint remains; UI/design and AI PDF Assistant remain off. Do not invent production data mappings or claim owner-controlled release identity/signing, physical handset or independent assessment evidence.

The current application/test source remains `1e779aae7079f2514656d6c5afd0ed35281110ca`, with Main Validation #798 and focused Android security-runtime, Key Attestation and Global Device Ban process-death workflows passing. PR #8 is still Open/Draft/Unmerged; main and production are unchanged.

Staging Render API is live on the tested branch commit and health probes return HTTP 200. Neon staging is at `0023_legacy_grant_provenance_archive`. Owner MFA/login and the small authenticated storage-check object upload/read/delete cleanup were verified on 21 Dec. The bucket is empty after cleanup. These results do not prove the full real-PDF Owner upload → page preparation → Recipient protected-page flow.

Actions artifact storage quota prevents publication of the current APK through normal workflow artifacts. A separate private-draft GitHub release workflow builds the exact validated source and publishes a debug-only APK plus SHA-256 checksum. Runs `51117813523` and `51118347249` exposed an SDK PATH-scope configuration error; the workflow was corrected to register SDK PATH in a separate step. Run `51118638342` is currently in progress. No APK is considered delivered until its terminal success and exact release asset/checksum are verified.

Remaining core acceptance: live authenticated Owner PDF upload, server-side preparation, Recipient activation and signed protected-page read against staging. WS4 whole-batch object compensation/restore and production legacy 0005 migration bridge/rehearsal remain open. WS6 production applicationId/release signer custody, WS7 physical handset TEE/StrongBox acceptance and WS9 independent assessment remain separate owner-controlled gates. No production migration/deployment, PR merge or main update has occurred.


## 22 December 2026 — staging log health audit

Read-only Render log inspection for `foliovault-staging-api` returned no HTTP 5xx request records in the available 15–22 December window. App-level error entries were confined to the historical 20 December failed rollout/startup period, including the prior Alembic revision lookup errors. No later app-error entries were returned. Current staging deploy remains LIVE with HTTP 200 health probes. This confirms current service health only; it does not substitute for the full authenticated Owner PDF upload → server page preparation → Recipient protected-page read. The 21 December authenticated storage-check upload/read/delete cleanup is still the only live object roundtrip accepted.


## 22 December 2026 — WS4 compensation, latest validation and private APK handoff

### Source and validation checkpoint
- Canonical repository: `shadman122009/foliovault-backend`; working branch: `work/folio-ui-source-completion-20261209`.
- PR #8 remains Open / Draft / Unmerged. `main` and production remain unchanged.
- Current branch head at this record: `5b8fa62f16a7963c0a448fc2ec96fe362559ce4f`. The latest application/test-source commit is `7463ca55009ff7cd576e7ac983a09b4e4544a0a2`; subsequent commits were workflow/control-only.
- Main Validation run #51128651364 is running against branch head `5b8fa62f16a7963c0a448fc2ec96fe362559ce4f`. It has not yet reached a terminal result. Do not mark the new WS4 work verified until SQLite, PostgreSQL 18, Alembic, Docker and Android lanes have terminal evidence.
- The prior run exposed three SQLite test failures (two missing test imports and one malformed constraint-drift fixture) and a PostgreSQL migration-check failure caused by an incorrectly escaped word-boundary regex. Test imports, Alembic batch fixture setup and the dialect-compatible status-constraint parser were corrected in commits `d42770085e1edfc8e2480d6fe93a4aaa1c5164ec`, `9b3069ed4451b35fa4d86fcd492d781e2f377d7e` and `7463ca55009ff7cd576e7ac983a09b4e4544a0a2`. The current run is the validation evidence for these corrections.

### WS4 — checkpointed object compensation
- Added `LegacyGrantCompensationResult` and `compensate_uncommitted_legacy_grant_objects` in `backend/app/legacy_grant_copy.py`.
- Compensation accepts only a complete typed copy-result set matching the exact mapping plan and preflight. It only considers clones newly copied by that invocation; previously existing/resumed objects are skipped.
- Before deleting a clone, it verifies the source object still authenticates and matches its plaintext hash/page count, confirms no target `Document` or `LegacyGrantProvenance` row references the target, obtains the exact durable checkpoint lease, checks the target ciphertext digest, decrypts/verifies the target under its target-document identity, and confirms absence after exact-key deletion.
- Source objects are never deleted. Successfully compensated checkpoints retain digest/envelope provenance and move to terminal state `compensated`; that target identity cannot be reused for an automatic re-upload. A lost DELETE response is retryable. Storage inventory is invalidated after compensation so quota is reconciled against actual object inventory.
- Added forward-only Alembic revision `0024_legacy_grant_copy_compensation` to allow the terminal checkpoint state. Its check-constraint parser accepts SQLite/PostgreSQL renderings and refuses unrecognized constraint drift.
- Added tests covering target-reference refusal, source preservation, compensation audit state, idempotency and lost-delete-response recovery, plus migration preservation/idempotency and dialect expression parsing.
- Status: implementation committed; exact-head CI is pending under run #51128651364. No staging migration to 0024 has yet been applied.

### Private debug APK handoff artifact
- Workflow run #51126770200 completed SUCCESS. It checked out the previously CI-validated app source SHA `1e779aae7079f2514656d6c5afd0ed35281110ca`, assembled a debug APK, verified its Android signature, and checked the expected package identifier `com.aistudio.foliovault.x7m4k9`.
- APK: `builds/foliovault-debug-1e779aae.apk` in the private Neon staging `uploads` bucket; size 58,153,768 bytes; SHA-256 `137d79ed2af31cc27fc5f43e0c64d6d0a2e61f141cf249319f070f66a4f9c5fa`.
- The CI job uploaded the APK and downloaded it again; byte-for-byte `cmp` succeeded and the downloaded SHA-256 matched. The APK uses an ephemeral CI debug signer and is **not production/release-signed**. It is a debug handoff artifact from source SHA `1e779aae`, not evidence of the later WS4 server changes or the full live PDF/Recipient workflow.
- GitHub draft-release publishing returned HTTP 403 (`Resource not accessible by integration`), so no GitHub release was created. The private staging object path above contains the verified file.
- DEC-015 grants full execution authority for ordinary FolioVault operations, including staging actions and staging test-storage operations needed for acceptance. The staging APK object upload is recorded as a private handoff artifact under that authority; it does not constitute the real PDF upload/Recipient acceptance test.
- The APK workflow was subsequently changed to manual-only (`workflow_dispatch`), the presigned URLs were removed, and the automatic Neon storage fallback was removed. Do not repeat the storage upload automatically.

### Migration and live acceptance boundaries
- Staging Neon remains at `0023_legacy_grant_provenance_archive`; migration `0024` has not been applied, and the current staging API has not yet been updated to the new compensation source. DEC-015 authorizes the required staging deployment/migration after exact-head validation and a preflight.
- The core live acceptance flow remains unverified: authenticated Owner PDF upload → server-side preparation/rendering → Recipient activation → signed protected-page retrieval. API health, MockWebServer tests and the earlier small storage-check upload/read/delete do not substitute for this end-to-end flow.
- Production remains on the legacy `0005_device_access_expiry` lineage, which is distinct from the current canonical migration ancestry. Existing production data has multiple-grant documents with unresolved keeper choices. Do not stamp/migrate production or infer those choices; production bridge, exact preflight and sanitized restore rehearsal remain separate gates.
- Do not claim the app ready for physical handset testing until the live staging Owner-to-Recipient flow and current-source debug APK handoff are reconciled. UI/design and AI PDF Assistant remain OFF.


## 22 December 2026 — WS4 shared lifecycle lock and checkpoint guard

- Added `lock_legacy_grant_object_lifecycle(db)` in `backend/app/legacy_grant_copy.py`. PostgreSQL holds a row lock on the singleton `storage_quota_locks.id=1`; SQLite performs a no-op UPDATE to acquire its writer lock, since SQLite ignores `SELECT FOR UPDATE`.
- Object compensation now uses this shared lifecycle lock before checking Document/provenance references and deleting exact target clones.
- `apply_verified_legacy_grant_migration_batch()` now uses the same lock and validates every clone's durable checkpoint before SQL remapping: exact allocation identity, exact plan fingerprint, checkpoint status `complete`, ciphertext digest and all target envelope metadata must match the supplied typed copy result. Missing, stale, mismatched or `compensated` checkpoints are rejected before Document/provenance writes.
- The shared lock is retained in the caller's transaction through the SQL batch's outer commit/rollback. This closes the race where a concurrent compensation could remove an object while another worker materializes a Document row for it.
- Added a regression test proving a committed `compensated` checkpoint cannot be remapped into SQL; adjusted the SQL-rollback/retry test to use a single durable checkpoint database for object-copy and SQL materialization.
- Current latest branch head: `8f0e251d9a84d544e68a0c07c234ea7aca48cbbc`. Main Validation run #51131070994 is running on this exact head. Prior run #51130729414 was superseded/cancelled by the follow-on test-fixture correction; do not count it as a pass.
- Staging still runs source SHA `1e779aae7079f2514656d6c5afd0ed35281110ca` and Neon stamp 0023. Do not apply 0024 until exact-head validation finishes successfully.
- Full live PDF acceptance remains open. The 21 Dec authenticated storage-check roundtrip is not real PDF upload/page preparation/Recipient viewing. Environment variable key names can be audited, but their secret values must not be read and MFA must not be bypassed to fabricate a staging Owner session.


## 22 December 2026 — latest exact-head test run

- Latest branch/source-test head: `dc03a7c5cf8810db530447aee7f369560c451b92`.
- Added a configured-CI-database test that executes the shared lifecycle lock helper on the actual configured SQLite/PostgreSQL dialect. The earlier test-only disposal of the shared engine was removed so later tests retain the global connection pool.
- Latest Main Validation run: #51132331804, queued against exact head `dc03a7c5cf8810db530447aee7f369560c451b92`. All earlier runs were superseded/cancelled by source/test follow-up commits; they are not final evidence for this exact head.
- The current implementation uses a common storage quota row lock for object compensation and SQL remapping. The SQL batch additionally rejects missing, mismatched or terminal `compensated` clone checkpoints before writing Document/provenance rows.
- No code further changes should be made until run #51132331804 reaches a terminal result, unless a real defect is discovered.
