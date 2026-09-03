package com.reolinktv.core.camera.model

/**
 * A clean domain object produced by a discovery adapter. Contains no wire
 * protocol details — offsets, bytes and sockets stay in the adapter.
 *
 * [streams] is the camera's full, playable stream list, ordered lowest
 * resolution first (the first entry is the default). Each adapter returns the
 * streams it knows how to play; URLs are credential-free — credentials are
 * injected at connect time for [auth] == [CameraAuth.CredentialsRequired].
 */
data class DiscoveredCamera(
    val id: CameraId,
    val displayName: String,
    val model: String?,
    val macAddress: String?,
    val ip: String,
    val port: Int,
    val auth: CameraAuth,
    val streams: List<StreamUrl> = emptyList(),
)
