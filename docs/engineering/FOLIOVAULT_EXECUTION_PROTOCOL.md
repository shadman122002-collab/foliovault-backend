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
- The application workspace is Light Mode only. The Mother Theme is premium glass integrated with natural atmosphere, not generic white Material cards and not indiscriminate transparency.
- Keep these identities distinct: FAV Natural Glass Gradient; Milky Opalescent Vault shell; Blue System Core. FAV is a nature-plus-glass reference, not the vault shell.
- FAV treatment keeps the forest/nature scene perceptible while a localized deep, scene-matched gradient gradually fades lighter and more transparent into the scenery. Do not replace it with a flat opaque overlay or expose an ungraded busy photo behind text.
- Apply macOS Liquid Glass, Windows Fluent/Mica/Acrylic, KDE Plasma, COSMIC/Pop!_OS, GNOME and Android adaptive principles as real material, hierarchy, navigation, motion, accessibility and layout behavior—not name-drops or direct OS copies.
- Follow the supplied cinematic vault-entry sequence. The global app remains light; the vault scene may use localized titanium/metal contrast and warm illumination. See `FOLIOVAULT_USER_SOURCE_VAULT_SEQUENCE_ADDENDUM_2026-12-11.md`.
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
