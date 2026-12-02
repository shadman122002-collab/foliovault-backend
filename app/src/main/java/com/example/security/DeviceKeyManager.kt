package com.example.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec

class DeviceKeyPermanentlyInvalidatedException(cause: Throwable) :
    IllegalStateException("Android Keystore permanently invalidated the device signing key.", cause)

data class DeviceKeyMetadata(
    val alias: String,
    val publicKeySpkiB64: String,
    val fingerprint: String,
    val algorithm: String = "EC_P256_SHA256",
    val securityLevel: KeySecurityLevel,
)

interface DeviceSigningBackend {
    fun getOrCreateDeviceKey(alias: String = DEFAULT_DEVICE_KEY_ALIAS): DeviceKeyMetadata
    fun signPayload(payload: ByteArray, alias: String = DEFAULT_DEVICE_KEY_ALIAS): String
    fun deleteDeviceKey(alias: String = DEFAULT_DEVICE_KEY_ALIAS)

    companion object {
        const val DEFAULT_DEVICE_KEY_ALIAS = "foliovault_device_signing_v1"
    }
}

class AndroidKeystoreDeviceKeyManager : DeviceSigningBackend {

    override fun getOrCreateDeviceKey(alias: String): DeviceKeyMetadata {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingEntry = try {
            keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry
        } catch (invalidated: KeyPermanentlyInvalidatedException) {
            // Keep the existing binding invalid; never replace its cryptographic identity.
            throw DeviceKeyPermanentlyInvalidatedException(invalidated)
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

        val level = inspectKeySecurityLevel(keyPair.private)
        return DeviceKeyMetadata(
            alias = alias,
            publicKeySpkiB64 = spkiB64,
            fingerprint = fingerprint,
            securityLevel = level,
        )
    }

    override fun signPayload(payload: ByteArray, alias: String): String {
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val privateKey = (keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry)?.privateKey
                ?: throw IllegalStateException("Device Keystore signing key is missing.")

            val signature = Signature.getInstance("SHA256withECDSA").apply {
                initSign(privateKey)
                update(payload)
            }.sign()

            return Base64.encodeToString(signature, Base64.NO_WRAP)
        } catch (invalidated: KeyPermanentlyInvalidatedException) {
            // Never silently replace a bound key: that would create a different device identity.
            throw DeviceKeyPermanentlyInvalidatedException(invalidated)
        }
    }

    override fun deleteDeviceKey(alias: String) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(alias)) {
            keyStore.deleteEntry(alias)
        }
    }

    private fun generateEcP256KeyPair(alias: String): KeyPair {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                return buildKeyPair(alias, tryStrongBox = true)
            } catch (_: Exception) {
                // StrongBox is optional; fall back cleanly to TEE/software AndroidKeyStore
            }
        }
        return buildKeyPair(alias, tryStrongBox = false)
    }

    private fun buildKeyPair(alias: String, tryStrongBox: Boolean): KeyPair {
        val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)

        if (tryStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setIsStrongBoxBacked(true)
        }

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
                KeyProperties.SECURITY_LEVEL_UNKNOWN_SECURE -> KeySecurityLevel.UNKNOWN
                KeyProperties.SECURITY_LEVEL_SOFTWARE -> KeySecurityLevel.SOFTWARE
                else -> KeySecurityLevel.UNKNOWN
            }
        }
    }
}
