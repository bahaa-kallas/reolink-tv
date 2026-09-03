package com.reolinktv.core.camera

import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.credentials.model.CredentialId

/**
 * In-memory [CameraRepository] test double.
 */
class FakeCameraRepository(initial: List<CameraRecord> = emptyList()) : CameraRepository {

    var cameras: List<CameraRecord> = initial
        private set

    override suspend fun load(): List<CameraRecord> = cameras

    override suspend fun save(cameras: List<CameraRecord>) {
        this.cameras = cameras
    }

    fun persistedWorkingCredential(cameraId: CameraId): CredentialId? =
        cameras.firstOrNull { it.id == cameraId }?.workingCredentialId
}
