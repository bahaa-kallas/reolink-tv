package com.reolinktv.core.camera.model

/** Stable camera identity. For Reolink cameras this is the device UID. */
@JvmInline
value class CameraId(val value: String) {
    init {
        require(value.isNotBlank()) { "CameraId (UID) must not be blank" }
    }
}