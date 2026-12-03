package com.emanuel.dorisnooze

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

const val ALARM_CHANNEL_ID = "dorisnooze_alarm_channel"

class DoriSnoozeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ALARM_CHANNEL_ID,
                "Alarmes",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Notificações de alarme a tocar"
                setBypassDnd(true)
                enableVibration(false)
                setSound(null, null)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
