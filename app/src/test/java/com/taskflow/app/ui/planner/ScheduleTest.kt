package com.taskflow.app.ui.planner

import com.taskflow.app.data.model.Task
import org.junit.Assert.*
import org.junit.Test

class ScheduleTest {
    private val date = "2026-12-27"
    private val next = "2026-12-28"
    private val first = Task(id = 1, title = "Rapat", isEvent = true,
        startAt = date.instant("09:00"), endAt = date.instant("10:00"))

    @Test fun markersRespectMidnightStatusAndRange() {
        val end = "2026-12-29"
        val session = first.copy(endAt = end.instant())
        val inactive = first.copy(planDay = end, cancelled = true)
        val finished = Task(title = "Arsip", completed = true, dueDay = end)
        assertEquals(setOf(date, next), listOf(session, inactive, finished).activeDates(date, end))
        assertEquals(setOf(next), listOf(session).activeDates(next, end))
        assertEquals(setOf(date, end), listOf(Task(title = "A", planDay = date, dueDay = end)).activeDates(date, end))
    }

    @Test fun touchingIntervalsAndOwnIdAreIgnored() {
        val adjacent = first.copy(id = 2, startAt = first.endAt, endAt = date.instant("11:00"))
        assertNull(first.warning(listOf(first, adjacent)))
        assertTrue(adjacent.copy(startAt = date.instant("09:30")).warning(listOf(first))!!.contains("Rapat"))
        assertNull(first.warning(listOf(adjacent.copy(startAt = first.startAt, completed = true))))
    }

    @Test fun dateOnlyDeadlineUsesLocalDayBoundary() {
        val task = Task(title = "Laporan", dueDay = date, dueDate = date.instant())
        assertFalse(task.late(date.instant("23:59")))
        assertTrue(task.late(next.instant()))
        assertFalse(task.copy(completed = true).late(next.instant()))
    }

    @Test fun overnightSessionDoesNotLeakPastMidnightEnd() {
        val task = first.copy(endAt = next.instant())
        assertFalse(task.planned(next))
        assertTrue(task.copy(endAt = next.instant("00:01")).planned(next))
    }

    @Test fun sameDayDeadlineDoesNotDuplicatePlannedWork() {
        val task = first.copy(isEvent = false, dueDate = date.instant("17:00"))
        val result = agenda(listOf(task), date, date.instant("18:00"), true)
        assertEquals(1, result.count)
        assertEquals(listOf(task), result.sessions)
        assertTrue(result.late.isEmpty() && result.due.isEmpty())
    }

    @Test fun reschedulingRetainsDeadlineAndWarnsAfterLimit() {
        val task = first.copy(isEvent = false, dueDate = next.instant("17:00"))
        val moved = task.copy(startAt = next.instant("16:00"), endAt = next.instant("18:00"))
        assertFalse(moved.planned(date))
        assertEquals(task.dueDate, moved.dueDate)
        assertNotNull(moved.warning(emptyList()))
        assertNull(moved.copy(endAt = moved.dueDate).warning(emptyList()))
    }

    @Test fun missedPlanWithoutDeadlineNeverExpires() {
        val task = Task(title = "Baca", planDay = date)
        assertFalse(task.late(next.instant()))
        assertTrue(agenda(listOf(task), next, next.instant(), true).empty)
    }

    @Test fun agendaPreventsDuplicateBucketsAndIncompleteSessions() {
        val both = first.copy(id = 10, planDay = date)
        val brokenSession = Task(id = 11, title = "Rusak", startAt = date.instant("11:00"), endAt = null)
        val result = agenda(listOf(both, brokenSession), date, date.instant("08:00"), true)
        assertTrue(result.daily.isEmpty())
        assertEquals(listOf(both), result.sessions)
    }

    @Test fun autoCancelUsesDeadlineBeforePlanAndIgnoresCompletedOrUndated() {
        val withDeadline = first.copy(isEvent = false, dueDate = next.instant("12:00"))
        assertFalse(withDeadline.isAutoCancelled(date.instant("11:00")))
        assertFalse(withDeadline.isAutoCancelled(next.instant("12:00")))
        assertTrue(withDeadline.isAutoCancelled(next.instant("12:01")))

        assertFalse(first.isAutoCancelled(date.instant("10:00")))
        assertTrue(first.isAutoCancelled(date.instant("10:01")))

        val allDay = Task(title = "Baca buku", planDay = date)
        assertFalse(allDay.isAutoCancelled(date.instant("23:59")))
        assertTrue(allDay.isAutoCancelled(next.instant()))

        assertFalse(allDay.copy(completed = true).isAutoCancelled(next.instant()))
        assertFalse(allDay.copy(cancelled = true).isAutoCancelled(next.instant()))
        assertFalse(Task(title = "Tanpa tanggal").isAutoCancelled(next.instant()))
    }
}
