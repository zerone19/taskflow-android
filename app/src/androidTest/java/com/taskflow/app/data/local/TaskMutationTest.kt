package com.taskflow.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskMutationTest {
    @Test
    fun staleWorkerCannotMarkNewDeadlineAndCleanupKeepsCompletedTasks() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val dao = database.taskDao()
            val task = TaskEntity(id = 1, title = "Due", reminderAt = 5, expiresAt = 10)
            dao.insertTask(task)
            dao.insertTask(task.copy(id = 2, completed = true))
            dao.markReminderSent(1, 4)
            assertEquals(false, dao.getTaskById(1)?.reminderSent)
            dao.markReminderSent(1, 5)
            assertEquals(true, dao.getTaskById(1)?.reminderSent)
            dao.deleteExpiredTasks(10)
            assertEquals(task.copy(reminderSent = true), dao.getTaskById(1))
            assertEquals(true, dao.getTaskById(2)?.completed)
        } finally {
            database.close()
        }
    }

    @Test
    fun toggleAndUndoPreserveTaskAndChildren() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val dao = database.taskDao()
            val task = TaskEntity(id = 7, title = "Edited", reminderSent = true, expiresAt = 1234)
            val child = SubtaskEntity(9, task.id, "Child", true)
            dao.insertTask(task)
            dao.insertChildren(listOf(child))
            dao.toggleComplete(task.id, 42)
            val expected = task.copy(completed = true, updatedAt = 42)
            assertEquals(expected, dao.getTaskById(task.id))
            val snapshot = checkNotNull(dao.deleteWithSnapshot(task.id))
            assertEquals(0, dao.updateTask(task))
            assertEquals(emptyList<SubtaskEntity>(), dao.childrenOf(task.id))
            dao.restore(snapshot)
            assertEquals(expected, dao.getTaskById(task.id))
            assertEquals(listOf(child), dao.childrenOf(task.id))
        } finally {
            database.close()
        }
    }
}
