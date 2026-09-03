package com.reolinktv.core.camera

import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.ConnectionAttemptResult
import com.reolinktv.core.camera.model.StreamUrl
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.reconcile.model.ConnectionStatus

/**
 * In-memory [CameraController] test double. Records every connect call and
 * returns a configurable result.
 */
class FakeCameraController(
    private val onConnect: (CameraRecord, CredentialPair?, StreamUrl) -> ConnectionAttemptResult =
        { _, _, _ -> ConnectionAttemptResult.Success },
) : CameraController {

    data class ConnectCall(
        val camera: CameraRecord,
        val credential: CredentialPair?,
        val stream: StreamUrl
    )

    val connectCalls = mutableListOf<ConnectCall>()

    override suspend fun connect(
        camera: CameraRecord,
        credential: CredentialPair?,
        stream: StreamUrl,
    ): ConnectionAttemptResult {
        connectCalls += ConnectCall(camera, credential, stream)
        return onConnect(camera, credential, stream)
    }

    override suspend fun switchStream(cameraId: CameraId, stream: StreamUrl) = Unit

    override suspend fun disconnect(cameraId: CameraId) = Unit

    override fun setStateListener(listener: (CameraId, ConnectionStatus) -> Unit) = Unit
}
