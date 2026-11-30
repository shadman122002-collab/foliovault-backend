# Android Key Attestation — Implementation Design and Release Gate

Status: **not implemented**. Current FolioVault authorization is bound to a registered EC P-256 public-key fingerprint. It is not an immutable hardware identity and must not be described as one.

## Why this must be a server-side verifier

Android's guidance explicitly says to send the attestation certificate chain to a separate trusted server and not to verify it on the device that produced it. The server must verify the full chain to a trusted Google attestation root and check the revocation status of certificates. The current FolioVault API is Python/FastAPI and does not yet contain a production-grade Android attestation verifier.

Implementation should use Android's maintained Kotlin verifier library (`android/keyattestation`) rather than writing a partial ASN.1 parser. It is designed to verify certificate chains, Google trust anchors, revocation state, attestation extensions, security level, verified boot state, and the attestation application ID.

## Required protocol

1. **Server challenge:** before creating a new signing key, the app requests a cryptographically random, one-use attestation challenge from the server. The server binds it to the pending activation/grant, a short expiration, and a unique nonce record.
2. **Attested key generation:** Android generates the P-256 signing key with the server challenge as the Android Keystore attestation challenge, then retrieves the certificate chain with `KeyStore.getCertificateChain(alias)`.
3. **Activation submission:** the app sends the leaf public key and complete certificate chain to the server. The chain is size/count limited and accepted only once for the challenge.
4. **Trusted validation:** a server-side verifier validates each certificate signature and path, verifies that the chain terminates at a currently trusted Google attestation root, checks the current Google revocation status list, and finds the first trusted certificate containing the Android attestation extension.
5. **Key and challenge binding:** the verifier confirms that the attested public key is byte-for-byte the public key submitted for activation and that the attestation challenge exactly matches the unused server challenge. The challenge is atomically consumed.
6. **Application identity:** validate the attestation application ID against the actual FolioVault package name and the production app-signing certificate digest. Do not accept the temporary CI debug signing certificate as a production app identity.
7. **Security policy:** record the verified security level and boot properties. A hardware-backed requirement must be explicit: accept only verified TEE/StrongBox levels, check locked/verified boot where required, and define how non-Google/OEM-specific attestation roots are handled. Never trust a client-supplied `key_security_level` as proof.
8. **Persistent binding:** store the verifier result and attestation certificate-chain digest with the device binding. Re-attestation is required when a new key is enrolled; existing keys are not silently upgraded to “attested.”

## Security and operational requirements

- Download/synchronize the current Google trust anchors and revocation status from the official endpoints. Respect cache headers and fail closed when trust data is too stale or unavailable for a new enrollment.
- Verify the full certificate chain and use the first attestation extension in the validated path; do not trust later attacker-added extension copies.
- Bind the challenge to the specific activation transaction and give it a short time-to-live. A challenge alone does not eliminate all relay risks.
- Limit request size, certificate count, certificate size, parsing time and concurrent verifier work.
- Do not send the complete attestation chain to Android or expose it in logs.
- Treat attestation as an enrollment proof, not a guarantee that a device can never be compromised or that the OS cannot be modified later.
- Add fixtures for valid TEE, valid StrongBox, debug/untrusted root, expired/revoked certificate, mismatched public key, wrong app ID, stale/replayed challenge, invalid boot state, malformed/oversized chain and unsupported OEM roots.
- Run the verifier in a trusted server environment. The current Render Free service has a 512 MB memory limit and is not an appropriate production trust boundary for a new JVM verifier sidecar.

## Release decision

Do not enable “hardware-verified device” language or reject existing recipients based on a partially implemented check. First choose a production-grade hosting plan, the production Android signing identity, supported-device policy and verifier deployment architecture. Then implement the complete protocol and test it with representative physical devices. The existing registered-key ban remains app-level key identity only until this work is finished.

## Official references

- Android key attestation verification: https://developer.android.com/privacy-and-security/security-key-attestation
- Android's maintained Kotlin verifier: https://github.com/android/keyattestation
- Google attestation roots: https://android.googleapis.com/attestation/root
- Google certificate revocation status: https://android.googleapis.com/attestation/status
