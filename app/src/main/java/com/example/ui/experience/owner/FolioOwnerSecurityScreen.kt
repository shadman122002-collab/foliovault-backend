package com.example.ui.experience.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceConfirmDialog
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun FolioOwnerSecurityScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    modifier: Modifier = Modifier,
) {
    var showRotationForm by rememberSaveable { mutableStateOf(false) }
    var currentPassphrase by remember { mutableStateOf("") }
    var newPassphrase by remember { mutableStateOf("") }
    var confirmRevokeAll by rememberSaveable { mutableStateOf(false) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var rotationSubmitted by remember { mutableStateOf(false) }
    var sawRotationBusy by remember { mutableStateOf(false) }
    var credentialVersionAtSubmit by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.isBusy, state.credentialVersion, rotationSubmitted) {
        if (rotationSubmitted && state.isBusy) sawRotationBusy = true
        if (rotationSubmitted && sawRotationBusy && !state.isBusy) {
            val rotationSucceeded = credentialVersionAtSubmit != null &&
                state.credentialVersion != credentialVersionAtSubmit
            rotationSubmitted = false
            sawRotationBusy = false
            credentialVersionAtSubmit = null
            if (rotationSucceeded) {
                currentPassphrase = ""
                newPassphrase = ""
                viewModel.setSensitiveCredentialInputPresent(false)
                showRotationForm = false
            } else {
                viewModel.setSensitiveCredentialInputPresent(
                    currentPassphrase.isNotEmpty() || newPassphrase.isNotEmpty(),
                )
            }
        }
    }

    DisposableEffect(viewModel) {
        onDispose {
            currentPassphrase = ""
            newPassphrase = ""
            viewModel.setSensitiveCredentialInputPresent(false)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Lg),
    ) {
        FolioExperienceSectionHeading(
            title = "Security",
            supportingText = "Owner credentials and session-level controls for this vault.",
        )

        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
        ) {
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
            Text("Owner identity", style = MaterialTheme.typography.titleLarge)
            FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                SecurityDetail("Authentication", "Owner Admin Passphrase")
                SecurityDetail("Credential version", state.credentialVersion.toString())
                SecurityDetail(
                    "Session expiry",
                    if (state.sessionExpiresAtEpoch > 0L) {
                        formatSessionExpiry(state.sessionExpiresAtEpoch)
                    } else {
                        "No active session"
                    },
                )
                SecurityDetail("Session state", if (state.isAuthenticated) "Authenticated on this device" else "Not authenticated")
            }
        }

        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
            Text("Rotate Owner passphrase", style = MaterialTheme.typography.titleLarge)
            Text(
                "Use a new passphrase of at least 14 characters. Existing Owner sessions are revoked by the server when rotation succeeds.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
            )
            if (!showRotationForm) {
                OutlinedButton(
                    onClick = { showRotationForm = true },
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Text("Change Owner passphrase")
                }
            } else {
                FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = currentPassphrase,
                        onValueChange = {
                            currentPassphrase = it.take(256)
                            viewModel.setSensitiveCredentialInputPresent(currentPassphrase.isNotEmpty() || newPassphrase.isNotEmpty())
                        },
                        modifier = Modifier.fillMaxWidth().testTag("experience_owner_current_passphrase"),
                        label = { Text("Current passphrase") },
                        singleLine = true,
                        enabled = !state.isBusy,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    OutlinedTextField(
                        value = newPassphrase,
                        onValueChange = {
                            newPassphrase = it.take(256)
                            viewModel.setSensitiveCredentialInputPresent(currentPassphrase.isNotEmpty() || newPassphrase.isNotEmpty())
                        },
                        modifier = Modifier.fillMaxWidth().testTag("experience_owner_new_passphrase"),
                        label = { Text("New passphrase · 14 characters minimum") },
                        singleLine = true,
                        enabled = !state.isBusy,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Button(
                        onClick = {
                            val current = currentPassphrase
                            val next = newPassphrase
                            rotationSubmitted = true
                            sawRotationBusy = false
                            credentialVersionAtSubmit = state.credentialVersion
                            viewModel.setSensitiveCredentialInputPresent(true)
                            viewModel.rotateCredential(current, next)
                        },
                        enabled = !state.isBusy &&
                            currentPassphrase.length >= 8 &&
                            newPassphrase.length >= 14 &&
                            currentPassphrase != newPassphrase,
                        modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Text(if (state.isBusy) "Rotating…" else "Rotate credential")
                    }
                    TextButton(
                        onClick = {
                            currentPassphrase = ""
                            newPassphrase = ""
                            viewModel.setSensitiveCredentialInputPresent(false)
                            showRotationForm = false
                        },
                        enabled = !state.isBusy,
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }

        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
        ) {
            Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
            Text("Active sessions", style = MaterialTheme.typography.titleLarge)
            Text(
                "Revoke all Owner sessions when you need every signed-in device to authenticate again.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
            )
            OutlinedButton(
                onClick = { confirmRevokeAll = true },
                enabled = !state.isBusy && state.isAuthenticated,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Revoke all Owner sessions")
            }
        }

        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
        ) {
            Icon(Icons.Outlined.Logout, contentDescription = null, tint = FolioExperienceColors.Danger)
            Text("Sign out", style = MaterialTheme.typography.titleLarge)
            Text(
                "Clear this device's local Owner session and request remote logout confirmation.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
            )
            OutlinedButton(
                onClick = { confirmSignOut = true },
                enabled = !state.isBusy && state.isAuthenticated,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Sign out of Owner space")
            }
        }

        if (state.isBusy) {
            FolioExperienceMessage("The vault server is processing this security action…", FolioExperienceMessageKind.INFO)
        }
        if (!state.errorBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.errorBanner, FolioExperienceMessageKind.ERROR)
        }
        if (!state.statusBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.statusBanner, FolioExperienceMessageKind.SUCCESS)
        }
    }

    if (confirmRevokeAll) {
        FolioExperienceConfirmDialog(
            title = "Revoke all Owner sessions?",
            body = "Every active Owner session will be invalidated. You will need to authenticate again.",
            confirmLabel = "Revoke all sessions",
            destructive = true,
            busy = state.isBusy,
            onDismiss = { confirmRevokeAll = false },
            onConfirm = {
                confirmRevokeAll = false
                viewModel.revokeAllSessions()
            },
        )
    }

    if (confirmSignOut) {
        FolioExperienceConfirmDialog(
            title = "Sign out of Owner space?",
            body = "The local Owner token will be cleared and the app will request remote logout.",
            confirmLabel = "Sign out",
            destructive = true,
            busy = state.isBusy,
            onDismiss = { confirmSignOut = false },
            onConfirm = {
                confirmSignOut = false
                viewModel.signOut()
            },
        )
    }
}

@Composable
private fun SecurityDetail(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = FolioExperienceColors.InkSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = FolioExperienceColors.InkPrimary)
    }
}


private fun formatSessionExpiry(epochSeconds: Long): String {
    val safeSeconds = epochSeconds.coerceIn(Long.MIN_VALUE / 1_000L, Long.MAX_VALUE / 1_000L)
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return formatter.format(Date(safeSeconds * 1_000L))
}
