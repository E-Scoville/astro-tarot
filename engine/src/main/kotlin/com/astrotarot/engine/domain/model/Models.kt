package com.astrotarot.engine.domain.model

import kotlinx.serialization.Serializable

enum class CelestialBody {
    SUN, MOON, MERCURY, VENUS, MARS, JUPITER, SATURN, URANUS, NEPTUNE, PLUTO
}

enum class Element { FIRE, EARTH, AIR, WATER }

enum class ZodiacSign(val startDegree: Double, val element: Element) {
    ARIES(0.0, Element.FIRE),
    TAURUS(30.0, Element.EARTH),
    GEMINI(60.0, Element.AIR),
    CANCER(90.0, Element.WATER),
    LEO(120.0, Element.FIRE),
    VIRGO(150.0, Element.EARTH),
    LIBRA(180.0, Element.AIR),
    SCORPIO(210.0, Element.WATER),
    SAGITTARIUS(240.0, Element.FIRE),
    CAPRICORN(270.0, Element.EARTH),
    AQUARIUS(300.0, Element.AIR),
    PISCES(330.0, Element.WATER)
}

enum class Suit(val element: Element) {
    WANDS(Element.FIRE),
    CUPS(Element.WATER),
    SWORDS(Element.AIR),
    PENTACLES(Element.EARTH)
}

enum class ArcanaType { MAJOR, MINOR_NUMBERED, MINOR_ACE, MINOR_COURT }

@Serializable
data class PlanetPosition(
    val planet: CelestialBody,
    val sign: String,
    val longitude: Double,
    val house: Int,
    val isRetrograde: Boolean = false
)

@Serializable
data class AstroTransitResponse(
    val status: String,
    val ascendantDegree: Double = 0.0,
    val midheavenDegree: Double = 0.0,
    val positions: List<PlanetPosition>
)

data class TarotCard(
    val name: String,
    val type: ArcanaType,
    val suit: Suit? = null,
    val associatedBody: CelestialBody? = null,
    val associatedSign: ZodiacSign? = null,
    val longitudeRangeStart: Double? = null,
    val longitudeRangeEnd: Double? = null,
    val baseDescription: String,
    val reversedDescription: String
)

data class LocationCoordinates(
    val latitude: Double,
    val longitude: Double,
    val utcTimestamp: Long = System.currentTimeMillis()
)

data class WeightedCard(
    val card: TarotCard,
    val weight: Double,
    val reversed: Boolean,
    // Upright: the planet whose transit most strongly called this card.
    // Reversed: the planet in the sky most responsible for the resistance (retrograde or tension aspect).
    val primaryInfluence: CelestialBody? = null,
    // Non-null only for reversed cards: "℞", "□", or "☍" indicating the flavour of resistance.
    val reversalMarker: String? = null,
    // "Your Sky": the single strongest transit-to-natal contact involving this card's
    // ruling planet — the very contact that drove its natal weighting bonus. This is what
    // makes a paid natal reading visibly differ from a free one ("…crossing your natal
    // Moon"). Null for a sky-only reading, or when the card has no ruling planet or no
    // qualifying (tight enough) contact.
    val natalContact: TransitNatalAspect? = null,
)

enum class AspectType(
    val angle: Double,
    val orb: Double,
    val weightBonus: Double,
    val symbol: String,
    val label: String,
    val isHarmonious: Boolean
) {
    CONJUNCTION( 0.0,  8.0, 2.00, "☌", "Conjunction", true),
    SEXTILE    (60.0,  6.0, 0.75, "✶", "Sextile",     true),
    SQUARE     (90.0,  8.0, 1.25, "□", "Square",      false),
    TRINE      (120.0, 8.0, 1.00, "△", "Trine",       true),
    OPPOSITION (180.0, 8.0, 1.50, "☍", "Opposition",  false)
}

data class Aspect(
    val planet1: CelestialBody,
    val planet2: CelestialBody,
    val type: AspectType,
    val orb: Double   // degrees from exact
)

/**
 * A natal (birth) chart: the ecliptic snapshot at the moment and place of birth.
 *
 * Structurally this is just an ephemeris reading frozen in time — the very same
 * output [AstroTransitResponse] carries — so it REUSES [PlanetPosition] rather than
 * introducing a parallel position type. Only the natal planetary longitudes (carried
 * by PlanetPosition) are needed to detect transit-to-natal contacts; the chart angles
 * are retained for completeness and future natal-house work.
 *
 * The birth data never has to leave the device: build one with the same offline
 * ephemeris the live sky uses (see the `fromBirthData` factory in the data layer),
 * or wrap an already-computed snapshot with [fromTransitResponse].
 */
data class NatalChart(
    val positions: List<PlanetPosition>,
    val ascendantDegree: Double = 0.0,
    val midheavenDegree: Double = 0.0,
) {
    companion object {
        /** Wrap an ephemeris snapshot computed for the birth instant/place as a natal chart. */
        fun fromTransitResponse(response: AstroTransitResponse): NatalChart =
            NatalChart(response.positions, response.ascendantDegree, response.midheavenDegree)
    }
}

/**
 * An aspect between a CURRENTLY TRANSITING planet and a NATAL planet — the core
 * signal of practicing astrology ("transiting Saturn square natal Sun"). Kept
 * distinct from [Aspect] (which relates two bodies within a single sky) so the
 * transiting-vs-natal roles are never ambiguous: [transiting] moves across the
 * sky today, [natal] is fixed at birth.
 */
data class TransitNatalAspect(
    val transiting: CelestialBody,
    val natal: CelestialBody,
    val type: AspectType,
    val orb: Double,   // degrees from exact
)
