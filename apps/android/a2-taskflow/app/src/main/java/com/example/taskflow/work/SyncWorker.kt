package com.example.taskflow.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.taskflow.data.TaskRepository
import com.example.taskflow.util.Notifications
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * CONCEPT: @HiltWorker - WorkManager worker that receives dependencies via Hilt
 * (assisted injection: WorkManager supplies context/params, Hilt supplies the repository).
 *
 * COMBINATION: WorkManager -> Repository -> Retrofit -> Room -> Notification.
 * Retries with exponential back-off when the network call fails.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: TaskRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        repository.importFromNetwork().fold(
            onSuccess = { added ->
                val pending = repository.pendingCount()
                Notifications.show(
                    applicationContext, 2_001, Notifications.CHANNEL_SYNC,
                    "Sync complete",
                    "$added new task(s) downloaded, $pending pending",
                    Notifications.appPendingIntent(applicationContext)
                )
                Result.success(workDataOf(KEY_ADDED to added))
            },
            onFailure = {
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        )

    companion object {
        const val KEY_ADDED = "added"
    }
}
