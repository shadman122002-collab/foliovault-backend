package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.VaultRepository
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.SecureBindingStore
import com.example.foliovault.presentation.FolioVaultRoot
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientViewModel

/**
 * New FolioVault presentation host. Repository, device-key and privacy lifecycle
 * safeguards remain owned by this activity and are not delegated to UI navigation.
 */
class MainActivity : ComponentActivity() {
    private var onFocusLostCallback: (() -> Unit)? = null
    private var onFocusGainedCallback: (() -> Unit)? = null

    companion object {
        const val EXTRA_DISABLE_VAULT_3D_FOR_UI_ACCEPTANCE =
            "com.example.extra.DISABLE_VAULT_3D_FOR_UI_ACCEPTANCE"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val enableVault3D = !(
            BuildConfig.DEBUG &&
                intent.getBooleanExtra(EXTRA_DISABLE_VAULT_3D_FOR_UI_ACCEPTANCE, false)
        )

        val repository = VaultRepository(
            bindingStore = SecureBindingStore(applicationContext),
            keyManager = AndroidKeystoreDeviceKeyManager(),
            tokenVault = InMemoryTokenVault(),
        )

        setContent {
            val ownerViewModel: OwnerViewModel = viewModel { OwnerViewModel(repository) }
            val recipientViewModel: RecipientViewModel = viewModel { RecipientViewModel(repository) }
            val ownerState by ownerViewModel.uiState.collectAsStateWithLifecycle()
            val recipientState by recipientViewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            val shouldEnforceSecureWindow =
                ownerState.hasSensitiveCredentialInput ||
                ownerState.passphraseInput.isNotBlank() ||
                ownerState.rotationCurrentPassphraseInput.isNotBlank() ||
                ownerState.rotationNewPassphraseInput.isNotBlank() ||
                ownerState.latestGeneratedCode != null ||
                ownerState.latestFolderAssignment != null ||
                recipientState.shouldEnforceFlagSecure

            SideEffect {
                val secureFlag = WindowManager.LayoutParams.FLAG_SECURE
                window.setFlags(if (shouldEnforceSecureWindow) secureFlag else 0, secureFlag)
                onFocusLostCallback = recipientViewModel::onViewerPausedOrBackgrounded
                onFocusGainedCallback = recipientViewModel::onViewerResumed
            }

            DisposableEffect(lifecycleOwner, recipientViewModel) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> recipientViewModel.onViewerPausedOrBackgrounded()
                        Lifecycle.Event.ON_RESUME -> recipientViewModel.onViewerResumed()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    onFocusLostCallback = null
                    onFocusGainedCallback = null
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            FolioVaultRoot(
                owner = ownerViewModel,
                recipient = recipientViewModel,
                ownerState = ownerState,
                recipientState = recipientState,
                enableVault3D = enableVault3D,
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) onFocusGainedCallback?.invoke()
        else onFocusLostCallback?.invoke()
    }
}
