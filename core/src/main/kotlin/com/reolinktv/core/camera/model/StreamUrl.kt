package com.reolinktv.core.camera.model

/**
 * A single playable stream of a camera, ordered lowest-resolution first within
 * its list.
 *
 * [url] is a credential-free RTSP URL; for cameras that require credentials the
 * adapter that plays it injects the username/password at connect time.
 */
data class StreamUrl(
    val label: String,
    val url: String,
)
