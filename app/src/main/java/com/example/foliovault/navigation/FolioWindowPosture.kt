package com.example.foliovault.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.collect

data class FolioWindowPosture(
    val isSeparating: Boolean = false,
    val orientation: FoldingFeature.Orientation? = null,
    val hingeStartDp: Float = 0f,
    val hingeEndDp: Float = 0f,
    val hingeTopDp: Float = 0f,
    val hingeBottomDp: Float = 0f,
)

@Composable
fun rememberFolioWindowPosture(): FolioWindowPosture {
    val context = LocalContext.current
    val activity = context.findActivity()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current.density
    var posture by remember(activity) { mutableStateOf(FolioWindowPosture()) }

    LaunchedEffect(activity, lifecycle, density) {
        if (activity == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { layout ->
                val fold = layout.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull { it.isSeparating }
                posture = if (fold == null) {
                    FolioWindowPosture()
                } else {
                    FolioWindowPosture(
                        isSeparating = true,
                        orientation = fold.orientation,
                        hingeStartDp = fold.bounds.left / density,
                        hingeEndDp = fold.bounds.right / density,
                        hingeTopDp = fold.bounds.top / density,
                        hingeBottomDp = fold.bounds.bottom / density,
                    )
                }
            }
        }
    }
    return posture
}


private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
