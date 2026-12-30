package com.taskflow.app.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.Task
import java.util.Calendar

internal val priorities = listOf("Rendah", "Sedang", "Tinggi")

@Composable
private fun Month(day: String, today: String, monday: Boolean, marked: Set<String>, select: (String) -> Unit) {
    val date = day.instant("12:00")
    val cal = Calendar.getInstance().apply { timeInMillis = date; set(Calendar.DAY_OF_MONTH, 1) }
    val offset = (cal.get(Calendar.DAY_OF_WEEK) + if (monday) 5 else 6) % 7
    val length = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton({ select(date.shift(Calendar.MONTH, -1).day()) }) {
            Icon(Icons.Default.ChevronLeft, "Bulan sebelumnya")
        }
        Text(date.format("MMMM yyyy"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        TextButton({ select(today) }) { Text("Hari ini") }
        IconButton({ select(date.shift(Calendar.MONTH, 1).day()) }) {
            Icon(Icons.Default.ChevronRight, "Bulan berikutnya")
        }
    }
    val days = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
    Row {
        repeat(7) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(days[(it + if (monday) 1 else 0) % 7], style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    repeat((offset + length + 6) / 7) { week ->
        Row {
            repeat(7) { column ->
                val n = week * 7 + column - offset + 1
                if (n !in 1..length) Spacer(Modifier.weight(1f)) else {
                    val key = day.take(8) + n.toString().padStart(2, '0')
                    val colors = MaterialTheme.colorScheme
                    Box(Modifier.weight(1f).height(48.dp).clickable { select(key) }
                        .semantics {
                            selected = key == day
                            contentDescription = key
                            if (key in marked) stateDescription = "Ada agenda"
                        },
                        contentAlignment = Alignment.Center) {
                        Box(Modifier.size(38.dp).background(when (key) {
                            day -> colors.primary
                            today -> colors.secondaryContainer
                            else -> colors.surface
                        }, CircleShape), contentAlignment = Alignment.Center) {
                            Text("$n", color = when (key) {
                                day -> colors.onPrimary
                                today -> colors.onSecondaryContainer
                                else -> colors.onSurface
                            })
                        }
                        if (key in marked) Box(Modifier.align(Alignment.BottomCenter).size(5.dp)
                            .background(colors.primary, CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRow(task: Task, now: Long, plan: Plan?, open: (Task) -> Unit, toggle: (Task) -> Unit) {
    Surface(onClick = { open(task) }, shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (task.cancelled) Icon(Icons.Default.Cancel, "Cancelled", Modifier.padding(12.dp),
                tint = MaterialTheme.colorScheme.error)
            else if (task.isEvent) Icon(Icons.Default.Event, "Kegiatan", Modifier.padding(12.dp),
                tint = MaterialTheme.colorScheme.primary)
            else Checkbox(task.completed, { toggle(task) }, Modifier.semantics {
                contentDescription = if (task.completed) "Buka kembali" else "Tandai selesai"
            })
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (plan != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).background(planAccentColor(plan.colorHex), CircleShape))
                        Text(
                            buildString {
                                append(plan.name)
                                task.assignee?.let { append(" · @$it") }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                task.range()?.let { Text(it, style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary) }
                Text(task.title, style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.completed) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
                task.dueLabel()?.let {
                    val late = task.late(now)
                    Text((if (late) "Terlambat · " else "Tenggat · ") + it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val labels = listOfNotNull(if (task.isEvent) null else priorities[task.priority.ordinal]) +
                    task.tags.map { "#$it" }
                if (labels.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!task.isEvent) {
                        val tint = when (task.priority.ordinal) {
                            2 -> MaterialTheme.colorScheme.error
                            1 -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Box(Modifier.size(8.dp).background(tint, CircleShape))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(labels.joinToString("  "), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.Default.ChevronRight, null, Modifier.padding(8.dp))
        }
    }
}

@Composable
private fun OptionMenu(options: List<String>, selected: Int, choose: (Int) -> Unit) {
    var show by remember { mutableStateOf(false) }
    Box {
        TextButton({ show = true }) {
            Text(options[selected])
            Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(expanded = show, onDismissRequest = { show = false }) {
            options.forEachIndexed { index, name ->
                DropdownMenuItem(text = { Text(name) }, onClick = { choose(index); show = false })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlannerList(
    tab: Int,
    data: List<Task>,
    now: Long,
    day: String,
    monday: Boolean,
    select: (String) -> Unit,
    open: (Task) -> Unit,
    toggle: (Task) -> Unit,
    plans: List<Plan> = emptyList(),
    gap: (Long, Long) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableIntStateOf(0) }
    var priority by rememberSaveable { mutableIntStateOf(0) }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var planFilter by rememberSaveable { mutableStateOf<Long?>(null) } // null=semua, -1=tanpa plan, >0=planId
    val planById = remember(plans) { plans.associateBy { it.id } }
    val usedTags = remember(data) {
        data.filterNot { it.isEvent }.flatMap { it.tags }.distinctBy { it.lowercase() }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }
    val scroll = listOf(rememberLazyListState(), rememberLazyListState(), rememberLazyListState())
    val daily = remember(data, day, now, tab) { agenda(data, day, now, tab == 0) }
    val marked = remember(data, day, tab, monday) {
        if (tab == 2) emptySet() else {
            val window = (if (tab == 0) Period.WEEK else Period.MONTH).window(day, monday)!!
            data.activeDates(window.start, window.end)
        }
    }
    LazyColumn(state = scroll[tab], contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        fun group(label: String, rows: List<Task>) {
            if (rows.isNotEmpty()) {
                if (label.isNotEmpty()) item {
                    Section(when (label) {
                        "Terlambat" -> Icons.Default.Warning
                        "Sepanjang hari" -> Icons.Default.WbSunny
                        else -> Icons.Default.Flag
                    }, label, Modifier.padding(top = 8.dp))
                }
                items(rows, key = { it.id }) { TaskRow(it, now, it.planId?.let { id -> planById[id] }, open, toggle) }
            }
        }
        if (tab == 2) {
            item {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
                    trailingIcon = if (query.isEmpty()) null else {
                        { IconButton({ query = "" }) { Icon(Icons.Default.Close, "Hapus pencarian") } }
                    },
                    leadingIcon = { Icon(Icons.Default.Search, null) }, label = { Text("Cari tugas atau tag") })
                Spacer(Modifier.height(12.dp))
                Choices(listOf("Semua", "Belum terjadwal", "Terlambat", "Selesai"), status) { status = it }
                FlowRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    OptionMenu(listOf("Semua prioritas") + priorities, priority) { priority = it }
                    if (plans.isNotEmpty() || planFilter != null) {
                        val labels = listOf("Semua plan", "Tanpa plan") + plans.map { it.name }
                        val idx = when (planFilter) {
                            null -> 0
                            -1L -> 1
                            else -> (plans.indexOfFirst { it.id == planFilter } + 2).takeIf { it >= 2 } ?: 0
                        }
                        OptionMenu(labels, idx) { selectedIdx ->
                            planFilter = when (selectedIdx) {
                                0 -> null
                                1 -> -1L
                                else -> plans.getOrNull(selectedIdx - 2)?.id
                            }
                        }
                    }
                    if (usedTags.isNotEmpty() || category != null) {
                        // Keep the filter available when the last matching task is removed or edited.
                        val tags = (usedTags + listOfNotNull(category)).distinctBy { it.lowercase() }
                        val index = tags.indexOfFirst { it.equals(category, ignoreCase = true) } + 1
                        OptionMenu(listOf("Semua tag") + tags, index) { category = tags.getOrNull(it - 1) }
                    }
                    OptionMenu(listOf("Terbaru", "Tenggat", "Prioritas"), sort) { sort = it }
                }
            }
            val selectedTag = category
            val matches = data.filter {
                val planOk = when (planFilter) {
                    null -> true
                    -1L -> it.planId == null
                    else -> it.planId == planFilter
                }
                !it.isEvent && planOk && (selectedTag == null || it.tags.hasTag(selectedTag)) &&
                    (it.title + " " + it.description + " " + it.tags.joinToString(" "))
                    .contains(query.trim(), true) && (priority == 0 || it.priority.ordinal + 1 == priority) &&
                    when (status) {
                        1 -> !it.completed && !it.cancelled && it.planDay == null && it.startAt == null && it.deadlineDay() == null
                        2 -> it.late(now)
                        3 -> it.completed
                        else -> true
                    }
            }
            if (matches.isEmpty()) item {
                if (data.none { !it.isEvent }) EmptyPlanner(Icons.Default.Checklist, "Belum ada tugas", "Ketuk + untuk membuat tugas.")
                else EmptyPlanner(Icons.Default.SearchOff, "Tidak ada tugas yang cocok.", "Coba kata kunci atau filter lain.")
            }
            group("", when (sort) {
                1 -> matches.sortedBy { it.deadline() ?: Long.MAX_VALUE }
                2 -> matches.sortedByDescending { it.priority }
                else -> matches.sortedByDescending { it.createdAt }
            })
        } else {
            if (tab == 1) {
                item {
                    Surface(shape = MaterialTheme.shapes.large) {
                        Column(Modifier.padding(vertical = 8.dp)) { Month(day, now.day(), monday, marked, select) }
                    }
                }
                item { Text(day.instant("12:00").format("EEEE, d MMMM yyyy"), style = MaterialTheme.typography.titleMedium) }
            } else item { DayHeader(day, daily, monday, marked, select) }
            if (daily.empty) item {
                EmptyPlanner(Icons.Default.EventAvailable, "Belum ada agenda", "Ketuk + untuk menambah jadwal.")
            }
            group("Terlambat", daily.late)
            group("Sepanjang hari", daily.daily)
            if (daily.sessions.isNotEmpty()) item { Section(Icons.Default.Schedule, "Agenda", Modifier.padding(top = 8.dp)) }
            var until = 0L
            daily.sessions.forEach { task ->
                val from = until
                val start = task.startAt ?: return@forEach
                val end = task.endAt ?: return@forEach
                if (from > 0 && from < start) item {
                    TextButton({ gap(from, start) }) { Text("+  Jeda ${from.clock()} – ${start.clock()}") }
                }
                item(key = task.id) { TaskRow(task, now, task.planId?.let { id -> planById[id] }, open, toggle) }
                until = maxOf(until, end)
            }
            group("Jatuh tempo", daily.due)
        }
    }
}
