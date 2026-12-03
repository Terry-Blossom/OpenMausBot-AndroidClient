package com.terryblossom.openmausbot.lifecycle

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.terryblossom.openmausbot.notifications.LocalNotificationPoster

class AlwaysOnConnectionService : Service() {
    override fun onCreate() {
        super.onCreate()
        LocalNotificationPoster.ensureChannels(this)
        val notification = NotificationCompat.Builder(this, LocalNotificationPoster.CHANNEL_CONNECTION)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("MausBot Connected")
            .setContentText("Listening for bot replies and approval requests")
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, AlwaysOnConnectionService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AlwaysOnConnectionService::class.java))
        }
    }
}

class AlwaysOnBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            AlwaysOnConnectionService.start(context)
        }
    }
}
