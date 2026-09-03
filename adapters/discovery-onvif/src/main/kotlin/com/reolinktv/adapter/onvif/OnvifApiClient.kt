package com.reolinktv.adapter.onvif

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlin.time.Duration.Companion.seconds

/**
 * Thin, unauthenticated ONVIF SOAP client. One function per endpoint; each
 * takes the service URL to talk to. No WS-Security — only open ONVIF servers
 * (go2rtc and similar) are supported.
 */
class OnvifApiClient {

    private val client = HttpClient(CIO) {
        expectSuccess = false
        install(HttpTimeout) {
            connectTimeoutMillis = 10.seconds.inWholeMilliseconds
            requestTimeoutMillis = 15.seconds.inWholeMilliseconds
            socketTimeoutMillis = 15.seconds.inWholeMilliseconds
        }
    }

    suspend fun getDeviceInformation(deviceServiceUrl: String): DeviceInfo {
        val xml = call(
            deviceServiceUrl,
            ACTION_GET_DEVICE_INFORMATION,
            body("GetDeviceInformation", DEVICE_NS)
        )
        return DeviceInfo(
            manufacturer = OnvifXml.firstText(xml, "Manufacturer"),
            model = OnvifXml.firstText(xml, "Model"),
            serialNumber = OnvifXml.firstText(xml, "SerialNumber"),
        )
    }

    suspend fun getCapabilities(deviceServiceUrl: String): Capabilities {
        val xml =
            call(deviceServiceUrl, ACTION_GET_CAPABILITIES, body("GetCapabilities", DEVICE_NS))
        val mediaXAddr = OnvifXml.blocks(xml, "Media").firstOrNull()?.text("XAddr")
        return Capabilities(mediaXAddr)
    }

    suspend fun getVideoSources(mediaServiceUrl: String): List<VideoSource> {
        val xml = call(mediaServiceUrl, ACTION_GET_VIDEO_SOURCES, body("GetVideoSources", MEDIA_NS))
        return OnvifXml.blocks(xml, "VideoSources")
            .mapNotNull { it.attr("token")?.let { token -> VideoSource(token) } }
    }

    suspend fun getProfiles(mediaServiceUrl: String): List<Profile> {
        val xml = call(mediaServiceUrl, ACTION_GET_PROFILES, body("GetProfiles", MEDIA_NS))
        return OnvifXml.blocks(xml, "Profiles").map { el ->
            val encoder = OnvifXml.blocks(el.inner, "VideoEncoderConfiguration").firstOrNull()
            Profile(
                token = el.attr("token").orEmpty(),
                name = el.text("Name"),
                sourceToken = el.text("SourceToken"),
                encoderToken = encoder?.attr("token"),
            )
        }
    }

    suspend fun getVideoEncoderConfigurations(mediaServiceUrl: String): Map<String, Resolution> {
        val xml = call(
            mediaServiceUrl,
            ACTION_GET_VIDEO_ENCODER_CONFIGURATIONS,
            body("GetVideoEncoderConfigurations", MEDIA_NS),
        )
        return OnvifXml.blocks(xml, "Configurations").mapNotNull { el ->
            val token = el.attr("token") ?: return@mapNotNull null
            val width = el.text("Width")?.toIntOrNull()
            val height = el.text("Height")?.toIntOrNull()
            if (width == null || height == null) {
                token to null
            } else {
                token to Resolution(width, height)
            }
        }.filter { it.second != null }.associate { it.first to it.second!! }
    }

    suspend fun getStreamUri(mediaServiceUrl: String, profileToken: String): String? {
        val xml = call(mediaServiceUrl, ACTION_GET_STREAM_URI, getStreamUriBody(profileToken))
        return OnvifXml.firstText(xml, "Uri")
    }

    private suspend fun call(serviceUrl: String, soapAction: String, body: String): String {
        val response = client.post(serviceUrl) {
            header(HttpHeaders.ContentType, ContentType.Application.Soap.toString())
            header("SOAPAction", soapAction)
            setBody(body)
        }
        if (!response.status.isSuccess()) {
            throw OnvifException("HTTP ${response.status.value} from $serviceUrl ($soapAction)")
        }
        return response.bodyAsText()
    }

    private fun body(operation: String, ns: String): String =
        """<s:Envelope xmlns:s="$SOAP_ENV_NS"><s:Body><$operation xmlns="$ns"/></s:Body></s:Envelope>"""

    private fun getStreamUriBody(profileToken: String): String =
        """<s:Envelope xmlns:s="$SOAP_ENV_NS"><s:Body><GetStreamUri xmlns="$MEDIA_NS">
           |<StreamSetup>
           |<Stream xmlns="$SCHEMA_NS">RTP-Unicast</Stream>
           |<Transport xmlns="$SCHEMA_NS"><Protocol>RTSP</Protocol><Tunnel>TCP</Tunnel></Transport>
           |</StreamSetup>
           |<ProfileToken>$profileToken</ProfileToken>
           |</GetStreamUri></s:Body></s:Envelope>""".trimMargin()

    companion object {
        private const val SOAP_ENV_NS = "http://www.w3.org/2003/05/soap-envelope"
        private const val DEVICE_NS = "http://www.onvif.org/ver10/device/wsdl"
        private const val MEDIA_NS = "http://www.onvif.org/ver10/media/wsdl"
        private const val SCHEMA_NS = "http://www.onvif.org/ver10/schema"

        private const val ACTION_GET_DEVICE_INFORMATION = "$DEVICE_NS/GetDeviceInformation"
        private const val ACTION_GET_CAPABILITIES = "$DEVICE_NS/GetCapabilities"
        private const val ACTION_GET_VIDEO_SOURCES = "$MEDIA_NS/GetVideoSources"
        private const val ACTION_GET_PROFILES = "$MEDIA_NS/GetProfiles"
        private const val ACTION_GET_VIDEO_ENCODER_CONFIGURATIONS =
            "$MEDIA_NS/GetVideoEncoderConfigurations"
        private const val ACTION_GET_STREAM_URI = "$MEDIA_NS/GetStreamUri"
    }
}
