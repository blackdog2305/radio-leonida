package com.radioleonida.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.radioleonida.app.MainActivity
import com.radioleonida.app.R

class RadioPlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                val station = intent.getStringExtra(EXTRA_STATION) ?: "Rádio Leonida"
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "No ar"
                val artist = intent.getStringExtra(EXTRA_ARTIST) ?: ""
                startForeground(NOTIFICATION_ID, buildNotification(station, title, artist))
            }
        }
        return START_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Reprodução Rádio Leonida",
                NotificationManager.IMPORTANCE_LOW
            )
            ch.setShowBadge(false)
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(station: String, title: String, artist: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, RadioPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_radio_notif)
            .setContentTitle(station)
            .setContentText(if (artist.isNotBlank()) "$title — $artist" else title)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "Desligar", stopIntent)
            .setStyle(MediaStyle())
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "radio_leonida_playback"
        private const val NOTIFICATION_ID = 1015
        private const val ACTION_UPDATE = "com.radioleonida.app.UPDATE"
        private const val ACTION_STOP = "com.radioleonida.app.STOP"
        private const val EXTRA_STATION = "station"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_ARTIST = "artist"

        fun update(context: Context, station: String, title: String, artist: String) {
            val i = Intent(context, RadioPlaybackService::class.java)
                .setAction(ACTION_UPDATE)
                .putExtra(EXTRA_STATION, station)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_ARTIST, artist)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(i)
                } else {
                    context.startService(i)
                }
            } catch (_: Throwable) {
            }
        }

        fun stop(context: Context) {
            try {
                context.startService(
                    Intent(context, RadioPlaybackService::class.java).setAction(ACTION_STOP)
                )
            } catch (_: Throwable) {
            }
        }
    }
}
