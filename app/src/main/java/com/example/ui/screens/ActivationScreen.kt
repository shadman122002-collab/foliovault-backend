package com.example.ui.screens

import android.animation.ValueAnimator
import android.os.Build
import java.net.URI
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.viewmodel.RecipientUiState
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
    onThemeModeChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // Existing recipients adding another document already have a configured server.
    var showWelcome by rememberSaveable { mutableStateOf(onBackToVault == null) }
    var vaultStage by rememberSaveable { mutableStateOf(onBackToVault != null) }
    var serverUrlError by rememberSaveable { mutableStateOf<String?>(null) }
    // Keypad presentation is transient; restoring a previous letter/number toggle can
    // make the first interaction switch away from the alphabet instead of revealing it.
    var showLetterKeys by remember { mutableStateOf(false) }
    var letterKeyPage by remember { mutableStateOf(0) }
    val code = uiState.activationCodeInput
    val revealBinding = uiState.vaultRevealBinding
    val vaultIntroProgress = remember { Animatable(0f) }
    val welcomeProgress = remember { Animatable(0f) }

    LaunchedEffect(showWelcome) {
        if (showWelcome) {
            val animationsEnabled = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
            welcomeProgress.snapTo(0f)
            if (animationsEnabled) {
                delay(180)
                welcomeProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1_650, easing = FastOutSlowInEasing),
                )
            } else {
                welcomeProgress.snapTo(1f)
            }
        } else {
            welcomeProgress.snapTo(0f)
        }
    }

    LaunchedEffect(vaultStage) {
        if (vaultStage) {
            val animationsEnabled = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
            vaultIntroProgress.snapTo(0f)
            if (animationsEnabled) {
                // A short empty beat precedes the distant vault's slow cinematic approach.
                delay(360)
                vaultIntroProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1_850, easing = FastOutSlowInEasing),
                )
            } else {
                vaultIntroProgress.snapTo(1f)
            }
        } else {
            vaultIntroProgress.snapTo(0f)
        }
    }

    if (revealBinding != null) {
        if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
            VaultUnlockedReveal(binding = revealBinding, onContinue = onVaultRevealDismiss, modifier = modifier)
        } else {
            PearlVaultUnlockedReveal(binding = revealBinding, onContinue = onVaultRevealDismiss, modifier = modifier)
        }
        return
    }

    if (showWelcome) {
        val darkWelcome = MaterialTheme.colorScheme.background.luminance() < 0.5f
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (darkWelcome) {
                            listOf(Color(0xFF020711), Color(0xFF0B1727), Color(0xFF030811))
                        } else {
                            listOf(Color(0xFFF8FAFF), Color(0xFFE7EFFB), Color(0xFFDDE8F7))
                        },
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (darkWelcome) {
                Vault3DScene(
                    open = false,
                    displayStatus = VaultDisplayStatus.SEALED,
                    interactive = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val approach = 0.82f + welcomeProgress.value * 0.18f
                            scaleX = approach
                            scaleY = approach
                            alpha = welcomeProgress.value
                        },
                )
            } else {
                PearlVaultBackdrop(
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        val approach = 0.82f + welcomeProgress.value * 0.18f
                        scaleX = approach
                        scaleY = approach
                        alpha = welcomeProgress.value
                    },
                )
            }
            FolioGlassPanel(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = welcomeProgress.value
                        val revealScale = 0.96f + welcomeProgress.value * 0.04f
                        scaleX = revealScale
                        scaleY = revealScale
                    }
                    .padding(horizontal = 22.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FolioVaultBrandMark(size = 58.dp)
                    Text(
                        "Welcome to FolioVault",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Text(
                        "Your documents. Your control.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Text(
                        "A private, device-bound space for the documents shared with you.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Button(
                        onClick = { showWelcome = false },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("activation_welcome_get_started"),
                    ) {
                        Text("Get Started  →")
                    }
                }
            }
            Box(
                modifier = Modifier.fillMaxSize().padding(top = 18.dp, end = 18.dp),
                contentAlignment = Alignment.TopEnd,
            ) {
                IconButton(
                    onClick = { onThemeModeChange(if (darkWelcome) "light" else "dark") },
                    modifier = Modifier.testTag("welcome_theme_toggle"),
                ) {
                    Icon(
                        imageVector = if (darkWelcome) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (darkWelcome) "Switch to Light Mode" else "Switch to Dark Mode",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            FolioWaterDropHighlights(modifier = Modifier.matchParentSize())
        }
        return
    }

    if (!vaultStage) {
        val darkServerSetup = MaterialTheme.colorScheme.background.luminance() < 0.5f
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
                FolioGlassPanel(modifier = Modifier.fillMaxWidth()) {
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
                                val parsedUrl = runCatching { URI(url) }.getOrNull()
                                val scheme = parsedUrl?.scheme?.lowercase()
                                val host = parsedUrl?.host?.lowercase()
                                val isHttps = scheme == "https" && !host.isNullOrBlank()
                                val isLocalDevelopmentHttp = scheme == "http" &&
                                    host != null && host in setOf("10.0.2.2", "127.0.0.1", "localhost")
                                val hasNoUserInfo = parsedUrl?.rawUserInfo == null
                                val hasNoQueryOrFragment = parsedUrl?.rawQuery == null && parsedUrl?.rawFragment == null
                                val hasValidPort = parsedUrl != null && (parsedUrl.port == -1 || parsedUrl.port in 1..65535)
                                val hasNoWhitespace = url.none { it.isWhitespace() }
                                if ((isHttps || isLocalDevelopmentHttp) &&
                                    hasNoUserInfo && hasNoQueryOrFragment && hasValidPort && hasNoWhitespace
                                ) {
                                    serverUrlError = null
                                    vaultStage = true
                                } else {
                                    serverUrlError = "Use an HTTPS server URL. HTTP is allowed only for localhost development."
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
                Text(
                    "Your document access is still verified by the server and bound to this device's Keystore key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier.fillMaxSize().padding(top = 18.dp, end = 18.dp),
                contentAlignment = Alignment.TopEnd,
            ) {
                IconButton(
                    onClick = { onThemeModeChange(if (darkServerSetup) "light" else "dark") },
                    modifier = Modifier.testTag("activation_theme_toggle"),
                ) {
                    Icon(
                        imageVector = if (darkServerSetup) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (darkServerSetup) "Switch to Light Mode" else "Switch to Dark Mode",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            FolioWaterDropHighlights(modifier = Modifier.matchParentSize())
        }
        return
    }

    val darkVaultArtDirection = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val vaultPrimaryText = if (darkVaultArtDirection) Color(0xFFF3F7FC) else Color(0xFF18243A)
    val vaultMutedText = if (darkVaultArtDirection) Color(0xFF91A7C2) else Color(0xFF63738B)
    val vaultAccentText = if (darkVaultArtDirection) Color(0xFF86B8E8) else Color(0xFF315FAD)
    val vaultDisplaySurface = if (darkVaultArtDirection) VaultDisplay else Color(0xFFEAF1FC)
    val vaultDisplayText = if (darkVaultArtDirection) VaultMint else Color(0xFF245B75)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (darkVaultArtDirection) {
                        listOf(Color(0xFF020711), Color(0xFF0B1727), Color(0xFF030811))
                    } else {
                        listOf(Color(0xFFF8FAFF), Color(0xFFE7EFFB), Color(0xFFDDE8F7))
                    },
                ),
            )
            .testTag("full_screen_vault_experience"),
    ) {
        // Phone layouts use a centered access composition; tablets retain a spacious side panel.
        val compactVault = maxWidth < 600.dp || maxHeight < 520.dp
        val introProgress = vaultIntroProgress.value.coerceIn(0f, 1f)
        val vaultSceneModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val cinematicScale = 0.22f + introProgress * 0.78f
                scaleX = cinematicScale
                scaleY = cinematicScale
                alpha = introProgress
            }
            .testTag("full_screen_vault_door")
        if (darkVaultArtDirection) {
            Vault3DScene(
                open = false,
                displayStatus = when {
                    uiState.errorBanner != null -> VaultDisplayStatus.ERROR
                    uiState.isBusy -> VaultDisplayStatus.VERIFYING
                    code.isNotBlank() -> VaultDisplayStatus.ENTERING
                    else -> VaultDisplayStatus.SEALED
                },
                interactive = false,
                modifier = vaultSceneModifier,
            )
        } else {
            PearlVaultBackdrop(modifier = vaultSceneModifier)
        }

        if (introProgress >= 0.999f) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("FOLIOVAULT", color = vaultPrimaryText, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 2.2.sp)
                Spacer(Modifier.weight(1f))
                if (onBackToVault != null) {
                    OutlinedButton(
                        onClick = onBackToVault,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.testTag("back_to_documents_button"),
                    ) { Text("Back", color = vaultPrimaryText) }
                } else {
                    Text("SEALED", color = vaultMutedText, fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
            }
            Text("PRIVATE ACCESS • DEVICE-BOUND", color = vaultMutedText, fontSize = 9.sp, letterSpacing = 1.5.sp)
        }

        LiquidGlassSurface(
            baseColor = if (darkVaultArtDirection) VaultNight.copy(alpha = 0.86f) else Color(0xEFFFFFFF),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .align(if (compactVault) Alignment.Center else Alignment.CenterEnd)
                .padding(horizontal = if (compactVault) 16.dp else 20.dp)
                .widthIn(
                    min = if (compactVault) 260.dp else 280.dp,
                    max = if (compactVault) 360.dp else 340.dp,
                )
                .heightIn(max = maxHeight - 72.dp)
                .graphicsLayer { rotationY = -4f; cameraDistance = 24f * density }
                .testTag("vault_integrated_keypad"),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text("VAULT ACCESS", color = vaultAccentText, fontSize = 8.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                Surface(
                    color = vaultDisplaySurface,
                    shape = MaterialTheme.shapes.small,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (darkVaultArtDirection) Color(0xFF386A62) else Color(0xFFB7CBE7)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 7.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (uiState.isBusy) "VERIFYING…" else if (code.isBlank()) "ENTER ACCESS CODE" else "CODE • ${code.count { it.isLetterOrDigit() }}",
                            color = vaultDisplayText,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        OutlinedTextField(
                            value = code,
                            onValueChange = { value ->
                                onActivationCodeChange(formatVaultActivationCode(value))
                            },
                            label = { Text("Activation code", color = vaultDisplayText) },
                            placeholder = { Text("••••••", color = vaultDisplayText.copy(alpha = 0.55f)) },
                            supportingText = { Text("12 characters • letters and 2–9", color = vaultDisplayText.copy(alpha = 0.72f)) },
                            textStyle = MaterialTheme.typography.titleSmall.copy(color = vaultDisplayText, letterSpacing = 1.4.sp),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onActivateClick() }),
                            modifier = Modifier.fillMaxWidth().testTag("activation_code_input"),
                        )
                    }
                }
                Button(
                    onClick = onActivateClick,
                    enabled = !uiState.isBusy && code.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("activate_button"),
                ) {
                    if (uiState.isBusy) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Unlock", fontSize = 12.sp)
                    }
                }
                val letterAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ"
                val letterPages = letterAlphabet.chunked(12)
                val currentLetterKeys = letterPages.getOrElse(letterKeyPage.coerceIn(0, 1)) { letterPages.first() }
                val keypadRows: List<List<String>> = if (showLetterKeys) {
                    currentLetterKeys.chunked(3).map { row -> row.map { character -> character.toString() } }
                } else {
                    listOf(listOf("2", "3", "4"), listOf("5", "6", "7"), listOf("8", "9"))
                }
                keypadRows.forEach { keys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                        keys.forEach { key ->
                            OutlinedButton(
                                onClick = { onActivationCodeChange(formatVaultActivationCode(code + key)) },
                                enabled = !uiState.isBusy,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                                    contentDescription = "Enter activation character $key"
                                }.testTag("vault_activation_key_$key"),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            ) {
                                Text(key, fontSize = 12.sp, color = if (darkVaultArtDirection) Color(0xFFDCE7F5) else Color(0xFF233B5B), maxLines = 1)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            showLetterKeys = !showLetterKeys
                            letterKeyPage = 0
                        },
                        enabled = !uiState.isBusy,
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).semantics {
                            contentDescription = if (showLetterKeys) "Show number keypad" else "Show letter keypad"
                        }.testTag("vault_letter_keypad_toggle"),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) { Text(if (showLetterKeys) "123" else "ABC", fontSize = 9.sp) }
                    if (showLetterKeys) {
                        OutlinedButton(
                            onClick = { letterKeyPage = 1 - letterKeyPage },
                            enabled = !uiState.isBusy,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        ) { Text(if (letterKeyPage == 0) "More" else "Back", fontSize = 11.sp) }
                    }
                    OutlinedButton(
                        onClick = { onActivationCodeChange("") },
                        enabled = !uiState.isBusy && code.isNotEmpty(),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                            contentDescription = "Clear activation code"
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) { Text("CLR", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { onActivationCodeChange(formatVaultActivationCode(code.dropLast(1))) },
                        enabled = !uiState.isBusy && code.isNotEmpty(),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                            contentDescription = "Delete last activation code character"
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) { Text("⌫", fontSize = 9.sp) }
                }
                if (uiState.errorBanner != null) {
                    Text(uiState.errorBanner, color = MaterialTheme.colorScheme.error, fontSize = 9.sp)
                }
                if (uiState.statusBanner != null) {
                    Text(uiState.statusBanner, color = vaultDisplayText, fontSize = 9.sp)
                }
            }
        }

        }
    }
}
 
private const val VAULT_ACTIVATION_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

/** Formats the 12 safe code characters as XXXX-XXXX-XXXX for both typing and keypad input. */
internal fun formatVaultActivationCode(raw: String): String {
    val normalized = raw.uppercase()
        .filter { it in VAULT_ACTIVATION_ALPHABET }
        .take(12)
    return normalized.chunked(4).joinToString("-")
}

@Composable
private fun VaultUnlockedReveal(
    binding: com.example.security.PersistedDeviceBinding,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Reveal state belongs to the exact grant/document, not only the device.
    var verificationVisible by remember(binding.deviceId, binding.documentId, binding.activationRef) { mutableStateOf(false) }
    var doorOpening by remember(binding.deviceId, binding.documentId, binding.activationRef) { mutableStateOf(false) }
    var identityVisible by remember(binding.deviceId, binding.documentId, binding.activationRef) { mutableStateOf(false) }
    LaunchedEffect(binding.deviceId, binding.documentId, binding.activationRef) {
        val animationsEnabled = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
        delay(if (animationsEnabled) 160 else 0)
        verificationVisible = true
        // Show the server-verified identity label first; the vault door then rotates open.
        delay(if (animationsEnabled) 620 else 0)
        doorOpening = true
        delay(if (animationsEnabled) 1_050 else 0)
        identityVisible = true
    }
    val vaultLabel = binding.ownerNote.trim().ifBlank { binding.documentTitle }
    val vaultReference = binding.activationRef.takeLast(8).uppercase()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF020711), Color(0xFF0B1727), Color(0xFF030811))),
        ),
    ) {
        Vault3DScene(
            open = doorOpening,
            displayStatus = when {
                identityVisible -> VaultDisplayStatus.UNLOCKED
                doorOpening -> VaultDisplayStatus.OPENING
                else -> VaultDisplayStatus.VERIFYING
            },
            interactive = true,
            modifier = Modifier.fillMaxSize(),
        )
        if (verificationVisible) {
            Surface(
                color = VaultNight.copy(alpha = 0.88f),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, Color(0xFFD8A86A).copy(alpha = 0.8f)),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 76.dp),
            ) {
                Text(
                    "ACCESS VERIFIED • DEVICE BOUND",
                    color = Color(0xFFFFD8A2),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
        Text(
            "DRAG TO INSPECT",
            color = Color(0xFF6F89A8),
            fontSize = 9.sp,
            letterSpacing = 1.4.sp,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 24.dp, top = 82.dp),
        )
        if (identityVisible) {
            Surface(
                color = VaultNight.copy(alpha = 0.98f),
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, VaultEdge),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(20.dp)
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight - 32.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text("VAULT UNLOCKED", color = VaultMint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(vaultLabel, color = Color(0xFFF4F7FC), style = MaterialTheme.typography.headlineSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("DOCUMENT", color = Color(0xFF8EA7C2), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.2.sp)
                    Text(binding.documentTitle, color = Color(0xFFB8C8D9), style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("The one-time access code was verified by the server.", color = Color(0xFFB8C8D9), style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    HorizontalDivider(color = Color(0xFF52677E))
                    Text("VAULT REFERENCE  •  $vaultReference", color = Color(0xFF9FC7F3), style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("Assigned to  •  ${binding.recipientLabel}", color = Color(0xFFE2EAF4), style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("Approved device  •  …${binding.deviceId.takeLast(6).uppercase()}", color = VaultMint, style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp).testTag("vault_reveal_enter_button")) {
                        Text("Enter vault")
                    }
                }
            }
        }
    }
}

/**
 * Pearl-mode welcome environment: a translucent architectural portal, suspended
 * document panes and a calm liquid reflection. It is intentionally art-directed
 * separately from the cinematic 3D steel vault used by Midnight Mode.
 */
@Composable
private fun PearlVaultBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFE7F0FC), Color(0xFFD7E4F4)),
                    radius = 1500f,
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val portal = Path().apply {
                moveTo(size.width * 0.12f, size.height * 1.02f)
                lineTo(size.width * 0.12f, size.height * 0.48f)
                cubicTo(
                    size.width * 0.12f, size.height * 0.15f,
                    size.width * 0.31f, size.height * 0.035f,
                    size.width * 0.50f, size.height * 0.035f,
                )
                cubicTo(
                    size.width * 0.70f, size.height * 0.035f,
                    size.width * 0.88f, size.height * 0.15f,
                    size.width * 0.88f, size.height * 0.48f,
                )
                lineTo(size.width * 0.88f, size.height * 1.02f)
                close()
            }
            drawPath(
                portal,
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.72f),
                        Color(0xFFBFD8F5).copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.58f),
                    ),
                    start = Offset(size.width * 0.10f, 0f),
                    end = Offset(size.width * 0.90f, size.height),
                ),
            )
            drawPath(
                portal,
                Color.White.copy(alpha = 0.82f),
                style = Stroke(width = 2.dp.toPx()),
            )

            val innerPortal = Path().apply {
                moveTo(size.width * 0.22f, size.height * 1.02f)
                lineTo(size.width * 0.22f, size.height * 0.50f)
                cubicTo(
                    size.width * 0.22f, size.height * 0.25f,
                    size.width * 0.36f, size.height * 0.14f,
                    size.width * 0.50f, size.height * 0.14f,
                )
                cubicTo(
                    size.width * 0.66f, size.height * 0.14f,
                    size.width * 0.78f, size.height * 0.25f,
                    size.width * 0.78f, size.height * 0.50f,
                )
                lineTo(size.width * 0.78f, size.height * 1.02f)
            }
            drawPath(
                innerPortal,
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0xFF8DB8EA).copy(alpha = 0.38f), Color.Transparent),
                ),
                style = Stroke(width = 1.2.dp.toPx()),
            )

            // Floating glass document panes sit behind the main access panel.
            listOf(
                Triple(0.18f, 0.38f, 0.18f),
                Triple(0.69f, 0.31f, 0.16f),
                Triple(0.75f, 0.58f, 0.12f),
            ).forEach { (x, y, widthFraction) ->
                val pane = Path().apply {
                    moveTo(size.width * x, size.height * y)
                    lineTo(size.width * (x + widthFraction), size.height * (y - 0.025f))
                    lineTo(size.width * (x + widthFraction), size.height * (y + 0.19f))
                    lineTo(size.width * x, size.height * (y + 0.215f))
                    close()
                }
                drawPath(
                    pane,
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.54f), Color(0xFFB6D1F1).copy(alpha = 0.20f)),
                    ),
                )
                drawPath(pane, Color.White.copy(alpha = 0.70f), style = Stroke(width = 1.dp.toPx()))
            }

            val liquidWave = Path().apply {
                moveTo(0f, size.height * 0.80f)
                cubicTo(
                    size.width * 0.22f, size.height * 0.68f,
                    size.width * 0.34f, size.height * 0.97f,
                    size.width * 0.56f, size.height * 0.83f,
                )
                cubicTo(
                    size.width * 0.75f, size.height * 0.70f,
                    size.width * 0.86f, size.height * 0.91f,
                    size.width, size.height * 0.76f,
                )
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                liquidWave,
                Brush.verticalGradient(
                    listOf(Color(0xFF9FC3EC).copy(alpha = 0.05f), Color.White.copy(alpha = 0.72f)),
                    startY = size.height * 0.70f,
                    endY = size.height,
                ),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.90f), Color(0xFF8EB8E8).copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.20f),
                    radius = 30.dp.toPx(),
                ),
                radius = 30.dp.toPx(),
                center = Offset(size.width * 0.15f, size.height * 0.20f),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.82f), Color(0xFF9EC0E8).copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.84f, size.height * 0.18f),
                    radius = 22.dp.toPx(),
                ),
                radius = 22.dp.toPx(),
                center = Offset(size.width * 0.84f, size.height * 0.18f),
            )
        }
    }
}

@Composable
private fun PearlVaultUnlockedReveal(
    binding: com.example.security.PersistedDeviceBinding,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        PearlVaultBackdrop(modifier = Modifier.matchParentSize())
        FolioGlassPanel(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            SecurityStatusPill(
                label = "ACCESS VERIFIED • DEVICE BOUND",
                tone = PillTone.EMERALD,
                icon = Icons.Outlined.Key,
            )
            Text(
                "Your vault is ready",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                binding.documentTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "The one-time access code was verified by the server. This document remains assigned to this registered device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            listOf(
                "Vault reference" to binding.activationRef.takeLast(8).uppercase(),
                "Assigned to" to binding.recipientLabel,
                "Approved device" to "…${binding.deviceId.takeLast(6).uppercase()}",
            ).forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("vault_reveal_enter_button"),
            ) {
                Text("Enter vault")
            }
        }
        FolioWaterDropHighlights(modifier = Modifier.matchParentSize())
    }
}
