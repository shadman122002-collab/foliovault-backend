package com.example

import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FolioVaultStartupInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForSecureWindow(expected: Boolean) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            var actual = false
            composeRule.activityRule.scenario.onActivity { activity ->
                actual = (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            }
            actual == expected
        }
    }

    private fun assertSecureWindow(expected: Boolean) {
        composeRule.activityRule.scenario.onActivity { activity ->
            val actual = (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            assertEquals("FLAG_SECURE state mismatch", expected, actual)
        }
    }

    @Test
    fun welcomeWorkspaceRendersAndSensitiveWindowFlagStartsCleared() {
        composeRule.onNodeWithText("Choose your workspace").assertIsDisplayed()

        composeRule.activityRule.scenario.onActivity { activity ->
            val secureFlag = activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
            assertEquals("Welcome screen must not start with stale protected-content state", 0, secureFlag)
        }
    }

    @Test
    fun ownerRouteShowsPassphraseGateWithoutAuthenticating() {
        composeRule.onNodeWithText("Owner workspace").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("owner_passphrase_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Owner workspace").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock Owner access").assertIsDisplayed()
        composeRule.onNodeWithText("Owner Admin Passphrase").assertIsDisplayed()
        composeRule.onNodeWithTag("owner_passphrase_input").assertIsDisplayed()

        assertSecureWindow(false)
        composeRule.onNodeWithTag("owner_passphrase_input").performTextInput("test-only-passphrase")
        waitForSecureWindow(true)
        assertSecureWindow(true)

        composeRule.onNodeWithTag("owner_passphrase_input").performTextClearance()
        waitForSecureWindow(false)
        assertSecureWindow(false)
    }

    @Test
    fun recipientRouteLoadsDeviceActivationFormWithoutUsingAnActivationCode() {
        composeRule.onNodeWithText("Recipient access").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Add a protected document").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Recipient space").assertIsDisplayed()
        composeRule.onNodeWithText("Add a protected document").assertIsDisplayed()
        composeRule.onNodeWithText("One-time activation code").assertIsDisplayed()
        composeRule.onNodeWithText("Activate this device").assertIsDisplayed()
        composeRule.onNodeWithTag("recipient_activation_code_input").assertIsDisplayed()

        assertSecureWindow(false)
        composeRule.onNodeWithTag("recipient_activation_code_input").performTextInput("TEST-CODE-1234")
        waitForSecureWindow(true)
        assertSecureWindow(true)

        composeRule.onNodeWithTag("recipient_activation_code_input").performTextClearance()
        waitForSecureWindow(false)
        assertSecureWindow(false)
    }
}
