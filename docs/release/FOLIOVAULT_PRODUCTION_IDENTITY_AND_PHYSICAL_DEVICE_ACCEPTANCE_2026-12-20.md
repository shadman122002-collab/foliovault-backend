# FolioVault Production Identity and Physical Device Acceptance

**Date:** 20 December 2026
**Workstreams:** WS6 and WS7
**Status:** Evidence checklist; production release identity and physical device acceptance are not approved.

## WS6 — application ID and release signing identity

### Current source evidence

- Android Gradle defaultConfig.applicationId currently reads com.aistudio.foliovault.x7m4k9.
- Gradle namespace currently reads com.example; namespace and application ID are different concepts and must not be conflated.
- The release signing configuration expects a keystore path from KEYSTORE_PATH (falling back to a repository-root file named my-upload-key.jks), alias upload, and environment-supplied STORE_PASSWORD / KEY_PASSWORD.
- The Gradle file explicitly contains AI Studio signing comments and a default application ID that has not been confirmed as the owner's final Play-distribution identity.
- Backend Android Key Attestation production policy requires an exact configured package name and 32-byte SHA-256 signing-certificate digest. The value must match the exact production package and release signer.
- CI currently creates an ephemeral debug keystore for test APKs. That key is not a release identity and must never be copied into the production configuration.
- The repository review did not retrieve a production keystore or any signing secret. No key material or passwords were read.

### Required owner-controlled decisions

1. Approve the final reverse-domain application ID before publishing.
2. Confirm whether an existing Play listing or upload key already establishes the app's identity; do not casually change it.
3. Keep the release keystore and its passwords under owner-controlled secure custody; do not commit them or send private material through chat.
4. Derive the signer SHA-256 certificate digest from the final release/upload certificate using a trusted local release process.
5. Set backend ANDROID_KEY_ATTESTATION_PACKAGE_NAME and ANDROID_KEY_ATTESTATION_SIGNER_SHA256 to the exact approved values through the secure deployment secret/configuration path.
6. Build a release-signed APK/AAB, verify its package ID, signing certificate, version code, permissions and install/update behaviour, and archive hashes.
7. Verify Android Key Attestation against the same approved package/signer and permitted trusted attestation roots before production enablement.

**Current status: BLOCKED.** Current source value is identified, but production package and signer are not approved, and no release key was inspected or used.

## WS7 — physical TEE / StrongBox acceptance

### Acceptance objective

Prove on a real supported Android handset that the app's generated device key reports its actual hardware security level, and that the server verifies the presented attestation chain and challenge under the approved production package/signer policy.

### Required evidence

- Exact handset manufacturer/model, Android version/API level, security patch level, and test build SHA-256.
- A fresh key generated on the handset for the acceptance run; record whether StrongBox was requested and whether the platform fell back.
- Android Keystore KeyInfo.getSecurityLevel() result and, where applicable, confirmation of StrongBox-backed key generation.
- Attestation certificate chain captured only as necessary for test evidence, with private keys never exported; server verifier decision and accepted security level.
- Challenge freshness, key/SPKI identity binding, signature proof-of-possession, and same-key recovery acceptance.
- Negative cases using synthetic test fixtures: software-backed key, malformed certificate/DER, invalid challenge, wrong application identity, wrong signer, and untrusted chain.
- Server audit evidence with private keys, raw tokens, activation codes and unnecessary device identifiers redacted.

### Limitations

- Android emulator results are not proof of physical hardware backing.
- A StrongBox request may fail or be unsupported; any TEE fallback must be explicitly observed and accepted by policy rather than silently labelled StrongBox.
- The device must run the approved production package/signing identity for release acceptance. A debug APK or a different package signer is not equivalent.

**Current status: BLOCKED.** Dedicated Android 16 emulator process-death and attestation/parser tests have passed, but no owner handset was available in this execution. No physical TEE/StrongBox claim is made.
