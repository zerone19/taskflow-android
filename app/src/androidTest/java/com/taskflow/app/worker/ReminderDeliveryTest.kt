package com.taskflow.app.worker

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.net.toUri
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import com.taskflow.app.data.local.TaskDatabase
import com.taskflow.app.data.local.TaskEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class ReminderDeliveryTest {
    @Test fun standardModeRegistersAnIdleAlarmAsWellAsWork() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("testDelivery") == "true")
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(ReminderAlarms.available(ctx))
        val dao = TaskDatabase.getDatabase(ctx).taskDao()
        val due = System.currentTimeMillis() + 120000
        val item = TaskEntity(title = "Uji alarm standar", reminderAt = due)
        val id = dao.insertTask(item)
        val intent = Intent(ctx, ReminderAlarmReceiver::class.java).apply {
            data = "taskflow://reminder/$id".toUri()
        }
        fun pending() = PendingIntent.getBroadcast(ctx, 0, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        try {
            assertNull(pending())
            ReminderScheduler.schedule(ctx, id, due).result.get()
            assertNotNull(pending())
            val work = WorkManager.getInstance(ctx).getWorkInfosForUniqueWork(ReminderScheduler.workName(id)).get()
            assertEquals(1, work.count { !it.state.isFinished })
        } finally {
            ReminderScheduler.cancel(ctx, id).result.get()
            pending()?.cancel()
            dao.deleteTask(item.copy(id = id))
        }
    }

    @Test fun restoreAndDeliverByExactAlarmWithoutBackup() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("accessState") == "exact")
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(ReminderAlarms.available(ctx))
        val manager = ctx.getSystemService(NotificationManager::class.java)
        val dao = TaskDatabase.getDatabase(ctx).taskDao()
        val due = System.currentTimeMillis() + 20000
        val item = TaskEntity(title = "Uji pemulihan alarm", reminderAt = due)
        val id = dao.insertTask(item)
        val wm = WorkManager.getInstance(ctx)
        try {
            val restore = OneTimeWorkRequestBuilder<ReminderRestoreWorker>().build()
            wm.enqueue(restore).result.get()
            withTimeout(15000) {
                while (wm.getWorkInfoById(restore.id).get()?.state != WorkInfo.State.SUCCEEDED) delay(200)
            }
            wm.cancelUniqueWork(ReminderScheduler.workName(id)).result.get()
            assertTrue(System.currentTimeMillis() < due)
            withTimeout(60000) {
                while (dao.getTaskById(id)?.reminderSent != true) delay(250)
            }
            val posted = manager.activeNotifications.single { it.id == id.toInt() }
            assertTrue(posted.postTime >= due)
            manager.cancel(id.toInt())
            ReminderNotifications.deliver(ctx, id, due)
            assertFalse(manager.activeNotifications.any { it.id == id.toInt() })
        } finally {
            ReminderScheduler.cancel(ctx, id).result.get()
            manager.cancel(id.toInt())
            dao.deleteTask(item.copy(id = id))
        }
    }

    // Opt in only on a disposable emulator. The worker uses the application database.
    @Test fun replacedAlarmDeliversOneNotificationWithContentIntent() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("testDelivery") == "true")
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val manager = ctx.getSystemService(NotificationManager::class.java)
        assertTrue(manager.areNotificationsEnabled())
        val dao = TaskDatabase.getDatabase(ctx).taskDao()
        val start = System.currentTimeMillis()
        val initial = TaskEntity(title = "Uji pengingat lokal", reminderAt = start + 60000)
        val id = dao.insertTask(initial)
        val item = initial.copy(id = id, reminderAt = start + 10000)
        try {
            ReminderScheduler.schedule(ctx, id, initial.reminderAt).result.get()
            assertEquals(1, dao.updatePreservingReminder(item))
            ReminderScheduler.schedule(ctx, id, item.reminderAt).result.get()
            val work = WorkManager.getInstance(ctx)
            val name = ReminderScheduler.workName(id)
            assertEquals(1, work.getWorkInfosForUniqueWork(name).get().count { !it.state.isFinished })
            withTimeout(60000) {
                while (dao.getTaskById(id)?.reminderSent != true) delay(250)
            }
            val notification = manager.activeNotifications.single { it.id == id.toInt() }
            assertTrue(notification.postTime >= item.reminderAt!!)
            assertEquals(item.title, notification.notification.extras.getString("android.title"))
            assertNotNull(notification.notification.contentIntent)
        } finally {
            ReminderScheduler.cancel(ctx, id).result.get()
            manager.cancel(id.toInt())
            dao.deleteTask(item)
        }
    }
}
