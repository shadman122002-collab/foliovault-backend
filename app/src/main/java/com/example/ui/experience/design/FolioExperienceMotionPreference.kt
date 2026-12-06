package com.example.ui.experience.design

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Tracks Android's animator-duration preference while this composition is alive.
 * If the setting cannot be read, keep the system's normal motion behavior.
 */
@Composable
fun rememberFolioExperienceAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember(context) { mutableStateOf(true) }

    DisposableEffect(context) {
        fun refreshPreference() {
            enabled = try {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) > 0f
            } catch (_: Exception) {
                true
            }
        }

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshPreference()
            }
        }
        val preferenceUri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        refreshPreference()
        context.contentResolver.registerContentObserver(preferenceUri, false, observer)

        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    return enabled
}
