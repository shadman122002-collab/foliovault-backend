# FolioVault — Cross-OS Design Source Refresh

**Checked:** 7 December 2026  
**Scope:** Light-only Android presentation, materials, workspace hierarchy, adaptive composition and accessibility.  
**Repository:** `shadman122001/foliovault-backend`, `main`.

This is a source-verification addendum to the existing cross-OS matrix. It records platform guidance and the FolioVault interpretation; it is not a screenshot, runtime or visual-acceptance certificate.

## Verified platform guidance

| System | What the official guidance establishes | FolioVault design decision |
|---|---|---|
| Apple HIG — Materials / Liquid Glass | Liquid Glass is a functional layer for navigation and controls, separated from the content layer. Apple advises using standard materials in content and applying Liquid Glass selectively, not as a treatment over every surface. | Keep G1 glass around selected navigation/functional controls; keep documents, messages, forms and the PDF itself on stable G3/G4 surfaces. The Android implementation is a FolioVault-specific visual treatment, not native Apple Liquid Glass. |
| Windows 11 / Fluent 2 | Fluent separates durable, opaque Mica-like foundation materials from semi-transparent Acrylic for transient flyouts/menus. It advises against applying backdrop material repeatedly across layers. | Use one atmospheric base, bounded G1 navigation, more opaque G2 transient surfaces and durable G3 information areas. Do not claim the Android surface is native Mica or Acrylic. |
| KDE HIG | Layout and navigation guidance uses placement and spacing to communicate workflow/grouping; common desktop sidebars and toolbars should adapt to mobile bottom navigation and narrow windows. | Group related actions, keep mobile actions reachable, and change navigation structure with measured window size rather than shrinking desktop chrome. |
| System76 COSMIC | COSMIC emphasizes modular panels, applets, launch/workspace organization, shortcuts and coherent theming. | Keep shared tokens and screen composition modular; larger windows may expose a sidebar or related-pane composition. Do not copy a desktop shell or introduce mandatory personalization steps. |
| GNOME HIG | GNOME's guidance emphasizes focused views, predictable navigation and accessible typography. Its typography guidance cautions against placing text over graphical/texture backgrounds where contrast becomes unreliable. | Keep each route centered on one task, put dense text on G3, lower or remove scene imagery behind sensitive/dense screens, and reserve G0 photography for atmosphere. |
| Android adaptive apps | Android's current guidance says to adapt to the app window, not a device-name check; fold posture and available space matter. Compact/medium layouts generally present one pane, while expanded windows can support related multi-pane layouts if the content remains usable. | Retain window-measured compact/medium/expanded composition, use real separating hinge bounds/occlusion for book/tabletop posture, and cap the content column on ultra-wide windows. Do not infer tablet from model name. |

## Current source mapping

- `FolioVaultExperienceTheme.kt`: Light Mode only.
- `FolioVaultExperienceTokens.kt`: pearl/porcelain, mist, restrained cobalt and opal accents; semantic spacing, type, radius and motion values.
- `FolioVaultExperienceSurfaces.kt`: G0 atmosphere, bounded G1 functional glass, G2 transient surface, opaque G3 information surface and matte G4 reading canvas. G1/G2 use authored tint, edge and sheen; they do not claim true Android backdrop blur or physically simulated refraction.
- `FolioExperienceAdaptiveScaffold.kt` and `FolioExperienceWindowInfo.kt`: window-based navigation, actual separating-hinge observation, book/tabletop layouts, and a centered maximum content width for expanded windows.
- `FolioExperienceNaturalPhoto.kt`: bounded RAM-only HTTPS photo layer with native gradient fallback; the Reader remains photo-free.
- `FolioProtectedDocumentReaderScreen.kt`: matte page canvas, continuous vertical page flow, and no photo/glass treatment over document pixels.

## Implementation boundary and acceptance

Platform research supplies principles, not a mandate to imitate another operating system. The current Android source uses its own Compose/SceneView implementation. Source mapping does not establish rendering fidelity, memory behavior, accessibility conformance or device acceptance.

Still requiring later UI acceptance after the source work is complete: compact/medium/expanded screenshots, narrow landscape, large text, keyboard-open states, vertical and horizontal fold postures, TalkBack/focus traversal, measured contrast, reduced-motion behavior, lower-end device rendering and physical-device interaction. The user's instruction remains in force: **do not run build, lint, unit/UI/Android tests, CI, emulator or APK work before the full UI source is complete.**

## Official references checked 7 December 2026

1. Apple Human Interface Guidelines — Materials: https://developer.apple.com/design/human-interface-guidelines/materials
2. Microsoft Fluent 2 — Material: https://fluent2.microsoft.design/material
3. Microsoft Learn — Mica material: https://learn.microsoft.com/en-us/windows/apps/design/style/mica
4. Microsoft Learn — Materials used in Windows apps: https://learn.microsoft.com/en-us/windows/apps/design/signature-experiences/materials
5. KDE Human Interface Guidelines — Layout and navigation: https://develop.kde.org/hig/layout_and_nav/
6. KDE Human Interface Guidelines: https://develop.kde.org/hig/
7. System76 — COSMIC: https://system76.com/cosmic
8. GNOME Human Interface Guidelines — Typography: https://developer.gnome.org/hig/guidelines/typography.html
9. GNOME Human Interface Guidelines: https://developer.gnome.org/hig/guidelines.html
10. Android Developers — Get started with adaptive apps: https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps
11. Android Developers — Adaptive do's and don'ts: https://developer.android.com/develop/adaptive-apps/guides/adaptive-dos-and-donts
12. Android Developers — Build adaptive apps with Jetpack Compose: https://developer.android.com/develop/ui/compose/build-adaptive-apps
