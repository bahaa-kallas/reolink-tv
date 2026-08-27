package com.reolinktv.core.camera

import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.ConnectionAttemptResult
import com.reolinktv.core.credentials.model.CredentialId
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.credentials.CredentialStore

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
    private val connection: CameraController,
) {
    suspend fun connect(cameraId: CameraId): ConnectOutcome {
        val cameras = repository.load()
        val camera = cameras.firstOrNull { it.id == cameraId } ?: return ConnectOutcome.NotFound

        val credentials = credentialStore.list()
        if (credentials.isEmpty()) return ConnectOutcome.NoCredentials

        val ordered = order(credentials, camera.workingCredentialId)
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


    /**
     * Returns credentials in the order they should be attempted for a camera.
     *
     * If [knownWorking] is set, that credential is tried FIRST; the remaining
     * credentials follow in their original order. When it is null, the original
     * order is preserved.
     */
    private fun order(
        credentials: List<CredentialPair>,
        knownWorking: CredentialId?,
    ): List<CredentialPair> {
        if (knownWorking == null) return credentials
        val known = credentials.filter { it.id == knownWorking }
        val rest = credentials.filter { it.id != knownWorking }
        return known + rest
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
