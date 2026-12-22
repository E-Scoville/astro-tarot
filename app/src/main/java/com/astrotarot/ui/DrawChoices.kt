package com.astrotarot.ui

import com.astrotarot.engine.domain.model.Spread
import com.astrotarot.engine.domain.model.Spreads
import java.time.LocalDateTime
import java.time.ZoneId

/** A place the reader picked by name, to read from instead of the phone's location. */
data class ChosenPlace(val name: String, val latitude: Double, val longitude: Double)

/**
 * What the reader has set up for their next draw. Held by [ReadingViewModel] rather than
 * by the Welcome screen, so it is still there after a reading and after a rotation.
 */
data class DrawChoices(
    val spreadId: String = Spreads.ANGLES.id,
    /** Null means "wherever the phone is". */
    val place: ChosenPlace? = null,
    /** Null means "now". The moment is in [zoneId]. */
    val moment: LocalDateTime? = null,
    val zoneId: String = ZoneId.systemDefault().id,
) {
    val spread: Spread get() = Spreads.byId(spreadId)

    val zone: ZoneId
        get() = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.systemDefault())

    fun timestamp(now: Long = System.currentTimeMillis()): Long =
        moment?.atZone(zone)?.toInstant()?.toEpochMilli() ?: now
}
