package com.example.ui.experience.vault

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.rememberFolioExperienceAnimationsEnabled
import com.example.ui.experience.design.FolioG1SignatureSurface

/**
 * Shown only after RecipientViewModel reports activationRevealPending from a successful
 * server activation and successful local encrypted-grant persistence.
 */
@Composable
fun FolioExperienceAuthorizationReveal(
    onContinue: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    val animationsEnabled = rememberFolioExperienceAnimationsEnabled()

    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_650),
            )
        } else {
            progress.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        FolioExperienceColors.CanvasPearl,
                        FolioExperienceColors.CanvasCool,
                        FolioExperienceColors.SurfaceIce,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = FolioExperienceSpace.Lg, vertical = FolioExperienceSpace.Xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "DEVICE AUTHORIZATION",
                style = MaterialTheme.typography.labelLarge,
                color = FolioExperienceColors.BlueCoreDeep,
                letterSpacing = 1.8.sp,
            )
            Spacer(Modifier.height(FolioExperienceSpace.Md))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 420.dp),
                contentAlignment = Alignment.Center,
            ) {
                FolioExperienceVaultPortal(
                    progress = progress.value,
                    modifier = Modifier.fillMaxSize(),
                    cameraDistance = 7.2f,
                )
            }
            Spacer(Modifier.height(FolioExperienceSpace.Xl))
            FolioG1SignatureSurface(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(FolioExperienceSpace.Lg),
            ) {
                Icon(
                    Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = FolioExperienceColors.Success,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    "This device is authorized",
                    style = MaterialTheme.typography.headlineSmall,
                    color = FolioExperienceColors.InkPrimary,
                )
                Text(
                    "The vault server accepted the one-time activation and the encrypted grant was saved on this device. Protected pages are still fetched from the server when you open a document.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioExperienceColors.InkSecondary,
                    textAlign = TextAlign.Start,
                )
                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Text(if (progress.value < 0.995f) "Continue" else "Open Recipient library")
                }
                androidx.compose.material3.TextButton(onClick = onBack) {
                    Text("Return to workspace selection")
                }
            }
        }
    }
}
