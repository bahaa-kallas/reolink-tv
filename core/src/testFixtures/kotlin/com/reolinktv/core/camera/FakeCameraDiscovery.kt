package com.reolinktv.core.camera

import com.reolinktv.core.camera.model.DiscoveredCamera

/**
 * [CameraDiscoveryPort] test double that returns a fixed list.
 */
class FakeCameraDiscovery(private val cameras: List<DiscoveredCamera> = emptyList()) :
    CameraDiscoveryPort {
    override suspend fun discover(): List<DiscoveredCamera> = cameras
}
