package com.taskflow.app.ui.planner

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.Subtask
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.SubtaskRepository

@Composable
internal fun Detail(task: Task, children: SubtaskRepository, edit: () -> Unit, toggle: () -> Unit,
                    changeCancellation: () -> Unit, remove: () -> Unit, write: (suspend () -> Unit) -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    var cancel by remember { mutableStateOf(false) }
    if (cancel) Confirm("Batalkan jadwal?", "${task.title} tetap tercatat di Activity. Pengingat akan dinonaktifkan.",
        "Ya, batalkan", "Kembali", { cancel = false }) { cancel = false; changeCancellation() }
    if (confirm) Confirm("Hapus ${task.title}?", "Semua subtugas juga akan dihapus.",
        "Ya, hapus", "Batal", { confirm = false }) { confirm = false; remove() }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel {
            Section(if (task.isEvent) Icons.Default.Event else Icons.Default.Checklist,
                if (task.isEvent) "Kegiatan" else "Tugas")
            Text(task.title, style = MaterialTheme.typography.headlineSmall)
            Text(task.range() ?: "Tanpa rencana", color = MaterialTheme.colorScheme.primary)
            task.dueLabel()?.let { Text("Tenggat · $it") }
            if (task.cancelled) Text("Cancelled", color = MaterialTheme.colorScheme.error)
            else if (!task.completed) task.reminderAt?.let { Text("Pengingat · ${it.format("d MMM yyyy HH:mm")}") }
            if (!task.isEvent) Text("Prioritas · ${priorities[task.priority.ordinal]}")
            if (task.tags.isNotEmpty()) Text(task.tags.joinToString("  ") { "#$it" })
            if (task.description.isNotBlank()) Text(task.description)
        }
        Button(edit, Modifier.fillMaxWidth()) { Text("Edit atau pindah jadwal") }
        if (task.cancelled) {
            OutlinedButton(changeCancellation, Modifier.fillMaxWidth()) { Text("Aktifkan kembali") }
        } else {
            OutlinedButton(toggle, Modifier.fillMaxWidth()) {
                Text(if (task.completed) "Buka kembali" else "Tandai selesai")
            }
            if (!task.completed && task.scheduleDay() != null) {
                TextButton({ cancel = true }) { Text("Batalkan jadwal") }
            }
        }
        if (!task.isEvent) {
            HorizontalDivider()
            Section(Icons.Default.Checklist, "Subtugas")
            val list by remember(task.id) { children.getSubtasksForTask(task.id) }.collectAsState(emptyList())
            list.forEach { child ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(child.completed, { checked ->
                        write { children.updateSubtask(child.copy(completed = checked)) }
                    })
                    Text(child.title)
                }
            }
            var text by rememberSaveable { mutableStateOf("") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(text, { text = it }, Modifier.weight(1f), label = { Text("Subtugas baru") })
                TextButton({
                    val title = text.trim()
                    write {
                        children.insertSubtask(Subtask(taskId = task.id, title = title))
                        text = ""
                    }
                }, enabled = text.isNotBlank()) { Text("Tambah") }
            }
        }
        TextButton({ confirm = true }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
    }
}
