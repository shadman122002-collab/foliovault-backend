# FolioVault Zero-Based Experience — Source Implementation Checkpoint

**Date:** 2026-12-06  
**Branch:** `main`  
**Status:** New presentation root connected to `MainActivity`; source-only work. No build, test, lint, emulator, CI or APK execution has been performed.

## Connected presentation architecture

`MainActivity` now renders `FolioVaultExperienceRoot`; the superseded five-file `ui/v2` presentation package has been deleted from `main`. The existing Owner/Recipient ViewModels and repositories remain the single source of business state and API behavior. The Activity now collects both ViewModel state flows, enforces `FLAG_SECURE` for Owner credential entry, a visible Owner one-time activation code, Recipient activation code and protected Reader state, and reconnects Recipient pause/resume handling through lifecycle and window-focus callbacks.

The new presentation code is isolated under `app/src/main/java/com/example/ui/experience/`. The obsolete `ui/v2` source files are removed; the shared `ui/profile/LocalOwnerAvatarStore.kt` and both ViewModels remain because the new UI depends on them.

## New screen coverage

### Shared and adaptive foundations
- Light-only experience theme and semantic visual tokens.
- Bounded glass, opaque content and matte reading surfaces.
- Shared section headings, loading, empty, error, status and confirmation surfaces.
- System reduced-motion preference reader.
- Window width/height classes with compact bottom navigation, medium rail and expanded sidebar.
- Measured separating vertical hinge book layout and horizontal hinge tabletop layout, using the scaffold's window origin and actual hinge bounds rather than device-model checks.

### Vault entry and authorization
- New Welcome role-selection screen with the closed procedural 3D pearl vault and blue crystalline core.
- G0 uses scene-selected HTTPS Unsplash photos: Banff lake on Welcome and misty forest on authenticated Owner Overview/Documents. Recipient workspace and other Owner destinations use distinct photo-free gradients; Reader remains matte G4 and does not request a photo. The selected image is RAM-only, with a hard 12 MiB encoded-response cap, a 1600-pixel maximum edge and RGB_565; there is no Coil disk cache or persistent image copy. The root owns each scene's pearl/opal fallback gradient.
- New procedural Filament portal with radial iris and hinged translucent shield.
- Shared authorization reveal used separately for successful Owner authentication/session restoration and successful Recipient activation. The reveal is not an authorization mechanism; it is only presented after the corresponding ViewModel state reports server success.

### Owner workspace
- Passphrase access screen with transient credential state and sensitive-input signaling.
- Overview using current document and health state.
- Searchable loaded-document list and document detail.
- One-time activation-code generation/display/copy, document enable/disable and bound-device revocation.
- In-memory PDF upload preparation: PDF-only picker, 20 MiB upper bound, PDF header verification, metadata entry and ownership transfer to the existing ViewModel for zeroization. The original PDF is not written to an app cache or document directory.
- Devices registry/search and server-side revoke confirmation.
- Conversation inbox, bound-device request creation, recipient-request accept/decline, message timeline and presence.
- Owner credential rotation, session expiry/version display, revoke-all and sign-out confirmation.
- App-private profile portrait picker, EXIF-aware decode, crop controls, adjustable 128 KiB–1 MiB local size cap, backup recovery through the existing avatar store and remove confirmation. Default profile treatment is a new abstract pearl/cobalt portrait.

### Recipient workspace
- Local bootstrap and retry, activation and add-another-document flows, plus explicit disabled/revoked states.
- Home, searchable multi-grant library, per-grant detail and local device profile.
- Per-document chat picker, initial request, Owner request acceptance/decline and accepted conversation messaging.
- Multi-grant selection remains keyed by the real `deviceId`; token state and per-grant access issues are shown from the existing in-memory grant state.
- Remote folder CRUD is not implemented because the current backend/API exposes no folder contract. The UI does not simulate server-synced folders or present local-only folders as a server capability.

### Protected Reader
- Continuous vertical page flow that requests visible page numbers through the existing ViewModel.
- Page images are shown from the existing in-memory page cache; no Reader PDF/image disk cache was added.
- Page retry, zoom/pan gesture support, accessible zoom in/out/reset controls and native image aspect ratio.
- Privacy veil driven by the existing Viewer lifecycle state.
- Physical lamp/cable/shade treatment and warm ambient illumination outside the page-image pixels. Closing or system-back first retracts the lamp, then closes the protected Viewer. Reduced-motion preference snaps the lamp and authorization portal to their target states.

## Privacy and business-logic boundaries retained

- Owner credentials and Recipient activation code remain transient input state; the new Owner security rotation form does not save either passphrase in Compose saved state.
- Existing ViewModels continue to own authentication, activation, token renewal, device signing, page fetching, chat APIs and remote revocation.
- The Owner upload screen passes its bounded byte array to the existing ViewModel only after a synchronous Boolean ownership handoff. The ViewModel claims the shared busy state before launching upload work; a busy rejection is reported to the UI and the incoming buffer is zeroed. Before successful transfer, local failure/cancellation/disposal zeroes the pending array. After transfer, the ViewModel owns and zeroes it in `finally`.
- Reader rendering uses the server-prepared page bitmaps only; the new UI does not alter bitmap pixels or persist page content.
- Recipient local unlink is explained as local metadata/token removal, not a server-side revocation.

## Source-only status and remaining acceptance

- The app entry point has been switched to the new root.
- The existing instrumented startup/route selectors were updated to the new Owner/Recipient labels and sensitive-field tags.
- The 23-file experience package has been statically scanned for duplicate imports, legacy UI imports and demo/TODO markers. The old five-file `ui/v2` directory was deleted after checking the entry point and test sources for dependencies. The audit fixed Activity state/security wiring, Recipient Home callback duplication, adaptive imports/inset/origin dependencies, the missing tabletop `height` import, duplicate profile import, Owner chat request selection crash, Recipient chat timeline retry, Owner empty-vs-error document states, busy-state navigation/action guards, and credential rotation now clears transient fields only after the credential version changes (failed rotations retain retryable fields). SceneView source-reference review corrected `LightNode` configuration, removed manual MaterialLoader destruction, keyed the explicit-eye camera manipulator to distance, and disables default lights so the portal uses only its authored point lights. The single bounded RAM-only G0 photo loader now rejects redirects instead of following an unverified target. This is source review only, not a substitute for compilation.
- No Gradle sync, Kotlin compilation, lint, unit test, emulator test, UI test, CI run or APK build has been executed. The explicit full-UI-first test gate remains in force.
- Authenticated Owner workflows, all upload outcomes, complete chat moderation edge cases, Reader scroll/cache/revocation behavior, fold postures, compact/medium/expanded screen renders, accessibility and physical-device acceptance still require dedicated verification after the full UI source is complete. No claim of compile correctness or rendered visual acceptance is made.
- Both scene-specific photo sources, creators and Unsplash License references are recorded in `NATURAL_PHOTO_ASSET_MANIFEST.md`; Welcome credits Sergey Pesterev and Martina Nette. Physical-device crop/contrast, memory and network acceptance remain pending. Both sources are CDN-backed rather than bundled; each native scene gradient remains available offline.



## 2026-12-06 follow-up source fixes and live-branch cleanup

- Owner activation-code display now participates in the Activity's `FLAG_SECURE` policy for its entire visible lifetime, including the copy dialog.
- The Recipient access UI's explicit Back action clears the activation-code ViewModel field before leaving the access route, matching the system Back privacy behavior.
- The Owner upload handoff now returns an explicit acceptance result. The ViewModel claims its single-flight busy state synchronously, and the UI keeps its selected file available when another Owner action rejects the transfer. No PDF source bytes are written to app storage.
- Reader page gestures now use Compose `transformable` with `canPan = { zoom > 1f }`, allowing the enclosing vertical page list to keep handling ordinary scroll at fit zoom. Zoom-out clamps the existing pan to the reduced range. Activation-code copy feedback resets when the server returns a new activation reference.
- After cleanup, all 35 current GitHub branch tips (34 non-main plus `main`) were re-read. None contains the old `ui/screens`, `ui/theme`, `ui/v2`, old UI font directory, old `colors.xml`, or the enumerated legacy launcher/vault art resources. The deletion commits were added on top of each branch's tip; prior commits remain in Git history.
- The active design authority remains the user-provided `refimg.zip`, `Pasted text(2).txt`, and the zero-based research/design spec. The first is a visual reference collection, the second is truncated and must not be extrapolated beyond its visible text, and the third records the engineering and platform research. The current implementation follows Light Mode / Premium Light Glass × Natural Atmosphere with the Milky Opalescent Vault as the exterior material reference and Blue System Core as the internal technology reference.
- These are GitHub source-level edits/read-backs only. No Gradle compilation, lint, tests, CI, emulator, screenshot/render, APK or device acceptance has been run.

- Follow-up navigation correction: Android system Back from an open Recipient Library grant detail now closes the detail pane first, returning to the Library before leaving the destination.
- Follow-up upload correction: the upload-success route no longer starts a second document refresh; the Owner ViewModel's successful upload path already performs the authoritative refresh.
- Reader gesture API opt-in is attached once to the page composable. This is a source-level annotation correction, not a compile result.
- The Welcome vault now approaches from a wider camera distance using SceneView's smooth camera-node transform; the orbit manipulator remains detached during the scripted move and is attached after the approach settles. The authorization reveal starts from the settled pose instead of replaying the camera approach. The system reduced-motion setting snaps the camera directly to its home position.

- Both Owner Documents and Recipient Library now use `LazyVerticalGrid(GridCells.Adaptive(minSize = 256.dp))`: compact windows retain one column and wider tablet/workspace panes expand to as many columns as fit. Stable document/device IDs, current search filtering, selected-grant state and click routing are retained. This directly fills the user brief's tablet multi-column library requirement at the source level.
- Replaced ten stale density-specific launcher PNGs (normal and round, mdpi through xxxhdpi) that still showed a generic blue document/shield with API-compatible `mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml` layer-list fallbacks built from the approved new pearl background and crystalline-core foreground. Android 26+ continues using the adaptive icon resources and monochrome variant. The unused `tools` XML namespace was removed from the Manifest.
- Reader Lamp now draws an explicit bulb with an on/off material state tied to the same animated extension/retraction progress as the cable and shade; its warm halo is anchored at the bulb. The existing warm reader-canvas illumination uses that same progress value, while the server-rendered page bitmap remains unchanged and in RAM only.
- Extended cross-branch resource cleanup to all 34 non-main branch tips: removed the ten old density-specific raster launcher icons, installed the current Light Glass adaptive and pre-26 fallback launcher definitions, replaced stale pre-redesign launcher foreground/background/monochrome vectors, and replaced stale platform/splash theme files that referenced deleted `splash_background` and `ic_foliovault_mark` resources. Compatibility style aliases remain only where older branch manifests still name those platform themes; their visual parent is the new light FolioVault theme.
- Re-audited all 35 current branch tips: no old UI package directories, named legacy screens/components, UI font directory, old color resource, enumerated old vault/splash artwork or density PNG launcher set remains. This verifies current branch tips, not historical commit object deletion.
- Owner and Recipient workspace destination changes now animate with a synchronized 260 ms subtle fade and 8 dp horizontal settle. The route key includes the selected Owner document, Recipient Library detail state and selected Recipient conversation, so opening a different detail is treated as a real route change. The same live Android animator-duration observer disables the transition immediately when reduced motion is requested; no ViewModel/API state is changed by the wrapper.
- Unified route motion at the root now wraps every top-level experience stage (Welcome, Owner/Recipient access, server-confirmed authorization reveal, Owner/Recipient workspaces and protected Reader) in the same 260 ms low-amplitude fade/8 dp horizontal settle. Internal route identity tracks Owner document detail, Recipient grant selection/detail and conversation selection. The previously nested workspace-only wrappers were removed to avoid double animation. All routes use the current live reduced-motion observer.
- Unified shared confirmation dialogs, the one-time activation-code modal, local portrait crop dialog and Owner chat request dialogs with the same 96%-opaque porcelain G2 treatment, 28 dp signature-glass corners, semantic InkPrimary/InkSecondary contrast and the transient elevation token. The Owner chat target dropdown uses the same transient material/shape. The background remains a real blocking dialog scrim; no false live-backdrop-blur effect was introduced.


## 2026-12-06 canonical repository branch-tip audit

- Re-audited all 35 live branch tips in the canonical repository. The first pass found one stale feature branch, `feat/light-glass-ui-rebuild`, whose tip still contained an obsolete `ui/designsystem` and `ui/newui` implementation. It had no open pull request.
- Preserved that branch's existing commit history, then moved its branch tip to the current zero-based experience tree with commit `d93f54c280d343cfd89f37cf727faa9ef1594f3a` (parent: previous branch tip `23baf41f57bee0360ee1124557a7b07ca6c9ea49`). The obsolete UI files are no longer present at that branch tip.
- Re-read the updated branch tree and canonical `main`: neither contains the rejected `ui/screens`, `ui/theme`, `ui/v2`, `ui/designsystem`, or `ui/settings` paths, the old font directory, or the enumerated old vault/logo images. All 35 branch tips in this canonical repository now pass this legacy-path check.
- This is a branch-tip cleanup, not a rewrite of Git history. Old commits remain in repository history for traceability.
- Scope note: the separately named repository `shadman122001/-foliovault-backend` is a different, older repository and is not the canonical project named by this specification. It was not modified during this audit; do not describe the entire GitHub account as globally free of old UI while that separate repository remains untouched.
- No build, test, lint, CI, APK, emulator or physical-device verification was run. The full-UI-first verification gate remains unchanged.

## 2026-12-06 scene-specific atmosphere and glass finish

- Corrected the original single-photo treatment to follow the user brief's screen-specific background direction. Welcome uses the Banff lake photo; authenticated Owner Overview/Documents use the misty evergreen forest photo; Recipient routes and other Owner destinations use distinct photo-free pearl/ice/cyan/opal gradients; the protected Reader remains matte G4 and triggers no photo request.
- The `FolioExperienceNaturalPhoto` component selects one scene URL at a time and retains the bounded HTTPS, 12 MiB encoded-response, 1600-pixel maximum-edge, RGB_565 and RAM-only lifecycle rules. The Welcome surface credits both photographers. Source page/licence and intended screen use are recorded in the natural-photo manifest.
- Owner and Recipient destinations now have restrained role/route-specific background gradients; the visual difference is carried by scene treatment rather than repeating one wallpaper behind every route.
- G1 signature glass now uses a static directional sheen, a multi-stop pearlescent gradient border and translucent fill. G2 transient acrylic uses a lighter top sheen and gradient edge. G3 information surfaces remain opaque; G4 Reader remains matte.
- These are authored static material cues, not live backdrop blur or physically simulated two-dimensional refraction. The procedural 3D vault retains its separate authored glass materials.
- This is a source-level visual correction only. No build, compilation, rendered screenshot, accessibility run, memory/network measurement or physical-device acceptance was performed.


## 2026-12-06 resumed source-only review

- Re-read the current canonical `main` tree and the active experience root, MainActivity, Owner/Recipient access, documents, upload, devices, profile, security, chat, library, Reader, adaptive scaffold, vault portal, shared state surfaces, photo loader and theme sources.
- The active route tree is wired through `MainActivity.kt` to `FolioVaultExperienceRoot`; the new root composes the existing Owner/Recipient ViewModels and preserves the secure-window/lifecycle hooks.
- Owner routes include access, overview, documents/search/detail, PDF upload, devices/revocation, chat inbox/thread/request, security/credential rotation/revoke-all/sign-out and local profile/avatar. Owner chat already has a width-aware inbox/thread split on expanded panes; Owner document detail uses list-detail split when width/height allow.
- Recipient routes include access/bootstrap/activation/add-grant, home, multi-grant library/detail, device profile and chat picker/thread. Recipient library and chat use list-detail split on sufficiently expanded windows.
- Reader source includes continuous page flow, visible-page requests, per-page retry/loading/error states, zoom/pan plus explicit zoom/page controls, privacy veil, close sequencing and a single animated Lamp progress value that drives cable/shade/bulb and page illumination. The page bitmap itself is not modified.
- A marker scan of the active Owner/Recipient access, devices, profile, security, library/chat, vault, shared-state, photo and theme source files found no TODO/FIXME, demo placeholder, fake-data or "coming soon" markers. This is a textual source scan only; it is not compilation or a behavior proof.
- Added `FOLIOVAULT_29_IMAGE_REFERENCE_TRACEABILITY_AND_CROSS_OS_MATRIX_2026-12-06.md`, mapping all 29 reference images individually to intended product surfaces and recording whether each concept is applied, partial, principle-only or intentionally rejected. It also records Apple, Fluent 2, KDE, COSMIC, GNOME, Android adaptive and WCAG-to-source mappings.
- Reconciled `VAULT_VISUAL_DIRECTION.md` with the current implementation: Banff lake is Welcome G0; misty forest is authenticated Owner Overview/Documents G0; Recipient and other Owner destinations use photo-free gradients; Reader remains matte G4. Both photos remain CDN-backed with native gradient fallback.
- **Still not verified:** Kotlin/Gradle compilation, runtime route behavior, rendered screenshot fidelity, TalkBack, keyboard/pointer focus, contrast ratios on composite backgrounds, font-scale/short-height layouts, foldable/tablet postures, photo crop/memory/network behavior, Lamp physical appearance, Reader scroll/revocation under real server responses, and physical-device performance.
- The user-approved gate remains unchanged: no build, lint, test, CI, emulator, APK or deployment until the complete Owner + Recipient UI source is finished and the pre-test report is delivered.


- Completed a fresh text-marker scan across all 23 Kotlin files in `ui/experience` on the reviewed branch. No TODO/FIXME, "coming soon", placeholder/demo, fake-data or dummy-data markers were found. This is a static text scan only.
- Added an explicit TalkBack-readable semantic description to the Reader privacy veil so the paused/hidden-page state is represented as an announced semantic node as well as visible text and the Return to document action.
- Updated vault visual direction documentation to match the active source exactly: Welcome uses the Banff lake image; authenticated Owner Overview/Documents use the misty forest image; Recipient and other Owner routes use photo-free gradients; Reader remains matte G4. The prior contradictory description has been removed.
- Verified that the individual 29-image traceability matrix and cross-OS principle-to-code matrix are committed on main. All 29 references have an explicit disposition, including ideas intentionally not adopted as product features or themes.


## 2026-12-06 continued Owner/Recipient completion pass

### Owner and Recipient interaction corrections
- Owner Devices now exposes the real server-side messaging-policy reset operation. A confirmation explains that this affects the messaging policy tied to the cryptographic device key only; it does not restore a revoked grant or re-enable a disabled document. The ViewModel reports the server's actual `affected_records` result. Device revoke and policy reset are mutually blocked while either operation is active.
- Owner chat request decisions now expose only pending Recipient-originated requests for Accept/Decline. An Owner-originated pending request is shown as awaiting Recipient response. The Recipient can submit a new request after a previous request has been declined, with copy distinguishing which party declined.
- Both Owner and Recipient chat threads show server-backed sent/read receipt information when available, expose timeline refresh, and scroll to the newest message after timeline updates.
- Successful Owner/Recipient request create/accept/decline mutations are reflected locally before the follow-up timeline refresh. If refresh fails, the confirmed mutation is retained and the error is displayed rather than restoring stale pending actions. Creating a new Owner conversation clears the previously selected thread so the old conversation cannot appear beneath the new title.
- Owner inbox rows and Recipient grant-chat picker selection are disabled while the corresponding timeline fetch is busy, preventing a selected conversation/device from getting out of sync with a rejected in-flight ViewModel request.
- Recipient local unlink waits for local-store success before leaving grant detail. Failure remains visible and retryable; successful deletion is observed by the route state and returns to the remaining library or activation flow.
- The Recipient add-document Back label now says "Back to workspace", while first-time activation continues to say "Back to role selection". Add-document cancellation is owned by the root route once rather than being invoked twice.

### Reader, Vault and layout refinements
- Reader privacy veil disables page navigation, zoom and Lamp controls; the Lamp retracts and dims while privacy is active, then returns to the user's previous Lamp preference after the veil is dismissed. Close remains available. The protected page bitmap remains unmodified and is not written to disk.
- The Reader Lamp is a visible hanging fixture in the reader canvas. One animated progress value controls its cable, shade, bulb and warm ambient reading-canvas illumination. The same value retracts it before system Back/Close.
- The authorization reveal is scrollable and its Continue action remains disabled until the door-opening sequence completes (or the reduced-motion path snaps directly to completion).
- The procedural vault shell uses a warmer creamy pearl body, satin-lilac trim, translucent milky opal door, diffuse pearl backplane and restrained rose/lilac/cyan edge inlays. The Blue System Core remains a separate blue crystalline/circuit object; it is not recolored to the opal palette.
- Adaptive list/detail and chat panes now use content-width thresholds that allow split composition at useful tablet widths after the navigation rail/sidebar has been accounted for. Compact phone layouts remain one-pane. Overflow menus use the transient porcelain/acrylic G2 material treatment.
- Welcome, Owner/Recipient access, authorization reveal and Reader content now honor Android safe-drawing insets while their scene/background remains edge-to-edge.

### Final source-only repository review
- Current canonical `main` tree: 168 tracked files at the reviewed tree snapshot; no matches for the rejected UI package directories, old UI font directory, old launcher/vault image names or removed legacy color resource.
- The active experience package contains 23 Kotlin source files. A fresh static scan found no TODO/FIXME, coming-soon, sample/demo/fake/dummy/placeholder markers and no duplicate import lines in those files.
- The Owner startup instrumented-test assertion was updated to check the new `OWNER AUTHENTICATION` screen heading instead of the deleted/obsolete post-navigation `Owner space` button. This updates test source only; no test was executed.
- Source paths and state coverage now include Owner access, overview, searchable documents/detail, PDF upload, device/security/session controls, local profile, chat inbox/request/thread, Recipient bootstrap/activation/add-grant, home/library/grant detail, local device profile, chat request/thread, protected Reader, Lamp, vault approach/authorization reveal, and compact/medium/expanded plus fold-aware navigation.
- Remote folders, remote profile sync, and other unsupported API features remain absent rather than simulated.
- **No Gradle sync, Kotlin compile, lint, test, CI, emulator, screenshot render, APK build, deployment or physical-device acceptance was run.** This source-completion checkpoint is the pre-test boundary requested by the user; the next permitted step is to deliver the pre-test report and wait for the user's approval before any build/test/verification work.


## User-directed visual-scope expansion — 2026-12-06

The user reaffirmed that the full cross-OS research, all 29 images in `refimg.zip`, the saved Milky Opalescent Vault / Blue System Core references, and the nature/glass/gradient direction are governing requirements. The source archive was inspected as a 29-image contact sheet and the light-mode reference board was inspected at full resolution. The four approved light desktop sections remain the dashboard, PDF reader, profile and messaging; dark-mode app screenshots were not treated as the target theme.

### Additional source implementation

- G0 now uses the Banff lake on Welcome and the documented misty evergreen forest across Owner and Recipient routes, including access and workspace screens. Route-specific opacity is reduced on message/security/profile-heavy screens.
- The forest photo sits over route-specific pearl/opal/sage gradient combinations. The nature photograph is a subordinate atmosphere, not a content surface.
- The protected Reader explicitly selects no nature photo and remains matte G4.
- Owner and Recipient overview metric surfaces now use bounded G1 signature glass; detailed records, message bodies and status information remain on stable G3.
- The forest loader enum is `MISTY_FOREST` and is shared by both workspaces.
- `RefImg/fav.jpeg` (image 09) is recorded as a nature-backed glass-workspace composition reference only. Its provenance is not established by the archive, so it is not copied into production assets.
- A separate file named `favimg.jpg` was not present in the available FolioVault Library/source folders. If that exact file is a different reference, it remains an unresolved input rather than being silently replaced by another image.

### Source-only consistency checks after the visual update

Verified in the current GitHub source:
- Root and loader both reference/define/map `MISTY_FOREST`; no stale `OWNER_FOREST` enum reference remains.
- Reader-open state returns no natural-photo variant.
- Owner and Recipient route-specific photo opacity branches are present.
- `NatureMist` and `NatureCanopy` gradient tokens are defined.
- Owner and Recipient metric surfaces use G1.
- The documented G0/G1/G3/G4 boundaries remain in place.

These are source-text consistency checks only. They do not prove Kotlin compilation, runtime image loading, contrast, layout, memory behavior, visual fidelity, or device acceptance. The existing build/test gate remains unchanged.



## Source accessibility and reference-matrix consistency pass — 2026-12-06

- Owner document rows expose a semantic Button role through their clickable surface.
- Recipient grant rows expose a semantic Button role and announce whether the grant is currently selected, in addition to the visible selected state.
- Updated image 20 traceability: the current root applies misty-forest G0 to Owner and Recipient access/workspace routes, not only authenticated Owner Overview/Documents. This supersedes the earlier narrow coverage wording in the initial source review section.
- The update remains source-only. TalkBack, keyboard focus traversal, selected-state announcement and contrast in composed screenshots still require the post-source verification phase.

## Additional source completion pass — 2026-12-06

### Fold-aware Reader and vault framing
- The active Reader now reads FoldingFeature bounds in app-window coordinates and converts them to the safe Reader container.
- A separating vertical fold can show a left control pane, measured hinge gutter and right protected page pane, subject to minimum usable pane width and height.
- A separating horizontal fold can show controls in the upper pane, a measured hinge gutter and the continuous protected page workspace in the lower pane. The upper controls pane requires at least 280dp so toolbar and page controls are not intentionally compressed.
- If the separating hinge leaves insufficient usable space, the Reader shows a resize/close instruction rather than spanning protected pages across the hinge.
- Book and tabletop routes share the same LazyListState, ViewModel page fetch/retry callbacks, zoom/pan state, Lamp progress and privacy veil. Returning to a compact/non-separating window uses the regular single-pane Reader.
- Lamp page illumination is a restrained UI overlay on the currently visible page region; it does not alter the server-rendered page bitmap.
- Welcome and authorization reveal camera distance now uses the aspect ratio of the actual 3D portal viewport.
- SceneView PBR and unlit material instances are explicitly disposed through MaterialLoader.destroyMaterialInstance.

### SceneView dependency compatibility
- Current committed pins: AGP 9.5.3, Gradle 9.9.2, Kotlin/Compose 2.4.21, Compose BOM 2026.09.00 and compileSdk 37. Java/Kotlin target 21 and minSdk 24 remain.
- The prior AGP 9.3.1 / compileSdk 36 combination was below SceneView 4.79.0's published requirements; project build metadata now matches the current official minimums.
- The Gradle wrapper's 9.9.2 distribution checksum is set from the official Gradle checksum register.

### Accessibility refinements
- Owner document rows and Owner chat conversation rows expose Button roles and selected state where relevant.
- Recipient grant rows and Recipient chat picker rows expose Button roles and selected state to accessibility services.
- These improve source semantics; TalkBack, keyboard focus traversal, screen-reader wording and physical-device accessibility remain unverified.

No Gradle sync/build, dependency resolution, test, lint, CI, emulator, screenshot, APK, deployment, GPU profile, TalkBack or physical-device test was run.

## Final UI source-only completion checkpoint — 2026-12-06

### Newly closed source gaps
- The protected Reader now uses physical hinge coordinates for vertical book and horizontal tabletop compositions. Controls and protected page viewport occupy separate physical panes; insufficient pane dimensions trigger a resize/close state rather than spanning protected content across the hinge.
- Compact Reader continues to use the single-pane toolbar, continuous page list and footer controls. Book/tabletop branches share the same ViewModel, LazyListState, visible-page requests, retry callbacks, zoom/pan, Lamp progress and privacy veil.
- Reader Lamp page light now has a restrained rendering overlay over the visible page area while the source page bitmap remains unmodified.
- Welcome and authorization reveal use aspect-responsive camera framing for the SceneView/Filament vault.
- SceneView PBR and unlit MaterialInstances are explicitly released with MaterialLoader.destroyMaterialInstance.
- SceneView 4.79.0 build metadata is aligned with AGP 9.5.3, Gradle 9.9.2, Kotlin/Compose 2.4.21, Compose BOM 2026.09.00, compileSdk 37 and Java/Kotlin target 21. minSdk 24 and targetSdk 36 remain unchanged.
- Custom Owner document rows, Owner chat conversation rows, Recipient grant rows and Recipient chat-picker rows expose Button semantics; selection is also exposed where a current selected item exists.

### Final source-only repository review
- Re-read all 23 Kotlin files in app/src/main/java/com/example/ui/experience/ and MainActivity. No duplicate imports or TODO/FIXME/demo/fake/dummy/placeholder/coming-soon markers were found in the 23 experience files.
- MainActivity composes FolioVaultExperienceRoot and retains existing Owner/Recipient ViewModels, FLAG_SECURE policy, lifecycle privacy veil and window-focus callbacks.
- The current main tree has no rejected legacy presentation package directories, old font directory or enumerated retired vault/logo visual assets. Legacy commits remain in Git history for traceability; the separate historical repository is outside this canonical-tree audit.
- The source tree contains the complete route set: Welcome/authorization; Owner access, overview, documents/detail, upload, devices, security/session and local profile; Recipient bootstrap/activation/add-grant, home/library/detail/device profile; Owner/Recipient chat; protected Reader/Lamp; compact/medium/expanded, vertical book and horizontal tabletop adaptive paths.
- The UI remains Light Mode only. Nature G0 is present on Welcome and Owner/Recipient routes, with route-specific opacity and pearl/opal/sage gradients. Reader remains photo-free matte G4. ZIP imagery remains reference-only unless independently licensed.
- Unsupported remote folder CRUD/profile sync/favourites/trash/cloud-sync surfaces remain absent rather than simulated.

### Verification boundary and handoff
- This is a source-completion/pre-test checkpoint. No Gradle sync, dependency resolution, Kotlin compile, lint, unit/UI/Android test, CI, emulator render, screenshot capture, APK, deployment, GPU profiling, TalkBack session or physical device/foldable acceptance was run.
- The previous gate remains: after this full Owner + Recipient source-completion report is delivered, wait for the user's explicit approval before the section-wise build/test/verification sequence.
- Rendered visual fidelity, contrast over actual image/glass composites, responsive behavior, focus/TalkBack, photo decode/memory, Filament GPU performance and physical foldable behavior are still acceptance checks—not source-level claims.

## Nested fold-pane guard — 2026-12-06

Final foldable source review found that a very wide unfolded device could theoretically satisfy an inner list/detail width threshold after the outer physical book split had already been selected. Added a separating-fold guard to Owner document detail, Recipient library detail and Recipient chat split decisions. Owner Chat's inbox/thread split now independently checks the same separating-fold state. This keeps the measured physical hinge as the only top-level pane boundary and avoids nested list/detail panes inside a physical book/tabletop composition.

This correction is source-only. The final read-back confirms the guard in all three root split decisions and in Owner Chat. No foldable device or emulator was used.
## Per-page Reader interaction completion — 2026-12-06

- Continuous Reader zoom/pan now uses a page-number keyed in-memory transform map rather than one global transform shared by the full document.
- Pinch/drag on a page updates only that page's zoom and pan. Explicit zoom controls operate on the current visible page reported by the Reader ViewModel.
- Previous/Next navigation preserves the destination page's transform; returning to an already viewed page restores its prior in-memory transform.
- Opening a different device-bound document grant clears the prior document's transform map and scroll position so page state cannot leak between documents.
- Transform state is transient Compose memory only. It does not write document content or page pixels, and it does not persist outside the current Reader composition.
- Source read-back checks confirm all three compact/book/tabletop page viewport call sites pass the page-transform map, each lazy page reads its own transform, and gesture callbacks write back with the page number.

This is source-level interaction implementation only. No pinch/scroll/render behavior has been compiled or device-tested.
## Chat moderation capability boundary — 2026-12-06

- Owner and Recipient chat UI renders the server-returned message moderation status/reason and request status. Owner inbox renders the server-returned unread count. Sent/read receipts use server timestamps where supplied.
- Current Android API surface exposes chat inbox/timeline, request creation/accept/reject, message send and the Owner device policy-reset endpoint. The backend's moderation behavior is a rule/phrase-based message filter with violation counters/policy ban and Owner reset.
- No Android/backend route contract was found for per-message report, user block, conversation close/reopen or an Owner moderation-review queue. Those controls remain absent rather than simulated; the server-side ChatConversation.is_closed model field alone does not supply an operational client contract.
- The Owner Devices screen exposes the real policy-reset endpoint with a confirmation and explains that it does not restore a revoked grant or re-enable a disabled document.

## Final Reader transform and shared fold-state refinement — 2026-12-06

- Per-page transforms are now scoped to the exact grant tuple (server URL, document ID and device ID). Switching grants clears the previous page transforms and scroll position; separate documents cannot inherit another grant's page zoom/pan state.
- The zoom control reads the current page selected by the Reader ViewModel. Pinch/pan gestures update only the page item that received the gesture. Previous/Next navigation no longer resets the destination page's saved in-memory transform.
- The Root is now the single WindowInfoTracker fold observer. It passes the same fold information to the adaptive workspace scaffold and Reader; Owner Chat receives the same separating-fold Boolean. This avoids redundant posture observers and prevents nested split panes inside a physical fold layout.
- Source read-back confirms one rememberFolioExperienceFoldInfo() call in the active UI tree's Root, with the shared value passed to the scaffold, Reader and Owner Chat.

No build, compile, performance profile, emulator, TalkBack or physical-device/foldable acceptance was run.
## Launcher identity and monochrome icon refinement — 2026-12-06

- Confirmed the adaptive launcher artwork is a new FolioVault pearl-glass enclosure around the blue crystalline/circuit core; no retired legacy launcher image is referenced by the adaptive icon XML.
- Corrected the round adaptive icon's monochrome layer to reference the dedicated monochrome vector rather than the full-colour foreground artwork.
- This is a resource/source correction only; launcher rendering on Android 13+ themed icons has not been visually/device tested.

## Continuation update — 2026-12-07 (source-only; verification hold remains)

- Recipient navigation now names the collection **My folder** and presents a separate folder surface with the current device's protected grant count. Recipient Activity exposes current access state and an explicit unconnected-notification state; no sample alerts are fabricated.
- Owner Activity now has separate Renewal approvals and Notifications views. The UI explicitly states that the 24-hour Owner approval inbox and general notification feed are not backed by the current API. Recipient manual token refresh is explicitly distinguished from Owner approval.
- Owner unread chat counts are surfaced on the Messages navigation item. Navigation overflow menus use the bounded opalescent acrylic treatment; unread badge contrast was corrected.
- Reader now gates the continuous page list on the first protected page, uses one viewport-level visible-page loading indicator, and supports per-page tap-to-toggle 2× zoom while retaining pinch/drag and continuous vertical scrolling. Previous/Next and page-jump controls are intentionally absent.
- Warm Lamp / Bedtime Mode is a Reader-only optional switch (default off). One animated travel state drives the black pendant/cable, bulb, fully black reading surround and page-light transition. Warmth and Intensity sliders are exposed in a G2 settings popover. The low-alpha warm BlendMode.Screen pass is display-only and never mutates or exports the protected bitmap; the broad background spotlight is removed so the lighting effect stays on PDF pages. Privacy veil retracts/dims the lamp.
- Reader status surfaces, error/loading live regions, Owner portrait/crop sliders, and Lamp controls received accessibility labels/state descriptions. Upload and security forms were moved away from oversized G1 hero glass to durable content surfaces.
- Source-only fixes included missing Compose imports and route/parameter wiring. MainActivity still hosts FolioVaultExperienceRoot; the rejected legacy UI package/layout tree remains absent from the current Android source tree.
- No Gradle build, lint, unit/UI test, CI dispatch, emulator run or APK build was started. The repository workflows are callable/manual rather than push-triggered, preserving the agreed verification hold.
- Backend-dependent follow-ups remain intentionally unimplemented in this UI phase: Owner 24-hour renewal-approval API, general notification feed/push registration, remote folder CRUD, and server-side full-document preparation/progress. The UI labels these boundaries instead of presenting fake functionality.
