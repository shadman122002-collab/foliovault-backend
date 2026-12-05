package com.example

import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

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
            composeRule.onAllNodesWithText("Unlock Owner access").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Owner workspace").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock Owner access").assertIsDisplayed()
        composeRule.onNodeWithText("Owner Admin Passphrase").assertIsDisplayed()

        composeRule.activityRule.scenario.onActivity { activity ->
            val secureFlag = activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
            assertEquals("Owner passphrase route must engage the protected-window flag", WindowManager.LayoutParams.FLAG_SECURE, secureFlag)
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
