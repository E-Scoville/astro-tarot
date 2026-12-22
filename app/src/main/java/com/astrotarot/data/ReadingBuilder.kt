package com.astrotarot.data

import com.astrotarot.engine.data.FULL_DECK
import com.astrotarot.engine.data.LocalEphemerisCalculator
import com.astrotarot.engine.domain.AspectCalculator
import com.astrotarot.engine.domain.TarotAstrologyEngine
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.NatalChart
import com.astrotarot.engine.domain.model.Spread
import com.astrotarot.engine.domain.model.SpreadPosition
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.engine.domain.model.WeightedCard
import com.astrotarot.ui.ReadingUiState

/** Abstracts reading construction so the ViewModel can be unit-tested with a fake. */
interface ReadingBuilder {
    fun build(lat: Double, lon: Double, timestamp: Long, spread: Spread): ReadingUiState.Success

    /**
     * "Your Sky" overload: builds the reading, additionally weighting the draw against
     * the reader's [natalChart] when one is supplied. A null chart reproduces the plain
     * [build] behaviour byte-for-byte, so the natal weighting is genuinely gated by the
     * caller passing a chart at all.
     *
     * Added as a sibling overload rather than a trailing default parameter on [build]
     * because [build] is overridden by test fakes; a new overload leaves that
     * test-relied signature untouched. The default body delegates to the sky-only
     * [build], so a fake that only overrides the 4-arg form still behaves correctly.
     */
    fun build(
        lat: Double, lon: Double, timestamp: Long, spread: Spread,
        natalChart: NatalChart?,
    ): ReadingUiState.Success = build(lat, lon, timestamp, spread)

    /** Reopens a past reading exactly as it was recorded, deriving nothing anew. */
    fun restore(record: ReadingRecord): ReadingUiState.Success
}

object EngineReadingBuilder : ReadingBuilder {

    private val engine = TarotAstrologyEngine(FULL_DECK)
    private val deckByName = FULL_DECK.associateBy { it.name }

    override fun build(lat: Double, lon: Double, timestamp: Long, spread: Spread): ReadingUiState.Success =
        build(lat, lon, timestamp, spread, natalChart = null)

    override fun build(
        lat: Double, lon: Double, timestamp: Long, spread: Spread,
        natalChart: NatalChart?,
    ): ReadingUiState.Success {
        val astro   = LocalEphemerisCalculator.calculate(lat, lon, timestamp)
        val aspects = AspectCalculator.calculate(astro.positions)
        // A null chart leaves the engine on its sky-only path (identical to before).
        // When a chart IS supplied, each WeightedCard carries its natalContact (the
        // transit-to-natal aspect that drove its weighting), which rides straight into
        // ReadingUiState.Success.reading below for the "…crossing your natal Moon" reveal.
        val reading = engine.generateSpreadReading(
            astro.positions, spread, aspects = aspects, natalChart = natalChart,
        )
        return ReadingUiState.Success(
            reading         = reading,
            positions       = astro.positions,
            aspects         = aspects,
            ascendantDegree = astro.ascendantDegree,
            midheavenDegree = astro.midheavenDegree,
            lat             = lat,
            lon             = lon,
            timestamp       = timestamp,
            spread          = spread,
        )
    }

    override fun restore(record: ReadingRecord): ReadingUiState.Success {
        val reading = record.cards.mapNotNull { saved ->
            deckByName[saved.name]?.let { card ->
                WeightedCard(
                    card             = card,
                    weight           = saved.weight,
                    reversed         = saved.reversed,
                    primaryInfluence = saved.primaryInfluence
                        ?.let { runCatching { CelestialBody.valueOf(it) }.getOrNull() },
                    reversalMarker   = saved.reversalMarker,
                    natalContact     = saved.natalContact,
                )
            }
        }
        if (reading.isEmpty()) throw IllegalStateException("Saved reading could not be restored.")

        // The stored sky is authoritative. Recomputation is only for records written
        // before the sky was persisted, and is a best effort: the ephemeris and the
        // weighting that produced those cards may since have changed.
        val sky = record.sky ?: legacySky(record)

        return ReadingUiState.Success(
            reading         = reading,
            positions       = sky.positions,
            aspects         = sky.aspects,
            ascendantDegree = sky.ascendantDegree,
            midheavenDegree = sky.midheavenDegree,
            lat             = record.lat,
            lon             = record.lon,
            timestamp       = record.timestamp,
            spread          = restoredSpread(record, reading.size),
            // It came out of the collection, so it is already kept.
            savedAt         = record.savedAt,
            placeName       = record.placeName,
        )
    }

    private fun legacySky(record: ReadingRecord): SavedSky {
        val astro = LocalEphemerisCalculator.calculate(record.lat, record.lon, record.timestamp)
        return SavedSky(
            positions       = astro.positions,
            aspects         = AspectCalculator.calculate(astro.positions),
            ascendantDegree = astro.ascendantDegree,
            midheavenDegree = astro.midheavenDegree,
        )
    }

    /**
     * The spread as the reading was shown under. Stored labels win; a legacy record
     * falls back to the live definition, padded so every card keeps a label even if
     * the spread has since been renamed, resized, or removed altogether.
     */
    private fun restoredSpread(record: ReadingRecord, cardCount: Int): Spread {
        record.spread?.let { saved ->
            return Spread(
                id        = record.spreadId,
                name      = saved.name,
                tagline   = "",
                positions = saved.positionLabels.map { label ->
                    // The question isn't stored. It belongs to the position, so it is
                    // looked up by label and simply absent if that label has changed.
                    val live = Spreads.byId(record.spreadId).positions.find { it.label == label }
                    SpreadPosition(label, prompt = live?.prompt ?: "")
                },
            )
        }
        val live = Spreads.byId(record.spreadId)
        if (live.positions.size >= cardCount) return live
        return live.copy(
            positions = live.positions + List(cardCount - live.positions.size) { SpreadPosition("") },
        )
    }
}

fun ReadingUiState.Success.toRecord(savedAt: Long = System.currentTimeMillis()): ReadingRecord =
    ReadingRecord(
        savedAt   = savedAt,
        timestamp = timestamp,
        lat       = lat,
        lon       = lon,
        spreadId  = spread.id,
        cards     = reading.map {
            SavedCard(
                name             = it.card.name,
                weight           = it.weight,
                reversed         = it.reversed,
                primaryInfluence = it.primaryInfluence?.name,
                reversalMarker   = it.reversalMarker,
                natalContact     = it.natalContact,
            )
        },
        sky       = SavedSky(positions, aspects, ascendantDegree, midheavenDegree),
        spread    = SavedSpread(spread.name, spread.positions.map { it.label }),
        placeName = placeName,
    )
