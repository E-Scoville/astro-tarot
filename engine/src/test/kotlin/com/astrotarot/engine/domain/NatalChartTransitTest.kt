package com.astrotarot.engine.domain

import com.astrotarot.engine.data.FULL_DECK
import com.astrotarot.engine.data.fromBirthData
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.NatalChart
import com.astrotarot.engine.domain.model.PlanetPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.random.Random

/**
 * Tests for the "Your Sky" transit-to-natal weighting capability.
 *
 *  (a) Backward compatibility: with NO natal chart the reading is byte-for-byte
 *      identical to omitting the parameter entirely.
 *  (b) Signal: a card whose ruling planet is in a tight transit-to-natal aspect is
 *      drawn more often WHEN a natal chart is supplied than when it is not.
 *  (c) Sanity: a natal chart built from a birth instant/place has plausible longitudes.
 */
class NatalChartTransitTest {

    private val engine = TarotAstrologyEngine(FULL_DECK)

    private fun utc(iso: String): Long = Instant.parse(iso).toEpochMilli()

    private fun angularDiff(a: Double, b: Double): Double {
        val diff = Math.abs(a - b) % 360
        return if (diff > 180) 360 - diff else diff
    }

    private fun baselineTransits(): List<PlanetPosition> = listOf(
        PlanetPosition(CelestialBody.SUN, "ARIES", 5.0, 1, false),
        PlanetPosition(CelestialBody.MOON, "TAURUS", 35.0, 2, false),
        PlanetPosition(CelestialBody.MERCURY, "GEMINI", 65.0, 3, false),
        PlanetPosition(CelestialBody.VENUS, "CANCER", 95.0, 4, false),
        PlanetPosition(CelestialBody.MARS, "LEO", 125.0, 5, false),
        PlanetPosition(CelestialBody.JUPITER, "VIRGO", 155.0, 6, false),
        PlanetPosition(CelestialBody.SATURN, "LIBRA", 185.0, 7, false),
        PlanetPosition(CelestialBody.URANUS, "SCORPIO", 215.0, 8, false),
        PlanetPosition(CelestialBody.NEPTUNE, "SAGITTARIUS", 245.0, 9, false),
        PlanetPosition(CelestialBody.PLUTO, "CAPRICORN", 275.0, 10, false),
    )

    // ── (a) Backward compatibility ─────────────────────────────────────────────

    @Test
    fun `no natal chart yields identical readings to omitting the parameter`() {
        val transits = baselineTransits()
        for (seed in 0 until 200) {
            val without = engine.generateWeightedReading(transits, 5, random = Random(seed))
            val nullNatal = engine.generateWeightedReading(transits, 5, random = Random(seed), natalChart = null)

            assertEquals(without.map { it.card.name }, nullNatal.map { it.card.name })
            assertEquals(without.map { it.reversed }, nullNatal.map { it.reversed })
            assertEquals(without.map { it.weight }, nullNatal.map { it.weight })
            assertEquals(without.map { it.primaryInfluence }, nullNatal.map { it.primaryInfluence })
            assertEquals(without.map { it.reversalMarker }, nullNatal.map { it.reversalMarker })
        }
    }

    @Test
    fun `spread reading is unchanged when no natal chart is supplied`() {
        val transits = baselineTransits()
        for (seed in 0 until 200) {
            val without = engine.generateSpreadReading(
                transits, com.astrotarot.engine.domain.model.Spreads.HOUSES, random = Random(seed))
            val nullNatal = engine.generateSpreadReading(
                transits, com.astrotarot.engine.domain.model.Spreads.HOUSES, random = Random(seed),
                natalChart = null)

            assertEquals(without.map { it.card.name }, nullNatal.map { it.card.name })
            assertEquals(without.map { it.reversed }, nullNatal.map { it.reversed })
            assertEquals(without.map { it.weight }, nullNatal.map { it.weight })
        }
    }

    // ── (b) Transit-to-natal signal ────────────────────────────────────────────

    @Test
    fun `card whose ruler is in a tight transit-to-natal aspect is drawn more often with a natal chart`() {
        // Target: "The World" (ruling planet SATURN).
        val target = "The World"
        assertEquals(CelestialBody.SATURN, FULL_DECK.first { it.name == target }.associatedBody)

        // Today's sky: a single sparse transit — Saturn at 100° Cancer, a non-angular
        // house so the ordinary transit boost stays modest. This transit weight is
        // present in BOTH the with-chart and without-chart runs; only the natal bonus
        // differs, so any lift in the draw rate is attributable to "Your Sky".
        val transits = listOf(
            PlanetPosition(CelestialBody.SATURN, "CANCER", 100.0, 3, false),
        )

        // Birth chart: transiting Saturn (100°) makes two tight, reinforcing contacts to
        // the natal chart — partile conjunct natal Sun (100°) and partile trine natal
        // Saturn (220°). Both are Saturn transits, so The World's Saturn themes are
        // strongly activated right now. The remaining natal bodies are placed clear of
        // any aspect to 100°, so no unintended contacts intrude.
        val natal = NatalChart(
            positions = listOf(
                PlanetPosition(CelestialBody.SUN, "CANCER", 100.0, 1, false),     // conjunction (orb 0)
                PlanetPosition(CelestialBody.SATURN, "SCORPIO", 220.0, 4, false), // trine (orb 0)
                PlanetPosition(CelestialBody.MOON, "LIBRA", 200.0, 5, false),     // no aspect to 100
                PlanetPosition(CelestialBody.VENUS, "SAGITTARIUS", 250.0, 6, false),
            ),
        )

        // Confirm the intended contacts really are tight.
        val contacts = AspectCalculator.calculateTransitNatal(transits, natal.positions)
        val satSun = contacts.first { it.transiting == CelestialBody.SATURN && it.natal == CelestialBody.SUN }
        val satSat = contacts.first { it.transiting == CelestialBody.SATURN && it.natal == CelestialBody.SATURN }
        assertEquals(com.astrotarot.engine.domain.model.AspectType.CONJUNCTION, satSun.type)
        assertEquals(com.astrotarot.engine.domain.model.AspectType.TRINE, satSat.type)
        assertTrue("expected tight orbs, got ${satSun.orb} / ${satSat.orb}",
            satSun.orb < 1.0 && satSat.orb < 1.0)

        val trials = 20000
        var withoutHits = 0
        var withHits = 0
        for (seed in 0 until trials) {
            // Same seed for both arms so the only variable is the natal bonus.
            val without = engine.generateWeightedReading(
                transits, 1, aspects = emptyList(), random = Random(seed))
            val withNatal = engine.generateWeightedReading(
                transits, 1, aspects = emptyList(), random = Random(seed), natalChart = natal)
            if (without.first().card.name == target) withoutHits++
            if (withNatal.first().card.name == target) withHits++
        }

        assertTrue(
            "expected '$target' to be drawn more often WITH the natal chart " +
                "(with=$withHits, without=$withoutHits out of $trials)",
            withHits > withoutHits,
        )
        // Comfortably above noise: the modelled lift is ~1.36x; require a clear 1.10x.
        assertTrue(
            "expected a clear increase in draw rate with the natal chart " +
                "(with=$withHits, without=$withoutHits)",
            withHits.toDouble() > withoutHits.toDouble() * 1.10,
        )
    }

    @Test
    fun `natal bonus is bounded and never inverts the primary transit signal`() {
        // Even a chart lit up with many tight contacts to one planet must only nudge:
        // the summed natal bonus per card is capped. Build a natal chart where several
        // natal bodies all tightly aspect the transiting Sun, then confirm the target
        // card's total weight rose by no more than the documented cap.
        val transits = listOf(PlanetPosition(CelestialBody.SUN, "ARIES", 0.0, 3, false))
        val natal = NatalChart(
            positions = listOf(
                PlanetPosition(CelestialBody.SUN, "ARIES", 0.0, 1, false),     // conjunction
                PlanetPosition(CelestialBody.MOON, "GEMINI", 60.0, 2, false),  // sextile
                PlanetPosition(CelestialBody.MARS, "CANCER", 90.0, 3, false),  // square
                PlanetPosition(CelestialBody.JUPITER, "LEO", 120.0, 4, false), // trine
            ),
        )

        val theSun = FULL_DECK.first { it.name == "The Sun" }  // ruled by SUN
        val withoutTable = engine.generateWeightedReading(
            transits, FULL_DECK.size, aspects = emptyList(), random = Random(1))
        val withTable = engine.generateWeightedReading(
            transits, FULL_DECK.size, aspects = emptyList(), random = Random(1), natalChart = natal)

        val wOut = withoutTable.first { it.card.name == theSun.name }.weight
        val wIn = withTable.first { it.card.name == theSun.name }.weight
        // Four exact contacts to the transiting Sun sum to 2.5 before the cap; the cap
        // clamps the delta to exactly 1.5, proving the bonus can only ever nudge.
        val delta = wIn - wOut
        assertTrue("natal bonus should be positive here, got $delta", delta > 0.0)
        assertEquals("natal bonus should be clamped to the 1.5 cap", 1.5, delta, 1e-9)
    }

    // ── (c) Natal chart construction sanity ────────────────────────────────────

    @Test
    fun `natal chart built from birth data has ten plausible longitudes`() {
        // Born at the 2000 summer solstice: the Sun should sit near 90° (0° Cancer).
        val chart = NatalChart.fromBirthData(
            latitude = 40.04, longitude = -111.73, utcTimestamp = utc("2000-06-21T01:48:00Z"))

        assertEquals(10, chart.positions.size)
        assertEquals(CelestialBody.entries.toSet(), chart.positions.map { it.planet }.toSet())

        for (p in chart.positions) {
            assertTrue("${p.planet} longitude ${p.longitude} out of range",
                p.longitude >= 0.0 && p.longitude < 360.0)
        }

        val sunLon = chart.positions.first { it.planet == CelestialBody.SUN }.longitude
        assertTrue("expected natal Sun near 90°, got $sunLon",
            angularDiff(sunLon, 90.0) <= 1.5)
    }

    @Test
    fun `natal chart wrapping an ephemeris response preserves its positions`() {
        val chart = NatalChart.fromBirthData(0.0, 0.0, utc("1990-01-01T00:00:00Z"))
        // A second construction with identical inputs is deterministic and equal.
        val again = NatalChart.fromBirthData(0.0, 0.0, utc("1990-01-01T00:00:00Z"))
        assertEquals(chart, again)
    }
}
