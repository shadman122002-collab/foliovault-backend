# FolioVault AI — Security Architecture and Minor-Safety Research Addendum

**Research date:** 13 December 2026  
**Branch:** `work/folio-ui-source-completion-20261209`  
**Status:** Research/design only. No provider integration, API key, model call, billing, AI route, database table, sandbox deployment or runtime enablement is authorised by this document.

## 1. Authority and relationship to user sources

This addendum extends, but does not replace, the user-authored FolioVault requirements and the existing `FOLIOVAULT_AI_EDUCATION_ASSISTANT_FREE_PROVIDER_RESEARCH_2026-12-11.md`, the AI section of the execution protocol, and `FOLIOVAULT_LOGIC_REGRESSION_AUDIT_AND_PDF_AI_SPEC_2026-12-11.md`.

The product direction remains a FolioVault-owned multi-model engineering/education experience: EEE, engineering mathematics, physics, mechanical engineering, programming/software and English; English/Bangla explanations; research with dated citations; deterministic math checking; programming education/debugging; progressive practice and concept-gap diagnosis. FolioVault owns the app layer, routing, educational workflow, safety, tools and evaluation—not third-party model weights.

The source text `Pasted text(2).txt` is 530 lines and visibly ends with a context-window truncation marker. This addendum does not infer missing requirements. The 29 images in `refimg.zip` remain UI references, not permission to send their contents or protected app data to AI services.

## 2. 13 December external security research

### 2.1 OWASP GenAI LLM Top 10 (2026)

The current OWASP GenAI LLM Top 10 2026 release lists these risk areas: prompt injection; sensitive information disclosure; excessive agency; supply chain; data/model poisoning; unbounded consumption; misinformation; hidden-context exposure; vector/embedding weaknesses; and improper output handling.

FolioVault implications:
- Treat retrieved webpages, uploaded learning material, code, OCR, and model output as untrusted data. They cannot override application policy or authorization.
- Keep role, document, device, session, ban and renewal decisions in deterministic server-side authorization. Never delegate access decisions to an LLM.
- Do not grant model tools broad filesystem, database, network, account or deployment access.
- Validate output before rendering or passing it to a compiler, shell, SQL layer, URL opener or other downstream component.
- Rate-limit by user/session and feature; bound input, output, context, concurrency and wall-clock time. Apply hard request and daily budget caps.
- Treat embeddings/vector retrieval as an access-controlled data store. Partition by tenant and entitlement, re-check authorization on every retrieval, and support deletion/re-indexing.
- Protect system/developer prompts from containing secrets; prompts are not a security boundary.

Source: OWASP GenAI Security Project, 2026 release (published 4 August 2026): https://github.com/GenAI-Security-Project/GenAI-LLM-Top10

### 2.2 Provider retention and data controls

OpenAI's current API data-control documentation distinguishes endpoint application-state retention from abuse-monitoring retention and explains that Zero Data Retention eligibility is endpoint/capability-specific and subject to account/configuration limitations. For example, the documented Chat Completions and Responses endpoints indicate no application-state retention in the standard table, while abuse-monitoring retention is separately listed; eligible ZDR is not a blanket property of every endpoint or feature.

FolioVault implication: never advertise “zero retention” based only on a provider brand, a marketing page, or a general API endpoint. Before any provider is selected, create a per-endpoint data-flow matrix covering request content, files/images, cached state, logs, safety/abuse monitoring, subprocessors, region, retention period, deletion path, account eligibility and contractual terms. Obtain and archive the applicable terms for the actual account and endpoint.

Sources:
- https://developers.openai.com/api/docs/guides/your-data
- https://openai.com/business-data/

### 2.3 Security gateway pattern

Current provider deployment guidance describes a centralized LLM security gateway that enforces authentication/authorization, input validation, rate limits/quotas, output filtering and audit logging. This aligns with the existing FolioVault gateway/orchestrator concept.

FolioVault implication: every model request must pass through a server-side FolioVault AI Gateway. The Android client must never hold provider API keys. The gateway must not become a privileged proxy: tools are allow-listed, user-scoped and separately authorized; no model-generated tool call can bypass existing service authorization.

Source: https://dev.meta.ai/llama/docs/deployment/security-in-production

## 3. Proposed architecture — design target, not implementation

1. **Android client:** FolioVault-owned interface and session-bound requests. No provider credentials or direct provider calls.
2. **AI Gateway:** verifies the authenticated FolioVault session, entitlement, age/consent eligibility, feature availability, request size, quota and zero-spend budget before routing.
3. **Policy and data-loss-prevention layer:** classifies content, blocks secrets and protected-vault data, strips unnecessary personal data, enforces per-feature data rules, and rejects requests outside the education scope.
4. **Orchestrator:** chooses one primary model for ordinary turns; routes only selected tasks to a specialist or independent reviewer. Do not call every model for every prompt and do not treat model agreement as proof.
5. **Provider adapter registry:** server-side adapters with explicit provider/model allow-lists, version pinning where available, terms/region/retention metadata, timeout, circuit breaker, and a hard disabled-by-default state.
6. **Research retrieval:** dated search results with source provenance and citations. Prefer primary/official sources for standards, APIs and engineering facts; distinguish sourced facts from inference. Search access has its own quotas and terms and is not assumed free because inference is free.
7. **Deterministic math verification:** symbolic/numeric checks, substitution into original equations, dimensional analysis and unit checks. LLM reasoning is explanatory, not the verifier.
8. **Engineering solvers:** bounded, explicitly validated equation classes with domain/range checks; do not present an unconstrained LLM answer as a validated engineering design.
9. **Programming lab:** isolated ephemeral sandbox, no host secrets, no production database/network access, no privileged containers, with CPU/memory/process/time/output limits and automatic cleanup. No arbitrary user code runs on the Android app process or API host.
10. **Evaluation and observability:** versioned test sets across EEE, mathematics, physics, mechanical engineering, programming and English, including Bangla; measure factual correctness, derivation validity, units, citations, code tests, refusal quality, latency, quota exhaustion, privacy leakage and prompt-injection resistance. Logs contain minimal metadata, not raw protected content.

## 4. Hard data boundary: protected vault and AI tutor are separate

The protected-PDF Assistant and general Engineering Education Tutor are distinct features and data domains. Existing source restrictions remain absolute:
- Never send original PDFs, protected page images, extracted protected-document text, document keys, activation/share codes, credentials, session tokens, private keys or storage object keys to external AI providers.
- Do not use protected PDF contents as hidden context, retrieval index, embeddings, evaluation data or training examples.
- Do not let AI decide authorization, access, device/document bans, sessions, renewal, owner/recipient roles or moderation enforcement.
- A future PDF-specific feature would require a separately approved threat model, explicit per-document Owner enablement, Recipient consent, strict page/text minimization and an approved processing model. It remains disabled until those conditions are met.

## 5. Minor-safety, age eligibility and consent gate

FolioVault must not assume that a provider's general API availability permits an application intended for, or likely to be used by, under-18 users. Provider terms, age requirements, regional law, parental/guardian consent requirements where applicable, content safeguards, data retention and account authority must be checked for the actual product audience and jurisdiction.

Until a qualified legal/account review confirms eligibility:
- keep all AI provider integrations and runtime disabled;
- do not create provider accounts, API keys, billing, or calls on the user's behalf;
- do not bypass age gates, identity checks, or guardian-consent requirements;
- do not send real user/student prompts or personal data to model providers for testing;
- use synthetic, non-personal evaluation examples only;
- provide age-appropriate content handling, safety escalation and clear limitations in any future approved design.

This is a hard gate, not a UI checkbox that can be self-attested to bypass provider rules.

## 6. Zero-spend and free-tier gate

A “free tier” is not a zero-cost guarantee. Quotas can change, requests can fail after exhaustion, some models/features may require paid access, and search/retrieval can be billed separately. A future evaluation must prove:
- no payment method or auto-billing fallback is enabled;
- provider and search quotas are verified from current official terms for the actual account;
- a server-enforced daily and monthly spend ceiling of exactly zero blocks requests before any billable path;
- quota exhaustion fails closed with a clear user message;
- no fallback silently routes to a paid model/provider;
- provider/model/region changes require a reviewed allow-list update.

No provider is approved by this addendum. The Cloudflare Workers AI candidate in the 11 December research remains a technical candidate only, subject to current terms, account, age, data-region and zero-spend review.

## 7. Decision matrix

| Area | Decision |
|---|---|
| Product identity | FolioVault-owned multi-model education product layer |
| Model ownership | Third-party models remain third-party; no false custom-foundation-model claim |
| Routing | Primary model + selective specialist/reviewer |
| Research | Dated citations; primary-source preference |
| Mathematics | Deterministic symbolic/numeric verification and units |
| Programming | Isolated, resource-bounded sandbox only |
| Protected PDF data | Never transmitted to external AI |
| Authorization | Server-side deterministic logic only |
| Age/provider eligibility | Hard blocked pending qualified review |
| Cost | Hard zero-spend; no paid fallback |
| Runtime today | Disabled; no integration authorised |

## 8. Next approval sequence

1. Complete legal/account/age eligibility review for the actual intended user audience.
2. Re-verify each provider's current model availability, terms, age policy, region, retention, training use, subprocessors and free quota.
3. Approve a zero-spend operating design and provider allow-list.
4. Build synthetic multilingual subject benchmarks and prompt-injection/privacy test suites.
5. Review the gateway, sandbox and data-flow threat model.
6. Only after all gates pass, request explicit product-owner approval for a narrow, non-PDF education-tutor prototype. Keep PDF AI separate and disabled.

## 9. Evidence and limitations

This is a research and architecture decision record, not a compliance opinion, penetration test, provider approval, cost guarantee, or implementation claim. Provider terms and quotas can change; re-check official documents at the time of any future integration.

External research consulted on 13 December 2026:
- OWASP GenAI LLM Top 10 2026: https://github.com/GenAI-Security-Project/GenAI-LLM-Top10
- OpenAI API data controls: https://developers.openai.com/api/docs/guides/your-data
- OpenAI business data privacy/security: https://openai.com/business-data/
- Meta Llama deployment security guidance: https://dev.meta.ai/llama/docs/deployment/security-in-production


## 10. Provider eligibility and user-audience clarification — corrected 13 December 2026

An earlier assistant-generated note incorrectly recorded FolioVault as having an approved 18+ only product audience. That was not a user-approved product requirement. The user's comment that engineering students are often 18+ was context in a discussion of provider age rules, not an instruction to exclude younger students or impose an 18+ access rule.

**Product requirement correction:** FolioVault must not be described or implemented as 18+ only on the basis of that earlier assistant inference. Do not add an age gate, reject under-18 FolioVault users, or treat student status as verified age unless the product owner explicitly approves a product-level audience rule. This correction does not waive any provider-specific contractual, account-age, consent, or child-safety requirements.

Provider eligibility must be assessed independently of FolioVault's product-audience description:

- OpenAI Terms of Use state a minimum age of 13 or the minimum age required to consent in the user's country, and require parent/legal-guardian permission for users under 18: https://platform.openai.com/policies/terms-of-use
- OpenAI API Under-18 guidance requires additional safeguards for applications serving minors and compliance with applicable child-protection and privacy laws. It is not a blanket prohibition on all under-18 API use: https://developers.openai.com/api/docs/guides/safety-checks/under-18-api-guidance
- Google Cloud Generative AI Service Specific Terms section 20(d) prohibit using a Generative AI Service in an application directed toward or likely to be accessed by individuals under 18: https://cloud.google.com/terms/service-terms
- Gemini API terms are a separate contract and must be checked for the exact service, account and revision; do not assume Google Cloud wording alone resolves Gemini API eligibility.

Provider selection consequence:
1. Select a provider only when its current terms permit the actual application, operator/account holder, distribution model, audience and data flow.
2. Where a provider excludes applications likely to be accessed by under-18 users, do not route FolioVault traffic to that service unless the actual product distribution and enforceable eligibility controls satisfy the provider's terms. Do not invent or impose a FolioVault-wide age restriction merely to make a provider appear eligible.
3. For providers that permit under-18 use subject to safeguards, implement those provider-specific requirements and applicable law before enabling calls.
4. No provider integration is approved by this clarification. No API key, billing, live request or user data was used.

This is a provider-contract and safety gate, not a product age policy or a claim that the user base has been age-verified. The AI runtime remains disabled pending the full legal/account, privacy, retention, region, zero-spend, quality and explicit approval gates.
