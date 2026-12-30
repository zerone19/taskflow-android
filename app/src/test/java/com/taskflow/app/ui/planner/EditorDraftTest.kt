package com.taskflow.app.ui.planner

import com.taskflow.app.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorDraftTest {
    private val day = "2026-12-29"
    private val nextDay = "2026-12-30"

    @Test
    fun gapSeedWithDefaultOffsetHasNoUnsavedChangesUntilEdited() {
        val seed = Task(
            title = "",
            isEvent = true,
            startAt = day.instant("10:00"),
            endAt = day.instant("11:00")
        )
        val draft = Draft()
        draft.start(seed, defaultOffset = 10)
        val trigger = seed.startAt!! - 10 * 60_000L
        assertEquals(10, draft.offset)
        assertEquals(trigger, draft.baselineReminder)
        assertFalse(draft.hasUnsavedChanges(seed.copy(reminderAt = trigger), trigger))
        assertTrue(draft.hasUnsavedChanges(seed.copy(title = "Rapat", reminderAt = trigger), trigger))
        assertTrue(draft.hasUnsavedChanges(seed.copy(reminderAt = null), null))
    }

    @Test
    fun shiftCustomReminderOnlyMovesWhenSameAnchorChanges() {
        val custom = day.instant("08:00")
        val withDueOnly = Task(title = "Laporan", dueDate = nextDay.instant("17:00"))
        val addedSession = withDueOnly.copy(
            startAt = day.instant("09:00"),
            endAt = day.instant("10:00")
        )
        // Adding or removing a session must not shift custom reminder by (startAt - dueDate).
        assertEquals(custom, shiftCustomReminder(withDueOnly, addedSession, custom))
        assertEquals(custom, shiftCustomReminder(addedSession, withDueOnly, custom))

        // Moving the same session anchor shifts custom reminder by the same delta (+2 hours).
        val movedSession = addedSession.copy(
            startAt = day.instant("11:00"),
            endAt = day.instant("12:00")
        )
        assertEquals(day.instant("10:00"), shiftCustomReminder(addedSession, movedSession, custom))

        // Moving timed dueDate when there is no session shifts custom reminder by delta (+1 hour).
        val movedDue = withDueOnly.copy(dueDate = nextDay.instant("18:00"))
        assertEquals(day.instant("09:00"), shiftCustomReminder(withDueOnly, movedDue, custom))

        // Moving all-day planDay shifts custom reminder by whole days (+1 day).
        val allDay = Task(title = "Rencana", planDay = day)
        val movedDay = allDay.copy(planDay = nextDay)
        assertEquals(nextDay.instant("08:00"), shiftCustomReminder(allDay, movedDay, custom))
    }
}
