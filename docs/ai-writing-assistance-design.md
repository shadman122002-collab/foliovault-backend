# FolioVault AI Writing Assistance — Safe Product Design

Status: **not enabled**. No chat drafts or message content are currently sent to a third-party AI service. This document describes the feature boundary and implementation requirements; it does not configure a provider or add a runtime dependency.

## Product audience and age assurance

FolioVault is intended **only for adults aged 18 or older**. The Owner has explicitly confirmed that people under 18 are not intended to use the product.

This is a product requirement, not proof that the current build enforces it. Reliable age assurance and authoritative server-side enforcement are not implemented yet. Before release:
- Verify eligibility before Owner bootstrap/sign-in and before Recipient activation; protected PDF and chat routes must also require a valid server-verifiable eligibility state.
- Treat a UI checkbox or client-submitted age value as self-declaration only, not verified age assurance.
- Choose an age-assurance approach only after reviewing applicable launch jurisdictions, provider terms, privacy and data minimization.
- Do not collect or retain government ID images or full date of birth unless a documented legal/privacy review establishes that it is necessary. Prefer a provider result or short-lived signed eligibility assertion that reveals only the 18+ outcome.
- Deny access when verification is absent, failed, expired or indicates under 18. Provide a safe appeal/retry flow without allowing bypass.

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

## Provider eligibility and privacy gates

- **Google Gemini API / Google AI Studio must not be configured for this project at present.** The current Gemini API Additional Terms (effective March 23, 2026) require API users/developers to be 18+ and restrict API clients directed to or likely to be accessed by under-18 users. The terms also describe the service as intended for professional or business development use, not consumer use. FolioVault's adults-only audience does not waive the API user's/developer's independent age and permitted-use requirements. Source: https://ai.google.dev/gemini-api/terms
- No one should evade these requirements through a false birth date, borrowed account or account sharing. Reassess a Google integration only when an eligible adult operator and the actual product use case meet all current terms.
- A provider-neutral interface alone is not a functioning AI feature. Until a compliant on-device model or another explicitly eligible provider is selected and tested, the controls must stay hidden/disabled and no chat content may leave the device/server for AI processing.
- Do not send the full conversation by default. Submit only the selected draft and the minimum user-selected context needed for the requested transformation.
- Never send PDFs, activation codes, public/private keys, access tokens, owner passphrases, recipient labels or device fingerprints to a writing provider.
- Do not retain prompts or transformed drafts as a FolioVault server history. Keep draft state in memory unless the user explicitly saves it.
- External providers require a documented review of their current age requirements, terms, data retention, training use, region, subprocessors and deletion controls before use.
- If a local/on-device model is chosen, verify its licence, APK size, device memory/CPU use, offline behavior and Bangla/English/Banglish coverage. No model is bundled in this build.
- Never add a provider API key to Android code/resources. Any approved provider call must be server-side, authenticated, rate-limited, budget-capped and isolated from PDF secrets.

## Security and moderation interaction

- AI writing assistance is not a way to bypass FolioVault language policy. Outgoing text still passes through the same server-side moderation rules.
- A flagged message is not sent. The current warning explains that the second Recipient violation blocks the registered key across FolioVault Recipient access until Owner review/reset.
- Keep the AI feature focused on neutral writing assistance and normal conversation.
- No audio generation, audio transcription or audio messages are included.

## Release gates

- [ ] Implement and test server-verifiable 18+ age assurance across Owner, Recipient activation, PDF access and chat endpoints.
- [ ] Choose a provider or on-device model with documented age suitability, permitted use and privacy.
- [ ] Record current terms/privacy review and allowed data categories.
- [ ] Implement user-triggered draft-only controls and explicit opt-in.
- [ ] Add language tests for Bangla, English and Banglish including mixed-script text.
- [ ] Add server-side authentication, per-user limits and budget ceilings if an external service is ever approved.
- [ ] Verify no message is sent until the user explicitly presses Send.
- [ ] Keep the feature disabled until all gates pass.
