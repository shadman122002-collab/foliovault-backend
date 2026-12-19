package com.example

import android.os.Build
import android.util.Base64
import com.example.security.AndroidKeystoreAesGcmCipher
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.DeviceKeyUnavailableException
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.security.cert.CertificateFactory
import java.security.KeyFactory
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class FolioVaultCryptographyInstrumentedTest {

    @Test
    fun androidKeystoreAttestationBindsTheServerChallengeAndPreservesIdentity() {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val isEmulator =
            fingerprint.contains("generic") ||
                model.contains("sdk_gphone") ||
                hardware == "ranchu" ||
                hardware == "goldfish"
        val alias = "foliovault_test_attested_${UUID.randomUUID().toString().replace("-", "")}"
        val manager = AndroidKeystoreDeviceKeyManager()
        val challenge = ByteArray(32).also { SecureRandom().nextBytes(it) }

        try {
            val attested = try {
                manager.getOrCreateAttestedDeviceKey(challenge, alias)
            } catch (error: DeviceKeyUnavailableException) {
                if (!isEmulator) throw error
                assertFalse(
                    "A device without attestation support must not retain an unusable key alias.",
                    runCatching { manager.getExistingDeviceKey(alias) }.isSuccess,
                )
                return
            }
            assertTrue("The attestation chain must contain a leaf and issuer.", attested.certificateChainB64.size in 2..8)
            if (!isEmulator) {
                assertTrue(
                    "Production activation accepts only hardware-backed key security levels.",
                    attested.deviceKey.securityLevel.apiValue in setOf("TEE", "STRONGBOX"),
                )
            }

            val leafBytes = Base64.decode(attested.certificateChainB64.first(), Base64.DEFAULT)
            val leaf = CertificateFactory.getInstance("X.509")
                .generateCertificate(ByteArrayInputStream(leafBytes)) as X509Certificate
            val extension = leaf.getExtensionValue(ANDROID_KEY_ATTESTATION_EXTENSION_OID)
            assertNotNull("Leaf certificate must contain the Android Key Attestation extension.", extension)
            assertTrue(
                "The exact server challenge must be embedded in the Android Key Attestation extension.",
                containsSequence(extension!!, challenge),
            )

            val recovered = manager.getExistingAttestedDeviceKey(alias)
            assertEquals(attested.deviceKey.publicKeySpkiB64, recovered.deviceKey.publicKeySpkiB64)
            assertEquals(attested.deviceKey.fingerprint, recovered.deviceKey.fingerprint)
            assertEquals(attested.certificateChainB64, recovered.certificateChainB64)

            val payload = "FolioVault attested device signing proof".toByteArray(StandardCharsets.UTF_8)
            val signatureBytes = Base64.decode(manager.signPayload(payload, alias), Base64.DEFAULT)
            val publicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(Base64.decode(attested.deviceKey.publicKeySpkiB64, Base64.DEFAULT)))
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(payload)
            assertTrue("The attested key must remain usable for request signing.", verifier.verify(signatureBytes))

            val replacementAttempt = runCatching {
                manager.getOrCreateAttestedDeviceKey(ByteArray(32) { (it + 1).toByte() }, alias)
            }
            assertTrue(
                "An existing device identity must never be replaced during attested-key creation.",
                replacementAttempt.exceptionOrNull() is DeviceKeyUnavailableException,
            )
            val afterRejectedReplacement = manager.getExistingAttestedDeviceKey(alias)
            assertEquals(attested.deviceKey.publicKeySpkiB64, afterRejectedReplacement.deviceKey.publicKeySpkiB64)
            assertEquals(attested.certificateChainB64, afterRejectedReplacement.certificateChainB64)
        } finally {
            challenge.fill(0)
            manager.deleteDeviceKey(alias)
        }
    }

    private fun containsSequence(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || needle.size > haystack.size) return false
        return (0..haystack.size - needle.size).any { start ->
            needle.indices.all { offset -> haystack[start + offset] == needle[offset] }
        }
    }

    @Test
    fun androidKeystoreP256KeySignsAndVerifiesRequestPayload() {
        val alias = "foliovault_test_ec_${UUID.randomUUID().toString().replace("-", "")}"
        val manager = AndroidKeystoreDeviceKeyManager()

        try {
            val metadata = manager.getOrCreateDeviceKey(alias)
            assertEquals("EC_P256_SHA256", metadata.algorithm)
            assertTrue(metadata.publicKeySpkiB64.isNotBlank())

            val publicKeyBytes = Base64.decode(metadata.publicKeySpkiB64, Base64.DEFAULT)
            val publicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(publicKeyBytes))
            assertTrue("Registered signing key must be an elliptic-curve key", publicKey is ECPublicKey)
            assertEquals(
                "Registered key must use the P-256 curve",
                256,
                (publicKey as ECPublicKey).params.order.bitLength(),
            )

            val payload = "FolioVault Android Keystore proof".toByteArray(StandardCharsets.UTF_8)
            val signatureBytes = Base64.decode(manager.signPayload(payload, alias), Base64.DEFAULT)
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(payload)
            assertTrue("Signature from Android Keystore must verify", verifier.verify(signatureBytes))

            verifier.initVerify(publicKey)
            verifier.update("modified FolioVault request".toByteArray(StandardCharsets.UTF_8))
            assertFalse("A modified request must not verify with the original signature", verifier.verify(signatureBytes))

            val existing = manager.getExistingDeviceKey(alias)
            assertEquals(metadata.publicKeySpkiB64, existing.publicKeySpkiB64)
            assertEquals(metadata.fingerprint, existing.fingerprint)
        } finally {
            manager.deleteDeviceKey(alias)
        }
    }

    @Test
    fun androidKeystoreAesGcmCipherRoundTripsAndRejectsTampering() {
        val alias = "foliovault_test_aes_${UUID.randomUUID().toString().replace("-", "")}"
        val cipher = AndroidKeystoreAesGcmCipher(alias)
        val plaintext = "Encrypted FolioVault binding metadata".toByteArray(StandardCharsets.UTF_8)

        try {
            val encrypted = cipher.encrypt(plaintext)
            assertNotEquals(
                "Encrypted payload must not equal the plaintext representation",
                String(plaintext, StandardCharsets.UTF_8),
                encrypted,
            )
            assertTrue(
                "Encrypted payload must decrypt to its original bytes",
                plaintext.contentEquals(cipher.decrypt(encrypted)),
            )
            assertNotEquals(
                "AES-GCM encryption must use a fresh nonce for repeated encryption",
                encrypted,
                cipher.encrypt(plaintext),
            )

            val tamperedBytes = Base64.decode(encrypted, Base64.NO_WRAP)
            tamperedBytes[tamperedBytes.lastIndex] =
                (tamperedBytes.last().toInt() xor 0x01).toByte()
            val tampered = Base64.encodeToString(tamperedBytes, Base64.NO_WRAP)
            org.junit.Assert.assertThrows(Exception::class.java) {
                cipher.decrypt(tampered)
            }
        } finally {
            cipher.resetKey()
        }
    }
    private companion object {
        const val ANDROID_KEY_ATTESTATION_EXTENSION_OID = "1.3.6.1.4.1.11129.2.1.17"
    }

}
