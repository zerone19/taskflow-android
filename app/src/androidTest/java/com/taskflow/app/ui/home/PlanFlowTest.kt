package com.taskflow.app.ui.home

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.taskflow.app.data.local.testing.FakePlanDao
import com.taskflow.app.data.local.testing.FakeRoomMessageDao
import com.taskflow.app.data.local.testing.FakeSubtaskDao
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.LocalAccount
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.DefaultPlanRepository
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.ui.navigation.TaskFlowNavHost
import com.taskflow.app.ui.theme.TaskFlowTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class PlanFlowTest {
    @get:Rule val ui = createComposeRule()
    private val taskDao = FakeTaskDao()
    private val planDao = FakePlanDao(taskDao)
    private val roomMessageDao = FakeRoomMessageDao()
    private val tasks = DefaultTaskRepository(taskDao)
    private val plans = DefaultPlanRepository(planDao, roomMessageDao)
    private val children = DefaultSubtaskRepository(FakeSubtaskDao())
    private val account = LocalAccount(accountId = "87654321", displayName = "Arkline")

    private fun launch() {
        ui.setContent {
            TaskFlowTheme {
                TaskFlowNavHost(
                    tasks,
                    children,
                    planRepository = plans,
                    localAccount = account,
                    onlineOverride = true
                )
            }
        }
    }

    @Test
    fun createCollaborationPlanAndDeleteDetachesTasks() {
        launch()
        ui.onNodeWithText("Plan").performClick()
        ui.onNodeWithContentDescription("Tambah").performClick()
        ui.onNode(hasText("Kolaborasi") and isSelectable()).performClick()
        ui.onNodeWithText("Nama Plan").performTextInput("Rilis v1.1")
        ui.onNodeWithText("Nama atau peran").performScrollTo().performTextInput("Kina")
        ui.onNodeWithText("Tambah").performScrollTo().performClick()
        ui.onNodeWithText("Simpan").performClick()

        ui.onNodeWithText("Rilis v1.1").assertIsDisplayed()
        ui.onNodeWithText("Kolaborasi").assertIsDisplayed()

        // Seed a task linked to the newly created plan and verify deleting the plan keeps the task.
        val createdPlan = planDao.getPlansSync().single()
        val taskId = taskDao.insertTaskSync(
            Task(title = "Uji fitur Plan", planId = createdPlan.id, assignee = "Kina")
        )
        ui.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Hapus Plan"))
        ui.onNodeWithText("Hapus Plan").performClick()
        ui.onNodeWithText("Ya, hapus Plan").performClick()

        ui.runOnIdle {
            assertEquals(0, planDao.getPlansSync().size)
            val preserved = runBlocking { tasks.getTaskById(taskId) }!!
            assertEquals("Uji fitur Plan", preserved.title)
            assertNull(preserved.planId)
            assertNull(preserved.assignee)
        }
    }

    @Test
    fun filterTasksByPlanKindAndName() {
        val personalId = planDao.insertPlanSync(Plan(name = "Semester 5", kind = PlanKind.PERSONAL))
        planDao.insertPlanSync(Plan(name = "Proyek Tim", kind = PlanKind.COLLABORATION, members = listOf("Kina")))
        taskDao.insertTaskSync(Task(title = "Tugas Algoritma", planId = personalId))
        taskDao.insertTaskSync(Task(title = "Belanja bulanan"))

        launch()
        ui.onNodeWithText("Plan").performClick()
        ui.onNodeWithText("Semester 5").assertIsDisplayed()
        ui.onNodeWithText("Proyek Tim").assertIsDisplayed()
        ui.onNode(hasText("Kolaborasi") and isSelectable()).performClick()
        ui.onNodeWithText("Proyek Tim").assertIsDisplayed()
        ui.onNodeWithText("Semester 5").assertDoesNotExist()

        ui.onNodeWithText("Tugas").performClick()
        ui.onNodeWithText("Semua plan").performClick()
        ui.onNode(hasText("Semester 5") and hasAnyAncestor(isPopup())).performClick()
        ui.onNodeWithText("Tugas Algoritma").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Belanja bulanan").assertDoesNotExist()
    }

    @Test
    fun roomPlanInvitesByIdSendsMessageAndJoinsByInviteId() {
        val roomId = planDao.insertPlanSync(
            Plan(
                name = "Tim Riset",
                kind = PlanKind.COLLABORATION,
                roomCode = "48291034",
                ownerAccountId = account.accountId,
                members = listOf(account.memberLabel)
            )
        )
        launch()
        ui.onNodeWithText("Plan").performClick()
        ui.onNodeWithText("Tim Riset").performClick()
        ui.onNodeWithText("Room").performClick()
        ui.onNodeWithText("4829 1034").assertIsDisplayed()

        ui.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("+ Undang via ID"))
        ui.onNodeWithText("+ Undang via ID").performClick()
        ui.onNodeWithText("ID Akun (8 digit)").performTextInput("11223344")
        ui.onNodeWithText("Nama anggota (opsional)").performTextInput("Kina")
        ui.onNodeWithText("Undang").performClick()

        ui.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Tulis pesan ke Room Plan…"))
        ui.onNodeWithText("Tulis pesan ke Room Plan…").performTextInput("Halo tim!")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        ui.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription("Kirim pesan"))
        ui.onNodeWithContentDescription("Kirim pesan").assertIsEnabled().performClick()

        val reachedTwo = runCatching {
            ui.waitUntil(5000) {
                runBlocking { plans.getRoomMessagesSync(roomId).size == 2 }
            }
        }.isSuccess
        if (!reachedTwo) {
            val msgs = runBlocking { plans.getRoomMessagesSync(roomId) }
            val savedPlan = runBlocking { plans.getPlanById(roomId) }
            throw AssertionError(
                "Expected 2 room messages, got ${msgs.size}: " +
                    msgs.joinToString(" | ") { "${it.kind}:${it.body}" } +
                    " ; members=${savedPlan?.members}"
            )
        }
        ui.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Halo tim!"))
        ui.onNodeWithText("Halo tim!").assertIsDisplayed()
        ui.runOnIdle {
            val savedPlan = runBlocking { plans.getPlanById(roomId) }!!
            assertEquals(true, savedPlan.members.any { it.contains("11223344") })
            val msgs = runBlocking { plans.getRoomMessagesSync(roomId) }
            assertEquals(msgs.joinToString(" | ") { "${it.kind}:${it.body}" }, 2, msgs.size)
        }

        ui.onNodeWithContentDescription("Kembali").performClick()
        ui.onNodeWithText("Gabung Room (ID)").performClick()
        ui.onNodeWithText("Invite ID Room (8 digit)").performTextInput("55667788")
        ui.onNodeWithText("Nama Room (jika baru)").performTextInput("Room Baru")
        ui.onNodeWithText("Gabung").performClick()
        ui.onNodeWithText("Room Baru").assertIsDisplayed()
    }
}
