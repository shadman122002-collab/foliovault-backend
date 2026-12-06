# FolioVault Research Addendum — Foldables, Materials, Accessibility and Dependency Currency

**Research date:** 5 December 2026  
**Scope:** Additional primary-source research for the zero-based Light Glass UI rebuild.  
**Repository:** `shadman122001/foliovault-backend`, branch `main`  
**Related source documents:** `FolioVault_Engineering_and_UI_First_Project_Charter.txt`, `Pasted text(2).txt`, `VAULT_VISUAL_DIRECTION.md`, `NATURAL_PHOTO_ASSET_MANIFEST.md`, `FOLIOVAULT_LIGHT_GLASS_UI_RESEARCH.md`, and `FOLIOVAULT_UI_REBUILD_EXECUTION_PLAN.md`.

## 1. Evidence handling

This addendum keeps four categories separate:

1. **Project requirement:** explicitly present in FolioVault source materials or the project charter.
2. **Official platform guidance:** documented by the platform or project maintaining the guidance.
3. **FolioVault design decision:** a deliberate cross-platform adaptation, not a claim that FolioVault is an Apple, Windows, GNOME, KDE, or COSMIC application.
4. **Unverified / pending:** a point that needs source clarification, implementation, or later runtime verification.

The uploaded `Pasted text(2).txt` ends at 530 lines with the literal `Context window full` notice. Its available content includes the zero-reuse policy, research matrix, Light Glass × Natural Atmosphere direction, adaptive-layout and motion requirements, and the beginning of the design-system specification. It does not contain the remainder of that specification. Requirements after the truncation point must not be invented or described as source-confirmed.

## 2. Cross-platform material research

### Apple — Liquid Glass and standard materials

Apple describes Liquid Glass as a distinct functional layer for controls and navigation, including tab bars and sidebars. It specifically warns against placing Liquid Glass in the content layer; standard materials are preferred for content and app backgrounds. It also recommends sparing use so that materials do not distract from content.

**FolioVault decision:** use the opalescent treatment as a restrained navigation/control and selected-surface language. Keep document text, lists, form fields, message bodies, metadata and protected PDF pages on stable, opaque or lightly tinted surfaces. Do not put frosted translucency over dense document content.  
Official reference: https://developer.apple.com/design/human-interface-guidelines/materials

### Microsoft Fluent 2 — Mica, Acrylic, Solid and Smoke

Fluent distinguishes solid, Acrylic, Mica and Smoke materials. Acrylic is a semi-transparent frosted surface intended for transient, light-dismiss surfaces such as menus and popovers. Mica is an opaque, subtly tinted material associated with a durable window/base layer. Smoke dims the interface beneath a blocking surface.

**FolioVault decision:** translate the *roles*, not the literal Windows appearance. Use a stable tinted base for durable content, translucent glass only for bounded and important interactive layers, and a clear dimming veil for blocking confirmation flows. A popover should not become a permanent translucent content card.  
Official reference: https://fluent2.microsoft.design/material

### GNOME — constrained-first adaptive structure

GNOME's guidance recommends beginning with the most constrained environment, scaling the same functionality to wider windows, using progressive disclosure, keeping panes from multiplying unnecessarily, using list patterns that scale, and keeping container widths appropriate. It also recommends using breakpoints for meaningful structure changes.

**FolioVault decision:** compact phone remains the baseline. A tablet layout should add a useful list/detail relationship, not several simultaneous narrow panels. Navigation, content width and detail presentation should adapt from available window space rather than the physical device label.  
Official references: https://developer.gnome.org/hig/ and https://developer.gnome.org/hig/guidelines/adaptive.html

### KDE — clear language and recognizable conventions

KDE's HIG emphasizes purposeful design trade-offs, familiar conventions, accessibility, layout, text and labels. Its writing guidance recommends concise, actionable wording, front-loading the important information, and using plain language.

**FolioVault decision:** retain the neutral, precise product language used in authorization, access, revocation and document states. Avoid decorative copy that obscures security consequences. Destructive local removal and server-side revocation must remain clearly differentiated.  
Official references: https://develop.kde.org/hig/ and https://develop.kde.org/hig/text_and_labels/

### COSMIC / System76 — configurable workspace composition

System76 presents COSMIC as a modular desktop environment with configurable panels, applets, tiling, launcher, app library, shortcuts, workspaces and theming. It also highlights readability as a constraint on theming.

**FolioVault decision:** the transferable idea is modular, rearrangeable workspace composition and a clear separation between navigation and the active task. FolioVault should not reproduce COSMIC's visual identity or desktop shell.  
Official reference: https://system76.com/cosmic

## 3. Android adaptive layout and foldable research

Android defines window size classes using the app's available window dimensions, not the device category. The published width ranges are compact below 600 dp, medium from 600 dp to below 840 dp, expanded from 840 dp to below 1200 dp, large from 1200 dp to below 1600 dp, and extra-large from 1600 dp. Height classes matter too: a window can be medium width but compact height, such as a phone or open foldable in landscape. Android says two-pane layouts are often not practical in compact-height windows.

**FolioVault decision currently implemented:**

- compact navigation under 600 dp;
- a narrow navigation rail at medium widths;
- a full sidebar at expanded widths;
- content split panes gated by available content width and a minimum height, instead of by device name;
- a single-pane fallback on compact layouts.

The current content-pane threshold is an app-specific 640 dp after the navigation region is accounted for. This is not an Android platform breakpoint and still requires visual/device review. Height gating is necessary; it must not be removed merely because an unfolded screen is wide.

Official reference: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes

### Separating hinges and tabletop posture

AndroidX WindowManager exposes `WindowInfoTracker` and `FoldingFeature`, including orientation, bounds, state, occlusion and whether the feature separates the logical display area. The repository now uses stable `androidx.window:window:1.5.1`, observes `windowLayoutInfo(Activity)`, and reads a separating fold feature. The UI uses a vertical hinge as a pane gutter and a horizontal hinge as a tabletop separation. Devices without a separating feature retain the width/height adaptive fallback.

**Important implementation limitation:** observing a hinge and inserting a spacing gap is a first integration. It is not yet proof that every screen, dialog, popup, drag target, keyboard state and PDF interaction is correctly positioned around every hinge geometry. Physical foldable acceptance remains pending.

Official references:

- https://developer.android.com/jetpack/androidx/releases/window
- https://developer.android.com/reference/androidx/window/layout/WindowInfoTracker
- https://developer.android.com/reference/androidx/window/layout/FoldingFeature

The selected `1.5.1` release is documented as stable. No alpha WindowManager dependency was introduced.

## 4. Glass rendering: implementation honesty

A translucent fill, highlight edge, shadow and layered color are not the same thing as true backdrop blur or physical refraction. Android Compose's `Modifier.blur` blurs the composable's own content; it does not by itself sample and blur arbitrary pixels behind a surface.

**FolioVault decision:** keep the current glass panel documented as a bounded translucent/opal surface, not as a genuine system-level backdrop-blur implementation. If actual backdrop blur/refraction is later required, investigate the correct Android rendering path, supported API levels, clipping, performance, contrast and fallback behavior before claiming or shipping it. Do not blur protected PDF text to achieve a visual effect.

Official reference: https://developer.android.com/develop/ui/compose/graphics/draw/overview

## 5. Accessibility and motion acceptance requirements

### Touch targets

Android's accessibility guidance recommends at least 48 × 48 dp focusable/touch targets for interactive touch controls. Custom icon buttons, compact navigation entries, list actions, close affordances and crop controls must be checked independently; a visually small icon can have a larger semantic hit region.

Official references:

- https://developer.android.com/guide/topics/ui/accessibility/apps
- https://developer.android.com/codelabs/jetpack-compose-accessibility

### Semantics, state and announcements

Compose semantics expose a component's role and meaning to accessibility services. Important custom controls need useful labels, state descriptions and actions. Headings should be marked as headings where appropriate; status changes and non-disruptive feedback can use a polite live region. Pane transitions should announce meaningful pane titles. Icon-only controls need meaningful descriptions unless decorative.

Official reference: https://developer.android.com/develop/ui/compose/accessibility/semantics

### Contrast

WCAG 2.2 SC 1.4.3 specifies at least 4.5:1 contrast for normal text and at least 3:1 for large text, subject to its stated exceptions. These are measurable thresholds, not visual impressions. Opal backgrounds, tinted content surfaces, text-muted colors, disabled states, PDF overlay controls and the photo scrim must be measured after final color values are fixed.

Official reference: https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html

### Reduced motion

Motion must communicate state rather than decorate every transition. When system animations are disabled or the user requests reduced motion, long spring travel, parallax and decorative motion should be skipped or converted to immediate state changes. The code currently checks the system animator setting for portal/reader motion; this requires device-level verification and a screen-by-screen motion audit.

Official reference: https://developer.android.com/develop/ui/compose/animation

## 6. Compose dependency currency — upgrade gate, not an automatic edit

The repository's current version catalog was read on 5 December 2026:

| Component | Current repository value |
|---|---:|
| Android Gradle Plugin | `9.1.1` |
| Kotlin | `2.4.21` |
| Compose BOM | `2024.09.00` |
| AndroidX WindowManager | `1.5.1` |
| Coil Compose | `2.7.0` |

The official Android release pages, checked on 5 December 2026, list Compose UI/Foundation/Runtime/Animation stable `1.13.1` and Material 3 stable `1.5.0` (updates dated 2 December 2026). The Compose BOM documentation currently presents `2026.11.01` as the stable BOM example. Kotlin 2.0 and later use the Compose Compiler Gradle plugin alongside the Kotlin compiler; the old pre-2.0 compatibility-map model is not the right way to choose a compiler version for modern Kotlin.

**Finding:** `2024.09.00` is substantially behind the currently published Compose line. This is a repository maintenance issue and a dependency compatibility risk; it is not a reason to blindly update the BOM in the middle of a UI rebuild.

**Required migration gate after UI source stabilizes:**

1. Check AGP, Gradle wrapper, JDK, Kotlin plugin and Compose compiler plugin compatibility as one matrix.
2. Review BOM mapping for the exact stable BOM selected; do not infer Material 3's version from the general Compose version.
3. Review Activity Compose, Lifecycle Compose, Navigation Compose, WindowManager and Coil compatibility independently; BOM does not version every library.
4. Prefer stable releases. Do not pull alpha-only components into the release path without explicit product need.
5. Only after the complete UI redesign is in place, run the approved section-wise compile/test sequence and resolve migration failures.

Official references:

- Compose stable release table: https://developer.android.com/jetpack/androidx/releases/compose
- Stable AndroidX release channel: https://developer.android.com/jetpack/androidx/versions/stable-channel
- Compose BOM and compiler setup: https://developer.android.com/develop/ui/compose/bom
- Compose Compiler Gradle plugin: https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler

## 7. Natural photography and source assets

The existing FolioVault natural-photo asset manifest identifies the Banff lake/mountain image and a misty forest image. These are currently referenced in the new root as static Unsplash image URLs via Coil, with a high-opacity neutral gradient veil to keep controls and text legible. The reader hides the photo layer so a document page is not placed over photographic texture.

The Unsplash license permits broad image use under its terms and does not generally require attribution, while attribution is encouraged. Unsplash API consumers have additional attribution/link requirements; the current implementation uses static image URLs rather than claiming to use the Unsplash API. The repo's manifest should continue to record photographer, source page and license details. Privacy and resilience trade-offs remain: the first load requires network access, an image request reveals ordinary request metadata to the image host, and there is no offline bundled fallback yet.

Official references:

- https://unsplash.com/license
- https://help.unsplash.com/en/articles/2612337-do-i-have-to-give-credit-to-a-contributor-when-i-use-an-image
- https://help.unsplash.com/en/articles/2511315-guideline-attribution

## 8. API and feature-scope reconciliation

A source-level check of Android models, Retrofit API and Owner/Recipient ViewModels confirms real chat functionality: chat inbox/timeline, starting/creating chat requests, accept/decline decisions, message sending, moderation status and presence. Therefore, chat belongs in the rebuilt UI; the previous research plan's claim that it was unsupported is superseded by the current repository contract.

Remote folder CRUD was not established by the current Android API contract or backend routes inspected for this pass. The rebuild must not invent remote folder contents, pretend a local grouping is server-backed, or imply a folder permission model. Folder UI is deferred until a real API contract exists.

Recipient access is represented through device-bound document grants. The Owner can inspect device metadata and revoke a device. Removing a local binding on a Recipient device is not equivalent to server-side revocation; copy must preserve that distinction.

## 9. Current engineering decisions

- Keep all rejected legacy UI code out of the new UI. Existing ViewModels, data models, security components and APIs may be read to preserve behavior, but not treated as visual templates.
- Maintain distinct material roles: atmospheric background, bounded opal interactive surfaces, transient overlays, opaque content panels, and matte PDF pages.
- Keep Owner authorization and Recipient activation tied to real server state and existing ViewModels.
- Keep the server as the authority for protected page rendering and document access; do not move raw PDF bytes or authorization keys into the UI layer.
- Keep `FLAG_SECURE` behavior attached to actual protected/sensitive state, not a user preference.
- Use device/available-window geometry for adaptation and `FoldingFeature` for separating hinge awareness.
- Keep photo layers out of protected reading content.
- Do not represent unimplemented folders or other unsupported endpoints as working features.

## 10. References index

All links below point to official platform documentation or the referenced source/license pages:

1. Apple Human Interface Guidelines — Materials: https://developer.apple.com/design/human-interface-guidelines/materials
2. Microsoft Fluent 2 — Material: https://fluent2.microsoft.design/material
3. GNOME HIG: https://developer.gnome.org/hig/
4. GNOME Adaptive Guidelines: https://developer.gnome.org/hig/guidelines/adaptive.html
5. KDE HIG: https://develop.kde.org/hig/
6. KDE Text and Labels: https://develop.kde.org/hig/text_and_labels/
7. System76 COSMIC: https://system76.com/cosmic
8. Android Window Size Classes: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
9. AndroidX WindowManager releases: https://developer.android.com/jetpack/androidx/releases/window
10. AndroidX FoldingFeature: https://developer.android.com/reference/androidx/window/layout/FoldingFeature
11. AndroidX WindowInfoTracker: https://developer.android.com/reference/androidx/window/layout/WindowInfoTracker
12. Compose graphics: https://developer.android.com/develop/ui/compose/graphics/draw/overview
13. Android touch accessibility: https://developer.android.com/guide/topics/ui/accessibility/apps
14. Compose semantics: https://developer.android.com/develop/ui/compose/accessibility/semantics
15. WCAG 2.2 contrast: https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html
16. Compose animation: https://developer.android.com/develop/ui/compose/animation
17. Compose releases: https://developer.android.com/jetpack/androidx/releases/compose
18. Compose BOM: https://developer.android.com/develop/ui/compose/bom
19. Compose compiler setup: https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
20. Unsplash license: https://unsplash.com/license