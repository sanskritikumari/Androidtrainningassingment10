package com.example.taskflow.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.taskflow.MainActivity

/**
 * Notification channels + helpers shared by the SyncWorker and the FocusTimerService.
 * COMBINATION: notifications open the app through a DEEP LINK straight to one task.
 */
object Notifications {
    const val CHANNEL_SYNC = "sync"
    const val CHANNEL_FOCUS = "focus"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_SYNC, "Cloud sync", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Results of background sync" },
                NotificationChannel(CHANNEL_FOCUS, "Focus timer", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Running focus session" }
            )
        )
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun deepLinkUri(taskId: Long): Uri = Uri.parse("taskflow://task/$taskId")

    /** Opens MainActivity with taskflow://task/{id}; Navigation Compose routes it to the task. */
    fun taskPendingIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, deepLinkUri(taskId), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(
            context, taskId.toInt(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    fun appPendingIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    @SuppressLint("MissingPermission") // guarded by canPost()
    fun show(
        context: Context, id: Int, channel: String,
        title: String, text: String, contentIntent: PendingIntent
    ) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }
}
