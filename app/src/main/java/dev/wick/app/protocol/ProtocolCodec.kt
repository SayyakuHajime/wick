package dev.wick.app.protocol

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

    // ==================== PHILIPS WIZ (UDP 38899) ====================

    fun buildWizGetPilotJson(): String =
        JSONObject().put("method", "getPilot").put("params", JSONObject()).toString()

    fun buildWizSetPilotJson(command: LightCommand): String {
        val params = JSONObject().put("state", command.power)
        if (command.power) {
            command.brightness?.let { params.put("dimming", it.coerceIn(10, 100)) }
            if (command.sceneId != null) {
                params.put("sceneId", command.sceneId)
            } else {
                command.kelvin?.let { params.put("temp", it.coerceIn(2200, 6500)) }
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
            LightCommand(power = state, brightness = dimming, kelvin = temp, sceneId = sceneId)
        }.getOrNull()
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

    fun buildTuyaDpsJson(deviceId: String, command: LightCommand, epochSeconds: Long): String {
        val dps = JSONObject().put("20", command.power)
        if (command.power) {
            dps.put("21", "white")
            command.brightness?.let { dps.put("22", brightnessToTuyaDps(it)) }
            command.kelvin?.let { dps.put("23", kelvinToTuyaDps(it)) }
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
