package com.example.foliovault.design

import android.content.Context
import android.provider.Settings
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24])
class FolioSystemMotionTest {

    private lateinit var context: Context
    private var originalScale: Float = 1f

    @Before
    fun readOriginalAnimationScale() {
        context = RuntimeEnvironment.getApplication()
        originalScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    @After
    fun restoreOriginalAnimationScale() {
        Settings.Global.putFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            originalScale,
        )
    }

    @Test
    fun zeroSystemAnimatorScaleDisablesDecorativeMotionOnApi24() {
        Settings.Global.putFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )

        assertFalse(areSystemAnimationsEnabled(context))
    }

    @Test
    fun positiveSystemAnimatorScaleKeepsDecorativeMotionEnabledOnApi24() {
        Settings.Global.putFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )

        assertTrue(areSystemAnimationsEnabled(context))
    }
}
