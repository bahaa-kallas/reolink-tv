package com.reolinktv.core.usecase

import com.reolinktv.core.domain.model.ReleaseInfo
import com.reolinktv.core.domain.version.Version
import com.reolinktv.core.ports.ReleaseSource

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object NoReleases : UpdateCheckResult
    data class Error(val reason: String) : UpdateCheckResult
}

/**
 * Compares the installed version against the newest stable release.
 *
 * Prereleases are ignored when picking the "latest" — a user can still install
 * one explicitly from the full release list.
 */
class CheckForUpdatesUseCase(private val source: ReleaseSource) {

    suspend fun check(currentVersion: String): UpdateCheckResult {
        val releases = try {
            source.listReleases().filter { !it.prerelease }
        } catch (e: Exception) {
            return UpdateCheckResult.Error(e.message ?: "check failed")
        }

        val latest = releases.maxByOrNull { Version.fromTag(it.tag) }
            ?: return UpdateCheckResult.NoReleases

        return if (Version.fromTag(latest.tag) > Version.fromTag(currentVersion)) {
            UpdateCheckResult.UpdateAvailable(latest)
        } else {
            UpdateCheckResult.UpToDate
        }
    }
}
