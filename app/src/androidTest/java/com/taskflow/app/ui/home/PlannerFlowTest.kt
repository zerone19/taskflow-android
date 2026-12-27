package com.taskflow.app.ui.home

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import androidx.compose.ui.test.junit4.createComposeRule
import com.taskflow.app.data.local.testing.FakeSubtaskDao
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.data.repository.TaskRepository
import com.taskflow.app.ui.navigation.TaskFlowNavHost
import com.taskflow.app.ui.planner.day
import com.taskflow.app.ui.planner.instant
import com.taskflow.app.ui.theme.TaskFlowTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PlannerFlowTest {
    @get:Rule val ui = createComposeRule()
    private val dao = FakeTaskDao()
    private val tasks = DefaultTaskRepository(dao)
    private val children = DefaultSubtaskRepository(FakeSubtaskDao())

    private fun launch(id: Long? = null) {
        ui.setContent { TaskFlowTheme { TaskFlowNavHost(tasks, children, id) } }
    }

    private fun tap(text: String) = ui.onNodeWithText(text).performClick()
    private fun add() = ui.onNodeWithContentDescription("Tambah").performClick()

    @Test fun combineCategoriesAndFilterTasks() {
        dao.insertTaskSync(Task(title = "Baca buku", tags = listOf("Belajar")))
        launch()
        tap("Tugas")
        add()
        tap("Tag kategori")
        ui.onNodeWithText("Mata Kuliah").performScrollTo().performClick()
        ui.onNodeWithText("Kerjaan").performScrollTo().performClick()
        if (android.os.Build.VERSION.SDK_INT >= 26 &&
            InstrumentationRegistry.getArguments().getString("captureTags") == "true") {
            val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "categories.png")
            val bitmap = ui.onNode(isDialog()).captureToImage().asAndroidBitmap()
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        ui.onNodeWithText("Event").performScrollTo().performClick()
        tap("Terapkan")
        tap("Tag kategori")
        ui.onNodeWithText("Kerjaan").performScrollTo().performClick()
        ui.onNode(hasText("Batal") and hasAnyAncestor(isDialog())).performClick()
        ui.onNodeWithText("Judul").performTextInput("Presentasi")
        tap("Simpan")
        val saved = runBlocking { tasks.getTaskById(2) }!!
        assertEquals(listOf("Mata Kuliah", "Kerjaan", "Event"), saved.tags)
        assertFalse(saved.isEvent)
        tap("Semua tag")
        tap("Mata Kuliah")
        ui.onNodeWithText("Presentasi").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Baca buku").assertDoesNotExist()
        tap("Mata Kuliah")
        tap("Semua tag")
        ui.onNodeWithText("Baca buku").performScrollTo().assertIsDisplayed()
    }

    @Test fun failedWriteKeepsDraftAndRetryDoesNotDuplicate() {
        var attempts = 0
        val faulty = object : TaskRepository by tasks {
            override suspend fun insertTask(task: Task): Long {
                if (++attempts == 1) error("simulated failure")
                return tasks.insertTask(task)
            }
        }
        ui.setContent { TaskFlowTheme { TaskFlowNavHost(faulty, children) } }
        add()
        ui.onNodeWithText("Judul").performTextInput("Draf")
        tap("Simpan")
        ui.onNodeWithText("Perubahan gagal", substring = true).assertExists()
        ui.onNodeWithText("Draf").assertIsDisplayed()
        tap("Simpan")
        ui.onNodeWithText("Draf").assertExists()
        ui.runOnIdle {
            assertEquals("Draf", runBlocking { tasks.getTaskById(1) }?.title)
            assertNull(runBlocking { tasks.getTaskById(2) })
        }
    }

    @Test fun undoRecoversIdentityAndSearch() {
        val id = dao.insertTaskSync(Task(title = "Laporan", dueDay = "2027-05-04"))
        launch()
        tap("Tugas")
        ui.onNode(hasSetTextAction()).performTextInput("Lap")
        ui.onNodeWithText("Laporan").performScrollTo().performClick()
        ui.onNodeWithText("Hapus").performScrollTo().performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithText("Ya, hapus").fetchSemanticsNodes().isNotEmpty() }
        assertNotNull(runBlocking { tasks.getTaskById(id) })
        tap("Batal")
        assertNotNull(runBlocking { tasks.getTaskById(id) })
        ui.onNodeWithText("Hapus").performScrollTo().performClick()
        tap("Ya, hapus")
        tap("Urungkan")
        ui.onNodeWithText("Lap").assertExists()
        ui.onNodeWithText("Laporan").performScrollTo().assertIsDisplayed()
        assertEquals("2027-05-04", runBlocking { tasks.getTaskById(id) }?.dueDay)
    }

    @Test fun calendarCreationKeepsLocalDate() {
        launch()
        tap("Kalender")
        val tomorrow = System.currentTimeMillis().day().instant().let {
            java.util.Calendar.getInstance().apply { timeInMillis = it; add(java.util.Calendar.DATE, 1) }.timeInMillis.day()
        }
        if (tomorrow.endsWith("-01")) ui.onNodeWithContentDescription("Bulan berikutnya").performClick()
        ui.onNodeWithContentDescription(tomorrow).performScrollTo().performClick()
        add()
        tap("Kegiatan")
        ui.onNodeWithText("Judul").performTextInput("Seminar")
        tap("Simpan")
        ui.onNodeWithContentDescription(tomorrow).assertIsSelected()
        ui.runOnIdle {
            val saved = runBlocking { tasks.getTaskById(1) }!!
            assertTrue(saved.isEvent)
            assertEquals(tomorrow, saved.planDay)
            assertNull(saved.dueDate)
        }
    }

    @Test fun conflictingSessionNeedsApproval() {
        val today = System.currentTimeMillis().day()
        dao.insertTaskSync(Task(title = "Rapat", startAt = today.instant("09:30"), endAt = today.instant("10:00")))
        launch()
        add()
        ui.onNodeWithText("Atur jam").performScrollTo().performClick()
        ui.onNodeWithText("Judul").performTextInput("Belajar")
        tap("Simpan")
        ui.onNodeWithText("Bentrok dengan Rapat", substring = true).assertIsDisplayed()
        tap("Ubah waktu")
        assertNull(runBlocking { tasks.getTaskById(2) })
        tap("Simpan")
        tap("Tetap simpan")
        ui.onNodeWithText("Belajar").assertExists()
    }

    @Test fun deletedNotificationHasWayBack() {
        launch(999)
        ui.onNodeWithText("Item tidak tersedia", substring = true).assertIsDisplayed()
        ui.onNodeWithContentDescription("Kembali").performClick()
        ui.onNodeWithContentDescription("Tambah").assertIsDisplayed()
    }

    @Test fun unscheduledTaskCompletesAndReopens() {
        launch()
        tap("Tugas")
        add()
        ui.onNodeWithText("Judul").performTextInput("Belajar")
        tap("Simpan")
        tap("Belum terjadwal")
        ui.onNodeWithText("Belajar").performScrollTo().performClick()
        tap("Tandai selesai")
        ui.onNodeWithText("Buka kembali").assertIsDisplayed()
        ui.onNodeWithContentDescription("Kembali").performClick()
        tap("Selesai")
        ui.onNodeWithText("Belajar").performScrollTo().assertIsDisplayed()
        ui.onNodeWithContentDescription("Buka kembali").performClick()
        ui.onNodeWithText("Belajar").assertDoesNotExist()
    }
}
