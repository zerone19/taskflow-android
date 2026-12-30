package com.taskflow.app.ui.home

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.taskflow.app.data.local.testing.FakeSubtaskDao
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.ui.navigation.TaskFlowNavHost
import com.taskflow.app.ui.planner.day
import com.taskflow.app.ui.planner.instant
import com.taskflow.app.ui.theme.TaskFlowTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

class ScheduleActivityTest {
    @get:Rule val ui = createComposeRule()
    private val dao = FakeTaskDao()
    private val day = System.currentTimeMillis().day()

    private fun launch() {
        val tasks = DefaultTaskRepository(dao)
        val children = DefaultSubtaskRepository(FakeSubtaskDao())
        ui.setContent { TaskFlowTheme { TaskFlowNavHost(tasks, children) } }
        ui.onNodeWithText("Activity").performClick()
    }

    private fun capture(name: String) {
        if (android.os.Build.VERSION.SDK_INT >= 26 &&
            InstrumentationRegistry.getArguments().getString("captureActivity") == "true") {
            val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, name)
            val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun periodsAndStatusFilter() {
        dao.insertTaskSync(Task(title = "Kirim laporan", planDay = day, completed = true))
        dao.insertTaskSync(Task(title = "Evaluasi tim", startAt = day.instant("14:00"),
            endAt = day.instant("15:00"), isEvent = true))
        dao.insertTaskSync(Task(title = "Latihan", planDay = day, cancelled = true))
        dao.insertTaskSync(Task(title = "Agenda lama", planDay = "2001-01-01", completed = true))
        launch()
        ui.onNodeWithText("1 dari 3 jadwal terlaksana").assertIsDisplayed()
        capture("activity.png")
        ui.onNodeWithText("Hari").performClick()
        ui.onNodeWithContentDescription("Periode sebelumnya").performClick()
        ui.onNodeWithText("0 dari 0 jadwal terlaksana").assertIsDisplayed()
        ui.onNodeWithContentDescription("Periode berikutnya").performClick()
        ui.onNodeWithText("Bulan").performClick()
        ui.onNodeWithText("1 dari 3 jadwal terlaksana").assertIsDisplayed()
        ui.onNodeWithText("Semua").performClick()
        ui.onNodeWithText("2 dari 4 jadwal terlaksana").assertIsDisplayed()
        ui.onAllNodesWithText("Cancelled").onFirst().performClick()
        ui.onNodeWithText("Latihan").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Kirim laporan").assertDoesNotExist()
    }

    @Test fun comingUpReachesBeyondSelectedDayAndRestoresIt() {
        dao.insertTaskSync(Task(title = "Rapat tim", isEvent = true, planDay = "2099-01-02"))
        val reportId = dao.insertTaskSync(Task(title = "Kirim laporan", dueDay = "2099-02-04"))
        launch()
        ui.onNodeWithText("Hari").performClick()
        ui.onNodeWithText("0 dari 0 jadwal terlaksana").assertIsDisplayed()
        ui.onNodeWithText("Coming Up").performClick()
        ui.onNodeWithText("0 dari 2 jadwal terlaksana").assertIsDisplayed()
        ui.onNodeWithText("Rapat tim").performScrollTo().assertIsDisplayed()
        val list = ui.onNode(hasScrollToIndexAction())
        list.performScrollToKey(reportId)
        ui.onNodeWithText("Kirim laporan").assertIsDisplayed()
        capture("coming-up.png")
        list.performScrollToIndex(0)
        ui.onNodeWithText("Tampilkan semua").performScrollTo().performClick()
        ui.onNodeWithText("0 dari 0 jadwal terlaksana").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Rapat tim").assertDoesNotExist()
    }

    @Test fun eventCanBeCancelledRestoredAndCompleted() {
        dao.insertTaskSync(Task(title = "Rapat", isEvent = true, planDay = day))
        launch()
        fun tap(text: String) = ui.onNodeWithText(text).performScrollTo().performClick()
        fun back() = ui.onNodeWithContentDescription("Kembali").performClick()
        tap("Rapat")
        tap("Batalkan jadwal")
        ui.onNodeWithText("Ya, batalkan").performClick()
        back()
        ui.onAllNodesWithText("Cancelled").assertCountEquals(2)
        tap("Rapat")
        tap("Aktifkan kembali")
        tap("Tandai selesai")
        back()
        ui.onNodeWithText("1 dari 1 jadwal terlaksana").assertIsDisplayed()
    }

    @Test fun pastDeadlineTaskAutomaticallyBecomesCancelled() {
        val id = dao.insertTaskSync(Task(title = "Tenggat lampau", dueDay = "2001-01-01"))
        launch()
        ui.waitUntil(5000) { dao.getTasksSync().find { it.id == id }?.cancelled == true }
        ui.onNodeWithText("Semua").performClick()
        ui.onAllNodesWithText("Cancelled").onFirst().performClick()
        ui.onNodeWithText("Tenggat lampau").performScrollTo().assertIsDisplayed()
    }
}
