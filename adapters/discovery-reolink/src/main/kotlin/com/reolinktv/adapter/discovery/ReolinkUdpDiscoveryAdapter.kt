package com.reolinktv.adapter.discovery

import com.reolinktv.core.camera.CameraDiscoveryPort
import com.reolinktv.core.camera.model.DiscoveredCamera
import com.reolinktv.core.logging.Logger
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
    private val logger: Logger
) : CameraDiscoveryPort {

    override suspend fun discover(): List<DiscoveredCamera> = withContext(Dispatchers.IO) {
        val byUid = LinkedHashMap<String, DiscoveredCamera>()

        val receiver = DatagramSocket(null)
        val sender = DatagramSocket()

        try {
            receiver.bind(InetSocketAddress(REPLY_PORT))
            sender.broadcast = true

            logger.info(TAG, "discovery listener bound to ${receiver.localSocketAddress}")

            val ping = byteArrayOf(0xAA.toByte(), 0xAA.toByte(), 0x00, 0x00)
            broadcastAddresses().forEach { address ->
                try {
                    sender.send(DatagramPacket(ping, ping.size, address, PING_PORT))
                    logger.debug(TAG, "sent discovery ping to $address:$PING_PORT")
                } catch (e: Exception) {
                    logger.warn(TAG, "failed to send ping to $address: ${e.message}")
                }
            }

            val buffer = ByteArray(1024)
            val mark = TimeSource.Monotonic.markNow()
            while (mark.elapsedNow() < timeout) {
                val remaining = timeout - mark.elapsedNow()
                receiver.soTimeout = remaining.inWholeMilliseconds.toInt().coerceAtLeast(1)
                try {
                    val receivedPacket = DatagramPacket(buffer, buffer.size)
                    receiver.receive(receivedPacket)
                    with(receivedPacket){
                        val data = data.copyOfRange(offset, offset + length)
                        val reply = NetScanParser.parse(data)
                        if (reply == null) {
                            logger.debug(TAG, "received ${data.size} bytes from ${address.hostAddress} — not a recognized reply")
                            continue
                        }
                        logger.info(TAG, "reply from ${address.hostAddress}:${port} ip=${reply.ip} name=${reply.name} mac=${reply.mac} model=${reply.model} uid=${reply.uid}",)
                        val discovered = NetScanParser.toDiscovered(reply)
                        if (discovered != null) {
                            byUid[discovered.id.value] = discovered
                        } else {
                            logger.warn(TAG, "reply had no UID; ignoring (identity must be stable)")
                        }
                    }
                } catch (e: SocketTimeoutException) {
                    break
                } catch (e: Exception) {
                    logger.warn(TAG, "error receiving reply: ${e.message}")
                }
            }
        } finally {
            runCatching { receiver.close() }
            runCatching { sender.close() }
        }

        logger.info(TAG, "discovery complete: ${byUid.size} camera(s) found")
        byUid.values.toList()
    }

    private fun broadcastAddresses(): Set<InetAddress> = buildSet {
        add(Inet4Address.getByName("255.255.255.255"))
        NetworkInterface.getNetworkInterfaces().asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.interfaceAddresses }
            .filter { it.address is Inet4Address }
            // Skipping VPN and Cellular interfaces as they don't have a broadcast address.
            .mapNotNull { it.broadcast }
            .also { addAll(it) }
    }

    private companion object {
        const val TAG = "ReolinkDiscovery"

        /**
         * Port number which Reolink protocol is designed to listen for incoming discovery packets.
         */
        const val PING_PORT = 2000

        /**
         * The port number which reolink protocol is designed to reply to after it receives a ping.
         */
        const val REPLY_PORT = 3000
    }
}
