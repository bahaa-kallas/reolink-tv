package com.reolinktv.app.ui.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reolinktv.adapter.updates.Sha256
import com.reolinktv.app.ApkInstaller
import com.reolinktv.core.logging.Logger
import com.reolinktv.core.update.AppReleaseProvider
import com.reolinktv.core.update.model.ReleaseInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UpdateStatus {
    Idle,
    Checking,
    UpdateAvailable,
    UpToDate,
    Downloading,
    Installing,
    Failed,
}

enum class UpdateError {
    Network,
    VerificationFailed,
    InvalidApk,
}

data class UpdatesUiState(
    val currentVersion: String = "",
    val status: UpdateStatus = UpdateStatus.Idle,
    val release: ReleaseInfo? = null,
    val progress: Float? = null,
    val error: UpdateError? = null,
    val installPermissionRequired: Boolean = false,
)

class UpdatesViewModel(
    private val releaseProvider: AppReleaseProvider,
    private val apkInstaller: ApkInstaller,
    private val logger: Logger,
    currentVersion: String,
) : ViewModel() {

    private val _state = MutableStateFlow(UpdatesUiState(currentVersion = currentVersion))
    val state: StateFlow<UpdatesUiState> = _state.asStateFlow()

    /**
     * User-triggered update check. This is metadata-only: it reads the latest
     * published release's advertised versionCode (published by CI) and compares
     * it to the installed versionCode. No APK is downloaded here.
     */
    fun check() {
        when (state.value.status) {
            UpdateStatus.Checking,
            UpdateStatus.Installing,
            UpdateStatus.Downloading -> return

            UpdateStatus.Idle,
            UpdateStatus.UpdateAvailable,
            UpdateStatus.UpToDate,
            UpdateStatus.Failed -> Unit
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    status = UpdateStatus.Checking,
                    error = null,
                    release = null,
                    progress = null,
                    installPermissionRequired = false,
                )
            }

            val release = try {
                releaseProvider.latestRelease()
            } catch (e: Exception) {
                logger.warn(TAG, "check failed", e)
                null
            }

            if (release == null) {
                _state.update { it.copy(status = UpdateStatus.UpToDate) }
                return@launch
            }

            if (release.versionCode > apkInstaller.installedVersionCode()) {
                _state.update {
                    it.copy(status = UpdateStatus.UpdateAvailable, release = release)
                }
            } else {
                _state.update {
                    it.copy(status = UpdateStatus.UpToDate, release = null)
                }
            }
        }
    }

    /**
     * User chooses to install an available update. Downloads the APK (only now),
     * verifies its SHA-256 against the release metadata, inspects the APK, and
     * cross-validates it against the release metadata and the installed app
     * before handing it to the system installer.
     */
    fun install() {
        val release = _state.value.release ?: return

        when (_state.value.status) {
            UpdateStatus.Downloading,
            UpdateStatus.Installing -> return

            else -> Unit
        }

        // SHA-256 verification is mandatory: without an expected digest we will not install the APK.
        val expectedSha = release.apkSha256
        if (expectedSha.isNullOrBlank()) {
            logger.warn(TAG, "release has no SHA-256 digest; refusing to install")
            _state.update {
                it.copy(
                    status = UpdateStatus.Failed,
                    error = UpdateError.VerificationFailed
                )
            }
            return
        }

        if (!apkInstaller.canRequestInstall()) {
            _state.update { it.copy(installPermissionRequired = true) }
            apkInstaller.openInstallPermissionSettings()
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(status = UpdateStatus.Downloading, progress = 0f) }

            val file = try {
                val target = apkInstaller.apkFile(release)
                releaseProvider.download(release.apkUrl, target) { downloaded, total ->
                    val fraction = if (total > 0) downloaded.toFloat() / total else null
                    _state.update { s -> s.copy(progress = fraction) }
                }
                target
            } catch (e: Exception) {
                logger.warn(TAG, "download failed", e)
                _state.update { it.copy(status = UpdateStatus.Failed, error = UpdateError.Network) }
                return@launch
            }

            val actualSha = runCatching { Sha256.of(file) }.getOrThrow()
            if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                logger.warn(TAG, "sha256 verification failed")
                file.delete()
                _state.update {
                    it.copy(status = UpdateStatus.Failed, error = UpdateError.VerificationFailed)
                }
                return@launch
            }

            // Defensive cross-validation of the downloaded APK.
            val apkInfo = apkInstaller.inspectApk(file)
            val installedVersionCode = apkInstaller.installedVersionCode()
            val valid = apkInfo != null &&
                    apkInfo.packageName == apkInstaller.packageName &&
                    apkInfo.versionCode == release.versionCode &&
                    apkInfo.versionCode > installedVersionCode

            if (!valid) {
                logger.warn(TAG, "downloaded APK does not match the release metadata")
                file.delete()
                _state.update {
                    it.copy(
                        status = UpdateStatus.Failed,
                        error = UpdateError.InvalidApk
                    )
                }
                return@launch
            }

            _state.update { it.copy(status = UpdateStatus.Installing) }
            if (!apkInstaller.install(file)) {
                _state.update {
                    it.copy(status = UpdateStatus.UpdateAvailable, error = UpdateError.Network)
                }
            }
        }
    }

    fun openInstallSettings() {
        apkInstaller.openInstallPermissionSettings()
    }

    private companion object {
        const val TAG = "Updates"
    }
}
