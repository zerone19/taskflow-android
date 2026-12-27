package com.taskflow.app.ui.planner

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.Task
import java.util.Calendar
import java.util.Locale

internal fun Context.pickDay(day: String?, choose: (String) -> Unit) {
    val cal = Calendar.getInstance()
    if (day != null) cal.timeInMillis = day.instant()
    DatePickerDialog(this, { _, y, m, d ->
        choose(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DATE)).show()
}

private fun Context.pickTime(time: String?, choose: (String) -> Unit) {
    TimePickerDialog(this, { _, h, m ->
        choose(String.format(Locale.US, "%02d:%02d", h, m))
    }, time?.take(2)?.toInt() ?: 9, time?.takeLast(2)?.toInt() ?: 0, true).show()
}

internal class Draft : ViewModel() {
    var original by mutableStateOf<Task?>(null)
    var current by mutableStateOf<Task?>(null)
    var offset by mutableStateOf<Int?>(null)
    var custom by mutableStateOf<Long?>(null)

    fun start(item: Task, defaultOffset: Int) {
        if (original != null) return
        original = item
        current = item
        val trigger = item.reminderAt
        val anchor = item.startAt ?: item.dueDate.takeIf { item.dueDay == null }
        offset = when {
            trigger != null -> listOf(0, 10, 30).find { anchor?.minus(it * 60000L) == trigger }
            item.id == 0L && anchor != null && defaultOffset >= 0 -> defaultOffset
            else -> null
        }
        if (offset == null) custom = trigger
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Choices(labels: List<String>, selected: Int, choose: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, label ->
            FilterChip(selected == i, { choose(i) }, { Text(label) },
                shape = MaterialTheme.shapes.medium, border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary))
        }
    }
}

@Composable
internal fun Confirm(title: String, message: String, yes: String, no: String,
                     dismiss: () -> Unit, accept: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) }, text = {
        Text(message, Modifier.verticalScroll(rememberScrollState()))
    }, confirmButton = { TextButton(accept) { Text(yes) } },
        dismissButton = { TextButton(dismiss) { Text(no) } })
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun Editor(seed: Task, items: List<Task>, defaultOffset: Int, saving: Boolean,
                    back: () -> Unit, save: (Task) -> Unit, draft: Draft = viewModel()) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { draft.start(seed, defaultOffset) }
    val item = draft.current ?: return
    val day = item.planDay ?: item.startAt?.day()
    val due = item.deadlineDay()
    val anchor = item.startAt ?: item.dueDate.takeIf { item.dueDay == null }
    val trigger = draft.offset?.let { anchor?.minus(it * 60000L) } ?: draft.custom
    val result = item.copy(title = item.title.trim(), reminderAt = trigger)
    var discard by remember { mutableStateOf(false) }
    var warning by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    fun leave() {
        if (!saving) {
            if (result != draft.original || draft.offset != null && trigger == null) discard = true else back()
        }
    }
    fun change(next: Task) {
        error = null
        val nextAnchor = next.startAt ?: next.dueDate.takeIf { next.dueDay == null }
        val custom = draft.custom
        if (custom != null && anchor != null && nextAnchor != null && anchor != nextAnchor) {
            draft.custom = custom + (nextAnchor - anchor)
        } else if (custom != null && day != null && next.planDay != null && day != next.planDay) {
            draft.custom = custom.shift(Calendar.DATE, day.daysUntil(next.planDay))
        }
        if (item.id == 0L && anchor == null && (next.startAt != null ||
                next.dueDate != null && next.dueDay == null) && draft.custom == null &&
                draft.offset == null && defaultOffset >= 0) draft.offset = defaultOffset
        draft.current = next
    }
    fun timed(date: String, time: String, apply: (Long) -> Unit) {
        runCatching { date.instant(time) }.onSuccess(apply).onFailure { error = "Jam lokal tidak tersedia." }
    }
    BackHandler { leave() }
    if (discard) Confirm("Buang perubahan?", "Isian belum disimpan.", "Buang perubahan",
        "Lanjut mengedit", { discard = false }, back)
    warning?.let {
        Confirm("Periksa jadwal", it, "Tetap simpan", "Ubah waktu", { warning = null }) {
            warning = null
            save(result)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton({ leave() }) { Text("Batal") }
        Button({
            error = when {
                result.title.isBlank() -> "Masukkan judul."
                item.isEvent && day == null -> "Pilih tanggal kegiatan."
                item.startAt != null && (item.endAt ?: 0) <= item.startAt -> "Akhir harus sesudah mulai."
                draft.offset != null && trigger == null -> "Pilih jam atau gunakan pengingat khusus."
                trigger != null && trigger != draft.original?.reminderAt && trigger <= System.currentTimeMillis() ->
                    "Waktu pengingat sudah lewat."
                else -> null
            }
            if (error == null) {
                warning = result.warning(items)
                if (warning == null) save(result)
            }
        }, enabled = !saving) { Text(if (saving) "Menyimpan…" else "Simpan") }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (item.id == 0L) Choices(listOf("Tugas", "Kegiatan"), if (item.isEvent) 1 else 0) {
            change(item.copy(isEvent = it == 1, dueDate = null, dueDay = null))
        }
        OutlinedTextField(item.title, { change(item.copy(title = it)) }, Modifier.fillMaxWidth(),
            label = { Text("Judul") }, singleLine = true)
        CategoryPicker(item.tags) { change(item.copy(tags = it)) }
        Panel {
            Section(Icons.Default.CalendarMonth, "Rencana")
            FlowRow {
                OutlinedButton({ ctx.pickDay(day) { date ->
                    val start = item.startAt
                    if (start == null) change(item.copy(planDay = date))
                    else timed(date, start.clock()) {
                        change(item.copy(startAt = it, endAt = it + (item.endAt!! - start)))
                    }
                } }) { Text(day?.instant()?.format("EEEE, d MMM yyyy") ?: "Pilih tanggal") }
                if (!item.isEvent && day != null) TextButton({
                    change(item.copy(planDay = null, startAt = null, endAt = null))
                }) { Text("Lepas") }
            }
            if (day != null) {
                Choices(listOf("Sepanjang hari", "Atur jam"), if (item.startAt == null) 0 else 1) {
                    if (it == 0) change(item.copy(planDay = day, startAt = null, endAt = null))
                    else if (item.startAt == null) change(item.copy(planDay = null,
                        startAt = day.instant("09:00"), endAt = day.instant("10:00")))
                }
                val start = item.startAt
                val end = item.endAt
                if (start != null && end != null) {
                    Row {
                        TextButton({ ctx.pickTime(start.clock()) { t ->
                            timed(day, t) { change(item.copy(startAt = it)) }
                        } }) { Text("Mulai ${start.clock()}") }
                        TextButton({ ctx.pickTime(end.clock()) { t ->
                            timed(end.day(), t) { change(item.copy(endAt = it)) }
                        } }) { Text("Akhir ${end.clock()}") }
                    }
                    TextButton({ ctx.pickDay(end.day()) { d ->
                        timed(d, end.clock()) { change(item.copy(endAt = it)) }
                    } }) { Text("Tanggal akhir · ${end.format("d MMM yyyy")}") }
                }
            }
            if (!item.isEvent) {
                HorizontalDivider()
                Section(Icons.Default.Flag, "Tenggat")
                FlowRow {
                    OutlinedButton({ ctx.pickDay(due) { d ->
                        if (item.dueDay == null && item.dueDate != null)
                            timed(d, item.dueDate.clock()) { change(item.copy(dueDate = it)) }
                        else change(item.copy(dueDay = d, dueDate = null))
                    } }) { Text(due?.instant()?.format("d MMM yyyy") ?: "Tambah tenggat") }
                    if (due != null) {
                        TextButton({ ctx.pickTime(item.dueDate?.clock()) { t ->
                            timed(due, t) { change(item.copy(dueDay = null, dueDate = it)) }
                        } }) { Text(if (item.dueDay == null) item.dueDate!!.clock() else "Jam") }
                        TextButton({ change(item.copy(dueDay = null, dueDate = null)) }) { Text("Hapus") }
                    }
                }
            }
        }
        Panel {
            Section(Icons.Default.Notifications, "Pengingat")
            val offsets = listOf(null, 0, 10, 30)
            Choices(listOf("Mati", "Tepat waktu", "−10 mnt", "−30 mnt", "Khusus"),
                if (draft.custom != null) 4 else offsets.indexOf(draft.offset)) { i ->
                if (i == 4) ctx.pickDay(day ?: due) { d ->
                    ctx.pickTime(draft.custom?.clock()) { t ->
                        timed(d, t) { draft.custom = it; draft.offset = null; error = null }
                    }
                } else {
                    draft.custom = null
                    draft.offset = offsets[i]
                    error = null
                }
            }
            trigger?.let { Text(it.format("EEEE, d MMM yyyy HH:mm")) }
            if (!item.isEvent) {
                HorizontalDivider()
                Section(Icons.Default.LowPriority, "Prioritas")
                Choices(listOf("Rendah", "Sedang", "Tinggi"), item.priority.ordinal) {
                    change(item.copy(priority = Priority.values()[it]))
                }
            }
        }
        OutlinedTextField(item.description, { change(item.copy(description = it)) },
            Modifier.fillMaxWidth(), label = { Text("Catatan") }, minLines = 3)
        Spacer(Modifier.height(24.dp))
    }
}
