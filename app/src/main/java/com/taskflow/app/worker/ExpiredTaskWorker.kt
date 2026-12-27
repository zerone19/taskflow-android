package com.taskflow.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

// Old WorkManager requests can still instantiate this class after upgrade.
class ExpiredTaskWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = Result.success()

    companion object {
        const val WORK_NAME = "expired_task_cleanup"
    }
}
