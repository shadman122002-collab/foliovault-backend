# FolioVault — 29-Image Reference Traceability & Cross-OS Matrix

Date: 2026-12-06  
Repository: shadman122001/foliovault-backend, main  
Reviewed baseline: 21885f4772b6f3c88d74775b5257de90eac6df9c

## Authority and interpretation

The user-supplied refimg.zip contains 29 JPEGs. It is a visual-research board, not a production asset pack. Do not copy arbitrary ZIP images into production resources without independently verifying provenance and license. "Applied" below means source-level design influence, not screenshot/device acceptance.

Two distinct approved identities govern the work:
- **Outer environment — Milky Opalescent Vault:** creamy/milky frosted translucent acrylic, soft diffusion, restrained rose/pink, lavender, cyan and subtle spectral reflections, pale ceramic/satin structural details.
- **Inner technology — Blue System Core:** transparent blue crystalline geometry, layered electronic structures, illuminated circuit traces and controlled electric-blue/cyan light.

Historical direction note (superseded 12 December 2026): this matrix originally recorded a Light-Mode-only proposal and pre-Haze material limitations. The controlling Mother Theme is now **Liquid Glass**, with colour mode independent of material identity. Current Android navigation uses Haze 2.2.0 source-backed Glass; do not claim Apple-native pixel parity or place scenery/blur/reflections over protected PDF pages. G0–G4 remains the information/material hierarchy, not a colour-mode rule.

## Per-image traceability

| # | What the image depicts | Principle / target | Source-level disposition |
|---:|---|---|---|
| 01 | Milky opal cube with pink metallic details | Pearl enclosure; Welcome/vault/G1 | Applied in principle in procedural pearl shell and pearlescent G1; not pixel-copied |
| 02 | Blue-lit architectural portal/door | Approach, threshold, reveal | Partially applied through camera approach and hinged portal |
| 03 | Bright circular portal with concentric rings | Luminous threshold and radial geometry | Partially applied through lock/iris rings and diffused light |
| 04 | Transparent blue crystalline cube | Blue System Core | Applied in principle through blue/cyan core and circuit traces |
| 05 | Recessed silver-white passage | Layered pale structure and depth | Partially applied through pearl rails and stepped enclosure |
| 06 | High-key white corridor | Calm transition environment | Partially applied in pale opal scene; not a global wallpaper |
| 07 | Faceted crystalline tower | Geometric precision | Partially applied in core geometry; no decorative facets on content |
| 08 | Symmetric white tunnel | Axial focal point and approach | Partially applied in portal composition/camera approach |
| 09 | Forest desktop workspace (`RefImg/fav.jpeg`) | Nature behind a bounded translucent workspace | Applied as a design principle: Costa Rica rainforest G0 on Owner Overview/Documents and Recipient Home/Library, with route-specific opacity, matching sage/opal gradients and G3 information surfaces; screenshot itself is not shipped |
| 10 | Circular sci-fi vault chamber | Radial security and mechanical depth | Partially applied through lock rings, pins, hinge and fasteners |
| 11 | Blue glass corridor/light shafts | Cool highlights and depth | Partially applied in core lighting only, not global surfaces |
| 12 | Warm orange productivity dashboard | Grouping and scan hierarchy | Principles only; palette and desktop layout not copied |
| 13 | Modular analytics workspace | Workspace grouping | Principles only; Overview uses real API metrics/health, not sample analytics |
| 14 | Light document table | Document rows, metadata and actions | Partially applied in searchable records, G3 surfaces and adaptive grid |
| 15 | Editorial web page with side panel | Editorial spacing and content/action separation | Principles only; web layout not transplanted |
| 16 | Forest-backed frosted login panel with wide, quiet form controls | Owner sign-in / Recipient activation foreground and forest atmosphere | Current user direction: dedicated forest authentication scene on both access routes; source mapping confirmed, rendered fidelity pending |
| 17 | Mountain sunset with floating glass navigation | G0 plus distinct functional glass | Partially applied: alpine Welcome image and signature-glass navigation |
| 18 | Nature-backed multi-screen collage | Consistent system with per-screen atmosphere | Principles applied through scene variants, shared tokens and components |
| 19 | Terraced landscape with login overlay | Natural depth behind readable form | Principles applied; this image is not shipped |
| 20 | Misty forest login card | Forest atmosphere and focused foreground | Forest authentication reference; related to the current Owner sign-in and Recipient activation scene, with a stable light G3 foreground |
| 21 | Misty mountain/forest login panel with centered translucent form | Quiet natural authentication atmosphere and readable controls | Current user direction: dedicated forest authentication scene on both Owner sign-in and Recipient activation; rendered fidelity pending |
| 22 | Outdoor calendar/control panel | Compact bounded controls | Calendar feature intentionally not adopted; no product requirement/API |
| 23 | Misty mountain login panel | Atmospheric depth and readable form | Principles applied through G0 separation and focused access screens |
| 24 | Dark forest/cabin landing page | Editorial atmosphere | Dark palette is a localized reference idea; retain the user's separate cinematic vault contrast without treating it as an application colour-mode policy |
| 25 | Nature macro with circular controls | Compact, reachable control affordances | Principles applied to Lamp/control target sizing; no macro photo behind Reader |
| 26 | Mountain scene with floating control bar | Functional floating controls | Partially applied in G1/G2; no live-backdrop-blur claim |
| 27 | Nordic travel website | Typography and editorial spacing | Principles only; travel content/navigation not copied |
| 28 | Forest with floating translucent media controls | Contextual controls separated from background | Principles applied in G1/G2; no media-player feature added |
| 29 | Mountain audio player | Compact control hierarchy and selected state | Principles only; no audio feature added |

### Reference-board synthesis

01/04 define the two vault identities. 02–08 and 10–11 inform portal structure, radial lock and core lighting. 09 and 17–23 inform natural atmosphere, but only independently licensed images may ship. 12–16 and 25–29 inform hierarchy, document grouping, focused forms and floating controls. 22 and the dark palette of 24 are intentionally not implemented as product features/themes. No mapping above means rendered visual acceptance.

## Cross-OS principles-to-code traceability

| System | Principle | Current code/application | Status |
|---|---|---|---|
| Apple macOS / HIG / Liquid Glass | Controls/navigation are functional layers, separate from content | G1/G2 in `ui/experience/design/FolioVaultExperienceSurfaces.kt`; adaptive navigation scaffold | Partial; not native Apple Liquid Glass, no verified live backdrop blur |
| Windows 11 / Fluent 2 | Transient Acrylic-like vs durable Mica-like content separation | G2 dialogs/menus; G3 stable forms, rows, chat and metadata | Partial; FolioVault-specific Android treatment, not literal Fluent materials |
| KDE Plasma HIG | Task-focused grouping, simple by default | Owner/Recipient destinations, grouped screen sections and shared G3 components | Principles applied; no desktop customizability clone |
| System76 COSMIC | Modular workspace and coherent larger-window productivity | Shared tokens/theme, adaptive navigation, list-detail and split messaging | Partial; keyboard/pointer acceptance remains pending |
| GNOME HIG | One purpose per view, predictable navigation, low clutter | Route-specific screens, Back handling, shared state surfaces | Principles applied; focus/TalkBack acceptance pending |
| Android adaptive guidance | Window-size and fold-posture-driven composition | `FolioExperienceAdaptiveScaffold.kt`, `FolioExperienceWindowInfo.kt`, adaptive library grids and list-detail routing | Implemented in source; physical foldable/tablet acceptance pending |
| WCAG 2.2 AA / Android accessibility | Contrast, labels, semantic roles, touch targets, scaling, focus and reduced motion | Semantic tokens/surfaces, nav semantics, minimum target token and motion preference | Partial; source review is not measured contrast or TalkBack/keyboard testing |

## Material roles and real product boundaries

- **G0:** Banff lake Welcome; dedicated misty-forest authentication scene on Owner sign-in and Recipient activation (user's latest explicit mapping for images 16 and 21); Costa Rica rainforest on Owner Overview/Documents and Recipient Library. Route-specific opacity and pearl/opal/sage gradients remain. No photo in Reader. CDN-backed, not offline bundled. `RefImg/fav.jpeg` informs composition only and is not a production asset.
- **G1:** bounded milky porcelain signature glass with sheen/pearlescent edge treatment.
- **G2:** transient, more opaque porcelain/acrylic dialogs, menus and popovers; static material cue, not proven live backdrop blur.
- **G3:** stable mostly opaque documents, metadata, forms, messages, settings and security.
- **G4:** matte Reader canvas; server-prepared in-memory PDF page bitmaps remain faithful and unmodified.
- Owner/Recipient chat is API-backed. Upload uses the existing PDF contract and bounded in-memory handoff. Recipient grants use real device bindings. No mock remote folders, remote profile sync, favourites/trash or cloud-sync capabilities.
- Lamp extension/retraction drives the lamp body/cable/shade/bulb treatment and page illumination from one progress value; page bitmap pixels are not modified.


## Official-source refresh — 2026-12-06

This refresh checks the cross-platform principles against current official documentation rather than treating visual resemblance as implementation evidence.

| Platform/source | Verified guidance | FolioVault application |
|---|---|---|
| Apple Human Interface Guidelines — Materials | Liquid Glass is a functional layer for controls/navigation, distinct from content; use standard materials for content and apply Liquid Glass sparingly. | G1 is reserved for navigation and selected high-level controls; G3/G4 protect information and reading. |
| Microsoft Fluent 2 — Material | Acrylic is a semi-transparent frosted material for transient, light-dismiss surfaces; Mica is a durable, opaque background-tinted base; Smoke dims behind blocking UI. | G2 is transient; G3 is durable; confirmation dialogs use a blocking scrim rather than turning all content into acrylic. |
| KDE HIG — Layout and navigation | Position and spacing communicate importance, workflow and grouping; layouts adapt between desktop and mobile; bottom toolbars improve mobile reach. | Use meaningful grouping, thumb-reachable compact navigation, and list/detail panes only when the available window supports them. |
| System76 COSMIC — Theming and UX | Coherent theming spans panels, docks, applets and apps; workspace/panel composition is modular and shortcuts support productivity. | Maintain one token language across surfaces and support keyboard/pointer use on larger windows without copying a desktop shell. |
| GNOME HIG — Navigation and accessibility | Keep each view focused and digestible; prefer predictable in-window navigation; use descriptive accessible names and test keyboard, screen-reader and large-text behavior. | Keep route purpose clear, avoid unnecessary hierarchy, and preserve semantic labels/focus as acceptance requirements. |
| Android adaptive apps | Layout decisions follow the current app-window size and fold posture; width classes are compact below 600dp, medium 600–840dp, expanded 840–1200dp, large 1200–1600dp and extra-large above 1600dp. | Keep phone-first single-pane navigation and add list/detail composition only when the measured window has sufficient width and height. |
| Jetpack Compose blur | `Modifier.blur` blurs the composable's own layer; it is not backdrop blur of content behind a glass surface. | Current G1/G2 treatments are static tint/sheens/edges, not claimed live backdrop blur. |
| Jetpack Compose animation | Draw-phase/graphics-layer animation is generally more efficient than causing repeated layout; spring, tween, sequential and concurrent APIs serve different motion needs. | Keep route transitions and Lamp properties state-driven, bounded and reduced-motion-aware; avoid animated scenery. |
| Unsplash License | The standard license allows free commercial and non-commercial use, but excludes compiling images into a competing image service and does not grant separate trademark/person/artwork rights. | The documented nature photos remain static public assets; review visible third-party rights and keep attribution/provenance records. |

### Official links checked

- Apple Materials: https://developer.apple.com/design/human-interface-guidelines/materials
- Apple Liquid Glass overview: https://developer.apple.com/documentation/TechnologyOverviews/liquid-glass
- Fluent 2 Material: https://fluent2.microsoft.design/material
- Fluent Windows material guidance: https://learn.microsoft.com/en-us/windows/apps/design/signature-experiences/materials
- KDE Layout and navigation: https://develop.kde.org/hig/layout_and_nav/
- KDE Accessibility: https://develop.kde.org/hig/accessibility/
- COSMIC Theming: https://system76.com/cosmic/theming
- COSMIC UX: https://system76.com/cosmic/ux
- GNOME Navigation: https://developer.gnome.org/hig/guidelines/navigation.html
- GNOME Accessibility: https://developer.gnome.org/hig/guidelines/accessibility.html
- Android adaptive apps: https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps
- Android window size classes: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
- Compose blur: https://developer.android.com/develop/ui/compose/graphics/blur/overview
- Compose animation: https://developer.android.com/develop/ui/compose/animation/quick-guide
- Unsplash License: https://unsplash.com/license

### User image-name resolution

A standalone library file named `favimg.jpg` was not present in the available FolioVault source-material folders. The 29-image archive does contain `RefImg/fav.jpeg` (reference 09), a forest-backed glass workspace. The implementation and traceability matrix use that archive image as a composition reference only; they do not assume its photography is licensed for redistribution. If `favimg.jpg` refers to a different image, it has not been silently substituted.

### Updated nature-scene implementation decision

The user has explicitly reaffirmed the importance of nature scenes, nature backgrounds and gradient color treatment. The G0 photo layer is therefore applied across Owner and Recipient routes with lower opacity on messaging/security/profile views; the Welcome keeps the Banff lake image. Route-specific pearl/opal/sage gradients remain underneath. The protected Reader stays photo-free and matte G4. This expands the previous narrower Owner-only forest coverage while preserving the material hierarchy and readability boundary.


## Acceptance boundary

This is a traceability record, not a completion certificate. Source mapping is not visual/runtime/device acceptance. No Gradle build, Kotlin compilation, lint, unit/UI/Android test, CI, emulator, screenshot render, APK or physical-device acceptance has been run or is authorized before the complete Owner + Recipient UI source gate. A source-only route/state completeness review must precede the pre-test report.

## Current Reader fold-posture implementation update — 2026-12-06

The active Reader source now supplements the earlier window-adaptive shell with coordinate-aware physical fold layouts:
- Vertical separating fold/book posture: left Reader control pane, measured hinge gutter and right protected page viewport.
- Horizontal separating fold/tabletop posture: upper controls, hinge gutter and lower protected page viewport.
- Both layouts check minimum usable pane dimensions and fall back to a resize/close state rather than spanning the separating hinge.
- Compact windows retain the normal single-pane Reader. All compositions reuse the same page-fetch, scroll, zoom/pan, Lamp and privacy state.
- Source-only implementation is present. Real foldable posture, occlusion, keyboard/IME, screenshot, TalkBack and visual acceptance remain pending.


## Current nature-photo and page-theme continuation — 2026-12-09

- `RefImg/fav.jpeg` was reopened from the user's `refimg.zip`: it is a 3840×2160 rainforest desktop UI screenshot, not a clean standalone wallpaper.
- The active Owner/Recipient workspace photo is now a separately sourced Costa Rica rainforest image by Katherina Lipatnikova, Manuel Antonio, published 18 June 2025 under the Unsplash License. Provenance and the static CDN URL are recorded in `docs/ui-references/NATURAL_PHOTO_ASSET_MANIFEST.md`.
- The photo is paired with destination-specific sage/opal gradient and bounded G1 glass; G3 content remains stable and the G4 Reader remains matte/photo-free.
- The active light theme now has 21 destination-specific palette, gradient and glass-accent mappings, including Owner and Recipient document detail.
- This is source-level traceability only. Rendered visual comparison, photo contrast/crop, device performance, accessibility and foldable/tablet acceptance remain pending.


## 10 December 2026 — post-reset source-path and Reader-state reconciliation

This addendum supersedes source-path references in the historical matrix above. The original 29-image interpretation remains a research record, but the old `ui/experience/` implementation it names was deleted from the isolated redesign branch and must not be treated as current implementation.

### Current replacement source map

- Design tokens and bounded G0/G1/G2/G3 material primitives: `app/src/main/java/com/example/foliovault/design/FolioVaultTheme.kt`.
- New Owner/Recipient entry, navigation, workspaces, profile, documents, grant details, security, messaging, adaptive panes and route state: `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt`.
- Protected continuous Reader, Lamp controls/assembly, page illumination, zoom, privacy veil, Bedtime and break reminders: `app/src/main/java/com/example/foliovault/presentation/FolioProtectedReader.kt`.
- Procedural Milky Opal vault, Blue System Core, camera approach and authorization reveal: `app/src/main/java/com/example/foliovault/presentation/FolioVault3DPortal.kt`.
- Activity/window integration and privacy lifecycle: `app/src/main/java/com/example/MainActivity.kt`.

The replacement presentation package is a fresh implementation. Preserved ViewModels, API/repository, encrypted device binding, Keystore proof and security/business logic are not a reuse of the rejected UI foundation.

### Reader Lamp source trace

- One `Animatable` progress value drives the Lamp assembly and page-light intensity.
- The toggle target is lowered only while the Reader is active; privacy veil or close request retracts it. Reduced-motion mode snaps to the target.
- Cable length, shade/body position and bulb treatment are derived from that same progress. The page radial light alpha is now exactly proportional to progress and reaches zero when the Lamp is retracted; it no longer leaves a residual baseline glow.
- The Lamp toggle now exposes an assistive-technology state description distinguishing lowered/illuminating from retracted/off.
- This is a Compose-rendered assembly, not a 3D lamp model. Protected PDF bitmap pixels remain unmodified.
- The source brief is truncated before exact Lamp travel/timing/placement/persistence limits. Current dimensions and animation duration remain implementation choices, not user-specified numeric requirements. Do not invent missing rules.

### Current source-only status

- The Light-only direction, Milky Opal outer environment, Blue System Core inner technology, restrained natural-photo atmosphere, opaque information surfaces and matte PDF canvas remain the approved direction.
- Source-level 48dp minimum heights and explicit Reader labels have been added. Rendered hit-region size, TalkBack announcement order, keyboard focus, composite contrast, large-font and fold-posture alignment remain unverified.
- The historical matrix's “Applied” labels describe design influence/source implementation only, not rendered acceptance.
- Gate 2 remains in progress. Do not run build, lint, unit/UI/Robolectric/instrumentation tests, CI, APK, install or deployment before the complete UI source milestone and the user's verification authorization.


## 10 December 2026 — Owner/Recipient action and state traceability continuation

The current replacement UI source was reviewed against both ViewModel method surfaces and the existing API contracts. The following previously underrepresented paths are now connected in the UI:

- Owner local sign-out is exposed in Devices & Security behind a confirmation dialog; the sign-in screen displays the resulting local/remote logout status. Revoke-all-sessions remains a separate, more consequential action.
- Owner can initiate a first-contact chat request from an active Recipient device on a document detail screen. The identifier passed is the existing `DeviceBinding.id` / `deviceId`, verified against the backend chat route where `grant_id` resolves to the `DeviceBinding`; no identifier substitution or API change was made.
- Owner messaging-policy reset is exposed per bound device behind an explicit confirmation. Its description clarifies that it clears messaging moderation policy records for the device key, not document access or revoked grants.
- Owner can return from a selected conversation to the inbox; leaving the Owner Messages destination clears the selected timeline.
- Recipient chat state is cleared when leaving the Messages destination, avoiding a stale timeline when returning to another grant or area.
- Owner renewal approve/deny actions now require confirmation identifying the document and Recipient before the ViewModel mutation is called.
- Added explicit loading/empty/error/status presentation for Owner renewals, notifications, inbox/conversation and Recipient library/messages, including the no-linked-grants state.

### Action coverage review

The public OwnerViewModel actions are now all referenced from the replacement Root; only internal helper methods remain without direct UI calls. RecipientViewModel actions are also referenced across Root, Reader and MainActivity; navigation/reader lifecycle helpers are called by their appropriate presentation/lifecycle layer. Existing ViewModel, repository and backend authorization logic remains authoritative.

### Verification boundary

A static source-shape scan after these edits found balanced brace/parenthesis counts, no duplicate imports, no empty click handlers, no TODO/FIXME/NotImplemented markers and required Compose semantics imports in the scanned presentation/theme/activity/ViewModel sources. This does not prove Kotlin compilation, runtime correctness, accessibility acceptance, or device behavior. No Gradle/build, lint, tests, CI, APK, installation, deployment or migration was run; the verification freeze remains active.

### Remaining Gate 2 acceptance work

- Complete final visual/source traceability against the full master brief; recover the untruncated source for exact Lamp timing/placement/persistence requirements rather than inventing them.
- Finish contrast checks over actual nature-photo/glass composites, TalkBack traversal and announcements, keyboard/focus order, large font scale, reduced-motion coverage and all adaptive/fold branches.
- Audit network-photo cancellation, cache/recomposition lifecycle and low-memory behavior; inspect screen-level error/retry/confirmation transitions and PDF preparation truthfulness.
- Complete the final source audit before requesting the user's approval to lift the build/test freeze.


## 10 December 2026 — visual, adaptive, reader and accessibility refinements

- Compact windows now use a bottom horizontal navigation surface; medium windows use a bounded 132dp navigation rail; expanded windows use a full-width rail. Rail/bottom navigation uses the bounded G1 opalescent glass primitive and 48dp minimum chip targets. Short-height or separating-fold windows fall back to compact navigation; selected content remains in a single pane when a hinge leaves insufficient width for two panes.
- Owner and Recipient document libraries now support local search over returned title, Recipient label and document ID only; no remote search endpoint or unsupported folder behavior was invented.
- Owner dashboard Active grants now excludes disabled documents, revoked grants, document-banned grants and globally banned device keys. The metric remains derived from actual returned records.
- Owner and Recipient chat timelines display API-backed request status; Owner inbox displays actual conversation status and unread count. Message composers remain disabled until the request status is accepted. Manual refresh is disabled during an in-flight refresh, and refresh progress is shown without discarding existing records.
- Owner and Recipient workspace photo layers are now limited to Welcome, Owner Overview/Documents and Recipient Library. Sign-in/error, activity, messaging, profile, security, preparation, authorization reveal and protected Reader routes use the native pearl/opal/sage gradient. Protected Reader is explicitly photo-free.
- Authorization reveal now presents Recipient/document labels and the one-time vault code as full-screen typography around the procedural vault, not as a floating popup/card. The Owner reveal also avoids a floating card.
- Protected Reader G4 canvas is opaque/matte. The synchronized Lamp radial light is drawn as a restrained presentation overlay over the page workspace (maximum alpha 0.08), with no PDF bitmap mutation; the cable fully retracts to zero and the same progress drives cable, bulb and page light. Reader controls are transient per document because the truncated master source does not define persistence rules.
- Reader page changes and privacy-veil state use polite live-region semantics. The privacy veil includes an accessible “Close protected reader” action. Portrait crop now includes 48dp directional nudge buttons and a zoom slider with spoken percentage semantics, so crop positioning is not drag-only.
- Semantic text colors were darkened to meet AA against the current solid light surfaces. Source-token contrast ratios, calculated against Porcelain, Pearl, Opal, Sage, matte Reader canvas, primary/secondary/tertiary containers and surfaceVariant, have minima: Ink 9.94:1; SecondaryInk 4.58:1; MutedInk 4.80:1; CoreBlue 4.67:1; CoreBlueDeep 6.16:1; Success 5.02:1; Warning 5.42:1; Danger 5.06:1. These are token-to-solid-surface calculations, not rendered composite/photo contrast acceptance.
- Atmosphere image download now checks coroutine cancellation during bounded reads and after decode; the request remains HTTPS, redirect-disabled, 12MiB encoded cap, max 1600px edge, RGB_565 and RAM-only with a native gradient fallback.

### Current acceptance boundary

The above are source-level implementations and static calculations only. Real photo/glass composite contrast, focus order, TalkBack traversal, large font scale, touch target hit-region size, rendered window/hinge alignment, CDN behavior and low-end memory/performance still require the later approved verification phase. No build, lint, tests, CI, APK, install, deployment or migration was run.


## 10 December 2026 — latest source continuation checkpoint

- Adaptive navigation now matches the planned compact/medium/expanded composition: compact bottom glass navigation, medium 132dp rail, expanded full rail; all nav targets are declared at least 48dp. The selected detail pane is shown as a single-pane fallback when a separating hinge cannot fit both panes.
- Edge-to-edge content now applies top status-bar insets to workspace headers and full-screen scroll surfaces; bottom navigation respects the navigation-bar inset.
- Owner portrait crop can be adjusted by drag or named 48dp directional buttons; the zoom slider exposes an accessible zoom label and spoken percentage.
- Important Owner/Recipient status and error messages use polite live-region semantics. Reader page changes and privacy veil state are also announced; the privacy veil offers a named close action.
- Semantic palette values were adjusted. Current source-token contrast minima against the declared solid light surfaces: Ink 9.94:1, SecondaryInk 4.58:1, MutedInk 4.80:1, CoreBlue 4.67:1, CoreBlueDeep 6.16:1, Success 5.02:1, Warning 5.42:1, Danger 5.06:1. This is not rendered/photo-composite acceptance.
- Protected Reader no longer loads nature photography. Its G4 base is opaque/matte; Lamp page illumination is a restrained 0.08 maximum-alpha drawing overlay, does not mutate the PDF bitmap, and uses the same progress as cable/body/bulb. Cable retracts to zero. Lamp/Bedtime/zoom/break state is transient per Reader composition pending a complete user persistence rule.
- Nature imagery is restricted to Welcome, Owner Overview/Documents and Recipient Library. Other access, activity, chat, profile, security, preparation, reveal and Reader views use the native gradient. The downloader checks coroutine cancellation during reads and after bitmap decode.
- Latest static source-shape scan covered seven files: Root, Reader, 3D Portal, Theme, MainActivity, OwnerViewModel and RecipientViewModel. Balanced braces/parentheses/brackets; no duplicate or unused imports; no empty click callbacks; no TODO/FIXME/NotImplemented markers. This is not Kotlin compilation.
- Latest comparison at this checkpoint: 409 commits ahead / 0 behind `main`; merge base `0a725c339863fe0894871da14d546380b64aba87`. PR #8 remains draft and unmerged. No build, lint, tests, CI, APK, installation, deployment or migration was run. Verification freeze remains active.

### Remaining Gate 2 work

- Final per-screen review against the complete accessible user source and 29-image board, including Owner/Recipient auth, upload, details, security, profile, chat and protected Reader states.
- Review status/empty/loading/retry/stale transitions against every API operation; verify local-search behavior and adaptive navigation/fold transitions at source level.
- Review contrast on actual G0 photo/veil/G1 composites, keyboard/pointer focus, TalkBack traversal, font scaling, touch-target hit regions and reduced-motion behavior; these require rendered acceptance later.
- Review CDN/photo behavior, cache lifecycle and memory/performance on lower-tier hardware; physical tablet/foldable hinge alignment remains unverified.
- Keep the no-build/no-test/no-CI/no-APK gate active until the entire UI source milestone is complete and the user authorizes verification.


## 10 December 2026 — Recipient activation, safe-area and source-coverage follow-up

- Implemented the missing replacement RecipientActivation composable (the old activation UI had been deleted with the rejected package but no new implementation existed). The new screen handles server URL, sanitized one-time activation code, busy/error/status state, add-document mode, and back/cancel. The activation code is cleared on explicit Back and system Back; Owner passphrase and rotation secrets are also cleared when leaving their auth/security contexts.
- Reconciled all public OwnerViewModel and RecipientViewModel actions against the new Root/Reader/MainActivity call sites. All public actions now have an intentional UI or lifecycle reference, including Owner sign-out, credential cleanup, chat initiation, device policy reset, inbox return, Recipient page navigation/prefetch/retry and chat-state cleanup.
- Recipient authorization reveal now displays the intended Recipient, document and one-time vault-code labels before the automatic rotating-core/door-opening sequence. The labels are full-screen typography, not a floating card. Owner reveal also remains card-free.
- Owner and Recipient adaptive navigation is now compact bottom glass tabs, medium 132dp glass rail and expanded glass rail; each navigation target declares a 48dp minimum. Separating-fold layouts fall back to the selected detail pane if the hinge geometry cannot fit both panes.
- Added 48dp directional portrait crop controls, zoom slider semantics, polite live-region status/error messages, and safe top/bottom system-bar insets for auth, reveal, fallback, workspace and protected Reader content.
- The protected Reader no longer loads scenery; its matte canvas is opaque, the Lamp cable retracts to zero, bulb color/glow and page illumination share the same progress, and the maximum page-light overlay alpha is 0.08 to limit text-contrast impact. Reader settings remain transient because the master source does not specify persistence.
- Owner/Recipient library search remains local-only against already returned document/grant records. Owner Active grants count now excludes disabled, revoked, document-banned and globally banned records. Chat send actions require accepted request status; status and unread counts are API-derived.
- A source-level custom-composable resolution pass now finds all referenced FolioVault presentation composables defined in the new presentation/design sources, including RecipientActivation. A seven-file static source-shape scan reports balanced delimiters, no duplicate/unused imports (excluding Kotlin delegated getValue/setValue), no empty click handlers and no unfinished markers. This is not Kotlin compilation.
- No Gradle build, lint, unit/Robolectric/UI/instrumentation test, CI, APK, install, deployment or migration was run. The verification freeze remains active until the complete UI source milestone and later authorization.


### Reader Lamp placement correction — 10 December 2026

The Reader Lamp is now split correctly across the book-reading layout: its accessible Lower/Retract control remains in the left control pane (or compact top controls), while the physical hanging assembly is rendered over the right PDF workspace at the upper-right edge. The page workspace reserves an 88dp top clearance so the hanging assembly does not cover PDF content. The cable extends up to 52dp; body/shade and bulb follow the same progress, the assembly retracts/fades at zero, and the page-light radial overlay is centered under the hanging Lamp at 0.08 maximum alpha. One no-bounce spring drives the transition; reduced-motion mode snaps to the endpoint. The bitmap itself is never modified. The 52dp cable travel, 88dp clearance, spring constants and 0.08 intensity are engineering choices, not numeric requirements in the truncated user source. No rendered acceptance has been performed.


## 10 December 2026 — Gate 2 source milestone completion candidate

The latest source review has closed the remaining known UI-source gaps identified during this continuation:

- Added the missing new RecipientActivation screen after a call-site/source-definition audit identified the unresolved replacement screen left by the zero-reuse deletion.
- Completed the current Root/Reader/Portal/Theme/MainActivity integration path and reconciled public Owner/Recipient ViewModel actions with UI or lifecycle call sites.
- Completed Owner/Recipient library local search, action confirmations, accepted-state chat gating/status, unread counts, refresh behavior, empty/loading/error/status states, and sensitive auth/security input cleanup on explicit/system Back and route exit.
- Completed compact/medium/expanded navigation and fold fallback source paths; added top/bottom system-bar insets to major screens and the protected Reader.
- Completed source-level accessibility declarations for Reader page/zoom/Lamp, privacy veil, page-load errors, live status/error messages and portrait crop. The crop supports drag plus directional controls and spoken zoom percentage.
- Reconciled the Reader Lamp to the research layout: control on the left/compact control area; physical hanging assembly and page-light overlay on the right PDF workspace. One spring progress drives cable travel, assembly opacity/translation, bulb state and page light; reduced motion snaps. The page list reserves 88dp at top, cable travel is 52dp, and light alpha is capped at 0.08. These numeric values are implementation choices, not specified source requirements.
- Removed nature photography from Reader and sensitive/dense routes; restricted G0 photography to Welcome, Owner Overview/Documents and Recipient Library. G4 Reader canvas is opaque/matte.
- Corrected Owner Active grants metric and chat status semantics; no unsupported folder/cloud/profile feature was added.
- Static source review covers all seven primary Kotlin files. All custom replacement composables referenced by Root are now defined; all public Owner/Recipient ViewModel methods have a UI/lifecycle reference. Balanced delimiter, import, empty-handler and unfinished-marker checks passed. This is source-shape verification only, not Kotlin compilation.

**Gate 2 — UI source implementation: complete at source level.** This does not mean rendered or device acceptance is complete. Gate 3 must still verify Kotlin/Gradle compilation, lint, Robolectric, emulator screenshots/instrumentation, TalkBack/focus, actual photo/glass contrast, font scaling, touch target hit regions, reduced-motion runtime, responsive/fold hinge alignment, CDN/network behavior and low-end performance. The manual workflow requires user authorization before Gate 3. No build, lint, test, CI, APK, installation, deployment or migration has yet been run in this continuation.


## 10 December 2026 — explicit authentication reference correction

The user's latest instruction supersedes the older image-16/image-21 interpretations above: **both image 16 and image 21 are now the forest authentication references** for Owner sign-in and Recipient activation. The current replacement Compose root uses the dedicated `AUTHENTICATION` forest scene at 0.46 alpha on both routes, with stable light-mode foreground surfaces. This is a user-approved route mapping and source-level check only; it is not a rendered comparison or visual acceptance.

The approved product direction remains **Light Mode only**. Do not reintroduce Dark Mode based on older reference-board imagery. Image 24's dark palette remains rejected. The reference images are design inputs only; their original image bytes are not shipped as production assets.


## 10 December 2026 — source and gate-status correction

- Owner sign-in and Recipient activation now use the same `FolioGlassSurface` form foreground over the dedicated forest authentication scene at 0.46 alpha. This is the latest source-level alignment with the user's image 16 and image 21 mapping.
- The previous statement that Gate 2 was complete at source level is superseded by the 10 December continuation: the complete screen-by-screen/per-reference audit and action/state coverage remain in progress. Do not mark Gate 2 finally closed or begin Gate 3 without the user's required authorization.
- The product is Light Mode only. The current authentication photo/card mapping is not rendered acceptance; crop, contrast, typography, focus, TalkBack, motion and device behavior remain unverified.

---

## 12 December 2026 — legacy board-ID namespace note

This 6 December document preserves the earlier reference-board index used during cross-OS research. Its table numbering is **not the current ZIP member order**. The separate Light-Mode board's explicit image IDs 16 and 21 are the user-approved forest-auth references for Owner sign-in and Recipient activation; keep that route instruction as a board-qualified mapping.

For exact ZIP member identity use the 12 December canonical manifest in `FOLIOVAULT_29_REFERENCE_TO_ACTIVE_SOURCE_MAPPING_2026-12-11.md`, backed by individual archive entry paths. In the ZIP namespace FAV is #09 (`RefImg/fav.jpeg`), profile/share is #16, forest login references are #20 and #23, and alpine identity card is #21. Do not transfer these numbers between reference boards.

The current source mapping document supersedes any contradictory unqualified number. No reference screenshot is approved as a production asset.

## 12 December 2026 — controlling design decision supersession
- The earlier Light-Mode-only proposal in this historical matrix is superseded. Liquid Glass is the Mother Theme; colour mode is independent and is not redefined by this material research.
- The current implementation is the replacement com.example.foliovault presentation tree, not the historical ui/experience/ paths listed in older rows.
- Gate 3 visual/runtime validation is active by explicit user authorization. Do not retain any historical wording that implies testing remains frozen. “Applied” still means source mapping unless a rendered/device evidence item is explicitly recorded.
