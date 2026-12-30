package com.taskflow.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.ReminderType
import com.taskflow.app.data.model.Task

/**
 * Room entity untuk Task.
 * Field sesuai DATA_MODEL.md: id, title, description, priority, completed, createdAt, updatedAt.
 */
@Entity(tableName = "tasks", indices = [Index("planId")])
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val priority: String = "MEDIUM",  // disimpan sebagai String, di-mapping ke enum
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,  // epoch millis; null = tidak ada deadline
    val tags: String = "",       // comma-separated; "" = tidak ada tag
    val cancelled: Boolean = false,
    val isEvent: Boolean = false,
    val planDay: String? = null,
    val startAt: Long? = null,
    val endAt: Long? = null,
    val dueDay: String? = null,
    val reminderAt: Long? = null,
    val reminderType: String = ReminderType.NOTIFICATION.name,
    val expiresAt: Long? = null,  // epoch millis; null = tidak ada expiry
    val reminderSent: Boolean = false,  // flag untuk reminder sudah dikirim
    val planId: Long? = null,
    val sectionId: Long? = null,
    val assignee: String? = null
)

// === Mappers ===

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    title = title,
    description = description,
    priority = Priority.valueOf(priority),
    completed = completed,
    createdAt = createdAt,
    updatedAt = updatedAt,
    dueDate = dueDate,
    tags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    cancelled = cancelled,
    isEvent = isEvent,
    planDay = planDay,
    startAt = startAt,
    endAt = endAt,
    dueDay = dueDay,
    reminderAt = reminderAt,
    reminderType = ReminderType.entries.find { it.name == reminderType } ?: ReminderType.NOTIFICATION,
    expiresAt = expiresAt,
    planId = planId,
    sectionId = sectionId,
    assignee = assignee?.takeIf { it.isNotBlank() }
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    description = description,
    priority = priority.name,
    completed = completed,
    createdAt = createdAt,
    updatedAt = updatedAt,
    dueDate = dueDate,
    tags = tags.joinToString(","),
    cancelled = cancelled,
    isEvent = isEvent,
    planDay = planDay,
    startAt = startAt,
    endAt = endAt,
    dueDay = dueDay,
    reminderAt = reminderAt,
    reminderType = reminderType.name,
    expiresAt = expiresAt,
    reminderSent = false,
    planId = planId,
    sectionId = sectionId,
    assignee = assignee?.trim()?.takeIf { it.isNotEmpty() }
)
