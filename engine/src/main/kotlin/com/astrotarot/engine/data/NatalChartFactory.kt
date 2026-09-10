package com.astrotarot.engine.data

import com.astrotarot.engine.domain.model.NatalChart

/**
 * Builds a [NatalChart] from raw birth data using the SAME offline ephemeris the
 * live sky uses ([LocalEphemerisCalculator]). A natal chart is nothing more than an
 * ephemeris snapshot frozen at the birth moment and place, so we compute it exactly
 * as we would today's sky and wrap the result.
 *
 * Kept in the data layer (not on the [NatalChart] type in domain/model) so the pure
 * domain model stays free of any dependency on the ephemeris implementation.
 *
 * The birth data is consumed here and only the resulting chart is returned — nothing
 * is persisted or transmitted; "Your Sky" keeps the birth data on-device by design.
 *
 * @param latitude      birth latitude in degrees (north positive)
 * @param longitude     birth longitude in degrees (east positive)
 * @param utcTimestamp  birth instant as epoch milliseconds (UTC)
 */
fun NatalChart.Companion.fromBirthData(
    latitude: Double,
    longitude: Double,
    utcTimestamp: Long,
): NatalChart = NatalChart.fromTransitResponse(
    LocalEphemerisCalculator.calculate(latitude, longitude, utcTimestamp)
)
