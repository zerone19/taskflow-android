package com.taskflow.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.taskflow.app.data.model.Subtask
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.SubtaskRepository
import com.taskflow.app.data.repository.TaskRepository
import com.taskflow.app.data.repository.TaskDeletion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

sealed interface TaskDetailUiState {
    data object Loading : TaskDetailUiState
    data class Success(val task: Task) : TaskDetailUiState
    data class Error(val message: String) : TaskDetailUiState
    data class Deleted(val deletion: TaskDeletion) : TaskDetailUiState
}

class TaskDetailViewModel(
    private val taskRepository: TaskRepository,
    private val subtaskRepository: SubtaskRepository,
    private val taskId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow<TaskDetailUiState>(TaskDetailUiState.Loading)
    val uiState: StateFlow<TaskDetailUiState> = _uiState.asStateFlow()

    private val _subtasks = MutableStateFlow<List<Subtask>>(emptyList())
    val subtasks: StateFlow<List<Subtask>> = _subtasks.asStateFlow()

    private val taskObserver = viewModelScope.launch {
        taskRepository.observeTask(taskId)
            .catch { _uiState.value = TaskDetailUiState.Error(it.message ?: "Unknown error") }
            .collect { task ->
                _uiState.value = if (task == null) TaskDetailUiState.Error("Task not found")
                    else TaskDetailUiState.Success(task)
            }
    }

    init {
        observeSubtasks()
    }

    private fun observeSubtasks() {
        viewModelScope.launch {
            subtaskRepository.getSubtasksForTask(taskId)
                .catch { _uiState.value = TaskDetailUiState.Error("Gagal memuat subtugas.") }
                .collect { _subtasks.value = it }
        }
    }

    private fun writeTask(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = TaskDetailUiState.Error("Gagal menyimpan perubahan tugas.")
            }
        }
    }

    fun toggleComplete() {
        if (_uiState.value !is TaskDetailUiState.Success) return
        writeTask { taskRepository.toggleComplete(taskId) }
    }

    fun addSubtask(title: String) {
        if (title.isBlank()) return
        writeTask {
            subtaskRepository.insertSubtask(Subtask(taskId = taskId, title = title))
        }
    }

    fun toggleSubtask(subtask: Subtask) {
        writeTask {
            subtaskRepository.updateSubtask(subtask.copy(completed = !subtask.completed))
        }
    }

    fun deleteTask() {
        if (_uiState.value !is TaskDetailUiState.Success) return
        taskObserver.cancel()
        _uiState.value = TaskDetailUiState.Loading
        viewModelScope.launch {
            try {
                val deletion = taskRepository.deleteForUndo(taskId)
                _uiState.value = if (deletion == null) TaskDetailUiState.Error("Task not found")
                    else TaskDetailUiState.Deleted(deletion)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = TaskDetailUiState.Error(e.message ?: "Failed to delete task")
            }
        }
    }
}

class TaskDetailViewModelFactory(
    private val taskRepository: TaskRepository,
    private val subtaskRepository: SubtaskRepository,
    private val taskId: Long
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskDetailViewModel::class.java)) {
            return TaskDetailViewModel(taskRepository, subtaskRepository, taskId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
