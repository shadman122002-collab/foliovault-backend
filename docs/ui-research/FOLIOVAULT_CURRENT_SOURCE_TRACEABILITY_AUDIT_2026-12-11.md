# FolioVault — Current Source Traceability Audit

**Date:** 11 December 2026  
**Repository:** `shadman122007/foliovault-backend`  
**Branch:** `work/folio-ui-source-completion-20261209`  
**Audited head:** `7386dea56aa9b270e7eca59539ea1035b8c38d99`  
**PR:** #8 — open, draft, unmerged; base `main` at `0a725c339863fe0894871da14d546380b64aba87`  
**Audit type:** source inspection and requirement traceability only. No compilation or runtime acceptance.

## 1. Source authority and limitations

The audit re-opened the user-authored `Pasted text(2).txt` in the Library and read all 530 available lines. The file ends with a literal `Context window full` notice during the design-token section. Therefore:

- The visible zero-reuse, research-first, Light Glass × Natural Atmosphere, cross-OS research, motion and adaptive requirements are authoritative.
- The missing remainder of the file is not available and must not be invented as source-confirmed requirements.
- The 8 December `FolioVault_Final_Completion_Gates_and_Latest_Discussion` record governs the seven-gate order, UI-first testing freeze, security preservation, and evidence-based reporting. A later direct user clarification on 12 December establishes Liquid Glass as the Mother Theme; older Light-Mode-only wording is superseded on this point.
- The 29-image reference archive has a separate per-image analysis/mapping in `FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md`. That mapping is design traceability, not visual acceptance or production-asset licensing approval.
- The 5 December research addendum distinguishes platform guidance, FolioVault decisions and unresolved runtime acceptance.

## 2. Repository and zero-reuse boundary

Current PR #8 head was re-read from GitHub as `7386dea56aa9b270e7eca59539ea1035b8c38d99`. The PR remains open/draft/unmerged and `main` remains the base at `0a725c339863fe0894871da14d546380b64aba87`.

The PR diff removes the rejected `app/src/main/java/com/example/ui/experience/` presentation package and introduces a new presentation path under `com.example.foliovault`:

- `foliovault/design/FolioVaultTheme.kt`
- `foliovault/components/FolioDigitalVault3D.kt`
- `foliovault/components/FolioNaturalAtmosphere.kt`
- `foliovault/navigation/FolioWindowPosture.kt`
- `foliovault/presentation/FolioVaultRoot.kt`
- `foliovault/owner/OwnerProfileScreen.kt`
- `foliovault/owner/OwnerSecurityScreen.kt`
- `foliovault/reader/FolioProtectedReader.kt`

`MainActivity.kt` is a lifecycle/security host and instantiates the new root while retaining the existing repository, ViewModels, encrypted binding store, Keystore key manager, RAM-only token vault, `FLAG_SECURE`, and lifecycle privacy callbacks. This supports the zero-reuse architecture at source level; it does not establish buildability or runtime behavior.

## 3. Visible user requirements mapped to current source

| User requirement / approved direction | Current source evidence | Source status |
|---|---|---|
| Liquid Glass Mother Theme | `FolioVaultRoot.kt` uses Haze 2.2.0 source-backed Glass in bounded `LiquidGlassNavigationSurface` / `LiquidGlassNavigationItem`; content uses StableSurface | Source-backed blur/refraction wired for navigation only; build, rendered appearance and performance acceptance remain open |
| One role workspace at a time | `FolioVaultRoot.kt` routes the selected `welcome`, `owner`, or `recipient` role through one AnimatedContent branch | Implemented in source |
| Premium light glass and stable content separation | New theme, root atmosphere, `StableSurface` G3 content surfaces, bounded G1 navigation glass and matte reader canvas | Present; visual calibration pending |
| Distinct outer pearl vault and blue technical core | `FolioDigitalVault3D.kt` and authorization reveal | Present in source; visual fidelity pending |
| Natural photo + page-specific gradient, separate from vault identity | `FolioNaturalAtmosphere.kt` and route-specific `PageThemeAtmosphere` | Present in source; composite contrast/visual calibration pending |
| Shared server connection, Owner and Recipient entry/reveal | `FolioVaultRoot.kt`, `MainActivity.kt`, existing ViewModels | Present in source |
| Owner overview, document library/details, sequential multi-PDF upload, activity, security, profile, chat | `FolioVaultRoot.kt`, `OwnerProfileScreen.kt`, `OwnerSecurityScreen.kt` | Present in source; every state/action still needs final traceability |
| Recipient activation, grant library grouped by assigned folder, details, local unlink, notifications, chat | `FolioVaultRoot.kt`, Recipient ViewModel/repository | Present in source; folder groups use each local grant's actual `folderName`; every state/action still needs final traceability |
| Messaging list/thread split pane | Owner and Recipient message composables in `FolioVaultRoot.kt`, threshold 700 dp of available content width after the navigation rail | Implemented for medium/expanded tablet content widths; rendered/short-height acceptance pending |
| Vertical book posture | `FolioWindowPosture.kt` plus `AdaptiveWorkspaceNavigation` | Source path present |
| Horizontal/tabletop separating posture | Added to `AdaptiveWorkspaceNavigation` in this continuation; upper display hosts task content and lower display hosts role navigation, with a reverse-geometry fallback | Newly implemented in source; not compiled/rendered |
| Continuous vertical protected PDF page stream | `FolioProtectedReader.kt` uses a vertically scrolling `LazyColumn` of protected server-rendered pages | Present in source |
| No Previous/Next page navigation | Removed Previous/Next footer controls from `FolioProtectedReader.kt`; direct zoom reset remains beside the zoom slider | Corrected in source |
| Reader page status, zoom and errors announced | Added polite live-region semantics for current page/errors/loading and a named zoom slider with spoken percentage | Improved in source; TalkBack not run |
| PDF pixels remain matte/unmodified | Reader renders page bitmaps on opaque page surfaces; lamp illumination is clipped to its reserved reader header region | Source intent present; visual/runtime clearance pending |
| Owner credential screen privacy | `MainActivity.kt` now includes non-empty Owner sign-in passphrase in the `FLAG_SECURE` predicate, alongside rotation credentials and generated secrets | Corrected in source; screenshot/recents behavior unverified |
| Owner profile/session and crop accessibility | `OwnerProfileScreen.kt` shows credential version/session expiry, keeps portrait local-only, adds 48 dp minimum to the Security navigation row, labels crop zoom/horizontal/vertical sliders, and announces local save/error feedback politely | Improved in source; TalkBack and crop rendering not verified |
| Owner security status announcements | `OwnerSecurityScreen.kt` announces security errors/status updates through polite live regions | Improved in source; TalkBack not run |

## 4. Source-level issues found during this resume

1. **Horizontal/tabletop fold path was missing.** The previous implementation treated every separating hinge that was not a qualifying vertical book posture as an unusable layout. A horizontal tabletop branch is now added. This is a source change only.
2. **Reader controls contradicted the continuous-reader interaction contract.** The current reader had Previous/Next controls despite the documented continuous vertical stream and no page-navigation buttons. Those controls were removed; zoom reset was moved beside the zoom slider.
3. **Reader announcements were incomplete.** Page position, loading/error announcements and zoom value semantics were added. This does not prove TalkBack behavior.
4. **Owner sign-in secure-window coverage was incomplete.** The Activity checked rotation inputs and other sensitive states but did not include the current Owner sign-in passphrase. The predicate now includes `ownerState.passphraseInput.isNotBlank()`.
5. **The 9 December Owner/Recipient coverage matrix is stale.** It maps the deleted `ui/experience/` package rather than the current `foliovault/` presentation path. Use this audit and the current source, not that old path map, as the current-branch reference.
6. **The PR body and earlier checkpoint overstate certainty in places.** “Gate 2 source complete” is not equivalent to a completed requirement-by-requirement audit. The remaining items below must be closed before declaring the source milestone complete.

## 5. Current folder API clarification

The 5 December research specification correctly recorded that remote folder CRUD was not verified in the then-current source. The current working branch has since added Owner folder endpoints to `FolioVaultApi.kt`/`VaultRepository.kt`, backend routes in `backend/app/folder_routes.py`, and migration `0010_owner_folders.py`. The Owner library uses those branch contracts for list/create/rename/delete/move and folder-level activation-code issuance. Recipient folder headings are a local grouping of persisted grant records by their returned `folderName`; no new Recipient folder endpoint is assumed.

This is a branch-level source fact only. Migration application, production deployment and endpoint availability/404 behavior are not verified. The user-directed API/404 and server-performance audit remains deferred until the UI-first milestone.

## 6. Remaining UI-first source work

- Finish a screen-by-screen and state-by-state trace of the current `FolioVaultRoot.kt`, `OwnerProfileScreen.kt`, `OwnerSecurityScreen.kt`, and `FolioProtectedReader.kt` against the visible master requirements, the seven-gate record, current ViewModel/API contracts, and all 29 image mappings.
- Reconcile every public Owner/Recipient ViewModel action with an intentional UI or lifecycle call site. The batch-upload path is now wired from the Owner library using `OpenMultipleDocuments` and `OwnerPdfUploadSource`; it uploads selected PDFs sequentially as separate documents to the one selected Recipient, reports per-file and byte-weighted progress, clears source URI/reader closures after a failure, keeps only the failed filename and counts, and requires the Owner to reselect that PDF while retaining recipient/note/folder form metadata. Successful PDFs remain uploaded and are not repeated. This is source-only and not yet compiled or exercised.
- Inspect the Owner sign-in, credential rotation, activation reveal, generated-code and folder-assignment secure-window paths after the current passphrase fix.
- Review all navigation and content breakpoints using current source: message list/thread split at 700 dp of available content width; compact/expanded navigation rail at 840 dp; compact-height windows, landscape, vertical book and horizontal tabletop geometry. Do not equate a source branch with tested behavior.
- Review custom click targets, text scaling, focus order, keyboard/IME behavior, semantics, contrast over photo/gradient composites, reduced-motion paths, and all loading/empty/error/stale/revoked/confirmation states.
- Reconcile the 29-image mapping against the actual new composables, rather than only against a written mapping table.
- Calibrate the visual tokens, glass surfaces, vault/core geometry, nature-gradient treatment and reader lamp only after source coverage is closed. No screenshot comparison has yet been performed.
- Do not begin server performance or API/404 audit until the UI-first gate is complete, as required by the project sequence.

## 7. Explicitly deferred work and verification boundary

No Gradle sync/build, Kotlin compilation, lint, unit/Robolectric/UI/instrumentation test, CI, APK assembly, emulator screenshot, TalkBack session, GPU/frame-time profiling, installation, migration, deployment or physical-device test was run. No backend performance or API/404 audit was started. The testing freeze remains active.

Source changes on this resume are not verified by compilation. PR #8 remains draft and unmerged. No production deployment or database migration occurred.

## 8. Next execution order

1. Continue the current-source traceability audit and close the missing/contradictory screen, state and action mappings.
2. Complete the remaining UI source implementation and source-level accessibility/adaptive review.
3. Perform visual calibration and complete the UI-first source milestone.
4. Only after the full UI milestone is complete, request/observe the agreed verification gate and proceed with section-wise checks.
5. Start server performance and API/404 work only after the UI-first gate, then continue the remaining release gates in the approved order.


## 11 December continuation — Owner batch upload wiring

- Replaced the Owner library's single-document picker with `ActivityResultContracts.OpenMultipleDocuments()`.
- Each selected PDF is represented by an `OwnerPdfUploadSource` and passed to the existing sequential `OwnerViewModel.uploadPdfBatch` operation. The selected set shares one explicit Recipient label and optional note/folder; each PDF is uploaded as its own independent document/grant. The UI does not assign one PDF to multiple Recipients.
- File names, MIME type and size are checked before upload. If a provider does not expose a positive size, the UI measures the stream with a bounded 20 MiB per-file limit before creating the lazy read closure. The ViewModel reads one file at a time and zeroes its temporary byte array in its existing `finally` path.
- Added completed-file count, failed-file identification, a source-reselection action and clear-upload-summary controls. Failed source URI closures are discarded; no uploaded byte array or source URI is retained for retry. No in-flight cancel control was added because the current ViewModel/API contract does not expose one.
- Current root blob after this change: `efaccb87cc213bbcb8bf872cae94e5ee3f79de5b`. A later interpolation-only correction is also present on the branch.
- No build, lint, test, CI, APK, emulator, deployment or migration was run. The batch path is not yet verified by compilation or runtime.


## 11 December continuation — profile/security accessibility and material honesty

- `OwnerProfileScreen.kt` now exposes meaningful semantics for portrait crop zoom and horizontal/vertical positioning, announces profile save/error feedback politely, and gives the Security navigation row a 48 dp minimum height. The profile continues to display the server-returned credential version/session expiry separately from the local-only portrait.
- `OwnerSecurityScreen.kt` now marks error and status feedback as polite live regions.
- Material source review found that the 3D vault uses reflective/roughness/metallic Filament material parameters. The former generic `GlassPanel` has been renamed `StableSurface` and is now an opaque G3 content surface with a restrained 4 dp shadow and 18 dp radius; `GlassNavigationSurface` remains the bounded translucent G1 navigation material. Neither is verified true backdrop-blur/refraction. No source-level water-droplet overlay was found in the inspected root/nature components. Realistic glass refraction, droplet highlights and final visual fidelity remain explicit calibration work; do not claim them complete.
- Latest inspected blobs: Owner profile `79fe98b60f390c54e5000eeff75d8bf2ce3ad79d`; Owner security `0050804ad605bc8562aeea83464720f2df31d3ea`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run.


## 11 December continuation — non-blocking Owner PDF preparation

- Moved Owner PDF provider metadata queries and unknown-size bounded stream measurement to `Dispatchers.IO` inside the Owner library's picker coroutine. Picker cancellation is rethrown rather than swallowed.
- Moved the ViewModel's lazy per-file `OwnerPdfUploadSource.readBytes()` call to `Dispatchers.IO`, so reading a selected PDF does not run on the main thread. The ViewModel still handles one file at a time and zeroes the byte array in its existing `finally` block.
- This is a client-side responsiveness correction, not the deferred backend PDF-preparation/performance audit.
- Latest inspected blobs: Root `c2ee9302c6a2960da7bd28344f0a537dbec02bb1`; OwnerViewModel `bbf5fab8ba82f3eebdf40469b00025e93418c7d2`. Latest PR head before this audit-document update: `022876ae7567d87d32b62f2ed040bc8289b55eac`.
- No build, lint, tests, CI, APK, emulator, deployment or migration was run.


## 11 December continuation — workspace IME and shared status semantics

- Added `imePadding()` to the top-level workspace container so Owner/Recipient forms and message composition can resize above the on-screen keyboard instead of being obscured. Runtime IME behavior and focus/scroll restoration remain unverified.
- Added polite live-region semantics to the shared `InlineNotice` used by Owner/Recipient error and status surfaces. Reader, profile and security screens retain their dedicated announcements.
- Latest Root blob: `ed439e16f1aea6f209d0e37f86135ad8152df68c`; latest inspected OwnerViewModel blob: `bbf5fab8ba82f3eebdf40469b00025e93418c7d2`. Latest PR head before this audit update: `e1186dad3a60710e82782cc7b93b952386f6f08f`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run.


## 11 December continuation — loading/empty/error truthfulness and destination refresh

- Owner Overview now avoids presenting document/grant counts as zero before document data has loaded; its recent-documents region distinguishes loading, error and genuinely empty states.
- Owner Library now distinguishes document loading/error/empty states and folder loading/empty states. Owner Activity and Owner Messages refresh their server-backed data when the destination is entered, and their empty inbox/renewal states no longer appear as if loading had completed.
- Recipient Notifications refresh automatically on entering the destination and distinguish loading, empty and error states. Recipient conversation loading now has its own state rather than briefly showing a request composer while the timeline is being fetched.
- Shared loading indicators now expose an accessible description; shared empty-state titles are marked as headings; shared Owner/Recipient inline notices use polite live regions.
- Latest Root blob: `2587837506ab55faa53fe08ad6a7b3ca04fb4b6e`. Latest PR head before this audit-document update: `ae5666ef79cda34d8a40f84b6275ffd356bf2d98`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run.


## 11 December continuation — Owner destination data refresh

- Owner workspace now refreshes activity when entering Overview or Activity, folder data when entering Overview or Library, storage inventory on Overview, and chat inbox plus open moderation reports when entering Messages. This prevents the new empty-state treatment from being mistaken for a confirmed empty server result before the relevant fetch.
- Recipient notifications already refresh on entering Notifications. The Recipient chat pane shows a dedicated loading state while its selected grant timeline is fetched.
- Latest Root blob: `8fd09111f9c915f713be16cbb576d987004ef7e3`; latest PR head before this audit-document update: `300e633d912340ce92847199f9a4b360e2bbb99b`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run.


## 11 December continuation — fold posture context resolution

- Source inspection found `rememberFolioWindowPosture()` directly cast `LocalContext.current` to `Activity`. Compose may provide a `ContextWrapper`, which could make the fold-feature collector silently receive no Activity and leave the adaptive fold paths inactive.
- Added recursive `ContextWrapper.baseContext` unwrapping before acquiring `WindowInfoTracker`. This is a source-level robustness correction; actual fold event delivery and hinge coordinate alignment remain unverified.
- Latest `FolioWindowPosture.kt` blob: `5a2236235499649731ed2d58f406ba19056349d9`. Latest PR head before this audit-document update: `5a2236235499649731ed2d58f406ba19056349d9`.
- No build, lint, tests, CI, APK, emulator fold simulation, deployment or migration was run.


## 11 December continuation — tablet navigation breakpoint review

- Revisited the Owner/Recipient split-pane conversation layouts against the stated tablet requirement. The previous 960 dp threshold excluded many usable tablet windows; lowered the split-pane threshold to 720 dp in both messaging layouts so a 34/66 list/thread composition can engage on more tablet-sized windows.
- Increased the compact/tabletop navigation labels from 9 sp to 10 sp. This remains a source-level sizing adjustment; actual legibility, clipping, touch reach and posture transitions require rendered review.
- Static cross-file ViewModel call-site scan found two Owner actions without direct references in the new UI/host (setSensitiveCredentialInputPresent, uploadPdf) and four Recipient actions without direct references (consumeActivationReveal, navigateToPage, requestViewerPage, retryCurrentPage). Some may be legacy or intentionally internal/indirect; they are not declared dead or removed without a complete repository-wide call graph. Continue tracing them before source-gate closure.
- Latest tablet-navigation source commit: 78d1623504bb8c2f1d133c41c74d4a375fc824ca. The source change has not been compiled or rendered.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run. PR #8 remains draft/unmerged; the verification freeze remains active.


## 11 December continuation — fold bounds aligned to workspace coordinates

- Further inspection found that `FoldingFeature.bounds` are window-relative, while `AdaptiveWorkspaceNavigation` is nested below the workspace header and safe-area padding. Using raw window coordinates directly as local pane widths/heights could misplace the vertical and horizontal hinge gaps.
- The adaptive container now records its `positionInWindow()` and subtracts that offset from the window-relative hinge bounds before calculating local left/right/upper/lower pane dimensions.
- Tightened horizontal/tabletop navigation surface padding so its 48 dp controls fit the short-pane geometry used by the fallback. This remains unrendered source logic; physical hinge alignment and usable hit regions are not accepted until later verification.
- Latest Root blob: `9a3fb17d0fc6522cec76f0d21397faed702b33e1`; latest posture collector blob: `cd5891484a14af58c9ae06635c58a83af64846ae`; latest PR head before this audit-document update: `e4b6ad9d674bd4531b6350ae3062bc8747d53556`.
- No build, lint, tests, CI, APK, foldable emulator, screenshot, TalkBack, deployment or migration was run.


## 11 December correction — current tablet breakpoint

- Supersedes the earlier 720 dp note above: the Owner and Recipient message split panes are now set to 840 dp (expanded-width threshold), not 720 dp. All three split-pane checks in the current root use 840 dp.
- Latest root source commit: 3ea54b444999a53b5950feb9063893210fc9946e. This remains source-only and is not compiled or rendered.


## 11 December continuation — tablet messaging, bounded upload reads and accessible controls

- Corrected the tablet messaging breakpoint. Owner and Recipient list/thread split panes now activate at 700 dp of available content width (the width remaining after the adaptive navigation rail), rather than an overly high 840 dp content threshold. The medium 132 dp navigation rail is retained through 960 dp of workspace width; the 220 dp full rail is used above that.
- Removed the redundant Service connection/health card from Owner Overview, retaining the document/grant/folder/renewal metrics, storage footprint and recent documents.
- Added selected-state semantics to all adaptive navigation destinations and a descriptive on/off state to each Owner document-access switch.
- Hardened the multi-PDF reader closure: it now allocates only the validated declared size (maximum 20 MiB), reads exactly that many bytes, rejects shorter/longer content, and zeroes the buffer if reading fails. This complements the IO-dispatched preflight and ViewModel read path.
- Latest Root blob: `6ef4674536cd1824049d7f4d8a31c68bcd291268`; latest PR head before this audit-document update: `1f89418bc7bc4066e2a25c03a074a7142acda687`.
- No build, lint, tests, CI, APK, emulator, screenshot, TalkBack, deployment or migration was run.


## 11 December continuation — Recipient folder grouping

- The Recipient library now groups the locally stored device-bound grants by the actual `folderName` returned with each persisted grant, with a clear Personal vault group for grants without a folder. Folder headings expose heading semantics and each group shows its real document count. The redundant per-document folder label was removed.
- The original 5 December research document's “remote folders unverified” note is historical and was correct at that date. The current branch now contains Owner folder API/repository/backend route/migration source; production migration/deployment and 404 availability remain unverified and are deliberately deferred.
- Latest Root blob: `9d13e6076259c6196e8556cc51b939665c274b2e`; latest PR head before this audit-document update: `5524570a033cfbe22ee4bbe535f6cdc5b6cd41e9`.
- No build, lint, tests, CI, APK, emulator, screenshot, TalkBack, deployment or migration was run.


## 11 December correction — source reselection after upload failure

The first multi-PDF UI pass incorrectly retained the failed file's URI-backed read closure for an in-app retry. This contradicted the 5 December security invariant that the Owner must select the source PDF again after an upload error, while title/Recipient/note metadata remain available.

Corrected behavior:
- On an API or file-read failure, `OwnerViewModel` clears the pending batch list and all URI-backed source closures immediately; it keeps only the failed filename and upload counts/status.
- The Owner form retains Recipient label, note and selected folder. Its action changes to “Select failed PDF again”.
- The picker requires exactly one file after a failure and checks that its display name matches the failed filename. Previously successful PDFs remain in the library and are not uploaded again.
- The failed source must be reselected; no source URI or PDF byte array is kept for retry. The byte array for each attempted upload is still zeroed in the ViewModel's existing `finally` block.
- This is a source-only correction and remains uncompiled/unverified.


## 11 December continuation — material hierarchy and Recipient folder surface

- Renamed the generic Root `GlassPanel` helper to `StableSurface` and converted it to an opaque G3 information surface: solid theme surface, restrained outline, 18 dp corner radius and 4 dp shadow. Signature translucency remains limited to `GlassNavigationSurface`; the PDF canvas remains matte.
- This reduces blanket translucent-card treatment but does not itself prove that every screen avoids a generic card stack. Full screen-by-screen visual calibration is still open.
- Recipient Library now groups its actual locally persisted grants by the returned `folderName`, with a Personal vault group for unfiled grants, folder headings and per-folder document counts. This is local grouping, not a new Recipient API.
- Owner Overview's redundant Service connection card has been removed; the dashboard retains document/grant/folder/renewal metrics, storage footprint and recent documents.
- Owner and Recipient message split panes now use a 700 dp content-width threshold; adaptive navigation keeps a 132 dp medium rail through 960 dp workspace width and a 220 dp expanded rail beyond it.
- Latest Root blob: `3c5d8893677ab3ea7f481683b4030aba3887911d`; OwnerViewModel blob: `a01e67851d8d3bd9150231225763bf5078d8c53e`; latest PR head before this audit-document update: `f5345b37437dfba5c7b96137eed770ddf7b652dd`.
- No build, lint, tests, CI, APK, screenshot, TalkBack, deployment or migration was run.


## 11 December — adaptive navigation semantics and expanded-width correction

- Applied selected-state accessibility semantics to all five adaptive navigation presentations: vertical book, horizontal tabletop, horizontal-fold fallback, compact bottom navigation and standard rail/sidebar. Previously the selected state was only exposed in a subset of those postures.
- Aligned the standard expanded navigation rail with the 840 dp expanded-width breakpoint. The 132 dp compact rail is used below 840 dp; the 220 dp rail includes destination labels at/above 840 dp.
- Re-fetched the current branch source after writes and verified the adaptive navigation block contains five destination click targets and five selected-state semantic declarations, with no remaining 960 dp rail breakpoint. Source SHA observed: 25141c056d8b86b9774048e5522786a57c57519d.
- This is static source verification only. Rendered width behavior, touch/focus traversal, TalkBack announcements, large-font clipping and actual fold posture behavior remain unaccepted until the held UI verification gate.


## 11 December continuation — current nature-photo source and license record

- Reconciled the active photo route table against `FolioVaultRoot.kt`: Welcome Banff 0.40 alpha; Owner sign-in and Recipient activation misty forest 0.46; Owner Overview/Library rainforest 0.40; Recipient Library rainforest 0.42; activity/messages/security/profile/notifications/preparation/add-grant and protected Reader use native gradients/no photo.
- Current delivery path is `FolioNaturalAtmosphere.kt`, not the historical `FolioExperienceNaturalPhoto.kt` path. It uses bounded HTTPS, redirects disabled, 12 MiB encoded cap, 1600 px maximum decoded edge, RGB_565, RAM-only bitmap lifecycle and native fallback.
- Checked the official Unsplash License and updated `docs/ui-references/NATURAL_PHOTO_ASSET_MANIFEST.md`. The standard license permits free personal/commercial use without mandatory attribution, but depicted third-party trademarks, recognizable people and other protected works may require separate rights. The app retains an in-app credit line. This is a license-policy check, not complete image-by-image legal clearance.
- Latest asset manifest commit: `f9c790b883d8f234a03dd9718aa4635611b978e6`. Actual crop, composite contrast, CDN reliability, lower-end memory/performance and offline behavior remain Gate 3 acceptance work.


## 11 December — final source-only accessibility and privacy refinements

- The active adaptive navigation now exposes selected state on all five navigation presentations and uses the 840 dp expanded rail breakpoint. Re-fetched active source confirms five navigation click targets, five selected-state semantic declarations, and the 840 dp expanded label/rail threshold.
- The Welcome vault camera approach now respects Android's system animator setting: when animations are disabled, the approach resolves immediately instead of running the 2.6-second camera transition.
- Owner portrait decode now clears the temporary compressed source byte array in a finally block immediately after bitmap decode. Only the decoded, bounded bitmap remains for the crop/save flow.
- Active source blobs observed after the changes: FolioVaultRoot.kt 3a5091d93218d215802b5668a0007dfce37d7bce; OwnerProfileScreen.kt 70a0fade98da9e7a1f6ef4d3e635a807f7690719.
- These are source-level checks only. No compile, build, lint, test, CI, screenshot, TalkBack, device, performance, deployment or migration validation was run. The rendered/runtime acceptance gate remains separate.


## 11 December — navigation material separation correction (supersedes pearlescent pass)

- A prior intermediate pass introduced pink/lavender pearlescent reflections into `GlassNavigationSurface`. That was superseded after the material identities were explicitly separated. Current navigation uses neutral white and cool blue optical highlights over a translucent cool-tinted surface; no opalescent pink/lavender colour shift is applied to Liquid Glass.
- This is a Compose-rendered sheen treatment, not physical backdrop refraction, true background blur, or water-droplet geometry. Those visual effects remain outstanding and must not be represented as implemented.
- Source change commit: b28235c33748488dbbba6f2adfd27123dd944875. No screenshot/rendered comparison was performed.


## 11 December 2026 — user-source cinematic vault sequence and hinged-door correction

- Re-opened the user's separate `02-Light-Mode-Reference.png` board and its five extracted vault-sequence crops. The top row is an explicit cinematic vault-entry reference; the rest of the board carries the Light Mode app direction.
- The latest user instruction confirms a futuristic/cyber-forensic vault with a distant-to-near camera approach, identity/access-code reveal before opening, and visible warm light. The earlier assistant-authored blanket exclusion of a hinged/radial vault door is superseded where it conflicts with this user source. The global app remains Light Mode; the cinematic vault scene may use localized satin-titanium contrast and warm illumination.
- Updated `FolioDigitalVault3D.kt` in commit `4eb716a100f3c4d8268344499ded4e3091817b05`: added a left-hinged satin-titanium circular door, concentric lock/data rings, 12 radial pins, three hinge barrels, a cool point light and an authorization-progress-driven warm point light. The door swings 96 degrees; warm light intensity increases from 2,800 to 17,800 as the authorized opening progresses. The existing inner iris and Blue System Core remain.
- Current `FolioVaultRoot.kt` source still uses the real server-health response to trigger the 2.6-second camera approach, with an immediate reduced-motion path when system animations are disabled. `FolioVaultAuthorizedReveal` displays identity/document/access-code labels before a 1.05-second hold, 2.1-second opening animation and 420 ms settle.
- Durable decisions and the required five-stage sequence are recorded in `docs/ui-research/FOLIOVAULT_USER_SOURCE_VAULT_SEQUENCE_ADDENDUM_2026-12-11.md`; the cross-chat workflow is in `docs/engineering/FOLIOVAULT_EXECUTION_PROTOCOL.md`.
- Static read-back confirms the two LightNode declarations, hinge parent node, 12-pin loop, dynamic door swing and dynamic warm-light intensity; delimiters balance and no TODO/FIXME/NotImplemented markers were found in the changed vault file.
- This is source-level only. No compile, Gradle build, lint, test, CI, APK, emulator render, screenshot comparison, GPU/frame-time profile, installation, deployment or migration was run. The UI-first verification freeze remains active. Gate 2 remains in progress; visual acceptance is not claimed.


## 11 December 2026 — Mother Theme glass feedback refinement

- Updated `FolioVaultRoot.kt` in commits `1f12433678ebf68ed8dcdbfa2c888ff169774e52` and `fcd8a970322da56ec20ff0751aff0771fa4f99ea`.
- Added two restrained procedural droplet-like highlights to the bounded G1 `GlassNavigationSurface`, alongside neutral/cool reflections. These highlights are not physical water droplets or live optical refraction.
- Added a very light top-edge sheen to opaque G3 `StableSurface` content panels. Their background remains the solid theme surface; this does not make dense content translucent.
- Replaced the five duplicated adaptive navigation item compositions (book, tabletop, horizontal-fold fallback, compact bottom navigation and standard rail) with one `GlassNavigationItem` helper. All five retain selected-state semantics and 48 dp minimum height, and now share animated press sheen while preserving the native indication. Owner/Recipient role selection also has the press-sheen feedback.
- Static read-back confirms five navigation loops, five helper call sites plus one helper declaration, two droplet highlight brushes, G3 solid background, native indication, balanced delimiters and no unfinished markers in the inspected source. This is not a Compose compile.
- Visual honesty boundary: these are procedural specular/droplet-like highlights and a press sheen. They are not physical water droplets, true backdrop blur or optical refraction. Those remain open until a researched implementation is added and rendered against the actual FAV/photo backdrop.
- No build, lint, tests, CI, APK, emulator screenshot, TalkBack, GPU profiling, installation, deployment or migration was run. Gate 2 remains in progress.


## 11 December continuation — action, copy, limits and ban traceability

This addendum reconciles the earlier open-item list with the live working-branch source inspected during the master-record resume.

- Recipient-first chat is now source-correct: chat_routes.py rejects Owner request creation, permits only Owner decisions on Recipient-originated requests, and the active Android API/UI exposes Recipient-create and Owner-accept/reject only. A dedicated backend direction regression test exists but has not been run.
- Owner single-document and folder activation-code screens both expose clipboard-copy controls, server expiry text and copy feedback. Clipboard content is flagged sensitive on Android 13+; MainActivity enables FLAG_SECURE while either code reveal is active. The feedback now has polite live-region semantics (commit 7d45d0137da96b8d53bf6b26c55ab412ae832b28). Clipboard/TalkBack runtime acceptance is still outstanding.
- The Owner Security screen calls separate document-ban and global-device-ban ViewModel actions and explains their scope independently. Backend protected-device authorization checks both scopes; global unban does not reactivate revoked bindings. This is source review only, not the full route-isolation test matrix.
- Server source/config defaults show a 20 MiB upload limit per PDF and 100 pages, with renderer worker resource/time limits and route-specific rate limits. The encrypted-storage inventory is measured usage only; no aggregate storage quota/remaining-capacity contract was found in the inspected branch. Do not invent a quota UI.
- The remaining Gate 2 work is broader than these four findings: finish every active screen/state/action mapping and source review for adaptive layouts, short-height/large-font behavior, keyboard/focus, TalkBack, contrast over real photo/gradient crops, reduced motion and all loading/empty/error/stale/revoked/confirmation paths; then reconcile the 29-image mapping to the actual active composables and finish material/visual calibration.

### Source references read in this continuation

- Android root FolioVaultRoot.kt blob 21ff6262276767b1a7fd2c1ed8beb061d18a48e9; Owner Security screen blob 139542c0672673c3baf6b46fe920d7fec4afd333; MainActivity secure-window predicate blob 6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67.
- Owner ViewModel blob 93f8400adbb69fa15a9774c311d36535ae9e1ce2; Recipient ViewModel blob a45c2d6752de12693685c04e0a3c87cecd23c1ba; API interface blob 27034e49ee9c1258f2fdf3ef6f9914ca05ba0a96.
- Backend chat routes blob d0525c941e3933a3c8e01ecb81be7a1522eb8b6a, chat direction tests blob c6e65023709688349fd6c32d3c304820161e52c2, security helper blob b843a6a9f68617db386c677a956cbe39afeaa9d0, main routes blob 562e9286fd6049dbc97ae8b9a441955cbbfddf98, renewal blob ff160367aa3acba1cd326179a595a4268d26a20c, preparation routes blob 5556e4b8dc7f2643793c6537619e9bfe8b7c6ed2, renderer blob eb47787b2642df057359e57cfa55b88c761daea4, PDF worker blob d2264435fec9bc44d28eaf2261608a8bdf98e788, config blob 2d0ec250816b54ae09064d014e2033f287cdedcb.
- No Gradle compile/build, lint, backend test, UI/instrumentation test, CI, APK, screenshot, TalkBack session, deployment or migration was performed. The staged verification freeze remains active.


## 11 December 2026 — complete ViewModel-to-UI matrix and compact-height review

The full Owner/Recipient action contract is now recorded in `docs/ui-research/FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md`. Static source inspection enumerated 39 public OwnerViewModel actions and 24 public RecipientViewModel actions. Every public action in the inspected active source has at least one active presentation or Activity-lifecycle call site after the cleanup below; this does not assert that every runtime branch has been exercised.

### Method surface and duplicate-path clean-up

- Removed unused Owner `setSensitiveCredentialInputPresent` and single-PDF `uploadPdf` wrappers; active one-file uploads remain supported through `uploadPdfBatch` as a one-item batch.
- Removed duplicate Recipient `consumeActivationReveal` (the active handler is `completeActivationReveal`), obsolete `navigateToPage` (no page-jump contract in the continuous reader), and duplicate `retryCurrentPage` (page-specific `retryViewerPage` remains).
- Narrowed `requestViewerPage` to private because it is the Reader's internal page-fetch/prefetch worker, not a public UI action.
- Removed Root's duplicate Recipient `LaunchedEffect(Unit) { recipient.initialize() }`. `RecipientViewModel.init` is the one automatic startup initializer; explicit toolbar retry remains.

### Owner startup and status-state corrections

- Fixed restored Owner session hydration. Owner ViewModel may restore an authenticated session without document records; OwnerWorkspace now requests document hydration when first entered if records are not loaded. Without this, the previous path could remain in the document-loading screen indefinitely.
- Avoided redundant folder/storage requests during first document hydration; `refreshDocuments` already chains those after a successful document-list response. Toolbar refresh now follows the active Owner tab's data needs.
- OwnerWorkspace now shows a saved-session restoration loading state before displaying the sign-in form. `signIn` also refuses to begin while `isCheckingSession` is true.
- Exposed Owner health-check and storage-inventory errors in existing surfaces with polite live-region semantics. Storage refresh now shows a spinner/status label and disables its button while busy.
- Recipient preparation already uses the actual `preparedPages`/`totalPages` and `preparationStage` values with percentage, error, stop-waiting and retry states; no duplicate progress control was added.

### Compact-height and fold/tabletop source review

- Added a centered scroll container with viewport-height minimum for Owner sign-in, Recipient activation and Recipient preparation; the contents remain centered when they fit and scroll when content exceeds the available height.
- Owner Profile now scrolls vertically so portrait crop controls, session details and actions remain reachable on short displays and at larger font scale.
- Existing fold posture source uses `WindowInfoTracker` and lifecycle-aware collection of separating `FoldingFeature` bounds. The adaptive workspace translates window-relative hinge bounds into local coordinates; vertical Book, horizontal Tabletop and geometry fallback layouts avoid placing active panes through the hinge. Unsuitable separating postures show an explicit resize/posture notice rather than crossing the hinge.
- Non-fold compact widths use bottom navigation; wider windows use rail navigation (132 dp compact / 220 dp labeled at the 840 dp breakpoint). Navigation items expose selected semantics and a 48 dp minimum interaction height. Root applies IME insets.
- Source review only: actual device hinge reports/coordinate rounding, tabletop height extremes, keyboard/IME interaction, large-font label wrapping, focus traversal, TalkBack, contrast, reduced-motion behaviour and GPU/performance are not yet runtime-accepted.

### Source references updated in this pass

- OwnerViewModel blob `c0902be15a1b91467887b7154cae924757812c45`.
- RecipientViewModel blob `b99b496948b7082ece5a22a95492a14478d0ce37`.
- FolioVaultRoot blob `7886369c69e8a86c2c9ac441c71f846adffa96c9`.
- OwnerProfileScreen blob `96398751c4c708af82b017a682709a9e77e1d603`.
- Reader blob `d71c0e4cd1c711517e4826b2a333f2d398bcfdf8`; OwnerSecurityScreen blob `139542c0672673c3baf6b46fe920d7fec4afd333`; MainActivity blob `6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67`; Window posture blob `cd5891484a14af58c9ae06635c58a83af64846ae`; Repository/API blobs `26a9ae52adb00b80b6d5d260c0ae12a0ea5c3d8f` / `27034e49ee9c1258f2fdf3ef6f9914ca05ba0a96`.

No Gradle sync/build/compile, lint, tests, CI, APK, emulator render, screenshot, TalkBack, deployment or migration was performed. Gate 2 source work remains in progress; Gate 3 and all verification gates remain closed.


## 11 December 2026 — 29-image mapping and interactive semantics follow-up

- Added `docs/ui-research/FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md`, with all 29 observations mapped to active composables/source components and an explicit source-status label (present, partial or not accepted). This is not screenshot fidelity approval.
- Locked the distinct visual systems: Milky Opal vault enclosure; neutral Liquid Glass navigation/control system; FAV photo-plus-gradient composition; separate Blue System Core. The source comments and procedural components retain the same distinction. Do not blend them.
- Exact FAV archive name is `RefImg/fav.jpeg`; older analysis notes conflict on numeric index 09 vs 19. Filename is authoritative until the archive manifest is reconciled.
- Source mapping: `FolioDigitalVault3D.kt` (opal shell, radial door/iris, compute bays, separate Blue Core); `FolioNaturalAtmosphere.kt` (RAM-only bounded photo loader); Root route photo selection + `PageThemeAtmosphere` gradient + neutral `GlassNavigationSurface`; `FolioProtectedReader.kt` (matte page canvas).
- Accessibility source change: role-selection cards now explicitly expose `Role.Button`; adaptive navigation exposes `Role.Tab` and selected state, and visible navigation labels are not duplicated by icon descriptions; Owner Profile's Security link exposes `Role.Button`. Navigation minimum height remains 48 dp. This is source semantics only, not TalkBack acceptance.
- The current Liquid Glass source is translucent Compose fill/highlights/press sheen; there is no source evidence here for actual live backdrop refraction/blur. FAV gradient and Milky Opal material fidelity likewise remain pending rendered calibration.
- Runtime/verification freeze unchanged. No compile, tests, CI, APK, screenshots, TalkBack, GPU profile, deployment or migration.


## 11 December 2026 — form IME and navigation-role follow-up

- Owner passphrase and Recipient activation fields now set `ImeAction.Done` and route keyboard submission to the same `OwnerViewModel.signIn()` / `RecipientViewModel.activateDevice()` methods as their visible buttons. ViewModel guards remain authoritative.
- Custom role-selection cards expose `Role.Button`; adaptive workspace destinations expose `Role.Tab` and their selected state; visible tab text is the accessible name when shown, and the icon description supplies the name only when the visual label is hidden.
- Owner Profile's Security navigation row exposes `Role.Button` and a 48 dp minimum height.
- The active Reader source uses labelled IconButtons for close/zoom/bedtime/break/Lamp, a zoom Slider with content/state description, a polite live region for current page, page-specific loading descriptions, protected page image descriptions and page-specific retry.
- No explicit custom focus traversal order has yet been implemented; Compose's layout/semantics order is source-default. Keyboard IME submission is wired for the two authentication forms, but hardware-keyboard focus traversal and actual TalkBack order remain runtime checks.
- These are source-semantic improvements only; no build, test, accessibility scanner, TalkBack or device acceptance was run.
- Current Root blob after form IME action: `4b8651f1b85f73b7754979b293614496ae4ddad5`; prior semantic-role Root blob `a51a9eaea867452925d261bd5b6b4d0dfdf33e6d`; Owner Profile blob `c4568b4c4f9371456287c897df31038b8f2d6b2d`.


## 11 December 2026 — messaging selectors, credential keyboard flow and interaction-target audit

- Wide-screen Owner conversation selector rows now have a 56 dp minimum height and expose Button role, selected state and selected/open state description.
- Wide-screen Recipient document-conversation selector rows now have the same minimum target and accessible selected state.
- Owner credential rotation fields now use IME Next for the current passphrase and IME Done for the new passphrase; Done calls the existing `rotateCredential()` ViewModel action. The visible rotate button remains and ViewModel validation/busy guards are unchanged.
- Final custom-`clickable` source pass of the active Root/Profile/Security/Reader files found only the role-selection card, workspace tab item, Profile Security row and the two wide-screen messaging selectors. Each custom path now has an explicit semantic role and where applicable selected state; no custom clickable modifier remains in the Security or Reader source. Material buttons, TextButtons, IconButtons, Switches, Sliders and dialogs retain their framework controls.
- The Owner documents Switch exposes a title-specific content description and Enabled/Disabled state description. Owner document delete/folder delete, renewal decisions, chat-report decisions, session revocation and ban/reset actions use explicit AlertDialog confirm/cancel controls. Recipient local-unlink uses an explicit confirmation warning that local removal does not revoke server access.
- Reader source uses labelled close/zoom/bedtime/break/Lamp IconButtons, a zoom slider content/state description, polite current-page and page-error announcements, and page-specific image/loading descriptions and retry. Protected page stream remains a continuous vertical LazyColumn.
- Source references after this pass: Root blob `af12d87372c7da69260e33f6a095cf54606cddbe`; OwnerSecurityScreen blob `81b23b1c4fd9cde3b14d39188268fae0ac2cc060`; OwnerProfileScreen blob `c4568b4c4f9371456287c897df31038b8f2d6b2d`; Reader blob `d71c0e4cd1c711517e4826b2a333f2d398bcfdf8`.
- No custom focus-requester ordering has been authored. Hardware-keyboard traversal and TalkBack order/announcement remain runtime checks. All findings are source-only; no compiler, test, accessibility scanner or device acceptance was run.


## 11 December 2026 — Reader compact controls, reduced motion and heading semantics

- Protected Reader toolbar now uses two rows below 600 dp: document title/page count on the first row and five named IconButton actions on the second. At widths below 264 dp (for example, a narrow fold-pane or split-screen width), actions split into 3+2 controls rather than overflow. At 600 dp and above, controls remain in one row. All callbacks invoke the same existing zoom/bedtime/break/Lamp state changes.
- The Reader's continuous vertical page stream remains unchanged. The matte PDF canvas, page-specific loading/error/retry, privacy veil and 128 dp lamp-header drawing clip remain unchanged; the compact toolbar is placed above the reader viewport rather than over the PDF page.
- Root role transitions now check `ValueAnimator.areAnimatorsEnabled()`: enabled animations use a short fade-in/fade-out; when the system animation setting is disabled the transition uses `EnterTransition.None` / `ExitTransition.None`. Vault reveal/camera approach and Reader Lamp already had explicit system-animation checks. Compose press sheen and scroll animations continue to use Compose's animation-duration scale.
- Owner create-folder and rename-folder inputs now use IME Done to call their existing ViewModel methods. The folder rename button is also disabled while the name is blank or folder action is busy. Authentication fields and credential rotation retain their Done/Next paths. Multiline Owner/Recipient message and note fields keep newline-capable default IME behavior.
- Added heading semantics to primary Welcome/Owner/Recipient screen headings, Owner Profile, Owner Security and the current Reader document title. Reusable EmptyState titles already expose heading semantics; InlineNotice uses a polite live region. Primary screen-level headings now support TalkBack heading navigation in source.
- Source inspection of MainActivity confirms edge-to-edge layout, lifecycle-aware state collection, sensitive-window `FLAG_SECURE` while credentials/codes/viewer privacy require it, and Recipient privacy-veil callbacks on focus loss/gain and lifecycle pause/resume.
- Root/Profile/Security/Reader custom clickable surfaces now all expose roles; workspace tabs expose selected state, wide chat selectors expose selected/open descriptions and at least 56 dp height, Profile Security row has 48 dp minimum height, and standard Material IconButtons/Switches/Sliders remain framework controls.
- Remaining: no explicit `FocusRequester` traversal chain has been authored. Hardware keyboard focus order, dynamic type at 1.5×/2.0×, TalkBack heading order/announcements, compact split-screen Reader screenshots, fold posture transitions while Reader is open, backdrop contrast on real photo crops and animator-scale changes while app is running require rendered/device acceptance.
- Latest source blobs: Root `ac05ad7ac755a64c6343619a7f9d35a45e151b14`; Reader `ca8be8ea40c0091d9d7523331688516deb4caf7d`; Owner Profile `8124bf8c3d88c8555e0d00301ab23d454f9ca8a2`; Owner Security `c9f329477344bf060a4c7f2585e91e1f6d2d11cf`; MainActivity `6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67`.
- No Gradle compile/build, lint, backend/Android tests, CI, APK, screenshot, TalkBack, GPU profile, install, deployment or migration was run. All changes remain source-only and verification is frozen.


## 11 December 2026 — Reader fold posture and safe-viewport correction

- The protected Reader previously bypassed `AdaptiveWorkspaceNavigation`; it now observes the same separating `FoldingFeature` posture stream through `rememberFolioWindowPosture()` and computes the hinge relative to its own `positionInWindow()`.
- Vertical Book posture: the Reader is placed entirely within whichever left/right display pane offers more width, with explicit 8–12 dp clearance from the hinge. A pane must meet the current source minimum (240 dp width and 360 dp height) to host the Reader.
- Horizontal Tabletop posture: the Reader is placed wholly in whichever upper/lower pane has more usable height; upper/lower sizes and hinge gutter are clamped to the actual Reader viewport. The unused pane remains clear.
- If the selected pane is too small, the posture notice is rendered in the larger visible pane with a **Close reader** action. Android System Back also closes the protected Reader while it is open. This avoids trapping the Recipient on a fold posture that cannot host the document.
- RecipientWorkspace no longer applies its normal workspace insets/header while Reader is open. The Reader itself owns status/navigation safe insets; its controls/title are not duplicated by a second “Recipient vault” header. This also restores the full available Reader viewport for fold calculations.
- Compact Reader toolbar and narrow-pane 3+2 fallback remain in place. The page stream remains one continuous vertical LazyColumn inside the selected pane; no Previous/Next or page-jump controls were introduced.
- Latest source blobs: Reader `abccbd03d7e85007e168eb4db6720f57e4816686`; Root `890abfc15b357c19f66dfc8f2da6540df42c27b9`.
- Source-only: actual fold sensor reports, OEM coordinate rounding, Book/Tabletop posture transitions during an open document, system-bar behavior on real foldables, and pane threshold calibration are not device-tested. No compile/build/tests/CI/APK/screenshot/TalkBack/deployment/migration was performed.


## 11 December 2026 — Messenger alignment, fixed-server welcome gap and final fold reconciliation

### Messenger source addition

- The live branch contains a shared `MessengerMessageBubble` used by both Owner and Recipient timelines. It aligns the current role's messages to the right and peer messages to the left, bounds each bubble to 88% width / 560 dp, displays “You” for the current role, retains sender/time/body/moderation status/Seen receipt, and keeps Recipient-only message reporting. Commit: `84a08efdde507fbf6b62cec8fa15fc49d75e8372`; Root blob now `6c7c011f5ea44401e9738b72f9fead6439099f02`.
- This is a source presentation improvement, not runtime Messenger acceptance or audio-messaging implementation. The backend schema remains text-only; do not invent audio upload limits or retention.

### User-source server URL entry — source implementation added; runtime acceptance pending

- The user-source vault sequence requires the distant inactive vault to remain visible while the user enters an HTTPS server address. The active `WelcomeVault` now presents an editable HTTPS server-origin field, explicit **Connect to vault** action, validation/error feedback and URI keyboard submission. A successful health response is required before the 2.6-second camera approach and role selection. The user can return through **Change server URL**.
- `OwnerViewModel` now holds a transient URL draft, validates/normalizes it through `VaultRepository.currentServerUrlOrDefault`, persists the confirmed origin, calls the health endpoint and clears host-specific Owner state when the origin changes. Startup no longer silently performs health-check and camera approach before the user has confirmed the current URL.
- URL policy: HTTPS is mandatory for remote hosts; HTTP is allowed only for the explicit local-development hosts (10.0.2.2, 127.0.0.1 and localhost). URL credentials, query, fragment, API path suffixes and invalid ports are rejected. Existing Android Network Security Config already has cleartext exceptions only for the named local-development hosts.
- On endpoint change, any active PDF upload blocks the change. The in-memory Owner session is detached before the new endpoint is saved; a best-effort logout uses the captured old token against the previous URL, never the new host. The Owner must sign in again to the new server.
- `RecipientViewModel` receives the selected endpoint for new activation. Each already-persisted Recipient grant keeps its original `binding.serverUrl`; switching the current endpoint does not rewrite existing bindings or send their credentials to a different host.
- Source commits: `ce38059970545326d470a7087ccaf25d8cb59655`, `2d3bb1e874f9e76693eab8337fd8c095db2eb7db`, `0ce963761b4840eee2a8b8e77529a3da764fdf1c`, `369198410af716e580b3822b1137e214dec9f1c6`, `787adcd22be9859d74845e7d8b56db1e199ab9d9`, `4ce5d995740f4c6c30567d30c7b8336bd91ed20d`, `ce38059970545326d470a7087ccaf25d8cb59655`.
- Added `VaultServerUrlValidationTest.kt` with five Robolectric/JUnit source cases for HTTPS normalization, local-only HTTP, rejection of remote HTTP/unsupported schemes, credentials/query/fragment/API-path and invalid host/port. Tests are not run.
- Follow-up source cleanup: removed a stale duplicate Owner health-check method body that remained after the first refactor (commit `db7918fa06de412874bb6f8d3bafd395917eb9ae`), and consolidated duplicated URL rejection checks in the repository validator (commit `784b390f83480799d95f10876fa3b9eb1b79a475`).
- Evidence boundary: the Welcome URL stage is now present at source level, but it has not been compiled, run, exercised against two real staging servers, or verified through app restart, endpoint switch, old-session remote revocation, active upload, and pre-existing multi-server grants. Do not mark runtime acceptance complete.

### Photo and glass contrast source observations

- `FolioNaturalPhotoBackground` decodes only approved HTTPS URLs, disallows redirects, bounds download to 12 MiB, bounds decode edge to 1600 px, uses RAM-only bitmap state and recycles on disposal. Its alpha comes from the selected route in Root (e.g. welcome 0.40, authentication 0.46, ordinary FAV workspace 0.40–0.42, Messenger 0.22).
- `PageThemeAtmosphere` overlays route-specific localized gradients above the photo. `StableSurface` uses the opaque Material surface for durable text/forms; `GlassNavigationSurface` uses 0.62–0.82 surface alpha for bounded navigation/control surfaces. PDF Reader is explicitly excluded from the photo background and keeps its matte page canvas.
- These alpha/surface values are source properties, not a contrast ratio over actual downloaded crop pixels. Text contrast under all photos, gradients, display brightness and 2.0× font scale remains a rendered acceptance item.

### Fold-aware Reader final source state

- Reader owns fold-posture observation; vertical Book chooses the wider pane, horizontal Tabletop chooses the taller pane. Bounds/gutter clamp to the actual Reader viewport. If insufficient, the larger visible pane displays a posture message with Close Reader; System Back also closes Reader.
- Recipient workspace suppresses its standard header and its own safe-area padding while Reader is open; Reader applies the insets once. This prevents a duplicate title/back row and avoids drawing protected content or controls through a known separating hinge.
- Latest blobs: Root `6c7c011f5ea44401e9738b72f9fead6439099f02`; Reader `abccbd03d7e85007e168eb4db6720f57e4816686`; Repository `26a9ae52adb00b80b6d5d260c0ae12a0ea5c3d8f`; Natural photo loader `1ae79b197c6134c9b67f53f042d0b03efbf4b4c4`.

### Gate 3 workflow and current run state

- Workflow `.github/workflows/ui-acceptance.yml` now starts Android/backend jobs only on manual dispatch with the corresponding input enabled or a deliberately tagged `[gate3]` push. Normal branch pushes can still create a workflow-run shell but should leave validation jobs skipped.
- Current exact-head push run #413 (`48793919648`) on `c0745ab972f078bb365d82b3117c15e121493346` is pending with **zero jobs returned**; combined status collection is empty. No Android/backend validation job was executed. A pending run shell is not a pass.
- The prior current-head run #408 is recorded in the master checkpoint; earlier run #396 concluded cancelled. Do not treat any of these as a successful Gate 3 verification.
- No Gradle compile/build, lint, backend/Android tests, CI validation job, APK, screenshot, TalkBack, GPU profile, install, deployment or migration was performed in this continuation.


## 11 December 2026 — Messenger IME and confirmation-heading semantics

- Owner and Recipient accepted-conversation composers expose the visible/accessibility label **Message**, retain the “Write a message” prompt, and use IME Send to call the same guarded ViewModel method as their visible Send button. Busy, blank, closed or blocked conversations do not send via the keyboard callback.
- Recipient's opening-message/request composer now has IME Send calling the same Recipient-only `startChatRequest(binding, draft)` method as the visible Send chat request button. Recipient remains the only party that creates the request; Owner remains the only party that accepts/rejects.
- Confirmation-dialog titles are now marked as semantic headings across Owner permanent PDF deletion, folder deletion, renewal approve/decline, chat-report review, Recipient local unlink, Owner device/document/global-ban and Owner all-session/sign-out dialogs. Existing Confirm/Cancel labels and explanatory scope text are unchanged.
- Latest active Root blob `d30dd0f24bfe13bc822c8aad6d51d8ec2146810e`; OwnerSecurityScreen blob `ad74229db16f9d899068ea3c9a86ee07ba799b4f`.
- Exact head during the source check: `d8d818d51d7ec6730e6212c6650bac1bfa9f0658`; PR #8 remained open/draft/unmerged. Gate 3 push run #421 (`48794957158`) completed **skipped**, no jobs ran, and combined status list was empty. This is not a passing validation result.
- No compile/build, lint, test, TalkBack, accessibility scanner, keyboard session, screenshot, APK, deployment or migration was performed. The IME and semantics changes remain source-only.

## 11 December 2026 — endpoint persistence regression source and Owner health-path repair

- Added `app/src/test/java/com/example/data/VaultServerUrlPersistenceTest.kt` (commit `558dda7d2a7c682f2eafeb9d5a49f1d7951bc01d`). It creates an existing Recipient binding with an original server origin, saves a different current server selection, then asserts that the selected origin is restored by `loadSavedServerUrl()` while `loadBindings()` preserves the grant's original `serverUrl`. The test uses a test-only BindingCipher and does not execute a network request.
- The server-origin validation unit source remains in `VaultServerUrlValidationTest.kt` (commit `a597624205217b2b5e89c5d80b3c1c36eebfa4cf`); neither test file has been executed.
- A stale duplicate portion of the previous `OwnerViewModel.checkServiceHealth` implementation was found below the new `checkServiceHealth() = connectToServer()` wrapper. It was removed in commit `db7918fa06de412874bb6f8d3bafd395917eb9ae`. Live source read-back confirms the stale body is gone and only one `uploadPdfBatch` declaration remains.
- Duplicate userinfo/query/fragment/path rejection branches in `VaultRepository.currentServerUrlOrDefault` were consolidated in commit `784b390f83480799d95f10876fa3b9eb1b79a475`.
- Source read-back confirms the new Welcome URL field, Connect/Change actions, owner URL draft/connection method, Recipient selected URL update, old-session detach/logout path, preserved per-grant server endpoints, consolidated validator and both regression test source files.
- Current verification boundary is unchanged: no Gradle compile/build, lint, JUnit/Robolectric test, backend test, CI validation job, APK, emulator screenshot, TalkBack, keyboard/IME session, staging request, database migration, deployment, physical-device acceptance or security assessment was run. The exact-head workflow remains skipped under the gate guard; skipped is not passed.

## 11 December 2026 — current Welcome instrumentation and screenshot collector source

- Restored a current-presentation instrumentation test at `app/src/androidTest/java/com/example/FolioVaultWelcomeInstrumentedTest.kt` (commit `743ef8c5c578be49ba2f4e515ffa6c50f7ed2e5b`). The test launches `MainActivity`, waits for the Welcome HTTPS URL form, asserts Connect exists while Owner/Recipient workspace choices are still absent, edits the URL field to a test origin without submitting a network request, and writes a PNG screenshot to the target app's private `filesDir/ui-acceptance/welcome-api36.png`.
- Added a stable semantics test tag to the Welcome server-origin field (Root commit `245343f8f395c7ff7475218c24af1e906905710c`); the instrumentation test uses it to verify text editing.
- Updated `.github/scripts/android-emulator-validation.sh` (commit `56649250a4a2b07a973287773d9041525955501b`) to derive the debug application ID from `app/build.gradle.kts`, retrieve the screenshot through `adb exec-out run-as <applicationId> cat files/ui-acceptance/welcome-api36.png`, and retain structural PNG/CRC validation. It no longer reads a hard-coded public Downloads path or duplicates the package ID.
- This restores meaningful instrumentation source after the prior legacy instrumented test files were deleted. The test, screenshot creation, app-private `run-as` extraction and emulator workflow have not been executed. No current-head Gradle build, lint, test, CI job, screenshot, APK, install or runtime acceptance is claimed.

## 11 December 2026 — explicit focus transitions in sequential forms

- `OwnerSecurityScreen.kt` now creates a remembered `FocusRequester` for the New passphrase field. The Current passphrase field's IME Next action requests focus on that exact field; New passphrase keeps IME Done and the existing guarded credential-rotation action. Source commit: `cfa5d97573673c84f243579e128c24f67fc3a000`.
- `FolioVaultRoot.kt` Owner Library now gives Recipient name / label IME Next and requests focus on the Private note field. The note remains multiline; Enter continues to insert a newline rather than submit an upload. Source commit: `696fec684f278e642c72c85c1edbd91a1fab741c`.
- This adds explicit focus handoff for the two active multi-field sequential forms. It does not establish a fully authored global focus order for every dialog/navigation/fold posture. Hardware-keyboard traversal, soft-keyboard Next behavior, TalkBack announcements, 1.5×/2× font scale and focus restoration remain runtime acceptance items.
- No compile, build, lint, unit/Robolectric/instrumentation test, keyboard session, screenshot or device acceptance was run.


## 11 December 2026 — Welcome-stage keyboard reachability source correction

- The Welcome server-origin/role stage now applies `imePadding()` on its full-screen overlay and places the central stage in a weighted vertical-scroll viewport. MainActivity's manifest declares `android:windowSoftInputMode="adjustResize"` for the edge-to-edge window. This closes the source-level compact-height/IME reachability path for the URL editor and Connect action. The stage is tagged `welcome-stage-scroll`.
- `FolioVaultWelcomeInstrumentedTest` now asserts the stage exists and calls `performScrollTo()` on **Connect to vault**, then checks that action is displayed. The test also retains its server-entry-before-role-selection checks and display-level screenshot capture source.
- Commits: `13bda7667f981accc32790886de483cff48e0372`, `b8f6533065595cd2bc99270282dfeb942c14abcb`, and `8f4d51fdeeaf4f8e1aa98321681866e92e7dcc7c`.
- This is a source-level correction only. No compile, emulator execution, IME rendering, font-scale, TalkBack or screenshot review was performed.


## 11 December 2026 — material-system separation audit correction

- The earlier intermediate pearlescent navigation pass is explicitly superseded. Current active `GlassNavigationSurface` source uses a neutral/cool Liquid Glass treatment with translucent cool fill, white/cool sheen, soft cool reflection and procedural droplet-like highlight marks; it does not use Milky Opal's pink/lavender iridescence.
- `FolioDigitalVault3D.kt` continues to identify the outer frosted vault shell and hinged door as Milky Opal. `FolioNaturalAtmosphere.kt` remains a distinct natural-image/background treatment; the FAV photo-plus-gradient composition is not the Liquid Glass material itself. The Blue System Core remains a separate vault interior object.
- The visible highlight marks remain stylized procedural drawing. The source does not establish actual backdrop refraction, live background blur or physical droplet geometry. Those remain calibration/implementation work, not accepted features.


---

## 9. 11 December 2026 — current-head ViewModel action closure and breakpoint reconciliation

### Exact source call-site audit

At PR head e941eaf72c9a95e6a67aff2ba44e396e1a446d5c, the active source was re-fetched from GitHub. The caller corpus included MainActivity.kt, FolioVaultRoot.kt, FolioProtectedReader.kt, OwnerProfileScreen.kt and OwnerSecurityScreen.kt, alongside both ViewModels.

Result: all 39 public OwnerViewModel actions and all 24 public RecipientViewModel actions have corresponding active call sites. The six names highlighted in an older scan were not six missing actions: several no longer exist under those names, one is a private internal helper, and one conflicts with the deliberate continuous-reader contract. The corrected names and their reasons are recorded in Section 15 of the current ViewModel/UI action matrix.

Important distinctions:
- MainActivity.kt invokes onViewerPausedOrBackgrounded and onViewerResumed from lifecycle and window-focus callbacks.
- OwnerSecurityScreen.kt invokes device revoke, document ban, global device ban, credential rotation, revoke-all-sessions and chat-policy reset methods.
- FolioProtectedReader.kt invokes visible-page marking and page-specific retry; the internal requestViewerPage performs page fetch/prefetch.
- FolioVaultRoot.kt owns Welcome origin connection, Owner workspace, upload/folder/document, activity/renewal, chat and Recipient library/activation call sites.
- onCleared() is a framework lifecycle override and is not counted as a user-facing action.

### Current adaptive breakpoints confirmed in source

- Owner/Recipient conversation split-pane threshold: 700.dp of available content width after the navigation region.
- Standard navigation rail width: 132.dp below 840.dp; 220.dp at/above 840.dp, with labels at the expanded threshold.
- Separating vertical Book posture requires at least 600.dp width and 520.dp height and keeps navigation/content on separate hinge-safe panes.
- Separating horizontal Tabletop posture requires at least 480.dp width and 600.dp height; an alternate geometry fallback keeps panes on separate sides of the hinge.
- These are source thresholds, not a claim of rendered or physical-fold acceptance.

### Additional verified source observations

- Welcome server URL uses KeyboardType.Uri with ImeAction.Go; IME Go calls the same health-confirmed connectToServer action as the visible Connect button. The URL stage uses a scrollable weighted viewport, imePadding(), and a dedicated semantics test tag. Runtime IME behavior remains unverified.
- MainActivity preserves Keystore-backed device key and encrypted binding store, RAM-only token vault, conditional FLAG_SECURE, and lifecycle/window-focus Reader privacy callbacks.
- Focus-specific source exists for upload note sequencing and Owner credential-rotation sequencing; no explicit app-wide custom FocusRequester order is authored. Default Compose semantics/focus order still requires hardware-keyboard and TalkBack runtime review.
- The reviewed critical UI source files contain no TODO, FIXME, NotImplementedError, empty onClick = {} or empty onValueChange = {} markers. This narrow marker scan is not a substitute for complete semantic review.

### Remaining Gate 2 work

- Complete route × state × action review (including stale, revoked, expired, retry, concurrent update, low-memory and permission-denied transitions) and reconcile every current composable against the reference map.
- Review all screens at compact heights, landscape and high font scales; standard sp usage scales, but actual clipping/overflow cannot be accepted without rendered checks.
- Complete keyboard traversal/focus restoration, TalkBack order, contrast over the licensed nature-photo crops, reduced-motion lifecycle paths and 48 dp/touch-target review.
- Complete current-source per-reference reconciliation and later rendered comparison. Partial source mappings such as the missing separate crystalline shield emblem or the exact nature-gradient/crop fidelity must be treated as intentional source gaps or visual-reference inspiration only after a documented decision; do not invent unrelated UI features.
- True Liquid Glass backdrop blur/refraction and physical optical distortion remain unimplemented/unaccepted. Existing procedural highlights are not equivalent.
- Do not run Gradle/build/tests/CI/APK while the UI source milestone is still open.

This is source inspection/documentation only. No build, lint, tests, screenshot rendering, TalkBack session, physical device, API request, migration or deployment was run.


---

## 10. 11 December 2026 — Recipient preparation retry and access-ban source correction

### Defects identified in the current Recipient state flow

1. A failed preparation status, cancelled preparation status or thrown preparation exception left `isPreparingDocument=true` while also setting `preparationError`. The active `RecipientPreparation` screen enables **Retry preparation** only when `!isPreparingDocument`, so the retry action was disabled in terminal-error states. The user could only press Stop waiting to clear the active flag before retrying.
2. Preparation status/retry HTTP failures could contain authorization outcomes from the server's device/document policy gate, but some were rendered as ordinary preparation errors rather than being routed through the existing `handleVaultFailure` logic.
3. The protected page-fetch failure branch treated `DEVICE_REVOKED` and `DOCUMENT_DISABLED` as access-boundary failures, but omitted `DEVICE_POLICY_BANNED` and `DOCUMENT_GRANT_BANNED`. Those omitted cases could remain as a page error inside an open Reader instead of immediately applying the distinct app-wide or per-document access response.

### Source correction

- Current `RecipientViewModel.kt` change commit: `f9a2522244c260fff2cdf447953bcefffabd0253`; resulting blob `00ec80e58ea86eb69f82b6c9e0ada91a21f13f9a`.
- Terminal preparation failure states now set `isPreparingDocument=false` while retaining `preparingBinding` and `preparationError`. Root still routes to the preparation panel when an error and binding are present; the retry control therefore becomes reachable, while active polling remains non-retryable.
- Preparation status and retry failures with `DEVICE_POLICY_BANNED`, `DEVICE_REVOKED`, `DOCUMENT_GRANT_BANNED`, `DOCUMENT_DISABLED` or `PREPARATION_GRANT_INACTIVE` now invoke `handleVaultFailure` after releasing the loading state.
- Page retrieval now closes the Reader, purges the protected bitmap cache and calls `handleVaultFailure` for global device ban, per-document grant ban, revocation, document disable or preparation-inactive outcomes.
- `handleVaultFailure` includes `PREPARATION_GRANT_INACTIVE` in its single-grant restriction branch. Existing separation is preserved: `DEVICE_POLICY_BANNED` still clears the affected key's grant tokens and displays `GlobalDeviceBanned`; document/grant restrictions clear only that grant's RAM token and leave unrelated bound documents accessible.

### Static read-back

- Commit diff was read back from GitHub. All eight targeted replacements are visible in the exact commit patch.
- Re-fetched current branch source at blob `00ec80e58ea86eb69f82b6c9e0ada91a21f13f9a` and checked for the terminal-state flag, preparation status/retry authorization dispatch, page-fetch ban classification and per-grant inactive handling.
- This is source read-back only. No Kotlin build, lint, unit/Robolectric/instrumentation test, emulator, screenshot, device or backend runtime test was performed.

### Remaining verification

- Confirm at Gate 3 that a failed preparation shows a working Retry control, a second retry failure remains retryable when permitted by server quota, document-specific ban closes only that Reader/grant and unrelated documents remain usable, and device-wide ban exits the Reader and blocks the whole FolioVault app.
- The retry endpoint's server-enforced retry limit remains authoritative; a UI retry button cannot bypass server rate/quota policy.

---

## 11 December 2026 — Owner session-operation isolation and Recipient chat grant guards

### Task and exact source scope

Continued the active Gate 2 route × state × action audit from the then-current branch head `4374af19adb0aea61410ca52357dc5aa7f3bc4a6`. This was a source-only security/lifecycle correction; Gate 3 remained closed.

### Owner session and request-lifecycle corrections

- `OwnerViewModel.kt` now owns an authenticated-operation child `CoroutineScope` backed by a `SupervisorJob` parented to `viewModelScope`. The session-restoration coroutine, sign-in, server health/origin flow, explicit sign-out and 24-hour expiry timer intentionally remain under the ViewModel lifetime; authenticated workspace API requests and the shared Owner chat operation now run in the cancellable child scope.
- `cancelOwnerOperations()` invalidates that child scope and creates a fresh scope for a later Owner session. It also zeroes the currently held upload byte buffer, drops pending upload-source closures and associated Recipient/note/folder metadata, and detaches the tracked chat operation.
- The authenticated operation scope is invalidated on server-origin change, successful revoke-all, explicit sign-out, Owner session-expired/revoked/credential-revoked handling and ViewModel teardown.
- Session failure now clears Owner-private UI state before cancellation: documents/folders/storage, generated and folder-assignment codes, renewal/activity data, chat timelines/reports, credential inputs, upload progress and session expiry are removed. Sign-in remains busy/disabled until best-effort `repository.ownerLogout()` completes its local RAM-token clear; only then is sign-in re-enabled. This closes the local-token-cleanup versus immediate reauthentication race.
- Successful revoke-all also clears renewal/activity collections and upload presentation state, not only the main document/chat collections.

### Recipient grant-bound chat response corrections

- `RecipientViewModel.kt` now checks the active `chatBindingDeviceId` before applying every chat result/error for timeline load, opening chat request, message send, message report and conversation lifecycle/reload.
- The Send loading-state mutation is grant-guarded as well as its eventual response. Report, lifecycle and timeline exception paths are guarded too.
- `clearChatState()` continues to cancel the active chat operation and null the binding identity. The active Root grant-selection call sites invoke this cleanup before loading a different document conversation; stale results cannot then overwrite the newly selected grant's timeline, busy state, status or error.
- Server-side mutations are still performed only through the existing repository/API path. This UI-state guard does not claim to undo a request already accepted by the server.

### Source commits

- `83a807428e26445afb2c0ffb5b04125533bdaf41` — introduce cancellable Owner authenticated-operation scope and session invalidation.
- `9c87c4ae1a21e6d64852ec101a081cb084f7568f` — keep Owner session restoration under the ViewModel lifetime.
- `e90c071bf92f3a57a64cad50a3e240fc0b1b986a` — add Recipient per-grant chat response guards.
- `f3da5283f914e54a954de7d01a279a21624f4b3a` — guard Recipient chat-load exception state.
- `63a8dff9a717163e15b26518393b7badb8aa5ee0` — guard Recipient send loading state by active grant.
- `b6d5a7090e5599ae5a484fe71b997baebadb2819` — clear remaining Owner activity/renewal/upload state after revoke-all.
- `4374af19adb0aea61410ca52357dc5aa7f3bc4a6` — hold Owner reauthentication until stale local token cleanup completes.

### Static read-back

- Re-fetched OwnerViewModel at blob `0f6528833d71eb7daccdeed0c416a797fc7938aa`; verified that session restoration is back under `viewModelScope`, authenticated workspace calls use the Owner operation scope, and invalidation is connected to origin change, revoke-all, sign-out, session failure and `onCleared()`.
- Re-fetched RecipientViewModel at blob `8a0a80355fc17cfe75755d772b7640d592e713bc`; reviewed each of the five grant-bound chat paths and all associated result/error branches.
- Re-fetched FolioVaultRoot at blob `84baab0a7f77605022df0cdb6764fb67f60d6d91`; confirmed the grant-selection UI clears chat state before loading the selected binding's conversation.
- The Repository logout source clears the in-memory Owner token before awaiting remote logout confirmation. The ViewModel now prevents reauthentication until this local cleanup phase has completed.

### Exact-head workflow evidence and verification boundary

- Exact head at the source-checkpoint read: `4374af19adb0aea61410ca52357dc5aa7f3bc4a6`.
- Pull-request-event workflow run list: empty.
- Push workflow run `#497` (`48831013232`) completed **skipped**. Both `Backend security, API and migration validation` and `Android lint, Robolectric, emulator and debug APK` jobs were skipped.
- Combined commit statuses: empty. Neither skipped jobs nor an empty status collection are a passing validation.
- No Gradle/Kotlin compile/build, lint, unit/Robolectric/UI/instrumentation test, backend runtime/API test, emulator render, screenshot review, TalkBack, APK assembly, installation, migration, deployment, physical-device acceptance or enterprise security assessment was run.

### Remaining Gate 2 work and next task

- Continue the Recipient expiry/revocation/lost-key/local-binding-save-failure lifecycle review across the Repository, ViewModel and Root screens; verify source handling for encrypted binding reload failures, Keystore-key loss/recovery, token renewal and stale responses from notification/page/preparation work.
- Reconcile Loading/Empty/Error/Retry/Revoked/Disabled states against actual server-backed state and preserve the separate global-device-ban versus document-only-ban behavior.
- Then finish remaining compact/landscape/fold, 2× text scaling, touch-target, keyboard/focus/TalkBack, photographic-background contrast/reduced-motion source review and the full 29-reference mapping.
- Gate 3 build/tests/CI/APK remain frozen until the complete UI source milestone and reference reconciliation are done.


---

## 11 December 2026 — Recipient local-key loss, expiry and authorization-boundary correction

### Confirmed source issue

The AES-GCM binding decrypt path used `getOrCreateKey()`. A missing encryption-key alias could therefore be silently regenerated during a decrypt attempt, which cannot authenticate the prior ciphertext. Device signing failures also did not clearly distinguish a missing/permanently invalidated local device key from an ordinary transient signing error. Recipient notification/Messenger authorization failures did not all use the common app-wide/document-only state handler.

### Source changes and exact commits

- `ee01608cfe462d55d5c43f7906af73768aa6e0af` — `DeviceKeyManager.kt`: typed missing/unrecoverable/permanently-invalidated device signing key exception; sign-only path no longer creates replacement identities.
- `177728b8b0a07ee2f06b305ddc9971b39a94dac6` — `SecureBindingStore.kt`: typed local AES key loss, decrypt uses existing alias only, explicit local reset can delete encrypted grant payload and AES key only after user confirmation.
- `899ee22d6310c890d5ba14a1aa71335bf5869b44` — `VaultRepository.kt`: typed result translation, Recipient RAM-token clearing, explicit local-only reset including the shared signing-key alias, and failed-renewal expired-token cleanup.
- `2d939c24d812d810abf8556ba12df420ff92d5d2` — `RecipientViewModel.kt`: new `LocalRecoveryRequired` state, initialization/activation handling, reset action and centralized policy-boundary classification.
- `68d64a553445fb2a23c6121101cb5d5ee6341435` — Recipient notification and core Messenger authorization failure dispatch.
- `5ccaa8639fc2eea5d17f6b4e0ee8f4b54a9ece56` — `FolioVaultRoot.kt`: explicit local reset confirmation surface, with clear warning that local reset cannot revoke server grants.
- `ca9f73c4b39c349efd25a1204333ec9be1509bd0` — Messenger lifecycle follow-up timeline authorization failure dispatch.

### Resulting policy behavior in source

- Missing/invalidated AES binding key or missing/permanently unavailable device signing key stops access and shows a dedicated local recovery state. The application does not generate a new key as a transparent replacement for an old device identity.
- Destructive reset is initiated only from the explicit Recipient recovery confirmation. It clears this installation's local encrypted bindings, RAM Recipient tokens, AES-GCM key alias and shared local signing-key alias. It does not revoke server grants or delete Owner PDFs. The Owner must revoke old grants and issue a new activation code.
- `DEVICE_POLICY_BANNED` blocks the affected registered device across FolioVault and clears all Recipient RAM tokens. Document-specific `DEVICE_REVOKED`, `DOCUMENT_GRANT_BANNED`, `DOCUMENT_DISABLED` and `PREPARATION_GRANT_INACTIVE` continue to affect only the selected grant.
- Notification load/read, Messenger timeline/request/send/report/lifecycle and the post-mutation timeline refresh now dispatch these authorization failures through the common policy handler.
- Token expiry remains server-mediated: if the in-memory 24-hour token is no longer valid, the client obtains a new token through the device-key challenge flow; a failed renewal clears the expired RAM token. Tokens are not persisted.

### Current source read-back

- `DeviceKeyManager.kt`: blob `cb0b8a26172a454ff2b7002a60a37dded3eba042`.
- `SecureBindingStore.kt`: blob `bb391deaaef4f9568442b587b57db70c5807525f`; static read-back confirms decrypt requires `getExistingKey()`.
- `VaultRepository.kt`: blob `0515644ba3ddbc40ef3af123273f9aa6a79d3025`.
- `RecipientViewModel.kt`: blob `57b67114a7f0bb1ddc996ce8ccfca5fb11bbbf52`.
- `FolioVaultRoot.kt`: blob `aef81f01184ec03eff582c5c2f9311421e57e17a`.

No build, lint, tests, CI validation, screenshot, emulator, TalkBack, APK, staging API request, migration, deployment, physical-device acceptance or penetration test was run. Gate 3 remains frozen until Gate 2 is complete.

### Open work

- Complete Recipient and Owner route × state × action review for stale responses, concurrent grants, cancellation during reset, local unlink and corrupted ciphertext versus unavailable key.
- Review all compact/landscape/fold states, 2× text scaling, focus traversal, TalkBack, 48dp targets, reduced motion and nature image contrast.
- Complete 29-reference mapping and document any intentional source gap. Liquid Glass true backdrop refraction and physical water-droplet rendering remain unimplemented/unaccepted.


---

## 11 December 2026 — existing Recipient device-key identity preservation and typed local-data recovery

### Defect found

The installation shares one Android Keystore signing-key alias across its saved document grants. The initial local-key recovery work correctly stopped normal request signing when that key was missing, but the add-document activation path still called `getOrCreateDeviceKey()` unconditionally. With old grants still present, that could have created a replacement key under the same alias and made the old server-side grant/device-key pair unusable. Local encrypted-binding corruption also needed its own typed failure instead of being conflated with an absent AES key.

### Current source changes

- `028ae5c5babc8401459659dc51287c193fbb8735` — add `DeviceSigningBackend.getExistingDeviceKey()`; it requires a live existing signing alias and does not generate a replacement.
- `4526659ecd15595bf364c3cfd1505cb79ac04306` — add `LocalBindingDataUnavailableException` to distinguish ciphertext/serialization corruption from missing/unusable AES key.
- `f936138102df8578616c5ba745a80787d42cdc65` — `VaultRepository.activateDevice` now reads the local grants before sending the activation API request. When grants exist, it requires the existing signing key; only a device with no persisted grants can create one. If the old binding list or signing key cannot be verified, activation stops before the server request.
- `bbdad0f2c02f39705675cc0d86fd3b3736c62ffe` — propagate typed local ciphertext/record corruption through current/legacy/migrated binding loads.
- `f1763b0c0d27dbc225b4fdcfdb6307e0f814ba1a` — Recipient startup and activation route the typed data-integrity failure to Local Recovery. A transient local-store read failure remains a non-destructive retryable error.
- `39689de23a5ef3a72a9a53b09a0b5976c7a190f3` — handle `LOCAL_BINDING_SAVE_FAILED` / `LOCAL_METADATA_SAVE_FAILED` explicitly, clear only a RAM token whose encrypted binding could not be saved, add a pre-application notification binding-key guard, and stop a notification result loop once app-wide/local recovery state is entered.
- `ddae7ef67db352283509b59607fff9549e666afe` — reconcile the static Owner/Recipient ViewModel action matrix to 41 Owner and 26 Recipient public methods and map both Welcome endpoint selection and the explicit local reset action.

### State and security invariants

- If any local grant exists, activation must use its existing shared signing key or stop. No transparent replacement key or new activation request is allowed in the missing-key case.
- With no stored grants, the first activation may create the installation key.
- Missing/unusable AES key and corrupted/unverifiable encrypted binding data have separate exception/result types, but both require explicit user-confirmed local recovery before the app returns to activation.
- Generic local DataStore I/O failure does not trigger destructive erasure or send an activation request.
- `LOCAL_BINDING_SAVE_FAILED` clears the affected new/renewed RAM token; `LOCAL_METADATA_SAVE_FAILED` does not claim that the server revoked the still-existing token. Both are visible local-state failures.
- Stale notification work checks the current device-binding-set identity before handling any server result; after app-wide ban or local recovery, the old notification loop returns.
- Global device ban clears all Recipient RAM tokens and blocks the app on that registered device. Document ban/revoke/disable/preparation-inactive remains grant-scoped.

### Current blob read-back

- `DeviceKeyManager.kt`: `bb3543b02c3073d518a8a73683a2d67f678ad89e`.
- `SecureBindingStore.kt`: `ff68b4b5b0b633b07273b2d6452bb9d586ad3fe6`.
- `VaultRepository.kt`: `384ac28a3eaacbb448dec7e6525c55954477f1a0`.
- `RecipientViewModel.kt`: `e401092e6ea8e4ce44cb429d16e21985cb5a50ea`.
- `FolioVaultRoot.kt`: `aef81f01184ec03eff582c5c2f9311421e57e17a`.
- Action matrix: `ed3dcb9ee8b58ab661e977b58a5276496582a18c`.

The source was re-fetched from the branch after each replacement. This does not establish compilation, runtime correctness or device recovery acceptance. No build, lint, test, CI, emulator, screenshot, TalkBack, APK, backend request, migration, deployment, physical acceptance or security assessment was performed. Gate 2 is still open and Gate 3 remains frozen.

### Remaining checks

- Close out all Recipient local persistence error paths, especially cancellation during activation, renewal, unlink and reset; prove no old writer can race with the user-confirmed destructive reset.
- Review page/preparation/notification/chat error and success transitions after an accepted server mutation but failed local reload/save.
- Continue compact/landscape/fold, large type, focus/TalkBack, touch targets, contrast and reduced-motion source review; complete 29-image mapping and material fidelity decisions.


---

## 12. 11 December 2026 — typed local-grant corruption recovery and no-resurrection lifecycle guard

### Current security states and UI routes

The Recipient has two distinct local-recovery states:

- `LocalRecoveryRequired` — the local AES binding key or shared device signing key is missing, permanently invalidated or otherwise unusable.
- `LocalGrantDataUnavailable` — the saved encrypted binding payload cannot be authenticated or decoded. This is not represented as a missing-key incident.

The corresponding Root route and destructive confirmation are separate from ordinary BootstrapFailed/transient storage error. The corruption-specific copy explains that unreadable grant metadata cannot be recovered by reset. Reset remains user-confirmed, local-only and Owner-revocation-dependent.

### Exact source corrections

- `bd91e09f166f1f376419ce1d4da2794081cce73e` — add `LocalGrantDataUnavailable` ViewModel state and send typed corrupt data there rather than the key-loss state.
- `942e616cd94ed700a46afa228137572695c02ab1` — map the typed data-integrity error through activation, renewal and document metadata persistence.
- `9215f0f9d456f82e37d6517dc310f730d998d844` — separate Root copy and destructive confirmation for encrypted-data corruption.
- `984677912883d21a3fe051f930c79f39bd40c913` — route typed local binding read failures from post-activation reload, renewal reload, PDF preparation completion, local unlink and post-revoke reload into the specific recovery state.
- `c140ae3fa8e5558b949da581b51cedb7d33dc00d` — classify only malformed Base64/IV/payload length, GCM authentication/ciphertext and serialization/decoding errors as local-data corruption. DataStore/Keystore/provider errors that are not positively identified as integrity failures remain non-destructive.
- `224386ab24e58f9dbd0895b115e41ea83db4777b` / `50296635441e38c7604cf8cfb51b67f29a7a44cd` — generalize the local reset API while preserving the old store method as a deprecated compatibility wrapper.

### No-resurrection behavior for in-flight work

- `a2ad81ad2231703315bc6b4c48a79c7f6aba61c1` — add `SecureBindingStore.updateExistingBinding()`, which matches server origin, device ID, document ID, key alias and public-key fingerprint before replacing a persisted grant.
- `345db16c9d1bb81ffe271a451d34d63bc09f1b70` — renewal and metadata refresh use the guarded update. If local unlink/reset removed the record, Repository clears the corresponding RAM token and returns `LOCAL_BINDING_RECORD_REMOVED` instead of recreating the grant.
- `f60ed8fba7ea1e2321b7c105955ec69474c4aea5` — track notification-read mutation jobs; cancel and join active page, preparation, notification refresh/read mutation and chat work before destructive local reset; clear Recipient RAM tokens before and after the join; purge protected page memory; then reset local encrypted data and both local Keystore aliases. The same change routes the removed-record result into a reload of the remaining grants.
- `7c7e0322fcb3e0fc8dccfd612aaffccd994660cf`, `1d3fef38e9aae4abeede38b3879ffac2b30f7349` and `7b05e8ed606074b6dba5270360bb256c3569f968` — align Repository, ViewModel and Root reset action names with the combined key-loss/corrupt-data recovery semantics.

### Exact current source blobs

- `SecureBindingStore.kt`: `83db64b287eb00be35e8fa2341fd5de71449ba2f`.
- `VaultRepository.kt`: `5cd3f2723a1238ee87ef23725dcf885f5f274d9a`.
- `RecipientViewModel.kt`: `162aaab29bf31bde346bd02902a55bffd0f7b6c7`.
- `FolioVaultRoot.kt`: `74b42b4b698902dd543acea9281b8ade3bb56f4d`.
- `DeviceKeyManager.kt`: `bb3543b02c3073d518a8a73683a2d67f678ad89e`.

The source-level contract is: only activation may add a grant; renewal/metadata refresh can only update the exact existing binding; a delayed response after unlink cannot resurrect it. A destructive local reset is explicit and quiesces tracked work before removing encrypted records and aliases. Neither operation revokes server grants or deletes Owner PDFs.

### Verification boundary and remaining checks

Static GitHub read-back only. No build, compile, lint, unit/Robolectric/instrumentation tests, backend tests, CI, emulator, screenshot, TalkBack, APK, staging request, migration, deployment, physical-device acceptance or security review was run. The remaining source work includes reset and activation/renewal cancellation interleavings not covered by the tracked-job list, Owner/Recipient session expiry/renewal, full route × state × action audit, responsive/accessibility review and the 29-reference map. Gate 2 remains in progress; Gate 3 remains frozen.


---

## 13. 11 December 2026 — persistent recovery-pending marker and cold-start fail-closed routing

### Source behavior

A user-confirmed local recovery is a multi-step operation. The app now persists `recipient_local_recovery_pending_v1` before removing local encrypted grants or either Keystore key. Its value distinguishes `KEY_UNAVAILABLE`, `DATA_UNAVAILABLE` and `UNKNOWN`.

- `aba04761888f2878df6bd862810b84f94427b912` — Store adds marker write/read/clear APIs and the typed pending-reason enum.
- `db8dfff3cec1bfdf02abb2d267a79300f3d1fef5` — Repository marker-aware reset: marker write first; then RAM token clear, encrypted grant/AES reset, shared signing-key deletion; marker clear last. It also exposes the pending reason for startup.
- `d374dc7d94557840495cf118a931970bf59277e0` — Recipient startup reads the marker before saved server URL or grant loading. A pending key reset resumes into `LocalRecoveryRequired`; pending data or unknown state resumes into `LocalGrantDataUnavailable`. The user must explicitly reconfirm the remaining cleanup before activation can be presented.

### Invariants and failure handling

- A reset cancelled or failed after the marker write remains pending across process death.
- A partially completed reset cannot be mistaken for an empty/new device grant list during startup.
- The marker is removed only after the encrypted local grant records/AES alias and shared signing alias are both removed.
- Unknown marker values fail closed as a data-recovery state; marker-read I/O failures use the non-destructive BootstrapFailed path.
- The durable marker has no server-side effect: no server revoke, Owner-session mutation or PDF deletion.

### Current source blobs

- `SecureBindingStore.kt`: `304656395f80bdcbf25e604181411716e95846cd`.
- `VaultRepository.kt`: `8745909b3e5ad08fe6a5fc984c4ecd0c5fb40351`.
- `RecipientViewModel.kt`: `8d0cc3b2dd88e31700f7b1ff67369986424c92a0`.

Static GitHub read-back only; no build, compile, lint, tests, CI, emulator, APK or device run. Gate 2 remains in progress and Gate 3 remains frozen.


### Tracked local-writer inventory — 11 December

The current Recipient ViewModel's `activeLocalMutationJobs` tracks activation, manual renewal and local unlink; reset cancels and joins that set together with page-fetch, preparation wait/retry, notification refresh/read-mutation and chat jobs before persistent cleanup. The recovery reset marker is already durable before the Store/Repository cleanup begins. Action Traceability Matrix commit `9fef5a6b302ec768233c01ee383b01a35a77da0d` now describes that marker ordering and cold-start fail-closed path.

Latest Recipient ViewModel blob: `8d0cc3b2dd88e31700f7b1ff67369986424c92a0`. This is a code inspection of tracked job registration and reset ordering, not an executed concurrency or process-death test.

---

## 14. 12 December 2026 — server-success/local-reload reconciliation and session lifecycle delta

### Recipient mutation outcome matrix

| Operation | Server/persistent mutation boundary | Follow-up local-read failure behavior |
|---|---|---|
| Activation | Server accepts one-time activation; Repository must persist encrypted binding before returning Success. | Already distinguished: if post-activation binding-list reload fails, do not reuse the one-time code; show BootstrapFailed/recovery rather than claiming the activation was rejected. |
| Manual token renewal | Challenge/token exchange succeeds; new RAM token is set; `updateExistingBinding()` must persist the exact pre-existing encrypted grant before Repository returns Success. | Now caught separately. For transient list read failure, update only the exact matching entry in the last verified BoundVault snapshot with the returned persisted binding; preserve the fresh token and report reload required. Do not re-add an absent grant. |
| Metadata refresh + PDF preparation | Metadata response is saved through guarded existing-binding update; server preparation must reach `ready` with all pages prepared. | Now caught separately. If the exact grant is still in the last verified snapshot, replace its metadata and permit Reader entry using the persisted updated binding; otherwise do not open the Reader and explicitly require a vault reload. Typed integrity/key failures still use recovery. |
| Local unlink | Repository clears the associated RAM token and removes the encrypted local binding. Signing-key deletion is attempted only when the remaining grant list can be read and is empty. | If the post-removal count read fails, preserve the shared key; unknown count is not evidence that the key is unused. ViewModel filters only the exact removed binding from its last verified snapshot, clears associated chat/notification state, and does not claim that server authorization was revoked. |
| Late renewal/metadata response after unlink | Guarded update refuses to create a record that is no longer present and returns `LOCAL_BINDING_RECORD_REMOVED`. | If the follow-up list read fails, remove the exact known-removed grant from the previous snapshot, close only its Reader/chat/notification state, and preserve recovery/global-ban states. No resurrection path is introduced. |

Exact identity for the view-model fallback is the conjunction of server origin, device ID, document ID, local Keystore alias and public-key fingerprint. These fallback paths use a previously verified in-memory complete grant snapshot; they never invent or upsert a grant.

### Owner 24-hour session lifecycle source audit

- Session restoration requires a present in-memory Owner token plus a positive expiry epoch; an expired/incomplete pair is not restored as authenticated.
- The expiry job is keyed by the server-returned expiry timestamp, cancels its predecessor, and re-checks both authenticated state and unchanged expiry before applying expiration.
- Credential rotation stores the server-returned replacement session/expiry and restarts the expiry timer.
- Sign-out clears private Owner screen state and cancels in-flight Owner work before Repository clears the local in-memory token and attempts remote logout.
- Revoke-all clears the Repository token, Owner private state and operation scope after server success.
- Expiry/auth failure clears private workspace state, cancels the Owner operation scope and clears the old in-memory token in a non-cancellable cleanup block before re-enabling sign-in.
- No Owner auto-renewal is claimed; the inspected design expires/re-authenticates. Recipient token renewal is a separate device-proof challenge/token-exchange flow.

### Source commits/read-back

- `bc4a5538dcff8a7110496a59eff0eb94689aa776` — manual renewal/unlink reload reconciliation.
- `a142fbea072b2f2cb1c42e12ea03ad0a9022ab0a` — preserve shared signing key when remaining-grant count is unreadable.
- `ff2e8d3aac44dd6b670f5b07ae6e1b8538a4d1f8` — Reader preparation reload and unlink presentation cleanup.
- `d3c652ef601ab17312bf3ac18f93097b021a78c6` — removed-grant failure fallback without stale Reader state.
- Latest RecipientViewModel blob at this audit: `8db9687a9457e97c241296b0fe24c12f8416bcd3`; VaultRepository blob: `f5245e0b184bdce3e259a041ffc64a460af8d5ea`; OwnerViewModel re-read at `0f6528833d71eb7daccdeed0c416a797fc7938aa`.

Static read-back only. None of these failure interleavings or session timing boundaries has been executed. Build/lint/tests/CI/emulator/screenshots/TalkBack/APK/staging/production/device/security testing remain unrun under the current Gate 2 freeze.

---

## 15. 12 December 2026 — protected-page mid-flight token renewal failure propagation

### Finding and correction

`fetchProtectedPageBitmap()` already called `ensureValidRecipientToken()` before signing a request. However, an access token can expire after that check while the HTTP page request is in flight. On `TOKEN_EXPIRED` or `REQUEST_TIMESTAMP_EXPIRED`, the method syncs server time and calls the challenge/proof renewal path once.

Previously, the code retried the page only when renewal succeeded, but on renewal failure it silently returned the *original* page-response error. That discarded the authoritative renewal failure code (for example global device ban, document-specific restriction, local key/data recovery or `LOCAL_BINDING_RECORD_REMOVED`) before the ViewModel could route it.

The renewal branch now returns the actual `VaultResult.Failure` from `renewAccessToken()`; successful renewal still retries the same page once with the newly persisted binding. A second expiry is returned without an unbounded retry.

The notification refresh loop also now stops aggregation when `LocalGrantDataUnavailable` is entered, matching its existing stop behavior for missing-key recovery and the global device ban. This prevents results from a previously started notification fan-out from being published after a corruption-recovery route.

### Evidence boundary

- `0126614c86d18027c1862cf1f9d58e91c4138e60` — propagate the actual token-renewal failure through the protected page fetch.
- `3e18f8311ad6af8add843bda0e0578bffadb670f` — include encrypted grant-data recovery in the notification terminal-state guard.
- RecipientViewModel.kt blob: `203a36bbbca10bf9d2993d537f9434b9284515d9`.
- VaultRepository.kt blob: `3d1257cfbc1ff1426f84229b0c87fb1e131bd96d`.

Static source inspection only. No page-expiry simulation, token exchange, policy-ban response, notification race or device run was performed. Gate 2 remains in progress and Gate 3 remains frozen.
---

## 16. 12 December 2026 — Owner Overview folder/PDF/device inventory

The Owner Overview source did not previously meet the checklist's full inventory requirement: it displayed a folder count, while folder/document detail was only available through Owner Library. This source gap is now implemented without changing the server contract.

`OwnerFolderInventory()` in `FolioVaultRoot.kt:1044-1134` is inserted after Storage Footprint in Owner Overview. It renders the full existing `state.folders` response and each returned `OwnerFolderDto.documents` item. Display fields: folder name/count/updated time; each PDF's title, Recipient label, enabled/disabled state and server-reported active-device count. The composable matches each child PDF to `state.documents` by `documentId` and shows device labels only when not revoked, not document-banned and not globally device-banned. If device names are absent, it says so rather than fabricating them. Refresh, error, empty and navigation-to-Library states are present.

Backend model evidence: `FolderDocumentDto` and `OwnerFolderDto` in `ApiModels.kt:113-133`; folder-list endpoint returns the `OwnerFolderItem` records with nested documents. Owner initial workspace hydration calls `refreshDocuments()` and on success chains `refreshFolders()` and `refreshStorageInventory()`; no new public ViewModel action or API route is introduced. Existing UI action inventory remains 41 Owner / 26 Recipient methods.

Current source blobs: `FolioVaultRoot.kt` `8e182b4ae597fff18274c4d0f1f37f84489d2399`; `OwnerViewModel.kt` `0f6528833d71eb7daccdeed0c416a797fc7938aa`; `ApiModels.kt` `b0c802a7f222623448068663a3c812c47d87d18c`. No visual acceptance or performance claim. Long folder/PDF/device names, 2× font, large inventory and TalkBack traversal still need later rendering/device checks.
---

## 17. 12 December 2026 — Owner folder refresh/mutation concurrency and device-count semantics

**Folder device-count contract:** the backend folder route counts bindings where `is_revoked == false`; it does not incorporate either document-level or global-device bans into this count. The Owner Overview label is therefore `Non-revoked device records (server count)`, not “active devices”. In parallel, the UI joins by exact document ID to the Owner document list and displays only actual device labels whose revocation, document-ban and global-device-ban flags are all false. The Owner Overview's top metric is named `Eligible device grants` and is calculated over enabled documents after those three flags are checked; it does not purport to count unexpired bearer tokens.

**Refresh consistency:** the Folder Inventory Refresh invokes `OwnerViewModel.refreshDocuments()`, which updates the authenticated document/device list and then triggers the existing folder and storage inventory refresh chain. It is not a folder-only refresh that could leave stale bound-device flags beside a newer folder count.

**Concurrency/session boundary:** `refreshFolders()` now requires an authenticated Owner and no competing shared document/folder operation. The success and failure callbacks verify both current authentication and unchanged server URL before mutating state. `refreshDocuments()` rejects overlap while a folder operation is active. `canStartFolderMutation()` also rejects unauthenticated, busy, folder-busy, upload-active or retained-failed-upload states. Folder create/rename/delete/move/issue-code set both the common `isBusy` and `isFoldersBusy` flags, release them on success/failure, and only then trigger the normal full refresh. UI buttons for these operations and document enable/disable mirror the same lock state.

Current source blobs: `OwnerViewModel.kt` `8fe06db45b225472e89e4898fa43e65cbf3e108d`; `FolioVaultRoot.kt` `dec49dee4d9d6e7e1b0f5f77c0a2fa0de60e1e81`. Source commits: `6b92c6d5a5b196467a3966b1ac8ea82368f7b4f0`, `65fe287fd756a603c5da869bcd710bda4715094e`, `d2f8b7e13fe071ac9cf2a198c4176c3386060b86`. Screen-audit table repair: `0d800ac3c6e2c2f680440e6c2dc86f06d35caca0`.

Manual source review only. No server response, parallel request, logout race, failed-upload retry or device behavior was executed.

## 12 December 2026 — Mother Theme correction and source naming

The user clarified that **Liquid Glass is the Mother Theme**. Do not treat Light Mode as the Mother Theme or a separate priority. Colour mode and material identity are separate concerns; this correction does not silently select a new colour-mode implementation.

- Renamed the active navigation primitives to `LiquidGlassNavigationSurface` and `LiquidGlassNavigationItem` in `FolioVaultRoot.kt`.
- `FolioVaultTheme.kt` now documents Liquid Glass as the Mother Theme and describes its current light-toned semantic palette as a palette choice, not the material identity.
- At the pre-Haze checkpoint, the navigation surface used translucent fills and stylized highlights only. This is superseded by the Haze 2.2.0 source-backed Glass implementation in the 12 December section below. Rendered appearance, fallback behavior and performance remain unverified; physical water-droplet simulation and Apple pixel parity are not claimed.
- Milky Opal vault shell, FAV natural-scene gradient and Blue System Core remain separate visual systems.


## 12 December 2026 — Haze-backed material source update

- Haze 2.2.0 core + Glass artifacts are declared in the version catalog and app module.
- FolioVaultRoot owns a remembered HazeState and marks only the combined atmospheric/photo/route-gradient background as a source. LiquidGlassNavigationSurface consumes HazeInput.Sources with ClearWhenUnavailable and GlassStyle.regular at HazePerformanceMode.Default.
- The experimental Android 17 HazeInput.Backdrop path is not enabled. This avoids relying on a native path documented as experimental.
- Message bubbles, reports, conversation rows/status, Recipient grant selector and request/status forms use StableSurface, not Liquid Glass. Functional navigation and messaging headers retain Liquid Glass.
- Current Haze API behavior and fallback policy are documented in FOLIOVAULT_LIQUID_GLASS_CROSS_OS_MATERIAL_RESEARCH_2026-12-12.md. No build, screenshot or performance check has been run.


## 12 December 2026 — Haze 2.2.0 Glass optics re-verification

The active `LiquidGlassNavigationSurface` uses `GlassStyle.regular.then { ... }`; this preserves the built-in Regular optical model while applying the route's neutral tint and shape. Haze 2.2.0 documents Regular as a size-responsive built-in Glass material: full Glass renderers combine source-backed blur, responsive depth, edge refraction, ambient/Fresnel lift and specular lighting. This means refraction/depth treatment is configured in the active source and must not be described as wholly unimplemented.

The implementation still uses explicit `HazeInput.Sources` from the atmosphere/photo/route-gradient layer with `ClearWhenUnavailable`. This is the cross-version source-capture path. The experimental Android 17 `HazeInput.Backdrop` native-window path is not enabled. Haze fallback renderers simplify advanced optics and may omit refraction/chromatic aberration, so the effective visual response differs by renderer/platform. No native Apple/Windows effect, Apple pixel parity or physical water-droplet simulation is claimed.

Primary implementation and fallback evidence: Haze 2.2.0 Core Concepts, Glass effect overview and Performance guide (official library documentation; reviewed 12 December 2026). Runtime acceptance remains open: identify actual fallback/renderer behavior on API 24, API 31/32 and API 33+ devices; capture rendered navigation surfaces; compare refraction/blur/contrast/readability; inspect source-retention clearing; profile frame time, GPU memory, scrolling and thermal behavior on representative hardware.


## 20. 13 December 2026 — crystalline vault emblem and FAV background lifecycle correction

### ZIP #07 — source gap closed, rendered acceptance open
The supplied `refimg.zip` member #07 was directly inspected: it depicts a faceted vertical crystal shield, nested lock plate, keyhole and circuit traces. The previous mapping noted only radial lock/security cues and no standalone shield geometry. The active `FolioDigitalVault3D.kt` now includes:
- Procedural outer and inner six-segment faceted shield frames around the Blue System Core.
- A restrained inset keyhole and mirrored circuit traces.
- No new authorization branch, credentials, activation code or security policy: only the existing server/ViewModel-authorized reveal decides whether the vault opens.
- The mapping table's ZIP #07 result is now `Present in procedural source`.

This closes the documented missing source component only. It does **not** establish the source's geometry in rendered pixels, its overlap with the radial door/iris/core, animation timing, GPU cost or physical-device appearance. The extra SceneView nodes must be profiled on representative hardware; the hosted emulator's skipped-frame warnings are not treated as an acceptable performance result.

### FAV / nature image state lifecycle
`FolioNaturalPhotoBackground` used a URL-keyed `produceState`, but a changed key retains the old state value until the replacement producer writes. This could leave the prior route's photo behind the new route during network loading. The producer now clears `value` immediately before loading the next URL. The existing bounded HTTPS fetch, no-redirect behavior, 12 MiB encoded limit, 1600 px decode edge, RGB_565, RAM-only policy and bitmap disposal remain.

The Root still keeps the FAV photo, route-selected gradient and Haze source separate. The protected PDF Reader still does not compose the photo layer or sample protected content. ZIP #09 `RefImg/fav.jpeg` remains a design screenshot, not an extracted production wallpaper: photo provenance/licensing, exact crop, scene-matched fade, contrast and rendered fidelity remain to be accepted.

### Source and evidence boundary
- Shield geometry: `FolioDigitalVault3D.kt` source commit `1b0320ae247b58c04f490ffa2ec0b4142d9e5985`.
- ZIP #07 map correction: `FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md` commit `1b8869a39a05a479947bedf707050ff9973c1c23`, with an explicit 13 December continuation at `905f59d2621be53530abfd62c903ab24ea49a974`.
- Old-image clearing: `FolioNaturalAtmosphere.kt` commit `b80a0446604e0acdf0a4f6d27db68a9c3aee478f`.
- These are static source read-backs only. No new Android build, lint, instrumentation, screenshot comparison, TalkBack, GPU profile, migration or device acceptance is implied.


## 13 December 2026 — large-font Reader layout, lifecycle-aware reduced motion and TalkBack toggle state

### Source corrections on the active replacement UI

- `FolioProtectedReader.kt` now treats `fontScale >= 1.5f` as a compact-toolbar condition even when the available width is 600 dp or greater. This avoids keeping the five icon controls and the document heading in the same wide toolbar row when the user has enlarged system text.
- Both Reader toolbar variants allow the protected document heading up to two lines and use explicit ellipsis overflow, replacing the previous single-line clipped title. The semantics node remains a heading and preserves the document title string.
- `FolioSystemMotion.kt` now exposes `rememberSystemAnimationsEnabled()`. It reads the initial animator preference and refreshes it when its LifecycleOwner returns to `ON_RESUME`, so a preference changed in Android Settings is re-read on return without a process restart.
- Active consumers have been moved to the lifecycle-aware helper: Root role transition, Welcome camera approach, Owner Messenger auto-scroll, authorized 3D reveal and Reader Lamp. The old per-composition `remember(context)` snapshots were removed from those call sites.
- Reader Bedtime, Reading Break and Lamp IconButtons now expose explicit TalkBack state descriptions: tone on/off, reading paused/active, and lamp lowered/retracted. Their action descriptions and behavior remain unchanged.

### Exact source commits

- `bf85622b4b00e2cf7196571258d07c3cb8fa4f44` — large-font Reader toolbar and two-line document title.
- `fef8364a8a53630c955389af75e6d901c9d81ece` — lifecycle-aware reduced-motion preference helper.
- `ba431ea1a7e83afd7c040be214bd288067fdfb34` — Root role/Welcome/chat consumers.
- `e6a949d6e492cba90a9d6dea599e0d3aa3be80c5` — authorized 3D reveal consumer.
- `eb0e7076302a59dbe2592e7131ca58ca27154e9a` — Reader Lamp consumer.
- `72f7b5d2ae8ec4443eff315bc41f89e8dd7172e8` — remove now-unused local Context captures.
- `818fee29a2bb4136edff3158fc56266588583d86` — Reader TalkBack toggle-state descriptions.

### Corrected Liquid Glass evidence wording

The earlier line stating that true Liquid Glass backdrop blur/refraction was wholly unimplemented is stale and is superseded by the 12 December Haze 2.2.0 re-verification and this source read-back. The active navigation uses `HazeInput.Sources` with `GlassStyle.regular`; the source configures backdrop sampling/blur and the full Glass renderer's depth/refraction optics. Fallback renderers may simplify or omit some optics. This is not Apple pixel parity, a native platform backdrop API or a claim of measured FolioVault GPU/thermal performance. Rendered behavior, fallback appearance and accessibility/contrast remain pending Gate 3 evidence.

### Remaining Gate 2 source work

- Continue route × state × action review and close any real source-level stale, expired, revoked, retry, concurrency, low-memory and permission-denied UI transition gaps.
- Continue high-font/compact/landscape/foldable source review, focus traversal and restoration, TalkBack semantics order, and explicit minimum targets. The observed 48/56 dp target declarations cover navigation items, Profile Security and the split chat selectors; Material controls remain source evidence only until measured.
- Continue FAV photo/gradient source and provenance review. Real-crop contrast, exact gradient calibration, all 29 rendered-reference comparisons and the 3D renderer's appearance/performance remain Gate 3 acceptance, not source-only completion.

### Verification boundary

These are source changes and read-backs only. No Gradle/Kotlin compilation, lint, JUnit/Robolectric/UI/instrumentation tests, emulator render, screenshot, TalkBack session, keyboard traversal, font-scale device session, foldable hardware, GPU profile, APK, deployment or migration was run. Gate 2 remains open; no Gate 3 acceptance is claimed.


## 13 December 2026 — Owner overview, security and authorized-reveal semantics

- Owner Overview Storage footprint, Folder inventory and Recent documents section titles are now Compose heading nodes; the heading hierarchy is distinct from the page-level title.
- `MetricTile` labels no longer use `maxLines = 1`, allowing their label text to wrap under large font scaling.
- Owner Security section labels Bound Recipient devices, Installation-wide bans, Credential rotation and Owner sessions are now heading nodes for TalkBack heading navigation.
- The Owner Overview Recent documents row now permits a two-line document title before ellipsis. Owner inbox conversation last-message preview now explicitly ellipsizes its one-line preview.
- `FolioVaultAuthorizedReveal` primary identity title now exposes heading semantics. The reveal already uses the lifecycle-aware reduced-motion helper; no authorization, identity, code or reveal sequencing logic was changed.
- Source commits: `2701d93703c9e91efb33a2c8b1c8546fe938d85f`, `94eb9b39778eca1dcc48443b2a9d3060a07a6973`, `eeb910074be3962e54a9d92aac4063502d3ae79b`, `64816e04feff0b0b38bf8d62ffff51cce1a1cc8f`.
- Source read-back verified the changes on the active branch. Actual TalkBack heading navigation, 1.5×/2× text rendering and clipping behavior remain unverified until Gate 3 runtime acceptance.
- No compile, lint, test, screenshot, APK, physical-device run, migration or deployment was performed. Gate 2 remains open; these corrections are not a Gate 2 completion certificate.


## 13 December 2026 — Owner section navigation, profile adaptation and IME source review

- Added Compose heading semantics to Owner Activity's Renewal requests and Notifications; Owner Messages' Moderation queue and Conversations; Owner Library's Folder management and folder names; and Owner Profile's Verified session section.
- Owner Profile session expiry label/value now stacks when width is below 420 dp or fontScale is at least 1.5, preserving a horizontal row on wider standard-size windows.
- Owner Profile portrait-crop Cancel/Save controls now stack full-width under the same compact/large-font condition. Shared callback lambdas preserve the existing bitmap lifecycle/save/error sequence rather than duplicating it between responsive branches.
- Recent Owner chat conversation preview truncation is now explicit: the standard inbox preview ellipsizes to one line and the expanded-pane preview ellipsizes to two lines.
- Source commits: `f0cbba42b9ae7150fd52815dc96b3ae5d7d13677`, `2ff75d7a55ef22f872c65526103826b07e0e1c89`, `aa3cc70001bb3e92408c760f6ffe76e637525888`, `62fcd54e6807d233f05163ad72eb17246a572bd3`.
- Static source scan confirmed intended IME actions on Welcome URL, Owner sign-in, Recipient activation, folder create/rename, Owner/Recipient message composers and credential rotation. Explicit `FocusRequester` handoffs exist for Owner upload Recipient-label→private-note and Security current-passphrase→new-passphrase.
- No custom global keyboard traversal order or post-dialog focus restoration was identified or claimed. Runtime focus/session behavior remains Gate 3 acceptance.
- No compile/build/lint/tests, screenshot, TalkBack session, hardware-keyboard session, large-font rendering, foldable/device acceptance, APK, deployment or migration was run. Gate 2 remains open.


## 13 December 2026 — Recipient recovery and authorization reveal compact layout

- Recipient Preparation's Stop waiting / Retry preparation actions now stack full width under 420 dp or at system `fontScale >= 1.5f`; the existing horizontal row remains on wider standard-size windows. Action enablement and ViewModel calls are unchanged.
- `FolioVaultAuthorizedReveal` places the primary title, optional document title, optional activation code and subtitle inside a bounded, vertically scrollable overlay above the unchanged procedural vault scene. The viewport height and insets adapt to short-height windows and large text; content receives a 560 dp maximum width.
- The reveal's server-backed authorization and completion sequence, progress animation and lifecycle-aware reduced-motion handling are unchanged.
- Source commits: `4fe96d8038e22a843c660e28e2ce17cf26e6dd75`, `8f147f62e508297a818ff60392bebf85e555becf`.
- Read-back confirmed both branches on the active PR. No compile, runtime render, large-font session, foldable test, screenshot, TalkBack session, instrumentation, APK or device acceptance was performed. Gate 2 remains open.


## 13 December 2026 — Owner Overview metric freshness and error visibility

- Folder count now shows `—` while an initially empty folder inventory is loading or its refresh failed; a successful empty result remains `0`.
- Pending-renewal count now shows `—` while the first activity request is busy with no returned records or when the renewal-request endpoint failed; a successful empty list remains `0`.
- Overview now surfaces request-specific renewal and activity-notification errors.
- Source read-back confirmed the active startup sequence: OwnerWorkspace gates Overview behind initial document hydration; a successful document response immediately starts folder/storage refresh; Overview also starts activity refresh. No additional loaded-flag field was added.
- Source commit: `5860a4e92c30a686e81b5565e6785e2226a345e0`.
- This is static source review only, not proof of recomposition timing or runtime request ordering. No compile/test/render was run; Gate 2 remains open.


## 13 December 2026 — Owner Profile crop save interaction guard

- During asynchronous local portrait save, crop sliders are disabled and Cancel is disabled in both compact and wide layouts. This prevents the pending bitmap from being recycled while the IO save operation reads it and keeps crop parameters stable for the operation.
- Existing save algorithm and bitmap success/error cleanup were not modified.
- Commit: `c886075ab2b51edd881899bbe7168f3b82f1a500`.
- Static source review only; no runtime memory/race test, compile or screenshot. Gate 2 remains open.


## 13 December 2026 — Recipient Messenger reduced-motion path

- Recipient chat's actual `RecipientChatConversationPane` now owns `rememberSystemAnimationsEnabled()` and selects animated auto-scroll or immediate `scrollToItem` for new messages according to system animator preference.
- The state was moved out of the parent `RecipientMessages` composable into the actual pane where the `LaunchedEffect` performs scrolling; this avoids an unused or incorrectly scoped state capture.
- Owner and Recipient chat auto-scroll, Welcome camera, authorized reveal and Reader Lamp now have explicit reduced-motion handling in active source. This does not replace runtime verification of system Settings changes while the Activity is resumed.
- Commits: `e54f7202823eb9f587e4d76f296fef4c3f09e527`, `6f48dea0394e8551ee4bab89f4063eb38060dbd8`.
- Static read-back only; no compile/test/screenshot or Android Settings round-trip was run. Gate 2 remains open.


## 13 December 2026 — foldable Reader fallback scroll and close action

- FoldedReaderUnavailable now provides vertical scrolling and compact padding for pane height <400 dp or system fontScale >=1.5. The guidance, heading and Close reader action remain in the scrollable content so the exit action does not depend on the initial viewport being tall enough.
- Commit: `3f3bb2413ea705c65f816d98f85806186e3b1ac0`.
- Read-back only; fold geometry, large-text clipping, touch target and TalkBack behavior remain unverified at runtime. Gate 2 remains open.


## 13 December 2026 — portrait crop immutable save parameters

- Capture zoom and horizontal/vertical crop offsets in immutable values before launching the IO save coroutine; the background bitmap operation now consumes that snapshot rather than reading Compose state delegates later on the IO dispatcher.
- This combines with the previous guard disabling sliders and Cancel during save to preserve bitmap lifetime and crop-operation consistency.
- Commit: `d0728bf75e04b1640b8ae277344af23727532878`. Static source read-back only; no runtime test. Gate 2 remains open.


## 13 December 2026 — Recipient chat request lifecycle and stale-snapshot safety

### Contract-driven source mapping
- Backend `GET /api/v1/documents/{document_id}/chat` calls `_get_conversation` and returns an empty timeline with `request_status = null` when no request exists. The Recipient UI must therefore retain the opening-request composer after an empty successful timeline.
- Backend `_create_request` permits a new request after a prior rejection but rejects an existing pending request. Closed/blocked conditions are separate backend response states.
- Recipient state now distinguishes a usable empty timeline from a conversation that needs authoritative refresh. The state is named `chatNeedsRefresh` and covers failed timeline reads, failed status refresh after successful mutations, and uncertain transport outcomes.

### Active UI state behavior
- Unloaded initial state and successfully loaded `request_status == null`: opening request composer.
- `pending`: awaiting Owner review; no duplicate request composer.
- `rejected`: new request composer is permitted.
- `accepted`: message composer.
- Failed read / stale or uncertain mutation: retry-only state; no new request, message, report or lifecycle mutation until refresh succeeds.
- Server conflict responses `CHAT_REQUEST_PENDING`, `CHAT_CONVERSATION_CLOSED`, `CHAT_BLOCKED_BY_OWNER`, and `CHAT_BLOCKED_BY_RECIPIENT` force reconciliation; ordinary known validation/moderation rejection preserves the composer.
- UI guards and ViewModel entry-point guards both enforce the refresh boundary. Removing/resetting the selected local grant clears the marker.

### Source revisions
- Recipient ViewModel: `d531618a26962492398bf81262fd1dbfa3676182`.
- Root UI: `548b6f927a66659db46878d7cca4adbcb2559f95`.
- Backend chat routes: `c530b22de7f44e3837bba1c8313abdd36ae5fb81`.
- Source changes: `4c61f303...`, `d3476ca6...`, `a6875764...`, `b171aa06...`, `bbbb6b7a...`, `600c58eb...`, `c0c9deb0...`, `61cb3a35...`.
- Fresh active-file lexical action recount: OwnerViewModel 43 methods / 0 lexical orphans; RecipientViewModel 26 methods / 0 lexical orphans.

### Verification boundary
This is source/API contract review and read-back only. No Kotlin build, lint, unit/Robolectric/UI/instrumentation test, visual render, TalkBack, keyboard, physical device, APK, staging request or migration was run. Gate 2 remains open; runtime acceptance remains Gate 3.


## 13 December 2026 — 29-reference status classification correction

- Reclassified 17 reference rows previously labelled `Partial` where active source contains an intentional FolioVault translation or where unrelated source-product features are explicitly excluded.
- Source-present/adapted principles are now distinct from actual rendered acceptance. Exact corridor/chamber framing, FAV crop/fade/contrast/asset provenance, Glass optics/fallback, Milky Opal/Blue Core material rendering, GPU/frame pacing, fold/tabletop geometry and screenshots remain Gate 3, not a reason to add unrelated functions.
- Intentionally excluded reference-only concepts are calendar/date-management, audio/music player, social metrics/followers, travel/location, booking, generic task management, video calls and sample analytics.
- Mapping commit: `32ec21195a8efec069087feb6b34a45806e3db73`. No source feature or runtime behavior changed in this mapping/documentation update.


## 13 December 2026 — Owner Messenger refresh boundary

- Owner conversation-open failures preserve the selected conversation ID, set `chatNeedsRefresh`, and expose an inbox Retry card. A successful timeline read clears the marker.
- Accept/decline, send-message and close/reopen/block/unblock ViewModel entry points reject calls while the selected timeline is stale.
- A successful server mutation followed by timeline read failure keeps the previous timeline only for context, marks it stale, and requires a fresh read before another mutation. Uncertain transport outcomes also require refresh.
- The selected timeline warning now includes a Retry conversation action. The no-timeline failure path includes a retry card in the inbox.
- Source blobs: OwnerViewModel `0dab687c22eef612235d5f14fb6b7487899434c8`; Root `cc68e87de446e520d7f684d6bf16005b1f054885`.
- Commits: Owner VM `32f709b69b8252d867cd3ed2bc7a535025a60e1f`, reset cleanup `683431e705b6a9d3ddada5760d29cd3dfb831f40`, Root recovery/retry `83a63b0e2344bced043d0840b7cf894dd0f4084b` and `39a4d64104bc34382848d32ca0a09bffa1162cd8`.
- Active-source lexical recount remains Owner 43/43 and Recipient 26/26 with zero lexical orphans.
- No compile/test/render/keyboard/TalkBack/device validation was run. Gate 2 remains open.


## 13 December 2026 — reduced-motion branches across camera, Glass and Reader

- Welcome camera approach now selects `snap()` when the lifecycle-aware Android system animation preference is disabled; the 2.6 s cinematic tween remains when enabled.
- Role-selection and Liquid Glass navigation press-sheen effects use the same enabled/disabled choice (130 ms tween versus snap).
- Combined with earlier source fixes, active reduced-motion handling exists for Root role transition, Welcome approach, authorized vault reveal, Reader Lamp, Owner/Recipient chat auto-scroll and decorative Glass press sheen.
- MainActivity/Root source enables edge-to-edge and IME insets; Welcome content is scrollable with status/navigation/IME padding; Reader uses safe drawing insets. These are source observations, not measured keyboard or fold behavior.
- Current Root blob: `cbf91b9fa902a309ac266764fa120b9d5b20a8de`.
- No build/compile/lint/test/render/TalkBack/keyboard/Settings round-trip/foldable/GPU/APK/staging/migration/deploy was run. Runtime acceptance remains Gate 3.


## 13 December 2026 — Gate 2 replacement UI source milestone closure

**Gate 2 — Source Implementation: COMPLETE (source milestone only).** This supersedes earlier entries in this audit that described Gate 2 source work as still in progress. It does not imply Gate 3 runtime/visual acceptance.

### Reconciled source evidence
- Active implementation read-back was performed for OwnerViewModel, RecipientViewModel, FolioVaultRoot, Owner Profile, Owner Security, Protected Reader, 3D vault/reveal, natural atmosphere and MainActivity.
- Active source blobs: OwnerViewModel `0dab687c22eef612235d5f14fb6b7487899434c8`; RecipientViewModel `d531618a26962492398bf81262fd1dbfa3676182`; Root `cbf91b9fa902a309ac266764fa120b9d5b20a8de`; OwnerProfile `c161cf193193552db29c74e9ba6c39c704cd9fc5`; OwnerSecurity `b6ed32197fdcb535a40fd96244915ade7cd6daaf`; Reader `4af609ca42ce74edbd1ea9e9bda99f63159c559b`; 3D Vault `5ba15b1cf6dfcf5879d4d9b73145e07b31e3dc15`; Natural Atmosphere `8949083bffa18c0a9aafac2c51d56313fd3205cc`; MainActivity `6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67`.
- Fresh lexical active call-site recount: OwnerViewModel 43/43; RecipientViewModel 26/26; zero lexical orphans.
- The 29-reference source map contains all 29 numbered image rows. All 18 prior “Partial” entries have been reclassified as deliberate FolioVault-specific adaptations or source-present with separate visual acceptance; no rows remain labelled Partial.
- Active selected UI source scan found no TODO/FIXME/NotImplementedError, lorem ipsum, coming-soon copy, fake counts or fake progress. Single-line preview text is ellipsized rather than hard-clipped.
- Focused source review covers adaptive 1.5x font/narrow-pane layouts, IME actions, named focus handoffs, heading/state semantics, reduced motion, Owner/Recipient chat refresh reconciliation, truthful dashboard loading/error values, preparation retry, authorization reveal, Reader fold fallback and avatar bitmap save lifecycle.

### Source milestone exclusions
- No Kotlin/Gradle compile, lint, tests, emulator render, screenshots, TalkBack, hardware keyboard, Android Settings round-trip, foldable/tabletop hardware, GPU/frame-time/thermal profile, APK, staging request, database migration or deployment was run as part of this source closure.
- Photo crop/gradient/contrast and production-photo licensing; true Liquid Glass optics/fallback; Milky Opal/Blue Core material fidelity; cinematic camera/3D rendering; all 29 screenshot comparisons; font-scale/fold/TalkBack/keyboard runtime behavior remain Gate 3 acceptance.
- Gate 5 exact-head software verification remains open. An earlier historical Run #882 is not current-head validation; Run #884 was skipped.

### Result
Gate 2 is closed for source implementation. Proceed to tagged current-head Gate 3/5 validation. Reopen Gate 2 only if that validation or the later rendered comparison produces a concrete source defect.
