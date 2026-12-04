# FolioVault — UI Rebuild Execution Plan

**Date:** 2026-12-04  
**Target repository:** `shadman122001/foliovault-backend`  
**Target branch:** `main` (planning documentation only)  
**Source baseline:** `113434384ee078ff95e33bf9a8d4f25c973f33d9`  
**Status:** Repository reconnaissance and implementation planning complete; source UI rebuild is waiting on the two approved visual reference boards.

## 1. Governing decisions

1. The previous UI is rejected in full. No old screen layout, navigation composition, component styling, or visual assets may be reused as a design foundation.
2. Rebuild the Android presentation layer from zero in native Kotlin / Jetpack Compose.
3. Preserve required business logic, data models, API contracts, device binding, cryptographic proof-of-possession, token handling, privacy veil, and protected-viewer behavior.
4. Light Mode only for this redesign.
5. Use the approved futuristic blue luminous cube and lightweight 3D glass vault as the signature onboarding / authorization visual. It must not become a traditional heavy bank safe.
6. Apply the researched G0–G4 material hierarchy: atmospheric base; signature functional glass; transient soft acrylic; stable tinted content surfaces; matte PDF reading canvas.
7. No fake server data. Unsupported product capabilities must not be presented as operational.
8. No build, test, lint, CI, APK, or deployment activity until the complete Owner and Recipient UI redesign is finished. Section-wise verification comes only afterward, in the user-approved order.

## 2. Current source inventory

### Presentation files to replace, not reuse visually

- `app/src/main/java/com/example/MainActivity.kt` — current application shell, role switching, lifecycle wiring, protected-viewer flag handling.
- `app/src/main/java/com/example/ui/screens/ActivationScreen.kt`
- `app/src/main/java/com/example/ui/screens/DocumentVaultScreen.kt`
- `app/src/main/java/com/example/ui/screens/OwnerConsoleScreen.kt`
- `app/src/main/java/com/example/ui/screens/ProtectedPageViewerScreen.kt`
- `app/src/main/java/com/example/ui/screens/CommonComponents.kt`
- `app/src/main/java/com/example/ui/theme/Color.kt`
- `app/src/main/java/com/example/ui/theme/Theme.kt`
- `app/src/main/java/com/example/ui/theme/Type.kt`

The existing drawable vault images and current logo are not automatically approved assets. Do not reuse them as the new visual foundation.

### Functional layers to preserve and connect to the new UI

- `app/src/main/java/com/example/ui/viewmodel/OwnerViewModel.kt`
- `app/src/main/java/com/example/ui/viewmodel/RecipientViewModel.kt`
- `app/src/main/java/com/example/data/VaultRepository.kt`
- `app/src/main/java/com/example/data/FolioVaultApi.kt`
- `app/src/main/java/com/example/data/ApiModels.kt`
- `app/src/main/java/com/example/security/DeviceKeyManager.kt`
- `app/src/main/java/com/example/security/KeySecurityLevel.kt`
- `app/src/main/java/com/example/security/RequestProofSigner.kt`
- `app/src/main/java/com/example/security/SecureBindingStore.kt`

Do not rewrite these layers merely to make the UI easier to draw. If a presentation contract needs a change, isolate it and preserve the security invariants in the research brief.

## 3. Verified functional scope

### Recipient capabilities present in the current code/API

- First-run / activation flow using HTTPS server URL and single-use activation code.
- Multiple independent document grants on one Android device.
- Document list with real document metadata, access status, and per-grant access issues.
- Open protected document, navigate pages, retry a page, renew the token, and unlink a local binding.
- Viewer privacy veil and memory-only page bitmap lifecycle.

### Owner capabilities present in the current code/API

- Owner authentication and session lifecycle.
- Upload a PDF with title, recipient label, and owner note.
- List uploaded documents and their actual metadata.
- Generate one-time activation codes.
- Enable / disable document access.
- Revoke a bound device.
- Rotate Owner credentials and revoke all Owner sessions.
- Storage health check is present on the backend.

### Capabilities not currently exposed by the inspected API

- Folder creation / rename / move / delete.
- Chat inbox, threads, or messages.
- A synchronized Owner profile-image endpoint.

These must not be made to look server-functional with dummy records. If the approved UI boards include these areas, they will be recorded as blocked or explicitly local-only until the user approves the corresponding functional/API scope.

## 4. Screen and flow work order

The precise screen compositions are to be mapped from the two approved reference boards before implementation.

1. **Design-system foundation:** type scale, spacing, semantic colors, surfaces G0–G4, elevation, border/reflection language, iconography, motion and accessibility tokens.
2. **Vault onboarding and authorization:** full-screen blue geometric core, glass-vault architecture, camera approach / activation / reveal states, loading and failure states, and reduced-motion alternative.
3. **Recipient experience:** first-run activation, document library, multiple-grant states, empty/loading/error/revoked/disabled states, document details, profile shell if supported, and protected reader.
4. **Owner experience:** sign-in, dashboard, document library, upload flow, document details, activation-code issue/share state, bound-device management, security/session settings, credential rotation, and profile shell.
5. **Cross-screen behavior:** navigation, dialogs, sheets, contextual actions, banners, loading feedback, offline/server error states, large text, compact/expanded layouts, and focus/accessibility behavior.
6. **Unsupported features:** folders and messaging remain explicitly blocked unless backend contracts are separately approved; do not simulate them.

## 5. Design and engineering gates

### Gate A — reference-board review (required before source UI edits)

- Board 1: authoritative master application structure and screen compositions.
- Board 2: only its white/light sections define Light Mode; dark sections are excluded.
- Create a screen-by-screen mapping from those boards to the researched material roles and current real product capabilities.
- Record any mismatch between visual expectations and available API capabilities before implementation.

### Gate B — rendering feasibility

The current project uses compileSdk 36 minor API 1, AGP 9.1.1, Kotlin 2.4.21, and Java target 11. Current SceneView Android documentation lists higher compile SDK / AGP / JVM requirements. Do not add the latest SceneView dependency or upgrade the build toolchain without a separate compatibility decision.

Compose `Modifier.blur` is surface blur, not automatic backdrop blur. Default to controlled translucent/tinted materials unless a bounded, compatible backdrop technique is proven.

### Gate C — complete implementation

- Implement every approved Owner and Recipient screen in sequence.
- Do not run tests or builds while any redesigned section remains incomplete.
- Keep backend and security behavior unchanged unless the user separately authorizes that work.
- Keep the research and implementation decision records distinct.

### Gate D — user-authorized verification

Only after the entire UI redesign is complete:
1. Run section-wise CI/UI checks in the agreed order.
2. Fix issues before moving to the next section.
3. Run full CI at the end.
4. Build an APK only after the required final verification and user-approved physical UI acceptance.

## 6. Current blocker

The two authoritative reference boards are not present in the repository files inspected on `main` and are not attached to this chat. Their exact compositions are a required design input because the user explicitly rejected the previous UI and required those boards to be the target.

**Required input:** attach both boards in this chat or commit the original image files to `docs/ui-references/` in the repository. If they are uploaded only inside Google AI Studio, they are not available to this repository workflow.

Until that input is available, repository reconnaissance and research can continue, but source UI implementation should not begin. This avoids inventing screen compositions or violating the zero-reuse rule.

## 7. Verification status

- Latest repository and `main` commit inspected.
- Android source inventory inspected through GitHub.
- Functional API surface inspected.
- Official Android adaptive, accessibility, and Compose blur guidance reviewed.
- SceneView Android rendering and compatibility guidance reviewed.
- **No source UI files changed.**
- **No Gradle build, tests, lint, CI, APK, or deployment run.**


## 8. Implementation started — design foundation commit

**Commit:** `dd2001036994f4f23c510045cd1740fd4aded142`

Added a new isolated source file:

`app/src/main/java/com/example/ui/designsystem/FolioVaultDesignSystem.kt`

It introduces:
- New pearl / mist / cool-sky Light Glass palette with the luminous blue/cyan vault-core accent.
- Semantic success, warning, danger and focus colors.
- A shared spacing scale, shape scale and elevation scale.
- `FolioVaultGlassSurface`: a bounded translucent/tinted surface with a restrained edge highlight and elevation. It intentionally does not misrepresent Compose surface blur as backdrop blur.
- `FolioVaultAtmosphere`: a calm gradient base for the new screen system.

This file is isolated from the rejected legacy theme and screens. No existing screen, navigation, ViewModel, API, security, Gradle or backend file was changed.

**Verification:** source file fetched back from GitHub after commit. No build or tests were run, as required.

**Next gate:** the two approved visual reference boards are still needed to map screen composition and begin the screen-by-screen rebuild without inventing a replacement for the user's approved layouts.


## 8. Repository ownership and active target confirmation

The repository ownership change is explicitly acknowledged:

- **Current canonical owner:** `shadman122001`
- **Current canonical repository:** `shadman122001/foliovault-backend`
- **Default branch:** `main`
- **Former owner mentioned by the user:** `SH55052`
- **Working rule:** all future FolioVault GitHub inspection and commits for this work target the canonical `shadman122001/foliovault-backend` repository. Do not write to, fall back to, or treat the former-owner namespace as the canonical target.

Verified against GitHub repository metadata on 2026-12-04. The repository is private and active (not archived).

## 9. Updated 3D-rendering compatibility decision

The latest SceneView Android quick-start documents a current dependency baseline of compileSdk 37, AGP 9.4.0+, Kotlin 2.3+, JVM target 21 and JDK 21+. It also documents an older SceneView 4.18.0 option for projects on compileSdk 36 / AGP 8.x / Kotlin 2.2 / JVM 17.

FolioVault currently uses compileSdk 36 (minor API 1), AGP 9.1.1, Kotlin 2.4.21, and Java target 11. The documented older compatibility route still requires JVM 17, while the current route requires JVM 21 and newer AGP/SDK. Therefore **neither documented route is compatible with the current project configuration as-is**.

Decision:
- Do not add SceneView to the app module now.
- Do not introduce a build-toolchain upgrade as a side effect of UI redesign.
- Keep genuine 3D as the visual target, and evaluate the two implementation approaches only after the reference boards are available:
  1. a deliberately approved toolchain upgrade to the documented current SceneView baseline, with a separate compatibility and maintenance decision; or
  2. a pre-rendered 3D scene/animation produced from a properly licensed asset, with Compose controlling states and transitions.
- The pre-rendered approach is the lower integration-risk candidate for the present toolchain, but must be evaluated for asset size, resolution, animation continuity, reduced-motion behavior, memory, and GPU decode cost before selection.

Primary source: [SceneView Android quick-start requirements](https://sceneview.github.io/docs/quickstart/).

## 10. Current active work state

- Repository owner corrected and verified as `shadman122001`.
- Canonical `main` branch is the only GitHub target for this project work.
- Research and planning documents remain the only files changed by this research/planning phase.
- Source UI implementation is ready to begin at the design-system / first-screen stage once the two user-approved reference boards are available in this workflow.
- The previous UI remains fully rejected and is not a design source.
