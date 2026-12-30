package com.taskflow.app.data.model

enum class RoomMessageKind {
    CHAT,
    SYSTEM
}

enum class RoomSyncState(val label: String) {
    LOCAL_ONLY("Tersimpan lokal"),
    PENDING_SYNC("Menunggu sinkronisasi"),
    SYNCED("Tersinkron")
}

data class RoomMessage(
    val id: Long = 0,
    val planId: Long,
    val senderAccountId: String,
    val senderName: String,
    val body: String,
    val kind: RoomMessageKind = RoomMessageKind.CHAT,
    val syncState: RoomSyncState = RoomSyncState.LOCAL_ONLY,
    val createdAt: Long = System.currentTimeMillis()
)
