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
| FV-BAN-001 | Global Device Ban persistence across restart | IN_PROGRESS | Verify persisted server/device state and Android restart/recovery tests on exact current head. |
| FV-FUNC-001 | Activation-code lifecycle and expiry | NOT_STARTED | Verify and complete 24-hour TTL, single-use/renewal rules, owner/admin approval, and API/client consistency. |
| FV-FUNC-002 | Owner session lifecycle | NOT_STARTED | Verify 24-hour owner session expiry, refresh/renewal behavior, and error propagation across server and Android client. |
| FV-FUNC-003 | Recipient-first chat workflow | NOT_STARTED | Verify recipient initiates chat; owner accepts/rejects; enforce policy consistently in API and app. |
| FV-FUNC-004 | PDF upload, page processing, storage and quota accounting | NOT_STARTED | Trace upload-to-storage-to-page-processing lifecycle, limits, quota accounting, failures, and recovery. |
| FV-FUNC-005 | Document ban vs global device/system ban | NOT_STARTED | Verify document-only restriction is isolated from persistent device/system ban and owner/admin restoration. |
| FV-FUNC-006 | PDF AI Assistant privacy/provider/cost gate | NOT_STARTED | Verify consent, data minimization, provider controls, cost limits, and that protected PDF content/keys/tokens are not exposed without explicit approved design. |
| FV-FUNC-007 | Functional regression and current-head CI | IN_PROGRESS | Revalidate current PR/head/workflows; run targeted backend/Android tests and fix only evidenced functional regressions. |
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
