package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.example.data.VaultRepository
import com.example.ui.viewmodel.FolderUploadFile
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.SecureBindingStore
import com.example.ui.screens.ActivationScreen
import com.example.ui.screens.ChatInboxScreen
import com.example.ui.screens.FolioVaultWordmark
import com.example.ui.screens.DocumentVaultScreen
import com.example.ui.screens.OwnerConsoleScreen
import com.example.ui.screens.ProtectedPageViewerScreen
import com.example.ui.theme.FolioVaultTheme
import com.example.ui.theme.HairlineBorder
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.OwnerChatTarget
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientViewModel

enum class AppRoleTab { RECIPIENT, CHAT, OWNER }

class MainActivity : ComponentActivity() {

    private var onFocusLostCallback: (() -> Unit)? = null
    private var onFocusGainedCallback: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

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
                val recipientViewModel: RecipientViewModel = viewModel { RecipientViewModel(repository) }
                val ownerViewModel: OwnerViewModel = viewModel { OwnerViewModel(repository) }
                val chatViewModel: ChatViewModel = viewModel { ChatViewModel(repository) }

                val recipientState by recipientViewModel.uiState.collectAsStateWithLifecycle()
                val ownerState by ownerViewModel.uiState.collectAsStateWithLifecycle()
                val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()

                // Apply FLAG_SECURE synchronously after composition, before the next frame is drawn.
                // A coroutine-backed LaunchedEffect could leave a frame-sized window before the flag is set.
                SideEffect {
                    if (recipientState.shouldEnforceFlagSecure) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                // Veil and release RAM bitmaps immediately on backgrounding or focus loss
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    onFocusLostCallback = { recipientViewModel.onViewerPausedOrBackgrounded() }
                    onFocusGainedCallback = { recipientViewModel.onViewerResumed() }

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
                )
            }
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
) {
    var activeTab by rememberSaveable { mutableStateOf(AppRoleTab.RECIPIENT) }
    var lastRoleTab by rememberSaveable { mutableStateOf(AppRoleTab.RECIPIENT) }
    var isThemeMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Clear in-memory Owner conversations/reports as soon as the Owner session ends
    // or is revoked, so a later Recipient/guest user cannot inherit private data.
    LaunchedEffect(ownerState.isAuthenticated) {
        if (!ownerState.isAuthenticated) {
            chatViewModel.clearOwnerPrivateState()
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
                        recipientViewModel.refreshRecipientNotifications(bindings)
                    }
                    AppRoleTab.OWNER, AppRoleTab.CHAT -> {
                        if (lastRoleTab == AppRoleTab.OWNER && ownerState.isAuthenticated) {
                            ownerViewModel.refreshRenewalRequests()
                            ownerViewModel.refreshOwnerNotifications()
                            val targets = ownerState.documents.flatMap { doc ->
                                doc.grants.filter { !it.isRevoked && doc.isEnabled }.map { grant ->
                                    OwnerChatTarget(grant.grantId, grant.recipientLabel, doc.title)
                                }
                            }
                            chatViewModel.refreshOwnerChats(
                                ownerState.serverUrl,
                                targets,
                                markSeen = activeTab == AppRoleTab.CHAT,
                            )
                        } else if (lastRoleTab == AppRoleTab.RECIPIENT) {
                            val bindings = (recipientState.screenState as? RecipientScreenState.BoundVault)
                                ?.grants?.bindings.orEmpty()
                            chatViewModel.refreshRecipientChats(
                                bindings,
                                markSeen = activeTab == AppRoleTab.CHAT,
                            )
                        }
                    }
                }
                delay(45_000)
            }
        }
    }

    // Full-screen protected viewer takes over and applies FLAG_SECURE prior to displaying content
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

        Scaffold(
            modifier = Modifier.imePadding(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.statusBarsPadding(),
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            FolioVaultWordmark(
                                contextLabel = when (activeTab) {
                                    AppRoleTab.RECIPIENT -> "RECIPIENT  •  PRIVATE LIBRARY"
                                    AppRoleTab.CHAT -> "PRIVATE  •  MESSAGES"
                                    AppRoleTab.OWNER -> "OWNER  •  VAULT WORKSPACE"
                                },
                            )
                            Spacer(Modifier.weight(1f))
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
                    }
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationBarItem(
                            selected = activeTab == AppRoleTab.RECIPIENT,
                            onClick = { lastRoleTab = AppRoleTab.RECIPIENT; activeTab = AppRoleTab.RECIPIENT },
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == AppRoleTab.RECIPIENT) {
                                        Icons.AutoMirrored.Filled.MenuBook
                                    } else {
                                        Icons.AutoMirrored.Outlined.MenuBook
                                    },
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.mode_recipient)) },
                            modifier = Modifier.testTag("nav_recipient_tab"),
                        )
                        NavigationBarItem(
                            selected = activeTab == AppRoleTab.CHAT,
                            onClick = { activeTab = AppRoleTab.CHAT },
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                )
                            },
                            label = { Text("Chats") },
                            modifier = Modifier.testTag("nav_chat_tab"),
                        )
                        NavigationBarItem(
                            selected = activeTab == AppRoleTab.OWNER,
                            onClick = { lastRoleTab = AppRoleTab.OWNER; activeTab = AppRoleTab.OWNER },
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == AppRoleTab.OWNER) {
                                        Icons.Filled.AdminPanelSettings
                                    } else {
                                        Icons.Outlined.AdminPanelSettings
                                    },
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.mode_owner)) },
                            modifier = Modifier.testTag("nav_owner_tab"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationRailItem(
                            selected = activeTab == AppRoleTab.RECIPIENT,
                            onClick = { lastRoleTab = AppRoleTab.RECIPIENT; activeTab = AppRoleTab.RECIPIENT },
                            icon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null) },
                            label = { Text(stringResource(R.string.mode_recipient)) },
                            modifier = Modifier.testTag("rail_recipient_tab"),
                        )
                        NavigationRailItem(
                            selected = activeTab == AppRoleTab.CHAT,
                            onClick = { activeTab = AppRoleTab.CHAT },
                            icon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null) },
                            label = { Text("Chats") },
                            modifier = Modifier.testTag("rail_chat_tab"),
                        )
                        NavigationRailItem(
                            selected = activeTab == AppRoleTab.OWNER,
                            onClick = { lastRoleTab = AppRoleTab.OWNER; activeTab = AppRoleTab.OWNER },
                            icon = { Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null) },
                            label = { Text(stringResource(R.string.mode_owner)) },
                            modifier = Modifier.testTag("rail_owner_tab"),
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (activeTab == AppRoleTab.RECIPIENT) {
                        when (recipientState.screenState) {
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
                                    )
                                } else {
                                    DocumentVaultScreen(
                                        uiState = recipientState,
                                        onOpenDocument = recipientViewModel::openProtectedDocument,
                                        onRenewToken = recipientViewModel::renewTokenManually,
                                        onUnlinkDevice = recipientViewModel::unlinkDevice,
                                        onAddDocument = recipientViewModel::addAnotherDocument,
                                        recipientNotificationsByDevice = recipientState.recipientNotificationsByDevice,
                                        onMarkRecipientNotificationRead = recipientViewModel::markRecipientNotificationRead,
                                        onOpenRecipientNotification = { binding, notificationId, type, _ ->
                                            recipientViewModel.markRecipientNotificationRead(binding, notificationId)
                                            when {
                                                type.startsWith("CHAT_") -> {
                                                    lastRoleTab = AppRoleTab.RECIPIENT
                                                    activeTab = AppRoleTab.CHAT
                                                    val bindings = (recipientState.screenState as? RecipientScreenState.BoundVault)
                                                        ?.grants?.bindings.orEmpty()
                                                    chatViewModel.refreshRecipientChats(bindings)
                                                }
                                                type == "RENEWAL_APPROVED" -> {
                                                    recipientViewModel.renewTokenManually(binding)
                                                }
                                                type == "RENEWAL_REJECTED" -> {
                                                    recipientViewModel.refreshRecipientNotifications(
                                                        listOf(binding),
                                                    )
                                                }
                                            }
                                        },
                                        chatUiState = chatState,
                                        onRefreshChats = { binding -> chatViewModel.refreshRecipientChats(listOf(binding)) },
                                        onStartChatRequest = { binding, message ->
                                            chatViewModel.startRecipientChatRequest(binding, message)
                                        },
                                        onSendChatMessage = { binding, conversationId, message ->
                                            chatViewModel.sendRecipientMessage(binding, conversationId, message)
                                        },
                                        onReviewChatMessage = { binding, messageId, approve ->
                                            chatViewModel.reviewRecipientMessage(binding, messageId, approve)
                                        },
                                    )
                                }
                            }
                        }
                    } else if (activeTab == AppRoleTab.OWNER) {
                        OwnerConsoleScreen(
                            uiState = ownerState,
                            chatUiState = chatState,
                            onRefreshChat = { grantId ->
                                chatViewModel.refreshOwnerChats(
                                    ownerState.serverUrl,
                                    listOf(OwnerChatTarget(grantId, "", "")),
                                    markSeen = true,
                                )
                            },
                            onDecideChatRequest = { grantId, requestId, accept ->
                                chatViewModel.decideOwnerChatRequest(ownerState.serverUrl, grantId, requestId, accept)
                            },
                            onSendChatMessage = { grantId, conversationId, message ->
                                chatViewModel.sendOwnerMessage(ownerState.serverUrl, grantId, conversationId, message)
                            },
                            onReviewChatMessage = { grantId, messageId, approve ->
                                chatViewModel.reviewOwnerMessage(ownerState.serverUrl, grantId, messageId, approve)
                            },
                            onResetChatLanguageBan = { grantId ->
                                chatViewModel.resetOwnerLanguageBan(ownerState.serverUrl, grantId)
                            },
                            onServerUrlChange = ownerViewModel::updateServerUrl,
                            onPassphraseChange = ownerViewModel::updatePassphrase,
                            onSignIn = ownerViewModel::signIn,
                            onRefresh = ownerViewModel::refreshDocuments,
                            onRefreshStorage = ownerViewModel::refreshStorageInventory,
                            onDeleteOrphanStorageObject = ownerViewModel::deleteOrphanStorageObject,
                            onRefreshHistory = ownerViewModel::refreshAccessHistory,
                            onClearHistory = ownerViewModel::clearAccessHistory,
                            onUploadPdf = ownerViewModel::uploadPdf,
                            onUploadFolder = ownerViewModel::uploadFolder,
                            onAssignFolder = ownerViewModel::assignFolder,
                            onRevokeFolderAccess = ownerViewModel::revokeFolderAccess,
                            onDecideRenewal = ownerViewModel::decideRenewal,
                            onMarkNotificationRead = ownerViewModel::markOwnerNotificationRead,
                            onOpenNotification = { notificationId, type, _ ->
                                ownerViewModel.markOwnerNotificationRead(notificationId)
                                if (type.startsWith("CHAT_")) {
                                    lastRoleTab = AppRoleTab.OWNER
                                    activeTab = AppRoleTab.CHAT
                                    val targets = ownerState.documents.flatMap { doc ->
                                        doc.grants.filter { !it.isRevoked && doc.isEnabled }.map { grant ->
                                            OwnerChatTarget(grant.grantId, grant.recipientLabel, doc.title)
                                        }
                                    }
                                    chatViewModel.refreshOwnerChats(ownerState.serverUrl, targets)
                                } else {
                                    ownerViewModel.refreshRenewalRequests()
                                }
                            },
                            onGenerateCode = ownerViewModel::generateActivationCode,
                            onCreateRecipientGrant = ownerViewModel::createRecipientGrant,
                            onReissueGrantCode = ownerViewModel::reissueGrantCode,
                            onRevokeRecipientGrant = ownerViewModel::revokeRecipientGrant,
                            onDismissGeneratedCode = ownerViewModel::dismissGeneratedCode,
                            onToggleDocumentAccess = ownerViewModel::toggleDocumentEnabled,
                            onDeleteDocument = ownerViewModel::deleteDocument,
                            onRevokeDevice = ownerViewModel::revokeDevice,
                            onRotateCredential = ownerViewModel::rotateCredential,
                            onRevokeAllSessions = ownerViewModel::revokeAllSessions,
                            onSignOut = ownerViewModel::signOut,
                            onRetryFailedFolderUploads = ownerViewModel::retryFailedFolderUploads,
                            onRenameFolder = ownerViewModel::renameFolder,
                            onDeleteFolder = ownerViewModel::deleteFolder,
                            onAddDocumentToFolder = ownerViewModel::addDocumentToFolder,
                            onRemoveDocumentFromFolder = ownerViewModel::removeDocumentFromFolder,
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
                            onRefreshRecipientChat = { binding -> chatViewModel.refreshRecipientChats(listOf(binding), markSeen = true) },
                            onStartRecipientChatRequest = { binding, message ->
                                chatViewModel.startRecipientChatRequest(binding, message)
                            },
                            onSendRecipientMessage = { binding, conversationId, message ->
                                chatViewModel.sendRecipientMessage(binding, conversationId, message)
                            },
                            onReviewRecipientMessage = { binding, messageId, approve ->
                                chatViewModel.reviewRecipientMessage(binding, messageId, approve)
                            },
                            onRefreshOwnerChat = { grantId ->
                                chatViewModel.refreshOwnerChats(
                                    ownerState.serverUrl,
                                    listOf(OwnerChatTarget(grantId, "", "")),
                                    markSeen = true,
                                )
                            },
                            onDecideOwnerChatRequest = { grantId, requestId, accept ->
                                chatViewModel.decideOwnerChatRequest(ownerState.serverUrl, grantId, requestId, accept)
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
                            ownerReports = chatState.ownerReports,
                            ownerReportError = chatState.reportError,
                            onRefreshOwnerReports = { chatViewModel.refreshOwnerChatReports(ownerState.serverUrl) },
                            onDecideOwnerReport = { reportId, blockChat ->
                                chatViewModel.decideOwnerChatReport(ownerState.serverUrl, reportId, blockChat)
                            },
                            onReportRecipientChat = { binding, conversationId, reason, details ->
                                chatViewModel.submitRecipientChatReport(binding, conversationId, reason, details)
                            },
                        )
                    }
                }
            }
        }
    }
}
