package com.example.ui.experience.recipient

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState

/** Recipient activity surface. All security status shown here is derived from local grant state. */
@Composable
fun FolioRecipientActivityScreen(
    state: RecipientUiState,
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
                    "$totalCount protected PDF grants are stored on this device. RAM access tokens are currently present for $activeCount distinct device ID(s) in this app session. The vault server remains authoritative for expiry and revocation when access is renewed or a document is opened.",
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
            is RecipientScreenState.BootstrapFailed -> FolioExperienceEmptyPanel(
                title = "Access status unavailable",
                detail = screen.reason + " Return to Recipient home to retry local access.",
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
            supportingText = "Important access, document and Owner messages will appear here.",
            trailing = {
                Icon(
                    Icons.Outlined.NotificationsNone,
                    contentDescription = null,
                    tint = FolioExperienceColors.BlueCoreDeep,
                )
            },
        )
        FolioExperienceEmptyPanel(
            title = "Notification inbox is not connected",
            detail = "The current backend does not expose an in-app notification feed or push-registration endpoint. No sample alerts are displayed.",
        )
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
