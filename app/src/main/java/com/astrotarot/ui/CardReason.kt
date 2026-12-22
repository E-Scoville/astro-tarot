package com.astrotarot.ui

import com.astrotarot.engine.domain.model.AspectType
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.engine.domain.model.TarotCard
import com.astrotarot.engine.domain.model.TransitNatalAspect
import com.astrotarot.engine.domain.model.WeightedCard

/**
 * The words that say why a card appeared.
 *
 * This is the single source for that wording: the card details, the share image, the
 * share text and the daily reminder all read from here, so they cannot disagree about
 * which planet did what. Everything in this file is plain Kotlin and unit-tested.
 */
data class CardReason(val headline: String, val detail: String)

private val GLYPHS: Map<CelestialBody, String> = mapOf(
    CelestialBody.SUN to "☉",
    CelestialBody.MOON to "☽",
    CelestialBody.MERCURY to "☿",
    CelestialBody.VENUS to "♀",
    CelestialBody.MARS to "♂",
    CelestialBody.JUPITER to "♃",
    CelestialBody.SATURN to "♄",
    CelestialBody.URANUS to "♅",
    CelestialBody.NEPTUNE to "♆",
    CelestialBody.PLUTO to "♇",
)

/** "☿" for Mercury. Set it in AstroSymbolsFamily, or a phone may show a colored emoji. */
val CelestialBody.glyph: String get() = GLYPHS.getValue(this)

/** "SATURN" → "Saturn". */
val CelestialBody.displayName: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

/** "The Sun" and "The Moon" take an article mid-sentence; the planets do not. */
private val CelestialBody.inSentence: String
    get() = when (this) {
        CelestialBody.SUN, CelestialBody.MOON -> "the $displayName"
        else -> displayName
    }

/**
 * "Saturn is crossing your natal Sun". Both planets come from the contact itself, never
 * from the card's primary influence: those can be two different planets.
 */
fun natalContactPhrase(contact: TransitNatalAspect): String {
    val moving = contact.transiting.inSentence.replaceFirstChar { it.uppercase() }
    val verb = when (contact.type) {
        AspectType.CONJUNCTION -> "is crossing"
        AspectType.SQUARE      -> "is square to"
        AspectType.OPPOSITION  -> "stands opposite"
        AspectType.TRINE       -> "is in easy trine to"
        AspectType.SEXTILE     -> "reaches toward"
    }
    return "$moving $verb your natal ${contact.natal.displayName}"
}

/** What a reversed card's marker says about the planet it was recorded with. */
private fun frictionPhrase(planet: CelestialBody, marker: String?): String {
    val name = planet.inSentence.replaceFirstChar { it.uppercase() }
    return when (marker) {
        "℞"  -> "$name, moving retrograde, is the friction it met."
        "□"  -> "$name, in a tense square, is the friction it met."
        "☍"  -> "$name, pulled by an opposition, is the friction it met."
        else -> "$name is the friction it met."
    }
}

/**
 * Why this card appeared, in one headline and one or two plain sentences.
 *
 * A reversed card is explained by what the engine really does: the sky gave it a
 * lower-than-average chance and it was drawn anyway. The retrograde or tense angle is
 * looked up afterwards as colour. It is not what turned the card, so nothing here
 * says that it is.
 *
 * @param positions the sky it was drawn under, to say which sign the planet was in
 */
fun cardReason(wc: WeightedCard, positions: List<PlanetPosition> = emptyList()): CardReason {
    val natal = wc.natalContact
    val planet = wc.primaryInfluence
    val spot = positions.find { it.planet == planet }
    return when {
        natal != null && wc.reversed -> CardReason(
            natalContactPhrase(natal),
            "That contact with your birth chart favored this card. The sky as a whole " +
                "gave it long odds, so it landed reversed.",
        )
        natal != null -> CardReason(
            natalContactPhrase(natal),
            "That contact with your birth chart gave this card extra weight.",
        )
        wc.reversed && planet != null -> CardReason(
            "Drawn against the current",
            "The sky gave this card long odds, and it came anyway. " +
                frictionPhrase(planet, wc.reversalMarker),
        )
        wc.reversed -> CardReason(
            "Drawn against the current",
            "The sky gave this card long odds, and it came anyway.",
        )
        planet != null -> CardReason(
            planet.inSentence.replaceFirstChar { it.uppercase() } +
                (spot?.let { ", in ${signName(it.longitude)}," } ?: "") + " pulled this card",
            if (spot != null && wc.card.covers(spot.longitude))
                "It is crossing the part of the sky that the ${wc.card.name.removePrefix("The ")} belongs to."
            else "Of everything overhead, ${planet.inSentence} did the most to bring it forward.",
        )
        else -> CardReason(
            "No single planet called this card",
            "Nothing overhead was pulling hard for it. Chance did most of the choosing.",
        )
    }
}

/** Whether [longitude] falls in this card's own stretch of the zodiac, if it has one. */
private fun TarotCard.covers(longitude: Double): Boolean {
    val start = longitudeRangeStart ?: return false
    val end = longitudeRangeEnd ?: return false
    return if (start <= end) longitude >= start && longitude < end else longitude >= start || longitude < end
}

/** The planet to point at when explaining this card, or null when there is none. */
val WeightedCard.namedPlanet: CelestialBody?
    get() = natalContact?.transiting ?: primaryInfluence

/** The short line under a card in the spread. It names the same planet as [cardReason]. */
fun cardInfluenceCaption(wc: WeightedCard): String {
    val planet = wc.natalContact?.let { "${it.transiting.displayName}, your ${it.natal.displayName}" }
        ?: wc.primaryInfluence?.displayName
    return when {
        wc.reversed && planet != null -> "Reversed · $planet"
        wc.reversed                   -> "Reversed"
        else                          -> planet ?: "No single planet"
    }
}
