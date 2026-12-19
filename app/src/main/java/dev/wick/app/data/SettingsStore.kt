package dev.wick.app.data

import android.content.Context
import dev.wick.app.domain.AppSettings
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.MotionPreset
import dev.wick.app.domain.ProtocolKind
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.RoutineItem
import dev.wick.app.domain.ScenePreset
import dev.wick.app.domain.SkyTheme
import dev.wick.app.domain.WidgetLinkState
import dev.wick.app.domain.WidgetPlan
import dev.wick.app.domain.WidgetShortcut
import dev.wick.app.domain.WidgetSize
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight SharedPreferences store shared between the Compose app,
 * direct AppWidgetManager widget receivers, and local routine AlarmManager triggers.
 */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): RoomState {
        val power = prefs.getBoolean("power", true)
        val brightness = prefs.getInt("brightness", 64).coerceIn(1, 100)
        val kelvin = prefs.getInt("kelvin", 3000).coerceIn(2000, 6500)
        val scene = ScenePreset.byId(prefs.getString("scene", ScenePreset.EVENING.id))
        val sky = SkyTheme.byId(prefs.getString("sky", SkyTheme.DARK.id))
        val motion = MotionPreset.byId(prefs.getString("motion", MotionPreset.BOUNCY.id))
        val solidGlass = prefs.getBoolean("solid_glass", false)
        val haptics = prefs.getBoolean("haptics", true)
        val awayRelay = prefs.getBoolean("away_relay", false)
        val wSize = WidgetSize.byId(prefs.getString("widget_size", WidgetSize.COMMAND_4X2.id) ?: "4x2")
        val wMovieTouched = prefs.getBoolean("widget_movie_touched", false)
        val wPicksRaw = prefs.getString("widget_picks", null)
        val picks = wPicksRaw
            ?.split(',')
            ?.mapNotNull { WidgetShortcut.byId(it) }
            ?.takeIf { it.size >= 2 }
            ?: WidgetShortcut.DefaultPicks

        val devices = loadDevices() ?: RoomState.defaultDevices()
        val routines = loadRoutines() ?: RoomState.defaultRoutines()
        val linkState = runCatching {
            WidgetLinkState.valueOf(prefs.getString("widget_link_state", WidgetLinkState.SYNCED.name) ?: "SYNCED")
        }.getOrDefault(WidgetLinkState.SYNCED)

        return RoomState(
            power = power,
            brightness = brightness,
            kelvin = kelvin,
            activeScene = scene,
            devices = devices,
            routines = routines,
            widgetPlan = WidgetPlan(size = wSize, picks = picks, movieTouched = wMovieTouched),
            widgetLinkState = linkState,
            isOffline = prefs.getBoolean("is_offline", false),
            settings = AppSettings(
                skyTheme = sky,
                motionPreset = motion,
                solidGlass = solidGlass,
                hapticsEnabled = haptics,
                awayCloudRelay = awayRelay,
            ),
        )
    }

    fun save(state: RoomState) {
        prefs.edit()
            .putBoolean("power", state.power)
            .putInt("brightness", state.brightness)
            .putInt("kelvin", state.kelvin)
            .putString("scene", state.activeScene?.id)
            .putString("sky", state.settings.skyTheme.id)
            .putString("motion", state.settings.motionPreset.id)
            .putBoolean("solid_glass", state.settings.solidGlass)
            .putBoolean("haptics", state.settings.hapticsEnabled)
            .putBoolean("away_relay", state.settings.awayCloudRelay)
            .putString("widget_size", state.widgetPlan.size.id)
            .putBoolean("widget_movie_touched", state.widgetPlan.movieTouched)
            .putString("widget_picks", state.widgetPlan.picks.joinToString(",") { it.id })
            .putString("widget_link_state", state.widgetLinkState.name)
            .putBoolean("is_offline", state.isOffline)
            .putString("devices_json", encodeDevices(state.devices))
            .putString("routines_json", encodeRoutines(state.routines))
            .apply()
    }

    private fun encodeDevices(devices: List<LightDevice>): String {
        val arr = JSONArray()
        devices.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("name", d.name)
                    .put("room", d.room)
                    .put("brand", d.brand)
                    .put("protocol", d.protocol.name)
                    .put("form", d.form.name)
                    .put("ip", d.ipAddress)
                    .put("mac", d.macAddress)
                    .put("tuyaId", d.tuyaDeviceId)
                    .put("tuyaKey", d.tuyaLocalKey)
                    .put("tuyaVer", d.tuyaVersion)
                    .put("on", d.isOn)
                    .put("brightness", d.brightness)
                    .put("kelvin", d.kelvin)
            )
        }
        return arr.toString()
    }

    private fun loadDevices(): List<LightDevice>? {
        val raw = prefs.getString("devices_json", null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                LightDevice(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    room = o.optString("room", "Bedroom"),
                    brand = o.optString("brand", "WiZ"),
                    protocol = ProtocolKind.valueOf(o.getString("protocol")),
                    form = LampForm.valueOf(o.getString("form")),
                    ipAddress = o.getString("ip"),
                    macAddress = o.optString("mac", ""),
                    tuyaDeviceId = o.optString("tuyaId", ""),
                    tuyaLocalKey = o.optString("tuyaKey", ""),
                    tuyaVersion = o.optString("tuyaVer", "3.4"),
                    isOn = o.optBoolean("on", true),
                    brightness = o.optInt("brightness", 64),
                    kelvin = o.optInt("kelvin", 3000),
                )
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun encodeRoutines(routines: List<RoutineItem>): String {
        val arr = JSONArray()
        routines.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("name", r.name)
                    .put("hour", r.hour)
                    .put("minute", r.minute)
                    .put("scene", r.scene.id)
                    .put("enabled", r.enabled)
            )
        }
        return arr.toString()
    }

    private fun loadRoutines(): List<RoutineItem>? {
        val raw = prefs.getString("routines_json", null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RoutineItem(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    hour = o.getInt("hour"),
                    minute = o.getInt("minute"),
                    scene = ScenePreset.byId(o.optString("scene")) ?: ScenePreset.EVENING,
                    enabled = o.optBoolean("enabled", true),
                )
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    companion object {
        private const val PREFS_NAME = "wick_state_v1"
    }
}
