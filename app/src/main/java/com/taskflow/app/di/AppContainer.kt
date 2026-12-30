package com.taskflow.app.di

import android.content.Context
import com.taskflow.app.data.local.TaskDatabase
import com.taskflow.app.data.repository.DefaultPlanRepository
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.data.repository.PlanRepository
import com.taskflow.app.data.repository.SubtaskRepository
import com.taskflow.app.data.repository.TaskRepository
import com.taskflow.app.data.room.CloudflareRoomSyncTransport
import com.taskflow.app.data.room.RoomSyncTransport

interface AppContainer {
    val taskRepository: TaskRepository
    val subtaskRepository: SubtaskRepository
    val planRepository: PlanRepository
    fun createRoomSyncTransport(baseUrlProvider: () -> String): RoomSyncTransport
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val database = TaskDatabase.getDatabase(context)
    override val taskRepository: TaskRepository = DefaultTaskRepository(database.taskDao())
    override val subtaskRepository: SubtaskRepository = DefaultSubtaskRepository(database.subtaskDao())
    override val planRepository: PlanRepository = DefaultPlanRepository(
        database.planDao(),
        database.roomMessageDao()
    )
    override fun createRoomSyncTransport(baseUrlProvider: () -> String): RoomSyncTransport =
        CloudflareRoomSyncTransport(planRepository, baseUrlProvider)
}
