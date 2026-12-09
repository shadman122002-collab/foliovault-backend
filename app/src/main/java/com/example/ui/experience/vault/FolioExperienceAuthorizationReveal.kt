package com.example.ui.experience.vault

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.experience.design.FolioAtmosphereScene
import com.example.ui.experience.design.FolioVaultAtmosphere
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.rememberFolioExperienceAnimationsEnabled

/**
 * Shown only after the repository reports a verified authorization result: either a
 * successful Recipient activation with local encrypted-grant persistence, or a verified
 * Owner login/restored session with the Owner document list loaded.
 */
@Composable
fun FolioExperienceAuthorizationReveal(
    authorizationTitle: String,
    authorizationDetail: String,
    vaultCode: String? = null,
    continueLabel: String,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    renderVaultPortal: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    val animationsEnabled = rememberFolioExperienceAnimationsEnabled()

    LaunchedEffect(authorizationTitle, authorizationDetail, vaultCode, animationsEnabled, renderVaultPortal) {
        if (animationsEnabled && renderVaultPortal) {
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 620.dp
        val scrollState = rememberScrollState()
        val viewportAspect = (maxWidth.value / maxHeight.value).coerceAtLeast(0.4f)

        FolioVaultAtmosphere(
            scene = FolioAtmosphereScene.QUIET,
            modifier = Modifier.fillMaxSize(),
        ) {
            // The 3D vault is the full-screen scene. The verified label is plain overlay
            // typography, not a popup/card, and settles before the mechanical reveal starts.
            if (renderVaultPortal) {
                FolioExperienceVaultPortal(
                    progress = progress.value,
                    modifier = Modifier.fillMaxSize(),
                    cameraDistance = folioVaultCameraDistance(viewportAspect),
                    animateCameraApproach = false,
                    allowOrbit = false,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Closed FolioVault test-render fallback",
                    tint = FolioExperienceColors.BlueCore,
                    modifier = Modifier.align(Alignment.Center).size(56.dp),
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .align(Alignment.Center)
                    .then(if (compactHeight) Modifier.verticalScroll(scrollState) else Modifier)
                    .padding(horizontal = FolioExperienceSpace.Lg, vertical = FolioExperienceSpace.Lg),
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
                    verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Xs),
                ) {
                    Text(
                        "DEVICE AUTHORIZATION",
                        style = MaterialTheme.typography.labelLarge,
                        color = FolioExperienceColors.BlueCoreDeep,
                        letterSpacing = 1.8.sp,
                        textAlign = TextAlign.Center,
                    )
                    Icon(
                        Icons.Outlined.VerifiedUser,
                        contentDescription = "Server authorization confirmed",
                        tint = FolioExperienceColors.Success,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        "VAULT ACCESS LABEL",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioExperienceColors.BlueCoreDeep,
                        letterSpacing = 1.4.sp,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        authorizationTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = FolioExperienceColors.InkPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (!vaultCode.isNullOrBlank()) {
                        Text(
                            "VAULT CODE",
                            style = MaterialTheme.typography.labelMedium,
                            color = FolioExperienceColors.BlueCoreDeep,
                            letterSpacing = 1.5.sp,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            vaultCode,
                            style = MaterialTheme.typography.titleLarge,
                            color = FolioExperienceColors.BlueCoreDeep,
                            letterSpacing = 2.1.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        authorizationDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioExperienceColors.InkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Xs),
                ) {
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
    }
}
