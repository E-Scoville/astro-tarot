package com.astrotarot.engine.domain.model

data class SpreadPosition(
    val label: String,               // e.g. "I — The Ascendant · Self & Present"
    val house: Int? = null,          // optional Whole Sign house binding (1..12)
    val planet: CelestialBody? = null, // optional planet binding — drawn by that planet's transit alone
    val prompt: String = "",           // a question that ties the card's meaning to this position
)

data class Spread(
    val id: String,             // stable key: "single", "angles", "houses"
    val name: String,
    val tagline: String,        // one elegant line for the picker
    val positions: List<SpreadPosition>,
    // Gated behind the one-time "Full Sky" unlock (see docs/monetization.md).
    // Defaults to false so every existing construction of Spread — including
    // the ad-hoc test spreads in SpreadTest — keeps compiling unchanged.
    val premium: Boolean = false,
)

object Spreads {
    val SINGLE = Spread("single", "The Card of the Moment",
        "A single card, drawn by the sky as it stands right now.",
        listOf(SpreadPosition("The Moment",
                prompt = "What does this moment ask of you?")))

    val ANGLES = Spread("angles", "The Three Angles",
        "Ascendant, Midheaven, and the root of the sky — the classic reading.",
        listOf(
            SpreadPosition("I — The Ascendant · Self & Present", house = 1,
                prompt = "How does this describe you as you are right now?"),
            SpreadPosition("II — The Midheaven · Action & Calling", house = 10,
                prompt = "What is asked of you in your work or calling?"),
            SpreadPosition("III — The Root · Foundation & Hidden Things", house = 4,
                prompt = "What lies underneath all this, at home or in your past?"),
        ))

    val HOUSES = Spread("houses", "The Twelve Houses",
        "One card for every house of the heavens — the full portrait.",
        premium = true,
        positions = listOf(
            SpreadPosition("I — The House of Self", house = 1,
                prompt = "Where do you see yourself in this?"),
            SpreadPosition("II — The House of Worth", house = 2,
                prompt = "What do you value, and is it being looked after?"),
            SpreadPosition("III — The House of Words", house = 3,
                prompt = "What needs saying, or asking?"),
            SpreadPosition("IV — The House of Roots", house = 4,
                prompt = "What does home need from you?"),
            SpreadPosition("V — The House of Joy", house = 5,
                prompt = "Where could you let yourself play?"),
            SpreadPosition("VI — The House of Labor", house = 6,
                prompt = "Which small daily habit would change this?"),
            SpreadPosition("VII — The House of Others", house = 7,
                prompt = "Who comes to mind, and what do you owe each other?"),
            SpreadPosition("VIII — The House of Depths", house = 8,
                prompt = "What are you ready to share, or to let go of?"),
            SpreadPosition("IX — The House of the Journey", house = 9,
                prompt = "What would you like to learn or go and see?"),
            SpreadPosition("X — The House of the Summit", house = 10,
                prompt = "What do you want to be known for?"),
            SpreadPosition("XI — The House of Allies", house = 11,
                prompt = "Which friends are part of this?"),
            SpreadPosition("XII — The House of the Hidden", house = 12,
                prompt = "What have you been keeping even from yourself?"),
        ))

    val SEVEN_PLANETS = Spread("planets", "The Seven Planets",
        "One card for each wanderer of the old sky, drawn by that planet alone.",
        premium = true,
        positions = listOf(
            SpreadPosition("☉ The Sun · Vitality & Will", planet = CelestialBody.SUN,
                prompt = "What gives you life at the moment?"),
            SpreadPosition("☽ The Moon · Instinct & Tides", planet = CelestialBody.MOON,
                prompt = "What do you feel before you have words for it?"),
            SpreadPosition("☿ Mercury · Words & Crossings", planet = CelestialBody.MERCURY,
                prompt = "What message are you sending, or waiting for?"),
            SpreadPosition("♀ Venus · Love & Attraction", planet = CelestialBody.VENUS,
                prompt = "What are you drawn toward?"),
            SpreadPosition("♂ Mars · Force & Courage", planet = CelestialBody.MARS,
                prompt = "What is worth fighting for here?"),
            SpreadPosition("♃ Jupiter · Fortune & Expansion", planet = CelestialBody.JUPITER,
                prompt = "Where is there room to grow?"),
            SpreadPosition("♄ Saturn · Limits & Time", planet = CelestialBody.SATURN,
                prompt = "What limit is worth respecting?"),
        ))

    val ALL = listOf(SINGLE, ANGLES, SEVEN_PLANETS, HOUSES)
    fun byId(id: String): Spread = ALL.find { it.id == id } ?: ANGLES
}
