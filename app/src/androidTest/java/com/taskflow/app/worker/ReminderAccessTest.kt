package com.taskflow.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.taskflow.app.MainActivity
import com.taskflow.app.data.local.TaskDatabase
import com.taskflow.app.data.local.TaskEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

// Opt-in only. Use a disposable AVD with a fresh app install per permission state.
class ReminderAccessTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun permissionScreen() {
        val state = InstrumentationRegistry.getArguments().getString("accessState")
        assumeTrue(state in listOf("denied", "ready", "exact"))
        val ctx = ui.activity.applicationContext
        val manager = ctx.getSystemService(NotificationManager::class.java)
        ui.waitUntil(15000) {
            ui.onAllNodesWithContentDescription("Pengaturan").fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithContentDescription("Pengaturan").performClick()
        ui.onNodeWithText("Izin & pengingat").performClick()
        if (state == "denied") {
            ui.onNodeWithText("Aktifkan notifikasi").assertIsDisplayed()
            ui.onNodeWithText("Tes notifikasi").assertDoesNotExist()
            assertFalse(ReminderNotifications.test(ctx))
        } else {
            ui.onNodeWithText("Notifikasi diizinkan").assertIsDisplayed()
            ui.onNodeWithText(if (state == "exact") "Akses tersedia" else "Mode standar")
                .performScrollTo().assertIsDisplayed()
        }
        if (Build.VERSION.SDK_INT >= 26) {
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            File(ctx.cacheDir, "access-$state.png").outputStream().use {
                image.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        if (state != "denied") {
            try {
                ui.onNodeWithText("Tes notifikasi").performScrollTo().performClick()
                ui.waitUntil(8000) { manager.activeNotifications.any { it.id == -1 } }
                ui.onNodeWithText("Sinkronkan pengingat mendatang").performScrollTo().performClick()
                ui.waitUntil(12000) { ui.onAllNodesWithText("Tidak ada pengingat mendatang.").fetchSemanticsNodes().isNotEmpty() }
            } finally {
                manager.cancel(-1)
            }
        }
    }
}

class BlockedChannelTest {
    @Test fun blockedChannelDoesNotMarkReminderSent() = runBlocking {
        assumeTrue(Build.VERSION.SDK_INT >= 26 &&
            InstrumentationRegistry.getArguments().getString("accessState") == "blocked")
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = ctx.getSystemService(NotificationManager::class.java)
        assertTrue(manager.areNotificationsEnabled())
        manager.createNotificationChannel(NotificationChannel(ReminderWorker.CHANNEL_ID,
            "Pengingat", NotificationManager.IMPORTANCE_NONE))
        assertEquals(ReminderAccess.CHANNEL_BLOCKED, ReminderNotifications.access(ctx))
        val dao = TaskDatabase.getDatabase(ctx).taskDao()
        val item = TaskEntity(title = "Kanal diblokir", reminderAt = System.currentTimeMillis())
        val id = dao.insertTask(item)
        try {
            ReminderNotifications.deliver(ctx, id, item.reminderAt)
            assertEquals(false, dao.getTaskById(id)?.reminderSent)
            assertFalse(manager.activeNotifications.any { it.id == id.toInt() })
        } finally {
            dao.deleteTask(item.copy(id = id))
        }
    }
}
