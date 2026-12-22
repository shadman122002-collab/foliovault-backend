# FolioVault Decision Log

This file records explicit user decisions and constraints. It is not permission for the assistant to invent additional product decisions.

| Decision ID | Decision / constraint | Authority | Implementation consequence |
|---|---|---|---|
| DEC-001 | Liquid Glass is the mother theme; do not reframe the project as a Light Mode task. | User's later explicit direction | All UI research and acceptance use Liquid Glass as the primary design system. |
| DEC-002 | FAV natural photo + scene-matched gradient + glass composition is a distinct required treatment. | User direction and supplied FAV reference | Do not replace with generic pale gradient or obscure the natural image. |
| DEC-003 | Milky Opal is separate from Liquid Glass. | User direction | No mixing the two visual systems. |
| DEC-004 | Previous rejected UI must not be used as a design foundation; zero UI design reuse. | User's explicit instruction | Preserve necessary backend/API/security behavior, but do not reskin/polish/rearrange rejected presentation. |
| DEC-005 | Inspect all 29 reference images and all supplied text/research before claiming compliance. | User's explicit instruction | Per-item resource register and evidence are mandatory. |
| DEC-006 | No product-wide 18+ audience restriction is approved. | User correction | Do not add such a product restriction. Provider eligibility/consent remains a separate compliance question. |
| DEC-007 | Do not merge to main, deploy, migrate production, change production secrets, or perform destructive storage actions without explicit approval. | User authorization boundary | Keep work on the authorized PR branch; staging and production are separate gates. |
| DEC-008 | No paid hosting or personal PC required to run 24/7. | User requirement | Hosting architecture must respect this constraint. |
| DEC-009 | No interim APK or premature "ready" claim. | User requirement | APK/debug build output is evidence only, not completion. |

## Change control
- A new decision requires explicit user approval when it changes product behavior, design direction, security posture, cost, privacy, data retention, deployment, or scope.
- If source documents conflict, preserve both source references, identify the conflict, apply the latest explicit user instruction where clear, and ask for a decision where not clear.
- Never silently reinterpret a user instruction to fit an implementation already written.


| DEC-010 | The UI/presentation layer must be rebuilt from the beginning; the previous UI is rejected and is not a base to preserve, reskin, polish, rearrange, or reuse. Existing application functionality is not being declared defective or in need of a functional rewrite. | User's clarification on 2026-12-14 | Start UI work from a clean presentation layer using the complete approved source materials. Preserve existing functional behavior and backend/API/security/data logic; change functional code only when a specific UI integration requirement or independently evidenced defect requires it. Do not treat the UI reset as an app-wide reset. |


| DEC-011 | Defer all UI/design/appearance work until after the app's main functionality is completed. Do not follow or reuse any previous UI appearance, layouts, styling, components, themes, assets, or design references as the new design. The old app appearance layer is to be removed during the later UI phase. | User's latest explicit direction on 2026-12-14 | Immediately prioritize core application functionality and functional validation. Keep UI design and appearance cleanup deferred; do not spend current execution time on visual research or UI implementation. Preserve functional code and data/business behavior. Remove only confirmed presentation-only legacy source/assets in the later UI cleanup, without deleting shared functional logic or the user's original Library source files. |


| DEC-012 | On 19 December 2026, the user explicitly expanded the execution request from WS1-only to completion of WS1 through WS9 in one continuous sequential pass. Preserve numeric order: WS1 must pass its required implementation and acceptance gates before WS2; continue through WS9 without repeating already verified tasks. | User's latest explicit instruction, 2026-12-19 | Supersedes the earlier WS1-only scope pause. Does not override existing approval/security boundaries for migrations, deployments, secret changes, production actions, release signing, destructive storage operations, or physical-device/independent-assessment evidence. UI/appearance remains deferred because it is outside the nine core workstreams. |


| DEC-013 | The authoritative FolioVault GitHub account is `shadman122009` and the canonical repository is `shadman122009/foliovault-backend`. Earlier `shadman122007` and `shadman122008` references are stale and must not be used for current account or repository operations. | User's explicit correction on 2026-12-19; verified against the connected account and repository owner. | All GitHub reads/writes, active project records, new commits and future continuation must use `shadman122009`. Re-read live account and repository state before acting. |

| DEC-014 | WS1–WS9 execution is not required to be strictly sequential. Continue independent implementation and validation work across workstreams in parallel; block only tasks whose true dependency or acceptance gate is unmet. This supersedes DEC-012's WS1-before-WS2-through-WS9 ordering. | User's direct clarification on 2026-12-22, reaffirmed in current conversation | Keep each workstream's dependency and acceptance gates intact. This does not authorize production changes, staging deployment/migration, secret changes, signing, destructive storage operations, or independent assessment without their separate approvals. UI/design remains deferred. |


| DEC-015 | On 22 December 2026, the user grants full execution authority to complete FolioVault WS1–WS9 and its required server/app validation, without asking for separate permission for ordinary project operations. This includes staging deployments/migrations, staging environment configuration, and staging test-storage writes needed for acceptance. | User's explicit instruction in the current conversation | Continue execution without repetitive approval requests. Preserve the no-paid-spend and no-personal-24/7-server constraints; keep UI/design and AI PDF Assistant off; do not infer ambiguous historical production-data mappings, expose secrets, or claim physical-device/release-signing/security-assessment acceptance without evidence. Production migration/release steps must still pass safety preflight and data-preservation checks before execution. |
