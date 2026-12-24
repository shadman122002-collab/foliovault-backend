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
| Welcome | Authentic Banff alpine-lake photo (Sergey Pesterev / Unsplash) with pearl/opal atmosphere; current root photo alpha is 0.34f. |
| Authenticated Owner Overview/Documents | Authentic Costa Rica rainforest photo (Katherina Lipatnikova / Unsplash) with route-specific glass/gradient composition; current root photo alpha is 0.40f. |
| Connection setup | Full-screen distant procedural Opalescent Vault / Blue System Core behind the URL form; fixed distant camera, no orbit and no scenic photo. A successful health check proceeds to the Welcome camera approach. |
| Recipient Home / My Folder | Authentic Costa Rica rainforest photo (Katherina Lipatnikova / Unsplash) at 0.30f alpha, with pearl/opal/sage gradient and opaque G3 foreground content. |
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

**Gate 2 — Owner/Recipient UI source implementation: complete (9 December 2026).** The complete set of 28 Kotlin files under `ui/experience/` was fetched and inspected, and the screen/state/action paths were traced against the existing Owner/Recipient ViewModels and API/repository contracts.

The source review covered:
- Owner access, overview, documents, derived recipient grouping, upload, bound devices, profile/avatar, security/session, renewal approvals, notifications and chat.
- Recipient bootstrap/activation, local grant library and details, device profile, renewal/token path, access issues, notifications, chat and local unlink semantics.
- Reader server preparation progress/retry/continue-later, continuous protected page list, visible-page loading/retry, bounded RAM page cache, zoom/pan, lifecycle privacy veil, revocation cleanup, Warm Lamp, reduced-motion behavior and non-blocking break reminder.
- Role-exclusive routing, deep destinations, back behavior, saveable selections across adaptive layout changes, fold/window-aware navigation, input/IME handling, semantic labels and minimum touch-target tokens.
- Network-backed initial loading, refresh, true empty, error/retry, stale data, busy and success feedback for the supported Owner/Recipient destinations. Confirmation dialogs are used for destructive local/server actions where applicable.

The post-fix static scan found no TODO/FIXME/NotImplemented markers, empty `onClick = {}` handlers, duplicate imports, or imports from the rejected UI packages. One duplicate `rememberSaveable` import was removed. Owner dashboard metrics, Recipient grant groupings, upload byte progress and server PDF preparation progress were checked against actual state values. The UI does not claim remote folder CRUD, OS push notifications, AI functionality or a server storage quota that the current app/API does not provide.

Upload behavior is explicitly bounded by the current contract: the selected PDF remains available for retry after a failed request and its persisted URI grant is released after success or actual Upload-route exit. There is no user-facing mid-transfer cancellation operation in the present ViewModel/API contract, so no cancel button is shown.

These are source-level checks only. They do **not** establish compilation, rendered fidelity, runtime interaction, accessibility compliance, responsiveness, performance, deployment integration or physical-device acceptance.

**Gate 3 remains not accepted:** source-level contrast, semantics, explicit touch-target, responsive-layout and reduced-motion checks have been reviewed and executable contrast/touch-target assertions plus Welcome screenshot capture have been added. However, rendered comparisons against the saved references; actual compact/medium/expanded, landscape, tablet and fold behavior; font-scale; TalkBack/focus; screenshot/recents privacy; runtime performance/frame-time/RAM; and Reader lamp/page clearance remain unverified.

No successful Gradle build, Kotlin compilation, lint, Android unit/Robolectric/instrumented test, backend test, emulator screenshot, APK build, deployment or production migration has been produced. The Gate 3 workflow produced three runs (`48247444577`, `48248264642`, `48248836148`). The latest run was retried once. Every recorded attempt ended before runner allocation (`runner_id=0`, no runner name or steps); no compile/test result exists. This is a pre-runner allocation/scheduling failure, not evidence of an app compilation failure. The seven-gate release order remains controlling.



## 9. 9 December continuation deltas
- **Build environment blocker (9 Dec 2026):** Java 21 is present, no system Gradle executable is installed, container DNS could not resolve GitHub to retrieve the source for the wrapper, and the latest branch head has no returned PR workflow runs. No compile/test/APK result exists; this is not evidence of a Kotlin build failure.

- `recipient/FolioRecipientActivityScreen.kt`: true-empty notification copy now reads “No vault notifications yet”; it is a copy-only correction. Latest blob `ad4711d40f6bbf06d4e88e28bcda81c36547c733` (commit `ac997bf18e4cea1f0d069115e359ad90da3c50fd`).
- `recipient/FolioRecipientLibraryScreens.kt`: displays “Keystore security level” for the returned security-level label rather than calling it the key. Latest blob `a8aa8a6b8f93db7442a86086bdeac161e641c30d` (commit `0bc7aafad06edcb799ea333fb3061d972822d3c1`).
- `reader/FolioProtectedDocumentReaderScreen.kt`: the physical Warm Lamp no longer tints protected PDF pixels and now has responsive clearance above the continuous page list (72×96 dp/112 dp reserved below 460 dp viewport height; 96×128 dp/144 dp otherwise). Latest blob `c368747e878b1d76aa9a9d60a16fc2839463c8b2`, source commit `389a73652c9ec15137d482340ff6e9d0a4d3b783`. Geometry is source-reviewed; visual/runtime clearance remains for Gate 3.

- `owner/FolioOwnerUploadScreen.kt` and `FolioVaultExperienceRoot.kt`: source URI permission is released on actual Upload-route exit/session loss/provider rejection or after server-confirmed upload success (not merely when the ViewModel accepts the job); cleanup is not tied to adaptive composition disposal, and callback identity protects retained selection during fold/window reflow. Local buffer is zeroed on disposal. Latest blobs: `662952b3e7e7abb3cf1ac8058cdadc8d69c15a5f` (upload) and `490ab2b3b9b6008dfc9878b8acb7ba9dc201da84` (root), code commit `6589df5318d55f750dd0e8836ac77e2f1de43c7d`. Runtime provider/reflow validation remains for Gate 3.

- `MainActivity.kt`: `FLAG_SECURE` now also covers non-empty current/new Owner passphrase-rotation fields; authentication and session logic are unchanged. Latest source blob: `d5161a587d3d11611cc45e59bd6721744de6ce6d` (code commit `2eef9497154ffe6aec66611725d0a05110f2fd16`). Runtime screenshot/recents behavior remains for Gate 3.

- `reader/FolioProtectedDocumentReaderScreen.kt`: intermediate source commit `05efc03363673f576029ad9c694ea12ba3b2480c` first removed the page-level Warm Lamp overlay. It was superseded by the responsive lamp-clearance implementation at blob `c368747e878b1d76aa9a9d60a16fc2839463c8b2` / commit `389a73652c9ec15137d482340ff6e9d0a4d3b783`, which also reserves the complete lamp header above the PDF pages.

- `vault/FolioExperienceAuthorizationReveal.kt` now honors the debug-only heavy-visual renderer switch already exposed by MainActivity. Normal release mode keeps the 3D vault; a debug test launch with heavy visuals disabled uses a static lock icon and skips the reveal animation wait. The Root passes the same flag consistently to Connection, Welcome and both Owner/Recipient reveal branches. This does not bypass authentication or alter any security state.

- `vault/FolioExperienceWelcome.kt`: the procedural vault portal is now full-screen, composed behind the role-selection overlay. The camera's approach is window-aspect-aware and its orbit remains available on this Welcome scene.
- `vault/FolioExperienceAuthorizationReveal.kt`: verified recipient/owner label and optional vault code are presented as text directly over the full-screen vault scene; the label settles before the automatic iris/shield sequence. Continue remains disabled until the reveal reaches its authorized completion point. This visual sequence is triggered only by the actual successful authorization branches in the root; it never authorizes access itself.
- `vault/FolioExperienceVaultPortal.kt`: `allowOrbit` gate added. Welcome defaults to true; Connection Setup and Authorization Reveal explicitly set false.
- `vault/FolioExperienceConnectionSetup.kt`: the first-run server URL stage is now a full-screen distant locked vault behind the URL form; camera approach and orbit are disabled here. A successful health check proceeds to the full-screen Welcome scene, where camera approach/orbit is enabled.
- `reader/FolioProtectedDocumentReaderScreen.kt`: optional in-app break reminder added; Off by default, intervals 20/30/45/60 minutes, pauses while the privacy veil is active, supports restart/disable, never modifies/obscures/stops PDF content and does not create OS notifications. The numeric intervals are implementation defaults because the master source truncates before the detailed Reader timing rules.
- Latest source review confirmed unique imports and balanced delimiter counts in these changed Kotlin files. This is not compilation or runtime verification.


### Gate 3 source-level review and CI preparation (9 December 2026)

- Theme and banner colors were measured with the WCAG sRGB relative-luminance formula. Current ratios include primary text/porcelain 12.56:1, secondary text/variant 7.99:1, success banner 5.90:1, warning banner 5.68:1, danger banner 5.60:1 and tertiary Reader ink/Reader matte canvas 4.99:1. These are source-token calculations; background image rendering and contrast in all states still require screenshot/device measurement.
- Status banners now use opaque semantic G3 surfaces; loading/empty/error headings expose heading semantics.
- Explicit 48 dp minimum touch regions were added to the Owner passphrase visibility, Owner overview activity, Owner document refresh, Owner device refresh and Recipient notification refresh actions. Icon descriptions were checked for the custom icon-only actions.
- `FolioVaultRobolectricTest.kt` now contains actual Compose token contrast assertions and a measured compact-navigation semantic target check of at least 48 dp. Tests have not executed yet.
- `FolioVaultRendererInstrumentedTest.kt` now captures the rendered Welcome scene from Android `UiAutomation.takeScreenshot()` into the app cache. The CI workflow pulls this file from the emulator into the artifact path.
- The Android validation workflow installs compile platform API 37 and Build-Tools 37.x, uses the checked-in Gradle 9.9.2 wrapper, and uses API 36 emulator to match `targetSdk 36`. The PR-scoped `ui-acceptance.yml` calls the existing Android validation workflow without enabling backend A-to-Z.
- `FolioExperienceNaturalPhoto.kt` now temporarily owns decoded native bitmaps with an `AtomicReference` until Compose state accepts them; cancellation before transfer recycles the bitmap. The bounded HTTPS/RAM-only/no-disk-cache policy is unchanged.
- Reduced-motion source paths were traced: Reader lamp, vault camera approach, authorization reveal and workspace transitions snap to the end state when Android animator duration is zero. Filament materials are destroyed when their remembered composables leave composition.
- Two workflow runs were returned for these changes and each failed before runner allocation. Job metadata had no runner ID, no runner name, no executed steps, no log or artifacts. The tool could not return the precise GitHub scheduler reason. Do not describe this as an Android compile/test failure.

- Third Gate 3 workflow run `48248836148` on head `4c1ad0650c8e2f4ce878c91d95de21b4273d46ef` also failed before runner allocation. Its failed job `148113910600` was explicitly retried; retry job `148206851777` again has `runner_id=0`, blank runner name, no steps and no log URL. Three attempts total are blocked before runner execution. No Android compile/test result exists.

### Latest reviewed blob identifiers
| `FolioExperienceNaturalPhoto.kt` | `04e7c5e82f2f21f5d52e0d0d3ea76b54f0fdd545` |
| `FolioVaultExperienceTokens.kt` | `06596d13adbd80362dc4053c81fdc7095aa3fd42` |
| `shared/FolioExperienceStateSurfaces.kt` | `b6fc89c2a4616af3a7eadce7217270954b1a071c` |
| `test/FolioVaultRobolectricTest.kt` | `ca038415e5b6a57a7df22d156d93f48ee9c76975` |
| `androidTest/FolioVaultRendererInstrumentedTest.kt` | `3e257319eedd67b3640a6cec106d4fcabb03c9be` |
| `.github/workflows/android-validation.yml` | `5529e41a0aaa8169edb6dea7c5216b61111dfc2e` |
| `.github/workflows/ui-acceptance.yml` | `52cf3514f9ee2e7b17ba23fc9e84be0e1490632e` |

| Source | Blob SHA |
|---|---|
| `FolioVaultExperienceRoot.kt` | `490ab2b3b9b6008dfc9878b8acb7ba9dc201da84` |
| `recipient/FolioRecipientChatScreens.kt` | `c5458dcb163c4005a0c04d4f7201bf7957f3201e` |
| `recipient/FolioRecipientActivityScreen.kt` | `ad4711d40f6bbf06d4e88e28bcda81c36547c733` |
| `recipient/FolioRecipientLibraryScreens.kt` | `a8aa8a6b8f93db7442a86086bdeac161e641c30d` |
| `owner/FolioOwnerUploadScreen.kt` | `662952b3e7e7abb3cf1ac8058cdadc8d69c15a5f` |
| `MainActivity.kt` | `d5161a587d3d11611cc45e59bd6721744de6ce6d` |
| `vault/FolioExperienceWelcome.kt` | `661ae541db752a41e5e8cf6740d31e4fb66f92f1` |
| `vault/FolioExperienceAuthorizationReveal.kt` | `177a26a87aad01fba0c9700b991fd2a3f911dd89` |
| `vault/FolioExperienceVaultPortal.kt` | `ae2eb34831f34efdb436dfccc237a4e366541718` |
| `vault/FolioExperienceConnectionSetup.kt` | `2a57a0be675644a7542722c5b4bdfbf06aafb4b0` |
| `reader/FolioProtectedDocumentReaderScreen.kt` | `c368747e878b1d76aa9a9d60a16fc2839463c8b2` |

The open draft review checkpoint is PR #8: https://github.com/shadman122001/foliovault-backend/pull/8. It is unmerged; its base is `main` at `0a725c339863fe0894871da14d546380b64aba87`.


 
## 10. Current-session visual-system continuation (9 Dec 2026)

- `FolioVaultExperienceTheme.kt` now defines 23 page/state palettes, including distinct Owner document-detail and Recipient document-detail themes.
- `FolioVaultExperienceSurfaces.kt` maps all 23 route/state themes to their own gradient triplet and glass accent.
- `FolioVaultExperienceRoot.kt` routes Owner transient document detail and Recipient library detail to those distinct themes.
- The FAV reference `RefImg/fav.jpeg` is a 3840×2160 rainforest desktop UI screenshot; it informs the composition only and is not shipped as a wallpaper. The workspace photo is now a separately licensed Costa Rica rainforest image by Katherina Lipatnikova (Unsplash License); attribution is recorded in source.
- Photo opacity/gradient strength has been raised for a more visible nature atmosphere on Welcome, Owner Overview/Documents and Recipient Home/My Folder. Dense content remains on stable surfaces; Reader remains photo-free.
- Motion preference tracks animator-duration, transition-animation and window-animation scale settings.
- Gate 3 workflow is manual-only until the complete UI milestone is ready for explicit verification.
- These updates are source-level only. Phone/foldable/tablet/landscape/font-scale/TalkBack/motion/performance and rendered visual acceptance remain pending. No build/test/APK result is implied.


 
## 11. Destination-theme and contrast correction — 9 Dec 2026

- The actual active destination inventory is 20 themes. Recipient's PROFILE navigation destination presents a local bound-device profile; it is themed as `RECIPIENT_DEVICES`. The unused `RECIPIENT_PROFILE` theme was removed.
- Every one of the 20 enum destinations is now mapped to its own Material palette, gradient triplet and functional-glass accent, and each is selected by the root route.
- All 23 page secondary accents were darkened and two primary-container surfaces were adjusted after sRGB calculations found inadequate pairings. The latest source audit covers white labels, secondary text on each page's surfaces/variants/containers, primary on containers, tertiary ink and principal content surfaces; no tested pair remains below 4.5:1. These calculations do not prove rendered contrast over the photo/gradient composite.
- The Owner Devices list now allows long document names to wrap beyond two lines.
- A complete static scan of all 28 `ui/experience/` Kotlin files found no TODO/FIXME/NotImplemented markers, empty click callbacks or duplicate imports. This does not replace compilation, runtime, TalkBack, visual or device acceptance.


 
## 12. Authorization and preparation destination themes — 9 Dec 2026
- Owner authorization reveal, Recipient authorization reveal and Recipient PDF preparation now each have distinct page themes.
- Owner gold authorization styling is withheld while document hydration is pending or failed; it appears only after the verified Owner document state is ready.
- Recipient authorization styling follows the successful activation-reveal state; preparation uses a dedicated blue-core theme. Natural-photo scenery is suppressed during authorization reveal so the full-screen vault composition remains clear.
- 23/23 destination and route-state themes now have distinct palette, gradient and glass-accent mappings. This is source-only evidence.


## 13. All-page source contrast regression — 9 Dec 2026
- The contrast regression source now runs through every one of the 23 active route/state themes and defines 14 semantic foreground/background pair checks per page.
- Static sRGB calculations of the current palette show every checked pair at 4.5:1 or higher. The test source has not been executed; no CI/test pass is claimed. Actual photo/gradient composite, rendered contrast and TalkBack/device acceptance remain Gate 3 evidence.
- Latest branch head for the source-test expansion: `99347136ac18603c2fd9dd119fa2e5165d83dc2a`.


## 14. Adaptive navigation test-source expansion — 9 Dec 2026
- The Robolectric test source checks navigation target height at 48 dp or greater across compact, medium, expanded, book-fold, tabletop-fold and short-landscape arrangements.
- A 2.0 font-scale source case checks that compact navigation remains visible, touchable and changes destination.
- These test methods are not executed until the full UI source milestone and the user's testing gate are satisfied.


## 15. Preparation atmosphere and latest source regression checkpoint — 9 Dec 2026
- Root suppresses the scenic rainforest layer while the Recipient server-preparation screen is active, preserving the dedicated preparation gradient and clear progress focus. The protected Reader remains G4 matte and scenery-free.
- Current source regression covers 23 page/state palettes × 14 color pairs and asserts every route/state has a unique primary accent.
- Navigation touch-target source checks cover compact phone, medium window, expanded window, vertical book-fold, horizontal tabletop-fold and short-landscape layouts; large-font source case uses 2.0 font scale.
- Latest branch head: `570dcc78ec69add024b419e39783b95640f7a3c8`. Test code is not executed; rendered/device acceptance remains pending.


## 10. 10 December 2026 — photo route source-of-truth reconciliation

The earlier 0.13f Recipient opacity and Martina Nette forest description in this matrix were stale and contradicted the controlling 9 December asset manifest. The live `FolioVaultExperienceRoot.kt` route selector and the 9 December manifest agree on the current photo routing:
- Welcome / Banff lake: 0.34f alpha.
- Owner Overview/Documents / Costa Rica rainforest: 0.40f alpha.
- Recipient Home/My Folder / Costa Rica rainforest: 0.30f alpha.
- All other non-Reader routes: no photo; protected Reader: no photo.

This is a documentation correction only. It does not claim rendered crop, contrast, memory, network or device acceptance; those remain Gate 3 checks.
