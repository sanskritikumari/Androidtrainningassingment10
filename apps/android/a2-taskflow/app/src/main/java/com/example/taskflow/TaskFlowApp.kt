package com.example.taskflow

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.taskflow.data.SettingsRepository
import com.example.taskflow.util.Notifications
import com.example.taskflow.work.SyncScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * CONCEPT: @HiltAndroidApp - the root of Hilt's dependency graph.
 * Also supplies WorkManager with the Hilt worker factory (Configuration.Provider),
 * creates notification channels, and restores the auto-sync schedule from DataStore.
 */
@HiltAndroidApp
class TaskFlowApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var syncScheduler: SyncScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()  // Hilt injects the fields above here
        Notifications.createChannels(this)
        appScope.launch {
            if (settingsRepository.settings.first().autoSync) syncScheduler.schedulePeriodic()
        }
    }
}
