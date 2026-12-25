package com.example.foliovault.presentation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ClipDescription
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.example.BuildConfig

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import android.provider.OpenableColumns
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeSourceRetention
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import com.example.foliovault.components.FolioDigitalVault3D
import com.example.foliovault.components.FolioNaturalPhotoBackground
import com.example.foliovault.components.FolioVaultAuthorizedReveal
import com.example.foliovault.design.FolioVaultTheme
import com.example.foliovault.design.FolioVaultTokens
import com.example.foliovault.design.rememberSystemAnimationsEnabled
import com.example.foliovault.navigation.rememberFolioWindowPosture
import com.example.foliovault.owner.OwnerProfileScreen
import com.example.foliovault.owner.OwnerSecurityScreen
import com.example.foliovault.reader.FolioProtectedReader
import com.example.data.OwnerDocumentItemDto
import com.example.security.PersistedDeviceBinding
import com.example.ui.viewmodel.OwnerPdfUploadSource
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel

private val Ink: Color @Composable get() = MaterialTheme.colorScheme.onSurface
private val MutedInk: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val GlassBlue = Color(0xFF8DBFD0)
private val DeepBlue: Color @Composable get() = MaterialTheme.colorScheme.primary
private val Pearl: Color @Composable get() = MaterialTheme.colorScheme.background
private const val WELCOME_NATURE_PHOTO = "https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82"
private const val AUTH_NATURE_PHOTO = "https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82"
private const val RAINFOREST_NATURE_PHOTO = "https://images.unsplash.com/photo-1750209297509-fac28ff65d02?auto=format&fit=crop&w=1800&q=82"
private val Mint = Color(0xFF76B8A5)
private val LocalFolioHazeState = staticCompositionLocalOf<HazeState?> { null }

private fun copyActivationCodeToClipboard(context: Context, code: String): Boolean {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    return runCatching {
        val clip = ClipData.newPlainText("FolioVault activation code", code)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
    }.isSuccess
}

@Composable
fun FolioVaultRoot(
    owner: OwnerViewModel,
    recipient: RecipientViewModel,
    ownerState: OwnerUiState,
    recipientState: RecipientUiState,
    initialRole: String = "welcome",
    initialOwnerTab: String = "Overview",
    initialRecipientTab: String = "Library",
    enableWorkspaceRefreshEffects: Boolean = true,
    showOwnerAuthorizationReveal: Boolean = true,
    enableVault3D: Boolean = true,
) {
    // Route/state injection is reserved for debug UI-acceptance runs. It never
    // participates in server authentication, Recipient activation or authorization.
    check(BuildConfig.DEBUG || (
        initialRole == "welcome" && initialOwnerTab == "Overview" &&
            initialRecipientTab == "Library" && enableWorkspaceRefreshEffects &&
            showOwnerAuthorizationReveal && enableVault3D
    )) { "FolioVault UI acceptance route injection is debug-build only." }

    val context = LocalContext.current
    val activityWindow = (context as? android.app.Activity)?.window
    val shouldEnforceSecureWindow =
        ownerState.hasSensitiveCredentialInput ||
            ownerState.passphraseInput.isNotBlank() ||
            ownerState.mfaCodeInput.isNotBlank() ||
            ownerState.mfaBootstrapSecretInput.isNotBlank() ||
            ownerState.mfaSetupSecret != null ||
            ownerState.mfaRecoveryCodes.isNotEmpty() ||
            ownerState.rotationCurrentPassphraseInput.isNotBlank() ||
            ownerState.rotationNewPassphraseInput.isNotBlank() ||
            ownerState.latestGeneratedCode != null ||
            ownerState.latestFolderAssignment != null ||
            recipientState.shouldEnforceFlagSecure

    SideEffect {
        activityWindow?.let { window ->
            val secureFlag = android.view.WindowManager.LayoutParams.FLAG_SECURE
            window.setFlags(if (shouldEnforceSecureWindow) secureFlag else 0, secureFlag)
        }
    }

    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    var role by remember { mutableStateOf(initialRole) }
    var ownerTab by remember { mutableStateOf(initialOwnerTab) }
    var recipientTab by remember { mutableStateOf(initialRecipientTab) }
    var chatDraft by remember { mutableStateOf("") }


    FolioVaultTheme {
        val hazeState = rememberHazeState()
        val isOwnerNatureRoute = role == "owner" && ownerState.isAuthenticated && ownerTab in setOf("Overview", "Library", "Messages")
        val isRecipientNatureRoute = role == "recipient" && recipientTab in setOf("Library", "Messages") &&
            recipientState.screenState is RecipientScreenState.BoundVault &&
            !recipientState.viewer.isOpen && !recipientState.isPreparingDocument &&
            !(recipientState.preparationError != null && recipientState.preparingBinding != null)
        val photoUrl = when {
            role == "welcome" -> WELCOME_NATURE_PHOTO
            role == "owner" && !ownerState.isAuthenticated -> AUTH_NATURE_PHOTO
            role == "recipient" && recipientState.screenState == RecipientScreenState.NeedsActivation -> AUTH_NATURE_PHOTO
            isOwnerNatureRoute || isRecipientNatureRoute -> RAINFOREST_NATURE_PHOTO
            else -> null
        }
        val photoAlpha = when {
            role == "welcome" -> 0.40f
            role == "owner" && !ownerState.isAuthenticated -> 0.46f
            role == "recipient" && recipientState.screenState == RecipientScreenState.NeedsActivation -> 0.46f
            isOwnerNatureRoute -> if (ownerTab == "Messages") 0.22f else 0.40f
            isRecipientNatureRoute -> if (recipientTab == "Messages") 0.22f else 0.42f
            else -> 0f
        }
        val pageThemeKey = when {
            role == "welcome" -> "welcome"
            role == "owner" && !ownerState.isAuthenticated -> "owner-auth"
            role == "owner" && ownerTab == "Overview" -> "owner-overview"
            role == "owner" && ownerTab == "Library" -> "owner-library"
            role == "owner" && ownerTab == "Activity" -> "owner-activity"
            role == "owner" && ownerTab == "Messages" -> "owner-messages"
            role == "owner" && ownerTab == "Security" -> "owner-security"
            role == "owner" && ownerTab == "Profile" -> "owner-profile"
            role == "recipient" && recipientState.screenState == RecipientScreenState.NeedsActivation -> "recipient-activation"
            role == "recipient" && (recipientState.isPreparingDocument || (recipientState.preparationError != null && recipientState.preparingBinding != null)) -> "recipient-preparation"
            role == "recipient" && recipientState.isAddingDocument -> "recipient-add-grant"
            role == "recipient" && recipientState.viewer.isOpen -> "protected-reader"
            role == "recipient" && recipientTab == "Notifications" -> "recipient-notifications"
            role == "recipient" && recipientTab == "Messages" -> "recipient-messages"
            else -> "recipient-library"
        }
        CompositionLocalProvider(LocalFolioHazeState provides hazeState) {
            Box(Modifier.fillMaxSize().imePadding().background(Pearl)) {
                // Only the atmospheric/photo background is captured. Protected PDF pages,
                // messages and document content are deliberately not Haze sources.
                Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
                    AtmosphericBackdrop()
                    if (photoUrl != null) FolioNaturalPhotoBackground(photoUrl, photoAlpha)
                    PageThemeAtmosphere(pageThemeKey)
                }
                AnimatedContent(
                targetState = role,
                label = "folio-role-transition",
                transitionSpec = {
                    if (systemAnimationsEnabled) {
                        fadeIn(animationSpec = tween(FolioVaultTokens.Motion.routeEnterMillis, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(animationSpec = tween(420))
                    } else {
                        EnterTransition.None togetherWith ExitTransition.None
                    }
                },
            ) { current ->
                when (current) {
                    "welcome" -> WelcomeVault(
                        ownerState = ownerState,
                        owner = owner,
                        recipient = recipient,
                        onOwner = { role = "owner" },
                        onRecipient = { role = "recipient" },
                        enableVault3D = enableVault3D,
                    )
                    "owner" -> OwnerWorkspace(
                        state = ownerState,
                        viewModel = owner,
                        tab = ownerTab,
                        onTab = { ownerTab = it },
                        onBack = { role = "welcome" },
                        chatDraft = chatDraft,
                        onChatDraft = { chatDraft = it },
                        enableEntryRefresh = enableWorkspaceRefreshEffects,
                        showAuthorizationReveal = showOwnerAuthorizationReveal,
                        enableVault3D = enableVault3D,
                    )
                    else -> RecipientWorkspace(
                        state = recipientState,
                        viewModel = recipient,
                        tab = recipientTab,
                        onTab = { recipientTab = it },
                        onBack = { role = "welcome" },
                        enableEntryRefresh = enableWorkspaceRefreshEffects,
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun PageThemeAtmosphere(route: String) {
    if (route == "protected-reader") return
    val colors = when (route) {
        "welcome" -> listOf(Color(0x35A9C9D5), Color(0x22D8C8E8), Color.Transparent)
        "owner-auth" -> listOf(Color(0x4777A9C2), Color(0x2BBDD5E0), Color.Transparent)
        "owner-overview" -> listOf(Color(0x7F355D3E), Color(0x6A4C7744), Color(0x527C9D55), Color(0x349FC16C), Color.Transparent)
        "owner-library" -> listOf(Color(0x7F245B50), Color(0x682F765F), Color(0x4A79A77A), Color(0x2C9EC4A0), Color.Transparent)
        "recipient-library" -> listOf(Color(0x7F315B46), Color(0x693F754D), Color(0x4C83A45D), Color(0x2CA8C783), Color.Transparent)
        "owner-activity" -> listOf(Color(0x3DBA9861), Color(0x28D7C49A), Color.Transparent)
        "owner-messages" -> listOf(Color(0x3F8C83B9), Color(0x2BABA4D0), Color.Transparent)
        "owner-security" -> listOf(Color(0x3D5D8DAF), Color(0x2A8CB3C7), Color.Transparent)
        "owner-profile" -> listOf(Color(0x3FAE8DAB), Color(0x2BCDB7C9), Color.Transparent)
        "recipient-activation" -> listOf(Color(0x477A9DBE), Color(0x2C9DBBD0), Color.Transparent)
        "recipient-add-grant" -> listOf(Color(0x3E8A9EAD), Color(0x2DB1C5C9), Color.Transparent)
        "recipient-preparation" -> listOf(Color(0x5B315F99), Color(0x3F528EC0), Color.Transparent)
        "recipient-notifications" -> listOf(Color(0x3D6C9EAA), Color(0x2B93C4C7), Color.Transparent)
        "recipient-messages" -> listOf(Color(0x3F827EB7), Color(0x2CA6A5D0), Color.Transparent)
        else -> listOf(Color(0x33A5C4CE), Color(0x22C5D8D5), Color.Transparent)
    }
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val gradient = Brush.linearGradient(
                colors = colors,
                start = Offset(size.width * 0.94f, size.height * 0.88f),
                end = Offset(size.width * 0.08f, size.height * 0.08f),
            )
            onDrawBehind { drawRect(gradient) }
        }
    )
}

@Composable
private fun AtmosphericBackdrop() {
    Box(Modifier.fillMaxSize().background(
        Brush.linearGradient(
            colors = listOf(Color(0xFFEAF3F5), Color(0xFFF7F7F2), Color(0xFFE4EEF1), Color(0xFFF4F1EC))
        )
    )) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Color(0x557DB7C7), radius = w * .58f, center = androidx.compose.ui.geometry.Offset(w * .92f, h * .08f))
            drawCircle(Color(0x33B7D6CB), radius = w * .50f, center = androidx.compose.ui.geometry.Offset(w * .05f, h * .88f))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x44FFFFFF), Color.Transparent)))
        }
    }
}

@Composable
private fun StableSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(FolioVaultTokens.Space.md),
    content: @Composable ColumnScope.() -> Unit,
) {
    // G3 durable content surface: opaque, calm and readable. Signature glass
    // remains limited to the bounded navigation/control surfaces.
    Column(
        modifier
            .shadow(FolioVaultTokens.Elevation.surface, RoundedCornerShape(FolioVaultTokens.Radius.surface), ambientColor = Color(0x143D6574), spotColor = Color(0x143D6574))
            .clip(RoundedCornerShape(FolioVaultTokens.Radius.surface))
            .background(MaterialTheme.colorScheme.surface)
            .drawWithCache {
                val stableSheen = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.24f,
                )
                onDrawWithContent {
                    drawRect(stableSheen)
                    drawContent()
                }
            }
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(FolioVaultTokens.Radius.surface))
            .padding(contentPadding),
        content = content,
    )
}

@Composable
private fun WelcomeVault(
    ownerState: OwnerUiState,
    owner: OwnerViewModel,
    recipient: RecipientViewModel,
    onOwner: () -> Unit,
    onRecipient: () -> Unit,
    enableVault3D: Boolean,
) {
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val connected = ownerState.serviceHealth != null
    var approachStarted by remember { mutableStateOf(false) }
    val cameraApproach by animateFloatAsState(
        targetValue = when {
            !connected -> 0.08f
            !systemAnimationsEnabled -> 1f
            approachStarted -> 1f
            else -> 0.08f
        },
        animationSpec = if (systemAnimationsEnabled) tween(2600, easing = FastOutSlowInEasing) else snap(),
        label = "distant-vault-camera-approach",
    )
    LaunchedEffect(connected) { approachStarted = connected }

    Box(Modifier.fillMaxSize()) {
        if (enableVault3D) {
            FolioDigitalVault3D(
                modifier = Modifier.fillMaxSize(),
                cameraApproach = cameraApproach,
                openingProgress = 0f,
            )
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("FOLIOVAULT", color = DeepBlue, fontSize = 12.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
                Text("SECURE DIGITAL CHAMBER", color = MutedInk, fontSize = 9.sp, letterSpacing = 2.sp)
            }
            // Keep the server-entry stage reachable when the IME reduces the
            // viewport on compact phones, split-screen windows and fold panes.
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("welcome-stage-scroll"),
                contentAlignment = Alignment.Center,
            ) {
            if (!connected) {
                StableSurface(Modifier.fillMaxWidth(), PaddingValues(18.dp)) {
                    if (ownerState.isHealthBusy || ownerState.isCheckingSession) {
                        CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.height(12.dp))
                        Text("Connecting to your secure vault", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text("Checking the selected server before opening the chamber.", color = MutedInk, fontSize = 12.sp)
                    } else {
                        Text("Connect your vault server", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Enter the HTTPS address supplied for your FolioVault server. Use the server origin only, without an API path.",
                            color = MutedInk,
                            fontSize = 12.sp,
                        )
                        OutlinedTextField(
                            value = ownerState.serverUrlDraft,
                            onValueChange = owner::updateServerUrlDraft,
                            modifier = Modifier.fillMaxWidth().testTag("welcome-server-url"),
                            label = { Text("HTTPS server URL") },
                            placeholder = { Text("https://your-server.example.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go,
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    owner.connectToServer(onConnected = recipient::updateServerUrl)
                                },
                            ),
                        )
                        ownerState.healthError?.let {
                            Text(
                                it,
                                color = Color(0xFF9B3E38),
                                fontSize = 11.sp,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        Button(
                            onClick = { owner.connectToServer(onConnected = recipient::updateServerUrl) },
                            enabled = !ownerState.isHealthBusy && ownerState.serverUrlDraft.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().semantics {
                                contentDescription = "Connect to vault"
                            },
                        ) {
                            Text("Connect to vault")
                        }
                    }
                }
            } else if (cameraApproach < 0.98f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Approaching the secure chamber", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text("Vault connection verified", color = MutedInk, fontSize = 12.sp)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Your documents. Your control.", color = Ink, fontSize = FolioVaultTokens.Type.pageTitle, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                    Text("Choose the workspace that matches your access.", color = MutedInk, fontSize = 13.sp)
                    Spacer(Modifier.height(18.dp))
                    StableSurface(Modifier.fillMaxWidth(), PaddingValues(12.dp)) {
                        RoleButton("Owner workspace", "Manage documents, access and recipients", Icons.Rounded.AdminPanelSettings, onOwner)
                        Spacer(Modifier.height(8.dp))
                        RoleButton("Recipient vault", "Open documents shared securely with you", Icons.Rounded.FolderOpen, onRecipient)
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = owner::reopenServerSettings,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Change server URL")
                        }
                    }
                }
            }
            }
            Text(
                "Photography: Sergey Pesterev, Martina Nette and Katherina Lipatnikova · Unsplash",
                color = MutedInk,
                fontSize = 9.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RoleButton(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val sheenAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.22f else 0f,
        animationSpec = if (systemAnimationsEnabled) tween(130) else snap(),
        label = "role-selection-liquid-glass-press",
    )
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x66FFFFFF))
            .drawWithCache {
                val sheen = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = sheenAlpha), Color(0xFFD7EAF1).copy(alpha = sheenAlpha * 0.45f), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                onDrawWithContent {
                    if (sheenAlpha > 0f) drawRect(sheen)
                    drawContent()
                }
            }
            .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick)
            .semantics { role = Role.Button }
            .then(
                if (focused) Modifier.border(2.dp, DeepBlue, RoundedCornerShape(20.dp))
                else Modifier,
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = DeepBlue, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = FolioVaultTokens.Type.sectionTitle)
            Text(subtitle, color = MutedInk, fontSize = 12.sp)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MutedInk)
    }
}

/** Primary Liquid Glass functional layer: bounded navigation/control chrome, never dense content. */
@Composable
private fun LiquidGlassNavigationSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(FolioVaultTokens.Space.sm),
    content: @Composable ColumnScope.() -> Unit,
) {
    val hazeState = LocalFolioHazeState.current
    val navigationShape = RoundedCornerShape(FolioVaultTokens.Radius.navigation)
    val glassStyle = remember(navigationShape) {
        GlassStyle.regular.then {
            tint(Color.White.copy(alpha = 0.10f))
            shape(navigationShape)
        }
    }
    val glassMaterial = if (hazeState != null) {
        Modifier.hazeGlass(
            input = HazeInput.Sources(
                state = hazeState,
                retention = HazeSourceRetention.ClearWhenUnavailable,
            ),
            style = glassStyle,
            performanceMode = HazePerformanceMode.Default,
        )
    } else {
        Modifier.background(
            Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                )
            )
        )
    }
    Column(
        modifier.shadow(FolioVaultTokens.Elevation.navigation, navigationShape, ambientColor = Color(0x223D6574), spotColor = Color(0x223D6574))
            .then(glassMaterial)
            .clip(navigationShape)
            .drawWithCache {
                // Liquid Glass uses neutral optical highlights; pearlescent/
                // opalescent colour-shift belongs only to the separate vault material.
                val neutralGlassSheen = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f),
                        Color(0xFFDCEBFA).copy(alpha = 0.07f),
                        Color(0xFFB9DDEC).copy(alpha = 0.035f),
                        Color.Transparent,
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val coolGlassReflection = Brush.radialGradient(
                    colors = listOf(Color(0xFFCBEAF4).copy(alpha = 0.075f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.10f),
                    radius = size.minDimension * 0.72f,
                )
                val dropletRadius = size.minDimension * 0.045f
                val dropletA = Offset(size.width * 0.12f, size.height * 0.18f)
                val dropletB = Offset(size.width * 0.88f, size.height * 0.82f)
                val dropletBrushA = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color(0xFFB9DDEC).copy(alpha = 0.05f), Color.Transparent),
                    center = dropletA,
                    radius = dropletRadius,
                )
                val dropletBrushB = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.11f), Color(0xFFB9DDEC).copy(alpha = 0.04f), Color.Transparent),
                    center = dropletB,
                    radius = dropletRadius * 0.72f,
                )
                onDrawWithContent {
                    drawRect(neutralGlassSheen)
                    drawRect(coolGlassReflection)
                    drawCircle(brush = dropletBrushA, radius = dropletRadius, center = dropletA)
                    drawCircle(Color.White.copy(alpha = 0.24f), radius = dropletRadius * 0.13f, center = Offset(dropletA.x - dropletRadius * 0.24f, dropletA.y - dropletRadius * 0.24f))
                    drawCircle(brush = dropletBrushB, radius = dropletRadius * 0.72f, center = dropletB)
                    drawCircle(Color.White.copy(alpha = 0.18f), radius = dropletRadius * 0.09f, center = Offset(dropletB.x - dropletRadius * 0.18f, dropletB.y - dropletRadius * 0.18f))
                    drawContent()
                }
            }
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.94f), MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), Color.White.copy(alpha = 0.86f))
                ),
                navigationShape,
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
private fun LiquidGlassNavigationItem(
    modifier: Modifier = Modifier,
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    vertical: Boolean,
    showLabel: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit,
    iconSize: androidx.compose.ui.unit.Dp,
    contentPadding: PaddingValues,
    onClick: () -> Unit,
) {
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val sheenAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.24f else 0f,
        animationSpec = if (systemAnimationsEnabled) tween(130) else snap(),
        label = "navigation-liquid-glass-press",
    )
    val tint = if (selected) DeepBlue else MutedInk
    val itemModifier = modifier
        .clip(RoundedCornerShape(15.dp))
        .background(if (selected) Color(0x6689B8C8) else Color.Transparent)
        .drawWithCache {
            val pressSheen = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = sheenAlpha),
                    Color(0xFFCDEAF2).copy(alpha = sheenAlpha * 0.48f),
                    Color.Transparent,
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            onDrawWithContent {
                if (sheenAlpha > 0f) drawRect(pressSheen)
                drawContent()
            }
        }
        .semantics(mergeDescendants = true) {
            contentDescription = label
            this.selected = selected
            role = Role.Tab
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = Role.Tab,
            onClickLabel = "Open $label",
            onClick = onClick,
        )
        .heightIn(min = 48.dp)
        .padding(contentPadding)
        .then(
            if (focused) Modifier.border(2.dp, DeepBlue, RoundedCornerShape(15.dp))
            else Modifier,
        )

    if (vertical) {
        Column(
            modifier = itemModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, if (showLabel) null else label, tint = tint, modifier = Modifier.size(iconSize))
            if (showLabel) {
                Text(label, color = tint, fontSize = fontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    } else {
        Row(
            modifier = itemModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (showLabel) Arrangement.Start else Arrangement.Center,
        ) {
            Icon(icon, if (showLabel) null else label, tint = tint, modifier = Modifier.size(iconSize))
            if (showLabel) {
                Spacer(Modifier.width(12.dp))
                Text(label, color = tint, fontSize = fontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private data class NavigationDestination(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
private fun AdaptiveWorkspaceNavigation(
    selected: String,
    destinations: List<NavigationDestination>,
    onSelect: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    val posture = rememberFolioWindowPosture()
    val density = LocalDensity.current
    var containerPositionInWindow by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
            val next = coordinates.positionInWindow()
            if (next != containerPositionInWindow) containerPositionInWindow = next
        },
    ) {
        val workspaceMaxWidth = maxWidth
        val workspaceMaxHeight = maxHeight
        // FoldingFeature bounds are window-relative. Convert them into this
        // workspace's local coordinate space after the header and safe-area insets.
        val containerOffsetX = with(density) { containerPositionInWindow.x.toDp() }
        val containerOffsetY = with(density) { containerPositionInWindow.y.toDp() }
        val hingeStart = posture.hingeStartDp.dp - containerOffsetX
        val hingeEnd = posture.hingeEndDp.dp - containerOffsetX
        val hingeTop = posture.hingeTopDp.dp - containerOffsetY
        val hingeBottom = posture.hingeBottomDp.dp - containerOffsetY

        val verticalBook = posture.isSeparating &&
            posture.orientation == androidx.window.layout.FoldingFeature.Orientation.VERTICAL &&
            workspaceMaxWidth >= 600.dp && workspaceMaxHeight >= 520.dp
        val horizontalTabletop = posture.isSeparating &&
            posture.orientation == androidx.window.layout.FoldingFeature.Orientation.HORIZONTAL &&
            workspaceMaxWidth >= 480.dp && workspaceMaxHeight >= 600.dp

        val leftPaneWidth = (hingeStart - 16.dp).coerceAtLeast(0.dp)
        val verticalHingeGutter = (hingeEnd - hingeStart).coerceAtLeast(12.dp)
        val rightPaneWidth = workspaceMaxWidth - hingeEnd - 16.dp

        val upperPaneHeight = (hingeTop - 12.dp).coerceAtLeast(0.dp)
        val horizontalHingeGutter = (hingeBottom - hingeTop).coerceAtLeast(12.dp)
        val lowerPaneHeight = workspaceMaxHeight - hingeBottom - 12.dp

        if (verticalBook && leftPaneWidth >= 160.dp && rightPaneWidth >= 240.dp) {
            // Book posture: navigation occupies the left display and the selected
            // workspace occupies the right display. Neither pane crosses the hinge.
            Row(Modifier.fillMaxSize()) {
                LiquidGlassNavigationSurface(
                    Modifier.width(leftPaneWidth).fillMaxHeight(),
                    PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                ) {
                    Text("FOLIOVAULT", color = DeepBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(12.dp))
                    destinations.forEach { destination ->
                        LiquidGlassNavigationItem(
                            modifier = Modifier.fillMaxWidth(),
                            selected = selected == destination.label,
                            label = destination.label,
                            icon = destination.icon,
                            vertical = false,
                            showLabel = true,
                            fontSize = 13.sp,
                            iconSize = 22.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                            onClick = { onSelect(destination.label) },
                        )
                    }
                }
                Spacer(Modifier.width(verticalHingeGutter))
                Box(Modifier.width(rightPaneWidth.coerceAtLeast(240.dp)).fillMaxHeight()) { content() }
            }
        } else if (horizontalTabletop && upperPaneHeight >= 220.dp && lowerPaneHeight >= 64.dp) {
            // Tabletop posture: keep the active task on the upper display and
            // place role navigation on the lower display, respecting the hinge.
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(upperPaneHeight)) { content() }
                Spacer(Modifier.height(horizontalHingeGutter))
                Box(
                    Modifier.fillMaxWidth().height(lowerPaneHeight),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LiquidGlassNavigationSurface(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        PaddingValues(horizontal = 6.dp, vertical = 3.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            destinations.forEach { destination ->
                                LiquidGlassNavigationItem(
                                    modifier = Modifier.weight(1f),
                                    selected = selected == destination.label,
                                    label = destination.label,
                                    icon = destination.icon,
                                    vertical = true,
                                    showLabel = true,
                                    fontSize = 10.sp,
                                    iconSize = 20.dp,
                                    contentPadding = PaddingValues(vertical = 1.dp),
                                    onClick = { onSelect(destination.label) },
                                )
                            }
                        }
                    }
                }
            }
        } else if (posture.isSeparating && posture.orientation == androidx.window.layout.FoldingFeature.Orientation.HORIZONTAL &&
            lowerPaneHeight >= 220.dp && upperPaneHeight >= 64.dp) {
            // Geometry fallback for unusual tabletop proportions: navigation
            // stays above the hinge and the task stays on the lower display.
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(upperPaneHeight), contentAlignment = Alignment.Center) {
                    LiquidGlassNavigationSurface(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp), PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            destinations.forEach { destination ->
                                LiquidGlassNavigationItem(
                                    modifier = Modifier.weight(1f),
                                    selected = selected == destination.label,
                                    label = destination.label,
                                    icon = destination.icon,
                                    vertical = true,
                                    showLabel = true,
                                    fontSize = 10.sp,
                                    iconSize = 19.dp,
                                    contentPadding = PaddingValues(vertical = 1.dp),
                                    onClick = { onSelect(destination.label) },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(horizontalHingeGutter))
                Box(Modifier.fillMaxWidth().height(lowerPaneHeight)) { content() }
            }
        } else if (workspaceMaxWidth < 600.dp && !posture.isSeparating) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                LiquidGlassNavigationSurface(Modifier.fillMaxWidth(), PaddingValues(horizontal = 6.dp, vertical = 5.dp)) {
                    Row(
                        Modifier.fillMaxWidth().focusGroup(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        destinations.forEach { destination ->
                            LiquidGlassNavigationItem(
                                modifier = Modifier.weight(1f),
                                selected = selected == destination.label,
                                label = destination.label,
                                icon = destination.icon,
                                vertical = true,
                                showLabel = true,
                                fontSize = 10.sp,
                                iconSize = 21.dp,
                                contentPadding = PaddingValues(vertical = 7.dp),
                                onClick = { onSelect(destination.label) },
                            )
                        }
                    }
                }
            }
        } else if (posture.isSeparating) {
            // Never draw interactive content through a separating hinge. When
            // neither segment can host a usable adaptive composition, fail
            // clearly rather than placing controls in an occluded region.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    "Adjust the foldable posture",
                    "The current hinge leaves too little usable space for this workspace. Change the window posture or resize the app to continue.",
                )
            }
        } else {
            Row(Modifier.fillMaxSize()) {
                LiquidGlassNavigationSurface(
                    Modifier.width(if (workspaceMaxWidth < 840.dp) 132.dp else 220.dp).fillMaxHeight(),
                    PaddingValues(10.dp),
                ) {
                    Column(Modifier.focusGroup(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        destinations.forEach { destination ->
                            LiquidGlassNavigationItem(
                                modifier = Modifier.fillMaxWidth(),
                                selected = selected == destination.label,
                                label = destination.label,
                                icon = destination.icon,
                                vertical = false,
                                showLabel = workspaceMaxWidth >= 840.dp,
                                fontSize = 12.sp,
                                iconSize = 20.dp,
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 12.dp),
                                onClick = { onSelect(destination.label) },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Box(Modifier.weight(1f).fillMaxHeight()) { content() }
            }
        }
    }
}
@Composable
private fun OwnerWorkspace(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    tab: String,
    onTab: (String) -> Unit,
    onBack: () -> Unit,
    chatDraft: String,
    onChatDraft: (String) -> Unit,
    enableEntryRefresh: Boolean,
    showAuthorizationReveal: Boolean,
    enableVault3D: Boolean,
) {
    var revealComplete by remember { mutableStateOf(false) }
    LaunchedEffect(state.isAuthenticated) {
        if (!state.isAuthenticated) revealComplete = false
    }
    LaunchedEffect(state.isAuthenticated, tab) {
        if (enableEntryRefresh && state.isAuthenticated) {
            // A restored Owner session must hydrate documents when the Owner workspace is first entered.
            // refreshDocuments also refreshes folders and storage after success, so skip duplicate requests during first hydration.
            if (!state.hasLoadedDocuments && !state.isLoadingDocuments) viewModel.refreshDocuments()
            if (tab == "Overview" || tab == "Activity") viewModel.refreshActivity()
            if (state.hasLoadedDocuments && (tab == "Overview" || tab == "Library")) viewModel.refreshFolders()
            if (state.hasLoadedDocuments && tab == "Overview") viewModel.refreshStorageInventory()
            if (tab == "Messages") {
                viewModel.refreshChatInbox()
                viewModel.refreshChatReports("open")
            }
        }
    }
    if (showAuthorizationReveal && state.isAuthenticated && state.hasLoadedDocuments && state.documentsLoadError == null && !revealComplete) {
        FolioVaultAuthorizedReveal(
            title = "Owner vault",
            subtitle = "Owner authentication and document access verified",
            enableVault3D = enableVault3D,
            onComplete = { revealComplete = true },
        )
    } else {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Ink) }
                Column(Modifier.weight(1f)) {
                    Text("FolioVault", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("OWNER CONSOLE", fontSize = 10.sp, letterSpacing = 2.sp, color = MutedInk)
                }
                IconButton(onClick = {
                    when (tab) {
                        "Messages" -> { viewModel.refreshChatInbox(); viewModel.refreshChatReports("open") }
                        "Activity" -> viewModel.refreshActivity()
                        "Overview" -> { viewModel.refreshDocuments(); viewModel.refreshActivity() }
                        else -> viewModel.refreshDocuments()
                    }
                }) {
                    Icon(Icons.Rounded.Refresh, "Refresh", tint = DeepBlue)
                }
            }
            if (state.isCheckingSession) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Restoring your secure Owner session", color = MutedInk)
                    }
                }
            } else if (!state.isAuthenticated) {
                OwnerSignIn(state, viewModel)
            } else if (!state.hasLoadedDocuments || state.isLoadingDocuments) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Preparing your secure workspace", color = MutedInk)
                    }
                }
            } else if (state.documentsLoadError != null) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    EmptyState("Document access could not be loaded", state.documentsLoadError)
                    TextButton(onClick = viewModel::refreshDocuments) { Text("Retry") }
                }
            } else {
                AdaptiveWorkspaceNavigation(
                    selected = tab,
                    destinations = listOf(
                        NavigationDestination("Overview", Icons.Rounded.Dashboard),
                        NavigationDestination("Library", Icons.Rounded.FolderOpen),
                        NavigationDestination("Activity", Icons.Rounded.Timeline),
                        NavigationDestination("Messages", Icons.Rounded.Chat),
                        NavigationDestination("Security", Icons.Rounded.Shield),
                        NavigationDestination("Profile", Icons.Rounded.Person),
                    ),
                    onSelect = onTab,
                ) {
                    when (tab) {
                        "Overview" -> OwnerOverview(state, viewModel, onTab)
                        "Library" -> OwnerLibrary(state, viewModel)
                        "Activity" -> OwnerActivity(state, viewModel)
                        "Messages" -> OwnerMessages(state, viewModel, chatDraft, onChatDraft)
                        "Security" -> OwnerSecurityScreen(state, viewModel, enableDataRefresh = enableEntryRefresh)
                        else -> OwnerProfileScreen(state = state, onSecurity = { onTab("Security") }, onSignOut = viewModel::signOut)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollableCenteredColumn(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

@Composable
private fun OwnerSignIn(state: OwnerUiState, vm: OwnerViewModel) {
    val context = LocalContext.current
    ScrollableCenteredColumn {
        StableSurface(Modifier.fillMaxWidth()) {
            Text("Owner access", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.semantics { heading() })
            Text("Authenticate to manage your protected library.", color = MutedInk, fontSize = 13.sp)
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = state.passphraseInput,
                onValueChange = vm::updatePassphrase,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Owner passphrase") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.mfaCodeInput,
                onValueChange = vm::updateMfaCode,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Authenticator or recovery code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.signIn() }),
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = vm::signIn, enabled = !state.isBusy && state.passphraseInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                if (state.isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Unlock owner console")
            }

            if (state.mfaEnrollmentRequired) {
                Spacer(Modifier.height(18.dp))
                Text("First-time Owner MFA setup", fontWeight = FontWeight.SemiBold, color = Ink)
                Text("The enrollment key is provisioned separately by the server operator. It is not the Owner passphrase.", color = MutedInk, fontSize = 12.sp)
                OutlinedTextField(
                    value = state.mfaBootstrapSecretInput,
                    onValueChange = vm::updateMfaBootstrapSecret,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Owner MFA enrollment key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Button(
                    onClick = vm::beginMfaEnrollment,
                    enabled = !state.isBusy && state.passphraseInput.length >= 8 && state.mfaBootstrapSecretInput.length >= 32,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Set up authenticator") }
                state.mfaSetupSecret?.let { secret ->
                    Text("Add this secret to an authenticator app:", color = MutedInk, fontSize = 12.sp)
                    Text(secret, color = Ink, fontWeight = FontWeight.SemiBold)
                    Button(
                        onClick = { copyActivationCodeToClipboard(context, secret) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Copy authenticator secret") }
                    Text("Then enter the six-digit code above and confirm setup.", color = MutedInk, fontSize = 12.sp)
                    Button(
                        onClick = vm::confirmMfaEnrollment,
                        enabled = !state.isBusy && state.mfaCodeInput.length == 6 && state.mfaCodeInput.all { it in '0'..'9' },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Confirm MFA setup") }
                }
            }

            if (state.mfaRecoveryCodes.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("One-time recovery codes — save them now", fontWeight = FontWeight.SemiBold, color = Ink)
                Text(state.mfaRecoveryCodes.joinToString(separator = "\n"), color = Ink, fontSize = 12.sp)
                Button(
                    onClick = {
                        copyActivationCodeToClipboard(context, state.mfaRecoveryCodes.joinToString(separator = "\n"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Copy recovery codes") }
                Button(onClick = vm::clearMfaRecoveryCodes, modifier = Modifier.fillMaxWidth()) {
                    Text("I have saved the codes")
                }
            }

            state.errorBanner?.let { InlineNotice(it, true) }
            state.statusBanner?.let { InlineNotice(it, false) }
        }
    }
}

@Composable
private fun OwnerOverview(state: OwnerUiState, vm: OwnerViewModel, onTab: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            StableSurface(Modifier.fillMaxWidth()) {
                Text("Your vault, at a glance", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text("A live view of your protected document activity.", color = MutedInk, fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                val activeGrantCount = state.documents
                    .filter { it.isEnabled }
                    .sumOf { document ->
                        document.boundDevices.count { device ->
                            !device.isRevoked && !device.isDocumentBanned && !device.isGlobalDeviceBanned
                        }
                    }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Documents", if (state.hasLoadedDocuments) state.documents.size.toString() else "—", Modifier.weight(1f))
                    MetricTile("Eligible device grants", if (state.hasLoadedDocuments) activeGrantCount.toString() else "—", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Folders", if (state.folders.isEmpty() && (state.isFoldersBusy || state.foldersLoadError != null)) "—" else state.folders.size.toString(), Modifier.weight(1f))
                    MetricTile("Pending renewals", if (state.renewalRequestsError != null || (state.isActivityBusy && state.renewalRequests.isEmpty())) "—" else state.renewalRequests.count { it.status.equals("pending", true) }.toString(), Modifier.weight(1f))
                }
            }
        }
        item {
            StableSurface(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Storage footprint", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                        Text(state.storageInventory?.let { formatBytes(it.totalBytes) } ?: "Not measured yet", color = MutedInk, fontSize = 13.sp)
                    }
                    Icon(Icons.Rounded.Storage, null, tint = DeepBlue, modifier = Modifier.size(30.dp))
                }
                state.storageInventory?.let {
                    Text("Storage currently used: ${formatBytes(it.totalBytes)}", color = MutedInk, fontSize = 11.sp)
                }
                state.storageInventoryError?.let {
                    Text(it, color = Color(0xFF9B3E38), fontSize = 11.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                state.storageCleanupStatus?.let {
                    Text(
                        it,
                        color = if (it.startsWith("Cleanup retry unavailable:")) Color(0xFF9B3E38) else MutedInk,
                        fontSize = 11.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                TextButton(
                    onClick = vm::refreshStorageInventory,
                    enabled = !state.isStorageInventoryBusy,
                ) {
                    if (state.isStorageInventoryBusy) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Refreshing storage use")
                    } else {
                        Text("Refresh storage use")
                    }
                }
            }
        }
        item {
            OwnerFolderInventory(
                state = state,
                onRefresh = vm::refreshDocuments,
                onManageFolders = { onTab("Library") },
            )
        }
        item {
            StableSurface(Modifier.fillMaxWidth()) {
                Text("Recent documents", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, modifier = Modifier.semantics { heading() })
                when {
                    state.isLoadingDocuments && state.documents.isEmpty() -> LoadingState("Loading protected documents")
                    state.documentsLoadError != null && state.documents.isEmpty() -> InlineNotice(state.documentsLoadError, true)
                    state.documents.isEmpty() -> EmptyState("No protected PDFs yet", "Upload a PDF from the document library and assign it to its intended Recipient.")
                    else -> state.documents.take(4).forEach { DocumentRow(it, onCode = { vm.generateActivationCode(it.documentId) }) }
                }
                TextButton(onClick = { onTab("Library") }) { Text("Open full library") }
            }
        }
        item {
            state.renewalRequestsError?.let { InlineNotice("Renewal information unavailable: $it", true) }
            state.activityNotificationsError?.let { InlineNotice("Activity notifications unavailable: $it", true) }
            state.errorBanner?.let { InlineNotice(it, true) }
            state.statusBanner?.let { InlineNotice(it, false) }
        }
    }
}

@Composable
private fun OwnerFolderInventory(
    state: OwnerUiState,
    onRefresh: () -> Unit,
    onManageFolders: () -> Unit,
) {
    StableSurface(Modifier.fillMaxWidth(), PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Folder inventory", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, modifier = Modifier.semantics { heading() })
                Text("Each PDF remains separately assigned to its intended Recipient.", color = MutedInk, fontSize = 12.sp)
            }
            TextButton(onClick = onRefresh, enabled = !state.isFoldersBusy && !state.isBusy) {
                if (state.isFoldersBusy) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                else Icon(Icons.Rounded.Refresh, "Refresh folder inventory")
            }
        }
        when {
            state.folders.isEmpty() && state.isFoldersBusy -> LoadingState("Loading folder inventory")
            state.folders.isEmpty() && state.foldersLoadError != null -> InlineNotice(state.foldersLoadError, true)
            state.folders.isEmpty() -> EmptyState("No folders yet", "Create a folder in the document library to organize separately assigned PDFs.")
            else -> {
                state.foldersLoadError?.let { InlineNotice("Folder refresh failed. Showing the last available folder inventory. $it", true) }
                state.folders.forEach { folder ->
                    Column(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(folder.name, color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                                Text("${folder.documentCount} PDFs · Updated ${folder.updatedAt}", color = MutedInk, fontSize = 12.sp)
                            }
                            Icon(Icons.Rounded.Folder, null, tint = DeepBlue)
                        }
                        if (folder.documents.isEmpty()) {
                            Text(
                                if (folder.documentCount == 0) "No PDFs in this folder yet."
                                else "The server reports PDFs in this folder, but no document detail rows were returned.",
                                color = MutedInk,
                                fontSize = 11.sp,
                            )
                        } else {
                            folder.documents.forEach { document ->
                                val ownerRecord = state.documents.firstOrNull { it.documentId == document.documentId }
                                val activeDevices = ownerRecord?.boundDevices.orEmpty().filter {
                                    document.isEnabled && !it.isRevoked && !it.isDocumentBanned && !it.isGlobalDeviceBanned
                                }
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, null, tint = DeepBlue, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(document.title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                        Text("Recipient: ${document.recipientLabel}", color = MutedInk, fontSize = 12.sp)
                                        Text(
                                            if (document.isEnabled) "PDF access enabled" else "PDF access disabled",
                                            color = if (document.isEnabled) Color(0xFF367C69) else Color(0xFF9B5D52),
                                            fontSize = 12.sp,
                                        )
                                        Text(
                                            "Non-revoked device records (server count): ${document.activeDeviceCount}",
                                            color = MutedInk,
                                            fontSize = 12.sp,
                                        )
                                        if (activeDevices.isNotEmpty()) {
                                            Text(
                                                "Not revoked or banned: " + activeDevices.joinToString { it.deviceLabel },
                                                color = MutedInk,
                                                fontSize = 12.sp,
                                            )
                                        } else if (ownerRecord == null) {
                                            Text("Current device restrictions are unavailable until document details refresh.", color = MutedInk, fontSize = 10.sp)
                                        } else {
                                            Text("No device grant is currently enabled and free of recorded revocation/ban flags.", color = MutedInk, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (folder != state.folders.last()) Divider(color = Color(0x5582A9B8))
                }
            }
        }
        TextButton(onClick = onManageFolders, modifier = Modifier.fillMaxWidth()) {
            Text("Manage folders and PDFs")
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x77FFFFFF)).padding(12.dp)) {
        Text(value, color = DeepBlue, fontWeight = FontWeight.Bold, fontSize = 23.sp)
        Text(label, color = MutedInk, fontSize = 10.sp)
    }
}

@Composable
private fun OwnerLibrary(state: OwnerUiState, vm: OwnerViewModel) {
    val context = LocalContext.current
    var recipientLabel by remember { mutableStateOf("") }
    var ownerNote by remember { mutableStateOf("") }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var folderMenuOpen by remember { mutableStateOf(false) }
    var pickerError by remember { mutableStateOf<String?>(null) }
    var showFolderManager by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var renameFolderId by remember { mutableStateOf<String?>(null) }
    var renameFolderName by remember { mutableStateOf("") }
    var deleteFolderId by remember { mutableStateOf<String?>(null) }
    var deleteDocumentId by remember { mutableStateOf<String?>(null) }
    var expandedDocumentId by remember { mutableStateOf<String?>(null) }
    var documentFolderMenuId by remember { mutableStateOf<String?>(null) }
    var copyCodeStatus by remember { mutableStateOf<String?>(null) }
    val ownerNoteFocusRequester = remember { FocusRequester() }

    val resolver = context.applicationContext.contentResolver
    val uploadScope = rememberCoroutineScope()
    var isInspectingPdfs by remember { mutableStateOf(false) }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val failedFileName = state.uploadFailedFileName
            if (failedFileName != null && uris.size != 1) {
                pickerError = "Select only $failedFileName again. Previously uploaded PDFs remain saved."
            } else if (recipientLabel.isBlank()) {
                pickerError = "Enter the intended Recipient name before selecting PDFs."
            } else {
                uploadScope.launch {
                    isInspectingPdfs = true
                    pickerError = null
                    try {
                        val sources = withContext(Dispatchers.IO) {
                            uris.map { uri ->
                                val metadata = resolver.query(
                                    uri,
                                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                                    null,
                                    null,
                                    null,
                                )?.use { cursor ->
                                    if (cursor.moveToFirst()) {
                                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                                        (if (nameIndex >= 0) cursor.getString(nameIndex) else null) to
                                            (if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else -1L)
                                    } else null
                                }
                                val fileName = metadata?.first?.takeIf { it.isNotBlank() } ?: "selected-document"
                                val mimeType = resolver.getType(uri)
                                if (mimeType != null && !mimeType.equals("application/pdf", ignoreCase = true)) {
                                    throw IllegalArgumentException("$fileName is not a PDF.")
                                }
                                if (!fileName.endsWith(".pdf", ignoreCase = true) && mimeType == null) {
                                    throw IllegalArgumentException("$fileName could not be verified as a PDF.")
                                }
                                val declaredSize = metadata?.second?.takeIf { it > 0L } ?: run {
                                    val stream = resolver.openInputStream(uri)
                                        ?: throw IllegalStateException("Could not inspect $fileName.")
                                    stream.use { input ->
                                        val buffer = ByteArray(8192)
                                        var total = 0L
                                        try {
                                            while (true) {
                                                val count = input.read(buffer)
                                                if (count < 0) break
                                                total += count
                                                if (total > 20L * 1024L * 1024L) {
                                                    throw IllegalArgumentException("$fileName exceeds the 20 MiB per-file limit.")
                                                }
                                            }
                                        } finally {
                                            buffer.fill(0)
                                        }
                                        total
                                    }
                                }
                                if (declaredSize <= 0L) {
                                    throw IllegalArgumentException("Could not determine the size of $fileName.")
                                }
                                if (declaredSize > 20L * 1024L * 1024L) {
                                    throw IllegalArgumentException("$fileName exceeds the 20 MiB per-file limit.")
                                }
                                OwnerPdfUploadSource(
                                    sourceIdentity = uri.toString(),
                                    fileName = fileName,
                                    title = fileName.substringBeforeLast('.', fileName).ifBlank { "Protected document" },
                                    sizeBytes = declaredSize,
                                    readBytes = {
                                        val input = resolver.openInputStream(uri)
                                            ?: throw IllegalStateException("Could not read $fileName.")
                                        input.use { stream ->
                                            val bytes = ByteArray(declaredSize.toInt())
                                            var offset = 0
                                            try {
                                                while (offset < bytes.size) {
                                                    val count = stream.read(bytes, offset, bytes.size - offset)
                                                    if (count < 0) break
                                                    if (count == 0) {
                                                        val single = stream.read()
                                                        if (single < 0) break
                                                        bytes[offset++] = single.toByte()
                                                    } else {
                                                        offset += count
                                                    }
                                                }
                                                if (offset != bytes.size) {
                                                    throw IllegalStateException("$fileName changed size before upload.")
                                                }
                                                if (stream.read() != -1) {
                                                    throw IllegalStateException("$fileName exceeds the declared upload size.")
                                                }
                                                bytes
                                            } catch (error: Exception) {
                                                bytes.fill(0)
                                                throw error
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        if (failedFileName != null &&
                            !sources.single().fileName.equals(failedFileName, ignoreCase = true)
                        ) {
                            throw IllegalArgumentException("Select $failedFileName again. The other PDFs were already uploaded.")
                        }
                        val accepted = vm.uploadPdfBatch(
                            files = sources,
                            recipientLabel = recipientLabel.trim(),
                            ownerNote = ownerNote.trim(),
                            folderId = selectedFolderId,
                        )
                        pickerError = if (accepted) null else "The selected PDF batch was not accepted. Review the server message."
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        pickerError = error.message ?: "The selected PDFs could not be prepared for upload."
                    } finally {
                        isInspectingPdfs = false
                    }
                }
            }
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            StableSurface(Modifier.fillMaxWidth()) {
                Text("Document library", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.semantics { heading() })
                Text("Assign each protected PDF to its intended Recipient.", color = MutedInk, fontSize = 12.sp)
                OutlinedTextField(
                    value = recipientLabel,
                    onValueChange = { recipientLabel = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Recipient name / label") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { ownerNoteFocusRequester.requestFocus() },
                    ),
                )
                OutlinedTextField(
                    value = ownerNote,
                    onValueChange = { ownerNote = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(ownerNoteFocusRequester),
                    label = { Text("Private note (optional)") },
                    minLines = 2,
                )
                Box {
                    OutlinedButton(onClick = { folderMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(state.folders.firstOrNull { it.folderId == selectedFolderId }?.name ?: "No folder (optional)")
                        Icon(Icons.Rounded.ExpandMore, null)
                    }
                    DropdownMenu(expanded = folderMenuOpen, onDismissRequest = { folderMenuOpen = false }) {
                        DropdownMenuItem(text = { Text("No folder") }, onClick = { selectedFolderId = null; folderMenuOpen = false })
                        state.folders.forEach { folder ->
                            DropdownMenuItem(text = { Text(folder.name) }, onClick = { selectedFolderId = folder.folderId; folderMenuOpen = false })
                        }
                    }
                }
                Button(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    enabled = recipientLabel.isNotBlank() && !state.isBusy && !isInspectingPdfs,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.UploadFile, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isInspectingPdfs) "Checking selected PDFs…" else if (state.uploadFailedFileName != null) "Select failed PDF again" else "Choose PDFs and upload")
                }
                Text("PDF only · each file up to 20 MiB · selected files upload separately to this Recipient", color = MutedInk, fontSize = 10.sp)
                if (state.uploadProgressPercent != null || state.uploadOverallProgressPercent != null) {
                    Text(
                        state.uploadStage ?: "Uploading",
                        color = DeepBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    state.uploadProgressPercent?.let { Text("Current file: $it%", color = MutedInk, fontSize = 11.sp) }
                    state.uploadOverallProgressPercent?.let { Text("Batch: $it%", color = MutedInk, fontSize = 11.sp) }
                    state.uploadCurrentFileName?.let { Text(it, color = MutedInk, fontSize = 10.sp) }
                    if (state.uploadTotalFiles > 0 && state.uploadFailedFileName == null) {
                        Text("Completed ${state.uploadCompletedFiles} of ${state.uploadTotalFiles} PDFs", color = MutedInk, fontSize = 10.sp)
                    }
                    state.uploadFailedFileName?.let {
                        Text(
                            "${state.uploadCompletedFiles} of ${state.uploadTotalFiles} PDFs uploaded. Select $it again; completed PDFs remain saved.",
                            color = Color(0xFF9B3E38),
                            fontSize = 11.sp,
                        )
                    }
                    if (!state.isBusy && state.uploadTotalFiles > 0) {
                        TextButton(onClick = vm::clearUploadBatchResult) { Text("Clear upload summary") }
                    }
                }
                pickerError?.let { InlineNotice(it, true) }
                state.errorBanner?.let { InlineNotice(it, true) }
                state.statusBanner?.let { InlineNotice(it, false) }
                state.chatError?.let { InlineNotice(it, true) }
                state.chatStatus?.let { InlineNotice(it, false) }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                    if (stackActions) {
                        Column(Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = vm::refreshDocuments, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Refresh, null); Text("Refresh") }
                            OutlinedButton(onClick = vm::refreshFolders, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Folder, null); Text("Folders") }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = vm::refreshDocuments) { Icon(Icons.Rounded.Refresh, null); Text("Refresh") }
                            OutlinedButton(onClick = vm::refreshFolders) { Icon(Icons.Rounded.Folder, null); Text("Folders") }
                        }
                    }
                }
            }
        }
        item {
            StableSurface(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Folder management", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                        Text("${state.folders.size} folders · documents remain individually assigned to recipients", color = MutedInk, fontSize = 11.sp)
                    }
                    TextButton(onClick = { showFolderManager = !showFolderManager }) { Text(if (showFolderManager) "Hide" else "Manage") }
                }
                if (showFolderManager) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("New folder name") },
                        enabled = !state.isFoldersBusy && !state.isBusy,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (newFolderName.isNotBlank() && !state.isFoldersBusy && !state.isBusy) {
                                vm.createFolder(newFolderName.trim())
                                newFolderName = ""
                            }
                        }),
                    )
                    Button(
                        onClick = { vm.createFolder(newFolderName.trim()); newFolderName = "" },
                        enabled = newFolderName.isNotBlank() && !state.isFoldersBusy && !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Create folder") }
                    if (state.isFoldersBusy && state.folders.isEmpty()) LoadingState("Loading folders")
                    state.foldersLoadError?.let { InlineNotice(it, true) }
                    if (!state.isFoldersBusy && state.folders.isEmpty() && state.foldersLoadError == null) EmptyState("No folders yet", "Create a folder to organize protected PDFs.")
                    state.folders.forEach { folder ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(folder.name, color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                                        Text("${folder.documentCount} documents · updated ${folder.updatedAt}", color = MutedInk, fontSize = 10.sp)
                                    }
                                    if (stackActions) {
                                        Column(Modifier.fillMaxWidth()) {
                                            TextButton(onClick = { vm.issueFolderActivationCodes(folder.folderId) }, enabled = !state.isFoldersBusy && !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Issue codes") }
                                            TextButton(onClick = { renameFolderId = folder.folderId; renameFolderName = folder.name }, enabled = !state.isFoldersBusy && !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Rename") }
                                            TextButton(onClick = { deleteFolderId = folder.folderId }, enabled = !state.isFoldersBusy && !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Delete") }
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(onClick = { vm.issueFolderActivationCodes(folder.folderId) }, enabled = !state.isFoldersBusy && !state.isBusy) { Text("Issue codes") }
                                            TextButton(onClick = { renameFolderId = folder.folderId; renameFolderName = folder.name }, enabled = !state.isFoldersBusy && !state.isBusy) { Text("Rename") }
                                            TextButton(onClick = { deleteFolderId = folder.folderId }, enabled = !state.isFoldersBusy && !state.isBusy) { Text("Delete") }
                                        }
                                    }
                                }
                            }
                            if (renameFolderId == folder.folderId) {
                                OutlinedTextField(
                                    value = renameFolderName,
                                    onValueChange = { renameFolderName = it },
                                    label = { Text("Folder name") },
                                    enabled = !state.isFoldersBusy && !state.isBusy,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = {
                                        if (renameFolderName.isNotBlank() && !state.isFoldersBusy && !state.isBusy) {
                                            vm.renameFolder(folder.folderId, renameFolderName.trim())
                                            renameFolderId = null
                                        }
                                    }),
                                )
                                Row {
                                    TextButton(onClick = { vm.renameFolder(folder.folderId, renameFolderName.trim()); renameFolderId = null }, enabled = renameFolderName.isNotBlank() && !state.isFoldersBusy && !state.isBusy) { Text("Save") }
                                    TextButton(onClick = { renameFolderId = null }) { Text("Cancel") }
                                }
                            }
                        }
                        Divider(color = Color(0x5582A9B8))
                    }
                    state.latestFolderAssignment?.let { assignment ->
                        Text("Activation codes · ${assignment.folderName}", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Recipient: ${assignment.recipientLabel}", color = MutedInk, fontSize = 11.sp)
                        assignment.codes.forEach { code ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(code.documentTitle, color = Ink, fontSize = 12.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(code.activationCode, color = DeepBlue, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                                    IconButton(onClick = {
                                        copyCodeStatus = if (copyActivationCodeToClipboard(context, code.activationCode)) "Activation code copied to clipboard." else "Could not copy the activation code. Try again."
                                    }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy activation code", tint = DeepBlue) }
                                }
                                Text("Expires: ${code.expiresAt}", color = MutedInk, fontSize = 10.sp)
                            }
                        }
                        TextButton(onClick = { copyCodeStatus = null; vm.dismissFolderAssignment() }) { Text("Hide activation codes") }
                    }
                }
            }
        }
        if (state.isLoadingDocuments && state.documents.isEmpty()) item { LoadingState("Loading protected PDFs") }
        if (state.documentsLoadError != null) item { InlineNotice(state.documentsLoadError, true) }
        if (!state.isLoadingDocuments && state.documents.isEmpty() && state.documentsLoadError == null) {
            item { EmptyState("No protected PDFs yet", "Choose one or more PDFs above to create separate Recipient grants.") }
        }
        items(state.documents, key = { it.documentId }) { doc ->
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(15.dp)) {
                DocumentRow(doc, onCode = { vm.generateActivationCode(doc.documentId) })
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                    if (stackActions) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (doc.isEnabled) "Access enabled" else "Access paused", color = MutedInk, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = doc.isEnabled,
                                    onCheckedChange = { vm.toggleDocumentEnabled(doc.documentId, it) },
                                    enabled = !state.isBusy && !state.isFoldersBusy,
                                    modifier = Modifier.semantics {
                                        contentDescription = "Access enabled for ${doc.title}"
                                        stateDescription = if (doc.isEnabled) "Enabled" else "Disabled"
                                    },
                                )
                            }
                            TextButton(onClick = { vm.generateActivationCode(doc.documentId) }, enabled = !state.isBusy && !state.isFoldersBusy, modifier = Modifier.fillMaxWidth()) { Text("New code") }
                            TextButton(onClick = { expandedDocumentId = if (expandedDocumentId == doc.documentId) null else doc.documentId }, modifier = Modifier.fillMaxWidth()) { Text(if (expandedDocumentId == doc.documentId) "Less" else "Details") }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (doc.isEnabled) "Access enabled" else "Access paused", color = MutedInk, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Switch(
                                checked = doc.isEnabled,
                                onCheckedChange = { vm.toggleDocumentEnabled(doc.documentId, it) },
                                enabled = !state.isBusy && !state.isFoldersBusy,
                                modifier = Modifier.semantics {
                                    contentDescription = "Access enabled for ${doc.title}"
                                    stateDescription = if (doc.isEnabled) "Enabled" else "Disabled"
                                },
                            )
                            TextButton(onClick = { vm.generateActivationCode(doc.documentId) }, enabled = !state.isBusy && !state.isFoldersBusy) { Text("New code") }
                            TextButton(onClick = { expandedDocumentId = if (expandedDocumentId == doc.documentId) null else doc.documentId }) { Text(if (expandedDocumentId == doc.documentId) "Less" else "Details") }
                        }
                    }
                }
                if (expandedDocumentId == doc.documentId) {
                    Divider(color = Color(0x5582A9B8))
                    Text("Recipient: " + doc.recipientLabel, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Pages: " + doc.pageCount + " · Size: " + String.format("%.2f MiB", doc.fileSizeBytes / (1024f * 1024f)), color = MutedInk, fontSize = 11.sp)
                    Text("Created: " + doc.createdAt, color = MutedInk, fontSize = 10.sp)
                    Text("Owner note: " + doc.ownerNote.ifBlank { "No note" }, color = MutedInk, fontSize = 11.sp)
                    Text("Folder: " + (doc.folderName ?: "Unfiled"), color = MutedInk, fontSize = 11.sp)
                    Box {
                        OutlinedButton(onClick = { documentFolderMenuId = doc.documentId }, modifier = Modifier.fillMaxWidth(), enabled = !state.isFoldersBusy && !state.isBusy) {
                            Text("Move to folder")
                            Icon(Icons.Rounded.ExpandMore, null)
                        }
                        DropdownMenu(expanded = documentFolderMenuId == doc.documentId, onDismissRequest = { documentFolderMenuId = null }) {
                            DropdownMenuItem(text = { Text("Unfiled") }, enabled = !state.isFoldersBusy && !state.isBusy, onClick = { vm.moveDocumentToFolder(doc.documentId, null); documentFolderMenuId = null })
                            state.folders.forEach { folder ->
                                DropdownMenuItem(text = { Text(folder.name) }, enabled = !state.isFoldersBusy && !state.isBusy, onClick = { vm.moveDocumentToFolder(doc.documentId, folder.folderId); documentFolderMenuId = null })
                            }
                        }
                    }
                    doc.latestActivation?.let { activation ->
                        Text(
                            when {
                                activation.isInvalidated -> "Latest activation: invalidated"
                                activation.isConsumed -> "Latest activation: consumed"
                                else -> "Latest activation: unused"
                            },
                            color = MutedInk,
                            fontSize = 11.sp,
                        )
                        Text("Activation reference: " + activation.activationRef, color = MutedInk, fontSize = 10.sp)
                        Text("Expires: " + activation.expiresAt, color = MutedInk, fontSize = 10.sp)
                    }
                    if (doc.boundDevices.isNotEmpty()) {
                        Text("Bound devices", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        doc.boundDevices.forEach { device ->
                            Column(Modifier.fillMaxWidth()) {
                                Text(device.deviceLabel + " · " + device.keySecurityLevel + " · " + if (device.isRevoked) "Revoked" else "Active", color = MutedInk, fontSize = 10.sp)
                            }
                        }
                    }
                    TextButton(onClick = { deleteDocumentId = doc.documentId }, enabled = !state.isBusy) { Text("Delete PDF and revoke access") }
                }
            }
        }
        state.latestGeneratedCode?.let { code ->
            item {
                StableSurface(Modifier.fillMaxWidth()) {
                    Text("One-time activation code", color = Ink, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(code.activationCode, color = DeepBlue, fontSize = FolioVaultTokens.Type.pageTitle, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            copyCodeStatus = if (copyActivationCodeToClipboard(context, code.activationCode)) "Activation code copied to clipboard." else "Could not copy the activation code. Try again."
                        }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy activation code", tint = DeepBlue) }
                    }
                    Text("Expires: ${code.expiresAt}", color = MutedInk, fontSize = 11.sp)
                    TextButton(onClick = { copyCodeStatus = null; vm.dismissGeneratedCode() }) { Text("Close code") }
                }
            }
        }
        copyCodeStatus?.let { status ->
            item {
                Text(
                    status,
                    color = if (status.startsWith("Could not")) Color(0xFF9B3E38) else Color(0xFF286A5A),
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
    deleteDocumentId?.let { documentId ->
        val doc = state.documents.firstOrNull { it.documentId == documentId }
        AlertDialog(
            onDismissRequest = { deleteDocumentId = null },
            title = { Text("Delete this protected PDF?", modifier = Modifier.semantics { heading() }) },
            text = { Text("This deletes the PDF and prepared server copies and revokes Recipient access. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteDocument(documentId); deleteDocumentId = null }, enabled = !state.isBusy) { Text("Delete PDF") }
            },
            dismissButton = { TextButton(onClick = { deleteDocumentId = null }) { Text("Cancel") } },
        )
    }
    deleteFolderId?.let { folderId ->
        val folder = state.folders.firstOrNull { it.folderId == folderId }
        AlertDialog(
            onDismissRequest = { deleteFolderId = null },
            title = { Text("Delete folder?", modifier = Modifier.semantics { heading() }) },
            text = { Text("The folder will be removed. Protected documents themselves are not deleted.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteFolder(folderId); deleteFolderId = null }, enabled = !state.isBusy && !state.isFoldersBusy) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteFolderId = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DocumentRow(doc: OwnerDocumentItemDto, onCode: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0x3379AABD)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PictureAsPdf, null, tint = DeepBlue)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(doc.title, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${doc.recipientLabel} · ${doc.pageCount} pages", color = MutedInk, fontSize = 11.sp)
            Text(if (doc.isEnabled) "Protected and enabled" else "Disabled", color = if (doc.isEnabled) Color(0xFF367C69) else Color(0xFF9B5D52), fontSize = 10.sp)
        }
        IconButton(onClick = onCode) { Icon(Icons.Rounded.Key, "Generate activation code", tint = DeepBlue) }
    }
}

@Composable
private fun OwnerActivity(state: OwnerUiState, vm: OwnerViewModel) {
    var pendingDecision by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var pendingDescription by remember { mutableStateOf("") }
    var confirmAuditClear by remember { mutableStateOf(false) }
    var confirmAccessHistoryClear by remember { mutableStateOf(false) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            StableSurface(Modifier.fillMaxWidth()) {
                Text("Activity & renewals", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text("Review access-renewal requests and notification history.", color = MutedInk, fontSize = 12.sp)
                TextButton(onClick = vm::refreshActivity, enabled = !state.isActivityBusy) { Text("Refresh activity") }
            }
        }
        if (state.renewalRequests.isNotEmpty()) {
            item { Text("Renewal requests", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() }) }
            items(state.renewalRequests, key = { it.id }) { req ->
                StableSurface(Modifier.fillMaxWidth(), PaddingValues(16.dp)) {
                    Text(req.documentTitle, color = Ink, fontWeight = FontWeight.SemiBold)
                    Text(req.recipientLabel + " · " + req.deviceLabel, color = MutedInk, fontSize = 12.sp)
                    Text("Requested: " + req.requestedAt, color = MutedInk, fontSize = 10.sp)
                    Text("Decision deadline: " + req.decisionDeadline, color = MutedInk, fontSize = 10.sp)
                    val renewalStatusLabel = when (req.status.lowercase()) {
                        "pending" -> "Pending Owner decision"
                        "approved" -> "Approved"
                        "denied" -> "Declined by Owner"
                        "expired" -> "Expired before Owner decision"
                        "cancelled" -> "Cancelled because the device was globally blocked"
                        else -> req.status
                    }
                    Text(
                        "Status: " + renewalStatusLabel,
                        color = if (req.status.equals("pending", true)) DeepBlue else MutedInk,
                        fontSize = 11.sp,
                        modifier = Modifier.semantics { stateDescription = renewalStatusLabel },
                    )
                    if (req.status.equals("pending", true)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { pendingDescription = req.documentTitle + " for " + req.recipientLabel; pendingDecision = req.id to true },
                                enabled = !state.isActivityBusy,
                                modifier = Modifier.weight(1f),
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { pendingDescription = req.documentTitle + " for " + req.recipientLabel; pendingDecision = req.id to false },
                                enabled = !state.isActivityBusy,
                                modifier = Modifier.weight(1f),
                            ) { Text("Decline") }
                        }
                    }
                }
            }
        } else if (state.isActivityBusy) {
            item { LoadingState("Loading renewal requests") }
        } else if (state.renewalRequestsError == null) {
            item { EmptyState("No renewal requests", "There are no renewal requests in the returned activity data.") }
        }
        if (state.activityNotifications.isNotEmpty()) item { Text("Notifications", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() }) }
        else if (state.isActivityBusy) item { LoadingState("Loading notifications") }
        else if (state.activityNotificationsError == null) item { EmptyState("No notifications yet", "Owner activity notifications will appear here when available.") }
        items(state.activityNotifications, key = { it.id }) { note ->
            val linkedRequest = state.renewalRequests.firstOrNull { it.id == note.relatedId }
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(14.dp)) {
                Text(note.title, color = Ink, fontWeight = FontWeight.SemiBold)
                Text(note.body, color = MutedInk, fontSize = 12.sp)
                Text(note.createdAt, color = MutedInk, fontSize = 10.sp)
                if (note.notificationType == "RENEWAL_REQUESTED") {
                    TextButton(
                        onClick = {
                            val request = linkedRequest
                            if (request != null && request.status.equals("pending", ignoreCase = true)) {
                                pendingDescription = request.documentTitle + " for " + request.recipientLabel
                                pendingDecision = request.id to true
                            } else {
                                vm.refreshActivity()
                            }
                        },
                        enabled = !state.isActivityBusy,
                    ) { Text(if (linkedRequest?.status.equals("pending", true)) "Review renewal request" else "Refresh request status") }
                }
                if (!note.isRead) TextButton(onClick = { vm.markActivityNotificationRead(note.id) }, enabled = !state.isActivityBusy) { Text("Mark as read") }
            }
        }
        item {
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(14.dp)) {
                Text("Security audit history", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text("Owner-attributed security and policy changes.", color = MutedInk, fontSize = 12.sp)
                TextButton(
                    onClick = { confirmAuditClear = true },
                    enabled = !state.isActivityBusy && state.securityAuditEvents.isNotEmpty(),
                ) { Text("Clear history") }
            }
        }
        if (state.securityAuditEvents.isEmpty() && state.isActivityBusy) {
            item { LoadingState("Loading security history") }
        } else if (state.securityAuditEvents.isEmpty() && state.auditHistoryError == null) {
            item { EmptyState("No security history", "Owner security and access events will appear here.") }
        }
        items(state.securityAuditEvents, key = { "audit-" + it.id }) { event ->
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(12.dp)) {
                Text(event.eventType.replace('_', ' '), color = Ink, fontWeight = FontWeight.SemiBold)
                Text(event.reason, color = MutedInk, fontSize = 12.sp)
                Text(event.subjectType + " · " + event.subjectId, color = MutedInk, fontSize = 10.sp)
                Text(event.createdAt, color = MutedInk, fontSize = 10.sp)
            }
        }
        item {
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(14.dp)) {
                Text("PDF access history", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text(
                    "Recipient device activation and successful document opens. Clearing these records does not revoke access.",
                    color = MutedInk,
                    fontSize = 12.sp,
                )
                TextButton(
                    onClick = { confirmAccessHistoryClear = true },
                    enabled = !state.isActivityBusy && !state.accessHistory?.events.isNullOrEmpty(),
                ) { Text("Clear access history") }
            }
        }
        if (state.accessHistory == null && state.isActivityBusy) {
            item { LoadingState("Loading PDF access history") }
        } else if (state.accessHistory?.events.isNullOrEmpty() && state.accessHistoryError == null) {
            item { EmptyState("No PDF access history", "Successful Recipient activations and document opens will appear here.") }
        }
        items(state.accessHistory?.events.orEmpty(), key = { "access-" + it.eventId }) { event ->
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(12.dp)) {
                Text(event.eventType.replace('_', ' '), color = Ink, fontWeight = FontWeight.SemiBold)
                Text(event.documentTitle, color = Ink, fontSize = 13.sp)
                event.recipientLabel?.let { Text("Recipient: " + it, color = MutedInk, fontSize = 11.sp) }
                event.deviceLabel?.let { Text("Device: " + it, color = MutedInk, fontSize = 11.sp) }
                event.activationRef?.let { Text("Activation: " + it, color = MutedInk, fontSize = 10.sp) }
                Text(event.createdAt, color = MutedInk, fontSize = 10.sp)
            }
        }
        state.accessHistory?.let { history ->
            if (history.events.size < history.totalCount) {
                item {
                    TextButton(
                        onClick = vm::loadMoreAccessHistory,
                        enabled = !state.isActivityBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Load more PDF access history (" + (history.totalCount - history.events.size) + " remaining)")
                    }
                }
            }
        }
        state.accessHistoryError?.let { item { InlineNotice(it, true) } }
        state.auditHistoryError?.let { item { InlineNotice(it, true) } }
        state.renewalRequestsError?.let { item { InlineNotice(it, true) } }
        state.activityNotificationsError?.let { item { InlineNotice(it, true) } }
        state.errorBanner?.let { item { InlineNotice(it, true) } }
        state.statusBanner?.let { item { InlineNotice(it, false) } }
    }
    if (confirmAccessHistoryClear) {
        AlertDialog(
            onDismissRequest = { if (!state.isActivityBusy) confirmAccessHistoryClear = false },
            title = { Text("Clear PDF access history?", modifier = Modifier.semantics { heading() }) },
            text = { Text("Only historical activation/open records will be deleted. Documents, activation codes, active device grants, bans and Owner sessions will remain unchanged.") },
            confirmButton = {
                TextButton(
                    onClick = { vm.clearAccessHistory(); confirmAccessHistoryClear = false },
                    enabled = !state.isActivityBusy,
                ) { Text("Clear access history") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAccessHistoryClear = false }, enabled = !state.isActivityBusy) { Text("Cancel") }
            },
        )
    }
    if (confirmAuditClear) {
        AlertDialog(
            onDismissRequest = { if (!state.isActivityBusy) confirmAuditClear = false },
            title = { Text("Clear security history?", modifier = Modifier.semantics { heading() }) },
            text = { Text("Previous audit records will be removed. Documents, access grants, bans and Owner sessions will not change. A new clear-action record will remain.") },
            confirmButton = {
                TextButton(
                    onClick = { vm.clearAuditHistory(); confirmAuditClear = false },
                    enabled = !state.isActivityBusy,
                ) { Text("Clear history") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAuditClear = false }, enabled = !state.isActivityBusy) { Text("Cancel") }
            },
        )
    }
    pendingDecision?.let { decision ->
        AlertDialog(
            onDismissRequest = { if (!state.isActivityBusy) pendingDecision = null },
            title = { Text(if (decision.second) "Approve renewal?" else "Decline renewal?", modifier = Modifier.semantics { heading() }) },
            text = { Text((if (decision.second) "Approve continued access to " else "Decline continued access to ") + pendingDescription + "?") },
            confirmButton = {
                TextButton(onClick = { vm.decideRenewal(decision.first, decision.second); pendingDecision = null }, enabled = !state.isActivityBusy) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { pendingDecision = null }, enabled = !state.isActivityBusy) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MessengerMessageBubble(
    senderLabel: String,
    senderRole: String,
    currentRole: String,
    createdAt: String,
    body: String,
    moderationStatus: String,
    isSeen: Boolean,
    onReport: (() -> Unit)? = null,
    reportEnabled: Boolean = true,
) {
    val isOwnMessage = senderRole.equals(currentRole, ignoreCase = true)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOwnMessage) Arrangement.End else Arrangement.Start,
    ) {
        Column(modifier = Modifier.fillMaxWidth(0.88f).widthIn(max = 560.dp)) {
            StableSurface(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (isOwnMessage) "You" else senderLabel,
                        color = DeepBlue,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        createdAt,
                        color = MutedInk,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(body, color = Ink, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        moderationStatus,
                        color = MutedInk,
                        fontSize = 9.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSeen) Text("Seen", color = DeepBlue, fontSize = 9.sp)
                }
            }
            onReport?.let { reportAction ->
                TextButton(
                    onClick = reportAction,
                    enabled = reportEnabled,
                    modifier = Modifier.align(if (isOwnMessage) Alignment.End else Alignment.Start),
                ) {
                    Text("Report message")
                }
            }
        }
    }
}

@Composable
private fun OwnerMessages(state: OwnerUiState, vm: OwnerViewModel, draft: String, onDraft: (String) -> Unit) {
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val messageListState = rememberLazyListState()
    var reportNote by remember { mutableStateOf("") }
    var selectedReport by remember { mutableStateOf<String?>(null) }
    var reportDecision by remember { mutableStateOf("dismiss") }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val messagesMaxWidth = maxWidth
        val messagesMaxHeight = maxHeight
      Column(Modifier.fillMaxSize()) {
        LiquidGlassNavigationSurface(Modifier.fillMaxWidth(), PaddingValues(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Secure messages", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                    Text("Grant-scoped conversations and moderation.", color = MutedInk, fontSize = 11.sp)
                }
                IconButton(onClick = vm::refreshChatInbox) { Icon(Icons.Rounded.Refresh, "Refresh inbox") }
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                if (stackActions) {
                    Column(Modifier.fillMaxWidth()) {
                        TextButton(onClick = { vm.refreshChatReports("open") }, enabled = !state.isChatReportsBusy, modifier = Modifier.fillMaxWidth()) { Text("Open reports (${state.chatReports.size})") }
                        TextButton(onClick = vm::clearSelectedChat, modifier = Modifier.fillMaxWidth()) { Text("Back to inbox") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { vm.refreshChatReports("open") }, enabled = !state.isChatReportsBusy) { Text("Open reports (${state.chatReports.size})") }
                        TextButton(onClick = vm::clearSelectedChat) { Text("Back to inbox") }
                    }
                }
            }
        }

        if (state.selectedChatTimeline == null) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                if (state.chatReports.isNotEmpty()) {
                    item {
                        Text("Moderation queue", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                    }
                    items(state.chatReports, key = { it.id }) { report ->
                        StableSurface(Modifier.fillMaxWidth(), PaddingValues(12.dp)) {
                            Text(report.documentTitle + " · " + report.recipientLabel, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(report.reporterRole + " reported " + report.category + " · " + report.createdAt, color = MutedInk, fontSize = 10.sp)
                            report.messageBody?.let { Text(it, color = Ink, fontSize = 12.sp) }
                            if (report.details.isNotBlank()) Text(report.details, color = MutedInk, fontSize = 11.sp)
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                                if (stackActions) {
                                    Column(Modifier.fillMaxWidth()) {
                                        TextButton(onClick = { selectedReport = report.id; reportDecision = "dismiss" }, modifier = Modifier.fillMaxWidth()) { Text("Dismiss") }
                                        TextButton(onClick = { selectedReport = report.id; reportDecision = "hide_message" }, enabled = report.messageId != null, modifier = Modifier.fillMaxWidth()) { Text("Hide message") }
                                        TextButton(onClick = { selectedReport = report.id; reportDecision = "block_conversation" }, modifier = Modifier.fillMaxWidth()) { Text("Block conversation") }
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(onClick = { selectedReport = report.id; reportDecision = "dismiss" }) { Text("Dismiss") }
                                        TextButton(onClick = { selectedReport = report.id; reportDecision = "hide_message" }, enabled = report.messageId != null) { Text("Hide message") }
                                        TextButton(onClick = { selectedReport = report.id; reportDecision = "block_conversation" }) { Text("Block conversation") }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Text("Conversations", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() }) }
                items(state.chatConversations, key = { it.id }) { conversation ->
                    StableSurface(Modifier.fillMaxWidth(), PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(conversation.documentTitle, color = Ink, fontWeight = FontWeight.SemiBold)
                                Text(conversation.recipientLabel + " · " + conversation.status, color = MutedInk, fontSize = 11.sp)
                                Text(conversation.lastMessage?.body ?: "No messages yet", color = MutedInk, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (conversation.unreadCount > 0) Badge { Text(conversation.unreadCount.toString()) }
                        }
                        TextButton(onClick = { vm.openChatConversation(conversation.id) }) { Text("Open conversation") }
                    }
                }
                if (state.chatConversations.isEmpty() && state.isChatBusy) item { LoadingState("Loading conversations") }
                else if (state.chatConversations.isEmpty() && state.chatError == null) item { EmptyState("No conversations yet", "Recipient chat requests and messages will appear here.") }
                state.selectedChatConversationId?.let { selectedConversationId ->
                    if (state.isChatBusy) {
                        item { LoadingState("Loading selected conversation") }
                    } else if (state.chatNeedsRefresh) {
                        item {
                            StableSurface(Modifier.fillMaxWidth(), PaddingValues(12.dp)) {
                                Text("Conversation unavailable", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                                Text(
                                    state.chatError ?: "The selected conversation could not be loaded. Retry before using its actions.",
                                    color = MutedInk,
                                    fontSize = 12.sp,
                                )
                                Button(
                                    onClick = { vm.openChatConversation(selectedConversationId) },
                                    enabled = !state.isChatBusy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("Retry conversation") }
                            }
                        }
                    }
                }
            }
        } else {
            val timeline = state.selectedChatTimeline
            LaunchedEffect(timeline.messages.size, state.selectedChatConversationId) {
                if (timeline.messages.isNotEmpty()) {
                    if (systemAnimationsEnabled) messageListState.animateScrollToItem(timeline.messages.lastIndex)
                    else messageListState.scrollToItem(timeline.messages.lastIndex)
                }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (messagesMaxWidth >= 700.dp && messagesMaxHeight >= 480.dp) {
                    LazyColumn(Modifier.weight(0.34f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(state.chatConversations, key = { it.id }) { conversation ->
                            val selected = conversation.id == state.selectedChatConversationId
                            StableSurface(
                                Modifier.fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { vm.openChatConversation(conversation.id) }
                                    .semantics {
                                        role = Role.Button
                                        this.selected = selected
                                        stateDescription = if (selected) "Selected conversation" else "Open conversation"
                                    },
                                PaddingValues(12.dp),
                            ) {
                                Text(conversation.documentTitle, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(conversation.recipientLabel + " · " + conversation.status, color = MutedInk, fontSize = 10.sp)
                                Text(conversation.lastMessage?.body ?: "No messages yet", color = MutedInk, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (selected) Text("Selected conversation", color = DeepBlue, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                if (conversation.unreadCount > 0) Badge { Text(conversation.unreadCount.toString()) }
                            }
                        }
                    }
                }
                Column(Modifier.weight(if (messagesMaxWidth >= 700.dp && messagesMaxHeight >= 480.dp) 0.66f else 1f)) {
                StableSurface(Modifier.fillMaxWidth(), PaddingValues(12.dp)) {
                    Text("Conversation status: " + (timeline.requestStatus ?: "not requested"), color = Ink, fontWeight = FontWeight.SemiBold)
                    if (state.chatNeedsRefresh) {
                        Text("Conversation status may be out of date. Refresh before changing it.", color = Color(0xFF9B3E38), fontSize = 11.sp)
                        TextButton(
                            onClick = { state.selectedChatConversationId?.let(vm::openChatConversation) },
                            enabled = !state.isChatBusy && state.selectedChatConversationId != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Retry conversation") }
                    }
                    Text(if (timeline.presence.recipientOnline) "Recipient online" else "Recipient offline", color = if (timeline.presence.recipientOnline) Color(0xFF236453) else MutedInk, fontSize = 10.sp)
                    if (timeline.isClosed) Text("Closed by " + (timeline.closedByRole ?: "a participant"), color = MutedInk, fontSize = 10.sp)
                    if (timeline.blockedByOwner || timeline.blockedByRecipient) Text("Messaging is blocked.", color = Color(0xFF9B3E38), fontSize = 11.sp)
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                        if (stackActions) {
                            Column(Modifier.fillMaxWidth()) {
                                if (timeline.isClosed) TextButton(onClick = { vm.manageChatConversation("reopen") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Reopen") }
                                else TextButton(onClick = { vm.manageChatConversation("close") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Close") }
                                if (timeline.blockedByOwner) TextButton(onClick = { vm.manageChatConversation("unblock") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Unblock") }
                                else TextButton(onClick = { vm.manageChatConversation("block") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Block") }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (timeline.isClosed) TextButton(onClick = { vm.manageChatConversation("reopen") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Reopen") }
                                else TextButton(onClick = { vm.manageChatConversation("close") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Close") }
                                if (timeline.blockedByOwner) TextButton(onClick = { vm.manageChatConversation("unblock") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Unblock") }
                                else TextButton(onClick = { vm.manageChatConversation("block") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Block") }
                            }
                        }
                    }
                    timeline.requests.filter { it.status.equals("pending", true) && it.senderRole.equals("recipient", true) }.forEach { request ->
                        Text("Request from " + request.senderRole + " · " + request.createdAt, color = MutedInk, fontSize = 10.sp)
                        request.initialMessage?.let { Text(it.body, color = Ink, fontSize = 12.sp) }
                        if (request.senderRole.equals("recipient", true)) {
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                                if (stackActions) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Button(onClick = { vm.decideChatRequest(request.id, true) }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Accept") }
                                        OutlinedButton(onClick = { vm.decideChatRequest(request.id, false) }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Decline") }
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { vm.decideChatRequest(request.id, true) }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Accept") }
                                        OutlinedButton(onClick = { vm.decideChatRequest(request.id, false) }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Decline") }
                                    }
                                }
                            }
                        }
                    }
                }
                LazyColumn(state = messageListState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(timeline.messages, key = { it.id }) { message ->
                        MessengerMessageBubble(
                            senderLabel = message.senderLabel,
                            senderRole = message.senderRole,
                            currentRole = "owner",
                            createdAt = message.createdAt,
                            body = message.body,
                            moderationStatus = message.moderationStatus,
                            isSeen = message.senderRole.equals("owner", true) && message.readAt != null,
                        )
                    }
                }
                val canSend = timeline.requestStatus.equals("accepted", true) && !timeline.isClosed && !timeline.blockedByOwner && !timeline.blockedByRecipient && !state.chatNeedsRefresh
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = onDraft,
                        modifier = Modifier.weight(1f),
                        label = { Text("Message") },
                        placeholder = { Text("Write a message") },
                        maxLines = 3,
                        enabled = canSend && !state.isChatBusy,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (canSend && !state.isChatBusy && draft.isNotBlank()) {
                                vm.sendChatMessage(draft)
                                onDraft("")
                            }
                        }),
                    )
                    IconButton(onClick = { vm.sendChatMessage(draft); onDraft("") }, enabled = canSend && !state.isChatBusy && draft.isNotBlank()) {
                        Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = DeepBlue)
                    }
                }
            }
            }
        }
        state.chatError?.let { InlineNotice(it, true) }
        state.chatStatus?.let { InlineNotice(it, false) }
        state.chatReportsError?.let { InlineNotice(it, true) }
      }
    }

    selectedReport?.let { reportId ->
        AlertDialog(
            onDismissRequest = { selectedReport = null; reportNote = "" },
            title = { Text("Review report", modifier = Modifier.semantics { heading() }) },
            text = {
                Column {
                    Text("Choose a moderation decision and add an optional review note.")
                    OutlinedTextField(value = reportNote, onValueChange = { reportNote = it }, label = { Text("Review note") }, minLines = 2)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.reviewChatReport(reportId, reportDecision, reportNote)
                    selectedReport = null
                    reportNote = ""
                }, enabled = !state.isChatReportsBusy) { Text("Apply decision") }
            },
            dismissButton = { TextButton(onClick = { selectedReport = null; reportNote = "" }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun RecipientWorkspace(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    tab: String,
    onTab: (String) -> Unit,
    onBack: () -> Unit,
    enableEntryRefresh: Boolean,
) {
    val boundVault = state.screenState as? RecipientScreenState.BoundVault
    LaunchedEffect(tab, boundVault?.grants?.bindings) {
        if (enableEntryRefresh && tab == "Notifications" && boundVault != null) {
            viewModel.refreshNotifications(boundVault.grants.bindings)
        }
    }
    if (boundVault != null && state.activationRevealPending) {
        val revealedBinding = boundVault.grants.bindings.lastOrNull()
        FolioVaultAuthorizedReveal(
            title = revealedBinding?.recipientLabel ?: "Recipient vault",
            documentTitle = revealedBinding?.documentTitle,
            accessCode = state.authorizationRevealCode,
            subtitle = "Device-bound access verified",
            onComplete = viewModel::completeActivationReveal,
        )
    } else {
        val recipientWorkspaceModifier = if (state.viewer.isOpen) {
            // The Reader applies its own safe insets; do not double-apply them here.
            Modifier.fillMaxSize()
        } else {
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)
        }
        Column(recipientWorkspaceModifier) {
            if (!state.viewer.isOpen) {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Ink) }
                    Column(Modifier.weight(1f)) {
                        Text("Recipient vault", color = Ink, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.semantics { heading() })
                        Text("DEVICE-BOUND ACCESS", color = MutedInk, fontSize = 10.sp, letterSpacing = 2.sp)
                    }
                    IconButton(onClick = viewModel::initialize) { Icon(Icons.Rounded.Refresh, "Refresh", tint = DeepBlue) }
                }
            }
            when (val screen = state.screenState) {
                RecipientScreenState.Bootstrapping -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                is RecipientScreenState.BootstrapFailed -> EmptyState(screen.reason, "Use Refresh in the header to retry local vault initialization.")
                RecipientScreenState.NeedsActivation -> RecipientActivation(state, viewModel)
                is RecipientScreenState.Revoked -> EmptyState(screen.reason, "This local grant is revoked.")
                is RecipientScreenState.Disabled -> EmptyState(screen.reason, "This document is disabled by its Owner.")
                is RecipientScreenState.GlobalDeviceBanned -> RecipientGlobalDeviceBan(
                    state = state,
                    reason = screen.reason,
                    canAttemptRecovery = screen.canAttemptRecovery,
                    viewModel = viewModel,
                )
                is RecipientScreenState.LocalRecoveryRequired -> RecipientLocalRecovery(
                    state = state,
                    reason = screen.reason,
                    viewModel = viewModel,
                )
                is RecipientScreenState.LocalGrantDataUnavailable -> RecipientLocalRecovery(
                    state = state,
                    reason = screen.reason,
                    viewModel = viewModel,
                    encryptedDataUnavailable = true,
                )
                is RecipientScreenState.BoundVault -> {
                    if (state.isPreparingDocument) RecipientPreparation(state, viewModel)
                    else if (state.preparationError != null && state.preparingBinding != null) RecipientPreparation(state, viewModel)
                    else if (state.viewer.isOpen) ProtectedReader(state, viewModel)
                    else if (state.isAddingDocument) RecipientActivation(state, viewModel)
                    else {
                        AdaptiveWorkspaceNavigation(
                            selected = tab,
                            destinations = listOf(
                                NavigationDestination("Library", Icons.Rounded.FolderOpen),
                                NavigationDestination("Notifications", Icons.Rounded.Notifications),
                                NavigationDestination("Messages", Icons.Rounded.Chat),
                            ),
                            onSelect = onTab,
                        ) {
                            when (tab) {
                                "Library" -> RecipientLibrary(screen.grants.bindings, state, viewModel)
                                "Notifications" -> RecipientNotifications(state, screen.grants.bindings, viewModel)
                                else -> RecipientMessages(state, screen.grants.bindings, viewModel)
                            }
                        }
                    }
                }
            }
            state.errorBanner?.let { InlineNotice(it, true) }
            state.statusBanner?.let { InlineNotice(it, false) }
        }
    }
}

@Composable
private fun RecipientPreparation(state: RecipientUiState, vm: RecipientViewModel) {
    val percent = (state.preparationPercent ?: 0).coerceIn(0, 100)
    ScrollableCenteredColumn {
        StableSurface(Modifier.fillMaxWidth(), PaddingValues(22.dp)) {
            Icon(Icons.Rounded.CloudSync, null, tint = DeepBlue, modifier = Modifier.size(34.dp))
            Text("Preparing your protected document", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            Text(state.preparingBinding?.documentTitle ?: "Your PDF", color = MutedInk, fontSize = 13.sp)
            Text(
                "Your document is being prepared securely. You can leave this screen; your saved progress will be available when you return.",
                color = MutedInk,
                fontSize = 12.sp,
            )
            LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            Text("$percent% · ${state.preparationPreparedPages} of ${state.preparationTotalPages} pages prepared", color = DeepBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            state.preparationError?.let { InlineNotice(it, true) }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                if (stackActions) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = vm::cancelPreparationWait,
                            enabled = state.isPreparingDocument,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Stop waiting") }
                        Button(
                            onClick = { state.preparingBinding?.let(vm::retryProtectedDocumentPreparation) },
                            enabled = !state.isPreparingDocument && state.preparingBinding != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Retry preparation") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = vm::cancelPreparationWait, enabled = state.isPreparingDocument) { Text("Stop waiting") }
                        Button(
                            onClick = { state.preparingBinding?.let(vm::retryProtectedDocumentPreparation) },
                            enabled = !state.isPreparingDocument && state.preparingBinding != null,
                        ) { Text("Retry preparation") }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipientLocalRecovery(
    state: RecipientUiState,
    reason: String,
    viewModel: RecipientViewModel,
    encryptedDataUnavailable: Boolean = false,
) {
    var confirmReset by remember { mutableStateOf(false) }
    ScrollableCenteredColumn {
        StableSurface(Modifier.fillMaxWidth(), PaddingValues(22.dp)) {
            Text(
                if (encryptedDataUnavailable) "Local grant data cannot be verified" else "Local vault recovery required",
                color = Ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(reason, color = MutedInk, fontSize = 13.sp)
            Text(
                if (encryptedDataUnavailable) {
                    "The saved encrypted grant records could be corrupted or no longer verifiable. This is different from a missing Keystore key. FolioVault will not silently discard or recreate those records."
                } else {
                    "FolioVault will not create a replacement key and silently attach it to the old grants. The old device identity must be revoked by the Owner before new access is issued."
                },
                color = MutedInk,
                fontSize = 12.sp,
            )
            Button(
                onClick = { confirmReset = true },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(if (encryptedDataUnavailable) "Review local data recovery" else "Review local vault reset")
            }
            state.errorBanner?.let { InlineNotice(it, true) }
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) confirmReset = false },
            title = {
                Text(
                    if (encryptedDataUnavailable) "Erase unverifiable local grant data?" else "Erase unusable local vault data?",
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    if (encryptedDataUnavailable) {
                        "This permanently removes the encrypted grant records that FolioVault cannot verify and this app's local device signing key. The unreadable grant metadata cannot be recovered by this reset. It does not revoke server-side grants or delete the Owner's PDFs. Only continue after understanding that the Owner must revoke the old device grants and issue fresh activation codes."
                    } else {
                        "This permanently removes this app's encrypted document bindings and local device signing key so the device can be activated again. It does not revoke server-side grants or delete the Owner's PDFs. Ask the Owner to revoke the old device grants and issue a fresh activation code before reconnecting."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        viewModel.resetUnrecoverableLocalVault()
                    },
                    enabled = !state.isBusy,
                ) {
                    Text(if (encryptedDataUnavailable) "Erase local grant data" else "Reset local vault")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }, enabled = !state.isBusy) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun RecipientGlobalDeviceBan(
    state: RecipientUiState,
    reason: String,
    canAttemptRecovery: Boolean,
    viewModel: RecipientViewModel,
) {
    var showRecoveryCode by remember { mutableStateOf(false) }
    if (canAttemptRecovery && showRecoveryCode) {
        Column(Modifier.fillMaxSize()) {
            TextButton(
                onClick = {
                    showRecoveryCode = false
                    viewModel.updateActivationCode("")
                },
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Text("Back to device-ban status")
            }
            RecipientActivation(
                state = state,
                vm = viewModel,
                globalBanRecovery = true,
            )
        }
        return
    }

    ScrollableCenteredColumn {
        StableSurface(Modifier.fillMaxWidth()) {
            Text(
                "Device banned",
                color = Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                reason,
                color = MutedInk,
                fontSize = 13.sp,
            )
            Text(
                if (canAttemptRecovery) {
                    "All FolioVault access on this device is blocked. The Owner must remove the global device ban first. A recovery code will not bypass an active ban."
                } else {
                    "All FolioVault access on this device remains blocked. The original device identity or saved recovery state cannot currently be verified. Do not reset this vault or create another device key."
                },
                color = MutedInk,
                fontSize = 13.sp,
            )
            if (canAttemptRecovery) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { showRecoveryCode = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Owner confirmed unban — enter recovery code")
                }
            }
        }
    }
}

@Composable
private fun RecipientActivation(
    state: RecipientUiState,
    vm: RecipientViewModel,
    globalBanRecovery: Boolean = false,
) {
    ScrollableCenteredColumn {
        StableSurface(Modifier.fillMaxWidth()) {
            Text(
                if (globalBanRecovery) "Restore this device's access" else "Enter your vault",
                color = Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                if (globalBanRecovery) {
                    "The Owner must first remove the installation-wide ban, then issue a new one-time code for this same device signing key. Previously revoked document grants are not restored automatically."
                } else {
                    "Use the one-time code provided by the Owner to open your assigned documents."
                },
                color = MutedInk,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = state.activationCodeInput,
                onValueChange = vm::updateActivationCode,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (globalBanRecovery) "New Owner-issued recovery code" else "One-time activation code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.activateDevice() }),
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = vm::activateDevice, enabled = !state.isBusy && state.activationCodeInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                if (state.isBusy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (globalBanRecovery) "Verify original device & restore" else "Verify & open vault")
                }
            }
            if (state.isAddingDocument) {
                TextButton(onClick = vm::cancelAddingDocument, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) {
                    Text("Return to my document library")
                }
            }
            state.errorBanner?.let { InlineNotice(it, true) }
        }
    }
}

@Composable
private fun RecipientLibrary(bindings: List<PersistedDeviceBinding>, state: RecipientUiState, vm: RecipientViewModel) {
    var expandedDeviceId by remember { mutableStateOf<String?>(null) }
    var unlinkTarget by remember { mutableStateOf<PersistedDeviceBinding?>(null) }
    val accessIssues = (state.screenState as? RecipientScreenState.BoundVault)?.grants?.accessIssues.orEmpty()
    val groupedBindings = bindings.groupBy { it.folderName?.takeIf { name -> name.isNotBlank() } ?: "" }.toSortedMap()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp, horizontal = 1.dp)) {
        item {
            StableSurface(Modifier.fillMaxWidth()) {
                Text("Your documents", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text("Only grants bound to this device appear here.", color = MutedInk, fontSize = 12.sp)
                TextButton(onClick = vm::addAnotherDocument) { Text("Add another document") }
            }
        }
        groupedBindings.forEach { (folderKey, folderBindings) ->
            val folderLabel = folderKey.ifBlank { "Personal vault" }
            item(key = "recipient-folder:$folderKey") {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(folderLabel, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f).semantics { heading() })
                    Text("${folderBindings.size} PDFs", color = MutedInk, fontSize = 10.sp)
                }
            }
            items(folderBindings, key = { it.deviceId }) { binding ->
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PictureAsPdf, null, tint = DeepBlue, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(binding.documentTitle, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("${binding.recipientLabel} · ${binding.pageCount} pages", color = MutedInk, fontSize = 11.sp)
                    }
                }
                if (binding.isGlobalBanRevoked) {
                    InlineNotice(
                        "This grant was revoked by the previous installation-wide device ban. Clearing that ban does not restore this document. Ask the Owner for a fresh activation code.",
                        true,
                    )
                } else {
                    accessIssues[binding.deviceId]?.let { issue -> InlineNotice(issue, true) }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                    if (stackActions) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(onClick = { vm.openProtectedDocument(binding) }, enabled = !state.isBusy && !binding.isGlobalBanRevoked && accessIssues[binding.deviceId] == null, modifier = Modifier.fillMaxWidth()) { Text("Open protected PDF") }
                            OutlinedButton(onClick = { vm.renewTokenManually(binding) }, enabled = !state.isBusy && !binding.isGlobalBanRevoked && accessIssues[binding.deviceId] == null, modifier = Modifier.fillMaxWidth()) { Text("Renew") }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { vm.openProtectedDocument(binding) }, enabled = !state.isBusy && !binding.isGlobalBanRevoked && accessIssues[binding.deviceId] == null, modifier = Modifier.weight(1f)) { Text("Open protected PDF") }
                            OutlinedButton(onClick = { vm.renewTokenManually(binding) }, enabled = !state.isBusy && !binding.isGlobalBanRevoked && accessIssues[binding.deviceId] == null) { Text("Renew") }
                        }
                    }
                }
                TextButton(onClick = {
                    expandedDeviceId = if (expandedDeviceId == binding.deviceId) null else binding.deviceId
                }) { Text(if (expandedDeviceId == binding.deviceId) "Hide document details" else "Document details") }
                if (expandedDeviceId == binding.deviceId) {
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Activation reference", color = MutedInk, fontSize = 10.sp)
                    Text(binding.activationRef, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text("Device key fingerprint", color = MutedInk, fontSize = 10.sp)
                    Text(binding.keyFingerprint, color = Ink, fontSize = 11.sp)
                    Text("Keystore security · " + binding.keySecurityLevel, color = MutedInk, fontSize = 11.sp)
                    Text("Owner note", color = MutedInk, fontSize = 10.sp)
                    Text(binding.ownerNote.ifBlank { "No note supplied by the Owner." }, color = Ink, fontSize = 12.sp)
                    Text("This removes only the encrypted local binding from this device. It does not revoke the server-side grant.", color = MutedInk, fontSize = 11.sp)
                    TextButton(onClick = { unlinkTarget = binding }, enabled = !state.isBusy) {
                        Text("Remove this device binding", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            }
        }
        if (bindings.isEmpty()) item { EmptyState("No document grants on this device.", "Activate a document using its one-time code.") }
    }
    unlinkTarget?.let { binding ->
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) unlinkTarget = null },
            title = { Text("Remove this local document binding?", modifier = Modifier.semantics { heading() }) },
            text = { Text("This deletes the selected encrypted grant from this app on this device. It does not revoke access on the Owner's server. To end server-side access, ask the Owner to revoke the grant.") },
            confirmButton = {
                TextButton(
                    onClick = { vm.unlinkDevice(binding); unlinkTarget = null },
                    enabled = !state.isBusy,
                ) { Text("Remove locally") }
            },
            dismissButton = { TextButton(onClick = { unlinkTarget = null }, enabled = !state.isBusy) { Text("Keep binding") } },
        )
    }
}

@Composable
private fun ProtectedReader(state: RecipientUiState, vm: RecipientViewModel) {
    FolioProtectedReader(state, vm)
}

@Composable
private fun RecipientNotifications(state: RecipientUiState, bindings: List<PersistedDeviceBinding>, vm: RecipientViewModel) {
    val activeBindings = bindings.filterNot { it.isGlobalBanRevoked }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            StableSurface(Modifier.fillMaxWidth()) {
                Text("Notifications", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                TextButton(onClick = { vm.refreshNotifications(activeBindings) }, enabled = !state.isNotificationsBusy && activeBindings.isNotEmpty()) { Text("Refresh") }
            }
        }
        items(state.notifications, key = { it.id }) { n ->
            val linkedBinding = activeBindings.firstOrNull { it.deviceId == n.deviceId }
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(14.dp)) {
                Text(n.title, color = Ink, fontWeight = FontWeight.SemiBold)
                Text(n.body, color = MutedInk, fontSize = 12.sp)
                Text(n.createdAt, color = MutedInk, fontSize = 10.sp)
                if (linkedBinding != null && n.relatedId != null) {
                    TextButton(
                        onClick = { vm.openProtectedDocument(linkedBinding) },
                        enabled = !state.isBusy && !state.isPreparingDocument,
                    ) { Text("Open related protected PDF") }
                }
                if (!n.isRead) TextButton(onClick = { vm.markNotificationRead(activeBindings, n) }, enabled = !state.isNotificationsBusy) { Text("Mark as read") }
            }
        }
        state.notificationsError?.let { item { InlineNotice(it, true) } }
        if (state.notifications.isEmpty() && state.isNotificationsBusy) item { LoadingState("Loading notifications") }
        else if (state.notifications.isEmpty() && state.notificationsError == null) item { EmptyState("No notifications", "Notifications will appear here when the server sends them.") }
    }
}

@Composable
private fun RecipientMessages(state: RecipientUiState, bindings: List<PersistedDeviceBinding>, vm: RecipientViewModel) {
    val activeBindings = bindings.filterNot { it.isGlobalBanRevoked }
    var selectedDeviceId by remember(activeBindings) { mutableStateOf(activeBindings.firstOrNull()?.deviceId) }
    var menuOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val binding = activeBindings.firstOrNull { it.deviceId == selectedDeviceId }
    val timeline = state.chatTimeline?.takeIf { state.chatBindingDeviceId == binding?.deviceId }

    Column(Modifier.fillMaxSize()) {
        LiquidGlassNavigationSurface(Modifier.fillMaxWidth()) {
            Text("Secure messages", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            Text("A private conversation scoped to a device-bound document grant.", color = MutedInk, fontSize = 12.sp)
            Box {
                OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth(), enabled = activeBindings.isNotEmpty()) {
                    Text(binding?.documentTitle ?: "No active document grant")
                    Icon(Icons.Rounded.ExpandMore, null)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    activeBindings.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.documentTitle) },
                            onClick = {
                                selectedDeviceId = item.deviceId
                                draft = ""
                                vm.clearChatState()
                                menuOpen = false
                            },
                        )
                    }
                }
            }
            if (!(state.chatNeedsRefresh && timeline == null)) {
                TextButton(onClick = { binding?.let(vm::loadChatTimeline) }, enabled = binding != null && !state.isChatBusy) { Text(if (state.chatNeedsRefresh) "Retry conversation" else "Load conversation") }
            }
        }

        BoxWithConstraints(Modifier.weight(1f)) {
            if (activeBindings.isEmpty()) {
                EmptyState(
                    "No active document grants for messaging",
                    "Previously revoked grants remain revoked after the installation-wide ban is cleared. Ask the Owner for a fresh activation code.",
                )
            } else if (maxWidth >= 700.dp && maxHeight >= 480.dp) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyColumn(Modifier.weight(0.34f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(activeBindings, key = { it.deviceId }) { item ->
                            val selected = item.deviceId == selectedDeviceId
                            StableSurface(
                                Modifier.fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable {
                                        selectedDeviceId = item.deviceId
                                        draft = ""
                                        vm.clearChatState()
                                        vm.loadChatTimeline(item)
                                    }
                                    .semantics {
                                        role = Role.Button
                                        this.selected = selected
                                        stateDescription = if (selected) "Selected document conversation" else "Open document conversation"
                                    },
                                PaddingValues(12.dp),
                            ) {
                                Text(item.documentTitle, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(item.recipientLabel, color = MutedInk, fontSize = 10.sp)
                                Text(if (selected) "Selected grant" else "Open conversation", color = if (selected) DeepBlue else MutedInk, fontSize = 10.sp)
                            }
                        }
                    }
                    RecipientChatConversationPane(
                        binding = binding,
                        state = state,
                        timeline = timeline,
                        vm = vm,
                        draft = draft,
                        onDraft = { draft = it },
                        modifier = Modifier.weight(0.66f),
                    )
                }
            } else {
                RecipientChatConversationPane(
                    binding = binding,
                    state = state,
                    timeline = timeline,
                    vm = vm,
                    draft = draft,
                    onDraft = { draft = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun RecipientChatConversationPane(
    binding: PersistedDeviceBinding?,
    state: RecipientUiState,
    timeline: com.example.data.ChatTimelineResponseDto?,
    vm: RecipientViewModel,
    draft: String,
    onDraft: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val messageListState = rememberLazyListState()
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    Column(modifier) {
        if (binding == null) {
            EmptyState("No device-bound document", "Activate a document before using secure messaging.")
        } else if (timeline == null && state.isChatBusy) {
            LoadingState("Loading secure conversation")
        } else if (timeline == null && state.chatNeedsRefresh) {
            StableSurface(Modifier.fillMaxWidth()) {
                Text("Conversation unavailable", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text(
                    state.chatStatus ?: "The existing conversation could not be loaded. Retry before sending another request so a previously submitted request is not duplicated.",
                    color = MutedInk,
                    fontSize = 12.sp,
                )
                Button(
                    onClick = { vm.loadChatTimeline(binding) },
                    enabled = !state.isChatBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Retry conversation") }
            }
        } else if (timeline == null) {
            StableSurface(Modifier.fillMaxWidth()) {
                Text("Start a conversation request", color = Ink, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraft,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Opening message") },
                    minLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (!state.isChatBusy && draft.isNotBlank()) {
                            vm.startChatRequest(binding, draft)
                            onDraft("")
                        }
                    }),
                )
                Button(
                    onClick = { vm.startChatRequest(binding, draft); onDraft("") },
                    enabled = !state.isChatBusy && draft.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Send chat request") }
            }
        } else {
            LaunchedEffect(timeline.messages.size, binding.deviceId) {
                if (timeline.messages.isNotEmpty()) {
                    if (systemAnimationsEnabled) messageListState.animateScrollToItem(timeline.messages.lastIndex)
                    else messageListState.scrollToItem(timeline.messages.lastIndex)
                }
            }
            StableSurface(Modifier.fillMaxWidth(), PaddingValues(12.dp)) {
                Text("Conversation status: " + (timeline.requestStatus ?: "not requested"), color = Ink, fontWeight = FontWeight.SemiBold)
                val canStartRequest = !state.chatNeedsRefresh &&
                    !timeline.isClosed && !timeline.blockedByOwner && !timeline.blockedByRecipient &&
                    (timeline.requestStatus.isNullOrBlank() || timeline.requestStatus.equals("rejected", true))
                if (state.chatNeedsRefresh) {
                    Text("Conversation status may be out of date. Refresh before changing it.", color = Color(0xFF9B3E38), fontSize = 11.sp)
                } else if (canStartRequest) {
                    Text(
                        if (timeline.requestStatus.equals("rejected", true)) "The previous request was declined. You may send a new request." else "No request has been sent for this conversation yet.",
                        color = MutedInk,
                        fontSize = 11.sp,
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = onDraft,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Opening message") },
                        minLines = 3,
                        enabled = !state.isChatBusy,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (!state.isChatBusy && !state.chatNeedsRefresh && draft.isNotBlank()) {
                                vm.startChatRequest(binding, draft)
                                onDraft("")
                            }
                        }),
                    )
                    Button(
                        onClick = { vm.startChatRequest(binding, draft); onDraft("") },
                        enabled = !state.isChatBusy && !state.chatNeedsRefresh && draft.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Send chat request") }
                } else if (timeline.requestStatus.equals("pending", true)) {
                    Text("Your request is waiting for the Owner to review it.", color = MutedInk, fontSize = 11.sp)
                }
                Text(if (timeline.presence.ownerOnline) "Owner online" else "Owner offline", color = if (timeline.presence.ownerOnline) Color(0xFF236453) else MutedInk, fontSize = 10.sp)
                if (timeline.isClosed) Text("Closed by " + (timeline.closedByRole ?: "a participant"), color = MutedInk, fontSize = 11.sp)
                if (timeline.blockedByOwner || timeline.blockedByRecipient) Text("Messaging is blocked for this conversation.", color = Color(0xFF9B3E38), fontSize = 11.sp)
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stackActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                    if (stackActions) {
                        Column(Modifier.fillMaxWidth()) {
                            if (timeline.isClosed) TextButton(onClick = { vm.manageChatConversation(binding, "reopen") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Reopen") }
                            else TextButton(onClick = { vm.manageChatConversation(binding, "close") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Close") }
                            if (timeline.blockedByRecipient) TextButton(onClick = { vm.manageChatConversation(binding, "unblock") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Unblock") }
                            else TextButton(onClick = { vm.manageChatConversation(binding, "block") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh, modifier = Modifier.fillMaxWidth()) { Text("Block") }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (timeline.isClosed) TextButton(onClick = { vm.manageChatConversation(binding, "reopen") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Reopen") }
                            else TextButton(onClick = { vm.manageChatConversation(binding, "close") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Close") }
                            if (timeline.blockedByRecipient) TextButton(onClick = { vm.manageChatConversation(binding, "unblock") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Unblock") }
                            else TextButton(onClick = { vm.manageChatConversation(binding, "block") }, enabled = !state.isChatBusy && !state.chatNeedsRefresh) { Text("Block") }
                        }
                    }
                }
                timeline.requests.filter { it.status.equals("pending", true) }.forEach { request ->
                    Text("Request from " + request.senderRole + " · " + request.createdAt, color = MutedInk, fontSize = 10.sp)
                    request.initialMessage?.let { Text(it.body, color = Ink, fontSize = 12.sp) }
                }
            }
            LazyColumn(state = messageListState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                items(timeline.messages, key = { it.id }) { message ->
                    MessengerMessageBubble(
                        senderLabel = message.senderLabel,
                        senderRole = message.senderRole,
                        currentRole = "recipient",
                        createdAt = message.createdAt,
                        body = message.body,
                        moderationStatus = message.moderationStatus,
                        isSeen = message.senderRole.equals("recipient", true) && message.readAt != null,
                        onReport = { vm.reportChatMessage(binding, message.id) },
                        reportEnabled = !state.isChatBusy && !state.chatNeedsRefresh,
                    )
                }
            }
            val canSend = timeline.requestStatus.equals("accepted", true) && !timeline.isClosed &&
                !timeline.blockedByOwner && !timeline.blockedByRecipient && !state.chatNeedsRefresh
            if (canSend) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = onDraft,
                        modifier = Modifier.weight(1f),
                        label = { Text("Message") },
                        placeholder = { Text("Write a message") },
                        maxLines = 3,
                        enabled = !state.isChatBusy,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (!state.isChatBusy && draft.isNotBlank()) {
                                vm.sendChatMessage(binding, draft)
                                onDraft("")
                            }
                        }),
                    )
                    IconButton(
                        onClick = { vm.sendChatMessage(binding, draft); onDraft("") },
                        enabled = !state.isChatBusy && draft.isNotBlank(),
                    ) { Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = DeepBlue) }
                }
            }
        }
        state.chatError?.let { InlineNotice(it, true) }
        state.chatStatus?.let { InlineNotice(it, false) }
    }
}

@Composable
private fun LoadingState(label: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CircularProgressIndicator(Modifier.size(26.dp).semantics { contentDescription = label })
        Text(label, color = MutedInk, fontSize = 12.sp)
    }
}

@Composable
private fun EmptyState(title: String, detail: String) {
    StableSurface(Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Shield, null, tint = DeepBlue, modifier = Modifier.size(30.dp))
        Text(title, color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        Text(detail, color = MutedInk, fontSize = 12.sp)
    }
}

@Composable
private fun InlineNotice(message: String, isError: Boolean) {
    Text(
        message,
        color = if (isError) Color(0xFF9B3E38) else Color(0xFF286A5A),
        fontSize = 12.sp,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }
    )
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024L * 1024 -> "${bytes / 1024} KB"
    bytes < 1024L * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
    else -> "${bytes / (1024L * 1024 * 1024)} GB"
}
