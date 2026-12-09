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
                listOf(
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    Settings.Global.TRANSITION_ANIMATION_SCALE,
                    Settings.Global.WINDOW_ANIMATION_SCALE,
                ).all { setting ->
                    Settings.Global.getFloat(context.contentResolver, setting, 1f) > 0f
                }
            } catch (_: Exception) {
                true
            }
        }

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshPreference()
            }
        }
        val preferenceUris = listOf(
            Settings.Global.ANIMATOR_DURATION_SCALE,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            Settings.Global.WINDOW_ANIMATION_SCALE,
        ).map { setting -> Settings.Global.getUriFor(setting) }
        refreshPreference()
        preferenceUris.forEach { uri ->
            context.contentResolver.registerContentObserver(uri, false, observer)
        }

        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    return enabled
}
