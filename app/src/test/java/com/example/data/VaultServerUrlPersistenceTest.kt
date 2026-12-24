package com.example.data

import android.util.Base64
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.BindingCipher
import com.example.security.InMemoryTokenVault
import com.example.security.PersistedDeviceBinding
import com.example.security.SecureBindingStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultServerUrlPersistenceTest {

    private class TestBindingCipher : BindingCipher {
        override fun encrypt(plaintext: ByteArray): String =
            Base64.encodeToString(plaintext, Base64.NO_WRAP)

        override fun decrypt(encodedPayload: String): ByteArray =
            Base64.decode(encodedPayload, Base64.NO_WRAP)

        override fun resetKey() = Unit
    }

    @Test
    fun selectedServerUrlPersistsWithoutRewritingExistingGrantOrigins() = runBlocking {
        val store = SecureBindingStore(
            context = RuntimeEnvironment.getApplication(),
            cipher = TestBindingCipher(),
        )
        store.clearBinding()

        val originalGrantOrigin = "https://previous-owner.example.com"
        val existingBinding = PersistedDeviceBinding(
            serverUrl = originalGrantOrigin,
            deviceId = "device-1",
            documentId = "document-1",
            activationRef = "activation-1",
            recipientLabel = "Recipient",
            documentTitle = "Protected PDF",
            ownerNote = "",
            pageCount = 3,
            keyFingerprint = "AA".repeat(32),
            keySecurityLevel = "SOFTWARE",
            keyAlias = "test-device-key",
        )
        try {
            store.saveBinding(existingBinding)

            val repository = VaultRepository(
                bindingStore = store,
                keyManager = AndroidKeystoreDeviceKeyManager(),
                tokenVault = InMemoryTokenVault(),
            )
            val selectedOrigin = "https://selected-server.example.com"
            repository.saveServerUrl(selectedOrigin)

            assertEquals(selectedOrigin, repository.loadSavedServerUrl())
            assertEquals(originalGrantOrigin, repository.loadBindings().single().serverUrl)
            assertFalse(repository.loadBindings().single().serverUrl == repository.loadSavedServerUrl())
        } finally {
            // Avoid leaking this test's API origin or grant into other test cases.
            store.saveServerUrl(VaultRepository.DEFAULT_PLACEHOLDER_URL)
            store.clearBinding()
        }
    }
}
