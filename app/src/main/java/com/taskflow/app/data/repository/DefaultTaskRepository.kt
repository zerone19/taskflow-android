package com.taskflow.app.data.repository

import com.taskflow.app.data.local.TaskDao
import com.taskflow.app.data.local.toDomain
import com.taskflow.app.data.local.toEntity
import com.taskflow.app.data.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Implementasi TaskRepository menggunakan Room DAO.
 * Mapping Entity ↔ Domain dilakukan di sini.
 */
class DefaultTaskRepository(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun getAllTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun searchTasks(query: String): Flow<List<Task>> {
        return taskDao.searchTasks(query).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getTaskById(id: Long): Task? {
        return taskDao.getTaskById(id)?.toDomain()
    }

    override suspend fun insertTask(task: Task): Long {
        return taskDao.insertTask(task.toEntity())
    }

    override fun observeTask(id: Long): Flow<Task?> =
        taskDao.observeTask(id).map { it?.toDomain() }

    override suspend fun toggleComplete(id: Long) {
        taskDao.toggleComplete(id, System.currentTimeMillis())
    }

    override suspend fun updateTask(task: Task): Boolean =
        taskDao.updatePreservingReminder(task.toEntity()) == 1

    override suspend fun deleteForUndo(id: Long): TaskDeletion? {
        val snapshot = taskDao.deleteWithSnapshot(id) ?: return null
        return TaskDeletion(snapshot.task.toDomain()) { taskDao.restore(snapshot) }
    }

    override suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task.toEntity())
    }

    override suspend fun deleteExpiredTasks(now: Long) {
        taskDao.deleteExpiredTasks(now)
    }

    override suspend fun getTasksDueNow(now: Long): List<Task> {
        return taskDao.getTasksDueNow(now)
            .map { entities -> entities.map { it.toDomain() } }
            .first()
    }
}
