package com.reolinktv.adapter.updates

import com.reolinktv.adapter.updates.GitHubReleaseParser.VERSION_CODE_KEY
import com.reolinktv.core.update.model.ReleaseInfo
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GitHubAssetDto(
    val name: String,
    val browser_download_url: String,
    val digest: String? = null,
)

@Serializable
data class GitHubReleaseDto(
    val tag_name: String,
    val name: String? = null,
    val body: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val published_at: String? = null,
    val assets: List<GitHubAssetDto> = emptyList(),
)

/**
 * Pure parser for the GitHub "latest release" JSON payload (a single release
 * object).
 *
 * A release is only valid when it is published (not a draft/prerelease), has
 * exactly one APK asset, and publishes a machine-readable [VERSION_CODE_KEY] in
 * its body. Anything else returns null so the updater never treats a malformed
 * release as an install candidate.
 */
object GitHubReleaseParser {

    const val VERSION_CODE_KEY = "Android-Version-Code"

    private val json = Json { ignoreUnknownKeys = true }

    private val metadataLine = Regex(
        """(?m)^\s*(?:Android-Version-Code|Android-Version-Name)\s*:.*$""",
    )

    fun parseRelease(body: String): ReleaseInfo? {
        val release = runCatching {
            json.decodeFromString<GitHubReleaseDto>(body)
        }.getOrNull() ?: return null

        if (release.draft || release.prerelease) return null

        val apks = release.assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apks.size != 1) return null
        val apk = apks.first()

        val versionCode = parseVersionCode(release.body) ?: return null

        return ReleaseInfo(
            version = release.tag_name.removePrefix("v").removePrefix("V"),
            tag = release.tag_name,
            name = release.name ?: release.tag_name,
            notes = release.body.orEmpty().replace(metadataLine, "").trim(),
            apkUrl = apk.browser_download_url,
            versionCode = versionCode,
            apkSha256 = apk.digest
                ?.removePrefix("sha256:")
                ?.removePrefix("SHA256:")
                ?.takeIf { it.isNotBlank() },
            prerelease = release.prerelease,
            publishedAt = release.published_at,
        )
    }

    private fun parseVersionCode(body: String?): Long? =
        Regex("""(?m)^\s*$VERSION_CODE_KEY\s*:\s*(\d+)\s*$""", RegexOption.IGNORE_CASE)
            .find(body.orEmpty())
            ?.groupValues
            ?.get(1)
            ?.toLongOrNull()
}
