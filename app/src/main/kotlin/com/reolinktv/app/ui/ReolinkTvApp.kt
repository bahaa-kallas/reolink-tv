package com.reolinktv.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reolinktv.app.BuildConfig
import com.reolinktv.app.LanguageManager
import com.reolinktv.app.di.AppContainer
import com.reolinktv.app.ui.logs.LogsScreen
import com.reolinktv.app.ui.settings.SettingsScreen
import com.reolinktv.app.ui.settings.SettingsViewModel
import com.reolinktv.app.ui.updates.UpdatesScreen
import com.reolinktv.app.ui.updates.UpdatesViewModel
import com.reolinktv.app.ui.wall.CameraWallScreen
import com.reolinktv.app.ui.wall.CameraWallViewModel

private enum class Screen { WALL, SETTINGS, LOGS, UPDATES }

@Composable
fun ReolinkTvApp(container: AppContainer) {
    val wallViewModel: CameraWallViewModel = viewModel {
        CameraWallViewModel(
            repository = container.cameraRepository,
            refreshUseCase = container.refreshCamerasUseCase,
            connectUseCase = container.connectCameraUseCase,
            cameraController = container.cameraController,
            videoPlayerProvider = container.videoPlayerProvider,
            protocolStore = container.discoveryProtocolStore,
            logger = container.logger,
        )
    }
    val settingsViewModel: SettingsViewModel = viewModel {
        SettingsViewModel(container.credentialStore, container.discoveryProtocolStore)
    }
    val updatesViewModel: UpdatesViewModel = viewModel {
        UpdatesViewModel(
            releaseProvider = container.releaseProvider,
            apkInstaller = container.apkInstaller,
            logger = container.logger,
            currentVersion = BuildConfig.VERSION_NAME,
        )
    }

    var screen by rememberSaveable { mutableStateOf(Screen.WALL.name) }

    when (screen) {
        Screen.WALL.name -> CameraWallScreen(
            viewModel = wallViewModel,
            onOpenSettings = { screen = Screen.SETTINGS.name },
        )

        Screen.SETTINGS.name -> SettingsScreen(
            viewModel = settingsViewModel,
            currentLanguage = LanguageManager.current(),
            logFilePath = container.fileLog.logFilePath,
            onLanguageSelected = { LanguageManager.set(it) },
            onDiscoveryProtocolChanged = { wallViewModel.rediscover() },
            onRediscover = {
                wallViewModel.rediscover()
                screen = Screen.WALL.name
            },
            onOpenLogs = { screen = Screen.LOGS.name },
            onOpenUpdates = { screen = Screen.UPDATES.name },
            onBack = { screen = Screen.WALL.name },
        )

        Screen.LOGS.name -> LogsScreen(
            entries = container.uiLogBuffer.entries,
            logFilePath = container.fileLog.logFilePath,
            onClear = { container.uiLogBuffer.clear() },
            onBack = { screen = Screen.SETTINGS.name },
        )

        Screen.UPDATES.name -> UpdatesScreen(
            viewModel = updatesViewModel,
            onBack = { screen = Screen.SETTINGS.name },
        )
    }
}
