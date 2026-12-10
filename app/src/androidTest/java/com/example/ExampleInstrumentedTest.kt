package com.example

import android.content.Intent
import android.util.Base64
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.security.AndroidKeystoreAesGcmCipher
import com.example.security.AndroidKeystoreDeviceKeyManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyStore
import java.security.interfaces.ECPublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FolioVaultStartupInstrumentedTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun launchActivityWithoutHeavyVisuals() {
        launchActivity(startAtWelcomeForTests = false)
    }

    private fun launchActivity(startAtWelcomeForTests: Boolean) {
        if (::scenario.isInitialized) scenario.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_DISABLE_HEAVY_VISUALS_FOR_TESTS, true)
            .putExtra(MainActivity.EXTRA_START_AT_WELCOME_FOR_TESTS, startAtWelcomeForTests)
        scenario = ActivityScenario.launch(intent)
        composeRule.waitForIdle()
    }

    @After
    fun closeActivity() {
        if (::scenario.isInitialized) scenario.close()
    }

    private fun clickVisibleWorkspace(label: String, diagnosticTag: String) {
        try {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText(
                    label,
                    useUnmergedTree = true,
                ).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(
                label,
                useUnmergedTree = true,
            ).performScrollTo().assertIsDisplayed().performClick()
        } catch (failure: Throwable) {
            try {
                composeRule.onRoot(useUnmergedTree = true).printToLog(diagnosticTag)
            } catch (_: Throwable) {
                // Preserve the original wait/visibility/click failure.
            }
            throw failure
        }
    }

    private fun waitForSecureWindow(expected: Boolean) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            var actual = false
            scenario.onActivity { activity ->
                actual = (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            }
            actual == expected
        }
    }

    private fun assertSecureWindow(expected: Boolean) {
        scenario.onActivity { activity ->
            val actual = (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            assertEquals("FLAG_SECURE state mismatch", expected, actual)
        }
    }

    @Test
    fun connectionSetupRendersAndSensitiveWindowFlagStartsCleared() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Connect your vault").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Connect your vault").assertIsDisplayed()
        composeRule.onNodeWithText("Vault server URL").assertIsDisplayed()
        composeRule.onNodeWithText("Check connection").assertIsDisplayed()

        scenario.onActivity { activity ->
            val secureFlag = activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
            assertEquals("Connection setup must not start with stale protected-content state", 0, secureFlag)
        }
    }

    @Test
    fun ownerRouteShowsPassphraseGateWithoutAuthenticating() {
        launchActivity(startAtWelcomeForTests = true)
        clickVisibleWorkspace("Owner space", "FOLIO_OWNER_BUTTON_NOT_VISIBLE")

        try {
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithTag("folio_owner_passphrase_input").fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            try {
                composeRule.onRoot(useUnmergedTree = true).printToLog("FOLIO_OWNER_ROUTE_TIMEOUT")
            } catch (_: Throwable) {
                // Preserve the original route timeout if diagnostic printing also fails.
            }
            throw failure
        }
        composeRule.onNodeWithText("Owner access").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock Owner workspace").assertIsDisplayed()
        composeRule.onNodeWithText("Owner passphrase").assertIsDisplayed()
        composeRule.onNodeWithTag("folio_owner_passphrase_input").assertIsDisplayed()

        assertSecureWindow(false)
        composeRule.onNodeWithTag("folio_owner_passphrase_input").performTextInput("test-only-passphrase")
        waitForSecureWindow(true)
        assertSecureWindow(true)

        composeRule.onNodeWithTag("folio_owner_passphrase_input").performTextClearance()
        waitForSecureWindow(false)
        assertSecureWindow(false)
    }

    @Test
    fun androidKeystoreP256KeySignsAndVerifiesRequestPayload() {
        val alias = "foliovault_test_ec_${UUID.randomUUID().toString().replace("-", "")}"
        val manager = AndroidKeystoreDeviceKeyManager()
        try {
            val metadata = manager.getOrCreateDeviceKey(alias)
            assertEquals("EC_P256_SHA256", metadata.algorithm)
            assertTrue(metadata.publicKeySpkiB64.isNotBlank())

            val payload = "FolioVault Android Keystore proof".toByteArray(StandardCharsets.UTF_8)
            val signatureB64 = manager.signPayload(payload, alias)
            val publicKeyBytes = Base64.decode(metadata.publicKeySpkiB64, Base64.DEFAULT)
            val publicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(publicKeyBytes))
            assertTrue("Registered signing key must be an elliptic-curve key", publicKey is ECPublicKey)
            assertEquals("P-256 public key must use a 256-bit curve order", 256, (publicKey as ECPublicKey).params.order.bitLength())
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(payload)
            assertTrue("Signature from Android Keystore must verify with its registered public key", verifier.verify(Base64.decode(signatureB64, Base64.DEFAULT)))

            verifier.initVerify(publicKey)
            verifier.update("modified payload".toByteArray(StandardCharsets.UTF_8))
            assertFalse("Signature must not verify for a different request payload", verifier.verify(Base64.decode(signatureB64, Base64.DEFAULT)))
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
            assertFalse("Encrypted payload must not equal the plaintext representation", encrypted == String(plaintext, StandardCharsets.UTF_8))
            assertEquals(String(plaintext, StandardCharsets.UTF_8), String(cipher.decrypt(encrypted), StandardCharsets.UTF_8))
            assertFalse("Randomized AES-GCM encryption should use a fresh nonce", encrypted == cipher.encrypt(plaintext))

            val tamperedBytes = Base64.decode(encrypted, Base64.NO_WRAP)
            tamperedBytes[tamperedBytes.lastIndex] = (tamperedBytes.last().toInt() xor 1).toByte()
            val tampered = Base64.encodeToString(tamperedBytes, Base64.NO_WRAP)
            var tamperRejected = false
            try {
                cipher.decrypt(tampered)
            } catch (_: Exception) {
                tamperRejected = true
            }
            assertTrue("AES-GCM must reject modified ciphertext/tag bytes", tamperRejected)
        } finally {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (keyStore.containsAlias(alias)) keyStore.deleteEntry(alias)
        }
    }

    @Test
    fun recipientRouteLoadsDeviceActivationFormWithoutUsingAnActivationCode() {
        launchActivity(startAtWelcomeForTests = true)
        clickVisibleWorkspace("Recipient access", "FOLIO_RECIPIENT_BUTTON_NOT_VISIBLE")

        try {
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("Recipient access").fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            try {
                composeRule.onRoot(useUnmergedTree = true).printToLog("FOLIO_RECIPIENT_ROUTE_TIMEOUT")
            } catch (_: Throwable) {
                // Preserve the original route timeout if diagnostic printing also fails.
            }
            throw failure
        }
        composeRule.onNodeWithText("Recipient access").assertIsDisplayed()
        composeRule.onNodeWithText("One-time activation code").assertIsDisplayed()
        composeRule.onNodeWithText("Activate protected document").assertIsDisplayed()
        composeRule.onNodeWithTag("folio_recipient_activation_code_input").assertIsDisplayed()

        assertSecureWindow(false)
        composeRule.onNodeWithTag("folio_recipient_activation_code_input").performTextInput("TEST-CODE-1234")
        waitForSecureWindow(true)
        assertSecureWindow(true)

        composeRule.onNodeWithTag("folio_recipient_activation_code_input").performTextClearance()
        waitForSecureWindow(false)
        assertSecureWindow(false)
    }
}
