package com.taskflow.app.ui

import com.taskflow.app.data.local.testing.FakeSubtaskDao
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.ui.detail.TaskDetailUiState
import com.taskflow.app.ui.detail.TaskDetailViewModel
import com.taskflow.app.ui.form.TaskFormViewModel
import com.taskflow.app.ui.home.HomeUiState
import com.taskflow.app.ui.home.HomeViewModel
import com.taskflow.app.ui.home.TaskSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskEditRegressionTest {
    private val dispatcher = StandardTestDispatcher()
    private val repo = DefaultTaskRepository(FakeTaskDao())

    @Before fun setup() = Dispatchers.setMain(dispatcher)
    @After fun teardown() = Dispatchers.resetMain()

    @Test
    fun missingTaskCannotBeSavedFromBlankForm() = runTest(dispatcher) {
        val form = TaskFormViewModel(repo, 999L)
        advanceUntilIdle()
        assertFalse(form.formState.value.canSave)
        assertNotNull(form.formState.value.saveError)
    }

    @Test
    fun editResetsSentFlagOnlyWhenTriggerChanges() = runTest(dispatcher) {
        val dao = FakeTaskDao()
        val repository = DefaultTaskRepository(dao)
        val task = com.taskflow.app.data.local.TaskEntity(id = 5, title = "old", reminderAt = 42, reminderSent = true)
        dao.insertTask(task)
        val edited = checkNotNull(repository.getTaskById(5)).copy(title = "new")
        repository.updateTask(edited)
        assertTrue(checkNotNull(dao.getTaskById(5)).reminderSent)
        repository.updateTask(edited.copy(dueDate = 43))
        assertTrue(checkNotNull(dao.getTaskById(5)).reminderSent)
        repository.updateTask(edited.copy(reminderAt = 43))
        assertFalse(checkNotNull(dao.getTaskById(5)).reminderSent)
    }

    @Test
    fun searchAndSortSurviveDataChanges() = runTest(dispatcher) {
        repo.insertTask(Task(title = "apple", createdAt = 2))
        val home = HomeViewModel(repo)
        home.startObserving()
        advanceUntilIdle()
        home.setSearchQuery("apple")
        home.setSort(TaskSort.OLDEST)
        repo.insertTask(Task(title = "other"))
        repo.insertTask(Task(title = "apple pie", createdAt = 1))
        advanceUntilIdle()
        val state = home.uiState.value as HomeUiState.Success
        assertEquals("apple", state.searchQuery)
        assertEquals(TaskSort.OLDEST, state.sort)
        assertEquals(listOf("apple pie", "apple"), state.tasks.map { it.title })
    }

    @Test
    fun editPreservesExpiryUnlessExplicitlyCleared() = runTest(dispatcher) {
        val day = 86_400_000L
        val now = System.currentTimeMillis()
        val expiry = now + 6 * day
        val id = repo.insertTask(Task(title = "old", createdAt = now - day, expiresAt = expiry))
        val form = TaskFormViewModel(repo, id)
        advanceUntilIdle()
        form.onTitleChange("new")
        form.save {}
        advanceUntilIdle()
        assertEquals(expiry, repo.getTaskById(id)?.expiresAt)
        form.onExpiryChange(null)
        form.save {}
        advanceUntilIdle()
        assertEquals(null, repo.getTaskById(id)?.expiresAt)
    }

    @Test
    fun missingTaskDoesNotTriggerSuccess() = runTest(dispatcher) {
        val id = repo.insertTask(Task(title = "old"))
        val form = TaskFormViewModel(repo, id)
        advanceUntilIdle()
        val task = checkNotNull(repo.getTaskById(id))
        repo.deleteTask(task)
        var success = false
        form.save { success = true }
        advanceUntilIdle()
        assertFalse(success)
        assertNotNull(form.formState.value.saveError)
        assertFalse(repo.updateTask(task))
    }

    @Test
    fun detailTracksEditsAndTogglesPreserveTitle() = runTest(dispatcher) {
        val id = repo.insertTask(Task(title = "old"))
        val stale = checkNotNull(repo.getTaskById(id))
        val detail = TaskDetailViewModel(repo, DefaultSubtaskRepository(FakeSubtaskDao()), id)
        val form = TaskFormViewModel(repo, id)
        advanceUntilIdle()
        form.onTitleChange("new")
        form.save {}
        advanceUntilIdle()
        assertEquals("new", (detail.uiState.value as TaskDetailUiState.Success).task.title)
        detail.toggleComplete()
        advanceUntilIdle()
        assertTrue(checkNotNull(repo.getTaskById(id)).completed)
        HomeViewModel(repo).toggleComplete(stale)
        advanceUntilIdle()
        val saved = checkNotNull(repo.getTaskById(id))
        assertEquals("new", saved.title)
        assertFalse(saved.completed)
    }
}
