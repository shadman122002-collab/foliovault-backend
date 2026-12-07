package com.example.ui.experience.owner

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
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading

private enum class FolioOwnerActivityTab {
    APPROVALS,
    NOTIFICATIONS,
}

/**
 * Owner activity information architecture for the upcoming renewal-approval and
 * notification services. It intentionally renders no sample requests or fake actions:
 * the corresponding backend endpoints are not present in the current API contract.
 */
@Composable
fun FolioOwnerActivityScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(FolioOwnerActivityTab.APPROVALS.name) }
    val tab = runCatching { FolioOwnerActivityTab.valueOf(selectedTab) }
        .getOrDefault(FolioOwnerActivityTab.APPROVALS)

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
            Text("Back to Owner overview")
        }
        FolioExperienceSectionHeading(
            title = "Activity",
            supportingText = "Renewal decisions and important events for this vault.",
        )

        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Md),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = tab == FolioOwnerActivityTab.APPROVALS,
                    onClick = { selectedTab = FolioOwnerActivityTab.APPROVALS.name },
                    label = { Text("Renewal approvals") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                )
                FilterChip(
                    selected = tab == FolioOwnerActivityTab.NOTIFICATIONS,
                    onClick = { selectedTab = FolioOwnerActivityTab.NOTIFICATIONS.name },
                    label = { Text("Notifications") },
                    leadingIcon = {
                        Icon(Icons.Outlined.NotificationsNone, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                )
            }
        }

        when (tab) {
            FolioOwnerActivityTab.APPROVALS -> {
                FolioExperienceSectionHeading(
                    title = "24-hour renewal approvals",
                    supportingText = "Review a recipient's renewal request before a renewed access period is granted.",
                )
                FolioG3ContentSurface(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(FolioExperienceSpace.Lg),
                ) {
                    Icon(
                        Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = FolioExperienceColors.BlueCoreDeep,
                        modifier = Modifier.size(30.dp),
                    )
                    Text("Owner-controlled access renewal", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "A future request will identify the recipient grant, current access state, request time and 24-hour decision window. Approval or denial must be verified by the vault server.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioExperienceColors.InkSecondary,
                    )
                }
                FolioExperienceEmptyPanel(
                    title = "Approval inbox is not connected",
                    detail = "The current backend does not expose the 24-hour renewal-approval workflow yet. No requests are being hidden, and this screen cannot approve or deny access until that API is implemented.",
                )
                FolioExperienceMessage(
                    "The existing device-token renewal endpoint is separate from Owner approval. This screen does not simulate an approval.",
                    kind = FolioExperienceMessageKind.WARNING,
                )
            }
            FolioOwnerActivityTab.NOTIFICATIONS -> {
                FolioExperienceSectionHeading(
                    title = "Vault notifications",
                    supportingText = "Security, document and recipient activity will be collected here.",
                )
                FolioExperienceEmptyPanel(
                    title = "Notification inbox is not connected",
                    detail = "The current backend has no in-app notification feed or push-registration endpoint. This view is reserved for server-backed notifications; no sample events are displayed.",
                )
            }
        }
        Spacer(Modifier.height(FolioExperienceSpace.Xs))
    }
}
