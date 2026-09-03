package com.reolinktv.adapter.onvif

import com.reolinktv.core.camera.CameraDiscoveryPort
import com.reolinktv.core.camera.model.CameraAuth
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.DiscoveredCamera
import com.reolinktv.core.camera.model.StreamUrl
import com.reolinktv.core.logging.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URI
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * ONVIF WS-Discovery adapter.
 *
 * Sends a WS-Discovery Probe (UDP multicast), collects ProbeMatch replies, then
 * resolves each device into one-or-more cameras via the injected [OnvifApiClient]:
 * each ONVIF *video source* becomes a camera whose stream list is its profiles,
 * ordered lowest-resolution first.
 *
 * The probe target is injectable so tests can point it at a local UDP socket
 * instead of real multicast.
 */
class OnvifDiscoveryAdapter(
    private val apiClient: OnvifApiClient,
    private val logger: Logger,
    private val probeAddress: InetAddress = InetAddress.getByName(OnvifProbeParser.PROBE_ADDRESS),
    private val probePort: Int = OnvifProbeParser.PROBE_PORT,
    private val timeout: Duration = 5.seconds,
) : CameraDiscoveryPort {

    override suspend fun discover(): List<DiscoveredCamera> = withContext(Dispatchers.IO) {
        val devices = probe()
        val cameras = mutableListOf<DiscoveredCamera>()
        for (device in devices) {
            cameras += resolveDevice(device)
        }
        logger.info(TAG, "discovery complete: ${cameras.size} camera(s) found")
        cameras
    }

    private fun probe(): List<DeviceEndpoint> {
        val byDevice = LinkedHashMap<String, DeviceEndpoint>()
        val socket = DatagramSocket()
        try {
            val ping = OnvifProbeParser.buildProbe()
            socket.send(DatagramPacket(ping, ping.size, probeAddress, probePort))
            logger.info(TAG, "sent WS-Discovery probe to $probeAddress:$probePort")

            val buffer = ByteArray(16 * 1024)
            val mark = TimeSource.Monotonic.markNow()
            while (mark.elapsedNow() < timeout) {
                val remaining = timeout - mark.elapsedNow()
                socket.soTimeout = remaining.inWholeMilliseconds.toInt().coerceAtLeast(1)
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val data = packet.data.copyOfRange(packet.offset, packet.offset + packet.length)
                    val matches = OnvifProbeParser.parseProbeMatches(String(data, Charsets.UTF_8))
                    for (match in matches) {
                        byDevice[match.deviceId ?: match.xaddrs] = match
                    }
                } catch (e: SocketTimeoutException) {
                    break
                } catch (e: Exception) {
                    logger.warn(TAG, "error receiving probe reply: ${e.message}")
                }
            }
        } catch (e: Exception) {
            logger.warn(TAG, "probe failed: ${e.message}")
        } finally {
            runCatching { socket.close() }
        }
        return byDevice.values.toList()
    }

    private suspend fun resolveDevice(device: DeviceEndpoint): List<DiscoveredCamera> = try {
        val info = apiClient.getDeviceInformation(device.xaddrs)
        val mediaUrl = apiClient.getCapabilities(device.xaddrs).mediaXAddr
            ?.takeIf { it.isNotBlank() }
            ?: deriveMediaUrl(device.xaddrs)

        val profiles = apiClient.getProfiles(mediaUrl)
        val encoders = apiClient.getVideoEncoderConfigurations(mediaUrl)

        val deviceKey = device.deviceId ?: device.xaddrs
        val deviceName = listOf(info.manufacturer, info.model)
            .filterNotNull()
            .filter { it.isNotBlank() }
            .joinToString(" ")

        val groups: List<List<Profile>> = profiles
            .groupBy { it.sourceToken }
            .values
            .toList()
            .ifEmpty { profiles.map { listOf(it) } }

        groups.mapIndexed { index, group ->
            val sourceToken = group.firstOrNull()?.sourceToken
                ?.takeIf { it.isNotBlank() }
                ?: "source$index"

            val streams = group
                .mapNotNull { profile ->
                    val uri =
                        apiClient.getStreamUri(mediaUrl, profile.token) ?: return@mapNotNull null
                    val resolution = profile.encoderToken?.let { encoders[it] }
                    StreamUrl(label = streamLabel(profile, resolution), url = uri) to resolution
                }
                .sortedBy { (_, resolution) ->
                    (resolution?.width ?: 0) * (resolution?.height ?: 0)
                }
                .map { it.first }

            DiscoveredCamera(
                id = CameraId("$deviceKey::$sourceToken"),
                displayName = sourceToken.ifBlank { deviceName.ifBlank { "ONVIF camera" } },
                model = info.model?.takeIf { it.isNotBlank() },
                macAddress = null,
                ip = host(device.xaddrs),
                port = port(device.xaddrs),
                auth = CameraAuth.Open,
                streams = streams,
            )
        }
    } catch (e: Exception) {
        logger.warn(TAG, "failed to resolve ONVIF device ${device.xaddrs}: ${e.message}")
        emptyList()
    }

    private fun streamLabel(profile: Profile, resolution: Resolution?): String =
        when {
            resolution != null -> "${resolution.width}x${resolution.height}"
            !profile.name.isNullOrBlank() -> profile.name
            else -> "Stream"
        }

    private fun deriveMediaUrl(deviceServiceUrl: String): String =
        if (deviceServiceUrl.contains("device_service")) {
            deviceServiceUrl.replace("device_service", "media_service")
        } else {
            deviceServiceUrl
        }

    private fun host(xaddrs: String): String = runCatching { URI(xaddrs).host }.getOrDefault(xaddrs)

    private fun port(xaddrs: String): Int =
        runCatching { URI(xaddrs).port.takeIf { it != -1 } ?: 80 }.getOrDefault(80)

    private companion object {
        const val TAG = "OnvifDiscovery"
    }
}
