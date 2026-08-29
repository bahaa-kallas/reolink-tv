package com.reolinktv.core.update.model

/**
 * A downloadable app release. [version] is the tag without any leading "v",
 * [tag] is the original release tag, [versionCode] is the machine versionCode
 * published by CI in the release metadata, and [apkUrl] points at the
 * installable APK asset. [apkSha256] is the SHA-256 digest of the APK asset as
 * reported by the release source; it is mandatory for installation.
 */
data class ReleaseInfo(
    val version: String,
    val tag: String,
    val name: String,
    val notes: String,
    val apkUrl: String,
    val versionCode: Long,
    val apkSha256: String? = null,
    val prerelease: Boolean,
    val publishedAt: String?,
)
