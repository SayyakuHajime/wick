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
    fun cancel(context: Context, routine: RoutineItem) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, routine))
    }

    fun syncAll(context: Context, routines: List<RoutineItem>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        routines.forEach { routine ->
            val pi = buildPendingIntent(context, routine)
            if (!routine.enabled) {
                alarmManager.cancel(pi)
            } else {
                val triggerAt = nextTriggerMillis(routine.hour, routine.minute, routine.daysOfWeek)
                val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            }
        }
    }

    private fun nextTriggerMillis(hour: Int, minute: Int, daysOfWeek: Set<Int> = emptySet()): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        if (daysOfWeek.isNotEmpty() && daysOfWeek.size < 7) {
            repeat(7) {
                val calDay = target.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
                val isoDay = if (calDay == Calendar.SUNDAY) 7 else calDay - 1 // Mon=1..Sun=7
                if (isoDay in daysOfWeek) return target.timeInMillis
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    private fun buildPendingIntent(context: Context, routine: RoutineItem): PendingIntent {
        val intent = Intent(context, RoutineReceiver::class.java).apply {
            action = RoutineReceiver.ACTION_RUN_ROUTINE
            putExtra(RoutineReceiver.EXTRA_SCENE_ID, routine.scene.id)
            routine.targetRoom?.takeIf { it.isNotBlank() }?.let {
                putExtra(RoutineReceiver.EXTRA_TARGET_ROOM, it)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            routine.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
