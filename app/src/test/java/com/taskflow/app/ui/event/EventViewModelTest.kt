package com.taskflow.app.ui.event

import app.cash.turbine.test
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.DefaultTaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class EventViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: DefaultTaskRepository
    private lateinit var viewModel: EventViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = DefaultTaskRepository(FakeTaskDao())
        viewModel = EventViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Loading`() {
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `dayTasks are filtered by current day`() = runTest(testDispatcher) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 10)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val todayMillis = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_MONTH, 1)
        val tomorrowMillis = calendar.timeInMillis

        repository.insertTask(Task(title = "Today task", dueDate = todayMillis))
        repository.insertTask(Task(title = "Tomorrow task", dueDate = tomorrowMillis))
        repository.insertTask(Task(title = "No due date"))

        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(1, state.dayTasks.size)
        assertEquals("Today task", state.dayTasks[0].title)
    }

    @Test
    fun `empty state when no tasks due today`() = runTest(testDispatcher) {
        // No tasks inserted
        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertTrue(state.dayTasks.isEmpty())
    }

    @Test
    fun `tasks without dueDate are excluded`() = runTest(testDispatcher) {
        repository.insertTask(Task(title = "No due date", dueDate = null))

        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.dayTasks.isEmpty())
    }

    @Test
    fun `tasks are sorted by dueDate ascending`() = runTest(testDispatcher) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 10)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val time1 = calendar.timeInMillis
        calendar.add(Calendar.HOUR_OF_DAY, 2)
        val time2 = calendar.timeInMillis
        calendar.add(Calendar.HOUR_OF_DAY, 3)
        val time3 = calendar.timeInMillis

        // Insert in non-sorted order
        repository.insertTask(Task(title = "Task C", dueDate = time3))
        repository.insertTask(Task(title = "Task A", dueDate = time1))
        repository.insertTask(Task(title = "Task B", dueDate = time2))

        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.dayTasks.size)
        assertEquals("Task A", state.dayTasks[0].title)
        assertEquals("Task B", state.dayTasks[1].title)
        assertEquals("Task C", state.dayTasks[2].title)
    }

    @Test
    fun `dayTitle is populated after load`() = runTest(testDispatcher) {
        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.dayTitle.isNotBlank())
    }

    @Test
    fun `currentMonth and currentYear initialized to today`() {
        val calendar = Calendar.getInstance()
        assertEquals(calendar.get(Calendar.YEAR), viewModel.currentYear)
        assertEquals(calendar.get(Calendar.MONTH), viewModel.currentMonth)
    }

    @Test
    fun `prevMonth decreases month`() {
        val originalMonth = viewModel.currentMonth
        val originalYear = viewModel.currentYear

        viewModel.prevMonth()

        // prevMonth updates immediately (UI state updates async in loadEvents)
        if (originalMonth == 0) {
            assertEquals(originalYear - 1, viewModel.currentYear)
            assertEquals(11, viewModel.currentMonth)
        } else {
            assertEquals(originalMonth - 1, viewModel.currentMonth)
            assertEquals(originalYear, viewModel.currentYear)
        }
    }

    @Test
    fun `nextMonth increases month`() {
        val originalMonth = viewModel.currentMonth
        val originalYear = viewModel.currentYear

        viewModel.nextMonth()

        if (originalMonth == 11) {
            assertEquals(originalYear + 1, viewModel.currentYear)
            assertEquals(0, viewModel.currentMonth)
        } else {
            assertEquals(originalMonth + 1, viewModel.currentMonth)
            assertEquals(originalYear, viewModel.currentYear)
        }
    }

    @Test
    fun `refresh reloads events`() = runTest(testDispatcher) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 10)
        val todayMillis = calendar.timeInMillis

        repository.insertTask(Task(title = "Refresh test", dueDate = todayMillis))

        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.dayTasks.size)

        viewModel.refresh()
        testDispatcher.scheduler.advanceUntilIdle()

        val refreshedState = viewModel.uiState.value
        assertEquals(1, refreshedState.dayTasks.size)
        assertEquals("Refresh test", refreshedState.dayTasks[0].title)
    }

    @Test
    fun `priority and completed are preserved in filtered tasks`() = runTest(testDispatcher) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 10)
        val todayMillis = calendar.timeInMillis

        repository.insertTask(Task(title = "High priority", priority = Priority.HIGH, dueDate = todayMillis))

        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.dayTasks.size)
        assertEquals(Priority.HIGH, state.dayTasks[0].priority)
    }


    @Test
    fun `monthTasks contain only tasks due in current month`() = runTest(testDispatcher) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 10)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val inMonth = calendar.timeInMillis

        calendar.add(Calendar.MONTH, 1)
        val nextMonth = calendar.timeInMillis

        repository.insertTask(Task(title = "In month", dueDate = inMonth))
        repository.insertTask(Task(title = "Next month", dueDate = nextMonth))
        repository.insertTask(Task(title = "No due date"))

        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.monthTasks.size)
        assertEquals("In month", state.monthTasks[0].title)
    }

    @Test
    fun `selectDay changes selected day and its tasks`() = runTest(testDispatcher) {
        val calendar = Calendar.getInstance()
        calendar.set(viewModel.currentYear, viewModel.currentMonth, 5, 10, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        repository.insertTask(Task(title = "Day five", dueDate = calendar.timeInMillis))

        viewModel.selectDay(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(5, viewModel.currentDay)
        val state = viewModel.uiState.value
        assertEquals(1, state.dayTasks.size)
        assertEquals("Day five", state.dayTasks[0].title)
    }


    @Test
    fun `uiState month follows prev and next navigation`() = runTest(testDispatcher) {
        viewModel.loadEvents()
        testDispatcher.scheduler.advanceUntilIdle()
        val startMonth = viewModel.uiState.value.month

        viewModel.nextMonth()
        testDispatcher.scheduler.advanceUntilIdle()
        val expectedNext = if (startMonth == 11) 0 else startMonth + 1
        assertEquals(expectedNext, viewModel.uiState.value.month)

        viewModel.prevMonth()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(startMonth, viewModel.uiState.value.month)
    }

    @Test
    fun `goToToday returns to current month`() = runTest(testDispatcher) {
        viewModel.nextMonth()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.goToToday()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(Calendar.getInstance().get(Calendar.MONTH), viewModel.uiState.value.month)
    }
}
