# FolioVault — Android Key Attestation Architecture and Physical-Device Identity Limits

**Research date:** 12 December 2026  
**Status:** Research and architecture decision record; no attestation code or schema migration has been implemented in this pass.  
**Repository:** `shadman122008/foliovault-backend`  
**Working branch:** `work/folio-ui-source-completion-20261209`

## 1. Executive decision

FolioVault currently verifies proof-of-possession of an EC P-256 public key and stores a SHA-256-derived fingerprint of its DER SubjectPublicKeyInfo (SPKI). The client reports a `key_security_level` value, but the server does not verify that claim using an Android Key Attestation certificate chain.

**Recommended security direction:** add server-verified Android Key Attestation for *newly provisioned signing keys* through a one-time server challenge, validate the chain and attested properties on a trusted server-side verifier, and bind only the exact verified SPKI to the activation flow. Do not claim that this alone provides a durable physical-handset identity.

**Do not retrofit or silently rotate existing signing keys.** Current FolioVault keys were generated without `setAttestationChallenge`; their certificate chains cannot be retroactively made to contain a fresh server challenge. The existing same-key global-ban recovery path must continue to work for legacy keys. A new attestation policy must be versioned and distinguish legacy/unattested bindings from newly attested bindings.

No application source, schema, database migration, deployment or dependency has been changed for attestation in this research pass. The implementation path is blocked on production App ID/signing-certificate allowlist and a compatible trusted-server verifier deployment design.

## 2. Current FolioVault implementation facts

Source files read from the working branch:

- `app/src/main/java/com/example/security/DeviceKeyManager.kt`
- `app/src/main/java/com/example/data/VaultRepository.kt`
- `backend/app/main.py`
- `backend/app/security.py`
- `backend/app/models.py`
- `backend/app/config.py`
- `backend/Dockerfile`
- `backend/requirements.txt`
- `app/build.gradle.kts`

### 2.1 Current client key creation

- `DeviceKeyManager.kt` creates an Android Keystore EC P-256 signing key with a stable alias.
- It returns the public SPKI base64, SHA-256 SPKI fingerprint (truncated to 16 uppercase hexadecimal characters), key algorithm and locally inspected security level.
- The generation spec does **not** call `KeyGenParameterSpec.Builder.setAttestationChallenge`.
- It does not retrieve or send `KeyStore.getCertificateChain(alias)`.
- `VaultRepository.activateDevice` submits the public SPKI, algorithm, locally reported security level and device label. No certificate chain or challenge is sent.
- When a global-ban marker or existing grant exists, the client calls `getExistingDeviceKey()` and refuses to generate a replacement key. This is intentional for same-key recovery.

### 2.2 Current server acceptance

- `/api/v1/activate` parses and validates the P-256 SPKI and calculates its fingerprint.
- The server checks the GlobalDeviceBan policy for that fingerprint and binds the public key after activation-code validation.
- The submitted `key_security_level` is currently a client-provided value. It is metadata, not proof that the key is StrongBox/TEE backed.
- Later requests use signed proof-of-possession and a server-side grant/token expiry. This verifies control of the private key but does not establish where that key was generated or how it is protected.

### 2.3 Runtime constraints

- Android project minSdk is API 24.
- Android application ID currently declared in the checked-in app Gradle file is `com.aistudio.foliovault.x7m4k9`. This may be a generated development identity, not an approved final Play Store package.
- Debug and release signing configurations are different. Release signing reads a keystore path/password from environment configuration; the final release certificate SHA-256 digest has not been supplied or verified in source.
- Backend is a Python 3.11-slim container. Its Dockerfile installs `libstdc++6`, not a JRE/JDK. `requirements.txt` includes Python `cryptography` but no supported Android attestation extension verifier.
- The current deployment shape is therefore not ready to directly import the maintained Kotlin/JVM verifier without adding a trusted JVM runtime/integration boundary.

## 3. What Android Key Attestation proves — and does not prove

Key attestation can let a remote verifier establish properties of a specific asymmetric key, including whether it was generated in a hardware-backed security level, the authorizations applied to it, and boot/app-related attributes represented in the attestation extension. The Android documentation explicitly says the server-side validation should occur on a separate trusted server, not on the Android device that generated the key.

It can provide evidence such as:

- A verified chain of X.509 certificates up to an accepted Google hardware-attestation root.
- The attestation challenge matching a fresh server-issued nonce.
- The attested leaf public key matching the public SPKI submitted for FolioVault.
- Attestation security level `TrustedEnvironment` or `StrongBox`.
- Verified Boot state and whether the device bootloader was locked.
- Attestation application ID data, including package names and signing-certificate digests.

It does **not** automatically prove:

- That the device is a unique physical handset forever.
- That a reinstall or cleared app data will reproduce the same app signing key or device signing key.
- That an already-created key without an attestation challenge can later be attested to a new server nonce.
- That the whole FolioVault application is bug-free or that an authenticated session is safe from every runtime compromise.
- That a device with a hardware-backed key is necessarily an approved or uncompromised production device unless the server also validates the expected App ID, boot policy, root chain, revocation, and required security level.

### Physical-device identity is a separate question

Android's Key Attestation and ID Attestation are separate capabilities. ID attestation can optionally prove hardware identifiers such as serial number or IMEI, but it is privacy-sensitive and not a universal, ordinary-app identity primitive. Android documents that the feature is optional and that devices can reject ID-attestation requests when it is unsupported or has been destroyed.

Android's 128-bit attestation Unique ID is derived from a hardware-bound secret and application ID, but is time-scoped: its temporal component changes every 30 days. It is not a permanent physical handset ID.

**FolioVault decision:** do not request serial/IMEI or other high-sensitivity hardware identifiers in the default enrollment flow. Do not represent Key Attestation as a reinstall-proof physical-device ban. Until a separately reviewed, legally/privacy-appropriate, supported stable device identity mechanism exists, GlobalDeviceBan remains a ban of a cryptographic device-signing-key identity, not an absolute physical handset ban.

## 4. Required new enrollment protocol (future implementation)

A secure flow must bind the Owner's one-time activation and the attestation evidence to a fresh server-side challenge. The final endpoint names can be selected during implementation; the sequence below is the contract.

### Step A — Owner issues a normal activation code

- Keep the existing single-use, 24-hour activation code.
- The server does not yet create a live DeviceBinding.
- The current GlobalDeviceBan and per-document recovery checks remain authoritative.

### Step B — Client asks for an attestation challenge

- Client submits the activation code over HTTPS and requests a key-attestation challenge.
- Server validates that the activation code exists, is unused/uninvalidated/unexpired, the Document exists/is enabled, no active grant is already bound, and the existing recovery rules are respected.
- Server creates a cryptographically random challenge (recommended 32 random bytes), associated with the activation-code row/document and a short expiry (recommended 2 minutes).
- Persist only a challenge hash plus the association, expiry, consumed state, attempts/created time and request correlation metadata. Do not log plaintext activation codes, attestation bytes or challenge material.
- The nonce must be unpredictable, one-use, short-lived and invalidated after successful/failed terminal processing as appropriate. Rate-limit issuance and redemption.
- The challenge value placed in the X.509 attestation is limited to 128 bytes by Android's API. Use an unambiguous domain-separated encoding that fits within the limit, for example fixed prefix + server nonce + compact request identifier; do not concatenate arbitrary strings or client-supplied identifiers.

### Step C — Client creates a *new attested key*

- Only for a new attested enrollment: generate the FolioVault EC P-256 signing key with `setAttestationChallenge(serverChallenge)`.
- Retrieve `KeyStore.getCertificateChain(alias)`.
- Submit the exact SPKI/public key and bounded DER certificate chain to the server, together with the challenge/request ID and activation context.
- Do not trust client-reported StrongBox/TEE metadata as a substitute for server attestation.
- Preserve the generated key if the network response is lost. Client retry must reuse the same key/certificate chain and original server challenge only while the challenge remains valid; do not rotate to another key automatically.

### Step D — Trusted server verifies before binding

Server-side verification must perform the following checks, all against the same request:

1. Parse each DER certificate with strict size/count bounds to prevent memory/CPU abuse.
2. Verify every certificate signature and the chain path to a currently accepted Google hardware-attestation trust anchor. Support the current published root set dynamically rather than hard-coding only one historical root.
3. Check certificate validity times and revocation status against Google's attestation status/CRL data. Cache with a controlled refresh strategy that respects response cache headers; fail closed when required trust/revocation data is too stale to satisfy policy.
4. Locate the nearest/rootward trusted occurrence of the Android key-attestation extension as specified by Android. Do not blindly trust an extension merely because it appears on the leaf. Only the first relevant occurrence in the chain is trusted; later occurrences may be attacker-added.
5. Verify the attestation challenge is byte-for-byte equal to the outstanding server challenge and is unexpired/unconsumed.
6. Verify the attested public key matches the SPKI sent in the same request. Verify key algorithm, curve/size, signing purposes, digest authorizations and the expected EC P-256 constraints.
7. Require attestation security level `TrustedEnvironment` or `StrongBox` for the **hardware-attested tier**. Do not map `Software` or `Unknown` to hardware-attested.
8. Verify `AttestationApplicationId` contains the expected package ID and accepted release signer certificate SHA-256 digest(s); check minimum allowed app version(s) as policy. Reject unexpected package/signer data.
9. Enforce the boot policy. If the product's approved policy is locked/verified boot, require `deviceLocked=true` and `verifiedBootState=Verified` (GREEN). Treat SelfSigned/YELLOW, Unverified/ORANGE, Failed/RED, missing or unknown state as a policy failure for that tier.
10. Only after all checks succeed, atomically consume the challenge and activation code and create the DeviceBinding with verified attestation metadata/status. The proof-of-possession flow continues to prove the device controls the resulting private key.

A failed certificate chain, missing trusted root, stale/revoked certificate, challenge mismatch, public-key mismatch, wrong App ID, or disallowed boot/security level must not result in a hardware-attested binding.

## 5. Trusted verifier library research

### Maintained Google repository

The older `google/android-key-attestation` repository is archived and points users to `android/keyattestation`. The current `android/keyattestation` repository describes a Kotlin verifier with:

- Google-rooted trust anchors.
- CRL/revocation lookup.
- X.509 chain and attestation extension verification.
- Challenge-checker interfaces.
- Verification results that distinguish success, challenge mismatch, path validation, chain parsing, extension parsing and constraint failures.
- Optional expected Attestation Application ID.

The library README instructs that verification happen on a trusted device/server, not the device producing the attestation. It also exposes challenge matching and duplicate/stale-challenge checking.

### Important integration limit

At the 12 December 2026 review:
- GitHub's Releases page for `android/keyattestation` reports no packaged releases.
- Its current README documents the API but does not provide a stable published Maven coordinate/version to pin.
- Its current Gradle build uses Kotlin/JVM and Java toolchain 21 plus dependencies including CBOR, Gson, protobuf, BouncyCastle, coroutines and Guava.
- The FolioVault backend currently has no JVM runtime and is packaged as Python 3.11-slim.

Therefore **do not invent a Maven coordinate, pin a guessed version, or write an unreviewed ad-hoc ASN.1 verifier**. The candidate library is a valuable reference/verification engine, but its release and packaging contract must be established before production integration.

### Server integration options

| Option | Benefit | Cost / risk | Current decision |
|---|---|---|---|
| A. Add an independently deployed JVM verifier service | Clean trust boundary, uses the official Kotlin library in its native runtime | Additional service, network boundary, deployment/monitoring and possibly recurring hosting cost; conflicts with the requirement to avoid unnecessary paid hosting | Not selected pending operational cost/availability assessment |
| B. Bundle a JVM verifier process inside the existing backend container | One deployment/service; can keep verifier private on loopback and fail startup/readiness closed | Requires JDK/JRE multi-stage image work, supervisor/process lifecycle, health checks, inter-process protocol, resource overhead and careful deployment behavior | Preferred *feasibility spike*, not approved for implementation yet |
| C. Port/implement the certificate/ASN.1/CBOR verification in Python | No JVM runtime required | High security-maintenance risk; Android extension parsing, root rotation, CRL, challenge rules and multiple attestation schema versions are easy to get wrong; official guidance points to mature verifier implementations | Do not choose unless a mature maintained Python implementation is independently validated |
| D. Rewrite backend in Kotlin/JVM | One language/runtime and direct library use | Large high-risk migration of API, persistence, PDF renderer/storage, security/session flows and deployment; outside current task | Rejected for this continuation |

Before choosing B, confirm Render's supported multi-process/container behavior, memory/startup budget, whether JRE-only runtime is sufficient, and the impact on the existing Python deploy. Do not assume it is free/available or silently alter hosting.

## 6. Compatibility with existing FolioVault keys and global-ban recovery

Existing device keys were generated without an attestation challenge. Android places the challenge into the attestation certificate at key-generation time; retrieving the chain later cannot retrofit a new server nonce.

Compatibility rules:

- Existing keys remain labelled as `legacy_unattested` / `attestation_status=not_attested`; never infer attestation from the old client-reported security level.
- Do not silently delete/recreate an existing key for migration. That would break the user's same-key GlobalDeviceBan recovery and could strand existing Recipient grants.
- Existing key-bound global-ban recovery remains same-key and is not converted to new-key recovery.
- A new attested-enrollment protocol applies to newly generated keys after the challenge flow is implemented.
- A key-rotation/upgrade for legacy users must be a separate explicit product operation with a planned overlap, owner approval and a recovery plan. It must not be mixed into ordinary activation.
- If an existing global-ban marker is present, the client continues to use `getExistingDeviceKey()` only. Attestation policy must not introduce automatic replacement-key generation in this state.
- GlobalDeviceBan remains keyed to the signing-key fingerprint until a separate, privacy-reviewed stable-device-identity design is approved.

## 7. Deployment and App ID blockers

Before server enforcement can be implemented, FolioVault needs these deployment values:

1. **Final Android applicationId** — source currently declares `com.aistudio.foliovault.x7m4k9`. Confirm whether this is the final Play Store identity.
2. **Release signing certificate SHA-256 digest(s)** — verify from the actual release/Play App Signing configuration. The debug signing certificate is not an acceptable substitute for the production allowlist.
3. **Minimum allowed release version** and signing-key rotation policy, including Play App Signing key upgrade/lineage if applicable.
4. **Hardware attestation policy** — decide whether hardware-backed attestation is mandatory for every new Recipient enrollment or whether a separately labelled legacy/unattested tier is retained for devices that cannot satisfy it.
5. **Boot policy** — decide whether only locked Verified boot (GREEN) is accepted, and how development/test signing is separated from production.
6. **Verifier deployment shape** — approve the Kotlin/JVM verifier runtime boundary after cost, memory, process and hosting review.

Do not hard-code the current development applicationId or an unknown signer digest in a security allowlist.

## 8. Android API/device compatibility policy

- `setAttestationChallenge` is available from API 24; Android key attestation was introduced at API 24, but Google notes that hardware attestation was not mandatory until API 26.
- The project minSdk is 24. Therefore API 24/25 and devices lacking a verifiable Google root/hardware implementation require an explicit policy. An unknown/untrusted chain must never be shown as hardware-attested.
- StrongBox is not available on every device. TEE and StrongBox are distinct security levels; preserve the actual server-verified tier.
- If the business policy requires hardware-attested devices only, unsupported devices must be clearly denied or put into a separately approved restricted/legacy tier. Do not silently fall back to software keys and label them as hardware-backed.
- Google trust roots rotate. At this research date, the Android docs list a second root that began signing chains on 1 February 2026. Load the current official root set dynamically and keep the trust bundle refreshable.
- The certificate revocation list must be kept fresh. A cached stale CRL cannot silently be treated as current.

## 9. Privacy and stable-device identity

- Do not request serial, IMEI, MEID or other hardware identifiers by default.
- ID attestation is a separate optional feature and should require a documented legal/privacy review, user disclosure, retention/erasure policy and product necessity. Android devices can reject identifier attestation where unsupported or unavailable.
- Device Unique ID in attestation is time-scoped and rotates on a 30-day temporal boundary; it is not a permanent cross-reinstall identifier.
- Key attestation is therefore appropriate for verifying the key's hardware-backed properties and environment at enrollment, not as a standalone permanent handset identity.
- The current GlobalDeviceBan promise should be described precisely as a ban of the cryptographic signing-key identity. Do not promise reinstall-proof handset-wide blocking until a separate supported identity mechanism is approved and implemented.

## 10. Migration and data model proposal (not implemented)

A future implementation should add an explicit enrollment-attestation record or equivalent fields, e.g.:
- `attestation_status`: `legacy_unattested`, `verified_tee`, `verified_strongbox`, `rejected`.
- `attestation_verified_at`.
- `attestation_root_fingerprint` / trust-set version.
- `verified_boot_state`, `device_locked`, and verified app version.
- Optional challenge record with challenge hash, linked activation-code/document ID, expiry, consumed timestamp and failure state.

Avoid storing the full certificate chain forever unless there is a clear audit/forensic retention requirement. If it must be retained, encrypt it at rest, limit access and set a retention period. Keep only a digest and minimal verified properties where possible. Store the attestation result separately from the user-controlled `key_security_level`; never overwrite verified facts with client metadata.

Any schema change requires an additive migration, data-backfill classification of existing rows as legacy-unattested, tested rollback/forward behavior and explicit Gate 3/backend verification. No migration is part of this research document.

## 11. Gate 3 acceptance cases (not run)

1. Valid Google-rooted TEE attestation and valid challenge for the exact submitted SPKI.
2. Valid StrongBox attestation with exact expected App ID.
3. Software/untrusted-root key, invalid chain signature, expired certificate and revoked certificate.
4. Challenge mismatch, expired challenge, replayed challenge, duplicate activation-code submission and concurrent redemption.
5. Attestation extension in an intermediate certificate; malicious duplicate extension later in chain; only first trusted occurrence accepted.
6. Wrong public key/SPKI mismatch, wrong curve/algorithm, wrong package ID, wrong signer digest and below-minimum app version.
7. Disallowed boot state, unlocked bootloader, missing root-of-trust fields and unknown security level.
8. Device without hardware attestation, API 24/25 and StrongBox-unavailable devices under the selected fallback policy.
9. Attestation root rotation and CRL refresh/cache expiry.
10. Existing legacy key activation, global-ban same-key recovery and new-attested-key enrollment coexist without replacing old keys.
11. Lost network response after key creation: client retries the same generated key/chain and cannot create duplicate binding.
12. Owner global ban of an attested key, unban, fresh activation and no resurrection of pre-ban grants.
13. Server restart, multi-instance challenge redemption race and verifier unavailable/startup failure.
14. Confirm certificate chain bytes, challenge and attestation metadata never appear in logs or ordinary analytics.

None of these cases were executed.

## 12. Primary sources checked on 12 December 2026

### Android official documentation
- Verify hardware-backed key pairs with key attestation: https://developer.android.com/privacy-and-security/security-key-attestation
- KeyGenParameterSpec.Builder / `setAttestationChallenge`: https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec.Builder
- Android Open Source Project — Key and ID attestation: https://source.android.com/docs/security/features/keystore/attestation
- Current Google attestation root set: https://android.googleapis.com/attestation/root
- Current attestation certificate status/revocation list: https://android.googleapis.com/attestation/status

### Candidate verifier project
- Current Kotlin verifier source: https://github.com/android/keyattestation
- Current README: https://github.com/android/keyattestation/blob/main/README.md
- Current Gradle build definition: https://github.com/android/keyattestation/blob/main/build.gradle.kts
- The old `google/android-key-attestation` repository is archived and points to the new `android/keyattestation` project: https://github.com/google/android-key-attestation

### Evidence classification
- Statements about API behavior, root certificates, CRL, application ID, boot state and ID attestation are Android/Google documentation facts.
- The choice to preserve legacy keys, keep GlobalDeviceBan keyed to SPKI until a privacy-approved stable identity exists, and stage a new attested enrollment is a FolioVault security decision.
- The verifier runtime architecture, release App ID/signer digest, and hardware-attestation enforcement/fallback policy remain unresolved deployment/product decisions.

Research and source inspection only. No Gradle build, Android compilation, Python compilation/import/type/lint, tests, database migration, CI, APK, emulator, deployment, runtime attestation request or physical-device validation was run.


---

## 16 December 2026 — maintained verifier re-check (supersedes candidate-library uncertainty above)

The old `google/android-key-attestation` repository is archived; the current Android-maintained project is `android/keyattestation` (Apache-2.0). Current repository: https://github.com/android/keyattestation. Release v0.5: https://github.com/android/keyattestation/releases/tag/v0.5.

The current main-branch commit observed on 16 December 2026 is `be5bf3033a1403813ddb82ff25ba49a32dac8eb1`; it adds an ML-DSA-87 attestation root. Trust-root support must be kept current and verified against the trusted upstream source. Do not pin a stale root set without an update/review process.

The maintained verifier's direct `Verifier` API provides certificate-path validation with Google trust anchors, revoked serial checks, an optional real challenge checker, an expected `AttestationApplicationId`, and configurable security-level / verified-boot constraints. Its web revocation-status helper fails closed if the Google status list cannot be fetched or parsed. Production must use a real one-use server challenge checker and a strict expected app ID/signing-certificate digest. The project's sample CLI uses an insecure skip-challenge checker and an empty revoked-serial set; it is a CLI demonstration, not a production configuration.

FolioVault integration remains blocked on two concrete inputs/engineering items:

1. The checked-in development application ID is `com.aistudio.foliovault.x7m4k9`, while the final production package ID and the release signing-certificate SHA-256 digest have not been established in the repository. No production app/signer allowlist may be inferred from the development package or ephemeral CI debug key.
2. The current FolioVault backend runtime is Python 3.11-slim; there is no JVM verifier bridge/service in the current container. The verifier is Kotlin/JVM and requires a trusted server runtime/build integration. The integration design, pinned dependency/release, trust-root refresh and CRL cache/fail-closed policy must be implemented and tested before claiming server-side attestation.

No attestation client/server code, schema, challenge endpoint, migration, dependency, deployment or runtime verification was implemented in this research update. Existing SPKI proof-of-possession and same-key recovery for legacy keys must continue; never pretend an existing key can be retroactively attested with a fresh challenge.


---

## 16 December 2026 — implementation update

The attestation implementation is now present in FolioVault source. Server creates a fresh, single-use 32-byte challenge bound to the activation code with a 120-second expiry. Android client requests that challenge before first-device key creation, generates the EC P-256 Android Keystore key with the challenge embedded, extracts the X.509 certificate chain and submits chain, challenge and SPKI to the server. Backend consumes the challenge atomically, invokes the pinned Android-maintained Kotlin/JVM verifier and fails closed on verifier/revocation unavailability or chain, app identity, signer, challenge, boot-state or hardware-security failure.

Existing key bindings remain legacy-marked; no existing key is retroactively declared attested. The client refuses to replace an existing alias when fresh attestation is required, preserving identity after local-data loss.

Source commits: 2c9382c, b07f397, 47114a1, 2281b50 and 4816295. Run #474 on exact head 4816295dd7969184bbd3531e5ea3c767eef6a18f was still running at this checkpoint; no exact-head build/test acceptance is claimed.

Remaining: durable pending challenge/certificate-chain recovery across process death and activation retry; final production app ID and app-signing SHA-256 digest; physical Android TEE/StrongBox acceptance; current-source staging API acceptance. Existing Render staging services are tied to a legacy GitHub repository and Neon staging is at migration 0015 while source is at 0020. No Render deployment, Neon migration, live data mutation or production change was performed.
