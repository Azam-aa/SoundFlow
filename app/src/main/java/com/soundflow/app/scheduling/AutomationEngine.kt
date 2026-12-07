package com.soundflow.app.scheduling

import com.soundflow.app.data.Schedule
import com.soundflow.app.data.ScheduleDao
import com.soundflow.app.data.SettingsStore
import com.soundflow.app.data.SoundMode
import com.soundflow.app.data.nextTrigger
import com.soundflow.app.data.previousTrigger
import com.soundflow.app.notify.Notifier
import com.soundflow.app.sound.SetResult
import com.soundflow.app.sound.SoundController
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * One alarm is armed at a time: the earliest next trigger of all enabled schedules.
 * When it fires every trigger that is due since the last run is looked at and only
 * the newest one is applied. `lastProcessed` makes the work idempotent so a repeated
 * broadcast can never apply the same trigger twice.
 */
class AutomationEngine(
    private val dao: ScheduleDao,
    private val settings: SettingsStore,
    private val sound: SoundController,
    private val alarms: AlarmScheduler,
    private val notifier: Notifier,
) {
    private val mutex = Mutex()

    /** Alarm fired or the device rebooted or the app was updated. */
    suspend fun onAlarmOrRestart() = mutex.withLock {
        processDue()
        reschedule()
    }

    /** Clock or time zone changed. Nothing is replayed. We only re-arm. */
    suspend fun onClockChanged() = mutex.withLock {
        settings.setLastProcessed(System.currentTimeMillis())
        reschedule()
    }

    /** Schedules or the master switch changed. */
    suspend fun onSchedulesChanged() = mutex.withLock {
        settings.setLastProcessed(System.currentTimeMillis())
        reschedule()
    }

    /** Keeps the alarm armed. Safe to call any time. */
    suspend fun ensureScheduled() = mutex.withLock {
        reschedule()
    }

    suspend fun setManually(mode: SoundMode): SetResult = mutex.withLock {
        val result = sound.setMode(mode)
        if (result is SetResult.Applied) {
            settings.recordChange(mode, "Manual", System.currentTimeMillis())
        }
        result
    }

    private suspend fun reschedule() {
        val current = settings.current()
        if (!current.automationEnabled) {
            alarms.cancel()
            return
        }
        val now = ZonedDateTime.now()
        val next = dao.getEnabled()
            .mapNotNull { it.nextTrigger(now)?.toInstant()?.toEpochMilli() }
            .minOrNull()
        if (next == null) alarms.cancel() else alarms.schedule(next)
    }

    private suspend fun processDue() {
        val now = ZonedDateTime.now()
        val nowMillis = now.toInstant().toEpochMilli()
        val current = settings.current()

        var since = current.lastProcessedMillis
        if (since == 0L || since > nowMillis) since = nowMillis
        since = maxOf(since, nowMillis - MAX_CATCH_UP_MILLIS)

        settings.setLastProcessed(nowMillis)
        if (!current.automationEnabled) return

        val due = dao.getEnabled()
            .mapNotNull { s ->
                val at = s.previousTrigger(now)?.toInstant()?.toEpochMilli()
                if (at != null && at > since) Triple(s, at, s.id) else null
            }
            .maxWithOrNull(compareBy({ it.second }, { it.third }))
            ?: return

        apply(due.first, current.notifyOnChange)
    }

    private suspend fun apply(schedule: Schedule, notify: Boolean) {
        val source = schedule.label.ifBlank { "Schedule at ${formatTime(schedule)}" }
        when (val result = sound.setMode(schedule.mode)) {
            is SetResult.Applied -> {
                settings.recordChange(schedule.mode, source, System.currentTimeMillis())
                if (notify) notifier.soundChanged(schedule.mode, source)
            }
            is SetResult.Unchanged -> Unit
            is SetResult.Failed -> {
                settings.recordError(result.reason, System.currentTimeMillis())
                notifier.changeFailed(result.reason)
            }
        }
    }

    private fun formatTime(s: Schedule): String =
        LocalTime.of(s.hour, s.minute).format(DateTimeFormatter.ofPattern("HH:mm"))

    private companion object {
        /** Missed triggers older than this are ignored after a reboot. */
        const val MAX_CATCH_UP_MILLIS = 24L * 60 * 60 * 1000
    }
}
