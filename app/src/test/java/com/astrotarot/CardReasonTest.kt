package com.astrotarot

import com.astrotarot.engine.data.FULL_DECK
import com.astrotarot.engine.domain.model.AspectType
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.TransitNatalAspect
import com.astrotarot.engine.domain.model.WeightedCard
import com.astrotarot.ui.cardInfluenceCaption
import com.astrotarot.ui.cardReason
import com.astrotarot.ui.natalContactPhrase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardReasonTest {

    private val card = FULL_DECK.first()
    private val saturnSun =
        TransitNatalAspect(CelestialBody.SATURN, CelestialBody.SUN, AspectType.CONJUNCTION, 0.5)

    @Test
    fun `the headline names the planet making the contact, not the card's own influence`() {
        val wc = WeightedCard(card, 3.0, reversed = false,
            primaryInfluence = CelestialBody.VENUS, natalContact = saturnSun)

        assertEquals("♄ Saturn is crossing your natal Sun", cardReason(wc).headline)
        assertFalse(cardReason(wc).toString().contains("Venus"))
        assertEquals("♄ Saturn · your Sun", cardInfluenceCaption(wc))
    }

    @Test
    fun `each kind of contact gets its own verb`() {
        val phrases = AspectType.entries.map { natalContactPhrase(saturnSun.copy(type = it)) }
        assertEquals(phrases.size, phrases.distinct().size)
        assertEquals(
            "The Moon is square to your natal Mars",
            natalContactPhrase(
                TransitNatalAspect(CelestialBody.MOON, CelestialBody.MARS, AspectType.SQUARE, 1.0)
            ),
        )
    }

    @Test
    fun `a reversed card is explained by long odds and never as pulled by a planet`() {
        val reason = cardReason(
            WeightedCard(card, 1.0, reversed = true,
                primaryInfluence = CelestialBody.MARS, reversalMarker = "□"),
        )
        assertTrue(reason.detail.contains("long odds"))
        assertTrue(reason.detail.contains("Mars, in a tense square"))
        assertFalse(reason.headline.contains("pulled"))
    }

    @Test
    fun `a card with no planet behind it still gets an honest reason`() {
        val wc = WeightedCard(card, 1.0, reversed = false)
        assertEquals("No single planet called this card", cardReason(wc).headline)
        assertNull(cardInfluenceCaption(wc))
    }
}
