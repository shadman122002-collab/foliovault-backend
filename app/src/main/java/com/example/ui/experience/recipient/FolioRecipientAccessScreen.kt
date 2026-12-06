package com.example.ui.experience.recipient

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
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceConfirmDialog
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceErrorPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel

/** First activation and additional-document activation share the real one-time device-binding API. */
@Composable
fun FolioRecipientAccessScreen(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val needsActivation = state.screenState == RecipientScreenState.NeedsActivation
    val isAddingDocument = state.isAddingDocument
    val showActivation = needsActivation || isAddingDocument
    val isBoundWithoutAdd = state.screenState is RecipientScreenState.BoundVault && !isAddingDocument
    val blockedBinding = when (val screen = state.screenState) {
        is RecipientScreenState.Disabled -> screen.binding to screen.reason
        is RecipientScreenState.Revoked -> screen.binding to screen.reason
        else -> null
    }
    var confirmLocalRemoval by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolioExperienceSpace.Lg, vertical = FolioExperienceSpace.Xl),
        verticalArrangement = Arrangement.Center,
    ) {
        TextButton(
            onClick = {
                viewModel.updateActivationCode("")
                onBack()
            },
            enabled = !state.isBusy,
            modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = FolioExperienceSpace.Xs),
        ) {
            Icon(Icons.Outlined.ArrowBack, contentDescription = null)
            Spacer(Modifier.size(FolioExperienceSpace.Xs))
            Text(if (isAddingDocument) "Back to workspace" else "Back to role selection")
        }
        Spacer(Modifier.height(FolioExperienceSpace.Md))

        when {
            state.screenState == RecipientScreenState.Bootstrapping -> {
                FolioExperienceLoadingPanel(
                    title = "Checking this device",
                    detail = "Saved encrypted document grants are verified locally before access is shown.",
                )
            }
            state.screenState is RecipientScreenState.BootstrapFailed -> {
                FolioExperienceErrorPanel(
                    title = "Local access could not be loaded",
                    detail = state.screenState.reason,
                    retryLabel = "Retry local access",
                    onRetry = viewModel::initialize,
                )
            }
            showActivation -> {
                FolioG1SignatureSurface(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(FolioExperienceSpace.Lg),
                ) {
                    Text(
                        if (isAddingDocument) "ADDITIONAL DOCUMENT" else "RECIPIENT ACTIVATION",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioExperienceColors.BlueCoreDeep,
                        letterSpacing = 1.3.sp,
                    )
                    FolioExperienceSectionHeading(
                        title = if (isAddingDocument) "Add a protected document" else "Bind this device",
                        supportingText = "The Owner provides a one-time code. The server verifies it and binds this device's Keystore public key to the document grant.",
                    )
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
                        OutlinedTextField(
                            value = state.activationCodeInput,
                            onValueChange = viewModel::updateActivationCode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = "One-time activation code" }
                                .testTag("experience_recipient_activation_code_input"),
                            label = { Text("One-time activation code") },
                            singleLine = true,
                            enabled = !state.isBusy,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                keyboardType = KeyboardType.Ascii,
                            ),
                        )
                        Button(
                            onClick = viewModel::activateDevice,
                            enabled = !state.isBusy && state.activationCodeInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                        ) {
                            Text(if (state.isBusy) "Activating this device…" else "Activate this device")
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
            blockedBinding != null -> {
                val (binding, reason) = blockedBinding
                FolioG1SignatureSurface(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(FolioExperienceSpace.Lg),
                ) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioExperienceColors.Warning)
                    FolioExperienceSectionHeading(
                        title = if (state.screenState is RecipientScreenState.Revoked) {
                            "This device was revoked"
                        } else {
                            "Document access is disabled"
                        },
                        supportingText = binding.documentTitle,
                    )
                    FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                        Text(reason, style = MaterialTheme.typography.bodyMedium)
                        Text("Activation reference: " + binding.activationRef, style = MaterialTheme.typography.bodySmall)
                        Text("Key fingerprint: " + binding.keyFingerprint, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = { confirmLocalRemoval = true },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Text("Remove local grant")
                    }
                    Text(
                        "Removing this grant only clears this device's saved record and RAM token. It does not change the server-side revocation or disabled state.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioExperienceColors.InkSecondary,
                    )
                }
            }
            isBoundWithoutAdd -> {
                FolioG1SignatureSurface(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(FolioExperienceSpace.Lg),
                ) {
                    Icon(Icons.Outlined.Devices, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
                    FolioExperienceSectionHeading(
                        title = "This device is already bound",
                        supportingText = "Your saved grants belong to this device. Open Recipient Library to continue or add another document there.",
                    )
                    Button(
                        onClick = viewModel::addAnotherDocument,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Text("Add another document")
                    }
                }
            }
            else -> {
                FolioExperienceErrorPanel(
                    title = "Recipient access needs attention",
                    detail = state.errorBanner ?: "The current local access state is not available. Return to the workspace and retry.",
                    retryLabel = "Retry local access",
                    onRetry = viewModel::initialize,
                )
            }
        }
    }

    if (confirmLocalRemoval && blockedBinding != null) {
        FolioExperienceConfirmDialog(
            title = "Remove this local grant?",
            body = "This deletes the encrypted local grant metadata and its in-memory access token. Server-side access remains disabled or revoked.",
            confirmLabel = "Remove local grant",
            destructive = true,
            busy = state.isBusy,
            onDismiss = { if (!state.isBusy) confirmLocalRemoval = false },
            onConfirm = {
                confirmLocalRemoval = false
                viewModel.unlinkDevice(blockedBinding.first)
            },
        )
    }
}
