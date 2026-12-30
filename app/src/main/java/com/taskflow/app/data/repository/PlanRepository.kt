package com.taskflow.app.data.repository

import com.taskflow.app.data.local.PlanDao
import com.taskflow.app.data.local.RoomMessageDao
import com.taskflow.app.data.local.toDomain
import com.taskflow.app.data.local.toEntity
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.RoomMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

interface PlanRepository {
    fun getAllPlans(): Flow<List<Plan>>
    fun getAllSections(): Flow<List<PlanSection>>
    fun getSectionsForPlan(planId: Long): Flow<List<PlanSection>>
    suspend fun getPlanById(id: Long): Plan?
    suspend fun getPlanByRoomCode(roomCode: String): Plan?
    suspend fun insertPlan(plan: Plan): Long
    suspend fun updatePlan(plan: Plan): Boolean
    suspend fun deletePlanDetachingTasks(planId: Long)
    suspend fun insertSection(section: PlanSection): Long
    suspend fun updateSection(section: PlanSection)
    suspend fun deleteSectionDetachingTasks(sectionId: Long)
    fun observeRoomMessages(planId: Long): Flow<List<RoomMessage>>
    suspend fun getRoomMessagesSync(planId: Long): List<RoomMessage>
    suspend fun insertRoomMessage(message: RoomMessage): Long
    suspend fun updateRoomMessageSyncState(id: Long, syncState: com.taskflow.app.data.model.RoomSyncState)
}

class DefaultPlanRepository(
    private val planDao: PlanDao,
    private val roomMessageDao: RoomMessageDao
) : PlanRepository {

    override fun getAllPlans(): Flow<List<Plan>> =
        planDao.getAllPlans().map { rows -> rows.map { it.toDomain() } }

    override fun getAllSections(): Flow<List<PlanSection>> =
        planDao.getAllSections().map { rows -> rows.map { it.toDomain() } }

    override fun getSectionsForPlan(planId: Long): Flow<List<PlanSection>> =
        planDao.getSectionsForPlan(planId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getPlanById(id: Long): Plan? =
        planDao.getPlanById(id)?.toDomain()

    override suspend fun getPlanByRoomCode(roomCode: String): Plan? =
        planDao.getPlanByRoomCode(roomCode)?.toDomain()

    override suspend fun insertPlan(plan: Plan): Long =
        planDao.insertPlan(plan.toEntity())

    override suspend fun updatePlan(plan: Plan): Boolean =
        planDao.updatePlan(plan.toEntity()) == 1

    override suspend fun deletePlanDetachingTasks(planId: Long) {
        planDao.deletePlanDetachingTasks(planId)
    }

    override suspend fun insertSection(section: PlanSection): Long =
        planDao.insertSection(section.toEntity())

    override suspend fun updateSection(section: PlanSection) {
        planDao.updateSection(section.toEntity())
    }

    override suspend fun deleteSectionDetachingTasks(sectionId: Long) {
        planDao.deleteSectionDetachingTasks(sectionId)
    }

    override fun observeRoomMessages(planId: Long): Flow<List<RoomMessage>> =
        roomMessageDao.observeMessagesForPlan(planId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getRoomMessagesSync(planId: Long): List<RoomMessage> =
        roomMessageDao.getMessagesForPlanSync(planId).map { it.toDomain() }

    override suspend fun insertRoomMessage(message: RoomMessage): Long =
        roomMessageDao.insertMessage(message.toEntity())

    override suspend fun updateRoomMessageSyncState(id: Long, syncState: com.taskflow.app.data.model.RoomSyncState) {
        roomMessageDao.updateMessageSyncState(id, syncState.name)
    }
}

object EmptyPlanRepository : PlanRepository {
    override fun getAllPlans(): Flow<List<Plan>> = flowOf(emptyList())
    override fun getAllSections(): Flow<List<PlanSection>> = flowOf(emptyList())
    override fun getSectionsForPlan(planId: Long): Flow<List<PlanSection>> = flowOf(emptyList())
    override suspend fun getPlanById(id: Long): Plan? = null
    override suspend fun getPlanByRoomCode(roomCode: String): Plan? = null
    override suspend fun insertPlan(plan: Plan): Long = 0L
    override suspend fun updatePlan(plan: Plan): Boolean = false
    override suspend fun deletePlanDetachingTasks(planId: Long) = Unit
    override suspend fun insertSection(section: PlanSection): Long = 0L
    override suspend fun updateSection(section: PlanSection) = Unit
    override suspend fun deleteSectionDetachingTasks(sectionId: Long) = Unit
    override fun observeRoomMessages(planId: Long): Flow<List<RoomMessage>> = flowOf(emptyList())
    override suspend fun getRoomMessagesSync(planId: Long): List<RoomMessage> = emptyList()
    override suspend fun insertRoomMessage(message: RoomMessage): Long = 0L
    override suspend fun updateRoomMessageSyncState(id: Long, syncState: com.taskflow.app.data.model.RoomSyncState) = Unit
}
