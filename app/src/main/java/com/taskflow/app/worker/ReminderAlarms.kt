package com.taskflow.app.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.net.toUri
import androidx.work.*
import com.taskflow.app.data.local.TaskDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

internal object ReminderAlarms {
    fun available(context: Context): Boolean = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun update(context: Context, id: Long, due: Long?) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            data = "taskflow://reminder/$id".toUri()
            putExtra(ReminderWorker.KEY_DUE_DATE, due ?: 0L)
        }
        if (due == null) {
            val existing = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            if (existing != null) {
                manager.cancel(existing)
                existing.cancel()
            }
            return
        }
        val alarm = PendingIntent.getBroadcast(context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (available(context)) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, alarm)
                return
            } catch (_: SecurityException) {
                // Access can be revoked between checking it and setting the alarm.
                Log.w("TaskFlow", "Exact alarm unavailable, scheduling an inexact alarm")
            }
        }
        // WorkManager alone is deferred during Doze. Android may batch this alarm.
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, alarm)
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.lastPathSegment?.toLongOrNull() ?: return
        val due = intent.getLongExtra(ReminderWorker.KEY_DUE_DATE, -1)
        if (due <= 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(8000) { ReminderNotifications.deliver(context.applicationContext, id, due) }
            } catch (e: Exception) {
                Log.w("TaskFlow", "Alarm delivery deferred to WorkManager", e)
            } finally {
                pending.finish()
            }
        }
    }
}

class ReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val replace = when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> false
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> true
            else -> return
        }
        val request = OneTimeWorkRequestBuilder<ReminderRestoreWorker>()
            .setInputData(workDataOf(ReminderRestoreWorker.KEY_REPLACE to replace))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "restore_reminders",
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request
        )
    }
}

class ReminderRestoreWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (ReminderNotifications.access(ctx) != ReminderAccess.READY) return Result.success()
        val policy = if (inputData.getBoolean(KEY_REPLACE, false)) {
            ExistingWorkPolicy.REPLACE
        } else {
            ExistingWorkPolicy.KEEP
        }
        return try {
            val tasks = TaskDatabase.getDatabase(ctx).taskDao().getAllTasks().first()
            for (task in tasks) {
                val due = task.reminderAt ?: continue
                if (!task.completed && !task.cancelled && !task.reminderSent && due > System.currentTimeMillis()) {
                    // Keep existing persistent work on boot/update, replace delays after clock or zone shifts.
                    withContext(Dispatchers.IO) {
                        ReminderScheduler.schedule(ctx, task.id, due, policy).result.get()
                    }
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_REPLACE = "replace_work"
    }
}
