package com.taskflow.app.worker

import com.taskflow.app.data.local.TaskEntity
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Regression: tiap task harus punya nama work unik agar jadwalnya tidak saling timpa. */
class ReminderSchedulerTest {
    @Test
    fun eligibilityChecksScheduleAndTaskState() {
        val task = TaskEntity(title = "Task", dueDate = 20, reminderAt = 10)
        assertTrue(task.shouldNotify(10, 10))
        assertTrue(task.shouldNotify(11, null))
        assertFalse(task.shouldNotify(9, 10))
        assertFalse(task.shouldNotify(10, 8))
        assertFalse(task.copy(reminderSent = true).shouldNotify(10, 10))
        assertFalse(task.copy(cancelled = true).shouldNotify(10, 10))
        assertFalse(task.copy(completed = true).shouldNotify(10, 10))
        assertTrue(task.copy(expiresAt = 10).shouldNotify(10, 10))
    }


    @Test
    fun `work name includes task id`() {
        assertEquals("reminder_1", ReminderScheduler.workName(1L))
        assertEquals("reminder_42", ReminderScheduler.workName(42L))
    }

    @Test
    fun `different tasks produce different work names`() {
        assertNotEquals(
            ReminderScheduler.workName(1L),
            ReminderScheduler.workName(2L)
        )
    }
}
