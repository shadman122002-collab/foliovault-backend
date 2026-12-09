# FolioVault — Owner / Recipient Source Coverage Matrix

**Review date:** 9 December 2026  
**Repository:** `shadman122001/foliovault-backend`  
**Base:** `main` at `0a725c339863fe0894871da14d546380b64aba87`  
**Work branch:** `work/folio-ui-source-completion-20261209`  
**Review type:** source-level traceability only; no runtime/test acceptance.

## 1. Presentation architecture and preservation boundary

| Area | Current source | Coverage notes |
|---|---|---|
| Android entry and platform security | `app/src/main/java/com/example/MainActivity.kt` | Root wiring, ViewModel collection, `FLAG_SECURE` covers Owner login/rotation credentials, one-time activation reveal and Recipient sensitive states; lifecycle/window-focus privacy veil remains in platform activity. |
| Product root and role isolation | `ui/experience/FolioVaultExperienceRoot.kt` | Connection, Welcome, Owner and Recipient workspaces are routed separately. Owner and Recipient are not rendered as concurrent role workspaces. |
| Design tokens/theme | `ui/experience/design/FolioVaultExperienceTokens.kt`, `FolioVaultExperienceTheme.kt` | New semantic light identity and design tokens. |
| Material system | `ui/experience/design/FolioVaultExperienceSurfaces.kt` | G0 atmosphere, G1 signature glass, G2 transient acrylic, G3 stable content, G4 matte reading canvas. |
| Adaptive shell | `ui/experience/layout/FolioExperienceAdaptiveScaffold.kt`, `FolioExperienceWindowInfo.kt` | Window-size and fold-feature-aware layout source. Physical-device behavior is not yet accepted. |
| Shared state surfaces | `ui/experience/shared/FolioExperienceStateSurfaces.kt` | Reusable loading, empty, error, message and confirmation surfaces. Each route still needs final state-by-state acceptance. |

The rejected presentation packages are absent from current source: `ui/screens`, `ui/theme`, `ui/v2`, `ui/designsystem`, and `ui/settings`. No new screen in this branch imports those packages. Do not repeat the deletion or restore old layouts.

## 2. Shared entry, vault and authorization

| User journey | Source |
|---|---|
| Server URL and saved connection setup | `vault/FolioExperienceConnectionSetup.kt` |
| Welcome environment, role choice, vault portal | `vault/FolioExperienceWelcome.kt`, `vault/FolioExperienceVaultPortal.kt` |
| Server-backed authorization reveal | `vault/FolioExperienceAuthorizationReveal.kt` |
| Server health/connection route coordination | `FolioVaultExperienceRoot.kt` |

The procedural Opalescent Vault and Blue System Core are presentation only. They must never imply authorization before the real Owner session restoration/login or Recipient activation succeeds. The reduced-motion path must preserve the same truthful state transition.

## 3. Owner experience

| Screen / flow | Source |
|---|---|
| Passphrase access, busy and rejected-credential states | `owner/FolioOwnerAccessScreen.kt` |
| Overview and document/service metrics | `owner/FolioOwnerDocumentsScreens.kt` |
| Document library and detail | `owner/FolioOwnerDocumentsScreens.kt` |
| Upload and real operation progress | `owner/FolioOwnerUploadScreen.kt` |
| Bound-device list and details | `owner/FolioOwnerDevicesScreen.kt` |
| Session/security controls | `owner/FolioOwnerSecurityScreen.kt` |
| Local Owner identity/profile and portrait crop | `owner/FolioOwnerProfileScreen.kt` |
| Activity, notifications and renewal review actions | `owner/FolioOwnerActivityScreen.kt` |
| Chat inbox, conversation, request and moderation surfaces | `owner/FolioOwnerChatScreen.kt` |

Profile/avatar storage is local-only unless a verified API explicitly provides a different capability. One-time activation secrets must retain their established short-lived handling and must not be logged or sent to AI.

## 4. Recipient experience

| Screen / flow | Source |
|---|---|
| Local bootstrap, activation and bound-device access | `recipient/FolioRecipientAccessScreen.kt` |
| Home / grant summary | `recipient/FolioRecipientLibraryScreens.kt` |
| Bound grant library / My Folder view | `recipient/FolioRecipientLibraryScreens.kt` |
| Grant detail and device profile | `recipient/FolioRecipientLibraryScreens.kt` |
| Activity and in-app notifications | `recipient/FolioRecipientActivityScreen.kt` |
| Chat picker/request/timeline | `recipient/FolioRecipientChatScreens.kt` |

The Recipient library and My Folder must reflect actual grants. There is no confirmed remote folder CRUD API in the inspected source, so do not present fabricated remote folders or folder-management actions as operational.

## 5. Protected document and Reader/Lamp

| Feature | Source / current status |
|---|---|
| Server preparation progress/retry/continue-later | `reader/FolioDocumentPreparationScreen.kt` |
| Continuous vertical protected PDF pages | `reader/FolioProtectedDocumentReaderScreen.kt` |
| First-page gate and visible-page loading/retry | `FolioProtectedDocumentReaderScreen.kt` |
| Per-page zoom and bounded pan; explicit controls | `FolioProtectedDocumentReaderScreen.kt` |
| Privacy veil and resume path | `FolioProtectedDocumentReaderScreen.kt` plus ViewModel/Activity state |
| Physical Lamp, cable/body motion and local bulb glow; PDF page pixels remain untouched | `FolioProtectedDocumentReaderScreen.kt` |
| Warm Lamp / Bedtime Mode, warmth/intensity settings | `FolioProtectedDocumentReaderScreen.kt` |
| Optional break reminder | `FolioProtectedDocumentReaderScreen.kt`; off by default, intervals 20/30/45/60 minutes, pauses during privacy veil, non-blocking and reader-local |

Reader page pixels remain the actual protected server-rendered pages. Do not blur, tint, decorate, rewrite or otherwise modify the PDF page image as part of the visual material system. The Lamp surrounds/illuminates the reading environment; it does not alter source document content.

## 6. Atmosphere and FAV reference placement

| Route | Current visual source direction |
|---|---|
| Welcome | Authentic Banff alpine-lake photo (Sergey Pesterev / Unsplash) with restrained pearl/opal atmosphere. |
| Authenticated Owner Overview/Documents | Authentic misty evergreen forest photo (Martina Nette / Unsplash) with restrained glass/gradient composition. |
| Connection setup | Full-screen distant procedural Opalescent Vault / Blue System Core behind the URL form; fixed distant camera, no orbit and no scenic photo. A successful health check proceeds to the Welcome camera approach. |
| Recipient Home / My Folder | Authentic misty evergreen forest photo (Martina Nette / Unsplash) at restrained lower opacity (0.13f), with pearl/opal/sage gradient and opaque G3 foreground content. |
| Protected Reader | No nature image, no droplets and no blur; matte G4 canvas only. |

`RefImg/fav.jpeg` (image 09 of `refimg.zip`) informs the nature-integrated glass-workspace composition; it is not a shipped asset. The controlling later 8 December manifest/traceability update permits the misty forest on Recipient Home/My Folder as well as Owner Overview/Documents; Recipient Home/My Folder uses lower opacity. This is implemented by the current `FolioVaultExperienceRoot.kt` route selector. The older 7 December source-review exclusion of all Recipient photo routes is superseded. Check creator/source/license metadata before shipping any production photo.

## 7. API/product capability constraints

- In-app notifications and the 24-hour renewal request/Owner decision flows have source implementation recorded in the 7 December source-review addendum; deployment integration still needs evidence.
- Server-side document preparation and encrypted per-device page delivery have source implementation recorded; worker/storage throughput and deployment recovery remain unmeasured.
- FCM/OS push is not active; Firebase project/app credentials are absent.
- Remote folder CRUD is not present in the inspected API contract. Use grant-derived views only.
- AI assistance remains disabled; never send PDFs, page images, document keys, activation/share codes, tokens or credentials to AI.
- Device-key binding is not the same as hardware-backed immutable device identity; Key Attestation remains unverified.
- Production migrations 0004–0006 have not been applied; do not apply production migrations or deploy without the required explicit approval.

## 8. Source-level review result and remaining acceptance

A source inspection of all 28 Kotlin files under `ui/experience/` found the expected Owner, Recipient, shared, vault and Reader composables. The latest full-package scan found no TODO/FIXME/NotImplemented markers, empty `onClick = {}` callbacks, duplicate imports, or imports from rejected UI packages. One duplicate `rememberSaveable` import in `FolioRecipientChatScreens.kt` was removed and read back. The Reader's protected-page image path and reserved lamp geometry were also read back. These are static source inspections only; they do not establish compilation or runtime behavior.

This does **not** establish compilation, runtime behavior, visual fidelity, accessibility compliance, performance, API integration or device acceptance.

Still required before Gate 2 can be declared complete:
- Final screen/state/action traceability against the three governing sources and actual current ViewModel/API states.
- Verify every network destination's initial loading, refresh, true empty, failure, stale data, session expiry, busy, success and confirmation behavior.
- Verify no fabricated capacity/progress/folder/notification/AI state is exposed.
- Verify all role navigation, deep routes, back behavior and retained selection on resize.
- Verify profile/avatar local-storage failure, upload cancellation/failure/reconnect, device revoke, session expiry, renewal approval/denial, notification mark-as-read and chat moderation states.
- Verify Reader preparation/retry/revocation/privacy-veil/page memory/continuous scroll/zoom/Lamp/reduced-motion/break reminder state coherence.
- Check typography scaling, semantics, focus order, keyboard/IME, 48dp target sizing, orientation/resize/fold coordinates at source level.

**Testing freeze remains active:** do not run Gradle build, Kotlin compile, lint, Android or backend tests, CI, emulator screenshots, APK build or deployment until the complete Owner + Recipient UI source implementation is checked off and UI acceptance is ready. The formal 8 December handoff's seven gates remain the controlling release order.


## 9. 9 December continuation deltas
- `reader/FolioProtectedDocumentReaderScreen.kt`: the physical Warm Lamp no longer tints protected PDF pixels and now has responsive clearance above the continuous page list (72×96 dp/112 dp reserved below 460 dp viewport height; 96×128 dp/144 dp otherwise). Latest blob `c368747e878b1d76aa9a9d60a16fc2839463c8b2`, source commit `389a73652c9ec15137d482340ff6e9d0a4d3b783`. Geometry is source-reviewed; visual/runtime clearance remains for Gate 3.

- `owner/FolioOwnerUploadScreen.kt` and `FolioVaultExperienceRoot.kt`: source URI permission is released on actual upload-route exit/session loss/provider rejection/upload acceptance, not on adaptive composition disposal; callback identity protects retained selection during fold/window reflow. Local buffer is zeroed on disposal. Latest blobs: `662952b3e7e7abb3cf1ac8058cdadc8d69c15a5f` (upload) and `490ab2b3b9b6008dfc9878b8acb7ba9dc201da84` (root), code commit `6589df5318d55f750dd0e8836ac77e2f1de43c7d`. Runtime provider/reflow validation remains for Gate 3.

- `MainActivity.kt`: `FLAG_SECURE` now also covers non-empty current/new Owner passphrase-rotation fields; authentication and session logic are unchanged. Latest source blob: `d5161a587d3d11611cc45e59bd6721744de6ce6d` (code commit `2eef9497154ffe6aec66611725d0a05110f2fd16`). Runtime screenshot/recents behavior remains for Gate 3.

- `reader/FolioProtectedDocumentReaderScreen.kt`: removed the page-level Warm Lamp color overlay so protected server-rendered PDF bitmaps remain visually untouched. Warmth/intensity continue to affect the physical lamp and the surrounding matte Reader canvas. Latest source blob: `c63ba4dd25e76a586abefd1981abf2b55e51165f` (commit `05efc03363673f576029ad9c694ea12ba3b2480c`).

- `vault/FolioExperienceAuthorizationReveal.kt` now honors the debug-only heavy-visual renderer switch already exposed by MainActivity. Normal release mode keeps the 3D vault; a debug test launch with heavy visuals disabled uses a static lock icon and skips the reveal animation wait. The Root passes the same flag consistently to Connection, Welcome and both Owner/Recipient reveal branches. This does not bypass authentication or alter any security state.

- `vault/FolioExperienceWelcome.kt`: the procedural vault portal is now full-screen, composed behind the role-selection overlay. The camera's approach is window-aspect-aware and its orbit remains available on this Welcome scene.
- `vault/FolioExperienceAuthorizationReveal.kt`: verified recipient/owner label and optional vault code are presented as text directly over the full-screen vault scene; the label settles before the automatic iris/shield sequence. Continue remains disabled until the reveal reaches its authorized completion point. This visual sequence is triggered only by the actual successful authorization branches in the root; it never authorizes access itself.
- `vault/FolioExperienceVaultPortal.kt`: `allowOrbit` gate added. Welcome defaults to true; Connection Setup and Authorization Reveal explicitly set false.
- `vault/FolioExperienceConnectionSetup.kt`: the first-run server URL stage is now a full-screen distant locked vault behind the URL form; camera approach and orbit are disabled here. A successful health check proceeds to the full-screen Welcome scene, where camera approach/orbit is enabled.
- `reader/FolioProtectedDocumentReaderScreen.kt`: optional in-app break reminder added; Off by default, intervals 20/30/45/60 minutes, pauses while the privacy veil is active, supports restart/disable, never modifies/obscures/stops PDF content and does not create OS notifications. The numeric intervals are implementation defaults because the master source truncates before the detailed Reader timing rules.
- Latest source review confirmed unique imports and balanced delimiter counts in these changed Kotlin files. This is not compilation or runtime verification.

### Latest reviewed blob identifiers
| Source | Blob SHA |
|---|---|
| `FolioVaultExperienceRoot.kt` | `490ab2b3b9b6008dfc9878b8acb7ba9dc201da84` |
| `recipient/FolioRecipientChatScreens.kt` | `c5458dcb163c4005a0c04d4f7201bf7957f3201e` |
| `owner/FolioOwnerUploadScreen.kt` | `662952b3e7e7abb3cf1ac8058cdadc8d69c15a5f` |
| `MainActivity.kt` | `d5161a587d3d11611cc45e59bd6721744de6ce6d` |
| `vault/FolioExperienceWelcome.kt` | `661ae541db752a41e5e8cf6740d31e4fb66f92f1` |
| `vault/FolioExperienceAuthorizationReveal.kt` | `177a26a87aad01fba0c9700b991fd2a3f911dd89` |
| `vault/FolioExperienceVaultPortal.kt` | `ae2eb34831f34efdb436dfccc237a4e366541718` |
| `vault/FolioExperienceConnectionSetup.kt` | `2a57a0be675644a7542722c5b4bdfbf06aafb4b0` |
| `reader/FolioProtectedDocumentReaderScreen.kt` | `c368747e878b1d76aa9a9d60a16fc2839463c8b2` |

The open draft review checkpoint is PR #8: https://github.com/shadman122001/foliovault-backend/pull/8. It is unmerged; its base is `main` at `0a725c339863fe0894871da14d546380b64aba87`.
