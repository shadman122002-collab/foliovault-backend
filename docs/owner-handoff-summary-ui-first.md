# Superseding Owner handoff — 4 December 2026

This checkpoint supersedes conflicting older branch, navigation, visual, and profile-photo instructions below.

- Canonical repository: `shadman122001/foliovault-backend`
- Active branch: `foliovault-full-ui-redesign-20261204`
- Current task: complete the entire premium Owner + Recipient UI/UX redesign before any CI/build/test/APK operation.
- The two approved Library boards are authoritative. The first is the whole-app target; the second applies only to Light mode's white/light interface sections.
- Owner and Recipient are mutually exclusive workspaces. Recipient shell: Home + Messages, with inner Home/Library/Notifications/Profile. Owner shell: Dashboard + Messages, with inner Dashboard/Library/Activity/Storage/Profile. Owner sign-in is a separate entry action; no in-dashboard switch out of an authenticated Owner workspace. Owner sign-out/expiry returns to Recipient.
- Owner chat notifications must remain behind Owner authentication and resume after successful sign-in.
- Light mode: pearl/cool-blue glass; Dark mode: obsidian/graphite with warm gold. The vault onboarding is a full-screen procedural 3D bank vault with warm golden illumination; shared glass effects remain selective and readable.
- Owner may choose a personal profile photo under a small configurable cap, explicit crop/position adjustment and compressed private local storage. The photo is cosmetic only and never changes the fixed Owner identity/authorization. This supersedes the older “no profile photo upload” note below.
- Current code commits include role-isolated navigation, Recipient Home, Owner Dashboard/storage refinements, shared Owner avatar across app/chat, premium theme palettes, warm 3D vault geometry, library card hierarchy, preparation/reader glass surfaces and updated docs.
- Point 1 is still **in progress**; the complete source-level screen pass and visual/accessibility/responsive acceptance debt remain.
- **No CI, build, unit test, UI test, Android test, APK generation, merge, release or production action has been run in this continuation.** Do not run verification until the full UI/UX implementation is complete and the Owner explicitly authorizes it.

---

# FolioVault — Owner Handoff Summary (2026-12-01)

This file preserves the Owner's current priorities and execution order for future ChatGPT conversations. Treat it as the current project handoff unless the Owner changes the order.

## Current GitHub state

- Repository: SH55052/foliovault-backend
- UI-first branch: `ui-first-messenger-profile-20261201`
- Draft PR: https://github.com/SH55052/foliovault-backend/pull/7
- PR #7 is stacked on Draft PR #4 and remains unmerged.
- Current UI-first branch head must be checked from PR #7 before continuing; recent commits include Receiver request UI, app-wide capture protection, logo and splash updates.
- No production deploy, migration, merge, or destructive storage cleanup is authorized by this handoff.
- Code changes are not verified until Android compilation/tests and required device checks pass.

## Owner's required execution order

### Phase 1 — Functional UI corrections (must come first)

1. **Receiver-only Message Request**
   - Remove the duplicate private-chat/request cards from the Owner/Admin dashboard.
   - Owner conversations are managed in the dedicated Owner Chats inbox.
   - In the Recipient Chats section, show a clear per-grant **Request message** action when no request exists, and **Request again** after a declined request.
   - The action opens the Recipient's own grant-scoped thread, where the Recipient writes and submits the request.
   - Request controls must be visible to the Recipient, not presented as an Admin card. Owner sees incoming pending requests in the Owner Chats inbox and can Accept/Reject.
   - Do not invent endpoints or change request authorization direction.

2. **Offline / connection errors**
   - A global offline banner was committed to MainActivity on the current branch using Android validated-network callbacks.
   - Verify that the banner updates correctly on disconnect/reconnect and that all network actions display clear errors.
   - No silent failures. Never show a failed request/upload as successful.
   - Retry automatically only safe/idempotent reads. Do not repeat uploads or state-changing actions without user action/idempotency support.

3. **Screenshot / screen-recording policy**
   - Keep Android `FLAG_SECURE` for protected content.
   - First reliably detected screenshot/screen-capture attempt: warning popup says a second confirmed attempt will trigger a temporary ban.
   - Second confirmed attempt: temporary ban (Owner gave 3 days or 1 week as examples; duration must be a configurable policy value).
   - After temporary ban expires, a further confirmed attempt: permanent FolioVault ban for the registered cryptographic device key.
   - The same server-enforced ban state must block protected PDF access, normal chat and AI chat.
   - Owner review/reset must be authenticated and audited.
   - Android cannot reliably detect every screen-recording method or external camera. Never claim universal capture detection, physical handset lockout, IMEI blocking or immutable hardware bans.

### Phase 2 — Premium branding and complete UI redesign

After Phase 1 is complete, redesign the product UI to a premium, coherent brand standard:
- Original FolioVault logo, launcher/adaptive icon and brand identity.
- Premium splash/loading design, without fake progress or unnecessary delay.
- Consistent typography, color system, spacing and components.
- Owner and Recipient dashboards.
- Messenger inbox/thread, Owner profile, document library, folders, storage, activity, security settings and protected viewer.
- Polished transitions, loading/empty/success/warning/error/revoked/disabled/ban states.
- Keyboard-safe composer, responsive 360dp/600dp/landscape, large text, light/dark mode and accessibility review.
- No profile photo upload or extra image storage; retain the static Vault Guardian identity unless Owner changes this.

### Phase 3 — UI verification

- Compile the current Android branch.
- Run Android unit/Robolectric/UI tests.
- Check 360dp, large font, landscape, dark mode, keyboard and accessibility.
- Test network disconnect/reconnect and request/upload error behavior.
- Verify screenshot-warning behavior only on Android APIs that reliably expose it.
- Record exact CI results and failures; do not claim completion without evidence.
- APK build is a later gate, after all pre-APK tasks are completed.

### Phase 4 — Backend/server work

Only after Phase 1–3:
- Implement/verify Receiver message-request flow and server authorization.
- Implement server-side graduated screenshot policy and shared key-ban enforcement across PDF/chat/AI.
- Ensure offline/error state behavior is honest and safe.
- Complete remaining staging/security/API integration tasks.
- Preserve device-bound grants, per-grant token separation, P-256 proof-of-possession, private server-side PDF rendering, no client PDF bytes/keys, and no production changes without approval.

### Phase 5 — Existing backlog

After the new UI and backend work, return to the previous unfinished Sections 1–11 and master checklist. Do not forget:
- Messenger and profile polish.
- Bangla/English/Banglish AI chat requirements and optional Owner-controlled auto-reply (off by default, only after provider/model eligibility, privacy and safety gates).
- AI cannot access PDF bytes, activation/share codes, tokens, credentials, private keys or unrelated recipient data.
- Security-sensitive actions require explicit Owner confirmation.
- Upload per-file and total batch progress must be truthful.
- Owner library shows registered PDFs, not raw encrypted object keys; storage inventory separately shows unregistered/test objects. Never auto-delete objects.
- Prior backend/staging errors and blocked tasks remain recorded; under the Owner's workflow, a failed task is not retried unless explicitly reopened.

## Current implementation / verification notes

- PR #7 has Messenger inbox/thread navigation, Owner profile identity panel, AI status card (not live), upload progress UI and hidden-by-default raw storage object names from earlier commits.
- Global validated-network monitor and offline banner are present in `MainActivity.kt`; Owner and Recipient ViewModels surface operation errors, and chat errors are prioritized in inbox previews.
- The earlier failed UI edit was reopened by the Owner. Recipient Chats now has a per-grant **Request message** / **Request again** action; duplicate private-chat cards and chat callbacks were removed from Owner/Admin. Regression tests were added for the Recipient CTA, visible network errors, and the Owner panel.
- Latest request selection now uses the server timestamp rather than assuming the first API item is newest.
- App-wide `FLAG_SECURE` covers all app surfaces. Android 15+ screen-recording visibility triggers a warning popup. The locally persisted counter is UI-only and does not enforce bans.
- Original FolioVault shield/open-folio vector logo and midnight-navy splash/adaptive launcher treatment were committed.
- Screenshot limitation: Android screenshot callbacks are not invoked when `FLAG_SECURE` is active; screenshots are blocked, but a warning cannot be shown for a blocked screenshot attempt. Screen-recording visibility is detectable on Android 15+ with permission. External cameras are not detectable.
- Latest observed Android validation failed; job step listing was empty and log retrieval returned `BlobNotFound`, so the exact cause is unavailable. Do not claim the code compiled.
- No PR merge, production migration/deployment, or storage deletion has occurred.

## Owner's latest explicit priority

Do not jump straight to backend/server work. Complete the Receiver Message Request placement, offline/error handling and capture-policy UI correction first; then premium branding/UI redesign and verification; then backend/server; then the old Sections 1–11 backlog.


## Continued work after Owner reopened implementation (2026-12-01)

- Receiver request CTA, Owner duplicate-card removal, regression tests, latest-request ordering and visible chat-error previews are committed.
- App-wide capture protection, Android 15+ screen-recording warning UI, original shield/open-folio logo, and midnight splash/adaptive icon branding are committed.
- The first-warning / temporary-ban / post-expiry permanent-key-ban sequence and shared enforcement across protected PDFs, normal chat and AI chat remain server/backend work after premium UI verification.
- PR #7 remains Draft and unmerged. Production operations remain unapproved.


## Latest UI progress — 2026-12-01

- Recipient request CTA and Owner/Admin duplicate-card removal are implemented and covered by regression tests.
- Chat inbox previews now show network errors; a reusable offline banner is wired to validated connectivity and covered by a UI test.
- Chat request selection uses server timestamps; selected thread uses a full-height layout with flexible history and composer after history. Composer/keyboard behavior still requires device verification.
- Premium identity work includes original shield/open-folio vector, gradient brand mark and midnight-navy splash/adaptive launcher treatment. Full brand/UI redesign is not complete.
- App-wide `FLAG_SECURE` and Android 15+ screen-recording warning UI are implemented. The local warning counter is not authoritative; server-backed temporary/permanent ban and cross-surface enforcement remain pending.
- Latest observed Android validation jobs fail before a runner starts (runner_id 0, no steps; log blob unavailable). No compile/test pass is claimed.

## Continuation update — 2026-12-01

- Receiver request CTA, Owner duplicate-card removal, regression tests, latest-request ordering and visible chat-error previews are committed.
- App-wide capture protection, Android 15+ screen-recording warning UI, original shield/open-folio logo, and midnight splash/adaptive launcher branding are committed.
- The first-warning / temporary-ban / post-expiry permanent-key-ban sequence and shared enforcement across protected PDFs, normal chat and AI chat remain server/backend work after premium UI verification.
- PR #7 remains Draft and unmerged. Production operations remain unapproved.


## Latest UI continuation — 2026-12-01

- Selected chat now has flexible history and a composer after the history; the history auto-scrolls to the latest message.
- Recipient request drafts clear only when server state confirms a pending/accepted request; message drafts clear only after the sent message is returned in thread state. Failed/unconfirmed sends retain the draft.
- Main sections crossfade; FolioVault brand mark has restrained entrance motion. Compose animation dependency was added.
- Added tests for offline banner, chat error visibility, request CTA, Owner panel duplicate-card removal, composer visibility and draft retention.
- Android validation for the latest app/test commit still fails before runner allocation (runner_id 0, no steps, logs unavailable). No build/test pass is claimed.


## Final recorded code additions in this continuation — 2026-12-01

- Main app sections crossfade and Recipient request CTA animates; brand mark entrance motion is restrained.
- Chat message history auto-scrolls. Draft text remains until server-returned messages/review queue confirm a send; request draft clears only after server confirms pending/accepted state.
- Added a unit test for newest request selection by timestamp and accepted conversation ID.
- Removed unused screenshot-detection permission. `FLAG_SECURE` remains app-wide; Android 15+ screen-recording visibility permission/callback remains.
- All code remains unverified because the GitHub Android job fails before runner allocation with no steps/log output.

## Owner overview clarification — 2026-12-01

- Owner workspace overview now counts **registered PDFs** from the Owner document records, rather than using the bucket inventory's file count under a PDF label. Bucket object totals remain in storage inventory.
- This is a code-level correction; CI and device validation remain unverified.


## Recipient library and Owner overview continuation — 2026-12-01

- Recipient library now has an explicit zero-assignment empty state and an Add document CTA using the existing activation flow. A Compose regression test was added.
- Owner overview count now says Registered PDFs and uses registered Owner document records; a regression assertion was added.
- Latest code commit `ea1b03fc6adcbd3218849e8cdcc303c77ce689ff` has no workflow run returned by the GitHub connector. Do not treat tests as executed or passing.

## Latest UI code checkpoint — 2026-12-01

- Latest UI code commit: `ea1b03fc6adcbd3218849e8cdcc303c77ce689ff` (Recipient empty-library state and tests).
- GitHub connector returned no workflow run for this commit. Android compile, Robolectric and device acceptance remain unverified.

## Latest Android CI observation — 2026-12-01

- Android validation run `46541288842` (run 526) failed; the job response had `steps: null` and no job log URL, so no Kotlin/compiler/Robolectric output was available. Keep code unverified and do not retry this failed task unless the Owner reopens it.


## Owner profile entry — 2026-12-01

- Added Owner-only profile icon in the main header and a compact dialog showing canonical identity/role, session status and a plain-language security explanation. Recipient and Chats headers are unchanged.
- Added a Compose regression test for dialog content and dismissal.
- Android validation run `46541543555` was active at Gradle setup for the code commit; the subsequent test commit needs validation. Do not mark the test as passed until run output is available.

## Owner profile implementation detail — 2026-12-01

- Owner profile icon is Owner-only and accessible; dialog uses the compact FolioVault brand mark and explains identity, session status and registered device-key binding.
- Dialog dismisses when navigating away from Owner.
- Regression test added. CI run `46541604304` was still at unit-test step for the earlier test commit; subsequent UI refinements remain unverified pending workflow results.

## Owner profile action regression test — 2026-12-01

- Owner profile header action is a reusable composable with an accessible label; added a Compose callback test.
- Latest application/test commit: `197e57fb9daab146a28a5ee326ed99fe5314e43d`; validation not yet available for this commit.


## Request-draft failure handling — 2026-12-01

- Fixed the declined-request composer so it no longer clears the user's opening draft immediately after invoking the request callback. The draft remains until the UI receives server state confirming a pending/accepted request.
- Added a Compose regression test that submits a declined-request draft and asserts the text remains visible before server confirmation.
- Code commits: `8c363b0504e93603120142f2e68352fd3ee61e08` (UI fix), `db4658b874f3db7797dcc5b736fbc6f93c4f5ed5` (test).
- Android run `46541920749` on the earlier app/test checkpoint reported the unit-test step failed; the log download returned `BlobNotFound`, so the exact failing assertion is unknown. Its APK assemble step was still running at last check and no artifact was listed. No test/build pass is claimed for the latest commits.


## Messenger inbox search — 2026-12-01

- Added local inbox filtering by recipient name, document title and existing thread preview. It performs no network request and does not change grant/device authorization.
- Added a Compose regression test for matching and nonmatching conversation rows.
- Latest app/test head: `07f578099a5f5aca1b36bb272254b6bb99e79b18`. No workflow run was returned for this commit at the last check; test execution is pending/unverified.


## Chat send acknowledgement edge case — 2026-12-01

- Updated the sent-draft acknowledgement effect to observe both approved messages and the moderation review queue. It now clears the local draft when the server echoes a submitted message into either collection, while excluding pre-existing message IDs from the match.
- Added a Compose regression test for a message echoed into the review queue.
- Latest app/test commit: `a2e0a68b98b2059920be0d65cf6b5920077ac154`. Workflow status not yet returned for this commit; verification remains pending.


## Chat request authorization UI guard — 2026-12-01

- The message composer is now rendered only when the request is accepted and the thread is not marked permanently banned. Pending/declined requests use their request-specific controls instead of exposing a regular message composer.
- Added a Compose regression test asserting that a pending request cannot display the chat composer.
- Latest app/test commit: `5a110f9464925796bdbf3013c182ec6424659615`. Android validation for this commit has not been returned; this is a source-level correction, not a verified build.


## Grant/device chat-state isolation and responsive inbox — 2026-12-01

- ChatThreadCard now keys drafts, pending-send acknowledgement, report/block/reset dialogs, warning dismissal and message-list scroll state by the grant/device state key rather than the shared display title. This prevents Recipient drafts/dialog state from carrying between different document/device threads with the same “FolioVault Owner” title.
- The Messenger inbox content is constrained to a centered 760dp maximum width on wider displays while preserving full-height thread layout.
- Added a Compose regression test for draft isolation between two device keys.
- Latest app/test commit: `bcc6539eb9aa92200c9724b4e76839b1822cd757`. No workflow run was returned for this latest commit. Validation is pending.


## Latest responsive/accessibility source checkpoint — 2026-12-01

- Recipient document metadata rows now wrap long values within allocated label/value widths.
- Messenger content is centered and capped on wider displays; the Owner and Recipient document workspaces already use bounded content widths.
- Latest code commit for this source checkpoint: `45efd8fc032902384f755f31e9b2018d6cf5e96b` (followed by documentation commits).
- Android validation run `46543547771` (run 564) was queued behind earlier run 554. Device, keyboard, large-font, landscape, screen-reader and reduced-motion acceptance remain unperformed.


## Latest CI correction — 2026-12-01

- Android validation run `46543145065` (run 554) completed the unit-test step with **failure**. The job log download returned `BlobNotFound`, so the exact failing test/assertion is unavailable. APK assembly remained in progress and no artifact was listed at the latest observation.
- Android validation run `46543547771` (run 564), triggered for the latest code checkpoint, remains queued behind run 554. No latest-head build/test result is available.
- Per the Owner's no-retry workflow, the failed unit-test task is recorded and not rerun. Later run 564 is the queued validation for the subsequent code changes, not a manual retry of the same run.


## Inbox state coverage and remaining verification — 2026-12-01

- Inbox code-level states now include no-conversation messaging, search no-results, per-thread Loading status and network-error preview; the UI checklist records these as implemented. Server-backed unread counts remain unavailable and are not fabricated.
- Latest code commit remains `721350058caf6be5edcfbac76cab4a7723f1bf90`; later commits are documentation-only.
- Run 554 `46543145065` unit-test step failed; logs are unavailable (`BlobNotFound`) and APK assembly is still in progress. Run 568 `46543728107` is queued for the latest code. No test/build artifact has been produced for the latest checkpoint yet.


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


## Run 604 result — durable continuation state (2026-12-01)

- Latest PR source/test head validated: `a61ba2477e425f9c67aef0fe14fa75603ac640f6`; run 604 `46555625276`.
- Main Kotlin compilation and debug APK assembly/verification/upload succeeded. Robolectric finished **50 tests, 9 failed**: selectedChatHeaderKeepsRefreshAction; chat draft does not carry across grant device state keys; owner revoke grant device and disable actions require confirmation; sent draft clears when server echoes message into review queue; protected PDF viewer presents pages in one continuous vertical list without navigation controls; recipientNotificationMarkReadUsesItsOriginatingBinding; storage inventory hides raw encrypted object keys until advanced details are opened; viewer state controls FLAG_SECURE requirement cleanly; private chat renders aligned message content and seen state.
- The debug APK is available as a test artifact, not a validated release or passing UI build.
- Run 604 was not rerun. Under the Owner's rule, treat the failed validation as recorded and move to independent tasks rather than retrying the same task.
- Latest current-status file: `docs/ui-first-current-status.md`. PR #7 remains Draft/Open/Unmerged; no device acceptance, merge, production deployment or destructive action has occurred.


---

## Current execution checkpoint — 2026-12-02 (supersedes older dated status notes)

- Owner's current rule: finish all implementation, configuration, integration and documentation work first. **Do not run tests, dependency audits, security scans or migration validation until one final A-to-Z testing phase.**
- Android and backend validation workflows have their test stages gated. The manual workflow `.github/workflows/final-a-to-z-verification.yml` calls backend validation first, then Android unit tests/build verification; it requires explicit `run_final_tests=true`.
- The complete not-yet-run test plan is `docs/final-a-to-z-testing-plan.md`.
- Render staging service `foliovault-staging-api` is Live and points to the separate Neon staging project `foliovault-staging`; migrations are at `0015_capture_policy_state`; private Neon Object Storage bucket `uploads` is configured. This is staging only.
- Debug APK artifact from run **46814806387** was assembled, SHA-256 verified and uploaded (21,486,764 bytes; digest `c7f30dc51d58c69cd66f26697a355f4dbba37fe02a758b988e3bc5accfd90ab8`). That run's tests occurred before the current test freeze and are historical; do not rerun them now.
- A subsequent Android workflow **46823527782** is currently building/assembling an APK because the workflow configuration changed. It is not executing unit tests; allow it to finish before further commits to the same branch because concurrency can cancel active runs.
- Remaining external/Owner blockers: Firebase project and `google-services.json` for app-closed FCM; premium UI redesign/visual acceptance through the planned Google AI Studio handoff; physical Android device acceptance; Android Key Attestation requires approved trusted verifier hosting, production app-signing identity and device policy before implementation can be safely completed.
- AI chat, expanded moderation/violation handling and banning remain OFF/DEFERRED on the master checklist. Do not delete their backlog entries.
- PR #7 remains Draft/Open/Unmerged. No production deployment, merge, release APK, destructive storage cleanup or physical-device acceptance is claimed.


## Owner instruction — 2 December 2026, 12:21 Bangladesh time

- Complete all non-testing implementation/configuration/documentation work first; perform one full A-to-Z testing phase only at the end.
- Android/backend test stages are gated behind explicit final-verification dispatch/call with `run_final_tests=true`. Do not start tests, audits, security scans or migration validation before final authorization.
- Existing Android run **46823527782** was still assembling the debug APK at the last check; artifact verification/upload pending, unit-test stage not started. This run is build-only under the current push event.
- Current staging facts supersede older Render-blocked notes: Render staging is Live on separate Neon project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket. Production remains untouched.
- Remaining external/Owner dependencies: Firebase config for FCM; trusted verifier hosting + production signing identity + supported-device policy for complete Key Attestation; Google AI Studio premium UI redesign/acceptance; physical Android acceptance.
- Keep AI chat, extended moderation/violation handling and banning OFF/DEFERRED. PR #7 remains Draft/Open/Unmerged. No release APK, merge, production deployment, or destructive storage action is authorized.


## Superseding checkpoint — 2 December 2026, after non-test implementation + premium UI pass

- Owner instruction: complete all non-testing work first; perform one comprehensive A-to-Z test phase at the end. No new tests, audits, security scans or migration validation were started during this continuation.
- Android run **46823527782** completed successfully as a **build/artifact-only** run: debug APK assembled, artifact verified and uploaded; unit-test and test-report steps were **skipped**. Artifact: `foliovault-debug-apk`, 21,486,765 bytes, SHA-256 `d8560083abd56561ee3a3665646902386ee16e5dda6e3fce88c3a95cd8d617f3`. [Actions run](https://github.com/SH55052/foliovault-backend/actions/runs/46823527782). This artifact is from commit `2a3292ea16b9f8b748c4fd050c23173650d6e7c9`, before the premium UI edits below; it is not the latest UI build or a release APK.
- **Premium UI code pass completed last:** shared premium workspace hero added to Owner, Recipient library and Chats; Owner dashboard actions simplified around the hero; status chips/cards refined; Owner overview metric tiles polished. Changes are committed on PR #7. The latest UI edits have not been compiled or visually/device verified yet; that belongs in the final A-to-Z phase.
- PR #7 remains Draft/Open/Unmerged. No merge, release APK, production deployment/migration, production secret change or destructive storage action.
- Staging remains Live on separate Neon project `foliovault-staging`, migration head `0015_capture_policy_state`, private `uploads` bucket. Staging roundtrip/integration validation is deferred to final A-to-Z.
- External/Owner dependencies: Firebase config for FCM; approved trusted verifier/signing identity/device policy for full Key Attestation; Owner physical Android acceptance. AI chat, extended moderation/violation handling and banning remain OFF/DEFERRED.
