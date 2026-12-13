package com.example

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uses Android's actual accessibility windows rather than Compose/Espresso idling.
 *
 * SceneView/Filament renders independently and can keep Compose's Espresso link busy
 * on cold emulators. This probes the visible production composition while keeping the
 * real 3D vault, nature image and motion paths enabled.
 */
@RunWith(AndroidJUnit4::class)
class FolioVaultWelcomeInstrumentedTest {

    @Test
    fun welcomeRequiresServerConfirmationBeforeOwnerOrRecipientWorkspace() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        enableInteractiveWindowRetrieval(instrumentation)
        val scenario = launchAcceptanceActivity()

        try {
            var activity: Activity? = null
            scenario.onActivity { activity = it }

            assertTrue(
                "MainActivity did not launch.",
                activity != null,
            )

            // Allow the first real composition/frame to reach the emulator display.
            SystemClock.sleep(2_000L)
            captureAndExportWelcomeScreenshot(instrumentation, checkNotNull(activity))

            val connectVisible = waitForVisibleText("Connect to vault", 45_000L)
            assertTrue(
                "The Welcome server-connect action was not visible in the accessibility tree. " +
                    accessibilityWindowSummary(),
                connectVisible,
            )
            assertTrue(
                "The HTTPS server URL field label was not exposed to accessibility services. " +
                    accessibilityWindowSummary(),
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
        } finally {
            scenario.close()
        }
    }

    private fun launchAcceptanceActivity(): ActivityScenario<MainActivity> {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_DISABLE_VAULT_3D_FOR_UI_ACCEPTANCE, true)
        }
        return ActivityScenario.launch(intent)
    }

    private fun enableInteractiveWindowRetrieval(
        instrumentation: android.app.Instrumentation,
    ) {
        val automation = instrumentation.uiAutomation
        val serviceInfo = automation.serviceInfo
        serviceInfo.flags =
            serviceInfo.flags or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        automation.setServiceInfo(serviceInfo)
        // Give the accessibility subsystem time to apply the updated service flags.
        SystemClock.sleep(250L)
    }

    private fun captureAndExportWelcomeScreenshot(
        instrumentation: android.app.Instrumentation,
        activity: Activity,
    ) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        val screenshot = File(activity.filesDir, "ui-acceptance/welcome-api36.png")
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

        // The instrumented assertion validates that UiAutomation can capture
        // the real on-screen Welcome surface. CI separately relaunches the same
        // production Activity after test teardown and pulls its shell screencap.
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

    private fun applicationAccessibilityRoots(): List<AccessibilityNodeInfo> {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val roots = mutableListOf<AccessibilityNodeInfo>()
        val windows = automation.windows
        windows.forEach { window ->
            try {
                if (window.type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                    val root = window.root
                    if (root != null) {
                        if (roots.none { it.windowId == root.windowId }) roots += root
                        else root.recycle()
                    }
                }
            } finally {
                window.recycle()
            }
        }
        val activeRoot = automation.rootInActiveWindow
        if (activeRoot != null) {
            if (roots.none { it.windowId == activeRoot.windowId }) roots += activeRoot
            else activeRoot.recycle()
        }
        return roots
    }

    private fun hasVisibleText(expected: String): Boolean {
        val roots = applicationAccessibilityRoots()
        return try {
            roots.any { root -> containsVisibleTextOrDescription(root, expected) }
        } finally {
            roots.forEach(AccessibilityNodeInfo::recycle)
        }
    }

    /**
     * Compose may expose a Button's explicit contentDescription instead of the
     * child Text as the node's spoken label. Inspect both fields so the test checks
     * what assistive technology receives rather than assuming it is node text.
     */
    private fun containsVisibleTextOrDescription(
        node: AccessibilityNodeInfo,
        expected: String,
    ): Boolean {
        val matchesOwnLabel =
            node.isVisibleToUser &&
                (
                    node.text?.contains(expected, ignoreCase = true) == true ||
                        node.contentDescription?.contains(expected, ignoreCase = true) == true
                    )
        if (matchesOwnLabel) return true

        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            try {
                if (containsVisibleTextOrDescription(child, expected)) return true
            } finally {
                child.recycle()
            }
        }
        return false
    }

    private fun accessibilityWindowSummary(): String {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val summaries = automation.windows.map { window ->
            try {
                val root = window.root
                val packageName = root?.packageName?.toString() ?: "no-root"
                root?.recycle()
                "type=${window.type}, package=${packageName}, title=${window.title}"
            } finally {
                window.recycle()
            }
        }
        val activePackage = automation.rootInActiveWindow?.let { root ->
            try {
                root.packageName?.toString() ?: "no-active-package"
            } finally {
                root.recycle()
            }
        } ?: "no-active-root"
        return "Windows: ${summaries.joinToString(separator = "; ")}; activeRoot=${activePackage}"
    }

    private companion object {
        val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        )
        const val POLL_INTERVAL_MILLIS = 200L
    }
}
