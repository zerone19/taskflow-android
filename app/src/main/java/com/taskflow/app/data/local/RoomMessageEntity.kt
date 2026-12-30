package com.taskflow.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.RoomMessageKind
import com.taskflow.app.data.model.RoomSyncState

@Entity(
    tableName = "room_messages",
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
data class RoomMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val planId: Long,
    val senderAccountId: String,
    val senderName: String,
    val body: String,
    val kind: String = RoomMessageKind.CHAT.name,
    val syncState: String = RoomSyncState.LOCAL_ONLY.name,
    val createdAt: Long = System.currentTimeMillis()
)

fun RoomMessageEntity.toDomain(): RoomMessage = RoomMessage(
    id = id,
    planId = planId,
    senderAccountId = senderAccountId,
    senderName = senderName,
    body = body,
    kind = runCatching { RoomMessageKind.valueOf(kind) }.getOrDefault(RoomMessageKind.CHAT),
    syncState = runCatching { RoomSyncState.valueOf(syncState) }.getOrDefault(RoomSyncState.LOCAL_ONLY),
    createdAt = createdAt
)

fun RoomMessage.toEntity(): RoomMessageEntity = RoomMessageEntity(
    id = id,
    planId = planId,
    senderAccountId = senderAccountId,
    senderName = senderName,
    body = body,
    kind = kind.name,
    syncState = syncState.name,
    createdAt = createdAt
)
