# FolioVault Project Control Workspace

This directory is the persistent project-management layer for FolioVault. It exists so work does not depend on one ChatGPT conversation or on remembered summaries.

## Source-of-truth hierarchy
1. Current repository source and Git history for implemented behavior.
2. `docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md` for the detailed engineering record and evidence history.
3. Files in this directory for active task state, user-resource traceability, decisions, and session handoff.
4. Original user-supplied research, scripts, images, and guidelines as binding design/engineering inputs. A summary is not a substitute for inspecting the originals.

## Operating rules
- Work only on the authorized working branch unless the user explicitly approves otherwise.
- Never merge, deploy, mutate production, run a live migration, change production secrets, or perform destructive storage actions without explicit approval.
- Do not invent requirements or make unapproved product/design decisions. Record unresolved conflicts and ask only when a decision is genuinely required.
- Every task must have an ID, an explicit acceptance criterion, a status, and evidence. "Implemented" is not "verified".
- Every source-material item must be registered and individually inspected before it can be marked inspected. No blanket completion claims.
- Every meaningful change must update the task ledger and Master Work Record, with commit/test/screenshot evidence where applicable.
- A new chat must begin by reading this directory, the Master Work Record, the latest validation addendum, current PR/head, and relevant source materials before continuing.
- Keep secrets, tokens, signing credentials, private keys, and protected user content out of these files.

## Files
- `TASK_LEDGER.md`: active work and acceptance status.
- `RESOURCE_REGISTER.md`: source documents, scripts, image sets, and inspection evidence.
- `DECISION_LOG.md`: approved decisions, constraints, and unresolved conflicts.
- `SESSION_HANDOFF.md`: exact resume instructions and current verified checkpoint.

Last initialized: 2026-12-14.
