package com.astrotarot.ui

import com.astrotarot.engine.domain.model.Aspect
import com.astrotarot.engine.domain.model.AspectType
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.engine.domain.model.ZodiacSign
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// What the sky is doing, in plain words, and where to put it on the wheel. Everything here is plain Kotlin and unit-tested.

/** "Leo" for 146.5°. */
fun signName(longitude: Double): String {
    val along = ((longitude % 360.0) + 360.0) % 360.0
    val sign = ZodiacSign.entries[(along / 30.0).toInt().coerceIn(0, 11)]
    return sign.name.lowercase().replaceFirstChar { it.uppercase() }
}

/** "Capricorn 15°": where a planet stands as astrologers say it, not 285° round the circle. */
fun signAndDegree(longitude: Double): String {
    val along = ((longitude % 360.0) + 360.0) % 360.0
    return "${signName(along)} ${(along % 30.0).toInt()}°"
}

/** How far the Moon has run ahead of the Sun: 0° is new, 180° is full. */
fun moonAge(positions: List<PlanetPosition>): Double {
    fun of(body: CelestialBody) = positions.find { it.planet == body }?.longitude ?: 0.0
    return ((of(CelestialBody.MOON) - of(CelestialBody.SUN)) % 360 + 360) % 360
}

private fun phaseWords(age: Double): String = when {
    age < 8 || age >= 352 -> "new"
    age < 80   -> "a growing crescent"
    age < 100  -> "half full and growing"
    age < 150  -> "more than half full"
    age < 173  -> "almost full"
    age <= 187 -> "full"
    age <= 210 -> "just past full"
    age <= 260 -> "shrinking from full"
    age <= 280 -> "half full and shrinking"
    else       -> "a thinning crescent"
}

/** Which moment a [skyLine] speaks of. */
enum class SkyMoment { TODAY, TONIGHT, PAST, FUTURE }

/**
 * One sentence on the Moon: "Tonight the Moon is almost full in Gemini, square to Mars."
 * The planet named is her closest contact, and is left out when none is within 4°.
 */
fun skyLine(positions: List<PlanetPosition>, aspects: List<Aspect>, moment: SkyMoment): String {
    val moon = positions.first { it.planet == CelestialBody.MOON }
    val opening = when (moment) {
        SkyMoment.TODAY   -> "Today the Moon is"
        SkyMoment.TONIGHT -> "Tonight the Moon is"
        SkyMoment.PAST    -> "The Moon was"
        SkyMoment.FUTURE  -> "The Moon will be"
    }
    // Against the Sun an aspect only repeats what the phase has said already.
    val nearest = aspects
        .filter { CelestialBody.MOON in listOf(it.planet1, it.planet2) }
        .filter { CelestialBody.SUN !in listOf(it.planet1, it.planet2) && it.orb <= 4.0 }
        .minByOrNull { it.orb }
    val contact = nearest?.let {
        val other = (if (it.planet1 == CelestialBody.MOON) it.planet2 else it.planet1).displayName
        when (it.type) {
            AspectType.CONJUNCTION -> ", beside $other"
            AspectType.OPPOSITION  -> ", opposite $other"
            AspectType.SQUARE      -> ", square to $other"
            AspectType.TRINE       -> ", in trine with $other"
            AspectType.SEXTILE     -> ", in sextile with $other"
        }
    } ?: ""
    return "$opening ${phaseWords(moonAge(positions))} in ${signName(moon.longitude)}$contact."
}

/** Whether [at] is best called today or tonight, or lies in the past or the future. */
fun skyMoment(at: LocalDateTime, now: LocalDateTime): SkyMoment = when {
    abs(Duration.between(at, now).toMinutes()) < 60 ->
        if (at.hour >= 17 || at.hour < 5) SkyMoment.TONIGHT else SkyMoment.TODAY
    at < now -> SkyMoment.PAST
    else     -> SkyMoment.FUTURE
}

/** "Sun square Neptune". */
val Aspect.inWords: String
    get() = "${planet1.displayName} ${type.label.lowercase()} ${planet2.displayName}"

/** How near an aspect is to exact, in a word. */
val Aspect.closeness: String
    get() = when {
        orb < 1.0 -> "exact"
        orb < 3.0 -> "close"
        else      -> "loose"
    }

// ── Room on the wheel ─────────────────────────────────────────────────────────

/**
 * Nudges [longitudes] apart until every pair is at least [gap] degrees from the next, so
 * that planets standing close together do not cover each other. Order round the circle is
 * kept, and planets with room around them do not move.
 */
fun spreadApart(longitudes: List<Double>, gap: Double): List<Double> {
    if (longitudes.size < 2) return longitudes
    require(gap * longitudes.size < 360) { "No room for ${longitudes.size} at $gap degrees" }
    val order = longitudes.indices.sortedBy { longitudes[it] }
    val at = longitudes.toDoubleArray()
    repeat(200) {
        var moved = false
        for (k in order.indices) {
            val i = order[k]
            val j = order[(k + 1) % order.size]
            val ahead = at[j] - at[i] + if (k == order.lastIndex) 360.0 else 0.0
            if (ahead < gap - 0.01) {
                val push = (gap - ahead) / 2
                at[i] -= push
                at[j] += push
                moved = true
            }
        }
        if (!moved) return at.toList()
    }
    return at.toList()
}

// ── A card's place in the spread ──────────────────────────────────────────────

private val NUMERAL = Regex("^[IVX]+ — ")
private val LEADING_SIGN = Regex("^[^\\p{L}]+")

/** "I — The Ascendant · Self & Present" is shown under its card as "Ascendant". */
fun positionName(label: String): String {
    val name = label.replace(NUMERAL, "").replace(LEADING_SIGN, "").substringBefore(" · ")
    val short = name.removePrefix("The ")
    return if (short.startsWith("House") || short == "Ascendant" || short == "Midheaven") short else name
}

/** The rest of the same label, "Self & Present", or an empty string. */
fun positionTheme(label: String): String = label.substringAfter(" · ", "")

// ── Where and when ────────────────────────────────────────────────────────────

/** "Lisbon" from "Lisbon, Lisboa, Portugal". */
fun shortPlace(name: String): String = name.substringBefore(",").trim()

/** The chosen place's name or, for a reading cast from the phone's location, "40.7° N, 74.0° W". */
fun whereWords(placeName: String?, lat: Double, lon: Double): String =
    placeName?.let(::shortPlace)
        ?: String.format(
            Locale.ROOT, "%.1f° %s, %.1f° %s",
            abs(lat), if (lat < 0) "S" else "N", abs(lon), if (lon < 0) "W" else "E",
        )

fun clockWords(at: LocalDateTime, use24Hour: Boolean): String =
    if (use24Hour) at.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
    else at.format(DateTimeFormatter.ofPattern("h:mm a", Locale.US)).lowercase(Locale.US)

/** "22 Dec", with the year when it is not [thisYear]. */
fun dayWords(at: LocalDateTime, thisYear: Int): String =
    at.format(DateTimeFormatter.ofPattern(if (at.year == thisYear) "d MMM" else "d MMM yyyy", Locale.US))
