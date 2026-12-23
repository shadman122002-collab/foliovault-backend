package com.example.data

import com.example.security.PersistedDeviceBinding
import com.example.security.PersistedGlobalDeviceBanMarker
import com.example.security.PersistedPendingDeviceAttestation

/**
 * Only an expired, never-registered first-activation challenge may enter the
 * replacement flow. The server must separately confirm proof_only=false before
 * the old alias is deleted.
 */
internal fun canRestartExpiredFirstActivationAttestation(
    pending: PersistedPendingDeviceAttestation,
    newActivationCodeSha256: String,
    serverUrl: String,
    nowEpochSeconds: Long,
    existingBindings: List<PersistedDeviceBinding>,
    banMarker: PersistedGlobalDeviceBanMarker?,
): Boolean =
    pending.serverUrl == serverUrl &&
        pending.activationCodeSha256 != newActivationCodeSha256 &&
        pending.requiresCertificateAttestation &&
        // Original pending records use active identity fields; replacement-intent
        // records keep that identity in the dedicated encrypted source fields.
        !(pending.replacementSourcePublicKeySpkiB64 ?: pending.publicKeySpkiB64).isNullOrBlank() &&
        !(pending.replacementSourceKeyFingerprint ?: pending.keyFingerprint).isNullOrBlank() &&
        pending.expiresAtEpochSeconds <= nowEpochSeconds &&
        existingBindings.isEmpty() &&
        banMarker == null

internal fun serverAllowsFirstActivationKeyReplacement(
    challengeRequired: Boolean,
    proofOnly: Boolean,
): Boolean = challengeRequired && !proofOnly

/**
 * A source alias is deletable only when the entire SPKI and short fingerprint
 * still identify the never-registered key recorded in encrypted recovery state.
 */
internal fun pendingAttestationSourceKeyMatches(
    pending: PersistedPendingDeviceAttestation,
    existingKeyFingerprint: String,
    existingKeyPublicKeySpkiB64: String,
): Boolean =
    !pending.replacementSourceKeyFingerprint.isNullOrBlank() &&
        pending.replacementSourceKeyFingerprint.equals(existingKeyFingerprint, ignoreCase = true) &&
        !pending.replacementSourcePublicKeySpkiB64.isNullOrBlank() &&
        pending.replacementSourcePublicKeySpkiB64 == existingKeyPublicKeySpkiB64

/**
 * Build the promotable record only after the new identity and complete attestation
 * chain have been recovered. Replacement-source identity metadata is authorization
 * material and must not survive promotion.
 */
internal fun completePendingDeviceAttestationReplacement(
    pending: PersistedPendingDeviceAttestation,
    publicKeySpkiB64: String,
    keyFingerprint: String,
    keySecurityLevel: String,
    certificateChainB64: List<String>,
): PersistedPendingDeviceAttestation = pending.copy(
    publicKeySpkiB64 = publicKeySpkiB64,
    keyFingerprint = keyFingerprint,
    keySecurityLevel = keySecurityLevel,
    certificateChainB64 = certificateChainB64,
    replacementSourceKeyFingerprint = null,
    replacementSourcePublicKeySpkiB64 = null,
)
