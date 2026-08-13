package com.yanbo.androidagent.security

import com.yanbo.androidagent.BuildConfig
import com.yanbo.androidagent.model.ScreenPoint
import com.yanbo.androidagent.model.ScreenRect

object TargetPackageAllowlist {
    val packageName: String = "com.yanbo.faketicket"

    fun isAllowlisted(pkg: String?): Boolean = pkg == packageName
}

class TargetAppIdentityVerifier(
    private val allowedSigningCertificateSha256: String =
        BuildConfig.ALLOWED_FAKE_TICKET_SIGNING_CERT_SHA256,
) {
    fun verify(packageName: String?, signingCertificateSha256: String?): IdentityVerificationResult {
        if (packageName != TargetPackageAllowlist.packageName) {
            return IdentityVerificationResult.Failed("PACKAGE_NOT_ALLOWLISTED", "包名不在白名单: $packageName")
        }
        if (signingCertificateSha256.isNullOrBlank()) {
            return IdentityVerificationResult.Failed("CERTIFICATE_MISSING", "签名证书摘要为空")
        }
        if (!signingCertificateSha256.equals(allowedSigningCertificateSha256, ignoreCase = true)) {
            return IdentityVerificationResult.Failed("SIGNATURE_MISMATCH", "目标应用签名不匹配")
        }
        return IdentityVerificationResult.Success
    }
}

sealed interface IdentityVerificationResult {
    object Success : IdentityVerificationResult
    data class Failed(val reasonCode: String, val message: String) : IdentityVerificationResult
}

class PackageManagerSigningCertificateReader(private val context: android.content.Context) {
    fun readSha256(packageName: String): String? {
        return try {
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(packageName, android.content.pm.PackageManager.GET_SIGNATURES)
            val signatures = info.signatures
            signatures?.firstOrNull()?.let { sig ->
                val digest = java.security.MessageDigest.getInstance("SHA-256")
                digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
            }
        } catch (_: Exception) {
            null
        }
    }
}
