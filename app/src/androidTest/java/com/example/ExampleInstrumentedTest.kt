package com.example

import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
            composeRule.onAllNodesWithText("Owner Admin Passphrase").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Owner workspace").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock Owner access").assertIsDisplayed()
        composeRule.onNodeWithText("Owner Admin Passphrase").assertIsDisplayed()

        composeRule.activityRule.scenario.onActivity { activity ->
            val secureFlag = activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
            assertEquals("An empty Owner form does not yet contain sensitive credential input", 0, secureFlag)
        }

        composeRule.onNode(hasSetTextAction()).performTextInput("test-only-passphrase")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            var secured = false
            composeRule.activityRule.scenario.onActivity { activity ->
                secured = (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            }
            secured
        }
        composeRule.activityRule.scenario.onActivity { activity ->
            val secureFlag = activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
            assertEquals("Sensitive Owner passphrase input must engage FLAG_SECURE", WindowManager.LayoutParams.FLAG_SECURE, secureFlag)
        }

        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            var unsecured = false
            composeRule.activityRule.scenario.onActivity { activity ->
                unsecured = (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) == 0
            }
            unsecured
        }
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
    }
}
