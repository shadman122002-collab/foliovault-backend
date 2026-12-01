# FolioVault AI Writing Assistance — Safe Product Design

Status: **not enabled**. No chat drafts or message content are currently sent to a third-party AI service. This document describes the feature boundary and implementation requirements; it does not configure a provider or add a runtime dependency.

## Product safety requirement (not an age gate)

FolioVault does **not** require every user to be 18+. The Owner's requirement is to keep adult/explicit or abusive content out of chat for every user, regardless of age.

- The existing server-side deterministic language filter checks outgoing Owner and Recipient messages in English, Bangla and Banglish; flagged messages are blocked before save/delivery.
- The first Recipient violation produces a Bangla/English warning containing the Sahih al-Bukhari 6018 reminder.
- The second Recipient violation is counted globally across that registered public key's grants and blocks its Recipient access across FolioVault (PDF, activation, challenge, token renewal and chat). The Owner may review/reset it through a separately confirmed action.
- The enforcement identity is the registered public-key fingerprint, not a verified immutable handset ID or Android OS-level device lock. A replacement key may not represent the same physical handset.
- The filter is rule-based and intentionally conservative, not exhaustive. Maintain reviewed terms and regression tests; do not claim that every context or obfuscated spelling is detected.
- Do not add a self-declared 18+ checkbox or age-verification requirement as a substitute for this content-safety behavior.

## Requested writing tools

- Bangla, English and Banglish understanding.
- Spelling and grammar correction.
- Rewrite / improve clarity, tone and structure.
- Translate between Bangla and English.
- Draft-only reply suggestions for the writing-assistance tools. The separately requested optional auto-reply mode is specified below and remains disabled until all release gates pass.
- Preserve the original message and let the user compare/edit the suggestion before sending.

## Required interaction — draft-writing tools

The following preview/edit/send flow applies to **Correct**, **Improve**, **Translate** and **Suggest reply** tools. It does not define the separate optional auto-reply mode, which has its own Owner opt-in and provider/safety gates below.

1. The user explicitly selects text and taps **Correct**, **Improve**, **Translate** or **Suggest reply**.
2. Show a preview; never silently replace the draft or auto-send.
3. The user edits or dismisses the suggestion.
4. Only a separate explicit Send action submits a message to FolioVault chat.
5. AI controls remain unavailable when the feature is disabled or a provider/model is not configured.

## Provider eligibility and privacy gates

- **Google Gemini API / Google AI Studio must not be configured for this project at present.** The current Gemini API Additional Terms (effective March 23, 2026) require API users/developers to be 18+ and restrict API clients directed to or likely to be accessed by under-18 users. The terms also describe the service as intended for professional or business development use, not consumer use. Because FolioVault does not impose a blanket 18+ app-use gate, under-18 users may be able to access it; this makes the Gemini API's under-18-client restriction a separate reason not to integrate it. The API-user/developer 18+ condition and professional/business-use requirement also remain independent provider terms. Source: https://ai.google.dev/gemini-api/terms
- No one should evade these requirements through a false birth date, borrowed account or account sharing. Reassess a Google integration only when an eligible adult operator and the actual product use case meet all current terms.
- A provider-neutral interface alone is not a functioning AI feature. Until a compliant on-device model or another explicitly eligible provider is selected and tested, the controls must stay hidden/disabled and no chat content may leave the device/server for AI processing.
- Do not send the full conversation by default. Submit only the selected draft and the minimum user-selected context needed for the requested transformation.
- Never send PDFs, activation codes, public/private keys, access tokens, owner passphrases, recipient labels or device fingerprints to a writing provider.
- Do not retain prompts or transformed drafts as a FolioVault server history. Keep draft state in memory unless the user explicitly saves it.
- External providers require a documented review of their current age requirements, terms, data retention, training use, region, subprocessors and deletion controls before use.
- If a local/on-device model is chosen, verify its licence, APK size, device memory/CPU use, offline behavior and Bangla/English/Banglish coverage. No model is bundled in this build.
- Never add a provider API key to Android code/resources. Any approved provider call must be server-side, authenticated, rate-limited, budget-capped and isolated from PDF secrets.

## Security and moderation interaction

- AI writing assistance is not a way to bypass FolioVault language policy. Generated or rewritten text must still pass through the same server-side moderation rules, and the assistant must not rewrite prohibited text to evade the filter.
- A flagged message is not sent. The current warning explains that the second Recipient violation blocks the registered key across FolioVault Recipient access until Owner review/reset.
- Keep the AI feature focused on neutral writing assistance and normal conversation.
- No audio generation, audio transcription or audio messages are included.

## Release gates

- [ ] Choose a provider or on-device model with documented age suitability, permitted use and privacy.
- [ ] Record current terms/privacy review and allowed data categories.
- [ ] Implement user-triggered draft-only controls and explicit opt-in.
- [ ] Add language tests for Bangla, English and Banglish including mixed-script text.
- [ ] Add server-side authentication, per-user limits and budget ceilings if an external service is ever approved.
- [ ] Verify no message is sent until the user explicitly presses Send.
- [ ] Keep the feature disabled until all gates pass.


## Expanded AI chat requirement from Owner — 2026-12-01

The requested AI feature is broader than draft writing assistance: an optional in-chat assistant should understand Bengali, English and Banglish, answer general/FolioVault questions, and support a small allowlisted set of simple tasks. The Owner also requested an optional AI auto-reply mode.

- AI auto-reply is Owner opt-in, off by default, visibly labeled as AI-generated, and easy to pause.
- The assistant may answer only when it has sufficient permitted context; it must say when it does not know rather than invent a policy, document status or security fact.
- Simple tasks are limited to non-destructive actions such as explaining app controls or summarizing available non-sensitive status. Creating or changing a grant, sharing a code, approving a request, revoking access, deleting a file, resetting a ban or changing security settings always requires a separate explicit Owner confirmation.
- Generated replies pass the existing server-side moderation before delivery. The assistant cannot help bypass moderation.
- Never provide the assistant PDF bytes, activation/share codes, access tokens, credentials, private keys, device fingerprints or unrelated recipient information.
- Do not activate auto-reply until a provider/on-device model is legally and contractually eligible for the product's audience, and privacy/retention, safety, cost ceilings, rate limits and multilingual test coverage are verified. The previously documented Google Gemini API restriction remains in force for the current under-18-accessible product; do not bypass it.
- UI may be implemented ahead of the provider, but it must show an honest disabled/setup state and must not imply live AI replies are already working.
