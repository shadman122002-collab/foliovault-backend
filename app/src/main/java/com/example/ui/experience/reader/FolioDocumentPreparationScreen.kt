package com.example.ui.experience.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.viewmodel.RecipientUiState


@Composable
fun FolioDocumentPreparationScreen(
    state: RecipientUiState,
    onRetry: () -> Unit,
    onContinueLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = FolioExperienceSpace.CompactPageGutter,
                vertical = FolioExperienceSpace.Lg,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FolioG3ContentSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Xl),
        ) {
            Text(
                if (state.preparationError.isNullOrBlank()) {
                    "Preparing your protected PDF"
                } else {
                    "The PDF is not ready yet"
                },
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                if (state.preparationError.isNullOrBlank()) {
                    "The vault server is rendering and encrypting each page before the reader opens. You can leave this screen; preparation continues on the server."
                } else {
                    state.preparationError
                },
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
            )
            if (state.preparationError.isNullOrBlank()) {
                LinearProgressIndicator(
                    progress = (state.preparationPercent / 100f).coerceIn(0f, 1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = "Protected PDF preparation progress"
                            stateDescription = "${state.preparationPercent.coerceIn(0, 100)} percent complete"
                        },
                )
                Text(
                    "${state.preparationPercent}% · ${state.preparationPreparedPages} of ${state.preparationTotalPages} pages",
                    style = MaterialTheme.typography.labelLarge,
                    color = FolioExperienceColors.BlueCoreDeep,
                )
            } else {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Text("Retry PDF preparation")
                }
            }
            OutlinedButton(
                onClick = onContinueLater,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Continue later")
            }
        }
        Spacer(Modifier.height(FolioExperienceSpace.Xs))
    }
}
