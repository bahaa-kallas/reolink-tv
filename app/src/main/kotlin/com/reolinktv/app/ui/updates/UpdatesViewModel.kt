package com.reolinktv.app.ui.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reolinktv.adapter.updates.GitHubAppReleaseProvider
import com.reolinktv.app.ApkInstaller
import com.reolinktv.core.update.model.ReleaseInfo
import com.reolinktv.core.logging.Logger
import com.reolinktv.core.update.CheckForUpdatesUseCase
import com.reolinktv.core.update.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UpdatesUiState(
    val currentVersion: String = "",
    val releases: List<ReleaseInfo> = emptyList(),
    val isChecking: Boolean = false,
    val latestRelease: ReleaseInfo? = null,
    val updateAvailable: Boolean = false,
    val checkError: String? = null,
    val installingTag: String? = null,
    val progress: Float? = null,
    val installError: String? = null,
)

class UpdatesViewModel(
    private val releaseSource: GitHubAppReleaseProvider,
    private val checkUseCase: CheckForUpdatesUseCase,
    private val apkInstaller: ApkInstaller,
    private val logger: Logger,
    currentVersion: String,
) : ViewModel() {

    private val _state = MutableStateFlow(UpdatesUiState(currentVersion = currentVersion))
    val state: StateFlow<UpdatesUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        check()
        loadReleases()
    }

    fun check() {
        viewModelScope.launch {
            _state.update { it.copy(isChecking = true, checkError = null) }
            when (val result = checkUseCase.check(_state.value.currentVersion)) {
                is UpdateCheckResult.UpdateAvailable -> _state.update {
                    it.copy(isChecking = false, updateAvailable = true, latestRelease = result.release)
                }
                UpdateCheckResult.UpToDate -> _state.update {
                    it.copy(isChecking = false, updateAvailable = false, latestRelease = null)
                }
                UpdateCheckResult.NoReleases -> _state.update {
                    it.copy(isChecking = false, updateAvailable = false, latestRelease = null)
                }
                is UpdateCheckResult.Error -> _state.update {
                    it.copy(isChecking = false, checkError = result.reason)
                }
            }
        }
    }

    fun loadReleases() {
        viewModelScope.launch {
            val releases = runCatching { releaseSource.listReleases() }.getOrDefault(emptyList())
            _state.update { it.copy(releases = releases) }
        }
    }

    fun install(release: ReleaseInfo) {
        if (_state.value.installingTag != null) return
        viewModelScope.launch {
            _state.update { it.copy(installingTag = release.tag, progress = 0f, installError = null) }
            try {
                val file = apkInstaller.apkFile(release)
                releaseSource.download(release.apkUrl, file) { done, total ->
                    val progress = if (total > 0) done.toFloat() / total else 0f
                    _state.update { it.copy(progress = progress) }
                }
                val ok = apkInstaller.install(file)
                logger.info(TAG, "downloaded ${release.tag} (${file.length()} bytes), install started: $ok")
                _state.update { it.copy(installingTag = null, progress = null) }
            } catch (e: Exception) {
                logger.warn(TAG, "install ${release.tag} failed: ${e.message}")
                _state.update {
                    it.copy(installingTag = null, progress = null, installError = e.message)
                }
            }
        }
    }

    private companion object {
        const val TAG = "Updates"
    }
}
