package com.eriypanda.loader.watch

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.eriypanda.loader.ActivePackage
import com.eriypanda.loader.config.AppConfig

/**
 * Pengawas ringan setara `startGameWatcher` pada loader referensi:
 * mengecek apakah paket game terpilih masih berjalan, menyimpan status ke
 * SharedPreferences; tidak mengubah proses game dan tidak menyalakan overlay sendiri.
 */
class GameWatcherService : Service() {

    companion object {
        private const val CHANNEL_ID = "eriy_watch_channel"
        private const val NOTIFICATION_ID = 7202

        fun start(ctx: Context) {
            ctx.startForegroundService(Intent(ctx, GameWatcherService::class.java))
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, GameWatcherService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())

    private val tick = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, AppConfig.WATCH_INTERVAL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private fun refresh() {
        val target = ActivePackage.packageName ?: return
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val running = am.runningAppProcesses?.any { it.processName == target } == true
        getSharedPreferences("eriy_watch", MODE_PRIVATE)
            .edit()
            .putBoolean("game_running", running)
            .putString("watched_package", target)
            .apply()
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengawas game EriyXPanda",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Mencatat status paket game yang dipantau panel" }
            manager.createNotificationChannel(channel)
        }
        val notification: Notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("EriyXPanda")
            .setContentText("Pengawas game aktif")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }
}
