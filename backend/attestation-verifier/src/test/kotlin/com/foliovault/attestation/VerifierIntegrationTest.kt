package com.foliovault.attestation

import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.time.Instant
import java.util.Base64
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifierIntegrationTest {
    private val fixtureRoot: Path = Path.of(
        requireNotNull(System.getProperty("foliovault.attestation.testdata")) {
            "The pinned android/keyattestation testdata directory must be supplied by the Docker verifier build."
        },
    )

    @Test
    fun pinnedGoogleTeeCertificatePassesTrustChallengeAppSignerAndVerifiedBootPolicy() {
        val chain = readChain("caiman/sdk36/TEE_EC_RKP.pem")
        val challenge = Base64.getDecoder().decode(
            "ZDY4OGQ3NjMtNjExOC00Y2E2LTk0YjItZTZjZDllZDdlNGU0",
        )
        val result = verifyCertificateChain(
            certificateChainB64 = chain,
            challenge = challenge,
            expectedPackageName = "com.google.android.attestation",
            expectedSignerSha256 = fixtureSignerDigest(),
            minimumAppVersion = 0L,
            revokedSerialsSource = { emptySet() },
            verificationInstant = { Instant.ofEpochMilli(1_758_900_680_964L) },
        )

        assertTrue("A valid Google-rooted TEE chain and matching challenge must be accepted.", result.accepted)
        assertFalse(result.unavailable)
        assertEquals("VERIFIED_TEE", result.key_attestation_status)
        val leaf = parseCertificates("caiman/sdk36/TEE_EC_RKP.pem").first()
        assertNotNull(result.public_key_spki_b64)
        assertArrayEquals(
            leaf.publicKey.encoded,
            Base64.getDecoder().decode(result.public_key_spki_b64),
        )
    }

    @Test
    fun revokedLeafCertificateSerialIsRejected() {
        val leaf = parseCertificates("caiman/sdk36/TEE_EC_RKP.pem").first()
        val result = verifyCaiman(
            revokedSerialsSource = { setOf(leaf.serialNumber.toString(16)) },
        )
        assertFalse("A certificate present in the Google revocation set must be rejected.", result.accepted)
    }

    @Test
    fun revocationProviderFailureReturnsUnavailableAndNeverAccepts() {
        val result = verifyCertificateChainSafely(
            certificateChainB64 = readChain("caiman/sdk36/TEE_EC_RKP.pem"),
            challenge = Base64.getDecoder().decode(
                "ZDY4OGQ3NjMtNjExOC00Y2E2LTk0YjItZTZjZDllZDdlNGU0",
            ),
            expectedPackageName = "com.google.android.attestation",
            expectedSignerSha256 = fixtureSignerDigest(),
            minimumAppVersion = 0L,
            revokedSerialsSource = { throw IllegalStateException("revocation endpoint unavailable") },
            verificationInstant = { Instant.ofEpochMilli(1_758_900_680_964L) },
        )
        assertFalse(result.accepted)
        assertTrue(result.unavailable)
    }

    @Test
    fun wrongChallengeIsRejectedByTheGoogleVerifier() {
        val challenge = Base64.getDecoder().decode(
            "ZDY4OGQ3NjMtNjExOC00Y2E2LTk0YjItZTZjZDllZDdlNGU0",
        ).also { it[0] = (it[0].toInt() xor 1).toByte() }
        val result = verifyCaiman(challenge = challenge)
        assertFalse(result.accepted)
    }

    @Test
    fun wrongPackageAndWrongSignerAreRejected() {
        val packageMismatch = verifyCaiman(packageName = "com.example.not_foliovault")
        val signerMismatch = verifyCaiman(signerDigest = "00".repeat(32))
        assertFalse(packageMismatch.accepted)
        assertFalse(signerMismatch.accepted)
    }

    @Test
    fun validCertificateWithUnlockedUnverifiedBootIsRejected() {
        val chain = readChain("blueline/sdk28/TEE_EC_NONE.pem")
        val challenge = Base64.getDecoder().decode("Y2hhbGxlbmdl")
        val result = verifyCertificateChain(
            certificateChainB64 = chain,
            challenge = challenge,
            expectedPackageName = "com.google.wireless.android.security.attestationverifier.collector",
            expectedSignerSha256 = fixtureSignerDigest(),
            minimumAppVersion = 0L,
            revokedSerialsSource = { emptySet() },
            verificationInstant = { Instant.ofEpochMilli(1_538_178_035_062L) },
        )
        assertFalse("A valid certificate chain is insufficient when verified boot is not trusted.", result.accepted)
    }

    private fun verifyCaiman(
        challenge: ByteArray = Base64.getDecoder().decode(
            "ZDY4OGQ3NjMtNjExOC00Y2E2LTk0YjItZTZjZDllZDdlNGU0",
        ),
        packageName: String = "com.google.android.attestation",
        signerDigest: String = fixtureSignerDigest(),
        revokedSerialsSource: () -> Set<String> = { emptySet() },
    ): Response = verifyCertificateChain(
        certificateChainB64 = readChain("caiman/sdk36/TEE_EC_RKP.pem"),
        challenge = challenge,
        expectedPackageName = packageName,
        expectedSignerSha256 = signerDigest,
        minimumAppVersion = 0L,
        revokedSerialsSource = revokedSerialsSource,
        verificationInstant = { Instant.ofEpochMilli(1_758_900_680_964L) },
    )

    private fun fixtureSignerDigest(): String =
        Base64.getDecoder().decode("EDk47kU35Z6O55L2VFBPuDRvxrNG0LvEQV/DOfz8jsE=")
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun readChain(relativePath: String): List<String> =
        parseCertificates(relativePath).map {
            Base64.getEncoder().encodeToString(it.encoded)
        }

    private fun parseCertificates(relativePath: String): List<X509Certificate> {
        val pem = Files.readString(fixtureRoot.resolve(relativePath))
        val certificates = CertificateFactory.getInstance("X.509")
            .generateCertificates(ByteArrayInputStream(pem.toByteArray(Charsets.US_ASCII)))
        return certificates.map { it as X509Certificate }
    }
}
