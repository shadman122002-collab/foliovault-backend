package com.example.ui.fresh

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.example.data.OwnerDocumentItemDto
import com.example.data.VaultRepository
import com.example.security.PersistedDeviceBinding
import com.example.ui.profile.LocalOwnerAvatarStore
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

private enum class FreshWorkspace { CONNECTION, WELCOME, OWNER, RECIPIENT }
private enum class FreshOwnerPage(val label: String) {
    OVERVIEW("Overview"), DOCUMENTS("Documents"), DEVICES("Devices"),
    MESSAGES("Messages"), ACTIVITY("Activity"), SECURITY("Security"), PROFILE("Profile")
}
private enum class FreshRecipientPage(val label: String) {
    HOME("Home"), LIBRARY("My folder"), MESSAGES("Messages"), ACTIVITY("Activity"), DEVICE("This device")
}

@Composable
fun FolioVaultFreshRoot(
    ownerState: OwnerUiState,
    recipientState: RecipientUiState,
    ownerViewModel: OwnerViewModel,
    recipientViewModel: RecipientViewModel,
    renderHeavyVisuals: Boolean = true,
    modifier: Modifier = Modifier
) {
    var workspaceName by rememberSaveable { mutableStateOf(FreshWorkspace.CONNECTION.name) }
    var ownerPageName by rememberSaveable { mutableStateOf(FreshOwnerPage.OVERVIEW.name) }
    var recipientPageName by rememberSaveable { mutableStateOf(FreshRecipientPage.HOME.name) }
    var connectionBusy by rememberSaveable { mutableStateOf(false) }
    var connectionMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var ownerRevealPending by rememberSaveable { mutableStateOf(false) }
    var selectedOwnerDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRecipientDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var lampOn by rememberSaveable { mutableStateOf(false) }

    val workspace = runCatching { FreshWorkspace.valueOf(workspaceName) }.getOrDefault(FreshWorkspace.CONNECTION)
    val ownerPage = runCatching { FreshOwnerPage.valueOf(ownerPageName) }.getOrDefault(FreshOwnerPage.OVERVIEW)
    val recipientPage = runCatching { FreshRecipientPage.valueOf(recipientPageName) }.getOrDefault(FreshRecipientPage.HOME)
    val bindings = (recipientState.screenState as? RecipientScreenState.BoundVault)?.grants?.bindings.orEmpty()
    val selectedBinding = bindings.firstOrNull { it.deviceId == selectedRecipientDeviceId } ?: bindings.firstOrNull()
    val selectedDocument = ownerState.documents.firstOrNull { it.documentId == selectedOwnerDocumentId }

    LaunchedEffect(ownerState.isCheckingSession, ownerState.serverUrl, workspace) {
        if (!ownerState.isCheckingSession &&
            ownerState.serverUrl.isNotBlank() &&
            ownerState.serverUrl != VaultRepository.DEFAULT_PLACEHOLDER_URL &&
            workspace == FreshWorkspace.CONNECTION
        ) {
            ownerViewModel.checkServiceHealth()
        }
    }
    LaunchedEffect(ownerState.serviceHealth, ownerState.healthError, ownerState.isHealthBusy, connectionBusy, workspace) {
        if (workspace == FreshWorkspace.CONNECTION && !ownerState.isHealthBusy && ownerState.serviceHealth?.status == "ok") {
            connectionBusy = false
            workspaceName = FreshWorkspace.WELCOME.name
        }
        if (connectionBusy && !ownerState.isHealthBusy) {
            if (ownerState.serviceHealth?.status == "ok") {
                connectionBusy = false
                connectionMessage = null
                workspaceName = FreshWorkspace.WELCOME.name
            } else if (!ownerState.healthError.isNullOrBlank()) {
                connectionBusy = false
                connectionMessage = ownerState.healthError
            }
        }
    }
    LaunchedEffect(workspace, ownerState.isAuthenticated) {
        if (workspace == FreshWorkspace.OWNER && ownerState.isAuthenticated) {
            ownerRevealPending = true
            ownerViewModel.refreshDocuments()
            ownerViewModel.refreshActivity()
            ownerViewModel.refreshChatInbox()
        }
    }
    LaunchedEffect(recipientState.screenState) {
        val current = recipientState.screenState
        if (current is RecipientScreenState.BoundVault && selectedRecipientDeviceId == null) {
            selectedRecipientDeviceId = current.grants.bindings.firstOrNull()?.deviceId
        }
    }
    LaunchedEffect(workspace, bindings.map { it.deviceId }) {
        if (workspace == FreshWorkspace.RECIPIENT && bindings.isNotEmpty()) {
            recipientViewModel.refreshNotifications(bindings)
        }
    }

    FolioVaultFreshTheme {
        Box(modifier.fillMaxSize()) {
            FolioAtmosphere(Modifier.fillMaxSize())
            if (!recipientState.viewer.isOpen && !recipientState.isPreparingDocument) {
                val photoScene = when (workspace) {
                    FreshWorkspace.WELCOME -> "welcome"
                    FreshWorkspace.OWNER, FreshWorkspace.RECIPIENT -> "workspace"
                    else -> null
                }
                if (photoScene != null) {
                    FolioFreshAtmospherePhoto(
                        scene = photoScene,
                        modifier = Modifier.fillMaxSize(),
                        opacity = if (photoScene == "welcome") 0.34f else 0.18f
                    )
                }
            }
            AnimatedContent(
                targetState = when {
                    recipientState.viewer.isOpen -> "reader"
                    recipientState.isPreparingDocument -> "preparing"
                    recipientState.activationRevealPending -> "recipientReveal"
                    ownerRevealPending && workspace == FreshWorkspace.OWNER -> "ownerReveal"
                    else -> workspace.name
                },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "fresh-workspace"
            ) { route ->
                when (route) {
                    "reader" -> FreshReader(
                        state = recipientState,
                        viewModel = recipientViewModel,
                        lampOn = lampOn,
                        onLampChange = { lampOn = it },
                        onClose = { recipientViewModel.closeProtectedViewer() }
                    )
                    "recipientReveal" -> FreshVaultReveal(
                        label = "Recipient access confirmed",
                        code = recipientState.authorizationRevealCode,
                        onContinue = { recipientViewModel.consumeActivationReveal() }
                    )
                    "ownerReveal" -> FreshVaultReveal(
                        label = "Owner authorization confirmed",
                        code = null,
                        onContinue = { ownerRevealPending = false }
                    )
                    "preparing" -> FreshPreparation(
                        state = recipientState,
                        onCancel = { recipientViewModel.cancelPreparationWait() },
                        onRetry = { selectedBinding?.let(recipientViewModel::retryProtectedDocumentPreparation) }
                    )
                    FreshWorkspace.CONNECTION.name -> FreshConnection(
                        serverUrl = ownerState.serverUrl,
                        busy = connectionBusy || ownerState.isHealthBusy,
                        error = connectionMessage ?: ownerState.healthError ?: ownerState.errorBanner,
                        onServerChange = {
                            ownerViewModel.updateServerUrl(it)
                            recipientViewModel.updateServerUrl(it)
                        },
                        onConnect = {
                            connectionBusy = true
                            connectionMessage = null
                            ownerViewModel.persistConnectionServerUrl { error ->
                                if (error != null) {
                                    connectionBusy = false
                                    connectionMessage = error
                                } else ownerViewModel.checkServiceHealth()
                            }
                        }
                    )
                    FreshWorkspace.WELCOME.name -> FreshWelcome(
                        onOwner = { workspaceName = FreshWorkspace.OWNER.name },
                        onRecipient = { workspaceName = FreshWorkspace.RECIPIENT.name }
                    )
                    FreshWorkspace.OWNER.name -> {
                        if (ownerState.isAuthenticated) {
                            FreshOwnerWorkspace(
                                state = ownerState,
                                viewModel = ownerViewModel,
                                page = ownerPage,
                                onPage = { ownerPageName = it.name },
                                selectedDocument = selectedDocument,
                                onSelectDocument = { selectedOwnerDocumentId = it },
                                onExit = { ownerViewModel.signOut(); workspaceName = FreshWorkspace.WELCOME.name }
                            )
                        } else {
                            FreshOwnerAccess(
                                state = ownerState,
                                viewModel = ownerViewModel,
                                onBack = { workspaceName = FreshWorkspace.WELCOME.name }
                            )
                        }
                    }
                    FreshWorkspace.RECIPIENT.name -> FreshRecipientWorkspace(
                        state = recipientState,
                        viewModel = recipientViewModel,
                        page = recipientPage,
                        onPage = { recipientPageName = it.name },
                        bindings = bindings,
                        selectedBinding = selectedBinding,
                        onSelectBinding = { selectedRecipientDeviceId = it.deviceId },
                        onExit = { workspaceName = FreshWorkspace.WELCOME.name }
                    )
                }
            }
        }
    }
}

@Composable
private fun FreshConnection(
    serverUrl: String,
    busy: Boolean,
    error: String?,
    onServerChange: (String) -> Unit,
    onConnect: () -> Unit
) {
    var value by remember(serverUrl) { mutableStateOf(serverUrl.takeUnless { it == VaultRepository.DEFAULT_PLACEHOLDER_URL }.orEmpty()) }
    Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            FreshBrandMark()
            Text("Your private document space", style = MaterialTheme.typography.headlineLarge)
            Text("Connect to your vault server to continue. Your access credentials remain protected by the app's security layer.", color = FolioFreshPalette.muted)
            FolioGlass(Modifier.fillMaxWidth()) {
                Text("VAULT CONNECTION", color = FolioFreshPalette.blueDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it; onServerChange(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Server URL") },
                    placeholder = { Text("https://your-vault.example") },
                    singleLine = true
                )
                if (!error.isNullOrBlank()) FreshMessage(error, true)
                Button(onClick = onConnect, enabled = !busy && value.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text(if (busy) "Connecting securely…" else "Connect to vault")
                }
                Text("Use the HTTPS address provided by your vault administrator.", color = FolioFreshPalette.muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun FreshWelcome(onOwner: () -> Unit, onRecipient: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            FreshBrandMark()
            FreshVaultCore(Modifier.fillMaxWidth().height(260.dp))
            Text("A quieter way to protect what matters.", style = MaterialTheme.typography.headlineLarge)
            Text("Choose the workspace assigned to your role. Only one workspace is active at a time.", color = FolioFreshPalette.muted)
            Text("Photography: Sergey Pesterev and Martina Nette · Unsplash", color = FolioFreshPalette.muted, fontSize = 10.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                FolioPorcelain(Modifier.weight(1f)) {
                    Text("OWNER", color = FolioFreshPalette.blueDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Manage protected documents", style = MaterialTheme.typography.titleLarge)
                    Text("Share individual documents, manage access and respond to renewal requests.", color = FolioFreshPalette.muted)
                    Button(onClick = onOwner, modifier = Modifier.fillMaxWidth()) { Text("Open Owner") }
                }
                FolioPorcelain(Modifier.weight(1f)) {
                    Text("RECIPIENT", color = FolioFreshPalette.blueDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Access your assigned folder", style = MaterialTheme.typography.titleLarge)
                    Text("Activate your device, view assigned PDFs and communicate with the Owner.", color = FolioFreshPalette.muted)
                    OutlinedButton(onClick = onRecipient, modifier = Modifier.fillMaxWidth()) { Text("Open Recipient") }
                }
            }
        }
    }
}

@Composable
private fun FreshOwnerAccess(state: OwnerUiState, viewModel: OwnerViewModel, onBack: () -> Unit) {
    var passphrase by rememberSaveable { mutableStateOf("") }
    Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.Center) {
        FolioPorcelain(Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
            FreshBrandMark()
            Text("Owner authorization", style = MaterialTheme.typography.headlineMedium)
            Text("Authenticate to manage vault documents and recipient access.", color = FolioFreshPalette.muted)
            OutlinedTextField(
                value = passphrase,
                onValueChange = {
                    passphrase = it
                    viewModel.updatePassphrase(it)
                    viewModel.setSensitiveCredentialInputPresent(it.isNotEmpty())
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Owner passphrase") },
                singleLine = true
            )
            if (!state.errorBanner.isNullOrBlank()) FreshMessage(state.errorBanner, true)
            Button(onClick = { viewModel.signIn() }, enabled = !state.isBusy && passphrase.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(if (state.isBusy) "Verifying…" else "Unlock Owner workspace")
            }
            TextButton(onClick = onBack) { Text("Back to role selection") }
        }
    }
}

@Composable
private fun FreshOwnerWorkspace(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    page: FreshOwnerPage,
    onPage: (FreshOwnerPage) -> Unit,
    selectedDocument: OwnerDocumentItemDto?,
    onSelectDocument: (String?) -> Unit,
    onExit: () -> Unit
) {
    val items = FreshOwnerPage.values().toList()
    BoxWithConstraintsCompat { wide ->
        Row(Modifier.fillMaxSize().padding(if (wide) 18.dp else 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (wide) {
                FolioGlass(Modifier.width(174.dp).fillMaxHeight()) {
                    FreshBrandMark(compact = true)
                    items.forEach { item -> FreshNavItem(item.label, page == item, { onPage(item) }, Modifier.fillMaxWidth()) }
                    TextButton(onClick = onExit) { Text("Exit workspace") }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                if (!wide) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items.forEach { item -> FreshNavItem(item.label, page == item, { onPage(item) }) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("OWNER WORKSPACE", color = FolioFreshPalette.blueDeep, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(page.label, style = MaterialTheme.typography.headlineMedium)
                    }
                    TextButton(onClick = { viewModel.refreshDocuments(); viewModel.refreshActivity(); viewModel.refreshChatInbox() }) { Text("Refresh") }
                }
                if (!state.statusBanner.isNullOrBlank()) FreshMessage(state.statusBanner, false)
                if (!state.errorBanner.isNullOrBlank()) FreshMessage(state.errorBanner, true)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (page) {
                        FreshOwnerPage.OVERVIEW -> FreshOwnerOverview(state, onPage)
                        FreshOwnerPage.DOCUMENTS -> FreshOwnerDocuments(state, viewModel, selectedDocument, onSelectDocument)
                        FreshOwnerPage.DEVICES -> FreshOwnerDevices(state, viewModel)
                        FreshOwnerPage.MESSAGES -> FreshOwnerMessages(state, viewModel)
                        FreshOwnerPage.ACTIVITY -> FreshOwnerActivity(state, viewModel)
                        FreshOwnerPage.SECURITY -> FreshOwnerSecurity(state, viewModel)
                        FreshOwnerPage.PROFILE -> FreshOwnerProfile(state, onExit)
                    }
                }
                if (!wide) TextButton(onClick = onExit, modifier = Modifier.align(Alignment.End)) { Text("Exit workspace") }
            }
        }
    }
}

@Composable
private fun FreshOwnerOverview(state: OwnerUiState, onPage: (FreshOwnerPage) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FreshMetric("Documents", state.documents.size.toString(), Modifier.weight(1f))
            FreshMetric("Active grants", state.documents.sumOf { it.boundDevices.count { d -> !d.isRevoked } }.toString(), Modifier.weight(1f))
            FreshMetric("Renewals", state.renewalRequests.size.toString(), Modifier.weight(1f))
        }
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Your vault", style = MaterialTheme.typography.titleLarge)
            Text("Manage access at the document level. Each document is assigned to its intended recipient.", color = FolioFreshPalette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onPage(FreshOwnerPage.DOCUMENTS) }) { Text("View documents") }
                OutlinedButton(onClick = { onPage(FreshOwnerPage.ACTIVITY) }) { Text("Review activity") }
            }
        }
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Recent documents", style = MaterialTheme.typography.titleLarge)
            if (state.isLoadingDocuments) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.documents.isEmpty()) Text("No documents have been assigned yet.", color = FolioFreshPalette.muted)
            state.documents.take(4).forEach { doc ->
                FreshDocumentRow(doc.title, doc.recipientLabel, "${doc.pageCount} pages · ${if (doc.isEnabled) "Access enabled" else "Access paused"}")
            }
        }
    }
}

@Composable
private fun FreshOwnerDocuments(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    selectedDocument: OwnerDocumentItemDto?,
    onSelectDocument: (String?) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var recipient by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var uploadError by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val (name, bytes) = withContext(Dispatchers.IO) {
                        val displayName = context.displayName(uri) ?: "protected-document.pdf"
                        val input = context.contentResolver.openInputStream(uri)
                            ?: error("The selected PDF could not be read.")
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(64 * 1024)
                        var total = 0
                        input.use { stream ->
                            while (true) {
                                val count = stream.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 20 * 1024 * 1024) { "PDF exceeds the 20 MB upload limit." }
                                output.write(buffer, 0, count)
                            }
                        }
                        buffer.fill(0)
                        val payload = output.toByteArray()
                        require(payload.isNotEmpty()) { "The selected PDF is empty." }
                        displayName to payload
                    }
                    val accepted = viewModel.uploadPdf(
                        bytes, name, title.ifBlank { name.removeSuffix(".pdf") }, recipient, note
                    )
                    if (!accepted) uploadError = "The PDF could not be queued. Review the required details and try again."
                    else { title = ""; recipient = ""; note = ""; uploadError = null }
                }.onFailure { uploadError = it.message ?: "The PDF could not be opened." }
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Assign a protected PDF", style = MaterialTheme.typography.titleLarge)
            Text("Each upload creates a separate document allocation. The selected file is prepared by the vault service.", color = FolioFreshPalette.muted)
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Document title") }, singleLine = true)
            OutlinedTextField(recipient, { recipient = it }, Modifier.fillMaxWidth(), label = { Text("Recipient label") }, singleLine = true)
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Private Owner note") }, minLines = 2)
            if (state.uploadProgressPercent != null) {
                Text(state.uploadStage ?: "Preparing upload")
                LinearProgressIndicator(progress = { (state.uploadProgressPercent.coerceIn(0, 100) / 100f) }, Modifier.fillMaxWidth())
                Text("${state.uploadProgressPercent}%")
            }
            if (!uploadError.isNullOrBlank()) FreshMessage(uploadError!!, true)
            Button(onClick = { picker.launch(arrayOf("application/pdf")) }, enabled = !state.isBusy && title.isNotBlank() && recipient.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text("Choose PDF and upload")
            }
        }
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Document library", style = MaterialTheme.typography.titleLarge)
            if (state.isLoadingDocuments) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!state.documentsLoadError.isNullOrBlank()) FreshMessage(state.documentsLoadError!!, true)
            if (state.documents.isEmpty() && !state.isLoadingDocuments) Text("Your document library is empty.", color = FolioFreshPalette.muted)
            state.documents.forEach { doc ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FreshDocumentRow(doc.title, doc.recipientLabel, "${doc.pageCount} pages · ${formatBytes(doc.fileSizeBytes)}")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (doc.isEnabled) "Access enabled" else "Access paused", Modifier.weight(1f), color = FolioFreshPalette.muted)
                        Switch(checked = doc.isEnabled, onCheckedChange = { viewModel.toggleDocumentEnabled(doc.documentId, it) })
                        TextButton(onClick = { onSelectDocument(if (selectedDocument?.documentId == doc.documentId) null else doc.documentId) }) { Text("Details") }
                    }
                    if (selectedDocument?.documentId == doc.documentId) {
                        doc.boundDevices.forEach { device ->
                            Text("${device.deviceLabel} · ${if (device.isRevoked) "Revoked" else "Bound"}", color = FolioFreshPalette.muted)
                            if (!device.isRevoked) TextButton(onClick = { viewModel.revokeDevice(device.deviceId) }) { Text("Revoke device access") }
                        }
                        Button(onClick = { viewModel.generateActivationCode(doc.documentId) }, enabled = doc.isEnabled) { Text("Generate activation code") }
                    }
                    Divider(color = FolioFreshPalette.line)
                }
            }
        }
        state.latestGeneratedCode?.let { code ->
            FolioPorcelain(Modifier.fillMaxWidth()) {
                Text("Activation code", style = MaterialTheme.typography.titleLarge)
                Text(code.activationCode, style = MaterialTheme.typography.headlineLarge, color = FolioFreshPalette.blueDeep)
                Text("Expires: ${code.expiresAt}", color = FolioFreshPalette.muted)
                TextButton(onClick = { viewModel.dismissGeneratedCode() }) { Text("Close code") }
            }
        }
    }
}

@Composable
private fun FreshOwnerDevices(state: OwnerUiState, viewModel: OwnerViewModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Bound devices", style = MaterialTheme.typography.titleLarge)
            val devices = state.documents.flatMap { doc -> doc.boundDevices.map { doc.title to it } }
            if (devices.isEmpty()) Text("No recipient devices are currently bound.", color = FolioFreshPalette.muted)
            devices.forEach { (documentTitle, device) ->
                FreshDocumentRow(device.deviceLabel, documentTitle, "${device.keySecurityLevel} · ${device.keyAlgorithm}")
                Text("Fingerprint: ${device.keyFingerprint}", color = FolioFreshPalette.muted, fontSize = 11.sp)
                Text("Last seen: ${device.lastSeenAt ?: "Not reported"}", color = FolioFreshPalette.muted, fontSize = 11.sp)
                if (!device.isRevoked) TextButton(onClick = { viewModel.revokeDevice(device.deviceId) }) { Text("Revoke access") }
                Divider(color = FolioFreshPalette.line)
            }
        }
    }
}

@Composable
private fun FreshOwnerMessages(state: OwnerUiState, viewModel: OwnerViewModel) {
    var draft by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.selectedChatConversationId == null) {
            FolioPorcelain(Modifier.weight(1f).fillMaxWidth()) {
                Text("Conversations", style = MaterialTheme.typography.titleLarge)
                if (state.isChatBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (state.chatConversations.isEmpty()) Text("No conversations yet.", color = FolioFreshPalette.muted)
                state.chatConversations.forEach { conversation ->
                    FreshDocumentRow(conversation.recipientLabel, conversation.documentTitle, "${conversation.status} · ${conversation.unreadCount} unread")
                    TextButton(onClick = { viewModel.openChatConversation(conversation.id) }) { Text("Open conversation") }
                    Divider(color = FolioFreshPalette.line)
                }
            }
        } else {
            FolioPorcelain(Modifier.weight(1f).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Conversation", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { viewModel.clearSelectedChat() }) { Text("Back") }
                }
                state.selectedChatTimeline?.messages?.forEach { message ->
                    FreshChatBubble(message.senderLabel, message.body, message.senderRole.equals("OWNER", true))
                }
                state.selectedChatTimeline?.requests?.forEach { request ->
                    Text("Request: ${request.status} · ${request.initialMessage?.body.orEmpty()}", color = FolioFreshPalette.muted)
                    if (request.status.equals("PENDING", true)) {
                        Row { TextButton(onClick = { viewModel.decideChatRequest(request.id, true) }) { Text("Accept") }; TextButton(onClick = { viewModel.decideChatRequest(request.id, false) }) { Text("Decline") } }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(draft, { draft = it }, Modifier.weight(1f), label = { Text("Message") }, maxLines = 3)
                Button(onClick = { viewModel.sendChatMessage(draft); draft = "" }, enabled = draft.isNotBlank() && !state.isChatBusy) { Text("Send") }
            }
        }
        if (!state.chatError.isNullOrBlank()) FreshMessage(state.chatError!!, true)
    }
}

@Composable
private fun FreshOwnerActivity(state: OwnerUiState, viewModel: OwnerViewModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Renewal requests", style = MaterialTheme.typography.titleLarge)
            if (state.renewalRequests.isEmpty()) Text("No renewal requests need your attention.", color = FolioFreshPalette.muted)
            state.renewalRequests.forEach { request ->
                FreshDocumentRow(request.recipientLabel, request.documentTitle, "${request.deviceLabel} · ${request.status}")
                Text("Decision deadline: ${request.decisionDeadline}", color = FolioFreshPalette.muted, fontSize = 11.sp)
                if (request.status.equals("PENDING", true)) {
                    Row { Button(onClick = { viewModel.decideRenewal(request.id, true) }) { Text("Approve") }; OutlinedButton(onClick = { viewModel.decideRenewal(request.id, false) }) { Text("Decline") } }
                }
                Divider(color = FolioFreshPalette.line)
            }
        }
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Notifications", style = MaterialTheme.typography.titleLarge)
            state.activityNotifications.forEach { item ->
                FreshDocumentRow(item.title, item.body, item.createdAt)
                if (!item.isRead) TextButton(onClick = { viewModel.markActivityNotificationRead(item.id) }) { Text("Mark as read") }
            }
        }
    }
}

@Composable
private fun FreshOwnerSecurity(state: OwnerUiState, viewModel: OwnerViewModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Session security", style = MaterialTheme.typography.titleLarge)
            Text("Credential version ${state.credentialVersion}", color = FolioFreshPalette.muted)
            OutlinedTextField(state.rotationCurrentPassphraseInput, viewModel::updateRotationCurrentPassphrase, Modifier.fillMaxWidth(), label = { Text("Current passphrase") }, singleLine = true)
            OutlinedTextField(state.rotationNewPassphraseInput, viewModel::updateRotationNewPassphrase, Modifier.fillMaxWidth(), label = { Text("New passphrase") }, singleLine = true)
            Button(onClick = { viewModel.rotateCredential() }, enabled = !state.isBusy && state.rotationCurrentPassphraseInput.isNotBlank() && state.rotationNewPassphraseInput.isNotBlank()) { Text("Rotate Owner credential") }
            TextButton(onClick = { viewModel.clearCredentialRotationInputs() }) { Text("Clear fields") }
        }
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Revoke sessions", style = MaterialTheme.typography.titleLarge)
            Text("Revoking all Owner sessions signs out other active sessions. This action cannot be undone.", color = FolioFreshPalette.muted)
            OutlinedButton(onClick = { viewModel.revokeAllSessions() }) { Text("Revoke all sessions") }
            TextButton(onClick = { viewModel.signOut() }) { Text("Sign out of this device") }
        }
    }
}

@Composable
private fun FreshOwnerProfile(state: OwnerUiState, onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { LocalOwnerAvatarStore(context) }
    var avatar by remember { mutableStateOf<Bitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = runCatching {
                    withContext(Dispatchers.IO) {
                        val encoded = context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(32 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 12 * 1024 * 1024) { "Portrait image exceeds the 12 MB import limit." }
                                output.write(buffer, 0, count)
                            }
                            buffer.fill(0)
                            output.toByteArray()
                        } ?: error("The selected portrait could not be read.")
                        try {
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(encoded, 0, encoded.size, bounds)
                            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "The selected image is not a supported picture." }
                            val largest = maxOf(bounds.outWidth, bounds.outHeight)
                            val sample = (largest / 1024).coerceAtLeast(1)
                            val decoded = BitmapFactory.decodeByteArray(
                                encoded, 0, encoded.size,
                                BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
                            ) ?: error("The selected portrait could not be decoded.")
                            val edge = minOf(decoded.width, decoded.height)
                            val crop = Bitmap.createBitmap(
                                decoded, (decoded.width - edge) / 2, (decoded.height - edge) / 2, edge, edge
                            )
                            if (crop !== decoded && !decoded.isRecycled) decoded.recycle()
                            val stored = store.save(crop)
                            if (!crop.isRecycled) crop.recycle()
                            require(stored) { "The portrait could not be saved within the local storage limit." }
                            store.load()
                        } finally {
                            encoded.fill(0)
                        }
                    }
                }
                saved.onSuccess { avatar = it }.onFailure { /* Keep the existing portrait and surface no sensitive file data. */ }
            }
        }
    }
    LaunchedEffect(store) {
        avatar = withContext(Dispatchers.IO) { store.load() }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            if (avatar != null) {
                Image(avatar!!.asImageBitmap(), contentDescription = "Owner profile portrait", modifier = Modifier.size(82.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            } else {
                Box(Modifier.size(82.dp).clip(CircleShape).background(FolioFreshPalette.lavender), contentAlignment = Alignment.Center) {
                    Text("FV", color = FolioFreshPalette.blueDeep, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text("Owner profile", style = MaterialTheme.typography.titleLarge)
            Text("This portrait is stored locally and does not affect Owner authorization.", color = FolioFreshPalette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picker.launch("image/*") }) { Text("Choose portrait") }
                TextButton(onClick = {
                    scope.launch { withContext(Dispatchers.IO) { store.delete() }; avatar?.recycle(); avatar = null }
                }) { Text("Remove") }
            }
            Text("Connected server: ${state.serverUrl}", color = FolioFreshPalette.muted)
            Text("Session expiry: ${state.sessionExpiresAtEpoch}", color = FolioFreshPalette.muted)
            OutlinedButton(onClick = onExit) { Text("Sign out") }
        }
    }
}

@Composable
private fun FreshRecipientWorkspace(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    page: FreshRecipientPage,
    onPage: (FreshRecipientPage) -> Unit,
    bindings: List<PersistedDeviceBinding>,
    selectedBinding: PersistedDeviceBinding?,
    onSelectBinding: (PersistedDeviceBinding) -> Unit,
    onExit: () -> Unit
) {
    when (val screen = state.screenState) {
        RecipientScreenState.Bootstrapping -> FreshCenteredState("Opening your secure folder…", state.isBusy)
        is RecipientScreenState.BootstrapFailed -> FreshRecoveryState(screen.reason, onRetry = viewModel::initialize, onBack = onExit)
        RecipientScreenState.NeedsActivation -> FreshRecipientActivation(state, viewModel, onBack = onExit)
        is RecipientScreenState.Revoked -> FreshRecoveryState(screen.reason, onRetry = viewModel::initialize, onBack = onExit)
        is RecipientScreenState.Disabled -> FreshRecoveryState(screen.reason, onRetry = viewModel::initialize, onBack = onExit)
        is RecipientScreenState.BoundVault -> {
            val pages = FreshRecipientPage.values().toList()
            BoxWithConstraintsCompat { wide ->
                Row(Modifier.fillMaxSize().padding(if (wide) 18.dp else 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (wide) {
                        FolioGlass(Modifier.width(164.dp).fillMaxHeight()) {
                            FreshBrandMark(compact = true)
                            pages.forEach { item -> FreshNavItem(item.label, page == item, { onPage(item) }, Modifier.fillMaxWidth()) }
                            TextButton(onClick = onExit) { Text("Exit") }
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        if (!wide) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pages.forEach { item -> FreshNavItem(item.label, page == item, { onPage(item) }) }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("RECIPIENT WORKSPACE", color = FolioFreshPalette.blueDeep, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(page.label, style = MaterialTheme.typography.headlineMedium)
                            }
                            TextButton(onClick = { selectedBinding?.let(viewModel::renewTokenManually) }) { Text("Renew access") }
                        }
                        if (!state.statusBanner.isNullOrBlank()) FreshMessage(state.statusBanner, false)
                        if (!state.errorBanner.isNullOrBlank()) FreshMessage(state.errorBanner, true)
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (page) {
                                FreshRecipientPage.HOME -> FreshRecipientHome(bindings, onSelectBinding, viewModel)
                                FreshRecipientPage.LIBRARY -> FreshRecipientLibrary(bindings, viewModel)
                                FreshRecipientPage.MESSAGES -> FreshRecipientMessages(state, bindings, viewModel)
                                FreshRecipientPage.ACTIVITY -> FreshRecipientActivity(state, bindings, viewModel)
                                FreshRecipientPage.DEVICE -> FreshRecipientDevice(bindings, selectedBinding, viewModel)
                            }
                        }
                        if (!wide) TextButton(onClick = onExit, modifier = Modifier.align(Alignment.End)) { Text("Exit workspace") }
                    }
                }
            }
        }
    }
}

@Composable
private fun FreshRecipientActivation(state: RecipientUiState, viewModel: RecipientViewModel, onBack: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.Center) {
        FolioPorcelain(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
            FreshVaultCore(Modifier.fillMaxWidth().height(190.dp))
            Text("Activate this device", style = MaterialTheme.typography.headlineMedium)
            Text("Enter the activation code provided by the Owner. Activation binds this device to its assigned document.", color = FolioFreshPalette.muted)
            OutlinedTextField(code, { code = it; viewModel.updateActivationCode(it) }, Modifier.fillMaxWidth(), label = { Text("Activation code") }, singleLine = true)
            if (!state.errorBanner.isNullOrBlank()) FreshMessage(state.errorBanner, true)
            Button(onClick = { viewModel.activateDevice() }, enabled = !state.isBusy && code.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(if (state.isBusy) "Activating…" else "Activate secure access")
            }
            TextButton(onClick = onBack) { Text("Back to role selection") }
        }
    }
}

@Composable
private fun FreshRecipientHome(
    bindings: List<PersistedDeviceBinding>,
    onSelectBinding: (PersistedDeviceBinding) -> Unit,
    viewModel: RecipientViewModel
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Your assigned documents", style = MaterialTheme.typography.titleLarge)
            Text("Only documents assigned to this device are listed here.", color = FolioFreshPalette.muted)
            FreshMetric("Assigned files", bindings.size.toString())
        }
        bindings.forEach { binding ->
            FolioPorcelain(Modifier.fillMaxWidth()) {
                FreshDocumentRow(binding.documentTitle, binding.recipientLabel, "${binding.pageCount} pages · ${binding.keySecurityLevel}")
                Button(onClick = { viewModel.openProtectedDocument(binding); onSelectBinding(binding) }, modifier = Modifier.fillMaxWidth()) { Text("Open protected PDF") }
            }
        }
    }
}

@Composable
private fun FreshRecipientLibrary(bindings: List<PersistedDeviceBinding>, viewModel: RecipientViewModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("My folder", style = MaterialTheme.typography.titleLarge)
            Text("Your assigned document allocations", color = FolioFreshPalette.muted)
            bindings.forEach { binding ->
                FreshDocumentRow(binding.documentTitle, binding.recipientLabel, "${binding.pageCount} pages")
                Button(onClick = { viewModel.openProtectedDocument(binding) }, modifier = Modifier.fillMaxWidth()) { Text("Read document") }
                Divider(color = FolioFreshPalette.line)
            }
        }
    }
}

@Composable
private fun FreshRecipientMessages(state: RecipientUiState, bindings: List<PersistedDeviceBinding>, viewModel: RecipientViewModel) {
    var draft by rememberSaveable { mutableStateOf("") }
    var selectedDevice by rememberSaveable { mutableStateOf(state.chatBindingDeviceId.orEmpty()) }
    val binding = bindings.firstOrNull { it.deviceId == selectedDevice } ?: bindings.firstOrNull()
    LaunchedEffect(binding?.deviceId) { binding?.let(viewModel::loadChatTimeline) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Secure messages", style = MaterialTheme.typography.titleLarge)
            if (bindings.size > 1) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    bindings.forEach { item -> TextButton(onClick = { selectedDevice = item.deviceId; viewModel.loadChatTimeline(item) }) { Text(item.documentTitle) } }
                }
            }
            if (state.chatTimeline == null) {
                Text("Start a conversation with the Owner about this document.", color = FolioFreshPalette.muted)
                OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), label = { Text("First message") }, minLines = 2)
                Button(onClick = { binding?.let { viewModel.startChatRequest(it, draft); draft = "" } }, enabled = binding != null && draft.isNotBlank()) { Text("Send request") }
            } else {
                state.chatTimeline.messages.forEach { message ->
                    FreshChatBubble(message.senderLabel, message.body, message.senderRole.equals("RECIPIENT", true))
                }
                state.chatTimeline.requests.filter { it.status.equals("PENDING", true) }.forEach { request ->
                    Text("Request status: ${request.status}", color = FolioFreshPalette.muted)
                }
                OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), label = { Text("Message") }, maxLines = 3)
                Button(onClick = { binding?.let { viewModel.sendChatMessage(it, draft); draft = "" } }, enabled = binding != null && draft.isNotBlank()) { Text("Send message") }
            }
            if (!state.chatError.isNullOrBlank()) FreshMessage(state.chatError!!, true)
        }
    }
}

@Composable
private fun FreshRecipientActivity(state: RecipientUiState, bindings: List<PersistedDeviceBinding>, viewModel: RecipientViewModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("Activity & notifications", style = MaterialTheme.typography.titleLarge)
            if (state.notifications.isEmpty()) Text("No notifications yet.", color = FolioFreshPalette.muted)
            state.notifications.forEach { item ->
                FreshDocumentRow(item.title, item.body, item.createdAt)
                if (!item.isRead) TextButton(onClick = {
                    val binding = bindings.firstOrNull { it.deviceId == item.deviceId }
                    if (binding != null) viewModel.markNotificationRead(bindings, item)
                }) { Text("Mark as read") }
                Divider(color = FolioFreshPalette.line)
            }
        }
    }
}

@Composable
private fun FreshRecipientDevice(
    bindings: List<PersistedDeviceBinding>,
    selectedBinding: PersistedDeviceBinding?,
    viewModel: RecipientViewModel
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FolioPorcelain(Modifier.fillMaxWidth()) {
            Text("This device", style = MaterialTheme.typography.titleLarge)
            Text("Local binding information is encrypted using Android Keystore. Access tokens are held in memory only.", color = FolioFreshPalette.muted)
            bindings.forEach { binding ->
                FreshDocumentRow(binding.documentTitle, binding.recipientLabel, "${binding.pageCount} pages")
                Text("Device ID: ${binding.deviceId}", color = FolioFreshPalette.muted, fontSize = 11.sp)
                Text("Key fingerprint: ${binding.keyFingerprint}", color = FolioFreshPalette.muted, fontSize = 11.sp)
                TextButton(onClick = { viewModel.renewTokenManually(binding) }) { Text("Renew 24-hour access") }
                TextButton(onClick = { viewModel.unlinkDevice(binding) }) { Text("Unlink this device grant") }
                Divider(color = FolioFreshPalette.line)
            }
        }
    }
}

@Composable
private fun FreshVaultReveal(label: String, code: String?, onContinue: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.Center) {
        FolioPorcelain(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
            FreshVaultCore(Modifier.fillMaxWidth().height(240.dp))
            Text(label, style = MaterialTheme.typography.headlineMedium)
            Text("The vault has accepted the verified authorization state. Presentation never grants access by itself.", color = FolioFreshPalette.muted)
            if (!code.isNullOrBlank()) {
                Text("Vault label", color = FolioFreshPalette.blueDeep, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(code, style = MaterialTheme.typography.headlineLarge, color = FolioFreshPalette.blueDeep)
            }
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Enter secure workspace") }
        }
    }
}

@Composable
private fun FreshPreparation(state: RecipientUiState, onCancel: () -> Unit, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.Center) {
        FolioPorcelain(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
            FreshVaultCore(Modifier.fillMaxWidth().height(180.dp))
            Text("Preparing protected document", style = MaterialTheme.typography.headlineMedium)
            Text("The server prepares the protected pages before the reader opens.", color = FolioFreshPalette.muted)
            LinearProgressIndicator(progress = { (state.preparationPercent.coerceIn(0, 100) / 100f) }, Modifier.fillMaxWidth())
            Text("${state.preparationPercent}% · ${state.preparationPreparedPages} of ${state.preparationTotalPages} pages")
            if (!state.preparationError.isNullOrBlank()) FreshMessage(state.preparationError!!, true)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onRetry) { Text("Retry preparation") }
                OutlinedButton(onClick = onCancel) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun FreshReader(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    lampOn: Boolean,
    onLampChange: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val viewer = state.viewer
    var zoom by rememberSaveable { mutableStateOf(1f) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF0EEE8)).padding(horizontal = 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(viewer.documentBinding?.documentTitle ?: "Protected document", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Secure reading · page ${viewer.currentPage} of ${viewer.totalPages}", color = FolioFreshPalette.muted, fontSize = 12.sp)
            }
            TextButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(1f) }) { Text("−") }
            Text("${(zoom * 100).toInt()}%", color = FolioFreshPalette.muted, fontSize = 12.sp)
            TextButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(3f) }) { Text("+") }
            TextButton(onClick = { onLampChange(!lampOn) }) { Text(if (lampOn) "Lamp on" else "Lamp off") }
            TextButton(onClick = onClose) { Text("Close") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { viewModel.navigateToPage((viewer.currentPage - 1).coerceAtLeast(1)) }, enabled = viewer.currentPage > 1) { Text("Previous") }
            Text("  ${viewer.currentPage} / ${viewer.totalPages}  ", color = FolioFreshPalette.ink)
            OutlinedButton(onClick = { viewModel.navigateToPage((viewer.currentPage + 1).coerceAtMost(viewer.totalPages)) }, enabled = viewer.currentPage < viewer.totalPages) { Text("Next") }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items((1..viewer.totalPages.coerceAtLeast(1)).toList(), key = { it }) { page ->
                LaunchedEffect(viewer.documentBinding?.documentId, page) {
                    viewModel.markViewerPageVisible(page)
                    viewModel.requestViewerPage(page)
                }
                FolioPorcelain(Modifier.fillMaxWidth(), padding = PaddingValues(8.dp)) {
                    val bitmap = viewer.pageBitmaps[page] ?: if (viewer.currentPage == page) viewer.currentBitmap else null
                    if (bitmap != null) {
                        Box {
                            Image(bitmap.asImageBitmap(), contentDescription = "Protected PDF page $page", modifier = Modifier.fillMaxWidth().graphicsLayer(scaleX = zoom, scaleY = zoom).pointerInput(Unit) {
                                detectTransformGestures { _, _, zoomChange, _ -> zoom = (zoom * zoomChange).coerceIn(1f, 3f) }
                            }, contentScale = ContentScale.FillWidth)
                            if (lampOn) Box(Modifier.matchParentSize().background(Color(0x12FFE4A8)))
                        }
                    } else if (viewer.loadingPages.contains(page) || viewer.isLoadingPage && viewer.currentPage == page) {
                        Box(Modifier.fillMaxWidth().height(360.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LinearProgressIndicator(Modifier.width(150.dp))
                                Text("Preparing page $page", color = FolioFreshPalette.muted)
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxWidth().height(240.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(viewer.pageErrors[page] ?: "Page $page is not available yet.", color = FolioFreshPalette.muted)
                            TextButton(onClick = { viewModel.retryViewerPage(page) }) { Text("Retry page") }
                        }
                    }
                    Text("Page $page", color = FolioFreshPalette.muted, fontSize = 11.sp)
                }
            }
        }
        FolioGlass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (lampOn) "Reader Lamp · warm reading light" else "Reader Lamp · ambient light off", fontWeight = FontWeight.SemiBold)
                    Text("Lamp and page illumination share one control state.", color = FolioFreshPalette.muted, fontSize = 11.sp)
                }
                Switch(checked = lampOn, onCheckedChange = onLampChange)
            }
        }
    }
}

@Composable
private fun FreshRecoveryState(message: String, onRetry: () -> Unit, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.Center) {
        FolioPorcelain(Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
            Text("Access needs attention", style = MaterialTheme.typography.headlineMedium)
            FreshMessage(message, true)
            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Try again") }
            TextButton(onClick = onBack) { Text("Back") }
        }
    }
}

@Composable
private fun FreshCenteredState(message: String, busy: Boolean) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        FolioPorcelain(Modifier.widthIn(max = 380.dp)) {
            FreshBrandMark()
            Text(message, style = MaterialTheme.typography.titleLarge)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun FreshBrandMark(compact: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(if (compact) 34.dp else 44.dp).clip(RoundedCornerShape(13.dp)).background(
            Brush.linearGradient(listOf(Color(0xFFE9E1F0), Color(0xFFB8D8E1), Color(0xFFF4E5E7)))
        ), contentAlignment = Alignment.Center) {
            Text("F", color = FolioFreshPalette.blueDeep, fontWeight = FontWeight.Bold, fontSize = if (compact) 18.sp else 24.sp)
        }
        Column {
            Text("FolioVault", fontWeight = FontWeight.SemiBold, fontSize = if (compact) 15.sp else 19.sp, color = FolioFreshPalette.ink)
            if (!compact) Text("PRIVATE DOCUMENT SPACE", color = FolioFreshPalette.muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
        }
    }
}

@Composable
private fun FreshVaultCore(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(size.width, size.height) * .34f
            drawCircle(Brush.radialGradient(listOf(Color(0xFFEAF2EF), Color(0x00EAF2EF)), center = androidx.compose.ui.geometry.Offset(cx, cy), radius = r * 1.8f), radius = r * 1.8f, center = androidx.compose.ui.geometry.Offset(cx, cy))
            for (i in 0..3) {
                val inset = i * r * .12f
                drawRoundRect(
                    Brush.linearGradient(listOf(Color(0xDFFFFFFF), Color(0xA9DCE8E7), Color(0xDFFFFFFF))),
                    topLeft = androidx.compose.ui.geometry.Offset(cx - r + inset, cy - r + inset),
                    size = androidx.compose.ui.geometry.Size((r - inset) * 2, (r - inset) * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f + i * 4f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                )
            }
            drawCircle(Color(0xFF8FC6D7), r * .45f, androidx.compose.ui.geometry.Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f))
            drawCircle(Color(0xFF4F88B0), r * .22f, androidx.compose.ui.geometry.Offset(cx, cy))
            for (i in 0..7) {
                val angle = Math.PI * i / 4.0
                val x = cx + kotlin.math.cos(angle).toFloat() * r * .7f
                val y = cy + kotlin.math.sin(angle).toFloat() * r * .7f
                drawLine(Color(0x9980B8C9), androidx.compose.ui.geometry.Offset(cx, cy), androidx.compose.ui.geometry.Offset(x, y), strokeWidth = 2f)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("OPAL VAULT", color = FolioFreshPalette.blueDeep, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Protected by design", color = FolioFreshPalette.muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun FreshNavItem(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val bg = if (selected) Color(0xDDE3EDF0) else Color.Transparent
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(bg).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp)) {
        Text(label, color = if (selected) FolioFreshPalette.blueDeep else FolioFreshPalette.muted, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, fontSize = 13.sp)
    }
}

@Composable
private fun FreshMetric(label: String, value: String, modifier: Modifier = Modifier) {
    FolioPorcelain(modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = FolioFreshPalette.blueDeep)
        Text(label, color = FolioFreshPalette.muted, fontSize = 12.sp)
    }
}

@Composable
private fun FreshDocumentRow(title: String, subtitle: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = FolioFreshPalette.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(detail, color = FolioFreshPalette.blueDeep, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FreshChatBubble(sender: String, body: String, own: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp))
            .background(if (own) Color(0xFFE5EEF0) else Color(0xFFF3F0EB)).padding(12.dp)
    ) {
        Text(sender, fontSize = 11.sp, color = FolioFreshPalette.blueDeep, fontWeight = FontWeight.Bold)
        Text(body, color = FolioFreshPalette.ink)
    }
}

@Composable
private fun FreshMessage(message: String, error: Boolean) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(if (error) Color(0xFFF8E8E6) else Color(0xFFE8F1EC)).padding(12.dp)) {
        Text(message, color = if (error) FolioFreshPalette.danger else FolioFreshPalette.success, fontSize = 13.sp)
    }
}

@Composable
private fun BoxWithConstraintsCompat(content: @Composable (Boolean) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        content(maxWidth >= 840.dp)
    }
}

private fun Context.displayName(uri: Uri): String? {
    return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}

private fun formatBytes(bytes: Int): String = when {
    bytes >= 1024 * 1024 -> "${"%.1f".format(bytes / (1024f * 1024f))} MB"
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}
