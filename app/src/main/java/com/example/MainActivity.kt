package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.VaultRepository
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.SecureBindingStore
import com.example.ui.designsystem.FolioVaultLightGlassTheme
import com.example.ui.designsystem.FolioVaultThemeMode
import com.example.ui.settings.FolioVaultThemePreferenceStore
import com.example.ui.screens.redesign.FolioVaultRedesignedShell
import com.example.ui.screens.redesign.ProtectedContinuousReaderScreen
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientViewModel
import kotlinx.coroutines.launch

enum class AppRoleTab { RECIPIENT, OWNER }

class MainActivity : ComponentActivity() {

    private var onFocusLostCallback: (() -> Unit)? = null
    private var onFocusGainedCallback: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = VaultRepository(
            bindingStore = SecureBindingStore(applicationContext),
            keyManager = AndroidKeystoreDeviceKeyManager(),
            tokenVault = InMemoryTokenVault(),
        )

        setContent {
            val themePreferenceStore = remember(applicationContext) {
                FolioVaultThemePreferenceStore(applicationContext)
            }
            val themeScope = rememberCoroutineScope()
            val themeMode by themePreferenceStore.themeMode.collectAsStateWithLifecycle(
                initialValue = FolioVaultThemeMode.SYSTEM,
            )
            val resolvedDarkTheme = when (themeMode) {
                FolioVaultThemeMode.SYSTEM -> isSystemInDarkTheme()
                FolioVaultThemeMode.LIGHT -> false
                FolioVaultThemeMode.DARK -> true
            }

            FolioVaultLightGlassTheme(darkTheme = resolvedDarkTheme) {
                val recipientViewModel: RecipientViewModel = viewModel { RecipientViewModel(repository) }
                val ownerViewModel: OwnerViewModel = viewModel { OwnerViewModel(repository) }

                val recipientState by recipientViewModel.uiState.collectAsStateWithLifecycle()
                val ownerState by ownerViewModel.uiState.collectAsStateWithLifecycle()

                // Protect the reader and one-time activation credentials from screenshots (never user-toggleable).
                val shouldSecureWindow =
                    recipientState.shouldEnforceFlagSecure ||
                        ownerState.latestGeneratedCode != null ||
                        ownerState.passphraseInput.isNotEmpty() ||
                        ownerState.hasSensitiveCredentialInput
                SideEffect {
                    if (shouldSecureWindow) {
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
                    recipientViewModel = recipientViewModel,
                    ownerViewModel = ownerViewModel,
                    onSensitiveCredentialInputChange = ownerViewModel::setSensitiveCredentialInputPresent,
                    themeMode = themeMode,
                    onThemeModeChange = { selectedMode ->
                        themeScope.launch { themePreferenceStore.setThemeMode(selectedMode) }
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
    recipientViewModel: RecipientViewModel,
    ownerViewModel: OwnerViewModel,
    onSensitiveCredentialInputChange: (Boolean) -> Unit,
    themeMode: FolioVaultThemeMode,
    onThemeModeChange: (FolioVaultThemeMode) -> Unit,
) {
    FolioVaultRedesignedShell(
        recipientState = recipientState,
        ownerState = ownerState,
        onSensitiveCredentialInputChange = onSensitiveCredentialInputChange,
        themeMode = themeMode,
        onThemeModeChange = onThemeModeChange,
        onServerUrlChange = recipientViewModel::updateServerUrl,
        onActivationCodeChange = recipientViewModel::updateActivationCode,
        onActivate = recipientViewModel::activateDevice,
        onRecipientRetryInitialize = recipientViewModel::initialize,
        // Always clear an unfinished one-time activation code when leaving Recipient mode.
        // cancelAddingDocument is safe for both the initial activation state and an additional grant flow.
        onCancelActivation = recipientViewModel::cancelAddingDocument,
        onAddDocument = recipientViewModel::addAnotherDocument,
        onRenewToken = recipientViewModel::renewTokenManually,
        onOpenDocument = recipientViewModel::openProtectedDocument,
        onUnlinkDevice = recipientViewModel::unlinkDevice,
        onOwnerServerUrlChange = ownerViewModel::updateServerUrl,
        onOwnerPassphraseChange = ownerViewModel::updatePassphrase,
        onOwnerSignIn = ownerViewModel::signIn,
        onOwnerRefresh = ownerViewModel::refreshDocuments,
        onOwnerHealthRefresh = ownerViewModel::checkServiceHealth,
        onOwnerUpload = ownerViewModel::uploadPdf,
        onGenerateCode = ownerViewModel::generateActivationCode,
        onDismissGeneratedCode = ownerViewModel::dismissGeneratedCode,
        onToggleDocumentAccess = ownerViewModel::toggleDocumentEnabled,
        onRevokeDevice = ownerViewModel::revokeDevice,
        onRotateCredential = ownerViewModel::rotateCredential,
        onRevokeAllSessions = ownerViewModel::revokeAllSessions,
        onOwnerSignOut = ownerViewModel::signOut,
        onOwnerChatRefresh = ownerViewModel::refreshChatInbox,
        onOwnerChatOpen = ownerViewModel::openChatConversation,
        onOwnerChatCreateRequest = ownerViewModel::createChatRequest,
        onOwnerChatDecision = ownerViewModel::decideChatRequest,
        onOwnerChatSend = ownerViewModel::sendChatMessage,
        onOwnerChatResetPolicy = ownerViewModel::resetDeviceChatPolicy,
        onRecipientChatLoad = recipientViewModel::loadChatTimeline,
        onRecipientChatStart = recipientViewModel::startChatRequest,
        onRecipientChatDecision = recipientViewModel::decideChatRequest,
        onRecipientChatSend = recipientViewModel::sendChatMessage,
        onRecipientChatClear = recipientViewModel::clearChatState,
        protectedViewer = {
            val binding = recipientState.viewer.documentBinding
            ProtectedContinuousReaderScreen(
                documentTitle = binding?.documentTitle ?: "Protected document",
                viewer = recipientState.viewer,
                onClose = recipientViewModel::closeProtectedViewer,
                onRequestPage = recipientViewModel::requestViewerPage,
                onPageVisible = recipientViewModel::markViewerPageVisible,
                onRetryPage = recipientViewModel::retryViewerPage,
            )
        },
    )
}
