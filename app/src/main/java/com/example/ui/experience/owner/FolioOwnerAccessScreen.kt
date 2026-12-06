package com.example.ui.experience.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel

/** Passphrase-only Owner entry that keeps credentials transient and exposes the real ViewModel state. */
@Composable
fun FolioOwnerAccessScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealPassphrase by rememberSaveable { mutableStateOf(false) }
    var showConnectionSettings by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(viewModel) {
        onDispose {
            viewModel.updatePassphrase("")
            viewModel.setSensitiveCredentialInputPresent(false)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = FolioExperienceSpace.Lg,
                vertical = FolioExperienceSpace.Xl,
            ),
        verticalArrangement = Arrangement.Center,
    ) {
        TextButton(
            onClick = onBack,
            enabled = !state.isBusy,
            modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = FolioExperienceSpace.Xs),
        ) {
            Icon(Icons.Outlined.ArrowBack, contentDescription = null)
            Spacer(Modifier.size(FolioExperienceSpace.Xs))
            Text("Back to role selection")
        }
        Spacer(Modifier.height(FolioExperienceSpace.Md))

        if (state.isCheckingSession) {
            FolioExperienceLoadingPanel(
                title = "Checking saved Owner session",
                detail = "The app is verifying the current device session.",
            )
        } else {
            FolioG1SignatureSurface(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(FolioExperienceSpace.Lg),
            ) {
                Text(
                    "OWNER AUTHENTICATION",
                    style = MaterialTheme.typography.labelMedium,
                    color = FolioExperienceColors.BlueCoreDeep,
                    letterSpacing = 1.3.sp,
                )
                FolioExperienceSectionHeading(
                    title = "Unlock Owner access",
                    supportingText = "Use the Owner Admin Passphrase configured for this vault.",
                )
                FolioG3ContentSurface(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(FolioExperienceSpace.Md),
                ) {
                    OutlinedTextField(
                        value = state.passphraseInput,
                        onValueChange = { input ->
                            viewModel.updatePassphrase(input)
                            viewModel.setSensitiveCredentialInputPresent(input.isNotEmpty())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Owner Admin Passphrase" }
                            .testTag("experience_owner_passphrase_input"),
                        label = { Text("Owner Admin Passphrase") },
                        singleLine = true,
                        enabled = !state.isBusy,
                        visualTransformation = if (revealPassphrase) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { revealPassphrase = !revealPassphrase },
                                enabled = !state.isBusy,
                            ) {
                                Icon(
                                    imageVector = if (revealPassphrase) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (revealPassphrase) "Hide passphrase" else "Show passphrase",
                                )
                            }
                        },
                    )
                    Spacer(Modifier.height(FolioExperienceSpace.Sm))
                    Button(
                        onClick = viewModel::signIn,
                        enabled = !state.isBusy && state.passphraseInput.length >= 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = FolioExperienceColors.SurfacePorcelain,
                            )
                        } else {
                            Text("Unlock Owner space")
                        }
                    }
                }

                TextButton(
                    onClick = { showConnectionSettings = !showConnectionSettings },
                    enabled = !state.isBusy,
                    modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Text(if (showConnectionSettings) "Hide connection details" else "Connection details")
                }
                if (showConnectionSettings) {
                    FolioG3ContentSurface(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(FolioExperienceSpace.Md),
                    ) {
                        OutlinedTextField(
                            value = state.serverUrl,
                            onValueChange = viewModel::updateServerUrl,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Vault server URL") },
                            singleLine = true,
                            enabled = !state.isBusy,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        )
                        Text(
                            "Use the HTTPS server address configured for this vault.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioExperienceColors.InkSecondary,
                        )
                    }
                }
                if (!state.errorBanner.isNullOrBlank()) {
                    FolioExperienceMessage(
                        message = state.errorBanner,
                        kind = FolioExperienceMessageKind.ERROR,
                    )
                }
                if (!state.statusBanner.isNullOrBlank()) {
                    FolioExperienceMessage(
                        message = state.statusBanner,
                        kind = FolioExperienceMessageKind.SUCCESS,
                    )
                }
            }
        }
    }
}
