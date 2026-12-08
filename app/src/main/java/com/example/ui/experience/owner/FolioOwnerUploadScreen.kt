package com.example.ui.experience.owner

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val OWNER_PDF_MAX_BYTES = 20 * 1024 * 1024

/**
 * New full-screen PDF preparation flow. The selected source URI and byte buffer are transient.
 * Buffer ownership transfers to OwnerViewModel only when uploadPdf is called successfully.
 */
@Composable
fun FolioOwnerUploadScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onBack: () -> Unit,
    onUploadAccepted: () -> Unit,
    onRegisterExitCleanup: (expected: (() -> Unit)?, replacement: (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var selectedFileName by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var recipientLabel by rememberSaveable { mutableStateOf("") }
    var ownerNote by rememberSaveable { mutableStateOf("") }
    var preparing by remember { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var sawBusy by rememberSaveable { mutableStateOf(false) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var pendingBuffer by remember { mutableStateOf<ByteArray?>(null) }

    LaunchedEffect(state.isBusy, state.statusBanner, state.errorBanner) {
        if (submitted && state.isBusy) sawBusy = true
        if (submitted && sawBusy && !state.isBusy) {
            val uploadSucceeded = state.statusBanner?.startsWith("Prepared '") == true
            submitted = false
            sawBusy = false
            if (uploadSucceeded) {
                onUploadAccepted()
            }
        }
    }

    fun releasePersistedSourcePermission(uri: Uri?) {
        if (uri == null) return
        try {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: SecurityException) {
            // A provider may revoke or decline a persisted grant independently.
        }
    }

    fun discardSourceSelection() {
        pendingBuffer?.fill(0)
        pendingBuffer = null
        releasePersistedSourcePermission(selectedUri)
        selectedUri = null
        selectedFileName = ""
    }

    // Do not release the URI from onDispose: adaptive pane changes may temporarily
    // dispose/recreate this screen while its saveable selection is retained.
    DisposableEffect(context) {
        val cleanup: () -> Unit = ::discardSourceSelection
        onRegisterExitCleanup(expected = null, replacement = cleanup)
        onDispose {
            // The root compares callback identity so an old adaptive pane cannot
            // unregister the replacement screen's cleanup callback.
            onRegisterExitCleanup(expected = cleanup, replacement = null)
            pendingBuffer?.fill(0)
            pendingBuffer = null
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val permissionTaken = try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                true
            } catch (_: SecurityException) {
                false
            }
            if (!permissionTaken) {
                selectedUri?.let(::releasePersistedSourcePermission)
                selectedUri = null
                selectedFileName = ""
                fileError = "The selected file provider did not grant persistent read access. Choose a PDF from a supported document provider."
            } else {
                val previousUri = selectedUri
                if (previousUri != null && previousUri != uri) {
                    releasePersistedSourcePermission(previousUri)
                }
                selectedUri = uri
                selectedFileName = "document.pdf"
                fileError = null
                submitted = false
                sawBusy = false
                scope.launch {
                    val resolvedName = withContext(Dispatchers.IO) {
                        readDisplayName(context, uri)
                            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                            ?: "document.pdf"
                    }
                    if (selectedUri == uri) selectedFileName = resolvedName
                }
            }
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
        TextButton(
            onClick = {
                discardSourceSelection()
                onBack()
            },
            enabled = !state.isBusy && !preparing && !submitted,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = FolioExperienceSpace.Xs),
        ) {
            Icon(Icons.Outlined.ArrowBack, contentDescription = null)
            Spacer(Modifier.size(FolioExperienceSpace.Xs))
            Text("Back to documents")
        }

        FolioExperienceSectionHeading(
            title = "Prepare a protected PDF",
            supportingText = "The original file is sent to the vault service for protected processing. It is not retained in the app's document cache.",
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
        ) {
            FolioExperienceSectionHeading(
                title = "1. Choose the source file",
                supportingText = "PDF only · maximum 20 MiB · 100 pages",
            )
            FolioG3ContentSurface(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(FolioExperienceSpace.Md),
            ) {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("application/pdf")) },
                    enabled = !preparing && !state.isBusy && !submitted,
                    modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.size(FolioExperienceSpace.Xs))
                    Text(if (selectedUri == null) "Choose PDF" else "Choose another PDF")
                }
                if (selectedFileName.isNotBlank()) {
                    Text(selectedFileName, style = MaterialTheme.typography.bodyMedium)
                }
            }

            FolioExperienceSectionHeading(
                title = "2. Document details",
                supportingText = "Each upload creates one separate protected grant for one recipient. Upload a separate PDF for every recipient.",
            )
            FolioG3ContentSurface(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(FolioExperienceSpace.Md),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(180) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Document title") },
                    singleLine = false,
                    enabled = !preparing && !state.isBusy && !submitted,
                )
                OutlinedTextField(
                    value = recipientLabel,
                    onValueChange = { recipientLabel = it.take(120) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Recipient label") },
                    singleLine = true,
                    enabled = !preparing && !state.isBusy && !submitted,
                )
                OutlinedTextField(
                    value = ownerNote,
                    onValueChange = { ownerNote = it.take(500) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Shared note (optional)") },
                    enabled = !preparing && !state.isBusy && !submitted,
                    minLines = 2,
                    maxLines = 4,
                )
            }

            when {
                preparing -> {
                    FolioExperienceMessage(
                        message = "Reading and validating the selected PDF in memory…",
                        kind = FolioExperienceMessageKind.INFO,
                    )
                }
                state.uploadStage == "Uploading PDF" -> {
                    val percent = state.uploadProgressPercent?.coerceIn(0, 100) ?: 0
                    FolioG3ContentSurface(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(FolioExperienceSpace.Md),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Uploading PDF", style = MaterialTheme.typography.titleMedium)
                            Text("$percent%", style = MaterialTheme.typography.titleMedium)
                        }
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = percent / 100f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Transfer progress is measured from bytes written to the network request.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioExperienceColors.InkSecondary,
                        )
                    }
                }
                state.uploadStage == "Vault server finalizing protected document" -> {
                    FolioG3ContentSurface(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(FolioExperienceSpace.Md),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Finalizing encrypted document", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "The server validates and encrypts the uploaded PDF. After a Recipient activates this grant, the server prepares and encrypts its protected page images; that preparation progress appears in the Recipient app before the reader opens.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioExperienceColors.InkSecondary,
                        )
                    }
                }
                state.isBusy -> {
                    FolioExperienceMessage(
                        message = "The vault service is processing this request…",
                        kind = FolioExperienceMessageKind.INFO,
                    )
                }
            }
            if (!fileError.isNullOrBlank()) {
                FolioExperienceMessage(fileError ?: "", FolioExperienceMessageKind.ERROR)
            }
            if (!state.errorBanner.isNullOrBlank()) {
                FolioExperienceMessage(state.errorBanner, FolioExperienceMessageKind.ERROR)
            }

            Button(
                onClick = {
                    val uri = selectedUri ?: return@Button
                    if (title.isBlank() || recipientLabel.isBlank()) {
                        fileError = "Enter a document title and recipient label before uploading."
                        return@Button
                    }
                    preparing = true
                    fileError = null
                    scope.launch {
                        var bytes: ByteArray? = null
                        try {
                            bytes = withContext(Dispatchers.IO) {
                                readBoundedPdf(context, uri)
                            }
                            currentCoroutineContext().ensureActive()
                            pendingBuffer = bytes
                            submitted = true
                            sawBusy = false
                            val transfer = pendingBuffer ?: return@launch
                            val accepted = viewModel.uploadPdf(
                                pdfBytes = transfer,
                                fileName = selectedFileName.ifBlank { "document.pdf" },
                                title = title.trim(),
                                recipientLabel = recipientLabel.trim(),
                                ownerNote = ownerNote.trim(),
                            )
                            if (accepted) {
                                // Ownership transfers only after the ViewModel confirms it has started.
                                pendingBuffer = null
                                bytes = null
                                releasePersistedSourcePermission(selectedUri)
                                selectedUri = null
                                selectedFileName = ""
                            } else {
                                // The ViewModel rejected the transfer and zeroed the buffer.
                                pendingBuffer?.fill(0)
                                pendingBuffer = null
                                bytes = null
                                submitted = false
                                sawBusy = false
                                fileError = "Another Owner action is already running. The selected PDF is ready to retry when it finishes."
                            }
                        } catch (cancelled: CancellationException) {
                            bytes?.fill(0)
                            pendingBuffer?.fill(0)
                            pendingBuffer = null
                            submitted = false
                            sawBusy = false
                            throw cancelled
                        } catch (error: Exception) {
                            bytes?.fill(0)
                            pendingBuffer?.fill(0)
                            pendingBuffer = null
                            submitted = false
                            sawBusy = false
                            fileError = error.message ?: "The selected PDF could not be prepared."
                        } finally {
                            preparing = false
                        }
                    }
                },
                enabled = selectedUri != null &&
                    title.isNotBlank() &&
                    recipientLabel.isNotBlank() &&
                    selectedFileName.isNotBlank() &&
                    !preparing &&
                    !state.isBusy &&
                    !submitted,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                if (preparing || state.isBusy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = FolioExperienceColors.SurfacePorcelain)
                    Spacer(Modifier.size(FolioExperienceSpace.Xs))
                    Text("Preparing…")
                } else {
                    Text("Prepare protected document")
                }
            }
        }
    }
}

private fun readDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (column < 0) null else cursor.getString(column)
        }
    } catch (_: Exception) {
        null
    }
}

private fun readBoundedPdf(context: Context, uri: Uri): ByteArray {
    val statSize = context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
    require(statSize <= OWNER_PDF_MAX_BYTES.toLong()) {
        "This PDF exceeds the 20 MiB limit."
    }
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("The selected PDF could not be opened.")
    return input.use { stream ->
        val buffer = ByteArray(OWNER_PDF_MAX_BYTES)
        var count = 0
        try {
            while (count < buffer.size) {
                val read = stream.read(buffer, count, buffer.size - count)
                if (read < 0) break
                if (read == 0) {
                    val single = stream.read()
                    if (single < 0) break
                    buffer[count++] = single.toByte()
                } else {
                    count += read
                }
            }
            require(count < buffer.size || stream.read() == -1) {
                "This PDF exceeds the 20 MiB limit."
            }
            require(count >= 5 && String(buffer, 0, 5, Charsets.US_ASCII) == "%PDF-") {
                "The selected file does not have a valid PDF header."
            }
            buffer.copyOf(count)
        } finally {
            buffer.fill(0)
        }
    }
}
