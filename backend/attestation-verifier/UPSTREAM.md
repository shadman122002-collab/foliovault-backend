# Android Key Attestation verifier dependency

FolioVault builds the Google-maintained `android/keyattestation` Kotlin verifier from immutable source revision `be5bf3033a1403813ddb82ff25ba49a32dac8eb1` (Apache License 2.0). The Docker build retrieves this exact commit, including the trust roots at that revision.

The archived `google/android-key-attestation` repository and its demonstration CLI are not used. The build does not use an insecure skip-challenge checker or an empty revoked-serial list.

Server verification requires a matching one-use 32-byte challenge, strict package + app-signing certificate digest, a Google-trusted certificate chain, current non-revoked certificate serial, TEE/StrongBox, locked device and verified boot. The returned attested public key is compared byte-for-byte with the EC P-256 request-signing key.

Production must provision the final package name and the 64-character SHA-256 digest of the actual app-signing certificate in the deployment configuration store. A CI debug signer must never be used as the production app identity.
