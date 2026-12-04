package com.emanuel.dorisnooze.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.emanuel.dorisnooze.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId == -1L) return
        val snoozeCount = intent.getIntExtra(EXTRA_SNOOZE_COUNT, 0)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.get(context).alarmDao()
                val alarm = dao.getById(alarmId)
                if (alarm != null && (alarm.enabled || snoozeCount > 0)) {
                    if (snoozeCount == 0) {
                        if (alarm.isRepeating) {
                            AlarmScheduler.schedule(context, alarm)
                        } else {
                            dao.update(alarm.copy(enabled = false))
                        }
                    }
                    AlarmRingingService.start(context, alarmId, snoozeCount)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
