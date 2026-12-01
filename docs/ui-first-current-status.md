## Latest execution checkpoint — 1 December 2026

- Physical device acceptance is Owner-run and excluded from assistant task execution. Continue all assistant-executable pre-APK checklist work without waiting for device tests.
- Run 641 (`46631134059`) on app head `e94782afe578fecb54644f3258b9a571aed46383`: Android unit tests failed; log retrieval returned `BlobNotFound`, so exact test failure is unavailable. Do not rerun.
- Run 641's debug APK assembly, verification and upload succeeded despite unit-test failure. Artifact `15479644115`, 21,448,093 bytes, SHA-256 `69a834af40340f42f28ff4f8b71f2ae0f2aff96bd3f6d827f7aeb3fbda3da744`; expires 8 Dec 2026. This does not count as passing CI or a release/final APK.
- Added complete Material 3 typography coverage (Newsreader, Plus Jakarta Sans, JetBrains Mono) in code commit `a0525f9c3312e6ac5b12ad85bd1d4d19fd535262`. Current code awaits CI; unread badge validation remains unverified after run 641 failure.
- Continue next independent pre-APK task per GitHub Master Checklist. No merge/production/destructive operation without explicit approval.

## Latest verified checkpoint — 2026-12-01 16:48 Bangladesh time

- PR #7 head: `0d264a69ab39edf9361a1fff143175a12b5a676a`.
- Run 635 (`46625961010`) succeeded on this exact head. `testDebugUnitTest`, `assembleDebug`, APK verification and upload all passed.
- Artifact `15475976292`, 21,445,377 bytes, SHA-256 `47f8558c4619cea1ff4087684fc70a2980869086a6eb2ba1e9fe75c40f180742`; expires 8 Dec 2026.
- Automated Android compile/tests/build are completed for this head and are removed from the active incomplete list. Do not rerun unless code changes.
- Physical device acceptance remains unperformed and cannot be claimed. PR #7 remains Draft/Open/Unmerged; production and destructive operations remain untouched.

# FolioVault UI-first current status

Updated: 2026-12-01 16:53 Bangladesh time

## Active branch / PR

- Branch: `ui-first-messenger-profile-20261201`
- PR #7: https://github.com/SH55052/foliovault-backend/pull/7
- State: Draft / Open / Unmerged
- No production deploy, migration, merge, or destructive storage operation has been performed.

## Implemented in source

- Recipient library empty state and Add document entry point.
- Owner overview metric counts registered PDF records, not bucket objects.
- Owner-only profile entry and session/security dialog: **FolioVault Owner / FOUNDER & SOLE OWNER**.
- Messenger inbox-first navigation, local search, responsive width, empty/error states, per-grant/device state isolation, request/message draft acknowledgement, bounded review queue, and compact selected-thread header with Refresh.
- Recipient Request message / Request again entry point.
- Owner Close Chat / Reopen Chat and Recipient Block / Report actions wired to existing server calls.
- Composer is hidden after server-confirmed chat close/block.
- Notification Mark Read now retains the originating binding locally because the recipient notification response omits recipient_id; the transient binding field is not serialized.
- App-wide FLAG_SECURE, Android 15+ screen-recording visibility warning, validated-connectivity banner, and existing Owner storage/profile polish remain in the branch.
- AI remains off/not configured; no third-party AI provider is wired.

## Regression coverage authored

Compose tests cover inbox search, request CTA/draft behavior, composer gating, moderation review queue, grant/device draft isolation, compact header/refresh, Owner close/reopen, chat block composer suppression, and notification read binding.

## Validation

- Run 585 `46545223806`: failed compile. Retrieved logs identified errors in earlier versions of MainActivity, VaultRepository, ChatInboxScreen, DocumentVaultScreen, and OwnerConsoleScreen; later source fixes addressed those compiler errors.
- Run 590 `46549967691`: failed compile and produced no APK. It checked out merge snapshot `5b2b8a4`, before later ChatInbox/DocumentVault/OwnerConsole corrections. No retry was initiated.
- Run 597 `46550579948` on source/test checkpoint `4512bc9b99d96c1b56c4ccbf0e07b6668260f598`: unit-test compilation failed because `assertDoesNotExist` was not available in the configured Compose test API and the test module could not access private `StorageInventoryCard`. The separate `assembleDebug`, APK verification and artifact upload steps succeeded. Uploaded debug APK artifact ID `15441815717`, 21,445,259 bytes; SHA-256 `664243fa2ea95c41bc8cccedd71e82ae85c265a989a3f6e64a8b0adb7566d344`. This APK is buildable but does not constitute passing tests or device acceptance.
- Corrected the test absence assertions to use `onAllNodes...assertCountEquals(0)` and changed `StorageInventoryCard` from private to internal for same-module tests. Fix commits: `b40eab8828c7a6c35affede726e74449f50c6d38` and `2fc83f2bb94555c06655b44546c99fb819fbcd58`.
- Validation for these fixes has not yet returned. No successful unit-test result is claimed.

## Remaining, in order

1. Complete latest CI result; diagnose any available failure output and update the checklist.
2. Physical device acceptance: keyboard/IME, 360dp, large fonts, landscape, screen reader, reduced motion, screen recording warning, and PDF/chat transitions.
3. Finish full premium UI/branding pass and accessibility/responsive review.
4. Server-authoritative capture strike/temporary/permanent registered-key policy shared across PDF/chat/AI; client counter is not enforcement.
5. Resolve notification/read receipt and chat-closed state persistence contracts where server response fields are incomplete.
6. Complete backend/staging work.
7. Resume the prior Sections 1–11 backlog.

## Explicit limitations

- FLAG_SECURE blocks screenshots but suppresses Android's screenshot callback; no screenshot-attempt warning can be guaranteed. External cameras cannot be detected.
- AI remains disabled until provider/model age eligibility, terms, privacy, safety and multilingual review are satisfied.
- Device acceptance has not been performed.


## Latest validation — run 604 (2026-12-01)

- Run 604 `46555625276` validates PR head `a61ba2477e425f9c67aef0fe14fa75603ac640f6`.
- Android main-source compilation succeeded, and debug APK assembly, verification and artifact upload succeeded. APK artifact was produced; it is for device testing only.
- Robolectric completed **50 tests, 9 failed**. Failing tests: `selectedChatHeaderKeepsRefreshAction`, `chat draft does not carry across grant device state keys`, `owner revoke grant device and disable actions require confirmation`, `sent draft clears when server echoes message into review queue`, `protected PDF viewer presents pages in one continuous vertical list without navigation controls`, `recipientNotificationMarkReadUsesItsOriginatingBinding`, `storage inventory hides raw encrypted object keys until advanced details are opened`, `viewer state controls FLAG_SECURE requirement cleanly`, and `private chat renders aligned message content and seen state`.
- Per the no-retry workflow, run 604 was not rerun. This result is recorded as a test failure; it is not a passing validation. The assembled APK does not prove the failed UI behaviors work.
- Device acceptance remains pending. Continue with independent checklist items; do not mark UI phase complete until failures are resolved through the approved workflow and device acceptance is done.


## Latest regression-test corrections — 2026-12-01

- Run 609/611 on the earlier test checkpoint reduced the original nine failures to five. The remaining failures exposed test assumptions/semantics: Owner role text belongs in the profile dialog, storage-object metadata is combined text within a non-scrollable card, and editable text should be read from Compose's EditableText semantics. The selected chat message test now scrolls the LazyColumn by index.
- Updated the regression tests accordingly; source/test checkpoint: `890ab6ddcda0b67191ea1c2142924a53c4d515de`.
- Run 612 (`46563131464`) is validating an intermediate test checkpoint; run 613 (`46563151279`) is validating the latest checkpoint. At this update both are still running through Android unit tests. No latest pass/failure conclusion is claimed.
- Earlier runs 608–611 produced debug APK artifacts despite unit-test failure; these are for device testing only and do not establish test success.
- The latest test run must complete before the UI phase can advance. Physical-device acceptance remains unavailable in this workflow and must be recorded as blocked until an actual Android device is used.


## Run 616 final result — 2026-12-01

- Run 616 `46564031707` validated PR head `1b959e6fcebbc8b7903d869459b73585cf56b7be`.
- Android main source compiled and `assembleDebug` succeeded; debug APK artifact `15447063186` uploaded (21,445,375 bytes, SHA-256 `919b7d5b68ec9e4482a76074b7ad24628c5e05d374230ac728605ec2a4a5c337`). This is a test APK, not device-accepted/release verified.
- Unit tests did not execute because Kotlin test compilation failed at `FolioVaultRobolectricTest.kt:860`: `fetchSemanticsNodes()` now requires `atLeastOneRootRequired`, and its return type is `SelectionResult`, so `.isNotEmpty()` is invalid. No Robolectric pass is claimed. This is the latest known blocker; do not mark UI/Sections 1–11 complete.
- PR #7 remains Draft/open/unmerged. Physical-device acceptance, capture-ban server enforcement, Render staging repair, SQLite migration 0014, FCM, production approval gates and the original Sections 1–11 unresolved tasks remain open.


## Latest continuation — 2026-12-01

- Run 616 `46564031707` failed at Kotlin test compilation (`FolioVaultRobolectricTest.kt:860`): Compose `fetchSemanticsNodes()` now returns `SelectionResult` and requires an argument. No Robolectric tests executed; APK assembly/upload succeeded for that run, but it is not a test pass.
- Corrected all five `fetchSemanticsNodes()` usages in `app/src/test/java/com/example/FolioVaultRobolectricTest.kt` to supported `assertExists()` / `assertCountEquals(0)` assertions. Code commit: `6dcac037d32fde460115d0a2054e36392fdf9f42`.
- Run 618 `46605048403` was already testing the prior docs head `4bb1d9da4c07beba3bdc53e5d9b8f07f3054cf13`; its unit-test step failed, logs returned `BlobNotFound`, and APK assembly was still in progress at last check. Do not rerun it; it does not include the correction.
- Latest branch head after handoff update: `a9b19e80a174a7739cf84d33106dd4591bcd4c3a`. No validation result has yet been returned for the test correction. Tests/build/device acceptance remain unverified.


## Current validation — 2026-12-01, 15:15 Bangladesh time

- Run 625 `46613960692`: compile succeeded; 50 Robolectric tests, 1 failed: chat “Seen” assertion at test line 866. APK assembly/verification/upload succeeded; artifact ID `15469348418` (21,445,373 bytes), built before the latest test fixture change.
- Cause: test used Recipient role for an Owner-sent message with readAt. “Seen” is correctly visible to the sender; corrected test fixture to Owner role in commit `7ff8d3c9e5ad8ad5fa51b1ef27845e5971358005`.
- Run 626 `46615261634` validates the correction; unit tests are in progress. No current-head pass claimed.
- No complete checklist task is removed as DONE based on this failed test run. Code-level features remain implemented/partial until verification. Physical device acceptance and server/staging blockers remain open.
