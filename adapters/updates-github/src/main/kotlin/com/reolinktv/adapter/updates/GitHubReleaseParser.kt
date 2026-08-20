package com.reolinktv.adapter.updates

import com.reolinktv.core.domain.model.ReleaseInfo
import com.reolinktv.core.domain.version.Version
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GitHubAssetDto(
    val name: String,
    val browser_download_url: String,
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
 * Pure parser for the GitHub "list releases" JSON payload. Drafts and releases
 * without an APK asset are skipped; the result is ordered newest version first.
 */
object GitHubReleaseParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(body: String): List<ReleaseInfo> {
        val releases = runCatching {
            json.decodeFromString<List<GitHubReleaseDto>>(body)
        }.getOrDefault(emptyList())

        return releases
            .filter { !it.draft }
            .mapNotNull { it.toReleaseInfo() }
            .sortedWith(compareByDescending<ReleaseInfo> { Version.fromTag(it.tag) })
    }

    private fun GitHubReleaseDto.toReleaseInfo(): ReleaseInfo? {
        val apk = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) } ?: return null
        return ReleaseInfo(
            version = tag_name.removePrefix("v").removePrefix("V"),
            tag = tag_name,
            name = name ?: tag_name,
            notes = body ?: "",
            apkUrl = apk.browser_download_url,
            prerelease = prerelease,
            publishedAt = published_at,
        )
    }
}
