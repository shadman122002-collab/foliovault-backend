# FolioVault Task Ledger

Status vocabulary: `NOT_STARTED`, `IN_PROGRESS`, `BLOCKED`, `IMPLEMENTED_UNVERIFIED`, `VERIFIED`, `ACCEPTED`, `NOT_APPLICABLE`.

A task may move to `VERIFIED` only when its acceptance evidence is linked. A CI pass on an older commit does not verify newer source.

| ID | Workstream | Current status | Acceptance evidence / next action |
|---|---|---|---|
| FV-CTRL-001 | Persistent project-control workspace | IN_PROGRESS | Create and verify all files in this directory; then read them back from the branch. |
| FV-RES-001 | Inspect design/UI source materials | DEFERRED | Preserve original Library materials as archive; do not inspect for current implementation or use them as design authority until the later UI phase. |
| FV-RES-002 | Inspect old UI reference images | DEFERRED | No old appearance/design reference may be followed or reused. Reassess only if user supplies a new design direction for the later UI phase. |
| FV-RES-003 | Inspect FAV / appearance assets | DEFERRED | No appearance work in current phase; do not use prior appearance references as design authority. |
| FV-UI-001 | Fresh UI/design requirements | DEFERRED | UI/design is last phase. Establish new direction afresh; do not follow or reuse prior appearance/design references. |
| FV-UI-002 | Remove old appearance layer and implement new UI | DEFERRED | Later phase: remove confirmed presentation-only old UI code/assets and build new UI from a fresh direction. Preserve all functional logic. |
| FV-UI-003 | Rendered UI/accessibility/responsiveness/performance | DEFERRED | Run only after the new UI phase begins and implementation is ready. |
| FV-BAN-001 | Global Device Ban persistence across restart | IMPLEMENTED_UNVERIFIED | Backend global-ban cross-document/activation and concurrency tests pass in Run #1008; Android marker/recovery source exists, but full restart/fault-injection/re-ban/unban acceptance is still unverified. |
| FV-FUNC-001 | Activation-code lifecycle and expiry | IMPLEMENTED_UNVERIFIED | Backend 24-hour activation expiry and owner-approved renewal tests pass in Run #1008; complete Android/API end-to-end and deployed-service behavior still needs confirmation. |
| FV-FUNC-002 | Owner session lifecycle | IMPLEMENTED_UNVERIFIED | Added `test_owner_session_has_fixed_24_hour_expiry_and_rejects_expired_token` in commit `9e815edc41f7c961be802080e9b07607abb0f467`. It checks the issued 24-hour expiry window, expired-session rejection on protected Owner API access, and rejection of credential rotation after expiry. Current-head Run #303 is executing; do not mark verified until the test passes. Client end-to-end verification remains open. |
| FV-FUNC-003 | Recipient-first chat workflow | IMPLEMENTED_UNVERIFIED | Backend route-direction and request/accept/message/presence tests pass in Run #1008; full Android interaction/API integration still needs verification. |
| FV-FUNC-004 | PDF upload, page processing, storage and quota accounting | IMPLEMENTED_UNVERIFIED | Backend upload/20 MiB/100-page, managed-storage 4 GB cap, serialized quota, fail-closed inventory and cleanup-retry tests pass in Run #1008; deployed storage and staging behavior remain unverified. |
| FV-FUNC-005 | Document ban vs global device/system ban | IMPLEMENTED_UNVERIFIED | Backend document-ban isolation, global cross-document ban, activation blocking and chat-moderation separation tests pass in Run #1008; full Android recovery lifecycle remains unverified. |
| FV-FUNC-006 | PDF AI Assistant privacy/provider/cost gate | DEFERRED | Not part of the current core-functionality pass; remains disabled until core functionality is accepted and a separate privacy/provider/cost decision is authorized. |
| FV-FUNC-007 | Functional regression and current-head CI | IN_PROGRESS | Run #1008 and Run #300 passed their backend SQLite/PostgreSQL and Android lint/Robolectric/debug-build lanes; Run #300 exact head `ea09fd373b8add39f65b9ac21906694270abb3c1` passed. Current branch head `9e815edc41f7c961be802080e9b07607abb0f467` is under Run #303; verify terminal result. Emulator instrumentation is intentionally deferred in this phase. Push-triggered backend + Android unit validation was enabled in commit a2dff735ff9a0492b9d743d1e81f08191a1ca5a2; confirm its exact-head run. |
| FV-CI-001 | Gate 5 current-head build/test/CI | IN_PROGRESS | Resolve current failing instrumentation tests; record exact workflow run and tested SHA. |
| FV-STAGE-001 | Staging/backend integration | NOT_STARTED | Separate authorized staging validation; no production mutation. |
| FV-SEC-001 | Independent security assessment | NOT_STARTED | Scoped independent assessment and retest evidence. |
| FV-REL-001 | Final release readiness | NOT_STARTED | Production App ID/signer, physical-device acceptance, release build, and all preceding gates accepted. |

## Known latest validation checkpoint
- PR: #8, open/draft/unmerged.
- Branch: `work/folio-ui-source-completion-20261209`.
- Head observed at ledger initialization: `3e41c062bc072f9fa57fbf8aa27dee542e135c45`.
- Later user-context evidence reports CI Run #1010 failed Android instrumentation (9 passed, 5 failed); backend SQLite/PostgreSQL and Android lint/Robolectric/debug APK step passed. Reconfirm live workflow state before treating this as current.
- Debug APK is not a release APK.
- No production merge/deployment or migration is authorized.

## Update protocol
For each task update: record date, prior status, new status, exact commit SHA, file/test/workflow/screenshot evidence, and remaining action. Do not delete failed attempts; append corrections with evidence.


## Scope clarification (2026-12-14)

- Gate 2 is a **fresh UI/presentation-layer rebuild**, not a continuation/reskin of the rejected UI. Start the new UI from the approved source materials; do not use prior UI layouts/components/styles as a base.
- This does not reset the app or imply functional defects. Existing application functionality and valid functional work are retained. Do not open speculative functional/backend tasks; modify functional code only for new-UI integration or a concrete evidenced defect.
- Keep prior UI history recorded, but classify its presentation implementation as rejected/not reusable for the new design. Do not delete historical records or commits.


## Latest priority update (2026-12-14)

- Current phase: **CORE FUNCTIONALITY FIRST**. UI/design/appearance work is deferred until core functionality is completed and accepted.
- Old application appearance/presentation implementation is to be removed in the later UI phase, after classifying presentation-only files and checking dependencies. No old appearance/design reference is to be followed or reused.
- Do not delete original Library materials or historical Git records. They are retained as archive/evidence, not as current design authority.
- Functional task rows FV-BAN-001 and FV-FUNC-001..007 are the current workstream. Validate live state before assuming any listed item remains open; prior completed evidence must be retained and stale evidence clearly marked.


## Functional evidence checkpoint — Run #1008 (source commit 696c6841dd586975fd787d99cbae3ea48ab51491)

- Backend PostgreSQL 18 lane: 66 passed, 1 warning; migration chain reached 0014_storage_quota_lock.
- Backend SQLite lane: 65 passed, 1 skipped, 1 warning; migration chain reached 0014_storage_quota_lock.
- Android lint/Robolectric/debug APK step: passed. Emulator instrumentation: failed; see Master Work Record diagnostics. Do not treat this as a backend functional failure.
- Compared source commit 696c6841 with the current work branch: 22 later commits affect only .github/scripts/android-emulator-validation.sh, project-control files, and documentation; no backend or Android application source files changed. Therefore Run #1008 remains applicable to the current application source for the covered tests, but not to later workflow-only changes.
- This evidence verifies the listed backend test contracts only. Owner session expiry still lacks a dedicated test; Android global-ban persistence/recovery and deployed staging integration remain open.


## 2026-12-14 execution update — Owner session expiry regression

- Verified canonical branch ref and PR #8: branch head now `9e815edc41f7c961be802080e9b07607abb0f467`; PR #8 remains Open / Draft / Unmerged.
- Added backend regression `test_owner_session_has_fixed_24_hour_expiry_and_rejects_expired_token` to `backend/tests/test_api_and_crypto.py`. It asserts the login-issued expiry falls within the observed login window plus 24 hours, then moves the persisted session expiry into the past and asserts protected Owner API access and credential rotation both return `401 OWNER_SESSION_EXPIRED`.
- The change was committed as `9e815edc41f7c961be802080e9b07607abb0f467`. It is not yet test-verified; current-head Main validation Run #303 (`49329992233`) is in progress. Gate 3/UI acceptance Run #1037 was skipped as expected for the functionality-first phase.
- Run #300 (`49272835578`, head `ea09fd373b8add39f65b9ac21906694270abb3c1`) has now been confirmed successful in all three configured jobs: backend SQLite, backend PostgreSQL 18, and Android lint/Robolectric/unit/debug APK. Emulator instrumentation was skipped by workflow design.
- Next: inspect Run #303 terminal jobs/logs. Then continue Android Global Device Ban persistence/recovery validation. No UI/appearance changes, merge, deploy, production migration, or destructive storage action performed.
