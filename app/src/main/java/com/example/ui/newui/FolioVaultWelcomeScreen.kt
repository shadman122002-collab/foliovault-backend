package com.example.ui.newui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.designsystem.FolioVaultAtmosphere
import com.example.ui.designsystem.FolioVaultGlassSurface
import com.example.ui.designsystem.FolioVaultPalette
import com.example.ui.designsystem.FolioVaultShape

@Composable
fun FolioVaultWelcomeScreen(
    onGetStarted: () -> Unit,
    onOwnerAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val motionEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }
    var sceneEntered by remember { mutableStateOf(!motionEnabled) }
    LaunchedEffect(motionEnabled) {
        if (motionEnabled) sceneEntered = true
    }
    val sceneScale = animateFloatAsState(
        targetValue = if (sceneEntered) 1f else 0.76f,
        animationSpec = tween(durationMillis = 1050),
        label = "vault-camera-approach-scale",
    )
    val sceneRotation = animateFloatAsState(
        targetValue = if (sceneEntered) 0f else -18f,
        animationSpec = tween(durationMillis = 1050),
        label = "vault-camera-approach-rotation",
    )
    val density = LocalDensity.current

    FolioVaultAtmosphere(modifier = modifier) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(290.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0x6665D8F8),
                                Color(0x22A9DDF8),
                                Color.Transparent,
                            ),
                        ),
                    )
                    .align(Alignment.TopEnd),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(FolioVaultShape.control)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        FolioVaultPalette.CoreBlueDeep,
                                        FolioVaultPalette.CoreBlue,
                                        FolioVaultPalette.CoreCyan,
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
                    }
                    Text(
                        "FolioVault",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = FolioVaultPalette.Ink,
                    )
                }

                FolioVaultGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp),
                    shape = FolioVaultShape.vault,
                    fill = Color(0xEAF8FCFF),
                    elevation = 12.dp,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        VaultCoreIllustration(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(286.dp)
                                .graphicsLayer {
                                    scaleX = sceneScale.value
                                    scaleY = sceneScale.value
                                    rotationY = sceneRotation.value
                                    cameraDistance = 16f * density.density
                                },
                        )
                        Surface(
                            color = Color(0xEFFFFFFF),
                            shape = FolioVaultShape.capsule,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 18.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.Success, modifier = Modifier.size(15.dp))
                                Text(
                                    "A PRIVATE, DEVICE-BOUND VAULT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FolioVaultPalette.InkSecondary,
                                )
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Text(
                        "Your documents.\nYour control.",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = FolioVaultPalette.Ink,
                    )
                    Text(
                        "A calm, secure place for documents shared with this device. Access is granted by the Owner and protected page by page.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onGetStarted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("welcome_get_started_button"),
                        shape = FolioVaultShape.control,
                    ) {
                        Text("Get started")
                    }
                    OutlinedButton(
                        onClick = onOwnerAccess,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("welcome_owner_access_button"),
                        shape = FolioVaultShape.control,
                    ) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Owner access")
                    }
                }

                Text(
                    "No public document links. No PDF file stored on this device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.InkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
