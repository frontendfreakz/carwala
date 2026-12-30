package com.example.carwelcome

import android.app.*
import android.content.*
import android.os.*

// true = Android car stereo (head unit), false = phone jo car charger se judta hai
const val IS_HEAD_UNIT = true

class CarService : Service() {
    private var last = 0L

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = greet()
    }

    private fun greet() {
        val now = SystemClock.elapsedRealtime()
        if (last != 0L && now - last < 30_000) return   // baar-baar na bole
        last = now
        startActivity(Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("auto", true))
    }

    override fun onCreate() {
        super.onCreate()
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel("car", "Car Welcome", NotificationManager.IMPORTANCE_LOW))
            Notification.Builder(this, "car")
        } else Notification.Builder(this)
        startForeground(1, builder.setContentTitle("Car Welcome chalu hai")
            .setSmallIcon(android.R.drawable.ic_dialog_info).build())

        val filter = IntentFilter(Intent.ACTION_POWER_CONNECTED)
        if (IS_HEAD_UNIT) filter.addAction(Intent.ACTION_SCREEN_ON)
        registerReceiver(receiver, filter)
    }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        if (i?.getBooleanExtra("boot", false) == true && IS_HEAD_UNIT) greet()
        return START_STICKY
    }

    override fun onDestroy() { unregisterReceiver(receiver); super.onDestroy() }
    override fun onBind(i: Intent?): IBinder? = null
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val s = Intent(c, CarService::class.java).putExtra("boot", true)
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s) else c.startService(s)
    }
}
