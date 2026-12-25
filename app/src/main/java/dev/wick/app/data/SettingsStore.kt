package dev.wick.app.data

import android.content.Context
import dev.wick.app.domain.AppSettings
import dev.wick.app.domain.CustomMood
import dev.wick.app.domain.DeviceCapability
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.MotionPreset
import dev.wick.app.domain.PlaceItem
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
        val dynamicSpeed = prefs.getInt("dynamic_speed", 100).coerceIn(10, 200)
        val scene = ScenePreset.byId(prefs.getString("scene", ScenePreset.EVENING.id))
        val sky = SkyTheme.byId(prefs.getString("sky", SkyTheme.DARK.id))
        val motion = MotionPreset.byId(prefs.getString("motion", MotionPreset.BOUNCY.id))
        val solidGlass = prefs.getBoolean("solid_glass", false)
        val haptics = prefs.getBoolean("haptics", true)
        val awayRelay = prefs.getBoolean("away_relay", false)
        val userName = prefs.getString("user_name", "") ?: ""
        val circadian = prefs.getBoolean("circadian_enabled", false)
        val warmGlow = prefs.getBoolean("warm_glow_enabled", false)
        val brighterColors = prefs.getBoolean("brighter_colors", false)
        val wSize = WidgetSize.byId(prefs.getString("widget_size", WidgetSize.COMMAND_4X2.id) ?: "4x2")
        val wMovieTouched = prefs.getBoolean("widget_movie_touched", false)
        val wPicksRaw = prefs.getString("widget_picks", null)
        val picks = wPicksRaw
            ?.split(',')
            ?.mapNotNull { WidgetShortcut.byId(it) }
            ?.takeIf { it.size >= 2 }
            ?: WidgetShortcut.DefaultPicks

        val places = loadPlaces()
        val activePlaceId = prefs.getString("active_place_id", null)
            ?.takeIf { id -> places.any { it.id == id } }
            ?: places.first().id

        val devices = loadDevices()
        val customMoods = loadCustomMoods()
        val routines = loadRoutines() ?: RoomState.defaultRoutines()
        val linkState = runCatching {
            WidgetLinkState.valueOf(prefs.getString("widget_link_state", WidgetLinkState.SYNCED.name) ?: "SYNCED")
        }.getOrDefault(WidgetLinkState.SYNCED)

        val sleepEnd = prefs.getLong("sleep_timer_end", 0L).takeIf { it > System.currentTimeMillis() }

        return RoomState(
            places = places,
            activePlaceId = activePlaceId,
            power = power,
            brightness = brightness,
            kelvin = kelvin,
            dynamicSpeed = dynamicSpeed,
            activeScene = scene,
            devices = devices,
            customMoods = customMoods,
            routines = routines,
            widgetPlan = WidgetPlan(size = wSize, picks = picks, movieTouched = wMovieTouched),
            widgetLinkState = linkState,
            isOffline = prefs.getBoolean("is_offline", false),
            sleepTimerEndEpochMs = sleepEnd,
            settings = AppSettings(
                skyTheme = sky,
                motionPreset = motion,
                solidGlass = solidGlass,
                hapticsEnabled = haptics,
                awayCloudRelay = awayRelay,
                userName = userName,
                circadianEnabled = circadian,
                warmGlowEnabled = warmGlow,
                brighterColors = brighterColors,
            ),
        )
    }

    fun save(state: RoomState) {
        prefs.edit()
            .putString("places_json", encodePlaces(state.places))
            .putString("active_place_id", state.activePlaceId)
            .putBoolean("power", state.power)
            .putInt("brightness", state.brightness)
            .putInt("kelvin", state.kelvin)
            .putInt("dynamic_speed", state.dynamicSpeed)
            .putString("scene", state.activeScene?.id)
            .putString("sky", state.settings.skyTheme.id)
            .putString("motion", state.settings.motionPreset.id)
            .putBoolean("solid_glass", state.settings.solidGlass)
            .putBoolean("haptics", state.settings.hapticsEnabled)
            .putBoolean("away_relay", state.settings.awayCloudRelay)
            .putString("user_name", state.settings.userName)
            .putBoolean("circadian_enabled", state.settings.circadianEnabled)
            .putBoolean("warm_glow_enabled", state.settings.warmGlowEnabled)
            .putBoolean("brighter_colors", state.settings.brighterColors)
            .putLong("sleep_timer_end", state.sleepTimerEndEpochMs ?: 0L)
            .putString("widget_size", state.widgetPlan.size.id)
            .putBoolean("widget_movie_touched", state.widgetPlan.movieTouched)
            .putString("widget_picks", state.widgetPlan.picks.joinToString(",") { it.id })
            .putString("widget_link_state", state.widgetLinkState.name)
            .putBoolean("is_offline", state.isOffline)
            .putString("devices_json", encodeDevices(state.devices))
            .putString("custom_moods_json", encodeCustomMoods(state.customMoods))
            .putString("routines_json", encodeRoutines(state.routines))
            .apply()
    }

    private fun encodePlaces(places: List<PlaceItem>): String {
        val arr = JSONArray()
        places.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("name", p.name))
        }
        return arr.toString()
    }

    private fun loadPlaces(): List<PlaceItem> {
        val raw = prefs.getString("places_json", null) ?: return listOf(PlaceItem.Default)
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PlaceItem(id = o.getString("id"), name = o.getString("name"))
            }.takeIf { it.isNotEmpty() } ?: listOf(PlaceItem.Default)
        }.getOrDefault(listOf(PlaceItem.Default))
    }

    private fun encodeDevices(devices: List<LightDevice>): String {
        val arr = JSONArray()
        devices.forEach { d ->
            val obj = JSONObject()
                .put("id", d.id)
                .put("name", d.name)
                .put("room", d.room)
                .put("placeId", d.placeId)
                .put("brand", d.brand)
                .put("protocol", d.protocol.name)
                .put("form", d.form.name)
                .put("capability", d.capability.name)
                .put("ip", d.ipAddress)
                .put("mac", d.macAddress)
                .put("tuyaId", d.tuyaDeviceId)
                .put("tuyaKey", d.tuyaLocalKey)
                .put("tuyaVer", d.tuyaVersion)
                .put("on", d.isOn)
                .put("brightness", d.brightness)
                .put("kelvin", d.kelvin)
                .put("minKelvin", d.minKelvin)
                .put("maxKelvin", d.maxKelvin)
                .put("fw", d.firmwareVersion)
            d.rssiDbm?.let { obj.put("rssi", it) }
            d.rgb?.let { (r, g, b) ->
                obj.put("r", r).put("g", g).put("b", b)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun loadDevices(): List<LightDevice> {
        val raw = prefs.getString("devices_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val form = runCatching { LampForm.valueOf(o.getString("form")) }.getOrDefault(LampForm.CEILING_DOWNLIGHT)
                val cap = runCatching { DeviceCapability.valueOf(o.optString("capability")) }
                    .getOrDefault(if (form == LampForm.SMART_PLUG) DeviceCapability.SMART_PLUG else DeviceCapability.LIGHT_RGBTW)
                val rgb = if (o.has("r") && o.has("g") && o.has("b")) {
                    Triple(o.optInt("r"), o.optInt("g"), o.optInt("b"))
                } else {
                    null
                }
                    val loadedMinK = o.optInt("minKelvin", 2000).coerceIn(2000, 6000)
                    val loadedMaxK = o.optInt("maxKelvin", 6500).coerceIn(loadedMinK + 200, 6500)
                    LightDevice(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        room = o.optString("room", "Bedroom"),
                        placeId = o.optString("placeId", PlaceItem.DEFAULT_ID).ifBlank { PlaceItem.DEFAULT_ID },
                        brand = o.optString("brand", "WiZ"),
                        protocol = ProtocolKind.valueOf(o.getString("protocol")),
                        form = form,
                        capability = cap,
                        ipAddress = o.getString("ip"),
                        macAddress = o.optString("mac", ""),
                        tuyaDeviceId = o.optString("tuyaId", ""),
                        tuyaLocalKey = o.optString("tuyaKey", ""),
                        tuyaVersion = o.optString("tuyaVer", "3.4"),
                        isOn = o.optBoolean("on", true),
                        brightness = o.optInt("brightness", 64),
                        kelvin = o.optInt("kelvin", 3000),
                        rgb = rgb,
                        minKelvin = loadedMinK,
                        maxKelvin = loadedMaxK,
                        firmwareVersion = o.optString("fw", ""),
                        rssiDbm = if (o.has("rssi")) o.optInt("rssi") else null,
                    )
            }.filterNot { RoomState.isLegacyPlaceholder(it) }
        }.getOrDefault(emptyList())
    }

    private fun encodeCustomMoods(moods: List<CustomMood>): String {
        val arr = JSONArray()
        moods.forEach { m ->
            val obj = JSONObject()
                .put("id", m.id)
                .put("name", m.name)
                .put("brightness", m.brightness)
                .put("kelvin", m.kelvin)
            m.rgb?.let { (r, g, b) -> obj.put("r", r).put("g", g).put("b", b) }
            m.coverPresetId?.let { obj.put("coverPreset", it) }
            m.coverImageFile?.takeIf { MoodCoverStore.isValidCoverFileName(it) }?.let {
                obj.put("coverFile", it)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun loadCustomMoods(): List<CustomMood> {
        val raw = prefs.getString("custom_moods_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val rgb = if (o.has("r") && o.has("g") && o.has("b")) {
                    Triple(o.optInt("r"), o.optInt("g"), o.optInt("b"))
                } else {
                    null
                }
                val coverPreset = o.optString("coverPreset", "").ifBlank { null }
                val coverFile = o.optString("coverFile", "")
                    .takeIf { MoodCoverStore.isValidCoverFileName(it) }
                CustomMood(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    brightness = o.optInt("brightness", 64).coerceIn(1, 100),
                    kelvin = o.optInt("kelvin", 3000).coerceIn(2000, 6500),
                    rgb = rgb,
                    coverPresetId = coverPreset,
                    coverImageFile = coverFile,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeRoutines(routines: List<RoutineItem>): String {
        val arr = JSONArray()
        routines.forEach { r ->
            val days = JSONArray()
            r.daysOfWeek.sorted().forEach { days.put(it) }
            val obj = JSONObject()
                .put("id", r.id)
                .put("name", r.name)
                .put("hour", r.hour)
                .put("minute", r.minute)
                .put("scene", r.scene.id)
                .put("enabled", r.enabled)
                .put("days", days)
            r.targetRoom?.takeIf { it.isNotBlank() }?.let { obj.put("targetRoom", it) }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun loadRoutines(): List<RoutineItem>? {
        val raw = prefs.getString("routines_json", null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val daysArr = o.optJSONArray("days")
                val days = buildSet {
                    if (daysArr != null) {
                        for (d in 0 until daysArr.length()) add(daysArr.optInt(d))
                    }
                }
                RoutineItem(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    hour = o.getInt("hour"),
                    minute = o.getInt("minute"),
                    scene = ScenePreset.byId(o.optString("scene")) ?: ScenePreset.EVENING,
                    enabled = o.optBoolean("enabled", true),
                    daysOfWeek = days,
                    targetRoom = o.optString("targetRoom", "").ifBlank { null },
                )
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    companion object {
        private const val PREFS_NAME = "wick_state_v1"
    }
}
