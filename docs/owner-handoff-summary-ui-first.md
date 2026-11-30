# FolioVault — Owner Handoff Summary (2026-12-01)

This file preserves the Owner's current priorities and execution order for future ChatGPT conversations. Treat it as the current project handoff unless the Owner changes the order.

## Current GitHub state

- Repository: SH55052/foliovault-backend
- UI-first branch: `ui-first-messenger-profile-20261201`
- Draft PR: https://github.com/SH55052/foliovault-backend/pull/7
- PR #7 is stacked on Draft PR #4 and remains unmerged.
- Latest confirmed UI-first commit: `d74f4e6a402c5879a9138215cc212be502edd291`
- No production deploy, migration, merge, or destructive storage cleanup is authorized by this handoff.
- Code changes are not verified until Android compilation/tests and required device checks pass.

## Owner's required execution order

### Phase 1 — Functional UI corrections (must come first)

1. **Receiver-only Message Request**
   - Remove the duplicate private-chat/request cards from the Owner/Admin dashboard.
   - Owner conversations are managed in the dedicated Owner Chats inbox.
   - In the Recipient Chats section, show a clear per-grant **Request message** action when no request exists, and **Request again** after a declined request.
   - The action opens the Recipient's own grant-scoped thread, where the Recipient writes and submits the request.
   - Request controls must be visible to the Recipient, not presented as an Admin card. Owner sees incoming pending requests in the Owner Chats inbox and can Accept/Reject.
   - Do not invent endpoints or change request authorization direction.

2. **Offline / connection errors**
   - A global offline banner was committed to MainActivity on the current branch using Android validated-network callbacks.
   - Verify that the banner updates correctly on disconnect/reconnect and that all network actions display clear errors.
   - No silent failures. Never show a failed request/upload as successful.
   - Retry automatically only safe/idempotent reads. Do not repeat uploads or state-changing actions without user action/idempotency support.

3. **Screenshot / screen-recording policy**
   - Keep Android `FLAG_SECURE` for protected content.
   - First reliably detected screenshot/screen-capture attempt: warning popup says a second confirmed attempt will trigger a temporary ban.
   - Second confirmed attempt: temporary ban (Owner gave 3 days or 1 week as examples; duration must be a configurable policy value).
   - After temporary ban expires, a further confirmed attempt: permanent FolioVault ban for the registered cryptographic device key.
   - The same server-enforced ban state must block protected PDF access, normal chat and AI chat.
   - Owner review/reset must be authenticated and audited.
   - Android cannot reliably detect every screen-recording method or external camera. Never claim universal capture detection, physical handset lockout, IMEI blocking or immutable hardware bans.

### Phase 2 — Premium branding and complete UI redesign

After Phase 1 is complete, redesign the product UI to a premium, coherent brand standard:
- Original FolioVault logo, launcher/adaptive icon and brand identity.
- Premium splash/loading design, without fake progress or unnecessary delay.
- Consistent typography, color system, spacing and components.
- Owner and Recipient dashboards.
- Messenger inbox/thread, Owner profile, document library, folders, storage, activity, security settings and protected viewer.
- Polished transitions, loading/empty/success/warning/error/revoked/disabled/ban states.
- Keyboard-safe composer, responsive 360dp/600dp/landscape, large text, light/dark mode and accessibility review.
- No profile photo upload or extra image storage; retain the static Vault Guardian identity unless Owner changes this.

### Phase 3 — UI verification

- Compile the current Android branch.
- Run Android unit/Robolectric/UI tests.
- Check 360dp, large font, landscape, dark mode, keyboard and accessibility.
- Test network disconnect/reconnect and request/upload error behavior.
- Verify screenshot-warning behavior only on Android APIs that reliably expose it.
- Record exact CI results and failures; do not claim completion without evidence.
- APK build is a later gate, after all pre-APK tasks are completed.

### Phase 4 — Backend/server work

Only after Phase 1–3:
- Implement/verify Receiver message-request flow and server authorization.
- Implement server-side graduated screenshot policy and shared key-ban enforcement across PDF/chat/AI.
- Ensure offline/error state behavior is honest and safe.
- Complete remaining staging/security/API integration tasks.
- Preserve device-bound grants, per-grant token separation, P-256 proof-of-possession, private server-side PDF rendering, no client PDF bytes/keys, and no production changes without approval.

### Phase 5 — Existing backlog

After the new UI and backend work, return to the previous unfinished Sections 1–11 and master checklist. Do not forget:
- Messenger and profile polish.
- Bangla/English/Banglish AI chat requirements and optional Owner-controlled auto-reply (off by default, only after provider/model eligibility, privacy and safety gates).
- AI cannot access PDF bytes, activation/share codes, tokens, credentials, private keys or unrelated recipient data.
- Security-sensitive actions require explicit Owner confirmation.
- Upload per-file and total batch progress must be truthful.
- Owner library shows registered PDFs, not raw encrypted object keys; storage inventory separately shows unregistered/test objects. Never auto-delete objects.
- Prior backend/staging errors and blocked tasks remain recorded; under the Owner's workflow, a failed task is not retried unless explicitly reopened.

## Current implementation / verification notes

- PR #7 currently has Messenger inbox/thread navigation, Owner profile identity panel, AI status card (not live), upload progress UI and hidden-by-default raw storage object names from earlier commits.
- A global offline status banner and validated connectivity monitor were committed in `d74f4e6`. Android build/test verification is pending.
- A subsequent bulk edit intended to remove duplicate Owner chat cards, add Recipient inbox request CTA, and update UI policy docs failed at script parsing with `SyntaxError: Unexpected identifier 'FLAG_SECURE'` before execution. No edits from that batch were applied. Per the Owner's no-retry workflow, that failed batch was not retried; the missing UI correction remains outstanding.
- Latest workflow run for `d74f4e6` failed. Job step listing was empty and log retrieval returned `BlobNotFound`; exact CI cause is unavailable. Do not claim the code compiled.
- No PR merge, production migration/deployment, or storage deletion has occurred.

## Owner's latest explicit priority

Do not jump straight to backend/server work. Complete the Receiver Message Request placement, offline/error handling and capture-policy UI correction first; then premium branding/UI redesign and verification; then backend/server; then the old Sections 1–11 backlog.
