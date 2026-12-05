package x

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings

// Фоновая служба: ждёт выключения экрана и запускает экран блокировки (Lsc)
class Lks : Service() {

    companion object {
        // включить/выключить службу по настройке «lk» и разрешению «поверх других окон»
        fun sync(c: Context) {
            val want = c.getSharedPreferences("p", 0).getInt("lk", 0) == 1 && Settings.canDrawOverlays(c)
            try {
                if (want) c.startForegroundService(Intent(c, Lks::class.java))
                else c.stopService(Intent(c, Lks::class.java))
            } catch (e: Exception) {
            }
        }
    }

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (c.getSharedPreferences("p", 0).getInt("lk", 0) != 1 || !Settings.canDrawOverlays(c)) return
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> show()
                Intent.ACTION_SCREEN_ON -> {
                    val km = c.getSystemService(KeyguardManager::class.java)
                    if (km.isKeyguardLocked && !Lsc.alive) show()
                }
            }
        }
    }

    private fun show() {
        try {
            startActivity(
                Intent(this, Lsc::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            )
        } catch (e: Exception) {
        }
    }

    private fun foreground() {
        Tr.init(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("lk", tr("Экран блокировки"), NotificationManager.IMPORTANCE_MIN)
        )
        val n = Notification.Builder(this, "lk")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(tr("Экран блокировки"))
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(7, n)
    }

    override fun onCreate() {
        super.onCreate()
        foreground()
        registerReceiver(rx, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        })
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        foreground()
        return START_STICKY
    }

    override fun onDestroy() {
        try { unregisterReceiver(rx) } catch (e: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
