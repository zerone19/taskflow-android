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
        if (due == null || !available(context)) {
            val existing = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            if (existing != null) manager.cancel(existing)
            return
        }
        val alarm = PendingIntent.getBroadcast(context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, alarm)
        } catch (_: SecurityException) {
            // Permission can change during scheduling. WorkManager remains queued.
            Log.w("TaskFlow", "Exact alarm unavailable")
        }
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
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> Unit
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ->
                if (!ReminderAlarms.available(context)) return
            else -> return
        }
        WorkManager.getInstance(context).enqueueUniqueWork("restore_reminders",
            ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<ReminderRestoreWorker>().build())
    }
}

class ReminderRestoreWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (ReminderNotifications.access(ctx) != ReminderAccess.READY) return Result.success()
        return try {
            val tasks = TaskDatabase.getDatabase(ctx).taskDao().getAllTasks().first()
            for (task in tasks) {
                val due = task.reminderAt ?: continue
                if (!task.completed && !task.cancelled && !task.reminderSent && due > System.currentTimeMillis()) {
                    // Keep existing persistent work, including work that is just about to run.
                    ReminderScheduler.schedule(ctx, task.id, due, ExistingWorkPolicy.KEEP).result.get()
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
