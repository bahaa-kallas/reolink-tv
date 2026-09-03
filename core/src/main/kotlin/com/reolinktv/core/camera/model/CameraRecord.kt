package com.reolinktv.core.camera.model

import com.reolinktv.core.credentials.model.CredentialId
import com.reolinktv.core.reconcile.model.CameraPresence
import com.reolinktv.core.reconcile.model.ConnectionStatus

/**
 * A persisted, known camera.
 *
 * Identity is [id], never the IP address — the IP is mutable state and lives
 * inside [presence] when the camera is online.
 *
 * [auth] declares whether the camera needs credentials. [streams] is the
 * camera's ordered (lowest-resolution first) playable stream list, produced by
 * the discovery adapter; URLs are credential-free.
 */
data class CameraRecord(
    val id: CameraId,
    val displayName: String,
    val model: String?,
    val macAddress: String?,
    val presence: CameraPresence,
    val connection: ConnectionStatus,
    val workingCredentialId: CredentialId?,
    val auth: CameraAuth,
    val streams: List<StreamUrl> = emptyList(),
)
