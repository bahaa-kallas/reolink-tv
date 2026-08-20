package com.reolinktv.core.domain.model

/**
 * A downloadable app release. [version] is the tag without any leading "v",
 * [tag] is the original release tag, and [apkUrl] points at the installable
 * APK asset.
 */
data class ReleaseInfo(
    val version: String,
    val tag: String,
    val name: String,
    val notes: String,
    val apkUrl: String,
    val prerelease: Boolean,
    val publishedAt: String?,
)
