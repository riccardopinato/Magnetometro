package com.tuonome.magnetometalli

import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.content.pm.ServiceInfo

class MagnetometerForegroundService : Service() {
    override fun onCreate() {
        super.onCreate()
        MagnetometerNotifications.channels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopSelf()
            return START_NOT_STICKY
        }
        val notification = MagnetometerNotifications.ongoing(this)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(MagnetometerNotifications.MONITOR_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            @Suppress("DEPRECATION")
            startForeground(MagnetometerNotifications.MONITOR_ID, notification)
        }
        AppGraph.get(this).engine.setBackgroundEnabled(true)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        AppGraph.get(this).engine.setBackgroundEnabled(false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
