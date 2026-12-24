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
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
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
            val leafBytes = Base64.decode(attested.certificateChainB64.first(), Base64.DEFAULT)
            val leaf = CertificateFactory.getInstance("X.509")
                .generateCertificate(ByteArrayInputStream(leafBytes)) as X509Certificate
            val extension = leaf.getExtensionValue(ANDROID_KEY_ATTESTATION_EXTENSION_OID)
            assertNotNull("Leaf certificate must contain the Android Key Attestation extension.", extension)
            assertArrayEquals(
                "The attestation leaf certificate public key must match the generated Keystore SPKI.",
                Base64.decode(attested.deviceKey.publicKeySpkiB64, Base64.DEFAULT),
                leaf.publicKey.encoded,
            )
            val attestationSecurityLevel = extractAndroidAttestationSecurityLevel(extension!!)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val expectedAttestationLevel = when (attested.deviceKey.securityLevel.apiValue) {
                    "SOFTWARE" -> 0
                    "TEE" -> 1
                    "STRONGBOX" -> 2
                    else -> error("Unknown Android Keystore security level cannot establish attestation provenance.")
                }
                assertEquals(
                    "The certificate's attestationSecurityLevel must agree with Android Keystore KeyInfo.",
                    expectedAttestationLevel,
                    attestationSecurityLevel,
                )
            }
            if (!isEmulator) {
                assertTrue(
                    "Production attestation must be rooted in hardware security.",
                    attestationSecurityLevel in setOf(1, 2),
                )
            }
            assertArrayEquals(
                "The attestationChallenge field must exactly equal the server challenge.",
                challenge,
                extractAndroidAttestationChallenge(extension!!),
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

    private data class DerElement(
        val tag: Int,
        val value: ByteArray,
        val nextOffset: Int,
    )

    /**
     * Reads one canonical, definite-length DER element and rejects truncation,
     * indefinite lengths, non-minimal encodings and trailing/overflowing lengths.
     */
    private fun readDerElement(input: ByteArray, offset: Int): DerElement {
        require(offset >= 0 && offset + 2 <= input.size) { "Truncated DER element." }
        val tag = input[offset].toInt() and 0xff
        require((tag and 0x1f) != 0x1f) { "High-tag-number DER form is not accepted here." }
        val firstLength = input[offset + 1].toInt() and 0xff
        var cursor = offset + 2
        val length = if (firstLength < 0x80) {
            firstLength
        } else {
            val lengthBytes = firstLength and 0x7f
            require(lengthBytes in 1..4 && cursor + lengthBytes <= input.size) {
                "Invalid or truncated DER length."
            }
            require(input[cursor].toInt() != 0) { "Non-minimal DER length." }
            var decoded = 0L
            repeat(lengthBytes) {
                decoded = (decoded shl 8) or (input[cursor++].toInt() and 0xff).toLong()
            }
            require(decoded >= 0x80 && decoded <= Int.MAX_VALUE) { "Non-canonical or excessive DER length." }
            decoded.toInt()
        }
        val end = cursor + length
        require(end >= cursor && end <= input.size) { "DER value exceeds its enclosing buffer." }
        return DerElement(tag, input.copyOfRange(cursor, end), end)
    }

    /**
     * X509Certificate.getExtensionValue returns an outer DER OCTET STRING.
     * Its contents are the Android KeyDescription SEQUENCE:
     * INTEGER, ENUMERATED, INTEGER, ENUMERATED, OCTET STRING(attestationChallenge), ...
     */
    private fun extractAndroidAttestationChallenge(extensionValue: ByteArray): ByteArray {
        val outer = readDerElement(extensionValue, 0)
        require(outer.tag == 0x04 && outer.nextOffset == extensionValue.size) {
            "Invalid Android attestation extension wrapper."
        }
        val description = readDerElement(outer.value, 0)
        require(description.tag == 0x30 && description.nextOffset == outer.value.size) {
            "Invalid Android KeyDescription sequence."
        }
        var cursor = 0
        val expectedPrefixTags = intArrayOf(0x02, 0x0a, 0x02, 0x0a)
        expectedPrefixTags.forEach { expectedTag ->
            val field = readDerElement(description.value, cursor)
            require(field.tag == expectedTag && field.value.isNotEmpty()) {
                "Unexpected Android KeyDescription field ordering."
            }
            cursor = field.nextOffset
        }
        val challenge = readDerElement(description.value, cursor)
        require(challenge.tag == 0x04 && challenge.value.size == 32) {
            "Android attestation challenge must be a 32-byte OCTET STRING."
        }
        return challenge.value
    }

    private fun extractAndroidAttestationSecurityLevel(extensionValue: ByteArray): Int {
        val outer = readDerElement(extensionValue, 0)
        require(outer.tag == 0x04 && outer.nextOffset == extensionValue.size) {
            "Invalid Android attestation extension wrapper."
        }
        val description = readDerElement(outer.value, 0)
        require(description.tag == 0x30 && description.nextOffset == outer.value.size) {
            "Invalid Android KeyDescription sequence."
        }
        val version = readDerElement(description.value, 0)
        require(version.tag == 0x02 && version.value.isNotEmpty()) {
            "Invalid Android attestation version field."
        }
        val securityLevel = readDerElement(description.value, version.nextOffset)
        require(securityLevel.tag == 0x0a && securityLevel.value.size == 1) {
            "Invalid Android attestationSecurityLevel ENUMERATED field."
        }
        return securityLevel.value.single().toInt() and 0xff
    }

    private fun der(tag: Int, value: ByteArray): ByteArray {
        val length = value.size
        val encodedLength = when {
            length < 0x80 -> byteArrayOf(length.toByte())
            length <= 0xff -> byteArrayOf(0x81.toByte(), length.toByte())
            length <= 0xffff -> byteArrayOf(
                0x82.toByte(),
                (length ushr 8).toByte(),
                length.toByte(),
            )
            else -> error("Test DER fixture is unexpectedly large.")
        }
        return byteArrayOf(tag.toByte()) + encodedLength + value
    }

    private fun keyDescriptionExtension(challenge: ByteArray): ByteArray {
        val fields = listOf(
            der(0x02, byteArrayOf(4)),
            der(0x0a, byteArrayOf(2)),
            der(0x02, byteArrayOf(4)),
            der(0x0a, byteArrayOf(2)),
            der(0x04, challenge),
            der(0x04, byteArrayOf()),
            der(0x30, byteArrayOf()),
            der(0x30, byteArrayOf()),
        ).fold(ByteArray(0)) { acc, field -> acc + field }
        return der(0x04, der(0x30, fields))
    }

    @Test
    fun androidAttestationChallengeParserReadsTheExactKeyDescriptionField() {
        val expected = ByteArray(32) { (it * 7 + 3).toByte() }
        assertArrayEquals(expected, extractAndroidAttestationChallenge(keyDescriptionExtension(expected)))

        val otherFieldOnly = der(
            0x04,
            der(
                0x30,
                listOf(
                    der(0x02, byteArrayOf(4)),
                    der(0x0a, byteArrayOf(2)),
                    der(0x02, byteArrayOf(4)),
                    der(0x0a, byteArrayOf(2)),
                    der(0x04, ByteArray(32) { 0x55 }),
                    // The old raw-substring check would mistake uniqueId bytes for the challenge.
                    der(0x04, expected),
                ).fold(ByteArray(0)) { acc, field -> acc + field },
            ),
        )
        assertTrue(containsSequence(otherFieldOnly, expected))
        assertFalse(extractAndroidAttestationChallenge(otherFieldOnly).contentEquals(expected))
    }

    @Test
    fun androidAttestationChallengeParserRejectsMalformedDerAndWrongFieldOrder() {
        assertThrows(IllegalArgumentException::class.java) {
            extractAndroidAttestationChallenge(byteArrayOf(0x04, 0x82.toByte(), 0x01))
        }
        val wrongOrder = der(
            0x04,
            der(
                0x30,
                listOf(
                    der(0x02, byteArrayOf(4)),
                    der(0x02, byteArrayOf(2)),
                    der(0x02, byteArrayOf(4)),
                    der(0x0a, byteArrayOf(2)),
                    der(0x04, ByteArray(32)),
                ).fold(ByteArray(0)) { acc, field -> acc + field },
            ),
        )
        assertThrows(IllegalArgumentException::class.java) {
            extractAndroidAttestationChallenge(wrongOrder)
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
