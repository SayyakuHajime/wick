package dev.wick.app.protocol

import dev.wick.app.domain.DeviceCapability
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightCommand
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Pure, deterministic protocol codecs for Philips WiZ (UDP 38899 JSON)
 * and Bardi / Tuya Local LAN (TCP 6668, v3.3 / v3.4 packet framing + DPS mapping).
 */
object ProtocolCodec {
    const val WIZ_UDP_PORT = 38899
    const val TUYA_TCP_PORT = 6668
    private const val TUYA_PREFIX = 0x000055AA
    private const val TUYA_SUFFIX = 0x0000AA55

    /** Validates strict RFC1918 private IPv4 ranges (excludes APIPA 169.254.0.0/16). */
    fun isPrivateRfc1918Ip(ip: String): Boolean {
        val parts = ip.trim().split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        val (a, b, _, _) = octets
        return a == 10 ||
            (a == 192 && b == 168) ||
            (a == 172 && b in 16..31)
    }

    /** Validates that a target host is a local RFC1918 / link-local IPv4 address (no DNS or public internet egress). */
    fun isValidLocalLanIp(ip: String): Boolean {
        if (isPrivateRfc1918Ip(ip)) return true
        val parts = ip.trim().split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        return octets[0] == 169 && octets[1] == 254
    }

    // ==================== PHILIPS WIZ (UDP 38899) ====================

    data class WizSystemConfig(
        val moduleName: String = "",
        val firmwareVersion: String = "",
        val mac: String = "",
        val capability: DeviceCapability? = null,
        val form: LampForm? = null,
    )

    fun buildWizGetPilotJson(): String =
        JSONObject().put("method", "getPilot").put("params", JSONObject()).toString()

    fun buildWizGetSystemConfigJson(): String =
        JSONObject().put("method", "getSystemConfig").put("params", JSONObject()).toString()

    fun buildWizGetModelConfigJson(): String =
        JSONObject().put("method", "getModelConfig").put("params", JSONObject()).toString()

    fun buildWizPulseJson(delta: Int = -60, durationMs: Int = 350): String =
        JSONObject()
            .put("id", 1)
            .put("method", "pulse")
            .put(
                "params",
                JSONObject()
                    .put("delta", delta.coerceIn(-100, 100))
                    .put("duration", durationMs.coerceIn(100, 2000)),
            )
            .toString()

    fun buildWizSetPilotJson(command: LightCommand): String {
        val params = JSONObject().put("state", command.power)
        if (command.power) {
            command.brightness?.let { params.put("dimming", it.coerceIn(10, 100)) }
            when {
                command.sceneId != null -> {
                    params.put("sceneId", command.sceneId)
                    command.speed?.let { params.put("speed", it.coerceIn(10, 200)) }
                }
                command.rgb != null -> {
                    val (r, g, b) = command.rgb
                    params.put("r", r.coerceIn(0, 255))
                    params.put("g", g.coerceIn(0, 255))
                    params.put("b", b.coerceIn(0, 255))
                    command.whiteBlend?.takeIf { it > 0 }?.let { params.put("w", it.coerceIn(1, 255)) }
                }
                else -> {
                    command.kelvin?.let { params.put("temp", it.coerceIn(2200, 6500)) }
                }
            }
        }
        return JSONObject()
            .put("id", 1)
            .put("method", "setPilot")
            .put("params", params)
            .toString()
    }

    fun parseWizPilotResponse(jsonStr: String): LightCommand? {
        return runCatching {
            val root = JSONObject(jsonStr)
            val result = root.optJSONObject("result") ?: return null
            val state = result.optBoolean("state", false)
            val dimming = if (result.has("dimming")) result.optInt("dimming").coerceIn(1, 100) else null
            val temp = if (result.has("temp")) result.optInt("temp").coerceIn(2000, 6500) else null
            val sceneId = if (result.has("sceneId")) result.optInt("sceneId") else null
            val speed = if (result.has("speed")) result.optInt("speed").coerceIn(10, 200) else null
            val rssi = if (result.has("rssi")) result.optInt("rssi") else null
            val whiteBlend = if (result.has("w")) result.optInt("w").coerceIn(0, 255) else null
            val rgb = if (result.has("r") && result.has("g") && result.has("b")) {
                Triple(
                    result.optInt("r").coerceIn(0, 255),
                    result.optInt("g").coerceIn(0, 255),
                    result.optInt("b").coerceIn(0, 255),
                )
            } else {
                null
            }
            LightCommand(
                power = state,
                brightness = dimming,
                kelvin = temp,
                sceneId = sceneId,
                rgb = rgb,
                speed = speed,
                whiteBlend = whiteBlend,
                rssiDbm = rssi,
            )
        }.getOrNull()
    }

    fun parseWizSystemConfig(jsonStr: String): WizSystemConfig? {
        return runCatching {
            val result = JSONObject(jsonStr).optJSONObject("result") ?: return null
            val module = result.optString("moduleName", "").trim()
            val fw = result.optString("fwVersion", "").trim()
            val mac = result.optString("mac", "").trim()
            val upper = module.uppercase()
            val (cap, form) = when {
                upper.isBlank() -> null to null
                "SOCKET" in upper || "PLUG" in upper -> DeviceCapability.SMART_PLUG to LampForm.SMART_PLUG
                "RGB" in upper -> {
                    val f = if ("STRIP" in upper || "MHO" in upper) LampForm.LIGHT_STRIP else LampForm.CEILING_DOWNLIGHT
                    DeviceCapability.LIGHT_RGBTW to f
                }
                "TW" in upper -> DeviceCapability.LIGHT_WHITE to LampForm.CEILING_DOWNLIGHT
                "DW" in upper -> DeviceCapability.LIGHT_DIMMABLE to LampForm.CEILING_DOWNLIGHT
                else -> null to null
            }
            WizSystemConfig(
                moduleName = module,
                firmwareVersion = fw,
                mac = mac,
                capability = cap,
                form = form,
            )
        }.getOrNull()
    }

    fun parseWizModelKelvinRange(jsonStr: String): Pair<Int, Int>? {
        return runCatching {
            val result = JSONObject(jsonStr).optJSONObject("result") ?: return null
            val arr = result.optJSONArray("cctRange") ?: result.optJSONArray("kelvinRange") ?: return null
            if (arr.length() < 2) return null
            val lo = arr.optInt(0, 2200).coerceIn(2000, 6000)
            val hi = arr.optInt(arr.length() - 1, 6500).coerceIn(lo + 200, 6500)
            lo to hi
        }.getOrNull()
    }

    /** Parses `#RRGGBB` or `RRGGBB` into an RGB triple, returning null on invalid input. */
    fun parseHexRgb(raw: String): Triple<Int, Int, Int>? {
        val clean = raw.trim().removePrefix("#")
        if (clean.length != 6) return null
        val r = clean.substring(0, 2).toIntOrNull(16) ?: return null
        val g = clean.substring(2, 4).toIntOrNull(16) ?: return null
        val b = clean.substring(4, 6).toIntOrNull(16) ?: return null
        return Triple(r, g, b)
    }

    // ==================== BARDI / TUYA LOCAL LAN (TCP 6668) ====================

    /** Maps 1..100% UI brightness into Tuya v2 bulb DPS 22 range (10..1000). */
    fun brightnessToTuyaDps(percent: Int): Int {
        val clamped = percent.coerceIn(1, 100)
        return (10 + ((clamped - 1) * 990) / 99).coerceIn(10, 1000)
    }

    fun tuyaDpsToBrightness(dpsValue: Int): Int {
        val clamped = dpsValue.coerceIn(10, 1000)
        return (1 + ((clamped - 10) * 99) / 990).coerceIn(1, 100)
    }

    /** Maps 2000..6500K UI Kelvin into Tuya v2 bulb DPS 23 range (0..1000). */
    fun kelvinToTuyaDps(kelvin: Int): Int {
        val clamped = kelvin.coerceIn(2000, 6500)
        return (((clamped - 2000) * 1000) / 4500).coerceIn(0, 1000)
    }

    fun tuyaDpsToKelvin(dpsValue: Int): Int {
        val clamped = dpsValue.coerceIn(0, 1000)
        return (2000 + (clamped * 4500) / 1000).coerceIn(2000, 6500)
    }

    /** Encodes RGB (0..255) + brightness (1..100%) into Tuya v2 DPS 24 12-char HSV hex (HHHHSSSSVVVV). */
    fun rgbToTuyaHsvHex(r: Int, g: Int, b: Int, brightnessPercent: Int = 100): String {
        val rf = r.coerceIn(0, 255) / 255f
        val gf = g.coerceIn(0, 255) / 255f
        val bf = b.coerceIn(0, 255) / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val delta = max - min
        val hue = when {
            delta == 0f -> 0f
            max == rf -> 60f * (((gf - bf) / delta) % 6f)
            max == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val sat = if (max == 0f) 0f else delta / max
        val hInt = hue.toInt().coerceIn(0, 360)
        val sInt = (sat * 1000f).toInt().coerceIn(0, 1000)
        val vInt = (brightnessPercent.coerceIn(1, 100) * 10).coerceIn(10, 1000)
        return "%04x%04x%04x".format(hInt, sInt, vInt)
    }

    fun buildTuyaDpsJson(
        deviceId: String,
        command: LightCommand,
        epochSeconds: Long,
        isPlug: Boolean = false,
    ): String {
        val dps = if (isPlug) {
            JSONObject().put("1", command.power)
        } else {
            JSONObject().put("20", command.power).apply {
                if (command.power) {
                    if (command.rgb != null) {
                        val (r, g, b) = command.rgb
                        put("21", "colour")
                        put("24", rgbToTuyaHsvHex(r, g, b, command.brightness ?: 100))
                    } else {
                        put("21", "white")
                        command.brightness?.let { put("22", brightnessToTuyaDps(it)) }
                        command.kelvin?.let { put("23", kelvinToTuyaDps(it)) }
                    }
                }
            }
        }
        return JSONObject()
            .put("devId", deviceId)
            .put("uid", deviceId)
            .put("t", epochSeconds.toString())
            .put("dps", dps)
            .toString()
    }

    /**
     * Encrypts and frames a Tuya local LAN v3.3 CONTROL (cmd=7) or v3.4 CONTROL_NEW (cmd=13) packet.
     */
    fun encodeTuyaFrame(
        payloadJson: String,
        localKey: ByteArray,
        sequence: Int,
        version: String = "3.3",
    ): ByteArray {
        val keyBytes = normalizeKey16(localKey)
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"))

        return if (version == "3.4") {
            val header34 = ByteArray(15)
            "3.4".toByteArray(Charsets.US_ASCII).copyInto(header34, 0)
            val plain = header34 + payloadJson.toByteArray(Charsets.UTF_8)
            val encrypted = cipher.doFinal(plain)
            val cmd = 13 // CONTROL_NEW
            val lengthField = encrypted.size + 32 + 4 // payload + HMAC-SHA256 + suffix
            val head = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN)
                .putInt(TUYA_PREFIX)
                .putInt(sequence)
                .putInt(cmd)
                .putInt(lengthField)
                .array()
            val mac = hmacSha256(keyBytes, head + encrypted)
            val tail = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(TUYA_SUFFIX).array()
            head + encrypted + mac + tail
        } else {
            val encrypted = cipher.doFinal(payloadJson.toByteArray(Charsets.UTF_8))
            val header33 = ByteArray(15)
            "3.3".toByteArray(Charsets.US_ASCII).copyInto(header33, 0)
            val body = header33 + encrypted
            val cmd = 7 // CONTROL
            val lengthField = body.size + 8 // CRC32 + suffix
            val head = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN)
                .putInt(TUYA_PREFIX)
                .putInt(sequence)
                .putInt(cmd)
                .putInt(lengthField)
                .array()
            val crc = CRC32().apply { update(head); update(body) }.value.toInt()
            val tail = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN)
                .putInt(crc)
                .putInt(TUYA_SUFFIX)
                .array()
            head + body + tail
        }
    }

    private fun normalizeKey16(raw: ByteArray): ByteArray {
        val out = ByteArray(16)
        raw.copyInto(out, 0, 0, minOf(raw.size, 16))
        return out
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }
}
