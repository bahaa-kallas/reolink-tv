package com.reolinktv.adapter.updates

import com.reolinktv.core.logging.Logger
import com.reolinktv.core.update.AppReleaseProvider
import com.reolinktv.core.update.model.ReleaseInfo
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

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

    private val client = HttpClient(CIO) {
        expectSuccess = false
        install(HttpTimeout) {
            connectTimeoutMillis = 15.seconds.inWholeMilliseconds
            socketTimeoutMillis = 60.seconds.inWholeMilliseconds
        }
    }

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
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        destination.parentFile?.mkdirs()
        val response = client.get(url) {
            header(HttpHeaders.Accept, "application/octet-stream")
            header(HttpHeaders.UserAgent, USER_AGENT)
        }
        if (!response.status.isSuccess()) {
            val message = response.bodyAsText()
            throw IOException("HTTP ${response.status.value} from $url${message.let { ": $it" }}")
        }
        val total = response.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: -1L
        logger.info(TAG, "downloading $url ($total bytes)")
        var downloaded = 0L
        val channel = response.bodyAsChannel()
        FileOutputStream(destination).use { output ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = channel.readAvailable(buffer, 0, buffer.size)
                if (read < 0) break
                output.write(buffer, 0, read)
                downloaded += read
                onProgress(downloaded, total)
            }
        }
        destination
    }

    private suspend fun fetch(url: String): String? {
        return try {
            val response = client.get(url) {
                header(HttpHeaders.Accept, "application/vnd.github+json")
                header(HttpHeaders.UserAgent, USER_AGENT)
            }
            if (response.status != HttpStatusCode.OK) {
                logger.warn(TAG, "GitHub API returned ${response.status.value} for $url")
                null
            } else {
                response.bodyAsText()
            }
        } catch (e: Exception) {
            logger.warn(TAG, "failed to fetch $url: ${e.message}")
            null
        }
    }

    private companion object {
        const val TAG = "GitHubReleaseSource"
        const val BUFFER_SIZE = 16 * 1024
        const val USER_AGENT = "reolink-tv"
    }
}
