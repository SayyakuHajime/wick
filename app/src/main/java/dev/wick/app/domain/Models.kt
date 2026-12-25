package dev.wick.app.domain

import java.util.Calendar
import java.util.UUID

enum class ProtocolKind {
    WIZ_UDP,
    BARDI_TUYA_TCP,
}

enum class LampForm {
    CEILING_DOWNLIGHT,
    BEDSIDE_LAMP,
    LIGHT_STRIP,
    SMART_PLUG,
}

enum class DeviceCapability {
    LIGHT_RGBTW,
    LIGHT_WHITE,
    LIGHT_DIMMABLE,
    SMART_PLUG,
}

data class PlaceItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
) {
    companion object {
        const val DEFAULT_ID = "default-home"
        val Default = PlaceItem(id = DEFAULT_ID, name = "My Home")
    }
}

data class CustomMood(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val brightness: Int,
    val kelvin: Int,
    val rgb: Triple<Int, Int, Int>? = null,
    val coverPresetId: String? = null,
    val coverImageFile: String? = null,
) {
    val subtitle: String
        get() = if (rgb != null) "$brightness% Color" else "$brightness%, $kelvin K"
}

enum class SceneCategory(val label: String) {
    DAILY("Daily"),
    RELAX("Relax"),
    VIBE("Vibe"),
}

enum class ScenePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val brightness: Int,
    val kelvin: Int,
    val wizSceneId: Int? = null,
    val isDynamic: Boolean = false,
    val rgb: Triple<Int, Int, Int>? = null,
    val category: SceneCategory = SceneCategory.RELAX,
) {
    // Home 4 + legacy
    EVENING("evening", "Evening", "64% warm", 64, 3000, category = SceneCategory.RELAX),
    COZY("cozy", "Cozy", "36% soft", 36, 2400, wizSceneId = 6, category = SceneCategory.RELAX),
    NIGHT("night", "Night", "8% dim", 8, 2100, wizSceneId = 14, category = SceneCategory.RELAX),
    DAY("day", "Day", "100% crisp", 100, 5000, wizSceneId = 12, category = SceneCategory.DAILY),
    MOVIE("movie", "Movie", "22% dim", 22, 2200, wizSceneId = 18, category = SceneCategory.VIBE),

    // Daily & Task
    WAKE_UP("wakeup", "Wake Up", "Sunrise fade", 70, 4000, wizSceneId = 9, category = SceneCategory.DAILY),
    FOCUS("focus", "Focus", "90% study", 90, 4600, wizSceneId = 15, category = SceneCategory.DAILY),
    READING("reading", "Reading", "65% warm", 65, 2900, category = SceneCategory.DAILY),
    BRIGHT("bright", "Bright", "100% clean", 100, 4100, category = SceneCategory.DAILY),

    // Relax & Sleep
    RELAX("relax", "Relax", "45% unwind", 45, 2700, wizSceneId = 16, category = SceneCategory.RELAX),
    WIND_DOWN("winddown", "Wind Down", "22% warm", 22, 2200, wizSceneId = 14, category = SceneCategory.RELAX),
    BEDTIME("bedtime", "Bedtime", "Sleep fade", 12, 2100, wizSceneId = 10, category = SceneCategory.RELAX),
    DEEP_RED("deepred", "Deep Red", "10% midnight", 10, 2100, rgb = Triple(255, 28, 12), category = SceneCategory.RELAX),

    // Vibe & Entertainment
    GAMING("gaming", "Gaming", "32% bias", 32, 3000, rgb = Triple(90, 70, 255), category = SceneCategory.VIBE),
    SPA("spa", "Spa", "40% calm", 40, 3200, wizSceneId = 7, isDynamic = true, category = SceneCategory.VIBE),
    TOKYO("tokyo", "Tokyo", "45% neon", 45, 3000, rgb = Triple(185, 65, 255), category = SceneCategory.VIBE),
    CANDLELIGHT("candlelight", "Candlelight", "30% flicker", 30, 2100, wizSceneId = 29, isDynamic = true, category = SceneCategory.VIBE),
    FIREPLACE("fireplace", "Fireplace", "42% ember", 42, 2200, wizSceneId = 5, isDynamic = true, category = SceneCategory.VIBE),
    PARTY("party", "Party", "85% dynamic", 85, 4000, wizSceneId = 4, isDynamic = true, category = SceneCategory.VIBE),
    SUNSET("sunset", "Sunset", "55% glow", 55, 2300, wizSceneId = 3, isDynamic = true, category = SceneCategory.VIBE),
    OCEAN("ocean", "Ocean", "50% drift", 50, 5200, wizSceneId = 1, isDynamic = true, category = SceneCategory.VIBE);

    companion object {
        val HomeMoods: List<ScenePreset> = listOf(EVENING, COZY, NIGHT, DAY)
        val DailyModes: List<ScenePreset> = listOf(WAKE_UP, FOCUS, READING, BRIGHT)
        val RelaxModes: List<ScenePreset> = listOf(RELAX, COZY, WIND_DOWN, BEDTIME, DEEP_RED, CANDLELIGHT)
        val VibeModes: List<ScenePreset> = listOf(MOVIE, GAMING, SPA, TOKYO, FIREPLACE, PARTY)
        val ExtendedModes: List<ScenePreset> = DailyModes + RelaxModes + VibeModes

        fun forCategory(category: SceneCategory): List<ScenePreset> = when (category) {
            SceneCategory.DAILY -> DailyModes
            SceneCategory.RELAX -> RelaxModes
            SceneCategory.VIBE -> VibeModes
        }

        fun byId(id: String?): ScenePreset? = entries.firstOrNull { it.id == id }
    }
}

enum class WidgetShortcut(
    val id: String,
    val label: String,
    val compactLabel: String,
    val scene: ScenePreset? = null,
    val brightnessDelta: Int? = null,
) {
    DAY("day", "Day", "Day", scene = ScenePreset.DAY),
    NIGHT("night", "Night", "Night", scene = ScenePreset.NIGHT),
    COZY("cozy", "Cozy", "Cozy", scene = ScenePreset.COZY),
    DIMMER("dimmer", "Dimmer", "Dim", brightnessDelta = -15),
    BRIGHTER("brighter", "Brighter", "Bright", brightnessDelta = 15),
    MOVIE("movie", "Movie", "Movie", scene = ScenePreset.MOVIE),
    WAKE_UP("wakeup", "Wake Up", "Wake", scene = ScenePreset.WAKE_UP),
    BEDTIME("bedtime", "Bedtime", "Sleep", scene = ScenePreset.BEDTIME),
    BRIGHT("bright", "Bright", "Bright", scene = ScenePreset.BRIGHT),
    FOCUS("focus", "Focus", "Focus", scene = ScenePreset.FOCUS),
    EVENING("evening", "Evening", "Even.", scene = ScenePreset.EVENING);

    companion object {
        val DefaultPicks: List<WidgetShortcut> = listOf(DAY, NIGHT, COZY, DIMMER, BRIGHTER)
        val CuratedSceneOrder: List<WidgetShortcut> = listOf(
            WAKE_UP,
            COZY,
            BEDTIME,
            BRIGHT,
            FOCUS,
            EVENING,
            MOVIE,
            NIGHT,
            DAY,
        )
        fun byId(id: String): WidgetShortcut? = entries.firstOrNull { it.id == id }
    }
}

enum class WidgetSize(val id: String, val label: String, val cap: Int) {
    STRIP_4X1("4x1", "4×1", 2),
    COMPACT_2X2("2x2", "2×2", 4),
    COMMAND_4X2("4x2", "4×2", 5),
    DECK_4X4("4x4", "4×4", 6);

    companion object {
        fun byId(id: String): WidgetSize = entries.firstOrNull { it.id == id } ?: COMMAND_4X2
    }
}

enum class WidgetLinkState {
    SYNCED,
    SENDING,
    OFFLINE,
}

enum class SkyTheme(val id: String) {
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun byId(id: String?): SkyTheme = entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class MotionPreset(val id: String, val label: String) {
    CALM("calm", "Calm"),
    BOUNCY("bouncy", "Bouncy"),
    JELLY("jelly", "Jelly");

    companion object {
        fun byId(id: String?): MotionPreset = entries.firstOrNull { it.id == id } ?: BOUNCY
    }
}

data class LightDevice(
    val id: String,
    val name: String,
    val room: String,
    val brand: String,
    val protocol: ProtocolKind,
    val form: LampForm,
    val ipAddress: String,
    val placeId: String = PlaceItem.DEFAULT_ID,
    val capability: DeviceCapability = if (form == LampForm.SMART_PLUG) DeviceCapability.SMART_PLUG else DeviceCapability.LIGHT_RGBTW,
    val macAddress: String = "",
    val tuyaDeviceId: String = "",
    val tuyaLocalKey: String = "",
    val tuyaVersion: String = "3.4",
    val isOn: Boolean = true,
    val brightness: Int = 64,
    val kelvin: Int = 3000,
    val rgb: Triple<Int, Int, Int>? = null,
    val isReachable: Boolean = true,
    val minKelvin: Int = 2000,
    val maxKelvin: Int = 6500,
    val firmwareVersion: String = "",
    val rssiDbm: Int? = null,
    val capabilityDetected: Boolean = false,
    val kelvinRangeDetected: Boolean = false,
) {
    val isLight: Boolean get() = capability != DeviceCapability.SMART_PLUG
    val supportsColor: Boolean get() = capability == DeviceCapability.LIGHT_RGBTW
    val supportsKelvin: Boolean get() = capability == DeviceCapability.LIGHT_RGBTW || capability == DeviceCapability.LIGHT_WHITE

    val capabilityLabel: String
        get() = when (capability) {
            DeviceCapability.LIGHT_RGBTW -> "RGB + White"
            DeviceCapability.LIGHT_WHITE -> "Tunable White"
            DeviceCapability.LIGHT_DIMMABLE -> "Dimmable"
            DeviceCapability.SMART_PLUG -> "Smart Plug"
        }

    val signalQualityLabel: String?
        get() = rssiDbm?.let { dbm ->
            val quality = when {
                dbm >= -55 -> "Strong"
                dbm >= -70 -> "Good"
                dbm >= -80 -> "Fair"
                else -> "Weak"
            }
            "$dbm dBm ($quality)"
        }
}

data class RoutineItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val hour: Int,
    val minute: Int,
    val scene: ScenePreset,
    val enabled: Boolean = true,
    val daysOfWeek: Set<Int> = emptySet(), // empty = every day; 1=Mon..7=Sun
    val targetRoom: String? = null, // null = whole home
) {
    val timeLabel: String
        get() = "%02d:%02d".format(hour, minute)

    val shortSceneLabel: String
        get() = "${scene.label} ${scene.brightness}%"

    val repeatLabel: String
        get() = when {
            daysOfWeek.isEmpty() || daysOfWeek.size == 7 -> "Every day"
            daysOfWeek == setOf(1, 2, 3, 4, 5) -> "Weekdays"
            daysOfWeek == setOf(6, 7) -> "Weekends"
            else -> {
                val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                daysOfWeek.sorted().mapNotNull { names.getOrNull(it - 1) }.joinToString(" ")
            }
        }

    val displaySubtitle: String
        get() {
            val base = if (name.equals(scene.label, ignoreCase = true)) {
                "${scene.label}, ${scene.brightness}% at ${scene.kelvin} K"
            } else {
                "$name, $shortSceneLabel"
            }
            val tags = buildList {
                targetRoom?.takeIf { it.isNotBlank() }?.let { add(it) }
                if (daysOfWeek.isNotEmpty() && daysOfWeek.size < 7) add(repeatLabel)
            }
            return if (tags.isEmpty()) base else "$base (${tags.joinToString(", ")})"
        }
}

data class WidgetPlan(
    val size: WidgetSize = WidgetSize.COMMAND_4X2,
    val picks: List<WidgetShortcut> = WidgetShortcut.DefaultPicks,
    val movieTouched: Boolean = false,
) {
    val effectivePicks: List<WidgetShortcut>
        get() = if (size == WidgetSize.DECK_4X4 && !movieTouched && WidgetShortcut.MOVIE !in picks) {
            picks + WidgetShortcut.MOVIE
        } else {
            picks
        }

    val shown: List<WidgetShortcut>
        get() = if (size == WidgetSize.STRIP_4X1) {
            listOf(WidgetShortcut.DIMMER, WidgetShortcut.BRIGHTER)
        } else {
            effectivePicks.take(size.cap)
        }

    val parked: List<WidgetShortcut>
        get() = if (size == WidgetSize.STRIP_4X1) {
            effectivePicks.filter { it != WidgetShortcut.DIMMER && it != WidgetShortcut.BRIGHTER }
        } else {
            effectivePicks.drop(size.cap)
        }

    fun toggleShortcut(shortcut: WidgetShortcut): Pair<WidgetPlan, Boolean> {
        val nextMovieTouched = movieTouched || shortcut == WidgetShortcut.MOVIE
        val current = picks.toMutableList()
        if (shortcut in current) {
            if (current.size <= 2) return this to false
            current.remove(shortcut)
        } else {
            current.add(shortcut)
        }
        return copy(picks = current, movieTouched = nextMovieTouched) to true
    }
}

data class RoomSummary(
    val name: String,
    val devices: List<LightDevice>,
    val isOn: Boolean,
    val onCount: Int,
    val brightness: Int,
    val kelvin: Int,
    val rgb: Triple<Int, Int, Int>?,
)

data class AppSettings(
    val skyTheme: SkyTheme = SkyTheme.DARK,
    val motionPreset: MotionPreset = MotionPreset.BOUNCY,
    val solidGlass: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val awayCloudRelay: Boolean = false,
    val userName: String = "",
    val circadianEnabled: Boolean = false,
    val warmGlowEnabled: Boolean = false,
    val brighterColors: Boolean = false,
)

data class RoomState(
    val places: List<PlaceItem> = listOf(PlaceItem.Default),
    val activePlaceId: String = PlaceItem.DEFAULT_ID,
    val selectedRoom: String? = null,
    val selectedDeviceId: String? = null,
    val power: Boolean = true,
    val brightness: Int = 64,
    val kelvin: Int = 3000,
    val activeRgb: Triple<Int, Int, Int>? = null,
    val dynamicSpeed: Int = 100,
    val activeScene: ScenePreset? = ScenePreset.EVENING,
    val devices: List<LightDevice> = emptyList(),
    val customMoods: List<CustomMood> = emptyList(),
    val routines: List<RoutineItem> = defaultRoutines(),
    val widgetPlan: WidgetPlan = WidgetPlan(),
    val widgetLinkState: WidgetLinkState = WidgetLinkState.SYNCED,
    val isOffline: Boolean = false,
    val isVpnActive: Boolean = false,
    val isScanning: Boolean = false,
    val lastSyncedLabel: String = "Just now",
    val sleepTimerEndEpochMs: Long? = null,
    val settings: AppSettings = AppSettings(),
) {
    val activePlace: PlaceItem
        get() = places.firstOrNull { it.id == activePlaceId } ?: places.firstOrNull() ?: PlaceItem.Default

    val homeName: String get() = activePlace.name

    val placeDevices: List<LightDevice>
        get() = devices.filter { it.placeId == activePlace.id }

    val availableRooms: List<String>
        get() = roomSummaries.map { it.name }

    val roomSummaries: List<RoomSummary>
        get() {
            if (placeDevices.isEmpty()) return emptyList()
            val grouped = linkedMapOf<String, MutableList<LightDevice>>()
            placeDevices.forEach { d ->
                val key = d.room.trim().ifBlank { "Bedroom" }
                val existingKey = grouped.keys.firstOrNull { it.equals(key, ignoreCase = true) } ?: key
                grouped.getOrPut(existingKey) { mutableListOf() }.add(d)
            }
            return grouped.map { (name, list) ->
                val active = list.filter { it.isOn }
                val ref = active.firstOrNull() ?: list.first()
                val avgBrightness = if (active.isNotEmpty()) {
                    active.map { it.brightness }.average().toInt().coerceIn(1, 100)
                } else {
                    ref.brightness.coerceIn(1, 100)
                }
                RoomSummary(
                    name = name,
                    devices = list,
                    isOn = active.isNotEmpty(),
                    onCount = active.size,
                    brightness = avgBrightness,
                    kelvin = ref.kelvin,
                    rgb = ref.rgb,
                )
            }
        }

    val isMultiRoom: Boolean
        get() = roomSummaries.size >= 2

    val onRoomCount: Int
        get() = roomSummaries.count { it.isOn }

    val roomName: String
        get() = selectedRoom ?: availableRooms.firstOrNull() ?: "Bedroom"

    val scopedRoomDevices: List<LightDevice>
        get() = if (selectedRoom == null) {
            placeDevices
        } else {
            placeDevices.filter { it.room.trim().ifBlank { "Bedroom" }.equals(selectedRoom, ignoreCase = true) }
        }

    val targetDevices: List<LightDevice>
        get() = if (selectedDeviceId != null) {
            scopedRoomDevices.filter { it.id == selectedDeviceId }.ifEmpty { scopedRoomDevices }
        } else {
            scopedRoomDevices
        }

    val scopedDevice: LightDevice?
        get() = selectedDeviceId?.let { id -> scopedRoomDevices.firstOrNull { it.id == id } }

    private val referenceScopedDevice: LightDevice?
        get() = scopedDevice ?: scopedRoomDevices.firstOrNull { it.isOn } ?: scopedRoomDevices.firstOrNull()

    val displayPower: Boolean
        get() = scopedDevice?.isOn ?: if (scopedRoomDevices.isEmpty()) power else scopedRoomDevices.any { it.isOn }

    val displayBrightness: Int
        get() = referenceScopedDevice?.brightness ?: brightness

    val displayKelvin: Int
        get() = referenceScopedDevice?.kelvin ?: kelvin

    val displayRgb: Triple<Int, Int, Int>?
        get() = if (scopedDevice != null) {
            scopedDevice?.rgb
        } else if (selectedRoom != null && scopedRoomDevices.isNotEmpty()) {
            referenceScopedDevice?.rgb
        } else {
            referenceScopedDevice?.rgb ?: activeRgb
        }

    val onDeviceCount: Int get() = scopedRoomDevices.count { it.isOn }

    val nextRoutine: RoutineItem?
        get() {
            val cal = Calendar.getInstance()
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            return nextRoutineAt(nowMinutes)
        }

    fun nextRoutineAt(nowMinutes: Int): RoutineItem? {
        val enabled = routines.filter { it.enabled }.sortedBy { it.hour * 60 + it.minute }
        if (enabled.isEmpty()) return null
        return enabled.firstOrNull { it.hour * 60 + it.minute > nowMinutes } ?: enabled.first()
    }

    private fun updateTargets(transform: (LightDevice) -> LightDevice): List<LightDevice> {
        val targetIds = targetDevices.map { it.id }.toSet()
        return devices.map { d -> if (d.id in targetIds) transform(d) else d }
    }

    fun applyScene(preset: ScenePreset): RoomState {
        val updated = updateTargets {
            it.copy(isOn = true, brightness = preset.brightness, kelvin = preset.kelvin, rgb = preset.rgb)
        }
        return copy(
            power = true,
            brightness = preset.brightness,
            kelvin = preset.kelvin,
            activeRgb = preset.rgb,
            activeScene = preset,
            devices = updated,
        )
    }

    fun applyCustomMood(mood: CustomMood): RoomState {
        val updated = updateTargets {
            it.copy(isOn = true, brightness = mood.brightness, kelvin = mood.kelvin, rgb = mood.rgb)
        }
        return copy(
            power = true,
            brightness = mood.brightness,
            kelvin = mood.kelvin,
            activeRgb = mood.rgb,
            activeScene = null,
            devices = updated,
        )
    }

    fun applyRgb(r: Int, g: Int, b: Int): RoomState {
        val rgb = Triple(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
        val updated = updateTargets { it.copy(isOn = true, rgb = rgb) }
        return copy(
            power = true,
            activeRgb = rgb,
            activeScene = null,
            devices = updated,
        )
    }

    fun setDynamicSpeed(speed: Int): RoomState = copy(dynamicSpeed = speed.coerceIn(10, 200))

    fun nudgeBrightness(delta: Int): RoomState {
        val next = (displayBrightness + delta).coerceIn(1, 100)
        return setBrightness(next)
    }

    fun setBrightness(value: Int): RoomState {
        val clamped = value.coerceIn(1, 100)
        val warmK = if (settings.warmGlowEnabled && displayRgb == null) {
            warmGlowKelvinFor(clamped)
        } else {
            null
        }
        val updated = updateTargets { d ->
            val nextK = if (settings.warmGlowEnabled && d.rgb == null && d.supportsKelvin) {
                warmGlowKelvinFor(clamped, d.minKelvin, minOf(d.maxKelvin, 4200))
            } else {
                d.kelvin
            }
            d.copy(isOn = true, brightness = clamped, kelvin = nextK)
        }
        return copy(
            power = true,
            brightness = clamped,
            kelvin = warmK ?: kelvin,
            activeScene = null,
            devices = updated,
        )
    }

    fun applySceneToRoom(scene: ScenePreset, targetRoom: String?): RoomState {
        if (targetRoom.isNullOrBlank()) {
            val activePlaceId = activePlace.id
            val updated = devices.map { d ->
                if (d.placeId == activePlaceId) {
                    val lo = d.minKelvin.coerceIn(2000, 6000)
                    val hi = d.maxKelvin.coerceIn(lo + 200, 6500)
                    d.copy(
                        isOn = true,
                        brightness = scene.brightness,
                        kelvin = scene.kelvin.coerceIn(lo, hi),
                        rgb = if (d.supportsColor) scene.rgb else null,
                    )
                } else d
            }
            return copy(
                power = true,
                brightness = scene.brightness,
                kelvin = scene.kelvin,
                activeRgb = scene.rgb,
                activeScene = scene,
                devices = updated,
            )
        }
        val roomTargets = devicesInRoom(targetRoom)
        if (roomTargets.isEmpty()) return this
        val targetIds = roomTargets.map { it.id }.toSet()
        val updated = devices.map { d ->
            if (d.id in targetIds) {
                d.copy(
                    isOn = true,
                    brightness = scene.brightness,
                    kelvin = scene.kelvin.coerceIn(d.minKelvin, d.maxKelvin),
                    rgb = if (d.supportsColor) scene.rgb else null,
                )
            } else d
        }
        return copy(
            power = true,
            brightness = if (selectedRoom.equals(targetRoom, ignoreCase = true)) scene.brightness else brightness,
            kelvin = if (selectedRoom.equals(targetRoom, ignoreCase = true)) scene.kelvin else kelvin,
            activeRgb = if (selectedRoom.equals(targetRoom, ignoreCase = true)) scene.rgb else activeRgb,
            activeScene = if (selectedRoom.equals(targetRoom, ignoreCase = true)) scene else activeScene,
            devices = updated,
        )
    }

    fun setKelvin(value: Int): RoomState {
        val clamped = value.coerceIn(2000, 6500)
        val updated = updateTargets { it.copy(isOn = true, kelvin = clamped, rgb = null) }
        return copy(
            power = true,
            kelvin = clamped,
            activeRgb = null,
            activeScene = null,
            devices = updated,
        )
    }

    fun toggleMasterPower(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): RoomState {
        val nextOn = !displayPower
        return if (nextOn && settings.circadianEnabled) {
            val (cBright, cKelvin) = circadianTarget(hourOfDay)
            val updated = updateTargets { it.copy(isOn = true, brightness = cBright, kelvin = cKelvin, rgb = null) }
            copy(
                power = true,
                brightness = cBright,
                kelvin = cKelvin,
                activeRgb = null,
                activeScene = null,
                devices = updated,
            )
        } else {
            val updated = updateTargets { it.copy(isOn = nextOn) }
            val anyRoomOn = updated.filter { it.placeId == activePlace.id }.any { it.isOn }
            copy(
                power = if (scopedRoomDevices.isEmpty()) nextOn else anyRoomOn,
                devices = updated,
            )
        }
    }

    fun toggleDevice(deviceId: String): RoomState {
        val updated = devices.map { d ->
            if (d.id == deviceId) d.copy(isOn = !d.isOn) else d
        }
        return copy(
            power = updated.filter { it.placeId == activePlace.id }.any { it.isOn },
            devices = updated,
        )
    }

    fun setDeviceBrightness(deviceId: String, value: Int): RoomState {
        val clamped = value.coerceIn(1, 100)
        val updated = devices.map { d ->
            if (d.id == deviceId && d.isLight) {
                val nextK = if (settings.warmGlowEnabled && d.rgb == null && d.supportsKelvin) {
                    warmGlowKelvinFor(clamped, d.minKelvin, minOf(d.maxKelvin, 4200))
                } else {
                    d.kelvin
                }
                d.copy(isOn = true, brightness = clamped, kelvin = nextK)
            } else d
        }
        return copy(
            power = updated.filter { it.placeId == activePlace.id }.any { it.isOn },
            brightness = if (selectedDeviceId == deviceId || devices.size == 1) clamped else brightness,
            activeScene = null,
            devices = updated,
        )
    }

    fun devicesInRoom(roomName: String): List<LightDevice> =
        placeDevices.filter { it.room.trim().ifBlank { "Bedroom" }.equals(roomName, ignoreCase = true) }

    fun toggleRoomPower(
        roomName: String,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    ): RoomState {
        val roomTargets = devicesInRoom(roomName)
        if (roomTargets.isEmpty()) return this
        val targetIds = roomTargets.map { it.id }.toSet()
        val nextOn = roomTargets.none { it.isOn }
        val updated = if (nextOn && settings.circadianEnabled) {
            val (cBright, cKelvin) = circadianTarget(hourOfDay)
            devices.map { d ->
                if (d.id in targetIds) d.copy(isOn = true, brightness = cBright, kelvin = cKelvin, rgb = null) else d
            }
        } else {
            devices.map { d -> if (d.id in targetIds) d.copy(isOn = nextOn) else d }
        }
        return copy(
            power = updated.filter { it.placeId == activePlace.id }.any { it.isOn },
            devices = updated,
        )
    }

    fun setRoomBrightness(roomName: String, value: Int): RoomState {
        val roomTargets = devicesInRoom(roomName)
        if (roomTargets.isEmpty()) return this
        val clamped = value.coerceIn(1, 100)
        val targetIds = roomTargets.map { it.id }.toSet()
        val updated = devices.map { d ->
            if (d.id in targetIds) {
                val nextK = if (settings.warmGlowEnabled && d.rgb == null && d.supportsKelvin) {
                    warmGlowKelvinFor(clamped, d.minKelvin, minOf(d.maxKelvin, 4200))
                } else {
                    d.kelvin
                }
                d.copy(isOn = true, brightness = clamped, kelvin = nextK)
            } else d
        }
        return copy(
            power = true,
            brightness = if (selectedRoom == null || selectedRoom.equals(roomName, ignoreCase = true)) clamped else brightness,
            activeScene = null,
            devices = updated,
        )
    }

    fun setAllRoomsPower(
        turnOn: Boolean,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    ): RoomState {
        val activePlaceId = activePlace.id
        val updated = if (turnOn && settings.circadianEnabled) {
            val (cBright, cKelvin) = circadianTarget(hourOfDay)
            devices.map { d ->
                if (d.placeId == activePlaceId) d.copy(isOn = true, brightness = cBright, kelvin = cKelvin, rgb = null) else d
            }
        } else {
            devices.map { d -> if (d.placeId == activePlaceId) d.copy(isOn = turnOn) else d }
        }
        return copy(
            power = turnOn,
            devices = updated,
        )
    }

    companion object {
        /**
         * Warm Glow (dim-to-warm curve): lowers color temperature smoothly as brightness dims,
         * mimicking halogen/filament warmth (1% -> ~2100 K, 50% -> ~2750 K, 100% -> ~4000 K).
         */
        fun warmGlowKelvinFor(brightness: Int, minKelvin: Int = 2100, maxKelvin: Int = 4000): Int {
            val lo = minKelvin.coerceIn(1800, 3200)
            val hi = maxKelvin.coerceIn(lo + 300, 6500)
            val t = ((brightness.coerceIn(1, 100) - 1) / 99f)
            val curved = t * t * 0.45f + t * 0.55f
            val raw = lo + ((hi - lo) * curved)
            return ((raw / 100f).toInt() * 100).coerceIn(lo, hi)
        }

        fun circadianTarget(hourOfDay: Int): Pair<Int, Int> = when (hourOfDay) {
            in 6..11 -> 90 to 5000
            in 12..16 -> 100 to 4200
            in 17..20 -> 60 to 2800
            else -> 20 to 2200
        }

        fun greetingForHour(hourOfDay: Int, userName: String = ""): String {
            val base = when (hourOfDay) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                in 17..21 -> "Good evening"
                else -> "Late night"
            }
            val clean = userName.trim()
            return if (clean.isNotEmpty()) "$base, $clean" else base
        }

        fun defaultDevices(): List<LightDevice> = listOf(
            LightDevice(
                id = "wiz-ceiling",
                name = "Ceiling",
                room = "Bedroom",
                brand = "WiZ",
                protocol = ProtocolKind.WIZ_UDP,
                form = LampForm.CEILING_DOWNLIGHT,
                ipAddress = "192.168.1.24",
                isOn = true,
                brightness = 64,
                kelvin = 3000,
            ),
            LightDevice(
                id = "bardi-bedside",
                name = "Bedside",
                room = "Bedroom",
                brand = "Bardi",
                protocol = ProtocolKind.BARDI_TUYA_TCP,
                form = LampForm.BEDSIDE_LAMP,
                ipAddress = "192.168.1.31",
                tuyaDeviceId = "",
                tuyaLocalKey = "",
                tuyaVersion = "3.4",
                isOn = true,
                brightness = 64,
                kelvin = 3000,
            ),
        )

        fun defaultRoutines(): List<RoutineItem> = listOf(
            RoutineItem(id = "wake", name = "Wake up", hour = 6, minute = 30, scene = ScenePreset.DAY, enabled = true),
            RoutineItem(id = "sunset", name = "Sunset", hour = 17, minute = 45, scene = ScenePreset.COZY, enabled = true),
            RoutineItem(id = "night", name = "Bedtime", hour = 22, minute = 30, scene = ScenePreset.NIGHT, enabled = true),
        )

        fun isLegacyPlaceholder(device: LightDevice): Boolean {
            val isLegacyWiz = device.id == "wiz-ceiling" &&
                device.ipAddress == "192.168.1.24" &&
                device.macAddress.isBlank()
            val isLegacyBardi = device.id == "bardi-bedside" &&
                device.ipAddress == "192.168.1.31" &&
                device.tuyaDeviceId.isBlank() &&
                device.tuyaLocalKey.isBlank()
            return isLegacyWiz || isLegacyBardi
        }
    }
}
