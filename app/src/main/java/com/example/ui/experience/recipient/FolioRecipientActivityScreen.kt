package com.example.ui.experience.recipient

import com.example.ui.experience.shared.formatFolioTimestamp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceErrorPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import com.example.security.PersistedDeviceBinding

/** Recipient activity surface. All security status shown here is derived from local grant state. */
@Composable
fun FolioRecipientActivityScreen(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    bindings: List<PersistedDeviceBinding>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grants = (state.screenState as? RecipientScreenState.BoundVault)?.grants
    val activeCount = grants?.activeTokenDeviceIds?.size ?: 0
    val totalCount = grants?.bindings?.size ?: 0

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
        androidx.compose.material3.TextButton(onClick = onBack) {
            Text("Back to Recipient home")
        }
        FolioExperienceSectionHeading(
            title = "Activity",
            supportingText = "Notifications and current access status for this device.",
            trailing = {
                androidx.compose.material3.TextButton(
                    onClick = { viewModel.refreshNotifications(bindings) },
                    enabled = !state.isNotificationsBusy,
                ) {
                    Text("Refresh")
                }
            },
        )
        if (grants != null) {
            FolioG3ContentSurface(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(FolioExperienceSpace.Lg),
            ) {
                Icon(
                    Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = FolioExperienceColors.BlueCoreDeep,
                    modifier = Modifier.size(30.dp),
                )
                Text("Current access", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Your device has $totalCount protected PDF grants. Access tokens are held only for this app session; $activeCount grants currently have an available token. The vault server checks expiry and revocation whenever a document is opened or access is renewed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
        }
        FolioExperienceSectionHeading(
            title = "Access status",
            supportingText = "Current grant issues reported by this device's local access state.",
        )
        when (val screen = state.screenState) {
            RecipientScreenState.Bootstrapping -> FolioExperienceLoadingPanel(
                title = "Checking protected grants",
                detail = "Reading the encrypted grant records stored for this device.",
            )
            is RecipientScreenState.BootstrapFailed -> FolioExperienceErrorPanel(
                title = "Access status unavailable",
                detail = screen.reason,
                retryLabel = "Retry local access",
                onRetry = viewModel::initialize,
            )
            RecipientScreenState.NeedsActivation -> FolioExperienceEmptyPanel(
                title = "No documents connected",
                detail = "A protected document appears after the Owner's one-time activation code is accepted.",
            )
            is RecipientScreenState.BoundVault -> {
                val accessIssues = screen.grants.accessIssues
                if (accessIssues.isEmpty()) {
                    FolioExperienceEmptyPanel(
                        title = "No current access issues",
                        detail = "No saved grant is currently marked as disabled, revoked or unable to access its document.",
                    )
                } else {
                    accessIssues.forEach { (deviceId, message) ->
                        val binding = screen.grants.bindings.firstOrNull { it.deviceId == deviceId }
                        FolioG3ContentSurface(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(FolioExperienceSpace.Md),
                        ) {
                            Text(
                                binding?.documentTitle ?: "Document access issue",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FolioExperienceColors.Danger,
                            )
                        }
                    }
                }
            }
            is RecipientScreenState.Revoked -> FolioExperienceEmptyPanel(
                title = "Document access revoked",
                detail = screen.reason,
            )
            is RecipientScreenState.Disabled -> FolioExperienceEmptyPanel(
                title = "Document access disabled",
                detail = screen.reason,
            )
        }
        FolioExperienceSectionHeading(
            title = "Notifications",
            supportingText = "Owner renewal decisions and protected document/device access updates for this grant.",
            trailing = {
                IconButton(
                    onClick = { viewModel.refreshNotifications(bindings) },
                    enabled = bindings.isNotEmpty() && !state.isNotificationsBusy,
                    modifier = Modifier.size(FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    if (state.isNotificationsBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Refresh notifications",
                            tint = FolioExperienceColors.BlueCoreDeep,
                        )
                    }
                }
            },
        )
        when {
            bindings.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No active grants",
                detail = "Notifications will appear after a protected PDF is connected to this device.",
            )
            state.isNotificationsBusy && state.notifications.isEmpty() -> FolioExperienceLoadingPanel(
                title = "Loading notifications",
                detail = "Verifying this device and fetching its protected activity feed.",
            )
            state.notifications.isEmpty() && !state.notificationsError.isNullOrBlank() -> FolioExperienceErrorPanel(
                title = "Notifications could not be loaded",
                detail = state.notificationsError,
                retryLabel = "Retry notifications",
                onRetry = { viewModel.refreshNotifications(bindings) },
            )
            state.notifications.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No vault notifications yet",
                detail = "Renewal decisions and access updates will appear here when the vault server reports them.",
            )
            else -> state.notifications.forEach { notification ->
                FolioG3ContentSurface(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(FolioExperienceSpace.Md),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Text(
                            notification.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (notification.isRead) "Read" else "New",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (notification.isRead) FolioExperienceColors.InkSecondary else FolioExperienceColors.BlueCoreDeep,
                        )
                    }
                    Text(notification.body, style = MaterialTheme.typography.bodyMedium)
                    Text(formatFolioTimestamp(notification.createdAt), style = MaterialTheme.typography.labelSmall, color = FolioExperienceColors.InkSecondary)
                    if (!notification.isRead) {
                        androidx.compose.material3.TextButton(
                            onClick = { viewModel.markNotificationRead(bindings, notification) },
                            enabled = !state.isNotificationsBusy,
                        ) { Text("Mark as read") }
                    }
                }
            }
        }
        if (!state.notificationsError.isNullOrBlank() && state.notifications.isNotEmpty()) {
            FolioExperienceMessage(state.notificationsError, FolioExperienceMessageKind.WARNING)
            OutlinedButton(
                onClick = { viewModel.refreshNotifications(bindings) },
                enabled = !state.isNotificationsBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Retry missing notifications")
            }
        }
        if (state.isBusy && state.statusBanner.isNullOrBlank()) {
            FolioExperienceMessage(
                "Recipient access is being refreshed.",
                kind = FolioExperienceMessageKind.INFO,
            )
        }
        if (!state.statusBanner.isNullOrBlank()) {
            FolioExperienceMessage(
                state.statusBanner,
                kind = FolioExperienceMessageKind.SUCCESS,
            )
        }
        if (!state.errorBanner.isNullOrBlank()) {
            FolioExperienceMessage(state.errorBanner, FolioExperienceMessageKind.ERROR)
        }
        Spacer(Modifier.height(FolioExperienceSpace.Xs))
    }
}
