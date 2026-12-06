# FolioVault — Foldable Book Posture and Protected Reader Update

**Date:** 2026-12-05  
**Repository:** `shadman122001/foliovault-backend`  
**Branch:** `main`  
**Status:** source-only implementation and review; UI redesign remains in progress.

## 1. Project-source requirements

The supplied master source describes the responsive layout as follows:

- Phone: compact navigation and simple vertical browsing.
- Foldable: a two-pane experience when unfolded and a compact interface when folded.
- Tablet: responsive sidebar, multi-column library, split-pane messaging and a large PDF workspace.
- Landscape: controls rearrange according to available width and height.
- Layout decisions are based on available app-window space and Android Window Size Classes, not a hard-coded device name.

The supplied `Pasted text(2).txt` ends with the literal `Context window full` notice. No additional post-truncation hinge or tabletop specification is assumed here.

## 2. Coordinate-aware fold information

`app/src/main/java/com/example/ui/v2/FolioFoldInfo.kt` now captures the separating `FoldingFeature` orientation, state, width, height, and absolute left/top/right/bottom bounds converted from window pixels to dp.

`rememberBookPaneMetricsV2()` in `FolioVaultAppRoot.kt` converts the vertical hinge's left/right coordinates into the root's safe-drawing content coordinate space. It derives:

- the left-pane width from the physical hinge start;
- the gutter from the physical hinge bounds (with a minimum spacing fallback);
- the remaining right-pane width from the available root width.

A book layout is selected only when the left side can provide at least 160 dp and the right side at least 240 dp. Otherwise the UI provides a resize/expand message instead of intentionally drawing the workspace through the separating fold.

## 3. Owner and Recipient book workspaces

When a separating vertical fold yields usable two-pane metrics:

- The left physical pane contains the Owner or Recipient navigation rail/sidebar and a small status summary based on actual ViewModel data.
- The physical hinge gutter is inserted at the measured coordinate.
- The right physical pane contains the active workspace screen.
- The book header is split too: Vault/back identity stays on the left, and the current section title appears on the right. It no longer spans the hinge.
- Owner sign-in and Recipient activation/recovery/disabled/revoked states use a two-panel context-and-task layout.
- Folded or ordinary compact windows continue to use compact navigation according to available width.
- Ordinary tablets without a separating vertical hinge retain the existing responsive sidebar and internal split-pane behavior.

The four nested list/detail or inbox/thread split-pane entry points (Owner Documents, Owner Messages, Recipient Library, Recipient Messages) explicitly disable their second split when a separating vertical hinge is present. This prevents the root book split from acquiring a second nested hinge gutter.

## 4. Protected PDF reader book layout

`ProtectedReaderV2` now uses the same physical book-pane metrics:

- Left pane: document/Reader context, page navigation, page count, zoom in/out/reset, Lamp lower/retract state and Close Reader action.
- Hinge gutter: aligned with the physical vertical fold.
- Right pane: continuous protected server-rendered page list and the Lamp/page-illumination overlay.
- Previous/Next actions scroll the right-side page list. Pinch zoom and bounded pan continue to update the same shared Reader zoom state used by the explicit controls.
- `FLAG_SECURE`, privacy-veil invalidation, in-memory-only page images, server-side page rendering and reduced-motion behavior remain attached to the existing ViewModel/Activity state. Reader interaction controls are disabled while the privacy veil is active or the close transition is underway.
- If the separating fold leaves insufficient width for both controls and page content, the Reader shows a resize prompt with a Close Reader action instead of spanning the hinge.

## 5. Source-level checks completed

GitHub read-back of the active source files was followed by static checks:

- No unresolved Owner/Recipient ViewModel method calls were found by the typed call-name scan.
- No missing `@Composable` annotation was found by the source declaration scan.
- The fold metrics helper is wired into Owner workspace, Recipient workspace and protected Reader.
- The vertical fold guard is present on all four nested split-pane paths.
- The Reader page area receives the shared zoom callback.
- MainActivity still wires `FolioVaultV2Theme` and `FolioVaultAppRoot`, applies `FLAG_SECURE`, and routes lifecycle/window-focus changes to the Recipient privacy veil.

These checks are source inspection only. They are not equivalent to Kotlin compilation or runtime verification.

## 6. Remaining foldable limitations

- The source requirement says an unfolded foldable should have two panes and a folded device should use a compact interface. The current vertical separating-fold path implements the physical book layout, while folded/non-separating states rely on width-based adaptive fallback.
- Horizontal separating-fold bounds (`hingeTop`/`hingeBottom`) are collected but are not yet used to place a precise tabletop top/bottom layout. Current horizontal-fold handling remains a coarse spacing fallback; do not describe tabletop posture as complete.
- AlertDialogs and other platform modal windows have not all been re-anchored to one side of a book fold. Some may still be centered over the overall app window and require physical-device review.
- `FoldingFeature` bounds, safe-inset conversion, hinge occlusion, keyboard/IME, crop dialogs, chat modals, PDF overlays and dynamic posture transitions still require real-device acceptance.
- No emulator/device screenshot, physical foldable run, TalkBack run or rendered-pixel contrast check has been performed.

## 7. Official references

- Android adaptive apps and window size classes: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
- AndroidX WindowManager release notes: https://developer.android.com/jetpack/androidx/releases/window
- `WindowInfoTracker`: https://developer.android.com/reference/androidx/window/layout/WindowInfoTracker
- `FoldingFeature`: https://developer.android.com/reference/androidx/window/layout/FoldingFeature
- Compose semantics: https://developer.android.com/develop/ui/compose/accessibility/semantics

## 8. Verification boundary

No Gradle sync, dependency resolution, compilation, lint, unit/UI/Android test, CI, APK build, deployment, emulator render, screenshot, TalkBack session or physical-device acceptance has been performed. The UI redesign remains in progress. Only after every approved Owner/Recipient section is complete may the user-approved section-wise verification phase begin.

## 9. Folded compact fallback clarification — 2026-12-05

The active root now distinguishes a narrow folded/compact window from a wide window that cannot fit a usable two-pane arrangement:

- If the vertical fold is present but the app window is below 600 dp, Owner/Recipient return to the normal compact navigation layout, and Reader returns to its compact toolbar/page layout.
- If the window is 600 dp or wider but the measured left/right panes do not meet the minimum usable sizes, the workspace shows an expand-window message rather than intentionally spanning the active task across the physical fold.
- Book posture continues to require a usable left pane (at least 160 dp) and right pane (at least 240 dp). The measured right-pane width is now used explicitly rather than relying only on Row weight.
- Reader controls were extracted to the standalone `ReaderControlsV2` composable. Compact and book-pane modes share page navigation, zoom, Lamp and close callbacks; pinch zoom writes to the same shared zoom state as explicit zoom controls.

This preserves the source requirement that folded devices use compact UI while unfolded usable foldables use two panes. It remains source-only and still requires real folded/unfolded device acceptance.

## 10. Accessibility and source-only consistency update — 2026-12-05

- `StatusMessageV2` now exposes status and error text as a polite live region so changed server outcomes can be announced by assistive technology.
- Fold-pane and workspace header titles expose heading semantics.
- The book-side Reader Lamp control exposes a state description for lowered/on versus retracted/off.
- The latest GitHub read-back source scan checked the Owner/Recipient ViewModel call names, `@Composable` declaration markers, three book-metrics call sites, four measured right-pane widths, four vertical-fold split guards, Reader shared zoom callback, privacy veil control gating, `FLAG_SECURE`, Recipient activation-code protection, Activity focus/lifecycle privacy hooks, AndroidX WindowManager dependency, SceneView dependency, compileSdk 37, JVM 21 and SceneView 4.79.0. All inspected source checks passed.
- This remains static source inspection; it does not establish successful Kotlin/Compose compilation or runtime rendering.
## Current active Reader implementation addendum — 2026-12-06

The active Reader is app/src/main/java/com/example/ui/experience/reader/FolioProtectedDocumentReaderScreen.kt.

The current source adds a coordinate-aware vertical book posture: Reader controls remain in the left physical pane, the measured hinge becomes an empty gutter, and protected continuous pages remain in the right pane. It also adds a coordinate-aware horizontal tabletop posture: controls occupy the upper pane, the physical fold is respected as a gutter and the protected continuous pages remain below it.

Both postures are enabled only when pane width/height minima are satisfied. An insufficient separating-fold layout gets a resize/close prompt rather than content being drawn across the hinge. Compact/folded states use the normal single-pane Reader.

The same LazyListState, visible-page fetch requests, server-backed retry, zoom/pan, Lamp progress and privacy veil are retained across compact/book/tabletop compositions. Lamp illumination is a subtle Compose overlay applied to the visible page region; PDF page bitmap content remains unmodified and is not persisted.

No build, screenshot, emulator or physical foldable acceptance has been performed.
