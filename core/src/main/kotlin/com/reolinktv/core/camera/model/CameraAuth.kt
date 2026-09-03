package com.reolinktv.core.camera.model

/**
 * Whether a camera requires credentials to stream.
 *
 * A camera's auth requirement is intrinsic to the device and is set by the
 * discovery adapter, not derived from the discovery protocol: an open ONVIF
 * server (go2rtc) produces [Open] cameras, while a Reolink camera produces
 * [CredentialsRequired] cameras.
 */
sealed interface CameraAuth {
    data object Open : CameraAuth
    data object CredentialsRequired : CameraAuth
}
