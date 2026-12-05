# FolioVault Android Test Migration Checkpoint

**Date:** 2026-12-05  
**Branch:** `main`  
**Status:** Test source migration committed; execution not yet verified.

## Changes

The obsolete Robolectric Compose tests referenced removed legacy UI classes under `com.example.ui.screens` and `com.example.ui.theme`. Those imports and screen tests have been removed from `app/src/test/java/com/example/FolioVaultRobolectricTest.kt`.

The replacement test class now covers:
1. Encrypted local grant metadata round-trip and non-persistence of in-memory recipient tokens across a new token-vault instance.
2. Multiple independent recipient grants and per-device token removal.
3. Remote HTTPS enforcement and the local Android emulator HTTP exception.
4. The current Recipient UI state's `FLAG_SECURE` requirement for an open reader or non-empty activation-code input.
5. A Compose smoke render using the current `FolioVaultV2Theme`.

No production authentication, API, repository, cryptographic, or ViewModel code was changed for this migration.

## CI toolchain alignment

The Android app declares Java source/target compatibility and Kotlin JVM target 21, and uses Android compile SDK 37. The reusable Android validation workflow previously configured JDK 17 and installed only Android platform 36. It now configures JDK 21 and installs Android platforms 36 and 37. Build Tools 36.0.0 remain explicitly installed because the app does not pin a different build-tools version.

## Deliberately not claimed

- No Gradle sync, Kotlin compilation, lint, Robolectric test, emulator test, APK build, or CI run has been executed after these changes.
- The full app root is not yet covered by Compose UI tests. Its welcome route initializes a SceneView/Filament 3D portal and the main route/screen composables are private; testing it as if it were a simple Robolectric screen would be unreliable. Add a deliberate test seam or instrumented emulator coverage before claiming Owner/Recipient screen-level acceptance.
- The five tests are source-level replacements, not evidence of runtime correctness.
- Final UI acceptance still requires compact/medium/expanded device renders, fold postures, accessibility checks and physical-device review.

## Current workflow entry point

`.github/workflows/main-validation.yml` exposes a manual `workflow_dispatch` input named `run_final_tests`. The Android validation workflow is reusable and is invoked by that parent workflow. A successful commit does not itself prove that the manual validation workflow ran.
