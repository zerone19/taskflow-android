package com.taskflow.app.ui.planner

import android.content.res.Configuration
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlannerDateDialog(
    title: String,
    initial: String?,
    dismiss: () -> Unit,
    confirm: (String) -> Unit
) {
    // Material 3 represents calendar dates at midnight UTC, independent of the device zone.
    val iso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    }
    val selected = remember(initial) { iso.parse(initial ?: System.currentTimeMillis().day())?.time }
    val config = LocalConfiguration.current
    val calendarConfig = remember(config) {
        Configuration(config).apply { setLocale(Locale.forLanguageTag("id-ID")) }
    }
    CompositionLocalProvider(LocalConfiguration provides calendarConfig) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selected)
        DatePickerDialog(
            onDismissRequest = dismiss,
            confirmButton = {
                Button(
                    enabled = state.selectedDateMillis != null,
                    onClick = { state.selectedDateMillis?.let { confirm(iso.format(it)) } }
                ) { Text("Terapkan") }
            },
            dismissButton = { TextButton(onClick = dismiss) { Text("Batal") } }
        ) {
            CompositionLocalProvider(LocalConfiguration provides calendarConfig) {
                DatePicker(state = state, title = {
                    Text(title, Modifier.padding(start = 24.dp, top = 16.dp, bottom = 12.dp),
                        style = MaterialTheme.typography.titleMedium)
                })
            }
        }
    }
}
