package com.reolinktv.core.reconcile.model

import kotlin.time.Instant

/**
 * Whether a camera is reachable on the network.
 *
 * The IP/port only exist when the camera is [Online] — this makes states like
 * "offline but I know its IP" (and, conversely, "online but no IP")
 * unrepresentable.
 */
sealed interface CameraPresence {
    data object Offline : CameraPresence

    data class Online(
        val ip: String,
        val port: Int,
        val lastSeen: Instant,
    ) : CameraPresence
}