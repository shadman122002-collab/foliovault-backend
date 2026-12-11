package com.example

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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

    /**
     * Store the diagnostic image in shared Downloads. App-private files are removed when
     * Gradle uninstalls the target APK after connectedDebugAndroidTest, before the CI
     * collector runs. A MediaStore Downloads item survives that uninstall.
     */
    private fun persistScreenshotForCi(bitmap: Bitmap) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "welcome-api36.png")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/FolioVaultDiagnostics",
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val screenshotUri = checkNotNull(
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values),
        ) {
            "Could not create the Welcome screenshot in shared Downloads."
        }

        try {
            val output = checkNotNull(resolver.openOutputStream(screenshotUri, "w")) {
                "Could not open the shared Welcome screenshot output stream."
            }
            output.use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) {
                    "Could not encode the Welcome vault screenshot as PNG."
                }
                it.flush()
            }
            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            check(resolver.update(screenshotUri, publishValues, null, null) == 1) {
                "Could not publish the Welcome screenshot in shared Downloads."
            }
        } catch (failure: Throwable) {
            resolver.delete(screenshotUri, null, null)
            throw failure
        }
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

        // Capture the app window itself. UiAutomation.takeScreenshot() captures the full
        // emulator display, including unrelated system ANR dialogs and other overlays.
        val screenshot = captureWindowWithPixelCopy()
        try {
            persistScreenshotForCi(screenshot)
        } finally {
            screenshot.recycle()
        }
    }
}
