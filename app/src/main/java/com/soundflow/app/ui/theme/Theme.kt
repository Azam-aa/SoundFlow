package com.soundflow.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.soundflow.app.R
import com.soundflow.app.data.SoundMode

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8C9BFF),
    onPrimary = Color(0xFF0B1020),
    primaryContainer = Color(0xFF2A3470),
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFF9AA4C2),
    background = Color(0xFF0B1020),
    onBackground = Color(0xFFF2F4FA),
    surface = Color(0xFF0B1020),
    onSurface = Color(0xFFF2F4FA),
    surfaceVariant = Color(0xFF1C2440),
    onSurfaceVariant = Color(0xFF9AA4C2),
    surfaceContainerLow = Color(0xFF111833),
    surfaceContainer = Color(0xFF151B30),
    surfaceContainerHigh = Color(0xFF1C2440),
    surfaceContainerHighest = Color(0xFF242E50),
    outline = Color(0xFF3A4468),
    outlineVariant = Color(0xFF262F50),
    error = Color(0xFFFF7A90),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F5FE0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE1FF),
    onPrimaryContainer = Color(0xFF0E1766),
    secondary = Color(0xFF5A6382),
    background = Color(0xFFF4F6FC),
    onBackground = Color(0xFF121729),
    surface = Color(0xFFF4F6FC),
    onSurface = Color(0xFF121729),
    surfaceVariant = Color(0xFFE9EDF9),
    onSurfaceVariant = Color(0xFF5A6382),
    surfaceContainerLow = Color(0xFFEEF1FA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE9EDF9),
    surfaceContainerHighest = Color(0xFFDFE4F5),
    outline = Color(0xFFB5BCD6),
    outlineVariant = Color(0xFFD7DCEE),
    error = Color(0xFFD8344F),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun SoundFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = AppShapes,
        content = content,
    )
}

fun SoundMode.color(): Color = when (this) {
    SoundMode.NORMAL -> Color(0xFF2FBF8A)
    SoundMode.VIBRATE -> Color(0xFFF2A93B)
    SoundMode.SILENT -> Color(0xFFEF5D7A)
}

val SoundMode.iconRes: Int
    get() = when (this) {
        SoundMode.NORMAL -> R.drawable.ic_sound_normal
        SoundMode.VIBRATE -> R.drawable.ic_sound_vibrate
        SoundMode.SILENT -> R.drawable.ic_sound_silent
    }

val SoundMode.description: String
    get() = when (this) {
        SoundMode.NORMAL -> "Ring and alert with sound"
        SoundMode.VIBRATE -> "Vibrate only with no ringtone"
        SoundMode.SILENT -> "No sound and no vibration"
    }
