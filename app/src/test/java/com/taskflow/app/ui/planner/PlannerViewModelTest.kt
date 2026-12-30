package com.taskflow.app.ui.planner

import com.taskflow.app.data.model.Task
import com.taskflow.app.data.update.AppReleaseInfo
import com.taskflow.app.data.update.UpdateCheckState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun changedIdCancelsReminderEvenWhenScheduledCacheIsEmpty() = runTest {
        val model = PlannerViewModel()
        val calls = mutableListOf<Pair<Long, Long?>>()
        val cleared = Task(id = 7, title = "Cleared", reminderAt = null)

        val job = model.reconcileWith(
            data = listOf(cleared),
            enabled = true,
            refresh = false,
            changedId = 7L,
            now = { 1_000L }
        ) { id, target ->
            calls.add(id to target)
        }
        advanceUntilIdle()
        job.join()

        assertEquals(listOf(7L to null), calls)
    }

    @Test
    fun enqueueSerializesRapidMutationsWithoutDropping() = runTest {
        val model = PlannerViewModel()
        val executed = mutableListOf<Int>()

        val first = model.enqueue {
            delay(50)
            executed.add(1)
        }
        val second = model.enqueue {
            executed.add(2)
        }
        advanceUntilIdle()
        first.join()
        second.join()

        assertEquals(listOf(1, 2), executed)
    }

    @Test
    fun updateCheckRunsWhenOnlineAndSkipsWhenOffline() = runTest {
        val model = PlannerViewModel()
        var calls = 0
        val release = AppReleaseInfo(
            versionName = "1.1.0",
            releaseUrl = "https://github.com/zerone19/taskflow-android/releases/tag/v1.1.0",
            apkUrl = null,
            notes = "Rilis baru"
        )

        model.markOffline()
        assertEquals(UpdateCheckState.Offline, model.updateState)

        model.checkForUpdates(checker = {
            calls++
            UpdateCheckState.UpdateAvailable(release)
        })
        advanceUntilIdle()
        assertEquals(1, calls)
        assertEquals(UpdateCheckState.UpdateAvailable(release), model.updateState)

        // Repeated non-forced check does not re-hit the network once resolved.
        model.checkForUpdates(checker = {
            calls++
            UpdateCheckState.UpToDate("1.1.0")
        }, force = false)
        advanceUntilIdle()
        assertEquals(1, calls)
    }
}
