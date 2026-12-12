package com.example

import android.graphics.Bitmap
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.assertTextContains
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FolioVaultWelcomeInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun welcomeRequiresServerConfirmationBeforeOwnerOrRecipientWorkspace() {
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("Connect to vault")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("welcome-stage-scroll").assertExists()
        composeRule.onNodeWithContentDescription(
            "FolioVault digital vault illustration. Decorative animation only; authorization is controlled by the verified access flow."
        ).assertExists()
        composeRule.onNodeWithText("HTTPS server URL").assertExists()
        composeRule.onNodeWithTag("welcome-server-url")
            .performClick()
            .performTextReplacement("https://test-server.example.com")
            .assertTextContains("https://test-server.example.com")
        composeRule.onNodeWithText("Connect to vault").assertExists()
        composeRule.onNodeWithText("Connect to vault").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Owner workspace").assertDoesNotExist()
        composeRule.onNodeWithText("Recipient vault").assertDoesNotExist()
        composeRule.waitForIdle()

        // A display-level screenshot also captures the Filament/SceneView surface.
        // Compose drawToBitmap() can omit separately composed SurfaceView content.
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val screenshot = File(
            composeRule.activity.filesDir,
            "ui-acceptance/welcome-api36.png",
        )
        val parent = screenshot.parentFile
        assertTrue(
            "Could not create the private UI acceptance directory.",
            parent != null && (parent.mkdirs() || parent.isDirectory),
        )
        try {
            screenshot.outputStream().use { output ->
                assertTrue(
                    "Welcome screenshot could not be encoded as PNG.",
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output),
                )
            }
        } finally {
            bitmap.recycle()
        }
        assertTrue(
            "Welcome screenshot is unexpectedly small.",
            screenshot.isFile && screenshot.length() >= 1_024L,
        )
    }
}
