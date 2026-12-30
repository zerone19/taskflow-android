package com.taskflow.app.ui.planner

import com.taskflow.app.data.model.Task
import java.util.Calendar

internal enum class ScheduleStatus(val label: String) {
    UPCOMING("Coming Up"), COMPLETED("Completed"), CANCELLED("Cancelled")
}

internal fun Task.scheduleDay() = planDay ?: startAt?.day() ?: deadlineDay()

internal fun Task.scheduleStatus() = when {
    cancelled -> ScheduleStatus.CANCELLED
    completed -> ScheduleStatus.COMPLETED
    else -> ScheduleStatus.UPCOMING
}

internal enum class Period(val label: String, val field: Int) {
    DAY("Hari", Calendar.DATE),
    WEEK("Minggu", Calendar.WEEK_OF_YEAR),
    MONTH("Bulan", Calendar.MONTH),
    ALL("Semua", Calendar.YEAR)
}

internal data class DateWindow(val start: String, val end: String, val label: String)

internal fun Period.window(anchor: String, monday: Boolean): DateWindow? {
    if (this == Period.ALL) return null
    val date = anchor.instant("12:00")
    return when (this) {
        Period.DAY -> DateWindow(anchor, anchor, date.format("EEE, d MMM yyyy"))
        Period.WEEK -> {
            val weekday = Calendar.getInstance().apply { timeInMillis = date }.get(Calendar.DAY_OF_WEEK)
            val first = if (monday) Calendar.MONDAY else Calendar.SUNDAY
            val from = date.shift(Calendar.DATE, -((weekday - first + 7) % 7))
            val to = from.shift(Calendar.DATE, 6)
            val pattern = if (from.day().take(4) == to.day().take(4)) "d MMM" else "d MMM yyyy"
            DateWindow(from.day(), to.day(), "${from.format(pattern)} – ${to.format("d MMM yyyy")}")
        }
        Period.MONTH -> {
            val start = anchor.take(7) + "-01"
            val end = start.instant("12:00").shift(Calendar.MONTH, 1).shift(Calendar.DATE, -1)
            DateWindow(start, end.day(), date.format("MMMM yyyy"))
        }
        Period.ALL -> null
    }
}

internal data class ScheduleEntry(val task: Task, val day: String, val status: ScheduleStatus)

internal class ActivityStats(tasks: List<Task>, window: DateWindow?) {
    val entries = tasks.mapNotNull { task ->
        val day = task.scheduleDay() ?: return@mapNotNull null
        if (window != null && day !in window.start..window.end) return@mapNotNull null
        ScheduleEntry(task, day, task.scheduleStatus())
    }.sortedWith(compareByDescending<ScheduleEntry> { it.day }.thenBy { it.task.startAt ?: it.task.dueDate })

    fun visibleEntries(filter: ScheduleStatus?, today: String): List<ScheduleEntry> {
        if (filter == null) return entries
        val matching = entries.filter { it.status == filter }
        if (filter != ScheduleStatus.UPCOMING) return matching
        // Keep overdue items in their existing newest-first order.
        val (upcoming, overdue) = matching.partition { it.day >= today }
        return upcoming.sortedBy { it.day } + overdue
    }

    val counts = entries.groupingBy { it.status }.eachCount()
    val total get() = entries.size
    val completed get() = counts[ScheduleStatus.COMPLETED] ?: 0
}
