package com.example.security

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecureBindingStorePersistenceTest {

    private lateinit var context: Context

    private class JvmTestBindingCipher : BindingCipher {
        private val key: SecretKey =
            KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        private val random = SecureRandom()

        override fun encrypt(plaintext: ByteArray): String {
            val iv = ByteArray(12).also(random::nextBytes)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plaintext)
            return Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
        }

        override fun decrypt(encodedPayload: String): ByteArray {
            val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
            require(combined.size > 28) { "Encrypted binding payload is too short." }
            val iv = combined.copyOfRange(0, 12)
            val ciphertext = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            return cipher.doFinal(ciphertext)
        }

        override fun resetKey() = Unit
    }

    private class RejectingBindingCipher : BindingCipher {
        override fun encrypt(plaintext: ByteArray): String =
            throw IllegalStateException("This test cipher is decrypt-only.")

        override fun decrypt(encodedPayload: String): ByteArray =
            throw IllegalArgumentException("Simulated encrypted grant integrity failure.")

        override fun resetKey() = Unit
    }

    @Before
    fun clearPreviousState() {
        context = RuntimeEnvironment.getApplication()
        runBlocking { context.folioVaultDataStore.edit { it.clear() } }
    }

    @After
    fun clearPersistedState() {
        runBlocking { context.folioVaultDataStore.edit { it.clear() } }
    }

    private fun binding(
        deviceId: String,
        documentId: String,
        title: String,
    ) = PersistedDeviceBinding(
        serverUrl = "https://owner.example.com",
        deviceId = deviceId,
        documentId = documentId,
        activationRef = "activation-$documentId",
        recipientLabel = "Recipient",
        documentTitle = title,
        ownerNote = "",
        pageCount = 3,
        keyFingerprint = "A1B2C3D4E5F60708",
        keySecurityLevel = "SOFTWARE",
        keyAlias = "test-key-$deviceId",
    )

    @Test
    fun encryptedGrantMetadataPersistsWhileSessionTokensRemainMemoryOnly() = runBlocking {
        val store = SecureBindingStore(context, JvmTestBindingCipher())
        val tokens = InMemoryTokenVault()
        val first = binding("device-one", "document-one", "Confidential document title")
        val second = binding("device-two", "document-two", "Second protected document")

        store.saveBinding(first)
        store.saveBinding(second)
        tokens.setRecipientToken("device-one", "recipient-secret-token", 9_999_999_999L)
        tokens.setOwnerSession("owner-secret-session", 9_999_999_999L, 4)

        assertEquals(listOf(first, second), store.loadBindings())
        assertEquals("recipient-secret-token", tokens.recipientToken("device-one"))
        assertEquals("owner-secret-session", tokens.ownerSessionToken)
        assertNull(InMemoryTokenVault().recipientToken("device-one"))
        assertNull(InMemoryTokenVault().ownerSessionToken)

        // Read back through DataStore's public Flow rather than assuming a
        // Robolectric-specific on-disk directory layout.
        val persistedPreferences = context.folioVaultDataStore.data.first()
        val persistedText = persistedPreferences.asMap().entries.joinToString("|") { (key, value) ->
            key.name + "=" + value.toString()
        }
        assertFalse("Document metadata must not be persisted as plaintext", persistedText.contains(first.documentTitle))
        assertFalse("Recipient tokens must not be persisted", persistedText.contains("recipient-secret-token"))
        assertFalse("Owner session tokens must not be persisted", persistedText.contains("owner-secret-session"))
    }

    @Test
    fun ownerUploadRequestIdentitySurvivesStoreRecreationAndClearsOnlyAfterConfirmation(): Unit = runBlocking {
        val cipher = JvmTestBindingCipher()
        val fingerprint = "a".repeat(64)
        val firstStore = SecureBindingStore(context, cipher)
        val firstRequestId = firstStore.getOrCreateOwnerUploadRequestId(fingerprint)
        assertEquals(firstRequestId, firstStore.getOrCreateOwnerUploadRequestId(fingerprint))

        val persisted = context.folioVaultDataStore.data.first().asMap().entries.joinToString("|") { (key, value) ->
            key.name + "=" + value.toString()
        }
        assertTrue(persisted.contains("owner_upload_request_ids_v1"))
        assertFalse("Upload fingerprints must be encrypted at rest", persisted.contains(fingerprint))
        assertFalse("Request UUIDs must be encrypted at rest", persisted.contains(firstRequestId))

        val restartedStore = SecureBindingStore(context, cipher)
        assertEquals(firstRequestId, restartedStore.getOrCreateOwnerUploadRequestId(fingerprint))
        assertTrue(restartedStore.clearOwnerUploadRequestId(fingerprint, firstRequestId))
        assertFalse(restartedStore.clearOwnerUploadRequestId(fingerprint, firstRequestId))
        val nextRequestId = restartedStore.getOrCreateOwnerUploadRequestId(fingerprint)
        assertNotEquals(firstRequestId, nextRequestId)
    }

    @Test
    fun corruptedOwnerUploadRetryIdentityFailsClosedRatherThanGeneratingANewKey(): Unit = runBlocking {
        val fingerprint = "b".repeat(64)
        val writer = SecureBindingStore(context, JvmTestBindingCipher())
        writer.getOrCreateOwnerUploadRequestId(fingerprint)
        val reader = SecureBindingStore(context, RejectingBindingCipher())
        assertThrows(LocalBindingDataUnavailableException::class.java) {
            runBlocking { reader.getOrCreateOwnerUploadRequestId(fingerprint) }
        }
    }

    @Test
    fun corruptedEncryptedGrantFailsClosedRatherThanReturningAnEmptyVault() {
        runBlocking {
            val writer = SecureBindingStore(context, JvmTestBindingCipher())
            writer.saveBinding(binding("device-corrupt", "document-corrupt", "Protected record"))

            val reader = SecureBindingStore(context, RejectingBindingCipher())
            assertThrows(LocalBindingDataUnavailableException::class.java) {
                runBlocking { reader.loadBindings() }
            }
        }
    }

    @Test
    fun independentDocumentGrantsCanBeReplacedAndRemovedWithoutAffectingOthers() = runBlocking {
        val store = SecureBindingStore(context, JvmTestBindingCipher())
        val first = binding("device-a", "document-a", "Document A")
        val second = binding("device-b", "document-b", "Document B")
        val replacement = binding("device-a-new", "document-a", "Updated Document A")

        store.saveBinding(first)
        store.saveBinding(second)
        store.saveBinding(replacement)

        val updated = store.loadBindings().associateBy { it.documentId }
        assertEquals(setOf("document-a", "document-b"), updated.keys)
        assertEquals("Updated Document A", updated.getValue("document-a").documentTitle)
        assertEquals("device-a-new", updated.getValue("document-a").deviceId)

        store.removeBinding("device-a-new")
        assertEquals(listOf("document-b"), store.loadBindings().map { it.documentId })
    }

    @Test
    fun pendingAttestationIsEncryptedAndCanBeRecoveredAfterStoreRecreation() = runBlocking {
        val cipher = JvmTestBindingCipher()
        val writer = SecureBindingStore(context, cipher)
        val challenge = ByteArray(32) { it.toByte() }
        val challengeB64 = Base64.encodeToString(challenge, Base64.NO_WRAP)
        val pending = PersistedPendingDeviceAttestation(
            serverUrl = "https://owner.example.com",
            activationCodeSha256 = "a".repeat(64),
            challengeId = "12345678-1234-1234-1234-123456789012",
            challengeB64 = challengeB64,
            expiresAtEpochSeconds = 9_999_999_999L,
            publicKeySpkiB64 = Base64.encodeToString(ByteArray(65) { 7 }, Base64.NO_WRAP),
            keyFingerprint = "A1B2C3D4E5F60708",
            keySecurityLevel = "TEE",
            certificateChainB64 = listOf(
                Base64.encodeToString("leaf-certificate".toByteArray(), Base64.NO_WRAP),
                Base64.encodeToString("root-certificate".toByteArray(), Base64.NO_WRAP),
            ),
        )

        writer.savePendingDeviceAttestation(pending)
        // A newly constructed store object models a process restart while the
        // Android Keystore-backed cipher and DataStore remain available.
        val recovered = SecureBindingStore(context, cipher).loadPendingDeviceAttestation()
        assertEquals(pending, recovered)

        val persistedText = context.folioVaultDataStore.data.first().asMap().entries.joinToString("|") { (key, value) ->
            key.name + "=" + value.toString()
        }
        assertFalse("The challenge must be encrypted at rest", persistedText.contains(challengeB64))
        assertFalse("No activation-code value is persisted", persistedText.contains("ABCD-EFGH-IJKL"))
        assertFalse("The local code association digest must also be encrypted", persistedText.contains("a".repeat(64)))

        SecureBindingStore(context, cipher).clearPendingDeviceAttestation()
        assertNull(SecureBindingStore(context, cipher).loadPendingDeviceAttestation())

        val proofOnly = pending.copy(
            certificateChainB64 = emptyList(),
            requiresCertificateAttestation = false,
        )
        SecureBindingStore(context, cipher).savePendingDeviceAttestation(proofOnly)
        assertEquals(
            "A same-key proof-only challenge must remain distinguishable from first-time certificate attestation.",
            proofOnly,
            SecureBindingStore(context, cipher).loadPendingDeviceAttestation(),
        )
    }

    @Test
    fun replacementIntentSurvivesStoreRecreationAndPromotesOnlyAfterCompleteMetadata() = runBlocking {
        val cipher = JvmTestBindingCipher()
        val store = SecureBindingStore(context, cipher)
        val original = PersistedPendingDeviceAttestation(
            serverUrl = "https://owner.example.com",
            activationCodeSha256 = "a".repeat(64),
            challengeId = "12345678-1234-1234-1234-123456789012",
            challengeB64 = Base64.encodeToString(ByteArray(32) { 1 }, Base64.NO_WRAP),
            expiresAtEpochSeconds = 1_000L,
        )
        val replacementIntent = PersistedPendingDeviceAttestation(
            serverUrl = "https://owner.example.com",
            activationCodeSha256 = "b".repeat(64),
            challengeId = "22345678-1234-1234-1234-123456789012",
            challengeB64 = Base64.encodeToString(ByteArray(32) { 2 }, Base64.NO_WRAP),
            expiresAtEpochSeconds = 2_000L,
            replacementSourceKeyFingerprint = "A1B2C3D4E5F60708",
            replacementSourcePublicKeySpkiB64 = Base64.encodeToString(ByteArray(65) { 4 }, Base64.NO_WRAP),
        )
        store.savePendingDeviceAttestation(original)
        store.savePendingDeviceAttestationReplacement(replacementIntent)

        val restartedStore = SecureBindingStore(context, cipher)
        assertEquals(original, restartedStore.loadPendingDeviceAttestation())
        assertEquals(replacementIntent, restartedStore.loadPendingDeviceAttestationReplacement())

        val incomplete = replacementIntent.copy(replacementSourceKeyFingerprint = null)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { restartedStore.promotePendingDeviceAttestationReplacement(incomplete) }
        }
        assertEquals(original, restartedStore.loadPendingDeviceAttestation())
        assertEquals(replacementIntent, restartedStore.loadPendingDeviceAttestationReplacement())

        val complete = replacementIntent.copy(
            publicKeySpkiB64 = Base64.encodeToString(ByteArray(65) { 7 }, Base64.NO_WRAP),
            keyFingerprint = "1122334455667788",
            keySecurityLevel = "TEE",
            certificateChainB64 = listOf(
                Base64.encodeToString("leaf-certificate".toByteArray(), Base64.NO_WRAP),
                Base64.encodeToString("root-certificate".toByteArray(), Base64.NO_WRAP),
            ),
            replacementSourceKeyFingerprint = null,
            replacementSourcePublicKeySpkiB64 = null,
        )
        restartedStore.savePendingDeviceAttestationReplacement(complete)
        restartedStore.promotePendingDeviceAttestationReplacement(complete)

        assertEquals(complete, restartedStore.loadPendingDeviceAttestation())
        assertNull(restartedStore.loadPendingDeviceAttestationReplacement())
    }

    @Test
    fun corruptedPendingAttestationFailsClosedAndCannotBeTreatedAsMissing() = runBlocking {
        val writer = SecureBindingStore(context, JvmTestBindingCipher())
        writer.savePendingDeviceAttestation(
            PersistedPendingDeviceAttestation(
                serverUrl = "https://owner.example.com",
                activationCodeSha256 = "b".repeat(64),
                challengeId = "12345678-1234-1234-1234-123456789012",
                challengeB64 = Base64.encodeToString(ByteArray(32) { 9 }, Base64.NO_WRAP),
                expiresAtEpochSeconds = 9_999_999_999L,
            ),
        )

        val reader = SecureBindingStore(context, RejectingBindingCipher())
        assertThrows(LocalBindingDataUnavailableException::class.java) {
            runBlocking { reader.loadPendingDeviceAttestation() }
        }
        Unit
    }

    @Test
    fun unrecoverableLocalResetRemovesPendingAttestationBeforeCipherRotation() = runBlocking {
        val cipher = JvmTestBindingCipher()
        val store = SecureBindingStore(context, cipher)
        store.savePendingDeviceAttestation(
            PersistedPendingDeviceAttestation(
                serverUrl = "https://owner.example.com",
                activationCodeSha256 = "c".repeat(64),
                challengeId = "12345678-1234-1234-1234-123456789012",
                challengeB64 = Base64.encodeToString(ByteArray(32) { 3 }, Base64.NO_WRAP),
                expiresAtEpochSeconds = 9_999_999_999L,
            ),
        )

        store.resetUnrecoverableLocalData()

        assertNull(store.loadPendingDeviceAttestation())
    }
}
