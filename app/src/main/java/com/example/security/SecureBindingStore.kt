package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.GeneralSecurityException
import java.security.InvalidKeyException
import java.security.UnrecoverableKeyException
import java.util.UUID
import android.security.keystore.KeyPermanentlyInvalidatedException
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.IllegalBlockSizeException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

internal val Context.folioVaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "foliovault_encrypted_prefs")

@Serializable
data class PersistedDeviceBinding(
    val serverUrl: String,
    val deviceId: String,
    val documentId: String,
    val activationRef: String,
    val recipientLabel: String,
    val documentTitle: String,
    val ownerNote: String,
    val pageCount: Int,
    val keyFingerprint: String,
    val keySecurityLevel: String,
    val keyAlias: String,
    val folderId: String? = null,
    val folderName: String? = null,
    val isGlobalBanRecoveryPending: Boolean = false,
    val isGlobalBanRevoked: Boolean = false,
)

@Serializable
data class PersistedOwnerUploadRequestId(
    val identityFingerprint: String,
    val requestId: String,
)
@Serializable
data class PersistedGlobalDeviceBanMarker(
    val serverUrl: String,
    val keyFingerprint: String,
    // Distinguishes a newer re-ban event from an older recovery attempt that
    // already captured the same server/key identity.
    val markerId: String = "",
)

/**
 * Recoverable first-activation attestation state. The activation code itself is never stored;
 * only a one-way local digest associates this pending proof with the code re-entered by the user.
 * The complete object is encrypted by BindingCipher before it reaches DataStore.
 */
@Serializable
data class PersistedPendingDeviceAttestation(
    val serverUrl: String,
    val activationCodeSha256: String,
    val challengeId: String,
    val challengeB64: String,
    val expiresAtEpochSeconds: Long,
    val publicKeySpkiB64: String? = null,
    val keyFingerprint: String? = null,
    val keySecurityLevel: String? = null,
    val certificateChainB64: List<String> = emptyList(),
    // false means this registered key needs proof-of-possession only; its original
    // server-verified/legacy trust state is carried by the existing backend binding.
    val requiresCertificateAttestation: Boolean = true,
    // Present only in the separate encrypted replacement-intent slot. It identifies
    // the stale alias which may be deleted after the new challenge is durably saved.
    val replacementSourceKeyFingerprint: String? = null,
    // Require the full SPKI as well as the shortened fingerprint before deleting the source alias.
    val replacementSourcePublicKeySpkiB64: String? = null,
)

class LocalBindingKeyUnavailableException(
    message: String = "The local encrypted vault key is missing or permanently unavailable.",
    cause: Throwable? = null,
) : GeneralSecurityException(message, cause)

class LocalBindingDataUnavailableException(
    message: String = "The saved encrypted Recipient grant data is corrupted or cannot be verified.",
    cause: Throwable? = null,
) : GeneralSecurityException(message, cause)

class LocalBindingRecordNoLongerExistsException(
    message: String = "The local document binding was removed while the operation was in progress.",
) : IllegalStateException(message)

class GlobalDeviceBanMarkerUnavailableException(
    message: String = "The saved installation-wide device restriction cannot be verified. Access remains blocked.",
    cause: Throwable? = null,
) : GeneralSecurityException(message, cause)

class GlobalDeviceBanMarkerMismatchException(
    message: String = "The local device recovery identity does not match the saved installation restriction.",
) : GeneralSecurityException(message)

enum class LocalRecoveryPendingReason {
    KEY_UNAVAILABLE,
    DATA_UNAVAILABLE,
    UNKNOWN,
}

interface BindingCipher {
    fun encrypt(plaintext: ByteArray): String
    fun decrypt(encodedPayload: String): ByteArray
    fun resetKey()
}

class AndroidKeystoreAesGcmCipher(
    private val alias: String = "foliovault_binding_aes_v1",
) : BindingCipher {

    override fun encrypt(plaintext: ByteArray): String {
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        return try {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext)
            val combined = ByteArray(1 + iv.size + ciphertext.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (error: Exception) {
            if (
                error is KeyPermanentlyInvalidatedException ||
                error is UnrecoverableKeyException ||
                error is InvalidKeyException
            ) {
                throw LocalBindingKeyUnavailableException(cause = error)
            }
            throw error
        }
    }

    override fun decrypt(encodedPayload: String): ByteArray {
        val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
        require(combined.size > 13) { "Corrupted encrypted binding payload." }
        val ivLen = combined[0].toInt() and 0xFF
        require(ivLen in 12..16 && combined.size > 1 + ivLen) { "Invalid GCM IV length." }
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
        val secretKey = getExistingKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        return try {
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            cipher.doFinal(ciphertext)
        } catch (error: Exception) {
            if (
                error is KeyPermanentlyInvalidatedException ||
                error is UnrecoverableKeyException ||
                error is InvalidKeyException
            ) {
                throw LocalBindingKeyUnavailableException(cause = error)
            }
            throw error
        }
    }

    override fun resetKey() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(alias)) keyStore.deleteEntry(alias)
    }

    private fun getExistingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return try {
            keyStore.getKey(alias, null) as? SecretKey
                ?: throw LocalBindingKeyUnavailableException()
        } catch (error: Exception) {
            if (
                error is LocalBindingKeyUnavailableException ||
                error is KeyPermanentlyInvalidatedException ||
                error is UnrecoverableKeyException ||
                error is InvalidKeyException
            ) {
                if (error is LocalBindingKeyUnavailableException) throw error
                throw LocalBindingKeyUnavailableException(cause = error)
            }
            throw error
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = try {
            keyStore.getKey(alias, null) as? SecretKey
        } catch (error: Exception) {
            if (
                error is KeyPermanentlyInvalidatedException ||
                error is UnrecoverableKeyException ||
                error is InvalidKeyException
            ) {
                throw LocalBindingKeyUnavailableException(cause = error)
            }
            throw error
        }
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

/**
 * Persists only non-token device binding metadata encrypted via Android Keystore AES-256-GCM.
 * Recipient 24h access tokens and Owner session tokens are NEVER persisted here (RAM only).
 */
class SecureBindingStore(
    private val context: Context,
    private val cipher: BindingCipher = AndroidKeystoreAesGcmCipher(),
    private val dataStore: DataStore<Preferences> = context.folioVaultDataStore,
    private val ownerUploadRequestCipher: BindingCipher = if (cipher is AndroidKeystoreAesGcmCipher) {
        AndroidKeystoreAesGcmCipher("foliovault_owner_upload_requests_v1")
    } else cipher,
) {
    private val json = Json { ignoreUnknownKeys = true }

    // v2 stores an encrypted list so one Android device can hold independent grants for
    // multiple documents. The v1 key is retained only for one-time migration.
    private val encryptedBindingsKey = stringPreferencesKey("encrypted_device_bindings_v2")
    private val legacyEncryptedBindingKey = stringPreferencesKey("encrypted_device_binding_v1")
    private val lastServerUrlKey = stringPreferencesKey("last_server_url_v1")
    private val localRecoveryPendingKey = stringPreferencesKey("recipient_local_recovery_pending_v1")
    private val globalDeviceBanMarkerKey = stringPreferencesKey("global_device_ban_marker_v1")
    private val pendingDeviceAttestationKey = stringPreferencesKey("pending_device_attestation_v1")
    private val pendingDeviceAttestationReplacementKey =
        stringPreferencesKey("pending_device_attestation_replacement_v1")
    private val ownerUploadRequestIdsKey = stringPreferencesKey("owner_upload_request_ids_v1")

    suspend fun savePendingDeviceAttestation(pending: PersistedPendingDeviceAttestation) {
        validatePendingDeviceAttestation(pending)
        val encrypted = encryptPendingDeviceAttestationRecord(pending)
        dataStore.edit { prefs ->
            prefs[pendingDeviceAttestationKey] = encrypted
        }
    }

    suspend fun loadPendingDeviceAttestation(): PersistedPendingDeviceAttestation? =
        loadPendingDeviceAttestationRecord(
            pendingDeviceAttestationKey,
            "The pending Android attestation record",
        )

    /**
     * Save a replacement challenge separately. The previous pending record remains
     * encrypted and recoverable until the replacement key and certificate metadata
     * have been saved and atomically promoted.
     */
    suspend fun savePendingDeviceAttestationReplacement(pending: PersistedPendingDeviceAttestation) {
        validatePendingDeviceAttestation(pending)
        if (!pending.requiresCertificateAttestation) {
            validateCompletePendingDeviceAttestation(pending)
        }
        val encrypted = encryptPendingDeviceAttestationRecord(pending)
        dataStore.edit { prefs ->
            prefs[pendingDeviceAttestationReplacementKey] = encrypted
        }
    }

    suspend fun loadPendingDeviceAttestationReplacement(): PersistedPendingDeviceAttestation? =
        loadPendingDeviceAttestationRecord(
            pendingDeviceAttestationReplacementKey,
            "The pending Android attestation replacement record",
        )

    /**
     * Atomically make a fully persisted replacement the active pending challenge.
     * If encryption or the DataStore transaction fails, the original record and
     * replacement intent both remain available for process-death recovery.
     */
    suspend fun promotePendingDeviceAttestationReplacement(pending: PersistedPendingDeviceAttestation) {
        validateCompletePendingDeviceAttestation(pending)
        require(
            pending.replacementSourceKeyFingerprint == null &&
                pending.replacementSourcePublicKeySpkiB64 == null,
        ) {
            "A promoted attestation record cannot retain stale source-key identity metadata."
        }
        val encrypted = encryptPendingDeviceAttestationRecord(pending)
        dataStore.edit { prefs ->
            val encodedReplacement = prefs[pendingDeviceAttestationReplacementKey]
                ?: throw IllegalStateException("No encrypted attestation replacement intent exists.")
            val storedReplacement = decodePendingDeviceAttestationRecord(
                encodedReplacement,
                "The pending Android attestation replacement record",
            )
            check(
                storedReplacement.activationCodeSha256 == pending.activationCodeSha256 &&
                    storedReplacement.challengeId == pending.challengeId,
            ) {
                "The attestation replacement intent changed before promotion."
            }
            prefs[pendingDeviceAttestationKey] = encrypted
            prefs.remove(pendingDeviceAttestationReplacementKey)
        }
    }

    suspend fun clearPendingDeviceAttestation() {
        dataStore.edit { prefs ->
            prefs.remove(pendingDeviceAttestationKey)
            prefs.remove(pendingDeviceAttestationReplacementKey)
        }
    }

    private fun encryptPendingDeviceAttestationRecord(
        pending: PersistedPendingDeviceAttestation,
    ): String {
        val serialized = json.encodeToString(pending).toByteArray(StandardCharsets.UTF_8)
        return try {
            cipher.encrypt(serialized)
        } finally {
            serialized.fill(0)
        }
    }

    private suspend fun loadPendingDeviceAttestationRecord(
        recordKey: Preferences.Key<String>,
        description: String,
    ): PersistedPendingDeviceAttestation? {
        val encoded = dataStore.data.first()[recordKey] ?: return null
        return decodePendingDeviceAttestationRecord(encoded, description)
    }

    private fun decodePendingDeviceAttestationRecord(
        encoded: String,
        description: String,
    ): PersistedPendingDeviceAttestation {
        val plaintext = try {
            cipher.decrypt(encoded)
        } catch (error: LocalBindingKeyUnavailableException) {
            throw error
        } catch (error: Exception) {
            throw LocalBindingDataUnavailableException(
                "$description could not be decrypted. The original device key must be preserved.",
                error,
            )
        }
        return try {
            val pending = try {
                json.decodeFromString<PersistedPendingDeviceAttestation>(
                    plaintext.toString(StandardCharsets.UTF_8),
                )
            } catch (error: Exception) {
                throw LocalBindingDataUnavailableException("$description is malformed.", error)
            }
            try {
                validatePendingDeviceAttestation(pending)
            } catch (error: Exception) {
                throw LocalBindingDataUnavailableException("$description failed validation.", error)
            }
            pending
        } finally {
            plaintext.fill(0)
        }
    }

    private fun validateCompletePendingDeviceAttestation(
        pending: PersistedPendingDeviceAttestation,
    ) {
        validatePendingDeviceAttestation(pending)
        require(!pending.publicKeySpkiB64.isNullOrBlank()) {
            "A promoted attestation record requires the saved public key."
        }
        require(!pending.keyFingerprint.isNullOrBlank()) {
            "A promoted attestation record requires the saved key fingerprint."
        }
        require(!pending.keySecurityLevel.isNullOrBlank()) {
            "A promoted attestation record requires the saved key security level."
        }
        if (pending.requiresCertificateAttestation) {
            require(pending.certificateChainB64.size in 2..8) {
                "A first-activation replacement requires the complete attestation certificate chain."
            }
        } else {
            require(pending.certificateChainB64.isEmpty()) {
                "A proof-only activation record must not retain a replacement certificate chain."
            }
        }
    }

    private fun validatePendingDeviceAttestation(pending: PersistedPendingDeviceAttestation) {
        val origin = runCatching { java.net.URI(pending.serverUrl) }.getOrNull()
        val hasSafeOriginShape = origin != null &&
            origin.userInfo == null && origin.rawQuery == null && origin.rawFragment == null &&
            (origin.rawPath.isNullOrEmpty() || origin.rawPath == "/") &&
            (origin.port == -1 || origin.port in 1..65_535)
        val remoteHttpsOrigin = hasSafeOriginShape && origin?.scheme == "https" && !origin.host.isNullOrBlank()
        val localHttpOrigin = hasSafeOriginShape && origin?.scheme == "http" &&
            origin.host in setOf("127.0.0.1", "localhost", "10.0.2.2")
        require(remoteHttpsOrigin || localHttpOrigin) {
            "Pending attestation server origin is invalid."
        }
        require(pending.activationCodeSha256.matches(Regex("^[0-9a-f]{64}$"))) {
            "Pending activation-code digest is invalid."
        }
        require(pending.challengeId.length == 36) { "Pending challenge ID is invalid." }
        require(pending.expiresAtEpochSeconds > 0) { "Pending challenge expiry is invalid." }
        val challenge = Base64.decode(pending.challengeB64, Base64.DEFAULT)
        try {
            require(challenge.size == 32) { "Pending attestation challenge must be 32 bytes." }
        } finally {
            challenge.fill(0)
        }
        require(pending.certificateChainB64.isEmpty() || pending.certificateChainB64.size in 2..8) {
            "Pending attestation certificate chain length is invalid."
        }
        require(pending.certificateChainB64.all { it.isNotBlank() && it.length <= 20_000 }) {
            "Pending attestation certificate exceeds its input limit."
        }
        require(pending.publicKeySpkiB64 == null || pending.publicKeySpkiB64.length in 40..2048) {
            "Pending attestation public key is invalid."
        }
        require(pending.keyFingerprint == null || pending.keyFingerprint.matches(Regex("^[0-9A-Fa-f]{16}$"))) {
            "Pending attestation key fingerprint is invalid."
        }
        require(
            pending.replacementSourceKeyFingerprint == null ||
                pending.replacementSourceKeyFingerprint.matches(Regex("^[0-9A-Fa-f]{16}$")),
        ) {
            "Pending attestation replacement source fingerprint is invalid."
        }
        require(
            (pending.replacementSourceKeyFingerprint == null) ==
                (pending.replacementSourcePublicKeySpkiB64 == null),
        ) {
            "Pending attestation replacement fingerprint and public key must be stored together."
        }
        require(
            pending.replacementSourcePublicKeySpkiB64 == null ||
                pending.replacementSourcePublicKeySpkiB64.length in 40..2048,
        ) {
            "Pending attestation replacement source public key is invalid."
        }
    }

    suspend fun markGlobalDeviceBan(serverUrl: String, keyFingerprint: String) {
        val normalizedFingerprint = keyFingerprint.trim().uppercase()
        if (serverUrl.isBlank() || !normalizedFingerprint.matches(Regex("^[0-9A-F]{16}$"))) {
            throw GlobalDeviceBanMarkerUnavailableException("The server or device signing-key identity is invalid; recovery remains blocked.")
        }
        val marker = PersistedGlobalDeviceBanMarker(
            serverUrl = serverUrl.trim().trimEnd('/'),
            keyFingerprint = normalizedFingerprint,
            markerId = UUID.randomUUID().toString(),
        )
        // Commit the installation-wide marker first. Even if encrypted grant
        // metadata is unreadable or a later re-encryption fails, startup remains
        // blocked and cannot silently discard the original device identity.
        dataStore.edit { prefs ->
            prefs[globalDeviceBanMarkerKey] = json.encodeToString(marker)
        }
        try {
            dataStore.edit { prefs ->
                val existing = try {
                    readBindings(prefs)
                } catch (_: LocalBindingKeyUnavailableException) {
                    return@edit
                } catch (_: LocalBindingDataUnavailableException) {
                    return@edit
                }
                val updated = existing.map { binding ->
                    if (
                        binding.serverUrl.trim().trimEnd('/') == marker.serverUrl &&
                        binding.keyFingerprint.equals(normalizedFingerprint, ignoreCase = true)
                    ) {
                        binding.copy(isGlobalBanRevoked = true)
                    } else {
                        binding
                    }
                }
                if (updated != existing) {
                    prefs[encryptedBindingsKey] = encryptBindings(updated)
                    prefs.remove(legacyEncryptedBindingKey)
                }
            }
        } catch (cancelled: CancellationException) {
            // The first transaction already durably wrote the marker.
            throw cancelled
        } catch (_: Exception) {
            // The marker is authoritative. A metadata-labeling failure must not
            // undo or clear it; the UI still blocks the entire installation.
        }
    }

    suspend fun loadGlobalDeviceBanMarker(): PersistedGlobalDeviceBanMarker? {
        return try {
            val raw = dataStore.data.first()[globalDeviceBanMarkerKey] ?: return null
            val marker = json.decodeFromString<PersistedGlobalDeviceBanMarker>(raw)
            val fingerprint = marker.keyFingerprint.trim().uppercase()
            val markerId = marker.markerId.trim()
            if (
                marker.serverUrl.isBlank() ||
                !fingerprint.matches(Regex("^[0-9A-F]{16}$")) ||
                (
                    markerId.isNotEmpty() &&
                        runCatching { UUID.fromString(markerId).toString() }
                            .getOrNull() != markerId.lowercase()
                )
            ) {
                throw IllegalArgumentException("Malformed global device ban marker.")
            }
            marker.copy(
                serverUrl = marker.serverUrl.trim().trimEnd('/'),
                keyFingerprint = fingerprint,
                markerId = markerId,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            throw GlobalDeviceBanMarkerUnavailableException(cause = error)
        }
    }

    /**
     * Atomically persists the server-confirmed recovery binding and removes the
     * durable ban marker. Any marker mismatch or encryption failure aborts both
     * writes, leaving the installation in the blocked state.
     */
    suspend fun saveBindingAfterGlobalBanRecovery(
        binding: PersistedDeviceBinding,
        expectedMarker: PersistedGlobalDeviceBanMarker,
    ) {
        dataStore.edit { prefs ->
            val rawMarker = prefs[globalDeviceBanMarkerKey]
                ?: throw GlobalDeviceBanMarkerUnavailableException(
                    "The installation-wide device restriction marker is missing; recovery cannot be finalized.",
                )
            val savedMarker = try {
                json.decodeFromString<PersistedGlobalDeviceBanMarker>(rawMarker)
            } catch (error: Exception) {
                throw GlobalDeviceBanMarkerUnavailableException(cause = error)
            }
            val fingerprint = savedMarker.keyFingerprint.trim().uppercase()
            if (
                savedMarker.serverUrl.trim().trimEnd('/') != expectedMarker.serverUrl.trim().trimEnd('/') ||
                fingerprint != expectedMarker.keyFingerprint.trim().uppercase() ||
                savedMarker.markerId.trim() != expectedMarker.markerId.trim() ||
                binding.serverUrl.trim().trimEnd('/') != savedMarker.serverUrl.trim().trimEnd('/') ||
                !binding.keyFingerprint.equals(fingerprint, ignoreCase = true)
            ) {
                throw GlobalDeviceBanMarkerMismatchException()
            }

            val existing = readBindings(prefs)
            // Re-apply the old-grant tombstones inside the same transaction that
            // clears the installation marker. This is essential when the earlier
            // best-effort metadata relabel failed but a later recovery save succeeds.
            val revokedExisting = existing.map { existingBinding ->
                if (
                    existingBinding.serverUrl.trim().trimEnd('/') == savedMarker.serverUrl.trim().trimEnd('/') &&
                    existingBinding.keyFingerprint.equals(fingerprint, ignoreCase = true)
                ) {
                    existingBinding.copy(isGlobalBanRevoked = true, isGlobalBanRecoveryPending = false)
                } else {
                    existingBinding
                }
            }
            val updated = revokedExisting.filterNot {
                it.serverUrl == binding.serverUrl && it.documentId == binding.documentId
            } + binding.copy(isGlobalBanRecoveryPending = false, isGlobalBanRevoked = false)
            prefs[encryptedBindingsKey] = encryptBindings(updated)
            prefs.remove(legacyEncryptedBindingKey)
            prefs[lastServerUrlKey] = binding.serverUrl
            // The newly encrypted grant also resolves any interrupted local-reset
            // marker that was waiting for verified local storage.
            prefs.remove(localRecoveryPendingKey)
            prefs.remove(globalDeviceBanMarkerKey)
        }
    }


    suspend fun markUnrecoverableLocalRecoveryPending(reason: LocalRecoveryPendingReason) {
        dataStore.edit { prefs ->
            prefs[localRecoveryPendingKey] = reason.name
        }
    }

    suspend fun loadUnrecoverableLocalRecoveryPending(): LocalRecoveryPendingReason? {
        val value = dataStore.data.first()[localRecoveryPendingKey] ?: return null
        return runCatching { LocalRecoveryPendingReason.valueOf(value) }
            .getOrDefault(LocalRecoveryPendingReason.UNKNOWN)
    }

    suspend fun clearUnrecoverableLocalRecoveryPending() {
        dataStore.edit { prefs ->
            prefs.remove(localRecoveryPendingKey)
        }
    }

    suspend fun saveBinding(binding: PersistedDeviceBinding) {
        dataStore.edit { prefs ->
            val existing = readBindings(prefs)
            // A replacement binding for the same document replaces its previous local grant.
            val updated = existing.filterNot {
                it.serverUrl == binding.serverUrl && it.documentId == binding.documentId
            } + binding
            prefs[encryptedBindingsKey] = encryptBindings(updated)
            prefs.remove(legacyEncryptedBindingKey)
            prefs[lastServerUrlKey] = binding.serverUrl
        }
    }

    /**
     * Updates a previously persisted grant only when the same device/document/key
     * identity is still present. This prevents an in-flight renewal or metadata
     * refresh from resurrecting a grant after local unlink or recovery reset.
     */
    suspend fun updateExistingBinding(binding: PersistedDeviceBinding) {
        dataStore.edit { prefs ->
            val existing = readBindings(prefs)
            val index = existing.indexOfFirst {
                it.deviceId == binding.deviceId &&
                    it.serverUrl == binding.serverUrl &&
                    it.documentId == binding.documentId &&
                    it.keyAlias == binding.keyAlias &&
                    it.keyFingerprint.equals(binding.keyFingerprint, ignoreCase = true)
            }
            if (index < 0) throw LocalBindingRecordNoLongerExistsException()
            val updated = existing.toMutableList()
            updated[index] = binding
            prefs[encryptedBindingsKey] = encryptBindings(updated)
            prefs.remove(legacyEncryptedBindingKey)
        }
    }

    suspend fun loadBindings(): List<PersistedDeviceBinding> {
        val preferences = dataStore.data.first()
        val currentPayload = preferences[encryptedBindingsKey]
        if (currentPayload != null) {
            return decryptBindings(currentPayload)
        }

        // Migrate the old single-binding record without ever storing it in plaintext.
        val legacyPayload = preferences[legacyEncryptedBindingKey] ?: return emptyList()
        val legacy = decryptLegacyBinding(legacyPayload)
        dataStore.edit { prefs ->
            if (prefs[encryptedBindingsKey] == null && prefs[legacyEncryptedBindingKey] == legacyPayload) {
                prefs[encryptedBindingsKey] = encryptBindings(listOf(legacy))
                prefs.remove(legacyEncryptedBindingKey)
                prefs[lastServerUrlKey] = legacy.serverUrl
            }
        }
        // Re-read after the atomic edit so a concurrent save cannot leave callers with a stale list.
        val migratedPreferences = dataStore.data.first()
        val migratedPayload = migratedPreferences[encryptedBindingsKey]
        return if (migratedPayload != null) {
            decryptBindings(migratedPayload)
        } else {
            // A concurrent unlink/clear may have removed the legacy record during migration.
            // Never resurrect the stale grant snapshot in that case.
            emptyList()
        }
    }

    suspend fun loadBinding(): PersistedDeviceBinding? = loadBindings().firstOrNull()

    suspend fun removeBinding(deviceId: String) {
        dataStore.edit { prefs ->
            val updated = readBindings(prefs).filterNot { it.deviceId == deviceId }
            if (updated.isEmpty()) {
                prefs.remove(encryptedBindingsKey)
            } else {
                prefs[encryptedBindingsKey] = encryptBindings(updated)
            }
            prefs.remove(legacyEncryptedBindingKey)
        }
    }

    suspend fun clearBinding() {
        dataStore.edit { prefs ->
            prefs.remove(encryptedBindingsKey)
            prefs.remove(legacyEncryptedBindingKey)
        }
    }

    /**
     * Explicit, destructive local-only recovery after the user confirms that the
     * encrypted local grant records cannot be recovered. Server grants are not revoked.
     */
    suspend fun resetUnrecoverableLocalData() {
        dataStore.edit { prefs ->
            prefs.remove(encryptedBindingsKey)
            prefs.remove(legacyEncryptedBindingKey)
            // Pending attestation is encrypted with the same local cipher. Remove it
            // before rotating that key; never touch the separate global-ban marker.
            prefs.remove(pendingDeviceAttestationKey)
            prefs.remove(pendingDeviceAttestationReplacementKey)
        }
        cipher.resetKey()
    }

    @Deprecated("Use resetUnrecoverableLocalData for key loss or unreadable local grant data.")
    suspend fun resetAfterKeyLoss() = resetUnrecoverableLocalData()

    private fun readBindings(preferences: Preferences): List<PersistedDeviceBinding> {
        val current = preferences[encryptedBindingsKey]
        if (current != null) return decryptBindings(current)

        val legacy = preferences[legacyEncryptedBindingKey] ?: return emptyList()
        return listOf(decryptLegacyBinding(legacy))
    }

    private fun decryptLegacyBinding(encodedPayload: String): PersistedDeviceBinding {
        val plaintext = try {
            cipher.decrypt(encodedPayload)
        } catch (error: LocalBindingKeyUnavailableException) {
            throw error
        } catch (error: LocalBindingDataUnavailableException) {
            throw error
        } catch (error: Exception) {
            if (isCorruptCipherPayload(error)) {
                throw LocalBindingDataUnavailableException(
                    "The legacy encrypted Recipient grant could not be verified. Local access is unavailable.",
                    error,
                )
            }
            throw error
        }
        return try {
            try {
                json.decodeFromString<PersistedDeviceBinding>(plaintext.toString(StandardCharsets.UTF_8))
            } catch (error: Exception) {
                if (error is SerializationException || error is IllegalArgumentException) {
                    throw LocalBindingDataUnavailableException(
                        "The legacy encrypted Recipient grant data is malformed. Local access is unavailable.",
                        error,
                    )
                }
                throw error
            }
        } finally {
            plaintext.fill(0)
        }
    }

    private fun isCorruptCipherPayload(error: Exception): Boolean =
        error is IllegalArgumentException ||
            error is BadPaddingException ||
            error is IllegalBlockSizeException

    private fun encryptBindings(bindings: List<PersistedDeviceBinding>): String {
        val serialized = json.encodeToString(bindings).toByteArray(StandardCharsets.UTF_8)
        return try {
            cipher.encrypt(serialized)
        } finally {
            serialized.fill(0)
        }
    }

    private fun decryptBindings(encodedPayload: String): List<PersistedDeviceBinding> {
        val plaintext = try {
            cipher.decrypt(encodedPayload)
        } catch (error: LocalBindingKeyUnavailableException) {
            throw error
        } catch (error: LocalBindingDataUnavailableException) {
            throw error
        } catch (error: Exception) {
            if (isCorruptCipherPayload(error)) {
                throw LocalBindingDataUnavailableException(cause = error)
            }
            throw error
        }
        return try {
            try {
                json.decodeFromString<List<PersistedDeviceBinding>>(plaintext.toString(StandardCharsets.UTF_8))
            } catch (error: Exception) {
                if (error is SerializationException || error is IllegalArgumentException) {
                    throw LocalBindingDataUnavailableException(cause = error)
                }
                throw error
            }
        } finally {
            plaintext.fill(0)
        }
    }

    /**
     * Resolve a stable per-operation request key from an opaque SHA-256 identity.
     * Only the fingerprint and UUID are persisted, encrypted with a dedicated
     * Android Keystore alias so Recipient binding-key recovery cannot erase it.
     */
    suspend fun getOrCreateOwnerUploadRequestId(identityFingerprint: String): String {
        require(identityFingerprint.matches(Regex("^[0-9a-f]{64}$"))) { "Upload identity must be a lowercase SHA-256 fingerprint." }
        var resolved: String? = null
        dataStore.edit { prefs ->
            val records = prefs[ownerUploadRequestIdsKey]?.let(::decodeOwnerUploadRequestIds).orEmpty()
            val existing = records.singleOrNull { it.identityFingerprint == identityFingerprint }
            if (existing != null) {
                resolved = existing.requestId
            } else {
                check(records.size < 256) { "Too many unresolved Owner uploads. Retry or resolve previous failed uploads before starting another." }
                val created = PersistedOwnerUploadRequestId(identityFingerprint, UUID.randomUUID().toString())
                prefs[ownerUploadRequestIdsKey] = encodeOwnerUploadRequestIds(records + created)
                resolved = created.requestId
            }
        }
        return resolved ?: throw IllegalStateException("Owner upload request identity was not persisted.")
    }

    /** Remove the stable request key only after the server has confirmed success. */
    suspend fun clearOwnerUploadRequestId(identityFingerprint: String, requestId: String): Boolean {
        require(identityFingerprint.matches(Regex("^[0-9a-f]{64}$"))) { "Upload identity must be a lowercase SHA-256 fingerprint." }
        var removed = false
        dataStore.edit { prefs ->
            val encoded = prefs[ownerUploadRequestIdsKey] ?: return@edit
            val records = decodeOwnerUploadRequestIds(encoded)
            val remaining = records.filterNot {
                it.identityFingerprint == identityFingerprint && it.requestId == requestId
            }
            if (remaining.size != records.size) {
                if (remaining.isEmpty()) prefs.remove(ownerUploadRequestIdsKey)
                else prefs[ownerUploadRequestIdsKey] = encodeOwnerUploadRequestIds(remaining)
                removed = true
            }
        }
        return removed
    }

    private fun encodeOwnerUploadRequestIds(records: List<PersistedOwnerUploadRequestId>): String {
        val plaintext = json.encodeToString(records).toByteArray(StandardCharsets.UTF_8)
        return try {
            ownerUploadRequestCipher.encrypt(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }

    private fun decodeOwnerUploadRequestIds(encoded: String): List<PersistedOwnerUploadRequestId> {
        val plaintext = try {
            ownerUploadRequestCipher.decrypt(encoded)
        } catch (error: LocalBindingKeyUnavailableException) {
            throw error
        } catch (error: Exception) {
            throw LocalBindingDataUnavailableException("Saved Owner upload retry identities cannot be decrypted.", error)
        }
        return try {
            val records = json.decodeFromString<List<PersistedOwnerUploadRequestId>>(plaintext.toString(StandardCharsets.UTF_8))
            if (records.size > 256 || records.map { it.identityFingerprint }.toSet().size != records.size) {
                throw LocalBindingDataUnavailableException("Saved Owner upload retry identities are inconsistent.")
            }
            records.forEach { record ->
                if (!record.identityFingerprint.matches(Regex("^[0-9a-f]{64}$"))) {
                    throw LocalBindingDataUnavailableException("Saved Owner upload identity fingerprint is invalid.")
                }
                if (UUID.fromString(record.requestId).toString() != record.requestId) {
                    throw LocalBindingDataUnavailableException("Saved Owner upload request UUID is invalid.")
                }
            }
            records
        } catch (error: LocalBindingDataUnavailableException) {
            throw error
        } catch (error: Exception) {
            throw LocalBindingDataUnavailableException("Saved Owner upload retry identities are corrupted.", error)
        } finally {
            plaintext.fill(0)
        }
    }

    suspend fun saveServerUrl(url: String) {
        dataStore.edit { prefs ->
            prefs[lastServerUrlKey] = url
        }
    }

    suspend fun updateServerUrlForAllBindings(url: String) {
        dataStore.edit { prefs ->
            val existing = readBindings(prefs)
            if (existing.isNotEmpty()) {
                val updated = existing.map { it.copy(serverUrl = url) }
                prefs[encryptedBindingsKey] = encryptBindings(updated)
                prefs.remove(legacyEncryptedBindingKey)
            }
            prefs[lastServerUrlKey] = url
        }
    }

    suspend fun loadServerUrl(): String? {
        return dataStore.data.map { it[lastServerUrlKey] }.first()
    }
}

/**
 * Strictly RAM-only holder for sensitive short-lived tokens (Recipient 24h token & Owner session token).
 */
class InMemoryTokenVault {
    private data class RecipientTokenEntry(
        val token: String,
        val expiresAtEpochSec: Long,
    )

    // Tokens remain RAM-only and are keyed by the server's per-document device grant ID.
    private val recipientTokens = ConcurrentHashMap<String, RecipientTokenEntry>()

    @Volatile
    var ownerSessionToken: String? = null
        private set

    @Volatile
    var ownerSessionExpiresAtEpochSec: Long = 0L
        private set

    @Volatile
    var ownerCredentialVersion: Int = 0
        private set

    fun setRecipientToken(deviceId: String, token: String, expiresAtEpochSec: Long) {
        recipientTokens[deviceId] = RecipientTokenEntry(token, expiresAtEpochSec)
    }

    fun recipientToken(deviceId: String): String? = recipientTokens[deviceId]?.token

    fun recipientTokenExpiresAtEpochSec(deviceId: String): Long =
        recipientTokens[deviceId]?.expiresAtEpochSec ?: 0L

    fun clearRecipientToken(deviceId: String) {
        recipientTokens.remove(deviceId)
    }

    fun clearRecipientTokens() {
        recipientTokens.clear()
    }

    fun setOwnerSession(token: String, expiresAtEpochSec: Long, credentialVersion: Int) {
        ownerSessionToken = token
        ownerSessionExpiresAtEpochSec = expiresAtEpochSec
        ownerCredentialVersion = credentialVersion
    }

    fun clearOwnerSession() {
        ownerSessionToken = null
        ownerSessionExpiresAtEpochSec = 0L
        ownerCredentialVersion = 0
    }
}
