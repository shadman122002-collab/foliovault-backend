# FolioVault — 29 reference images mapped to active UI source
**Date:** 11 December 2026  
**Source reference:** `docs/ui-research/FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md` (user-supplied 29-image reference archive, inspected and mapped by the earlier source pass).  
**Active branch:** `work/folio-ui-source-completion-20261209`  
**Evidence class:** source-to-reference mapping only; not rendered comparison or device acceptance.

## 1. Four distinct systems — do not blend

These are separate systems, not variants of one generic glass effect:

1. **Milky Opal Vault** — its own enclosure/shell material. Creamy frosted diffusion, pearl/silver body and restrained pearlescent reflections. Active source: the vault shell/door materials in `FolioDigitalVault3D.kt`. Do not apply its opalescent colour-shift to navigation or ordinary workspace controls.
2. **Liquid Glass** — a separate navigation/control material and interaction system. Active source: `LiquidGlassNavigationSurface` and `LiquidGlassNavigationItem` in `FolioVaultRoot.kt`. The surface uses Haze 2.2.0 `hazeGlass` with `GlassStyle.regular.then { ... }` and `HazeInput.Sources` from the atmosphere-only Haze source with `ClearWhenUnavailable`. Regular configures source-backed blur, responsive depth and edge refraction, tint, ambient/Fresnel lift and specular lighting in the full Glass renderer. The Haze fallback can simplify these optics and omit refraction/chromatic aberration on unsupported paths; it is not pixel-identical to Apple Liquid Glass or a native Android window-backdrop effect. Neutral tint, cool reflections, droplet highlights and press sheen remain separate from Milky Opal's pink/lavender/cyan pearlescence.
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
| 07 | Crystalline shield/lock emblem | `FolioDigitalVault3D.kt` faceted outer/inner shield frames, inset keyhole and symmetric circuit traces surrounding the Blue System Core | **Present in procedural source**: the shield is decorative and never grants access. Rendered geometry, overlap, material fidelity and performance remain unaccepted. |
| 08 | Symmetrical compute/server aisle | `FolioDigitalVault3D.kt` forensic-compute bays behind the aperture | **Present in source** as restrained compute bays, not a dark industrial room. |
| 09 / `RefImg/fav.jpeg` | FAV rainforest with localized green gradient and translucent interface | `FolioNaturalAtmosphere.kt` `FolioNaturalPhotoBackground`; Root photo-route selection and `PageThemeAtmosphere` gradient | **Partial**: photo and route-gradient layers exist. The reference JPEG itself is not shipped; exact colour fade/crop/contrast and filename-to-index reconciliation remain open. |
| 10 | Pale iris/aperture door | `FolioDigitalVault3D.kt` hinged radial door plus four segmented glass-iris panels | **Present in source** as procedural lock/iris motion. |
| 11 | Airy blue-white translucent corridor | Vault portal frames and neutral glass/navigation highlight vocabulary | **Partial**: architectural depth exists; no separate corridor screen is required. |
| 12 | Warm orange/cream enterprise dashboard: sidebar, metrics, case/list rows, calendar and task groups | `OwnerOverview` in `FolioVaultRoot.kt` | **Present in source** for API-derived metric hierarchy and folder inventory; palette and unrelated business/task data are not copied. |
| 13 | Dark translucent workspace with Task Manager, Analytics and Team panels, charts and recent messages | `OwnerOverview`, `OwnerActivity`, `OwnerMessages` in `FolioVaultRoot.kt` | **Partial**: real dashboard/activity/message groups exist. Generic task management, video calls and sample analytics are intentionally excluded. |
| 14 | Pale mint document table with filter controls, metadata columns, status pills and Add document | Owner Documents and Recipient Library in `FolioVaultRoot.kt` | **Present in source** for searchable document/grant records and actions; stable surfaces retain readable rows and status. |
| 15 | PDF viewer with a side menu for Eye Protection, Day, Night, Parchment and Read | `FolioProtectedReader.kt` and Reader controls | **Partial**: Reader mode/control grouping exists for supported zoom, Lamp/bedtime and break features. No unsupported Night/Parchment themes; protected PDF page pixels remain matte. Liquid Glass is the Mother Theme; the current semantic colour scheme is a separate implementation choice. |
| 16 | Two-screen light-blue neumorphic profile and share sheet | `OwnerProfileScreen.kt` and Owner profile route in `FolioVaultRoot.kt` | **Partial**: local identity/avatar and grouped profile actions exist. Social metrics, follower counts and third-party sharing are not copied. |
| 17 | Alpine mountain scene with tall translucent vertical navigation and central content | `WelcomeVault`, `LiquidGlassNavigationSurface`, `AdaptiveWorkspaceNavigation` in `FolioVaultRoot.kt` | **Present in source** for bounded navigation over a separate atmosphere layer; crop, contrast and rendered rail fidelity remain open. |
| 18 | Multi-panel scenic desktop/workspace collage with a main surface and smaller control previews | Owner/Recipient expanded workspace layouts and adaptive panes in `FolioVaultRoot.kt` | **Partial**: responsive workspace hierarchy exists; exact collage layout and rendered scaling remain unaccepted. No unrelated travel/media controls. |
| 19 | Dark-green terraced scene with compact floating glass menu | FAV route composition and `LiquidGlassNavigationSurface` in `FolioVaultRoot.kt` | **Partial**: nature/gradient and contextual navigation principles map to workspace. This ZIP item is not a sign-in screen. |
| 20 | Large frosted login form over a misty evergreen forest | `OwnerSignIn`, `RecipientActivation`, `AUTH_NATURE_PHOTO` in `FolioVaultRoot.kt` | **Present in source** as the shared forest-auth route treatment; keep one role route visible at a time and maintain readable stable form surfaces. |
| 21 | Bright blue Zermatt/alpine scene with centered translucent identity/location card | `WelcomeVault` and the full-screen authorized identity reveal in `FolioVaultRoot.kt` | **Partial**: use identity focal point and bounded primary action only. Do not add travel/location/runner features. This ZIP index is not the separate Light-Mode board's authentication ID 21. |
| 22 | Grass/meadow background behind compact date-grid calendar | Owner Activity/renewal timeline in `FolioVaultRoot.kt` | **Partial**: timestamp hierarchy can borrow the grouping concept; no standalone calendar/date-management feature or API is inferred. |
| 23 | Misty mountain/evergreen forest with compact centered Login form | `OwnerSignIn`, `RecipientActivation`, authentication forest route in `FolioVaultRoot.kt` | **Present in source** as an alternate forest-auth composition reference; exact photo crop/panel visual acceptance remains open. |
| 24 | Warm cabin/interior with an editorial action card and call-to-action | Welcome and nature-integrated workspace page composition in `FolioVaultRoot.kt` | **Partial**: one bounded action surface over an atmospheric base; no booking/home-rental functions are copied. |
| 25 | Green foliage behind a grid of floating circular system controls | Reader Lamp/zoom/break controls and bounded contextual action surfaces | **Partial**: named FolioVault controls exist; protected Reader is deliberately matte/photo-free, not a photographic control background. |
| 26 | Mountain valley behind a broad translucent compact action/control panel | `LiquidGlassNavigationItem`, compact navigation and contextual control groups in `FolioVaultRoot.kt` | **Partial**: action grouping and bounded surface principles map to compact/adaptive controls; the source actions remain FolioVault-specific. |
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
2. **Liquid Glass implementation boundary:** Haze 2.2.0 `GlassStyle.regular` configures source-backed blur, size-responsive depth and edge refraction on the bounded navigation surface. The selected `HazeInput.Sources` path captures only the atmosphere/photo/gradient source and uses `ClearWhenUnavailable`; the experimental Android 17 native `Backdrop` path is disabled. Haze fallback renderers may simplify or omit refraction/chromatic aberration, so verify which renderer is actually active, blur/refraction visibility, fallback behavior, capture bounds, frame pacing, contrast and optical legibility through screenshots and device/GPU profiling. Do not claim Apple pixel parity or a physical water simulation.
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
## 12. Canonical ZIP entry manifest — 12 December 2026

Stable image identity is the complete path below, not an index taken from another presentation board. These are ZIP member order numbers from `refimg.zip`; dimensions were read from each embedded JPEG. The 29 member list is complete and has no duplicate paths.

| ZIP # | Exact archive member | Pixel dimensions | Observed subject | FolioVault target / boundary |
|---:|---|---:|---|---|
| 01 | `RefImg/nl84fvEgfYhKtyLhSvsxkBuMTeOn8ZjYAFwANaaKuL8U3lzM5Zge5xoajVIwqxHfvalPBsXGp5igeKrczn7PoV3uVc9lZVsCZmwtTDZp8jRj5wXuGueu_jBTdGq0J_oAuYl30qcYfKPvv63IfOfPGos_A0mN51AYSkeUSHAkHObHTCg-HatuHCMXceGpTS5S.jpeg` | 1120×1120 | Milky Opal pearlescent vault enclosure | FolioDigitalVault3D.kt — outer shell/door; separate from core. |
| 02 | `RefImg/LOiQpwdSNgwhSxAmldOgYfz93R4Q6jTqGMHJSJjbQEjdCzc8V6yKhb1KCVhRshWKNyfVfNMVlf79BznW_rHcedg4aIqnJw6k4BVaWeinNBt5X9VIMu4_yOk4yy42mvyrmMxceWhxjci7kYPQV2bW6lhRuLRbL38X2K7y1dk3Dqt2agPfhGgpZ4doWw7rGBZm.jpeg` | 1200×896 | Futuristic dark glass research-lab portal | FolioDigitalVault3D.kt — translate structure to light pearl/blue, not dark workspace. |
| 03 | `RefImg/KAfop_FiPHS3BEdqzCN0vByJc03u4KfjptAj5Y-6hs57MW3f9djxPkw7_sShO77-2h7O_97MhXGn1W2BlHMfYQxNa92pZA5l4L2j3joWtubzRJyKRixwpX8u9xDQlGIsICnY_tpmI8-K3LS63bfqdxSe3j22Rmujtzx-jodpVUtq1SKkEY0id4GxqKPO1EJn.jpeg` | 2048×1366 | Bright circular chamber and concentric ceiling rings | FolioDigitalVault3D.kt — portal frames/radial environment; exact ceiling composition partial. |
| 04 | `RefImg/c1QkM3D2wv-g9A-PKJn6BADrxeprJ4Jcuw1BZENrHxxgnTDHGZi_AbMd9NmKInolQ6g5IyxVEO0bCeV7w6vhL7ZWkYoEOx_c9mPpBFmP6-q0qMIiX075pTcA04B5Zf4TMFPFdk_pZB7-3ygY8pr0_LvqOAgyneblYTaa6Qm6PWK4L5Rwuo4qKcEuF1gXT95t.jpeg` | 1192×761 | Transparent blue circuit cube on plinth | FolioDigitalVault3D.kt — Blue System Core inner mesh/material group. |
| 05 | `RefImg/pLtVIOiZuqkCa8NC1nqIta7JPCbqq4HbH864KQuqLwSGHoVAnAJ-u7up2scpXFiIS376E6V6udm8YzdPyGDmAo55CWkEcyaKQ-f3yY4MG2zWr_5Um-JSSta-Xg6i1ZBTngVXNnfWsW0ghtzGqE33eq5Vpk9yUL4itrpt-cRO4eOJ_MWjYGQlaqwJeBmX_8oS.jpeg` | 1680×1125 | Human-scale luminous white/blue doorway | FolioDigitalVault3D.kt + FolioVaultRoot.kt Welcome approach/reveal. |
| 06 | `RefImg/MYXJ8PsOpu1lEZz8ZtJkZgNggz6bHVIZ41MZiBCR6j50ybQuhufoPTLBFEdbJXLJfvtB0tuXubvklGXSBqYfqEroqoqWLpBYZSHY2zjSwSrE6JuxJHiHWAfzZ3O3CEOKUvVvsJwu2TXhcDz_EFjdDlwe9_LlgMB98RRvdSnegmSY01Y_59hl-V4F9jaR90Dp.jpeg` | 2048×1365 | Pale corridor with repeated ribs/vanishing point | FolioDigitalVault3D.kt — layered rails and approach camera depth. |
| 07 | `RefImg/CQx72xctq_cGqPGwSnB5dR8-bl_8s9bzgpdD2Y0BXDciCexDF8XnkCsEc0JZhW-KFyhj-h19lrW3vb3jZlz-LUVPudA44cXHKBosKMGLz3h_nG_TufV__01cGS23WeAv_HN5H58e8Kq__iM6nR54J5vWCbr6HQM_Z92WySau67sT-tYltkgl9GSjztBWhM20.jpeg` | 2400×3141 | Faceted crystalline vertical shield/lock motif | Vault security emblem and authorization motif; not a standalone screen or repeated badge. |
| 08 | `RefImg/Yh23KLzNFSkGMbq3cobbdb-bV-uECDeCB95yvwlH7v2_0f9MHt5em2XEFlwNPEyb_-lC9lr4PUnbK8ewO1OxomnfBTBsHzfAeqZfdsyQ4LYQXkIBJX3ZxU9RoVptCkFtylFC-2DwK6F_uYra5M92HQWLjqxGkzBhcmziok_J233fqqSuXS3aolMAUrJri1Uh.jpeg` | 1080×612 | Symmetric white compute/server aisle | FolioDigitalVault3D.kt — restrained compute bays behind portal. |
| 09 | `RefImg/fav.jpeg` | 3840×2160 | FAV rainforest desktop/workspace with localized green gradient | FolioNaturalPhotoBackground + route-selected gradient in FolioVaultRoot.kt; exact photo is reference only, not an app asset. |
| 10 | `RefImg/vdz1wwrwYIXLxTgoqVrlvQ0Is3v2ez0EfvLOrVWSCEfWgZ_LKOvICVQvw4u5EmqDmx0UIMg_RlN417sIYH2FiKYRFUQrbWM_44tFqg8Lx0Pzddp8AS1ia-yoaNtQwCknbA4ZGsGpXHp1eMVUDqIVIiVEV5Kq9VmWeMaVpZEojJkjUFH-5iz7inNNHw71C5D2.jpeg` | 736×385 | Circular iris/aperture tunnel/door | FolioDigitalVault3D.kt — hinged radial door and segmented iris panels. |
| 11 | `RefImg/1p8USVaA2OTkGfDrMAon0Hltywjn4jIP5Z5w0a-Y7UPZwV05M_t79_0U6BOP_7NbBndxHG62Z97-_binrFarpDwobjN8-gET0PcbasRy-HCWikZUIuZJDoOjuCuEGMXExZ_ZeQ3XcUXU_wjdvqJpDnYu_aUCvef0C99SLshaJkamhmaVagJB88q0wGjAfoJj.jpeg` | 1200×950 | Airy blue-white glass data corridor | Vault transition/architectural lighting only; no additional workspace screen. |
| 12 | `RefImg/EOz-b4sjQTrf6NkoDcBPSL7XTeeaCfkDvffQo8_6JuHD9_YanUv-hnr7h1N8YmpOBCFwk8fMXPOhgcCBNmx-B10d2i3MlCyJWo7OzAB_fPToabWivoPkrGvt2FqWg_fdPsGMNo1nXjof5AME9aEgytIs9P5lquumuh__Jl3O41JCi6eqYl0USFLzHALnvFvz.jpeg` | 2048×1536 | Warm orange enterprise dashboard with metrics and side panels | OwnerOverview in FolioVaultRoot.kt; only hierarchy, no sample business/task data. |
| 13 | `RefImg/0EfX8LtTdlUA1XaI-SD1HqrcOdE_X0Iz05-lBl9u1aOznYE-RFmWBiOMYbcBRc4uJZyV98_67wWx5FoR2CAP12pp1pgShJxW4CerC2gj1RnCikOc5y_SJj6IDDIuDgy4LsnAMDjqju_Mp-WjaGzkdasCQ6N7nmCTISRS5QWkw8Z_o3bwsoxBp-sBgBT9Hj1w.jpeg` | 2400×1492 | Dark-translucent task, analytics and team workspace | Owner Overview, Activity, Messages grouping only; no fake team-call/task features. |
| 14 | `RefImg/Dn1DqzJOjCe2C_WHCx__kJDW6NkGmlEnEsKpMhKBHedPKH6tSbR9HngiLRZtm8qMrU26gLr4EnrdMnbWbnWwdEjwP5L_QKL-cl13EYvSBkWFQA0VOmnr1n9-XwK8XNAFV-sRS82Y5MW2ht6pQvpTh7aiOMJeuCIdwLqpemcc4Jkt97NoumB83xRc3UDZErjG.jpeg` | 1000×600 | Mint/white document list with filters and metadata table | Owner Documents and Recipient Library; real API records and bounded actions. |
| 15 | `RefImg/LxdweyJFkKgH3-xqDFSJCLwbrAhVLFWFy_QrJ8WUXvyCC7Csj5CP76g95zMbFMi6vt5f01xCWStZ456WhJpOnjr5iu0JaSaj-sfNkgVFotot6B8Ue5AaPP3Ake921j70sMZLeJWeY7nJr-KUu0sbj3cenb7xbtTRgmR4Ql3j9Bb1W9oSLtPM1mo82Wx5WPr5.jpeg` | 800×453 | PDF viewer with reading-mode side menu | FolioProtectedReader controls only; supported features are zoom, Lamp/bedtime and break mode, not app-wide Night/Parchment. |
| 16 | `RefImg/bxVdi4_V5OMJe9uKArbvhf1vvZh1xbHkJR0_CyDrEJ8AqUyblTUAFgVkZiVITCPR-GO_jzW_i4OVrX4CTGP3k02cWAfKi3GnEsJ5Y5_yt0mXL1ek6FYClXb88LKhaById51qs3tVFdZKSB6zRMtxWC2NDG9nkBf9bbLhDUqJ4q4fam7PJ4MVxDdijbPYIjOd.jpeg` | 1600×1200 | Neumorphic mobile profile and share sheet | OwnerProfileScreen; local-only identity and actions; no social metrics or sharing integrations. |
| 17 | `RefImg/A_8BEvYgPYEEf4SWryRe-XztcQTAQ3pDH-1JwNiBj9cOcKm-giPYySp4uj0XKFL4vZt9nT-zxc5T71pIewsUFiWOU9mwIrNTGAOi3-Y8yybhWFiCTfAoDdScUgGN19W_i-p-A0PzEqtDs3FCTQsVT7s6N3SQ2oNWyleWx0L43sMTO74wuhPg3M5v5BIt-yOB.jpeg` | 1806×1364 | Alpine scene with tall translucent vertical navigation | Welcome and workspace navigation; adaptive navigation surfaces over a separate background. |
| 18 | `RefImg/khFxpQwakAf4C3Tg_SJXJVFaC8kZQVIrfnDPMjp06ErcCotUYQxLI3swy3RJUyD0irQPewhMCTG_DHIMqkKjYCHXT35EHf-Ase_gOBV0cCh94GpomvdihjQ8io28keULvvzZn_3B71vPNnMbDj_YGqS_jw2kvw1FqjVU3Z7qJhhXZq1-gyKZEe6kwIYpYtKL.jpeg` | 740×813 | Nature-backed expanded workspace collage | Tablet/expanded layouts; borrow grouping, don't add travel/media features. |
| 19 | `RefImg/b2l3UrB3_KQg2vuVa3o66RRIN36epDgsugWdMMhEKpXpsc2NTSzC-oF8vhQht81HK-2L4Suh5Yv4Je-T6XR9d02DIhqU_YOBJfN2x8Y2uBhAIfRSmWKCcYH7TJa_B5JNDphN8e7M5FExpo-t_SXS9uomV_PiwCXjHFZoc9zpUk595KxI6XovL6-_MQ-Nk5lW.jpeg` | 3200×2400 | Terraced green landscape with compact translucent navigation/menu panel | FAV-like scene/gradient plus workspace navigation; not an authentication form. |
| 20 | `RefImg/bLLwx6NKFOGOtB6O-igsaNgxzccIfXiQIbr5q12HC2Gva4yMcnL4SOaPDqesl-cJWn21-y8Ygpzf5rHgdQeBGUQipcny4DuLI-s5CAVuAD8JEEjApU1RgSklEg2w0nzG-3urAp5kAAiNFfQ_dUNnGYYXAQFxiNLFFEgPu_MvGTlDa42XWRTB_fi83EWDkp87.jpeg` | 1920×1920 | Frosted login form over misty evergreen forest | Owner sign-in and Recipient activation auth atmosphere; one role at a time. |
| 21 | `RefImg/fmQrFKxeia8dhpIjUn0F-n5yf98z6qUuir1vex88TxgucC97buUpkD0dLgMvoxBSZ9BaQsgY2tXN0E2XKZjfh4Sj0MUo9iIwTztwnrhHbNhgMgZevCpJzDRCI2FKHJJIY768AGIi8oCwk-AJbnzELozZwDHv2pvN3mV09aKAEN63kHUwwqhvQ38IHO_ZnkMG.jpeg` | 1600×1200 | Zermatt/alpine landscape with centered translucent identity card | Welcome/identity-reveal composition only; no travel/location feature. |
| 22 | `RefImg/mQ5nk17pw7L0PdjIVjviMAvkL5V8Zc0LzZH9Zoc3Se0L_wCOXzL0ZqYhKCk9NfAhKp1a2EuwAFl8LW-cv_sU9OWodoZscO3mM6IJ6xEr-aRRVsrHp8xLBXLZfcBJQN54pMcMJMCqB-7eTtLgYmfUpAeDShkkAVFYYGC6ptaotwEet2a4fVv9P0IimnopKqZt.jpeg` | 1160×1399 | Meadow/grass background with calendar date grid | Owner Activity/renewal date grouping only; no new calendar backend feature. |
| 23 | `RefImg/hdY6rtxC5A7UcwcZgLN2C3_KjYzJX6QRASh4Uo5UHNG07SGQS3eAW7zbsME_6xnDK6EYwmGKdw4Luhz8Lb_cbT6a0uzKDfHhXx87ICqRnf0GGz3NTM21fNbSyiqAft4LrWKSa03gzADJZ5FHmOc85oDFhSU_ffW4eAFA4dv3vROdbDNgmMesVKsyNFBDE7pa.jpeg` | 1200×675 | Compact login form over misty mountain/evergreen forest | Owner sign-in and Recipient activation alternative auth composition. |
| 24 | `RefImg/2f0nYV-BlgBWAbDNOWmKKesa0BfgDHYjlDYCPidC4tejyec7ft6AlCUreXCGe98elVb0NaauED07WBH1YtSf6z_SXndAg5r7QAgi63s8-XilIh3TXIAvMjUuVR3_I6yglF3AdbE348T1oYnpE2cM5M_BJcK4COotTIa805dxt4I0jQMOJVsNBHBf-JvPDEnt.jpeg` | 4031×2867 | Warm cabin/interior with a floating editorial/action panel | Welcome/workspace composition; no booking/home-rental feature. |
| 25 | `RefImg/WVVFZ4ctS-2JbOx1UqsjhX4P1rsLujciV22IN2wS_6e7bRgYdL0jYVPi8AGWGfVnTf8ppXxAKRhGVJKwvZSRQK7ETTaOkTBE36NPsxsGVddCTYYUYdtlEkqk7P71Uy-W6QGe8l0FyxoJC745iz95xBfGFyTOXInMM6zdrzDF0_pq7E6WQmhY-h8A03Job5UZ.jpeg` | 3200×2400 | Green foliage macro behind floating round system controls | FolioVault Reader/compact quick-control grouping only; Reader canvas stays matte. |
| 26 | `RefImg/iFVX4MDg-VOIdkoRzR0Tskils7NzI8y5vnkrnotpFV7jde3B7kUphUuC8clp-oQ64yh06Pi0q00IlHXjyActOpMiKAanROPAhCktpXfA4HbA-yR62iTJ5d9xjI9FwaXotrE9zmzay-B0WijrgaWo6hgCMvwLuxB-hjELR4oT0cMgy-1YiUaQ_8FGucswa_g6.jpeg` | 602×358 | Mountain valley with a broad floating compact control panel | Adaptive/compact contextual control grouping; actions remain FolioVault-specific. |
| 27 | `RefImg/zn0MfkEGgeVf3DJciOuspn09DFMCRzBUwr0BNB4fEUA_T5QDwKqzfOqmde4iBInZbE4nfaHnT2uqkmj_Mt_nOFGEBqUZlbslhCzPEe7PvnINzJBWT2nnZvlj1udV7IAiHEVF4lBll__gbwQedQBD2qg8n7M232KlN4XdHHj8DutFmXfmWtQzOVu-YvWReSi2.jpeg` | 3227×2421 | Nordic mountain editorial website with hero and content panels | Document/detail information hierarchy and expanded reading layout only; no travel features. |
| 28 | `RefImg/v4sbWQaFIf8wBbNF6uqKHJg8tsUkG5CY35wqRx4E7KGpXd9EdD7U3_16vqGSIWEt2FtIJS84CxpRkM-cTfoOjZ3HcstbvZLjgoXj-WUDhsAnMnNhP6jWd9jXcEoUD_Kb7TGM9JwoMbLAb-K4NMPpZu3tkD0xhM0hO569S7V31TuxtPRx3t-OyDaZjIBTjsQk.jpeg` | 1744×1121 | Forest background with comment/issue-log cards | Owner/Recipient Messages and Activity grouping; actual server states only. |
| 29 | `RefImg/GjGl1pWUvMPJLvx9HU1TE673dST9ktO5J7nCYOVyDCfNcmbdEvZdNHpNcARTDTV2RJGu29cTW_5WpYjIKhoBKDmYlg5tIRhM5IAE5mQXKvmr0Nxq3OI-QVm0FwLYCqNjMr_8Ecwidtl8AMtUXX5ToqqkODxl9FQDdoe7kjPZYl39SNKPheSH4MbWdSGYQw8H.jpeg` | 752×571 | Misty forest background and compact audio-player controls | Only compact status/progress-control arrangement; no FolioVault music feature. |

**Separate board mapping:** the user's explicit IDs 16 and 21 for both forest-auth routes belong to the separately approved Light-Mode board. They are not `RefImg/bxVdi4_...jpeg` or `RefImg/fmQr...jpeg` in this ZIP manifest. For the ZIP itself, use entries 20 and 23 as the forest login visuals. The current Owner Sign-in and Recipient Activation continue to use the separately approved forest authentication direction.

**Asset rule:** no reference JPEG is copied into Android resources by this mapping. All production photos require independent provenance/licence checks; secure Reader remains photo-free.
---

## 13. 12 December 2026 — Owner Overview inventory reference mapping

Owner Overview now includes the full server-backed Folder Inventory between storage footprint and recent documents. This is the implementation target for the dashboard/document-management visual hierarchy from ZIP #12/#13 and the compact folder/PDF listing from ZIP #14. It is API-driven from `OwnerFolderDto.documents`; each returned child displays assigned Recipient and active-device count, while active device labels are read only from matching Owner document records. The Owner Library remains the full management surface. The dashboard inventory itself is read-only and its Manage action routes to Owner Library.

Source: `FolioVaultRoot.kt` blob `8e182b4ae597fff18274c4d0f1f37f84489d2399`; exact composable range `1044-1134`. Not screenshot/device accepted; reference images remain design guides only.

## 13 December 2026 — ZIP #07 crystalline shield and FAV route-source lifecycle

- Inspected the original archive member `RefImg/CQx72xctq_cGqPGwSnB5dR8-bl_8s9bzgpdD2Y0BXDciCexDF8XnkCsEc0JZhW-KFyhj-h19lrW3vb3jZlz-LUVPudA44cXHKBosKMGLz3h_nG_TufV__01cGS23WeAv_HN5H58e8Kq__iM6nR54J5vWCbr6HQM_Z92WySau67sT-tYltkgl9GSjztBWhM20.jpeg` directly. It shows a tall faceted glass/silver shield, nested inner lock plate, central keyhole, and fine symmetric circuit lines.
- `FolioDigitalVault3D.kt` now constructs a procedural outer and inner faceted shield frame around the Blue System Core, with a restrained inset keyhole and symmetric etched traces. The source component is decorative; it does not grant access, alter server authorization or expose another credential field.
- The ZIP #07 mapping row is now **Present in procedural source**. Rendered geometry, overlap with the door/iris/core, material fidelity, animation timing and GPU/draw-call cost remain unaccepted until actual screenshots and representative-device profiling.
- `FolioNaturalPhotoBackground` now clears its current bitmap immediately at the start of a new URL-keyed load before fetching the next static scene. This prevents a previous route's photo from remaining behind a new route's Liquid Glass source while the new URL is loading. The bitmap remains RAM-only and is recycled on disposal; the protected Reader still does not compose this photo layer.
- ZIP #09 `RefImg/fav.jpeg` remains a **design reference screenshot**, not a raw production photograph. FAV's nature-photo and localized route-gradient are separate source layers; the actual photo selection/crop, gradient field, contrast and license/provenance remain subject to rendered calibration and asset-rights confirmation.
- Source commits: Vault shield `1b0320ae247b58c04f490ffa2ec0b4142d9e5985`; mapping row `1b8869a39a05a479947bedf707050ff9973c1c23`; stale-photo clearing `b80a0446604e0acdf0a4f6d27db68a9c3aee478f`.
