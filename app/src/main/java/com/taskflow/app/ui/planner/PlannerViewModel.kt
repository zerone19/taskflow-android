package com.taskflow.app.ui.planner

import android.content.Context
import androidx.compose.runtime.*
import com.taskflow.app.worker.ReminderScheduler
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.TaskDeletion
import com.taskflow.app.data.repository.TaskRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal class PlannerViewModel : ViewModel() {
    var items by mutableStateOf<List<Task>?>(null)
        private set
    var failed by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var deleted by mutableStateOf<TaskDeletion?>(null)
    var seed by mutableStateOf<Task?>(null)
    private var observation: Job? = null

    private var scheduled = emptyMap<Long, Long>()
    private var sync: Job? = null

    // Diff by ID and trigger so editing one item cannot replace unrelated work.
    fun reconcile(context: Context, data: List<Task>, enabled: Boolean, refresh: Boolean,
                  onSynced: ((String) -> Unit)? = null) {
        val app = context.applicationContext
        val now = System.currentTimeMillis()
        val active = data.mapNotNull { item ->
            item.reminderAt?.takeIf { enabled && !item.completed && !item.cancelled }?.let { item.id to it }
        }.toMap()
        val previous = sync
        sync = viewModelScope.launch {
            previous?.join()
            val desired = active.filterValues { it > now }
            val ids = scheduled.keys + desired.keys
            var failures = 0
            val result = scheduled.toMutableMap()
            for (id in ids) {
                val target = desired[id]
                // WorkManager may still be delivering a past trigger.
                if (target == null && active[id] == scheduled[id]) continue
                if (!refresh && target == scheduled[id]) continue
                try {
                    withContext(Dispatchers.IO) {
                        ReminderScheduler.schedule(app, id, target).result.get()
                    }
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
    }

    fun observe(repo: TaskRepository) {
        if (observation?.isActive == true) return
        failed = false
        observation = viewModelScope.launch {
            repo.getAllTasks().catch { failed = true }.collect { items = it }
        }
    }

    fun write(block: suspend () -> Unit) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "Perubahan gagal. Coba lagi."
            } finally {
                saving = false
            }
        }
    }
}
