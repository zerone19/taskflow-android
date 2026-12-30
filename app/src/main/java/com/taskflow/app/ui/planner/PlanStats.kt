package com.taskflow.app.ui.planner

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.Task
import kotlin.math.roundToInt

internal data class PlanProgress(
    val completed: Int,
    val active: Int,
    val cancelled: Int
) {
    val countable: Int get() = completed + active
    val total: Int get() = completed + active + cancelled
    val percent: Int? get() = if (countable == 0) null else (100.0 * completed / countable).roundToInt()
    val fraction: Float get() = if (countable == 0) 0f else completed.toFloat() / countable.toFloat()
}

internal fun List<Task>.planProgress(): PlanProgress {
    var completed = 0
    var active = 0
    var cancelled = 0
    for (task in this) {
        when {
            task.cancelled -> cancelled++
            task.completed -> completed++
            else -> active++
        }
    }
    return PlanProgress(completed = completed, active = active, cancelled = cancelled)
}

internal fun Plan.progressFrom(allTasks: List<Task>): PlanProgress =
    allTasks.filter { it.planId == id }.planProgress()

internal fun Plan.memberCounts(allTasks: List<Task>): Map<String, Int> {
    val planActive = allTasks.filter { it.planId == id && !it.completed && !it.cancelled }
    return members.associateWith { member ->
        planActive.count { it.assignee.equals(member, ignoreCase = true) }
    }
}

internal data class PlanIconChoice(val key: String, val label: String, val icon: ImageVector)

internal val planIconChoices = listOf(
    PlanIconChoice("flag", "Target", Icons.Default.Flag),
    PlanIconChoice("school", "Kuliah", Icons.Default.School),
    PlanIconChoice("work", "Kerja", Icons.Default.Work),
    PlanIconChoice("code", "Kode", Icons.Default.Code),
    PlanIconChoice("group", "Tim", Icons.Default.Groups),
    PlanIconChoice("flight", "Perjalanan", Icons.Default.Flight),
    PlanIconChoice("fitness", "Sehat", Icons.Default.FitnessCenter),
    PlanIconChoice("build", "Proyek", Icons.Default.Build),
    PlanIconChoice("star", "Favorit", Icons.Default.Star)
)

internal val planColorChoices = listOf(
    "Ungu" to 0xFF6735E8L,
    "Teal" to 0xFF0D9488L,
    "Biru" to 0xFF2563EBL,
    "Oranye" to 0xFFEA580CL,
    "Merah muda" to 0xFFDB2777L,
    "Hijau" to 0xFF16A34AL
)

internal fun planIconFor(key: String): ImageVector =
    planIconChoices.firstOrNull { it.key == key }?.icon ?: Icons.Default.Flag

internal fun planAccentColor(colorHex: Long): Color = Color(colorHex)
