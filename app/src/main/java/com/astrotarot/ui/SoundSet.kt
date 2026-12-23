package com.astrotarot.ui

import com.astrotarot.engine.domain.model.CelestialBody
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow

/**
 * The sounds a reader can choose between in Settings. [key] begins the name of each of the
 * set's files in `res/raw`, and is what gets saved on the phone, so it must not change.
 */
enum class SoundSet(val key: String, val title: String, val note: String, internal val music: SetMusic?) {
    BRONZE("bronze", "Bronze temple", "Low bowls, gongs and long echoes", BRONZE_MUSIC),
    GLASS("glass", "Glass and harp", "A different material for each planet", GLASS_MUSIC),
    MUSIC_BOX("musicbox", "Music box", "Small steel keys and plucked strings", MUSIC_BOX_MUSIC),

    /** The sounds the app had first. One chime for every card, so there are no notes to keep. */
    SIMPLE("simple", "Simple chime", "One clear bell over soft music", null);

    companion object {
        val DEFAULT = BRONZE
        fun byKey(key: String?): SoundSet = entries.find { it.key == key } ?: DEFAULT
    }
}

/**
 * The notes of a set. Pitches are MIDI note numbers: 60 is middle C, and 12 is an octave.
 * The tunes give only the name of each note (0 is C, 9 is A), because each planet plays it
 * at its own height. [recordedAt] must match STYLES in tools/make_sounds.py.
 */
internal class SetMusic(
    private val three: List<Int>,
    private val twelve: List<Int>,
    private val recordedAt: Map<CelestialBody, Int>,
    private val plainRecordedAt: Int,
) {
    /** One note for each card. Every tune ends on the set's home note, so a draw sounds finished. */
    fun tune(cards: Int): List<Int> = when {
        cards <= three.size   -> three.takeLast(cards)
        cards >= twelve.size  -> List(cards - twelve.size) { twelve[it % twelve.size] } + twelve
        else                  -> twelve.take(cards - 4) + twelve.takeLast(4)
    }

    /**
     * How fast to play a voice so that it sounds [note]: 1 is as recorded, 2 an octave up.
     * It goes to the nearest such note, never more than half an octave away.
     */
    fun rate(planet: CelestialBody?, note: Int): Float {
        val from = planet?.let(recordedAt::getValue) ?: plainRecordedAt
        val up = Math.floorMod(note - from, 12)
        return 2.0.pow((if (up > 6) up - 12 else up) / 12.0).toFloat()
    }
}

/** A reversed voice begins with this much of an indrawn breath before the note itself. */
internal const val REVERSED_LEAD_MS = 300L

/** The file, in `res/raw`, of a planet's voice. A card no planet brought has a plain one. */
internal fun SoundSet.voiceFile(planet: CelestialBody?, reversed: Boolean): String =
    "${key}_${planet?.name?.lowercase() ?: "plain"}${if (reversed) "_rev" else ""}"

/** How much of the Moon is lit, 0 to 1, from her [age] in degrees (see [moonAge]). */
internal fun moonLight(age: Double): Float = ((1 - cos(age * PI / 180)) / 2).toFloat()

private fun planets(
    sun: Int, moon: Int, mercury: Int, venus: Int, mars: Int,
    jupiter: Int, saturn: Int, uranus: Int, neptune: Int, pluto: Int,
) = mapOf(
    CelestialBody.SUN to sun, CelestialBody.MOON to moon, CelestialBody.MERCURY to mercury,
    CelestialBody.VENUS to venus, CelestialBody.MARS to mars, CelestialBody.JUPITER to jupiter,
    CelestialBody.SATURN to saturn, CelestialBody.URANUS to uranus,
    CelestialBody.NEPTUNE to neptune, CelestialBody.PLUTO to pluto,
)

private val BRONZE_MUSIC = SetMusic(        // A minor, coming home to A
    three = listOf(4, 0, 9),
    twelve = listOf(9, 0, 4, 7, 9, 2, 0, 7, 4, 2, 4, 9),
    recordedAt = planets(sun = 52, moon = 69, mercury = 76, venus = 64, mars = 45,
        jupiter = 50, saturn = 40, uranus = 74, neptune = 62, pluto = 45),
    plainRecordedAt = 57,
)

private val GLASS_MUSIC = SetMusic(         // C major, coming home to C
    three = listOf(7, 4, 0),
    twelve = listOf(0, 4, 7, 9, 0, 4, 2, 9, 7, 4, 2, 0),
    recordedAt = planets(sun = 60, moon = 74, mercury = 81, venus = 69, mars = 52,
        jupiter = 57, saturn = 45, uranus = 79, neptune = 66, pluto = 45),
    plainRecordedAt = 67,
)

private val MUSIC_BOX_MUSIC = SetMusic(     // F major, coming home to F
    three = listOf(0, 9, 5),
    twelve = listOf(5, 9, 0, 4, 7, 9, 0, 4, 7, 9, 7, 5),
    recordedAt = planets(sun = 65, moon = 77, mercury = 84, venus = 72, mars = 57,
        jupiter = 60, saturn = 48, uranus = 84, neptune = 67, pluto = 48),
    plainRecordedAt = 72,
)
