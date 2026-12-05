package com.example.ui.screens

import android.net.Uri
import android.content.Intent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Image
import java.io.FileOutputStream
import java.io.File
import java.io.ByteArrayOutputStream
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.provider.OpenableColumns
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.runtime.snapshotFlow
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.example.R
import com.example.data.OwnerDocumentItemDto
import com.example.data.AppNotificationDto
import com.example.data.OwnerFolderDto
import com.example.data.FolderDeviceDto
import com.example.data.readPdfBytesBounded
import com.example.security.KeySecurityLevel
import com.example.ui.theme.MonoCode
import com.example.ui.viewmodel.OwnerUiState

internal fun batchUploadProgressFraction(
    completedBytes: Long,
    currentFileBytes: Long,
    totalBytes: Long,
): Float {
    if (totalBytes <= 0L) return 0f
    val completed = completedBytes.coerceIn(0L, totalBytes)
    val remaining = totalBytes - completed
    val current = currentFileBytes.coerceIn(0L, remaining)
    val fraction = (completed.toDouble() + current.toDouble()) / totalBytes.toDouble()
    // Reserve 100% for the confirmed successful completion of the whole batch.
    return fraction.coerceIn(0.0, 0.999).toFloat()
}

internal fun ownerOperationsBusy(isViewModelBusy: Boolean, isBatchUploadActive: Boolean): Boolean =
    isViewModelBusy || isBatchUploadActive


internal fun formatTimestampLocal(timestamp: String?): String {
    val instant = runCatching { timestamp?.let(Instant::parse) }.getOrNull()
        ?: return "Time unavailable"
    return instant.atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"))
}

internal fun formatAccessCountdown(
    expiry: String?,
    nowEpochMillis: Long = System.currentTimeMillis(),
): String {
    val instant = runCatching { expiry?.let(Instant::parse) }.getOrNull()
        ?: return "Remaining time unavailable"
    val seconds = Duration.between(Instant.ofEpochMilli(nowEpochMillis), instant).seconds
    if (seconds <= 0) return "Expired"
    val days = seconds / 86_400
    val hours = (seconds % 86_400) / 3_600
    val minutes = (seconds % 3_600) / 60
    val remainderSeconds = seconds % 60
    return when {
        days > 0 -> "${days}d ${hours}h remaining"
        hours > 0 -> "${hours}h ${minutes}m remaining"
        else -> "${minutes}m ${remainderSeconds}s remaining"
    }
}

private const val MAX_OWNER_AVATAR_BYTES = 2 * 1024 * 1024

private fun readOwnerAvatarBytes(context: android.content.Context, uri: Uri): ByteArray? {
    val output = ByteArrayOutputStream()
    context.contentResolver.openInputStream(uri)?.use { input ->
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > MAX_OWNER_AVATAR_BYTES) return null
            output.write(buffer, 0, count)
        }
    } ?: return null
    return output.toByteArray().takeIf { it.isNotEmpty() }
}

private fun decodeOwnerAvatarPreview(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outWidth > 12000 || bounds.outHeight > 12000) return null
    var sample = 1
    while (bounds.outWidth / sample > 768 || bounds.outHeight / sample > 768) sample *= 2
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    return decoded.asImageBitmap()
}

private fun saveCroppedOwnerAvatar(
    context: android.content.Context,
    bytes: ByteArray,
    horizontalPosition: Float = 0.5f,
    verticalPosition: Float = 0.5f,
): String? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outWidth > 12000 || bounds.outHeight > 12000) return null
    var sample = 1
    while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
    var cropBitmap: Bitmap? = null
    var outputBitmap: Bitmap? = null
    var temporaryFile: File? = null
    return try {
        val side = minOf(decoded.width, decoded.height)
        val maxLeft = (decoded.width - side).coerceAtLeast(0)
        val maxTop = (decoded.height - side).coerceAtLeast(0)
        val crop = Bitmap.createBitmap(
            decoded,
            (maxLeft * horizontalPosition.coerceIn(0f, 1f)).toInt(),
            (maxTop * verticalPosition.coerceIn(0f, 1f)).toInt(),
            side,
            side,
        )
        cropBitmap = crop
        val scaled = Bitmap.createScaledBitmap(crop, 512, 512, true)
        outputBitmap = scaled
        val target = File(context.filesDir, "owner-profile-avatar.jpg")
        val temporary = File(context.filesDir, "owner-profile-avatar.tmp")
        temporaryFile = temporary
        FileOutputStream(temporary).use { stream ->
            if (!scaled.compress(Bitmap.CompressFormat.JPEG, 88, stream)) return null
            stream.flush()
        }
        try {
            // Both files live in app-private storage on the same filesystem. POSIX rename
            // atomically replaces the previous avatar without deleting it first.
            android.system.Os.rename(temporary.absolutePath, target.absolutePath)
        } catch (_: Exception) {
            return null
        }
        target.absolutePath
    } finally {
        temporaryFile?.delete()
        outputBitmap?.let { bitmap ->
            if (bitmap !== cropBitmap && bitmap !== decoded && !bitmap.isRecycled) bitmap.recycle()
        }
        cropBitmap?.let { bitmap ->
            if (bitmap !== decoded && !bitmap.isRecycled) bitmap.recycle()
        }
        if (!decoded.isRecycled) decoded.recycle()
    }
}

private fun releaseFolderReadPermission(context: android.content.Context, treeUri: Uri?) {
    if (treeUri == null) return
    runCatching {
        context.contentResolver.releasePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }
}

private data class FolderPdfSelection(
    val rootName: String,
    val files: List<FolderPdfItem>,
    val skippedCount: Int,
)

private data class FolderPdfItem(
    val uri: Uri,
    val fileName: String,
    val relativeTitle: String,
)

private fun collectPdfFilesFromFolder(context: android.content.Context, treeUri: Uri): FolderPdfSelection {
    val rootId = DocumentsContract.getTreeDocumentId(treeUri)
    val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootId)
    val rootName = context.contentResolver.query(
        rootUri,
        arrayOf(Document.COLUMN_DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }?.takeIf { it.isNotBlank() } ?: "Imported folder"

    val files = ArrayList<FolderPdfItem>()
    var skipped = 0
    val visited = HashSet<String>()

    fun visit(parentId: String, path: List<String>, depth: Int) {
        require(depth <= 16) { "Folder nesting exceeds the supported depth of 16." }
        require(visited.add(parentId)) { "The document provider returned a cyclic folder reference." }
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        context.contentResolver.query(
            childrenUri,
            arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE),
            null,
            null,
            null,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndex(Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndex(Document.COLUMN_DISPLAY_NAME)
            val mimeColumn = cursor.getColumnIndex(Document.COLUMN_MIME_TYPE)
            require(idColumn >= 0 && nameColumn >= 0 && mimeColumn >= 0) {
                "The selected document provider did not expose folder metadata."
            }
            while (cursor.moveToNext()) {
                require(files.size + skipped < 2000) { "This folder contains more than 2,000 entries; split it into smaller uploads." }
                val documentId = cursor.getString(idColumn) ?: continue
                val displayName = cursor.getString(nameColumn)?.takeIf { it.isNotBlank() } ?: "Untitled"
                val mimeType = cursor.getString(mimeColumn).orEmpty()
                if (mimeType == Document.MIME_TYPE_DIR) {
                    visit(documentId, path + displayName, depth + 1)
                } else if (mimeType.equals("application/pdf", ignoreCase = true) ||
                    displayName.endsWith(".pdf", ignoreCase = true)
                ) {
                    val relativeTitle = (path + displayName).joinToString("/")
                    files += FolderPdfItem(
                        uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId),
                        fileName = displayName,
                        relativeTitle = relativeTitle.take(120),
                    )
                } else {
                    skipped += 1
                }
            }
        } ?: throw IllegalStateException("Unable to read the selected folder.")
    }

    visit(rootId, emptyList(), 0)
    require(files.isNotEmpty()) { "No PDF files were found in the selected folder." }
    return FolderPdfSelection(rootName, files, skipped)
}

private const val MAX_UPLOAD_BYTES = 20 * 1024 * 1024

private enum class OwnerWorkspaceSection(val title: String) {
    OVERVIEW("Dashboard"),
    LIBRARY("Library"),
    ACTIVITY("Activity"),
    STORAGE("Storage"),
    PROFILE("Profile"),
}

private enum class OwnerLibrarySection(val title: String) {
    FOLDERS("Folders"),
    DOCUMENTS("PDFs"),
}

private data class OwnerMetricData(
    val label: String,
    val value: String,
    val detail: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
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
    onUploadPdf: suspend (ByteArray, String, String, String, String, (Long, Long) -> Unit) -> Boolean,
    onGenerateCode: (String) -> Unit,
    onCreateRecipientGrant: (String, String) -> Unit,
    onReissueGrantCode: (String) -> Unit,
    onRevokeRecipientGrant: (String) -> Unit,
    onDismissGeneratedCode: () -> Unit,
    onToggleDocumentAccess: (String, Boolean) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onRevokeDevice: (String) -> Unit,
    onResetCaptureRestriction: (String) -> Unit = {},
    onRotateCredential: (String, String) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onSignOut: () -> Unit,
    onRefreshFolders: () -> Unit = {},
    onCreateFolder: (String) -> Unit = {},
    onRenameFolder: (String, String) -> Unit = { _, _ -> },
    onDeleteFolder: (String) -> Unit = {},
    onMoveDocumentToFolder: (String, String) -> Unit = { _, _ -> },
    onRemoveDocumentFromFolder: (String, String) -> Unit = { _, _ -> },
    onAssignFolderToRecipient: (String, String) -> Unit = { _, _ -> },
    onDismissFolderAssignment: () -> Unit = {},
    onRefreshRenewalRequests: () -> Unit = {},
    onDecideRenewalRequest: (String, Boolean) -> Unit = { _, _ -> },
    onRefreshNotifications: () -> Unit = {},
    onMarkNotificationRead: (String) -> Unit = {},
    onOpenNotification: (AppNotificationDto) -> Unit = {},
    externalRenewalRequestId: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var pendingPdfUris by remember { mutableStateOf<List<Uri>?>(null) }
    var pendingPdfNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingPdfTitles by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingFolderImportName by remember { mutableStateOf<String?>(null) }
    var pendingFolderTreeUri by remember { mutableStateOf<Uri?>(null) }
    var pendingFolderSkippedCount by remember { mutableStateOf(0) }
    val latestPendingFolderTreeUri by rememberUpdatedState(pendingFolderTreeUri)
    DisposableEffect(context) {
        onDispose { releaseFolderReadPermission(context, latestPendingFolderTreeUri) }
    }
    val latestUiState by rememberUpdatedState(uiState)
    var isResolvingPickerMetadata by remember { mutableStateOf(false) }
    var batchUploadProgress by remember { mutableStateOf<Float?>(null) }
    var batchUploadLabel by remember { mutableStateOf<String?>(null) }
    val uploadScope = rememberCoroutineScope()
    var pickerMetadataJob by remember { mutableStateOf<Job?>(null) }
    var batchUploadJob by remember { mutableStateOf<Job?>(null) }
    val effectiveUiState = uiState.copy(
        isBusy = ownerOperationsBusy(uiState.isBusy, batchUploadJob?.isActive == true),
    )
    val serverEpochSeconds = uiState.documents.firstOrNull { it.serverEpochSeconds != null }?.serverEpochSeconds
    val serverClockOffsetMillis = remember(serverEpochSeconds) {
        serverEpochSeconds?.times(1000L)?.minus(System.currentTimeMillis()) ?: 0L
    }
    var countdownNowEpochMillis by remember { mutableLongStateOf(System.currentTimeMillis() + serverClockOffsetMillis) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var localPickerError by remember { mutableStateOf<String?>(null) }
    var localPickerStatus by remember { mutableStateOf<String?>(null) }
    var pendingOrphanDeleteKey by remember { mutableStateOf<String?>(null) }
    var showClearHistoryConfirmation by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var pendingRenameFolder by remember { mutableStateOf<OwnerFolderDto?>(null) }
    var renameFolderName by remember { mutableStateOf("") }
    var pendingDeleteFolder by remember { mutableStateOf<OwnerFolderDto?>(null) }
    var pendingAssignFolder by remember { mutableStateOf<OwnerFolderDto?>(null) }
    var folderRecipientName by remember { mutableStateOf("") }
    var pendingRenewalNotificationId by remember { mutableStateOf<String?>(null) }
    var ownerWorkspaceSection by rememberSaveable { mutableStateOf(OwnerWorkspaceSection.OVERVIEW) }
    val ownerWorkspaceScrollState = rememberScrollState()
    LaunchedEffect(uiState.isAuthenticated, ownerWorkspaceSection, serverClockOffsetMillis) {
        if (!uiState.isAuthenticated || ownerWorkspaceSection != OwnerWorkspaceSection.LIBRARY) return@LaunchedEffect
        countdownNowEpochMillis = System.currentTimeMillis() + serverClockOffsetMillis
        while (true) {
            delay(1000)
            countdownNowEpochMillis = System.currentTimeMillis() + serverClockOffsetMillis
        }
    }
    var ownerLibrarySection by rememberSaveable { mutableStateOf(OwnerLibrarySection.DOCUMENTS) }
    var openedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var ownerLibrarySearch by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(ownerWorkspaceSection, ownerLibrarySection) {
        ownerWorkspaceScrollState.scrollTo(0)
    }

    LaunchedEffect(externalRenewalRequestId, uiState.renewalRequests) {
        val requestId = externalRenewalRequestId ?: return@LaunchedEffect
        if (uiState.renewalRequests.any { it.requestId == requestId }) {
            ownerWorkspaceSection = OwnerWorkspaceSection.ACTIVITY
            pendingRenewalNotificationId = requestId
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            releaseFolderReadPermission(context, pendingFolderTreeUri)
            pendingFolderTreeUri = treeUri
            pickerMetadataJob?.cancel()
            isResolvingPickerMetadata = true
            localPickerError = null
            localPickerStatus = null
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val metadataJob = uploadScope.launch {
                try {
                    val selection = withContext(Dispatchers.IO) {
                        collectPdfFilesFromFolder(context, treeUri)
                    }
                    pendingPdfUris = selection.files.map { it.uri }
                    pendingPdfNames = selection.files.map { it.fileName }
                    pendingPdfTitles = selection.files.map { it.relativeTitle }
                    pendingFolderImportName = selection.rootName
                    pendingFolderSkippedCount = selection.skippedCount
                } catch (cancelled: CancellationException) {
                    if (pendingFolderTreeUri == treeUri) {
                        releaseFolderReadPermission(context, treeUri)
                        pendingFolderTreeUri = null
                    }
                    throw cancelled
                } catch (error: Exception) {
                    if (pendingFolderTreeUri == treeUri) {
                        releaseFolderReadPermission(context, treeUri)
                        pendingFolderTreeUri = null
                    }
                    localPickerError = error.message ?: "Unable to read PDFs from the selected folder."
                } finally {
                    if (pickerMetadataJob === currentCoroutineContext()[Job]) {
                        pickerMetadataJob = null
                        isResolvingPickerMetadata = false
                    }
                }
            }
            pickerMetadataJob = metadataJob
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            localPickerError = null
            localPickerStatus = null
            if (uris.toSet().size != uris.size) {
                localPickerError = "The same PDF was selected more than once."
            } else {
                pickerMetadataJob?.cancel()
                releaseFolderReadPermission(context, pendingFolderTreeUri)
                pendingFolderTreeUri = null
                pendingPdfUris = null
                pendingPdfNames = emptyList()
                pendingPdfTitles = emptyList()
                pendingFolderImportName = null
                pendingFolderSkippedCount = 0
                isResolvingPickerMetadata = true
                val metadataJob = uploadScope.launch {
                    try {
                        val names = withContext(Dispatchers.IO) {
                            uris.mapIndexed { index, uri ->
                                var name = uri.lastPathSegment?.substringAfterLast('/')
                                    ?.takeIf { it.isNotBlank() } ?: "document-${index + 1}.pdf"
                                try {
                                    val cursor = context.contentResolver.query(uri, null, null, null, null)
                                    cursor?.use {
                                        if (it.moveToFirst()) {
                                            val column = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                            if (column >= 0) {
                                                name = it.getString(column)?.takeIf { value -> value.isNotBlank() } ?: name
                                            }
                                        }
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    // Keep the URI-derived fallback name if a provider omits metadata.
                                }
                                name
                            }
                        }
                        pendingPdfNames = names
                        pendingPdfTitles = emptyList()
                        pendingFolderImportName = null
                        pendingFolderSkippedCount = 0
                        pendingPdfUris = uris
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        localPickerError = "Unable to read selected PDF details. Choose the files again or use a different document provider."
                    } finally {
                        if (pickerMetadataJob === currentCoroutineContext()[Job]) {
                            pickerMetadataJob = null
                            isResolvingPickerMetadata = false
                        }
                    }
                }
                pickerMetadataJob = metadataJob
            }
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 1240.dp)
                .fillMaxWidth()
                .verticalScroll(ownerWorkspaceScrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            if (!uiState.isAuthenticated) {
                OwnerSignInCard(
                    uiState = effectiveUiState,
                    onServerUrlChange = onServerUrlChange,
                    onPassphraseChange = onPassphraseChange,
                    onSignIn = onSignIn,
                )
            } else {
                OwnerDashboardHeader(
                    uiState = effectiveUiState,
                    section = ownerWorkspaceSection,
                    onRefresh = onRefresh,
                    onOpenSecurityDialog = { showSecurityDialog = true },
                    onPickPdf = {
                        if (!effectiveUiState.isBusy && !isResolvingPickerMetadata && batchUploadJob?.isActive != true) {
                            ownerWorkspaceSection = OwnerWorkspaceSection.LIBRARY
                            ownerLibrarySection = OwnerLibrarySection.DOCUMENTS
                            pdfPickerLauncher.launch(arrayOf("application/pdf"))
                        }
                    },
                    onPickFolder = {
                        if (!effectiveUiState.isBusy && !isResolvingPickerMetadata && batchUploadJob?.isActive != true) {
                            ownerWorkspaceSection = OwnerWorkspaceSection.LIBRARY
                            ownerLibrarySection = OwnerLibrarySection.DOCUMENTS
                            folderPickerLauncher.launch(null)
                        }
                    },
                    isResolvingPickerMetadata = isResolvingPickerMetadata,
                    isBatchUploadActive = batchUploadJob?.isActive == true,
                    onSignOut = {
                        batchUploadJob?.cancel()
                        batchUploadJob = null
                        pickerMetadataJob?.cancel()
                        pickerMetadataJob = null
                        isResolvingPickerMetadata = false
                        pendingPdfUris = null
                        pendingPdfNames = emptyList()
                        pendingPdfTitles = emptyList()
                        pendingFolderImportName = null
                        releaseFolderReadPermission(context, pendingFolderTreeUri)
                        pendingFolderTreeUri = null
                        pendingFolderSkippedCount = 0
                        localPickerError = null
                        localPickerStatus = null
                        onSignOut()
                    },
                )
                FolioWorkspaceTabs(
                    labels = OwnerWorkspaceSection.values().map { it.title },
                    tabIds = OwnerWorkspaceSection.values().map { it.name.lowercase() },
                    selectedIndex = OwnerWorkspaceSection.values().indexOf(ownerWorkspaceSection),
                    navigationTag = "owner_workspace_navigation",
                    tabTagPrefix = "owner_section",
                    onSelect = { index ->
                        val section = OwnerWorkspaceSection.values().getOrElse(index) { OwnerWorkspaceSection.OVERVIEW }
                        ownerWorkspaceSection = section
                        if (section == OwnerWorkspaceSection.LIBRARY) {
                            ownerLibrarySection = OwnerLibrarySection.DOCUMENTS
                            openedFolderId = null
                        }
                    },
                )
                if (ownerWorkspaceSection == OwnerWorkspaceSection.OVERVIEW) {
                    OwnerOverviewCard(
                        uiState = effectiveUiState,
                        searchQuery = ownerLibrarySearch,
                        onSearchQueryChange = { ownerLibrarySearch = it.take(100) },
                        onOpenLibrary = {
                            ownerWorkspaceSection = OwnerWorkspaceSection.LIBRARY
                            ownerLibrarySection = OwnerLibrarySection.DOCUMENTS
                            openedFolderId = null
                        },
                        onOpenActivity = { ownerWorkspaceSection = OwnerWorkspaceSection.ACTIVITY },
                        onOpenStorage = { ownerWorkspaceSection = OwnerWorkspaceSection.STORAGE },
                        onOpenProfile = { ownerWorkspaceSection = OwnerWorkspaceSection.PROFILE },
                    )
                    if (uiState.documents.isEmpty() && uiState.folders.isEmpty() && !effectiveUiState.isBusy) {
                        EditorialCard(modifier = Modifier.testTag("owner_empty_library_state")) {
                            Text("No Protected Documents Yet", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Your private library is ready. Upload a PDF to protect it and create a single-use, device-bound activation code.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (ownerWorkspaceSection == OwnerWorkspaceSection.PROFILE) {
                    OwnerProfileCard(
                        uiState = effectiveUiState,
                        onOpenSecurityDialog = { showSecurityDialog = true },
                    )
                }

                if (isResolvingPickerMetadata) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Reading selected PDF details…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                localPickerError?.let { BannerNotice(message = it, isError = true) }
                localPickerStatus?.let { BannerNotice(message = it, isError = false) }
                uiState.errorBanner?.let { BannerNotice(message = it, isError = true) }
                uiState.statusBanner?.takeIf { localPickerStatus == null }?.let { BannerNotice(message = it, isError = false) }
                if (uiState.isBusy && batchUploadJob?.isActive != true && uiState.uploadProgressPercent == null) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().testTag("owner_operation_progress"),
                    )
                    Text(
                        "Working on your request…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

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

                if (ownerWorkspaceSection == OwnerWorkspaceSection.LIBRARY) {
                if (uiState.documents.isEmpty() && uiState.folders.isEmpty() && !effectiveUiState.isBusy) {
                    EditorialCard(modifier = Modifier.testTag("owner_empty_library_state")) {
                        Text(
                            text = "No Protected Documents Yet",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.testTag("owner_empty_library_title"),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Select PDFs or import a folder above. FolioVault prepares each document on the server before it becomes available to recipients.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    if (batchUploadJob?.isActive == true || batchUploadProgress != null) {
                        if (batchUploadProgress != null) {
                            LinearProgressIndicator(
                                progress = batchUploadProgress!!.coerceIn(0f, 1f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        contentDescription = "Batch upload progress"
                                        progressBarRangeInfo = ProgressBarRangeInfo(
                                            batchUploadProgress!!.coerceIn(0f, 1f),
                                            0f..1f,
                                        )
                                    },
                            )
                            Text(
                                "${batchUploadLabel.orEmpty()} • ${(batchUploadProgress!!.coerceIn(0f, 1f) * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { contentDescription = "Preparing batch upload" },
                            )
                            Text(
                                batchUploadLabel ?: "Preparing selected PDFs…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        TextButton(
                            onClick = {
                                val activeJob = batchUploadJob
                                if (activeJob?.isActive == true) {
                                    batchUploadLabel = "Stopping batch…"
                                    localPickerError = "Batch upload is stopping. Files completed before stopping remain uploaded."
                                    activeJob.cancel()
                                }
                            },
                            enabled = batchUploadJob?.isActive == true && batchUploadLabel != "Stopping batch…",
                            modifier = Modifier.testTag("owner_stop_batch_upload"),
                        ) { Text(if (batchUploadLabel == "Stopping batch…") "Stopping…" else "Stop batch") }
                    }
                    if (uiState.uploadProgressPercent != null) {
                        LinearProgressIndicator(
                            progress = uiState.uploadProgressPercent.coerceIn(0, 100) / 100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    contentDescription = "Single PDF upload progress"
                                    progressBarRangeInfo = ProgressBarRangeInfo(
                                        uiState.uploadProgressPercent.coerceIn(0, 100) / 100f,
                                        0f..1f,
                                    )
                                },
                        )
                        Text(
                            "${uiState.uploadProgressPercent}% • ${uiState.uploadProgressText.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                    FolioWorkspaceTabs(
                        labels = OwnerLibrarySection.values().map { it.title },
                        tabIds = OwnerLibrarySection.values().map { it.name.lowercase() },
                        selectedIndex = OwnerLibrarySection.values().indexOf(ownerLibrarySection),
                        navigationTag = "owner_library_navigation",
                        tabTagPrefix = "owner_library",
                        onSelect = { index ->
                            val section = OwnerLibrarySection.values().getOrElse(index) { OwnerLibrarySection.DOCUMENTS }
                            ownerLibrarySection = section
                            if (section == OwnerLibrarySection.FOLDERS) openedFolderId = null
                        },
                    )
                }
                if (ownerWorkspaceSection == OwnerWorkspaceSection.ACTIVITY) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Access Renewal Requests (${uiState.renewalRequests.size})", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onRefreshRenewalRequests, enabled = !effectiveUiState.isBusy) { Text("Refresh") }
                    }
                    if (uiState.renewalRequests.isEmpty()) {
                        Text("No pending renewal requests.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    uiState.renewalRequests.forEach { renewal ->
                        EditorialCard {
                            Text(
                                renewal.documentTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Recipient: ${renewal.recipientLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Device: ${renewal.deviceLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text("Requested: ${renewal.requestedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Approval extends this specific grant by 24 hours. It does not approve any other PDF or device.", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onDecideRenewalRequest(renewal.requestId, true) },
                                    enabled = !effectiveUiState.isBusy,
                                ) { Text("Approve") }
                                OutlinedButton(
                                    onClick = { onDecideRenewalRequest(renewal.requestId, false) },
                                    enabled = !effectiveUiState.isBusy,
                                ) { Text("Reject") }
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Notifications (${uiState.notifications.count { !it.isRead }})", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onRefreshNotifications, enabled = !effectiveUiState.isBusy) { Text("Refresh") }
                    }
                    if (uiState.notifications.isEmpty()) {
                        EditorialCard {
                            Text("You're all caught up", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Owner notifications about access, renewals and document updates will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    uiState.notifications.forEach { notification ->
                        EditorialCard {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(notification.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                if (!notification.isRead) {
                                    SecurityStatusPill(label = "NEW", tone = PillTone.COBALT)
                                }
                            }
                            Text(notification.body, style = MaterialTheme.typography.bodySmall)
                            Text(notification.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!notification.isRead) {
                                    TextButton(onClick = { onMarkNotificationRead(notification.notificationId) }) { Text("Mark Read") }
                                }
                                TextButton(
                                    onClick = {
                                        if (!notification.isRead) onMarkNotificationRead(notification.notificationId)
                                        if (notification.notificationType == "RENEWAL_REQUEST" && !notification.relatedId.isNullOrBlank()) {
                                            pendingRenewalNotificationId = notification.relatedId
                                        } else {
                                            onOpenNotification(notification)
                                        }
                                    },
                                    modifier = Modifier.testTag("owner_notification_open_${notification.notificationId}"),
                                ) { Text("Open") }
                            }
                        }
                    }
                    AccessHistoryCard(
                        history = uiState.accessHistory,
                        isBusy = effectiveUiState.isBusy,
                        onRefresh = onRefreshHistory,
                        onClearRequest = { showClearHistoryConfirmation = true },
                    )
                }
                if (ownerWorkspaceSection == OwnerWorkspaceSection.LIBRARY &&
                    ownerLibrarySection == OwnerLibrarySection.FOLDERS
                ) {
                    val libraryQuery = ownerLibrarySearch.trim().lowercase()
                    OutlinedTextField(
                        value = ownerLibrarySearch,
                        onValueChange = { ownerLibrarySearch = it.take(100) },
                        modifier = Modifier.fillMaxWidth().testTag("owner_folder_search"),
                        singleLine = true,
                        label = { Text("Search folders or PDFs") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (ownerLibrarySearch.isNotBlank()) {
                                TextButton(onClick = { ownerLibrarySearch = "" }) { Text("Clear") }
                            }
                        },
                    )
                    val selectedFolder = uiState.folders.firstOrNull { it.folderId == openedFolderId }
                    if (selectedFolder != null) {
                        TextButton(onClick = { openedFolderId = null }, modifier = Modifier.testTag("owner_folder_back")) {
                            Text("← All folders")
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(selectedFolder?.name ?: "Folders", style = MaterialTheme.typography.titleLarge)
                        if (selectedFolder == null) {
                            OutlinedButton(onClick = { showCreateFolderDialog = true }, enabled = !effectiveUiState.isBusy) {
                                Text("Create Folder")
                            }
                        }
                    }
                    Text(
                        "Organize PDFs into recipient packs. Assigning a folder creates a separate device-bound grant and one-time code for every PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onRefreshFolders,
                        enabled = !effectiveUiState.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Refresh Folders") }
                    if (uiState.folders.isEmpty()) {
                        EditorialCard {
                            Text("Your folder space is ready", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Create a folder to group PDFs into recipient packs. You can assign documents after the folder is created.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { showCreateFolderDialog = true },
                                enabled = !effectiveUiState.isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("owner_empty_folder_create"),
                            ) {
                                Text("Create your first folder")
                            }
                        }
                    }
                    val matchingFolders = uiState.folders.filter { folder ->
                        libraryQuery.isBlank() || folder.name.lowercase().contains(libraryQuery) ||
                            folder.documents.any { it.title.lowercase().contains(libraryQuery) }
                    }
                    val visibleFolders = if (selectedFolder == null) matchingFolders else listOf(selectedFolder)
                    if (libraryQuery.isNotBlank() && matchingFolders.isEmpty()) {
                        EditorialCard(modifier = Modifier.testTag("owner_folder_no_results")) {
                            Text("No matching folders", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Try another folder or PDF name, or clear your search.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { ownerLibrarySearch = "" }) {
                                Text("Clear search")
                            }
                        }
                    }
                    if (selectedFolder != null && selectedFolder.documents.isEmpty()) {
                        Text("This folder is empty.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (
                        selectedFolder != null && libraryQuery.isNotBlank() &&
                        !selectedFolder.name.lowercase().contains(libraryQuery) &&
                        selectedFolder.documents.none { it.title.lowercase().contains(libraryQuery) }
                    ) {
                        Text("No PDFs in this folder match your search.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    visibleFolders.forEach { folder ->
                        val folderDocumentIds = folder.documents.map { it.documentId }.toSet()
                        val folderStorageFiles = uiState.storageInventory?.files.orEmpty().filter {
                            it.isRegistered && it.documentId != null && it.documentId in folderDocumentIds
                        }
                        EditorialCard {
                            val disabledPdfCount = folder.documents.count { !it.isEnabled }
                            if (selectedFolder == null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Icon(
                                            Icons.Outlined.FolderOpen,
                                            contentDescription = "Folder",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(12.dp).size(24.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(folder.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${folder.pdfCount} PDF(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            } else {
                                Text("${folder.pdfCount} PDF(s)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            if (disabledPdfCount > 0) {
                                Text(
                                    "${disabledPdfCount} disabled PDF(s) must be enabled before this folder can be assigned.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Text(
                                if (uiState.storageInventory == null) {
                                    "Storage mapping not loaded • Refresh Storage & privacy"
                                } else {
                                    "${folderStorageFiles.size} storage object(s) • ${formatStorageBytes(folderStorageFiles.sumOf { it.sizeBytes })}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            var folderActionsExpanded by remember(folder.folderId) { mutableStateOf(false) }
                            Row(
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (selectedFolder == null) {
                                    TextButton(
                                        onClick = { openedFolderId = folder.folderId },
                                        modifier = Modifier.testTag("owner_folder_open_${folder.folderId}"),
                                    ) {
                                        Text("Open folder")
                                    }
                                }
                                androidx.compose.material3.IconButton(
                                    onClick = { folderActionsExpanded = true },
                                    modifier = Modifier.testTag("owner_folder_actions_${folder.folderId}"),
                                ) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "Folder actions")
                                }
                                androidx.compose.material3.DropdownMenu(
                                    expanded = folderActionsExpanded,
                                    onDismissRequest = { folderActionsExpanded = false },
                                ) {
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("Rename") },
                                        onClick = {
                                            folderActionsExpanded = false
                                            pendingRenameFolder = folder
                                            renameFolderName = folder.name
                                        },
                                    )
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("Assign to Recipient") },
                                        enabled = folder.pdfCount > 0 && folder.documents.all { it.isEnabled } && !effectiveUiState.isBusy,
                                        onClick = {
                                            folderActionsExpanded = false
                                            pendingAssignFolder = folder
                                            folderRecipientName = ""
                                        },
                                    )
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            folderActionsExpanded = false
                                            pendingDeleteFolder = folder
                                        },
                                    )
                                }
                            }
                            if (selectedFolder != null) {
                            folder.documents.filter { item ->
                                libraryQuery.isBlank() ||
                                    folder.name.lowercase().contains(libraryQuery) ||
                                    item.title.lowercase().contains(libraryQuery)
                            }.forEach { item ->
                                HorizontalDivider()
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyMedium)
                                        Text("${item.pageCount} pages • ${(item.fileSizeBytes / 1024).coerceAtLeast(1)} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            if (item.isEnabled) "PDF enabled" else "PDF disabled",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.isEnabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                        )
                                        if (item.grants.isEmpty()) {
                                            Text("Not assigned to a recipient", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        item.grants.forEach { grant ->
                                            Text(
                                                "Recipient: ${grant.recipientLabel} • ${if (grant.isRevoked) "Grant revoked" else "Grant active"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (grant.isRevoked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (grant.devices.isEmpty()) {
                                                Text("No approved device bound", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            grant.devices.forEach { device ->
                                                val deviceStatus = folderDeviceStatus(device)
                                                Text(
                                                    "Device: ${device.deviceLabel} • $deviceStatus",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (deviceStatus == "Approved") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                    }
                                    TextButton(onClick = { onRemoveDocumentFromFolder(folder.folderId, item.documentId) }, enabled = !effectiveUiState.isBusy) {
                                        Text("Remove")
                                    }
                                }
                            }
                            }
                        }
                    }
                    if (selectedFolder == null && uiState.folders.isNotEmpty()) {
                        val folderedDocumentIds = uiState.folders.flatMap { it.documents }.map { it.documentId }.toSet()
                        val unfiledDocuments = uiState.documents.filter { it.documentId !in folderedDocumentIds }
                        if (unfiledDocuments.isNotEmpty()) {
                            Text("Unfiled PDFs", style = MaterialTheme.typography.titleMedium)
                            unfiledDocuments.forEach { doc ->
                                EditorialCard {
                                    Text(doc.title, style = MaterialTheme.typography.bodyMedium)
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        uiState.folders.forEach { folder ->
                                            TextButton(
                                                onClick = { onMoveDocumentToFolder(folder.folderId, doc.documentId) },
                                                enabled = !effectiveUiState.isBusy,
                                                modifier = Modifier.testTag("owner_move_document_${doc.documentId}_to_${folder.folderId}"),
                                            ) { Text("Move to ${folder.name}") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (ownerWorkspaceSection == OwnerWorkspaceSection.LIBRARY &&
                    ownerLibrarySection == OwnerLibrarySection.DOCUMENTS
                ) {
                    val libraryQuery = ownerLibrarySearch.trim().lowercase()
                    OutlinedTextField(
                        value = ownerLibrarySearch,
                        onValueChange = { ownerLibrarySearch = it.take(100) },
                        modifier = Modifier.fillMaxWidth().testTag("owner_document_search"),
                        singleLine = true,
                        label = { Text("Search PDFs or recipients") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (ownerLibrarySearch.isNotBlank()) {
                                TextButton(onClick = { ownerLibrarySearch = "" }) { Text("Clear") }
                            }
                        },
                    )
                    val filteredDocuments = uiState.documents.filter { doc ->
                        libraryQuery.isBlank() || doc.title.lowercase().contains(libraryQuery) ||
                            doc.recipientLabel.lowercase().contains(libraryQuery) ||
                            doc.ownerNote.lowercase().contains(libraryQuery)
                    }
                    if (libraryQuery.isNotBlank() && filteredDocuments.isEmpty()) {
                        EditorialCard(modifier = Modifier.testTag("owner_document_no_results")) {
                            Text("No matching PDFs", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Try another title, recipient or Owner note, or clear your search.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { ownerLibrarySearch = "" }) {
                                Text("Clear search")
                            }
                        }
                    }
                    Text(
                        text = "Server File Library • ${filteredDocuments.size} PDF(s)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    filteredDocuments.forEach { doc ->
                        OwnerDocumentCard(
                            doc = doc,
                            isBusy = effectiveUiState.isBusy,
                            countdownNowEpochMillis = countdownNowEpochMillis,
                            onGenerateCode = { onGenerateCode(doc.documentId) },
                            onCreateRecipientGrant = { label -> onCreateRecipientGrant(doc.documentId, label) },
                            onReissueGrantCode = onReissueGrantCode,
                            onRevokeRecipientGrant = onRevokeRecipientGrant,
                            onToggleEnabled = { onToggleDocumentAccess(doc.documentId, !doc.isEnabled) },
                            onDeleteDocument = { onDeleteDocument(doc.documentId) },
                            onRevokeDevice = onRevokeDevice,
                            onResetCaptureRestriction = onResetCaptureRestriction,
                        )
                    }
                }

                // Recipient conversations are managed in the dedicated Chats inbox.


                if (ownerWorkspaceSection == OwnerWorkspaceSection.STORAGE) {
                StorageInventoryCard(
                    inventory = uiState.storageInventory,
                    isBusy = effectiveUiState.isBusy,
                    onRefresh = onRefreshStorage,
                    onDeleteOrphan = { pendingOrphanDeleteKey = it },
                )

                }
            }
        }
    }

    pendingPdfUris?.let { uris ->
        val folderImportName = pendingFolderImportName
        val folderTitles = pendingPdfTitles.toList()
        val selectedFileNames = pendingPdfNames.toList()
        val folderTreeUri = pendingFolderTreeUri
        val folderSkippedCount = pendingFolderSkippedCount
        UploadPdfMetadataDialog(
            fileNames = if (folderImportName != null) folderTitles else pendingPdfNames,
            folderImportName = folderImportName,
            onDismiss = {
                releaseFolderReadPermission(context, pendingFolderTreeUri)
                pendingFolderTreeUri = null
                pendingPdfUris = null
                pendingPdfNames = emptyList()
                pendingPdfTitles = emptyList()
                pendingFolderImportName = null
                pendingFolderSkippedCount = 0
            },
            onConfirm = { title, recipientLabel, ownerNote ->
                pendingPdfUris = null
                pendingPdfNames = emptyList()
                pendingPdfTitles = emptyList()
                pendingFolderImportName = null
                pendingFolderSkippedCount = 0
                val uploadJob = uploadScope.launch {
                    try {
                        localPickerError = null
                        localPickerStatus = null
                        batchUploadLabel = "Checking selected PDFs…"
                        // ContentResolver metadata queries can block for remote document providers.
                    // Run the entire preflight off the UI thread, while keeping Compose state
                    // updates on the launcher's main coroutine.
                    val (sizes, metadataError) = withContext(Dispatchers.IO) {
                        val collected = ArrayList<Long>(uris.size)
                        var error: String? = null
                        for (index in uris.indices) {
                            val uri = uris[index]
                            val fileName = selectedFileNames.getOrNull(index) ?: "document-${index + 1}.pdf"
                            val size = try {
                                var reportedSize = -1L
                                val cursor = context.contentResolver.query(uri, null, null, null, null)
                                cursor?.use {
                                    if (it.moveToFirst()) {
                                        val sizeColumn = it.getColumnIndex(OpenableColumns.SIZE)
                                        if (sizeColumn >= 0 && !it.isNull(sizeColumn)) reportedSize = it.getLong(sizeColumn)
                                    }
                                }
                                if (reportedSize <= 0L) {
                                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                                        if (afd.length > 0L) reportedSize = afd.length
                                    }
                                }
                                reportedSize
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                -1L
                            }
                            if (size <= 0L) {
                                error = "Unable to read exact file-size metadata for '$fileName'. Choose a PDF provider that exposes its size."
                                break
                            }
                            if (size > MAX_UPLOAD_BYTES) {
                                error = "'$fileName' exceeds the 20 MB per-PDF limit. No files were uploaded."
                                break
                            }
                            collected.add(size)
                        }
                        collected to error
                    }
                    if (metadataError != null) {
                        localPickerError = metadataError
                        return@launch
                    }
                    var totalBytes = 0L
                    for (size in sizes) {
                        if (size > Long.MAX_VALUE - totalBytes) {
                            localPickerError = "The selected batch total is too large to track safely. No files were uploaded."
                            return@launch
                        }
                        totalBytes += size
                    }

                    var importedFolderId: String? = null
                    if (folderImportName != null) {
                        val existingNames = latestUiState.folders.map { it.name }.toSet()
                        val baseName = folderImportName.trim().take(72).ifBlank { "Imported folder" }
                        var targetName = baseName
                        var suffix = 2
                        while (targetName in existingNames) {
                            targetName = "${baseName.take(64)} (${suffix++})"
                        }
                        batchUploadLabel = "Creating library folder • $targetName"
                        onCreateFolder(targetName)
                        val createdFolder = withTimeoutOrNull(30_000L) {
                            snapshotFlow { latestUiState.folders.firstOrNull { it.name == targetName } }
                                .filterNotNull()
                                .first()
                        }
                        if (createdFolder == null) {
                            localPickerError = "The PDFs were not uploaded because the destination folder could not be created. Check the Owner server connection and retry."
                            return@launch
                        }
                        importedFolderId = createdFolder.folderId
                    }

                    var completedBytes = 0L
                    batchUploadProgress = 0f
                    batchUploadLabel = "Preparing ${uris.size} PDF(s)"
                    for (index in uris.indices) {
                        val uri = uris[index]
                        val fileName = selectedFileNames.getOrNull(index) ?: "document-${index + 1}.pdf"
                        val expectedSize = sizes[index]
                        if (expectedSize > MAX_UPLOAD_BYTES) {
                            localPickerError = "'$fileName' exceeds the 20 MB per-PDF limit. The remaining files were not uploaded."
                            break
                        }
                        val readResult = withContext(Dispatchers.IO) {
                            try {
                                context.contentResolver.openInputStream(uri)?.use {
                                    readPdfBytesBounded(it, MAX_UPLOAD_BYTES, expectedSize.toInt())
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                null
                            }
                        }
                        if (readResult?.exceededLimit == true) {
                            localPickerError = "'$fileName' exceeds the 20 MB per-PDF limit. The remaining files were not uploaded."
                            break
                        }
                        val bytes = readResult?.bytes
                        if (bytes == null || bytes.isEmpty()) {
                            bytes?.fill(0)
                            localPickerError = "Unable to read '$fileName'. The remaining files were not uploaded."
                            break
                        }
                        if (bytes.size.toLong() != expectedSize) {
                            bytes.fill(0)
                            localPickerError = "The size of '$fileName' changed after selection. The batch was stopped to keep progress accurate."
                            break
                        }
                        if (bytes.size > MAX_UPLOAD_BYTES) {
                            bytes.fill(0)
                            localPickerError = "'$fileName' exceeds the 20 MB per-PDF limit. The remaining files were not uploaded."
                            break
                        }
                        val documentTitle = folderTitles.getOrNull(index)
                            ?: if (uris.size == 1) title.trim() else fileName.removeSuffix(".pdf").removeSuffix(".PDF")
                        batchUploadLabel = "File ${index + 1}/${uris.size}: $fileName"
                        val success = try {
                            onUploadPdf(bytes, fileName, documentTitle, recipientLabel, ownerNote) { sent, _ ->
                                batchUploadProgress = batchUploadProgressFraction(completedBytes, sent, totalBytes)
                                batchUploadLabel = "Overall ${(batchUploadProgress!! * 100).toInt()}% • File ${index + 1}/${uris.size} • $fileName • $sent / $expectedSize bytes"
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            false
                        } finally {
                            // The request has completed or failed; release the in-memory PDF payload.
                            bytes.fill(0)
                        }
                        if (!success) {
                            localPickerError = "Upload stopped at '$fileName'. Earlier files remain uploaded; no automatic retry was attempted."
                            break
                        }
                        completedBytes = if (expectedSize > totalBytes - completedBytes) totalBytes else completedBytes + expectedSize
                        batchUploadProgress = batchUploadProgressFraction(completedBytes, 0L, totalBytes)

                        val destinationFolderId = importedFolderId
                        if (destinationFolderId != null) {
                            val uploadedDocument = withTimeoutOrNull(30_000L) {
                                snapshotFlow { latestUiState.documents.firstOrNull { it.title == documentTitle } }
                                    .filterNotNull()
                                    .first()
                            }
                            if (uploadedDocument == null) {
                                localPickerError = "'$fileName' uploaded, but the library record did not refresh in time. The remaining folder import was stopped."
                                break
                            }
                            onMoveDocumentToFolder(destinationFolderId, uploadedDocument.documentId)
                            val filed = withTimeoutOrNull(30_000L) {
                                snapshotFlow {
                                    latestUiState.folders.firstOrNull { it.folderId == destinationFolderId }
                                        ?.documents?.any { it.documentId == uploadedDocument.documentId } == true
                                }.first { it }
                            } == true
                            if (!filed) {
                                localPickerError = "'$fileName' uploaded, but could not be filed into '$folderImportName'. The remaining folder import was stopped."
                                break
                            }
                        }
                    }
                    if (completedBytes == totalBytes && localPickerError == null) {
                        localPickerStatus = when {
                            folderImportName != null && folderSkippedCount > 0 ->
                                "Folder import completed. $folderSkippedCount non-PDF item(s) were skipped; all selected PDFs are ready."
                            folderImportName != null ->
                                "Folder import completed. All selected PDFs are ready."
                            uris.size > 1 ->
                                "Batch upload completed. All ${uris.size} selected PDFs are ready."
                            else ->
                                "Upload completed. The PDF is ready in your library."
                        }
                    }
                    } finally {
                        // Cancellation (including Owner sign-out) must not leave stale local progress visible.
                        batchUploadProgress = null
                        batchUploadLabel = null
                        releaseFolderReadPermission(context, folderTreeUri)
                        if (pendingFolderTreeUri == folderTreeUri) pendingFolderTreeUri = null
                        if (batchUploadJob === currentCoroutineContext()[Job]) {
                            batchUploadJob = null
                        }
                    }
                }
                batchUploadJob = uploadJob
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
                    enabled = !effectiveUiState.isBusy,
                ) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingOrphanDeleteKey = null }) { Text("Cancel") }
            },
        )
    }

    pendingRenewalNotificationId?.let { requestId ->
        val renewal = uiState.renewalRequests.firstOrNull { it.requestId == requestId }
        AlertDialog(
            onDismissRequest = { pendingRenewalNotificationId = null },
            title = { Text("Review renewal request") },
            text = {
                if (renewal == null) {
                    Text("This request is no longer pending. Refresh renewal requests to see the latest status.")
                } else {
                    Text(
                        "${renewal.recipientLabel} requested 24-hour access renewal for '${renewal.documentTitle}' on ${renewal.deviceLabel}. Approving extends only this grant and device.",
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRenewalNotificationId = null
                        if (renewal != null) onDecideRenewalRequest(requestId, true)
                    },
                    enabled = !effectiveUiState.isBusy && renewal != null,
                ) { Text(if (renewal == null) "Close" else "Approve 24 hours") }
            },
            dismissButton = {
                if (renewal != null) {
                    TextButton(
                        onClick = {
                            pendingRenewalNotificationId = null
                            onDecideRenewalRequest(requestId, false)
                        },
                        enabled = !effectiveUiState.isBusy,
                    ) { Text("Reject") }
                }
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
                    enabled = !effectiveUiState.isBusy,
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

    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it.take(180) },
                    label = { Text("Folder name") },
                    supportingText = { Text("${newFolderName.length}/180") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCreateFolderDialog = false
                        onCreateFolder(newFolderName)
                        newFolderName = ""
                    },
                    enabled = newFolderName.trim().isNotEmpty(),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") } },
        )
    }

    pendingRenameFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { pendingRenameFolder = null },
            title = { Text("Rename Folder") },
            text = {
                OutlinedTextField(
                    value = renameFolderName,
                    onValueChange = { renameFolderName = it.take(180) },
                    label = { Text("Folder name") },
                    supportingText = { Text("${renameFolderName.length}/180") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRenameFolder = null
                        onRenameFolder(folder.folderId, renameFolderName)
                    },
                    enabled = renameFolderName.trim().isNotEmpty(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { pendingRenameFolder = null }) { Text("Cancel") } },
        )
    }

    pendingDeleteFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            title = { Text("Delete Folder?") },
            text = {
                Text("Delete '${folder.name}'? The folder container will be removed, but its PDFs and existing recipient grants will be preserved and moved to Unfiled.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteFolder = null
                        onDeleteFolder(folder.folderId)
                    },
                ) { Text("Delete Folder", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteFolder = null }) { Text("Cancel") } },
        )
    }

    pendingAssignFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { pendingAssignFolder = null },
            title = { Text("Assign Folder to Recipient") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${folder.name}: ${folder.pdfCount} PDF(s). Each PDF gets a separate grant and activation code.")
                    OutlinedTextField(
                        value = folderRecipientName,
                        onValueChange = { folderRecipientName = it.take(120) },
                        label = { Text("Recipient label") },
                        supportingText = { Text("${folderRecipientName.length}/120") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingAssignFolder = null
                        onAssignFolderToRecipient(folder.folderId, folderRecipientName)
                    },
                    enabled = folderRecipientName.trim().isNotEmpty() && !effectiveUiState.isBusy,
                ) { Text("Create Grants") }
            },
            dismissButton = { TextButton(onClick = { pendingAssignFolder = null }) { Text("Cancel") } },
        )
    }

    uiState.latestFolderAssignment?.let { assignment ->
        AlertDialog(
            onDismissRequest = onDismissFolderAssignment,
            title = { Text("One-Time Activation Codes") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Share these codes privately with the approved recipient. They are shown only once.")
                    assignment.pdfs.forEach { pdf ->
                        Text(pdf.title, style = MaterialTheme.typography.labelLarge)
                        Text(pdf.activationCode, fontFamily = MonoCode, color = MaterialTheme.colorScheme.primary)
                        Text("Ref: ${pdf.activationRef} • Expires: ${pdf.expiresAt}", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(assignment.pdfs.joinToString("\n") { "${it.title}: ${it.activationCode}" }))
                        },
                    ) { Text("Copy All Codes") }
                }
            },
            confirmButton = { TextButton(onClick = onDismissFolderAssignment) { Text("Done") } },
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
        } else if (history.events.isEmpty() && history.totalCount == 0) {
            Text(
                "No access events recorded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (history.events.isEmpty()) {
            Text(
                "The server reports recorded events, but none are available in this response. Refresh to try again.",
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
internal fun StorageInventoryCard(
    inventory: com.example.data.OwnerStorageInventoryDto?,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onDeleteOrphan: (String) -> Unit,
) {
    var showObjectDetails by remember { mutableStateOf(false) }
    EditorialCard {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Storage & privacy", style = MaterialTheme.typography.titleMedium)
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
                if (quota > 0L) {
                    val usageFraction = (inventory.totalSizeBytes.toDouble() / quota.toDouble())
                        .coerceIn(0.0, 1.0).toFloat()
                    LinearProgressIndicator(
                        progress = usageFraction,
                        modifier = Modifier.fillMaxWidth().height(8.dp).semantics {
                            contentDescription = "Storage usage ${(usageFraction * 100).toInt()} percent"
                            progressBarRangeInfo = ProgressBarRangeInfo(usageFraction, 0f..1f)
                        }.testTag("owner_storage_quota_progress"),
                    )
                    Text(
                        "${(usageFraction * 100).toInt()}% of reported quota used",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            inventory.quotaLabel?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${inventory.fileCount} registered document object(s) • ${inventory.objectCount} total storage object(s) • ${inventory.untrackedFileCount} unregistered",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Raw encrypted storage names are hidden from the main view. Registered PDFs are managed from the document library.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { showObjectDetails = !showObjectDetails }) {
                Text(if (showObjectDetails) "Hide advanced object details" else "Show advanced object details")
            }

            if (showObjectDetails && inventory.files.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("No document objects are currently stored.", style = MaterialTheme.typography.bodyMedium)
            } else if (showObjectDetails) {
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
                        val folderLabel = when {
                            !file.isRegistered -> "Unregistered"
                            file.folderName.isNullOrBlank() -> "Unfiled"
                            else -> file.folderName
                        }
                        Text(
                            "Folder: $folderLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            if (file.isRegistered) {
                                "Registered PDF • use its document card to delete safely"
                            } else {
                                "Unregistered encrypted object • review before deletion"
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
    var revealPassphrase by rememberSaveable { mutableStateOf(false) }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        EditorialCard(modifier = Modifier.widthIn(max = 520.dp)) {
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
            visualTransformation = if (revealPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { revealPassphrase = !revealPassphrase }) {
                    Icon(
                        imageVector = if (revealPassphrase) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (revealPassphrase) "Hide Owner passphrase" else "Show Owner passphrase",
                    )
                }
            },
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
                Text(if (uiState.isSigningOut) "Signing out..." else "Authenticating...")
            } else {
                Text(stringResource(R.string.owner_signin_cta))
            }
        }
    }
}
}

@Composable
private fun OwnerDashboardHeader(
    uiState: OwnerUiState,
    section: OwnerWorkspaceSection,
    onRefresh: () -> Unit,
    onOpenSecurityDialog: () -> Unit,
    onPickPdf: () -> Unit,
    onPickFolder: () -> Unit,
    isResolvingPickerMetadata: Boolean,
    isBatchUploadActive: Boolean,
    onSignOut: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PremiumWorkspaceHero(
            kicker = "OWNER WORKSPACE",
            title = when (section) {
                OwnerWorkspaceSection.OVERVIEW -> "Your vault at a glance"
                OwnerWorkspaceSection.LIBRARY -> "Protected library"
                OwnerWorkspaceSection.ACTIVITY -> "Access & activity"
                OwnerWorkspaceSection.STORAGE -> "Storage & privacy"
                OwnerWorkspaceSection.PROFILE -> "Owner profile"
            },
            subtitle = when (section) {
                OwnerWorkspaceSection.OVERVIEW -> "A clear view of protected documents, recipient access and recent activity."
                OwnerWorkspaceSection.LIBRARY -> "Organize PDFs into folders and manage each recipient's device-bound access."
                OwnerWorkspaceSection.ACTIVITY -> "Review renewal requests, notifications and recorded document access."
                OwnerWorkspaceSection.STORAGE -> "Review private storage usage and registered encrypted objects."
                OwnerWorkspaceSection.PROFILE -> "Manage Owner identity, credential security and active sessions."
            },
            statusLabel = "Owner session • Credential v${uiState.credentialVersion}",
            statusTone = PillTone.EMERALD,
        )
        Row(
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (section == OwnerWorkspaceSection.OVERVIEW || section == OwnerWorkspaceSection.LIBRARY) {
                IconButton(
                    onClick = onRefresh,
                    enabled = !uiState.isBusy,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh documents")
                }
            }
            IconButton(
                onClick = onOpenSecurityDialog,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Outlined.LockReset, contentDescription = "Admin security settings")
            }
            IconButton(
                onClick = onSignOut,
                enabled = !uiState.isBusy && !isBatchUploadActive,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
            }
        }
        if (section == OwnerWorkspaceSection.OVERVIEW || section == OwnerWorkspaceSection.LIBRARY) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compactActions = maxWidth < 430.dp
                val actionArrangement = if (compactActions) Arrangement.spacedBy(8.dp) else Arrangement.spacedBy(10.dp)
                if (compactActions) {
                    Column(verticalArrangement = actionArrangement, modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onPickPdf,
                            enabled = !uiState.isBusy && !isResolvingPickerMetadata,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("owner_upload_pdf_button"),
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.owner_upload_cta), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPickFolder,
                            enabled = !uiState.isBusy && !isResolvingPickerMetadata,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("owner_upload_folder_button"),
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload folder", maxLines = 1)
                        }
                    }
                } else {
                    Row(horizontalArrangement = actionArrangement, modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onPickPdf,
                            enabled = !uiState.isBusy && !isResolvingPickerMetadata,
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("owner_upload_pdf_button"),
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.owner_upload_cta), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPickFolder,
                            enabled = !uiState.isBusy && !isResolvingPickerMetadata,
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("owner_upload_folder_button"),
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload folder", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerOverviewCard(
    uiState: OwnerUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenProfile: () -> Unit,
) {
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
    val activeReaders = uiState.documents.sumOf { document ->
        if (!document.isEnabled) 0
        else document.boundDevices.count { !it.isRevoked && it.isActivelyReading }
    }
    val pendingRenewals = uiState.renewalRequests.count { it.status.equals("pending", ignoreCase = true) }
    val inventory = uiState.storageInventory

    FolioGlassPanel {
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
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth().testTag("owner_dashboard_search"),
            singleLine = true,
            label = { Text("Search documents or folders") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                TextButton(onClick = onOpenLibrary, enabled = searchQuery.isNotBlank()) {
                    Text("Search")
                }
            },
        )
        val metrics = listOf(
            OwnerMetricData(
                label = "REGISTERED PDFS",
                value = uiState.documents.size.toString(),
                detail = "Owner library records",
                icon = Icons.Outlined.Description,
            ),
            OwnerMetricData(
                label = "ACTIVE GRANTS",
                value = activeGrants.toString(),
                detail = "Recipient assignments",
                icon = Icons.Outlined.Key,
            ),
            OwnerMetricData(
                label = "BOUND DEVICES",
                value = activeDevices.toString(),
                detail = "Registered keys",
                icon = Icons.Outlined.PhoneAndroid,
            ),
            OwnerMetricData(
                label = "STORAGE USED",
                value = inventory?.let { formatStorageBytes(it.totalSizeBytes) } ?: "—",
                detail = inventory?.let { "${it.objectCount} total object(s)" } ?: "Waiting for inventory",
                icon = Icons.Outlined.Dns,
            ),
            OwnerMetricData(
                label = "STORAGE REMAINING",
                value = inventory?.quotaBytes?.let { quota ->
                    formatStorageBytes((quota - inventory.totalSizeBytes).coerceAtLeast(0L))
                } ?: "Not reported",
                detail = if (inventory?.quotaBytes != null) "Server-reported available quota" else "No quota limit reported",
                icon = Icons.Outlined.Dns,
            ),
            OwnerMetricData(
                label = "READING NOW",
                value = activeReaders.toString(),
                detail = "Fresh reader heartbeat",
                icon = Icons.Outlined.Visibility,
            ),
            OwnerMetricData(
                label = "PENDING RENEWALS",
                value = pendingRenewals.toString(),
                detail = "Awaiting Owner decision",
                icon = Icons.Outlined.Refresh,
            ),
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = when { maxWidth >= 960.dp -> 4; maxWidth >= 560.dp -> 3; else -> 2 }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                metrics.chunked(columns).forEach { rowMetrics ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowMetrics.forEach { metric ->
                            OwnerMetricTile(
                                label = metric.label,
                                value = metric.value,
                                detail = metric.detail,
                                icon = metric.icon,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowMetrics.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        inventory?.quotaBytes?.takeIf { it > 0L }?.let { quota ->
            val usageFraction = (inventory.totalSizeBytes.toDouble() / quota.toDouble())
                .coerceIn(0.0, 1.0).toFloat()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Storage usage", style = MaterialTheme.typography.labelMedium)
                Text("${(usageFraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LinearProgressIndicator(
                progress = usageFraction,
                modifier = Modifier.fillMaxWidth().height(7.dp).semantics {
                    contentDescription = "Dashboard storage usage ${(usageFraction * 100).toInt()} percent"
                    progressBarRangeInfo = ProgressBarRangeInfo(usageFraction, 0f..1f)
                }.testTag("owner_dashboard_storage_progress"),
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
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Recent documents", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Recently added to your protected library",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onOpenLibrary,
                modifier = Modifier.testTag("owner_overview_view_recent_documents"),
            ) { Text("View library") }
        }
        val recentDocuments = uiState.documents.take(4)
        if (recentDocuments.isEmpty()) {
            Text(
                "Your latest protected PDFs will appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            recentDocuments.forEachIndexed { index, document ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    ) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp).size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            document.title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${document.pageCount} pages • ${formatStorageBytes(document.fileSizeBytes.toLong())} • ${document.grants.count { !it.isRevoked }} grant(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    SecurityStatusPill(
                        label = if (document.isEnabled) "Active" else "Paused",
                        tone = if (document.isEnabled) PillTone.EMERALD else PillTone.AMBER,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Recent security activity", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Latest recorded access events",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onOpenActivity,
                modifier = Modifier.testTag("owner_overview_view_access_history"),
            ) { Text("View all") }
        }
        val recentEvents = uiState.accessHistory?.events.orEmpty().take(3)
        when {
            uiState.accessHistory == null -> Text(
                "Access history is still loading.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            recentEvents.isEmpty() && uiState.accessHistory.totalCount == 0 -> Text(
                "No access events have been recorded yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            recentEvents.isEmpty() -> Text(
                "Recent events are not available in this response.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> recentEvents.forEachIndexed { index, event ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SecurityStatusPill(
                        label = formatOwnerAccessEventLabel(event.eventType),
                        tone = PillTone.COBALT,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            event.documentTitle.ifBlank { "Protected document" },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOfNotNull(event.recipientLabel, event.deviceLabel).filter { it.isNotBlank() }.joinToString(" • ")
                                .ifBlank { "Recipient/device not reported" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        formatTimestampLocal(event.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Quick actions", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        val quickActions = listOf(
            "PDFs" to onOpenLibrary,
            "Activity" to onOpenActivity,
            "Storage" to onOpenStorage,
            "Profile" to onOpenProfile,
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompactLayout = maxWidth < 380.dp
            val actionRows = if (isCompactLayout) {
                quickActions.map { listOf(it) }
            } else {
                listOf(quickActions)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actionRows.forEach { rowActions ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowActions.forEach { (label, action) ->
                            OutlinedButton(
                                onClick = action,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag(
                                    when (label) {
                                        "PDFs" -> "owner_quick_open_library"
                                        "Activity" -> "owner_quick_open_activity"
                                        "Storage" -> "owner_quick_open_storage"
                                        else -> "owner_quick_open_profile"
                                    },
                                ),
                            ) {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        repeat(if (isCompactLayout) 0 else quickActions.size - rowActions.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

    }
}

@Composable
private fun OwnerMetricTile(
    label: String,
    value: String,
    detail: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OwnerDocumentCard(
    doc: OwnerDocumentItemDto,
    isBusy: Boolean,
    countdownNowEpochMillis: Long,
    onGenerateCode: () -> Unit,
    onCreateRecipientGrant: (String) -> Unit,
    onReissueGrantCode: (String) -> Unit,
    onRevokeRecipientGrant: (String) -> Unit,
    onToggleEnabled: () -> Unit,
    onDeleteDocument: () -> Unit,
    onRevokeDevice: (String) -> Unit,
    onResetCaptureRestriction: (String) -> Unit,
) {
    var showAddRecipientDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showToggleConfirmation by remember { mutableStateOf(false) }
    var pendingGrantRevocation by remember { mutableStateOf<String?>(null) }
    var pendingDeviceRevocation by remember { mutableStateOf<String?>(null) }
    var pendingCodeReplacement by remember { mutableStateOf<String?>(null) }
    var pendingCaptureResetGrantId by remember { mutableStateOf<String?>(null) }
    var newRecipientLabel by remember { mutableStateOf("") }
    var showRecipientAccess by remember(doc.documentId) { mutableStateOf(false) }
    EditorialCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = "Protected PDF",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp).size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${doc.pageCount} pages • ${(doc.fileSizeBytes / 1024).coerceAtLeast(1)} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SecurityStatusPill(label = if (doc.isEnabled) "Enabled" else "Disabled", tone = if (doc.isEnabled) PillTone.EMERALD else PillTone.AMBER)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Recipient: ${doc.recipientLabel}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (doc.ownerNote.isNotBlank()) {
            Text(doc.ownerNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text(
            text = "Uploaded ${doc.createdAt.take(10)}",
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
            val activeGrantCount = doc.grants.count { !it.isRevoked && doc.isEnabled }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Recipient access", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "$activeGrantCount active • ${doc.grants.size} total grant(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = { showRecipientAccess = !showRecipientAccess },
                    modifier = Modifier.testTag("owner_document_grants_toggle"),
                ) {
                    Text(if (showRecipientAccess) "Hide" else "Manage")
                }
            }
            if (showRecipientAccess) {
                Spacer(Modifier.height(8.dp))
            doc.grants.forEach { grant ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(grant.recipientLabel, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        SecurityStatusPill(
                            label = when {
                                grant.isRevoked -> "Revoked"
                                !doc.isEnabled -> "Paused"
                                else -> "Active"
                            },
                            tone = when {
                                grant.isRevoked -> PillTone.CRIMSON
                                !doc.isEnabled -> PillTone.AMBER
                                else -> PillTone.EMERALD
                            },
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
                        val deviceAccessState = when {
                            device.isRevoked -> "Revoked"
                            device.accessExpiresAt.isNullOrBlank() -> "Expiry unknown"
                            else -> formatAccessCountdown(device.accessExpiresAt, countdownNowEpochMillis)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                "Device: ${device.deviceLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Key ${device.keyFingerprint.take(16)} • ${KeySecurityLevel.fromApi(device.keySecurityLevel).displayLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Access: $deviceAccessState",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    device.isRevoked -> MaterialTheme.colorScheme.error
                                    deviceAccessState == "Expired" -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            if (!device.lastSeenAt.isNullOrBlank()) {
                                Text(
                                    "Last seen: ${formatTimestampLocal(device.lastSeenAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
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

        pendingCaptureResetGrantId?.let { grantId ->
            AlertDialog(
                onDismissRequest = { pendingCaptureResetGrantId = null },
                title = { Text("Reset capture restriction?") },
                text = {
                    Text("This clears the capture-policy strike count and temporary/permanent capture restriction for this approved device key. It does not restore revoked grants or reset chat moderation bans.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingCaptureResetGrantId = null
                            onResetCaptureRestriction(grantId)
                        },
                        enabled = !isBusy,
                    ) { Text("Reset restriction", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingCaptureResetGrantId = null }) { Text("Cancel") }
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
                        Text(
                            text = if (dev.isActivelyReading) "Actively reading • live heartbeat" else "Not actively reading",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dev.isActivelyReading) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        dev.lastSeenAt?.takeIf { it.isNotBlank() }?.let { lastSeen ->
                            Text(
                                text = "Last connection ${formatTimestampLocal(lastSeen)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        dev.readerLastHeartbeatAt?.takeIf { it.isNotBlank() }?.let { heartbeat ->
                            Text(
                                text = "Last reader heartbeat ${formatTimestampLocal(heartbeat)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (dev.captureViolationCount > 0) {
                            Text(
                                text = "Screen-capture reports: ${dev.captureViolationCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (dev.capturePermanentlyBanned) {
                            Text(
                                "Permanent capture-policy restriction",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else {
                            dev.captureTemporaryBannedUntil?.takeIf { it.isNotBlank() }?.let { until ->
                                Text(
                                    text = "Temporarily restricted until ${formatTimestampLocal(until)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        dev.accessExpiresAt?.takeIf { it.isNotBlank() }?.let { expiry ->
                            Text(
                                text = "Access valid until ${formatTimestampLocal(expiry)} • ${formatAccessCountdown(expiry, countdownNowEpochMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (dev.captureViolationCount > 0 || dev.captureTemporaryBannedUntil != null || dev.capturePermanentlyBanned) {
                            val relatedGrantId = doc.grants.firstOrNull { grant ->
                                grant.boundDevices.any { it.deviceId == dev.deviceId }
                            }?.grantId
                            if (relatedGrantId != null) {
                                TextButton(
                                    onClick = { pendingCaptureResetGrantId = relatedGrantId },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("reset_capture_restriction_button"),
                                ) {
                                    Text("Reset capture restriction")
                                }
                            }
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
private fun UploadPdfMetadataDialog(
    fileNames: List<String>,
    folderImportName: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (title: String, recipientLabel: String, ownerNote: String) -> Unit,
) {
    var title by remember { mutableStateOf(folderImportName ?: fileNames.firstOrNull()?.removeSuffix(".pdf") ?: "document") }
    var recipient by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (folderImportName != null) "Import folder to FolioVault" else if (fileNames.size == 1) "Encrypt & Upload PDF" else "Encrypt & Upload PDFs") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(if (folderImportName != null) "Folder: $folderImportName • ${fileNames.size} PDF(s)" else "Selected ${fileNames.size} PDF(s):", style = MaterialTheme.typography.labelSmall)
                fileNames.forEach { name -> Text(name, style = MaterialTheme.typography.bodySmall) }
                if (folderImportName != null) {
                    Text(
                        "PDFs will be imported into a new library folder. Subfolder paths are retained in document titles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (fileNames.size == 1) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(120) },
                        label = { Text("Document Title") },
                        supportingText = { Text("${title.length}/120") },
                        singleLine = true,
                    )
                } else {
                    Text("Each PDF will use its filename as the document title.", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it.take(80) },
                    label = { Text("Recipient Name / Label (Watermarked)") },
                    supportingText = { Text("${recipient.length}/80") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(500) },
                    label = { Text("Optional Note") },
                    supportingText = { Text("${note.length}/500") },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, recipient, note) },
                enabled = (folderImportName != null || fileNames.size > 1 || title.isNotBlank()) && recipient.isNotBlank(),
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
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("New Passphrase (14+ chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                OutlinedButton(
                    onClick = { showRevokeAllConfirmation = true },
                    modifier = Modifier.fillMaxWidth(),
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
                Text("Rotate Secret")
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
                Text("This replaces the current Owner credential and invalidates all active Owner sessions. Any in-progress Owner upload or operation will be interrupted. You must sign in again using the new passphrase. Recipient PDF grants are not changed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRotateConfirmation = false
                        onRotate(currentPass, newPass)
                    },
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
                Text("Every active Owner session, including this one, will be invalidated. Any in-progress Owner upload or operation will be interrupted. You will need to sign in again. Recipient PDF and chat access are not changed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRevokeAllConfirmation = false
                        onRevokeAll()
                    },
                ) { Text("Revoke all sessions", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showRevokeAllConfirmation = false }) { Text("Cancel") }
            },
        )
    }
}


@Composable
private fun OwnerProfileCard(
    uiState: OwnerUiState,
    onOpenSecurityDialog: () -> Unit,
) {
    val context = LocalContext.current
    val profilePreferences = remember { context.getSharedPreferences("foliovault_profile", 0) }
    var avatarPath by rememberSaveable { mutableStateOf(profilePreferences.getString("owner_avatar_path", null)) }
    var avatarBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var avatarError by remember { mutableStateOf<String?>(null) }
    var pendingAvatarBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingAvatarPreview by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    val latestPendingAvatarBytes by rememberUpdatedState(pendingAvatarBytes)
    DisposableEffect(Unit) {
        onDispose {
            latestPendingAvatarBytes?.fill(0)
        }
    }
    var cropHorizontal by remember { mutableStateOf(0.5f) }
    var cropVertical by remember { mutableStateOf(0.5f) }
    val profileScope = rememberCoroutineScope()
    LaunchedEffect(avatarPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            avatarPath?.let { path -> BitmapFactory.decodeFile(path)?.asImageBitmap() }
        }
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            avatarError = null
            profileScope.launch {
                val prepared = withContext(Dispatchers.IO) {
                    val bytes = runCatching { readOwnerAvatarBytes(context, uri) }.getOrNull()
                    val preview = try {
                        bytes?.let(::decodeOwnerAvatarPreview)
                    } catch (_: Exception) {
                        null
                    }
                    if (preview == null) {
                        bytes?.fill(0)
                        null
                    } else {
                        bytes to preview
                    }
                }
                if (prepared == null) {
                    avatarError = "Choose a readable image up to 2 MB. Very large or unsupported images are not accepted."
                } else {
                    pendingAvatarBytes?.fill(0)
                    pendingAvatarBytes = prepared.first
                    pendingAvatarPreview = prepared.second
                    cropHorizontal = 0.5f
                    cropVertical = 0.5f
                }
            }
        }
    }
    fun discardPendingAvatar() {
        pendingAvatarBytes?.fill(0)
        pendingAvatarBytes = null
        pendingAvatarPreview = null
    }
    if (pendingAvatarBytes != null && pendingAvatarPreview != null) {
        AlertDialog(
            onDismissRequest = { discardPendingAvatar() },
            title = { Text("Adjust profile photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        bitmap = pendingAvatarPreview!!,
                        contentDescription = "Profile photo crop preview",
                        contentScale = ContentScale.Crop,
                        alignment = androidx.compose.ui.BiasAlignment(cropHorizontal * 2f - 1f, cropVertical * 2f - 1f),
                        modifier = Modifier.fillMaxWidth().height(220.dp).clip(CircleShape).testTag("owner_profile_crop_preview"),
                    )
                    Text("Horizontal position", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = cropHorizontal,
                        onValueChange = { cropHorizontal = it },
                        modifier = Modifier
                            .testTag("owner_profile_crop_horizontal")
                            .semantics {
                                contentDescription = "Horizontal profile photo crop position"
                                stateDescription = "${(cropHorizontal * 100).toInt()} percent"
                            },
                    )
                    Text("Vertical position", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = cropVertical,
                        onValueChange = { cropVertical = it },
                        modifier = Modifier
                            .testTag("owner_profile_crop_vertical")
                            .semantics {
                                contentDescription = "Vertical profile photo crop position"
                                stateDescription = "${(cropVertical * 100).toInt()} percent"
                            },
                    )
                    Text(
                        "Move the image to choose the visible square before saving.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val bytes = pendingAvatarBytes ?: return@TextButton
                        val horizontal = cropHorizontal
                        val vertical = cropVertical
                        pendingAvatarBytes = null
                        pendingAvatarPreview = null
                        profileScope.launch {
                            val result = try {
                                withContext(Dispatchers.IO) {
                                    try {
                                        saveCroppedOwnerAvatar(context, bytes, horizontal, vertical)
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        null
                                    }
                                }
                            } finally {
                                bytes.fill(0)
                            }
                            if (result == null) {
                                avatarError = "The image could not be optimized or saved. Choose another image and try again."
                            } else {
                                avatarPath = result
                                profilePreferences.edit().putString("owner_avatar_path", result).apply()
                            }
                        }
                    },
                    modifier = Modifier.testTag("owner_profile_crop_save"),
                ) { Text("Save photo") }
            },
            dismissButton = {
                TextButton(onClick = { discardPendingAvatar() }) { Text("Cancel") }
            },
        )
    }
    FolioGlassPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Owner profile",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            SecurityStatusPill(
                label = if (uiState.isAuthenticated) "Authenticated" else "Signed out",
                tone = if (uiState.isAuthenticated) PillTone.EMERALD else PillTone.AMBER,
                icon = Icons.Outlined.AdminPanelSettings,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap!!,
                    contentDescription = "Owner profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = "FolioVault Owner profile" }
                        .testTag("owner_profile_avatar"),
                )
            } else {
                FolioRoyalOwnerAvatar(
                    size = 68.dp,
                    modifier = Modifier
                        .semantics { contentDescription = "FolioVault Owner profile" }
                        .testTag("owner_profile_avatar"),
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text("Shadman Sakib Sujat", style = MaterialTheme.typography.titleLarge)
                Text(
                    "FOUNDER & SOLE OWNER",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                SecurityStatusPill(
                    label = "Verified Owner identity",
                    tone = PillTone.EMERALD,
                    icon = Icons.Outlined.Verified,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { avatarPicker.launch("image/*") },
                modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("owner_profile_photo_picker"),
            ) { Text(if (avatarBitmap == null) "Choose profile photo" else "Change photo") }
            if (avatarBitmap != null) {
                TextButton(
                    onClick = {
                        avatarPath?.let { File(it).delete() }
                        avatarPath = null
                        avatarBitmap = null
                        profilePreferences.edit().remove("owner_avatar_path").apply()
                    },
                    modifier = Modifier.heightIn(min = 46.dp).testTag("owner_profile_photo_remove"),
                ) { Text("Remove") }
            }
        }
        Text(
            "JPG or PNG • maximum 2 MB • adjust the crop before saving • optimized locally on this device.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        avatarError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(10.dp))
        Text(
            "Your profile photo is a visual identity only. Owner authorization, encrypted sessions and server permissions remain independently protected.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Owner access uses an encrypted, time-limited session. Recipient document access is separately bound to a registered cryptographic device key.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = onOpenSecurityDialog,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_profile_security_action"),
        ) {
            Icon(Icons.Outlined.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Security & sessions")
        }
    }
}


private fun formatOwnerAccessEventLabel(raw: String): String {
    if (raw.equals("pdf_opened", ignoreCase = true)) return "PDF opened"
    return raw.replace('_', ' ')
        .lowercase()
        .replaceFirstChar { it.uppercase() }
        .replace("Pdf", "PDF")
        .replace("Fcm", "FCM")
        .replace("Api", "API")
}

private fun folderDeviceStatus(device: FolderDeviceDto): String {
    if (device.isRevoked) return "Revoked"
    val expiry = device.accessExpiresAt?.takeIf { it.isNotBlank() } ?: return "Expiry unknown"
    return try {
        if (java.time.Instant.parse(expiry).isAfter(java.time.Instant.now())) "Approved" else "Expired"
    } catch (_: Exception) {
        "Status unknown"
    }
}
