package com.astrotarot.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The reader's chosen local time of day for the Daily Sky reminder.
 * A tiny value type so the scheduler and UI can pass it around whole.
 *
 * @param hour   local hour, 0..23
 * @param minute local minute, 0..59
 */
data class ReminderTime(val hour: Int, val minute: Int)

/**
 * Settings for "The Daily Sky" — the opt-in once-a-day transit reminder that
 * invites the reader to draw Today's Sky (see [com.astrotarot.daily.DailySkyScheduler]
 * and [com.astrotarot.daily.DailySkyWorker]).
 *
 * Backed by [SharedPreferences] exactly like [EntitlementStore] and [NatalStore]:
 * a handful of small primitives, written rarely (only when the reader flips the
 * toggle or changes the time) and read synchronously at draw/schedule time, which
 * the in-memory prefs cache suits better than parsing a file.
 *
 * Two pieces of state live here, both exposed as [StateFlow] so the Welcome screen
 * reflects changes immediately:
 *  - [enabled]:      the opt-in toggle. Default FALSE — the reminder is strictly opt-in.
 *  - [reminderTime]: the local time-of-day the reminder fires. Default 08:00.
 *
 * Nothing here schedules or cancels work; the store only records intent. The
 * scheduler is driven separately (from the composition root), so this stays a
 * plain preferences holder with no Android-framework dependencies beyond prefs.
 */
class DailySkyStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, false))
    /** The opt-in reminder toggle. Off by default. */
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _reminderTime = MutableStateFlow(readReminderTime())
    /** The local time-of-day the reminder fires. Defaults to 08:00. */
    val reminderTime: StateFlow<ReminderTime> = _reminderTime.asStateFlow()

    /** Synchronous reads, for schedule-time checks that don't want to collect a flow. */
    fun isEnabled(): Boolean = _enabled.value
    fun currentTime(): ReminderTime = _reminderTime.value

    /** Turns the reminder on or off. Idempotent. Does not itself schedule work. */
    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _enabled.value = enabled
    }

    /** Records the reminder time. Values are coerced into range defensively. */
    fun setReminderTime(hour: Int, minute: Int) {
        val time = ReminderTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        prefs.edit()
            .putInt(KEY_HOUR, time.hour)
            .putInt(KEY_MINUTE, time.minute)
            .apply()
        _reminderTime.value = time
    }

    private fun readReminderTime(): ReminderTime = ReminderTime(
        hour   = prefs.getInt(KEY_HOUR, DEFAULT_HOUR).coerceIn(0, 23),
        minute = prefs.getInt(KEY_MINUTE, DEFAULT_MINUTE).coerceIn(0, 59),
    )

    companion object {
        private const val PREFS_NAME = "astrotarot_daily_sky"
        private const val KEY_ENABLED = "daily_sky_enabled"
        private const val KEY_HOUR = "daily_sky_hour"
        private const val KEY_MINUTE = "daily_sky_minute"
        private const val DEFAULT_HOUR = 8
        private const val DEFAULT_MINUTE = 0
    }
}
