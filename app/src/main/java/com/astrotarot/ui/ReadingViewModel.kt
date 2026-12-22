package com.astrotarot.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.astrotarot.data.EngineReadingBuilder
import com.astrotarot.data.FileReadingHistoryStore
import com.astrotarot.data.FusedLocationProvider
import com.astrotarot.data.LocationProvider
import com.astrotarot.data.ReadingBuilder
import com.astrotarot.data.ReadingHistoryStore
import com.astrotarot.data.ReadingRecord
import com.astrotarot.data.toRecord
import com.astrotarot.engine.domain.model.Aspect
import com.astrotarot.engine.domain.model.NatalChart
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.engine.domain.model.Spread
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.engine.domain.model.WeightedCard
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class ReadingUiState {
    data object Idle : ReadingUiState()
    data object FetchingLocation : ReadingUiState()
    data object Calculating : ReadingUiState()
    data class Success(
        val reading: List<WeightedCard>,
        val positions: List<PlanetPosition>,
        val aspects: List<Aspect>,
        val ascendantDegree: Double,
        val midheavenDegree: Double,
        val lat: Double,
        val lon: Double,
        val timestamp: Long,
        val spread: Spread,
        /** The name of the place it was cast for, when the reader chose one by name. */
        val placeName: String? = null,
        /** When this reading was kept, or null while it is only being looked at. */
        val savedAt: Long? = null,
        /** True when the last attempt to save this reading failed. */
        val saveFailed: Boolean = false,
    ) : ReadingUiState() {
        val isSaved: Boolean get() = savedAt != null
    }
    data class Error(
        val message: String,
        /** True when choosing a place by name would get the reader past this. */
        val needsPlace: Boolean = false,
    ) : ReadingUiState()
}

class ReadingViewModel(
    private val locationProvider: LocationProvider,
    private val historyStore: ReadingHistoryStore,
    private val readingBuilder: ReadingBuilder = EngineReadingBuilder,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    // "Your Sky": supplies the reader's natal chart at draw time, or null when the
    // feature is unavailable (not purchased / toggle off / no birth data set). The
    // default keeps the plain sky-only behaviour and existing constructor calls intact.
    private val natalChartProvider: () -> NatalChart? = { null },
) : ViewModel() {

    private val _state = MutableStateFlow<ReadingUiState>(ReadingUiState.Idle)
    val state: StateFlow<ReadingUiState> = _state.asStateFlow()

    private val _choices = MutableStateFlow(DrawChoices())
    /** The spread, place and time set up for the next draw. */
    val choices: StateFlow<DrawChoices> = _choices.asStateFlow()

    fun updateChoices(choices: DrawChoices) { _choices.value = choices }

    private val _history = MutableStateFlow<List<ReadingRecord>>(emptyList())
    val history: StateFlow<List<ReadingRecord>> = _history.asStateFlow()

    /** The currently in-flight reading job (GPS fetch, calculation, or restore), if any.
     * Kept so [cancel] can stop it when the user backs out of the loading screen. */
    private var currentJob: Job? = null

    init {
        viewModelScope.launch {
            _history.value = withContext(ioDispatcher) {
                runCatching { historyStore.load() }.getOrDefault(emptyList())
            }
        }
    }

    fun startReading(timestamp: Long = System.currentTimeMillis(), spread: Spread = Spreads.ANGLES) {
        if (isBusy()) return
        currentJob = viewModelScope.launch {
            _state.value = ReadingUiState.FetchingLocation
            try {
                val (lat, lon) = locationProvider.currentCoordinates()
                _state.value = ReadingUiState.Calculating
                try {
                    finishReading(lat, lon, timestamp, spread)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.value = ReadingUiState.Error(CALCULATION_FAILED)
                }
            } catch (e: CancellationException) {
                throw e   // never swallow cancellation — structured concurrency depends on it
            } catch (e: Exception) {
                _state.value = ReadingUiState.Error(LOCATION_FAILED, needsPlace = true)
            }
        }
    }

    /** Skip GPS entirely and use manually entered coordinates. */
    fun startReadingAt(
        lat: Double, lon: Double,
        timestamp: Long = System.currentTimeMillis(),
        spread: Spread = Spreads.ANGLES,
        placeName: String? = null,
    ) {
        if (isBusy()) return
        currentJob = viewModelScope.launch {
            _state.value = ReadingUiState.Calculating
            try {
                finishReading(lat, lon, timestamp, spread, placeName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ReadingUiState.Error(CALCULATION_FAILED)
            }
        }
    }

    /**
     * Keeps the reading currently on screen. Readings are not kept unless asked for,
     * so this is the only thing that writes one to the collection. Saving twice is a
     * no-op rather than a duplicate.
     */
    fun saveCurrentReading(savedAt: Long = System.currentTimeMillis()) {
        val current = _state.value as? ReadingUiState.Success ?: return
        if (current.isSaved) return
        viewModelScope.launch {
            val saved = current.copy(savedAt = savedAt, saveFailed = false)
            runCatching {
                withContext(ioDispatcher) { historyStore.save(saved.toRecord(savedAt)) }
                _history.value = withContext(ioDispatcher) { historyStore.load() }
            }.onSuccess {
                // Only claim the reading is kept once it actually is.
                if (_state.value === current) _state.value = saved
            }.onFailure {
                if (_state.value === current) _state.value = current.copy(saveFailed = true)
            }
        }
    }

    /** Removes a saved reading. Irreversible; the caller is expected to have confirmed. */
    fun deleteReading(record: ReadingRecord) {
        viewModelScope.launch {
            runCatching {
                withContext(ioDispatcher) { historyStore.delete(record.savedAt) }
                _history.value = withContext(ioDispatcher) { historyStore.load() }
            }
            // A reading deleted while open is no longer kept.
            val current = _state.value
            if (current is ReadingUiState.Success && current.savedAt == record.savedAt) {
                _state.value = current.copy(savedAt = null)
            }
        }
    }

    /** Rebuild a past reading from the collection. Restored readings are already kept. */
    fun restoreReading(record: ReadingRecord) {
        if (isBusy()) return
        currentJob = viewModelScope.launch {
            _state.value = ReadingUiState.Calculating
            try {
                _state.value = withContext(computeDispatcher) { readingBuilder.restore(record) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ReadingUiState.Error(RESTORE_FAILED)
            }
        }
    }

    /** The reader said no to location access: ask for a place instead. */
    fun onLocationDenied() {
        if (isBusy()) return
        _state.value = ReadingUiState.Error(LOCATION_DENIED, needsPlace = true)
    }

    fun reset() { _state.value = ReadingUiState.Idle }

    /**
     * Cancels whatever reading is currently in flight (GPS fetch, calculation, or
     * restore) and returns to Idle. Used when the user backs out of the loading
     * screen instead of waiting through a slow GPS fix or calculation.
     */
    fun cancel() {
        currentJob?.cancel()
        currentJob = null
        _state.value = ReadingUiState.Idle
    }

    private fun isBusy(): Boolean =
        _state.value is ReadingUiState.FetchingLocation ||
        _state.value is ReadingUiState.Calculating

    private suspend fun finishReading(
        lat: Double, lon: Double, timestamp: Long, spread: Spread, placeName: String? = null,
    ) {
        // Resolve the natal chart on the calling (main) dispatcher before handing off:
        // the provider reads the entitlement/toggle/birth-data gates, and returns null
        // whenever "Your Sky" should not apply. Nothing is written here either.
        val natalChart = natalChartProvider()
        _state.value = withContext(computeDispatcher) {
            readingBuilder.build(lat, lon, timestamp, spread, natalChart)
        }.copy(placeName = placeName)
    }

    companion object {
        // Shown to the reader as they stand. An exception's own message is written for
        // developers, so it never reaches the screen.
        const val LOCATION_FAILED =
            "We couldn't find where you are. Choose your city, or turn on location and try again."
        const val LOCATION_DENIED =
            "Astro Tarot isn't allowed to use your location. Choose your city to draw from there."
        const val CALCULATION_FAILED =
            "This reading couldn't be cast. Try a different date or place."
        const val RESTORE_FAILED =
            "This saved reading couldn't be opened."

        fun factory(
            context: Context,
            natalChartProvider: () -> NatalChart? = { null },
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ReadingViewModel(
                    locationProvider   = FusedLocationProvider(context),
                    historyStore       = FileReadingHistoryStore(File(context.filesDir, "reading_history.json")),
                    natalChartProvider = natalChartProvider,
                )
            }
        }
    }
}
