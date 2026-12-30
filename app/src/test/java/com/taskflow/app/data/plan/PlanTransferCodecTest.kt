package com.taskflow.app.data.plan

import com.taskflow.app.data.local.testing.FakePlanDao
import com.taskflow.app.data.local.testing.FakeRoomMessageDao
import com.taskflow.app.data.local.testing.FakeSubtaskDao
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.PlanStatus
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.ReminderType
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.RoomMessageKind
import com.taskflow.app.data.model.Subtask
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.DefaultPlanRepository
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanTransferCodecTest {

    @Test
    fun roundTripPreservesCollaborationPlanSectionsItemsAndSubtasks() {
        val plan = Plan(
            id = 42,
            name = "Rilis \"TaskFlow\"\nTim Inti",
            description = "Target v1.1.0",
            kind = PlanKind.COLLABORATION,
            icon = "code",
            colorHex = 0xFF0D9488L,
            startDay = "2026-12-29",
            targetDay = "2027-01-15",
            notes = "Baris 1\nBaris 2",
            status = PlanStatus.ACTIVE,
            members = listOf("Arkline", "Kina"),
            roomCode = "48291034",
            ownerAccountId = "12345678"
        )
        val sections = listOf(
            PlanSection(id = 10, planId = 42, name = "Pengembangan", position = 0),
            PlanSection(id = 11, planId = 42, name = "Pengujian", position = 1)
        )
        val tasks = listOf(
            Task(
                id = 100,
                title = "Migrasi Room v9",
                description = "Tanpa hapus data",
                priority = Priority.HIGH,
                planDay = "2026-12-30",
                dueDay = "2027-01-02",
                reminderAt = 1_767_000_000_000L,
                reminderType = ReminderType.LOUD_ALARM,
                tags = listOf("Proyek", "Kerjaan"),
                planId = 42,
                sectionId = 10,
                assignee = "Kina"
            ),
            Task(
                id = 101,
                title = "Review rilis",
                isEvent = true,
                startAt = 1_767_000_000_000L,
                endAt = 1_767_003_600_000L,
                planId = 42,
                sectionId = 11,
                assignee = "Arkline"
            )
        )
        val subtasks = mapOf(
            100L to listOf(
                Subtask(id = 1, taskId = 100, title = "Skema plans", completed = true),
                Subtask(id = 2, taskId = 100, title = "Tes migrasi", completed = false)
            )
        )

        val roomMessages = listOf(
            RoomMessage(
                id = 1,
                planId = 42,
                senderAccountId = "12345678",
                senderName = "Arkline",
                body = "Room Plan dibuat.",
                kind = RoomMessageKind.SYSTEM,
                createdAt = 1_767_000_000_000L
            ),
            RoomMessage(
                id = 2,
                planId = 42,
                senderAccountId = "48291034",
                senderName = "Kina",
                body = "Siap mulai migrasi!",
                kind = RoomMessageKind.CHAT,
                createdAt = 1_767_000_010_000L
            )
        )

        val bundle = PlanTransferCodec.buildBundle(plan, sections, tasks, subtasks, roomMessages)
        val encoded = PlanTransferCodec.encode(bundle)
        val decoded = PlanTransferCodec.decode(encoded).getOrThrow()

        assertEquals(plan.name, decoded.plan.name)
        assertEquals(PlanKind.COLLABORATION, decoded.plan.kind)
        assertEquals("48291034", decoded.plan.roomCode)
        assertEquals("12345678", decoded.plan.ownerAccountId)
        assertEquals(listOf("Arkline", "Kina"), decoded.plan.members)
        assertEquals(2, decoded.sections.size)
        assertEquals(listOf("Pengembangan", "Pengujian"), decoded.sections.map { it.name })
        assertEquals(2, decoded.items.size)
        assertEquals("Kina", decoded.items[0].assignee)
        assertEquals(ReminderType.LOUD_ALARM, decoded.items[0].reminderType)
        assertEquals(ReminderType.NOTIFICATION, decoded.items[1].reminderType)
        assertEquals(2, decoded.items[0].subtasks.size)
        assertTrue(decoded.items[0].subtasks[0].completed)
        assertEquals(true, decoded.items[1].isEvent)
        assertEquals(2, decoded.roomMessages.size)
        assertEquals(RoomMessageKind.SYSTEM, decoded.roomMessages[0].kind)
        assertEquals("Siap mulai migrasi!", decoded.roomMessages[1].body)
    }

    @Test
    fun decodeRemainsCompatibleWithLegacyV1FilesWithoutRoomFields() {
        val legacyJson = """{"format":"taskflow-plan","version":1,"plan":{"name":"Plan Lama"},"sections":[],"items":[{"title":"Item Lama"}]}"""
        val decoded = PlanTransferCodec.decode(legacyJson).getOrThrow()
        assertEquals("Plan Lama", decoded.plan.name)
        assertNull(decoded.plan.roomCode)
        assertNull(decoded.plan.ownerAccountId)
        assertTrue(decoded.roomMessages.isEmpty())
        assertEquals(ReminderType.NOTIFICATION, decoded.items.single().reminderType)
    }

    @Test
    fun decodeRejectsInvalidFormatAndBlankPlanName() {
        assertTrue(PlanTransferCodec.decode("""{"format":"other","version":1}""").isFailure)
        assertTrue(PlanTransferCodec.decode("""{"format":"taskflow-plan","version":99,"plan":{"name":"X"}}""").isFailure)
        assertTrue(PlanTransferCodec.decode("""{"format":"taskflow-plan","version":1,"plan":{"name":"   "}}""").isFailure)
        assertTrue(PlanTransferCodec.decode("not json").isFailure)
    }

    @Test
    fun importBundleAndDeletePlanDetachingTasksPreservesStandaloneItems() = runTest {
        val taskDao = FakeTaskDao()
        val planDao = FakePlanDao(taskDao)
        val roomMessageDao = FakeRoomMessageDao()
        val subtaskDao = FakeSubtaskDao()
        val planRepo = DefaultPlanRepository(planDao, roomMessageDao)
        val taskRepo = DefaultTaskRepository(taskDao)
        val subtaskRepo = DefaultSubtaskRepository(subtaskDao)

        val bundle = PlanBundle(
            plan = Plan(
                name = "Semester 5",
                kind = PlanKind.COLLABORATION,
                members = listOf("Kina", "Raka")
            ),
            sections = listOf(PlanTransferSection(key = "s1", name = "Persiapan", position = 0)),
            items = listOf(
                PlanTransferItem(
                    title = "Buat slide presentasi",
                    sectionKey = "s1",
                    assignee = "Kina",
                    subtasks = listOf(PlanTransferSubtask("Outline", true))
                )
            ),
            roomMessages = listOf(
                PlanTransferRoomMessage(
                    senderAccountId = "48291034",
                    senderName = "Kina",
                    body = "Halo tim!"
                )
            )
        )

        val newPlanId = PlanTransferCodec.importBundle(bundle, planRepo, taskRepo, subtaskRepo)
        val savedPlan = planRepo.getPlanById(newPlanId)!!
        val savedSections = planRepo.getSectionsForPlan(newPlanId).first()
        val savedTasks = taskRepo.getAllTasks().first()

        assertEquals("Semester 5", savedPlan.name)
        assertEquals(1, savedSections.size)
        assertEquals(1, savedTasks.size)
        assertEquals(newPlanId, savedTasks[0].planId)
        assertEquals(savedSections[0].id, savedTasks[0].sectionId)
        assertEquals("Kina", savedTasks[0].assignee)
        assertEquals(1, subtaskRepo.getSubtasksForTask(savedTasks[0].id).first().size)
        assertEquals(1, planRepo.getRoomMessagesSync(newPlanId).size)

        // Deleting the Plan must detach tasks instead of deleting them.
        planRepo.deletePlanDetachingTasks(newPlanId)
        assertNull(planRepo.getPlanById(newPlanId))
        val remainingTasks = taskRepo.getAllTasks().first()
        assertEquals(1, remainingTasks.size)
        assertEquals("Buat slide presentasi", remainingTasks[0].title)
        assertNull(remainingTasks[0].planId)
        assertNull(remainingTasks[0].sectionId)
        assertNull(remainingTasks[0].assignee)
    }
}
