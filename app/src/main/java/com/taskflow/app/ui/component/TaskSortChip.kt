package com.taskflow.app.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taskflow.app.ui.home.TaskSort
import com.taskflow.app.ui.theme.SpaceMD
import com.taskflow.app.ui.theme.SpaceSM
import com.taskflow.app.ui.theme.SpaceXS

/**
 * TaskSortChip — sort option (Newest / Oldest / Priority / Due Date) dengan label + icon.
 * Mengikuti DESIGN.md "FilterChip & AssistChip": h-8 (32dp), rounded-lg,
 * selected: bg-primary-container, text-on-primary; unselected: bg-surface-container,
 * text-on-surface-variant.
 */
@Composable
fun TaskSortChip(
    sort: TaskSort,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = SpaceMD, vertical = SpaceMD),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when (sort) {
                TaskSort.NEWEST -> Icons.Filled.ArrowUpward
                TaskSort.OLDEST -> Icons.Filled.ArrowDownward
                TaskSort.PRIORITY_HIGH_FIRST -> Icons.Filled.Schedule
                TaskSort.DUE_DATE -> Icons.Filled.CalendarMonth
            },
            contentDescription = sort.label,
            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(SpaceXS))
        Text(
            text = sort.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1
        )
    }
}
