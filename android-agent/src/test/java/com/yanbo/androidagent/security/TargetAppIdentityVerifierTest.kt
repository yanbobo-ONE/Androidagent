package com.yanbo.androidagent.security

import com.yanbo.androidagent.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetAppIdentityVerifierTest {
    private val verifier = TargetAppIdentityVerifier()

    @Test
    fun `accepts the signing certificate in the build allowlist`() {
        val result = verifier.verify(
            packageName = TargetPackageAllowlist.packageName,
            signingCertificateSha256 = BuildConfig.ALLOWED_FAKE_TICKET_SIGNING_CERT_SHA256,
        )

        assertTrue(result is IdentityVerificationResult.Success)
    }

    @Test
    fun `accepts lowercase package manager certificate digest`() {
        val result = verifier.verify(
            packageName = TargetPackageAllowlist.packageName,
            signingCertificateSha256 = BuildConfig.ALLOWED_FAKE_TICKET_SIGNING_CERT_SHA256.lowercase(),
        )

        assertTrue(result is IdentityVerificationResult.Success)
    }

    @Test
    fun `rejects a signing certificate outside the build allowlist`() {
        val result = verifier.verify(
            packageName = TargetPackageAllowlist.packageName,
            signingCertificateSha256 = "0".repeat(64),
        )

        assertTrue(result is IdentityVerificationResult.Failed)
        assertEquals(
            "SIGNATURE_MISMATCH",
            (result as IdentityVerificationResult.Failed).reasonCode,
        )
    }
}
