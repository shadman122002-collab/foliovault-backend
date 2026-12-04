package com.example.ui.newui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.PersistedDeviceBinding
import com.example.ui.designsystem.FolioVaultAtmosphere
import com.example.ui.designsystem.FolioVaultGlassSurface
import com.example.ui.designsystem.FolioVaultPalette
import com.example.ui.designsystem.FolioVaultShape
import com.example.ui.viewmodel.BoundGrantState
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState

private enum class VaultRole { RECIPIENT, OWNER }

@Composable
fun FolioVaultExperience(
    recipientState: RecipientUiState,
    ownerState: OwnerUiState,
    onRecipientServerUrlChange: (String) -> Unit,
    onActivationCodeChange: (String) -> Unit,
    onActivate: () -> Unit,
    onCancelAddingDocument: () -> Unit,
    onAddDocument: () -> Unit,
    onOpenDocument: (PersistedDeviceBinding) -> Unit,
    onRenewToken: (PersistedDeviceBinding) -> Unit,
    onUnlinkDevice: (PersistedDeviceBinding) -> Unit,
    onOwnerServerUrlChange: (String) -> Unit,
    onOwnerPassphraseChange: (String) -> Unit,
    onOwnerSignIn: () -> Unit,
    onOwnerRefresh: () -> Unit,
    onOwnerUploadPdf: (ByteArray, String, String, String, String) -> Unit,
    onOwnerGenerateCode: (String) -> Unit,
    onOwnerDismissGeneratedCode: () -> Unit,
    onOwnerToggleDocumentAccess: (String, Boolean) -> Unit,
    onOwnerRevokeDevice: (String) -> Unit,
    onOwnerRotateCredential: (String, String) -> Unit,
    onOwnerRevokeAllSessions: () -> Unit,
    onOwnerSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedRole by rememberSaveable {
        mutableStateOf(if (ownerState.isAuthenticated) VaultRole.OWNER else VaultRole.RECIPIENT)
    }
    var welcomeDismissed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(ownerState.isAuthenticated) {
        if (ownerState.isAuthenticated) {
            selectedRole = VaultRole.OWNER
        }
    }

    val showWelcome = !welcomeDismissed &&
        recipientState.screenState is RecipientScreenState.NeedsActivation &&
        !ownerState.isAuthenticated

    if (showWelcome) {
        FolioVaultWelcomeScreen(
            onGetStarted = {
                welcomeDismissed = true
                selectedRole = VaultRole.RECIPIENT
            },
            onOwnerAccess = {
                welcomeDismissed = true
                selectedRole = VaultRole.OWNER
            },
            modifier = modifier,
        )
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val medium = maxWidth >= 600.dp
        val expanded = maxWidth >= 840.dp
        FolioVaultAtmosphere {
            Row(modifier = Modifier.fillMaxSize()) {
                if (expanded) {
                    FolioVaultSideNavigation(
                        selectedRole = selectedRole,
                        onSelectRole = { selectedRole = it },
                        modifier = Modifier
                            .width(224.dp)
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(start = 16.dp, top = 20.dp, bottom = 18.dp),
                    )
                } else if (medium) {
                    FolioVaultMediumRail(
                        selectedRole = selectedRole,
                        onSelectRole = { selectedRole = it },
                        modifier = Modifier
                            .width(76.dp)
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(start = 8.dp, top = 18.dp, bottom = 14.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                ) {
                    FolioVaultTopHeader(
                        selectedRole = selectedRole,
                        modifier = Modifier.padding(horizontal = if (expanded) 32.dp else 20.dp),
                    )

                    AnimatedContent(
                        targetState = selectedRole,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "vault-role-content",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) { role ->
                        when (role) {
                            VaultRole.RECIPIENT -> RecipientExperience(
                                state = recipientState,
                                onServerUrlChange = onRecipientServerUrlChange,
                                onActivationCodeChange = onActivationCodeChange,
                                onActivate = onActivate,
                                onCancelAdding = onCancelAddingDocument,
                                onAddDocument = onAddDocument,
                                onOpenDocument = onOpenDocument,
                                onRenewToken = onRenewToken,
                                onUnlinkDevice = onUnlinkDevice,
                                expanded = expanded,
                                modifier = Modifier.fillMaxSize(),
                            )

                            VaultRole.OWNER -> OwnerExperience(
                                state = ownerState,
                                onServerUrlChange = onOwnerServerUrlChange,
                                onPassphraseChange = onOwnerPassphraseChange,
                                onSignIn = onOwnerSignIn,
                                onRefresh = onOwnerRefresh,
                                onUploadPdf = onOwnerUploadPdf,
                                onGenerateCode = onOwnerGenerateCode,
                                onDismissGeneratedCode = onOwnerDismissGeneratedCode,
                                onToggleDocumentAccess = onOwnerToggleDocumentAccess,
                                onRevokeDevice = onOwnerRevokeDevice,
                                onRotateCredential = onOwnerRotateCredential,
                                onRevokeAllSessions = onOwnerRevokeAllSessions,
                                onSignOut = onOwnerSignOut,
                                expanded = expanded,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    if (!medium) {
                        FolioVaultBottomNavigation(
                            selectedRole = selectedRole,
                            onSelectRole = { selectedRole = it },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolioVaultTopHeader(
    selectedRole: VaultRole,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.linearGradient(
                        listOf(FolioVaultPalette.CoreBlueDeep, FolioVaultPalette.CoreBlue, FolioVaultPalette.CoreCyan),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = "FolioVault",
                tint = Color.White,
                modifier = Modifier.size(23.dp),
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "FolioVault",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = FolioVaultPalette.Ink,
            )
            Text(
                text = if (selectedRole == VaultRole.RECIPIENT) "YOUR PRIVATE DOCUMENT SPACE" else "OWNER CONTROL CENTER",
                style = MaterialTheme.typography.labelSmall,
                color = FolioVaultPalette.InkMuted,
                fontWeight = FontWeight.Medium,
            )
        }

        Surface(
            shape = FolioVaultShape.capsule,
            color = Color.White.copy(alpha = 0.78f),
            border = androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.GlassEdgeCool),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = FolioVaultPalette.Success,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (selectedRole == VaultRole.RECIPIENT) "DEVICE-BOUND" else "OWNER SESSION",
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.InkSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun FolioVaultSideNavigation(
    selectedRole: VaultRole,
    onSelectRole: (VaultRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    FolioVaultGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(30.dp),
        fill = Color(0xDDF9FCFF),
        edge = Color.White.copy(alpha = 0.88f),
        elevation = 7.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "WORKSPACE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = FolioVaultPalette.InkMuted,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
            NavigationChoice(
                title = "Recipient vault",
                subtitle = "Documents assigned to this device",
                icon = Icons.Outlined.FolderOpen,
                selected = selectedRole == VaultRole.RECIPIENT,
                onClick = { onSelectRole(VaultRole.RECIPIENT) },
                modifier = Modifier.testTag("nav_recipient_tab"),
            )
            NavigationChoice(
                title = "Owner console",
                subtitle = "Manage documents and access",
                icon = Icons.Outlined.AdminPanelSettings,
                selected = selectedRole == VaultRole.OWNER,
                onClick = { onSelectRole(VaultRole.OWNER) },
                modifier = Modifier.testTag("nav_owner_tab"),
            )
            Spacer(Modifier.weight(1f))
            HorizontalDivider(color = FolioVaultPalette.GlassEdgeCool)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(FolioVaultPalette.GlassBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = FolioVaultPalette.CoreBlue)
                }
                Column {
                    Text("Private by design", style = MaterialTheme.typography.labelMedium, color = FolioVaultPalette.Ink)
                    Text("Protected reader", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                }
            }
        }
    }
}

@Composable
private fun NavigationChoice(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = if (selected) Color(0xFFE8F3FF) else Color.Transparent,
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) FolioVaultPalette.CoreBlue else FolioVaultPalette.InkSecondary,
                modifier = Modifier.size(21.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
            }
        }
    }
}


@Composable
private fun FolioVaultMediumRail(
    selectedRole: VaultRole,
    onSelectRole: (VaultRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    FolioVaultGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        fill = Color(0xEAF9FCFF),
        edge = Color.White.copy(alpha = 0.88f),
        elevation = 5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MediumRailItem(
                label = "Recipient vault",
                icon = Icons.Outlined.FolderOpen,
                selected = selectedRole == VaultRole.RECIPIENT,
                onClick = { onSelectRole(VaultRole.RECIPIENT) },
                tag = "nav_recipient_tab",
            )
            MediumRailItem(
                label = "Owner console",
                icon = Icons.Outlined.AdminPanelSettings,
                selected = selectedRole == VaultRole.OWNER,
                onClick = { onSelectRole(VaultRole.OWNER) },
                tag = "nav_owner_tab",
            )
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.Outlined.Security,
                contentDescription = "Protected document workspace",
                tint = FolioVaultPalette.Success,
                modifier = Modifier.padding(bottom = 12.dp).size(22.dp),
            )
        }
    }
}

@Composable
private fun MediumRailItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(52.dp)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) Color(0xFFE4F1FF) else Color.Transparent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) FolioVaultPalette.CoreBlue else FolioVaultPalette.InkSecondary,
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

@Composable
private fun FolioVaultBottomNavigation(
    selectedRole: VaultRole,
    onSelectRole: (VaultRole) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        FolioVaultGlassSurface(
            shape = FolioVaultShape.capsule,
            fill = Color(0xEAFBFDFF),
            edge = Color.White.copy(alpha = 0.95f),
            elevation = 12.dp,
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RoleNavItem(
                    label = "Recipient",
                    icon = Icons.Outlined.FolderOpen,
                    selected = selectedRole == VaultRole.RECIPIENT,
                    onClick = { onSelectRole(VaultRole.RECIPIENT) },
                    modifier = Modifier.testTag("nav_recipient_tab"),
                )
                RoleNavItem(
                    label = "Owner",
                    icon = Icons.Outlined.AdminPanelSettings,
                    selected = selectedRole == VaultRole.OWNER,
                    onClick = { onSelectRole(VaultRole.OWNER) },
                    modifier = Modifier.testTag("nav_owner_tab"),
                )
            }
        }
    }
}

@Composable
private fun RoleNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = FolioVaultShape.capsule,
        color = if (selected) Color(0xFFE6F2FF) else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) FolioVaultPalette.CoreBlue else FolioVaultPalette.InkSecondary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) FolioVaultPalette.CoreBlueDeep else FolioVaultPalette.InkSecondary,
            )
        }
    }
}

@Composable
private fun RecipientExperience(
    state: RecipientUiState,
    onServerUrlChange: (String) -> Unit,
    onActivationCodeChange: (String) -> Unit,
    onActivate: () -> Unit,
    onCancelAdding: () -> Unit,
    onAddDocument: () -> Unit,
    onOpenDocument: (PersistedDeviceBinding) -> Unit,
    onRenewToken: (PersistedDeviceBinding) -> Unit,
    onUnlinkDevice: (PersistedDeviceBinding) -> Unit,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    when {
        state.screenState is RecipientScreenState.Bootstrapping -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = FolioVaultPalette.CoreBlue)
                    Text("Opening your private vault…", color = FolioVaultPalette.InkSecondary)
                }
            }
        }

        state.screenState is RecipientScreenState.NeedsActivation || state.isAddingDocument -> {
            ActivationExperience(
                state = state,
                onServerUrlChange = onServerUrlChange,
                onActivationCodeChange = onActivationCodeChange,
                onActivate = onActivate,
                onCancel = if (state.isAddingDocument) onCancelAdding else null,
                modifier = modifier,
            )
        }

        state.screenState is RecipientScreenState.BoundVault -> {
            val grants = (state.screenState as RecipientScreenState.BoundVault).grants
            RecipientVaultOverview(
                state = state,
                grants = grants,
                onAddDocument = onAddDocument,
                onOpenDocument = onOpenDocument,
                onRenewToken = onRenewToken,
                onUnlinkDevice = onUnlinkDevice,
                expanded = expanded,
                modifier = modifier,
            )
        }

        state.screenState is RecipientScreenState.Revoked -> {
            RestrictedRecipientState(
                title = "Device access was revoked",
                detail = state.screenState.reason,
                actionLabel = "Remove local record",
                onAction = { onUnlinkDevice(state.screenState.binding) },
                modifier = modifier,
                primaryActionDestructive = true,
            )
        }

        state.screenState is RecipientScreenState.Disabled -> {
            RestrictedRecipientState(
                title = "Document access is paused",
                detail = state.screenState.reason,
                actionLabel = "Check access again",
                onAction = { onOpenDocument(state.screenState.binding) },
                secondaryActionLabel = "Remove locally",
                onSecondaryAction = { onUnlinkDevice(state.screenState.binding) },
                modifier = modifier,
                secondaryActionDestructive = true,
            )
        }

        else -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Text("Your vault state is not available yet.", color = FolioVaultPalette.InkSecondary)
            }
        }
    }

}

@Composable
private fun ActivationExperience(
    state: RecipientUiState,
    onServerUrlChange: (String) -> Unit,
    onActivationCodeChange: (String) -> Unit,
    onActivate: () -> Unit,
    onCancel: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            FolioVaultGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                shape = FolioVaultShape.vault,
                fill = Color(0xDDF6FBFF),
                elevation = 10.dp,
            ) {
                Box(Modifier.fillMaxSize()) {
                    VaultCoreIllustration(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(142.dp)
                            .padding(end = 10.dp),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .widthIn(max = 166.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            if (onCancel == null) "A private space for your documents" else "Add another protected document",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FolioVaultPalette.Ink,
                        )
                        Text(
                            "Access is granted by the owner and bound to this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                }
            }
        }
        item {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                fill = Color(0xF4FFFFFF),
                elevation = 3.dp,
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Key, contentDescription = null, tint = FolioVaultPalette.CoreBlue)
                        Text("Device activation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "Enter the secure server address and the single-use code provided by the document owner.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioVaultPalette.InkSecondary,
                    )
                    OutlinedTextField(
                        value = state.serverUrl,
                        onValueChange = onServerUrlChange,
                        modifier = Modifier.fillMaxWidth().testTag("activation_server_url_input"),
                        label = { Text("HTTPS server URL") },
                        singleLine = true,
                        enabled = !state.isBusy,
                    )
                    OutlinedTextField(
                        value = state.activationCodeInput,
                        onValueChange = onActivationCodeChange,
                        modifier = Modifier.fillMaxWidth().testTag("activation_code_input"),
                        label = { Text("One-time activation code") },
                        singleLine = true,
                        enabled = !state.isBusy,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    )
                    state.errorBanner?.let { InlineStatusMessage(it, isError = true) }
                    state.statusBanner?.let { InlineStatusMessage(it, isError = false) }
                    Button(
                        onClick = onActivate,
                        enabled = !state.isBusy && state.activationCodeInput.isNotBlank() && state.serverUrl.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("activate_button"),
                        shape = FolioVaultShape.control,
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                        } else {
                            Icon(Icons.Outlined.Lock, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (state.isBusy) "Authorizing this device…" else "Unlock this document")
                    }
                    if (onCancel != null) {
                        TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Return to my vault")
                        }
                    }
                }
            }
        }
        item {
            SecurityFootnote(
                title = "Access stays with this device",
                body = "The document is rendered by the server as watermarked page images. The app does not download or store the original PDF.",
            )
        }
    }
}

@Composable
private fun RecipientVaultOverview(
    state: RecipientUiState,
    grants: BoundGrantState,
    onAddDocument: () -> Unit,
    onOpenDocument: (PersistedDeviceBinding) -> Unit,
    onRenewToken: (PersistedDeviceBinding) -> Unit,
    onUnlinkDevice: (PersistedDeviceBinding) -> Unit,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    var documentQuery by rememberSaveable { mutableStateOf("") }
    val filteredBindings = remember(grants.bindings, documentQuery) {
        val query = documentQuery.trim()
        if (query.isEmpty()) {
            grants.bindings
        } else {
            grants.bindings.filter { binding ->
                binding.documentTitle.contains(query, ignoreCase = true) ||
                    binding.recipientLabel.contains(query, ignoreCase = true) ||
                    binding.activationRef.contains(query, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = if (expanded) 32.dp else 20.dp,
            end = if (expanded) 32.dp else 20.dp,
            top = 10.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            FolioVaultGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (expanded) 224.dp else 206.dp),
                shape = FolioVaultShape.vault,
                fill = Color(0xEAF8FCFF),
                elevation = 9.dp,
            ) {
                Box(Modifier.fillMaxSize()) {
                    VaultCoreIllustration(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(if (expanded) 240.dp else 136.dp)
                            .padding(end = 10.dp),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .widthIn(max = if (expanded) 380.dp else 154.dp)
                            .padding(if (expanded) 28.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text("YOUR VAULT IS READY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FolioVaultPalette.CoreBlue)
                        Text(
                            "Your documents.\nYour control.",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FolioVaultPalette.Ink,
                        )
                        Text(
                            grants.bindings.size.toString() + " protected document(s) on this device",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Your documents", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Only documents activated for this device appear here.", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
                }
                OutlinedButton(
                    onClick = onAddDocument,
                    enabled = !state.isBusy,
                    shape = FolioVaultShape.capsule,
                    modifier = Modifier.testTag("add_another_document_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Add")
                }
            }
        }

        item {
            OutlinedTextField(
                value = documentQuery,
                onValueChange = { documentQuery = it },
                modifier = Modifier.fillMaxWidth().testTag("recipient_document_search"),
                placeholder = { Text("Search documents") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                enabled = !state.isBusy,
            )
        }

        if (state.errorBanner != null) {
            item { InlineStatusMessage(state.errorBanner, isError = true) }
        }
        if (state.statusBanner != null) {
            item { InlineStatusMessage(state.statusBanner, isError = false) }
        }

        if (filteredBindings.isEmpty()) {
            item {
                SecurityFootnote(
                    title = if (grants.bindings.isEmpty()) "No documents yet" else "No matching documents",
                    body = if (grants.bindings.isEmpty()) "Activate a document using the one-time code shared by its Owner." else "Try another title, recipient label, or activation reference.",
                )
            }
        }

        items(filteredBindings, key = { it.deviceId }) { binding ->
            val active = binding.deviceId in grants.activeTokenDeviceIds
            RecipientDocumentCard(
                binding = binding,
                activeToken = active,
                accessIssue = grants.accessIssues[binding.deviceId],
                isBusy = state.isBusy,
                onOpen = { onOpenDocument(binding) },
                onRenew = { onRenewToken(binding) },
                onUnlink = { onUnlinkDevice(binding) },
            )
        }

        item {
            SecurityFootnote(
                title = "Device-bound by design",
                body = "Each document uses its own activation grant. Removing a local binding does not revoke the owner's server-side authorization.",
            )
        }
    }
}

@Composable
private fun RecipientDocumentCard(
    binding: PersistedDeviceBinding,
    activeToken: Boolean,
    accessIssue: String?,
    isBusy: Boolean,
    onOpen: () -> Unit,
    onRenew: () -> Unit,
    onUnlink: () -> Unit,
) {
    var confirmUnlink by rememberSaveable(binding.deviceId) { mutableStateOf(false) }

    FolioVaultGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        fill = Color(0xF5FFFFFF),
        elevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color(0xFFE7F2FF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlue, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(binding.documentTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(binding.pageCount.toString() + " pages  ·  " + binding.recipientLabel, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                StatusDotLabel(
                    text = if (accessIssue != null) "Review" else if (activeToken) "Ready" else "Renew",
                    color = if (accessIssue != null) FolioVaultPalette.Danger else if (activeToken) FolioVaultPalette.Success else FolioVaultPalette.Warning,
                )
            }

            accessIssue?.let { InlineStatusMessage(it, isError = true) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onOpen,
                    enabled = !isBusy && accessIssue == null,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_protected_document_button"),
                    shape = FolioVaultShape.control,
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Open securely")
                }
                OutlinedButton(
                    onClick = onRenew,
                    enabled = !isBusy && (!activeToken || accessIssue != null),
                    modifier = Modifier.height(48.dp),
                    shape = FolioVaultShape.control,
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = if (accessIssue != null) "Check access again" else "Renew access", modifier = Modifier.size(17.dp))
                }
                TextButton(
                    onClick = { confirmUnlink = true },
                    enabled = !isBusy,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Remove", color = FolioVaultPalette.Danger)
                }
            }

            Text(
                "Device key: " + binding.keySecurityLevel.replace('_', ' '),
                style = MaterialTheme.typography.labelSmall,
                color = FolioVaultPalette.InkMuted,
            )
        }
    }

    if (confirmUnlink) {
        AlertDialog(
            onDismissRequest = { confirmUnlink = false },
            title = { Text("Remove this document from this device?") },
            text = { Text("This removes the local binding only. The owner’s server-side authorization remains active until the owner revokes it.") },
            confirmButton = {
                TextButton(onClick = { confirmUnlink = false; onUnlink() }) {
                    Text("Remove locally", color = FolioVaultPalette.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmUnlink = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun StatusDotLabel(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InlineStatusMessage(message: String, isError: Boolean) {
    val tint = if (isError) FolioVaultPalette.Danger else FolioVaultPalette.Success
    val surface = if (isError) FolioVaultPalette.DangerSurface else FolioVaultPalette.SuccessSurface
    Surface(
        color = surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (isError) Icons.Outlined.Security else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Text(message, style = MaterialTheme.typography.bodySmall, color = tint)
        }
    }
}

@Composable
private fun SecurityFootnote(title: String, body: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.CoreBlue, modifier = Modifier.size(19.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = FolioVaultPalette.Ink)
            Text(body, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
        }
    }
}

@Composable
fun VaultCoreIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.52f
        val cy = size.height * 0.51f
        val u = size.minDimension * 0.28f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x7765D9FF), Color(0x2262B6FF), Color.Transparent),
                center = Offset(cx, cy),
                radius = u * 2.15f,
            ),
            radius = u * 2.15f,
            center = Offset(cx, cy),
        )

        drawCircle(
            color = Color(0x557EBBDF),
            radius = u * 1.5f,
            center = Offset(cx, cy),
            style = Stroke(width = u * 0.025f),
        )

        // Lightweight translucent architecture around the luminous cube core.
        val frameTop = Offset(cx, cy - u * 1.52f)
        val frameLeft = Offset(cx - u * 1.28f, cy - u * 0.73f)
        val frameRight = Offset(cx + u * 1.28f, cy - u * 0.73f)
        val frameBottom = Offset(cx, cy + u * 1.48f)
        val frame = Path().apply {
            moveTo(frameTop.x, frameTop.y)
            lineTo(frameRight.x, frameRight.y)
            lineTo(frameBottom.x, frameBottom.y)
            lineTo(frameLeft.x, frameLeft.y)
            close()
        }
        drawPath(frame, Color(0x1BFFFFFF))
        drawPath(frame, Color(0x9CC8ECFF), style = Stroke(width = u * 0.035f))
        drawLine(Color(0x8CC8ECFF), frameTop, Offset(cx, cy - u * 0.18f), strokeWidth = u * 0.025f)
        drawLine(Color(0x8CC8ECFF), frameLeft, Offset(cx - u * 0.25f, cy + u * 0.08f), strokeWidth = u * 0.025f)
        drawLine(Color(0x8CC8ECFF), frameRight, Offset(cx + u * 0.25f, cy + u * 0.08f), strokeWidth = u * 0.025f)

        val plinth = Path().apply {
            moveTo(cx - u * 1.02f, cy + u * 0.78f)
            lineTo(cx, cy + u * 1.08f)
            lineTo(cx + u * 1.02f, cy + u * 0.78f)
            lineTo(cx, cy + u * 0.48f)
            close()
        }
        drawPath(plinth, Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x2286C7F2))))
        drawPath(plinth, Color(0x8CC8ECFF), style = Stroke(width = u * 0.025f))

        val top = Offset(cx, cy - u)
        val left = Offset(cx - u * 0.88f, cy - u * 0.48f)
        val right = Offset(cx + u * 0.88f, cy - u * 0.48f)
        val center = Offset(cx, cy)
        val bottomLeft = Offset(cx - u * 0.88f, cy + u * 0.48f)
        val bottomRight = Offset(cx + u * 0.88f, cy + u * 0.48f)
        val bottom = Offset(cx, cy + u)

        val upperFace = Path().apply {
            moveTo(top.x, top.y)
            lineTo(right.x, right.y)
            lineTo(center.x, center.y)
            lineTo(left.x, left.y)
            close()
        }
        val leftFace = Path().apply {
            moveTo(left.x, left.y)
            lineTo(center.x, center.y)
            lineTo(bottom.x, bottom.y)
            lineTo(bottomLeft.x, bottomLeft.y)
            close()
        }
        val rightFace = Path().apply {
            moveTo(center.x, center.y)
            lineTo(right.x, right.y)
            lineTo(bottomRight.x, bottomRight.y)
            lineTo(bottom.x, bottom.y)
            close()
        }

        drawPath(upperFace, Brush.linearGradient(listOf(Color(0xFFE6FBFF), Color(0xFF6ACDF4)), top, center))
        drawPath(leftFace, Brush.linearGradient(listOf(Color(0xFF73D8F6), Color(0xFF2769D8)), left, bottom))
        drawPath(rightFace, Brush.linearGradient(listOf(Color(0xFF4CA5F2), Color(0xFF163D9E)), right, bottom))

        val edge = Color(0xFFC8F4FF)
        listOf(
            top to left, top to right, left to center, right to center,
            left to bottomLeft, bottomLeft to bottom, center to bottom,
            right to bottomRight, bottomRight to bottom,
        ).forEach { pair ->
            drawLine(edge.copy(alpha = 0.85f), pair.first, pair.second, strokeWidth = u * 0.035f)
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.72f), Color(0x55A9F0FF), Color.Transparent),
                center = Offset(cx - u * 0.1f, cy - u * 0.25f),
                radius = u * 0.6f,
            ),
            radius = u * 0.6f,
            center = Offset(cx - u * 0.1f, cy - u * 0.25f),
        )
    }
}

@Composable
private fun RestrictedRecipientState(
    title: String,
    detail: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    primaryActionDestructive: Boolean = false,
    secondaryActionDestructive: Boolean = false,
) {
    var confirmRemoval by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier.padding(22.dp).testTag("revoked_state_card"),
        contentAlignment = Alignment.Center,
    ) {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            fill = Color(0xF7FFFFFF),
            elevation = 4.dp,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    Icons.Outlined.Security,
                    contentDescription = null,
                    tint = FolioVaultPalette.Warning,
                    modifier = Modifier.size(28.dp),
                )
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = FolioVaultPalette.InkSecondary)
                Button(
                    onClick = {
                        if (primaryActionDestructive) confirmRemoval = true else onAction()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = FolioVaultShape.control,
                ) {
                    Text(actionLabel)
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    TextButton(
                        onClick = {
                            if (secondaryActionDestructive) confirmRemoval = true else onSecondaryAction()
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(secondaryActionLabel, color = FolioVaultPalette.Danger)
                    }
                }
            }
        }
    }

    if (confirmRemoval) {
        AlertDialog(
            onDismissRequest = { confirmRemoval = false },
            title = { Text("Remove the local document record?") },
            text = {
                Text(
                    "This only removes the saved binding from this device. The Owner's server-side authorization remains until the Owner revokes it.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemoval = false
                        if (primaryActionDestructive) onAction() else onSecondaryAction?.invoke()
                    },
                ) {
                    Text("Remove locally", color = FolioVaultPalette.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoval = false }) { Text("Cancel") }
            },
        )
    }
}
