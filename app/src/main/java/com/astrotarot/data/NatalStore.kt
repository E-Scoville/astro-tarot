package com.astrotarot.data

import android.content.Context
import android.content.SharedPreferences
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

    /** Records (or overwrites) the birth data. */
    fun setBirthData(data: BirthData) {
        prefs.edit()
            .putBoolean(KEY_HAS_BIRTH_DATA, true)
            .putLong(KEY_LAT, java.lang.Double.doubleToRawLongBits(data.latitude))
            .putLong(KEY_LON, java.lang.Double.doubleToRawLongBits(data.longitude))
            .putLong(KEY_UTC_MILLIS, data.birthUtcMillis)
            .putString(KEY_ZONE_ID, data.zoneId)
            .putString(KEY_LABEL, data.label)
            .apply()
        _birthData.value = data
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
            .apply()
        _birthData.value = null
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
 */
data class BirthData(
    val latitude: Double,
    val longitude: Double,
    val birthUtcMillis: Long,
    val zoneId: String,
    val label: String,
)
