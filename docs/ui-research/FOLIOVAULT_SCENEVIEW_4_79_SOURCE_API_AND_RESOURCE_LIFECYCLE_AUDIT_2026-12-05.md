# FolioVault — SceneView 4.79 Source API and Resource Lifecycle Audit

**Date:** 2026-12-05  
**Repository:** `shadman122001/foliovault-backend`  
**Purpose:** Record the exact upstream API and resource-lifecycle checks made while resuming the UI-first redesign. This is an engineering source audit, not a build or runtime report.

## 1. Current Android rendering toolchain

| Item | Committed value |
|---|---|
| Scene renderer | SceneView 4.79.0 / Google Filament |
| Android Gradle Plugin | 9.5.2 |
| Gradle wrapper | 9.9.2 |
| Kotlin / Compose compiler plugin | 2.4.21 |
| Compose BOM | 2026.09.00 |
| compileSdk | 37 |
| Java source/target | 21 |
| Kotlin JVM target | 21 |
| Native-library alignment property | 16 KB |
| minSdk / targetSdk | 24 / 36 (unchanged) |

The current pins were matched to the SceneView 4.79.0 release tag's version catalog, wrapper and Android module build configuration. Android's AGP compatibility table permits Gradle 9.9.2 with AGP 9.5.x. JDK 21 is required by the selected SceneView artifact's JVM bytecode target.

The earlier experimental SceneView 4.18.0/JVM17 interpretation was withdrawn after inspecting that exact release tag's Android module build file, which also selected JVM 21. The 4.18.0 route is not the active dependency.

## 2. Actual 3D portal implementation

Active file: `app/src/main/java/com/example/ui/v2/FolioVault3DPortalV2.kt`.

The portal is a procedural SceneView/Filament PBR scene; it does not rely on downloading a GLB model for first render. It includes:

- A milky opalescent pearl enclosure, inner rails and a stepped plinth.
- A translucent door panel attached to a left hinge pivot; the door, lock and bolts rotate together.
- Concentric radial lock rings, radial pins, hinge barrels and small fasteners.
- A layered blue/cyan crystalline core with sparse circuit traces.
- Cool and warm point lights, PBR pearl/opalescent materials, translucent glass materials, and unlit circuit materials.
- Camera orbit on the welcome surface; camera orbit disabled during the server-authorized reveal.

`FolioVaultAppRoot.kt` ties the door's progress value to the verified authorization sequence. Owner reveal requires authenticated state plus successful document hydration without a load error. Recipient reveal requires a successful first activation and consumes the reveal cue after the animation. The scene is presentation only; it does not grant or replace server authorization.

The old Compose Canvas vault illustration has been removed. The remaining Canvas in the root is used only for the reader Lamp's low-intensity page-light rendering.

## 3. Upstream APIs checked against SceneView v4.79.0

The following symbols and argument shapes were read directly from the `v4.79.0` source tag and compared with the app implementation:

- `SceneView`, `SurfaceType.TextureSurface`, `isOpaque = false`, engine and camera-node parameters.
- `rememberEngine()`, `rememberCameraNode(engine) { ... }`, and `rememberCameraManipulator(orbitHomePosition, targetPosition, inertia)`.
- SceneScope composables `Node`, `LightNode`, `CubeNode`, `SphereNode`, `CylinderNode`, `TorusNode` and `LineNode`.
- `LightNode` accepts `LightManager.Type`, intensity, position and `io.github.sceneview.math.Color`.
- SceneView math `Color` is an RGBA `Float4` alias. Point-light colors are therefore explicitly supplied with four components.
- `MaterialLoader.createColorInstance(color, metallic, roughness, reflectance)` and `createUnlitColorInstance(color)`.
- `MaterialLoader.destroyMaterialInstance(instance)`.

The node API names and parameter names in the portal source match the inspected 4.79.0 signatures. This is a source comparison only; it does not establish compiler success.

## 4. Native resource lifecycle

SceneView's composable node lifecycle removes nodes from the scene and destroys their Filament entities/components when those composables leave the composition.

The portal creates its own PBR and unlit `MaterialInstance` resources. The helper composables use `remember(...)` for stable instances and `DisposableEffect` cleanup to return each instance through `MaterialLoader.destroyMaterialInstance(instance)` when the portal composition is removed or its material inputs change. This follows the lifecycle approach used in SceneView's material helper/sample code.

SceneView's engine, loader, renderer, view and scene resources have their own remembered-resource cleanup. No separate engine pool, disk cache or background render loop was added by FolioVault.

## 5. 16 KB native-library alignment

The app module uses the SceneView upstream consumer property:

`experimentalProperties["android.nativeLibraryAlignmentPageSize"] = "16k"`

The exact property is present in the SceneView Android build scripts. Android's official 16 KB guidance states that AGP 8.5.1+ handles ZIP alignment for uncompressed shared libraries, while each prebuilt native library must itself contain appropriately aligned ELF segments. Therefore the presence of this Gradle property alone does not prove every transitive Filament/native binary is 16 KB compatible.

A built APK/AAB and its bundled `.so` files still need inspection after the UI completion gate. That verification has not been run.

## 6. Important constraints and unresolved verification

- The 3D portal and all related Gradle changes are committed source, not a verified render.
- No Gradle sync, dependency resolution, compilation, lint, test, CI, emulator screenshot, TalkBack, GPU/frame-time profiling, APK build, deployment, or physical-device acceptance was performed.
- The full Owner and Recipient UI redesign remains in progress. The user explicitly requires that verification begins only after every approved UI section is complete.
- JDK 21 is needed for the selected toolchain; the user's earlier Kali environment had JDK/Android SDK setup problems, so the environment must be checked only during the later verification phase.
- Exact Lamp travel distance, speed, timing and persistence behavior are not recovered from the supplied master TXT: it ends with a context-window truncation. Current values are documented as engineering choices, not falsely labeled as original source requirements.

## 7. Primary source references

- SceneView 4.79.0 changelog: https://sceneview.github.io/docs/changelog/4.79/
- SceneView 4.79.0 release tag: https://github.com/sceneview/sceneview/releases/tag/v4.79.0
- SceneView 4.79.0 version catalog: https://github.com/sceneview/sceneview/blob/v4.79.0/gradle/libs.versions.toml
- SceneView 4.79.0 wrapper: https://github.com/sceneview/sceneview/blob/v4.79.0/gradle/wrapper/gradle-wrapper.properties
- SceneView 4.79.0 Android module build: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/build.gradle
- SceneScope node API: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/SceneScope.kt
- SceneView API: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/SceneView.kt
- MaterialLoader API: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/loaders/MaterialLoader.kt
- SceneView node documentation: https://sceneview.github.io/docs/nodes/
- SceneView resource lifecycle architecture: https://sceneview.github.io/docs/architecture/
- Android AGP 9.5 release notes: https://developer.android.com/build/releases/agp-9-5-0-release-notes
- Android AGP compatibility table: https://developer.android.com/build/releases/about-agp
- Android 16 KB page-size guidance: https://developer.android.com/guide/practices/page-sizes

## 8. User-source motion trace: vault camera and Reader Lamp — 2026-12-05

### Vault camera approach

The master UI source (motion note around lines 465–469) explicitly calls for a distant-to-near vault camera move followed by authentication, mechanical unlocking and door opening. The current camera is aspect-responsive: `vaultCameraDistanceV2` selects the fitted distance from the app-window aspect ratio, and `FolioVault3DPortalV2` multiplies it by `(1.58 - 0.58 * cameraApproach)`. The welcome screen animates approach 0→1 over 2600 ms when system animations are enabled, disables orbit during travel and enables it after the threshold. System animator-disabled mode snaps to the final camera state. Exact distances, aspect thresholds and duration are engineering choices, not numeric requirements in the source.

### Reader Lamp single-state mapping

The master source explicitly requires the Lamp body, suspension cable, bulb state and PDF page illumination to share one synchronized state, with hanging-Lamp descent/retraction. Current implementation maps that requirement as follows:

| User-source concept | Current source implementation |
|---|---|
| Lamp descent/retraction | `FolioProtectedDocumentReaderScreen.lampEnabled` selects a target for `lampPosition: Animatable`; it extends when enabled and retracts on disable, close or privacy veil. |
| Suspension cable and black pendant | `FolioPhysicalLamp(progress, warmth, intensity, isOn)` derives cable endpoint, travel and black shade position from the same animated progress. |
| Bulb state | Bulb appearance and localized glow use the same travel progress plus the selected warmth and intensity. |
| PDF page illumination | A low-alpha warm radial `BlendMode.Screen` composition is drawn over each displayed page. It is a display-only Canvas pass; the protected source bitmap is never mutated, replaced, exported or persisted. Privacy veil forces the page-light intensity to zero. |
| Bedtime surround | The Reader canvas fades to fully black as the Lamp lowers; the wide background spotlight is removed so the warm effect is confined to the PDF page layer. The normal matte canvas returns as the Lamp retracts. |
| Warmth and intensity | Accessible Warmth and Intensity sliders live in a G2 acrylic settings popover. The default-off mode is an implementation choice; the user specified the on/off switch and adjustable lighting controls, but did not specify a persistence policy. |
| Reduced motion | If system animator motion is disabled, `lampPosition` snaps to the selected endpoint rather than forcing a travel animation. |

The current Lamp is a Compose Canvas rendering layered over the protected page workspace; it is not a SceneView/Filament 3D lamp model. The user asked for synchronized physical parts and page illumination, not specifically that the Reader Lamp be rendered in 3D. This rendering distinction must remain explicit in design notes.

The supplied source does not specify numeric travel distance, dimensions, speed, duration, spring parameters or a persistence rule before truncation. Values such as 66dp cable travel, glow opacity/radius and spring settings are implementation choices, not source-confirmed requirements. The Reader book posture places Lamp controls on the left pane and the protected PDF page list plus Lamp/page-light overlay on the right. No runtime visual acceptance has been performed.

## Active zero-based source and toolchain state — 2026-12-06

The active presentation path is under app/src/main/java/com/example/ui/experience/; the older ui/v2 paths cited in original historical sections are not the active UI tree.

Current committed build pins are AGP 9.5.3, Gradle 9.9.2, Kotlin/Compose 2.4.21, Compose BOM 2026.09.00 and compileSdk 37, with Java/Kotlin target 21 and minSdk 24. This resolves the prior AGP 9.3.1 / compileSdk 36 mismatch against SceneView 4.79.0's published requirements. targetSdk 36 remains unchanged.

The active Reader now uses coordinate-aware vertical book and horizontal tabletop fold layouts. Both layouts keep the same continuous page list state, ViewModel page requests, retry callbacks, zoom/pan, Lamp progress and privacy veil. Where a separating hinge cannot provide minimum usable pane dimensions, a resize/close prompt is shown rather than intentionally drawing protected page content across the hinge.

The active vault portal has aspect-responsive camera framing on Welcome and authorization reveal. Material instances are disposed using the MaterialLoader API.

These are source/config edits only. No build, test, rendered screenshot or physical-device validation has been performed.
