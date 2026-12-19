# FolioVault Task Ledger

Status vocabulary: `NOT_STARTED`, `IN_PROGRESS`, `BLOCKED`, `IMPLEMENTED_UNVERIFIED`, `VERIFIED`, `ACCEPTED`, `NOT_APPLICABLE`.

A task may move to `VERIFIED` only when its acceptance evidence is linked. A CI pass on an older commit does not verify newer source.

| ID | Workstream | Current status | Acceptance evidence / next action |
|---|---|---|---|
| FV-CTRL-001 | Persistent project-control workspace | VERIFIED | Read-only `.project-control/` directory listing + content read-back on 18 Dec 2026 confirmed all five files: README, DECISION_LOG, RESOURCE_REGISTER, TASK_LEDGER, SESSION_HANDOFF. Blob SHAs: d4421b4beb992e9f685cb0018ec5ee2f3b85785c, eade88040a1bded7fa4b5d25562fa32e158f9288, 0c2f5744dcf2f6f4ec9743017646e6f59b2664e8, 89283b8cf531d5d899bef974534fb5a6489400cf, 12a71c17e26b31a7f21fe8ae196d7be5964d764b. |
| FV-RES-001 | Inspect design/UI source materials | DEFERRED | Preserve original Library materials as archive; do not inspect for current implementation or use them as design authority until the later UI phase. |
| FV-RES-002 | Inspect old UI reference images | DEFERRED | No old appearance/design reference may be followed or reused. Reassess only if user supplies a new design direction for the later UI phase. |
| FV-RES-003 | Inspect FAV / appearance assets | DEFERRED | No appearance work in current phase; do not use prior appearance references as design authority. |
| FV-UI-001 | Fresh UI/design requirements | DEFERRED | UI/design is last phase. Establish new direction afresh; do not follow or reuse prior appearance/design references. |
| FV-UI-002 | Remove old appearance layer and implement new UI | DEFERRED | Later phase: remove confirmed presentation-only old UI code/assets and build new UI from a fresh direction. Preserve all functional logic. |
| FV-UI-003 | Rendered UI/accessibility/responsiveness/performance | DEFERRED | Run only after the new UI phase begins and implementation is ready. |
| FV-BAN-001 | Global Device Ban persistence across restart | VERIFIED (Android 16 dedicated CI process-death) | Dedicated process-death Run #44 (50244010937), job 154963139947, completed SUCCESS on source 8dcc7d021fbb789d5176a6fe68fb071f7eea949e: separate seed + force-stop + fresh-process verify each returned OK (1 test), with encrypted DataStore state/ban marker/revoked-grant tombstone/pending attestation/replacement intent and Keystore signing identity retained. Main Validation #526 (50244011009) also SUCCESS on same source, including Android 50 unit/Robolectric tests, backend SQLite/PostgreSQL and Docker/health. Physical handset TEE/StrongBox and live Google revocation are separate OPEN acceptance gates. |
| FV-FUNC-001 | Activation-code lifecycle and expiry | IMPLEMENTED_UNVERIFIED | Backend 24-hour activation expiry and owner-approved renewal tests pass in Run #1008; complete Android/API end-to-end and deployed-service behavior still needs confirmation. |
| FV-FUNC-002 | Owner session lifecycle | IMPLEMENTED_UNVERIFIED | Added `test_owner_session_has_fixed_24_hour_expiry_and_rejects_expired_token`. Run #319 SQLite 66 passed / 1 skipped and PostgreSQL 67 passed, including issued 24-hour expiry plus rejection of expired protected access and credential rotation. Full Android client-to-live-API and deployed-service verification remain open. |
| FV-FUNC-003 | Recipient-first chat workflow | IMPLEMENTED_UNVERIFIED | Backend route-direction and request/accept/message/presence tests pass in Run #1008; full Android interaction/API integration still needs verification. |
| FV-FUNC-004 | PDF upload, page processing, storage and quota accounting | IMPLEMENTED_UNVERIFIED | Backend upload/20 MiB/100-page, managed-storage 4 GB cap, serialized quota, fail-closed inventory and cleanup-retry tests pass in Run #1008; deployed storage and staging behavior remain unverified. |
| FV-FUNC-005 | Document ban vs global device/system ban | IMPLEMENTED_UNVERIFIED | Backend document-ban isolation/global-ban/chat-moderation separation tests pass. Android protected-request DEVICE_POLICY_BANNED propagation and ViewModel fail-closed handling are included in exact-source Run #330 (Android 34 passed, recovery 15 passed). Live deployed API integration and physical recovery acceptance remain open. |
| FV-FUNC-006 | PDF AI Assistant privacy/provider/cost gate | DEFERRED | Not part of the current core-functionality pass; remains disabled until core functionality is accepted and a separate privacy/provider/cost decision is authorized. |
| FV-FUNC-007 | Functional regression and current-head CI | IN_PROGRESS | Latest exact application/test head 71bc4ce23a979af99ec9dd578206b3aa23b3ecd0 targeted by Main Validation #599 / 50456934300; Android, backend SQLite and PostgreSQL18 jobs each runner_id=0 / zero steps; Android security runtime skipped. Last full project pass #542 / 50339206222 remains older source. Isolated migration FK harness 3 passed only. |
| FV-CI-001 | Gate 5 current-head build/test/CI | IN_PROGRESS | Latest exact head 71bc4ce23a979af99ec9dd578206b3aa23b3ecd0: Main Validation #599 / 50456934300 ended before runner allocation, no steps executed. Android/SQLite/Docker/PostgreSQL jobs all runner_id=0; security runtime skipped. Runs #566–#599 are 34 consecutive runner-allocation failures; #542 last complete older-source pass. UI/Gate 3 remains deferred. |
| FV-STAGE-001 | Staging/backend integration | BLOCKED | Root cause verified: Render staging services deploy legacy feature/chat-ai-foundation; its 0015 revises 0014_folder_renewal, while canonical PR 0015 revises 0014_storage_quota_lock. Schema requires forward-only reconciliation. Existing Blueprint list returns exs-dc5v8g97lnhs73dfi3og, but get/update_blueprint return 404; create_blueprint with canonical branch/root render.yaml returns 400 private Git deployment access. No configuration change or deployment. External prerequisite: connect Render Git Deployment Credentials to the canonical private repository, then re-plan/adopt the two staging services and review before approval. |
| FV-SEC-001 | Independent security assessment | NOT_STARTED | Scoped independent assessment and retest evidence. |
| FV-REL-001 | Final release readiness | NOT_STARTED | Production App ID/signer, physical-device acceptance, release build, and all preceding gates accepted. |
| FV-ATT-ADAPTER-001 | WS1 — attestation verifier subprocess response-contract and output handling | IMPLEMENTED_UNVERIFIED | Requires JSON object, exact boolean accepted/unavailable and allowed string TEE/StrongBox status; non-UTF8 stdout/stderr decoding now maps to verifier-unavailable rather than escaping as 500. Source/test commits 06590da2aa4482d691ecaf50870a11111c8c9810, fd9d0fd794269087a35bfa071c3f8b6c067aa592, 66581d33c2591c66576e661f4ad2be25c8575bc3 and 1f6c3cabfb2228d2fe4fc4c4de787c4c820502f7. Isolated exact-readback adapter harness: 17 passed (Python 3.13.5 / pytest 9.0.2). Main Validation #574 pre-runner. |
| FV-ANDROID-ATTESTATION-TEST-001 | WS1 — instrument Android Keystore attestation challenge, certificate and identity lifecycle | IMPLEMENTED_UNVERIFIED | Instrumentation now reads the X.509 leaf, requires its public SPKI to equal the Android Keystore SPKI, checks the exact 32-byte attestationChallenge field and reads attestationSecurityLevel from KeyDescription. It also checks chain recovery, fingerprint stability, request signing and refuses alias replacement; emulator unsupported path verifies fail-closed cleanup. Commits d4e1de7fecc3b8253fc36b5dfa4d4f42adafd39f, 1406c123e0b01e9179bf1e950bd04dae4c232a96, 7b80924cd228f9f225703691b2817087ffaff6a7, a2a819d8eb13c3708c3e1d61476c7f4fd5fc46d1, 964a8f392756d38c5e53faa9a072319bbd8be5cf, 715a0bd2de14dddc170f7146d3504779885522e0, bcd13c5094240e394e0f81bab7e22ba6fda37d8a and current test head 8c460ff2a752c3bcb0c0917715ab90444256e669. Main Validation #591–#594 runnerless; no Android test executed. |
| FV-ATTESTATION-DER-001 | WS1 — parse Android KeyDescription DER challenge/security fields without raw-byte false positives | IMPLEMENTED_UNVERIFIED | Strict DER parser unwraps X.509 extension OCTET STRING + KeyDescription SEQUENCE, reads the fifth attestationChallenge OCTET STRING (exactly 32 bytes) and second attestationSecurityLevel ENUMERATED. Negative fixture places the same challenge bytes in uniqueId to prove substring scanning is insufficient; checks malformed/truncated lengths, field order and leaf SPKI binding. Isolated copied parser harness: 6 checks passed with kotlinc 1.9.0 / JRE 21.0.12. This is not Android instrumentation or full app compile. Source/test head 8c460ff2a752c3bcb0c0917715ab90444256e669; Main Validation #594 failed pre-runner. |
| FV-ATTESTATION-CHALLENGE-RATE-001 | WS1 — bound durable attestation challenge issuance per activation code | IMPLEMENTED_UNVERIFIED | DB-backed quota: max 10 challenges per activation code in a rolling 10-minute window, checked after locking the activation row; overflow returns 429 ATTESTATION_CHALLENGE_RATE_LIMITED with computed Retry-After. Complements, does not replace, per-IP rate limits. API regression issues 10 challenges across distinct test-client IPs and verifies the 11th is rejected. Isolated exact-query SQLite harness: 4 passed (10/11 boundary, activation-code isolation, rolling-window release and Retry-After with SQLite naive timestamps). Source/test head 4de7fc1b5314ec643a7291a3a62a2b520aab305d. Main Validation #596 pre-runner; no project test executed. |
| FV-ATTESTATION-BODY-001 | WS1 — bound unauthenticated activation/challenge request bodies before JSON parsing | IMPLEMENTED_UNVERIFIED | ASGI middleware caps /api/v1/activate at 256 KiB and /api/v1/activate/challenge at 8 KiB, bounds streamed/Content-Length bodies before FastAPI JSON parsing, limits concurrent attestation buffers to 8 and uses bounded body deadlines. Certificate chain max 8 entries x 20,000 characters. Returns structured 413/408/503; rejection responses carry no-store/no-cache and nosniff. Source commit 6bdfc80c90bca2b7442c3fe1d64df4d81ec0ec7c; final no-store rejection response commit c0e57a9c5307b6c51d41d8ad19091e065283a0bf. New ASGI unit + API integration tests remain unexecuted in project CI; #582/#583 pre-runner. |
| FV-OWNER-AUTH-BODY-001 | WS1 — bound Owner login/MFA/session request bodies before parsing | IMPLEMENTED_UNVERIFIED | Adds an 8 KiB cap to Owner login, MFA enrollment/confirmation, credential rotation, logout and revoke-sessions endpoints before FastAPI parses JSON; 16 concurrent auth request buffers max, 10-second body timeout, 5-second inactivity window. Rejection path carries no-store/no-cache and nosniff. Adds ASGI and API tests. |
| FV-OWNER-AUTH-BUSY-001 | WS1 — return a route-specific capacity error when Owner-auth body slots are saturated | IMPLEMENTED_UNVERIFIED | Body limiter returns OWNER_AUTH_BUSY for Owner-auth paths; PDF upload returns UPLOAD_BUSY and attestation paths return ATTESTATION_BUSY. Added test_owner_auth_slot_saturation_returns_owner_auth_busy. Source/test commit f2e49a0bb28c49c2eeabc1514bdcad11971a0143. Main Validation #585 ended before runner allocation. |
| FV-RENDER-STAGING-001 | WS1 — align Render staging source and security environment | BLOCKED | Both Render staging services (foliovault-staging-api, foliovault-staging-test-api) remain on feature/chat-ai-foundation, manual deploy / auto-deploy off. Service-local variable-name inventory does not show OWNER_MFA_REQUIRED, OWNER_MFA_ENROLLMENT_SECRET, ANDROID_KEY_ATTESTATION_REQUIRED, ANDROID_KEY_ATTESTATION_PACKAGE_NAME or ANDROID_KEY_ATTESTATION_SIGNER_SHA256; linked environment groups are not included in this listing, so effective runtime configuration remains unknown. Requires reviewed canonical repo/branch and linked-env-group audit, then explicit staging change/deploy approval. No values read or changes made. |
| FV-RENDER-REPO-001 | WS1 — restore authenticated Render source access and align production service lineage | BLOCKED | Read-only Render: production service foliovault-api (srv-dc5v9ek9v7es73c57of0) still targets feature/multi-recipient-grants, not the WS1 branch. The Dec 18 build for commit ed097aba2decf012d02f3823c6337d8df5b29bd1 failed before build: logs show clone attempted from https://github.com/SH55052/foliovault-backend, then fatal: could not read Username ... terminal prompts disabled. Render service detail separately reports canonical shadman122008/foliovault-backend repo, so reconcile Git deployment credentials/config with build logs before any deployment. No settings changed. |
| FV-STAGING-MIGRATION-001 | WS1 — rehearse staging 0015 lineage bridge through 0020 | BLOCKED — rehearsal NOT RUN | Read-only Neon: foliovault-staging branch br-quiet-wave-bdrn6bir, DB foliovault, stamp 0015_capture_policy_state; current WS1 branch reuses that revision ID but has different parent (old staging history: 0014_folder_renewal; current: 0014_storage_quota_lock) and migration content. Restore/rehearsal branch br-lucky-unit-bdooi73f has the same stamp/schema. Staging and rehearsal guarded tables are all zero rows; required core tables exist. 0016 has explicit legacy schema reconciliation/data guards and 0017–0020 are forward-only. This is a candidate for isolated rehearsal, not evidence of a successful migration. No migration/DDL/write performed; explicit execution permission still required. |
| FV-PROD-MIGRATION-001 | WS1 — reconcile live production database migration lineage and preserve legacy rows | BLOCKED | Read-only Neon: production Alembic stamp 0005_device_access_expiry (old down_revision 0004_access_events) is absent from current WS1 tree; current branch has 0005_document_preparation revising 0004_renewal_approval_notifications. Production holds 9 RecipientGrant rows over 6 docs; max 2 grants/doc, with 6 grant rows on multi-grant documents. Current ORM has no RecipientGrant model and only one recipient_label per Document; DeviceBinding uniqueness is now per document. It cannot losslessly represent all active grant identities/labels without a reviewed compatibility/archive mapping. Also 6 bindings (4 active, 2 revoked), 8 activation codes (6 consumed/2 invalidated), 8 used+expired challenges, 47 request nonces, 1 owner credential and 25 sessions (all expired, 10 revoked). Current 0016 deliberately refuses non-empty legacy tables. No SQL write/migration/deploy. |
| FV-MIGRATION-GUARD-TEST-001 | WS1 — test that populated legacy identity/security tables stop migration 0016 before DDL | IMPLEMENTED_UNVERIFIED | Added parameterized SQLite regression for non-empty recipient_grants, documents, activation_codes, device_bindings, auth_challenges and used_request_nonces. Each case asserts the migration raises with the exact table/count and that no new schema is applied. Source test commit 17e7f928d93fc9bd6ef11b32f5a16dc9f85d8ac6. Main Validation #586 pre-runner (all core jobs runner_id=0, zero steps). |
| FV-MIGRATION-FK-001 | WS1 — reconcile migration foreign-key target column and ON DELETE action exactly | IMPLEMENTED_UNVERIFIED | Migration 0016 _ensure_foreign_key now only no-ops when constrained column, referred table, referred column [id], and normalized ondelete option all match; otherwise drops/recreates the FK. Added parameterized isolated regression for wrong SET NULL action and wrong referenced alt_id column, with repeat/idempotence and row-preservation/cascade behavior. Commits 7afce29619e60939fca9734704d693531297b275, b8c02bf675eb2085f15286f68f24d12d13361f85, 71bc4ce23a979af99ec9dd578206b3aa23b3ecd0. Copied helper Alembic/SQLite harness: 3 passed (Python 3.13.5 / SQLAlchemy 2.0.50). Main Validation #597–#599 pre-runner. |
| FV-SECURITY-DOCS-001 | WS1 — reconcile SECURITY.md threat model with current Owner, recipient and rate-limit source | IMPLEMENTED_UNVERIFIED | Updated stale 2h Owner TTL claim to 24h; documented current bounded Argon2id v19, conditional mandatory MFA/TOTP/recovery codes, encrypted MFA secret and pre-existing session revocation; clarified one active binding/current one-recipient label and warned old RecipientGrant databases are not migrated; clarified SlowAPI in-memory reset and managed bot integration remains unconfigured; added API no-store/request body caps. SECURITY.md commit f3bec2c2e3ded339da260bd51c2165fe09dc7a3f. |
| FV-LEGACY-GRANT-MAP-001 | WS1 — preserve per-recipient grant identity when reconciling the old production schema | BLOCKED | Legacy production has 9 active RecipientGrant rows across 6 documents; some documents have 2 simultaneous grants. Current WS1 models omit RecipientGrant and store one recipient_label on Document plus one-active-DeviceBinding-per-document. A naïve transform would collapse recipient labels, grant revocation semantics and activation-code ownership. Need explicit forward-only map/archive, stable foreign keys, chat and activation ownership rules, rollback/recovery plan and review before any migration. No row values read; only aggregate counts/schema metadata. |
| FV-OWNER-MFA-BOOTSTRAP-001 | WS1 — fail startup when mandatory Owner MFA cannot be enrolled | IMPLEMENTED_UNVERIFIED | Startup requires a usable 32+ character non-placeholder OWNER_MFA_ENROLLMENT_SECRET while required MFA is not enrolled; Owner/bootstrap placeholder values are rejected. Commits 8a31a5281deb3da028e44d143d065dccf518d632 and 13950629f31b133a66ebfe22fdbdcbb2126cbe53. Runs #553/#564 were pre-runner. |
| FV-OWNER-MFA-LEGACY-SESSION-001 | WS1 — block/revoke Owner sessions created before mandatory MFA | IMPLEMENTED_UNVERIFIED | require_owner_session denies access when mandatory MFA is active but the Owner is not enrolled; successful first MFA confirmation revokes all prior active sessions in the same transaction and emits OWNER_MFA_ENABLED_SESSIONS_REVOKED. Correct-password login blocked by setup emits OWNER_MFA_SETUP_REQUIRED. Source commits 906b6d3866357d214d051af89c0a39853b6ac2ef, 999ddd22fc083e8381cbdf86c73ccb9cd614ef8c, e42ef85aba45eb5150aa0cb98d5c663a076a82f7; CI #579–#581 pre-runner. |
| FV-ANDROID-ATTESTATION-IDENTITY-001 | WS1 — fail startup when required release app attestation identity is missing/invalid | IMPLEMENTED_UNVERIFIED | Requires an approved package name using dot-separated application-ID syntax and a 32-byte SHA-256 signer digest when attestation is required. Commits 998acc33a542bf834106da9c1a7e85984d6477e5, c911cb905af37cd393c36e07bfb90db8b8eb453a, 4df79ef45d5f0512eb32b814f340195b774da025, ca56dafd75758172d054a54d436311e58d94d274. Runs #554/#561/#562/#565 pre-runner. |

| FV-ENV-POLICY-001 | WS1 — normalize environment labels before all production security decisions | IMPLEMENTED_UNVERIFIED | Single trimmed/lowercased Settings.normalized_environment used by startup guards; ENV allowlist enforcement added in c4426f03543a3a1e3806ea4d59c60ed6b6d697f8 and test fixture finalized in e5d2c6fb9c7b7760bd64fbf97218da2927f5ac6a. Runs #557/#566–#568 pre-runner. |
| FV-KEY-MATERIAL-001 | WS1 — strict AES key encoding and production HMAC/JWT key minimum sizes | IMPLEMENTED_UNVERIFIED | Strict Base64 decode + AES-256 exact length, production activation pepper and HS256 key each require 32+ bytes. Code 686bbd9f494f753767c68933c9b34044384f5bab; fixture/placeholder handling 75bd1261c0244afa7db5b79f78f0298d0aa051df. Runs #556/#558 ended pre-runner. |
| FV-PLACEHOLDER-SECRETS-001 | WS1 — reject placeholder Owner bootstrap/MFA enrollment secrets | IMPLEMENTED_UNVERIFIED | Generic production placeholders rejected case-insensitively; Owner bootstrap and MFA enrollment also reject replace-with placeholders. Commits 75bd1261c0244afa7db5b79f78f0298d0aa051df and 13950629f31b133a66ebfe22fdbdcbb2126cbe53. Run #564 ended pre-runner. |
| FV-OWNER-BOOTSTRAP-ARGON2-001 | WS1 — validate initial Owner bootstrap Argon2id hash policy | IMPLEMENTED_UNVERIFIED | Shared owner_secret_hash_meets_policy enforces Argon2id v19 with bounded time_cost 3-4, memory_cost exactly 65536 KiB, parallelism 2, salt_len 16-32 and hash_len 32-64 for bootstrap and stored-credential verification. Implementation bfb1eb246767d362dc6a62b52d0f639697af9c20; additional parameter tests 9a3e2344da947a35eb9cf7937055ba218d8da60b. Local isolated copied-helper tests 7 passed (Python 3.13.5 / pytest 9.0.2); project Main Validation #576/#577 pre-runner. |
| FV-ARGON2-FAIL-CLOSED-001 | WS1 — reject malformed or resource-excessive Argon2 hashes before verification | IMPLEMENTED_UNVERIFIED | verify_owner_secret first checks Argon2id v19 parameter policy and input length, rejecting wrong type/version, unsupported time/parallelism, memory cost above 65536 KiB, invalid salt/hash length and malformed encodings without invoking Argon2 verification. VerificationError/InvalidHashError remain fail-closed. Commits da963b053d3d29b72fedfd853767430f94a5cb9f and bfb1eb246767d362dc6a62b52d0f639697af9c20; tests 9a3e2344da947a35eb9cf7937055ba218d8da60b. Local copied-helper tests 7 passed; project runs #576/#577 pre-runner. |
| FV-APP-ID-VALIDATION-001 | WS1 — validate Android Key Attestation package/application ID syntax | IMPLEMENTED_UNVERIFIED | Enforces dot-separated Android package syntax; accepts com.foliovault.app as a syntax fixture only. This does not approve it as production App ID. Actual Gradle applicationId is com.aistudio.foliovault.x7m4k9; Play Console ownership and release signer remain unconfirmed. Commits 4df79ef45d5f0512eb32b814f340195b774da025; ca56dafd75758172d054a54d436311e58d94d274. |
| FV-APP-IDENTITY-001 | WS1 — confirm production Android application ID and release signing identity | BLOCKED | app/build.gradle.kts currently uses applicationId com.aistudio.foliovault.x7m4k9, namespace com.example, versionCode 1/versionName 1.0; it is not confirmed as the product-owned Play package. Release config expects my-upload-key.jks plus STORE_PASSWORD/KEY_PASSWORD; no approved keystore, signer digest, Play Console identity or certificate provenance is established. Server attestation requires exact package ID and 32-byte signer SHA-256. Do not invent package or generate/rotate keys. |

| FV-ENV-ALLOWLIST-001 | WS1 — allow only known environment labels | IMPLEMENTED_UNVERIFIED | Settings validates normalized ENV against development/test/production at model construction. Implementation c4426f03543a3a1e3806ea4d59c60ed6b6d697f8; fixture finalized in e5d2c6fb9c7b7760bd64fbf97218da2927f5ac6a. Main Validation #571 failed before runner allocation. |
| FV-DEVICE-FRESHNESS-001 | WS1 — recheck device request, token and grant freshness at nonce consumption | IMPLEMENTED_UNVERIFIED | Revalidates signed timestamp window, JWT exp and server-approved grant expiry after DB policy-lock/signature work and immediately before atomic nonce consume. Source + regression test f9a83226ed1fdf2640e054518342f9d7643c8dfe. Isolated copied-helper boundary tests: 5 passed; full app/DB auth path remains unexecuted. Main Validation #569 pre-runner. |
| FV-OWNER-MFA-UTF8-001 | WS1 — safely compare Unicode Owner MFA enrollment bootstrap secrets | IMPLEMENTED_UNVERIFIED | Compares UTF-8 bytes with hmac.compare_digest; integration test uses a non-ASCII 32-character bootstrap secret. Source commit d897bcfd66b2f1cab6ba024a176d782412370379; corrected test fixture commit 784a90f1c57836ccd0611b2ce55719081e49e1ab. Main Validation #570/#571 failed before runner allocation. |
| FV-MFA-CIPHERTEXT-001 | WS1 — authenticate encrypted Owner TOTP state and fail closed on corruption | IMPLEMENTED_UNVERIFIED | Strict Base64URL, AES-GCM authentication and exact 20-byte plaintext validation; safe 503 + audit for corrupt enabled MFA; authenticated regeneration only for not-yet-enabled pending setup. Code 87b34ab182b57f5c683ca195f7167b468bd94951; unit + route regression tests 02c0df72df87eaeb0ad02e013358195faac5ad4c. Isolated copied-source unit tests: 7 passed (Python 3.13.5 / pytest 9.0.2 / cryptography 46.0.4). Route regression remains unexecuted in project CI; #572/#573 pre-runner. |
| FV-BOT-001 | WS1 — managed server-verified bot and automated-abuse protection | BLOCKED | Current controls are route-level SlowAPI IP rate limits only; SECURITY.md records in-memory counters reset on Render cold starts. Security requirements addendum Section 4 requires layered risk-based controls and managed server-verified challenge integration for Owner login and Recipient activation with Android client integration; Section 9 says client-only CAPTCHA/server nonce is insufficient. No managed provider is selected/configured or approved for data/retention/audience/cost terms. Do not invent provider keys or send data to a third party. Next: obtain explicit provider/privacy/terms approval, then implement server verification, Android flow, abuse telemetry/tests and live staging acceptance. |
| FV-CACHE-001 | WS1 — prevent caching authentication, MFA and protected API responses | IMPLEMENTED_UNVERIFIED | Middleware applies no-store/no-cache/must-revalidate/max-age=0, Pragma no-cache, Expires=0 to every /api/v1/*; request-body middleware rejection responses also apply no-store/no-cache and X-Content-Type-Options nosniff. Source/test commit d3153b3f11955699c44f26ec9538c34d488dd676; error-path extension is in c0e57a9c5307b6c51d41d8ad19091e065283a0bf. Isolated middleware checks: 2 passed; #575/#583 runner allocation failed. |
| FV-ARGON2-RESOURCE-001 | WS1 — bound stored Owner Argon2 verification cost before KDF execution | IMPLEMENTED_UNVERIFIED | Stored hashes must be Argon2id v19 with time_cost 3-4, memory_cost exactly 65536 KiB, parallelism 2, salt 16-32 bytes, hash 32-64 bytes and encoded length <=256. Oversized/unsupported hashes are rejected before PasswordHasher.verify, bounding untrusted DB-derived KDF work. Source bfb1eb246767d362dc6a62b52d0f639697af9c20; tests 9a3e2344da947a35eb9cf7937055ba218d8da60b. Isolated copied-helper tests: 7 passed. CI #576/#577 pre-runner. |




## Known latest validation checkpoint
- Canonical account/repository: shadman122008 / shadman122008/foliovault-backend.
- PR: #8, Open / Draft / Unmerged; base main remains 0a725c339863fe0894871da14d546380b64aba87.
- Working branch: work/folio-ui-source-completion-20261209; latest application/test head: 71bc4ce23a979af99ec9dd578206b3aa23b3ecd0.
- Main Validation #599 / run 50456934300 targeted exact source/test head and ended before runner allocation. Android job, backend SQLite/Docker job and PostgreSQL18 job each had runner_id=0, empty runner name and zero steps; Android security-runtime was skipped. No build, lint, test, Docker or migration step ran.
- Main Validation #598 / run 50456809668 targeted migration source/test head b8c02bf675eb2085f15286f68f24d12d13361f85; #597 / run 50456771859 targeted implementation head 7afce29619e60939fca9734704d693531297b275. Both had Android, backend SQLite/Docker and PostgreSQL18 jobs runner_id=0 / zero steps; Android security-runtime skipped.
- Runs #566–#599 are 34 consecutive terminal pre-runner failures on successive source/test changes. Do not retry unchanged hosted runners until allocation recovers or a genuinely different approved execution environment is evidenced.
- Supplementary isolated evidence only: MFA unit 7 passed; device freshness helper 5 passed; attestation adapter 17 passed; API no-store middleware 2 passed; Argon2 policy 7 passed; Android KeyDescription DER parser 6 passed with kotlinc 1.9.0 / JRE 21.0.12; activation challenge issuance SQLAlchemy/SQLite quota query 4 passed; migration 0016 FK helper/Alembic SQLite harness 3 passed. These harnesses are not the full pinned Python 3.11 backend suite, Android Gradle compile/instrumentation, PostgreSQL concurrency, Docker or migration acceptance.
- Main Validation #542 / run 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1 remains the last complete project CI pass; it does not validate any later source changes.
- Current sequence: WS1 IN_PROGRESS / NOT COMPLETE; WS2–WS9 NOT_STARTED. UI/design deferred; AI remains disabled. FV-BOT-001, FV-APP-IDENTITY-001, FV-PROD-MIGRATION-001, FV-STAGING-MIGRATION-001, FV-LEGACY-GRANT-MAP-001 and Render lineage blockers remain unresolved. No production merge/deployment, DB migration/write, secret provisioning/change, storage mutation or release signing is authorized.

## Update protocol
For each task update: record date, prior status, new status, exact commit SHA, file/test/workflow/screenshot evidence, and remaining action. Do not delete failed attempts; append corrections with evidence.


## Scope clarification (2026-12-14)

- Gate 2 is a **fresh UI/presentation-layer rebuild**, not a continuation/reskin of the rejected UI. Start the new UI from the approved source materials; do not use prior UI layouts/components/styles as a base.
- This does not reset the app or imply functional defects. Existing application functionality and valid functional work are retained. Do not open speculative functional/backend tasks; modify functional code only for new-UI integration or a concrete evidenced defect.
- Keep prior UI history recorded, but classify its presentation implementation as rejected/not reusable for the new design. Do not delete historical records or commits.


## Latest priority update (2026-12-14)

- Current phase: **CORE FUNCTIONALITY FIRST**. UI/design/appearance work is deferred until core functionality is completed and accepted.
- Old application appearance/presentation implementation is to be removed in the later UI phase, after classifying presentation-only files and checking dependencies. No old appearance/design reference is to be followed or reused.
- Do not delete original Library materials or historical Git records. They are retained as archive/evidence, not as current design authority.
- Functional task rows FV-BAN-001 and FV-FUNC-001..007 are the current workstream. Validate live state before assuming any listed item remains open; prior completed evidence must be retained and stale evidence clearly marked.


## Functional evidence checkpoint — Run #1008 (source commit 696c6841dd586975fd787d99cbae3ea48ab51491)

- Backend PostgreSQL 18 lane: 66 passed, 1 warning; migration chain reached 0014_storage_quota_lock.
- Backend SQLite lane: 65 passed, 1 skipped, 1 warning; migration chain reached 0014_storage_quota_lock.
- Android lint/Robolectric/debug APK step: passed. Emulator instrumentation: failed; see Master Work Record diagnostics. Do not treat this as a backend functional failure.
- Compared source commit 696c6841 with the current work branch: 22 later commits affect only .github/scripts/android-emulator-validation.sh, project-control files, and documentation; no backend or Android application source files changed. Therefore Run #1008 remains applicable to the current application source for the covered tests, but not to later workflow-only changes.
- This evidence verifies the listed backend test contracts only. Owner session expiry still lacks a dedicated test; Android global-ban persistence/recovery and deployed staging integration remain open.


## 2026-12-14 execution update — Owner session expiry regression

- Verified canonical branch ref and PR #8: branch head now `9e815edc41f7c961be802080e9b07607abb0f467`; PR #8 remains Open / Draft / Unmerged.
- Added backend regression `test_owner_session_has_fixed_24_hour_expiry_and_rejects_expired_token` to `backend/tests/test_api_and_crypto.py`. It asserts the login-issued expiry falls within the observed login window plus 24 hours, then moves the persisted session expiry into the past and asserts protected Owner API access and credential rotation both return `401 OWNER_SESSION_EXPIRED`.
- The change was committed as `9e815edc41f7c961be802080e9b07607abb0f467`. It is not yet test-verified; current-head Main validation Run #303 (`49329992233`) is in progress. Gate 3/UI acceptance Run #1037 was skipped as expected for the functionality-first phase.
- Run #300 (`49272835578`, head `ea09fd373b8add39f65b9ac21906694270abb3c1`) has now been confirmed successful in all three configured jobs: backend SQLite, backend PostgreSQL 18, and Android lint/Robolectric/unit/debug APK. Emulator instrumentation was skipped by workflow design.
- Next: inspect Run #303 terminal jobs/logs. Then continue Android Global Device Ban persistence/recovery validation. No UI/appearance changes, merge, deploy, production migration, or destructive storage action performed.


## 2026-12-14 continuation — session expiry and global-ban re-ban regression

- Owner session test commit: `9e815edc41f7c961be802080e9b07607abb0f467`. Run #303 (`49329992233`) backend SQLite log: **66 passed, 1 skipped, 1 warning**; PostgreSQL log: **67 passed, 1 warning**. Both include the newly added fixed-24-hour expiry/expired-token/rotation rejection test. Android job had not yet reached terminal status at the latest poll.
- Android Global Device Ban review found existing Robolectric coverage for DataStore-backed marker survival across store recreation, grant tombstoning, best-effort encrypted-label write failure, atomic recovery-save failure, malformed-marker fail-closed behavior, and identity mismatch. This is not equivalent to a real OS process-death or physical-device test.
- Added `aNewGlobalBanAfterSuccessfulRecoveryPersistsAgainAndRevokesRecoveredGrant` in `app/src/test/java/com/example/security/SecureBindingStoreRecoveryTest.kt`, commit `bfc115146ecf35b7c8a46eea0eec9e8015ed3180`. It exercises a second server-confirmed ban marker after a successful local recovery and checks the recovered grant becomes revoked again after a new store instance reads DataStore.
- Current source-head Main validation Run #307 (`49330385345`) is queued/in progress for the re-ban test. Do not mark FV-BAN-001 complete until the exact-head Android Robolectric run passes; actual OS process-death and physical-device acceptance remain outstanding.
- UI acceptance remains deferred; PR #8 remains Open / Draft / Unmerged. No merge, deployment, production migration, or destructive storage operation performed.


## 2026-12-14 — DataStore fault-path hardening and staging schema audit

- `SecureBindingStore` now takes an injectable `DataStore<Preferences>` with the existing app DataStore as its default. Marker reads include the DataStore flow read inside the fail-closed boundary; underlying read/decode errors are surfaced as `GlobalDeviceBanMarkerUnavailableException`, with cancellation preserved.
- Added Robolectric tests for DataStore read failure/write failure, marker persistence across unlink/local grant reset, invalid device identity rejection, and a repeated global-ban cycle after recovery. Exact source head `83960e4046f13c5b4ac59d157ecaf66c55f2b529` is under Run #314 (`49331588481`).
- Run #314 backend SQLite: **66 passed, 1 skipped, 1 warning**; PostgreSQL 18: **67 passed, 1 warning**. Android lint/Robolectric/debug APK job was still in progress at last check.
- Read-only Neon staging audit: project `foliovault-staging`, branch `staging` (`br-quiet-wave-bdrn6bir`) reports `alembic_version=0015_capture_policy_state`. Current Git source contains migrations through `0014_storage_quota_lock` only and no 0015 migration. The staging schema table list does not match current source model tables; several current required tables are absent. No SQL write or migration was run.
- Render workspace identity did not match the canonical GitHub account identity; no Render services were inspected pending confirmation of the intended workspace.


## Latest verified functional checkpoint — 2026-12-14

- Canonical work branch/PR #8 head: `017ece3fd7521a4129072d2ef80f6852779cd141`; PR #8 Open / Draft / Unmerged.
- Run #319 (`49332700290`) exact-head completed success in all jobs: SQLite 66 passed / 1 skipped; PostgreSQL 18 67 passed; Android 32 tests passed / 0 failure / 0 error / 0 skipped; lint 0 errors / 41 warnings; debug APK artifact uploaded.
- Run #318 failure preserved: one Android assertion incorrectly expected an unrevoked local grant after a global ban. Commit `017ece3f` corrected the test expectation to the persisted revoked tombstone; Run #319 then passed.
- FV-FUNC-007 current-head CI is VERIFIED. FV-BAN-001 remains IMPLEMENTED_UNVERIFIED because real OS process-death/physical-device acceptance is not covered by Robolectric.
- FV-STAGE-001 is BLOCKED by schema/source lineage mismatch. No staging write/migration or Render inspection performed.
- UI/appearance work remains DEFERRED. No merge, deploy, production migration, secret changes or destructive actions performed.


## 2026-12-14 — Run #323 current-head CI and route audit update

- Latest branch/PR head: `a83f03e4086459f8fcde433eb52e092fb0c39c55`; PR #8 remains Open / Draft / Unmerged.
- Source comparison from `017ece3fd7521a4129072d2ef80f6852779cd141` to the latest head shows four documentation/project-control-only commits across the three tracking files. No Android or backend application source changed after the exact tested source head.
- Run #323 (`49334962647`) on the exact latest head completed all configured jobs successfully: SQLite **66 passed / 1 skipped / 1 warning**; PostgreSQL 18 **67 passed / 1 warning**; Android JUnit **32 passed / 0 failed / 0 errors / 0 skipped**, lint **0 errors / 41 warnings**, debug APK assembled/uploaded. Temporary SQLite and PostgreSQL migration validation both reached `0014_storage_quota_lock`.
- Android JUnit XML was inspected from diagnostics artifact `16782052844`; all 13 `SecureBindingStoreRecoveryTest` cases passed. Debug APK artifact `16782383014` is ephemeral/debug-signed and is not a release APK. Push workflow skipped instrumented emulator steps; UI acceptance Run #1057 was skipped.
- Static API route audit: all 52 Android Retrofit method/path declarations map to current backend routes. 50 are direct normalized path matches; the two generic chat-lifecycle paths are constrained in `VaultRepository` to `close/reopen/block/unblock`, which map to explicit backend routes. No route-path drift found. This is not live HTTP or staging integration evidence.
- `FV-FUNC-007` remains VERIFIED with the additional latest-head Run #323 evidence. `FV-CI-001` remains IN_PROGRESS for the separately required instrumented/physical acceptance; a skipped emulator step is not a pass.
- `FV-BAN-001` remains IMPLEMENTED_UNVERIFIED pending physical-device OS process-death/Keystore persistence acceptance. `FV-FUNC-001..005` remain IMPLEMENTED_UNVERIFIED for Android-to-live-API and deployed API/storage behavior despite passing backend contract tests.
- Staging remains BLOCKED by the verified migration/schema lineage mismatch; Render service inspection remains pending confirmation of the intended workspace. UI/design/appearance remains DEFERRED. No app-source changes, merge, deployment, migration or destructive operation occurred.


## 2026-12-14 — Protected Recipient Global Device Ban propagation

- Concrete defect: a protected Recipient request with a still-valid in-memory token could receive backend DEVICE_POLICY_BANNED without Android persisting its installation-wide DataStore marker.
- VaultRepository now routes all 10 protected Recipient Retrofit call sites and the raw PDF page request through the central ban handler. It clears all in-memory Recipient tokens before trying marker persistence and preserves unrelated document-level failures.
- Added two regression tests. Run #329 exact source/test head 1d48cc5 passed all configured jobs: SQLite 66/1 skipped, PostgreSQL 67, Android 34 passed / 0 failures / 0 errors / 0 skipped, SecureBindingStoreRecoveryTest 15 passed, lint 0 errors / 41 warnings, debug APK uploaded.
- f403a7d adds fail-closed ViewModel handling when marker storage fails. Run #330 backend SQLite/PostgreSQL are green; latest Android lane was still in progress when recorded. FV-FUNC-007 therefore moved back to IN_PROGRESS pending latest-head Android terminal success; FV-BAN-001 stays IMPLEMENTED_UNVERIFIED pending actual device acceptance.
- Activation-code expiry audit: single and folder-batch issuance hardcode 24 hours; regression test overrides stale env to 168h but confirms 24-hour cap. Settings show 20 MiB upload, 100 pages, 4 GB managed storage, and 86,400-second access-token TTL.
- UI/design remains deferred. Staging schema lineage and Render workspace confirmation remain open blockers. No merge/deploy/production migration/secret change was performed.


## 2026-12-14 — Run #330 terminal current-source CI acceptance

- Exact Android/backend source head f403a7d854f2b09b7f8592a947f0f5607304dfae; Main validation Run #330 (49342232995) terminal conclusion: success; all three configured jobs passed.
- Backend SQLite 66 passed/1 skipped/1 warning; PostgreSQL 18 67 passed/1 warning; temporary migration checks reached 0014_storage_quota_lock.
- Android diagnostics artifact 16788560054 directly parsed: 34 tests passed, 0 failures, 0 errors, 0 skipped; SecureBindingStoreRecoveryTest 15 passed; lint 0 errors/41 warnings. Debug APK artifact 16788025184 (debug-signed, not release).
- The exact-source run verifies the new Recipient protected-request ban propagation and the ViewModel fail-closed marker-storage-error state handling. FV-FUNC-007 is VERIFIED at f403a7d.
- FV-BAN-001 remains IMPLEMENTED_UNVERIFIED pending Android OS process-death and hardware Keystore/physical-device acceptance. FV-CI-001 remains IN_PROGRESS for instrumented/physical acceptance; push workflow skipped instrumented tests and UI acceptance Run #1064 was skipped.
- Later docs-only head b1e5a1e changed only Master Work Record, Task Ledger and Session Handoff; no app/backend source changed.


## 2026-12-14 — Android Global Device Ban process-death test setup and current status

- Added security-only Android 16 emulator instrumentation with separate seed and verify methods. Seed writes the app's actual DataStore Global Device Ban marker, encrypted grant tombstone, and default Android Keystore signing identity. Driver force-stops target/test packages; a fresh instrumentation process then reopens DataStore/Keystore, checks marker, tombstone, signing fingerprint and signature validity, and tests successful recovery finalization.
- The instrumentation runner is method-filtered to this class only; it does not run MainActivity, screenshot routes, or UI acceptance. Emulator-only build fingerprint/model/hardware guard prevents execution against a real device.
- Commits: c94b90889daf4e6ca45c9cc6db496a8d62d95473 (test/script/workflow); 2fd79915f732f17b6ad86d02578e6a9bf360c1cc (Main workflow security job + compile instrumented test source on standard Android CI); 265941b33a48f892d942ef1f51c8ecbc08add30d (emulator-only guard, explicit security-run marker).
- Run #335 (49347423626) on 2fd7991 passed all jobs. Android diagnostics artifact 16789695176 directly parsed: 34 tests passed, 0 failures/errors/skips; SecureBindingStoreRecoveryTest 15 passed. Instrumented source compilation included. SQLite/PostgreSQL also passed; debug APK artifact 16789268080 is debug-signed.
- Run #336 (49347872147) on 265941b: backend SQLite/PostgreSQL green; Android lint/Robolectric/debug APK and security-only emulator lane in progress at last observation.
- Standalone process-death Run #2 (49347871944), job 151860644659, has completed SDK setup and remains active on the Android 16 emulator test step; no failure or artifact yet. Do not treat this as a passed gate until seed and verify reports are inspected.
- FV-BAN-001 remains IMPLEMENTED_UNVERIFIED; FV-CI-001 remains IN_PROGRESS. Physical-device TEE/StrongBox acceptance remains open even if emulator process-death succeeds.
- Neon staging remains blocked at 0015_capture_policy_state vs source 0014_storage_quota_lock; no writes/migrations. Render workspace remains unselected; only My Workspace is listed, and user confirmation is still required before service/config inspection.
- UI/design remains deferred. No merge/deploy/production operation, secret mutation or destructive storage action.


## 2026-12-14 — KVM infrastructure failure and corrected emulator retry

- Standalone process-death Run #2 (49347871944) failed during emulator startup before tests executed. The log reported missing /dev/kvm permission, x86_64 hardware acceleration required, ADB device not found, and emulator boot timeout. It is an infrastructure failure, not a DataStore/Keystore test assertion failure; no test artifact was produced.
- Commit f39138a14eef4a02de8d3bd1b565503b3de323ed adds the existing Android workflow's KVM permission setup before launching both security-only emulator jobs.
- Corrected standalone Run #3 (49350491653) and Main Run #338 (49350491463) started; both had SDK setup and KVM permission setup success, while emulator test execution remained in progress at this checkpoint. Run #338 backend lanes are green.
- FV-BAN-001 remains IMPLEMENTED_UNVERIFIED and FV-CI-001 remains IN_PROGRESS; no test pass may be inferred until the corrected emulator test reports both seed and verify methods passed. Physical-device Keystore acceptance remains open.


## 2026-12-14 — Render workspace identified; process-death failure isolated; harness correction in flight

- Live canonical repository remains `shadman122008/foliovault-backend`; working branch `work/folio-ui-source-completion-20261209`; PR #8 remains Open / Draft / Unmerged. Current branch head after the process-death harness correction is `06e3dffaf201339dfcb82b79c71fce6e1c96e8ba`. No merge or production deployment occurred.
- Run #339 (49350954975) on `dec10a76b077f6496e4d9210b405042d367eef8b` completed success. The latest Run #341 on the harness-correction head is still in progress at this checkpoint; standalone process-death Run #5 is also in progress. Earlier Run #338 and standalone Run #3 both reached instrumentation: seed passed 1/1, but fresh-process verify failed 1/1 with `Global Device Ban marker did not survive process death`. This is a real persistence-acceptance failure, not a KVM startup failure.
- Downloaded and parsed Run #338 and Run #3 diagnostics ZIPs. Both show the same failed assertion at `FolioVaultGlobalBanProcessDeathInstrumentedTest.kt:75`. The prior driver ran `:app:connectedDebugAndroidTest` twice in one emulator session; the second Gradle connected-test invocation re-entered the install lifecycle. Root cause is not yet proven, so the next harness run records the DataStore file before/after force-stop and invokes the already-installed AndroidX runner directly with `adb shell am instrument`, avoiding a second Gradle install cycle. Failed test cleanup was also moved after all assertions so failure state is retained for diagnosis. Do not mark FV-BAN-001 verified until the corrected run proves both stages pass.
- The updated harness consists of commits `96f1e19738b460e279c6d6855da3a87e091076f9` (preserve failed state) and `06e3dffaf201339dfcb82b79c71fce6e1c96e8ba` (direct instrumentation verification plus DataStore-file snapshots). Standalone Runs #4/#5 and Main Runs #340/#341 were triggered; the later run is the relevant harness candidate. UI acceptance remains skipped by policy.
- Render read-only discovery is now complete; the earlier instruction to wait for confirmation of `My Workspace` is superseded. The only Render workspace is `My Workspace`, and it contains three FolioVault-named services, confirming it is the intended FolioVault workspace. The workspace has no Render Projects; services exist outside a project. `foliovault-staging-api` and `foliovault-staging-test-api` both point to `https://github.com/SH55052/foliovault-backend` branch `feature/chat-ai-foundation`; `foliovault-api` points to the same old repository branch `feature/multi-recipient-grants`. Auto-deploy is off for all three. No service configuration or deployment was changed. These are source-lineage blockers against the canonical repository; do not deploy from the old repository.
- Neon read-only inspection confirms project `foliovault-staging` (`calm-wind-67639945`), PostgreSQL 18, ready branch `staging` (`br-quiet-wave-bdrn6bir`). Its `alembic_version` is `0015_capture_policy_state`, while the canonical branch contains migrations only through `0014_storage_quota_lock`. The staging database has a `capture_policy_states` table with columns `id`, `key_fingerprint`, `capture_count`, `temporary_banned_until`, `permanently_banned`, `last_capture_at`, `created_at`, and `updated_at`, plus primary/unique/ban indexes. No SQL writes, migration, branch reset, or production data changes were made. The missing 0015 source migration has since been reconstructed from the exact staging table schema and committed; its SQLite/PostgreSQL migration-chain checks are recorded in the later checkpoint below. No database write or migration was executed.
- The separate Neon project `foliovault` is distinct from `foliovault-staging`; its listed production branch was archived at the time of inspection. No production action was taken.
- Remaining independent blockers: corrected Android process-death test terminal result; physical-device Keystore/TEE/StrongBox acceptance; reconcile Neon 0015 with canonical source; correct Render service source lineage after migration compatibility is proven; live API/object-storage end-to-end acceptance; independent security assessment; production signing/release acceptance. UI/design remains deferred. No Render config edit, Neon migration, production deploy, merge, secret mutation, or destructive storage action.


## 2026-12-14 — 0015 migration source restored; staging storage and Render configuration verified

- Current canonical working branch head before this tracking update: `e9baecb3fe7bf5ca9e5627cf14d615504b6d7310`; PR #8 remains Open / Draft / Unmerged. No merge or deployment occurred.
- Reconstructed and committed `backend/alembic/versions/0015_capture_policy_state.py` in commit `e9baecb3fe7bf5ca9e5627cf14d615504b6d7310`, using the live staging PostgreSQL table definition: exact column types/nullability/defaults, primary key, unique fingerprint constraint and ban lookup index. Current canonical application code has no capture-policy table/model or active route reference; the migration preserves the existing schema lineage. This is a source migration only; it has not been applied to any database.
- Main validation Run #345 (`49354322108`) on commit `e9baecb3fe7bf5ca9e5627cf14d615504b6d7310`: backend SQLite tests and Alembic chain validation passed; PostgreSQL 18 tests and Alembic chain validation passed. Android lint/Robolectric/debug-APK job and security-only Android 16 process-death job were still in progress at the last observation. Standalone process-death Run #5 (`49353493745`) was also still in progress. Do not claim full CI or process-death acceptance until terminal results and artifacts are inspected.
- The process-death failure on Run #338 and standalone Run #3 remains a real assertion failure: seed 1/1 passed, fresh-process verify 1/1 failed because the Global Device Ban marker was not present. The harness was changed in commits `96f1e19738b460e279c6d6855da3a87e091076f9` and `06e3dffaf201339dfcb82b79c71fce6e1c96e8ba`: failed-state cleanup now occurs only after all assertions succeed; the driver snapshots the DataStore file around force-stop and invokes the already-installed instrumentation runner directly rather than re-running Gradle's connected-test install lifecycle. Run #345 uses this corrected script. FV-BAN-001 remains unverified pending terminal emulator evidence and separate physical-device acceptance.
- Neon staging project `foliovault-staging` (`calm-wind-67639945`) has PostgreSQL 18, ready branch `staging` (`br-quiet-wave-bdrn6bir`), and database revision `0015_capture_policy_state`. The new canonical source now contains that revision, and the SQLite/PostgreSQL migration-chain checks passed. No database migration/write was executed; live staging schema compatibility still requires controlled read-only verification and then an explicitly authorized staging migration/deploy if any delta remains.
- Neon object storage is enabled on the staging branch. A private bucket named `uploads` exists. Only bucket metadata was inspected; object keys and document contents were not listed or read. The Render service environment was not inspected for secret values, so backend-to-bucket credential/endpoint wiring remains unverified.
- Render workspace `My Workspace` is confirmed as the FolioVault workspace by its three FolioVault service names. `foliovault-staging-api` and `foliovault-staging-test-api` point to the old `SH55052/foliovault-backend` repository on `feature/chat-ai-foundation`; `foliovault-api` points to the same old repository on `feature/multi-recipient-grants`. Auto-deploy is off. Both staging services have no configured Render health-check path; the main API service has `/api/v1/health`. No service settings, environment variables, deployment, or secrets were changed/read. Render source-lineage and staging health-check configuration remain blockers; do not deploy the old repository.
- UI acceptance remains skipped/deferred by instruction. Remaining hard gates: terminal Run #345 Android and process-death results; physical-device Keystore/TEE/StrongBox acceptance; Render repository/branch correction and API health validation; staging API-to-Neon private uploads integration; end-to-end live API/storage tests; independent security assessment; release signing and final device acceptance. No production migration, merge, deployment, secret change, or destructive storage action.


## 2026-12-15 — Current status after Global Device Ban harness correction and staging audit

| Requirement | Current state | Evidence / next condition |
|---|---|---|
| FV-BAN-001 — installation-wide ban persistence | IMPLEMENTED_UNVERIFIED | Application marker/tombstone and Keystore checks exist. Run #5 seed passed, but the target package was unavailable after Gradle connected-test lifecycle; corrected harness commit `2fafc93` bypasses that lifecycle. Run #6 and its retry never obtained a runner (runner_id=0, no steps/artifacts). Require successful seed + fresh-process verify. |
| FV-CI-001 — current-head software CI | IN_PROGRESS | Main Run #346 passed SQLite, PostgreSQL 18, and Android lint/Robolectric/debug APK; security emulator lane skipped. Main Run #347 and retry failed before runner allocation, so no exact-head source validation was executed after the harness change. |
| FV-DB-MIG-001 — Neon 0015 schema lineage | SOURCE_VERIFIED / LIVE_SCHEMA_MATCH_READ_ONLY | Canonical migration 0015 restored in `e9baecb`; Run #345 SQLite and PostgreSQL migration chains passed. Live staging revision and table/index metadata match via read-only SQL. No SQL migration/write performed. |
| FV-STAGE-001 — Render source lineage | BLOCKED | Both staging services still point to old `SH55052/foliovault-backend` branch `feature/chat-ai-foundation`; live deploy SHAs are c6a5021 and e0e248e. Auto-deploy off; no health-check path. Correct service-source configuration and controlled staging-only deploy still required. |
| FV-STORAGE-001 — private Neon uploads | PARTIALLY_CONFIGURED / UNVERIFIED | Private `uploads` bucket exists. Staging API has expected AWS/Neon storage variable names; staging-test lacks endpoint/access/secret/bucket keys. Secret values and runtime connection not inspected. End-to-end object upload/read/delete/inventory tests remain open. |
| FV-DEVICE-001 — physical device key assurance | BLOCKED | Android Emulator process-death acceptance still not proven; physical handset TEE/StrongBox, key identity and signing acceptance not run. |
| FV-SEC-001 — independent security assessment | OPEN | A separate scoped assessment and retest evidence are required. |
| FV-REL-001 — signed final release | OPEN | Production application ID/signer and release signing acceptance not verified; debug APK is not a release artifact. |
| UI/design/appearance | DEFERRED | Current user priority is core functionality first. |

No PR merge, Render deployment/config mutation, Neon SQL mutation/migration, production action, secret read/change, object listing/content access, or destructive action occurred. PR #8 remains Open / Draft / Unmerged at source head `2fafc9329f55dc67716b6c2af9b9dac8b872d769`.


## 2026-12-15 follow-up — exact validation boundaries

- Process-death harness commit `2fafc9329f55dc67716b6c2af9b9dac8b872d769`: local `bash -n` passed. This is shell syntax validation only, not emulator or application acceptance.
- Standalone Run #6 attempt 2, Main Run #347, and Main Run #348 all failed before a runner was assigned (`runner_id=0`, empty steps, no logs/artifacts); do not count them as executed tests. Official GitHub Status on Dec 14 showed no general Actions incident. The exact private account/repository runner-allocation cause remains unknown.
- Render staging health logs contained no `/health` or `/api/v1/health` requests in the queried time window. The canonical health handler validates configuration construction and DB reachability only; it does not prove S3 object-store connectivity. Neon object round-trip remains unverified.
- Main validation push trigger now skips documentation-only Markdown and `docs/**` / `.project-control/**` changes, while retaining all source/workflow/script changes and manual dispatch. No test coverage was removed.
- Branch tracking head before this follow-up: `b57e9846ed07be14bf31f3bad1e5e2c76f1e746a` (docs-only). Last source/test change remains `2fafc9329f55dc67716b6c2af9b9dac8b872d769`. PR #8 remains Open / Draft / Unmerged.


## 2026-12-15 live recheck
- PR #8 current head: `2330f2d35ec9e06a4f80c07875836f6cef6abd7a`, Open / Draft / Unmerged.
- Main validation Run #349 failed before runner/steps were available; UI acceptance Run #1083 skipped. No current process-death acceptance.
- Render staging services still use the legacy SH55052 repository/branch; staging-test is missing all five Neon S3 environment-variable keys. No secret values were read or changed. Staging health-check paths remain unset.
- Neon staging branch is ready; separate production branch is archived. No SQL or production mutation.
- No merge/deploy/migration/destructive storage operation. Outstanding gates remain recorded in the Master Work Record.


## 2026-12-15 — staging storage and Render source correction
- Neon staging credential: created branch-scoped `storage:read/write` credential (expires 2027-12-14) and saved its values directly into both staging Render services.
- Both staging services now have all required Neon S3 environment-variable keys, with `STORAGE_BACKEND=neon`; variables were saved without deploying.
- Added root `render.yaml` in commit `efc085067c97f1ed79848b4545a9681410db880d`, declaring only the two staging services, canonical source branch, free Ohio Docker configuration, health-check path, and auto-deploy off.
- Render Blueprint creation was blocked: Render cannot access the private canonical GitHub repo/branch. Connect `shadman122008/foliovault-backend` under Render Git Deployment Credentials, then plan/adopt the two existing staging services. No deploy occurred.
- PR #8 remains Open / Draft / Unmerged. Run #350 had no available job steps/logs; UI acceptance Run #1087 skipped. No production or destructive action.


## 2026-12-15 — Gate 5 verification-only checkpoint
- Run #346 (`49354812575`, commit `786f9f4c142970cac73d07c78afe599e0b0d05f1`) succeeded: SQLite 66 passed/1 skipped; PostgreSQL 18 67 passed; Android Robolectric/unit 34 passed, lint 0 errors/41 warnings, instrumentation source compiled, debug APK assembled.
- Run #346 security-only process-death job was skipped. Corrected direct instrumentation driver remains unexecuted.
- Run #6 attempt 2, Main Run #349 attempt 2 and Main Run #350 all show `runner_id=0`, blank runner, zero steps and ~2-second failure. These are runner-start failures, not test results. No source/test assertion ran.
- Compared Run #346's source to the live PR branch head: only the process-death driver, Main workflow docs-only filter, project-control/master record files and `render.yaml` changed; no app/backend/test source changed. Run #346 is source-equivalent evidence, not exact-head CI.
- Gate 5 remains PARTIALLY VERIFIED / BLOCKED until GitHub runner rejection is cleared and corrected Global Device Ban seed + fresh-process verification pass.
- Do not move to another gate until this one is accepted. No paid budget change, production action, merge, migration, deploy or destructive operation.


## 2026-12-15 — live staging schema-drift correction (read-only)

- Live PR #8: Open / Draft / Unmerged; branch `work/folio-ui-source-completion-20261209`; observed head `d322c3058e1341f654377385a62beb958a2e7100`. The head commit is documentation-only. Push workflow result: UI acceptance Run #1095 was skipped by policy; combined commit status was empty. This is not a test pass or failure.
- Corrected migration-source fact: the branch contains `backend/alembic/versions/0015_capture_policy_state.py`, blob `c0c3dbb70569095f678df625707bb3e8a6bbec2a`, with `down_revision=0014_storage_quota_lock`. Therefore the previous ledger statement that source stops at 0014 / lacks 0015 is stale and superseded.
- Neon staging project `foliovault-staging` (`calm-wind-67639945`), ready PostgreSQL 18 branch `staging` (`br-quiet-wave-bdrn6bir`), application database `foliovault`. Read-only SQL confirms `alembic_version=0015_capture_policy_state`; public schema contains 19 tables.
- The live schema is materially divergent despite matching revision strings. Missing current-source tables include `global_device_bans`, `security_audit_events`, `chat_reports`, `document_preparations`, `prepared_pages`, `prepared_page_cleanups`, `source_blob_cleanups`, `storage_quota_locks`, and `vault_notifications`. Migration-added columns from 0008/0011/0012 are also absent on documents, activation_codes, device_bindings and chat_conversations. Existing `recipient_grants`, `app_notifications`, and legacy renewal/chat columns show that this is not merely two missing tables.
- Root-cause classification: Alembic revision stamp is not proof that the currently checked-in migration bodies were applied. The same revision identifiers have a legacy schema lineage / migration-content drift. A plain `alembic upgrade head` would see 0015 as current and would not replay 0008–0014; do not run it as a repair.
- Required next work: complete a full read-only column/constraint/data-shape comparison, then design a forward-only, data-preserving reconciliation (or isolated clean staging database) that preserves legacy grant, renewal, chat and notification records. Do not drop, rename, truncate, or infer mappings. Any staging migration/deployment must be separately authorized and verified; production remains untouched.
- Render discovery in this session found only workspace `My Workspace` (`tea-dc5v5uei0phs73f8njjg`). No services were inspected because current user context had not confirmed this workspace for service access. No Render configuration, secrets, deployment, or service state was changed.
- No database write/migration, storage object listing/read/delete, production action, merge, or UI/design work occurred. UI/design remains deferred.


## 2026-12-15 — staging legacy-data footprint (read-only)

- Counted rows across all 18 existing public tables in Neon staging database `foliovault`: 17 tables contain 0 rows; `owner_credentials` contains exactly 1 row. Credential contents were not read.
- Specifically, `recipient_grants`, `renewal_requests`, `app_notifications`, `chat_message_requests`, `device_bindings`, `documents`, and `chat_conversations` all contain 0 rows. No existing grant/chat/renewal/document records need mapping in this staging database at this checkpoint.
- This makes an additive, forward-only staging reconciliation technically more tractable, but does not establish production emptiness. Preserve the one Owner credential and all legacy tables; do not reset/drop the database or infer production data shape.
- Additional confirmed incompatibility: live `chat_conversations.grant_id` FK targets `recipient_grants.id`, while current source `ChatConversation.grant_id` FK targets `device_bindings.id`. A schema-only create-missing-tables patch is insufficient; constraints and legacy required columns must be reconciled deliberately.

## 2026-12-15 — exact migration-lineage root cause and Render service discovery

- Render workspace My Workspace (tea-dc5v5uei0phs73f8njjg) contains three FolioVault services. This is the intended FolioVault workspace by service identity. Read-only inspection is now complete; do not ask for workspace confirmation again.
- Staging API srv-dc6h3ou1egvs73f4112g and staging-test API srv-dc6h42p7lnhs73f56ajg are live on the same repository (GitHub canonical repo ID 1476442292, owner shadman122007) but the legacy branch feature/chat-ai-foundation, not the canonical PR branch. API deploy SHA c6a5021d22cd5c186b2b72ea46f388803b9d22f3; test API deploy SHA e0e248ebfb9ab55ae804827c64f0068996815377. Auto-deploy is off on both; health-check paths are unset. The production-named foliovault-api service was not changed.
- Both staging services list the required six Neon storage setting names (STORAGE_BACKEND, S3 endpoint/access/secret, AWS_REGION, NEON_STORAGE_BUCKET) plus database/application setting names. Only names were inspected; no values/secrets were read.
- Exact root cause verified: deployed legacy 0015_capture_policy_state.py (blob 6631cf3c84015ac25f402892e5ba30c57e21603b) revises 0014_folder_renewal, whereas canonical PR source 0015 (blob c0c3dbb70569095f678df625707bb3e8a6bbec2a) revises 0014_storage_quota_lock. Legacy 0015 uses String(64) for capture fingerprint. This is a same-revision-ID collision across incompatible Alembic histories; the DB version stamp is insufficient to prove canonical lineage.
- Live staging contains 19 public tables including Alembic version; nine current-source tables are absent, current-source 0008/0011/0012 columns are absent, and foreign keys still point chat conversation/moderation grants to legacy recipient_grants. Current source points these relationships at device_bindings.
- Fingerprint discrepancy also needs deliberate treatment: legacy source used full 64-hex SHA-256 fingerprints; current Android source takes the first 16 uppercase hex characters. Live device_bindings.key_fingerprint and capture_policy_states.key_fingerprint are varchar(64).
- Read-only row counts across the 18 application tables: 17 empty; exactly one row in owner_credentials; credential contents not read. This is staging-only and says nothing about production.
- New RCA document: docs/engineering/FOLIOVAULT_STAGING_LINEAGE_ROOT_CAUSE_2026-12-15.md. Root cause is VERIFIED; schema reconciliation remains BLOCKED / NOT APPLIED.
- Safe next action: design a new forward-only canonical migration after 0015, with preflight checks for legacy table data, data-preserving behavior, explicit fingerprint handling, and tests against both a fresh canonical chain and the legacy deployed chain. Abort on non-empty legacy relational/ban state rather than inventing mappings. Preserve the Owner credential and all legacy tables.
- Render source/health-check correction remains blocked because the connected Render tools do not expose update-service config and the canonical private-repository Blueprint attempt previously failed. Auto-deploy remains off. Do not deploy the legacy branch.
- No Neon SQL write/migration, Render config change/deploy, secret read/change, object access, production action, PR merge, or UI/design work.
## 2026-12-15 — Render Blueprint access and GitHub runner-start confirmation

- Existing Render Blueprint ID exs-dc5v8g97lnhs73dfi3og is visible in list_blueprints, but get_blueprint returns HTTP 404. update_blueprint was attempted with canonical PR branch and root render.yaml; Render explicitly reported the Blueprint could not be retrieved and no settings were updated or plan started.
- create_blueprint was then attempted using the repo URL spelling already stored on the Render services, the canonical PR branch, root render.yaml, existingResources=adopt, and autoSync=false. Render returned HTTP 400: repository, branch, or Blueprint file could not be accessed; private Git Deployment Credentials must grant the Render account access. No Blueprint was created, no plan ran, and no service/config/deployment was changed.
- This is now an external Render Git Deployment Credentials prerequisite. After access is granted, re-create or plan the canonical two-service staging Blueprint; review plan, keep auto-sync disabled, and do not approve/apply without explicit staging deployment approval.
- GitHub Actions job inspection for Runs #349 (49361335176), #350 (49365581957), and related runner-start failure #348 (49360545926) returned completed-failure jobs with logs_url=null and steps=null; an individual job steps query returned an empty array. The Android security runtime was skipped. No tests executed in those jobs. They are not evidence of a source assertion failure or pass.
- No payment/billing changes, workflow retries, source changes, Render config changes, Neon writes/migrations, deployment, production action, secret read/change, storage object access, merge, or UI/design work.

## 2026-12-15 — Canonical staging schema bridge implementation

- Added `backend/alembic/versions/0016_schema_bridge.py` after revision 0015 to reconcile the colliding legacy staging schema with the canonical application schema. This is forward-only; it preserves legacy tables/columns and the existing Owner credential. It checks relational, device, chat, renewal, and ban-state tables before any DDL and aborts when rows require an explicit identity/security mapping.
- The bridge adds the nine missing canonical tables, missing document/device/chat/renewal fields, required relationships, and canonical active-device/renewal indexes. Legacy grant columns are retained but made nullable where the current ORM no longer uses them. Existing 64-character legacy fingerprint values are not rewritten or truncated.
- Added `backend/tests/test_migration_0016_reconciliation.py`: the legacy SQLite fixture, Owner credential preservation, non-empty legacy security-state abort-before-DDL, canonical metadata no-op coverage, and forward-only downgrade guard. Local run in the partial backend fixture: **3 passed, 1 skipped** because that checkout does not contain the `app` package; the canonical metadata test is expected to run in CI.
- PR branch updated with these source and test changes. GitHub Actions returned no workflow run for the latest commit via the connected integration, so CI validation on this exact head is **not established**. Earlier runner-allocation failures remain separate evidence and do not prove this migration passes CI.
- No Neon staging or production migration was executed; no Render service was deployed; no credentials, production settings, owner credentials, or storage objects were changed. PR #8 remains open/draft/unmerged.


## 2026-12-15 — Current-head CI retry result

- Source commit `b065a34cf245fdc477777c792111b1afbc6dbf94` triggered Main Validation Run #352 (run ID `49512511410`). First attempt and retry attempt 2 both ended in failure before any job step executed. Backend SQLite, PostgreSQL 18, Android, and Global Device Ban process-death jobs had empty step arrays and `logs_url=null`; no source test ran, so there is no current-head CI pass/fail verdict for the code itself.
- GitHub's public status page reports Actions operational at the time of the check; this does not identify the repository-specific pre-runner failure cause. Do not label it a confirmed GitHub-wide outage.
- Local isolated SQLite bridge tests remain 3 passed, 1 skipped (canonical-model no-op test requires the full app package). Neon/production remains unchanged. Render private-repository Git Deployment Credentials and real process-death acceptance remain open blockers.


## 2026-12-15 — 0016 canonical-lineage safety correction

- Refined `0016_schema_bridge` so the non-empty-data abort guard runs only when legacy-lineage markers are present (legacy grant columns or chat FKs to `recipient_grants`). Canonical databases already containing documents/devices/chat data are not treated as legacy and are not rejected merely for having valid live rows.
- Extended canonical-schema regression coverage to seed and verify preservation of an existing document through the bridge. The legacy data guard still executes before any DDL on detected legacy schema.
- Runs #353 and #354 for commits `4c303b5...` and `5a0e3f6...` again failed before any steps (empty job step lists and no log URLs). No migration/test code executed in GitHub Actions. The local test evidence (3 passed / 1 skipped on partial checkout) predates this final canonical-data regression extension; updated exact-head tests remain unexecuted.
- PR #8 remains Open/Draft/Unmerged. No Neon staging or production migration, Render deployment, or production change was performed.


## 2026-12-15 — final 0016 test review and CI evidence

- A review of the canonical-lineage preservation test found its fixture asserted that a Document survived without first inserting one. Fixed the fixture to insert a valid canonical `Document` row before invoking the bridge, then verify that exact row remains after the migration. The test is committed at `8513c78e5929264387dc5af2932bf244960bd021`.
- Legacy-lineage detection now also treats the presence of `recipient_grants` by itself as a legacy marker, even if an unusual partially-edited legacy schema no longer has the other expected grant columns. Added a dedicated regression test for that condition.
- Exact-head Main Validation Run #357 (`49524137422`) on commit `8513c78e...` failed before any runner execution: backend SQLite, PostgreSQL 18 and Android jobs have `runner_id=0`, blank runner names, empty steps and no job logs. The independent Android process-death lane was skipped in this run because the commit did not contain the trigger tag. This is not a test/code failure result and does not validate the latest migration tests. Earlier Run #356 showed the same pre-runner failure pattern. No further blind retry was made.
- Read-only staging recheck: Neon `foliovault` still reports `alembic_version=0015_capture_policy_state`; `owner_credentials=1`; documents, device_bindings, chat_conversations, renewal_requests, device_policy_states and capture_policy_states remain 0. No database writes or migrations occurred.
- Read-only Render recheck: staging API and staging test API remain on `feature/chat-ai-foundation`, both auto-deploy off and healthCheckPath empty. The production-named `foliovault-api` remains unchanged on its separate `feature/multi-recipient-grants` branch. Render still lacks Git Deployment Credentials access to the canonical private repo; no service setting or deployment changed.
- PR #8 remains Open / Draft / Unmerged. No production merge, deployment, signing-key change, storage-object operation, or UI redesign occurred. UI work remains deferred per project priority.


## 2026-12-15 — auth challenge legacy insert compatibility and schema diff audit

- Read-only comparison of the live Neon staging columns against both current SQLAlchemy ORM modules covered 22 ORM tables and 19 existing public base tables. It identified 9 missing canonical tables and 21 missing canonical model columns; the bridge creates/adds those. It also identified the legacy-only required columns that can block ORM inserts. The migration now makes the obsolete grant/message fields nullable, including the additional `auth_challenges.grant_id` discovered during this pass, and relaxes legacy `device_bindings.access_expires_at` to match the current optional model field.
- Added `auth_challenges.grant_id` to both legacy-lineage detection and the pre-DDL legacy data guard. The SQLite legacy fixture now gives the old column a NOT NULL FK constraint, verifies it becomes nullable, and inserts a new challenge with `grant_id=NULL` to match the current ORM.
- Static comparison now reports no unresolved model-column or extra-required-column mismatch. SQLite helper smoke tests passed for (1) altering the legacy auth challenge grant column to nullable while retaining its FK, and inserting NULL, and (2) retargeting the chat conversation grant FK from recipient_grants to device_bindings. These are targeted helper tests, not a full execution of Alembic 0016.
- Latest Main Validation Run #362 (`49525346887`) on commit `07b42b7760b64d927746b0928af2b62b3be32927` failed before any runner step: SQLite/backend, PostgreSQL 18/backend-postgres and Android jobs had `runner_id=0`, empty steps and no logs; Android security runtime was skipped because this commit did not carry its trigger marker. No CI tests executed. The final migration suite still lacks exact-head CI evidence.
- Neon and Render remain unchanged; no staging/production migration or deployment. PR #8 stays Open/Draft/Unmerged.


## 2026-12-15 — Run #362 retry and schema-bridge continuation

- Revalidated PR #8: Open / Draft / Unmerged; branch `work/folio-ui-source-completion-20261209`; observed head before this documentation update `259c5c5ca6fbe4cc2a5d35c5db0dfe6b63efce4f`. The head commit itself is documentation-only; the latest migration regression-test source change is `07b42b7760b64d927746b0928af2b62b3be32927`.
- Requested one bounded retry of failed jobs in Main Validation Run #362. GitHub accepted the retry, but the latest attempt again ended before runner allocation: backend SQLite job `152485869874`, Android job `152485870186`, and PostgreSQL 18 job `152485870410` all completed as failure with empty step records and no log URLs. Android security runtime remained skipped. **No source test or migration test executed.**
- Reviewed the complete 0016 renewal compatibility path against canonical revision 0004 and current ORM: canonical `renewal_requests.document_id` and `decision_deadline` already exist as NOT NULL fields; the bridge adds them only when absent on the legacy schema, whose data guard rejects non-empty renewal tables before DDL. This review did not justify a speculative source change. The legacy `auth_challenges.grant_id` NULL-insert regression is present, but the full Alembic suite and PostgreSQL semantics remain unverified.
- Migration source blob: `6c7b2b870f69e7f9bee7a105158265a722cd73f7`; regression test blob: `229fb59d2e42395d83c4adaad50a5763a9a68cec`. The targeted helper checks described above are not full migration execution.
- No further unchanged workflow retry is planned. The repository/account-specific runner-allocation cause remains unresolved; absence of steps/logs is not evidence of a source-code pass or failure.
- 0016 remains committed but **not applied**. Neon staging and production databases were not written. Render configuration/deployment, PR merge, production changes, secrets, storage objects, and UI/appearance work remain untouched/deferred.
- Active gates remain: exact-head SQLite/PostgreSQL migration execution; Global Device Ban fresh-process emulator acceptance; Render private Git access and canonical staging service lineage; staging API/object-storage E2E plus separately authorized staging migration; independent security assessment; release signing and physical-device acceptance.


## 2026-12-15 — migration 0016 foreign-key regression fixture hardening

- Updated `backend/tests/test_migration_0016_reconciliation.py` in commit `91f80b4346c5dcd8248854d7a740b202996a8388`.
- The prior auth-challenge insert used a nonexistent `device_id`; SQLite's default foreign-key-off mode allowed it, so it did not prove the referenced DeviceBinding existed.
- The fixture now enables SQLite foreign-key enforcement after the migration, inserts a valid Document, ActivationCode and DeviceBinding chain, then inserts AuthChallenge with `grant_id=NULL`. It asserts the inserted challenge and preserves the Owner credential.
- This is a regression-test quality correction, not a product-source change and not a test pass. The new test has not yet been executed. The commit lookup returned only the UI-acceptance workflow (deferred by current priority); no Main/backend run was present in that lookup.
- PR #8 remains Open / Draft / Unmerged. Neon staging remains at `0015_capture_policy_state`; migration 0016 is unapplied. No Render deploy, staging/production database write, merge or production operation occurred.


## 2026-12-15 — core chat concurrency and PostgreSQL migration coverage

- Fixed a real first-chat concurrency failure in `backend/app/chat_routes.py` (commit `b71824e0c4f4683593db6c73e066c556b2675502`). `SELECT FOR UPDATE` cannot lock a conversation row that does not yet exist; simultaneous first requests could race on the unique `chat_conversations.grant_id` constraint and surface an unhandled integrity error. The losing insert now rolls back only that request transaction, loads the winner's conversation row under lock, and continues through the existing pending-request conflict check. Unexpected integrity errors still propagate.
- Added PostgreSQL-only regression coverage in `backend/tests/test_api_and_crypto.py` (test source commit `950986314d0e8024f18d6c327754c4a775ddb500`): two concurrent first-chat requests must yield one 201 and one 409 `CHAT_REQUEST_PENDING`, with exactly one conversation and one pending request. Imported the chat ORM models explicitly.
- Strengthened the 0016 fixture at `91f80b4346c5dcd8248854d7a740b202996a8388`: SQLite FK enforcement is enabled and the auth-challenge insert now uses a real Document → ActivationCode → DeviceBinding parent chain.
- Added a PostgreSQL-only migration integration test in `backend/tests/test_migration_0016_reconciliation.py` (commit `5ce12d85a007ada42d7b31ce3fed891211c73ffb`). It creates a uniquely named isolated schema in the CI PostgreSQL database, builds the legacy schema shape, applies the real 0016 revision, checks the reconciled FKs/nullable legacy grant and Owner credential preservation, then inserts through the migrated FK chain. The schema is dropped in a `finally` cleanup path. No live Neon or production database is used.
- Validation boundary: these new tests have not yet executed. Main Run #366 on commit `950986314d0e8024f18d6c327754c4a775ddb500` failed before runner allocation (all required jobs had no steps/logs); it is infrastructure failure, not a code-test failure. No workflow run was returned yet for the later migration-test commit `5ce12d85a007ada42d7b31ce3fed891211c73ffb` at the time of this record.
- PR #8 remains Open / Draft / Unmerged. Migration 0016 remains unapplied. No Render deployment/config mutation, staging or production database write, merge, secret change, production operation or UI work occurred.


- Follow-up test commit `0442ad60785b05895fa3d39cd27e7725e49e9a60` adds an explicit 64-character `device_bindings.key_fingerprint` width assertion to both SQLite and PostgreSQL legacy bridge tests. This records that the bridge must not narrow the legacy fingerprint column. Still unexecuted pending Actions runner availability.


- Follow-up core security race fix: commit `de0d384e9081bbb8001c4a3bdde4cf763f1aaa20` adds `SELECT FOR UPDATE` / populate-existing on ChatModerationState before incrementing prohibited-language violation counts. This serializes Recipient violation writes with the Owner's device chat-policy reset UPDATE and prevents a stale in-flight counter from re-banning after reset. Commit `30623c71959a2a106e7252fc518ededca5df1ce0` adds a PostgreSQL-dialect `FOR UPDATE` SQL assertion to the moderation regression test.
- Main Run #370 on that commit failed before runner allocation; no steps/logs, no tests executed. Do not mark validation passed.
- The dated Master Work Record addendum now contains this finding and evidence: `docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_ADDENDUM_2026-12-15_CHAT_MIGRATION.md`.

- Migration 0016 exact-source SQLite execution: copied blobs were hash-verified against GitHub (`6c7b2b8...` migration; `a62fcae...` test file). Checked-in regression module ran against the SQLite cases: **4 passed, 2 deselected**. PostgreSQL isolated-schema and canonical-model tests were deselected (local PostgreSQL/app package unavailable). This does not count as PostgreSQL CI.
- GitHub Main Runs #367/#370 remain pre-runner failures (runner_id 0, no steps/logs). One check annotation exists, but the connected fetch API blocks the annotations endpoint; cause not established. Do not assume billing/quota. 0016 remains unapplied to Neon.

- Disposable Neon PostgreSQL 18 validation: applied a PostgreSQL DDL-equivalent of 0016 to temporary branch `br-wild-tooth-bdp75zm4`, verified 0016 revision, all nine new tables, legacy nullable columns, chat/renewal FK targets, retained 64-char fingerprint, quota-lock seed, one Owner credential, and seven real Document→ActivationCode→DeviceBinding→AuthChallenge/chat/renewal insertion paths. Temporary branch was discarded (`apply_changes=false`). Parent staging remains at 0015 and is unchanged. This is PostgreSQL DDL-equivalent validation, not Alembic Python / GitHub CI.
- Exact-source local SQLite migration cases: 4 passed / 2 deselected. PostgreSQL Alembic CI remains blocked by runner_id=0 with no steps/logs; root-cause annotation unavailable through connected API.
- Detailed evidence: `docs/engineering/FOLIOVAULT_MASTER_WORK_RECORD_ADDENDUM_2026-12-15_CHAT_MIGRATION.md`.

- Minimal same-repo hosted-runner control: `.github/workflows/runner-allocation-probe.yml`, Run `49534695457`, job `152507827629`. The workflow uses ubuntu-latest, empty permissions and one echo step only; it failed in ~2 seconds with runner_id=0, blank runner, empty steps, no logs. This rules out FolioVault build commands, checkout and third-party actions as the immediate trigger. Annotation count is one but its body is not exposed by the connected GitHub API. Exact account/repo/platform rejection remains undetermined; do not infer billing/quota.


## 2026-12-16 — functional continuation: chat moderation first-row race

- `FV-FUNC-003` / chat moderation: concrete concurrent first-row creation race fixed in `backend/app/chat_routes.py` (commit `e84e0d05ac501d3deb68b9c1578bb64f658d04a2`). Missing rows cannot be protected by `FOR UPDATE`; insertion now uses a savepoint and recovers the unique-conflict winner under row lock.
- Regression added in `backend/tests/test_chat_moderation.py` (commit `f0439fc988f56f1bfc77b5af10d7d46e7d4ae8d3`), asserting recovered state and exact violation count/response.
- Status: IMPLEMENTED_UNVERIFIED. The new regression has not run; no test pass is claimed. Continue with the next concrete functional defect only after this source change is recorded; do not label chat moderation fully verified.


## 2026-12-16 — current-head backend verification

- `FV-FUNC-003` chat moderation first-row race fix and focused regression are present in commits `e84e0d05ac501d3deb68b9c1578bb64f658d04a2` and `f0439fc988f56f1bfc77b5af10d7d46e7d4ae8d3`.
- PostgreSQL migration fixture correction in `a800066f5091107c7c87110bd6c73b74d5b9d0e5`: boolean defaults are converted by column name, not broad numeric-default replacement; explicit default-value insert/read assertion added.
- Main Run #375 exact head `a800066f5091107c7c87110bd6c73b74d5b9d0e5`: SQLite 72 passed / 3 skipped; SQLite Alembic chain through 0016 passed. PostgreSQL 18 75 passed; PostgreSQL Alembic chain through 0016 passed. Backend validation jobs successful.
- Android lint/Robolectric/debug APK job remained in progress at this update. Do not mark Android gate complete until the job is terminal and artifacts/results are inspected.
- No live Neon migration, Render deploy, production change, merge, or UI work.


## 2026-12-16 — Main Run #375 verified software build

- `FV-FUNC-007` / exact-source backend and Android validation: Main Run #375 (`49714473203`) succeeded on `a800066f5091107c7c87110bd6c73b74d5b9d0e5`.
- SQLite backend **72 passed / 3 skipped**; SQLite Alembic upgrade to `0016_schema_bridge` passed.
- PostgreSQL 18 backend **75 passed**; PostgreSQL API/security/concurrency suite and Alembic upgrade to `0016_schema_bridge` passed.
- Android lint/build/unit: Gradle BUILD SUCCESSFUL; **34 tests passed, 0 failures/errors/skips**; lint **0 errors / 41 warnings**; instrumentation Kotlin source compiled; debug APK assembled and artifact uploaded.
- Debug artifact ID `16961755365`; APK size 58,039,080 bytes; SHA-256 `337de37f1f6e2ed7e040a93343202ed52b43190de7d89ecc597d71aadb17a902`. Ephemeral CI debug signer only; do not label a release binary.
- Separate Global Device Ban process-death acceptance was skipped in Run #375 and must be closed through dedicated Run #7 (triggered by test-harness commit `7892983cd9b4df6a1ffd3e7a38ba788773b209b1`).
- No live staging migration/deploy or production mutation. UI redesign remains deferred.


## 2026-12-16 — new functional/security regression work

- **FV-BAN-001 — Global Device Ban process-death persistence: VERIFIED for emulator force-stop/fresh-process acceptance.** Run #12 (`49722162745`) on SHA `740b3d370d5d89181d0e41f703828aa90f2dc716`, Android API 36: seed instrumentation `OK (1 test)`; target and instrumentation packages remained installed after force-stop; fresh instrumentation process `OK (1 test)`; job completed successfully. Artifact `16965455663`. This is app DataStore/Keystore state persistence across force-stop and process recreation, not hardware attestation or anti-reinstall proof.
- **FV-FUNC-003 — chat moderation concurrency:** first-row unique-insert race fixed in `backend/app/chat_routes.py` (`e84e0d05...`) with regression in `backend/tests/test_chat_moderation.py` (`f0439fc9...`). Covered by Run #375 backend suite: SQLite 72 passed / 3 skipped; PostgreSQL 18 75 passed.
- **FV-FUNC-004 — PDF preparation reliability:** added bounded stale-job recovery, durable failure at four attempts, fencing-token reset, and savepoint recovery for simultaneous first job creation. Source commits `40f6a8a0...`, `7cd5eb69...`, `57fdb36d...`, `c9e3a48c...`; regression source `2c740842...` / `ea78d4c3...`. Current-head execution pending.
- **FV-FUNC-005 — ban/recovery identity:** found and closed a folder activation-code path that failed to carry the document's prior global-ban recovery fingerprint. Shared helper and route fixes: `453e083d...`, `b54d813c...`, `d75a177c...`, `0886826f...`. Regression tests `5b4828a4...`, `da22e238...` cover code binding, active-ban denial and mixed original-key identities. Current-head execution pending.
- PDF worker test header delimiter corrected in `ff3aa4a9...`.
- **Current Main Run #449:** run `49724289711`, exact head `0886826f35f3da5d44461d6883be34522577eee6`, queued at ledger update. SQLite, PostgreSQL 18 and Android jobs have not yet produced results. Do not carry forward Run #375 as current-head evidence.
- Staging integration remains separate: migration 0016/0017 are source/tested in CI but not applied to Neon staging; Render service source lineage and private-repository Git credentials remain to be resolved. No production or staging mutation occurred.
- UI redesign remains deferred. PR #8 remains open/draft/unmerged.


---

## 2026-12-16 — current-head functional completion and validation ledger

**Validated source head:** 14d2636b2b86de9eca3b28505799c2f81a4e3d85

### Delivered in source
- FV-FUNC-ACCESS-001 — restored separate Owner security audit and PDF access history. Added AccessEvent model, Owner read/clear APIs, activation/open/recovery event capture, access-history pagination, Owner Activity feed and independent clear confirmation. Clear preserves live grants/documents/sessions and records an ACCESS_HISTORY_CLEARED security event.
- FV-FUNC-ACCESS-002 — Owner sign-out, revoke-all-sessions and server-origin changes clear security and access history from in-memory state.
- FV-MIG-0018 — forward-only 0018_access_history preserves existing legacy access_events rows and supports fresh schemas; tests added.
- FV-FUNC-ACCESS-003 — PDF access history Load More flow and first/second-page backend regression added.
- FV-FUNC-PDF-REFRESH-001 — page-fetch token renewal failure now returns the actual refresh failure rather than a stale expired-token response.
- FV-FUNC-CHAT-001 — moderation state first-insert race uses savepoint and reloads the concurrent winner under row lock.
- FV-FUNC-PREP-001 — stale preparation worker fencing, retry cap, unique initialization race and orphan cleanup hardening remain present.
- FV-BAN-001 — original signing-key identity and Global Device Ban recovery state are preserved; chat-only and per-document restrictions remain independent scopes.

### Current-head test evidence
Main Validation run 49736066569, SHA 14d2636b2b86de9eca3b28505799c2f81a4e3d85:
- SQLite backend: **136 passed, 7 skipped, 2 warnings**.
- PostgreSQL 18 backend: **143 passed, 2 warnings**.
- Fresh SQLite and PostgreSQL 18 Alembic upgrade to 0018_access_history: successful.
- Production Docker image startup, Alembic startup and API health smoke: successful.
- Android lint/Robolectric/debug APK job: **in progress at this ledger update**. Do not claim pass until terminal.
- Dedicated Global Device Ban Android 16 process-death run 49736066503: **in progress at this ledger update**. Do not claim current-head pass until terminal.
- Android UI acceptance was skipped by design because visual redesign/acceptance is deferred.

### Live environment state (read-only)
- Neon staging branch remains at 0015_capture_policy_state; no 0016–0018 staging migration or data write has occurred.
- Render services still reference legacy repositories/branches and require private-repo deployment credentials to point to the canonical current repository.
- No Render or Neon changes were made.

### Release blockers
- No final release-signed APK. CI builds debug-only with ephemeral CI signing.
- Release signing-key custody/authorization has not been supplied.
- Physical-device Owner/Recipient acceptance, final UI visual acceptance, independent security review, hardware device-attestation validation and deployed storage/performance acceptance remain outstanding.
- PR #8 stays Open/Draft/Unmerged; no merge or production deployment is authorized.


## 2026-12-16 — terminal validation result (supersedes in-progress checkpoint above)

- Latest code-validation SHA: `14d2636b2b86de9eca3b28505799c2f81a4e3d85`; PR #8 later advanced to `82374c78f5066629a0cf26130af521ca279b4da8` by a single documentation-only commit. Compare confirmed no app/backend/test/migration/workflow source delta, so Run #465 is source-equivalent to current PR application/backend code.
- Main Run #465 (`49736066569`) terminal success: SQLite **136 passed / 7 skipped**; PostgreSQL 18 **143 passed**; fresh SQLite + PostgreSQL Alembic chain through `0018_access_history`; production Docker startup, Alembic startup and API health smoke passed.
- Android lint/Robolectric/unit/debug job terminal success; `BUILD SUCCESSFUL`; debug APK uploaded (artifact `16971051863`), diagnostics `16970732494`. This is an ephemeral-CI-signed **debug** artifact, not a release APK.
- Android 16 Global Device Ban process-death Run #18 (`49736066503`) terminal success: seed `OK (1 test)`, force-stop/package-presence checks completed, fresh-process verification `OK (1 test)`; diagnostics artifact `16971207228`.
- UI acceptance remains skipped/deferred by scope; do not count it as passed.
- Read-only Neon check reconfirmed `0015_capture_policy_state`; migrations 0016–0018 are not applied. No Neon write/deploy.
- Continue with Render canonical source configuration/private Git credentials, staging schema reconciliation and API/storage E2E, physical device/hardware attestation, independent security assessment, release signing, and later UI acceptance.
- No merge, deployment, staging/production mutation, secret change, destructive storage action or release signing was performed.


---

## 2026-12-16 — ordered core execution and exact-source Workstream 1 evidence

**Execution order is now authoritative:** complete Workstream 1, then 2, 3, 4, 5, 6, 7, 8 and 9. No later workstream may be opened until the current one is implemented, tested and accepted. UI/design remains deferred until after all nine; AI Tutor and AI PDF Assistant remain separate future workstreams.

### Task status changes / evidence

| ID | Workstream | Current status | Acceptance evidence / next action |
|---|---|---|---|
| FV-AUTH-MFA-001 | WS1 - Owner TOTP MFA, enrollment, replay protection and recovery | IMPLEMENTED_UNVERIFIED | Source implementation on `4fd9bf8` and Android client flow on `17e1270`; Run #468 exact code head `2d603d1` passed SQLite 141/7 skipped, PostgreSQL 148, Android 34 tests, lint 0 errors/41 warnings and Debug APK build. Android MFA flow has not yet been exercised against staging. Provision bootstrap secret only in approved server secret store. |
| FV-FUNC-001 | WS1 - Activation-code lifecycle and expiry | IMPLEMENTED_UNVERIFIED | Existing backend tests cover one-time 24-hour activation expiry and owner-approved renewal. Android-to-live/staging API acceptance remains open. |
| FV-FUNC-002 | WS1 - Owner session lifecycle | IMPLEMENTED_UNVERIFIED | Owner server session remains fixed at 24 hours; expiry/rejection regression coverage exists. Live-service/client acceptance remains open. |
| FV-KEYATT-001 | WS1 - Server-verified Android Key Attestation | BLOCKED | No attestation challenge, chain transport or server-side verifier is implemented. Requires final production App ID + release signer digest and trusted server verifier integration; do not accept client security-level claim as proof. |

### Latest verification checkpoint

- Run #468 `49756258759`, exact code head `2d603d1a8d6c0bff135147dc6cbb89a2f1487b93`, terminal success.
- Backend SQLite: 141 passed, 7 skipped, 2 warnings; migration chain through `0019_owner_mfa`.
- Backend PostgreSQL 18: 148 passed, 2 warnings; migration chain through `0019_owner_mfa`.
- Production Docker build/boot smoke passed.
- Android lint/Robolectric/debug build passed; 34 unit/Robolectric tests, 0 failures/errors/skips; lint 0 errors, 41 warnings.
- Android security-runtime lane in Run #468 was skipped. Debug artifact ID `16979636246` is ephemeral-CI-signed and is not a release APK.
- Global Device Ban process-death Run #19 `49756001731`: Android 16 emulator seed `OK (1 test)` and fresh-process verification `OK (1 test)`. Physical device, anti-reinstall and hardware attestation remain unverified.
- Current Workstream 1 overall state: IN_PROGRESS. Workstreams 2-9 remain NOT STARTED in this sequential execution pass.

Do not upgrade an item to ACCEPTED from source/CI alone where live staging, user-device or security evidence is still required.


---

## 2026-12-16 — WS1 attestation implementation and infrastructure discovery

| ID | Status | Evidence / remaining gate |
|---|---|---|
| FV-KEYATT-001 | IMPLEMENTED_UNVERIFIED | Backend challenge, verifier, migration 0020 and Android Keystore challenge/certificate-chain client path added across commits 2c9382c, b07f397, 47114a1, 2281b50 and 4816295. Run #474 on exact head 4816295 was still in progress. Final production package/signer digest, durable pending-attestation recovery and physical-device acceptance remain open. |
| FV-STAGING-LINEAGE-001 | BLOCKED | Render staging services still point to legacy SH55052/foliovault-backend branches with manual deploy disabled. Neon staging remains at migration 0015_capture_policy_state while source is at 0020_android_key_attestation. No deployment or migration was authorized or performed. |

Additional WS1 constraints: never replace an existing Android Keystore signing-key alias when local bindings are absent; it may be the only remaining proof of a previously banned installation. Pending attestation must survive interrupted activation safely. Production release identity must come from the actual approved release package and app-signing certificate, not development or CI debug values.

The strict order WS1 -> WS2 -> WS3 -> WS4 -> WS5 -> WS6 -> WS7 -> WS8 -> WS9 remains in force. UI/design stays suspended.


---

## 2026-12-16 — WS1 attestation protocol and current validation

| ID | Workstream | Current status | Acceptance evidence / next action |
|---|---|---|---|
| FV-KEYATT-001 | WS1 — Android Keystore attestation and server verification | IMPLEMENTED_UNVERIFIED | Server-issued one-use challenge, Android EC P-256 Keystore key with embedded challenge, certificate-chain submission, pinned Google verifier/JRE bridge, strict app/signer/verified-boot/security-level checks, atomic challenge consumption and encrypted pending proof recovery are in source. Existing registered identities require fresh same-key proof and retain their original trust classification. Current exact-head Main Run 49831857491 on 25f5dd9 has PostgreSQL success; SQLite/Docker and Android jobs were still running. Dedicated process-death Run 49831437545 was still running on the same Android client source. Next: inspect terminal CI and process-death evidence, then physical-device TEE/StrongBox validation using the approved release identity. |
| FV-KEYATT-002 | WS1 — final production package/signer identity | BLOCKED | No approved final release App ID or app-signing SHA-256 digest is available. Do not use development ID or ephemeral CI debug signer. |
| FV-STAGE-001 | WS1 — deployed staging/client acceptance | BLOCKED | Render services point to legacy SH55052 repositories/branches with auto-deploy disabled; Neon staging remains at 0015_capture_policy_state while source is at 0020_android_key_attestation. No deployment or migration was performed. Requires reviewed canonical repo/service/database lineage and explicit staging-mutation authorization. |
| FV-SEC-001 | WS1 — independent security assessment | NOT_STARTED | Scope an independent authorized assessment and record findings, remediation and retest evidence. |

### Failed-attempt preservation and correction
- Main Run 49819483674 / process-death Run 49819483595 on 5b69d75 failed because the Android pending-attestation branch had an unmatched scope boundary; commit ea279738 restores the intended scope.
- Main backend tests then exposed a public-key type mismatch in activation challenge recovery; commit 25f5dd9 now compares canonical SPKI bytes. The new exact-head run is pending/partially complete; do not mark these tasks VERIFIED until its terminal logs are inspected.

WS1 remains IN_PROGRESS. WS2–WS9 remain NOT_STARTED. UI/design remains deferred.


## 2026-12-16 — WS1 recovery fix and terminal Main Run #517

- Current feature head: `11a7dc17c2d2323450cd17ff18d20b87b2628b99`; PR #8 Open/Draft/Unmerged.
- `VaultRepository.kt` pending-attestation recovery compile defect at line 515 fixed. Recovery now returns the exact original recovered `DeviceKeyMetadata`; missing/recoverable key state fails closed without rotation.
- Main Validation Run `49837836896` terminal SUCCESS on exact head:
  - SQLite backend **152 passed / 7 skipped / 2 warnings**.
  - PostgreSQL 18 **159 passed / 2 warnings**.
  - Fresh Alembic migrations on SQLite and PostgreSQL 18 through `0020_android_key_attestation`.
  - Production Docker build, JVM verifier build, startup/Alembic and API health HTTP 200 all passed.
  - Android debug build, lint, unit/Robolectric and instrumented-source Kotlin compilation passed; uploaded JUnit XML totals **37 passed / 0 failed / 0 errors / 0 skipped**.
  - Lint **0 errors / 44 warnings**.
  - Debug-only APK artifact `17019342074`; ZIP SHA-256 `ccd6dccb122f3c441fc57d35fdbc6066a16afb5fd28b2d5b1655f41174e202d8`; ephemeral CI signing only.
- Dedicated Android 16 process-death Run `49837837334` terminal SUCCESS on the same head: seed `OK (1 test)`, force-stop/package-presence checks, fresh process `OK (1 test)`; restored ban marker, grant tombstone, encrypted pending attestation and original Keystore-key signature. Artifact `17019901724`. The fixture uses synthetic certificate-chain bytes; it proves local persistence, not Google verifier acceptance or physical TEE/StrongBox.
- The separate Android security-runtime job in Main Run #517 was SKIPPED by its explicit condition; do not count as real verifier runtime acceptance.
- Remaining WS1: real positive/negative verifier certificate fixtures; approved release App ID and signing SHA-256; physical supported-device attestation; Render/Neon lineage and authorized current-source staging E2E; Owner MFA/activation/24-hour session/renewal/key-loss/revocation client acceptance; independent security assessment/retest; release signing. Neon still at 0015 while source is 0020; Render still legacy SH55052 repo/branches. No deployment/migration/data write occurred.
- Recovery follow-up: first-time certificate attestation lifetime is bounded by activation-code expiry. If an interrupted pending attestation expires, the client preserves the original alias and fails closed, but the safe Owner-authorized recovery path needs a targeted test and documented resolution; never rotate silently.
- WS1 remains IN_PROGRESS; WS2–WS9 remain NOT_STARTED; UI/design stays suspended. No merge/deploy/secret/storage/release-key mutation.


## 2026-12-16 — terminal exact-head Run #518 and WS1 acceptance reconciliation

- Feature branch head: `6fd3924f28bf29b6265d785ee3a30a0e8bee6083`; PR #8 Open / Draft / Unmerged; `main` unchanged.
- Main Validation Run #518 `49849920620` terminal SUCCESS on exact head:
  - SQLite **152 passed / 7 skipped / 2 warnings**.
  - PostgreSQL 18 **159 passed / 2 warnings**.
  - Both fresh migration chains through `0020_android_key_attestation`.
  - Docker production image + pinned verifier/JVM build; JVM `:test` integration task executed; startup migration + API health HTTP 200.
  - Real Google-published certificate fixtures used for positive TEE path and negative challenge, package/signer, and verified-boot cases. Test uses injected empty revocation set/fixed fixture time; live revocation retrieval and release identity are not verified by this fixture lane.
  - Android Gradle **BUILD SUCCESSFUL**; Android JUnit XML **37 passed / 0 failed / 0 errors / 0 skipped**; lint **0 errors / 44 warnings**; debug APK artifact `17026950001`; diagnostics artifact `17023569559`.
  - Main Run #518 `android-security-runtime` lane was SKIPPED by workflow condition.
- The dedicated Android 16 process-death Run #517 `49837837334` had already passed seed and fresh-process instrumentation (one test each), force-stop/package-presence checks, ban marker/grant tombstone/pending-attestation/original-key restoration and a signature check. Its cert-chain bytes were synthetic; do not claim physical TEE/StrongBox or Google verification from this test.
- The #518 source commit changes backend verifier test seam, verifier tests and Docker build command only; Android client source tested for process-death is unchanged since #517.
- Replace stale status from the prior checkpoint: exact-head software CI and Google fixture JVM integration are now terminal green. Do not repeat #517/#518 unchanged.
- WS1 stays IN_PROGRESS. WS2–WS9 remain NOT_STARTED; UI/design deferred.
- Remaining WS1 acceptance: approved production App ID + signing SHA-256; actual supported-handset TEE/StrongBox certificate acceptance and live revocation path; pending first-attestation expiry/new Owner-issued activation recovery review; correct Render/Neon lineage and authorized current-source staging E2E; Owner MFA enrollment secret in authorized server secret store plus Owner/Recipient MFA/session/activation/renewal/key-loss/revocation E2E; independent security assessment/retest; release key custody/signing.
- Render still points to legacy SH55052 repositories/branches (auto-deploy off); Neon remains at migration 0015 while source is 0020. No deployment, service configuration change, migration, SQL/data write, secret change, storage mutation, production action or merge was performed.
- No production identity, signer digest, MFA bootstrap secret or security acceptance was invented. Never silently replace a registered/restricted Android Keystore identity.
- Next: continue only the remaining WS1 acceptance gates, beginning with the targeted pending-attestation expiry/new-activation recovery gap and its regression tests; do not start WS2.


---

## 17 December 2026 — live repository and staging-lineage reconciliation

- Live PR #8 is **OPEN / DRAFT / UNMERGED**, base `main`, current head `a10c5c96464d2fb52a722cbbe49eae238839dbb4`. The head commit is documentation-only (`docs(project): record terminal Run 518 and WS1 gates`) and changes `.project-control/SESSION_HANDOFF.md`; it does not change the validated application/backend source from `6fd3924f28bf29b6265d785ee3a30a0e8bee6083`.
- Exact source-validation baseline remains Main Validation Run #518 (`49849920620`) on `6fd3924f...`: SQLite 152 passed/7 skipped; PostgreSQL 18 159 passed; fresh migrations through `0020_android_key_attestation`; Docker/JVM verifier build and API health passed; Android 37 tests passed, lint 0 errors/44 warnings, debug APK artifact `17026950001`. The Android-security-runtime job was skipped. No workflow run was returned for the documentation-only PR head; the only push-associated run observed there was UI Acceptance #1349, skipped. Do not call the documentation head newly CI-validated.
- `backend/.env.example` was read at the live branch head and already documents `OWNER_MFA_REQUIRED`, separate `OWNER_MFA_ENROLLMENT_SECRET`, attestation identity settings, and the fixed 24-hour Owner-session rule. The earlier environment-example documentation follow-up is therefore already satisfied in current source; no duplicate edit was made. The actual MFA enrollment secret still requires authorized secret-store provisioning and must never be committed.
- Read-only Render discovery found three FolioVault services in the accessible workspace. Both staging services still use `https://github.com/SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`, with auto-deploy disabled; their health-check paths are blank. The production-named `foliovault-api` service also points to the legacy SH55052 repository, branch `feature/multi-recipient-grants`, with auto-deploy disabled. No service configuration or deployment was changed.
- Read-only Neon discovery confirmed project `foliovault-staging`, branch `staging`, database `foliovault`, current `alembic_version=0015_capture_policy_state`; source migration head is `0020_android_key_attestation`. Object storage is enabled and the `uploads` bucket is private. No migration, SQL write, storage-object operation or secret change was performed.
- The pending first-attestation-expiry recovery gap remains open. Current Android code intentionally preserves the original Keystore alias and fails closed when its activation-scoped certificate challenge expires. A safe re-enrollment path must not silently overwrite a key or permit a banned identity to evade policy; no speculative alias-reset patch was applied.
- WS1 remains **IN_PROGRESS**. WS2–WS9 remain unstarted; UI/design remains suspended. Remaining acceptance includes the safe pending-attestation expiry recovery, approved production App ID and app-signing SHA-256, supported physical-device TEE/StrongBox attestation with live revocation behavior, corrected staging repository/service/database lineage plus authorized staging E2E, Owner MFA bootstrap secret provisioning and live auth/renewal/recovery acceptance, independent security assessment/retest, and release-key custody/signing.
- No merge, production deployment, staging migration, production secret change, signing-key generation/rotation, or destructive storage operation occurred. Continue WS1 only.


---

## Authoritative WS1 sequential status — 18 December 2026

This section supersedes older task-status snapshots above where they conflict. WS1 only; WS2–WS9 and UI/design remain deferred.

| ID | Workstream | Current status | Acceptance evidence / next action |
|---|---|---|---|
| FV-KEYATT-001 | Server-verified Android Key Attestation | IMPLEMENTED_UNVERIFIED | Run #518 on source `6fd3924f28bf29b6265d785ee3a30a0e8bee6083` passed Google real-certificate fixture tests and verifier/Docker build. Still needs final production App ID/signer, live revocation-provider acceptance with that identity, and supported physical handset TEE/StrongBox acceptance. |
| FV-KEYATT-RECOVERY-EXPIRY-001 | First-attestation challenge expiry + new Owner activation recovery | IMPLEMENTED_UNVERIFIED | Final source `2a533e6bf2a5d4e4ee50998f7c065efd74ee839e`: complete pending source identity required; encrypted two-slot replacement intent; server `proof_only=false`; no local binding/ban; exact full-SPKI+fingerprint delete gate with immediate local re-read; atomic promotion clears both source-authorization fields; challenge bytes zeroized and coroutine cancellation propagated. Policy/storage and revoked-certificate/provider-failure regression tests added. Main #522 pending and process-death #41 queued on this head. |
| FV-AUTH-E2E-001 | Owner MFA, activation, 24-hour session, renewal and recovery acceptance | IMPLEMENTED_UNVERIFIED / BLOCKED ON ENVIRONMENT | Backend/Android source and Run #518 regression baseline exist. Needs current-source staging E2E and separately provisioned `OWNER_MFA_ENROLLMENT_SECRET` in an authorized secret store; preserve `MASTER_ENCRYPTION_KEY`. |
| FV-STAGE-001 | Staging/backend integration | BLOCKED | Render staging services still target legacy SH55052 repo/branch, auto-deploy off, health paths blank; Neon `foliovault-staging/staging` branch is archived since 17 Dec. Prior recorded revision `0015_capture_policy_state` vs source `0020_android_key_attestation`. Restore/reconcile lineage, then obtain explicit staging deployment/migration authorization and complete client/API/storage E2E. |
| FV-IDENTITY-001 | Production App ID and app-signing certificate digest | BLOCKED | Await approved final package ID and actual release signer SHA-256. Never use development package or ephemeral CI signer. |
| FV-SEC-001 | Independent security assessment | NOT_STARTED | Independent scoped assessment, findings, remediation and retest evidence. |
| FV-REL-001 | Release signing and final physical acceptance | NOT_STARTED | Requires accepted preceding WS1 gates, approved release identity/key custody, supported physical-device verification and release-signed artifact. |
| FV-CI-WS1-001 | WS1 exact-source validation | VERIFIED at source baseline only | Run #518 passed on source `6fd3924f...`; live PR head is docs-only `430ceef...` with no associated PR workflow. Do not repeat the green source run without source change; trigger and inspect CI after the next code change. Android security-runtime job in #518 was skipped. |

### Live evidence boundary (18 December)
- PR #8: Open / Draft / Unmerged; live head `430ceefaed599bd81e5a169af9a925d2d78f0d86`; base `main` unchanged. Head commit is documentation-only. No PR workflow run is associated with this head.
- Last validated app/backend source: `6fd3924f28bf29b6265d785ee3a30a0e8bee6083`, Run #518. Debug APK artifact `17026950001` is debug-only, not release-signed.
- Render and Neon findings, and the precise next recovery implementation, are appended to the Master Work Record dated 18 December 2026.
- No merge, deployment, migration, secret mutation, storage operation or signing-key change occurred.


---

## 18 December 2026 — WS1 first-attestation expiry recovery implementation

- Canonical repository: `shadman122008/foliovault-backend`.
- PR #8 remains OPEN / DRAFT / UNMERGED; base `main` is unchanged.
- Source implementation commit: `7d28b65fb25fbc5eadc8faf26008be998b57be3f`, parent `6e0bcc4f6459387e1f588e224d172069ac7af70d`, on `work/folio-ui-source-completion-20261209`.
- Changed files:
  - `app/src/main/java/com/example/data/VaultRepository.kt`
  - `app/src/main/java/com/example/security/SecureBindingStore.kt`
  - `app/src/main/java/com/example/data/AttestationRecoveryPolicy.kt` (new)
  - `app/src/test/java/com/example/data/AttestationRecoveryPolicyTest.kt` (new)
  - `app/src/test/java/com/example/security/SecureBindingStorePersistenceTest.kt`
  - `app/src/test/java/com/example/security/SecureBindingStoreRecoveryTest.kt`
- Recovery now requires a different Owner-issued activation digest, expired first-time certificate-attestation state, matching server origin, no local binding, and no persisted global-ban marker. The client then asks the server for a fresh challenge using the original public key; only the backend's `proof_only=false` classification permits a first-enrollment replacement. A proof-only response keeps the original key and continues same-key proof.
- A separate encrypted DataStore replacement-intent record is written before the old never-registered alias can be deleted. The original pending authorization remains intact until the new key, fingerprint, security-level metadata and certificate chain are durably saved; promotion swaps the active record atomically. Recovery paths cover restart before deletion, after deletion, after key creation and before metadata promotion. Storage write failure retains the previous active pending record and replacement intent.
- Regression source added for replacement policy gates (same code, unexpired, different server, proof-only, local binding, global ban), encrypted replacement persistence/recreation, incomplete promotion refusal and failed atomic promotion preserving both records.
- These changes are **IMPLEMENTED_UNVERIFIED**, not accepted yet. No local Gradle execution was performed in this environment. Exact-source Main Validation Run #519 (`50228273461`) is in progress: backend compile passed; SQLite/API/PostgreSQL tests and Android lint/Robolectric/debug APK steps were still running at checkpoint. Its android-security-runtime lane was skipped. Dedicated Android 16 Global Device Ban process-death Run #39 (`50228273523`) was also in progress. UI Acceptance #1356 was skipped and is not a pass.
- Previous Run #518 (`49849920620`) remains historical evidence for source `6fd3924f...`, not for this new recovery commit. Its Android security-runtime lane was skipped.
- Remaining WS1 gates: approved production App ID + real app-signing SHA-256; live certificate-revocation acceptance and supported physical TEE/StrongBox handset verification; Render/Neon staging lineage restoration and separately authorized current-source staging/client E2E; authorized Owner MFA bootstrap secret provisioning and live MFA/auth/session/activation/renewal/recovery acceptance; independent security assessment with remediation/retest; release-key custody/signing and final physical acceptance.
- `backend/.env.example` already contains `OWNER_MFA_REQUIRED` and the separate `OWNER_MFA_ENROLLMENT_SECRET` setting; no duplicate edit was needed. The actual secret has not been provisioned.
- No merge, main-branch change, Render service change/deployment, Neon unarchive/migration/SQL write, secret mutation, production signing-key generation/rotation, storage-object operation or production action was performed.
- Continue WS1 only. Next: inspect the terminal Run #519 and Run #39 job steps/logs on their exact heads; repair only evidence-backed failures, then close any remaining source-level crash-boundary gaps before proceeding to the external acceptance gates.


---

## 18 December 2026 — WS1 recovery implementation hardened; exact-head validation started

- Canonical repo: `shadman122008/foliovault-backend`; PR #8 Open / Draft / Unmerged; base `main` SHA `0a725c339863fe0894871da14d546380b64aba87` unchanged.
- Current application-source commit: `31261e1c9aca2546c86681ae8e12c1bf58f39713`, parent `5dc80bf625ddc3385081af8db3846970e1e00da8`, branch `work/folio-ui-source-completion-20261209`.
- `FV-KEYATT-RECOVERY-EXPIRY-001` is now **IMPLEMENTED_UNVERIFIED**. The expired-first-attestation recovery branch uses a different Owner-issued activation digest, matching server origin, an expired certificate-attestation pending record, no local binding, and no local Global Device Ban marker. It requests a fresh server challenge against the original public key; only server `proof_only=false` authorizes replacement. A proof-only/registered identity keeps its original key.
- Replacement intent and source identity are persisted in a separate encrypted DataStore slot before alias deletion. The original active pending record stays intact until the new key, full SPKI, fingerprint, security level and certificate chain are saved and the replacement is atomically promoted. Deletion requires both the saved short fingerprint and the full source public-key SPKI to match; local bindings and ban marker are re-read immediately before deletion. Coroutine cancellation is rethrown rather than converted into a normal failure.
- Regression tests cover expiry/same-code/different-server/proof-only/local-binding/global-ban policy exclusions; exact fingerprint+full-SPKI match and mismatch; encrypted replacement store recreation; incomplete promotion rejection; and failed DataStore promotion preserving both records. This is source-level and storage-layer coverage; it is not a physical-key crash test.
- Main Validation #521 (`50229911377`) is running on exact source `31261e1...`; jobs were queued/in progress at this checkpoint. Android security-runtime lane is skipped. UI Acceptance #1361 was skipped and is not a pass.
- Dedicated Android 16 Global Device Ban process-death Run #40 (`50229911398`) is running on the same exact source. Prior Run #39 (`50228273523`) passed seed instrumentation `OK (1 test)`, force-stop package retention checks, and fresh-process recovery `OK (1 test)`; it tested Global Device Ban process-death persistence, not pending-attestation replacement.
- Main Validation #520 (`50228513633`) was cancelled by the new source push on pre-hardening commit `5dc80bf...`. Its backend jobs had already passed: SQLite `152 passed, 7 skipped`; PostgreSQL 18 `159 passed`; production Docker build/boot and API health HTTP 200. Its Android job was still in progress and is not counted as a pass. #520 is historical evidence for the pre-hardening source only.
- Run #518 (`49849920620`) remains historical baseline evidence on source `6fd3924f...`; its Android security-runtime job was skipped. Do not attribute #518/#520 outcomes to commit `31261e1...`.
- Remaining WS1 external gates: (1) approved production App ID and actual release signer SHA-256; (2) physical supported Android handset TEE/StrongBox attestation with that identity; (3) live certificate-revocation checking with the final identity; (4) restore and reconcile Render/Neon staging lineage (Neon staging archived; recorded revision 0015 vs source migration 0020), obtain staging-mutation authorization, and run current-source client/API/storage E2E; (5) provision the separate Owner MFA enrollment secret through the authorized server secret store and complete live Owner MFA/session/activation/expiry/renewal/recovery acceptance; (6) independent scoped security assessment, remediation and retest; (7) release-key custody/signing and final physical acceptance.
- `backend/.env.example` already defines `OWNER_MFA_REQUIRED` and `OWNER_MFA_ENROLLMENT_SECRET`; the actual secret is not provisioned. Preserve `MASTER_ENCRYPTION_KEY`.
- No merge, main change, deployment, Render configuration mutation, Neon unarchive/migration/data write, secret mutation, storage operation, production signing-key generation/rotation, or release action occurred. Continue WS1 only; WS2–WS9 and UI/design remain deferred.


---

## 18 December 2026 — WS1 attestation recovery final source head / validation pending

- Current application source commit: `2a533e6bf2a5d4e4ee50998f7c065efd74ee839e`, parent `26ba3ac4c156b87cf7a7a97e40eacb3820f5721b`; branch `work/folio-ui-source-completion-20261209`.
- PR #8 remains Open / Draft / Unmerged. Base `main` SHA `0a725c339863fe0894871da14d546380b64aba87` is unchanged.
- `FV-KEYATT-RECOVERY-EXPIRY-001` remains **IMPLEMENTED_UNVERIFIED**. Recovery now requires a different Owner-issued activation code, expired first-attestation challenge, complete persisted original SPKI + key fingerprint, matching server, no local binding/global-ban marker, and a server `proof_only=false` challenge. Registered/proof-only identities retain their original key. A replacement record stores source fingerprint + full SPKI in a separate encrypted slot before deletion; the app re-reads binding/ban state immediately before deleting the exact source alias; complete new SPKI/fingerprint/security-level/certificate-chain metadata is saved before atomic promotion; promotion clears both source-authorization fields; coroutine cancellation propagates; one-use challenge bytes are zeroized in a finally block.
- Regression source covers expired/same-code/unexpired/wrong-server/missing-source-identity/proof-only/local-binding/global-ban policy rejects; exact source fingerprint+full-SPKI match and mismatch; completed-promotion metadata and clearing source authorization; encrypted replacement persistence across store recreation; incomplete promotion refusal and failed DataStore promotion preserving both records. These are unit/storage tests; they do not replace physical Keystore crash-recovery tests.
- JVM verifier regression source now covers a revoked leaf serial and a revocation-provider failure returning explicit unavailable (never accepted); Python adapter test covers mapping `unavailable=true` to fail-closed `AndroidAttestationUnavailable`. Live Google revocation endpoint acceptance with final release identity remains external.
- Exact-head Main Validation Run #522 (`50231227674`) is pending on source `2a533e6...`; Android Global Device Ban process-death Run #41 (`50231227605`) is queued on that same head. UI Acceptance #1365 (`50231227657`) was skipped, not passed. Inspect terminal job logs/artifacts before changing this status.
- Main Validation #521 (`50229911377`) and process-death #40 (`50229911398`) were canceled by this final source update. Their Android jobs did not complete; #521's completed backend jobs had SQLite 152 passed / 7 skipped, PostgreSQL 18 159 passed, and Docker build/boot + API health HTTP 200. These results are for pre-final source `31261e1...`, not the current commit. Android security-runtime job in #521 was skipped.
- Prior process-death Run #39 (`50228273523`) passed seed + fresh-process instrumentation one test each, but predates final source and tested Global Device Ban persistence, not pending-attestation replacement.
- The remaining WS1 external acceptance gates are seven categories: approved production App ID and real signer SHA-256; physical supported TEE/StrongBox attestation with that identity; live certificate revocation; corrected Render/Neon staging lineage + authorized current-source app/API/storage E2E; separately provisioned Owner MFA bootstrap secret plus live MFA/session/activation/expiry/renewal/recovery acceptance; independent security assessment/remediation/retest; release-key custody/signing and final physical acceptance.
- No merge, `main` change, Render deploy/configuration mutation, Neon unarchive/migration/data write, secret mutation, storage-object action, or production signing-key generation/rotation was performed. `backend/.env.example` already contains `OWNER_MFA_REQUIRED` and `OWNER_MFA_ENROLLMENT_SECRET`; do not overwrite `MASTER_ENCRYPTION_KEY`.
- Continue WS1 only. WS2 and UI/design remain suspended.


---

## 18 December 2026 — Main Validation #522 backend evidence (final source 2a533e6)

- Main Validation Run #522: `50231227674`, source `2a533e6bf2a5d4e4ee50998f7c065efd74ee839e`.
- Backend/SQLite job `154921618166`: **success**. SQLite tests: **153 passed, 7 skipped, 2 warnings**. Alembic temporary-SQLite migration chain succeeded through `0020_android_key_attestation`. Pinned upstream JVM verifier build: `compileKotlin` success; verifier `compileTestKotlin` success; verifier Gradle test/install build success. Production Docker image build and boot succeeded; API/database/storage-adapter health returned HTTP 200.
- Backend/PostgreSQL job `154921618681`: **success**. PostgreSQL 18 API/security/concurrency tests: **160 passed, 2 warnings**. PostgreSQL migration chain succeeded through `0020_android_key_attestation`.
- Android job `154921618570`: still in progress at checkpoint, in `Android lint, Robolectric tests and debug APK`; no terminal result or APK artifact recorded yet.
- Android security-runtime job `154921619801`: **skipped**, not a pass. UI Acceptance `1365`: **skipped**, not a pass.
- Android 16 Global Device Ban process-death Run #41 `50231227605`, job `154921539899`: still in progress at checkpoint, in emulator instrumentation; no terminal result yet.
- The backend passes apply to final source commit `2a533e6...`; do not mark the full WS1 task verified until Android job and process-death job have terminal evidence. The current recovery-intent Android process-death slot is not yet explicitly exercised by Run #41's existing test; an additional test has been prepared but not pushed while these CI jobs are active.


---

## 18 December 2026 — Fresh Neon / Render lineage discovery (read-only)

- Neon project `foliovault-staging`: project `calm-wind-67639945`, default branch `staging` (`br-quiet-wave-bdrn6bir`), PostgreSQL 18, branch state `ready`, last updated `2026-12-18T04:50:55Z`. Database name is `foliovault`.
- Read-only catalog query on that branch returned `alembic_version.version_num = 0015_capture_policy_state`. The final source branch and exact-head Main Validation #522 reach `0020_android_key_attestation`. Thus the current staging branch is active, not archived, but remains five migration revisions behind.
- Current staging catalog does not include the `0016` schema-bridge objects `global_device_bans`, `security_audit_events`, `document_preparations`, `prepared_pages`, `prepared_page_cleanups`, `chat_reports`, `vault_notifications`, `source_blob_cleanups`, `storage_quota_locks`; it also lacks `owner_mfa_recovery_codes` (0019) and `device_attestation_challenges` (0020). Existing `device_bindings` has not yet been confirmed to contain `key_attestation_status`.
- The separate Neon project `foliovault` (`cool-mouse-92330544`) has its `production` branch archived since 14 December 2026; its child `folio-release-staging-2026-11-30` branch is also archived. Do not confuse this with the active `foliovault-staging` project.
- Migration 0019 revokes active pre-MFA `owner_sessions` as part of upgrade. Do not run 0016–0020 against staging until the owner explicitly authorizes the target and migration window, the Owner MFA bootstrap secret is ready, backups/rollback posture are confirmed, and the source migration plan is reviewed. No SQL write or migration was performed.
- Render read-only discovery returned one workspace, `My Workspace` (`tea-dc5v5uei0phs73f8njjg`), but session has no workspace selected and no user-confirmed Render workspace. No services were queried or changed. Continue without repeatedly asking about this workspace; keep Render service lineage unresolved pending an explicit workspace selection/authorization.
- The staging E2E gate is therefore **partially unblocked** (active Neon staging identified) but not accepted: schema remains at 0015; Render lineage is not yet verifiable; source-to-staging auth/storage E2E has not been run.

## 18 December 2026 — WS1 resumed checkpoint (source head 8c876ba)

- Canonical repository: `shadman122008/foliovault-backend`; PR #8 remains Open / Draft / Unmerged; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`. Current source head at this checkpoint is `8c876ba350628bdbf0ba73c5ecf923b732870d25`, with `2a533e6bf2a5d4e4ee50998f7c065efd74ee839e` as its ancestor (12 commits after the 2a533e6 checkpoint). No source commit was made during this checkpoint.
- Main Validation #525 (`50234581092`) is running on exact source head `8c876ba...`. Backend SQLite lane and PostgreSQL 18 lane both passed; SQLite and PostgreSQL migrations validated through `0020_android_key_attestation`; production Docker build/boot passed. Android lint, Robolectric, Android-test Kotlin compilation, and Debug APK assembly passed; diagnostics and APK artifacts uploaded. The generic Android 16 `connectedDebugAndroidTest` step and the dedicated `android-security-runtime` process-death step were still in progress at this checkpoint. Do not mark #525 or the WS1 recovery gate fully green until both relevant jobs have terminal results.
- #522 on `2a533e6...` had successful backend lanes (SQLite 153 passed / 7 skipped; PostgreSQL 18 160 passed; migration chains through 0020; JVM verifier compile/tests; Docker boot and API health HTTP 200), but the overall run was not green: Android compilation failed in the then-current `VaultRepository.kt` control flow and the security-runtime lane was skipped. The compile/control-flow issue was addressed by `accb446...`; fresh-process replacement-intent persistence was added by `73d4a8b...`; expired replacement-intent restart using its persisted source identity was added by `8c876ba...`.
- Android 16 process-death script installs target and instrumentation packages separately, seeds encrypted DataStore + Keystore state, force-stops both packages without uninstall/clear-data, verifies package/DataStore persistence, then launches a fresh instrumentation process. The latest test adds a separate encrypted first-attestation replacement-intent record and verifies it survives beside the Global Device Ban marker. This is genuine process-death storage evidence, not a full end-to-end VaultRepository replacement/promotion test or physical-device attestation acceptance.
- Source review confirmed: registered/revoked device keys remain proof-only (or rejected) through the backend's prior-binding lookup; Global Device Ban is checked before challenge issuance; new first-activation replacement is allowed only for a fresh server challenge with `required=true` and `proof_only=false`; source alias deletion requires exact fingerprint plus full SPKI and a fresh local binding/ban-marker read; replacement metadata is encrypted before atomic promotion; promoted state clears source-key authorization fields.
- New narrow code-review item (not yet fixed): in `VaultRepository.kt`, the pre-delete `getExistingDeviceKeyIfPresent()` lookup catches `Exception` without first rethrowing `CancellationException`. Add the explicit cancellation branch after #525 reaches terminal status, then rerun core Android validation and the dedicated process-death test. Do not update the active branch source while #525 is running.
- Scope note: `[RUN-ANDROID-INSTRUMENTED]` invokes the generic connected instrumentation script, which includes the Owner/Recipient UI screenshot matrix. Its outcome must not be represented as UI/appearance acceptance; UI/design remains deferred. For subsequent WS1-only validation, prefer the security-only `[RUN-GLOBAL-BAN-PROCESS-DEATH]` trigger plus normal Android lint/Robolectric build, without the generic UI screenshot suite.
- Read-only Render discovery in the single available `My Workspace` found three services, all still pointing at legacy `https://github.com/SH55052/foliovault-backend`: `foliovault-api` on `feature/multi-recipient-grants`, and `foliovault-staging-api` / `foliovault-staging-test-api` on `feature/chat-ai-foundation`. No Render Postgres instance or Render project was found. No service config or deployment was changed.
- External WS1 gates remain: approved production package ID and real release signer SHA-256; physical supported Android TEE/StrongBox attestation with that identity; live Google certificate-revocation acceptance with final identity; authorized current-source app/API/storage E2E after reconciling active Neon staging (`0015_capture_policy_state`) against source migration `0020` and resolving Render service lineage; provisioning the separate Owner MFA enrollment secret and live Owner MFA/session/activation/expiry/renewal/recovery acceptance; independent scoped security assessment/remediation/retest; release-key custody/signing and final physical acceptance.
- No PR merge, main change, Render configuration/deploy, Neon migration/data write, secret mutation, storage-object action, or production signing-key generation/rotation occurred. WS1 only; WS2–WS9 and UI/design remain suspended.

## 18 December 2026 — WS1 checkpoint update: security process-death PASS

- Main Validation #525 exact code head `8c876ba...`: backend SQLite **153 passed / 7 skipped**; PostgreSQL 18 **160 passed**; both migration chains reached `0020_android_key_attestation`; production Docker build/boot and API health check passed.
- Android lint, Robolectric, Android-test Kotlin compilation and Debug APK assembly all passed.
- Dedicated `android-security-runtime` job completed **success**. Android 16 emulator seed instrumentation reported `OK (1 test)`; after force-stop without uninstall/data-clear, the target and instrumentation packages remained installed and encrypted DataStore file remained present; fresh-process verification reported `OK (1 test)`. This confirms the replacement-intent/ban-marker storage state crossed a real app-process boundary. It does not verify physical TEE/StrongBox or production attestation.
- The only unfinished #525 job at this update is the ordinary connected Android 16 instrumentation step. It includes both Keystore crypto tests and Owner/Recipient UI screenshot tests. Separate the crypto result from the UI screenshot result; do not mark visual acceptance complete. Run #525 remains in progress, not overall green.
- `AndroidKeystoreDeviceKeyManager` source uses `KeyGenParameterSpec.setAttestationChallenge()`, retrieves the Android Keystore certificate chain, derives hardware level locally from `KeyInfo`, and refuses to replace an existing alias. Server trust is based on the submitted certificate chain and verifier, not the client-reported level.
- Follow-up source review: a broad `catch (Exception)` around pre-delete `getExistingDeviceKeyIfPresent()` at `VaultRepository.kt` must rethrow `CancellationException` first. Backend review found the revoked prior-binding branch still produces `proof_only=true` (or rejects an untrusted prior binding), and Global Device Ban challenge issuance is blocked by `ensure_device_not_banned()`; add explicit route-level regression tests for revoked-key proof-only and Global-Ban challenge denial. These changes remain queued until #525 reaches terminal status.
- Documentation-only record commits after source head `8c876ba...` do not alter the source under validation. No merge, deployment, staging migration, data write or secret change.


## 18 December 2026 — WS1 Run #525 terminal result and queued-fix commit

- Canonical source repository: `shadman122008/foliovault-backend`; PR #8 remains **Open / Draft / Unmerged**; base `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #525 (`50234581092`) completed with overall **failure** on source `8c876ba350628bdbf0ba73c5ecf923b732870d25`. Backend SQLite **153 passed / 7 skipped**, PostgreSQL 18 **160 passed**, migration chains through `0020_android_key_attestation`, Docker build/boot + health check, Android lint/Robolectric/Android-test Kotlin compilation/Debug APK all passed. The dedicated `android-security-runtime` process-death job passed its seed and fresh-process verification tests (`OK (1 test)` each).
- The generic Android 16 connected instrumentation job failed: 16 tests, 6 failures. One older Global Device Ban process-death assertion reported that its marker did not survive process death; five failures were UI/accessibility/screenshot assertions (missing Owner vault label twice, Tab focus, Overview click target, and null Bitmap capture). This combined suite is not a UI acceptance pass. The dedicated process-death lane is separate evidence and remains **PASS** for the two-stage encrypted DataStore/device-key/replacement-intent persistence scenario.
- After #525 reached terminal status, the queued fixes and two route regressions were committed together as **`8dcc7d021fbb789d5176a6fe68fb071f7eea949e`** (parent `cae9f458760432f628c7db25b7b88941cfd72450`). The Kotlin pre-delete existing-key lookup now rethrows `CancellationException` before catching general `Exception`. Backend tests now assert (1) an already-registered revoked key receives `proof_only=true` for a new activation challenge and (2) an active Global Device Ban rejects `/api/v1/activate/challenge` with `DEVICE_POLICY_BANNED` without creating a challenge row. No challenge authorization policy was loosened.
- Exact-head Main Validation #526 (`50244011009`) is running on `8dcc7d0...`: backend SQLite, PostgreSQL 18, and Android lint/Robolectric/Android-test compilation/Debug APK validation were started. Generic connected instrumentation was intentionally not requested. Separate Android Global Device Ban process-death Run #44 (`50244010937`) is running on the same head. UI Acceptance #1385 (`50244010927`) was **skipped**, not passed. Record terminal conclusions only after inspecting exact job logs and artifacts.
- This source update changes only `VaultRepository.kt` and `backend/tests/test_api_and_crypto.py`; no UI/design, deployment, migration, or production configuration was changed.
- Remaining WS1 external gates are unchanged: approved production package ID and actual release signer SHA-256; physical supported TEE/StrongBox acceptance; live certificate-revocation verification with final identity; authorized Render/Neon staging reconciliation and current-source app/API/storage E2E (Neon staging recorded at migration `0015_capture_policy_state`, source reaches `0020_android_key_attestation`); separately provisioned Owner MFA secret and live MFA/session/activation/expiry/renewal/recovery acceptance; independent security assessment/remediation/retest; release-key custody/signing and final physical acceptance.
- No merge, `main` change, Render deployment/configuration mutation, Neon migration/data write, secret mutation, storage-object operation, production signing-key generation/rotation, or release action occurred. Continue WS1 only; WS2–WS9 and UI/design remain suspended.


## 18 December 2026 — WS1 Main Validation #526 backend terminal evidence

- Application-source candidate remains `8dcc7d021fbb789d5176a6fe68fb071f7eea949e`; the current branch has documentation-only descendants. PR #8 remains Open / Draft / Unmerged; `main` base remains `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #526 (`50244011009`) backend/SQLite job `154963140515`: **155 passed, 7 skipped, 2 warnings**; temporary SQLite Alembic upgrade through `0020_android_key_attestation` passed; production Docker image build/startup, Alembic startup and API health check passed.
- Main Validation #526 backend/PostgreSQL 18 job `154963140697`: **162 passed, 2 warnings**; PostgreSQL 18 Alembic upgrade through `0020_android_key_attestation` passed.
- Main Validation #526 Android job `154963140171` was still in `Android lint, Robolectric tests and debug APK` at this checkpoint; no terminal Android result or Debug APK artifact is recorded yet. Main Validation's dedicated `android-security-runtime` lane was skipped because the separate process-death workflow is running.
- Dedicated Android Global Device Ban process-death Run #44 (`50244010937`), job `154963139947`, remained in `Run process-death test on a clean Android 16 emulator`; no terminal result is recorded yet. Both #526 and #44 validate source `8dcc7d0...`.
- Artifact-level root-cause clarification for #525's generic Android instrumentation: XML order shows `verifyGlobalBanMarkerAndSigningKeyAfterProcessDeath` executed **before** `seedGlobalBanMarkerAndSigningKey`. The verification therefore ran against an unseeded store. The seed subsequently passed. This was an invalid test ordering in the generic all-tests invocation, not evidence that the dedicated process-death sequence lost persisted state. The dedicated #525 two-stage process-death job independently passed seed + force-stop/package retention + fresh-process verification. A test-harness stage guard remains a possible later cleanup; UI/Gate 3 stays deferred.
- The other five #525 generic instrumentation failures are Owner/Recipient accessibility, focus, touch-target and screenshot-capture assertions. They remain UI acceptance findings for the later UI phase and are not being repaired in WS1.
- Current Gradle application ID is still the development value `com.aistudio.foliovault.x7m4k9`; release signing reads a keystore path, `STORE_PASSWORD` and `KEY_PASSWORD` from environment. No approved production package name, actual release signer digest or release keystore custody evidence is present. Do not use the CI debug signer as production identity.
- `backend/.env.example` contains blank `OWNER_MFA_ENROLLMENT_SECRET` and blank Android attestation package/signer fields. Production forces Owner MFA and Android Key Attestation; missing MFA bootstrap secret makes enrollment return `OWNER_MFA_ENROLLMENT_NOT_CONFIGURED`, and missing release identity makes trusted Android attestation unavailable. These are intentional fail-closed gates; no secret or deployment setting was modified.
- PR merge, production deployment, Neon migration/data write, Render configuration mutation, production secret mutation, production signing-key generation/rotation, storage-object operation or release action was not performed. Continue WS1 only; staging/live physical/independent-security/release acceptance remain open.


## 18 December 2026 — WS1 Android terminal validation and process-death acceptance

**Evidence superseding the previous “Running” checkpoint:**

- Application-source commit under validation: `8dcc7d021fbb789d5176a6fe68fb071f7eea949e` (`Harden attestation challenge recovery edge cases`). It includes the `CancellationException` propagation correction in `VaultRepository.kt` and two backend activation-challenge regressions: revoked registered keys remain proof-only, and an active Global Device Ban rejects challenge creation without inserting a challenge.
- **Main Validation #526:** run `50244011009`, completed **SUCCESS** on the exact source commit above. Android job `154963140171`, backend/SQLite job `154963140515`, and backend/PostgreSQL 18 job `154963140697` all completed successfully.
- **Android build/test details:** `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, and `:app:assembleDebug` completed. JUnit XML diagnostics total **50 tests, 0 failures, 0 errors, 0 skipped**. Lint report: **0 errors, 45 warnings**. The job's generic connected Android instrumentation step and its `android-security-runtime` lane were skipped; do not represent those skipped lanes as executed.
- **Debug APK artifact:** `foliovault-debug-apk`, artifact ID `17203227311`, ZIP size **41,607,380 bytes**, artifact digest `sha256:4597083f052d8eac720077aa636d069832338dc527904e1253f9af9516accaf1`, expires **2027-01-01 07:05:25 UTC**. This digest is for the uploaded artifact ZIP, not a separately measured APK binary digest or certificate identity. The workflow generated an ephemeral CI debug signing key; this is not a release-signed package and does not establish release signer identity.
- **Dedicated Android 16 process-death validation #44:** run `50244010937`, job `154963139947`, completed **SUCCESS** on the same exact source commit. On a clean Android 16 emulator it built and installed target and instrumentation packages separately; seed stage reported `OK (1 test)`; the script force-stopped the target, retained both packages and the DataStore state, then launched a fresh instrumentation verification process which reported `OK (1 test)`. This verifies the dedicated CI process-death scenario, not physical-handset TEE/StrongBox attestation or physical device acceptance.
- **Backend terminal evidence remains:** SQLite **155 passed, 7 skipped**; PostgreSQL 18 **162 passed**; SQLite and PostgreSQL Alembic chains through revision `0020_android_key_attestation` passed; production Docker build/startup and API health check passed.
- PR #8 remains **Open / Draft / Unmerged**. Current documentation updates are documentation-only descendants of the tested source commit. `main` remains at `0a725c339863fe0894871da14d546380b64aba87`.
- **Still not accepted / external WS1 gates:** confirm approved production application ID and actual release-signer SHA-256; physical supported handset TEE/StrongBox attestation; live certificate-revocation verification using final package/signer identity; authorised Render/Neon staging reconciliation and live app/API/storage E2E; provision Owner MFA enrollment secret in the intended environment and complete live MFA/session/activation/expiry/renewal/recovery acceptance; independent security assessment, remediation and retest; release-key custody/signing and final physical-device acceptance.
- No PR merge, `main` update, production deployment, live Neon migration/data write, Render configuration mutation, production secret mutation, storage-object operation, production signing-key generation/rotation, or release action occurred. Continue **WS1 only**; UI/design and WS2–WS9 remain suspended.


## 18 December 2026 — Read-only Render and Neon staging reconciliation discovery

**Scope:** metadata and one read-only SQL SELECT only. No service, environment variable, database row, schema, secret, deployment, or storage object was changed.

### Render workspace and service lineage

- Render exposes one workspace to this connection: **My Workspace**, workspace ID `tea-dc5v5uei0phs73f8njjg`. The FolioVault services were discovered in that workspace; no repeat workspace-selection question is needed for read-only inspection.
- `foliovault-staging-api` (`srv-dc6h3ou1egvs73f4112g`) is configured for repository URL `https://github.com/SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`, `autoDeploy=no`, Free plan, Ohio, no configured health-check path, rootDir empty, Docker context `backend`, Dockerfile `Dockerfile`.
- `foliovault-staging-test-api` (`srv-dc6h42p7lnhs73f56ajg`) uses the same repository URL and branch `feature/chat-ai-foundation`, `autoDeploy=no`, Free plan, Ohio, no configured health-check path, rootDir empty, Docker context `backend`, Dockerfile path `backend/Dockerfile`.
- `foliovault-api` (`srv-dc5v9ek9v7es73c57of0`; production-named service) is configured for the same repository URL but branch `feature/multi-recipient-grants`, `autoDeploy=no`, Free plan, Oregon, rootDir `backend`, Docker context `.`, Dockerfile `./Dockerfile`, health-check path `/api/v1/health`.
- GitHub resolves the `SH55052/foliovault-backend` URL to the same repository ID `1476442292`, now canonically named `shadman122008/foliovault-backend`. The issue is therefore not a different repository ID; Render's configured branches are old feature branches rather than the current PR #8 working branch `work/folio-ui-source-completion-20261209`.
- All three services have auto-deploy disabled. Render's service-event and deploy-list queries returned no usable event/deploy rows in this inspection, so no currently running deployment commit is asserted.
- Read-only per-service environment-variable name lists were inspected without retrieving values. The directly attached key lists do not include `OWNER_MFA_ENROLLMENT_SECRET`, `ANDROID_KEY_ATTESTATION_PACKAGE_NAME`, or `ANDROID_KEY_ATTESTATION_SIGNER_SHA256`. Render's tool explicitly omits variables inherited from linked environment groups, so this observation is **not proof** that the values are absent from all effective service configuration. Do not expose or change secret values during this audit.

### Neon lineage and staging revision

- Neon organization: `Shadman`, free plan, ID `org-rapid-boat-57126910`.
- Staging project: `foliovault-staging`, ID `calm-wind-67639945`, PostgreSQL 18, AWS `us-east-2`. Its default `staging` branch is `br-quiet-wave-bdrn6bir`, state `ready`; database name `foliovault`, owner `foliovault_owner`.
- Read-only query `SELECT version_num FROM alembic_version;` returned exactly `0015_capture_policy_state`. The validated source SQLite/PostgreSQL migration chain reaches `0020_android_key_attestation`; staging is five forward revisions behind and has not been migrated by this audit.
- Separate Neon project `foliovault`, ID `cool-mouse-92330544`, has its `production` default branch `br-mute-moon-bd1hilky` archived. Its `folio-release-staging-2026-11-30` child branch is also archived. This is branch metadata only; no production data was queried or changed.

### Concrete implications and next gate

- Current PR #8 source is **not configured as the source branch** for either Render staging service. Auto-deploy is off, and the staging API has no health-check path. Current-source staging E2E cannot be claimed from the current configuration.
- Neon staging is at revision `0015`, while candidate source expects revision `0020`. The forward migration and reconciliation require a separately approved staging migration; this audit deliberately did not apply it.
- Before staging acceptance: reconcile service Docker context/Dockerfile settings against the repository layout; approve and plan the intended staging source branch; set/verify the health endpoint; verify effective environment-group plus service variables (without disclosing secrets); review the `0015 → 0020` migration against live staging state; then obtain explicit approval before any deploy or migration. Run current-source app/API/storage E2E only after the staging target is made consistent.
- The production-named Render service and archived Neon production branch remain untouched. PR #8 remains Open / Draft / Unmerged; `main` remains unchanged. Continue WS1 only; UI/design and WS2–WS9 remain suspended.


### Debug APK binary identity — read-only artifact inspection

- Downloaded artifact ZIP `foliovault-debug-apk` (artifact ID `17203227311`) and verified its archive SHA-256 matches GitHub's reported digest: `4597083f052d8eac720077aa636d069832338dc527904e1253f9af9516accaf1`.
- The ZIP contains one file, `app-debug.apk`: **58,137,384 bytes**, SHA-256 `19fddb61a46f7383fc9a0780e983152b84e4b6a894e9fb366f7bf81ea39788d7`.
- This is a reproducible binary checksum for the downloaded CI debug APK only. It is not a release certificate fingerprint, does not prove production signer identity, and must not be used to approve a production update. The workflow used an ephemeral CI debug signing key.


## 18 December 2026 — WS1 staging configuration and schema recheck

**Read-only recheck performed after the #526 / #44 source-validation checkpoint.** No service, environment variable, database schema/data, secret, deployment, or storage object was changed.

- Neon staging project `foliovault-staging` (`calm-wind-67639945`), branch `staging` (`br-quiet-wave-bdrn6bir`) currently reports state **ready** (not archived). Read-only SQL still returns `alembic_version=0015_capture_policy_state`; canonical source migration head is `0020_android_key_attestation`.
- Read-only `information_schema.columns` inspection of `owner_credentials`, `owner_mfa_recovery_codes`, and `device_attestation_challenges` returned only the legacy `owner_credentials` columns (`id`, `version`, `password_hash`, `is_active`, `created_at`, `revoked_at`). The 0019 recovery-code table and 0020 attestation-challenge table are not present in this staging schema. No migration or write was issued.
- Render staging API (`srv-dc6h3ou1egvs73f4112g`) and staging-test API (`srv-dc6h42p7lnhs73f56ajg`) remain configured to `SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`, with auto-deploy off and blank health-check paths. The production-named service was not changed.
- Directly attached environment-variable key inventories for both staging services contain the existing bootstrap/database/storage keys but do not include `OWNER_MFA_REQUIRED`, `OWNER_MFA_ENROLLMENT_SECRET`, `ANDROID_KEY_ATTESTATION_REQUIRED`, `ANDROID_KEY_ATTESTATION_PACKAGE_NAME`, or `ANDROID_KEY_ATTESTATION_SIGNER_SHA256`. No values were read. Render's key-list API omits linked environment-group variables, so absence from the direct list does not prove absence from the complete effective environment.
- This confirms that current-source staging authentication/attestation acceptance cannot be claimed from the deployed service configuration or database schema. The remaining blockers are the legacy Render source branch/health configuration, Neon `0015 → 0020` migration and reconciliation, authorized MFA/attestation environment provisioning, and explicit staging deployment/migration approval.
- WS1 remains **IN_PROGRESS**. Do not start WS2–WS9 or UI/design. No merge, deployment, migration, secret change, or storage operation occurred.


## 18 December 2026 — WS1 source-validation and external-gate reconciliation

### Current source and exact CI evidence
- PR #8 is **OPEN / DRAFT / UNMERGED**. Current branch HEAD before this record commit: `6c3966fd1c1d62063c1f08ca19ca148a26a73091`; base `main`: `0a725c339863fe0894871da14d546380b64aba87`.
- Last application/backend source commit: `8dcc7d021fbb789d5176a6fe68fb071f7eea949e`. GitHub compare and tree-blob checks show that the current PR head contains documentation/control-file changes after that source commit; the reviewed WS1 application/backend/verifier source files are byte-identical to the tested source. No new application test result is inferred from the documentation commits.
- Main Validation #526 (`50244011009`) completed SUCCESS on exact source `8dcc7d0`: SQLite **155 passed / 7 skipped / 2 warnings**; PostgreSQL 18 **162 passed / 2 warnings**; SQLite and PostgreSQL Alembic chains through `0020_android_key_attestation`; production Docker build/boot, startup migration and API health passed.
- Android job completed `lintDebug`, `testDebugUnitTest`, Android-test Kotlin compilation and Debug APK assembly. Uploaded JUnit XML was independently inspected: **50 tests, 0 failures, 0 errors, 0 skipped**. Lint: **0 errors / 45 warnings**. The generic connected Android instrumentation step and the Main workflow's `android-security-runtime` job were skipped; neither is counted as a pass.
- Dedicated Android Global Device Ban process-death Run #44 (`50244010937`) completed SUCCESS on the same source. Separate seed and fresh-process verify each returned `OK (1 test)`; the evidence includes preserved encrypted DataStore state, ban marker, revoked-grant tombstone, pending attestation and replacement-intent records, and the original Android Keystore signing identity/signature across force-stop. This is emulator process-death persistence evidence only; it does not establish a physical handset's TEE/StrongBox attestation.
- Debug APK artifact `17203227311`: ZIP SHA-256 `4597083f052d8eac720077aa636d069832338dc527904e1253f9af9516accaf1`; embedded `app-debug.apk` size **58,137,384 bytes**, SHA-256 `19fddb61a46f7383fc9a0780e983152b84e4b6a894e9fb366f7bf81ea39788d7`. It is an ephemeral-CI-signed **debug** APK, not a release APK or production signer identity.

### Authoritative WS1 status
| Gate | Current status | Evidence / remaining acceptance |
|---|---|---|
| Server-side Android Key Attestation | IMPLEMENTED; production acceptance BLOCKED | Pinned Google verifier, strict package/signer/challenge/boot/security policy, real Google test certificates, revoked-serial rejection and fail-closed revocation-provider tests pass in source CI. Still needs the approved production App ID/signer, live revocation check with that identity, and a supported physical TEE/StrongBox handset. |
| First-attestation expiry/replacement recovery | SOURCE POLICY + STORAGE TESTS VERIFIED; device/E2E acceptance OPEN | Exact-SPKI + fingerprint deletion gate, distinct Owner activation, expiry and server `proof_only=false` requirement, encrypted replacement-intent persistence, atomic promotion, fail-closed and cancellation paths are tested in #526. No physical Keystore crash-boundary / staging activation E2E has been performed. |
| Owner MFA / authentication / activation / 24-hour session / renewal / recovery | IMPLEMENTED_UNVERIFIED; BLOCKED ON ENVIRONMENT | Backend/Android source tests pass, including TOTP replay, recovery-code consumption and credential rotation. No authorized staging `OWNER_MFA_ENROLLMENT_SECRET` has been provisioned and no current-source staging client/API E2E has run. Preserve the existing `MASTER_ENCRYPTION_KEY`. |
| Staging API / database / private object storage E2E | BLOCKED | Render staging services still use the legacy `feature/chat-ai-foundation` branch with auto-deploy off and no health-check path. Neon staging is on revision `0015_capture_policy_state`, while source is at `0020_android_key_attestation`. No staging deploy, migration or data write was made. |
| Production application identity | BLOCKED | `app/build.gradle.kts` still declares development ID `com.aistudio.foliovault.x7m4k9`. No approved final package ID or actual release signing-certificate SHA-256 is available. Do not substitute the development ID or ephemeral debug signer. |
| Independent security assessment | NOT STARTED | Requires an independent scoped assessment, remediation and retest evidence; internal source review/CI is not an independent assessment. |
| Release signing / final physical acceptance | NOT STARTED | Requires approved release-key custody/signer, supported physical device testing and a release-signed artifact. No release key was generated or rotated. |
| WS1 exact-source software CI | VERIFIED at source `8dcc7d0` | Main #526 and dedicated process-death #44 passed. UI/Gate 3 and generic connected instrumentation were intentionally skipped; this does not close later UI acceptance or physical-device gates. |

### Read-only staging state recheck (18 December 2026)
- Neon project `foliovault-staging` (`calm-wind-67639945`), branch `staging` (`br-quiet-wave-bdrn6bir`) currently reports **ready**. This corrects older ledger wording that called it archived. `alembic_version` remains exactly `0015_capture_policy_state`.
- The public schema has **19 base tables**. Read-only counts: `owner_credentials=1`; `owner_sessions=0`; `documents=0`; `device_bindings=0`; `activation_codes=0`; `recipient_grants=0`; `chat_conversations=0`; `chat_messages=0`; `renewal_requests=0`; `device_policy_states=0`; `capture_policy_states=0`. No Owner credential content or secret was read. The `owner_mfa_recovery_codes` and `device_attestation_challenges` tables are not present at revision 0015.
- Render staging API `srv-dc6h3ou1egvs73f4112g` and staging-test API `srv-dc6h42p7lnhs73f56ajg` remain on `SH55052/foliovault-backend`, branch `feature/chat-ai-foundation`; auto-deploy is off and health-check paths are blank. Their Dockerfile/context settings differ. The production-named service was not changed.
- Directly attached Render environment-key lists do not include the Owner MFA or Android attestation configuration keys. Linked environment groups are omitted by the key-list API, so their absence from the complete effective environment is not established. No variable values were read or modified.

### Completion boundary / required external inputs
WS1 is **NOT COMPLETE** until the blocked gates above receive their required real-world inputs and acceptance evidence. The remaining work is not another source-only status pass: it requires (1) the approved production package ID and genuine release signer digest; (2) a supported physical Android handset for TEE/StrongBox and live revocation acceptance; (3) authorized staging source/configuration and a reviewed `0015 → 0020` reconciliation/migration plan plus explicit staging migration/deployment authorization; (4) provisioned Owner MFA enrollment secret in the authorized secret store and current-source staging Owner/Recipient E2E; (5) independent security assessment and retest; and (6) release-key custody/signing and final physical acceptance.

No PR merge, `main` change, Render service/configuration/deploy mutation, Neon migration/data write, secret mutation, storage-object operation, production signing-key generation/rotation or release action occurred. Continue **WS1 only**; WS2–WS9 and UI/design remain deferred.

## 18 December 2026 — WS1 authoritative continuation checkpoint (supersedes older statuses above)

- Current PR #8 head: `0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84`; PR Open / Draft / Unmerged; `main` unchanged at `0a725c339863fe0894871da14d546380b64aba87`.
- Added PostgreSQL migration-0019 session-revocation integration test in `backend/tests/test_migration_0019_owner_mfa.py` (commit `0ebb7d78`). It uses a disposable isolated schema and passed as part of Main Validation #528.
- Main Validation #528 (`50281274669`): PostgreSQL 18 job SUCCESS, **163 passed / 2 warnings**, PostgreSQL Alembic chain through 0020 passed. SQLite compile/tests/Alembic steps completed successfully; production Docker smoke step was still running at checkpoint. Android lint/Robolectric/build step and separate Android 16 process-death lane were still running. Connected instrumentation is included; UI Acceptance #1400 was skipped intentionally. Do not mark the entire run green until terminal job states are checked.
- Read-only Neon staging preflight at revision `0015_capture_policy_state`: all core-table, legacy-data-empty, folder-casefold, access-history-column, Owner-session, and not-yet-applied-MFA/attestation checks passed. No database changes were made. Migrations 0016–0020 are forward-only and require an explicit backup/forward-repair plan before execution.
- No Render, Neon, secret, signing-key, deployment, storage or main-branch mutation occurred.
- **WS1 status: IN_PROGRESS / NOT COMPLETE.** Outstanding: terminal #528 result; authorized Render source/config and staging deploy/migration + current-source app/API/storage E2E; approved production package and signer identity; supported physical-device TEE/StrongBox + live revocation; independent security assessment/retest; release signing and final physical acceptance. WS2–WS9 and UI/design remain deferred.

## 18 December 2026 — Main Validation #528 evidence update (supersedes prior in-progress CI checkpoint)

- Exact application/backend source: `0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84`; latest PR branch head after documentation-only records: `362b6f0d2060d15c3263477ef284aef9b488462b`; PR #8 Open/Draft/Unmerged; main `0a725c339863fe0894871da14d546380b64aba87`.
- Main #528 backend SQLite **155 passed / 8 skipped / 2 warnings** + SQLite Alembic through 0020 + Docker image/boot/health HTTP 200: **SUCCESS**.
- Main #528 backend PostgreSQL 18 **163 passed / 2 warnings** + PostgreSQL Alembic through 0020: **SUCCESS**. The new test for migration 0019 revoking active pre-MFA Owner sessions is included.
- Android lint **0 errors / 45 warnings**; JUnit **50 tests / 0 failures / 0 errors / 0 skipped**; Android-test Kotlin compilation and Debug APK assembly passed.
- Android 16 Global Device Ban process-death job **SUCCESS**: seed and fresh-process verification each `OK (1 test)`; installed target/test package and DataStore survived force-stop. This verifies emulator process death, not physical TEE/StrongBox.
- Main #528 Android connected UI/route screenshot instrumentation job `155087991469` remained **IN_PROGRESS** at record time. Await terminal result; do not mark current-head Android connected acceptance VERIFIED before its result/artifact is inspected. UI Acceptance workflow #1400 intentionally skipped.
- Neon staging read-only 0015→0020 preflight checks all passed; no migration or data/object write. Render source/config is still legacy; live current-source E2E unavailable.
- **WS1 = IN_PROGRESS / NOT COMPLETE.** Render/Neon staging migration+deployment authorization, current-source API/private-storage E2E, MFA/attestation secret provisioning, approved production package/signer, physical TEE/StrongBox/live revocation, independent security assessment/retest, release signing and final physical acceptance remain open. UI/design and WS2–WS9 remain deferred. No production/staging mutation or merge.

## 18 December 2026 — Main Validation #528 terminal failure (supersedes the prior in-progress checkpoint)

- Main #528 `50281274669` terminal **FAILURE**; exact app/backend source `0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84`; current branch head `3627b8c790d0cda87e9e90a516b60e5ef7dada55` is documentation-only after the tested source. PR #8 remains open/draft/unmerged; main unchanged.
- Backend PostgreSQL 18 **163 passed / 2 warnings**, migration chain through 0020: SUCCESS.
- Backend SQLite **155 passed / 8 skipped / 2 warnings**, migration chain through 0020, production Docker startup/Alembic/health HTTP 200: SUCCESS.
- Android lint **0 errors / 45 warnings**, Robolectric/unit **50 passed / 0 failures / 0 errors / 0 skipped**, Debug APK assembly: SUCCESS.
- Dedicated Android 16 security-only Global Device Ban process-death workflow: SUCCESS; separate seed stage and fresh-process verify stage each `OK (1 test)`; DataStore survived force-stop. This dedicated result remains valid.
- Connected Android 16 job failed: XML **16 tests / 5 failures / 0 errors / 0 skipped**. Failure names: (a) process-death `verify...` ran before `seed...` in the general suite; this is incompatible with the test's dedicated two-invocation contract, not evidence overturning the separate PASS; (b) Owner vault label absent in two reveal tests; (c) first Tab failed to focus a named control; (d) no clickable `Overview` target found in the 48dp test.
- Screenshot exporter failed all 22 route PNGs: remote paths were directories rather than regular images, adb pull produced 0 route files. Only the separate Welcome screenshot is present. The artifact includes emulator color-buffer/texture errors during Filament rendering; causality is not yet established.
- Next corrective actions: separate process-death test from default connected suite while preserving dedicated workflow; fix/reclassify the Owner reveal + navigation accessibility failures; correct the exporter and validate 22 files; rerun exact-head connected instrumentation. Keep design/UI redesign deferred.
- **WS1 NOT COMPLETE.** Render/Neon staging lineage, authorized staging deploy/migration and client/private-storage E2E, secret provisioning, approved production app ID/signer, physical TEE/StrongBox/live revocation, independent security assessment, release key custody and final physical acceptance remain open. No deploy/migration/secret/storage/key/main mutation occurred.



## 18 December 2026 — Android connected acceptance correction (Main Validation #532)

- Prior exact-source Main Validation #528 (50281274669, app/backend source 0ebb7d78f151e208ddd4f28ecf59e34e2f7b6d84) had five connected Android failures: the two-stage Global Device Ban verify test ran before seed in the ordinary all-tests suite; two Owner vault reveal heading lookups failed; hardware Tab traversal did not focus a named control; and the 48dp test could not find an accessible clickable Overview target. The 22-route screenshot exporter also produced directory entries named *.png, not regular PNG files. Backend and Android base-validation lanes passed in #528; the separate security-only process-death workflow passed seed and fresh-process verify as two invocations.
- Applied source corrections on the authorized branch:
  - 03dc9699805ebb38a27d25ede283588295805aec — explicit merged navigation-tab accessible labels and focus groups for compact and expanded navigation.
  - 607c34ed314553b56a660d30570d83ac76ecf3c6 — explicit accessibility description on the Owner authorization-reveal heading.
  - cdae5362db4802ddc47d0d9aafb3def514674510 — focus the actual Compose host before injecting hardware Tab keys; export the exact UiAutomation PNG bytes through shell stdin; verify the destination is a regular file and byte count matches.
  - e19eab4d8395ea27951c943da96fdaafa70bf905 — exclude the intentionally two-invocation process-death test class from the generic connected AndroidX suite. Its dedicated workflow still selects seed and verify individually, with force-stop between them.
- The four commits change only Android presentation accessibility/test harness and the connected-test shell script. They do not redesign the UI, alter authentication/authorization behavior, change backend code, or touch staging/production.
- Exact corrected source head: e19eab4d8395ea27951c943da96fdaafa70bf905. Main Validation #532 / run 50294503027 was triggered on this head. At the checkpoint, backend SQLite and PostgreSQL tests were running; Android toolchain setup had passed and its instrumented stage had not yet started. Therefore the corrections remain IMPLEMENTED_UNVERIFIED until the run is terminal and its XML/logs plus all 22 regular PNGs are inspected.
- Separate UI Acceptance workflow #1407 is skipped, consistent with the deferred UI-design gate. The Main Validation connected tests remain a functional/accessibility regression suite, not UI redesign acceptance.
- Keep FV-CI-001 and FV-FUNC-007 IN_PROGRESS pending #532 terminal evidence. Keep backend-to-live-API/private-storage, staging migration/deployment, final identity/secrets, physical TEE/StrongBox/live revocation, independent security assessment, release signing and final physical acceptance gates open.
- PR #8 remains Open/Draft/Unmerged; main unchanged. No Render config/deploy, Neon migration/data write, secret change, production action, storage-object mutation or signing-key operation occurred.



## 18 December 2026 — Main Validation #532 compile correction and #533 rerun

- Main Validation #532 (run 50294503027) completed the SQLite backend, PostgreSQL 18 backend and production Docker validation successfully: SQLite 155 passed / 8 skipped; PostgreSQL 163 passed; migrations reached 0020 on isolated CI databases; production Docker startup and API health returned HTTP 200.
- #532 Android base step failed before instrumentation: Kotlin compilation reported unresolved reference focusGroup at the import and two call sites. Root cause was the source import using androidx.compose.ui.focus.focusGroup instead of the Compose Foundation package.
- Corrected exactly that import in commit 105d5379c2a3a446607b653051842172387afecc: androidx.compose.foundation.focusGroup. Verified branch file read-back contains the corrected import.
- Main Validation #533, run 50295343138, was triggered on commit 105d5379c2a3a446607b653051842172387afecc. At checkpoint, Android had completed 3/20 steps; SQLite/backend job was running tests; PostgreSQL container setup had started. No result for corrected Android source is yet verified.
- Earlier connected-Android corrections (explicit accessible navigation labels, focus grouping, Owner reveal heading semantics, actual Compose-host keyboard focus, binary regular-PNG export, and process-death class exclusion from generic test ordering) are awaiting successful exact-head Android compile + emulator run. Dedicated Global Device Ban seed/force-stop/fresh-process verify pass from #528 remains separate valid evidence.
- Keep FV-CI-001 and FV-FUNC-007 IN_PROGRESS until #533 terminal results and, when instrumentation is enabled, test XML plus all route PNG files are inspected. #532 Android instrumentation did not run because its build step failed.
- UI Acceptance workflow #1411 is intentionally skipped; no design work resumed.
- PR #8 stays Open/Draft/Unmerged; main unchanged. No staging/production deploy, migration, secret/storage/key mutation or merge.



## 18 December 2026 — Android 16 instrumentation explicitly enabled

- Main Validation #533 was superseded/cancelled by the branch concurrency group before its Android Gradle unit/build step reached a terminal result; it does not establish pass or fail for the corrected focusGroup import.
- The workflow's push trigger only enables Android 16 connected instrumentation when the head commit message contains [RUN-ANDROID-INSTRUMENTED]. Added that exact inert marker as a comment to the existing connected-test script in commit ac736d8793e0365ec6c49d9e11592b312d0365fe; no test behavior was changed by the marker.
- Main Validation #534 / run 50295577576 was created on this commit. It enables both standard Android lint/Robolectric/debug APK validation and the Android 16 connected emulator suite. UI Acceptance #1415 remains skipped by design.
- At checkpoint, Android SDK setup was in progress, backend SQLite tests were running, and PostgreSQL setup had started. Keep FV-CI-001 and FV-FUNC-007 IN_PROGRESS until this run is terminal and both base + connected results/artifacts are inspected.
- The exact application code under #534 includes the corrected Compose Foundation focusGroup import from 105d5379c2a3a446607b653051842172387afecc. Main remains unchanged; PR #8 remains open/draft/unmerged. No staging/production mutations.



## 18 December 2026 — Main Validation #534 backend terminal results (Android pending)

- Main Validation #534 / run 50295577576 is tied to exact code head ac736d8793e0365ec6c49d9e11592b312d0365fe; docs-only checkpoint commits after that head do not change app/backend/test source.
- PostgreSQL 18 job 155136539002: SUCCESS, 163 passed / 2 warnings; full Alembic chain through 0020_android_key_attestation passed.
- SQLite/Docker job 155136539691: SUCCESS, 155 passed / 8 skipped / 2 warnings; SQLite Alembic chain through 0020 passed; production Docker image build and startup passed; API health returned HTTP 200 and initialized database/storage adapter.
- Android job 155136539437 remains IN_PROGRESS at step 9/20, Android lint, Robolectric tests and debug APK. Connected Android 16 step 15 has not started. Do not infer compile/lint/Robolectric/APK or connected-test results yet; inspect terminal logs and the 22 PNG validator output once the job completes.
- Separate Android 16 process-death seed/fresh-process verify result from #528 remains a PASS; generic-suite exclusion remains in this source head.
- FV-CTRL-001 persistent project-control workspace is independently VERIFIED after directory listing + content read-back of all five .project-control files; Master Work Record and Session Handoff contain the same proof.
- FV-CI-001 and FV-FUNC-007 remain IN_PROGRESS pending Android exact-head validation. The WS1 external gates remain open: Render private Git deployment credentials/source-health configuration; explicit staging migration/deployment approval and migration plan; current-source Android/Owner/Recipient API + private storage E2E; approved Owner MFA secret provisioning; approved production App ID and signer digest; supported physical handset TEE/StrongBox and live revocation acceptance; independent security assessment/retest; release key custody/signing and final physical acceptance.
- No merge, main update, Render/Neon/secret/storage/signer/production mutation performed. PR #8 remains Open/Draft/Unmerged.


## 18 December 2026 — Android 16 recurring-failure root-cause patch (validation active)

- Live Main Validation #534 / run 50295577576 was inspected, not inferred from the earlier pending note. Its tested code head was `ac736d8793e0365ec6c49d9e11592b312d0365fe`; Android Step 9 (lint/Robolectric/debug APK) passed, but Android 16 connected instrumentation failed: 14 tests, 11 failures. Backend SQLite/Docker and PostgreSQL 18 jobs passed on that older source head.
- Failure-log diagnosis: several independent-looking Owner failures (missing Overview heading, missing clickable Overview node, and no named first Tab focus) are consistent with the acceptance harness reusing MainActivity's existing ComposeView. Replacing content with `setContent` on the same ComposeView can retain the previous `remember(initialRole)` value, leaving the test on the Welcome route instead of the requested synthetic Owner route. The harness now removes the old content view before creating the injected test composition; this is a root-cause correction, not an assertion relaxation.
- Screenshot failures had a separate harness/export defect: route screenshot storage was deleted but not prepared by the emulator runner, and `UiAutomation.takeScreenshot()` intermittently returned null on the Android 16 headless/SwiftShader run, causing `bitmap.recycle()` to throw and the downstream 22-image matrix to be missing. The nullable Bitmap path is removed; the runner now creates/verifies the remote directory before tests, and captures each route with shell `screencap -p`, checking exit status, regular-file existence and size. PNG structure/CRC/dimensions remain validated by the existing post-test script.
- Added bounded accessibility-tree diagnostics to failed Owner heading, 48dp target and Tab-focus assertions so any remaining issue reports actual visible/clickable/focusable labels and screen bounds rather than repeating a generic assertion.
- Source/CI patch committed atomically as `639de05a4e0380eb84342d8896a0250b7297d631` (`fix(android): stabilize API 36 UI acceptance capture and route harness [RUN-ANDROID-INSTRUMENTED]`). PR #8 head is this commit; PR remains Open/Draft/Unmerged.
- Exact-head Main Validation #535 / run `50306059214` was triggered by the commit marker. At this record update: backend SQLite tests and SQLite migration steps have passed; Docker smoke is running; PostgreSQL 18 test step is running; Android Step 9 (lint/Robolectric/compile/debug APK) is running and Android 16 connected step 15 has not started. These are in-progress observations, not terminal results.
- Separate Android UI acceptance workflow run `50306059257` (run #1425) was skipped because its push condition requires `[gate3]`; the active Main Validation #535 does include Android 16 instrumentation because this commit carries `[RUN-ANDROID-INSTRUMENTED]`. Do not mark Gate 3 complete from the skipped run.
- FV-CI-001 and FV-FUNC-007 remain IN_PROGRESS until run #535 is terminal and the connected instrumentation plus all 22 route PNG artifacts are inspected. Global Device Ban process-death acceptance remains a separate workflow/gate; do not conflate it with this generic UI instrumentation lane.
- No merge, main update, Render configuration/deployment, Neon migration/write, secret/MFA/signer change, production mutation or release signing has been performed. Existing external staging/security/release gates remain open.


## 18 December 2026 — Main Validation #535 failure analysis and exact-head correction #537

- Run #535 / run ID `50306059214`, tested source head `639de05a4e0380eb84342d8896a0250b7297d631`, is terminal FAILURE. Android lint/Robolectric/debug APK step 9 passed; connected Android 16 step 15 failed with 11/14 instrumented tests. Both backend jobs passed, including SQLite migration, Docker smoke/health and PostgreSQL 18 tests/migration.
- The Owner-route root cause correction in `639de05` is supported by the #535 diagnostics: the real Owner heading `Your vault, at a glance`, Owner storage/folder content, and navigation labels appeared in the accessibility tree. The prior generic missing-heading assertion no longer failed. Do not continue treating the Owner-route issue as if no Owner route rendered.
- Remaining #535 failures were not adequately solved by `639de05`:
  1. Route screenshots: reading an exit marker from `executeShellCommand("screencap -p <path>; echo marker")` returned no marker (`exit=null`), so route screenshots were not exported and the 22-image validator failed. The earlier assumption that replacing UiAutomation Bitmap capture with a shell command-to-file solved the issue was incorrect.
  2. 48dp Overview test: the accessible label and bounds were present, but the helper checked only `AccessibilityNodeInfo.isClickable`. #535 diagnostics showed that this property was false on the labels, but that run did not log each node's `ACTION_CLICK` action list. Current helper is expanded to inspect actual accessibility click actions plus the merged-semantics descendant.
  3. Tab focus: manual near-zero-duration KeyEvent injection through UiAutomation did not yield a named focused control. Replaced with `Instrumentation.sendKeyDownUpSync` plus main-looper idle synchronization; this remains unverified until connected acceptance completes.
- Follow-up source commit `83aabf3b1ff6d950d4595454532392eedffee01a` changed screenshot collection to read PNG bytes from `executeShellCommand("screencap -p")` stdout and write them using `executeShellCommandRwe("cat > ...")`; the target directory is pre-created by the runner. It also checks `ACTION_CLICK` and uses synchronized instrumentation key dispatch, and logs accessibility action IDs.
- A review caught and corrected a missing `KeyEvent` import still required by `KeyEvent.KEYCODE_TAB`. Corrected source head is `e8820c15462f0dc410c5d7c82f671b6444b7d5cd`. Run #536 / `50310902344` was triggered on the earlier `83aabf3` head and was superseded/cancelled when the import-correction commit landed; do not use it as acceptance evidence.
- Current exact-source validation is Main Validation #537 / run ID `50311003932`, head `e8820c1...`, currently queued/pending at this note. Separate Gate 3 UI workflow #1428 is not the acceptance authority; the relevant Android 16 instrumented lane is Main Validation's Android job. Check #537's compile/lint/Robolectric/APK, Android 16 connected test, all route screenshot artifacts and PNG matrix before updating status.
- No test assertion was weakened or removed, no UI acceptance requirement was deleted, and no backend/security result is being substituted for Android acceptance. FV-CI-001 and FV-FUNC-007 remain IN_PROGRESS pending exact-head #537 results.
- No merge, main update, Render configuration/deployment, Neon migration/write, secret/MFA/signer change, production mutation or release signing has been performed. PR #8 remains Open/Draft/Unmerged.

 
## 18 December 2026 — WS1 live-system reconciliation and Main Validation #537 (active)

- Canonical repository was re-confirmed by repository ID as `shadman122008/foliovault-backend`. PR #8 remains Open / Draft / Unmerged. Current PR head is documentation-only commit `c8a5e525bb921c8a991c38214ae4db3ee9ef189e`; the application/backend/test source tested by this validation is `e8820c15462f0dc410c5d7c82f671b6444b7d5cd`. Compare API confirms the only later commit changes these three project records, not app/backend source.
- Main Validation #537 / run `50311003932` is against the exact source head above. PostgreSQL 18 job `155189114574` is SUCCESS (163 passed, 2 warnings; Alembic through 0020). SQLite/Docker job `155189114170` is SUCCESS (155 passed, 8 skipped, 2 warnings; Alembic through 0020; production Docker image built and booted; API health returned HTTP 200 and initialized database/storage adapter).
- Android job `155189114616`: steps 1–14 completed successfully. Lint/Robolectric/compile/debug APK step 9 is SUCCESS: 50 Robolectric/unit tests, 0 failures; lint 0 errors / 45 warnings; debug APK assembled. The diagnostic APK is ephemeral-debug-signed only, SHA-256 `93619cb396f2511c4fd1b15354e232d4c1b50b30775ec778b1e92d45e1683cce`; it is not a release artifact and is not accepted as final APK. Android 16 API 36 connected instrumentation step 15 remains IN_PROGRESS as of this record; the 22-route PNG matrix and terminal job result are not yet verified. Do not close FV-CI-001 / FV-FUNC-007 until the job is terminal and reports/screenshots are inspected.
- Full scan of all 18 backend test files reconfirmed Owner MFA functional coverage at `backend/tests/test_api_and_crypto.py::test_owner_mfa_enrollment_enforces_totp_replay_recovery_codes_and_rotation` (around lines 3464–3590): required setup, bad bootstrap rejection, enrollment, encrypted secret-at-rest, invalid/valid confirmation, ten unique recovery codes, TOTP replay rejection, fresh TOTP login, credential rotation and one-use recovery-code behavior. `test_config_resource_limits.py` covers production-enforced MFA and enrollment-secret length; `test_migration_0019_owner_mfa.py` covers migration/idempotence and existing-session revocation. An earlier note in this session saying no MFA API functional test was found was incorrect; no duplicate test was added.
- Android Key Attestation client and server verifier remain implemented in source, including strict app-id/signer constraint, challenge/public-key binding, hardware security level, verified boot/locked-device policy and fail-closed Google revocation handling. This is source/test evidence only; no approved production applicationId or release signer SHA-256 has been provisioned, and no supported physical handset acceptance has occurred.
- Render live discovery: staging API `foliovault-staging-api` (`srv-dc6h3ou1egvs73f4112g`) and staging test API (`srv-dc6h42p7lnhs73f56ajg`) still point to the old `SH55052/foliovault-backend` / `feature/chat-ai-foundation` source, with auto-deploy disabled and blank health-check paths. The latest successful staging API deployment is dated 2026-12-02; the staging-test service's latest successful deploy is 2026-11-30. The checked-in staging blueprint specifies `/api/v1/health`; live Render settings do not currently match that health-check setting. Direct service environment-variable listing did not include `OWNER_MFA_REQUIRED`, `OWNER_MFA_ENROLLMENT_SECRET`, `ANDROID_KEY_ATTESTATION_REQUIRED`, package name or signer digest (secret values were not read).
- Staging Dockerfile startup executes `alembic upgrade head` before starting Uvicorn. Therefore updating/deploying the staging service from this branch will also apply the database migrations at startup; it is not an app-only deployment.
- Neon staging project `calm-wind-67639945`, branch `br-quiet-wave-bdrn6bir`, is ready on PostgreSQL 18 at Alembic revision `0015_capture_policy_state`. Read-only preflight: `owner_credentials` contains 1 row; 13 legacy/security/data tables guarded by 0016 contain 0 rows; folder case-insensitive duplicate check returns no rows; private `uploads` bucket exists and has 0 objects. No manual snapshot exists and the automatic snapshot schedule is empty. This preflight is encouraging but does not replace a backup or a reviewed forward-repair plan.
- No staging snapshot/backup, Render configuration change, Render deployment, staging migration, secret provision, production change, PR merge or release signing was performed. The 0015→0020 migration is forward-only and the staging branch has no recorded snapshot/schedule; obtain the expressly required backup/migration approval before deploying because Docker startup will execute the migrations.
- Remaining hard acceptance gates after exact-source CI: approved staging backup plus Render/Neon source/configuration and migration; staging Owner/Recipient API + private object-storage E2E with provisioned MFA secrets; approved production applicationId and release-signing digest plus supported physical TEE/StrongBox/revocation acceptance; independent external security assessment and retest; release-key custody, release-signed APK and final physical-device acceptance. These cannot be marked complete from source tests, emulator tests or SQLite/PostgreSQL CI alone.
- Scope remains unchanged: no Workstreams 2–9, AI Tutor/PDF Assistant, UI redesign, PR #8 merge, main update or production release.


## 18 December 2026 — Main Validation #537 failure triage and Android 16 correction

- Main Validation #537 / run `50311003932` reached terminal `failure` on exact application/backend source `e8820c15462f0dc410c5d7c82f671b6444b7d5cd`. PostgreSQL 18: PASS (163 passed, 2 warnings). SQLite: PASS (155 passed, 8 skipped, 2 warnings). Production Docker smoke: PASS; image built and booted, API health returned HTTP 200, database and storage adapter initialized. Android lint/Robolectric/debug build: PASS (50 tests, 0 failures; lint 0 errors / 45 warnings; debug APK assembled).
- Android 16 connected instrumentation completed with 14 tests and 12 failures. Eight UI tests failed at screenshot export with `EBADF`; the route screenshot pull therefore found 0 PNGs, not the required 22. One test failed hardware Tab traversal, one failed the 48dp accessible navigation target check, one failed to locate Recipient heading `Your documents` in its accessibility query despite that label appearing in the subsequent diagnostic tree, and Welcome screenshot export threw an NPE because `UiAutomation.takeScreenshot()` returned null.
- Root cause confirmed for the eight screenshot export failures: Android `UiAutomation.executeShellCommandRwe()` descriptors were indexed in the wrong direction. Android's documented order is stdout=0, stdin=1, stderr=2; the harness was writing screenshot bytes to stdout descriptor 0 instead of stdin descriptor 1. This caused `EBADF`. Corrected the write/read descriptor mapping.
- Corrected the API-36 Welcome screenshot test to use `UiAutomation.executeShellCommand("screencap -p")`, validate the PNG signature/size, and save the bytes; removed the nullable Bitmap recycle path.
- Corrected custom Liquid Glass navigation item accessibility by explicitly declaring its Tab click action and shared focus target, preserving the existing 48dp minimum target and hardware keyboard traversal acceptance. Recipient accessibility label polling now normalizes common invisible/spacing characters and waits for the UI queue before each fresh root query. No acceptance test was removed or weakened.
- Source/test correction commit: `780266900129156861e2f9163220b42ce2f52769`. It changes only the app presentation component and the two Android instrumentation test files. PR #8 remains Draft/Open/Unmerged; no merge, deployment, staging migration or production change was made.
- Main Validation #538 / run `50316750244` was automatically triggered against exact head `780266900129156861e2f9163220b42ce2f52769`. PostgreSQL 18 job is PASS. Android lint/Robolectric/debug APK and SQLite/Docker smoke were in progress when this record was appended; Android 16 instrumentation and all 22 screenshot checks remain unverified pending the terminal #538 result. Do not close CI acceptance until that run finishes and the diagnostics/screenshots are inspected.
- The successful #537 debug APK remains ephemeral CI debug-signed only (SHA-256 `93619cb396f2511c4fd1b15354e232d4c1b50b30775ec778b1e92d45e1683cce`); it is not a release-signed deliverable.
- Owner MFA has a real functional API test at `backend/tests/test_api_and_crypto.py::test_owner_mfa_enrollment_enforces_totp_replay_recovery_codes_and_rotation`; the earlier interim note suggesting no such functional test existed was corrected after scanning all backend test files. Do not add duplicate MFA tests or classify MFA as source-unimplemented.


## 18 December 2026 — Staging 0015→0020 forward-migration plan (source reviewed; execution not approved)

The exact migrations `0016_schema_bridge` through `0020_android_key_attestation` were reviewed. All five explicitly refuse automatic downgrade. The reviewed path is additive/compatibility-oriented, but it changes FK/index policy and Owner session validity; therefore the successful disposable CI migration is not authority to run it against staging.

**Pre-deployment gate (must occur before any Render deploy because the Docker entrypoint executes `alembic upgrade head`):**
1. Obtain explicit staging-change approval and a verified Neon backup. Current staging has no manual snapshot and no automatic snapshot schedule. Record the snapshot ID, source branch, timestamp/LSN and retain it through acceptance. Verify the snapshot can be restored to an isolated branch before relying on it.
2. Confirm the intended Neon staging project/branch and database: `calm-wind-67639945` / `br-quiet-wave-bdrn6bir`, revision `0015_capture_policy_state`; do not use the unrelated project/production branch.
3. Re-run read-only preflights immediately before migration. For a legacy lineage, revision 0016 guards 13 tables against non-empty state; any non-empty guarded table must stop the rollout and receive an explicit identity/security-state mapping, never a guessed mapping. Current preflight found 1 owner_credentials row and 0 rows in all 13 guarded tables. Current folder duplicate query is clean for 0017. Recheck schema/columns/FKs as well as counts.
4. Rehearse the same migration against a restored disposable copy of the exact staging branch and exact source image. Inspect 0016's FK/index reconciliation, 0017's functional unique index, 0018's existing access_events handling, 0019's session revocation and encrypted MFA columns, and 0020's challenge/attestation tables. Record the rehearsal result and revision `0020_android_key_attestation`.
5. Confirm Render's staging API and staging-test service source/branch, Docker context/Dockerfile, environment-variable names and health-check path `/api/v1/health`. Both live services currently use the old `feature/chat-ai-foundation` branch, auto-deploy is disabled and the live health-check path is blank. Do not deploy until the backup/rehearsal, current-source configuration and secret values are approved and verified.
6. Before Owner acceptance, provision the required MFA enforcement flag and enrollment secret via the approved secret store (never commit or log them). Note 0019 revokes all non-revoked Owner sessions; a fresh Owner login and MFA enrollment/confirmation is required after migration.
7. Deploy only to staging under the approved window. Verify HTTP 200 health, Alembic revision 0020, expected schema objects/indexes, Owner login/MFA, recipient activation/24-hour expiry, TOTP replay rejection, recovery-code single use, session revocation, Owner renewal approval, reinstall/key-loss recovery and protected PDF upload/download from the private `uploads` storage bucket.
8. On any failure, stop further promotion. Do not run Alembic downgrade: migrations are forward-only. Restore the verified snapshot into a new Neon branch for comparison/recovery, preserve failed logs and schema diff, then write and review a specific forward-repair migration before retrying. Never restore/finalize the original staging branch without explicit approval.

**Current gate status:** plan and read-only preflight are recorded; backup/snapshot, restore rehearsal, Render reconfiguration/deploy, MFA secret provisioning and staging E2E are still NOT DONE. No staging database or Render service was mutated by this review.


## 18 December 2026 — Neon staging pre-migration snapshot created

- Created and re-listed manual Neon snapshot `snap-tiny-moon-bd2hs1kh`, name `foliovault-staging-pre-0015-to-0020-2026-12-18`, source branch `br-quiet-wave-bdrn6bir`, project `calm-wind-67639945`, snapshot timestamp `2026-12-18T14:30:50Z`, creation time `2026-12-18T14:49:52Z`, LSN `0/2085480`.
- Re-read the original staging branch after snapshot creation: Alembic remains `0015_capture_policy_state`. The snapshot operation did not run any schema migration or alter the original staging branch.
- This is the required pre-migration backup artifact. Restore rehearsal, Render source/config change, staging deploy/migration, MFA secret provision and staging E2E remain NOT DONE. Verify snapshot restore into a separate isolated branch and exercise migration there before any original staging deployment; do not finalize a restore onto the source branch without explicit approval.


## 18 December 2026 — Main Validation #539 exact Android 16 failure and #540 rerun

- Main Validation #539 / run `50318052402` completed with overall `failure` on exact application source commit `1ef89822b987fe567a6dbae68dbce014a0bee123`. Backend SQLite and PostgreSQL 18 jobs both passed; production Docker image built and booted, Alembic reached `0020_android_key_attestation`, and API health returned HTTP 200. Android lint/Robolectric/Debug APK step passed. Only Android 16 connected instrumentation step failed.
- Instrumentation report: 14 tests, 11 failures, 0 errors, 0 skipped; 3 passed. Eleven failures comprised repeated route screenshot exports throwing `EPIPE`, hardware Tab focus traversal returning no focused named navigation control, and 48dp navigation target acceptance finding no accessibility click action for `Overview`. The previous missing Recipient heading failure was not present in this run.
- Screenshot EPIPE locus was confirmed in the test harness: it captured PNG via `executeShellCommand("screencap -p")`, then streamed the multi-megabyte bytes through `executeShellCommandRwe("cat > ...")`. The exact reason the receiving `cat` process closed early is not proven from the available report; the unnecessary second shell pipe has been removed. The updated harness directs emulator shell `screencap -p` output straight to the route PNG path and checks the resulting file, avoiding the RWE stdin pipe entirely.
- Accessibility tree in #539 showed each custom Liquid Glass navigation item as `clickable=false` with no `ACTION_CLICK`, matching both failures. Updated the modifier order so merged label/selected/Tab semantics are inner and Compose `clickable` is outermost; removed the redundant standalone `focusable` modifier and manual duplicate click semantics. This relies on the normal Compose clickable semantics/focus action and must still pass the real Android 16 acceptance tests.
- Corrected the accessibility whitespace normalizer from a literal backslash-s expression to the actual whitespace regex `Regex("\\s+")`.
- New correction commit: `fe39554c424b400ff4f515e79c8d300138a5808b`; changed only `FolioVaultRoot.kt` navigation semantics and `FolioVaultUiAcceptanceInstrumentedTest.kt` screenshot export/whitespace normalization. Commit message includes `[RUN-ANDROID-INSTRUMENTED]`.
- Main Validation #540 / run `50323821821` was automatically queued against exact head `fe39554c424b400ff4f515e79c8d300138a5808b`. At handoff, Android, SQLite and PostgreSQL jobs had started; Android was still at checked-in Gradle wrapper setup, and no #540 job had produced a terminal result. Do not mark the fixes accepted until #540 Android 16 instrumentation is terminal, its 14-test report is inspected, and all 22 required PNGs are present and valid.
- PR #8 remains Open / Draft / Unmerged. No merge, staging/production deployment, live staging migration, production database write, release signing, or production configuration change was performed. The staging database/Render source mismatch and backup/approval requirements recorded above remain external gates.
- WS1 is not complete. Scope remains restricted to WS1; no Workstreams 2–9, UI redesign, AI features, PR merge or production release.

## 18 December 2026 — Post-#539 correction and Main Validation #541

- A follow-up review found that the first direct-shell screenshot-export edit in fe39554c424b400ff4f515e79c8d300138a5808b still contained the old png.size comparison after the in-memory PNG buffer had been removed. That stale reference would prevent the instrumentation test source from compiling; the intermediate #540 workflow was cancelled when the corrected head was pushed.
- Fixed the capture assertion on the active branch in commit e1f19c886c0bf4bee8837707b899a206f61ccb99. Screenshot capture now writes directly on the emulator with screencap -p > route-file, requires a non-empty PNG of at least 1,024 bytes, and verifies the eight-byte PNG signature. There is no second shell stdin pipe and no reference to the removed png buffer.
- The preceding fe39554 source change also changes the Liquid Glass navigation semantics order: the label/selected/Tab semantics modifier is inside the Compose clickable modifier; the redundant standalone focusable and manual duplicate onClick semantics were removed. This is a source correction only until the Android 16 instrumentation report proves the change.
- Main Validation #540 / run 50323821821 was cancelled after the next exact-head correction was pushed; it is not a validation result.
- Main Validation #541 / run 50324454199 is running against exact PR head e1f19c886c0bf4bee8837707b899a206f61ccb99. At this record update, Android and backend SQLite/Docker jobs were still running; PostgreSQL 18 was still completing its initialization. No terminal result or new instrumentation evidence is claimed.
- Acceptance condition: inspect the exact-head #541 Android 16 test report; require the 14 instrumentation tests to pass (or investigate every remaining failure), verify all 22 required route screenshots are present and structurally valid PNGs, and recheck SQLite, PostgreSQL 18, Docker and Android lint/Robolectric/build. A green job without those report/artifact checks is insufficient.
- PR #8 remains Open / Draft / Unmerged. No merge, production deployment, live database migration/write, production secret change, release signing, or destructive storage action was performed. WS1 remains OPEN; do not start later workstreams.

## 18 December 2026 — WS1 exact-core validation split, #541 diagnostics and isolated Neon restore rehearsal

- Main Validation #541 / run 50324454199 ran against application/test source commit e1f19c886c0bf4bee8837707b899a206f61ccb99. Backend SQLite + production Docker build/boot PASS; PostgreSQL 18 PASS; Android lint/Robolectric/Android-test compilation/Debug APK PASS. The only failing job was the generic connected Android 16 UI acceptance suite: 14 tests, 11 failures, 0 errors, 0 skipped.
- #541's 11 failures were 9 route screenshot capture failures, 1 hardware Tab focus-traversal failure, and 1 48dp navigation target/accessibility-action failure. The revised shell-redirection screenshot helper returned blank output and exported 0 route images; the post-test shell screenshot of Welcome itself was valid (1080x2400 PNG). This is a remaining UI/Gate 3 instrumentation-harness/accessibility issue, not evidence of backend, API, SQLite, PostgreSQL, Docker, app build, or core security regression. UI screenshot/appearance and generic navigation accessibility acceptance remain deferred under the existing WS1 scope decision; do not represent this suite as passed.
- CI coupling was corrected in commit 0b73e0f057c82d1661ae929061836857e0f4abe1: generic connected UI/Gate 3 instrumentation now runs only through explicit workflow_dispatch inputs. Normal WS1 pushes continue Android lint/Robolectric/Debug APK and backend validation. The separate Android-security-runtime job is triggered by [RUN-GLOBAL-BAN-PROCESS-DEATH], so Global Device Ban process-death acceptance remains part of WS1 core verification rather than being masked.
- Main Validation #542 / run 50339206222 was queued against commit 0b73e0f057c82d1661ae929061836857e0f4abe1. It includes backend SQLite/Docker, PostgreSQL 18, Android lint/Robolectric/build, and the dedicated Android 16 Global Device Ban process-death job; the generic UI suite is intentionally skipped. At record time the jobs were still running. Do not claim core exact-head CI or process-death acceptance until #542 is terminal and all job reports are inspected.
- Neon restore rehearsal: snapshot snap-tiny-moon-bd2hs1kh was restored with finalize=false into new isolated branch br-lucky-unit-bdooi73f (ws1-restore-rehearsal-20261218), parent LSN 0/2085480 and timestamp 2026-12-18T14:30:50Z. The branch reached ready. Read-only comparison found 19 tables and Alembic revision 0015_capture_policy_state, matching the original staging branch. The original staging branch br-quiet-wave-bdrn6bir remains ready at 0015 and was not replaced or migrated.
- Snapshot restore did not recreate the branch-specific Neon Object Storage bucket. Recreated an empty private uploads bucket only on the isolated rehearsal branch. The original staging branch's private uploads bucket was not changed; no stored objects were read, copied, changed or deleted. No Alembic upgrade has been run on either the original staging branch or the rehearsal branch yet.
- Current Render read-only discovery reconfirmed the two staging services and production-named service still use the legacy SH55052/foliovault-backend repository. Both staging services remain on feature/chat-ai-foundation, auto-deploy off, health-check path blank; their Docker contexts differ. No Render service/configuration, secret, or deployment was changed. Linked environment groups are not included in the direct key-list API, so missing MFA/attestation names in direct service variables do not prove they are absent from all effective config.
- PR #8 remains Open / Draft / Unmerged; main remains unchanged. No original staging or production migration/deploy, secret provisioning, production application identity change, signer/key operation, or release action occurred. WS1 remains IN_PROGRESS / NOT COMPLETE. The outstanding external acceptance gates remain staging migration + current-source API/private-storage E2E and MFA provisioning; approved production App ID/release signer; physical TEE/StrongBox and live Google revocation acceptance; independent security assessment/retest; and release signing/final physical acceptance. See the authoritative WS1 gate table above; the snapshot backup and isolated restore branch now exist, but migration rehearsal is still OPEN.

## 18 December 2026 — Isolated 0015→0020 migration preflight evidence

- Restore branch `br-lucky-unit-bdooi73f` (`ws1-restore-rehearsal-20261218`) is READY and still stamped `0015_capture_policy_state`; original branch `br-quiet-wave-bdrn6bir` remains READY at the same revision. Both version reads were SELECT-only. Restored branch has the expected 19 public tables.
- Read-only checks on the restored branch found all 13 `0016_schema_bridge` legacy guard tables empty: recipient_grants, documents, activation_codes, device_bindings, auth_challenges, used_request_nonces, renewal_requests, chat_conversations, chat_message_requests, chat_messages, chat_moderation_states, device_policy_states and capture_policy_states. `folders` has 0 case-fold duplicate-name groups for 0017.
- Existing `access_events` has all nine required columns for 0018. `owner_sessions` has 0 non-revoked sessions before 0019; `owner_credentials` has 1 row, but no credential content, secret, or MFA seed was read. Required core tables are present. These checks indicate the migration preconditions are suitable for a controlled rehearsal; they do not prove that Alembic 0016→0020 has executed successfully.
- Object storage is enabled on the restored branch, but the snapshot restore did not recreate its branch-local bucket. A new empty private `uploads` bucket was created only on `br-lucky-unit-bdooi73f`. The original staging branch's private `uploads` bucket remains present and unchanged. No object was uploaded, read, copied or deleted.
- **Still not done:** no Alembic migration has run on the restore branch or original staging branch; no Render source/configuration was changed; no staging deployment or app/API/private-storage E2E was run. Treat the restore branch as a prepared rehearsal target, not a completed migration rehearsal.


## 18 December 2026 — WS1 core validation #542 inspected; current continuation

- Canonical GitHub identity is `shadman122008`; repository is `shadman122008/foliovault-backend`, PR #8, branch `work/folio-ui-source-completion-20261209`. PR #8 is Open / Draft / Unmerged; main remains `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #539 (run `50318052402`, source `1ef89822b987fe567a6dbae68dbce014a0bee123`) failed only in the generic Android 16 connected UI suite: 14 tests, 11 failures. The specific failures were route screenshot export EPIPE, hardware Tab focus traversal, and the 48dp Overview navigation accessibility action. Backend SQLite, PostgreSQL 18, Docker smoke, Android lint/Robolectric/build and Debug APK all passed in that run.
- Main Validation #541 (run `50324454199`, source `e1f19c886c0bf4bee8837707b899a206f61ccb99`) reproduced the generic UI/Gate 3 failures (9 route screenshot exports, Tab focus, 48dp navigation action). These are not to be relabelled as core security failures or as passed UI acceptance.
- CI was split so the generic UI/Gate 3 suite is opt-in and the WS1 core security process-death test remains a separate required lane. Main Validation #542 (run `50339206222`) completed **SUCCESS** on source commit `0b73e0f057c82d1661ae929061836857e0f4abe1`: backend SQLite + production Docker build/boot PASS; PostgreSQL 18 PASS; Android lint/Robolectric/Debug APK PASS; dedicated Android 16 Global Device Ban fresh-process acceptance PASS. The generic UI suite was intentionally skipped and remains OPEN, not passed.
- #542 artifacts: Debug APK artifact ID `17246207538` (41,608,561-byte ZIP; ephemeral CI debug signing, not a release APK); Global Device Ban diagnostics artifact ID `17246142416`; Android validation diagnostics artifact ID `17245788080`. No physical-device, release-signing, or app-store acceptance is implied.
- The current PR head at this record update is `a2bc1df2260325b8af4f6b00c97ba5213e2f96d8`. Comparison against the #542 source commit shows exactly six later documentation-only commits changing only this Master Work Record, Task Ledger and Session Handoff; no application/backend source changed after the #542 validated source head.
- Android Key Attestation is now present in source (server-issued one-use challenge, Android Keystore attested EC key/certificate-chain submission, pinned Google-maintained verifier build, strict package/signer configuration, verified-boot/locked-device and TEE/StrongBox checks, fail-closed revocation handling). #542's Docker smoke built and booted the production image, but does not prove a live Google revocation lookup or physical TEE/StrongBox acceptance. The final production application ID and app-signing certificate SHA-256 remain unapproved/unavailable; do not invent either. Production attestation therefore remains fail-closed until those values and the trusted runtime configuration are supplied.
- Owner MFA source is present: production-enforced TOTP, encrypted seed, replay prevention, one-time recovery codes and Android enrollment/confirmation flow. `backend/.env.example` now documents `OWNER_MFA_REQUIRED`, `OWNER_MFA_ENROLLMENT_SECRET`, attestation identity fields and fixed 24-hour Owner session policy. No real MFA enrollment secret was provisioned to Render.
- Neon snapshot `snap-tiny-moon-bd2hs1kh` and isolated restore branch `br-lucky-unit-bdooi73f` exist; the isolated branch is still at `0015_capture_policy_state`. The read-only preflight is complete, but no Alembic 0016→0020 migration has run. Original staging remains unchanged. Render staging still points at the legacy branch/repository configuration; no staging deploy or current-source API/private-storage E2E has been accepted.
- **WS1 remains IN PROGRESS / NOT COMPLETE.** Remaining gates: controlled migration rehearsal on the isolated restore branch and its full schema/API checks; explicit staging mutation/deploy authorization and current-source Render/private-storage E2E; secure provisioning of the Owner MFA enrollment secret; approved final package ID and release signer digest; live Google revocation + physical TEE/StrongBox acceptance; independent security assessment and retest; release signing and final physical-device acceptance.
- Scope guard remains: do not start WS2–WS9; do not run the generic UI/Gate 3 workflow as part of WS1; do not merge PR #8, deploy production, migrate original staging/production, change production secrets, sign a release, or perform destructive storage actions without the required explicit approval.
- Exact next action: continue WS1-only, beginning with a read-only source/configuration audit of the attestation verifier packaging and activation/renewal/recovery test matrix; then close any source-backed gaps and validate on the exact new head. External staging, identity, physical-device and independent-assessment gates remain separately blocked and must not be marked complete by source tests alone.


## 18 December 2026 — WS1 short-lived attestation challenge correction and CI runner evidence

- Source review found a mismatch with the WS1 attestation protocol: first-key certificate challenges were previously valid for up to 24 hours, while proof-only challenges used the configured short TTL. The 24-hour value incorrectly coupled attestation freshness to the separate activation-code lifetime.
- Corrected in commit `4b4aac27b1faa4bf5f28bb9ed49f80ffccd78232`: all new-key and proof-only attestation challenges now expire at `min(activation expiry, now + CHALLENGE_TTL_SECONDS)`. The configured maximum is 120 seconds. The attestation API test helper now asserts every newly issued certificate challenge has a positive remaining lifetime no greater than that configured bound. The existing Android client deliberately fails closed if its persisted first-attestation challenge has expired; it preserves the existing key and requires a fresh Owner-issued activation rather than silently replacing an identity.
- Main Validation #543 / run `50344165271`, exact source head `4b4aac27b1faa4bf5f28bb9ed49f80ffccd78232`, failed before test execution. Attempt 1: Android, SQLite/backend and PostgreSQL jobs all had `runner_id=0`, no runner name, no steps and no logs. A bounded rerun (attempt 2) produced the same no-runner failure for all three jobs. This is a GitHub Actions runner-allocation failure, **not** a source-test failure and not a pass. No source checks executed on #543.
- Last successful core validation remains Main Validation #542 on source `0b73e0f057c82d1661ae929061836857e0f4abe1`: backend SQLite/Docker, PostgreSQL 18, Android lint/Robolectric/Debug APK, and dedicated Android 16 Global Device Ban fresh-process acceptance all passed. The later attestation-TTL source correction is not yet validated by an executing CI job.
- Current WS1 work remains strictly scoped to authentication/account security. No WS2–WS9 work, generic UI/Gate 3 acceptance, UI redesign, PR merge, production deployment, original staging migration, production secret change, release signing or destructive storage operation was performed.
- **WS1 remains IN PROGRESS / NOT COMPLETE.** Open external acceptance remains: execute the 0016→0020 migration rehearsal on the isolated Neon restore branch; staging Render source/configuration and current-source API/private-storage E2E; provision Owner MFA enrollment secret through the approved secret store; supply approved production package ID and app-signing certificate SHA-256; complete live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release signing and final physical-device acceptance.
- Exact next action: preserve the challenge-TTL correction and its regression assertion, then obtain an executing exact-head Main Validation run when GitHub runner allocation is available. Do not interpret a runner-allocation failure as a code failure, do not retry unchanged no-runner jobs again, and do not mark WS1 complete from the older #542 pass.


## 18 December 2026 — WS1 attestation-adapter failure-path coverage and exact-head CI

- Revalidated canonical GitHub account/repository: `shadman122008/foliovault-backend`; PR #8 remains Open / Draft / Unmerged. The base `main` SHA remains `0a725c339863fe0894871da14d546380b64aba87`.
- Read-only source audit covered the pinned Google Android Key Attestation verifier adapter, Kotlin verifier core/integration tests, migration 0020, backend adapter tests, challenge issuance/consumption and Android expired-first-activation recovery policy. Existing controls include a one-use 32-byte challenge, maximum 120-second lifetime, strict package/signer matching, Google trust anchors and revocation lookup, locked + verified boot, TEE/StrongBox requirement, exact attested/request SPKI equality, and fail-closed handling when revocation is unavailable.
- Added backend adapter regression tests for certificate-chain count/size bounds before Java launch, verifier timeout, non-zero process exit, malformed JSON, and malformed returned public-key encoding. Source change is limited to `backend/tests/test_attestation_verifier.py`; commit `bbc66842b0a3739b9779d4f3f32982aa3b9abd7e`.
- Main Validation #544 / run `50352521746` was triggered on that exact commit. Android, SQLite and PostgreSQL jobs all ended before runner allocation: each reported `runner_id=0`, empty runner name and zero steps. This is infrastructure allocation failure; no tests executed and no source pass/failure is established. Android UI/Gate 3 workflow was skipped as intended for WS1. Do not repeat the same unchanged runner-allocation retry.
- Previous Main Validation #543 / run `50344165271` on source `4b4aac27b1faa4bf5f28bb9ed49f80ffccd78232` had the same no-runner result. Last successful core run remains #542 on `0b73e0f057c82d1661ae929061836857e0f4abe1`; it predates the short-lived challenge-TTL correction and the new adapter tests.
- Read-only Neon recheck: project `foliovault-staging` (`calm-wind-67639945`); isolated restore branch `br-lucky-unit-bdooi73f` and original staging branch `br-quiet-wave-bdrn6bir` both remain READY at `0015_capture_policy_state`. Each has a private `uploads` bucket. No migration, SQL write, object read/write/delete, or Render change was performed. The isolated 0015→0020 migration rehearsal remains open; preflight is not migration execution.
- Current PR head after the test commit: `bbc66842b0a3739b9779d4f3f32982aa3b9abd7e`. No changes to `main`, no PR merge, production deployment, original staging migration, secret provisioning, release signing, or destructive storage operation.
- WS1 remains IN PROGRESS / NOT COMPLETE. Remaining acceptance includes executing exact-head CI when GitHub allocates runners; controlled migration rehearsal on the isolated restore branch; authorized staging deployment and current-source API/private-storage E2E; secure Owner MFA enrollment-secret provisioning; approved production package ID and signing-certificate digest; live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; and release signing/final physical-device acceptance.
- Next action: preserve this evidence and continue WS1-only on independent source/test work. Do not begin WS2–WS9 or UI redesign. Do not mutate the original staging/production database or Render services without the required explicit approval.


## 18 December 2026 — WS1 challenge-expiry and challenge-binding regression additions

- Extended `backend/tests/test_api_and_crypto.py` with two additional activation-attestation boundary tests: expired one-use challenge rejection before verifier invocation, and substituted challenge bytes rejection before verifier invocation. Both assert that the challenge remains unconsumed and no device binding is created.
- Test commit: `280393fe17ba27105e009831df6a00fb6ea44595`. Together with `bbc66842b0a3739b9779d4f3f32982aa3b9abd7e`, this adds WS1 coverage for verifier input bounds, process timeout/exit/output failures, challenge expiry, and server-issued challenge binding.
- Main Validation #545 / run `50352881335` was triggered on exact head `280393fe17ba27105e009831df6a00fb6ea44595`, but Android, SQLite and PostgreSQL jobs again terminated before runner allocation (`runner_id=0`, empty runner name, zero steps). No tests executed. The generic UI workflow was skipped as configured. This is a third observed no-runner validation attempt in this continuation, not a source-test result; do not keep retrying unchanged infrastructure failures.
- PR #8 is still Open / Draft / Unmerged; `main` is unchanged. The test changes are WS1 security tests only; no UI/design work or later workstream was started.
- Current code remains unverified after the 120-second challenge-TTL correction because the exact-head workflow has not executed. Last successful full core run is still #542 on the older source SHA; its success does not cover these later changes.
- Read-only Neon evidence remains unchanged: original staging and isolated restore branch both at `0015_capture_policy_state`; migration 0016→0020 rehearsal has not executed. No SQL writes, migration, storage-object operation, Render configuration change, or deployment occurred.
- Next independent step: continue the WS1 source/acceptance audit without repeating the same GitHub runner-allocation retry. External gates remain explicit: isolated migration rehearsal authorization, staging/API/storage acceptance, MFA secret provisioning, approved release identity, physical TEE/StrongBox + current revocation acceptance, independent security assessment, and release/physical acceptance.


## 18 December 2026 — WS1 Owner MFA setup-expiry regression

- Added `test_owner_mfa_expired_setup_secret_requires_fresh_enrollment` in `backend/tests/test_api_and_crypto.py`. It verifies an expired 15-minute setup is rejected, does not enable MFA, and a fresh enrollment issues a new TOTP secret that can be confirmed. Commit: `b165309f832153094ae069acade25b0ea29e40b4`.
- This is a source/test addition only. No execution result is available yet for this commit; do not mark the new test as passed. The latest completed exact-head attempt remains Main Validation #545, which failed before runner allocation with `runner_id=0`, empty runner name and no steps in all three required jobs.
- Current PR #8 code head is `b165309f832153094ae069acade25b0ea29e40b4` pending the documentation-only checkpoint commits that follow. PR remains Open / Draft / Unmerged; main is unchanged.
- WS1 remains IN PROGRESS / NOT COMPLETE. The short-lived attestation challenge correction and the new attestation/MFA tests still require an executing exact-head SQLite, PostgreSQL 18 and Android lint/Robolectric run. No source pass is inferred from a queued or runnerless workflow.
- Continue WS1-only. Keep staging/production migration, deployment, production secret provisioning, release signer identity and physical/security acceptance behind their documented approval and external-evidence gates.


## 18 December 2026 — Main Validation #546 runner-allocation outcome

- Main Validation #546 / run `50353105282` targeted source commit `b165309f832153094ae069acade25b0ea29e40b4`, containing the new Owner MFA setup-expiry recovery regression plus the attestation-adapter and challenge-boundary tests.
- All three required jobs (Android, backend SQLite/Docker, PostgreSQL 18) failed before execution with `runner_id=0`, empty runner name and no steps. Android UI/Gate 3 was intentionally skipped. No tests or builds ran; this is a GitHub runner-allocation failure, not a source failure and not a pass.
- This is the fourth consecutive observed runnerless Main Validation attempt in this continuation (#543–#546). Stop automatic repeat attempts on unchanged runner infrastructure. Resume exact-head CI only when runner allocation becomes available or new infrastructure evidence provides a different execution path.
- PR #8 remains Open / Draft / Unmerged; `main` remains `0a725c339863fe0894871da14d546380b64aba87`. The current PR head after the subsequent documentation-only updates is recorded by the live PR metadata; application/test source head remains `b165309f832153094ae069acade25b0ea29e40b4`.
- No production/staging migration, Render change, secret provisioning, release signing, merge, or destructive storage action was performed. WS1 remains IN PROGRESS / NOT COMPLETE; preserve all unexecuted test changes as unverified.


## 19 December 2026 — WS1 runner-allocation fallback and current source audit

- Scope remained WS1 only. No WS2–WS9, UI redesign, merge, production deployment, original staging migration, production secret change, release signing, or storage-object mutation was performed.
- Current source/test commit remains `b165309f832153094ae069acade25b0ea29e40b4`; subsequent commits in this checkpoint change CI probe configuration and records only. PR #8 remains Open / Draft / Unmerged; `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Main Validation #547 / run `50361454982` on workflow-only commit `de4523bd09311daf6741a8062ec4f4004224cf46` failed before execution: Android, SQLite/backend and PostgreSQL 18 jobs all had `runner_id=0`, empty runner name and zero steps. UI/Gate 3 and security-runtime lanes were skipped by design. No tests ran; this is runner allocation failure, not a source failure or pass.
- Bounded alternative runner probes also failed before execution: probe #3 / run `50361455108` using `ubuntu-24.04`, and probe #4 / run `50361556355` using `ubuntu-22.04`; both had `runner_id=0` and zero steps. Hosted runner allocation is unavailable across the tested labels. Stop further unchanged hosted-runner retries; resume when allocation recovers or a genuinely different execution environment is available.
- Main Validation #542 remains the last complete core pass, on older source `0b73e0f057c82d1661ae929061836857e0f4abe1`. It passed SQLite/backend + Docker smoke, PostgreSQL 18, Android lint/Robolectric/debug APK and dedicated Android 16 Global Device Ban fresh-process acceptance. It does not validate later challenge-TTL, attestation-adapter and Owner-MFA setup-expiry changes.
- Attestation dependency audit: the checked-in Dockerfile/Gradle pin `be5bf3033a1403813ddb82ff25ba49a32dac8eb1` is the upstream Android `keyattestation` commit dated 16 December 2026 that adds the ML-DSA-87 root. The current pin already includes that root; no speculative dependency bump was made. The verifier remains fail-closed for missing release identity or unavailable Google revocation status.
- Render read-only audit: both staging services still use the legacy `feature/chat-ai-foundation` branch with auto-deploy off. `foliovault-staging-api` uses Docker context `backend` and Dockerfile `Dockerfile`; `foliovault-staging-test-api` uses Docker context `backend` and Dockerfile `backend/Dockerfile`, a path/context combination requiring correction before a staging deploy. Direct environment-key listings do not show Owner MFA enrollment or attestation identity keys, but linked environment groups are not included, so effective absence is not proven. No Render setting, secret, or deployment was changed.
- Neon read-only audit: original staging `br-quiet-wave-bdrn6bir` and isolated restore rehearsal `br-lucky-unit-bdooi73f` both remain at `0015_capture_policy_state`; the isolated branch is prepared, but Alembic `0016→0020` has not been executed. No database writes occurred.
- WS1 remains IN PROGRESS / NOT COMPLETE. Remaining gates: exact-head execution of current backend/Android tests; actual Alembic rehearsal on the isolated restore branch; authorized staging source/configuration and current-source API/private-storage E2E; secure Owner MFA enrollment-secret provisioning; approved production package ID and signing-certificate digest; live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release signing and final physical-device acceptance.
- Next action: do not retry the same hosted-runner path. Continue only independently executable WS1 work; keep staging changes, secret provisioning, release identity, production operations and physical/security acceptance behind their explicit gates.


## 19 December 2026 — WS1 attestation expiry-at-consumption race correction

- A read-only audit of the activation attestation path found a time-of-check/time-of-use gap: the challenge was checked before certificate verification, but the final atomic consume UPDATE compared `expires_at` against the stale pre-verification timestamp. The verifier has a bounded 20-second process timeout, so a challenge could expire during verification and still be consumed using the old timestamp.
- Corrected `backend/app/main.py` so the atomic one-use consume predicate compares expiry against a fresh `datetime.now(timezone.utc)` at the consume point. This retains the initial early rejection and ensures challenge consumption + device binding remain one transaction.
- Added `test_attestation_challenge_expiring_during_verification_is_not_consumed` in `backend/tests/test_api_and_crypto.py`. The regression advances a controlled server clock beyond the configured challenge TTL while the verifier is executing and requires HTTP 409 `ATTESTATION_CHALLENGE_INVALID`, an unconsumed challenge, and zero device bindings.
- Source commit: `13e3b2fbaa1a5e319d5ca1f24992a004ada5da04`. Regression-test commit: `eefcd593efe6b1bb5d5732b8545c5618c913b556`. Both are on `work/folio-ui-source-completion-20261209`; no main update or merge.
- Main Validation #549 / run `50361723603` was triggered by the new source/test commits. Android, SQLite/backend and PostgreSQL jobs all ended FAILURE with empty step arrays and no log URLs; the Android security-runtime lane was skipped. No test or build step executed, so this is not a source failure and not a pass. Do not retry the same runnerless infrastructure without new runner evidence.
- Exact-source validation remains pending. Last successful full core validation is still #542 on older source `0b73e0f057c82d1661ae929061836857e0f4abe1`; it does not cover the later TTL, adapter, challenge-boundary, MFA-expiry or this new TOCTOU correction.
- WS1 remains IN PROGRESS / NOT COMPLETE. Staging migration rehearsal/deployment and current-source API/private-storage E2E, MFA secret provisioning, final production package/signer identity, live Google revocation and physical TEE/StrongBox acceptance, independent security assessment/retest, release signing and final physical acceptance remain open. No Render configuration/deployment, Neon migration/data write, secret provisioning, production action, storage-object mutation, merge or release signing was performed.


## 19 December 2026 — WS1–WS9 sequential execution scope and live checkpoint

- The user's latest instruction explicitly expands the active scope from WS1-only to **WS1 through WS9 in one continuous sequential pass**. This supersedes the earlier WS1-only pause.
- Preserve the ordered execution gate: WS1 → WS2 → WS3 → WS4 → WS5 → WS6 → WS7 → WS8 → WS9. Do not mark a workstream complete from source presence alone, and do not begin WS2 before WS1's required gates are satisfied.
- Current WS1 remains **IN_PROGRESS / NOT COMPLETE**; WS2–WS9 remain not started in this sequential pass. This scope change does not change any acceptance status.
- Live source checkpoint reviewed in this continuation: functional/test commit `eefcd593efe6b1bb5d5732b8545c5618c913b556`; PR head before project-control append commits was `4633fffcf8e7d7bbf4c1cdc949b725055c787eee`; PR #8 is Open / Draft / Unmerged and `main` remains `0a725c339863fe0894871da14d546380b64aba87`.
- Exact WS1 source inspection confirmed the server-issued 32-byte attestation challenge, maximum 120-second lifetime, fresh expiry comparison at atomic consumption, fail-closed verifier adapter, app/signer/boot/revocation policy checks, Owner MFA enrollment and Android client certificate-chain integration are present in the current source. This is a **source inspection only**, not compile or runtime verification.
- Main Validation #549 / run `50361723603` ended before any step ran: Android, backend SQLite/Docker, and PostgreSQL 18 each had no runner, no steps and no logs. No tests executed. Do not repeat the same runnerless workflow strategy without new runner-allocation evidence.
- Read-only external state: Neon staging branch `br-quiet-wave-bdrn6bir` and isolated WS1 restore-rehearsal branch `br-lucky-unit-bdooi73f` both report `0015_capture_policy_state`; no migration/write was applied. Render staging API and test API still use `feature/chat-ai-foundation`, auto-deploy off; the connected Render tools do not expose direct service-source/branch update.
- No PR merge, deployment, Neon migration/data write, secret provisioning/change, production action, release signing, object-storage mutation or physical-device/independent-security acceptance was performed.
- Existing permissions and user-supplied release identity remain hard boundaries. Do not invent the final application ID or signer digest, request or expose secret material in chat, or claim physical/third-party acceptance without evidence.
- Next action remains WS1-only until its current-source validation, migration rehearsal and separately gated staging/security/release acceptances are resolved; after WS1 acceptance, continue directly through WS2–WS9 in order.


## 19 December 2026 — WS1 verifier-response contract hardening and Run #551

- Read-only review covered backend/app/attestation_verifier.py, its Python regression suite, the pinned Kotlin Google verifier and integration fixtures, Docker packaging, Android KeyStore attestation generation/recovery, activation challenge issuance/consumption and the associated migration.
- Found a malformed-subprocess-response handling gap: JSON values such as arrays, scalars or null were annotated as dictionaries but not runtime-validated before .get(); a non-string security-level value could also raise TypeError during set membership. Such replies did not create a valid attestation, but could escape the adapter's intended unavailable/rejected error classification.
- Updated the Python adapter to require an actual object and exact boolean values for accepted and unavailable before examining the response; security level must be a string in the explicit TEE/StrongBox allowlist.
- Added regression coverage for JSON arrays, null, strings, wrong/missing boolean fields and non-string security levels.
- Implementation commit: 06590da2aa4482d691ecaf50870a11111c8c9810; regression-test commit and current head: fd9d0fd794269087a35bfa071c3f8b6c067aa592.
- Main Validation #551 / run 50372645868 targeted the exact test commit but all three core jobs ended before runner allocation (runner_id=0, empty runner name, zero steps and no logs). Android security-runtime and UI/Gate 3 did not execute. No tests/build ran; keep the code and tests IMPLEMENTED_UNVERIFIED.
- Last complete core pass remains Run #542 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1. Do not repeat unchanged hosted-runner retries without new runner evidence.
- WS1 stays IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED. Outstanding WS1 acceptance remains current-head test execution; isolated Neon 0015→0020 migration rehearsal; separately authorized staging-source/configuration and live API/private-storage E2E; Owner MFA secret provisioning and live acceptance; approved production package ID and real signer digest; live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release-key custody/signing and final physical acceptance.
- No staging/production deployment or configuration mutation, database migration/write, secret provisioning/change, storage-object action, merge, production action or release-signing operation was performed.


## 19 December 2026 — WS1 attestation verifier fixture correction and Run #552

- A final read-through of the adapter suite after enforcing the complete Kotlin JSON response contract exposed stale fake responses in the pre-existing success, rejected-result, revocation-unavailable and malformed-SPKI fixtures. The production Kotlin Response model serializes both boolean fields, so test doubles must include accepted and unavailable consistently.
- Corrected those fixture payloads; the deliberate malformed-response cases remain intentionally incomplete/wrong-typed so they continue to test rejection.
- Fixture correction commit and latest source/test head: 66581d33c2591c66576e661f4ad2be25c8575bc3. No production/backend source changed in this fixture-only follow-up.
- Main Validation #552 / run 50373494429 targeted that exact head and again ended before runner allocation: Android, SQLite/backend and PostgreSQL 18 jobs each had runner_id=0 and zero steps; no test/build/lint step ran. Android security-runtime was skipped. Treat the suite as IMPLEMENTED_UNVERIFIED, not passed.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. Stop unchanged hosted-runner retries until new runner-allocation evidence is available. Continue only independent WS1 work.


## 19 December 2026 — WS1 mandatory MFA and Android attestation startup gates; Main Validation #553–#554

- Reviewed production behavior after the adapter response-contract correction. Found two configuration-readiness gaps: mandatory Owner MFA could leave an existing, unenrolled Owner unable to sign in (403) and unable to enroll (503) while the API process still reported healthy; required Android Key Attestation could similarly leave production device activation unavailable when the approved release package/signing-certificate identity was not configured.
- Added validate_owner_mfa_enrollment_bootstrap(settings, mfa_enabled=...) in backend/app/config.py and called it during the FastAPI lifespan after resolving the active Owner credential. Production cannot start with mandatory MFA disabled on that credential and a missing/too-short OWNER_MFA_ENROLLMENT_SECRET; an already-enrolled Owner does not need the one-time bootstrap secret. Development with optional MFA is unaffected.
- Added validate_android_key_attestation_configuration(settings) in backend/app/config.py and called it early in lifespan. Whenever Android attestation is required (always in production), startup now requires both a nonblank package identity and a syntactically valid 32-byte SHA-256 signer digest. The code does not invent or set the final release identity; actual values remain an external approval/input.
- Added pure configuration regression tests for missing/invalid MFA enrollment secret, already-enrolled Owner, optional development MFA, missing/invalid Android package/signer identity, valid configured identity and optional development attestation.
- MFA startup gate commit: 8a31a5281deb3da028e44d143d065dccf518d632.
- Android release identity startup gate commit and latest source head: 998acc33a542bf834106da9c1a7e85984d6477e5.
- Main Validation #553 / run 50374021051 targeted the MFA startup-gate commit. Android job 155408093382, backend SQLite job 155408093742 and PostgreSQL 18 job 155408093829 all ended before runner allocation (runner_id=0, zero steps, no logs); security-runtime was skipped. No tests, build or lint executed.
- Main Validation #554 / run 50374339056 targeted exact head 998acc33a542bf834106da9c1a7e85984d6477e5. Android job 155409184734, backend PostgreSQL 155409184923 and SQLite 155409184989 all ended before runner allocation (runner_id=0, zero steps); security-runtime was skipped. No tests, build or lint executed.
- Four consecutive relevant current-head attempts #551–#554 show runner-allocation failure, not source execution. Pause identical hosted-runner retries until runner capacity recovers or an independently evidenced, approved alternative environment is available. No test is marked passed.
- WS1 remains IN_PROGRESS / NOT COMPLETE. WS2–WS9 remain NOT_STARTED. Still open are current-head executable CI, isolated Neon 0015→0020 migration rehearsal, separately authorized staging source/configuration + live API/private-storage E2E, actual MFA secret provisioning and live Owner checks, approved production package ID/signer digest, live Google revocation + physical TEE/StrongBox acceptance, independent security assessment/retest, release-key custody/signing and final physical acceptance.
- No Neon migration or SQL write, Render change/deployment, secret provisioning/change, storage-object mutation, PR merge, production action, signing-key generation/rotation or release signing occurred.


## 19 December 2026 — WS1 configuration, cryptographic and Owner-bootstrap hardening; Main Validation #555–#565

- Environment normalization: added a single trimmed/lowercased normalized_environment value and switched main.py production/development decisions to it. This closes ENV=" Production " inconsistencies that could enable production-only settings while bypassing the production startup guard or exposing development docs. Implementation 3517dce2b521a5aa75fffecfb7c7b53d024f74d8; regression tests 0feecb29c63e79499814497ddebcf34681a86f3e.
- Key material: MASTER_ENCRYPTION_KEY uses strict Base64 validation and must decode to exactly 32 bytes. Production activation HMAC pepper and HS256 JWT signing secret must each be at least 32 UTF-8 bytes. Placeholder prefixes are trimmed and compared case-insensitively. Code 686bbd9f494f753767c68933c9b34044384f5bab; placeholder hardening 75bd1261c0244afa7db5b79f78f0298d0aa051df. No actual secret was provisioned or changed.
- Owner bootstrap validation: plaintext bootstrap cannot use replace-with placeholders and must be at least 12 characters in production. A supplied pre-hashed credential must be valid Argon2id v19 with minimum time=3, memory=65536 KiB, parallelism=2, salt=16 bytes, hash=32 bytes. Existing Owner database credentials are not rewritten. Commits a3b0208670b835faeaa59bdb31e520b38a3e1895, c911cb905af37cd393c36e07bfb90db8b8eb453a, 4df79ef45d5f0512eb32b814f340195b774da025 and 13950629f31b133a66ebfe22fdbdcbb2126cbe53.
- Argon2 failure handling: verify_owner_secret catches VerificationError and InvalidHashError and fails closed as an invalid credential. Regression test added to backend/tests/test_api_and_crypto.py. Commit da963b053d3d29b72fedfd853767430f94a5cb9f.
- Android app identity: required attestation package/application ID must use dot-separated identifier segments; malformed IDs fail production startup. Added invalid/valid com.foliovault.app tests, corrected regex escaping and refined the one-segment invalid fixture. Commits c911cb905af37cd393c36e07bfb90db8b8eb453a, 4df79ef45d5f0512eb32b814f340195b774da025 and ca56dafd75758172d054a54d436311e58d94d274. The actual production package/signer identity is not yet supplied or approved.
- Main Validation #561 / run 50376058710 targeted c911cb905af37cd393c36e07bfb90db8b8eb453a; #562 / 50376172296 targeted 4df79ef45d5f0512eb32b814f340195b774da025; #563 / 50376273869 targeted da963b053d3d29b72fedfd853767430f94a5cb9f; #564 / 50376511001 targeted 13950629f31b133a66ebfe22fdbdcbb2126cbe53; #565 / 50376791118 targeted ca56dafd75758172d054a54d436311e58d94d274.
- Exact validation: runs #561–#565 ended before execution. Android, backend SQLite/Docker and PostgreSQL 18 jobs had runner_id=0, empty runner names and zero steps; Android security-runtime was skipped. No compileall, pytest, Android build/lint/instrumentation, Docker smoke or migration steps ran. This is runner allocation failure, not a test failure and not a test pass. All changes remain IMPLEMENTED_UNVERIFIED.
- Last complete core pass remains #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1; it does not validate any change listed here.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. Still required: exact-head executable Android/backend/SQLite/PostgreSQL/Docker CI; isolated Neon 0015→0020 migration rehearsal; separately authorized staging source/configuration and current-source API/private-storage E2E; real Owner MFA secret from approved secret store and live Owner acceptance; approved final production package ID and signer digest; live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release-key custody/signing and final physical-device acceptance.
- No database migration/SQL write, Render change/deployment, secret provisioning/change, storage-object mutation, PR merge, production action, signing-key generation/rotation or release signing occurred.


## 19 December 2026 — WS1 environment allowlist, device-auth freshness and Unicode MFA hardening; Main Validation #566–#571

- Environment allowlist: Settings.ENV is now stripped/lowercased and restricted to exactly development, test or production at Pydantic settings construction. Previously an unknown value such as staging, prod or a typo could silently select a partially configured mode in some startup/configuration policy branches. Implementation commit c4426f03543a3a1e3806ea4d59c60ed6b6d697f8. A test-fixture correction finalized the invalid-label sample as a quoted string in e5d2c6fb9c7b7760bd64fbf97218da2927f5ac6a.
- Device proof-of-possession time-of-check/time-of-use: a request's timestamp, JWT expiry and Owner-approved grant window were checked before device policy lock/row lock and ECDSA verification. A request delayed by those operations could otherwise continue to nonce consumption after its freshness/authorization window expired. Added enforce_device_request_freshness and call it with a new UTC clock reading immediately after signature validation and immediately before atomic nonce consumption. The nonce expiry/created time, device last_seen_at and bounded nonce cleanup now use that same authorization-time timestamp. Added regression cases for valid requests, timestamp-window expiry, JWT expiry and approved grant expiry. Commit f9a83226ed1fdf2640e054518342f9d7643c8dfe.
- Unicode Owner MFA bootstrap: Python's string form of hmac.compare_digest rejects non-ASCII strings. A configured 32+ character Unicode MFA bootstrap secret could therefore pass startup configuration but fail enrollment with a server error. The comparison now uses UTF-8 byte sequences. The Owner MFA integration test now exercises a 32-character non-ASCII secret. Source commit d897bcfd66b2f1cab6ba024a176d782412370379; corrected test fixture and exact current test head 784a90f1c57836ccd0611b2ce55719081e49e1ab.
- Main Validation #566 / run 50445595741 targeted source c4426f03543a3a1e3806ea4d59c60ed6b6d697f8; #567 / 50445676117 targeted de9d985ab007cead6ebfeaceeec14123e96016a3; #568 / 50445717399 targeted e5d2c6fb9c7b7760bd64fbf97218da2927f5ac6a; #569 / 50445864078 targeted f9a83226ed1fdf2640e054518342f9d7643c8dfe; #570 / 50445976158 targeted d897bcfd66b2f1cab6ba024a176d782412370379; #571 / 50446006461 targeted exact current source/test head 784a90f1c57836ccd0611b2ce55719081e49e1ab.
- Validation evidence: all six runs #566–#571 ended before runner allocation. For #571, Android, backend SQLite/Docker and PostgreSQL 18 jobs each had runner_id=0, an empty runner name and zero executed steps; Android security-runtime was skipped. No code compilation, lint, test, migration, Android build or Docker smoke executed. No source change in this section is VERIFIED. These failures are GitHub runner allocation failures, not source failures or passes.
- Last complete core validation remains Main Validation #542 / 50339206222 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1; it does not validate any change recorded here.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. Required evidence still includes executable exact-head Android/backend/SQLite/PostgreSQL/Docker verification, isolated Neon 0015→0020 migration rehearsal, separately authorized staging source/configuration and current-source API/private-storage E2E, Owner MFA secret in the approved secret store and live enrollment/session/recovery acceptance, actual approved production package/signer identity, live Google revocation plus physical TEE/StrongBox, independent security assessment/retest, and release-key custody/signing and physical acceptance.
- No DB migration/SQL write, Render or Neon mutation, deployment, secret provisioning/change, storage-object action, PR merge, production operation, key generation/rotation or release signing occurred.



## 19 December 2026 — WS1 encrypted Owner MFA integrity and corruption handling; Main Validation #572–#573

- Re-reviewed the Owner TOTP encryption/decryption path. decrypt_totp_secret previously relied on permissive urlsafe_b64decode, did not convert AES-GCM InvalidTag into a safe typed failure, and did not verify the decrypted authenticator secret was exactly the expected 20 bytes. Corrupt stored MFA state could therefore reach a generic unhandled exception in Owner enrollment, confirmation or login.
- Hardened backend/app/mfa.py: strict URL-safe Base64 validation; minimum nonce/tag payload length; AES-GCM tag failure normalized to ValueError; decrypted TOTP secret must be exactly 20 bytes. No ciphertext, secret or key is logged.
- Owner MFA enrollment now detects an unreadable pending (not yet enabled) setup secret, records an audit event and creates a fresh 15-minute pending secret only after the Owner passphrase and independent enrollment bootstrap secret were revalidated. This is safe because MFA has not yet been enabled.
- Owner MFA confirmation and login fail closed with a generic 503 OWNER_MFA_CONFIGURATION_INVALID response and an audit event when an enabled/pending encrypted authenticator secret cannot be decrypted. No session is issued, and an enabled MFA state is never silently reset or bypassed.
- Added backend/tests/test_mfa.py coverage for authenticated round-trip, malformed/truncated Base64, wrong master key/AES-GCM authentication failure and invalid decrypted secret length. Added an API integration regression that corrupts pending setup ciphertext, verifies safe re-enrollment with a new secret, verifies corrupt confirmation returns 503, restores the valid ciphertext and confirms MFA, then corrupts enabled MFA state and verifies login returns 503.
- Implementation commit: 87b34ab182b57f5c683ca195f7167b468bd94951. Unit and route regression tests/current source head: 02c0df72df87eaeb0ad02e013358195faac5ad4c.
- Main Validation #572 / run 50446360826 targeted the implementation commit. Main Validation #573 / run 50446437738 targeted exact source/test head 02c0df72df87eaeb0ad02e013358195faac5ad4c. For #573, Android job 155654453505, backend SQLite/Docker job 155654453725 and PostgreSQL 18 job 155654453783 each had runner_id=0, empty runner name and zero steps; Android security-runtime job 155654455191 was skipped. No compile, tests, lint, Android build, migration or Docker smoke ran.
- These are runner-allocation failures, not source test failures or passes. All current changes remain IMPLEMENTED_UNVERIFIED. The last complete core validation is Main Validation #542 on older source 0b73e0f057c82d1661ae929061836857e0f4abe1.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. External acceptance remains open for exact-head executable CI, isolated Neon migration rehearsal, separately authorized staging/live API/private-storage E2E, real Owner MFA secret provisioning and live acceptance, approved final Android package/signer identity, Google revocation and physical TEE/StrongBox validation, independent security assessment/retest, and release-key custody/signing plus physical acceptance.
- No Render/Neon mutation, migration/SQL write, secret provisioning/change, storage-object operation, deployment, PR merge, production action, key generation/rotation or release signing occurred.



## 19 December 2026 — local isolated checks for WS1 pure security helpers

- The exact read-back contents of backend/app/mfa.py and backend/tests/test_mfa.py at source/test head 02c0df72df87eaeb0ad02e013358195faac5ad4c were copied into a temporary isolated harness and run with Python 3.13.5, pytest 9.0.2 and cryptography 46.0.4. Result: 7 focused tests passed. Cases cover encryption/decryption round-trip, malformed/truncated ciphertext, wrong-key AES-GCM authentication failure and decrypted secret length.
- The exact read-back enforce_device_request_freshness helper was separately exercised in an isolated temporary harness with five boundary tests; all 5 passed. Cases cover timestamp boundary, stale timestamp, JWT expiry, grant expiry and naive-datetime UTC normalization.
- These focused local tests are not the project's full backend suite, are not the pinned Python 3.11 CI environment, do not execute the FastAPI route/database integration tests and do not validate Android, PostgreSQL concurrency, Docker, migration or deployment behavior. Keep the affected WS1 tasks IMPLEMENTED_UNVERIFIED until exact-head CI and external acceptance gates pass.

## 19 December 2026 — attestation verifier output hardening and WS1 bot-protection blocker; Main Validation #574

- Source review found that subprocess.run with text=True and captured output decodes stdout and stderr before returning. Invalid UTF-8 could therefore raise UnicodeDecodeError outside the previous timeout/OSError handling and escape the intended verifier-unavailable classification as an API 500.
- Added a UnicodeError handler mapping malformed child-process text output to AndroidAttestationUnavailable. Added test_attestation_non_utf8_verifier_output_fails_closed in backend/tests/test_attestation_verifier.py.
- Source/test commit: 1f6c3cabfb2228d2fe4fc4c4de787c4c820502f7.
- Exact-readback copies of the adapter and test module were executed in an isolated harness with a minimal test-only Settings stub: 17 passed, Python 3.13.5 / pytest 9.0.2. This is focused local evidence, not full pinned Python 3.11 CI or the real Kotlin verifier.
- Main Validation #574 / run 50447299837 targeted that exact source/test head. Android job 155657201412, SQLite/Docker job 155657201167 and PostgreSQL 18 job 155657201382 all had runner_id=0, empty runner name and zero steps. Android security-runtime job 155657202809 was skipped. No build, lint, tests, migration or Docker smoke executed.
- Runs #566–#574 are nine consecutive pre-runner allocation failures. No code from this sequence is VERIFIED. Stop unchanged hosted-runner retries pending real runner availability or another approved execution environment.

### Additional WS1 external blocker — managed bot and automated-abuse protection

- The approved security requirements addendum, Section 4, requires layered risk-based bot controls including credential-stuffing detection, suspicious automation signals, progressive challenges and managed bot management/CAPTCHA where warranted. Its remaining-work section says managed server-verified bot/challenge integration for Owner login and Recipient activation, including Android client integration, is outstanding; a client-only CAPTCHA or bare server nonce is insufficient.
- Current backend has route-level SlowAPI limits but no managed provider-backed server verification or Android challenge flow. SECURITY.md documents that in-memory SlowAPI counters reset on Render cold starts; this is not equivalent to durable managed bot/risk controls.
- Provider selection is not approved, and privacy, retention, region, user-audience eligibility and cost terms have not been authorized. No provider, key or external data flow was invented or provisioned.
- Added FV-BOT-001 as BLOCKED. It requires an explicit provider and data-handling decision before server verification, Android integration, abuse tests and live staging acceptance. Do not silently choose a provider or weaken the requirement.

- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. Other open WS1 gates include exact-head executable CI; isolated Neon 0015→0020 migration rehearsal; separately authorized staging-source/config and live API/private-storage E2E; Owner MFA secret provisioning and live acceptance; approved production package/signer identity; live Google revocation and physical TEE/StrongBox acceptance; independent security assessment/retest; release-key custody/signing and final physical acceptance.
- No Render/Neon mutation, migration/SQL write, secret provisioning/change, storage operation, deployment, merge, production action, key generation or release signing occurred.


## 19 December 2026 — sensitive API response cache-control hardening; Main Validation #575

- Added HTTP middleware in backend/app/main.py that applies Cache-Control: no-store, no-cache, must-revalidate, max-age=0; Pragma: no-cache; and Expires: 0 to all /api/v1/* responses. This covers Owner login/session tokens, MFA enrollment TOTP seeds, MFA confirmation one-time recovery codes, rotation responses and protected document/API data, including error responses. It does not alter non-API health/docs responses.
- Extended the Owner MFA integration test to assert no-store on MFA-required login denial, enrollment, confirmation, session login, credential rotation and recovery-code login responses.
- Source + integration-test commit: d3153b3f11955699c44f26ec9538c34d488dd676.
- Isolated test harness mirrored the middleware behavior with FastAPI 0.128.2 / Starlette 0.50.0 / httpx 0.28.1 on Python 3.13.5. Result: 2 passed: sensitive /api/v1/* responses receive all three headers; non-API /health responses remain unmodified. This is limited middleware evidence, not project application CI.
- Main Validation #575 / run 50447750232 targeted exact source/test head d3153b3f11955699c44f26ec9538c34d488dd676. Android job 155658647061, SQLite/Docker job 155658647341 and PostgreSQL 18 job 155658647381 each failed before runner allocation (runner_id=0, zero steps); Android security-runtime job 155658649109 was skipped. No project compilation, test, lint, Docker or migration step ran.
- Runs #566–#575 are ten consecutive runner-allocation failures. This is infrastructure failure, not evidence of source pass/failure. All current changes remain IMPLEMENTED_UNVERIFIED pending full exact-head validation.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. Existing external blockers, including the managed bot protection provider/data-handling decision (FV-BOT-001), staging and migration authorization, real Owner MFA secret provisioning, final app identity, physical TEE/StrongBox, live revocation, independent assessment and release signing, remain open.
- No Render/Neon change, deployment, migration/SQL write, secret operation, storage action, PR merge, production action or release signing occurred.



## 19 December 2026 — bounded Argon2 verification policy for stored Owner credentials; Main Validation #576–#577

- Found a resource-amplification risk at the stored Owner credential boundary: PasswordHasher.verify uses the Argon2 parameters embedded in the database hash. A malformed or altered Owner password-hash field with an excessive memory/time/parallelism value could therefore request far more memory/CPU than the application's fixed PasswordHasher settings before the credential was rejected.
- Added shared owner_secret_hash_meets_policy in backend/app/crypto.py and require it before any stored Owner hash verification. Only Argon2id v19 hashes with time_cost 3-4, memory_cost exactly 65,536 KiB, parallelism exactly 2, salt length 16-32 bytes, hash length 32-64 bytes and encoded length <=256 are accepted for verification. Any unsupported or malformed encoding returns false before the KDF runs.
- Reused the same policy for the initial OWNER_BOOTSTRAP_SECRET_HASH to avoid accepting a hash at startup which later login would reject or which exceeded the intended KDF resource budget. Plaintext bootstrap and existing password hash migration behavior are unchanged.
- Added tests for the application-generated hash, memory-cost increase, encoded hash length, time-cost increase, parallelism increase, Argon2i type, old version, and a guard proving PasswordHasher.verify is not called for an out-of-policy hash. Updated the existing VerificationError test to pass a valid policy-compliant hash so it exercises the intended fail-closed exception path. Added bootstrap rejection for excessive memory-cost hash.
- Implementation commit: bfb1eb246767d362dc6a62b52d0f639697af9c20. Additional parameter regression tests/current source head: 9a3e2344da947a35eb9cf7937055ba218d8da60b.
- Isolated exact-readback helper harness: **7 passed** (Python 3.13.5 / pytest 9.0.2). It checks the current hash policy, valid password verify, oversized memory, unsupported Argon2i/v16, excessive time and parallelism, and maximum encoded hash length. This is pure-helper evidence, not full project tests or the pinned Python 3.11 CI.
- Main Validation #576 / run 50448005866 targeted source bfb1eb246767d362dc6a62b52d0f639697af9c20. Main Validation #577 / run 50448072439 targeted exact source/test head 9a3e2344da947a35eb9cf7937055ba218d8da60b. Both ended before runner allocation: Android, SQLite/Docker and PostgreSQL 18 each runner_id=0 and zero steps; Android security-runtime was skipped. No build, test, lint, Docker or migration command executed.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. No source change in this record is VERIFIED. All staging, secret, bot-provider, app identity, physical TEE/StrongBox, Google revocation, independent assessment, release-signing and final device-acceptance gates remain open.
- No Render/Neon mutation, database migration/SQL write, secret provisioning/change, storage action, deployment, merge, production action, key generation or release signing occurred.



## 19 December 2026 — Owner MFA session migration and bounded unauthenticated attestation bodies; Main Validation #579–#583

- Mandatory MFA migration: require_owner_session now checks the current mandatory-MFA policy and denies a pre-existing passphrase-only Owner session with 403 OWNER_MFA_SETUP_REQUIRED while the credential remains unenrolled. On successful first MFA confirmation, all prior active sessions belonging to that Owner credential are revoked in the same transaction which enables MFA and persists recovery codes; audit event OWNER_MFA_ENABLED_SESSIONS_REVOKED records the affected count. A correct password blocked due to setup now emits OWNER_MFA_SETUP_REQUIRED. Regression test test_pre_mfa_owner_sessions_are_blocked_and_revoked_when_mfa_is_enabled covers legacy session creation, policy activation, blocked access, successful enrollment, confirmation and subsequent 401 OWNER_SESSION_REVOKED. Source/test commits: 906b6d3866357d214d051af89c0a39853b6ac2ef, 999ddd22fc083e8381cbdf86c73ccb9cd614ef8c, e42ef85aba45eb5150aa0cb98d5c663a076a82f7.
- Attestation raw-body resource boundary: FastAPI previously parsed activation JSON before enforcing certificate-chain field bounds. OwnerUploadBodyLimitMiddleware now checks both Content-Length and streamed/chunked bytes before FastAPI parsing. /api/v1/activate is capped at 256 KiB; /api/v1/activate/challenge at 8 KiB. At most eight attestation/challenge bodies are buffered concurrently, with bounded receive deadlines and structured 413/408/503 errors. Existing 20 MiB PDF upload behavior and one-at-a-time upload slot remain unchanged.
- ActivateRequest.attestation_certificate_chain_b64 is limited to at most eight strings, each 1–20,000 characters, providing a second Pydantic boundary after raw-body checks.
- Added API test test_activation_and_challenge_body_limits_apply_before_json_parsing and standalone ASGI tests in backend/tests/test_request_body_limits.py for chunked overflow, Content-Length overflow and normal bounded body replay.
- Middleware-generated rejection responses now also include Cache-Control no-store/no-cache/must-revalidate/max-age=0, Pragma no-cache, Expires 0 and X-Content-Type-Options nosniff. This is needed because a rejection generated outside FastAPI middleware would otherwise skip the central API cache policy.
- Source commits: body bounds 6bdfc80c90bca2b7442c3fe1d64df4d81ec0ec7c; final no-store rejection response commit c0e57a9c5307b6c51d41d8ad19091e065283a0bf.
- Main Validation #582 / run 50448992999 targeted body-bounds source 6bdfc80c90bca2b7442c3fe1d64df4d81ec0ec7c; #583 / run 50449174153 targeted exact head c0e57a9c5307b6c51d41d8ad19091e065283a0bf. Both ended before runner allocation: Android, SQLite/Docker and PostgreSQL18 jobs had runner_id=0 and zero steps; Android security-runtime was skipped. No compile, lint, pytest, Docker or migration command ran.
- Runs #566–#583 are eighteen consecutive runner-allocation failures. They are infrastructure failures, not source test failures or passes. Body-limit tests and final no-store rejection patch remain IMPLEMENTED_UNVERIFIED. Last complete project CI pass remains #542 on older source.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. FV-BOT-001 is BLOCKED pending explicit provider/data-handling approval. Other WS1 external gates remain current-head CI, isolated Neon migration rehearsal, authorized staging/live API-private-storage E2E, approved/provisioned Owner MFA secret and live acceptance, approved production package/signer identity, Google revocation/physical TEE-StrongBox, independent security assessment/retest and release signing/final physical acceptance.
- No Render/Neon mutation, migration/SQL write, secret operation, storage change, deployment, PR merge, production operation or release signing occurred.



## 19 December 2026 — Owner authentication body limits

- Extended the existing ASGI pre-parse body boundary to protect Owner authentication endpoints: login, MFA enrollment, MFA confirmation, credential rotation, logout and revoke-sessions are each capped at 8 KiB before FastAPI JSON parsing.
- Owner auth request buffers are limited to 16 concurrent requests, use a 10-second total read deadline and 5-second receive interval, and reject oversized/slow/busy requests with structured 413/408/503 responses. These rejection responses include no-store/no-cache and nosniff headers.
- Added ASGI unit cases for Content-Length overflow and chunked overflow before downstream handling, plus an API integration check against Owner login.
- Current application/test head: 3d98f7130e301b73b19db658df9df4457674f474.
- Main Validation #584 / run 50449800090 targets exact head 3d98f7130e301b73b19db658df9df4457674f474; status completed, conclusion failure. backend / backend-postgres: runner_id=0, steps=0, conclusion=failure; android / android: runner_id=0, steps=0, conclusion=failure; backend / backend: runner_id=0, steps=0, conclusion=failure; android-security-runtime: runner_id=null, steps=0, conclusion=skipped.
- WS1 remains IN_PROGRESS / NOT COMPLETE. These changes remain IMPLEMENTED_UNVERIFIED until actual project backend CI, Android validation and all external acceptance gates pass.



## 19 December 2026 — Owner-auth capacity classification correction; Main Validation #585

- Source review found that the shared body-limit semaphore timeout returned ATTESTATION_BUSY for Owner-auth paths because the prior error code expression distinguished only PDF upload from every other limited path.
- The middleware now assigns an explicit busy_code per request family: UPLOAD_BUSY for Owner PDF upload, ATTESTATION_BUSY for activation/challenge, and OWNER_AUTH_BUSY for Owner login/MFA/session/rotation endpoints. The shared queue/full response stays 503 with a generic retry message.
- Added test_owner_auth_slot_saturation_returns_owner_auth_busy using a deterministic test semaphore that immediately times out. Updated middleware docstring to include auth as well as upload and attestation.
- Source and regression test commit: f2e49a0bb28c49c2eeabc1514bdcad11971a0143.
- Main Validation #585 / run 50451218269 targeted exact current application/test head. Android job 155666013219, backend SQLite/Docker job 155666013263 and PostgreSQL18 job 155666013270 each had runner_id=0, empty runner name and zero steps. Android security-runtime 155666013331 was skipped. No compile/test/lint/migration/Docker step ran.
- Main Validation #584 / 50449800090 on preceding Owner-auth body-limit commit 3d98f7130e301b73b19db658df9df4457674f474 had the same zero-runner/no-step failure. Runs #566–#585 are twenty consecutive runner-allocation failures. These are infrastructure failures, not source test failures or passes.
- Latest current app/test code remains IMPLEMENTED_UNVERIFIED. Last full project CI pass is #542 on older source. WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.
- No DB write/migration, Render/Neon mutation, secret operation, storage action, deployment, merge, production action or release signing occurred.



## 19 December 2026 — read-only production/staging lineage and deployment reconciliation

### Neon production — migration blocker

- Project foliovault (cool-mouse-92330544), primary branch br-mute-moon-bd1hilky, database neondb, returns Alembic revision 0005_device_access_expiry.
- That revision is from the old feature/multi-recipient-grants migration history (down_revision=0004_access_events) and does not exist in the current WS1 branch. Current WS1 source instead has 0005_document_preparation (down_revision=0004_renewal_approval_notifications). This is a genuinely divergent revision graph, not merely an old stamp.
- Read-only row counts on production: recipient_grants 9, documents 6, activation_codes 8, device_bindings 6, auth_challenges 8, used_request_nonces 47, owner_credentials 1, owner_sessions 25.
- Current backend/Dockerfile CMD invokes alembic upgrade head before Uvicorn. Therefore a deploy of the current source to this DB would attempt to load/upgrade a revision graph that cannot resolve the live 0005_device_access_expiry stamp; even after a separately reviewed graph bridge, current 0016_schema_bridge intentionally refuses any non-empty legacy identity/security-state tables until an explicit reviewed mapping is supplied.
- 0016_schema_bridge is forward-only and its guard exists to prevent guessing how legacy grants/identities/chat/ban state map to the current document identity. It must not be bypassed or weakened to make deploy proceed. 0019_owner_mfa also revokes all pre-existing Owner sessions during upgrade, so production session effects require an explicit maintenance plan.
- No production migration, SQL write, deployment, or configuration change was made. FV-PROD-MIGRATION-001 is BLOCKED.

### Neon staging and restore rehearsal — candidate, not completed

- Project foliovault-staging (calm-wind-67639945), primary branch br-quiet-wave-bdrn6bir, database foliovault, returns revision 0015_capture_policy_state.
- The old staging branch feature/chat-ai-foundation has an alternative 0015_capture_policy_state whose parent is 0014_folder_renewal and whose key_fingerprint field was length 64; current WS1 source uses the same revision ID but parent 0014_storage_quota_lock and 32-character fingerprints. This is the exact lineage divergence 0016_schema_bridge documents and is designed to reconcile only when its data-safety guard permits.
- Read-only guarded-table counts on staging default and restore branch br-lucky-unit-bdooi73f are all zero: recipient_grants, documents, activation_codes, device_bindings, auth_challenges, used_request_nonces, renewal_requests, chat tables, device_policy_states and capture_policy_states. Required core tables, including folders, owner credential/session tables and chat tables, are present.
- Restore branch ws1-restore-rehearsal-20261218 is Ready and reports restore from snapshot snap-tiny-moon-bd2hs1kh; this metadata alone is not evidence that any migration was executed.
- These branches are technically promising candidates for an explicitly approved isolated migration rehearsal, but no migration/DDL/write was run and none is marked passed. FV-STAGING-MIGRATION-001 remains BLOCKED pending authorization and a complete before/after migration/test plan.

### Render service lineage and build access

- Render production service foliovault-api (srv-dc5v9ek9v7es73c57of0) remains on feature/multi-recipient-grants with auto-deploy off. Its last successful Live deployment is commit 0da2b19364e85956e230f9cfe9d71f9098cf4ba5. The Dec18 build attempt at commit ed097aba2decf012d02f3823c6337d8df5b29bd1 failed before build: build logs show Render attempted to clone https://github.com/SH55052/foliovault-backend and then returned fatal: could not read Username for https://github.com: terminal prompts disabled. Render service detail separately reports canonical shadman122008/foliovault-backend, so exact Git deployment credential/source mapping must be reconciled before any release deploy.
- The two Render staging services remain on feature/chat-ai-foundation, both manual deploy / auto-deploy off. Their last successful deploys are from Dec2/Nov30 source commits; these are not the WS1 branch.
- Service-local env-key name inventories do not list OWNER_MFA_REQUIRED, OWNER_MFA_ENROLLMENT_SECRET, ANDROID_KEY_ATTESTATION_REQUIRED, ANDROID_KEY_ATTESTATION_PACKAGE_NAME or ANDROID_KEY_ATTESTATION_SIGNER_SHA256. The inventory omits linked environment-group variables, therefore actual effective runtime settings are not established. No environment values were retrieved.
- No Render setting, service branch, deploy, secret or credential was changed. FV-RENDER-REPO-001 and FV-RENDER-STAGING-001 remain BLOCKED.

### Current decision boundary

- Keep PR #8 Open / Draft / Unmerged.
- Do not deploy current source to production or staging yet; the live migration graph and data guard require a reviewed forward-only migration/data-reconciliation plan, and Render source credentials/branch need reconciliation.
- Do not weaken migration guard, run DDL, modify any database, update Render settings, read/change secrets or provision a third-party bot provider without explicit approval.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED.



## 19 December 2026 — legacy RecipientGrant data-preservation mapping assessment (read-only)

- Old production schema: recipient_grants is a first-class table with document_id, recipient_label, is_revoked, revoked_at and created_at; ActivationCode and DeviceBinding reference grant_id; the old unique live-binding constraint is one active binding per grant.
- Current WS1 ORM no longer maps RecipientGrant. Current Document stores one recipient_label, and DeviceBinding now has a unique partial index allowing one live binding per document. This represents a different grant cardinality/identity model.
- Aggregate-only production query: 9 RecipientGrant rows over 6 documents; maximum 2 grants per document; 6 grant rows belong to documents with multiple grants. All 9 grants currently have is_revoked=false. DeviceBinding has 6 rows over 6 documents (4 active, 2 revoked), maximum one per document. ActivationCode has 8 rows (6 consumed, 2 invalidated; all expired at query time); AuthChallenge has 8 rows, all used and expired; used_request_nonces has 47 rows. OwnerSession has 25 rows, 10 revoked and all 25 expired at query time.
- This proves that a one-row-per-Document recipient_label cannot represent all existing RecipientGrant identities without a separate compatibility/archive representation or a deliberately approved product/data policy. Simply dropping grant_id or keeping the table while ignoring it is not enough to establish equivalent access, revocation, activation-code and chat semantics.
- A reviewed migration design must define how every legacy recipient label/grant ID remains auditable; how activation_codes and DeviceBindings retain original grant ownership; how current one-active-per-document access is decided when two legacy grants exist; how chat conversation/moderation ownership and renewal history map; and how revoked/expired grants and nonces remain non-authorizing.
- No actual row contents, key material, session token hashes or secrets were queried. Only column/index metadata and aggregate counts were read. No SQL writes/DDL/migration executed.
- Added FV-LEGACY-GRANT-MAP-001 as BLOCKED. Do not convert, discard, merge, or silently supersede recipient grants until the data/identity mapping is reviewed and explicitly approved.



## 19 December 2026 — regression coverage for non-empty legacy migration guards; Main Validation #586

- Added parameterized SQLite migration regression coverage to backend/tests/test_migration_0016_reconciliation.py for populated legacy tables: recipient_grants, documents, activation_codes, device_bindings, auth_challenges and used_request_nonces.
- Each case inserts one synthetic legacy row into an isolated in-memory fixture, expects 0016_schema_bridge to abort with the table name/count, and verifies the migration performed no schema DDL before refusal. It also verifies legacy recipient_grants remains present. No live data is used.
- Test commit: 17e7f928d93fc9bd6ef11b32f5a16dc9f85d8ac6.
- Main Validation #586 / run 50452543883 targeted exact app/test head 17e7f928d93fc9bd6ef11b32f5a16dc9f85d8ac6. Android job 155673743046, backend PostgreSQL job 155673743391 and backend SQLite/Docker job 155673743524 each completed failure before runner allocation: runner_id=0, no steps. Android security-runtime 155673744113 skipped. No source test, build, lint, migration or Docker step executed.
- Runs #566–#586 are twenty-one consecutive runner-allocation failures; this is infrastructure failure, not a test failure/pass. New migration guard cases remain IMPLEMENTED_UNVERIFIED until execution in actual project CI.
- The production migration/data lineage is independently BLOCKED: production is on the missing 0005_device_access_expiry graph and has 9 active legacy recipient grants over 6 documents. Current source model has no RecipientGrant entity, so mapping needs explicit review before migration.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. No database DDL/SQL write/migration, Render change/deploy, secret/storage operation, PR merge, production operation or release signing occurred.



## 19 December 2026 — SECURITY.md threat-model correction

- Source review found SECURITY.md still stated a 2-hour Owner session TTL, while current Owner login code enforces exactly 24 hours. Corrected it to 24 hours.
- Updated Owner controls to reflect bounded Argon2id v19 verification, conditional mandatory MFA/TOTP/recovery codes, AES-GCM encrypted TOTP secret, old-session revocation at MFA enablement, and fail-closed enabled-MFA behavior.
- Corrected the current data-model description: one Owner-supplied recipient_label per Document and at most one active DeviceBinding per document. Added explicit warning that old production/staging schemas with RecipientGrant/grant_id state are not migrated and require a reviewed, lossless compatibility mapping before populated legacy state is changed.
- Clarified that SlowAPI in-memory route throttles reset on Render cold starts, are not managed bot/challenge verification or durable account-level anti-abuse controls, and no managed provider has been configured.
- Added current API no-store and pre-JSON request-body limit controls, while stating source-level disclosure is not current-head CI, deployed runtime configuration or independent assessment.
- SECURITY.md update commit: f3bec2c2e3ded339da260bd51c2165fe09dc7a3f.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. Application/test source head remains 17e7f928d93fc9bd6ef11b32f5a16dc9f85d8ac6; Main Validation #586 on that source had zero-runner jobs and no steps.



## 19 December 2026 — Android Key Attestation lifecycle instrumentation and production App ID blocker

- Added androidKeystoreAttestationBindsTheServerChallengeAndPreservesIdentity to app/src/androidTest/java/com/example/FolioVaultCryptographyInstrumentedTest.kt. It creates a unique Android Keystore alias and random 32-byte challenge; verifies the X.509 Android Key Attestation extension contains the exact challenge; recovers the same chain, SPKI and fingerprint; signs/verifies a request payload; and ensures a second attestation request cannot replace an existing alias.
- Physical Android devices must report TEE or StrongBox. Emulator-only unsupported attestation is accepted only as fail-closed cleanup, not as hardware-backed acceptance.
- Commits: d4e1de7fecc3b8253fc36b5dfa4d4f42adafd39f; 1406c123e0b01e9179bf1e950bd04dae4c232a96; 7b80924cd228f9f225703691b2817087ffaff6a7; current head a2a819d8eb13c3708c3e1d61476c7f4fd5fc46d1.
- Main Validation #587–#590 all targeted these successive app/test commits. Every Android, SQLite/Docker and PostgreSQL job had runner_id=0 and zero steps; Android security-runtime was skipped. No compilation or test ran. These are runner-allocation failures, not code test failures or passes.
- Current Gradle applicationId is com.aistudio.foliovault.x7m4k9, namespace com.example, versionCode 1, versionName 1.0. The earlier com.foliovault.app value is syntax-test fixture only; no approved production app package/Play Console identity is established.
- Release signing config refers to my-upload-key.jks and STORE_PASSWORD/KEY_PASSWORD; no key or secret was read. Backend attestation remains fail-closed until exact product package and 32-byte signer SHA-256 are established.
- FV-APP-IDENTITY-001 is BLOCKED; FV-APP-ID-VALIDATION-001 records syntax validation only. WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. No signing, secrets, DB writes/migration, deployment or merge occurred.



## 19 December 2026 — Android attestation DER-field and leaf-key binding regression hardening; Main Validation #591–#594

- Replaced the weak raw-byte substring check for the Android Key Attestation challenge with a strict DER parser in app/src/androidTest/java/com/example/FolioVaultCryptographyInstrumentedTest.kt. It unwraps the X.509 extension outer OCTET STRING, parses the KeyDescription SEQUENCE, checks the four preceding field tags/order and extracts the fifth attestationChallenge OCTET STRING. The extracted challenge must be exactly 32 bytes and byte-for-byte equal the server-issued challenge.
- Added a negative fixture where the expected challenge bytes occur only inside the following uniqueId OCTET STRING while the actual challenge field contains different bytes. The legacy substring check would incorrectly accept this certificate fixture; the structured field parser rejects it.
- Parses the second KeyDescription ENUMERATED field, attestationSecurityLevel. Physical devices must report TEE (1) or StrongBox (2). On API 31+, the certificate security level must also agree with Android Keystore KeyInfo.securityLevel. On older releases, KeyInfo exposes only the hardware/software boolean, so the certificate's signed security-level field is the precise TEE-versus-StrongBox evidence.
- Added checks that the leaf X.509 public key SPKI exactly matches the public SPKI returned for the Android Keystore signing key; existing tests cover recovery of the identical chain/fingerprint, actual signing and refusal to overwrite an established alias.
- Parser rejects truncated/non-canonical DER lengths, invalid wrappers, wrong sequence/field tags, unexpected ordering and a non-32-byte challenge.
- Source/test commits: DER parser and test 964a8f392756d38c5e53faa9a072319bbd8be5cf; security-level and decoy fixture 715a0bd2de14dddc170f7146d3504779885522e0; extension-order correction bcd13c5094240e394e0f81bab7e22ba6fda37d8a; leaf-SPKI binding and exact app/test head 8c460ff2a752c3bcb0c0917715ab90444256e669.
- Ran a standalone copied-source Kotlin DER parser harness with Kotlin compiler 1.9.0 / OpenJDK 21.0.12. Result: 6 checks passed (exact challenge extraction, uniqueId decoy rejection, software/TEE/StrongBox enumeration parsing, truncated length rejection, wrong field-tag rejection and non-canonical DER length rejection). This is not Android instrumentation or a full app compile.
- Main Validation #592 / run 50455500271 targeted 715a0bd2de14dddc170f7146d3504779885522e0; #593 / 50455658190 targeted bcd13c5094240e394e0f81bab7e22ba6fda37d8a; #594 / 50455767570 targeted exact source/test head 8c460ff2a752c3bcb0c0917715ab90444256e669. Each ended before runner allocation: Android, backend SQLite/Docker and PostgreSQL18 jobs each runner_id=0 / zero steps; Android security-runtime was skipped. No Gradle compile or instrumentation ran.
- Runs #566–#594 are 29 consecutive runner-allocation failures. These are infrastructure failures, not source test failures or passes. All new Android test code remains IMPLEMENTED_UNVERIFIED. Last full project CI pass remains #542 on older source.
- Production app identity remains a hard block: Gradle currently has applicationId com.aistudio.foliovault.x7m4k9 and namespace com.example; no confirmed product-owned Play package, signing key/certificate digest or Play Console identity. Do not substitute the syntax-fixture com.foliovault.app, create/rotate keys or sign an APK.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. No PR merge, deployment, Render/Neon mutation, SQL write/migration, secret/storage action, release key operation or production signing occurred.



## 19 December 2026 — durable attestation challenge issuance quota; Main Validation #595–#596

- Source review found that the unauthenticated challenge route had an IP-based SlowAPI rate limit, but no durable per-activation issuance ceiling. Since SlowAPI uses in-memory counters which reset on Render cold starts, repeated challenge issuance for a single still-valid activation code could create unbounded challenge rows over its lifetime.
- Added a database-backed rolling issuance window: at most 10 DeviceAttestationChallenge rows may be created for a single activation code within 10 minutes. Excess issuance returns HTTP 429, ATTESTATION_CHALLENGE_RATE_LIMITED, and a computed Retry-After header.
- The check uses existing created_at data and existing indexes; no schema change, new environment setting or migration is required. It complements rather than replaces the per-IP limit. The activation-code row lock serializes competing issuances on PostgreSQL.
- Added test_attestation_challenge_issuance_is_bounded_per_activation_code, issuing 10 challenges across distinct test-client IP addresses, verifying the 11th is rejected by the DB-backed limit, checking Retry-After, and asserting only 10 challenge rows exist. This deliberately exercises the persistent per-activation control rather than the per-IP limit.
- Implementation commit: 1673f64c250e7c4ec8bf0c3fffc1684bc127d5ba. The test's activation-code hash helper reference was corrected to main_module.hash_activation_code; exact application/test head 4de7fc1b5314ec643a7291a3a62a2b520aab305d.
- Main Validation #595 / run 50456302394 targeted the quota implementation commit. Main Validation #596 / 50456352869 targeted exact current source/test head 4de7fc1b5314ec643a7291a3a62a2b520aab305d. Both ended before runner allocation. For #596, backend SQLite, Android and PostgreSQL18 jobs each had runner_id=0 and zero steps; Android security-runtime was skipped. No test, compile, lint, Docker or migration step ran.
- Runs #566–#596 are 31 consecutive runner-allocation failures. This is infrastructure failure, not code failure or pass. New quota integration test remains IMPLEMENTED_UNVERIFIED.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. Managed bot provider/data approval, production package/signer identity, production/staging migration and legacy grant mapping, Render repo lineage, physical TEE/StrongBox, Google revocation, independent assessment and release signing remain open. No database migration/write, deployment, secret mutation, storage operation, merge or signing occurred.



## 19 December 2026 — isolated validation of activation-challenge issuance quota

- Executed a standalone SQLite/SQLAlchemy 2.0.50 harness mirroring the exact query and Retry-After arithmetic used by the new route, with Python 3.13.5. Result: 4 checks passed: tenth issue allowed/eleventh denied; quota scoped per activation code; issue allowed once the oldest record leaves the rolling window; and Retry-After arithmetic correctly handles SQLite's naive DateTime return values.
- This is focused query/helper evidence only. It is not the project FastAPI integration test, the pinned Python 3.11 workflow, PostgreSQL row-lock concurrency, or production service validation. Keep FV-ATTESTATION-CHALLENGE-RATE-001 IMPLEMENTED_UNVERIFIED.
- Exact source/test head remains 4de7fc1b5314ec643a7291a3a62a2b520aab305d. Main Validation #595 / 50456302394 and #596 / 50456352869 both had Android, backend and PostgreSQL18 jobs runner_id=0 / zero steps; Android security-runtime was skipped.



## 19 December 2026 — migration 0016 foreign-key reconciliation precision; Main Validation #597–#599

- A code review found that migration 0016 helper _ensure_foreign_key returned early when one FK used the expected referred table, without comparing its referred column or ON DELETE action. A legacy FK to the same table but a different referenced column or a different delete policy could therefore be left unchanged even though the call site requested a specific FK contract.
- Corrected the no-op condition: the existing FK must have the expected constrained column, referred table, referred column [id], and normalized ondelete option. Otherwise the migration drops the existing FK(s) on that column and creates the expected constraint.
- Added parameterized migration-0016 SQLite regression for a same-table FK with ON DELETE SET NULL when CASCADE is required, and a same-table FK pointing to alternate unique column alt_id rather than primary id. The test also repeats reconciliation to confirm idempotence, preserves a compatible row, and executes parent deletion to prove CASCADE behavior.
- Source commit 7afce29619e60939fca9734704d693531297b275; fixture correction b8c02bf675eb2085f15286f68f24d12d13361f85; final cascade behavior assertion/current exact source-test head 71bc4ce23a979af99ec9dd578206b3aa23b3ecd0.
- Executed a standalone copied-source Alembic/SQLite harness using Python 3.13.5 and SQLAlchemy 2.0.50: 3 passed. Cases cover wrong ondelete, wrong referred column, repeated no-op, existing row preservation and actual cascade delete. This is limited local harness evidence, not execution of the project's full migration test file, pinned Python 3.11 CI or PostgreSQL migration.
- Main Validation #597 / run 50456771859 targeted source 7afce29619e60939fca9734704d693531297b275; #598 / 50456809668 targeted b8c02bf675eb2085f15286f68f24d12d13361f85; #599 / 50456934300 targeted exact source/test head 71bc4ce23a979af99ec9dd578206b3aa23b3ecd0. All three ended before runner allocation: Android, backend SQLite/Docker and PostgreSQL18 each runner_id=0 / zero steps; Android security-runtime skipped. No migration test, project build, lint, Docker or migration command executed.
- Runs #566–#599 are 34 consecutive runner-allocation failures. The three migration-related runs above are infrastructure failures, not migration test results. Source and migration tests remain IMPLEMENTED_UNVERIFIED.
- WS1 remains IN_PROGRESS / NOT COMPLETE; WS2–WS9 remain NOT_STARTED. No real database migration or SQL write, deployment, secret change, storage action, PR merge, production change or release signing occurred.

