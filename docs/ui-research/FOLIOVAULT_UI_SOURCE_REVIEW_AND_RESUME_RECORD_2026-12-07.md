# FolioVault — UI Source Review and Resume Record

**Date:** 2026-12-07  
**Repository:** `shadman122001/foliovault-backend`  
**Branch:** `main`  
**Status:** Source implementation in progress; not a completion certificate.

## Verified presentation boundary

- The new Android presentation is under `app/src/main/java/com/example/ui/experience/`.
- `MainActivity.kt` composes `FolioVaultExperienceRoot` and retains the existing ViewModels, device-bound repository, `FLAG_SECURE`, lifecycle and window-focus privacy hooks.
- The former `ui/screens`, `ui/theme` and `ui/v2` packages are absent from the current main source tree. The historical reset/deletion is recorded in the zero-based UI research specification.
- The new interface is Light Mode, Premium Light Glass × Natural Atmosphere: Milky Opalescent Vault as the outer material identity, Blue System Core as the inner technology identity. G0 atmosphere is bounded to workspace scenes; G1/G2 are functional/transient surfaces; G3 is stable information; G4 is the matte protected reader.
- No Gradle build, Kotlin compile, lint, tests, CI, emulator render, screenshot, APK or physical-device check was run as part of this source review. The user's test gate remains in force until the full UI is complete.

## Current screen coverage

| Area | Current source | Contract / boundary |
|---|---|---|
| Server connection | `vault/FolioExperienceConnectionSetup.kt` | Saves the server URL, then checks the public health endpoint before showing workspace selection |
| Welcome / role selection | `vault/FolioExperienceWelcome.kt` | Owner and Recipient remain separate workspaces |
| 3D vault / authorization reveal | `vault/FolioExperienceVaultPortal.kt`, `vault/FolioExperienceAuthorizationReveal.kt` | SceneView portal is decorative/feedback only; server authorization and local persistence remain authoritative |
| Owner overview | `owner/FolioOwnerDocumentsScreens.kt` | Real document, device-binding, recipient and aggregate PDF-storage metrics; no fabricated quotas |
| Owner documents / detail | `owner/FolioOwnerDocumentsScreens.kt` | Search, recipient grouping, document metadata, activation code, access enable/disable and device revocation |
| Owner upload | `owner/FolioOwnerUploadScreen.kt` | One separate PDF grant per recipient; bounded PDF selection and actual upload-byte progress; server-preparation percentage is not fabricated |
| Owner devices / security / profile | `owner/FolioOwnerDevicesScreen.kt`, `owner/FolioOwnerSecurityScreen.kt`, `owner/FolioOwnerProfileScreen.kt` | Existing server operations; portrait remains local-only and is not authentication |
| Owner activity | `owner/FolioOwnerActivityScreen.kt` | Dedicated adaptive-navigation destination for renewal approvals and notifications |
| Owner / Recipient chat | `owner/FolioOwnerChatScreen.kt`, `recipient/FolioRecipientChatScreens.kt` | Uses existing chat DTOs and API operations |
| Recipient home / My folder / grant detail | `recipient/FolioRecipientLibraryScreens.kt` | Encrypted local grants, search, separate grant records and device-bound access |
| Recipient access / device profile / activity | `recipient/FolioRecipientAccessScreen.kt`, `recipient/FolioRecipientLibraryScreens.kt`, `recipient/FolioRecipientActivityScreen.kt` | Local device profile only; no invented Recipient cloud account |
| Protected continuous reader | `reader/FolioProtectedDocumentReaderScreen.kt` | Server-rendered page images, first-page opening gate, unified visible-page loading, page retry, zoom/pan, Lamp and privacy veil; page cache remains memory-only |
| Adaptive navigation | `layout/FolioExperienceAdaptiveScaffold.kt`, `layout/FolioExperienceWindowInfo.kt` | Compact/medium/expanded and fold-aware compositions; physical-device acceptance remains pending |

## Source refinements in this resume

- Owner Activity is now a first-class Owner navigation destination, not only a transient dashboard route.
- Owner dashboard metrics use stable G3 information surfaces and include document count, device bindings, unique labelled recipients and aggregate stored PDF size. Pending and failed initial loads no longer appear as a false zero.
- Recipient metrics use stable G3 surfaces; Recipient library labels consistently use “My folder”.
- Owner upload copy explicitly states that each upload creates one separate protected grant for one recipient.
- The reader's first-page gate is limited to initial opening; it no longer blocks the continuous reader if page 1 is later evicted while other pages remain cached.
- Initial and manually entered server URLs are health-checked before workspace selection. A failed health check returns the user to the connection form with an error rather than entering an unreachable vault.
- The Recipient authorization reveal displays the consumed one-time vault code alongside the verified recipient/document label before the 3D mechanism completes. The code remains covered by the existing `FLAG_SECURE` policy and is cleared when the reveal is consumed or dismissed.

## Explicitly blocked or unresolved

- The current Android API and backend route sources do not expose an Owner 24-hour renewal-approval inbox/decision endpoint. The Owner Activity screen explains this and does not fake approval actions.
- No in-app notification feed or push-registration endpoint is exposed. Owner and Recipient notification surfaces remain honest empty states.
- No remote folder CRUD contract was confirmed. Owner documents are grouped by recipient label; Recipient My folder represents separate encrypted grants. Do not add fake remote folder creation.
- **Server-side page pre-preparation remains a backend gap:** the current upload route validates page count, encrypts and stores the source PDF; the page endpoint renders each watermarked image on demand. The upload UI now describes this accurately instead of claiming that every protected page has already been prepared. The requested prepare-before-reader pipeline must be implemented after the UI phase.
- Owner portrait is local device storage only; no server profile-image sync is confirmed.
- Exact later Lamp timings/dimensions and optional break-time behavior remain unresolved because the saved master text is truncated. Current values are engineering defaults, not claimed exact source requirements.
- CDN photo availability, final composite contrast, font scaling, TalkBack, reduced-motion behavior, SceneView performance, foldable posture and all rendered visual acceptance still require the post-UI verification stage.

## Resume rule

Continue implementing the remaining source-level UI gaps in `ui/experience/`, preserve API/security/domain contracts, and do not run builds/tests/lint/CI/APK until the complete Owner + Recipient UI source gate is finished and the user authorizes the verification phase.

## Source review update — latest main snapshot

The current main tree contains **26 Kotlin source files** in the dedicated `ui/experience/` presentation package. A source-only scan of those 26 files found no imports from the rejected `ui.v2`, `ui.screens` or `ui.theme` presentation packages, no duplicate imports, no explicit TODO/FIXME/NotImplemented markers, and no empty `onClick = {}` callbacks. This is a textual source scan only; it does not prove compilation or runtime behavior.

Additional source refinements now present:

- The first-run connection screen shows a distant procedural vault. Once the saved HTTPS endpoint passes the public health check, the full-screen Welcome scene performs the camera approach before role selection.
- The recipient authorization reveal presents the actual recipient/document label and one-time vault code outside a modal/card, waits briefly, then starts the mechanical unlock. The code is RAM-only, covered by `FLAG_SECURE`, and cleared after use or reset.
- Owner document grouping is an expandable recipient-folder presentation derived from actual server recipient labels. It does not invent remote folder objects or CRUD operations.
- Owner unread conversation counts are shown as accessible navigation badges and are sourced from the Owner inbox response. The Activity screen can open the corresponding conversation; it does not invent a separate notification feed.
- Owner and Recipient chat drafts stay in memory rather than Android saved-state storage.
- Reader opening waits for a real first-page bitmap. The continuous reader uses a single visible-page loading indicator. Lamp illumination remains in the reader environment behind the PDF; the PDF page bitmap itself is not modified.
- Loading and error panels announce state changes as polite live regions; profile crop/size controls have explicit semantic labels; unread navigation badges expose their count to assistive technology.
- The connection health check clears prior-host health state before starting a new request, avoiding reuse of a stale successful health response.

## Current source-only verification boundary

Latest source tree snapshot checked at commit `9ec3377cd15adce4321428c00a0835b0dfd7eb9f`. The former `ui/v2`, `ui/screens` and `ui/theme` source directories are absent from `main`; the new entry point remains `MainActivity.kt` → `FolioVaultExperienceRoot`.

No build, compile, lint, unit test, UI test, instrumentation, CI, emulator, screenshot, APK or physical-device operation was run for this update. The user's testing hold is unchanged.

The unresolved backend and acceptance items listed above remain real blockers, not completed features. In particular, remote folder CRUD, Owner 24-hour renewal decisions, general notifications/FCM and server-side PDF page pre-preparation cannot be made functional by adding visual controls only.

## Source continuation update — 2026-12-07 (latest main snapshot)

- Recipient collection naming is consistently **My folder**. Recipient Activity reports assigned protected PDF grants separately from distinct device IDs with in-memory access tokens, avoiding an incorrect grant-to-token ratio.
- Owner Activity is wired as a normal Owner navigation destination, with explicit non-connected states for the 24-hour renewal-approval API and notification feed. Recipient Activity likewise avoids fabricated notification events.
- Reader preserves a continuous vertical page list and deliberately has no Previous/Next or page-jump controls. Each page supports tap-to-toggle 2× zoom; pinch/drag and the ordinary zoom controls remain available.
- Warm Lamp / Bedtime Mode is Reader-only and default-off. Its switch animates a black hanging pendant and cable; the surrounding Reader canvas fades fully black while a low-alpha warm radial display-only composition illuminates PDF page layers. The source bitmap is never mutated or exported. A G2 settings popover exposes accessible Warmth and Intensity sliders. Privacy veil disables page light and retracts the lamp.
- The wide ambient spotlight behind the PDF was removed so the lamp effect is confined to page layers. The physical lamp body is black; bulb color and glow respond to Warmth and Intensity. The default values and animation timing remain engineering choices because the saved master text does not provide exact values.
- Navigation overflow menus use bounded opalescent acrylic styling. Owner unread-message badges are accessible and source-backed. Upload/security settings surfaces were refined to avoid nested or oversized glass-card stacks.
- This remains source-only work. No Gradle build, compile, lint, unit/UI/instrumentation test, CI dispatch, emulator render, screenshot, APK or physical-device check was run. The test gate remains closed pending completion of the UI source and explicit user authorization.
- The backend-dependent blockers remain unchanged: full server-side PDF pre-preparation/progress, remote folder CRUD, Owner 24-hour approval decisions, and general notification feed/push registration. UI states are explicit and do not fake these capabilities.

## Source continuation update — 2026-12-07 (scene-atmosphere boundary)

- Commit: `553e8356ccb51094cf84e92fcd850dc5fad3717d`.
- Corrected the G0 natural-photo routing in `FolioVaultExperienceRoot.kt` to match the approved material/asset specification: the alpine lake appears only on Welcome/role selection; the misty forest appears only on authenticated Owner Overview and Documents; the connection form, Recipient workspace, secondary Owner destinations and protected Reader remain photo-free.
- Removed now-unreachable per-destination photo-alpha branches. The remaining photo opacity is selected only by the two permitted scene variants.
- This is a source-level presentation correction. No build, compile, lint, test, CI, emulator, screenshot, APK or device verification was run; the user's verification gate remains unchanged.

## Source continuation update — 2026-12-07 (large-window connection layout)

- Commit: `5bdc4fee079795af7d0cb4dcb3c8ebe8482c7f24`.
- Bounded the server connection form to a 620 dp maximum width while retaining full-width behavior on compact windows. The parent column centers the form, preventing an overly stretched URL-entry surface on tablets and desktop-sized windows.
- No build, compile, lint, test, CI, emulator, screenshot, APK or device verification was run. This remains source-only work under the user's verification hold.
## 2026-12-07 — User-confirmed light-only appearance correction

- The user explicitly confirmed that FolioVault must have **no dark theme**. This is a product requirement, not a preference that follows Android system appearance.
- FolioVaultExperienceTheme.kt now exposes only the fixed pearl/porcelain light color scheme. It no longer imports or reads isSystemInDarkTheme, accepts no dark-theme switch, and cannot select a dark Material palette.
- FolioVaultExperienceTokens.kt no longer derives semantic colors from background luminance or contains dark-mode branches. The reader surround is fixed to a light matte canvas; the protected PDF page pixels remain untouched.
- The procedural vault remains the approved milky opalescent outer vault with a blue crystalline system core. Natural atmosphere remains screen-scoped: lake at Welcome, misty forest on authenticated Owner Overview/Documents, no scene photo on connection, Recipient, secondary Owner destinations or Reader.
- This is a source-level correction only. Build, tests, screenshots, runtime rendering and device acceptance remain intentionally frozen until the complete UI source gate is finished.
## 2026-12-07 — Nature-scene liquid-glass finish

- Added a static, low-opacity water-drop/lens highlight layer using Compose Canvas. Three restrained radial lens bodies and curved opal edge glints are placed over the nature atmosphere; no animation, blur claim, pointer interception or content-layer decoration is introduced.
- The detail layer is composed only when the approved natural photo variant is active: Welcome lake and authenticated Owner Overview/Documents. Connection, Recipient, secondary Owner routes and protected Reader remain free of photo/lens overlays.
- Re-read the updated root and surface files from GitHub after both commits. This remains source-only; no build or rendered visual acceptance was run.
## 2026-12-07 — Continued light-only and material-hierarchy pass

- Android edge-to-edge status and navigation bars now explicitly use light-system-bar styling with transparent scrims. The platform theme sets light status/navigation icon appearance and matches the pearl canvas. Android forced-dark rendering is disabled at application level so device dark mode cannot recolor the app.
- The connection form now uses the stable G3 porcelain information surface rather than the G1 navigation/functional-glass surface. This follows the cross-OS material hierarchy: selected controls/navigation may be translucent; forms and dense information remain stable and readable.
- Increased the authenticated Owner Overview/Documents misty-forest layer from 13% to 21% opacity, remaining under the bounded 28% photo-loader ceiling and the authored opal lens highlights. Welcome retains the alpine-lake treatment. The Reader remains scenery-free and matte.
- Lowered the G1 signature surface fill to 74% porcelain opacity while retaining the white/cyan/lilac edge treatment and directional sheen, increasing the milky opalescent material impression without applying glass to dense G3 content.
- Re-read the updated MainActivity, AndroidManifest, platform theme, connection screen, experience root and surface source from GitHub. The light-only theme/tokens contain no system-dark selector, dark palette or luminance-driven dark branch.
- These are source-level changes only. Gradle, compile, lint, test, CI, screenshots, emulator and APK were not run; the user's UI-completion gate remains in force.
## 2026-12-07 — Natural-atmosphere continuity across workspaces

- Extended the soft sage/canopy color stop into the connection, Owner secondary destinations, Recipient workspace and remaining light atmosphere gradients. This gives the full experience one natural mist/foliage language without repeating a scenic photograph beneath every dense screen.
- The static opalescent droplet/lens detail layer now appears across all non-Reader routes, including photo-free connection and Recipient scenes. Protected Reader remains excluded from both the photo layer and droplet decoration; G4 stays matte and document pixels remain untouched.
- Photo routing remains deliberately distinct: alpine lake for Welcome, misty forest for authenticated Owner Overview/Documents, no photo wallpaper on chat/security/profile and Recipient views. This is paired with G3 opaque content surfaces so natural atmosphere does not reduce information readability.
- Re-read the current experience root after the change. No build or runtime verification was performed.
## 2026-12-07 — Active presentation tree re-audit

- Re-read the canonical `main` Git tree after the current design changes. Under `app/src/main/java/com/example/ui/`, the active presentation package is `experience/` (26 Kotlin source files); the only adjacent retained UI-support code is `profile/LocalOwnerAvatarStore.kt` plus `viewmodel/OwnerViewModel.kt` and `RecipientViewModel.kt`.
- The rejected `ui/v2`, `ui/screens`, `ui/theme`, `ui/designsystem` and `ui/settings` presentation directories are absent from the current Android source tree. The canonical active route remains `MainActivity.kt` → `FolioVaultExperienceRoot`.
- GitHub code-search spot checks for old UI package imports, `TODO`, `FIXME`, `NotImplemented`, empty `onClick = {}` and `coming soon` returned no matches. These search checks supplement but do not replace fetching every source file or compiler verification.
- This confirms the legacy Android presentation directories are not part of current `main`; it does not make any statement about separate older repositories.
## 2026-12-07 — Reader also remains light-only with Warm Lamp enabled

- Removed the black ambient backdrop that previously appeared as the Reader Warm Lamp extended. The Reader surround now interpolates from its light matte porcelain canvas toward a soft warm parchment tint, scaled by the actual lamp progress and intensity.
- The physical lamp animation, warmth/intensity controls and display-only warm light over the page remain intact. The source PDF page bitmap is not modified. The Reader no longer changes to a black/dark canvas when Warm Lamp is enabled.
- The 3D lamp shade itself remains a dark physical object for visual contrast; this is not an application theme or dark surface.
## 2026-12-07 — Compact-height Welcome adaptation

- The Welcome scene now switches to a vertically scrollable, top-to-bottom composition below 620dp window height, and scales its 3D vault viewport down to 148–188dp below 520dp. Taller windows retain the spacious distributed layout and larger portal.
- This avoids compressing the role-selection card or clipping the vault in landscape, split-screen and compact-height windows. The layout remains window-size driven rather than device-model driven.
- Re-read the updated Welcome source from GitHub. No runtime layout measurement or device rendering was performed.
## 2026-12-07 — Foldable tabletop source-state reconciliation

- The current `FolioExperienceAdaptiveScaffold.kt` and `FolioProtectedDocumentReaderScreen.kt` now both compute the horizontal separating-fold bounds relative to their actual window origin and lay out distinct top/bottom regions around the measured hinge gap when both panes meet minimum dimensions.
- This supersedes older 2026-12-05 checkpoint notes that described horizontal tabletop placement as only a coarse fallback. The older notes remain historical snapshots; current source contains coordinate-aware top/bottom placement.
- Actual hinge occlusion, posture changes, IME interaction, dialog positioning and physical foldable acceptance are still unverified without device/runtime testing.


## Source continuation — 2026-12-07 (renewal, notifications and prepared PDF integration)

This section supersedes the earlier "Explicitly blocked or unresolved" statements for 24-hour renewal approval, in-app notifications and server-side PDF pre-preparation. Earlier text is retained as a historical snapshot of the state before these changes.

### Implemented in source

- Server-owned access expiry is persisted on each device binding. A device-key challenge refresh can issue only the remaining approved time; it cannot silently extend the grant.
- Once the 24-hour window expires, a valid device-key proof creates a persistent pending renewal request and an Owner inbox notification. Owner endpoints list, approve and deny requests. Approval sets the next 24-hour expiry; denial is persisted and rate-limited by a cooldown.
- Owner and Recipient in-app notification feeds support retrieval and mark-as-read. Events include renewal requests/decisions, prepared-document readiness, document enable/disable, and device revocation. Owner Activity shows approval cards and notifications; Recipient Activity aggregates notifications across its bound grants. Both screens refresh while open and support manual refresh.
- OS push notifications are **not** configured. FCM credentials and Android Firebase project configuration are not present in the repository; in-app notifications do not imply OS push delivery.
- Activation creates a per-device PDF preparation record and starts server rendering. Each watermarked page is encrypted with AES-256-GCM using document/device/page-bound associated data before it is stored as an independent private object. Progress is persisted after every page; the Android Recipient screen polls the authenticated status endpoint and opens the protected continuous reader only after all pages report ready.
- Preparation supports retry, continue-later, server-side cancellation on Owner disable/revoke, recovery of stale jobs and a database fencing token that prevents stale workers from committing after a newer claim or access revocation. Prepared-page object deletion on device revoke is best-effort; any residual object remains encrypted and inaccessible through authorization.
- Added migration chain: `0004_renewal_approval_notifications` (parent corrected to the actual `0003_chat` revision), `0005_document_preparation`, and `0006_preparation_worker_lease`.
- Added backend tests for Owner-approved expiry renewal, real preparation status, notifications, access disable/revoke and prepared-page AES-GCM binding/tamper rejection. These tests have **not** been run yet.
- Added an opalescent spectral gradient pass above the approved Welcome lake and Owner misty-forest photos, composing the natural scenery with rose/lilac/cyan reflections. No gradient or scenery layer is placed over the protected PDF page.

### Current remaining blockers

- No build, Kotlin compilation, lint, backend pytest, CI, emulator/screenshot or physical-device verification has yet been run for this continuation.
- Production Alembic migrations `0004`–`0006` have not been applied and the live backend has not been deployed.
- Render/Neon throughput, 1–100 page preparation times, object-storage growth/egress, worker restart recovery and stale cache cleanup need measured deployment verification.
- Android OS push alerts require a Firebase project and app configuration not present in this repository.
- The inspected backend contract still does not provide remote folder CRUD; Owner recipient grouping and Recipient My folder remain views over actual grants, not fabricated remote folders.
- AI writing assistance remains disabled; no third-party provider has been selected or sent chat text.
- Device-key fingerprints are not equivalent to hardware-backed immutable handset identity; Key Attestation and managed-device policy remain unverified.
- UI appearance/accessibility acceptance still requires rendered compact/medium/expanded screenshots, text scaling, TalkBack/focus traversal, measured contrast, reduced-motion checks and physical foldable/device review.

### Verification state

This continuation is a source-only implementation record, not a release certificate. The app must not be described as built, tested, deployed or APK-ready until the corresponding verification artifacts exist.
