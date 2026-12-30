package com.taskflow.app.ui.planner

import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanStatsTest {
    @Test
    fun progressIgnoresCancelledItemsAndComputesPercentage() {
        val plan = Plan(id = 10, name = "Pengembangan TaskFlow")
        val tasks = listOf(
            Task(id = 1, title = "A", planId = 10, completed = true),
            Task(id = 2, title = "B", planId = 10, completed = true),
            Task(id = 3, title = "C", planId = 10, completed = true),
            Task(id = 4, title = "D", planId = 10, completed = false),
            Task(id = 5, title = "E", planId = 10, isEvent = true, completed = false),
            Task(id = 6, title = "F", planId = 10, cancelled = true),
            Task(id = 7, title = "Other plan", planId = 99, completed = false)
        )

        val progress = plan.progressFrom(tasks)
        assertEquals(3, progress.completed)
        assertEquals(2, progress.active)
        assertEquals(1, progress.cancelled)
        assertEquals(5, progress.countable)
        assertEquals(60, progress.percent)
    }

    @Test
    fun emptyOrAllCancelledPlanReportsNullPercent() {
        val plan = Plan(id = 1, name = "Kosong")
        assertNull(plan.progressFrom(emptyList()).percent)
        val onlyCancelled = listOf(Task(id = 1, title = "Batal", planId = 1, cancelled = true))
        val progress = plan.progressFrom(onlyCancelled)
        assertEquals(0, progress.countable)
        assertEquals(1, progress.cancelled)
        assertNull(progress.percent)
        assertEquals(0f, progress.fraction, 0.0001f)
    }

    @Test
    fun memberCountsTracksActiveAssignedItemsCaseInsensitively() {
        val plan = Plan(
            id = 5,
            name = "Tim Proyek",
            kind = PlanKind.COLLABORATION,
            members = listOf("Kina", "Arkline")
        )
        val tasks = listOf(
            Task(id = 1, title = "Riset", planId = 5, assignee = "kina"),
            Task(id = 2, title = "Desain", planId = 5, assignee = "Kina"),
            Task(id = 3, title = "Selesai", planId = 5, assignee = "Kina", completed = true),
            Task(id = 4, title = "Batal", planId = 5, assignee = "Arkline", cancelled = true),
            Task(id = 5, title = "Review", planId = 5, assignee = "Arkline")
        )
        assertEquals(mapOf("Kina" to 2, "Arkline" to 1), plan.memberCounts(tasks))
    }
}
