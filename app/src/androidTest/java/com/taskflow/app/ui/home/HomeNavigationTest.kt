package com.taskflow.app.ui.home

import android.os.SystemClock
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.performScrollToKey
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

internal fun ComposeTestRule.openSearchResult(query: String, id: Long, title: String) {
    val list = onNode(hasScrollToIndexAction())
    onNode(hasSetTextAction()).performClick().performTextInput(query)
    // IME animations run outside the Compose test clock. Wait for the viewport
    // to settle before scrolling, including on devices with a hardware keyboard.
    var bounds = list.fetchSemanticsNode().boundsInRoot
    var since = SystemClock.uptimeMillis()
    waitUntil(5_000) {
        val current = list.fetchSemanticsNode().boundsInRoot
        if (current != bounds) {
            bounds = current
            since = SystemClock.uptimeMillis()
        }
        SystemClock.uptimeMillis() - since >= 300
    }
    list.performScrollToKey(id)
    onNodeWithText(title).assertIsDisplayed().performClick()
    onNodeWithText("Detail").assertIsDisplayed()
}

class HomeNavigationTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun searchSurvivesOpeningAndClosingDetail() {
        val dao = FakeTaskDao()
        val appleId = dao.insertTaskSync(Task(title = "Apple pie"))
        dao.insertTaskSync(Task(title = "Coffee"))
        val tasks = DefaultTaskRepository(dao)
        val subtasks = DefaultSubtaskRepository(FakeSubtaskDao())
        ui.setContent {
            TaskFlowThemeForTest { TaskFlowNavHost(tasks, subtasks) }
        }
        ui.onNodeWithText("Tugas").performClick()
        ui.openSearchResult("Apple", appleId, "Apple pie")
        ui.onNodeWithContentDescription("Kembali").performClick()
        ui.onNodeWithText("Apple").assertIsDisplayed()
        ui.onNodeWithText("Apple pie").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Coffee").assertDoesNotExist()
    }
}
