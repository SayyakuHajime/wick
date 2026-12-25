package dev.wick.app.protocol

import dev.wick.app.domain.CommandResult
import dev.wick.app.domain.LightAdapter
import dev.wick.app.domain.LightCommand
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.ProtocolKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

/**
 * Direct local-LAN adapter for Bardi / Tuya Wi-Fi lights over TCP port 6668 (v3.3 / v3.4).
 * Uses the device's one-time imported localKey for encrypted LAN control without cloud round-trips.
 */
class TuyaLanAdapter(
    private val connectTimeoutMs: Int = 1100,
    private val networkProvider: LanNetworkProvider = NoOpLanNetworkProvider,
) : LightAdapter {
    override val protocol: ProtocolKind = ProtocolKind.BARDI_TUYA_TCP
    private val sequence = AtomicInteger(1)

    override suspend fun discover(timeoutMs: Int): List<LightDevice> = emptyList()

    override suspend fun sendCommand(device: LightDevice, command: LightCommand): CommandResult =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            if (!ProtocolCodec.isValidLocalLanIp(device.ipAddress)) {
                return@withContext CommandResult(
                    deviceId = device.id,
                    delivered = false,
                    latencyMs = 0L,
                    error = "Invalid local LAN IP (${device.ipAddress})",
                )
            }
            if (device.tuyaLocalKey.isBlank() || device.tuyaDeviceId.isBlank()) {
                return@withContext CommandResult(
                    deviceId = device.id,
                    delivered = false,
                    latencyMs = 0L,
                    error = "Add Tuya localKey and deviceId in Devices -> Local keys & IP",
                )
            }
            val payloadJson = ProtocolCodec.buildTuyaDpsJson(
                deviceId = device.tuyaDeviceId,
                command = command,
                epochSeconds = System.currentTimeMillis() / 1000L,
                isPlug = !device.isLight,
            )
            val frame = ProtocolCodec.encodeTuyaFrame(
                payloadJson = payloadJson,
                localKey = device.tuyaLocalKey.toByteArray(Charsets.UTF_8),
                sequence = sequence.getAndIncrement(),
                version = device.tuyaVersion,
            )
            val attempt = sendTcpFrame(device.ipAddress, frame, bindWifi = true).let { first ->
                if (first.getOrDefault(false)) first
                else if (networkProvider.wifiNetworkHandle() != null) {
                    sendTcpFrame(device.ipAddress, frame, bindWifi = false)
                } else first
            }
            val elapsed = System.currentTimeMillis() - start
            if (attempt.getOrDefault(false)) {
                CommandResult(device.id, delivered = true, latencyMs = elapsed)
            } else {
                CommandResult(
                    deviceId = device.id,
                    delivered = false,
                    latencyMs = elapsed,
                    error = attempt.exceptionOrNull()?.message ?: "TCP 6668 unreachable (${device.ipAddress})",
                )
            }
        }

    override suspend fun queryState(device: LightDevice): LightCommand? = null

    private fun sendTcpFrame(ip: String, frame: ByteArray, bindWifi: Boolean): Result<Boolean> =
        runCatching {
            Socket().use { socket ->
                if (bindWifi) networkProvider.bindToWifi(socket)
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(ip, ProtocolCodec.TUYA_TCP_PORT), connectTimeoutMs)
                socket.soTimeout = connectTimeoutMs
                socket.getOutputStream().apply {
                    write(frame)
                    flush()
                }
                val rx = ByteArray(256)
                val read = socket.getInputStream().read(rx)
                read >= 16
            }
        }
}
