package com.reolinktv.adapter.discovery

import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.DiscoveredCamera

/**
 * Raw, decoded fields of a Reolink LAN broadcast discovery reply.
 *
 * Field offsets are empirical (confirmed against an RLC-520A and cross-checked
 * with the reolink-cli changelog):
 *   ip    @ 108 (ASCII, null-terminated, 20 bytes)
 *   name  @ 132 (32 bytes)
 *   mac   @ 164 (32 bytes)  — "cMac[32] begins at offset 164"
 *   model @ 196 (32 bytes)  — "cMouduleType[32] begins at offset 196"
 *   uid   @ 228 (32 bytes)
 *   ping replay @ 104 (must be AA AA 00 00)
 */
data class NetScanReply(
    val ip: String?,
    val name: String?,
    val mac: String?,
    val model: String?,
    val uid: String?,
)

object NetScanParser {

    const val REPLY_LENGTH = 388

    private val PING_REPLAY = byteArrayOf(0xAA.toByte(), 0xAA.toByte(), 0x00, 0x00)

    /** Parses a raw reply, or returns null if it does not look like a Reolink reply. */
    fun parse(bytes: ByteArray): NetScanReply? {
        if (bytes.size != REPLY_LENGTH) return null
        if (!bytes.copyOfRange(104, 108).contentEquals(PING_REPLAY)) return null
        return NetScanReply(
            ip = cString(bytes, 108, 20),
            name = cString(bytes, 132, 32),
            mac = cString(bytes, 164, 32),
            model = cString(bytes, 196, 32),
            uid = cString(bytes, 228, 32),
        )
    }

    /** Converts a parsed reply to a domain object. Returns null if the UID is absent. */
    fun toDiscovered(reply: NetScanReply): DiscoveredCamera? {
        val uid = reply.uid?.takeIf { it.isNotBlank() } ?: return null
        return DiscoveredCamera(
            id = CameraId(uid),
            displayName = reply.name?.takeIf { it.isNotBlank() } ?: uid,
            model = reply.model?.takeIf { it.isNotBlank() },
            macAddress = reply.mac?.takeIf { it.isNotBlank() },
            ip = reply.ip ?: return null,
            port = DEFAULT_PORT,
        )
    }

    private const val DEFAULT_PORT = 9000

    private fun cString(bytes: ByteArray, offset: Int, maxLen: Int): String? {
        if (offset >= bytes.size) return null
        val end = minOf(bytes.size, offset + maxLen)
        var i = offset
        while (i < end && bytes[i] != 0.toByte()) i++
        if (i == offset) return null
        return String(bytes, offset, i - offset, Charsets.US_ASCII).trim()
    }
}
