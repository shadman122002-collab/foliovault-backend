package com.example.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Signature
import java.security.InvalidKeyException
import java.security.UnrecoverableKeyException
import java.security.spec.ECGenParameterSpec

data class DeviceKeyMetadata(
    val alias: String,
    val publicKeySpkiB64: String,
    val fingerprint: String,
    val algorithm: String = "EC_P256_SHA256",
    val securityLevel: KeySecurityLevel,
)

data class AttestedDeviceKeyMetadata(val deviceKey: DeviceKeyMetadata, val certificateChainB64: List<String>)

class DeviceKeyUnavailableException(
    message: String = "The saved FolioVault device signing key is missing or permanently unavailable.",
    cause: Throwable? = null,
) : java.security.GeneralSecurityException(message, cause)

interface DeviceSigningBackend {
    fun getOrCreateDeviceKey(alias: String = DEFAULT_DEVICE_KEY_ALIAS): DeviceKeyMetadata
    fun getExistingDeviceKey(alias: String = DEFAULT_DEVICE_KEY_ALIAS): DeviceKeyMetadata
    fun getExistingDeviceKeyIfPresent(alias: String = DEFAULT_DEVICE_KEY_ALIAS): DeviceKeyMetadata? = null
    fun getOrCreateAttestedDeviceKey(challenge: ByteArray, alias: String = DEFAULT_DEVICE_KEY_ALIAS): AttestedDeviceKeyMetadata =
        throw DeviceKeyUnavailableException("Android Key Attestation is not supported by this signing backend.")
    fun getExistingAttestedDeviceKey(alias: String = DEFAULT_DEVICE_KEY_ALIAS): AttestedDeviceKeyMetadata =
        throw DeviceKeyUnavailableException("Existing Android Key Attestation is not available from this signing backend.")
    fun signPayload(payload: ByteArray, alias: String = DEFAULT_DEVICE_KEY_ALIAS): String
    fun deleteDeviceKey(alias: String = DEFAULT_DEVICE_KEY_ALIAS)

    companion object {
        const val DEFAULT_DEVICE_KEY_ALIAS = "foliovault_device_signing_v1"
    }
}

class AndroidKeystoreDeviceKeyManager : DeviceSigningBackend {

    override fun getOrCreateDeviceKey(alias: String): DeviceKeyMetadata {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val aliasAlreadyExists = keyStore.containsAlias(alias)
        val existingEntry = try {
            keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry
        } catch (error: Exception) {
            if (
                error is KeyPermanentlyInvalidatedException ||
                error is UnrecoverableKeyException ||
                error is InvalidKeyException
            ) {
                throw DeviceKeyUnavailableException(cause = error)
            }
            throw error
        }
        if (aliasAlreadyExists && existingEntry == null) {
            throw DeviceKeyUnavailableException(
                "The Android Keystore alias exists but is not a recoverable private-key entry. Refusing to replace it.",
            )
        }
        val keyPair: KeyPair = if (existingEntry != null) {
            KeyPair(existingEntry.certificate.publicKey, existingEntry.privateKey)
        } else {
            generateEcP256KeyPair(alias)
        }

        val spkiBytes = keyPair.public.encoded
        val spkiB64 = Base64.encodeToString(spkiBytes, Base64.NO_WRAP)
        val fingerprint = MessageDigest.getInstance("SHA-256")
            .digest(spkiBytes)
            .joinToString("") { "%02X".format(it) }
            .take(16)

        val level = inspectKeySecurityLevel(keyPair.private)
        return DeviceKeyMetadata(
            alias = alias,
            publicKeySpkiB64 = spkiB64,
            fingerprint = fingerprint,
            securityLevel = level,
        )
    }

    override fun getOrCreateAttestedDeviceKey(challenge: ByteArray, alias: String): AttestedDeviceKeyMetadata {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || challenge.size != 32) {
            throw DeviceKeyUnavailableException("A fresh 32-byte Android Key Attestation challenge is required.")
        }
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        // Never replace an existing installation identity here. It may be the only
        // remaining proof of a prior server-side ban or grant after local-data loss.
        if (store.containsAlias(alias)) {
            throw DeviceKeyUnavailableException(
                "An existing device key is present without a recoverable local grant. Refusing to replace its identity.",
            )
        }
        val pair = generateEcP256KeyPair(alias, challenge)
        val chain = store.getCertificateChain(alias)?.map { Base64.encodeToString(it.encoded, Base64.NO_WRAP) }
        if (chain == null || chain.size !in 2..8) {
            store.deleteEntry(alias)
            throw DeviceKeyUnavailableException("Android Key Attestation certificate chain is missing or incomplete.")
        }
        val encoded = pair.public.encoded
        val metadata = DeviceKeyMetadata(alias, Base64.encodeToString(encoded, Base64.NO_WRAP),
            MessageDigest.getInstance("SHA-256").digest(encoded).joinToString("") { "%02X".format(it) }.take(16),
            securityLevel = inspectKeySecurityLevel(pair.private))
        return AttestedDeviceKeyMetadata(metadata, chain)
    }

    /**
     * Recovers the certificate chain for a previously generated attested key after
     * process death. It never creates, deletes, or replaces the signing identity.
     */
    override fun getExistingAttestedDeviceKey(alias: String): AttestedDeviceKeyMetadata {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!store.containsAlias(alias)) throw DeviceKeyUnavailableException()
        val metadata = getExistingDeviceKey(alias)
        val chain = store.getCertificateChain(alias)
            ?.map { Base64.encodeToString(it.encoded, Base64.NO_WRAP) }
            ?: throw DeviceKeyUnavailableException("The saved Android Keystore key has no attestation certificate chain.")
        if (chain.size !in 2..8) {
            throw DeviceKeyUnavailableException("The saved Android Keystore attestation chain is incomplete.")
        }
        return AttestedDeviceKeyMetadata(metadata, chain)
    }

    override fun getExistingDeviceKeyIfPresent(alias: String): DeviceKeyMetadata? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!keyStore.containsAlias(alias)) return null
        return getExistingDeviceKey(alias)
    }

    override fun getExistingDeviceKey(alias: String): DeviceKeyMetadata {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val entry = try {
            keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry
        } catch (error: Exception) {
            if (
                error is KeyPermanentlyInvalidatedException ||
                error is UnrecoverableKeyException ||
                error is InvalidKeyException
            ) {
                throw DeviceKeyUnavailableException(cause = error)
            }
            throw error
        } ?: throw DeviceKeyUnavailableException()

        val keyPair = KeyPair(entry.certificate.publicKey, entry.privateKey)
        val spkiBytes = keyPair.public.encoded
        val fingerprint = MessageDigest.getInstance("SHA-256")
            .digest(spkiBytes)
            .joinToString("") { "%02X".format(it) }
            .take(16)
        return DeviceKeyMetadata(
            alias = alias,
            publicKeySpkiB64 = Base64.encodeToString(spkiBytes, Base64.NO_WRAP),
            fingerprint = fingerprint,
            securityLevel = inspectKeySecurityLevel(keyPair.private),
        )
    }

    override fun signPayload(payload: ByteArray, alias: String): String {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val entry = try {
            keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry
        } catch (error: Exception) {
            if (error is KeyPermanentlyInvalidatedException || error is UnrecoverableKeyException) {
                throw DeviceKeyUnavailableException(cause = error)
            }
            throw error
        } ?: throw DeviceKeyUnavailableException()

        return try {
            val signature = Signature.getInstance("SHA256withECDSA").apply {
                initSign(entry.privateKey)
                update(payload)
            }.sign()
            Base64.encodeToString(signature, Base64.NO_WRAP)
        } catch (error: Exception) {
            if (
                error is KeyPermanentlyInvalidatedException ||
                error is UnrecoverableKeyException ||
                error is InvalidKeyException
            ) {
                throw DeviceKeyUnavailableException(cause = error)
            }
            throw error
        }
    }

    override fun deleteDeviceKey(alias: String) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(alias)) {
            keyStore.deleteEntry(alias)
        }
    }

    private fun generateEcP256KeyPair(alias: String, challenge: ByteArray? = null): KeyPair {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                return buildKeyPair(alias, true, challenge)
            } catch (strongBoxError: Exception) {
                // A failed StrongBox attempt may not be followed by overwriting an alias
                // that the provider partially created. Only fall back when the alias is
                // demonstrably absent and the original identity has not been materialized.
                val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
                if (store.containsAlias(alias)) {
                    throw DeviceKeyUnavailableException(
                        "The StrongBox attempt left an Android Keystore alias behind. Refusing to replace or downgrade that identity.",
                        strongBoxError,
                    )
                }
            }
        }
        return buildKeyPair(alias, false, challenge)
    }

    private fun buildKeyPair(alias: String, tryStrongBox: Boolean, challenge: ByteArray? = null): KeyPair {
        val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)

        if (tryStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setIsStrongBoxBacked(true)
        }
        if (challenge != null) builder.setAttestationChallenge(challenge)

        generator.initialize(builder.build())
        return generator.generateKeyPair()
    }

    @Suppress("DEPRECATION")
    private fun inspectKeySecurityLevel(privateKey: PrivateKey): KeySecurityLevel {
        return try {
            val factory = KeyFactory.getInstance(privateKey.algorithm, ANDROID_KEYSTORE)
            val keyInfo = factory.getKeySpec(privateKey, KeyInfo::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                classifyApi31SecurityLevel(keyInfo.securityLevel)
            } else {
                if (keyInfo.isInsideSecureHardware) KeySecurityLevel.TEE else KeySecurityLevel.SOFTWARE
            }
        } catch (_: Exception) {
            KeySecurityLevel.UNKNOWN
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"

        fun classifyApi31SecurityLevel(level: Int): KeySecurityLevel {
            return when (level) {
                KeyProperties.SECURITY_LEVEL_STRONGBOX -> KeySecurityLevel.STRONGBOX
                KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> KeySecurityLevel.TEE
                // Secure hardware is indicated, but its exact boundary is not identified.
                // Do not present an unknown secure level as a confirmed TEE.
                KeyProperties.SECURITY_LEVEL_UNKNOWN_SECURE -> KeySecurityLevel.UNKNOWN
                KeyProperties.SECURITY_LEVEL_SOFTWARE -> KeySecurityLevel.SOFTWARE
                else -> KeySecurityLevel.UNKNOWN
            }
        }
    }
}
