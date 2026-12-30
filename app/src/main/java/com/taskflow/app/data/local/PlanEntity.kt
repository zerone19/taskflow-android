package com.taskflow.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.PlanStatus

@Entity(tableName = "plans")
data class PlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val kind: String = PlanKind.PERSONAL.name,
    val icon: String = "flag",
    val colorHex: Long = 0xFF6735E8L,
    val startDay: String? = null,
    val targetDay: String? = null,
    val notes: String = "",
    val status: String = PlanStatus.ACTIVE.name,
    val members: String = "",
    val roomCode: String? = null,
    val ownerAccountId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "plan_sections",
    foreignKeys = [
        ForeignKey(
            entity = PlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("planId")]
)
data class PlanSectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val planId: Long,
    val name: String,
    val position: Int = 0
)

fun PlanEntity.toDomain(): Plan = Plan(
    id = id,
    name = name,
    description = description,
    kind = runCatching { PlanKind.valueOf(kind) }.getOrDefault(PlanKind.PERSONAL),
    icon = icon.ifBlank { "flag" },
    colorHex = colorHex,
    startDay = startDay?.takeIf { it.isNotBlank() },
    targetDay = targetDay?.takeIf { it.isNotBlank() },
    notes = notes,
    status = runCatching { PlanStatus.valueOf(status) }.getOrDefault(PlanStatus.ACTIVE),
    members = members.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() },
    roomCode = roomCode?.takeIf { it.isNotBlank() },
    ownerAccountId = ownerAccountId?.takeIf { it.isNotBlank() },
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Plan.toEntity(): PlanEntity = PlanEntity(
    id = id,
    name = name,
    description = description,
    kind = kind.name,
    icon = icon.ifBlank { "flag" },
    colorHex = colorHex,
    startDay = startDay?.takeIf { it.isNotBlank() },
    targetDay = targetDay?.takeIf { it.isNotBlank() },
    notes = notes,
    status = status.name,
    members = members.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.joinToString("\n"),
    roomCode = roomCode?.trim()?.takeIf { it.isNotEmpty() },
    ownerAccountId = ownerAccountId?.trim()?.takeIf { it.isNotEmpty() },
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PlanSectionEntity.toDomain(): PlanSection = PlanSection(
    id = id,
    planId = planId,
    name = name,
    position = position
)

fun PlanSection.toEntity(): PlanSectionEntity = PlanSectionEntity(
    id = id,
    planId = planId,
    name = name,
    position = position
)
