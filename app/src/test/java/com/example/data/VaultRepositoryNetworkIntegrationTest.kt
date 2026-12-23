package com.example.data

import android.graphics.Bitmap
import android.util.Base64
import com.example.security.BindingCipher
import com.example.security.DeviceKeyMetadata
import com.example.security.DeviceSigningBackend
import com.example.security.InMemoryTokenVault
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import com.example.security.SecureBindingStore
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultRepositoryNetworkIntegrationTest {

    @Test
    fun ownerLoginPostsPassphraseAndMfaCodeAndStoresSession() = runBlocking {
        val server = MockWebServer()
        server.start()
        val store = SecureBindingStore(RuntimeEnvironment.getApplication(), TestBindingCipher())
        val tokens = InMemoryTokenVault()
        val repository = VaultRepository(store, RecordingSigningBackend(), tokens)
        try {
            store.clearBinding()
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"session_token":"owner-session-token","expires_at":"2026-12-23T00:00:00Z","credential_version":7}""",
                    ),
            )

            val result = repository.ownerLogin(
                server.url("/").toString().trimEnd('/'),
                "owner-passphrase",
                "123456",
            )

            assertTrue(result is VaultResult.Success)
            assertEquals(7, (result as VaultResult.Success).data)
            assertEquals("owner-session-token", tokens.ownerSessionToken)

            val request = server.takeRequest(5, TimeUnit.SECONDS)
            assertNotNull(request)
            assertEquals("POST", request!!.method)
            assertEquals("/api/v1/owner/auth/login", request.path)
            val body = request.body.readUtf8()
            assertTrue(body.contains("\"passphrase\":\"owner-passphrase\""))
            assertTrue(body.contains("\"mfa_code\":\"123456\""))
        } finally {
            store.clearBinding()
            store.saveServerUrl(VaultRepository.DEFAULT_PLACEHOLDER_URL)
            tokens.clearOwnerSession()
            server.shutdown()
        }
    }

    @Test
    fun ownerPdfUploadReusesEncryptedIdempotencyKeyUntilServerConfirmsSuccess() = runBlocking {
        val server = MockWebServer()
        server.start()
        val serverUrl = server.url("/").toString().trimEnd('/')
        val store = SecureBindingStore(RuntimeEnvironment.getApplication(), TestBindingCipher())
        val tokens = InMemoryTokenVault()
        val repository = VaultRepository(store, RecordingSigningBackend(), tokens)
        val token = "owner-upload-session-token"
        tokens.setOwnerSession(token, System.currentTimeMillis() / 1000 + 3600, 1)
        val successBody = """{"document_id":"doc-upload-1","title":"Upload retry","recipient_label":"Alex","folder_id":null,"folder_name":null,"file_size_bytes":11,"page_count":1,"is_enabled":true,"created_at":"2026-12-23T00:00:00Z"}"""
        try {
            server.enqueue(
                MockResponse().setResponseCode(503)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"detail":{"code":"STORAGE_UNAVAILABLE","message":"Retry"}}"""),
            )
            server.enqueue(
                MockResponse().setResponseCode(201)
                    .setHeader("Content-Type", "application/json")
                    .setBody(successBody),
            )
            server.enqueue(
                MockResponse().setResponseCode(201)
                    .setHeader("Content-Type", "application/json")
                    .setBody(successBody.replace("doc-upload-1", "doc-upload-2")),
            )

            val args = mapOf(
                "serverUrl" to serverUrl,
                "fileName" to "retry.pdf",
                "title" to "Upload retry",
                "recipientLabel" to "Alex",
                "ownerNote" to "Private note",
                "sourceIdentity" to "content://provider/document/123",
            )
            val first = repository.ownerUploadPdf(
                serverUrl = args.getValue("serverUrl"),
                pdfBytes = "%PDF-sample".toByteArray(),
                fileName = args.getValue("fileName"),
                title = args.getValue("title"),
                recipientLabel = args.getValue("recipientLabel"),
                ownerNote = args.getValue("ownerNote"),
                sourceIdentity = args.getValue("sourceIdentity"),
            )
            assertTrue(first is VaultResult.Failure)
            val firstRequest = server.takeRequest(5, TimeUnit.SECONDS)
            assertNotNull(firstRequest)
            val firstKey = firstRequest!!.getHeader("Idempotency-Key")
            assertNotNull(firstKey)

            val second = repository.ownerUploadPdf(
                serverUrl = args.getValue("serverUrl"),
                pdfBytes = "%PDF-sample".toByteArray(),
                fileName = args.getValue("fileName"),
                title = args.getValue("title"),
                recipientLabel = args.getValue("recipientLabel"),
                ownerNote = args.getValue("ownerNote"),
                sourceIdentity = args.getValue("sourceIdentity"),
            )
            assertTrue(second is VaultResult.Success)
            val secondRequest = server.takeRequest(5, TimeUnit.SECONDS)
            assertNotNull(secondRequest)
            assertEquals(firstKey, secondRequest!!.getHeader("Idempotency-Key"))

            // A confirmed successful response clears only this operation's key,
            // allowing a deliberate future upload of the same PDF to be a new document.
            val third = repository.ownerUploadPdf(
                serverUrl = args.getValue("serverUrl"),
                pdfBytes = "%PDF-sample".toByteArray(),
                fileName = args.getValue("fileName"),
                title = args.getValue("title"),
                recipientLabel = args.getValue("recipientLabel"),
                ownerNote = args.getValue("ownerNote"),
                sourceIdentity = args.getValue("sourceIdentity"),
            )
            assertTrue(third is VaultResult.Success)
            val thirdRequest = server.takeRequest(5, TimeUnit.SECONDS)
            assertNotNull(thirdRequest)
            assertTrue(firstKey != thirdRequest!!.getHeader("Idempotency-Key"))
            assertEquals("Bearer $token", thirdRequest.getHeader("Authorization"))
        } finally {
            store.clearBinding()
            store.saveServerUrl(VaultRepository.DEFAULT_PLACEHOLDER_URL)
            tokens.clearOwnerSession()
            server.shutdown()
        }
    }

    @Test
    fun recipientPageFetchUsesDeviceProofAndDecodesServerRenderedImage() = runBlocking {
        val server = MockWebServer()
        server.start()
        val serverUrl = server.url("/").toString().trimEnd('/')
        val store = SecureBindingStore(RuntimeEnvironment.getApplication(), TestBindingCipher())
        val tokens = InMemoryTokenVault()
        val signer = RecordingSigningBackend()
        val repository = VaultRepository(store, signer, tokens)
        val binding = testBinding(serverUrl)

        try {
            store.clearBinding()
            store.saveBinding(binding)
            tokens.setRecipientToken(
                binding.deviceId,
                "recipient-session-token",
                System.currentTimeMillis() / 1000 + 3600,
            )

            val source = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            val png = ByteArrayOutputStream()
            assertTrue(source.compress(Bitmap.CompressFormat.PNG, 100, png))
            source.recycle()
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "image/png")
                    .setBody(Buffer().write(png.toByteArray())),
            )

            val result = repository.fetchProtectedPageBitmap(binding, 1)

            assertTrue(result is VaultResult.Success)
            val rendered = (result as VaultResult.Success).data
            assertEquals(2, rendered.width)
            assertEquals(2, rendered.height)
            rendered.recycle()

            val request = server.takeRequest(5, TimeUnit.SECONDS)
            assertNotNull(request)
            assertEquals("GET", request!!.method)
            assertEquals("/api/v1/documents/document-1/pages/1", request.path)
            assertEquals("Bearer recipient-session-token", request.getHeader("Authorization"))
            assertEquals("device-1", request.getHeader("X-Device-Id"))
            assertEquals("signed-request-proof", request.getHeader("X-Request-Signature"))
            assertNotNull(request.getHeader("X-Request-Timestamp"))
            assertNotNull(request.getHeader("X-Request-Nonce"))
            val signedPayload = signer.lastSignedPayload?.toString(Charsets.UTF_8).orEmpty()
            assertTrue(signedPayload.contains("/api/v1/documents/document-1/pages/1"))
        } finally {
            store.clearBinding()
            store.saveServerUrl(VaultRepository.DEFAULT_PLACEHOLDER_URL)
            tokens.clearRecipientTokens()
            server.shutdown()
        }
    }

    @Test
    fun recipientNotificationsUsesTheCanonicalProofPathForTheRetrofitRequest() = runBlocking {
        val server = MockWebServer()
        server.start()
        val serverUrl = server.url("/").toString().trimEnd('/')
        val store = SecureBindingStore(RuntimeEnvironment.getApplication(), TestBindingCipher())
        val tokens = InMemoryTokenVault()
        val signer = RecordingSigningBackend()
        val repository = VaultRepository(store, signer, tokens)
        val binding = testBinding(serverUrl)

        try {
            store.clearBinding()
            store.saveBinding(binding)
            tokens.setRecipientToken(
                binding.deviceId,
                "recipient-session-token",
                System.currentTimeMillis() / 1000 + 3600,
            )
            server.enqueue(
                MockResponse()
                    .setResponseCode(401)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"detail":"Unauthorized"}"""),
            )

            val result = repository.recipientNotifications(binding)

            assertTrue(result is VaultResult.Failure)
            val request = server.takeRequest(5, TimeUnit.SECONDS)
            assertNotNull(request)
            assertEquals("GET", request!!.method)
            assertEquals("/api/v1/documents/document-1/notifications", request.path)
            assertEquals("Bearer recipient-session-token", request.getHeader("Authorization"))
            assertEquals("device-1", request.getHeader("X-Device-Id"))
            assertEquals("signed-request-proof", request.getHeader("X-Request-Signature"))
            assertNotNull(request.getHeader("X-Request-Timestamp"))
            assertNotNull(request.getHeader("X-Request-Nonce"))
            val signedPayload = signer.lastSignedPayload?.toString(Charsets.UTF_8).orEmpty()
            assertTrue(signedPayload.contains("/api/v1/documents/document-1/notifications"))
        } finally {
            store.clearBinding()
            store.saveServerUrl(VaultRepository.DEFAULT_PLACEHOLDER_URL)
            tokens.clearRecipientTokens()
            server.shutdown()
        }
    }

    private fun testBinding(serverUrl: String) = PersistedDeviceBinding(
        serverUrl = serverUrl,
        deviceId = "device-1",
        documentId = "document-1",
        activationRef = "activation-1",
        recipientLabel = "recipient",
        documentTitle = "test.pdf",
        ownerNote = "",
        pageCount = 2,
        keyFingerprint = "A1B2C3D4E5F60718",
        keySecurityLevel = KeySecurityLevel.TEE.apiValue,
        keyAlias = "test-device-key",
    )

    private class TestBindingCipher : BindingCipher {
        override fun encrypt(plaintext: ByteArray): String =
            Base64.encodeToString(plaintext, Base64.NO_WRAP)

        override fun decrypt(encodedPayload: String): ByteArray =
            Base64.decode(encodedPayload, Base64.NO_WRAP)

        override fun resetKey() = Unit
    }

    private class RecordingSigningBackend : DeviceSigningBackend {
        var lastSignedPayload: ByteArray? = null

        private fun metadata(alias: String) = DeviceKeyMetadata(
            alias = alias,
            publicKeySpkiB64 = Base64.encodeToString(byteArrayOf(1, 2, 3), Base64.NO_WRAP),
            fingerprint = "A1B2C3D4E5F60718",
            securityLevel = KeySecurityLevel.TEE,
        )

        override fun getOrCreateDeviceKey(alias: String): DeviceKeyMetadata = metadata(alias)

        override fun getExistingDeviceKey(alias: String): DeviceKeyMetadata = metadata(alias)

        override fun signPayload(payload: ByteArray, alias: String): String {
            lastSignedPayload = payload.copyOf()
            return "signed-request-proof"
        }

        override fun deleteDeviceKey(alias: String) = Unit
    }
}
