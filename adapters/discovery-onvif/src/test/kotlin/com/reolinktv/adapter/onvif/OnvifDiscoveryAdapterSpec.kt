package com.reolinktv.adapter.onvif

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.containing
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration
import com.reolinktv.core.camera.model.CameraAuth
import com.reolinktv.core.camera.model.StreamUrl
import com.reolinktv.core.logging.FakeLogger
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds

/**
 * End-to-end discovery test: a real WS-Discovery UDP responder plus a mocked
 * ONVIF HTTP server (WireMock). The adapter's real [OnvifApiClient] is used —
 * no fake client.
 */
class OnvifDiscoveryAdapterSpec : StringSpec({

    "discovers a device and resolves one camera per video source, ordered low to high" {
        val server = WireMockServer(WireMockConfiguration.options().dynamicPort())
        server.start()
        val responder = startProbeResponder(server.baseUrl())

        try {
            stubServer(server, includeCapabilities = true)

            val adapter = OnvifDiscoveryAdapter(
                apiClient = OnvifApiClient(),
                logger = FakeLogger(),
                probeAddress = InetAddress.getByName("127.0.0.1"),
                probePort = responder.port,
                timeout = 2.seconds,
            )

            val cameras = adapter.discover()

            cameras.size shouldBe 1
            val camera = cameras.single()
            camera.auth shouldBe CameraAuth.Open
            camera.id.value shouldBe "urn:uuid:device-1::vs-front"
            camera.displayName shouldBe "vs-front"
            camera.model shouldBe "go2rtc"
            camera.ip shouldBe "localhost"
            camera.port shouldBe server.port()
            camera.streams shouldBe listOf(
                StreamUrl("640x360", "rtsp://cam:8554/front-sub"),
                StreamUrl("1920x1080", "rtsp://cam:8554/front-main"),
            )
        } finally {
            responder.socket.close()
            server.stop()
        }
    }

    "derives the media service URL when capabilities omit the media XAddr" {
        val server = WireMockServer(WireMockConfiguration.options().dynamicPort())
        server.start()
        val responder = startProbeResponder(server.baseUrl())

        try {
            stubServer(server, includeCapabilities = false)

            val adapter = OnvifDiscoveryAdapter(
                apiClient = OnvifApiClient(),
                logger = FakeLogger(),
                probeAddress = InetAddress.getByName("127.0.0.1"),
                probePort = responder.port,
                timeout = 2.seconds,
            )

            val cameras = adapter.discover()

            cameras.size shouldBe 1
            cameras.single().streams.size shouldBe 2
        } finally {
            responder.socket.close()
            server.stop()
        }
    }
})

private fun stubServer(server: WireMockServer, includeCapabilities: Boolean) {
    val base = server.baseUrl()

    server.stubFor(
        post(urlPathEqualTo("/onvif/device_service"))
            .withRequestBody(containing("GetDeviceInformation"))
            .willReturn(OnvifFixtures.soapOk(OnvifFixtures.deviceInformation))
    )

    val capabilitiesBody = if (includeCapabilities) {
        OnvifFixtures.capabilities("$base/onvif/media_service")
    } else {
        "<s:Envelope xmlns:s=\"http://www.w3.org/2003/05/soap-envelope\"><s:Body>" +
                "<tds:GetCapabilitiesResponse xmlns:tds=\"http://www.onvif.org/ver10/device/wsdl\">" +
                "<tds:Capabilities><tt:Media xmlns:tt=\"http://www.onvif.org/ver10/schema\"/>" +
                "</tds:Capabilities></tds:GetCapabilitiesResponse></s:Body></s:Envelope>"
    }
    server.stubFor(
        post(urlPathEqualTo("/onvif/device_service"))
            .withRequestBody(containing("GetCapabilities"))
            .willReturn(OnvifFixtures.soapOk(capabilitiesBody))
    )

    server.stubFor(
        post(urlPathEqualTo("/onvif/media_service"))
            .withRequestBody(containing("GetProfiles"))
            .willReturn(OnvifFixtures.soapOk(OnvifFixtures.profiles))
    )

    server.stubFor(
        post(urlPathEqualTo("/onvif/media_service"))
            .withRequestBody(containing("GetVideoEncoderConfigurations"))
            .willReturn(OnvifFixtures.soapOk(OnvifFixtures.encoderConfigurations))
    )

    server.stubFor(
        post(urlPathEqualTo("/onvif/media_service"))
            .withRequestBody(containing("GetStreamUri"))
            .withRequestBody(containing("prof-main"))
            .willReturn(OnvifFixtures.soapOk(OnvifFixtures.streamUri("rtsp://cam:8554/front-main")))
    )
    server.stubFor(
        post(urlPathEqualTo("/onvif/media_service"))
            .withRequestBody(containing("GetStreamUri"))
            .withRequestBody(containing("prof-sub"))
            .willReturn(OnvifFixtures.soapOk(OnvifFixtures.streamUri("rtsp://cam:8554/front-sub")))
    )
}

private data class ProbeResponder(val socket: DatagramSocket, val port: Int)

private fun startProbeResponder(baseUrl: String): ProbeResponder {
    val socket = DatagramSocket(InetSocketAddress("127.0.0.1", 0))
    val port = socket.localPort
    val probeMatch =
        OnvifFixtures.probeMatch("$baseUrl/onvif/device_service").toByteArray(Charsets.UTF_8)

    thread(isDaemon = true) {
        try {
            val buffer = ByteArray(16 * 1024)
            val packet = DatagramPacket(buffer, buffer.size)
            socket.receive(packet)
            socket.send(DatagramPacket(probeMatch, probeMatch.size, packet.address, packet.port))
        } catch (_: Exception) {
        }
    }
    return ProbeResponder(socket, port)
}
