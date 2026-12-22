package dev.wick.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.wick.app.WickApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Executes home-screen widget toggles immediately on local LAN using goAsync() + Coroutines.
 */
class WickWidgetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_WIDGET_COMMAND) return
        val kind = intent.getStringExtra(EXTRA_KIND) ?: return
        val payload = intent.getStringExtra(EXTRA_PAYLOAD)
        val app = context.applicationContext as? WickApp ?: return
        val pendingResult = goAsync()
        val repo = app.repository

        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(4_500L) {
                    repo.executeWidgetCommand(kind, payload)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_COMMAND = "dev.wick.app.WIDGET_ACTION"
        const val EXTRA_KIND = "kind"
        const val EXTRA_PAYLOAD = "payload"
    }
}
