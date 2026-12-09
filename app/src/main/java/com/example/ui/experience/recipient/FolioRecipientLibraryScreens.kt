package com.example.ui.experience.recipient

import com.example.ui.experience.shared.formatFolioTimestamp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceConfirmDialog
import com.example.ui.experience.shared.FolioExperienceContentGroup
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceErrorPanel
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.BoundGrantState
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import java.time.Instant
import java.util.Locale

@Composable
fun FolioRecipientHomeScreen(
    state: RecipientUiState,
    onSelectGrant: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onRetryLocalAccess: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenProfile: () -> Unit,
    onAddDocument: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grants = (state.screenState as? RecipientScreenState.BoundVault)?.grants

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Lg),
    ) {
        FolioExperienceSectionHeading(
            title = "My folder",
            supportingText = "Protected PDFs assigned to this device, each with its own server-authorized grant.",
        )

        when {
            state.screenState == RecipientScreenState.Bootstrapping -> FolioExperienceLoadingPanel(
                title = "Checking this device",
                detail = "Verifying encrypted local grants and session availability.",
            )
            state.screenState is RecipientScreenState.BootstrapFailed -> FolioExperienceErrorPanel(
                title = "Local access could not be loaded",
                detail = state.screenState.reason,
                retryLabel = "Retry",
                onRetry = onRetryLocalAccess,
            )
            state.screenState == RecipientScreenState.NeedsActivation -> FolioExperienceEmptyPanel(
                title = "No documents connected",
                detail = "A protected PDF appears after the Owner's one-time activation code is accepted.",
                actionLabel = "Add document",
                onAction = onAddDocument,
                actionEnabled = !state.isBusy,
            )
            state.screenState is RecipientScreenState.Revoked -> FolioExperienceEmptyPanel(
                title = "Document access revoked",
                detail = state.screenState.reason,
                actionLabel = "Add another document",
                onAction = onAddDocument,
                actionEnabled = !state.isBusy,
            )
            state.screenState is RecipientScreenState.Disabled -> FolioExperienceEmptyPanel(
                title = "Document access disabled",
                detail = state.screenState.reason,
                actionLabel = "Add another document",
                onAction = onAddDocument,
                actionEnabled = !state.isBusy,
            )
            grants == null -> FolioExperienceErrorPanel(
                title = "Recipient grants are unavailable",
                detail = state.errorBanner ?: "The encrypted grant list could not be read.",
                retryLabel = "Retry local access",
                onRetry = onRetryLocalAccess,
            )
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
                    RecipientMetricSurface(
                        label = "Documents",
                        value = grants.bindings.size.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    RecipientMetricSurface(
                        label = "Access needs attention",
                        value = grants.accessIssues.size.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }

                FolioExperienceContentGroup(
                    title = "Protected files",
                    supportingText = "Each PDF stays separate and is bound to this device's Keystore key.",
                ) {
                    if (grants.bindings.isEmpty()) {
                        FolioExperienceEmptyPanel(
                            title = "No documents shared yet",
                            detail = "Ask the Owner for a one-time activation code.",
                            actionLabel = "Add a document",
                            onAction = onAddDocument,
                            actionEnabled = !state.isBusy,
                        )
                    } else {
                        grants.bindings.take(4).forEach { binding ->
                            FolioRecipientGrantRow(
                                binding = binding,
                                grants = grants,
                                onClick = { onSelectGrant(binding.deviceId) },
                            )
                        }
                        TextButton(onClick = onOpenLibrary) {
                            Text("Open My folder")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
                    OutlinedButton(
                        onClick = onOpenChat,
                        enabled = !state.isBusy && !state.isChatBusy,
                        modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
                        Spacer(Modifier.size(FolioExperienceSpace.Xs))
                        Text("Messages")
                    }
                    OutlinedButton(
                        onClick = onOpenProfile,
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Icon(Icons.Outlined.PersonOutline, contentDescription = null)
                        Spacer(Modifier.size(FolioExperienceSpace.Xs))
                        Text("This device")
                    }
                }
                Button(
                    onClick = onAddDocument,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Text("Add another document")
                }
            }
        }

        if (!state.errorBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.errorBanner, FolioExperienceMessageKind.ERROR)
        }
        if (!state.statusBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.statusBanner, FolioExperienceMessageKind.SUCCESS)
        }
    }
}

@Composable
private fun RecipientMetricSurface(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    FolioG3ContentSurface(modifier = modifier, contentPadding = PaddingValues(FolioExperienceSpace.Md)) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = FolioExperienceColors.InkPrimary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
    }
}

@Composable
fun FolioRecipientLibraryScreen(
    state: RecipientUiState,
    selectedDeviceId: String?,
    onSelectGrant: (String) -> Unit,
    onAddDocument: () -> Unit,
    onRetryLocalAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grants = (state.screenState as? RecipientScreenState.BoundVault)?.grants
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(grants, query) {
        val term = query.trim().lowercase(Locale.ROOT)
        val bindings = grants?.bindings.orEmpty()
        if (term.isEmpty()) bindings
        else bindings.filter { grant ->
            grant.documentTitle.lowercase(Locale.ROOT).contains(term) ||
                grant.recipientLabel.lowercase(Locale.ROOT).contains(term) ||
                grant.ownerNote.lowercase(Locale.ROOT).contains(term) ||
                grant.activationRef.lowercase(Locale.ROOT).contains(term)
        }
    }
    val selectionIsVisible = filtered.any { it.deviceId == selectedDeviceId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        FolioExperienceSectionHeading(
            title = "My folder",
            supportingText = "Search the protected PDFs assigned to this device. Each file is a separate grant.",
        )
        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Md),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = FolioExperienceColors.BlueCoreDeep,
                    modifier = Modifier.size(34.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "RECIPIENT FOLDER",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioExperienceColors.BlueCoreDeep,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        (grants?.bindings?.size?.toString() ?: "—") + " protected documents",
                        style = MaterialTheme.typography.titleLarge,
                        color = FolioExperienceColors.InkPrimary,
                    )
                    Text(
                        "Encrypted local grant records; protected source PDFs are not exposed to the device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioExperienceColors.InkSecondary,
                    )
                }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search documents") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        )
        when {
            state.screenState == RecipientScreenState.Bootstrapping -> FolioExperienceLoadingPanel(
                title = "Loading your folder",
                detail = "Reading encrypted grant records stored for this device.",
            )
            state.screenState is RecipientScreenState.BootstrapFailed -> FolioExperienceErrorPanel(
                title = "Recipient grants are unavailable",
                detail = state.screenState.reason,
                retryLabel = "Retry local access",
                onRetry = onRetryLocalAccess,
            )
            state.screenState == RecipientScreenState.NeedsActivation -> FolioExperienceEmptyPanel(
                title = "Your folder is empty",
                detail = "A protected PDF appears after a valid one-time activation is accepted.",
                actionLabel = "Add document",
                onAction = onAddDocument,
                actionEnabled = !state.isBusy,
            )
            state.screenState is RecipientScreenState.Revoked -> FolioExperienceEmptyPanel(
                title = "Document access revoked",
                detail = state.screenState.reason,
            )
            state.screenState is RecipientScreenState.Disabled -> FolioExperienceEmptyPanel(
                title = "Document access disabled",
                detail = state.screenState.reason,
            )
            grants == null -> FolioExperienceErrorPanel(
                title = "Recipient grants are unavailable",
                detail = state.errorBanner ?: "The encrypted grant list could not be read.",
                retryLabel = "Retry local access",
                onRetry = onRetryLocalAccess,
            )
            grants.bindings.isEmpty() -> FolioExperienceEmptyPanel(
                title = "Your folder is empty",
                detail = "A document appears after a valid one-time activation is accepted.",
                actionLabel = "Add document",
                onAction = onAddDocument,
            )
            filtered.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No matching documents",
                detail = "Try another title, recipient label or activation reference.",
            )
            else -> {
                if (selectedDeviceId != null && !selectionIsVisible) {
                    FolioExperienceMessage(
                        "The selected grant is outside the current search results. Select a visible document to open its details.",
                        FolioExperienceMessageKind.INFO,
                    )
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 256.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = FolioExperienceSpace.Lg),
                    horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                    verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                ) {
                    items(filtered, key = { it.deviceId }) { binding ->
                        FolioRecipientGrantRow(
                            binding = binding,
                            grants = grants,
                            selected = binding.deviceId == selectedDeviceId,
                            onClick = { onSelectGrant(binding.deviceId) },
                        )
                    }
                }
            }
        }
        if (state.isBusy) {
            FolioExperienceMessage("Updating this device's local access…", FolioExperienceMessageKind.INFO)
        }
        if (!state.errorBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.errorBanner, FolioExperienceMessageKind.ERROR)
        }
        if (!state.statusBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.statusBanner, FolioExperienceMessageKind.SUCCESS)
        }
        if (
            grants?.bindings?.isNotEmpty() == true ||
            state.screenState is RecipientScreenState.Revoked ||
            state.screenState is RecipientScreenState.Disabled
        ) {
            OutlinedButton(
                onClick = onAddDocument,
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Add another document")
            }
        }
    }
}

@Composable
fun FolioRecipientGrantDetailScreen(
    binding: PersistedDeviceBinding,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmUnlink by rememberSaveable(binding.deviceId) { mutableStateOf(false) }
    val grants = (state.screenState as? RecipientScreenState.BoundVault)?.grants
    val activeToken = grants?.activeTokenDeviceIds?.contains(binding.deviceId) == true
    val expiry = grants?.tokenExpiresAtEpochSec?.get(binding.deviceId) ?: 0L
    val accessIssue = grants?.accessIssues?.get(binding.deviceId)
    val securityLevel = KeySecurityLevel.fromApi(binding.keySecurityLevel)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Lg),
    ) {
        TextButton(onClick = onBack) { Text("Back to My folder") }
        FolioExperienceSectionHeading(
            title = binding.documentTitle,
            supportingText = binding.recipientLabel,
        )

        FolioG3ContentSurface(Modifier.fillMaxWidth()) {
            Text("Document details", style = MaterialTheme.typography.titleLarge)
            RecipientDetailLine("Pages", binding.pageCount.toString())
            RecipientDetailLine("Owner note", binding.ownerNote.ifBlank { "No note supplied" })
            RecipientDetailLine("Activation reference", binding.activationRef)
            RecipientDetailLine("Keystore security level", securityLevel.displayLabel)
            RecipientDetailLine("Key fingerprint", binding.keyFingerprint)
        }

        FolioG3ContentSurface(Modifier.fillMaxWidth()) {
            Text("Access on this device", style = MaterialTheme.typography.titleLarge)
            RecipientDetailLine("Server", binding.serverUrl)
            RecipientDetailLine("Device grant", binding.deviceId)
            RecipientDetailLine("Session token", if (activeToken) "Available in memory for this app session" else "Not currently held in memory")
            if (expiry > 0L) {
                RecipientDetailLine("Token expiry", formatFolioTimestamp(Instant.ofEpochSecond(expiry).toString()))
            }
            if (!accessIssue.isNullOrBlank()) {
                FolioExperienceMessage(accessIssue, FolioExperienceMessageKind.WARNING)
            }
        }

        Button(
            onClick = {
                viewModel.openProtectedDocument(binding)
            },
            enabled = !state.isBusy && activeToken,
            modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
        ) {
            Text(if (state.isBusy) "Checking document access…" else "Read protected document")
        }
        OutlinedButton(
            onClick = { viewModel.renewTokenManually(binding) },
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null)
            Spacer(Modifier.size(FolioExperienceSpace.Xs))
            Text("Renew access")
        }
        Text(
            "Each device receives a 24-hour access window. After it expires, select Renew access to send a request to the Owner. Check Activity for the decision; once approved, select Renew access again to exchange for a fresh device token.",
            style = MaterialTheme.typography.bodySmall,
            color = FolioExperienceColors.InkSecondary,
        )
        OutlinedButton(
            onClick = onOpenChat,
            enabled = !state.isChatBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
        ) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
            Spacer(Modifier.size(FolioExperienceSpace.Xs))
            Text("Message Owner")
        }
        OutlinedButton(
            onClick = { confirmUnlink = true },
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
        ) {
            Text("Remove this device grant")
        }

        if (!state.errorBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.errorBanner, FolioExperienceMessageKind.ERROR)
        }
        if (!state.statusBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.statusBanner, FolioExperienceMessageKind.SUCCESS)
        }
    }

    if (confirmUnlink) {
        FolioExperienceConfirmDialog(
            title = "Remove this local grant?",
            body = "This removes the encrypted grant record and its in-memory access token from this device. It does not revoke the Owner-side server binding.",
            confirmLabel = "Remove local grant",
            destructive = true,
            busy = state.isBusy,
            onDismiss = { confirmUnlink = false },
            onConfirm = {
                confirmUnlink = false
                viewModel.unlinkDevice(binding)
            },
        )
    }
}

@Composable
fun FolioRecipientDeviceProfileScreen(
    state: RecipientUiState,
    onAddDocument: () -> Unit,
    onRetryLocalAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grants = (state.screenState as? RecipientScreenState.BoundVault)?.grants
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Lg),
    ) {
        FolioExperienceSectionHeading(
            title = "This device",
            supportingText = "Local device bindings and security information. This is not a cloud-synced profile.",
        )
        if (grants == null) {
            FolioExperienceErrorPanel(
                title = "Local device profile unavailable",
                detail = state.errorBanner ?: "Retry local bootstrap to load this device's grants.",
                retryLabel = "Retry local access",
                onRetry = onRetryLocalAccess,
            )
        } else {
            FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                RecipientDetailLine("Bound documents", grants.bindings.size.toString())
                RecipientDetailLine("RAM token entries", grants.activeTokenDeviceIds.size.toString())
                RecipientDetailLine("Access issues", grants.accessIssues.size.toString())
            }
            grants.bindings.forEach { binding ->
                FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
                        Spacer(Modifier.size(FolioExperienceSpace.Sm))
                        Column(Modifier.weight(1f)) {
                            Text(binding.documentTitle, style = MaterialTheme.typography.titleMedium)
                            Text(binding.recipientLabel, style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
                        }
                    }
                    RecipientDetailLine("Key security", KeySecurityLevel.fromApi(binding.keySecurityLevel).displayLabel)
                    RecipientDetailLine("Fingerprint", binding.keyFingerprint)
                    RecipientDetailLine("Activation reference", binding.activationRef)
                }
            }
            Button(
                onClick = onAddDocument,
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Add another document")
            }
        }
    }
}

@Composable
private fun FolioRecipientGrantRow(
    binding: PersistedDeviceBinding,
    grants: BoundGrantState,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val active = binding.deviceId in grants.activeTokenDeviceIds
    val issue = grants.accessIssues[binding.deviceId]
    FolioG3ContentSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected },
        contentPadding = PaddingValues(FolioExperienceSpace.Md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
        ) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(binding.documentTitle, style = MaterialTheme.typography.titleMedium)
                Text(binding.recipientLabel, style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
                Text(binding.pageCount.toString() + " pages", style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
            }
            if (selected) {
                Text("Selected", style = MaterialTheme.typography.labelSmall, color = FolioExperienceColors.BlueCoreDeep)
            }
            Text(
                when {
                    !issue.isNullOrBlank() -> "Attention"
                    active -> "Ready"
                    else -> "Renew"
                },
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    !issue.isNullOrBlank() -> FolioExperienceColors.Warning
                    active -> FolioExperienceColors.Success
                    else -> FolioExperienceColors.InkSecondary
                },
            )
        }
    }
}

@Composable
private fun RecipientDetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = FolioExperienceColors.InkSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = FolioExperienceColors.InkPrimary)
    }
}
