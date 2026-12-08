# FolioVault — Cross-OS Light Experience Research Refresh

**Research date:** 2026-12-08  
**Repository:** `shadman122001/foliovault-backend`  
**Work branch:** `rebuild/zero-based-light-glass-2026-12-08`  
**Status:** Primary-source research refresh recorded; not a claim that the complete research gate, UI implementation, visual acceptance, build, or device acceptance has passed.

## 1. Evidence and authority

The governing product decisions remain the user's three source files and explicit later instructions. This note supplements them; it does not supersede them.

- **User requirements:** Light Mode only; Premium Light Glass × Natural Atmosphere; no reuse of the rejected UI; one role experience at a time; preserve API, backend, authentication, cryptographic, device-binding and storage behavior; phones, foldables, tablets, landscape, resizing and large text; complete Owner + Recipient + protected Reader + Vault + Lamp; no tests/build/CI/APK before the entire UI redesign is implemented.
- **Official platform guidance:** summarized below with links to the source owner.
- **FolioVault decisions:** application-specific translations of those principles, not claims that FolioVault is an Apple, Microsoft, KDE, GNOME, COSMIC or Material application.
- **Pending evidence:** full reference archive analysis, exact missing portions of the truncated master TXT, source-to-capability map, implementation, rendered comparisons, accessibility/performance measurements and device verification remain separate tasks.

The stored `Pasted text(2).txt` ends at line 530 with a context-window truncation notice. Its visible requirements are binding; missing material must not be invented. The 29-image `refimg.zip` is reference material, not a production asset license.

## 2. Primary-source research matrix

| System | Verified guidance | FolioVault application | Do not copy / constraints |
|---|---|---|---|
| Apple Liquid Glass | Apple separates a functional Liquid Glass layer for navigation and controls from standard materials in the content layer. It advises sparing use and preserving legibility. [Apple HIG — Materials](https://developer.apple.com/design/human-interface-guidelines/materials) | Reserve the signature opalescent glass for navigation, high-level controls and bounded interactive layers. Keep lists, forms, chat, metadata and PDF pages stable and readable. | Do not cover dense content or PDF pages in glass; do not imply Android provides native Apple Liquid Glass. |
| Microsoft Fluent 2 | Fluent defines Solid, Acrylic, Mica and Smoke as different material roles. Acrylic is a translucent frosted material for transient light-dismiss surfaces; Mica is an opaque subtly tinted base; Smoke dims beneath blocking UI. [Fluent 2 — Material](https://fluent2.microsoft.design/material) | Use durable porcelain/pearl content surfaces, restrained acrylic-like menus/popovers, and a clear dimming veil for blocking confirmation. | Do not turn every card into Acrylic or imitate Windows desktop chrome. |
| KDE Plasma / Kirigami | KDE HIG presents design principles, common workflows, layout/navigation, content, input and accessibility. Kirigami describes convergent apps that adapt between touch-first mobile and desktop mouse/keyboard use, and provides reusable layouts, lists, cards and page patterns. [KDE HIG](https://develop.kde.org/hig/) · [Kirigami](https://develop.kde.org/frameworks/kirigami/) · [Kirigami layouts/lists/cards](https://develop.kde.org/docs/getting-started/kirigami/introduction-listviews/) | Apply task-focused grouping, simple-by-default navigation, progressive disclosure and list/detail patterns that scale. | Do not reproduce Plasma panels or desktop widgets inside Android. |
| System76 COSMIC / Pop!_OS | System76 describes COSMIC as modular, customizable and themeable; its public source repository is the primary implementation reference. [System76 COSMIC](https://system76.com/cosmic) · [COSMIC source](https://github.com/pop-os/cosmic-epoch) | Borrow coherent theming, modular workspace organization and efficient expanded-window workflows, particularly for tablet library/document management. | The reviewed public sources do not establish a standalone Android-style COSMIC HIG; treat detailed UI interpretations as engineering analysis, not official rules. Do not port its desktop shell. |
| GNOME | GNOME recommends designing from the most constrained window, maintaining functionality across sizes, avoiding excessive panes, using scalable list patterns and applying breakpoints based on available space. [GNOME HIG — Adaptive](https://developer.gnome.org/hig/guidelines/adaptive.html) | Start from compact phone; scale to a focused list/detail tablet layout; maintain comfortable content widths and avoid narrow multi-pane clutter. | Do not assume a large physical device always has a large app window. |
| Android adaptive apps | Android recommends resizable windows, window-size classes, fold posture awareness, and Compose adaptive patterns such as navigation suite and list-detail scaffolds. [Adaptive do's and don'ts](https://developer.android.com/develop/adaptive-apps/guides/adaptive-dos-and-donts) · [Get started](https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps) · [Window size classes](https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes) | Drive layout from the current app window and posture, not device labels. Compact: one primary pane; medium: contextual navigation/detail; expanded: useful list/detail or supporting pane. Re-evaluate on resize, rotation and fold/unfold. | Do not lock orientation, hard-code tablet detection or assume the full physical display belongs to the app. |
| Android Compose motion | Compose recommends choosing APIs by state transition, using springs for interruptible natural movement, sequential Animatable operations for ordered sequences, and draw-phase/lambda modifiers to reduce work. [Compose animation quick guide](https://developer.android.com/develop/ui/compose/animation/quick-guide) | Use motion only to communicate hierarchy, navigation, vault state and feedback. Keep the vault sequence state-driven; make Reader Lamp and illumination derive from one state machine; prefer transform/draw work over repeated layout where possible. | Avoid decorative infinite animation, unbounded per-list-item effects, or motion that signals authorization before server state confirms it. Respect reduced-motion settings. |
| Android accessibility / WCAG | Android recommends at least 48dp touch targets for touch UI and appropriate semantics for custom controls. [Android accessibility](https://developer.android.com/guide/topics/ui/accessibility/apps) · WCAG 2.2 defines measurable contrast, focus, target-size and text-spacing criteria. [WCAG 2.2](https://www.w3.org/TR/WCAG22/) | Build semantic controls, TalkBack labels/state, logical focus order, keyboard access, scalable text, contrast-safe glass overlays and large touch targets into the component contract. | A visually translucent surface is not acceptable if contrast, focus visibility or content remains dependent on background photography. |

## 3. FolioVault design decisions

### 3.1 Approved visual identity

- **Light Mode only.**
- **Outer environment — Milky Opalescent Vault:** creamy/milky pearl, frosted acrylic, soft diffusion, restrained pink/lavender/cyan iridescence and delicate edge highlights.
- **Inner technology — Blue System Core:** transparent blue crystalline geometry, layered engineered forms and restrained illuminated circuit detail.
- **Natural atmosphere:** real, properly licensed foggy forest, mountain, lake and soft-daylight photography blended with subtle gradients; imagery supports atmosphere, never competes with controls or information.
- **No neon, clutter, excessive blur, blanket glass, or AI-generated production photography.**
- User reference `favimg.jpg`/FAV direction is a combined nature + gradient + glass atmosphere. The saved Milky Opalescent Vault and Blue System Core references remain separate identity anchors.

### 3.2 Semantic material hierarchy

| Token | Meaning | Permitted use |
|---|---|---|
| G0 | Atmospheric background | Welcome/onboarding and restrained workspace ambience; gradient fallback always available |
| G1 | Signature functional glass | Navigation, selected high-level controls, authorization layer and small Reader control group |
| G2 | Transient acrylic-like layer | Menus, popovers, short action surfaces and dialogs |
| G3 | Stable information surface | Lists, documents, metadata, forms, chat, profile, settings and security |
| G4 | Matte reading surface | Protected PDF canvas and page pixels; no scenery, reflection, blur or glass overlay |

Compose `Modifier.blur` blurs the composable's own layer; it is not automatically a live backdrop blur of the content behind it. Static edge sheen must not be represented as physically simulated refraction.

### 3.3 Product and navigation architecture

- A single active workspace: Owner **or** Recipient, never both visible simultaneously.
- Shared entry sequence: server connection stage → welcome/role choice → server-backed authorization/activation → vault reveal.
- Owner surface: overview, documents/folders, upload, device/security/session controls, activity/renewal, chat and profile.
- Recipient surface: home, assigned library/folder, document detail, renewal/unlink, chat and device profile.
- Reader: server-prepared protected PDF, real preparation progress, continuous vertical reading, zoom/tap controls and privacy lifecycle.
- Reader Lamp: one coordinated state model for lamp body, suspension, light and page illumination; no independent decorative state.
- Only render capabilities backed by current DTO/API/ViewModel/backend contracts. Missing remote capabilities must be labelled as unavailable or kept out of the product UI, never simulated with fake data.

### 3.4 Adaptive behavior

Use current app-window width/height and fold posture:
- **Compact:** one task surface at a time; compact navigation; full-screen details.
- **Medium:** contextual navigation and one useful secondary pane where it improves the task.
- **Expanded:** stable navigation rail/sidebar and list-detail composition; keep content widths bounded.
- **Book/tabletop posture:** respect separating hinges and posture; do not place critical controls or document content in occluded regions.
- **Landscape / short height / large font:** preserve task completion through scroll, reflow and progressive disclosure rather than clipping or forcing a fixed composition.

### 3.5 Motion and performance

- Motion communicates state and direction; no animation may imply access before the authoritative ViewModel/server state confirms it.
- Vault sequence is staged and interruptible; reduced motion snaps to the correct final state.
- Reader Lamp and illumination are driven by a single state source.
- Prefer spring transitions for interruptible feedback; use explicit tween/keyframe only where timing is semantically required.
- Avoid unnecessary recomposition/layout during animation; use draw-phase or lambda modifier paths when appropriate.
- Background photography is static and bounded; PDF reading excludes atmospheric images.

## 4. Implementation constraints and sequencing

1. Map screens and states to current API/DTO/Repository/ViewModel/backend capabilities before connecting controls.
2. Create a new presentation package and new navigation/composition/components. Do not copy prior composables, screen layouts, navigation hierarchy or visual primitives.
3. Preserve existing ViewModels, API contracts, repositories, DTOs, authentication, cryptography, secure storage, device binding, privacy veil and FLAG_SECURE behavior unless a verified defect requires a separately documented change.
4. Complete all Owner, Recipient, Vault, Reader, Lamp, responsive and state coverage before any build, lint, tests, CI or APK.
5. After UI completion, perform visual/accessibility/responsiveness review; then proceed with API/backend integration, section-wise verification, full regression/CI, scoped authorized security assessment and release gates.
6. No production deployment or destructive change to `main` without the user's explicit approval. Work is isolated on the rebuild branch.

## 5. Gate status and unresolved evidence

- This document records a fresh primary-source research pass and the resulting FolioVault design decisions.
- **Not yet evidenced by this note:** full inspection of all 29 reference images and their source/licensing; complete master TXT beyond its stored truncation; full capability map; implementation; rendered UI comparison; build/test/CI; performance/accessibility runs; professional security assessment; APK installation; physical-device acceptance.
- The current repository's `main` head observed on 2026-12-08 is `0a725c339863fe0894871da14d546380b64aba87`. The repository is private and the account has push/admin permission.
- The current tree contains `MainActivity.kt` wired to `com.example.ui.experience.FolioVaultExperienceRoot`, plus a large `ui/experience` presentation tree. This confirms a UI implementation is present in source; it does not establish that it is the user's accepted design. Treat it as rejected presentation until the fresh architecture replaces it.
- The branch was created from `main`; no Gradle build, lint, unit/UI/instrumentation tests, CI, APK build or deployment was run, in accordance with the testing freeze.

## 6. Sources

1. Apple Developer — Materials: https://developer.apple.com/design/human-interface-guidelines/materials
2. Microsoft Fluent 2 — Material: https://fluent2.microsoft.design/material
3. KDE — Human Interface Guidelines: https://develop.kde.org/hig/
4. KDE — Kirigami framework: https://develop.kde.org/frameworks/kirigami/
5. KDE — Layouts, ListViews and Cards: https://develop.kde.org/docs/getting-started/kirigami/introduction-listviews/
6. System76 — COSMIC: https://system76.com/cosmic
7. System76 — COSMIC source: https://github.com/pop-os/cosmic-epoch
8. GNOME — Scaling and Adaptiveness: https://developer.gnome.org/hig/guidelines/adaptive.html
9. Android Developers — Adaptive do's and don'ts: https://developer.android.com/develop/adaptive-apps/guides/adaptive-dos-and-donts
10. Android Developers — Get started with adaptive apps: https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps
11. Android Developers — Window size classes: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
12. Android Developers — Compose animation quick guide: https://developer.android.com/develop/ui/compose/animation/quick-guide
13. Android Developers — Accessibility: https://developer.android.com/guide/topics/ui/accessibility/apps
14. W3C — WCAG 2.2: https://www.w3.org/TR/WCAG22/
