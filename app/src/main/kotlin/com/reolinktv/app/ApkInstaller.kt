package com.reolinktv.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.reolinktv.core.update.model.ReleaseInfo
import java.io.File

data class ApkInfo(
    val packageName: String,
    val versionCode: Long,
)

/**
 * Android package-manager glue for the updater: exposes the installed app's
 * identity, inspects a downloaded APK, and hands it to the system package
 * installer via a [FileProvider] content URI.
 */
class ApkInstaller(context: Context) {

    private val appContext = context.applicationContext

    val packageName: String get() = appContext.packageName

    fun apkFile(release: ReleaseInfo): File =
        File(appContext.filesDir, "apk/${release.tag}.apk")

    fun installedVersionCode(): Long = runCatching {
        val info = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION") info.versionCode.toLong()
        }
    }.getOrDefault(0L)

    /**
     * Lightweight validation of a downloaded APK without installing it. Returns
     * the parsed package name and versionCode, or null if the file is not a
     * parseable APK.
     */
    fun inspectApk(file: File): ApkInfo? = runCatching {
        @Suppress("DEPRECATION")
        val info = appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            ?: return null
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION") info.versionCode.toLong()
        }
        ApkInfo(packageName = info.packageName, versionCode = code)
    }.getOrNull()

    fun canRequestInstall(): Boolean = appContext.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${appContext.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
        true
    }.getOrDefault(false)

    fun install(file: File): Boolean {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
