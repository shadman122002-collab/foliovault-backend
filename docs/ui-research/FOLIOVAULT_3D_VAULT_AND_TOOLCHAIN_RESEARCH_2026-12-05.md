# FolioVault — 3D Vault and Android Toolchain Research

**Research date:** 2026-12-05  
**Repository:** `shadman122001/foliovault-backend`  
**Scope:** Replace the earlier Canvas-only vault illustration with a genuine interactive 3D scene, while keeping the Owner/Recipient authorization state and existing protected-document architecture intact.

## 1. Decision summary

FolioVault now uses **SceneView 4.79.0**, a Jetpack Compose integration over Google Filament, for the vault portal. The scene is procedural rather than loaded from an external GLB file, so the first implementation does not need to download a model or ship a separately licensed 3D asset.

The dependency is paired with the exact upstream SceneView 4.79.0 toolchain baseline observed in that release tag:

| Setting | FolioVault value | Evidence / reason |
|---|---:|---|
| SceneView | `4.79.0` | Current release line on 2026-12-05; 4.79.0 release dated 2026-12-02 |
| Android Gradle Plugin | `9.5.2` | Exact SceneView 4.79.0 version catalog |
| Gradle wrapper | `9.9.2` | Exact SceneView 4.79.0 wrapper |
| Kotlin / Compose compiler plugin | `2.4.21` | Exact SceneView 4.79.0 version catalog |
| Compose BOM | `2026.09.00` | Exact SceneView 4.79.0 version catalog |
| Compile SDK | `37` | SceneView 4.79.0 Android module and current Quickstart |
| Java source/target | `21` | SceneView 4.79.0 Android module |
| Kotlin JVM target | `21` | SceneView 4.79.0 Android module |
| Required JDK | `21` | SceneView's Java 21 bytecode and inline `Position`/`Float3` APIs |
| minSdk | `24` | Existing app minimum; SceneView minimum is also 24 |
| targetSdk | `36` | Existing application target; retained |
| Native library alignment | `16k` | SceneView Android build config specifically asks consumers to apply the same setting |

The Android Gradle Plugin 9.5 line officially requires Gradle 9.6.0 or newer and supports API 37. The project uses Gradle 9.9.2 from SceneView's own release tag. AGP can run with JDK 17, but SceneView's Java 21 bytecode requires a JDK 21 build runtime and Java/Kotlin target 21; this is why FolioVault explicitly uses JDK/JVM 21.

## 2. Why SceneView 4.79.0 rather than the earlier 4.18.0 pin

The first integration pass selected SceneView 4.18.0 because the current Quickstart text still described it as a legacy-toolchain choice. A deeper inspection found a conflict: the immutable-looking `v4.18.0` release ref's Android `sceneview/build.gradle` already sets Java/Kotlin JVM target 21, despite the newer Quickstart describing 4.18.0 as an older AGP/JVM17 compatibility line.

FolioVault therefore does **not** rely on that contradictory legacy note. The version was moved to the current 4.79.0 release and aligned against that exact release tag's version catalog and wrapper. This is a more internally consistent basis than pinning 4.18.0 while leaving the app at JVM17.

## 3. 3D portal implementation

Source file:

`app/src/main/java/com/example/ui/v2/FolioVault3DPortalV2.kt`

The new portal uses the SceneView `SceneView` composable with `TextureSurface` and `isOpaque = false`, so the real-time 3D render can blend above the underlying photo/pearl atmosphere and below Compose UI. It uses a remembered Filament engine, camera node, camera manipulator and SceneScope.

The procedural scene includes:

- A stepped plinth and separate pearl-finished enclosure rails.
- Inner metallic/opalescent trim.
- A blue multi-layer crystalline core built from separate 3D primitives, with restrained luminous circuit-trace geometry.
- A translucent door panel mounted to a left-side hinge pivot.
- A radial lock assembly, torus rings, radial pins, hinge barrels and fasteners.
- PBR material instances (metallic/roughness/reflectance) and cool/warm point fill lights; SceneView also supplies its configured scene lighting.
- A camera manipulator on the welcome screen for touch orbit/pan/zoom; it is disabled during the authorization reveal.

The portal door angle is driven by a Compose `progress` value. The authorization reveal animation updates this value; it is not triggered by merely pressing “Owner workspace” or “Recipient access”.

## 4. Authorization gate

The 3D scene is presentation only; it does not grant or alter access.

- **Owner reveal:** requires the authenticated Owner state, successful document-list hydration, no active document-loading state and no document-load error.
- **Recipient reveal:** requires a successful first activation recorded by `RecipientViewModel`. A locally restored device binding alone does not count as proof of a fresh authorization event. The reveal flag is consumed after the sequence.
- The backend remains authoritative. The 3D door animation must never be used as an authorization check or as a substitute for server validation.

## 5. Existing security boundaries retained

The 3D work does not change the protected PDF architecture:

- The backend remains responsible for rendering protected pages.
- The Recipient receives rendered page images, not the source PDF bytes or document keys.
- Protected page bitmaps remain memory-only and are cleared on the privacy veil/background transition.
- `FLAG_SECURE` remains owned by `MainActivity` and is applied based on protected-reader and sensitive-credential state.
- Owner/Recipient ViewModels, API/Repository contracts, device-key binding, proof-of-possession signing, and server authorization remain outside the 3D scene.
- The nature-photo background is omitted while the protected reader is open; the reader retains its separate matte surface.

## 6. Performance and accessibility constraints

- Keep the initial vault scene procedural and small: no large downloaded mesh or texture package is required for first render.
- Keep the 3D viewport in the welcome and verified-reveal states only; do not place it behind document lists or protected PDF pages.
- Use render-on-demand behaviour and avoid continuously animating when the portal is idle.
- System animation preferences must be respected: when platform animator scale is disabled, the reveal snaps to its final state rather than forcing motion.
- Provide readable Compose text/buttons above the 3D scene; the scene itself is decorative and does not carry the only meaning of authorization.
- Camera orbit is enabled only on the welcome surface; the authorization reveal locks camera manipulation to avoid interference with the door sequence.
- The current source has not yet received real-device GPU, overdraw, thermal or frame-time acceptance. Those checks belong after the full UI redesign stage, as the user requested.

## 7. Source files changed

- `gradle/libs.versions.toml` — AGP 9.5.2, Kotlin 2.4.21, Compose BOM 2026.09.00 and SceneView 4.79.0.
- `gradle/wrapper/gradle-wrapper.properties` — Gradle 9.9.2.
- `app/build.gradle.kts` — compileSdk 37, Java/Kotlin target 21, SceneView dependency and 16 KB native-library alignment.
- `app/src/main/java/com/example/ui/v2/FolioVault3DPortalV2.kt` — procedural Filament scene.
- `app/src/main/java/com/example/ui/v2/FolioVaultAppRoot.kt` — full-screen 3D welcome/reveal integration and verified authorization gates.

## 8. Evidence and reference sources

1. SceneView 4.79.0 release notes (released 2026-12-02): https://sceneview.github.io/docs/changelog/4.79/
2. SceneView 4.79.0 release tag: https://github.com/sceneview/sceneview/releases/tag/v4.79.0
3. SceneView 4.79.0 version catalog (AGP/Kotlin/Compose BOM values): https://github.com/sceneview/sceneview/blob/v4.79.0/gradle/libs.versions.toml
4. SceneView 4.79.0 Gradle wrapper: https://github.com/sceneview/sceneview/blob/v4.79.0/gradle/wrapper/gradle-wrapper.properties
5. SceneView 4.79.0 Android module build (compileSdk, Java/Kotlin JVM 21, 16 KB alignment): https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/build.gradle
6. SceneView 4.79.0 SceneScope node API (LightNode, CubeNode, SphereNode, CylinderNode, TorusNode, LineNode): https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/SceneScope.kt
7. SceneView 4.79.0 SceneView API (TextureSurface, isOpaque, environment, default lights, camera manipulator): https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/SceneView.kt
8. Android Gradle Plugin 9.5 release notes: https://developer.android.com/build/releases/agp-9-5-0-release-notes
9. Android Gradle Plugin compatibility table: https://developer.android.com/build/releases/about-agp
10. Jetpack Compose BOM guidance: https://developer.android.com/develop/ui/compose/bom
11. Jetpack Compose release versions: https://developer.android.com/jetpack/androidx/releases/compose

## 9. Verification boundary

This work is **source-level only**. GitHub file read-back confirms the current source text and version pins. No Gradle sync, dependency resolution, compilation, lint, unit test, UI test, Android test, CI, emulator render, screenshot, APK, deployment, GPU profiling, accessibility/TalkBack test or physical-device acceptance has been run.

The next eventual verification phase must check, in order, Gradle sync/dependency resolution and compile, SceneView API linkage, portal renders on a real API 24+ device/emulator, alpha composition, camera touch, open/close animation, reduced-motion behaviour, 16 KB native alignment, and mid/low-tier GPU performance. The user has explicitly prohibited running verification before the complete Owner/Recipient UI redesign is finished, so none of those checks is run now.
## 8. Source-level API and resource-lifecycle audit — 2026-12-05

## 9. Vault motion sequence traced to the master specification — 2026-12-05

The master specification's motion note at lines 465–469 explicitly names a distant-to-near vault camera move, authentication, mechanical unlocking, then door opening. The current source implements that order:

1. **Welcome approach:** SceneView camera starts at Z=9.0 and animates toward Z=5.7 over 2.6 seconds using a reduced-motion-aware timing. Orbit input is disabled during the move and enabled when the approach completes.
2. **Authentication gate:** Owner reveal starts only after authenticated session plus successful Owner document hydration. Recipient reveal starts only after first successful activation; the activation cue is consumed after display.
3. **Mechanical unlock:** one reveal progress drives two counter-rotating lock rings and retracts the eight radial pins. A short hold follows the pin retraction.
4. **Door opening:** after the unlock stage, the translucent door rotates on its hinge pivot. The radial lock and door hardware are children of the same pivot, preserving physical attachment.
5. **Reduced motion:** if system animator motion is disabled, the camera approach and unlock/open transition snap to their final states rather than playing sequential animation.

The sequence remains a UI presentation. Owner and Recipient server authorization is performed by the existing ViewModels/Repository and is not delegated to the 3D scene. These dimensions/timings are implementation parameters chosen to realize the source's sequence; the source does not prescribe exact camera distance, seconds, ring turns or door angle.

Exact SceneView 4.79.0 source was inspected for the following signatures used by FolioVault:

- SceneView composable: TextureSurface, alpha-capable isOpaque=false, engine/camera-node and camera-manipulator parameters.
- rememberEngine, rememberCameraNode(engine) and rememberCameraManipulator(orbitHomePosition, targetPosition, inertia).
- SceneScope composables: Node, LightNode, CubeNode, SphereNode, CylinderNode, TorusNode and LineNode; argument names were compared against app source.
- SceneView math Color is a Float4 alias. Point light colors are supplied as explicit RGBA values.
- MaterialLoader PBR createColorInstance(color, metallic, roughness, reflectance) and createUnlitColorInstance APIs are used by the portal material helpers.
- Each helper disposes its owned native MaterialInstance with MaterialLoader.destroyMaterialInstance through Compose DisposableEffect. This follows the library's sample helper pattern and prevents forgotten instances when the portal composition leaves the tree.
- SceneView's documented node lifecycle detaches/destroys scene nodes on composition removal. The renderer uses the library's default render-on-demand behavior; animation/state changes request frames through node updates.

Static source review confirmed these names and call shapes against the v4.79.0 source tag. It did not compile the project or prove runtime render output. No native resource profiling, repeated navigation/reopen test or performance measurement has been run.

Additional evidence:
- SceneView Nodes reference: https://sceneview.github.io/docs/nodes/
- SceneView Architecture / resource lifecycle: https://sceneview.github.io/docs/architecture/
- SceneView 4.79 MaterialLoader: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/loaders/MaterialLoader.kt
- SceneView 4.79 CameraNode: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/node/CameraNode.kt

## 10. Aspect-responsive camera and Reader Lamp requirement trace — 2026-12-05

### Vault camera framing

The camera approach is selected from the app-window aspect ratio in `vaultCameraDistanceV2(aspectRatio)` and passed to `FolioVault3DPortalV2`:

| App-window aspect ratio | Fitted camera distance |
|---|---:|
| below 0.58 | 8.4 |
| 0.58 to below 0.82 | 7.6 |
| 0.82 to below 1.15 | 6.9 |
| 1.15 or wider | 6.1 |

The welcome approach animates `cameraApproach` from 0 to 1 over 2600 ms when system animations are enabled. In the 3D component, the live distance is `fittedDistance * (1.58 - 0.58 * approach)`. The camera manipulator uses the fitted distance as its home position. Orbit input is disabled during travel and enabled after the approach reaches its end threshold; reduced-motion mode snaps the approach to its final state.

These thresholds and distances are implementation parameters, not numeric requirements from the user. Their rendered framing still needs review on portrait phones, landscape phones, folded/unfolded foldables and tablets.

### Reader Lamp — exact user-source requirement mapped to code

The uploaded master UI source (`Pasted text(2).txt`, motion note around lines 467–469) says the Reader Lamp must not be just a bulb-light animation. It explicitly requires **Lamp body, suspension cable, bulb state and PDF page illumination to be synchronized to the same state**, with a hanging Lamp descent/retraction.

Current source mapping:

- `FolioProtectedDocumentReaderScreen` owns `lampEnabled` (the on/off target), one `Animatable` named `lampPosition`, and local `lampWarmth` / `lampIntensity` settings.
- One `LaunchedEffect(lampEnabled, viewer.isPrivacyVeilActive, animationsEnabled)` targets the same `lampPosition.value` at extended or retracted state. Closing and privacy-veiling retract the Lamp; reduced-motion mode snaps to the target.
- `FolioPhysicalLamp(progress, warmth, intensity, isOn)` derives the suspension cable, black pendant shade, bulb state and localized bulb glow from the same travel progress and user-adjustable settings.
- Each protected page receives the same progress, warmth and intensity. A low-alpha radial `BlendMode.Screen` pass is composed over the displayed page only; it is display-only and never mutates, replaces, exports or persists the protected bitmap.
- The Reader surround fades to fully black as the Lamp lowers. The broad background spotlight is removed: the warm lighting effect is confined to the PDF page layer, while the black pendant and its localized bulb remain visible. When the Lamp retracts, the normal matte Reader canvas returns.
- Warmth and Intensity are user-adjustable through an accessible G2 acrylic settings popover. The default-off switch state is an implementation choice for an optional bedtime mode, not a numeric or persistence rule recovered from the truncated master TXT.
- In book-fold Reader layout, the switch and settings are in the left control pane; the protected PDF page workspace and page-light composition are in the right pane. Compact/tabletop layouts expose the same controls in the Reader toolbar.

**Source requirement vs implementation choice:** synchronized body/cable/bulb/page illumination and descent/retraction are explicit user requirements. The 66dp cable travel, bulb/shade dimensions, glow radius/intensity, spring damping/stiffness and exact motion timing are engineering choices because the supplied master TXT does not specify numeric values before it truncates with `Context window full`. They must not be described as exact user-specified values. No rendered visual or physical-device acceptance has been performed.

## Active zero-based experience toolchain and portal reconciliation — 2026-12-06

The initial table above recorded AGP 9.5.2 as an upstream baseline. The active repository was rechecked against the current official SceneView 4.79.0 Quickstart and Android Gradle compatibility documentation, then aligned to:

| Setting | Active repository value |
|---|---:|
| SceneView | 4.79.0 |
| Android Gradle Plugin | 9.5.3 |
| Gradle wrapper | 9.9.2 |
| Kotlin / Compose compiler | 2.4.21 |
| Compose BOM | 2026.09.00 |
| compileSdk | 37 |
| minSdk / targetSdk | 24 / 36 |
| Java / Kotlin JVM target | 21 |

SceneView 4.79.0 requires compileSdk 37, AGP 9.4.0 or newer, Kotlin 2.3 or newer, Java/Kotlin JVM target 21 and JDK 21+. Android's AGP compatibility table gives Gradle 9.6.0 as the minimum for AGP 9.5; Gradle 9.9.2 satisfies that floor. The wrapper distribution SHA-256 matches the official Gradle 9.9.2 checksum register.

Current active portal source paths are under app/src/main/java/com/example/ui/experience/vault/: FolioExperienceVaultPortal.kt, FolioExperienceWelcome.kt and FolioExperienceAuthorizationReveal.kt. The portal is genuine procedural SceneView/Filament 3D; it is not the discarded Canvas portal.

Camera distance now adapts to the viewport aspect ratio on Welcome and authorization reveal. Both PBR and unlit MaterialInstance helpers explicitly release instances through MaterialLoader.destroyMaterialInstance in DisposableEffect.

No Gradle sync, dependency resolution, compilation, lint, tests, CI, emulator, screenshot, APK or physical-device verification was run after these source/config edits.

Official references:
- https://sceneview.github.io/docs/quickstart/
- https://developer.android.com/build/releases/about-agp
- https://gradle.org/release-checksums/
