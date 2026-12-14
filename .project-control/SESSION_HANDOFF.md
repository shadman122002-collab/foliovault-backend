# FolioVault Session Handoff

## Mandatory resume sequence
At the beginning of every new chat/session:

1. Read this file and `.project-control/README.md`.
2. Read `.project-control/TASK_LEDGER.md`, `RESOURCE_REGISTER.md`, and `DECISION_LOG.md`.
3. Read `docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md` and the latest dated validation addendum.
4. Query live PR #8 and verify branch head SHA, PR state, and current CI/workflow runs.
5. Compare the live head with the last recorded checkpoint. Do not assume previous chat's state is current.
6. Resume the highest-priority incomplete task from the ledger. Do not open unrelated gates or change scope.
7. Before implementation, inspect the exact relevant user source material and existing code.
8. After each meaningful change, update task status and Master Work Record with commit/evidence.
9. At session end, update this file with exact checkpoint, completed work, blockers, and next task.

## Current checkpoint at initialization
- Repository: `shadman122007/foliovault-backend`
- PR: #8 (open, draft, unmerged at last live check)
- Branch: `work/folio-ui-source-completion-20261209`
- Head observed: `3e41c062bc072f9fa57fbf8aa27dee542e135c45`
- No merge/deployment/production migration performed.
- Latest remembered CI evidence: Run #1010, with 5 Android instrumentation failures; this must be rechecked live.
- Immediate next task: verify these control files on the branch, then re-establish exact Library source file references and inspect source materials; do not claim the image/document audit complete until every item has evidence.

## Never do
- Never rely on conversational memory as the sole task ledger.
- Never claim a file, image, test, screen, or requirement was inspected unless there is a corresponding artifact/evidence.
- Never mark a gate complete based on PR prose, an old workflow, or source code alone when rendered/runtime acceptance is required.
- Never overwrite the Master Work Record with a shortened summary; append evidence and preserve history.
