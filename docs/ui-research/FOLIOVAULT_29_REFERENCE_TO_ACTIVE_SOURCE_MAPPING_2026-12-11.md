# FolioVault — 29 reference images mapped to active UI source
**Date:** 11 December 2026  
**Source reference:** `docs/ui-research/FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md` (user-supplied 29-image reference archive, inspected and mapped by the earlier source pass).  
**Active branch:** `work/folio-ui-source-completion-20261209`  
**Evidence class:** source-to-reference mapping only; not rendered comparison or device acceptance.

## 1. Four distinct systems — do not blend

These are separate systems, not variants of one generic glass effect:

1. **Milky Opal Vault** — its own enclosure/shell material. Creamy frosted diffusion, pearl/silver body and restrained pearlescent reflections. Active source: the vault shell/door materials in `FolioDigitalVault3D.kt`. Do not apply its opalescent colour-shift to navigation or ordinary workspace controls.
2. **Liquid Glass** — a separate navigation/control material and interaction system. Active source: `GlassNavigationSurface`, `GlassNavigationItem` and selected bounded controls in `FolioVaultRoot.kt`. The current source draws neutral translucent surfaces, cool reflections, press sheen and subtle droplet highlights. It does not use Milky Opal's pink/lavender/cyan pearlescence. It is currently a Compose-rendered translucency/highlight treatment, not verified live backdrop blur/refraction or optical distortion.
3. **FAV Natural-Scene Gradient** — a distinct photo/colour-composition system: nature remains partially visible through the background photo layer while a localized scene-matched gradient fades across the page. Current source composition: `FolioNaturalPhotoBackground` + `PageThemeAtmosphere` + route-selected nature-photo URL in `FolioVaultRoot.kt`. This is not Liquid Glass and not Milky Opal. The current implementation is a source-level approximation; crop, fade balance, contrast and exact FAV fidelity remain to be rendered and calibrated.
4. **Blue System Core** — separate crystalline/circuit core geometry inside the vault. Active source: the dedicated Blue System Core nodes/materials in `FolioDigitalVault3D.kt`. It is not the vault shell, not the Liquid Glass navigation and not the FAV background.

The scene can contain multiple distinct elements at once (for example, a Milky Opal enclosure surrounding a Blue System Core). That does not make their materials interchangeable.

## 2. Per-image source mapping

Image numbers below follow the **actual `refimg.zip` member order** as inspected on 12 December 2026. Use the exact archive path/visual description, not a bare number, where another board has its own numbering. The archive's FAV image is exactly `RefImg/fav.jpeg` at ZIP index 09. A separate user-approved Light-Mode reference board uses its own IDs 16 and 21 for the Owner/Recipient forest-auth direction; those two board IDs must not be treated as ZIP image numbers 16 and 21.

| Reference | Required visual idea | Active source mapping | Source status / gap |
|---|---|---|---|
| 01 | Milky pearlescent translucent vault shell with fine ribs and pink-metal details | `FolioDigitalVault3D.kt`: `pearlShell`, pearl door, rose-metal fasteners, outer shell and radial assembly | **Present in source** as the dedicated Milky Opal shell. Rendered translucency/pearlescence still needs visual calibration. |
| 02 | Futuristic laboratory entrance, luminous portal and architectural depth | `FolioDigitalVault3D.kt`: nested portal structure, cool fill, chamber lighting and compute bays | **Present in source**, translated into the light pearl/blue direction rather than copying the dark scene. |
| 03 | Bright circular chamber, concentric ceiling rings and translucent walls | `FolioDigitalVault3D.kt`: layered portal frames, rails and concentric geometry | **Partial**: geometry is present; exact circular chamber/ceiling composition is not established by source inspection. |
| 04 | Transparent blue cube with illuminated circuit traces | `FolioDigitalVault3D.kt`: dedicated Blue System Core cube, inner compute layers and emissive traces | **Present in source** as a separate core element. |
| 05 | Large portal doorway and sense of human-scale distance | `FolioDigitalVault3D.kt` camera and `FolioVaultRoot.kt` Welcome vault approach | **Present in source** as approach and reveal; rendered scale/framing remain unverified. |
| 06 | Pale corridor with repeated luminous ribs and vanishing point | `FolioDigitalVault3D.kt` nested portal frames/structural rails; welcome camera movement | **Partial**: depth rails exist; full corridor perspective is not proven equivalent. |
| 07 | Crystalline shield/lock emblem | `FolioDigitalVault3D.kt` radial lock rings/keypad and Owner Security surface icons | **Partial**: lock/security cues exist; no standalone matching crystalline shield component was identified. |
| 08 | Symmetrical compute/server aisle | `FolioDigitalVault3D.kt` forensic-compute bays behind the aperture | **Present in source** as restrained compute bays, not a dark industrial room. |
| 09 / `RefImg/fav.jpeg` | FAV rainforest with localized green gradient and translucent interface | `FolioNaturalAtmosphere.kt` `FolioNaturalPhotoBackground`; Root photo-route selection and `PageThemeAtmosphere` gradient | **Partial**: photo and route-gradient layers exist. The reference JPEG itself is not shipped; exact colour fade/crop/contrast and filename-to-index reconciliation remain open. |
| 10 | Pale iris/aperture door | `FolioDigitalVault3D.kt` hinged radial door plus four segmented glass-iris panels | **Present in source** as procedural lock/iris motion. |
| 11 | Airy blue-white translucent corridor | Vault portal frames and neutral glass/navigation highlight vocabulary | **Partial**: architectural depth exists; no separate corridor screen is required. |
| 12 | Warm orange/cream enterprise dashboard: sidebar, metrics, case/list rows, calendar and task groups | `OwnerOverview` in `FolioVaultRoot.kt` | **Present in source** for API-derived metric hierarchy and folder inventory; palette and unrelated business/task data are not copied. |
| 13 | Dark translucent workspace with Task Manager, Analytics and Team panels, charts and recent messages | `OwnerOverview`, `OwnerActivity`, `OwnerMessages` in `FolioVaultRoot.kt` | **Partial**: real dashboard/activity/message groups exist. Generic task management, video calls and sample analytics are intentionally excluded. |
| 14 | Pale mint document table with filter controls, metadata columns, status pills and Add document | Owner Documents and Recipient Library in `FolioVaultRoot.kt` | **Present in source** for searchable document/grant records and actions; stable surfaces retain readable rows and status. |
| 15 | PDF viewer with a side menu for Eye Protection, Day, Night, Parchment and Read | `FolioProtectedReader.kt` and Reader controls | **Partial**: Reader mode/control grouping exists for supported zoom, Lamp/bedtime and break features. No unsupported Night/Parchment themes; app remains Light Mode and PDF page pixels remain matte. |
| 16 | Two-screen light-blue neumorphic profile and share sheet | `OwnerProfileScreen.kt` and Owner profile route in `FolioVaultRoot.kt` | **Partial**: local identity/avatar and grouped profile actions exist. Social metrics, follower counts and third-party sharing are not copied. |
| 17 | Alpine mountain scene with tall translucent vertical navigation and central content | `WelcomeVault`, `GlassNavigationSurface`, `AdaptiveWorkspaceNavigation` in `FolioVaultRoot.kt` | **Present in source** for bounded navigation over a separate atmosphere layer; crop, contrast and rendered rail fidelity remain open. |
| 18 | Multi-panel scenic desktop/workspace collage with a main surface and smaller control previews | Owner/Recipient expanded workspace layouts and adaptive panes in `FolioVaultRoot.kt` | **Partial**: responsive workspace hierarchy exists; exact collage layout and rendered scaling remain unaccepted. No unrelated travel/media controls. |
| 19 | Dark-green terraced scene with compact floating glass menu | FAV route composition and `GlassNavigationSurface` in `FolioVaultRoot.kt` | **Partial**: nature/gradient and contextual navigation principles map to workspace. This ZIP item is not a sign-in screen. |
| 20 | Large frosted login form over a misty evergreen forest | `OwnerSignIn`, `RecipientActivation`, `AUTH_NATURE_PHOTO` in `FolioVaultRoot.kt` | **Present in source** as the shared forest-auth route treatment; keep one role route visible at a time and maintain readable stable form surfaces. |
| 21 | Bright blue Zermatt/alpine scene with centered translucent identity/location card | `WelcomeVault` and the full-screen authorized identity reveal in `FolioVaultRoot.kt` | **Partial**: use identity focal point and bounded primary action only. Do not add travel/location/runner features. This ZIP index is not the separate Light-Mode board's authentication ID 21. |
| 22 | Grass/meadow background behind compact date-grid calendar | Owner Activity/renewal timeline in `FolioVaultRoot.kt` | **Partial**: timestamp hierarchy can borrow the grouping concept; no standalone calendar/date-management feature or API is inferred. |
| 23 | Misty mountain/evergreen forest with compact centered Login form | `OwnerSignIn`, `RecipientActivation`, authentication forest route in `FolioVaultRoot.kt` | **Present in source** as an alternate forest-auth composition reference; exact photo crop/panel visual acceptance remains open. |
| 24 | Warm cabin/interior with an editorial action card and call-to-action | Welcome and nature-integrated workspace page composition in `FolioVaultRoot.kt` | **Partial**: one bounded action surface over an atmospheric base; no booking/home-rental functions are copied. |
| 25 | Green foliage behind a grid of floating circular system controls | Reader Lamp/zoom/break controls and bounded contextual action surfaces | **Partial**: named FolioVault controls exist; protected Reader is deliberately matte/photo-free, not a photographic control background. |
| 26 | Mountain valley behind a broad translucent compact action/control panel | `GlassNavigationItem`, compact navigation and contextual control groups in `FolioVaultRoot.kt` | **Partial**: action grouping and bounded surface principles map to compact/adaptive controls; the source actions remain FolioVault-specific. |
| 27 | Nordic mountain/travel editorial website with hero, headings, side navigation and content cards | Owner document detail and Reader information hierarchy; expanded layout principles | **Partial**: hierarchy/spacing principles only; no travel content, website feature or photo-backed PDF page is added. |
| 28 | Forest-backed comment/issue-log cards with short status labels | `OwnerMessages`, `RecipientMessages`, `RecipientChatConversationPane`, Owner Activity in `FolioVaultRoot.kt` | **Partial**: real message/report/notification states exist; readable stable text surfaces and API-derived statuses take priority over translucent card effects. |
| 29 | Misty nature background with a compact audio-player/progress control | Compact Reader/preparation status and contextual control placement | **Partial**: progress/control grouping only; no audio player or music feature is added. PDF page content remains matte. |

## 3. Active component source evidence

- `app/src/main/java/com/example/foliovault/components/FolioDigitalVault3D.kt`: procedural pearl/opal shell, hinged door, concentric lock rings, four iris panels, forensic-compute bays, Blue System Core and authorized reveal. The file comment explicitly distinguishes the shell and inner core.
- `app/src/main/java/com/example/foliovault/components/FolioNaturalAtmosphere.kt`: `FolioNaturalPhotoBackground` loads approved HTTPS scene photos in RAM only, bounds encoded bytes and decode edge, and recycles the bitmap. It does not implement the gradient itself.
- `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt`: selects natural photos/alpha by role and route; `PageThemeAtmosphere` adds page-specific gradient; `GlassNavigationSurface` and `GlassNavigationItem` implement separate neutral Liquid Glass-inspired navigation/press feedback; `AdaptiveWorkspaceNavigation` handles compact/rail/Book/Tabletop/fold fallback.
- `app/src/main/java/com/example/foliovault/navigation/FolioWindowPosture.kt`: lifecycle-aware separating-fold posture collection.
- `app/src/main/java/com/example/foliovault/reader/FolioProtectedReader.kt`: matte protected-page stream and Reader controls.
- `app/src/main/java/com/example/foliovault/owner/OwnerProfileScreen.kt`: Owner local identity/profile screen.

## 4. Explicit outstanding source and acceptance gaps

1. **Do not merge material systems:** Milky Opal remains the vault enclosure only; Liquid Glass remains the separate navigation/control system; FAV remains the natural-photo/gradient composite; Blue System Core remains the inner technology core.
2. **Liquid Glass is not yet real backdrop refraction:** current source uses translucent Compose fills, highlight/reflection gradients and interaction sheen. Live background sampling, optical distortion, depth-dependent blur and physically accurate refraction are not proven/implemented by this source pass.
3. **FAV requires visual calibration:** the photo loader and route gradient are separate layers; crop, local colour-field position, translucency and readable text contrast need rendered comparison. Production photography must have separately verified licensing; reference screenshots are not production assets.
4. **Milky Opal requires rendered calibration:** shader/material parameters exist in the procedural 3D shell, but actual SceneView material rendering, reflections and performance remain unverified.
5. **Blue System Core is a separate mesh/material group**, but animation, light balance and visual fidelity need a real rendered comparison.
6. **29-image index discrepancy:** older implementation notes and the 11 December per-image analysis disagree on some numeric image IDs. Use the exact archive path/visual description (especially `RefImg/fav.jpeg`) and reconcile the ZIP manifest before treating numerical indices as canonical.
7. No screenshot comparison, compile, build, tests, CI, APK, device installation, TalkBack session, GPU profile or physical-device acceptance was performed. This document is a source mapping, not completion approval.


## 5. 11 December source-level confirmation and corrections

Latest active source blobs inspected after the first map:
- `FolioDigitalVault3D.kt` — `77fe907413b0b36ff436d3bcd5e60ed424eb0341`: procedural Milky Opal shell, hinged radial door, concentric rings, forensic compute bays, four iris panels and distinct Blue System Core.
- `FolioNaturalAtmosphere.kt` — `1ae79b197c6134c9b67f53f042d0b03efbf4b4c4`: RAM-only HTTPS photo loader with redirect disabled, 8-second connection/read timeouts, 12 MiB encoded-byte limit, 1600 px decode edge, cancellation checks and bitmap recycling. This component loads the photo; it does not itself implement the gradient.
- `FolioVaultRoot.kt` — latest blob recorded in the current-source audit: route-specific photo selection/alpha, page atmosphere gradient, neutral Liquid Glass navigation and fold-aware layout.
- `FolioWindowPosture.kt` — `cd5891484a14af58c9ae06635c58a83af64846ae`: lifecycle-aware separating-fold observation.
- `FolioProtectedReader.kt` — `d71c0e4cd1c711517e4826b2a333f2d398bcfdf8`: matte protected page canvas and labelled zoom, Lamp, break, privacy and per-page retry controls.

The current map is still only a source mapping. SceneView materials, photo/gradient composition, contrast, frame pacing, fold geometry and accessibility must be compared on actual displays later.


## 6. Interaction semantics tied to the mapped controls

- Navigation and adaptive workspace references (especially images 16, 17, 18, 24 and 25): `GlassNavigationItem` exposes Tab role and selected state. The icon description is suppressed when the visual text label is present and retained when the label is hidden.
- Welcome/Owner sign-in/Recipient activation (images 19, 20 and 22): Owner passphrase and Recipient activation fields use the keyboard Done action to call their normal ViewModel submit methods; the same ViewModel validation/busy guards apply as for the visible buttons.
- Owner profile (image 15): Profile-to-Security is a named button role with a 48 dp minimum interaction height; crop sliders already expose content descriptions and state descriptions.
- Reader control references (images 14, 24, 27, 28 and 29): close, zoom, bedtime, break and Lamp controls use named IconButtons; the zoom slider exposes its state; page counts announce as a polite live region; each protected page and page-loading placeholder has a page-specific accessible description.
- Explicit custom focus traversal/hardware keyboard navigation is not yet mapped to a separately authored FocusRequester order. Default Compose layout/semantics order remains to be verified using TalkBack and a hardware keyboard.


## 7. Messaging and Owner Security interaction references — semantic follow-up

- Wide-screen chat conversation/document selectors (references 26/27) now expose Button role, selected state and explicit selected/open state descriptions, with a minimum 56 dp row height.
- Owner credential rotation controls use keyboard Next then Done. Done triggers the same existing guarded ViewModel method as the visible control.
- Owner Security document/global ban, revocation and session controls remain separate confirmation dialogs with explicit Confirm/Cancel labels; their explanatory copy names the distinct scope.
- Owner Library access Switch exposes an accessible name tied to the PDF title and its Enabled/Disabled state. Recipient local unlink dialog explicitly warns it is local-only and does not revoke the server grant.
- These controls are source semantics and interaction mappings, not visual or screen-reader acceptance.


## 8. Reader and cross-screen adaptive refinements — source follow-up

- Reader controls from references 14/24/27/28/29 now have an explicit width-based toolbar layout: below 600 dp the page title/status is on its own row, controls on a second row; below 264 dp the controls use 3+2 rows; 600 dp and above keeps one row. The underlying continuous protected-page list and matte canvas remain unchanged.
- Root role transitions respect the Android animator setting and use no transition when animation is disabled. Vault opening/camera approach and the Reader Lamp also have system-animation checks.
- Owner/Recipient screen titles, Owner Profile, Owner Security and Reader document title expose heading semantics. This supplements named controls, selected-state semantics and polite error/loading announcements.
- Owner folder create/rename use IME Done with the existing ViewModel action; credential rotation retains Next/Done. These are source-level mappings, not runtime acceptance.


## 9. Foldable Reader placement and fallback

- The Reader/control references (14, 24, 27–29) now map to `FolioProtectedReader.kt`'s own separating-fold wrapper rather than assuming Root workspace navigation handles Reader posture.
- Vertical Book posture selects the wider usable pane; horizontal Tabletop selects the taller usable pane. Hinge bounds are converted from window-relative to Reader-local coordinates, then clamped to the measured Reader viewport. The unused display segment and hinge remain clear.
- If no pane meets the minimum Reader size, an in-pane posture notice provides Close Reader, and System Back also exits Reader. Recipient's regular workspace header/insets are not duplicated while the Reader is open.
- The Reader remains a continuous vertical document stream and keeps a matte PDF canvas. This is source geometry, not physical-foldable acceptance.


## 10. Messenger message alignment and Welcome server URL source implementation

- Reference 27's conversation-card direction is now reflected in a shared `MessengerMessageBubble`: current-role messages align right, peer messages align left, width is bounded, and sender/time/body/status/Seen and Recipient reporting remain. This uses the existing separate Liquid Glass surface; no audio feature is added.
- The Welcome route now exposes a prefilled, editable HTTPS server-origin field and requires an explicit Connect action before health verification and the 2.6-second camera approach. The setting persists locally and is reused by Owner operations and new Recipient activation. Remote HTTP, embedded credentials, query/fragment values and API path suffixes are rejected; HTTP is permitted only for the explicit local development hosts. Changing endpoints detaches the in-memory Owner session first and attempts logout against the previous endpoint using the captured old token. Existing Recipient grants retain their own persisted server URLs and are not rewritten when the current endpoint changes. Source commits: `ce380599`, `2d3bb1e8`, `0ce96376`, `36919841`, `787adcd2`, `4ce5d995`.
- Added `VaultServerUrlValidationTest.kt` with Robolectric/JUnit source cases for HTTPS origins, local-only HTTP, unsupported schemes, embedded credentials, query/fragment/path rejection and invalid ports. These tests are source additions only and have not been run under the still-active UI-first verification freeze.
- Source implementation is now present; server URL runtime acceptance, endpoint-switch behavior, persistence, old-session remote revocation outcome, and Owner/Recipient health lifecycle remain uncompiled and unverified.

- Photo contrast remains source-only: opaque `StableSurface` is used for durable forms/content; bounded `GlassNavigationSurface` is translucent at 0.62–0.82; route photo alpha and gradient are present, but no measured contrast over real photo crops exists.


---

## 11. 12 December 2026 — ZIP-order correction and cross-board ID separation

The per-image table above has been reconciled against the actual ordered archive entries and individual visual inspection. The corrected ZIP identities include: 14 = pale document table; 15 = PDF reading-mode side menu; 16 = two-screen neumorphic profile/share sheet; 20 and 23 = two forest login panels; 21 = blue alpine identity/location card; 28 = forest comment/issue cards; 29 = compact music-player reference.

**Do not conflate reference namespaces.** The user's explicit instruction that separate Light-Mode board IDs 16 and 21 are the forest authentication references for Owner sign-in and Recipient activation remains authoritative for those board files. The ZIP archive's numeric entries 16 and 21 depict a profile/share sheet and an alpine identity card respectively. The current source route still uses the user-approved forest-auth composition for both sign-in and Recipient activation. Use board-qualified IDs or exact filenames in future reviews.

FAV is definitively ZIP entry 09, `RefImg/fav.jpeg` (3840 × 2160); historical '09 vs 19' notes are resolved for the ZIP namespace. No archive reference image is approved as a production asset.

Source-to-reference status remains source-only; no visual screenshot, runtime, licensing or device acceptance is implied.