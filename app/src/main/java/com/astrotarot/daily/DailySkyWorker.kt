package com.astrotarot.daily

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.astrotarot.MainActivity
import com.astrotarot.R
import com.astrotarot.data.EntitlementStore
import com.astrotarot.data.NatalStore
import com.astrotarot.engine.data.LocalEphemerisCalculator
import com.astrotarot.engine.domain.AspectCalculator
import com.astrotarot.engine.domain.model.AspectType
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.engine.domain.model.TransitNatalAspect

/**
 * Posts the once-a-day "Today's Sky" reminder notification.
 *
 * The content is computed **location-independently**. A natal chart or a live
 * reading needs houses and an Ascendant, which in turn need the reader's
 * latitude/longitude — something a background job has no reliable way to obtain
 * (and shouldn't wake GPS for). But planetary SIGNS, RETROGRADE state, and the
 * ANGLES BETWEEN bodies depend only on the instant, not the observer's place:
 * [LocalEphemerisCalculator] returns geocentric ecliptic longitudes that are the
 * same anywhere on Earth. So we compute the sky for the current instant at a
 * throwaway (0, 0) location and read ONLY the location-independent fields —
 * signs, retrogrades, and transit-to-natal contacts (which compare longitudes
 * alone). The house/Ascendant fields in the result are simply never read here.
 *
 * When Full Sky is unlocked AND "read against my chart" is on AND birth data is
 * set, the note leads with one transit-to-natal contact ("Saturn is crossing
 * your natal Sun today."). Otherwise it is a general sky note ("The Moon is in
 * Cancer; Mercury is retrograde."). Tapping the notification opens [MainActivity]
 * with an extra that triggers a Today's Sky draw.
 *
 * Tone is deliberately calm and descriptive — no warnings, urgency, or fear.
 */
class DailySkyWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Never fail loudly: a background reminder that crashes would only earn a
        // retry storm. Any trouble computing or posting just ends the run quietly.
        runCatching {
            if (!canPostNotifications()) return Result.success()

            val positions = LocalEphemerisCalculator
                .calculate(0.0, 0.0, System.currentTimeMillis())
                .positions

            postNotification(buildText(positions))
        }
        return Result.success()
    }

    // ── Content ────────────────────────────────────────────────────────────────

    /** The natal-led sentence when eligible, otherwise a general sky note. */
    private fun buildText(positions: List<PlanetPosition>): String =
        natalLead(positions) ?: generalNote(positions)

    /**
     * A single transit-to-natal contact to lead with, or null when the natal
     * enrichment is not active. Enrichment activates ONLY when Full Sky is
     * unlocked, "read against my chart" is on, and birth data is set — the same
     * gate the draw-time natal weighting uses. All of this is location-independent:
     * transit-to-natal contacts compare ecliptic longitudes only.
     */
    private fun natalLead(positions: List<PlanetPosition>): String? {
        val entitlement = EntitlementStore(applicationContext)
        val natalStore = NatalStore(applicationContext)
        if (!entitlement.isFullSkyUnlocked() || !natalStore.isReadAgainstChart()) return null
        val chart = natalStore.natalChart() ?: return null  // null when no birth data set

        val contacts = AspectCalculator.calculateTransitNatal(positions, chart.positions)
        // Only a genuinely tight contact is worth surfacing — within half the aspect's
        // orb, mirroring the engine's TIGHT_NATAL_THRESHOLD. Contacts are sorted
        // tightest-first, so the first that qualifies is the strongest.
        val best = contacts.firstOrNull { it.orb <= it.type.orb / 2.0 } ?: return null
        return natalSentence(best)
    }

    /** Calm, descriptive phrasing for a transit-to-natal contact. Never alarming. */
    private fun natalSentence(contact: TransitNatalAspect): String {
        val moving = contact.transiting.display()
        val natal = contact.natal.display()
        return when (contact.type) {
            AspectType.CONJUNCTION -> "$moving is crossing your natal $natal today."
            AspectType.OPPOSITION  -> "$moving stands opposite your natal $natal today."
            AspectType.TRINE       -> "$moving is in easy trine to your natal $natal today."
            AspectType.SEXTILE     -> "$moving reaches toward your natal $natal today."
            AspectType.SQUARE      -> "$moving is at a square to your natal $natal today."
        }
    }

    /**
     * A general, location-independent sky note: the Moon's sign, plus a retrograde
     * if there is one (Mercury preferred, being the one readers know), falling back
     * to the Sun's sign so there are always at least two calm clauses.
     */
    private fun generalNote(positions: List<PlanetPosition>): String {
        val parts = mutableListOf<String>()

        positions.find { it.planet == CelestialBody.MOON }?.let {
            parts += "The Moon is in ${it.sign.titleCase()}"
        }

        val retrogrades = positions.filter { it.isRetrograde }
        val mercuryRetro = retrogrades.find { it.planet == CelestialBody.MERCURY }
        when {
            mercuryRetro != null -> parts += "Mercury is retrograde"
            retrogrades.isNotEmpty() -> parts += "${retrogrades.first().planet.display()} is retrograde"
        }

        if (parts.size < 2) {
            positions.find { it.planet == CelestialBody.SUN }?.let {
                parts += "the Sun is in ${it.sign.titleCase()}"
            }
        }

        // Moon is always present, so parts is never empty.
        return parts.joinToString("; ") + "."
    }

    // ── Notification ─────────────────────────────────────────────────────────────

    // Posting is guarded at runtime by canPostNotifications(); the suppression is
    // only to satisfy lint's static POST_NOTIFICATIONS check on the notify() call.
    @SuppressLint("MissingPermission")
    private fun postNotification(text: String) {
        // Ensure the channel exists even if this worker somehow runs before the
        // scheduler created it (creating an existing channel is a harmless no-op).
        DailySkyScheduler.createChannel(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_TODAYS_SKY, true)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, DailySkyScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sky)
            .setContentTitle("Today's Sky")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    /** True only when the app may actually show a notification to the reader. */
    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext, Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()
    }

    private companion object {
        const val NOTIFICATION_ID = 1001
        const val REQUEST_CODE = 1001
    }
}

/** "SUN" → "Sun". */
private fun CelestialBody.display(): String =
    name.lowercase().replaceFirstChar { it.uppercase() }

/** "CANCER" → "Cancer". */
private fun String.titleCase(): String =
    lowercase().replaceFirstChar { it.uppercase() }
