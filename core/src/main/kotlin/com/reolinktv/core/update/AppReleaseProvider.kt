package com.reolinktv.core.update

import com.reolinktv.core.update.model.ReleaseInfo
import java.io.File

/**
 * Provides the latest published app release. Implementation owns the remote
 * source (GitHub Releases) and is responsible for excluding drafts/prereleases.
 */
interface AppReleaseProvider {

    /**
     * Returns the latest published (non-draft, non-prerelease) release, or null
     * when none exists or the API is unreachable. Uses GitHub's `/releases/latest`
     * endpoint, which already excludes drafts and prereleases.
     */
    suspend fun latestRelease(): ReleaseInfo?

    /**
     * Downloads [url] to [destination], reporting progress as
     * (downloadedBytes, totalBytes). Returns [destination] on success.
     */
    suspend fun download(
        url: String,
        destination: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File
}
