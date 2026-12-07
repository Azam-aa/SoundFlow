package com.soundflow.app.ui

import android.app.Application
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.soundflow.app.SoundFlowApplication
import com.soundflow.app.data.AppSettings
import com.soundflow.app.data.Schedule
import com.soundflow.app.data.SoundMode
import com.soundflow.app.data.nextTrigger
import com.soundflow.app.data.runsOn
import com.soundflow.app.sound.SetResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class SystemState(
    val ringer: SoundMode = SoundMode.NORMAL,
    val policyAccess: Boolean = true,
    val exactAlarms: Boolean = true,
    val notifications: Boolean = true,
    val dndOn: Boolean = false,
)

data class Upcoming(val schedule: Schedule, val at: ZonedDateTime)

data class UiState(
    val loaded: Boolean = false,
    val nowMillis: Long = System.currentTimeMillis(),
    val schedules: List<Schedule> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val system: SystemState = SystemState(),
    val next: Upcoming? = null,
    val laterToday: List<Upcoming> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val sf = application as SoundFlowApplication
    private val dao = sf.database.scheduleDao()
    private val settingsStore = sf.settings
    private val engine = sf.engine

    private val systemState = MutableStateFlow(readSystem())
    private val tick = MutableStateFlow(System.currentTimeMillis())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<UiState> = combine(
        dao.observeAll(),
        settingsStore.settings,
        systemState,
        tick,
    ) { schedules, settings, system, nowMillis ->
        buildState(schedules, settings, system, nowMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refreshSystem()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
        }
        ContextCompat.registerReceiver(sf, systemReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        viewModelScope.launch {
            // Re-arm the alarm whenever the app is opened.
            engine.ensureScheduled()
        }
        viewModelScope.launch {
            while (true) {
                delay(20_000)
                tick.value = System.currentTimeMillis()
            }
        }
    }

    override fun onCleared() {
        sf.unregisterReceiver(systemReceiver)
        super.onCleared()
    }

    fun refreshSystem() {
        systemState.value = readSystem()
        tick.value = System.currentTimeMillis()
    }

    fun setManualMode(mode: SoundMode) {
        viewModelScope.launch {
            val text = when (val result = engine.setManually(mode)) {
                is SetResult.Applied -> "${mode.label} mode is on"
                is SetResult.Unchanged -> "Already in ${mode.label} mode"
                is SetResult.Failed -> result.reason
            }
            _messages.tryEmit(text)
            refreshSystem()
        }
    }

    fun setAutomationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setAutomationEnabled(enabled)
            engine.onSchedulesChanged()
        }
    }

    fun setNotifyOnChange(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setNotifyOnChange(enabled) }
    }

    fun saveSchedule(schedule: Schedule) {
        viewModelScope.launch {
            dao.upsert(schedule)
            engine.onSchedulesChanged()
            _messages.tryEmit("Schedule saved")
        }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch {
            dao.deleteById(id)
            engine.onSchedulesChanged()
            _messages.tryEmit("Schedule deleted")
        }
    }

    fun setScheduleEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            dao.setEnabled(id, enabled)
            engine.onSchedulesChanged()
        }
    }

    private fun readSystem(): SystemState = SystemState(
        ringer = sf.sound.currentMode(),
        policyAccess = sf.sound.hasPolicyAccess(),
        exactAlarms = sf.alarms.canUseExactAlarms(),
        notifications = NotificationManagerCompat.from(sf).areNotificationsEnabled(),
        dndOn = sf.sound.isDoNotDisturbOn(),
    )

    private fun buildState(
        schedules: List<Schedule>,
        settings: AppSettings,
        system: SystemState,
        nowMillis: Long,
    ): UiState {
        val now = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
        val active = if (settings.automationEnabled) schedules.filter { it.enabled } else emptyList()

        val next = active
            .mapNotNull { s -> s.nextTrigger(now)?.let { Upcoming(s, it) } }
            .minByOrNull { it.at.toEpochSecond() }

        val laterToday = active
            .filter { it.runsOn(now.dayOfWeek) }
            .mapNotNull { s ->
                val at = ZonedDateTime.of(now.toLocalDate(), LocalTime.of(s.hour, s.minute), now.zone)
                if (at.isAfter(now)) Upcoming(s, at) else null
            }
            .sortedBy { it.at.toEpochSecond() }

        return UiState(
            loaded = true,
            nowMillis = nowMillis,
            schedules = schedules,
            settings = settings,
            system = system,
            next = next,
            laterToday = laterToday,
        )
    }
}
