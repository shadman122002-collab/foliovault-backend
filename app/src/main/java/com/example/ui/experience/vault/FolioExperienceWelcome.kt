package com.example.ui.experience.vault

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioVaultAtmosphere
import com.example.ui.experience.design.FolioAtmosphereScene
import com.example.ui.experience.design.FolioExperienceNaturalPhoto
import com.example.ui.experience.design.FOLIO_NATURAL_HERO_PHOTO_ATTRIBUTION

/** New role-entry composition. It grants no access and exposes no document metadata. */
@Composable
fun FolioExperienceWelcome(
    onOwnerSelected: () -> Unit,
    onRecipientSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FolioVaultAtmosphere(
        scene = FolioAtmosphereScene.WELCOME,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FolioExperienceSpace.Lg, vertical = FolioExperienceSpace.Xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(FolioExperienceSpace.Xl))
            FolioExperienceNaturalPhoto(
                modifier = Modifier.fillMaxWidth().height(190.dp),
                alpha = 0.26f,
            )
            if (FOLIO_NATURAL_HERO_PHOTO_ATTRIBUTION.isNotBlank()) {
                Text(
                    FOLIO_NATURAL_HERO_PHOTO_ATTRIBUTION,
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
            FolioExperienceVaultPortal(
                progress = 0f,
                cameraDistance = 7.2f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
            )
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

/**
 * Original, lightweight system-core mark for the role-entry sheet.
 * The full three-dimensional vault/authorization portal is a separate feature stage.
 */
@Composable
private fun FolioExperienceCoreMark(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .background(Color.Transparent, CircleShape),
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val unit = size.minDimension
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f),
                    FolioExperienceColors.OpalCyan.copy(alpha = 0.74f),
                    FolioExperienceColors.OpalLilac.copy(alpha = 0.32f),
                ),
                center = center,
                radius = unit * 0.49f,
            ),
            radius = unit * 0.48f,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = unit * 0.44f,
            center = center,
            style = Stroke(width = unit * 0.012f),
        )
        val cube = Path().apply {
            moveTo(center.x, center.y - unit * 0.25f)
            lineTo(center.x + unit * 0.22f, center.y - unit * 0.12f)
            lineTo(center.x + unit * 0.22f, center.y + unit * 0.14f)
            lineTo(center.x, center.y + unit * 0.27f)
            lineTo(center.x - unit * 0.22f, center.y + unit * 0.14f)
            lineTo(center.x - unit * 0.22f, center.y - unit * 0.12f)
            close()
        }
        drawPath(
            path = cube,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFB7E5F0),
                    Color(0xFF397AC0),
                    Color(0xFF244D8E),
                ),
                start = Offset(center.x - unit * 0.22f, center.y - unit * 0.20f),
                end = Offset(center.x + unit * 0.22f, center.y + unit * 0.25f),
            ),
        )
        drawPath(
            path = cube,
            color = Color.White.copy(alpha = 0.94f),
            style = Stroke(width = unit * 0.009f),
        )
        drawLine(
            color = Color(0xFFC9F3FC),
            start = Offset(center.x - unit * 0.22f, center.y - unit * 0.12f),
            end = Offset(center.x + unit * 0.22f, center.y - unit * 0.12f),
            strokeWidth = unit * 0.012f,
        )
        drawLine(
            color = Color(0xFFB3E7F7),
            start = Offset(center.x, center.y - unit * 0.25f),
            end = Offset(center.x, center.y + unit * 0.27f),
            strokeWidth = unit * 0.009f,
        )
        drawCircle(
            color = Color(0xFFBDF4FF),
            radius = unit * 0.025f,
            center = center,
        )
    }
}
