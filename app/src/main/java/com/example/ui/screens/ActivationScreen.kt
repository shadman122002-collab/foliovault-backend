package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.viewmodel.RecipientUiState

@Composable
fun ActivationScreen(
    uiState: RecipientUiState,
    onServerUrlChange: (String) -> Unit,
    onActivationCodeChange: (String) -> Unit,
    onActivateClick: () -> Unit,
    onBackToVault: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            EditorialCard {
                if (onBackToVault != null) {
                    OutlinedButton(
                        onClick = onBackToVault,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.testTag("back_to_documents_button"),
                    ) {
                        Text("Back to My Documents")
                    }
                }
                Image(
                    painter = painterResource(id = R.drawable.img_vault_seal_1795858882681),
                    contentDescription = "FolioVault sealed manuscript emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
                Spacer(Modifier.height(18.dp))
                SecurityStatusPill(
                    label = "One-Time Device Binding",
                    tone = PillTone.COBALT,
                    icon = Icons.Outlined.Key,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (onBackToVault == null) "Unlock Your Private Document" else "Add Another Private Document",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Enter the HTTPS backend URL and the single-use activation code shared by the owner. Each code grants access to one document on this authorized device. The device uses its Android Keystore EC P-256 key.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))

                OutlinedTextField(
                    value = uiState.serverUrl,
                    onValueChange = onServerUrlChange,
                    label = { Text(stringResource(R.string.server_url_label)) },
                    placeholder = { Text(stringResource(R.string.server_url_hint)) },
                    leadingIcon = { Icon(Icons.Outlined.Dns, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activation_server_url_input"),
                )
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = uiState.activationCodeInput,
                    onValueChange = onActivationCodeChange,
                    label = { Text(stringResource(R.string.activation_code_label)) },
                    placeholder = { Text(stringResource(R.string.activation_code_hint)) },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.example.ui.theme.MonoCode,
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onActivateClick() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activation_code_input"),
                )

                if (uiState.errorBanner != null) {
                    Spacer(Modifier.height(14.dp))
                    BannerNotice(message = uiState.errorBanner, isError = true)
                }
                if (uiState.statusBanner != null) {
                    Spacer(Modifier.height(14.dp))
                    BannerNotice(message = uiState.statusBanner, isError = false)
                }

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onActivateClick,
                    enabled = !uiState.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("activate_button"),
                ) {
                    if (uiState.isBusy) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Binding Device (Server may be waking)...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.activate_cta))
                    }
                }
            }

            HonestSecurityDisclosureCard()
        }
    }
}
