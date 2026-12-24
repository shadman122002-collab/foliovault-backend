# FolioVault — 11 December Source Continuation Audit

**Repository:** `shadman122007/foliovault-backend`  
**Branch:** `work/folio-ui-source-completion-20261209`  
**Base:** `main` at `0a725c339863fe0894871da14d546380b64aba87`  
**Scope:** source-only logic, quota/limit, ban-enforcement and UI continuation.  
**Verification freeze:** ACTIVE. No build, compile, lint, tests, CI, APK, emulator render, migration or deployment was run.

## 1. Recipient-first chat request and copy-code source status

The current source already contains the Recipient-first request contract:

- Recipient creates the first request at `POST /api/v1/documents/{document_id}/chat/requests`.
- Owner alone accepts or rejects that request.
- Owner-originated request creation and Recipient-side decision routes are absent.
- Backend `_create_request` rejects non-Recipient initiation; `_decide` rejects non-Owner decisions and accepts only Recipient-originated requests.
- Message send endpoints require the latest request to be accepted.
- `backend/tests/test_chat_request_direction.py` contains source regression cases for these rules. The test file has not been executed.

The replacement Owner UI already exposes Copy controls for both single-document activation codes and folder-assignment codes. Both use Android ClipboardManager and show success/failure feedback. This continuation marks copied activation codes as sensitive clipboard content on Android 13+ using `ClipDescription.EXTRA_IS_SENSITIVE`. No raw code is logged or persisted by this action. Clipboard behavior has not been exercised on a device.

## 2. Ban-scope defect found and corrected in source

A source defect was found in `backend/app/security.py`: a permanent `ChatModerationState` policy was also being consulted by the global device-ban helper. That meant a conversation-only moderation ban could block PDF access and unrelated FolioVault features.

Source corrections:

- Global app/device restriction now consults only the explicit `GlobalDeviceBan` record.
- Missing device-key fingerprints fail closed with `DEVICE_KEY_UNAVAILABLE`; an absent fingerprint is no longer treated as “not banned”.
- Global device-ban evaluation now occurs before the per-grant revoked check in the common device authorization dependency. This preserves the app-wide `DEVICE_POLICY_BANNED` response after the global-ban route revokes every grant as a containment action.
- Chat moderation remains scoped to chat send/policy logic and cannot independently become an app-wide device ban.
- Recipient client now handles `DEVICE_POLICY_BANNED` as an installation-wide blocked state: it attempts to clear every in-memory token sharing the same key fingerprint, cancels page/preparation/chat/notification work, purges protected page bitmaps and blocks the Recipient workspace.
- `DOCUMENT_GRANT_BANNED`, `DOCUMENT_DISABLED` and per-grant `DEVICE_REVOKED` clear only the affected grant token. The Recipient library shows the returned access issue and disables Open/Renew for that grant while unrelated grants remain available.
- Owner Security wording now distinguishes “Block this device from FolioVault” from “Ban this document”. It explains that global unban does not revive revoked grants; fresh activation codes are required.

A new unexecuted test source file, `backend/tests/test_ban_scope_enforcement.py`, covers the separation of conversation moderation from global device bans and fail-closed handling of a missing fingerprint.

### Route enforcement map

| Route family | Global device ban | Document/grant ban | Enforcement path |
|---|---|---|---|
| First activation `POST /api/v1/activate` | Explicit fingerprint check before code redemption | Explicit document-level recipient-ban check before binding creation | `main.py` |
| Device challenge `POST /api/v1/auth/challenge` | Explicit | Explicit | `main.py` |
| Token exchange/renewal `POST /api/v1/auth/token` | Explicit | Explicit, plus approved 24-hour access-window gate | `main.py` + `renewal.py` |
| Document metadata and protected page retrieval | Common dependency | Common dependency | `require_authorized_device_with_pop` |
| Preparation status and retry | Common dependency | Common dependency | `preparation_routes.py` |
| Recipient notifications and read action | Common dependency | Common dependency | `renewal.py` |
| Recipient chat request, timeline, messages, reports and lifecycle | Common dependency | Common dependency | `chat_routes.py` |
| Owner renewal approval/denial | Explicit check against the target device key | Explicit check against the target document/grant | `renewal.py` |
| Owner ban/unban controls | Owner-session protected | Owner-session protected | `main.py` |

Owner-only document, folder, storage and security-management routes are protected by the Owner session, not by Recipient device-ban checks. The route map is source inspection only; no endpoint was called against production and no route integration tests were run.

Global device ban revokes all bindings sharing the cryptographic key fingerprint, expires their access windows, invalidates outstanding challenges and cancels in-progress preparation. Global unban removes the ban record only; it does not un-revoke old bindings or restore old tokens. Document ban sets the document-level ban and the associated grant flags; document unban clears those document-specific flags but does not reverse an independent device revocation.

## 3. Upload, PDF, storage and API limits traced from source

| Boundary | Current source value/behavior | Meaning |
|---|---|---|
| Android Owner PDF selection/upload | 20 MiB per file (`20 * 1024 * 1024`) | Per-file limit; batch files upload sequentially as independent documents |
| Backend upload parser | `MAX_PDF_UPLOAD_BYTES = 20,971,520` | Same 20 MiB hard request-body bound; reads at most limit + 1 before rejecting |
| PDF page count | `MAX_PDF_PAGES = 100` | Per-PDF maximum, checked by isolated renderer |
| Render worker | 512 MiB address-space limit; 15 CPU seconds; 25-second subprocess timeout | Per worker operation; not an overall document preparation SLA |
| Render concurrency | 1 worker; semaphore wait capped at 5 seconds | Concurrent rendering can return `RENDER_BUSY` |
| Render output | 150 DPI setting; max dimension 3,508 px | Bounded page-image output; actual output depends on source page geometry |
| Client HTTP | 25-second connect; 65-second read/write | Client transport timeouts, not proof the server finishes within those values |
| Protected page endpoint | 90 requests/minute | Abuse/rate limit, not a page-count or storage quota |
| Preparation status/retry | 60/minute status; 5/hour retry | Rate limits; retry can return in-progress or retry-limit errors |
| Managed storage inventory | Counts and bytes under `documents/` and `prepared-pages/` only | Measured usage, not a configurable aggregate storage quota |
| Storage adapters | Neon Object Storage and R2 use S3-compatible paginated listing | Provider permissions, pagination, consistency and large-bucket latency remain unverified |
| Chat | Request 20/hour; message send 30/minute; inbox/timeline 60/minute; lifecycle 20/hour | API abuse controls; no audio-message storage contract exists yet |

Other source route limits include: Owner login 10/minute; Owner credential rotation 10/hour; PDF upload 20/hour; document list 60/minute; activation-code issue 30/hour; activation 10/minute; challenge/token exchange 30/minute; document metadata 60/minute; storage-check 3/hour; storage inventory 12/hour; Owner folder create/rename/delete 30/hour; folder list and document move 60/minute; folder activation-code batch 20/hour; permanent document delete 20/hour; Owner renewal list 60/minute and approve/deny 30/minute; notification operations 60/minute. These limits are route-level rate limits, not storage entitlements.

**No aggregate account storage quota or remaining-quota API is present in the inspected source.** The Owner sees measured encrypted usage only. Do not invent a storage allowance or “remaining GB” value.

## 4. 24-hour lifecycle source observations

- Default Recipient access-token TTL: 86,400 seconds (24 hours).
- Owner/Admin session TTL: 86,400 seconds (24 hours); server rejects expired sessions and Android schedules local auto-logout.
- Activation code TTL: 24 hours and single-use.
- Recipient device binding is stored locally in encrypted storage; the access token itself is RAM-only.
- When a token expires, the client uses the existing device-bound Keystore key to obtain a challenge and sign token exchange; it does not ask the Recipient to re-enter the activation code during a valid approved access window.
- After the approved access window expires, the server creates a renewal request and returns `OWNER_APPROVAL_REQUIRED`; Owner approval grants a new 24-hour window. Denial/expiry does not renew access.
- Existing Owner credential/passphrase mechanism is unchanged. No new passkey requirement was added.

These are source observations, not a live authentication test.

## 5. Chat and PDF AI Assistant remaining product work

The current chat presentation is still a basic text-only conversation UI, not yet the requested full Messenger-like liquid-glass experience. Current API/schema supports text bodies only. It does not yet support audio payloads, audio storage, audio playback or audio retention. Image/video attachments must remain unsupported.

The user has explicitly allowed text and audio messages but has not specified the maximum audio-message duration or size. Do not choose a cap, codec, retention period or storage budget without the user's instruction. Until that limit is approved, audio implementation remains blocked; do not silently ship unrestricted audio uploads.

The PDF AI Assistant has a recorded privacy/cost specification but no approved provider or budget. It must remain disabled by default until Owner document-level opt-in, Recipient consent, provider terms/retention/data-region review, safety/multilingual quality and cost approval are complete. Never send original PDF bytes, page images, keys, activation codes, credentials, tokens or device attestations to an AI provider. Any later document-aware request must send only the minimum selected-page extracted text after explicit consent and server-side authorization. Web search must never include private page text.

## 6. UI source and reference status

- The 29-image `refimg.zip` analysis is recorded in `FOLIOVAULT_REFERENCE_IMAGE_ANALYSIS_2026-12-11.md`; use its filename-based FAV mapping and separate Milky Opalescent Vault / Blue System Core identities.
- The current app direction remains Light Mode only, with a glass Mother Theme, page-specific natural atmosphere, stable readable content surfaces and a matte protected PDF canvas.
- The chat UI, AI Assistant glass panel, full visual liquid-glass material fidelity, remaining screen/state/action traceability and rendered reference comparison are not complete.
- Server 404s, slow/indefinite loading and PDF-opening errors remain open blockers. No source audit can mark them fixed.

## 7. Verification and release boundary

No Gradle build/compile, lint, unit/Robolectric/UI/instrumentation test, CI, APK assembly, emulator screenshot, TalkBack session, migration, deployment or physical-device acceptance was run for this continuation. The new backend test source is unexecuted. Production, `main`, secrets, encryption keys and stored objects were not changed. PR #8 remains a draft, unmerged working branch.

Continue the approved source work order. Do not declare the app ready until the UI source milestone is complete, the verification freeze is explicitly lifted, section-wise and full verification pass, server blockers are repaired and the user accepts the APK/device behavior.
## 12 December 2026 — Global Device Ban recovery source trace

- Source implementation is documented in `docs/security/FOLIOVAULT_GLOBAL_DEVICE_BAN_RECOVERY_DESIGN_2026-12-12.md` and the security requirements addendum. This is not a validated security acceptance.
- `SecureBindingStore.kt` now keeps a Preferences DataStore marker with server origin and the original 16-character SHA-256 SPKI fingerprint prefix, independent of encrypted grant-list storage. Recipient startup checks it before workspace routing.
- `VaultRepository.kt` refuses to create a new device signing key while the marker exists, requires the current Keystore public-key fingerprint to match, persists a pending encrypted binding before proof-of-possession, and publishes the RAM token only after the final local encrypted write succeeds.
- `RecipientViewModel.kt` and `FolioVaultRoot.kt` restore the app-wide blocked state and provide a same-key Owner recovery-code entry only when the saved original identity is verifiable. In-app unlink/reset do not clear the marker or delete the signing key during a global ban.
- Backend `main.py` stamps every currently matching document with the old key fingerprint, revokes matching grants, invalidates unconsumed codes/challenges and cancels pending preparation. Owner unban does not resurrect any old grant. New codes for a locked document are fingerprint-bound; a wrong key is rejected before code consumption. Correct same-key activation stays revoked/pending until the signed challenge is verified.
- `0012_global_ban_recovery_identity.py` adds the document lock, activation-code key binding, pending binding flag and durable server confirmation timestamp. It is not applied.
- Important trust boundary: the fingerprint is a signing-key identity, not a unique physical-device identifier. The local Preferences marker is not hardware-tamper-resistant or guaranteed to survive app-data clear/reinstall. Existing documents locked to the former key reject a replacement key, but preventing reinstall/new-key use across unrelated future grants requires a server-verified Android Key Attestation/device identity design, not present in the current source. The backend also cannot prove that the official app completed the local encrypted save before it requested the signed challenge; only the client ordering is source-enforced.
- Verification: source fetch/read-back only. No compile, tests, CI, APK, migration execution, DB operation, staging, deployment, emulator or device acceptance was performed for these new commits. Gate 2 remains in progress; Gate 3 remains frozen.

## 12 December 2026 — Global Device Ban concurrency, lock order and reassignment audit

Source follow-up identified and addressed:
- Same-key activation/auth races with global-ban insertion.
- Different-key activation races on documents being globally banned.
- Device/document row-lock inversion across preparation, renewal, bans and deletion.
- Re-locking a reassigned document to a historical, already-revoked device key.
- Pending renewal requests surviving a global ban.

Current source changes:
- PostgreSQL-only transaction advisory lock keyed by normalized SHA-256 SPKI fingerprint, centralized in backend/app/security.py.
- Applied before state changes to activation, challenge, token exchange and post-auth renewal mutation; proof-of-possession middleware also acquires it before reading/modifying protected binding state.
- Global ban acquires key lock, then per-document row locks in deterministic order, re-queries every binding after each document lock and revokes an active cross-key grant only where necessary to preserve the original-key recovery lock.
- Historical revoked grants that have been replaced do not trigger a new document recovery lock. Existing locks owned by another fingerprint are preserved.
- Pending renewal requests for affected bindings are cancelled/audited.
- Shared row lock order is Document -> DeviceBinding -> DocumentPreparation / RenewalRequest. Owner global-unban does not row-lock DeviceBinding.
- SQLite does not provide the same transaction-scoped advisory lock semantics; the PostgreSQL production path is the intended concurrency boundary.

Relevant source commits:
- 50805f7e7c268d34fb33739102ca81036acf43d0 — central advisory lock and protected auth use.
- 762352f128040031eb1a230233d31e98b9ba3273 — activation/global ban/challenge/token serialization and document re-query.
- b11d2b5fba0d53163f45044f081a97831005e947 — document-before-binding locks on challenge/token exchange.
- dd485e20052be49f2575471da97b5c158f78eced — preparation worker/cleanup lock order.
- 5bae67ec4876d70b05d60ff6d7890406a4bbb5ac — renewal lock order.
- dba386f7977a0bf6b653eac313ddecacea0bd821 — document ban/unban lock order.
- e629d6a25de536f14b95f275c33b75ace82af010 — document deletion lock order.
- a9dc81f4222e6d5dbf6f8b898150e4c38b4fd49c — global unban row-lock removal and pending renewal cancellation.
- 65ee4b99efa07fd78ef418da72ebf29c5264651d — renewal reacquires key policy lock before its own mutation.
- e7c8730cffc7e20a9a4ee780509b88bf7a89b1e5 — API schema admits cancelled renewal status.
- 5b20e1daac5cc9664ec24f75a5145be5a10a9909 — preserve reassigned documents and other fingerprint recovery locks.

This is a static source read-back record only. No Python compile/import/type/lint, backend tests, DB transaction/concurrency simulation, PostgreSQL or SQLite runtime, migration execution, CI, Android build/test/APK or deployment was run. In-flight requests authorized before the ban transaction commits may complete; the guarantee is that later authorization/renewal operations are blocked after the committed policy transition.
## 12 December 2026 — Owner global-ban inventory and recovery when no binding survives

Added an independent Owner security-management path for GlobalDeviceBan records whose DeviceBinding rows may have been cascade-deleted with their Documents:
- Owner GET /api/v1/owner/device-key-bans returns active signing-key fingerprints, reason/time and count of documents still carrying that fingerprint's recovery lock (bounded to 200 active rows).
- Owner POST /api/v1/owner/device-key-bans/{fingerprint}/unban validates the 16-character hex SPKI fingerprint, acquires the PostgreSQL advisory policy lock and clears the global ban with an audit event. It does not require a surviving device/document row and never restores old grants.
- OwnerSecurityScreen now displays an independent active-ban inventory with refresh, loading/empty/error and confirmation states. The user-facing copy clearly says old grants remain revoked.
- OwnerViewModel stores the inventory only in active session state, clears it on sign-out/session expiry/server-origin changes and ignores stale results after the account/server context changes.
- A fresh normal same-key activation after Owner unban, on a new/reassigned document that has no old recovery lock, now atomically persists the encrypted new binding and removes the local global-ban marker. The original Keystore signing key is still required while the marker exists, and the access token is stored only after local persistence succeeds.

Client/source additions and commits are recorded in the Global Device Ban recovery design. Action matrix updated to 43 Owner / 26 Recipient methods; this increment is two Owner methods: refreshGlobalDeviceBans and unbanGlobalDeviceKey.

Static source review only; no API, Compose, DB, concurrency, session or device test was run.

## 12 December 2026 — Owner session and activation-code TTL environment override audit

Source review confirmed the activation-code endpoint hard-codes a 24-hour expiry and does not consume the old `ACTIVATION_CODE_TTL_HOURS` field. The unused Settings field was removed. Owner login and credential rotation previously read environment-overridable `OWNER_SESSION_TTL_SECONDS`; both now issue a fixed 24-hour session, and the unused Settings field was removed. Client auto-logout still follows the server-returned absolute expiry. The separate Recipient access/renewal `TOKEN_TTL_SECONDS` remains a setting with a 24-hour default. No compile/config test/runtime expiry test was run.


## 12 December 2026 — Recipient local-grant status after unban

Added a separate `isGlobalBanRevoked` persisted-binding flag so older local grants do not appear active after an installation-wide ban has been removed:
- Marker-first write: commit the GlobalDeviceBan marker, then best-effort re-encrypt matching local binding records with the revoked tombstone.
- The new field defaults to false so existing encrypted record JSON remains readable.
- The optional metadata write catches key/data-unavailable and other storage failures without undoing the durable installation marker.
- Fresh same-key activation/recovery clears the tombstone only on that newly persisted document binding; other old records remain revoked.
- Recipient Library displays the explicit prior-global-ban revocation and disables Open/Renew. Recipient Messages and Notifications use only active local grants. Local unlink remains local-only.

Commits: `a9604bdd7a45934173acab2e9c14c9c04e91a829`, `d95a97c0f60bd28189d78a6e2881e14f84facf0b`, `2060912f2f261d22bbbb9617e981b6c89b4ead22`.

No source compile, serialization compatibility test, DataStore failure injection, UI render, API or device test was run.
