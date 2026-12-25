package dev.wick.app

import dev.wick.app.domain.AppSettings
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.ProtocolKind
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

    @Test
    fun multiRoomSummariesToggleDimAndAllOffOperatePerRoom() {
        val devices = listOf(
            dev.wick.app.domain.LightDevice(
                id = "b1", name = "Ceiling", room = "Bedroom", brand = "WiZ",
                protocol = dev.wick.app.domain.ProtocolKind.WIZ_UDP,
                form = dev.wick.app.domain.LampForm.CEILING_DOWNLIGHT,
                ipAddress = "192.168.1.10", isOn = true, brightness = 60, kelvin = 2700,
            ),
            dev.wick.app.domain.LightDevice(
                id = "b2", name = "Bedside", room = "Bedroom", brand = "Bardi",
                protocol = dev.wick.app.domain.ProtocolKind.BARDI_TUYA_TCP,
                form = dev.wick.app.domain.LampForm.BEDSIDE_LAMP,
                ipAddress = "192.168.1.11", isOn = true, brightness = 40, kelvin = 2700,
            ),
            dev.wick.app.domain.LightDevice(
                id = "l1", name = "Main", room = "Living Room", brand = "WiZ",
                protocol = dev.wick.app.domain.ProtocolKind.WIZ_UDP,
                form = dev.wick.app.domain.LampForm.CEILING_DOWNLIGHT,
                ipAddress = "192.168.1.12", isOn = true, brightness = 88, kelvin = 4200,
            ),
            dev.wick.app.domain.LightDevice(
                id = "k1", name = "Counter", room = "Kitchen", brand = "WiZ",
                protocol = dev.wick.app.domain.ProtocolKind.WIZ_UDP,
                form = dev.wick.app.domain.LampForm.LIGHT_STRIP,
                ipAddress = "192.168.1.13", isOn = false, brightness = 90, kelvin = 4400,
            ),
        )
        val state = RoomState(devices = devices)
        assertTrue(state.isMultiRoom)
        assertEquals(3, state.roomSummaries.size)
        assertEquals(2, state.onRoomCount)
        assertEquals(50, state.roomSummaries.first { it.name == "Bedroom" }.brightness)

        // Toggling Living Room off leaves Bedroom ON and Kitchen OFF
        val afterToggle = state.toggleRoomPower("Living Room")
        assertEquals(1, afterToggle.onRoomCount)
        assertFalse(afterToggle.roomSummaries.first { it.name == "Living Room" }.isOn)
        assertTrue(afterToggle.roomSummaries.first { it.name == "Bedroom" }.isOn)

        // Scrubbing Kitchen brightness wakes ONLY Kitchen to 35%
        val afterScrub = afterToggle.setRoomBrightness("Kitchen", 35)
        assertEquals(2, afterScrub.onRoomCount)
        val kitchen = afterScrub.roomSummaries.first { it.name == "Kitchen" }
        assertTrue(kitchen.isOn)
        assertEquals(35, kitchen.brightness)
        assertEquals(50, afterScrub.roomSummaries.first { it.name == "Bedroom" }.brightness)

        // Focusing a room updates displayBrightness & displayKelvin to that room's live state
        val focusedLiving = afterScrub.copy(selectedRoom = "Living Room")
        assertFalse(focusedLiving.displayPower)
        assertEquals(88, focusedLiving.displayBrightness)
        assertEquals(4200, focusedLiving.displayKelvin)

        // Individual bulb scrubbing dims ONLY that exact bulb
        val singleBulbDimmed = afterScrub.setDeviceBrightness("b2", 18)
        assertEquals(18, singleBulbDimmed.devices.first { it.id == "b2" }.brightness)
        assertEquals(60, singleBulbDimmed.devices.first { it.id == "b1" }.brightness)

        // Master All Off turns off every room
        val allOff = singleBulbDimmed.setAllRoomsPower(false)
        assertEquals(0, allOff.onRoomCount)
        assertFalse(allOff.power)
    }

    @Test
    fun warmGlowCurveAndPerRoomRoutineTargeting() {
        val lowK = RoomState.warmGlowKelvinFor(10)
        val midK = RoomState.warmGlowKelvinFor(50)
        val highK = RoomState.warmGlowKelvinFor(100)
        assertTrue(lowK < midK && midK < highK)

        val bed = LightDevice(
            id = "bed-1",
            name = "Ceiling",
            room = "Bedroom",
            brand = "WiZ",
            protocol = ProtocolKind.WIZ_UDP,
            form = LampForm.CEILING_DOWNLIGHT,
            ipAddress = "192.168.1.50",
            isOn = true,
            brightness = 80,
            kelvin = 4000,
        )
        val living = bed.copy(id = "liv-1", name = "Floor", room = "Living Room", ipAddress = "192.168.1.51", isOn = false, brightness = 40, kelvin = 2700)
        val state = RoomState(
            devices = listOf(bed, living),
            selectedRoom = "Bedroom",
            settings = AppSettings(warmGlowEnabled = true),
        )

        val dimmed = state.setBrightness(15)
        assertTrue(dimmed.displayKelvin < 2500)

        val routed = state.applySceneToRoom(ScenePreset.DAY, targetRoom = "Living Room")
        assertTrue(routed.devicesInRoom("Living Room").first().isOn)
        assertEquals(ScenePreset.DAY.brightness, routed.devicesInRoom("Living Room").first().brightness)
        assertEquals(80, routed.devicesInRoom("Bedroom").first().brightness)

        // Missing room must NOT touch unrelated rooms
        val noMatch = state.applySceneToRoom(ScenePreset.DAY, targetRoom = "Garage")
        assertEquals(state, noMatch)

        // Whole-home routine (targetRoom = null) must update every device in the active place even when focused on 1 room
        val wholeHome = state.applySceneToRoom(ScenePreset.COZY, targetRoom = null)
        assertTrue(wholeHome.devicesInRoom("Living Room").first().isOn)
        assertEquals(ScenePreset.COZY.brightness, wholeHome.devicesInRoom("Living Room").first().brightness)
        assertEquals(ScenePreset.COZY.brightness, wholeHome.devicesInRoom("Bedroom").first().brightness)

        // availableRooms deduplicates trimmed/case-folded room names
        val dupState = RoomState(
            devices = listOf(
                bed.copy(room = "Bedroom"),
                living.copy(room = " bedroom "),
            ),
        )
        assertEquals(listOf("Bedroom"), dupState.availableRooms)

        val routine = RoutineItem(name = "Morning", hour = 7, minute = 0, scene = ScenePreset.WAKE_UP, targetRoom = "Bedroom")
        assertTrue(routine.displaySubtitle.contains("Bedroom"))
    }
}
