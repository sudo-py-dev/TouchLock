package com.touchlock.lock.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.touchlock.R
import com.touchlock.setup.SetupActivity

private const val CHANNEL_ID = "touch_lock_overlay"

/** The ongoing notification that keeps the overlay service in the foreground. */
internal fun overlayNotification(context: Context, locked: Boolean): Notification {
    val channel =
        NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(channel)

    val pendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, SetupActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

    return NotificationCompat.Builder(context, CHANNEL_ID)
        .setContentTitle(
            context.getString(if (locked) R.string.kids_mode_active_emoji else R.string.ready_title)
        )
        .setContentText(
            context.getString(if (locked) R.string.touch_disabled else R.string.ready_detail)
        )
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentIntent(pendingIntent)
        .setOngoing(true)
        .build()
}
