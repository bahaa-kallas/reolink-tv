package com.reolinktv.app.di

import android.content.Context
import com.reolinktv.adapter.credentials.AndroidSecureCredentialStore
import com.reolinktv.adapter.discovery.ReolinkUdpDiscoveryAdapter
import com.reolinktv.adapter.persistence.AndroidCameraRepository
import com.reolinktv.adapter.updates.GitHubReleaseSource
import com.reolinktv.adapter.video.ReolinkRtspConnectionAdapter
import com.reolinktv.app.ApkInstaller
import com.reolinktv.app.logging.FileLogAdapter
import com.reolinktv.app.logging.LogcatLogAdapter
import com.reolinktv.app.logging.UiLogBuffer
import com.reolinktv.core.ports.CameraDiscoveryPort
import com.reolinktv.core.ports.CameraRepository
import com.reolinktv.core.ports.Clock
import com.reolinktv.core.ports.CompositeLogger
import com.reolinktv.core.ports.CredentialStore
import com.reolinktv.core.ports.Logger
import com.reolinktv.core.usecase.CheckForUpdatesUseCase
import com.reolinktv.core.usecase.ConnectCameraUseCase
import com.reolinktv.core.usecase.RefreshCamerasUseCase

/**
 * Manual composition root. Wires core use cases to their adapter implementations
 * explicitly — no DI framework.
 */
class AppContainer(context: Context) {

    val fileLog = FileLogAdapter(context)
    val uiLogBuffer = UiLogBuffer()
    val logger: Logger = CompositeLogger().apply {
        register(LogcatLogAdapter())
        register(fileLog)
        register(uiLogBuffer)
    }

    init {
        logger.info(TAG, "session started")
        fileLog.logFilePath?.let { logger.info(TAG, "log file: $it") }
    }

    val clock: Clock = Clock { kotlin.time.Clock.System.now() }

    val cameraRepository: CameraRepository = AndroidCameraRepository(context)
    val credentialStore: CredentialStore = AndroidSecureCredentialStore(context)
    val discovery: CameraDiscoveryPort = ReolinkUdpDiscoveryAdapter(logger = logger)
    val connection: ReolinkRtspConnectionAdapter = ReolinkRtspConnectionAdapter(context, logger)

    val refreshCamerasUseCase = RefreshCamerasUseCase(discovery, cameraRepository, clock)
    val connectCameraUseCase = ConnectCameraUseCase(cameraRepository, credentialStore, connection)

    val releaseSource = GitHubReleaseSource(logger = logger)
    val checkForUpdatesUseCase = CheckForUpdatesUseCase(releaseSource)
    val apkInstaller = ApkInstaller(context)

    private companion object {
        const val TAG = "ReolinkApp"
    }
}
