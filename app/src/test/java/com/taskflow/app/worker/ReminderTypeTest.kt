package com.taskflow.app.worker

import com.taskflow.app.data.local.toDomain
import com.taskflow.app.data.local.toEntity
import com.taskflow.app.data.model.ReminderType
import com.taskflow.app.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTypeTest {

    @Test
    fun defaultReminderTypeIsNotification() {
        val task = Task(title = "Belajar")
        assertEquals(ReminderType.NOTIFICATION, task.reminderType)
        assertEquals(ReminderWorker.CHANNEL_ID, ReminderNotifications.channelIdFor(task))
        assertEquals(ReminderWorker.CHANNEL_ID, ReminderNotifications.channelIdFor(null))
    }

    @Test
    fun loudAlarmRoundTripsThroughEntityAndSelectsAlarmChannel() {
        val task = Task(title = "Bangun pagi", reminderType = ReminderType.LOUD_ALARM)
        val entity = task.toEntity()
        assertEquals("LOUD_ALARM", entity.reminderType)
        val domain = entity.toDomain()
        assertEquals(ReminderType.LOUD_ALARM, domain.reminderType)
        assertEquals(ReminderWorker.LOUD_ALARM_CHANNEL_ID, ReminderNotifications.channelIdFor(domain))
    }

    @Test
    fun unknownReminderTypeFallsBackToNotification() {
        val entity = Task(title = "Tugas lama").toEntity().copy(reminderType = "UNKNOWN_MODE")
        assertEquals(ReminderType.NOTIFICATION, entity.toDomain().reminderType)
    }
}
