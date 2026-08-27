package com.reolinktv.core.reconcile.model

import com.reolinktv.core.camera.model.CameraId

sealed interface ReconciliationEvent {
    data class CameraAdded(val cameraId: CameraId) : ReconciliationEvent
    data class CameraIpChanged(val cameraId: CameraId, val oldIp: String?, val newIp: String) : ReconciliationEvent
    data class CameraMarkedOffline(val cameraId: CameraId) : ReconciliationEvent
    data class CameraReturnedOnline(val cameraId: CameraId) : ReconciliationEvent
    data class DuplicateDiscoveryIgnored(val cameraId: CameraId) : ReconciliationEvent
}