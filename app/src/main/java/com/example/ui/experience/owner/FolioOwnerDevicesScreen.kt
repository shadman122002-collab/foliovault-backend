package com.example.ui.experience.owner

import com.example.ui.experience.shared.formatFolioTimestamp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.DeviceSummaryDto
import com.example.data.OwnerDocumentItemDto
import com.example.security.KeySecurityLevel
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceConfirmDialog
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceErrorPanel
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel
import java.util.Locale

private data class FolioOwnerDeviceBinding(
    val document: OwnerDocumentItemDto,
    val device: DeviceSummaryDto,
) {
    val key: String get() = document.documentId + ":" + device.deviceId
}

@Composable
private fun FolioOwnerDevicesSaveablePane(
    stateHolder: SaveableStateHolder,
    key: String,
    content: @Composable () -> Unit,
) {
    stateHolder.SaveableStateProvider(key, content)
}

@Composable
fun FolioOwnerDevicesScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    hasSeparatingFold: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedBindingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRevoke by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPolicyReset by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDocumentBan by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingGlobalBan by rememberSaveable { mutableStateOf<String?>(null) }
    var showPolicyFeedback by rememberSaveable { mutableStateOf(false) }
    val paneStateHolder = rememberSaveableStateHolder()

    val allDevices = remember(state.documents) {
        state.documents.flatMap { document ->
            document.boundDevices.map { device ->
                FolioOwnerDeviceBinding(document = document, device = device)
            }
        }
    }
    val filtered = remember(allDevices, query) {
        val term = query.trim().lowercase(Locale.ROOT)
        if (term.isEmpty()) allDevices
        else allDevices.filter { binding ->
            binding.document.title.lowercase(Locale.ROOT).contains(term) ||
                binding.document.recipientLabel.lowercase(Locale.ROOT).contains(term) ||
                binding.device.deviceLabel.lowercase(Locale.ROOT).contains(term) ||
                binding.device.keyFingerprint.lowercase(Locale.ROOT).contains(term) ||
                binding.device.deviceId.lowercase(Locale.ROOT).contains(term)
        }
    }
    val selectedBinding = allDevices.firstOrNull { it.key == selectedBindingKey }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(
                horizontal = FolioExperienceSpace.CompactPageGutter,
                vertical = FolioExperienceSpace.Lg,
            ),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        FolioExperienceSectionHeading(
            title = "Devices",
            supportingText = "Device bindings returned by the Owner document records.",
            trailing = {
                IconButton(
                    onClick = viewModel::refreshDocuments,
                    enabled = !state.isLoadingDocuments && !state.isBusy,
                    modifier = Modifier.size(FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    if (state.isLoadingDocuments) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh devices")
                    }
                }
            },
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Search devices and documents") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
        )

        when {
            state.isLoadingDocuments && state.documents.isEmpty() -> {
                FolioExperienceLoadingPanel("Loading bound devices")
            }
            !state.hasLoadedDocuments && state.documents.isEmpty() -> {
                FolioExperienceLoadingPanel(
                    "Preparing device list",
                    "Waiting for the Owner document records.",
                )
            }
            allDevices.isEmpty() && !state.documentsLoadError.isNullOrBlank() -> {
                FolioExperienceErrorPanel(
                    title = "Bound devices could not be loaded",
                    detail = state.documentsLoadError ?: "The vault did not return its device records.",
                    retryLabel = "Retry",
                    onRetry = viewModel::refreshDocuments,
                )
            }
            allDevices.isEmpty() -> {
                FolioExperienceEmptyPanel(
                    title = "No devices bound",
                    detail = "A device appears after its one-time activation code is accepted by the server.",
                )
            }
            filtered.isEmpty() -> {
                FolioExperienceEmptyPanel(
                    title = "No matching devices",
                    detail = "Try a device label, recipient name, fingerprint or document title.",
                )
            }
            else -> {
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val expanded = !hasSeparatingFold && maxWidth >= 720.dp && maxHeight >= 640.dp
                    if (expanded) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
                        ) {
                            FolioOwnerDevicesSaveablePane(paneStateHolder, "owner:devices:list") {
                                FolioOwnerDeviceListPane(
                                    bindings = filtered,
                                    selectedKey = selectedBindingKey,
                                    onSelect = { selectedBindingKey = it.key },
                                    modifier = Modifier.weight(0.92f).fillMaxHeight(),
                                )
                            }
                            if (selectedBinding != null) {
                                FolioOwnerDevicesSaveablePane(
                                    paneStateHolder,
                                    "owner:devices:detail:" + selectedBinding.device.deviceId,
                                ) {
                                    FolioOwnerDeviceDetailPane(
                                        binding = selectedBinding,
                                        busy = state.isBusy,
                                        policyBusy = state.isChatBusy,
                                        onRevoke = { pendingRevoke = selectedBinding.device.deviceId },
                                        onResetPolicy = {
                                            pendingPolicyReset = selectedBinding.device.deviceId
                                        },
                                        onDocumentBan = { pendingDocumentBan = selectedBinding.device.deviceId },
                                        onGlobalBan = { pendingGlobalBan = selectedBinding.device.deviceId },
                                        modifier = Modifier.weight(1.08f).fillMaxHeight(),
                                    )
                                }
                            } else {
                                FolioG3ContentSurface(
                                    modifier = Modifier.weight(1.08f).fillMaxHeight(),
                                ) {
                                    FolioExperienceEmptyPanel(
                                        title = "Select a device",
                                        detail = "Choose a binding to inspect its key, activity timestamps and access controls.",
                                    )
                                }
                            }
                        }
                    } else if (selectedBinding != null) {
                        FolioOwnerDevicesSaveablePane(
                            paneStateHolder,
                            "owner:devices:detail:" + selectedBinding.device.deviceId,
                        ) {
                            FolioOwnerDeviceDetailPane(
                                binding = selectedBinding,
                                busy = state.isBusy,
                                policyBusy = state.isChatBusy,
                                onBack = { selectedBindingKey = null },
                                onRevoke = { pendingRevoke = selectedBinding.device.deviceId },
                                onResetPolicy = {
                                    pendingPolicyReset = selectedBinding.device.deviceId
                                },
                                onDocumentBan = { pendingDocumentBan = selectedBinding.device.deviceId },
                                onGlobalBan = { pendingGlobalBan = selectedBinding.device.deviceId },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        FolioOwnerDevicesSaveablePane(paneStateHolder, "owner:devices:list") {
                            FolioOwnerDeviceListPane(
                                bindings = filtered,
                                selectedKey = selectedBindingKey,
                                onSelect = { selectedBindingKey = it.key },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }

        if (!state.documentsLoadError.isNullOrBlank() && state.documents.isNotEmpty()) {
            FolioExperienceMessage(
                "Showing the last successfully loaded device records. " + state.documentsLoadError,
                FolioExperienceMessageKind.WARNING,
            )
        }
        if (!state.errorBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.errorBanner, FolioExperienceMessageKind.ERROR)
        }
        if (!state.statusBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.statusBanner, FolioExperienceMessageKind.SUCCESS)
        }
        if (showPolicyFeedback && !state.chatError.isNullOrBlank()) {
            FolioExperienceMessage(state.chatError, FolioExperienceMessageKind.ERROR)
        }
        if (showPolicyFeedback && !state.chatStatus.isNullOrBlank()) {
            FolioExperienceMessage(state.chatStatus, FolioExperienceMessageKind.SUCCESS)
        }
    }

    val pendingRevokeDevice = allDevices.firstOrNull {
        it.device.deviceId == pendingRevoke
    }?.device
    val retryingCleanup = pendingRevokeDevice?.isRevoked == true

    if (pendingRevoke != null) {
        FolioExperienceConfirmDialog(
            title = if (retryingCleanup) "Retry secure cleanup?" else "Revoke device access?",
            body = if (retryingCleanup) {
                "This device is already revoked. Retrying only deletes any remaining encrypted prepared pages; it does not change or restore access."
            } else {
                "The selected device will no longer be authorized for its bound document. This is a server-side revocation."
            },
            confirmLabel = if (retryingCleanup) "Retry cleanup" else "Revoke device",
            destructive = !retryingCleanup,
            busy = state.isBusy,
            onDismiss = { if (!state.isBusy) pendingRevoke = null },
            onConfirm = {
                val deviceId = pendingRevoke
                pendingRevoke = null
                if (deviceId != null) viewModel.revokeDevice(deviceId)
            },
        )
    }

    val pendingDocumentBanDevice = allDevices.firstOrNull {
        it.device.deviceId == pendingDocumentBan
    }?.device
    if (pendingDocumentBanDevice != null) {
        FolioExperienceConfirmDialog(
            title = if (pendingDocumentBanDevice.isDocumentBanned) "Remove document ban?" else "Ban this recipient for this document?",
            body = if (pendingDocumentBanDevice.isDocumentBanned) {
                "The recipient's grant ban for this one PDF will be removed. Any separate device-wide ban or revocation remains in force."
            } else {
                "The recipient will lose access to this PDF only, including metadata, preparation, pages and renewal. Other document grants remain unaffected."
            },
            confirmLabel = if (pendingDocumentBanDevice.isDocumentBanned) "Remove document ban" else "Ban this document grant",
            destructive = !pendingDocumentBanDevice.isDocumentBanned,
            busy = state.isBusy,
            onDismiss = { if (!state.isBusy) pendingDocumentBan = null },
            onConfirm = {
                val id = pendingDocumentBanDevice.deviceId
                val banned = !pendingDocumentBanDevice.isDocumentBanned
                pendingDocumentBan = null
                viewModel.setDocumentGrantBanned(id, banned)
            },
        )
    }

    val pendingGlobalBanDevice = allDevices.firstOrNull {
        it.device.deviceId == pendingGlobalBan
    }?.device
    if (pendingGlobalBanDevice != null) {
        FolioExperienceConfirmDialog(
            title = if (pendingGlobalBanDevice.isGlobalDeviceBanned) "Remove global device ban?" else "Ban this device across FolioVault?",
            body = if (pendingGlobalBanDevice.isGlobalDeviceBanned) {
                "The global policy block will be removed, but every grant revoked by the ban stays revoked. The Owner must issue a fresh one-time code for a new device-key registration; old tokens and grants will not return."
            } else {
                "Every FolioVault account and protected route using this registered device key will be denied, including activation and token renewal. Replacing app data or its key may create a different identity; this is not an immutable hardware identifier."
            },
            confirmLabel = if (pendingGlobalBanDevice.isGlobalDeviceBanned) "Remove global ban" else "Ban device globally",
            destructive = !pendingGlobalBanDevice.isGlobalDeviceBanned,
            busy = state.isBusy,
            onDismiss = { if (!state.isBusy) pendingGlobalBan = null },
            onConfirm = {
                val id = pendingGlobalBanDevice.deviceId
                val banned = !pendingGlobalBanDevice.isGlobalDeviceBanned
                pendingGlobalBan = null
                viewModel.setGlobalDeviceBanned(id, banned)
            },
        )
    }

    if (pendingPolicyReset != null) {
        FolioExperienceConfirmDialog(
            title = "Reset messaging policy?",
            body = "This clears messaging warning counters and any messaging ban associated with this device's cryptographic key. It does not restore a revoked device grant, re-enable a disabled document, or change protected-document access.",
            confirmLabel = "Reset messaging policy",
            destructive = false,
            busy = state.isChatBusy,
            onDismiss = { if (!state.isChatBusy) pendingPolicyReset = null },
            onConfirm = {
                val deviceId = pendingPolicyReset
                pendingPolicyReset = null
                showPolicyFeedback = true
                if (deviceId != null) viewModel.resetDeviceChatPolicy(deviceId)
            },
        )
    }
}

@Composable
private fun FolioOwnerDeviceListPane(
    bindings: List<FolioOwnerDeviceBinding>,
    selectedKey: String?,
    onSelect: (FolioOwnerDeviceBinding) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Xs),
    ) {
        items(bindings, key = { it.key }) { binding ->
            val device = binding.device
            FolioG3ContentSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClick = { onSelect(binding) },
                    )
                    .semantics { selected = binding.key == selectedKey },
                contentPadding = PaddingValues(FolioExperienceSpace.Md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                ) {
                    Icon(
                        Icons.Outlined.Devices,
                        contentDescription = null,
                        tint = FolioExperienceColors.BlueCoreDeep,
                        modifier = Modifier.size(28.dp),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(device.deviceLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            binding.document.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioExperienceColors.InkSecondary,
                        )
                        Text(
                            binding.document.recipientLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioExperienceColors.InkTertiary,
                        )
                    }
                    Text(
                        if (device.isRevoked) "Revoked" else "Active",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (device.isRevoked) {
                            FolioExperienceColors.Warning
                        } else {
                            FolioExperienceColors.Success
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FolioOwnerDeviceDetailPane(
    binding: FolioOwnerDeviceBinding,
    busy: Boolean,
    policyBusy: Boolean,
    onBack: (() -> Unit)? = null,
    onRevoke: () -> Unit,
    onResetPolicy: () -> Unit,
    onDocumentBan: () -> Unit,
    onGlobalBan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val device = binding.device
    val securityLevel = KeySecurityLevel.fromApi(device.keySecurityLevel)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        if (onBack != null) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                Text("Back to devices")
            }
        }
        FolioG3ContentSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
            ) {
                Icon(
                    Icons.Outlined.Devices,
                    contentDescription = null,
                    tint = FolioExperienceColors.BlueCoreDeep,
                    modifier = Modifier.size(34.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(device.deviceLabel, style = MaterialTheme.typography.titleLarge)
                    Text(binding.document.title, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    if (device.isRevoked) "Revoked" else "Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (device.isRevoked) {
                        FolioExperienceColors.Warning
                    } else {
                        FolioExperienceColors.Success
                    },
                )
            }
            DeviceDetailLine("Recipient", binding.document.recipientLabel)
            DeviceDetailLine("Activation reference", device.activationRef)
            DeviceDetailLine("Key security", securityLevel.displayLabel)
            DeviceDetailLine("Key algorithm", device.keyAlgorithm)
            DeviceDetailLine("Key fingerprint", device.keyFingerprint)
            DeviceDetailLine("Created", formatFolioTimestamp(device.createdAt))
            if (device.lastSeenAt != null) DeviceDetailLine("Last seen", formatFolioTimestamp(device.lastSeenAt))
            if (device.revokedAt != null) DeviceDetailLine("Revoked at", formatFolioTimestamp(device.revokedAt))
        }
        FolioG3ContentSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
        ) {
            Text("Access controls", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(
                onClick = onResetPolicy,
                enabled = !policyBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text(if (policyBusy) "Resetting messaging policy…" else "Reset messaging policy")
            }
            OutlinedButton(
                onClick = onDocumentBan,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text(if (device.isDocumentBanned) "Remove document-specific ban" else "Ban recipient for this PDF")
            }
            OutlinedButton(
                onClick = onGlobalBan,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text(if (device.isGlobalDeviceBanned) "Remove global device ban" else "Ban device across FolioVault")
            }
            Button(
                onClick = onRevoke,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text(if (device.isRevoked) "Retry secure cleanup" else "Revoke device access")
            }
            if (device.isRevoked) {
                Text(
                    "Access remains revoked. Retry secure cleanup if the previous revocation reported that encrypted prepared pages could not be deleted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
        }
    }
}

@Composable
private fun DeviceDetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = FolioExperienceColors.InkSecondary,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = FolioExperienceColors.InkPrimary,
        )
    }
}
