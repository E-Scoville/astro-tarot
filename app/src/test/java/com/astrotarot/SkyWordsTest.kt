package com.astrotarot

import com.astrotarot.engine.domain.model.Aspect
import com.astrotarot.engine.domain.model.AspectType
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.ui.SkyMoment
import com.astrotarot.ui.clockWords
import com.astrotarot.ui.dayWords
import com.astrotarot.ui.positionName
import com.astrotarot.ui.positionTheme
import com.astrotarot.ui.skyLine
import com.astrotarot.ui.skyMoment
import com.astrotarot.ui.spreadApart
import com.astrotarot.ui.whereWords
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyWordsTest {

    private fun sky(sun: Double, moon: Double) = listOf(
        PlanetPosition(CelestialBody.SUN, "", sun, 1),
        PlanetPosition(CelestialBody.MOON, "", moon, 1),
    )

    @Test
    fun `the line gives the Moon's phase, sign and closest contact`() {
        val aspects = listOf(
            Aspect(CelestialBody.MOON, CelestialBody.MARS, AspectType.SQUARE, 1.5),
            Aspect(CelestialBody.VENUS, CelestialBody.MOON, AspectType.TRINE, 3.0),
        )
        assertEquals(
            "Tonight the Moon is almost full in Gemini, square to Mars.",
            skyLine(sky(270.7, 74.3), aspects, SkyMoment.TONIGHT),
        )
    }

    @Test
    fun `a contact that is wide, or with the Sun, is not mentioned`() {
        val aspects = listOf(
            Aspect(CelestialBody.MOON, CelestialBody.MARS, AspectType.SQUARE, 6.0),
            Aspect(CelestialBody.SUN, CelestialBody.MOON, AspectType.OPPOSITION, 0.2),
        )
        assertEquals("The Moon was full in Cancer.", skyLine(sky(270.0, 90.2), aspects, SkyMoment.PAST))
    }

    @Test
    fun `the phases follow the Moon round from new to new`() {
        val seen = (0 until 360).map { skyLine(sky(0.0, it.toDouble()), emptyList(), SkyMoment.TODAY) }
            .map { it.removePrefix("Today the Moon is ").substringBefore(" in ") }
            .fold(emptyList<String>()) { all, next -> if (all.lastOrNull() == next) all else all + next }
        assertEquals("new", seen.first())
        assertEquals("new", seen.last())
        assertEquals("full", seen[seen.size / 2])
        assertEquals(seen.size - 1, seen.distinct().size)
    }

    @Test
    fun `now is today or tonight, and other times are past or future`() {
        val noon = LocalDateTime.of(2026, 12, 22, 12, 0)
        assertEquals(SkyMoment.TODAY, skyMoment(noon, noon))
        assertEquals(SkyMoment.TONIGHT, skyMoment(noon.withHour(22), noon.withHour(22)))
        assertEquals(SkyMoment.PAST, skyMoment(noon.minusYears(30), noon))
        assertEquals(SkyMoment.FUTURE, skyMoment(noon.plusDays(2), noon))
    }

    @Test
    fun `crowded planets are moved apart and the rest stay where they are`() {
        val spots = spreadApart(listOf(359.0, 1.0, 2.0, 120.0), gap = 11.0)
        val round = spots.map { ((it % 360) + 360) % 360 }.sorted()
        val gaps = round.indices.map { (round[(it + 1) % 4] - round[it] + 360) % 360 }
        assertTrue("gaps were $gaps", gaps.all { it > 10.9 })
        assertEquals(120.0, spots[3], 0.0)
        // Still in the same order round the circle.
        assertTrue(spots[0] - 360 < spots[1] && spots[1] < spots[2])
    }

    @Test
    fun `every planet at one point still finds room`() {
        val spots = spreadApart(List(10) { 200.0 }, gap = 11.5).sorted()
        assertTrue(spots.zipWithNext { a, b -> b - a }.all { it > 11.0 })
    }

    @Test
    fun `every position has a short name with no numeral or sign in front`() {
        assertEquals("Ascendant", positionName("I — The Ascendant · Self & Present"))
        assertEquals("Self & Present", positionTheme("I — The Ascendant · Self & Present"))
        assertEquals("The Sun", positionName("☉ The Sun · Vitality & Will"))
        assertEquals("House of Roots", positionName("IV — The House of Roots"))
        assertEquals("", positionTheme("The Moment"))
        for (p in Spreads.ALL.flatMap { it.positions }) {
            val name = positionName(p.label)
            assertTrue(p.label, name.isNotBlank() && name.first().isLetter())
            assertFalse(p.label, "—" in name || "·" in name)
        }
    }

    @Test
    fun `where and when read naturally`() {
        assertEquals("Lisbon", whereWords("Lisbon, Lisboa, Portugal", 38.7, -9.1))
        assertEquals("40.7° N, 74.0° W", whereWords(null, 40.713, -74.006))
        assertEquals("33.9° S, 151.2° E", whereWords(null, -33.87, 151.21))
        val at = LocalDateTime.of(2026, 12, 22, 16, 15)
        assertEquals("4:15 pm", clockWords(at, use24Hour = false))
        assertEquals("16:15", clockWords(at, use24Hour = true))
        assertEquals("22 Dec", dayWords(at, thisYear = 2026))
        assertEquals("22 Dec 2026", dayWords(at, thisYear = 2027))
    }
}
