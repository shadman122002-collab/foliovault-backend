package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.VaultRepository
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.SecureBindingStore
import com.example.ui.designsystem.FolioVaultLightTheme
import com.example.ui.newui.FolioVaultExperience
import com.example.ui.newui.FolioVaultSecureViewer
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientViewModel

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
            FolioVaultLightTheme {
                val recipientViewModel: RecipientViewModel = viewModel {
                    RecipientViewModel(repository)
                }
                val ownerViewModel: OwnerViewModel = viewModel {
                    OwnerViewModel(repository)
                }

                val recipientState by recipientViewModel.uiState.collectAsStateWithLifecycle()
                val ownerState by ownerViewModel.uiState.collectAsStateWithLifecycle()

                // FLAG_SECURE is enforced only while the protected reader is active.
                // It is never exposed as a user preference or toggle.
                SideEffect {
                    if (recipientState.shouldEnforceFlagSecure) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                // The current reader must be veiled and its memory-only bitmap released
                // whenever the activity leaves the foreground or loses window focus.
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    onFocusLostCallback = {
                        recipientViewModel.onViewerPausedOrBackgrounded()
                    }
                    onFocusGainedCallback = {
                        recipientViewModel.onViewerResumed()
                    }

                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE,
                            Lifecycle.Event.ON_STOP -> {
                                recipientViewModel.onViewerPausedOrBackgrounded()
                            }
                            Lifecycle.Event.ON_RESUME -> {
                                recipientViewModel.onViewerResumed()
                            }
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

                if (recipientState.viewer.isOpen) {
                    val binding = recipientState.viewer.documentBinding
                    FolioVaultSecureViewer(
                        documentTitle = binding?.documentTitle ?: "Protected document",
                        activationRef = binding?.activationRef.orEmpty(),
                        viewer = recipientState.viewer,
                        onVisiblePageChange = recipientViewModel::setVisiblePage,
                        onRequestPage = recipientViewModel::requestPage,
                        onRetryPage = recipientViewModel::retryPage,
                        onClose = recipientViewModel::closeProtectedViewer,
                        modifier = Modifier,
                    )
                } else {
                    FolioVaultExperience(
                        recipientState = recipientState,
                        ownerState = ownerState,
                        onRecipientServerUrlChange = recipientViewModel::updateServerUrl,
                        onActivationCodeChange = recipientViewModel::updateActivationCode,
                        onActivate = recipientViewModel::activateDevice,
                        onCancelAddingDocument = recipientViewModel::cancelAddingDocument,
                        onAddDocument = recipientViewModel::addAnotherDocument,
                        onOpenDocument = recipientViewModel::openProtectedDocument,
                        onRenewToken = recipientViewModel::renewTokenManually,
                        onUnlinkDevice = recipientViewModel::unlinkDevice,
                        onOwnerServerUrlChange = ownerViewModel::updateServerUrl,
                        onOwnerPassphraseChange = ownerViewModel::updatePassphrase,
                        onOwnerSignIn = ownerViewModel::signIn,
                        onOwnerRefresh = ownerViewModel::refreshDocuments,
                        onOwnerUploadPdf = ownerViewModel::uploadPdf,
                        onOwnerGenerateCode = ownerViewModel::generateActivationCode,
                        onOwnerDismissGeneratedCode = ownerViewModel::dismissGeneratedCode,
                        onOwnerToggleDocumentAccess = ownerViewModel::toggleDocumentEnabled,
                        onOwnerRevokeDevice = ownerViewModel::revokeDevice,
                        onOwnerRotateCredential = ownerViewModel::rotateCredential,
                        onOwnerRevokeAllSessions = ownerViewModel::revokeAllSessions,
                        onOwnerSignOut = ownerViewModel::signOut,
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            onFocusGainedCallback?.invoke()
        } else {
            onFocusLostCallback?.invoke()
        }
    }
}
