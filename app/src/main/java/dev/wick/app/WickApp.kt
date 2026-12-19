package dev.wick.app

import android.app.Application
import dev.wick.app.data.WickRepository
import dev.wick.app.scheduler.RoutineScheduler

class WickApp : Application() {
    val repository: WickRepository by lazy { WickRepository(this) }

    override fun onCreate() {
        super.onCreate()
        RoutineScheduler.syncAll(this, repository.state.value.routines)
    }
}
