package com.taskflow.app.di

import android.content.Context
import com.taskflow.app.data.local.TaskDatabase
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.data.repository.SubtaskRepository
import com.taskflow.app.data.repository.TaskRepository

interface AppContainer {
    val taskRepository: TaskRepository
    val subtaskRepository: SubtaskRepository
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val database = TaskDatabase.getDatabase(context)
    override val taskRepository: TaskRepository = DefaultTaskRepository(database.taskDao())
    override val subtaskRepository: SubtaskRepository = DefaultSubtaskRepository(database.subtaskDao())
}
