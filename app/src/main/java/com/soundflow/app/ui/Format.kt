package com.soundflow.app.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.soundflow.app.data.Days
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun rememberIs24Hour(): Boolean = DateFormat.is24HourFormat(LocalContext.current)

/** Returns the clock text and the AM/PM marker. The marker is empty in 24 hour mode. */
fun timeParts(hour: Int, minute: Int, is24: Boolean): Pair<String, String> {
    val t = LocalTime.of(hour, minute)
    return if (is24) {
        t.format(DateTimeFormatter.ofPattern("HH:mm")) to ""
    } else {
        t.format(DateTimeFormatter.ofPattern("h:mm")) to t.format(DateTimeFormatter.ofPattern("a"))
    }
}

fun timeText(hour: Int, minute: Int, is24: Boolean): String {
    val (main, suffix) = timeParts(hour, minute, is24)
    return if (suffix.isEmpty()) main else "$main $suffix"
}

fun daysSummary(mask: Int): String = when (mask) {
    0 -> "No days selected"
    Days.ALL -> "Every day"
    Days.WEEKDAYS -> "Weekdays"
    Days.WEEKENDS -> "Weekends"
    else -> DayOfWeek.values()
        .filter { (mask and Days.bit(it)) != 0 }
        .joinToString(" · ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
}

fun dayLabel(at: ZonedDateTime, now: ZonedDateTime): String = when (at.toLocalDate()) {
    now.toLocalDate() -> "Today"
    now.toLocalDate().plusDays(1) -> "Tomorrow"
    else -> at.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
}

fun relativeUntil(at: ZonedDateTime, now: ZonedDateTime): String {
    val minutes = Duration.between(now, at).toMinutes()
    return when {
        minutes < 1 -> "in under a minute"
        minutes < 60 -> "in $minutes min"
        minutes < 24 * 60 -> {
            val h = minutes / 60
            val m = minutes % 60
            if (m == 0L) "in $h h" else "in $h h $m min"
        }
        else -> {
            val d = minutes / (24 * 60)
            val h = (minutes % (24 * 60)) / 60
            if (h == 0L) "in $d d" else "in $d d $h h"
        }
    }
}

fun agoText(millis: Long, nowMillis: Long): String {
    val minutes = ((nowMillis - millis) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 24 * 60 -> "${minutes / 60} h ago"
        else -> "${minutes / (24 * 60)} d ago"
    }
}
