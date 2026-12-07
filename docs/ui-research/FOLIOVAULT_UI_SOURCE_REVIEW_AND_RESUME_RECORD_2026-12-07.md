# FolioVault — UI Source Review and Resume Record

**Date:** 2026-12-07  
**Repository:** `shadman122001/foliovault-backend`  
**Branch:** `main`  
**Status:** Source implementation in progress; not a completion certificate.

## Verified presentation boundary

- The new Android presentation is under `app/src/main/java/com/example/ui/experience/`.
- `MainActivity.kt` composes `FolioVaultExperienceRoot` and retains the existing ViewModels, device-bound repository, `FLAG_SECURE`, lifecycle and window-focus privacy hooks.
- The former `ui/screens`, `ui/theme` and `ui/v2` packages are absent from the current main source tree. The historical reset/deletion is recorded in the zero-based UI research specification.
- The new interface is Light Mode, Premium Light Glass × Natural Atmosphere: Milky Opalescent Vault as the outer material identity, Blue System Core as the inner technology identity. G0 atmosphere is bounded to workspace scenes; G1/G2 are functional/transient surfaces; G3 is stable information; G4 is the matte protected reader.
- No Gradle build, Kotlin compile, lint, tests, CI, emulator render, screenshot, APK or physical-device check was run as part of this source review. The user's test gate remains in force until the full UI is complete.

## Current screen coverage

| Area | Current source | Contract / boundary |
|---|---|---|
| Server connection | `vault/FolioExperienceConnectionSetup.kt` | Saves the server URL, then checks the public health endpoint before showing workspace selection |
| Welcome / role selection | `vault/FolioExperienceWelcome.kt` | Owner and Recipient remain separate workspaces |
| 3D vault / authorization reveal | `vault/FolioExperienceVaultPortal.kt`, `vault/FolioExperienceAuthorizationReveal.kt` | SceneView portal is decorative/feedback only; server authorization and local persistence remain authoritative |
| Owner overview | `owner/FolioOwnerDocumentsScreens.kt` | Real document, device-binding, recipient and aggregate PDF-storage metrics; no fabricated quotas |
| Owner documents / detail | `owner/FolioOwnerDocumentsScreens.kt` | Search, recipient grouping, document metadata, activation code, access enable/disable and device revocation |
| Owner upload | `owner/FolioOwnerUploadScreen.kt` | One separate PDF grant per recipient; bounded PDF selection and actual upload-byte progress; server-preparation percentage is not fabricated |
| Owner devices / security / profile | `owner/FolioOwnerDevicesScreen.kt`, `owner/FolioOwnerSecurityScreen.kt`, `owner/FolioOwnerProfileScreen.kt` | Existing server operations; portrait remains local-only and is not authentication |
| Owner activity | `owner/FolioOwnerActivityScreen.kt` | Dedicated adaptive-navigation destination for renewal approvals and notifications |
| Owner / Recipient chat | `owner/FolioOwnerChatScreen.kt`, `recipient/FolioRecipientChatScreens.kt` | Uses existing chat DTOs and API operations |
| Recipient home / My folder / grant detail | `recipient/FolioRecipientLibraryScreens.kt` | Encrypted local grants, search, separate grant records and device-bound access |
| Recipient access / device profile / activity | `recipient/FolioRecipientAccessScreen.kt`, `recipient/FolioRecipientLibraryScreens.kt`, `recipient/FolioRecipientActivityScreen.kt` | Local device profile only; no invented Recipient cloud account |
| Protected continuous reader | `reader/FolioProtectedDocumentReaderScreen.kt` | Server-rendered page images, first-page opening gate, unified visible-page loading, page retry, zoom/pan, Lamp and privacy veil; page cache remains memory-only |
| Adaptive navigation | `layout/FolioExperienceAdaptiveScaffold.kt`, `layout/FolioExperienceWindowInfo.kt` | Compact/medium/expanded and fold-aware compositions; physical-device acceptance remains pending |

## Source refinements in this resume

- Owner Activity is now a first-class Owner navigation destination, not only a transient dashboard route.
- Owner dashboard metrics use stable G3 information surfaces and include document count, device bindings, unique labelled recipients and aggregate stored PDF size. Pending and failed initial loads no longer appear as a false zero.
- Recipient metrics use stable G3 surfaces; Recipient library labels consistently use “My folder”.
- Owner upload copy explicitly states that each upload creates one separate protected grant for one recipient.
- The reader's first-page gate is limited to initial opening; it no longer blocks the continuous reader if page 1 is later evicted while other pages remain cached.
- Initial and manually entered server URLs are health-checked before workspace selection. A failed health check returns the user to the connection form with an error rather than entering an unreachable vault.
- The Recipient authorization reveal displays the consumed one-time vault code alongside the verified recipient/document label before the 3D mechanism completes. The code remains covered by the existing `FLAG_SECURE` policy and is cleared when the reveal is consumed or dismissed.

## Explicitly blocked or unresolved

- The current Android API and backend route sources do not expose an Owner 24-hour renewal-approval inbox/decision endpoint. The Owner Activity screen explains this and does not fake approval actions.
- No in-app notification feed or push-registration endpoint is exposed. Owner and Recipient notification surfaces remain honest empty states.
- No remote folder CRUD contract was confirmed. Owner documents are grouped by recipient label; Recipient My folder represents separate encrypted grants. Do not add fake remote folder creation.
- **Server-side page pre-preparation remains a backend gap:** the current upload route validates page count, encrypts and stores the source PDF; the page endpoint renders each watermarked image on demand. The upload UI now describes this accurately instead of claiming that every protected page has already been prepared. The requested prepare-before-reader pipeline must be implemented after the UI phase.
- Owner portrait is local device storage only; no server profile-image sync is confirmed.
- Exact later Lamp timings/dimensions and optional break-time behavior remain unresolved because the saved master text is truncated. Current values are engineering defaults, not claimed exact source requirements.
- CDN photo availability, final composite contrast, font scaling, TalkBack, reduced-motion behavior, SceneView performance, foldable posture and all rendered visual acceptance still require the post-UI verification stage.

## Resume rule

Continue implementing the remaining source-level UI gaps in `ui/experience/`, preserve API/security/domain contracts, and do not run builds/tests/lint/CI/APK until the complete Owner + Recipient UI source gate is finished and the user authorizes the verification phase.
