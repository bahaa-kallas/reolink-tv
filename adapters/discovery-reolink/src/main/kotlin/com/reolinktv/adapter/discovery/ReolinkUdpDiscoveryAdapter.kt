package com.reolinktv.adapter.discovery

import com.reolinktv.core.domain.model.DiscoveredCamera
import com.reolinktv.core.ports.CameraDiscoveryPort
import com.reolinktv.core.ports.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Reolink LAN broadcast discovery adapter.
 *
 * Wire protocol (owned entirely by this adapter):
 *   - send `AA AA 00 00` (big-endian 0xAAAA0000) to `<broadcast>:2000`
 *   - camera replies with a 388-byte datagram to UDP port 3000
 *
 * The core never sees byte offsets, sockets or timeouts — it only receives
 * [DiscoveredCamera] domain objects.
 */
class ReolinkUdpDiscoveryAdapter(
    private val timeout: Duration = 5.seconds,
    private val logger: Logger? = null,
) : CameraDiscoveryPort {

    override suspend fun discover(): List<DiscoveredCamera> = withContext(Dispatchers.IO) {
        val byUid = LinkedHashMap<String, DiscoveredCamera>()
        val receiver = DatagramSocket(null)
        val sender = DatagramSocket()

        try {
            receiver.reuseAddress = true
            receiver.broadcast = true
            receiver.bind(InetSocketAddress(3000))
            logger?.info(TAG, "discovery listener bound to ${receiver.localSocketAddress}")

            val ping = byteArrayOf(0xAA.toByte(), 0xAA.toByte(), 0x00, 0x00)
            val broadcasts = broadcastAddresses()
            logger?.info(TAG, "broadcast targets: $broadcasts")

            for (broadcast in broadcasts) {
                try {
                    sender.send(DatagramPacket(ping, ping.size, InetAddress.getByName(broadcast), PING_PORT))
                    logger?.debug(TAG, "sent discovery ping to $broadcast:$PING_PORT")
                } catch (e: Exception) {
                    logger?.warn(TAG, "failed to send ping to $broadcast: ${e.message}")
                }
            }

            val buffer = ByteArray(1024)
            val mark = TimeSource.Monotonic.markNow()
            while (mark.elapsedNow() < timeout) {
                val remaining = timeout - mark.elapsedNow()
                receiver.soTimeout = remaining.inWholeMilliseconds.toInt().coerceAtLeast(1)
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    receiver.receive(packet)
                    val data = packet.data.copyOfRange(packet.offset, packet.offset + packet.length)
                    val reply = NetScanParser.parse(data)
                    if (reply == null) {
                        logger?.debug(TAG, "received ${data.size} bytes from ${packet.address.hostAddress} — not a recognized reply")
                        continue
                    }
                    logger?.info(
                        TAG,
                        "reply from ${packet.address.hostAddress}:${packet.port} " +
                            "ip=${reply.ip} name=${reply.name} mac=${reply.mac} model=${reply.model} uid=${reply.uid}",
                    )
                    val discovered = NetScanParser.toDiscovered(reply)
                    if (discovered != null) {
                        byUid[discovered.id.value] = discovered
                    } else {
                        logger?.warn(TAG, "reply had no UID; ignoring (identity must be stable)")
                    }
                } catch (e: SocketTimeoutException) {
                    break
                } catch (e: Exception) {
                    logger?.warn(TAG, "error receiving reply: ${e.message}")
                }
            }
        } finally {
            runCatching { receiver.close() }
            runCatching { sender.close() }
        }

        logger?.info(TAG, "discovery complete: ${byUid.size} camera(s) found")
        byUid.values.toList()
    }

    private fun broadcastAddresses(): List<String> {
        val result = LinkedHashSet<String>()
        result.add("255.255.255.255")
        val interfaces = NetworkInterface.getNetworkInterfaces()
        for (iface in interfaces) {
            if (!iface.isUp || iface.isLoopback) continue
            for (addr in iface.interfaceAddresses) {
                val address = addr.address
                if (address !is Inet4Address) continue
                val broadcast = addr.broadcast ?: computeBroadcast(address, addr.networkPrefixLength)
                if (broadcast != null) result.add(broadcast.hostAddress)
            }
        }
        return result.toList()
    }

    private fun computeBroadcast(address: Inet4Address, prefixLength: Short): Inet4Address? {
        val prefix = prefixLength.toInt()
        if (prefix < 0 || prefix > 32) return null
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val ipLong = address.address.fold(0L) { acc, b -> (acc shl 8) or (b.toLong() and 0xFF) }
        val broadcast = ipLong or (mask.inv() and 0xFFFFFFFFL)
        val bytes = ByteArray(4)
        for (i in 0 until 4) {
            bytes[i] = ((broadcast shr (8 * (3 - i))) and 0xFF).toByte()
        }
        return InetAddress.getByAddress(bytes) as Inet4Address
    }

    private companion object {
        const val TAG = "ReolinkDiscovery"
        const val PING_PORT = 2000
    }
}
