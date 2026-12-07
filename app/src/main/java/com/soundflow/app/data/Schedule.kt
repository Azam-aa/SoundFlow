package com.soundflow.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

enum class SoundMode(val label: String) {
    NORMAL("Normal"),
    SILENT("Silent"),
    VIBRATE("Vibrate");

    companion object {
        /** Loud to quiet. Used wherever the three modes are shown together. */
        val displayOrder = listOf(NORMAL, VIBRATE, SILENT)
    }
}

@Entity(tableName = "schedules")
data class Schedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "",
    val hour: Int,
    val minute: Int,
    val mode: SoundMode,
    /** Bit 0 = Monday ... bit 6 = Sunday. */
    val daysMask: Int = Days.ALL,
    val enabled: Boolean = true,
)

object Days {
    const val ALL = 0b1111111
    const val WEEKDAYS = 0b0011111
    const val WEEKENDS = 0b1100000

    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)
}

fun Schedule.runsOn(day: DayOfWeek): Boolean = (daysMask and Days.bit(day)) != 0

/** First trigger strictly after [from] in the zone of [from]. */
fun Schedule.nextTrigger(from: ZonedDateTime): ZonedDateTime? {
    if (daysMask == 0) return null
    val time = LocalTime.of(hour, minute)
    for (offset in 0..7) {
        val date = from.toLocalDate().plusDays(offset.toLong())
        if (!runsOn(date.dayOfWeek)) continue
        val candidate = ZonedDateTime.of(date, time, from.zone)
        if (candidate.isAfter(from)) return candidate
    }
    return null
}

/** Latest trigger at or before [from] in the zone of [from]. */
fun Schedule.previousTrigger(from: ZonedDateTime): ZonedDateTime? {
    if (daysMask == 0) return null
    val time = LocalTime.of(hour, minute)
    for (offset in 0..7) {
        val date = from.toLocalDate().minusDays(offset.toLong())
        if (!runsOn(date.dayOfWeek)) continue
        val candidate = ZonedDateTime.of(date, time, from.zone)
        if (!candidate.isAfter(from)) return candidate
    }
    return null
}
