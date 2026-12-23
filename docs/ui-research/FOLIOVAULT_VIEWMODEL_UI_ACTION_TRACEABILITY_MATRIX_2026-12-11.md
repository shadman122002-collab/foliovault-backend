# FolioVault — Owner/Recipient ViewModel-to-UI Action Traceability Matrix
**Date:** 11 December 2026 (Asia/Dhaka)  
**Repository:** `shadman122007/foliovault-backend`  
**Branch:** `work/folio-ui-source-completion-20261209`  
**Scope:** Static source inspection of active Android presentation, ViewModels, repository and Retrofit API declarations. This is not a compiled or runtime acceptance record.

## 1. Method inventory result

The active `OwnerViewModel` exposes 41 public action methods and the active `RecipientViewModel` exposes 26. Every public action method in the current source has at least one matching call site in the active UI or Activity lifecycle after the cleanup recorded below. Private implementation helpers such as `requestViewerPage`, chat-operation launchers and cancellation/cache helpers are intentionally internal. No previous UI package was used as a source for this matrix.

The same-named `sendChatMessage` and `manageChatConversation` methods are role-separated: Owner composables receive `OwnerViewModel`, Recipient composables receive `RecipientViewModel`. Their repository calls and API contracts differ. No cross-role call site was found in the inspected active presentation files.

## 2. Owner action matrix

| ViewModel action | Active UI / lifecycle call site | Repository and API contract | Observable state / behaviour |
|---|---|---|---|
| `updatePassphrase`, `signIn` | Owner sign-in form and unlock button in `FolioVaultRoot.kt` | `ownerLogin` → `POST /api/v1/owner/auth/login` | Passphrase input; busy/error/status; authenticated flag; session expiry and credential version; successful sign-in starts document hydration. |
| `refreshDocuments` | Owner workspace entry for a restored session; workspace refresh; document-load retry | `ownerListDocuments` → `GET /api/v1/owner/documents` | Loaded/loading/error/document list; on success it also starts folder and storage-inventory refresh. |
| `updateServerUrlDraft`, `connectToServer`, `reopenServerSettings` | Welcome server-origin field, URI Go/Connect action and Change server URL action | `connectToServer` calls the repository health contract → `GET /api/v1/health`; URL validation/persistence lives in the repository/ViewModel | Role selection remains withheld until health confirmation; busy/error state is shown and announced; existing Recipient grants retain their own bound server origin. |
| `uploadPdfBatch` | Owner Library multi-select upload action | Sequential `ownerUploadPdf` calls → multipart `POST /api/v1/owner/documents` (one document/grant per PDF) | Per-file and aggregate progress, current file, completion count, failed file, stage, error/status; successful prior files are not repeated after a failed file. |
| `clearUploadBatchResult` | Owner Library upload-result dismissal/reset | Local ViewModel state only | Clears progress/result fields and upload banners. |
| `generateActivationCode`, `dismissGeneratedCode` | Overview document action; Library document action; generated-code reveal close | `ownerGenerateActivationCode` → `POST /api/v1/owner/documents/{documentId}/activation-code` | One-time code, expiry, error/status; dismiss clears transient code state. Clipboard feedback has polite live-region semantics. |
| `refreshFolders` | Owner Overview/Library entry, Library refresh and workspace reload | `ownerListFolders` → `GET /api/v1/owner/folders` | Folder list, busy state and folder-load error. |
| `refreshStorageInventory` | Owner Overview entry and storage-use refresh control | `ownerStorageInventory` → `GET /api/v1/owner/storage/inventory` | Inventory, busy/error and measured bytes; busy state disables the control and displays “Refreshing storage use”; errors are visibly announced. |
| `createFolder` | Owner Library folder-creation dialog | `ownerCreateFolder` → `POST /api/v1/owner/folders` | Folder busy/error/status and refreshed folder/document state. |
| `renameFolder` | Owner Library folder-rename dialog | `ownerRenameFolder` → `PATCH /api/v1/owner/folders/{folderId}` | Folder busy/error/status. |
| `deleteFolder` | Owner Library folder-delete confirmation | `ownerDeleteFolder` → `DELETE /api/v1/owner/folders/{folderId}` | Folder busy/error/status; source contract preserves PDFs when a folder is deleted. |
| `moveDocumentToFolder` | Owner Library move-document dialog | `ownerMoveDocumentToFolder` → `PATCH /api/v1/owner/documents/{documentId}/folder` | Folder busy/error/status and refreshed document state. |
| `issueFolderActivationCodes`, `dismissFolderAssignment` | Owner Library folder-assignment action and assignment-code reveal close | `ownerIssueFolderActivationCodes` → `POST /api/v1/owner/folders/{folderId}/activation-codes` | Per-document one-time assignment codes/expiry and transient reveal state; dismissal clears it. |
| `deleteDocument` | Owner Library permanent-delete confirmation | `ownerDeleteDocument` → `DELETE /api/v1/owner/documents/{documentId}` | Busy/error/status, clears relevant code reveals and refreshes documents. |
| `toggleDocumentEnabled` | Owner Library document access control | `ownerToggleDocumentAccess` → `PATCH /api/v1/owner/documents/{documentId}` | Busy/error/status and refreshed document state. |
| `revokeDevice` | Owner Security device-action confirmation | `ownerRevokeDevice` → `POST /api/v1/owner/devices/{deviceId}/revoke` | Shared Owner busy/error/status and refreshed device summaries. |
| `setDocumentGrantBanned` | Owner Security document-ban confirmation | `ownerSetDocumentGrantBan` → `POST .../document-ban` or `POST .../document-unban` | Per-document ban state remains distinct from global device state; error/status and refreshed summaries. |
| `setGlobalDeviceBanned` | Owner Security global-device-ban confirmation | `ownerSetGlobalDeviceBan` → `POST .../global-ban` or `POST .../global-unban` | App/device-wide scope remains distinct; error/status and refreshed summaries. |
| `updateRotationCurrentPassphrase`, `updateRotationNewPassphrase` | Owner Security credential-rotation fields | Local ViewModel state only | RAM-only credential fields and secure-window predicate; no persistence. |
| `clearCredentialRotationInputs` | Owner Security `DisposableEffect` disposal | Local ViewModel state only | Clears both credential buffers when leaving the Security screen. |
| `rotateCredential` | Owner Security credential-rotation button | `ownerRotateCredential` → `POST /api/v1/owner/auth/rotate` | Busy/error/status, updated credential version/session expiry; clears rotation inputs. |
| `revokeAllSessions` | Owner Security session confirmation | `ownerRevokeAllSessions` → `POST /api/v1/owner/auth/revoke-sessions` | Revokes sessions and clears local Owner authenticated state; sign-in required again. |
| `signOut` | Owner Profile sign-out and Owner Security sign-out confirmation | `ownerLogout` → `POST /api/v1/owner/auth/logout` when a token is present; local token is cleared independently | Clears Owner session and sensitive state; visible error/status remains in Owner surfaces. |
| `refreshActivity` | Owner Overview/Activity entry and toolbar refresh | `ownerListRenewalRequests` → `GET /api/v1/owner/renewal-requests`; `ownerNotifications` → `GET /api/v1/owner/notifications` | Independent renewal/notification loading and error state. |
| `decideRenewal` | Owner Activity approve/deny action and confirmation | `ownerDecideRenewal` → `POST .../renewal-requests/{requestId}/approve` or `/deny` | Activity busy/error/status; refreshes activity and documents after success. |
| `markActivityNotificationRead` | Owner Activity notification read action | `ownerMarkNotificationRead` → `POST .../notifications/{notificationId}/read` | Activity busy/error and updated notification read state. |
| `refreshChatInbox` | Owner Messages entry and active Messages refresh | `ownerChatInbox` → `GET /api/v1/owner/chat/conversations` | Chat busy/error and conversation list. |
| `openChatConversation`, `clearSelectedChat` | Owner Messages conversation selection and back/clear action | `ownerChatTimeline` → `GET /api/v1/owner/chat/conversations/{conversationId}`; clearing is local/cancels outstanding operation | Selected conversation/timeline, busy/error/status. |
| `decideChatRequest` | Owner Messages Accept/Decline action on a Recipient-originated pending request | `ownerAcceptChatRequest` or `ownerRejectChatRequest` → `POST .../requests/{requestId}/accept` or `/reject` | Request decision and refreshed timeline/inbox; send remains unavailable until acceptance. |
| `sendChatMessage` | Owner Messages composer/send action (OwnerViewModel-typed path) | `ownerSendChatMessage` → `POST /api/v1/owner/chat/conversations/{conversationId}/messages` | Busy/error/status and appended message/timeline. |
| `refreshChatReports` | Owner Messages entry and report-queue refresh | `ownerChatReports` → `GET /api/v1/owner/chat/reports?status_filter=open` (filter can vary) | Report busy/error and report queue. |
| `reviewChatReport` | Owner Messages report-review dialog | `ownerReviewChatReport` → `POST /api/v1/owner/chat/reports/{reportId}/review` | Report busy/error/status and refreshed report/conversation state. |
| `manageChatConversation` | Owner Messages close/reopen/block/unblock controls | `ownerChatLifecycle` → `POST /api/v1/owner/chat/conversations/{conversationId}/{action}` | Chat busy/error/status and updated conversation timeline/inbox. |
| `resetDeviceChatPolicy` | Owner Security messaging-policy reset confirmation | `ownerResetDevicePolicy` → `POST /api/v1/owner/devices/{deviceId}/policy-reset` | Chat busy/error/status; this is moderation-policy reset, not a document ban or global device ban. |

## 3. Recipient action matrix

| ViewModel action | Active UI / lifecycle call site | Repository and API contract | Observable state / behaviour |
|---|---|---|---|
| `updateServerUrl` | Welcome health-confirmed connection callback from `connectToServer` | Local Recipient ViewModel state only | Updates the endpoint used for a new activation; existing persisted grants continue to use their own issuing server origin. |
| `initialize` | Called once by `RecipientViewModel.init`; explicit Recipient toolbar refresh button is the manual retry | Local `loadSavedServerUrl` and `loadBindings` | Bootstrapping/bindings/NeedsActivation/BoundVault/BootstrapFailed/LocalRecoveryRequired. The redundant Root-level `LaunchedEffect(Unit)` call was removed to avoid a second initialization trigger. |
| `updateActivationCode` | Recipient activation code field | Local ViewModel state only | Normalized activation input and error clearing. |
| `addAnotherDocument`, `cancelAddingDocument` | Recipient add-grant flow controls | Local ViewModel state only | Add-document mode and activation form state. |
| `activateDevice` | Recipient activation submit | `activateDevice` → `POST /api/v1/activate`; local bindings reloaded after success | Busy/error/status, binding list, screen-state transition and transient activation reveal. |
| `completeActivationReveal` | Authorized vault reveal completion callback | Local ViewModel state only | Clears one-time reveal text/pending flag. |
| `resetUnrecoverableLocalVault` | Explicit destructive confirmation in the Recipient Local Recovery screen | Local-only repository/store/key-manager reset; no server revoke endpoint is called | Writes a durable recovery-pending marker before deleting encrypted local binding metadata and this installation's device signing/AES aliases; clears that marker only after all local cleanup succeeds. An interrupted reset is detected before startup can route to activation. Owner must revoke old server-side device grants and issue fresh activation codes. This screen also covers locally corrupted/unverifiable binding data; it is not an automatic repair. |
| `renewTokenManually` | BoundVault grant renewal action | `renewAccessToken` → `POST /api/v1/auth/challenge` then `POST /api/v1/auth/token` | Busy/error/status, token and binding state refreshed. |
| `openProtectedDocument` | BoundVault document open action | `refreshDocumentMeta` → `GET /api/v1/documents/{documentId}`; preparation status → `GET /api/v1/documents/{documentId}/preparation`; protected-page fetch uses signed HTTP GET `/api/v1/documents/{documentId}/pages/{page}` | Preparation percentage, prepared/total pages, stage/error; once prepared, opens the continuous reader and requests initial page. |
| `cancelPreparationWait` | Preparation screen “Stop waiting” control | Local coroutine cancellation; server preparation is not claimed cancelled | Stops local polling only; prepared server state can be checked later. |
| `retryProtectedDocumentPreparation` | Preparation screen retry action | `retryDocumentPreparation` → `POST /api/v1/documents/{documentId}/preparation/retry`, then resumes preparation polling | Busy, progress, stage and error. |
| `markViewerPageVisible` | Continuous Reader page-item visibility callback | Internally invokes the private page-fetch worker; signed GET for protected page image | Current page/bitmap/loading/errors plus bounded look-ahead for pages +1 and +2. No page-jump API is exposed. |
| `retryViewerPage` | Per-page Reader error retry control | Internally invokes private page-fetch worker | Retries only the selected page and preserves other page states. |
| `onViewerPausedOrBackgrounded` | MainActivity focus loss and Lifecycle `ON_PAUSE` | Local lifecycle security action | Cancels fetches, activates privacy veil, drops page bitmaps and purges RAM page cache. |
| `onViewerResumed` | MainActivity focus gain and Lifecycle `ON_RESUME` | Local lifecycle restoration | Removes veil and refetches the current page if absent. |
| `closeProtectedViewer` | Reader close/back control | Local lifecycle cleanup | Cancels page fetches, closes viewer and purges bitmap cache. |
| `unlinkDevice` | Recipient bound-grant unlink action | Local secure binding/token removal; no claim of Owner-side server revocation | Removes only the selected local grant; signing key deleted only when no local grants remain. |
| `refreshNotifications` | Recipient Notifications tab entry and refresh control | Device-PoP-signed `GET /api/v1/documents/{documentId}/notifications` | Notifications busy/error, current binding key and list. |
| `markNotificationRead` | Recipient notification read action | Device-PoP-signed `POST /api/v1/documents/{documentId}/notifications/{notificationId}/read` | Busy/error and updated read state. |
| `loadChatTimeline` | Recipient Messages entry/re-entry | Device-PoP-signed `GET /api/v1/documents/{documentId}/chat` | Chat busy/error/status and timeline. |
| `startChatRequest` | Recipient opening-message/request action | Device-PoP-signed `POST /api/v1/documents/{documentId}/chat/requests` | Recipient-created request and refreshed timeline. Owner decides; Recipient cannot accept/reject. |
| `sendChatMessage` | Recipient Messages composer/send action (RecipientViewModel-typed path) | Device-PoP-signed `POST /api/v1/documents/{documentId}/chat/messages` | Busy/error/status and appended messages; gated by accepted conversation. |
| `reportChatMessage` | Recipient Messages report action/dialog | Device-PoP-signed `POST /api/v1/documents/{documentId}/chat/reports` | Busy/error/status. |
| `manageChatConversation` | Recipient Messages close/reopen/block/unblock controls | Device-PoP-signed `POST /api/v1/documents/{documentId}/chat/{action}` | Busy/error/status and refreshed timeline. The same-named Owner action uses a separate OwnerViewModel and Owner endpoint. |
| `clearChatState` | Recipient conversation clear/switch/unselect | Local state and operation cleanup | Clears selected binding/timeline and outstanding operation state. |

## 4. Source clean-up performed to make the public action surface truthful

The following methods had no active call site, duplicated an active method, or contradicted the continuous-reader interface. They were removed or narrowed on this branch:

- Removed Owner `setSensitiveCredentialInputPresent`: no active caller; sensitive-input state is already derived by the credential fields and consumed by MainActivity.
- Removed Owner single-file `uploadPdf` wrapper: the active `uploadPdfBatch` supports a single selected file as a one-item batch, preserving one-PDF-per-grant behaviour.
- Removed Recipient `consumeActivationReveal`: duplicate of active `completeActivationReveal`.
- Removed Recipient `navigateToPage`: unused page-jump wrapper, incompatible with the continuous vertical reader as the only supported navigation model.
- Removed Recipient `retryCurrentPage`: duplicate alias; the UI correctly calls page-specific `retryViewerPage(pageNumber)`.
- Changed `requestViewerPage` to private: internal page fetch/prefetch worker, not a presentation action.
- Removed duplicate Root `LaunchedEffect(Unit) { recipient.initialize() }`; RecipientViewModel initialization is now the single automatic startup owner. Explicit toolbar refresh remains.

## 5. State-visibility and lifecycle corrections

- Restored Owner session: `OwnerViewModel.init` can restore an authenticated session before document records are loaded. OwnerWorkspace now requests document hydration once on entry when needed. The initial folder/storage requests are not duplicated while document hydration is in progress; `refreshDocuments` already chains them after success.
- Owner refresh is tab-aware to avoid issuing redundant requests: Messages refreshes inbox/reports, Activity refreshes activity, Overview refreshes documents/activity, and other destinations refresh documents.
- Owner sign-in is disabled at the ViewModel boundary while session restoration is active. OwnerWorkspace also shows an explicit “Restoring your secure Owner session” loading state before exposing the sign-in form.
- Owner health-check and storage-inventory errors are now visible as polite live-region messages. Storage refresh shows an in-progress indicator and disables its button while busy.
- Recipient preparation already shows both percentage and prepared/total pages using the actual `preparedPages` and `totalPages` fields, plus stage/error and stop/retry actions.
- Security actions have explicit confirm/cancel dialogs, and Owner Security error/status banners are polite live regions. Owner Profile local image-picker/crop/save/remove error and success messages are also polite live regions.
- MainActivity focus/lifecycle callbacks drive Reader privacy-veil and RAM purge behaviour. Reader exposes visible-page callbacks, per-page loading/errors/retry, zoom controls and close.
- Screen state branches include Bootstrapping, BootstrapFailed, NeedsActivation, BoundVault, GlobalDeviceBanned, LocalRecoveryRequired (missing/unusable key) and LocalGrantDataUnavailable (corrupt/unverifiable encrypted records); legacy Revoked/Disabled sealed-state types remain as model compatibility, not as a second UI implementation.

## 6. State intentionally internal or not displayed directly

The following values are not independent UI actions and are retained for implementation/control flow rather than being treated as orphaned features: selected server origin (a Welcome-level application connection setting shared by Owner operations and new Recipient activations, not a per-grant URL editor); Owner credential version (session metadata); Recipient active-token device IDs and token expiry maps (grant/token policy data); notification binding key (refresh deduplication); private page-fetch worker and cache/job maps. The static UI-use scan is not a substitute for semantic or runtime accessibility testing.

## 7. Verification boundary and remaining Gate 2 work

This is a static call-site and contract trace from the named source files. No Gradle build/compile, lint, backend tests, unit/Robolectric/UI/instrumentation tests, CI workflow, APK, emulator render, screenshot comparison, TalkBack session, GPU profile, migration, deployment or physical-device test was performed. The existing verification freeze remains active until the entire UI source milestone is completed.

Remaining work after this matrix: continue the screen-by-screen adaptive/accessibility audit (compact-height, landscape and fold/tabletop postures, large font scale, IME/focus traversal, 48 dp interaction targets, TalkBack labels/state semantics, contrast over real photo/gradient backgrounds and reduced motion); reconcile the full 29-image reference map to actual active composables; complete source-level material/visual calibration. Rendered/runtime acceptance and all verification gates remain closed.


## 8. Authentication keyboard and screen-reader action semantics

- Owner passphrase and Recipient activation inputs expose the IME Done action and call the same ViewModel method as the visible submit button. Authentication/activation guards stay in the ViewModel; this does not create a parallel validation path.
- Role cards expose Button role. Workspace navigation destinations expose Tab role and selected state, while avoiding duplicate icon/text announcements. Owner Profile's Security row exposes Button role and a 48 dp minimum height.
- Reader controls expose named IconButtons; the zoom slider exposes a state description; current page uses a polite live region; protected page/loading items have page-specific descriptions.
- Hardware-keyboard focus traversal and TalkBack order/announcement are not proven by source alone and remain runtime checks.


## 9. Additional interactive-list and credential keyboard semantics

- Wide-window Owner conversation-list rows and Recipient document-conversation rows are actionable selectors. Each is now at least 56 dp high and exposes Button role, selected state and a state description to assistive technology.
- Owner credential rotation uses IME Next on the current-passphrase field and IME Done on the new-passphrase field; Done invokes the same `rotateCredential()` action as the visible button.
- Owner document access Switch exposes a title-specific content description and Enabled/Disabled state. Profile Security navigation has Button semantics and a 48 dp minimum height. Role selection and workspace tabs have explicit Button/Tab roles; tabs expose selected state.
- Confirmation workflows use Material AlertDialogs with explicit Confirm/Cancel actions for destructive/reversible Owner operations and Recipient local unlink.
- Reader IconButtons are labelled; zoom exposes its state, page count/errors announce politely, and page loading/content have page-specific descriptions.
- The custom wide-screen conversation row roles were added in commit `37a1895f38860b74e4a093b91f33104f7c38e7ef`; credential rotation IME actions were added in `bdca1cfac16b6f81280e1bf8fbcdcade6565ccf3`.
- Runtime TalkBack order, focus traversal and target-size rendering remain unverified.


## 10. Remaining accessibility and responsive behaviour source checks

- Owner folder creation and rename inputs expose IME Done and call the same guarded ViewModel method as their buttons. Rename Save is disabled for blank names and while folder actions are busy.
- Reader toolbar uses a compact two-row form below 600 dp; at <264 dp, five controls are split into a 3+2 arrangement. At >=600 dp, the full toolbar stays in one row. Its named actions and state behavior are preserved.
- Root route transition now snaps when Android animator scale is disabled. Vault approach/opening and Lamp animations also check the platform animator setting; Compose transitions/press sheen use Compose animation scale.
- Primary screen titles and dynamic Reader document title expose heading semantics. EmptyState titles are headings; InlineNotice is a polite live region. MainActivity's lifecycle/focus callbacks continue to hide and purge protected Reader state on background/focus loss.
- No explicit FocusRequester order is authored. Runtime keyboard traversal, 2.0× font scale, TalkBack, focus changes while dialogs are open and narrow Reader screenshots remain unverified.


## 11. Reader fold fallback and safe back navigation

- Reader invokes `rememberFolioWindowPosture()` and places protected content entirely in one usable display segment; vertical Book chooses the wider pane and horizontal Tabletop chooses the taller pane.
- Fold geometry is clamped to the Reader container; when a pane is too small, the in-pane Close Reader button and System Back call the existing `RecipientViewModel.closeProtectedViewer()` action.
- The Reader's outer Recipient header and duplicate safe insets are suppressed while the Reader is open; Reader applies its own system-bar insets.
- This is a source call-site/geometry correction, not a tested hardware-back or foldable-device interaction.


## 12. Messenger bubble presentation and Welcome server-origin selection

- Owner and Recipient message timelines use the shared `MessengerMessageBubble` presentation function. Messages from the current role align right and peers left; Recipient report action remains available; current-role name is “You”. No new ViewModel/API action was introduced.
- The earlier fixed-server finding is superseded. The active `WelcomeVault` now exposes an editable HTTPS server-origin field, an explicit **Connect to vault** action, URI keyboard submission, validation/error feedback, and a **Change server URL** action after connection. Role selection is withheld until the selected origin passes the server-health request.
- `OwnerViewModel.connectToServer` validates/normalizes the draft, prevents endpoint changes during in-flight Owner work, detaches the previous Owner token on a server change, clears server-scoped state, checks health, and only persists the selected origin after success. The prior token is logged out against the captured old origin on a best-effort basis.
- `RecipientViewModel.updateServerUrl` sets the origin used for future activation only. Existing persisted Recipient grants keep their own `binding.serverUrl`, so switching the selected origin does not silently reroute old grants.
- Source evidence: URL persistence/validation in `VaultRepository.kt`; Welcome field in `FolioVaultRoot.kt`; ViewModel connection flow in `OwnerViewModel.kt`; Recipient new-activation origin in `RecipientViewModel.kt`. This source has not been compiled or network-tested against two live servers.


## 13. Messenger keyboard-send and confirmation-dialog headings

- Owner accepted-conversation composer: visible label “Message”; IME Send uses the same `OwnerViewModel.sendChatMessage` action as the visible Send button and checks accepted/open/unblocked/busy/nonblank conditions.
- Recipient accepted-conversation composer: same label/IME behavior, calling Recipient's own `sendChatMessage(binding, draft)` with accepted/open/unblocked/busy/nonblank guards.
- Recipient opening-message composer: IME Send calls the same `startChatRequest(binding, draft)` method as the visible request button, guarded by busy and nonblank state.
- Owner destructive/reversible confirmation dialogs and Recipient local unlink dialog now expose their titles as semantic headings. Their action callbacks and Confirm/Cancel behaviour are unchanged.
- Source-only; actual IME action presentation, hardware-keyboard handling and TalkBack announcement order remain runtime checks.



## 14. Welcome-stage compact-height and IME reachability correction

- The Welcome screen's overlay previously had no IME inset and its server-entry panel was not independently scrollable. A focused URL field could therefore compete for vertical space with the Connect action on compact-height, split-screen or folded viewports.
- The Welcome overlay now applies `imePadding()`; the central connection/role stage is a vertically scrollable weighted viewport tagged `welcome-stage-scroll`. MainActivity's manifest also declares `android:windowSoftInputMode="adjustResize"` for the edge-to-edge window. The URL field retains `welcome-server-url`.
- `FolioVaultWelcomeInstrumentedTest` now checks that the scroll container exists and that the Connect action can be brought into view with `performScrollTo()` while the URL entry test is active.
- Source commits: `13bda7667f981accc32790886de483cff48e0372` (IME/scroll viewport), `b8f6533065595cd2bc99270282dfeb942c14abcb` (instrumented reachability assertion), and `8f4d51fdeeaf4f8e1aa98321681866e92e7dcc7c` (Android `adjustResize` configuration).
- This is source/test-harness work only. It has not been compiled or run on an emulator; actual keyboard resizing, scrolling, display capture, font scaling and focus restoration remain unverified.


## 15. Exact-head source re-check — 11 December 2026

- Re-read the active ViewModels and the active caller files: MainActivity.kt, FolioVaultRoot.kt, FolioProtectedReader.kt, OwnerProfileScreen.kt and OwnerSecurityScreen.kt alongside both ViewModels.
- The current OwnerViewModel has 39 public action methods, and the current RecipientViewModel has 24. Each public action has an active Root, Owner Security/Profile, Reader or MainActivity lifecycle call site. Private helpers such as launchChatOperation, startPendingUploadBatch, scheduleOwnerSessionExpiry, handleOwnerFailure, requestViewerPage and bitmap/cache/purge helpers are internal implementation details, not missing UI actions. onCleared() is the Android ViewModel lifecycle override, not a user action.
- Correct current Welcome API mapping: updateServerUrlDraft handles the editable origin field, connectToServer performs validation/health-confirmed connection, and reopenServerSettings returns to the connection stage. The underlying repository/API health operation remains GET /api/v1/health; checkServiceHealth is not a current public OwnerViewModel action.
- Historical action names in older scans are superseded: setSensitiveCredentialInputPresent was removed in favour of state-driven secure-window handling in MainActivity.kt; uploadPdf is replaced by sequential uploadPdfBatch; consumeActivationReveal is replaced by completeActivationReveal; navigateToPage is intentionally absent under the continuous vertical-reader contract; requestViewerPage is a private prefetch/fetch helper; retryCurrentPage is replaced by public retryViewerPage(pageNumber).
- This closes the previously reported static action call-site gap. It does not close route × API-state testing, runtime focus traversal, TalkBack, rendered layout or visual acceptance.

Current source blobs used for this re-check:
- OwnerViewModel.kt: e9fe75597473965639ca83be6de32303ea070022
- RecipientViewModel.kt: 3ee368839ed220bbe064418b4b9fbe4a754e5897
- MainActivity.kt: 6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67
- FolioVaultRoot.kt: 84baab0a7f77605022df0cdb6764fb67f60d6d91
- FolioProtectedReader.kt: 53845ca072b48484aa8d9035bce0d8938706c52f
- OwnerSecurityScreen.kt: 27f8b290642f82e52a8dda26c5b11e6a9b47911a
- OwnerProfileScreen.kt: 8124bf8c3d88c8555e0d00301ab23d454f9ca8a2


## 16. Exact current action inventory — 11 December 2026 (after local recovery source work)

Historical checkpoint count on 11 December was 41 OwnerViewModel actions and 26 RecipientViewModel actions. The current 12 December source count is **43 OwnerViewModel actions and 26 RecipientViewModel actions**, following the addition of refreshGlobalDeviceBans and unbanGlobalDeviceKey in the Owner security inventory. The new rows are recorded in Section 22.

New/previously unmapped Recipient actions now represented in the active presentation:

| Action | Active call site | Contract / state |
|---|---|---|
| `updateServerUrl` | `WelcomeVault` passes `recipient::updateServerUrl` to Owner's health-confirmed `connectToServer` callback | Local Recipient selected-origin state for future activation only. Existing persisted bindings retain their individual `serverUrl`. |
| `resetUnrecoverableLocalVault` | `RecipientLocalRecovery` destructive confirmation in `FolioVaultRoot.kt` | User-confirmed, local-only reset. Writes a durable recovery-pending marker first, cancels and joins tracked local grant operations, then clears this installation's encrypted local grants, Recipient RAM tokens, AES binding-key alias and shared device signing-key alias. The marker is cleared only after cleanup succeeds; startup re-enters recovery if reset was interrupted. It does not revoke the Owner's server grants or delete documents; Owner revocation and fresh activation codes are required. The same recovery screen is used for lost/unavailable keys and corrupted/unverifiable encrypted binding data. |

Updated state handling now also includes:
- `LocalRecoveryRequired` on bootstrap when the AES key is absent/unusable or local binding ciphertext/records cannot be verified.
- Activation is stopped before a network activation request when existing local grants cannot be read, local data is corrupt or the shared signing key is missing. A new signing key can be generated only when no persisted grants exist; otherwise the existing signing key must be present and usable.
- `LOCAL_BINDING_SAVE_FAILED` clears only the affected RAM token. `LOCAL_METADATA_SAVE_FAILED` reports the local metadata-write failure without claiming the token has been revoked.
- Notification refresh checks the current device-binding-set identity before each result can alter state; a cancelled prior refresh cannot run an access transition under a newer selected binding set.

Exact active source blobs:
- `OwnerViewModel.kt`: `0f6528833d71eb7daccdeed0c416a797fc7938aa`.
- `RecipientViewModel.kt`: `e401092e6ea8e4ce44cb429d16e21985cb5a50ea`.
- `FolioVaultRoot.kt`: `aef81f01184ec03eff582c5c2f9311421e57e17a`.
- `DeviceKeyManager.kt`: `bb3543b02c3073d518a8a73683a2d67f678ad89e`.
- `SecureBindingStore.kt`: `ff68b4b5b0b633b07273b2d6452bb9d586ad3fe6`.
- `VaultRepository.kt`: `384ac28a3eaacbb448dec7e6525c55954477f1a0`.

This is an updated static declaration/call-site matrix. The new local recovery action and states have not been compiled or executed. No Gradle build, lint, unit/Robolectric/instrumentation test, backend test, CI job, emulator, screenshot, TalkBack, APK, staging request, migration, deployment or device test was performed. Gate 2 remains incomplete and Gate 3 remains frozen.


## 17. Latest Recipient reset quiescence and unlink-race correction — exact HEAD `ced0e4da7675a881c489c44fdc7d64b1520d3e0a`

The action inventory remains 43 Owner / 26 Recipient public methods. The Recipient reset action's current public name is `resetUnrecoverableLocalVault` (not the earlier temporary `resetLocalVaultAfterKeyLoss` name). The two recovery states remain distinct:

- `LocalRecoveryRequired`: unavailable/missing/permanently invalidated local AES or shared signing key.
- `LocalGrantDataUnavailable`: stored ciphertext/serialization integrity failure; the unreadable metadata cannot be recovered by reset.

Source correction for reset ordering:
- The reset action snapshots active page-fetch, preparation-wait/retry, notification-refresh, notification-read mutation and chat jobs, cancels them, clears in-memory Recipient tokens, awaits `joinAll()`, clears RAM tokens again, purges the protected bitmap cache, and only then invokes repository local-record/Keystore deletion. This avoids erasing the key or store while a tracked local-refresh operation is still being unwound.
- Notification-read mutation is now a tracked job. Binding-set changes, either local recovery state and global device ban cancel it. Notification keys identify each grant by server origin, device ID, document ID and key fingerprint, not only device ID.
- `LOCAL_BINDING_RECORD_REMOVED` is a typed result from stale renewal/metadata refresh. The shared state handler reloads remaining grants, removes stale notification entries, updates the binding-set key, and clears a Messenger or Reader state only when it belongs to the removed document.
- `SecureBindingStore.updateExistingBinding()` updates only an exact previously stored device/document/server/key identity. Renew/metadata-refresh operations use it rather than the activation upsert. A late response after local unlink/reset cannot recreate a removed grant. First activation remains the only flow that can add a new grant; it creates a signing key only when no persisted grant exists.

Current exact source blobs:
- OwnerViewModel: `0f6528833d71eb7daccdeed0c416a797fc7938aa` (41 public actions).
- RecipientViewModel: `162aaab29bf31bde346bd02902a55bffd0f7b6c7` (26 public actions).
- FolioVaultRoot: `74b42b4b698902dd543acea9281b8ade3bb56f4d`.
- VaultRepository: `5cd3f2723a1238ee87ef23725dcf885f5f274d9a`.
- SecureBindingStore: `83db64b287eb00be35e8fa2341fd5de71449ba2f`.
- DeviceKeyManager: `bb3543b02c3073d518a8a73683a2d67f678ad89e`.

Active PR #8: open, draft, unmerged; exact branch HEAD `ced0e4da7675a881c489c44fdc7d64b1520d3e0a`; base `main` = `0a725c339863fe0894871da14d546380b64aba87`. These are source-level read-backs only; the additional cancellation/reset and unlink races have not been compiled or executed. No build/lint/test/CI/APK command has been run under the Gate 3 freeze.

---

## 18. 12 December 2026 — server-success/local-reload result semantics

The public ViewModel action inventory remains **43 Owner actions / 26 Recipient actions**. This section clarifies the outcomes of existing actions; it does not introduce new public ViewModel actions.

| Public action | Success path | Follow-up local reload failure |
|---|---|---|
| `renewTokenManually(binding)` | Repository completes challenge/proof/token exchange, updates the RAM token and persists the exact existing encrypted binding before returning Success. | The ViewModel separately catches the later list-read error. For a transient error it updates only the exact matching entry in the last verified BoundVault snapshot and reports that renewal/save succeeded but the vault list needs reopening. It does not clear the fresh token or insert an absent grant. |
| `openProtectedDocument(binding)` | The metadata refresh is saved against an existing grant; the preparation endpoint reports all required pages ready; only then is the continuous protected Reader opened. | If the final local-list read fails transiently, the Reader may open only when the last verified snapshot contains the same exact grant identity. The returned, already-persisted metadata replaces that entry. If there is no matching verified entry, Reader entry is denied and the screen requests a vault reload. |
| `unlinkDevice(binding)` | Repository clears the matching RAM token, removes the local encrypted grant, and retires the shared device signing key only when the remaining grant list is readable and empty. | If the count/read is unknown, Repository preserves the shared signing key. If ViewModel's subsequent list reload fails, it removes only the exact unlinked identity from the last verified UI snapshot, clears related chat/notifications, and explicitly says Owner/server-side authorization is unchanged. The normal reload-success path also clears those presentation records and updates the notification binding-set identity. |
| Internal `handleVaultFailure(binding, LOCAL_BINDING_RECORD_REMOVED)` | A late renewal/metadata write is refused by guarded update because the matching grant was already removed. The handler normally reloads the remaining local grants. | On transient reload failure, it removes that exact identity from the previous verified snapshot, closes only the associated Reader/chat/notification surface and does not overwrite either local-recovery state or the installation-wide device-ban state. |

The fallback identity comparison requires server URL, device ID, document ID, Keystore key alias and public-key fingerprint to match. It is a no-resurrection/read-model correction, not an alternate grant-creation path. Activation remains the only flow that may add a grant.

### Owner session action reconciliation

- Owner sign-in/restoration and credential rotation use the server-returned session expiry epoch. Rotation installs the replacement session and restarts the expiry job.
- Expiry and server-side authentication failure synchronously clear the private Owner workspace, cancel the active Owner operations scope, clear the in-memory session in non-cancellable cleanup and only then re-enable sign-in.
- `signOut()` clears local/private state before best-effort remote logout; `revokeAllSessions()` clears the session and workspace after server success.
- Owner's current contract is expiry followed by re-authentication, not automatic session renewal. Recipient grant-token renewal is a separate device proof-of-possession workflow.

This is static source-call-site/action-state reconciliation only. It does not establish runtime concurrency, exact expiry timing, process-death or server integration correctness. Gate 2 remains in progress; Gate 3 remains frozen.

---

## 19. 12 December 2026 — page-fetch renewal and notification terminal-state mapping

The existing 43 Owner / 26 Recipient public action inventory is unchanged. The following private repository/refresh paths are now included in the action result map:

| Request path | Expiry/renewal contract | Error-state routing |
|---|---|---|
| Protected page fetch | A valid token is ensured before request signing. If the in-flight page response indicates token/timestamp expiry, server time is synchronized and a device-proof renewal is attempted once; successful renewal retries the same page once. | The actual renewal failure is now returned rather than being replaced with the original expired-token response. The Reader ViewModel can therefore close/deny the Reader and route global device ban, document ban/revocation, local recovery and removed-binding outcomes through the existing boundary handler. |
| Chat, preparation, notification reads and notification mutations | These use the shared Recipient proof builder, which ensures a valid in-memory token and invokes device-proof renewal when needed. | Renewal failures are preserved to the caller. Existing action handlers either route vault-boundary failures or show an operation-specific non-boundary error. |
| Notification fan-out | Each grant is queried; results are keyed by the complete binding-set identity and checked before mutation. | The loop now treats `LocalGrantDataUnavailable` as terminal, together with missing-key recovery and global device ban, so later responses cannot repopulate notifications after entering corrupt-data recovery. |

The page retry is bounded to one renewal/retry cycle; this is not a loop or a background auto-renew scheduler. Recipient token renewal remains on demand and is distinct from Owner's 24-hour expiry/re-authentication contract.

Exact source blobs: RecipientViewModel.kt `203a36bbbca10bf9d2993d537f9434b9284515d9`; VaultRepository.kt `3d1257cfbc1ff1426f84229b0c87fb1e131bd96d`.

No runtime proof is claimed. All new expiry/race routing remains untested under the current Gate 3 freeze.
---

## 20. 12 December 2026 — Owner Overview folder inventory

The Owner UI action count remains **43 Owner actions / 26 Recipient actions**; no new ViewModel action was added for this presentation feature.

| Screen | Source component | Data source | Displayed result/state |
|---|---|---|---|
| Owner Overview → Folder inventory | `OwnerFolderInventory()` at `FolioVaultRoot.kt:1044-1134` | Existing `OwnerUiState.folders: List<OwnerFolderDto>` with nested `FolderDocumentDto`; matching `OwnerUiState.documents` by document ID for device labels. | All returned folders and child PDFs; folder count/update time; PDF title/Recipient label/enabled state; server-reported active-device count; actual non-revoked/non-document-banned/non-global-banned device labels where available. |
| Folder refresh | Existing `OwnerViewModel.refreshFolders()` | Existing `GET api/v1/owner/folders` repository method | Busy, empty, error and last-available-data states; no invented fallback records. |
| Manage action | Existing tab callback to `Library` | Existing OwnerLibrary folder/doc actions | Reuses current create/rename/delete/move/code issue workflows; the dashboard inventory itself is read-only. |

Hydration dependency: OwnerWorkspace calls `refreshDocuments()` for first entry; successful document refresh chains folder and storage inventory refresh. This card adds no new API endpoint, state mutation or public action. Static UI mapping only; the full-list performance/font-scale/interaction/accessibility acceptance remains open.
---

## 21. 12 December 2026 — Owner folder inventory refresh and shared-mutation lock

| Action or state | Updated rule | UI impact |
|---|---|---|
| Folder Inventory Refresh | Triggers the existing `refreshDocuments()` path; document/device records refresh first and the existing success path refreshes folders and storage. | The overview cannot show newly fetched folder counters beside stale device-ban labels. Button is disabled during shared or folder activity. |
| `refreshFolders()` | Requires authenticated Owner and no shared mutation; response is applied only if authentication and server origin still match the request snapshot. | Late list responses after sign-out/server change cannot repopulate private folder data. |
| `refreshDocuments()` | Refuses to overlap a folder mutation. | Folder/document inventory reads remain serialized around mutations. |
| `createFolder`, `renameFolder`, `deleteFolder`, `moveDocumentToFolder`, `issueFolderActivationCodes` | Shared guard checks auth, shared busy, folder busy, active upload and retained retry batch. Mutations set and release both `isBusy` and `isFoldersBusy`. | Existing document actions/uploads are blocked by `isBusy`; UI buttons and menu actions mirror the disabled state. Full refresh runs after success. |
| Server `active_device_count` | Counts non-revoked binding records only; it does not exclude ban flags. | Display is explicitly “Non-revoked device records (server count)”. Separately filtered device labels exclude revoked/document-ban/global-device-ban records. |
| Overview `Eligible device grants` | Counts enabled documents and device records with all revocation/document/global-ban flags false. | Does not claim access tokens are currently unexpired. |

Public action inventory unchanged: **43 Owner / 26 Recipient**. No new ViewModel action, endpoint or server DTO was introduced. Static source mapping only.

## 12 December 2026 — persistent global-ban inventory and key-level recovery actions

The current public ViewModel inventory is **43 Owner actions / 26 Recipient actions**. Two Owner actions were added after the prior matrix count:

| ViewModel action | Active UI / lifecycle call site | Repository and API contract | Observable state / behaviour |
|---|---|---|---|
| `refreshGlobalDeviceBans` | Owner Security screen entry (`LaunchedEffect`) and Installation-wide bans Refresh control in `OwnerSecurityScreen.kt` | `ownerListGlobalDeviceBans` → authenticated `GET /api/v1/owner/device-key-bans` | Independent busy/error/list state. Shows active key fingerprint, ban timestamp and number of documents still recovery-locked to that fingerprint. Result is applied only while the same Owner session/server context remains active; Owner session errors follow the normal session invalidation path. |
| `unbanGlobalDeviceKey` | Owner Security fingerprint-level Unban confirmation dialog | `ownerUnbanGlobalDeviceKey` → authenticated `POST /api/v1/owner/device-key-bans/{fingerprint}/unban` | Clears only the installation-wide GlobalDeviceBan policy. It does not reactivate old bindings, clear document recovery locks, or restore old access tokens. Owner receives an explicit message to issue fresh document activation codes where access is still required. |

This inventory is deliberately independent of the DeviceSummary list. It remains available when all original document rows or DeviceBinding rows have been permanently deleted, so a surviving GlobalDeviceBan can still be cleared by its cryptographic key fingerprint.

Recipient local marker behavior is also clarified in `VaultRepository.activateDevice`: while the saved global marker exists, the client still requires the original Keystore key. If the Owner has cleared the global ban and a fresh normal activation code for an unrelated/new document succeeds, the new encrypted binding is stored through `saveBindingAfterGlobalBanRecovery`, which atomically removes the stale marker. A key-bound document recovery activation continues to require the server's pending-recovery flag and signed proof-of-possession. No old grant is restored.

This is source-to-screen/API traceability only. No Android compile, backend import/type/lint, runtime API call, DB transaction, migration, concurrency test or screenshot was run.


## 21. 13 December 2026 — active ViewModel action call-site reconciliation

A fresh textual declaration-to-reference pass was performed against the current active app source, not the older audit line numbers:

| Source | Public ViewModel methods | Active source files searched | Unreferenced public actions |
|---|---:|---|---:|
| OwnerViewModel | 43 | `FolioVaultRoot.kt`, `OwnerProfileScreen.kt`, `OwnerSecurityScreen.kt`, `MainActivity.kt` | 0 |
| RecipientViewModel | 26 | `FolioVaultRoot.kt`, `FolioProtectedReader.kt`, `MainActivity.kt` | 0 |

**13 December 2026 fresh read-back:** the counts above were recomputed from the active branch after the new accessibility, reduced-motion and Recipient chat state changes. Both ViewModels still have zero public-method names without at least one lexical active UI/lifecycle call-site. Current blobs: `OwnerViewModel.kt` `dc5034ef7790eabb74d449e36ec2697eea929a9e`; `RecipientViewModel.kt` `d531618a26962492398bf81262fd1dbfa3676182`; `FolioVaultRoot.kt` `548b6f927a66659db46878d7cca4adbcb2559f95`; `OwnerProfileScreen.kt` `c161cf193193552db29c74e9ba6c39c704cd9fc5`; `OwnerSecurityScreen.kt` `b6ed32197fdcb535a40fd96244915ade7cd6daaf`; `FolioProtectedReader.kt` `4af609ca42ce74edbd1ea9e9bda99f63159c559b`; `MainActivity.kt` `6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67`.

**Recipient chat state contract (13 December):**
- `chatNeedsRefresh` separates a valid empty `request_status == null` timeline from an unreadable/stale/uncertain conversation state.
- The empty successful timeline exposes the opening-request action; pending waits for Owner review; rejected allows a new request; accepted exposes ordinary message composition.
- Pending/closed/blocked conflicts, failed refreshes and uncertain mutation outcomes require a timeline reload before any further mutation. UI controls and ViewModel entry points both guard this boundary.
- The backend timeline GET creates/returns an empty conversation when no request exists; this is why `null timeline` must not be conflated with a successful empty timeline.


All declared public actions have at least one lexical call-site reference in the searched active files. Lifecycle callbacks `onViewerPausedOrBackgrounded` and `onViewerResumed` are referenced by `MainActivity`; Reader page visibility/retry/close actions are referenced by `FolioProtectedReader`. Owner profile/security actions are referenced by their dedicated composables; remaining Owner actions route through the active `FolioVaultRoot`.

Exact current source blobs:
- `FolioVaultRoot.kt`: `0cff479650b8e5b4a696cdd7e8c5ceceb8d73c92`.
- `OwnerViewModel.kt`: `dc5034ef7790eabb74d449e36ec2697eea929a9e`.
- `RecipientViewModel.kt`: `a327fd292bf08f5b67eb7170fb40d2faa555c3e6`.
- `OwnerProfileScreen.kt`: `f9149f00e7f1258282fef55e0bbe929d2521e67b`.
- `OwnerSecurityScreen.kt`: `183eb8543c9a36bc23479ec353bc5c950b72b7ce`.
- `FolioProtectedReader.kt`: `10155a1ef00308d9ecd0cd551776783d4d6f7bcf`.
- `MainActivity.kt`: `6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67`.

**Evidence limit:** this was a textual method-name/call-site cross-check. It establishes neither Kotlin compilation nor that every call is reachable in every UI state, that the underlying API contract succeeds, or that lifecycle/concurrency interactions work at runtime. Gate 2 still requires the route × state × action and API/backend response trace, plus current-head build and tests.

### Owner storage maintenance audit
- `POST /api/v1/owner/storage/cleanup` now records `SOURCE_OBJECT_CLEANUP_RUN` after processing, with a generated run identifier, the authenticated Owner session and aggregate counts only.
- Audit `reason` excludes raw object keys, bucket names, object metadata and provider exceptions. The response likewise exposes only bounded numeric counts and status.
- Failure to persist the audit entry returns an explicit 503 `SOURCE_OBJECT_CLEANUP_AUDIT_FAILED`; retry remains safe because processing uses exact-key idempotent deletion and durable intent records.
- Backend regression test now requires the Owner-attributed audit row and verifies that the exact blob key is not present in its reason.


## 13 December 2026 — Owner chat refresh-boundary call-site refresh

- Owner ViewModel adds `chatNeedsRefresh` and guards `decideChatRequest`, `sendChatMessage` and `manageChatConversation` while the selected timeline is stale. `openChatConversation` is the explicit refresh action; clear/reset paths clear the marker.
- Owner Root offers a retry card if opening a selected conversation fails, and a Retry conversation button if a retained timeline is stale. Accept/decline/send/close/reopen/block/unblock controls are disabled while reconciliation is required.
- Recipient keeps its separate `chatNeedsRefresh` state for the empty-success/request/pending/rejected/accepted lifecycle.
- Current active blobs: Owner `0dab687c22eef612235d5f14fb6b7487899434c8`; Recipient `d531618a26962492398bf81262fd1dbfa3676182`; Root `cc68e87de446e520d7f684d6bf16005b1f054885`.
- Fresh lexical method-callsite recount: Owner 43 methods / 0 lexical orphans; Recipient 26 methods / 0 lexical orphans.
- Commits: Owner ViewModel `32f709b69b8252d867cd3ed2bc7a535025a60e1f`, reset cleanup `683431e705b6a9d3ddada5760d29cd3dfb831f40`, Root retry `39a4d64104bc34382848d32ca0a09bffa1162cd8`.
- Lexical callsite coverage is not evidence of Kotlin compilation, runtime reachability, API success or concurrency correctness.


## 13 December 2026 — Gate 2 source closure and Gate 3/5 handoff

**Gate 2 — replacement UI source implementation: COMPLETE.** This is a source milestone only; Gate 3 rendered acceptance and Gate 5 exact-head verification remain open.

| Active source | Blob at closure |
|---|---|
| OwnerViewModel | `0dab687c22eef612235d5f14fb6b7487899434c8` |
| RecipientViewModel | `d531618a26962492398bf81262fd1dbfa3676182` |
| FolioVaultRoot | `cbf91b9fa902a309ac266764fa120b9d5b20a8de` |
| OwnerProfileScreen | `c161cf193193552db29c74e9ba6c39c704cd9fc5` |
| OwnerSecurityScreen | `b6ed32197fdcb535a40fd96244915ade7cd6daaf` |
| FolioProtectedReader | `4af609ca42ce74edbd1ea9e9bda99f63159c559b` |
| FolioDigitalVault3D | `5ba15b1cf6dfcf5879d4d9b73145e07b31e3dc15` |
| FolioNaturalAtmosphere | `8949083bffa18c0a9aafac2c51d56313fd3205cc` |
| MainActivity | `6f8c8c411b87a7d60a9e4d53a3d4a21baa169b67` |

Fresh source lexical recount: OwnerViewModel 43 methods / 0 lexical orphans; RecipientViewModel 26 methods / 0 lexical orphans. The 29-reference map includes all 29 rows and contains no remaining Partial labels. This remains source traceability; it does not prove screen render, API behavior, runtime reachability or platform accessibility acceptance.

The next workflow commit is tagged `[gate3]` to run both Android and backend validation lanes on the exact latest branch head. Review the returned run's checked-out SHA, job logs, JUnit/instrumentation reports, screenshots and APK artifact provenance; historical run #882 is not current-head evidence. Do not merge, deploy, migrate a live database or change production signing/secrets.
