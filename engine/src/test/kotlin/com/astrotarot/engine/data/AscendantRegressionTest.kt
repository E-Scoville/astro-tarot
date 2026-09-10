package com.astrotarot.engine.data

import com.astrotarot.engine.domain.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * Regression guard for the Ascendant 180° root-selection bug.
 *
 * The horizon equation has two solutions 180° apart (the rising and setting
 * points). A previous implementation selected the DESCENDANT, so the reported
 * rising sign came out as the exact opposite and every Whole Sign house was
 * rotated by six. These tests pin the corrected rising point.
 */
class AscendantRegressionTest {

    private fun utc(iso: String): Long = Instant.parse(iso).toEpochMilli()

    /** Angular distance handling wraparound near 0/360. */
    private fun angularDiff(a: Double, b: Double): Double {
        val diff = Math.abs(a - b) % 360
        return if (diff > 180) 360 - diff else diff
    }

    // Reference case: at the J2000 epoch instant (2000-01-01T12:00:00Z) the
    // Greenwich Mean Sidereal Time equals 280.46061837°. Choosing a geographic
    // longitude that cancels it makes the local RAMC = 0°. At the equator
    // (lat 0°) with RAMC = 0° the true Ascendant longitude is 90° (0° Cancer);
    // the buggy root would instead give 270° (0° Capricorn).
    private val gmstAtJ2000 = 280.46061837
    private val referenceTs = utc("2000-01-01T12:00:00Z")
    private val referenceLon = -gmstAtJ2000   // yields RAMC ≈ 0°

    @Test
    fun `ascendant is rising point ~90 (0 Cancer) not descendant ~270 for RAMC 0 at equator`() {
        val response = LocalEphemerisCalculator.calculate(0.0, referenceLon, referenceTs)
        val asc = response.ascendantDegree

        assertTrue(
            "expected Ascendant ~90° (0° Cancer) got $asc — regression to Descendant?",
            angularDiff(asc, 90.0) <= 2.0
        )
        // Explicitly guard against the old wrong root.
        assertTrue(
            "Ascendant $asc collapsed onto the Descendant (~270°)",
            angularDiff(asc, 270.0) > 2.0
        )
        assertEquals(
            "Ascendant should fall in Cancer",
            ZodiacSign.CANCER,
            ZodiacSign.entries[(asc / 30.0).toInt().coerceIn(0, 11)]
        )
    }

    @Test
    fun `ascendant and MC form a plausible pair not an impossible 180 apart`() {
        val response = LocalEphemerisCalculator.calculate(0.0, referenceLon, referenceTs)
        val asc = response.ascendantDegree
        val mc = response.midheavenDegree

        // For this reference case MC ≈ 0° (0° Aries) and Asc ≈ 90°, i.e. ~90° apart.
        assertTrue("expected MC ~0° got $mc", angularDiff(mc, 0.0) <= 2.0)

        // Asc and MC must never coincide or sit exactly opposite (both geometrically
        // impossible for a valid angle pair); ~90° here is the expected separation.
        val sep = angularDiff(asc, mc)
        assertTrue("Asc/MC separation $sep° is implausibly close to 180°", angularDiff(sep, 180.0) > 5.0)
        assertTrue("Asc/MC separation $sep° is implausibly close to 0°", sep > 5.0)
    }
}
