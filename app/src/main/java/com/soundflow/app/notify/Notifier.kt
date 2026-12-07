package com.soundflow.app.notify

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.soundflow.app.MainActivity
import com.soundflow.app.R
import com.soundflow.app.data.SoundMode

class Notifier(private val context: Context) {

    init {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_CHANGES,
                context.getString(R.string.channel_changes),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_changes_desc)
                setShowBadge(false)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PROBLEMS,
                context.getString(R.string.channel_problems),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_problems_desc)
            }
        )
    }

    fun soundChanged(mode: SoundMode, source: String) {
        post(ID_CHANGE, CHANNEL_CHANGES, "${mode.label} mode is on", "Scheduled change: $source")
    }

    fun changeFailed(reason: String) {
        post(ID_PROBLEM, CHANNEL_PROBLEMS, "Sound change failed", reason)
    }

    @SuppressLint("MissingPermission")
    private fun post(id: Int, channel: String, title: String, text: String) {
        val compat = NotificationManagerCompat.from(context)
        if (!compat.areNotificationsEnabled()) return
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_sound)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        try {
            compat.notify(id, notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked between the check and the call.
        }
    }

    private companion object {
        const val CHANNEL_CHANGES = "sound_changes"
        const val CHANNEL_PROBLEMS = "sound_problems"
        const val ID_CHANGE = 1
        const val ID_PROBLEM = 2
    }
}
