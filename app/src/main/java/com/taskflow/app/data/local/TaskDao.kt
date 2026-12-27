package com.taskflow.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class TaskSnapshot(val task: TaskEntity, val children: List<SubtaskEntity>)

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchTasks(query: String): Flow<List<TaskEntity>>

    suspend fun deleteExpiredTasks(now: Long) = Unit

    @Query("SELECT * FROM tasks WHERE reminderAt IS NOT NULL AND reminderAt <= :now AND completed = 0 AND cancelled = 0 AND reminderSent = 0 ORDER BY reminderAt ASC")
    fun getTasksDueNow(now: Long): Flow<List<TaskEntity>>

    @Query("UPDATE tasks SET reminderSent = 1 WHERE id = :id AND reminderAt = :dueDate AND completed = 0 AND cancelled = 0")
    suspend fun markReminderSent(id: Long, dueDate: Long)

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeTask(id: Long): Flow<TaskEntity?>

    @Query("UPDATE tasks SET completed = NOT completed, updatedAt = :now WHERE id = :id AND cancelled = 0")
    suspend fun toggleComplete(id: Long, now: Long)

    @Insert
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity): Int

    @Transaction
    suspend fun updatePreservingReminder(task: TaskEntity): Int {
        val current = getTaskById(task.id) ?: return 0
        return updateTask(task.copy(
            reminderSent = current.reminderSent && current.reminderAt == task.reminderAt
        ))
    }

    @Query("SELECT * FROM subtasks WHERE taskId = :id ORDER BY id")
    suspend fun childrenOf(id: Long): List<SubtaskEntity>

    @Insert
    suspend fun insertChildren(children: List<SubtaskEntity>)

    @Transaction
    suspend fun deleteWithSnapshot(id: Long): TaskSnapshot? {
        val task = getTaskById(id) ?: return null
        val snapshot = TaskSnapshot(task, childrenOf(id))
        deleteTask(task)
        return snapshot
    }

    @Transaction
    suspend fun restore(snapshot: TaskSnapshot) {
        insertTask(snapshot.task)
        insertChildren(snapshot.children)
    }

    @Delete
    suspend fun deleteTask(task: TaskEntity)
}