package com.example.data

import com.example.security.PersistedDeviceBinding
import com.example.security.PersistedGlobalDeviceBanMarker
import com.example.security.PersistedPendingDeviceAttestation
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttestationRecoveryPolicyTest {
    private val serverUrl = "https://owner.example.com"
    private val challenge = Base64.getEncoder().encodeToString(ByteArray(32) { it.toByte() })
    private val pending = PersistedPendingDeviceAttestation(
        serverUrl = serverUrl,
        activationCodeSha256 = "a".repeat(64),
        challengeId = "12345678-1234-1234-1234-123456789012",
        challengeB64 = challenge,
        expiresAtEpochSeconds = 100L,
        publicKeySpkiB64 = Base64.getEncoder().encodeToString(ByteArray(65) { 3 }),
        keyFingerprint = "A1B2C3D4E5F60708",
        keySecurityLevel = "TEE",
    )

    private fun binding() = PersistedDeviceBinding(
        serverUrl = serverUrl,
        deviceId = "device-1",
        documentId = "document-1",
        activationRef = "activation-1",
        recipientLabel = "Recipient",
        documentTitle = "Protected document",
        ownerNote = "",
        pageCount = 1,
        keyFingerprint = "A1B2C3D4E5F60708",
        keySecurityLevel = "TEE",
        keyAlias = "foliovault_device_signing_v1",
    )

    @Test
    fun expiredFirstActivationCanRestartOnlyWithNoLocalIdentityOrBanMarker() {
        assertTrue(
            canRestartExpiredFirstActivationAttestation(
                pending, "b".repeat(64), serverUrl, 101L, emptyList(), null,
            ),
        )
    }

    @Test
    fun expiredReplacementIntentCanRestartUsingItsPersistedSourceIdentity() {
        val replacementIntent = pending.copy(
            publicKeySpkiB64 = null,
            keyFingerprint = null,
            replacementSourcePublicKeySpkiB64 = pending.publicKeySpkiB64,
            replacementSourceKeyFingerprint = pending.keyFingerprint,
            expiresAtEpochSeconds = 110L,
        )
        assertTrue(
            canRestartExpiredFirstActivationAttestation(
                replacementIntent,
                "c".repeat(64),
                serverUrl,
                111L,
                emptyList(),
                null,
            ),
        )
    }

    @Test
    fun expiredReplacementIntentCannotRestartWithoutCompleteSourceIdentity() {
        val replacementIntent = pending.copy(
            publicKeySpkiB64 = null,
            keyFingerprint = null,
            replacementSourcePublicKeySpkiB64 = pending.publicKeySpkiB64,
            replacementSourceKeyFingerprint = pending.keyFingerprint,
            expiresAtEpochSeconds = 110L,
        )
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                replacementIntent.copy(replacementSourcePublicKeySpkiB64 = null),
                "c".repeat(64),
                serverUrl,
                111L,
                emptyList(),
                null,
            ),
        )
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                replacementIntent.copy(replacementSourceKeyFingerprint = null),
                "c".repeat(64),
                serverUrl,
                111L,
                emptyList(),
                null,
            ),
        )
    }

    @Test
    fun replacementIsRejectedWhenOriginalPendingKeyIdentityIsIncomplete() {
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                pending.copy(publicKeySpkiB64 = null),
                "b".repeat(64), serverUrl, 101L, emptyList(), null,
            ),
        )
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                pending.copy(keyFingerprint = null),
                "b".repeat(64), serverUrl, 101L, emptyList(), null,
            ),
        )
    }

    @Test
    fun replacementIsRejectedBeforeExpiryOrForTheSameActivationCode() {
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                pending, "b".repeat(64), serverUrl, 100L - 1L, emptyList(), null,
            ),
        )
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                pending, pending.activationCodeSha256, serverUrl, 101L, emptyList(), null,
            ),
        )
    }

    @Test
    fun replacementIsRejectedForProofOnlyIdentityOrDifferentServer() {
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                pending.copy(requiresCertificateAttestation = false),
                "b".repeat(64), serverUrl, 101L, emptyList(), null,
            ),
        )
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                pending, "b".repeat(64), "https://other.example.com", 101L, emptyList(), null,
            ),
        )
    }

    @Test
    fun replacementIsRejectedWhenAnyLocalBindingOrGlobalBanMarkerExists() {
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                pending, "b".repeat(64), serverUrl, 101L, listOf(binding()), null,
            ),
        )
        assertFalse(
            canRestartExpiredFirstActivationAttestation(
                pending,
                "b".repeat(64),
                serverUrl,
                101L,
                emptyList(),
                PersistedGlobalDeviceBanMarker(serverUrl, "A1B2C3D4E5F60708"),
            ),
        )
    }

    @Test
    fun registeredOrUnenforcedServerChallengeNeverAuthorizesKeyReplacement() {
        assertFalse(serverAllowsFirstActivationKeyReplacement(challengeRequired = false, proofOnly = false))
        assertFalse(serverAllowsFirstActivationKeyReplacement(challengeRequired = true, proofOnly = true))
        assertTrue(serverAllowsFirstActivationKeyReplacement(challengeRequired = true, proofOnly = false))
    }


    @Test
    fun promotedRecordCarriesNewIdentityAndClearsAllReplacementSourceAuthorization() {
        val sourceSpki = Base64.getEncoder().encodeToString(ByteArray(65) { 6 })
        val replacement = pending.copy(
            replacementSourceKeyFingerprint = "A1B2C3D4E5F60708",
            replacementSourcePublicKeySpkiB64 = sourceSpki,
        )
        val newSpki = Base64.getEncoder().encodeToString(ByteArray(65) { 9 })
        val chain = listOf(
            Base64.getEncoder().encodeToString("new-leaf".toByteArray()),
            Base64.getEncoder().encodeToString("new-root".toByteArray()),
        )
        val completed = completePendingDeviceAttestationReplacement(
            pending = replacement,
            publicKeySpkiB64 = newSpki,
            keyFingerprint = "1122334455667788",
            keySecurityLevel = "TEE",
            certificateChainB64 = chain,
        )

        assertEquals(newSpki, completed.publicKeySpkiB64)
        assertEquals("1122334455667788", completed.keyFingerprint)
        assertEquals("TEE", completed.keySecurityLevel)
        assertEquals(chain, completed.certificateChainB64)
        assertTrue(completed.replacementSourceKeyFingerprint == null)
        assertTrue(completed.replacementSourcePublicKeySpkiB64 == null)
    }

    @Test
    fun deletingSourceKeyRequiresExactFingerprintAndFullSpkiMatch() {
        val spki = Base64.getEncoder().encodeToString(ByteArray(65) { 7 })
        val source = pending.copy(
            replacementSourceKeyFingerprint = "A1B2C3D4E5F60708",
            replacementSourcePublicKeySpkiB64 = spki,
        )
        assertTrue(
            pendingAttestationSourceKeyMatches(
                source,
                "A1B2C3D4E5F60708",
                spki,
            ),
        )
    }

    @Test
    fun sourceKeyReplacementRejectsFingerprintOnlyOrSpkiOnlyMatches() {
        val originalSpki = Base64.getEncoder().encodeToString(ByteArray(65) { 7 })
        val differentSpki = Base64.getEncoder().encodeToString(ByteArray(65) { 8 })
        val source = pending.copy(
            replacementSourceKeyFingerprint = "A1B2C3D4E5F60708",
            replacementSourcePublicKeySpkiB64 = originalSpki,
        )
        assertFalse(pendingAttestationSourceKeyMatches(source, "A1B2C3D4E5F60708", differentSpki))
        assertFalse(pendingAttestationSourceKeyMatches(source, "0011223344556677", originalSpki))
        assertFalse(
            pendingAttestationSourceKeyMatches(
                source.copy(replacementSourcePublicKeySpkiB64 = null),
                "A1B2C3D4E5F60708",
                originalSpki,
            ),
        )
        assertFalse(
            pendingAttestationSourceKeyMatches(
                source.copy(replacementSourceKeyFingerprint = null),
                "A1B2C3D4E5F60708",
                originalSpki,
            ),
        )
    }
}
