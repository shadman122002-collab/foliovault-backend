package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OwnerDocumentItemDto
import com.example.security.KeySecurityLevel
import com.example.ui.theme.MonoCode
import com.example.ui.viewmodel.ChatThreadUiState
import com.example.ui.viewmodel.ChatUiState
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.FolderUploadFile

private const val MAX_UPLOAD_BYTES = 20 * 1024 * 1024

@Composable
fun OwnerConsoleScreen(
    uiState: OwnerUiState,
    onServerUrlChange: (String) -> Unit,
    onPassphraseChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onRefresh: () -> Unit,
    onRefreshStorage: () -> Unit,
    onDeleteOrphanStorageObject: (String) -> Unit,
    onRefreshHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onUploadPdf: (ByteArray, String, String, String, String) -> Unit,
    onUploadFolder: (String, List<FolderUploadFile>) -> Unit,
    onRetryFailedFolderUploads: (() -> Unit)? = null,
    onAssignFolder: (String, String) -> Unit,
    onRenameFolder: ((String, String) -> Unit)? = null,
    onDeleteFolder: ((String) -> Unit)? = null,
    onAddDocumentToFolder: ((String, String) -> Unit)? = null,
    onRemoveDocumentFromFolder: ((String, String) -> Unit)? = null,
    onDecideRenewal: (String, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onGenerateCode: (String) -> Unit,
    onCreateRecipientGrant: (String, String) -> Unit,
    onReissueGrantCode: (String) -> Unit,
    onRevokeRecipientGrant: (String) -> Unit,
    onDismissGeneratedCode: () -> Unit,
    onToggleDocumentAccess: (String, Boolean) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onRevokeDevice: (String) -> Unit,
    onRotateCredential: (String, String) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onSignOut: () -> Unit,
    chatUiState: ChatUiState = ChatUiState(),
    onRefreshChat: (String) -> Unit = {},
    onDecideChatRequest: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onSendChatMessage: (String, String, String) -> Unit = { _, _, _ -> },
    onReviewChatMessage: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onResetChatLanguageBan: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var pendingPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPdfName by remember { mutableStateOf("document.pdf") }
    var pendingFolderUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showFolderNameDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var assignFolderId by remember { mutableStateOf<String?>(null) }
    var assignRecipientName by remember { mutableStateOf("") }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var localPickerError by remember { mutableStateOf<String?>(null) }
    var pendingOrphanDeleteKey by remember { mutableStateOf<String?>(null) }
    var showClearHistoryConfirmation by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            if (uris.size > 5) localPickerError = "Select up to 5 PDFs per Folder upload batch."
            else { pendingFolderUris = uris; newFolderName = ""; showFolderNameDialog = true; localPickerError = null }
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            localPickerError = null
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        pendingPdfName = it.getString(idx) ?: "document.pdf"
                    }
                }
            }
            pendingPdfUri = uri
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            if (!uiState.isAuthenticated) {
                OwnerSignInCard(
                    uiState = uiState,
                    onServerUrlChange = onServerUrlChange,
                    onPassphraseChange = onPassphraseChange,
                    onSignIn = onSignIn,
                )
            } else {
                OwnerDashboardHeader(
                    uiState = uiState,
                    onRefresh = onRefresh,
                    onOpenSecurityDialog = { showSecurityDialog = true },
                    onPickPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                    onPickFolder = { folderPickerLauncher.launch(arrayOf("application/pdf")) },
                    onSignOut = onSignOut,
                )
                OwnerOverviewCard(uiState = uiState)

                if (uiState.folders.isNotEmpty()) {
                    Text("Folders • ${uiState.folders.size}", style = MaterialTheme.typography.titleLarge)
                    uiState.folders.forEach { folder ->
                        OwnerFolderCard(
                            folder = folder,
                            availableDocuments = uiState.documents.filter { it.folderId != folder.folderId },
                            isBusy = uiState.isBusy,
                            onAssign = { assignFolderId = folder.folderId; assignRecipientName = "" },
                            onRename = onRenameFolder?.let { action -> { name -> action(folder.folderId, name) } },
                            onDelete = onDeleteFolder?.let { action -> { action(folder.folderId) } },
                            onAddExisting = onAddDocumentToFolder?.let { action -> { documentId -> action(folder.folderId, documentId) } },
                            onRemoveDocument = onRemoveDocumentFromFolder?.let { action -> { documentId -> action(folder.folderId, documentId) } },
                        )
                    }
                }
                uiState.notifications?.let { notificationState ->
                    if (notificationState.notifications.isNotEmpty()) {
                        EditorialCard {
                            Text("Notifications • ${notificationState.unreadCount} unread", style = MaterialTheme.typography.titleMedium)
                            notificationState.notifications.forEach { notification ->
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                    Text(notification.title, style = MaterialTheme.typography.bodyMedium)
                                    Text(notification.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (!notification.isRead) TextButton(onClick = { onMarkNotificationRead(notification.notificationId) }) { Text("Mark read") }
                                }
                            }
                        }
                    }
                }
                if (uiState.renewalRequests.isNotEmpty()) {
                    Text("Renewal approvals • ${uiState.renewalRequests.size}", style = MaterialTheme.typography.titleLarge)
                    uiState.renewalRequests.forEach { item ->
                        EditorialCard {
                            Text(item.recipientLabel, style = MaterialTheme.typography.titleMedium)
                            Text("${item.folderName ?: item.documentTitle} • ${item.deviceLabel}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onDecideRenewal(item.requestId, true) }, enabled = !uiState.isBusy) { Text("Approve") }
                                TextButton(onClick = { onDecideRenewal(item.requestId, false) }, enabled = !uiState.isBusy) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
                uiState.latestFolderAssignment?.let { assignment ->
                    EditorialCard {
                        Text("Folder assigned: ${assignment.folderName}", style = MaterialTheme.typography.titleMedium)
                        Text("Recipient: ${assignment.recipientLabel}", style = MaterialTheme.typography.bodySmall)
                        assignment.files.forEach { file -> Text("${file.documentTitle}: ${file.activationCode} • ${file.activationRef}", style = MaterialTheme.typography.labelSmall) }
                    }
                }

                localPickerError?.let { BannerNotice(message = it, isError = true) }
                uiState.folderUploadProgress?.let { progress ->
                    EditorialCard {
                        Text(
                            when {
                                progress.isComplete -> "Folder upload complete"
                                progress.failedFiles.isNotEmpty() && !uiState.isBusy -> "Folder upload needs retry"
                                else -> "Uploading Folder: ${progress.folderName}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text("${progress.currentIndex}/${progress.totalFiles} • ${progress.currentFile}", style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress.overallPercent / 100f, modifier = Modifier.fillMaxWidth())
                        Text("Folder progress ${progress.overallPercent}% • Current PDF ${progress.filePercent}%", style = MaterialTheme.typography.labelSmall)
                        progress.fileStates.forEach { file ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(file.fileName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text(file.status + if (file.status == "Uploading") " • ${file.percent}%" else "", style = MaterialTheme.typography.labelSmall, color = if (file.status == "Failed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (file.status == "Uploading") LinearProgressIndicator(file.percent / 100f, modifier = Modifier.fillMaxWidth())
                                file.failureMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                        if (progress.failedFiles.isNotEmpty()) {
                            Text(
                                "${progress.failedFiles.size} PDF(s) failed. Successful uploads are retained; retry the failed PDFs before assigning this Folder.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (onRetryFailedFolderUploads != null) {
                                Button(
                                    onClick = onRetryFailedFolderUploads,
                                    enabled = progress.canRetry && !uiState.isBusy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(if (uiState.isBusy) "Retrying failed PDFs…" else "Retry Failed PDFs")
                                }
                            } else {
                                Text(
                                    "Retry control is not connected in this build. Do not assign this Folder.",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
                uiState.errorBanner?.let { BannerNotice(message = it, isError = true) }
                uiState.statusBanner?.let { BannerNotice(message = it, isError = false) }

                uiState.latestGeneratedCode?.let { generated ->
                    EditorialCard(borderColor = MaterialTheme.colorScheme.primary) {
                        SecurityStatusPill(
                            label = "One-Time Code • ${generated.activationRef}",
                            tone = PillTone.COBALT,
                            icon = Icons.Outlined.Key,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = generated.activationCode,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoCode),
                            modifier = Modifier.testTag("generated_activation_code_text"),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Shown once only. Only a salted hash is stored on the server. Share privately with your recipient.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(generated.activationCode))
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Code")
                            }
                            TextButton(
                                onClick = onDismissGeneratedCode,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Dismiss")
                            }
                        }
                    }
                }

                if (uiState.documents.isEmpty() && !uiState.isBusy) {
                    EditorialCard {
                        Text(
                            text = "No Protected Documents Yet",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Select & Upload PDF above to protect a document (max 20 MB, 100 pages) in private object storage and create a single-use activation code.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        text = "Server File Library • ${uiState.documents.size} PDF(s)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    uiState.documents.forEach { doc ->
                        OwnerDocumentCard(
                            doc = doc,
                            isBusy = uiState.isBusy,
                            onGenerateCode = { onGenerateCode(doc.documentId) },
                            onCreateRecipientGrant = { label -> onCreateRecipientGrant(doc.documentId, label) },
                            onReissueGrantCode = onReissueGrantCode,
                            onRevokeRecipientGrant = onRevokeRecipientGrant,
                            onToggleEnabled = { onToggleDocumentAccess(doc.documentId, !doc.isEnabled) },
                            onDeleteDocument = { onDeleteDocument(doc.documentId) },
                            onRevokeDevice = onRevokeDevice,
                        )
                    }
                }

                val activeChatGrants = uiState.documents.flatMap { doc ->
                    doc.grants.filter { !it.isRevoked && doc.isEnabled }.map { grant -> doc to grant }
                }
                if (activeChatGrants.isNotEmpty()) {
                    Text("Private Recipient Chats", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Request, review and message each recipient separately. Online status updates while this screen is active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    activeChatGrants.forEach { (doc, grant) ->
                        val thread = chatUiState.ownerThreads[grant.grantId] ?: ChatThreadUiState()
                        ChatThreadCard(
                            title = grant.recipientLabel,
                            subtitle = doc.title,
                            thread = thread,
                            isOwner = true,
                            onRefresh = { onRefreshChat(grant.grantId) },
                            onDecideRequest = { requestId, accept ->
                                onDecideChatRequest(grant.grantId, requestId, accept)
                            },
                            onSendMessage = { message ->
                                thread.conversationId?.let { onSendChatMessage(grant.grantId, it, message) }
                            },
                            onReviewMessage = { messageId, approve ->
                                onReviewChatMessage(grant.grantId, messageId, approve)
                            },
                            onResetLanguageBan = { onResetChatLanguageBan(grant.grantId) },
                        )
                    }
                }

                StorageInventoryCard(
                    inventory = uiState.storageInventory,
                    isBusy = uiState.isBusy,
                    onRefresh = onRefreshStorage,
                    onDeleteOrphan = { pendingOrphanDeleteKey = it },
                )

                AccessHistoryCard(
                    history = uiState.accessHistory,
                    isBusy = uiState.isBusy,
                    onRefresh = onRefreshHistory,
                    onClearRequest = { showClearHistoryConfirmation = true },
                )
            }
        }
    }

    if (showFolderNameDialog) {
        AlertDialog(
            onDismissRequest = { showFolderNameDialog = false; pendingFolderUris = emptyList() },
            title = { Text("Create Folder & Upload PDFs") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${pendingFolderUris.size} PDF(s) selected. Each file is encrypted and uploaded separately; progress is shown per file.")
                    OutlinedTextField(value = newFolderName, onValueChange = { newFolderName = it }, label = { Text("Folder name") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    showFolderNameDialog = false
                    try {
                        val files = mutableListOf<FolderUploadFile>()
                        var totalBytes = 0L
                        pendingFolderUris.forEach { uri ->
                            val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                                if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).coerceAtLeast(0)) else "document.pdf"
                            } ?: "document.pdf"
                            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            if (bytes == null || bytes.isEmpty() || bytes.size > MAX_UPLOAD_BYTES) throw IllegalArgumentException("Each PDF must be non-empty and no larger than 20 MB: $name")
                            totalBytes += bytes.size
                            if (totalBytes > 100L * 1024 * 1024) throw IllegalArgumentException("Selected Folder batch exceeds 100 MB total.")
                            files.add(FolderUploadFile(name, name.removeSuffix(".pdf"), bytes))
                        }
                        onUploadFolder(newFolderName.trim(), files)
                    } catch (ex: Exception) {
                        localPickerError = ex.message ?: "Could not prepare selected PDFs."
                    } finally { pendingFolderUris = emptyList() }
                }, enabled = newFolderName.isNotBlank() && pendingFolderUris.isNotEmpty() && !uiState.isBusy) { Text("Upload Folder") }
            },
            dismissButton = { TextButton(onClick = { showFolderNameDialog = false; pendingFolderUris = emptyList() }) { Text("Cancel") } },
        )
    }

    assignFolderId?.let { folderId ->
        AlertDialog(onDismissRequest = { assignFolderId = null }, title = { Text("Assign Folder") }, text = {
            OutlinedTextField(value = assignRecipientName, onValueChange = { assignRecipientName = it }, label = { Text("Recipient name") }, singleLine = true)
        }, confirmButton = { Button(onClick = { assignFolderId = null; onAssignFolder(folderId, assignRecipientName.trim()) }, enabled = assignRecipientName.isNotBlank() && !uiState.isBusy) { Text("Assign & Generate Codes") } }, dismissButton = { TextButton(onClick = { assignFolderId = null }) { Text("Cancel") } })
    }

    pendingPdfUri?.let { uri ->
        UploadPdfMetadataDialog(
            fileName = pendingPdfName,
            onDismiss = { pendingPdfUri = null },
            onConfirm = { title, recipientLabel, ownerNote ->
                pendingPdfUri = null
                try {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                        val data = stream.readBytes()
                        data
                    }
                    if (bytes == null || bytes.isEmpty()) {
                        localPickerError = "Selected file is empty."
                    } else if (bytes.size > MAX_UPLOAD_BYTES) {
                        bytes.fill(0)
                        localPickerError = "Selected PDF exceeds 20 MB limit."
                    } else {
                        onUploadPdf(bytes, pendingPdfName, title, recipientLabel, ownerNote)
                    }
                } catch (_: Exception) {
                    localPickerError = "Unable to read the selected PDF."
                }
            },
        )
    }

    pendingOrphanDeleteKey?.let { blobKey ->
        AlertDialog(
            onDismissRequest = { pendingOrphanDeleteKey = null },
            title = { Text("Delete untracked storage file?") },
            text = {
                Text("This removes only the orphaned object at $blobKey. Registered PDFs and recipient access are not changed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingOrphanDeleteKey = null
                        onDeleteOrphanStorageObject(blobKey)
                    },
                    enabled = !uiState.isBusy,
                ) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingOrphanDeleteKey = null }) { Text("Cancel") }
            },
        )
    }

    if (showClearHistoryConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirmation = false },
            title = { Text("Clear access history?") },
            text = {
                Text("This deletes the recorded activity events only. Active PDFs, recipient grants, activation status and bound devices remain unchanged.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryConfirmation = false
                        onClearHistory()
                    },
                    enabled = !uiState.isBusy,
                ) { Text("Clear history", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirmation = false }) { Text("Cancel") }
            },
        )
    }

    if (showSecurityDialog) {
        OwnerSecurityDialog(
            credentialVersion = uiState.credentialVersion,
            onDismiss = { showSecurityDialog = false },
            onRotate = { cur, newPass ->
                showSecurityDialog = false
                onRotateCredential(cur, newPass)
            },
            onRevokeAll = {
                showSecurityDialog = false
                onRevokeAllSessions()
            },
        )
    }
}

@Composable
private fun AccessHistoryCard(
    history: com.example.data.OwnerAccessHistoryDto?,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onClearRequest: () -> Unit,
) {
    EditorialCard {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Access History", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Recent document activity",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onRefresh, enabled = !isBusy) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Refresh")
            }
        }
        if (history == null) {
            Text("History has not been loaded.", style = MaterialTheme.typography.bodyMedium)
        } else if (history.events.isEmpty()) {
            Text(
                "No access events recorded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                "${history.totalCount} recent event(s)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            history.events.forEach { event ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    val readableType = when (event.eventType) {
                        "device_activated" -> "Device activated"
                        "access_renewed" -> "24-hour access renewed • new code issued automatically"
                        "document_opened" -> "Document opened"
                        "device_revoked" -> "Device revoked"
                        "recipient_revoked" -> "Recipient access revoked"
                        "document_disabled" -> "Document access disabled"
                        "document_enabled" -> "Document access enabled"
                        "document_deleted" -> "Document deleted"
                        else -> event.eventType.replace('_', ' ').replaceFirstChar { it.uppercase() }
                    }
                    Text(readableType, style = MaterialTheme.typography.titleSmall)
                    Text(
                        event.documentTitle + (event.recipientLabel?.let { " • $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        listOfNotNull(event.deviceLabel, event.activationRef, event.createdAt).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onClearRequest,
            enabled = !isBusy && (history?.totalCount ?: 0) > 0,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Clear Access History", color = MaterialTheme.colorScheme.error)
        }
        Text(
            "Clearing this list does not revoke or remove any recipient access.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StorageInventoryCard(
    inventory: com.example.data.OwnerStorageInventoryDto?,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onDeleteOrphan: (String) -> Unit,
) {
    EditorialCard {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Bucket Objects • Current Branch", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onRefresh, enabled = !isBusy) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Refresh")
            }
        }

        if (inventory == null) {
            Text(
                "Storage inventory has not been loaded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val quotaText = inventory.quotaBytes?.let { " / ${formatStorageBytes(it)}" } ?: ""
            Text(
                "${formatStorageBytes(inventory.totalSizeBytes)}$quotaText used",
                style = MaterialTheme.typography.headlineSmall,
            )
            inventory.quotaBytes?.let { quota ->
                val remainingBytes = (quota - inventory.totalSizeBytes).coerceAtLeast(0L)
                Text(
                    "${formatStorageBytes(remainingBytes)} estimated available",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            inventory.quotaLabel?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${inventory.fileCount} document object(s) • ${inventory.objectCount} total bucket object(s) • ${inventory.untrackedFileCount} untracked",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (inventory.files.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("No document objects are currently stored.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Spacer(Modifier.height(8.dp))
                inventory.files.forEach { file ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        Text(
                            file.title,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "${formatStorageBytes(file.sizeBytes)} • ${file.blobKey}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            if (file.isRegistered) {
                                "Registered PDF • use its document card to delete safely"
                            } else {
                                "Untracked encrypted object • safe to remove separately"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (file.isRegistered) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                        )
                        if (!file.isRegistered) {
                            TextButton(
                                onClick = { onDeleteOrphan(file.blobKey) },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("delete_orphan_storage_object"),
                            ) {
                                Text("Delete untracked file", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatStorageBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = -1
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex += 1
    }
    return String.format(java.util.Locale.US, "%.2f %s", value, units[unitIndex])
}

@Composable
private fun OwnerSignInCard(
    uiState: OwnerUiState,
    onServerUrlChange: (String) -> Unit,
    onPassphraseChange: (String) -> Unit,
    onSignIn: () -> Unit,
) {
    EditorialCard {
        FolioVaultBrandMark(size = 58.dp)
        Spacer(Modifier.height(14.dp))
        SecurityStatusPill(
            label = "Server-Verified Admin Auth",
            tone = PillTone.COBALT,
            icon = Icons.Outlined.AdminPanelSettings,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.owner_signin_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Owner credentials are never embedded in this app. Sign in with the passphrase configured on your FastAPI server to manage PDFs and device bindings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = uiState.serverUrl,
            onValueChange = onServerUrlChange,
            label = { Text(stringResource(R.string.server_url_label)) },
            leadingIcon = { Icon(Icons.Outlined.Dns, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("owner_server_url_input"),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.passphraseInput,
            onValueChange = onPassphraseChange,
            label = { Text(stringResource(R.string.owner_passphrase_label)) },
            leadingIcon = { Icon(Icons.Outlined.Password, contentDescription = null) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("owner_passphrase_input"),
        )

        uiState.errorBanner?.let {
            Spacer(Modifier.height(12.dp))
            BannerNotice(message = it, isError = true)
        }
        uiState.statusBanner?.let {
            Spacer(Modifier.height(12.dp))
            BannerNotice(message = it, isError = false)
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onSignIn,
            enabled = !uiState.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("owner_sign_in_button"),
        ) {
            if (uiState.isBusy) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text("Authenticating...")
            } else {
                Text(stringResource(R.string.owner_signin_cta))
            }
        }
    }
}

@Composable
private fun OwnerDashboardHeader(
    uiState: OwnerUiState,
    onRefresh: () -> Unit,
    onOpenSecurityDialog: () -> Unit,
    onPickPdf: () -> Unit,
    onPickFolder: () -> Unit,
    onSignOut: () -> Unit,
) {
    EditorialCard {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                SecurityStatusPill(
                    label = "Owner Session • Cred v${uiState.credentialVersion}",
                    tone = PillTone.EMERALD,
                    icon = Icons.Outlined.AdminPanelSettings,
                )
                Spacer(Modifier.height(8.dp))
                VaultGuardianIdentityCard(showPresence = false)
                Spacer(Modifier.height(8.dp))
                Text("Protected Documents", style = MaterialTheme.typography.headlineMedium)
            }
            Row {
                IconButton(
                    onClick = onRefresh,
                    enabled = !uiState.isBusy,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh documents")
                }
                IconButton(
                    onClick = onOpenSecurityDialog,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.LockReset, contentDescription = "Admin security settings")
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onPickPdf,
            enabled = !uiState.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("owner_upload_pdf_button"),
        ) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.owner_upload_cta))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onPickFolder, enabled = !uiState.isBusy, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Create Folder & Upload Multiple PDFs")
        }
    }
}

@Composable
private fun OwnerOverviewCard(uiState: OwnerUiState) {
    val activeGrants = uiState.documents.sumOf { document ->
        document.grants.count { grant -> !grant.isRevoked && document.isEnabled }
    }
    val activeDevices = uiState.documents
        .flatMap { it.grants }
        .flatMap { it.boundDevices }
        .filterNot { it.isRevoked }
        .map { it.deviceId }
        .distinct()
        .size
    val inventory = uiState.storageInventory

    EditorialCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Workspace overview", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Live figures from your document and storage records",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SecurityStatusPill(
                label = if (inventory == null) "Syncing" else "Current",
                tone = if (inventory == null) PillTone.AMBER else PillTone.EMERALD,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OwnerMetricTile(
                label = "PDF FILES",
                value = inventory?.fileCount?.toString() ?: "—",
                detail = "Objects in bucket",
                modifier = Modifier.weight(1f),
            )
            OwnerMetricTile(
                label = "ACTIVE GRANTS",
                value = activeGrants.toString(),
                detail = "Recipient assignments",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OwnerMetricTile(
                label = "BOUND DEVICES",
                value = activeDevices.toString(),
                detail = "Registered keys",
                modifier = Modifier.weight(1f),
            )
            OwnerMetricTile(
                label = "STORAGE USED",
                value = inventory?.let { formatStorageBytes(it.totalSizeBytes) } ?: "—",
                detail = inventory?.let { "${it.objectCount} total object(s)" } ?: "Waiting for inventory",
                modifier = Modifier.weight(1f),
            )
        }
        inventory?.quotaLabel?.let { quotaLabel ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Quota reference: $quotaLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OwnerMetricTile(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            )
            Text(
                detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OwnerDocumentCard(
    doc: OwnerDocumentItemDto,
    isBusy: Boolean,
    onGenerateCode: () -> Unit,
    onCreateRecipientGrant: (String) -> Unit,
    onReissueGrantCode: (String) -> Unit,
    onRevokeRecipientGrant: (String) -> Unit,
    onToggleEnabled: () -> Unit,
    onDeleteDocument: () -> Unit,
    onRevokeDevice: (String) -> Unit,
) {
    var showAddRecipientDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showToggleConfirmation by remember { mutableStateOf(false) }
    var pendingGrantRevocation by remember { mutableStateOf<String?>(null) }
    var pendingDeviceRevocation by remember { mutableStateOf<String?>(null) }
    var pendingCodeReplacement by remember { mutableStateOf<String?>(null) }
    var newRecipientLabel by remember { mutableStateOf("") }
    EditorialCard {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = doc.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            SecurityStatusPill(
                label = if (doc.isEnabled) "Enabled" else "Disabled",
                tone = if (doc.isEnabled) PillTone.EMERALD else PillTone.AMBER,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Recipient: ${doc.recipientLabel} • ${doc.pageCount} page(s)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Uploaded ${doc.createdAt.take(10)} • Size ${(doc.fileSizeBytes / 1024).coerceAtLeast(1)} KB",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        doc.latestActivation?.let { act ->
            Spacer(Modifier.height(8.dp))
            val statusText = when {
                act.isConsumed -> "Code ${act.activationRef} consumed"
                act.isInvalidated -> "Code ${act.activationRef} superseded"
                else -> "Code ${act.activationRef} pending activation"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { showAddRecipientDialog = true },
            enabled = !isBusy && doc.isEnabled,
            modifier = Modifier.fillMaxWidth().height(46.dp),
        ) { Text("Add Recipient & Generate Code") }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showDeleteConfirmation = true },
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("owner_delete_document_button"),
        ) {
            Text("Delete PDF from Server", color = MaterialTheme.colorScheme.error)
        }

        if (doc.grants.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            Text("Recipient Access", style = MaterialTheme.typography.titleMedium)
            doc.grants.forEach { grant ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(grant.recipientLabel, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        SecurityStatusPill(
                            label = if (grant.isRevoked) "Revoked" else "Active",
                            tone = if (grant.isRevoked) PillTone.CRIMSON else PillTone.EMERALD,
                        )
                    }
                    grant.latestActivation?.let { act ->
                        Text(
                            text = when {
                                act.isConsumed -> "Code ${act.activationRef} activated"
                                act.isInvalidated -> "Code ${act.activationRef} invalidated"
                                else -> "Code ${act.activationRef} waiting for activation"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = { pendingCodeReplacement = grant.grantId },
                            enabled = !isBusy && !grant.isRevoked && doc.isEnabled,
                        ) { Text("New Code") }
                        TextButton(
                            onClick = { pendingGrantRevocation = grant.grantId },
                            enabled = !isBusy && !grant.isRevoked,
                        ) { Text("Revoke Recipient", color = MaterialTheme.colorScheme.error) }
                    }
                    grant.boundDevices.forEach { device ->
                        Text(
                            text = "Device: ${device.deviceLabel} • ${if (device.isRevoked) "revoked" else "bound"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (showDeleteConfirmation) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmation = false },
                title = { Text("Delete this PDF from the server?") },
                text = {
                    Text("This permanently removes the encrypted PDF and revokes access for every recipient. This cannot be undone.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteConfirmation = false
                            onDeleteDocument()
                        },
                        enabled = !isBusy,
                    ) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancel") }
                },
            )
        }

        pendingGrantRevocation?.let { grantId ->
            AlertDialog(
                onDismissRequest = { pendingGrantRevocation = null },
                title = { Text("Revoke recipient access?") },
                text = {
                    Text("This revokes only this recipient grant and its linked device authorization. The PDF and other recipients' grants remain unchanged. A fresh one-time code is required to grant access again.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingGrantRevocation = null
                            onRevokeRecipientGrant(grantId)
                        },
                        enabled = !isBusy,
                    ) { Text("Revoke recipient", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingGrantRevocation = null }) { Text("Cancel") }
                },
            )
        }

        pendingCodeReplacement?.let { grantId ->
            AlertDialog(
                onDismissRequest = { pendingCodeReplacement = null },
                title = { Text("Issue a replacement activation code?") },
                text = {
                    Text("A new one-time code will be created for this recipient grant and any previous unused activation code for it will be invalidated. The new code is shown once; share it privately with the intended recipient.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingCodeReplacement = null
                            onReissueGrantCode(grantId)
                        },
                        enabled = !isBusy,
                    ) { Text("Issue new code") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingCodeReplacement = null }) { Text("Cancel") }
                },
            )
        }

        pendingDeviceRevocation?.let { deviceId ->
            AlertDialog(
                onDismissRequest = { pendingDeviceRevocation = null },
                title = { Text("Revoke this device binding?") },
                text = {
                    Text("This blocks the registered device key for this grant immediately. Its consumed activation code cannot be reused; a replacement device needs a fresh one-time code from the Owner.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingDeviceRevocation = null
                            onRevokeDevice(deviceId)
                        },
                        enabled = !isBusy,
                    ) { Text("Revoke device", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeviceRevocation = null }) { Text("Cancel") }
                },
            )
        }

        if (showToggleConfirmation) {
            AlertDialog(
                onDismissRequest = { showToggleConfirmation = false },
                title = {
                    Text(if (doc.isEnabled) "Disable recipient access?" else "Enable document access?")
                },
                text = {
                    Text(
                        if (doc.isEnabled) {
                            "All active recipient grants for this PDF will be blocked while the document is disabled. Their existing revoked status will not change."
                        } else {
                            "Re-enabling restores access only for grants and device bindings that are still active. Previously revoked grants or devices remain revoked."
                        },
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showToggleConfirmation = false
                            onToggleEnabled()
                        },
                        enabled = !isBusy,
                    ) {
                        Text(
                            if (doc.isEnabled) "Disable document" else "Enable document",
                            color = if (doc.isEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showToggleConfirmation = false }) { Text("Cancel") }
                },
            )
        }

        if (showAddRecipientDialog) {
            AlertDialog(
                onDismissRequest = { showAddRecipientDialog = false },
                title = { Text("Add Recipient") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Creates an independent grant and one-time activation code for this document.")
                        OutlinedTextField(
                            value = newRecipientLabel,
                            onValueChange = { newRecipientLabel = it },
                            label = { Text("Recipient name / label") },
                            singleLine = true,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onCreateRecipientGrant(newRecipientLabel.trim())
                            newRecipientLabel = ""
                            showAddRecipientDialog = false
                        },
                        enabled = !isBusy && newRecipientLabel.isNotBlank() && doc.isEnabled,
                    ) { Text("Create & Show Code") }
                },
                dismissButton = {
                    TextButton(onClick = { showAddRecipientDialog = false }) { Text("Cancel") }
                },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onGenerateCode,
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("generate_code_button"),
            ) {
                Text("1x Code")
            }
            OutlinedButton(
                onClick = { showToggleConfirmation = true },
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("toggle_doc_button"),
            ) {
                Text(if (doc.isEnabled) "Disable Access" else "Enable Access")
            }
        }

        if (doc.boundDevices.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))
            Text("Bound Devices", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            doc.boundDevices.forEach { dev ->
                val secLevel = KeySecurityLevel.fromApi(dev.keySecurityLevel)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(dev.deviceLabel, style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = "${dev.activationRef} • ${secLevel.displayLabel} • ${dev.keyFingerprint}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        dev.accessExpiresAt?.takeIf { it.isNotBlank() }?.let { expiry ->
                            Text(
                                text = "Access valid until ${expiry.replace('T', ' ').take(16)} UTC",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (dev.isRevoked) {
                        SecurityStatusPill(label = "Revoked", tone = PillTone.CRIMSON)
                    } else {
                        TextButton(
                            onClick = { pendingDeviceRevocation = dev.deviceId },
                            enabled = !isBusy,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("revoke_device_button"),
                        ) {
                            Text("Revoke", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}



@Composable
private fun OwnerFolderCard(
    folder: com.example.data.OwnerFolderItemDto,
    availableDocuments: List<OwnerDocumentItemDto>,
    isBusy: Boolean,
    onAssign: () -> Unit,
    onRename: ((String) -> Unit)?,
    onDelete: (() -> Unit)?,
    onAddExisting: ((String) -> Unit)?,
    onRemoveDocument: ((String) -> Unit)?,
) {
    var showRenameDialog by remember(folder.folderId) { mutableStateOf(false) }
    var showDeleteDialog by remember(folder.folderId) { mutableStateOf(false) }
    var showAddDialog by remember(folder.folderId) { mutableStateOf(false) }
    var pendingRemoval by remember(folder.folderId) { mutableStateOf<Pair<String, String>?>(null) }
    var proposedName by remember(folder.folderId, folder.name) { mutableStateOf(folder.name) }
    val expectedCount = folder.expectedPdfCount
    val uploadComplete = expectedCount == null || folder.documents.size == expectedCount
    val canAddExisting = expectedCount == null || folder.documents.size < expectedCount

    EditorialCard {
        Text(folder.name, style = MaterialTheme.typography.titleMedium)
        Text(
            if (expectedCount == null) "${folder.documents.size} PDF(s)" else "${folder.documents.size} / ${expectedCount} PDFs uploaded",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!uploadComplete) {
            Text(
                "Upload all expected PDFs before assigning this Folder.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        folder.documents.forEach { doc ->
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(doc.title, style = MaterialTheme.typography.bodyMedium)
                if (doc.assignedRecipients.isNotEmpty()) {
                    Text("Assigned: ${doc.assignedRecipients.joinToString()}", style = MaterialTheme.typography.labelSmall)
                }
                if (doc.assignedDevices.isNotEmpty()) {
                    Text("Device: ${doc.assignedDevices.joinToString()}", style = MaterialTheme.typography.labelSmall)
                }
                if (onRemoveDocument != null) {
                    TextButton(
                        onClick = { pendingRemoval = doc.documentId to doc.title },
                        enabled = !isBusy,
                    ) { Text("Remove from Folder", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (onRename != null) {
                OutlinedButton(onClick = { proposedName = folder.name; showRenameDialog = true }, enabled = !isBusy, modifier = Modifier.weight(1f)) {
                    Text("Rename")
                }
            }
            if (onAddExisting != null) {
                OutlinedButton(onClick = { showAddDialog = true }, enabled = !isBusy && canAddExisting, modifier = Modifier.weight(1f)) {
                    Text("Add existing PDF")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onAssign, enabled = !isBusy && folder.documents.isNotEmpty() && uploadComplete && folder.documents.all { it.isEnabled }, modifier = Modifier.weight(1f)) {
                Text("Assign Folder")
            }
            if (onDelete != null) {
                TextButton(onClick = { showDeleteDialog = true }, enabled = !isBusy) {
                    Text("Delete Folder", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showRenameDialog && onRename != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Folder") },
            text = {
                OutlinedTextField(
                    value = proposedName,
                    onValueChange = { proposedName = it.take(180) },
                    label = { Text("Folder name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRenameDialog = false
                        onRename?.invoke(proposedName.trim())
                    },
                    enabled = proposedName.isNotBlank() && proposedName.trim() != folder.name && !isBusy,
                ) { Text("Save name") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") } },
        )
    }

    if (showAddDialog && onAddExisting != null) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add an existing PDF") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (availableDocuments.isEmpty()) {
                        Text("No other uploaded PDFs are available to add.")
                    } else {
                        availableDocuments.forEach { doc ->
                            OutlinedButton(
                                onClick = {
                                    showAddDialog = false
                                    onAddExisting?.invoke(doc.documentId)
                                },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(doc.title, maxLines = 2)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddDialog = false }) { Text("Close") } },
        )
    }

    if (showDeleteDialog && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Folder?") },
            text = { Text("This removes the Folder organization only. Its PDFs, encrypted storage objects and existing Recipient access grants will be preserved.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete?.invoke()
                    },
                    enabled = !isBusy,
                ) { Text("Delete Folder", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } },
        )
    }

    pendingRemoval?.let { doc ->
        if (onRemoveDocument != null) {
            AlertDialog(
                onDismissRequest = { pendingRemoval = null },
                title = { Text("Remove PDF from Folder?") },
                text = { Text("${doc.second} will be removed from this Folder. Its PDF record and existing access grants will remain.") },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingRemoval = null
                            onRemoveDocument?.invoke(doc.first)
                        },
                        enabled = !isBusy,
                    ) { Text("Remove PDF") }
                },
                dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text("Cancel") } },
            )
        }
    }
}


@Composable
private fun UploadPdfMetadataDialog(
    fileName: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, recipientLabel: String, ownerNote: String) -> Unit,
) {
    var title by remember { mutableStateOf(fileName.removeSuffix(".pdf")) }
    var recipient by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Encrypt & Upload PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("File: $fileName", style = MaterialTheme.typography.labelSmall)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient Name / Label (Watermarked)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional Note") },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, recipient, note) },
                enabled = title.isNotBlank() && recipient.isNotBlank(),
            ) {
                Text("Encrypt & Upload")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun OwnerSecurityDialog(
    credentialVersion: Int,
    onDismiss: () -> Unit,
    onRotate: (String, String) -> Unit,
    onRevokeAll: () -> Unit,
) {
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var showRevokeAllConfirmation by remember { mutableStateOf(false) }
    var showRotateConfirmation by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admin Credential (v$credentialVersion)") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Rotating updates the server credential atomically and revokes all active owner sessions.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it },
                    label = { Text("Current Passphrase") },
                    modifier = Modifier.testTag("owner_current_passphrase_input"),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("New Passphrase (14+ chars)") },
                    modifier = Modifier.testTag("owner_new_passphrase_input"),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                OutlinedButton(
                    onClick = { showRevokeAllConfirmation = true },
                    modifier = Modifier.fillMaxWidth().testTag("owner_revoke_all_sessions_button"),
                ) {
                    Text("Revoke All Active Sessions", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { showRotateConfirmation = true },
                enabled = currentPass.isNotBlank() && newPass.length >= 14,
            ) {
                Text("Rotate Secret", modifier = Modifier.testTag("owner_rotate_secret_button"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )

    if (showRotateConfirmation) {
        AlertDialog(
            onDismissRequest = { showRotateConfirmation = false },
            title = { Text("Rotate Owner credential?") },
            text = {
                Text("This replaces the current Owner credential and invalidates all active Owner sessions. You must sign in again using the new passphrase. Recipient PDF grants are not changed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRotateConfirmation = false
                        onRotate(currentPass, newPass)
                    },
                    modifier = Modifier.testTag("owner_confirm_rotate_button"),
                ) { Text("Rotate credential", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showRotateConfirmation = false }) { Text("Cancel") }
            },
        )
    }

    if (showRevokeAllConfirmation) {
        AlertDialog(
            onDismissRequest = { showRevokeAllConfirmation = false },
            title = { Text("Revoke all Owner sessions?") },
            text = {
                Text("Every active Owner session, including this one, will be invalidated. You will need to sign in again. Recipient PDF and chat access are not changed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRevokeAllConfirmation = false
                        onRevokeAll()
                    },
                    modifier = Modifier.testTag("owner_confirm_revoke_sessions_button"),
                ) { Text("Revoke all sessions", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showRevokeAllConfirmation = false }) { Text("Cancel") }
            },
        )
    }
}
