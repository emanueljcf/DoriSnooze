package com.emanuel.dorisnooze.alarm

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
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

        currentAlarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val alarmId = currentAlarmId

        setContent {
            var alarm by remember { mutableStateOf<Alarm?>(null) }
            val ringingId by AlarmRingingService.ringingAlarmId.collectAsState()

            androidx.compose.runtime.LaunchedEffect(alarmId) {
                alarm = AppDatabase.get(applicationContext).alarmDao().getById(alarmId)
            }

            androidx.compose.runtime.LaunchedEffect(ringingId) {
                if (ringingId == null && !completed) finish()
            }

            DoriSnoozeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        alarm?.let { a ->
                            TaskFlow(tasks = a.taskConfigs) {
                                completed = true
                                AlarmRingingService.stop(applicationContext)
                                finish()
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

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!completed) {
            relaunchHandler.postDelayed({
                if (!completed) {
                    val relaunch = Intent(this, RingingActivity::class.java)
                        .putExtra(EXTRA_ALARM_ID, currentAlarmId)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(relaunch)
                }
            }, 350)
        }
    }

    override fun onDestroy() {
        relaunchHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
