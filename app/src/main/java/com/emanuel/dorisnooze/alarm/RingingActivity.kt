package com.emanuel.dorisnooze.alarm

import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel.dorisnooze.data.Alarm
import com.emanuel.dorisnooze.data.AppDatabase
import com.emanuel.dorisnooze.tasks.TaskFlow
import com.emanuel.dorisnooze.ui.theme.DoriSnoozeTheme

class RingingActivity : ComponentActivity() {

    private val relaunchHandler = Handler(Looper.getMainLooper())
    private var completed = false
    private var currentAlarmId = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this, null)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        onBackPressedDispatcher.addCallback(this) { /* consume: back does nothing while ringing */ }
        enterLockTaskIfNeeded()

        currentAlarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val alarmId = currentAlarmId

        setContent {
            var alarm by remember { mutableStateOf<Alarm?>(null) }
            val ringingId by AlarmRingingService.ringingAlarmId.collectAsState()
            val snoozeCount by AlarmRingingService.ringingSnoozeCount.collectAsState()

            androidx.compose.runtime.LaunchedEffect(alarmId) {
                alarm = AppDatabase.get(applicationContext).alarmDao().getById(alarmId)
            }

            androidx.compose.runtime.LaunchedEffect(ringingId) {
                if (ringingId == null && !completed) finish()
            }

            DoriSnoozeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        alarm?.let { a ->
                            if (a.snoozeMinutes > 0 && snoozeCount < a.maxSnoozes) {
                                SnoozeBar(
                                    minutes = a.snoozeMinutes,
                                    remaining = a.maxSnoozes - snoozeCount,
                                    onSnooze = {
                                        AlarmScheduler.scheduleSnooze(applicationContext, currentAlarmId, a.snoozeMinutes, snoozeCount + 1)
                                        completed = true
                                        exitLockTaskIfNeeded()
                                        AlarmRingingService.stop(applicationContext)
                                        finish()
                                    },
                                )
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                TaskFlow(tasks = a.taskConfigs) {
                                    completed = true
                                    exitLockTaskIfNeeded()
                                    AlarmRingingService.stop(applicationContext)
                                    finish()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_CAMERA,
            KeyEvent.KEYCODE_FOCUS,
            -> true
            else -> super.dispatchKeyEvent(event)
        }
    }

    override fun onResume() {
        super.onResume()
        enterLockTaskIfNeeded()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!completed) {
            // Lock task mode (started in onCreate/onResume) should already block Home/Recents;
            // this is just a fallback in case it was denied on this device.
            relaunchHandler.post {
                if (!completed) {
                    val relaunch = Intent(this, RingingActivity::class.java)
                        .putExtra(EXTRA_ALARM_ID, currentAlarmId)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(relaunch)
                }
            }
        }
    }

    private fun enterLockTaskIfNeeded() {
        val am = getSystemService(ActivityManager::class.java) ?: return
        if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
            runCatching { startLockTask() }
        }
    }

    private fun exitLockTaskIfNeeded() {
        val am = getSystemService(ActivityManager::class.java) ?: return
        if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
            runCatching { stopLockTask() }
        }
    }

    override fun onDestroy() {
        exitLockTaskIfNeeded()
        relaunchHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

@Composable
private fun SnoozeBar(minutes: Int, remaining: Int, onSnooze: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Sonecas restantes: $remaining", style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onSnooze) { Text("Soneca $minutes min") }
        }
    }
}
