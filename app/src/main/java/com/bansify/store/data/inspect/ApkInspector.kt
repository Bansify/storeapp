package com.bansify.store.data.inspect

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

/**
 * Reads an APK from disk without installing it.
 *
 * Everything here is local: the archive's manifest via PackageManager, the file
 * hash streamed in 64 KB chunks, and the signing certificate's fingerprint.
 */
data class ApkFacts(
    val fileName: String,
    val path: String,
    val sizeBytes: Long,
    val sha256: String,
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int?,
    val targetSdk: Int?,
    val permissions: List<String>,
    val signatureSha256: String?,
    val signerCount: Int,
    val debuggable: Boolean,
)

object ApkInspector {

    fun inspect(context: Context, file: File): ApkFacts? {
        if (!file.exists()) return null
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
        val info: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(file.absolutePath, flags)
        } ?: return null

        val appInfo = info.applicationInfo
        val label = runCatching {
            appInfo?.let {
                it.sourceDir = file.absolutePath
                it.publicSourceDir = file.absolutePath
                pm.getApplicationLabel(it).toString()
            }
        }.getOrNull().orEmpty()

        return ApkFacts(
            fileName = file.name,
            path = file.absolutePath,
            sizeBytes = file.length(),
            sha256 = sha256(file),
            packageName = info.packageName,
            label = label.ifBlank { info.packageName },
            versionName = info.versionName.orEmpty(),
            versionCode = versionCodeOf(info),
            minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) info.applicationInfo?.minSdkVersion else null,
            targetSdk = info.applicationInfo?.targetSdkVersion,
            permissions = info.requestedPermissions?.toList().orEmpty(),
            signatureSha256 = signerHash(info),
            signerCount = signerCount(info),
            debuggable = (info.applicationInfo?.flags ?: 0) and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0,
        )
    }

    private fun versionCodeOf(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    private fun signerCount(info: PackageInfo): Int = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.size ?: 0
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.size ?: 0
        }
    }.getOrDefault(0)

    private fun signerHash(info: PackageInfo): String? = runCatching {
        val bytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }.getOrNull()

    fun sha256(file: File): String = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = stream.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrDefault("")
}
