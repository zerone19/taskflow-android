package com.taskflow.app.ui.activity

import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.DefaultTaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActivityViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var dao: FakeTaskDao
    private lateinit var repository: DefaultTaskRepository

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        dao = FakeTaskDao()
        repository = DefaultTaskRepository(dao)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `task without due date is ongoing and counted in chart`() = runTest(dispatcher) {
        dao.insertTaskSync(Task(title = "No due date"))

        val vm = ActivityViewModel(repository)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.activities.size)
        assertEquals(TaskStatus.ONGOING, state.activities.first().status)
        assertEquals(1, state.statusCounts[TaskStatus.ONGOING])
        assertEquals(false, state.isLoading)
    }

    @Test
    fun `completed task is done in both list and chart`() = runTest(dispatcher) {
        dao.insertTaskSync(Task(title = "Finished", completed = true))

        val vm = ActivityViewModel(repository)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(TaskStatus.DONE, state.activities.first().status)
        assertEquals(1, state.statusCounts[TaskStatus.DONE])
    }

    @Test
    fun `loadActivities picks up tasks added after first load`() = runTest(dispatcher) {
        val vm = ActivityViewModel(repository)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.activities.size)

        dao.insertTaskSync(Task(title = "Added later"))
        vm.loadActivities()
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.activities.size)
        assertEquals("Added later", vm.uiState.value.activities.first().task.title)
    }
}
