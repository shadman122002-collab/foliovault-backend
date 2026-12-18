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
        pending.expiresAtEpochSeconds <= nowEpochSeconds &&
        existingBindings.isEmpty() &&
        banMarker == null

internal fun serverAllowsFirstActivationKeyReplacement(
    challengeRequired: Boolean,
    proofOnly: Boolean,
): Boolean = challengeRequired && !proofOnly
