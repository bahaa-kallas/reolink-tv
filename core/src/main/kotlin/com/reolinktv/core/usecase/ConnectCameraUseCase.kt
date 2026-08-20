package com.reolinktv.core.usecase

import com.reolinktv.core.domain.credentials.CredentialOrdering
import com.reolinktv.core.domain.model.CameraId
import com.reolinktv.core.domain.model.CameraRecord
import com.reolinktv.core.domain.model.ConnectionAttemptResult
import com.reolinktv.core.domain.model.CredentialId
import com.reolinktv.core.ports.CameraConnectionPort
import com.reolinktv.core.ports.CameraRepository
import com.reolinktv.core.ports.CredentialStore

sealed interface ConnectOutcome {
    data object NotFound : ConnectOutcome
    data object NoCredentials : ConnectOutcome
    data object AuthenticationFailed : ConnectOutcome
    data class ConnectionFailed(val reason: String) : ConnectOutcome
    data class Connected(val credentialId: CredentialId) : ConnectOutcome
}

/**
 * Connects a camera, resolving which credential pair to use.
 *
 * The previously successful credential is tried first; only if it fails do the
 * remaining credentials get attempted. On success the winning credential is
 * remembered on the camera record.
 */
class ConnectCameraUseCase(
    private val repository: CameraRepository,
    private val credentialStore: CredentialStore,
    private val connection: CameraConnectionPort,
) {
    suspend fun connect(cameraId: CameraId): ConnectOutcome {
        val cameras = repository.load()
        val camera = cameras.firstOrNull { it.id == cameraId } ?: return ConnectOutcome.NotFound

        val credentials = credentialStore.list()
        if (credentials.isEmpty()) return ConnectOutcome.NoCredentials

        val ordered = CredentialOrdering.order(credentials, camera.workingCredentialId)
        for (credential in ordered) {
            when (val result = connection.connect(camera, credential)) {
                ConnectionAttemptResult.Success -> {
                    persistWorkingCredential(cameras, cameraId, credential.id)
                    return ConnectOutcome.Connected(credential.id)
                }
                ConnectionAttemptResult.AuthenticationFailed -> continue
                is ConnectionAttemptResult.ConnectionFailed -> {
                    return ConnectOutcome.ConnectionFailed(result.reason)
                }
            }
        }

        return ConnectOutcome.AuthenticationFailed
    }

    private suspend fun persistWorkingCredential(
        cameras: List<CameraRecord>,
        cameraId: CameraId,
        credentialId: CredentialId,
    ) {
        val updated = cameras.map {
            if (it.id == cameraId) it.copy(workingCredentialId = credentialId) else it
        }
        repository.save(updated)
    }
}
