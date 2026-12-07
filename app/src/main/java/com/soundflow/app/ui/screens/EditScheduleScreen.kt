@file:OptIn(ExperimentalMaterial3Api::class)

package com.soundflow.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundflow.app.data.Days
import com.soundflow.app.data.Schedule
import com.soundflow.app.data.SoundMode
import com.soundflow.app.ui.SystemActions
import com.soundflow.app.ui.UiState
import com.soundflow.app.ui.components.DaySelector
import com.soundflow.app.ui.components.ModeSelector
import com.soundflow.app.ui.components.NoticeCard
import com.soundflow.app.ui.components.ScreenColumn
import com.soundflow.app.ui.components.SectionLabel
import com.soundflow.app.ui.components.SfCard
import com.soundflow.app.ui.components.SwitchRow
import com.soundflow.app.ui.components.TimeText
import com.soundflow.app.ui.daysSummary
import com.soundflow.app.ui.rememberIs24Hour
import java.time.LocalTime

const val NEW_SCHEDULE_ID = -1L

@Composable
fun EditScheduleScreen(
    scheduleId: Long,
    state: UiState,
    padding: PaddingValues,
    actions: SystemActions,
    onSave: (Schedule) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val isNew = scheduleId == NEW_SCHEDULE_ID
    val existing = state.schedules.firstOrNull { it.id == scheduleId }

    if (!isNew && existing == null) {
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            if (!state.loaded) CircularProgressIndicator() else Text("This schedule no longer exists.")
        }
        return
    }

    val is24 = rememberIs24Hour()
    val defaultHour = remember { (LocalTime.now().hour + 1) % 24 }
    var hour by rememberSaveable { mutableIntStateOf(existing?.hour ?: defaultHour) }
    var minute by rememberSaveable { mutableIntStateOf(existing?.minute ?: 0) }
    var mode by rememberSaveable { mutableStateOf(existing?.mode ?: SoundMode.SILENT) }
    var days by rememberSaveable { mutableIntStateOf(existing?.daysMask ?: Days.ALL) }
    var label by rememberSaveable { mutableStateOf(existing?.label ?: "") }
    var enabled by rememberSaveable { mutableStateOf(existing?.enabled ?: true) }
    var showPicker by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    ScreenColumn(padding) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                if (isNew) "New schedule" else "Edit schedule",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        SfCard(onClick = { showPicker = true }) {
            SectionLabel("Time")
            TimeText(hour, minute, is24, style = MaterialTheme.typography.displayMedium)
            Text(
                "Tap to change",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SfCard {
            SectionLabel("Sound mode")
            ModeSelector(selected = mode, onSelect = { mode = it })
        }
        if (mode == SoundMode.SILENT && !state.system.policyAccess) {
            NoticeCard(
                title = "Silent needs Do Not Disturb access",
                message = "This schedule will fail until you allow it.",
                actionLabel = "Open settings",
                onAction = actions.openDndAccess,
            )
        }

        SfCard {
            SectionLabel("Repeat")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = days == Days.ALL,
                    onClick = { days = Days.ALL },
                    label = { Text("Every day") },
                )
                FilterChip(
                    selected = days == Days.WEEKDAYS,
                    onClick = { days = Days.WEEKDAYS },
                    label = { Text("Weekdays") },
                )
                FilterChip(
                    selected = days == Days.WEEKENDS,
                    onClick = { days = Days.WEEKENDS },
                    label = { Text("Weekends") },
                )
            }
            DaySelector(mask = days, onChange = { days = it })
            Text(
                daysSummary(days),
                style = MaterialTheme.typography.bodySmall,
                color = if (days == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SfCard {
            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 40) label = it },
                label = { Text("Name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SwitchRow(
                title = "Enabled",
                subtitle = "Turn off to keep the schedule without running it",
                checked = enabled,
                onCheckedChange = { enabled = it },
            )
        }

        Button(
            onClick = {
                onSave(
                    Schedule(
                        id = existing?.id ?: 0L,
                        label = label.trim(),
                        hour = hour,
                        minute = minute,
                        mode = mode,
                        daysMask = days,
                        enabled = enabled,
                    )
                )
                onBack()
            },
            enabled = days != 0,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text("Save schedule", style = MaterialTheme.typography.titleMedium)
        }

        if (existing != null) {
            OutlinedButton(
                onClick = { showDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                Text("  Delete schedule")
            }
        }
    }

    if (showPicker) {
        val pickerState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = is24,
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    hour = pickerState.hour
                    minute = pickerState.minute
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = pickerState) },
        )
    }

    if (showDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete this schedule?") },
            text = { Text("It will stop running and cannot be restored.") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    onDelete(existing.id)
                    onBack()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } },
        )
    }
}
