package com.example

import android.security.keystore.KeyProperties
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.KeySecurityLevel
import com.example.security.RequestProofSigner
import java.nio.charset.StandardCharsets
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RequestProofSignerTest {

    @Test
    fun `canonical request payload matches length prefixed UTF8 specification`() {
        val payload = RequestProofSigner.buildCanonicalRequestPayload(
            method = "get",
            path = "/api/v1/documents/doc-1/pages/1",
            queryItems = listOf("z" to "2", "a" to "hello world"),
            deviceId = "dev-123",
            rawToken = "tok-abc",
            timestampSeconds = 1_764_316_800L,
            nonce = "0123456789abcdef0123456789abcdef",
        ).toString(StandardCharsets.UTF_8)

        val expectedTokenHash = RequestProofSigner.hashTokenB64Url("tok-abc")
        val lines = payload.split("\n")
        assertEquals(7, lines.size)
        assertEquals("3:GET", lines[0])
        assertEquals("31:/api/v1/documents/doc-1/pages/1", lines[1])
        assertEquals("19:a=hello%20world&z=2", lines[2])
        assertEquals("7:dev-123", lines[3])
        assertEquals("${expectedTokenHash.length}:$expectedTokenHash", lines[4])
        assertEquals("10:1764316800", lines[5])
        assertEquals("32:0123456789abcdef0123456789abcdef", lines[6])
    }

    @Test
    fun `ecdsa p256 signature over canonical payload verifies and rejects tampering`() {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"))
        val keyPair = kpg.generateKeyPair()

        val payload = RequestProofSigner.buildCanonicalRequestPayload(
            method = "GET",
            path = "/api/v1/documents/doc-1/pages/1",
            queryItems = emptyList(),
            deviceId = "dev-1",
            rawToken = "jwt-token",
            timestampSeconds = 1_764_316_800L,
            nonce = RequestProofSigner.generateNonceHex(),
        )

        val sigBytes = Signature.getInstance("SHA256withECDSA").apply {
            initSign(keyPair.private)
            update(payload)
        }.sign()

        val valid = Signature.getInstance("SHA256withECDSA").apply {
            initVerify(keyPair.public)
            update(payload)
        }.verify(sigBytes)
        assertTrue(valid)

        val tamperedPayload = RequestProofSigner.buildCanonicalRequestPayload(
            method = "GET",
            path = "/api/v1/documents/doc-1/pages/2",
            queryItems = emptyList(),
            deviceId = "dev-1",
            rawToken = "jwt-token",
            timestampSeconds = 1_764_316_800L,
            nonce = RequestProofSigner.generateNonceHex(),
        )
        val tamperedValid = Signature.getInstance("SHA256withECDSA").apply {
            initVerify(keyPair.public)
            update(tamperedPayload)
        }.verify(sigBytes)
        assertFalse(tamperedValid)
    }

    @Test
    fun `honest key security level classification covers strongbox tee software and unknown`() {
        assertEquals(
            KeySecurityLevel.STRONGBOX,
            AndroidKeystoreDeviceKeyManager.classifyApi31SecurityLevel(KeyProperties.SECURITY_LEVEL_STRONGBOX),
        )
        assertEquals(
            KeySecurityLevel.TEE,
            AndroidKeystoreDeviceKeyManager.classifyApi31SecurityLevel(KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT),
        )
        assertEquals(
            KeySecurityLevel.SOFTWARE,
            AndroidKeystoreDeviceKeyManager.classifyApi31SecurityLevel(KeyProperties.SECURITY_LEVEL_SOFTWARE),
        )
        assertEquals(
            KeySecurityLevel.UNKNOWN,
            AndroidKeystoreDeviceKeyManager.classifyApi31SecurityLevel(KeyProperties.SECURITY_LEVEL_UNKNOWN_SECURE),
        )
        assertEquals(
            KeySecurityLevel.UNKNOWN,
            AndroidKeystoreDeviceKeyManager.classifyApi31SecurityLevel(-99),
        )
        // Client-reported levels are not cryptographic attestation and must never be trusted as proof.
        assertFalse(KeySecurityLevel.SOFTWARE.isHardwareBacked)
        assertFalse(KeySecurityLevel.STRONGBOX.isHardwareBacked)
        assertFalse(KeySecurityLevel.TEE.isHardwareBacked)
    }
}
