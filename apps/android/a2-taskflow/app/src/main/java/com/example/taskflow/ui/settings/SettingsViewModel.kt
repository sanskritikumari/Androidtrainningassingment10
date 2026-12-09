package com.example.taskflow.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import com.example.taskflow.data.SettingsRepository
import com.example.taskflow.data.ThemeMode
import com.example.taskflow.data.UserSettings
import com.example.taskflow.work.SyncScheduler
import com.example.taskflow.work.SyncWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * COMBINATION: DataStore settings + WorkManager.
 * Turning "Auto-sync" on persists the choice AND schedules periodic work;
 * the sync status line observes WorkManager's live WorkInfo.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val syncScheduler: SyncScheduler
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val syncStatus: StateFlow<String> = syncScheduler.observeSyncNow()
        .map { info ->
            when (info?.state) {
                null -> "Not run yet"
                WorkInfo.State.ENQUEUED -> "Waiting for a network connection…"
                WorkInfo.State.RUNNING -> "Syncing…"
                WorkInfo.State.SUCCEEDED ->
                    "Last sync: ${info.outputData.getInt(SyncWorker.KEY_ADDED, 0)} new task(s)"
                WorkInfo.State.FAILED -> "Last sync failed"
                WorkInfo.State.BLOCKED -> "Blocked"
                WorkInfo.State.CANCELLED -> "Cancelled"
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Not run yet")

    fun saveName(name: String) = viewModelScope.launch { settingsRepository.setUserName(name.trim()) }
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setDynamicColor(on: Boolean) = viewModelScope.launch { settingsRepository.setDynamicColor(on) }

    fun setAutoSync(on: Boolean) = viewModelScope.launch {
        settingsRepository.setAutoSync(on)
        if (on) syncScheduler.schedulePeriodic() else syncScheduler.cancelPeriodic()
    }

    fun syncNow() = syncScheduler.syncNow()
}
