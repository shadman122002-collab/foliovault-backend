package com.example.ui.experience.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioVaultAtmosphere
import com.example.ui.experience.design.FolioAtmosphereScene
import com.example.ui.experience.design.FOLIO_NATURAL_PHOTO_CREDITS

/** New role-entry composition. It grants no access and exposes no document metadata. */
@Composable
fun FolioExperienceWelcome(
    onOwnerSelected: () -> Unit,
    onRecipientSelected: () -> Unit,
    renderVaultPortal: Boolean = true,
    modifier: Modifier = Modifier,
) {
    // Keep role actions within the initial phone viewport; larger displays retain the full portal.
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val portalHeight = when {
        screenHeightDp < 700 -> 96.dp
        screenHeightDp < 820 -> 128.dp
        screenHeightDp < 900 -> 200.dp
        else -> 260.dp
    }

    FolioVaultAtmosphere(
        scene = FolioAtmosphereScene.WELCOME,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FolioExperienceSpace.Lg, vertical = FolioExperienceSpace.Xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(FolioExperienceSpace.Xl))
            if (FOLIO_NATURAL_PHOTO_CREDITS.isNotBlank()) {
                Text(
                    FOLIO_NATURAL_PHOTO_CREDITS,
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(portalHeight),
            ) {
                if (renderVaultPortal) {
                    val viewportAspect = (maxWidth.value / maxHeight.value).coerceAtLeast(0.4f)
                    FolioExperienceVaultPortal(
                        progress = 0f,
                        cameraDistance = folioVaultCameraDistance(viewportAspect),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Spacer(Modifier.fillMaxSize())
                }
            }
            Spacer(Modifier.height(FolioExperienceSpace.Xl))
            Text(
                "FOLIOVAULT",
                style = MaterialTheme.typography.labelLarge,
                color = FolioExperienceColors.BlueCoreDeep,
                letterSpacing = 2.2.sp,
            )
            Spacer(Modifier.height(FolioExperienceSpace.Sm))
            Text(
                "A quieter space\nfor protected documents.",
                style = MaterialTheme.typography.displaySmall,
                color = FolioExperienceColors.InkPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(FolioExperienceSpace.Sm))
            Text(
                "Secure access follows the vault owner and the device receiving each document.",
                style = MaterialTheme.typography.bodyLarge,
                color = FolioExperienceColors.InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(0.88f),
            )
            Spacer(Modifier.height(FolioExperienceSpace.Xl))
            FolioG1SignatureSurface(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(FolioExperienceSpace.Lg),
            ) {
                Text("Choose your workspace", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Select the role for this device. Access is checked by the existing server authorization flow.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioExperienceColors.InkSecondary,
                )
                Spacer(Modifier.height(FolioExperienceSpace.Sm))
                Button(
                    onClick = onOwnerSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Outlined.Security, contentDescription = null)
                    Spacer(Modifier.size(FolioExperienceSpace.Xs))
                    Text("Owner space")
                }
                OutlinedButton(
                    onClick = onRecipientSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                    Spacer(Modifier.size(FolioExperienceSpace.Xs))
                    Text("Recipient access")
                }
            }
            Spacer(Modifier.height(FolioExperienceSpace.Xl))
            Text(
                "Private by design · Server-authorized access",
                style = MaterialTheme.typography.labelMedium,
                color = FolioExperienceColors.InkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(FolioExperienceSpace.Xl))
        }
    }
}
