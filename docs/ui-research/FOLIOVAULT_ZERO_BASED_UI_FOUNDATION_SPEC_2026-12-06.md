# FolioVault — Zero-Based Presentation Foundation and Acceptance Sheet

**Date:** 2026-12-06  
**Repository:** `shadman122001/foliovault-backend`  
**Branch:** `main`  
**Status:** Design foundation for the new presentation architecture; not an implementation-completion claim.

## 1. Authority and boundary

This is the Stage 1/Stage 2 design artifact for the zero-based UI rebuild. The governing inputs remain the approved Blue System Core and Milky Opalescent Vault references, the Premium Light Glass × Natural Atmosphere direction, the zero-based UI research/design spec, and the current API/ViewModel/security contracts.

The old presentation implementation is not a design template. The current `ui.v2` tree may be inspected only to identify verified product behavior, API wiring, security invariants and source requirements; its layouts, component compositions, navigation structure, styling or screen implementations must not be copied, rearranged, recolored or treated as a scaffold. New work belongs under a separate `ui/experience` package until every role/feature path is ready for an intentional entry-point switch.

No UI source change in this foundation sheet implies that a build, test, screenshot, emulator, TalkBack or physical-device check has run.

## 2. Design token sheet — initial authored proposal

The following numeric values are a new implementation proposal for review, not numbers claimed to have come from the truncated user TXT. They must be evaluated against the full-resolution reference boards and rendered composites before final acceptance.

### 2.1 Semantic colour roles

| Token | Proposed value | Role |
|---|---|---|
| `canvasPearl` | `#F5F2EC` | Warm atmospheric base / fallback |
| `canvasCool` | `#EEF2F2` | Cool secondary base |
| `surfacePorcelain` | `#FFFDF9` | Opaque information/content surface |
| `surfaceMist` | `#EDF2F4` | Subtle tinted content grouping |
| `surfaceIce` | `#DDEAF3` | Blue-core support tint / selected background |
| `inkPrimary` | `#203448` | Primary text and high-emphasis icons |
| `inkSecondary` | `#596B7B` | Body-secondary text |
| `inkTertiary` | `#718190` | Non-essential metadata only; not long-form body copy |
| `blueCore` | `#235FAE` | Primary cobalt action/technology accent |
| `blueCoreDeep` | `#1C4F95` | High-emphasis cobalt / active state |
| `blueLuminous` | `#61C8E3` | Small-area core light cue, not small text |
| `opalRose` | `#EAD5DE` | Restrained rose optical accent |
| `opalLilac` | `#E1DDF0` | Restrained lilac optical accent |
| `opalCyan` | `#D5EAEC` | Restrained cyan optical accent |
| `lineSoft` | `#D9E0E2` | Content boundaries |
| `focusRing` | `#235FAE` | Visible keyboard/pointer focus |
| `success` | `#24664D` | Success state (always pair with text/icon) |
| `warning` | `#805418` | Warning state (always pair with text/icon) |
| `danger` | `#A23843` | Error/destructive state (always pair with text/icon) |
| `scrim` | `#172B3D` at a controlled alpha | Blocking-modal dim layer |

**Initial source-colour contrast calculation** (opaque pairs only; relative luminance formula):
- `inkPrimary` on `surfacePorcelain`: 12.56:1.
- `inkSecondary` on `surfacePorcelain`: 5.42:1.
- `inkSecondary` on `canvasPearl`: 4.93:1.
- `blueCoreDeep` on `surfaceIce`: 6.59:1.
- `success`, `warning`, `danger` on `surfacePorcelain`: 6.71:1, 6.46:1 and 6.49:1 respectively.
- `blueCore` on `surfacePorcelain`: 6.23:1.

These values are token-pair calculations only. They do not establish contrast on photographs, translucent G1/G2 materials, anti-aliased text, shadows, gradients, or final device pixels. Any pair that fails once composited must be corrected before acceptance. Colour is never the sole status indicator.

### 2.2 Typography

Use one primary sans-serif family for the information system, with a restrained editorial display treatment created through scale, spacing and weight rather than novelty fonts. System font scaling remains authoritative.

| Role | Size / line height | Weight | Use |
|---|---:|---|---|
| Display | 40 / 48 sp | Medium | One short welcome/brand statement |
| Screen title | 30 / 38 sp | Semibold | Main destination title |
| Section title | 22 / 30 sp | Semibold | Major content groups |
| Card/title | 18 / 26 sp | Semibold | Document and conversation identity |
| Body | 16 / 24 sp | Regular | Paragraphs and primary descriptive content |
| Supporting | 14 / 20 sp | Regular/Medium | Labels, helper and secondary status |
| Metadata | 12 / 16 sp | Medium | Dates, counts and technical metadata only |
| Button | 14 / 20 sp | Semibold | Action labels |
| Technical ID | 12–13 / 18 sp | Medium, tabular | Fingerprint/ref, never the primary title |

Do not use light/thin weights for small text. Essential labels and document titles must wrap at larger font scales rather than clip.

### 2.3 Spacing, shape, elevation and control tokens

- Spacing scale: 4, 8, 12, 16, 24, 32, 40, 48 and 64 dp.
- Compact content gutter: 20 dp baseline, reducing only when the actual app window demands it.
- Expanded content gutter: 28–36 dp, bounded to a readable maximum content width.
- Touch target: at least 48 × 48 dp; primary actions should be larger where practical.
- Shape family: small 12 dp; control 16 dp; content panel 22 dp; signature glass 28 dp; circular controls only for compact icon actions.
- Elevation hierarchy: stable G3 content 0–2 dp; G1 glass 6–10 dp; transient G2 12–16 dp; modal scrim is a separate layer.
- Borders: use one-pixel/one-dp quiet boundaries on opaque surfaces; glass borders are slightly brighter than their fill. No thick decorative outlines.
- Focus: visible cobalt ring with a restrained offset; selected/pressed/disabled must also communicate through shape, label and state semantics.
- Timing: short touch feedback 100–160 ms; small surface transitions 160–240 ms; content transitions 220–320 ms. These are proposed UI feedback bands, not the unspecified Lamp/vault sequence values from the incomplete source.
- Reduced motion: replace spatial movement with an immediate state change or a short low-distance fade. Function and state must remain identical.

## 3. Material specification G0–G4

| Layer | Construction | Allowed use | Explicit exclusion |
|---|---|---|---|
| G0 — Atmosphere | Real licensed nature photography behind a neutral pearl gradient/veil; offline/error fallback is a native quiet gradient. | Welcome and peripheral workspace atmosphere only. | No dense text directly on scenery; no continuously animated wallpaper; omit the photo in the PDF reader. |
| G1 — Signature glass | Bounded milky translucent porcelain with a static directional sheen, a gradient pearlescent edge highlight, soft shadow and stable tint. It is not native/live backdrop blur or physically simulated 2D refraction. | Vault controls, one persistent navigation layer, selected floating reader controls. | Dense rows, full-page dashboards, stacked glass surfaces or paragraph content. |
| G2 — Soft acrylic | Slightly stronger short-lived frosted/tinted surface with a restrained static top sheen and gradient edge highlight; high enough opacity for compact action labels. | Contextual menu, popover, anchored tool palette, small transient actions. | Long forms, dense menus with low contrast, permanent card stacks. |
| G3 — Stable content | Near-opaque porcelain/mist surface with quiet boundary and predictable text contrast. | Document lists/details, forms, health/security status, devices, conversations, messages, upload/activation states. | Artificial blur or photographic texture behind information. |
| G4 — Reading | Matte neutral page environment with faithful server-rendered page image; minimal chrome. | Protected continuous reader. | Nature photo, droplets, glass blur, overlays that change page fidelity or any page disk cache. |

Compose `Modifier.blur` is not backdrop blur. The initial foundation uses tint, a controlled edge highlight and shadow; any actual backdrop/refraction implementation requires a separately bounded technical proof and device-performance review. Avoid per-row blur and avoid continuous optical animation.

## 4. Natural atmosphere and asset/privacy sheet

Use the already documented authentic sources, not generated scenery:
- **Welcome source:** Banff alpine lake/mountain photo by Sergey Pesterev; the exact source page and static CDN URL are recorded in `NATURAL_PHOTO_ASSET_MANIFEST.md`. It is used on the Welcome/role-selection scene.
- **Owner source:** misty evergreen forest photo by Martina Nette is used only on authenticated Owner Overview/Documents at restrained opacity.
- **Recipient and secondary Owner destinations:** use their own photo-free cool-pearl, opal or warm-neutral gradient treatments rather than reusing one full-screen photo on every route.
- **Reader:** the protected Reader never requests or renders a nature photo and keeps its matte G4 canvas.
- The protected reader must not render the active photo.
- Every photo needs source page, creator, license, download/check date, checksum if bundled, and compact/medium/expanded focal crop note.
- CDN delivery sends normal connection metadata (including IP/request headers); no FolioVault document IDs, tokens, device IDs, labels or profile details may be included in its request.
- Offline/error fallback must remain a useful quiet pearl/cream G0 background. Local WebP bundling can be decided separately after provenance, size and checksum review.

## 5. Product screen-to-capability and state matrix

The screen structure is a new composition. Its information/actions must be derived from the current `OwnerUiState`, `RecipientUiState`, DTOs, repository and backend contract.

| Area | Verified content/actions | Required states | Material |
|---|---|---|---|
| Shared entry | Brand/role choice; Owner and Recipient remain separate | Initial, reduced-motion, image-fallback | G0 + bounded G1 |
| Owner sign-in | Passphrase, server URL only where connection configuration is supported | Session check, idle, busy, rejected credential, connection error | G1 input shell + G3 form content |
| Owner overview | Real document count/list, actual service health, actual recent records | Initial loading, cached refresh, fresh, stale-on-error, genuinely empty, retry | G3; G1 nav only |
| Owner Documents | Real document list/search/filter/detail | Loading, empty, no match, fetch error, stale cache, selected detail | G3 |
| Owner Upload | PDF source selection, title, recipient label, shared note, bounded upload, actual result | Picking/preparing, ready, submitting, success, failure, cancel blocked while busy | G3 form; G2 file actions |
| Owner Activation | Real returned one-time code/ref/expiry, copy/share lifecycle | Generating, code available, expiry, copy feedback, dismissed/cleared | G1 bounded secret surface + G3 details |
| Owner Devices | Actual bound devices, key fingerprint/security level, last-seen when returned, revoke | Loading, empty, cached, error, selected detail, revoke confirmation/busy/result | G3 |
| Owner Security | Credential rotation, revoke all sessions, sign out | Idle, editing, validation error, busy, success/failure, transient secret cleared | G3 |
| Owner Profile | Local-only portrait picker/crop/position/size cap/remove; actual credential version | Loading, default portrait, selected portrait, crop, saving, error, delete confirmation | G3 with bounded G2 crop overlay |
| Owner Chat | API-backed inbox/conversation/request/decision/message/presence only from DTO | Initial loading, empty, stale, failed, pending request, sending, accepted/rejected, refresh partial-success | G3; small G2 contextual actions |
| Recipient Bootstrap | Encrypted local grants and saved server URL | Bootstrapping, success, local-storage failure, retry | G3 |
| Recipient Activation/Add access | Server URL and one-time code, device binding via existing proof flow | Idle, input, busy, invalid/expired, server accepted/local persist failed, success reveal | G1 bounded activation panel + G3 details |
| Recipient Home/Library | Actual local grants, metadata/access issues, search/filter, add access | Loading, empty, no match, bound, disabled/revoked, local-storage error, cached state | G3 |
| Recipient Grant detail | Title/label/note/page count/security level/fingerprint/token expiry/access issue where returned | Selected, renewal, renewal error, local unlink confirmation/busy/result | G3 |
| Recipient Profile | Device-centric details only; local bindings, key security, RAM-token presence/expiry, local unlink | Loading, no bindings, selected, storage error, unlink confirm/result | G3 |
| Recipient Chat | Existing device-signed request/timeline/decision/send operations | Loading, empty, pending, accepted/rejected, send failure, partial success, presence only if returned | G3 |
| Protected Reader | Continuous page images from server, page loading/error/retry, Previous/Next, zoom/reset, bounded pan, privacy veil, integrated Lamp | Opening, pages loading, page errors, veil, renewed/revoked, close pending Lamp retract, closed | G4 pages; G1/G2 chrome only |

### Explicitly unsupported / do not design as working

No remote folder CRUD, cloud-synced Owner profile, Recipient user-account profile, favorites, trash/recycle bin, cloud sync, shared-document discovery, fabricated unread counts, fake storage quota, sample contacts/messages/documents, or invented online status. The user can later approve separate backend/API additions, but this UI phase must not imply that these features exist.

## 6. Navigation and adaptive composition sheet

Selection follows available app-window width and height plus the actual folding feature/occlusion, never device model or an `isTablet` flag.

| Window/posture | New composition | Pane rule |
|---|---|---|
| Compact phone | One primary surface, a single compact bottom navigation layer for the active workspace | Navigate list → detail; do not compress both panes. |
| Medium | One pane by default; optional navigation rail only when it leaves enough readable content width | Height must also permit the secondary pane; otherwise one pane. |
| Expanded | One persistent sidebar and purposeful content relationship | Library+detail, inbox+thread, or devices+detail only if both panes are genuinely usable. |
| Vertical book posture | Pane alignment based on real hinge bounds and occlusion; no interactive content under the hinge | Left navigation/context + right selected task when both pane minima pass. |
| Horizontal tabletop posture | Real top/bottom pane placement relative to hinge bounds and occlusion | Use only when each region fits its role; otherwise return to width-driven one-pane composition. |
| Landscape / compact height | Collapse secondary chrome, keep actions reachable, allow scroll | No forced two-pane layout merely because width is large. |
| Large text / IME visible | Content-first single pane or scrollable reflow | Never rely on fixed heights or clip essential values/actions. |

Preserve selected record, list query and scroll context when the window resizes or the posture changes. Recompute pane allocation from current app-window bounds; never span a fully occluding hinge. Navigation patterns must not compete: no simultaneous drawer + bottom bar + floating rail + second nav row.

## 7. Accessibility and visual acceptance sheet

- Source-token contrast targets: WCAG 2.2 AA (4.5:1 normal text, 3:1 large text); essential graphic boundaries/focus cues should meet applicable non-text contrast expectations. Final rendered composites must be sampled after every veil/translucent overlay.
- All meaningful controls have visible text or a semantic accessible name, role, selected/disabled/busy state and logical traversal order.
- Headings use heading semantics. Network status/error announcements use a polite live region; destructive/security outcomes are announced without relying on color.
- Minimum touch target 48 × 48 dp; no gesture-only critical function.
- Test 1.0–2.0× system font scaling in design review; essential titles/labels wrap, actions remain visible, and content can scroll.
- Keyboard/pointer focus is visible and logical. Closing a dialog/sheet returns focus to the launching control where possible.
- Every motion has a reduced-motion equivalent; authorization state remains explicit without animation.
- Reader remains operable without pinch/drag; privacy veil has a named status/return action and Lamp can be controlled with accessible buttons.
- Large photo complexity is veiled; no important text uses photo pixels as the only background.
- Contrast and touch targets must be checked on final rendered screens; token math alone is not conformance evidence.

## 8. Rendering and performance budget

Initial engineering guardrails (to be refined against actual target hardware):
- One atmospheric photo request per active app scene at most; no animated/video wallpaper.
- No live backdrop blur across the entire screen; no per-row blur; G2 effects stay on bounded transient surfaces.
- No continuous parallax, looping particles, pulsing refraction or infinite ambient animations.
- The selected static photo must use `FolioExperienceNaturalPhoto.kt`: at most one HTTPS request for the active scene, a hard 12 MiB encoded-response cap (including responses without Content-Length), maximum 1600-pixel edge, RGB_565 decode and RAM-only ownership/recycling. Do not prefetch both variants, add a Coil disk cache or write a local image copy. G4 reader must avoid the photo request.
- Keep 3D SceneView confined to the vault entry/reveal stages; dispose scene/native resources when the stage is removed.
- No PDF page bitmap disk cache; keep the existing server-rendered, memory-only page flow and privacy-veil clearing.
- Avoid per-frame layout work; use draw/layer transforms for purely visual motion where appropriate.
- Before acceptance, measure cold-start image cost, memory, scroll jank, SceneView GPU/resource behavior and lower-end device frame stability. Do not claim any budget passed before measurement.

## 9. Architecture boundary for Stage 2

Build a separate `com.example.ui.experience` presentation package. It must not import:
- `com.example.ui.v2` composables/themes/components.
- removed legacy `com.example.ui.screens` or `com.example.ui.theme`.
- any historical redesigned shell/design-system components.

It may import only the existing data DTOs, `OwnerUiState` / `RecipientUiState`, the two ViewModels, verified security data types, and approved Android/Compose platform dependencies.

Proposed source organization:
- `design/`: semantic color/type/spacing/shape/motion tokens, theme, G0–G4 material components.
- `navigation/`: owner/recipient routes, adaptive navigation, window/hinge policy.
- `shared/`: headers, status/empty/error/loading surfaces, confirmations, form controls, time/identifier presentation.
- `vault/`: welcome, role choice, genuine authorization/progress and failure.
- `owner/`: sign-in, overview, documents/detail, upload, activation, devices, security, local profile, chat.
- `recipient/`: bootstrap, activation/add access, home/library/grant detail, device profile, chat.
- `reader/`: protected continuous page reader, controls, privacy veil and one authoritative Lamp state model.
- `FolioVaultExperienceRoot.kt`: role/state composition entry point, wired to the existing ViewModels only after the new root and minimum route surfaces exist.

No existing composable layout should be used as a temporary placeholder. New routes should enter production only when their actual state/action path is ready; unsupported features are omitted rather than represented by fake views.

## 10. Implementation sequence / gate

1. Finish requirements/product map, state coverage, design tokens/material spec, photo privacy, adaptive composition, accessibility and performance sheets (this file records the first source-level proposal; detailed reference-board comparison remains required).
2. Author new design primitives and a new theme under `ui/experience/design`, with no old UI imports.
3. Author new adaptive navigation and shared loading/empty/error/confirmation surfaces.
4. Implement role entry and real Owner/Recipient authentication/bootstrap states.
5. Implement Owner screens and Owner chat from existing ViewModel/DTO actions.
6. Implement Recipient library/grant/profile/chat screens.
7. Implement new protected continuous Reader and a single Lamp state machine, preserving memory-only pages, privacy veil and device-bound access.
8. Review every screen/state against the matrix, then switch MainActivity's presentation root to the completed new root.
9. Complete source diff audit and user visual review.
10. Only after the whole UI is accepted may the previously agreed section-wise CI/UI verification begin, then full CI, artifact integrity and physical-device acceptance.

The original user-uploaded master TXT is truncated mid-specification; exact Lamp timings/dimensions, some motion rules and later screen details remain unresolved. Do not invent those values. The implementation may use clearly labelled engineering defaults only where necessary for an approved prototype, with the unknowns explicitly kept open.

