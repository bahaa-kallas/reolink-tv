package com.reolinktv.app

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.reolinktv.core.domain.model.ReleaseInfo
import java.io.File

/**
 * Copies a downloaded APK into an app-cache location and hands it to the
 * system package installer via a [FileProvider] content URI.
 */
class ApkInstaller(context: Context) {

    private val appContext = context.applicationContext

    fun apkFile(release: ReleaseInfo): File =
        File(appContext.cacheDir, "apk/${release.tag}.apk")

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
