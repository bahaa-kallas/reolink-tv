package com.reolinktv.adapter.onvif

import java.util.UUID

/**
 * Builds WS-Discovery Probe messages and parses ProbeMatch replies.
 *
 * Wire concerns (the SOAP-over-UDP envelope) stay here; the adapter only sees
 * [DeviceEndpoint] objects.
 */
object OnvifProbeParser {

    const val PROBE_ADDRESS = "239.255.255.250"
    const val PROBE_PORT = 3702

    private const val SOAP_ENV_NS = "http://www.w3.org/2003/05/soap-envelope"
    private const val ADDRESSING_NS = "http://schemas.xmlsoap.org/ws/2004/08/addressing"
    private const val DISCOVERY_NS = "http://schemas.xmlsoap.org/ws/2005/04/discovery"
    private const val ONVIF_NETWORK_NS = "http://www.onvif.org/ver10/network/wsdl"

    /** Builds a WS-Discovery Probe datagram targeting ONVIF network video transmitters. */
    fun buildProbe(): ByteArray =
        """<?xml version="1.0" encoding="UTF-8"?>
           |<e:Envelope xmlns:e="$SOAP_ENV_NS" xmlns:w="$ADDRESSING_NS"
           |            xmlns:d="$DISCOVERY_NS" xmlns:dn="$ONVIF_NETWORK_NS">
           |  <e:Header>
           |    <w:MessageID>uuid:${UUID.randomUUID()}</w:MessageID>
           |    <w:To e:mustUnderstand="true">urn:schemas-xmlsoap-org:ws:2005:04:discovery</w:To>
           |    <w:Action e:mustUnderstand="true">$DISCOVERY_NS/Probe</w:Action>
           |  </e:Header>
           |  <e:Body>
           |    <d:Probe>
           |      <d:Types>dn:NetworkVideoTransmitter</d:Types>
           |    </d:Probe>
           |  </e:Body>
           |</e:Envelope>""".trimMargin().toByteArray(Charsets.UTF_8)

    /** Parses a ProbeMatches reply into the devices it advertises. */
    fun parseProbeMatches(xml: String): List<DeviceEndpoint> =
        OnvifXml.blocks(xml, "ProbeMatch").mapNotNull { match ->
            val xaddrs = match.text("XAddrs")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            DeviceEndpoint(
                deviceId = match.text("Address")?.takeIf { it.isNotBlank() },
                xaddrs = xaddrs,
            )
        }
}
