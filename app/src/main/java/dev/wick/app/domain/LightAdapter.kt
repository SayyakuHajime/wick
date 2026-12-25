package dev.wick.app.domain

data class LightCommand(
    val power: Boolean,
    val brightness: Int? = null,
    val kelvin: Int? = null,
    val sceneId: Int? = null,
    val rgb: Triple<Int, Int, Int>? = null,
    val speed: Int? = null,
    val whiteBlend: Int? = null,
    val rssiDbm: Int? = null,
)

data class CommandResult(
    val deviceId: String,
    val delivered: Boolean,
    val latencyMs: Long = 0L,
    val error: String? = null,
)

/**
 * Pluggable local-first protocol driver interface.
 * Implement this interface to add new ecosystems (Philips Hue, Matter, Shelly, Yeelight, ESPHome).
 */
interface LightAdapter {
    val protocol: ProtocolKind
    suspend fun discover(timeoutMs: Int = 1200): List<LightDevice>
    suspend fun sendCommand(device: LightDevice, command: LightCommand): CommandResult
    suspend fun queryState(device: LightDevice): LightCommand?
    suspend fun pulse(device: LightDevice): Boolean = false
}
