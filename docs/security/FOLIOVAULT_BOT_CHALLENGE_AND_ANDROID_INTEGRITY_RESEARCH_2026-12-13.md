# FolioVault — Bot Challenge and Android App Integrity Research

**Research date:** 13 December 2026  
**Repository:** `shadman122007/foliovault-backend`  
**Scope:** Assess Cloudflare Turnstile and Google Play Integrity for the remaining server-side bot-abuse and Android app/device-integrity gaps. This is a design/research note, not an implementation or security certification.

## Executive decision

Turnstile and Play Integrity solve different problems and are not substitutes:

- **Cloudflare Turnstile** is a browser challenge. It does not run natively in Android; Cloudflare's supported mobile approach embeds the challenge in a WebView. It can provide a human-interaction/automation signal, but adds browser runtime, cookies/storage, navigation and accessibility complexity to a native Android product.
- **Google Play Integrity** is a native Android app/device/account integrity signal. The backend verifies the signed verdict and uses it as one risk input. It is not a CAPTCHA, does not prove that a human is operating the device, and does not replace FolioVault authentication, request-signature verification, MFA/step-up, rate limits or authorization.

**Recommended direction:** preserve the current native Android experience and evaluate Play Integrity as an additional server-verified risk signal only after Play distribution, production application identity, signer custody, Google Cloud project and Play Console configuration are confirmed. Reserve Turnstile WebView for a separately justified browser-facing or exceptional challenge flow; do not embed it into every native login or API request by default.

No integration, account setup, Google Cloud project, Play Console linking, API enablement, secret creation, deployment or billing change was performed.

## 1. Cloudflare Turnstile on native Android

Cloudflare's official mobile implementation states that Turnstile requires a browser environment because it executes JavaScript in the visitor's browser. In a native mobile application it must be presented through a WebView that loads a webpage containing the Turnstile widget. The documented Android WebView requirements include JavaScript, DOM storage, access to `challenges.cloudflare.com`, standard browser APIs and stable browser characteristics. Cookie/local-storage restrictions can make the challenge fail.

Security requirements:
- The Android client must never contain the Turnstile secret.
- The app submits the challenge token to FolioVault's backend over the authenticated HTTPS request.
- The backend performs Siteverify validation and checks the expected hostname, action and relevant challenge context before accepting the protected operation.
- Treat tokens as short-lived and single-use. Cloudflare documents a 300-second validity window and `timeout-or-duplicate` for expired/reused tokens.
- Network retries must not turn a single challenge into repeated successful authorization. Use documented idempotency behavior where applicable and issue a fresh token after expiry or redemption failure.
- A client-side success callback alone is not security evidence.

Implications for FolioVault:
- A WebView challenge adds a second rendering/accessibility stack and a web origin to a privacy-sensitive native app.
- It would need an explicit navigation allow-list, no arbitrary content loading, strict message-bridge design, no secret in JavaScript, and tests for cookies, process recreation, offline/retry, accessibility and TalkBack.
- It is not a replacement for server authorization or privileged step-up.
- If a Turnstile challenge is considered later, place it only on abuse-sensitive entry points where its added friction is justified. Keep a server-controlled fallback/recovery policy that does not create a bypass for attackers.

Official sources:
- Cloudflare mobile implementation (updated 5 May 2026): https://developers.cloudflare.com/turnstile/get-started/mobile-implementation/
- Cloudflare server-side validation (updated 1 December 2026): https://developers.cloudflare.com/turnstile/get-started/server-side-validation/

## 2. Google Play Integrity for native Android

Play Integrity is designed to help a backend assess whether requests come from a recognized app, installed through Google Play, running on a device that meets the requested integrity criteria. The backend should make the authorization/risk decision using a decrypted and verified verdict; the client must not be trusted to self-assert a pass result.

Useful verdict families include:
- `appIntegrity`: application identity/signing recognition, including `PLAY_RECOGNIZED` and `UNRECOGNIZED_VERSION`.
- `deviceIntegrity`: device integrity labels such as `MEETS_DEVICE_INTEGRITY`; empty/unevaluated results may occur in unsupported or untrusted environments.
- `accountDetails`: licensing/account-related information such as Play entitlement.
- `requestDetails`: request-binding information that can help ensure the verdict belongs to the operation being evaluated.

For Standard requests, Google recommends computing a digest of relevant request parameters and placing it in `requestHash`. The backend recomputes and compares that digest after verifying the token. Never place secrets or raw sensitive information in `requestHash`; hash a canonical request representation. Standard requests are documented as automatically protected against replay attacks.

Setup and operational prerequisites:
- A Google Cloud project is mandatory to enable and use the API.
- For apps distributed through Google Play, Google recommends linking the Cloud project in Play Console. Linking enables configuration/reporting and is required for quota-increase eligibility.
- Google states that an app must be available on Google Play and the Cloud project linked in Play Console to request a quota increase.
- `UNLICENSED`, `UNRECOGNIZED_VERSION` and `UNEVALUATED` are meaningful states. They can be produced by legitimate sideload, debug, emulator, rollout or unrecognized distribution cases. FolioVault must define a documented risk/step-up policy rather than treating every non-pass as proof of malicious intent.
- A verdict is not a globally unique, permanent hardware identity. Do not market Play Integrity as unspoofable handset identity or as a replacement for a properly enrolled device key and server-side revocation state.

Implications for FolioVault:
- Existing per-request proof-of-possession signatures and server-side device binding remain authoritative for request authentication.
- If enabled in a future release, Play Integrity should be verified server-side and bound to selected high-risk operations, such as new-device enrolment, owner credential changes, or recovery actions, not blindly required for every read request.
- Define policy for Play Store vs direct APK distribution before implementation. Debug CI APKs and locally installed builds may not produce production Play-recognition verdicts.
- Do not block a legitimate user solely on an `UNEVALUATED` result without a recovery/step-up path.
- Play Integrity must not decide whether a document is banned, whether a global device ban is lifted, or whether an Owner approved renewal. Those remain server-side application rules.

Official sources:
- Play Integrity overview: https://developer.android.com/google/play/integrity/overview
- Standard request and `requestHash`: https://developer.android.com/google/play/integrity/standard
- Verdict definitions: https://developer.android.com/google/play/integrity/verdicts
- Setup, Cloud project and Play Console linking: https://developer.android.com/google/play/integrity/setup

## 3. Comparison and fit

| Concern | Turnstile | Play Integrity |
|---|---|---|
| Native Android support | WebView-based browser challenge | Native Android SDK/API |
| Primary signal | Browser challenge / automation risk | App, device and Play-account integrity |
| Server verification | Mandatory Siteverify | Mandatory backend token verification/decode |
| Human proof | Challenge signal; not absolute | No; not a human challenge |
| Distribution assumptions | WebView and reachable Cloudflare challenge origin | Google Play recognition depends on package/signing/distribution configuration |
| Main integration cost | WebView, cookies, UI/accessibility and web-security boundary | Cloud project, Play Console, SDK/backend verification and policy for unevaluated verdicts |
| Replaces authentication/MFA | No | No |
| Recommended FolioVault role | Optional challenge for selected abuse-sensitive flows | Candidate risk signal for high-risk native actions |

## 4. FolioVault implementation gates

Before selecting either approach:
1. Close the current release identity decision: production application ID, signer custody, Play distribution strategy and supported Android versions.
2. Define the protected operation(s) and abuse model. Do not introduce a challenge globally without a threat-based reason.
3. Specify server-side request binding, token expiry, replay, rate limits, retry, audit metadata and privacy handling.
4. Define explicit recovery behavior for offline devices, Play Services unavailable, sideload/debug builds and `UNEVALUATED` verdicts.
5. Confirm plan, quota, contractual terms and total cost are compatible with the user's no-paid-resource constraint.
6. Add tests for forged, expired, duplicated, wrong-action, wrong-host and cross-session tokens; test both server accept and reject paths.
7. Keep all device/document-ban and session-renewal decisions in FolioVault's backend domain logic.

Current status:
- **Turnstile:** researched only; no WebView, widget or Siteverify route.
- **Play Integrity:** researched only; no dependency, Cloud project, Play Console link or backend verification endpoint.
- **Privileged MFA/step-up:** still a separate security workstream and not closed by either option.
- **Android Key Attestation:** remains separately tracked in `FOLIOVAULT_ANDROID_KEY_ATTESTATION_ARCHITECTURE_2026-12-12.md`; Play Integrity does not retroactively attest existing Keystore keys.
- **Independent security assessment:** still required after implementation and regression validation.

## 5. Evidence boundary

The findings above are based on official platform documentation. They do not establish that FolioVault has these controls implemented, enabled, paid for, configured or accepted by Google/Cloudflare. No production or staging service was contacted. No secrets, tokens, account credentials or user data were used. Product-wide age policy has not been changed by this provider research.
