package com.taskflow.app.ui.activity

import androidx.lifecycle.ViewModel
import androidx.core.graphics.toColorInt
import com.taskflow.app.R
import androidx.lifecycle.viewModelScope
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class TaskStatus {
    ONGOING,
    WORK,
    PENDING,
    DONE,
    CANCELLED
}

data class ActivityUiState(
    val isLoading: Boolean = false,
    val statusCounts: Map<TaskStatus, Int> = emptyMap(),
    val activities: List<ActivityItem> = emptyList(),
    val error: String? = null
)

data class ActivityItem(
    val task: Task,
    val status: TaskStatus,
    val actionDate: Long = System.currentTimeMillis()
)

class ActivityViewModel(
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ActivityUiState>(ActivityUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            loadActivities()
        }
    }

    fun loadActivities() {
        viewModelScope.launch {
            try {
                _uiState.value = ActivityUiState(isLoading = true)
                val tasks = taskRepository.getAllTasks().first()

                val statusOf: (Task) -> TaskStatus = { task ->
                    when {
                        task.completed -> TaskStatus.DONE
                        task.expiresAt != null && task.expiresAt < System.currentTimeMillis() -> TaskStatus.CANCELLED
                        task.dueDate != null && task.dueDate < System.currentTimeMillis() -> TaskStatus.PENDING
                        else -> TaskStatus.ONGOING
                    }
                }

                val statusCounts = TaskStatus.values().associateWith { status ->
                    tasks.count { task -> statusOf(task) == status }
                }

                val activityList = tasks.map { task ->
                    ActivityItem(task = task, status = statusOf(task))
                }

                _uiState.value = ActivityUiState(
                    statusCounts = statusCounts,
                    activities = activityList,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = ActivityUiState(
                    error = e.message ?: "Unknown error",
                    isLoading = false
                )
            }
        }
    }

    fun getStatusLabel(status: TaskStatus): Int = when (status) {
        TaskStatus.ONGOING -> R.string.status_ongoing
        TaskStatus.WORK -> R.string.status_work
        TaskStatus.PENDING -> R.string.status_pending
        TaskStatus.DONE -> R.string.status_done
        TaskStatus.CANCELLED -> R.string.status_cancelled
    }

    fun getStatusColor(status: TaskStatus): Int {
        return when (status) {
            TaskStatus.ONGOING -> "#F59E0B".toColorInt()
            TaskStatus.WORK -> "#3B82F6".toColorInt()
            TaskStatus.PENDING -> "#6B7280".toColorInt()
            TaskStatus.DONE -> "#10B981".toColorInt()
            TaskStatus.CANCELLED -> "#EF4444".toColorInt()
        }
    }
}
