package com.taskflow.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.taskflow.app.data.local.TaskEntity
import kotlinx.coroutines.CancellationException

internal fun TaskEntity.shouldNotify(now: Long, scheduledDue: Long?): Boolean =
    !completed && !cancelled && !reminderSent && reminderAt != null && reminderAt <= now &&
        (scheduledDue == null || reminderAt == scheduledDue)


/** WorkManager worker — kirim notifikasi reminder untuk satu task yang jatuh tempo. */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, -1L)
        if (taskId == -1L) return Result.failure()

        return try {
            val due = if (inputData.keyValueMap.containsKey(KEY_DUE_DATE))
                inputData.getLong(KEY_DUE_DATE, -1L) else null
            ReminderNotifications.deliver(applicationContext, taskId, due)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Result.failure()
        } catch (e: android.database.sqlite.SQLiteException) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "reminder"
        const val CHANNEL_ID = "reminder_channel"
        const val LOUD_ALARM_CHANNEL_ID = "reminder_loud_alarm_channel"
        const val KEY_DUE_DATE = "due_date"
        const val KEY_TASK_ID = "task_id"
    }
}
