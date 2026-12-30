package com.taskflow.app.ui.planner

import android.content.Context
import androidx.compose.runtime.*
import com.taskflow.app.worker.ReminderScheduler
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.EmptyPlanRepository
import com.taskflow.app.data.repository.PlanRepository
import com.taskflow.app.data.repository.TaskDeletion
import com.taskflow.app.data.repository.TaskRepository
import com.taskflow.app.data.update.UpdateCheckState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class PlannerViewModel : ViewModel() {
    var items by mutableStateOf<List<Task>?>(null)
        private set
    var plans by mutableStateOf<List<Plan>>(emptyList())
        private set
    var sections by mutableStateOf<List<PlanSection>>(emptyList())
        private set
    var failed by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var deleted by mutableStateOf<TaskDeletion?>(null)
    var seed by mutableStateOf<Task?>(null)
    var planSeed by mutableStateOf<Plan?>(null)
    var updateState by mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle)
        private set
    private var observation: Job? = null
    private var planObservation: Job? = null
    private var updateJob: Job? = null

    private var scheduled = emptyMap<Long, Long>()
    private var sync: Job? = null
    private val queue = Mutex()

    // Diff by ID and trigger so editing one item cannot replace unrelated work.
    fun reconcile(context: Context, data: List<Task>, enabled: Boolean, refresh: Boolean,
                  onSynced: ((String) -> Unit)? = null, changedId: Long? = null): Job {
        val app = context.applicationContext
        return reconcileWith(data, enabled, refresh, onSynced, changedId) { id, target ->
            withContext(Dispatchers.IO) {
                ReminderScheduler.schedule(app, id, target).result.get()
            }
        }
    }

    internal fun reconcileWith(
        data: List<Task>,
        enabled: Boolean,
        refresh: Boolean,
        onSynced: ((String) -> Unit)? = null,
        changedId: Long? = null,
        now: () -> Long = System::currentTimeMillis,
        schedule: suspend (Long, Long?) -> Unit
    ): Job {
        val active = data.mapNotNull { item ->
            item.reminderAt?.takeIf { enabled && !item.completed && !item.cancelled }?.let { item.id to it }
        }.toMap()
        val previous = sync
        val job = viewModelScope.launch {
            previous?.join()
            val current = now()
            val desired = active.filterValues { it > current }
            val ids = if (changedId == null) scheduled.keys + desired.keys else setOf(changedId)
            var failures = 0
            val result = scheduled.toMutableMap()
            for (id in ids) {
                val target = desired[id]
                // WorkManager may still be delivering a past trigger.
                if (target == null && active[id] == scheduled[id] && changedId == null) continue
                if (!refresh && changedId == null && target == scheduled[id]) continue
                try {
                    schedule(id, target)
                    if (target == null) result.remove(id) else result[id] = target
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failures++
                }
            }
            scheduled = result
            if (failures > 0) {
                val message = "Gagal memperbarui $failures pengingat. Coba lagi di Pengaturan."
                if (onSynced != null) onSynced(message) else error = message
            } else onSynced?.invoke(if (desired.isEmpty()) "Tidak ada pengingat mendatang."
                else "${desired.size} pengingat dijadwalkan ulang.")
        }
        sync = job
        return job
    }

    fun observe(repo: TaskRepository, planRepo: PlanRepository = EmptyPlanRepository) {
        if (observation?.isActive != true) {
            failed = false
            observation = viewModelScope.launch {
                repo.getAllTasks().catch { failed = true }.collect { items = it }
            }
        }
        if (planObservation?.isActive != true) {
            planObservation = viewModelScope.launch {
                launch { planRepo.getAllPlans().catch { }.collect { plans = it } }
                launch { planRepo.getAllSections().catch { }.collect { sections = it } }
            }
        }
    }

    fun write(block: suspend () -> Unit) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                queue.withLock { block() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "Perubahan gagal. Coba lagi."
            } finally {
                saving = false
            }
        }
    }

    // Serialize quick toggles/subtask edits so rapid taps are never dropped.
    fun enqueue(block: suspend () -> Unit): Job = viewModelScope.launch {
        try {
            queue.withLock { block() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = "Perubahan gagal. Coba lagi."
        }
    }

    fun autoCancelExpired(data: List<Task>, now: Long, update: suspend (Task) -> Unit): Job? {
        val expired = data.filter { it.isAutoCancelled(now) }
        if (expired.isEmpty()) return null
        return enqueue {
            for (task in expired) {
                update(task)
            }
        }
    }

    fun markOffline() {
        updateJob?.cancel()
        updateState = UpdateCheckState.Offline
    }

    fun checkForUpdates(checker: suspend () -> UpdateCheckState, force: Boolean = false) {
        if (!force && (updateState is UpdateCheckState.Checking ||
                updateState is UpdateCheckState.UpdateAvailable ||
                updateState is UpdateCheckState.UpToDate)) return
        updateJob?.cancel()
        updateState = UpdateCheckState.Checking
        updateJob = viewModelScope.launch {
            updateState = try {
                checker()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                UpdateCheckState.Error("Tidak dapat memeriksa pembaruan sekarang.")
            }
        }
    }
}
