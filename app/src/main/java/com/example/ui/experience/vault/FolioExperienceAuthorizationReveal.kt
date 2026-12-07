package com.example.ui.experience.vault

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.rememberFolioExperienceAnimationsEnabled

/**
 * Shown only after RecipientViewModel reports activationRevealPending from a successful
 * server activation and successful local encrypted-grant persistence.
 */
@Composable
fun FolioExperienceAuthorizationReveal(
    authorizationTitle: String,
    authorizationDetail: String,
    vaultCode: String? = null,
    continueLabel: String,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    val animationsEnabled = rememberFolioExperienceAnimationsEnabled()

    LaunchedEffect(authorizationTitle, authorizationDetail, vaultCode, animationsEnabled) {
        if (animationsEnabled) {
            // Let the verified recipient/document label settle before the mechanism starts moving.
            delay(720L)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_650),
            )
        } else {
            progress.snapTo(1f)
        }
    }

    Box(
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
            Text(
                "DEVICE AUTHORIZATION",
                style = MaterialTheme.typography.labelLarge,
                color = FolioExperienceColors.BlueCoreDeep,
                letterSpacing = 1.8.sp,
            )
            Spacer(Modifier.height(FolioExperienceSpace.Md))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FolioExperienceSpace.Sm),
                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.VerifiedUser,
                    contentDescription = "Server authorization confirmed",
                    tint = FolioExperienceColors.Success,
                    modifier = Modifier.size(30.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Xs),
                ) {
                    Text(
                        "VAULT ACCESS LABEL",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioExperienceColors.BlueCoreDeep,
                        letterSpacing = 1.4.sp,
                    )
                    Text(
                        authorizationTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = FolioExperienceColors.InkPrimary,
                    )
                    if (!vaultCode.isNullOrBlank()) {
                        Text(
                            "VAULT CODE",
                            style = MaterialTheme.typography.labelMedium,
                            color = FolioExperienceColors.BlueCoreDeep,
                            letterSpacing = 1.5.sp,
                        )
                        Text(
                            vaultCode,
                            style = MaterialTheme.typography.titleLarge,
                            color = FolioExperienceColors.BlueCoreDeep,
                            letterSpacing = 2.1.sp,
                        )
                    }
                    Text(
                        authorizationDetail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioExperienceColors.InkSecondary,
                        textAlign = TextAlign.Start,
                    )
                }
            }
            Spacer(Modifier.height(FolioExperienceSpace.Md))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 420.dp),
                contentAlignment = Alignment.Center,
            ) {
                val viewportAspect = (maxWidth.value / maxHeight.value).coerceAtLeast(0.4f)
                FolioExperienceVaultPortal(
                    progress = progress.value,
                    modifier = Modifier.fillMaxSize(),
                    cameraDistance = folioVaultCameraDistance(viewportAspect),
                    animateCameraApproach = false,
                )
            }
            Spacer(Modifier.height(FolioExperienceSpace.Md))
            Button(
                onClick = onContinue,
                enabled = progress.value >= 0.995f,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text(if (progress.value < 0.995f) "Opening vault…" else continueLabel)
            }
            androidx.compose.material3.TextButton(onClick = onBack) {
                Text("Return to workspace selection")
            }
        }
    }
}
