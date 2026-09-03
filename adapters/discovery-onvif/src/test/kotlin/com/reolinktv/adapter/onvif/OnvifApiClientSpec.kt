package com.reolinktv.adapter.onvif

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.containing
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

/**
 * Exercises [OnvifApiClient] against a mocked ONVIF server (WireMock). One
 * endpoint per test: assert the request is routed to the right operation and
 * the response is parsed back into typed models.
 */
class OnvifApiClientSpec : StringSpec({

    "parses device information" {
        withServer { server ->
            server.stubFor(
                post(urlPathEqualTo("/onvif/device_service"))
                    .withRequestBody(containing("GetDeviceInformation"))
                    .willReturn(OnvifFixtures.soapOk(OnvifFixtures.deviceInformation))
            )

            val info =
                OnvifApiClient().getDeviceInformation("${server.baseUrl()}/onvif/device_service")

            info.manufacturer shouldBe "go2rtc"
            info.model shouldBe "go2rtc"
            info.serialNumber shouldBe "go2rtc-serial"
        }
    }

    "parses the media XAddr out of capabilities" {
        withServer { server ->
            server.stubFor(
                post(urlPathEqualTo("/onvif/device_service"))
                    .withRequestBody(containing("GetCapabilities"))
                    .willReturn(OnvifFixtures.soapOk(OnvifFixtures.capabilities("http://cam/onvif/media_service")))
            )

            val caps = OnvifApiClient().getCapabilities("${server.baseUrl()}/onvif/device_service")

            caps.mediaXAddr shouldBe "http://cam/onvif/media_service"
        }
    }

    "parses video sources" {
        withServer { server ->
            server.stubFor(
                post(urlPathEqualTo("/onvif/media_service"))
                    .withRequestBody(containing("GetVideoSources"))
                    .willReturn(OnvifFixtures.soapOk(OnvifFixtures.videoSources))
            )

            val sources =
                OnvifApiClient().getVideoSources("${server.baseUrl()}/onvif/media_service")

            sources.map { it.token } shouldBe listOf("vs-front", "vs-back")
        }
    }

    "parses profiles with their source and encoder tokens" {
        withServer { server ->
            server.stubFor(
                post(urlPathEqualTo("/onvif/media_service"))
                    .withRequestBody(containing("GetProfiles"))
                    .willReturn(OnvifFixtures.soapOk(OnvifFixtures.profiles))
            )

            val profiles = OnvifApiClient().getProfiles("${server.baseUrl()}/onvif/media_service")

            profiles.map { it.token } shouldBe listOf("prof-main", "prof-sub")
            profiles.map { it.sourceToken } shouldBe listOf("vs-front", "vs-front")
            profiles.map { it.encoderToken } shouldBe listOf("enc-main", "enc-sub")
        }
    }

    "parses encoder resolutions" {
        withServer { server ->
            server.stubFor(
                post(urlPathEqualTo("/onvif/media_service"))
                    .withRequestBody(containing("GetVideoEncoderConfigurations"))
                    .willReturn(OnvifFixtures.soapOk(OnvifFixtures.encoderConfigurations))
            )

            val encoders =
                OnvifApiClient().getVideoEncoderConfigurations("${server.baseUrl()}/onvif/media_service")

            encoders["enc-main"] shouldBe Resolution(1920, 1080)
            encoders["enc-sub"] shouldBe Resolution(640, 360)
        }
    }

    "parses the stream URI" {
        withServer { server ->
            server.stubFor(
                post(urlPathEqualTo("/onvif/media_service"))
                    .withRequestBody(containing("GetStreamUri"))
                    .willReturn(OnvifFixtures.soapOk(OnvifFixtures.streamUri("rtsp://cam:8554/front")))
            )

            val uri =
                OnvifApiClient().getStreamUri("${server.baseUrl()}/onvif/media_service", "prof-sub")

            uri shouldBe "rtsp://cam:8554/front"
        }
    }
})

private suspend fun withServer(block: suspend (WireMockServer) -> Unit) {
    val server = WireMockServer(WireMockConfiguration.options().dynamicPort())
    server.start()
    try {
        block(server)
    } finally {
        server.stop()
    }
}
