package com.touchlock.presentation.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.touchlock.R
import com.touchlock.presentation.setup.SetupActivity

private const val CHANNEL_ID = "touch_lock_overlay"

/** The ongoing notification that keeps the overlay service in the foreground. */
internal fun overlayNotification(context: Context): Notification {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    val pendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, SetupActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

    return NotificationCompat.Builder(context, CHANNEL_ID)
        .setContentTitle(context.getString(R.string.kids_mode_active_emoji))
        .setContentText(context.getString(R.string.touch_disabled))
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentIntent(pendingIntent)
        .setOngoing(true)
        .build()
}
