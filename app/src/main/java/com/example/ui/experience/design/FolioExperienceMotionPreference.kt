package com.example.ui.experience.design

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the user's Android animator-duration preference. If the setting cannot be read,
 * default to motion-enabled and let Compose/Android system scaling continue to apply.
 */
@Composable
fun rememberFolioExperienceAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    val enabled = produceState(
        initialValue = true,
        key1 = context,
    ) {
        value = withContext(Dispatchers.IO) {
            try {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) > 0f
            } catch (_: Exception) {
                true
            }
        }
    }
    return enabled.value
}
