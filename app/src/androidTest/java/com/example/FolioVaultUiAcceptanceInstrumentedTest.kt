package com.example

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.graphics.Rect
import android.util.Log
import android.view.FrameMetrics
import android.view.KeyEvent
import android.view.Window
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.window.layout.FoldingFeature
import androidx.window.testing.layout.FoldingFeature as TestFoldingFeature
import androidx.window.testing.layout.TestWindowLayoutInfo
import androidx.window.testing.layout.WindowLayoutInfoPublisherRule
import com.example.data.ChatConversationItemDto
import com.example.data.ChatMessageItemDto
import com.example.data.ChatMessagePreviewDto
import com.example.data.ChatPresenceDto
import com.example.data.ChatTimelineResponseDto
import com.example.data.DeviceSummaryDto
import com.example.data.FolderDocumentDto
import com.example.data.GlobalDeviceBanDto
import com.example.data.HealthDto
import com.example.data.OwnerDocumentItemDto
import com.example.data.OwnerFolderDto
import com.example.data.OwnerStorageInventoryDto
import com.example.data.RenewalRequestDto
import com.example.data.VaultNotificationDto
import com.example.data.VaultRepository
import com.example.foliovault.presentation.FolioVaultRoot
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.PersistedDeviceBinding
import com.example.security.SecureBindingStore
import com.example.ui.viewmodel.BoundGrantState
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import com.example.ui.viewmodel.ViewerState
import java.io.FileInputStream
import java.util.Collections
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Rendered UI acceptance of the production FolioVault Compose screens.
 *
 * The test harness injects immutable, synthetic presentation state into the same
 * FolioVaultRoot used by MainActivity. Workspace refresh effects are disabled so
 * these are visual/accessibility tests, not API integration tests. No production
 * credentials, server responses, real PDF pages or persisted grants are used.
 */
@RunWith(AndroidJUnit4::class)
class FolioVaultUiAcceptanceInstrumentedTest {

    @get:Rule
    val windowLayoutInfoPublisherRule = WindowLayoutInfoPublisherRule()

    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    @Test
    fun ownerWorkspaceScreensRenderAndCapture() {
        enableInteractiveWindowRetrieval()
        val scenario = launchAcceptanceActivity()
        try {
            installHarness(
                scenario = scenario,
                role = "owner",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
            )
            assertVisibleText("Your vault, at a glance")
            captureDisplay("owner-overview")

            val screens = listOf(
                "Library" to "Document library",
                "Activity" to "Activity & renewals",
                "Messages" to "Secure messages",
                "Security" to "Security centre",
                "Profile" to "Profile",
            )
            for ((tab, expectedHeading) in screens) {
                clickVisibleText(tab)
                assertVisibleText(expectedHeading)
                captureDisplay("owner-${tab.lowercase(Locale.ROOT)}")
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun recipientWorkspaceScreensRenderAndCapture() {
        enableInteractiveWindowRetrieval()
        val scenario = launchAcceptanceActivity()
        try {
            installHarness(
                scenario = scenario,
                role = "recipient",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
            )
            assertVisibleText("Your documents")
            captureDisplay("recipient-library")

            clickVisibleText("Notifications")
            assertVisibleText("Notifications")
            captureDisplay("recipient-notifications")

            clickVisibleText("Messages")
            assertVisibleText("Secure messages")
            captureDisplay("recipient-messages")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun recipientActivationPreparationAndProtectedReaderRender() {
        enableInteractiveWindowRetrieval()
        val scenario = launchAcceptanceActivity()
        try {
            val ownerState = sampleOwnerState()
            val baseRecipient = sampleRecipientState()

            installHarness(
                scenario = scenario,
                role = "recipient",
                ownerState = ownerState,
                recipientState = baseRecipient.copy(
                    screenState = RecipientScreenState.NeedsActivation,
                ),
            )
            assertVisibleText("Enter your vault")
            assertVisibleText("Activation code")
            captureDisplay("recipient-activation")

            installHarness(
                scenario = scenario,
                role = "recipient",
                ownerState = ownerState,
                recipientState = baseRecipient.copy(
                    isPreparingDocument = true,
                    preparationPercent = 58,
                    preparationPreparedPages = 7,
                    preparationTotalPages = 12,
                    preparingBinding = sampleBinding(),
                ),
            )
            assertVisibleText("Preparing your protected document")
            assertVisibleText("58%")
            captureDisplay("recipient-preparation")

            val pages = (1..3).associateWith { createSyntheticPdfPage(it) }
            installHarness(
                scenario = scenario,
                role = "recipient",
                ownerState = ownerState,
                recipientState = baseRecipient.copy(
                    viewer = ViewerState(
                        isOpen = true,
                        currentPage = 1,
                        totalPages = 3,
                        currentBitmap = pages[1],
                        pageBitmaps = pages,
                        documentBinding = sampleBinding(),
                    ),
                ),
            )
            assertVisibleText("PAGE 1 OF 3")
            assertVisibleText("Protected PDF page 1. Pinch to zoom; drag to pan when zoomed.")
            assertVisibleText("Zoom in")
            assertVisibleText("Zoom out")
            assertVisibleText("Bedtime reading tone")
            assertVisibleText("Take a reading break")
            assertVisibleText("Lower lamp")
            scenario.onActivity { activity ->
                val secureFlag = WindowManager.LayoutParams.FLAG_SECURE
                assertTrue(
                    "FLAG_SECURE must be active while a protected Reader page is open.",
                    (activity.window.attributes.flags and secureFlag) != 0,
                )
            }
            captureDisplay("protected-reader")

            installHarness(
                scenario = scenario,
                role = "recipient",
                ownerState = ownerState,
                recipientState = baseRecipient,
            )
            scenario.onActivity { activity ->
                val secureFlag = WindowManager.LayoutParams.FLAG_SECURE
                assertTrue(
                    "FLAG_SECURE should clear when the protected Reader and sensitive Recipient inputs are closed.",
                    (activity.window.attributes.flags and secureFlag) == 0,
                )
            }
            pages.values.forEach(Bitmap::recycle)
        } finally {
            scenario.close()
        }
    }

    @Test
    fun welcomeRoleSelectionAndOwnerVaultRevealRender() {
        enableInteractiveWindowRetrieval()
        val welcomeScenario = launchAcceptanceActivity()
        try {
            val connectedOwnerState = sampleOwnerState().copy(
                serviceHealth = HealthDto(
                    status = "ok",
                    storageBackend = "synthetic-test",
                    serverTime = "2026-12-13T12:00:00Z",
                    serverEpochSeconds = 1_797_178_000L,
                ),
            )
            installHarness(
                scenario = welcomeScenario,
                role = "welcome",
                ownerState = connectedOwnerState,
                recipientState = sampleRecipientState(),
            )
            assertVisibleText("Owner workspace", timeoutMillis = 8_000L)
            assertVisibleText("Recipient vault")
            captureDisplay("welcome-role-selection")
        } finally {
            welcomeScenario.close()
        }

        // FolioVaultRoot's initialRole is a remember initializer. A second
        // setContent call in the same Activity does not model a fresh launch;
        // use a new ActivityScenario to accept the independent Owner route.
        val ownerScenario = launchAcceptanceActivity()
        try {
            installHarness(
                scenario = ownerScenario,
                role = "owner",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
                showOwnerReveal = true,
            )
            assertVisibleText("Owner vault", timeoutMillis = 8_000L)
            captureDisplay("owner-authorized-vault-reveal")
        } finally {
            ownerScenario.close()
        }
    }

    @Test
    fun connectedWelcomeAndAuthorizedRevealRenderTheReal3DVault() {
        enableInteractiveWindowRetrieval()
        val frameDurationsNs = Collections.synchronizedList(mutableListOf<Long>())
        val scenario = launchAcceptanceActivity(enableVault3D = true)
        val frameListener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            val totalDurationNs = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
            if (totalDurationNs > 0L) frameDurationsNs.add(totalDurationNs)
        }
        try {
            scenario.onActivity { activity ->
                activity.window.addOnFrameMetricsAvailableListener(
                    frameListener,
                    Handler(Looper.getMainLooper()),
                )
            }
            val connectedOwnerState = sampleOwnerState().copy(
                serviceHealth = HealthDto(
                    status = "ok",
                    storageBackend = "synthetic-test",
                    serverTime = "2026-12-13T12:00:00Z",
                    serverEpochSeconds = 1_797_178_000L,
                ),
            )
            installHarness(
                scenario = scenario,
                role = "welcome",
                ownerState = connectedOwnerState,
                recipientState = sampleRecipientState(),
                showOwnerReveal = true,
                enableVault3D = true,
            )
            assertVisibleText("Your documents. Your control.", timeoutMillis = 15_000L)
            assertVisibleText("Owner workspace", timeoutMillis = 15_000L)
            captureDisplay("welcome-3d-vault")

            // Exercise the same in-Activity route transition a real Owner uses.
            // The Welcome SceneView leaves the tree before the authorized reveal
            // appears; no second Activity or overlapping engine is created.
            clickVisibleText("Owner workspace")
            assertVisibleText("Owner vault", timeoutMillis = 8_000L)
            SystemClock.sleep(2_000L)
            captureDisplay("owner-authorized-vault-3d-reveal")
            assertVisibleText("Your vault, at a glance", timeoutMillis = 7_000L)
        } finally {
            runCatching {
                scenario.onActivity { activity ->
                    activity.window.removeOnFrameMetricsAvailableListener(frameListener)
                }
            }
            scenario.close()
        }

        val sortedFrameDurations = synchronized(frameDurationsNs) {
            frameDurationsNs.filter { it > 0L }.sorted()
        }
        if (sortedFrameDurations.isNotEmpty()) {
            fun percentile(fraction: Double): Double {
                val index = ((sortedFrameDurations.size - 1) * fraction)
                    .toInt()
                    .coerceIn(0, sortedFrameDurations.lastIndex)
                return sortedFrameDurations[index] / 1_000_000.0
            }
            val summary = String.format(
                Locale.US,
                "windowFrames=%d, p50=%.2fms, p95=%.2fms, max=%.2fms",
                sortedFrameDurations.size,
                percentile(0.50),
                percentile(0.95),
                sortedFrameDurations.last() / 1_000_000.0,
            )
            Log.i(
                "FOLIO_3D_FRAME_METRICS",
                "$summary. Window frame duration is a UI diagnostic, not a physical-GPU benchmark.",
            )
        } else {
            Log.w("FOLIO_3D_FRAME_METRICS", "No Window FrameMetrics samples were delivered during the 3D Welcome capture.")
        }
    }

    @Test
    fun primaryControlsMeet48DpTouchTargetOnWelcomeAndWorkspace() {
        enableInteractiveWindowRetrieval()
        val welcomeScenario = launchAcceptanceActivity()
        try {
            installHarness(
                scenario = welcomeScenario,
                role = "welcome",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
            )
            assertClickableTargetAtLeast48Dp("Connect to vault")
        } finally {
            welcomeScenario.close()
        }

        val ownerScenario = launchAcceptanceActivity()
        try {
            installHarness(
                scenario = ownerScenario,
                role = "owner",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
            )
            assertClickableTargetAtLeast48Dp("Overview")
            assertClickableTargetAtLeast48Dp("Library")
        } finally {
            ownerScenario.close()
        }
    }

    @Test
    fun ownerWorkspaceRemainsReachableAt200PercentSystemFontScale() {
        enableInteractiveWindowRetrieval()
        val scenario = launchAcceptanceActivity()
        try {
            setSystemFontScale(2.0f)
            scenario.recreate()
            SystemClock.sleep(1_000L)
            installHarness(
                scenario = scenario,
                role = "owner",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
            )
            scenario.onActivity { activity ->
                assertTrue(
                    "Android did not apply the requested 2x system font scale.",
                    activity.resources.configuration.fontScale >= 1.95f,
                )
            }
            assertVisibleText("Your vault, at a glance")
            clickVisibleText("Library")
            assertVisibleText("Document library")
            captureDisplay("owner-library-font-2x")
        } finally {
            setSystemFontScale(1.0f)
            scenario.recreate()
            scenario.close()
        }
    }

    @Test
    fun landscapeOwnerWorkspaceRemainsUsable() {
        enableInteractiveWindowRetrieval()
        val scenario = launchAcceptanceActivity()
        try {
            val ownerState = sampleOwnerState()
            val recipientState = sampleRecipientState()
            installHarness(scenario, "owner", ownerState, recipientState)

            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            SystemClock.sleep(1_200L)
            installHarness(scenario, "owner", ownerState, recipientState)
            assertVisibleText("Your vault, at a glance")
            scenario.onActivity { activity ->
                assertTrue(
                    "Landscape acceptance did not produce a landscape app window.",
                    activity.resources.configuration.screenWidthDp >
                        activity.resources.configuration.screenHeightDp,
                )
            }
            captureDisplay("owner-overview-landscape")
        } finally {
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            scenario.close()
        }
    }

    @Test
    fun ownerWorkspaceSupportsHardwareTabFocusTraversal() {
        enableInteractiveWindowRetrieval()
        val scenario = launchAcceptanceActivity()
        try {
            installHarness(
                scenario = scenario,
                role = "owner",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
            )
            scenario.onActivity { activity ->
                val contentRoot = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
                val composeHost = contentRoot.getChildAt(0)
                composeHost.isFocusableInTouchMode = true
                assertTrue(
                    "The Compose host must accept hardware-keyboard focus before Tab traversal.",
                    composeHost.requestFocus(),
                )
            }
            injectKey(KeyEvent.KEYCODE_TAB)
            val firstFocus = focusedControlLabel()
            assertTrue(
                "First Tab did not focus a named interactive control. focused=$firstFocus\nAccessibility tree:\n${accessibilitySummary()}",
                !firstFocus.isNullOrBlank(),
            )

            injectKey(KeyEvent.KEYCODE_TAB)
            val secondFocus = focusedControlLabel()
            assertTrue(
                "A second Tab did not advance to a different named control. first=$firstFocus second=$secondFocus\nAccessibility tree:\n${accessibilitySummary()}",
                !secondFocus.isNullOrBlank() && secondFocus != firstFocus,
            )
            captureDisplay("owner-keyboard-focus")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun authorizedVaultRevealCompletesWithSystemReducedMotionEnabled() {
        val previousScale = readShellOutput("settings get global animator_duration_scale").trim()
        var scenario: ActivityScenario<MainActivity>? = null
        try {
            readShellOutput("settings put global animator_duration_scale 0")
            val activeScenario = launchAcceptanceActivity()
            scenario = activeScenario
            installHarness(
                scenario = activeScenario,
                role = "owner",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
                showOwnerReveal = true,
            )
            assertVisibleText("Your vault, at a glance", timeoutMillis = 2_000L)
            captureDisplay("owner-authorized-vault-reduced-motion")
        } finally {
            val restoreScale = previousScale.takeIf { it.isNotBlank() && it != "null" } ?: "1.0"
            readShellOutput("settings put global animator_duration_scale $restoreScale")
            scenario?.close()
        }
    }

    @Test
    fun ownerWorkspaceRespectsVerticalBookAndHorizontalTabletopHinges() {
        val originalSize = Regex("Override size: (\\d+x\\d+)")
            .find(readShellOutput("wm size"))?.groupValues?.get(1)
        val originalDensity = Regex("Override density: (\\d+)")
            .find(readShellOutput("wm density"))?.groupValues?.get(1)
        var scenario: ActivityScenario<MainActivity>? = null
        try {
            // A 640 x 800 dp logical display is large enough for both adaptive
            // hinge layouts. Restore emulator overrides even if an assertion fails.
            readShellOutput("wm size 1280x1600")
            readShellOutput("wm density 320")
            SystemClock.sleep(500L)
            val activeScenario = launchAcceptanceActivity()
            scenario = activeScenario
            installHarness(
                scenario = activeScenario,
                role = "owner",
                ownerState = sampleOwnerState(),
                recipientState = sampleRecipientState(),
            )
            activeScenario.onActivity { activity ->
                assertTrue(
                    "The emulator display override did not produce a large-screen window.",
                    activity.resources.configuration.screenWidthDp >= 600 &&
                        activity.resources.configuration.screenHeightDp >= 520,
                )
                val hinge = TestFoldingFeature(
                    activity = activity,
                    size = 4,
                    state = FoldingFeature.State.HALF_OPENED,
                    orientation = FoldingFeature.Orientation.VERTICAL,
                )
                val hingeBounds = Rect(hinge.bounds)
                windowLayoutInfoPublisherRule.overrideWindowLayoutInfo(TestWindowLayoutInfo(listOf(hinge)))
                verticalHingeBounds.set(hingeBounds)
            }
            SystemClock.sleep(800L)
            assertVisibleText("Your vault, at a glance")
            val verticalNavigation = visibleLabelBounds("Overview")
            val verticalContent = visibleLabelBounds("Your vault, at a glance")
            assertTrue("Vertical book posture did not keep Overview navigation on the left side of the hinge.",
                verticalNavigation != null && verticalNavigation.right <= verticalHingeBounds.left + 16)
            assertTrue("Vertical book posture did not keep workspace content on the right side of the hinge.",
                verticalContent != null && verticalContent.left >= verticalHingeBounds.right - 16)
            captureDisplay("owner-book-fold")

            activeScenario.onActivity { activity ->
                val hinge = TestFoldingFeature(
                    activity = activity,
                    size = 4,
                    state = FoldingFeature.State.HALF_OPENED,
                    orientation = FoldingFeature.Orientation.HORIZONTAL,
                )
                val hingeBounds = Rect(hinge.bounds)
                windowLayoutInfoPublisherRule.overrideWindowLayoutInfo(TestWindowLayoutInfo(listOf(hinge)))
                horizontalHingeBounds.set(hingeBounds)
            }
            SystemClock.sleep(800L)
            val horizontalNavigation = visibleLabelBounds("Overview")
            val horizontalContent = visibleLabelBounds("Your vault, at a glance")
            assertTrue("Horizontal tabletop posture did not keep workspace content above the hinge.",
                horizontalContent != null && horizontalContent.bottom <= horizontalHingeBounds.top + 16)
            assertTrue("Horizontal tabletop posture did not keep navigation below the hinge.",
                horizontalNavigation != null && horizontalNavigation.top >= horizontalHingeBounds.bottom - 16)
            captureDisplay("owner-tabletop")
        } finally {
            scenario?.close()
            readShellOutput(if (originalSize != null) "wm size $originalSize" else "wm size reset")
            readShellOutput(if (originalDensity != null) "wm density $originalDensity" else "wm density reset")
        }
    }

    private fun launchAcceptanceActivity(enableVault3D: Boolean = false): ActivityScenario<MainActivity> {
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java).apply {
            if (!enableVault3D) {
                putExtra(MainActivity.EXTRA_DISABLE_VAULT_3D_FOR_UI_ACCEPTANCE, true)
            }
        }
        return ActivityScenario.launch(intent)
    }

    private fun installHarness(
        scenario: ActivityScenario<MainActivity>,
        role: String,
        ownerState: OwnerUiState,
        recipientState: RecipientUiState,
        ownerTab: String = "Overview",
        recipientTab: String = "Library",
        showOwnerReveal: Boolean = false,
        enableVault3D: Boolean = false,
    ) {
        scenario.onActivity { activity ->
            val repository = VaultRepository(
                bindingStore = SecureBindingStore(activity.applicationContext),
                keyManager = AndroidKeystoreDeviceKeyManager(),
                tokenVault = InMemoryTokenVault(),
            )
            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return when (modelClass) {
                        OwnerViewModel::class.java -> OwnerViewModel(repository) as T
                        RecipientViewModel::class.java -> RecipientViewModel(repository) as T
                        else -> throw IllegalArgumentException(
                            "Unsupported UI acceptance ViewModel: ${modelClass.name}",
                        )
                    }
                }
            }
            val provider = ViewModelProvider(activity, factory)
            val owner = provider[OwnerViewModel::class.java]
            val recipient = provider[RecipientViewModel::class.java]
            // Dispose MainActivity's live production composition before injecting
            // a synthetic route. This guarantees remember(initialRole/tab) is fresh.
            activity.findViewById<android.view.ViewGroup>(android.R.id.content).removeAllViews()
            activity.setContent {
                FolioVaultRoot(
                    owner = owner,
                    recipient = recipient,
                    ownerState = ownerState,
                    recipientState = recipientState,
                    initialRole = role,
                    initialOwnerTab = ownerTab,
                    initialRecipientTab = recipientTab,
                    enableWorkspaceRefreshEffects = false,
                    showOwnerAuthorizationReveal = showOwnerReveal,
                    enableVault3D = enableVault3D,
                )
            }
        }
        SystemClock.sleep(900L)
    }

    private val verticalHingeBounds = Rect()
    private val horizontalHingeBounds = Rect()

    private fun injectKey(keyCode: Int) {
        // Instrumentation dispatches a complete hardware-style key press to the
        // focused Activity and waits for the main looper to process both events.
        instrumentation.sendKeyDownUpSync(keyCode)
        instrumentation.waitForIdleSync()
        SystemClock.sleep(180L)
    }

    private fun findFocusedLabel(node: AccessibilityNodeInfo): String? {
        if (node.isFocused) {
            val label = node.text?.toString()?.trim().takeUnless { it.isNullOrBlank() }
                ?: node.contentDescription?.toString()?.trim().takeUnless { it.isNullOrBlank() }
            if (!label.isNullOrBlank()) return label
        }
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            try {
                val label = findFocusedLabel(child)
                if (!label.isNullOrBlank()) return label
            } finally {
                child.recycle()
            }
        }
        return null
    }

    private fun focusedControlLabel(): String? {
        val roots = accessibilityRoots()
        return try {
            roots.firstNotNullOfOrNull(::findFocusedLabel)
        } finally {
            roots.forEach(AccessibilityNodeInfo::recycle)
        }
    }

    private fun findVisibleLabelBounds(node: AccessibilityNodeInfo, expected: String): Rect? {
        if (matchesLabel(node, expected)) {
            return Rect().also(node::getBoundsInScreen)
        }
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            try {
                val bounds = findVisibleLabelBounds(child, expected)
                if (bounds != null) return bounds
            } finally {
                child.recycle()
            }
        }
        return null
    }

    private fun visibleLabelBounds(expected: String): Rect? {
        val roots = accessibilityRoots()
        return try {
            roots.firstNotNullOfOrNull { findVisibleLabelBounds(it, expected) }
        } finally {
            roots.forEach(AccessibilityNodeInfo::recycle)
        }
    }

    private fun sampleBinding() = PersistedDeviceBinding(
        serverUrl = "https://ui-acceptance.invalid",
        deviceId = "synthetic-device-01",
        documentId = "synthetic-document-01",
        activationRef = "FOLIO-DEMO-001",
        recipientLabel = "Research Recipient",
        documentTitle = "Security Architecture Notes",
        ownerNote = "Synthetic UI acceptance content only.",
        pageCount = 3,
        keyFingerprint = "A1B2C3D4E5F60708",
        keySecurityLevel = "SOFTWARE",
        keyAlias = "ui-acceptance-only",
        folderId = "synthetic-folder-01",
        folderName = "Research",
    )

    private fun sampleOwnerState(): OwnerUiState {
        val binding = sampleBinding()
        val created = "2026-12-13T12:00:00Z"
        val device = DeviceSummaryDto(
            deviceId = binding.deviceId,
            activationRef = binding.activationRef,
            keyFingerprint = binding.keyFingerprint,
            keyAlgorithm = "EC_P256_SHA256",
            keySecurityLevel = binding.keySecurityLevel,
            deviceLabel = "Synthetic Android device",
            isRevoked = false,
            isDocumentBanned = false,
            isGlobalDeviceBanned = false,
            createdAt = created,
        )
        val document = OwnerDocumentItemDto(
            documentId = binding.documentId,
            title = binding.documentTitle,
            recipientLabel = binding.recipientLabel,
            folderId = binding.folderId,
            folderName = binding.folderName,
            ownerNote = binding.ownerNote,
            fileSizeBytes = 1_572_864,
            pageCount = 3,
            isEnabled = true,
            createdAt = created,
            boundDevices = listOf(device),
        )
        val folderDocument = FolderDocumentDto(
            documentId = binding.documentId,
            title = binding.documentTitle,
            recipientLabel = binding.recipientLabel,
            folderId = binding.folderId,
            folderName = binding.folderName,
            isEnabled = true,
            activeDeviceCount = 1,
            createdAt = created,
        )
        val notification = VaultNotificationDto(
            id = "synthetic-notification-01",
            deviceId = binding.deviceId,
            audience = "owner",
            notificationType = "renewal_requested",
            title = "Renewal requested",
            body = "Research Recipient requested renewed document access.",
            relatedId = binding.documentId,
            isRead = false,
            createdAt = created,
        )
        val chatMessage = ChatMessageItemDto(
            id = "synthetic-message-01",
            senderRole = "recipient",
            senderLabel = binding.recipientLabel,
            body = "Please confirm the latest document revision.",
            moderationStatus = "visible",
            createdAt = created,
        )
        return OwnerUiState(
            serverUrl = "https://ui-acceptance.invalid",
            serverUrlDraft = "https://ui-acceptance.invalid",
            isAuthenticated = true,
            credentialVersion = 1,
            sessionExpiresAtEpoch = 1_797_178_000L,
            documents = listOf(document),
            folders = listOf(
                OwnerFolderDto(
                    folderId = binding.folderId ?: "synthetic-folder-01",
                    name = binding.folderName ?: "Research",
                    documentCount = 1,
                    createdAt = created,
                    updatedAt = created,
                    documents = listOf(folderDocument),
                ),
            ),
            storageInventory = OwnerStorageInventoryDto(
                sourceObjectCount = 1,
                sourceBytes = 1_572_864,
                preparedPageObjectCount = 3,
                preparedPageBytes = 983_040,
                totalObjectCount = 4,
                totalBytes = 2_555_904,
                measuredAt = created,
            ),
            globalDeviceBans = listOf(
                GlobalDeviceBanDto(
                    keyFingerprint = "0F1E2D3C4B5A6978",
                    reason = "Synthetic review record",
                    bannedAt = created,
                    recoveryDocumentCount = 1,
                ),
            ),
            hasLoadedDocuments = true,
            renewalRequests = listOf(
                RenewalRequestDto(
                    id = "synthetic-renewal-01",
                    documentId = binding.documentId,
                    documentTitle = binding.documentTitle,
                    recipientLabel = binding.recipientLabel,
                    deviceId = binding.deviceId,
                    deviceLabel = "Synthetic Android device",
                    keyFingerprint = binding.keyFingerprint,
                    status = "pending",
                    requestedAt = created,
                    decisionDeadline = "2026-12-14T12:00:00Z",
                ),
            ),
            activityNotifications = listOf(notification),
            chatConversations = listOf(
                ChatConversationItemDto(
                    id = "synthetic-conversation-01",
                    documentId = binding.documentId,
                    documentTitle = binding.documentTitle,
                    recipientLabel = binding.recipientLabel,
                    status = "accepted",
                    lastMessage = ChatMessagePreviewDto(
                        id = chatMessage.id,
                        senderRole = chatMessage.senderRole,
                        senderLabel = chatMessage.senderLabel,
                        body = chatMessage.body,
                        moderationStatus = chatMessage.moderationStatus,
                        createdAt = created,
                    ),
                    unreadCount = 1,
                    updatedAt = created,
                ),
            ),
            selectedChatTimeline = ChatTimelineResponseDto(
                conversationId = "synthetic-conversation-01",
                requestStatus = "accepted",
                messages = listOf(chatMessage),
                requests = emptyList(),
                presence = ChatPresenceDto(ownerOnline = true, recipientOnline = true),
            ),
            selectedChatConversationId = "synthetic-conversation-01",
            chatNeedsRefresh = false,
        )
    }

    private fun sampleRecipientState(): RecipientUiState {
        val binding = sampleBinding()
        val created = "2026-12-13T12:00:00Z"
        return RecipientUiState(
            serverUrl = "https://ui-acceptance.invalid",
            screenState = RecipientScreenState.BoundVault(
                BoundGrantState(
                    bindings = listOf(binding),
                    activeTokenDeviceIds = setOf(binding.deviceId),
                    tokenExpiresAtEpochSec = mapOf(binding.deviceId to 1_797_178_000L),
                ),
            ),
            chatBindingDeviceId = binding.deviceId,
            chatTimeline = ChatTimelineResponseDto(
                conversationId = "synthetic-conversation-01",
                requestStatus = "accepted",
                messages = listOf(
                    ChatMessageItemDto(
                        id = "synthetic-recipient-message-01",
                        senderRole = "owner",
                        senderLabel = "FolioVault Owner",
                        body = "The latest revision is ready for review.",
                        moderationStatus = "visible",
                        createdAt = created,
                    ),
                ),
                requests = emptyList(),
                presence = ChatPresenceDto(ownerOnline = true, recipientOnline = true),
            ),
            chatNeedsRefresh = false,
            notifications = listOf(
                VaultNotificationDto(
                    id = "synthetic-recipient-notification-01",
                    deviceId = binding.deviceId,
                    audience = "recipient",
                    notificationType = "document_updated",
                    title = "Document updated",
                    body = "A newer protected document revision is available.",
                    relatedId = binding.documentId,
                    isRead = false,
                    createdAt = created,
                ),
            ),
            notificationBindingKey = binding.deviceId,
        )
    }

    private fun createSyntheticPdfPage(page: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(30, 58, 76)
            textSize = 30f
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.SANS_SERIF,
                android.graphics.Typeface.BOLD,
            )
        }
        canvas.drawText("Synthetic protected PDF", 48f, 88f, paint)
        paint.textSize = 20f
        paint.typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.SANS_SERIF,
            android.graphics.Typeface.NORMAL,
        )
        canvas.drawText("UI acceptance sample — page $page of 3", 48f, 136f, paint)
        canvas.drawLine(48f, 164f, 672f, 164f, paint)
        canvas.drawText("No user document content is present.", 48f, 220f, paint)
        return bitmap
    }

    private fun enableInteractiveWindowRetrieval() {
        val automation = instrumentation.uiAutomation
        val serviceInfo = automation.serviceInfo
        serviceInfo.flags =
            serviceInfo.flags or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        automation.setServiceInfo(serviceInfo)
        SystemClock.sleep(250L)
    }

    private fun accessibilityRoots(): List<AccessibilityNodeInfo> {
        val automation = instrumentation.uiAutomation
        val roots = mutableListOf<AccessibilityNodeInfo>()
        automation.windows.forEach { window ->
            try {
                if (window.type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                    val root = window.root
                    if (root != null) roots += root
                }
            } finally {
                window.recycle()
            }
        }
        val activeRoot = automation.rootInActiveWindow
        if (activeRoot != null && roots.none { it.windowId == activeRoot.windowId }) {
            roots += activeRoot
        } else {
            activeRoot?.recycle()
        }
        return roots
    }

    private fun accessibilitySummary(limit: Int = 80): String {
        val roots = accessibilityRoots()
        val entries = mutableListOf<String>()

        fun visit(node: AccessibilityNodeInfo, depth: Int) {
            if (entries.size >= limit) return
            val text = node.text?.toString()?.trim().orEmpty()
            val description = node.contentDescription?.toString()?.trim().orEmpty()
            val label = when {
                text.isNotBlank() && description.isNotBlank() && text != description -> "$text | $description"
                text.isNotBlank() -> text
                else -> description
            }
            if (label.isNotBlank()) {
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                val actions = node.actionList.joinToString(",") { it.id.toString() }
                entries += "depth=$depth label=\"${label.take(120)}\" visible=${node.isVisibleToUser} clickable=${node.isClickable} focusable=${node.isFocusable} focused=${node.isFocused} actions=[$actions] bounds=$bounds"
            }
            for (index in 0 until node.childCount) {
                if (entries.size >= limit) break
                val child = node.getChild(index) ?: continue
                try {
                    visit(child, depth + 1)
                } finally {
                    child.recycle()
                }
            }
        }

        return try {
            roots.forEach { root ->
                if (entries.size < limit) visit(root, 0)
            }
            entries.take(limit).joinToString(separator = "\n").ifBlank { "<no labeled accessibility nodes>" }
        } finally {
            roots.forEach(AccessibilityNodeInfo::recycle)
        }
    }

    private fun matchesLabel(node: AccessibilityNodeInfo, expected: String): Boolean {
        val text = node.text?.toString()?.trim()
        val description = node.contentDescription?.toString()?.trim()
        return node.isVisibleToUser &&
            (text.equals(expected, ignoreCase = true) ||
                description.equals(expected, ignoreCase = true))
    }

    private fun normalizeAccessibilityLabel(value: String?): String =
        value.orEmpty()
            .replace('\u00A0', ' ')
            .replace('\u200B', ' ')
            .replace('\uFEFF', ' ')
            .replace(Regex("\\\\s+"), " ")
            .trim()

    private fun containsLabel(node: AccessibilityNodeInfo, expected: String): Boolean {
        val normalizedExpected = normalizeAccessibilityLabel(expected)
        val normalizedText = normalizeAccessibilityLabel(node.text?.toString())
        val normalizedDescription = normalizeAccessibilityLabel(node.contentDescription?.toString())
        if (node.isVisibleToUser &&
            (normalizedText.contains(normalizedExpected, ignoreCase = true) ||
                normalizedDescription.contains(normalizedExpected, ignoreCase = true))
        ) return true
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            try {
                if (containsLabel(child, expected)) return true
            } finally {
                child.recycle()
            }
        }
        return false
    }

    private fun waitForVisibleText(expected: String, timeoutMillis: Long = 8_000L): Boolean {
        val deadline = SystemClock.uptimeMillis() + timeoutMillis
        do {
            instrumentation.waitForIdleSync()
            val roots = accessibilityRoots()
            val found = try {
                roots.any { containsLabel(it, expected) }
            } finally {
                roots.forEach(AccessibilityNodeInfo::recycle)
            }
            if (found) return true
            SystemClock.sleep(200L)
        } while (SystemClock.uptimeMillis() < deadline)
        return false
    }

    private fun setSystemFontScale(scale: Float) {
        val descriptor = instrumentation.uiAutomation.executeShellCommand(
            "settings put system font_scale $scale",
        )
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { input ->
            input.readBytes()
        }
        SystemClock.sleep(500L)
    }

    private fun hasAccessibleClickAction(node: AccessibilityNodeInfo): Boolean =
        node.isClickable || node.actionList.any { action ->
            action.id == AccessibilityNodeInfo.ACTION_CLICK
        }

    private fun clickableBounds(node: AccessibilityNodeInfo, expected: String): android.graphics.Rect? {
        if (matchesLabel(node, expected)) {
            var candidate = AccessibilityNodeInfo.obtain(node)
            var depth = 0
            while (depth < 8) {
                if (hasAccessibleClickAction(candidate)) {
                    val bounds = android.graphics.Rect()
                    candidate.getBoundsInScreen(bounds)
                    candidate.recycle()
                    return bounds
                }
                val parent = candidate.parent ?: break
                candidate.recycle()
                candidate = parent
                depth += 1
            }
            candidate.recycle()

            // Some Compose merged-semantics trees retain the label on the parent
            // while the click action is exposed by a virtual descendant.
            fun findActionInDescendants(current: AccessibilityNodeInfo): android.graphics.Rect? {
                if (hasAccessibleClickAction(current)) {
                    return android.graphics.Rect().also(current::getBoundsInScreen)
                }
                for (index in 0 until current.childCount) {
                    val child = current.getChild(index) ?: continue
                    try {
                        val bounds = findActionInDescendants(child)
                        if (bounds != null) return bounds
                    } finally {
                        child.recycle()
                    }
                }
                return null
            }
            findActionInDescendants(node)?.let { return it }
        }
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            try {
                val bounds = clickableBounds(child, expected)
                if (bounds != null) return bounds
            } finally {
                child.recycle()
            }
        }
        return null
    }

    private fun assertClickableTargetAtLeast48Dp(expected: String) {
        val roots = accessibilityRoots()
        val bounds = try {
            roots.firstNotNullOfOrNull { clickableBounds(it, expected) }
        } finally {
            roots.forEach(AccessibilityNodeInfo::recycle)
        }
        assertTrue(
            "No clickable accessibility target found for $expected\nAccessibility tree:\n${accessibilitySummary()}",
            bounds != null,
        )
        val density = instrumentation.targetContext.resources.displayMetrics.density
        val widthDp = bounds!!.width() / density
        val heightDp = bounds.height() / density
        assertTrue(
            "$expected target width is below 48 dp: ${"%.1f".format(widthDp)} dp",
            widthDp >= 48f,
        )
        assertTrue(
            "$expected target height is below 48 dp: ${"%.1f".format(heightDp)} dp",
            heightDp >= 48f,
        )
    }

    private fun assertVisibleText(expected: String, timeoutMillis: Long = 8_000L) {
        val visible = waitForVisibleText(expected, timeoutMillis)
        assertTrue(
            "Expected accessibility label was not rendered: $expected\nAccessibility tree:\n${accessibilitySummary()}",
            visible,
        )
    }

    private fun clickNode(node: AccessibilityNodeInfo, expected: String): Boolean {
        if (matchesLabel(node, expected)) {
            if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            val parent = node.parent
            if (parent != null) {
                try {
                    if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                } finally {
                    parent.recycle()
                }
            }
        }
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            try {
                if (clickNode(child, expected)) return true
            } finally {
                child.recycle()
            }
        }
        return false
    }

    private fun clickVisibleText(expected: String) {
        val roots = accessibilityRoots()
        val clicked = try {
            roots.any { clickNode(it, expected) }
        } finally {
            roots.forEach(AccessibilityNodeInfo::recycle)
        }
        assertTrue("Could not activate the visible navigation/action label: $expected", clicked)
        SystemClock.sleep(750L)
    }

    private fun captureDisplay(name: String) {
        require(name.matches(Regex("[a-z0-9-]+")))
        val remoteDirectory = "/data/local/tmp/foliovault-ui-acceptance"
        val remotePath = "$remoteDirectory/$name.png"

        // screencap writes PNG bytes to stdout. Read the bytes from the shell
        // pipe, then write them into the pre-created shared directory.
        val screenshotDescriptor = instrumentation.uiAutomation.executeShellCommand("screencap -p")
        val png = ParcelFileDescriptor.AutoCloseInputStream(screenshotDescriptor).use { it.readBytes() }
        val signature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        )
        assertTrue("$name screencap returned an empty or invalid PNG (" + png.size + " bytes).",
            png.size >= 1_024 && png.copyOfRange(0, 8).contentEquals(signature))

        val pipes = instrumentation.uiAutomation.executeShellCommandRwe("cat > '$remotePath'")
        assertTrue("$name screenshot export did not provide all shell streams.", pipes.size == 3)
        try {
            ParcelFileDescriptor.AutoCloseOutputStream(pipes[1]).use { sink ->
                sink.write(png)
            }
            val stdout = ParcelFileDescriptor.AutoCloseInputStream(pipes[0])
                .use { it.readBytes().decodeToString() }
            val stderr = ParcelFileDescriptor.AutoCloseInputStream(pipes[2])
                .use { it.readBytes().decodeToString() }
            assertTrue("$name screenshot export wrote unexpected stdout: $stdout", stdout.isBlank())
            assertTrue("$name screenshot export failed: $stderr", stderr.isBlank())
        } finally {
            pipes.forEach { descriptor -> runCatching { descriptor.close() } }
        }

        val fileCheck = readShellOutput(
            "[ -f '$remotePath' ] && [ -s '$remotePath' ] && echo FILE_OK || echo NOT_A_FILE",
        )
        assertTrue("$name screenshot path is not a non-empty regular file.", fileCheck.trim() == "FILE_OK")
        val byteCount = readShellOutput("stat -c %s '$remotePath'").trim().toLongOrNull() ?: 0L
        assertTrue("$name screenshot export changed or truncated PNG bytes ($byteCount != " + png.size + ").",
            byteCount == png.size.toLong())
    }

    private fun readShellOutput(command: String): String {
        val descriptor = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
    }
}
