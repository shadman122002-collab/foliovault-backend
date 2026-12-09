package com.example

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FolioVaultRendererInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun normalWelcomeWorkspaceMountsThreeDimensionalVaultPortal() {
        val portalDescription =
            "A three-dimensional pearl vault enclosing an illuminated blue crystalline core."

        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription(portalDescription)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(portalDescription).assertIsDisplayed()

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot()) {
            "Could not capture the rendered Welcome vault screen."
        }
        try {
            val screenshotFile = File(
                instrumentation.targetContext.cacheDir,
                "ui-acceptance/welcome-api36.png",
            )
            checkNotNull(screenshotFile.parentFile).mkdirs()
            FileOutputStream(screenshotFile).use { output ->
                check(
                    screenshot.compress(Bitmap.CompressFormat.PNG, 100, output),
                ) { "Could not write the Welcome vault screenshot." }
            }
        } finally {
            screenshot.recycle()
        }
    }
}
