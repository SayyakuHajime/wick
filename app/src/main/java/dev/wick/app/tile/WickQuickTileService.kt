package dev.wick.app.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.wick.app.WickApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android Quick Settings Tile so you can toggle your active room's lights
 * directly from the notification shade or lock screen over local Wi-Fi.
 */
class WickQuickTileService : TileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        syncTileUi()
    }

    override fun onClick() {
        super.onClick()
        val app = application as? WickApp ?: return
        serviceScope.launch {
            app.repository.executeWidgetCommand("power", null)
            syncTileUi()
        }
    }

    private fun syncTileUi() {
        val tile = qsTile ?: return
        val app = application as? WickApp ?: return
        val state = app.repository.state.value
        tile.label = state.roomName
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (state.displayPower) {
                "${state.displayBrightness}% · ${state.displayKelvin} K"
            } else {
                "Off"
            }
        }
        tile.state = if (state.displayPower) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
