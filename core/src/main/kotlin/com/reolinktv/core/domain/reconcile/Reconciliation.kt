package com.reolinktv.core.domain.reconcile

import com.reolinktv.core.domain.model.CameraId
import com.reolinktv.core.domain.model.CameraRecord

data class ReconciliationResult(
    val records: List<CameraRecord>,
    val events: List<ReconciliationEvent>,
)

sealed interface ReconciliationEvent {
    data class CameraAdded(val cameraId: CameraId) : ReconciliationEvent
    data class CameraIpChanged(val cameraId: CameraId, val oldIp: String?, val newIp: String) : ReconciliationEvent
    data class CameraMarkedOffline(val cameraId: CameraId) : ReconciliationEvent
    data class CameraReturnedOnline(val cameraId: CameraId) : ReconciliationEvent
    data class DuplicateDiscoveryIgnored(val cameraId: CameraId) : ReconciliationEvent
}
