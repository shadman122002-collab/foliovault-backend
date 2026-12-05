package com.example.ui.v2

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.window.layout.FoldingFeature
import kotlinx.coroutines.flow.collect
import androidx.window.layout.WindowInfoTracker

/**
 * Reports only a separating fold/hinge. Flat/unfolded devices and ordinary phones
 * return null and continue to use the width-based adaptive fallback.
 */
internal data class FolioFoldInfo(
    val orientation: FoldingFeature.Orientation,
    val state: FoldingFeature.State,
    val hingeWidth: Dp,
    val hingeHeight: Dp,
    /** Absolute hinge bounds converted from the app-window coordinate space. */
    val hingeLeft: Dp,
    val hingeTop: Dp,
    val hingeRight: Dp,
    val hingeBottom: Dp,
)

@Composable
internal fun rememberFolioFoldInfo(): FolioFoldInfo? {
    val context = LocalContext.current
    val activity = context.findActivity()
    val density = LocalDensity.current

    val feature = produceState<FoldingFeature?>(initialValue = null, activity) {
        if (activity != null) {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collect { layout ->
                    value = layout.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull { it.isSeparating }
                }
        }
    }.value

    return feature?.let {
        FolioFoldInfo(
            orientation = it.orientation,
            state = it.state,
            hingeWidth = with(density) { it.bounds.width().toDp() },
            hingeHeight = with(density) { it.bounds.height().toDp() },
            hingeLeft = with(density) { it.bounds.left.toDp() },
            hingeTop = with(density) { it.bounds.top.toDp() },
            hingeRight = with(density) { it.bounds.right.toDp() },
            hingeBottom = with(density) { it.bounds.bottom.toDp() },
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
