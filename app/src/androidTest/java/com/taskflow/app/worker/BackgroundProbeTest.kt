package com.taskflow.app.worker

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import com.taskflow.app.data.local.TaskDatabase
import com.taskflow.app.data.local.TaskEntity
import com.taskflow.app.data.local.toDomain
import com.taskflow.app.ui.planner.PlannerViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

// On a disposable emulator only. Finish instrumentation before the alarm fires so
// the system must start the receiver without an activity or an instrumentation process.
class BackgroundProbeTest {
    @Test fun armAlarmWithoutWorker() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("backgroundProbe") == "true")
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        check(ReminderNotifications.access(ctx) == ReminderAccess.READY)
        val dao = TaskDatabase.getDatabase(ctx).taskDao()
        val due = System.currentTimeMillis() + 35000
        val task = TaskEntity(title = "Uji latar belakang TaskFlow", reminderAt = due)
        val id = dao.insertTask(task)
        val model = PlannerViewModel()
        model.reconcile(ctx, listOf(task.copy(id = id).toDomain()), enabled = true,
            refresh = false, changedId = id).join()
        check(model.error == null)
        WorkManager.getInstance(ctx).cancelUniqueWork(ReminderScheduler.workName(id)).result.get()
        println("TaskFlow id=$id due=$due exact=${ReminderAlarms.available(ctx)}")
    }
}
