package com.reolinktv.adapter.onvif

/** Parsed device information from the ONVIF device service. */
data class DeviceInfo(
    val manufacturer: String?,
    val model: String?,
    val serialNumber: String?,
)

/** A media service capability address (the XAddr for GetProfiles etc.). */
data class Capabilities(
    val mediaXAddr: String?,
)

/** A video source (one per physical camera behind an ONVIF device). */
data class VideoSource(
    val token: String,
)

data class Resolution(val width: Int, val height: Int)

/** A media profile (a stream configuration) referencing a video source. */
data class Profile(
    val token: String,
    val name: String?,
    val sourceToken: String?,
    val encoderToken: String?,
)

/** A device discovered via WS-Discovery before its streams are resolved. */
data class DeviceEndpoint(
    val deviceId: String?,
    val xaddrs: String,
)

class OnvifException(message: String, cause: Throwable? = null) : Exception(message, cause)
