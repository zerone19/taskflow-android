package com.taskflow.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

enum class TaskFilter {
    ALL, PENDING, HIGH_PRIORITY, COMPLETED;

    val label: String
        get() = when (this) {
            TaskFilter.ALL -> "All"
            TaskFilter.PENDING -> "Pending"
            TaskFilter.HIGH_PRIORITY -> "High Priority"
            TaskFilter.COMPLETED -> "Completed"
        }
}

enum class TaskSort {
    NEWEST, OLDEST, PRIORITY_HIGH_FIRST, DUE_DATE;

    val label: String
        get() = when (this) {
            TaskSort.NEWEST -> "Newest"
            TaskSort.OLDEST -> "Oldest"
            TaskSort.PRIORITY_HIGH_FIRST -> "Priority"
            TaskSort.DUE_DATE -> "Due Date"
        }
}

data class MomentumSummary(
    val total: Int = 0,
    val completed: Int = 0,
    val remaining: Int = 0
) {
    val progressPercent: Int
        get() = if (total == 0) 0 else (completed * 100 / total)
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Success(
        val tasks: List<Task> = emptyList(),
        val filter: TaskFilter = TaskFilter.ALL,
        val searchQuery: String = "",
        val sort: TaskSort = TaskSort.NEWEST,
        val momentum: MomentumSummary = MomentumSummary()
    ) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

class HomeViewModel(
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var allTasks: List<Task> = emptyList()

    @Volatile
    private var isObserving = false

    private var filter = TaskFilter.ALL
    private var query = ""
    private var sort = TaskSort.NEWEST

    private fun loadTasks() {
        viewModelScope.launch {
            taskRepository.getAllTasks()
                .catch { e ->
                    _uiState.value = HomeUiState.Error(e.message ?: "Unknown error")
                }
                .collect { tasks ->
                    allTasks = tasks
                    refreshList()
                }
        }
    }

    /**
     * Mulai observe tasks dari repository.
     * Idempotent — pemanggilan berulang (misalnya akibat recomposition Compose)
     * tidak akan membuat collector Flow tambahan.
     */
    fun startObserving() {
        if (isObserving) return
        isObserving = true
        loadTasks()
    }

    fun setFilter(filter: TaskFilter) {
        this.filter = filter
        refreshList()
    }

    fun setSearchQuery(query: String) {
        this.query = query
        refreshList()
    }

    fun setSort(sort: TaskSort) {
        this.sort = sort
        refreshList()
    }

    private fun refreshList() {
        _uiState.value = if (allTasks.isEmpty()) {
            HomeUiState.Empty
        } else {
            val filtered = applyFilter(allTasks, filter)
            val matches = if (query.isBlank()) filtered else applySearch(filtered, query)
            HomeUiState.Success(
                tasks = applySort(matches, sort),
                filter = filter,
                searchQuery = query,
                sort = sort,
                momentum = computeMomentum(allTasks)
            )
        }
    }

    fun toggleComplete(task: Task) {
        viewModelScope.launch {
            try {
                taskRepository.toggleComplete(task.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error("Gagal memperbarui status tugas.")
            }
        }
    }

    private fun computeMomentum(tasks: List<Task>): MomentumSummary {
        val total = tasks.size
        val completed = tasks.count { it.completed }
        return MomentumSummary(total = total, completed = completed, remaining = total - completed)
    }

    private fun applyFilter(tasks: List<Task>, filter: TaskFilter): List<Task> {
        return when (filter) {
            TaskFilter.ALL -> tasks
            TaskFilter.PENDING -> tasks.filter { !it.completed }
            TaskFilter.HIGH_PRIORITY -> tasks.filter { it.priority == Priority.HIGH }
            TaskFilter.COMPLETED -> tasks.filter { it.completed }
        }
    }

    private fun applySearch(tasks: List<Task>, query: String): List<Task> {
        return tasks.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }
    }

    private fun applySort(tasks: List<Task>, sort: TaskSort): List<Task> {
        return when (sort) {
            TaskSort.NEWEST -> tasks.sortedByDescending { it.createdAt }
            TaskSort.OLDEST -> tasks.sortedBy { it.createdAt }
            TaskSort.PRIORITY_HIGH_FIRST -> tasks.sortedByDescending {
                when (it.priority) {
                    Priority.HIGH -> 3
                    Priority.MEDIUM -> 2
                    Priority.LOW -> 1
                }
            }
            TaskSort.DUE_DATE -> tasks.sortedWith(
                compareBy(nullsFirst()) { it.dueDate }
            )
        }
    }
}
