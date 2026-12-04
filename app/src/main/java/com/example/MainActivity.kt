package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.VaultRepository
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.SecureBindingStore
import com.example.ui.screens.ActivationScreen
import com.example.ui.screens.DocumentVaultScreen
import com.example.ui.screens.OwnerConsoleScreen
import com.example.ui.screens.redesign.FolioVaultRedesignedShell
import com.example.ui.screens.redesign.ProtectedContinuousReaderScreen
import com.example.ui.designsystem.FolioVaultLightGlassTheme
import com.example.ui.theme.HairlineBorder
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientViewModel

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
            FolioVaultLightGlassTheme {
                val recipientViewModel: RecipientViewModel = viewModel { RecipientViewModel(repository) }
                val ownerViewModel: OwnerViewModel = viewModel { OwnerViewModel(repository) }

                val recipientState by recipientViewModel.uiState.collectAsStateWithLifecycle()
                val ownerState by ownerViewModel.uiState.collectAsStateWithLifecycle()

                // Enforce FLAG_SECURE strictly whenever the protected viewer is active (never toggleable)
                LaunchedEffect(recipientState.shouldEnforceFlagSecure) {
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
                    recipientViewModel = recipientViewModel,
                    ownerViewModel = ownerViewModel,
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
) {
    FolioVaultRedesignedShell(
        recipientState = recipientState,
        ownerState = ownerState,
        onServerUrlChange = recipientViewModel::updateServerUrl,
        onActivationCodeChange = recipientViewModel::updateActivationCode,
        onActivate = recipientViewModel::activateDevice,
        onCancelActivation = if (recipientState.isAddingDocument) {
            recipientViewModel::cancelAddingDocument
        } else {
            null
        },
        onAddDocument = recipientViewModel::addAnotherDocument,
        onRenewToken = recipientViewModel::renewTokenManually,
        onOpenDocument = recipientViewModel::openProtectedDocument,
        onUnlinkDevice = recipientViewModel::unlinkDevice,
        onOwnerServerUrlChange = ownerViewModel::updateServerUrl,
        onOwnerPassphraseChange = ownerViewModel::updatePassphrase,
        onOwnerSignIn = ownerViewModel::signIn,
        onOwnerRefresh = ownerViewModel::refreshDocuments,
        onOwnerUpload = ownerViewModel::uploadPdf,
        onGenerateCode = ownerViewModel::generateActivationCode,
        onDismissGeneratedCode = ownerViewModel::dismissGeneratedCode,
        onToggleDocumentAccess = ownerViewModel::toggleDocumentEnabled,
        onRevokeDevice = ownerViewModel::revokeDevice,
        onRotateCredential = ownerViewModel::rotateCredential,
        onRevokeAllSessions = ownerViewModel::revokeAllSessions,
        onOwnerSignOut = ownerViewModel::signOut,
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
