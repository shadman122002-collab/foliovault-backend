package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.viewmodel.RecipientUiState
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private val VaultNight = Color(0xFF07111D)
private val VaultSteel = Color(0xFF26384D)
private val VaultEdge = Color(0xFF9EB4CD)
private val VaultDisplay = Color(0xFF071B20)
private val VaultMint = Color(0xFF9DF2C6)

@Composable
fun ActivationScreen(
    uiState: RecipientUiState,
    onServerUrlChange: (String) -> Unit,
    onActivationCodeChange: (String) -> Unit,
    onActivateClick: () -> Unit,
    onBackToVault: (() -> Unit)? = null,
    onVaultRevealDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var vaultStage by rememberSaveable { mutableStateOf(false) }
    var serverUrlError by rememberSaveable { mutableStateOf<String?>(null) }
    val code = uiState.activationCodeInput
    val revealBinding = uiState.vaultRevealBinding

    if (revealBinding != null) {
        VaultUnlockedReveal(binding = revealBinding, onContinue = onVaultRevealDismiss, modifier = modifier)
        return
    }

    if (!vaultStage) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant))),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                FolioVaultBrandMark()
                Text("Connect your vault", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Enter the Owner's secure server address first. The vault keypad will appear on the next screen.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.extraLarge,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("SERVER ADDRESS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = uiState.serverUrl,
                            onValueChange = {
                                serverUrlError = null
                                onServerUrlChange(it)
                            },
                            label = { Text(stringResource(R.string.server_url_label)) },
                            placeholder = { Text(stringResource(R.string.server_url_hint)) },
                            leadingIcon = { Icon(Icons.Outlined.Dns, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth().testTag("activation_server_url_input"),
                        )
                        serverUrlError?.let { BannerNotice(message = it, isError = true) }
                        Button(
                            onClick = {
                                val url = uiState.serverUrl.trim()
                                if (url.startsWith("https://", ignoreCase = true) ||
                                    url.startsWith("http://10.0.2.2", ignoreCase = true) ||
                                    url.startsWith("http://127.0.0.1", ignoreCase = true) ||
                                    url.startsWith("http://localhost", ignoreCase = true)
                                ) {
                                    serverUrlError = null
                                    vaultStage = true
                                } else {
                                    serverUrlError = "Enter a secure HTTPS server URL before opening the vault."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("continue_to_vault"),
                        ) {
                            Text("Continue to vault")
                        }
                        if (onBackToVault != null) {
                            OutlinedButton(
                                onClick = onBackToVault,
                                enabled = !uiState.isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("back_to_documents_button"),
                            ) { Text("Back to documents") }
                        }
                    }
                }
                Text(
                    "Your document access is still verified by the server and bound to this device's Keystore key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF020711), Color(0xFF0B1727), Color(0xFF030811))))
            .testTag("full_screen_vault_experience"),
    ) {
        // Keep the integrated keypad usable on compact portrait phones and short landscape windows.
        val compactVault = maxWidth < 390.dp || maxHeight < 560.dp
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationY = -2f; cameraDistance = 36f * density }.testTag("full_screen_vault_door")) {
            val w = size.width
            val h = size.height
            // Deep outer frame and inset steel leaf create a visible layered bevel.
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF050B13), Color(0xFF879BB1), Color(0xFF18283B), Color(0xFF030811)),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.16f, h),
                ),
                size = size,
                cornerRadius = CornerRadius(30.dp.toPx()),
            )
            drawRoundRect(
                color = Color(0xFFB8C8DC).copy(alpha = 0.52f),
                size = size,
                cornerRadius = CornerRadius(30.dp.toPx()),
                style = Stroke(2.dp.toPx()),
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF17283D), Color(0xFF5A6E87), Color(0xFF18283B), Color(0xFF0B1523)),
                    start = Offset(w * 0.04f, h * 0.04f),
                    end = Offset(w * 0.96f, h * 0.96f),
                ),
                topLeft = Offset(w * 0.04f, h * 0.04f),
                size = androidx.compose.ui.geometry.Size(w * 0.92f, h * 0.92f),
                cornerRadius = CornerRadius(22.dp.toPx()),
            )
            drawRoundRect(
                color = Color(0xFFB8C8DC).copy(alpha = 0.42f),
                topLeft = Offset(w * 0.04f, h * 0.04f),
                size = androidx.compose.ui.geometry.Size(w * 0.92f, h * 0.92f),
                cornerRadius = CornerRadius(22.dp.toPx()),
                style = Stroke(2.dp.toPx()),
            )
            // Recessed steel panels and vertical reinforcement ribs.
            for (i in 0..5) {
                val x = w * (0.08f + i * 0.15f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF0A1421), Color(0xFF526780), Color(0xFF17283B))),
                    topLeft = Offset(x, h * 0.08f),
                    size = androidx.compose.ui.geometry.Size(w * 0.11f, h * 0.84f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
            }
            val cx = w * 0.43f
            val cy = h * 0.48f
            val radius = minOf(w * 0.40f, h * 0.36f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF91A6BF), Color(0xFF394E67), Color(0xFF111D2C), Color(0xFF060D17)),
                    center = Offset(cx - radius * 0.28f, cy - radius * 0.35f),
                    radius = radius * 1.7f,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
            drawCircle(Color(0xFFC0CFDF), radius * 0.96f, Offset(cx, cy), style = Stroke(7.dp.toPx()))
            drawCircle(Color(0xFF15263A), radius * 0.89f, Offset(cx, cy))
            drawCircle(Color(0xFF7E96B2), radius * 0.82f, Offset(cx, cy), style = Stroke(3.dp.toPx()))
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF435B77), Color(0xFF1C3048), Color(0xFF08121F)), Offset(cx, cy), radius * 0.78f),
                radius = radius * 0.77f,
                center = Offset(cx, cy),
            )
            for (i in 0 until 12) {
                val angle = Math.toRadians(i * 30.0).toFloat()
                val inner = radius * 0.61f
                val outer = radius * 0.78f
                drawLine(
                    color = Color(0xFFD4DFEC),
                    start = Offset(cx + cos(angle) * inner, cy + sin(angle) * inner),
                    end = Offset(cx + cos(angle) * outer, cy + sin(angle) * outer),
                    strokeWidth = 6.dp.toPx(),
                )
                drawCircle(Color(0xFFE0E9F4), 5.dp.toPx(), Offset(cx + cos(angle) * radius * 0.86f, cy + sin(angle) * radius * 0.86f))
            }
            drawCircle(Color(0xFF050B14), radius * 0.39f, Offset(cx, cy))
            drawCircle(Color(0xFF9EB4CD), radius * 0.37f, Offset(cx, cy), style = Stroke(4.dp.toPx()))
            drawCircle(Color(0xFF213B56), radius * 0.29f, Offset(cx, cy))
            drawLine(Color(0xFFB9C9DB), Offset(cx, cy - radius * 0.25f), Offset(cx, cy + radius * 0.25f), 4.dp.toPx())
            drawLine(Color(0xFFB9C9DB), Offset(cx - radius * 0.25f, cy), Offset(cx + radius * 0.25f, cy), 4.dp.toPx())
            drawCircle(Color(0xFFE8F0F8), radius * 0.075f, Offset(cx, cy))
            // Heavy barrel hinges along the left edge reinforce the door's depth.
            for (i in 0 until 3) {
                val hingeY = h * (0.19f + i * 0.30f)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFD3DFEC), Color(0xFF344B64), Color(0xFF9FB2C7))),
                    topLeft = Offset(w * 0.018f, hingeY),
                    size = androidx.compose.ui.geometry.Size(w * 0.045f, h * 0.12f),
                    cornerRadius = CornerRadius(7.dp.toPx()),
                )
                drawRoundRect(
                    color = Color(0xFFDFE8F2).copy(alpha = 0.65f),
                    topLeft = Offset(w * 0.018f, hingeY),
                    size = androidx.compose.ui.geometry.Size(w * 0.045f, h * 0.12f),
                    cornerRadius = CornerRadius(7.dp.toPx()),
                    style = Stroke(1.dp.toPx()),
                )
            }
            // Door bolts around the frame.
            for (i in 0 until 8) {
                val y = h * (0.12f + i * 0.108f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF8FA5BE), Color(0xFF24374D), Color(0xFF9BAFC6))),
                    topLeft = Offset(w * 0.035f, y),
                    size = androidx.compose.ui.geometry.Size(w * 0.035f, h * 0.055f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF9BAFC6), Color(0xFF24374D), Color(0xFF8FA5BE))),
                    topLeft = Offset(w * 0.93f, y),
                    size = androidx.compose.ui.geometry.Size(w * 0.035f, h * 0.055f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("FOLIOVAULT", color = Color(0xFFF3F7FC), fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 2.2.sp)
                Spacer(Modifier.weight(1f))
                if (onBackToVault != null) {
                    OutlinedButton(
                        onClick = onBackToVault,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.testTag("back_to_documents_button"),
                    ) { Text("Back", color = Color(0xFFEAF1FA)) }
                } else {
                    Text("SEALED", color = Color(0xFFB9CDE3), fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
            }
            Text("PRIVATE ACCESS • DEVICE-BOUND", color = Color(0xFF91A7C2), fontSize = 9.sp, letterSpacing = 1.5.sp)
        }

        Surface(
            color = VaultNight.copy(alpha = 0.97f),
            shape = MaterialTheme.shapes.large,
            border = androidx.compose.foundation.BorderStroke(1.dp, VaultEdge),
            shadowElevation = 20.dp,
            modifier = Modifier
                .align(if (compactVault) Alignment.Center else Alignment.CenterEnd)
                .padding(horizontal = if (compactVault) 20.dp else 14.dp)
                .widthIn(
                    min = if (compactVault) 164.dp else 140.dp,
                    max = if (compactVault) 220.dp else 164.dp,
                )
                .graphicsLayer { rotationY = -4f; cameraDistance = 24f * density }
                .testTag("vault_integrated_keypad"),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            ) {
                Text("VAULT ACCESS", color = Color(0xFF86B8E8), fontSize = 8.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                Surface(
                    color = VaultDisplay,
                    shape = MaterialTheme.shapes.small,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF386A62)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 7.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (uiState.isBusy) "VERIFYING…" else if (code.isBlank()) "ENTER ACCESS CODE" else "CODE • ${code.length}",
                            color = VaultMint,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        OutlinedTextField(
                            value = code,
                            onValueChange = onActivationCodeChange,
                            placeholder = { Text("••••••", color = VaultMint.copy(alpha = 0.6f)) },
                            textStyle = MaterialTheme.typography.titleSmall.copy(color = VaultMint, letterSpacing = 1.4.sp),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onActivateClick() }),
                            modifier = Modifier.fillMaxWidth().testTag("activation_code_input"),
                        )
                    }
                }
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("CLR", "0", "⌫")).forEach { keys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                        keys.forEach { key ->
                            OutlinedButton(
                                onClick = {
                                    when (key) {
                                        "CLR" -> onActivationCodeChange("")
                                        "⌫" -> onActivationCodeChange(code.dropLast(1))
                                        else -> onActivationCodeChange(code + key)
                                    }
                                },
                                enabled = !uiState.isBusy,
                                modifier = Modifier.weight(1f).height(32.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            ) {
                                Text(key, fontSize = 9.sp, color = Color(0xFFDCE7F5), maxLines = 1)
                            }
                        }
                    }
                }
                if (uiState.errorBanner != null) {
                    Text(uiState.errorBanner, color = Color(0xFFFFB9B9), fontSize = 9.sp)
                }
                if (uiState.statusBanner != null) {
                    Text(uiState.statusBanner, color = VaultMint, fontSize = 9.sp)
                }
                Button(
                    onClick = onActivateClick,
                    enabled = !uiState.isBusy && code.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(42.dp).testTag("activate_button"),
                ) {
                    if (uiState.isBusy) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Unlock", fontSize = 12.sp)
                    }
                }
            }
        }

        if (!compactVault) {
            Column(
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 30.dp, end = 190.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text("SERVER", color = Color(0xFF7F9BB9), fontSize = 8.sp, letterSpacing = 1.5.sp)
                Text(
                    uiState.serverUrl,
                    color = Color(0xFFD3DFED),
                    fontSize = 10.sp,
                    maxLines = 2,
                )
                Text("Server verified • Key-bound access", color = Color(0xFF8EA7C2), fontSize = 9.sp)
            }
        }
    }
}
 
@Composable
private fun VaultUnlockedReveal(
    binding: com.example.security.PersistedDeviceBinding,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var doorOpening by remember(binding.deviceId) { mutableStateOf(false) }
    var identityVisible by remember(binding.deviceId) { mutableStateOf(false) }
    LaunchedEffect(binding.deviceId) {
        delay(180)
        doorOpening = true
        delay(950)
        identityVisible = true
    }
    val doorRotation by animateFloatAsState(
        targetValue = if (doorOpening) 76f else 0f,
        animationSpec = tween(durationMillis = 1100),
        label = "vault-door-open",
    )
    val vaultLabel = binding.ownerNote.trim().ifBlank { binding.documentTitle }
    val vaultReference = binding.activationRef.takeLast(8).uppercase()

    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF020711), Color(0xFF0B1727), Color(0xFF030811))),
        ),
    ) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                rotationY = doorRotation
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.11f, 0.5f)
                cameraDistance = 26f * density
            },
        ) {
            val doorSize = androidx.compose.ui.geometry.Size(size.width * 0.78f, size.height * 0.82f)
            val topLeft = Offset(size.width * 0.11f, size.height * 0.09f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF71869E), Color(0xFF1A2B40), Color(0xFF4B617A), Color(0xFF0A1422)),
                    start = topLeft,
                    end = Offset(topLeft.x + doorSize.width, topLeft.y + doorSize.height),
                ),
                topLeft = topLeft,
                size = doorSize,
                cornerRadius = CornerRadius(28.dp.toPx()),
            )
            drawRoundRect(
                color = Color(0xFFB8C8DC).copy(alpha = 0.7f),
                topLeft = topLeft,
                size = doorSize,
                cornerRadius = CornerRadius(28.dp.toPx()),
                style = Stroke(3.dp.toPx()),
            )
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val radius = minOf(size.width, size.height) * 0.22f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF9EB4CD), Color(0xFF263B54), Color(0xFF08121F)), center, radius),
                radius = radius,
                center = center,
            )
            drawCircle(Color(0xFFE0E9F4), radius * 0.92f, center, style = Stroke(5.dp.toPx()))
            drawCircle(Color(0xFF14263A), radius * 0.72f, center)
            drawCircle(Color(0xFF9EB4CD), radius * 0.68f, center, style = Stroke(3.dp.toPx()))
            for (i in 0 until 10) {
                val angle = Math.toRadians(i * 36.0).toFloat()
                drawCircle(
                    Color(0xFFDCE6F1),
                    5.dp.toPx(),
                    Offset(center.x + kotlin.math.cos(angle) * radius * 0.84f, center.y + kotlin.math.sin(angle) * radius * 0.84f),
                )
            }
        }
        if (identityVisible) {
            Surface(
                color = VaultNight.copy(alpha = 0.98f),
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, VaultEdge),
                shadowElevation = 24.dp,
                modifier = Modifier.align(Alignment.Center).padding(20.dp).widthIn(max = 440.dp).fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp),
                ) {
                    Text("VAULT UNLOCKED", color = VaultMint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(vaultLabel, color = Color(0xFFF4F7FC), style = MaterialTheme.typography.headlineSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("The one-time access code was verified by the server.", color = Color(0xFFB8C8D9), style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    HorizontalDivider(color = Color(0xFF52677E))
                    Text("VAULT REFERENCE  •  $vaultReference", color = Color(0xFF9FC7F3), style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("Assigned to  •  ${binding.recipientLabel}", color = Color(0xFFE2EAF4), style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("Document  •  ${binding.documentTitle}", color = Color(0xFFB8C8D9), style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("Approved device  •  …${binding.deviceId.takeLast(6).uppercase()}", color = VaultMint, style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp).testTag("vault_reveal_enter_button")) {
                        Text("Enter vault")
                    }
                }
            }
        }
    }
}
