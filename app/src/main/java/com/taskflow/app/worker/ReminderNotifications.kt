package com.taskflow.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.data.local.TaskDatabase
import com.taskflow.app.data.local.toDomain
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.Task
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class ReminderAccess { APP_BLOCKED, CHANNEL_BLOCKED, READY }

internal object ReminderNotifications {
    private val delivery = Mutex()

    fun access(context: Context): ReminderAccess {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return ReminderAccess.APP_BLOCKED
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return ReminderAccess.APP_BLOCKED
        if (Build.VERSION.SDK_INT >= 26) {
            val id = ReminderWorker.CHANNEL_ID
            if (manager.getNotificationChannel(id) == null) {
                val channel = NotificationChannel(id, context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH)
                channel.description = context.getString(R.string.reminder_channel_description)
                manager.createNotificationChannel(channel)
            }
            val channel = manager.getNotificationChannel(id)
            if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE)
                return ReminderAccess.CHANNEL_BLOCKED
        }
        return ReminderAccess.READY
    }

    // Both triggers run in this process. Check the persisted flag inside the lock.
    suspend fun deliver(context: Context, id: Long, scheduled: Long?) = delivery.withLock {
        val db = TaskDatabase.getDatabase(context)
        val dao = db.taskDao()
        val task = dao.getTaskById(id) ?: return@withLock
        val due = task.reminderAt ?: return@withLock
        if (!task.shouldNotify(System.currentTimeMillis(), scheduled)) return@withLock
        val planName = task.planId?.let { db.planDao().getPlanById(it)?.name }
        if (post(context, task.toDomain(), planName)) dao.markReminderSent(id, due)
    }

    fun test(context: Context): Boolean = post(context, null, null)

    private fun post(context: Context, task: Task?, planName: String?): Boolean {
        if (access(context) != ReminderAccess.READY) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            if (task != null) {
                action = Intent.ACTION_VIEW
                data = "taskflow://task/${task.id}".toUri()
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val id = task?.id?.toInt() ?: -1
        val priority = when (task?.priority) {
            Priority.HIGH, null -> NotificationCompat.PRIORITY_HIGH
            Priority.MEDIUM -> NotificationCompat.PRIORITY_DEFAULT
            Priority.LOW -> NotificationCompat.PRIORITY_LOW
        }
        val notification = NotificationCompat.Builder(context, ReminderWorker.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task?.title ?: "Tes pengingat TaskFlow")
            .setContentText(
                when {
                    task == null -> "Notifikasi pengingat sudah aktif."
                    planName != null -> "${if (task.isEvent) "Pengingat kegiatan" else "Pengingat tugas"} · $planName"
                    task.isEvent -> "Pengingat kegiatan"
                    else -> "Pengingat tugas"
                }
            )
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setOnlyAlertOnce(task != null)
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return false
        return try {
            context.getSystemService(NotificationManager::class.java).notify(id, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
