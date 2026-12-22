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
        val off = RoomState(devices = RoomState.defaultDevices()).toggleMasterPower()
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
        val state = RoomState(devices = RoomState.defaultDevices())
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
    fun nextRoutineSelectsChronologicallyUpcomingAndWraps() {
        val state = RoomState()
        // At 12:00 -> Sunset (17:45) is next
        assertEquals("sunset", state.nextRoutineAt(12 * 60)?.id)
        // At 20:58 -> Bedtime/Night (22:30) is next
        assertEquals("night", state.nextRoutineAt(20 * 60 + 58)?.id)
        // At 23:15 -> wraps to Wake up (06:30)
        assertEquals("wake", state.nextRoutineAt(23 * 60 + 15)?.id)

        val allDisabled = state.copy(
            routines = listOf(
                RoutineItem(id = "a", name = "A", hour = 8, minute = 0, scene = ScenePreset.DAY, enabled = false),
            ),
        )
        assertNull(allDisabled.nextRoutineAt(10 * 60))
    }

    @Test
    fun deviceScopingAndCircadianGreetingBehaveCleanly() {
        val base = RoomState(devices = RoomState.defaultDevices())
        val scoped = base.copy(selectedDeviceId = "wiz-ceiling").setBrightness(25)
        assertEquals(25, scoped.devices.first { it.id == "wiz-ceiling" }.brightness)
        assertEquals(64, scoped.devices.first { it.id == "bardi-bedside" }.brightness)

        assertEquals("Good morning", RoomState.greetingForHour(8))
        assertEquals("Good evening, Hazim", RoomState.greetingForHour(19, "Hazim"))
        assertEquals(20 to 2200, RoomState.circadianTarget(23))

        val mood = dev.wick.app.domain.CustomMood(name = "Amber Reading", brightness = 45, kelvin = 2600)
        val applied = base.applyCustomMood(mood)
        assertTrue(applied.power)
        assertEquals(45, applied.brightness)
        assertEquals(2600, applied.kelvin)
    }
}
