package com.example.security

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.VaultRepository
import com.example.data.VaultResult
import com.example.security.BindingCipher
import com.example.security.PersistedDeviceBinding
import com.example.security.PersistedGlobalDeviceBanMarker
import com.example.security.SecureBindingStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecureBindingStoreRecoveryTest {

    private class FaultInjectingPreferencesDataStore(
        private val delegate: DataStore<Preferences>,
        var failReads: Boolean = false,
        var failWrites: Boolean = false,
    ) : DataStore<Preferences> {
        override val data: Flow<Preferences>
            get() = if (failReads) {
                flow { throw IOException("Simulated DataStore read failure.") }
            } else {
                delegate.data
            }

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences {
            if (failWrites) throw IOException("Simulated DataStore write failure.")
            return delegate.updateData(transform)
        }
    }

    private class RecordingDeviceSigningBackend : DeviceSigningBackend {
        val deletedAliases = mutableListOf<String>()

        private fun metadata(alias: String) = DeviceKeyMetadata(
            alias = alias,
            publicKeySpkiB64 = "AA==",
            fingerprint = "A1B2C3D4E5F60708",
            securityLevel = KeySecurityLevel.TEE,
        )

        override fun getOrCreateDeviceKey(alias: String): DeviceKeyMetadata = metadata(alias)

        override fun getExistingDeviceKey(alias: String): DeviceKeyMetadata = metadata(alias)

        override fun signPayload(payload: ByteArray, alias: String): String = "test-signature"

        override fun deleteDeviceKey(alias: String) {
            deletedAliases += alias
        }
    }

    private class ToggleBindingCipher : BindingCipher {
        var failEncrypt: Boolean = false

        override fun encrypt(plaintext: ByteArray): String {
            check(!failEncrypt) { "Simulated encrypted-store write failure." }
            return Base64.encodeToString(plaintext, Base64.NO_WRAP)
        }

        override fun decrypt(encodedPayload: String): ByteArray =
            Base64.decode(encodedPayload, Base64.NO_WRAP)

        override fun resetKey() = Unit
    }

    private val serverUrl = "https://owner.example.com"
    private val fingerprint = "A1B2C3D4E5F60708"

    private fun binding(
        documentId: String,
        title: String = documentId,
        isGlobalBanRevoked: Boolean = false,
    ) = PersistedDeviceBinding(
        serverUrl = serverUrl,
        deviceId = "device-$documentId",
        documentId = documentId,
        activationRef = "activation-$documentId",
        recipientLabel = "Recipient",
        documentTitle = title,
        ownerNote = "",
        pageCount = 2,
        keyFingerprint = fingerprint,
        keySecurityLevel = "TEE",
        keyAlias = "test-key-$documentId",
        isGlobalBanRevoked = isGlobalBanRevoked,
    )

    private suspend fun clearPreviousState(
        store: SecureBindingStore,
        cipher: ToggleBindingCipher,
    ) {
        cipher.failEncrypt = false
        val marker = store.loadGlobalDeviceBanMarker()
        if (marker != null) {
            store.saveBindingAfterGlobalBanRecovery(
                binding(documentId = "test-cleanup-recovery"),
                marker,
            )
        }
        store.clearBinding()
    }

    @Test
    fun globalBanMarkerSurvivesStoreRecreationAndRevokesAllMatchingGrants() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)

        try {
            store.saveBinding(binding("document-one"))
            store.saveBinding(binding("document-two"))

            store.markGlobalDeviceBan(serverUrl, fingerprint)

            // A new SecureBindingStore instance represents process/activity recreation:
            // the installation marker and encrypted grant tombstones must remain durable.
            val recreatedStore = SecureBindingStore(context, cipher)
            val marker = recreatedStore.loadGlobalDeviceBanMarker()
            assertEquals(serverUrl, marker?.serverUrl)
            assertEquals(fingerprint, marker?.keyFingerprint)

            val grants = recreatedStore.loadBindings().associateBy { it.documentId }
            assertTrue(grants.getValue("document-one").isGlobalBanRevoked)
            assertTrue(grants.getValue("document-two").isGlobalBanRevoked)
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun markerRemainsDurableWhenBestEffortGrantRelabelWriteFails() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)

        try {
            store.saveBinding(binding("document-before-failure"))
            cipher.failEncrypt = true

            // markGlobalDeviceBan writes its authoritative marker first. Failure of
            // the later encrypted-label transaction must not remove that marker.
            store.markGlobalDeviceBan(serverUrl, fingerprint)

            cipher.failEncrypt = false
            val recreatedStore = SecureBindingStore(context, cipher)
            val marker = recreatedStore.loadGlobalDeviceBanMarker()
            assertEquals(serverUrl, marker?.serverUrl)
            assertEquals(fingerprint, marker?.keyFingerprint)
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun failedAtomicRecoverySaveLeavesMarkerAndOldGrantTombstoneIntact() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)

        try {
            val old = binding("document-old")
            store.saveBinding(old)
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val marker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Global ban marker was not persisted.")

            cipher.failEncrypt = true
            assertThrows(IllegalStateException::class.java) {
                runBlocking {
                    store.saveBindingAfterGlobalBanRecovery(
                        binding("document-new"),
                        marker,
                    )
                }
            }

            cipher.failEncrypt = false
            val recreatedStore = SecureBindingStore(context, cipher)
            assertEquals(marker, recreatedStore.loadGlobalDeviceBanMarker())
            assertTrue(
                recreatedStore.loadBindings()
                    .single { it.documentId == "document-old" }
                    .isGlobalBanRevoked,
            )
            assertFalse(
                recreatedStore.loadBindings().any { it.documentId == "document-new" },
            )
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun successfulRecoveryTombstonesEveryOldGrantAndActivatesOnlyNewGrant() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)

        try {
            store.saveBinding(binding("document-old-one"))
            store.saveBinding(binding("document-old-two"))
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val marker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Global ban marker was not persisted.")

            store.saveBindingAfterGlobalBanRecovery(
                binding("document-new"),
                marker,
            )

            assertNull(store.loadGlobalDeviceBanMarker())
            val grants = store.loadBindings().associateBy { it.documentId }
            assertTrue(grants.getValue("document-old-one").isGlobalBanRevoked)
            assertTrue(grants.getValue("document-old-two").isGlobalBanRevoked)
            assertFalse(grants.getValue("document-new").isGlobalBanRevoked)
            assertEquals(setOf("document-old-one", "document-old-two", "document-new"), grants.keys)
        } finally {
            clearPreviousState(store, cipher)
        }
    }



    @Test
    fun aNewGlobalBanAfterSuccessfulRecoveryPersistsAgainAndRevokesRecoveredGrant() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)

        try {
            store.saveBinding(binding("document-before-first-ban"))
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val firstMarker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("First global-ban marker was not persisted.")

            store.saveBindingAfterGlobalBanRecovery(
                binding("document-after-first-recovery"),
                firstMarker,
            )
            assertNull(store.loadGlobalDeviceBanMarker())

            // A later server-confirmed ban must create a fresh durable marker and
            // revoke the grant created by the earlier successful recovery.
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val recreatedStore = SecureBindingStore(context, cipher)
            val secondMarker = recreatedStore.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Re-ban marker was not persisted.")
            assertEquals(firstMarker.serverUrl, secondMarker.serverUrl)
            assertEquals(firstMarker.keyFingerprint, secondMarker.keyFingerprint)
            assertTrue(
                recreatedStore.loadBindings()
                    .single { it.documentId == "document-after-first-recovery" }
                    .isGlobalBanRevoked,
            )
        } finally {
            clearPreviousState(store, cipher)
        }
    }



    @Test
    fun unlinkAndLocalGrantResetNeverClearInstallationWideBanMarker() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)

        try {
            store.saveBinding(binding("document-before-reset"))
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val marker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Global-ban marker was not persisted.")

            // User unlink and local grant cleanup are not Owner unban operations.
            store.clearBinding()
            assertEquals(marker, store.loadGlobalDeviceBanMarker())
            assertTrue(store.loadBindings().isEmpty())

            store.saveBinding(binding("document-before-vault-reset"))
            store.resetUnrecoverableLocalData()

            val recreatedStore = SecureBindingStore(context, cipher)
            assertEquals(marker, recreatedStore.loadGlobalDeviceBanMarker())
            assertTrue(recreatedStore.loadBindings().isEmpty())
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun invalidGlobalBanIdentityCannotCreateARecoveryMarker() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)

        try {
            assertThrows(GlobalDeviceBanMarkerUnavailableException::class.java) {
                runBlocking { store.markGlobalDeviceBan(serverUrl, "not-a-fingerprint") }
            }
            assertNull(store.loadGlobalDeviceBanMarker())
        } finally {
            clearPreviousState(store, cipher)
        }
    }



    @Test
    fun dataStoreReadFailureIsReportedAsUnavailableAndPreservesFailClosedMarker() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val backingStore = context.folioVaultDataStore
        val normalStore = SecureBindingStore(context, cipher, backingStore)
        clearPreviousState(normalStore, cipher)

        try {
            normalStore.markGlobalDeviceBan(serverUrl, fingerprint)
            val expectedMarker = normalStore.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Global-ban marker was not persisted.")

            val failingStore = SecureBindingStore(
                context,
                cipher,
                FaultInjectingPreferencesDataStore(backingStore, failReads = true),
            )
            assertThrows(GlobalDeviceBanMarkerUnavailableException::class.java) {
                runBlocking { failingStore.loadGlobalDeviceBanMarker() }
            }

            assertEquals(expectedMarker, normalStore.loadGlobalDeviceBanMarker())
        } finally {
            clearPreviousState(normalStore, cipher)
        }
    }

    @Test
    fun dataStoreWriteFailureIsPropagatedAndDoesNotPretendTheBanWasPersisted() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val backingStore = context.folioVaultDataStore
        val normalStore = SecureBindingStore(context, cipher, backingStore)
        clearPreviousState(normalStore, cipher)

        try {
            val failingStore = SecureBindingStore(
                context,
                cipher,
                FaultInjectingPreferencesDataStore(backingStore, failWrites = true),
            )
            assertThrows(IOException::class.java) {
                runBlocking { failingStore.markGlobalDeviceBan(serverUrl, fingerprint) }
            }
            assertNull(normalStore.loadGlobalDeviceBanMarker())
        } finally {
            clearPreviousState(normalStore, cipher)
        }
    }



    @Test
    fun unlinkingLastGrantDuringGlobalBanRetainsOriginalSigningKey() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        val keyManager = RecordingDeviceSigningBackend()
        val repository = VaultRepository(store, keyManager, InMemoryTokenVault())
        clearPreviousState(store, cipher)

        val grant = binding("document-unlink-during-ban")
        try {
            store.saveBinding(grant)
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val marker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Global-ban marker was not persisted.")

            repository.unlinkBinding(grant)

            assertTrue(store.loadBindings().isEmpty())
            assertEquals(marker, store.loadGlobalDeviceBanMarker())
            assertTrue(
                "The signing key must be retained for key-bound global-ban recovery.",
                keyManager.deletedAliases.isEmpty(),
            )
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun unrecoverableLocalVaultResetIsRejectedWhileGlobalBanMarkerExists() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        val keyManager = RecordingDeviceSigningBackend()
        val repository = VaultRepository(store, keyManager, InMemoryTokenVault())
        clearPreviousState(store, cipher)

        val grant = binding("document-reset-during-ban")
        try {
            store.saveBinding(grant)
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val marker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Global-ban marker was not persisted.")

            assertThrows(GlobalDeviceBanMarkerMismatchException::class.java) {
                runBlocking {
                    repository.resetUnrecoverableLocalRecipientVault(
                        LocalRecoveryPendingReason.DATA_UNAVAILABLE,
                    )
                }
            }

            assertEquals(marker, store.loadGlobalDeviceBanMarker())
            assertEquals(listOf(grant.copy(isGlobalBanRevoked = true)), store.loadBindings())
            assertNull(repository.pendingLocalRecoveryReason())
            assertTrue(keyManager.deletedAliases.isEmpty())
        } finally {
            clearPreviousState(store, cipher)
        }
    }


    @Test
    fun legacyGlobalBanMarkerWithoutGenerationIdRemainsReadableAndIsUpgradedOnReban() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)
        val markerKey = stringPreferencesKey("global_device_ban_marker_v1")
        try {
            // Previous app versions serialized only serverUrl and keyFingerprint.
            context.folioVaultDataStore.edit {
                it[markerKey] =
                    """{"serverUrl":"$serverUrl","keyFingerprint":"$fingerprint"}"""
            }
            val legacy = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Legacy global-ban marker was not restored.")
            assertEquals(serverUrl, legacy.serverUrl)
            assertEquals(fingerprint, legacy.keyFingerprint)
            assertTrue(legacy.markerId.isEmpty())

            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val upgraded = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Re-ban did not persist the generation marker.")
            assertTrue(upgraded.markerId.isNotBlank())
            assertTrue(upgraded.markerId != legacy.markerId)

            assertThrows(GlobalDeviceBanMarkerMismatchException::class.java) {
                runBlocking {
                    store.saveBindingAfterGlobalBanRecovery(
                        binding("document-stale-legacy-recovery"),
                        legacy,
                    )
                }
            }
            assertEquals(upgraded, store.loadGlobalDeviceBanMarker())
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun malformedPersistedMarkerFailsClosedAsUnavailable() {
        runBlocking {
            val context = RuntimeEnvironment.getApplication()
            val cipher = ToggleBindingCipher()
            val store = SecureBindingStore(context, cipher)
            val markerKey = stringPreferencesKey("global_device_ban_marker_v1")
            val preferences = context.folioVaultDataStore

            try {
                preferences.edit { it[markerKey] = "{not-valid-json" }
                assertThrows(GlobalDeviceBanMarkerUnavailableException::class.java) {
                    runBlocking { store.loadGlobalDeviceBanMarker() }
                }
                preferences.edit {
                    it[markerKey] =
                        """{"serverUrl":"$serverUrl","keyFingerprint":"$fingerprint","markerId":"not-a-uuid"}"""
                }
                assertThrows(GlobalDeviceBanMarkerUnavailableException::class.java) {
                    runBlocking { store.loadGlobalDeviceBanMarker() }
                }
            } finally {
                preferences.edit { it.remove(markerKey) }
                store.clearBinding()
            }
        }
    }

    @Test
    fun recoveryMarkerMismatchFailsClosedAndPreservesMarker() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)

        try {
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val marker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Global ban marker was not persisted.")
            val mismatched = marker.copy(keyFingerprint = "0011223344556677")

            assertThrows(GlobalDeviceBanMarkerMismatchException::class.java) {
                runBlocking {
                    store.saveBindingAfterGlobalBanRecovery(
                        binding("document-mismatch"),
                        mismatched,
                    )
                }
            }
            assertEquals(marker, store.loadGlobalDeviceBanMarker())
            assertFalse(store.loadBindings().any { it.documentId == "document-mismatch" })
        } finally {
            clearPreviousState(store, cipher)
        }
    }


    @Test
    fun failedReplacementPromotionPreservesOriginalPendingAuthorizationAndIntent() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val normalStore = SecureBindingStore(context, cipher)
        normalStore.clearPendingDeviceAttestation()
        val original = com.example.security.PersistedPendingDeviceAttestation(
            serverUrl = serverUrl,
            activationCodeSha256 = "a".repeat(64),
            challengeId = "12345678-1234-1234-1234-123456789012",
            challengeB64 = Base64.encodeToString(ByteArray(32) { 1 }, Base64.NO_WRAP),
            expiresAtEpochSeconds = 1_000L,
        )
        val replacementIntent = original.copy(
            activationCodeSha256 = "b".repeat(64),
            challengeId = "22345678-1234-1234-1234-123456789012",
            challengeB64 = Base64.encodeToString(ByteArray(32) { 2 }, Base64.NO_WRAP),
            expiresAtEpochSeconds = 2_000L,
            replacementSourceKeyFingerprint = fingerprint,
            replacementSourcePublicKeySpkiB64 = Base64.encodeToString(ByteArray(65) { 3 }, Base64.NO_WRAP),
        )
        val completed = replacementIntent.copy(
            publicKeySpkiB64 = Base64.encodeToString(ByteArray(65) { 7 }, Base64.NO_WRAP),
            keyFingerprint = "1122334455667788",
            keySecurityLevel = "TEE",
            certificateChainB64 = listOf(
                Base64.encodeToString("leaf".toByteArray(), Base64.NO_WRAP),
                Base64.encodeToString("root".toByteArray(), Base64.NO_WRAP),
            ),
            replacementSourceKeyFingerprint = null,
            replacementSourcePublicKeySpkiB64 = null,
        )

        try {
            normalStore.savePendingDeviceAttestation(original)
            normalStore.savePendingDeviceAttestationReplacement(replacementIntent)
            val failingStore = SecureBindingStore(
                context,
                cipher,
                FaultInjectingPreferencesDataStore(context.folioVaultDataStore, failWrites = true),
            )
            assertThrows(Exception::class.java) {
                runBlocking { failingStore.promotePendingDeviceAttestationReplacement(completed) }
            }
            assertEquals(original, normalStore.loadPendingDeviceAttestation())
            assertEquals(replacementIntent, normalStore.loadPendingDeviceAttestationReplacement())
        } finally {
            normalStore.clearPendingDeviceAttestation()
            normalStore.clearBinding()
        }
    }

    @Test
    fun protectedRecipientBanResponsePersistsMarkerAndClearsEveryInMemoryToken() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        val tokenVault = InMemoryTokenVault()
        val repository = VaultRepository(store, RecordingDeviceSigningBackend(), tokenVault)
        clearPreviousState(store, cipher)

        val firstGrant = binding("document-protected-ban-one")
        val secondGrant = binding("document-protected-ban-two")
        try {
            store.saveBinding(firstGrant)
            store.saveBinding(secondGrant)
            val tokenExpiry = System.currentTimeMillis() / 1000L + 3_600L
            tokenVault.setRecipientToken(firstGrant.deviceId, "first-recipient-token", tokenExpiry)
            tokenVault.setRecipientToken(secondGrant.deviceId, "second-recipient-token", tokenExpiry)

            val result = repository.persistGlobalBanOnRecipientFailure(
                firstGrant,
                VaultResult.Failure(
                    code = "DEVICE_POLICY_BANNED",
                    message = "This device is blocked by the Owner.",
                    httpStatus = 403,
                ),
            )

            assertEquals("DEVICE_POLICY_BANNED", result.code)
            val marker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Global-ban marker was not persisted.")
            assertEquals(serverUrl, marker.serverUrl)
            assertEquals(fingerprint, marker.keyFingerprint)
            assertTrue(marker.markerId.isNotBlank())
            assertTrue(store.loadBindings().all { it.isGlobalBanRevoked })
            assertNull(tokenVault.recipientToken(firstGrant.deviceId))
            assertNull(tokenVault.recipientToken(secondGrant.deviceId))
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun protectedRecipientBanResponseClearsMemoryTokensWhenMarkerWriteFails() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val normalStore = SecureBindingStore(context, cipher)
        clearPreviousState(normalStore, cipher)

        val grant = binding("document-protected-ban-storage-failure")
        try {
            normalStore.saveBinding(grant)
            val tokenVault = InMemoryTokenVault()
            tokenVault.setRecipientToken(
                grant.deviceId,
                "recipient-token",
                System.currentTimeMillis() / 1000L + 3_600L,
            )
            val failingStore = SecureBindingStore(
                context,
                cipher,
                FaultInjectingPreferencesDataStore(context.folioVaultDataStore, failWrites = true),
            )
            val repository = VaultRepository(failingStore, RecordingDeviceSigningBackend(), tokenVault)

            val result = repository.persistGlobalBanOnRecipientFailure(
                grant,
                VaultResult.Failure(
                    code = "DEVICE_POLICY_BANNED",
                    message = "This device is blocked by the Owner.",
                    httpStatus = 403,
                ),
            )

            assertEquals("GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED", result.code)
            assertNull(tokenVault.recipientToken(grant.deviceId))
            assertNull(normalStore.loadGlobalDeviceBanMarker())
        } finally {
            clearPreviousState(normalStore, cipher)
        }
    }
}


    @Test
    fun lateTokenPublicationCannotReopenRecipientAccessAfterGlobalBan() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)
        val tokenVault = InMemoryTokenVault()
        val repository = VaultRepository(store, RecordingDeviceSigningBackend(), tokenVault)
        val grant = binding("document-late-token")
        val expiry = System.currentTimeMillis() / 1000L + 3_600L
        try {
            store.saveBinding(grant)
            tokenVault.setRecipientToken(grant.deviceId, "old-token", expiry)
            assertTrue(repository.persistGlobalDeviceBan(grant) is VaultResult.Success)

            val late = repository.publishRecipientTokenIfAllowed(
                grant,
                "late-renewal-token",
                expiry + 600L,
            )
            assertTrue(late is VaultResult.Failure)
            assertEquals("DEVICE_POLICY_BANNED", (late as VaultResult.Failure).code)
            assertNull(tokenVault.recipientToken(grant.deviceId))
            assertEquals(grant.keyFingerprint, store.loadGlobalDeviceBanMarker()?.keyFingerprint)
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun staleSuccessfulRecipientResponseIsDiscardedWhenBanArrivesInFlight() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)
        val tokenVault = InMemoryTokenVault()
        val repository = VaultRepository(store, RecordingDeviceSigningBackend(), tokenVault)
        val grant = binding("document-stale-response")
        try {
            store.saveBinding(grant)
            val result = repository.safeRecipientApiCall(grant) {
                // Deterministically model another concurrent Recipient request
                // receiving DEVICE_POLICY_BANNED while this request is in flight.
                assertTrue(repository.persistGlobalDeviceBan(grant) is VaultResult.Success)
                retrofit2.Response.success("stale-protected-response")
            }
            assertTrue(result is VaultResult.Failure)
            assertEquals("DEVICE_POLICY_BANNED", (result as VaultResult.Failure).code)
            assertNull(tokenVault.recipientToken(grant.deviceId))
            assertNotNull(store.loadGlobalDeviceBanMarker())
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun activeGlobalBanBlocksEveryRecipientServerBeforeApiDispatch() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)
        val tokenVault = InMemoryTokenVault()
        val repository = VaultRepository(store, RecordingDeviceSigningBackend(), tokenVault)
        val differentServerGrant = binding("document-other-server").copy(
            serverUrl = "https://independent-server.example.com",
            keyFingerprint = "1122334455667788",
        )
        var apiDispatched = false
        try {
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            tokenVault.setRecipientToken(
                differentServerGrant.deviceId,
                "stale-other-server-token",
                System.currentTimeMillis() / 1000L + 3_600L,
            )

            val result = repository.safeRecipientApiCall(differentServerGrant) {
                apiDispatched = true
                retrofit2.Response.success("must-not-be-returned")
            }
            assertTrue(result is VaultResult.Failure)
            assertEquals("DEVICE_POLICY_BANNED", (result as VaultResult.Failure).code)
            assertFalse(apiDispatched)
            assertNull(tokenVault.recipientToken(differentServerGrant.deviceId))
        } finally {
            clearPreviousState(store, cipher)
        }
    }

    @Test
    fun newerRebanGenerationCannotBeClearedByOlderRecoveryAttempt() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val cipher = ToggleBindingCipher()
        val store = SecureBindingStore(context, cipher)
        clearPreviousState(store, cipher)
        val oldGrant = binding("document-old-ban")
        try {
            store.saveBinding(oldGrant)
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val firstMarker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Initial marker missing.")
            store.markGlobalDeviceBan(serverUrl, fingerprint)
            val newerMarker = store.loadGlobalDeviceBanMarker()
                ?: throw AssertionError("Replacement marker missing.")
            assertFalse(firstMarker.markerId == newerMarker.markerId)

            assertThrows(GlobalDeviceBanMarkerMismatchException::class.java) {
                runBlocking {
                    store.saveBindingAfterGlobalBanRecovery(
                        binding("document-stale-recovery"),
                        firstMarker,
                    )
                }
            }
            assertEquals(newerMarker, store.loadGlobalDeviceBanMarker())
            assertTrue(store.loadBindings().single().isGlobalBanRevoked)
        } finally {
            clearPreviousState(store, cipher)
        }
    }
