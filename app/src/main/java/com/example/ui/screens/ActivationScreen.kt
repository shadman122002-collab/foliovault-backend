package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.viewmodel.RecipientUiState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ActivationScreen(
    uiState: RecipientUiState,
    onServerUrlChange: (String) -> Unit,
    onActivationCodeChange: (String) -> Unit,
    onActivateClick: () -> Unit,
    onBackToVault: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val code = uiState.activationCodeInput
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF07101E), Color(0xFF101B2C), Color(0xFF070B13)))),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("FOLIOVAULT", color = Color(0xFFF5F7FC), fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 2.4.sp)
                    Text("PRIVATE ACCESS SYSTEM", color = Color(0xFF9BAEC9), fontSize = 10.sp, letterSpacing = 1.8.sp)
                }
                if (onBackToVault != null) {
                    OutlinedButton(onClick = onBackToVault, enabled = !uiState.isBusy, modifier = Modifier.testTag("back_to_documents_button")) {
                        Text("Back", color = Color(0xFFE5EDF8))
                    }
                }
            }

            Text(
                text = if (onBackToVault == null) "Your vault is sealed" else "Add a document vault",
                color = Color(0xFFF5F7FC),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Connect to the owner's server, then verify the single-use access code to bind this device.",
                color = Color(0xFFAAB8CB),
                style = MaterialTheme.typography.bodySmall,
            )

            // The vault door is the primary full-screen access experience; all access
            // remains gated by the existing server-side activation and device binding.
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().height(340.dp)
                    .graphicsLayer {
                        rotationY = -5f
                        cameraDistance = 28f * density
                        shadowElevation = 18.dp.toPx()
                    }
                    .testTag("full_screen_vault_door"),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF526783), Color(0xFF101B2B), Color(0xFF31445D))),
                        size = size,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFFB4C3D7).copy(alpha = 0.62f),
                        size = size,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                    )
                    val cx = size.width * 0.40f
                    val cy = size.height / 2f
                    val radius = minOf(size.width * 0.40f, size.height * 0.43f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF657C9D), Color(0xFF253B58), Color(0xFF0B1421)),
                            center = Offset(cx - radius * 0.22f, cy - radius * 0.28f),
                            radius = radius * 1.5f,
                        ),
                        radius = radius,
                        center = Offset(cx, cy),
                    )
                    drawCircle(Color(0xFF8FA5C0), radius, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5.dp.toPx()))
                    drawCircle(Color(0xFF14243A), radius * 0.91f, Offset(cx, cy))
                    drawCircle(Color(0xFF9BAFC8), radius * 0.82f, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFF3D5574), Color(0xFF15263D), Color(0xFF0B1422)), Offset(cx, cy), radius * 0.78f),
                        radius = radius * 0.77f,
                        center = Offset(cx, cy),
                    )
                    for (i in 0 until 12) {
                        val angle = Math.toRadians(i * 30.0).toFloat()
                        val inner = radius * 0.63f
                        val outer = radius * 0.79f
                        drawLine(
                            color = Color(0xFFB7C5D8),
                            start = Offset(cx + cos(angle) * inner, cy + sin(angle) * inner),
                            end = Offset(cx + cos(angle) * outer, cy + sin(angle) * outer),
                            strokeWidth = 5.dp.toPx(),
                        )
                        drawCircle(Color(0xFFD7E1EF), 4.dp.toPx(), Offset(cx + cos(angle) * radius * 0.86f, cy + sin(angle) * radius * 0.86f))
                    }
                    drawCircle(Color(0xFF050B14), radius * 0.39f, Offset(cx, cy))
                    drawCircle(Color(0xFF7089A8), radius * 0.37f, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
                    drawCircle(Color(0xFF172A43), radius * 0.30f, Offset(cx, cy))
                    drawLine(Color(0xFF9CB2CE), Offset(cx, cy - radius * 0.26f), Offset(cx, cy + radius * 0.26f), 3.dp.toPx())
                    drawLine(Color(0xFF9CB2CE), Offset(cx - radius * 0.26f, cy), Offset(cx + radius * 0.26f, cy), 3.dp.toPx())
                    drawCircle(Color(0xFFD9E6F5), radius * 0.075f, Offset(cx, cy))
                }
                Surface(
                    color = Color(0xFF07131F).copy(alpha = 0.98f),
                    shape = MaterialTheme.shapes.medium,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF9CB6D5)),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                        .width(124.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 9.dp),
                    ) {
                        Text("VAULT ACCESS", color = Color(0xFF8CB8E7), fontSize = 8.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (uiState.isBusy) "VERIFYING…" else if (code.isBlank()) "ENTER CODE" else "CODE • ${code.length}",
                            color = Color(0xFFB6F3D3),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                        )
                        Text(
                            if (code.isBlank()) "— — — —" else "•".repeat(code.length.coerceAtMost(12)),
                            color = Color(0xFF91D7B5),
                            fontSize = 13.sp,
                            letterSpacing = 1.4.sp,
                            maxLines = 1,
                        )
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
                                        modifier = Modifier.weight(1f).height(29.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                    ) {
                                        Text(key, fontSize = 9.sp, color = Color(0xFFDCE7F5), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = Color(0xFF111D2C),
                shape = MaterialTheme.shapes.large,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2D4058)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("SERVER CONNECTION", color = Color(0xFF9BB9DC), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    OutlinedTextField(
                        value = uiState.serverUrl,
                        onValueChange = onServerUrlChange,
                        label = { Text(stringResource(R.string.server_url_label)) },
                        placeholder = { Text(stringResource(R.string.server_url_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Dns, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth().testTag("activation_server_url_input"),
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = onActivationCodeChange,
                        label = { Text("Vault activation code") },
                        placeholder = { Text(stringResource(R.string.activation_code_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                        textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = com.example.ui.theme.MonoCode),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onActivateClick() }),
                        modifier = Modifier.fillMaxWidth().testTag("activation_code_input"),
                    )
                    if (uiState.errorBanner != null) BannerNotice(message = uiState.errorBanner, isError = true)
                    if (uiState.statusBanner != null) BannerNotice(message = uiState.statusBanner, isError = false)
                    Button(
                        onClick = onActivateClick,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("activate_button"),
                    ) {
                        if (uiState.isBusy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Verifying with server…")
                        } else {
                            Icon(Icons.Filled.LockOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.activate_cta))
                        }
                    }
                    Text(
                        "The code is verified by the server. Device binding and document authorization remain enforced by the server and this device's Keystore key.",
                        color = Color(0xFF9EADC1),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Text("SEALED • DEVICE-BOUND • SERVER VERIFIED", color = Color(0xFF7289A5), fontSize = 9.sp, letterSpacing = 1.3.sp)
        }
    }
}
