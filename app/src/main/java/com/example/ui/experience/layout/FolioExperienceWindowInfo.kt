package com.example.ui.experience.layout

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.collect

data class FolioExperienceFoldInfo(
    val bounds: Rect,
    val orientation: FoldingFeature.Orientation,
    val state: FoldingFeature.State,
    val isSeparating: Boolean,
    val occlusionType: FoldingFeature.OcclusionType,
)

@Composable
fun rememberFolioExperienceFoldInfo(): FolioExperienceFoldInfo? {
    val activity = LocalContext.current.findExperienceActivity()
    val foldInfo = produceState<FolioExperienceFoldInfo?>(
        initialValue = null,
        key1 = activity,
    ) {
        if (activity == null) {
            value = null
        } else {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collect { layoutInfo ->
                    val feature = layoutInfo.displayFeatures
                        .asSequence()
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull { it.isSeparating }
                    value = feature?.let {
                        FolioExperienceFoldInfo(
                            bounds = Rect(it.bounds),
                            orientation = it.orientation,
                            state = it.state,
                            isSeparating = it.isSeparating,
                            occlusionType = it.occlusionType,
                        )
                    }
                }
        }
    }
    return foldInfo.value
}

private tailrec fun Context.findExperienceActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findExperienceActivity()
    else -> null
}
