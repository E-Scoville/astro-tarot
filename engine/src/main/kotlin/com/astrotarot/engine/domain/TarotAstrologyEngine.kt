package com.astrotarot.engine.domain

import com.astrotarot.engine.domain.model.*
import kotlin.math.pow
import kotlin.random.Random

class TarotAstrologyEngine(private val deck: List<TarotCard>) {

    fun generateWeightedReading(
        transits: List<PlanetPosition>,
        cardsToDraw: Int,
        aspects: List<Aspect> = AspectCalculator.calculate(transits),
        random: Random = Random.Default,
        // "Your Sky": when a natal chart is supplied, cards whose ruling planet is in
        // a tight transit-to-natal aspect get an additional bounded nudge. When null
        // (the default) behaviour is byte-for-byte identical to the sky-only reading.
        natalChart: NatalChart? = null,
    ): List<WeightedCard> {
        val natalAspects = natalAspectsFor(transits, natalChart)
        val weights = buildWeightTable(transits, aspects, natalAspects)

        val avgWeight = weights.map { it.second }.average()
        val minWeight = weights.minOf { it.second }
        val drawn = weightedRandomSample(
            weights.map { (card, w, _) -> card to w },
            cardsToDraw, random,
        )
        val influenceMap = weights.associate { (card, _, planet) -> card to planet }
        return drawn.map { (card, weight) ->
            toWeightedCard(card, weight, rollReversed(weight, avgWeight, minWeight, random),
                influenceMap, transits, aspects, natalAspects)
        }
    }

    /**
     * Draws one weighted card per spread position, without replacement across the
     * whole spread. Positions bound to a planet are weighted using ONLY that
     * planet's transit (and aspects touching it); positions bound to a house with
     * at least one occupying transit are weighted using ONLY that house's transits;
     * all other positions (unbound, or a house with no transits) use the full sky.
     */
    fun generateSpreadReading(
        transits: List<PlanetPosition>,
        spread: Spread,
        aspects: List<Aspect> = AspectCalculator.calculate(transits),
        random: Random = Random.Default,
        // See generateWeightedReading: null (default) reproduces the sky-only spread exactly.
        natalChart: NatalChart? = null,
    ): List<WeightedCard> {
        require(spread.positions.size <= deck.size) {
            "Spread has ${spread.positions.size} positions but the deck only has ${deck.size} cards"
        }

        val natalAspects = natalAspectsFor(transits, natalChart)
        val fullWeights = buildWeightTable(transits, aspects, natalAspects)
        val fullAvg = fullWeights.map { it.second }.average()
        val fullMin = fullWeights.minOf { it.second }
        val fullWeightMap = fullWeights.associate { (card, w, _) -> card to w }
        val fullInfluence = fullWeights.associate { (card, _, planet) -> card to planet }

        val usedCards = mutableSetOf<TarotCard>()
        val result = mutableListOf<WeightedCard>()

        for (position in spread.positions) {
            // Planet binding takes precedence over house binding.
            val scopedTransits = when {
                position.planet != null -> transits.filter { it.planet == position.planet }
                position.house  != null -> transits.filter { it.house == position.house }
                else                    -> emptyList()
            }

            val (weights, influenceMap, posNatalAspects) = if (scopedTransits.isNotEmpty()) {
                val scopedAspects = aspects.filter { aspect ->
                    scopedTransits.any { it.planet == aspect.planet1 || it.planet == aspect.planet2 }
                }
                // Scope natal contacts to the transiting planets in view, mirroring how
                // same-sky aspects are scoped above.
                val scopedNatalAspects = natalAspects.filter { na ->
                    scopedTransits.any { it.planet == na.transiting }
                }
                val table = buildWeightTable(scopedTransits, scopedAspects, scopedNatalAspects)
                Triple(table, table.associate { (card, _, planet) -> card to planet }, scopedNatalAspects)
            } else {
                Triple(fullWeights, fullInfluence, natalAspects)
            }

            // Every weight table spans the full deck, so with positions <= deck
            // size (checked above) there is always at least one card available.
            val available = weights.filter { it.first !in usedCards }

            val (card, weight) = weightedRandomSample(
                available.map { (c, w, _) -> c to w }, 1, random,
            ).first()
            usedCards += card

            // Reversal is judged against the full sky, not the scoped table, so
            // the odds are uniform across positions regardless of binding.
            val reversed = rollReversed(fullWeightMap[card] ?: weight, fullAvg, fullMin, random)
            result += toWeightedCard(card, weight, reversed, influenceMap, transits, aspects, posNatalAspects)
        }

        return result
    }

    // ── Reversal ──────────────────────────────────────────────────────────────

    /**
     * Decides whether a drawn card lands reversed.
     *
     * A card is a candidate for reversal only when the sky weighted it BELOW the
     * deck average — it arrived despite the transits, not because of them. How
     * far below decides the odds: a card sitting at the very floor of the weight
     * table is near-certain to reverse, one grazing the average almost never does.
     *
     * The shortfall is normalised against the gap between the average and the
     * table's minimum, so the odds describe the card's standing WITHIN this
     * particular sky rather than against an absolute weight that shifts with the
     * number of active transits. The curve exponent then bends those odds: below
     * 1.0 it lifts the middle of the range, so a card need not sit at the very
     * floor to stand a real chance of reversing.
     *
     * No card is ever certain to reverse — the ceiling is deliberately under 1.0.
     */
    private fun rollReversed(
        weight: Double,
        avgWeight: Double,
        minWeight: Double,
        random: Random,
    ): Boolean {
        val span = avgWeight - minWeight
        // A perfectly level sky resists nothing, so nothing reverses.
        if (span <= 0.0) return false
        val shortfall = ((avgWeight - weight) / span).coerceIn(0.0, 1.0)
        val probability = MAX_REVERSAL_PROBABILITY * shortfall.pow(REVERSAL_CURVE_EXPONENT)
        return random.nextDouble() < probability
    }

    // Attaches the reveal metadata to a drawn card: upright cards carry the
    // planet that called them; reversed cards carry the resisting influence.
    // Either way, when a natal chart was in play the card also carries the single
    // transit-to-natal contact that drove its natal weighting, so the reveal can
    // say "…crossing your natal Moon" and a paid reading visibly differs.
    private fun toWeightedCard(
        card: TarotCard,
        weight: Double,
        reversed: Boolean,
        influenceMap: Map<TarotCard, CelestialBody?>,
        transits: List<PlanetPosition>,
        aspects: List<Aspect>,
        natalAspects: List<TransitNatalAspect> = emptyList(),
    ): WeightedCard = if (reversed) {
        val (rPlanet, rMarker) = findReversalInfluence(card, transits, aspects)
        WeightedCard(card, weight, reversed = true,
            primaryInfluence = rPlanet, reversalMarker = rMarker,
            natalContact = strongestNatalContact(card, natalAspects, rPlanet))
    } else {
        val planet = influenceMap[card]
        WeightedCard(card, weight, reversed = false,
            primaryInfluence = planet,
            natalContact = strongestNatalContact(card, natalAspects, planet))
    }

    /**
     * The single transit-to-natal contact to surface for this card in the reveal —
     * the same contact that drove its natal weighting bonus (see [calculateNatalAspectBonus]).
     *
     * Qualifies exactly as the bonus does: the card must have a ruling planet, and the
     * contact must involve that ruler (as the transiting OR the natal body) and be TIGHT
     * (orbFactor >= [TIGHT_NATAL_THRESHOLD]). Among those, [preferredTransiting] — the
     * planet the reveal already names (the card's primary influence) — is chosen when it
     * appears, so the wording "<planet> … crossing your natal <body>" stays coherent;
     * otherwise the strongest contact by the same weight·orb measure the bonus uses.
     *
     * Returns null for a sky-only reading (empty [natalAspects]), an unruled card
     * (Aces/Courts), or when no contact is tight enough to have nudged the draw.
     */
    private fun strongestNatalContact(
        card: TarotCard,
        natalAspects: List<TransitNatalAspect>,
        preferredTransiting: CelestialBody?,
    ): TransitNatalAspect? {
        val ruler = card.associatedBody ?: return null
        if (natalAspects.isEmpty()) return null

        fun strength(a: TransitNatalAspect) = a.type.weightBonus * (1.0 - a.orb / a.type.orb)

        val qualifying = natalAspects.filter { aspect ->
            (aspect.transiting == ruler || aspect.natal == ruler) &&
                (1.0 - aspect.orb / aspect.type.orb) >= TIGHT_NATAL_THRESHOLD
        }
        if (qualifying.isEmpty()) return null

        val preferred = preferredTransiting
            ?.let { p -> qualifying.filter { it.transiting == p } }
            ?.takeIf { it.isNotEmpty() }
        return (preferred ?: qualifying).maxByOrNull { strength(it) }
    }

    // Builds a per-card weight table: card -> (total weight, top-contributing planet).
    // natalAspects is empty for a sky-only reading, in which case the natal bonus is
    // always 0.0 and the table is byte-for-byte identical to the pre-"Your Sky" engine.
    private fun buildWeightTable(
        transits: List<PlanetPosition>,
        aspects: List<Aspect>,
        natalAspects: List<TransitNatalAspect> = emptyList(),
    ): List<Triple<TarotCard, Double, CelestialBody?>> {
        val planetLookup = transits.associateBy { it.planet }
        return deck.map { card ->
            val (transitWeight, topPlanet) = calculateTransitWeight(card, transits)
            val aspectBonus               = calculateAspectBonus(card, aspects, planetLookup)
            val natalBonus                = calculateNatalAspectBonus(card, natalAspects)
            Triple(card, transitWeight + aspectBonus + natalBonus, topPlanet)
        }
    }

    /** Computes transit-to-natal contacts once per reading; empty when no chart is given. */
    private fun natalAspectsFor(
        transits: List<PlanetPosition>,
        natalChart: NatalChart?,
    ): List<TransitNatalAspect> =
        natalChart?.let { AspectCalculator.calculateTransitNatal(transits, it.positions) } ?: emptyList()

    // ── Transit-to-natal weighting ("Your Sky") ───────────────────────────────
    //
    // The real mechanism of practicing astrology is not "what is the sky doing" but
    // "what is the sky doing TO YOUR CHART". When a transiting planet forms a tight
    // aspect to a natal planet ("transiting Saturn square natal Sun"), the themes of
    // BOTH bodies are activated in the querent's life right now. A tarot card ruled by
    // either of those two planets is therefore especially resonant today, so it earns
    // an extra pull toward the top of the deck.
    //
    // Design constraints (deliberately a nudge, never a takeover):
    //   • Only cards with a ruling planet (Majors + numbered Minors carry associatedBody)
    //     receive it. Aces (elemental) and Courts (degree spans) have no single ruler,
    //     so there is no honest planet to key the natal contact to — they get nothing.
    //   • Only TIGHT contacts count: the orb must be within half the aspect's normal
    //     orb (orbFactor >= TIGHT_NATAL_THRESHOLD). A wide, fading transit-to-natal
    //     aspect is astrologically weak and must not tip the draw.
    //   • Each contributing contact adds  weightBonus · orbFactor · NATAL_ASPECT_WEIGHT,
    //     reusing the same per-aspect weightBonus and linear orb falloff as the sky
    //     aspects, scaled DOWN by NATAL_ASPECT_WEIGHT so the live sky stays primary.
    //   • The total is capped at MAX_NATAL_BONUS so even a chart lit up with several
    //     tight contacts only nudges — the ordinary transit weighting still dominates.

    private fun calculateNatalAspectBonus(
        card: TarotCard,
        natalAspects: List<TransitNatalAspect>,
    ): Double {
        val ruler = card.associatedBody ?: return 0.0
        if (natalAspects.isEmpty()) return 0.0

        var bonus = 0.0
        for (aspect in natalAspects) {
            // A transit-to-natal contact lights up both bodies, so the card resonates
            // whether its ruler is the transiting planet or the natal one.
            if (aspect.transiting != ruler && aspect.natal != ruler) continue

            val orbFactor = 1.0 - (aspect.orb / aspect.type.orb)  // 1.0 exact → 0.0 at max orb
            if (orbFactor < TIGHT_NATAL_THRESHOLD) continue        // ignore wide, weak contacts

            bonus += aspect.type.weightBonus * orbFactor * NATAL_ASPECT_WEIGHT
        }
        return bonus.coerceAtMost(MAX_NATAL_BONUS)
    }

    // ── Transit weighting ─────────────────────────────────────────────────────
    // Returns total weight and the name of the planet that contributed most.

    private fun calculateTransitWeight(
        card: TarotCard,
        transits: List<PlanetPosition>,
    ): Pair<Double, CelestialBody?> {
        var totalWeight = 1.0
        var topPlanet: CelestialBody? = null
        var topContrib = 0.0

        for (transit in transits) {
            val sign = runCatching { ZodiacSign.valueOf(transit.sign.uppercase()) }.getOrNull()
            val inAngular = transit.house in ANGULAR_HOUSES

            val contrib = when (card.type) {
                ArcanaType.MAJOR -> {
                    var c = 0.0
                    if (card.associatedBody == transit.planet) {
                        c += 1.5
                        if (inAngular) c += 1.0
                        if (transit.isRetrograde) c += 0.5
                    }
                    if (sign != null && card.associatedSign == sign) {
                        c += 0.75
                        if (inAngular) c += 0.5
                    }
                    c
                }
                ArcanaType.MINOR_NUMBERED -> {
                    val inRange = card.longitudeRangeStart != null &&
                            inLongitudeRange(transit.longitude, card.longitudeRangeStart, card.longitudeRangeEnd!!)
                    val bodyMatches = card.associatedBody == transit.planet
                    val signMatches = sign != null && card.associatedSign == sign
                    when {
                        inRange && bodyMatches -> 3.0
                        bodyMatches && signMatches -> 1.5
                        signMatches -> 0.5
                        else -> 0.0
                    }
                }
                ArcanaType.MINOR_ACE -> {
                    if (sign != null && card.suit?.element == sign.element) {
                        if (inAngular) 1.25 else 0.75
                    } else 0.0
                }
                ArcanaType.MINOR_COURT -> {
                    if (card.longitudeRangeStart != null && card.longitudeRangeEnd != null &&
                        inLongitudeRange(transit.longitude, card.longitudeRangeStart, card.longitudeRangeEnd)) {
                        if (inAngular) 2.5 else 2.0
                    } else if (sign != null && card.suit?.element == sign.element) {
                        0.5
                    } else 0.0
                }
            }

            totalWeight += contrib
            if (contrib > topContrib) {
                topContrib = contrib
                topPlanet = transit.planet
            }
        }

        return Pair(totalWeight, topPlanet)
    }

    // ── Aspect weighting ──────────────────────────────────────────────────────

    private fun calculateAspectBonus(
        card: TarotCard,
        aspects: List<Aspect>,
        planetLookup: Map<CelestialBody, PlanetPosition>
    ): Double {
        var bonus = 0.0

        for (aspect in aspects) {
            val p1 = planetLookup[aspect.planet1] ?: continue
            val p2 = planetLookup[aspect.planet2] ?: continue

            val involved = cardInvolvesPlanet(card, p1) || cardInvolvesPlanet(card, p2)
            if (!involved) continue

            // Tighter orb = stronger bonus (linear falloff to 0 at max orb)
            val orbFactor = 1.0 - (aspect.orb / aspect.type.orb)
            bonus += aspect.type.weightBonus * orbFactor
        }

        return bonus
    }

    /**
     * True if the given planet directly resonates with this card.
     * Major Arcana: ruled by a planet or sign.
     * Minor Numbered / Court: planet occupies the card's decan or degree range.
     * Aces: planet's sign shares the card's elemental suit.
     */
    private fun cardInvolvesPlanet(card: TarotCard, planet: PlanetPosition): Boolean {
        val sign = runCatching { ZodiacSign.valueOf(planet.sign.uppercase()) }.getOrNull()
        return when (card.type) {
            ArcanaType.MAJOR ->
                card.associatedBody == planet.planet ||
                (sign != null && card.associatedSign == sign)

            ArcanaType.MINOR_NUMBERED ->
                card.associatedBody == planet.planet ||
                (sign != null && card.associatedSign == sign) ||
                (card.longitudeRangeStart != null &&
                        inLongitudeRange(planet.longitude, card.longitudeRangeStart, card.longitudeRangeEnd!!))

            ArcanaType.MINOR_COURT ->
                card.longitudeRangeStart != null &&
                inLongitudeRange(planet.longitude, card.longitudeRangeStart, card.longitudeRangeEnd!!)

            ArcanaType.MINOR_ACE ->
                sign != null && card.suit?.element == sign.element
        }
    }

    // ── Reversal influence ────────────────────────────────────────────────────
    // A reversed card emerged despite low planetary weight. Find what in the
    // current sky best explains the resistance, in priority order:
    //   1. The card's own ruling planet is retrograde
    //   2. The card's ruling planet is in a tension aspect
    //   3. Any retrograde planet in an angular house
    //   4. The strongest tension aspect in the sky
    //   5. Any retrograde planet

    private fun findReversalInfluence(
        card: TarotCard,
        transits: List<PlanetPosition>,
        aspects: List<Aspect>,
    ): Pair<CelestialBody?, String?> {
        fun aspectStrength(a: Aspect) = a.type.weightBonus * (1.0 - a.orb / a.type.orb)

        card.associatedBody?.let { cardPlanet ->
            // 1. Card's ruling planet is retrograde
            transits.find { it.planet == cardPlanet && it.isRetrograde }
                ?.let { return it.planet to "℞" }

            // 2. Card's ruling planet is in a tension aspect
            aspects.filter { !it.type.isHarmonious }
                .filter { it.planet1 == cardPlanet || it.planet2 == cardPlanet }
                .maxByOrNull { aspectStrength(it) }
                ?.let { asp ->
                    val other = if (asp.planet1 == cardPlanet) asp.planet2 else asp.planet1
                    return other to asp.type.symbol
                }
        }

        // 3. Retrograde planet in an angular house
        transits.filter { it.isRetrograde && it.house in ANGULAR_HOUSES }
            .firstOrNull()?.let { return it.planet to "℞" }

        // 4. Strongest tension aspect overall
        aspects.filter { !it.type.isHarmonious }
            .maxByOrNull { aspectStrength(it) }
            ?.let { return it.planet1 to it.type.symbol }

        // 5. Any retrograde
        transits.firstOrNull { it.isRetrograde }?.let { return it.planet to "℞" }

        return null to null
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun inLongitudeRange(longitude: Double, start: Double, end: Double): Boolean =
        if (start <= end) longitude >= start && longitude < end
        else longitude >= start || longitude < end

    private fun weightedRandomSample(
        weightedCards: List<Pair<TarotCard, Double>>,
        n: Int,
        random: Random
    ): List<Pair<TarotCard, Double>> {
        val result = mutableListOf<Pair<TarotCard, Double>>()
        val pool = weightedCards.toMutableList()

        repeat(n.coerceAtMost(pool.size)) {
            val totalWeight = pool.sumOf { it.second }
            var threshold = random.nextDouble() * totalWeight
            val selected = pool.first { (_, w) -> threshold -= w; threshold <= 0 }
            result.add(selected)
            pool.remove(selected)
        }

        return result
    }

    companion object {
        private val ANGULAR_HOUSES = setOf(1, 4, 7, 10)

        /**
         * Reversal odds for a card sitting at the very bottom of the weight table.
         * Together with the curve exponent these two constants set the overall
         * reversal rate, measured at roughly 16% of drawn cards across the year.
         */
        private const val MAX_REVERSAL_PROBABILITY = 0.9

        /** <1.0 lifts the middle of the below-average range; 1.0 would be linear. */
        private const val REVERSAL_CURVE_EXPONENT = 0.5

        // ── "Your Sky" transit-to-natal tuning ────────────────────────────────
        /**
         * How strongly a tight transit-to-natal contact pulls its card, as a fraction
         * of the equivalent same-sky aspect bonus. At 0.5 a partile natal conjunction
         * (weightBonus 2.0) adds ~1.0 — meaningful next to a card's base 1.0 weight, yet
         * comfortably below the strongest transit contributions (a decan+ruler numbered
         * match is 3.0), so the live sky stays the dominant signal.
         */
        private const val NATAL_ASPECT_WEIGHT = 0.5

        /**
         * Minimum orb tightness (1.0 = exact, 0.0 = at max orb) for a transit-to-natal
         * contact to count. 0.5 means the orb must be within half the aspect's normal
         * allowance — only genuinely close contacts nudge the draw.
         */
        private const val TIGHT_NATAL_THRESHOLD = 0.5

        /** Hard ceiling on the summed natal bonus per card, so it can only ever nudge. */
        private const val MAX_NATAL_BONUS = 1.5
    }
}
