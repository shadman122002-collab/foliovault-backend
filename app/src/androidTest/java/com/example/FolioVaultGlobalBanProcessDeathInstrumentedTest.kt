package com.example

import android.os.Build
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.security.AndroidKeystoreAesGcmCipher
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.DeviceSigningBackend
import com.example.security.PersistedDeviceBinding
import com.example.security.PersistedPendingDeviceAttestation
import com.example.security.SecureBindingStore
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Two-stage runtime acceptance. CI runs seed(), force-stops both application
 * and instrumentation packages, then starts a fresh runner for verify().
 * No UI Activity or screenshot route is launched.
 */
@RunWith(AndroidJUnit4::class)
class FolioVaultGlobalBanProcessDeathInstrumentedTest {

    @Test
    fun seedGlobalBanMarkerAndSigningKey() = runBlocking {
        assertRunsOnEmulator()
        val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        val store = SecureBindingStore(context)
        val keyManager = AndroidKeystoreDeviceKeyManager()
        val metadata = keyManager.getOrCreateDeviceKey(DEVICE_KEY_ALIAS)

        val originalGrant = PersistedDeviceBinding(
            serverUrl = SERVER_URL,
            deviceId = "process-death-device",
            documentId = "process-death-document",
            activationRef = "process-death-activation",
            recipientLabel = "Runtime acceptance",
            documentTitle = "Process-death acceptance",
            ownerNote = "",
            pageCount = 1,
            keyFingerprint = metadata.fingerprint,
            keySecurityLevel = metadata.securityLevel.apiValue,
            keyAlias = metadata.alias,
        )

        store.saveBinding(originalGrant)
        val pendingChallenge = ByteArray(32) { (it + 1).toByte() }
        val pendingAttestation = PersistedPendingDeviceAttestation(
            serverUrl = SERVER_URL,
            activationCodeSha256 = "a".repeat(64),
            challengeId = PENDING_CHALLENGE_ID,
            challengeB64 = Base64.encodeToString(pendingChallenge, Base64.NO_WRAP),
            expiresAtEpochSeconds = System.currentTimeMillis() / 1000L + 86_400L,
            publicKeySpkiB64 = metadata.publicKeySpkiB64,
            keyFingerprint = metadata.fingerprint,
            keySecurityLevel = metadata.securityLevel.apiValue,
            certificateChainB64 = listOf(
                Base64.encodeToString("synthetic-leaf".toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP),
                Base64.encodeToString("synthetic-root".toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP),
            ),
        )
        store.savePendingDeviceAttestation(pendingAttestation)

        // Persist a separate first-attestation replacement intent before the ban.
        // The second instrumentation process must recover both encrypted records.
        val replacementChallengeBytes = ByteArray(32) { (it + 41).toByte() }
        val pendingReplacement = PersistedPendingDeviceAttestation(
            serverUrl = SERVER_URL,
            activationCodeSha256 = "b".repeat(64),
            challengeId = "22345678-1234-1234-1234-123456789012",
            challengeB64 = Base64.encodeToString(replacementChallengeBytes, Base64.NO_WRAP),
            expiresAtEpochSeconds = System.currentTimeMillis() / 1000L + 86_400L,
            replacementSourceKeyFingerprint = metadata.fingerprint,
            replacementSourcePublicKeySpkiB64 = metadata.publicKeySpkiB64,
        )
        store.savePendingDeviceAttestationReplacement(pendingReplacement)
        replacementChallengeBytes.fill(0)
        store.markGlobalDeviceBan(SERVER_URL, metadata.fingerprint)

        val persistedMarker = store.loadGlobalDeviceBanMarker()
        assertEquals(SERVER_URL, persistedMarker?.serverUrl)
        assertEquals(metadata.fingerprint, persistedMarker?.keyFingerprint)

        val tombstoned = store.loadBindings().single()
        assertEquals(originalGrant.documentId, tombstoned.documentId)
        assertTrue("The previous grant must be tombstoned by a Global Device Ban.", tombstoned.isGlobalBanRevoked)
    }

    @Test
    fun verifyGlobalBanMarkerAndSigningKeyAfterProcessDeath() = runBlocking {
        assertRunsOnEmulator()
        val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        val store = SecureBindingStore(context)
        val keyManager = AndroidKeystoreDeviceKeyManager()

        val marker = store.loadGlobalDeviceBanMarker()
            ?: throw AssertionError("Global Device Ban marker did not survive process death.")
        assertEquals(SERVER_URL, marker.serverUrl)

        val persistedGrant = store.loadBindings().single()
        assertEquals("process-death-document", persistedGrant.documentId)
        assertTrue(
            "The previous Recipient grant must remain revoked after process death.",
            persistedGrant.isGlobalBanRevoked,
        )

        val pendingAttestation = store.loadPendingDeviceAttestation()
            ?: throw AssertionError("The encrypted pending Android attestation proof did not survive process death.")
        assertEquals(SERVER_URL, pendingAttestation.serverUrl)
        assertEquals("a".repeat(64), pendingAttestation.activationCodeSha256)
        assertEquals(PENDING_CHALLENGE_ID, pendingAttestation.challengeId)
        assertEquals(2, pendingAttestation.certificateChainB64.size)

        val originalKey = keyManager.getExistingDeviceKey(DEVICE_KEY_ALIAS)
        assertEquals(originalKey.publicKeySpkiB64, pendingAttestation.publicKeySpkiB64)
        assertEquals(originalKey.fingerprint, pendingAttestation.keyFingerprint)
        assertEquals(originalKey.securityLevel.apiValue, pendingAttestation.keySecurityLevel)
        assertEquals(
            "The Android Keystore signing-key identity must survive app process death.",
            marker.keyFingerprint,
            originalKey.fingerprint,
        )
        assertEquals(DEVICE_KEY_ALIAS, originalKey.alias)

        val replacementIntent = store.loadPendingDeviceAttestationReplacement()
            ?: throw AssertionError("Encrypted attestation replacement intent did not survive process death.")
        assertEquals(SERVER_URL, replacementIntent.serverUrl)
        assertEquals("b".repeat(64), replacementIntent.activationCodeSha256)
        assertEquals("22345678-1234-1234-1234-123456789012", replacementIntent.challengeId)
        assertEquals(originalKey.fingerprint, replacementIntent.replacementSourceKeyFingerprint)
        assertEquals(originalKey.publicKeySpkiB64, replacementIntent.replacementSourcePublicKeySpkiB64)
        assertTrue(
            "The Global Device Ban marker must remain authoritative beside the replacement intent.",
            marker.keyFingerprint.equals(replacementIntent.replacementSourceKeyFingerprint, ignoreCase = true),
        )

        val payload = "FolioVault global-ban process-death acceptance".toByteArray(StandardCharsets.UTF_8)
        val signature = Base64.decode(
            keyManager.signPayload(payload, DEVICE_KEY_ALIAS),
            Base64.DEFAULT,
        )
        val publicKey = KeyFactory.getInstance("EC").generatePublic(
            X509EncodedKeySpec(Base64.decode(originalKey.publicKeySpkiB64, Base64.DEFAULT)),
        )
        val verifier = Signature.getInstance("SHA256withECDSA")
        verifier.initVerify(publicKey)
        verifier.update(payload)
        assertTrue("The persisted Android Keystore key must still sign verifiable requests.", verifier.verify(signature))

        // Cleanup only after every persistence and recovery assertion succeeds.
        // On failure, retain the synthetic state for artifact-level diagnosis.
        store.clearPendingDeviceAttestation()
        store.clearBinding()
        keyManager.deleteDeviceKey(DEVICE_KEY_ALIAS)
        AndroidKeystoreAesGcmCipher().resetKey()
    }

    private fun assertRunsOnEmulator() {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val isEmulator =
            fingerprint.contains("generic") ||
                model.contains("sdk_gphone") ||
                hardware == "ranchu" ||
                hardware == "goldfish"
        assertTrue(
            "This destructive install-state acceptance test is restricted to a clean Android Emulator.",
            isEmulator,
        )
    }

    private companion object {
        const val SERVER_URL = "https://process-death.acceptance.invalid"
        const val DEVICE_KEY_ALIAS = DeviceSigningBackend.DEFAULT_DEVICE_KEY_ALIAS
        const val PENDING_CHALLENGE_ID = "12345678-1234-1234-1234-123456789012"
    }
}
