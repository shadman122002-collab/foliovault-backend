package com.example.security

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

        val persistedFile = File(
            context.filesDir,
            "datastore/foliovault_encrypted_prefs.preferences_pb",
        )
        assertTrue("Encrypted Preferences DataStore file should exist", persistedFile.isFile)
        val persistedBytes = persistedFile.readBytes()
        try {
            val persistedText = String(persistedBytes, StandardCharsets.ISO_8859_1)
            assertFalse("Document metadata must not be persisted as plaintext", persistedText.contains(first.documentTitle))
            assertFalse("Recipient tokens must not be persisted", persistedText.contains("recipient-secret-token"))
            assertFalse("Owner session tokens must not be persisted", persistedText.contains("owner-secret-session"))
        } finally {
            persistedBytes.fill(0)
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
}
