package com.example.taskflow.ui.tasks

import com.example.taskflow.data.NetworkMonitor
import com.example.taskflow.data.TaskRepository
import com.example.taskflow.data.local.Task
import com.example.taskflow.data.local.TaskFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** In-memory TaskRepository: possible only because the ViewModel depends on the interface. */
class FakeTaskRepository : TaskRepository {
    val tasks = MutableStateFlow<List<Task>>(emptyList())
    var importResult: Result<Int> = Result.success(0)
    private var nextId = 1L

    override fun observeTasks(query: String, filter: TaskFilter): Flow<List<Task>> =
        tasks.map { list ->
            list.filter { t ->
                (t.title.contains(query, true) || t.description.contains(query, true)) &&
                    when (filter) {
                        TaskFilter.ALL -> true
                        TaskFilter.PENDING -> !t.isDone
                        TaskFilter.DONE -> t.isDone
                    }
            }
        }

    override fun observeTask(id: Long) = tasks.map { l -> l.firstOrNull { it.id == id } }
    override fun observePendingCount() = tasks.map { l -> l.count { !it.isDone } }
    override suspend fun getTask(id: Long) = tasks.value.firstOrNull { it.id == id }
    override suspend fun pendingCount() = tasks.value.count { !it.isDone }

    override suspend fun save(task: Task): Long {
        val t = if (task.id == 0L) task.copy(id = nextId++) else task
        tasks.update { l -> l.filterNot { it.id == t.id } + t }
        return t.id
    }

    override suspend fun toggleDone(task: Task) { save(task.copy(isDone = !task.isDone)) }
    override suspend fun markDone(id: Long) { getTask(id)?.let { save(it.copy(isDone = true)) } }
    override suspend fun delete(task: Task) = tasks.update { l -> l.filterNot { it.id == task.id } }
    override suspend fun restore(task: Task) { save(task) }
    override suspend fun importFromNetwork(limit: Int) = importResult
}

class FakeNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    val online = MutableStateFlow(online)
    override val isOnline: Flow<Boolean> = this.online
}

/** Replaces Dispatchers.Main (Android's main thread) with a test dispatcher. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
