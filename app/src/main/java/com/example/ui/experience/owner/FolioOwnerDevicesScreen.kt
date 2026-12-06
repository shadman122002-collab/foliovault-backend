package com.example.ui.experience.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
fun FolioOwnerDevicesScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var pendingRevoke by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPolicyReset by rememberSaveable { mutableStateOf<String?>(null) }
    var showPolicyFeedback by rememberSaveable { mutableStateOf(false) }
    val allDevices = remember(state.documents) {
        state.documents.flatMap { document ->
            document.boundDevices.map { device -> document to device }
        }
    }
    val filtered = remember(allDevices, query) {
        val term = query.trim().lowercase(Locale.ROOT)
        if (term.isEmpty()) allDevices
        else allDevices.filter { (document, device) ->
            document.title.lowercase(Locale.ROOT).contains(term) ||
                device.deviceLabel.lowercase(Locale.ROOT).contains(term) ||
                device.keyFingerprint.lowercase(Locale.ROOT).contains(term) ||
                device.deviceId.lowercase(Locale.ROOT).contains(term)
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(
            horizontal = FolioExperienceSpace.CompactPageGutter,
            vertical = FolioExperienceSpace.Lg,
        ),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        FolioExperienceSectionHeading(
            title = "Devices",
            supportingText = "Device bindings returned by the Owner document records.",
            trailing = {
                androidx.compose.material3.IconButton(
                    onClick = viewModel::refreshDocuments,
                    enabled = !state.isLoadingDocuments && !state.isBusy,
                ) {
                    androidx.compose.material3.Icon(Icons.Outlined.Refresh, contentDescription = "Refresh devices")
                }
            },
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Search devices") },
            leadingIcon = { androidx.compose.material3.Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
        )

        when {
            state.isLoadingDocuments && state.documents.isEmpty() -> FolioExperienceLoadingPanel("Loading bound devices")
            !state.hasLoadedDocuments && state.documents.isEmpty() -> FolioExperienceLoadingPanel(
                "Preparing device list",
                "Waiting for the Owner document records.",
            )
            allDevices.isEmpty() && !state.documentsLoadError.isNullOrBlank() ->
                FolioExperienceErrorPanel(
                    title = "Bound devices could not be loaded",
                    detail = state.documentsLoadError ?: "The vault did not return its device records.",
                    retryLabel = "Retry",
                    onRetry = viewModel::refreshDocuments,
                )
            allDevices.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No devices bound",
                detail = "A device appears after its one-time activation code is accepted by the server.",
            )
            filtered.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No matching devices",
                detail = "Try a device label, fingerprint or document title.",
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = FolioExperienceSpace.Lg),
                verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
            ) {
                items(filtered, key = { (_, device) -> device.deviceId }) { (document, device) ->
                    FolioOwnerDeviceSummaryCard(
                        document = document,
                        device = device,
                        busy = state.isBusy || state.isChatBusy,
                        policyBusy = state.isBusy || state.isChatBusy,
                        onRevoke = { pendingRevoke = device.deviceId },
                        onResetPolicy = { pendingPolicyReset = device.deviceId },
                    )
                }
            }
        }

        if (!state.documentsLoadError.isNullOrBlank()) {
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

    if (pendingRevoke != null) {
        FolioExperienceConfirmDialog(
            title = "Revoke device access?",
            body = "The selected device will no longer be authorized for its bound document. This is a server-side revocation.",
            confirmLabel = "Revoke device",
            destructive = true,
            busy = state.isBusy,
            onDismiss = { if (!state.isBusy) pendingRevoke = null },
            onConfirm = {
                val deviceId = pendingRevoke
                pendingRevoke = null
                if (deviceId != null) viewModel.revokeDevice(deviceId)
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
private fun FolioOwnerDeviceSummaryCard(
    document: OwnerDocumentItemDto,
    device: DeviceSummaryDto,
    busy: Boolean,
    policyBusy: Boolean,
    onRevoke: () -> Unit,
    onResetPolicy: () -> Unit,
) {
    val securityLevel = KeySecurityLevel.fromApi(device.keySecurityLevel)
    FolioG3ContentSurface(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(
                Icons.Outlined.Devices,
                contentDescription = null,
                tint = FolioExperienceColors.BlueCoreDeep,
            )
            Spacer(Modifier.size(FolioExperienceSpace.Sm))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(device.deviceLabel, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                Text(document.title, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
            }
            Text(
                if (device.isRevoked) "Revoked" else "Active",
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                color = if (device.isRevoked) FolioExperienceColors.Warning else FolioExperienceColors.Success,
            )
        }
        DeviceDetailLine("Key security", securityLevel.displayLabel)
        DeviceDetailLine("Key algorithm", device.keyAlgorithm)
        DeviceDetailLine("Fingerprint", device.keyFingerprint)
        DeviceDetailLine("Created", device.createdAt)
        if (device.lastSeenAt != null) DeviceDetailLine("Last seen", device.lastSeenAt)
        if (device.revokedAt != null) DeviceDetailLine("Revoked at", device.revokedAt)
        OutlinedButton(
            onClick = onResetPolicy,
            enabled = !policyBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
        ) {
            Text(if (policyBusy) "Resetting messaging policy…" else "Reset messaging policy")
        }
        if (!device.isRevoked) {
            OutlinedButton(
                onClick = onRevoke,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Revoke device")
            }
        }
    }
}

@Composable
private fun DeviceDetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = FolioExperienceColors.InkSecondary)
        Text(value, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = FolioExperienceColors.InkPrimary)
    }
}
