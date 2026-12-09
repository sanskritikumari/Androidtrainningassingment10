package com.example.conceptsdemo.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.example.conceptsdemo.data.TaskRepository
import com.example.conceptsdemo.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * CONCEPT: Started Service.
 *
 * COMBINATION in one component:
 *   Service  -> reads Room (Repository) with coroutines
 *            -> posts a Notification
 *            -> sends a custom Broadcast that MainActivity's BroadcastReceiver catches
 *            -> stops itself
 */
class SyncService : Service() {

    companion object {
        const val ACTION_SYNC_COMPLETE = "com.example.conceptsdemo.SYNC_COMPLETE"
        const val EXTRA_PENDING = "extra_pending"
        private const val TAG = "SyncService"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand startId=$startId")

        scope.launch {
            delay(2_000) // pretend we are talking to a server
            val pending = TaskRepository(applicationContext).pendingCount()

            NotificationHelper.show(
                this@SyncService, 1001,
                "Sync complete", "$pending task(s) still pending"
            )

            // Custom broadcast, restricted to our own package (not visible to other apps)
            sendBroadcast(
                Intent(ACTION_SYNC_COMPLETE)
                    .setPackage(packageName)
                    .putExtra(EXTRA_PENDING, pending)
            )
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null // not a bound service

    override fun onDestroy() {
        Log.d(TAG, "onDestroy")
        scope.cancel()
        super.onDestroy()
    }
}
