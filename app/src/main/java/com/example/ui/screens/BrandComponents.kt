package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun FolioVaultBrandMark(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 42.dp,
) {
    Surface(
        modifier = modifier.size(size),
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape((size.value * 0.28f).dp),
        shadowElevation = 2.dp,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_foliovault_mark),
            contentDescription = "FolioVault",
            modifier = Modifier.padding((size.value * 0.12f).dp),
        )
    }
}

@Composable
fun FolioVaultWordmark(
    contextLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        FolioVaultBrandMark()
        Spacer(Modifier.width(11.dp))
        androidx.compose.foundation.layout.Column {
            Text(
                text = "FolioVault",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = contextLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}