package dev.wick.app

import android.app.Application
import dev.wick.app.data.WickRepository
import dev.wick.app.scheduler.RoutineScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WickApp : Application() {
    val repository: WickRepository by lazy { WickRepository(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Keep cold-start main thread <1ms so widget BroadcastReceiver dispatches immediately
        appScope.launch {
            RoutineScheduler.syncAll(this@WickApp, repository.state.value.routines)
        }
    }
}
