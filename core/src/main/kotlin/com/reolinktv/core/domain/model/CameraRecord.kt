package com.reolinktv.core.domain.model

/**
 * A persisted, known camera.
 *
 * Identity is [id] (the UID), never the IP address — the IP is mutable state
 * and lives inside [presence] when the camera is online.
 */
data class CameraRecord(
    val id: CameraId,
    val displayName: String,
    val model: String?,
    val macAddress: String?,
    val presence: CameraPresence,
    val connection: ConnectionStatus,
    val workingCredentialId: CredentialId?,
)
