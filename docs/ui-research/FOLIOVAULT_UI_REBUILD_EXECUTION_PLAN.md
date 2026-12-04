# FolioVault — UI Rebuild Execution Plan

**Date:** 2026-12-04  
**Target repository:** `shadman122001/foliovault-backend`  
**Target branch:** `feat/light-glass-ui-rebuild` (isolated source changes; `main` remains unchanged)  
**Source baseline:** `c0646bb5fcffa5a996912dc4ae7d2c5d5e9b2c98`  
**Status:** UI source implementation is in progress on the feature branch. Reference boards were found in the user's Library and inspected.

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
- Storage health check is present on the backend.

### Capabilities not currently exposed by the inspected API

- Folder creation / rename / move / delete.
- Chat inbox, threads, or messages.
- A synchronized Owner profile-image endpoint.

These must not be made to look server-functional with dummy records. If the approved UI boards include these areas, they will be recorded as blocked or explicitly local-only until the user approves the corresponding functional/API scope.

## 4. Screen and flow work order

The reference boards were located in the user's Library and mapped before the first screen implementation. The actual application compositions are rebuilt independently; rejected screen layouts are not copied.

1. **Design-system foundation:** type scale, spacing, semantic colors, surfaces G0–G4, elevation, border/reflection language, iconography, motion and accessibility tokens.
2. **Vault onboarding and authorization:** full-screen blue geometric core, glass-vault architecture, camera approach / activation / reveal states, loading and failure states, and reduced-motion alternative.
3. **Recipient experience:** first-run activation, document library, multiple-grant states, empty/loading/error/revoked/disabled states, document details, profile shell if supported, and protected reader.
4. **Owner experience:** sign-in, dashboard, document library, upload flow, document details, activation-code issue/share state, bound-device management, security/session settings, credential rotation, and profile shell.
5. **Cross-screen behavior:** navigation, dialogs, sheets, contextual actions, banners, loading feedback, offline/server error states, large text, compact/expanded layouts, and focus/accessibility behavior.
6. **Unsupported features:** folders and messaging remain explicitly blocked unless backend contracts are separately approved; do not simulate them.

## 5. Design and engineering gates

### Gate A — reference-board review (completed)

- `01-Full-App-Reference.png`: master app structure and screen inventory. Its dark visual styling is excluded; it is used only to understand broad screen relationships and navigation concepts.
- `02-Light-Mode-Reference.png`: only its white/light interface panels define Light Mode. Dark panels are excluded.
- `FolioVault_UI_Reference_Pages.pdf`: light-mode panel 14 (dashboard), panel 15 (PDF reader), panel 16 (profile/settings), and panel 17 (messaging) are the detailed Light Mode references.
- The approved blue luminous cube / lightweight glass-vault direction overrides the old black/metal bank-safe imagery in the storyboard.
- API capability gaps are recorded before building any corresponding UI.

### Gate B — rendering feasibility

The current project uses compileSdk 36 minor API 1, AGP 9.1.1, Kotlin 2.4.21, and Java target 11. Current SceneView Android documentation lists higher compile SDK / AGP / JVM requirements. Do not add the latest SceneView dependency or upgrade the build toolchain without a separate compatibility decision.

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

## 6. Reference-board availability and screen mapping

The approved boards were found in the user's Library on 2026-12-04 and inspected directly:

- `01-Full-App-Reference.png` — master structure / screen inventory.
- `02-Light-Mode-Reference.png` — only the white/light panels govern Light Mode.
- `FolioVault_UI_Reference_Pages.pdf` — panels 14–17 are the detailed Light Mode screens: dashboard, PDF reader, profile/settings, and messaging.

The assets are available to this workflow through the user's Library. A repository reference register is being added so future implementation work has stable provenance. The original image binaries have not yet been copied into the Git repository; the source filenames are not to be represented as committed assets.

### Screen mapping

| New FolioVault area | Reference usage | Functional constraint |
|---|---|---|
| First-entry welcome / activation | Master app screen sequence for entry intent; approved blue cube / lightweight glass-vault concept for the signature scene | One-time activation code and HTTPS endpoint only; no fabricated sign-in methods |
| Recipient vault / documents | Master app's mobile home and library organization as structural context; Light Mode panel 14 for pearl materials, hierarchy and visual density | Show only actual device-bound grants returned by the app; no invented folders, cloud sync or sample documents |
| Owner overview / documents | Light Mode panel 14 as material and hierarchy reference | Metrics are computed from actual Owner document and device records |
| Protected PDF reader | Light Mode panel 15 | Continuous vertical page flow, matte PDF pages, readable controls; no share/download/print/export, Prev/Next substitute, or user-toggleable FLAG_SECURE |
| Owner profile / settings | Light Mode panel 16 | Profile image remains device-local unless a future approved profile API is added; Owner authorization identity is immutable |
| Messaging | Light Mode panel 17 as a future visual reference only | Not implemented as a live feature because the inspected current API does not expose message or thread operations |
| Folders / organization | Master library imagery as structural context only | No fake folder CRUD; a real folder API and data model would be required |

### Visual exclusions

- All dark-mode colors, glass treatments, and compositions are excluded from the new Light Mode implementation.
- Old heavy black/iron bank-safe imagery is rejected.
- The internet image previously approved by the user is a style reference, not a production asset with an assumed license.

## 7. Implementation and verification status

- Canonical owner verified: `shadman122001`; all source writes are on `feat/light-glass-ui-rebuild`.
- New Light Glass theme is added and selected by `MainActivity`.
- New welcome / activation / Recipient document-vault experience is added.
- New Owner overview, document management, PDF upload, activation-code, device-revocation, security and profile screens are added.
- New protected reader is connected while preserving the existing privacy veil and `FLAG_SECURE` lifecycle wiring.
- Owner profile photo is local-only, stored under private app storage, cropped before save, compressed to a 512 KB maximum, and does not alter Owner authorization.
- Folder CRUD, favourites, trash, cloud sync, shared-document discovery, messaging, and synchronized profile data remain blocked by the currently inspected API surface; no fake data or live actions are shown for them.
- Recipient access remains single-use activation-code-only; Owner access remains passphrase-only. Do not add social sign-in, email/password account creation, forgot-password/reset, or remember-me flows.
- Source files are being reviewed statically against the reference mapping and existing API/ViewModel contracts.
- **No Gradle build, unit test, Robolectric test, UI test, Android Lint, CI, APK build, or deployment has been run.** These remain prohibited until the full Owner and Recipient redesign is complete.

## 8. Implementation started — design foundation commit

**Commit:** `dd2001036994f4f23c510045cd1740fd4aded142`

Added a new isolated source file:

`app/src/main/java/com/example/ui/designsystem/FolioVaultDesignSystem.kt`

It introduces:
- New pearl / mist / cool-sky Light Glass palette with the luminous blue/cyan vault-core accent.
- Semantic success, warning, danger and focus colors.
- A shared spacing scale, shape scale and elevation scale.
- `FolioVaultGlassSurface`: a bounded translucent/tinted surface with a restrained edge highlight and elevation. It intentionally does not misrepresent Compose surface blur as backdrop blur.
- `FolioVaultAtmosphere`: a calm gradient base for the new screen system.

This file is isolated from the rejected legacy theme and screens. No existing screen, navigation, ViewModel, API, security, Gradle or backend file was changed.

**Verification:** source file fetched back from GitHub after commit. No build or tests were run, as required.

**Next gate:** continue screen-by-screen implementation and static review using the Library reference mapping above. The current source snapshot is on `feat/light-glass-ui-rebuild`; do not start verification builds until every Owner and Recipient area is complete.


## 8. Repository ownership and active target confirmation

The repository ownership change is explicitly acknowledged:

- **Current canonical owner:** `shadman122001`
- **Current canonical repository:** `shadman122001/foliovault-backend`
- **Default branch:** `main`
- **Former owner mentioned by the user:** `SH55052`
- **Working rule:** all future FolioVault GitHub inspection and commits for this work target the canonical `shadman122001/foliovault-backend` repository. Do not write to, fall back to, or treat the former-owner namespace as the canonical target.

Verified against GitHub repository metadata on 2026-12-04. The repository is private and active (not archived).

## 9. Updated 3D-rendering compatibility decision

The latest SceneView Android quick-start documents a current dependency baseline of compileSdk 37, AGP 9.4.0+, Kotlin 2.3+, JVM target 21 and JDK 21+. It also documents an older SceneView 4.18.0 option for projects on compileSdk 36 / AGP 8.x / Kotlin 2.2 / JVM 17.

FolioVault currently uses compileSdk 36 (minor API 1), AGP 9.1.1, Kotlin 2.4.21, and Java target 11. The documented older compatibility route still requires JVM 17, while the current route requires JVM 21 and newer AGP/SDK. Therefore **neither documented route is compatible with the current project configuration as-is**.

Decision:
- Do not add SceneView to the app module now.
- Do not introduce a build-toolchain upgrade as a side effect of UI redesign.
- Keep genuine 3D as the visual target. The current first-entry implementation uses a layered Compose Canvas isometric cube/glass frame with a camera-approach perspective animation; it is a 3D-style illustration, not a live Filament scene. Evaluate a true 3D implementation separately only if needed:
  1. a deliberately approved toolchain upgrade to the documented current SceneView baseline, with a separate compatibility and maintenance decision; or
  2. a pre-rendered 3D scene/animation produced from a properly licensed asset, with Compose controlling states and transitions.
- The pre-rendered approach remains the lower integration-risk candidate for the present toolchain, but it must be evaluated for asset size, resolution, animation continuity, reduced-motion behavior, memory, and GPU decode cost before selection.

Primary source: [SceneView Android quick-start requirements](https://sceneview.github.io/docs/quickstart/).

## 10. Current active work state

- Canonical owner: `shadman122001`; canonical repository: `shadman122001/foliovault-backend`.
- Source implementation target: `feat/light-glass-ui-rebuild`; `main` remains unchanged at baseline `c0646bb5fcffa5a996912dc4ae7d2c5d5e9b2c98`.
- The Library reference boards are available to this workflow and are recorded in `FOLIOVAULT_UI_REFERENCE_REGISTER.md`.
- New Light Glass theme, welcome, Recipient library/activation, Owner console, Owner profile, and protected reader have been added and connected through the new `MainActivity`.
- Compact windows use the floating bottom switcher, medium windows use an icon rail, and expanded windows use the side-navigation panel; reduced-animation settings are respected by the welcome camera approach.
- Owner and Recipient libraries include local search over their actual records. Owner cards also display activation lifecycle metadata returned by the API, without retaining or reconstructing activation codes.
- The protected reader now uses continuous vertical scrolling, with page images sourced sequentially from the existing bounded three-page in-memory LRU; loading/error/retry states are per page. Pinch zoom and per-page Fit page reset are supported; the page itself remains matte.
- Destructive restricted-state local removal requires confirmation; the glass atmosphere includes low-contrast mist/mountain/lake depth.
- Owner passphrase-rotation fields, upload metadata, and search strings are transient; Owner/Recipient access tokens remain in the existing in-memory token vault.
- Source-level review is continuing. No build, test, lint, CI, APK, or deployment has been run.
- The previous UI remains fully rejected and is not imported by the new app shell.


## 11. Current implementation checkpoint — 2026-12-04

### Implemented in the new presentation layer

| Area | Current implementation | State |
|---|---|---|
| Design system | Light color scheme, custom Newsreader / Plus Jakarta Sans / JetBrains Mono typography, spacing, shapes, semantic state colors, bounded glass/atmosphere primitives | Implemented |
| First-entry welcome | Blue cube with lightweight glass architectural frame, perspective camera-approach animation, system animation-scale respect, Recipient and Owner entry routes | Implemented |
| Recipient activation | HTTPS endpoint + one-time code form, loading/error/status states, busy-state controls | Implemented |
| Recipient library | Real device-bound grants, multiple independent documents, token/access status, add-document, renew/check access, local unlink confirmation | Implemented |
| Revoked / disabled access | Explicit restricted-state presentation and safe actions; access issue rows remain visible on the existing bound-grant state | Implemented |
| Owner sign-in | Server-authenticated passphrase flow and error/loading feedback | Implemented |
| Owner overview | Live counts from Owner API responses, actual document rows, refresh, upload access | Implemented |
| Owner document management | Upload PDF, recipient label, private note, enabled/disabled state, activation-code issue, activation lifecycle metadata, device revocation | Implemented |
| Owner security | Credential rotation, session revocation, sign-out, confirmation states; 14-character rotation minimum matches ViewModel/API | Implemented |
| Owner profile | Premium default portrait, local image selection, crop/position controls, 512 KB compressed cap, private app storage; no server identity changes | Implemented |
| Protected PDF reader | Continuous vertical reading, sequential visible-page fetches through the existing endpoint, bounded three-page in-memory LRU window, per-page loading/error/retry, pinch zoom and Fit page reset; privacy veil and FLAG_SECURE remain active | Implemented — static review pending |
| Adaptive navigation | Compact bottom navigation, medium icon rail, expanded side navigation | Implemented |
| Messaging and folders | Reference-informed design remains recorded, but live data/actions are blocked because the current API provides no inbox/thread/message or folder CRUD contracts | Blocked on API contract |

### Outstanding before UI completion

1. Complete a line-by-line static source review for all new screens and their state branches.
2. Refine the Owner and Recipient screen layouts against the reference boards, including compact text wrapping, large-font behavior, focus order, and all loading/empty/error/disabled states.
3. Decide the truthful presentation for folders and messaging after the corresponding backend/API requirements are authorized. Do not add fake content or inert actions.
4. Update the reference register with the final screen inventory and source paths.
5. Only after all Owner and Recipient UI is complete, request authorization for section-wise verification. No verification command may run before that gate.


## 12. Continuous-reader implementation note

The approved reader design requires a continuous vertical reading flow. The original ViewModel exposed only `currentBitmap`; the feature branch now retains the existing security/page-fetch endpoint and exposes a read-only view of its bounded three-page LRU cache as `ViewerState.cachedPages`.

- The UI builds a vertical list for the actual server-reported page count.
- It requests only the first visible page that is neither cached nor in an error state.
- Only one page fetch is active at a time through the existing single-flight job guard.
- Successful page responses enter the existing three-page in-memory LRU; the page view never stores PDF bytes, decryption keys, files, or page data on disk.
- Each page has an independent loading placeholder or retry card.
- When the app backgrounds or loses focus, the existing privacy veil path clears the cache map, cancels the active fetch, and recycles all retained page bitmaps.
- No Prev/Next buttons or page-jump controls are used as a substitute for continuous reading.

This is a source implementation change in the Android presentation state contract only. It does not add or change backend endpoints, authentication, proof-of-possession, object storage, or database schema. Build/test verification remains deferred until the full Owner and Recipient redesign is complete.
