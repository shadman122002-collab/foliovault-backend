package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class AndroidInstallationIdentityTest {
    @Test
    fun sameAndroidIdAndPackageProduceStablePseudonym() {
        val first = AndroidInstallationIdentity.hashAndroidId("com.example.foliovault", "0123456789abcdef")
        val second = AndroidInstallationIdentity.hashAndroidId("com.example.foliovault", "0123456789abcdef")
        assertNotNull(first)
        assertEquals(first, second)
        assertEquals(64, first!!.length)
    }

    @Test
    fun packageAndAndroidIdAreDomainSeparated() {
        val first = AndroidInstallationIdentity.hashAndroidId("com.example.foliovault", "0123456789abcdef")
        val otherPackage = AndroidInstallationIdentity.hashAndroidId("com.example.other", "0123456789abcdef")
        val otherDevice = AndroidInstallationIdentity.hashAndroidId("com.example.foliovault", "fedcba9876543210")
        assertNotEquals(first, otherPackage)
        assertNotEquals(first, otherDevice)
    }

    @Test
    fun missingOrLegacyBrokenAndroidIdFailsClosedAsUnavailable() {
        assertNull(AndroidInstallationIdentity.hashAndroidId("com.example.foliovault", null))
        assertNull(AndroidInstallationIdentity.hashAndroidId("com.example.foliovault", "9774d56d682e549c"))
    }
}
