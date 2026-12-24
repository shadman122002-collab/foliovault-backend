# FolioVault AI — Provider Research Update

**Research date:** 13 December 2026  
**Repository:** `shadman122007/foliovault-backend`  
**Status:** Research only. No provider selected, no API key created, no billing enabled, no production or staging integration.

## Executive outcome

Cloudflare Workers AI is the only provider in this short-list that currently exposes a documented daily no-charge inference allocation suitable for a tightly limited technical evaluation. It is **not automatically a production-approved provider**. The remaining free allocation is small, expires daily, and the service blocks operations after the free limit is exhausted. A Workers Paid plan, prepaid AI Gateway credits, or other paid billing must not be enabled under FolioVault's no-spend constraint.

Mistral Free mode is not an API-inference free tier; the current Mistral documentation says Free mode includes Vibe/Studio playground usage but no API allowance. Hugging Face's official Inference Providers documentation is inconsistent across current documentation paths: the `main` pricing page says Free users receive no monthly credits, while the `en` page still lists $0.10. Do not depend on that credit until Hugging Face confirms the current account-specific terms in writing.

The Cloudflare shortlist is:
- `@cf/zai-org/glm-4.7-flash`: 131,072-token context, function calling and reasoning; current model page lists $0.0605/M input tokens and $0.40/M output tokens, plus a Zero Data Retention model label.
- `@cf/google/gemma-4-26b-a4b-it`: 256,000-token context, function calling, reasoning, vision and batch; current model page lists $0.10/M input and $0.30/M output and a Zero Data Retention model label.
  
Both are **candidates for synthetic-data evaluation only**, not approval for handling user content. Model-level ZDR labels do not cover application-side logs, gateway request payload capture, developer logs, caches, durable storage, search services or other subprocessors.

## 1. Cloudflare Workers AI — free quota and model availability

Official Workers AI pricing currently describes:
- Workers AI is available on Workers Free and Workers Paid.
- Workers Free includes 10,000 Neurons/day at no charge.
- Daily allocation resets at 00:00 UTC.
- Requests beyond the allocation fail on the Free plan; Workers Paid charges $0.011 per 1,000 Neurons above the included allocation.
- A set of named frontier models requires a paid billing method. Check the current list at implementation time; model availability and price are mutable.

Model catalogue evidence checked 13 December 2026:
- GLM-4.7-Flash: `@cf/zai-org/glm-4.7-flash`; model page reports 131,072 context, reasoning, function calling, multilingual dialogue/instruction/tool-use, current per-token unit pricing and ZDR.
- Gemma 4 26B A4B IT: `@cf/google/gemma-4-26b-a4b-it`; model page reports 256,000 context, reasoning, function calling, vision, batch and ZDR. Cloudflare's model launch note reports multilingual/coding and 35+ language support, but Bengali and engineering-domain quality still require a dedicated FolioVault benchmark.
- The model pages do not establish performance, accuracy, Bengali quality, or that either model is legally suitable for every distribution audience or data type.

**Zero-spend guard for any future test:**
1. Use only a Workers Free account/plan; never switch to Workers Paid.
2. Do not buy or enable prepaid AI Gateway credits or Unified Billing.
3. Do not add a payment method or billing fallback for the AI service.
4. Enforce a FolioVault-side daily token/request cap well below the documented quota, while treating the Cloudflare Free quota as the upstream hard stop.
5. Reject the request before provider invocation when the quota state is unknown, exhausted, or inconsistent.
6. Alert and fail closed; never silently route to a paid or alternate provider.
7. Re-check actual account eligibility, per-model paid-only status and quota before any experimental request.

This quota is not a guarantee of useful free-scale service: 10,000 Neurons/day is shared by the account's Workers AI usage and can be exhausted by relatively few model calls depending on model and generation size.

## 2. Cloudflare data handling — model inference vs AI Gateway logging

Cloudflare's Workers AI data-usage page says standard, stateless inference inputs and outputs are not retained after they are no longer needed to process the request and deliver the response, subject to listed exceptions; Cloudflare says it does not use Workers AI Customer Content to train AI models.

However, stateful features and application choices can create retention:
- R2, KV, Durable Objects, Vectorize, uploaded files, adapters, asynchronous/batch features or other stateful features may store Customer Content.
- Application code can persist prompts/responses.
- AI Gateway logging can store full request/response payloads. Cloudflare's 17 March 2026 changelog documents `cf-aig-collect-log-payload: false` to omit payload bodies while retaining metadata such as model, provider, status, token counts, cost and duration. The default documented value is `true`.

Therefore:
- If AI Gateway is used, explicitly send `cf-aig-collect-log-payload: false` on every relevant request and validate the behavior with a synthetic canary before sending real user prompts.
- Do not enable caching for user prompts or responses without a separate privacy/retention assessment.
- Do not forward private PDFs, page images, extracted protected-page text, activation/share codes, credentials, tokens, device keys, fingerprints or storage object keys.
- Keep prompt and full-response logging disabled in FolioVault application logs; redact exceptions and traces.
- Set retention/deletion policies for any metadata; do not store user-specific content as telemetry.
- A provider's ZDR model label does not prove the whole request path is zero-retention. The entire chain (app, gateway, provider, cache, log, search tool, subprocessor and support/debug path) must be reviewed.

## 3. Mistral — Free mode is not free API inference

The current official Mistral Subscription and Usage & Limits documentation describes Free mode as including Vibe/Studio allowance but no API usage allowance. Chat/API completion requests require a plan with API usage or prepaid pay-as-you-go credits. This excludes Mistral API from a strict zero-spend production shortlist unless the provider changes its plan and the current account terms confirm an actual no-cost API allowance.

Mistral's Zero Data Retention program is also not a free-tier substitute: it is described for eligible pay-as-you-go supported stateless API calls. Do not assume ZDR is available on Free mode or on all endpoint types.

## 4. Hugging Face Inference Providers — credit documentation conflict

Two official documentation routes surfaced different Free-user credit descriptions:
- The `main` pricing page lists Free Users as having no monthly credits and requiring purchased credits or an upgrade for use.
- The `en` pricing page lists $0.10 per month, subject to change, for Free Users.

This discrepancy means no FolioVault cost commitment can be made from the public page alone. Treat free credits as **unverified and unavailable for planning** until Hugging Face confirms the applicable page, date, account type, region and provider route. Do not enable auto top-up or purchased credits.

## 5. AI Gateway — free features are not free model inference

Cloudflare documents core AI Gateway features (analytics, caching and rate limiting) as free, but Gateway does not make upstream provider inference free. A gateway may route requests to paid model providers and may retain payloads when logging/caching are enabled. Separate the gateway service price from the inference provider price and data-control policy.

For FolioVault's zero-spend design, an AI Gateway may be considered only with:
- no prepaid credits or Unified Billing;
- an explicit no-paid-route allow-list;
- payload logging disabled;
- caching disabled unless separately approved;
- rate limits and request/response size bounds;
- a hard fail-closed budget sentinel in FolioVault's backend.

## 6. Updated FolioVault AI architecture and evaluation

The previously recorded architecture remains:
- FolioVault-owned AI Gateway/orchestrator and provider adapter registry.
- A primary tutor plus selective specialist/reviewer calls, not every model on every request.
- Retrieval/research layer that prefers primary sources and exposes source URLs and dates.
- Deterministic maths evaluation (e.g. SymPy with independent substitution, dimensional and unit checks).
- Isolated programming lab with no secrets, privileged host access or unrestricted network; strict CPU, memory, wall-clock and output limits.
- Evaluation harness for EEE, engineering mathematics, physics, mechanical engineering, programming/software and English; score correctness, derivation, units, Bengali/English quality, citation fidelity, code tests, prompt-injection resistance, leakage, latency, quota exhaustion and privacy.
- Separate Education Tutor from the protected-PDF Assistant. No external AI model is allowed to make access, ban, identity, renewal or authorization decisions.

Synthetic benchmark gates before any provider choice:
1. Establish a permission-cleared set of at least 200 balanced bilingual questions across the six required subject areas, with answer keys, derivation rubrics, units and citation expectations.
2. Add adversarial cases for prompt injection, untrusted retrieved text, tool-output injection, data exfiltration, hidden instructions, unsafe code execution, fabricated citations, and model refusal/uncertainty.
3. Run the same benchmark against each candidate model version and a deterministic baseline. Use two independent reviewers for high-consequence maths/engineering answers; model agreement is not proof.
4. Score per subject and language. Set explicit pass thresholds before evaluating; do not tune the benchmark after seeing candidate results without versioning it.
5. Benchmark token/Neuron consumption, p50/p95 latency, maximum output size, daily capacity, model outages, retries, cancellation and fail-closed budget behavior.
6. Use synthetic data only until provider eligibility, terms, data region, subprocessor list, retention, zero-spend and contract reviews pass.

## 7. Provider recommendation status

| Candidate | Current technical fit | Zero-spend status | Privacy/terms status | Decision |
|---|---|---|---|---|
| Cloudflare Workers AI: GLM-4.7-Flash | Text, reasoning, tool/function calling, large context; multilingual claim needs Bengali benchmark | 10k Neurons/day on Workers Free; fail-closed beyond cap; some model IDs require paid billing | Workers AI standard inference has no-retention/no-training statements; gateway payload logs require explicit suppression; validate all data paths | **Synthetic benchmark candidate only** |
| Cloudflare Workers AI: Gemma 4 26B A4B IT | Text, reasoning, function calling, vision, 256k context | Same shared 10k Neurons/day; confirm exact account model entitlement | Model page has ZDR label; confirm Google Gemma licence and full service/data terms | **Synthetic benchmark candidate only** |
| Mistral API | Technically capable | Free mode has no API allowance; API requires paid usage/credits | ZDR applies only to eligible paid/stateless API calls | **Not compatible with current zero-spend requirement** |
| Hugging Face Inference Providers | Broad model routing | Free-credit docs conflict; use $0 in budget until confirmed | Underlying provider terms/regions/retention vary by route | **Not approved; resolve documentation/account terms first** |
| AI Gateway core | Logging, analytics, caching, rate limiting | Core gateway features are described as free; not inference | Payload logging default behavior requires explicit suppression; caching and logging create retention | **Optional orchestration layer, not a provider** |

No provider is approved, configured, or integrated. This record is not legal advice, a security audit, a data-processing agreement, a cost guarantee, or permission to transmit real user information.

## 8. Primary-source references

- Cloudflare Workers AI pricing: https://developers.cloudflare.com/workers-ai/platform/pricing/
- Cloudflare GLM-4.7-Flash model: https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/
- Cloudflare Gemma 4 26B A4B IT model: https://developers.cloudflare.com/workers-ai/models/gemma-4-26b-a4b-it/
- Cloudflare Workers AI data usage: https://developers.cloudflare.com/workers-ai/platform/data-usage/
- Cloudflare AI Gateway pricing: https://developers.cloudflare.com/ai-gateway/reference/pricing/
- Cloudflare payload-logging control: https://developers.cloudflare.com/changelog/post/2026-03-17-collect-log-payload-header/
- Mistral Subscription: https://docs.mistral.ai/admin/billing-usage/subscriptions
- Mistral Usage and limits: https://docs.mistral.ai/admin/billing-usage/usage-limits
- Mistral Zero Data Retention: https://docs.mistral.ai/admin/monitor-comply/zero-data-retention/
- Hugging Face current main pricing: https://huggingface.co/docs/inference-providers/main/pricing
- Hugging Face English pricing: https://huggingface.co/docs/inference-providers/en/pricing
- OWASP GenAI LLM Top 10 2026: https://genai.owasp.org/resource/owasp-genai-llm-top-10-2026/

