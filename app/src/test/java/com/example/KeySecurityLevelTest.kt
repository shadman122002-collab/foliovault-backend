package com.example

import com.example.security.KeySecurityLevel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeySecurityLevelTest {

    @Test
    fun legacyHardwareLabelsAreExplicitlyUnverified() {
        assertFalse(KeySecurityLevel.STRONGBOX.isHardwareBacked)
        assertFalse(KeySecurityLevel.TEE.isHardwareBacked)
        assertTrue(KeySecurityLevel.STRONGBOX.displayLabel.contains("not server-verified"))
        assertTrue(KeySecurityLevel.TEE.displayLabel.contains("not server-verified"))
    }

    @Test
    fun softwareAndUnknownLevelsAreNeverMarkedHardwareBacked() {
        assertFalse(KeySecurityLevel.SOFTWARE.isHardwareBacked)
        assertFalse(KeySecurityLevel.UNKNOWN.isHardwareBacked)
    }

    @Test
    fun unknownServerValueFallsBackToUnknown() {
        assertTrue(KeySecurityLevel.fromApi("UNRECOGNIZED") == KeySecurityLevel.UNKNOWN)
        assertTrue(KeySecurityLevel.fromApi(null) == KeySecurityLevel.UNKNOWN)
    }
}
