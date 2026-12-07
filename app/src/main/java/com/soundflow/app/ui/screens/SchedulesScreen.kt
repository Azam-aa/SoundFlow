package com.soundflow.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundflow.app.data.Schedule
import com.soundflow.app.ui.UiState
import com.soundflow.app.ui.components.ModeChip
import com.soundflow.app.ui.components.NoticeCard
import com.soundflow.app.ui.components.NoticeLevel
import com.soundflow.app.ui.components.ScreenColumn
import com.soundflow.app.ui.components.ScreenTitle
import com.soundflow.app.ui.components.SfCard
import com.soundflow.app.ui.components.TimeText
import com.soundflow.app.ui.daysSummary
import com.soundflow.app.ui.rememberIs24Hour

@Composable
fun SchedulesScreen(
    state: UiState,
    padding: PaddingValues,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onToggle: (Schedule, Boolean) -> Unit,
    onToggleAutomation: (Boolean) -> Unit,
) {
    val is24 = rememberIs24Hour()
    Box(Modifier.fillMaxSize()) {
        ScreenColumn(padding) {
            val count = state.schedules.size
            ScreenTitle(
                "Schedules",
                if (count == 0) "Nothing scheduled yet" else if (count == 1) "1 schedule" else "$count schedules",
            )

            if (!state.settings.automationEnabled) {
                NoticeCard(
                    title = "Automation is paused",
                    message = "Schedules are saved but none will run until you turn automation back on.",
                    level = NoticeLevel.Info,
                    actionLabel = "Turn on",
                    onAction = { onToggleAutomation(true) },
                )
            }

            if (state.loaded && state.schedules.isEmpty()) {
                SfCard {
                    Text("No schedules yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Add one to switch to Silent at night and back to Normal in the morning.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            state.schedules.forEach { schedule ->
                SfCard(onClick = { onEdit(schedule.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TimeText(
                            schedule.hour,
                            schedule.minute,
                            is24,
                            Modifier.weight(1f),
                            MaterialTheme.typography.headlineLarge,
                        )
                        Switch(
                            checked = schedule.enabled,
                            onCheckedChange = { onToggle(schedule, it) },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModeChip(schedule.mode)
                        if (schedule.label.isNotBlank()) {
                            Text(schedule.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                    }
                    Text(
                        daysSummary(schedule.daysMask),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(80.dp))
        }

        ExtendedFloatingActionButton(
            onClick = onAdd,
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("New schedule") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(padding)
                .padding(20.dp),
        )
    }
}
