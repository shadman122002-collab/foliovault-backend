package com.example

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.InputStream
import android.graphics.Bitmap
import android.util.Base64
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeviceSummaryDto
import com.example.data.ChatMessageDto
import com.example.data.ChatRequestDto
import com.example.data.OwnerAccessEventDto
import com.example.data.OwnerAccessHistoryDto
import com.example.data.OwnerDocumentItemDto
import com.example.data.OwnerFolderDto
import com.example.data.OwnerGrantItemDto
import com.example.data.OwnerStorageFileDto
import com.example.data.OwnerStorageInventoryDto
import com.example.data.RecipientFolderDto
import com.example.data.RecipientFolderDocumentDto
import com.example.data.VaultRepository
import com.example.data.readPdfBytesBounded
import com.example.security.BindingCipher
import com.example.security.DeviceKeyMetadata
import com.example.security.DeviceSigningBackend
import com.example.security.InMemoryTokenVault
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import com.example.security.SecureBindingStore
import com.example.ui.screens.ActivationScreen
import com.example.ui.screens.DocumentVaultScreen
import com.example.ui.screens.ProtectedPageViewerScreen
import com.example.ui.screens.ChatThreadCard
import com.example.ui.screens.ChatInboxScreen
import com.example.ui.screens.ChatThreadLaunch
import com.example.ui.screens.VaultGuardianIdentityCard
import com.example.ui.screens.formatVaultActivationCode
import com.example.ui.screens.OwnerConsoleScreen
import com.example.ui.screens.batchUploadProgressFraction
import com.example.ui.screens.ownerOperationsBusy
import com.example.ui.screens.OfflineConnectionBanner
import com.example.ui.screens.StorageInventoryCard
import com.example.ui.theme.FolioVaultTheme
import com.example.ui.viewmodel.BoundGrantState
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.ChatThreadUiState
import com.example.ui.viewmodel.ChatUiState
import com.example.ui.viewmodel.OwnerChatTarget
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.ViewerState
import com.example.ui.viewmodel.uploadProgressPercent
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicReference
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolioVaultRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun editableText(tag: String): String =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun openRecipientLibrary() {
        composeRule.onNodeWithTag("recipient_section_tab_library").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun openOwnerLibrary() {
        composeRule.onNodeWithTag("owner_section_tab_library").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("owner_library_navigation").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }


    @Test
    fun batchProgressNeverClaimsCompletionBeforeBatchSuccessAndAvoidsOverflow() {
        assertEquals(0f, batchUploadProgressFraction(0L, 0L, 100L))
        assertEquals(0.5f, batchUploadProgressFraction(25L, 25L, 100L))
        assertEquals(0.999f, batchUploadProgressFraction(99L, 1L, 100L))
        assertEquals(0.999f, batchUploadProgressFraction(Long.MAX_VALUE / 2, Long.MAX_VALUE / 2, Long.MAX_VALUE))
        assertEquals(0.999f, batchUploadProgressFraction(Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE))
        assertEquals(0f, batchUploadProgressFraction(10L, 10L, 0L))
    }

    @Test
    fun uploadProgressPercentIsBoundedAndDoesNotFakeCompletionForUnknownSize() {
        assertEquals(0, uploadProgressPercent(0L, 100L))
        assertEquals(50, uploadProgressPercent(50L, 100L))
        assertEquals(99, uploadProgressPercent(99L, 100L))
        assertEquals(100, uploadProgressPercent(100L, 100L))
        assertEquals(99, uploadProgressPercent(150L, 100L))
        assertEquals(0, uploadProgressPercent(10L, 0L))
        assertEquals(0, uploadProgressPercent(-10L, 100L))
        assertEquals(50, uploadProgressPercent(Long.MAX_VALUE / 2, Long.MAX_VALUE))
        assertEquals(99, uploadProgressPercent(Long.MAX_VALUE - 1, Long.MAX_VALUE))
    }

    @Test
    fun boundedPdfReaderAcceptsAtLimitAndRejectsOversizeWithoutReadingUnbounded() {
        val limit = 32 * 1024
        val exactlyLimit = ByteArray(limit) { 0x41 }
        val accepted = readPdfBytesBounded(ByteArrayInputStream(exactlyLimit), limit)
        assertEquals(false, accepted.exceededLimit)
        assertEquals(limit, accepted.bytes?.size)
        assertEquals(exactlyLimit.toList(), accepted.bytes?.toList())

        val oversized = ByteArray(limit + 100_000) { 0x42 }
        val oversizedStream = ByteArrayInputStream(oversized)
        val rejected = readPdfBytesBounded(oversizedStream, limit)
        assertEquals(true, rejected.exceededLimit)
        assertEquals(null, rejected.bytes)
        // The reader must stop after the configured limit plus one detection byte.
        assertEquals(oversized.size - limit - 1, oversizedStream.available())
    }

    @Test
    fun boundedPdfReaderHandlesProviderZeroLengthReadsWithoutStalling() {
        val source = ByteArrayInputStream(byteArrayOf(10, 20, 30))
        val unusualProvider = object : InputStream() {
            private var returnZeroOnce = true
            override fun read(): Int = source.read()
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (returnZeroOnce) {
                    returnZeroOnce = false
                    return 0
                }
                return source.read(buffer, offset, length)
            }
        }
        val result = readPdfBytesBounded(unusualProvider, 16)
        assertEquals(false, result.exceededLimit)
        assertEquals(listOf<Byte>(10, 20, 30), result.bytes?.toList())
    }

    @Test
    fun boundedPdfReaderRejectsUnrepresentableLimitAndInvalidInitialCapacity() {
        val unrepresentableLimit = runCatching {
            readPdfBytesBounded(ByteArrayInputStream(byteArrayOf()), Int.MAX_VALUE)
        }.exceptionOrNull()
        assertTrue(unrepresentableLimit is IllegalArgumentException)

        val invalidCapacity = runCatching {
            readPdfBytesBounded(ByteArrayInputStream(byteArrayOf()), 8, initialCapacity = 0)
        }.exceptionOrNull()
        assertTrue(invalidCapacity is IllegalArgumentException)

        val invalidLimit = runCatching {
            readPdfBytesBounded(ByteArrayInputStream(byteArrayOf()), 0)
        }.exceptionOrNull()
        assertTrue(invalidLimit is IllegalArgumentException)
    }

    @Test
    fun boundedPdfReaderSupportsEmptyAndShortStreams() {
        val empty = readPdfBytesBounded(ByteArrayInputStream(byteArrayOf()), 64)
        assertEquals(false, empty.exceededLimit)
        assertEquals(0, empty.bytes?.size)

        val shortContent = byteArrayOf(1, 2, 3, 4, 5)
        val short = readPdfBytesBounded(ByteArrayInputStream(shortContent), 64)
        assertEquals(false, short.exceededLimit)
        assertEquals(shortContent.toList(), short.bytes?.toList())
    }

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

    @Test
    fun `secure binding store encrypts metadata and keeps tokens in RAM only`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SecureBindingStore(context, JvmTestAesGcmCipher())
        store.clearBinding()
        val tokenVault = InMemoryTokenVault()
        tokenVault.setRecipientToken("dev-1", "secret-jwt-24h", 9999999999L)

        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "dev-1",
            documentId = "doc-1",
            activationRef = "REF-12AB",
            recipientLabel = "Alex",
            documentTitle = "Manuscript",
            ownerNote = "Private",
            pageCount = 5,
            keyFingerprint = "ABCDEF1234567890",
            keySecurityLevel = "TEE",
            keyAlias = "foliovault_device_signing_v1",
        )
        store.saveBinding(binding)

        val loaded = store.loadBinding()
        assertNotNull(loaded)
        assertEquals(binding, loaded)

        val restartedVault = InMemoryTokenVault()
        assertNull(restartedVault.recipientToken("dev-1"))
    }

    @Test
    fun `owner session is encrypted and survives a fresh in-memory token vault`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testCipher = JvmTestAesGcmCipher()
        val store = SecureBindingStore(context, testCipher)
        store.clearOwnerSession()

        store.saveOwnerSession(
            token = "owner-session-secret",
            expiresAtEpochSec = 1_900_000_000L,
            credentialVersion = 4,
        )

        val restartedStore = SecureBindingStore(context, testCipher)
        val restored = restartedStore.loadOwnerSession()
        assertNotNull(restored)
        assertEquals("owner-session-secret", restored?.token)
        assertEquals(1_900_000_000L, restored?.expiresAtEpochSec)
        assertEquals(4, restored?.credentialVersion)

        restartedStore.clearOwnerSession()
        assertNull(store.loadOwnerSession())
    }

    @Test
    fun `secure binding store preserves multiple independent document grants`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SecureBindingStore(context, JvmTestAesGcmCipher())
        val first = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "dev-grant-a",
            documentId = "doc-a",
            activationRef = "REF-A",
            recipientLabel = "Recipient",
            documentTitle = "Document A",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "FINGERPRINT",
            keySecurityLevel = "TEE",
            keyAlias = "foliovault_device_signing_v1",
        )
        val second = first.copy(
            deviceId = "dev-grant-b",
            documentId = "doc-a",
            activationRef = "REF-B",
            recipientLabel = "Second recipient",
            documentTitle = "Document A shared",
        )
        store.clearBinding()
        store.saveBinding(first)
        store.saveBinding(second)

        val savedGrants = store.loadBindings()
        assertEquals(2, savedGrants.size)
        assertEquals(setOf("dev-grant-a", "dev-grant-b"), savedGrants.map { it.deviceId }.toSet())
        assertEquals(setOf("doc-a"), savedGrants.map { it.documentId }.toSet())
        assertEquals(setOf("Recipient", "Second recipient"), savedGrants.map { it.recipientLabel }.toSet())

        store.removeBinding("dev-grant-a")
        assertEquals(listOf("dev-grant-b"), store.loadBindings().map { it.deviceId })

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
    fun `repository enforces https for remote hosts and allows local emulator host`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = VaultRepository(
            bindingStore = SecureBindingStore(context, JvmTestAesGcmCipher()),
            keyManager = StubSigningBackend(),
            tokenVault = InMemoryTokenVault(),
        )
        assertTrue(repo.currentServerUrlOrDefault("https://foliovault.onrender.com/").isSuccess)
        assertTrue(repo.currentServerUrlOrDefault("http://10.0.2.2:8000").isSuccess)
        assertFalse(repo.currentServerUrlOrDefault("http://foliovault.onrender.com").isSuccess)
        assertFalse(repo.currentServerUrlOrDefault("https://user:pass@foliovault.onrender.com").isSuccess)
        assertFalse(repo.currentServerUrlOrDefault("https://foliovault.onrender.com/?token=secret").isSuccess)
        assertFalse(repo.currentServerUrlOrDefault("https://foliovault.onrender.com/#fragment").isSuccess)
        assertFalse(repo.currentServerUrlOrDefault("https://foliovault.onrender.com:65536").isSuccess)
    }

    @Test
    fun `vault activation keypad canonicalizes separators and limits safe characters`() {
        assertEquals("ABCD-EFGH-JKLM", formatVaultActivationCode("abcd-efgh-jklm"))
        assertEquals("ABCD-EFGH-JKLM", formatVaultActivationCode("ABCD-EFGH-JKLMXYZ"))
        assertEquals("ABCD-EFGH-JKLM", formatVaultActivationCode("ABCD!EFGH?JKLM"))
    }

    @Test
    fun `activation screen rejects localhost prefix lookalike server host`() {
        composeRule.setContent {
            FolioVaultTheme {
                ActivationScreen(
                    uiState = RecipientUiState(
                        serverUrl = "http://localhost.attacker.example",
                        screenState = RecipientScreenState.NeedsActivation,
                    ),
                    onServerUrlChange = {},
                    onActivationCodeChange = {},
                    onActivateClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("continue_to_vault").performClick()
        composeRule.onNodeWithText(
            "Use an HTTPS server URL. HTTP is allowed only for localhost development.",
        ).assertIsDisplayed()
        composeRule.onAllNodesWithTag("activation_code_input").assertCountEquals(0)
    }

    @Test
    fun `adding another PDF opens the integrated vault keypad without server setup`() {
        composeRule.setContent {
            FolioVaultTheme {
                ActivationScreen(
                    uiState = RecipientUiState(
                        serverUrl = "https://api.example.com",
                        screenState = RecipientScreenState.NeedsActivation,
                    ),
                    onServerUrlChange = {},
                    onActivationCodeChange = {},
                    onActivateClick = {},
                    onBackToVault = {},
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(2_500)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("activation_server_url_input").assertCountEquals(0)
        composeRule.onNodeWithTag("vault_integrated_keypad").assertIsDisplayed()
        composeRule.onNodeWithTag("activation_code_input").assertIsDisplayed()
        composeRule.onNodeWithTag("back_to_documents_button").assertIsDisplayed()
    }

    @Test
    fun `activation screen renders inputs and full alphabet keypad`() {
        val enteredCharacters = mutableListOf<String>()
        composeRule.setContent {
            FolioVaultTheme {
                ActivationScreen(
                    uiState = RecipientUiState(serverUrl = "https://api.example.com", screenState = RecipientScreenState.NeedsActivation),
                    onServerUrlChange = {},
                    onActivationCodeChange = { enteredCharacters.add(it) },
                    onActivateClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("activation_server_url_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("continue_to_vault").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(2_500)
        composeRule.waitForIdle()
        val vaultSemantics = composeRule.onNodeWithContentDescription(
            "Three-dimensional vault door with integrated digital keypad.",
        ).fetchSemanticsNode().config
        assertEquals("Sealed", vaultSemantics[SemanticsProperties.StateDescription])
        composeRule.onNodeWithTag("activation_code_input").assertIsDisplayed()
        composeRule.onNodeWithTag("activate_button").assertIsDisplayed()
        composeRule.onNodeWithTag("vault_letter_keypad_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        val keyBounds = composeRule.onNodeWithTag("vault_activation_key_A").performScrollTo().fetchSemanticsNode().boundsInRoot
        assertTrue(keyBounds.height >= with(composeRule.density) { 48.dp.toPx() })
        composeRule.onNodeWithTag("vault_activation_key_A").performClick()
        assertEquals("A", enteredCharacters.last())
        composeRule.onAllNodesWithText("VAULT UNLOCKED").assertCountEquals(0)
    }

    @Test
    fun `vault reveal shows only the supplied server-authorized binding and enters it`() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "vault-reveal-device",
            documentId = "vault-reveal-document",
            activationRef = "REF-VAULT-12345678",
            recipientLabel = "Assigned Recipient",
            documentTitle = "Assigned Protected PDF",
            ownerNote = "Course Vault",
            pageCount = 42,
            keyFingerprint = "TEST-FINGERPRINT",
            keySecurityLevel = "TEE",
            keyAlias = "foliovault_device_signing_v1",
        )
        var entered = false
        composeRule.setContent {
            FolioVaultTheme {
                ActivationScreen(
                    uiState = RecipientUiState(vaultRevealBinding = binding),
                    onServerUrlChange = {},
                    onActivationCodeChange = {},
                    onActivateClick = {},
                    onVaultRevealDismiss = { entered = true },
                )
            }
        }
        composeRule.waitUntil(2_500) {
            composeRule.onAllNodesWithText("VAULT UNLOCKED").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Course Vault").assertIsDisplayed()
        composeRule.onNodeWithText("DRAG TO INSPECT").assertIsDisplayed()
        composeRule.onNodeWithText("Assigned Protected PDF").assertIsDisplayed()
        composeRule.onNodeWithText("Assigned Recipient", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("VAULT REFERENCE  •  12345678").assertIsDisplayed()
        composeRule.onNodeWithText("The one-time access code was verified by the server.").assertIsDisplayed()
        val unlockedVaultSemantics = composeRule.onNodeWithContentDescription(
            "Interactive three-dimensional vault. Drag to rotate and pinch to zoom the view.",
        ).fetchSemanticsNode().config
        assertEquals("Unlocked", unlockedVaultSemantics[SemanticsProperties.StateDescription])
        composeRule.onNodeWithTag("vault_reveal_enter_button").performClick()
        assertTrue(entered)
    }

    @Test
    fun recipientNotificationMarkReadUsesItsOriginatingBinding() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "notification-device-1",
            documentId = "notification-document-1",
            activationRef = "REF-NOTIFICATION",
            recipientLabel = "Recipient",
            documentTitle = "Notification PDF",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "FINGERPRINT",
            keySecurityLevel = "TEE",
            keyAlias = "foliovault_device_signing_v1",
        )
        var markedBinding: PersistedDeviceBinding? = null
        var markedId: String? = null
        var openedNotification: com.example.data.AppNotificationDto? = null
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = listOf(binding),
                                activeTokenDeviceIds = setOf(binding.deviceId),
                                tokenExpiresAtEpochSec = mapOf(binding.deviceId to 9999999999L),
                            ),
                        ),
                        notifications = listOf(
                            com.example.data.AppNotificationDto(
                                notificationId = "notification-1",
                                notificationType = "RENEWAL_APPROVED",
                                title = "Access renewed",
                                body = "Your PDF access was renewed.",
                                isRead = false,
                                createdAt = "2026-12-01T00:00:00Z",
                                sourceBindingDeviceId = binding.deviceId,
                            ),
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = {},
                    onMarkNotificationRead = { source, notificationId ->
                        markedBinding = source
                        markedId = notificationId
                    },
                    onOpenNotification = { openedNotification = it },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("recipient_section_tab_activity").performClick()
        composeRule.onNodeWithTag("recipient_notification_mark_read").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_notification_mark_read").performClick()
        assertEquals(binding.deviceId, markedBinding?.deviceId)
        assertEquals("notification-1", markedId)
        composeRule.onNodeWithTag("recipient_notification_open_notification-1").performScrollTo().performClick()
        assertEquals("RENEWAL_APPROVED", openedNotification?.notificationType)
        composeRule.onNodeWithTag("recipient_section_tab_profile").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Document bindings (1)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Public-key fingerprint • FINGERPRINT").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `document vault renders revoked state clearly`() {
        val sampleBinding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "dev-1",
            documentId = "doc-1",
            activationRef = "REF-88AA",
            recipientLabel = "Alex",
            documentTitle = "Board Memo",
            ownerNote = "",
            pageCount = 3,
            keyFingerprint = "1234567890ABCDEF",
            keySecurityLevel = "STRONGBOX",
            keyAlias = "alias",
        )
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        screenState = RecipientScreenState.Revoked(
                            binding = sampleBinding,
                            reason = "Revoked by owner.",
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("revoked_state_card").assertIsDisplayed()
        composeRule.onNodeWithText("Device Authorization Revoked").assertIsDisplayed()
    }

    @Test
    fun `document vault lists independent grants and offers another activation`() {
        val first = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "device-a",
            documentId = "document-a",
            activationRef = "REF-A",
            recipientLabel = "Recipient",
            documentTitle = "Document A",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "FINGERPRINT-A",
            keySecurityLevel = "TEE",
            keyAlias = "foliovault_device_signing_v1",
        )
        val second = first.copy(
            deviceId = "device-b",
            documentId = "document-b",
            activationRef = "REF-B",
            documentTitle = "Document B",
            keyFingerprint = "FINGERPRINT-B",
        )
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = listOf(first, second),
                                activeTokenDeviceIds = emptySet(),
                                tokenExpiresAtEpochSec = emptyMap(),
                            ),
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithText("Document A", substring = false).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Document B", substring = false).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("add_another_document_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `empty recipient vault explains missing assignments and offers activation`() {
        var addDocumentCalled = false
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = emptyList(),
                                activeTokenDeviceIds = emptySet(),
                                tokenExpiresAtEpochSec = emptyMap(),
                            ),
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = { addDocumentCalled = true },
                )
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithText("No PDFs assigned yet").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "When the Owner shares a document with this device, it will appear in your private library here.",
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("empty_vault_add_document_button").performScrollTo().performClick()
        assertTrue(addDocumentCalled)
    }

    @Test
    fun `protected viewer hides content behind privacy veil when backgrounded`() {
        val bmp = Bitmap.createBitmap(100, 140, Bitmap.Config.ARGB_8888)
        composeRule.setContent {
            FolioVaultTheme {
                ProtectedPageViewerScreen(
                    documentTitle = "Confidential Draft",
                    activationRef = "REF-1122",
                    viewer = ViewerState(
                        isOpen = true,
                        isPrivacyVeilActive = true,
                        currentPage = 1,
                        totalPages = 2,
                        currentBitmap = bmp,
                    ),
                    onNavigatePage = {},
                    onRetryPage = {},
                    onClose = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("viewer_privacy_veil").assertIsDisplayed()
        bmp.recycle()
    }

    @Test
    fun `protected PDF viewer keeps continuous scroll and exposes bounded page navigation`() {
        val pageOne = Bitmap.createBitmap(100, 140, Bitmap.Config.ARGB_8888)
        val pageTwo = Bitmap.createBitmap(100, 140, Bitmap.Config.ARGB_8888)
        composeRule.setContent {
            FolioVaultTheme {
                ProtectedPageViewerScreen(
                    documentTitle = "Continuous PDF",
                    activationRef = "REF-CONTINUOUS",
                    viewer = ViewerState(
                        isOpen = true,
                        currentPage = 1,
                        totalPages = 2,
                        pageBitmaps = mapOf(1 to pageOne, 2 to pageTwo),
                    ),
                    onNavigatePage = {},
                    onRetryPage = {},
                    onClose = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("protected_pdf_continuous_viewer").assertIsDisplayed()
        composeRule.onNodeWithTag("protected_page_1").assertIsDisplayed()
        composeRule.onNodeWithTag("protected_pdf_continuous_viewer").performScrollToIndex(1)
        composeRule.onNodeWithTag("protected_page_2").assertIsDisplayed()
        composeRule.onAllNodesWithTag("viewer_prev_page_button").assertCountEquals(0)
        composeRule.onAllNodesWithTag("viewer_next_page_button").assertCountEquals(0)
        composeRule.onNodeWithTag("viewer_reader_controls").assertIsDisplayed()
        composeRule.onNodeWithTag("viewer_page_jump").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("viewer_page_jump_input").assertIsDisplayed()
        composeRule.onNodeWithTag("viewer_page_jump_confirm").assertIsDisplayed()
        composeRule.onNodeWithTag("viewer_page_jump_slider").assertIsDisplayed()
        val pageSliderSemantics = composeRule.onNodeWithTag("viewer_page_jump_slider").fetchSemanticsNode().config
        assertEquals("Page selector", pageSliderSemantics[SemanticsProperties.ContentDescription].first())
        assertEquals("Page 2 of 2", pageSliderSemantics[SemanticsProperties.StateDescription])
        composeRule.onNodeWithText("Cancel").performClick()

    }


    @Test
    fun `protected reader page slider remains bounded for very long documents`() {
        composeRule.setContent {
            FolioVaultTheme {
                ProtectedPageViewerScreen(
                    documentTitle = "Long document",
                    activationRef = "REF-LONG",
                    viewer = ViewerState(
                        isOpen = true,
                        currentPage = 1,
                        totalPages = 25_000,
                        pageBitmaps = emptyMap(),
                    ),
                    onNavigatePage = {},
                    onRetryPage = {},
                    onClose = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("viewer_page_jump").performClick()
        val pageSlider = composeRule.onNodeWithTag("viewer_page_jump_slider").fetchSemanticsNode().config
        assertEquals("Page selector", pageSlider[SemanticsProperties.ContentDescription].first())
        assertEquals("Page 1 of 25000", pageSlider[SemanticsProperties.StateDescription])
    }

    @Test
    fun protectedViewerRetriesTheExactFailedPageAndClosesBackToCaller() {
        val requestedPages = mutableListOf<Int>()
        var retryCurrentPageCalled = false
        var closed = false
        composeRule.setContent {
            FolioVaultTheme {
                ProtectedPageViewerScreen(
                    documentTitle = "Retry PDF",
                    activationRef = "REF-RETRY",
                    viewer = ViewerState(
                        isOpen = true,
                        currentPage = 1,
                        totalPages = 2,
                        pageErrors = mapOf(2 to "Temporary page rendering failure."),
                    ),
                    onNavigatePage = { requestedPages.add(it) },
                    onRetryPage = { retryCurrentPageCalled = true },
                    onClose = { closed = true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Temporary page rendering failure.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Retry this page").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, requestedPages.last())
        assertFalse(retryCurrentPageCalled)

        composeRule.onNodeWithContentDescription("Close protected viewer").performClick()
        assertTrue(closed)
    }

    @Test
    fun `app-wide privacy policy keeps FLAG_SECURE enabled outside viewer`() {
        val closedState = RecipientUiState(viewer = ViewerState(isOpen = false))
        val openState = RecipientUiState(viewer = ViewerState(isOpen = true))
        assertTrue(closedState.shouldEnforceFlagSecure)
        assertTrue(openState.shouldEnforceFlagSecure)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            assertTrue((activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0)
        } finally {
            controller.pause().stop().destroy()
        }
    }
    @Test
    fun `chat ban reset requires an explicit owner confirmation`() {
        var resetCalled = false
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "Recipient",
                    subtitle = "Protected PDF",
                    thread = ChatThreadUiState(error = "DEVICE_POLICY_BANNED: access blocked"),
                    isOwner = true,
                    onRefresh = {},
                    onResetLanguageBan = { resetCalled = true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Review and restore chat access").performClick()
        composeRule.onNodeWithText("Review FolioVault device ban?").assertIsDisplayed()
        assertFalse(resetCalled)
        composeRule.onNodeWithText("Restore FolioVault access").performClick()
        assertTrue(resetCalled)
    }

    @Test
    fun `owner revoke grant device and disable actions require confirmation`() {
        var revokedGrant: String? = null
        var revokedDevice: String? = null
        var toggledDocument: Boolean? = null
        var reissuedGrant: String? = null
        val device = DeviceSummaryDto(
            deviceId = "device-confirm",
            activationRef = "REF-CONFIRM",
            keyFingerprint = "AABBCC",
            keyAlgorithm = "EC_P256",
            keySecurityLevel = "UNKNOWN",
            deviceLabel = "Test handset",
            isRevoked = false,
            createdAt = "2026-11-30T00:00:00Z",
        )
        val document = OwnerDocumentItemDto(
            documentId = "doc-confirm",
            title = "Confidential PDF",
            recipientLabel = "Primary recipient",
            ownerNote = "",
            fileSizeBytes = 4096,
            pageCount = 3,
            isEnabled = true,
            createdAt = "2026-11-30T00:00:00Z",
            boundDevices = listOf(device),
            grants = listOf(
                OwnerGrantItemDto(
                    grantId = "grant-confirm",
                    recipientLabel = "Recipient A",
                    isRevoked = false,
                    boundDevices = listOf(device),
                ),
            ),
        )
        composeRule.setContent {
            FolioVaultTheme {
                OwnerConsoleScreen(
                    uiState = OwnerUiState(
                        isAuthenticated = true,
                        documents = listOf(document),
                        accessHistory = com.example.data.OwnerAccessHistoryDto(
                            totalCount = 1,
                            events = listOf(
                                com.example.data.OwnerAccessEventDto(
                                    eventId = "event-pdf-opened",
                                    eventType = "pdf_opened",
                                    documentId = "doc-recent-event",
                                    documentTitle = "Recent event PDF",
                                    recipientLabel = "Recipient A",
                                    deviceId = "device-confirm",
                                    deviceLabel = "Test handset",
                                    activationRef = "REF-CONFIRM",
                                    createdAt = "2026-12-01T10:00:00Z",
                                ),
                            ),
                        ),
                    ),
                    onServerUrlChange = {},
                    onPassphraseChange = {},
                    onSignIn = {},
                    onRefresh = {},
                    onRefreshStorage = {},
                    onDeleteOrphanStorageObject = {},
                    onRefreshHistory = {},
                    onClearHistory = {},
                    onUploadPdf = { _, _, _, _, _, _ -> false },
                    onGenerateCode = {},
                    onCreateRecipientGrant = { _, _ -> },
                    onReissueGrantCode = { reissuedGrant = it },
                    onRevokeRecipientGrant = { revokedGrant = it },
                    onDismissGeneratedCode = {},
                    onToggleDocumentAccess = { _, enabled -> toggledDocument = enabled },
                    onDeleteDocument = {},
                    onRevokeDevice = { revokedDevice = it },
                    onRotateCredential = { _, _ -> },
                    onRevokeAllSessions = {},
                    onSignOut = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Recent security activity").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("PDF opened").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Recent event PDF").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("owner_overview_view_access_history").performScrollTo().performClick()
        composeRule.onNodeWithText("Access History").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("owner_section_tab_library").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Confidential PDF").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Revoke Recipient").assertCountEquals(0)
        composeRule.onNodeWithTag("owner_document_grants_toggle").performScrollTo().performClick()
        composeRule.onNodeWithText("Revoke Recipient").assertExists()
        composeRule.onNodeWithText("Key AABBCC • Unverified Keystore Backing").assertExists()
        composeRule.onNodeWithText("Access: Expiry unknown").assertExists()

        composeRule.onNodeWithText("Revoke Recipient").performScrollTo().performClick()
        composeRule.onNodeWithText("Revoke recipient access?").assertIsDisplayed()
        assertNull(revokedGrant)
        composeRule.onNodeWithText("Revoke recipient").performClick()
        assertEquals("grant-confirm", revokedGrant)

        composeRule.onNodeWithTag("revoke_device_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Revoke this device binding?").assertIsDisplayed()
        assertNull(revokedDevice)
        composeRule.onNodeWithText("Revoke device").performClick()
        assertEquals("device-confirm", revokedDevice)

        composeRule.onNodeWithTag("toggle_doc_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Disable recipient access?").assertIsDisplayed()
        assertNull(toggledDocument)
        composeRule.onNodeWithText("Disable document").performClick()
        assertEquals(false, toggledDocument)

        composeRule.onNodeWithText("New Code").performScrollTo().performClick()
        composeRule.onNodeWithText("Issue a replacement activation code?").assertIsDisplayed()
        assertNull(reissuedGrant)
        composeRule.onNodeWithText("Issue new code").performClick()
        assertEquals("grant-confirm", reissuedGrant)
    }

    @Test
    fun `revoking all owner sessions requires a second confirmation`() {
        var revokeAllCalled = false
        composeRule.setContent {
            FolioVaultTheme {
                OwnerConsoleScreen(
                    uiState = OwnerUiState(isAuthenticated = true),
                    onServerUrlChange = {},
                    onPassphraseChange = {},
                    onSignIn = {},
                    onRefresh = {},
                    onRefreshStorage = {},
                    onDeleteOrphanStorageObject = {},
                    onRefreshHistory = {},
                    onClearHistory = {},
                    onUploadPdf = { _, _, _, _, _, _ -> false },
                    onGenerateCode = {},
                    onCreateRecipientGrant = { _, _ -> },
                    onReissueGrantCode = {},
                    onRevokeRecipientGrant = {},
                    onDismissGeneratedCode = {},
                    onToggleDocumentAccess = { _, _ -> },
                    onDeleteDocument = {},
                    onRevokeDevice = {},
                    onRotateCredential = { _, _ -> },
                    onRevokeAllSessions = { revokeAllCalled = true },
                    onSignOut = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Admin security settings").performClick()
        composeRule.onNodeWithText("Revoke All Active Sessions").performScrollTo().performClick()
        composeRule.onNodeWithText("Revoke all Owner sessions?").assertIsDisplayed()
        assertFalse(revokeAllCalled)
        composeRule.onNodeWithText("Revoke all sessions").performClick()
        assertTrue(revokeAllCalled)
    }

    @Test
    fun `recipient local unlink requires confirmation and explains server access remains active`() {
        var unlinkCalled = false
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "device-local-remove",
            documentId = "document-local-remove",
            activationRef = "REF-LOCAL",
            recipientLabel = "Recipient",
            documentTitle = "Local removal test",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "FINGERPRINT-LOCAL",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = listOf(binding),
                                activeTokenDeviceIds = emptySet(),
                                tokenExpiresAtEpochSec = emptyMap(),
                            ),
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = { unlinkCalled = true },
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithTag("unlink_device_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Remove this document from this app?").assertIsDisplayed()
        composeRule.onNodeWithTag(
            "unlink_server_access_warning",
            useUnmergedTree = true,
        ).assertIsDisplayed()
        assertFalse(unlinkCalled)
        composeRule.onNodeWithText("Remove locally").performClick()
        assertTrue(unlinkCalled)
    }

    @Test
    fun `owner credential rotation requires a final confirmation`() {
        var rotationCalled = false
        composeRule.setContent {
            FolioVaultTheme {
                OwnerConsoleScreen(
                    uiState = OwnerUiState(isAuthenticated = true),
                    onServerUrlChange = {},
                    onPassphraseChange = {},
                    onSignIn = {},
                    onRefresh = {},
                    onRefreshStorage = {},
                    onDeleteOrphanStorageObject = {},
                    onRefreshHistory = {},
                    onClearHistory = {},
                    onUploadPdf = { _, _, _, _, _, _ -> false },
                    onGenerateCode = {},
                    onCreateRecipientGrant = { _, _ -> },
                    onReissueGrantCode = {},
                    onRevokeRecipientGrant = {},
                    onDismissGeneratedCode = {},
                    onToggleDocumentAccess = { _, _ -> },
                    onDeleteDocument = {},
                    onRevokeDevice = {},
                    onRotateCredential = { _, _ -> rotationCalled = true },
                    onRevokeAllSessions = {},
                    onSignOut = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Admin security settings").performClick()
        composeRule.onNodeWithText("Current Passphrase").performScrollTo().performTextInput("current-owner-secret")
        composeRule.onNodeWithText("New Passphrase (14+ chars)").performScrollTo().performTextInput("A-new-owner-secret-2026")
        composeRule.onNodeWithText("Rotate Secret").performClick()
        composeRule.onNodeWithText("Rotate Owner credential?").assertIsDisplayed()
        assertFalse(rotationCalled)
        composeRule.onNodeWithText("Rotate credential").performClick()
        assertTrue(rotationCalled)
    }

    @Test
    fun `disabled recipient document local unlink also requires confirmation`() {
        var unlinkCalled = false
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "device-disabled-remove",
            documentId = "document-disabled-remove",
            activationRef = "REF-DISABLED",
            recipientLabel = "Recipient",
            documentTitle = "Disabled document",
            ownerNote = "",
            pageCount = 1,
            keyFingerprint = "FINGERPRINT-DISABLED",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        screenState = RecipientScreenState.Disabled(
                            binding = binding,
                            reason = "The Owner has paused this document.",
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = { unlinkCalled = true },
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("terminal_unlink_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Remove this document from this app?").assertIsDisplayed()
        assertFalse(unlinkCalled)
        composeRule.onNodeWithText("Remove locally").performClick()
        assertTrue(unlinkCalled)
    }


    @Test
    fun `FolioVault Owner profile shows verified sole-owner identity and live presence`() {
        composeRule.setContent {
            FolioVaultTheme {
                VaultGuardianIdentityCard(
                    isOnline = false,
                    lastActiveAt = "2026-11-30T07:22:00Z",
                )
            }
        }

        composeRule.onNodeWithText("FolioVault Owner").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("FolioVault Owner verified profile avatar").assertIsDisplayed()
        composeRule.onNodeWithText("FOUNDER & SOLE OWNER").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Verified Owner").assertIsDisplayed()
        composeRule.onNodeWithText("Offline").assertIsDisplayed()
        composeRule.onNodeWithText("Last active:", substring = true).assertIsDisplayed()
    }

    @Test
    fun `chat state selects newest request by timestamp and accepted conversation`() {
        val olderRejected = ChatRequestDto(
            requestId = "request-old",
            conversationId = "conversation-old",
            status = "rejected",
            initialMessage = "Earlier request",
            createdAt = "2026-11-30T07:20:00Z",
        )
        val newestAccepted = ChatRequestDto(
            requestId = "request-new",
            conversationId = "conversation-accepted",
            status = "accepted",
            initialMessage = "Latest request",
            createdAt = "2026-11-30T07:25:00Z",
        )
        val state = ChatThreadUiState(requests = listOf(olderRejected, newestAccepted))

        assertEquals("request-new", state.latestRequest?.requestId)
        assertEquals("conversation-accepted", state.conversationId)
        assertTrue(state.hasAcceptedRequest)
    }

    @Test
    fun `private chat renders aligned message content and seen state`() {
        val request = ChatRequestDto(
            requestId = "request-1",
            conversationId = "conversation-1",
            status = "accepted",
            initialMessage = "Hello",
            createdAt = "2026-11-30T07:20:00Z",
        )
        val message = ChatMessageDto(
            messageId = "message-1",
            senderRole = "owner",
            senderLabel = "FolioVault Owner",
            body = "Hello from Owner",
            moderationStatus = "approved",
            createdAt = "2026-11-30T07:22:00Z",
            readAt = "2026-11-30T07:23:00Z",
        )

        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "FolioVault Owner • Document",
                    subtitle = "Private conversation",
                    thread = ChatThreadUiState(
                        requests = listOf(request),
                        messages = listOf(message),
                    ),
                    isOwner = true,
                    onRefresh = {},
                    onSendMessage = {},
                )
            }
        }

        composeRule.onNodeWithTag("chat_message_history").performScrollToIndex(0)
        composeRule.onNodeWithText("Hello from Owner", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("chat_message_area").assertExists()
        composeRule.onNodeWithTag("chat_message_input").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_message_input").performTextInput("Draft retained after failed send")
        composeRule.onNodeWithTag("chat_send_message_button").performClick()
        composeRule.onNodeWithText("Draft retained after failed send").assertIsDisplayed()
        composeRule.onNodeWithText("Seen").assertExists()
        composeRule.onAllNodesWithText("Online").assertCountEquals(0)
    }


    @Test
    fun `inbox unread badge counts only server-unread messages from the other participant`() {
        val messages = listOf(
            ChatMessageDto(
                messageId = "unread-incoming",
                senderRole = "recipient",
                senderLabel = "Recipient A",
                body = "Please check this document",
                moderationStatus = "approved",
                createdAt = "2026-12-01T10:00:00Z",
                readAt = null,
            ),
            ChatMessageDto(
                messageId = "already-read-incoming",
                senderRole = "recipient",
                senderLabel = "Recipient A",
                body = "Thanks",
                moderationStatus = "approved",
                createdAt = "2026-12-01T10:01:00Z",
                readAt = "2026-12-01T10:02:00Z",
            ),
            ChatMessageDto(
                messageId = "outgoing-owner",
                senderRole = "owner",
                senderLabel = "FolioVault Owner",
                body = "Sent by Owner",
                moderationStatus = "approved",
                createdAt = "2026-12-01T10:03:00Z",
                readAt = null,
            ),
        )
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = true,
                    isOwnerAuthenticated = true,
                    recipientBindings = emptyList(),
                    ownerTargets = listOf(OwnerChatTarget("grant-unread", "Recipient A", "Document A")),
                    chatUiState = ChatUiState(
                        ownerThreads = mapOf(
                        "grant-unread" to ChatThreadUiState(
                            messages = messages,
                            reviewQueue = listOf(
                                ChatMessageDto(
                                    messageId = "unread-pending-review",
                                    senderRole = "recipient",
                                    senderLabel = "Recipient A",
                                    body = "Please review this message",
                                    moderationStatus = "pending_review",
                                    createdAt = "2026-12-01T10:04:00Z",
                                    readAt = null,
                                ),
                                ChatMessageDto(
                                    messageId = "already-read-pending-review",
                                    senderRole = "recipient",
                                    senderLabel = "Recipient A",
                                    body = "Previously reviewed",
                                    moderationStatus = "pending_review",
                                    createdAt = "2026-12-01T10:05:00Z",
                                    readAt = "2026-12-01T10:06:00Z",
                                ),
                            ),
                        ),
                    ),
                    ),
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { _, _ -> },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                )
            }
        }
        composeRule.onNodeWithText("2 unread").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `recipient Chat tab explains how private conversations become available`() {
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = false,
                    isOwnerAuthenticated = false,
                    recipientBindings = emptyList(),
                    ownerTargets = emptyList(),
                    chatUiState = ChatUiState(),
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { _, _ -> },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                )
            }
        }

        composeRule.onNodeWithText("Chats").assertIsDisplayed()
        composeRule.onNodeWithText("FolioVault Owner").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Activate an assigned document on this device to access its private conversation.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `recipient Chats inbox shows message request action`() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "recipient-device-request-ui",
            documentId = "recipient-document-request-ui",
            activationRef = "REQUEST-UI-REF",
            recipientLabel = "Recipient",
            documentTitle = "Shared Notes.pdf",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "REQUEST-UI-FINGERPRINT",
            keySecurityLevel = "TEE",
            keyAlias = "foliovault_device_signing_v1",
        )
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = false,
                    isOwnerAuthenticated = false,
                    recipientBindings = listOf(binding),
                    ownerTargets = emptyList(),
                    chatUiState = ChatUiState(
                        recipientThreads = mapOf(binding.deviceId to ChatThreadUiState()),
                    ),
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { _, _ -> },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                )
            }
        }

        composeRule.onNodeWithTag("chat_conversation_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Request message").assertExists()
        composeRule.onNodeWithTag("recipient_request_message").performClick()
        composeRule.onNodeWithTag("chat_back_to_inbox").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `offline banner is visible when internet validation is lost`() {
        composeRule.setContent {
            FolioVaultTheme {
                OfflineConnectionBanner(isInternetAvailable = false)
            }
        }

        composeRule.onNodeWithTag("offline_connection_banner").assertIsDisplayed()
        composeRule.onNodeWithText(
            "No internet connection. Some actions are unavailable; unsent changes have not been saved.",
        ).assertIsDisplayed()
    }

    @Test
    fun `recipient inbox keeps network errors visible beside request action`() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "recipient-device-offline-ui",
            documentId = "recipient-document-offline-ui",
            activationRef = "OFFLINE-UI-REF",
            recipientLabel = "Recipient",
            documentTitle = "Shared Notes.pdf",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "OFFLINE-UI-FINGERPRINT",
            keySecurityLevel = "TEE",
            keyAlias = "foliovault_device_signing_v1",
        )
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = false,
                    isOwnerAuthenticated = false,
                    recipientBindings = listOf(binding),
                    ownerTargets = emptyList(),
                    chatUiState = ChatUiState(
                        recipientThreads = mapOf(
                            binding.deviceId to ChatThreadUiState(error = "Network unavailable. Try again when online."),
                        ),
                    ),
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { _, _ -> },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                )
            }
        }

        composeRule.onNodeWithText("Network unavailable. Try again when online.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Request message").assertIsDisplayed()
    }

    @Test
    fun `Owner Chat tab requires an authenticated Owner session`() {
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = true,
                    isOwnerAuthenticated = false,
                    recipientBindings = emptyList(),
                    ownerTargets = emptyList(),
                    chatUiState = ChatUiState(),
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { _, _ -> },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                )
            }
        }

        composeRule.onNodeWithText("Use the Owner sign-in action to access private conversations.", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `Messenger inbox opens one selected conversation and returns to list`() {
        val target = OwnerChatTarget(
            grantId = "grant-ui-1",
            recipientLabel = "Alex Recipient",
            documentTitle = "Physics Notes.pdf",
        )
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = true,
                    isOwnerAuthenticated = true,
                    recipientBindings = emptyList(),
                    ownerTargets = listOf(target),
                    chatUiState = ChatUiState(
                        ownerThreads = mapOf("grant-ui-1" to ChatThreadUiState()),
                    ),
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { _, _ -> },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                )
            }
        }

        composeRule.onNodeWithText("Alex Recipient").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No chat request from this Recipient yet.").assertExists()
        composeRule.onNodeWithTag("chat_back_to_inbox").performClick()
        composeRule.onNodeWithText("Alex Recipient").assertIsDisplayed()
    }

    @Test
    fun `Owner Admin panel does not duplicate private chat cards`() {
        composeRule.setContent {
            FolioVaultTheme {
                OwnerConsoleScreen(
                    uiState = OwnerUiState(isAuthenticated = true),
                    onServerUrlChange = {},
                    onPassphraseChange = {},
                    onSignIn = {},
                    onRefresh = {},
                    onRefreshStorage = {},
                    onDeleteOrphanStorageObject = {},
                    onRefreshHistory = {},
                    onClearHistory = {},
                    onUploadPdf = { _, _, _, _, _, _ -> false },
                    onGenerateCode = {},
                    onCreateRecipientGrant = { _, _ -> },
                    onReissueGrantCode = {},
                    onRevokeRecipientGrant = {},
                    onDismissGeneratedCode = {},
                    onToggleDocumentAccess = { _, _ -> },
                    onDeleteDocument = {},
                    onRevokeDevice = {},
                    onRotateCredential = { _, _ -> },
                    onRevokeAllSessions = {},
                    onSignOut = {},
                )
            }
        }

        composeRule.onAllNodesWithText("Private Recipient Chats").assertCountEquals(0)
    }

    @Test
    fun `storage inventory hides raw encrypted object keys until advanced details are opened`() {
        val inventory = OwnerStorageInventoryDto(
            objectCount = 3,
            fileCount = 2,
            untrackedFileCount = 1,
            totalSizeBytes = 12288,
            files = listOf(
                OwnerStorageFileDto(
                    blobKey = "documents/course-pack.pdf.enc",
                    sizeBytes = 4096,
                    documentId = "doc-course-pack",
                    title = "Course pack PDF",
                    recipientLabel = "Recipient A",
                    isRegistered = true,
                    folderName = "Course Pack",
                ),
                OwnerStorageFileDto(
                    blobKey = "documents/unregistered-secret.enc",
                    sizeBytes = 8192,
                    title = "Unregistered encrypted object",
                    isRegistered = false,
                ),
            ),
        )
        composeRule.setContent {
            FolioVaultTheme {
                StorageInventoryCard(
                    inventory = inventory,
                    isBusy = false,
                    onRefresh = {},
                    onDeleteOrphan = {},
                )
            }
        }

        composeRule.onNodeWithText("Storage & privacy").assertIsDisplayed()
        composeRule.onAllNodesWithText("documents/unregistered-secret.enc").assertCountEquals(0)
        composeRule.onNodeWithText("Show advanced object details").performClick()
        composeRule.onNodeWithText("documents/unregistered-secret.enc", substring = true).assertExists()
        composeRule.onNodeWithText("Folder: Course Pack").assertExists()
        composeRule.onNodeWithText("Folder: Unregistered").assertExists()
    }


    @Test
    fun `owner profile dialog clearly explains session and device binding`() {
        var dismissed = false
        composeRule.setContent {
            FolioVaultTheme {
                OwnerProfileDialog(
                    isAuthenticated = true,
                    onDismiss = { dismissed = true },
                )
            }
        }
        composeRule.onNodeWithText("Shadman Sakib Sujat").assertIsDisplayed()
        composeRule.onNodeWithText("FOUNDER & SOLE OWNER").assertIsDisplayed()
        composeRule.onNodeWithText("Verified Owner identity").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("FolioVault Owner profile").assertIsDisplayed()
        composeRule.onNodeWithText(
            "The Owner identity and server permissions remain fixed; the profile photo is a local visual preference.",
        ).assertIsDisplayed()
        composeRule.onAllNodesWithText("Profile display name", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("Owner session: Authenticated").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Owner access uses an encrypted, time-limited session. Recipient document access is separately bound to a registered cryptographic device key.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        assertTrue(dismissed)
    }


    @Test
    fun `owner profile header action is accessible and invokes callback`() {
        var opened = false
        composeRule.setContent {
            FolioVaultTheme {
                OwnerProfileHeaderAction(onClick = { opened = true })
            }
        }
        composeRule.onNodeWithTag("owner_profile_action").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("Open Owner profile for Shadman Sakib Sujat").assertIsDisplayed()
        assertTrue(opened)
    }

    @Test
    fun `declined chat request keeps opening draft until server confirms`() {
        var submitted: String? = null
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "Owner",
                    subtitle = "Protected PDF",
                    thread = ChatThreadUiState(
                        requests = listOf(
                            ChatRequestDto(
                                requestId = "request-declined",
                                conversationId = "conversation-declined",
                                status = "rejected",
                                initialMessage = "Previous request",
                                createdAt = "2026-12-01T00:00:00Z",
                            ),
                        ),
                    ),
                    isOwner = false,
                    onRefresh = {},
                    onStartRequest = { submitted = it },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New opening message").performClick()
        composeRule.onNodeWithText("New opening message").performTextInput("Please reconsider my request")
        composeRule.onNodeWithText("Send New Request").performClick()
        assertEquals("Please reconsider my request", submitted)
        composeRule.onNodeWithText("Please reconsider my request").assertIsDisplayed()
    }

    @Test
    fun ownerChatCloseAndReopenActionsAreConnected() {
        val blockChanges = mutableListOf<Boolean>()
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = true,
                    isOwnerAuthenticated = true,
                    recipientBindings = emptyList(),
                    ownerTargets = listOf(OwnerChatTarget("grant-action", "Alice", "Physics Notes")),
                    chatUiState = ChatUiState(
                        ownerThreads = mapOf(
                            "grant-action" to ChatThreadUiState(
                                requests = listOf(
                                    ChatRequestDto(
                                        requestId = "request-action",
                                        conversationId = "conversation-action",
                                        status = "accepted",
                                        initialMessage = "Open chat",
                                        createdAt = "2026-12-01T00:00:00Z",
                                    ),
                                ),
                            ),
                        ),
                    ),
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { _, _ -> },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                    onSetOwnerChatBlocked = { _, _, blocked -> blockChanges.add(blocked) },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_conversation_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Close Chat").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Close this chat?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_chat_block").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(true), blockChanges)
        composeRule.onNodeWithText("Reopen Chat").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(true, false), blockChanges)
    }

    @Test
    fun `chat notification opens the conversation matching its conversation id`() {
        var refreshedGrant: String? = null
        var consumed = false
        val acceptedRequest = ChatRequestDto(
            requestId = "request-target",
            conversationId = "conversation-target",
            status = "accepted",
            initialMessage = "Hello",
            createdAt = "2026-12-02T00:00:00Z",
        )
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = true,
                    isOwnerAuthenticated = true,
                    recipientBindings = emptyList(),
                    ownerTargets = listOf(
                        OwnerChatTarget("grant-other", "Bob", "Other PDF"),
                        OwnerChatTarget("grant-target", "Alice", "Target PDF"),
                    ),
                    chatUiState = ChatUiState(
                        ownerThreads = mapOf("grant-target" to ChatThreadUiState(requests = listOf(acceptedRequest))),
                    ),
                    initialThreadLaunch = ChatThreadLaunch(isOwner = true, conversationId = "conversation-target"),
                    onConsumeInitialThreadLaunch = { consumed = true },
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { grantId, markRead ->
                        if (markRead) refreshedGrant = grantId
                    },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_selected_thread_header").assertIsDisplayed()
        composeRule.onNodeWithText("Alice").assertIsDisplayed()
        assertEquals("grant-target", refreshedGrant)
        assertTrue(consumed)
    }

    @Test
    fun selectedChatHeaderKeepsRefreshAction() {
        var refreshCount = 0
        composeRule.setContent {
            FolioVaultTheme {
                ChatInboxScreen(
                    isOwner = true,
                    isOwnerAuthenticated = true,
                    recipientBindings = emptyList(),
                    ownerTargets = listOf(OwnerChatTarget("grant-one", "Alice", "Physics Notes")),
                    chatUiState = ChatUiState(),
                    onRefreshRecipientChat = { _, _ -> },
                    onStartRecipientRequest = { _, _ -> },
                    onDecideOwnerRequest = { _, _, _ -> },
                    onSendRecipientMessage = { _, _, _ -> },
                    onReviewRecipientMessage = { _, _, _ -> },
                    onRefreshOwnerChat = { _, _ -> refreshCount++ },
                    onStartOwnerChat = { _, _ -> },
                    onSendOwnerMessage = { _, _, _ -> },
                    onReviewOwnerMessage = { _, _, _ -> },
                    onResetOwnerLanguageBan = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_conversation_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_back_to_inbox").assertIsDisplayed()
        assertEquals(1, refreshCount) // Opening the selected thread refreshes once.
        composeRule.onNodeWithText("Refresh").performClick()
        assertEquals(2, refreshCount)
    }

    @Test
    fun `chat inbox search filters recipients and document titles locally`() {
        composeRule.setContent {
            FolioVaultTheme {
                Box(
                    modifier = Modifier.width(360.dp).testTag("narrow_inbox_container"),
                ) {
                    ChatInboxScreen(
                        isOwner = true,
                        isOwnerAuthenticated = true,
                        recipientBindings = emptyList(),
                        ownerTargets = listOf(
                            OwnerChatTarget("grant-physics", "Alice", "Physics Notes"),
                            OwnerChatTarget("grant-history", "Bob", "History Notes"),
                        ),
                        chatUiState = ChatUiState(),
                        onRefreshRecipientChat = { _, _ -> },
                        onStartRecipientRequest = { _, _ -> },
                        onDecideOwnerRequest = { _, _, _ -> },
                        onSendRecipientMessage = { _, _, _ -> },
                        onReviewRecipientMessage = { _, _, _ -> },
                        onRefreshOwnerChat = { _, _ -> },
                        onStartOwnerChat = { _, _ -> },
                        onSendOwnerMessage = { _, _, _ -> },
                        onReviewOwnerMessage = { _, _, _ -> },
                        onResetOwnerLanguageBan = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val containerBounds = composeRule.onNodeWithTag("narrow_inbox_container").fetchSemanticsNode().boundsInRoot
        val searchBounds = composeRule.onNodeWithTag("chat_inbox_search").fetchSemanticsNode().boundsInRoot
        assertTrue("Search field must remain inside the 360dp inbox container", searchBounds.left >= containerBounds.left && searchBounds.right <= containerBounds.right)
        composeRule.onNodeWithText("Search recipient, document or message").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_inbox_search").performTextInput("Physics")
        composeRule.onNodeWithTag("chat_conversation_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Alice").assertExists()
        composeRule.onAllNodesWithText("Bob").assertCountEquals(0)
        composeRule.onNodeWithText("Physics Notes").assertExists()
    }

    @Test
    fun `sent draft clears when server echoes message into review queue`() {
        val threadState = mutableStateOf(
            ChatThreadUiState(
                requests = listOf(
                    ChatRequestDto(
                        requestId = "request-accepted",
                        conversationId = "conversation-accepted",
                        status = "accepted",
                        initialMessage = "Hello",
                        createdAt = "2026-12-01T00:00:00Z",
                    ),
                ),
            ),
        )
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "Owner",
                    subtitle = "Physics Notes",
                    thread = threadState.value,
                    isOwner = false,
                    onRefresh = {},
                    onSendMessage = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_message_input").performClick()
        composeRule.onNodeWithTag("chat_message_input").performTextInput("review me")
        composeRule.onNodeWithTag("chat_send_message_button").performClick()
        composeRule.waitForIdle()
        assertEquals("review me", editableText("chat_message_input"))

        threadState.value = threadState.value.copy(
            reviewQueue = listOf(
                ChatMessageDto(
                    messageId = "message-review-1",
                    senderRole = "recipient",
                    senderLabel = "Recipient",
                    body = "review me",
                    moderationStatus = "pending_review",
                    createdAt = "2026-12-01T00:01:00Z",
                ),
            ),
        )
        composeRule.waitForIdle()
        assertEquals("", editableText("chat_message_input"))
    }

    @Test
    fun chatThreadCanHideDuplicateHeader() {
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "FolioVault Owner",
                    subtitle = "Assigned PDF",
                    thread = ChatThreadUiState(),
                    isOwner = true,
                    showHeader = false,
                    onRefresh = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("FolioVault Owner").assertCountEquals(0)
        composeRule.onAllNodesWithText("Assigned PDF").assertCountEquals(0)
    }

    @Test
    fun chatComposerHidesAfterConfirmedBlock() {
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "FolioVault Owner",
                    subtitle = "Assigned PDF",
                    thread = ChatThreadUiState(
                        requests = listOf(
                            ChatRequestDto(
                                requestId = "request-closed",
                                conversationId = "conversation-closed",
                                status = "accepted",
                                initialMessage = "Open chat",
                                createdAt = "2026-12-01T00:00:00Z",
                            ),
                        ),
                        status = "Chat closed. PDF grant remains unchanged.",
                    ),
                    isOwner = true,
                    onRefresh = {},
                    onSendMessage = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chat closed. PDF grant remains unchanged.").assertIsDisplayed()
        composeRule.onAllNodesWithTag("chat_message_input").assertCountEquals(0)
    }

    @Test
    fun `chat composer is hidden until request is accepted`() {
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "Owner",
                    subtitle = "Protected PDF",
                    thread = ChatThreadUiState(
                        requests = listOf(
                            ChatRequestDto(
                                requestId = "request-pending",
                                conversationId = "conversation-pending",
                                status = "pending",
                                initialMessage = "Please enable chat",
                                createdAt = "2026-12-01T00:00:00Z",
                            ),
                        ),
                    ),
                    isOwner = false,
                    onRefresh = {},
                    onSendMessage = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your request is waiting for Owner approval.").assertIsDisplayed()
        composeRule.onAllNodesWithTag("chat_message_input").assertCountEquals(0)
    }

    @Test
    fun `chat draft does not carry across grant device state keys`() {
        val stateKey = mutableStateOf("device-a")
        val acceptedThread = ChatThreadUiState(
            requests = listOf(
                ChatRequestDto(
                    requestId = "request-accepted-key",
                    conversationId = "conversation-accepted-key",
                    status = "accepted",
                    initialMessage = "Hello",
                    createdAt = "2026-12-01T00:00:00Z",
                ),
            ),
        )
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "FolioVault Owner",
                    subtitle = "Document",
                    thread = acceptedThread,
                    isOwner = false,
                    stateKey = stateKey.value,
                    onRefresh = {},
                    onSendMessage = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_message_input").performClick()
        composeRule.onNodeWithTag("chat_message_input").performTextInput("private draft for device A")
        assertEquals("private draft for device A", editableText("chat_message_input"))
        stateKey.value = "device-b"
        composeRule.waitForIdle()
        assertEquals("", editableText("chat_message_input"))
    }


    @Test
    fun `chat inbox remains usable in dark theme at narrow width`() {
        composeRule.setContent {
            FolioVaultTheme(darkTheme = true) {
                Box(
                    modifier = Modifier.width(360.dp).testTag("dark_theme_inbox_container"),
                ) {
                    ChatInboxScreen(
                        isOwner = true,
                        isOwnerAuthenticated = true,
                        recipientBindings = emptyList(),
                        ownerTargets = listOf(
                            OwnerChatTarget("grant-physics", "Alice", "Physics Notes"),
                        ),
                        chatUiState = ChatUiState(),
                        onRefreshRecipientChat = { _, _ -> },
                        onStartRecipientRequest = { _, _ -> },
                        onDecideOwnerRequest = { _, _, _ -> },
                        onSendRecipientMessage = { _, _, _ -> },
                        onReviewRecipientMessage = { _, _, _ -> },
                        onRefreshOwnerChat = { _, _ -> },
                        onStartOwnerChat = { _, _ -> },
                        onSendOwnerMessage = { _, _, _ -> },
                        onReviewOwnerMessage = { _, _, _ -> },
                        onResetOwnerLanguageBan = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search recipient, document or message").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_conversation_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Alice").assertExists()
        val containerBounds = composeRule.onNodeWithTag("dark_theme_inbox_container").fetchSemanticsNode().boundsInRoot
        val searchBounds = composeRule.onNodeWithTag("chat_inbox_search").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Dark-theme search field must stay within the 360dp inbox",
            searchBounds.left >= containerBounds.left && searchBounds.right <= containerBounds.right,
        )
    }


    @Test
    fun `chat inbox stays inside a wider container and keeps controls available`() {
        composeRule.setContent {
            FolioVaultTheme {
                Box(
                    modifier = Modifier.width(600.dp).testTag("wide_inbox_container"),
                ) {
                    ChatInboxScreen(
                        isOwner = true,
                        isOwnerAuthenticated = true,
                        recipientBindings = emptyList(),
                        ownerTargets = listOf(
                            OwnerChatTarget("grant-wide", "Alice", "Physics Notes"),
                        ),
                        chatUiState = ChatUiState(),
                        onRefreshRecipientChat = { _, _ -> },
                        onStartRecipientRequest = { _, _ -> },
                        onDecideOwnerRequest = { _, _, _ -> },
                        onSendRecipientMessage = { _, _, _ -> },
                        onReviewRecipientMessage = { _, _, _ -> },
                        onRefreshOwnerChat = { _, _ -> },
                        onStartOwnerChat = { _, _ -> },
                        onSendOwnerMessage = { _, _, _ -> },
                        onReviewOwnerMessage = { _, _, _ -> },
                        onResetOwnerLanguageBan = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search recipient, document or message").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_conversation_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Alice").assertExists()
        composeRule.onNodeWithTag("chat_inbox_search").assertIsDisplayed()
        composeRule.onNodeWithText("Physics Notes").assertExists()
        val container = composeRule.onNodeWithTag("wide_inbox_container").fetchSemanticsNode().boundsInRoot
        val search = composeRule.onNodeWithTag("chat_inbox_search").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Search field must remain within the wider inbox container",
            search.left >= container.left && search.right <= container.right,
        )
    }


    @Test
    fun `chat inbox remains reachable with enlarged system text`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.5f)) {
                FolioVaultTheme {
                    Box(
                        modifier = Modifier.width(360.dp).testTag("large_text_inbox_container"),
                    ) {
                        ChatInboxScreen(
                            isOwner = true,
                            isOwnerAuthenticated = true,
                            recipientBindings = emptyList(),
                            ownerTargets = listOf(
                                OwnerChatTarget("grant-large-text", "Alice", "Physics Notes"),
                            ),
                            chatUiState = ChatUiState(),
                            onRefreshRecipientChat = { _, _ -> },
                            onStartRecipientRequest = { _, _ -> },
                            onDecideOwnerRequest = { _, _, _ -> },
                            onSendRecipientMessage = { _, _, _ -> },
                            onReviewRecipientMessage = { _, _, _ -> },
                            onRefreshOwnerChat = { _, _ -> },
                            onStartOwnerChat = { _, _ -> },
                            onSendOwnerMessage = { _, _, _ -> },
                            onReviewOwnerMessage = { _, _, _ -> },
                            onResetOwnerLanguageBan = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_inbox_search").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_conversation_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Alice").assertExists()
        composeRule.onNodeWithText("Physics Notes").assertExists()
    }


    @Test
    fun captureTemporaryBanIsShownAsBlockedInsteadOfAuthorized() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "device-capture-temp",
            documentId = "document-capture-temp",
            activationRef = "REF-TEMP",
            recipientLabel = "Recipient",
            documentTitle = "Temporary hold test",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "FINGERPRINT-TEMP",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        recipientFolders = listOf(
                            RecipientFolderDto(
                                folderId = "folder-temp",
                                name = "Restricted folder",
                                pdfCount = 1,
                                documents = listOf(
                                    RecipientFolderDocumentDto(
                                        documentId = binding.documentId,
                                        title = binding.documentTitle,
                                        fileSizeBytes = 2048,
                                        pageCount = binding.pageCount,
                                        activationRef = binding.activationRef,
                                        accessExpiresAt = "",
                                    ),
                                ),
                            ),
                        ),
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = listOf(binding),
                                activeTokenDeviceIds = setOf(binding.deviceId),
                                tokenExpiresAtEpochSec = emptyMap(),
                                accessIssues = mapOf(
                                    binding.deviceId to "FolioVault access is temporarily disabled after a reported screen-capture event.",
                                ),
                                accessIssueCodes = mapOf(binding.deviceId to "CAPTURE_TEMPORARY_BAN"),
                            ),
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithTag("recipient_folder_open_folder_folder-temp").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Temporary hold test").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_folder_issue_action_REF-TEMP").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_folder_access_status_REF-TEMP").assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_folder_issue_label_REF-TEMP").assertIsDisplayed()
        composeRule.onNodeWithTag("open_document_button").assertIsNotEnabled()
        composeRule.onAllNodesWithTag("renew_token_button").assertCountEquals(0)
        composeRule.onAllNodesWithTag("recipient_folder_request_renewal").assertCountEquals(0)
        composeRule.onNodeWithText("Open").performScrollTo().assertIsNotEnabled()
        composeRule.onAllNodesWithText("Authorized • REF-TEMP").assertCountEquals(0)
    }


    @Test
    fun `Owner dashboard header remains reachable on narrow large-text dark display`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.5f)) {
                FolioVaultTheme(darkTheme = true) {
                    Box(
                        modifier = Modifier.width(360.dp).testTag("owner_narrow_large_text_container"),
                    ) {
                        OwnerConsoleScreen(
                            uiState = OwnerUiState(
                            isAuthenticated = true,
                            accessHistory = OwnerAccessHistoryDto(
                                totalCount = 1,
                                events = listOf(
                                    OwnerAccessEventDto(
                                        eventId = "event-overview-1",
                                        eventType = "pdf_opened",
                                        documentId = "overview-doc",
                                        documentTitle = "Recent event PDF",
                                        recipientLabel = "Recipient A",
                                        deviceId = "overview-device",
                                        deviceLabel = "Pixel test",
                                        activationRef = "REF-OVERVIEW",
                                        createdAt = "2026-12-02T10:30:00Z",
                                    ),
                                ),
                            ),
                            storageInventory = OwnerStorageInventoryDto(
                                objectCount = 1,
                                fileCount = 1,
                                untrackedFileCount = 0,
                                totalSizeBytes = 4096,
                                files = listOf(
                                    OwnerStorageFileDto(
                                        blobKey = "documents/owner-folder-pdf.enc",
                                        sizeBytes = 4096,
                                        documentId = "owner-folder-pdf",
                                        title = "Course.pdf",
                                        recipientLabel = "Recipient A",
                                        isRegistered = true,
                                        folderName = "Course Pack",
                                    ),
                                ),
                            ),
                            folders = listOf(
                                OwnerFolderDto(
                                    folderId = "owner-folder-profile",
                                    name = "Course Pack",
                                    pdfCount = 1,
                                    documents = listOf(
                                        com.example.data.FolderDocumentDto(
                                            documentId = "owner-folder-pdf",
                                            title = "Course.pdf",
                                            fileSizeBytes = 4096,
                                            pageCount = 4,
                                            isEnabled = true,
                                            grants = listOf(
                                                com.example.data.FolderGrantDto(
                                                    grantId = "owner-folder-grant",
                                                    recipientLabel = "Recipient A",
                                                    isRevoked = false,
                                                    devices = listOf(
                                                        com.example.data.FolderDeviceDto(
                                                            deviceId = "owner-folder-device",
                                                            deviceLabel = "Pixel test",
                                                            isRevoked = false,
                                                            accessExpiresAt = "2026-12-04T00:00:00Z",
                                                        ),
                                                    ),
                                                ),
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                            onServerUrlChange = {},
                            onPassphraseChange = {},
                            onSignIn = {},
                            onRefresh = {},
                            onRefreshStorage = {},
                            onDeleteOrphanStorageObject = {},
                            onRefreshHistory = {},
                            onClearHistory = {},
                            onUploadPdf = { _, _, _, _, _, _ -> false },
                            onGenerateCode = {},
                            onCreateRecipientGrant = { _, _ -> },
                            onReissueGrantCode = {},
                            onRevokeRecipientGrant = {},
                            onDismissGeneratedCode = {},
                            onToggleDocumentAccess = { _, _ -> },
                            onDeleteDocument = {},
                            onRevokeDevice = {},
                            onRotateCredential = { _, _ -> },
                            onRevokeAllSessions = {},
                            onSignOut = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Validate the dashboard header while it is at its natural initial scroll position.
        // The subsequent Library/Folder assertions intentionally scroll this same workspace;
        // expecting the top-of-page header controls to remain visible after scrolling into
        // folder details would test scroll behavior rather than header reachability.
        composeRule.onNodeWithText("Your vault at a glance").assertIsDisplayed()
        composeRule.onNodeWithTag("owner_upload_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Refresh documents").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Admin security settings").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Sign out").assertIsDisplayed()

        val container = composeRule.onNodeWithTag("owner_narrow_large_text_container")
            .fetchSemanticsNode().boundsInRoot
        val title = composeRule.onNodeWithText("Your vault at a glance")
            .fetchSemanticsNode().boundsInRoot
        val upload = composeRule.onNodeWithTag("owner_upload_pdf_button")
            .fetchSemanticsNode().boundsInRoot
        val refresh = composeRule.onNodeWithContentDescription("Refresh documents")
            .fetchSemanticsNode().boundsInRoot
        val security = composeRule.onNodeWithContentDescription("Admin security settings")
            .fetchSemanticsNode().boundsInRoot
        val signOut = composeRule.onNodeWithContentDescription("Sign out")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Owner action row must begin below the title, not overlap it",
            refresh.top >= title.bottom && security.top >= title.bottom && signOut.top >= title.bottom,
        )
        assertTrue(
            "Owner header actions must remain inside the 360dp viewport",
            refresh.left >= container.left && refresh.right <= container.right &&
                security.left >= container.left && security.right <= container.right &&
                signOut.left >= container.left && signOut.right <= container.right,
        )
        assertTrue(
            "Owner dashboard title must remain inside the 360dp viewport",
            title.left >= container.left && title.right <= container.right,
        )
        assertTrue(
            "Owner upload CTA must remain inside the 360dp viewport",
            upload.left >= container.left && upload.right <= container.right,
        )

        openOwnerLibrary()
        composeRule.onNodeWithTag("owner_library_tab_folders").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("owner_folder_search").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("owner_folder_open_owner-folder-profile").performScrollTo().performClick()
        composeRule.onNodeWithText("Course Pack", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Course.pdf").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1 storage object(s) • 4.00 KB").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("PDF enabled").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Recipient: Recipient A • Grant active").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Device: Pixel test • Approved").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("owner_section_tab_profile").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("owner_section_tab_profile").assertIsSelected()
    }

    @Test
    fun ownerDashboardRemainsReachableIn600dpLandscapeWithLargeText() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.3f)) {
                FolioVaultTheme(darkTheme = true) {
                    Box(
                        modifier = Modifier.width(600.dp).height(360.dp)
                            .testTag("owner_landscape_container"),
                    ) {
                        OwnerConsoleScreen(
                            uiState = OwnerUiState(isAuthenticated = true),
                            onServerUrlChange = {},
                            onPassphraseChange = {},
                            onSignIn = {},
                            onRefresh = {},
                            onRefreshStorage = {},
                            onDeleteOrphanStorageObject = {},
                            onRefreshHistory = {},
                            onClearHistory = {},
                            onUploadPdf = { _, _, _, _, _, _ -> false },
                            onGenerateCode = {},
                            onCreateRecipientGrant = { _, _ -> },
                            onReissueGrantCode = {},
                            onRevokeRecipientGrant = {},
                            onDismissGeneratedCode = {},
                            onToggleDocumentAccess = { _, _ -> },
                            onDeleteDocument = {},
                            onRevokeDevice = {},
                            onRotateCredential = { _, _ -> },
                            onRevokeAllSessions = {},
                            onSignOut = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your vault at a glance").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Workspace overview").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("owner_upload_pdf_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Admin security settings").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Sign out").assertIsDisplayed()

        val container = composeRule.onNodeWithTag("owner_landscape_container")
            .fetchSemanticsNode().boundsInRoot
        val title = composeRule.onNodeWithText("Your vault at a glance")
            .fetchSemanticsNode().boundsInRoot
        val upload = composeRule.onNodeWithTag("owner_upload_pdf_button")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Owner title must remain within a 600dp landscape viewport",
            title.left >= container.left && title.right <= container.right,
        )
        assertTrue(
            "Owner upload action must remain within a 600dp landscape viewport",
            upload.left >= container.left && upload.right <= container.right,
        )
    }

    @Test
    fun recipientAssignedFolderShowsOnlyItsBoundDocument() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "folder-device-1",
            documentId = "folder-document-1",
            activationRef = "REF-FOLDER-1",
            recipientLabel = "Recipient",
            documentTitle = "Folder item.pdf",
            ownerNote = "",
            pageCount = 3,
            keyFingerprint = "FINGERPRINT-FOLDER-1",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        val otherBinding = binding.copy(
            deviceId = "folder-device-other",
            activationRef = "REF-FOLDER-OTHER",
        )
        var openedBinding: PersistedDeviceBinding? = null
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        recipientFolders = listOf(
                            RecipientFolderDto(
                                folderId = "folder-1",
                                name = "Course PDFs",
                                pdfCount = 1,
                                documents = listOf(
                                    RecipientFolderDocumentDto(
                                        documentId = binding.documentId,
                                        title = binding.documentTitle,
                                        fileSizeBytes = 4096,
                                        pageCount = binding.pageCount,
                                        activationRef = binding.activationRef,
                                        accessExpiresAt = "",
                                    ),
                                ),
                            ),
                        ),
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = listOf(otherBinding, binding),
                                activeTokenDeviceIds = setOf(binding.deviceId),
                                tokenExpiresAtEpochSec = emptyMap(),
                            ),
                        ),
                    ),
                    onOpenDocument = { openedBinding = it },
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithTag("recipient_folder_open_folder_folder-1").performScrollTo().performClick()
        composeRule.onNodeWithTag("recipient_folder_access_status_REF-FOLDER-1")
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Access active", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Course PDFs").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_folder_document_REF-FOLDER-1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_folder_open_REF-FOLDER-1").performClick()
        assertEquals("REF-FOLDER-1", openedBinding?.activationRef)
        composeRule.onNodeWithText("Documents in this folder").assertExists()
    }

    @Test
    fun recipientPermanentDeviceBanShowsOwnerReviewAndDisablesProtectedActions() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "device-permanent-ban",
            documentId = "document-permanent-ban",
            activationRef = "REF-PERMANENT",
            recipientLabel = "Recipient",
            documentTitle = "Permanent policy hold",
            ownerNote = "",
            pageCount = 4,
            keyFingerprint = "FINGERPRINT-PERMANENT",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        composeRule.setContent {
            FolioVaultTheme(darkTheme = true) {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        recipientFolders = listOf(
                            RecipientFolderDto(
                                folderId = "folder-permanent",
                                name = "Blocked folder",
                                pdfCount = 1,
                                documents = listOf(
                                    RecipientFolderDocumentDto(
                                        documentId = binding.documentId,
                                        title = binding.documentTitle,
                                        fileSizeBytes = 4096,
                                        pageCount = binding.pageCount,
                                        activationRef = binding.activationRef,
                                        accessExpiresAt = "2026-12-04T00:00:00Z",
                                    ),
                                ),
                            ),
                        ),
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = listOf(binding),
                                activeTokenDeviceIds = setOf(binding.deviceId),
                                tokenExpiresAtEpochSec = emptyMap(),
                                accessIssues = mapOf(binding.deviceId to "Access disabled for this registered device key."),
                                accessIssueCodes = mapOf(binding.deviceId to "DEVICE_POLICY_BANNED"),
                            ),
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithTag("recipient_folder_open_folder_folder-permanent").performScrollTo().performClick()
        composeRule.onNodeWithTag("recipient_folder_access_status_REF-PERMANENT")
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Access unavailable", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_folder_open_REF-PERMANENT").assertIsNotEnabled()
        composeRule.onNodeWithTag("recipient_folder_issue_label_REF-PERMANENT").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_folder_issue_action_REF-PERMANENT").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun recipientDisabledDocumentStateProvidesWorkingAvailabilityRetry() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "device-disabled-state",
            documentId = "document-disabled-state",
            activationRef = "REF-DISABLED",
            recipientLabel = "Recipient",
            documentTitle = "Disabled document",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "FINGERPRINT-DISABLED",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        var retryCalled = false
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        screenState = RecipientScreenState.Disabled(
                            binding = binding,
                            reason = "The Owner temporarily disabled this PDF.",
                        ),
                    ),
                    onOpenDocument = { retryCalled = it.documentId == binding.documentId },
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("disabled_state_card").assertIsDisplayed()
        composeRule.onNodeWithText("The Owner temporarily disabled this PDF.").assertIsDisplayed()
        composeRule.onNodeWithTag("retry_disabled_doc_button").performClick()
        assertTrue(retryCalled)
    }

    @Test
    fun ownerCanReviewRecipientMessageFromPendingChatQueue() {
        val request = ChatRequestDto(
            requestId = "request-review-owner",
            conversationId = "conversation-review-owner",
            status = "accepted",
            initialMessage = "Hello Owner",
            createdAt = "2026-12-01T12:00:00Z",
        )
        val pendingMessage = ChatMessageDto(
            messageId = "recipient-pending-message",
            senderRole = "recipient",
            senderLabel = "Recipient",
            body = "Please review this Recipient message.",
            moderationStatus = "pending_review",
            createdAt = "2026-12-01T12:01:00Z",
        )
        val decision = AtomicReference<Pair<String, Boolean>?>(null)
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "Recipient",
                    subtitle = "Course PDF",
                    thread = ChatThreadUiState(
                        requests = listOf(request),
                        reviewQueue = listOf(pendingMessage),
                        isBusy = false,
                    ),
                    isOwner = true,
                    onRefresh = {},
                    onReviewMessage = { id, approve -> decision.set(id to approve) },
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Messages awaiting your review").assertIsDisplayed()
        composeRule.onNodeWithText("Please review this Recipient message.").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_review_reject_recipient-pending-message").performClick()
        composeRule.waitForIdle()
        assertEquals("recipient-pending-message" to false, decision.get())
    }

    @Test
    fun recipientCanReviewOwnerMessageFromPendingChatQueue() {
        val request = ChatRequestDto(
            requestId = "request-review-recipient",
            conversationId = "conversation-review-recipient",
            status = "accepted",
            initialMessage = "Hello Recipient",
            createdAt = "2026-12-01T12:00:00Z",
        )
        val pendingMessage = ChatMessageDto(
            messageId = "owner-pending-message",
            senderRole = "owner",
            senderLabel = "FolioVault Owner",
            body = "Please review this Owner message.",
            moderationStatus = "pending_review",
            createdAt = "2026-12-01T12:01:00Z",
        )
        val decision = AtomicReference<Pair<String, Boolean>?>(null)
        composeRule.setContent {
            FolioVaultTheme {
                ChatThreadCard(
                    title = "FolioVault Owner",
                    subtitle = "Course PDF",
                    thread = ChatThreadUiState(
                        requests = listOf(request),
                        reviewQueue = listOf(pendingMessage),
                        isBusy = false,
                    ),
                    isOwner = false,
                    onRefresh = {},
                    onReviewMessage = { id, approve -> decision.set(id to approve) },
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Messages awaiting your review").assertIsDisplayed()
        composeRule.onNodeWithText("Please review this Owner message.").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_review_approve_owner-pending-message").performClick()
        composeRule.waitForIdle()
        assertEquals("owner-pending-message" to true, decision.get())
    }

    @Test
    fun ownerBatchUploadKeepsDashboardBusyBetweenSequentialFiles() {
        assertFalse(ownerOperationsBusy(isViewModelBusy = false, isBatchUploadActive = false))
        assertTrue(ownerOperationsBusy(isViewModelBusy = false, isBatchUploadActive = true))
        assertTrue(ownerOperationsBusy(isViewModelBusy = true, isBatchUploadActive = false))
        assertTrue(ownerOperationsBusy(isViewModelBusy = true, isBatchUploadActive = true))
    }

    @Test
    fun recipientFolderLayoutStaysWithin600dpLandscapeViewport() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "recipient-landscape-device",
            documentId = "recipient-landscape-document",
            activationRef = "REF-LANDSCAPE",
            recipientLabel = "Recipient",
            documentTitle = "Landscape course.pdf",
            ownerNote = "",
            pageCount = 5,
            keyFingerprint = "FINGERPRINT-LANDSCAPE",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.3f)) {
                FolioVaultTheme(darkTheme = true) {
                    Box(
                        modifier = Modifier.width(600.dp).height(360.dp)
                            .testTag("recipient_landscape_container"),
                    ) {
                        DocumentVaultScreen(
                            uiState = RecipientUiState(
                                recipientFolders = listOf(
                                    RecipientFolderDto(
                                        folderId = "recipient-landscape-folder",
                                        name = "A very long folder name for semester project materials and course PDFs",
                                        pdfCount = 1,
                                        documents = listOf(
                                            RecipientFolderDocumentDto(
                                                documentId = binding.documentId,
                                                title = binding.documentTitle,
                                                fileSizeBytes = 8192,
                                                pageCount = binding.pageCount,
                                                activationRef = binding.activationRef,
                                                accessExpiresAt = "",
                                            ),
                                        ),
                                    ),
                                ),
                                screenState = RecipientScreenState.BoundVault(
                                    BoundGrantState(
                                        bindings = listOf(binding),
                                        activeTokenDeviceIds = setOf(binding.deviceId),
                                        tokenExpiresAtEpochSec = emptyMap(),
                                    ),
                                ),
                            ),
                            onOpenDocument = {},
                            onRenewToken = {},
                            onUnlinkDevice = {},
                            onAddDocument = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithText(
            "A very long folder name for semester project materials and course PDFs",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
        val container = composeRule.onNodeWithTag("recipient_landscape_container")
            .fetchSemanticsNode().boundsInRoot
        val folderTitle = composeRule.onNodeWithText(
            "A very long folder name for semester project materials and course PDFs",
            substring = true,
        ).performScrollTo().fetchSemanticsNode().boundsInRoot
        val pdfCount = composeRule.onNodeWithText("1 PDF(s)", substring = false)
            .performScrollTo().fetchSemanticsNode().boundsInRoot
        val folderOpenButton = composeRule.onNodeWithTag("recipient_folder_open_folder_recipient-landscape-folder")
            .performScrollTo().fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Folder title must not overlap the PDF count pill: $folderTitle vs $pdfCount",
            folderTitle.right <= pdfCount.left,
        )
        assertTrue(
            "Folder title must remain within the landscape viewport: $folderTitle vs $container",
            folderTitle.left >= container.left && folderTitle.right <= container.right,
        )
        assertTrue(
            "PDF count pill must remain within the landscape viewport: $pdfCount vs $container",
            pdfCount.left >= container.left && pdfCount.right <= container.right,
        )
        assertTrue(
            "Folder open action must remain within the 600dp landscape viewport: $folderOpenButton vs $container",
            folderOpenButton.left >= container.left && folderOpenButton.right <= container.right,
        )
    }


    @Test
    fun recipientExpiredSessionExplainsOwnerApprovalAndRequestsRenewalForItsDevice() {
        val binding = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "renewal-request-device",
            documentId = "renewal-request-document",
            activationRef = "REF-RENEWAL-REQUEST",
            recipientLabel = "Recipient",
            documentTitle = "Renewal course PDF",
            ownerNote = "",
            pageCount = 6,
            keyFingerprint = "FINGERPRINT-RENEWAL-REQUEST",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        var requestedDevice: String? = null
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = listOf(binding),
                                activeTokenDeviceIds = emptySet(),
                                tokenExpiresAtEpochSec = mapOf(binding.deviceId to 1L),
                            ),
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = { requestedDevice = it.deviceId },
                    onUnlinkDevice = {},
                    onAddDocument = {},
                )
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithText("Session expired • Owner approval required").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("renew_token_button").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(binding.deviceId, requestedDevice)
    }


    @Test
    fun ownerRenewalNotificationOpensSpecificApprovalDialog() {
        val document = OwnerDocumentItemDto(
            documentId = "owner-renewal-document",
            title = "Renewal PDF",
            recipientLabel = "Recipient A",
            ownerNote = "",
            fileSizeBytes = 4096,
            pageCount = 3,
            isEnabled = true,
            createdAt = "2026-12-01T00:00:00Z",
            boundDevices = emptyList(),
            grants = emptyList(),
        )
        val request = com.example.data.OwnerRenewalRequestDto(
            requestId = "renewal-request-1",
            grantId = "renewal-grant-1",
            documentId = document.documentId,
            documentTitle = document.title,
            recipientLabel = "Recipient A",
            deviceId = "renewal-device-1",
            deviceLabel = "Recipient phone",
            status = "PENDING",
            requestedAt = "2026-12-02T10:00:00Z",
        )
        val notification = com.example.data.AppNotificationDto(
            notificationId = "owner-renewal-notification",
            notificationType = "RENEWAL_REQUEST",
            title = "Recipient access renewal requested",
            body = "A Recipient requested renewal.",
            relatedId = request.requestId,
            isRead = false,
            createdAt = "2026-12-02T10:00:00Z",
        )
        var decision: Pair<String, Boolean>? = null
        composeRule.setContent {
            FolioVaultTheme {
                OwnerConsoleScreen(
                    uiState = OwnerUiState(
                        isAuthenticated = true,
                        documents = listOf(document),
                        renewalRequests = listOf(request),
                        notifications = listOf(notification),
                    ),
                    onServerUrlChange = {},
                    onPassphraseChange = {},
                    onSignIn = {},
                    onRefresh = {},
                    onRefreshStorage = {},
                    onDeleteOrphanStorageObject = {},
                    onRefreshHistory = {},
                    onClearHistory = {},
                    onUploadPdf = { _, _, _, _, _, _ -> false },
                    onGenerateCode = {},
                    onCreateRecipientGrant = { _, _ -> },
                    onReissueGrantCode = {},
                    onRevokeRecipientGrant = {},
                    onDismissGeneratedCode = {},
                    onToggleDocumentAccess = { _, _ -> },
                    onDeleteDocument = {},
                    onRevokeDevice = {},
                    onRotateCredential = { _, _ -> },
                    onRevokeAllSessions = {},
                    onSignOut = {},
                    onDecideRenewalRequest = { id, approve -> decision = id to approve },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("owner_section_tab_activity").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("owner_section_tab_activity").fetchSemanticsNodes().any {
                it.config.getOrNull(SemanticsProperties.Selected) == true
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("owner_notification_open_owner-renewal-notification")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("owner_notification_open_owner-renewal-notification")
            .performScrollTo().performClick()
        composeRule.onNodeWithText("Review renewal request").assertIsDisplayed()
        composeRule.onNodeWithText("Approve 24 hours").performClick()
        assertEquals(request.requestId to true, decision)
    }


    @Test
    fun protectedViewerFastScrollRequestsVisiblePagesInLongPdf() {
        val visiblePages = mutableListOf<Int>()
        composeRule.setContent {
            FolioVaultTheme {
                ProtectedPageViewerScreen(
                    documentTitle = "Long PDF",
                    activationRef = "REF-LONG-PDF",
                    viewer = ViewerState(
                        isOpen = true,
                        currentPage = 1,
                        totalPages = 250,
                        isLoadingPage = true,
                    ),
                    onNavigatePage = {},
                    onRetryPage = {},
                    onClose = {},
                    onRequestPage = {},
                    onPageVisible = { visiblePages.add(it) },
                )
            }
        }
        composeRule.waitForIdle()
        val viewer = composeRule.onNodeWithTag("protected_pdf_continuous_viewer")
        viewer.performScrollToIndex(99)
        composeRule.waitForIdle()
        viewer.performScrollToIndex(199)
        composeRule.waitForIdle()
        viewer.performScrollToIndex(249)
        composeRule.waitForIdle()
        assertTrue("Fast scrolling must request the final visible page", visiblePages.contains(250))
        composeRule.onNodeWithText("Loading page 250").assertExists()
    }

    @Test
    fun recipientCanOpenDifferentPdfsInOneFolderAndReturnToFolderList() {
        val first = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "folder-multi-device-a",
            documentId = "folder-multi-document-a",
            activationRef = "REF-MULTI-A",
            recipientLabel = "Recipient",
            documentTitle = "PDF A",
            ownerNote = "",
            pageCount = 2,
            keyFingerprint = "FINGERPRINT-A",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        val second = PersistedDeviceBinding(
            serverUrl = "https://api.example.com",
            deviceId = "folder-multi-device-b",
            documentId = "folder-multi-document-b",
            activationRef = "REF-MULTI-B",
            recipientLabel = "Recipient",
            documentTitle = "PDF B",
            ownerNote = "",
            pageCount = 3,
            keyFingerprint = "FINGERPRINT-B",
            keySecurityLevel = "UNKNOWN",
            keyAlias = "foliovault_device_signing_v1",
        )
        composeRule.setContent {
            val workspaceStateHolder = rememberSaveableStateHolder()
            var selectedBinding by remember { mutableStateOf<PersistedDeviceBinding?>(null) }
            FolioVaultTheme {
                val selected = selectedBinding
                if (selected == null) {
                    workspaceStateHolder.SaveableStateProvider("recipient-workspace") {
                    DocumentVaultScreen(
                        uiState = RecipientUiState(
                            recipientFolders = listOf(
                                RecipientFolderDto(
                                    folderId = "folder-multi",
                                    name = "Two PDF folder",
                                    pdfCount = 2,
                                    documents = listOf(
                                        RecipientFolderDocumentDto(
                                            documentId = first.documentId,
                                            title = first.documentTitle,
                                            fileSizeBytes = 4096,
                                            pageCount = first.pageCount,
                                            activationRef = first.activationRef,
                                            accessExpiresAt = "",
                                        ),
                                        RecipientFolderDocumentDto(
                                            documentId = second.documentId,
                                            title = second.documentTitle,
                                            fileSizeBytes = 8192,
                                            pageCount = second.pageCount,
                                            activationRef = second.activationRef,
                                            accessExpiresAt = "",
                                        ),
                                    ),
                                ),
                            ),
                            screenState = RecipientScreenState.BoundVault(
                                BoundGrantState(
                                    bindings = listOf(first, second),
                                    activeTokenDeviceIds = setOf(first.deviceId, second.deviceId),
                                    tokenExpiresAtEpochSec = emptyMap(),
                                ),
                            ),
                        ),
                        onOpenDocument = { selectedBinding = it },
                        onRenewToken = {},
                        onUnlinkDevice = {},
                        onAddDocument = {},
                    )
                    }
                } else {
                    ProtectedPageViewerScreen(
                        documentTitle = selected.documentTitle,
                        activationRef = selected.activationRef,
                        viewer = ViewerState(
                            isOpen = true,
                            currentPage = 1,
                            totalPages = selected.pageCount,
                            documentBinding = selected,
                        ),
                        onNavigatePage = {},
                        onRetryPage = {},
                        onClose = { selectedBinding = null },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        openRecipientLibrary()
        composeRule.onNodeWithTag("recipient_folder_open_folder_folder-multi").performScrollTo().performClick()
        composeRule.onNodeWithTag("recipient_folder_open_REF-MULTI-A").performScrollTo().performClick()
        composeRule.onNodeWithText("PDF A").assertIsDisplayed()
        composeRule.onNodeWithTag("viewer_close_button").performClick()
        composeRule.onNodeWithText("Two PDF folder").performScrollTo().assertIsDisplayed()
        // Closing the first PDF returns to the already-open folder; open the next PDF directly.
        composeRule.onNodeWithTag("recipient_folder_open_REF-MULTI-B").performScrollTo().performClick()
        composeRule.onNodeWithText("PDF B").assertIsDisplayed()
    }


    @Test
    fun vaultEntryOpensDirectlyIntoAssignedRecipientFolder() {
        var folderEntryConsumed = 0
        composeRule.setContent {
            FolioVaultTheme {
                DocumentVaultScreen(
                    uiState = RecipientUiState(
                        recipientFolders = listOf(
                            RecipientFolderDto(
                                folderId = "vault-entry-folder",
                                name = "Assigned Vault Folder",
                                pdfCount = 1,
                                documents = emptyList(),
                            ),
                        ),
                        screenState = RecipientScreenState.BoundVault(
                            BoundGrantState(
                                bindings = emptyList(),
                                activeTokenDeviceIds = emptySet(),
                                tokenExpiresAtEpochSec = emptyMap(),
                            ),
                        ),
                    ),
                    onOpenDocument = {},
                    onRenewToken = {},
                    onUnlinkDevice = {},
                    onAddDocument = {},
                    initialFolderId = "vault-entry-folder",
                    onInitialFolderOpened = { folderEntryConsumed++ },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Assigned Vault Folder").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("This folder is empty.").performScrollTo().assertIsDisplayed()
        assertEquals(1, folderEntryConsumed)
    }

    @Test
    fun protectedPdfPageSupportsDoubleTapZoomAndReset() {
        val bitmap = Bitmap.createBitmap(100, 140, Bitmap.Config.ARGB_8888)
        composeRule.setContent {
            FolioVaultTheme {
                ProtectedPageViewerScreen(
                    documentTitle = "Zoom PDF",
                    activationRef = "REF-ZOOM",
                    viewer = ViewerState(
                        isOpen = true,
                        currentPage = 1,
                        totalPages = 1,
                        pageBitmaps = mapOf(1 to bitmap),
                    ),
                    onNavigatePage = {},
                    onRetryPage = {},
                    onClose = {},
                )
            }
        }
        composeRule.waitForIdle()
        val page = composeRule.onNodeWithTag("protected_page_1")
        assertEquals("Default zoom", page.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        page.performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        assertEquals("Zoomed in", page.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        page.performTouchInput { doubleClick() }
        composeRule.waitForIdle()
        assertEquals("Default zoom", page.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        bitmap.recycle()
    }

}
