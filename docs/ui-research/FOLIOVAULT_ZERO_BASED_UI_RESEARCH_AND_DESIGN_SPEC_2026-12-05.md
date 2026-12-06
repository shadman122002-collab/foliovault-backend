# FolioVault — Zero-Based UI Research, Repository Audit & Design Specification

**Date:** 2026-12-05  
**Canonical repository:** `shadman122001/foliovault-backend`  
**Branch:** `main`  
**Research status:** source review and primary-source research consolidated; implementation must follow this specification.  
**Test gate:** no Gradle build, lint, unit/UI/Android test, CI run, APK build, or deployment before the full Owner + Recipient UI redesign is complete.

---

## 1. Purpose and decision summary

This document establishes the research and engineering baseline for rebuilding the entire FolioVault Android presentation layer from zero. It does not authorize a cosmetic refresh, reuse of previous screen structures, or implementation of capabilities that the current API does not expose.

The previous presentation implementation was removed from `main`; the current zero-based implementation is now under `app/src/main/java/com/example/ui/experience/`. The former `ui/screens`, `ui/theme` and `ui/v2` source packages are absent from the current main tree. The new `MainActivity.kt` composes `FolioVaultExperienceRoot` and preserves the existing ViewModels, `FLAG_SECURE` and lifecycle/window-focus privacy hooks. This is GitHub source read-back only; compilation and runtime acceptance remain unverified.

The new product direction combines two separately approved visual roles:

- **Outer environment — Milky Opalescent Vault:** creamy translucent pearl/opal, frosted acrylic, soft diffusion, subtle pink/lavender/cyan iridescence and delicate edge highlights.
- **Inner technology — Blue System Core:** transparent blue crystalline geometry, illuminated circuitry and precise engineered depth.

These roles must remain distinct. The whole interface must not become a blue circuit board, and the core must not become a pink decorative object. The governing style from the supplied specification is **Premium Light Glass × Natural Atmosphere**, **Light Mode only**.

The core material rule is: **glass defines functional layers; calm, stable surfaces protect information and reading.** Use glass selectively for navigation and transient controls, not as a blanket effect over every surface.

The complete Owner and Recipient experience is in scope, including chat because current Android DTOs, API methods, ViewModels and backend routes demonstrate that chat functionality exists. Remote folder CRUD, remote profile sync, favourites/trash/cloud sync and similar features are not to be presented as operational unless their API contracts are separately verified and approved.

---

## 2. Authority, evidence and source precedence

Use this order when resolving conflicts:

1. **Current user-approved project instructions:** the saved `Pasted text(2).txt`, the project charter, explicit later corrections, and the user's approved reference images/boards.
2. **Current repository source contracts:** current Android DTOs, API interface, repositories, ViewModels, Android security code and backend routes/models. These determine what can actually work.
3. **Official platform documentation:** Apple, Microsoft Fluent, KDE, GNOME, System76 and Android guidance. These inform design decisions; FolioVault must not imitate their products wholesale.
4. **Research synthesis and design interpretation:** this document's application-specific conclusions, clearly distinguished from platform facts.
5. **Historical repository notes:** earlier research and implementation plans remain useful as historical material, but any statement contradicted by current code or newer user instructions is superseded.

### Source limitations

- `Pasted text(2).txt` is an incomplete source. It ends mid-sentence during the design-token requirements and is followed by a context-window truncation notice. Its visible instructions are authoritative, but missing sections must not be invented or silently treated as read.
- `refimg.zip` contains 29 JPEG visual references. It is a design/reference collection, not a verified production asset pack. Image source, creator, license, embedded marks and redistribution rights are not established merely by being in the ZIP.
- The two saved reference assets remain authoritative visual anchors: **Blue System Core** and **Milky Opalescent Vault**. The repository's `VAULT_VISUAL_DIRECTION.md` records their distinct roles.
- Historical documents may describe a previously implemented interface. Their requirements and useful engineering observations may be retained, but their old UI source and visual compositions are not templates for the rebuild.

### Classification used in this document

- **User requirement:** directly stated in supplied user files or later project instructions.
- **Repository fact:** observed in current checked-in source.
- **Official guidance:** stated by a platform or standards owner in its documentation.
- **FolioVault decision:** a design/engineering interpretation for this product, not a claim that a platform implements the exact same solution.
- **Unverified / blocked:** not proven by the current inspected sources and must not be presented as completed capability.

---

## 3. GitHub reset and current source audit

### 3.1 Verified deletion state

The legacy UI deletion was made in commit:

`835bdd256f226e3f5f1179b4102fa28cb6694d72`

That commit was compared against its parent and its file diff/tree were inspected. It removed the previous visual system, legacy screens and prior visual assets. It is a historical deletion commit, **not the current `main` head**. Current work has continued in later commits. Do not repeat the deletion and do not restore the removed UI.

### 3.2 Entry-point integration — now replaced in source

The former stale MainActivity references have been replaced. The current presentation path is:

- `app/src/main/java/com/example/MainActivity.kt` — constructs the existing repository, collects Owner/Recipient ViewModels, applies the sensitive-state `FLAG_SECURE` policy, and wires Activity/window lifecycle to the Recipient privacy veil.
- `app/src/main/java/com/example/ui/experience/FolioVaultExperienceRoot.kt` — role/workspace state orchestration and the Owner/Recipient route composition.
- `app/src/main/java/com/example/ui/experience/design/FolioVaultExperienceTheme.kt`, `FolioVaultExperienceTokens.kt`, and `FolioVaultExperienceSurfaces.kt` — new light-only theme, semantic tokens and G0–G4 material primitives.
- `app/src/main/java/com/example/ui/experience/layout/FolioExperienceAdaptiveScaffold.kt` and `FolioExperienceWindowInfo.kt` — width/height-driven navigation and fold-aware composition.
- `app/src/main/java/com/example/ui/experience/vault/` — new role-entry, procedural pearl/blue-core vault and server-gated authorization reveal.
- `app/src/main/java/com/example/ui/experience/owner/` and `recipient/` — fresh role-specific access, workspace, document, profile, device and chat screens.
- `app/src/main/java/com/example/ui/experience/reader/FolioProtectedDocumentReaderScreen.kt` — matte G4 continuous server-rendered page reader and integrated Lamp controls.

The active entry point calls `FolioVaultExperienceRoot`. The former `ui/screens`, `ui/theme` and `ui/v2` packages are not part of the current UI and must not be restored or used as design scaffolds.

**Verification boundary:** GitHub source read-back confirms these source files and references. No compilation, Gradle task, lint, test, CI, emulator render, APK or device verification has been run. This document records source integration, not confirmed runtime correctness.

### 3.3 Files and layers to preserve

Preserve and inspect the following functional/security layers; do not rewrite them merely to simplify the new visuals:

- `app/src/main/java/com/example/data/ApiModels.kt`
- `app/src/main/java/com/example/data/FolioVaultApi.kt`
- `app/src/main/java/com/example/data/VaultRepository.kt`
- `app/src/main/java/com/example/security/DeviceKeyManager.kt`
- `app/src/main/java/com/example/security/KeySecurityLevel.kt`
- `app/src/main/java/com/example/security/RequestProofSigner.kt`
- `app/src/main/java/com/example/security/SecureBindingStore.kt`
- `app/src/main/java/com/example/ui/viewmodel/OwnerViewModel.kt`
- `app/src/main/java/com/example/ui/viewmodel/RecipientViewModel.kt`
- `app/src/main/java/com/example/ui/profile/LocalOwnerAvatarStore.kt`
- `app/src/main/AndroidManifest.xml`, network security config, backup/data-extraction rules, Gradle configuration and build configuration.
- Existing backend code under `backend/app/`, including chat routes/models/moderation, PDF rendering, storage, authentication, crypto and database layers.

Preserving a file does not mean every presentation-facing method or state name must be permanent. It means security-critical and API-contract behavior must be traced before any change; changes to those layers require a separate, explicit technical justification.

### 3.4 Security and lifecycle invariants

The new UI root must retain these behaviors:

1. `FLAG_SECURE` is applied when the protected Recipient reader is open, when sensitive activation/Owner credential values are present, and whenever the current sensitive-state policy requires it. The user must not be able to turn this protection off from ordinary UI settings.
2. Losing window focus or pausing/stopping the app must trigger the existing protected-reader privacy-veil behavior. Resume must call the corresponding ViewModel resume logic.
3. Protected reader pages remain server-rendered page images. Do not introduce client-side original-PDF access, document-byte persistence, export, unprotected share, or disk page cache.
4. The Recipient's device-bound signing key remains Android Keystore-backed EC P-256. StrongBox is an optional hardware-backed tier; fallback to TEE/software must continue to be represented honestly.
5. Recipient metadata bindings remain encrypted using Android Keystore AES-GCM. Recipient access tokens and Owner session tokens remain memory-only; do not move them into DataStore, preferences, logs, saved state or UI models.
6. Upload byte buffers must continue to be cleared according to the existing ownership/finally semantics. Do not keep an uploaded PDF buffer alive merely to support a UI retry.
7. Owner authentication remains the actual passphrase/session contract; Recipient activation remains a distinct one-time activation-code/device-binding flow.
8. Vault animation is presentation only. It must not grant access or reveal actual document labels before the corresponding real authorization/data state succeeds.

---

## 4. Verified capability matrix from current source

The current source is the authority for operational UI. UI references may inform screen composition, but must not cause fake backend behavior. The `ui/experience` presentation uses the existing Owner and Recipient chat contracts; no folder controls are shown.

### 4.1 Owner — verified current flows

- Passphrase-based Owner sign-in and session restoration/state.
- Owner sign-out, session revocation and credential rotation.
- Real document list and document metadata.
- PDF upload with title, recipient label and note shared with the recipient.
- One-time activation-code generation and returned expiry/code state.
- Document enable/disable control.
- Bound-device listing and device revocation.
- Service health from the health endpoint, including only the fields returned by the endpoint (status, storage backend and server time).
- Owner chat inbox, conversation timeline, chat-request creation/decision, and message sending.
- Local profile portrait storage via `LocalOwnerAvatarStore`; it is not a cloud profile and does not modify Owner authorization identity.

### 4.2 Recipient — verified current flows

- Local bootstrap and recovery/error handling.
- First-time activation with server URL and single-use code.
- Multiple independent document grants on one device.
- Local grant library and document metadata.
- Manual access-token renewal.
- Open protected document, continuous page reading, per-page loading/error/retry, privacy veil and local unlink.
- Recipient chat request/timeline/accept/reject/message flows, authenticated using the current device-bound proof-of-possession mechanism.

### 4.3 Chat correction — previous plan is stale

The historical `FOLIOVAULT_UI_REBUILD_EXECUTION_PLAN.md` contained an earlier no-chat assumption. That statement is contradicted by the current repository and has now been corrected in that execution plan:

- Android `ApiModels.kt` includes chat conversation, message, request, presence, inbox and timeline DTOs.
- Android `FolioVaultApi.kt` includes Owner chat inbox/request/timeline/accept/reject/send and Recipient chat request/timeline/accept/reject/send methods.
- Owner and Recipient ViewModels expose chat state and actions.
- Backend `chat_routes.py` and `chat_models.py` implement conversation/request/message/presence state and moderation-related records.

Therefore **chat belongs in the new Owner and Recipient UI**. Use the existing API behavior and state; do not invent online status, unread count, request state or moderation outcome. Render only fields actually returned. The old plan's “chat unsupported” status is superseded by the observed source state.

### 4.4 Not verified as operational capabilities

Do not render these as real server-backed features unless future source audit proves and the user approves them:

- Remote folder create/rename/move/delete.
- Cloud-synchronized Owner profile/avatar.
- Favourites, trash/recycle bin, cloud sync, cross-user discovery or shared-document marketplace.
- Storage quota/capacity dashboards or fake upload percentages.
- Any server-side profile preferences not present in the inspected API.

A local-only preference may be implemented only where the current local store supports it and the UI labels it accurately. Do not populate unsupported screens with sample contacts, messages, folders or documents.

---

## 5. Cross-platform design research matrix

The aim is to learn platform principles, not to reproduce a desktop OS inside Android.

| Reference | Official design facts | FolioVault application | Do not copy |
|---|---|---|---|
| **Apple macOS / Human Interface Guidelines / Liquid Glass** | Apple describes Liquid Glass as a distinct functional layer for navigation and controls floating above a content layer. It specifically advises against using Liquid Glass throughout the content layer. | Use functional translucency for navigation, selected floating tool controls and limited authentication surfaces; keep content surfaces stable. | Do not put high-transparency material behind all text, document rows or PDF content. Do not copy Apple controls or assume iOS APIs exist in Compose. |
| **Windows 11 / Fluent 2** | Fluent distinguishes Solid, Acrylic, Mica and Smoke. Acrylic is semi-transparent frosted material for transient light-dismiss surfaces such as menus/popovers; Mica is an opaque background-tinted base; Smoke dims the background for blocking dialogs. | Use G2 soft acrylic for brief menus and popovers; G3 stable tinted/opaque base for durable information; use a clear dimming layer for blocking dialogs. | Do not use Acrylic on every permanent view, or reproduce Windows window chrome. |
| **KDE Plasma / KDE HIG** | KDE emphasizes task-centered decisions, workflow, clear hierarchy and related-item grouping; spacing and position can communicate relationships. | Group actions by workflow; use spatial hierarchy and consistent spacing rather than nesting everything in cards. | Do not reproduce desktop panels or expose every advanced option on compact phone screens. |
| **System76 COSMIC** | The official COSMIC materials describe modular panels/applets, coherent theming, launcher/app-library patterns, keyboard shortcuts and configurable workspaces, with performance and efficiency goals. | Borrow modular organization for the expanded/tablet workspace and consistent theming; support keyboard/pointer without sacrificing touch. | Do not emulate a desktop window manager or require extensive customization before core reading tasks work. |
| **GNOME HIG** | GNOME guidance centers on clear view purpose, digestible content, predictable patterns, simple navigation and adaptive behavior. | Each FolioVault view should have one obvious task; avoid competing navigation systems and unnecessarily deep hierarchies. | Do not confuse minimalism with hiding essential actions or status. |
| **Android / Jetpack Compose / Material 3 adaptive** | Android adaptive guidance uses the app window's available size and fold posture. Compact/medium commonly use one pane; expanded windows can use list-detail/supporting panes. Navigation can adapt between bottom navigation and rail. | Build compact, medium and expanded compositions that reflow; use list-detail for library/details and inbox/thread when space supports it; preserve state on resizing/unfolding. | Do not rely on `isTablet`, manufacturer/model names, or stretching a phone screen to fill a tablet. |

### Synthesis

The common principle is a clear purpose for every layer. Apple helps separate controls from content; Fluent clarifies transient frost versus durable base material; KDE/GNOME reinforce grouping and view clarity; COSMIC suggests modularity for larger workspaces; Android supplies the actual runtime adaptation model. FolioVault's visual identity must remain original.

---

## 6. FolioVault visual identity and material system

### 6.1 Two visual identities with distinct responsibilities

**Opalescent Vault — outer environment**

- Milky/creamy frosted enclosure.
- Pearlescent surface and soft diffused highlights.
- Restrained rose, lavender, cyan and subtle spectral shift.
- Soft blur/reflection only where the platform and implementation technique truly support it.
- Pale ceramic or satin structural details, never old industrial iron.

**Blue System Core — central technology**

- Transparent blue crystalline cube/core.
- Layered engineered geometry and readable circuit pathways.
- Controlled electric-blue/cyan illumination.
- Distinct focal object, not a global background pattern.

**Authorization cue**

- A restrained warm champagne/gold signal may appear only when the actual Owner session or Recipient activation state confirms authorization.
- Visual transitions must not imply authentication success early.

### 6.2 Material roles G0–G4

| Role | Material | Use | Prohibited use |
|---|---|---|---|
| **G0 — Atmospheric base** | Authentic natural photography or quiet neutral/opal gradient with a controlled veil. | Welcome/onboarding, peripheral workspace atmosphere, identity moments. | Busy photo under small text; continuous/video wallpaper; using scenery as information content. |
| **G1 — Signature functional glass** | Strong bounded milky/frosted translucent layer, stable tint, subtle edge light and readable content. | Primary floating navigation, selected high-level controls, vault authentication layer, a small reader-control group. | Dense lists, full dashboard panels, nested glass-on-glass, document text. |
| **G2 — Soft acrylic** | Medium-frost transient layer with enough opacity for short labels/actions. | Context menus, short popovers, tool palettes, small transient action sheets. | Long-lived dense forms or paragraphs, large overlays with inadequate text contrast. |
| **G3 — Tinted solid / Mica-like** | Stable, mostly opaque neutral surface with restrained edge treatment. | Document rows, metadata, messaging, settings, forms, security status, upload details and error/confirmation copy. | Adding blur just to make every content card look like glass. |
| **G4 — Reading canvas** | Matte low-distraction reading region; faithful PDF page image; minimal reader chrome. | Protected PDF reading page. | Blur, reflection, texture, translucency, decorative overlays or scenery over the PDF page. |

This hierarchy is a FolioVault design decision informed by Apple/Fluent's separation of layers and materials. It is not a claim that Android natively provides the same Liquid Glass/Acrylic/Mica effects.

### 6.3 Blur implementation truth

Android Compose's `Modifier.blur` applies blur to content drawn by that composable into its own layer. It is not, by itself, backdrop blur of whatever lies behind a glass card. Therefore:

- Do not describe a translucent tint as true live backdrop blur.
- Prefer a controlled tint, subtle edge highlight and restrained shadow as the dependable baseline.
- For static scenery, pre-process a bounded background variant where this is technically justified.
- Any genuine backdrop/render effect must be separately researched for current Compose/Android compatibility, bounded to a small region, and benchmarked on target hardware before use.
- Never add per-row blur to long scrolling lists or blur the PDF pages.

### 6.4 Colour, typography and token architecture

Create a new token system from first principles with semantic roles, not screen-specific arbitrary values. It must cover:

- Brand/identity colors: pearl, opal, ink, restrained blue core, subtle spectral accents.
- Semantic success, warning, danger and focus colors.
- Surface roles G0–G4, including edge highlights and overlay dimming.
- Typography roles for display, page title, section title, body, metadata, technical identifiers and buttons.
- Spacing, shape/radius, elevation/shadow, border, icon size, minimum control size, animation timing and reduced-motion alternatives.

Do not set final numeric color/alpha/blur/radius values from the incomplete source document. Calibrate those values against complete reference boards and real composite screenshots during design review. Body and metadata must not use thin weights. System font scaling must not clip or overlap text/actions.

### 6.5 Visual rejection list

- No legacy UI layouts, screens, navigation composition, old theme/components or asset compositions as the basis.
- No generic stack of translucent rounded cards.
- No old-fashioned black/iron bank vault, oversized wheel, gears, rivets, rusty texture or bunker styling.
- No global blue/circuit-board aesthetic.
- No excessive rainbow, glare, shadow, blur, parallax, particles or animated scenery.
- No dense text placed directly on natural photographs.
- No glass on PDF page text or information-dense message bodies.

---

## 7. Screen architecture and state coverage

The visual shell is new; the functional state must remain grounded in current ViewModels/API records.

### 7.1 Shared entry and workspace architecture

1. **Launch/brand introduction:** short, skippable atmosphere and identity moment. Must not delay access to the actual task.
2. **Vault entry/role selection:** introduce the Opalescent Vault around the Blue System Core; distinguish Owner and Recipient routes clearly.
3. **Authorization/progress:** show genuine loading/error/retry states; only display the authorized workspace after actual authorization data returns.
4. **Workspace shell:** role-specific navigation and content area. Owner and Recipient state and actions must remain isolated.

### 7.2 Owner screens

- Owner sign-in (passphrase-only), connection configuration only where genuinely supported, loading and rejected-credential state.
- Owner overview (real document summary and real service health only).
- Owner document library, search/filter against available local records, true empty/loading/error/stale-data states.
- Document detail (metadata, enabled/disabled, latest activation and bound-device information).
- PDF upload form and source file selection; show actual operation state, never fabricated percent/capacity.
- One-time activation-code display with expiry and explicit safe handling; never persist/log the code.
- Bound-device management, key/security metadata and revoke confirmation.
- Security/session settings: credential rotation, revoke all sessions, sign-out, real credential/session metadata.
- Local Owner profile and portrait selection/crop/size management, with explicit local-only scope.
- Chat inbox and conversation: actual conversation list, real request status, message timeline, pending request decisions and send state from current APIs.

### 7.3 Recipient screens

- Local bootstrap progress and recoverable local-storage failure/retry.
- First-time activation with server URL and one-time activation code.
- Bound grants/library showing actual local grant records and available document metadata.
- Add-access flow for an additional document grant.
- Document detail with actual title, label/note/page count/security state/token renewal and unlink action.
- Protected continuous PDF reader, with page loading, retry, current visible page state, privacy veil, close behavior, Previous/Next page actions, explicit zoom in/out/reset and pinch/bounded-pan gestures.
- Recipient chat request/timeline/decision/send flows, connected to device-signed API calls.

### 7.4 Cross-cutting state coverage

Every network-backed destination must distinguish:

- Initial loading from refresh loading.
- Genuine empty result from failed fetch.
- Fresh records from cached/stale records when refresh fails.
- Recoverable error from authorization/session expiration.
- Busy/disabled state from success state.
- Confirmation before destructive/revocation/local-unlink actions.
- Clipboard and one-time-secret lifecycle, where applicable.
- Offline/CDN image failure with a non-photo fallback.

Never manufacture fake “recent documents”, “syncing”, folders, unread counts, usage or storage values. If a source field is absent, omit the value or render a truthful unavailable state.

---

## 8. Navigation and adaptive layouts

### 8.1 Window-driven adaptation

Use the available app-window dimensions and folding features/posture. Do not branch solely on device brand, model, or a Boolean `isTablet` check.

| Window condition | Composition target |
|---|---|
| Compact | Single primary pane; bottom navigation or compact reachable navigation; one task focus at a time. |
| Medium | A wider content region; retain one pane when width/height does not support a useful split. |
| Expanded | Persistent side navigation and purposeful two-pane composition where task benefit is real. |
| Expanded foldable/tabletop | Respect hinge/occlusion and posture; do not place critical controls/content across an unusable hinge region. |
| Landscape/short height | Reduce secondary chrome; permit scroll; avoid forced side-by-side panes when vertical space is constrained. |

### 8.2 Canonical pane patterns

- Library + selected document detail.
- Inbox + selected chat timeline.
- Device list + selected device details, where available space justifies it.
- Reader page region + optional information/security supporting pane on a sufficiently expanded window.

Compact and medium layouts should navigate between list and detail rather than compress both into unusable narrow panes. When resizing/unfolding changes the number of panes, retain current selection and scroll/navigation context.

### 8.3 Navigation discipline

- Keep Owner and Recipient top-level modes unmistakable.
- Use a small, stable set of top-level destinations.
- Do not combine bottom bar, floating rail, drawer, tabs and a second nav system at once.
- On expanded windows, use one persistent side navigation surface if it genuinely helps orientation.
- Use clear back/parent navigation and preserve selected destination.
- Do not show disabled/unsupported folder features in operational navigation.

### 8.4 Dependency gate

The version catalog and Compose BOM must be reviewed before adding libraries. A rendering dependency/toolchain change must be justified and versioned explicitly. This requirement has now been satisfied for the 3D vault: SceneView 4.79.0 was selected after inspecting its exact release tag; AGP 9.5.2, Gradle 9.9.2, Kotlin 2.4.21, Compose BOM 2026.09.00, compileSdk 37 and Java/Kotlin JVM 21 are pinned to the upstream toolchain baseline. JDK 21 and 16 KB native-library alignment are required for this configuration.

---

## 9. Motion system and integrated PDF/Lamp experience

### 9.1 Motion principles

Motion must explain state, hierarchy, focus, direction or spatial relationship. It must not merely decorate the interface.

- Small, brief feedback for touch/selection/press/focus.
- Consistent entry/exit for menus and sheets; preserve user expectations.
- Larger cinematic sequence reserved for the initial vault introduction/authorization reveal.
- Motion must never be the only indicator of authorization or security state.
- Respect system reduced-motion preference: reduce camera/depth/scale/parallax/spring travel; provide direct/fade transitions while preserving information and function.
- Avoid continuous particles, animated wallpaper, looping refraction, blur pulsing and perpetual parallax.

### 9.2 Vault authorization sequencing

- Start from the calm environment and the visible but inactive vault/core.
- User selects Owner or Recipient; show the actual input/authorization step.
- Progress may reflect a real pending operation, but not pretend that the server has granted access.
- Only a successful real session restoration/login or Recipient activation may trigger an “authorized/open” reveal.
- If authorization fails, preserve a clear path to retry or correct input; no fake folders/docs appear behind the door.
- Reduced-motion path should transition directly to the truthful final state.

### 9.3 Reader and Lamp must form one system

The user requires the PDF reader and Lamp as one integrated feature, not two unrelated decorations. The supplied source says the lamp body, suspension cable, bulb state and PDF page illumination must stay synchronized; the lamp must physically lower/raise (descend/retract), not only switch its bulb on/off.

Design this as a single state machine whose visual layers reflect one authoritative Lamp state. The lamp's position, cable length, body orientation, light intensity/spread and the reading-page illumination must transition together. Do not implement the bulb as the only animated part. Keep the PDF text/page rendering faithful and uncluttered. Lamp controls must be discoverable, accessible and operable without gestures that require precision.

The incomplete source does not provide all exact Lamp interaction rules, timing, placement options, persistence rules or limits. Those details must be recovered from the complete approved specification/reference images before coding; do not invent them here.

### 9.4 Compose performance rules

- Prefer animation updates in the draw phase (for example lambda-based graphics-layer properties) when appropriate, rather than forcing unrelated recomposition/layout on every frame.
- Cache expensive static paths/brushes/images where appropriate.
- Avoid expensive work inside composable bodies and unstable lazy-list item identity.
- Bound visual effects and verify low-end-device behavior after implementation.
- Do not introduce render-engine dependencies before the compatibility and value are established.

---

## 10. Accessibility, readability and interaction quality

Accessibility is an implementation requirement, not a final decoration pass.

### 10.1 Contrast and non-color signaling

- Use WCAG 2.2 Level AA text contrast as the baseline: 4.5:1 for normal text and 3:1 for large text.
- Check composite output after background image, tint, transparency, gradient, blur, shadow and reflection—not only the raw text/surface hex values.
- Important status/action meanings must not rely on color alone; pair color with text, iconography and semantic state.
- Provide visible focus indication for keyboard/pointer navigation.

### 10.2 Touch, text and semantics

- Custom touch controls should meet Android's recommended 48 × 48 dp minimum target where practical; avoid tightly packed competing actions.
- Respect user font scaling. Avoid hard fixed heights and single-line truncation for essential labels, document names, identifiers, status or primary actions.
- Provide TalkBack-readable labels and Compose semantics/roles/state descriptions for custom interactive surfaces.
- Use heading semantics for section headings, appropriate live-region announcements for meaningful status/errors, and pane titles for dialog/sheet-like custom surfaces when needed.
- Ensure focus order is logical and restored after dialogs/sheets close.
- Ensure keyboard and pointer users can reach primary actions; touch gestures must not be the only way to perform a critical operation.

### 10.3 Reader and security accessibility

- Reader controls must be operable without relying only on pinch/drag.
- Privacy veil must announce its state and provide a named close/return action.
- Lamp motion must have a reduced-motion alternative and accessible controls/state.
- Do not reduce PDF contrast or modify document content as a side effect of decoration; page fidelity is a security/readability invariant.

---

## 11. Natural-photo asset and privacy strategy

### 11.1 Real-photo policy

The user requested authentic nature photography for the atmospheric world. Use real, properly licensed photographs—not generated nature wallpaper—for production atmosphere.

The current repository manifest records two Unsplash sources (Banff lake/mountain by Sergey Pesterev; misty evergreen forest by Martina Nette) and their source pages/license notes. The active `ui/experience` root uses one bounded HTTPS request for the Banff photograph through `FolioExperienceNaturalPhoto.kt`; it decodes to a capped RAM-only bitmap with no Coil disk cache, no local file copy and no redirect following. The pearl/opal gradient remains the fallback, the Reader omits the photo layer, and the alternate forest photograph is not requested.

### 11.2 Before shipping an asset

For each selected image, record:

- Exact filename and SHA-256 checksum.
- Original source page and direct creator attribution.
- License and license URL checked on the acquisition date.
- Download/acquisition date and any required attribution.
- Crops/focal points for compact, medium and expanded layouts.
- Whether identifiable persons, brands, artworks, or property rights create additional restrictions.

The 29 JPEG images in `refimg.zip` are inspiration/reference input unless their provenance and rights are independently verified. Do not copy arbitrary images from the ZIP into production resources as if their licensing were known.

### 11.3 CDN versus local asset delivery

The older implementation used public Unsplash CDN URLs through Coil. The manifest notes that such a request carries normal connection metadata (for example IP address and request headers), although it does not include FolioVault document bytes or credentials. A local optimized WebP pack can provide predictable offline startup and avoid third-party image requests, but it creates bundle-size and provenance/checksum maintenance costs.

Choose the delivery method deliberately. If bundling, optimize resolution/crops and keep the source manifest. If using CDN, load only static public URLs; never include document IDs, recipient labels, access tokens, user profile metadata or other FolioVault content in image query parameters or request headers. The fallback must remain usable without network images.

---

## 12. New UI architecture and implementation sequence

No implementation should start by copying an old composable or editing the deleted visual system. Build the new architecture in this order:

### Stage 1 — Requirements and product map

1. Keep this specification and the user source files as governing inputs.
2. Build a screen-to-capability map from current DTOs/API/ViewModels/backend.
3. Record every screen's loading, empty, error, stale, success, busy and confirmation states.
4. Resolve missing details from the full approved user source/boards; mark unknowns explicitly.

### Stage 2 — New presentation architecture

1. Establish a new package structure for design tokens, materials, shared primitives, navigation, Owner features, Recipient features, reader and Lamp.
2. Define G0–G4 material components and semantic color/type/spacing/elevation tokens.
3. Define adaptive navigation and pane scaffolds using verified compatible Android libraries/APIs.
4. Rewrite the `MainActivity` presentation root to instantiate and collect the existing Owner/Recipient ViewModels and pass their state/actions into the new presentation layer.
5. Preserve focus/lifecycle privacy veil and `FLAG_SECURE` logic while doing so.

### Stage 3 — Feature implementation

1. Shared entry, vault and authorization states.
2. Owner sign-in, overview, library and details.
3. Owner upload, activation-code issue/display, device/security/session management and local profile.
4. Owner chat inbox and conversations.
5. Recipient bootstrap, activation, bound library, document details and renewal/unlink.
6. Recipient chat requests and conversations.
7. Protected PDF continuous reader with page loading/retry, privacy veil and integrated Lamp state machine.
8. Responsive compact/medium/expanded layouts and short-height/large-font behavior across every screen.

### Stage 4 — Source review and final user acceptance boundary

- Verify each new UI path against the capability matrix and state coverage.
- Compare screens against the approved reference boards and this material hierarchy.
- Review accessibility semantics, contrast, scaling, focus and reduced-motion behavior at source/design level.
- Check repository diff for accidental reuse of old UI source or modification to preserved security/API logic.

### Stage 5 — Post-UI verification only

Only after every Owner and Recipient UI surface is complete may the project enter the previously agreed verification phase: section-wise checks, fixes, then final CI and final APK build/device acceptance. No tests or builds are permitted before that milestone.

---

## 13. Explicit unresolved items / blockers

1. **Source-file truncation:** `Pasted text(2).txt` ends before the full token-system and later specification. The exact remaining Lamp, interaction, screen and implementation details must be read from a complete source if available.
2. **Reference-board access:** the preview images in the repo are 480×320 derivatives. They are useful for repository provenance but do not replace full-resolution source boards and the original ZIP for detailed composition review.
3. **Production asset licensing:** ZIP reference photographs are not automatically licensed for shipping. Verify exact sources and rights.
4. **Remote folders:** no folder CRUD API was confirmed in the inspected Android API surface. Keep remote folder controls blocked/absent until a complete contract is verified.
5. **Remote profile:** current Owner portrait storage is local device storage. No server profile-image sync is confirmed.
6. **Dependency compatibility:** SceneView 4.79.0 is now committed with the matching AGP 9.5.2 / Gradle 9.9.2 / Kotlin 2.4.21 / Compose BOM 2026.09.00 / JVM21 toolchain. Source read-back is confirmed; Gradle sync/compile remains unverified until the UI gate allows verification.
7. **Current entry point:** this blocker is resolved in source. `MainActivity.kt` is wired to `FolioVaultV2Theme` and `FolioVaultAppRoot`; compilation/runtime acceptance remains intentionally unverified until the UI phase is complete.
8. **Physical Lamp interaction details:** the user has specified synchronized body/cable/bulb/page illumination and descend/retract motion, but the truncated source does not show all exact controls, behavior or edge cases.
9. **No runtime proof yet:** repository source review does not establish runtime correctness, visual fidelity, performance, TalkBack behavior, or physical-device acceptance.

---

## 14. Primary-source research register (accessed 2026-12-05)

### Apple

- [Human Interface Guidelines — Materials](https://developer.apple.com/design/human-interface-guidelines/materials) — Liquid Glass as a functional layer for controls/navigation, distinct from the content layer; avoid putting it throughout content.
- [Technology Overview — Liquid Glass](https://developer.apple.com/documentation/TechnologyOverviews/liquid-glass) — official Liquid Glass platform overview.
- [Adopting Liquid Glass](https://developer.apple.com/documentation/TechnologyOverviews/adopting-liquid-glass) — implementation/adoption considerations.
- [Human Interface Guidelines — Motion](https://developer.apple.com/design/human-interface-guidelines/motion) — purposeful, brief motion and reduced-motion alternatives.

### Microsoft Fluent 2

- [Fluent 2 — Material](https://fluent2.microsoft.design/material) — Solid, Acrylic, Mica and Smoke roles; Acrylic for transient surfaces and Mica as opaque tinted base.
- [Fluent 2 — Accessibility](https://fluent2.microsoft.design/accessibility) — focus behavior, contrast and responsive reflow considerations.

### KDE, System76 and GNOME

- [KDE Human Interface Guidelines](https://develop.kde.org/hig/) — task-focused hierarchy and workflow guidance.
- [KDE HIG — Layout](https://develop.kde.org/hig/layout/) — grouping, spacing and responsive layout guidance (verify the current route if the site reorganizes pages).
- [System76 COSMIC](https://system76.com/cosmic) — official product/design context for modular workspace, coherent theming and productivity principles.
- [GNOME Human Interface Guidelines](https://developer.gnome.org/hig/) — view structure, patterns, navigation and accessibility.
- [GNOME Adaptive Guidelines](https://developer.gnome.org/hig/guidelines/adaptive.html) — narrow-to-wide adaptation and reflow.

### Android and Jetpack Compose

- [Android Developers — Design](https://developer.android.com/design) — Android design resources.
- [Android Developers — Adaptive Apps](https://developer.android.com/develop/adaptive-apps/) — app-window and folding-aware adaptive guidance.
- [Get started with adaptive apps](https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps) — compact/medium single-pane and expanded multi-pane guidance.
- [Build adaptive navigation](https://developer.android.com/develop/adaptive-apps/guides/build-adaptive-navigation) — NavigationSuiteScaffold and bottom-bar/rail adaptation.
- [Use window size classes](https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes) — current app-window width/height classes and responsive layout choices.
- [Jetpack WindowManager releases](https://developer.android.com/jetpack/androidx/releases/window) — dependency versions and fold/hinge support; the repository currently uses androidx.window:window 1.5.1.
- [Jetpack Compose](https://developer.android.com/develop/ui/compose) — official Compose development guidance.
- [Blurring in Compose](https://developer.android.com/develop/ui/compose/graphics/blur/overview) — clarifies that `Modifier.blur` blurs a composable's own layer, not the background behind it.
- [Compose modifier phases](https://developer.android.com/develop/ui/compose/performance/modifier-phases) — composition, layout and draw phase behavior.
- [Quick guide to Compose animations](https://developer.android.com/develop/ui/compose/animation/quick-guide) — performance implications and animation choices.
- [Compose accessibility semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics) — labels, roles, headings, live regions and pane titles.
- [Make apps more accessible](https://developer.android.com/guide/topics/ui/accessibility/apps) — touch targets, labels, control accessibility.

### Standards

- [W3C WCAG 2.2](https://www.w3.org/TR/WCAG22/) — normative web accessibility reference; used here as a design benchmark, not a claim of automatic Android conformance.
- [WCAG 2.2 — Contrast Minimum](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html) — 4.5:1 normal text, 3:1 large text.
- [WCAG 2.2 — Target Size Minimum](https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html) — target sizing/spacing guidance.

### Repository and user-owned sources

- `docs/ui-research/FOLIOVAULT_LIGHT_GLASS_UI_RESEARCH.md` — historical research baseline, G0–G4 material hierarchy and source caveats.
- `docs/ui-research/FOLIOVAULT_UI_REBUILD_EXECUTION_PLAN.md` — historical execution record; chat availability statements are superseded by current API/source evidence.
- `docs/ui-references/VAULT_VISUAL_DIRECTION.md` — distinct outer Opalescent Vault / inner Blue System Core identity.
- `docs/ui-references/NATURAL_PHOTO_ASSET_MANIFEST.md` — historic nature-photo provenance/CDN notes; recheck exact current licensing before shipping.
- Library: `/FolioVault/Source Materials/Pasted text(2).txt` — user-authored, incomplete master UI specification.
- Library: `/FolioVault/Source Materials/refimg.zip` — user-supplied 29-image reference collection.
- Library: `/FolioVault/Source Materials/FolioVault_Engineering_and_UI_First_Project_Charter.txt` — project-level engineering and sequencing charter.

---

## 15. Final operating rules

- The old UI is deleted from the current branch; do not restore it or reuse it as design foundation.
- Start with research, capability mapping and new architecture; then implement the fresh presentation layer.
- Preserve security, API and business logic; verify contracts before connecting new controls.
- Implement messaging/chat because it is present in current source; do not treat the stale “no chat API” line in the historical plan as current fact.
- Do not show unsupported folder/cloud/profile capabilities as operational.
- Keep the Opalescent Vault and Blue System Core identities distinct.
- Use G0–G4 according to function; PDF pages remain matte and free from decorative glass/blur.
- Make adaptive behavior window- and posture-aware; maintain state across resize/unfold.
- Include accessibility and reduced motion in the design from the start.
- Do not run build/test/lint/CI/APK until the entire redesigned Owner and Recipient UI is complete.
- Do not claim visual/runtime/physical-device acceptance from source inspection alone.
## 16. Resumed source implementation record — 2026-12-05

### Current UI source surface

- Fresh portal welcome and authorization reveal use `FolioVault3DPortalV2.kt`, a procedural SceneView/Filament PBR scene with a pearl enclosure, layered blue crystalline core/circuit traces, hardware and a translucent hinge-mounted door. `FolioVaultAppRoot.kt` drives the door from the server-authorized reveal progress.
- Owner reveal is gated by authenticated session state plus successful Owner document hydration with no loading error. Recipient reveal is gated by a successful first activation and is consumed after display; a locally restored binding alone does not trigger an authorization reveal.
- Owner and Recipient workspace surfaces include Overview/Home, library, document/grant details, upload and activation flows, bound-device management, security/session actions, local Owner portrait profile, a Recipient device-centric security Profile, and chat.
- Current responsive navigation uses compact bottom navigation, a medium rail and expanded sidebar; list/detail and inbox/thread panes require sufficient width and height. AndroidX WindowManager reports separating hinge orientation/dimensions.
- Reader controls include Previous/Next, explicit zoom out/in/reset, pinch zoom/bounded pan, continuous page reading, page load/retry, and privacy veil. Server-rendered bitmaps remain memory-only.
- Reader Lamp currently uses one progress value for cable descent/retraction, shade/body, bulb and low-opacity page illumination. System-disabled animator state snaps to the endpoint. Since the master TXT is truncated, exact Lamp travel/timing/placement/persistence values in code are engineering choices, not exact source requirements.
- Owner profile image remains local-only. Recipient Profile is a device/security view only; there is no Recipient account identity/profile endpoint. Remote folder CRUD and remote Owner profile synchronization remain unverified/unsupported.

### Current source review and verification status

- Source read-back confirmed the active MainActivity to ui.v2 root wiring and the corrected Owner/Recipient reveal guards.
- The chat API capability correction has been applied to the execution plan; Owner and Recipient chat views use the existing DTO/ViewModel methods and returned presence/request/message fields.
- Current natural-photo implementation uses the static Banff and misty-forest URLs documented in the asset manifest. The network scene is omitted in the protected reader; fallback remains the native G0 opal/pearl atmosphere.
- Source-only review is still in progress. No Gradle build, lint, test, CI, APK, deployment, emulator render, screenshot, TalkBack or physical-device acceptance has run. Do not treat GitHub read-back as compiler/runtime proof.
## 17. SceneView 4.79 and Android toolchain alignment — 2026-12-05

- The old projected Canvas vault illustration has been replaced by an actual SceneView/Filament scene authored in `app/src/main/java/com/example/ui/v2/FolioVault3DPortalV2.kt`. Geometry is procedural; no remote GLB/model download is required for the portal.
- SceneView 4.79.0 is pinned with the exact upstream release-tag baseline: AGP 9.5.2, Gradle 9.9.2, Kotlin/Compose plugin 2.4.21, Compose BOM 2026.09.00, compileSdk37, Java/Kotlin JVM target21, and 16 KB native-library alignment. JDK21 is required by the library's Java21 bytecode. minSdk24 and targetSdk36 are retained.
- The portal contains a stepped pearl plinth, outer/inner enclosure rails, PBR pearl/opalescent materials, translucent door attached to a hinge pivot, radial lock rings/pins, hinge cylinders, a layered blue core, circuit traces, and cool/warm point lights. Welcome allows orbit; the verified authorization reveal disables orbit and animates only the door progress.
- Owner reveal requires authenticated state and successful document hydration; Recipient reveal requires first successful activation and is consumed. The 3D scene never grants access.
- The first attempt to pin SceneView4.18.0 as an older JVM17 option was withdrawn: the actual v4.18.0 Android module tag also specified Java/Kotlin JVM21, contradicting the current Quickstart's legacy note. The project now follows the exact v4.79.0 tag baseline instead.
- No Gradle sync, dependency resolution, compilation, rendering, profiling, lint, test, CI or device acceptance has been run. Treat the new scene and toolchain as source-integrated, not runtime-verified.

## 18. Recipient device profile — source addition (2026-12-05)

The current Recipient workspace now includes `Profile`, intentionally presented as **This device** rather than a fabricated account profile. The checked-in API and persisted model do not establish a Recipient name, email, avatar identity or cloud profile.

- The screen displays actual per-grant document title/recipient label, key-security backing label, public key fingerprint, RAM token-cache presence and expiry, and any current access issue.
- Manual token renewal calls the existing `RecipientViewModel.renewTokenManually(binding)` operation.
- Local grant removal uses the existing `unlinkDevice(binding)` operation and a confirmation that explicitly distinguishes deleting local metadata/token from Owner-side server revocation.
- Its security explanation mirrors the actual `SecureBindingStore` and `InMemoryTokenVault`: Android Keystore AES-256-GCM protects persisted non-token binding metadata; short-lived Recipient tokens remain in RAM; server authorization is still authoritative for protected-page requests.
- No token value, key alias, made-up identity, avatar URL, last-access timestamp or unsupported remote profile operation is displayed.

Source read-back confirms the RecipientArea enum entry, route, navigation icon and `RecipientProfileV2` implementation in `FolioVaultAppRoot.kt`. No build/test/render was run; this is not runtime verification.

## 19. Navigation semantics and compact-layout implementation — 2026-12-05

- Compact bottom navigation uses equal-width tabs rather than requiring horizontal scrolling. Owner labels shorten to Home/Docs/Chat; Recipient labels retain Home/Library/Chat/Profile. Every tab keeps a minimum 52dp touch height.
- Expanded sidebar and compact bottom navigation are semantic selectable tabs with selected state; visible text labels remain the accessible names.
- Workspace headers use translucent pearl surfaces; dense data and PDF pages stay on stable G3/matte surfaces. The default Owner bust portrait exposes an accessible description.
- This is source implementation, not verified accessibility conformance. TalkBack, text scaling, keyboard/pointer operation and real composited contrast are still to be checked after the full UI implementation.
## 22. Owner portrait EXIF normalization — 2026-12-05

- Local Owner portrait ingestion samples large images to a maximum 1600px dimension and now normalizes EXIF orientations 2–8 before the crop-position interface appears.
- The app uses the platform `android.media.ExifInterface(InputStream)` available at minSdk 24; a second content-resolver stream is used for pixel decoding.
- Transformed source bitmap is recycled after orientation normalization. Existing local JPEG compression, private-file persistence and configurable byte cap remain unchanged.
- Source read-back confirms the new decoder implementation; provider compatibility and actual memory behavior remain runtime verification items, not yet tested.
## 23. Transient credentials, upload modal and selection semantics — 2026-12-05

- Recipient grant selection uses the actual `selected` binding ID for visual/semantic selected state; no unavailable selection variable remains.
- The Owner upload modal refuses outside/back dismissal while an upload is in progress.
- Owner credential rotation fields are transient (not saveable), cleared when the Security surface leaves composition, and the sensitive-input flag is reset on disposal. The Activity's `FLAG_SECURE` remains driven by sensitive input state.
- Owner PDF bytes are held in a bounded buffer (20 MiB max) and zeroed by OwnerViewModel after upload completion/cancellation/failure; a buffer submitted during another busy operation is zeroed immediately.
- These source-level changes have been read back from GitHub. No compile/test/runtime validation has been run.
## 24. Credential and upload buffer disposal rules — 2026-12-05

- The Owner Security UI keeps current/new/confirmation passphrase strings in non-saveable Compose state. Leaving the screen clears the strings and resets sensitive-input state; `FLAG_SECURE` remains driven by state in MainActivity.
- Owner PDF upload propagates coroutine cancellation and zeroes the source byte array in a `finally` block. Busy-operation rejection zeroes any distinct incoming byte array without taking ownership of the current upload buffer.
- Async/destructive dialogs refuse back/outside dismissal while an operation is active. The code path remains server-authoritative; UI dismissal does not imply a server operation was cancelled or rolled back.
- These are static source/read-back observations only; memory forensics, actual cancellation timing and UI behavior remain unverified.
## 25. Owner cached-data refresh state — 2026-12-05

- Overview, Documents list/detail, Bound Devices and Owner Messages device choices distinguish initial load from refresh of already loaded records.
- During refresh, cached records remain visible with a non-destructive progress panel. On failure, the UI identifies the records as the last successfully loaded version; it does not substitute fabricated or blank data.
## 26. Restrained G0 droplet/refraction microdetail — 2026-12-05

- The ambient background now has five low-opacity droplet-like lens forms with subtle refraction edges and specular highlights. They are intentionally confined to the G0 Canvas, away from the central content focus.
- G1 controls and G3 data surfaces are later layers; the PDF reader uses its independent matte surface and omits the natural-photo scene. Droplet texture therefore does not become a content overlay.
- This is an authored static atmosphere detail. Its real-world visual balance is still pending device rendering.
## 27. Service-health snapshot semantics — 2026-12-05

- Owner Overview distinguishes initial health loading, refresh-in-progress when a previous response exists, and failed refresh with last successful health snapshot.
- The ViewModel retains the previous service-health DTO on request failure and exposes a separate `healthError`; UI copy does not imply the stale response is current.

## 28. Entry-point status correction — 2026-12-05

Section 1's former note about a stale `MainActivity.kt` is superseded: the current entry point is integrated with `FolioVaultExperienceRoot` from `ui/experience`. Historical `ui.v2` implementation details in earlier dated sections record the previous rebuild iteration only; they are not the current source path or a template for new UI work. Current wiring was fetched back from GitHub; no Gradle compile or runtime validation has been run.

## 29. G0 droplet layer z-order — 2026-12-05

- Droplet microdetails are rendered in a separate `FolioVaultAtmosphereDetails` layer after the natural-photo/pearl veil and before Owner/Recipient content, so they remain visible against the atmosphere without being composited onto information panels.
- The call is disabled while the protected Reader is open; its matte G4 page surface remains free of this texture.
## 30. 3D welcome/reveal motion state — 2026-12-05

- Welcome camera movement precedes orbit interaction; the orbit gesture is enabled only once the camera reaches its home point. If system animations are disabled, the camera snaps to its settled pose.
- The authorization reveal stages radial-lock/pin movement before the door swing and holds briefly at the unlocked threshold. The Lamp and PDF reader are separate; the vault reveal does not change document authorization.
- Coarse accessibility state descriptions follow the same mechanical-unlock and door-swing boundary, not an earlier approximate threshold.
## 31. Recipient Library search-selection semantics — 2026-12-05

- The selected grant is always resolved within the current filtered list. A selected item hidden by search cannot remain visible in the split-pane detail view or be the target of selected-item actions.
- The first current match is selected when the previous selection is outside the filtered set; no-match state clears detail content. This uses local persisted grant data and does not imply a remote search endpoint.
## 32. Owner portrait operation modal — 2026-12-05

- Local portrait read/decode, resize/re-encode and delete operations block parent navigation with a non-dismissible busy dialog until their work completes. Crop/save remains inside the existing non-dismissible crop dialog.
- This reduces the risk of disposing the profile screen while a source or avatar bitmap is being used by the local store.
## 33. Navigation group accessibility — 2026-12-05

- The adaptive sidebar and compact bottom-bar are selectable groups; each tab declares `Role.Tab` and selected state with text-based accessible labels.
## 34. Blue-core band and rose-metal lock accents — 2026-12-05

- The procedural vault now includes a low-alpha cyan horizontal band crossing the blue crystalline core/inner rails, behind the translucent door.
- Door lock, retracting pins, hinge and fasteners use restrained rose-metal PBR rather than gold, reflecting the approved reference board's pink metallic lock detail.
- This is an implementation choice to better match the saved reference image; no security authorization or mechanical timing behavior changed.
## 35. Reader close/privacy interaction boundary — 2026-12-05

- During reader close or privacy veil, controls that change or fetch protected page state are disabled: Previous/Next, zoom controls, gestures, page retry and newly composed page requests.
- Lamp retraction remains the prerequisite for closing the Reader; no page data or authorization is moved client-side.
## 36. Explicit confirmation for unavailable Recipient grant cleanup — 2026-12-05

- Removing a Disabled/Revoked grant from the Recipient device now requires explicit local-removal confirmation, states its local-only effect and is blocked while a storage operation is busy.

## 23. Continued official research and source-level interaction corrections — 2026-12-05

The official research update is preserved in `FOLIOVAULT_CONTINUED_UI_SOURCE_REVIEW_AND_RESEARCH_ADDENDUM_2026-12-05.md`. It adds current official evidence and keeps platform guidance separate from FolioVault decisions:

- Apple: Liquid Glass is a functional/navigation layer, not the content layer; standard content materials remain legible and custom translucency should be limited.
- Fluent 2: Solid, Acrylic, Mica and Smoke have distinct roles; Acrylic is transient/frosted, Mica is an opaque base, and Smoke dims blocked content.
- Android: size classes are based on dynamic app-window dimensions; width and height both matter. Foldable state, separating bounds, occlusion and tabletop/book postures must be considered.
- GNOME/KDE: preserve function from narrow to wide, start constrained, avoid excessive panes, provide actionable empty states and avoid button overload.
- Compose: spring/tween/keyframes/snap serve different motion purposes; semantics should communicate role and state.
- WCAG 2.2 normal/large text contrast thresholds and Android 48dp touch-target guidance are included. Source-colour contrast calculations are documented with the exact colour pairs and explicitly do not substitute for rendered-pixel checks.

The implementation addendum also records recent fixes to PDF upload preparation/cancellation/byte zeroization, compact Recipient Library filtered selection, privacy-veiled Reader controls and sensitive-field busy-state behavior. Source-readback is not compile/runtime proof.

**Known adaptive limitation:** `FolioFoldInfo` currently observes separating orientation/state and hinge width/height, then inserts layout gutters. It does not yet use absolute hinge start/end coordinates or occlusion type to align all screens exactly. Do not declare physical book/tabletop posture support complete until this is refined and accepted on real hardware.

## 37. Recipient local binding/token write failure behavior — 2026-12-05

- A successful server activation is not treated as a completed local Recipient grant until its encrypted binding is stored. If persistence fails, the corresponding RAM-only token is cleared; user copy explains that a new one-time activation code may be required.
- A token obtained through successful renewal is also cleared if its refreshed binding metadata cannot be persisted. The UI removes that token from its local active-token snapshot.
- Local DataStore read/write errors during activation, token renewal or document metadata refresh no longer leave the corresponding Recipient interaction indefinitely busy; coroutine cancellation still propagates.
## 38. Chat asynchronous failure semantics — 2026-12-05

- Owner and Recipient chat asynchronous operations distinguish coroutine cancellation from ordinary repository exceptions; cancellation propagates and ordinary exceptions clear the chat-busy state.
- If a server-side request/decision is confirmed but the subsequent timeline/inbox refresh throws, the user sees a completed-mutation/failed-refresh message instead of a generic failure that could cause duplicate server requests.

## 24. Coordinate-aware foldable book posture and protected Reader — 2026-12-05

The uploaded source specifies an unfolded Foldable two-pane experience and a compact interface when folded. It also specifies width/height-driven adaptation rather than device-name branching. The current source implements a separating vertical-fold book posture using absolute `FoldingFeature.bounds`: a safe-inset-adjusted left navigation/context pane, a hinge-width gutter and a right task pane. Owner and Recipient headers are split at that same gutter. Reader places document/page controls, zoom and Lamp actions on the left and protected server-rendered pages on the right. Shared zoom state is updated by both explicit controls and pinch gestures. Four nested list/detail/inbox split-pane paths are disabled during a vertical book posture to avoid a second split crossing the hinge.

Folded/non-separating windows use the normal width-based compact fallback. Tablet windows without a separating vertical hinge keep the existing adaptive sidebar and internal split panes.

**Remaining limits:** absolute horizontal hinge coordinates are collected but tabletop top/bottom positioning is not yet implemented; current horizontal-fold spacing is a fallback only. Dialogs and some system windows may still span the book hinge. Source read-back/static scans do not prove compilation or physical behavior. Detailed implementation record: `FOLIOVAULT_FOLDABLE_BOOK_POSTURE_AND_READER_UPDATE_2026-12-05.md`.

## 39. Remaining async ViewModel failure states — 2026-12-05

- Owner document, health, activation-code, access-enable/disable, device-revoke, credential-rotation, session-revoke and device-policy operations expose exception states without leaving the UI busy.
- Recipient local bootstrap and unlink distinguish encrypted-local-storage failure from server authorization; local unlink does not imply server revoke.
## 40. Owner credential visibility state — 2026-12-05

- Passphrase visibility toggles reset to hidden when the Security screen leaves composition and whenever the Owner credential version/authentication state changes. Credential strings and sensitive-input state are cleared at the same time.

## 25. Folded compact fallback and shared Reader controls — 2026-12-05

The vertical-fold book layout is chosen only when both physical panes have sufficient available width. When a reported vertical fold does not yield usable book metrics and the app window is below 600dp, the UI falls back to compact navigation/Reader controls, matching the source's folded-device requirement. A wider window with an unusable two-sided fold receives an expand-window prompt rather than a layout that intentionally draws important content through the hinge.

Reader controls are now a standalone `ReaderControlsV2` composable. The compact toolbar and book-side control panel share a single page/zoom/Lamp state; pinch zoom updates the same zoom value as the explicit controls. Right-side page rendering remains separate, continuous and server-backed. Absolute left/right hinge widths are used explicitly.

Horizontal tabletop placement and modal-window hinge anchoring remain pending physical acceptance. Source read-back is not compilation or runtime proof.

## 41. Protected page renewal and stale-result policy — 2026-12-05

- Expired-token document metadata refresh propagates the true renewal result rather than returning only the original expiry error.
- Page-fetch errors are applied only while the original server/device/document binding is still the active non-veiled reader. A late response for a closed or replaced document is discarded.
- If automatic renewal produced a RAM token that could not be persisted to the encrypted grant, the Repository clears it and the ViewModel also removes its ID/expiry from the UI grant snapshot.

## 42. Zero-based experience source and legacy-path cleanup — 2026-12-06

- The governing inputs for this implementation were the uploaded `refimg.zip` reference collection, the user-provided `Pasted text(2).txt` zero-reuse instructions (which end with a truncation notice), and this research/design specification. The image archive was treated as visual reference material, not as a production asset pack. The light-mode Premium Light Glass × Natural Atmosphere direction remains distinct from the blue crystalline system core.
- The active `main` source path is `FolioVaultExperienceRoot` under `ui/experience`; the former `ui/screens`, `ui/theme` and `ui/v2` packages are absent. Current Owner/Recipient screens are composed from the verified ViewModel/API contracts; unsupported cloud-folder and cloud-profile features remain omitted.
- All 34 non-main branch tips and `main` were checked after cleanup. No legacy UI package paths, old UI font directory, old colors resource or enumerated legacy launcher/vault visual assets were found at any of the 35 current branch tips. The cleanup commits are additive; historical parent commits remain reachable in Git history, so this is a live-branch-tip cleanup, not a claim that Git history has been rewritten or purged.
- The Welcome vault now approaches from a wider camera distance using SceneView's smooth camera-node transform. The orbit manipulator stays detached during the scripted move, is attached only after the approach settles, and is bypassed to the home pose when reduced motion is enabled. The post-authorization reveal begins from the settled camera pose instead of replaying the approach.
- Source-level corrections made in the 2026-12-06 main sequence: protect the Owner's visible one-time activation code with `FLAG_SECURE`; clear the Recipient activation code on the explicit UI Back path; make Owner PDF upload buffer ownership transfer explicit and claim the shared busy state synchronously before launching the upload coroutine; use Compose `transformable` with panning disabled at fit zoom so document scrolling remains available, and clamp pan after zoom-out; reset activation-code copy feedback for each new activation reference.
- These changes were read back from GitHub source. The project test gate is unchanged: no Gradle build, lint, test, CI, emulator, rendered UI, APK or physical-device acceptance has been claimed. The uploaded instruction text is truncated, so unknown later requirements and exact omitted Lamp dimensions/timings remain open rather than invented.

## 43. Tablet library and cross-version launcher identity — 2026-12-06

- Owner Documents and Recipient Library now use adaptive multi-column LazyVerticalGrid layouts with a 256 dp minimum card width. The compact phone layout remains a single column; available tablet/expanded pane width creates additional columns. Search and state identity continue to use the current loaded document IDs and device-binding IDs.
- The remaining legacy density raster icons were still a generic document-and-shield design on pre-adaptive-icon devices. All ten normal/round PNGs across mdpi, hdpi, xhdpi, xxhdpi and xxxhdpi were removed. Generic `mipmap-anydpi` layer-list fallbacks now compose the new pearl gradient background and the crystalline blue-core vector foreground; API 26+ retains the separate adaptive icon/monochrome definitions. These launcher resources were read back from GitHub; no APK/icon-mask runtime check has been run.
- Removed the unused Android Manifest `tools` namespace. No business/auth/security API contract was changed by the grid or icon resource updates.
- The Reader's procedural hanging Lamp now includes an explicit bulb sphere and visible on/off material state. Bulb, cable, shade, halo and reader-canvas illumination all derive from the single `lampPosition` animation/state; the PDF page bitmap is not edited or persisted.
- Cross-branch consistency cleanup: all 34 non-main tips now use the same current pearl/blue-core launcher vectors and adaptive/fallback resource definitions as main. Legacy density PNG assets were removed; stale splash and platform theme resources that depended on deleted old color/mark files were replaced with the new light theme and new vault foreground. The pre-existing Activity theme style aliases were retained on these divergent historical branches only to keep their manifests resolving.
- A final tree-path audit of all 35 live branch tips found zero old UI package directories, old named screen/component Kotlin files, UI font folder, old colors resource, old splash/vault art, or density-specific raster launcher PNGs. This does not rewrite or purge prior commits from Git history.
- Owner and Recipient workspace destination changes now use a restrained 260 ms fade/8 dp horizontal settle. Route identity includes Owner document selection, Recipient Library detail visibility and Recipient conversation selection, rather than animating only the high-level tab. The transition reuses the live system reduced-motion observer; when animations are disabled both properties snap to their final values. This is a Compose source integration, not a runtime-render acceptance result.
- Route motion is now applied once at the root to the complete experience state: Welcome, Owner/Recipient credential/access, server-confirmed authorization reveal, Owner/Recipient workspaces, and the protected Reader. The route key also tracks selected Owner document details, Recipient grant selection/detail and Recipient conversation selection. Workspace-only nested wrappers were removed to avoid double-animating nested screens. The 260 ms fade/8 dp settle snaps immediately whenever Android's live reduced-motion setting disables animations.
- Transient modal styling is now shared across confirmation, activation-code, portrait-crop and Owner chat request dialogs: 96%-opaque porcelain G2 surface, 28 dp signature-glass shape, explicit primary/secondary text contrast and the transient elevation token. The chat target dropdown follows the same material. Blocking dialogs retain the native modal scrim; the design does not claim a live backdrop blur.
