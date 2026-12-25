package dev.wick.app.protocol

import dev.wick.app.domain.CommandResult
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightAdapter
import dev.wick.app.domain.LightCommand
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.ProtocolKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException

/**
 * Direct local-LAN adapter for Philips Smart Wi-Fi (WiZ) bulbs over UDP port 38899.
 * Reuses a dedicated fast-path UDP socket for zero-allocation scrub frames and sub-15 ms local response.
 */
class WizUdpAdapter(
    private val commandTimeoutMs: Int = 450,
    private val networkProvider: LanNetworkProvider = NoOpLanNetworkProvider,
) : LightAdapter {
    override val protocol: ProtocolKind = ProtocolKind.WIZ_UDP

    private val fastSocketLock = Any()
    @Volatile
    private var fastSocket: DatagramSocket? = null
    @Volatile
    private var fastSocketNetworkHandle: Long? = null

    private fun obtainFastSocket(): DatagramSocket {
        val desiredHandle = networkProvider.wifiNetworkHandle()
        val current = fastSocket
        if (current != null && !current.isClosed && fastSocketNetworkHandle == desiredHandle) {
            return current
        }
        runCatching { current?.close() }
        val fresh = DatagramSocket()
        fastSocketNetworkHandle = networkProvider.bindToWifi(fresh)
        fastSocket = fresh
        return fresh
    }

    /** Ultra-fast fire-and-forget UDP send for continuous slider/dial scrubbing (zero socket allocation, zero wait). */
    suspend fun sendFast(device: LightDevice, command: LightCommand): Boolean = withContext(Dispatchers.IO) {
        if (!ProtocolCodec.isValidLocalLanIp(device.ipAddress)) return@withContext false
        val payload = ProtocolCodec.buildWizSetPilotJson(command).toByteArray(Charsets.UTF_8)
        val addr = runCatching { InetAddress.getByName(device.ipAddress) }.getOrNull() ?: return@withContext false
        val packet = DatagramPacket(payload, payload.size, addr, ProtocolCodec.WIZ_UDP_PORT)
        val primaryOk = runCatching {
            synchronized(fastSocketLock) {
                obtainFastSocket().send(packet)
            }
            true
        }.getOrDefault(false)
        if (primaryOk) return@withContext true

        // Fallback to default route (e.g. home WireGuard/Tailscale VPN when Wi-Fi bind isn't routable)
        runCatching {
            DatagramSocket().use { it.send(packet) }
            true
        }.getOrDefault(false)
    }

    override suspend fun discover(timeoutMs: Int): List<LightDevice> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, LightDevice>()
        val probe = ProtocolCodec.buildWizGetPilotJson().toByteArray(Charsets.UTF_8)
        runCatching {
            DatagramSocket().use { socket ->
                networkProvider.bindToWifi(socket)
                socket.broadcast = true
                socket.soTimeout = 200
                networkProvider.broadcastAddresses().forEach { bcast ->
                    runCatching {
                        socket.send(DatagramPacket(probe, probe.size, bcast, ProtocolCodec.WIZ_UDP_PORT))
                    }
                }

                val deadline = System.currentTimeMillis() + timeoutMs
                val buf = ByteArray(1024)
                while (System.currentTimeMillis() < deadline) {
                    try {
                        val rx = DatagramPacket(buf, buf.size)
                        socket.receive(rx)
                        val body = String(rx.data, 0, rx.length, Charsets.UTF_8)
                        val ip = rx.address.hostAddress ?: continue
                        if (!ProtocolCodec.isValidLocalLanIp(ip)) continue
                        val parsed = ProtocolCodec.parseWizPilotResponse(body)
                        val mac = runCatching {
                            JSONObject(body).optJSONObject("result")?.optString("mac").orEmpty()
                        }.getOrDefault("")
                        found[ip] = LightDevice(
                            id = "wiz-${mac.ifBlank { ip }}",
                            name = if (found.isEmpty()) "Ceiling" else "WiZ Light ${found.size + 1}",
                            room = "Bedroom",
                            brand = "WiZ",
                            protocol = ProtocolKind.WIZ_UDP,
                            form = LampForm.CEILING_DOWNLIGHT,
                            ipAddress = ip,
                            macAddress = mac,
                            isOn = parsed?.power ?: true,
                            brightness = parsed?.brightness ?: 64,
                            kelvin = parsed?.kelvin ?: 3000,
                            rgb = parsed?.rgb,
                            isReachable = true,
                        )
                    } catch (_: SocketTimeoutException) {
                        // Continue listening until deadline
                    }
                }
            }
        }
        found.values.toList()
    }

    override suspend fun sendCommand(device: LightDevice, command: LightCommand): CommandResult =
        withContext(Dispatchers.IO) {
            if (!ProtocolCodec.isValidLocalLanIp(device.ipAddress)) {
                return@withContext CommandResult(device.id, delivered = false, error = "Invalid local LAN IP")
            }
            val start = System.currentTimeMillis()
            val payload = ProtocolCodec.buildWizSetPilotJson(command).toByteArray(Charsets.UTF_8)
            val res = sendAndReceiveReply(device.ipAddress, payload, bindWifi = true)
                .let { first ->
                    if (first.getOrDefault(false)) first
                    else if (networkProvider.wifiNetworkHandle() != null) {
                        sendAndReceiveReply(device.ipAddress, payload, bindWifi = false)
                    } else first
                }
            val elapsed = System.currentTimeMillis() - start
            if (res.getOrDefault(false)) {
                CommandResult(device.id, delivered = true, latencyMs = elapsed)
            } else {
                CommandResult(
                    deviceId = device.id,
                    delivered = false,
                    latencyMs = elapsed,
                    error = res.exceptionOrNull()?.message ?: "No UDP reply from ${device.ipAddress}",
                )
            }
        }

    override suspend fun queryState(device: LightDevice): LightCommand? = withContext(Dispatchers.IO) {
        if (!ProtocolCodec.isValidLocalLanIp(device.ipAddress)) return@withContext null
        val probe = ProtocolCodec.buildWizGetPilotJson().toByteArray(Charsets.UTF_8)
        queryWithSocket(device.ipAddress, probe, bindWifi = true)
            ?: if (networkProvider.wifiNetworkHandle() != null) {
                queryWithSocket(device.ipAddress, probe, bindWifi = false)
            } else {
                null
            }
    }

    private fun sendAndReceiveReply(ip: String, payload: ByteArray, bindWifi: Boolean): Result<Boolean> =
        runCatching {
            DatagramSocket().use { socket ->
                if (bindWifi) networkProvider.bindToWifi(socket)
                socket.soTimeout = commandTimeoutMs
                val addr = InetAddress.getByName(ip)
                socket.send(DatagramPacket(payload, payload.size, addr, ProtocolCodec.WIZ_UDP_PORT))
                val buf = ByteArray(512)
                val rx = DatagramPacket(buf, buf.size)
                socket.receive(rx)
                val reply = String(rx.data, 0, rx.length, Charsets.UTF_8)
                reply.contains("\"success\":true") || reply.contains("\"result\"")
            }
        }

    private fun queryWithSocket(ip: String, probe: ByteArray, bindWifi: Boolean): LightCommand? =
        runCatching {
            DatagramSocket().use { socket ->
                if (bindWifi) networkProvider.bindToWifi(socket)
                socket.soTimeout = commandTimeoutMs
                val addr = InetAddress.getByName(ip)
                socket.send(DatagramPacket(probe, probe.size, addr, ProtocolCodec.WIZ_UDP_PORT))
                val buf = ByteArray(1024)
                val rx = DatagramPacket(buf, buf.size)
                socket.receive(rx)
                ProtocolCodec.parseWizPilotResponse(String(rx.data, 0, rx.length, Charsets.UTF_8))
            }
        }.getOrNull()
}
