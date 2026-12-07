package com.soundflow.app.sound

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import com.soundflow.app.data.SoundMode
import kotlinx.coroutines.delay

sealed interface SetResult {
    /** The system now reports the requested mode and it was different before. */
    data object Applied : SetResult

    /** The phone was already in the requested mode. */
    data object Unchanged : SetResult

    data class Failed(val reason: String) : SetResult
}

class SoundController(context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun hasPolicyAccess(): Boolean = notificationManager.isNotificationPolicyAccessGranted

    fun currentMode(): SoundMode = when (audio.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> SoundMode.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> SoundMode.VIBRATE
        else -> SoundMode.NORMAL
    }

    /** True when Do Not Disturb is filtering sounds. Normal mode may still stay quiet then. */
    fun isDoNotDisturbOn(): Boolean {
        val filter = notificationManager.currentInterruptionFilter
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    /**
     * Sets the ringer mode and then reads it back. Only reports success when the
     * system really reports the new mode.
     */
    suspend fun setMode(mode: SoundMode): SetResult {
        val before = currentMode()
        if (before == mode) return SetResult.Unchanged

        // Android treats moving into or out of Silent as a Do Not Disturb change.
        val touchesSilent = (mode == SoundMode.SILENT) != (before == SoundMode.SILENT)
        if (touchesSilent && !hasPolicyAccess()) {
            return SetResult.Failed(
                "Do Not Disturb access is off. Android blocks switching to or from Silent without it."
            )
        }

        try {
            audio.ringerMode = when (mode) {
                SoundMode.NORMAL -> AudioManager.RINGER_MODE_NORMAL
                SoundMode.SILENT -> AudioManager.RINGER_MODE_SILENT
                SoundMode.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            }
        } catch (e: SecurityException) {
            return SetResult.Failed("Android refused the change. Check Do Not Disturb access.")
        } catch (e: RuntimeException) {
            return SetResult.Failed(e.message ?: "Android could not change the sound mode.")
        }

        delay(250)
        val after = currentMode()
        return if (after == mode) {
            SetResult.Applied
        } else {
            SetResult.Failed(
                "Android did not accept ${mode.label}. The phone is in ${after.label} mode. " +
                    "Another app or a Do Not Disturb rule may be overriding it."
            )
        }
    }
}
