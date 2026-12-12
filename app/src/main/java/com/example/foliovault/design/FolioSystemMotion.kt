package com.example.foliovault.design

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings

/**
 * Reads the system animator scale on API 24–25 and uses the platform helper
 * on API 26+. The default remains enabled if Settings cannot be read.
 */
fun areSystemAnimationsEnabled(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        return ValueAnimator.areAnimatorsEnabled()
    }
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }.getOrDefault(true)
}
