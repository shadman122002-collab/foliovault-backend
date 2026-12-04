package com.example.ui.newui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OwnerDocumentItemDto
import com.example.ui.designsystem.FolioVaultGlassSurface
import com.example.ui.designsystem.FolioVaultPalette
import com.example.ui.designsystem.FolioVaultMonoFont
import com.example.ui.designsystem.FolioVaultShape
import com.example.ui.viewmodel.OwnerUiState
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class OwnerArea { OVERVIEW, DOCUMENTS, SECURITY, PROFILE }

private const val MAX_OWNER_UPLOAD_BYTES = 20 * 1024 * 1024

@Composable
fun OwnerExperience(
    state: OwnerUiState,
    onServerUrlChange: (String) -> Unit,
    onPassphraseChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onRefresh: () -> Unit,
    onUploadPdf: (ByteArray, String, String, String, String) -> Unit,
    onGenerateCode: (String) -> Unit,
    onDismissGeneratedCode: () -> Unit,
    onToggleDocumentAccess: (String, Boolean) -> Unit,
    onRevokeDevice: (String) -> Unit,
    onRotateCredential: (String, String) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onSignOut: () -> Unit,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!state.isAuthenticated) {
        OwnerAccessScreen(
            state = state,
            onServerUrlChange = onServerUrlChange,
            onPassphraseChange = onPassphraseChange,
            onSignIn = onSignIn,
            modifier = modifier,
        )
        return
    }

    var selectedArea by rememberSaveable { mutableStateOf(OwnerArea.OVERVIEW) }

    Column(modifier = modifier.fillMaxSize()) {
        OwnerSectionNavigation(
            selected = selectedArea,
            onSelect = { selectedArea = it },
            expanded = expanded,
        )

        when (selectedArea) {
            OwnerArea.OVERVIEW -> OwnerOverviewScreen(
                state = state,
                onRefresh = onRefresh,
                onUploadPdf = onUploadPdf,
                onGenerateCode = onGenerateCode,
                onDismissGeneratedCode = onDismissGeneratedCode,
                onToggleDocumentAccess = onToggleDocumentAccess,
                onRevokeDevice = onRevokeDevice,
                expanded = expanded,
                modifier = Modifier.weight(1f),
            )

            OwnerArea.DOCUMENTS -> OwnerDocumentsScreen(
                state = state,
                onRefresh = onRefresh,
                onUploadPdf = onUploadPdf,
                onGenerateCode = onGenerateCode,
                onDismissGeneratedCode = onDismissGeneratedCode,
                onToggleDocumentAccess = onToggleDocumentAccess,
                onRevokeDevice = onRevokeDevice,
                expanded = expanded,
                modifier = Modifier.weight(1f),
            )

            OwnerArea.SECURITY -> OwnerSecurityScreen(
                state = state,
                onRotateCredential = onRotateCredential,
                onRevokeAllSessions = onRevokeAllSessions,
                onSignOut = onSignOut,
                modifier = Modifier.weight(1f),
            )

            OwnerArea.PROFILE -> OwnerProfileExperience(
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OwnerAccessScreen(
    state: OwnerUiState,
    onServerUrlChange: (String) -> Unit,
    onPassphraseChange: (String) -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            FolioVaultGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp),
                shape = FolioVaultShape.vault,
                fill = androidx.compose.ui.graphics.Color(0xEAF5FAFF),
                elevation = 9.dp,
            ) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val narrow = maxWidth < 340.dp
                    VaultOwnerIllustration(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(if (narrow) 124.dp else 148.dp)
                            .height(148.dp),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .widthIn(max = if (narrow) 156.dp else 176.dp)
                            .padding(if (narrow) 12.dp else 18.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text("OWNER AUTHORITY", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.CoreBlue, fontWeight = FontWeight.Bold)
                        Text(
                            "Your vault,\nyour decisions.",
                            style = if (narrow) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                            color = FolioVaultPalette.Ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("Sign in to manage document access.", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                    }
                }
            }
        }

        item {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                fill = androidx.compose.ui.graphics.Color(0xF5FFFFFF),
                elevation = 3.dp,
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = FolioVaultPalette.CoreBlue)
                        Text("Owner sign in", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "This area is restricted to the server-authenticated Owner. Your passphrase is sent only to the configured HTTPS service.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                    OutlinedTextField(
                        value = state.serverUrl,
                        onValueChange = onServerUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("HTTPS server URL") },
                        singleLine = true,
                        enabled = !state.isBusy,
                    )
                    OutlinedTextField(
                        value = state.passphraseInput,
                        onValueChange = onPassphraseChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Owner passphrase") },
                        singleLine = true,
                        enabled = !state.isBusy,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    state.errorBanner?.let { OwnerInlineMessage(it, isError = true) }
                    state.statusBanner?.let { OwnerInlineMessage(it, isError = false) }
                    Button(
                        onClick = onSignIn,
                        enabled = !state.isBusy && state.passphraseInput.length >= 8 && state.serverUrl.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("owner_sign_in_button"),
                        shape = FolioVaultShape.control,
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(9.dp))
                        } else {
                            Icon(Icons.Outlined.Lock, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (state.isBusy) "Verifying Owner session…" else "Enter Owner console")
                    }
                }
            }
        }
        item {
            OwnerSecurityNote(
                "Server-controlled access",
                "Owner permissions, activation codes, device revocation and session validity are decided by the server.",
            )
        }
    }
}

@Composable
private fun OwnerSectionNavigation(
    selected: OwnerArea,
    onSelect: (OwnerArea) -> Unit,
    expanded: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (expanded) 32.dp else 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OwnerArea.entries.forEach { area ->
            val label = when (area) {
                OwnerArea.OVERVIEW -> "Overview"
                OwnerArea.DOCUMENTS -> "Documents"
                OwnerArea.SECURITY -> "Security"
                OwnerArea.PROFILE -> "Profile"
            }
            Surface(
                onClick = { onSelect(area) },
                shape = FolioVaultShape.capsule,
                color = if (selected == area) androidx.compose.ui.graphics.Color(0xFFE5F1FF) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.56f),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected == area) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected == area) FolioVaultPalette.CoreBlueDeep else FolioVaultPalette.InkSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun OwnerOverviewScreen(
    state: OwnerUiState,
    onRefresh: () -> Unit,
    onUploadPdf: (ByteArray, String, String, String, String) -> Unit,
    onGenerateCode: (String) -> Unit,
    onDismissGeneratedCode: () -> Unit,
    onToggleDocumentAccess: (String, Boolean) -> Unit,
    onRevokeDevice: (String) -> Unit,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeDevices = state.documents.sumOf { doc -> doc.boundDevices.count { !it.isRevoked } }
    val enabledDocs = state.documents.count { it.isEnabled }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = if (expanded) 32.dp else 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            OwnerHeroCard(
                documentCount = state.documents.size,
                expanded = expanded,
            )
        }
        item {
            OwnerSummaryRow(
                totalDocuments = state.documents.size,
                enabledDocuments = enabledDocs,
                activeDevices = activeDevices,
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Your documents", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Live records from your FolioVault server.", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
                }
                TextButton(onClick = onRefresh, enabled = !state.isBusy) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Refresh")
                }
            }
        }
        if (state.errorBanner != null) item { OwnerInlineMessage(state.errorBanner, isError = true) }
        if (state.statusBanner != null) item { OwnerInlineMessage(state.statusBanner, isError = false) }
        if (state.documents.isEmpty()) {
            item {
                OwnerEmptyDocumentsCard()
            }
        } else {
            items(state.documents.take(4), key = { it.documentId }) { document ->
                OwnerDocumentCard(
                    document = document,
                    busy = state.isBusy,
                    onGenerateCode = { onGenerateCode(document.documentId) },
                    onToggle = { enabled -> onToggleDocumentAccess(document.documentId, enabled) },
                    onRevokeDevice = onRevokeDevice,
                )
            }
        }
        item {
            OwnerUploadPanel(
                busy = state.isBusy,
                onUploadPdf = onUploadPdf,
            )
        }
    }

    GeneratedCodeDialog(
        state = state,
        onDismiss = onDismissGeneratedCode,
    )
}

@Composable
private fun OwnerDocumentsScreen(
    state: OwnerUiState,
    onRefresh: () -> Unit,
    onUploadPdf: (ByteArray, String, String, String, String) -> Unit,
    onGenerateCode: (String) -> Unit,
    onDismissGeneratedCode: () -> Unit,
    onToggleDocumentAccess: (String, Boolean) -> Unit,
    onRevokeDevice: (String) -> Unit,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    var documentQuery by remember { mutableStateOf("") }
    val filteredDocuments = state.documents.filter { document ->
        val query = documentQuery.trim()
        query.isEmpty() ||
            document.title.contains(query, ignoreCase = true) ||
            document.recipientLabel.contains(query, ignoreCase = true) ||
            document.ownerNote.contains(query, ignoreCase = true)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = if (expanded) 32.dp else 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Document library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text(state.documents.size.toString() + " server records", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
                }
                TextButton(onClick = onRefresh, enabled = !state.isBusy) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Refresh")
                }
            }
        }
        item {
            OutlinedTextField(
                value = documentQuery,
                onValueChange = { documentQuery = it },
                modifier = Modifier.fillMaxWidth().testTag("owner_document_search"),
                placeholder = { Text("Search title, recipient, or note") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                enabled = !state.isBusy,
            )
        }
        if (state.errorBanner != null) item { OwnerInlineMessage(state.errorBanner, isError = true) }
        if (state.statusBanner != null) item { OwnerInlineMessage(state.statusBanner, isError = false) }
        if (state.documents.isEmpty()) {
            item { OwnerEmptyDocumentsCard() }
        } else if (filteredDocuments.isEmpty()) {
            item {
                OwnerInlineMessage(
                    "No documents match this search. Try a different title, recipient, or note.",
                    isError = false,
                )
            }
        } else {
            items(filteredDocuments, key = { it.documentId }) { document ->
                OwnerDocumentCard(
                    document = document,
                    busy = state.isBusy,
                    onGenerateCode = { onGenerateCode(document.documentId) },
                    onToggle = { enabled -> onToggleDocumentAccess(document.documentId, enabled) },
                    onRevokeDevice = onRevokeDevice,
                )
            }
        }
        item {
            OwnerUploadPanel(busy = state.isBusy, onUploadPdf = onUploadPdf)
        }
    }

    GeneratedCodeDialog(state = state, onDismiss = onDismissGeneratedCode)
}

@Composable
private fun OwnerHeroCard(
    documentCount: Int,
    expanded: Boolean,
) {
    FolioVaultGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (expanded) 226.dp else 206.dp),
        shape = FolioVaultShape.vault,
        fill = androidx.compose.ui.graphics.Color(0xEAF8FCFF),
        elevation = 9.dp,
    ) {
        Box(Modifier.fillMaxSize()) {
            VaultOwnerIllustration(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(if (expanded) 270.dp else 130.dp)
                    .height(190.dp),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(if (expanded) 390.dp else 158.dp)
                    .padding(if (expanded) 28.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("OWNER WORKSPACE", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.CoreBlue, fontWeight = FontWeight.Bold)
                Text("Secure. Organize. Assign.", style = if (expanded) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge, color = FolioVaultPalette.Ink, fontWeight = FontWeight.SemiBold)
                Text(
                    documentCount.toString() + " documents under your control",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
        }
    }
}

@Composable
private fun OwnerSummaryRow(
    totalDocuments: Int,
    enabledDocuments: Int,
    activeDevices: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        OwnerMetricCard("Documents", totalDocuments.toString(), Icons.Outlined.Description, Modifier.weight(1f))
        OwnerMetricCard("Enabled", enabledDocuments.toString(), Icons.Outlined.CheckCircle, Modifier.weight(1f))
        OwnerMetricCard("Bound devices", activeDevices.toString(), Icons.Outlined.Security, Modifier.weight(1f))
    }
}

@Composable
private fun OwnerMetricCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    FolioVaultGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(19.dp),
        fill = androidx.compose.ui.graphics.Color(0xECFFFFFF),
        elevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(icon, contentDescription = null, tint = FolioVaultPalette.CoreBlue, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = FolioVaultPalette.Ink)
            Text(label, style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun OwnerDocumentCard(
    document: OwnerDocumentItemDto,
    busy: Boolean,
    onGenerateCode: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRevokeDevice: (String) -> Unit,
) {
    val activeDevices = document.boundDevices.filter { !it.isRevoked }
    var confirmRevoke by rememberSaveable(document.documentId) { mutableStateOf<String?>(null) }

    FolioVaultGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        fill = androidx.compose.ui.graphics.Color(0xF5FFFFFF),
        elevation = 3.dp,
    ) {
        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(androidx.compose.ui.graphics.Color(0xFFE8F3FF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlue)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(document.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(document.recipientLabel, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (document.isEnabled) "Enabled" else "Disabled", style = MaterialTheme.typography.labelSmall, color = if (document.isEnabled) FolioVaultPalette.Success else FolioVaultPalette.Danger, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = document.isEnabled,
                        onCheckedChange = onToggle,
                        enabled = !busy,
                    )
                }
            }

            Text(
                document.pageCount.toString() + " pages  ·  " + formatFileSize(document.fileSizeBytes.toLong()),
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkSecondary,
            )

            document.latestActivation?.let { activation ->
                val activationLabel = when {
                    activation.isInvalidated -> "Previous code replaced"
                    activation.isConsumed -> "Code activated"
                    else -> "Code not yet used"
                }
                Surface(
                    color = Color(0xFFEAF3FF),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            activationLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = FolioVaultPalette.CoreBlueDeep,
                        )
                        Text(
                            "Reference " + activation.activationRef + " · expires " + activation.expiresAt,
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                }
            }

            if (document.ownerNote.isNotBlank()) {
                Text(document.ownerNote, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (activeDevices.isEmpty()) "No active device binding" else activeDevices.size.toString() + " active device binding(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.InkSecondary,
                )
                TextButton(
                    onClick = onGenerateCode,
                    enabled = !busy && document.isEnabled && activeDevices.isEmpty(),
                    modifier = Modifier.testTag("owner_generate_activation_code_button"),
                ) {
                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Issue code")
                }
            }

            if (activeDevices.isNotEmpty()) {
                HorizontalDivider(color = FolioVaultPalette.GlassEdgeCool)
                Text("BOUND DEVICES", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted, fontWeight = FontWeight.Bold)
                activeDevices.forEach { device ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.Success, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(device.deviceLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(device.keySecurityLevel.replace('_', ' '), style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                        }
                        TextButton(onClick = { confirmRevoke = device.deviceId }, enabled = !busy) {
                            Text("Revoke", color = FolioVaultPalette.Danger)
                        }
                    }
                }
            }
        }
    }

    confirmRevoke?.let { deviceId ->
        AlertDialog(
            onDismissRequest = { confirmRevoke = null },
            title = { Text("Revoke this device?") },
            text = { Text("The server will revoke this device's access to this document. The recipient will no longer be able to fetch protected pages.") },
            confirmButton = {
                TextButton(onClick = { confirmRevoke = null; onRevokeDevice(deviceId) }) {
                    Text("Revoke device", color = FolioVaultPalette.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmRevoke = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun OwnerEmptyDocumentsCard() {
    FolioVaultGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        fill = androidx.compose.ui.graphics.Color(0xF5FFFFFF),
        elevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlue, modifier = Modifier.size(32.dp))
            Text("Your document library is empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Use the upload panel below to create the first encrypted document record.", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
        }
    }
}

@Composable
private fun OwnerUploadPanel(
    busy: Boolean,
    onUploadPdf: (ByteArray, String, String, String, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("document.pdf") }
    var title by remember { mutableStateOf("") }
    var recipientLabel by remember { mutableStateOf("") }
    var ownerNote by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var readingFile by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            localError = null
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val column = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (column >= 0) selectedFileName = it.getString(column) ?: "document.pdf"
                }
            }
            if (title.isBlank()) title = selectedFileName.substringBeforeLast('.', selectedFileName)
        }
    }

    FolioVaultGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        fill = androidx.compose.ui.graphics.Color(0xEFFFFFFF),
        elevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = FolioVaultPalette.CoreBlue)
                Text("Upload a protected PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Each upload becomes a separate encrypted document record. Choose a recipient label before uploading.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkSecondary,
            )
            OutlinedButton(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                enabled = !busy && !readingFile,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("owner_upload_pdf_button"),
                shape = FolioVaultShape.control,
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (selectedUri == null) "Choose PDF" else selectedFileName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            selectedUri?.let {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Document title") },
                    singleLine = true,
                    enabled = !readingFile && !busy,
                )
                OutlinedTextField(
                    value = recipientLabel,
                    onValueChange = { recipientLabel = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Recipient label") },
                    singleLine = true,
                    enabled = !readingFile && !busy,
                )
                OutlinedTextField(
                    value = ownerNote,
                    onValueChange = { ownerNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Private owner note (optional)") },
                    minLines = 2,
                    enabled = !readingFile && !busy,
                )
                Button(
                    onClick = {
                        val uri = selectedUri ?: return@Button
                        readingFile = true
                        localError = null
                        scope.launch {
                            val outcome = withContext(Dispatchers.IO) {
                                runCatching {
                                    val input = context.contentResolver.openInputStream(uri)
                                        ?: error("The selected file could not be opened.")
                                    input.use { stream ->
                                        val output = ByteArrayOutputStream()
                                        val buffer = ByteArray(8192)
                                        var total = 0
                                        while (true) {
                                            val count = stream.read(buffer)
                                            if (count < 0) break
                                            total += count
                                            require(total <= MAX_OWNER_UPLOAD_BYTES) {
                                                "PDF exceeds the 20 MB upload limit."
                                            }
                                            output.write(buffer, 0, count)
                                        }
                                        output.toByteArray()
                                    }
                                }
                            }
                            readingFile = false
                            outcome.onSuccess { bytes ->
                                onUploadPdf(bytes, selectedFileName, title.trim(), recipientLabel.trim(), ownerNote.trim())
                                selectedUri = null
                                title = ""
                                recipientLabel = ""
                                ownerNote = ""
                            }.onFailure { error ->
                                localError = error.message ?: "The selected PDF could not be read."
                            }
                        }
                    },
                    enabled = !busy && !readingFile && selectedUri != null && title.isNotBlank() && recipientLabel.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = FolioVaultShape.control,
                ) {
                    if (readingFile || busy) {
                        CircularProgressIndicator(color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(17.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(9.dp))
                    }
                    Text(if (readingFile) "Reading selected file…" else if (busy) "Processing upload…" else "Encrypt and upload")
                }
            }

            localError?.let { OwnerInlineMessage(it, isError = true) }
        }
    }
}

@Composable
private fun GeneratedCodeDialog(
    state: OwnerUiState,
    onDismiss: () -> Unit,
) {
    val generated = state.latestGeneratedCode ?: return
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Key, contentDescription = null, tint = FolioVaultPalette.CoreBlue) },
        title = { Text("One-time activation code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Shown once only. Copy it and share it privately with the intended recipient.")
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = androidx.compose.ui.graphics.Color(0xFFEAF3FF),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        generated.activationCode,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FolioVaultMonoFont),
                        fontWeight = FontWeight.Bold,
                        color = FolioVaultPalette.CoreBlueDeep,
                    )
                }
                Text("Reference: " + generated.activationRef, style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                Text("Expires: " + generated.expiresAt, style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
            }
        },
        confirmButton = {
            Button(onClick = { clipboard.setText(AnnotatedString(generated.activationCode)); onDismiss() }) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text("Copy and close")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Dismiss") }
        },
    )
}

@Composable
private fun OwnerSecurityScreen(
    state: OwnerUiState,
    onRotateCredential: (String, String) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentPassphrase by remember { mutableStateOf("") }
    var newPassphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var confirmRevokeSessions by rememberSaveable { mutableStateOf(false) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                fill = androidx.compose.ui.graphics.Color(0xF5FFFFFF),
                elevation = 3.dp,
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.Success)
                        Text("Owner session", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Authenticated. Session tokens remain in memory and are not persisted by the client.", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                    Text("Credential version " + state.credentialVersion.toString(), style = MaterialTheme.typography.labelMedium, color = FolioVaultPalette.InkMuted)
                    Text(
                        "Session expires " + formatOwnerSessionExpiry(state.sessionExpiresAtEpoch),
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioVaultPalette.InkMuted,
                    )
                }
            }
        }
        item {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                fill = androidx.compose.ui.graphics.Color(0xF5FFFFFF),
                elevation = 3.dp,
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Rotate Owner passphrase", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = currentPassphrase,
                        onValueChange = { currentPassphrase = it; localError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Current passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    OutlinedTextField(
                        value = newPassphrase,
                        onValueChange = { newPassphrase = it; localError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("New passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    OutlinedTextField(
                        value = confirmPassphrase,
                        onValueChange = { confirmPassphrase = it; localError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Confirm new passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    localError?.let { OwnerInlineMessage(it, isError = true) }
                    Button(
                        onClick = {
                            when {
                                currentPassphrase.isBlank() -> localError = "Enter the current passphrase."
                                newPassphrase.length < 14 -> localError = "Use at least 14 characters for the new passphrase."
                                newPassphrase != confirmPassphrase -> localError = "The new passphrases do not match."
                                else -> {
                                    onRotateCredential(currentPassphrase, newPassphrase)
                                    currentPassphrase = ""
                                    newPassphrase = ""
                                    confirmPassphrase = ""
                                    localError = null
                                }
                            }
                        },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = FolioVaultShape.control,
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Update passphrase")
                    }
                }
            }
        }
        item {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                fill = androidx.compose.ui.graphics.Color(0xF5FFFFFF),
                elevation = 3.dp,
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Session controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Revoking all Owner sessions invalidates every active Owner session, including this one.", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                    OutlinedButton(
                        onClick = { confirmRevokeSessions = true },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = FolioVaultShape.control,
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Revoke all Owner sessions")
                    }
                    OutlinedButton(
                        onClick = { confirmSignOut = true },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = FolioVaultShape.control,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign out")
                    }
                    state.errorBanner?.let { OwnerInlineMessage(it, isError = true) }
                    state.statusBanner?.let { OwnerInlineMessage(it, isError = false) }
                }
            }
        }
    }

    if (confirmRevokeSessions) {
        AlertDialog(
            onDismissRequest = { confirmRevokeSessions = false },
            title = { Text("Revoke all Owner sessions?") },
            text = { Text("This invalidates every active Owner session, including the current one. You will need to sign in again.") },
            confirmButton = {
                TextButton(onClick = { confirmRevokeSessions = false; onRevokeAllSessions() }) {
                    Text("Revoke sessions", color = FolioVaultPalette.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmRevokeSessions = false }) { Text("Cancel") } },
        )
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out of Owner console?") },
            text = { Text("The current Owner session will be ended on the server.") },
            confirmButton = {
                TextButton(onClick = { confirmSignOut = false; onSignOut() }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun OwnerInlineMessage(message: String, isError: Boolean) {
    val tint = if (isError) FolioVaultPalette.Danger else FolioVaultPalette.Success
    val background = if (isError) FolioVaultPalette.DangerSurface else FolioVaultPalette.SuccessSurface
    Surface(color = background, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth()) {
        Text(message, modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp), style = MaterialTheme.typography.bodySmall, color = tint)
    }
}

@Composable
private fun OwnerSecurityNote(title: String, body: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.CoreBlue, modifier = Modifier.size(19.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = FolioVaultPalette.Ink)
            Text(body, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
        }
    }
}

@Composable
private fun VaultOwnerIllustration(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.38f
            val center = Offset(size.width * 0.54f, size.height * 0.50f)
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(Color(0x776AD9FF), Color(0x1E579CFF), Color.Transparent),
                    center = center,
                    radius = radius * 1.8f,
                ),
                radius = radius * 1.8f,
                center = center,
            )
            drawCircle(
                color = Color(0x6675BDE5),
                radius = radius,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = Color(0x6675BDE5),
                radius = radius * 0.78f,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
            )
        }
        VaultCoreIllustration(modifier = Modifier.fillMaxSize(0.70f))
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return bytes.toString() + " B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
    return String.format(java.util.Locale.US, "%.1f MB", kb / 1024.0)
}


private fun formatOwnerSessionExpiry(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "unavailable"
    return runCatching {
        val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.getDefault())
        Instant.ofEpochSecond(epochSeconds)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }.getOrDefault("unavailable")
}
