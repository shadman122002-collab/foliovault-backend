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
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

private val Context.folioVaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "foliovault_encrypted_prefs")

@Serializable
data class PersistedOwnerSession(
    val token: String,
    val expiresAtEpochSec: Long,
    val credentialVersion: Int,
)

@Serializable
data class PersistedDeviceBinding(
    val serverUrl: String,
    val deviceId: String,
    val documentId: String,
    val folderId: String? = null,
    val folderName: String? = null,
    val activationRef: String,
    val recipientLabel: String,
    val documentTitle: String,
    val ownerNote: String,
    val pageCount: Int,
    val keyFingerprint: String,
    val keySecurityLevel: String,
    val keyAlias: String,
)

interface BindingCipher {
    fun encrypt(plaintext: ByteArray): String
    fun decrypt(encodedPayload: String): ByteArray
}

class AndroidKeystoreAesGcmCipher(
    private val alias: String = "foliovault_binding_aes_v1",
) : BindingCipher {

    override fun encrypt(plaintext: ByteArray): String {
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    override fun decrypt(encodedPayload: String): ByteArray {
        val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
        require(combined.size > 13) { "Corrupted encrypted binding payload." }
        val ivLen = combined[0].toInt() and 0xFF
        require(ivLen in 12..16 && combined.size > 1 + ivLen) { "Invalid GCM IV length." }
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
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
 * Encrypts device-binding metadata and the short-lived Owner session with Android Keystore AES-256-GCM.
 * Recipient 24-hour access tokens remain RAM-only; the Owner token is persisted only as ciphertext
 * so an app process restart does not force a fresh login before its server-issued expiry.
 */
class SecureBindingStore(
    private val context: Context,
    private val cipher: BindingCipher = AndroidKeystoreAesGcmCipher(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    // v2 stores an encrypted list so one Android device can hold independent grants for
    // multiple documents. The v1 key is retained only for one-time migration.
    private val encryptedBindingsKey = stringPreferencesKey("encrypted_device_bindings_v2")
    private val legacyEncryptedBindingKey = stringPreferencesKey("encrypted_device_binding_v1")
    private val lastServerUrlKey = stringPreferencesKey("last_server_url_v1")
    private val encryptedOwnerSessionKey = stringPreferencesKey("encrypted_owner_session_v1")

    suspend fun saveBinding(binding: PersistedDeviceBinding) {
        context.folioVaultDataStore.edit { prefs ->
            val existing = readBindings(prefs)
            // Each recipient grant has its own server device ID. Keep multiple grants for
            // the same PDF on this device; replace only a duplicate binding ID.
            val updated = existing.filterNot {
                it.serverUrl == binding.serverUrl && it.deviceId == binding.deviceId
            } + binding
            prefs[encryptedBindingsKey] = encryptBindings(updated)
            prefs.remove(legacyEncryptedBindingKey)
            prefs[lastServerUrlKey] = binding.serverUrl
        }
    }

    suspend fun loadBindings(): List<PersistedDeviceBinding> {
        val preferences = context.folioVaultDataStore.data.first()
        val currentPayload = preferences[encryptedBindingsKey]
        if (currentPayload != null) {
            return try {
                decryptBindings(currentPayload)
            } catch (_: Exception) {
                emptyList()
            }
        }

        // Migrate the old single-binding record without ever storing it in plaintext.
        val legacyPayload = preferences[legacyEncryptedBindingKey] ?: return emptyList()
        val legacy = try {
            val plaintext = cipher.decrypt(legacyPayload)
            try {
                json.decodeFromString<PersistedDeviceBinding>(plaintext.toString(StandardCharsets.UTF_8))
            } finally {
                plaintext.fill(0)
            }
        } catch (_: Exception) {
            return emptyList()
        }
        context.folioVaultDataStore.edit { prefs ->
            if (prefs[encryptedBindingsKey] == null && prefs[legacyEncryptedBindingKey] == legacyPayload) {
                prefs[encryptedBindingsKey] = encryptBindings(listOf(legacy))
                prefs.remove(legacyEncryptedBindingKey)
                prefs[lastServerUrlKey] = legacy.serverUrl
            }
        }
        // Re-read after the atomic edit so a concurrent save cannot leave callers with a stale list.
        val migratedPreferences = context.folioVaultDataStore.data.first()
        val migratedPayload = migratedPreferences[encryptedBindingsKey]
        return if (migratedPayload != null) {
            try {
                decryptBindings(migratedPayload)
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            listOf(legacy)
        }
    }

    suspend fun loadBinding(): PersistedDeviceBinding? = loadBindings().firstOrNull()

    suspend fun removeBinding(deviceId: String) {
        context.folioVaultDataStore.edit { prefs ->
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
        context.folioVaultDataStore.edit { prefs ->
            prefs.remove(encryptedBindingsKey)
            prefs.remove(legacyEncryptedBindingKey)
        }
    }

    private fun readBindings(preferences: Preferences): List<PersistedDeviceBinding> {
        val current = preferences[encryptedBindingsKey]
        if (current != null) return decryptBindings(current)

        val legacy = preferences[legacyEncryptedBindingKey] ?: return emptyList()
        val plaintext = cipher.decrypt(legacy)
        return try {
            listOf(json.decodeFromString<PersistedDeviceBinding>(plaintext.toString(StandardCharsets.UTF_8)))
        } finally {
            plaintext.fill(0)
        }
    }

    private fun encryptBindings(bindings: List<PersistedDeviceBinding>): String {
        val serialized = json.encodeToString(bindings).toByteArray(StandardCharsets.UTF_8)
        return try {
            cipher.encrypt(serialized)
        } finally {
            serialized.fill(0)
        }
    }

    private fun decryptBindings(encodedPayload: String): List<PersistedDeviceBinding> {
        val plaintext = cipher.decrypt(encodedPayload)
        return try {
            json.decodeFromString<List<PersistedDeviceBinding>>(plaintext.toString(StandardCharsets.UTF_8))
        } finally {
            plaintext.fill(0)
        }
    }

    suspend fun saveOwnerSession(token: String, expiresAtEpochSec: Long, credentialVersion: Int) {
        val serialized = json.encodeToString(
            PersistedOwnerSession(token, expiresAtEpochSec, credentialVersion),
        ).toByteArray(StandardCharsets.UTF_8)
        val encrypted = try {
            cipher.encrypt(serialized)
        } finally {
            serialized.fill(0)
        }
        context.folioVaultDataStore.edit { prefs ->
            prefs[encryptedOwnerSessionKey] = encrypted
        }
    }

    suspend fun loadOwnerSession(): PersistedOwnerSession? {
        val payload = context.folioVaultDataStore.data
            .map { it[encryptedOwnerSessionKey] }
            .first() ?: return null
        return try {
            val plaintext = cipher.decrypt(payload)
            try {
                json.decodeFromString<PersistedOwnerSession>(
                    plaintext.toString(StandardCharsets.UTF_8),
                )
            } finally {
                plaintext.fill(0)
            }
        } catch (_: Exception) {
            clearOwnerSession()
            null
        }
    }

    suspend fun clearOwnerSession() {
        context.folioVaultDataStore.edit { prefs ->
            prefs.remove(encryptedOwnerSessionKey)
        }
    }

    suspend fun saveServerUrl(url: String) {
        context.folioVaultDataStore.edit { prefs ->
            prefs[lastServerUrlKey] = url
        }
    }

    suspend fun loadServerUrl(): String? {
        return context.folioVaultDataStore.data.map { it[lastServerUrlKey] }.first()
    }
}

/**
 * In-memory token cache. Recipient tokens are RAM-only; Owner session is mirrored here after
 * restoration from its Android-Keystore-encrypted DataStore record.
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
