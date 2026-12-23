package com.example.data

import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.SecureBindingStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultServerUrlValidationTest {

    private val repository by lazy {
        VaultRepository(
            bindingStore = SecureBindingStore(RuntimeEnvironment.getApplication()),
            keyManager = AndroidKeystoreDeviceKeyManager(),
            tokenVault = InMemoryTokenVault(),
        )
    }

    @Test
    fun acceptsHttpsServerOriginsAndNormalizesTrailingSlash() {
        val result = repository.currentServerUrlOrDefault("  https://api.example.com/  ")

        assertTrue(result.isSuccess)
        assertEquals("https://api.example.com", result.getOrNull())
    }

    @Test
    fun allowsHttpOnlyForExplicitLocalDevelopmentHosts() {
        assertEquals(
            "http://10.0.2.2:8000",
            repository.currentServerUrlOrDefault("http://10.0.2.2:8000").getOrNull(),
        )
        assertEquals(
            "http://localhost:8000",
            repository.currentServerUrlOrDefault("http://localhost:8000").getOrNull(),
        )
        assertTrue(repository.currentServerUrlOrDefault("https://127.0.0.1:8443").isSuccess)
    }

    @Test
    fun rejectsRemoteHttpAndUnsupportedSchemes() {
        assertFalse(repository.currentServerUrlOrDefault("http://api.example.com").isSuccess)
        assertFalse(repository.currentServerUrlOrDefault("ftp://api.example.com").isSuccess)
    }

    @Test
    fun rejectsCredentialsQueriesFragmentsAndApiPaths() {
        assertFalse(repository.currentServerUrlOrDefault("https://user:secret@api.example.com").isSuccess)
        assertFalse(repository.currentServerUrlOrDefault("https://api.example.com?token=secret").isSuccess)
        assertFalse(repository.currentServerUrlOrDefault("https://api.example.com#section").isSuccess)
        assertFalse(repository.currentServerUrlOrDefault("https://api.example.com/api/v1").isSuccess)
    }

    @Test
    fun rejectsMissingHostsAndInvalidPorts() {
        assertFalse(repository.currentServerUrlOrDefault("https://").isSuccess)
        assertFalse(repository.currentServerUrlOrDefault("https://api.example.com:0").isSuccess)
        assertFalse(repository.currentServerUrlOrDefault("https://api.example.com:70000").isSuccess)
    }

    @Test
    fun debugBuildDefaultsToIsolatedStagingTestApiInsteadOfProduction() {
        assertEquals(
            "https://foliovault-staging-test-api.onrender.com",
            VaultRepository.DEFAULT_PLACEHOLDER_URL,
        )
    }
}

