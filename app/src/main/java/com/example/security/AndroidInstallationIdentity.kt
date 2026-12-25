package com.example.security

import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest

/**
 * Privacy-minimal Android installation identity for server-side global-ban continuity.
 * Android SSAID is scoped by Android to app signing identity, user and device; it survives
 * app data clearing, but may change after factory reset, signer change or user/profile change.
 * Only a domain-separated SHA-256 pseudonym is sent to FolioVault; the raw SSAID is never sent.
 */
object AndroidInstallationIdentity {
    fun hash(context: Context): String? {
        // Android's app-scoped SSAID stability contract is relied on only from Android 8.0 onward.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        return hashAndroidId(context.packageName, androidId)
    }

    fun hashAndroidId(packageName: String, androidId: String?): String? {
        val normalizedId = androidId?.trim()?.lowercase().orEmpty()
        if (packageName.isBlank() || normalizedId.isBlank() || normalizedId == "9774d56d682e549c") return null
        val material = "foliovault-android-ssa-id-v1|$packageName|$normalizedId"
        return MessageDigest.getInstance("SHA-256")
            .digest(material.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> (byte.toInt() and 0xff).toString(16).padStart(2, '0') }
    }
}
