package com.edureminder.skytube.core.common

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Central notification surface for user-facing SkyTube alerts. */
object SkyTubeNotificationCenter {
    const val CHANNEL_ALERTS = "skytube_alerts"
    const val CHANNEL_NEW_VIDEOS = "skytube_new_videos"

    private const val GROUP = "skytube"
    private const val TEST_ID = 781001

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, "SkyTube alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Helpful messages and app alerts from SkyTube"
                enableVibration(true)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_NEW_VIDEOS, "New videos", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "New uploads from channels you follow"
                enableVibration(true)
            },
        )
    }

    fun post(
        context: Context,
        title: String,
        message: String,
        id: Int = title.hashCode(),
        deepLink: String? = null,
        channelId: String = CHANNEL_ALERTS,
    ) {
        if (!canPost(context)) return
        ensureChannels(context)
        val intent = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent(context, context.javaClass)).apply {
            deepLink?.let {
                action = Intent.ACTION_VIEW
                data = Uri.parse(it)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setColor(ContextCompat.getColor(context, android.R.color.holo_blue_light))
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setGroup(GROUP)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pending)
            .build()
        @Suppress("MissingPermission") NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun showTest(context: Context) {
        post(
            context = context,
            title = "SkyTube notifications are working",
            message = "Custom alerts, new videos and download updates will appear here.",
            id = TEST_ID,
        )
    }

    fun canPost(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED)
}
