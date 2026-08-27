package com.reolinktv.core.camera

import com.reolinktv.core.camera.model.DiscoveredCamera

/**
 *  Discovers cameras on the local network. Implementation owns the wire protocol.
 */
interface CameraDiscoveryPort {
    suspend fun discover(): List<DiscoveredCamera>
}