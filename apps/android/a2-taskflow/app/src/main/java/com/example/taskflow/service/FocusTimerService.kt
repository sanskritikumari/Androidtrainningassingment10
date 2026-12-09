package com.example.taskflow.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.example.taskflow.data.TaskRepository
import com.example.taskflow.util.Notifications
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * CONCEPT: Foreground Service (typed, Android 14 compliant) + Hilt field injection.
 *
 * COMBINATION in one component:
 *   user taps "Start focus" -> ForegroundService with an ongoing notification and a Stop action
 *   -> updates the shared FocusTimer StateFlow every second (the Compose banner re-renders)
 *   -> on completion marks the task DONE in Room through the repository
 *   -> posts a notification whose deep link opens that exact task
 */
@AndroidEntryPoint
class FocusTimerService : Service() {

    @Inject lateinit var focusTimer: FocusTimer
    @Inject lateinit var repository: TaskRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(
                taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L),
                title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                seconds = intent.getIntExtra(EXTRA_SECONDS, 60).coerceAtLeast(1)
            )
            ACTION_STOP -> {
                timerJob?.cancel()
                focusTimer.update(FocusState.Idle)
                shutDown()
            }
        }
        return START_NOT_STICKY
    }

    private fun start(taskId: Long, title: String, seconds: Int) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(title, seconds, seconds), type)

        timerJob?.cancel()
        timerJob = scope.launch {
            for (remaining in seconds downTo 1) {
                focusTimer.update(FocusState.Running(taskId, title, remaining, seconds))
                updateNotification(title, remaining, seconds)
                delay(1_000)
            }
            repository.markDone(taskId)                       // Service -> Room
            focusTimer.update(FocusState.Finished(taskId, title))
            Notifications.show(
                this@FocusTimerService, 3_000 + taskId.toInt(), Notifications.CHANNEL_SYNC,
                "Focus session complete", "\"$title\" was marked as done",
                Notifications.taskPendingIntent(this@FocusTimerService, taskId)   // deep link
            )
            shutDown()
        }
    }

    private fun buildNotification(title: String, remaining: Int, total: Int): Notification {
        val stop = PendingIntent.getService(
            this, 1, stopIntent(this), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, Notifications.CHANNEL_FOCUS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Focusing: $title")
            .setContentText("%d:%02d left".format(remaining / 60, remaining % 60))
            .setProgress(total, total - remaining, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(Notifications.appPendingIntent(this))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stop)
            .build()
    }

    @SuppressLint("MissingPermission") // guarded by canPost()
    private fun updateNotification(title: String, remaining: Int, total: Int) {
        if (Notifications.canPost(this)) {
            NotificationManagerCompat.from(this)
                .notify(NOTIFICATION_ID, buildNotification(title, remaining, total))
        }
    }

    private fun shutDown() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (focusTimer.state.value is FocusState.Running) focusTimer.update(FocusState.Idle)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 42
        private const val ACTION_START = "com.example.taskflow.focus.START"
        private const val ACTION_STOP = "com.example.taskflow.focus.STOP"
        private const val EXTRA_TASK_ID = "task_id"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_SECONDS = "seconds"

        fun startIntent(context: Context, taskId: Long, title: String, seconds: Int) =
            Intent(context, FocusTimerService::class.java).setAction(ACTION_START)
                .putExtra(EXTRA_TASK_ID, taskId)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_SECONDS, seconds)

        fun stopIntent(context: Context) =
            Intent(context, FocusTimerService::class.java).setAction(ACTION_STOP)
    }
}
