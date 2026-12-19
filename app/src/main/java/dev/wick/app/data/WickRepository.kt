package dev.wick.app.data

import android.content.Context
import dev.wick.app.domain.LightCommand
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.MotionPreset
import dev.wick.app.domain.ProtocolKind
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.RoutineItem
import dev.wick.app.domain.ScenePreset
import dev.wick.app.domain.SkyTheme
import dev.wick.app.domain.WidgetLinkState
import dev.wick.app.domain.WidgetShortcut
import dev.wick.app.domain.WidgetSize
import dev.wick.app.protocol.TuyaLanAdapter
import dev.wick.app.protocol.WizUdpAdapter
import dev.wick.app.scheduler.RoutineScheduler
import dev.wick.app.widget.WickWidgetRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Single source of truth coordinating optimistic local-LAN lighting commands,
 * parallel WiZ/Bardi dispatch, persistent settings, routine alarms, and direct widget updates.
 */
class WickRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val store = SettingsStore(appContext)
    private val wizAdapter = WizUdpAdapter()
    private val tuyaAdapter = TuyaLanAdapter()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<RoomState> = _state.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun emitBanner(message: String) {
        _bannerMessage.value = message
    }

    fun toggleMasterPower() {
        val next = mutate { it.toggleMasterPower() }
        dispatchRoomCommand(next, LightCommand(power = next.power, brightness = next.brightness, kelvin = next.kelvin))
    }

    fun applyScene(scene: ScenePreset) {
        val next = mutate { it.applyScene(scene) }
        dispatchRoomCommand(
            next,
            LightCommand(
                power = true,
                brightness = scene.brightness,
                kelvin = scene.kelvin,
                sceneId = scene.wizSceneId,
            ),
        )
    }

    fun nudgeBrightness(delta: Int) {
        val next = mutate { it.nudgeBrightness(delta) }
        dispatchRoomCommand(next, LightCommand(power = true, brightness = next.brightness, kelvin = next.kelvin))
    }

    fun setBrightness(value: Int) {
        val next = mutate { it.setBrightness(value) }
        dispatchRoomCommand(next, LightCommand(power = true, brightness = next.brightness, kelvin = next.kelvin))
    }

    fun setKelvin(kelvin: Int) {
        val next = mutate { it.setKelvin(kelvin) }
        dispatchRoomCommand(next, LightCommand(power = true, brightness = next.brightness, kelvin = next.kelvin))
    }

    fun toggleDevice(deviceId: String) {
        val next = mutate { it.toggleDevice(deviceId) }
        val target = next.devices.firstOrNull { it.id == deviceId } ?: return
        scope.launch {
            sendToDevice(
                target,
                LightCommand(power = target.isOn, brightness = target.brightness, kelvin = target.kelvin),
            )
            WickWidgetRenderer.updateAllWidgets(appContext, _state.value)
        }
    }

    fun updateDeviceNetwork(deviceId: String, ipAddress: String, tuyaId: String, tuyaKey: String) {
        mutate { current ->
            current.copy(
                devices = current.devices.map { d ->
                    if (d.id == deviceId) {
                        d.copy(
                            ipAddress = ipAddress.trim(),
                            tuyaDeviceId = tuyaId.trim(),
                            tuyaLocalKey = tuyaKey.trim(),
                        )
                    } else {
                        d
                    }
                },
            )
        }
        emitBanner("Saved local LAN details")
    }

    fun addDevice(device: LightDevice) {
        mutate { it.copy(devices = it.devices + device) }
        emitBanner("Added ${device.name} (${device.brand})")
    }

    fun scanNearbyLights() {
        if (_state.value.isScanning) return
        _state.update { it.copy(isScanning = true) }
        scope.launch {
            val discovered = wizAdapter.discover(timeoutMs = 1200)
            if (discovered.isNotEmpty()) {
                mutate { current ->
                    val existingIps = current.devices.map { it.ipAddress }.toSet()
                    val merged = current.devices + discovered.filter { it.ipAddress !in existingIps }
                    current.copy(devices = merged, isScanning = false, isOffline = false, lastSyncedLabel = "Just now")
                }
                emitBanner("Found ${discovered.size} WiZ light(s) on Wi-Fi")
            } else {
                _state.update { it.copy(isScanning = false) }
                emitBanner("Scan finished · ${_state.value.devices.size} saved lights ready")
            }
        }
    }

    fun toggleRoutine(routineId: String) {
        val next = mutate { current ->
            current.copy(
                routines = current.routines.map { r ->
                    if (r.id == routineId) r.copy(enabled = !r.enabled) else r
                },
            )
        }
        RoutineScheduler.syncAll(appContext, next.routines)
    }

    fun addRoutine(item: RoutineItem) {
        val next = mutate { it.copy(routines = (it.routines + item).sortedBy { r -> r.hour * 60 + r.minute }) }
        RoutineScheduler.syncAll(appContext, next.routines)
        emitBanner("Added ${item.name} · ${item.timeLabel}")
    }

    fun setWidgetSize(size: WidgetSize) {
        mutate { it.copy(widgetPlan = it.widgetPlan.copy(size = size)) }
    }

    fun toggleWidgetShortcut(shortcut: WidgetShortcut) {
        val (updated, ok) = _state.value.widgetPlan.toggleShortcut(shortcut)
        if (!ok) {
            emitBanner("Keep at least 2 shortcuts active")
            return
        }
        mutate { it.copy(widgetPlan = updated) }
    }

    fun resetWidgetShortcuts() {
        mutate {
            it.copy(widgetPlan = it.widgetPlan.copy(picks = WidgetShortcut.DefaultPicks, movieTouched = false))
        }
    }

    fun setSkyTheme(theme: SkyTheme) {
        mutate { it.copy(settings = it.settings.copy(skyTheme = theme)) }
    }

    fun setMotionPreset(preset: MotionPreset) {
        mutate { it.copy(settings = it.settings.copy(motionPreset = preset)) }
    }

    fun toggleSolidGlass() {
        mutate { it.copy(settings = it.settings.copy(solidGlass = !it.settings.solidGlass)) }
    }

    fun toggleHaptics() {
        mutate { it.copy(settings = it.settings.copy(hapticsEnabled = !it.settings.hapticsEnabled)) }
    }

    fun toggleAwayRelay() {
        mutate { it.copy(settings = it.settings.copy(awayCloudRelay = !it.settings.awayCloudRelay)) }
    }

    fun retryConnection() {
        _state.update { it.copy(widgetLinkState = WidgetLinkState.SENDING) }
        scope.launch {
            val wiz = _state.value.devices.firstOrNull { it.protocol == ProtocolKind.WIZ_UDP }
            val probe = wiz?.let { wizAdapter.queryState(it) }
            mutate { current ->
                current.copy(
                    isOffline = false,
                    widgetLinkState = WidgetLinkState.SYNCED,
                    brightness = probe?.brightness ?: current.brightness,
                    kelvin = probe?.kelvin ?: current.kelvin,
                    lastSyncedLabel = "Just now",
                )
            }
            emitBanner(if (probe != null) "Connected on local Wi-Fi" else "Ready on local Wi-Fi")
        }
    }

    /** Executes a direct widget action synchronously inside BroadcastReceiver.goAsync() */
    suspend fun executeWidgetCommand(actionKind: String, payload: String?): RoomState {
        val optimistic = when (actionKind) {
            "power" -> mutate { it.toggleMasterPower().copy(widgetLinkState = WidgetLinkState.SENDING) }
            "scene" -> {
                val preset = ScenePreset.byId(payload) ?: ScenePreset.EVENING
                mutate { it.applyScene(preset).copy(widgetLinkState = WidgetLinkState.SENDING) }
            }
            "nudge" -> {
                val delta = payload?.toIntOrNull() ?: 15
                mutate { it.nudgeBrightness(delta).copy(widgetLinkState = WidgetLinkState.SENDING) }
            }
            "retry" -> mutate { it.copy(widgetLinkState = WidgetLinkState.SENDING) }
            else -> _state.value
        }

        WickWidgetRenderer.updateAllWidgets(appContext, optimistic)

        val cmd = LightCommand(
            power = optimistic.power,
            brightness = optimistic.brightness,
            kelvin = optimistic.kelvin,
            sceneId = optimistic.activeScene?.wizSceneId,
        )
        val results = sendToAllDevices(optimistic.devices, cmd)
        val anyRealConfigured = optimistic.devices.any {
            (it.protocol == ProtocolKind.WIZ_UDP && it.ipAddress.isNotBlank() && it.ipAddress != "192.168.1.24") ||
                it.tuyaLocalKey.isNotBlank()
        }
        val anyDelivered = results.any { it.delivered }
        val finalState = mutate { current ->
            val linkState = when {
                anyDelivered -> WidgetLinkState.SYNCED
                anyRealConfigured -> WidgetLinkState.OFFLINE
                else -> WidgetLinkState.SYNCED
            }
            current.copy(
                widgetLinkState = linkState,
                lastSyncedLabel = when {
                    anyDelivered -> "LAN · ${results.first { it.delivered }.latencyMs} ms"
                    anyRealConfigured -> "No reply on Wi-Fi"
                    else -> "Saved"
                },
            )
        }
        WickWidgetRenderer.updateAllWidgets(appContext, finalState)
        return finalState
    }

    private fun dispatchRoomCommand(state: RoomState, command: LightCommand) {
        scope.launch {
            sendToAllDevices(state.devices, command)
            WickWidgetRenderer.updateAllWidgets(appContext, _state.value)
        }
    }

    private suspend fun sendToAllDevices(devices: List<LightDevice>, command: LightCommand) = coroutineScope {
        devices.map { d -> async { sendToDevice(d, command) } }.awaitAll()
    }

    private suspend fun sendToDevice(device: LightDevice, command: LightCommand) = when (device.protocol) {
        ProtocolKind.WIZ_UDP -> wizAdapter.sendCommand(device, command)
        ProtocolKind.BARDI_TUYA_TCP -> tuyaAdapter.sendCommand(device, command)
    }

    private fun mutate(block: (RoomState) -> RoomState): RoomState {
        var nextState = _state.value
        _state.update { current ->
            nextState = block(current)
            nextState
        }
        store.save(nextState)
        WickWidgetRenderer.updateAllWidgets(appContext, nextState)
        return nextState
    }
}
