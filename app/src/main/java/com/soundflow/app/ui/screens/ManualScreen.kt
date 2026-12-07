package com.soundflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundflow.app.data.SoundMode
import com.soundflow.app.ui.SystemActions
import com.soundflow.app.ui.UiState
import com.soundflow.app.ui.components.ModeIcon
import com.soundflow.app.ui.components.NoticeCard
import com.soundflow.app.ui.components.NoticeLevel
import com.soundflow.app.ui.components.ScreenColumn
import com.soundflow.app.ui.components.ScreenTitle
import com.soundflow.app.ui.theme.color
import com.soundflow.app.ui.theme.description

@Composable
fun ManualScreen(
    state: UiState,
    padding: PaddingValues,
    actions: SystemActions,
    onSelectMode: (SoundMode) -> Unit,
) {
    ScreenColumn(padding) {
        ScreenTitle("Sound", "Change the profile right now")

        if (!state.system.policyAccess) {
            NoticeCard(
                title = "Silent is locked",
                message = "Android needs Do Not Disturb access before an app can switch to or from Silent.",
                actionLabel = "Open settings",
                onAction = actions.openDndAccess,
            )
        }
        if (state.system.dndOn) {
            NoticeCard(
                title = "Do Not Disturb is on",
                message = "Calls and alerts can stay quiet even in Normal mode.",
                level = NoticeLevel.Info,
            )
        }

        SoundMode.displayOrder.forEach { mode ->
            ModeRow(
                mode = mode,
                selected = state.system.ringer == mode,
                onClick = { onSelectMode(mode) },
            )
        }

        Text(
            "A manual change stays in place until the next schedule runs.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun ModeRow(mode: SoundMode, selected: Boolean, onClick: () -> Unit) {
    val color = mode.color()
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer)
            .border(2.dp, if (selected) color else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ModeIcon(mode, size = 56.dp, filled = selected)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(mode.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                mode.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = "Active", tint = color)
        }
    }
}
