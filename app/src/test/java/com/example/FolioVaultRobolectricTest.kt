package com.example

import android.content.Context
import android.graphics.Rect
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.VaultRepository
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.BindingCipher
import com.example.security.DeviceKeyMetadata
import com.example.security.DeviceSigningBackend
import com.example.security.InMemoryTokenVault
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import com.example.security.RequestProofSigner
import com.example.security.SecureBindingStore
import com.example.ui.profile.LocalOwnerAvatarStore
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperiencePageTheme
import com.example.ui.experience.design.FolioVaultExperienceTheme
import com.example.ui.experience.layout.FolioExperienceAdaptiveScaffold
import com.example.ui.experience.layout.FolioExperienceFoldInfo
import androidx.window.layout.FoldingFeature
import com.example.ui.experience.layout.FolioExperienceNavigationItem
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.ViewerState
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.math.pow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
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

    private fun assertNavigationTargetAtLeast48Dp(label: String) {
        val node = composeRule.onNodeWithContentDescription(label).fetchSemanticsNode()
        val height = with(composeRule.density) { node.boundsInRoot.height.toDp() }
        assertTrue(
            "$label navigation target must be at least 48 dp; actual height was $height.",
            height >= 48.dp,
        )
    }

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

    private class RejectingBindingCipher : BindingCipher {
        override fun encrypt(plaintext: ByteArray): String =
            throw IllegalStateException("This test cipher is decrypt-only.")

        override fun decrypt(encodedPayload: String): ByteArray =
            throw IllegalArgumentException("Simulated encrypted grant integrity failure.")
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
    fun `secure binding store fails closed when an encrypted grant cannot be verified`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val writer = SecureBindingStore(context, JvmTestAesGcmCipher())
        writer.clearBinding()
        writer.saveBinding(binding())

        try {
            val reader = SecureBindingStore(context, RejectingBindingCipher())
            var failedClosed = false
            try {
                reader.loadBindings()
            } catch (error: IllegalStateException) {
                failedClosed = error.message?.contains("could not be verified") == true
            }
            assertTrue("Unverifiable encrypted grants must not be reported as an empty vault", failedClosed)
        } finally {
            writer.clearBinding()
        }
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
    fun `request proof payload matches server canonical format for utf8 fields`() {
        val payload = RequestProofSigner.buildCanonicalRequestPayload(
            method = "get",
            path = "/v1/docs/é",
            queryItems = listOf(
                "q" to "space value",
                "q" to "a+b",
                "slash" to "/",
                "tilde" to "~",
                "reserved" to "!*'()~",
                "unicode" to "café ☃",
            ),
            deviceId = "device-1",
            rawToken = "token-π",
            timestampSeconds = 1_700_000_000L,
            nonce = "0123456789abcdef",
        )

        val expected = """3:GET
11:/v1/docs/é
97:q=a%2Bb&q=space%20value&reserved=%21%2A%27%28%29~&slash=%2F&tilde=~&unicode=caf%C3%A9%20%E2%98%83
8:device-1
43:u3CWwKfaRQq0wRDCqwj7GowhfT9zK7FFu-JxoBcRBxs
10:1700000000
16:0123456789abcdef"""
        assertEquals(expected, String(payload, StandardCharsets.UTF_8))
    }

    @Test
    fun `challenge payload uses utf8 byte lengths rather than character counts`() {
        val payload = RequestProofSigner.buildChallengePayload(
            nonceB64 = "bm9uY2U=",
            deviceId = "device-π",
            documentId = "doc-é",
            timestampIso = "2026-12-05T12:00:00Z",
        )

        assertEquals(
            """8:bm9uY2U=
9:device-π
6:doc-é
20:2026-12-05T12:00:00Z""",
            String(payload, StandardCharsets.UTF_8),
        )
    }

    @Test
    fun `request nonce is a 128 bit lowercase hexadecimal value`() {
        val nonces = (1..16).map { RequestProofSigner.generateNonceHex() }

        assertTrue(nonces.all { it.matches(Regex("^[0-9a-f]{32}$")) })
        assertEquals(nonces.size, nonces.toSet().size)
    }

    @Test
    fun `key security api labels are parsed without promoting unknown values`() {
        assertEquals(KeySecurityLevel.STRONGBOX, KeySecurityLevel.fromApi("strongbox"))
        assertEquals(KeySecurityLevel.TEE, KeySecurityLevel.fromApi("TEE"))
        assertEquals(KeySecurityLevel.SOFTWARE, KeySecurityLevel.fromApi("software"))
        assertEquals(KeySecurityLevel.UNKNOWN, KeySecurityLevel.fromApi("unexpected"))
        assertEquals(KeySecurityLevel.UNKNOWN, KeySecurityLevel.fromApi(null))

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
    }

    @Test
    fun `owner avatar loader recovers valid backup when primary image is corrupted`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val target = File(context.filesDir, "foliovault_owner_avatar.jpg")
        val temporary = File(context.filesDir, "foliovault_owner_avatar.tmp")
        val backup = File(context.filesDir, "foliovault_owner_avatar.bak")
        listOf(target, temporary, backup).forEach { if (it.exists()) assertTrue(it.delete()) }

        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            // Simulate user-provided image density metadata; recovery must preserve stored pixels.
            density = 240
        }
        val backupBytes = ByteArrayOutputStream().use { output ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
            output.toByteArray()
        }
        bitmap.recycle()

        // JPEG stores pixel dimensions, not the source Bitmap's runtime density field.
        // Read the serialized file's actual bounds so the recovery assertion is stable on
        // both Android and Robolectric decoders.
        val encodedBounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
            inDensity = Bitmap.DENSITY_NONE
            inTargetDensity = Bitmap.DENSITY_NONE
            inScreenDensity = Bitmap.DENSITY_NONE
        }
        BitmapFactory.decodeByteArray(backupBytes, 0, backupBytes.size, encodedBounds)
        val expectedWidth = encodedBounds.outWidth
        val expectedHeight = encodedBounds.outHeight
        assertTrue("Backup JPEG must contain valid pixel dimensions", expectedWidth > 0 && expectedHeight > 0)
        val store = LocalOwnerAvatarStore(context)
        val parsedDimensions = store.readJpegDimensions(backupBytes)
        assertEquals(
            "JPEG SOF dimensions must match the encoded pixel bounds; parsed=$parsedDimensions",
            expectedWidth,
            parsedDimensions?.first,
        )
        assertEquals(
            "JPEG SOF dimensions must match the encoded pixel bounds; parsed=$parsedDimensions",
            expectedHeight,
            parsedDimensions?.second,
        )

        try {
            target.writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x03))
            backup.writeBytes(backupBytes)

            val restored = checkNotNull(store.load()) {
                "Last known-good avatar backup should be recoverable"
            }
            val promotedBytes = target.readBytes()
            assertArrayEquals("Recovery must preserve the original backup bytes", backupBytes, promotedBytes)
            assertEquals(
                "Promoted file must retain raw JPEG SOF dimensions",
                expectedWidth,
                store.readJpegDimensions(promotedBytes)?.first,
            )
            assertEquals(
                "Promoted file must retain raw JPEG SOF dimensions",
                expectedHeight,
                store.readJpegDimensions(promotedBytes)?.second,
            )
            promotedBytes.fill(0)
            assertEquals(expectedWidth, restored.width)
            assertEquals(expectedHeight, restored.height)
            assertTrue("Recovered portrait should be promoted to the primary file", target.isFile)
            assertFalse("Consumed backup should be removed after successful recovery", backup.exists())
            restored.recycle()
        } finally {
            backupBytes.fill(0)
            listOf(target, temporary, backup).forEach { if (it.exists()) it.delete() }
        }
    }

    @Test
    fun `owner avatar save reconciles a valid backup before replacing a corrupted primary`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalOwnerAvatarStore(context)
        val target = File(context.filesDir, "foliovault_owner_avatar.jpg")
        val temporary = File(context.filesDir, "foliovault_owner_avatar.tmp")
        val backup = File(context.filesDir, "foliovault_owner_avatar.bak")
        val oldBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val newBitmap = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
        val oldBytes = ByteArrayOutputStream().use { output ->
            assertTrue(oldBitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
            output.toByteArray()
        }
        oldBitmap.recycle()

        try {
            target.writeBytes(byteArrayOf(0x00, 0x01, 0x02))
            backup.writeBytes(oldBytes)

            assertTrue("New portrait should save after recovering the valid backup", store.save(newBitmap))
            assertTrue(target.isFile)
            assertFalse("Backup should be removed only after the new target is committed", backup.exists())
            val loaded = checkNotNull(store.load()) { "New portrait should be readable after save" }
            assertEquals(80, loaded.width)
            assertEquals(80, loaded.height)
            loaded.recycle()
        } finally {
            oldBytes.fill(0)
            newBitmap.recycle()
            store.delete()
            listOf(target, temporary, backup).forEach { if (it.exists()) it.delete() }
        }
    }

    @Test
    fun `owner avatar failed replacement retains last known good backup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalOwnerAvatarStore(context)
        val target = File(context.filesDir, "foliovault_owner_avatar.jpg")
        val temporary = File(context.filesDir, "foliovault_owner_avatar.tmp")
        val backup = File(context.filesDir, "foliovault_owner_avatar.bak")
        listOf(temporary, backup).forEach { if (it.exists()) assertTrue(it.delete()) }
        if (target.exists()) {
            if (target.isDirectory) {
                target.listFiles()?.forEach { it.delete() }
            }
            assertTrue(target.delete())
        }

        val previous = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val replacement = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
        val previousBytes = ByteArrayOutputStream().use { output ->
            assertTrue(previous.compress(Bitmap.CompressFormat.JPEG, 90, output))
            output.toByteArray()
        }
        previous.recycle()

        try {
            assertTrue("Corrupt target directory fixture should be created", target.mkdir())
            val blockingFixture = File(target, "keep")
            blockingFixture.writeText("block")
            assertTrue("Non-empty target fixture prevents destructive replacement", blockingFixture.length() > 0)
            backup.writeBytes(previousBytes)

            assertFalse("Save must fail when the existing target cannot be safely replaced", store.save(replacement))
            assertTrue("Last known-good backup must remain intact after a failed commit", backup.isFile)
            assertTrue("Blocked target must not be deleted recursively", target.isDirectory)
            assertFalse("Failed temporary write must be cleaned up", temporary.exists())
            val recoverable = checkNotNull(LocalOwnerAvatarStore(context).load()) {
                "The backup must remain usable after replacement failure"
            }
            assertEquals(64, recoverable.width)
            assertEquals(64, recoverable.height)
            recoverable.recycle()
        } finally {
            previousBytes.fill(0)
            replacement.recycle()
            File(target, "keep").takeIf { it.exists() }?.delete()
            if (target.exists()) target.delete()
            if (backup.exists()) backup.delete()
            if (temporary.exists()) temporary.delete()
        }
    }

    @Test
    fun `owner avatar saves within configured private storage limit`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalOwnerAvatarStore(context)
        val previousLimit = store.maxAvatarBytes
        val target = File(context.filesDir, "foliovault_owner_avatar.jpg")
        val temporary = File(context.filesDir, "foliovault_owner_avatar.tmp")
        val backup = File(context.filesDir, "foliovault_owner_avatar.bak")
        val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        try {
            store.updateMaxAvatarBytes(128 * 1024)
            assertEquals(128 * 1024, store.maxAvatarBytes)
            assertTrue("Avatar should save under the minimum supported storage cap", store.save(bitmap))
            assertTrue(target.isFile)
            assertTrue("Persisted JPEG must respect the configured cap", target.length() <= store.maxAvatarBytes.toLong())

            val reloadedStore = LocalOwnerAvatarStore(context)
            assertEquals(128 * 1024, reloadedStore.maxAvatarBytes)
            val loaded = checkNotNull(reloadedStore.load()) { "Saved private portrait should be readable" }
            assertEquals(96, loaded.width)
            assertEquals(96, loaded.height)
            loaded.recycle()
        } finally {
            bitmap.recycle()
            store.delete()
            store.updateMaxAvatarBytes(previousLimit)
            listOf(target, temporary, backup).forEach { if (it.exists()) it.delete() }
        }
    }

    @Test
    fun `compact experience navigation changes the selected workspace`() {
        composeRule.setContent {
            FolioVaultExperienceTheme {
                val selected = remember { mutableStateOf("home") }
                Box(Modifier.size(400.dp, 800.dp)) {
                    FolioExperienceAdaptiveScaffold(
                        items = listOf(
                            FolioExperienceNavigationItem("home", "Home", "Home", Icons.Outlined.Home),
                            FolioExperienceNavigationItem("files", "Documents", "Files", Icons.Outlined.FolderOpen),
                        ),
                        selectedItemId = selected.value,
                        onItemSelected = { selected.value = it },
                    ) {
                        Text("Selected workspace: ${selected.value}")
                    }
                }
            }
        }

        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Selected workspace: home").assertIsDisplayed()
        assertNavigationTargetAtLeast48Dp("Documents")

        composeRule.onNodeWithText("Files").performClick()
        composeRule.onNodeWithText("Selected workspace: files").assertIsDisplayed()
    }

    @Test
    fun `large font scale keeps compact navigation reachable`() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2f),
            ) {
                DeviceConfigurationOverride(
                    DeviceConfigurationOverride.WindowSize(DpSize(400.dp, 800.dp)),
                ) {
                    FolioVaultExperienceTheme {
                        val selected = remember { mutableStateOf("home") }
                        FolioExperienceAdaptiveScaffold(
                            items = listOf(
                                FolioExperienceNavigationItem("home", "Home", "Home", Icons.Outlined.Home),
                                FolioExperienceNavigationItem("files", "Documents", "Files", Icons.Outlined.FolderOpen),
                            ),
                            selectedItemId = selected.value,
                            onItemSelected = { selected.value = it },
                        ) {
                            Text("Large text workspace: ${selected.value}")
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("Files").assertIsDisplayed()
        composeRule.onNodeWithText("Large text workspace: home").assertIsDisplayed()
        assertNavigationTargetAtLeast48Dp("Documents")
        composeRule.onNodeWithContentDescription("Documents").performClick()
        composeRule.onNodeWithText("Large text workspace: files").assertIsDisplayed()
    }

    @Test
    fun `medium window uses compact-label navigation and preserves destination state`() {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.WindowSize(DpSize(700.dp, 800.dp)),
            ) {
                FolioVaultExperienceTheme {
                    val selected = remember { mutableStateOf("home") }
                    FolioExperienceAdaptiveScaffold(
                        items = listOf(
                            FolioExperienceNavigationItem("home", "Home", "Home", Icons.Outlined.Home),
                            FolioExperienceNavigationItem("files", "Documents", "Files", Icons.Outlined.FolderOpen),
                        ),
                        selectedItemId = selected.value,
                        onItemSelected = { selected.value = it },
                    ) {
                        Text("Medium workspace: ${selected.value}")
                    }
                }
            }
        }

        composeRule.onNodeWithText("Files").assertIsDisplayed()
        composeRule.onNodeWithText("Medium workspace: home").assertIsDisplayed()
        assertNavigationTargetAtLeast48Dp("Documents")
        composeRule.onNodeWithContentDescription("Documents").performClick()
        composeRule.onNodeWithText("Medium workspace: files").assertIsDisplayed()
    }

    @Test
    fun `short landscape window keeps navigation and content reachable`() {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.WindowSize(DpSize(1_200.dp, 440.dp)),
            ) {
                FolioVaultExperienceTheme {
                    val selected = remember { mutableStateOf("home") }
                    FolioExperienceAdaptiveScaffold(
                        items = listOf(
                            FolioExperienceNavigationItem("home", "Home", "Home", Icons.Outlined.Home),
                            FolioExperienceNavigationItem("files", "Documents", "Files", Icons.Outlined.FolderOpen),
                        ),
                        selectedItemId = selected.value,
                        onItemSelected = { selected.value = it },
                    ) {
                        Text("Short landscape workspace: ${selected.value}")
                    }
                }
            }
        }

        composeRule.onNodeWithText("Files").assertIsDisplayed()
        composeRule.onNodeWithText("Short landscape workspace: home").assertIsDisplayed()
        assertNavigationTargetAtLeast48Dp("Documents")
        composeRule.onNodeWithContentDescription("Documents").performClick()
        composeRule.onNodeWithText("Short landscape workspace: files").assertIsDisplayed()
    }

    @Test
    fun `expanded experience navigation exposes full destination labels`() {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.WindowSize(DpSize(1000.dp, 700.dp)),
            ) {
                FolioVaultExperienceTheme {
                    FolioExperienceAdaptiveScaffold(
                        items = listOf(
                            FolioExperienceNavigationItem("home", "Home", "Home", Icons.Outlined.Home),
                            FolioExperienceNavigationItem("files", "Documents", "Files", Icons.Outlined.FolderOpen),
                        ),
                        selectedItemId = "home",
                        onItemSelected = {},
                    ) {
                        Text("Expanded workspace content")
                    }
                }
            }
        }

        composeRule.onNodeWithText("FOLIOVAULT").assertIsDisplayed()
        composeRule.onNodeWithText("Documents").assertIsDisplayed()
        assertNavigationTargetAtLeast48Dp("Documents")
        composeRule.onNodeWithText("Expanded workspace content").assertIsDisplayed()
    }

    @Test
    fun `vertical separating fold uses a two-pane book workspace`() {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.WindowSize(DpSize(1000.dp, 800.dp)),
            ) {
                FolioVaultExperienceTheme {
                    val selected = remember { mutableStateOf("home") }
                    FolioExperienceAdaptiveScaffold(
                        items = listOf(
                            FolioExperienceNavigationItem("home", "Home", "Home", Icons.Outlined.Home),
                            FolioExperienceNavigationItem("files", "Documents", "Files", Icons.Outlined.FolderOpen),
                        ),
                        selectedItemId = selected.value,
                        onItemSelected = { selected.value = it },
                        foldInfo = FolioExperienceFoldInfo(
                            bounds = Rect(480, 0, 500, 800),
                            orientation = FoldingFeature.Orientation.VERTICAL,
                            state = FoldingFeature.State.HALF_OPENED,
                            isSeparating = true,
                            occlusionType = FoldingFeature.OcclusionType.FULL,
                        ),
                    ) {
                        Text("Folded book workspace: ${selected.value}")
                    }
                }
            }
        }

        composeRule.onNodeWithText("FOLIOVAULT").assertIsDisplayed()
        composeRule.onNodeWithText("Documents").assertIsDisplayed()
        assertNavigationTargetAtLeast48Dp("Documents")
        composeRule.onNodeWithText("Folded book workspace: home").assertIsDisplayed()
        composeRule.onNodeWithText("Documents").performClick()
        composeRule.onNodeWithText("Folded book workspace: files").assertIsDisplayed()
    }

    @Test
    fun `horizontal separating fold uses a tabletop workspace`() {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.WindowSize(DpSize(1000.dp, 900.dp)),
            ) {
                FolioVaultExperienceTheme {
                    val selected = remember { mutableStateOf("home") }
                    FolioExperienceAdaptiveScaffold(
                        items = listOf(
                            FolioExperienceNavigationItem("home", "Home", "Home", Icons.Outlined.Home),
                            FolioExperienceNavigationItem("files", "Documents", "Files", Icons.Outlined.FolderOpen),
                        ),
                        selectedItemId = selected.value,
                        onItemSelected = { selected.value = it },
                        foldInfo = FolioExperienceFoldInfo(
                            bounds = Rect(0, 300, 1000, 320),
                            orientation = FoldingFeature.Orientation.HORIZONTAL,
                            state = FoldingFeature.State.HALF_OPENED,
                            isSeparating = true,
                            occlusionType = FoldingFeature.OcclusionType.FULL,
                        ),
                    ) {
                        Text("Tabletop workspace: ${selected.value}")
                    }
                }
            }
        }

        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Documents").assertIsDisplayed()
        assertNavigationTargetAtLeast48Dp("Documents")
        composeRule.onNodeWithText("Tabletop workspace: home").assertIsDisplayed()
        composeRule.onNodeWithText("Documents").performClick()
        composeRule.onNodeWithText("Tabletop workspace: files").assertIsDisplayed()
    }

    @Test
    fun `all page palettes meet WCAG AA on their functional surfaces`() {
        val testedPairsByPage = linkedMapOf<String, List<Pair<Color, Color>>>()
        val primaryColorsByPage = linkedMapOf<String, Color>()
        val pageThemes = FolioExperiencePageTheme.values()

        composeRule.setContent {
            Column {
                pageThemes.forEach { pageTheme ->
                    FolioVaultExperienceTheme(pageTheme = pageTheme) {
                        val colors = MaterialTheme.colorScheme
                        val pagePairs = listOf(
                            colors.onPrimary to colors.primary,
                            colors.onSecondary to colors.secondary,
                            colors.onTertiary to colors.tertiary,
                            colors.onBackground to colors.background,
                            colors.onSurface to colors.surface,
                            colors.onSurfaceVariant to colors.surfaceVariant,
                            colors.onPrimaryContainer to colors.primaryContainer,
                            colors.onSecondaryContainer to colors.secondaryContainer,
                            colors.onTertiaryContainer to colors.tertiaryContainer,
                            FolioExperienceColors.InkTertiary to FolioExperienceColors.ReaderCanvas,
                            FolioExperienceColors.BlueCoreDeep to FolioExperienceColors.SurfaceIce,
                            FolioExperienceColors.Success to FolioExperienceColors.SuccessContainer,
                            FolioExperienceColors.Warning to FolioExperienceColors.WarningContainer,
                            FolioExperienceColors.Danger to FolioExperienceColors.DangerContainer,
                        )
                        SideEffect {
                            testedPairsByPage[pageTheme.name] = pagePairs
                            primaryColorsByPage[pageTheme.name] = colors.primary
                        }
                        Text("Contrast audit: ${pageTheme.name}")
                    }
                }
            }
        }
        composeRule.waitForIdle()

        assertEquals(
            "Every active destination and transient state must be measured.",
            pageThemes.map { it.name }.toSet(),
            testedPairsByPage.keys,
        )
        assertEquals(
            "Each destination/state must have its own primary accent.",
            pageThemes.size,
            primaryColorsByPage.values.toSet().size,
        )
        testedPairsByPage.forEach { (pageTheme, pairs) ->
            pairs.forEachIndexed { index, (foreground, background) ->
                val ratio = contrastRatio(foreground, background)
                assertTrue(
                    "$pageTheme color pair $index must meet WCAG AA 4.5:1; actual ratio was $ratio.",
                    ratio >= 4.5,
                )
            }
        }
    }

    @Test
    fun `zero based experience light theme renders content`() {
        composeRule.setContent {
            FolioVaultExperienceTheme {
                Text("FolioVault current theme")
            }
        }

        composeRule.onNodeWithText("FolioVault current theme").assertIsDisplayed()
    }
}

private fun contrastRatio(foreground: Color, background: Color): Double {
    fun linearize(channel: Float): Double {
        val value = channel.toDouble()
        return if (value <= 0.04045) {
            value / 12.92
        } else {
            ((value + 0.055) / 1.055).pow(2.4)
        }
    }

    fun relativeLuminance(color: Color): Double =
        0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)

    val first = relativeLuminance(foreground)
    val second = relativeLuminance(background)
    val lighter = maxOf(first, second)
    val darker = minOf(first, second)
    return (lighter + 0.05) / (darker + 0.05)
}
