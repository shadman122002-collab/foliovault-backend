package com.example

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.content.ComponentCallbacks2
import android.content.Intent
import android.os.Bundle
import android.os.Build
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.function.Consumer
import com.example.data.VaultRepository
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.SecureBindingStore
import com.example.ui.screens.ActivationScreen
import com.example.ui.screens.ChatInboxScreen
import com.example.ui.screens.ChatThreadLaunch
import com.example.ui.screens.FolioVaultWordmark
import com.example.ui.screens.FolioVaultBrandMark
import com.example.ui.screens.FolioOwnerAvatar
import com.example.ui.screens.DocumentVaultScreen
import com.example.ui.screens.OwnerConsoleScreen
import com.example.ui.screens.OfflineConnectionBanner
import com.example.ui.screens.ProtectedPageViewerScreen
import com.example.ui.screens.PdfPreparationScreen
import com.example.ui.screens.SecurityStatusPill
import com.example.ui.theme.FolioVaultTheme
import com.example.ui.theme.HairlineBorder
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.OwnerChatTarget
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientViewModel


private fun hasValidatedInternet(
    connectivityManager: ConnectivityManager,
    network: Network? = connectivityManager.activeNetwork,
): Boolean {
    val active = network ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(active) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

enum class AppRoleTab { RECIPIENT, CHAT, OWNER }

data class NotificationLaunch(
    val notificationType: String,
    val relatedId: String?,
    val grantId: String?,
    val deviceId: String?,
    val notificationId: String?,
)

class MainActivity : ComponentActivity() {

    private val notificationLaunch = MutableStateFlow<NotificationLaunch?>(null)
    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val captureWarning = MutableStateFlow<String?>(null)
    private var screenRecordingCallback: Consumer<Int>? = null
    private var recordingVisible = false
    @Volatile private var activeProtectedDeviceId: String? = null
    private var onFocusLostCallback: (() -> Unit)? = null
    private var onFocusGainedCallback: (() -> Unit)? = null
    private var onTrimMemoryCallback: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        captureNotificationIntent(intent)
        enableEdgeToEdge()
        createNotificationChannel()

        val repository = VaultRepository(
            bindingStore = SecureBindingStore(applicationContext),
            keyManager = AndroidKeystoreDeviceKeyManager(),
            tokenVault = InMemoryTokenVault(),
        )

        val themePreferences = getSharedPreferences("foliovault_preferences", MODE_PRIVATE)

        setContent {
            var themeMode by rememberSaveable {
                mutableStateOf(themePreferences.getString("theme_mode", "system")?.takeIf {
                    it == "system" || it == "light" || it == "dark"
                } ?: "system")
            }
            val isDarkTheme = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            SideEffect {
                val systemBars = WindowCompat.getInsetsController(window, window.decorView)
                systemBars.isAppearanceLightStatusBars = !isDarkTheme
                systemBars.isAppearanceLightNavigationBars = !isDarkTheme
            }
            FolioVaultTheme(darkTheme = isDarkTheme) {
                val connectivityManager = remember { getSystemService(ConnectivityManager::class.java) }
                var isInternetAvailable by remember { mutableStateOf(hasValidatedInternet(connectivityManager)) }
                DisposableEffect(connectivityManager) {
                    val callback = object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            runOnUiThread {
                                isInternetAvailable = hasValidatedInternet(connectivityManager, network)
                            }
                        }

                        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                            runOnUiThread {
                                isInternetAvailable = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                            }
                        }

                        override fun onLost(network: Network) {
                            runOnUiThread {
                                isInternetAvailable = hasValidatedInternet(connectivityManager)
                            }
                        }
                    }
                    val registered = runCatching {
                        connectivityManager.registerDefaultNetworkCallback(callback)
                        true
                    }.getOrDefault(false)
                    onDispose {
                        if (registered) runCatching { connectivityManager.unregisterNetworkCallback(callback) }
                    }
                }

                val recipientViewModel: RecipientViewModel = viewModel { RecipientViewModel(repository) }
                val ownerViewModel: OwnerViewModel = viewModel { OwnerViewModel(repository) }
                val chatViewModel: ChatViewModel = viewModel { ChatViewModel(repository) }

                val recipientState by recipientViewModel.uiState.collectAsStateWithLifecycle()
                val ownerState by ownerViewModel.uiState.collectAsStateWithLifecycle()
                val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()
                val captureWarningMessage by captureWarning.collectAsStateWithLifecycle()
                val notificationLaunchState by notificationLaunch.collectAsStateWithLifecycle()

                // Apply app-wide FLAG_SECURE synchronously in composition, before the next frame is drawn.
                SideEffect {
                    // Secure the entire app surface: PDFs, chats, Owner/Admin and AI chat.
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    activeProtectedDeviceId = recipientState.viewer.documentBinding
                        ?.deviceId
                        ?.takeIf { recipientState.viewer.isOpen }
                }

                // Veil and release RAM bitmaps immediately on backgrounding or focus loss
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(lifecycleOwner) {
                    onFocusLostCallback = { recipientViewModel.onViewerPausedOrBackgrounded() }
                    onFocusGainedCallback = { recipientViewModel.onViewerResumed() }
                    onTrimMemoryCallback = { recipientViewModel.onViewerMemoryPressure() }

                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE,
                            Lifecycle.Event.ON_STOP -> recipientViewModel.onViewerPausedOrBackgrounded()
                            Lifecycle.Event.ON_RESUME -> recipientViewModel.onViewerResumed()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        onFocusLostCallback = null
                        onFocusGainedCallback = null
                        onTrimMemoryCallback = null
                    }
                }

                FolioVaultAppShell(
                    recipientState = recipientState,
                    ownerState = ownerState,
                    chatState = chatState,
                    recipientViewModel = recipientViewModel,
                    ownerViewModel = ownerViewModel,
                    chatViewModel = chatViewModel,
                    darkTheme = isDarkTheme,
                    themeMode = themeMode,
                    onThemeModeChange = { selectedMode ->
                        themeMode = selectedMode
                        themePreferences.edit().putString("theme_mode", selectedMode).apply()
                    },
                    isInternetAvailable = isInternetAvailable,
                    captureWarningMessage = captureWarningMessage,
                    onDismissCaptureWarning = { captureWarning.value = null },
                    notificationLaunch = notificationLaunchState,
                    onConsumeNotificationLaunch = { notificationLaunch.value = null },
                )
            }
        }

        requestNotificationPermissionIfNeeded()

        if (Build.VERSION.SDK_INT >= 35) {
            val capturePreferences = getSharedPreferences("foliovault_capture_policy", MODE_PRIVATE)
            recordingVisible = capturePreferences.getBoolean("recording_visible", false)
            val callback = Consumer<Int> { state ->
                if (state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE && !recordingVisible) {
                    recordingVisible = true
                    capturePreferences.edit().putBoolean("recording_visible", true).apply()
                    runOnUiThread { showCapturePolicyWarning() }
                    lifecycleScope.launch {
                        val result = repository.reportCaptureEventFromCurrentBinding(activeProtectedDeviceId)
                        val captureResponse = (result as? com.example.data.VaultResult.Success)?.data
                        captureWarning.value = captureResponse?.message?.let { message ->
                            "$message Android does not detect external cameras."
                        } ?: "Screen recording visibility was detected, but the signed server report could not be confirmed. No server ban is claimed. Android cannot detect external cameras."
                    }
                } else if (state != WindowManager.SCREEN_RECORDING_STATE_VISIBLE) {
                    recordingVisible = false
                    capturePreferences.edit().putBoolean("recording_visible", false).apply()
                }
            }
            screenRecordingCallback = callback
            runCatching { windowManager.addScreenRecordingCallback(mainExecutor, callback) }
                .onFailure { screenRecordingCallback = null }
        }
    }

    private fun showCapturePolicyWarning() {
        captureWarning.value = "Screen recording visibility detected. Sending a signed report for the active registered device key…"
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= 35) {
            screenRecordingCallback?.let { callback ->
                runCatching { windowManager.removeScreenRecordingCallback(callback) }
            }
        }
        screenRecordingCallback = null
        super.onDestroy()
    }

    private fun captureNotificationIntent(intent: Intent?) {
        val type = intent?.getStringExtra("notification_type")?.takeIf { it.isNotBlank() } ?: return
        notificationLaunch.value = NotificationLaunch(
            notificationType = type,
            relatedId = intent.getStringExtra("related_id"),
            grantId = intent.getStringExtra("grant_id"),
            deviceId = intent.getStringExtra("device_id"),
            notificationId = intent.getStringExtra("notification_id"),
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureNotificationIntent(intent)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            FOLIOVAULT_NOTIFICATION_CHANNEL_ID,
            "FolioVault access updates",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Document expiry, renewal decisions, and secure access updates."
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        const val FOLIOVAULT_NOTIFICATION_CHANNEL_ID = "foliovault_access_updates"
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            onTrimMemoryCallback?.invoke()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            onFocusLostCallback?.invoke()
        } else {
            onFocusGainedCallback?.invoke()
        }
    }
}

@Composable
fun FolioVaultAppShell(
    recipientState: com.example.ui.viewmodel.RecipientUiState,
    ownerState: com.example.ui.viewmodel.OwnerUiState,
    chatState: com.example.ui.viewmodel.ChatUiState,
    recipientViewModel: RecipientViewModel,
    ownerViewModel: OwnerViewModel,
    chatViewModel: ChatViewModel,
    darkTheme: Boolean,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    isInternetAvailable: Boolean = true,
    captureWarningMessage: String? = null,
    onDismissCaptureWarning: () -> Unit = {},
    notificationLaunch: NotificationLaunch? = null,
    onConsumeNotificationLaunch: () -> Unit = {},
) {
    var activeTab by rememberSaveable { mutableStateOf(AppRoleTab.RECIPIENT) }
    var lastRoleTab by rememberSaveable { mutableStateOf(AppRoleTab.RECIPIENT) }
    var recipientSection by rememberSaveable { mutableStateOf("overview") }
    var ownerSection by rememberSaveable { mutableStateOf("overview") }
    var isThemeMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var isOwnerProfileExpanded by rememberSaveable { mutableStateOf(false) }
    val appBarGlassColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.surface.copy(alpha = if (darkTheme) 0.70f else 0.80f),
        animationSpec = tween(durationMillis = com.example.ui.screens.folioMotionDurationMillis(260)),
        label = "app-bar-theme-transition",
    )
    val bottomBarGlassColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.background.copy(alpha = if (darkTheme) 0.82f else 0.92f),
        animationSpec = tween(durationMillis = com.example.ui.screens.folioMotionDurationMillis(260)),
        label = "bottom-bar-theme-transition",
    )
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var previousFeedback by remember {
        mutableStateOf(
            listOf(
                recipientState.statusBanner,
                recipientState.errorBanner,
                ownerState.statusBanner,
                ownerState.errorBanner,
            )
        )
    }
    var previousChatFeedback by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var pendingChatLaunch by remember { mutableStateOf<ChatThreadLaunch?>(null) }

    // Centralized action feedback: all Owner/Recipient operations that publish
    // a status or error now receive a visible snackbar confirmation.
    LaunchedEffect(
        recipientState.statusBanner,
        recipientState.errorBanner,
        ownerState.statusBanner,
        ownerState.errorBanner,
    ) {
        val current = listOf(
            recipientState.statusBanner,
            recipientState.errorBanner,
            ownerState.statusBanner,
            ownerState.errorBanner,
        )
        current.indices.filter { current[it] != previousFeedback[it] }.forEach { index ->
            val message = current[index]
            if (!message.isNullOrBlank()) {
                snackbarHostState.showSnackbar(
                    (if (index == 1 || index == 3) "⚠ " else "✓ ") + message
                )
            }
        }
        previousFeedback = current
    }

    LaunchedEffect(chatState.recipientThreads, chatState.ownerThreads) {
        val current = buildMap {
            chatState.recipientThreads.forEach { (key, thread) ->
                thread.status?.let { put("recipient:$key:status", it) }
                thread.error?.let { put("recipient:$key:error", it) }
            }
            chatState.ownerThreads.forEach { (key, thread) ->
                thread.status?.let { put("owner:$key:status", it) }
                thread.error?.let { put("owner:$key:error", it) }
            }
        }
        current.entries.filter { (key, value) -> previousChatFeedback[key] != value }
            .forEach { (key, message) ->
                if (message.isNotBlank()) {
                    snackbarHostState.showSnackbar(
                        (if (key.endsWith(":error")) "⚠ " else "✓ ") + message
                    )
                }
            }
        previousChatFeedback = current
    }

    LaunchedEffect(notificationLaunch?.notificationId, notificationLaunch?.notificationType, recipientState.screenState, ownerState.isAuthenticated) {
        val launch = notificationLaunch ?: return@LaunchedEffect
        when {
            launch.notificationType == "RENEWAL_REQUEST" -> {
                lastRoleTab = AppRoleTab.OWNER
                activeTab = AppRoleTab.OWNER
                if (!ownerState.isAuthenticated) return@LaunchedEffect
                ownerViewModel.refreshOwnerNotifications()
                ownerViewModel.refreshOwnerRenewalRequests()
                onConsumeNotificationLaunch()
            }
            launch.notificationType.startsWith("CHAT") -> {
                val ownerChat = launch.deviceId == null && launch.grantId == null
                pendingChatLaunch = ChatThreadLaunch(
                    isOwner = ownerChat,
                    grantId = launch.grantId,
                    deviceId = launch.deviceId,
                    conversationId = launch.relatedId,
                )
                lastRoleTab = if (ownerChat) AppRoleTab.OWNER else AppRoleTab.RECIPIENT
                activeTab = AppRoleTab.CHAT
                onConsumeNotificationLaunch()
            }
            else -> {
                lastRoleTab = AppRoleTab.RECIPIENT
                activeTab = AppRoleTab.RECIPIENT
                recipientSection = "library"
                val bindings = (recipientState.screenState as? RecipientScreenState.BoundVault)?.grants?.bindings.orEmpty()
                val binding = bindings.firstOrNull { it.deviceId == launch.deviceId }
                    ?: bindings.firstOrNull { it.documentId == launch.relatedId }
                if (binding == null) {
                    recipientViewModel.initialize()
                    return@LaunchedEffect
                }
                when (launch.notificationType) {
                    "RENEWAL_APPROVED" -> recipientViewModel.openProtectedDocument(binding)
                    "RENEWAL_REJECTED",
                    "ACCESS_EXPIRED",
                    "ACCESS_EXPIRED_DAILY",
                    "ACCESS_EXPIRING_10M",
                    "ACCESS_EXPIRING_5M" -> {
                        // Keep the Recipient in the Library so the expired grant's
                        // Request Renewal action is available instead of attempting
                        // to render a document whose access has already expired.
                    }
                    else -> recipientViewModel.openProtectedDocument(binding)
                }
                onConsumeNotificationLaunch()
            }
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab != AppRoleTab.OWNER) isOwnerProfileExpanded = false
    }

    LaunchedEffect(ownerState.isAuthenticated) {
        if (!ownerState.isAuthenticated) {
            // Owner session expiry/logout must drop cached chat text and cancel in-flight
            // Owner-only requests; Recipient threads remain independent.
            chatViewModel.clearOwnerChats()
        }
    }

    LaunchedEffect(chatState.ownerSessionExpired) {
        if (chatState.ownerSessionExpired) {
            ownerViewModel.signOut()
            chatViewModel.consumeOwnerSessionExpired()
        }
    }

    LaunchedEffect(activeTab, lastRoleTab, recipientState.screenState, ownerState.documents, ownerState.isAuthenticated, recipientState.viewer.isOpen) {
        if (recipientState.viewer.isOpen) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                when (activeTab) {
                    AppRoleTab.RECIPIENT -> {
                        val bindings = (recipientState.screenState as? RecipientScreenState.BoundVault)
                            ?.grants?.bindings.orEmpty()
                        chatViewModel.refreshRecipientChats(bindings)
                    }
                    AppRoleTab.OWNER, AppRoleTab.CHAT -> {
                        if (lastRoleTab == AppRoleTab.OWNER && ownerState.isAuthenticated) {
                            val targets = ownerState.documents.flatMap { doc ->
                                doc.grants.filter { !it.isRevoked && doc.isEnabled }.map { grant ->
                                    OwnerChatTarget(grant.grantId, grant.recipientLabel, doc.title)
                                }
                            }
                            chatViewModel.refreshOwnerChats(ownerState.serverUrl, targets)
                        } else if (lastRoleTab == AppRoleTab.RECIPIENT) {
                            val bindings = (recipientState.screenState as? RecipientScreenState.BoundVault)
                                ?.grants?.bindings.orEmpty()
                            chatViewModel.refreshRecipientChats(bindings)
                        }
                    }
                }
                delay(45_000)
            }
        }
    }

    captureWarningMessage?.let { warning ->
        AlertDialog(
            onDismissRequest = onDismissCaptureWarning,
            title = { Text("Screen capture detected") },
            text = { Text(warning) },
            confirmButton = {
                TextButton(onClick = onDismissCaptureWarning) { Text("Understood") }
            },
        )
    }

    if (isOwnerProfileExpanded && activeTab == AppRoleTab.OWNER) {
        OwnerProfileDialog(
            isAuthenticated = ownerState.isAuthenticated,
            onDismiss = { isOwnerProfileExpanded = false },
        )
    }

    // Keep the preparation flow full-screen and do not expose the reader until
    // the server reports every page READY.
    recipientState.pdfPreparation?.let { preparation ->
        PdfPreparationScreen(
            state = preparation,
            onCancel = recipientViewModel::cancelPdfPreparation,
            onRetry = recipientViewModel::retryPdfPreparation,
        )
        return
    }

    // Protected viewer and all other app surfaces are covered by app-wide FLAG_SECURE.
    if (recipientState.viewer.isOpen) {
        val bound = recipientState.viewer.documentBinding
        ProtectedPageViewerScreen(
            documentTitle = bound?.documentTitle ?: "Protected Document",
            activationRef = bound?.activationRef ?: "",
            viewer = recipientState.viewer,
            onNavigatePage = recipientViewModel::navigateToPage,
            onRetryPage = recipientViewModel::retryCurrentPage,
            onClose = recipientViewModel::closeProtectedViewer,
            onRequestPage = recipientViewModel::requestViewerPage,
            onPageVisible = recipientViewModel::setCurrentVisiblePage,
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        val isFullScreenActivation = activeTab == AppRoleTab.RECIPIENT &&
            (recipientState.screenState !is RecipientScreenState.BoundVault || recipientState.vaultRevealBinding != null)

        // Separate art direction for each appearance: pearl daylight in Light,
        // deep midnight atmosphere in Dark. Content remains on the same route.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = if (darkTheme) {
                            listOf(
                                Color(0xFF080D18),
                                Color(0xFF111D31),
                                Color(0xFF090E19),
                            )
                        } else {
                            listOf(
                                Color(0xFFF4F6FC),
                                Color(0xFFE8EEF9),
                                Color(0xFFF9FAFE),
                            )
                        },
                    ),
                ),
        )

        Scaffold(
            modifier = Modifier.imePadding(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isFullScreenActivation) {
                    Surface(
                    color = appBarGlassColor,
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.primary.copy(alpha = if (darkTheme) 0.28f else 0.18f),
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f),
                            ),
                        ),
                    ),
                    shadowElevation = if (darkTheme) 8.dp else 4.dp,
                    modifier = Modifier.statusBarsPadding(),
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 16.dp),
                        ) {
                            FolioVaultWordmark(
                                contextLabel = when (activeTab) {
                                    AppRoleTab.RECIPIENT -> when (recipientSection) {
                                        "overview" -> "HOME  •  PRIVATE VAULT"
                                        "library" -> "LIBRARY  •  DOCUMENTS"
                                        "activity" -> "ACTIVITY  •  NOTIFICATIONS"
                                        "profile" -> "PROFILE  •  DEVICE IDENTITY"
                                        else -> "PRIVATE  •  DOCUMENTS"
                                    }
                                    AppRoleTab.CHAT -> "PRIVATE  •  MESSAGES"
                                    AppRoleTab.OWNER -> when (ownerSection) {
                                        "overview" -> "VAULT  •  OVERVIEW"
                                        "library" -> "OWNER  •  DOCUMENTS"
                                        "activity" -> "ACCESS  •  ACTIVITY"
                                        "storage" -> "STORAGE  •  PRIVACY"
                                        "profile" -> "OWNER  •  PROFILE"
                                        else -> "OWNER  •  VAULT WORKSPACE"
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    isOwnerProfileExpanded = false
                                    if (lastRoleTab == AppRoleTab.OWNER) {
                                        lastRoleTab = AppRoleTab.RECIPIENT
                                        activeTab = AppRoleTab.RECIPIENT
                                        recipientSection = "overview"
                                    } else {
                                        lastRoleTab = AppRoleTab.OWNER
                                        activeTab = AppRoleTab.OWNER
                                        ownerSection = "overview"
                                    }
                                },
                                modifier = Modifier.testTag("workspace_role_switch"),
                            ) {
                                Text(if (lastRoleTab == AppRoleTab.OWNER) "Switch to Recipient" else "Switch to Owner")
                            }
                            if (activeTab == AppRoleTab.OWNER) {
                                OwnerProfileHeaderAction(
                                    onClick = { isOwnerProfileExpanded = true },
                                )
                            }
                            IconButton(
                                onClick = { isThemeMenuExpanded = true },
                                modifier = Modifier.testTag("theme_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Choose appearance",
                                )
                            }
                            DropdownMenu(
                                expanded = isThemeMenuExpanded,
                                onDismissRequest = { isThemeMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("System") },
                                    onClick = {
                                        onThemeModeChange("system")
                                        isThemeMenuExpanded = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Light") },
                                    onClick = {
                                        onThemeModeChange("light")
                                        isThemeMenuExpanded = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Dark") },
                                    onClick = {
                                        onThemeModeChange("dark")
                                        isThemeMenuExpanded = false
                                    },
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        OfflineConnectionBanner(isInternetAvailable = isInternetAvailable)
                    }
                }
                }
            },
            bottomBar = {
                if (!useNavigationRail && !isFullScreenActivation) {
                    Surface(
                        color = bottomBarGlassColor,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                        ),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        if (darkTheme) {
                                            listOf(
                                                Color(0xE61B2639),
                                                Color(0xCC0E1727),
                                                Color(0xE6192234),
                                            )
                                        } else {
                                            listOf(
                                                Color(0xF7FFFFFF),
                                                Color(0xDDE8EFFB),
                                                Color(0xF4FBFCFF),
                                            )
                                        },
                                    ),
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (lastRoleTab == AppRoleTab.OWNER) {
                                FolioBottomNavItem(
                                    label = "Overview",
                                    modifier = Modifier.weight(1f),
                                    selected = activeTab == AppRoleTab.OWNER && ownerSection == "overview",
                                    icon = Icons.Outlined.Home,
                                    testTag = "nav_owner_tab",
                                    onClick = {
                                        isOwnerProfileExpanded = false
                                        activeTab = AppRoleTab.OWNER
                                        ownerSection = "overview"
                                    },
                                )
                                FolioBottomNavItem(
                                    label = "Library",
                                    modifier = Modifier.weight(1f),
                                    selected = activeTab == AppRoleTab.OWNER && ownerSection == "library",
                                    icon = Icons.Outlined.FolderOpen,
                                    testTag = "nav_owner_library_tab",
                                    onClick = {
                                        isOwnerProfileExpanded = false
                                        activeTab = AppRoleTab.OWNER
                                        ownerSection = "library"
                                    },
                                )
                            } else {
                                FolioBottomNavItem(
                                    label = "Home",
                                    modifier = Modifier.weight(1f),
                                    selected = activeTab == AppRoleTab.RECIPIENT && recipientSection == "overview",
                                    icon = Icons.Outlined.Home,
                                    testTag = "nav_home_tab",
                                    onClick = {
                                        isOwnerProfileExpanded = false
                                        activeTab = AppRoleTab.RECIPIENT
                                        recipientSection = "overview"
                                    },
                                )
                                FolioBottomNavItem(
                                    label = "Library",
                                    modifier = Modifier.weight(1f),
                                    selected = activeTab == AppRoleTab.RECIPIENT && recipientSection == "library",
                                    icon = Icons.Outlined.FolderOpen,
                                    testTag = "nav_recipient_tab",
                                    onClick = {
                                        isOwnerProfileExpanded = false
                                        activeTab = AppRoleTab.RECIPIENT
                                        recipientSection = "library"
                                    },
                                )
                            }
                            FolioBottomNavItem(
                                label = "Chat",
                                modifier = Modifier.weight(1f),
                                selected = activeTab == AppRoleTab.CHAT,
                                icon = Icons.Outlined.ChatBubbleOutline,
                                testTag = "nav_chat_tab",
                                onClick = {
                                    isOwnerProfileExpanded = false
                                    activeTab = AppRoleTab.CHAT
                                },
                            )
                            FolioBottomNavItem(
                                label = "Profile",
                                modifier = Modifier.weight(1f),
                                selected = (activeTab == AppRoleTab.RECIPIENT && recipientSection == "profile") ||
                                    (activeTab == AppRoleTab.OWNER && ownerSection == "profile") || isOwnerProfileExpanded,
                                icon = Icons.Outlined.AccountCircle,
                                testTag = "nav_profile_tab",
                                onClick = {
                                    isOwnerProfileExpanded = false
                                    if (lastRoleTab == AppRoleTab.OWNER) {
                                        activeTab = AppRoleTab.OWNER
                                        ownerSection = "profile"
                                    } else {
                                        activeTab = AppRoleTab.RECIPIENT
                                        recipientSection = "profile"
                                    }
                                },
                            )
                        }
                    }
                }
            },

        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail && !isFullScreenActivation) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (darkTheme) 0.72f else 0.84f),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                        modifier = Modifier.width(232.dp).fillMaxSize(),
                        shadowElevation = if (darkTheme) 8.dp else 3.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "WORKSPACE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
                            )
                            if (lastRoleTab == AppRoleTab.OWNER) {
                                NavigationDrawerItem(
                                    selected = activeTab == AppRoleTab.OWNER && ownerSection == "overview",
                                    onClick = {
                                        isOwnerProfileExpanded = false
                                        activeTab = AppRoleTab.OWNER
                                        ownerSection = "overview"
                                    },
                                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                                    label = { Text("Overview") },
                                    modifier = Modifier.testTag("rail_owner_overview_tab"),
                                )
                                NavigationDrawerItem(
                                    selected = activeTab == AppRoleTab.OWNER && ownerSection == "library",
                                    onClick = {
                                        isOwnerProfileExpanded = false
                                        activeTab = AppRoleTab.OWNER
                                        ownerSection = "library"
                                    },
                                    icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                                    label = { Text("Library") },
                                    modifier = Modifier.testTag("rail_owner_library_tab"),
                                )
                            } else {
                                NavigationDrawerItem(
                                    selected = activeTab == AppRoleTab.RECIPIENT && recipientSection == "overview",
                                    onClick = {
                                        activeTab = AppRoleTab.RECIPIENT
                                        recipientSection = "overview"
                                    },
                                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                                    label = { Text("Home") },
                                    modifier = Modifier.testTag("rail_home_tab"),
                                )
                                NavigationDrawerItem(
                                    selected = activeTab == AppRoleTab.RECIPIENT && recipientSection == "library",
                                    onClick = {
                                        activeTab = AppRoleTab.RECIPIENT
                                        recipientSection = "library"
                                    },
                                    icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                                    label = { Text("Library") },
                                    modifier = Modifier.testTag("rail_recipient_tab"),
                                )
                            }
                            NavigationDrawerItem(
                                selected = activeTab == AppRoleTab.CHAT,
                                onClick = { activeTab = AppRoleTab.CHAT },
                                icon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null) },
                                label = { Text("Chat") },
                                modifier = Modifier.testTag("rail_chat_tab"),
                            )
                            NavigationDrawerItem(
                                selected = (activeTab == AppRoleTab.RECIPIENT && recipientSection == "profile") ||
                                    (activeTab == AppRoleTab.OWNER && ownerSection == "profile") || isOwnerProfileExpanded,
                                onClick = {
                                    isOwnerProfileExpanded = false
                                    if (lastRoleTab == AppRoleTab.OWNER) {
                                        activeTab = AppRoleTab.OWNER
                                        ownerSection = "profile"
                                    } else {
                                        lastRoleTab = AppRoleTab.RECIPIENT
                                        activeTab = AppRoleTab.RECIPIENT
                                        recipientSection = "profile"
                                    }
                                },
                                icon = { Icon(Icons.Outlined.AccountCircle, contentDescription = null) },
                                label = { Text("Profile") },
                                modifier = Modifier.testTag("rail_profile_tab"),
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                "PRIVATE DOCUMENT VAULT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Crossfade(
                        targetState = activeTab,
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = com.example.ui.screens.folioMotionDurationMillis(220),
                        ),
                        label = "app-tab-transition",
                    ) { tab ->
                    if (tab == AppRoleTab.RECIPIENT) {
                        if (recipientState.vaultRevealBinding != null) {
                            ActivationScreen(
                                uiState = recipientState,
                                onServerUrlChange = recipientViewModel::updateServerUrl,
                                onActivationCodeChange = recipientViewModel::updateActivationCode,
                                onActivateClick = recipientViewModel::activateDevice,
                                onVaultRevealDismiss = recipientViewModel::dismissVaultReveal,
                                    onThemeModeChange = onThemeModeChange,
                            )
                        } else when (recipientState.screenState) {
                            RecipientScreenState.Bootstrapping -> {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    CircularProgressIndicator()
                                }
                            }
                            RecipientScreenState.NeedsActivation -> {
                                ActivationScreen(
                                    uiState = recipientState,
                                    onServerUrlChange = recipientViewModel::updateServerUrl,
                                    onActivationCodeChange = recipientViewModel::updateActivationCode,
                                    onActivateClick = recipientViewModel::activateDevice,
                                    onVaultRevealDismiss = recipientViewModel::dismissVaultReveal,
                                    onThemeModeChange = onThemeModeChange,
                                )
                            }
                            else -> {
                                if (recipientState.isAddingDocument) {
                                    ActivationScreen(
                                        uiState = recipientState,
                                        onServerUrlChange = recipientViewModel::updateServerUrl,
                                        onActivationCodeChange = recipientViewModel::updateActivationCode,
                                        onActivateClick = recipientViewModel::activateDevice,
                                        onBackToVault = recipientViewModel::cancelAddingDocument,
                                        onVaultRevealDismiss = recipientViewModel::dismissVaultReveal,
                                    onThemeModeChange = onThemeModeChange,
                                    )
                                } else {
                                    DocumentVaultScreen(
                                        uiState = recipientState,
                                        onOpenDocument = recipientViewModel::openProtectedDocument,
                                        initialFolderId = recipientState.pendingVaultFolderId,
                                        onInitialFolderOpened = recipientViewModel::consumePendingVaultFolderEntry,
                                        externalSection = recipientSection,
                                        onWorkspaceSectionChange = { recipientSection = it },
                                        onRenewToken = recipientViewModel::renewTokenManually,
                                        onUnlinkDevice = recipientViewModel::unlinkDevice,
                                        onAddDocument = recipientViewModel::addAnotherDocument,
                                        onRequestFolderRenewal = recipientViewModel::requestFolderRenewal,
                                                    onRefreshChats = { binding -> chatViewModel.refreshRecipientChats(listOf(binding)) },
                                        onDecideChatRequest = { binding, requestId, accept ->
                                            chatViewModel.decideRecipientRequest(binding, requestId, accept)
                                        },
                                        onSendChatMessage = { binding, conversationId, message ->
                                            chatViewModel.sendRecipientMessage(binding, conversationId, message)
                                        },
                                        onReviewChatMessage = { binding, messageId, approve ->
                                            chatViewModel.reviewRecipientMessage(binding, messageId, approve)
                                        },
                                        onMarkNotificationRead = recipientViewModel::markRecipientNotificationRead,
                                        onOpenNotification = { notification ->
                                            val binding = (recipientState.screenState as? RecipientScreenState.BoundVault)
                                                ?.grants?.bindings
                                                ?.firstOrNull { it.deviceId == notification.deviceId }
                                            when {
                                                notification.notificationType == "RENEWAL_APPROVED" && binding != null ->
                                                    recipientViewModel.openProtectedDocument(binding)
                                                notification.notificationType.startsWith("CHAT") -> {
                                                    pendingChatLaunch = ChatThreadLaunch(
                                                        isOwner = false,
                                                        grantId = notification.recipientId,
                                                        deviceId = notification.deviceId,
                                                        conversationId = notification.relatedId,
                                                    )
                                                    lastRoleTab = AppRoleTab.RECIPIENT
                                                    activeTab = AppRoleTab.CHAT
                                                }
                                                notification.notificationType in setOf(
                                                    "RENEWAL_REJECTED",
                                                    "ACCESS_EXPIRED",
                                                    "ACCESS_EXPIRED_DAILY",
                                                    "ACCESS_EXPIRING_10M",
                                                    "ACCESS_EXPIRING_5M",
                                                ) -> {
                                                    lastRoleTab = AppRoleTab.RECIPIENT
                                                    activeTab = AppRoleTab.RECIPIENT
                                                }
                                                binding != null -> recipientViewModel.openProtectedDocument(binding)
                                            }
                                        },
                                        onBlockRecipientChat = chatViewModel::blockRecipientChat,
                                        onReportRecipientChat = { binding, conversationId, reason ->
                                            chatViewModel.reportRecipientChat(binding, conversationId, reason)
                                        },
                                    )
                                }
                            }
                        }
                    } else if (tab == AppRoleTab.OWNER) {
                        OwnerConsoleScreen(
                            uiState = ownerState,
                            externalRenewalRequestId = notificationLaunch?.takeIf { it.notificationType == "RENEWAL_REQUEST" }?.relatedId,
                            externalSection = ownerSection,
                            onWorkspaceSectionChange = { ownerSection = it },
                            onServerUrlChange = ownerViewModel::updateServerUrl,
                            onPassphraseChange = ownerViewModel::updatePassphrase,
                            onSignIn = ownerViewModel::signIn,
                            onRefresh = ownerViewModel::refreshDocuments,
                            onRefreshStorage = ownerViewModel::refreshStorageInventory,
                            onDeleteOrphanStorageObject = ownerViewModel::deleteOrphanStorageObject,
                            onRefreshHistory = ownerViewModel::refreshAccessHistory,
                            onClearHistory = ownerViewModel::clearAccessHistory,
                            onUploadPdf = ownerViewModel::uploadPdf,
                            onGenerateCode = ownerViewModel::generateActivationCode,
                            onCreateRecipientGrant = ownerViewModel::createRecipientGrant,
                            onReissueGrantCode = ownerViewModel::reissueGrantCode,
                            onRevokeRecipientGrant = ownerViewModel::revokeRecipientGrant,
                            onDismissGeneratedCode = ownerViewModel::dismissGeneratedCode,
                            onToggleDocumentAccess = ownerViewModel::toggleDocumentEnabled,
                            onDeleteDocument = ownerViewModel::deleteDocument,
                            onRevokeDevice = ownerViewModel::revokeDevice,
                            onResetCaptureRestriction = ownerViewModel::resetCaptureRestriction,
                            onRotateCredential = ownerViewModel::rotateCredential,
                            onRevokeAllSessions = ownerViewModel::revokeAllSessions,
                            onSignOut = ownerViewModel::signOut,
                            onRefreshFolders = ownerViewModel::refreshFolders,
                            onCreateFolder = ownerViewModel::createFolder,
                            onRenameFolder = ownerViewModel::renameFolder,
                            onDeleteFolder = ownerViewModel::deleteFolder,
                            onMoveDocumentToFolder = ownerViewModel::moveDocumentToFolder,
                            onRemoveDocumentFromFolder = ownerViewModel::removeDocumentFromFolder,
                            onAssignFolderToRecipient = ownerViewModel::assignFolderToRecipient,
                            onDismissFolderAssignment = ownerViewModel::dismissFolderAssignment,
                            onRefreshRenewalRequests = ownerViewModel::refreshOwnerRenewalRequests,
                            onDecideRenewalRequest = ownerViewModel::decideRenewalRequest,
                            onRefreshNotifications = ownerViewModel::refreshOwnerNotifications,
                            onMarkNotificationRead = ownerViewModel::markOwnerNotificationRead,
                            onOpenNotification = { notification ->
                                if (notification.notificationType.startsWith("CHAT")) {
                                    pendingChatLaunch = ChatThreadLaunch(
                                        isOwner = true,
                                        grantId = notification.recipientId,
                                        conversationId = notification.relatedId,
                                    )
                                    lastRoleTab = AppRoleTab.OWNER
                                    activeTab = AppRoleTab.CHAT
                                }
                            },
                        )
                    } else {
                        val recipientBindings = (recipientState.screenState as? RecipientScreenState.BoundVault)
                            ?.grants?.bindings.orEmpty()
                        val ownerTargets = ownerState.documents.flatMap { doc ->
                            doc.grants.filter { !it.isRevoked && doc.isEnabled }.map { grant ->
                                OwnerChatTarget(grant.grantId, grant.recipientLabel, doc.title)
                            }
                        }
                        ChatInboxScreen(
                            isOwner = lastRoleTab == AppRoleTab.OWNER,
                            isOwnerAuthenticated = ownerState.isAuthenticated,
                            recipientBindings = recipientBindings,
                            ownerTargets = ownerTargets,
                            chatUiState = chatState,
                            initialThreadLaunch = pendingChatLaunch,
                            onConsumeInitialThreadLaunch = { pendingChatLaunch = null },
                            onRefreshRecipientChat = { binding, markRead -> chatViewModel.refreshRecipientChats(listOf(binding), markRead) },
                            onStartRecipientRequest = { binding, message ->
                                chatViewModel.startRecipientChat(binding, message)
                            },
                            onDecideOwnerRequest = { grantId, requestId, accept ->
                                chatViewModel.decideOwnerRequest(ownerState.serverUrl, grantId, requestId, accept)
                            },
                            onSendRecipientMessage = { binding, conversationId, message ->
                                chatViewModel.sendRecipientMessage(binding, conversationId, message)
                            },
                            onReviewRecipientMessage = { binding, messageId, approve ->
                                chatViewModel.reviewRecipientMessage(binding, messageId, approve)
                            },
                            onRefreshOwnerChat = { grantId, markRead ->
                                chatViewModel.refreshOwnerChats(ownerState.serverUrl, listOf(OwnerChatTarget(grantId, "", "")), markRead)
                            },
                            onStartOwnerChat = { grantId, message ->
                                chatViewModel.startOwnerChat(ownerState.serverUrl, grantId, message)
                            },
                            onSendOwnerMessage = { grantId, conversationId, message ->
                                chatViewModel.sendOwnerMessage(ownerState.serverUrl, grantId, conversationId, message)
                            },
                            onReviewOwnerMessage = { grantId, messageId, approve ->
                                chatViewModel.reviewOwnerMessage(ownerState.serverUrl, grantId, messageId, approve)
                            },
                            onResetOwnerLanguageBan = { grantId ->
                                chatViewModel.resetOwnerLanguageBan(ownerState.serverUrl, grantId)
                            },
                            onBlockRecipientChat = chatViewModel::blockRecipientChat,
                            onReportRecipientChat = { binding, conversationId, reason ->
                                chatViewModel.reportRecipientChat(binding, conversationId, reason)
                            },
                            onSetOwnerChatBlocked = { grantId, conversationId, blocked ->
                                chatViewModel.setOwnerChatBlocked(ownerState.serverUrl, grantId, conversationId, blocked)
                            },
                        )
                    }
                    }
                }
            }
        }
    }


}

@Composable
private fun FolioBottomNavItem(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean,
    icon: ImageVector,
    emphasized: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
) {
    val itemShape = RoundedCornerShape(20.dp)
    val lensWidth = if (emphasized) 48.dp else 42.dp
    val lensHeight = if (emphasized) 40.dp else 32.dp
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shineAlpha by animateFloatAsState(
        targetValue = when {
            pressed -> 0.38f
            selected -> 0.12f
            else -> 0f
        },
        animationSpec = tween(durationMillis = com.example.ui.screens.folioMotionDurationMillis(if (pressed) 90 else 260)),
        label = "bottom-navigation-liquid-shine",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f) else Color.Transparent,
        animationSpec = tween(durationMillis = com.example.ui.screens.folioMotionDurationMillis(180)),
        label = "bottom-navigation-container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = com.example.ui.screens.folioMotionDurationMillis(180)),
        label = "bottom-navigation-content",
    )
    val selectedScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.97f,
        animationSpec = tween(durationMillis = com.example.ui.screens.folioMotionDurationMillis(220)),
        label = "bottom-navigation-scale",
    )
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = selectedScale
                scaleY = selectedScale
            }
            .clip(itemShape)
            .background(
                brush = if (selected) {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                            containerColor,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.24f),
                        ),
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                },
            )
            .drawBehind {
                if (shineAlpha > 0f) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = shineAlpha),
                                Color.Transparent,
                            ),
                            start = Offset(size.width * 0.14f, 0f),
                            end = Offset(size.width * 0.86f, size.height),
                        ),
                    )
                }
            }
            .then(
                if (selected) Modifier.border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.46f),
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
                        ),
                    ),
                    shape = itemShape,
                ) else Modifier,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                role = Role.Tab,
            )
            .semantics {
                this.selected = selected
            }
            .testTag(testTag)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = lensWidth, height = lensHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (selected) {
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                        )
                    } else {
                        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    },
                )
                .then(
                    if (selected) Modifier.border(
                        0.8.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.48f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.34f),
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f),
                            ),
                        ),
                        RoundedCornerShape(12.dp),
                    ) else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(if (emphasized) 26.dp else 22.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun OwnerProfileDialog(
    isAuthenticated: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            FolioOwnerAvatar(size = 44.dp)
        },
        title = { Text("Shadman Sakib Sujat") },
        text = {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                Text(
                    "FOUNDER & SOLE OWNER",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                SecurityStatusPill(
                    label = "Verified Owner identity",
                    tone = com.example.ui.screens.PillTone.EMERALD,
                    icon = Icons.Outlined.Verified,
                )
                Text(
                    "The Owner identity and server permissions remain fixed; the profile photo is a local visual preference.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "OWNER PROFILE",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (isAuthenticated) "Owner session: Authenticated" else "Owner session: Signed out",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Owner access uses an encrypted, time-limited session. Recipient document access is separately bound to a registered cryptographic device key.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}


@Composable
fun OwnerProfileHeaderAction(
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .semantics { contentDescription = "Open Owner profile for Shadman Sakib Sujat" }
            .testTag("owner_profile_action"),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
            FolioOwnerAvatar(size = 32.dp)
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).size(16.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
