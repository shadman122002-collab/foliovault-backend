# FolioVault Zero-Based Experience — Source Implementation Checkpoint

**Date:** 2026-12-06  
**Branch:** `main`  
**Status:** New presentation root connected to `MainActivity`; source-only work. No build, test, lint, emulator, CI or APK execution has been performed.

## Connected presentation architecture

`MainActivity` now renders `FolioVaultExperienceRoot` rather than the restored `ui.v2` root. The existing Owner/Recipient ViewModels and repositories remain the single source of business state and API behavior. The Activity's window privacy flag and Recipient pause/resume callbacks were retained during the root switch.

The new presentation code is isolated under `app/src/main/java/com/example/ui/experience/`. No new screen imports the old `ui.v2`, `ui.screens` or `ui.theme` composables.

## New screen coverage

### Shared and adaptive foundations
- Light-only experience theme and semantic visual tokens.
- Bounded glass, opaque content and matte reading surfaces.
- Shared section headings, loading, empty, error, status and confirmation surfaces.
- System reduced-motion preference reader.
- Window width/height classes with compact bottom navigation, medium rail and expanded sidebar.
- Measured separating vertical hinge book layout and horizontal hinge tabletop layout, using the scaffold's window origin and actual hinge bounds rather than device-model checks.

### Vault entry and authorization
- New Welcome role-selection screen with the closed procedural 3D pearl vault and blue crystalline core.
- G0 atmosphere uses the direct HTTPS image endpoint recorded in the natural-photo manifest behind non-Reader screens at restrained opacity. It is decoded into RAM-only bitmap memory with a 12 MiB response cap; there is no disk cache or persistent image copy, and the porcelain fallback remains visible if the network request fails. The matte Reader branch intentionally omits this photo layer.
- New procedural Filament portal with radial iris and hinged translucent shield.
- Shared authorization reveal used separately for successful Owner authentication/session restoration and successful Recipient activation. The reveal is not an authorization mechanism; it is only presented after the corresponding ViewModel state reports server success.

### Owner workspace
- Passphrase access screen with transient credential state and sensitive-input signaling.
- Overview using current document and health state.
- Searchable loaded-document list and document detail.
- One-time activation-code generation/display/copy, document enable/disable and bound-device revocation.
- In-memory PDF upload preparation: PDF-only picker, 20 MiB upper bound, PDF header verification, metadata entry and ownership transfer to the existing ViewModel for zeroization. The original PDF is not written to an app cache or document directory.
- Devices registry/search and server-side revoke confirmation.
- Conversation inbox, bound-device request creation, recipient-request accept/decline, message timeline and presence.
- Owner credential rotation, session expiry/version display, revoke-all and sign-out confirmation.
- App-private profile portrait picker, EXIF-aware decode, crop controls, adjustable 128 KiB–1 MiB local size cap, backup recovery through the existing avatar store and remove confirmation. Default profile treatment is a new abstract pearl/cobalt portrait.

### Recipient workspace
- Local bootstrap and retry, activation and add-another-document flows, plus explicit disabled/revoked states.
- Home, searchable multi-grant library, per-grant detail and local device profile.
- Per-document chat picker, initial request, Owner request acceptance/decline and accepted conversation messaging.
- Multi-grant selection remains keyed by the real `deviceId`; token state and per-grant access issues are shown from the existing in-memory grant state.

### Protected Reader
- Continuous vertical page flow that requests visible page numbers through the existing ViewModel.
- Page images are shown from the existing in-memory page cache; no Reader PDF/image disk cache was added.
- Page retry, zoom/pan gesture support, accessible zoom in/out/reset controls and native image aspect ratio.
- Privacy veil driven by the existing Viewer lifecycle state.
- Physical lamp/cable/shade treatment and warm ambient illumination outside the page-image pixels. Closing or system-back first retracts the lamp, then closes the protected Viewer. Reduced-motion preference snaps the lamp and authorization portal to their target states.

## Privacy and business-logic boundaries retained

- Owner credentials and Recipient activation code remain transient input state; the new Owner security rotation form does not save either passphrase in Compose saved state.
- Existing ViewModels continue to own authentication, activation, token renewal, device signing, page fetching, chat APIs and remote revocation.
- The Owner upload screen passes its bounded byte array to the existing ViewModel; before transfer, local failure/cancellation/disposal zeroes the pending array. After transfer, the ViewModel owns and zeroes it.
- Reader rendering uses the server-prepared page bitmaps only; the new UI does not alter bitmap pixels or persist page content.
- Recipient local unlink is explained as local metadata/token removal, not a server-side revocation.

## Source-only status and remaining acceptance

- The app entry point has been switched to the new root.
- The existing instrumented startup/route selectors were updated to the new Owner/Recipient labels and sensitive-field tags.
- The source tree has been statically reviewed for duplicate imports and forbidden legacy UI dependencies; this is not a substitute for compilation.
- No Gradle sync, Kotlin compilation, lint, unit test, emulator test, UI test, CI run or APK build has been executed. The explicit full-UI-first test gate remains in force.
- Authenticated Owner workflows, all upload outcomes, complete chat moderation edge cases, Reader scroll/cache/revocation behavior, fold postures, compact/medium/expanded screen renders, accessibility and physical-device acceptance still require dedicated verification after the full UI source is complete.
- The welcome photo still requires final attribution/source/licence confirmation and on-device crop/contrast review against `NATURAL_PHOTO_ASSET_MANIFEST.md`. Other planned photo treatments have not yet passed acceptance; this checkpoint does not claim the full natural-atmosphere art direction is complete.

