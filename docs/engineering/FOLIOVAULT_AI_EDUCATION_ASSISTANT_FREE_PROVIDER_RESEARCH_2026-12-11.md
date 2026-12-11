# FolioVault AI Education Assistant — Free Provider Research

**Research date:** 11 December 2026 (Asia/Dhaka)  
**Repository:** `shadman122007/foliovault-backend`  
**Branch:** `work/folio-ui-source-completion-20261209`  
**Purpose:** provider suitability research only; this is not an implementation or approval to enable an AI service.

## 1. User requirements

The intended feature is a rigorous, broad Engineering Education Tutor, not a simple PDF chatbot. Subject coverage must include:

- Electrical and Electronic Engineering: circuit theory, analog/digital electronics, electrical machines, power systems, control systems, signals and systems, communications, measurements, electromagnetics, power electronics and related areas.
- Mathematics and applied mathematics: algebra, calculus, differential equations, linear algebra, complex numbers, probability, statistics and numerical methods.
- Physics and mechanical engineering: mechanics, statics, dynamics, thermodynamics, fluid mechanics, materials and related foundational topics.
- Programming and software engineering: explain concepts, write and debug code, review approaches, run safe tests and teach the reasoning.
- English: grammar, vocabulary, reading, technical writing and clear explanations.

The assistant should also provide up-to-date web search/research with visible citations, explain concepts from beginner to advanced level, solve problems in clear steps, and support English/Bangla explanations. The standing project constraints remain: zero paid spend, no user-owned PC/server running 24/7, and protected-document privacy.

## 2. Executive finding

**No external AI API has been approved for integration by this research.** The best-known free API candidates reviewed have account-age or intended-audience restrictions that make them unsuitable for a minor-operated integration, and some have additional privacy or free-tier limitations.

The strongest technical model candidate is not automatically the correct product choice. A provider must satisfy all of the following before selection:

1. Its current terms permit the developer/account holder and the intended app audience.
2. The free allowance is genuinely usable without payment details, recurring charges or a paid billing account.
3. Its data handling is compatible with FolioVault's privacy guarantees.
4. It supports sufficiently capable reasoning and reliable tools for engineering education.
5. It provides a web-search/research path that can show source citations.
6. It is sustainable enough for a real application, not just a short-lived demo quota.

The reviewed providers do not currently satisfy all of these requirements together.

## 3. Provider findings

### 3.1 Google Gemini Developer API

- The current Gemini API Additional Terms are effective 23 March 2026.
- The terms state that API users must be at least 18 and that the API must not be used as part of an application directed toward, or likely to be accessed by, people under 18. They also state that AI Studio/Gemini API use is for professional or business development, not consumer use.
- The unpaid API tier may use submitted prompts, system instructions, files and responses to improve Google's products; human reviewers may process inputs and outputs. The terms say not to submit sensitive, confidential or personal information to Unpaid Services.
- The current pricing table distinguishes free model inference from Google Search grounding. For Gemini 3.x API use, Search grounding is not included in the free inference tier; API grounding is treated as a Paid Service in the Additional Terms. AI Studio interactive testing is not the same as a permitted production API integration.
- A newer model's technical capability does not remove these terms. Gemini 4 Hydrogen is documented as a general-availability model with high/XHIGH thinking and tool support, but its existence is not evidence of a free API allowance or permission for a youth-accessible app.

**Decision:** Do not select Gemini Developer API for this FolioVault integration under the current user/app context. Do not create or use an API account to work around the age or application-audience clauses. Do not send protected FolioVault content to the unpaid tier.

Primary sources:
- https://ai.google.dev/gemini-api/terms
- https://ai.google.dev/gemini-api/docs/pricing
- https://ai.google.dev/gemini-api/docs/google-search
- https://docs.cloud.google.com/gemini/platform/models/gemini/4-hydrogen?hl=en
- https://docs.cloud.google.com/gemini/platform/models/guides/gemini-4-hydrogen

### 3.2 Groq

- Groq's Cloud Services Agreement states that users must be 18 or older to access or use the Cloud Services.
- The formerly attractive Compound and Compound Mini systems, which included web search and Python code execution, were decommissioned on 21 September 2026. Their old model IDs are no longer supported.

**Decision:** Not a candidate for a minor-operated API integration. Do not design around the retired Compound IDs.

Primary sources:
- https://console.groq.com/docs/legal/services-agreement
- https://console.groq.com/docs/changelog/compound
- https://console.groq.com/docs/deprecations

### 3.3 OpenRouter

- OpenRouter's Terms require users to be at least 18.
- Free model variants are dynamic and provider-dependent. The current free-model page lists a 50-request/day cap for `:free` variants, with a higher cap only after purchasing credits.
- The OpenRouter web-search tool uses paid search providers/pricing; a zero-cost model does not make the entire model-plus-search workflow free.
- OpenRouter's terms warn that individual model providers can store or train on inputs; provider-specific model terms must be checked rather than assuming a uniform privacy policy.

**Decision:** Not approved as the core FolioVault tutor. Free model availability and quality can change, the account is 18+, and research search is separately chargeable.

Primary sources:
- https://openrouter.ai/terms
- https://openrouter.ai/collections/free-models/
- https://openrouter.ai/tool/web-search/
- https://openrouter.ai/privacy/

### 3.4 Tavily Search

- Tavily offers a Researcher free tier with 1,000 API credits per month and no credit card according to its pricing page.
- Tavily permits free-plan use in customer-facing applications, but its platform terms require an account holder to be at least 18 or the higher local age of majority.
- Tavily is a search/research data provider, not the core reasoning/tutoring model. Its help documentation says free access is provided as-is, without support or warranties, and free features/limits can change.
- Its own AI-generated outputs are explicitly not guaranteed accurate; users must independently verify them.

**Decision:** Potentially useful as a later server-side search component only if a legally eligible adult/organization can validly operate the account and the use is otherwise authorized. It is not a substitute for a strong education model, and no account should be opened by a minor.

Primary sources:
- https://www.tavily.com/pricing
- https://www.tavily.com/terms
- https://help.tavily.com/articles/5880393096-permitted-use-customer-applications
- https://help.tavily.com/articles/5154685404-restricted-uses-ai-functionality

### 3.5 Brave Search API

- Brave Search API lists a $5 monthly credit on its Search plan, at $5 per 1,000 requests.
- Brave's help page says there is no standalone free plan; accessing that recurring credit without a prepaid balance requires a card at signup, even if the prepay amount is set to zero.

**Decision:** Does not meet the strict no-card/no-spend preference as cleanly as a true free plan. Keep as a future option only if account eligibility, payment setup and terms are reviewed by an authorized adult.

Primary sources:
- https://api-dashboard.search.brave.com/documentation/pricing
- https://api-dashboard.search.brave.com/documentation/resources/help-feedback

## 4. Reliability strategy for engineering and mathematics

A language model should explain and guide; it should not be the sole authority for arithmetic or symbolic results.

Recommended independent verification layer:

- Use SymPy for symbolic algebra, equation systems, polynomial roots, differential equations, matrix equations and exact/symbolic simplification where supported.
- For numerical results, use a separately implemented numerical solver and re-substitute the answer into the original equation.
- Check dimensions and units, sign conventions, significant figures, boundary conditions and physical plausibility.
- For circuit problems, use deterministic KCL/KVL, nodal/mesh and phasor calculations with explicit assumptions.
- For mechanical problems, show the free-body diagram assumptions, coordinate/sign convention, equilibrium/dynamic equations and unit checks.
- For programming, run generated snippets only in an isolated, resource-limited sandbox with no secrets, filesystem access or unrestricted network access. A successful run does not prove algorithmic correctness; add tests and explain expected behaviour.

SymPy's official solving guide describes exact and numerical equation/system solving, ODEs, matrix equations, inequalities and polynomial roots:
- https://docs.sympy.org/latest/guides/solving/
- https://docs.sympy.org/

## 5. Required tutor behaviour

The eventual assistant should support distinct modes:

1. **Learn:** establish the student's current level and prerequisites; explain intuition, definitions, diagrams and derivations; introduce technical vocabulary in English with Bangla clarification where useful.
2. **Solve:** list givens/unknowns, state assumptions, choose and derive the governing equations, substitute values with units, calculate, verify independently, and explain why each step is valid.
3. **Engineering analysis:** handle EEE, applied math, physics and mechanical-engineering problems with correct conventions, diagrams/equivalent models and explicit assumptions.
4. **Programming lab:** teach algorithms and code, debug with reproducible reasoning, and use safe test execution.
5. **English support:** explain grammar, vocabulary, reading and technical communication with examples and corrections.
6. **Research:** search current sources, prioritise standards, official documentation, university materials, textbooks and peer-reviewed research; show inline citations, publication dates and uncertainty; distinguish sourced facts from model reasoning.
7. **Practice:** produce progressive exercises, hints when requested, worked solutions when requested, and feedback that identifies the exact concept gap.

An answer must never claim guaranteed accuracy. For research answers it must expose sources; for calculations it must expose independent checks.

## 6. FolioVault privacy and security constraints

The standing FolioVault project record prohibits sending PDFs, page images, document keys, activation/share codes, tokens, credentials or private keys to an AI provider.

Therefore:
- The first AI Tutor scope may answer general subject questions and solve user-entered problems, but must not receive protected PDF contents.
- Do not silently extract PDF text and send it to a remote model. Extracted document text is still potentially private document content.
- Do not store provider keys in the Android application. Any approved service credential must remain server-side, be access-controlled and support rotation.
- Do not log private prompts or outputs by default. Establish retention, deletion, consent and incident-handling rules before enabling any model.
- AI output is advisory educational material. It must not control document access, device bans, session renewal, authorization or any security boundary.

## 7. Recommended next step

Do not integrate an API or enable the AI Assistant yet. First identify a provider whose current terms explicitly permit the intended developer, the app's audience and the proposed educational use, while satisfying the no-cost and privacy requirements. If no provider meets those constraints, keep the AI feature disabled rather than silently using an unsuitable free tier.

Once a permissible provider is identified, test a fixed evaluation set spanning:
- Algebra, calculus, linear algebra, ODEs and numerical methods.
- Circuit analysis, AC/phasors, electronics and control-system fundamentals.
- Statics, dynamics, thermodynamics and fluid-mechanics fundamentals.
- Programming explanation, debugging and unit tests.
- English grammar and technical writing.
- Current web research with source-quality and citation checks.

Score correctness, reasoning validity, unit handling, source quality, citation accuracy, Bangla/English clarity, latency, quota behaviour and privacy. Only after passing the evaluation should a separate implementation proposal be prepared.

## 8. Evidence limitations

This is a first-pass primary-source review of selected providers, not an exhaustive survey of every model or jurisdiction. Free tiers, model IDs, age terms, availability and quotas can change. Recheck the live terms and pricing immediately before any future provider selection. No AI runtime, key, billing account, backend route, database change, UI implementation or deployment was created by this research.
