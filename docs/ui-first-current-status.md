# FolioVault UI-First Current Status

**Updated:** 1 December 2026  
**PR #7:** Draft/Open/Unmerged — `ui-first-messenger-profile-20261201`  
**Current head:** `b62eff1a012d448483825e76923875a2951e6c34`

## Current work
- Inbox/read receipts: background/inbox refresh uses `mark_read=false` for approved messages and moderation review queues; selected-thread open uses `mark_read=true`. Recipient query params are included in the signed PoP canonical request. Badge counts unread incoming approved and pending-review messages.
- Motion honors system animator scale for brand entrance, request CTA and app-tab transition.
- Capture warning copy accurately states server capture strike/ban enforcement is not active; local counter is not enforcement.
- Upload progress helper clamps sent bytes, avoids fake 100% when total is unknown, and has regression tests for start/midpoint/99/completion/overrun/negative/unknown.
- Typography covers all Material 3 slots with Newsreader, Plus Jakarta Sans and JetBrains Mono.

## Validation
- Android run 685 (`46635784648`) validates the latest workflow revision/current PR head; queued at last check. No current-head test/build/artifact result yet.
- Run 647 failed unread badge test assertion (tagged Surface versus text semantics); fixed in commit `40e5ae96e3d69c5bb5a28907bf6aad83e86da531`.
- Run 660 failed Kotlin compilation with an accidental unresolved `queryItems` reference in an unrelated request; fixed in `c627c4a656e9c081276b8ed902c08d0bef58bfd5`.
- Run 652 log retrieval returned `BlobNotFound`; exact failure unavailable. Do not manually rerun these old runs.
- Backend PR #4 run 489: 69 pytest passed, dependency audit/Bandit passed, PostgreSQL 18 migrations passed; SQLite migration validation failed at existing migration 0014 (`NotImplementedError`). This blocker is skipped.

## CI workflow correction
- Android workflow concurrency previously included `github.sha`, preventing same-branch runs from cancelling one another. Branch/PR concurrency group is now used.
- Debug APK assemble/verify/upload steps are guarded against cancellation so superseded runs do not continue building after tests are cancelled. CI debug APK is not release APK.

## Next
Continue assistant-executable pre-APK tasks from the consolidated Master Checklist and Sections 1–11 ledger. Owner performs physical Android acceptance separately. No merge, production deployment/migration or destructive storage action without explicit approval.
