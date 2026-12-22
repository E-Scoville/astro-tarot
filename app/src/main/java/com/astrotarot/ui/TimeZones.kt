package com.astrotarot.ui

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/** The timezones people look for most, by the cities they know them by. */
val COMMON_ZONES: List<Pair<String, String>> = listOf(
    "Pacific/Honolulu"               to "Honolulu",
    "America/Anchorage"              to "Anchorage",
    "America/Los_Angeles"            to "Los Angeles / Seattle",
    "America/Denver"                 to "Denver / Salt Lake City",
    "America/Phoenix"                to "Phoenix",
    "America/Chicago"                to "Chicago / Dallas",
    "America/New_York"               to "New York / Miami",
    "America/Halifax"                to "Halifax / Atlantic",
    "America/Sao_Paulo"              to "São Paulo / Rio",
    "America/Argentina/Buenos_Aires" to "Buenos Aires",
    "Atlantic/Azores"                to "Azores",
    "UTC"                            to "UTC",
    "Europe/London"                  to "London",
    "Europe/Paris"                   to "Paris",
    "Europe/Berlin"                  to "Berlin",
    "Europe/Athens"                  to "Athens",
    "Africa/Cairo"                   to "Cairo",
    "Africa/Johannesburg"            to "Johannesburg",
    "Europe/Moscow"                  to "Moscow",
    "Asia/Dubai"                     to "Dubai / Muscat",
    "Asia/Karachi"                   to "Karachi / Islamabad",
    "Asia/Kolkata"                   to "India",
    "Asia/Dhaka"                     to "Dhaka",
    "Asia/Bangkok"                   to "Bangkok",
    "Asia/Shanghai"                  to "Beijing / Shanghai",
    "Asia/Singapore"                 to "Singapore",
    "Australia/Perth"                to "Perth",
    "Asia/Tokyo"                     to "Tokyo",
    "Australia/Adelaide"             to "Adelaide",
    "Australia/Sydney"               to "Sydney / Melbourne",
    "Pacific/Auckland"               to "Auckland",
)

private val REGIONS = setOf(
    "Africa", "America", "Antarctica", "Arctic", "Asia", "Atlantic", "Australia",
    "Europe", "Indian", "Pacific",
)

/** Every named timezone the device knows, common ones first, then A to Z by city. */
val ALL_ZONES: List<Pair<String, String>> by lazy {
    val common = COMMON_ZONES.map { it.first }.toSet()
    COMMON_ZONES + ZoneId.getAvailableZoneIds()
        .filter { it.substringBefore('/') in REGIONS && it !in common }
        .map { it to zoneName(it) }
        .sortedBy { it.second }
}

/** "America/Argentina/Buenos_Aires" → "Buenos Aires". */
private fun zoneName(id: String): String = id.substringAfterLast('/').replace('_', ' ')

fun ZoneId.friendlyLabel(): String =
    COMMON_ZONES.find { it.first == id }?.second ?: zoneName(id)

/**
 * The zone's offset at [at], e.g. "UTC-06:00". Offsets change with daylight saving and
 * over the decades, so a label beside a date must be worked out for that date, not today.
 */
fun ZoneId.offsetLabel(at: LocalDateTime? = null): String {
    val offset = if (at != null) at.atZone(this).offset else rules.getOffset(Instant.now())
    return if (offset == ZoneOffset.UTC) "UTC" else "UTC$offset"
}

/** The zones matching a typed [query], by city, region or offset. A blank query keeps all. */
fun matchingZones(
    query: String,
    zones: List<Pair<String, String>> = ALL_ZONES,
): List<Pair<String, String>> {
    val q = query.trim().lowercase(Locale.ROOT)
    if (q.isEmpty()) return zones
    return zones.filter { (id, name) ->
        name.lowercase(Locale.ROOT).contains(q) ||
            id.replace('_', ' ').lowercase(Locale.ROOT).contains(q)
    }
}

/**
 * The timezone a birthplace settles on its own, or null when the reader has to choose.
 *
 * [countryZones] are all the zones in the place's country. Where they kept the same time
 * at the moment of birth, any of them is right. Where they did not (the United States,
 * Russia, Brazil and others), guessing would quietly shift the chart, so this returns null.
 */
fun zoneForPlace(countryZones: List<ZoneId>, at: LocalDateTime?): ZoneId? {
    if (countryZones.size <= 1) return countryZones.firstOrNull()
    val moment = at ?: return null
    return countryZones.first().takeIf { countryZones.map { z -> moment.atZone(z).offset }.distinct().size == 1 }
}
