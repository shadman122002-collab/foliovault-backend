# FolioVault Android Test Migration Checkpoint

**Date:** 2026-12-05  
**Branch:** `main`  
**Status:** Test source migration committed; execution not yet verified.

## Changes

The obsolete Robolectric Compose tests referenced removed legacy UI classes under `com.example.ui.screens` and `com.example.ui.theme`. Those imports and screen tests have been removed from `app/src/test/java/com/example/FolioVaultRobolectricTest.kt`.

The Robolectric test class now contains thirteen tests covering:
1. Encrypted local grant metadata round-trip; persisted DataStore bytes are checked for absence of plaintext document titles, Recipient access tokens and Owner session tokens.
2. Recipient and Owner session tokens remain available in their active in-memory vault but are absent from a fresh vault instance.
3. Multiple independent recipient grants, same-document replacement semantics and per-device token removal.
4. Remote HTTPS enforcement and the local Android emulator HTTP exception.
5. The current Recipient UI state's `FLAG_SECURE` requirement for an open reader or non-empty activation-code input.
6. Compose smoke rendering with the current `FolioVaultV2Theme`.
7. Android canonical request signing matches a fixed UTF-8 golden vector, including token hashing, RFC 3986 reserved-character escaping and multibyte Unicode query values.
8. Challenge signing payload uses UTF-8 byte lengths for non-ASCII device/document identifiers.
9. Generated request nonces use the expected 128-bit lowercase hexadecimal representation; Android Keystore security-level constants are classified without promoting `UNKNOWN_SECURE` to a confirmed TEE.
10. Unverifiable encrypted Recipient grant ciphertext fails closed and is surfaced as a local-access failure instead of being misreported as an empty vault.
11. Owner avatar loading recovers the last known-good backup when the primary portrait file exists but is corrupted.
12. Owner avatar storage respects the configured private-file size cap, persists that setting, and reloads the saved image.
13. Saving a new Owner portrait first reconciles a valid backup when the primary file is corrupted, then commits the new image.

The backend suite has two matching Android/server golden-vector tests in the isolated pure-crypto file `backend/tests/test_crypto_vectors.py`, avoiding the API/DB integration fixture for these deterministic vectors.

The previous placeholder instrumented test has also been replaced with five Android instrumented tests, including three `MainActivity` emulator route/entry tests:
- Welcome workspace renders and starts without a stale `FLAG_SECURE` flag.
- Owner route opens the passphrase gate without authenticating; entering a test-only passphrase engages `FLAG_SECURE`, and clearing the field releases it.
- Recipient route completes local bootstrap and displays the one-time activation form without submitting an activation code; entering a test-only activation string engages `FLAG_SECURE`, and clearing the field releases it.
- Both sensitive fields have stable Compose test tags so the assertions do not depend on label-node matching.
- Android Keystore P-256 key generation/signing verifies with the registered SPKI public key and confirms the actual 256-bit EC curve order; a modified payload must fail signature verification.
- Android Keystore AES-256-GCM encrypt/decrypt round-trips, produces randomized ciphertext, and rejects a tampered ciphertext/tag.

Production persistence hardening in this pass is limited to two local data paths:
- `SecureBindingStore`: current, legacy and migrated encrypted-grant decryption failures now propagate as a generic local-access error, and a concurrent unlink/clear during legacy migration can no longer resurrect a stale grant snapshot. This prevents corrupted or unverifiable saved grants from silently appearing as an empty vault.
- `LocalOwnerAvatarStore`: the loader now verifies that the primary portrait decodes before deleting the backup; if the primary is corrupt, it attempts to restore the backup. Saving a new portrait first runs the same recovery path. The previous valid backup is retained until the replacement has been installed and successfully decoded.
- `AndroidKeystoreDeviceKeyManager`: `SECURITY_LEVEL_UNKNOWN_SECURE` is no longer labelled as TEE. It is displayed as unknown because the Android Keystore API does not identify that secure boundary as a confirmed trusted execution environment.

These changes do not alter the encryption format, key aliases, request-proof protocol, API contracts or ViewModels.

## CI toolchain alignment

The Android app declares Java source/target compatibility and Kotlin JVM target 21, uses Android compile SDK 37, and pins Gradle 9.9.3 with its official distribution SHA-256 in `gradle/wrapper/gradle-wrapper.properties`. The reusable Android validation workflow configures JDK 21, installs Android platforms 36 and 37, and uses the repository's `./gradlew` wrapper. It has two independently selectable lanes:
- Unit lane: `:app:lintDebug`, `:app:testDebugUnitTest` and `:app:assembleDebug`.
- Emulator lane: `:app:connectedDebugAndroidTest` on API 36; when selected alone, it first assembles the debug APK.

Build Tools 36.0.0 remain explicitly installed because AGP 9.5.x uses 36.0.0 as its default build-tools version.

## Deliberately not claimed

- No Gradle sync, Kotlin compilation, lint, Robolectric test, emulator test, APK build, or CI run has been executed after these changes.
- Owner and Recipient route-entry and initial access-gate states now have screen-level smoke coverage, but their authenticated workflows, document lifecycle, library filters, messaging, profile editing and protected reader interactions still need dedicated tests.
- The thirteen Robolectric tests, five Android instrumented tests and two backend golden-vector tests are source-level additions, not evidence of runtime correctness.
- Final UI acceptance still requires compact/medium/expanded device renders, fold postures, accessibility checks and physical-device review.

## Current workflow entry point

`.github/workflows/main-validation.yml` exposes independent manual validation choices:
- `run_backend_tests` runs the backend suite only.
- `run_android_unit_tests` runs Android lint, Robolectric tests and debug APK assembly.
- `run_android_instrumented_tests` runs only the emulator suite (after assembling the debug APK).
- `run_android_tests` runs both Android sections.
- `run_final_tests` runs backend validation and both Android sections.

The Android and backend child workflows remain reusable. A successful commit does not itself prove that any manual workflow ran.
