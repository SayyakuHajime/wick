package dev.wick.app.protocol

import dev.wick.app.domain.LightCommand
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ProtocolCodecTest {

    @Test
    fun wizGetPilotJsonMatchesProtocolSpec() {
        val json = JSONObject(ProtocolCodec.buildWizGetPilotJson())
        assertEquals("getPilot", json.getString("method"))
        assertNotNull(json.getJSONObject("params"))
    }

    @Test
    fun wizSetPilotJsonClampsBrightnessAndTemp() {
        val json = JSONObject(
            ProtocolCodec.buildWizSetPilotJson(
                LightCommand(power = true, brightness = 3, kelvin = 9000),
            ),
        )
        assertEquals("setPilot", json.getString("method"))
        val params = json.getJSONObject("params")
        assertTrue(params.getBoolean("state"))
        assertEquals(10, params.getInt("dimming"))
        assertEquals(6500, params.getInt("temp"))
        assertFalse(params.has("sceneId"))
    }

    @Test
    fun wizSetPilotSceneOmitsTemp() {
        val json = JSONObject(
            ProtocolCodec.buildWizSetPilotJson(
                LightCommand(power = true, brightness = 36, kelvin = 2400, sceneId = 6),
            ),
        )
        val params = json.getJSONObject("params")
        assertEquals(6, params.getInt("sceneId"))
        assertEquals(36, params.getInt("dimming"))
        assertFalse(params.has("temp"))
    }

    @Test
    fun wizSetPilotRgbAndDynamicSpeedEncodeCleanly() {
        val rgbJson = JSONObject(
            ProtocolCodec.buildWizSetPilotJson(
                LightCommand(power = true, brightness = 70, rgb = Triple(255, 110, 40)),
            ),
        )
        val rgbParams = rgbJson.getJSONObject("params")
        assertEquals(255, rgbParams.getInt("r"))
        assertEquals(110, rgbParams.getInt("g"))
        assertEquals(40, rgbParams.getInt("b"))
        assertFalse(rgbParams.has("temp"))

        val dynJson = JSONObject(
            ProtocolCodec.buildWizSetPilotJson(
                LightCommand(power = true, brightness = 42, sceneId = 5, speed = 150),
            ),
        )
        val dynParams = dynJson.getJSONObject("params")
        assertEquals(5, dynParams.getInt("sceneId"))
        assertEquals(150, dynParams.getInt("speed"))
        assertFalse(dynParams.has("temp"))
    }

    @Test
    fun wizSetPilotPowerOffSendsMinimalPayload() {
        val json = JSONObject(
            ProtocolCodec.buildWizSetPilotJson(
                LightCommand(power = false, brightness = 64, kelvin = 3000),
            ),
        )
        val params = json.getJSONObject("params")
        assertFalse(params.getBoolean("state"))
        assertFalse(params.has("dimming"))
        assertFalse(params.has("temp"))
    }

    @Test
    fun parseWizPilotResponseExtractsFieldsAndRejectsGarbage() {
        val raw = """{"method":"getPilot","result":{"mac":"a8bb50abcdef","state":true,"dimming":72,"temp":2900}}"""
        val parsed = ProtocolCodec.parseWizPilotResponse(raw)
        assertNotNull(parsed)
        assertTrue(parsed!!.power)
        assertEquals(72, parsed.brightness)
        assertEquals(2900, parsed.kelvin)
        assertNull(parsed.sceneId)

        assertNull(ProtocolCodec.parseWizPilotResponse("not json"))
        assertNull(ProtocolCodec.parseWizPilotResponse("""{"method":"getPilot"}"""))
    }

    @Test
    fun tuyaBrightnessAndKelvinRoundTripWithinTolerance() {
        assertEquals(10, ProtocolCodec.brightnessToTuyaDps(1))
        assertEquals(1000, ProtocolCodec.brightnessToTuyaDps(100))
        assertEquals(1, ProtocolCodec.tuyaDpsToBrightness(10))
        assertEquals(100, ProtocolCodec.tuyaDpsToBrightness(1000))

        for (pct in listOf(10, 25, 50, 64, 85, 100)) {
            val dps = ProtocolCodec.brightnessToTuyaDps(pct)
            val back = ProtocolCodec.tuyaDpsToBrightness(dps)
            assertTrue("Expected $back close to $pct", kotlin.math.abs(back - pct) <= 1)
        }

        assertEquals(0, ProtocolCodec.kelvinToTuyaDps(2000))
        assertEquals(1000, ProtocolCodec.kelvinToTuyaDps(6500))
        assertEquals(2000, ProtocolCodec.tuyaDpsToKelvin(0))
        assertEquals(6500, ProtocolCodec.tuyaDpsToKelvin(1000))
    }

    @Test
    fun tuyaDpsJsonBuildsWhiteModeAndPowerOffCleanly() {
        val onJson = JSONObject(
            ProtocolCodec.buildTuyaDpsJson(
                deviceId = "bf1234567890",
                command = LightCommand(power = true, brightness = 100, kelvin = 2000),
                epochSeconds = 1700000000L,
            ),
        )
        assertEquals("bf1234567890", onJson.getString("devId"))
        assertEquals("1700000000", onJson.getString("t"))
        val dps = onJson.getJSONObject("dps")
        assertTrue(dps.getBoolean("20"))
        assertEquals("white", dps.getString("21"))
        assertEquals(1000, dps.getInt("22"))
        assertEquals(0, dps.getInt("23"))

        val offJson = JSONObject(
            ProtocolCodec.buildTuyaDpsJson(
                deviceId = "bf1234567890",
                command = LightCommand(power = false),
                epochSeconds = 1700000001L,
            ),
        )
        assertFalse(offJson.getJSONObject("dps").getBoolean("20"))
        assertFalse(offJson.getJSONObject("dps").has("22"))

        val rgbJson = JSONObject(
            ProtocolCodec.buildTuyaDpsJson(
                deviceId = "bf1234567890",
                command = LightCommand(power = true, brightness = 80, rgb = Triple(255, 0, 0)),
                epochSeconds = 1700000002L,
            ),
        )
        val rgbDps = rgbJson.getJSONObject("dps")
        assertEquals("colour", rgbDps.getString("21"))
        assertEquals(12, rgbDps.getString("24").length)

        val plugJson = JSONObject(
            ProtocolCodec.buildTuyaDpsJson(
                deviceId = "plug123",
                command = LightCommand(power = true),
                epochSeconds = 1700000003L,
                isPlug = true,
            ),
        )
        assertTrue(plugJson.getJSONObject("dps").getBoolean("1"))
        assertFalse(plugJson.getJSONObject("dps").has("20"))
    }

    @Test
    fun localLanIpValidationAcceptsPrivateAndRejectsPublicOrInvalidHosts() {
        assertTrue(ProtocolCodec.isValidLocalLanIp("192.168.110.86"))
        assertTrue(ProtocolCodec.isValidLocalLanIp("10.0.0.12"))
        assertTrue(ProtocolCodec.isValidLocalLanIp("172.16.4.9"))
        assertTrue(ProtocolCodec.isValidLocalLanIp("169.254.1.5"))

        assertFalse(ProtocolCodec.isValidLocalLanIp("8.8.8.8"))
        assertFalse(ProtocolCodec.isValidLocalLanIp("172.32.0.1"))
        assertFalse(ProtocolCodec.isValidLocalLanIp("example.com"))
        assertFalse(ProtocolCodec.isValidLocalLanIp("999.168.1.1"))
        assertFalse(ProtocolCodec.isValidLocalLanIp(""))
    }

    @Test
    fun encodeTuyaFrameV33AndV34HaveValidPrefixCmdLengthAndSuffix() {
        val payload = ProtocolCodec.buildTuyaDpsJson(
            deviceId = "dev123",
            command = LightCommand(power = true, brightness = 64, kelvin = 3000),
            epochSeconds = 1700000000L,
        )
        val key = "0123456789abcdef".toByteArray(Charsets.US_ASCII)

        val frame33 = ProtocolCodec.encodeTuyaFrame(payload, key, sequence = 7, version = "3.3")
        val buf33 = ByteBuffer.wrap(frame33).order(ByteOrder.BIG_ENDIAN)
        assertEquals(0x000055AA, buf33.int)
        assertEquals(7, buf33.int)
        assertEquals(7, buf33.int) // CONTROL
        val len33 = buf33.int
        assertEquals(frame33.size - 16, len33)
        assertEquals(0x0000AA55, ByteBuffer.wrap(frame33, frame33.size - 4, 4).order(ByteOrder.BIG_ENDIAN).int)
        assertEquals("3.3", String(frame33, 16, 3, Charsets.US_ASCII))

        val frame34 = ProtocolCodec.encodeTuyaFrame(payload, key, sequence = 9, version = "3.4")
        val buf34 = ByteBuffer.wrap(frame34).order(ByteOrder.BIG_ENDIAN)
        assertEquals(0x000055AA, buf34.int)
        assertEquals(9, buf34.int)
        assertEquals(13, buf34.int) // CONTROL_NEW
        val len34 = buf34.int
        assertEquals(frame34.size - 16, len34)
        assertEquals(0x0000AA55, ByteBuffer.wrap(frame34, frame34.size - 4, 4).order(ByteOrder.BIG_ENDIAN).int)
    }
}
