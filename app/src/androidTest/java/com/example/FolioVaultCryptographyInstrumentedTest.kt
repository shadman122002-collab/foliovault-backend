package com.example

import android.util.Base64
import com.example.security.AndroidKeystoreAesGcmCipher
import com.example.security.AndroidKeystoreDeviceKeyManager
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class FolioVaultCryptographyInstrumentedTest {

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
}
