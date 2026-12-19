package dev.wick.app.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.wick.app.domain.RoutineItem
import java.util.Calendar

/**
 * Schedules daily on-device local lighting routines using AlarmManager (zero cloud dependency).
 */
object RoutineScheduler {
    fun syncAll(context: Context, routines: List<RoutineItem>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        routines.forEach { routine ->
            val pi = buildPendingIntent(context, routine)
            if (!routine.enabled) {
                alarmManager.cancel(pi)
            } else {
                val triggerAt = nextTriggerMillis(routine.hour, routine.minute)
                val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            }
        }
    }

    private fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    private fun buildPendingIntent(context: Context, routine: RoutineItem): PendingIntent {
        val intent = Intent(context, RoutineReceiver::class.java).apply {
            action = RoutineReceiver.ACTION_RUN_ROUTINE
            putExtra(RoutineReceiver.EXTRA_SCENE_ID, routine.scene.id)
        }
        return PendingIntent.getBroadcast(
            context,
            routine.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
