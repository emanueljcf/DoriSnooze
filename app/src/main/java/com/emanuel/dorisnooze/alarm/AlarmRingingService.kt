package com.emanuel.dorisnooze.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import com.emanuel.dorisnooze.ALARM_CHANNEL_ID
import com.emanuel.dorisnooze.R
import com.emanuel.dorisnooze.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AlarmRingingService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val scope = CoroutineScope(Dispatchers.Default)
    private var rampJob: Job? = null
    private var previousAlarmStreamVolume: Int? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopRingingInternal()
                return START_NOT_STICKY
            }
            else -> {
                val alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1L) ?: -1L
                if (alarmId == -1L) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val snoozeCount = intent?.getIntExtra(EXTRA_SNOOZE_COUNT, 0) ?: 0
                startRinging(alarmId, snoozeCount)
            }
        }
        return START_STICKY
    }

    private fun startRinging(alarmId: Long, snoozeCount: Int) {
        _ringingAlarmId.value = alarmId
        _ringingSnoozeCount.value = snoozeCount

        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "dorisnooze:ring")
            .apply { acquire(10 * 60 * 1000L) }

        startForeground(NOTIFICATION_ID, buildNotification(alarmId))
        forceAlarmStreamToMax()

        scope.launch {
            val alarm = AppDatabase.get(applicationContext).alarmDao().getById(alarmId)
            playSound(alarm?.volumeRampSeconds ?: 20)
            if (alarm?.vibrate != false) startVibration()
        }
    }

    private fun forceAlarmStreamToMax() {
        val audioManager = getSystemService(AudioManager::class.java)
        previousAlarmStreamVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, max, 0)
    }

    private fun restoreAlarmStreamVolume() {
        previousAlarmStreamVolume?.let {
            getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_ALARM, it, 0)
        }
        previousAlarmStreamVolume = null
    }

    private fun playSound(rampSeconds: Int) {
        val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            setDataSource(applicationContext, uri)
            isLooping = true
            setVolume(START_VOLUME, START_VOLUME)
            prepare()
            start()
        }

        if (rampSeconds <= 0) {
            mediaPlayer?.setVolume(1f, 1f)
            return
        }

        rampJob = scope.launch {
            val steps = (rampSeconds * 2).coerceAtLeast(1)
            for (i in 1..steps) {
                val v = (START_VOLUME + (1f - START_VOLUME) * i / steps).coerceAtMost(1f)
                mediaPlayer?.setVolume(v, v)
                delay(500)
            }
            mediaPlayer?.setVolume(1f, 1f)
        }
    }

    private fun startVibration() {
        vibrator = getSystemService(Vibrator::class.java)
        val pattern = longArrayOf(0, 800, 400)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun buildNotification(alarmId: Long): android.app.Notification {
        val fullScreenIntent = Intent(this, RingingActivity::class.java)
            .putExtra(EXTRA_ALARM_ID, alarmId)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, alarmId.toInt(), fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(getString(R.string.alarm_ringing_title))
            .setContentText(getString(R.string.alarm_ringing_body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .build()
    }

    private fun stopRingingInternal() {
        rampJob?.cancel()
        mediaPlayer?.apply { stop(); release() }
        mediaPlayer = null
        vibrator?.cancel()
        wakeLock?.let { if (it.isHeld) it.release() }
        restoreAlarmStreamVolume()
        _ringingAlarmId.value = null
        _ringingSnoozeCount.value = 0
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopRingingInternal()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 42
        private const val START_VOLUME = 0.7f
        const val ACTION_STOP = "com.emanuel.dorisnooze.ACTION_STOP"

        private val _ringingAlarmId = MutableStateFlow<Long?>(null)
        val ringingAlarmId = _ringingAlarmId.asStateFlow()

        private val _ringingSnoozeCount = MutableStateFlow(0)
        val ringingSnoozeCount = _ringingSnoozeCount.asStateFlow()

        fun start(context: Context, alarmId: Long, snoozeCount: Int = 0) {
            val intent = Intent(context, AlarmRingingService::class.java)
                .putExtra(EXTRA_ALARM_ID, alarmId)
                .putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, AlarmRingingService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
