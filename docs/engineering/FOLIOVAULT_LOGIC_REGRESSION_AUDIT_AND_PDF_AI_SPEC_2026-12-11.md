# FolioVault — Logic Regression Audit and PDF AI Assistant Specification

**Date:** 11 December 2026  
**Repository:** `shadman122007/foliovault-backend`  
**Branch:** `work/folio-ui-source-completion-20261209`  
**Review basis:** Live PR #8 source at head `042789310fd95b35e85bef727c4755cc3cc99fa2`; source-only inspection.  
**Status:** Findings recorded; chat-direction correction and AI feature implementation are not yet complete. No test/build/runtime acceptance is claimed.

## 1. Critical chat-request direction mismatch — confirmed

### User requirement
- The Recipient initiates the first chat request.
- The Owner receives that request and explicitly accepts or rejects it.
- The Owner must not initiate a chat request to the Recipient.
- After Owner acceptance, both participants may exchange messages under the existing conversation policy.

### Current source evidence
- `backend/app/chat_routes.py` defines `POST /api/v1/owner/chat/grants/{grant_id}/requests` (`owner_create_chat_request`) and creates a request with `sender_role="owner"`.
- The same file defines the intended Recipient-origin endpoint `POST /api/v1/documents/{document_id}/chat/requests`.
- `app/src/main/java/com/example/ui/viewmodel/OwnerViewModel.kt` exposes `createChatRequest(grantId, initialMessage)` and calls `repository.ownerCreateChatRequest(...)`.
- Owner accept/reject endpoints exist; Recipient accept/reject endpoints also exist. The shared `_decide` function currently permits the opposite participant to decide either sender's request, which makes the request flow symmetric.
- This contradicts the user's explicit Recipient-first rule. Treat Owner-originated chat request creation and Recipient-side request-decision paths as a confirmed logic defect, not as intended functionality.

### Required correction
1. Remove the Owner create-request UI/action/API path, including the Owner ViewModel and repository/client method after tracing every call site.
2. Retain only Recipient-originated request creation.
3. Retain Owner accept/reject as the only request-decision authority.
4. Reject Owner-originated requests and Recipient accept/reject attempts server-side, even if an old client calls those routes.
5. Permit message sending only after the Recipient request has been accepted by Owner.
6. Add regression tests for: Recipient request -> Owner accept -> both may message; Recipient request -> Owner reject -> neither may message; Owner cannot create a request; Recipient cannot decide a request; wrong document/grant and revoked/disabled/blocked/closed cases.
7. Keep notification/unread/read-receipt behavior consistent with the final request state. A refresh or opening the inbox must not mark messages read unless the actual message-read operation runs.

## 2. Copy activation-code action — verification still required

- The Owner ViewModel stores the freshly issued one-time code in `latestGeneratedCode`, clears it on dismissal, and describes it as shown once.
- The inspected source excerpt does not establish that the visible UI has a working clipboard-copy affordance.
- Do not mark copy-code complete based only on the ViewModel property. Trace the exact generated-code UI, clipboard action, feedback, expiry/dismissal behavior and sensitive-screen handling. If absent, add a real copy action with a clear success/failure acknowledgement; never log or persist the raw code. The code must remain one-time and 24-hour-expiring.

## 3. Quota, size limits and rate limits — distinguish the contracts

- The Android Owner upload path enforces a maximum of 20 MiB per selected PDF. This is a per-file upload bound, not an aggregate account storage quota.
- Backend endpoints use route-specific rate limits (for example, chat request creation is limited to 20/hour and chat message sends to 30/minute in the inspected source). These are abuse controls, not document/storage quota.
- The current Owner storage inventory reports measured usage; the inspected API/UI coverage does not establish a configurable aggregate storage quota, remaining quota, or a quota-enforcement API. Do not display invented storage allowance/remaining values.
- Trace every upload and PDF preparation limit from Android validation through backend schema, request parsing, worker preparation and object storage. Record exact byte/page thresholds, endpoint response codes, and whether the limit is per file, per document, per device, per owner, or per time window.
- Add explicit, user-readable limit errors and tests at boundary values. Never silently truncate a PDF or leave the reader in an indefinite preparation state.

## 4. Separate Device Ban and Document Ban — distinct scopes confirmed in source

- Global device ban is keyed to the registered cryptographic device-key fingerprint and is enforced by `ensure_device_not_banned`; the security addendum records revocation of that key's existing bindings and expiration of their access windows.
- Document/grant ban is separately represented by `DeviceBinding.is_document_banned` and `Document.is_recipient_banned`, and `ensure_document_grant_not_banned` returns `DOCUMENT_GRANT_BANNED`.
- The two scopes must remain separate in Owner UI, backend actions, audit events and user-facing messages:
  - **Ban this device:** block the registered device key across its bound documents; this is not merely a ban on one PDF.
  - **Ban this Recipient on this document:** block only that document/grant; unrelated documents and the device itself remain eligible unless separately device-banned.
- A document ban must not become a global device ban. A device ban must not be represented as a single-document ban.
- The source-level helper/model evidence does not prove every protected endpoint, renewal path, session refresh and recovery path enforces both scopes correctly. Complete route-by-route tests for cross-document isolation, token refresh, chat, page retrieval, renewal, reactivation and Owner unban. Owner unban must not silently revive old grants/tokens.

## 5. New feature — in-reader PDF AI Assistant

### User-visible experience
- Add a small, clearly recognizable AI icon at the side of the protected PDF Reader.
- Tapping it opens a compact, lightweight, dismissible chat panel that does not obscure the page or destroy scroll position.
- The assistant automatically knows the currently visible page number and shows a contextual prompt such as **“Ask a question about page 2”**.
- If the reader scrolls to another page, the context indicator updates to that page. If the user asks about a different page, provide a page selector/explicit page reference.
- Support two distinct modes:
  1. **Ask this page / this document** — answer from the permitted current-page context, identify the page used, and say when the page does not contain the answer.
  2. **Search the web** — explicitly invoke web search, cite sources/links, distinguish external facts from the document's own content, and never send private page text as a search query.
- Preserve conversation context only for the current document/session as permitted; provide clear new-chat/clear-chat and close actions. No AI overlay may alter PDF pixels, page rendering, zoom, scroll or Reader Lamp behavior.

### Provider/model research — 11 December 2026
- OpenAI's current API model directory identifies **GPT-6.2 Astra** (`gpt-6.2-astra`) as its flagship model for complex reasoning and coding; listed standard pricing is $8 per million input tokens and $40 per million output tokens, with a 1.05M context window. The Responses API supports web search for this model.
- OpenAI's Responses API supports PDF file inputs and extracts text plus page images. **Do not use whole-PDF file input for FolioVault**: that would send the protected source document/page imagery to the external model and violate the current security invariant.
- Google's current Gemini API pricing lists Gemini 3.1 Pro as a high-capability multimodal model; the exact currently served model ID and pricing must be rechecked at implementation time. Gemini Search grounding is an alternative, but free-tier data-use terms are not appropriate for confidential protected documents.
- Initial model preference for a quality-first prototype: evaluate GPT-6.2 Astra via Responses API with built-in `web_search`; benchmark against Gemini 3.1 Pro on a fixed, permission-cleared test corpus for Bengali/English answer quality, page fidelity, hallucination rate, latency, citation quality and cost. This is a candidate, not an approved provider commitment.
- The user's existing private/free constraint conflicts with a high-quality paid API. No paid provider can be activated or budget assumed without explicit Owner approval. A free API tier must not be selected merely to avoid cost if its data-use/retention terms fail FolioVault privacy requirements.

### Non-negotiable privacy and authorization gates
- AI is disabled by default until eligibility/age, privacy/retention, provider terms, data region, safety, multilingual quality and cost gates are approved.
- Never send original PDF bytes, page images, document encryption keys, wrapped keys, activation/share codes, auth tokens, passphrases, credentials, private keys, device attestations or storage object keys to an AI provider.
- Do not silently upload document text. The page's extracted text is still confidential document content. Require an explicit document-level Owner opt-in and clear Recipient consent before any page text can leave FolioVault. The consent must name the provider and explain what page content is transmitted.
- If consent is not granted, the AI panel may still provide general questions or web search that does not include private document context; it must not pretend it can read the page.
- If approved, send only the minimum selected-page extracted text (never the full PDF), after server-side authorization and strict size limits. Use a short-lived, non-persistent request path where the provider contract supports it. Never include other recipients' documents.
- Web-search queries must be derived from the user's explicit external-search request and must not contain extracted private page text, document title if sensitive, activation codes or identifiers.
- Provider API keys stay on the backend. The Android app must never call the model provider directly with a secret key.
- AI requests must pass the same active document grant, expiry, device-ban and document-ban checks as protected page access. Enforce rate limits, per-document/per-device usage caps, output limits, timeouts, cancellation and clear error states.
- AI must not be used to make authorization, ban, renewal, access-control or security decisions.
- Do not log prompts, page text, full responses or secrets by default. Store only minimal usage metadata necessary for abuse prevention/billing, with a defined retention and deletion policy.

### Implementation phases
1. Resolve the chat-request direction defect and finish the legacy logic regression audit.
2. Complete the provider/privacy/cost/age review and receive explicit approval for any external AI processing or paid usage.
3. Define the backend API contract, document-level consent state, page-text extraction boundary, provider adapter, web-search citation schema, quotas and audit policy.
4. Implement compact Reader UI and server-backed streaming/chat states without changing protected PDF rendering.
5. Add tests for page-context correctness, page switching, consent denied/withdrawn, device/document bans, expired grants, web-search separation/citations, rate limits, provider failure/timeout/cancellation and data non-logging.
6. Keep the feature disabled in production until all gates and Owner approval pass.

## 6. Current status and next work

- PR #8 is open, draft and unmerged. Live head observed during this review: `042789310fd95b35e85bef727c4755cc3cc99fa2`; base `main` is `0a725c339863fe0894871da14d546380b64aba87`; GitHub reports mergeable=false. Do not merge.
- The 11 December checkpoint says the UI source gate remains in progress and the verification freeze is active. An earlier source-coverage matrix marks Gate 2 complete on 9 December, so the latest checkpoint and live source take precedence; reconcile this documentation inconsistency before claiming UI source completion.
- No current-head compile, Gradle build, lint, unit/Robolectric/instrumentation test, CI, APK, emulator render, screenshot comparison, physical-device check, backend deployment or production migration was performed in this audit.
- Backend/server 404s, slow/indefinite loading and PDF-open failures reported by the user remain unresolved. Do not label them fixed from source inspection alone.
- Next: finish exact UI-to-API traceability for chat, activation-code copy, quotas/limits and separate ban controls; correct Recipient-first chat semantics across backend + Android client; then continue the remaining source milestone. Keep the verification freeze until the complete UI source milestone is actually finished.


## 11 December 2026 — live-source reconciliation during master-record resume

This section supersedes the earlier “not yet corrected / verification still required” statements above where noted. The inspection is against the current working branch source, not a deployed server or compiled Android build.

### Recipient-first chat direction — corrected in source

- backend/app/chat_routes.py currently permits only POST /api/v1/documents/{document_id}/chat/requests for Recipient-originated creation. _create_request rejects any role other than Recipient; _decide rejects non-Owner reviewers before querying the request and accepts only a request whose sender_role is recipient.
- The only decision routes are Owner accept/reject. The Owner request-creation route and Recipient accept/reject routes are absent from the live router.
- Android FolioVaultApi.kt exposes Recipient request creation and Owner accept/reject. RecipientViewModel creates the opening request; FolioVaultRoot.kt shows Accept/Decline only in the Owner conversation view for Recipient-originated pending requests. Recipient view displays request status but has no decision action. Message sending remains gated on acceptance.
- backend/tests/test_chat_request_direction.py now contains source-level regression cases for Owner-create rejection, Recipient-decision rejection, Owner acceptance, and the allowed/forbidden route set.
- Status: **source correction present**. No backend test, Android test, compile, build, CI or deployed endpoint check was run because the UI-first verification freeze remains active.

### Activation-code copy — traced and accessible feedback refined

- Both the single-PDF one-time-code panel and per-PDF folder-assignment code list have a real clipboard-copy button, show the server-returned expiry, and show copy-success/failure feedback.
- The shared clipboard helper marks the clip as sensitive using ClipDescription.EXTRA_IS_SENSITIVE on Android 13+ (API 33+). MainActivity.kt applies FLAG_SECURE while either latestGeneratedCode or latestFolderAssignment is present. Dismissal clears the corresponding one-time code state.
- The copy feedback text was changed to a polite Compose live region in commit 7d45d0137da96b8d53bf6b26c55ab412ae832b28 (FolioVaultRoot.kt blob 21ff6262276767b1a7fd2c1ed8beb061d18a48e9).
- Status: **source path and copy action verified; accessible announcement added**. Clipboard operation, OS preview handling, TalkBack announcement and rendered layout are not runtime-tested. The raw code remains transient UI/ViewModel state; do not log or persist it.

### Upload, PDF preparation and abuse limits — source-traced

- Backend defaults: MAX_PDF_UPLOAD_BYTES = 20,971,520 bytes (20 MiB) per uploaded PDF and MAX_PDF_PAGES = 100. The upload route reads at most configured size + 1 and returns HTTP 413 FILE_TOO_LARGE when exceeded. The isolated PDF worker enforces the configured page ceiling; the renderer maps its page-limit result to HTTP 422 PAGE_LIMIT_EXCEEDED.
- Default renderer controls in config.py: concurrency 1, worker wall timeout 25 seconds, memory 512 MiB, CPU 15 seconds, nominal DPI 150 and maximum dimension 3508 px. These are configuration defaults, not measured production performance.
- Android Owner picker and ViewModel independently bound each PDF to 20 MiB and upload sequentially as separate documents to the single selected Recipient. This is not an aggregate batch/account quota.
- Examples of route-level limits in source: Owner upload 20/hour; one-time code generation 30/hour; Recipient chat-request creation 20/hour; chat message send 30/minute; preparation retry 5/hour; protected page fetch 90/minute. Chat request/message body limits are 2,000 characters.
- Managed storage inventory reports observed encrypted object counts/bytes under FolioVault's managed prefixes. The inspected branch does **not** establish a configured aggregate account storage quota or “remaining storage” contract. Do not present one in UI.
- These are source/config observations. Deployed environment overrides, request-level boundary behavior, provider latency, worker memory/CPU behavior and limits under real staging load remain unverified.

### Device/System Ban and individual Document Ban — separate scopes source-traced

- Global Device/System Ban is keyed by the registered device-key fingerprint in GlobalDeviceBan. ensure_device_not_banned checks this global table only; chat-conversation moderation policy is explicitly not promoted to an app-wide device ban.
- Individual Document/Grant Ban is checked separately by ensure_document_grant_not_banned, which rejects DeviceBinding.is_document_banned or Document.is_recipient_banned. Activation checks the document-level ban; challenge/token exchange check both scopes; normal Recipient endpoints use require_authorized_device_with_pop, which enforces both before protected work; renewal also explicitly checks both.
- Owner UI OwnerSecurityScreen.kt has separate Block/Unblock document and Block/Unban device actions and explains their different scope. API DTOs expose isDocumentBanned and isGlobalDeviceBanned separately.
- Document ban blocks only the affected PDF/grant and cancels its pending preparation. Document unban clears document-scoped flags; it does not remove an active global key ban.
- Global device ban creates/activates the fingerprint ban, revokes every binding for that key, expires those access windows, consumes unused auth challenges and cancels active preparation. Global unban only closes the active global-ban record; previously revoked bindings/tokens are not restored. A fresh Owner-issued activation code and new grant are required.
- Status: **separate server/UI source paths confirmed**. The dedicated test_ban_scope_enforcement.py currently contains tests for chat-moderation/global-ban separation and fail-closed missing fingerprints, but it does not by itself prove the complete cross-document/document-ban matrix. No tests were run; route-wide isolation, token refresh, renewal, recovery and concurrent mutations still require the later verification/security gates.

### Remaining next work

Continue the complete Owner/Recipient source traceability pass: reconcile every ViewModel action and lifecycle refresh to an intentional active UI call site; cover all screen states and confirmation/error/revocation paths; review compact-height, large-font, keyboard/focus, fold/tabletop geometry, contrast and accessibility semantics; then reconcile the 29-image map against actual composables and perform source-level visual calibration. Keep the build/test/CI/APK/deployment freeze until the entire UI source milestone is finished.
