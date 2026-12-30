package com.taskflow.app.data.local.testing

import com.taskflow.app.data.local.SubtaskEntity
import com.taskflow.app.data.local.TaskDao
import com.taskflow.app.data.local.TaskEntity
import com.taskflow.app.data.local.toDomain
import com.taskflow.app.data.local.toEntity
import com.taskflow.app.data.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Fake TaskDao untuk unit test — in-memory, tidak perlu Room database.
 * Menyediakan helper sinkron untuk setup data di test (unit & androidTest).
 */
class FakeTaskDao : TaskDao {

    private val tasks = MutableStateFlow<List<TaskEntity>>(emptyList())
    private val children = mutableListOf<SubtaskEntity>()
    private var nextId = 1L

    override fun getAllTasks(): Flow<List<TaskEntity>> = tasks

    override fun searchTasks(query: String): Flow<List<TaskEntity>> {
        val filtered = tasks.value.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }
        return MutableStateFlow(filtered)
    }

    override suspend fun getTaskById(id: Long): TaskEntity? {
        return tasks.value.find { it.id == id }
    }

    override suspend fun insertTask(task: TaskEntity): Long {
        val id = task.id.takeIf { it != 0L } ?: nextId++
        check(tasks.value.none { it.id == id })
        nextId = maxOf(nextId, id + 1)
        val entity = task.copy(id = id)
        tasks.value = tasks.value + entity
        return id
    }

    override fun observeTask(id: Long) = tasks.map { list -> list.find { it.id == id } }

    override suspend fun toggleComplete(id: Long, now: Long) {
        val task = getTaskById(id) ?: return
        updateTask(task.copy(completed = !task.completed, updatedAt = now))
    }

    override suspend fun updateTask(task: TaskEntity): Int {
        if (getTaskById(task.id) == null) return 0
        tasks.value = tasks.value.map { if (it.id == task.id) task else it }
        return 1
    }

    override suspend fun childrenOf(id: Long) = children.filter { it.taskId == id }

    override suspend fun insertChildren(children: List<SubtaskEntity>) {
        this.children.addAll(children)
    }

    override suspend fun deleteTask(task: TaskEntity) {
        children.removeAll { it.taskId == task.id }
        tasks.value = tasks.value.filter { it.id != task.id }
    }

    override fun getTasksDueNow(now: Long): Flow<List<TaskEntity>> {
        return tasks.map { list ->
            list.filter {
                it.dueDate != null && it.dueDate <= now && !it.completed &&
                    !it.reminderSent && (it.expiresAt == null || it.expiresAt > now)
            }.sortedBy { it.dueDate }
        }
    }

    override suspend fun markReminderSent(id: Long, dueDate: Long) {
        val task = getTaskById(id) ?: return
        if (task.dueDate == dueDate) updateTask(task.copy(reminderSent = true))
    }

    /** Helper sinkron untuk setup test — insert langsung tanpa suspend. */
    fun insertTaskSync(task: Task): Long {
        val id = nextId++
        val entity = task.copy(id = id).toEntity()
        tasks.value = tasks.value + entity
        return id
    }

    /** Helper test — ambil semua task sebagai domain model. */
    fun getTasksSync(): List<Task> = tasks.value.map { it.toDomain() }

    /** Hapus semua task (reset antar test). */
    fun clear() {
        tasks.value = emptyList()
        children.clear()
        nextId = 1L
    }

    fun detachPlan(planId: Long) {
        tasks.value = tasks.value.map {
            if (it.planId == planId) it.copy(planId = null, sectionId = null, assignee = null) else it
        }
    }

    fun detachSection(sectionId: Long) {
        tasks.value = tasks.value.map {
            if (it.sectionId == sectionId) it.copy(sectionId = null) else it
        }
    }
}
