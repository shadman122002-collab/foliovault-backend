package com.example

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FolioVaultRendererInstrumentedTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun launchWelcomeWithNormalRenderer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_START_AT_WELCOME_FOR_TESTS, true)
        scenario = ActivityScenario.launch(intent)
    }

    @After
    fun closeActivity() {
        if (::scenario.isInitialized) scenario.close()
    }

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
