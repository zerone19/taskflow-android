package com.taskflow.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanDao {

    @Query("SELECT * FROM plans ORDER BY updatedAt DESC, createdAt DESC")
    fun getAllPlans(): Flow<List<PlanEntity>>

    @Query("SELECT * FROM plans WHERE id = :id")
    suspend fun getPlanById(id: Long): PlanEntity?

    @Query("SELECT * FROM plans WHERE roomCode = :roomCode LIMIT 1")
    suspend fun getPlanByRoomCode(roomCode: String): PlanEntity?

    @Insert
    suspend fun insertPlan(plan: PlanEntity): Long

    @Update
    suspend fun updatePlan(plan: PlanEntity): Int

    @Query("DELETE FROM plans WHERE id = :planId")
    suspend fun deletePlanById(planId: Long)

    @Query("UPDATE tasks SET planId = NULL, sectionId = NULL, assignee = NULL WHERE planId = :planId")
    suspend fun detachTasksFromPlan(planId: Long)

    @Transaction
    suspend fun deletePlanDetachingTasks(planId: Long) {
        detachTasksFromPlan(planId)
        deletePlanById(planId)
    }

    @Query("SELECT * FROM plan_sections ORDER BY planId ASC, position ASC, id ASC")
    fun getAllSections(): Flow<List<PlanSectionEntity>>

    @Query("SELECT * FROM plan_sections WHERE planId = :planId ORDER BY position ASC, id ASC")
    fun getSectionsForPlan(planId: Long): Flow<List<PlanSectionEntity>>

    @Query("SELECT * FROM plan_sections WHERE planId = :planId ORDER BY position ASC, id ASC")
    suspend fun getSectionsForPlanSync(planId: Long): List<PlanSectionEntity>

    @Insert
    suspend fun insertSection(section: PlanSectionEntity): Long

    @Update
    suspend fun updateSection(section: PlanSectionEntity)

    @Query("UPDATE tasks SET sectionId = NULL WHERE sectionId = :sectionId")
    suspend fun detachTasksFromSection(sectionId: Long)

    @Query("DELETE FROM plan_sections WHERE id = :sectionId")
    suspend fun deleteSectionById(sectionId: Long)

    @Transaction
    suspend fun deleteSectionDetachingTasks(sectionId: Long) {
        detachTasksFromSection(sectionId)
        deleteSectionById(sectionId)
    }
}
