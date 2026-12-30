package com.taskflow.app.ui.planner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.ReminderType
import com.taskflow.app.data.model.Task
import java.util.Calendar

private enum class DateField(val label: String) {
    PLAN("Tanggal rencana"), END("Tanggal akhir"), DUE("Tanggal tenggat"), REMINDER("Tanggal pengingat")
}

private enum class TimeField(val label: String) {
    START("Jam mulai"), END("Jam akhir"), DUE("Jam tenggat"), REMINDER("Jam pengingat")
}

internal fun shiftCustomReminder(previous: Task, next: Task, custom: Long): Long = when {
    previous.startAt != null && next.startAt != null && previous.startAt != next.startAt ->
        custom + (next.startAt - previous.startAt)
    previous.startAt == null && next.startAt == null &&
        previous.dueDay == null && next.dueDay == null &&
        previous.dueDate != null && next.dueDate != null && previous.dueDate != next.dueDate ->
        custom + (next.dueDate - previous.dueDate)
    previous.planDay != null && next.planDay != null && previous.planDay != next.planDay ->
        custom.shift(Calendar.DATE, previous.planDay.daysUntil(next.planDay))
    else -> custom
}

internal class Draft : ViewModel() {
    var original by mutableStateOf<Task?>(null)
    var baselineReminder by mutableStateOf<Long?>(null)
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
        baselineReminder = offset?.let { anchor?.minus(it * 60000L) } ?: custom
    }

    fun hasUnsavedChanges(result: Task, trigger: Long?): Boolean {
        val baseline = original?.copy(reminderAt = baselineReminder)
        return result != baseline || (offset != null && trigger == null)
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
internal fun Editor(
    seed: Task,
    items: List<Task>,
    defaultOffset: Int,
    saving: Boolean,
    back: () -> Unit,
    save: (Task) -> Unit,
    draft: Draft = viewModel(),
    plans: List<Plan> = emptyList(),
    sections: List<PlanSection> = emptyList()
) {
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
            if (draft.hasUnsavedChanges(result, trigger)) discard = true else back()
        }
    }
    fun change(next: Task) {
        error = null
        val custom = draft.custom
        if (custom != null) {
            draft.custom = shiftCustomReminder(item, next, custom)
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
    var timeField by rememberSaveable { mutableStateOf<TimeField?>(null) }
    var reminderDay by rememberSaveable { mutableStateOf<String?>(null) }
    var dateField by rememberSaveable { mutableStateOf<DateField?>(null) }
    dateField?.let { field ->
        val initial = when (field) {
            DateField.PLAN -> day
            DateField.END -> item.endAt?.day()
            DateField.DUE -> due
            DateField.REMINDER -> draft.custom?.day() ?: day ?: due
        }
        PlannerDateDialog(field.label, initial, { dateField = null }) { date ->
            dateField = null
            val start = item.startAt
            val end = item.endAt
            when (field) {
                DateField.PLAN -> if (start == null || end == null) change(item.copy(planDay = date))
                    else timed(date, start.clock()) {
                        change(item.copy(startAt = it, endAt = it + (end - start)))
                    }
                DateField.END -> if (end != null) timed(date, end.clock()) { change(item.copy(endAt = it)) }
                DateField.DUE -> if (item.dueDay == null && item.dueDate != null)
                    timed(date, item.dueDate.clock()) { change(item.copy(dueDate = it)) }
                    else change(item.copy(dueDay = date, dueDate = null))
                DateField.REMINDER -> {
                    reminderDay = date
                    timeField = TimeField.REMINDER
                }
            }
        }
    }
    timeField?.let { field ->
        val date = when (field) {
            TimeField.START -> day
            TimeField.END -> item.endAt?.day()
            TimeField.DUE -> due
            TimeField.REMINDER -> reminderDay
        }
        val initial = when (field) {
            TimeField.START -> item.startAt
            TimeField.END -> item.endAt
            TimeField.DUE -> item.dueDate
            TimeField.REMINDER -> draft.custom
        }
        if (date != null) PlannerTimeDialog(field.label, initial?.clock(), { timeField = null }) { time ->
            timeField = null
            timed(date, time) { value ->
                when (field) {
                    TimeField.START -> change(item.copy(startAt = value))
                    TimeField.END -> change(item.copy(endAt = value))
                    TimeField.DUE -> change(item.copy(dueDay = null, dueDate = value))
                    TimeField.REMINDER -> {
                        draft.custom = value
                        draft.offset = null
                        error = null
                    }
                }
            }
        }
    }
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
                trigger != null && (item.id == 0L || trigger != draft.original?.reminderAt) &&
                    trigger <= System.currentTimeMillis() ->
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
            val event = it == 1
            if (event != item.isEvent) {
                change(if (event) item.copy(isEvent = true, dueDate = null, dueDay = null) else item.copy(isEvent = false))
            }
        }
        OutlinedTextField(item.title, { change(item.copy(title = it)) }, Modifier.fillMaxWidth(),
            label = { Text("Judul") }, singleLine = true)
        if (plans.isNotEmpty() || item.planId != null) {
            val chosenPlan = plans.find { it.id == item.planId }
            val planSections = remember(sections, item.planId) {
                if (item.planId == null) emptyList() else sections.filter { it.planId == item.planId }
            }
            var planMenu by remember { mutableStateOf(false) }
            Panel {
                Section(Icons.Default.Flag, "Plan & bagian")
                Box {
                    OutlinedButton({ planMenu = true }) {
                        if (chosenPlan != null) {
                            Box(Modifier.size(10.dp).background(planAccentColor(chosenPlan.colorHex), CircleShape))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(chosenPlan?.name ?: "Tanpa plan")
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                    DropdownMenu(expanded = planMenu, onDismissRequest = { planMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Tanpa plan") },
                            onClick = {
                                planMenu = false
                                change(item.copy(planId = null, sectionId = null, assignee = null))
                            }
                        )
                        plans.forEach { plan ->
                            DropdownMenuItem(
                                text = { Text("${plan.name} · ${plan.kind.label}") },
                                onClick = {
                                    planMenu = false
                                    val same = plan.id == item.planId
                                    change(
                                        item.copy(
                                            planId = plan.id,
                                            sectionId = if (same) item.sectionId else null,
                                            assignee = if (plan.kind == PlanKind.COLLABORATION) item.assignee else null
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
                if (chosenPlan != null && planSections.isNotEmpty()) {
                    val labels = listOf("Tanpa bagian") + planSections.map { it.name }
                    val idx = planSections.indexOfFirst { it.id == item.sectionId } + 1
                    Choices(labels, idx) { selectedIdx ->
                        change(item.copy(sectionId = planSections.getOrNull(selectedIdx - 1)?.id))
                    }
                }
                if (chosenPlan != null && chosenPlan.kind == PlanKind.COLLABORATION) {
                    HorizontalDivider()
                    Section(Icons.Default.Groups, "Penanggung jawab")
                    if (chosenPlan.members.isNotEmpty()) {
                        val memberChoices = listOf("Tidak ada") + chosenPlan.members
                        val idx = chosenPlan.members.indexOfFirst { it.equals(item.assignee, ignoreCase = true) } + 1
                        Choices(memberChoices, idx) { selectedIdx ->
                            change(item.copy(assignee = chosenPlan.members.getOrNull(selectedIdx - 1)))
                        }
                    } else {
                        OutlinedTextField(
                            value = item.assignee.orEmpty(),
                            onValueChange = { change(item.copy(assignee = it.takeIf { s -> s.isNotBlank() })) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Nama penanggung jawab (opsional)") },
                            singleLine = true
                        )
                    }
                }
            }
        }
        CategoryPicker(item.tags) { change(item.copy(tags = it)) }
        Panel {
            Section(Icons.Default.CalendarMonth, "Rencana")
            FlowRow {
                OutlinedButton({ dateField = DateField.PLAN }) { Text(day?.instant("12:00")?.format("EEEE, d MMM yyyy") ?: "Pilih tanggal") }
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
                        TextButton({ timeField = TimeField.START }) { Text("Mulai ${start.clock()}") }
                        TextButton({ timeField = TimeField.END }) { Text("Akhir ${end.clock()}") }
                    }
                    TextButton({ dateField = DateField.END }) { Text("Tanggal akhir · ${end.format("d MMM yyyy")}") }
                }
            }
            if (!item.isEvent) {
                HorizontalDivider()
                Section(Icons.Default.Flag, "Tenggat")
                FlowRow {
                    OutlinedButton({ dateField = DateField.DUE }) { Text(due?.instant("12:00")?.format("d MMM yyyy") ?: "Tambah tenggat") }
                    if (due != null) {
                        TextButton({ timeField = TimeField.DUE }) { Text(if (item.dueDay == null) item.dueDate?.clock() ?: "Jam" else "Jam") }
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
                if (i == 4) dateField = DateField.REMINDER
                else {
                    draft.custom = null
                    draft.offset = offsets[i]
                    error = null
                }
            }
            trigger?.let { Text(it.format("EEEE, d MMM yyyy HH:mm")) }
            HorizontalDivider()
            Section(
                if (item.reminderType == ReminderType.LOUD_ALARM) Icons.Default.Alarm
                else Icons.Default.NotificationsActive,
                "Mode alert"
            )
            Choices(ReminderType.entries.map { it.label }, item.reminderType.ordinal) { idx ->
                change(item.copy(reminderType = ReminderType.entries[idx]))
            }
            if (item.reminderType == ReminderType.LOUD_ALARM) {
                val reminderActive = draft.offset != null || draft.custom != null
                Text(
                    if (reminderActive) {
                        "Berbunyi keras berulang memakai saluran alarm dan getar kuat sampai dimatikan."
                    } else {
                        "Pilih waktu pengingat di atas agar mode alarm keras aktif saat jadwal tiba."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
