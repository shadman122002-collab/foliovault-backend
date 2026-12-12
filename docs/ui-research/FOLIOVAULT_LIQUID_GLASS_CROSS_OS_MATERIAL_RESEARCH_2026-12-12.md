# FolioVault — Liquid Glass Mother Theme & Cross-OS Material Research
Date: 12 December 2026
Status: Authoritative source design decision and implementation record. The user explicitly authorised Gate 3 on 12 December 2026; rendered/device acceptance is active and remains pending evidence.

## 1. Decision and authority

The user's direct clarification is authoritative: **Liquid Glass is FolioVault's Mother Theme.** Do not treat Light Mode as the theme, primary identity or a separate priority. Colour mode is independent of the material system. This document does not select or change the app's system colour-mode policy.

The Mother Theme is a cross-OS design interpretation, not an attempt to copy Apple's interface pixel-for-pixel. The implementation must retain FolioVault's own vault identity, document-security hierarchy and mobile-first behavior.

### Separate visual systems — never merge them

| System | Purpose | Material character | Boundary |
|---|---|---|---|
| Liquid Glass | Functional navigation/control layer | Neutral, translucent, source-backed blur, refraction, edge/rim lighting, specular reflection and subtle interaction response | Navigation, floating controls, selected controls and bounded transient chrome only |
| Milky Opal | Vault enclosure | Creamy frosted diffusion, soft pearlescence and restrained opalescent colour shift | Separate vault shell; not Messenger/navigation |
| FAV Natural-Scene Gradient | Nature/photo composition | Authentic landscape photo with localized deep-to-soft-to-transparent scene-matched gradient | Photo/atmosphere layer; not a glass material |
| Blue System Core | Computational focal point | Blue crystalline transparent geometry and illuminated circuit architecture | Separate 3D core; not the vault shell or navigation |
| Stable content / Reader | Durable content and document reading | Calm, opaque, high-legibility surface; matte PDF pixels | Lists, forms, messages, document cards and protected PDF pages |

The Liquid Glass palette must not inherit Milky Opal's pink/lavender/cyan pearlescence. FAV is not the Milky Opal shell. Blue System Core remains separate. The protected PDF reader must never receive the scenic photo behind its page pixels.

## 2. Cross-OS research matrix

| Platform / system | Primary-source principle | FolioVault interpretation | Explicit non-goal |
|---|---|---|---|
| Apple Liquid Glass | Liquid Glass is a distinct functional layer for controls and navigation; keep the content layer separate; use the effect sparingly and preserve legibility. Regular is preferable where labels sit over busy backgrounds; Clear is for visually rich photo/video backdrops. | Bottom navigation, side rail, functional message headers and selected controls use the material. Document rows, conversation bodies, report cards and PDF pages stay stable/opaque. | Do not put glass on every card or claim native iOS pixel parity. |
| Windows 11 / Fluent 2 | Solid, Acrylic, Mica and Smoke have different roles. Acrylic is for transient light-dismiss surfaces; Mica is a durable base; Smoke dims the interface beneath blocking modals. | Stable content uses a solid base; menus/popovers can use a bounded acrylic-like surface; destructive dialogs use a clear dimmed background. | Do not use Acrylic for every permanent panel or Mica as a substitute for content hierarchy. |
| KDE Plasma | “Simple by default, powerful when needed”; task-focused organization, sensible defaults, predictable status and accessibility. | Group folder, document and security actions by task; expose advanced operations progressively; preserve keyboard/pointer usability. | Do not copy a desktop control panel into compact mobile screens. |
| System76 COSMIC / Pop!_OS | Modular workspace, configurable panels/workspaces, keyboard productivity and coherent theming. Pop!_OS is the distribution; COSMIC is its desktop environment. | Use modular workspace grouping and keyboard productivity where tablet/expanded windows benefit. Keep the phone experience focused and uncluttered. | Do not recreate a desktop environment or add panes just to imitate COSMIC. |
| GNOME | Adaptive design starts at the most constrained window size; use progressive disclosure; avoid excessive panes and preserve functionality as windows resize. | Design compact-first, then medium/expanded. Use single-pane messaging at short height; use split-pane only when both width and height support it. | Do not make functionality disappear at narrow sizes or create multiple cramped panels. |
| Android / Jetpack Compose | App-window size and height, posture, resizability and input modality matter more than a device-name check. Compose's standard blur blurs a composable's own content, not the backdrop. | Use compact/medium/expanded app-window thresholds and fold posture. Use a source-backed backdrop effect for the glass navigation, not ordinary Modifier.blur. | Do not use isTablet-only branches or mislabel own-content blur as backdrop blur. |

### Current adaptive thresholds in FolioVault source

- Compact width below 600 dp: bottom navigation.
- Medium width 600–839 dp: 132 dp rail.
- Expanded width 840 dp and above: 220 dp rail with labels.
- Message list/detail split requires width at least 700 dp **and** available height at least 480 dp.
- Vertical separating/book fold requires adequate width/height and minimum usable left/right pane widths; horizontal/tabletop fold uses upper/lower safe regions. Invalid separating geometry shows a posture-adjustment state rather than drawing content across the hinge.
- These are source branches, not device-rendered acceptance. The 1200/1600 dp Android large/extra-large window classes do not yet have independent visual compositions.

## 3. Why ordinary Compose blur was rejected

Android's Compose documentation explicitly describes Modifier.blur as blurring the content drawn by that composable (images, shapes, text and child layouts). It is not a backdrop blur. Applying it to a translucent navigation surface would blur its own labels/children, not the scene behind it.

Android RenderEffect.createBlurEffect similarly blurs the contents of the RenderNode it is installed on. It is not, by itself, a general parent/backdrop sampling API.

Therefore, a translucent gradient plus Modifier.blur would not satisfy the intended Liquid Glass material and must not be described as true backdrop blur.

## 4. Selected Android implementation: Haze 2.2.0

### Evidence and version decision

Haze 2.2.0 is the current stable release observed on 12 December 2026. Haze Glass became stable in 2.1.0; 2.2.0 adds improved fallback behavior, including blur of captured content on Android 12/12L hardware and an automatic scrim on unblurred fallback paths.

The Haze Glass effect combines refraction, depth blur, tint, Fresnel/ambient lift and specular highlights. Its source-backed input is explicit, so FolioVault can capture only the atmosphere/photo background rather than every UI surface.

Current app build configuration inspected in the working branch:
- Android Gradle Plugin 9.5.3
- Kotlin 2.4.21
- Compose BOM 2026.09.00
- compileSdk 37.2
- minSdk 24

Haze 2.2.0 supports Android 7/API 24 and newer, and its current Android guidance requires compile SDK 37.1 or newer. The project's declared minSdk and compileSdk satisfy those documented platform bounds. The exact Haze/Compose BOM binary compatibility has **not** been build-verified because Gate 3 is frozen.

### Dependency and source integration

The working branch adds the same Haze version to both artifacts:
- dev.chrisbanes.haze:haze:2.2.0
- dev.chrisbanes.haze:haze-glass:2.2.0

The active navigation surface now uses:
- rememberHazeState() at the FolioVault root.
- One Haze source on the combined atmospheric/photo/route-gradient background layer.
- HazeInput.Sources with HazeSourceRetention.ClearWhenUnavailable.
- GlassStyle.regular with a neutral white tint and the navigation's rounded shape.
- HazePerformanceMode.Default (the library's balanced default).
- Haze Glass only on LiquidGlassNavigationSurface, which is limited to functional navigation/header chrome.

The Android 17 native HazeInput.Backdrop path is deliberately **not enabled**. Haze documents it as experimental and subject to platform/window/rendering limitations. Source-backed HazeInput.Sources is the selected cross-version path.

### Privacy and layering boundary

Only these background layers are captured:
1. AtmosphericBackdrop.
2. The selected authentic nature photograph, when that route uses one.
3. PageThemeAtmosphere's route gradient.

Protected PDF pages, document text, message bodies, report content and other app UI are **not** marked as Haze sources. This prevents the glass navigation from sampling sensitive document/chat content and avoids applying Glass to dense scrolling cards.

Content surfaces were moved to StableSurface:
- Messenger message bubbles.
- Owner report cards, conversation list items and conversation status.
- Recipient grant selection cards, initial-request form and conversation status.
- Existing Owner/Recipient dashboard, library, activity and form content remains on stable surfaces.

Liquid Glass remains on the adaptive navigation rails/bottom bar and the functional Owner/Recipient Messenger headers. Selected navigation items use a bounded translucent highlight/press sheen inside the parent glass surface.

### Platform fallback

| Android version range | Expected Haze Glass behavior from its documented fallback policy | FolioVault handling |
|---|---|---|
| API 24–30 | Translucent scrim fallback; no full refraction/blur guarantee | Preserve shape/tint/legibility; no essential meaning depends on refraction |
| API 31–32 | Hardware blur of captured source with approximated progressive/tone behavior | Keep blur bounded to navigation; use default balanced performance |
| API 33+ | Full Haze Glass feature path is supported | Verify visual and GPU behavior later |
| Android 17 / SDK 37.2 native window backdrop | Experimental native Backdrop input, not guaranteed | Not enabled; continue using explicit source-backed input |

The effect is informed by Liquid Glass but does not promise pixel parity with iOS. Fallback renderers can omit refraction/chromatic aberration; meaning, labels and control state must remain clear without those optical effects.

### Performance policy

- Use HazePerformanceMode.Default (Balanced) initially; do not select Quality without measurement.
- Keep Glass to the small number of navigation/header surfaces; never put it inside a LazyColumn for every row or message bubble.
- Do not enable experimental HazeInputSharing without profiling.
- Do not capture the entire app UI or protected Reader content as a source.
- Later Gate 3 should measure frame time, GPU memory and scroll behavior on representative lower/mid/high-tier Android devices before tuning blur radius or sampling.
- If performance is poor, reduce the number of Glass surfaces or use the documented scrim fallback rather than making every content surface translucent.

## 5. Liquid Glass visual treatment

The source-backed Haze Glass layer supplies refraction, depth blur and material lighting. FolioVault adds restrained neutral/cool reflections and very subtle droplet-like specular accents. These highlights are stylized overlays, not a claim of physically simulated water droplets.

- Keep the material neutral/cool and visually quiet.
- Keep border/rim highlights subtle; avoid neon, hard chrome, thick white borders or excessive bloom.
- Use translucency to reveal a small amount of scene context, not to reduce label contrast.
- Use Regular for navigation containing text labels. Clear is reserved for sparse controls over rich photography, with a contrast treatment when required.
- The selected state must be recognizable from shape/contrast and semantics, not refraction alone.
- Respect reduced-transparency/increased-contrast behavior; Haze's documented Glass fallback becomes more opaque under reduced-transparency settings.
- Motion is limited to subtle press response; system reduced-motion behavior must suppress transforms/animations.

## 6. FAVIMG and production photography

The exact FAV design reference is the ZIP member RefImg/fav.jpeg. It is a composition reference: natural rainforest scene, translucent interface and localized green gradient that fades into the still-visible photograph. It is not a production wallpaper and does not establish redistribution rights for its embedded UI or photo.

Current production nature photography is separately sourced and recorded in NATURAL_PHOTO_ASSET_MANIFEST.md:
- Welcome: Banff lake photo by Sergey Pesterev.
- Owner sign-in / Recipient activation: misty evergreen forest by Martina Nette.
- Owner Overview/Library and Recipient Library: Costa Rica rainforest by Katherina Lipatnikova.
- Protected Reader: no photograph; matte document canvas.

FolioNaturalAtmosphere.kt performs bounded HTTPS image delivery, disables redirects, caps encoded size at 12 MiB, caps decoded longest edge at 1600 px, uses RGB_565, keeps the bitmap RAM-only and recycles it on disposal. The route-specific gradient is drawn separately above the photo. If the CDN or decode fails, the native atmosphere/gradient remains. The current Welcome screen displays photo credits.

No AI-generated image is used as a final production photograph. Do not ship refimg.zip screenshots as wallpapers or production assets.

## 7. Source files changed in this implementation pass

- gradle/libs.versions.toml — Haze 2.2.0 version and core/Glass aliases.
- app/build.gradle.kts — Haze core and Glass dependencies.
- app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt — root HazeState; atmosphere-only Haze source; Haze Glass navigation material; content surfaces separated into StableSurface.
- docs/ui-research/FOLIOVAULT_LIGHT_GLASS_UI_RESEARCH.md — updated Mother Theme and research decision.
- docs/ui-research/FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md — updated current material implementation.
- docs/ui-research/FOLIOVAULT_SCREEN_BY_SCREEN_REFERENCE_AUDIT_2026-12-10.md — source status and verification boundary.
- docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md — checkpoint and Gate 2 status.

## 8. Gate 3 acceptance criteria — not run

When the user explicitly authorizes Gate 3, verify:
1. Gradle dependency resolution and Kotlin compilation for Haze 2.2.0 against the current Compose BOM.
2. Haze source ordering and capture geometry on compact, medium, expanded, vertical-fold and tabletop layouts.
3. No stale photo/source pixels after route changes; ClearWhenUnavailable behavior.
4. No protected PDF page or message body is captured by the Haze source.
5. API 24–30 scrim fallback, API 31–32 blur fallback and API 33+ Glass behavior.
6. Reduced transparency/increased contrast, system appearance changes, fontScale 1.5×/2×, TalkBack and keyboard focus.
7. GPU frame time/memory, scrolling, navigation transitions and lower-end device behavior.
8. Visual comparison against the 29 ZIP references, FAVIMG composition and the original text-document guidelines. Compare material hierarchy, not literal third-party UI pixels.

Until explicit Gate 3 authorization, do not run build, lint, tests, CI, APK, emulator, screenshot, migration or deployment.

## 9. Primary research sources

### Apple
- Liquid Glass overview: https://developer.apple.com/documentation/TechnologyOverviews/liquid-glass
- Adopting Liquid Glass: https://developer.apple.com/documentation/TechnologyOverviews/adopting-liquid-glass
- Human Interface Guidelines — Materials: https://developer.apple.com/design/human-interface-guidelines/materials

### Microsoft Fluent
- Fluent 2 Material: https://fluent2.microsoft.design/material
- Windows material guidance: https://learn.microsoft.com/en-us/windows/apps/design/signature-experiences/materials

### KDE, GNOME and COSMIC
- KDE Human Interface Guidelines: https://develop.kde.org/hig/
- KDE Simple by Default: https://develop.kde.org/hig/simple_by_default/
- GNOME HIG: https://developer.gnome.org/hig/
- GNOME Adaptive Design: https://developer.gnome.org/hig/guidelines/adaptive.html
- System76 Pop!_OS / COSMIC desktop-environment support: https://support.system76.com/support/desktop-environment
- System76 Pop!_OS basics: https://support.system76.com/support/pop-basics/
- System76 Pop!_OS release/download page: https://system76.com/download-pop/

### Android and Compose
- Compose blur overview (explicitly distinguishes own-content blur from backdrop blur): https://developer.android.com/develop/ui/compose/graphics/blur/overview
- Compose Modifier API: https://developer.android.com/reference/kotlin/androidx/compose/ui/Modifier
- Android RenderEffect API: https://developer.android.com/reference/android/graphics/RenderEffect
- Android adaptive window-size classes: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
- Android adaptive do/don't guidance: https://developer.android.com/develop/adaptive-apps/guides/adaptive-dos-and-donts
- Compose BOM: https://developer.android.com/develop/ui/compose/bom

### Haze
- Haze 2.2.0 Glass overview and material guidance: https://chrisbanes.github.io/haze/2.2.0/effects/glass/
- Haze 2.2.0 architecture and inputs: https://chrisbanes.github.io/haze/2.2.0/architecture/
- Haze 2.2.0 core concepts/source selection: https://chrisbanes.github.io/haze/2.2.0/core-concepts/
- Haze 2.2.0 changelog: https://chrisbanes.github.io/haze/2.2.0/changelog/
- Haze GitHub repository and Apache-2.0 license: https://github.com/chrisbanes/haze

Research date: 12 December 2026. Platform documents and library behavior can change; re-check before dependency upgrades. This research is design/engineering evidence, not a substitute for the frozen build/runtime acceptance gate.


## 12 December 2026 — authorization and live implementation reconciliation

The original Gate 3 criteria in section 8 were written before the user's explicit 12 December 2026 authorization. That authorization has now been given; Gate 3 and Gate 5 execution is active. The earlier "Until explicit Gate 3 authorization" sentence is historical and superseded.

Source read-back confirms the active app uses Haze 2.2.0 `hazeGlass` with `HazeInput.Sources` from an atmosphere-only Haze source, `HazeSourceRetention.ClearWhenUnavailable`, and a translucent semantic-surface fallback when no source is available. Protected PDF pages, message bodies and document content remain outside the Haze source. Thus backdrop sampling/blur is implemented for the bounded navigation/control layer; physical optical refraction, depth-dependent lensing/distortion, rendered fidelity and GPU/thermal performance are not claimed.

The Mother Theme remains Liquid Glass and is independent of the current semantic colour scheme. Milky Opal, FAV Natural-Scene Gradient, natural scenery and Blue System Core remain distinct. The next acceptance must visually verify compact/medium/expanded windows, vertical and tabletop folds, source ordering/fallback, stale-photo clearing, protected-content exclusion, reduced-transparency/contrast, font scaling, TalkBack, keyboard focus and GPU/memory performance. No source-only claim replaces those runtime checks.


## 12 December 2026 — Haze 2.2.0 Regular optics and measured performance evidence

A direct review of the Haze 2.2.0 Glass documentation confirms the active source is an optical Glass material, not merely translucent fill:
- The application starts from `GlassStyle.regular` and applies tint/shape using `.then`, so the built-in Regular optical configuration is retained rather than replaced.
- Regular is size-responsive: blur and depth increase with the surface's shortest side; compact controls keep some refracted detail and curved edges, while larger surfaces diffuse the backdrop. Its built-in optics use edge refraction (documented Regular defaults include 20 dp edge width, 0.7 refraction strength and 48 dp displacement).
- The full Glass renderer combines refraction, depth blur, tint, Fresnel/ambient lift and specular highlights. Fallback renderers preserve basic tint/shape and simplify lighting; some fallback paths omit refraction and chromatic aberration. Do not make state or meaning depend on refraction alone.
- The active implementation still chooses `HazeInput.Sources` with `ClearWhenUnavailable`; it samples only the atmosphere/photo/gradient background. It does not enable the experimental Android 17 `HazeInput.Backdrop` native window path. It does not sample document pages, message bodies or other sensitive content.
- Native Backdrop is not a default performance upgrade: Haze's 2.2.0 performance guide reports one Pixel 8a / Android 17 / 60 Hz comparison where native Backdrop had 23–46% higher CPU frame P90 than the source-input method for the tested single-surface Glass workloads. That benchmark is not a FolioVault measurement and must not be generalized; it supports retaining the source-capture design until our own representative device profiling exists.

Primary Haze evidence reviewed 12 December 2026:
- Core Concepts: https://chrisbanes.github.io/haze/2.2.0/core-concepts/
- Glass effect overview, built-in Regular optics and fallback matrix: https://chrisbanes.github.io/haze/2.2.0/effects/glass/
- Performance and native Backdrop comparison: https://chrisbanes.github.io/haze/2.2.0/performance/

**Acceptance remains open:** validate the actual renderer and optical appearance on API 24–30, API 31/32 and API 33+; compare fallback and full Glass paths, contrast and text readability at the compact nav dimensions; profile CPU/GPU frame timing, memory and thermal behavior with real photos behind the navigation on low/mid/high-tier hardware. Do not call this Apple pixel parity or physically simulated water; the droplet marks in FolioVault remain stylized procedural accents.
