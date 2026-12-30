package com.taskflow.app.ui.planner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlannerTimeDialog(
    title: String,
    initial: String?,
    dismiss: () -> Unit,
    confirm: (String) -> Unit
) {
    val time = rememberTimePickerState(
        initialHour = initial?.take(2)?.toIntOrNull()?.coerceIn(0, 23) ?: 9,
        initialMinute = initial?.takeLast(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0,
        is24Hour = true
    )
    val config = LocalConfiguration.current
    var typing by rememberSaveable { mutableStateOf(config.screenHeightDp < 560 || config.screenWidthDp < 328) }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(12.dp).widthIn(max = 360.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    FilledTonalIconButton(onClick = { typing = !typing }) {
                        if (typing) Icon(Icons.Default.Schedule, "Pilih lewat jam")
                        else Icon(Icons.Default.Keyboard, "Ketik waktu")
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (typing) TimeInput(state = time)
                else TimePicker(state = time, layoutType = TimePickerLayoutType.Vertical)
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = dismiss) { Text("Batal") }
                    Button(onClick = {
                        confirm(String.format(Locale.US, "%02d:%02d", time.hour, time.minute))
                    }) { Text("Terapkan") }
                }
            }
        }
    }
}
