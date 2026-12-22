package com.astrotarot.ui

import com.astrotarot.engine.domain.model.AspectType
import com.astrotarot.engine.domain.model.CelestialBody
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
    // The \uFE0E asks for the plain symbol: on its own, a phone may swap in a colored emoji.
    CelestialBody.VENUS to "♀\uFE0E",
    CelestialBody.MARS to "♂\uFE0E",
    CelestialBody.JUPITER to "♃",
    CelestialBody.SATURN to "♄",
    CelestialBody.URANUS to "♅",
    CelestialBody.NEPTUNE to "♆",
    CelestialBody.PLUTO to "♇",
)

/** "☿" for Mercury. */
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
 */
fun cardReason(wc: WeightedCard): CardReason {
    val natal = wc.natalContact
    val planet = wc.primaryInfluence
    return when {
        natal != null && wc.reversed -> CardReason(
            "${natal.transiting.glyph} ${natalContactPhrase(natal)}",
            "That contact with your birth chart favored this card. The sky as a whole " +
                "gave it long odds, so it landed reversed.",
        )
        natal != null -> CardReason(
            "${natal.transiting.glyph} ${natalContactPhrase(natal)}",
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
            "${planet.glyph} ${planet.displayName} pulled this card",
            "Of everything overhead, ${planet.inSentence} did the most to bring it forward.",
        )
        else -> CardReason(
            "No single planet called this card",
            "Nothing overhead was pulling hard for it. Chance did most of the choosing.",
        )
    }
}

/** The short line under a card in the spread: the planet behind [cardReason], or null. */
fun cardInfluenceCaption(wc: WeightedCard): String? {
    wc.natalContact?.let {
        return "${it.transiting.glyph} ${it.transiting.displayName} · your ${it.natal.displayName}"
    }
    val planet = wc.primaryInfluence ?: return null
    return listOfNotNull(planet.glyph, planet.displayName, wc.reversalMarker.takeIf { wc.reversed })
        .joinToString(" ")
}
