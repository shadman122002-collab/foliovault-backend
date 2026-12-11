# FolioVault — Resume Checkpoint

**Date:** 11 December 2026  
**Canonical repository:** `shadman122007/foliovault-backend`  
**Working branch:** `work/folio-ui-source-completion-20261209`  
**Last inspected PR head before this checkpoint refresh:** `e1186dad3a60710e82782cc7b93b952386f6f08f`  
**PR:** #8, open, draft, unmerged. Base `main` at `0a725c339863fe0894871da14d546380b64aba87`.

## Governing user clarification

- Glass is the application-wide **Mother Theme** / visual language.
- Each page may have its own complementary atmosphere/accent theme while retaining the Glass material language and common design grammar.
- FAV is a separate nature-scene treatment, not the Milky Opalescent Vault: the photograph remains partly visible; a localized deep colour gradient gradually becomes lighter and more transparent until it merges into the natural scene.
- Milky Opalescent Vault (outer pearl shell), Blue System Core (inner technical core), and FAV nature-gradient treatment remain separate identities.
- Light Mode only. No blanket glass over dense content; PDF page pixels remain matte.
- User asked for every reference image to be individually opened and applied as design inspiration. All 29 JPEG entries in `refimg.zip` were individually opened. The analysis/mapping is in `docs/ui-research/FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md`.

## Source changes in this resumed pass

- Recorded Mother Glass / FAV / per-page theme distinctions in `docs/ui-research/FOLIOVAULT_ZERO_REUSE_UI_DESIGN_BLUEPRINT_2026-12-10.md`.
- Added a 29-image observation-to-screen mapping document.
- Added route-specific page atmosphere palettes; placed the page gradient above the natural photo so the intended fade blends into the scenery; raised Recipient nature-scene visibility; excluded PDF preparation/retry and protected-reader states from scenic imagery.
- Kept the full-screen procedural digital vault visible at a distance during server URL setup; added restrained forensic-compute/server-rack bays inspired by the supplied lab/server references while preserving the pearl shell and blue core.
- Added Owner profile session/credential metadata, Recipient grant details and confirmed local-only unlink, and additional-grant cancellation.
- Added physical vertical separating-hinge bounds/orientation and a book-posture navigation composition with compact fallback.
- Added tablet split-pane Owner conversation list/thread and Recipient grant list/conversation.
- Reserved a lamp header region and clipped the lamp illumination above the protected PDF page images, so the page pixels are not tinted by the lamp.
- No backend performance modifications were made in this pass; the project charter sequences server work after UI completion.

## Verification and safety boundary

- No Gradle sync/build, lint, unit/UI/instrumentation test, CI, APK build, emulator rendering, screenshot, TalkBack, GPU profiling, deployment or physical-device test was run. This preserves the user's testing freeze.
- Source edits have been read back from GitHub, but Kotlin/Compose compilation and runtime correctness are **not established**.
- PR #8 remains draft and unmerged; no production deployment occurred.
- Preserve security/API/ViewModel behavior. Recreate separated security/workflow tests only after the UI milestone and before verification is reopened.
- Continue UI implementation and source review. Do not start the backend performance workstream until the UI-first gate is complete, then investigate PDF preparation latency, per-page worker startup, database/storage I/O, polling load and all API/404 paths with evidence.
- Remaining acceptance work includes visual calibration, complete page/state coverage, large-font/short-height review, 48dp touch targets, contrast and TalkBack semantics, horizontal tabletop fold posture, runtime performance, and later device validation.


## 11 December 2026 — resumed source audit and targeted corrections

- Re-opened the visible 530-line user master specification in the Library and confirmed it ends with the literal `Context window full` truncation notice. Only visible requirements are treated as authoritative; missing Lamp/design requirements are not invented.
- Re-read the 8 December seven-gate completion record and the 5 December foldables/materials/accessibility research addendum. The UI-first testing freeze remains in force.
- Confirmed the current PR #8 head before edits, then continued on the existing isolated branch. PR #8 remains open, draft and unmerged; `main` remains unchanged.
- Added the horizontal/tabletop separating-fold layout to `FolioVaultRoot.kt`: task content stays in the upper display and navigation in the lower display, with a reverse-geometry fallback when the available segment proportions require it. This is not yet compiled or rendered.
- Removed the Reader's Previous/Next controls to preserve the continuous vertical reading model. Added a direct Reset control beside the zoom slider.
- Added polite live-region announcements for Reader page position, loading and error states, plus a spoken zoom-level value.
- Corrected `MainActivity.kt` secure-window coverage so a non-empty Owner sign-in passphrase also activates `FLAG_SECURE`.
- Added `docs/ui-research/FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md`, which maps visible requirements to the current `com.example.foliovault` source path and records source discrepancies and remaining UI-first work.
- The initial audit found that Owner batch-upload methods were not wired to the new UI; this discrepancy was resolved in the later multi-PDF continuation below. The old 9 December coverage matrix points to deleted `ui/experience/` paths and is superseded by the new audit.
- Latest source files read back after edits: `FolioVaultRoot.kt` blob `00bd60b74c11d59ace9d1478b93f8f3431068cf2`; `FolioProtectedReader.kt` blob `d71c0e4cd1c711517e4826b2a333f2d398bcfdf8`; `MainActivity.kt` blob `6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67`.
- Latest checkpoint commit before this refresh: `95c279421f78afa6acc748c4876896081abe236f`. PR #8 remains draft/unmerged.
- No Gradle sync/build, compilation, lint, tests, CI, APK, emulator screenshot, TalkBack, GPU profiling, deployment or migration was run. The testing freeze remains active. No backend performance or API/404 audit was started.
- Continue the screen/state/action traceability audit, close UI-source gaps, complete adaptive/accessibility source review, then perform visual calibration. Only after the full UI-first gate may verification begin; server performance and API/404 work remain later.


## 11 December 2026 — Owner multi-PDF upload continuation

- Wired the Owner document library to `ActivityResultContracts.OpenMultipleDocuments()` and the existing `OwnerPdfUploadSource` / `OwnerViewModel.uploadPdfBatch` path.
- Each selected PDF is independently uploaded in sequence to the single Recipient selected in the form. The picker checks MIME/name and the 20 MiB per-file limit; unknown provider sizes are measured with a bounded stream pass before upload. The ViewModel reads one file at a time and clears its temporary byte array in its existing cleanup path.
- Added completed-file progress, failed-file identification, source-reselection after failure and clear-upload-summary controls. On failure the ViewModel discards URI-backed source closures; the Owner must select the failed PDF again, while previously completed PDFs remain uploaded. No cancel button was added because the current upload operation has no cancellation contract.
- Updated the current source traceability audit and appended the superseding status clarification to PR #8's description. The PR remains open/draft/unmerged.
- Latest source root blob: `efaccb87cc213bbcb8bf872cae94e5ee3f79de5b`. Latest inspected branch/PR head before this refresh: `95c279421f78afa6acc748c4876896081abe236f`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run. Testing freeze remains active.


## 11 December 2026 — Owner profile and security accessibility continuation

- Added polite live-region semantics to Owner profile save/error feedback and Owner security status/error feedback.
- Added explicit spoken labels and percentage state descriptions to the Owner portrait zoom and horizontal/vertical crop sliders.
- Raised the Owner profile Security navigation row to a 48 dp minimum touch height.
- Confirmed the Owner profile shows the server-returned credential version and session expiry separately from the local-only portrait, and explicitly states that the portrait does not alter authentication identity.
- Material source review: the 3D vault uses reflective/metallic Filament parameters. The former `GlassPanel` is now an opaque G3 `StableSurface` with restrained border/shadow; `GlassNavigationSurface` remains bounded translucent G1 navigation. Neither is true verified backdrop blur/refraction, and no procedural water-droplet overlay is present. Realistic refraction, droplet highlights and visual fidelity remain open calibration work.
- Latest inspected Owner profile blob: `79fe98b60f390c54e5000eeff75d8bf2ce3ad79d`; Owner security blob: `0050804ad605bc8562aeea83464720f2df31d3ea`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run.


## 11 December 2026 — non-blocking multi-PDF selection and read path

- Moved Owner library PDF provider metadata queries and unknown-size bounded file-size measurement to `Dispatchers.IO`; the picker coroutine rethrows cancellation instead of swallowing it.
- Moved `OwnerPdfUploadSource.readBytes()` to `Dispatchers.IO` inside `OwnerViewModel`, preventing per-file PDF reads from blocking the main thread. Files remain sequential and each temporary byte array is cleared in the ViewModel cleanup path.
- This is Android client-side I/O handling. The deferred backend PDF preparation throughput, worker startup, storage/database latency and API/404 audit have not started.
- Latest inspected source blobs: Root `c2ee9302c6a2960da7bd28344f0a537dbec02bb1`; OwnerViewModel `bbf5fab8ba82f3eebdf40469b00025e93418c7d2`.
- No build, lint, tests, CI, APK, emulator screenshot, TalkBack, deployment or migration was run.


## 11 December 2026 — shared status and keyboard inset continuation

- Added polite live-region semantics to the shared Owner/Recipient `InlineNotice` component so common error and status messages are exposed to accessibility services.
- Added top-level `imePadding()` to the workspace container to keep forms and message composition above the on-screen keyboard. This is source-level only; keyboard resizing, focus and scroll behavior have not been tested.
- Latest inspected Root blob: `ed439e16f1aea6f209d0e37f86135ad8152df68c`; latest inspected OwnerViewModel blob: `bbf5fab8ba82f3eebdf40469b00025e93418c7d2`.
- No build, lint, tests, CI, APK, emulator, TalkBack, deployment or migration was run. The testing freeze remains active.


## 11 December 2026 — screen-state and destination-refresh continuation

- Owner Overview avoids displaying document/grant counts as zero before document loading completes; recent documents now distinguish loading, error and genuinely empty states.
- Owner Library distinguishes document and folder loading/empty/error states. Owner Activity and Owner Messages refresh their server data on destination entry; loading inbox/renewal states are no longer misrepresented as empty.
- Recipient Notifications refresh automatically on destination entry and show loading/empty/error states. Recipient chat shows a loading state while a conversation timeline is being fetched.
- Shared loading indicators now have accessible descriptions; shared empty-state titles are accessibility headings; shared inline notices use polite live regions.
- Latest inspected Root blob: `2587837506ab55faa53fe08ad6a7b3ca04fb4b6e`; latest PR head before this checkpoint update: `ae5666ef79cda34d8a40f84b6275ffd356bf2d98`.
- No build, lint, tests, CI, APK, emulator screenshot, TalkBack, deployment or migration was run. Testing freeze remains active.


## 11 December 2026 — Owner destination data refresh continuation

- Owner workspace now fetches activity on Overview/Activity entry, folders on Overview/Library entry, storage inventory on Overview, and the chat inbox plus open moderation reports on Messages entry.
- Recipient notifications auto-refresh on Notifications entry; Recipient chat distinguishes timeline loading from the initial request composer.
- Latest inspected Root blob: `8fd09111f9c915f713be16cbb576d987004ef7e3`; latest PR head before this checkpoint update: `300e633d912340ce92847199f9a4b360e2bbb99b`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run. Testing freeze remains active.


## 11 December 2026 — fold posture collector correction

- Found that `rememberFolioWindowPosture()` directly cast `LocalContext.current` to `Activity`. A Compose `ContextWrapper` could cause the collector not to obtain an Activity, leaving fold-aware layouts inactive.
- Added `ContextWrapper` unwrapping before collecting Android WindowManager folding features. This does not replace later hinge rendering/runtime validation.
- Latest `FolioWindowPosture.kt` blob: `5a2236235499649731ed2d58f406ba19056349d9`; latest PR head before this checkpoint update: `5a2236235499649731ed2d58f406ba19056349d9`.
- No build, lint, tests, CI, APK, emulator fold simulation, TalkBack, deployment or migration was run.


## 11 December 2026 — workspace-relative fold geometry correction

- Corrected fold layout geometry: Android `FoldingFeature.bounds` are window-relative, but adaptive navigation is positioned below the Owner/Recipient header and safe-area padding. `AdaptiveWorkspaceNavigation` now subtracts its `positionInWindow()` offset before calculating hinge-local pane sizes.
- Reduced horizontal/tabletop navigation padding to keep its 48 dp targets inside short hinge-separated panes. This is source-only; no hinge rendering or hit-region verification has been performed.
- Latest Root blob: `9a3fb17d0fc6522cec76f0d21397faed702b33e1`; posture collector blob: `cd5891484a14af58c9ae06635c58a83af64846ae`; latest PR head before this checkpoint update: `e4b6ad9d674bd4531b6350ae3062bc8747d53556`.
- No build, lint, tests, CI, APK, foldable emulator, screenshot, TalkBack, deployment or migration was run.


## 11 December 2026 — tablet messaging, dashboard and upload safety refinements

- Owner and Recipient messaging split panes now activate at 700 dp of available content width after the navigation rail. The medium 132 dp rail remains in use through 960 dp workspace width; the 220 dp full rail is reserved for wider windows.
- Removed the redundant Service connection/health card from Owner Overview, retaining Owner document/grant/folder/renewal metrics, storage footprint and recent documents.
- Added selected-state semantics to adaptive navigation destinations and accessible names/state descriptions to Owner document-access switches.
- The Owner multi-PDF source now reads exactly the validated declared size (bounded to 20 MiB per PDF), rejects changed/oversized content and zeroes its buffer on read failure. Metadata inspection and actual reads remain on IO dispatchers.
- Latest Root blob: `6ef4674536cd1824049d7f4d8a31c68bcd291268`; latest PR head before this checkpoint update: `1f89418bc7bc4066e2a25c03a074a7142acda687`.
- No build, lint, tests, CI, APK, emulator, screenshot, TalkBack, deployment or migration was run.


## 11 December 2026 — enforce source reselection after upload failure

- The first batch-upload UI pass retained a failed file's URI-backed reader closure for retry, contradicting the source security invariant that the Owner must reselect the source PDF after an error.
- Corrected `OwnerViewModel`: on API or read failure it now clears the pending batch list and all URI-backed source closures immediately, retaining only failed filename/count/status. It no longer exposes the failed-index retry action.
- Owner UI now asks for exactly one PDF again after a failure and checks the selected display name against the failed filename. Recipient/note/folder form metadata remains available; earlier successful PDFs stay uploaded and are not repeated.
- No source URI or PDF byte array is retained for retry. Each upload byte array remains cleared in the ViewModel's `finally` block.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run.


## 11 December 2026 — Recipient folder grouping and material hierarchy

- Recipient Library now groups its persisted local grants by the actual returned `folderName`, with a Personal vault group for unfiled documents, accessible folder headings and real per-folder document counts. No Recipient folder API was invented.
- The current working branch includes Owner folder API/repository/backend route/migration source; this differs from the 5 December specification's then-correct “folder CRUD unverified” note. Production migration/deployment and endpoint/404 availability remain unverified and are deferred.
- Renamed the Root's generic `GlassPanel` helper to opaque G3 `StableSurface` (solid theme surface, restrained outline, 18 dp radius, 4 dp shadow). Signature translucency is limited to `GlassNavigationSurface`; the protected PDF canvas remains matte.
- Removed the redundant Owner Overview Service connection panel; retained document/grant/folder/renewal metrics, storage footprint and recent documents.
- Messaging split panes now use 700 dp available content width; the 132 dp medium navigation rail remains until 960 dp workspace width, then expands to 220 dp.
- Owner upload failure handling now clears all URI-backed source closures; the Owner must reselect exactly the failed PDF (matching display filename). Previously successful PDFs remain uploaded; no source URI or PDF byte array is retained for retry.
- Latest Root blob: `3c5d8893677ab3ea7f481683b4030aba3887911d`; OwnerViewModel blob: `a01e67851d8d3bd9150231225763bf5078d8c53e`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run.


## 11 December 2026 — current photo routes and license record

- Reconciled the current Compose photo routing and updated `docs/ui-references/NATURAL_PHOTO_ASSET_MANIFEST.md`. Welcome Banff uses 0.40 alpha; Owner sign-in and Recipient activation misty forest use 0.46; Owner Overview/Library rainforest uses 0.40; Recipient Library rainforest uses 0.42. Other routes and protected Reader use native gradients/no photo.
- Current photo delivery code is `FolioNaturalAtmosphere.kt`: bounded HTTPS, redirects disabled, 12 MiB encoded cap, 1600 px max decoded edge, RGB_565, RAM-only and native fallback.
- Checked the official Unsplash License. Standard license permits free commercial/non-commercial use without mandatory attribution, but separate rights may still be needed for recognizable people, trademarks/logos and other protected works. The app keeps the creator credit line. Image-by-image third-party rights and final crops remain to be checked before release.
- Latest Root blob: `25141c056d8b86b9774048e5522786a57c57519d`; asset manifest blob: `7386b24eae79d3eed2b85d47cdac35e6e2e6c067`; latest PR head before this checkpoint update: `0e231cb12bd2073aab95deee695aefd00fce263d`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run. Testing freeze remains active.


## 11 December 2026 — continued UI source completion

- Standard expanded navigation rail now changes from the 132 dp compact rail to the 220 dp labeled rail at 840 dp workspace width.
- Selected-state semantics are applied to all five adaptive navigation variants (book, tabletop, horizontal-fold fallback, compact bottom navigation and standard rail).
- Welcome vault camera approach now honors Android's disabled-animations setting and skips the camera transition when system animation is off.
- Owner portrait decoding clears the temporary compressed image byte buffer in a finally block after decode.
- Latest source audit: `docs/ui-research/FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md`.
- Latest source blobs observed: Root `3a5091d93218d215802b5668a0007dfce37d7bce`; OwnerProfileScreen `70a0fade98da9e7a1f6ef4d3e635a807f7690719`.
- Latest PR head after audit update: `3855abdc1309bee241810e4e88ab7e6041c57e64`; PR #8 remains open, draft and unmerged. GitHub currently reports mergeable=false; do not merge.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run. Verification remains held pending explicit completion of the UI source milestone and the user's staged approval workflow.


## 11 December 2026 — navigation glass calibration

- Added a restrained diagonal pearlescent sheen and soft pink/lavender reflection to the bounded navigation glass surface, behind its content. Dense content panels remain opaque for readability.
- This is a source-level gradient/reflection treatment only. It is not real backdrop blur, optical refraction or water-droplet geometry. Do not treat those reference details as completed.
- Latest audit records this distinction; no render/screenshot comparison has been run.


## 11 December 2026 — persistent workflow and user-source vault continuation

### Live repository state at checkpoint update
- Canonical repository: `shadman122007/foliovault-backend`.
- Working branch: `work/folio-ui-source-completion-20261209`.
- PR #8: open, draft, unmerged; base `main` at `0a725c339863fe0894871da14d546380b64aba87`. GitHub reports mergeable=false; do not merge.
- Branch HEAD immediately before this checkpoint update: `040bbc59461cf427cf8a638dc10297b294685af7`.
- This session's source commit: `4eb716a100f3c4d8268344499ded4e3091817b05` (hinged 3D vault and dynamic warm light).
- Durable records added/updated in this session:
  - `docs/engineering/FOLIOVAULT_EXECUTION_PROTOCOL.md` — commit `42ba903e81d70cdf044e4b434baa15a3c090389a`.
  - `docs/ui-research/FOLIOVAULT_USER_SOURCE_VAULT_SEQUENCE_ADDENDUM_2026-12-11.md` — commit `10a078b0df54f35fc50fe04a834a4edd2473b675`.
  - `docs/ui-research/FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md` — commit `260eac84ea5ec2a74effedfeb476d59cd2ef89b2`.
  - `docs/ui-research/FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md` — commit `040bbc59461cf427cf8a638dc10297b294685af7`.
- Re-fetch live PR/branch state before the next write; this checkpoint update itself will advance HEAD.

### Mandatory continuation behavior
- The new execution protocol is the persistent cross-chat workflow. On every resume, read it and the latest checkpoint/source audit before responding or modifying code.
- The old UI deletion step is already completed on the working branch. The replacement UI root is `com.example.foliovault.presentation.FolioVaultRoot`; do not restart deletion or tell the user that UI implementation has not started.
- The current active source includes Owner/Recipient replacement flows, adaptive navigation, vault, protected Reader and Lamp. Continue from the live code; do not restart from the 5 December baseline.
- The user's Library materials must be read/opened, not merely listed. Primary reviewed sources include `Pasted text(2).txt`, `refimg.zip` (29 images; individual inspection is recorded in the image analysis), `RefImg/fav.jpeg`, `01-Full-App-Reference.png`, `02-Light-Mode-Reference.png`, the extracted five-stage vault sequence, project charter, research docs, completion gates, and the visual research package. The visual research package itself contains a folder structure and source register, not downloaded production image assets.
- The FAV reference is the archive file `RefImg/fav.jpeg`; older docs disagree on numeric image index, so identify it by filename. It is a separate forest/nature-glass gradient reference, not the Milky Opalescent Vault.
- The supplementary `02-Light-Mode-Reference.png` board is Light Mode for the app workspace but contains a five-stage cinematic vault-entry sequence. The user's latest explicit instruction confirms a futuristic/cyber-forensic vault, camera approach, code/identity before opening and warm light. The earlier assistant-authored blanket rejection of a hinged/radial door is superseded where it conflicts with that board. See the vault-sequence addendum.

### 11 December source implementation
- Updated `app/src/main/java/com/example/foliovault/components/FolioDigitalVault3D.kt`:
  - Added a left-hinged satin-titanium circular door on a parent pivot.
  - Added concentric lock/data rings, 12 radial pins and three hinge barrels.
  - Retained the pearl/opal outer architecture, inner segmented iris, forensic-compute bays and Blue System Core.
  - Added a cool Filament point light and a warm core point light whose intensity increases from 2,800 to 17,800 with authorized opening progress.
  - Door swing is 96 degrees; the existing warm core sphere/ring expands as the door and iris open.
- Re-read `FolioVaultRoot.kt`: server URL/health is required before the 2.6-second camera approach; system-disabled animations snap immediately. Owner/Recipient role selection appears after approach.
- Re-read `FolioVaultAuthorizedReveal`: identity/document/access-code labels appear before a 1.05-second hold, then the 2.1-second opening animation and 420 ms settle. Owner reveal requires authenticated state and successful document hydration; Recipient reveal requires the real first-activation cue and actual authorization code.
- Static read-back confirmed two LightNode declarations, the hinged parent node, the 12-pin loop, dynamic door swing, dynamic warm-light intensity, balanced delimiters and no TODO/FIXME/NotImplemented markers in the changed vault file. This is not compilation or rendered acceptance.

### Open UI source work
- Gate 2 remains in progress. The new door/light source has not been rendered or compared against the supplied sequence.
- Complete source-to-screen mapping for every Owner/Recipient screen and state, including loading, empty, retry, stale, revoked, disabled, renewal-pending, temporary/permanent ban and recovery states.
- Complete the remaining Mother Theme fidelity: real/appropriate backdrop treatment, subtle liquid-glass/water-drop details and interaction/tap sheen. The existing navigation gradient/reflection is not true backdrop refraction or water-droplet geometry; do not claim otherwise. Keep G3 dense content readable and the PDF page matte.
- Reconcile all supplementary reference assets and screen crops against the source map. Confirm the Welcome/role-entry composition matches the final frame without inventing a duplicate flow.
- Confirm photo asset provenance/crops and rendered contrast later; current Unsplash URLs are bounded RAM-only and license-source-recorded, but device crop/network/offline/performance acceptance is outstanding.
- Finish adaptive, accessibility, profile, upload, notifications, chat, security, Reader and Lamp source gaps before opening the verification gate.

### Backend/server issues explicitly retained as open blockers
- The user reports persistent server/API 404s, slow/indefinite loading and PDF-open errors. These are not resolved and must not be forgotten or marked fixed.
- After UI source completion, inspect the live Render service/repository/branch/root-directory/Dockerfile configuration and actual deployed commit; compare it with the canonical GitHub branch. Do not assume the cause without logs.
- Measure real health/API latency, PDF preparation duration, polling behavior, Render worker startup, Neon DB latency and S3-compatible object storage behavior. Capture exact endpoint, response code, duration, trace/log evidence and affected document state.
- Verify PDF source upload, server-side page preparation, storage roundtrip, prepared-page retrieval and continuous reader delivery. No indefinite spinner; preserve real progress and explicit recoverable errors.
- Current PR source contains managed-prefix storage inventory, Owner folders and chat lifecycle changes, but Neon/R2 permissions/pagination/provider latency, migrations, concurrency and deployed endpoint availability remain unverified.
- Historical blockers still require live reconciliation: Render staging Dockerfile/root-context mismatch, FCM configuration, trusted Android Key Attestation, historical SQLite migration 0014 (not located in current branch migration files during the latest audit), bot challenge, privileged MFA/step-up, security/concurrency/replay/expiry tests.
- No production deploy, migration, secret change, storage deletion or merge without explicit approval.

### Verification and release boundary
- UI-first freeze remains active: no current-head Gradle build/compile, lint, unit/Robolectric/UI/instrumentation test, CI, APK, emulator render, screenshot comparison, TalkBack, GPU profiling, installation, deployment or migration was run in this session.
- Historical run #126/#83 results are not evidence for the current head.
- After the complete UI source milestone, perform section-wise verification/fixes, then final full CI. Prepare an APK only after current-head verification; user opens/checks it before later physical-device acceptance.
- No production data, secrets, object storage, encryption keys or `main` were changed.


## 11 December 2026 — glass Mother Theme and press-feedback source refinement

- Updated `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt`:
  - Bounded navigation glass now has two subtle radial droplet-lens highlights layered beneath content, in addition to its existing diagonal pearlescent sheen and pink/lavender reflection.
  - Opaque G3 `StableSurface` panels now receive a restrained top-edge pearlescent sheen while remaining solid/readable.
  - The five adaptive navigation variants now use a shared `GlassNavigationItem` helper with animated press sheen, selected semantics and 48 dp minimum height.
  - Owner/Recipient role-selection controls also receive animated press sheen. Native interaction indication is retained.
- Source commits: `1f12433678ebf68ed8dcdbfa2c888ff169774e52` and `fcd8a970322da56ec20ff0751aff0771fa4f99ea`.
- Read-back static checks: five adaptive nav loops, five shared-item call sites plus one declaration, two droplet brushes, three pressed-state collectors (five nav items share per-item helper + role selector), two explicit native indications, solid G3 surface, balanced delimiters. This is not Kotlin/Compose compilation.
- These are procedural droplet-like highlights and animated sheen, not true backdrop blur or optical refraction. Do not mark physical liquid-glass refraction as complete. Further source research/implementation and rendered performance/accessibility acceptance remain open.
- Latest PR #8 head after this source change: `fcd8a970322da56ec20ff0751aff0771fa4f99ea`; PR remains open, draft, unmerged and mergeable=false. Base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- No build, lint, tests, CI, APK, screenshot, emulator, TalkBack, GPU profile, installation, deployment or migration was run.


## 11 December 2026 — logic regression audit and PDF AI feature request

### Live repository state
- PR #8 remains open, draft and unmerged; base `main` = `0a725c339863fe0894871da14d546380b64aba87`.
- PR head before this checkpoint append: `96b93be60f4b07154c88f3ab0bd6448064817c28`; GitHub reports mergeable=false.
- Added `docs/engineering/FOLIOVAULT_LOGIC_REGRESSION_AUDIT_AND_PDF_AI_SPEC_2026-12-11.md` in commit `96b93be60f4b07154c88f3ab0bd6448064817c28`.

### Confirmed logic defect — Owner can initiate chat request
- Live backend source `backend/app/chat_routes.py` contains `POST /api/v1/owner/chat/grants/{grant_id}/requests` and `owner_create_chat_request`, which creates a request with `sender_role="owner"`.
- Live Android source `OwnerViewModel.kt` contains `createChatRequest(grantId, initialMessage)` and calls `repository.ownerCreateChatRequest(...)`.
- Recipient-origin request endpoint also exists. Current `_decide` and API routes permit the symmetric model: Owner accepts/rejects Recipient requests, while Recipient can accept/reject Owner requests.
- This is a confirmed mismatch with the user's rule: **Recipient initiates; Owner accepts or rejects; Owner never sends a chat request to Recipient.**
- Required correction is documented in the new audit: remove Owner request creation across UI/ViewModel/repository/API; server rejects legacy Owner-create and Recipient-decision calls; keep Owner accept/reject only; add regression coverage and verify notification/read receipt behavior. Not yet corrected.

### Copy-code and quota/limit findings
- Owner ViewModel stores the newly generated one-time code in `latestGeneratedCode` and clears it on dismissal. The inspected excerpt does not prove a working clipboard-copy UI action. The actual screen/clipboard action still needs exact traceability; do not mark copy-code complete.
- Confirmed Android per-PDF size cap: 20 MiB. This is not an aggregate storage quota.
- Chat API rate limits are route-specific (for example 20/hour for chat-request creation and 30/minute for message sends). These are abuse controls, not storage quota.
- Current coverage evidence says Owner storage inventory reports measured usage but no aggregate storage quota/remaining-capacity API is established. Trace all backend page/byte caps and return explicit boundary errors before claiming quota functionality.
- Full details and acceptance tests are in `FOLIOVAULT_LOGIC_REGRESSION_AUDIT_AND_PDF_AI_SPEC_2026-12-11.md`.

### Separate ban scopes
- Source review confirms separate global cryptographic device-key ban and document/grant ban fields/helpers:
  - `ensure_device_not_banned` checks active `GlobalDeviceBan` and legacy permanent device-policy state.
  - `ensure_document_grant_not_banned` checks `DeviceBinding.is_document_banned` and `Document.is_recipient_banned`.
- The security addendum requires document ban isolation, global device enforcement across all protected operations, audit, revocation and non-revival on unban.
- Model/helper presence does not prove every route, renewal, token-refresh and recovery path is correct. Route-by-route enforcement and cross-document isolation tests remain open.

### New user-requested feature — Reader PDF AI Assistant
- User requested a compact AI icon beside the protected PDF Reader; tapping opens a lightweight chat window. It automatically tracks the visible page and offers “Ask a question about page N”; it can answer from the permitted page context and optionally perform separate online searches.
- Initial quality-first model candidate: OpenAI GPT-6.2 Astra through Responses API with built-in web search. Current official API directory lists Astra as the flagship complex-reasoning model at $8/MTok input and $40/MTok output. Google Gemini Pro remains a benchmark alternative. No provider or paid spend is approved.
- The existing privacy invariant disables AI until age/eligibility, privacy/retention, provider terms, data region, safety, multilingual quality and cost are reviewed. Never send original PDFs, page images, encryption keys, activation/share codes, credentials, tokens or device keys to a model.
- Extracted page text is still confidential document content. Any future page-context AI requires explicit Owner document-level opt-in and Recipient consent; send only the minimum selected-page text through the backend, never whole PDF. Web-search queries must not contain private page text. Provider API keys remain server-side.
- The app's existing private/free constraint conflicts with a high-quality paid API. Do not activate free-tier processing if its data-use/retention terms are unsuitable; no cost or provider commitment without Owner approval.
- Full UX, architecture, privacy gates, provider candidate and test plan are documented in the new logic/AI spec. Feature is recorded, not implemented or enabled.

### Status correction / documentation inconsistency
- The 9 December Owner/Recipient coverage matrix labels Gate 2 complete at source level; the 11 December resume checkpoint says Gate 2 remains in progress after subsequent changes and outstanding source gaps. The later checkpoint/live source is controlling until this inconsistency is reconciled. Do not claim the full app is ready.
- Backend 404, slow/indefinite loading and PDF-open errors reported by the user remain unresolved.
- Verification freeze remains active: no current-head build, tests, CI, APK, emulator render, screenshot, device acceptance, deployment or migration was run during this audit.
- Next source tasks: correct Recipient-first chat logic across all layers; verify clipboard copy-code UI; complete quota/limit trace; verify separate ban enforcement across all routes; complete UI source milestone; only then open the staged verification gate.


## 11 December 2026 — chat, activation-code, limits and ban trace continuation

- Reconciled the earlier logic audit against current branch source. Recipient-first chat is implemented in source: only Recipient can create; only Owner can accept/reject a Recipient-originated request; matching Android API/ViewModel/UI paths are directionally aligned. backend/tests/test_chat_request_direction.py contains regression source but remains unexecuted under the UI-first freeze.
- Verified both single-PDF and folder activation-code copy controls, displayed server expiry, success/failure feedback, sensitive clipboard flag on Android 13+, and FLAG_SECURE while a code reveal is active. Changed copy feedback to a polite live region in commit 7d45d0137da96b8d53bf6b26c55ab412ae832b28. No clipboard or TalkBack runtime check was run.
- Source-traced separate Owner document-ban and global device-ban controls. The protected-device dependency enforces both checks; global ban revokes all bindings for the key and global unban does not revive them. Full cross-document/document-ban regression coverage remains for the later verification/security stages.
- Traced configured defaults: 20 MiB per PDF, 100 pages, renderer memory/CPU/time/concurrency bounds, and representative route-rate/message-size limits. No aggregate storage quota contract was found; encrypted storage inventory is measured use only.
- No Gradle build/compile, lint, test, CI, APK, emulator render, screenshot, TalkBack, GPU profile, deployment or migration was performed. The testing freeze remains active.
- Next: continue full current-source screen/state/action coverage and accessibility/adaptive review. Prioritize Owner/Recipient navigation + state recovery, compact-height/large-font/IME, focus and semantics, and matching the 29-image map to active UI components before final source visual calibration. Do not begin backend performance/API-404 work or verification until the entire UI-first source gate is complete.


## 11 December — action matrix, restored-session hydration and compact-height corrections

- Added `docs/ui-research/FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md`. Current static source inventory: 39 public OwnerViewModel actions and 24 public RecipientViewModel actions; all public methods have active UI or Activity-lifecycle call-sites in the inspected active source.
- Removed unused Owner credential-state setter and single-PDF upload wrapper; retained sequential batch uploader for one or multiple separate PDFs.
- Removed duplicate Recipient activation-reveal consumer, redundant retry alias and obsolete page-jump helper; made `requestViewerPage` private.
- Removed the extra Root-level Recipient initialize trigger; ViewModel init is now the one automatic initializer; explicit manual refresh remains.
- Fixed restored Owner session: OwnerWorkspace hydrates documents on initial entry, avoids duplicate first-load folder/storage refresh, and uses tab-aware refresh behaviour.
- Owner sign-in is gated while session restoration is running. Owner health/storage errors now show polite accessibility announcements; storage refresh displays its busy state and disables repeat taps.
- Owner sign-in, Recipient activation and preparation panels, and Owner Profile now scroll on compact-height/larger-font layouts. Existing fold/tabletop/Book layouts and navigation semantics were source-reviewed.
- Not compiled or runtime-tested. No Gradle, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run. Verification freeze remains active.
- Next: continue full adaptive/accessibility audit for 48 dp target coverage, text-scale overflow, focus/IME traversal, TalkBack labels/state descriptions, contrast on real photographic backdrops and reduced-motion paths; then reconcile all 29 user reference images against active composables and close remaining source visual gaps.


## 11 December — reference source map and semantic role correction

- Created `FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md` to map all 29 visual observations to current component paths and mark partial/source-present states.
- Confirmed strict separation: Milky Opal vault shell; Liquid Glass navigation/controls; FAV natural-photo + route-gradient composition; Blue System Core. Do not combine these materials. Exact FAV entry is `RefImg/fav.jpeg`; conflicting old numeric image indexes are not reliable.
- Current Liquid Glass implementation is a translucent Compose/highlight/press treatment, not verified live refraction/backdrop blur. FAV/photo crop and Opal shader/material fidelity need visual calibration.
- Added explicit Button role to role-selection cards and Profile Security link; navigation now exposes Tab role + selected state and no longer duplicates icon descriptions when visible labels are present.
- Source review only; TalkBack, contrast, runtime fold/IME/large-font and screenshot comparison remain pending. No build/test/CI/APK was run.


## 11 December — IME submit and semantic roles

- Owner passphrase and Recipient activation inputs now use IME Done and invoke their existing guarded ViewModel submit actions.
- Added explicit Button role to role cards and Owner Profile Security navigation; workspace items now expose Tab role/selected state and avoid duplicated icon/text labels.
- Reader control labels, slider state, page announcements and page-specific error/loading semantics are source-mapped. Focus traversal and TalkBack still require runtime acceptance.
- No compile/build/test/CI/APK was run.


## 11 December — final interactive selector and credential keyboard follow-up

- Wide Owner/Recipient chat selector rows now expose Button role, selected state and selected/open description, with 56 dp minimum height.
- Owner credential rotation uses IME Next/Done to the same guarded rotation ViewModel action.
- Verified source semantics for document access Switch, dialog confirmations, local-unlink scope warning and labelled Reader controls/page status.
- No explicit FocusRequester order and no runtime TalkBack/hardware-keyboard test yet. Continue adaptive/accessibility source review; keep all build/test/CI/APK/device gates closed.


## 11 December — Reader compact toolbar and reduced-motion follow-up

- Reader control toolbar is two rows below 600 dp; under 264 dp it splits its five controls into 3+2, preventing a narrow fold-pane/split-screen row overflow. 600 dp+ stays one row; protected PDF pages remain in a continuous vertical list.
- Root role transition now disables motion when Android animator scale is disabled. Vault reveal/approach and Reader Lamp have corresponding system-animation branches.
- Added heading semantics to primary screens and Reader document title. Owner folder create/rename fields now submit via IME Done to the same guarded ViewModel actions.
- No compile/build/lint/test/CI/APK or device acceptance was performed. Focus traversal, large text, TalkBack, photo contrast and fold/IME behavior remain runtime checks.


## 11 December — fold-aware Reader and safe viewport

- Added Reader-local fold posture handling. Vertical folds choose the wider display pane; horizontal folds choose the taller pane; hinge offsets are computed relative to Reader window position and clamped to its viewport.
- Reader fallback is visible in the usable pane with Close Reader, and System Back closes Reader. No protected page or interactive Reader control is intentionally laid over a separating hinge.
- Removed duplicate Recipient workspace header and double status/navigation inset while Reader is open; Reader owns its safe insets.
- Source-only. Physical foldables, coordinate rounding, posture transitions, split-screen and system-bar acceptance are not verified. No build/test/CI/APK executed.


## 11 December — Messenger alignment, URL-entry discrepancy and current workflow guard

- Reconciled additional branch commits: shared `MessengerMessageBubble` aligns Owner/Recipient current-role bubbles right and peer bubbles left, retaining Seen/read state and Recipient report action.
- Reader is now fold-aware in its own layout, chooses wider/taller pane by posture, clamps hinge bounds, offers an in-pane close message if too small, handles System Back, and avoids duplicate Recipient header/safe insets while open.
- **Open requirement mismatch:** source addendum requires entering an HTTPS server URL before camera approach, but live Welcome only health-checks a fixed app-configured Render host. ViewModels expose no URL edit action; repository `saveServerUrl(url)` ignores its argument and bindings are forced to the configured host. Do not fake or cosmetically add this field; resolve the safe per-server contract before closing the Welcome flow.
- FAV photo route source uses a bounded RAM-only HTTPS loader, route alphas and localized gradient; stable content cards are opaque, navigation/control surfaces remain bounded/translucent. Pixel contrast remains unmeasured.
- Gate 3 workflow guard is present. Current head `c0745ab972f078bb365d82b3117c15e121493346` has run #413 pending with no jobs and no combined statuses. No test job was run and no APK was produced.


## 11 December — Messenger keyboard and confirmation-dialog accessibility

- Owner/Recipient accepted-conversation composers now have an explicit Message label and guarded IME Send action; Recipient opening-request composer also uses IME Send to the existing Recipient-only request action.
- Owner permanent PDF/folder deletion, renewal, report-review, Recipient local-unlink and Owner Security dialogs now expose their titles as accessibility headings. Existing Confirm/Cancel controls and scope warnings remain.
- Source-only; no compile, test, keyboard/TalkBack session or accessibility scanner was run.
- Gate 3 run #421 on head `267f2a082900e963cca39d2a2506075409af7cef` concluded skipped with zero jobs; no combined statuses. Not a pass.

