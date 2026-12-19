package dev.wick.app

import dev.wick.app.domain.RoomState
import dev.wick.app.domain.RoutineItem
import dev.wick.app.domain.ScenePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomStateTest {

    @Test
    fun applyingSceneFromOffWakesRoomAndAllDevices() {
        val off = RoomState().toggleMasterPower()
        assertFalse(off.power)
        assertEquals(0, off.onDeviceCount)

        val woken = off.applyScene(ScenePreset.COZY)
        assertTrue(woken.power)
        assertEquals(ScenePreset.COZY, woken.activeScene)
        assertEquals(ScenePreset.COZY.brightness, woken.brightness)
        assertEquals(ScenePreset.COZY.kelvin, woken.kelvin)
        assertEquals(woken.devices.size, woken.onDeviceCount)
    }

    @Test
    fun nudgingAndSettingBrightnessClampToBoundsAndClearScene() {
        val base = RoomState(power = false, brightness = 95, activeScene = ScenePreset.DAY)
        val nudged = base.nudgeBrightness(20)
        assertTrue(nudged.power)
        assertEquals(100, nudged.brightness)
        assertNull(nudged.activeScene)

        val clampedLow = nudged.setBrightness(-50)
        assertEquals(1, clampedLow.brightness)

        val clampedKelvin = clampedLow.setKelvin(9999)
        assertEquals(6500, clampedKelvin.kelvin)
        val clampedWarm = clampedKelvin.setKelvin(500)
        assertEquals(2000, clampedWarm.kelvin)
    }

    @Test
    fun togglingIndividualDevicesUpdatesAggregateRoomPower() {
        val state = RoomState()
        assertEquals(2, state.onDeviceCount)

        val oneOff = state.toggleDevice("wiz-ceiling")
        assertTrue(oneOff.power)
        assertEquals(1, oneOff.onDeviceCount)

        val allOff = oneOff.toggleDevice("bardi-bedside")
        assertFalse(allOff.power)
        assertEquals(0, allOff.onDeviceCount)

        val oneBackOn = allOff.toggleDevice("bardi-bedside")
        assertTrue(oneBackOn.power)
        assertEquals(1, oneBackOn.onDeviceCount)
    }

    @Test
    fun nextRoutinePrefersEnabledSunsetThenFirstEnabled() {
        val state = RoomState()
        assertEquals("sunset", state.nextRoutine?.id)

        val withoutSunset = state.copy(
            routines = state.routines.map { if (it.id == "sunset") it.copy(enabled = false) else it },
        )
        assertEquals("wake", withoutSunset.nextRoutine?.id)

        val allDisabled = state.copy(
            routines = listOf(
                RoutineItem(id = "a", name = "A", hour = 8, minute = 0, scene = ScenePreset.DAY, enabled = false),
            ),
        )
        assertNull(allDisabled.nextRoutine)
    }
}
