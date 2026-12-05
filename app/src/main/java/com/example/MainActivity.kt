package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.example.ui.v2.FolioVaultAppRoot
import com.example.ui.v2.FolioVaultV2Theme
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
            FolioVaultV2Theme {
                val recipientViewModel: RecipientViewModel = viewModel {
                    RecipientViewModel(repository)
                }
                val ownerViewModel: OwnerViewModel = viewModel {
                    OwnerViewModel(repository)
                }

                val recipientState = recipientViewModel.uiState.collectAsStateWithLifecycle().value
                val ownerState = ownerViewModel.uiState.collectAsStateWithLifecycle().value

                // Protected content and one-time credentials are never user-toggleable.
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

                // Keep the protected-reader privacy veil connected to Activity lifecycle
                // and window focus. Page bitmaps are handled by the existing ViewModel.
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, recipientViewModel) {
                    onFocusLostCallback = {
                        recipientViewModel.onViewerPausedOrBackgrounded()
                    }
                    onFocusGainedCallback = {
                        recipientViewModel.onViewerResumed()
                    }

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

                FolioVaultAppRoot(
                    ownerState = ownerState,
                    recipientState = recipientState,
                    ownerViewModel = ownerViewModel,
                    recipientViewModel = recipientViewModel,
                )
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
