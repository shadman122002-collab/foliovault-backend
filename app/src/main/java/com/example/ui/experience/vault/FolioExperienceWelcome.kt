package com.example.ui.experience.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioVaultAtmosphere
import com.example.ui.experience.design.FolioAtmosphereScene
import com.example.ui.experience.design.FOLIO_NATURAL_PHOTO_CREDITS

/** Full-screen vault approach. Role selection is separate from server/device authorization. */
@Composable
fun FolioExperienceWelcome(
    onOwnerSelected: () -> Unit,
    onRecipientSelected: () -> Unit,
    onChangeServer: () -> Unit,
    renderVaultPortal: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 620.dp
        val scrollState = rememberScrollState()
        val portalHeight = when {
            maxHeight < 520.dp -> (maxHeight * 0.30f).coerceIn(148.dp, 188.dp)
            maxHeight < 700.dp -> (maxHeight * 0.38f).coerceIn(208.dp, 260.dp)
            else -> (maxHeight * 0.49f).coerceIn(320.dp, 560.dp)
        }

        FolioVaultAtmosphere(
            scene = FolioAtmosphereScene.WELCOME,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize()
                    .then(if (compactHeight) Modifier.verticalScroll(scrollState) else Modifier)
                    .align(Alignment.Center)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        horizontal = FolioExperienceSpace.Lg,
                        vertical = FolioExperienceSpace.Md,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (compactHeight) {
                    Arrangement.spacedBy(FolioExperienceSpace.Md)
                } else {
                    Arrangement.SpaceBetween
                },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "FOLIOVAULT",
                        style = MaterialTheme.typography.labelLarge,
                        color = FolioExperienceColors.BlueCoreDeep,
                        letterSpacing = 2.2.sp,
                    )
                    Spacer(Modifier.height(FolioExperienceSpace.Xs))
                    Text(
                        "A private space for protected documents.",
                        style = MaterialTheme.typography.titleLarge,
                        color = FolioExperienceColors.InkPrimary,
                        textAlign = TextAlign.Center,
                    )
                    if (renderVaultPortal && FOLIO_NATURAL_PHOTO_CREDITS.isNotBlank()) {
                        Spacer(Modifier.height(FolioExperienceSpace.Xxs))
                        Text(
                            FOLIO_NATURAL_PHOTO_CREDITS,
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioExperienceColors.InkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = portalHeight, max = portalHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    if (renderVaultPortal) {
                        val viewportAspect = (maxWidth.value / maxHeight.value).coerceAtLeast(0.4f)
                        FolioExperienceVaultPortal(
                            progress = 0f,
                            cameraDistance = folioVaultCameraDistance(viewportAspect),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                FolioG1SignatureSurface(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(
                        horizontal = FolioExperienceSpace.Lg,
                        vertical = FolioExperienceSpace.Md,
                    ),
                ) {
                    Text(
                        "CHOOSE YOUR WORKSPACE",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioExperienceColors.BlueCoreDeep,
                        letterSpacing = 1.25.sp,
                    )
                    Spacer(Modifier.height(FolioExperienceSpace.Sm))
                    Text(
                        "Choose the role assigned to this device. The vault server verifies access before it opens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioExperienceColors.InkSecondary,
                    )
                    Spacer(Modifier.height(FolioExperienceSpace.Md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                    ) {
                        Button(
                            onClick = onOwnerSelected,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                        ) {
                            Icon(Icons.Outlined.Security, contentDescription = null)
                            Spacer(Modifier.size(FolioExperienceSpace.Xs))
                            Text("Owner")
                        }
                        OutlinedButton(
                            onClick = onRecipientSelected,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                            Spacer(Modifier.size(FolioExperienceSpace.Xs))
                            Text("Recipient")
                        }
                    }
                    TextButton(
                        onClick = onChangeServer,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Text("Change vault server")
                    }
                }
            }
        }
    }
}
