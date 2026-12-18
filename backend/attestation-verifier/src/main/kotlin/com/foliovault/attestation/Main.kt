package com.foliovault.attestation

import com.android.keyattestation.verifier.AttestationApplicationId
import com.android.keyattestation.verifier.AttestationApplicationIdConstraint
import com.android.keyattestation.verifier.AttestationPackageInfo
import com.android.keyattestation.verifier.ConstraintConfig
import com.android.keyattestation.verifier.GoogleTrustAnchors
import com.android.keyattestation.verifier.SecurityLevel
import com.android.keyattestation.verifier.VerificationResult
import com.android.keyattestation.verifier.VerifiedBootState
import com.android.keyattestation.verifier.Verifier
import com.android.keyattestation.verifier.challengecheckers.ChallengeMatcher
import com.android.keyattestation.verifier.getGoogleRevocationStatusFromWeb
import com.google.gson.Gson
import com.google.protobuf.ByteString
import java.io.ByteArrayInputStream
import java.math.BigInteger
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.time.Instant
import java.util.Base64

private data class Request(
    val certificate_chain_b64: List<String>,
    val challenge_b64: String,
    val expected_package_name: String,
    val expected_signer_sha256: String,
    val minimum_app_version: Long,
)

internal data class Response(
    val accepted: Boolean = false,
    val unavailable: Boolean = false,
    val key_attestation_status: String? = null,
    val public_key_spki_b64: String? = null,
)

private val gson = Gson()

fun main() {
    try {
        val input = System.`in`.bufferedReader(Charsets.UTF_8)
        val request = gson.fromJson(input, Request::class.java) ?: return emit(Response(unavailable = true))
        emit(verify(request))
    } catch (_: Exception) {
        // Fail closed without logging certificate content or device identifiers.
        emit(Response(unavailable = true))
    }
}

private fun verify(request: Request): Response {
    if (request.certificate_chain_b64.size !in 2..8 || request.expected_package_name.isBlank() ||
        request.expected_signer_sha256.length != 64 ||
        !request.expected_signer_sha256.matches(Regex("^[0-9a-fA-F]{64}$")) ||
        request.minimum_app_version < 1) return Response(accepted = false)

    val challenge = try {
        Base64.getDecoder().decode(request.challenge_b64)
    } catch (_: IllegalArgumentException) {
        return Response(accepted = false)
    }
    if (challenge.size != 32) return Response(accepted = false)

    return verifyCertificateChainSafely(
        certificateChainB64 = request.certificate_chain_b64,
        challenge = challenge,
        expectedPackageName = request.expected_package_name,
        expectedSignerSha256 = request.expected_signer_sha256,
        minimumAppVersion = request.minimum_app_version,
        revokedSerialsSource = ::getGoogleRevocationStatusFromWeb,
        verificationInstant = Instant::now,
    )
}

/**
 * Shared verifier core. The production JSON boundary above enforces a 32-byte
 * server challenge and a positive release minimum-version. This core is also
 * exercised against Google's pinned real-certificate test fixtures, whose
 * historical sample challenges and package versions are intentionally older.
 */
internal fun verifyCertificateChain(
    certificateChainB64: List<String>,
    challenge: ByteArray,
    expectedPackageName: String,
    expectedSignerSha256: String,
    minimumAppVersion: Long,
    revokedSerialsSource: () -> Set<String>,
    verificationInstant: () -> Instant,
): Response {
    if (certificateChainB64.size !in 2..8 || expectedPackageName.isBlank() ||
        expectedSignerSha256.length != 64 ||
        !expectedSignerSha256.matches(Regex("^[0-9a-fA-F]{64}$")) ||
        minimumAppVersion < 0 || challenge.isEmpty()) return Response(accepted = false)

    val factory = CertificateFactory.getInstance("X.509")
    val chain = certificateChainB64.map { encoded ->
        val der = Base64.getDecoder().decode(encoded)
        require(der.isNotEmpty() && der.size <= 15_000)
        factory.generateCertificate(ByteArrayInputStream(der)) as X509Certificate
    }
    val signerDigest = expectedSignerSha256.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    val expectedAppId = AttestationApplicationId(
        packages = setOf(AttestationPackageInfo(expectedPackageName, BigInteger.valueOf(minimumAppVersion))),
        signatures = setOf(ByteString.copyFrom(signerDigest)),
    )
    val verifier = Verifier(
        GoogleTrustAnchors,
        revokedSerialsSource,
        verificationInstant,
        expectedAppId,
        ConstraintConfig(attestationApplicationId = AttestationApplicationIdConstraint.STRICT),
    )
    val result = verifier.verify(chain, ChallengeMatcher(ByteString.copyFrom(challenge)))
    if (result !is VerificationResult.Success) return Response(accepted = false)
    if (result.securityLevel == SecurityLevel.SOFTWARE ||
        result.verifiedBootState != VerifiedBootState.VERIFIED || !result.deviceLocked) {
        return Response(accepted = false)
    }
    val level = when (result.securityLevel) {
        SecurityLevel.STRONG_BOX -> "VERIFIED_STRONGBOX"
        SecurityLevel.TRUSTED_ENVIRONMENT -> "VERIFIED_TEE"
        SecurityLevel.SOFTWARE -> return Response(accepted = false)
    }
    return Response(
        accepted = true,
        key_attestation_status = level,
        public_key_spki_b64 = Base64.getEncoder().encodeToString(result.publicKey.encoded),
    )
}

/** Converts only revocation-provider failures to an explicit unavailable result. */
internal fun verifyCertificateChainSafely(
    certificateChainB64: List<String>,
    challenge: ByteArray,
    expectedPackageName: String,
    expectedSignerSha256: String,
    minimumAppVersion: Long,
    revokedSerialsSource: () -> Set<String>,
    verificationInstant: () -> Instant,
): Response {
    var revocationSourceFailed = false
    return try {
        verifyCertificateChain(
            certificateChainB64,
            challenge,
            expectedPackageName,
            expectedSignerSha256,
            minimumAppVersion,
            revokedSerialsSource = {
                try {
                    revokedSerialsSource()
                } catch (error: Exception) {
                    revocationSourceFailed = true
                    throw error
                }
            },
            verificationInstant = verificationInstant,
        )
    } catch (_: Exception) {
        // Never reinterpret an unavailable revocation source as an empty revocation list.
        if (revocationSourceFailed) Response(unavailable = true) else Response(accepted = false)
    }
}

private fun emit(response: Response) { println(gson.toJson(response)) }