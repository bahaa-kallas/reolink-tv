package com.reolinktv.adapter.discovery

import com.reolinktv.core.camera.model.CameraAuth
import com.reolinktv.core.camera.model.StreamUrl
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class NetScanParserSpec : StringSpec({

    "parses a real RLC-520A reply" {
        val bytes = replyBytes(
            ip = "192.168.1.3",
            name = "RLC-520A",
            mac = "EC:71:DB:74:A5:FD",
            model = "RLC-520A",
            uid = "9527000IBG6WZ62S",
        )

        val reply = NetScanParser.parse(bytes).shouldNotBeNull()
        reply.ip shouldBe "192.168.1.3"
        reply.name shouldBe "RLC-520A"
        reply.mac shouldBe "EC:71:DB:74:A5:FD"
        reply.model shouldBe "RLC-520A"
        reply.uid shouldBe "9527000IBG6WZ62S"

        val discovered = NetScanParser.toDiscovered(reply).shouldNotBeNull()
        discovered.id.value shouldBe "9527000IBG6WZ62S"
        discovered.ip shouldBe "192.168.1.3"
        discovered.displayName shouldBe "RLC-520A"
        discovered.macAddress shouldBe "EC:71:DB:74:A5:FD"
        discovered.auth shouldBe CameraAuth.CredentialsRequired
        discovered.streams shouldBe listOf(
            StreamUrl("Low", "rtsp://192.168.1.3:554/h264Preview_01_sub"),
            StreamUrl("High", "rtsp://192.168.1.3:554/h264Preview_01_main"),
        )
    }

    "rejects a reply of the wrong length" {
        NetScanParser.parse(ByteArray(100)).shouldBeNull()
    }

    "rejects a reply missing the ping replay" {
        NetScanParser.parse(ByteArray(NetScanParser.REPLY_LENGTH)).shouldBeNull()
    }

    "rejects a reply that has no uid" {
        val bytes = replyBytes(ip = "192.168.1.3", uid = null)

        val reply = NetScanParser.parse(bytes).shouldNotBeNull()
        NetScanParser.toDiscovered(reply).shouldBeNull()
    }
})

private fun replyBytes(
    ip: String,
    uid: String? = "9527000IBG6WZ62S",
    name: String = "",
    mac: String = "",
    model: String = "",
): ByteArray {
    val bytes = ByteArray(NetScanParser.REPLY_LENGTH)
    bytes[104] = 0xAA.toByte()
    bytes[105] = 0xAA.toByte()
    bytes[106] = 0
    bytes[107] = 0
    put(bytes, 108, ip)
    put(bytes, 132, name)
    put(bytes, 164, mac)
    put(bytes, 196, model)
    uid?.let { put(bytes, 228, it) }
    return bytes
}

private fun put(bytes: ByteArray, offset: Int, value: String) {
    val ascii = value.toByteArray(Charsets.US_ASCII)
    System.arraycopy(ascii, 0, bytes, offset, ascii.size)
}
