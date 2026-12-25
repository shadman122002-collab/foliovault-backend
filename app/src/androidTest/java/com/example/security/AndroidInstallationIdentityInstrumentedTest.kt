package com.example.security

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** Runtime probe used before and after app data clear in the Android 16 acceptance script. */
@RunWith(AndroidJUnit4::class)
class AndroidInstallationIdentityInstrumentedTest {
    @Test
    fun logsInstallationIdentityHashForClearStorageComparison() {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val identityHash = AndroidInstallationIdentity.hash(targetContext)
        assertNotNull("Android 8+ must expose an app-scoped installation identity.", identityHash)
        assertEquals(64, identityHash!!.length)
        Log.i(TAG, "FOLIOVAULT_INSTALL_ID_HASH=$identityHash")
    }

    private companion object {
        const val TAG = "FolioVaultInstallationIdentity"
    }
}
