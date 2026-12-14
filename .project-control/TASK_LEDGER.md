# FolioVault Task Ledger

Status vocabulary: `NOT_STARTED`, `IN_PROGRESS`, `BLOCKED`, `IMPLEMENTED_UNVERIFIED`, `VERIFIED`, `ACCEPTED`, `NOT_APPLICABLE`.

A task may move to `VERIFIED` only when its acceptance evidence is linked. A CI pass on an older commit does not verify newer source.

| ID | Workstream | Current status | Acceptance evidence / next action |
|---|---|---|---|
| FV-CTRL-001 | Persistent project-control workspace | IN_PROGRESS | Create and verify all files in this directory; then read them back from the branch. |
| FV-RES-001 | Inspect every user-supplied source document and script | IN_PROGRESS | Register each exact file; record complete inspection scope and any truncation. |
| FV-RES-002 | Inspect all 29 JPEGs in refimg.zip individually | NOT_STARTED | Produce a 29-row image register with observations, intended screen/reference mapping, implementation location, and screenshot comparison. |
| FV-RES-003 | Inspect FAV image and confirm its exact file identity | NOT_STARTED | Inspect original image bytes and record crop/composition/scene-matched gradient requirements. |
| FV-UI-001 | Reconcile UI implementation against all source requirements | IN_PROGRESS | Requirement-to-screen/component/source matrix; no design substitutions without approval. |
| FV-UI-002 | Gate 2 source completion | REOPENED_FOR_EVIDENCE | Audit actual source against zero-reuse and every reference; PR description alone is not acceptance. |
| FV-UI-003 | Gate 3 rendered UI/accessibility/responsiveness/performance | BLOCKED_PENDING_EVIDENCE | Exact-head screenshots, instrumentation, adaptive layouts, text scaling, accessibility/TalkBack, reduced motion, reader privacy, and performance evidence. |
| FV-BAN-001 | Global Device Ban persistence across restart | IN_PROGRESS | Verify persisted server/device state and Android restart/recovery tests on exact current head. |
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
