package com.sorryhorse.RateLimit.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.sorryhorse.RateLimit.R
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

class BlockService(private val context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    private var last_known_package = ""
    private var timer = 60
    private var notificationManager = NotificationManager(context)

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override suspend fun doWork(): Result {
        setForeground(createForegroundInfo())
        ContextCompat.registerReceiver(context, screenEventReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        val seed = (0..100).random()
        WorkerDataBridge.getInstance().seed = seed

        while (!isStopped) {
            if (WorkerDataBridge.getInstance().seed != seed) {
                System.out.printf("Local seed: %d, Valid seed: %d", seed, WorkerDataBridge.getInstance().seed)
                return Result.failure()
            }
            getForegroundApp()
            poll()
            delay(1_000L.milliseconds)
        }
        return Result.success()
    }

    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_SCREEN_ON)
    }

    private val screenEventReceiver = object : BroadcastReceiver() {
        private var screen_on = true
        override fun onReceive(context: Context, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screen_on = false
                }

                Intent.ACTION_SCREEN_ON -> {
                    screen_on = true
                }
            }
        }

        fun screen_on(): Boolean {
            return screen_on
        }
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun poll() {
        if (!screenEventReceiver.screen_on())
            return
        System.out.printf("Heart rate: %d, timer: %d, package: %s\n", getHeartRate(), timer, last_known_package)

        notificationManager.setTimer(timer)

        if (getHeartRate() > WorkerDataBridge.getInstance().threshold) {
            if (timer > 0) {
                notificationManager.post_notif("Safe!", R.drawable.connected_icon)
            }
            timer = 0
            return
        } else if (timer < 100) {
            if (timer == 0) {
                notificationManager.post_notif_progress(
                    "Under the threshold!",
                    R.drawable.connected_icon
                )
            }
            timer++
        }

        if (timer > 60 && isBlocked()) {
            launchLockActivity()
        }
    }

    fun getForegroundApp() {
        val appUsageService = AppUsageService(context)
        last_known_package = appUsageService.getForegroundApp() ?: last_known_package
    }

    fun isBlocked(): Boolean {
        val apps = WorkerDataBridge.getInstance().apps

        return apps.contains(last_known_package)
    }

    fun getHeartRate(): Int {
        val bluetoothService: BluetoothService = BluetoothService.getInstance()
        return bluetoothService.getHeartRate()
    }

    fun launchLockActivity() {
        val appLauncher = AppLauncher(context)
        appLauncher.launchApp()
    }

    fun createForegroundInfo(): ForegroundInfo {
        val channel_id = "heart_rate"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channel_id,
                "Heart Rate Limit",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channel_id)
            .setContentTitle("Heart Rate Limiter is active")
            .setSmallIcon(R.drawable.connected_icon)
            .setOngoing(true)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ForegroundInfo(
                1001,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            ForegroundInfo(1001, notification)
        }
    }
}