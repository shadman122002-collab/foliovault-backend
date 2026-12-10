package com.example

import android.content.Intent
import android.graphics.Bitmap
import android.view.PixelCopy
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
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

    private fun captureWindowWithPixelCopy(): Bitmap {
        lateinit var bitmap: Bitmap
        scenario.onActivity { activity ->
            bitmap = Bitmap.createBitmap(
                activity.window.decorView.width.coerceAtLeast(1),
                activity.window.decorView.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
        }
        val latch = CountDownLatch(1)
        var copyResult = PixelCopy.ERROR_UNKNOWN
        scenario.onActivity { activity ->
            PixelCopy.request(
                activity.window,
                bitmap,
                { result ->
                    copyResult = result
                    latch.countDown()
                },
                Handler(Looper.getMainLooper()),
            )
        }
        check(latch.await(5, TimeUnit.SECONDS)) {
            "PixelCopy did not complete while capturing the rendered Welcome vault screen."
        }
        check(copyResult == PixelCopy.SUCCESS) {
            "PixelCopy failed to capture the Welcome vault screen (result=$copyResult)."
        }
        return bitmap
    }

    @Test
    fun normalWelcomeWorkspaceMountsThreeDimensionalVaultPortal() {
        val portalDescription =
            "Procedural 3D Milky Opal vault with a rotating mechanical lock"
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription(portalDescription, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(portalDescription, useUnmergedTree = true).assertIsDisplayed()
        scenario.onActivity { activity ->
            check(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE == 0) {
                "Welcome screen must not enable FLAG_SECURE before protected content is opened."
            }
        }

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val screenshot = instrumentation.uiAutomation.takeScreenshot() ?: captureWindowWithPixelCopy()
        try {
            val screenshotFile = File(
                File(instrumentation.targetContext.getExternalFilesDir(null), "ui-acceptance"),
                "welcome-api36.png",
            )
            checkNotNull(screenshotFile.parentFile).mkdirs()
            FileOutputStream(screenshotFile).use { output ->
                check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    "Could not write the Welcome vault screenshot."
                }
                output.fd.sync()
            }
            check(screenshotFile.length() > 1_024L) {
                "Welcome vault screenshot is unexpectedly small (${screenshotFile.length()} bytes)."
            }
        } finally {
            screenshot.recycle()
        }
    }
}
