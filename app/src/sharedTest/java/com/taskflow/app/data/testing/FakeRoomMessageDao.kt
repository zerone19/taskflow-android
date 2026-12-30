package com.taskflow.app.data.local.testing

import com.taskflow.app.data.local.RoomMessageDao
import com.taskflow.app.data.local.RoomMessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeRoomMessageDao : RoomMessageDao {
    private val messages = MutableStateFlow<List<RoomMessageEntity>>(emptyList())
    private var nextId = 1L

    override fun observeMessagesForPlan(planId: Long): Flow<List<RoomMessageEntity>> =
        messages.map { list ->
            list.filter { it.planId == planId }.sortedWith(compareBy({ it.createdAt }, { it.id }))
        }

    override suspend fun getMessagesForPlanSync(planId: Long): List<RoomMessageEntity> =
        messages.value.filter { it.planId == planId }.sortedWith(compareBy({ it.createdAt }, { it.id }))

    override suspend fun insertMessage(message: RoomMessageEntity): Long {
        val id = message.id.takeIf { it != 0L } ?: nextId++
        nextId = maxOf(nextId, id + 1)
        messages.value = messages.value + message.copy(id = id)
        return id
    }

    override suspend fun updateMessageSyncState(id: Long, syncState: String) {
        messages.value = messages.value.map {
            if (it.id == id) it.copy(syncState = syncState) else it
        }
    }
}
