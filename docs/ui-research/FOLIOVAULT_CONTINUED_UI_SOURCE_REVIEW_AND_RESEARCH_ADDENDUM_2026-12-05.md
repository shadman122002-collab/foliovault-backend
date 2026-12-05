# FolioVault — Continued UI Source Review and Research Addendum

**Date:** 5 December 2026  
**Repository:** `shadman122001/foliovault-backend`  
**Branch:** `main`  
**Purpose:** Record official cross-platform guidance, source-level corrections, current verification boundaries and remaining UI work from the resumed implementation pass.

## 1. Evidence and verification rules

Keep four things separate: (1) requirements explicitly visible in the user-supplied project files, (2) official platform guidance, (3) FolioVault engineering decisions, and (4) claims that remain unverified.

The uploaded master source `Pasted text(2).txt` contains 531 lines and ends with the literal `Context window full` notice. Its available portion contains the zero-reuse policy, research matrix, Light Glass × Natural Atmosphere direction, adaptive-layout and motion requirements, and part of the design-system specification. It is incomplete. Do not invent missing Lamp timing, dimensions, interaction details, persistence rules or later screen requirements and label them as user-source requirements.

GitHub read-back is source confirmation only. The changes below have not been compiled or rendered. No Gradle sync, dependency resolution, build, lint, unit/UI/Android test, CI, APK, deployment, emulator screenshot, TalkBack run, GPU profiling or physical-device acceptance has been performed.

## 2. Official cross-platform research update

### Apple — Liquid Glass and standard materials

Apple describes Liquid Glass as a distinct functional layer for controls and navigation, such as tab bars and sidebars. It explicitly advises against using Liquid Glass in the content layer; standard materials should define content/background structure. Clear Liquid Glass is appropriate over visually rich backgrounds, and a dimming layer should be considered when the background is bright. Apple also says to use custom Liquid Glass effects sparingly and account for accessibility settings that reduce transparency or motion.

**FolioVault decision:** use translucent/opalescent treatment selectively for important navigation and bounded interactive surfaces. Keep document text, forms, lists, metadata, chat bodies and protected PDF pages on stable opaque or lightly tinted surfaces. The current G1 glass panels are translucent fills/edges/shadows, not genuine backdrop blur or physical refraction.

Official sources:
- https://developer.apple.com/design/human-interface-guidelines/materials
- https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass

### Microsoft Fluent 2 — material roles and accessibility

Fluent 2 distinguishes Solid, Acrylic, Mica and Smoke. Solid is opaque; Acrylic is semi-transparent/frosted and intended for transient light-dismiss surfaces such as menus and popovers; Mica is an opaque tinted base; Smoke dims the interface beneath a blocking interaction. Fluent's accessibility guidance calls for WCAG AA text contrast, focus management, logical focus order and responsive reflow.

**FolioVault decision:** translate the semantic roles, not the Windows visual identity. Keep durable content on stable surfaces, reserve frosted treatments for bounded/transient interactive layers, and dim behind blocking confirmation dialogs. Do not convert every content card into translucent glass.

Official sources:
- https://fluent2.microsoft.design/material
- https://fluent2.microsoft.design/accessibility

### Android — window size classes and foldables

Android window size classes are based on the available app window, not the physical device category. Width and height are classified separately. Current documented width breakpoints are compact below 600 dp, medium 600–840 dp, expanded 840–1200 dp, large 1200–1600 dp and extra-large at 1600 dp or above. Height also matters: compact height is below 480 dp; a medium-width, compact-height window is often unsuitable for two-pane layouts. Size classes can change during rotation, multi-window use and folding/unfolding.

Foldable guidance distinguishes flat and half-opened states, book posture (vertical fold) and tabletop posture (horizontal fold). A folding feature has bounds and an occlusion type; on dual-screen devices the hinge can fully occlude content.

**FolioVault decision/current implementation:** workspace navigation uses compact, medium and expanded width bands; split panes are additionally gated on content width and at least 520 dp height. This 520 dp minimum is an app-specific safety margin, not an Android platform breakpoint. `FolioFoldInfo.kt` currently observes a separating feature's orientation/state/width/height and the UI inserts gutter spacing. It does not yet use the hinge's absolute start/end coordinates or occlusion type to align every pane. Therefore hinge-aware spacing is an initial adaptation, not proof of full book/tabletop acceptance. The actual physical fold geometry still requires refinement and device testing.

Official sources:
- https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
- https://developer.android.com/develop/adaptive-apps/guides/foldables/learn-about-foldables
- https://developer.android.com/jetpack/androidx/releases/window
- https://developer.android.com/reference/androidx/window/layout/FoldingFeature

### GNOME and KDE — constrained-first adaptation and progressive disclosure

GNOME recommends preserving the same functionality from narrow to large windows, starting from the most constrained environment, and avoiding excessive small panes. KDE's “Simple by default” guidance recommends an actionable first-run experience, explanatory empty states for specialised features, sensible defaults and avoiding button overload.

**FolioVault decision:** phone is the constrained baseline; larger windows add list/detail or inbox/thread relationships only when width and height allow. Empty states explain the next valid action. Security/destructive operations remain explicit and distinguish local removal from server-side revocation.

Official sources:
- https://developer.gnome.org/hig/guidelines/adaptive.html
- https://develop.kde.org/hig/simple_by_default/

### Compose motion and semantics

Compose documents spring animations as physics-based and interruptible, with tween and keyframes for duration-specific sequences and snap for immediate state changes. Compose semantics expose role, label, state description and actions to accessibility services.

**FolioVault decision:** the welcome camera approach and staged mechanical unlock/door swing are deliberate, finite state transitions; reduced-animation settings snap to the endpoint. Controls announce meaningful state rather than every animation frame. Runtime motion, focus and TalkBack checks remain pending.

Official sources:
- https://developer.android.com/develop/ui/compose/animation/quick-guide
- https://developer.android.com/develop/ui/compose/accessibility/semantics

### Contrast and touch targets

WCAG 2.2 Success Criterion 1.4.3 requires at least 4.5:1 for normal text and 3:1 for large text. The threshold is exact; do not round a failing result up. Android recommends a 48 × 48 dp minimum focusable/touch target for touch controls.

**Source-color calculation (not screenshot proof):** using the current RGB hex tokens and opaque background pairs, relative-luminance calculations give:

| Text / foreground | Background | Calculated ratio |
|---|---|---:|
| Ink `#182A3C` | Content white `#FCFCFA` | 14.24:1 |
| Muted `#53677A` | Content white `#FCFCFA` | 5.70:1 |
| Muted `#53677A` | Pearl `#F8F7F3` | 5.46:1 |
| Deep cobalt `#17458F` | Ice `#DDEBF4` | 7.56:1 |
| Success `#286847` | Content white `#FCFCFA` | 6.47:1 |
| Warning `#875A14` | Content white `#FCFCFA` | 5.84:1 |
| Danger `#9A3434` | Content white `#FCFCFA` | 7.01:1 |
| Primary cobalt `#245BB5` | Content white `#FCFCFA` | 6.31:1 |

These ratios apply only to the named opaque source-color pairs. They do not prove contrast over the translucent glass panels, the photographic atmosphere, image scrims, anti-aliased glyphs or actual device output. Those cases still require final rendered-pixel measurement and visual acceptance.

Official sources:
- https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html
- https://developer.android.com/guide/topics/ui/accessibility/apps

## 3. Source-level corrections made in this resumed pass

### PDF upload lifecycle

- Added an explicit local `preparing` state while the selected PDF is being read.
- Disabled duplicate submission, metadata editing and modal dismissal while reading or while a request is pending.
- Kept the 20 MiB stream bound even when provider metadata does not report a file size.
- The temporary bounded read buffer is zeroed after copying the exact read bytes.
- `CancellationException` is now imported and rethrown rather than swallowed by the generic exception handler.
- A second pending-byte reference is zeroed in `finally` unless ownership has transferred to `OwnerViewModel`; the ViewModel continues to zero the upload buffer in its own `finally` block.
- On read failure, the user must reselect the PDF; title, recipient label and note remain available. On server failure, the form does not pretend the upload succeeded.

Relevant source: `app/src/main/java/com/example/ui/v2/FolioVaultAppRoot.kt`, `app/src/main/java/com/example/ui/viewmodel/OwnerViewModel.kt`.

### Recipient Library filtered selection

- The compact/phone Recipient Library branch now uses `selectedInFilter` consistently for the selected grant, inline details and selected Read/Renew/Unlink actions.
- A selected item that disappears from the active search results no longer remains the hidden detail/action target on compact layouts.

Relevant source: `app/src/main/java/com/example/ui/v2/FolioVaultAppRoot.kt`.

### Reader privacy controls and credential interactions

- The Reader Lamp and zoom controls are disabled while the privacy veil is active, as well as during the close transition.
- Owner credential-rotation inputs now use the password keyboard and become non-editable while the request is active; show/hide controls are also disabled during the request.
- Recipient first-activation server URL and one-time-code fields become non-editable while activation is in progress.
- The Owner sign-in disposal handler only clears the ViewModel's sensitive-input flag; it no longer references credential-rotation variables outside their scope.

Relevant source: `app/src/main/java/com/example/ui/v2/FolioVaultAppRoot.kt`, `app/src/main/java/com/example/MainActivity.kt`.

## 4. Current verified source state

The active presentation path remains `MainActivity.kt` → `FolioVaultV2Theme` → `FolioVaultAppRoot` under `app/src/main/java/com/example/ui/v2/`. The old UI deletion is historical and must not be repeated or reversed.

The 3D welcome/reveal uses SceneView 4.79.0 / Filament with procedural PBR scene nodes, a mechanically staged radial lock, retracting pins and a hinge-mounted door. The door animation is triggered only by the real Owner session + successful document-list hydration or by a first successful Recipient activation cue; selecting a role does not itself authorize anything. The current 3D engine, materials, camera and node APIs were inspected against the exact 4.79.0 upstream source. This is source/API review only, not a compile or GPU/runtime check.

Owner and Recipient chat remain connected to the existing API/ViewModel contracts. Inbox rows show actual unread counts, latest approved preview, request status and updated timestamp. Chat threads follow new messages only while the user is already at the latest message; drafts are cleared only after the API reports success. No fabricated conversation or presence data is introduced.

Remote folder CRUD and server-synchronized Owner profile images remain unsupported by the inspected API. Owner portrait selection/crop/storage is local-only. Recipient Profile is deliberately device-centric and uses only the existing local grants/key/token state; no Recipient user account identity is invented.

## 5. Remaining work and explicit limits

1. Refine foldable layout against absolute hinge bounds and occlusion, rather than relying only on a spacer sized by hinge width/height.
2. Finish the remaining Owner/Recipient screen-state and edge-case review, including loading/error/empty states and navigation during compact-height/fold changes.
3. Complete the visual component/system audit for dialog, popover, focus, selected, disabled, busy and destructive states.
4. Verify large text, screen-reader order, touch targets, contrast over image-backed surfaces and actual light/translucent settings on rendered devices.
5. Perform the user-approved section-wise build/test sequence only after all UI sections are complete; then fix failures, run full CI and final APK/physical acceptance.

Do not add dummy folder data or label local-only behavior as server functionality. Do not declare the design complete from source inspection. No build/test/CI/APK/emulator/physical verification has been performed in this pass.

## 6. Source references

- Apple Materials: https://developer.apple.com/design/human-interface-guidelines/materials
- Apple Adopting Liquid Glass: https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass
- Fluent 2 Material: https://fluent2.microsoft.design/material
- Fluent 2 Accessibility: https://fluent2.microsoft.design/accessibility
- Android Window Size Classes: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
- Android Foldables: https://developer.android.com/develop/adaptive-apps/guides/foldables/learn-about-foldables
- GNOME Adaptive HIG: https://developer.gnome.org/hig/guidelines/adaptive.html
- KDE Simple by Default: https://develop.kde.org/hig/simple_by_default/
- Compose Animation: https://developer.android.com/develop/ui/compose/animation/quick-guide
- Compose Semantics: https://developer.android.com/develop/ui/compose/accessibility/semantics
- Android Touch Accessibility: https://developer.android.com/guide/topics/ui/accessibility/apps
- WCAG 2.2 Contrast Minimum: https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html