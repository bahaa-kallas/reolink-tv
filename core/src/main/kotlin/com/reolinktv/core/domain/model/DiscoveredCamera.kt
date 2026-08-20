package com.reolinktv.core.domain.model

/**
 * A clean domain object produced by a discovery adapter. Contains no wire
 * protocol details — offsets, bytes and sockets stay in the adapter.
 */
data class DiscoveredCamera(
    val id: CameraId,
    val displayName: String,
    val model: String?,
    val macAddress: String?,
    val ip: String,
    val port: Int,
)
