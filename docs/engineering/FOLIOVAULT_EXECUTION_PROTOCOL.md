# FolioVault — Persistent Execution Protocol

**Authority:** User-mandated project workflow.  
**Canonical repository:** `shadman122007/foliovault-backend`  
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

1. Finish the complete replacement Owner + Recipient UI source implementation, including all screens, actions, states, responsive layouts, vault, Reader and Lamp.
2. Keep Gradle build, lint, unit/Robolectric/UI/instrumentation tests, CI, APK assembly and device verification frozen until the complete UI source milestone is finished. This is the user's staged workflow.
3. After the complete UI source milestone, run section-wise verification, fix failures, then run the final full CI/verification sequence.
4. Only after a successful current-head verification, prepare the APK for the user to open/check. Physical-device acceptance is a later user-run stage.
5. After UI completion, reconcile and repair backend/server issues: health/API 404s, slow response/preparation, PDF opening/rendering, Neon/S3-compatible storage, Render configuration, migrations, notification delivery, security and deployment. Record exact endpoint, status/error, timing, trace/log evidence and affected code; do not invent causes.
6. Do not merge, deploy to production, run production migrations, change production secrets, delete data/objects or perform destructive storage operations without explicit user approval.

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


## 10. 12 December 2026 — user supersession of the historical Gate 3 freeze

The UI-first staging and verification-freeze sections above preserve the original project governance and remain useful as history. They are **superseded for the current continuation** by the user's explicit 12 December 2026 instruction to resume and finish all remaining work, including Gate 3 UI acceptance and Gate 5 software verification/CI/APK validation. The freeze is no longer active.

Current operating order:
1. Continue the live replacement UI and backend source corrections without reverting to the deleted `com.example.ui.experience` prototype. The active root is `MainActivity -> com.example.foliovault.presentation.FolioVaultRoot`.
2. Run the tagged Gate 3/5 validation on the current branch head. Do not wait for or require a second approval to run authorised Android lint/unit/Robolectric/instrumentation/CI/debug-APK checks or SQLite/PostgreSQL18 backend tests/migrations.
3. Fix only evidence-backed failures and re-run the complete suite on the combined head. A run for an older commit does not validate later changes. Inspect logs and artifacts, not only the job status.
4. After software verification, proceed to staging integration and operational checks; then user-run physical-device acceptance; then production-readiness work and independent professional security assessment. APK handoff is a milestone, not project completion.

Still restricted: keep PR #8 open/draft/unmerged; no production deployment/merge, live database migrations, production secret edits, destructive storage operations, paid resource, signing-key generation/rotation or Render workspace selection without separate user approval. Render has one available workspace, `My Workspace`, but it is not selected. Neon SQL access previously returned HTTP 401; no staging/production migration has been attempted.

Theme authority: Liquid Glass is the Mother Theme. Do not describe Light Mode as the identity. Milky Opal vault shell, FAV Natural-Scene Gradient/photo layer and Blue System Core remain separate material systems. The active navigation uses Haze 2.2.0 source-backed `GlassStyle.regular` with `HazeInput.Sources`; fallback paths may simplify optical components. Build/render/performance/contrast evidence is still required. Protected document/chat content is excluded from Haze source capture.

Latest exact evidence is recorded in `docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md`. Always refresh PR/branch/workflow state before work, append every significant outcome to that record and never infer a test result from a plan, a historical run or an intermediate build task.
