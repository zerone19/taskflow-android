package com.taskflow.app.ui.planner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryPicker(tags: List<String>, onApply: (List<String>) -> Unit) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    Surface(
        onClick = { draft = tags.joinToString(", ") },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.AutoMirrored.Filled.Label, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text("Tag kategori", style = MaterialTheme.typography.titleMedium)
                if (tags.isNotEmpty()) Text(tags.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (tags.isEmpty()) "Pilih" else "Ubah",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
    val input = draft ?: return
    val selected = remember(input) { parseTags(input) }
    AlertDialog(
        onDismissRequest = { draft = null },
        title = { Text("Pilih kategori") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(input, { draft = it }, Modifier.fillMaxWidth(),
                    label = { Text("Tag pilihan") },
                    supportingText = { Text("Pilih beberapa kategori atau ketik tag sendiri, pisahkan dengan koma.") })
                categoryGroups.forEach { (group, categories) ->
                    Text(group, Modifier.padding(top = 12.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { tag ->
                            val active = selected.hasTag(tag)
                            FilterChip(
                                selected = active,
                                onClick = { draft = selected.toggleTag(tag) },
                                label = { Text(tag) },
                                leadingIcon = if (active) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                                } else null,
                                shape = MaterialTheme.shapes.medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button({ onApply(selected); draft = null }) { Text("Terapkan") }
        },
        dismissButton = { TextButton({ draft = null }) { Text("Batal") } }
    )
}
