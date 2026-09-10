package com.astrotarot.engine.domain

import com.astrotarot.engine.domain.model.Aspect
import com.astrotarot.engine.domain.model.AspectType
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.engine.domain.model.TransitNatalAspect
import kotlin.math.abs

object AspectCalculator {

    fun calculate(positions: List<PlanetPosition>): List<Aspect> {
        val aspects = mutableListOf<Aspect>()
        for (i in positions.indices) {
            for (j in i + 1 until positions.size) {
                val p1 = positions[i]
                val p2 = positions[j]
                val sep = angularSeparation(p1.longitude, p2.longitude)
                // Check each type in priority order; take the first (closest) match
                closestAspect(sep)?.let { (type, orb) -> aspects.add(Aspect(p1.planet, p2.planet, type, orb)) }
            }
        }
        return aspects.sortedBy { it.orb }  // tightest aspects first
    }

    /**
     * Two-set variant: aspects between a set of CURRENTLY TRANSITING planets and a
     * set of NATAL planets. Every transiting body is compared against every natal
     * body (the relation is directional, so transiting Saturn vs natal Sun is a
     * different contact from transiting Sun vs natal Saturn — both are considered).
     *
     * Reuses the identical orb table and closest-match rule as [calculate], so a
     * transit-to-natal square is judged by the same 8° orb as a same-sky square.
     * A body can legitimately aspect its own natal counterpart (e.g. transiting Sun
     * conjunct natal Sun — the solar return), so no self-pair is filtered out.
     */
    fun calculateTransitNatal(
        transits: List<PlanetPosition>,
        natal: List<PlanetPosition>,
    ): List<TransitNatalAspect> {
        val aspects = mutableListOf<TransitNatalAspect>()
        for (t in transits) {
            for (n in natal) {
                val sep = angularSeparation(t.longitude, n.longitude)
                closestAspect(sep)?.let { (type, orb) ->
                    aspects.add(TransitNatalAspect(t.planet, n.planet, type, orb))
                }
            }
        }
        return aspects.sortedBy { it.orb }  // tightest contacts first
    }

    /** The closest aspect type this separation forms, if any (within that type's orb). */
    private fun closestAspect(separation: Double): Pair<AspectType, Double>? =
        AspectType.entries
            .map { type -> type to abs(separation - type.angle) }
            .filter { (type, orb) -> orb <= type.orb }
            .minByOrNull { (_, orb) -> orb }

    /** Shortest arc between two ecliptic longitudes (0–180°). */
    fun angularSeparation(lon1: Double, lon2: Double): Double {
        val diff = abs(lon1 - lon2) % 360
        return if (diff > 180) 360 - diff else diff
    }
}
