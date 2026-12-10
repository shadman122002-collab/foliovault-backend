package com.example

import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import com.example.foliovault.design.FolioVaultTheme
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientViewModel

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_DISABLE_HEAVY_VISUALS_FOR_TESTS =
            "com.example.extra.DISABLE_HEAVY_VISUALS_FOR_TESTS"
        const val EXTRA_START_AT_WELCOME_FOR_TESTS =
            "com.example.extra.START_AT_WELCOME_FOR_TESTS"
    }

    private var onFocusLostCallback: (() -> Unit)? = null
    private var onFocusGainedCallback: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val useDarkSystemBars =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val systemBarStyle = if (useDarkSystemBars) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = systemBarStyle,
            navigationBarStyle = systemBarStyle,
        )

        // Keep release rendering untouched. Instrumented navigation/security tests can
        // skip the expensive software-rendered 3D portal; a dedicated smoke test still
        // launches the normal renderer without this extra.
        val renderHeavyVisuals = !(
            BuildConfig.DEBUG &&
                intent.getBooleanExtra(EXTRA_DISABLE_HEAVY_VISUALS_FOR_TESTS, false)
            )
        // This debug-only entry point isolates Owner/Recipient route tests from the
        // first-run server-health gate. Release builds always use the real onboarding flow.
        val startAtWelcomeForTests = BuildConfig.DEBUG &&
            intent.getBooleanExtra(EXTRA_START_AT_WELCOME_FOR_TESTS, false)

        val repository = VaultRepository(
            bindingStore = SecureBindingStore(applicationContext),
            keyManager = AndroidKeystoreDeviceKeyManager(),
            tokenVault = InMemoryTokenVault(),
        )

        setContent {
            FolioVaultTheme {
                val ownerViewModel: OwnerViewModel = viewModel {
                OwnerViewModel(repository)
            }
                val recipientViewModel: RecipientViewModel = viewModel {
                RecipientViewModel(repository)
            }
                val ownerState by ownerViewModel.uiState.collectAsStateWithLifecycle()
                val recipientState by recipientViewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                val shouldEnforceSecureWindow =
                    ownerState.hasSensitiveCredentialInput ||
                    ownerState.rotationCurrentPassphraseInput.isNotBlank() ||
                    ownerState.rotationNewPassphraseInput.isNotBlank() ||
                    ownerState.latestGeneratedCode != null ||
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
                    ownerState = ownerState,
                    recipientState = recipientState,
                    ownerViewModel = ownerViewModel,
                    recipientViewModel = recipientViewModel,
                    renderHeavyVisuals = renderHeavyVisuals,
                    startAtWelcomeForTests = startAtWelcomeForTests,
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
