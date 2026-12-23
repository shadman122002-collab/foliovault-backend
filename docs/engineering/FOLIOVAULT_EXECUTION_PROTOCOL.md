# FolioVault — Persistent Execution Protocol

**Authority:** User-mandated project workflow.  
**Canonical repository:** `shadman122008/foliovault-backend`  
**Active branch at creation:** `work/folio-ui-source-completion-20261209`  
**Purpose:** Prevent source loss, repeated restarts, untracked work and UI implementation that diverges from the user's supplied materials.

## 1. Mandatory resume procedure

Whenever FolioVault work is resumed in any chat:

1. Read this protocol before proposing or changing anything.
2. Read `FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md` and `FOLIOVAULT_CONTINUATION_CHECKPOINT_2026-12-10.md`, then `FOLIOVAULT_CURRENT_SOURCE_TRACEABILITY_AUDIT_2026-12-11.md`, `FOLIOVAULT_SCREEN_BY_SCREEN_REFERENCE_AUDIT_2026-12-10.md`, `FOLIOVAULT_VIEWMODEL_UI_ACTION_TRACEABILITY_MATRIX_2026-12-11.md`, and any newer addendum linked from them. Do not reference a `FOLIOVAULT_RESUME_CHECKPOINT_2026-12-11.md`; no such path exists in the current repository tree.
3. Query GitHub for the live PR #8 state, working-branch HEAD, base `main`, and current source files. Do not rely on an old SHA from memory.
4. Search the user's Library for FolioVault materials and list the relevant folders recursively. Read source documents, text, DOCX/PDF and research files; extract ZIPs and inspect their contents. Open each governing image individually, not only filenames or contact sheets.
5. Record the exact source path/name, what it controls, the screen/component it maps to, and whether it is implemented, source-reviewed, rendered, tested or accepted.
6. Continue from the live branch state. Do not restart completed deletion, research or implementation tasks. Never ask the user to re-send materials already present in the Library.

If a source is inaccessible, record the exact unavailable path and continue with independent work. Never claim that an inventory or review is complete unless every relevant item and page/image has actually been checked.

## 2. Source-of-truth hierarchy

- Explicit, latest user instructions and user-supplied raw materials take precedence over assistant-authored summaries, interpretations and design decisions.
- Governing inputs include `Pasted text(2).txt`, `refimg.zip`, `FAV/fav.jpeg` inside that archive, `01-Full-App-Reference.png`, `02-Light-Mode-Reference.png`, the engineering/UI charter, the master completion checklist and the saved research documents.
- Supplementary material includes the extracted reference ZIPs, reference atlases, design boards, visual research package and later research addenda. Do not silently omit them.
- If two sources appear to conflict, identify the exact conflict and resolve it using the latest explicit user direction. Add a dated decision record; do not silently substitute the assistant's preference.
- The uploaded `Pasted text(2).txt` ends with a context-window truncation marker. Do not invent requirements beyond the available text.

## 3. Non-negotiable UI rules

- The previous UI is rejected. No old layouts, navigation, component compositions, visual styling, reskin or light modification may be reused as the new UI.
- The old UI deletion step has already been performed on the working branch. Verify current Git state, but do not repeat deletion or restart from that step.
- Preserve only necessary API/repository contracts, security, cryptographic/device binding, data models and verified business logic. Build the replacement presentation from the user's references.
- Liquid Glass is the Mother Theme: a distinct translucent, backdrop-aware material and interaction system integrated with the natural atmosphere. It is not synonymous with a Light Mode colour scheme or with Milky Opalescent Vault materials.
- The earlier “Light Mode only” restriction is superseded by the user's 12 December 2026 clarification. Do not treat Light Mode as the product identity or an immutable requirement. Colour-scheme policy is separate from the Liquid Glass material system and must preserve accessible contrast.
- Keep these identities distinct: FAV Natural Glass Gradient; Milky Opalescent Vault shell; Blue System Core. FAV is a nature-plus-glass reference, not the vault shell.
- FAV treatment keeps the forest/nature scene perceptible while a localized deep, scene-matched gradient gradually fades lighter and more transparent into the scenery. Do not replace it with a flat opaque overlay or expose an ungraded busy photo behind text.
- Apply macOS Liquid Glass, Windows Fluent/Mica/Acrylic, KDE Plasma, COSMIC/Pop!_OS, GNOME and Android adaptive principles as real material, hierarchy, navigation, motion, accessibility and layout behavior—not name-drops or direct OS copies.
- Follow the supplied cinematic vault-entry sequence. The vault scene may use localized titanium/metal contrast and warm illumination without changing the separate Liquid Glass navigation material. See `FOLIOVAULT_USER_SOURCE_VAULT_SEQUENCE_ADDENDUM_2026-12-11.md`.
- No AI-generated imagery as final production assets. Do not substitute random web images for user references. Any production photography must be authentic, individually provenance-checked and licensed, with creator, exact source URL, license, date, checksum and intended use recorded. User reference screenshots are design references, not automatically production wallpapers.
- Keep dense text, lists, forms, messages, metadata and PDF pixels readable on stable surfaces. The protected PDF page must remain matte and unmodified by glass, tint, blur or decorative effects.
- Owner and Recipient are mutually exclusive top-level experiences. Never display both workspaces together.
- No fake folders, documents, contacts, counts, unread states, activity, server metrics, upload progress or unsupported features. Use real API-backed state only.

## 4. Functional and security invariants

- One protected PDF grant is allocated to one Recipient/device binding. Separate PDFs are assigned separately; do not silently share the same PDF grant with multiple recipients.
- Preserve backend authorization as the authority. A visual vault animation never grants access.
- Recipient receives protected rendered page images, not raw source PDFs or document keys. Preserve memory-only handling, privacy veil and `FLAG_SECURE` behavior.
- Upload progress must reflect actual bytes. On upload failure, discard URI-backed source closures and require the Owner to reselect the failed PDF; do not retain PDF bytes/URIs for retry.
- PDF preparation must finish server-side before the prepared continuous vertical reader is presented. Track real preparation progress and meaningful errors; do not leave users in an indefinite spinner or load page tiles as unrelated independent screens.
- Preserve the integrated Reader Lamp: body, cable, bulb and page illumination share one state; the cable fully retracts when off; PDF bitmap pixels remain unchanged. Break/bedtime controls must perform their stated behavior.
- Keep the user's private/free operating constraint: no paid spend and no user-owned PC/server running 24/7. Do not introduce a paid dependency or hosted service without approval.

## 5. Work order and verification gates

The latest user-mandated execution order supersedes the earlier UI-first sequence recorded in historical sections below.

1. Progress WS1–WS9 according to the live Task Ledger. Independent tasks across workstreams may proceed in parallel; a dependency or acceptance gate blocks only the work that actually depends on it. Never mark a workstream accepted until its own required evidence is complete.
2. Reuse valid existing implementation and evidence. Inspect the live branch, exact source SHA, tracker and acceptance artifacts before changing anything. Do not redo completed tasks or treat source presence, historical CI, skipped jobs or a runnerless workflow as acceptance.
3. For each workstream, define its evidence-backed scope and acceptance conditions from the authoritative task records and user requirements; implement concrete defects, add focused regression tests, run the required current-head build/tests, inspect logs/artifacts and update the Master Work Record, Task Ledger and Session Handoff.
4. Keep each workstream's status current and evidence-based. WS1 — Authentication and Account Security — remains IN_PROGRESS / NOT COMPLETE at the latest recorded checkpoint. Do not assume WS2–WS9 are NOT_STARTED merely because WS1 is open; read their current ledger entries and advance independent work without bypassing dependencies or owner-controlled gates.
5. UI/appearance redesign and UI acceptance are deferred until after the nine core workstreams have been completed and accepted. When that later phase begins, follow the fresh user-authorized design direction and the non-negotiable UI rules in Section 3; do not resume the superseded UI-first plan or reuse rejected appearance implementation.
6. FolioVault AI Tutor and AI PDF Assistant remain separate, future, disabled features. Do not integrate providers, send protected content to external AI services, or treat AI work as part of these nine core workstreams without a separate authorization and completed privacy/provider/age/cost gates.
7. A source edit is not a test pass. A historical test pass does not validate later source. A runnerless or skipped workflow did not execute. Never mark a task VERIFIED or a workstream ACCEPTED without the exact required current-source evidence and independent/external evidence where specified.
8. If hosted CI cannot allocate runners, preserve the failure evidence, stop unchanged retries, and continue only independently executable work within the current workstream. Resume exact-head CI when a genuinely available runner or a different approved execution environment is evidenced.
9. Do not merge the PR, deploy or mutate staging/production configuration, run database migrations or SQL writes, provision/change secrets, create/rotate release keys, sign a release, or delete/alter storage data/objects without the separately required explicit authorization. The broad WS1–WS9 request does not waive these controls.

## 6. Durable record requirements

At the end of each work session, update the repository with:
- live branch HEAD and PR state;
- exact commits and files changed;
- source references followed;
- completed, in-progress, blocked and not-started items;
- source-level checks actually performed;
- tests/builds/screenshots/APKs actually run or explicitly not run;
- exact next task, including file path and acceptance criteria;
- server/PDF/API errors still open.

A source read-back or delimiter scan is not a compile. A passing historical CI run is not evidence for the current HEAD. A source implementation is not rendered/device acceptance. Never mark an item complete before its required verification passes.

## 7. Current continuation pointer

At protocol creation, PR #8 is open, draft and unmerged on `work/folio-ui-source-completion-20261209`; the latest source change is recorded in the 11 December checkpoint. Read the live GitHub state before any subsequent write. The next assistant must continue from the latest checkpoint and must not restart old-UI deletion or repeat the initial design explanation.


## 8. 11 December 2026 — mandatory expanded completion record

Read `docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md` before resuming. It is the durable master status and post-APK handoff record.

The user has clarified that APK delivery is **not** the end of FolioVault. Five or six substantial stages remain after APK handoff, and the final testing stage is enterprise-level security assessment. The master work record consolidates the post-APK sequence: artifact handoff/integrity, Owner-run physical-device acceptance, staging end-to-end integration, performance/reliability/recovery, production readiness, and final authorized enterprise security assessment. The exact wording of every intermediate item in the truncated source TXT must not be invented.

This latest direct user instruction supersedes any assistant assumption that APK is project completion and any conflicting ordering in older assistant-authored summaries. Keep the 8 December seven-gate handoff as historical governance evidence, but reconcile it with this latest user direction before reporting a final project sequence.

**Visual correction:** Liquid Glass is the Mother Theme and remains entirely distinct from Milky Opal. FAV Natural Glass Gradient is a third separate treatment. Nature scenery is a separate background layer. Never mix these three identities.

**Current source fact:** PR #8 current head at the time this record was created was `ac69285b7c1a3daeb7614d381a0d6af23ea84a9c`, whose latest commit separates Messenger Liquid Glass from Milky Opal and adds subtle nature atmosphere. No workflow runs or combined statuses were returned for that exact HEAD. Re-query live GitHub on every resume.


---

## 9. 11 December 2026 — new mandatory per-task Master Work Record rule and branded multi-model AI workstream

### Mandatory work-record discipline (latest user instruction)

At each FolioVault resume:
1. Read the Master Work Record and this protocol before work.
2. Re-query the canonical GitHub repository, PR #8, branch HEAD, base main, and workflow evidence.
3. Identify the next incomplete task from the live source and Master Record; do not restart completed tasks.
4. After every substantial task block, update FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md before moving to a different independent task. Record source reads, research, edits, code changes, failures, blockers, tests, actual outputs and next steps. Do not leave work as chat-only progress.
5. Before ending the session, append a final exact-state checkpoint with current branch/PR/head/base, commits, changed files, tests actually performed (or not performed), blockers, and the next unfinished task.
6. If no repository change was made, record that explicitly with the reason and the research/source conclusion.

The Master Work Record is the single durable cross-chat source for what has actually happened. The protocol is a workflow pointer; it does not replace the detailed task history. Never mark plans as implementation, static source review as runtime verification, skipped CI as pass, or APK handoff as overall project completion.

### New AI workstream: FolioVault-branded Multi-Model Engineering Education System

The user has expressly instructed that FolioVault should not use a normal generic one-model chatbot. Design an advanced FolioVault-owned product layer with its own approved FolioVault logo/identity, multi-model orchestration, specialist routing, research tools, deterministic maths verification and isolated programming lab. FolioVault owns the UI/orchestration/tools/education workflow, not third-party foundation model weights; do not claim that it is a custom-trained foundation model unless one is actually trained and owned.

Required subjects: EEE, engineering mathematics, physics, mechanical engineering, programming/software and English. Required behaviours: teach foundations through advanced topics, solve with derivations and verification, bilingual English/Bangla explanation, online research with citations and dates, programming explanations/debug/testing, progressive practice and concept-gap diagnosis.

Recommended logical architecture:
- Server-side FolioVault AI Gateway / orchestrator and provider/model adapter registry.
- Main tutor model plus selective specialist/reviewer model routing; do not call every model for every turn or mistake model agreement for proof.
- Research retrieval/search with primary-source preference, dates and visible citations. Search provider quotas/terms are separate from free model inference.
- Deterministic mathematics engine (evaluate SymPy and numerical tools), with substitution, dimensions and units checks.
- Bounded engineering solvers for explicitly validated equation classes.
- Strictly isolated code execution sandbox with CPU/memory/time/output limits, no secrets, privileged host access or unrestricted network.
- Evaluation harness across subject domains and English/Bangla; score correctness, reasoning, units, citations, code tests, latency, quota exhaustion and privacy.
- FolioVault logo/brand in product UI; provider attribution and model license terms remain respected.

Existing protected-PDF restrictions remain absolute: no PDFs, page images, extracted protected-document text, keys, activation/share codes, credentials, tokens or private keys sent to external model providers. Education Tutor and protected-PDF Assistant are separate features. AI cannot authorize or decide device/document access, bans, sessions or renewal.

### Provider research status

Read FOLIOVAULT_AI_EDUCATION_ASSISTANT_FREE_PROVIDER_RESEARCH_2026-12-11.md and its latest addendum before any AI implementation. Current initial candidate is Cloudflare Workers AI only for further legal/account/privacy/quota review, not yet approved for production. Its current free allowance is limited to 10,000 Neurons/day, with daily requests failing after exhaustion; some models require paid access. Potential technical evaluation candidates at the cited checkpoint are GLM-4.7-Flash and Gemma 4 26B A4B; verify model availability, free eligibility and terms again before use. Cloudflare AI Gateway core controls are free but do not make third-party model inference free. Mistral API Free-mode documentation is inconsistent; GitHub Models retired 30 July 2026; NVIDIA NIM free endpoints are non-production; Hugging Face Free inference credits are absent in the newest pricing doc; Alibaba Cloud new-user credits expire; Gemini API excludes under-18-directed/likely-accessed applications. See source-linked Master Work Record/research addendum for full decision details.

No provider, API key, billing, backend route, AI UI, model adapter or runtime may be integrated until:
- lawful account ownership/authority and age terms are confirmed;
- the provider allows the intended developer and user audience;
- no-cost limit is verified, spend is technically hard-capped at zero, and no payment/auto-billing fallback exists;
- model and search terms, retention, training, data region and subprocessors are reviewed;
- model/subject benchmarks pass;
- age-appropriate safeguards, privacy and consent requirements pass.

Until then status remains: specified/researched only, disabled, not live. This workstream is additional to all existing UI, Gate 3, APK, post-APK, backend, operations and final enterprise security work; it does not reorder or erase them.


## 10. 12 December 2026 — historical supersession note

This section preserves the 12 December record as history only. Its intermediate operating order and UI-first instructions are superseded by the user's explicit 19 December 2026 direction and the current ordered work plan in Section 5. In particular, do not use the historical instruction to resume UI implementation immediately or to let Gate 3 visual acceptance interrupt the nine core workstreams.

Historical notes about the former app presentation, `MainActivity -> com.example.foliovault.presentation.FolioVaultRoot`, Haze, Liquid Glass or prior Gate 3 screenshots are not authority to reuse the old appearance. The user rejected the previous appearance and deferred UI/design until after core functionality. Keep that layer untouched during WS1–WS9 except for specific functional integration changes required by an independently evidenced defect.

## 11. 19 December 2026 — latest user scope and execution authority

1. The user's latest explicit instruction is to complete WS1 through WS9 without requiring strict serial execution. Independent tasks may be progressed in parallel; dependencies and acceptance gates remain binding only for the work they govern. Read the live Task Ledger rather than assuming all later workstreams are blocked by WS1.
2. Finish and verify each task against its own acceptance evidence. Current-head tests must actually execute; historical success, queued workflows, runnerless failures, skipped lanes and source inspection are not passes.
3. The previous UI/presentation layer remains rejected. Do not design, reskin, rearrange, polish or reuse it during the nine core workstreams. Only after WS1–WS9 are accepted should the new UI be built from the user's supplied source materials, with a separate UI/accessibility/responsive/rendering/physical acceptance stage.
4. The FolioVault AI features remain disabled and separately gated. They are not part of the nine core workstreams.
5. Keep PR #8 open/draft/unmerged and do not merge. The WS1–WS9 request does not grant permission to deploy, alter staging/production, migrate databases, run SQL writes, change or provision secrets, create or rotate release keys, sign APKs, mutate storage objects, perform production actions, or waive required independent/physical-device acceptance.
6. Preserve exact evidence and failure history in the Master Work Record, Task Ledger and Session Handoff after each meaningful change. Never report readiness until the complete ordered work and genuine functional acceptance are finished.

Current source checkpoint is tracked in the project Task Ledger and the latest appended Master Work Record section. Re-read the live PR head and workflow status before every consequential repository action.
