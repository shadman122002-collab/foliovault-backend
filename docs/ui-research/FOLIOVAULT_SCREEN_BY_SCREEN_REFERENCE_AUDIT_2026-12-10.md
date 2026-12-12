# FolioVault — preliminary screen-by-screen source and reference audit | 10 December 2026

## Audit scope and evidence boundary

- Repository: `shadman122007/foliovault-backend`
- Branch: `work/folio-ui-source-completion-20261209`
- Audited source branch: `work/folio-ui-source-completion-20261209`; PR #8 current head at this checkpoint: `0127770413fc7ed6550a61f171c070694ba3229d`
- Sources inspected: 29-image reference implementation matrix, natural-photo asset manifest, replacement Compose root and Reader, Owner/Recipient ViewModels, chat API routes/models/schemas, Android API/Repository contracts, and the active incomplete-task checklist.
- Mother Theme: **Liquid Glass**. The previous Light-Mode-only direction is superseded by the user's 12 December clarification; colour scheme is distinct from material identity.
- This is a preliminary source/reference pass, not the final complete screen-by-screen acceptance audit. It does not establish rendered fidelity, compilation, runtime behavior, accessibility acceptance, network performance, device acceptance or deployment.
- The saved `Pasted text(2).txt` source is visibly truncated at “Context window full”. Requirements absent beyond that marker must not be invented. The explicit Lamp synchronization/descent requirement is separately preserved in the 5 December 3D/toolchain research record; its numeric dimensions and timing remain unspecified by the user.

## Screen-by-screen traceability

| Screen / flow | Canonical reference IDs | Current active source evidence (12 Dec) | Source audit result | Remaining acceptance / gap |
|---|---|---|---|---|
| Welcome / server connection | ZIP 05, 17, 21, 24; separate Light-Mode board | `FolioVaultRoot.kt:130-226, 227-435`; `FolioDigitalVault3D.kt:47-444` | Full-screen vault approach; server HTTPS-origin entry and explicit Connect/health check precede role selection; role routes are mutually exclusive; Welcome photo/atmosphere and server-change path are wired. | Exact vault framing/door timing, offline/DNS/timeout/retry, stale health response, crop/contrast and reduced-motion transitions remain unaccepted. ZIP 21 is the alpine identity-card image, not the separate board's auth ID. |
| Owner sign-in | ZIP 20, 23; separate Light-Mode board IDs 16/21 | `FolioVaultRoot.kt:130-225, 821-963`; `OwnerViewModel.kt` | Shared forest authentication photo path; bounded Light Mode form; passphrase entry, IME Done, busy/error/status, Owner session restoration and dedicated authenticated reveal. | Rendered crop/contrast and keyboard/TalkBack acceptance pending; server-verified bot challenge and privileged MFA/step-up remain security gates. |
| Recipient activation / add document | ZIP 20, 23; separate Light-Mode board IDs 16/21 | `FolioVaultRoot.kt:1913-2132`; `RecipientViewModel.kt` | Same forest-auth direction; one-time activation code; keyboard Done; busy/error state; local add-grant state; authorization reveal; back/cancel handling. | Invalid/expired/reused code, duplicate activation, offline retry and server challenge/MFA require later integration/security verification. Server origin is selected at Welcome, not independently fabricated by this screen. |
| Owner authorization reveal | ZIP 01–11, especially 01, 04, 05, 07, 10 | `FolioVaultRoot.kt:821-936`; `FolioDigitalVault3D.kt:47-490` | Full-screen vault/core reveal after Owner authentication and document hydration; Milky Opal shell and Blue System Core remain separate; no floating credential popup. | 3D scene materials, motion timing, performance and rendered fidelity not verified. |
| Recipient authorization reveal | ZIP 01–11; ZIP 20/23 auth reference | `FolioVaultRoot.kt:1913-1998, 2103-2132`; `FolioDigitalVault3D.kt:445-490` | Recipient/document identity and activation context precede full-screen authorized reveal; add-document flow remains separate from the bound-grant library. | Code/privacy reveal, process interruption and real 3D animation remain unverified. |
| Owner Overview | ZIP 12, 13 | `FolioVaultRoot.kt:964-1043`; OwnerViewModel / storage-inventory API | API-derived document, eligible-device-grant, folder and pending-renewal metrics; recent documents; managed encrypted-storage object/byte inventory and refresh/error state. | Inventory endpoint/storage-provider permission and large-bucket latency remain unexecuted; figures must not be called provider billing or plaintext PDF size. |
| Owner Folder inventory | ZIP 12, 13, 14, 28 | `FolioVaultRoot.kt:1044-1134`; `ApiModels.kt:113-133`; Owner folder-list API | **Added 12 Dec:** every returned folder and nested PDF row is shown with server count/update time, title, Recipient, enabled/disabled state and the API's **non-revoked device-record count**. Device labels are separately filtered by document-enabled, not revoked, not document-banned and not global-device-banned status. | Overview refresh reads both documents and folders; source error/empty/loading states exist. Long lists/names, device-label wrapping, 2× font, stale folder/document consistency and rendered acceptance remain open. |
| Owner upload | ZIP 14, 27; separate product upload requirements | `FolioVaultRoot.kt:1145-1375` (upload area inside OwnerLibrary); OwnerViewModel | Sequential per-PDF uploads with Recipient label/folder selection, byte-weighted progress, per-file outcome, stop/retry handling and preservation of earlier successes. | No atomic multi-file server batch; process death, offline recovery, token expiry, idempotency and partial server commit need authorized later verification. |
| Owner Documents / folders / document detail | ZIP 14, 27 | `FolioVaultRoot.kt:1145-1593`; folder/document API + OwnerViewModel | API-backed document rows/details, search/filter, folder create/rename/delete/move, activation-code action, device/grant status and permanent-delete confirmation. | Stale/concurrent list/detail, all 404/409/5xx and storage cleanup retry cases not runtime-verified. |
| Owner Activity / 24-hour renewals / notifications | ZIP 22, 28 | `FolioVaultRoot.kt:1594-1733`; OwnerViewModel / renewal API | Pending renewal requests with decision deadline, explicit approve/deny confirmation, in-app notification state and mark-read. | FCM push delivery is not configured; expiry-boundary races and time-zone display need later acceptance. |
| Owner Messages / moderation | ZIP 13, 28 | `FolioVaultRoot.kt:1734-1912`; OwnerViewModel; `chat_routes.py` | Inbox/timeline, conversation request state, accept/reject, send gating, report review/dismiss, message hide, block/unblock and close/reopen are represented in source. | Migration 0011/regression source not executed; phrase filter is not comprehensive moderation; report authorization/privacy and lifecycle races remain open. |
| Owner Profile | ZIP 16 | `OwnerProfileScreen.kt:1-316`, called from `FolioVaultRoot.kt:821-924` | Local-only portrait selection, bounded decode, crop/zoom/position, compressed save, remove/default vector emblem. Portrait cannot change Owner authentication/authorization. | Rendered crop, process recreation, storage-full/decode failure and accessibility need later verification; no cloud profile sync. |
| Owner Devices & Security | ZIP 07; security/control principles | `OwnerSecurityScreen.kt:1-187`, OwnerViewModel/security API | Device list; separate per-document ban/unban vs installation-wide global device ban/unban; revoke; messaging-policy reset; credential rotation; revoke-all sessions and sign-out confirmations. | Privileged step-up/MFA, Android Key Attestation, complete audit/replay/expiry checks remain release/security gates. |
| Recipient Library / grant detail | ZIP 14, 18, 19, 20, 23, 28 | `FolioVaultRoot.kt:2133-2210`; RecipientViewModel | Device-bound grants grouped by folder; title/Recipient/pages; per-grant access issue, open, manual renew, detail, fingerprint/Keystore info and local unlink with explicit server-scope warning. | Do not claim a separate local-search feature from current inspected composable; rendered data density, offline/stale grant and large-list behavior remain unverified. |
| Recipient Activity / Notifications | ZIP 22, 28 | `FolioVaultRoot.kt:1913-1998, 2216-2238`; RecipientViewModel | API-backed in-app notifications, refresh, read action, loading/empty/error states and binding-set stale-response guard. | FCM push delivery is inactive; no background push promise. Notification fan-out and stale result concurrency are static-only. |
| Recipient Messages | ZIP 13, 28 | `FolioVaultRoot.kt:2239-2429`; RecipientViewModel; `chat_routes.py` | Per-grant conversation selection, timeline, request accept/reject, send gating, close/reopen/block/unblock and private report actions. | Source feature and migration are not executed; report privacy, duplicate requests, pagination, keyboard/IME and lifecycle/network failures remain unaccepted. |
| Server PDF preparation | ZIP 14, 25, 26 | `FolioVaultRoot.kt:1913-2132` (`RecipientPreparation` 1999-2026); RecipientViewModel + preparation API | Server-reported percent, prepared/total pages, stage/error, retry and stop-wait. Stop-wait cancels local polling only; it does not claim to cancel server worker. | Throughput, worker saturation, low-memory, reconnect and progress monotonicity need staging measurement later. |
| Protected PDF Reader | ZIP 15, 25, 26, 29 | `FolioProtectedReader.kt:55-426`; Root wrapper `FolioVaultRoot.kt:2211-2215`; RecipientViewModel | Continuous vertical page stream, per-page fetch/loading/error/retry, 1.0×–3.5× zoom slider/buttons, privacy veil, Lamp/bedtime/break controls, matte PDF canvas and fold-posture-aware display placement. No explicit custom pan gesture/offset implementation was found. Lamp progress is shared with page illumination; no image/filter is painted over PDF pixels. | Zoom clipping/positioning and whether the approved spec requires pan remain open. Also unverified: frame pacing, 100-page memory/prefetch, process-death, screenshot lifecycle, hinge and accessibility acceptance. |
| Navigation / adaptive workspace | ZIP 17, 18, 19, 25, 26; cross-OS board | `FolioVaultRoot.kt:477-820`; `FolioWindowPosture.kt:21-69` | Compact bottom navigation; wide-window rail; vertical Book and horizontal Tabletop fold layouts; measured hinge-relative pane geometry; unusable posture fails clearly. | Actual window size classes, landscape/split-screen, hinge edge cases, 2× font scale, focus traversal and 48dp hit-area measurement need rendered/device verification. |
| Shared loading / empty / status / error surfaces | Cross-reference only | `FolioVaultRoot.kt:2427-2463` | Shared Loading, Empty and InlineNotice state components. | Full route × API state matrix and accessibility announcement acceptance remain incomplete. |

## Cross-reference material audit

- **Separate Light-Mode board IDs 16 and 21:** these are the user-approved forest authentication references for Owner sign-in and Recipient activation. They are not ZIP index #16 (profile/share) or ZIP #21 (alpine identity card). For the ZIP, forest login references are #20 and #23.
- **ZIP #09 / `RefImg/fav.jpeg`:** the FAV rainforest photo/gradient composition informs workspace atmosphere; it is a design reference only and is not shipped as a production wallpaper.
- **ZIP #01 and #04:** Milky Opal Vault shell and Blue System Core are distinct materials/geometry; they can appear together but must not be blended into one generic glowing cube.
- **ZIP #15:** PDF reading-mode menu informs Reader control hierarchy only. FolioVault does not add unsupported Night/Parchment modes; the page pixels remain matte and unchanged.
- **ZIP #28:** Owner/Recipient conversation and Activity surfaces borrow the issue/comment card grouping; real server states only.
- **Cross-OS direction:** native Android adaptive behavior and restrained material principles are mapped in the research matrix; rendered platform-specific behavior is not yet accepted.

## Confirmed source gaps (not completed)

1. Chat: report/block/close/reopen and Owner review-queue code exists across Android/backend, with migration 0011 and regression-test source. It has not been executed or deployed. Existing language filtering is a small token/phrase list and must not be represented as comprehensive threat/coercion/suspicious-link moderation.
2. Storage inventory is now present in source: Owner-authenticated managed-prefix object count/bytes, split between source and prepared-page objects; no raw object keys are returned. Backend regression-test source and object-store ListObjectsV2 permissions/pagination remain unexecuted/unverified. This is not provider billing.
3. Notifications: FCM delivery remains inactive until a valid Firebase project/configuration is supplied and safely configured.
4. Deployment: Render staging Dockerfile/root-context mismatch and historical production repository/branch drift remain unresolved. Production health/chat/Recipient PDF 404s are not proven fixed.
5. Database: reconcile the historical SQLite migration 0014 foreign-key alteration blocker against the current branch migration chain before changing migration history or touching production.
6. PDF preparation: measure and improve preparation throughput only after safe staging is available; preserve bounded worker/resource limits and storage cleanup correctness.
7. Security: managed server-verified bot challenge, privileged MFA/step-up, trusted Android Key Attestation and complete audit/concurrency/replay/expiry coverage remain release gates.

## Verification freeze

No Gradle/Kotlin build, lint, unit/Robolectric/UI/instrumentation test, CI, APK assembly, install, staging/production deployment or migration was run during this source audit. Gate 3 remains held for explicit user authorization. PR #8 remains draft/unmerged; `main`, production data, secrets, object storage and encryption keys remain untouched.


## Latest user-directed reference and source correction — 10 December 2026

- The user's latest explicit mapping is authoritative for the **separate Light-Mode reference board**: board IDs 16 and 21 are the forest-auth references for Owner sign-in and Recipient activation. Do not transfer these IDs to `refimg.zip`: ZIP #16 is the profile/share composition and ZIP #21 is the alpine identity card. In `refimg.zip`, the two forest-login references are #20 and #23. Both authentication routes still use the separately approved forest scene at 0.46 alpha with matching bounded Light Mode form surfaces.
- Liquid Glass remains the Mother Theme; do not impose a Light-Mode-only rule from the superseded direction. Retain contrast and accessibility requirements across appearance settings.
- Visual review of the ZIP confirms forest login references at ZIP #20 and #23; the separately numbered Light-Mode board uses its own IDs 16 and 21. The current source routes retain the user-approved forest-auth direction, but rendered crop, contrast and panel fidelity remain unverified.
- The Owner/Recipient chat report and lifecycle source slice now exists: backend migration `0011_chat_management`, report/review and close/reopen/block/unblock routes, Android API/repository/ViewModel wiring, Owner review queue, Recipient report controls, and a backend regression test source. No test was run and no database migration was applied.
- This audit remains preliminary. Gate 2 source completeness must still be checked screen-by-screen against the complete available user source and the 29-image board, including every state/action and the Reader/Lamp. Gate 3 rendered/accessibility/adaptive acceptance has not begun. Storage inventory, FCM delivery, Render/deployment and API failure reconciliation, migration-history reconciliation (including historical SQLite 0014), PDF preparation performance and remaining security requirements remain open. Do not treat the chat source slice as validated backend integration.
- No Gradle build, Kotlin compile, lint, unit/Robolectric/UI/instrumentation test, CI, APK assembly, installation, staging/production deployment or migration was run. PR #8 remains draft/unmerged and `main`/production remain untouched.


## Source-line refresh after authentication glass alignment

- Owner sign-in and Recipient activation now use the same `FolioGlassSurface` foreground treatment over the dedicated forest scene (0.46 alpha), rather than using different content/glass surface primitives. This improves visual consistency with the two forest authentication references while retaining the Light Mode palette.
- Current line ranges in the route table were refreshed against the latest `FolioVaultRoot.kt` and `FolioProtectedReader.kt` source. These line references are repository navigation aids, not proof of visual acceptance.


## Additional screen-level source observations

- The current source uses a light semantic `lightColorScheme`; this is an implementation detail, not the Mother Theme or a verified appearance-setting policy. Liquid Glass is the Mother Theme.
- `FolioAtmosphere` uses three bounded scene routes: Banff Welcome, the dedicated authentication forest, and the Costa Rica workspace scene. Owner Overview/Documents and Recipient Library receive the workspace photograph; other workspace areas use gradients; the Reader calls `FolioAtmosphere(scene = null)`.
- Owner and Recipient workspaces are mutually exclusive at the root. Compact layouts use horizontal bottom navigation; medium/expanded layouts use a glass navigation rail; wide layouts can use split panes; the Reader separately handles vertical/horizontal fold posture and wide tablets.
- Owner Profile currently has a crowned vector silhouette as the default emblem (not a generated/photographic default face), plus optional local portrait crop and compressed storage. This is source evidence; user visual acceptance is still needed.
- The redundant Owner Overview Service status card has now been removed. The Overview retains document/grant/folder metrics, source PDF size and the server-returned folder inventory; it does not claim total storage usage.
- Reader source evidence: one continuous `LazyColumn` page stream; no previous/next/page-jump controls; 1×–4× zoom/pan; per-page loading/error/retry; privacy veil and `FLAG_SECURE` lifecycle; synchronized Lamp overlay/page glow and break reminders; bedtime mode changes the reader canvas only. Lamp dimensions/intensity/timing are implementation choices, not user-specified values.


## Reader Lamp requirement recovery — 10 December 2026

The separate 5 December 3D/toolchain research record preserves the explicit master-source motion note (Pasted text(2).txt, around lines 467–469): Lamp body, suspension cable, bulb state and PDF page illumination must share one synchronized state, with a hanging Lamp descent/retraction. The current replacement Reader maps this to one `lampProgress` value: `LampAssembly` derives cable height, parent descent/opacity and bulb colour from it; `ReaderPageStream` derives the page-light radial gradient from the same value. Retraction reverses the same progress. This is a source mapping, not rendered acceptance; the 52dp cable travel, 16dp descent offset, 0.08 page-glow multiplier and spring parameters are implementation choices.


## 11 December 2026 — audit consistency and state/action coverage continuation

### Reconciled claims

- The older cross-reference note for image 27 incorrectly said moderation/lifecycle controls were incomplete. That statement is superseded by the source-only implementation described in the screen table and latest checkpoint. The controls are represented in code, but are not executed, migrated or runtime-verified.
- The route table and chat-gap section are now aligned: chat feature source exists; comprehensive moderation and verification do not.
- PR #8 remains the only active implementation branch. The audited head recorded above is the latest checkpoint supplied by the PR metadata; no claim is made about tests or runtime behavior.

### Route-level state/action coverage still requiring explicit traceability

| Area | Source-present actions/states | Must still be traced or verified later |
|---|---|---|
| Welcome / connection | URL entry, health check, busy/error, back/role selection | DNS/timeout/offline/retry, stale health response, malformed URL and cancellation |
| Owner sign-in | passphrase entry, busy/error/status, back cleanup | rate-limit/lockout, bot challenge, MFA/step-up, expired session and retry |
| Recipient activation | preselected server origin, one-time code entry, busy/error, back cleanup, add-document path | invalid/expired/reused code, network interruption, duplicate activation, challenge and session expiry |
| Owner upload | sequential queue, byte-weighted progress, per-file error, stop, retry, prior success retention | process death, offline/resume, token expiry, duplicate retry/idempotency, server partial commit |
| Owner Documents/detail | search, folder operations, detail, grant/device state, activate/delete confirmation | stale list/detail, concurrent edits, revoked/expired/disabled/banned states, API 404/409/5xx and recovery |
| Owner Activity/renewals | loading/error/empty, read, approve/deny confirmation | duplicate action, stale request, conflict, notification refresh and no-push state |
| Owner Messages | inbox/timeline, accept/reject, report review, hide/block, close/reopen, send gating | report authorization/privacy, duplicate report/action, stale conversation state, pagination, failed send/retry and lifecycle race |
| Owner Profile | local portrait choose/crop/save and local identity display | permission denial, decode failure, storage exhaustion, process recreation, image removal/reset, accessibility |
| Owner Devices/Security | session/device list, revoke/ban, revoke-all, credential rotation, policy reset | stale device, concurrent revoke, re-authentication, failure recovery, step-up/MFA and audit record confirmation |
| Recipient Library/detail | folder grouping, add-document, open, manual token renew, grant details, local unlink | revoked/expired/disabled grant, stale prepared pages, offline state, preparation conflict and server 404 |
| Recipient Messages | per-grant inbox/timeline, accept/reject, report, block/unblock, close/reopen, send gating | report privacy/authorization, stale timeline, duplicate request, failed send/retry, pagination and lifecycle races |
| Reader | continuous page stream, per-page load/error/retry, 1.0×–3.5× zoom controls/slider, privacy veil, Lamp/bedtime/break state; no custom pan implementation observed | process death/re-entry, offline/401/403/404/410/5xx, stale page cache, memory pressure, long PDF prefetch and screen-capture lifecycle |
| Adaptive navigation | compact bottom bar, rail, split pane, fold fallback | exact width/hinge breakpoints, 2.0 font scale, IME, keyboard focus, TalkBack traversal and reduced motion |

This is a source-review checklist, not evidence that each behavior has passed runtime acceptance. For each route, continue mapping actual ViewModel state transitions and UI branches before changing implementation. Do not add speculative behavior merely to fill a matrix cell.


### ViewModel-level state transition evidence — 11 December 2026

The following source behaviors were checked directly in the current Owner and Recipient ViewModels. They refine the route matrix above; they do not prove server/runtime behavior.

- **Owner authentication and document list:** sign-in rejects missing/short passphrases, publishes busy/error/status state, preserves session-failure handling, and refreshes documents after success. Document refresh has a dedicated loading flag and separate load-error state; successful document refresh chains folder refresh. Health checks have independent busy/error state.
- **Owner folders/documents:** create/rename/delete/move operations use a shared folder-busy guard and explicit folder error state; successful mutations refresh documents. Document enable/disable, activation-code generation, and deletion have operation feedback and refresh paths. These are source-level sequential flows; concurrent server edits and idempotency remain unverified.
- **Owner Activity:** renewal requests and notifications refresh together while retaining the last successful data when one side fails; independent error fields are maintained. Renewal decisions and notification-read actions expose busy/error handling and refresh follow-up.
- **Owner chat:** inbox/timeline open, request creation/decision, send, report queue refresh/review, and conversation lifecycle actions have dedicated busy/error/status state. Several actions distinguish “primary action succeeded, follow-up refresh failed” from an action failure. The chat code should be checked for stale selection, duplicate submission, paging and report privacy during later integration review.
- **Recipient bootstrap/activation:** local binding initialization exposes Bootstrapping and BootstrapFailed states; an empty binding set becomes NeedsActivation; bound grants are classified into a BoundVault state with per-grant access issues. Activation and manual token renewal publish busy/error/status and refresh the local binding snapshot after success.
- **Recipient preparation/Reader:** preparation refreshes document metadata, tracks preparation error/progress, supports cancelling the local wait and retrying preparation. Viewer page requests track per-page loading, failure and retry; page-fetch jobs are cancelled on pause/close; memory page cache entries are recycled/cleared on lifecycle transitions. These cancellation semantics still require runtime stress and memory testing.
- **Recipient notifications:** notification refresh is keyed to the current set of device bindings; a new refresh key is published before cancelling the previous job so stale responses can be rejected. Partial failures are retained as notification error information; mark-read has busy/error handling.
- **Recipient chat:** timeline load, request create/decision, send, report and conversation lifecycle actions have dedicated busy/error/status state. A successful request/decision may still report a separate refresh failure. Duplicate submission is guarded by `isChatBusy`; paging and stale-grant concurrency remain to be verified.

### Remaining source-audit discipline

For every action above, the final audit still needs the corresponding composable branch, ViewModel state mutation, repository/API contract and backend response semantics joined into one trace. In particular, distinguish local wait cancellation from server job cancellation, local avatar persistence from cloud identity, in-app notifications from FCM push, and source-level chat controls from verified moderation enforcement.


## Owner Overview simplification — 11 December 2026

Removed the standalone `Service status` panel from the Owner Overview. It duplicated connection/health information and did not represent storage inventory. The dashboard now focuses on document count, active grants, folder count, accurately labelled Source PDF size, server-returned folder inventory and the Documents entry action. No server storage total is implied. This is a source change only; line references above were refreshed. No build or UI verification was run.


## 11 December 2026 — Owner Documents and Recipient Library cross-layer trace continuation

### Owner Overview and Documents

- Active replacement UI is implemented in `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt`; the former `ui/experience/owner/FolioOwnerDocumentsScreens.kt` is deleted on this branch and must not be treated as the active implementation.
- Owner Overview source: `FolioVaultRoot.kt` around lines 650–755. Documents and active grants are derived from the Owner document list; folder count and inventory are derived from the server folder response. The byte metric is the sum of each document's original `file_size_bytes`, not encrypted object-store usage. The Owner document-detail label was aligned to **Source PDF size** so it does not imply a storage inventory.
- Owner Documents/folder UI source: `FolioVaultRoot.kt` around lines 1050–1240. It includes document search, folder loading/error state, create/rename/delete confirmation, per-folder document inventory, per-PDF one-time codes, and code copy/hide controls. Owner document detail is around lines 1254–1477 and includes activation state, device status, new-code issuance, enable/disable confirmation, folder movement and permanent-delete confirmation.
- ViewModel mapping: `OwnerViewModel.kt` — document refresh around 280–324; folder refresh/create/rename/delete/move/code issue around 677–796; document deletion around 798 onward. Successful mutations refresh the relevant server-backed lists; folder operations have a shared busy flag and error feedback.
- Repository/API mapping: `VaultRepository.kt` around 555–634 and `FolioVaultApi.kt` around 90–136. Owner requests require the Owner session token, normalize the configured server URL, and use the common safe API result conversion. Endpoints cover documents, folders, folder assignment codes and document deletion.
- Backend mapping: `backend/app/main.py` upload/list/activation/access routes around 503–829; `backend/app/folder_routes.py` folder create/list/rename/move/delete and folder-code issuance around 105–405. Server folder deletion preserves PDFs by moving them to the unfiled library. Folder-code issuance is transactional, creates one single-use 24-hour code per PDF, and rejects empty folders, mixed Recipient labels, disabled/banned documents and active device bindings.

### Recipient Library, grant detail and preparation

- Active replacement UI is in `FolioVaultRoot.kt` around lines 2611–2660 (preparation surface), 2717–2835 (library) and 2836–2953 (grant detail); the previous `ui/experience/recipient/FolioRecipientLibraryScreens.kt` is deleted on this branch.
- Library source supports independent local grants, grouping by folder, search, open, grant detail, refresh access, per-grant preparation retry/resume and local unlink. Grant detail distinguishes a valid in-memory token, expired token and inactive token; it explains that renewal is server-verified and Owner-approved.
- ViewModel mapping: `RecipientViewModel.kt` preparation flow around 374–549, visible-page and prefetch state around 550 onward, and local unlink around 783–817. Local unlink removes the encrypted binding from this device; it does **not** revoke the Owner's server-side authorization. The UI returns to the Library while the retained status/error state is surfaced there.
- Repository/API mapping: `VaultRepository.kt` metadata refresh around 302–376, protected page fetch around 377–458, unlink around 459–473 and preparation status/retry around 1075–1112. Metadata and page requests use a document-scoped Recipient token and device proof-of-possession headers/signatures.
- Backend mapping: `backend/app/main.py` document metadata and protected-page routes around 1558 onward; `backend/app/preparation_routes.py` status/retry endpoints around 36–160. Preparation status is server-side; the first status request creates/starts preparation, retries are rate-limited, an in-progress retry returns conflict, and inactive grants are rejected. Page images are fetched only after the preparation status reports ready.
- Cancellation distinction: `cancelPreparationWait()` cancels the Recipient's local polling/wait job; it does not stop the server worker. The UI explicitly tells the user that server preparation continues and they can return later. This remains source evidence only; worker execution, timeouts, memory pressure and network recovery require later authorized verification.

### Recipient-specific folder consistency — source correction and remaining server gap

- The Owner upload UI now disables existing folders whose documents do not all match the entered Recipient label. A selected folder that becomes incompatible (including a folder that disappears from the refreshed list) blocks upload and shows an explanation.
- Owner document-detail folder movement now disables folders containing PDFs for another Recipient. Folder activation-code issuance is disabled in the UI when the folder is empty, contains multiple Recipient labels, contains disabled PDFs or has active device bindings; a short explanation is shown.
- Server-side enforcement was added on 11 December 2026 in `backend/app/main.py` and `backend/app/folder_routes.py`: upload rejects a non-empty folder whose existing PDFs have a different normalized Recipient label; move-to-folder rejects a destination containing another Recipient's PDFs. Matching is case-insensitive after trimming, preserving the established folder-code comparison rule. A blank Recipient label is rejected before encryption or object storage writes.
- Concurrency strategy: upload locks the destination Folder row before reading/locking its current documents; move reads the current folder, locks source and destination Folder rows in deterministic ID order, then locks/revalidates the Document and locks destination members. Folder deletion already locks its Folder before member documents. This serializes the relevant folder membership mutations and avoids introducing a reverse folder/document lock order. Source inspection only; database-specific lock behavior has not been executed.
- Regression-test source was added to `backend/tests/test_api_and_crypto.py` for same-Recipient upload, case-insensitive matching, mixed-Recipient upload rejection, mixed-Recipient move rejection, moving into an empty folder and blank Recipient rejection. It has **not** been run. The folder DTO still does not expose the document-level recipient-ban flag; server-side folder-code issuance remains authoritative for that rejection.
- The UI guards do not claim that folder upload is an atomic multi-file server operation. Current multi-PDF upload still sends separate sequential requests; prior successful PDFs remain committed if a later file fails.

### Verification boundary

This continuation is source inspection and source editing only. No Gradle/Kotlin build or compile, lint, unit/Robolectric/UI/instrumentation test, CI, APK assembly, install, database migration, deployment or production data/secret/storage change was performed. Rendered fidelity, accessibility, runtime behavior and physical-device acceptance remain outstanding.


## 11 December 2026 — Activity, messaging, security and Reader cross-layer trace continuation

### Owner Activity and 24-hour renewal approval

- Active Owner UI: `FolioVaultRoot.kt` around lines 1515–1607. It shows pending renewal requests, Recipient/device/document identity, the decision deadline, explicit Approve/Deny confirmation, notification loading/error/empty states and mark-read actions.
- ViewModel: `OwnerViewModel.kt` around 1178–1316. `refreshActivity()` loads renewals and Owner notifications independently, retains prior successful data when one request fails, and exposes separate error fields. Renewal decisions refresh activity and document state; notification read state updates locally after server success.
- Repository/API: `VaultRepository.kt` around 778–830; `FolioVaultApi.kt` around 182–208.
- Backend: `backend/app/renewal.py`. Renewal exchange serializes on the device/document rows, requires Owner approval after expiry, rejects revoked/disabled/banned grants, creates a pending request with a 24-hour decision deadline, and sends in-app Owner/Recipient notifications. Owner decisions reject already-decided requests with conflict and expired requests with Gone; approval sets the new server-side access expiry.
- Boundary: these are in-app notification records, not FCM push delivery. FCM remains inactive. Network races, exact UI behavior at expiry and accessibility are not runtime-verified.

### Owner and Recipient Messages

- Active Owner UI: `FolioVaultRoot.kt` around lines 1608–1769. It includes inbox refresh, moderation report queue, report dismiss/hide/block decisions with confirmation, conversation list/status/unread summary, timeline, pending request accept/reject, close/reopen/block/unblock and send gating. Sending is allowed only after request acceptance while the conversation is open and neither participant has blocked it.
- Active Recipient UI: `FolioVaultRoot.kt` around lines 3039–3227. It loads chat per selected grant, supports request/accept/reject, send gating, close/reopen/block/unblock and private report submission for a message or conversation.
- ViewModels: Owner chat transitions in `OwnerViewModel.kt` around 1317–1693; Recipient chat transitions in `RecipientViewModel.kt` around 941–1241. Operations expose busy/error/status state and distinguish a successful server mutation from a failed follow-up timeline/inbox refresh.
- Repository/API: Owner chat methods in `VaultRepository.kt` around 831–959; Recipient chat methods around 960–1074; corresponding endpoints are in `FolioVaultApi.kt` around 211–270 and 299–375.
- Backend: `backend/app/chat_routes.py` includes role-specific request/timeline/message endpoints, Owner-only report review, Recipient reports, close/reopen/block/unblock for both roles, audit records and message visibility rules.
- Security limitation: existing prohibited-language matching is a limited phrase/token filter, not comprehensive moderation for coercion, threats, suspicious links or abuse. The source-only chat lifecycle/report implementation and migration 0011 remain unexecuted and unverified. Runtime authorization, report privacy and race handling remain later verification work.

### Owner Devices and Security

- Active UI: `FolioVaultRoot.kt` around lines 2125–2302. It lists device grants and offers revoke, document-specific ban/unban, global device-key ban/unban, device chat-policy reset, credential rotation, revoke-all-sessions and sign-out, with confirmation flows.
- ViewModel: `OwnerViewModel.kt` around 852–1117 and 1694 onward. Revoke handles the special `PREPARED_PAGE_CLEANUP_PENDING` response by retaining the confirmed revoked state while exposing cleanup retry guidance; successful security changes refresh server-backed records.
- Repository/API: `VaultRepository.kt` around 511–554 and 730–777; `FolioVaultApi.kt` around 68–78 and 151–180, 270–275.
- Backend: `backend/app/main.py` around 832–1184 contains device revoke and document/global ban routes. Revocation disables the grant first and attempts prepared-page cleanup; cleanup failures are surfaced without restoring access.
- Release gaps remain: privileged step-up/MFA, trusted Android Key Attestation and complete audit/concurrency/replay/expiry/security assessment are not accepted. No source inspection here substitutes for a security test.

### Owner Profile and Reader

- Owner Profile remains local-device portrait selection/crop/compression with a default vector emblem; the portrait is presentation-only and does not alter Owner authorization identity. Permission denial, decode/storage failures, process recreation and accessibility still need runtime acceptance.
- Reader controls are in `FolioProtectedReader.kt` around 432–690; the page stream is a continuous `LazyColumn` with per-page loading/error/retry, bounded zoom/pan and no Previous/Next/page-jump controls. Lamp control state is shared with the hanging Lamp assembly and page illumination; bedtime mode changes the reader canvas without mutating PDF content.
- Recipient page state and cache behavior are in `RecipientViewModel.kt` around 558–775 and 1324 onward. The source includes page-level fetch/cancel/retry and memory-cache cleanup; process recreation, memory pressure, long-PDF performance and screen-capture lifecycle remain unverified.

### Remaining acceptance limits

The route/action source mapping is now recorded across Owner Overview/Documents, Recipient Library/detail/preparation, Owner Activity/Messages/Security, Recipient Activity/Messages and Reader. It remains a code-level trace, not rendered acceptance. Adaptive breakpoints/fold posture, large font scale, IME/keyboard behavior, TalkBack traversal, reduced motion, stale responses, pagination and network/server failure recovery still require the held Gate 3 and later authorized integration/security verification.


## 11 December 2026 — adaptive layout, profile and accessibility source review

- Adaptive root source: `FolioVaultRoot.kt` around lines 133–214 and Owner/Recipient workspace layout around 497–650 and 2406–2545. `WindowInfoTracker` observes separating vertical/horizontal folds. Owner/Recipient use compact navigation below the expanded thresholds, a navigation rail at width ≥600dp and height ≥520dp when no separating fold is present, and list/detail split behavior for expanded layouts. Fold-aware split panes use bounded minimum pane dimensions and fall back to the detail pane when the hinge leaves insufficient room.
- Reader adaptive source: `FolioProtectedReader.kt` uses separate vertical-book and horizontal-tabletop fold layouts, plus a wide-tablet layout at width ≥840dp and height ≥520dp. These thresholds are source choices; actual hinge bounds, occlusion, orientation changes and posture transitions still need device acceptance.
- Theme/motion source: `FolioVaultTheme.kt` uses a single `lightColorScheme`; no Dark Mode theme is present. Motion preference checks Android animator, transition and window animation scales and disables animated transitions when system animation is off. System-setting changes while the process is already running have not been runtime-verified.
- Owner Profile source: `FolioVaultRoot.kt` around lines 1770–2124. Portrait selection is local-only, caps source image input at 8 MiB, samples oversized images before decode, provides circular drag/zoom crop and directional adjustment, compresses the saved portrait and recycles temporary bitmaps. Failure state is shown when an image cannot be opened or saved. The portrait remains separate from Owner authentication/authorization. The default remains a vector emblem rather than a generated face.
- Accessibility source evidence includes semantic descriptions for the adjustable profile crop, the Reader's pause/privacy veil, zoom controls and Lamp state, and minimum 48dp navigation/control targets in the workspace. This is not a WCAG/Android accessibility pass.
- Still unverified at Gate 3: large font scales (including 2.0×), TalkBack order and announcements, keyboard/IME resize and focus traversal, hardware keyboard navigation, contrast under real photo crops, reduced-motion behavior during lifecycle changes, touch target/overlap under compact heights, fold posture changes while a detail pane is open, and rendered screenshots across compact/medium/expanded windows.


## 11 December 2026 — folder/document deletion and lock-order source review

- Folder deletion in `backend/app/folder_routes.py` locks the Folder row before locking its member Documents, moves surviving PDFs to the unfiled library, writes an audit event and deletes only the Folder record. It does not delete source PDFs or revoke their grants.
- Permanent document deletion locks device bindings in deterministic order before locking the Document, disables access, revokes bindings, invalidates unused activation codes and cancels pending/processing preparation records before committing the revocation boundary. It then attempts deletion of the source and prepared-page encrypted objects. On storage cleanup failure it leaves access disabled/revoked and returns HTTP 503 with `DOCUMENT_DELETE_STORAGE_FAILED`; a retry can attempt cleanup again. After successful cleanup it removes grant-scoped chat, renewal, notification, challenge, nonce and preparation/page records, then deletes the Document and audits completion.
- Lock-order source review: preparation and permanent document deletion both use device → document ordering; folder deletion uses folder → document; the new upload path uses folder → member documents; the new move path locks affected folders in sorted ID order before document/member rows. The move route revalidates the document's source folder after acquiring locks and returns a retryable 409 if the source changed while waiting. No reverse folder/document dependency was found in the inspected delete path. This is a static lock-order review, not a concurrency proof.
- Regression coverage now exists in source for Recipient-specific upload/move behavior, case-insensitive matching, blank Recipient rejection, moving into an empty folder and folder deletion preserving/unfiling its PDFs. Storage-provider failure/retry, concurrent membership mutations and production database locking remain unexecuted and require a later authorized backend test gate.
- Do not equate an HTTP 503 after access revocation with a still-authorized document: the documented contract is fail-closed (grant disabled/revoked first; object cleanup can be retried).


## 11 December 2026 — managed encrypted storage inventory source implementation

- Added `GET /api/v1/owner/storage/inventory` in `backend/app/main.py`, protected by the Owner session and rate-limited. It returns source-object count/bytes, prepared-page-object count/bytes, combined count/bytes and measurement time. It never returns object keys.
- Extended `EncryptedBlobStore` with prefix-scoped inventory. Local storage recursively counts regular non-symlink files; Neon Object Storage and Cloudflare R2 use paginated S3-compatible `ListObjectsV2` results and aggregate each object's stored `Size`.
- The endpoint intentionally measures only the FolioVault-managed `documents/` and `prepared-pages/` prefixes. It excludes unrelated bucket objects and health-check probes; the reported bytes are actual encrypted object sizes, not original plaintext PDF sizes. Orphaned objects still present under these managed prefixes are included, which is preferable to silently under-reporting actual managed storage. This is managed-prefix usage, not a provider invoice/billing measurement or a count of unrelated bucket data.
- Storage listing/provider/permission errors return HTTP 503 `STORAGE_INVENTORY_UNAVAILABLE`; the UI displays an error and retains the last successful measurement rather than presenting a false zero.
- Added Android DTO, Retrofit endpoint, authenticated repository method, OwnerViewModel loading/error/refresh state and Owner Overview surface. The existing **Source PDF size** metric remains separate; the new **Encrypted storage** panel displays managed encrypted bytes/object count plus source/prepared-page breakdown. It refreshes after document-list hydration and on demand.
- Stale-response protection: the ViewModel applies inventory results only while still authenticated to the same configured server URL; server changes, sign-out and session revocation clear the cached inventory.
- Added backend regression-test source for Owner authorization and local managed-prefix totals. It has not been executed. S3 pagination, provider ListBucket permission, object-store consistency and large-bucket latency remain unverified. Neon/R2 deployments must have list permission for the managed prefixes or the panel will show the explicit unavailable state.


## 11 December 2026 — Welcome URL and IME reachability delta

- The earlier preliminary Welcome row is extended by the active server-origin stage: editable HTTPS origin, explicit Connect action, URI Go submission, validation/error feedback, health confirmation before role selection and a Change server URL action.
- The central Welcome stage now occupies a weighted vertically scrollable viewport; the full-screen overlay applies IME insets, and the activity manifest declares `windowSoftInputMode="adjustResize"`. This is intended to keep the server field and Connect action reachable at compact height, in split-screen and in fold panes.
- The instrumentation source asserts the `welcome-stage-scroll` container and uses `performScrollTo()` before checking that **Connect to vault** is displayed. The test remains unexecuted.
- This extends source traceability only. Rendered URL-stage fidelity, keyboard resize, TalkBack focus, large font scale and actual fold posture remain unaccepted.


## 11 December 2026 — Recipient preparation error and access-policy source correction

- The Recipient preparation surface remains visible for a terminal preparation error because the active preparation binding and error are retained. The ViewModel now marks active polling false on terminal failures, so the preparation screen's Retry action becomes enabled rather than requiring an extra Stop waiting action.
- Preparation status/retry responses for app-wide device ban and per-document access restriction now flow through the same distinct authorization state handling used by the Reader.
- Reader page-fetch responses now close the Reader and purge page bitmaps for global device ban and document-grant ban, not only device revocation/document disable. A document-specific restriction affects only its grant; a global device ban blocks the app on the affected registered device.
- Exact source commit: `f9a2522244c260fff2cdf447953bcefffabd0253`, RecipientViewModel.kt blob `00ec80e58ea86eb69f82b6c9e0ada91a21f13f9a`.
- Source-only correction; no rendering, build, tests, screenshot, TalkBack or device acceptance was performed. Gate 3 remains held until the full UI source milestone closes.


## 11 December 2026 — additional Recipient local vault recovery state (source-only)

- Added a dedicated **Local vault recovery required** state for an unavailable/invalidated local AES binding key or shared device signing key. It is not one of the original 29 visual reference screens; it is an explicit security/recovery state required by the Keystore lifecycle.
- The state closes protected Reader/page state, clears Recipient RAM tokens, preparation/chat/notification state and does not offer a silent key regeneration path.
- The recovery screen offers a user-confirmed destructive local reset. Confirmation text says it erases only local encrypted document bindings and local signing/encryption aliases; it cannot revoke server-side grants or delete PDFs. The Owner must revoke old device grants and issue a fresh activation code before reactivation.
- Source commit for the screen: `5ccaa8639fc2eea5d17f6b4e0ee8f4b54a9ece56`; current source blob: `aef81f01184ec03eff582c5c2f9311421e57e17a`.
- This is a recovery UI source implementation only. No rendered comparison, runtime dialog interaction, TalkBack test, build, test, emulator, screenshot, device acceptance or live-server behavior was verified. Gate 2 remains incomplete.

---

## 12 December 2026 — current Compose route and adaptive/accessibility source inventory

### Current active screen entry points (all line numbers below were re-read from the active branch on 12 December)

| Route/component | Exact current source | Source fact |
|---|---|---|
| Role shell, global theme, route selection | `FolioVaultRoot.kt:130-225` | One `role` state and one `AnimatedContent` branch; Welcome, Owner or Recipient route at a time. `FolioVaultTheme.kt:1-106` is a single Light Mode scheme. |
| Atmospheric photo + gradient | `FolioVaultRoot.kt:227-309`; `FolioNaturalAtmosphere.kt:1-114` | Page-specific gradient separate from photo delivery. Reader route explicitly skips page atmosphere. Nature photos are HTTPS-only, bounded RAM decode and bitmap release; not persisted as app assets/cache. |
| Welcome / role entry | `FolioVaultRoot.kt:310-476`; `FolioDigitalVault3D.kt:1-491` | Server origin/health gate before role selection; IME-aware scroll stage; full-screen vault scene. |
| Signature Liquid Glass navigation | `FolioVaultRoot.kt:477-622` | Bounded translucent navigation surface with neutral sheen/reflection/droplet highlights and pressed feedback; this is a Compose material treatment, not native OS backdrop-blur Liquid Glass. |
| Adaptive workspace navigation | `FolioVaultRoot.kt:623-820`; `FolioWindowPosture.kt:1-69` | Width-based compact bottom navigation and rail; separating vertical/horizontal fold geometry, segmented content/navigation panes and fail-clear fallback if neither pane is usable. |
| Owner workspace/sign-in/overview/library/activity/messages | `FolioVaultRoot.kt:821-1809` | Current declarations: OwnerWorkspace 821; OwnerSignIn 937; OwnerOverview 964; OwnerLibrary 1045; OwnerActivity 1491; OwnerMessages 1631. |
| Owner Profile | `OwnerProfileScreen.kt:1-316` | Separate composable/file; portrait is local-only with max source 8 MiB, sampled decode, circular crop/reposition/zoom, 512px saved image and local delete. Default state is a vector portrait/emblem, not a supplied production portrait. |
| Owner Security | `OwnerSecurityScreen.kt:1-187`; `FolioVaultRoot.kt:914` | Separate composable/file; device list, revoke, document-only ban, installation-wide global device ban/unban, messaging policy reset, credential rotation, revoke-all and sign-out. Owner unban removes only the global policy row; every previously assigned document still needs a new code bound to the original key fingerprint. |
| Recipient workspace and all operational routes | `FolioVaultRoot.kt:1810-2362` | RecipientWorkspace 1810; preparation 1896; local recovery 1924; activation/add grant 2000; library 2030; Reader wrapper 2108; notifications 2113; messages 2136; conversation pane 2223; shared loading/empty/notice 2327–2362. |
| Protected Reader core | `FolioProtectedReader.kt` | Continuous vertical LazyColumn; per-page loading/error/retry; button/slider and pinch zoom 1.0×–3.5×; per-page bounded touch pan only while zoomed; 1× vertical scroll remains available; Lamp assembly/light state; bedtime tone; break mode; privacy veil; no page-jump/Previous/Next controls. |

### Current UI-source deltas and corrections

- **Owner Storage:** the Owner Overview now calls the managed encrypted-storage inventory endpoint and displays total managed bytes/objects, source-vs-prepared-page breakdown, last result/error and refresh state. The old “storage inventory is a backend gap” statement is superseded. It does not represent provider billing, and raw object keys are not exposed.
- **Recipient Library:** the current `RecipientLibrary()` source groups local grants by their saved folder name and exposes Add another document, Open protected PDF, Renew, details and local unlink. No local search `TextField` or dedicated separate detail route was found in this composable; earlier audit text claiming Recipient Library search/detail navigation is superseded. The expanded grant details are inline within the grouped card.
- **Reader touch transforms:** `FolioProtectedReader` now wires Compose `rememberTransformableState`/`Modifier.transformable` to the page image. Pinch scales the shared document zoom from 1.0× to 3.5×; pan offsets are per-page and clamped to the scaled page viewport. `canPan` is false at 1× so vertical drags remain available to the continuous LazyColumn; at larger zoom, drag pans the page. The viewport clamps translation on zoom changes and clears page offsets when returning to 1×. This is source implementation pending Android build and emulator verification; verify the gesture/scroll interaction on a physical handset, narrow panes and folded layouts.
- **Reader wide-tablet:** current Reader source uses separating-fold-aware placement and one continuous vertical page list; the earlier claim of a distinct ≥840dp wide-tablet split was not present in the re-read source and is removed.
- **Owner Profile/Security:** both are separate composables under `com.example.foliovault.owner`, not inline declarations in the Root file. The default profile emblem and the actual user-requested portrait styling need a separate visual decision/acceptance; no AI-generated face is used.
- **Material truth:** `GlassNavigationSurface` draws its own neutral gradient/sheens/highlights. The presence of translucency does not prove genuine backdrop blur. `StableSurface` is an opaque/tinted information surface; `FolioProtectedReader` remains a matte page canvas.

### Accessibility and adaptive source findings — not acceptance

- Compose text uses `sp` typography tokens; important headings have `heading()` semantics; errors/status use `liveRegion`; navigation targets have minimum 48dp height and `Role.Tab`/selected semantics; profile crop sliders expose content/state descriptions; Reader pages and page-loading placeholders have page-level descriptions; the Lamp, bedtime, break and zoom controls have named descriptions.
- The Welcome center stage is vertically scrollable and uses `imePadding()`; Owner/Recipient shells apply safe-area insets when outside the Reader; the Reader applies its own insets to avoid double application. Owner profile/security screens are scrollable/lazy lists; keyboard focus is explicitly connected between the credential-rotation fields.
- Current `FolioVaultTheme` uses a light semantic palette, while Liquid Glass is the Mother Theme. The older Light-Mode-only rule is superseded; do not mistake semantic colour tokens for the visual material system. Appearance-setting coverage remains part of Gate 3.
- The source uses system animator enablement to bypass the Welcome/reveal transition and Lamp spring when animation is disabled. System animation-scale changes while the app remains alive have not been observed.
- Source risks still require rendered checks: small fixed metadata/status font sizes (often 10–12sp), single-line labels in constrained navigation, long folder/PDF/message names, two-row Reader controls under very narrow widths, horizontal security action buttons, IME/focus behavior, 2.0× font scale, TalkBack traversal, contrast after real photo crops, focus restoration from dialogs, and fold/unfold while a detail or Reader is open.
- Reader zoom/pan now scales and translates each page image inside its clipped page container. The control and gesture paths share a 1.0×–3.5× scale. Verify pinch centroid behavior, pan bounds, lazy-list scroll hand-off at 1×, pan at zoomed levels, privacy-veil gesture disablement, short-height layouts and foldable postures on device.

### Exact source read-back

- `FolioVaultRoot.kt`: `dec49dee4d9d6e7e1b0f5f77c0a2fa0de60e1e81` (2,466 lines).
- `FolioProtectedReader.kt`: `53845ca072b48484aa8d9035bce0d8938706c52f` (426 lines).
- `FolioVaultTheme.kt`: `ace922e5c28454e2fc8f7fdf9994ee71a7f305bc`.
- `FolioWindowPosture.kt`: `cd5891484a14af58c9ae06635c58a83af64846ae`.
- `FolioNaturalAtmosphere.kt`: `1ae79b197c6134c9b67f53f042d0b03efbf4b4c4`.
- `OwnerProfileScreen.kt`: `8124bf8c3d88c8555e0d00301ab23d454f9ca8a2`.
- `OwnerViewModel.kt`: `8fe06db45b225472e89e4898fa43e65cbf3e108d` (1,911 lines).
- `OwnerSecurityScreen.kt`: `27f8b290642f82e52a8dda26c5b11e6a9b47911a`.

Static source inspection/read-back only. No rendering, font-scale, TalkBack, keyboard, fold-device, 360dp/600dp, landscape, screenshot or performance test was run. At this historical snapshot Gate 2 was incomplete and Gate 3 was frozen. This gate status is superseded by the user's 12 December authorization recorded in the latest Master Work Record.
### 12 December — Owner Overview folder-inventory implementation

The source gap identified against Master Incomplete Task Checklist Sections 2 and 4 is now addressed on the active branch. `OwnerFolderInventory()` is rendered directly below Owner Overview storage metrics and before Recent Documents. It consumes the existing authenticated `OwnerFolderDto` response (each row includes `document_count` and a list of `FolderDocumentDto` records), and joins each folder PDF to the existing Owner document DTO only to show actual active device labels. It shows all returned folders and all returned PDFs, not a hard-coded sample or truncated preview.

Per-PDF display includes folder name/count/update time, document title, Recipient label and enabled/disabled status. The folder API count is strictly the number of non-revoked device-binding records; it does not exclude document-ban or global-device-ban flags, so the UI labels it “Non-revoked device records (server count)”. Device labels are independently matched by document ID to the current Owner document DTO and filtered by document-enabled, not revoked, not document-banned and not global-device-banned state. Missing details are explicitly unavailable rather than inferred. Refresh reloads both documents and folders; Manage Folders routes to the existing Library. No new server endpoint or public ViewModel action was introduced.

Folder refresh/mutation operations are serialized with the common Owner busy state; a refresh response is applied only while the same Owner session and server URL remain active. Folder create/rename/delete/move/code-issue actions release the shared lock before the existing full refresh. A retained failed upload batch prevents folder mutations until the upload is retried/cleared.

Exact current source: `FolioVaultRoot.kt` blob `dec49dee4d9d6e7e1b0f5f77c0a2fa0de60e1e81` (2,466 lines); `OwnerViewModel.kt` blob `8fe06db45b225472e89e4898fa43e65cbf3e108d` (1,911 lines); `ApiModels.kt` blob `b0c802a7f222623448068663a3c812c47d87d18c`. The inventory composable begins at `FolioVaultRoot.kt:1044`, OwnerLibrary at 1145, OwnerActivity at 1594, OwnerMessages at 1734, RecipientWorkspace at 1913, RecipientLibrary at 2133, notifications at 2216, RecipientMessages at 2239 and shared surfaces at 2430.

Source read-back only. No screenshot/render, large-list, font-scaling, accessibility, build, test, CI or device acceptance was performed.
### 12 December 2026 — Global Device Ban persistence/recovery source trace

The latest Global Device Ban source correction is now mapped across the active Owner and Recipient path:

| Layer | Active source | Source-level behavior | Remaining acceptance |
|---|---|---|---|
| Owner security controls | `OwnerSecurityScreen.kt:29-144`; `FolioVaultRoot.kt:914` | Owner sees separate document ban vs installation-wide key ban actions. Global unban does not restore revoked grants. | Check all action outcomes, expired Owner session, stale device snapshot, concurrent unban/reissue and audit display. |
| Backend global ban | `backend/app/main.py:1210-1318`; `backend/app/models.py` | Global ban locks the key fingerprint, stamps each existing affected Document with that fingerprint, revokes every matching DeviceBinding, invalidates unused activation codes/challenges and cancels pending preparation. Owner unban clears only the ban policy timestamp. | DB transaction/concurrency, empty/multi-document and already-revoked cases remain unexecuted. |
| Owner recovery-code issue | `backend/app/main.py:733-850` | A document with a recovery fingerprint can receive a new code only after its corresponding GlobalDeviceBan row is unbanned. The activation code stores the required 16-character fingerprint. | Check multiple-device row ambiguity and owner-session expiry; no runtime API test. |
| Server activation and pending grant | `backend/app/main.py:1322-1556`; `models.py`; `schemas.py` | Wrong key is rejected before consuming the code. Correct key creates a revoked pending grant with no token and no PDF preparation. | Backend schema/migration compatibility and concurrent redemption remain unverified. |
| Challenge/token exchange | `backend/app/main.py:1559 onward`; `backend/app/security.py:45-84` | Only the matching pending grant can request a recovery challenge. ECDSA proof-of-possession with the same P-256 key activates the new binding, clears that document's recovery fingerprint and starts preparation; pre-ban rows stay revoked. Server confirmation timestamp supports local retry. | Ensure every protected route remains closed to pending grants; transaction rollback, challenge replay and re-ban races need testing. |
| Android marker/local grant | `SecureBindingStore.kt:208-355`; `DeviceKeyManager.kt:66-107` | Stores server origin + 16-character SHA-256 SPKI fingerprint marker; marker is separate from encrypted grant-list lifetime. Encrypted pending record is written before client challenge. Successful confirmation saves encrypted binding and removes marker in one DataStore edit. | DataStore interruption/corruption, Keystore invalidation, app-data clear/reinstall and local save failure require Gate 3 tests. |
| Android repository + startup | `VaultRepository.kt:228-530`; `RecipientViewModel.kt:150-340, 380-470, 1860 onward` | Marker is checked before Recipient workspace routing. No new signing key is generated while marker exists; unlink/local reset preserve marker and original key. Errors remain installation-wide. | Kotlin compile, coroutine races, no-network startup and full process-death recovery are not verified. |
| Recovery UI | `FolioVaultRoot.kt:1913-2162` | GlobalDeviceBanned state now presents a recovery-code field when the saved marker/key can be verified; otherwise it shows a fail-closed blocked explanation. | Render, font scaling, keyboard/IME, focus, TalkBack and visual acceptance remain outstanding. |

**Identity/security limitation:** the 16-character SPKI fingerprint identifies the original cryptographic key, not a unique physical handset. Existing document recovery locks reject a replacement key for previously affected documents, but the Preferences marker does not survive guaranteed app-data clearing/reinstall and the current app does not send a server-verified Android Key Attestation chain. A physical-device-wide guarantee across reinstall/new key creation therefore remains a release security gap. The backend also cannot independently prove the Android client completed its local encrypted save before asking for the signed challenge; source enforces the ordering in the official client only.

This is a source/read-back trace, not final security acceptance. No build, compile, lint, tests, CI, migration execution, emulator, APK, staging, deployment or physical-device acceptance was performed. At this historical snapshot Gate 2 was in progress and Gate 3 was frozen. This gate status is superseded by the user's 12 December authorization recorded in the latest Master Work Record.

## 12 December 2026 — Mother Theme correction

The user clarified that Liquid Glass is the Mother Theme. The former Light-Mode-only heading is superseded: do not use Light Mode as the visual identity or primary design priority. The active navigation code has been renamed to `LiquidGlassNavigationSurface` / `LiquidGlassNavigationItem`. Current source uses Haze 2.2.0 source-backed Glass for navigation, with neutral reflections and stylized droplet-like specular accents; build/render/performance acceptance remains unverified. Keep Milky Opal, FAV Natural-Scene Gradient and Blue System Core distinct. The separate colour-mode choice is not resolved by this material-system correction.


---

## 12 December 2026 — final source-level route/state/action, adaptive and reference reconciliation

### Authority correction
Liquid Glass is the Mother Theme. The earlier Light-Mode-only heading is superseded and must not be used as the product's material identity. Colour mode is separate. The separate source-board filename/numbering remains provenance only; it does not override the Liquid Glass Mother Theme. FAV, Milky Opal and Blue System Core remain separate.

### Route × state × action closure (source observation)

| Role / route | States represented in active source | User actions and recovery paths | Source location |
|---|---|---|---|
| Welcome / server connection | URL draft, disconnected, health check busy, invalid HTTPS/health error, connected/role choice | Edit server URL, Connect only after health confirmation, change server, enter Owner or Recipient role | FolioVaultRoot.kt — WelcomeVault; OwnerViewModel server settings |
| Owner session / sign-in | Session restoration busy, unauthenticated form, busy sign-in, auth error/status, authenticated document hydration, document-load error | Restore session, sign in, retry document hydration, back to Welcome | FolioVaultRoot.kt — OwnerWorkspace / OwnerSignIn; OwnerViewModel |
| Owner Overview | Document loading/empty/error; folder loading/empty/error; storage busy/error; live folder/document/device inventory | Refresh documents/activity/folders/storage; navigate to Library; inspect actual assignment/device restriction data | OwnerOverview / OwnerFolderInventory; OwnerViewModel; API DTOs |
| Owner Library | PDF picker idle/validation error; sequential upload current-file and batch progress; partial success/failure; reselect failed file; folder loading/empty/error; document loading/empty; activation code reveal/expiry; mutation busy/error/status | Select multiple PDFs, upload sequentially as independent Recipient grants, reselect only failed PDF, clear upload summary, create/rename/delete/move folders, issue folder/document activation codes, enable/disable/delete document, refresh | OwnerLibrary; OwnerViewModel; VaultRepository; folder/document API DTOs |
| Owner Activity | Renewal requests loading/empty/error; notifications loading/empty/error; pending/decided request status | Refresh, approve/decline through confirmation dialog, mark notification read | OwnerActivity; OwnerViewModel |
| Owner Messages | Inbox loading/empty/error; selected timeline; request pending/accepted/rejected; closed/open; blocked/unblocked; busy/error/status; moderation report list/review | Refresh inbox/reports, open/back to conversation, accept/reject Recipient-originated request, send only when accepted and unblocked, close/reopen, block/unblock, dismiss/hide/block report decision with confirmation/review note | OwnerMessages; OwnerViewModel; chat DTOs |
| Owner Security | No bound devices/list; active/revoked/document-banned/global-device-banned states; credential-rotation validation/busy/error; session actions | Revoke binding, separately ban/unban one document, separately ban/unban installation-wide device, reset messaging policy, rotate Owner credential, revoke all sessions/sign out; destructive actions require confirmation | OwnerSecurityScreen; OwnerViewModel |
| Owner Profile | Local-only portrait/default identity, crop zoom/horizontal/vertical state, save/error/status, server session expiry | Pick/crop/save portrait, navigate to Security, sign out; portrait never changes authorization identity | OwnerProfileScreen; OwnerViewModel |
| Recipient bootstrap / recovery | Bootstrapping, BootstrapFailed, NeedsActivation, BoundVault, Revoked, Disabled, GlobalDeviceBanned, LocalRecoveryRequired, LocalGrantDataUnavailable | Header Refresh retries initialization; activate with one-time code; recover local state only through explicit recovery; globally banned device can attempt same-key recovery only when original key/marker is verifiable; no new-key bypass | RecipientWorkspace / RecipientActivation / RecipientLocalRecovery; RecipientViewModel; SecureBindingStore |
| Recipient Library / add grant | Grouped local grant list by returned folderName; empty; per-grant access issue; adding document; expanded details; unlink confirmation | Add another document, open protected PDF, renew device-bound token, expand details, unlink only local encrypted binding after confirmation | RecipientLibrary; RecipientViewModel; VaultRepository |
| Recipient preparation | Server preparation busy with real percent/page counts/stage; preparation error; retry; stop waiting | Stop waiting without claiming to cancel server work; retry preparation; open Reader only after prepared state | RecipientPreparation; RecipientViewModel; preparation DTO |
| Protected Reader | Continuous vertical protected page stream; page loading; page-specific error/retry; global error; zoom and bounded per-page touch pan; privacy veil/paused state; Lamp state; fold posture prompt | Retry individual page, zoom/reset, pinch to zoom, drag to pan when zoomed, vertical stream scroll at 1×, privacy veil close/return, close Reader, Lamp on/off; no Previous/Next or page-jump navigation | FolioProtectedReader; RecipientViewModel; protected-page DTOs |
| Recipient Notifications | Loading/empty/error/list/read/unread | Refresh and mark read | RecipientNotifications; RecipientViewModel |
| Recipient Messages | No grant; loading; no timeline/start request; pending/accepted/rejected request; closed/open; blocked/unblocked; send disabled/enabled; error/status | Select grant, load conversation, create initial request, send only after Owner acceptance and while open/unblocked, close/reopen, block/unblock, report message | RecipientMessages / RecipientChatConversationPane; RecipientViewModel |

This is a source route/state/action reconciliation. It does not establish that remote API responses, races, retries, or accessibility announcements work at runtime. Owner/Recipient public ViewModel inventory remains 41/26; the two lifecycle onCleared overrides are not user actions. The action matrix remains the canonical per-action call-site map.

### Responsive/adaptive source rules

| Available app window / posture | Active source behavior | Qualification |
|---|---|---|
| Compact width <600 dp | Bottom Liquid Glass navigation; content occupies remaining height | Source branch only |
| Medium width 600–839 dp | 132 dp navigation rail | Source branch only |
| Expanded width >=840 dp | 220 dp navigation rail with labels | Source branch only |
| Messaging split pane | Requires width >=700 dp and height >=480 dp; otherwise one-pane list/detail progression | Corrected 12 Dec to avoid cramped short-height landscape/split-screen layouts |
| Vertical separating/book fold | Requires width >=600 dp and height >=520 dp, plus left pane >=160 dp and right pane >=240 dp; navigation and content stay on separate sides | Source geometry only; hinge coordinates not device-verified |
| Horizontal/tabletop fold | Requires width >=480 dp and height >=600 dp, upper task area >=220 dp and lower navigation area >=64 dp; unusual geometry uses a reversed safe-pane fallback | Source geometry only |
| Separating hinge with unusable segments | Explicit Adjust the foldable posture state; no interactive content intentionally drawn through the hinge | Source geometry only |
| Short-height / IME | Welcome pairs weighted vertical scroll with imePadding/adjustResize; auth/activation/preparation use ScrollableCenteredColumn; profile scrolls; main information lists use LazyColumn | Runtime reachability still unverified |

The compact/medium/expanded thresholds align with Android's current app-window width classes (<600, 600–839, >=840 dp). The implementation also considers app-window height and fold posture rather than device-name checks. This is not a claim that every large/desktop class (1200/1600 dp) has a separate composition; expanded navigation remains the current branch for >=840 dp.

### Accessibility and motion source review

- Most content typography uses Compose sp units, so it inherits system font scaling; no custom fontScale clamp or override was found in the audited Root, Reader, Profile and Security files. This is a source fact only. No 1.5×/2× rendering or clipping check has been performed.
- Navigation items have an explicit 48 dp minimum height; profile Security row has a 48 dp minimum; custom conversation rows use at least 56 dp; standard Material buttons/IconButtons retain framework minimum interactive sizing. No full pointer/keyboard target audit is claimed.
- Owner Security credential rotation has an explicit IME Next focus handoff to the new passphrase. Owner Library has a focus handoff from Recipient label to Private note; the note remains multiline. Global hardware-keyboard traversal and focus restoration remain unverified.
- Root, Profile, Security and Reader expose headings, named controls and polite live-region status/error announcements at key state boundaries. This does not establish complete TalkBack traversal or that every dynamic label is announced correctly.
- Existing source-token contrast calculations apply to declared solid semantic surfaces only. They do not measure the actual FAV photograph + gradient + Liquid Glass composite; composite contrast remains unaccepted.
- Route transition, vault camera/door and Reader Lamp source paths check Android's animator-enabled state. The vault reveal now skips its fixed pre/post waits when system animations are disabled. Owner/Recipient chat auto-scroll now uses immediate scrollToItem when animations are disabled. This is system-animation handling, not proof of a complete accessibility motion preference or runtime reduced-motion acceptance.

### 29-image ZIP reference → active source mapping

The table below uses the canonical ZIP member order from refimg.zip. It is distinct from the separate user-supplied board's numbering.

| ZIP image | Active FolioVault source mapping | Application boundary |
|---|---|---|
| 01 | FolioDigitalVault3D.kt | Separate Milky Opal vault shell |
| 02 | FolioDigitalVault3D.kt | Cyber-forensic chamber depth, not copied dark palette |
| 03 | FolioDigitalVault3D.kt | Bright circular chamber / portal geometry |
| 04 | FolioDigitalVault3D.kt | Blue System Core only |
| 05 | WelcomeVault + FolioDigitalVault3D.kt | Distant-to-near vault approach |
| 06 | FolioDigitalVault3D.kt | Camera corridor / vanishing-point depth |
| 07 | OwnerSecurityScreen.kt + security iconography | Security motif, not a repeated decorative badge |
| 08 | FolioDigitalVault3D.kt | Server/data-centre geometry around the core |
| 09 — RefImg/fav.jpeg | FolioNaturalAtmosphere.kt + PageThemeAtmosphere in FolioVaultRoot.kt | FAV rainforest + localized scene-matched gradient; not Milky Opal and not a production asset |
| 10 | FolioDigitalVault3D.kt | Radial iris/aperture door |
| 11 | FolioDigitalVault3D.kt + FolioNaturalAtmosphere.kt | Airy transition/corridor material cues |
| 12 | OwnerOverview() | Dashboard information hierarchy |
| 13 | OwnerOverview(), OwnerActivity(), OwnerMessages() | Separate overview/activity/message groups; no fabricated analytics |
| 14 | OwnerLibrary(), OwnerFolderInventory(), RecipientLibrary() | Document rows, folders and actual grant metadata |
| 15 | FolioProtectedReader.kt | Supported zoom (controls + pinch), bounded page pan (when zoomed), Lamp and break controls; no unsupported Night/Parchment modes |
| 16 | OwnerProfileScreen.kt | Local identity/profile/crop; no social metrics/share feature |
| 17 | WelcomeVault() + AdaptiveWorkspaceNavigation() + LiquidGlassNavigationSurface() | Nature-backed functional navigation |
| 18 | AdaptiveWorkspaceNavigation(), OwnerMessages(), RecipientMessages() | Expanded/tablet pane organization |
| 19 | LiquidGlassNavigationSurface() + LiquidGlassNavigationItem() | Contextual floating navigation/control composition |
| 20 | OwnerSignIn() + RecipientActivation() | Authentication form composition; no unrelated fields |
| 21 | WelcomeVault() + FolioVaultAuthorizedReveal() | Identity reveal/action composition; not ZIP image 16 |
| 22 | OwnerActivity() | Renewal timeline grouping from real timestamps |
| 23 | OwnerSignIn() + RecipientActivation() | Alternate forest-auth reference |
| 24 | WelcomeVault() | Calm hero/action composition |
| 25 | FolioProtectedReader.kt | Supported quick controls only; Reader remains matte/photo-free |
| 26 | AdaptiveWorkspaceNavigation() + FolioProtectedReader.kt | Compact/contextual controls; no unrelated system actions |
| 27 | OwnerLibrary() + OwnerFolderInventory() | Document/detail hierarchy; no travel site or photo-backed PDF |
| 28 | OwnerMessages(), RecipientMessages(), OwnerActivity() | Server-backed conversation/report/notification states |
| 29 | RecipientPreparation() + FolioProtectedReader.kt | Real preparation/page status only; no music/audio feature |

The separate user board's authentication IDs remain board-scoped and must not be interpreted as ZIP indexes. The canonical FAV identity is the exact member path RefImg/fav.jpeg; older numeric references that call it 19 are superseded by the actual ZIP-order reconciliation. The ZIP contains design references only; source mapping is not rendered visual acceptance or production-image licensing approval.

### Zero-reuse boundary

A current recursive branch-tree query confirms the rejected legacy presentation package app/src/main/java/com/example/ui/experience/ is absent. The new presentation path is under app/src/main/java/com/example/foliovault/ (Root, Theme, Liquid Glass navigation, vault, atmosphere, posture, Profile, Security and Reader). Existing com.example.ui.viewmodel, repository/API contracts, data models, Keystore/device-binding, encryption and security code are retained only as functional/backend contracts. This is a source-tree observation, not a proof of every visual pixel's origin; final zero-reuse acceptance still requires rendered comparison against the actual user references.

### Verification boundary

Everything in this 12 December section is source/tree/document inspection. No Gradle build/compile, lint, unit/Robolectric/UI/instrumentation test, CI job, APK, emulator screenshot, TalkBack session, 1.5×/2× font rendering, GPU/frame-time profile, migration, deployment or physical-device test was run. At this historical snapshot Gate 2 source completion was still in progress and Gate 3 awaited user approval. The user's explicit 12 December authorization supersedes that freeze; the remaining acceptance work is now active.


## 12 December 2026 — large-text action-group source adaptation

Following the static 1.5×/2× typography review, multi-action rows that could become horizontally cramped now switch to full-width vertical action groups when the available content width is compact or Compose fontScale is >=1.5:

- Owner Library folder actions (issue codes / rename / delete), document actions (enable state / new code / details), and Library refresh controls.
- Owner Security per-device revoke / document-ban / global-ban actions.
- Recipient Library open-PDF / renew actions.
- Owner Messenger moderation actions, conversation close/block actions, pending request accept/decline actions and inbox/report header actions.
- Recipient Messenger close/block actions.

The Reader already uses a compact toolbar below 600 dp and splits its five controls into two rows when width is below 264 dp. The added responsive groups preserve action labels and callbacks; they do not claim a successful 1.5×/2× render. All sizes remain Compose sp, and the source uses the current fontScale rather than clamping it.

Source commits in this pass:
- 940debdef275f6a3361c7f2d2bf2f2dfe5b4a1c1 — Owner Library folder/document action groups.
- 6a727a279c9e9aa8314faf08278e8dafed1d765f — Owner Security per-device actions.
- ab98d174fc63c7b00c1d880fd6621e08b5d28ad3 — Recipient Library action group.
- b70fae2c71046824b473528f8387ab7d9409dd74 — Owner/Recipient Messenger action groups.
- 58a78c62e258c79fc7a9f4c5c720ea2f73829614 — Owner Library refresh and Messenger header actions.

No build, preview, screenshot, 1.5×/2× font rendering, accessibility test, TalkBack, keyboard traversal, lint, CI or APK was run. The responsive branches are source changes only; clipping and interaction must be checked after the authorized Gate 3.


## 12 December 2026 — Liquid Glass material implementation status

Haze 2.2.0 core and Glass dependencies are now declared. The Root's HazeState captures only the atmosphere/photo/route-gradient background. LiquidGlassNavigationSurface consumes HazeInput.Sources with ClearWhenUnavailable, GlassStyle.regular and HazePerformanceMode.Default. The Android 17 native Backdrop path remains disabled because Haze documents it as experimental. Content cards, message bodies, report rows and Recipient grant rows use StableSurface; the protected Reader remains photo-free and matte. API 24–30 may use scrim fallback; API 31–32 may use approximate blur; API 33+ supports the full Glass path. These are documented library fallbacks, not verified device results. No compile, screenshot, GPU or frame-time check was run.


## 12 December 2026 — Owner Security persistent global-ban inventory

Owner Security now includes two distinct sources of global-ban information:

1. **Bound-device actions** — revoke a grant, ban/unban one document, or set/clear a global signing-key ban using a currently listed DeviceBinding.
2. **Installation-wide ban inventory** — a separate authenticated endpoint lists active GlobalDeviceBan rows by fingerprint, reason, timestamp and count of documents still locked to that fingerprint. The Owner can clear the policy by fingerprint even when the original document and binding rows have been deleted.

The new UI path is:
- OwnerSecurityScreen entry refreshes the global-ban inventory.
- The inventory has independent loading, empty, error and manual-refresh states.
- Each active fingerprint opens a confirmation dialog that explains old grants remain revoked and fresh activation codes are required for future sharing.
- The fingerprint-level unban result refreshes the inventory and document/device summaries.
- Owner ViewModel clears this inventory on sign-out, all-session revocation, session expiry and server-origin change. Late responses are ignored when the Owner session/server snapshot no longer matches.

Source contract:
- `GET /api/v1/owner/device-key-bans` — Owner-authenticated active ban inventory (bounded to the newest 200 records).
- `POST /api/v1/owner/device-key-bans/{fingerprint}/unban` — validates a 16-character hexadecimal SPKI fingerprint, serializes with same-key activation/auth through the PostgreSQL advisory lock and clears only the active ban row. It does not reactivate old grants or clear document recovery locks.

The Recipient local marker can now also be reconciled by a fresh ordinary activation after Owner unban: the original Keystore key remains mandatory while the marker exists, the server must accept the new activation after its ban check, and encrypted binding persistence + marker removal occur atomically. Key-bound recovery flows remain unchanged.

This is a source-level screen/API reconciliation only. No API call, build, screenshot, runtime session test, DB or concurrency test was run.


## 12 December 2026 — renewal cancellation explanation

Owner Activity's renewal-status presentation now maps the server `cancelled` status to the explicit explanation **“Cancelled because the device was globally blocked”**. This is separate from:
- Pending Owner decision.
- Approved.
- Declined by Owner.
- Expired before Owner decision.

Only pending items show Approve/Decline actions. This prevents the security-policy cancellation from appearing to be a normal Owner decline or an unexplained raw enum. The UI uses the mapped status as its accessibility state description as well.

Source commit: `90de3be3e717db90e877420ec2fcaca47d8e051b`.

Static source update only; no rendering, TalkBack, backend API or runtime test was run.


## 12 December 2026 — Recipient Library and Messenger stale-grant tombstones

After global-ban recovery, a prior local grant may remain in encrypted DataStore even though the server permanently revoked that grant during the ban. The client now preserves this distinction explicitly:

- A new default-false `PersistedDeviceBinding.isGlobalBanRevoked` flag is backward-compatible with older encrypted JSON records.
- The installation-wide marker is written first; matching local bindings (same server origin and signing-key fingerprint) are then best-effort re-encrypted with the revoked flag. If local metadata cannot be read/re-encrypted, the marker remains authoritative and the installation remains blocked.
- Old Library items remain visible for traceability and local unlink, but show a clear message that unban does not restore the document. Open PDF and Renew are disabled.
- Recipient Messages selectors and list/detail panes use only bindings not flagged as globally revoked. Recipient Notifications refresh/read requests likewise use only active local bindings.
- A newly issued activation code creates/replaces that document's binding with the default active state. During global-ban finalization, the newly persisted binding is explicitly marked not revoked while all other old grants retain their tombstone.
- This is separate from `isGlobalBanRecoveryPending`, which continues to mean a server-confirmed same-key recovery flow is not yet complete.

This corrects the previous mismatch between “installation ban cleared” and “old document grants remain revoked.” No runtime tests or device acceptance were run.


## 12 December 2026 — user authorization supersedes the historical verification freeze

The "Verification freeze" section above records the original UI-first staging decision and remains historical governance evidence. It is **superseded for the current continuation** by the user's explicit 12 December 2026 instruction to resume and complete the remaining work, including Gate 3 UI acceptance and Gate 5 build/test/CI/APK validation. The freeze is no longer active.

Current work must continue from the live PR #8 head and the Master Work Record. Android/backend verification is authorized; no test result is accepted until the run for the exact current head has completed and logs/artifacts are inspected.

**Active composition correction:** the running Android app is hosted by `MainActivity`, which instantiates the real repository, Android Keystore manager, encrypted binding store, ViewModels, RAM-only token vault and privacy lifecycle handling, then renders `com.example.foliovault.presentation.FolioVaultRoot`. That root directly composes Welcome, Owner and Recipient routes, the 3D SceneView vault, Haze-backed Liquid Glass navigation, natural atmosphere and protected Reader. The deleted/retired `com.example.ui.experience` presentation package is not the active root; do not restore its old UI tests or use it as the visual acceptance target.

**Material correction:** Liquid Glass is the Mother Theme. The active navigation surface uses Haze 2.2.0 `GlassStyle.regular` with source-backed sampling, size-responsive depth and edge refraction on the full Glass renderer; fallback paths may approximate or omit optical components. It uses only the explicitly scoped atmosphere/photo/gradient source with `ClearWhenUnavailable`; Android 17 native `Backdrop` is not enabled. Renderer selection, visible optics, rendered fidelity and performance remain to be assessed on device. Milky Opal, FAV Natural-Scene Gradient, natural photography and Blue System Core remain separate systems. A semantic light color scheme is not the Mother Theme.

Current outstanding screen acceptance remains: rendered reference comparison across the 29-image map; exact FAV crop/gradient/contrast; Owner/Recipient routes and interaction states; fold/book/tabletop/landscape/split-screen; 1.5×/2× typography; TalkBack, keyboard/focus and touch targets; reduced motion/transparency; Reader privacy/matte page fidelity; 3D frame pacing/memory; lower-end hardware. CI source screenshots alone do not replace this acceptance.

PR #8 must remain open/draft/unmerged. Production deployment, database migration, secret edits, destructive storage changes and paid resources remain unauthorized. Gate 4 staging evidence, Gate 6 independent security assessment, release-signing identity and physical-device acceptance remain separate follow-on gates.
