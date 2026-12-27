package com.taskflow.app.worker

import android.content.Context
import androidx.work.Data
import androidx.work.Operation
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Menjadwalkan/membatalkan reminder per task.
 *
 * Tiap task memakai nama work unik agar jadwal task lain tidak tertimpa
 * (masalah lama: semua reminder memakai satu nama "reminder" + REPLACE).
 */
object ReminderScheduler {

    fun workName(taskId: Long): String = "${ReminderWorker.WORK_NAME}_$taskId"

    fun schedule(context: Context, taskId: Long, dueDate: Long?,
                 policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE): Operation {
        val now = System.currentTimeMillis()
        if (dueDate == null || dueDate <= now) {
            return cancel(context, taskId)
        }

        val inputData = Data.Builder()
            .putLong(ReminderWorker.KEY_TASK_ID, taskId)
            .putLong(ReminderWorker.KEY_DUE_DATE, dueDate)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(inputData)
            .setInitialDelay(dueDate - now, TimeUnit.MILLISECONDS)
            .build()

        val backup = WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(workName(taskId), policy, request)
        ReminderAlarms.update(context, taskId, dueDate)
        return backup
    }

    fun cancel(context: Context, taskId: Long): Operation {
        ReminderAlarms.update(context, taskId, null)
        return WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(workName(taskId))
    }
}
