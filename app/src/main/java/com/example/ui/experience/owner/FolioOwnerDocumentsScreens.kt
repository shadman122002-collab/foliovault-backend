package com.example.ui.experience.owner

import com.example.ui.experience.shared.formatFolioTimestamp

import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.experience.design.FolioExperienceCorners
import com.example.ui.experience.design.FolioExperienceElevation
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeviceSummaryDto
import com.example.data.OwnerDocumentItemDto
import com.example.security.KeySecurityLevel
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceConfirmDialog
import com.example.ui.experience.shared.FolioExperienceContentGroup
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
fun FolioOwnerOverviewScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onOpenDocuments: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onOpenDevices: () -> Unit,
    onOpenChat: () -> Unit,
    onUpload: () -> Unit,
    onOpenActivity: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val metricsPending = state.documents.isEmpty() && !state.hasLoadedDocuments
    val metricsFailed = state.documents.isEmpty() && !state.documentsLoadError.isNullOrBlank()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = FolioExperienceSpace.CompactPageGutter,
                vertical = FolioExperienceSpace.Lg,
            ),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Lg),
    ) {
        FolioExperienceSectionHeading(
            title = "Your vault",
            supportingText = "Documents and devices managed by this Owner session.",
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Xxs)) {
                    IconButton(
                        onClick = onOpenActivity,
                        enabled = !state.isBusy,
                        modifier = Modifier.size(FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Icon(
                            Icons.Outlined.NotificationsNone,
                            contentDescription = "Open Owner activity and approvals",
                        )
                    }
                    IconButton(
                        onClick = viewModel::refreshDocuments,
                        enabled = !state.isBusy,
                        modifier = Modifier.size(FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        if (state.isLoadingDocuments) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh documents")
                        }
                    }
                }
            },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
            OwnerMetricSurface(
                label = "Documents",
                value = when {
                    metricsPending -> "…"
                    metricsFailed -> "—"
                    else -> state.documents.size.toString()
                },
                icon = Icons.Outlined.Description,
                modifier = Modifier.weight(1f),
            )
            OwnerMetricSurface(
                label = "Device bindings",
                value = when {
                    metricsPending -> "…"
                    metricsFailed -> "—"
                    else -> state.documents.sumOf { it.boundDevices.size }.toString()
                },
                icon = Icons.Outlined.Devices,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
            OwnerMetricSurface(
                label = "Recipients",
                value = when {
                    metricsPending -> "…"
                    metricsFailed -> "—"
                    else -> state.documents.map { it.recipientLabel.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .size
                        .toString()
                },
                icon = Icons.Outlined.PersonOutline,
                modifier = Modifier.weight(1f),
            )
            OwnerMetricSurface(
                label = "Stored PDF data",
                value = when {
                    metricsPending -> "…"
                    metricsFailed -> "—"
                    else -> formatOwnerFileSize(state.documents.sumOf { it.fileSizeBytes.toLong() })
                },
                icon = Icons.Outlined.Description,
                modifier = Modifier.weight(1f),
            )
        }

        FolioExperienceContentGroup(
            title = "Recent documents",
            supportingText = "Only records returned by the Owner documents endpoint appear here.",
        ) {
            when {
                state.isLoadingDocuments && state.documents.isEmpty() -> FolioExperienceLoadingPanel(
                    title = "Loading documents",
                    detail = "Retrieving the documents in this vault.",
                )
                !state.hasLoadedDocuments && state.documents.isEmpty() -> FolioExperienceLoadingPanel(
                    title = "Preparing the vault",
                    detail = "The initial document request has not completed.",
                )
                state.documents.isEmpty() && !state.documentsLoadError.isNullOrBlank() ->
                    FolioExperienceErrorPanel(
                        title = "Documents could not be loaded",
                        detail = state.documentsLoadError ?: "The vault did not return a document list.",
                        retryLabel = "Retry",
                        onRetry = viewModel::refreshDocuments,
                    )
                state.documents.isEmpty() -> FolioExperienceEmptyPanel(
                    title = "No documents yet",
                    detail = "Upload a PDF to create the first protected document grant.",
                    actionLabel = "Upload a PDF",
                    onAction = onUpload,
                    actionEnabled = !state.isBusy,
                )
                else -> {
                    if (state.isLoadingDocuments) {
                        FolioExperienceMessage("Refreshing document records…", FolioExperienceMessageKind.INFO)
                    }
                    if (!state.documentsLoadError.isNullOrBlank()) {
                        FolioExperienceMessage(
                            "Showing the last successfully loaded records. " + state.documentsLoadError,
                            FolioExperienceMessageKind.WARNING,
                        )
                    }
                    state.documents.take(3).forEach { document ->
                        FolioOwnerDocumentRow(
                            document = document,
                            onClick = { onOpenDocument(document.documentId) },
                        )
                    }
                    TextButton(onClick = onOpenDocuments) {
                        Text("View all documents")
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
            OutlinedButton(
                onClick = onOpenDevices,
                modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.Devices, contentDescription = null)
                Spacer(Modifier.size(FolioExperienceSpace.Xs))
                Text("Devices")
            }
            OutlinedButton(
                onClick = onOpenChat,
                modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Messages")
            }
        }
        if (state.documents.isNotEmpty() || !state.documentsLoadError.isNullOrBlank()) {
            Button(
                onClick = onUpload,
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null)
                Spacer(Modifier.size(FolioExperienceSpace.Xs))
                Text("Upload protected PDF")
            }
        }
    }
}

@Composable
private fun OwnerMetricSurface(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    FolioG3ContentSurface(modifier = modifier, contentPadding = PaddingValues(FolioExperienceSpace.Md)) {
        Icon(icon, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
        Text(value, style = MaterialTheme.typography.headlineMedium, color = FolioExperienceColors.InkPrimary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
    }
}

@Composable
fun FolioOwnerDocumentsScreen(
    state: OwnerUiState,
    onOpenDocument: (String) -> Unit,
    onUpload: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var groupByRecipient by rememberSaveable { mutableStateOf(true) }
    var collapsedRecipientGroups by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val filtered = remember(state.documents, query) {
        val term = query.trim().lowercase(Locale.ROOT)
        if (term.isEmpty()) state.documents
        else state.documents.filter { document ->
            document.title.lowercase(Locale.ROOT).contains(term) ||
                document.recipientLabel.lowercase(Locale.ROOT).contains(term) ||
                document.ownerNote.lowercase(Locale.ROOT).contains(term)
        }
    }
    val recipientGroups = remember(filtered) {
        filtered.groupBy { document ->
            document.recipientLabel.trim().ifBlank { "No recipient label" }
        }.toSortedMap()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        FolioExperienceSectionHeading(
            title = "Documents",
            supportingText = "Search the Owner records or browse them as recipient collections.",
            trailing = {
                TextButton(onClick = onRefresh, enabled = !state.isBusy) { Text("Refresh") }
            },
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search documents") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Xs),
        ) {
            FilterChip(
                selected = !groupByRecipient,
                onClick = { groupByRecipient = false },
                label = { Text("All documents") },
                modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            )
            FilterChip(
                selected = groupByRecipient,
                onClick = { groupByRecipient = true },
                label = { Text("Recipient groups") },
                modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            )
        }
        if (groupByRecipient) {
            Text(
                "Groups are derived from each PDF's assigned recipient label; no separate server folder records are created.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioExperienceColors.InkSecondary,
            )
        }
        when {
            state.isLoadingDocuments && state.documents.isEmpty() -> FolioExperienceLoadingPanel("Loading documents")
            !state.hasLoadedDocuments && state.documents.isEmpty() -> FolioExperienceLoadingPanel(
                "Preparing document list",
                "The first Owner document request is still pending.",
            )
            state.documents.isEmpty() && !state.documentsLoadError.isNullOrBlank() ->
                FolioExperienceErrorPanel(
                    title = "Documents could not be loaded",
                    detail = state.documentsLoadError ?: "The vault did not return a document list.",
                    retryLabel = "Retry",
                    onRetry = onRefresh,
                )
            state.documents.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No documents in this vault",
                detail = "Select a PDF and create a protected document grant.",
                actionLabel = "Upload a PDF",
                onAction = onUpload,
                actionEnabled = !state.isBusy,
            )
            filtered.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No matching documents",
                detail = "Try a different title, recipient label or shared note.",
            )
            else -> {
                if (state.isLoadingDocuments) {
                    FolioExperienceMessage("Refreshing document records…", FolioExperienceMessageKind.INFO)
                }
                if (!state.documentsLoadError.isNullOrBlank()) {
                    FolioExperienceMessage(
                        "Showing the last successful document list. " + state.documentsLoadError,
                        FolioExperienceMessageKind.WARNING,
                    )
                }
                if (groupByRecipient) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = FolioExperienceSpace.Lg),
                        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                    ) {
                        recipientGroups.forEach { (recipientLabel, documents) ->
                            item(key = "recipient:$recipientLabel") {
                                val collapsed = recipientLabel in collapsedRecipientGroups
                                FolioG3ContentSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            role = Role.Button,
                                            onClick = {
                                                collapsedRecipientGroups = if (collapsed) {
                                                    collapsedRecipientGroups - recipientLabel
                                                } else {
                                                    collapsedRecipientGroups + recipientLabel
                                                }
                                            },
                                        ),
                                    contentPadding = PaddingValues(FolioExperienceSpace.Md),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
                                    ) {
                                        Icon(
                                            Icons.Outlined.FolderOpen,
                                            contentDescription = null,
                                            tint = FolioExperienceColors.BlueCoreDeep,
                                            modifier = Modifier.size(30.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                recipientLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                documents.size.toString() + " protected " +
                                                    if (documents.size == 1) "document" else "documents",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FolioExperienceColors.InkSecondary,
                                            )
                                        }
                                        Icon(
                                            if (collapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                                            contentDescription = if (collapsed) "Expand recipient folder" else "Collapse recipient folder",
                                            tint = FolioExperienceColors.BlueCoreDeep,
                                        )
                                    }
                                }
                            }
                            if (recipientLabel !in collapsedRecipientGroups) {
                                listItems(documents, key = { it.documentId }) { document ->
                                    FolioOwnerDocumentRow(
                                        document = document,
                                        onClick = { onOpenDocument(document.documentId) },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 256.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = FolioExperienceSpace.Lg),
                        horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                    ) {
                        items(filtered, key = { it.documentId }) { document ->
                            FolioOwnerDocumentRow(
                                document = document,
                                onClick = { onOpenDocument(document.documentId) },
                            )
                        }
                    }
                }
            }
        }
        if (state.documents.isNotEmpty() || !state.documentsLoadError.isNullOrBlank()) {
            Button(
                onClick = onUpload,
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null)
                Spacer(Modifier.size(FolioExperienceSpace.Xs))
                Text("Upload PDF")
            }
        }
    }
}

@Composable
fun FolioOwnerDocumentDetailScreen(
    document: OwnerDocumentItemDto,
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmDisable by rememberSaveable(document.documentId) { mutableStateOf(false) }
    var pendingDeviceRevoke by rememberSaveable(document.documentId) { mutableStateOf<String?>(null) }
    val generatedCode = state.latestGeneratedCode?.takeIf { it.documentId == document.documentId }
    val clipboardManager = LocalClipboardManager.current
    var codeCopied by remember(generatedCode?.activationRef) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Lg),
    ) {
        TextButton(onClick = onBack) {
            Text("Back to documents")
        }
        FolioExperienceSectionHeading(
            title = document.title,
            supportingText = document.recipientLabel,
        )

        FolioG3ContentSurface(Modifier.fillMaxWidth()) {
            Text("Document details", style = MaterialTheme.typography.titleLarge)
            DetailLine("Pages", document.pageCount.toString())
            DetailLine("File size", formatOwnerFileSize(document.fileSizeBytes.toLong()))
            DetailLine("Created", formatFolioTimestamp(document.createdAt))
            DetailLine("Shared note", document.ownerNote.ifBlank { "No note supplied" })
            DetailLine("Access", if (document.isEnabled) "Enabled" else "Disabled")
            DetailLine("Bound devices", document.boundDevices.size.toString())
        }

        FolioExperienceContentGroup(
            title = "Access controls",
            supportingText = "Changes are sent to the Owner API. The server remains authoritative.",
        ) {
            Button(
                onClick = { viewModel.generateActivationCode(document.documentId) },
                enabled = !state.isBusy && document.isEnabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text(if (state.isBusy) "Working…" else "Generate one-time activation code")
            }
            OutlinedButton(
                onClick = {
                    if (document.isEnabled) confirmDisable = true
                    else viewModel.toggleDocumentEnabled(document.documentId, true)
                },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text(if (document.isEnabled) "Disable document access" else "Enable document access")
            }
            if (document.latestActivation != null) {
                FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                    Text("Latest activation", style = MaterialTheme.typography.titleMedium)
                    DetailLine("Reference", document.latestActivation.activationRef)
                    DetailLine("Consumed", if (document.latestActivation.isConsumed) "Yes" else "No")
                    DetailLine("Invalidated", if (document.latestActivation.isInvalidated) "Yes" else "No")
                    DetailLine("Expires", formatFolioTimestamp(document.latestActivation.expiresAt))
                }
            }
        }

        FolioExperienceContentGroup(
            title = "Bound devices",
            supportingText = "Only devices returned by the Owner documents endpoint appear here.",
        ) {
            if (document.boundDevices.isEmpty()) {
                FolioExperienceEmptyPanel(
                    title = "No devices bound",
                    detail = "A recipient device appears after a valid one-time activation is accepted.",
                )
            } else {
                document.boundDevices.forEach { device ->
                    FolioOwnerBoundDeviceCard(
                        device = device,
                        busy = state.isBusy,
                        onRevoke = { pendingDeviceRevoke = device.deviceId },
                    )
                }
            }
        }

        if (state.isBusy) {
            FolioExperienceMessage("The vault server is processing this action…", FolioExperienceMessageKind.INFO)
        }
        if (!state.errorBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.errorBanner, FolioExperienceMessageKind.ERROR)
        }
        if (!state.statusBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.statusBanner, FolioExperienceMessageKind.SUCCESS)
        }
    }

    if (confirmDisable) {
        FolioExperienceConfirmDialog(
            title = "Disable this document?",
            body = "Recipients will no longer be able to access protected pages until access is enabled again.",
            confirmLabel = "Disable access",
            destructive = true,
            busy = state.isBusy,
            onDismiss = { confirmDisable = false },
            onConfirm = {
                confirmDisable = false
                viewModel.toggleDocumentEnabled(document.documentId, false)
            },
        )
    }

    if (pendingDeviceRevoke != null) {
        FolioExperienceConfirmDialog(
            title = "Revoke this device?",
            body = "The selected device will lose server authorization for this document. This cannot be undone from the Recipient device.",
            confirmLabel = "Revoke device",
            destructive = true,
            busy = state.isBusy,
            onDismiss = { if (!state.isBusy) pendingDeviceRevoke = null },
            onConfirm = {
                val target = pendingDeviceRevoke
                pendingDeviceRevoke = null
                if (target != null) viewModel.revokeDevice(target)
            },
        )
    }

    if (generatedCode != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissGeneratedCode,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
            containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.96f),
            titleContentColor = FolioExperienceColors.InkPrimary,
            textContentColor = FolioExperienceColors.InkSecondary,
            tonalElevation = FolioExperienceElevation.Transient,
            title = { Text("One-time activation code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
                    Text("Share this code only with the intended recipient. It is shown here once.")
                    Text(
                        generatedCode.activationCode,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    DetailLine("Reference", generatedCode.activationRef)
                    DetailLine("Expires", formatFolioTimestamp(generatedCode.expiresAt))
                }
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(generatedCode.activationCode))
                            codeCopied = true
                        },
                    ) {
                        Text(if (codeCopied) "Copied" else "Copy code")
                    }
                    TextButton(onClick = viewModel::dismissGeneratedCode) { Text("Done") }
                }
            },
        )
    }
}

@Composable
private fun FolioOwnerDocumentRow(
    document: OwnerDocumentItemDto,
    onClick: () -> Unit,
) {
    FolioG3ContentSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(FolioExperienceSpace.Md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
        ) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(document.title, style = MaterialTheme.typography.titleMedium)
                Text(document.recipientLabel, style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
                Text(
                    document.pageCount.toString() + " pages · " + document.boundDevices.size + " device(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
            Text(
                if (document.isEnabled) "Enabled" else "Disabled",
                style = MaterialTheme.typography.labelMedium,
                color = if (document.isEnabled) FolioExperienceColors.Success else FolioExperienceColors.Warning,
            )
        }
    }
}

@Composable
private fun FolioOwnerBoundDeviceCard(
    device: DeviceSummaryDto,
    busy: Boolean,
    onRevoke: () -> Unit,
) {
    val level = KeySecurityLevel.fromApi(device.keySecurityLevel)
    FolioG3ContentSurface(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Devices, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
            Spacer(Modifier.size(FolioExperienceSpace.Sm))
            Column(Modifier.weight(1f)) {
                Text(device.deviceLabel, style = MaterialTheme.typography.titleMedium)
                Text(level.displayLabel, style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
            }
            Text(if (device.isRevoked) "Revoked" else "Active", style = MaterialTheme.typography.labelMedium)
        }
        DetailLine("Fingerprint", device.keyFingerprint)
        DetailLine("Key algorithm", device.keyAlgorithm)
        DetailLine("Created", formatFolioTimestamp(device.createdAt))
        if (device.lastSeenAt != null) DetailLine("Last seen", formatFolioTimestamp(device.lastSeenAt))
        if (device.revokedAt != null) DetailLine("Revoked at", formatFolioTimestamp(device.revokedAt))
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
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = FolioExperienceColors.InkSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = FolioExperienceColors.InkPrimary)
    }
}

private fun formatOwnerFileSize(bytes: Long): String {
    if (bytes < 1_000_000L) return String.format(Locale.ROOT, "%.0f KB", bytes / 1_000.0)
    return String.format(Locale.ROOT, "%.2f MB", bytes / 1_000_000.0)
}
