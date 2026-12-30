package com.taskflow.app.worker

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.data.local.TaskDatabase
import com.taskflow.app.data.local.toDomain
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.ReminderType
import com.taskflow.app.data.model.Task
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class ReminderAccess { APP_BLOCKED, CHANNEL_BLOCKED, READY }

internal object ReminderNotifications {
    private val delivery = Mutex()
    private val ALARM_VIBRATION = longArrayOf(0, 600, 300, 600, 300, 800)

    internal fun channelIdFor(task: Task?): String =
        if (task?.reminderType == ReminderType.LOUD_ALARM) ReminderWorker.LOUD_ALARM_CHANNEL_ID
        else ReminderWorker.CHANNEL_ID

    private fun alarmSoundUri(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    private fun ensureChannels(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < 26) return
        if (manager.getNotificationChannel(ReminderWorker.CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                ReminderWorker.CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.description = context.getString(R.string.reminder_channel_description)
            manager.createNotificationChannel(channel)
        }
        if (manager.getNotificationChannel(ReminderWorker.LOUD_ALARM_CHANNEL_ID) == null) {
            val alarmAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val alarmChannel = NotificationChannel(
                ReminderWorker.LOUD_ALARM_CHANNEL_ID,
                context.getString(R.string.reminder_alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.reminder_alarm_channel_description)
                enableVibration(true)
                vibrationPattern = ALARM_VIBRATION
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                setSound(alarmSoundUri(), alarmAttrs)
            }
            manager.createNotificationChannel(alarmChannel)
        }
    }

    fun access(context: Context): ReminderAccess {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return ReminderAccess.APP_BLOCKED
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return ReminderAccess.APP_BLOCKED
        if (Build.VERSION.SDK_INT >= 26) {
            ensureChannels(context, manager)
            val channel = manager.getNotificationChannel(ReminderWorker.CHANNEL_ID)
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
        val manager = context.getSystemService(NotificationManager::class.java)
        val loud = task?.reminderType == ReminderType.LOUD_ALARM
        val channelId = channelIdFor(task)
        if (access(context) != ReminderAccess.READY) return false
        if (Build.VERSION.SDK_INT >= 26) {
            val targetChannel = manager.getNotificationChannel(channelId)
            if (targetChannel == null || targetChannel.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            if (task != null) {
                action = Intent.ACTION_VIEW
                data = "taskflow://task/${task.id}".toUri()
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val id = task?.id?.toInt() ?: -1
        val priority = when {
            loud -> NotificationCompat.PRIORITY_MAX
            task?.priority == Priority.HIGH || task == null -> NotificationCompat.PRIORITY_HIGH
            task.priority == Priority.MEDIUM -> NotificationCompat.PRIORITY_DEFAULT
            else -> NotificationCompat.PRIORITY_LOW
        }
        val builder = NotificationCompat.Builder(context, channelId)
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
            .setCategory(if (loud) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setOnlyAlertOnce(task != null && !loud)
            .setAutoCancel(true)
        if (loud) {
            val dismissIntent = Intent(context, ReminderDismissReceiver::class.java).apply {
                putExtra(ReminderDismissReceiver.EXTRA_NOTIFICATION_ID, id)
            }
            val dismissPending = PendingIntent.getBroadcast(
                context,
                id,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setSound(alarmSoundUri())
                .setVibrate(ALARM_VIBRATION)
                .addAction(R.drawable.ic_notification, "Matikan alarm", dismissPending)
        }
        val notification = builder.build().apply {
            if (loud) {
                flags = flags or Notification.FLAG_INSISTENT
            }
        }
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return false
        return try {
            manager.notify(id, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

class ReminderDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, Int.MIN_VALUE)
        if (id == Int.MIN_VALUE) return
        context.getSystemService(NotificationManager::class.java).cancel(id)
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
