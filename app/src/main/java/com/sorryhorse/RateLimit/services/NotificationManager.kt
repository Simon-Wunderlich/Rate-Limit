package com.sorryhorse.RateLimit.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class NotificationManager(private val context: Context) {
    private var timer = 0
    private var prevTimer = 0
    fun setTimer(timer: Int) {
        prevTimer = this.timer
        this.timer = timer
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun post_notif(title: String, icon: Int) {
        val notificationId = (0..100).random()
        val notification = generateNotification(title, icon) ?: return
        NotificationManagerCompat.from(context).notify(notificationId, notification.build())
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun post_notif_progress(title: String, icon: Int) {
        val notificationId = (0..100).random()
        val notification = generateNotification(title, icon) ?: return
        notification.setAutoCancel(false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)

        val notificationManager = NotificationManagerCompat.from(context)

        CoroutineScope(Dispatchers.IO).launch {
            val max = 60

            notification.setProgress(max, 0, false)
            while (timer in prevTimer..<max) {
                notification.setProgress(max, timer, false)
                notificationManager.notify(notificationId, notification.build())
                delay(1000.milliseconds)
            }
            notificationManager.cancel(notificationId)
        }
    }

    fun generateNotification(title: String, icon: Int): NotificationCompat.Builder? {
        val channel_id = "heart_rate_notifs"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channel_id,
                "Heart Rate Limit",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channel_id)
            .setContentTitle(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSmallIcon(icon)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return null
            }
        }
        return notification
    }
}