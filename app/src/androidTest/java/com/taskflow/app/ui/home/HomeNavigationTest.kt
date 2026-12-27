package com.taskflow.app.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.taskflow.app.data.local.testing.FakeSubtaskDao
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.ui.component.TaskFlowThemeForTest
import com.taskflow.app.ui.navigation.TaskFlowNavHost
import org.junit.Rule
import org.junit.Test

class HomeNavigationTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun searchSurvivesOpeningAndClosingDetail() {
        val dao = FakeTaskDao()
        dao.insertTaskSync(Task(title = "Apple pie"))
        dao.insertTaskSync(Task(title = "Coffee"))
        val tasks = DefaultTaskRepository(dao)
        val subtasks = DefaultSubtaskRepository(FakeSubtaskDao())
        ui.setContent {
            TaskFlowThemeForTest { TaskFlowNavHost(tasks, subtasks) }
        }
        ui.onNodeWithText("Tugas").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Apple")
        ui.onNodeWithText("Apple pie").performScrollTo().assertIsDisplayed()
            .performClick()
        ui.onNodeWithText("Detail").assertIsDisplayed()
        ui.onNodeWithContentDescription("Kembali").performClick()
        ui.onNodeWithText("Apple").assertIsDisplayed()
        ui.onNodeWithText("Apple pie").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Coffee").assertDoesNotExist()
    }
}
