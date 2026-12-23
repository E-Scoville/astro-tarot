package com.astrotarot

import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.ui.SoundSet
import com.astrotarot.ui.moonLight
import com.astrotarot.ui.voiceFile
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundSetTest {

    private val withMusic = SoundSet.entries.filter { it.music != null }

    @Test
    fun `every spread has a note for each card and ends on the home note`() {
        for (set in withMusic) {
            val home = set.music!!.tune(1).single()
            for (spread in Spreads.ALL) {
                val tune = set.music.tune(spread.positions.size)
                assertEquals("${set.title}, ${spread.name}", spread.positions.size, tune.size)
                assertEquals("${set.title}, ${spread.name}", home, tune.last())
            }
        }
    }

    @Test
    fun `voices are never bent past half an octave`() {
        for (set in withMusic) for (planet in CelestialBody.entries + null) for (note in 0..11) {
            val rate = set.music!!.rate(planet, note)
            assertTrue("$set $planet $note: $rate", rate in 0.70f..1.42f)
        }
    }

    @Test
    fun `a voice reaches the note it is asked for`() {
        // Bronze Saturn was recorded at 40, an E. A is five steps up, and D two down.
        val bronze = SoundSet.BRONZE.music!!
        assertEquals(1f, bronze.rate(CelestialBody.SATURN, 4), 0.001f)
        assertEquals(1.3348f, bronze.rate(CelestialBody.SATURN, 9), 0.001f)
        assertEquals(0.8909f, bronze.rate(CelestialBody.SATURN, 2), 0.001f)
    }

    @Test
    fun `every sound a set asks for is in the app`() {
        val raw = File("src/main/res/raw")
        val shared = listOf("card_paper_1", "card_paper_2", "card_paper_3", "card_paper_4", "gold_thread", "gold_thread_quick")
        val names = withMusic.flatMap { set ->
            (CelestialBody.entries + null).flatMap { listOf(set.voiceFile(it, false), set.voiceFile(it, true)) } +
                listOf("base", "light", "close").map { "${set.key}_$it" }
        }
        for (name in names + shared) assertTrue("$name.ogg is missing", File(raw, "$name.ogg").exists())
    }

    @Test
    fun `an unknown saved choice falls back to the bowls`() {
        assertEquals(SoundSet.GLASS, SoundSet.byKey("glass"))
        assertEquals(SoundSet.BRONZE, SoundSet.byKey(null))
        assertEquals(SoundSet.BRONZE, SoundSet.byKey("gone"))
    }

    @Test
    fun `the background brightens as the Moon fills`() {
        assertEquals(0f, moonLight(0.0), 0.001f)
        assertEquals(0.5f, moonLight(90.0), 0.001f)
        assertEquals(1f, moonLight(180.0), 0.001f)
        assertEquals(0.5f, moonLight(270.0), 0.001f)
    }
}
