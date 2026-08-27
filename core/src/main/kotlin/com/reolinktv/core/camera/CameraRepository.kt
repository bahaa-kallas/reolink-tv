package com.reolinktv.core.camera

import com.reolinktv.core.camera.model.CameraRecord

/**
 * Persists known cameras.
 */
interface CameraRepository {
    suspend fun load(): List<CameraRecord>
    suspend fun save(cameras: List<CameraRecord>)
}