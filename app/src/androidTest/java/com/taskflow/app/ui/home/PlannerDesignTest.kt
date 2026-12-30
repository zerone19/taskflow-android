package com.taskflow.app.ui.home

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.taskflow.app.data.local.testing.FakeSubtaskDao
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.model.AppTheme
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.ui.navigation.TaskFlowNavHost
import com.taskflow.app.ui.planner.day
import com.taskflow.app.ui.planner.format
import com.taskflow.app.ui.planner.instant
import com.taskflow.app.ui.planner.shift
import com.taskflow.app.ui.theme.TaskFlowTheme
import java.io.File
import java.util.Calendar
import org.junit.Rule
import org.junit.Test

class PlannerDesignTest {
    @get:Rule val ui = createComposeRule()

    private fun capture(name: String) {
        if (android.os.Build.VERSION.SDK_INT < 26 ||
            InstrumentationRegistry.getArguments().getString("capturePlanner") != "true") return
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "$name.png")
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun weekOpensCalendarAndSearchCanBeCleared() {
        val dao = FakeTaskDao()
        val today = System.currentTimeMillis().day()
        dao.insertTaskSync(Task(title = "Susun konsep presentasi", planDay = today, tags = listOf("Proyek")))
        dao.insertTaskSync(Task(title = "Diskusi desain", isEvent = true,
            startAt = today.instant("09:00"), endAt = today.instant("10:00")))
        dao.insertTaskSync(Task(title = "Tinjau prototipe", startAt = today.instant("10:00"),
            endAt = today.instant("11:30")))
        dao.insertTaskSync(Task(title = "Baca catatan", planDay = today, completed = true))
        val tasks = DefaultTaskRepository(dao)
        val children = DefaultSubtaskRepository(FakeSubtaskDao())
        val theme = mutableStateOf(AppTheme.LIGHT)
        ui.setContent {
            TaskFlowTheme(theme.value) {
                TaskFlowNavHost(tasks, children, theme = theme.value, onThemeChange = { theme.value = it })
            }
        }
        ui.onNodeWithContentDescription("Tambah").assertIsDisplayed()
        capture("today")
        val date = today.instant("12:00")
        val tomorrow = date.shift(Calendar.DATE, 1)
        val target = if (ui.onAllNodesWithContentDescription(tomorrow.format("EEEE, d MMMM yyyy"))
                .fetchSemanticsNodes().isEmpty()) date.shift(Calendar.DATE, -1) else tomorrow
        ui.onNodeWithContentDescription(target.format("EEEE, d MMMM yyyy")).performClick()
        ui.onNodeWithContentDescription(target.day()).assertIsSelected()
        ui.onNodeWithText("Hari ini").performClick()
        capture("calendar")
        ui.onNodeWithText("Tugas").performClick()
        capture("tasks")
        ui.onNode(hasSetTextAction()).performTextInput("xyz")
        ui.onNodeWithContentDescription("Hapus pencarian").performClick()
        ui.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Tinjau prototipe"))
        ui.onNodeWithText("Tinjau prototipe").assertIsDisplayed()
        ui.onNodeWithText("Tinjau prototipe").performClick()
        capture("detail")
        ui.onNodeWithContentDescription("Kembali").performClick()
        ui.onNodeWithText("Activity").performClick()
        capture("activity")
        ui.onNodeWithContentDescription("Pengaturan").performClick()
        capture("settings")
        ui.onNodeWithText("Dark").performClick()
        ui.onNodeWithContentDescription("Kembali").performClick()
        ui.onNodeWithText("Hari Ini").performClick()
        capture("night")
        ui.onNodeWithContentDescription("Tambah").performClick()
        ui.onNodeWithText("Judul").assertIsDisplayed()
        capture("editor")
    }
}
