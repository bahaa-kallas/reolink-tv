package com.reolinktv.adapter.updates

import com.reolinktv.core.update.model.ReleaseInfo
import com.reolinktv.core.logging.Logger
import com.reolinktv.core.update.AppReleaseProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches releases and downloads APK assets from a public GitHub repository.
 *
 * Wire concerns (HTTPS, JSON, redirects, file IO) stay here; the core only sees
 * [ReleaseInfo] objects via [AppReleaseProvider].
 */
class GitHubAppReleaseProvider(
    private val owner: String = "bahaa-kallas",
    private val repo: String = "reolink-tv",
    private val logger: Logger,
) : AppReleaseProvider {

    override suspend fun listReleases(): List<ReleaseInfo> = withContext(Dispatchers.IO) {
        val url = "https://api.github.com/repos/$owner/$repo/releases"
        val body = fetch(url) ?: return@withContext emptyList()
        GitHubReleaseParser.parse(body)
    }

    /**
     * Downloads [url] to [destination], reporting progress as
     * (downloadedBytes, totalBytes). Returns [destination] on success.
     */
    suspend fun download(
        url: String,
        destination: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): File = withContext(Dispatchers.IO) {
        destination.parentFile?.mkdirs()
        val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val message = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    ?.take(MAX_ERROR_BODY)
                throw IOException("HTTP $code from $url${message?.let { ": $it" } ?: ""}")
            }
            logger.info(
                TAG,
                "downloading ${connection.url} (${connection.contentLengthLong} bytes)"
            )
            val total = connection.contentLengthLong
            var downloaded = 0L
            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        destination
    }

    private fun fetch(url: String): String? {
        val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                logger.warn(TAG, "GitHub API returned $code for $url")
                null
            } else {
                connection.inputStream.bufferedReader().use { it.readText() }
            }
        } catch (e: Exception) {
            logger.warn(TAG, "failed to fetch $url: ${e.message}")
            null
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TAG = "GitHubReleaseSource"
        const val CONNECT_TIMEOUT_MILLIS = 15_000
        const val READ_TIMEOUT_MILLIS = 60_000
        const val BUFFER_SIZE = 16 * 1024
        const val MAX_ERROR_BODY = 500
        const val USER_AGENT = "reolink-tv"
    }
}
