package com.reolinktv.app.di

import android.content.Context
import com.reolinktv.adapter.credentials.AndroidSecureCredentialStore
import com.reolinktv.adapter.discovery.ReolinkUdpDiscoveryAdapter
import com.reolinktv.adapter.persistence.AndroidCameraRepository
import com.reolinktv.adapter.video.ReolinkRtspConnectionAdapter
import com.reolinktv.app.AndroidLogger
import com.reolinktv.app.ApkInstaller
import com.reolinktv.adapter.updates.GitHubReleaseSource
import com.reolinktv.core.ports.CameraDiscoveryPort
import com.reolinktv.core.ports.CameraRepository
import com.reolinktv.core.ports.Clock
import com.reolinktv.core.ports.CredentialStore
import com.reolinktv.core.usecase.CheckForUpdatesUseCase
import com.reolinktv.core.usecase.ConnectCameraUseCase
import com.reolinktv.core.usecase.RefreshCamerasUseCase

/**
 * Manual composition root. Wires core use cases to their adapter implementations
 * explicitly — no DI framework.
 */
class AppContainer(context: Context) {

    val logger = AndroidLogger(context)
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
}
