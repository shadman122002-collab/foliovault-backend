# FolioVault Master Task Checklist — Point 1 UI/UX Redesign

## Governing execution order

**Do not run section-by-section CI while the redesign is still being implemented.** Complete the entire Point 1 UI/UX implementation first. Once every Owner and Recipient UI section is implemented, run a dedicated test pass for each section, fix all discovered defects, then run full integration/regression CI and final build validation.

The supplied reference image is the authoritative visual specification. Reproduce its composition and visual language as closely as the Android form factors allow; do not retain the legacy UI as the design foundation and do not substitute a merely inspired redesign. Only responsive adaptations required by screen size/orientation are allowed.

## Point 1 — Complete UI/UX redesign (active; implementation not yet complete)

### Design acceptance criteria
- [ ] Match the reference image's cinematic black bank-vault onboarding, warm golden illumination, premium macOS-inspired glass/liquid-glass surfaces, restrained realistic water-drop detail, typography, spacing, hierarchy, and overall composition.
- [ ] Reproduce both polished light and dark workspace treatments; dark mode must be art-directed, not a simple colour inversion.
- [ ] Keep the visual system consistent across Owner and Recipient roles.
- [ ] Responsive behavior for compact phones, regular phones, tablets, large tablets, portrait, and landscape; no clipping, overlap, unreachable controls, or excessive empty bands.
- [ ] Preserve accessibility: scalable text, contrast, semantics, focus/keyboard behavior, and touch targets.
- [ ] Preserve security invariants: FLAG_SECURE reader, server-rendered pages only, device-bound recipient identity, fixed Owner authorization identity, and no client-side PDF bytes/keys.

### UI sections — implement all before the dedicated UI test pass
- [ ] Vault onboarding / activation sequence and authorized unlock transition.
- [ ] App shell, role-aware navigation, responsive phone navigation and tablet workspace sidebar.
- [ ] Owner dashboard: hero, search, quick access, recent documents, storage/document summaries, essential management actions.
- [ ] Recipient dashboard and document library.
- [ ] Folder browsing, creation, and folder-level upload flows.
- [ ] PDF upload / preparation / progress / completion and error states.
- [ ] Owner profile and avatar presentation/edit/crop flow; preserve fixed Owner identity.
- [ ] Recipient profile and device-bound access information.
- [ ] Inbox and chat list/thread experiences.
- [ ] Protected PDF reader and its controls, loading, empty, and error states.
- [ ] Shared components, dialogs, menus, toasts, loading/empty/error states, typography, spacing, shapes, motion, and light/dark theme tokens.

### UI implementation rules
- Finish the complete UI surface before starting the planned section-wise CI pass.
- Do not use passing legacy tests as evidence that the reference redesign is complete.
- Preserve existing business logic, API contracts, security controls, and role/device authorization unless a deliberate compatible change is required.
- Remove/replace legacy visual structures where necessary rather than layering cosmetic patches over them.
- Do not provide a candidate APK as the final redesign deliverable before the complete UI test and acceptance sequence.

## Point 1 — Post-implementation verification (start only after all UI sections above are implemented)

### A. Section-wise UI verification
Run and record a separate targeted test group for each section:
1. Vault onboarding / activation.
2. App shell and responsive navigation.
3. Owner dashboard.
4. Recipient dashboard / library.
5. Folders and upload.
6. Owner profile / avatar.
7. Recipient profile / device-bound identity.
8. Inbox and chat.
9. Protected PDF reader.
10. Light/dark theme, typography scaling, and responsive layouts.

For each group:
- [ ] Verify rendering and visibility at compact phone, regular phone, tablet, and landscape sizes where applicable.
- [ ] Verify all visible controls perform the correct action and navigation reaches the intended destination.
- [ ] Verify loading, empty, success, and failure states.
- [ ] Verify accessibility/scaled-text and light/dark appearance.
- [ ] Record failures with exact test, assertion, and screen dimensions; fix the source defect and rerun the affected group.

### B. Full validation after section checks
- [ ] Full Android unit/Robolectric suite.
- [ ] Full Android compile and debug build.
- [ ] Regression and cross-section navigation/state tests.
- [ ] Backend/API contract compatibility checks for affected flows.
- [ ] Artifact integrity checks.
- [ ] Physical-device visual and interaction acceptance on supported phone/tablet form factors where available.

## Delivery gates
- [ ] Do not mark Point 1 complete until the reference-matched UI is implemented and all section-wise and full-suite checks are green, with any unavailable physical-device checks explicitly disclosed.
- [ ] Deliver the final APK only after the above verification gates.
- [ ] Point 2 remains **not started** and requires the user's explicit approval after Point 1 delivery.

## Current known validation debt (not evidence of redesign completion)
The latest Android validation run (run 47287019686) built and uploaded a debug APK, but the test task reported 83 tests with 2 failures:
- `Owner dashboard header remains reachable on narrow large-text dark display` (`FolioVaultRobolectricTest.kt:2334`)
- `ownerRenewalNotificationOpensSpecificApprovalDialog` (`FolioVaultRobolectricTest.kt:2878`)

These failures must be diagnosed and addressed during the post-implementation verification phase unless a source-level blocker must be corrected earlier to enable implementation. Do not repeatedly rerun the full CI before the complete UI implementation is ready.

## Status discipline
- Current status: **Point 1 UI redesign in progress; not complete; not visually accepted; not ready for final APK delivery.**
- Keep this checklist updated as implementation and verification evidence is produced.
- Never claim visual equivalence, test success, or physical-device acceptance without direct evidence.

## 2026-12-04 implementation checkpoint (no verification run)
The following source changes have been committed on `foliovault-full-ui-redesign-20261204`; they are implementation evidence, not visual acceptance:
- Mutually exclusive Owner and Recipient shell navigation, explicit Owner sign-in entry, Owner-only profile access, role-scoped chat collections, and authenticated Owner notification deep-link handling.
- Recipient Home dashboard with assigned-document, unread-notification and active-session summaries, recent protected documents, and entry actions.
- Owner Dashboard storage-usage progress, Owner PDF/folder card identity hierarchy, centered sign-in with passphrase visibility, and live profile-avatar propagation.
- Consistent Owner profile avatar in Owner profile/header, Recipient identity card, inbox and chat-thread surfaces.
- Dedicated pearl/cool-blue Light and obsidian/warm-gold Dark palettes, shared glass-card treatments, warm-gold 3D vault metalwork, and a matching keypad surface.
- Shared liquid-glass styling applied to PDF preparation and protected-reader toolbar surfaces.

Still not marked complete:
- Full screen-by-screen comparison against both approved boards and refinement of every Owner/Recipient section.
- Full responsive/large-text/orientation/accessibility source audit and visual acceptance.
- Physical-device visual and interaction acceptance.
- All section-wise and full validation gates (must remain untouched until the entire UI/UX implementation is finished and the user authorizes verification).

**No CI, build, unit test, UI test, Android test, or APK operation was run for this checkpoint.** Overall Point 1 remains in progress, not complete.


## 5 December 2026 — source-only UI reliability and accessibility checkpoint

The following focused defects were found during the Owner upload/profile source review and corrected on the active UI branch:
- Owner sign-out is disabled during an active batch upload.
- Stop batch now requests cancellation and leaves the active Job tracked until its coroutine `finally` block completes, preventing overlapping upload starts during cancellation.
- Selected PDF filenames are snapshotted before picker/dialog state is cleared, preserving original names through batch preflight and upload.
- Owner profile crop sliders now expose explicit screen-reader labels and live percentage state descriptions.

Source commits: `422413d`, `a521b13`, `e39a5b3`, `b7c8f9c`.

These are focused source fixes, not completion of the full Owner/Recipient redesign. The reference-by-reference screen pass, all responsive/accessibility states, and physical visual acceptance remain open. All section-wise and full verification gates remain untouched. **No CI, build, unit test, UI test, Android test, audit, APK, merge or deployment was run.**


### Additional 5 December 2026 — batch upload interaction completion
- Batch cancellation is now available during metadata preflight and destination-folder creation, with indeterminate progress until measured byte progress begins.
- Generic Owner operation progress is suppressed during an active batch so the UI does not show duplicate progress indicators.
- Successful upload/folder completion uses a success banner; batch/folder errors remain errors. A folder-filing failure after upload cannot be overwritten by a success message.
- Source commits: `439ce37`, `0a644c3`, `ddb083e`.
- These corrections improve the Owner upload flow but do not complete the full UI redesign. No verification stage has been run.


### Additional 5 December 2026 — Recipient profile and role-boundary refinements
- Added a truthful empty state to Recipient Profile when the installation has no stored document/device bindings.
- The active chat inbox now receives only its own role's thread map; the inactive role's cached chat collection is excluded from the composable input.
- Both chat-specific and general operation status/error snackbars are restricted to the active workspace, and cached feedback is not replayed across role changes.
- Source commits: `0572f31`, `efea5eb`, `e07062d`, `52c80ff`.
- These source corrections do not constitute full UI completion or visual acceptance. Verification remains prohibited until all UI sections are implemented and the user authorizes the test phase.


### Additional 5 December 2026 — upload, profile-storage and feedback refinements
- Owner batch upload now supports cancellation from preflight through folder creation and file transfer, keeps the active coroutine tracked until cancellation finishes, preserves selected filenames, and distinguishes complete success from partial failure without duplicate success banners.
- Owner avatar saving now catches recoverable file/bitmap errors, clears temporary image bytes, atomically replaces the existing private image, and releases temporary bitmap/file resources on all save paths.
- Owner session-revocation confirmation explicitly warns that in-progress Owner uploads/operations will be interrupted.
- Source commits: `439ce37`, `0a644c3`, `ddb083e`, `097efdf`, `59786ab`, `524441f`, `555c7bc`, `9ca2091`.
- These remain focused source improvements. Full screen-by-screen reference matching, responsive/accessibility review and visual acceptance are still open; no verification gate was run.


### Additional 5 December 2026 — profile image lifecycle and final feedback boundaries
- Owner profile image preview/save failures now resolve to recoverable UI errors; pending bytes are cleared on save, rejection, cancellation or screen disposal.
- Avatar replacement is atomic in app-private storage, and decoded/cropped/scaled bitmaps plus temporary files are cleaned on all save paths.
- Owner credential rotation/revoke-all confirmations explicitly warn that in-flight Owner operations will be interrupted.
- Source commits: `9ca2091`, `59786ab`, `524441f`, `555c7bc`, `79e90dd`, `4100eca`.
- This remains source-only implementation. No test/build/CI run has been initiated; full UI implementation and acceptance remain open.


### Superseding UI source checkpoint — 5 December 2026
- Source-level pass across the active Owner/Recipient app shell and all production UI sections is complete: vault onboarding/activation, dashboards, Owner/Recipient library and folders, grant/device management, upload, profile, notifications, chat inbox/thread, PDF preparation and protected reader.
- Final corrections include role-scoped chat feedback baselining, cancellation-safe folder-picker permission release, and latest-state cleanup for pending folder/avatar data.
- Commits: `df90760`, `943f8d3`, `d348dc2`.
- UI source implementation is ready for verification. Runtime compilation, section-wise tests, visual/emulator acceptance and physical-device acceptance are not yet verified. No merge to main, release APK or deployment is authorized by this checkpoint.
