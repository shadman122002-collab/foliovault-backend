package com.example.security

import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RequestProofSignerTest {

    @Test
    fun canonicalRequestPayloadMatchesServerUtf8AndRfc3986Format() {
        val payload = RequestProofSigner.buildCanonicalRequestPayload(
            method = "get",
            path = "/v1/docs/é",
            queryItems = listOf(
                "q" to "space value",
                "q" to "a+b",
                "slash" to "/",
                "tilde" to "~",
                "reserved" to "!*'()~",
                "unicode" to "café ☃",
            ),
            deviceId = "device-1",
            rawToken = "token-π",
            timestampSeconds = 1_700_000_000L,
            nonce = "0123456789abcdef",
        )

        val expected = """3:GET
11:/v1/docs/é
97:q=a%2Bb&q=space%20value&reserved=%21%2A%27%28%29~&slash=%2F&tilde=~&unicode=caf%C3%A9%20%E2%98%83
8:device-1
43:u3CWwKfaRQq0wRDCqwj7GowhfT9zK7FFu-JxoBcRBxs
10:1700000000
16:0123456789abcdef"""
        assertEquals(expected, String(payload, StandardCharsets.UTF_8))
    }

    @Test
    fun challengePayloadUsesUtf8ByteLengthsRatherThanCharacterCounts() {
        val payload = RequestProofSigner.buildChallengePayload(
            nonceB64 = "bm9uY2U=",
            deviceId = "device-π",
            documentId = "doc-é",
            timestampIso = "2026-12-05T12:00:00Z",
        )

        assertEquals(
            """8:bm9uY2U=
9:device-π
6:doc-é
20:2026-12-05T12:00:00Z""",
            String(payload, StandardCharsets.UTF_8),
        )
    }

    @Test
    fun generatedRequestNoncesAreUnique128BitLowercaseHexValues() {
        val nonces = (1..32).map { RequestProofSigner.generateNonceHex() }

        assertTrue(nonces.all { it.matches(Regex("^[0-9a-f]{32}$")) })
        assertEquals(nonces.size, nonces.toSet().size)
    }
}
