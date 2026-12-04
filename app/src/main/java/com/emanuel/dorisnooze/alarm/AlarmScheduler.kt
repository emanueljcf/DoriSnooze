package com.emanuel.dorisnooze.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.emanuel.dorisnooze.MainActivity
import com.emanuel.dorisnooze.data.Alarm
import java.util.Calendar

const val EXTRA_ALARM_ID = "alarm_id"
const val EXTRA_SNOOZE_COUNT = "snooze_count"
/** Hard cap on how many snoozes an alarm can allow; each alarm's own [Alarm.maxSnoozes] is clamped to this. */
const val MAX_SNOOZES_LIMIT = 3

object AlarmScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java)
        return am.canScheduleExactAlarms()
    }

    fun schedule(context: Context, alarm: Alarm) {
        if (!alarm.enabled) {
            cancel(context, alarm.id)
            return
        }
        val am = context.getSystemService(AlarmManager::class.java)
        val triggerAt = nextTriggerMillis(alarm)

        val showIntent = PendingIntent.getActivity(
            context, alarm.id.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val operation = PendingIntent.getBroadcast(
            context, alarm.id.toInt(),
            Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_ALARM_ID, alarm.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), operation)
    }

    fun scheduleSnooze(context: Context, alarmId: Long, snoozeMinutes: Int, nextSnoozeCount: Int) {
        val am = context.getSystemService(AlarmManager::class.java)
        val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val requestCode = snoozeRequestCode(alarmId)

        val showIntent = PendingIntent.getActivity(
            context, requestCode,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val operation = PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, AlarmReceiver::class.java)
                .putExtra(EXTRA_ALARM_ID, alarmId)
                .putExtra(EXTRA_SNOOZE_COUNT, nextSnoozeCount),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), operation)
    }

    private fun snoozeRequestCode(alarmId: Long) = (1_000_000 + alarmId).toInt()

    fun cancel(context: Context, alarmId: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        val operation = PendingIntent.getBroadcast(
            context, alarmId.toInt(),
            Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_ALARM_ID, alarmId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(operation)
    }

    /** repeatDays uses Calendar.DAY_OF_WEEK convention: Sunday=1 ... Saturday=7 */
    fun nextTriggerMillis(alarm: Alarm): Long {
        val now = Calendar.getInstance()
        val candidate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.repeatDays.isEmpty()) {
            if (candidate.timeInMillis <= now.timeInMillis) candidate.add(Calendar.DAY_OF_YEAR, 1)
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val attempt = candidate.clone() as Calendar
            attempt.add(Calendar.DAY_OF_YEAR, offset)
            val isToday = offset == 0
            if (attempt.get(Calendar.DAY_OF_WEEK) in alarm.repeatDays &&
                (!isToday || attempt.timeInMillis > now.timeInMillis)
            ) {
                return attempt.timeInMillis
            }
        }
        return candidate.timeInMillis
    }
}
