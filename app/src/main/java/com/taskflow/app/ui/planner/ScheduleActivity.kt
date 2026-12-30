package com.taskflow.app.ui.planner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanStatus
import com.taskflow.app.data.model.Task
import kotlin.math.roundToInt

import com.taskflow.app.data.model.AppTheme
import com.taskflow.app.ui.theme.LocalAppTheme

@Composable
private fun chartColors(): Map<ScheduleStatus, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (LocalAppTheme.current) {
        AppTheme.LIGHT, AppTheme.DARK -> mapOf(
            ScheduleStatus.UPCOMING to scheme.primary,
            ScheduleStatus.COMPLETED to Color(0xFF3084C9),
            ScheduleStatus.CANCELLED to Color(0xFFDB507C)
        )
        AppTheme.MONOCHROME -> mapOf(
            ScheduleStatus.UPCOMING to Color(0xFF999999),
            ScheduleStatus.COMPLETED to Color.White,
            ScheduleStatus.CANCELLED to Color(0xFF606060)
        )
        else -> mapOf(
            ScheduleStatus.UPCOMING to scheme.primary,
            ScheduleStatus.COMPLETED to scheme.tertiary,
            ScheduleStatus.CANCELLED to scheme.secondary
        )
    }
}

@Composable
private fun CompletionChart(stats: ActivityStats, modifier: Modifier) {
    val colors = chartColors()
    val track = MaterialTheme.colorScheme.outlineVariant
    val percent = if (stats.total == 0) 0 else (100.0 * stats.completed / stats.total).roundToInt()
    Box(modifier.aspectRatio(1f).clearAndSetSemantics {
        contentDescription = "${stats.completed} dari ${stats.total} jadwal terlaksana"
    }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = size.minDimension * .098f
            val inset = Offset(width / 2, width / 2)
            val bounds = Size(size.width - width, size.height - width)
            val stroke = Stroke(width)
            if (stats.total == 0) drawArc(track, 0f, 360f, false, inset, bounds, style = stroke)
            var angle = -90f
            stats.counts.toSortedMap().forEach { (status, count) ->
                val sweep = count * 360f / stats.total
                val gap = if (stats.counts.size == 1) 0f else minOf(3f, sweep / 4)
                drawArc(colors.getValue(status), angle + gap / 2, sweep - gap, false, inset, bounds, style = stroke)
                angle += sweep
            }
        }
        Text(if (stats.total == 0) "—" else "$percent%", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Summary(stats: ActivityStats, filter: ScheduleStatus?, onFilter: (ScheduleStatus?) -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("${stats.completed} dari ${stats.total} jadwal terlaksana", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompletionChart(stats, Modifier.weight(1f).widthIn(max = 160.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1.45f)) {
                    ScheduleStatus.entries.forEach { status ->
                        val chosen = filter == status
                        val bg = if (chosen) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
                        Row(Modifier.fillMaxWidth().background(bg, MaterialTheme.shapes.small)
                            .clickable { onFilter(if (chosen) null else status) }
                            .semantics { selected = chosen }
                            .heightIn(min = 48.dp).padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Dot(status)
                            Text(status.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text((stats.counts[status] ?: 0).toString(), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Dot(status: ScheduleStatus) {
    Box(Modifier.size(10.dp).background(chartColors().getValue(status), CircleShape))
    Spacer(Modifier.width(8.dp))
}

@Composable
internal fun ScheduleActivity(
    tasks: List<Task>,
    today: String,
    monday: Boolean,
    open: (Task) -> Unit,
    plans: List<Plan> = emptyList(),
    onOpenPlan: (Long) -> Unit = {}
) {
    var period by rememberSaveable { mutableStateOf(Period.WEEK) }
    var anchor by rememberSaveable { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf<ScheduleStatus?>(null) }
    var planFilter by rememberSaveable { mutableStateOf<Long?>(null) } // null=semua, -1=tanpa plan, >0=planId
    var planMenuOpen by remember { mutableStateOf(false) }
    val planById = remember(plans) { plans.associateBy { it.id } }
    val scopedTasks = remember(tasks, planFilter) {
        when (planFilter) {
            null -> tasks
            -1L -> tasks.filter { it.planId == null }
            else -> tasks.filter { it.planId == planFilter }
        }
    }
    val day = anchor ?: today
    val activePeriod = if (filter == ScheduleStatus.UPCOMING) Period.ALL else period
    val window = remember(activePeriod, day, monday) { activePeriod.window(day, monday) }

    val stats = remember(scopedTasks, window) { ActivityStats(scopedTasks, window) }
    val visible = remember(stats, filter, today) { stats.visibleEntries(filter, today) }
    var pickingDay by rememberSaveable { mutableStateOf(false) }
    if (pickingDay) PlannerDateDialog("Tanggal aktivitas", day, { pickingDay = false }) {
        anchor = it
        pickingDay = false
    }
    fun step(n: Int) {
        anchor = day.instant("12:00").shift(period.field, n).day()
    }
    LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Choices(Period.entries.map { it.label }, activePeriod.ordinal) {
                period = Period.entries[it]
                filter = null
            }
            if (plans.isNotEmpty() || planFilter != null) {
                val activeLabel = when (planFilter) {
                    null -> "Semua plan"
                    -1L -> "Tanpa plan"
                    else -> planById[planFilter]?.name ?: "Semua plan"
                }
                Box {
                    TextButton({ planMenuOpen = true }) {
                        Text(activeLabel)
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                    DropdownMenu(expanded = planMenuOpen, onDismissRequest = { planMenuOpen = false }) {
                        DropdownMenuItem(text = { Text("Semua plan") }, onClick = { planFilter = null; planMenuOpen = false })
                        DropdownMenuItem(text = { Text("Tanpa plan") }, onClick = { planFilter = -1L; planMenuOpen = false })
                        plans.forEach { plan ->
                            DropdownMenuItem(text = { Text(plan.name) }, onClick = { planFilter = plan.id; planMenuOpen = false })
                        }
                    }
                }
            }
            if (window != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ step(-1) }) { Icon(Icons.Default.ChevronLeft, "Periode sebelumnya") }
                    TextButton({ pickingDay = true }, Modifier.weight(1f)) { Text(window.label) }
                    IconButton({ step(1) }) { Icon(Icons.Default.ChevronRight, "Periode berikutnya") }
                }
                if (anchor != null && today !in window.start..window.end) {
                    TextButton({ anchor = null }) { Text("Kembali ke periode ini") }
                }
            }
        }
        item { Summary(stats, filter) { filter = it } }
        val activePlans = plans.filter { it.status == PlanStatus.ACTIVE }
        if (planFilter == null && activePlans.isNotEmpty()) {
            item {
                Panel {
                    Section(Icons.Default.Flag, "Perkembangan Plan")
                    activePlans.forEach { plan ->
                        val prog = plan.progressFrom(tasks)
                        val accent = planAccentColor(plan.colorHex)
                        Column(
                            Modifier.fillMaxWidth().clickable { onOpenPlan(plan.id) }.padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(10.dp).background(accent, CircleShape))
                                    Text(plan.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                                Text(
                                    "${prog.completed}/${prog.countable}" + (prog.percent?.let { " · $it%" } ?: ""),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { prog.fraction },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                color = accent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Section(Icons.AutoMirrored.Filled.EventNote, "Daftar jadwal", Modifier.weight(1f))
                if (filter != null) TextButton({ filter = null }) { Text("Tampilkan semua") }
            }
            Text(
                if (filter == ScheduleStatus.UPCOMING)
                    "Semua tanggal, mulai dari hari ini. Jadwal yang sudah lewat ada di akhir."
                else "Ketuk Coming Up untuk melihat jadwal aktif dari semua tanggal.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (visible.isEmpty()) item {
            EmptyPlanner(Icons.Default.Insights, if (filter != null) "Tidak ada jadwal dengan status ini." else "Belum ada jadwal pada periode ini.")
        }
        items(visible, key = { it.task.id }) { entry ->
            val task = entry.task
            val itemPlan = task.planId?.let { planById[it] }
            Surface(onClick = { open(task) }, shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (itemPlan != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(8.dp).background(planAccentColor(itemPlan.colorHex), CircleShape))
                                Text(itemPlan.name, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                        Text(task.range() ?: "Tenggat · ${task.dueLabel()}", style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Dot(entry.status)
                            Text(entry.status.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Icon(Icons.Default.ChevronRight, null)
                }
            }
        }
    }
}
