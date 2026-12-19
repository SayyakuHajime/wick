package dev.wick.app.domain

import java.util.UUID

enum class ProtocolKind {
    WIZ_UDP,
    BARDI_TUYA_TCP,
}

enum class LampForm {
    CEILING_DOWNLIGHT,
    BEDSIDE_LAMP,
}

enum class ScenePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val brightness: Int,
    val kelvin: Int,
    val wizSceneId: Int? = null,
) {
    EVENING("evening", "Evening", "64% · Warm", 64, 3000),
    COZY("cozy", "Cozy", "36% · Soft", 36, 2400, wizSceneId = 6),
    NIGHT("night", "Night", "8% · Sleep", 8, 2100, wizSceneId = 14),
    DAY("day", "Day", "100% · Crisp", 100, 5000, wizSceneId = 12),
    MOVIE("movie", "Movie", "22% · Dim", 22, 2200, wizSceneId = 18);

    companion object {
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
    MOVIE("movie", "Movie", "Movie", scene = ScenePreset.MOVIE);

    companion object {
        val DefaultPicks: List<WidgetShortcut> = listOf(DAY, NIGHT, COZY, DIMMER, BRIGHTER)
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
    val macAddress: String = "",
    val tuyaDeviceId: String = "",
    val tuyaLocalKey: String = "",
    val tuyaVersion: String = "3.4",
    val isOn: Boolean = true,
    val brightness: Int = 64,
    val kelvin: Int = 3000,
    val isReachable: Boolean = true,
)

data class RoutineItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val hour: Int,
    val minute: Int,
    val scene: ScenePreset,
    val enabled: Boolean = true,
) {
    val timeLabel: String
        get() = "%02d:%02d".format(hour, minute)

    val shortSceneLabel: String
        get() = "${scene.label} · ${scene.brightness}%"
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

data class AppSettings(
    val skyTheme: SkyTheme = SkyTheme.DARK,
    val motionPreset: MotionPreset = MotionPreset.BOUNCY,
    val solidGlass: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val awayCloudRelay: Boolean = false,
)

data class RoomState(
    val roomName: String = "Bedroom",
    val homeName: String = "My Kos",
    val power: Boolean = true,
    val brightness: Int = 64,
    val kelvin: Int = 3000,
    val activeScene: ScenePreset? = ScenePreset.EVENING,
    val devices: List<LightDevice> = defaultDevices(),
    val routines: List<RoutineItem> = defaultRoutines(),
    val widgetPlan: WidgetPlan = WidgetPlan(),
    val widgetLinkState: WidgetLinkState = WidgetLinkState.SYNCED,
    val isOffline: Boolean = false,
    val isScanning: Boolean = false,
    val lastSyncedLabel: String = "Just now",
    val settings: AppSettings = AppSettings(),
) {
    val onDeviceCount: Int get() = devices.count { it.isOn }
    val nextRoutine: RoutineItem?
        get() = routines.firstOrNull { it.enabled && it.id == "sunset" }
            ?: routines.firstOrNull { it.enabled }

    fun applyScene(preset: ScenePreset): RoomState = copy(
        power = true,
        brightness = preset.brightness,
        kelvin = preset.kelvin,
        activeScene = preset,
        devices = devices.map {
            it.copy(isOn = true, brightness = preset.brightness, kelvin = preset.kelvin)
        },
    )

    fun nudgeBrightness(delta: Int): RoomState {
        val next = (brightness + delta).coerceIn(1, 100)
        return copy(
            power = true,
            brightness = next,
            activeScene = null,
            devices = devices.map { it.copy(isOn = true, brightness = next) },
        )
    }

    fun setBrightness(value: Int): RoomState {
        val clamped = value.coerceIn(1, 100)
        return copy(
            power = true,
            brightness = clamped,
            activeScene = null,
            devices = devices.map { it.copy(isOn = true, brightness = clamped) },
        )
    }

    fun setKelvin(value: Int): RoomState {
        val clamped = value.coerceIn(2000, 6500)
        return copy(
            power = true,
            kelvin = clamped,
            activeScene = null,
            devices = devices.map { it.copy(isOn = true, kelvin = clamped) },
        )
    }

    fun toggleMasterPower(): RoomState {
        val next = !power
        return copy(
            power = next,
            devices = devices.map { it.copy(isOn = next) },
        )
    }

    fun toggleDevice(deviceId: String): RoomState {
        val updated = devices.map { d ->
            if (d.id == deviceId) d.copy(isOn = !d.isOn) else d
        }
        return copy(
            power = updated.any { it.isOn },
            devices = updated,
        )
    }

    companion object {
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
            RoutineItem(id = "wake", name = "Bangun pagi", hour = 6, minute = 30, scene = ScenePreset.DAY, enabled = true),
            RoutineItem(id = "sunset", name = "Sunset", hour = 17, minute = 45, scene = ScenePreset.COZY, enabled = true),
            RoutineItem(id = "night", name = "Night", hour = 22, minute = 30, scene = ScenePreset.NIGHT, enabled = true),
        )
    }
}
