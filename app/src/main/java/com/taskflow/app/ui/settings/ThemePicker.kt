package com.taskflow.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.AppTheme
import com.taskflow.app.ui.planner.Panel
import com.taskflow.app.ui.planner.Section
import com.taskflow.app.ui.theme.scheme

@Composable
internal fun ThemePicker(selected: AppTheme, choose: (AppTheme) -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = MaterialTheme.colorScheme
    Panel {
        Section(Icons.Default.Palette, "Tema aplikasi")
        Column(Modifier.selectableGroup()) {
            AppTheme.entries.forEach { theme ->
                val active = theme == selected
                val preview = theme.scheme(dark)
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                        .background(if (active) colors.primaryContainer else Color.Transparent)
                        .selectable(active, role = Role.RadioButton) { choose(theme) }
                        .heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.background(preview.surfaceContainer, CircleShape).padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (color in listOf(preview.primary, preview.tertiary, preview.onSurfaceVariant)) {
                            Box(Modifier.size(12.dp).background(color, CircleShape))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(theme.label, style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        if (theme == AppTheme.SYSTEM) {
                            Text("Saat ini ${theme.resolve(dark).label}", style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant)
                        }
                    }
                    RadioButton(active, onClick = null)
                }
            }
        }
    }
}
