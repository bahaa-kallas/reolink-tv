package com.reolinktv.adapter.onvif

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder
import com.github.tomakehurst.wiremock.client.WireMock.aResponse

/** Canned ONVIF SOAP responses for integration tests. */
object OnvifFixtures {

    private const val SOAP_ENV = "http://www.w3.org/2003/05/soap-envelope"
    private const val DEVICE_NS = "http://www.onvif.org/ver10/device/wsdl"
    private const val MEDIA_NS = "http://www.onvif.org/ver10/media/wsdl"
    private const val SCHEMA_NS = "http://www.onvif.org/ver10/schema"

    fun soapOk(body: String): ResponseDefinitionBuilder =
        aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/soap+xml; charset=utf-8")
            .withBody(body)

    val deviceInformation = """
        <s:Envelope xmlns:s="$SOAP_ENV"><s:Body>
        <tds:GetDeviceInformationResponse xmlns:tds="$DEVICE_NS">
        <tds:Manufacturer>go2rtc</tds:Manufacturer>
        <tds:Model>go2rtc</tds:Model>
        <tds:FirmwareVersion>1.9.2</tds:FirmwareVersion>
        <tds:SerialNumber>go2rtc-serial</tds:SerialNumber>
        <tds:HardwareId>go2rtc-hw</tds:HardwareId>
        </tds:GetDeviceInformationResponse>
        </s:Body></s:Envelope>
    """.trimIndent()

    fun capabilities(mediaXAddr: String) = """
        <s:Envelope xmlns:s="$SOAP_ENV"><s:Body>
        <tds:GetCapabilitiesResponse xmlns:tds="$DEVICE_NS">
        <tds:Capabilities>
        <tt:Media xmlns:tt="$SCHEMA_NS"><tt:XAddr>$mediaXAddr</tt:XAddr></tt:Media>
        </tds:Capabilities>
        </tds:GetCapabilitiesResponse>
        </s:Body></s:Envelope>
    """.trimIndent()

    val videoSources = """
        <s:Envelope xmlns:s="$SOAP_ENV"><s:Body>
        <trt:GetVideoSourcesResponse xmlns:trt="$MEDIA_NS">
        <trt:VideoSources token="vs-front"><tt:Framerate xmlns:tt="$SCHEMA_NS">30</tt:Framerate></trt:VideoSources>
        <trt:VideoSources token="vs-back"></trt:VideoSources>
        </trt:GetVideoSourcesResponse>
        </s:Body></s:Envelope>
    """.trimIndent()

    val profiles = """
        <s:Envelope xmlns:s="$SOAP_ENV"><s:Body>
        <trt:GetProfilesResponse xmlns:trt="$MEDIA_NS">
        <trt:Profiles token="prof-main" fixed="true">
        <tt:Name xmlns:tt="$SCHEMA_NS">MainStream</tt:Name>
        <tt:VideoSourceConfiguration xmlns:tt="$SCHEMA_NS"><tt:SourceToken>vs-front</tt:SourceToken></tt:VideoSourceConfiguration>
        <tt:VideoEncoderConfiguration xmlns:tt="$SCHEMA_NS" token="enc-main"/>
        </trt:Profiles>
        <trt:Profiles token="prof-sub">
        <tt:Name xmlns:tt="$SCHEMA_NS">SubStream</tt:Name>
        <tt:VideoSourceConfiguration xmlns:tt="$SCHEMA_NS"><tt:SourceToken>vs-front</tt:SourceToken></tt:VideoSourceConfiguration>
        <tt:VideoEncoderConfiguration xmlns:tt="$SCHEMA_NS" token="enc-sub"/>
        </trt:Profiles>
        </trt:GetProfilesResponse>
        </s:Body></s:Envelope>
    """.trimIndent()

    val encoderConfigurations = """
        <s:Envelope xmlns:s="$SOAP_ENV"><s:Body>
        <trt:GetVideoEncoderConfigurationsResponse xmlns:trt="$MEDIA_NS">
        <trt:Configurations token="enc-main"><tt:Resolution xmlns:tt="$SCHEMA_NS"><tt:Width>1920</tt:Width><tt:Height>1080</tt:Height></tt:Resolution></trt:Configurations>
        <trt:Configurations token="enc-sub"><tt:Resolution xmlns:tt="$SCHEMA_NS"><tt:Width>640</tt:Width><tt:Height>360</tt:Height></tt:Resolution></trt:Configurations>
        </trt:GetVideoEncoderConfigurationsResponse>
        </s:Body></s:Envelope>
    """.trimIndent()

    fun streamUri(uri: String) = """
        <s:Envelope xmlns:s="$SOAP_ENV"><s:Body>
        <trt:GetStreamUriResponse xmlns:trt="$MEDIA_NS">
        <trt:MediaUri><tt:Uri xmlns:tt="$SCHEMA_NS">$uri</tt:Uri></tt:MediaUri>
        </trt:GetStreamUriResponse>
        </s:Body></s:Envelope>
    """.trimIndent()

    fun probeMatch(xaddrs: String) = """
        <s:Envelope xmlns:s="$SOAP_ENV" xmlns:d="http://schemas.xmlsoap.org/ws/2005/04/discovery"
                    xmlns:w="http://schemas.xmlsoap.org/ws/2004/08/addressing"><s:Body>
        <d:ProbeMatches><d:ProbeMatch>
        <d:EndpointReference><w:Address>urn:uuid:device-1</w:Address></d:EndpointReference>
        <d:Types>dn:NetworkVideoTransmitter</d:Types>
        <d:Scopes>onvif://www.onvif.org/type/NetworkVideoTransmitter onvif://www.onvif.org/name/Front</d:Scopes>
        <d:XAddrs>$xaddrs</d:XAddrs>
        <d:MetadataVersion>1</d:MetadataVersion>
        </d:ProbeMatch></d:ProbeMatches>
        </s:Body></s:Envelope>
    """.trimIndent()
}
