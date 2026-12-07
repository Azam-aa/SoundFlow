package com.soundflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundflow.app.data.Schedule
import com.soundflow.app.data.SoundMode
import com.soundflow.app.ui.SystemActions
import com.soundflow.app.ui.UiState
import com.soundflow.app.ui.Upcoming
import com.soundflow.app.ui.agoText
import com.soundflow.app.ui.components.ModeChip
import com.soundflow.app.ui.components.ModeIcon
import com.soundflow.app.ui.components.ModeSelector
import com.soundflow.app.ui.components.NoticeCard
import com.soundflow.app.ui.components.NoticeLevel
import com.soundflow.app.ui.components.ScreenColumn
import com.soundflow.app.ui.components.SectionLabel
import com.soundflow.app.ui.components.SfCard
import com.soundflow.app.ui.components.SwitchRow
import com.soundflow.app.ui.components.TimeText
import com.soundflow.app.ui.dayLabel
import com.soundflow.app.ui.rememberIs24Hour
import com.soundflow.app.ui.relativeUntil
import com.soundflow.app.ui.theme.color
import com.soundflow.app.ui.theme.description
import com.soundflow.app.ui.timeText
import java.time.Instant
import java.time.ZoneId

@Composable
fun HomeScreen(
    state: UiState,
    padding: PaddingValues,
    actions: SystemActions,
    onSelectMode: (SoundMode) -> Unit,
    onToggleAutomation: (Boolean) -> Unit,
    onOpenSchedule: (Long) -> Unit,
) {
    val is24 = rememberIs24Hour()
    val now = Instant.ofEpochMilli(state.nowMillis).atZone(ZoneId.systemDefault())

    ScreenColumn(padding) {
        Text("SoundFlow", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        SystemNotices(state, actions)

        CurrentProfileCard(state, is24)

        SfCard {
            SectionLabel("Switch now")
            ModeSelector(selected = state.system.ringer, onSelect = onSelectMode)
        }

        SfCard {
            SwitchRow(
                title = "Automation",
                subtitle = if (state.settings.automationEnabled) "Schedules are running" else "Paused. No schedule will run",
                checked = state.settings.automationEnabled,
                onCheckedChange = onToggleAutomation,
            )
        }

        SfCard {
            SectionLabel("Next change")
            val next = state.next
            if (next != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ModeIcon(next.schedule.mode, size = 52.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${next.schedule.mode.label} at ${timeText(next.schedule.hour, next.schedule.minute, is24)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${dayLabel(next.at, now)} · ${relativeUntil(next.at, now)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (next.schedule.label.isNotBlank()) {
                            Text(
                                next.schedule.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = when {
                        !state.settings.automationEnabled -> "Automation is paused."
                        state.schedules.none { it.enabled } -> "No active schedules yet. Add one in the Schedules tab."
                        else -> "No upcoming changes."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SfCard {
            SectionLabel("Later today")
            if (state.laterToday.isEmpty()) {
                Text(
                    "Nothing else is scheduled today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.laterToday.forEach { item ->
                    UpcomingRow(item, is24, onClick = { onOpenSchedule(item.schedule.id) })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun UpcomingRow(item: Upcoming, is24: Boolean, onClick: () -> Unit) {
    val s: Schedule = item.schedule
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TimeText(s.hour, s.minute, is24, Modifier.padding(vertical = 4.dp))
        Column(Modifier.weight(1f)) {
            if (s.label.isNotBlank()) {
                Text(s.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        ModeChip(s.mode)
    }
}

@Composable
private fun CurrentProfileCard(state: UiState, is24: Boolean) {
    val mode = state.system.ringer
    val color = mode.color()
    val last = state.settings.lastChange
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(color.copy(alpha = 0.32f), MaterialTheme.colorScheme.surfaceContainer)
                )
            )
            .padding(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ModeIcon(mode, size = 72.dp)
                Column {
                    Text(
                        "Current profile",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(mode.label, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                    Text(
                        mode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = if (last != null) {
                    "Last change by SoundFlow: ${last.mode.label} · ${agoText(last.timeMillis, state.nowMillis)} · ${last.source}"
                } else {
                    "SoundFlow has not changed your sound mode yet."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SystemNotices(state: UiState, actions: SystemActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!state.system.policyAccess) {
            NoticeCard(
                title = "Do Not Disturb access is off",
                message = "Without it Android blocks changes to or from Silent. Normal and Vibrate may still work.",
                actionLabel = "Open settings",
                onAction = actions.openDndAccess,
            )
        }
        if (!state.system.exactAlarms) {
            NoticeCard(
                title = "Exact alarms are off",
                message = "Changes may arrive a few minutes late. Allow alarms and reminders for exact timing.",
                actionLabel = "Allow exact alarms",
                onAction = actions.openExactAlarmSettings,
            )
        }
        if (!state.system.notifications && state.settings.notifyOnChange) {
            NoticeCard(
                title = "Notifications are off",
                message = "SoundFlow cannot tell you when it changes your profile.",
                level = NoticeLevel.Info,
                actionLabel = "Fix",
                onAction = actions.fixNotifications,
            )
        }
        if (state.system.dndOn) {
            NoticeCard(
                title = "Do Not Disturb is on",
                message = "Calls and alerts can stay quiet even in Normal mode.",
                level = NoticeLevel.Info,
            )
        }
        val error = state.settings.lastError
        if (error != null) {
            NoticeCard(
                title = "Last scheduled change failed",
                message = error.message,
                level = NoticeLevel.Error,
            )
        }
    }
}
