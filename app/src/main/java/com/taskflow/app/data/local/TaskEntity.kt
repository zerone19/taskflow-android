package com.taskflow.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.Task

/**
 * Room entity untuk Task.
 * Field sesuai DATA_MODEL.md: id, title, description, priority, completed, createdAt, updatedAt.
 */
@Entity(tableName = "tasks")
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
    val expiresAt: Long? = null,  // epoch millis; null = tidak ada expiry
    val reminderSent: Boolean = false  // flag untuk reminder sudah dikirim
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
    tags = if (tags.isBlank()) emptyList() else tags.split(","),
    cancelled = cancelled,
    isEvent = isEvent,
    planDay = planDay,
    startAt = startAt,
    endAt = endAt,
    dueDay = dueDay,
    reminderAt = reminderAt,
    expiresAt = expiresAt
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
    expiresAt = expiresAt,
    reminderSent = false
)
