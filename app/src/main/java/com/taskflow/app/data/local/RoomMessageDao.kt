package com.taskflow.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoomMessageDao {

    @Query("SELECT * FROM room_messages WHERE planId = :planId ORDER BY createdAt ASC, id ASC")
    fun observeMessagesForPlan(planId: Long): Flow<List<RoomMessageEntity>>

    @Query("SELECT * FROM room_messages WHERE planId = :planId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessagesForPlanSync(planId: Long): List<RoomMessageEntity>

    @Insert
    suspend fun insertMessage(message: RoomMessageEntity): Long

    @androidx.room.Query("UPDATE room_messages SET syncState = :syncState WHERE id = :id")
    suspend fun updateMessageSyncState(id: Long, syncState: String)
}
