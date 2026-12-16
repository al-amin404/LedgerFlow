package com.example.cloud

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import java.security.MessageDigest

data class AppSigningInfo(
    val packageName: String,
    val versionName: String,
    val sha1: String,
    val sha256: String,
    val isDebugBuild: Boolean
)

object AppSignatureInspector {

    @Suppress("DEPRECATION")
    fun inspect(context: Context): AppSigningInfo {
        val packageName = context.packageName
        val pm = context.packageManager
        val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

        var versionName = BuildConfig.VERSION_NAME
        var certBytes: ByteArray? = null

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val flags = PackageManager.GET_SIGNING_CERTIFICATES.toLong()
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags))
                } else {
                    pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                }
                versionName = pkgInfo.versionName ?: BuildConfig.VERSION_NAME
                val signingInfo = pkgInfo.signingInfo
                val signers = signingInfo?.apkContentsSigners
                    ?.takeIf { it.isNotEmpty() }
                    ?: signingInfo?.signingCertificateHistory
                certBytes = signers?.firstOrNull()?.toByteArray()
            } else {
                val pkgInfo = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                versionName = pkgInfo.versionName ?: BuildConfig.VERSION_NAME
                certBytes = pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
        } catch (_: Exception) {
            // Leave certBytes null so fallback label is shown gracefully
        }

        val sha1 = certBytes?.let { formatFingerprint(it, "SHA-1") } ?: "Unavailable"
        val sha256 = certBytes?.let { formatFingerprint(it, "SHA-256") } ?: "Unavailable"

        return AppSigningInfo(
            packageName = packageName,
            versionName = versionName,
            sha1 = sha1,
            sha256 = sha256,
            isDebugBuild = isDebugBuild
        )
    }

    fun formatFingerprint(certificateBytes: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(certificateBytes)
        return digest.joinToString(":") { byte -> "%02X".format(byte) }
    }
}
