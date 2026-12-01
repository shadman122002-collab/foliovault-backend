## Upload progress correction — 2026-12-01

- Upload percent is now calculated by a pure bounded helper. Unknown total size reports 0% rather than fake 100%; sent bytes are clamped to the declared total.
- Regression test added for start, midpoint, 99%, complete, overrun, negative byte count and unknown total.
- Code/test commits: `040665772604228f6ba1e8db4030f2100223440e`, `703f03773751296a68c8e7121efb08dc9b99fae2`. Android CI verification pending.

## Latest read-receipt and accessibility implementation — 2026-12-01

- Inbox refresh uses explicit non-marking `mark_read=false` on message history and moderation review queue; opening a selected thread opts in with `mark_read=true`. Recipient requests are device-PoP signed with canonical query parameters; Owner requests use the authenticated session. Unread count includes unread approved incoming messages and pending moderation messages.
- Backend PR #4 run 489: dependency audit, Bandit, 69 pytest tests and PostgreSQL 18 migration validation passed; SQLite validation failed at existing migration 0014 (`NotImplementedError`). Do not rerun the skipped migration task.
- Android PR #7 run 671 is validating head `c627c4a656e9c081276b8ed902c08d0bef58bfd5`; setup in progress. Run 647 unread badge semantics assertion and run 660 accidental unresolved queryItems compile error were corrected in later commits. Current-head validation remains pending.
- Motion now honors system animator scale for the brand mark, request CTA and app-tab transition. Capture warning text no longer implies server enforcement is active.

## Typography consistency implementation — 2026-12-01

- Completed code change: filled all 15 Material 3 typography slots in `Type.kt` with FolioVault's Newsreader editorial display/headline styles, Plus Jakarta Sans body/label styles and JetBrains Mono metadata. Previously unspecified slots silently fell back to platform Roboto, creating inconsistency across bodySmall/titleSmall/headlineLarge and other less-used styles.
- Commit: `a0525f9c3312e6ac5b12ad85bd1d4d19fd535262`.
- This is a code-level design-system improvement; keep compile/Robolectric verification pending until a workflow result validates this commit.

# FolioVault — UI-First Product Implementation Checklist

Status: active UI-first workstream. Physical device testing is Owner-run; assistant continues all remote/code/backend tasks before the release/final APK gate. This document does not authorize production release.

## Latest CI evidence

- Current PR #7 app head before this documentation update: `e94782afe578fecb54644f3258b9a571aed46383`.
- Run 641 (`46631134059`) ended its Android unit-test step with failure on app/test head `e94782afe578fecb54644f3258b9a571aed46383`. Log retrieval returned `BlobNotFound`, so exact failing test/error cannot be retrieved. Per Owner rule, do not rerun this failed task. Keep unread badge validation unverified; move to independent pre-APK tasks.
- Run 635 (`46625961010`) passed an earlier head and does not validate current source.
- Physical device tests are Owner-run and not part of assistant execution. Continue remote/code-level UI, backend and checklist tasks before release/final APK; debug assemble may occur automatically in CI and is not the release APK gate.


## Priority 1 — Messenger-style chat experience

- [x] Replace the all-threads-expanded layout with an inbox-style conversation list and a separate selected conversation view.
- [x] Remove duplicate private chat cards from the Owner/Admin panel; Owner manages conversations in the dedicated Chats inbox.
- [x] Show Recipient-side **Request message** / **Request again** action directly in the Recipient Chats inbox; tapping it opens the Recipient's own grant-scoped request thread.
- [x] Add a clear back-to-Chats action from an opened thread.
- [x] Keep Owner and Recipient inbox data separate and each conversation scoped to its own document grant.
- [x] Add a bounded, independently scrollable message-history area and expose timestamp/Seen/moderation status as separate accessible text.
- [x] Use a full-height selected-thread layout with flexible message history and composer positioned after history; the app Scaffold applies IME padding.
- [x] Auto-scroll the message history to the latest item and preserve a draft until the sent message is echoed by server state; a failed/unconfirmed send no longer clears it.
- [x] Keep regular message composer hidden until request acceptance; pending/declined requests use request-specific controls.
- [x] Key chat drafts, dialog state and scroll state by grant/device identity to prevent state leakage between threads with the same display title.
- [x] Clear sent-message drafts when the server echoes the message into either approved history or moderation review queue.
- [ ] Owner-run physical acceptance: keyboard-safe composer and IME behavior. Assistant continues static/Compose responsive and accessibility checks remotely.
- [x] Add inbox empty states, per-thread loading status and visible network-error previews; add search no-results state.
- [ ] Unread inbox badge and read-receipt code is implemented, including pending moderation items and explicit mark-read intent. Validate current Android head in run 671; do not remove this item until tests pass.
- [x] Add local inbox search across recipient, document title and existing thread preview; no new endpoint or cross-grant data access is introduced.
- [x] Recipient library now explains the empty assigned-PDF state and offers an Add document action; regression test authored (execution pending).
- [x] Apply app-wide `FLAG_SECURE` so screenshots and ordinary screen recording cannot capture app surfaces.
- [x] Add an Android 15+ screen-recording visibility callback and warning dialog; it is informational only until server-backed strike/ban enforcement is implemented.
- [ ] Add server-backed first-warning / second-temporary-ban / post-expiry-permanent-key-ban policy and share it across PDFs, normal chat and AI chat.
- [ ] Owner-run physical acceptance: Android capture behavior on supported OS versions. Screenshot-attempt callbacks are unavailable while `FLAG_SECURE` is active; Android does not detect external cameras.
- [ ] Verify all chat controls (accept/reject, report/block, close/reopen, review, ban review/reset) remain present and correctly wired.
- [ ] Review 360dp, large font, landscape, dark mode, and screen reader behavior.

## Priority 2 — Owner profile and product identity

- [x] Establish canonical display name: FolioVault Owner.
- [x] Establish role: FOUNDER & SOLE OWNER.
- [x] Use the static Vault Guardian identity/avatar and verified-mark presentation; no profile-photo upload or extra image storage.
- [x] Show the shared identity card in the Owner dashboard and Recipient chat.
- [x] Turn the identity card into a complete Owner profile panel with account/session status, app role, and a clear security explanation. A separate full-screen profile route remains optional/pending.
- [x] Make profile entry discoverable from the Owner header without making the screen crowded (Owner-only account icon opens profile dialog).
- [ ] Check avatar, verified mark, typography, accessibility labels and consistency across Owner, Recipient and chat screens.

## Priority 3 — AI-integrated chat experience (product scope)

- [x] Add an honest in-chat AI assistant identity/status panel; it clearly shows that runtime AI is not configured.
- [ ] Support Bengali, English and Banglish, including mixed-script messages.
- [ ] Support general questions, FolioVault help/FAQ and a small allowlisted set of simple non-destructive actions.
- [ ] Add optional Owner-controlled auto-reply, with explicit enable/disable and clear disclosure that a reply was generated by AI.
- [ ] Keep AI auto-reply off by default; never imply the feature works until a permitted provider or on-device model is configured and verified.
- [ ] Require explicit confirmation for sharing, grant creation, approval, revocation, deletion, ban reset, or any other security-sensitive action. AI must not silently perform these actions.
- [ ] Never give AI access to PDF bytes, activation/share codes, access tokens, private keys, passphrases, device fingerprints, or unrelated recipient data.
- [ ] Run every AI-generated message through the same server-side language moderation before delivery.
- [ ] Do not send chat content to an external provider until current age eligibility, terms, privacy, retention, data region, cost and safety requirements are satisfied. Google Gemini API is not eligible for this product's current under-18-accessible use case under the project's documented provider review; do not wire it in or evade its terms.
- [ ] Add Bangla/English/Banglish behavior tests, refusal/uncertainty behavior, rate limits and budget controls before enabling auto-reply.

## Priority 4 — Upload and storage presentation

- [x] Add byte-level upload progress callback and UI percentage for individual and batch PDF uploads in the current code branch.
- [ ] Upload percentage bounds/unknown-total behavior and regression test are implemented. Verify current-head Android CI and state transitions; Owner-run physical confirmation remains separate.
- [ ] Show file name, per-file percentage, total batch percentage, success/failure, and the exact file that failed.
- [ ] Folder upload/assignment progress must be visible where it performs actual network work; do not show fake progress.
- [ ] Owner-facing document library must show registered PDF records only, not raw encrypted bucket object names/extensions.
- [ ] Keep a separate storage inventory view that distinguishes registered documents, unregistered encrypted objects and test objects.
- [ ] Never delete unregistered/orphan objects automatically; Owner review and explicit confirmation are required.

## Priority 5 — Visual polish and acceptance

- [x] Replace the FolioVault mark with an original shield/open-folio vector and apply midnight-navy splash/adaptive launcher treatment plus a gradient brand-mark container.
- [x] Add restrained brand-mark entrance animation and a crossfade between the main Recipient, Owner and Chats sections.
- [ ] Apply one consistent visual system across splash, activation, Recipient home, protected viewer, chats, Owner dashboard, profile, folders, storage and security settings.
- [ ] Add polished loading, empty, success, warning, error, revoked, disabled, renewal-pending and device-ban states.
- [ ] Use restrained motion and respect reduced-animation settings; no fake progress or long splash delay.
- [ ] Ensure chat composer remains visible above the keyboard and the message list scrolls independently.
- [ ] Complete code/Compose checks for light/dark mode, 360dp/600dp, landscape, large-font and accessibility where automated/static verification is possible. Owner-run physical confirmation is separate.
- [ ] Validate current source with Android unit/Robolectric tests; record exact run, totals/failures. Run 641 is pending at this checkpoint.
- [x] Brand, chat request CTA and app-tab transitions honor system animator scale in code. Current-head CI verification is pending; physical-device confirmation is Owner-run.
- [ ] Keep release/final APK build gated until all assistant-executable pre-APK checklist tasks are complete. CI debug assembly can be automatic.

## Deferred until UI priorities are complete

- Render staging repair and live staging integration.
- Remaining backend/security work not needed to support the UI features above.
- Production migration, production deployment, PR merge, and destructive storage cleanup remain separate approval-gated operations.

## Execution note

Code changes are not equivalent to verified behavior. If a task errors, record the exact error once and move to the next independent task; do not retry that same failed task unless the Owner explicitly reopens it.


## 2026-12-01 continuation update

- Receiver inbox request CTA and Owner/Admin duplicate-card removal were committed on the UI-first branch; Robolectric regression tests were added. These are code-level changes, not yet compile/test verified.
- App-wide `FLAG_SECURE` now covers the full app. Android 15+ screen-recording visibility callback displays a warning. Its locally persisted counter is only a UI warning aid, not authoritative ban enforcement; server-backed ban integration remains a later backend task.
- Android's screen-capture callback is not invoked when `FLAG_SECURE` is set, so screenshots are blocked but the app cannot show a screenshot-attempt warning under this protection. External cameras cannot be detected.


## UI continuation — composer and motion (2026-12-01)

- Added a flexible full-height chat thread, message-list auto-scroll, and draft retention until server echo. Added regression coverage for composer visibility and draft retention.
- Added section crossfade and brand-mark entrance animation using Compose animation dependency. These remain unverified until a runner/device test is available.


## Latest interaction polish — 2026-12-01

- [x] Recipient request CTA enters/exits with a restrained expand/fade transition.
- [x] Main app sections crossfade; FolioVault brand mark uses a subtle entrance animation.
- [x] Chat composer retains text until a message appears in server-returned thread messages/review queue; request drafts clear only after server-confirmed pending/accepted state.
- [x] Message history auto-scrolls to the newest server-returned item.
- [x] Added state test for newest request by timestamp and accepted conversation ID.
- [ ] Compile, run Robolectric and verify reduced-motion, keyboard and screen-reader behavior. Latest GitHub Actions failure is before runner allocation and has no compiler output.

## Owner overview clarity update — 2026-12-01

- Changed the overview metric from a bucket-derived “PDF FILES” count to **REGISTERED PDFS**, sourced from `uiState.documents.size` and labeled as Owner library records. This avoids presenting bucket objects as registered library documents.
- Android compile/Robolectric and physical-device checks remain pending; the UI change is code-level only.


## Recipient empty-library state — 2026-12-01

- Added a clear empty state when a bound device has zero assigned PDFs, with an Add document action that uses the existing activation flow.
- Added a Compose regression test for the empty-state explanation and CTA callback.
- Added the Owner overview correction and test assertion: Registered PDFs is sourced from Owner document records, not bucket file inventory.
- No Android workflow run was returned for the newest code commit; compile and test execution remain unverified.

## Latest code checkpoint — 2026-12-01

- Latest UI code commit: `ea1b03fc6adcbd3218849e8cdcc303c77ce689ff`.
- No workflow run was returned for that commit. The earlier Android workflow failure before runner allocation remains the last observed failure; no build/test pass is claimed.

## Latest Android CI observation — 2026-12-01

- Android validation run `46541288842` (run 526) completed with failure. Its `android` job returned `steps: null` and no job log URL; no compiler or test output is available. This is recorded as an infrastructure/diagnostic blocker, not a code-level test failure. Do not retry under the current no-retry workflow.


## Owner profile entry — 2026-12-01

- Added a profile action in the Owner top bar; it is shown only while the Owner workspace is active and opens a compact identity/session/security dialog.
- Dialog states the canonical Owner identity and role, current session authentication state, and distinguishes Owner session protection from recipient cryptographic device binding.
- Added a Compose regression test for dialog content and dismissal. Android validation run `46541543555` was triggered by the UI code change and is currently progressing through Gradle setup; test commit follows this update and will need its own validation result.

## Owner profile implementation detail — 2026-12-01

- Profile entry is Owner-only in the top header, with an accessible content description and test tag. The dialog uses the compact brand mark, canonical Owner role, session status and device-binding explanation.
- Dialog state resets when leaving the Owner workspace, preventing it from reopening unexpectedly on return.
- Compose regression test covers dialog text and dismissal. Validation run `46541604304` is still pending at Android unit-test step for the test commit; later app changes have not yet returned a workflow run.

## Owner profile action testability — 2026-12-01

- Extracted the Owner header profile action into a small composable with an accessible content description and stable test tag.
- Added a Compose test that verifies the action is accessible and invokes its callback.
- Latest application/test commit: `197e57fb9daab146a28a5ee326ed99fe5314e43d`. Workflow result for this commit has not yet been returned; run 535 is still testing an earlier commit.


## Latest continuation — 2026-12-01

- Added local Messenger inbox search and centered/capped inbox layout for wider displays.
- Added accepted-request composer gating, review-queue send acknowledgement, and grant/device-scoped chat-local state; added Compose regression tests for these cases.
- Latest code checkpoint for run 554: `5a110f9464925796bdbf3013c182ec6424659615`. Android validation run `46543145065` is currently in unit-test execution for that earlier checkpoint; subsequent code commits are not yet represented by a returned workflow run. No passing validation is claimed.


## Narrow-screen metadata polish — 2026-12-01

- Recipient document metadata rows now allocate bounded label/value widths and right-align/wrap long values such as cryptographic public-key fingerprints instead of allowing them to push beyond the viewport.
- Responsive visual acceptance on actual 360dp/large-font devices remains pending.


## Message metadata spacing — 2026-12-01

- Added separation between the chat timestamp and the Seen/Pending/Rejected status so the two values are not visually concatenated.
- Latest code commit: `721350058caf6be5edcfbac76cab4a7723f1bf90`; validation for this final small polish commit has not yet been returned.


## CI continuation checkpoint — 2026-12-01 (latest observation)

- Android validation run `46543728107` (run 568), associated with application/test commit `721350058caf6be5edcfbac76cab4a7723f1bf90`, successfully allocated a runner and completed environment setup.
- The **Validate Android unit tests** step completed with failure. The workflow log endpoint returned `BlobNotFound`, so the failing test/assertion and test totals are unavailable. This is a test-step failure, not the earlier runner-allocation failure.
- **Assemble debug APK** was still in progress at the latest check; artifact verification/upload had not started and the run had no listed artifact. Do not claim APK creation or successful compilation.
- No retry was initiated. Continue with independent UI tasks; preserve the failed validation as an unresolved blocker under the Owner's no-retry rule.
- Physical-device, keyboard/IME, large-font, landscape, screen-reader, dark-mode and reduced-motion acceptance remain unperformed.


## Compact chat header continuation — 2026-12-01

- Removed the duplicate participant/document header from the selected Messenger thread card; the inbox-level header remains the single participant header.
- Preserved a Refresh action in that compact header so hiding the card's duplicate header does not remove refresh functionality.
- Added a Compose regression test for `ChatThreadCard(showHeader = false)`.
- Latest app/test source commits: `b5e7b59c14f056f9876843a6f99a41a490a573e5`, `53dc80f5f1fe5cbb8c6394571871ee147c0d7f98`, `80dbc3b80b0311b142820f30605661b23fa445b2`, and `8a062ecb666a58d708e35be25dc549c4e563f0c6`.
- No workflow run was returned for the newest commits at this check. Run 568 remains on an earlier checkpoint with unit tests failed and APK assembly in progress; its logs/artifacts are unavailable. The new compact-header code/test is unverified.


## Run 568 final status correction — 2026-12-01

- Android run `46543728107` finished with job failure. Both **Validate Android unit tests** and **Assemble debug APK** concluded `failure`; artifact verification and upload were skipped, and no artifact was published.
- The log download remains unavailable (`BlobNotFound`), so the exact test/build failure output cannot be diagnosed. This run did not produce a usable APK.
- No retry was initiated. Latest compact-header source/test commits occurred after this run and have no workflow run returned at the current check; they remain unverified.


## Chat control wiring continuation — 2026-12-01

- Connected Owner Close Chat / Reopen Chat controls to the existing server repository action through `ChatViewModel.setOwnerChatBlocked`.
- Connected Recipient Block Chat and Report controls to the existing Recipient block/report actions. These controls were previously present but disabled in the selected Messenger thread because the callbacks were not passed through `ChatInboxScreen`.
- After a server-confirmed Close Chat / Block Chat status, the regular message composer is now hidden while the thread reports `Chat closed.` or `Chat blocked.`; the status banner remains visible. Added a regression test for composer suppression.
- Added a Compose test for Owner close/reopen callback wiring and a test for the compact selected-thread header's Refresh action.
- Latest application/test commit: `45a80076aadc4e714f3ae4c15f7d8eddd56e3488`. No workflow run was returned for this commit at the latest check. The earlier run 568 failed unit tests and APK assembly; logs/artifact unavailable. Latest changes remain unverified.


## Latest validation for wired Messenger controls — 2026-12-01

- Android validation run `46545223806` (run 585) is associated with source/test commit `45a80076aadc4e714f3ae4c15f7d8eddd56e3488`. It has allocated a runner and completed environment setup; **Validate Android unit tests** is still in progress at this checkpoint. No result or APK artifact is available yet.
- This commit includes selected-thread compact header + Refresh, Owner close/reopen and Recipient block/report callback wiring, and composer suppression after confirmed chat block/close, with Compose regression tests.
- Earlier run 568 failed unit tests and APK assembly; no artifact was produced and logs were unavailable. Run 585 is a later validation of the subsequent code checkpoint, not a manual retry of run 568.
- No device acceptance, merge, production deployment or destructive operation has occurred.


## Compiler diagnosis and correction — 2026-12-01

- Retrieved the full log for run 585 `46545223806`; this resolved the earlier `BlobNotFound` log issue. Kotlin compilation failed with concrete errors in `MainActivity.kt`, `VaultRepository.kt`, `ChatInboxScreen.kt`, `DocumentVaultScreen.kt`, and `OwnerConsoleScreen.kt`.
- Corrected the Owner-profile `LaunchedEffect` placement (it had been inserted outside the composable state scope), added the missing Compose `Crossfade` import, fixed the `ChatInboxScreen` `when`/no-results structure, replaced invalid `PersistedDeviceBinding.grantId` accesses with the binding's server-issued `deviceId`, corrected activation-code font usage (`fontFamily` rather than `style`), and fixed the Recipient chat request DTO identifier to use the server-issued binding device ID.
- These fixes were committed as `c6b58e47f773022efb283f6b272c975e1242e416`, `5a059bc3b9d58baeeca3246c3fe0d2c54f4f14c8`, `c6dc9e00e212878b9757d01165c831d39cacfbed`, `659fe40211e7ea19e138719db20f23ba613c19bb`, and `8ce7a643f81182aecb94b918ee3a0e6314358a73`.
- Android run 590 `46549967691` was triggered during this series; at this checkpoint it had reached **Validate Android unit tests**. It may not include all five latest file fixes because later commits landed after the run began. Latest source is not yet verified.


## Recipient notification binding correction — 2026-12-01

- Backend recipient notification payload omits `recipient_id`, and notification authorization is scoped to the authenticated grant. The UI previously tried to match a nonexistent response recipient ID, so Mark Read could not resolve the originating binding.
- Added a client-only transient `sourceBindingDeviceId` to the notification model; `RecipientViewModel` attaches the exact binding device ID to each notification fetched under that binding, and `DocumentVaultScreen` uses it to select the same binding for Mark Read. The field is transient and is not sent back to the server.
- Added Compose regression coverage that verifies Mark Read uses the originating device binding and notification ID.
- Latest source/test commit for this correction: `4512bc9b99d96c1b56c4ccbf0e07b6668260f598`.
- Android run 597 `46550579948` was triggered for this latest checkpoint and is in environment setup; no result/artifact yet. Run 590 remains on an earlier checkpoint with unit tests failed and APK assembly in progress; its log/artifact status is unresolved.


## Run 590 final correction — 2026-12-01

- Run 590 `46549967691` completed with failure in unit tests and debug APK assembly. Retrieved logs show it checked out merge commit `5b2b8a4`, created from source commit `5a059bc3b9d58baeeca3246c3fe0d2c54f4f14c8`—before the subsequent ChatInbox, DocumentVault and OwnerConsole compiler fixes landed. Its Kotlin errors were the earlier malformed inbox `when` block, invalid notification binding property, and MonoCode font argument; these are corrected in later branch commits. No APK artifact was produced.
- This run was not retried. Latest checkpoint run 597 `46550579948` is validating source/test commit `4512bc9b99d96c1b56c4ccbf0e07b6668260f598`; unit tests are in progress at this observation.


## Latest validation — run 604 (2026-12-01)

- Run 604 `46555625276` on PR source head `a61ba2477e425f9c67aef0fe14fa75603ac640f6` passed Android main-source compilation and debug APK assembly/verification/upload.
- Robolectric completed 50 tests; 9 failed: selected chat Refresh; grant/device draft isolation; Owner revoke confirmation; review-queue draft acknowledgement; continuous viewer test; notification originating-binding test; storage advanced-object visibility; FLAG_SECURE state test; private chat Seen/status test.
- Exact test failure names and source lines are recorded in `docs/ui-first-current-status.md`. No retry of run 604 was initiated. Under the execution rule, the validation task is marked ERROR and is not repeated; proceed only with independent tasks.
- The APK artifact is available for device testing, but the UI workstream is not verified or complete. Physical-device, keyboard/IME, responsive, accessibility and reduced-motion acceptance remain pending.
