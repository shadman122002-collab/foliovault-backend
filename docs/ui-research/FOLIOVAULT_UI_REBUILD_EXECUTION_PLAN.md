# FolioVault — UI Rebuild Execution Plan

**Date:** 2026-12-04  
**Target repository:** `shadman122001/foliovault-backend`  
**Target branch:** `main` (approved UI source and planning documentation only)  
**Source baseline:** `113434384ee078ff95e33bf9a8d4f25c973f33d9`  
**Status:** Both approved reference boards were reviewed on 2026-12-04. The Light Glass theme, projected blue-cube vault, authorization-gated reveal, Owner session bootstrap, independent document hydration state, searchable libraries and device list, dedicated document detail flows, continuous protected reader with page-progress UI, local Owner profile/avatar with guarded crop/save/delete lifecycle, bounded and retry-friendly PDF upload, live service health, adaptive single-list layouts, short-screen scrolling, reduced-motion handling, confirmed destructive actions with busy guards, activation-code clipboard lifecycle cleanup and expiry handling, localized server timestamps, explicit loading/error/empty Owner states with Retry, improved muted-text contrast, and synchronous protected-window flag are committed on `main`. Source-only review is ongoing. The redesign remains in progress. No builds or tests have been run.

## 1. Governing decisions

1. The previous UI is rejected in full. No old screen layout, navigation composition, component styling, or visual assets may be reused as a design foundation.
2. Rebuild the Android presentation layer from zero in native Kotlin / Jetpack Compose.
3. Preserve required business logic, data models, API contracts, device binding, cryptographic proof-of-possession, token handling, privacy veil, and protected-viewer behavior.
4. Light Mode only for this redesign.
5. Use the approved futuristic blue luminous cube and lightweight 3D glass vault as the signature onboarding / authorization visual. It must not become a traditional heavy bank safe.
6. Apply the researched G0–G4 material hierarchy: atmospheric base; signature functional glass; transient soft acrylic; stable tinted content surfaces; matte PDF reading canvas.
7. No fake server data. Unsupported product capabilities must not be presented as operational.
8. No build, test, lint, CI, APK, or deployment activity until the complete Owner and Recipient UI redesign is finished. Section-wise verification comes only afterward, in the user-approved order.

## 2. Current source inventory

### Presentation files to replace, not reuse visually

- `app/src/main/java/com/example/MainActivity.kt` — current application shell, role switching, lifecycle wiring, protected-viewer flag handling.
- `app/src/main/java/com/example/ui/screens/ActivationScreen.kt`
- `app/src/main/java/com/example/ui/screens/DocumentVaultScreen.kt`
- `app/src/main/java/com/example/ui/screens/OwnerConsoleScreen.kt`
- `app/src/main/java/com/example/ui/screens/ProtectedPageViewerScreen.kt`
- `app/src/main/java/com/example/ui/screens/CommonComponents.kt`
- `app/src/main/java/com/example/ui/theme/Color.kt`
- `app/src/main/java/com/example/ui/theme/Theme.kt`
- `app/src/main/java/com/example/ui/theme/Type.kt`

The existing drawable vault images and current logo are not automatically approved assets. Do not reuse them as the new visual foundation.

### Functional layers to preserve and connect to the new UI

- `app/src/main/java/com/example/ui/viewmodel/OwnerViewModel.kt`
- `app/src/main/java/com/example/ui/viewmodel/RecipientViewModel.kt`
- `app/src/main/java/com/example/data/VaultRepository.kt`
- `app/src/main/java/com/example/data/FolioVaultApi.kt`
- `app/src/main/java/com/example/data/ApiModels.kt`
- `app/src/main/java/com/example/security/DeviceKeyManager.kt`
- `app/src/main/java/com/example/security/KeySecurityLevel.kt`
- `app/src/main/java/com/example/security/RequestProofSigner.kt`
- `app/src/main/java/com/example/security/SecureBindingStore.kt`

Do not rewrite these layers merely to make the UI easier to draw. If a presentation contract needs a change, isolate it and preserve the security invariants in the research brief.

## 3. Verified functional scope

### Recipient capabilities present in the current code/API

- First-run / activation flow using HTTPS server URL and single-use activation code.
- Multiple independent document grants on one Android device.
- Document list with real document metadata, access status, and per-grant access issues.
- Open protected document, navigate pages, retry a page, renew the token, and unlink a local binding.
- Viewer privacy veil and memory-only page bitmap lifecycle.

### Owner capabilities present in the current code/API

- Owner authentication and session lifecycle.
- Upload a PDF with title, recipient label, and owner note.
- List uploaded documents and their actual metadata.
- Generate one-time activation codes.
- Enable / disable document access.
- Revoke a bound device.
- Rotate Owner credentials and revoke all Owner sessions.
- Existing public health endpoint returns service status and storage-backend identifier; the Android app now reads and displays those live fields.

### Capabilities not currently exposed by the inspected API

- Remote folder creation / rename / move / delete (folder CRUD).
- A synchronized Owner profile-image endpoint; the current Owner portrait is stored locally with `LocalOwnerAvatarStore`.

### Messaging capability verified in current source

Chat is not blocked: current `ApiModels.kt`, `FolioVaultApi.kt`, `VaultRepository.kt`, both ViewModels and backend chat routes expose real conversation requests, inbox/timeline, request decisions, message send and presence fields. The active Owner and Recipient messaging UI uses those existing operations and renders only returned API fields. Do not add fake conversations or invent server-side presence values.

## 4. Screen and flow work order

Screen compositions are mapped from the retrieved boards. Board 1 supplies screen inventory, navigation intent and task relationships only. Board 2 supplies Light Mode material, tone and visual hierarchy only from its white/light panels; dark panels are excluded. The old-bank-vault imagery in the motion storyboard is not used as the vault design because the later approved blue-cube / lightweight-glass-vault direction takes precedence.

1. **Design-system foundation:** type scale, spacing, semantic colors, surfaces G0–G4, elevation, border/reflection language, iconography, motion and accessibility tokens.
2. **Vault onboarding and authorization:** full-screen blue geometric core, glass-vault architecture, camera approach / activation / reveal states, loading and failure states, and reduced-motion alternative.
3. **Recipient experience:** first-run activation, document library, multiple-grant states, empty/loading/error/revoked/disabled states, document details, profile shell if supported, and protected reader.
4. **Owner experience:** sign-in, dashboard, document library, upload flow, document details, activation-code issue/share state, bound-device management, security/session settings, credential rotation, and profile shell.
5. **Cross-screen behavior:** navigation, dialogs, sheets, contextual actions, banners, loading feedback, offline/server error states, large text, compact/expanded layouts, and focus/accessibility behavior.
6. **Unsupported server features:** remote folder CRUD, cloud sync and remote profile synchronization remain blocked because no supporting backend contract has been verified. Messaging is supported by the existing API/ViewModel/backend routes and is part of the active Owner/Recipient UI; do not fabricate records or presence.

## 5. Design and engineering gates

### Gate A — reference-board review (completed 2026-12-04)

- Retrieved and visually reviewed `01-Full-App-Reference.png`, `02-Light-Mode-Reference.png`, `FolioVault_UI_Reference_Pages.pdf`, and `FolioVault_UI_Reference_Atlas_12_Pages.pdf` from the user's Library.
- Board 1 is authoritative for screen inventory, information hierarchy, navigation intent and relationships between tasks; its dark styling is not used.
- Board 2 contributes only white/light app panels to the Light Mode design. Dark UI panels are ignored. Its opening-vault storyboard is motion/sequence reference only.
- The user's later blue luminous cube and lightweight glass-vault approval overrides the storyboard's old mechanical bank-safe object styling.
- Mobile layouts are derived from Board 1's phone compositions, with Board 2's Light Mode material language applied; wide/tablet compositions are taken from the Light panels in the Atlas.
- A screen-to-capability map is recorded in section 11. No API capability may be invented to make a reference screen look complete.

### Gate B — rendering feasibility

The current project has now been deliberately aligned with the official SceneView 4.79.0 release tag: AGP 9.5.2, Gradle 9.9.2, Kotlin 2.4.21, Compose BOM 2026.09.00, compileSdk 37, Java/Kotlin JVM target 21 and 16 KB native-library alignment. SceneView 4.79.0 is the active Filament renderer dependency. JDK 21 is required to compile and consume its Java 21 bytecode. This was a reasoned toolchain decision, not an incidental visual dependency change. Existing minSdk 24 and targetSdk 36 remain unchanged.

Compose `Modifier.blur` is surface blur, not automatic backdrop blur. Default to controlled translucent/tinted materials unless a bounded, compatible backdrop technique is proven.

### Gate C — complete implementation

- Implement every approved Owner and Recipient screen in sequence.
- Do not run tests or builds while any redesigned section remains incomplete.
- Keep backend and security behavior unchanged unless the user separately authorizes that work.
- Keep the research and implementation decision records distinct.

### Gate D — user-authorized verification

Only after the entire UI redesign is complete:
1. Run section-wise CI/UI checks in the agreed order.
2. Fix issues before moving to the next section.
3. Run full CI at the end.
4. Build an APK only after the required final verification and user-approved physical UI acceptance.

## 6. Current blockers and scope mismatches

The reference-board blocker is resolved; both boards and the extracted reference atlases are available in the user's Library. They are not copied into the repository as duplicate assets.

The remaining implementation constraints are capability mismatches, not missing design input:

- The current checked-in Android API contract exposes Owner authentication, Owner document upload/list/access controls, activation-code generation, device revocation, Recipient activation/grants, token renewal, document metadata, and protected page-image retrieval.
- The checked-in API does not expose folder CRUD, favourites, trash, cloud sync or shared-document discovery. Do not render these as working product features or populate them with sample records.
- Chat threads/messages are supported in the current checked-in Android DTO/API/Repository/ViewModels and backend chat routes; the earlier no-chat statement in this plan is superseded.
- A server-synchronized Owner profile endpoint is not present; Owner portrait storage remains local-device only.
- Owner avatar selection requested for the app is a local-device preference only unless a profile API is separately approved; it must not imply server synchronization.
- The Recipient ViewModel requests individual server-rendered pages lazily, tracks per-page loading/errors, and retains a three-page in-memory cache. The new reader uses a continuous vertical list plus explicit Previous/Next, zoom in/out/reset controls, pinch zoom and bounded pan. It remains pending runtime verification after the entire UI is complete.
- No external social sign-in, signup, forgot-password flow, email/password Owner login, or persistent “remember me” control exists in the current Owner auth API. The Owner entry must use the actual passphrase-only contract; Recipient activation remains a separate one-time-code flow.

Any new server capability requires separate product/API approval. No backend/schema/API change is part of this UI-only phase.

## 7. Verification status

- Latest repository and `main` commit inspected.
- Android source inventory inspected through GitHub.
- Functional API surface and both ViewModel state/action contracts inspected.
- Both approved reference boards and the two extracted PDF atlases visually inspected, including the relevant PDF page images.
- Official Android adaptive, accessibility, and Compose blur guidance reviewed.
- SceneView Android rendering and compatibility guidance reviewed.
- The new isolated Light Glass design-system foundation was fetched back from GitHub and inspected.
- No legacy screen layout or old screen implementation was used as a design reference.
- New presentation code is now committed: Light Glass tokens/theme/surfaces, animated vault-entry shell, Owner/Recipient screens and navigation, continuous protected reader, local avatar storage/crop, and Owner service-health display. Source-level review has been performed only; no Gradle build or test has been run.
- **No Gradle build, tests, lint, CI, APK, or deployment run.**


## 8. Historical implementation log — pre-reset Light Glass source snapshot

> **Historical only:** the source files and milestones in this section describe an earlier implementation before the UI reset. Do not treat those paths, screens, or capability statements as current. The active source is documented in sections 10–14 and the resumed audit appendices.

**Foundation commit:** `d2e922beb65b2a74a8ffce2988eb61132b63eee1`  
**Latest recorded source milestones:** `14dca49b3e3cf287734bc4a3e5c39f9c47704d9d` (projected 3D cube and glass vault), `727fbe26d3b6417c67c36c5a9d750d6bf2281d52` (Owner/Recipient document detail flows), `6f9c4d31804154e653eecba59b47feaf7f4203dd` (local library search), `9a0017b1b607d14dc5b2a13889cfa8683b9c0414` (authorization reveal), `7ae9a79aaa5e2767207867a3a9625eb499bdbb98` (document/page request identity), `41131e04f644f8b0eaf3e11aa17a59b9bf9ccca0` (confirmed access and credential rotation), `38da9dd6af039a1126cb98a5f9f8f0e20402acdc` (privacy-veil page-request guard), `36ab3af2a65fc39d1e22b1e28aa73b2c9a129117` (device search and metadata), `0919f2fc2282051bbb390d225fa2834ad424dbca` (shared-note copy), `7b7065241e5e468b02fb9e4838541f7f8dd854be` / `458b2a68d1ae0f626b5888dd4deb1d2865034a9d` (retry-friendly upload flow), `8adfb796e6c8f9d219882ea8f1b6e4ad14512743` (activation-code window protection), `2e130e95b616a04ec828ec7fe78394c1bc3b1096` (responsive form/detail widths), `f6727530c945f5fb1753c84815ffd526b004ce8b` (compact Recipient card actions), `74601fb245ffd33795d4f831cf947ac5ea7414d3` (short-screen scroll behavior), and `18fbff390fa62e414b19e1fca8f36b2d4f62dac1` (activation-code copy feedback and clipboard clearing), `939cf0048e217ceffccbc2beba55529df9ad3c00` (activation-code state clearing on Owner expiry), `6bc094628686e82d143bdb4682c4d8fe4afae37d` (activation/password keyboard types), `d2a4cfcf9d7b5f394e8bbac139c7c5d91ccf3568` (upload/auth expiry state ordering), and `51bbe1281290824f80a92827aa3eb5601927a5c8` / `90f4513ba75323ac311d0a9e799b599812f4a304` (conditional clipboard clearing on dialog disposal/dismissal), `3ebdcfc0a25d5c7a83f2642cfe775ad60d2a03ce` (Recipient device ID detail), `57cb0a1ae303160e017eb01a45ab74cbb73499c7` (automatic token-renewal explanation), `fcf87b20b204be288cb1d0a2023affc62bf18bd7` (accurate activation status), and `fcee20d6f0be64d801c3590f6c68567de453b70a` (localized Owner timestamps), `fcf87b20b204be288cb1d0a2023affc62bf18bd7` (activation status labels), `57cb0a1ae303160e017eb01a45ab74cbb73499c7` (Recipient auto-renew explanation), `58d1bb1a118529bd3fb9ac20d712d2e99a1f28c2` / `98c1e7d86896dda72012e674e96a286b9e749313` (reader progress), and `b772aea61cbb278388b1bcb6d5cab44ed0a87850` (busy-guarded confirmation actions), `90de4c8928cc3b4a6f788395b01a8727a78e9d6b` / `fa3478da40e898e9d20e1c3252693ed690cd87f4` (loading, failure and empty Owner list states), `b795481ecbd8965b5e879050961ccd13fc37481f` / `82ec0fa9b1feccc66dd208dd271a921f6e14651e` (Owner session bootstrap), `ed2cb5035c05d5daabcb18969cf45ad21fa2666e` / `a16e015e3a2214b86c6f8648b0ea31a93627606f` (separate document hydration/error state), `7f0d69c8e0b358538914653f073b55b8416cca64` / `d5b41a034bcc4a1b1336c9288a1819d490b6ae34` / `ec9f018fdd282b4b00cb9802f5b290ba2601c6e8` (single lazy-list layouts), `0a0cc1b8f1e3f2ec076f328b1cd661b1b1bf0326` (scrollable Owner Overview), `4f0a6a50ff032c67384471a18e850ff397a594de` (responsive detail-value rows), `f1a0c2a81337c9982ccdcbe2d9c958908413082b` (muted-text contrast), and `75cbef69a693ca6e149508d5b0bbe6f9c91d3372` (avatar slider persistence), `a213e7ebd4a1ad4a7e4ba6f43d3ae78621e0f8d2` / `a1bd596289a410102c7a8f46989c20077ba97fa6` (guard crop source and retry errors), `12a9f0e3c0015826e07c040855a6a3c992f32a8d` / `884d7df2180385b4225f40ccb792076ee6a011a5` (verifiable local avatar deletion), `dcc4dcdd0929137cb811638d3f9aea9a8d545f46` (verify saved portrait before UI replacement), and `dc26e70d8508f23e30b20c34eb12af5edf137c14` (confirm photo removal), `8bdd4865fa88eaaf6acc8656871a6e72af11c1fc` (scroll crop body and freeze gestures while saving), and `34dfa56081840185c90f76eddabdc3c328e221d0` (busy-guard Owner Overview upload), `151760f20df6c4f72a696da47a3c05b7ee4eccbd` / `b6ea33646dba687c17f9e0f9f1d804aac40b3beb` (separate health refresh callback), `8a5b60a2d2b9e2c5f42dc153af4195f72916d81a` (explicit Recipient unlink label), `1e0716312fc80d1e42ccc43fc8c1e12d8cba7d79` / `6562a15ea7af95f4789ce839542fc08654937dce` (compact role switch), `8cc4f8a2a08529edf5e6fe6271bef770ebdd2cfd` (short Owner bottom-nav labels), `f35bdc2c58d0fe7ebc352f349f3405dbca4ba774` (stale-record refresh notices), `263e3fc67e74139ac2aadd0f8c3009676a552502` (status-bar inset), and `79958d065ffb7877069329e9f1a8a637ce376573` (service health semantic states), `8cc4f8a2a08529edf5e6fe6271bef770ebdd2cfd` (compact Owner bottom-navigation names), `263e3fc67e74139ac2aadd0f8c3009676a552502` (edge-to-edge status-bar inset), `f35bdc2c58d0fe7ebc352f349f3405dbca4ba774` (stale-list notice), `fbddb63ff782dd3ef22b91366185c114201bb856` / `978e3d6d3fc72a1f6304c39139f22e6e5f5e4c57` (detail/device action and refresh feedback). `275cc9028504d7380aa6bddd835d5dcec1e56537` (disable role switching during busy/sensitive Owner dialogs). `fee977ac0b2efc325cd8a3d6baaf96da975c5a8a` (clear persisted Owner token on session invalidation). `76b9368abc699be942dc2a7b03f57bd30a6d1da3` / `58cbf968bd6a97594abbdbbddc64d6e462d7f70f` (truthful local/remote Owner sign-out results). `7697f2bd8d536a42fbdb6ee67451702035350dcd` / `b86baa3535ee833a712e386c1b5a31786158a10e` / `cfe18aa0d11f5ce1054923b75205c026e3c5ae3b` (secure Recipient activation entry and clear code on role exit). `19cd16af8f4b8dce273f72f0eeea095175cecf0b` (authentication keyboard actions). `622127524b431be480bd93e475a2d1db484a89ff` (propagate network coroutine cancellation). `b5bd7798852dcd388036dab45862d052598ccdda` (disable duplicate Recipient Add-access navigation while busy).  
**Representative implementation commits:** `c883852e053046db3ab4c62d2a92a003f4afe4df` (new workspace shell), `65d2d1ab9b9b550a8abde8eb43603f9cbad9c986` (application wiring), `7d3d98e2c0abb84269f5debf7a3f3b53aa19d1e8` (continuous reader), `eb13a2d70e1256d24e8b825323690bbc3a1d3a89` (local profile), and `2c27d399d3f3a8937ea1c9cb9e1c44c7b2787482` (live health card).

Historical source file from the pre-reset implementation:

`app/src/main/java/com/example/ui/designsystem/FolioVaultDesignSystem.kt`

This file is not part of the active `ui.v2` presentation path and must not be restored or treated as the current design system.

It introduces:
- New pearl / mist / cool-sky Light Glass palette with the luminous blue/cyan vault-core accent.
- Semantic success, warning, danger and focus colors.
- A shared spacing scale, shape scale and elevation scale.
- `FolioVaultGlassSurface`: a bounded translucent/tinted surface with a restrained edge highlight and elevation. It intentionally does not misrepresent Compose surface blur as backdrop blur.
- `FolioVaultAtmosphere`: a calm mist/blue gradient with subtle mountain-and-water silhouettes.
 
At that historical stage this design-system file was active from `MainActivity`. It was later removed during the UI reset; the active presentation now uses `ui/v2/FolioVaultTheme.kt` and `FolioVaultAppRoot.kt`. The current Activity's lifecycle hooks and `FLAG_SECURE` enforcement are described in the current source map. The superseded five-file `ui/v2` package has since been deleted from `main`; the active presentation root and theme now live under `ui/experience/`.

### Implemented presentation milestones

- **Vault entry (historical snapshot):** the earlier implementation used a projected Canvas cube and role-selection reveal. That presentation was removed during the reset. The current welcome uses the procedural SceneView/Filament 4.79.0 vault and camera approach; Owner reveal is gated by the existing authenticated-session state; document hydration and service health then load independently in the Owner workspace. Recipient reveal is tied to the successful one-time activation state. The scene itself never grants access.
- **Recipient (historical snapshot):** the earlier implementation included one-time activation, local multi-grant library, details, read/renew and local unlink. The current Recipient workspace additionally has Home, Library, Messages and a Profile destination named “This device”; it shows only real local binding/key/token state, not a fabricated account identity.
- **Owner (historical snapshot):** the earlier implementation included passphrase-only sign-in, overview/documents/device administration, upload/activation-code dialogs, credential rotation, session revocation and local portrait. The active zero-based implementation in `app/src/main/java/com/example/ui/experience/owner/` retains these real flows and presents the pearl header, adaptive navigation, stale-record/refresh states, local portrait EXIF normalization, and API-backed messaging. Sensitive Owner credentials remain transient; leaving Security clears them and updates `FLAG_SECURE` state. Upload buffers remain 20 MiB bounded and are zeroed by the ViewModel in `finally`.
- **Reader (historical snapshot):** this earlier reader note predates the current explicit controls. The active protected reader is continuous and server-rendered, with lazy page requests, page retry, a three-page in-memory cache, Previous/Next, zoom out/in/reset, pinch zoom and bounded pan. Its integrated Lamp uses one progress value for cable, shade/body, bulb and low-opacity page lighting; it retracts before reader close. Privacy veil and `FLAG_SECURE` remain connected through Activity lifecycle/window focus.
- **Profile:** a premium custom default portrait and optional device-private compressed portrait with image selection, drag/zoom crop, and a persisted user-adjustable 128 KB–1 MB cap (512 KB default). The cap is persisted when the slider adjustment finishes. Local avatar files are atomically replaced and interrupted saves can recover from the backup file. It does not synchronize or participate in Owner authorization.
- **Service health:** Owner overview calls the existing `/api/v1/health` endpoint and displays actual status, storage backend and server time. Initial load, refresh-in-progress and last-successful snapshot after a failed refresh are distinguished. No capacity or usage values are fabricated.
- **Library/device interactions:** local search across title, recipient label and notes in both document libraries and across device label/document title/key fingerprint in Bound Devices. Device rows and document-detail device sections display actual key algorithm, security level, fingerprint, bound/last-seen/revoked timestamps where present. Dedicated Owner and Recipient detail routes retain the underlying server record as the only source of displayed fields. No remote search or unsupported folder behavior is implied.
- **Confirmation and form handling:** access enable/disable, local unlink, device revocation and Owner session revocation use confirmation in card and detail paths. Confirm/cancel actions are disabled while their corresponding request is busy to prevent duplicate submissions. Owner passphrase rotation uses a confirmation step, matching new-passphrase field and show/hide controls; failed requests retain inputs and successful credential-version change clears them. The PDF upload dialog has a bounded scroll region for compact screens; it closes only on a confirmed server success and retains metadata inputs on failure.
- **Shared-note semantics:** the current API exposes `owner_note` to Recipient metadata and the Recipient UI displays it. The UI now labels it as a note shared with the recipient; it must never be described as private Owner-only content.
- **Timestamp semantics:** server timestamps are localized for Owner document creation, activation expiry/consumption, device bind/last-seen/revocation, and activation-code expiry. Activation summaries use only `is_consumed` / `is_invalidated` flags and the provided expiry value; the UI does not invent an `is_expired` field.
- **Adaptive layouts:** shared compact / medium / expanded window-width classification, compact bottom navigation, medium navigation rail, expanded sidebar, and measured book/tabletop fold layouts; fold pane geometry is recalculated after the scaffold's window origin is measured. The root uses split panes for wide Owner document details, Recipient grant details and Recipient conversations. Authentication/detail/profile/security forms retain bounded widths, while Welcome and authorization reveal scroll on short-height windows; recipient grant cards reserve the primary width for Read, with renewal in the detail view.
- **Owner session/data hydration:** the initial Owner role shows a neutral saved-session check before presenting the sign-in form. Document-list loading, completed hydration and document-list failure are separate ViewModel states; unrelated upload, credential or device-action errors cannot be mistaken for an empty-list fetch failure. The hydration flags reset on sign-in, sign-out, session revocation and session expiry. Owner chat's new-request selector uses a safe fallback before the first device is manually selected, and Recipient timeline load failures expose a retry action.
- **Scrollable library/dashboard structure:** Recipient Library, Owner Documents and Bound Devices now use one root lazy list for their headers, feedback, search, states and records. Owner Overview is vertically scrollable and retains only the four most recent document rows. Owner document fetch errors with no cached records are shown as retryable errors rather than false empty-vault states; cached records remain visible with a stale-data warning when refresh fails. Upload and workspace-exit actions are guarded while Owner operations are busy.
- **Detail/accessibility refinements:** shared detail-value rows use stacked labels and values instead of a fixed side-by-side label width, allowing long identifiers and localized values to wrap on narrow screens. The muted metadata text token was darkened from #74879A to #5D7082; its calculated contrast is about 5.12:1 on white and 4.75:1 on the app atmosphere surface.
- **Profile preference handling:** avatar size-limit persistence now occurs when the slider interaction finishes rather than on every drag update.
- **Owner profile image lifecycle:** crop dismissal is blocked while saving so the source bitmap cannot be recycled during background processing. Save errors are shown inside the crop dialog and clear on retry. The newly written portrait is read back before replacing the currently displayed bitmap. Local deletion returns a real success/failure result for the current, temporary and backup files; the UI asks for confirmation and retains the displayed portrait if deletion fails. The avatar-size and crop-zoom sliders are disabled during image writes.
- **Profile disposal/cancellation cleanup:** the profile tracks bitmaps returned by in-flight avatar loads and image decodes until ownership transfers to Compose state. Disposal releases any still-pending results. If the screen leaves while a crop/save job is active, recycling of the selected source bitmap is deferred until that job completes or cancels, avoiding use-after-recycle and abandoned bitmap leaks.
- **Profile crop dialog responsiveness:** crop guidance, preview and zoom controls scroll within a bounded dialog body on compact-height displays. Position gestures and zoom are disabled while the source bitmap is being written.
- **Owner action serialization:** Overview's upload entry is disabled while another Owner operation is busy, avoiding overlapping refresh/action and upload-result transitions.
- **Service-health refresh isolation:** the Owner Overview health-card action calls the existing health endpoint directly; it no longer refreshes the document list as a side effect. The Overview/Documents/Devices refresh controls continue to reload document records.
- **Owner-modal role isolation:** the header's Owner/Recipient switch is disabled while either role is busy, while an Owner upload dialog/request is active, or while a one-time activation-code dialog is visible. This prevents Owner-only dialogs and sensitive activation codes from remaining onscreen after changing roles.
- **Recipient activation-code protection:** the existing non-toggleable `FLAG_SECURE` window guard now also activates while the Recipient one-time code field contains a value. Switching from Recipient to Owner clears the activation code and cancels any in-progress add-document form state, preventing the hidden role from retaining a sensitive code.
- **Authentication keyboard behavior:** the Recipient activation code uses the uppercase ASCII keyboard and submits on the keyboard's Done action; Owner sign-in submits on Done when the minimum passphrase length is met; advanced vault-server URL fields use a URI keyboard. Visible buttons remain available as an alternative.
- **Recipient navigation busy states:** the compact bottom-bar and expanded navigation-rail “Add access” actions are disabled while the Recipient ViewModel is busy, matching the Library button and preventing a second activation/add flow from opening during activation or token renewal.
- **Repository cancellation semantics:** shared Retrofit calls, direct protected-page HTTP retrieval and server-clock synchronization now rethrow `CancellationException` before mapping ordinary network/IO failures. This preserves structured cancellation when the reader is veiled/closed and lets the existing job-completion cleanup release late results instead of surfacing a misleading generic network error.
- **Owner session invalidation:** whenever an authenticated Owner API action reports an expired, revoked or missing session, the ViewModel now invokes the repository logout path before clearing the visible session state. This also clears the persisted local session token, preventing a stale token from being restored as authenticated on the next app launch.
- **Owner sign-out semantics:** local credential/session state is always cleared first. The repository now returns remote logout failures instead of silently discarding them, and the UI distinguishes “signed out on this device” from “remote logout was not confirmed.” Session-expiry handling reuses the same local token-clearing path before returning to sign-in.
- **Compact application header and navigation:** below 420dp, the brand and Owner/Recipient switch stack rather than compete in one row; the custom header consumes the status-bar inset under edge-to-edge rendering. Owner bottom-navigation labels shorten to Home/Docs while the full screen titles and expanded navigation rail retain their more descriptive labels.
- **Cached-record disclosure:** if a document refresh fails after records have loaded, Overview, Documents and Bound Devices explicitly identify that the visible rows are previously loaded records rather than silently presenting stale data as a fresh response.
- **Detail and device action feedback:** Recipient document details receive renewal/read/unlink errors and success messages from the Recipient ViewModel. Owner document details receive access/code/device action feedback separately from background document-list refresh errors. Bound Devices separates revoke-action feedback from list-refresh failure, so each screen can explain what failed without misclassifying its data state.
- **Service-health semantics:** the health indicator differentiates loading/unchecked, healthy, non-`ok` server status and request-error states with the existing semantic palette. Its refresh action calls only the health endpoint; it does not implicitly reload document records.
- **Recipient action naming:** the card's local unlink control uses a link-off icon and an explicit accessible name rather than a generic “More actions” description.

### Deliberate limits / not yet complete

- The selected implementation is a SceneView/Filament 4.79.0 procedural PBR vault scene. It uses an opalescent pearl enclosure, translucent hinge-mounted door, radial lock, blue crystalline core with circuit traces, and cool/warm point lighting. The door progress remains tied to server-authorized reveal state; the old Canvas-projected vault was removed.
- The active `ui.v2` source currently contains Owner welcome/authentication, Overview, Documents/list-detail, Bound Devices, Messages, Security & Sessions, local Profile/avatar, upload and activation-code dialogs; Recipient activation, Home, Library/list-detail, Messages, device-centric Profile; and the protected continuous reader with integrated Lamp. Compact, medium and expanded compositions are present. This is not declared source-complete: ongoing work and source corrections are still being made. No build, test, lint, CI or APK work has been run.
- Messaging is supported by the current Android DTO/API/Repository/ViewModels and backend chat routes; Owner and Recipient chat surfaces use those existing contracts. Remote folder CRUD, cloud sync and remote profile synchronization remain unavailable and must not be fabricated.

**Historical source review:** the original scan in this section inspected pre-reset paths. It is not the current review record. The active source review and later findings are recorded in the resumed audit appendices. Source read-back is not a Kotlin compiler or runtime validation.

**Current gate:** the full UI redesign remains in progress. Continue completing and auditing Owner/Recipient UI and source requirements in sequence. Do not run Gradle sync/build, lint, tests, CI, APK or emulator/device verification until every approved UI surface and state is complete; only then may the user-approved section-wise verification phase begin.


## 9. Repository ownership and active target confirmation

The repository ownership change is explicitly acknowledged:

- **Current canonical owner:** `shadman122001`
- **Current canonical repository:** `shadman122001/foliovault-backend`
- **Default branch:** `main`
- **Former owner mentioned by the user:** `SH55052`
- **Working rule:** all future FolioVault GitHub inspection and commits for this work target the canonical `shadman122001/foliovault-backend` repository. Do not write to, fall back to, or treat the former-owner namespace as the canonical target.

Verified against GitHub repository metadata on 2026-12-04. The repository is private and active (not archived).

## 10. Updated 3D-rendering compatibility decision — 2026-12-05

The first exploratory pin to SceneView 4.18.0 was withdrawn after inspecting the exact tag's Android module build file: despite the current Quickstart's legacy-toolchain note, that tag's source config also sets Java/Kotlin target 21. FolioVault therefore aligns with the current SceneView 4.79.0 release tag.

Committed toolchain baseline:
- SceneView 4.79.0
- AGP 9.5.2
- Gradle wrapper 9.9.2
- Kotlin / Compose compiler plugin 2.4.21
- Compose BOM 2026.09.00
- compileSdk 37
- Java and Kotlin JVM target 21; JDK 21 build runtime
- 16 KB native-library alignment
- Existing minSdk 24 and targetSdk 36 retained

The values were cross-checked against the exact SceneView 4.79.0 release tag's version catalog, wrapper and Android module build file, alongside Android AGP 9.5 compatibility notes. SceneView 4.79.0 is the actual Filament renderer dependency.

Current source implementation:
- FolioVault3DPortalV2.kt builds a procedural PBR Filament scene: pearl enclosure/plinth, translucent hinge-mounted door, radial lock hardware, blue layered crystalline core with circuit traces, and cool/warm point lights.
- FolioVaultAppRoot.kt places the scene on the welcome surface and drives the door pivot from progress during the server-authorized reveal. Camera orbit is enabled on welcome and disabled during reveal.
- The previous Canvas-projected vault has been removed. The remaining Canvas in the reader is used only for the Lamp light field.

Verification boundary: source/configuration changes only. No Gradle sync, dependency resolution, compilation, lint, tests, CI, emulator render, screenshot, APK, or physical-device acceptance has run. Runtime verification remains deferred until the full Owner/Recipient UI redesign is complete.

Primary sources:
- SceneView 4.79.0 changelog: https://sceneview.github.io/docs/changelog/4.79/
- SceneView 4.79.0 release: https://github.com/sceneview/sceneview/releases/tag/v4.79.0
- SceneView 4.79.0 versions: https://github.com/sceneview/sceneview/blob/v4.79.0/gradle/libs.versions.toml
- SceneView 4.79.0 Android module build: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/build.gradle
- SceneView 4.79.0 SceneScope API: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/SceneScope.kt
- SceneView 4.79.0 SceneView API: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/SceneView.kt
- Android AGP 9.5 release notes: https://developer.android.com/build/releases/agp-9-5-0-release-notes
- Android AGP compatibility table: https://developer.android.com/build/releases/about-agp

## 11. Current active work state

- **Owner dashboard refinement (2026-12-05):** the Owner Overview now uses a responsive two-column composition at expanded widths, separating service health, document metrics and upload action from the recent-document list; compact windows retain the single-column flow. The health-card refresh is explicitly wired to its independent health endpoint callback, separate from document-list refresh.
- **Recipient library refinement (2026-12-05):** at wide window widths, the library and selected document details now remain visible in an adaptive list-detail split pane; compact and medium widths retain the focused full-screen detail flow. The selected grant receives a clear visual outline, while all document actions and status continue to use the existing Recipient ViewModel and repository contracts.
- **Recipient Home dashboard (2026-12-05):** a separate Home destination now summarizes only the current device's saved grants, tokens currently in memory and grants with access issues. It offers Quick Access to actual persisted grants and routes to the full Library, document details, protected reader or Add Access. It does not invent recent-activity timestamps, folders, sync status, messages or server capabilities; the metrics are derived from current bound-grant records.
- **Recipient Home/Library navigation (2026-12-05):** both destinations are now selectable in compact bottom navigation and the expanded sidebar; the active workspace title follows the selected destination. Add Access returns to Library when cancelled or completed; Back from Library returns to Home, while Back from details returns to the grant list. Owner-to-Recipient role entry resets to Home.
- **Expanded primary-action consolidation (2026-12-05):** the expanded workspace sidebar is the single persistent entry point for Owner Upload PDF and Recipient Add Access. Corresponding in-content CTAs are hidden on expanded layouts, while compact and medium layouts retain their page-level actions. Empty states also suppress duplicate actions when the sidebar already provides the same operation.
- **Selected list-detail card refinement (2026-12-05):** when a document/grant is selected in an expanded Owner or Recipient list-detail workspace, its left-hand card becomes a highlighted summary and removes duplicate Details/Read/Issue Code/access-toggle/unlink controls already available in the adjacent detail pane. Unselected cards retain their quick actions.
- **Expanded workspace header refinement (2026-12-05):** the header title and description now reflect the active Owner destination (Overview, Documents, Bound Devices, Security & Sessions or Profile) or Recipient Home/Library destination.
- **Recipient local unlink concurrency (2026-12-05):** local binding removal now enters the shared busy state before touching storage, rejects duplicate operations, and surfaces a retryable local-storage error on failure. The success message continues to state explicitly that this local action does not revoke server-side authorization.
- **Recipient entry escape routes (2026-12-05):** first-time activation now has a visible Back to vault welcome action, and local-bootstrap failure offers both Retry and a return to welcome. Leaving activation invokes the existing clear-code action.
- **Entry request back-navigation guard (2026-12-05):** system Back is disabled while Owner session bootstrap/sign-in or Recipient activation is in flight; Recipient Library Back is likewise disabled during local mutations. The visible Recipient activation Back control follows the same busy guard, preventing a late result from completing behind an exited entry flow.
- **Owner document library refinement (2026-12-05):** at wide window widths, selecting a document from the Owner Documents destination keeps the searchable document list beside its detail and device-management pane. Compact and medium widths retain the focused full-screen detail flow; selecting a recent document from Overview still opens its full-screen detail rather than changing the user's current destination.
- **Owner security refinement (2026-12-05):** the Security & Sessions screen now adapts to expanded windows with a two-column credential-rotation and session-controls composition; compact and medium windows retain the stacked form. Existing passphrase visibility, validation, credential-version clearing, busy guards, confirmation dialogs and server-backed session actions are preserved.
- **Owner Bound Devices refinement (2026-12-05):** expanded windows now pair the searchable device list with a binding-overview panel containing counts derived from the loaded server records and an explanation of the one-active-device-per-document rule. Stale-data status remains explicit after refresh failure. Key-level and fingerprint fields are described as server-reported metadata; the screen does not claim hardware attestation.
- **Owner Profile refinement (2026-12-05):** the profile screen now adapts to expanded windows with a two-column identity and local-settings composition; compact and medium windows retain the stacked layout. The portrait picker, configurable 128 KB–1 MB local size cap, crop/save/delete lifecycle, local-only storage disclosure and unchanged Owner authentication identity are preserved.
- **Recipient activation refinement (2026-12-05):** expanded windows now present the blue-cube vault introduction beside the activation form; compact windows retain the vertically stacked flow. The one-time activation code remains the only required credential, server URL stays in the optional advanced connection section, and the existing IME submit, busy-state and server error/status feedback are preserved.
- **Owner sign-in refinement (2026-12-05):** expanded windows now present the blue-cube vault introduction beside the passphrase-only Owner sign-in form; compact windows retain the vertically stacked flow. The server URL remains optional advanced connection configuration, and the existing passphrase validation, visibility toggle, keyboard submit and authenticated-state transition are preserved.
- **Protected reader surface refinement (2026-12-05):** individual server-rendered pages now sit on a solid matte white G4 canvas rather than a translucent glass surface. The reader information panel clarifies that original PDF bytes remain server-side; page delivery, watermarks, memory-only handling and privacy-veil behavior are unchanged.
- **Owner document detail refinement (2026-12-05):** expanded layouts now separate the document summary and latest activation from access control and bound-device management. Compact layouts remain a single scrollable column. Access toggles, code generation, device revocation and refresh/error disclosures still use the existing Owner state/actions.
- **Recipient document detail refinement (2026-12-05):** expanded layouts separate grant metadata/device security from reading and local-unlink actions; compact layouts remain stacked. The distinction between removing the local binding and revoking server authorization remains explicit, and unlink confirmation is protected by the busy state.
- **Owner upload refinement (2026-12-05):** the upload dialog now presents the chosen PDF, accepted 20 MB limit, recipient label, document title and optional shared note in a clearer sequence. Keyboard actions and submit enablement use the same existing upload contract; server processing and byte-buffer ownership are unchanged.
- **Form/backend limit alignment (2026-12-05):** Owner PDF upload inputs now enforce the backend's exact title (180), recipient-label (120) and shared-note (500) character limits locally and show live counts. Owner sign-in and rotation passphrase inputs enforce the API's 256-character maximum; rotation also validates the current credential's 8–256 range, the new credential's 14–256 range, and that the two credentials differ before issuing the request.
- **Owner sign-in screenshot protection (2026-12-05):** `FLAG_SECURE` is now active while a non-empty Owner sign-in passphrase remains in ViewModel state, in addition to its existing Recipient activation, generated activation-code and protected-reader conditions. Successful sign-in and explicit exit clear the passphrase state as before.
- **Owner credential-rotation screenshot protection (2026-12-05):** the Security screen reports only a Boolean indicating whether one of its local current/new/confirmation passphrase fields is populated. The MainActivity combines that signal with the existing sensitive-state conditions when applying `FLAG_SECURE`; the passphrase strings themselves remain local to the screen and are cleared on credential-version change or screen disposal.
- **Owner security single-flight guard (2026-12-05):** sign-in, credential rotation, revoke-all and sign-out now reject concurrent requests at the ViewModel boundary, covering rapid repeated taps and duplicate keyboard/button submission. The UI busy states remain as the interaction-level guard.
- **Recipient single-flight guard (2026-12-05):** local bootstrap retry, activation, manual token renewal, protected-reader entry, Add Access and local unlink now reject duplicate work while the Recipient ViewModel is busy. Local unlink enters busy state before storage mutation and reports recoverable failure; navigation controls continue to respect that same shared state.
- **Owner mutation single-flight guard (2026-12-05):** upload, activation-code generation, document access toggles, device revocation and list/health refresh now reject overlapping requests at the ViewModel boundary. A distinct duplicate PDF buffer is zeroed immediately; if a rapid repeat references the same active array, it is not zeroed until the original upload completes. The active buffer reference is identity-tracked only and released in the upload `finally` block.
- **Owner activation-code refinement (2026-12-05):** the server-issued one-time code now has a focused, high-contrast display with explicit expiry, copy-again and clear-clipboard actions. Existing clipboard ownership checks and the activity-level `FLAG_SECURE` condition while a generated code is present remain intact.
- **Activation lifecycle status refinement (2026-12-05):** consumed and not-consumed activation records now use neutral/informational tones rather than the green active/success treatment; invalidated records retain the danger treatment. The label remains tied to the server-provided lifecycle fields.
- **Recipient selection cleanup (2026-12-05):** removing a selected grant from the wide library clears the selected-detail identifier while the local unlink operation proceeds, preventing a stale detail pane from remaining selected after the grant disappears.
- **Vault reveal refinement (2026-12-05):** the blue-cube vault now opens two projected front-glass panels outward during the authorization-gated reveal animation. The movement is driven by the existing reveal progress only; it does not grant access or replace server authorization. Reduced-motion mode opens directly to the final reveal state.
- **Accessibility token refinement (2026-12-05):** the shared interface primary blue and muted text tokens were darkened to meet WCAG AA contrast against their intended primary/button and mist-surface backgrounds. The brighter blue remains in the projected vault-core artwork, preserving the signature cube treatment.
- **Owner credential keyboard flow (2026-12-05):** the credential-rotation form now moves through current and new passphrase fields with Next, and the confirmation field can request rotation with Done only when the existing 14-character/match/busy validation permits it.
- **Recipient role-exit secret cleanup (2026-12-05):** the application shell now always invokes the activation-state clearing action when switching out of Recipient mode, covering both first-time activation and Add Access. This clears an unfinished one-time code and releases `FLAG_SECURE` only when no other protected content/code remains.
- **Entry back-navigation cleanup (2026-12-05):** Android Back from first-time Recipient activation now clears an unfinished one-time code before returning to the welcome screen; backing out of Owner sign-in also clears the unfinished passphrase. The existing focus-safe `FLAG_SECURE` calculation then follows the remaining protected UI state.
- **Owner secret lifecycle cleanup (2026-12-05):** switching from Owner to Recipient clears any unfinished sign-in passphrase, and leaving the Security screen explicitly clears its local current/new/confirmation passphrase fields. Successful server actions, credential-rotation rules and session handling are unchanged.
- **Expanded navigation refinement (2026-12-05):** the 88dp rail is replaced with a labelled 224dp Light Glass workspace sidebar on expanded screens, including an Owner Upload PDF action and Recipient Add Access action. The top header now carries the active workspace title when the sidebar is present; compact screens retain the bottom navigation, with Owner labels shown only for the selected item below 420dp. The sidebar scrolls vertically and its labels can wrap at large text sizes.
- **Navigation/status accessibility refinement (2026-12-05):** selected role and sidebar-destination state are now exposed through Compose selection semantics; dynamic server status and error notices use polite live-region announcements. The controls retain their existing labels, visual selected state, busy behavior and server-action wiring.
- **Small-screen and large-text metric reflow (2026-12-05):** Recipient Home metrics become full-width horizontal rows below 520dp; Owner Overview metrics and Owner document-summary metrics stack below 480dp. Metric labels wrap instead of being cut off, compact bottom-navigation icons expose their destination names to assistive technology, and the expanded PDF reader's information/security pane scrolls independently on constrained-height windows. These are source-level layout/accessibility refinements; actual TalkBack, 200% font-scale and device acceptance remain part of the frozen later verification phase.
- **Compact navigation density refinement (2026-12-05):** below 380dp, Recipient bottom navigation shows persistent labels only for the selected Home/Library destination while the Add Access control remains available; compact Owner navigation similarly retains the selected label. Every navigation icon now has its destination's accessible name.
- **Complete long-text wrapping pass (2026-12-05):** sidebar labels, service-health messages, device/document metadata, document names in Owner/Recipient cards, protected-reader title and the selected PDF filename no longer use arbitrary line-count ellipses in their primary display paths. Scrollable parent surfaces absorb the additional height at enlarged font scales. Accessibility acceptance with TalkBack and 200% font scaling remains unverified until the frozen device verification phase.
- **Large-text action sizing refinement (2026-12-05):** primary action buttons across the main shell, profile, and reader now use minimum-height constraints rather than fixed heights, allowing controls to grow with system font scaling while preserving at least 46–54dp touch height. The PDF picker action follows the same rule.
- **Protected reader privacy-veil refinement (2026-12-05):** the veil now has an explicit Close protected reader action in addition to system Back. It still replaces all rendered page content while active; the activity-level screenshot-protection and in-memory bitmap lifecycle remain unchanged.
- **Protected reader zoom refinement (2026-12-05):** server-rendered page images now support pinch zoom up to 3.5×, bounded panning, double-tap reset and an explicit accessible Reset zoom button. The reader remains a continuous list of server-rendered watermarked bitmaps; no PDF decoder, source bytes, export or disk cache was added to Android.
- **Reader gesture arbitration refinement (2026-12-05):** transform recognition now requires two active pointers, so a one-finger drag on an unzoomed page remains available to the parent continuous vertical list. Two-finger pan/zoom is bounded to the page viewport; the 3.5× cap and accessible reset controls remain.
- **Long-document reader list refinement (2026-12-05):** the continuous reader now uses a count-based lazy page provider instead of allocating a page-number list proportional to total document length. Per-page lazy requests, scroll position, the three-bitmap memory cache and retry/error state remain unchanged.
- **Vault material refinement (2026-12-05):** the projected glass enclosure now rests on a slim pearl plinth with restrained blue-white edge illumination. The shared Light Glass atmosphere adds one low-opacity liquid-glass ribbon and small refractive water-drop details behind content surfaces; no expensive blur or new rendering dependency was introduced.
- **Recipient bootstrap recovery (2026-12-05):** local vault initialization now has a cancellation-safe error state and Retry action if DataStore access fails. A failed local read is not represented as a genuinely empty library, and the encrypted binding format and server authorization contracts are unchanged.
- **Owner reveal copy correction (2026-12-05):** the reveal now says “Opening Owner workspace” rather than asserting authentication has just been revalidated, because a restored in-memory session may still be awaiting its first server-backed refresh.
- **Vault entry responsive composition (2026-12-05):** expanded windows now place the projected vault scene beside the role-selection or authorization-status content; compact/short windows retain the centered scrollable sequence. The authorization reveal uses the same responsive split, with door-opening progress and reduced-motion behavior preserved. The header uses the full brand treatment when no authenticated/bound workspace navigation is present, avoiding a duplicated brand on expanded workspace screens.

These are source-level UI changes only and remain pending the later authorized section-wise verification gate.


- Repository owner corrected and verified as `shadman122001`.
- Canonical `main` branch is the only GitHub target for this project work.
### Historical pre-reset implementation snapshot (superseded)
- The following milestones describe the earlier Light Glass screen set and projected Canvas-vault implementation. That source was later removed/reset and is not the active presentation path.
- Its source-level notes about a continuous reader, profile crop, service health, adaptive navigation and privacy-veil work remain historical context only; do not interpret them as runtime validation or as a statement that the UI redesign was complete.
- The active source map, capability state and current read-back evidence are in sections 14–35 and in `FOLIOVAULT_RESUMED_UI_IMPLEMENTATION_AUDIT_2026-12-05.md`.
- The active implementation remains in progress. Runtime, TalkBack, large-font and physical-device acceptance remain unverified until the user-authorized section-wise phase.


## 12. Reference-board reconciliation and screen-to-capability map

### Reference sources and permitted use

- `01-Full-App-Reference.png` — use for mobile/wide screen inventory, navigation intent, and task grouping only. Its dark visual theme is not used.
- `02-Light-Mode-Reference.png` — use only the clearly white/light panels for Light Mode materials, density, color relationships and visual hierarchy. Ignore dark panels.
- `FolioVault_UI_Reference_Pages.pdf` — the cover explicitly separates the vault storyboard from the app boards and says only the white/light panels (labelled 14–17) define Light Mode.
- `FolioVault_UI_Reference_Atlas_12_Pages.pdf` — use its light-labelled wide/tablet panels (09–12) for responsive structure and Light Mode treatment.
- **Repository asset check (2026-12-05):** both original reference boards remain preserved in the user's Library folder `/FolioVault Design References/` and in the persistent saved-reference collection. Their underlying file bytes are WebP despite `.png` display names. Optimized 480×320 WebP repository previews are now committed under `docs/ui-references/reference-boards/`: `01-Full-App-Reference-preview.webp` (Git blob `7dee2af8111285b519a148c7658ea776833202b7`) and `02-Light-Mode-Reference-preview.webp` (Git blob `58ae4962f7ab4cc9895d62aae9b145755292e4f7`). The originals remain in Library; the committed copies are reduced-size visual references, not replacements for the originals.
- The storyboard's mechanical dark safe is only a camera/motion sequence reference. The product vault is the later-approved luminous blue geometric cube/core framed by a lightweight translucent glass architecture.

### Screen map

| Order | Screen / flow | Authoritative structure | Real current-state contract | Treatment |
|---|---|---|---|---|
| 1 | Brand reveal / vault welcome | Board 1 vault-entry composition and storyboard progression | App-local introduction only; never signal authentication success | G0 atmosphere, new blue cube + glass architecture, restrained G1 controls |
| 2 | Owner sign-in | Board 1 sign-in hierarchy, adapted to Light Mode | Owner passphrase only; server URL may remain an advanced connection setting | G3 readable form surface; no social sign-in, email/password, signup, forgot-password, or remember-me fiction |
| 3 | Recipient activation | Separate recipient entry flow | HTTPS server URL + one-time activation code; Keystore-backed device key is created by existing logic | Light G1 authentication surface over calm G0; clear single-use-code explanation |
| 4 | Recipient library / home | Board 1 mobile library/home hierarchy; Light material language from Board 2 | Real locally bound grants, server metadata, access issues and token state only | G3 document rows/cards; no invented folders, favourites, shared, recent, trash or sync meter |
| 5 | Recipient document details | Derived from document row and supported actions | Title, recipient label, note, page count, file size, access state, renew token, open, unlink local binding | G3 metadata and explicit security status; unlink text must say server authorization is unchanged |
| 6 | Protected PDF reader | Board 2 light reader material hierarchy and wide/tablet pane split | Server-rendered watermarked page bitmaps only; lazy per-page UI state with a three-page in-memory cache | G4 matte page canvas; continuous vertical reading; privacy veil and FLAG_SECURE remain mandatory |
| 7 | Owner dashboard | Board 2 light dashboard hierarchy | Actual documents from Owner list; service status only from health endpoint | Quiet G0 background and G3 summary/content areas; never invent storage capacity or aggregate sync state |
| 8 | Owner document library/detail | Board 1 list/detail intent adapted to available Owner metadata | Real upload list, activation status, enabled status, bound devices and labels | G3 content, clear enabled/disabled/revoked states |
| 9 | Owner upload | Derived from the real Owner upload contract | PDF bytes chosen through system picker; title, recipient label, note shared with the recipient; original PDF is sent for protected server processing; truthful busy/success/error feedback | G3 form surface; no fake byte progress or fake upload result |
| 10 | Activation-code issue/display | Derived from Owner document actions | Real single-use code and expiry returned by server; expose only while the real result is active and allow safe copy/share of code | Focused G1/G2 reveal over G3 detail; avoid storing or logging the code |
| 11 | Bound-device management | Board 1 security/device detail intent | Actual bound-device IDs/labels, key security level, last seen/revocation state; Owner revoke action | G3 security list and explicit irreversible-action confirmation |
| 12 | Owner security/session settings | Board 1 profile/settings hierarchy adapted to real actions | Credential rotation, revoke all sessions, local sign-out, credential version/session expiry | G3 readable settings; no fake notification/appearance/cloud settings |
| 13 | Profile shell | Board 2 light profile hierarchy | Local Owner profile image preference only if implemented locally; identity remains server Owner identity and must not change auth | G3 profile surface; no claim of cloud synchronization |
| 14 | Messaging / inbox | Board 1 and Board 2 messaging panels | Existing chat API/DTO/ViewModel routes: request, inbox/timeline, accept/reject, messages and presence metadata | Display only real conversation/request/message/presence fields; no fabricated contacts, unread counts or online status |

### Cross-screen rules

- Rebuild the navigation shell and all presentation components from zero; this map does not authorize reuse of old screen code or visuals.
- Phone UI follows Board 1's mobile interaction intent while adopting Board 2's light palette/material treatment. At medium/expanded widths, use the Board 2 light dashboard/reader/profile/messaging compositions as responsive references without copying desktop chrome literally.
- Keep one coherent Owner/Recipient role boundary. Owner controls must not appear in Recipient mode, and Owner auth/session state must not leak into Recipient presentation state.
- All lists, counts, labels, status banners and enabled states must come from current ViewModel/API state. Empty states must remain genuinely empty.
- The document reader cannot expose PDF bytes, keys, original file download, export or unprotected share.
- Authentication or vault-unlock animation is presentation only; the app may reveal authorized workspace data only after its existing authentication/activation call succeeds.
- Do not add a dependency or change toolchain as an incidental part of visual implementation.

---

## 13. Resumed UI work — 2026-12-05

The user clarified the two visual references and explicitly reaffirmed that the broader cross-platform OS research remains part of the design basis.

### 13.1 Newly saved visual references

- Saved reference image: **FolioVault Reference 1 — Blue System Core**.
- Saved reference image: **FolioVault Reference 2 — Milky Opalescent Vault**.
- Both are stored in ChatGPT's saved reference-image collection as assets.
- The source images remain distinct references: Reference 2 governs the preferred outer material/theme; Reference 1 governs the central technology-core identity.

### 13.2 Current visual direction

- **Outer surface/theme:** milky opalescent glass, pearlescent frosted acrylic, creamy diffusion, soft background blur, restrained pink/lavender/cyan iridescence, and gentle luminous edge highlights.
- **Central core:** transparent blue crystalline cube, intricate circuit traces, layered electronic architecture, electric-blue/cyan pathways, and precise 3D depth. The user's *Ra.One* comparison is a visual analogy for the system-core impression.
- **Combined identity:** a luxurious, soft opalescent world around a powerful blue computational core.
- The app must not become uniformly blue/circuit-themed; the core must not become a pink decorative safe.

### 13.3 Cross-platform research is retained

The existing research remains mandatory and was not replaced by the two vault references:

- macOS / Liquid Glass — functional glass control layer separated from content; avoid glass-on-glass stacking.
- Windows 11 / Fluent 2 — transient Acrylic versus durable Mica-like base surfaces; coherent elevation and light direction.
- KDE Plasma — workflow grouping, hierarchy, and spacing.
- Pop!_OS / System76 COSMIC — Pop!_OS is the OS; COSMIC is its desktop environment. Adapt modularity, workspace awareness, coherent theming, performance, readable defaults and its documented frosted-glass context.
- GNOME HIG — clear screen purpose, predictable navigation, and shallow hierarchy.
- Android / Jetpack Compose — adaptive layouts based on available window size and posture, with measured rendering effects.
- W3C WCAG 2.2 — contrast, readable type, focus/accessibility, and reduced motion.

### 13.4 Historical pre-reset source changes (not the active presentation tree)

The following paths and commits document an earlier Light Glass pass that was later removed during the UI reset. They are retained as design-history evidence only.

- `app/src/main/java/com/example/ui/designsystem/FolioVaultDesignSystem.kt` — historical source, not active.
  - Added warm pearl/opal base tokens and subtle rose/lavender/cyan undertones.
  - Changed the default glass surface to a milky translucent fill and added a restrained multi-stop pearlescent gradient.
  - Shifted the atmospheric base from cold blue to soft pearl/cream while retaining the separate blue technology accent.
- `app/src/main/java/com/example/ui/screens/redesign/FolioVaultRedesignedShell.kt` — historical shell, not active.
  - Shifted the vault's outer enclosure, door glass, and plinth toward pearl/opal/rose/cyan materials.
  - Preserved the blue core.
  - Added fine projected circuit traces and a small processor outline to the blue cube so it reads more clearly as a computational core.

Commits:
- Research brief update: b48b17236800b95f1f9edb4662aa15039a39dfb8
- Explicit Pop!_OS / COSMIC research note: 2e8caacbe4e2df370e3faaa04088cb260e5bc657
- Opalescent design-system tokens: 73ef229be60daee41a3097135d5689849dcffab4
- Lavender/cream balance in opalescent surfaces: bc2aa28f78aab541b8eacc665c6ebf7046fb9b28
- Natural-photo source/license manifest: 6f6e3d365923af9a738b23d18b83e703bd648227
- Natural-photo CDN integration and provenance update: 64bb30120afcbc866b22fecf73fe9287e35d558c
- Light platform-window theme: 9dd8de5c3c9e05cf939bb68207866c9001b39e62
- Opalescent navigation material refinement: b18d3bf1b84f3ba7e3018d1b39ffe30e48c08c2e
- Coil Compose existing alias enabled: 5d006ac28f687781d411208c78c49f11cb8b495e
- Multi-face blue-core circuit detailing: ae89e030923c7143e1c85c81bbf11dc7186eaa8e
- Opalescent vault shell and blue circuit core: 29a012b8313dbce57f440d4c5ea48994ffbde7d8


### 13.6 Latest UI implementation details (2026-12-05)

- **Natural-scene atmosphere is now wired:** the vault welcome uses the verified Banff alpine-lake photograph; the authorization reveal and low-intensity workspace use the misty-evergreen forest photograph. The photo layer is decorative, softened by an opal veil, and falls back to the native pearl/cream atmosphere if the network image is unavailable.
- **Photo request scope:** Coil Compose requests only static Unsplash CDN image URLs. No document bytes, document identifiers, access tokens, device identifiers, recipient labels, or Owner profile data are included in those requests. The CDN still receives normal connection metadata such as the client IP address and request headers. This is CDN-backed rather than a bundled/offline-first asset implementation.
- **Existing Coil alias enabled:** `coil-compose` 2.7.0 was already defined in `gradle/libs.versions.toml`; its existing dependency alias is now enabled. No new library version or Android toolchain upgrade was introduced.
- **Light Mode platform alignment:** the Android window theme now uses `Theme.Material.Light.NoActionBar` and matches the Compose Light Glass palette instead of inheriting device-default dark styling.
- **Signature glass navigation:** the expanded workspace sidebar, header, and bottom navigation now use the translucent pearl surface token and restrained cool edge accent; dense list/detail content remains stable and highly tinted.
- **Blue computational core:** the current vault scene is now procedural Filament PBR geometry with layered blue/cyan crystalline primitives and circuit traces, behind a translucent hinge-mounted door. This supersedes the earlier Canvas-projected illustration.
- **Source-only state:** these changes have been committed and fetched back from GitHub. No Gradle build, emulator render, screenshot, tests, lint, CI, APK or deployment was run.


### 13.7 Typography and app identity polish (2026-12-05)

- Historical pre-reset note: a previous UI pass mapped Plus Jakarta Sans, Newsreader and JetBrains Mono from bundled font resources. Those `res/font` files were later removed as part of the legacy UI deletion/reset. They are not part of the current active source.
- The Android platform window theme is Light Mode aligned, and adaptive launcher icons now use the opalescent enclosure / blue computational core identity, including a monochrome vector variant.
- The two repository reference-board previews are optimized copies only; their full-resolution originals remain preserved in the Library and saved-reference collection.

Commits:
- Bundled typography mapping: `52d0267a7cc088edeb3e55f4331c54865a0926b4`, corrected remaining UI font mapping: `b2c0771f9b95340e2a7dac21ac004daa4c6e0b1e`.
- Opalescent launcher background: `d44a17207255c28e33bacd96fbf87613cabc99fb`; blue-core foreground: `586e94d5363743863d08249159aad8c526a2e1b5`; monochrome mark: `5dad13ee54e0e076ab6cf2ea3cc45facd849c94a`; adaptive launcher icon: `f6b07e7f31b076e6b85634a803cbe651bbb611c4`.
- Repository reference-board previews: `4f515627dc80334c67ab05e81c3b16ac88ad1719`.
- Final workspace photo-opacity balance: `ee1b2e9c6333d41adf543b98e82f79fa19515101`.
- Final natural-photo manifest opacity/provenance update: `0b398ad9246d880e722e3d6696d805a65db73527`.

### 13.8 Verification boundary and remaining work

- The two images were saved as ChatGPT reference images and their descriptions/decisions were committed to the repository's research documentation.
- The cross-platform research and original G0–G4 material hierarchy remain active.
- Source changes have not been compiled or rendered in an emulator/device. No build, test, lint, CI, APK, or deployment was run; this remains intentionally blocked until the entire UI redesign is complete.
- Continue source-only review and implementation across the complete Owner and Recipient UI. Keep remote folders blocked until a folder CRUD API is verified. Messaging is supported by current source and is being implemented with real API-backed state.
- Natural-scene photography is integrated as decorative CDN-backed atmosphere through Coil Compose: the Banff lake appears on vault welcome, and the misty evergreen forest appears on authorization reveal and low-intensity workspace backgrounds. A pearl/cream fallback remains available when images cannot load. Creator/source/license provenance and the CDN privacy boundary are documented in `docs/ui-references/NATURAL_PHOTO_ASSET_MANIFEST.md`. This implementation is network-backed, not locally bundled/offline-first; the CDN receives normal connection metadata, but no FolioVault document data or credentials are included in the image request.
- The new Owner and Recipient source surfaces are still being completed and reviewed. Chat screens are present and use the existing chat contracts; remote folders and remote profile sync remain blocked because their API contracts are not present.
- The current entry point is `MainActivity.kt`, wired to `FolioVaultV2Theme` and `FolioVaultAppRoot` in `app/src/main/java/com/example/ui/v2/`; the new shell provides vault welcome/reveal, Recipient activation/Home/Library/Messages/Profile and grant details, Owner sign-in/Overview/Documents/details/Bound Devices/Security/Profile, chat, upload and activation-code dialogs, and the protected PDF reader with the integrated Lamp.
- Legacy standalone screen/theme files remain in the repository only because the existing `FolioVaultRobolectricTest.kt` still imports those pre-redesign composables. They are not imported by the production `MainActivity` path. Migrate those tests after the UI phase before removing legacy files; no test file was executed or modified in this UI pass.
- The 2026-12-05 active-tree recheck confirms there is currently no `app/src/main/res/font/` directory and no `R.font.*` references in the active `ui.v2` theme. Current typography uses Material 3 system sans for body/UI roles and a Serif family for display/headline roles. The three old font resources were removed by the UI reset; the earlier `52d0267...` / `b2c0771...` commits are historical only. Coil Compose 2.7.0, Light Mode theme, adaptive launcher assets, natural-photo scenes, procedural 3D core and reference-board previews are separate active items.
- Remaining acceptance is necessarily runtime/visual: compile and render the app, review each screen on representative compact/medium/expanded windows, confirm TalkBack and enlarged text behavior, and inspect the natural-photo opacity/material treatment on an actual device or emulator. These are post-UI verification actions, not claimed as complete. Do not infer runtime correctness from source review.

### 13.9 Repository visual reference previews

- `docs/ui-references/reference-boards/01-Full-App-Reference-preview.webp` — 480×320 optimized preview of the full app board. SHA-256: `64885ae2a68368e78b7a9b39a1bc59597b9907f7e1f625aec28f50d9d016b479`.
- `docs/ui-references/reference-boards/02-Light-Mode-Reference-preview.webp` — 480×320 optimized preview of the Light Mode board. SHA-256: `b3bfe60b1c3fc03d9c47bd419074858f8d0b529dd8351bbcbf9302ced14d3959`.
- The full-size originals remain in the Library and persistent reference-image collection; the repository previews are compressed for source-control convenience.


## 14. Resumed implementation audit — 2026-12-05

- The previous presentation deletion was already committed in 835bdd256f226e3f5f1179b4102fa28cb6694d72; it was not repeated. The active fresh presentation path is ui.v2 and is connected through MainActivity.kt.
- The new vault welcome/reveal uses a milky opalescent enclosure, a multi-face blue crystalline core with circuit traces, a plinth/shadow and a translucent hinge-mounted door rendered as procedural SceneView/Filament PBR geometry. The door performs a staged mechanical unlock and swing; the role-selection click itself does not authorize access. Owner reveal requires authenticated state plus successful document-list hydration with no load error; Recipient reveal is tied to first successful one-time activation and consumed after display.
- Adaptive navigation uses width-based compact/medium/expanded behavior, split panes require adequate width and height, and AndroidX WindowManager reports separating folds/hinges for posture-aware gutters.
- Messaging is supported by the current API/ViewModels/backend chat routes. Owner inbox/thread, Recipient grant-specific conversations, request creation/decisions, message send, API presence fields and load retry are implemented against the existing contracts. Remote folders remain unavailable until folder CRUD is verified.
- Protected reader includes continuous server-rendered pages, Previous/Next navigation, zoom in/out/reset and pinch/bounded pan. The synchronized Lamp progress drives suspension cable, body/shade, bulb and low-opacity page illumination; system-disabled animations snap directly to the target state. Exact Lamp placement/timing/persistence requirements are not recoverable from the truncated user TXT, so current dimensions/timing are implementation choices pending review.
- Natural photography is loaded by Coil in FolioVaultAppRoot using static Unsplash lake/forest URLs with pearl overlays. It is omitted while the protected reader is open. Dense data and PDF pages remain on stable matte/tinted surfaces.
- This is still source-only. No Gradle build, lint, unit/UI/Android test, CI, APK, deployment, emulator screenshot, TalkBack test or physical-device acceptance has been performed. The full UI redesign remains in progress.

### 13.9 SceneView 4.79 Filament vault and toolchain (2026-12-05)

### 13.10 Vault motion sequence (2026-12-05)

The master specification's motion note requires camera approach, authentication, mechanical unlocking and door opening in that order. Current source implementation now follows that sequence: welcome camera moves from Z=9.0 to Z=5.7 over 2.6 seconds; orbit remains disabled until the approach finishes; a successful Owner/Recipient authorization gate triggers counter-rotating lock rings and retracting radial pins; after a short hold, the hinge-mounted door swings open. System animator-disabled state snaps directly to the final pose. Exact numeric timing, distance, ring turns and hinge angle are implementation choices because the source does not prescribe values. This is presentation only; server authorization remains authoritative.

- The active welcome/reveal renderer is FolioVault3DPortalV2.kt, a procedural SceneView/Filament PBR scene; the earlier Canvas vault illustration is removed.
- Current toolchain: SceneView 4.79.0, AGP 9.5.2, Gradle 9.9.2, Kotlin 2.4.21, Compose BOM 2026.09.00, compileSdk 37, Java/Kotlin JVM target 21 and 16 KB native alignment. minSdk 24 and targetSdk 36 remain.
- The exact upstream v4.79.0 release tag was used for the version catalog, wrapper and Android module compile/JVM settings.
- Geometry includes a pearl frame/plinth, translucent hinge-mounted door, lock rings/pins, hinge barrels, layered blue core, circuit traces and PBR fill lights. Welcome camera orbit is enabled; verified reveal disables orbit.
- Owner/Recipient authorization gates remain as previously specified. The 3D scene does not grant access or replace server authorization.
- No Gradle sync/build or runtime rendering was performed. The scene is source-integrated only and remains unverified until full UI completion.

## 15. Recipient device profile and source-coverage update — 2026-12-05

The Recipient navigation now includes a Profile destination. Because the current product/API has no Recipient account identity or profile endpoint, the screen is deliberately presented as **This device** rather than fabricating a person/account profile.

- `RecipientArea.PROFILE` is connected to the same adaptive compact navigation bar and expanded navigation rail.
- `RecipientProfileV2` renders only current encrypted local grant metadata and ViewModel state: document title/recipient label, key-security level, public key fingerprint, whether a short-lived access token is cached in memory, its known expiry, and any current access issue.
- The security explanation matches the actual `SecureBindingStore` and `InMemoryTokenVault` contracts: binding metadata uses Android Keystore AES-256-GCM; Recipient access tokens remain RAM-only; server checks remain authoritative for every protected page request.
- Manual renewal calls the existing `renewTokenManually(binding)` action. Local removal requires confirmation and explicitly states that it does not revoke the Owner's server-side authorization; that action remains with the Owner.
- No Recipient name, avatar, email, account identifier, remote profile sync, last-access timestamp or other unavailable identity field is fabricated.

**Source verification:** the updated `FolioVaultAppRoot.kt` was fetched back from `main`; the enum, route, icon and screen declaration were present. This is source read-back only. It is not a compile, UI render or runtime acceptance claim.

## 16. Owner avatar and 3D viewport accessibility update — 2026-12-05

- The Owner default avatar treatment in OwnerProfileV2.kt was changed from a crystal-only mark to an abstract premium bust/medallion illustration in the Light Glass palette. It is a generic illustration, not a real-person likeness. The user-selected portrait, crop, compression, configurable size-cap and private-file persistence flow remains unchanged.
- FolioVault3DPortalV2.kt attaches a TalkBack content description to the SceneView and exposes coarse state descriptions for closed, mechanical unlock, door opening and open. These are stage-based rather than frame-based to avoid repeated announcements during animation.
- Static source cleanup removed unused imports and the unused Reader Lamp current-page parameter; the Lamp cable, shade/body, bulb and page-light field remain driven by one travel-progress state.
- Read-back confirmed the updated Root, 3D portal and Owner profile source, Recipient navigation/profile route, MainActivity to ui.v2 wiring, FLAG_SECURE and lifecycle/window-focus privacy-veil hooks.
- No build, test, lint, CI, emulator/device render, TalkBack run, APK or deployment was performed. Runtime and visual acceptance remain pending after the complete UI redesign.
## 17. Compact navigation, shared header and accessibility semantics — 2026-12-05

- Workspace header now uses a restrained translucent pearl G1 surface with a soft edge and low shadow; dense lists/forms remain on the opaque G3 TintedContentPanel.
- Compact bottom navigation no longer uses a horizontally scrolling fixed-width row. Each tab shares available width, keeps a minimum 52dp height, and uses short phone labels (Owner Overview→Home, Documents→Docs, Messages→Chat).
- Sidebar and compact bottom navigation use Compose selectable semantics with Role.Tab and a selected boolean, while visible labels supply the spoken tab names. The bottom icon is decorative to avoid announcing the same label twice.
- Owner default portrait canvas has an explicit accessible description; the user-selected portrait continues to expose its image content description.
- These are source-level changes. Actual TalkBack order, enlarged font scaling, narrow-device layout and contrast after atmospheric photo compositing remain unverified until the permitted runtime acceptance phase.
## 18. Active typography source correction — 2026-12-05

The prior 13.7 note described a historical typography mapping as if it were still active. Repository reinspection corrected that claim:

- The current repository tree contains no `app/src/main/res/font/` assets and the active `FolioVaultTheme.kt` has no `R.font.*` references.
- Current display/headline roles explicitly use `FontFamily.Serif`; body, title, label and other UI roles currently use the Material 3/system default sans-serif.
- Plus Jakarta Sans, Newsreader and JetBrains Mono were part of an earlier, now-superseded UI pass. Their old resources were removed during the legacy UI reset.
- The supplied master brief requests refined, professional, readable typography but does not specify those font families. No new font dependency or asset was added during this correction.

This supersedes the historical wording in section 13.7; the old commits remain in Git history and are not evidence of active typography.
## 19. Owner dashboard and messaging interaction correction — 2026-12-05

- A source-level scope defect in OwnerChatThreadPaneV2 was corrected: retry now calls the actual OwnerViewModel.openChatConversation(timeline.conversationId) method; the invalid Recipient-style `target`/`loadChatTimeline` reference is gone from the Owner thread.
- Owner inbox now distinguishes initial loading, empty inbox, API error and retry. If an individual conversation load fails, Retry conversation reopens the selected conversation ID; otherwise Retry inbox refreshes the inbox.
- Initial inbox loading now waits for any pre-existing chat operation to finish before issuing the first inbox request. This avoids silently skipping initial load when the user enters Messages during an active operation.
- The Owner Overview recent-document rows now open the selected document detail, rather than only navigating to the unfiltered Documents list.
- Owner Overview, Documents list/detail, Bound Devices and Start-a-conversation device choices disclose when they are based on previously loaded records after a document refresh failure. Duplicate generic error banners are suppressed where the explicit stale-record warning is shown.
- Service-health server time, token expiry and chat presence last-active timestamps use the shared device-local time formatter.
- This source update has not been compiled or executed; the earlier undefined `target` is a static source defect, not a build transcript. Runtime verification remains held until the full UI is complete.
## 20. Messaging metadata and read-receipt implementation — 2026-12-05

- Owner conversation header uses the existing inbox DTO to show the document title and Recipient label when available; it no longer exposes the conversation UUID as the primary human-readable title.
- Conversation rows show the server's `updated_at` timestamp in device-local date/time format.
- Message bubbles show the API-backed `created_at` timestamp. They show a read timestamp only when the message is the current user's own message, `moderation_status == approved`, and `read_at` is non-null.
- This read-receipt condition follows backend behavior: the timeline marks approved incoming messages read when the receiving role opens the thread; declining a request also sets an internal `read_at` on a rejected opening message, so rejected messages are deliberately excluded from the visible read receipt.
- No new chat API operation or field was invented; all displayed metadata comes from the current DTOs.
## 21. Owner portrait decoding and orientation correction — 2026-12-05

- Owner portrait decoding now reads EXIF orientation through the platform `android.media.ExifInterface(InputStream)`, available at the app's minSdk 24. A second resolver stream is opened for the bounded bitmap decode because metadata parsing consumes its stream.
- Orientation cases 2–8 (horizontal/vertical mirror, 180/90/270 rotation, transpose and transverse) are normalized before the crop-position UI appears. Images continue to decode with power-of-two sampling until both dimensions are at most 1600px.
- When orientation transform creates a new bitmap, the pre-transform decoded bitmap is recycled. The crop result is still locally compressed and persisted under the configured private-file byte cap; no remote profile endpoint is involved.
- The new code was read back from GitHub after commit `cfd0814c6e3cfc3db171fe278eb312700a6b4e98`. No compile, test or image-device validation has been run. EXIF behavior on provider-specific formats and actual memory/performance remain to be checked in the eventual runtime acceptance phase.
## 22. Recipient selection and transient-data cleanup — 2026-12-05

- RecipientGrantListPaneV2 selectable state now compares the row's `deviceId` against its `selected` parameter; the previous wrong `target` reference is removed. This was caught during source review before any test/build phase.
- Owner upload dialog outside/back dismissal is blocked while upload is busy, matching the disabled Cancel action.
- Owner Security disposes its transient current/new/confirmation passphrase strings when leaving composition and resets `hasSensitiveCredentialInput`, allowing the Activity to clear `FLAG_SECURE` only after the sensitive fields are gone.
- The Owner ViewModel upload path tracks the byte array privately and fills it with zeroes in `finally`; it also clears a rejected buffer immediately if an upload is attempted while another operation is busy.
- A simple typed ViewModel call-site scan found zero mismatches between Owner composables and OwnerViewModel methods, and between Recipient composables and RecipientViewModel methods. This is a lexical/source check, not compilation proof.
## 23. Sensitive-data disposal and upload cancellation handling — 2026-12-05

- Owner Security screen disposal clears all three transient Compose credential strings (`current`, `next`, `confirm`) and resets the ViewModel sensitive-input flag; the Activity then reevaluates `FLAG_SECURE` from current state.
- Owner PDF upload now explicitly rethrows `CancellationException` so structured cancellation is not converted into a normal upload error. The same `finally` block zeroes the original PDF byte array and clears the private active-buffer reference on all terminal paths.
- The Root source read-back confirms the Recipient grant-list selected state uses its `selected` parameter (no stale `target` variable); Owner upload dialog outside/back dismiss is guarded while busy.
- Dialog audit: async/destructive dialogs for session revoke, document enable/disable, device revoke, local-grant unlink, grant removal and Owner PDF upload all guard dismissal while busy. Activation-code dialog is informational after the one-time code has been generated.
## 24. Cached Owner record refresh indicators — 2026-12-05

- Owner Overview now shows a progress panel while previously loaded document records are being refreshed.
- Owner Documents list and detail show separate refresh progress when a cached list/detail is still displayed; the empty-cache initial-load panel remains the only indicator in that case.
- Bound Devices and Owner Messages' Start-a-conversation device selector also show refresh progress while preserving cached choices. Refresh failure shows the previously recorded stale-data warning instead.
- This keeps old records visible rather than blanking the UI during refresh and distinguishes initial loading, refresh-in-progress and refresh-failure states.
## 25. G0 natural-atmosphere microdetail — 2026-12-05

- The G0 atmosphere now includes five low-opacity, edge-positioned water-droplet/lens details drawn behind content: soft radial body/refraction, fine rim, small specular highlight and restrained arc.
- The droplets are part of `FolioVaultTheme.kt`'s background Canvas only. They are not applied over G1 controls, opaque G3 lists/forms, or the matte PDF reader surface.
- The source file was read back from `main` after commit `b85d84081484f8c692c34e9a1a469903f68b3af7`. Appearance over the real lake/forest images remains a runtime visual review item.
## 26. Service-health refresh and stale response handling — 2026-12-05

- The Owner Overview service-health card now distinguishes first check (`Checking service health…`), an in-flight refresh while an earlier response remains (`Refreshing health…`), and a failed refresh with last-known response (`Showing the last successful health response…`).
- OwnerViewModel.checkServiceHealth retains `serviceHealth` on failure and writes `healthError`; the UI now represents that state explicitly instead of presenting last-known health as a fresh response.
- GitHub read-back confirmed the new labels and error branch. No build or runtime verification was run.
## 27. Current active source map and capability boundary — 2026-12-05

Active Android presentation path:
- `app/src/main/java/com/example/MainActivity.kt` → `FolioVaultV2Theme` → `app/src/main/java/com/example/ui/v2/FolioVaultAppRoot.kt`.
- `FolioVault3DPortalV2.kt` — procedural SceneView/Filament vault; `FolioVaultTheme.kt` — G0–G3 palette/surfaces/atmosphere; `FolioFoldInfo.kt` — separating hinge observation; `OwnerProfileV2.kt` — local Owner portrait and crop flow.
- `OwnerViewModel.kt` and `RecipientViewModel.kt` remain the presentation state/action owners; existing API, Repository and security implementations remain the source of truth.

Current capability correction:
- Owner and Recipient messaging are supported by existing API DTOs, Repository/ViewModels and backend chat routes. They are part of active UI and must not be labelled unsupported.
- Reader explicitly supports Previous/Next, zoom out/in/reset, pinch zoom and bounded pan; Lamp is integrated with the reader state.
- Recipient navigation includes Profile, presented as “This device” because no Recipient identity/profile API exists.
- Remote folders CRUD, cloud sync, remote profile synchronization and invented usage/recent-data fields are unavailable and remain out of scope.
- Plus Jakarta Sans/Newsreader/JetBrains Mono are historical, not bundled active fonts. Current theme uses Serif display roles and system/Material sans UI roles.

**Completion boundary:** the UI redesign is still in progress. No Gradle sync/build, lint, unit/UI/Android test, CI, APK, emulator render, TalkBack run, deployment or physical-device acceptance has been performed.
## 28. G0 droplet layer ordering adjustment — 2026-12-05

- The five low-opacity droplet/lens details have been extracted into `FolioVaultAtmosphereDetails` and are now called after the natural-photo layer and pearl veil, but before the interactive Owner/Recipient UI.
- The call is inside the `!recipientState.viewer.isOpen` branch; the protected reader therefore receives no droplet layer. The G0 base gradient remains separate.
- This adjusts only atmospheric layering, not content-surface material or PDF page rendering. Source read-back confirmed the theme composable and root call.
## 29. 3D vault motion and accessibility state alignment — 2026-12-05

- Welcome camera approach interpolates from a 9m viewpoint to its orbit home position; orbit remains disabled until the approach reaches 99.5% completion. The reveal scene keeps orbit disabled.
- The authorization animation uses a timed keyframe sequence: first the mechanical unlock progresses, then holds at the unlocked threshold, then the hinged door swings open; system-disabled animations snap to the open target.
- TalkBack stage description now uses the actual door-swing threshold (`0.48`) rather than the end of the lock animation (`0.46`), so it continues to describe mechanical unlocking during the hold and only reports door opening once the swing stage begins.
- Source commit `932f7dc69ba221226ee3e0dbdee7f3ccfa1c116c`; read-back SHA `0d60a1f69c9c371aeaa5b8521420128344c60971`. This does not establish physical-device motion quality.
## 30. Recipient library filtered-selection consistency — 2026-12-05

- Recipient Library resolves its selected grant from the current filtered result set. If the parent-selected grant is filtered out, the first matching result becomes the current selection and is synchronized back to the workspace state.
- The split-pane detail view, selected row state, and selected Read/Renew/Unlink actions all use the same filtered selection. A search with zero results shows the no-match state without leaving a stale detail pane visible.
- Source commit `6ae169d7dfba23a4c027a69c8d947de7c65b980f`; read-back SHA `3b6a90f9ba11dc52d9ed20a89ad19e0d47ad71f1`. No UI runtime test has run.
## 31. Owner portrait operation navigation guard — 2026-12-05

- Owner portrait picker decoding, local size-limit re-encoding and delete operations now show a non-dismissible busy dialog while work is running. This prevents the parent Workspace header or back navigation from disposing the profile composition while its source/avatar bitmap is being read or written.
- During crop save, the existing crop dialog remains modal and non-dismissible while busy; the extra portrait busy dialog is not stacked over it.
- The existing private-file store remains responsible for byte-size enforcement and atomic temp/backup file handling.
## 32. Navigation tab-group semantics — 2026-12-05

- Adaptive sidebar and compact bottom navigation containers now use `selectableGroup()` in addition to each item's `Role.Tab` and selected state. This makes the navigation structure explicit to accessibility services.
- Commit `40efab923495d50404538f7d0078c413b60d6bc7`; Root read-back SHA `986464f3062d0cc9d8587b5faee2342531f8024c`.
## 33. Vault reference-board material accents — 2026-12-05

- The procedural 3D vault core now has a translucent cyan horizontal light band with a low-intensity halo, extending across the core toward the inner rails while preserving the blue crystal facets.
- Radial lock, hinge barrels and enclosure fasteners now use restrained rose-metal PBR rather than gold, moving closer to the approved blue-core reference-board pink metallic hardware.
- Geometry is placed behind the translucent door; no authorization state, lock timing or server gate was changed.
- Commit `d33202899f3c9e53c0f690b598a5c4bf5ceedc6c`; read-back SHA `b3ae6c1cd35dfdddf89e84a6959b13cc10a01af0`. Device visual tuning remains pending.
## 34. Reader close/privacy interaction gate — 2026-12-05

- Reader page requests are now started only while protected reading is interactive; setting `closeRequested` or activating the privacy veil prevents new page loads.
- Pinch/pan input and page retry actions use the same `interactionEnabled` state. Reset zoom, like zoom in/out, is disabled during the privacy veil.
- The Lamp still retracts through the shared progress state before the close callback fires; this change does not bypass that sequence.
## 35. Disabled/revoked Recipient grant removal confirmation — 2026-12-05

- The Disabled/Revoked Recipient fallback screen now asks for explicit confirmation before removing a local grant, matching the Profile and Library removal flows.
- The dialog distinguishes local deletion from server-side access: it removes encrypted binding metadata and the in-memory token on this device only; it does not restore or revoke the Owner's server decision.
- Busy state guards dialog dismissal and all actions.

## 31. Continued source review and upload/privacy corrections — 2026-12-05

- Owner PDF selection now has a distinct preparation state. While reading the provider URI, duplicate submit, metadata edits and modal dismissal are blocked. The file stream is capped at 20 MiB even if the provider reports an unknown size.
- The bounded temporary read buffer is zeroed after the exact byte copy. A pending byte-array reference is zeroed in the dialog's `finally` block unless ownership has been transferred to OwnerViewModel. The ViewModel continues to zero its upload buffer in its own `finally` block. Coroutine cancellation is rethrown rather than swallowed by generic exception handling.
- Compact Recipient Library now uses the filtered selection consistently for selected grant details and the inline Read/Renew/Unlink actions. This closes a mismatch where the visible search result and hidden action target could diverge.
- Protected Reader Lamp/zoom controls are disabled while the privacy veil is active or the close transition is underway. Owner credential rotation uses password keyboard input and locks fields during the request; Recipient activation fields also lock while activation is running.
- A source-only typed-call and declaration scan after the previous cleanup reported no unresolved Owner/Recipient ViewModel calls and no missing `@Composable` marker in the inspected active root. This is not compiler verification.
- Official materials/adaptive/accessibility findings, source-colour contrast calculations and exact remaining fold-hinge limits are recorded in `docs/ui-research/FOLIOVAULT_CONTINUED_UI_SOURCE_REVIEW_AND_RESEARCH_ADDENDUM_2026-12-05.md` and the matching Library source file.

**Verification boundary remains unchanged:** no Gradle sync, dependency resolution, compile, lint, test, CI, APK, emulator, TalkBack or physical-device acceptance has been run.

## 36. Recipient activation/renew local-storage failure boundary — 2026-12-05

- Recipient activation now treats local encrypted binding persistence as a separate post-server step. If the server accepts activation but the binding cannot be saved, the new RAM-only token is cleared and the UI reports that the one-time code may have been consumed; it directs the user to request a new code after local storage is available.
- If activation succeeded but the subsequent local binding reload fails, the UI enters a retryable local-bootstrap error state rather than remaining busy or asking the user to resubmit the activation code.
- Token renewal clears the RAM token if its updated encrypted binding cannot be persisted. The Recipient UI snapshot also removes that token from its active-token badge state.
- Document metadata refresh persistence errors return a typed `VaultResult.Failure` rather than escaping as an unhandled coroutine exception.
- Unexpected local-storage exceptions in activation, manual token renewal and protected-document open now release the busy state; `CancellationException` is rethrown to preserve structured cancellation.
## 37. Owner/Recipient chat coroutine and partial-success handling — 2026-12-05

- Owner and Recipient chat inbox/timeline, request creation/decision and message-send ViewModel coroutines now rethrow `CancellationException` and catch ordinary exceptions so `isChatBusy` is released and an actionable `chatError` is set.
- Request creation and accept/reject operations track whether the server mutation has already succeeded. If the subsequent timeline/inbox refresh throws, UI status explicitly says the request/decision was completed but refresh failed; it does not tell the user to repeat the mutation.
- Owner/Recipient chat send/load paths retain their existing API-backed DTO state and retry entry points.

## 32. Coordinate-aware Foldable Book Posture and Reader — 2026-12-05

### User-source requirement

The supplied master UI source explicitly calls for an unfolded Foldable two-pane experience and a compact interface when folded. The same source says layout must follow available app-window width/height and not a hard-coded device name. Tablets retain responsive navigation, multi-column Library, split-pane messaging and expanded PDF workspace. No extra tabletop interaction requirement is inferred from the truncated source.

### Current source implementation

- `FolioFoldInfo.kt` captures the separating `FoldingFeature` orientation/state and the absolute left/top/right/bottom bounds converted to dp.
- `rememberBookPaneMetricsV2()` aligns a two-pane layout against the actual vertical fold bounds after accounting for the app's safe-drawing start inset. A book layout is enabled only when the left pane is at least 160dp and the right pane at least 240dp; the physical hinge gap is retained as a measured gutter.
- Owner and Recipient workspace use a pane-aligned header: Vault/back identity on the left, current section title on the right. The left pane contains section navigation and real state summaries; the right pane hosts the active task.
- Owner sign-in and Recipient bootstrapping/activation/recovery/disabled/revoked states use a separate context/task two-pane layout when metrics permit.
- Protected Reader now uses left-side document/page navigation, explicit zoom controls, Lamp state and Close action; the right side contains the server-rendered page list and the Lamp/page-light overlay. Pinch zoom writes to the same shared zoom state used by the buttons.
- The four nested Owner/Recipient list/detail or inbox/thread split points explicitly turn off while a separating vertical hinge exists. An unfolded book layout therefore has one root navigation/content split rather than a second nested split crossing the hinge.
- Ordinary tablet layouts without a separating vertical fold retain the existing sidebar, compact/expanded breakpoints and internal list/detail panes. Folded/non-separating states use the normal width-based compact fallback.

### Verification boundary and remaining limits

- A source-level scan found no unresolved Owner/Recipient ViewModel call names and no missing `@Composable` declaration markers in the inspected active root. These checks are not Kotlin compiler proof.
- Horizontal hinge bounds are captured but are not yet used for a coordinate-accurate tabletop top/bottom layout. The current horizontal-fold behavior remains a coarse spacing fallback; do not claim tabletop posture is complete.
- Several AlertDialogs remain window-centered and have not all been repositioned to one side of a book fold. Keyboard/IME, photo/crop dialogs, modal overlays, rapid posture changes and hinge occlusion still need physical foldable acceptance.
- The narrow two-pane fallback displays an explicit resize/close prompt rather than intentionally stretching a protected document across a separating fold.

The detailed source record is `docs/ui-research/FOLIOVAULT_FOLDABLE_BOOK_POSTURE_AND_READER_UPDATE_2026-12-05.md` and the matching Library file. No Gradle build, lint, test, CI, APK, emulator or physical-device run has been performed.

## 38. Remaining Owner/Recipient async exception paths — 2026-12-05

- Owner document refresh, service health, activation-code generation, document enable/disable, device revoke, credential rotation, all-session revoke and device chat-policy reset now have cancellation rethrow and ordinary-exception UI recovery.
- Document refresh keeps its previous cached list and sets the separate load-error state; health refresh keeps the last successful DTO and sets `healthError`.
- Owner sign-out already clears the local session even when the server does not confirm remote logout, and reports that distinction instead of remaining busy.
- Recipient bootstrap converts encrypted DataStore read failure into `BootstrapFailed` with retry. Local unlink releases busy state and reports local-store failure; it does not pretend remote revocation occurred.
## 39. Owner Security visibility reset — 2026-12-05

- Owner current/new/confirmation passphrase strings are cleared on credential-version/authentication state change and on Security screen disposal.
- `showCurrent` and `showNext` visibility toggles are now reset to `false` at both boundaries, so returning to Security always begins with masked credential inputs.
- The sensitive-input flag is reset in the same paths; the Activity can then recompute `FLAG_SECURE` from current protected/sensitive state.

## 33. Folded compact fallback and Reader controls consolidation — 2026-12-05

- When a separating vertical fold produces valid two-pane metrics, Owner, Recipient and Reader use the coordinate-aligned book layout.
- If a vertical fold is reported but the app window itself is below 600dp and the two-pane metrics do not meet the minimum left/right widths, Owner/Recipient now fall back to the normal compact navigation and Reader to the compact toolbar. This avoids showing a resize error on a genuinely folded compact window.
- If a wide window (600dp or above) reports a vertical fold but cannot supply the minimum two-pane widths, the UI asks the user to expand the window rather than intentionally spanning important content across the hinge.
- Reader controls have been extracted to a standalone `ReaderControlsV2` composable. Compact and book-pane variants share the same page navigation, zoom state, Lamp state and close callbacks. Pinch zoom writes to that shared zoom state through `ReaderPageAreaV2`.
- The right-pane width is now derived from absolute hinge bounds and used explicitly in Owner, Recipient, sign-in/activation context panes and the Reader. The measured left pane + hinge gutter + right pane therefore consume the available safe content width as a coordinated layout.

Horizontal tabletop bounds are still captured but not yet used for coordinate-accurate top/bottom placement. Window-centered dialogs and physical hinge/IME posture changes still need device acceptance. No build or tests have run.

## 40. Reader token-renewal and stale page-fetch recovery — 2026-12-05

- When `refreshDocumentMeta` detects an expired Recipient token and attempts automatic renewal, it now returns the actual `renewAccessToken(binding)` result, including server revocation or local encrypted-binding persistence failure, rather than hiding a nested renewal failure behind the original `TOKEN_EXPIRED` result.
- `requestViewerPage` handles repository exceptions separately from normal `VaultResult` failures. It rethrows cancellation and checks that the same reader is still open, not privacy-veiled, and still bound to the exact same server/device/document before writing a page error.
- If a page renewal fails because refreshed local binding metadata cannot be saved, the RAM token is already cleared by the Repository and the ViewModel removes the token ID/expiry from the global grant snapshot before applying reader-specific result state.
- This prevents a late exception from a closed/veiled/replaced document from mutating a newer reader state and prevents an unpersisted token from appearing active in Recipient Profile.
## 41. Owner sign-in transient secret lifecycle — 2026-12-05

- Owner sign-in now rethrows coroutine cancellation and releases `isBusy` on ordinary repository exceptions. On failure the passphrase remains in the current screen for deliberate retry; it is not reported as success.
- Successful sign-in clears the passphrase and `hasSensitiveCredentialInput` as the authenticated state is established.
- Leaving the Owner sign-in surface clears `OwnerViewModel.passphraseInput` and resets the sensitive-input flag. The sign-in screen's local visibility state is not saveable across re-entry.