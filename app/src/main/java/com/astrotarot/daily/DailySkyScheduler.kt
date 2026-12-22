package com.astrotarot.daily

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.astrotarot.data.ReminderTime
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules "The Daily Sky" — the opt-in once-a-day transit reminder.
 *
 * The whole feature rides on a single unique [androidx.work.PeriodicWorkRequest]
 * ([WORK_NAME]) with a 24-hour period. WorkManager cannot fire at an exact clock
 * time, so we set an [initialDelay][PeriodicWorkRequestBuilder.setInitialDelay] to
 * the next occurrence of the reader's chosen local time; from there the 24-hour
 * period keeps it landing at roughly the same time each day (WorkManager may defer
 * a little for batching/Doze — acceptable for a calm daily nudge).
 *
 * [ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE] drops the old schedule and starts a
 * new one, so a new time takes effect at its very next occurrence. (UPDATE would not do:
 * it keeps the running 24-hour cycle and ignores the new initial delay once the reminder
 * has fired for the first time.) Disabling cancels the unique work outright.
 *
 * Relies on WorkManager's default androidx.startup initialization — there is no
 * custom Configuration or manifest provider anywhere in the app.
 */
object DailySkyScheduler {

    /** Unique name for the periodic reminder work. */
    const val WORK_NAME = "daily_sky_reminder"

    /** Notification channel id, shared with [DailySkyWorker]. */
    const val CHANNEL_ID = "daily_sky"

    /** Ensures the notification channel exists, then schedules the daily reminder. */
    fun enable(context: Context, time: ReminderTime) {
        createChannel(context)
        val request = PeriodicWorkRequestBuilder<DailySkyWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMillis(time), TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    /** Cancels the daily reminder. Safe to call when nothing is scheduled. */
    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** Reschedules to a new time-of-day (same as [enable], which replaces any schedule). */
    fun reschedule(context: Context, time: ReminderTime) = enable(context, time)

    /**
     * Milliseconds from now until the next occurrence of [time] in the local zone.
     * If today's occurrence has already passed (or is exactly now), targets tomorrow,
     * so the delay is always strictly in the future.
     */
    internal fun initialDelayMillis(
        time: ReminderTime,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long {
        var next = now.withHour(time.hour).withMinute(time.minute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next).toMillis().coerceAtLeast(0L)
    }

    /**
     * Creates the low-importance reminder channel. Idempotent — re-creating an
     * existing channel with the same id is a no-op on the framework side. Only
     * needed on API 26+, which is also the app's minSdk, so this always runs.
     */
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Daily reminder",
            // LOW: a quiet once-a-day invitation, never an alarm — no sound, no intrusion.
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "One quiet note a day about the sky, with an invitation to draw today's card."
        }
        manager.createNotificationChannel(channel)
    }
}
