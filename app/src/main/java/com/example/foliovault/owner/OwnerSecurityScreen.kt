package com.example.foliovault.owner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.data.DeviceSummaryDto
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel

@Composable
fun OwnerSecurityScreen(state: OwnerUiState, vm: OwnerViewModel) {
    var selectedAction by remember { mutableStateOf<Pair<String, DeviceSummaryDto>?>(null) }
    var sessionAction by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { vm.clearCredentialRotationInputs() } }
    val devices = state.documents.flatMap { it.boundDevices }.distinctBy { it.deviceId }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SecuritySurface {
                Text("Security centre", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = SecurityInk)
                Text("Device-bound access and Owner sessions.", color = SecurityMuted, fontSize = 12.sp)
                Text("Credential version: " + state.credentialVersion, color = SecurityMuted, fontSize = 11.sp)
            }
        }
        item {
            SecuritySurface {
                Text("Bound Recipient devices", color = SecurityInk, fontWeight = FontWeight.SemiBold)
                if (devices.isEmpty()) Text("No bound devices are currently listed.", color = SecurityMuted, fontSize = 12.sp)
            }
        }
        items(devices, key = { it.deviceId }) { device ->
            SecuritySurface {
                Text(device.deviceLabel, color = SecurityInk, fontWeight = FontWeight.SemiBold)
                Text("Key fingerprint: " + device.keyFingerprint, color = SecurityMuted, fontSize = 10.sp)
                Text(device.keyAlgorithm + " · " + device.keySecurityLevel, color = SecurityMuted, fontSize = 11.sp)
                Text("Last seen: " + (device.lastSeenAt ?: "Not reported"), color = SecurityMuted, fontSize = 10.sp)
                Text(
                    when {
                        device.isRevoked -> "Revoked"
                        device.isGlobalDeviceBanned -> "Globally banned"
                        device.isDocumentBanned -> "Banned for this document"
                        else -> "Device binding active"
                    },
                    color = if (device.isRevoked || device.isGlobalDeviceBanned || device.isDocumentBanned) SecurityDanger else SecuritySuccess,
                    fontSize = 11.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { selectedAction = "revoke" to device }, enabled = !device.isRevoked && !state.isBusy) { Text("Revoke") }
                    TextButton(onClick = { selectedAction = "document-ban" to device }, enabled = !device.isRevoked && !state.isBusy) { Text(if (device.isDocumentBanned) "Unban" else "Ban document") }
                    TextButton(onClick = { selectedAction = "global-ban" to device }, enabled = !state.isBusy) { Text(if (device.isGlobalDeviceBanned) "Unban key" else "Ban key") }
                }
                TextButton(onClick = { selectedAction = "chat-reset" to device }, enabled = !state.isBusy) { Text("Reset messaging policy") }
            }
        }
        item {
            SecuritySurface {
                Text("Credential rotation", color = SecurityInk, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = state.rotationCurrentPassphraseInput,
                    onValueChange = vm::updateRotationCurrentPassphrase,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Current passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !state.isBusy,
                )
                OutlinedTextField(
                    value = state.rotationNewPassphraseInput,
                    onValueChange = vm::updateRotationNewPassphrase,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("New passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !state.isBusy,
                )
                Button(
                    onClick = vm::rotateCredential,
                    enabled = !state.isBusy && state.rotationCurrentPassphraseInput.isNotBlank() && state.rotationNewPassphraseInput.length >= 12,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Rotate Owner credential") }
                Text("Credential fields are cleared when leaving this screen.", color = SecurityMuted, fontSize = 10.sp)
            }
        }
        item {
            SecuritySurface {
                Text("Owner sessions", color = SecurityInk, fontWeight = FontWeight.SemiBold)
                Button(onClick = { sessionAction = "revoke-all" }, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Revoke all sessions") }
                OutlinedButton(onClick = { sessionAction = "sign-out" }, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
            }
        }
        state.errorBanner?.let { item { Text(it, color = SecurityDanger, fontSize = 12.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
        state.statusBanner?.let { item { Text(it, color = SecuritySuccess, fontSize = 12.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
    }

    selectedAction?.let { pair ->
        val action = pair.first
        val device = pair.second
        val title = when (action) {
            "revoke" -> "Revoke this device?"
            "document-ban" -> if (device.isDocumentBanned) "Remove document ban?" else "Ban this device for the document?"
            "global-ban" -> if (device.isGlobalDeviceBanned) "Remove global device ban?" else "Ban this device key globally?"
            else -> "Reset messaging policy?"
        }
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) selectedAction = null },
            title = { Text(title) },
            text = {
                Text(
                    when (action) {
                        "revoke" -> "This revokes the selected device binding on the server."
                        "document-ban" -> "This changes this device's access policy for its associated document."
                        "global-ban" -> "This changes the global policy for this device key across FolioVault grants."
                        else -> "This clears messaging moderation policy records for this device key; it does not change document access."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    when (action) {
                        "revoke" -> vm.revokeDevice(device.deviceId)
                        "document-ban" -> vm.setDocumentGrantBanned(device.deviceId, !device.isDocumentBanned)
                        "global-ban" -> vm.setGlobalDeviceBanned(device.deviceId, !device.isGlobalDeviceBanned)
                        else -> vm.resetDeviceChatPolicy(device.deviceId)
                    }
                    selectedAction = null
                }, enabled = !state.isBusy) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { selectedAction = null }, enabled = !state.isBusy) { Text("Cancel") } },
        )
    }
    sessionAction?.let { action ->
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) sessionAction = null },
            title = { Text(if (action == "revoke-all") "Revoke all sessions?" else "Sign out?") },
            text = { Text(if (action == "revoke-all") "All active Owner sessions will be revoked. You will need to sign in again." else "The local Owner session will be cleared. Remote logout confirmation may be unavailable while offline.") },
            confirmButton = {
                TextButton(onClick = {
                    if (action == "revoke-all") vm.revokeAllSessions() else vm.signOut()
                    sessionAction = null
                }, enabled = !state.isBusy) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { sessionAction = null }, enabled = !state.isBusy) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SecuritySurface(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(
            androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.surface.copy(alpha = 0.97f), MaterialTheme.colorScheme.surface.copy(alpha = 0.90f), MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            ),
            RoundedCornerShape(24.dp),
        ).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

private val SecurityInk: Color @Composable get() = MaterialTheme.colorScheme.onSurface
private val SecurityMuted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val SecurityDanger: Color @Composable get() = MaterialTheme.colorScheme.error
private val SecuritySuccess: Color @Composable get() = MaterialTheme.colorScheme.secondary
