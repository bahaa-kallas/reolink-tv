package com.reolinktv.core.camera

import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.ConnectionAttemptResult
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.reconcile.model.ConnectionStatus

/**
 * Connects/disconnects camera streams and reports ongoing state changes.
 */
interface CameraController {
    suspend fun connect(camera: CameraRecord, credential: CredentialPair): ConnectionAttemptResult
    suspend fun disconnect(cameraId: CameraId)
    fun setStateListener(listener: (cameraId: CameraId, state: ConnectionStatus) -> Unit)
}