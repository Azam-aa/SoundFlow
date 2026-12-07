package com.soundflow.app

import android.app.Application
import android.content.Context
import com.soundflow.app.data.AppDatabase
import com.soundflow.app.data.SettingsStore
import com.soundflow.app.notify.Notifier
import com.soundflow.app.scheduling.AlarmScheduler
import com.soundflow.app.scheduling.AutomationEngine
import com.soundflow.app.sound.SoundController

/** Holds the few shared singletons. Receivers and the ViewModel both use these. */
class SoundFlowApplication : Application() {
    val database by lazy { AppDatabase.build(this) }
    val settings by lazy { SettingsStore(this) }
    val sound by lazy { SoundController(this) }
    val alarms by lazy { AlarmScheduler(this) }
    val notifier by lazy { Notifier(this) }
    val engine by lazy {
        AutomationEngine(database.scheduleDao(), settings, sound, alarms, notifier)
    }
}

val Context.app: SoundFlowApplication
    get() = applicationContext as SoundFlowApplication
