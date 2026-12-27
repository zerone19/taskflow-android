package com.taskflow.app.data.repository

import com.taskflow.app.data.model.Task
import kotlinx.coroutines.flow.Flow

class TaskDeletion(val task: Task, val restore: suspend () -> Unit)

/**
 * Repository abstraction untuk Task data.
 * Hanya sumber lokal (Room) — tidak ada backend (sesuai API_CONTRACT.md).
 */
interface TaskRepository {
    fun getAllTasks(): Flow<List<Task>>
    fun searchTasks(query: String): Flow<List<Task>>
    suspend fun getTaskById(id: Long): Task?
    suspend fun insertTask(task: Task): Long
    fun observeTask(id: Long): Flow<Task?>
    suspend fun toggleComplete(id: Long)
    suspend fun updateTask(task: Task): Boolean
    suspend fun deleteForUndo(id: Long): TaskDeletion?
    suspend fun deleteTask(task: Task)
    suspend fun deleteExpiredTasks(now: Long)
    suspend fun getTasksDueNow(now: Long): List<Task>
}
