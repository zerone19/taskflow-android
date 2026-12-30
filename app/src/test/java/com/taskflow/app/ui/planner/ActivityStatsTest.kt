package com.taskflow.app.ui.planner

import com.taskflow.app.data.model.Task
import org.junit.Assert.*
import org.junit.Test

class ActivityStatsTest {
    private val day = "2026-12-27"
    private val sample = listOf(
        Task(1, "Rapat", startAt = day.instant("23:30"), endAt = "2026-12-28".instant("01:00"),
            isEvent = true, completed = true),
        Task(2, "Tugas", planDay = day, dueDay = "2027-01-03"),
        Task(3, "Batal", dueDay = day, cancelled = true),
        Task(4, "Tanpa tanggal", completed = true),
        Task(5, "Tenggat", dueDate = "2027-01-01".instant("10:00"))
    )

    @Test fun dailyCountsUsePlanBeforeDueAndExcludeUndated() {
        val stats = ActivityStats(sample, Period.DAY.window(day, true))
        assertEquals(3, stats.total)
        assertEquals(1, stats.completed)
        ScheduleStatus.entries.forEach { assertEquals(1, stats.counts[it]) }
        assertEquals(0, ActivityStats(sample, Period.DAY.window("2026-12-28", true)).total)
    }

    @Test fun weekHonorsConfiguredStartAcrossYearBoundary() {
        val monday = Period.WEEK.window(day, true)!!
        val sunday = Period.WEEK.window(day, false)!!
        assertEquals("2026-12-21", monday.start)
        assertEquals(day, monday.end)
        assertEquals(day, sunday.start)
        assertEquals("2027-01-02", sunday.end)
        assertEquals(3, ActivityStats(sample, monday).total)
        assertEquals(4, ActivityStats(sample, sunday).total)
    }

    @Test fun monthAndAllTimeUseCalendarBoundaries() {
        assertEquals("2028-02-29", Period.MONTH.window("2028-02-01", true)?.end)
        assertEquals(3, ActivityStats(sample, Period.MONTH.window(day, true)).total)
        assertEquals(4, ActivityStats(sample, Period.ALL.window(day, true)).total)
        assertEquals(0, ActivityStats(emptyList(), null).completed)
    }

    @Test fun comingUpShowsNearestDatesFirstThenOverdue() {
        val stats = ActivityStats(sample + listOf(
            Task(6, "Lewat", planDay = "2026-12-20"),
            Task(7, "Besok", startAt = "2026-12-28".instant("09:00"), isEvent = true),
            Task(8, "Tanpa tanggal")
        ), null)
        assertEquals(listOf("Tugas", "Besok", "Tenggat", "Lewat"),
            stats.visibleEntries(ScheduleStatus.UPCOMING, day).map { it.task.title })
    }

    @Test fun cancellationIsExplicitAndFreesAgendaAndConflict() {
        val past = sample.first().copy(completed = false, expiresAt = 1)
        assertEquals(ScheduleStatus.UPCOMING, past.scheduleStatus())
        val cancelled = past.copy(cancelled = true)
        assertTrue(agenda(listOf(cancelled), day, day.instant(), true).empty)
        assertNull(past.copy(id = 9).warning(listOf(cancelled)))
        assertFalse(sample[2].late("2027-01-01".instant()))
    }
}
