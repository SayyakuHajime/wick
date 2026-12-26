package dev.wick.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dev.wick.app.WickApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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

        receiverScope.launch {
            try {
                val repo = app.repository
                if (repo.state.value.settings.hapticsEnabled) {
                    performWidgetTick(app)
                }
                withTimeoutOrNull(7_500L) {
                    repo.executeWidgetCommand(kind, payload)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun performWidgetTick(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            } else {
                VibrationEffect.createOneShot(10L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        }
    }

    companion object {
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        const val ACTION_WIDGET_COMMAND = "dev.wick.app.WIDGET_ACTION"
        const val EXTRA_KIND = "kind"
        const val EXTRA_PAYLOAD = "payload"
    }
}
