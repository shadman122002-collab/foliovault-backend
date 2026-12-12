package com.example

import android.app.Activity
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uses Android's actual accessibility tree rather than Compose/Espresso idling.
 *
 * SceneView/Filament renders independently and may keep Compose's Espresso link
 * busy on a cold emulator even after the Activity has been displayed. Querying
 * UiAutomation lets the test inspect the visible, production composition without
 * disabling the vault scene or hiding performance-related behavior.
 */
@RunWith(AndroidJUnit4::class)
class FolioVaultWelcomeInstrumentedTest {

    @Test
    fun welcomeRequiresServerConfirmationBeforeOwnerOrRecipientWorkspace() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            var activity: Activity? = null
            scenario.onActivity { activity = it }

            assertTrue(
                "MainActivity did not launch.",
                activity != null,
            )

            assertTrue(
                "The Welcome server-connect action was not visible in the accessibility tree.",
                waitForVisibleText("Connect to vault", 30_000L),
            )
            assertTrue(
                "The HTTPS server URL field label was not exposed to accessibility services.",
                hasVisibleText("HTTPS server URL"),
            )
            assertTrue(
                "Owner workspace must remain hidden until server health is confirmed.",
                !hasVisibleText("Owner workspace"),
            )
            assertTrue(
                "Recipient vault must remain hidden until server health is confirmed.",
                !hasVisibleText("Recipient vault"),
            )

            val bitmap = instrumentation.uiAutomation.takeScreenshot()
            val screenshot = File(
                checkNotNull(activity).filesDir,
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
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output),
                    )
                }
            } finally {
                bitmap.recycle()
            }
            assertTrue(
                "Welcome screenshot is unexpectedly small.",
                screenshot.isFile && screenshot.length() >= 1_024L,
            )
            assertTrue(
                "Welcome screenshot does not have a PNG signature.",
                screenshot.inputStream().use { input ->
                    val signature = ByteArray(PNG_SIGNATURE.size)
                    input.read(signature) == signature.size && signature.contentEquals(PNG_SIGNATURE)
                },
            )
        } finally {
            scenario.close()
        }
    }

    private fun waitForVisibleText(
        expected: String,
        timeoutMillis: Long,
    ): Boolean {
        val deadline = SystemClock.uptimeMillis() + timeoutMillis
        do {
            if (hasVisibleText(expected)) return true
            SystemClock.sleep(POLL_INTERVAL_MILLIS)
        } while (SystemClock.uptimeMillis() < deadline)
        return false
    }

    private fun hasVisibleText(expected: String): Boolean {
        val root: AccessibilityNodeInfo =
            InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
                ?: return false
        val matches = root.findAccessibilityNodeInfosByText(expected).orEmpty()
        return try {
            matches.any { it.isVisibleToUser }
        } finally {
            matches.forEach(AccessibilityNodeInfo::recycle)
            root.recycle()
        }
    }

    private companion object {
        val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        )
        const val POLL_INTERVAL_MILLIS = 200L
    }
}
