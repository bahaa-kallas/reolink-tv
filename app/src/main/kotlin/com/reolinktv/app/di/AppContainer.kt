package com.reolinktv.app.di

import android.content.Context
import com.reolinktv.adapter.discovery.ReolinkUdpDiscoveryAdapter
import com.reolinktv.adapter.onvif.OnvifApiClient
import com.reolinktv.adapter.onvif.OnvifDiscoveryAdapter
import com.reolinktv.adapter.persistence.cameras.AndroidCameraRepository
import com.reolinktv.adapter.persistence.credentials.AndroidSecureCredentialStore
import com.reolinktv.adapter.persistence.settings.AndroidDiscoveryProtocolStore
import com.reolinktv.adapter.updates.GitHubAppReleaseProvider
import com.reolinktv.adapter.video.ReolinkCameraAdapter
import com.reolinktv.adapter.video.player.VideoPlayerProvider
import com.reolinktv.app.ApkInstaller
import com.reolinktv.app.logging.FileLogAdapter
import com.reolinktv.app.logging.LogcatLogAdapter
import com.reolinktv.app.logging.UiLogBuffer
import com.reolinktv.core.camera.CameraController
import com.reolinktv.core.camera.CameraDiscoveryPort
import com.reolinktv.core.camera.CameraRepository
import com.reolinktv.core.camera.ConnectCameraUseCase
import com.reolinktv.core.credentials.CredentialStore
import com.reolinktv.core.logging.CompositeLogger
import com.reolinktv.core.logging.Logger
import com.reolinktv.core.reconcile.RefreshCamerasUseCase
import com.reolinktv.core.update.AppReleaseProvider
import kotlin.time.Clock

/**
 * Manual composition root. Wires core use cases to their adapter implementations
 * explicitly — no DI framework.
 */
class AppContainer(context: Context) {
    val clock: Clock = Clock.System
    val fileLog = FileLogAdapter(context)
    val uiLogBuffer = UiLogBuffer()
    val logger: Logger = CompositeLogger(clock).apply {
        register(LogcatLogAdapter())
        register(fileLog)
        register(uiLogBuffer)
    }

    init {
        logger.info(TAG, "session started")
        fileLog.logFilePath?.let { logger.info(TAG, "log file: $it") }
    }

    val cameraRepository: CameraRepository = AndroidCameraRepository(context)
    val credentialStore: CredentialStore = AndroidSecureCredentialStore(context)
    val discoveryProtocolStore = AndroidDiscoveryProtocolStore(context)

    val reolinkDiscovery: CameraDiscoveryPort = ReolinkUdpDiscoveryAdapter(logger = logger)
    val onvifDiscovery: CameraDiscoveryPort =
        OnvifDiscoveryAdapter(apiClient = OnvifApiClient(), logger = logger)
    val discovery: CameraDiscoveryPort =
        DiscoveryRouter(reolinkDiscovery, onvifDiscovery, discoveryProtocolStore)

    val reolinkCameraAdapter = ReolinkCameraAdapter(context, logger)

    val cameraController: CameraController = reolinkCameraAdapter

    val videoPlayerProvider: VideoPlayerProvider = reolinkCameraAdapter

    val releaseProvider: AppReleaseProvider = GitHubAppReleaseProvider(logger = logger)

    val refreshCamerasUseCase = RefreshCamerasUseCase(discovery, cameraRepository, clock)
    val connectCameraUseCase = ConnectCameraUseCase(cameraRepository, credentialStore, cameraController)

    val apkInstaller = ApkInstaller(context)

    private companion object {
        const val TAG = "ReolinkApp"
    }
}
