# FolioVault — Zero-Reuse UI Design Blueprint
**Date:** 10 December 2026  
**Status:** Design baseline for the replacement UI; source implementation is not yet complete.  
**Scope:** Android Owner + Recipient experience, shared entry/vault, protected reader and integrated Lamp.  
**Authority:** User-approved master specification, project charter, approved Milky Opalescent Vault / Blue System Core references, and current API/ViewModel contracts.

## 1. Non-negotiable design decisions

- Light Mode only.
- No reuse of rejected screens, layouts, component compositions, navigation arrangements, or visual styling.
- Preserve only the existing API/repository, security, data models, cryptographic/device-binding behavior, and ViewModels after inspecting their contracts.
- Owner and Recipient are mutually exclusive top-level experiences. Never display both workspaces together.
- The visual identity is **Premium Light Glass × Natural Atmosphere**: creamy opal/pearl, restrained iridescence, authentic nature depth, soft daylight and precise glass architecture.
- Keep the outer **Milky Opalescent Vault** distinct from the inner **Blue System Core**. The outer world is calm and pearlescent; the core is engineered blue crystal/circuitry.
- No neon, dark industrial bank-safe, oversized combination wheel, decorative clutter, blanket blur, nested glass stacks, or AI-generated production photography.
- Glass is a functional layer, not a universal card treatment. Information-heavy content and PDF pixels stay stable and readable.
- No fake folders, documents, contacts, activity, unread counts, service metrics, or server capabilities.
- Do not run Gradle, lint, tests, CI, APK builds, or deployment until the complete Owner + Recipient redesign is implemented.

## 2. Material architecture

| Role | Design treatment | Approved placement | Explicit exclusion |
|---|---|---|---|
| G0 Atmosphere | Authentic static nature photo or quiet pearl/opal gradient with a controlled tonal veil | Welcome, role selection, peripheral workspace atmosphere | Busy imagery behind small text; video/animated wallpaper |
| G1 Signature glass | Bounded milky translucent layer, stable tint, precise edge light, readable foreground | Primary navigation, a small number of floating controls, vault/authentication layer | Dense document rows, long forms, full dashboard panels |
| G2 Soft acrylic | Short-lived, medium-frost layer with clear opacity | Context menu, compact popover, tool palette, transient action sheet | Persistent content panels or long paragraphs |
| G3 Stable content | Mostly opaque pearl/porcelain/sage-tinted surface with restrained border and shadow | Lists, forms, metadata, messages, settings, security, upload and error states | Blur for decoration |
| G4 Reading canvas | Matte, low-distraction surface containing faithful server-rendered PDF page images | Protected document reader | Blur, glass, photo, reflection, tint or decorative overlay on PDF pixels |

**Implementation truth:** Compose `Modifier.blur` blurs the composable's own rendered layer; it is not automatic backdrop blur. A dependable baseline is a stable tint, controlled alpha, fine border and restrained shadow. Any true backdrop effect must be separately researched and benchmarked before adoption.

## 3. Semantic design-token contract

Token names are established now; numeric values remain provisional until the replacement screens are composed against the full-resolution approved reference boards and real device screenshots.

### Color roles
- `canvasPearl`, `surfacePorcelain`, `surfaceOpal`, `surfaceSage`, `surfaceElevated`
- `inkPrimary`, `inkSecondary`, `inkTertiary`, `inkOnCore`
- `coreBlue`, `coreCyan`, `opalRose`, `opalLavender`, `opalIridescence`
- `success`, `warning`, `danger`, `focus`, `scrim`, `outlineSubtle`
- Separate G0/G1/G2/G3/G4 surface roles; never infer text color from a decorative gradient.

### Typography roles
- Display/brand, page title, section title, card title, body, body-emphasis, metadata, technical identifier, button and inline status.
- One coherent family; regular/medium/semibold weights. No thin body or metadata.
- All essential labels, recipient names, document titles, identifiers and status text must survive user font scaling without clipping.

### Geometry and motion roles
- Spacing scale, compact/comfortable content gutters, shape roles, border widths, elevation/shadow roles, icon sizes, minimum touch target, focus ring, motion duration/easing and reduced-motion equivalents.
- Minimum interactive target: 48 dp.
- No hard-coded fixed-height assumptions for text-bearing controls.
- Avoid perpetual parallax, pulsing blur, animated wallpaper and decorative particles.

## 4. Navigation and information architecture

### Shared entry
1. Calm atmospheric introduction with the vault silhouette in the distance.
2. Server connection and real health check; connection state is not represented as authentication.
3. Select exactly one role: Owner or Recipient.
4. Only successful real authentication/activation may trigger the authorized vault reveal.
5. A failed request remains in a truthful retry/error state; no mock workspace content appears.

### Owner workspace
- Overview: real document count, real active-grant count and only verified service health fields.
- Documents: uploaded PDFs, title, recipient label, note, page count, size, enabled state and actual activation status.
- Upload: PDF picker, title/recipient/note, real byte progress and server preparation status; clear byte buffers according to existing ViewModel ownership.
- Access & devices: actual bound devices, security level, fingerprint, document-level ban, global device-key ban, revoke/unban outcomes.
- Renewals & activity: real 24-hour renewal requests, decisions and notifications.
- Messages: real inbox, request state, timeline, moderation status and message send/accept/reject actions.
- Profile: local avatar only; never imply cloud sync or use avatar as Owner authorization identity.
- Security: credential rotation, session revocation and policy actions, with confirmation and honest state.

### Recipient workspace
- Local encrypted grant library; multiple independent document grants.
- Activation: server URL and single-use code; show only actual activation result.
- Document detail: real title, recipient label, owner note, page count, activation reference and current access status.
- Access renewal: actual request/approval/denial state; no promise of automatic renewal.
- Activity: real notifications and read state.
- Messages: real chat requests/timeline/presence fields only where returned by API.
- Local unlink: remove only the selected local device binding, with explicit consequence copy.

### Protected reader
- Continuous vertical sequence of prepared server-rendered page images.
- Reader controls remain separate from page pixels.
- Per-page loading/error/retry states are explicit; no generic infinite spinner in place of server preparation progress.
- Privacy veil remains active on pause/background and clears only through the existing ViewModel resume lifecycle.
- Lamp is one coordinated state machine: lamp body, suspension cable, bulb, position and page-region illumination must move in sync. The page image itself remains unmodified. Descend/retract is physical position motion, not just a bulb toggle.
- The supplied master file is truncated before all exact Lamp interactions are specified. Exact timing, placement, persistence and edge cases remain unresolved; do not invent those rules. Keep this as a documented implementation blocker until the complete source/approved reference details are recovered.

### Explicitly absent unless a future API contract proves otherwise
Remote folder CRUD, cloud profile sync, favourites, trash/recycle bin, cloud sync, storage quotas, fabricated progress percentages, and unsupported cross-user discovery.

## 5. Adaptive composition

Adapt from the app window and fold posture, not a device-name or `isTablet` Boolean.

| Available window | Composition |
|---|---|
| Compact | One pane, clear vertical task flow, reachable compact navigation |
| Medium | Wider single pane unless a real split improves the task |
| Expanded | Persistent side navigation and purposeful list/detail or inbox/thread panes |
| Folded/unfolded | Preserve selection and scroll state while reflowing; respect hinge/occlusion |
| Landscape/short height | Reduce secondary chrome, preserve scroll and critical actions; do not force unusable side-by-side panes |
| Large font | Wrap content, grow containers, keep 48 dp targets and logical focus order |

Canonical split candidates: library/detail, inbox/conversation and device list/detail. Compact layouts navigate between list and detail instead of compressing both.

## 6. Motion and vault authorization

- Motion communicates hierarchy, state, focus or spatial transition; it is not proof of authorization.
- Initial vault approach is reserved for the entry/authorization moment.
- A successful Owner session or Recipient activation may trigger the refined aperture/core reveal.
- Real document labels appear only after the authorized data state exists.
- Reduced-motion mode replaces depth/camera travel with direct/fade transitions without removing information or function.
- Performance-sensitive animation should update draw/layer properties where appropriate and avoid expensive work inside composable bodies.

## 7. Accessibility and quality contract

- WCAG AA contrast baseline: 4.5:1 normal text, 3:1 large text; evaluate the final composite including photo, veil, gradient and transparency.
- 48 dp minimum touch targets, visible focus, logical keyboard/pointer traversal and TalkBack labels/roles/state descriptions.
- Do not communicate status by color alone.
- Reader controls must not depend only on pinch/drag.
- Privacy veil and Lamp state must be announced accessibly.
- No protected PDF page alteration from visual decoration.
- Verify text scaling, compact/medium/expanded, fold postures, landscape, reduced motion and low-end performance after the UI milestone.

## 8. Preserved client contracts and lifecycle

- Preserve `OwnerViewModel`, `RecipientViewModel`, `VaultRepository`, API DTOs, Retrofit interface, Android Keystore key manager, request proof signer, encrypted binding store and memory-only token vault.
- Preserve `FLAG_SECURE` for sensitive Owner credentials/generated codes and Recipient activation/reader states.
- Preserve pause/background privacy veil callbacks and resume behavior.
- Owner session token and Recipient access tokens remain RAM-only; never put them in UI state persistence, DataStore, preferences, logs or saved state.
- Recipient bindings remain encrypted with Android Keystore AES-GCM.
- The protected PDF remains server-rendered pages; never introduce original PDF bytes, export/share, unprotected disk cache or client-side PDF source access.
- UI must expose only operations actually present in current ViewModel/API contracts.

## 9. New package plan

- `com.example.foliovault.design`: semantic tokens, light theme, G0–G4 materials, typography, shape and motion roles.
- `com.example.foliovault.components`: buttons, fields, stable information surfaces, status indicators, glass navigation and confirmation patterns.
- `com.example.foliovault.navigation`: role boundary, adaptive navigation and state-preserving destination model.
- `com.example.foliovault.entry`: welcome, server connection, role selection and authorization reveal.
- `com.example.foliovault.owner`: overview, documents, upload, devices/security, renewals/activity, messages and local profile.
- `com.example.foliovault.recipient`: activation, grant library/detail, activity and messages.
- `com.example.foliovault.reader`: continuous protected reader, privacy veil and integrated Lamp state machine.
- `MainActivity` becomes a thin lifecycle/security host and instantiates the preserved ViewModels.

No old `ui/experience` source is a dependency or design template.

## 10. Implementation sequence and acceptance

1. Establish the new token/material/component foundation.
2. Rebuild the shared entry, connection, role selection and truthful authorization reveal.
3. Complete every Owner destination and state.
4. Complete every Recipient destination and state.
5. Complete protected reader, privacy veil and integrated Lamp.
6. Complete adaptive phone/foldable/tablet/landscape/large-font compositions.
7. Source audit: all ViewModel/API actions connected; no fake data; no old UI source reuse; no weakened security/lifecycle behavior.
8. Review all screens against the approved reference boards and accessibility/performance contract.
9. Only after the full UI is complete, resume section-wise tests/build/CI and APK acceptance.

**Current state (superseded by the 10 December live continuation below):** the rejected `ui/experience/` source is removed from the isolated branch; `MainActivity` has been migrated to the new presentation root/theme while retaining secure-window and lifecycle wiring. The replacement UI is now in active source implementation, but Gate 2 is not yet complete. Build/test/lint/CI/APK remain frozen until the full replacement UI is complete.


## 10 December 2026 — initial replacement presentation source

- Added the new `com.example.foliovault.design` package with a Light-only semantic palette, atmospheric pearl/opal/sage base, stable G3 content surface and bounded G1 glass surface. Numeric values are initial source tokens, not visually accepted final calibration.
- Added `com.example.foliovault.presentation.FolioVaultRoot` as a new composition, not copied from the deleted experience package. It currently includes server-health-gated role entry, Owner passphrase gate, Owner overview/documents/activity/messages/security source surfaces, Recipient activation and grant library, plus a continuous protected-page reader with loading/error/retry and privacy veil.
- Migrated `MainActivity` to the new root/theme while preserving the existing `FLAG_SECURE`, lifecycle observer, focus-loss privacy veil and memory-only token/ViewModel setup.
- Owner document hydration now runs when a restored Owner workspace opens; overview metrics remain unknown (`—`) until real document data has loaded.
- Added source surfaces: Owner PDF upload with a bounded 20 MiB RAM buffer and ViewModel-owned clearing; local-only Owner portrait selection with bounded decode, center crop and the existing compressed private store; Owner message composition; Recipient activity and chat request/message flows; a reader Lamp cable/bulb motion and a warm bedtime surround that stays behind opaque PDF pages; static licensed Unsplash nature scenes with a 12 MiB RAM-only decode cap and gradient fallback; a distinct Blue System Core mark.
- Still incomplete: interactive avatar crop positioning; complete Recipient document-detail and renewal state presentation; Owner profile details beyond the local portrait; vault approach/authorization zoom and full Blue System Core composition; adaptive rail/two-pane/fold posture layouts; full accessibility, reduced-motion and low-end performance review; visual calibration against device screenshots; exact Lamp timing/placement/persistence details that are not present in the truncated master file.
- The master user specification is truncated, so exact Lamp timing/placement/persistence details remain a blocker rather than invented behavior.
- No Gradle build, lint, unit/UI/instrumentation tests, CI, APK or deployment was run. The manual-only workflow and testing freeze remain in force.


## 10 December 2026 — second replacement source batch

- Added Owner upload, local-only Owner portrait handling, Recipient activity and chat destinations, Owner message composition, reader lamp motion and bedtime surround, and licensed nature atmosphere with a RAM-only bounded fetch/decode path.
- The reader Lamp is drawn in the reader chrome; its warm surround is behind the page surfaces. Protected PDF page bitmaps are not tinted, blurred or overlaid.
- The Welcome uses the documented Banff lake photo; Owner/Recipient workspaces use the documented Costa Rica rainforest photo. Gradient remains the offline/error fallback. No AI-generated image is used as production scenery.
- Source inspection only. The full UI remains incomplete and no build/lint/test/CI/APK/deployment has been run.


## 10 December 2026 — authorization and multi-grant continuation

- Added the full-screen Recipient authorization reveal: the actual one-time reveal code and locally bound document/recipient labels appear before the vault workspace automatically opens; the reader's privacy-sensitive reveal state remains covered by the existing secure-window flag.
- Added the multi-document Recipient path: the library can enter the existing add-another-document state, activate a separate grant and return to the local library; activation remains tied to the existing ViewModel and encrypted binding store.
- Owner upload completion now stays on the upload surface while the ViewModel reports progress and offers a deliberate transition to Documents only after the real success status appears. Temporary PDF bytes are bounded and cleared or transferred to the ViewModel for its existing zeroization lifecycle.
- Source inspection only; no Gradle, lint, tests, CI, APK or deployment. The full Owner + Recipient redesign is not yet complete.


## 10 December 2026 — adaptive and identity composition

- Added width-aware Owner and Recipient navigation: compact/medium windows retain reachable horizontal destinations; expanded windows (840 dp and above) receive a dedicated vertical navigation column.
- Added a Compose-drawn Milky Opal Vault shell with a separate Blue System Core center, avoiding AI-generated production imagery. The Welcome's authentic lake photograph and workspace rainforest photo remain optional atmosphere layers with a quiet gradient fallback.
- The adaptive work is source-level only. Fold-hinge posture, split list/detail panes, large-font acceptance, touch/focus/TalkBack and actual device visual calibration remain outstanding.


## 10 December 2026 — resumed replacement UI source completion

- Verified canonical repository `shadman122007/foliovault-backend`, working branch `work/folio-ui-source-completion-20261209`, PR #8 open/draft/unmerged. Branch compares as 279 commits ahead / 0 behind `main` at base `0a725c339863fe0894871da14d546380b64aba87`. Latest source commit: `4c32e206e84ffda450c2dca53862b0a234234328`.
- Confirmed the old `app/src/main/java/com/example/ui/experience/` source is removed on this branch. The replacement is in `com.example.foliovault.presentation.FolioVaultRoot`; preserved ViewModels, repository/API, encrypted binding store, Keystore proof and memory-only tokens remain the backing contracts.
- Added Recipient grant detail with document metadata, activation reference, Keystore level/fingerprint, in-memory token status/expiry, access issues, refresh-access action and confirmed unlink.
- Added Owner document detail with recipient assignment, file/page metadata, owner note, activation state, bound-device status, one-time-code issue and grant enable/disable actions. Owner profile now shows authenticated identity/session metadata alongside the local portrait.
- Added adjustable local portrait crop (drag + zoom) with bounded source decode, private local save, cancellation handling and bitmap cleanup. Portrait remains cosmetic and does not affect authorization.
- Replaced the small static vault emblem with a Compose-drawn Milky Opal shell/Blue System Core and a state-driven camera-approach transition after server health succeeds; role selection appears after the approach completes.
- Added a dedicated Recipient server-preparation stage, tracked preparation binding in RecipientUiState, progress/error/retry/return-to-library behavior, and a resume action on the corresponding grant card. Server preparation remains required before the protected reader opens.
- Added explicit per-page PDF zoom/pan gestures and +/-/Fit controls, plus optional 20/30/45/60-minute break reminders (off by default and paused while the privacy veil is active). PDF page pixels remain untouched by the lamp/bedtime surround.
- Added tablet two-pane Owner/Recipient grant detail layouts and vertical separating-fold detection/hinge-aware split panes; compact navigation remains horizontally scrollable. Added hierarchical Android Back behavior for role, workspace, detail, preparation and reader routes.
- Source-only work. No Gradle build, lint, unit/Robolectric/UI/instrumentation test, CI run, APK assembly, install, deployment or migration was run. The current head has no associated workflow run/status. The historical run #85 failure is from the pre-reset UI source and is not evidence about this new root.
- Still outstanding before Gate 2 can be called complete: final full-screen vault/authorization choreography against the supplied reference; dark appearance/theme strategy; horizontal tabletop-fold and large-font composition; comprehensive accessibility/focus/TalkBack/reduced-motion checks; low-end performance and image-cache/network review; screen-by-screen comparison against the source-of-truth references; final source/API action audit. Only after the entire UI source milestone is complete may section-wise tests/build/CI/APK acceptance resume.


## 10 December 2026 — continued implementation checkpoint

- The master brief explicitly specifies LIGHT MODE ONLY for this redesign. The exploratory Dark palette/system-night variant was removed; FolioVaultTheme.kt now exposes one Light palette and MainActivity retains Light system-bar styling. Do not add a Dark mode unless the user changes this source-of-truth requirement.
- Added reduced-motion detection from Android global animator/transition/window animation scales. Vault approach, authorization reveal and Reader lamp transitions now use zero-duration/snap paths when motion is disabled; the authorization label remains visible briefly before the static reveal completes.
- Reworked glass surfaces with translucent opal fill, gradient edge treatment and a subtle top sheen. This is a Compose acrylic/glass treatment; it is not a true backdrop-blur implementation.
- Added weak-reference in-memory caching for downloaded nature scenes, bounded 12 MiB source reads, RGB_565 decode and a 1600 px decode ceiling. A cleared weak reference naturally triggers a fresh background fetch; the gradient fallback remains available.
- Expanded the Milky Opal portal to responsive sizing across phone/tablet widths and built a label-first vault-door reveal: recipient/document/code appear before two opal door panels rotate apart and expose the rotating System Core. Reduced-motion mode skips the panel motion. The default Owner identity mark is now a vector portrait insignia with a crown motif, not an AI-generated bitmap.
- Added both vertical book-fold and horizontal tabletop-fold posture branches to AdaptiveSplitPane. The two workspaces use the hinge-aware layout when the corresponding separating feature is reported; exact on-device hinge alignment still requires later rendered acceptance.
- Improved 2.0x-font resilience: scroll-safe sign-in/activation/blocked/reveal screens; stacked full-width actions in document, security, renewal and chat flows; horizontally scrollable navigation/filter/Reader controls; large Reader page actions remain reachable.
- Reworked the protected reader into an uncarded continuous vertical page stream with no inter-page card gaps, small page-edge surround for the warm lamp environment, explicit pinch/drag and +/-/Fit zoom, and a rolling two-page prefetch window after the visible page. PDF bitmap pixels remain unchanged.
- Added confirmation dialogs for Owner document grant enable/disable, device revocation, document-grant ban/unban, global device ban/unban and global session revocation. Recipient unlink now exists only in its confirmed detail flow; the library no longer exposes a one-tap unlink action.
- Recipient grant details now explain the 24-hour Owner-approved renewal policy and show a non-epoch fallback when no token expiry is available. Returning from failed server preparation preserves the failure context and exposes a retry action on the corresponding library card.
- Added accessibility descriptions for the vault portal, default Owner identity emblem and protected PDF page images. Full TalkBack/focus/contrast audit remains outstanding.
- Static delimiter scan passed for FolioVaultRoot.kt, FolioVaultTheme.kt, MainActivity.kt, OwnerViewModel.kt and RecipientViewModel.kt. This is a source-shape check only, not Kotlin compilation.

### Verification boundary and remaining work
- Source checkpoint before this documentation update: 8cfcb6ccb78aaf2a03b461118f490fe35898c798. Branch comparison at that point: 325 commits ahead / 0 behind main; PR #8 remains open, draft and unmerged. Current-head workflow run list and combined status were both empty.
- No Gradle build, lint, unit/Robolectric/UI/instrumentation test, CI, APK assembly, install, deployment or database migration was run. The old Robolectric test file still contains pre-reset UI references and must be reconciled after the complete replacement UI source is finished.
- Gate 2 remains in progress. Outstanding source work: complete screen-by-screen traceability against the 29 reference images and user-provided master brief; inspect all ViewModel actions/error/loading/empty states; finish TalkBack, keyboard/focus, contrast and reduced-motion review; validate large-font and both fold postures on actual renders later; refine the full-screen vault composition and decide whether true backdrop blur is feasible without harming low-end performance; audit network-image provenance/cache lifecycle; then complete the final Owner/Recipient/API/security action review.
- Keep the testing freeze active until the entire replacement UI source is complete. Keep PR #8 draft/unmerged and main untouched.


### Master-brief correction — Light-only requirement
The saved canonical Pasted text(2).txt explicitly states “LIGHT MODE ONLY for this redesign.” The temporary system-dark experiment has been removed from FolioVaultTheme.kt, Reader colors and MainActivity system bars. All further visual implementation and acceptance must target the Light design only; do not add a Dark variant unless the user explicitly revises the requirement.

## 10 December 2026 — resumed implementation and source correction

The current source was re-inspected before continuing; several items listed as outstanding in the earlier checkpoint are already implemented in the branch and are now recorded as such:

- Owner Profile includes an editable local portrait flow: bounded source decode, draggable circular crop, zoom slider, local compressed save, cancellation, removal and bitmap cleanup. The portrait remains independent of Owner authorization.
- Owner and Recipient document detail surfaces exist. The expanded-width path already supports list/detail panes, and the adaptive split helper accounts for vertical book folds and horizontal tabletop folds using the reported separating hinge bounds.
- The Welcome and authorization reveal already use the procedural Milky Opal 3D vault with the Blue System Core. The welcome camera approach is gated on the actual server-health response; the authorization sequence rotates the lock before swinging the door.
- Recipient detail now distinguishes active, expired and inactive in-memory access-token states. When expiry is known and has passed, the action is labelled “Request access renewal”; the copy explains that the Owner must approve the next access window. This remains driven by the existing challenge/Keystore-proof/token-exchange repository flow, not a new API.

### Rendering and verification correction

- Found a mismatch between the MainActivity debug-only heavy-visual switch and the 3D portal: the flag disabled motion but still initialized Filament/SceneView. Added LocalFolioVault3DEnabled, provided from FolioVaultRoot, so debug verification launches can render a lightweight Compose opal/core fallback without initializing the 3D engine. Release composition keeps the procedural 3D portal.
- Static source inspection after the change: balanced delimiters in FolioVault3DPortal.kt and FolioVaultRoot.kt; confirmed the local provider encloses the role destinations and the renderer initialization is inside the enabled branch. This is a source-shape check only, not Kotlin compilation.
- Current branch checkpoint after the implementation batch: 2ff83dbda8e530882b3b1dacfc0f1fdd62c6648f. The branch comparison reports 352 commits ahead / 0 behind main; merge base remains 0a725c339863fe0894871da14d546380b64aba87. main was not modified.
- PR #8 remains open, draft and unmerged. No Gradle build, lint, unit/Robolectric/UI/instrumentation tests, CI, APK, install, deployment or migration was run. The testing freeze remains active.

### Remaining Gate 2 work

- Complete the screen-by-screen traceability pass against the full user master brief and all 29 reference images; the saved master text is truncated, so exact Lamp timing/placement/persistence still needs recovery rather than invention.
- Complete rendered-state accessibility review: TalkBack labels and announcements, keyboard/focus order, contrast over actual photo/glass composites, touch-target audit, large-font and reduced-motion behavior.
- Review adaptive behavior across compact, medium, expanded, vertical book-fold and horizontal tabletop-fold postures; verify actual hinge coordinate alignment later on rendered hardware/emulator output.
- Review all Owner/Recipient ViewModel action paths, empty/loading/error/retry/confirmation states, reader privacy lifecycle and server preparation behavior for truthful state display.
- Review image source provenance, network failure/cancellation/cache lifecycle and low-end performance. The true backdrop-blur question remains an explicit performance trade-off, not a reason to blur content indiscriminately.
- Finish the final screen/API/security/source audit. Do not begin Gate 3 until the complete UI source milestone is finished and the user authorizes verification.
## 10 December 2026 — protected Reader accessibility source pass

- The Reader's horizontal control rows now expose the current page as an explicit “Page N of M” state, with a descriptive semantic label for assistive technology.
- Zoom controls now have explicit “Zoom out”, “Zoom in” and “Fit page to width” labels rather than relying on the visual minus/plus glyphs. The current zoom percentage exposes a spoken percentage description.
- Reader page navigation, zoom controls and Bedtime toggle declare a 48 dp minimum height. This is a source declaration; actual hit-region dimensions still require rendered measurement.
- Source-only static scan after this change: balanced delimiters, no duplicate imports, no empty click callbacks and no TODO/FIXME/NotImplemented markers in FolioVaultRoot.kt, FolioProtectedReader.kt, FolioVault3DPortal.kt and MainActivity.kt. FolioVaultTheme.kt also passed a corrected delimiter scan after the scanner was adjusted to avoid treating URL slashes inside string literals as comments.
- The Reader and Root files have no compilation evidence. In particular, semantics merging/announcement behavior, TalkBack focus order, keyboard navigation and 2.0 font-scale rendering remain Gate 3 checks.
- Latest source commit for the Reader accessibility change: 31fe9e92756fa6a6dac2cc10eab74d80859b4e4a. Branch comparison after this change: 354 commits ahead / 0 behind main; merge base remains 0a725c339863fe0894871da14d546380b64aba87. main remains untouched.
- Verification freeze remains active: no Gradle build, lint, unit/Robolectric/UI/instrumentation tests, CI, APK, installation, deployment or migration was run.
## 10 December 2026 — Reader controls and vault semantics follow-up

- The fallback vault renderer no longer advertises itself to accessibility services as a procedural 3D scene. Its semantic description now distinguishes the lightweight illustration from the actual 3D renderer.
- Reader break-interval chips now also declare 48 dp minimum height, matching page navigation, zoom and Bedtime controls.
- Source commits: portal semantic correction 9f77aea6646adb030acf34347e62464cb41901f5; Reader break-control sizing b96eac06a3254e3bf9de6e63b5e1f22f57252954.
- PR #8 description has been reconciled with the latest source status; it remains open, draft and unmerged. Its base SHA remains 0a725c339863fe0894871da14d546380b64aba87.
- Branch comparison: 357 ahead / 0 behind main. No build, test, lint, CI, APK, install, deployment or migration was run.

## 10 December 2026 — resumed Reader source correction

- Re-inspected the current Reader source before continuing. The page/zoom semantics already present in the file referenced Compose semantics extensions without importing them; added the required `semantics` and `stateDescription` imports so the source declarations are explicit.
- The Lamp control now exposes a state description for assistive technology: lowered/page illumination active versus retracted/page illumination off.
- Removed the residual page-light baseline when the Lamp is retracted. The radial page illumination is now proportional to the same Lamp progress value and reaches zero at the retracted endpoint. Cable/shade/body/bulb and page-light layers continue to derive from the shared progress state; page bitmap pixels remain unchanged.
- Source commit: `3952aa648b21e51c33ea79a57a5c663282ba52cb`.
- This is source-only. No Kotlin compilation, Gradle build, lint, test, CI, APK, installation, deployment or migration was run. The verification freeze remains active.
- Remaining: continue complete Owner/Recipient state and action traceability; finish TalkBack/focus/contrast/reduced-motion source review; reconcile pre-reset Robolectric/UI test references only after Gate 2 source completion; retain the later rendered/device acceptance boundary.


### Static source-shape recheck — 10 December 2026

After the Reader correction, a read-only source-shape scan covered the new Root, Reader, 3D portal, design theme, MainActivity and both preserved Owner/Recipient ViewModels. All seven files had balanced brace/parenthesis counts, no duplicate imports, no empty `onClick = {}` handlers and no TODO/FIXME/NotImplemented markers. Every file using `.semantics { ... }` had the corresponding Compose semantics import. This scan does not establish Kotlin compilation, dependency/API compatibility, runtime behavior or UI acceptance.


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


## 11 December 2026 — explicit Mother Glass and FAV gradient clarification

This addendum records the user's latest visual clarification and supersedes any interpretation that conflates the FAV nature-gradient reference with the Milky Opalescent Vault reference.

### Mother material: Glass

- **Glass is the application-wide Mother Theme / visual language.** It governs the overall surface vocabulary, material response, edge treatment, layering, navigation, controls and visual coherence across Owner and Recipient.
- This does **not** mean every component must be a translucent glass slab. Use the appropriate glass-derived material by function: signature glass for navigation and bounded controls; stable, readable acrylic/porcelain/sage-tinted surfaces for dense information, forms, messages, settings and security; matte G4 for PDF page pixels.
- Other visual themes may be used inside this Mother Glass system where the task needs them. They are page-level accent environments, not competing app-wide mother themes.

### FAV is a separate natural-scene treatment

The FAV image is a rainforest/nature desktop interface reference. Its key characteristic is **not** Milky Opalescent styling:

- Keep the real natural background partly visible.
- Introduce a localized, richer colour field from one region/edge.
- Let that colour progressively become lighter and more transparent across the surface until it blends into the natural photograph.
- Do not make the whole photograph fully exposed and ungraded; do not cover the whole photograph with one solid/deep colour either.
- The intended result is a controlled gradient transition: deep-to-soft-to-transparent, with some of the original natural scenery still visible through and around the interface.
- The gradient hue and direction must complement the specific photograph and page, rather than using a universal fixed overlay.

The FAV treatment is therefore a **photo + page-complementary gradient + Glass surface composition**. It is distinct from the pearlescent/frosted Milky Opalescent Vault.

### Keep the references separate

- **Milky Opalescent Vault:** outer vault shell / selected identity surfaces; creamy translucent pearl, frosted acrylic, restrained pink-lavender-cyan spectral reflections and soft edge light.
- **Blue System Core:** inner technical core; transparent blue crystal, layered circuitry and controlled cyan illumination.
- **FAV natural-scene gradient:** selected nature-atmosphere pages; partial photo visibility plus a localized gradient that fades into the natural scene.
- **Other reference images:** apply their page/component-specific ideas (for example glass navigation, stable dashboard composition, PDF reading modes, forest login atmosphere, and futuristic lab/server-corridor geometry) only where they fit the corresponding FolioVault task.

### Per-page theme rule

Each page/destination should have its own complementary accent environment and visual emphasis while retaining the same Glass Mother Theme, shared typography, geometry, interaction rules and semantic readability. A page-specific theme must never replace the app-wide glass material language or reduce contrast. The PDF Reader remains the deliberate G4 matte exception for the document canvas.

### Current source implementation note

The active FolioVaultRoot.kt now selects route-specific atmospheric gradient palettes. Owner Overview, Owner Library and Recipient Library use distinct natural-scene gradient treatments; other destinations receive their own subtle page accent; the protected Reader receives no atmospheric overlay. The FAV gradient remains localized and fades to transparent over the partly visible rainforest photo. These are source changes only; visual calibration still awaits the post-UI acceptance gate.
