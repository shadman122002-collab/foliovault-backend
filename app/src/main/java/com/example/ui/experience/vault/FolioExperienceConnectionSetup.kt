package com.example.ui.experience.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading

/** First-run connection stage. It configures only the API host; role authorization happens later. */
@Composable
fun FolioExperienceConnectionSetup(
    serverUrl: String,
    isSaving: Boolean,
    errorMessage: String?,
    onServerUrlChange: (String) -> Unit,
    onContinue: () -> Unit,
    renderVaultPortal: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // The first-run server stage keeps the vault visible at a distant, locked
        // perspective. The successful health check transitions to Welcome, where the
        // camera approaches the same vault and orbit becomes available.
        if (renderVaultPortal) {
            FolioExperienceVaultPortal(
                progress = 0f,
                cameraDistance = 9.2f,
                animateCameraApproach = false,
                allowOrbit = false,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = FolioExperienceSpace.Lg,
                    vertical = FolioExperienceSpace.Xl,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
        if (!renderVaultPortal) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Closed FolioVault",
                tint = FolioExperienceColors.BlueCore,
                modifier = Modifier.height(38.dp),
            )
        }
        Spacer(Modifier.height(FolioExperienceSpace.Lg))
        Text(
            text = "FOLIOVAULT",
            style = MaterialTheme.typography.labelLarge,
            color = FolioExperienceColors.BlueCoreDeep,
            letterSpacing = 2.2.sp,
        )
        Spacer(Modifier.height(FolioExperienceSpace.Sm))
        FolioExperienceSectionHeading(
            title = "Connect your vault",
            supportingText = "Enter the private server address assigned to this vault. The connection is saved on this device before you enter the vault.",
        )
        Spacer(Modifier.height(FolioExperienceSpace.Lg))
        FolioG3ContentSurface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp),
            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
        ) {
            Text(
                text = "VAULT CONNECTION",
                style = MaterialTheme.typography.labelMedium,
                color = FolioExperienceColors.BlueCoreDeep,
                letterSpacing = 1.3.sp,
            )
            Spacer(Modifier.height(FolioExperienceSpace.Md))
            OutlinedTextField(
                value = serverUrl,
                onValueChange = onServerUrlChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Vault server URL" }
                    .testTag("experience_server_url_input"),
                label = { Text("Vault server URL") },
                placeholder = { Text("https://your-vault-server.example") },
                singleLine = true,
                enabled = !isSaving,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                shape = RoundedCornerShape(FolioExperienceSpace.Sm),
            )
            Spacer(Modifier.height(FolioExperienceSpace.Sm))
            Text(
                text = "Remote servers must use HTTPS. HTTP is accepted only for local development hosts such as 10.0.2.2.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioExperienceColors.InkSecondary,
            )
            Spacer(Modifier.height(FolioExperienceSpace.Lg))
            Button(
                onClick = onContinue,
                enabled = !isSaving && serverUrl.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = FolioExperienceColors.SurfacePorcelain,
                    )
                } else {
                    Icon(Icons.Outlined.Lock, contentDescription = null)
                }
                Text(if (isSaving) "Saving connection…" else "Continue to vault")
            }
            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(FolioExperienceSpace.Md))
                FolioExperienceMessage(
                    message = errorMessage,
                    kind = FolioExperienceMessageKind.ERROR,
                )
            }
        }
        Spacer(Modifier.height(FolioExperienceSpace.Md))
        Text(
            text = "The server is checked before workspace selection. This step does not sign you in or activate a document; Owner or Recipient authorization is verified only after you choose that role.",
            style = MaterialTheme.typography.bodySmall,
            color = FolioExperienceColors.InkSecondary,
        )
        }
    }
}
