# FolioVault AI Writing Assistance — Safe Product Design

Status: **not enabled**. No chat drafts or message content are currently sent to a third-party AI service. This document describes the feature boundary and implementation requirements; it does not configure a provider or add a runtime dependency.

## Requested writing tools

- Bangla, English and Banglish understanding.
- Spelling and grammar correction.
- Rewrite / improve clarity, tone and structure.
- Translate between Bangla and English.
- Draft-only reply suggestions (including suggested reply ideas), not automatic sending.
- Preserve the original message and let the user compare/edit the suggestion before sending.

## Required interaction

1. The user explicitly selects text and taps **Correct**, **Improve**, **Translate** or **Suggest reply**.
2. Show a preview; never silently replace the draft or auto-send.
3. The user edits or dismisses the suggestion.
4. Only a separate explicit Send action submits a message to FolioVault chat.
5. AI controls remain unavailable when the feature is disabled or a provider/model is not configured.

## Privacy and age-eligibility gates

- **Google Gemini API / Google AI Studio is not an eligible integration for this app's current intended audience.** The current Gemini API Additional Terms (effective March 23, 2026) require API users/developers to be 18+ and prohibit using the Services in API clients directed to or likely to be accessed by under-18 users. Do not route FolioVault chat drafts or messages to Gemini API/AI Studio. Reassess only if the product audience and developer eligibility genuinely change and current terms permit the use case. Source: https://ai.google.dev/gemini-api/terms
- A provider-neutral interface alone is not a functioning AI feature. Until a compliant on-device model or another explicitly eligible provider is selected and tested, the controls must stay hidden/disabled and no chat content may leave the device/server for AI processing.


- Do not send the full conversation by default. Submit only the selected draft and the minimum user-selected context needed for the requested transformation.
- Never send PDFs, activation codes, public/private keys, access tokens, owner passphrases, recipient labels or device fingerprints to a writing provider.
- Do not retain prompts or transformed drafts as a FolioVault server history. Keep draft state in memory unless the user explicitly saves it.
- External providers require a documented review of their current age requirements, terms, data retention, training use, region, subprocessors and deletion controls before use.
- Because the intended audience may include minors, provider eligibility must be verified before any external integration. Until then, keep the feature disabled rather than assuming a provider is allowed.
- If a local/on-device model is chosen, verify its licence, APK size, device memory/CPU use, offline behavior and language coverage. No model is bundled in this build.
- Never add a provider API key to Android code/resources. Any approved provider call must be server-side, authenticated, rate-limited, budget-capped and isolated from PDF secrets.

## Security and moderation interaction

- AI writing assistance is not a way to bypass FolioVault language policy. Outgoing text still passes through the same server-side moderation rules.
- A flagged message is not sent. The current warning explains that the second Recipient violation blocks the registered key across FolioVault Recipient access until Owner review/reset.
- The AI feature must not generate explicit sexual content or encourage unsafe behavior. Keep it focused on neutral writing assistance and normal conversation.
- No audio generation, audio transcription or audio messages are included.

## Release gates

- [ ] Choose a provider or on-device model with documented age suitability and privacy.
- [ ] Record the terms/privacy review and allowed data categories.
- [ ] Implement user-triggered draft-only controls and explicit opt-in.
- [ ] Add language tests for Bangla, English and Banglish including mixed-script text.
- [ ] Add server-side authentication, per-user limits and budget ceilings if an external service is ever approved.
- [ ] Verify no message is sent until the user explicitly presses Send.
- [ ] Keep the feature disabled until all gates pass.
