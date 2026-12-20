# FolioVault WS8 — Managed Bot Protection Decision Record

**Date:** 20 December 2026
**Status:** Decision proposal; not enabled in any environment
**Scope:** Non-UI architecture and provider selection only. Android challenge presentation remains deferred with the UI phase.

## Current source evidence

- Backend uses SlowAPI with get_remote_address and process-local counters.
- Route-level limits exist on sensitive operations, including Owner authentication and activation / attestation endpoints.
- Production forces rate limiting on, but the current limiter is not a durable cross-instance quota and its in-memory counters reset with a process restart/cold start.
- No Turnstile Siteverify integration, Cloudflare Bot Management policy, provider secret, site key, or completed bot-protection prototype was found in the canonical repository during this review.
- No Cloudflare account configuration was inspected or changed.

## Provider comparison

### Cloudflare Turnstile Free

Cloudflare's current plan documentation (updated 1 Dec 2026) lists a Free plan with up to 20 widgets and unlimited challenge / verification requests; Cloudflare describes it as suitable for most production applications. It can be used independently and does not require the API domain to be proxied through Cloudflare.

A native Android app cannot run Turnstile as a native SDK. Cloudflare documents an embedded WebView implementation: the app must load a page that hosts the widget. This creates a UI/client dependency, so backend-only work cannot activate the complete control yet.

The server must submit each client token to Cloudflare Siteverify. A client-side widget alone offers no protection. Tokens have a 300-second lifetime and are intended for one use; validation must check the success flag and should also enforce the expected action and hostname. The token must not be logged or stored in plaintext.

### Cloudflare Bot Management

Cloudflare documents Bot Management for Enterprise as a paid add-on. It offers request bot scores (1–99), analytics, and rule-based actions. This is broader edge protection than FolioVault currently needs and requires an Enterprise entitlement / account-team enablement. No evidence establishes that the current Render origin is routed through a Cloudflare-proxied zone.

## Recommendation

Use **Turnstile Free as the initial managed challenge candidate**, subject to owner/provider approval and a privacy review. Do not purchase or plan against Enterprise Bot Management for the first release.

Keep Turnstile as an additional control, not a replacement for:
- existing endpoint-specific SlowAPI rate limits;
- device-key attestation and proof-of-possession;
- activation-code expiry and single-use database transitions;
- durable per-activation attestation challenge quota;
- upstream edge/network controls when the API domain and hosting route are formally configured.

Challenge only high-risk, unauthenticated actions (initial activation challenge issuance and activation) in the first rollout. Do not require a browser challenge on every protected page-image request; doing so would create avoidable UX friction and would not repair the underlying authorization controls.

## Required implementation contract

1. The Android client obtains a token from an approved Turnstile widget hosted on a controlled hostname. The integration uses an embedded WebView only after the deferred UI phase resumes.
2. The client sends a fresh token with each protected action; tokens must not be reused across activation-challenge and activation requests.
3. The backend alone calls POST https://challenges.cloudflare.com/turnstile/v0/siteverify. The secret key is backend-only and is never included in APK resources, BuildConfig, logs, crash reports, or API responses.
4. Backend verification must use bounded connect/total timeouts, bounded response size, strict JSON response validation, and fail-closed behavior whenever the challenge is required but Siteverify is unavailable or malformed.
5. Backend must check success == true, the exact configured hostname, and the route-specific action value. It should use Cloudflare's idempotency key support for an application request retry that reuses the same validation attempt.
6. Invalid, expired, duplicate, wrong-hostname, or wrong-action tokens must not reach activation business logic. Only generic failure codes are returned to clients; provider error detail and secrets stay in server logs with safe redaction.
7. Add deterministic mocked Siteverify tests for success, invalid/expired/duplicate token, hostname mismatch, action mismatch, timeout, non-2xx, invalid JSON, oversized response, missing secret and retry behaviour before any feature flag can be enabled.
8. A required-mode configuration must fail startup if the secret, site key, expected hostname, or required action mapping is incomplete. A missing/invalid secret must never silently disable enforcement.
9. Review Cloudflare's data processing/privacy implications and the user-facing challenge flow before production enablement. Minimize forwarded IP data; send remoteip only when there is a documented need and privacy approval.
10. Start in a dedicated staging hostname with test keys and synthetic accounts. Verify legitimate Android clients, denied tokens, rate limits, and provider/network outage handling. Do not enable on production until staging evidence and owner approval exist.

## Owner decisions / external gates

- Approve Cloudflare as the challenge provider and accept the provider data flow.
- Create a widget with exact staging and production hostnames and provide the public site key plus the private backend secret through Render's secure environment-variable UI.
- Approve the challenge hostname and exact action strings.
- Approve the Android WebView user flow when the UI phase begins.
- Approve staging config/deployment before a live staging acceptance run.

## Current disposition

**WS8 remains BLOCKED / NOT CONFIGURED.** The Turnstile Free option is the recommended candidate, not an enabled control. No Cloudflare account, widget, secret, DNS, WAF rule, Render variable, or live endpoint was changed.

## References

- Cloudflare Turnstile plans: https://developers.cloudflare.com/turnstile/plans/
- Cloudflare Turnstile mobile implementation: https://developers.cloudflare.com/turnstile/get-started/mobile-implementation/
- Cloudflare server-side token validation: https://developers.cloudflare.com/turnstile/get-started/server-side-validation/
- Cloudflare Bot Management for Enterprise: https://developers.cloudflare.com/bots/get-started/bot-management/
- Cloudflare Enterprise Bot Management plans: https://developers.cloudflare.com/bots/plans/bm-subscription/
