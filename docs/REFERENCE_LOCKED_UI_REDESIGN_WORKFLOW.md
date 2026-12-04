# FolioVault — Reference-Locked UI Redesign & Validation Workflow

**Status:** Active implementation direction  
**Priority:** Point 1 — complete UI/UX redesign  
**Validation policy:** No CI test runs until every UI section has been implemented. After the complete UI is ready, run section-wise CI/UI tests, fix the failures, then run final full-app verification.

## 1. Design authority

The user's two latest FolioVault reference boards are the authoritative visual targets:
- The pearl/white dashboard, library, PDF reader, profile and messaging composition is the Light Mode reference.
- The midnight/cinematic vault, glass dashboard, library, PDF reader, profile and messaging composition is the Dark Mode reference.
- The mobile screens in the approved board define the primary design baseline. Tablet layouts must adapt the same design system intelligently; do not simply scale up a phone screen.

Do not replace these references with a different visual concept, generic template, basic dark UI, or a loose interpretation. Match the reference's overall composition, hierarchy, spacing, typography, surface treatment, component proportions, navigation patterns and premium finish as closely as practical. Keep FolioVault's own identity; macOS is an inspiration for refinement and fluidity, not something to copy literally.

## 2. Two separately art-directed themes

Light and Dark are two distinct visual experiences, not one layout with swapped colors.

### Light Mode — Pearl Liquid Glass
- Bright pearl/white, soft silver and restrained blue reflections.
- Airy spacing, luminous translucent/frosted surfaces, delicate shadows and clear hierarchy.
- Liquid-water/glass details with realistic refraction, soft highlights and restrained droplets.
- Preserve the approved reference's clean, elegant, bright dashboard and workspace composition.

### Dark Mode — Midnight Cinematic Glass
- Deep midnight navy, graphite and near-black surfaces.
- Its own atmospheric backgrounds, lighting, contrast, depth and surface treatment.
- Restrained warm metallic/gold highlights; avoid turning every control into a gold button or adding excessive glow.
- Preserve the approved dark reference's cinematic vault identity and premium workspace composition.

Theme switching must be smooth and must preserve the current route, selected document, scroll position and in-progress user context wherever technically appropriate.

## 3. Liquid-glass material and interaction language

Apply consistently and purposefully across dashboard, navigation, folders, file manager, upload, messaging, profile, settings, onboarding and PDF reader:
- Layered translucency, backdrop blur, subtle edge refraction and realistic glass depth.
- Water-drop/liquid details, curved liquid surfaces, caustic/refraction accents and polished reflections where they support the reference.
- Specular shine/light-sweep feedback on tap, selection, focus and press; keep it brief and restrained.
- Smooth spring-based transitions, natural modal/sheet expansion, folder open/close, navigation transitions and loading-state changes.
- Motion must remain performant on ordinary Android devices. Avoid continuous expensive blur, excessive particles, long blocking animations and decorative motion that competes with content.
- Respect system reduced-motion/accessibility preferences; provide non-motion equivalents for interaction feedback.
- Maintain legible contrast, hit targets, semantics, focus states and screen-reader labels. Glass effects must never obscure text or controls.

## 4. Mobile-first and tablet-responsive requirements

Implement and review phone layouts first:
- Compact, thumb-reachable navigation and actions.
- Correct safe-area/inset handling, keyboard behavior, scrolling, sheets and dialogs.
- Responsive cards, file grids/lists, search, filters, menus and document previews.
- No clipped controls, overlapping content, horizontal overflow or inaccessible actions.

Then create tablet-specific adaptive compositions:
- Adaptive navigation rail/sidebar where width allows.
- Multi-pane library and messaging layouts when useful.
- Expanded document workspace and readable PDF page width.
- Reflowed profile/settings and dashboard panels.
- Portrait and landscape support; do not merely stretch the phone UI.

## 5. Complete UI scope — finish all before testing

The redesign is not complete until all relevant Owner and Recipient screens are implemented coherently:
1. Vault onboarding, welcome, activation and sign-in/entry flows.
2. Owner dashboard and navigation.
3. Recipient dashboard and navigation.
4. Library, folder browsing, folder creation, file manager, search, filtering, sorting and contextual actions.
5. Upload flows, including supported folder selection/upload behavior and meaningful progress/error/retry states.
6. Shared documents, favorites, recent activity and trash where applicable.
7. PDF reader: document workspace, page navigation, zoom, reading controls, loading/empty/error states.
8. Messaging inbox and conversation/thread screens.
9. Owner profile, avatar selection/crop, account settings and security screens.
10. Recipient profile and device-bound access information.
11. Notifications, dialogs, menus, sheets, empty states, error states and confirmation flows.
12. Light/Dark theme coverage and responsive behavior across all the above.

Preserve product behavior and security invariants. UI work must not weaken server-side document rendering/protection, device-bound recipient access, Owner authorization identity, Keystore-backed keys, request proof-of-possession, or any existing privacy/security boundaries. Do not expose protected PDF bytes or secrets to the client.

## 6. Required execution order

**Phase A — Full implementation (no CI tests):**
- Review the existing screens, components, navigation and data contracts.
- Establish shared design tokens, typography, shapes, glass materials, motion primitives and separate theme compositions.
- Rebuild every screen in the scope above to the approved references.
- Complete phone layouts first, then tablet portrait/landscape adaptations.
- Integrate all existing functions and states; do not remove functionality merely to simplify the design.
- Perform code-level inspection during implementation, but do not launch CI/unit/UI test workflows during this phase.

**Phase B — Section-wise verification (only after all UI implementation is complete):**
Run distinct CI/UI test groups for:
1. Vault onboarding and activation.
2. Owner dashboard and navigation.
3. Recipient dashboard and navigation.
4. Library, folders and file manager.
5. Upload and progress/error handling.
6. Shared/favorites/recent/trash.
7. PDF reader and document interactions.
8. Messaging inbox and conversation.
9. Owner profile, avatar and settings.
10. Recipient profile and device-bound identity.
11. Notifications, dialogs, menus and sheets.
12. Light/Dark themes, accessibility and responsive layouts (phone, tablet portrait, tablet landscape).

For each failing section, identify the actual defect, fix the implementation, and rerun only the relevant section's checks. Do not weaken assertions or delete tests simply to obtain a green result.

**Phase C — Final full verification:**
- Run the full Android unit/UI suite and integration/regression checks.
- Run final build and APK integrity checks.
- Review test reports and confirm each section's result.
- Complete visual acceptance against the supplied reference boards on phone and tablet layouts.
- Only after all required checks pass, produce and deliver the final APK.

## 7. CI gate — explicit hold

Until Phase A is complete across every UI section:
- Do not manually dispatch CI tests.
- Do not rerun failed jobs or retry test workflows.
- Do not trigger section-wise tests early.
- Do not deliver an interim APK as the redesigned final app.
- Keep test execution deferred to Phase B and Phase C.

A documentation-only commit is not a UI completion claim. Any automatic workflow trigger must be avoided during the implementation phase; final CI is deliberately deferred.

## 8. Completion criteria

The UI phase is complete only when:
- Every listed Owner and Recipient screen has been redesigned and integrated.
- Light and Dark are independently art-directed, not color inversions.
- The approved reference composition and visual quality are consistently reflected across screens.
- Liquid-glass/water details and interaction shine are implemented without harming usability or performance.
- Phone and tablet portrait/landscape layouts are complete.
- Existing product/security behavior remains intact.
- No required screen, state, navigation path or responsive layout is left as old UI or a placeholder.

**User's instruction takes precedence:** finish the entire UI first; only then test each UI section separately, repair defects, and finally run full CI.

## 9. Implementation ledger — 2026-12-04

**Active implementation branch:** `foliovault-reference-liquid-glass-ui-20261204`

**Reference assets committed:** `docs/reference-assets/foliovault-dark-reference.jpg` and `docs/reference-assets/foliovault-light-reference.jpg`.

### Implemented foundation and screen refinements
- Established separate Pearl Liquid Glass and Midnight Cinematic Glass Material palettes, shared typography, rounded geometry and low-cost water-drop/specular surface treatments.
- Added shared liquid-glass workspace panels and responsive hero surfaces; hero art now has distinct pearl-blue versus midnight-amber liquid-wave treatments.
- Refined selected workspace tabs and bottom navigation with animated selection, translucent lens highlights and restrained edge sheen.
- Added responsive spacing and smooth content reflow to shared panels and Owner/Recipient workspaces.
- Continued Owner and Recipient dashboard/library/profile surface alignment, including document identity tiles and centered profile compositions on wider layouts.
- Added a dedicated Recipient Home dashboard with document count, quick actions, and recent protected PDFs, separating Home from the full Library view.
- Rebuilt phone bottom navigation and tablet navigation rail around Home, Library, Vault, Chat and Profile; the mobile Recipient workspace now uses the bottom destinations instead of duplicating its section tabs. Profile routes to the active Owner or Recipient profile workspace.
- Connected the mobile and tablet navigation destinations to persistent Owner/Recipient workspace section state, including deep-link entry into Recipient Library and Owner renewal review.
- Added press-responsive specular sheen to the floating mobile navigation and glass workspace tabs; refined panel water-drop rendering with subtle rim highlights and reflected pinpoints while keeping effects static/low-cost when idle.
- Added a one-shot, reduced-motion-aware liquid light sweep when workspace hero panels enter; it does not run as a perpetual animation.
- Reflowed the Owner folder browser into a two-to-four-column glass folder grid on phones/tablets, while keeping an opened folder's document-management view full-width.
- Applied the same responsive glass folder-grid behavior to the Recipient library; opening a folder retains a full-width document list and device-bound access actions.
- Improved the phone-first vault keypad composition so common phone widths use a centered, wider access panel while tablets retain a side-oriented composition.
- Added a first-entry welcome stage with a restrained distant-to-close vault and glass-panel reveal, plus separately art-directed Pearl Light Mode onboarding portal and verified-access reveal; Midnight Dark Mode retains the cinematic 3D steel vault and warm interior illumination now appears only at full door opening. Activation and verified-unlock stages suppress app navigation for an immersive full-screen flow.
- Added smooth PDF preparation progress transitions and a pearl/midnight glass treatment to the protected-reader control surface.
- Reworked the chat message composer into an inline, compact messenger layout while preserving the existing send action and accessibility/test tags.
- Unified Owner, Recipient and chat search controls around the rounded glass search-field language.
- Preserved the existing device-bound identity, server-authorized unlock and protected-reader flow while applying visual changes.

### Explicitly not complete
This ledger is not a completion declaration. Full screen-by-screen implementation, detailed visual matching, all Owner/Recipient interaction states, folder/file-manager polish, upload states, chat/profile/settings refinements, and phone/tablet portrait/landscape review remain part of Phase A. No UI acceptance or test result is claimed here.

### Validation hold
No CI, Android unit test, instrumentation test, or APK verification has been run for this branch during Phase A. Continue implementation and code inspection only. Section-wise CI/UI tests remain deferred until every Phase A screen and responsive state is complete, exactly as specified in Sections 6–8.

## 10. Owner/Recipient role-separated application shell — implementation continuation

The Owner and Recipient experiences are distinct workspaces inside one installed app. Do not expose both roles' destination sets together in the same navigation surface.

- Recipient workspace navigation: Home, Library, Chat, Profile.
- Owner workspace navigation: Overview, Library, Chat, Profile. Owner Activity and Storage remain reachable through the existing Owner overview quick actions and section routing.
- A deliberate workspace switch control changes the active role context. It is not an authorization grant: Owner routes still require a valid Owner session, and Recipient documents still require the existing device-bound grant.
- Chat remains role-contextual: the same Chat destination displays only the conversations belonging to the currently selected Owner or Recipient context.
- The compact phone bottom navigation and tablet sidebar use the same role-specific destination model.
- Switching workspaces resets the destination to that workspace's Overview/Home while preserving the independent Owner and Recipient session/security state.

### Source implementation record — 4 December 2026

- Branch: `foliovault-ui-implementation-no-ci-20261204`.
- Commit `62e2692f6a2feaf242515176ac54c62f666565f0`: added an explicit workspace switch action and separated compact bottom navigation destinations by selected role.
- Commit `9c20732230958415af23c58f96dea45757b5358e`: preserved the existing Owner navigation test tags while keeping the role-specific layout.
- Tablet navigation now renders only the selected role's Home/Overview and Library destinations; shared Chat and Profile remain scoped to the selected role.
- Source-only implementation. No CI, unit/UI/Android tests, build, or APK workflow was run. Continue Point 1 implementation; this is not a completion or acceptance declaration.

- Follow-up commit `901852bf0d50501e7eaa5190a7d03f4dd042cb6c`: workspace switch control now names its destination explicitly ("Switch to Owner" / "Switch to Recipient"). Source review confirms Owner authentication checks and Recipient protected-document/device-binding call paths remain present. This was a source inspection only, not a runtime or test result.
