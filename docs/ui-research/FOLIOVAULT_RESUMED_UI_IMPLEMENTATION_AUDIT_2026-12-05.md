# FolioVault — Resumed UI Implementation Audit

**Date:** 2026-12-05  
**Repository:** `shadman122001/foliovault-backend`  
**Branch:** `main`  
**Status:** source-only implementation and audit; redesign remains in progress.  
**Verification boundary:** no Gradle build, lint, unit/UI/Android test, CI, APK, deployment, emulator render, screenshot, TalkBack session or physical-device acceptance has been run.

---

## 1. Executive record

The rejected legacy presentation was already removed in commit `835bdd256f226e3f5f1179b4102fa28cb6694d72`. That deletion was checked against its parent and repository tree. It must not be repeated and the deleted visuals/screens must not be restored as a design foundation.

The active presentation path is now a new `ui.v2` implementation:

- `app/src/main/java/com/example/MainActivity.kt`
- `app/src/main/java/com/example/ui/v2/FolioVaultTheme.kt`
- `app/src/main/java/com/example/ui/v2/FolioVaultAppRoot.kt`
- `app/src/main/java/com/example/ui/v2/FolioVault3DPortalV2.kt`
- `app/src/main/java/com/example/ui/v2/FolioFoldInfo.kt`
- `app/src/main/java/com/example/ui/v2/OwnerProfileV2.kt`

The new root is wired to the preserved Owner and Recipient ViewModels. The repository/API/security layers remain the source of truth for operations and authorization. This is source-level progress only, not proof of buildability or runtime correctness.

The current visual direction remains **Premium Light Glass × Natural Atmosphere**: a milky opalescent environment around a separate blue crystalline computational core. Dense information uses stable, opaque/tinted surfaces; protected PDF pages use a matte reading surface.

## 2. Evidence categories

This audit separates four evidence classes:

1. **User requirement:** directly present in the saved user-authored UI specification, project charter, later instructions or approved reference images.
2. **Repository fact:** present in checked-in Kotlin DTOs/API/Repository/ViewModels, Android security code or FastAPI backend routes/models.
3. **Official platform guidance:** documented by Android, Apple, Microsoft, GNOME, KDE, System76 or W3C.
4. **FolioVault implementation choice:** a concrete design/engineering decision made where the source did not define exact values. These choices still require review and runtime acceptance.

The source file `Pasted text(2).txt` is incomplete. It ends at a context-window truncation point. Its visible requirements are authoritative, but missing details—especially some later Lamp behavior, placement and persistence rules—must not be invented or described as explicit user instructions.

## 3. Current capability map

### Owner — verified in current source

- Passphrase-only Owner sign-in and session restoration.
- Owner overview using actual document records and the live health endpoint.
- PDF upload with original filename, title, recipient label and shared note; the backend retains responsibility for protected document preparation.
- Document listing, detail, enable/disable, one-time activation-code generation and expiry handling.
- Bound-device metadata and device revocation.
- Credential rotation, local sign-out and revoke-all-sessions.
- Owner chat inbox, conversation timeline, request creation/decision and message sending.
- Local Owner portrait picker/crop/compression/size-cap/delete using `LocalOwnerAvatarStore`; it is not a cloud profile and does not alter Owner authorization identity.

### Recipient — verified in current source

- Local bootstrap and retryable local-storage failure.
- First-time activation using a server URL and one-time activation code.
- Multiple device-bound document grants stored locally.
- Grant library and document details from current metadata.
- Manual token renewal and local unlink, with an explicit note that unlinking does not revoke the server-side grant.
- Server metadata refresh and server-rendered protected-page retrieval.
- Per-page loading, error, retry, continuous reading, privacy veil and close flow.
- Recipient chat request, timeline, accept/reject and message sending using device proof-of-possession calls.

### Chat capability correction

An earlier execution-plan note incorrectly classified chat as unsupported. Current repository evidence proves otherwise:

- `ApiModels.kt` includes conversation, message, request, presence, inbox and timeline DTOs.
- `FolioVaultApi.kt` exposes Owner and Recipient chat endpoints.
- `VaultRepository.kt` maps Owner grant requests and Recipient device-signed requests/timelines/messages.
- `OwnerViewModel.kt` and `RecipientViewModel.kt` expose the relevant chat state/actions.
- `backend/app/chat_routes.py` and `backend/app/chat_models.py` implement request, timeline, message, presence and moderation-related records.

The UI must display only records/fields returned by those APIs. It must not fabricate contacts, messages, unread counts, online state or moderation outcomes. The Owner chat start action passes the bound device/grant identifier (`DeviceSummaryDto.deviceId`) to the grant-scoped route.

### Not verified as server capabilities

- Remote folder create/rename/move/delete.
- Remote Owner profile-image synchronization.
- Favourites, trash, shared-document discovery, cross-user document marketplace or storage quotas.

Do not render those as operational until a complete API contract is verified and approved. A local profile preference remains local-only.

## 4. Current source architecture

| Layer | Current source | Responsibility |
|---|---|---|
| Android entry | `MainActivity.kt` | Repository construction, ViewModel collection, `FLAG_SECURE`, lifecycle/window-focus privacy hooks |
| Theme/material | `ui/v2/FolioVaultTheme.kt` | Light palette, editorial display typography roles, G0 atmosphere, G1 and G3 surfaces |
| Presentation root | `ui/v2/FolioVaultAppRoot.kt` | Vault entry/reveal, Owner/Recipient route shells, libraries/details, upload, chat, reader and Lamp |
| Fold handling | `ui/v2/FolioFoldInfo.kt` | AndroidX WindowManager separating-fold observation |
| Local profile | `ui/v2/OwnerProfileV2.kt` | Owner portrait selection, crop, compression cap and delete flow |
| State/actions | `ui/viewmodel/OwnerViewModel.kt`, `RecipientViewModel.kt` | Actual screen state and calls into repository |
| Data/security | `data/`, `security/` | DTOs, API, device key, proof-of-possession, binding and token management |
| Server | `backend/app/` | Owner/Recipient operations, chat, authorization, protected PDF rendering and storage |

Do not rewrite the security/repository/backend layers simply to simplify visual composition. Any future contract change needs a separate technical rationale and approval.

## 5. Authorization and security invariants

- `FLAG_SECURE` is applied for the protected reader, sensitive activation-code entry, Owner activation-code display and sensitive Owner credential entry. This policy is not a user-toggleable setting.
- Activity pause/stop and window-focus loss call the Recipient ViewModel privacy-veil path; resume calls the corresponding restore path.
- Protected pages are rendered by the server as page bitmaps. The Recipient never receives the original PDF bytes or document key through the reader UI. No disk page cache/export/unprotected share is introduced.
- The reader's page bitmap cache is memory-only and bounded to three pages. Requests are associated with the active document/device/page; results arriving after reader close, privacy veil or binding change are discarded.
- Recipient device proof remains Keystore-backed EC P-256. StrongBox is an optional hardware tier; fallback security level must remain accurately represented.
- Local device-binding metadata remains encrypted; Recipient access tokens and Owner session tokens remain memory-only.
- Owner upload byte ownership/finally logic clears the uploaded byte buffer. The upload form does not retain the original PDF byte array for retries; after an error, the source PDF must be selected again while title/recipient/note metadata remain available.
- Local unlink is not represented as server revocation. The Owner must use the revoke-device operation to revoke server-side authorization.
- Owner authorization reveal is gated by authenticated state plus completed document-list hydration with no document-load error. A restored local token alone is insufficient.
- Recipient authorization reveal is tied to a successful first activation and is consumed after the reveal. A locally restored binding alone does not assert a fresh server authorization.

## 6. Visual direction and natural atmosphere

### Two distinct identities

**Outer environment — Milky Opalescent Vault:** creamy translucent pearl/opal, frosted acrylic, soft diffusion and restrained rose/lavender/cyan iridescence.  
**Inner technology — Blue System Core:** transparent blue crystalline geometry, layered faces and illuminated circuit paths.

Do not turn the whole app into a blue circuit-board aesthetic and do not make the central core a pink decorative object.

### G0–G4 material roles

- **G0:** atmospheric layer behind the UI; static authentic nature photo or pearl/opal fallback.
- **G1:** bounded signature glass for selected high-level controls and authentication surfaces.
- **G2:** transient acrylic for menus/popovers.
- **G3:** stable, mostly opaque surfaces for lists, metadata, forms, chat and security content.
- **G4:** matte reading canvas for the PDF page images.

Compose `Modifier.blur` is not backdrop blur of whatever is behind a card. Do not describe a translucent tint as true live backdrop blur.

### Current photo implementation

`FolioVaultAppRoot.kt` uses static Unsplash CDN URLs via Coil:

- Banff lake welcome: `https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82` (welcome image alpha 0.54, with a pearl/cream veil).
- Misty forest workspace/reveal: `https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82` (image alpha 0.20, with a stronger pearl/cream veil).
- The photo layer is omitted while the protected PDF reader is open.
- The native pearl/cream G0 gradient remains underneath as the non-photo fallback.
- Requests use only static public image URLs; no FolioVault document IDs, tokens, device IDs, recipient labels or Owner profile data are added. CDN requests still reveal normal connection metadata such as IP address and request headers.

This is CDN-backed, not an offline-first bundled photo pack. The reference ZIP's photos are not automatically production-licensed; use only individually verified assets and preserve creator/source/license/checksum records.

## 7. Vault portal and authorization reveal

The current portal is an actual SceneView/Filament PBR scene in `app/src/main/java/com/example/ui/v2/FolioVault3DPortalV2.kt`, not the earlier Compose Canvas projection.

The procedural geometry includes an opalescent pearl enclosure and plinth, inner rails, a translucent door attached to a left hinge pivot, radial lock rings/pins, hinge barrels, a layered blue crystalline core, circuit traces and cool/warm point lights. Welcome allows camera orbit; the verified authorization reveal disables orbit and drives the physical door pivot through a single progress value. No remote GLB model is downloaded for the first render.

The reveal remains state-gated: Owner requires authenticated state and successful document hydration; Recipient requires a successful first activation and consumes the reveal cue. The 3D scene is presentation only and never grants access. Reduced-motion/system animator-disabled behavior still snaps directly to the final state.

The reader's Lamp remains a separate lightweight Canvas rendering; removing the old vault Canvas did not remove the Lamp field.

## 8. Adaptive layout and foldables

Current implementation choices:

- Compact navigation below 600dp: bottom bar.
- Medium navigation from 600dp: compact rail.
- Expanded navigation from 840dp: full sidebar.
- List/detail and inbox/thread panes have a width threshold and require at least 520dp available height; this avoids compressing split panes on short windows.
- `FolioFoldInfo.kt` uses AndroidX WindowManager to observe separating fold features. Vertical/horizontal hinges are represented as layout gutters in relevant shells/split panes/reader.
- Preserve selection when resizing/unfolding; verify actual posture, occlusion, font scaling, and focus on device/emulator after the full UI phase.

These numeric thresholds and pane widths are implementation choices informed by app-window guidance; they are not user-specified exact dimensions.

## 9. Protected reader and integrated Lamp

Current reader surface:

- Continuous lazy list of server-rendered pages.
- Previous/Next page controls; lazy request/retry state.
- Explicit zoom out/in/reset controls; pinch zoom up to 3.5× and bounded panning.
- Page width capped at 820dp on larger windows.
- Matte G4 page surface; nature photo is not drawn over the reader.
- Close transition retracts the Lamp before closing the protected reader.
- Privacy veil removes page bitmaps while the app loses foreground/focus; `FLAG_SECURE` remains in force.

Current Lamp implementation choice:

- One `Animatable` progress drives cable extension, shade/body location, connector, bulb and low-opacity page illumination.
- Toggle labels describe Lower/Retract rather than only Bulb On/Off.
- Spring motion respects system animator-disable state; disabled animation snaps to the endpoint.
- Page illumination opacity is restrained to preserve text contrast.

**Unresolved from the user source:** the provided master TXT is truncated before the exact Lamp placement, interaction details, travel/timing, persistence and limits. Current dimensions, spring parameters and placement are implementation choices pending full reference/spec review; do not represent them as exact user requirements.

## 10. Accessibility and interaction review gates

Before UI completion, source/design review must still verify:

- 48×48dp minimum touch targets where practical; minimum-height constraints and no tight action clusters.
- TalkBack names/roles/state descriptions and logical focus order.
- WCAG 2.2 AA contrast after applying the actual photo/veil/surface composition.
- Large font scaling and short-window layouts without clipping.
- Reader controls usable without relying only on pinch/drag.
- System reduced-motion behavior for both vault door and Lamp.
- Keyboard/pointer reachability on expanded windows.

These are source/design criteria only until the permitted verification phase. No TalkBack or runtime contrast acceptance has been completed.

## 11. Official platform and standards references

- Apple HIG — Materials: https://developer.apple.com/design/human-interface-guidelines/materials
- Apple Liquid Glass overview: https://developer.apple.com/documentation/TechnologyOverviews/liquid-glass
- Apple HIG — Motion: https://developer.apple.com/design/human-interface-guidelines/motion
- Microsoft Fluent 2 — Material: https://fluent2.microsoft.design/material
- Microsoft Fluent 2 — Accessibility: https://fluent2.microsoft.design/accessibility
- KDE HIG: https://develop.kde.org/hig/
- GNOME HIG: https://developer.gnome.org/hig/
- System76 COSMIC: https://system76.com/cosmic
- Android adaptive apps: https://developer.android.com/develop/adaptive-apps/
- Android window size classes: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
- AndroidX WindowManager releases: https://developer.android.com/jetpack/androidx/releases/window
- Compose animation quick guide: https://developer.android.com/develop/ui/compose/animation/quick-guide
- Compose accessibility semantics: https://developer.android.com/develop/ui/compose/accessibility/semantics
- Android ValueAnimator reference (system animator state): https://developer.android.com/reference/android/animation/ValueAnimator
- W3C WCAG 2.2: https://www.w3.org/TR/WCAG22/
- Unsplash license: https://unsplash.com/license

## 12. Recent source commits recorded during resumed work

- `fcb19517c2d9050a8090f9bafc55f3af4fd8c32b` — system animation handling and synchronized Lamp layers.
- `948feb6f40a9527c5ebaf457a38989f064a8ed1e` — explicit reader page/zoom controls.
- `ff9069e199bed5734d5eecffc7534fdef2d7b0e3` — minimum-height navigation rail item target.
- `b6a87d710012db9956426ee814d0222f303e5482` — Owner authorization reveal requires successful document hydration.
- `cd4596ff2f50bd332eb14d2c7f1ffab6cf06b67e` — Recipient chat selection/retry state.
- `ecac2f466bcb97a12f5c183157256f9938f1677b` — execution plan corrected for chat and current reader controls.
- `2ebce9db9effd61c6fa7beb0042011a700ddc2e0` — natural-photo manifest aligned with ui.v2.
- `b0122190fa6943e202a5742963d1d2fb00d578df` — this specification updated with current entry-point/capability facts.

## 13. Current completion boundary

The UI redesign is still in progress. GitHub source read-back confirms these commits, but no Gradle sync, dependency resolution, compilation, build, test, lint, CI, emulator render, TalkBack, APK, deployment or physical-device acceptance has been performed. Continue implementing and auditing the remaining Owner/Recipient UI and source requirements. Only after all UI surfaces and states are complete may the project enter the user-approved section-wise verification phase, fixes, full CI and final APK/physical acceptance.

## 14. SceneView 4.79 / Android toolchain update — 2026-12-05

## 15. Vault motion sequence and master-spec trace — 2026-12-05

The supplied master TXT specifies: camera movement from a distance toward the vault; authentication; mechanical unlocking; door opening. Current source code implements that order:

- Welcome starts at camera Z=9.0, then moves toward Z=5.7 over 2.6 seconds. Orbit becomes available only after the move completes.
- Reveal begins only after the Owner server-backed auth + successful document hydration gate, or the Recipient first successful activation cue.
- Lock rings rotate in opposite directions; eight radial pins retract. The door remains closed through the mechanical-unlock stage and a short hold.
- The door then rotates around its hinge pivot; lock and fasteners are children of the door assembly.
- With system animations disabled, approach/reveal snap to their endpoints.

The source does not set exact seconds, camera distance, ring rotation or hinge angle. These values are current engineering decisions, not source-prescribed constants. The scene itself never grants access.


The current committed rendering and toolchain state is:

| Item | Value |
|---|---|
| 3D renderer | SceneView 4.79.0 / Google Filament |
| Android Gradle Plugin | 9.5.2 |
| Gradle wrapper | 9.9.2 |
| Kotlin / Compose compiler plugin | 2.4.21 |
| Compose BOM | 2026.09.00 |
| compileSdk | 37 |
| Java source/target | 21 |
| Kotlin JVM target | 21 |
| Native library alignment | 16 KB |
| minSdk / targetSdk | 24 / 36 (unchanged) |

These values match the SceneView 4.79.0 release tag's version catalog, wrapper and Android module configuration. The earlier SceneView 4.18.0/JVM17 attempt was superseded after the exact 4.18.0 tag's Android module build file was found to specify JVM21.

The new scene is created from procedural nodes, not a downloaded model. The portal uses SceneView's TextureSurface with alpha blending, PBR material instances, camera manipulator on welcome, and a locked camera during reveal. The exact v4.79.0 LightNode/CubeNode/SphereNode/CylinderNode/TorusNode/LineNode/Node and rememberCameraNode/rememberCameraManipulator signatures were read back; point-light colors use the Float4 RGBA form. All PBR/unlit MaterialInstance handles are destroyed through MaterialLoader.destroyMaterialInstance in Compose DisposableEffect cleanup. SceneView's native node lifecycle detaches and destroys nodes on composition removal. These are source-level API checks only.

**Verification boundary remains unchanged:** no Gradle sync, dependency resolution, compile, runtime render, frame-time/GPU profiling, lint, test, CI, APK, emulator screenshot, TalkBack or physical-device acceptance has been performed. GitHub source read-back does not prove compatibility or runtime correctness.

## 15. 3D rendering research evidence

- SceneView 4.79.x release highlights (v4.79.0, 2026-12-02): https://sceneview.github.io/docs/changelog/4.79/
- Exact SceneView 4.79.0 version catalog: https://github.com/sceneview/sceneview/blob/v4.79.0/gradle/libs.versions.toml
- Exact SceneView 4.79.0 Gradle wrapper: https://github.com/sceneview/sceneview/blob/v4.79.0/gradle/wrapper/gradle-wrapper.properties
- Exact SceneView 4.79.0 Android module requirements and 16 KB alignment: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/build.gradle
- SceneScope nodes and LightNode signatures: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/SceneScope.kt
- SceneView surface/alpha, environment, light and camera parameters: https://github.com/sceneview/sceneview/blob/v4.79.0/sceneview/src/main/java/io/github/sceneview/SceneView.kt
- Android AGP 9.5 compatibility: https://developer.android.com/build/releases/agp-9-5-0-release-notes
- Additional implementation rationale and security boundary: `docs/ui-research/FOLIOVAULT_3D_VAULT_AND_TOOLCHAIN_RESEARCH_2026-12-05.md`.


## 16. Recipient device profile implementation — 2026-12-05

The new Recipient workspace includes a fourth navigation destination, **Profile**, implemented as a device-centric security profile named **This device**. No Recipient user account/profile API exists in the inspected contract, so the screen does not invent a name, email, avatar identity or cloud profile.

### Actual fields and actions used

- Per-grant document title and recipient label from `PersistedDeviceBinding`.
- Key-security level via `KeySecurityLevel.fromApi(...).displayLabel` and the stored public key fingerprint.
- Local access-token cache presence and known expiry from `BoundGrantState.activeTokenDeviceIds` and `tokenExpiresAtEpochSec`; no token string is rendered.
- Per-grant access issue from the existing `accessIssues` state.
- Manual renewal via `RecipientViewModel.renewTokenManually(binding)`.
- Local grant removal via `RecipientViewModel.unlinkDevice(binding)`, protected by confirmation and clearly distinguished from Owner-side server revocation.

The security explanation follows the actual storage implementation: non-token binding metadata is encrypted with Android Keystore AES-256-GCM; Recipient access tokens are RAM-only; protected page images are server-rendered and held in the in-memory reader path; server authorization remains authoritative.

### Source read-back

- Commit: `a4038d3db302c8687c4b5c3517834ec204b2d8e2`
- File: `app/src/main/java/com/example/ui/v2/FolioVaultAppRoot.kt`
- Read-back confirmed: RecipientArea enum member, Recipient workspace route, navigation icon mapping and one `RecipientProfileV2` declaration.
- Execution plan was updated in commit `f319392e78b7b912c231172d869039963d19c2d1` to reflect the new screen and current 3D-rendered vault rather than the superseded Canvas description.

**Verification boundary unchanged:** no Gradle sync, dependency resolution, compilation, lint, unit/UI/Android test, CI, emulator render, screenshot, TalkBack run, APK, deployment or physical-device acceptance was performed. This remains source-only work and the overall UI redesign is not declared complete.

## 17. Owner avatar and 3D viewport accessibility update — 2026-12-05

- OwnerProfileV2.kt now draws an abstract premium bust/medallion default avatar in the pearl/opal/cobalt palette, with restrained gold crest/collar detail. It is a generic illustration, not a real-person likeness. User-selected portrait, crop positioning, compression, size cap, local private storage and identity separation remain in place.
- FolioVault3DPortalV2.kt now attaches TalkBack semantics to the SceneView viewport: a descriptive name for the opalescent enclosure/blue core, and coarse state text for closed, mechanical unlock, door opening and open. It does not announce every animation frame.
- Active-source read-back confirmed Recipient Profile routing, 3D semantic strings, Owner default-avatar implementation, MainActivity to ui.v2 wiring, FLAG_SECURE and the lifecycle/window-focus privacy-veil hooks. No TODO/FIXME/NotImplemented marker was found in the active UI source files inspected in this pass.
- Read-back also confirmed the production Activity does not import the superseded FolioVaultRedesignedShell or ProtectedContinuousReaderScreen symbols.

Recent commits:
- 13083b572d0b32566ac9b88c8ed86f8a0a955a47 — 3D vault TalkBack description and coarse state semantics.
- ed9f9a6db24ca8b63ef4ccc05a0cdcda2b57c2b7 — abstract premium Owner default portrait.
- a8aff0de9302e3298e54a477731113c5d535d188 — remove unused Reader Lamp page parameter.

**Verification boundary remains unchanged:** no Gradle sync, dependency resolution, compilation, lint, tests, CI, emulator/device rendering, TalkBack session, APK or deployment has been run. The full UI redesign remains in progress.
## 18. Navigation and shared-surface accessibility update — 2026-12-05

- Workspace header uses a softly bordered/translucent pearl surface that sits between G0 atmosphere and G3 content. Lists, forms and PDF pages remain stable matte/tinted content surfaces.
- Compact bottom navigation is now fully visible without horizontal scrolling: each tab occupies an equal share of width; touch height is at least 52dp; labels shorten to Home/Docs/Chat where needed.
- Sidebar and bottom tabs use selectable semantics with Role.Tab and selected state. Decorative bottom icons no longer repeat the visible text label in their content description.
- Default Owner avatar has a TalkBack content description; selected user portrait continues to have an image description.
- Source read-back confirms the navigation/header changes in FolioVaultAppRoot.kt and the avatar semantics in OwnerProfileV2.kt. Runtime interaction, TalkBack, large text and actual device contrast are still pending.
## 19. Owner chat/document source correction — 2026-12-05

- OwnerChatThreadPaneV2 previously contained an invalid retry reference to `target` and a Recipient-only ViewModel method. It now retries with `openChatConversation(timeline.conversationId)`, which is the method actually exposed by OwnerViewModel.
- Owner inbox has distinct initial loading, no-conversation, error and retry states; conversation retry uses the currently selected conversation ID, while inbox retry refreshes the inbox.
- Initial Owner inbox fetch waits until any existing chat operation becomes idle before issuing the first request.
- Tapping a recent document on Overview now opens that specific document's detail. Cached document/device data displays an explicit warning after refresh failure, including when it is used for the Owner chat start-request choices.
- Health server time, Recipient/Owner presence last-active timestamps and token expiry labels use the shared device-locale formatter.
- GitHub read-back confirmed the updated root source. No build, lint, CI, test, emulator or device run was performed.
## 20. Chat display metadata — 2026-12-05

- Conversation title uses actual `ChatConversationItemDto.documentTitle` and `recipientLabel`; UUID is no longer the primary title.
- Conversation list includes localized `updated_at`; each bubble includes localized `created_at`.
- Read receipt is displayed only for the current user's own message when it is approved and `read_at` is present. Backend source confirms rejected chat-request opening messages can receive a `read_at` during decline processing; those are not surfaced as “Read”.
- UI continues to use existing API fields only. No additional chat endpoint, unread logic or fake presence value was introduced.
## 21. Owner portrait EXIF orientation — 2026-12-05

- `decodeProfileImage` now reads orientation using platform `android.media.ExifInterface` (InputStream constructor is available from API24; app minSdk is 24) before opening a second stream for bounded decode.
- All eight EXIF orientation variants are handled, including mirrors and transpose/transverse, before the editable crop preview is shown. Decode sampling still constrains the maximum dimension to 1600px.
- When a transformed bitmap is created the original decoded bitmap is recycled. The resulting crop continues through the local `LocalOwnerAvatarStore` compression and configurable private-file size cap.
- Commit `cfd0814c6e3cfc3db171fe278eb312700a6b4e98`; GitHub read-back SHA `6f1278692e4160645948620c7975300cf7808385`.
- Android platform API reference: https://developer.android.com/reference/android/media/ExifInterface (InputStream constructor from API24; orientation constants).
- Source-only change; no device image-picker/provider validation, compile or UI test has run.
## 22. Recipient selection, upload modal and credential cleanup — 2026-12-05

- Corrected RecipientGrantListPaneV2 to compare selected grant ID against its `selected` parameter instead of a non-existent `target` variable. Read-back after commit `6732a5cd75e3824402e3b72066910fa0eece98d9` confirmed the invalid reference is absent.
- Owner upload dialog dismiss requests now honor `busy`, so back/outside dismissal cannot close the form while the PDF is being uploaded. Cancel button was already disabled while busy.
- OwnerSecurityV2 now clears transient `current`, `next` and `confirm` Compose strings in its exact screen-level `DisposableEffect.onDispose`, then resets the OwnerViewModel sensitive-input flag. Read-back commit: `3343b895cb051ffd513916eef4c1298f6f35860f0`.
- OwnerViewModel stores the active upload buffer only as a private identity reference, zeroes it in `finally`, and also zeroes a new buffer passed while another operation is busy.
- Static typed-call audit: 0 mismatched Owner/Recipient ViewModel calls across the root's typed composables. This is not a build or compiler check.
- No build/test/CI/emulator/device QA was run.
## 23. Sensitive data and upload cancellation cleanup — 2026-12-05

- OwnerSecurityV2 onDispose now empties its transient `current`, `next` and `confirm` passphrase Compose states, then calls `setSensitiveCredentialInputPresent(false)`.
- OwnerViewModel.uploadPdf has one `CancellationException` catch that rethrows; `finally` still calls `pdfBytes.fill(0)` and clears `activeUploadBuffer` only if the identity matches. If an upload is submitted while another operation is busy, the incoming distinct buffer is zeroed immediately.
- RecipientGrantListPaneV2 selected-tab state now uses `selected?.deviceId`; the invalid `target` identifier is absent from that function.
- OwnerUploadDialogV2 dismisses only when `busy == false`; document access and device revoke confirmations already had the same guard.
- Read-back SHAs: Root `d515acd89620b66b20a49dcf908069d3e81e9342`; OwnerViewModel `062ffae65c8c2f557bf675196c37f9296a8052cd`.
- No compile, build, lint, test, CI, emulator or device validation was run.
## 24. Owner cached-record refresh state — 2026-12-05

- Added progress panels for cached-record refresh in Overview, Documents list/detail, Bound Devices and chat's device-choice section.
- Initial loading still uses the empty-cache loading panel. Cached refresh uses a distinct “Refreshing…” message and leaves old records visible. Failed refresh displays the stale-record warning.
- Commit `a6b8caddefa8b0539787fee4e8750765c7ecb6fd`; GitHub read-back confirmed all five refresh strings in the active Root file.
## 25. G0 water-droplet glass detail — 2026-12-05

- Added five subtle lens-like droplets to the G0 atmospheric Canvas in `FolioVaultTheme.kt`; each uses a low-alpha radial body, thin rim, compact specular highlight and subtle refraction arc.
- The droplets are edge-positioned and remain underneath the actual UI hierarchy. Stable G3 content panels and the matte Reader canvas cover the G0 layer rather than allowing droplet texture to impair information legibility.
- Commit `b85d84081484f8c692c34e9a1a469903f68b3af7`; read-back SHA `644130ddf1ba6788b9207530c6e216dbeb3d8557`.
- The visual effect has not been rendered on an emulator/device, so density/contrast/placement acceptance remains pending.
## 26. Service health refresh state — 2026-12-05

- Owner Overview distinguishes first health request, refresh while cached health exists, and refresh failure with retained last-successful data.
- ViewModel source confirms failures set `healthError` and `isHealthBusy=false` without clearing `serviceHealth`; the new UI explicitly marks the displayed response as last successful.
- Commit `6752026f3fa7011ad269653464cb6b66b0efa280`; Root read-back SHA `75d21ba8b73077fb1dad84cae3466171c1fdb6d9`.
## 28. Droplet layer z-order correction — 2026-12-05

- Refactored the droplet Canvas into `FolioVaultAtmosphereDetails` and placed it after the Banff/forest photo and pearl veil, immediately before the main UI content box.
- It is rendered only when `recipientState.viewer.isOpen == false`; protected PDF pages do not receive any droplet overlay.
- Commits: theme `9bb2a171e2767e62664b7b2b70b0ea74feb207ec`; root `658fd6c7342fae8238e50338d3c09c879518a541`.
- Read-back SHAs: theme `cc1960da13a1e04029585c0040daa3f54eb076d4`; root `c07dea7d32838a9daa006c88933c3e7192da48d4`. No device visual QA has been run.
## 29. 3D vault camera and TalkBack stage alignment — 2026-12-05

- Welcome camera approaches from z=9 to the 5.7 orbit home point over 2.6 seconds; orbit becomes available at cameraApproach >= 0.995. Reduced-motion setting snaps the approach to its final position.
- Authorization reveal keyframes move through mechanical lock rotation/pin withdrawal, hold at progress 0.46, then begin the door swing after 0.48. Reveal orbit remains disabled.
- TalkBack stage boundary was aligned to the actual swing onset: `progress < 0.48` reports mechanical unlocking; 0.48 and above reports door opening unless the open endpoint is reached.
- Commit `932f7dc69ba221226ee3e0dbdee7f3ccfa1c116c`; read-back SHA `0d60a1f69c9c371aeaa5b8521420128344c60971`. No render or motion test has run.
## 30. Recipient Library search/selection state — 2026-12-05

- Search now derives `selectedInFilter` from the current filtered grants; a previously selected grant outside the search result no longer remains open in the detail pane.
- Parent selection is synchronized to the resolved current result. The split-pane list, selected-tab semantics, details pane and selected Read/Renew/Unlink actions use that same binding.
- If the filter yields zero grants while the full local grant list is non-empty, the list shows “No matching grants” and detail content is cleared.
- Commit `6ae169d7dfba23a4c027a69c8d947de7c65b980f`; Root read-back SHA `3b6a90f9ba11dc52d9ed20a89ad19e0d47ad71f1`.
## 31. Owner portrait busy-operation guard — 2026-12-05

- Added a non-dismissible `Saving portrait` AlertDialog while the Owner profile performs picker decoding, private-store size-limit re-encoding or local deletion. This blocks parent header/back interactions that could otherwise dispose the screen while a bitmap is in use.
- The square crop dialog is already modal and remains visible while crop/save is busy; the new guard appears only when busy and crop/delete confirmation are not active.
- Commit `39a0b6d5cc6d2edd398fa15cf7b9461c08310844`; read-back SHA `53cf9d07a7c8784365e6edc5c78e0fb62dadbe3b`.
## 32. Navigation tab-group semantics — 2026-12-05

- Added `selectableGroup()` to both the adaptive sidebar and compact bottom-navigation parent containers. Child items retain `Role.Tab`, selected state and visible text labels.
- Commit `40efab923495d50404538f7d0078c413b60d6bc7`; Root read-back SHA `986464f3062d0cc9d8587b5faee2342531f8024c`.
## 33. Vault cyan band and rose-metal hardware — 2026-12-05

- `FolioVault3DPortalV2.kt` adds a restrained translucent cyan horizontal band and larger faint halo across the blue crystalline core and inner frame. The band remains behind the translucent hinged door.
- PBR lock rings, eight retracting pins, hinge barrels and frame fasteners now use a soft rose-metal color (`#D4A8B9`) with high metallic response. It replaces the previous gold hardware, aligning more closely with the approved blue-core reference board.
- Commit `d33202899f3c9e53c0f690b598a5c4bf5ceedc6c`; read-back SHA `b3ae6c1cd35dfdddf89e84a6959b13cc10a01af0`.
- No emulator render or physical-device visual acceptance was run; actual band visibility through the translucent door remains a later visual-review item.
## 34. Reader interaction lock during close/privacy — 2026-12-05

- Added `interactionEnabled = !closeRequested && !viewer.isPrivacyVeilActive` to each protected page.
- Lazy page requests, pinch/bounded-pan input and page retry now respect that flag. Reset zoom also disables during privacy veil, matching zoom in/out.
- The Lamp remains governed by one progress value and calls `onClosed()` only after retraction reaches its endpoint.
- Commit `ec9b1887e10b731613c8bb9ab412a64858a8cf5d`; Root read-back SHA `51f863c705da3ec1ba70ad2a6ecb229ee5a0e8f4`.
## 35. Recipient unavailable-grant removal safety — 2026-12-05

- `RecipientUnavailableGrantV2` previously called `unlinkDevice` immediately. It now opens an explicit confirmation AlertDialog before local removal.
- Dismiss/confirm/cancel respect `busy`; message explicitly states the operation removes the encrypted local binding and RAM token only, with no change to Owner-side server authorization.
- Commit `06838b676560587235e3ebbabb49192eff03d1c1`; Root read-back SHA `622ac75a70f9891d8fa5b4a43b055765410db070`.
## 36. Recipient activation and token persistence error handling — 2026-12-05

- `VaultRepository.activateDevice` now catches server-URL preference write failure before making the activation request. After a successful server activation, any local encrypted-binding load/save failure clears the newly issued RAM-only token and returns `LOCAL_BINDING_SAVE_FAILED`.
- This failure message explicitly warns that the one-time code may already have been consumed and instructs the Owner to issue a new code after local storage is available.
- `renewAccessToken` now clears a just-issued RAM token if the updated encrypted binding cannot be saved; `refreshDocumentMeta` returns `LOCAL_METADATA_SAVE_FAILED` on local metadata persistence failure.
- `RecipientViewModel.activateDevice`, `renewTokenManually` and `openProtectedDocument` all release `isBusy` on ordinary exceptions and rethrow `CancellationException`.
- The revoked/disabled handler updates the immutable grant snapshot immediately after clearing a RAM token, before trying to reload DataStore. This prevents the UI continuing to display a stale active-token badge if local reads fail.
- Commit Repository `92c762b5162f936a11b77092de38ea8538f0f702`; read-back SHA `740b6d1651a1cfad03869bae48eb028d32d5135f`. Commit RecipientViewModel `59b3bf69846bbe11e64f626cd748dbbec8fa704b`; read-back SHA `327de3dcaaf668242d834fdf24b65815e25e13d7`.
- No runtime or build verification was run.
## 37. Chat coroutine exceptions and mutation partial success — 2026-12-05

- Added cancellation rethrow and ordinary exception handling to Owner `refreshChatInbox`, `openChatConversation`, `createChatRequest`, `decideChatRequest`, `sendChatMessage`; Recipient `loadChatTimeline`, `startChatRequest`, `decideChatRequest`, `sendChatMessage`.
- All these catch paths release `isChatBusy` and show a useful error instead of leaving the UI in a permanent spinner state.
- Owner and Recipient create-request/decision operations set `serverMutationSucceeded` immediately after the server success response. If the follow-up timeline/inbox request throws, the UI states that the mutation completed and only refresh failed, preventing misleading “request failed” feedback that could encourage duplicate requests.
- Owner ViewModel commit `330bc542752b26a280591626eb78bf13a79b45f8`; Recipient ViewModel commit `ea40e60e1a090042a72adfad5ddba7946f183ae8`.
- Partial-success refinement commits: Owner `2189ad188c2c8b9927da621cba2073e86b1ea4e4`; Recipient `5420927a8ca4d3879207ad24c4192bdc7587ce18`.
- GitHub read-back SHAs: Owner `45b75d139a5308c19bb2c0754dd6a65da0b71da3`; Recipient `324228b827a615c948a366c148641e09589faa27`. This is source read-back only; no compile, test or runtime verification was run.
## 38. ViewModel async failure scan — 2026-12-05

- Owner remaining ViewModel launches covered: `refreshDocuments`, `checkServiceHealth`, `generateActivationCode`, `toggleDocumentEnabled`, `revokeDevice`, `rotateCredential`, `revokeAllSessions`, `resetDeviceChatPolicy`; each now catches ordinary exceptions to release the matching busy state and rethrows coroutine cancellation.
- `refreshDocuments` retains the last cached list and exposes `documentsLoadError`; `checkServiceHealth` retains last successful health and exposes `healthError`.
- Existing `signOut` handles remote logout failure by completing local sign-out and displaying a remote-unconfirmed warning.
- Recipient `initialize` catches storage exceptions and enters `BootstrapFailed`; `unlinkDevice` catches local removal errors, resets busy state and explicitly keeps server-side authorization unchanged.
- This was a source scan/read-back. No test, build or device run.
## 39. Owner Security masked-field reset — 2026-12-05

- The credential-version/auth-state LaunchedEffect and screen-disposal DisposableEffect now both clear `current`, `next` and `confirm`, reset `showCurrent`/`showNext` to false, and clear the ViewModel sensitive-input flag.
- Commit `300b2131a3db55987e751d59729ece8b2857ef15`; Root read-back SHA `2551156ec5271525242f514b57f6496052e705e6`.
## 40. Automatic renewal and protected-page error race guard — 2026-12-05

- `VaultRepository.refreshDocumentMeta` now directly returns the result of the automatic `renewAccessToken(binding)` attempt when the token is expired. The actual renewal failure code/message is preserved.
- `RecipientViewModel.requestViewerPage` rethrows `CancellationException`; ordinary repository exceptions are written to the page error only if the same viewer is still open, not veiled, and bound to the exact same server URL, device ID and document ID.
- A `LOCAL_BINDING_SAVE_FAILED` page result clears the token from the global immutable grant snapshot because the Repository has already cleared the RAM token. This happens before the stale-reader check so hidden/closed page state cannot leave a false active-token badge.
- Page loading slot cleanup is applied when the failure belongs to the active reader; late failures from obsolete page requests are ignored.
- Source remains uncompiled/unexecuted. Runtime race and storage fault-injection verification are still pending.