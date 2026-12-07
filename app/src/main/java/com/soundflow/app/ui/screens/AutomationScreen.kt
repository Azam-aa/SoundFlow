package com.soundflow.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundflow.app.ui.SystemActions
import com.soundflow.app.ui.UiState
import com.soundflow.app.ui.components.NoticeCard
import com.soundflow.app.ui.components.NoticeLevel
import com.soundflow.app.ui.components.ScreenColumn
import com.soundflow.app.ui.components.ScreenTitle
import com.soundflow.app.ui.components.SectionLabel
import com.soundflow.app.ui.components.SfCard
import com.soundflow.app.ui.components.StatusRow
import com.soundflow.app.ui.components.SwitchRow

@Composable
fun AutomationScreen(
    state: UiState,
    padding: PaddingValues,
    actions: SystemActions,
    onToggleAutomation: (Boolean) -> Unit,
    onToggleNotify: (Boolean) -> Unit,
) {
    ScreenColumn(padding) {
        ScreenTitle("Automation", "Control how schedules run")

        SfCard {
            SwitchRow(
                title = "Run schedules",
                subtitle = "Master switch for every schedule",
                checked = state.settings.automationEnabled,
                onCheckedChange = onToggleAutomation,
            )
            SwitchRow(
                title = "Notify on change",
                subtitle = "Show a quiet notice when a schedule changes the profile",
                checked = state.settings.notifyOnChange,
                onCheckedChange = onToggleNotify,
            )
        }

        SfCard {
            SectionLabel("Access")
            StatusRow(
                title = "Do Not Disturb access",
                detail = if (state.system.policyAccess) "Granted. Silent mode can be used."
                else "Not granted. Needed to switch to or from Silent.",
                ok = state.system.policyAccess,
                actionLabel = if (state.system.policyAccess) null else "Open",
                onAction = actions.openDndAccess,
            )
            StatusRow(
                title = "Exact alarms",
                detail = if (state.system.exactAlarms) "Allowed. Changes run on the minute."
                else "Not allowed. Changes use a fallback and can be a few minutes late.",
                ok = state.system.exactAlarms,
                actionLabel = if (state.system.exactAlarms) null else "Allow",
                onAction = actions.openExactAlarmSettings,
            )
            StatusRow(
                title = "Notifications",
                detail = if (state.system.notifications) "Allowed" else "Blocked. You will not see change notices.",
                ok = state.system.notifications,
                actionLabel = if (state.system.notifications) null else "Fix",
                onAction = actions.fixNotifications,
            )
        }

        if (state.system.dndOn) {
            NoticeCard(
                title = "Do Not Disturb is on",
                message = "Android can keep calls and alerts quiet even when SoundFlow sets Normal mode.",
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

        if (Build.MANUFACTURER.equals("samsung", ignoreCase = true)) {
            NoticeCard(
                title = "Samsung battery settings",
                message = "Open app settings then Battery and choose Unrestricted. " +
                    "Also make sure SoundFlow is not listed under Sleeping apps or Deep sleeping apps.",
                level = NoticeLevel.Info,
                actionLabel = "Open app settings",
                onAction = actions.openAppSettings,
            )
        }

        SfCard {
            SectionLabel("How it works")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Bullet("Schedules are stored on the phone and run with the app closed.")
                Bullet("They are re-armed after a restart or an app update.")
                Bullet("Clock and time zone changes are handled. Missed changes are not replayed.")
                Bullet("If two schedules share a time the newer one wins.")
                Bullet("Force stopping the app cancels alarms. Open SoundFlow once to restore them.")
            }
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Text(
        "•  $text",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Normal,
    )
}
