package com.example.taskflow.ui.tasks

import com.example.taskflow.data.local.Task
import com.example.taskflow.data.local.TaskFilter
import com.example.taskflow.service.FocusState
import com.example.taskflow.service.FocusTimer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * CONCEPT: Unit testing a ViewModel with fakes, a test Main dispatcher and virtual time
 * (the 300 ms search debounce finishes instantly with advanceUntilIdle()).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private lateinit var repo: FakeTaskRepository
    private lateinit var network: FakeNetworkMonitor
    private lateinit var focusTimer: FocusTimer
    private lateinit var vm: TasksViewModel

    @Before fun setUp() {
        repo = FakeTaskRepository().apply {
            tasks.value = listOf(
                Task(id = 1, title = "Buy milk", isDone = false),
                Task(id = 2, title = "Write report", description = "Android 2.0", isDone = true),
                Task(id = 3, title = "Call mom", isDone = false)
            )
        }
        network = FakeNetworkMonitor()
        focusTimer = FocusTimer()
        vm = TasksViewModel(repo, network, focusTimer)
    }

    @Test fun initialState_showsAllTasksAndPendingCount() = runTest {
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.tasks.size)
        assertEquals(2, vm.uiState.value.pendingCount)
    }

    @Test fun filterPending_hidesDoneTasks() = runTest {
        backgroundScope.launch { vm.uiState.collect {} }
        vm.onFilterChange(TaskFilter.PENDING)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.tasks.none { it.isDone })
        assertEquals(2, vm.uiState.value.tasks.size)
    }

    @Test fun search_isDebouncedAndMatchesDescription() = runTest {
        backgroundScope.launch { vm.uiState.collect {} }
        vm.onQueryChange("android")
        advanceUntilIdle()
        assertEquals(listOf(2L), vm.uiState.value.tasks.map { it.id })
    }

    @Test fun deleteThenUndo_restoresTask() = runTest {
        backgroundScope.launch { vm.uiState.collect {} }
        val task = repo.tasks.value.first()
        vm.delete(task)
        advanceUntilIdle()
        val event = vm.events.first()
        assertEquals(task, event.undo)
        assertEquals(2, vm.uiState.value.tasks.size)

        vm.undoDelete(task)
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.tasks.size)
    }

    @Test fun importSuccess_sendsMessage() = runTest {
        repo.importResult = Result.success(4)
        vm.importFromCloud()
        advanceUntilIdle()
        assertEquals("Imported 4 task(s)", vm.events.first().message)
    }

    @Test fun offlineAndFocusState_flowIntoUiState() = runTest {
        backgroundScope.launch { vm.uiState.collect {} }
        network.online.value = false
        focusTimer.update(FocusState.Running(1, "Buy milk", 20, 30))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isOnline)
        assertTrue(vm.uiState.value.focus is FocusState.Running)
    }
}
