package com.example.conceptsdemo.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.conceptsdemo.data.TaskRepository
import com.example.conceptsdemo.util.NotificationHelper

/**
 * CONCEPT: WorkManager - guaranteed, deferrable background work that survives
 * the app being closed or the device rebooting.
 *
 * COMBINATION: Worker + Room + Notification.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pending = TaskRepository(applicationContext).pendingCount()
        if (pending > 0) {
            NotificationHelper.show(
                applicationContext, 2002,
                "Reminder", "You still have $pending task(s) to finish"
            )
        }
        return Result.success()
    }
}
