package com.example

import android.content.Context
import android.util.Base64
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.VaultRepository
import com.example.security.BindingCipher
import com.example.security.DeviceKeyMetadata
import com.example.security.DeviceSigningBackend
import com.example.security.InMemoryTokenVault
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import com.example.security.SecureBindingStore
import com.example.ui.v2.FolioVaultV2Theme
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.ViewerState
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolioVaultRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class JvmTestAesGcmCipher : BindingCipher {
        private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        private val rng = SecureRandom()

        override fun encrypt(plaintext: ByteArray): String {
            val iv = ByteArray(12).also { rng.nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plaintext)
            return Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
        }

        override fun decrypt(encodedPayload: String): ByteArray {
            val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
            val iv = combined.copyOfRange(0, 12)
            val ciphertext = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            return cipher.doFinal(ciphertext)
        }
    }

    private class StubSigningBackend : DeviceSigningBackend {
        override fun getOrCreateDeviceKey(alias: String) = DeviceKeyMetadata(
            alias = alias,
            publicKeySpkiB64 = "stub",
            fingerprint = "ABCD1234",
            securityLevel = KeySecurityLevel.TEE,
        )

        override fun signPayload(payload: ByteArray, alias: String): String = "sig"
        override fun deleteDeviceKey(alias: String) = Unit
    }

    private fun binding(
        deviceId: String = "dev-1",
        documentId: String = "doc-1",
        title: String = "Manuscript",
    ) = PersistedDeviceBinding(
        serverUrl = "https://api.example.com",
        deviceId = deviceId,
        documentId = documentId,
        activationRef = "REF-12AB",
        recipientLabel = "Recipient",
        documentTitle = title,
        ownerNote = "",
        pageCount = 5,
        keyFingerprint = "ABCDEF1234567890",
        keySecurityLevel = "TEE",
        keyAlias = "foliovault_device_signing_v1",
    )

    @Test
    fun `secure binding store restores encrypted grant metadata while tokens remain memory only`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SecureBindingStore(context, JvmTestAesGcmCipher())
        store.clearBinding()
        val tokenVault = InMemoryTokenVault()
        tokenVault.setRecipientToken("dev-1", "secret-jwt-24h", 9999999999L)
        tokenVault.setOwnerSession("owner-session-secret", 9999999999L, 7)

        val expected = binding()
        store.saveBinding(expected)

        assertEquals(expected, store.loadBinding())
        assertEquals("secret-jwt-24h", tokenVault.recipientToken("dev-1"))
        assertEquals("owner-session-secret", tokenVault.ownerSessionToken)
        assertNull(InMemoryTokenVault().recipientToken("dev-1"))
        assertNull(InMemoryTokenVault().ownerSessionToken)

        val persistedFile = File(context.filesDir, "datastore/foliovault_encrypted_prefs.preferences_pb")
        assertTrue("Encrypted DataStore record should exist after save", persistedFile.isFile)
        val persistedBytes = persistedFile.readBytes()
        val persistedText = String(persistedBytes, StandardCharsets.ISO_8859_1)
        assertFalse("Document metadata must not be persisted in plaintext", persistedText.contains(expected.documentTitle))
        assertFalse("Recipient access tokens must not be persisted", persistedText.contains("secret-jwt-24h"))
        assertFalse("Owner session tokens must not be persisted", persistedText.contains("owner-session-secret"))
    }

    @Test
    fun `secure binding store preserves and removes independent document grants`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SecureBindingStore(context, JvmTestAesGcmCipher())
        val first = binding(deviceId = "dev-grant-a", documentId = "doc-a", title = "Document A")
        val second = binding(deviceId = "dev-grant-b", documentId = "doc-b", title = "Document B")
        val replacement = binding(deviceId = "dev-grant-a-replacement", documentId = "doc-a", title = "Updated A")

        store.clearBinding()
        store.saveBinding(first)
        store.saveBinding(second)
        store.saveBinding(replacement)

        assertEquals(setOf("doc-a", "doc-b"), store.loadBindings().map { it.documentId }.toSet())
        assertEquals("Updated A", store.loadBindings().first { it.documentId == "doc-a" }.documentTitle)
        store.removeBinding("dev-grant-a-replacement")
        assertEquals(listOf("doc-b"), store.loadBindings().map { it.documentId })

        val tokens = InMemoryTokenVault()
        tokens.setRecipientToken("dev-grant-a", "token-a", 100L)
        tokens.setRecipientToken("dev-grant-b", "token-b", 200L)
        assertEquals("token-a", tokens.recipientToken("dev-grant-a"))
        assertEquals("token-b", tokens.recipientToken("dev-grant-b"))
        tokens.clearRecipientToken("dev-grant-a")
        assertNull(tokens.recipientToken("dev-grant-a"))
        assertEquals("token-b", tokens.recipientToken("dev-grant-b"))
    }

    @Test
    fun `repository requires https remotely and permits local emulator development host`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = VaultRepository(
            bindingStore = SecureBindingStore(context, JvmTestAesGcmCipher()),
            keyManager = StubSigningBackend(),
            tokenVault = InMemoryTokenVault(),
        )

        assertTrue(repository.currentServerUrlOrDefault("https://foliovault.onrender.com/").isSuccess)
        assertTrue(repository.currentServerUrlOrDefault("http://10.0.2.2:8000").isSuccess)
        assertFalse(repository.currentServerUrlOrDefault("http://foliovault.onrender.com").isSuccess)
    }

    @Test
    fun `recipient state requires secure window while viewing or entering activation code`() {
        assertFalse(RecipientUiState().shouldEnforceFlagSecure)
        assertTrue(RecipientUiState(viewer = ViewerState(isOpen = true)).shouldEnforceFlagSecure)
        assertTrue(RecipientUiState(activationCodeInput = "ABCD-1234").shouldEnforceFlagSecure)
        assertFalse(
            RecipientUiState(
                viewer = ViewerState(isOpen = false),
                activationCodeInput = "",
            ).shouldEnforceFlagSecure,
        )
    }

    @Test
    fun `current v2 light theme renders content`() {
        composeRule.setContent {
            FolioVaultV2Theme {
                Text("FolioVault current theme")
            }
        }

        composeRule.onNodeWithText("FolioVault current theme").assertIsDisplayed()
    }
}
