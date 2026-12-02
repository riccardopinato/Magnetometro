package com.tuonome.magnetometalli

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

object MagnetometerNotifications {
    const val CHANNEL_MONITOR = "magnetometer_monitor"
    const val CHANNEL_ALERT = "magnetometer_alert"
    const val MONITOR_ID = 101

    fun channels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_MONITOR, "Magnetometer monitoring", NotificationManager.IMPORTANCE_LOW))
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ALERT, "Magnetic field alerts", NotificationManager.IMPORTANCE_HIGH))
    }

    fun ongoing(context: Context): Notification {
        channels(context)
        val intent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(context, CHANNEL_MONITOR)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.background_active))
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    fun alert(context: Context, anomaly: Float) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        channels(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERT)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(context.getString(R.string.threshold_exceeded))
            .setContentText(context.getString(R.string.anomaly_notification, anomaly))
            .setAutoCancel(true)
            .build()
        manager.notify(202, notification)
    }
}
