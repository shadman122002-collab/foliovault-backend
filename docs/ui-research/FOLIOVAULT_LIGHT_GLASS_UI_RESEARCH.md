# FolioVault — Liquid Glass Mother Theme & Cross-OS Material Research (legacy continuity path)

**Document type:** Research-to-decision brief  
**Research date:** 2026-12-04  
**Scope:** Android client visual identity, interaction design, natural-background treatment, digital-vault concept, glass/material selection, readability, and rendering performance.  
**Status:** Research and design decisions only. No UI implementation is included in this document.

---

## 1. Executive decision

FolioVault's **Mother Theme is Liquid Glass**, informed by cross-OS material, navigation, hierarchy, motion, accessibility and adaptive-layout research. Natural atmosphere and the digital-vault identity are complementary layers, not replacements for the Liquid Glass system. Its visual character should feel precise, quiet, secure, spatial, and comfortable for repeated use—not like an imitation of macOS, Windows, or a conventional bank safe.

The central design rule is:

> **Use glass to define functional layers; use calm, stable surfaces to protect content readability.**

“Full Glass” describes the application's coherent visual language, not a rule that every pixel or every content container must be transparent. The app should use a deliberate material hierarchy:

1. **Strong / full frosted glass:** floating navigation, persistent control layers, vault authentication surfaces, and high-level floating actions.
2. **Medium frosted acrylic:** transient menus, contextual controls, popovers, compact tool palettes, and carefully bounded sheets.
3. **Lightly translucent / tinted surfaces:** selected dashboard summaries and small supportive panels where the background is calm and content density is low.
4. **Opaque or near-opaque content surfaces:** document lists, file metadata, message bodies, settings forms, upload details, and other information-dense areas.
5. **No glass over the PDF page itself:** keep the document as the primary reading surface; only the reader chrome may use glass.

Glass surfaces must not be stacked indiscriminately. A glass control layer should sit above a readable content layer, not compete with another glass layer.

The vault must be a **digital architectural object**: luminous, precise, translucent, and contemporary. It must not resemble an old black iron bank safe, a heavy industrial strongbox, or a retro vault with a large wheel, exposed gears, rivets, rust, and thick mechanical doors. Its visual metaphor should be a secure digital chamber or light-formed portal, built from layered pearl/opal glass, satin ceramic or pale titanium details, controlled cobalt/ice-blue light, and restrained warm illumination during successful authorization.

---

## 2. Research question and method

This research does not ask only “what does macOS/Windows look like?” It asks:

- Which visual materials actually help FolioVault communicate structure, focus, and security?
- Where does transparency improve spatial hierarchy, and where does it reduce legibility?
- How should natural photography be selected, subdued, cropped, and paired with glass?
- Which screens deserve a strong glass treatment, which need only restrained blur, and which should remain visually calm and opaque?
- How can the same visual identity remain comfortable on phones, foldables, and tablets?
- How can a cinematic digital vault feel premium without looking like an old physical safe?
- Which effects are worth their rendering cost on a range of Android devices?

### Evidence categories

- **Primary platform guidance:** Apple HIG / WWDC, Microsoft Fluent 2, KDE HIG, GNOME HIG, System76 COSMIC, Android Developers, and W3C WCAG.
- **Research evidence:** selected HCI and visual-legibility studies surfaced through SciSpace. These studies inform hypotheses but are not treated as universal laws or as direct proof of a single ideal glass opacity.
- **FolioVault design interpretation:** decisions below are the synthesis of platform guidance, research findings, the document-vault task model, the approved reference-board hierarchy, with colour mode treated separately from the Mother Theme.

No claim is made that any one operating system uses the exact FolioVault solution proposed here.

---

## 3. Selective operating-system research matrix

| Reference system | Verified design characteristics | What FolioVault should adapt | What FolioVault should not copy |
|---|---|---|---|
| **Apple macOS / Liquid Glass** | Apple distinguishes a functional Liquid Glass layer from the content layer. Its guidance places Liquid Glass around navigation and controls, advises against putting it across the content layer, and warns against stacking glass-on-glass. The WWDC material distinguishes more adaptive Regular material from very transparent Clear material, which needs extra care for legibility. | Treat navigation and floating controls as a distinct spatial layer; let content remain visually stable beneath; use localized translucency and maintain legibility as content moves underneath controls. | Do not apply high-transparency glass to every panel, table, document, or text block. Do not stack several highly transparent surfaces. Do not copy Apple's exact visual language or controls. |
| **Windows 11 / Fluent 2** | Fluent defines Solid, Acrylic, Mica, and Smoke for different purposes. Acrylic is a semi-transparent frosted material used for transient light-dismiss surfaces such as menus and flyouts. Mica is an opaque, background-tinted base material. Elevation, light direction, and shadow softness help communicate depth and hierarchy. | Use an Acrylic-like treatment for transient menus and popovers; use a Mica-like tinted base for durable sections and dense content; establish one consistent light direction and restrained depth cues. | Do not use a transparent treatment where an opaque base is more appropriate. Do not mimic Windows chrome or turn Android into a desktop window manager. |
| **KDE Plasma / KDE HIG** | KDE emphasizes targeted design decisions, user workflows, hierarchy, and appropriate grouping. Its layout guidance uses position and spacing to communicate importance and workflow; related items should be grouped consistently. | Group actions by task; keep the most frequent actions easy to reach; use spacing to make the hierarchy visible rather than putting every control in a card. | Do not reproduce desktop panels or expose every customization option on mobile. Avoid feature density that competes with the document task. |
| **System76 COSMIC** | System76 describes modular panels, applets, theming, launcher, app library, keyboard shortcuts, and flexible/pinned workspaces. Its stated goals include performance, efficiency, personalization, and readability. | Borrow modularity and coherent theming for tablet workspace layouts and optional preferences; keep personalization subordinate to predictable default behavior. | Do not recreate COSMIC's desktop workspaces or introduce a large customization surface that users must configure before they can read or manage documents. |
| **GNOME HIG** | GNOME guidance recommends views with a clear subject, digestible content, simple navigation, and generally shallow hierarchies. It cautions against combining multiple navigation types in non-standard ways. | Keep one clear task focus per screen; prefer predictable top-level navigation plus simple folder browsing; avoid deep settings and action nesting. | Do not make the interface sparse at the cost of discoverability. Do not replicate GNOME's exact desktop navigation. |
| **Android / Jetpack Compose** | Android window size classes are based on the app window's available space, not a device-name test. Adaptive layouts may switch between one-pane and list-detail/pane patterns. Compose provides adaptive scaffolds and performance guidance; animation work should avoid unnecessary composition/layout work. | Use compact/medium/expanded window classes, fold posture and available window dimensions; create phone, unfolded, and tablet compositions that reflow or reveal panes. Use Compose's drawing/performance guidance when implementing effects. | Do not use `isTablet` as the main layout rule. Do not stretch a phone composition to fill a tablet. Do not animate every surface continuously. |

### Research interpretation

The useful common principle is not “make everything transparent.” It is **give each layer a clear job**. Apple contributes the strongest functional-layer/content-layer separation; Fluent provides a practical distinction between transient frosted material and durable opaque base surfaces; KDE and GNOME reinforce task focus and grouping; COSMIC contributes modularity and workspace thinking; Android provides the actual adaptive and implementation model.

---

## 4. Glass and blur: FolioVault material-selection system

### 4.1 Material roles

| FolioVault material | Visual behavior | Appropriate use | Avoid |
|---|---|---|---|
| **G0 — Atmospheric base** | Real photographic scene with a quiet tonal veil; no text placed directly on a busy photograph. | Login/onboarding backdrop, selected dashboard background zones, subtle app identity moments. | Moving/video wallpaper, high-detail scenery under small labels, frequent background changes. |
| **G1 — Signature full glass** | Clearly visible frosted/translucent material with a stable tint, subtle edge highlight, restrained internal reflection, and sufficient opacity for controls. | Primary floating navigation, compact persistent control rail, main vault authentication layer, global quick-action surface. | Dense lists, paragraphs, PDF page, multiple nested glass cards. |
| **G2 — Soft acrylic** | Medium frost and controlled background separation; lighter than G1 but not crystal-clear. | Context menus, popovers, transient tool palettes, short-lived action sheets, small contextual overlays. | Long-lived information panels that need stable reading; large surfaces over highly detailed backgrounds without enough tint. |
| **G3 — Tinted solid / Mica-like** | Mostly opaque, background-aware neutral tint; glass-like edge language can remain, but the content itself is stable. | Library lists, file metadata, settings sections, upload forms, conversation body, document details, status and error panels. | Calling this surface “glass” and then adding another blur layer over it. |
| **G4 — Reading canvas** | Matte, calm, low-glare surface around the actual rendered document. The PDF page remains visually faithful and unobstructed. | PDF reader page area and long-form reading. | Backdrop blur, translucent text overlays, decorative reflections over document text. |

### 4.2 When to use full glass

Use **G1 signature full glass** when the surface is a functional layer that floats above content and users need to understand that it contains controls:

- primary navigation layer;
- compact floating navigation/quick-action cluster;
- the authentication surface in the digital-vault scene;
- a small group of high-priority reader controls when they float above the page;
- a focused, temporary command surface.

Full glass should be bounded. It should not turn the complete dashboard or library into a giant blur panel.

### 4.3 When to use light blur

Use **G2 soft acrylic** where the surface is temporary and benefits from context remaining visible beneath it:

- contextual menus;
- popovers;
- transient selection/action toolbars;
- compact bottom sheets;
- short-lived notifications or confirmations that do not contain dense information.

For a dense dialog or a form that users must read carefully, prefer a more opaque G3 base plus a subtle background dimming layer. A modal must not become hard to read merely to look more transparent.

### 4.4 When not to blur

Do not blur:

- the PDF page or its text;
- dense library rows and file metadata;
- conversation messages;
- text entry fields and their labels;
- settings descriptions;
- security warnings, error details, or confirmation copy;
- repeated components in a scrolling list.

These surfaces should use stable contrast and controlled color. A subtle transparent rim or ambient background can preserve the glass identity without compromising content.

### 4.5 Adaptive opacity rule

Do not assign one transparency value to every glass surface. Determine the surface tint/opacity from the **complexity and luminance of what sits behind it**:

- busy photograph, high texture, bright highlights, or mixed tones → stronger tint / higher opacity / more frost;
- calm fog, low-detail sky, or smooth neutral area → lighter tint may be acceptable;
- dense text/control area → prefer opaque or near-opaque material;
- user-selected image or unknown background → default to the safer higher-opacity state.

The final alpha and blur radii are not fixed in this research document. They must be calibrated in actual screen compositions and checked in bright and dim display conditions. Contrast must be measured on the composite result, not inferred from the foreground color alone.

### 4.6 Do not confuse layer blur with backdrop blur

Android Compose's documented `Modifier.blur` blurs the content drawn **inside the composable's own layer**; it does not automatically blur whatever is behind that composable. Therefore the implementation must not assume that placing `Modifier.blur` on a card produces a true backdrop-frosted-glass panel.

Implementation options to evaluate later:

1. Pre-blurred/static background variants for stable scenes, with a tinted foreground layer.
2. A deliberately bounded, hardware-supported backdrop/render effect where supported and benchmarked.
3. A translucent tinted surface with edge and lighting treatment when live backdrop blur is too expensive or unsupported.

Prefer one restrained blur layer over repeated per-row blur. Never make the whole scrolling content tree re-render with a live blur on every frame without measured justification.

---

## 5. Natural photography and atmospheric backgrounds

### 5.1 Visual direction

The selected environments should feel like one curated world rather than an unrelated gallery of wallpapers:

- misty forest with soft morning light;
- distant mountain layers with fog and cloud depth;
- quiet lake/water atmosphere with restrained reflections;
- subtle light passing through trees or glass;
- occasional close-up surface detail (condensation or droplets) only as a small material accent.

Favor photographs with broad calm regions, controlled contrast, and enough negative space for interface composition. The background is an atmosphere, not the content.

### 5.2 Scene-to-screen mapping

- **Vault welcome / introduction:** the most cinematic natural scene; strong tonal veil behind the digital-vault geometry.
- **Owner / Recipient dashboard:** a quieter, less detailed derivative of the same palette. Keep dashboard data and actions on stable G3 surfaces.
- **Library / folders:** scenery should recede substantially. Use neutral tinted surfaces for filenames, metadata, and file rows.
- **Messaging:** reduce image detail to nearly imperceptible atmosphere or remove it from the conversation canvas. Message content must remain calm and scannable.
- **PDF reader:** no detailed nature photograph behind the reading page. Keep the page and its surround low-distraction; preserve the optional lamp as a local reading feature only.

### 5.3 Asset selection and provenance

Use authentic photographs, not AI-generated scenery, for the natural-background asset collection. For each asset keep a small manifest with:

- asset filename and checksum;
- original source URL and creator;
- license name and URL as verified on the download date;
- download date;
- edits/crops and intended screens;
- whether any identifiable people, logos, artwork, or property rights may require additional permission.

Unsplash and Pexels publish broad free-use licenses, but the license does not remove every third-party rights issue for depicted people, logos, brands, or artwork. Record the actual image page and rights check for each selected asset. Do not assume a stock-site-wide statement is sufficient for every individual image.

---

## 6. Digital vault concept — not a traditional physical safe

### 6.1 Identity decision

FolioVault's vault should be interpreted as a **secure digital chamber / luminous portal**, not as a literal old bank safe.

**Approved visual vocabulary:**

- pearl, opal, or ice-glass architectural planes;
- pale ceramic or satin titanium structural accents;
- precise geometric segmentation;
- controlled cobalt/ice-blue data lines;
- soft white volumetric light;
- a limited warm champagne/gold signal for successful authorization or a brief reveal;
- a thin, floating base/plinth that visually grounds the vault without becoming a heavy block;
- precise light seams and layered optical panels.

**Explicitly reject:**

- full-screen black or charcoal industrial vault body;
- rusty iron, distressed metal, or aged stone;
- oversized bank-vault wheel/combination dial;
- exposed gears, chains, thick riveted plates, or exaggerated hinges;
- military/industrial bunker styling;
- generic dark sci-fi tunnel or neon overload.

### 6.2 Spatial composition

The vault can be built as a few clear spatial planes:

1. **Atmosphere plane:** quiet natural depth, mist, and a controlled light source.
2. **Outer architecture:** pale translucent frame or portal with a refined silhouette.
3. **Security aperture:** layered segmented glass/ceramic panels or an iris-like geometric aperture.
4. **Authorization core:** a focused light ring or precise data lattice that reacts only to real authentication state.
5. **Grounding plane:** a slim pale-glass/ceramic plinth or subtle light reflection beneath the structure.

### 6.3 Unlock motion

The unlock sequence should feel digital and precise rather than mechanically antique:

- the camera approaches a distant luminous structure;
- the aperture resolves into layered geometric segments;
- server-authorized authentication triggers a restrained light pulse and alignment sequence;
- panels separate or slide with controlled depth, revealing the actual authorized workspace;
- real folder/document labels appear only after the corresponding authorized data is available.

A visual pulse or panel animation must never imply successful authentication before the existing authorization process returns success. No fake folders or documents may be shown as server content.

### 6.4 Vault experience acceptance tests for design review

- At first glance it reads as a digital vault, not an old-fashioned safe.
- Its silhouette remains understandable at phone size and landscape orientation.
- The interface's authentication controls are visually separate from scenery.
- The vault's bottom/base feels refined and visually grounded, not bulky or black.
- Motion remains understandable when reduced-motion settings are active.
- The visual reveal never suggests that content has been authorized before the real application state confirms it.

---

## 7. FolioVault-specific screen material map

| Screen / area | Primary material decision | Secondary treatment | Reason |
|---|---|---|---|
| Launch / brand introduction | G0 atmosphere + restrained G1 glass identity controls | Subtle depth and limited camera motion | Establishes the new visual world without overwhelming startup. |
| Digital vault / authentication | G1 full glass for the authentication/control layer | Stronger tint on complex backgrounds; pale luminous vault architecture | Makes controls legible and clearly interactive while preserving the digital-vault environment. |
| Owner dashboard | G3 stable content regions; G1 navigation only | A quiet natural background at low visual intensity | Dashboard is for quick decisions and status scanning, not visual spectacle. |
| Recipient dashboard | G3 stable document/status surfaces; G1 navigation only | Subtle atmosphere at the perimeter | Helps the recipient find and resume reading quickly. |
| Library / folders | G3 file/folder content surfaces | G2 only for contextual menus and selection actions | Repeated names and metadata require predictable legibility. |
| Search | G3 clear field and result surfaces | Small G2 suggestions/popover surface | Search is task-focused; results must remain stable and easy to compare. |
| Upload | G3 form and progress surface | G2 transient file-picker context or compact action sheet | Upload details and errors must be easy to understand. |
| Access grants / shared documents | G3 rows, status, and security details | G2 for row-level actions | Security state must not be hidden behind transparency. |
| Messaging inbox / conversation | G3 message area and message bubbles | G1/G2 compact composer or contextual action layer | Message scanning and reading are more important than background imagery. |
| Profile / avatar editing | G3 form and identity details | G2 crop/position controls or modal tools | Image editing controls need precise, predictable interaction. |
| Settings / security | G3 stable sections and controls | G2 for short-lived pickers/menus only | Settings and security descriptions require clarity. |
| PDF reader | G4 document canvas; G1/G2 reader chrome only | Local warm lamp illumination, only when enabled | Protects sustained reading comfort and keeps document content dominant. |

---

## 8. Comfort, accessibility, and information hierarchy

### Typography

- Use a restrained type system with clear roles for screen title, section heading, body, metadata, and helper text.
- Prefer regular, medium, and semibold weights for reading and controls; do not use thin/light weights for small body copy or metadata.
- Keep one primary type family and a consistent hierarchy.
- Support system font scaling without clipping, truncation, or overlapping controls.
- Do not use decorative 3D text for information users must read.

### Contrast and glass

- Use WCAG 2.2 contrast thresholds as a minimum reference for text and non-text interface cues: 4.5:1 for normal text, 3:1 for large text, and 3:1 for essential graphical controls/boundaries where applicable.
- Measure contrast after the background image, tint, blur, reflection, and edge treatment have been composited.
- Important actions, security state, errors, and selection must not be represented by color alone.
- Keep visible focus states and semantics for TalkBack and keyboard/pointer use.

### Touch and ergonomics

- Keep interactive Android touch targets at least 48 × 48 dp where practical; maintain enough separation to avoid accidental activation.
- On phones, prioritize thumb-reachable primary navigation and predictable back behavior.
- On tablets, keep persistent navigation visible where it supports orientation; use pointer/keyboard affordances without removing touch behavior.
- Keep a clear primary action on each view; secondary actions should be grouped and revealed contextually.

### Navigation and complexity

- Preserve separate Owner and Recipient workspaces and their state boundaries.
- Use a small set of top-level destinations, then simple hierarchical browsing within Library/Folders.
- Use breadcrumbs or a clear parent indicator for deeper folder paths instead of hiding the user's location.
- Avoid redundant bottom navigation + drawer + tabs + floating nav all competing at once.
- Keep each view centered on one purpose and show only relevant actions for that task.

---

## 9. Responsive composition decisions

Use Android Window Size Classes based on the **available app window**, not device model or an `isTablet` Boolean.

- **Compact:** single-pane view; compact bottom navigation or a compact floating navigation pattern; one primary task per screen.
- **Medium:** allow a wider content composition, but keep one pane when height or width does not support a useful split. Do not force two panes just because a foldable is open.
- **Expanded and larger:** use a navigation rail/sidebar and list-detail layouts where they provide real value (for example, inbox + thread, library + document details, folder list + selected content).
- **Foldable posture changes:** preserve selection and navigation state while reflowing between one and two panes; account for hinge/folding features and available window dimensions.
- **Landscape / compact height:** simplify or collapse secondary chrome; avoid a two-pane design when the window height is too constrained.

Responsive behavior should change information arrangement, not merely increase card width or stretch phone components.

---

## 10. Motion and rendering-performance decisions

### Motion

- Every motion must communicate a change of state, direction, depth, or focus.
- Use restrained feedback for taps, selections, popovers, and screen transitions.
- Reserve larger cinematic motion for the digital-vault introduction and unlock, and keep that sequence skippable or reduced when the system asks for less motion.
- Avoid perpetual floating particles, animated scenery, continuous background parallax, or decorative blur pulsation.
- Provide an immediate, understandable reduced-motion path with no loss of meaning or function.

### Compose/rendering

- Prefer draw-phase/layer transformations for frequently animated properties when appropriate; avoid changing layout on every animation frame unnecessarily.
- Avoid expensive calculations in composable bodies, unstable lazy-list items, and unnecessary recompositions.
- Bound blur to the surfaces that genuinely need it. Do not apply live blur to every row, document thumbnail, or entire scrolling region.
- Cache static image resources responsibly; keep different preprocessed background treatments if needed rather than recomputing heavy blur continuously.
- Use WebP or vector resources where appropriate and minimize startup image count and size.
- Benchmark on lower-end Android hardware before approving large-area blur, shaders, parallax, or complex layered effects.

### Important implementation note

The research phase defines material roles; it does not authorize changing protected-PDF handling, adding disk cache, or moving document bytes/keys to the client. All existing protected-document and security architecture boundaries remain unchanged.

---

## 11. Research evidence and its limits

Selected HCI / visual-legibility research surfaced through SciSpace:

1. **Effects of the Icon Brightness, App Folder Opacity, and Complexity of Mobile Wallpaper on the Search of Thumbnail Icons** (2023). A study with 23 participants reported that wallpaper complexity and folder opacity interacted: more opaque folder surfaces helped icon search on complex wallpapers, while too much opacity could reduce aesthetics on simple wallpapers. This supports a context-sensitive opacity hypothesis, not a universal opacity percentage.
   - https://scispace.com/papers/effects-of-the-icon-brightness-app-folder-opacity-and-2x2f8j5e

2. **Effects of visual complexity on user search behavior and satisfaction: an eye-tracking study of mobile news apps** (2021). An eye-tracking study with 34 participants reported that higher quantity complexity increased revisits, fixations, and saccades, and was associated with lower satisfaction. The app category and sample size limit direct generalization to FolioVault, but the result supports reducing unnecessary decorative density.
   - https://scispace.com/papers/effects-of-visual-complexity-on-user-search-behavior-and-437a2nlbxq

3. **Influence of the Background and Picture Features of the Mobile APP Interface on the Consumer Search Efficiency**. A 52-participant mobile navigation study reported higher search efficiency with simpler images and light backgrounds. The task was e-commerce product finding, so this is supporting evidence for calm backgrounds, not a direct PDF-vault usability result.
   - https://scispace.com/papers/influence-of-the-background-and-picture-features-of-the-85uaamg8s8rw

4. **Visual Treatment for Improving Text Recognition on Transparent Display** (2016). This work compared contrast, outline, blur, glow, and shadow in a transparent-display setting. It reported that text on a dim background was more legible than on a bright background and that outline treatment improved recognition in its test conditions. A transparent display is not the same as a phone UI; use this only as additional reason to test legibility over changing backgrounds.
   - https://scispace.com/papers/visual-treatment-for-improving-text-recognition-on-36xh5b3pf4

5. **Legibility of Light and Ultra-Light Fonts: Eyetracking Study** (2016). A preliminary study reported lower legibility for light/ultra-light fonts than regular/bold weights across tested contrast and polarity conditions. This reinforces avoiding thin weights for small interface copy.
   - https://scispace.com/papers/legibility-of-light-and-ultra-light-fonts-eyetracking-study-1kyg018z0j

These studies are not evidence that “glassmorphism is always usable.” Their value is narrower: background complexity, opacity, type weight, and information density affect visual search and legibility. FolioVault should verify the proposed treatment with its own real screens and representative devices.

---

## 12. Asset licensing policy for future natural-scene assets

Potential sources to evaluate include Unsplash and Pexels, subject to checking the exact photo page and relevant license at download time.

- Unsplash License: https://unsplash.com/license
- Unsplash guidance on depicted people/brands/other rights: https://help.unsplash.com/en/articles/2646379-what-if-there-s-a-brand-or-identifiable-person-that-i-download
- Pexels License: https://www.pexels.com/legal-pages/license/

Do not ship an image solely because a platform says images are generally free for commercial use. Verify the exact image, any visible logos/brands/people/artworks, and restrictions. Save creator, source, license, date, and any required attribution in the asset manifest.

---

## 13. Design decisions to carry into the new UI work

These decisions are normative for the next design stage:

1. **Historical colour-mode proposal only:** the earlier Light-Mode-only direction is superseded by the user's 12 December 2026 clarification that Liquid Glass is the Mother Theme; colour mode is independent.
2. **Zero reuse of previous visual implementation:** previous screens, compositions, styling, component appearance, and navigation layout are not a design foundation. Preserve only necessary non-visual logic and security/API contracts.
3. **Glass has a hierarchy:** G1 functional full glass, G2 transient acrylic, G3 stable tinted content surfaces, G4 calm PDF reading canvas.
4. **No blanket blur:** choose blur by task, background complexity, readability, and device capability.
5. **No glass-on-glass stacks** as a routine pattern.
6. **Natural photography remains subordinate** to navigation, document titles, controls, and reading content.
7. **Digital vault only:** pearl/opal/glass architecture, pale structural materials, luminous segmented aperture; reject traditional black/iron bank-safe styling.
8. **No fake server content:** actual folders and documents appear only from real authorized state.
9. **Phone/foldable/tablet are distinct compositions** selected by available window size and posture.
10. **Performance and comfort outrank decorative effects.**
11. **Keep screen purposes obvious:** a calm, well-organized interface with clear action priority and readable content.
12. **Research and design records remain separate from implementation:** this file records decisions; implementation should reference it rather than alter the research findings retroactively without a new decision note.

---

## 14. Required review before UI implementation

The design stage should produce and review these artifacts before any source implementation:

- Light Glass token sheet: color roles, typography, spacing, elevation, border, material roles G0–G4, motion tokens.
- Background treatment sheet: each authentic photo, focal crop per window class, overlay/tint variant, license record, and text-safe regions.
- Digital-vault visual sheet: front/side/three-quarter silhouette, base/plinth, material palette, aperture behavior, authorization state mapping, reduced-motion alternative.
- Screen material map: every Owner and Recipient screen with its G0–G4 selection and rationale.
- Adaptive composition sheet: compact, medium, expanded, foldable posture, landscape, and large-text examples.
- Accessibility review matrix: contrast on composited surfaces, touch targets, text scaling, focus, semantics, reduced motion.
- Performance budget: asset sizes, blur boundaries, layered-surface count, animation scope, and lower-end device validation plan.

Only after these decisions are reviewed against the two approved reference boards should the full client UI rebuild begin.

---

## 15. Primary references

### Apple
- [Human Interface Guidelines — Materials](https://developer.apple.com/design/human-interface-guidelines/materials)
- [WWDC25 — Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/)
- [Adopting Liquid Glass](https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass)
- [Human Interface Guidelines — Typography](https://developer.apple.com/design/human-interface-guidelines/typography)

### Microsoft Fluent 2
- [Fluent 2 — Material](https://fluent2.microsoft.design/material)
- [Fluent 2 — Elevation](https://fluent2.microsoft.design/elevation)
- [Fluent 2 — Typography](https://fluent2.microsoft.design/typography)
- [Microsoft Learn — Materials in Windows apps](https://learn.microsoft.com/en-us/windows/apps/design/signature-experiences/materials)

### KDE, COSMIC, and GNOME
- [KDE Human Interface Guidelines](https://develop.kde.org/hig/)
- [KDE — Layout and navigation](https://develop.kde.org/hig/layout_and_nav/)
- [System76 COSMIC](https://system76.com/cosmic)
- [GNOME Human Interface Guidelines](https://developer.gnome.org/hig/)
- [GNOME — Guidelines](https://developer.gnome.org/hig/guidelines.html)
- [GNOME — Navigation](https://developer.gnome.org/hig/guidelines/navigation.html)

### Android and accessibility
- [Android — Use window size classes](https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes)
- [Android — Get started with adaptive apps](https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps)
- [Android Compose — Blurring in Compose](https://developer.android.com/develop/ui/compose/graphics/blur/overview)
- [Android Compose — Performance](https://developer.android.com/develop/ui/compose/performance)
- [Android Compose — Animation quick guide](https://developer.android.com/develop/ui/compose/animation/quick-guide)
- [Android — Touch target size](https://support.google.com/accessibility/android/answer/7101858)
- [W3C — WCAG 2.2](https://www.w3.org/TR/WCAG22/)

---

**End of research brief.**  
**Implementation status:** Not started by this research task.  
**Backend/source changes:** None.

---

## 15. User-approved visual reference — Blue Cube / Lightweight 3D Glass Vault

**Decision status:** Approved visual direction, 2026-12-04.

The user explicitly approved the futuristic blue-cube and glass-vault imagery shown during the design discussion and asked to keep that direction. Treat this as a high-priority visual reference for the new vault experience.

### Preserve these characteristics

- A distinctive **blue luminous cube / geometric core** as a recognizable digital-vault motif.
- A lightweight, futuristic glass-vault structure surrounding or framing the core.
- Clearly visible 3D depth, perspective, layered geometry, and spatial composition.
- Translucent glass, frosted edges, subtle refraction, controlled reflections, and soft internal illumination.
- Pearl-white / silver / cool-neutral architectural materials with restrained blue or cyan light.
- Elegant proportions and clean negative space; the vault must not feel bulky or visually oppressive.
- Calm natural atmosphere may appear behind or around the structure, without competing with the cube or interface.

### Do not reinterpret it as

- A traditional bank safe, black iron strongbox, bunker door, or heavy industrial vault.
- A dark, intimidating, military, or horror-like environment.
- A generic blue glowing cube with no surrounding architectural design.
- A decorative 3D scene that compromises navigation, readability, or device performance.

### Application to FolioVault

Use the blue cube / glass vault as the signature visual anchor for the onboarding and authorization experience. Build the experience around a coherent spatial sequence: distant appearance, gradual camera approach, full-screen presence, authenticated activation, and a refined opening/reveal. The actual folders and documents revealed must come from authorized application data; never fabricate vault contents.

The motif may be echoed subtly in loading, authorization feedback, and brand details, but should not be repeated as a distracting decoration throughout every screen.

### Asset and implementation rule

The internet imagery shown in the design discussion is an **approved visual reference**, not automatically a reusable production asset. Before bundling an exact image, verify its source, license, resolution, and permitted use. Prefer a newly implemented 3D scene or properly licensed assets that faithfully preserve the approved visual characteristics. Do not claim an image has been saved into the repository unless the actual asset file has been obtained and committed.

### Acceptance check

The resulting vault should immediately read as a **lightweight futuristic digital glass vault with a blue geometric core and real 3D depth**. If it reads as a traditional heavy black safe, the design is incorrect.


---

## 16. Repository-aware implementation research (2026-12-04)

This section records a fresh inspection of the current `main` branch at commit `113434384ee078ff95e33bf9a8d4f25c973f33d9`. It supplements the visual research with implementation constraints; it does not authorize changing the backend, security model, or Gradle toolchain.

### 16.1 Verified Android project baseline

The repository currently contains a native Kotlin / Jetpack Compose Android module.

| Area | Current repository evidence | Consequence for redesign |
|---|---|---|
| Android module | `app/`; Compose enabled | Rebuild the presentation layer in Compose; no framework migration is needed. |
| Package / application identity | Namespace `com.example`; application ID `com.aistudio.foliovault.x7m4k9` | Do not casually rename either during visual redesign; identity and update compatibility are separate from screen styling. |
| SDK | minSdk 24; compile SDK 36, minor API 1; target SDK 36 | New rendering dependencies must be checked against this exact baseline. |
| Build toolchain | AGP 9.1.1; Kotlin 2.4.21; Java source/target 11 | Do not silently raise AGP, SDK, Kotlin, or JVM target to satisfy a visual effect. |
| Compose libraries | Compose BOM 2024.09.00, Material 3, Navigation Compose; Coil Compose 2.7.0 | Re-check actual artifact compatibility before adding newer adaptive or rendering libraries. |
| Existing UI entry points | `MainActivity.kt`, `ActivationScreen.kt`, `DocumentVaultScreen.kt`, `OwnerConsoleScreen.kt`, `ProtectedPageViewerScreen.kt`, `CommonComponents.kt`, and `ui/theme/*` | These are presentation code and are not a visual foundation under the zero-reuse decision. |
| Existing state / logic | `OwnerViewModel.kt`, `RecipientViewModel.kt`, `VaultRepository.kt`, `FolioVaultApi.kt`, `ApiModels.kt`, and `security/*` | Preserve and adapt through explicit interfaces; do not replace business or security behavior with UI mock state. |

### 16.2 3D vault rendering feasibility

The current SceneView documentation describes a maintained, stable Android Jetpack Compose integration using Filament and standard glTF/GLB models, under Apache-2.0. This makes it a technically relevant candidate for a genuine 3D blue-cube / glass-vault scene.

However, the current SceneView Android quick-start requirements list compileSdk 37, AGP 9.4.0+, and JVM target 21. The FolioVault repository currently uses compileSdk 36 (minor API 1), AGP 9.1.1, and Java target 11. Therefore:

- Do **not** add the current SceneView artifact directly to the app module under the present toolchain.
- Do **not** upgrade the Android build toolchain as an incidental design change.
- During the implementation-design gate, compare a deliberate toolchain upgrade against a pre-rendered, properly licensed 3D sequence and a lightweight native Compose treatment.
- The chosen option must preserve the approved cube's real spatial depth and lightweight glass architecture, while supporting a reduced-motion path and avoiding continuous rendering when the vault is not visible.

Primary source: [SceneView Android documentation and compatibility requirements](https://github.com/SceneView/sceneview).

### 16.3 Glass rendering constraint in Jetpack Compose

Android's Compose blur documentation explicitly distinguishes surface/layer blur from backdrop blur: `Modifier.blur` blurs the content drawn by the composable itself, not arbitrary pixels behind that composable.

Implementation consequence:

- Do not describe a `Modifier.blur` layer as true backdrop blur.
- Do not build a fragile screenshot-copying or repeated off-screen blur pipeline simply to imitate a system material.
- Prefer a tinted translucent surface, gradient tint, controlled edge highlight, and subtle shadow as the default glass construction.
- If a real backdrop effect is later required, isolate it to a small number of bounded surfaces and verify API support, GPU cost, clipping, scrolling behavior, and fallback behavior before adoption.

Primary source: [Android Developers — Blurring in Compose](https://developer.android.com/develop/ui/compose/graphics/blur/overview).

### 16.4 Adaptive composition and accessibility constraints

Android's adaptive-app guidance bases layout decisions on the app window's available dimensions and window size classes, not a hard-coded device category. The Compose Material 3 Adaptive library documents navigation changes and list-detail / supporting-pane patterns for larger windows.

Implementation consequence:

- Compact windows: focused single-pane flows and reachable primary navigation.
- Medium windows: use available width deliberately; do not simply stretch phone cards.
- Expanded windows: use a meaningful list-detail or supporting-pane composition where the task benefits from it.
- Re-evaluate layout when the app window changes, including fold/unfold, rotation, split-screen, and desktop windowing.
- Custom interactive controls must maintain at least 48dp touch targets; text scaling, semantics, focus, and contrast remain part of acceptance.

Primary sources:
- [Android Developers — Build adaptive apps](https://developer.android.com/develop/ui/compose/build-adaptive-apps)
- [Android Developers — Adaptive navigation](https://developer.android.com/develop/adaptive-apps/guides/build-adaptive-navigation)
- [Android Developers — Accessibility in Jetpack Compose](https://developer.android.com/codelabs/jetpack-compose-accessibility)

### 16.5 Product/API boundary discovered in the current repository

The current Android API interface and FastAPI routes cover health, recipient activation, challenge/token exchange, document metadata/page access, Owner authentication/session controls, Owner PDF upload/listing, activation-code issuance, document enable/disable, device revocation, and an Owner storage check.

The inspected API surface does **not** currently expose folder CRUD, chat threads/messages, inbox operations, or a synchronized Owner profile-image endpoint. Those capabilities must not be represented as live server-backed features or filled with invented data. Any future implementation must either:
1. remain explicitly local-only and communicate that limitation, or
2. wait for separately approved backend/API work.

This redesign must not silently expand backend scope.

### 16.6 Non-negotiable functional invariants for the presentation rebuild

The visual layer may be replaced, but the following existing behavior remains authoritative:

- Owner session token and Recipient access tokens remain memory-only; do not persist them in UI state, saved state, logs, or screenshots.
- Recipient device bindings remain encrypted at rest using the Android Keystore-backed binding store.
- Per-request proof-of-possession signing and device-bound authorization remain in the repository/security layer.
- The server remains the authority for activation, document access, device revocation, and Owner session validity.
- The protected PDF viewer continues to use server-rendered watermarked page images; no PDF bytes, decryption keys, client-side PDF renderer, or temporary PDF files are introduced on Android.
- `FLAG_SECURE` remains enforced while the protected viewer is active and is not exposed as a user-toggleable preference.
- On backgrounding or focus loss, the viewer must veil and release the in-memory page bitmap as the existing lifecycle/state contract requires.
- No UI may claim that removing a local binding revokes the server-side device authorization.

These are functional and security invariants, not visual components to reuse.



---

## 17. User-confirmed dual visual language — Opalescent Shell + Blue System Core (2026-12-05)

This section records the user's latest clarification and is additive. It does **not** replace or weaken the cross-platform research in Sections 2–4 and 15–16. The Apple macOS, Windows 11 / Fluent, KDE Plasma, System76 COSMIC, GNOME, Android/Compose, and WCAG findings remain active design inputs.

### 17.1 Reference 2 — primary surface, material, and colour language

The user prefers the second reference most for its overall theme. It is a pearlescent, translucent safe-like object with a soft, creamy appearance and pastel optical colour.

Use this material vocabulary:

- **Milky opalescent glass:** translucent rather than fully clear, with a soft milky body.
- **Frosted / diffused transparency:** underlying forms remain perceptible through controlled blur and diffusion.
- **Creamy translucent texture:** smooth, soft, almost ceramic-like visual body; avoid a hard, cold, razor-clear glass appearance.
- **Pearlescent finish:** gentle pink, lavender, cyan, and pearl-white colour travel across the surface.
- **Soft iridescence:** subtle rainbow shifts and edge chromatic highlights, not strong oil-slick saturation.
- **Diffused internal illumination:** broad, gentle light gradients rather than sharp neon hotspots.
- **Refined optical edges:** thin luminous rims, subtle refraction, restrained reflections, and soft shadows.
- **Pastel metallic accents:** pink/chrome locking details can inform small brand accents, but must not turn the entire product UI pink or decorative.

**Canonical shorthand:** *Milky Opal Glass + Pearlescent Frosted Acrylic + Soft Iridescence.*

This is the primary reference for the app's surface character, palette, translucent material treatment, and overall premium softness. Translate it into the G1/G2/G3 hierarchy rather than applying blur indiscriminately. Dense information and PDF reading still follow the existing G3/G4 rules.

### 17.2 Reference 1 — system-core identity

The first reference is a distinct technology motif: a transparent blue cube containing intricate illuminated circuit-board and computational layers, held within a clean pale geometric enclosure.

The user compares its impression to the central system core in the film *Ra.One*. This is a visual analogy for a powerful, recognizable computational heart—not a request to reproduce film imagery or protected designs.

Preserve these characteristics:

- a clearly recognizable blue crystalline / transparent cube;
- visible internal electronic and computational architecture;
- fine illuminated circuit traces and layered component geometry;
- controlled cobalt, electric-blue, and cyan illumination;
- a pale, clean, geometric outer structure;
- real perspective, depth, and carefully composed spatial layers;
- a focused central object that reads as the system's core, not as a generic glowing cube.

**Canonical shorthand:** *Blue Crystalline Computational Core.*

Use this primarily for the vault's central core, activation/reveal sequence, and selected system-identity moments. Keep it visually distinct from the opalescent outer material.

### 17.3 How the two references combine

The approved FolioVault identity has two complementary layers:

1. **Outer world / interface material:** Reference 2 — creamy milky-opal translucency, pearlescent pastel reflections, frosted diffusion, and soft iridescence.
2. **Inner technology / system identity:** Reference 1 — a blue crystalline computational core with intricate luminous circuitry and precise geometric depth.

The intended result is a **soft, luxurious opalescent environment surrounding a powerful blue digital core**. Do not average the two references into one indistinct style:

- The entire interface must not become a blue circuit-board aesthetic.
- The central system core must not become a pink decorative safe.
- The outer UI should remain calm, legible, and task-focused.
- The blue core should be used as a deliberate signature focal point, not repeated as decoration on every screen.

### 17.4 Cross-platform research remains mandatory

The visual synthesis must continue to use the existing platform research:

- **macOS / Liquid Glass:** functional control layers distinct from content; avoid glass-on-glass stacking.
- **Windows 11 / Fluent 2:** transient frosted Acrylic versus durable Mica-like tinted base surfaces; use elevation and consistent light direction.
- **KDE Plasma:** workflow grouping, clear hierarchy, useful action priority, and spacing rather than excessive cards.
- **System76 COSMIC:** modularity, coherent theming, workspace awareness, performance, and readable defaults.
- **GNOME HIG:** clear screen subject, digestible content, simple predictable navigation, and shallow hierarchy.
- **Android / Jetpack Compose:** adaptive layouts based on available window size and posture; implement with Compose-compatible, measured rendering effects.
- **W3C WCAG 2.2:** maintain contrast, readable type, keyboard/focus behavior where relevant, accessible controls, and reduced-motion support.

These are design principles to adapt—not visual templates to copy. FolioVault remains a native Android product with its own identity.

### 17.5 Implementation and acceptance consequences

- Apply the opalescent material language consistently across launch/onboarding, vault chrome, navigation, selected floating controls, and carefully chosen surfaces.
- Preserve G3 stable tinted surfaces for dense lists, file metadata, forms, chat content, and settings; preserve G4 matte PDF reading.
- Use real backdrop blur only where technically supported and bounded. Compose's ordinary layer blur must not be described as backdrop blur.
- Use the blue core as the central vault focal point, with geometry and lighting that remain understandable at phone size.
- Keep server-authorized state as the sole trigger for successful unlock/reveal; no animation may imply authorization before the server confirms it.
- Keep natural scenery as a separate atmospheric layer, using authentic, properly licensed photography as already specified in Section 5.
- Do not substitute generated images for the two supplied references or for the required authentic natural-scene photographs.
- Preserve adaptive compact/medium/expanded layouts, reduced-motion alternatives, accessibility, and lower-end-device performance budgets.

### 17.6 User-facing descriptions to preserve

**Reference 2:** “Transparent but blurred, with colours and a creamy texture.” Design terminology: “milky opalescent glass, frosted translucent acrylic, creamy diffusion, pearlescent finish, and soft iridescence.”

**Reference 1:** “Like a system core, like the one in the Ra.One movie.” Design terminology: “blue crystalline computational core, transparent electronic cube, illuminated circuitry, layered internal architecture, and precise 3D depth.”

**Combined identity:** “A luxurious, soft opalescent world on the outside, with a powerful blue technological core at its centre.”

---

**Change note — 2026-12-05:** Added the user's explicit distinction between the second reference as the preferred surface/theme language and the first reference as the computational-core motif. Existing cross-platform research, material hierarchy, natural-photography requirements, adaptive-layout constraints, and security invariants remain in force.

---

## 18. Explicit Pop!_OS / COSMIC platform note (2026-12-05)

Pop!_OS is explicitly included in the cross-platform reference set. The relevant desktop interface layer is COSMIC: System76's official documentation states that Pop!_OS 24.04 ships with COSMIC by default, and the official Pop!_OS 26.04 release page lists a frosted-glass effect among the COSMIC features.

Design interpretation for FolioVault:
- Treat Pop!_OS and COSMIC as related but distinct references: Pop!_OS is the operating system/distribution; COSMIC is its desktop environment.
- Retain the already documented COSMIC principles: modular panels/applets, workspace awareness, coherent theming, personalization, performance and readable defaults.
- The newly documented COSMIC frosted-glass capability is additional context for the material research, not a reason to copy desktop panel chrome or apply blur to all mobile content.
- Adapt only the useful principles to FolioVault's native Android task flows, preserving the G0–G4 hierarchy, content readability and adaptive window behavior.

Official sources:
- System76 Support — Change Desktop Environment (Pop!_OS 24.04): https://support.system76.com/support/desktop-environment
- System76 Support — Pop!_OS Basics: https://support.system76.com/support/pop-basics/
- System76 — Download Pop!_OS (26.04 release notes and COSMIC features): https://system76.com/download-pop/

**Change note:** This explicit Pop!_OS note supplements the earlier COSMIC row in the OS research matrix; it does not replace the macOS, Windows 11 / Fluent, KDE Plasma, GNOME, Android/Compose or WCAG findings.


## 12 December 2026 — user clarification: Liquid Glass is the Mother Theme

The user explicitly clarified that **Liquid Glass is the Mother Theme**. Do not treat Light Mode as the theme, primary design identity or a separate priority. Colour mode and material identity are separate concerns; this clarification does not silently select a new colour-mode implementation.

### Cross-OS synthesis for FolioVault

| Platform | Verified principle | FolioVault application | Do not copy |
|---|---|---|---|
| Apple Liquid Glass | A distinct functional layer for navigation and controls; preserve content clarity and avoid indiscriminate glass. | Floating navigation, selected controls, transient interaction chrome; stable content underneath. | Blanket blur over lists, messages or PDF pages. |
| Windows Fluent 2 | Solid, Acrylic, Mica and Smoke have different roles; Acrylic suits transient surfaces, Mica durable base layers, Smoke blocking overlays. | Acrylic-like bounded menus/popovers; stable tinted content base; clear modal dimming. | Treating every permanent content panel as translucent acrylic. |
| KDE Plasma | Simple by default, powerful when needed; task-focused organization and predictable workflows. | Group document, folder and security actions by task; expose advanced controls progressively. | Desktop panel metaphors and excessive settings density on phones. |
| System76 COSMIC / Pop!_OS | Modular workspace, coherent theming, keyboard productivity and configurable work areas. | Tablet/expanded workspace grouping, predictable keyboard support and modular panels where they improve document management. | Recreating a desktop environment or adding unnecessary multi-window complexity to compact screens. |
| GNOME | Constrained-first adaptive design, progressive disclosure, clear view purpose and accessibility. | Design from compact windows upward; retain one clear task focus and avoid multiplying panes. | Sparse layouts that hide core actions. |
| Android | Window-size and height classes, posture-aware layouts, resizable windows and input beyond touch. | Adapt from actual app-window bounds and fold posture; compact navigation vs list/detail panes; consider short-height constraints. | Device-name `isTablet` branching or assuming one fixed orientation. |

### Material architecture

1. **Liquid Glass (Mother Theme):** the cross-app interaction/material language for navigation, floating controls, selected states and bounded transient surfaces. Neutral optical character; do not inherit Milky Opal's pink/lavender/cyan pearlescence.
2. **Milky Opal:** separate vault-shell material only; creamy frosted diffusion and restrained opalescent reflections.
3. **FAV Natural-Scene Gradient:** separate nature/photo composition inspired by `RefImg/fav.jpeg`; preserve the visible scene while a localized, scene-matched gradient fades into it. It is not a material variant.
4. **Blue System Core:** separate crystalline computational identity.
5. **Content and Reader:** stable, legible surfaces; protected PDF pixels remain matte and unmodified.

### Implementation honesty

The active navigation primitives are `LiquidGlassNavigationSurface` and `LiquidGlassNavigationItem`. The navigation surface now uses Haze 2.2.0 source-backed Glass (`haze` + `haze-glass`), with `HazeInput.Sources`, `ClearWhenUnavailable`, `GlassStyle.regular`, and the balanced default performance mode. The root Haze source captures only the atmospheric/photo/route-gradient background; PDF pages, document text, message bodies and report content are not sources. The material also has restrained neutral reflections and small stylized droplet-like specular accents. This provides source-backed blur/refraction on supported Android paths, with documented fallbacks; it does not claim pixel parity with Apple or physically simulated water droplets. Build, rendered appearance, API fallback and performance remain under active Gate 3 validation following the user's 12 December 2026 authorization.

### Additional research sources

- Apple Liquid Glass and material roles: https://developer.apple.com/documentation/TechnologyOverviews/liquid-glass and https://developer.apple.com/design/human-interface-guidelines/materials
- Microsoft Fluent 2 material roles: https://fluent2.microsoft.design/material
- KDE HIG: https://develop.kde.org/hig/
- GNOME HIG and adaptive guidance: https://developer.gnome.org/hig/ and https://developer.gnome.org/hig/guidelines/adaptive.html
- Android adaptive app/window-size guidance: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes and https://developer.android.com/develop/adaptive-apps/guides/adaptive-dos-and-donts
- System76 COSMIC overview: https://system76.com/cosmic

Research distinction: the platform principles above are documented guidance; the FolioVault applications are design interpretations, not claims that FolioVault is a native implementation of any referenced OS.


## 12 December 2026 — Haze-backed Liquid Glass source implementation

The project now declares Haze 2.2.0 core and Glass artifacts in the version catalog and app dependencies. This is the selected implementation for the Liquid Glass Mother Theme, because Android Compose Modifier.blur is an own-content layer blur rather than backdrop blur. Haze's source-backed input was chosen instead of its experimental Android 17 native window-backdrop path.

The active Root marks only the background atmosphere/photo/route-gradient layer as a Haze source. Navigation and functional message headers consume that source with ClearWhenUnavailable retention; content cards and message bubbles use StableSurface. Do not mark protected PDF pages, messages or document content as Haze sources. Glass remains limited to navigation/control chrome, not dense lists.

Haze 2.2.0 is stable, supports the project's minSdk 24 floor, and documents a 37.1+ compile SDK requirement; current project declarations are minSdk 24 and compileSdk 37.2. The project currently uses Kotlin 2.4.21 and Compose BOM 2026.09.00. Exact Haze/Compose BOM binary compatibility is not confirmed until the authorized build gate. Use HazePerformanceMode.Default (Balanced) until later performance measurements. Haze Glass is not an Apple pixel-parity guarantee; older Android paths may use scrim or approximate blur and can omit refraction. See docs/ui-research/FOLIOVAULT_LIQUID_GLASS_CROSS_OS_MATERIAL_RESEARCH_2026-12-12.md for the full source matrix and acceptance plan.
