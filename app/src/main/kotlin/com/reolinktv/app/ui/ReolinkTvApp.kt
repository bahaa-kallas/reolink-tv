package com.reolinktv.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reolinktv.app.LanguageManager
import com.reolinktv.app.di.AppContainer
import com.reolinktv.app.ui.logs.LogsScreen
import com.reolinktv.app.ui.settings.SettingsScreen
import com.reolinktv.app.ui.settings.SettingsViewModel
import com.reolinktv.app.ui.wall.CameraWallScreen
import com.reolinktv.app.ui.wall.CameraWallViewModel

private enum class Screen { WALL, SETTINGS, LOGS }

@Composable
fun ReolinkTvApp(container: AppContainer) {
    val wallViewModel: CameraWallViewModel = viewModel {
        CameraWallViewModel(
            repository = container.cameraRepository,
            refreshUseCase = container.refreshCamerasUseCase,
            connectUseCase = container.connectCameraUseCase,
            connection = container.connection,
            logger = container.logger,
        )
    }
    val settingsViewModel: SettingsViewModel = viewModel {
        SettingsViewModel(container.credentialStore)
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
            logFilePath = container.logger.logFilePath,
            onLanguageSelected = { LanguageManager.set(it) },
            onRediscover = {
                wallViewModel.rediscover()
                screen = Screen.WALL.name
            },
            onOpenLogs = { screen = Screen.LOGS.name },
            onBack = { screen = Screen.WALL.name },
        )

        Screen.LOGS.name -> LogsScreen(
            entries = container.logger.entries,
            logFilePath = container.logger.logFilePath,
            onClear = { container.logger.clear() },
            onBack = { screen = Screen.SETTINGS.name },
        )
    }
}
