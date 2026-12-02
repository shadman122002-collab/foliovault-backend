package com.example.security

import android.util.Base64
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Shared length-prefixed UTF-8 canonical request proof-of-possession payload builder.
 * Matches backend app/crypto.py byte-for-byte.
 */
object RequestProofSigner {

    private val random = SecureRandom()

    fun generateNonceHex(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun canonicalizeQueryParams(queryItems: List<Pair<String, String>>): String {
        if (queryItems.isEmpty()) return ""
        return queryItems
            .map { (k, v) -> rfc3986Encode(k) to rfc3986Encode(v) }
            .sortedWith(compareBy<Pair<String, String>> { it.first }.thenBy { it.second })
            .joinToString("&") { (k, v) -> "$k=$v" }
    }

    fun hashTokenB64Url(rawToken: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(rawToken.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    fun buildCanonicalRequestPayload(
        method: String,
        path: String,
        queryItems: List<Pair<String, String>>,
        deviceId: String,
        rawToken: String,
        timestampSeconds: Long,
        nonce: String,
    ): ByteArray {
        val fields = listOf(
            method.uppercase(),
            path,
            canonicalizeQueryParams(queryItems),
            deviceId,
            hashTokenB64Url(rawToken),
            timestampSeconds.toString(),
            nonce,
        )
        return lengthPrefixFields(fields)
    }

    fun buildChallengePayload(
        nonceB64: String,
        deviceId: String,
        documentId: String,
        timestampIso: String,
    ): ByteArray {
        return lengthPrefixFields(listOf(nonceB64, deviceId, documentId, timestampIso))
    }

    fun buildFcmTokenRegistrationPayload(
        nonceB64: String,
        deviceId: String,
        documentId: String,
        timestampIso: String,
        rawFcmToken: String,
    ): ByteArray {
        return lengthPrefixFields(
            listOf(
                nonceB64,
                deviceId,
                documentId,
                timestampIso,
                hashTokenB64Url(rawFcmToken),
            ),
        )
    }

    private fun lengthPrefixFields(fields: List<String>): ByteArray {
        val joined = fields.joinToString("\n") { value ->
            val utf8Len = value.toByteArray(StandardCharsets.UTF_8).size
            "$utf8Len:$value"
        }
        return joined.toByteArray(StandardCharsets.UTF_8)
    }

    private fun rfc3986Encode(value: String): String {
        return URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")
    }
}
