package com.reolinktv.core.camera

import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.ConnectionAttemptResult
import com.reolinktv.core.camera.model.StreamUrl
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.reconcile.model.ConnectionStatus

/**
 * Connects/disconnects camera streams and reports ongoing state changes.
 *
 * The stream URL to play is passed in as [StreamUrl]; [credential] is null for
 * cameras that don't require auth. The implementation owns how the credential is
 * applied to the RTSP URL.
 */
interface CameraController {
    suspend fun connect(
        camera: CameraRecord,
        credential: CredentialPair?,
        stream: StreamUrl
    ): ConnectionAttemptResult

    suspend fun switchStream(cameraId: CameraId, stream: StreamUrl)
    suspend fun disconnect(cameraId: CameraId)
    fun setStateListener(listener: (cameraId: CameraId, state: ConnectionStatus) -> Unit)
}
