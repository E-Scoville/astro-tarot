package com.astrotarot.data

import android.content.Context
import android.content.SharedPreferences
import com.astrotarot.engine.data.fromBirthData
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.NatalChart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The reader's own birth data, for the premium "Your Sky" feature: when enabled,
 * the draw is weighted against this natal chart (see [com.astrotarot.data.ReadingBuilder]
 * and the engine's transit-to-natal weighting).
 *
 * The data never leaves the device. Like [EntitlementStore] this is backed by
 * [SharedPreferences] rather than the JSON-file history store: it is a handful of
 * small primitives written rarely (only when the user sets or clears their birth
 * data) and read on the UI thread at draw time, which the in-memory prefs cache
 * suits better than parsing a file.
 *
 * Two independent pieces of state live here:
 *  - [birthData]: the saved birth moment/place, or null if never set.
 *  - [readAgainstChart]: the "read against my birth chart" toggle. Kept separate
 *    so the user can turn the weighting off without discarding their birth data.
 *
 * Both are exposed as [StateFlow]s so the Welcome screen reflects changes immediately.
 */
class NatalStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _birthData = MutableStateFlow(readBirthData())
    /** The saved birth data, or null if the user has not set it. */
    val birthData: StateFlow<BirthData?> = _birthData.asStateFlow()

    private val _readAgainstChart = MutableStateFlow(prefs.getBoolean(KEY_READ_AGAINST_CHART, false))
    /** The "read against my birth chart" toggle. Independent of whether data is set. */
    val readAgainstChart: StateFlow<Boolean> = _readAgainstChart.asStateFlow()

    /** Synchronous reads, for the draw-time gate check that does not want to collect a flow. */
    fun currentBirthData(): BirthData? = _birthData.value
    fun isReadAgainstChart(): Boolean = _readAgainstChart.value

    // ── Memoized natal chart (perf) ────────────────────────────────────────────
    // Computing a NatalChart is a full offline-ephemeris pass (see fromBirthData);
    // the birth data changes rarely but the chart is read on every draw — and now,
    // with the Daily Sky reminder, on a daily cadence too. Cache the computed chart
    // keyed by the exact birth data that produced it, so repeated draws reuse it and
    // any change to the birth data (a new value, or clearing it) transparently
    // invalidates the cache on the next read.
    private val chartLock = Any()
    private var cachedChart: NatalChart? = null
    private var cachedKey: BirthData? = null

    /**
     * The reader's natal chart, computed from [currentBirthData] and cached until the
     * birth data changes. Returns null when no birth data is set. Thread-safe: the
     * background Daily Sky worker and the UI draw path may both call it.
     *
     * This is only the chart itself — it does NOT apply the "read against my chart"
     * toggle or the Full Sky entitlement gate. Callers that want the gated draw-time
     * chart must check [isReadAgainstChart] (and the entitlement) themselves, exactly
     * as the natalChartProvider in MainActivity does.
     */
    fun natalChart(): NatalChart? = synchronized(chartLock) {
        val data = _birthData.value ?: run {
            cachedChart = null
            cachedKey = null
            return null
        }
        if (data != cachedKey || cachedChart == null) {
            cachedChart = natalChartFor(data)
            cachedKey = data
        }
        cachedChart
    }

    private fun invalidateChartCache() = synchronized(chartLock) {
        cachedChart = null
        cachedKey = null
    }

    /**
     * Records (or overwrites) the birth data. The first save also turns the "read
     * against my chart" toggle on: someone who has just typed in their birth details
     * expects them to be used. Later edits leave the toggle as the reader set it.
     */
    fun setBirthData(data: BirthData) {
        val firstSave = _birthData.value == null
        prefs.edit()
            .putBoolean(KEY_HAS_BIRTH_DATA, true)
            .putLong(KEY_LAT, java.lang.Double.doubleToRawLongBits(data.latitude))
            .putLong(KEY_LON, java.lang.Double.doubleToRawLongBits(data.longitude))
            .putLong(KEY_UTC_MILLIS, data.birthUtcMillis)
            .putString(KEY_ZONE_ID, data.zoneId)
            .putString(KEY_LABEL, data.label)
            .putBoolean(KEY_TIME_UNKNOWN, data.timeUnknown)
            .apply()
        _birthData.value = data
        invalidateChartCache()
        if (firstSave) setReadAgainstChart(true)
    }

    /** Forgets the birth data entirely. Leaves the toggle untouched. */
    fun clearBirthData() {
        prefs.edit()
            .remove(KEY_HAS_BIRTH_DATA)
            .remove(KEY_LAT)
            .remove(KEY_LON)
            .remove(KEY_UTC_MILLIS)
            .remove(KEY_ZONE_ID)
            .remove(KEY_LABEL)
            .remove(KEY_TIME_UNKNOWN)
            .apply()
        _birthData.value = null
        invalidateChartCache()
    }

    /** Turns the natal weighting on or off. Idempotent. */
    fun setReadAgainstChart(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_READ_AGAINST_CHART, enabled).apply()
        _readAgainstChart.value = enabled
    }

    private fun readBirthData(): BirthData? {
        if (!prefs.getBoolean(KEY_HAS_BIRTH_DATA, false)) return null
        return BirthData(
            latitude       = Double.fromBits(prefs.getLong(KEY_LAT, 0L)),
            longitude      = Double.fromBits(prefs.getLong(KEY_LON, 0L)),
            birthUtcMillis = prefs.getLong(KEY_UTC_MILLIS, 0L),
            zoneId         = prefs.getString(KEY_ZONE_ID, "UTC") ?: "UTC",
            label          = prefs.getString(KEY_LABEL, "") ?: "",
            timeUnknown    = prefs.getBoolean(KEY_TIME_UNKNOWN, false),
        )
    }

    companion object {
        private const val PREFS_NAME = "astrotarot_natal"
        private const val KEY_HAS_BIRTH_DATA = "has_birth_data"
        private const val KEY_LAT = "birth_lat"
        private const val KEY_LON = "birth_lon"
        private const val KEY_UTC_MILLIS = "birth_utc_millis"
        private const val KEY_ZONE_ID = "birth_zone_id"
        private const val KEY_LABEL = "birth_label"
        private const val KEY_TIME_UNKNOWN = "birth_time_unknown"
        private const val KEY_READ_AGAINST_CHART = "read_against_chart"
    }
}

/**
 * The reader's birth moment and place, kept on-device only.
 *
 * @param latitude       birth latitude in degrees (north positive)
 * @param longitude      birth longitude in degrees (east positive)
 * @param birthUtcMillis the birth instant as epoch milliseconds (UTC)
 * @param zoneId         the timezone the birth time was entered in, so it can be
 *                       displayed back faithfully (the instant itself is UTC)
 * @param label          a human-readable place/summary label for display
 * @param timeUnknown    true when the reader does not know their birth time; the
 *                       instant is then midday, and [natalChartFor] leaves out the Moon
 */
data class BirthData(
    val latitude: Double,
    val longitude: Double,
    val birthUtcMillis: Long,
    val zoneId: String,
    val label: String,
    val timeUnknown: Boolean = false,
)

/**
 * The natal chart for [data]. Without a birth time the chart is cast for midday, which
 * is close enough for every planet but the Moon: she covers about 13° a day, more than a
 * tight contact allows for. She is left out rather than guessed at.
 */
fun natalChartFor(data: BirthData): NatalChart {
    val chart = NatalChart.fromBirthData(data.latitude, data.longitude, data.birthUtcMillis)
    if (!data.timeUnknown) return chart
    return chart.copy(positions = chart.positions.filterNot { it.planet == CelestialBody.MOON })
}
