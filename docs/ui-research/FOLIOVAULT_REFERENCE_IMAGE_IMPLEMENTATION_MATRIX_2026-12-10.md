# FolioVault reference-image traceability — 2026-12-10

Historical source note: this 10 December table retains the then-current **reference-board ID ordering**, not the member order of `refimg.zip`. Its row labels are not canonical ZIP indexes. The 12 December canonical archive-index map, exact filenames and dimensions are in `FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md` and `FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md`. These are visual references, not production assets.

| Historical reference-board ID (not ZIP order) | Observed visual language | FolioVault application target |
|---|---|---|
| 01 | Premium dashboard with compact metrics and glass panels | Owner Overview metrics and dashboard card hierarchy |
| 02 | Luminous white futuristic corridor | Vault environment lighting, transitions and spacious background architecture |
| 03 | Natural landscape behind a translucent glass workspace | Dashboard hero and natural-glass atmosphere |
| 04 | Mountain scene with harmonized gradient navigation | Floating navigation and scene-matched gradient surfaces |
| 05 | Pearl/silver vault hardware | Vault enclosure, lock trim and metallic details |
| 06 | Document library with clear file hierarchy | Owner Documents and Recipient Library |
| 07 | Premium analytics dashboard | Owner Overview and storage/security metrics |
| 08 | Translucent ambient media controls | Reader control-panel composition only; do not add unrelated music functionality |
| 09 | Futuristic 3D interior/portal | Vault approach environment and spatial transitions |
| 10 | Cinematic vault entrance | Vault welcome and access-opening sequence |
| 11 | Protected document reader controls | Continuous PDF reader, zoom, lamp/bedtime and page controls |
| 12 | Minimal luminous architectural corridor | Background depth and transition environment |
| 13 | Translucent glass widgets | Reusable dashboard cards, status and action widgets |
| 14 | Technical/server corridor aesthetic | Server status and infrastructure diagnostics presentation |
| 15 | Natural scene with glass navigation | Bottom navigation and compact floating controls |
| 16 | Forest-backed glass sign-in | Owner and Recipient authentication surfaces |
| 17 | Soft premium profile panel | Owner profile and identity surfaces |
| 18 | Blue crystalline electronic system core | Blue System Core within the vault visual system |
| 19 — `fav.jpeg` | Natural rainforest remains perceptible through a diffused glass window; subtle green/moss/yellow gradient is harmonized with the photo | **FAV Natural Glass Gradient** for dashboard hero, workspace backdrop and glass panels |
| 20 | Snowy mountain landscape with translucent card | Secondary natural-scene treatment and atmospheric library panels |
| 21 | Forest authentication composition | Owner sign-in and Recipient activation background |
| 22 | Nature-backed translucent quick controls | Reader controls, action menus and compact glass surfaces |
| 23 | macOS-like portal/workspace over natural scenery | Spatial navigation, command surfaces and cross-OS interaction patterns |
| 24 | Natural-scene calendar/activity glass | Activity, renewal timeline and notification surfaces |
| 25 | Milky opalescent rounded vault with subtle pink metallic accents | Recipient/Owner vault enclosure and pearlescent material |
| 26 | Futuristic corridor/portal | Vault approach, depth and reveal transition |
| 27 | Glass conversation/message cards | Owner–Recipient chat conversation UI |
| 28 | Circular crystalline system core | Blue System Core geometry and vault locking sequence |
| 29 | Scenic landscape hero composition | Workspace hero/background and premium landing composition |

## Material rules

- The application is predominantly light, but must never become a flat white/ordinary Material screen or a dark-first interface.
- FAV Natural Glass Gradient is a distinct material: natural scenery remains visible but diffused; scene-matched gradient is translucent and blended into it. It is neither a full-strength gradient nor an opaque white overlay.
- Milky Opalescent Glass and Blue System Core are separate, intentional vault materials.
- Navigation uses translucent glass; library/document surfaces use soft milky glass; the PDF canvas remains legible and restrained.
- Apply macOS Liquid Glass, Windows Fluent/Mica/Acrylic, KDE Plasma, GNOME, COSMIC/Pop!_OS and Android adaptive principles as real interaction/material/layout behavior, not as name-drops.
- Preserve readable contrast, reduced-motion behavior, foldable/tablet layouts and touch-target accessibility.


## 11 December 2026 — system separation and source mapping reconciliation

The active component mapping is detailed in `FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md`. Use that source map and the per-image observations in `FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md` for current work. This older 10 December matrix and the newer 11 December analysis use different numeric image ordering in some places. Do not identify a reference by number alone across the two records. The FAV file identity is the exact archive entry `RefImg/fav.jpeg`; earlier notes disagree whether it is image 09 or 19.

**Four systems must remain independent:**

- **Milky Opal Vault:** standalone pearlescent/frosted enclosure, only in the vault shell/door material system.
- **Liquid Glass:** separate neutral translucent navigation/control surface and interaction system. Do not apply Milky Opal's pink/lavender/cyan colour shift to it.
- **FAV Natural-Scene Gradient:** photo + localized route gradient composition, distinct from both material systems.
- **Blue System Core:** separate crystalline/circuit mesh and material group inside the vault.

Current source paths: `FolioDigitalVault3D.kt` implements the opal enclosure and separate Blue System Core; `FolioVaultRoot.kt` implements neutral Liquid Glass-inspired navigation and the photo-plus-gradient route composition; `FolioNaturalAtmosphere.kt` provides bounded RAM-only nature-photo loading. Haze 2.2.0 source-backed Glass and `GlassStyle.regular` optical refraction/depth are configured for navigation on full Glass renderers; fallback renderers may simplify or omit optical components. Actual renderer/fallback behavior, rendered optical fidelity, exact FAV crop/gradient calibration and rendered Opal fidelity are not accepted until device evidence exists.


## 12 December 2026 — reference index namespace clarification

This file is retained as a historical board-ID mapping because the user's separately supplied Light-Mode board has its own numbering. In that board, the user explicitly assigns board IDs 16 and 21 to the forest-auth visual direction for Owner sign-in and Recipient activation. Preserve that user-directed route mapping.

Do not read this table's row 16/21/19 as ZIP entries 16/21/19. In the actual `refimg.zip` member order, ZIP #09 is `RefImg/fav.jpeg`; ZIP #16 is the two-screen profile/share reference; ZIP #20 and #23 are the forest login references; ZIP #21 is the alpine identity-card reference. The canonical exact filename manifest lives in the 12 December mapping document.

This correction prevents a board-number collision; it does not alter the approved Owner/Recipient authentication scene implementation or imply rendered acceptance.