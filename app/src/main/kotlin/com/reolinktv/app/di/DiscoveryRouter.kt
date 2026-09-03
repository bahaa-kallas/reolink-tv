package com.reolinktv.app.di

import com.reolinktv.adapter.persistence.settings.AndroidDiscoveryProtocolStore
import com.reolinktv.adapter.persistence.settings.DiscoveryProtocol
import com.reolinktv.core.camera.CameraDiscoveryPort
import com.reolinktv.core.camera.model.DiscoveredCamera

/**
 * Routes discovery to the adapter for the currently selected protocol. Lives in
 * the composition root — the core never sees which protocols exist.
 */
class DiscoveryRouter(
    private val reolink: CameraDiscoveryPort,
    private val onvif: CameraDiscoveryPort,
    private val store: AndroidDiscoveryProtocolStore,
) : CameraDiscoveryPort {

    override suspend fun discover(): List<DiscoveredCamera> =
        when (store.get()) {
            DiscoveryProtocol.REOLINK -> reolink.discover()
            DiscoveryProtocol.ONVIF -> onvif.discover()
        }
}
