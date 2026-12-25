package com.example.foliovault.owner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.data.DeviceSummaryDto
import com.example.data.GlobalDeviceBanDto
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel

@Composable
fun OwnerSecurityScreen(
    state: OwnerUiState,
    vm: OwnerViewModel,
    enableDataRefresh: Boolean = true,
) {
    var selectedAction by remember { mutableStateOf<Pair<String, DeviceSummaryDto>?>(null) }
    var selectedGlobalBan by remember { mutableStateOf<GlobalDeviceBanDto?>(null) }
    var sessionAction by remember { mutableStateOf<String?>(null) }
    val newPassphraseFocusRequester = remember { FocusRequester() }
    LaunchedEffect(enableDataRefresh) {
        if (enableDataRefresh) vm.refreshGlobalDeviceBans()
    }
    DisposableEffect(Unit) { onDispose { vm.clearCredentialRotationInputs() } }
    val devices = state.documents.flatMap { it.boundDevices }.distinctBy { it.deviceId }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SecuritySurface {
                Text("Security centre", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = SecurityInk, modifier = Modifier.semantics { heading() })
                Text("Device-bound access and Owner sessions.", color = SecurityMuted, fontSize = 12.sp)
            }
        }
        item {
            SecuritySurface {
                Text("Bound Recipient devices", color = SecurityInk, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                if (devices.isEmpty()) Text("No bound devices are currently listed.", color = SecurityMuted, fontSize = 12.sp)
            }
        }
        item {
            SecuritySurface {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Installation-wide bans", color = SecurityInk, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                    TextButton(
                        onClick = vm::refreshGlobalDeviceBans,
                        enabled = !state.isGlobalDeviceBansBusy && !state.isBusy,
                    ) { Text("Refresh") }
                }
                Text(
                    "These records remain available even when the original PDF or device binding has been deleted. Unbanning clears the installation-wide policy only; previously revoked document grants stay revoked.",
                    color = SecurityMuted,
                    fontSize = 11.sp,
                )
                if (state.isGlobalDeviceBansBusy && state.globalDeviceBans.isEmpty()) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
                state.globalDeviceBansError?.let {
                    Text(it, color = SecurityDanger, fontSize = 11.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                if (!state.isGlobalDeviceBansBusy && state.globalDeviceBans.isEmpty() && state.globalDeviceBansError == null) {
                    Text("No active installation-wide device bans.", color = SecurityMuted, fontSize = 12.sp)
                }
            }
        }
        items(state.globalDeviceBans, key = { it.keyFingerprint }) { ban ->
            SecuritySurface {
                Text(ban.keyFingerprint, color = SecurityInk, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                Text("Reason: ${ban.reason}", color = SecurityMuted, fontSize = 11.sp)
                Text("Banned: ${ban.bannedAt}", color = SecurityMuted, fontSize = 10.sp)
                Text("Recovery-locked documents: ${ban.recoveryDocumentCount}", color = SecurityMuted, fontSize = 11.sp)
                TextButton(
                    onClick = { selectedGlobalBan = ban },
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Unban this device key") }
            }
        }
        items(devices, key = { it.deviceId }) { device ->
            SecuritySurface {
                Text(device.deviceLabel, color = SecurityInk, fontWeight = FontWeight.SemiBold)
                Text("Last seen: " + (device.lastSeenAt ?: "Not reported"), color = SecurityMuted, fontSize = 10.sp)
                Text(
                    when {
                        device.isGlobalDeviceBanned -> "Device blocked from FolioVault"
                        device.isDocumentBanned -> "Blocked for this document"
                        device.isRevoked -> "Access revoked"
                        else -> "Active"
                    },
                    color = if (device.isGlobalDeviceBanned || device.isDocumentBanned || device.isRevoked) SecurityDanger else SecuritySuccess,
                    fontSize = 11.sp,
                )
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stackActions = maxWidth < 480.dp || LocalDensity.current.fontScale >= 1.5f
                    if (stackActions) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = { selectedAction = "revoke" to device }, enabled = !device.isRevoked && !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Revoke access") }
                            TextButton(onClick = { selectedAction = "document-ban" to device }, enabled = !device.isRevoked && !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text(if (device.isDocumentBanned) "Unblock document" else "Block document") }
                            TextButton(onClick = { selectedAction = "global-ban" to device }, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text(if (device.isGlobalDeviceBanned) "Unban device" else "Block device") }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { selectedAction = "revoke" to device }, enabled = !device.isRevoked && !state.isBusy) { Text("Revoke access") }
                            TextButton(onClick = { selectedAction = "document-ban" to device }, enabled = !device.isRevoked && !state.isBusy) { Text(if (device.isDocumentBanned) "Unblock document" else "Block document") }
                            TextButton(onClick = { selectedAction = "global-ban" to device }, enabled = !state.isBusy) { Text(if (device.isGlobalDeviceBanned) "Unban device" else "Block device") }
                        }
                    }
                }
                TextButton(onClick = { selectedAction = "chat-reset" to device }, enabled = !state.isBusy) { Text("Reset messaging policy") }
            }
        }
        item {
            SecuritySurface {
                Text("Credential rotation", color = SecurityInk, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                OutlinedTextField(
                    value = state.rotationCurrentPassphraseInput,
                    onValueChange = vm::updateRotationCurrentPassphrase,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Current passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { newPassphraseFocusRequester.requestFocus() },
                    ),
                    enabled = !state.isBusy,
                )
                OutlinedTextField(
                    value = state.rotationNewPassphraseInput,
                    onValueChange = vm::updateRotationNewPassphrase,
                    modifier = Modifier.fillMaxWidth().focusRequester(newPassphraseFocusRequester),
                    label = { Text("New passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { vm.rotateCredential() }),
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
                Text("Owner sessions", color = SecurityInk, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Button(onClick = { sessionAction = "revoke-all" }, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Revoke all sessions") }
                OutlinedButton(onClick = { sessionAction = "sign-out" }, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
            }
        }
        state.errorBanner?.let { item { Text(it, color = SecurityDanger, fontSize = 12.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
        state.statusBanner?.let { item { Text(it, color = SecuritySuccess, fontSize = 12.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
    }

    selectedGlobalBan?.let { ban ->
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) selectedGlobalBan = null },
            title = { Text("Clear installation-wide ban?", modifier = Modifier.semantics { heading() }) },
            text = {
                Text(
                    "Clear the block for signing-key fingerprint ${ban.keyFingerprint}? This does not restore any previous document grant. The Owner must issue new activation codes for documents that should be shared again."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.unbanGlobalDeviceKey(ban.keyFingerprint)
                        selectedGlobalBan = null
                    },
                    enabled = !state.isBusy,
                ) { Text("Unban device key") }
            },
            dismissButton = {
                TextButton(onClick = { selectedGlobalBan = null }, enabled = !state.isBusy) { Text("Cancel") }
            },
        )
    }
    selectedAction?.let { pair ->
        val action = pair.first
        val device = pair.second
        val title = when (action) {
            "revoke" -> "Revoke this device?"
            "document-ban" -> if (device.isDocumentBanned) "Unban document?" else "Ban this document?"
            "global-ban" -> if (device.isGlobalDeviceBanned) "Unban device?" else "Block this device from FolioVault?"
            else -> "Reset messaging policy?"
        }
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) selectedAction = null },
            title = { Text(title, modifier = Modifier.semantics { heading() }) },
            text = {
                Text(
                    when (action) {
                        "revoke" -> "This revokes the selected device binding on the server."
                        "document-ban" -> "This blocks access to this PDF. Other documents and the device's FolioVault access remain separate."
                        "global-ban" -> "This blocks this device key from using FolioVault across all of its document grants. Unbanning does not restore revoked grants; the Owner must issue fresh activation codes."
                        else -> "This clears messaging moderation policy records for this device key; it does not change document access."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    when (action) {
                        "revoke" -> vm.revokeDevice(device.deviceId)
                        "document-ban" -> vm.setDocumentGrantBanned(device.deviceId, !device.isDocumentBanned)
                        "global-ban" -> vm.setGlobalDeviceBanned(device.deviceId, device.keyFingerprint, !device.isGlobalDeviceBanned)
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
            title = { Text(if (action == "revoke-all") "Revoke all sessions?" else "Sign out?", modifier = Modifier.semantics { heading() }) },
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
