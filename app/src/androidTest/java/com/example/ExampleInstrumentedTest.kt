package com.example

import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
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
}
