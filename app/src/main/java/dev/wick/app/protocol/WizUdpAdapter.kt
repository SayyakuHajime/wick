package dev.wick.app.protocol

import dev.wick.app.domain.CommandResult
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightAdapter
import dev.wick.app.domain.LightCommand
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.ProtocolKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

    /** Zero-DNS IPv4 parser so local LAN packets never touch Bionic/netd DNS lookup. */
    private fun parseIpv4Direct(ip: String): InetAddress? {
        val parts = ip.split('.')
        if (parts.size != 4) return null
        val bytes = ByteArray(4)
        for (i in 0..3) {
            val v = parts[i].toIntOrNull() ?: return null
            if (v !in 0..255) return null
            bytes[i] = v.toByte()
        }
        return runCatching { InetAddress.getByAddress(bytes) }.getOrNull()
    }

    /** Ultra-fast fire-and-forget UDP send for continuous slider/dial scrubbing (zero socket allocation, zero wait). */
    suspend fun sendFast(device: LightDevice, command: LightCommand): Boolean = withContext(Dispatchers.IO) {
        if (!ProtocolCodec.isValidLocalLanIp(device.ipAddress)) return@withContext false
        val payload = ProtocolCodec.buildWizSetPilotJson(command).toByteArray(Charsets.UTF_8)
        val addr = parseIpv4Direct(device.ipAddress) ?: return@withContext false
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

        fun recordPacket(rx: DatagramPacket) {
            val body = String(rx.data, 0, rx.length, Charsets.UTF_8)
            val ip = rx.address.hostAddress ?: return
            if (!ProtocolCodec.isValidLocalLanIp(ip)) return
            val parsed = ProtocolCodec.parseWizPilotResponse(body) ?: return
            val mac = runCatching {
                JSONObject(body).optJSONObject("result")?.optString("mac").orEmpty()
            }.getOrDefault("")
            if (ip !in found) {
                found[ip] = LightDevice(
                    id = "wiz-${mac.ifBlank { ip }}",
                    name = if (found.isEmpty()) "Ceiling" else "WiZ Light ${found.size + 1}",
                    room = "Bedroom",
                    brand = "WiZ",
                    protocol = ProtocolKind.WIZ_UDP,
                    form = LampForm.CEILING_DOWNLIGHT,
                    ipAddress = ip,
                    macAddress = mac,
                    isOn = parsed.power,
                    brightness = parsed.brightness ?: 64,
                    kelvin = parsed.kelvin ?: 3000,
                    rgb = parsed.rgb,
                    isReachable = true,
                    rssiDbm = parsed.rssiDbm,
                )
            }
        }

        // Pass 1: Fast Wi-Fi subnet + global UDP broadcast
        runCatching {
            DatagramSocket().use { socket ->
                networkProvider.bindToWifi(socket)
                socket.broadcast = true
                socket.soTimeout = 180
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
                        recordPacket(rx)
                    } catch (_: SocketTimeoutException) {
                        // Continue until deadline
                    }
                }
            }
        }

        // Pass 2: /24 unicast subnet sweep fallback (for dorm/mesh routers that block broadcast)
        val prefix = networkProvider.localSubnetPrefix()
        if (found.isEmpty() && prefix != null) {
            runCatching {
                DatagramSocket().use { socket ->
                    networkProvider.bindToWifi(socket)
                    socket.soTimeout = 140
                    for (host in 1..254) {
                        val target = runCatching { InetAddress.getByName("$prefix.$host") }.getOrNull() ?: continue
                        runCatching {
                            socket.send(DatagramPacket(probe, probe.size, target, ProtocolCodec.WIZ_UDP_PORT))
                        }
                    }
                    val sweepDeadline = System.currentTimeMillis() + 650L
                    val buf = ByteArray(1024)
                    while (System.currentTimeMillis() < sweepDeadline) {
                        try {
                            val rx = DatagramPacket(buf, buf.size)
                            socket.receive(rx)
                            recordPacket(rx)
                        } catch (_: SocketTimeoutException) {
                            // Continue until sweepDeadline
                        }
                    }
                }
            }
        }

        // Pass 3: Enrich discovered devices with real hardware capabilities, Kelvin range, and firmware
        val baseList = found.values.toList()
        if (baseList.isEmpty()) return@withContext emptyList()
        coroutineScope {
            baseList.map { device ->
                async { enrichHardwareMetadata(device) }
            }.awaitAll()
        }
    }

    override suspend fun pulse(device: LightDevice): Boolean = withContext(Dispatchers.IO) {
        if (!ProtocolCodec.isValidLocalLanIp(device.ipAddress)) return@withContext false
        val payload = ProtocolCodec.buildWizPulseJson().toByteArray(Charsets.UTF_8)
        val primary = sendAndReceiveReply(device.ipAddress, payload, bindWifi = true).getOrDefault(false)
        if (primary) return@withContext true
        if (networkProvider.wifiNetworkHandle() != null) {
            sendAndReceiveReply(device.ipAddress, payload, bindWifi = false).getOrDefault(false)
        } else {
            false
        }
    }

    private fun enrichHardwareMetadata(device: LightDevice): LightDevice {
        val sysJson = queryRawJson(device.ipAddress, ProtocolCodec.buildWizGetSystemConfigJson(), timeoutMs = 260)
        val sys = sysJson?.let { ProtocolCodec.parseWizSystemConfig(it) }
        val modelJson = queryRawJson(device.ipAddress, ProtocolCodec.buildWizGetModelConfigJson(), timeoutMs = 260)
        val kelvinRange = modelJson?.let { ProtocolCodec.parseWizModelKelvinRange(it) }
        return device.copy(
            macAddress = device.macAddress.ifBlank { sys?.mac.orEmpty() },
            capability = sys?.capability ?: device.capability,
            form = sys?.form ?: device.form,
            firmwareVersion = sys?.firmwareVersion?.ifBlank { device.firmwareVersion } ?: device.firmwareVersion,
            minKelvin = kelvinRange?.first ?: device.minKelvin,
            maxKelvin = kelvinRange?.second ?: device.maxKelvin,
            capabilityDetected = sys?.capability != null,
            kelvinRangeDetected = kelvinRange != null,
        )
    }

    private fun queryRawJson(ip: String, json: String, timeoutMs: Int): String? =
        runCatching {
            val payload = json.toByteArray(Charsets.UTF_8)
            DatagramSocket().use { socket ->
                networkProvider.bindToWifi(socket)
                socket.soTimeout = timeoutMs
                val addr = InetAddress.getByName(ip)
                socket.send(DatagramPacket(payload, payload.size, addr, ProtocolCodec.WIZ_UDP_PORT))
                val buf = ByteArray(1536)
                val rx = DatagramPacket(buf, buf.size)
                socket.receive(rx)
                String(rx.data, 0, rx.length, Charsets.UTF_8)
            }
        }.getOrNull()

    override suspend fun sendCommand(device: LightDevice, command: LightCommand): CommandResult =
        withContext(Dispatchers.IO) {
            if (!ProtocolCodec.isValidLocalLanIp(device.ipAddress)) {
                return@withContext CommandResult(device.id, delivered = false, error = "Invalid local LAN IP")
            }
            val addr = parseIpv4Direct(device.ipAddress)
                ?: return@withContext CommandResult(device.id, delivered = false, error = "Invalid local LAN IP")
            val start = System.currentTimeMillis()
            val payload = ProtocolCodec.buildWizSetPilotJson(command).toByteArray(Charsets.UTF_8)
            // Single-socket tight retransmit burst: 0ms extra when awake (~10ms reply),
            // 100ms fast retransmit if bulb is in Wi-Fi DTIM sleep, and catches late replies to earlier packets!
            val burstWindows = listOf(
                commandTimeoutMs.coerceAtMost(100),
                commandTimeoutMs.coerceAtMost(180),
                commandTimeoutMs.coerceAtMost(320),
                (commandTimeoutMs * 6 / 5).coerceAtMost(500),
            )
            var lastRes = sendBurstAndReceiveReply(addr, payload, bindWifi = true, waitWindowsMs = burstWindows)
            if (!lastRes.getOrDefault(false) && networkProvider.wifiNetworkHandle() != null) {
                // Fallback to default route (e.g. home WireGuard/Tailscale VPN when Wi-Fi bind isn't routable)
                lastRes = sendBurstAndReceiveReply(
                    addr,
                    payload,
                    bindWifi = false,
                    waitWindowsMs = listOf(commandTimeoutMs.coerceAtMost(150), commandTimeoutMs.coerceAtMost(300)),
                )
            }
            val elapsed = System.currentTimeMillis() - start
            if (lastRes.getOrDefault(false)) {
                CommandResult(device.id, delivered = true, latencyMs = elapsed)
            } else {
                CommandResult(
                    deviceId = device.id,
                    delivered = false,
                    latencyMs = elapsed,
                    error = lastRes.exceptionOrNull()?.message ?: "No UDP reply from ${device.ipAddress}",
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

    private fun sendBurstAndReceiveReply(
        addr: InetAddress,
        payload: ByteArray,
        bindWifi: Boolean,
        waitWindowsMs: List<Int>,
    ): Result<Boolean> =
        runCatching {
            DatagramSocket().use { socket ->
                if (bindWifi) networkProvider.bindToWifi(socket)
                val tx = DatagramPacket(payload, payload.size, addr, ProtocolCodec.WIZ_UDP_PORT)
                val buf = ByteArray(512)
                val rx = DatagramPacket(buf, buf.size)
                for (windowMs in waitWindowsMs) {
                    val clampedWindow = windowMs.coerceAtLeast(25)
                    socket.send(tx)
                    val deadline = System.currentTimeMillis() + clampedWindow
                    while (true) {
                        val remaining = (deadline - System.currentTimeMillis()).toInt()
                        if (remaining <= 0) break
                        socket.soTimeout = remaining
                        try {
                            socket.receive(rx)
                        } catch (_: SocketTimeoutException) {
                            break
                        }
                        if (rx.address != addr) continue
                        val reply = String(rx.data, 0, rx.length, Charsets.UTF_8)
                        if (reply.contains("\"success\":true") || reply.contains("\"result\"")) {
                            return@runCatching true
                        }
                    }
                }
                false
            }
        }

    private fun sendAndReceiveReply(
        ip: String,
        payload: ByteArray,
        bindWifi: Boolean,
        timeoutMs: Int = commandTimeoutMs,
    ): Result<Boolean> =
        runCatching {
            val addr = parseIpv4Direct(ip) ?: InetAddress.getByName(ip)
            DatagramSocket().use { socket ->
                if (bindWifi) networkProvider.bindToWifi(socket)
                socket.soTimeout = timeoutMs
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
