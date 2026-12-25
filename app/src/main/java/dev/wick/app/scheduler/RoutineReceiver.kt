package dev.wick.app.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.wick.app.WickApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class RoutineReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? WickApp ?: return
        val repo = app.repository
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                RoutineScheduler.syncAll(context, repo.state.value.routines)
            }
            ACTION_RUN_ROUTINE -> {
                val sceneId = intent.getStringExtra(EXTRA_SCENE_ID) ?: return
                val targetRoom = intent.getStringExtra(EXTRA_TARGET_ROOM)
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        withTimeoutOrNull(4_500L) {
                            repo.executeRoutine(sceneId, targetRoom)
                        }
                        RoutineScheduler.syncAll(context, repo.state.value.routines)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_RUN_ROUTINE = "dev.wick.app.RUN_ROUTINE"
        const val EXTRA_SCENE_ID = "scene_id"
        const val EXTRA_TARGET_ROOM = "target_room"
    }
}
