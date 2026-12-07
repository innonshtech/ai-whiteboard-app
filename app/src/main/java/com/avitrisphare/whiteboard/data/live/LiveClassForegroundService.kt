package com.avitrisphare.whiteboard.data.live

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.avitrisphare.whiteboard.R

/**
 * Keeps the panel's camera and microphone publishing while the board is the
 * foreground classroom. Screen capture uses LiveKit's mediaProjection service,
 * which Android only allows after the teacher accepts the capture prompt.
 */
class LiveClassForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = notification(this)
        val types = intent?.getIntExtra(EXTRA_TYPES, 0) ?: 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && types != 0) {
            startForeground(NOTIFICATION_ID, notification, types)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    companion object {
        private const val CHANNEL_ID = "live_class"
        private const val NOTIFICATION_ID = 49
        private const val EXTRA_TYPES = "types"

        fun start(context: Context, camera: Boolean, microphone: Boolean, mediaProjection: Boolean = false) {
            var types = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (camera) types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                if (microphone) types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                if (mediaProjection && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                }
            }
            val intent = Intent(context, LiveClassForegroundService::class.java).putExtra(EXTRA_TYPES, types)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LiveClassForegroundService::class.java))
        }

        private fun notification(context: Context): Notification {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Live class", NotificationManager.IMPORTANCE_LOW)
                )
            }
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Live class")
                .setContentText("Broadcasting the whiteboard to the class")
                .setOngoing(true)
                .build()
        }
    }
}
