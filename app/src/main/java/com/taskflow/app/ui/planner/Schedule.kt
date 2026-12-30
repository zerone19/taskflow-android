package com.taskflow.app.ui.planner

import com.taskflow.app.data.model.Task
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal fun Long.format(pattern: String) =
    SimpleDateFormat(pattern, Locale.forLanguageTag("id-ID")).format(Date(this))

internal fun Long.day() = format("yyyy-MM-dd")
internal fun Long.clock() = format("HH:mm")
internal fun String.daysUntil(other: String): Int {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    return ((date.parse(other)!!.time - date.parse(this)!!.time) / 86400000L).toInt()
}

internal fun String.instant(time: String = "00:00"): Long =
    requireNotNull(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
        isLenient = false
    }.parse("$this $time")).time

internal fun Long.shift(field: Int, amount: Int) =
    Calendar.getInstance().apply { timeInMillis = this@shift; add(field, amount) }.timeInMillis

internal fun Task.deadlineDay() = dueDay ?: dueDate?.day()
internal fun Task.deadline() = dueDay?.let { it.instant().shift(Calendar.DATE, 1) - 1 } ?: dueDate
internal fun Task.autoCancelAt(): Long? =
    deadline() ?: endAt ?: planDay?.let { it.instant().shift(Calendar.DATE, 1) - 1 }
internal fun Task.isAutoCancelled(now: Long): Boolean =
    !completed && !cancelled && (autoCancelAt()?.let { it < now } == true)
internal fun Task.late(now: Long) = !completed && !cancelled && !isEvent && (deadline()?.let { it < now } == true)
internal fun Task.planned(day: String) = planDay == day ||
    (startAt != null && endAt != null && startAt.day() <= day && (endAt - 1).day() >= day)

internal fun Task.warning(items: List<Task>): String? {
    val warnings = mutableListOf<String>()
    if (startAt != null && endAt != null) {
        items.filter {
            it.id != id && !it.completed && !it.cancelled && it.startAt != null && it.endAt != null &&
                it.startAt < endAt && startAt < it.endAt
        }.forEach { warnings.add("Bentrok dengan ${it.title} · ${it.range()}") }
    }
    val limit = deadline()
    if (limit != null && (endAt ?: planDay?.instant() ?: Long.MIN_VALUE) > limit) {
        warnings.add("Pengerjaan melewati tenggat.")
    }
    return warnings.takeIf { it.isNotEmpty() }?.joinToString("\n")
}

internal fun Task.range(): String? = when {
    startAt != null && endAt != null -> {
        val pattern = if (startAt.day() == endAt.day()) "HH:mm" else "d MMM HH:mm"
        "${startAt.format("d MMM HH:mm")} – ${endAt.format(pattern)}"
    }
    planDay != null -> "${planDay.instant("12:00").format("d MMM yyyy")} · Sepanjang hari"
    else -> null
}

internal fun Task.dueLabel() = dueDay?.instant("12:00")?.format("d MMM yyyy") ?: dueDate?.format("d MMM yyyy HH:mm")

internal data class Agenda(
    val late: List<Task>, val daily: List<Task>, val sessions: List<Task>, val due: List<Task>
) {
    val count get() = late.size + daily.count { !it.isEvent } + sessions.count { !it.isEvent } + due.size
    val empty get() = late.isEmpty() && daily.isEmpty() && sessions.isEmpty() && due.isEmpty()
}

internal fun agenda(items: List<Task>, day: String, now: Long, today: Boolean): Agenda {
    val active = items.filterNot { it.completed || it.cancelled }
    val planned = active.filter { it.planned(day) }
    val remaining = active.filterNot { it.planned(day) }
    return Agenda(
        remaining.filter { today && it.late(now) }.sortedBy { it.deadline() },
        planned.filter { it.startAt == null && it.planDay != null },
        planned.filter { it.startAt != null && it.endAt != null }.sortedBy { it.startAt },
        remaining.filter { it.deadlineDay() == day && !(today && it.late(now)) }.sortedBy { it.deadline() }
    )
}

// Mark both plan and deadline. Limit session expansion to the visible date range.
internal fun List<Task>.activeDates(first: String, last: String): Set<String> = buildSet {
    for (task in this@activeDates) {
        if (task.cancelled || task.completed) continue
        task.planDay?.takeIf { it in first..last }?.let { add(it) }
        task.deadlineDay()?.takeIf { it in first..last }?.let { add(it) }
        if (task.startAt != null && task.endAt != null) {
            var day = maxOf(first, task.startAt.day())
            val end = minOf(last, (task.endAt - 1).day())
            while (day <= end) {
                add(day)
                day = day.instant("12:00").shift(Calendar.DATE, 1).day()
            }
        }
    }
}
