package com.taskflow.app.data.local.testing

import com.taskflow.app.data.local.PlanDao
import com.taskflow.app.data.local.PlanEntity
import com.taskflow.app.data.local.PlanSectionEntity
import com.taskflow.app.data.local.toDomain
import com.taskflow.app.data.local.toEntity
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanSection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakePlanDao(
    private val taskDao: FakeTaskDao? = null
) : PlanDao {

    private val plans = MutableStateFlow<List<PlanEntity>>(emptyList())
    private val sections = MutableStateFlow<List<PlanSectionEntity>>(emptyList())
    private var nextPlanId = 1L
    private var nextSectionId = 1L

    override fun getAllPlans(): Flow<List<PlanEntity>> = plans

    override suspend fun getPlanById(id: Long): PlanEntity? =
        plans.value.find { it.id == id }

    override suspend fun getPlanByRoomCode(roomCode: String): PlanEntity? =
        plans.value.find { it.roomCode == roomCode }

    override suspend fun insertPlan(plan: PlanEntity): Long {
        val id = plan.id.takeIf { it != 0L } ?: nextPlanId++
        nextPlanId = maxOf(nextPlanId, id + 1)
        plans.value = listOf(plan.copy(id = id)) + plans.value
        return id
    }

    override suspend fun updatePlan(plan: PlanEntity): Int {
        if (getPlanById(plan.id) == null) return 0
        plans.value = plans.value.map { if (it.id == plan.id) plan else it }
        return 1
    }

    override suspend fun deletePlanById(planId: Long) {
        plans.value = plans.value.filterNot { it.id == planId }
        sections.value = sections.value.filterNot { it.planId == planId }
    }

    override suspend fun detachTasksFromPlan(planId: Long) {
        taskDao?.detachPlan(planId)
    }

    override fun getAllSections(): Flow<List<PlanSectionEntity>> =
        sections.map { list -> list.sortedWith(compareBy({ it.planId }, { it.position }, { it.id })) }

    override fun getSectionsForPlan(planId: Long): Flow<List<PlanSectionEntity>> =
        sections.map { list ->
            list.filter { it.planId == planId }.sortedWith(compareBy({ it.position }, { it.id }))
        }

    override suspend fun getSectionsForPlanSync(planId: Long): List<PlanSectionEntity> =
        sections.value.filter { it.planId == planId }.sortedWith(compareBy({ it.position }, { it.id }))

    override suspend fun insertSection(section: PlanSectionEntity): Long {
        val id = section.id.takeIf { it != 0L } ?: nextSectionId++
        nextSectionId = maxOf(nextSectionId, id + 1)
        sections.value = sections.value + section.copy(id = id)
        return id
    }

    override suspend fun updateSection(section: PlanSectionEntity) {
        sections.value = sections.value.map { if (it.id == section.id) section else it }
    }

    override suspend fun detachTasksFromSection(sectionId: Long) {
        taskDao?.detachSection(sectionId)
    }

    override suspend fun deleteSectionById(sectionId: Long) {
        sections.value = sections.value.filterNot { it.id == sectionId }
    }

    fun insertPlanSync(plan: Plan): Long {
        val id = nextPlanId++
        plans.value = listOf(plan.copy(id = id).toEntity()) + plans.value
        return id
    }

    fun insertSectionSync(section: PlanSection): Long {
        val id = nextSectionId++
        sections.value = sections.value + section.copy(id = id).toEntity()
        return id
    }

    fun getPlansSync(): List<Plan> = plans.value.map { it.toDomain() }
}
