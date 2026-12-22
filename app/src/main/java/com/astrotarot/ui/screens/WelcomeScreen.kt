package com.astrotarot.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.location.Address
import android.location.Geocoder
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrotarot.R
import com.astrotarot.data.BirthData
import com.astrotarot.data.ReadingRecord
import com.astrotarot.data.ReminderTime
import com.astrotarot.engine.domain.model.Spread
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.ui.BirthDataDialog
import com.astrotarot.ui.ChosenPlace
import com.astrotarot.ui.DrawChoices
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.ZonePickerDialog
import com.astrotarot.ui.artNouveauBackground
import com.astrotarot.ui.friendlyLabel
import com.astrotarot.ui.historyRowText
import com.astrotarot.ui.offsetLabel
import com.astrotarot.ui.theme.DimIvory
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.GoldTextBrush
import com.astrotarot.ui.theme.IndigoCard
import com.astrotarot.ui.theme.IndigoSurface
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.ReversedText
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm")

// ── Free-tier gates (see docs/monetization.md) ────────────────────────────────
// Display/restore-only limit — never a storage limit (nothing is ever deleted
// to enforce this; see FileReadingHistoryStore). Lifts immediately, with no
// re-fetch, the moment fullSkyUnlocked flips true.
//
// Note there is deliberately no date-range gate alongside this one: the date
// picker below is unrestricted for everyone. "Readings across time" (any
// past/present/future date, no bound) is promised without qualification in
// the in-app info screen, the store listing, and the README — capping it
// behind the paywall would contradict what the app itself tells users it
// does, which is worse than the missing-messaging problem that prompted this
// gate to be reconsidered. See docs/monetization.md for the full reasoning.

/** How many of the most recent saved readings stay visible/restorable for free. */
private const val FREE_HISTORY_WINDOW = 8

private fun Address.displayName(): String = listOfNotNull(
    locality ?: featureName,
    adminArea,
    countryName,
).joinToString(", ")

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    state: ReadingUiState,
    // The spread, place and time for the next draw. Owned by ReadingViewModel, so they
    // outlive this screen; every control here reads and writes them through these two.
    choices: DrawChoices,
    onChoicesChange: (DrawChoices) -> Unit,
    /** Draws with [choices]. The caller asks for location access if the draw needs it. */
    onDraw: () -> Unit,
    onShowInfo: () -> Unit,
    modifier: Modifier = Modifier,
    history: List<ReadingRecord> = emptyList(),
    onRestoreReading: (ReadingRecord) -> Unit = {},
    onDeleteReading: (ReadingRecord) -> Unit = {},
    // "Full Sky" one-time unlock (see docs/monetization.md). Anything locked here opens
    // the Full Sky page, which says what it holds and what it costs before any payment.
    fullSkyUnlocked: Boolean = false,
    onUnlockRequested: () -> Unit = {},
    // The birth chart (premium natal weighting, see NatalStore). natalEnabled mirrors the
    // "read against my birth chart" toggle; birthData is the saved chart (or null).
    natalEnabled: Boolean = false,
    onNatalEnabledChange: (Boolean) -> Unit = {},
    birthData: BirthData? = null,
    onSaveBirthData: (BirthData) -> Unit = {},
    onClearBirthData: () -> Unit = {},
    // Today's Card casts a single card for this moment (natal-weighted if eligible). The
    // reminder settings mirror DailySkyStore; dailySkyPermissionDenied is true only when
    // the reader enabled the reminder but denied the notification permission.
    onTodaysSky: () -> Unit = {},
    dailySkyEnabled: Boolean = false,
    dailySkyTime: ReminderTime = ReminderTime(8, 0),
    onDailySkyEnabledChange: (Boolean) -> Unit = {},
    onDailySkyTimeChange: (hour: Int, minute: Int) -> Unit = { _, _ -> },
    dailySkyPermissionDenied: Boolean = false,
) {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    // Free tier shows only the most recent readings; nothing is ever deleted
    // to enforce this (see FREE_HISTORY_WINDOW doc comment above).
    val visibleHistory = if (fullSkyUnlocked) history else history.take(FREE_HISTORY_WINDOW)
    val hiddenHistoryCount = (history.size - visibleHistory.size).coerceAtLeast(0)

    var showLocation     by rememberSaveable { mutableStateOf(false) }
    var showTime         by rememberSaveable { mutableStateOf(false) }
    var showZonePicker   by rememberSaveable { mutableStateOf(false) }
    var showSpreadPicker by rememberSaveable { mutableStateOf(false) }
    var showHistory      by rememberSaveable { mutableStateOf(false) }
    var showBirthDialog  by rememberSaveable { mutableStateOf(false) }

    // Location search state
    var searchQuery   by rememberSaveable { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
    var isSearching   by remember { mutableStateOf(false) }
    var searchError   by rememberSaveable { mutableStateOf("") }

    // An error has to be seen to be any use: bring it into view beside the Draw button,
    // and open the city search when choosing a city is the way past it.
    val errorInView = remember { BringIntoViewRequester() }
    LaunchedEffect(state) {
        if (state is ReadingUiState.Error) {
            if (state.needsPlace) showLocation = true
            errorInView.bringIntoView()
        }
    }

    fun onSearch() {
        if (searchQuery.isBlank()) return
        scope.launch {
            isSearching = true
            searchError = ""
            searchResults = emptyList()
            try {
                val geocoder = Geocoder(context)
                val results = withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocationName(searchQuery.trim(), 5) ?: emptyList()
                }
                if (results.isEmpty()) searchError = "No places found. Try a different name."
                else searchResults = results
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                searchError = "The search isn't available right now. Check your connection."
            }
            isSearching = false
        }
    }

    fun showDateTimePicker() {
        val base = choices.moment ?: LocalDateTime.now(choices.zone)
        DatePickerDialog(
            context,
            R.style.AstroPickerDialog,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    R.style.AstroPickerDialog,
                    { _, hour, minute ->
                        onChoicesChange(
                            choices.copy(moment = LocalDateTime.of(year, month + 1, day, hour, minute))
                        )
                    },
                    base.hour,
                    base.minute,
                    true,
                ).show()
            },
            base.year,
            base.monthValue - 1,
            base.dayOfMonth,
        )
            // The full historical/future date range is available to everyone — see
            // the "Date range: not gated" note in docs/monetization.md for why this
            // was deliberately kept free rather than reintroduced as a paywall lever.
            .show()
    }

    // Reuses the styled 24-hour TimePickerDialog for the daily reminder time.
    fun showDailySkyTimePicker() {
        TimePickerDialog(
            context,
            R.style.AstroPickerDialog,
            { _, hour, minute -> onDailySkyTimeChange(hour, minute) },
            dailySkyTime.hour,
            dailySkyTime.minute,
            true,
        ).show()
    }

    if (showZonePicker) {
        ZonePickerDialog(
            title       = "Timezone",
            currentZone = choices.zone,
            at          = choices.moment,
            onSelect    = { onChoicesChange(choices.copy(zoneId = it.id)) },
            onDismiss   = { showZonePicker = false },
        )
    }

    if (showHistory) {
        HistoryPickerDialog(
            history            = visibleHistory,
            hiddenCount        = hiddenHistoryCount,
            onSelect           = onRestoreReading,
            onDelete           = onDeleteReading,
            onUnlockRequested  = { showHistory = false; onUnlockRequested() },
            onDismiss          = { showHistory = false },
        )
    }

    // Only reachable while unlocked (the section's entry points are gated below).
    if (showBirthDialog && fullSkyUnlocked) {
        BirthDataDialog(
            initial   = birthData,
            onSave    = onSaveBirthData,
            onClear   = onClearBirthData,
            onDismiss = { showBirthDialog = false },
        )
    }

    if (showSpreadPicker) {
        SpreadPickerDialog(
            currentSpread     = choices.spread,
            fullSkyUnlocked   = fullSkyUnlocked,
            onSelect          = { onChoicesChange(choices.copy(spreadId = it.id)) },
            onUnlockRequested = { showSpreadPicker = false; onUnlockRequested() },
            onDismiss         = { showSpreadPicker = false },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .artNouveauBackground(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 24.dp),
        ) {
            CelestialRosette()

            Spacer(Modifier.height(28.dp))

            Text(
                text = "ASTRO TAROT",
                style = MaterialTheme.typography.displaySmall.copy(brush = GoldTextBrush),
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "The planets overhead right now\nmake some cards likelier than others.",
                style = MaterialTheme.typography.bodyMedium,
                color = DimIvory,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "The sky sets the odds.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Gold,
                textAlign = TextAlign.Center,
            )

            FlowRow(horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onShowInfo) {
                    Text(
                        text = "How does this work?",
                        color = Gold,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (history.isNotEmpty()) {
                    TextButton(onClick = { showHistory = true }) {
                        Text(
                            text = "Saved readings",
                            color = Gold,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            SettingRow(
                label = "Spread",
                value = choices.spread.name,
                onClick = { showSpreadPicker = true },
            )

            Spacer(Modifier.height(8.dp))

            // ── Error message ─────────────────────────────────────────
            if (state is ReadingUiState.Error) {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(errorInView)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                            RoundedCornerShape(6.dp),
                        )
                        .padding(12.dp),
                )
                Spacer(Modifier.height(12.dp))
            }

            OutlinedButton(
                onClick = onDraw,
                shape  = RoundedCornerShape(4.dp),
                border = BorderStroke(1.5.dp, GoldFrameBrush),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = IndigoSurface.copy(alpha = 0.4f),
                    contentColor   = Gold,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            ) {
                Text(
                    "✦  DRAW A READING  ✦",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                )
            }

            // What the button is about to use, so a chosen city or date is never a surprise.
            Text(
                text = "For ${choices.place?.name ?: "where you are"}, " +
                    (choices.moment?.let { "${it.format(DATE_TIME_FMT)} ${choices.zone.offsetLabel(it)}" }
                        ?: "right now"),
                color = DimIvory,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(6.dp))

            // ── Today's Card: the free daily draw ─────────────────────
            // A one-tap single card drawn from the sky as it stands now (natal-
            // weighted for Full Sky readers). The same draw the daily reminder opens,
            // reachable here without waiting for a notification.
            TextButton(onClick = onTodaysSky) {
                Text(
                    "✦  Draw today's card  ✦",
                    color = Gold,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            // ── Location search toggle ────────────────────────────────
            TextButton(onClick = { showLocation = !showLocation }) {
                Text(
                    text = if (showLocation) "⌃ Hide place search"
                           else "⌄ Choose a different place",
                    color = DimIvory,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            AnimatedVisibility(visible = showLocation, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = Gold,
                        unfocusedBorderColor = DimIvory,
                        focusedLabelColor    = Gold,
                        unfocusedLabelColor  = DimIvory,
                        cursorColor          = Gold,
                        focusedTextColor     = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor   = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                searchError = ""
                            },
                            label = { Text("City or place name") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = ::onSearch,
                            enabled = searchQuery.isNotBlank() && !isSearching,
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor   = MaterialTheme.colorScheme.onSecondary,
                            ),
                        ) {
                            if (isSearching)
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                )
                            else
                                Text("Search")
                        }
                    }

                    if (searchError.isNotEmpty()) {
                        Text(
                            text = searchError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }

                    if (searchResults.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        searchResults.forEach { address ->
                            val place = ChosenPlace(address.displayName(), address.latitude, address.longitude)
                            val isSelected = place == choices.place
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) IndigoCard else IndigoCard.copy(alpha = 0.5f))
                                    .border(1.dp, if (isSelected) Gold else DimIvory.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.RadioButton,
                                        onClick = { onChoicesChange(choices.copy(place = place)) },
                                    )
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(if (isSelected) "✦  " else "    ", color = Gold, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = place.name,
                                    color = if (isSelected) Gold else Ivory,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }

                    if (choices.place != null) {
                        TextButton(
                            onClick = { onChoicesChange(choices.copy(place = null)) },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text(
                                "✕  Use where I am instead",
                                color = DimIvory,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            // ── Historical / future time toggle ───────────────────────
            OrnamentalDivider()

            TextButton(onClick = { showTime = !showTime }) {
                Text(
                    text = if (showTime) "⌃ Hide time selection" else "⌄ Choose a different time",
                    color = DimIvory,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            AnimatedVisibility(visible = showTime, enter = expandVertically(), exit = shrinkVertically()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                ) {
                    SwitchRow(
                        label = "Use current time",
                        checked = choices.moment == null,
                        // Turning this off asks for a date; it stays on if none is picked.
                        onCheckedChange = { now ->
                            if (now) onChoicesChange(choices.copy(moment = null)) else showDateTimePicker()
                        },
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = ::showDateTimePicker,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(
                            1.dp, if (choices.moment != null) Gold else DimIvory.copy(alpha = 0.4f),
                        ),
                    ) {
                        Text(
                            text = choices.moment?.format(DATE_TIME_FMT) ?: "Select date & time",
                            color = if (choices.moment != null) Gold else DimIvory,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    SettingRow(
                        label = "Timezone",
                        value = "${choices.zone.friendlyLabel()} (${choices.zone.offsetLabel(choices.moment)})",
                        onClick = { showZonePicker = true },
                    )
                }
            }

            // ── Birth chart: premium natal weighting ──────────────────
            OrnamentalDivider()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SectionTitle("Your birth chart")
                Spacer(Modifier.height(4.dp))

                if (!fullSkyUnlocked) {
                    // Premium gate — an honest preview of what natal weighting actually
                    // does, so the locked upsell shows its value instead of a bare lock.
                    Text(
                        "With the Full Sky, your own birth chart weighs on every draw. A card can " +
                            "come forward because Saturn is crossing your natal Sun, and it tells you so.",
                        color = DimIvory,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = onUnlockRequested) {
                        Text(
                            "See what the Full Sky holds",
                            color = Gold,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else if (birthData == null) {
                    Text(
                        "Add your birth details, and your own chart will weigh on every draw.",
                        color = DimIvory,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showBirthDialog = true },
                        shape  = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, GoldFrameBrush),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = IndigoSurface.copy(alpha = 0.4f),
                            contentColor   = Gold,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Add your birth details", fontWeight = FontWeight.Bold)
                    }
                } else {
                    SwitchRow(
                        label = "Read against my birth chart",
                        checked = natalEnabled,
                        onCheckedChange = onNatalEnabledChange,
                    )
                    val zone = runCatching { ZoneId.of(birthData.zoneId) }.getOrNull()
                        ?: ZoneId.systemDefault()
                    val born = Instant.ofEpochMilli(birthData.birthUtcMillis).atZone(zone).toLocalDateTime()
                    Text(
                        text = birthData.label,
                        color = Ivory,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (birthData.timeUnknown) "${born.format(BIRTH_DATE_FMT)}, time unknown"
                               else "${born.format(DATE_TIME_FMT)}  ${zone.offsetLabel(born)}",
                        color = DimIvory,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (natalEnabled) "Your chart weighs on every draw."
                               else "Your chart is saved but switched off. Draws use the sky alone.",
                        color = if (natalEnabled) Gold else Ivory,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = { showBirthDialog = true }) {
                        Text(
                            "Edit birth details",
                            color = Gold,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            // ── Daily reminder ────────────────────────────────────────
            OrnamentalDivider()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SectionTitle("Daily reminder")
                Spacer(Modifier.height(4.dp))
                Text(
                    "One quiet note a day about the sky, with an invitation to draw today's card.",
                    color = DimIvory,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                SwitchRow(
                    label = "Remind me each day",
                    checked = dailySkyEnabled,
                    onCheckedChange = onDailySkyEnabledChange,
                )

                // The time-of-day row: only meaningful while the reminder is on.
                if (dailySkyEnabled) {
                    SettingRow(
                        label = "Around",
                        value = String.format(Locale.ROOT, "%02d:%02d", dailySkyTime.hour, dailySkyTime.minute),
                        onClick = ::showDailySkyTimePicker,
                    )
                }

                // Shown only when the reader turned it on but declined the permission.
                if (dailySkyPermissionDenied) {
                    Text(
                        text = "Notifications are off for Astro Tarot, so the reminder stays off. " +
                            "Allow them in your phone's settings, then turn this on again.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }

            // ── Full Sky ──────────────────────────────────────────────
            // A single honest entry: no scarcity, no badges (see Ethical guardrails in
            // docs/monetization.md). Buying and restoring both live on the page it opens.
            if (!fullSkyUnlocked) {
                OrnamentalDivider()
                TextButton(onClick = onUnlockRequested) {
                    Text(
                        "The Full Sky, or restore a purchase",
                        color = Gold,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private val BIRTH_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")

// ── Building blocks ───────────────────────────────────────────────────────────

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = Gold,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
}

/** A label on the left, its current value on the right, and a tap that changes it. */
@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp, horizontal = 2.dp),
    ) {
        Text(label, color = DimIvory, style = MaterialTheme.typography.bodySmall)
        Text(
            text = "$value  ›",
            color = Gold,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A switch whose whole row can be tapped and is read out as one control. */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 48.dp),
    ) {
        Text(
            label,
            color = Ivory,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor   = MaterialTheme.colorScheme.primary,
                checkedTrackColor   = MaterialTheme.colorScheme.primaryContainer,
                uncheckedThumbColor = DimIvory,
                uncheckedTrackColor = DimIvory.copy(alpha = 0.3f),
            ),
        )
    }
}

// ── Past readings dialog ──────────────────────────────────────────────────────

@Composable
private fun HistoryPickerDialog(
    history: List<ReadingRecord>,
    hiddenCount: Int,
    onSelect: (ReadingRecord) -> Unit,
    onDelete: (ReadingRecord) -> Unit,
    onUnlockRequested: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<ReadingRecord?>(null) }

    pendingDelete?.let { record ->
        ConfirmDeleteDialog(
            record    = record,
            onConfirm = { onDelete(record); pendingDelete = null },
            onDismiss = { pendingDelete = null },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = IndigoSurface,
        shape            = RoundedCornerShape(8.dp),
        modifier         = Modifier.border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
        title = {
            Text(
                "Saved readings",
                style = MaterialTheme.typography.titleMedium,
                color = Gold,
            )
        },
        text = {
            Column {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                items(history) { record ->
                    val rowText = historyRowText(
                        castFor   = record.timestamp,
                        drawnAt   = record.savedAt,
                        cardCount = record.cards.size,
                        zone      = ZoneId.systemDefault(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelect(record); onDismiss() }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                // The name the reading was shown under, not whatever that
                                // spread id resolves to today.
                                text  = record.spread?.name ?: Spreads.byId(record.spreadId).name,
                                color = Ivory,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text  = rowText.castLine,
                                color = DimIvory,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            rowText.drawnLine?.let { drawn ->
                                Text(
                                    text  = drawn,
                                    color = DimIvory,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                        // Deletion is irreversible and sits beside the tap target that
                        // opens the reading, so it asks first.
                        TextButton(
                            onClick = { pendingDelete = record },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            // Every row has one, so say which reading this one deletes.
                            modifier = Modifier.clearAndSetSemantics {
                                contentDescription = "Delete the reading of ${rowText.castLine}"
                                role = Role.Button
                                onClick { pendingDelete = record; true }
                            },
                        ) {
                            Text("Delete", color = DimIvory, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (record !== history.last()) {
                        HorizontalDivider(color = DimIvory.copy(alpha = 0.08f))
                    }
                }
            }
            // Older readings are never deleted to enforce this — they're just
            // not shown/restorable here until the Full Sky unlock lifts the cap.
            if (hiddenCount > 0) {
                HorizontalDivider(color = DimIvory.copy(alpha = 0.12f))
                Text(
                    text = "$hiddenCount earlier reading${if (hiddenCount == 1) "" else "s"} not shown.",
                    color = DimIvory,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
                )
                TextButton(onClick = onUnlockRequested, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(
                        "The Full Sky shows them all",
                        color = Gold,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = DimIvory, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}

@Composable
private fun ConfirmDeleteDialog(
    record: ReadingRecord,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val rowText = historyRowText(
        castFor   = record.timestamp,
        drawnAt   = record.savedAt,
        cardCount = record.cards.size,
        zone      = ZoneId.systemDefault(),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = IndigoSurface,
        shape            = RoundedCornerShape(8.dp),
        modifier         = Modifier.border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
        title = {
            Text("Delete this reading?", style = MaterialTheme.typography.titleMedium, color = Gold)
        },
        text = {
            Column {
                Text(
                    text  = record.spread?.name ?: Spreads.byId(record.spreadId).name,
                    color = Ivory,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(rowText.castLine, color = DimIvory, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(10.dp))
                Text(
                    "It cannot be brought back.",
                    color = Ivory,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = ReversedText, style = MaterialTheme.typography.bodySmall)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep", color = DimIvory, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}

// ── Spread picker dialog ──────────────────────────────────────────────────────

@Composable
private fun SpreadPickerDialog(
    currentSpread: Spread,
    fullSkyUnlocked: Boolean,
    onSelect: (Spread) -> Unit,
    onUnlockRequested: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = IndigoSurface,
        shape            = RoundedCornerShape(8.dp),
        modifier         = Modifier.border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
        title = {
            Text(
                "Choose a spread",
                style = MaterialTheme.typography.titleMedium,
                color = Gold,
            )
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                items(Spreads.ALL) { spread ->
                    val isSelected = spread.id == currentSpread.id
                    val isLocked = spread.premium && !fullSkyUnlocked
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            // A locked spread's tap opens the unlock flow instead of
                            // selecting it — never a partial/teased selection.
                            .clickable {
                                if (isLocked) onUnlockRequested() else onSelect(spread)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                    ) {
                        Text(
                            text  = if (isSelected) "✦  " else "     ",
                            color = Gold,
                            fontSize = 10.sp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text  = spread.name,
                                    color = when {
                                        isSelected -> Gold
                                        isLocked   -> DimIvory
                                        else       -> Ivory
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                                if (isLocked) {
                                    Text(
                                        text  = "  ✧ Full Sky",
                                        color = DimIvory,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                            Text(
                                text  = spread.tagline,
                                color = DimIvory,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        Text(
                            text  = "${spread.positions.size} card${if (spread.positions.size == 1) "" else "s"}",
                            color = DimIvory,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                    if (spread.id != Spreads.ALL.last().id) {
                        HorizontalDivider(color = DimIvory.copy(alpha = 0.08f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = DimIvory, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}

// ── Ornamental divider: line ◆ line ──────────────────────────────────────────

@Composable
private fun OrnamentalDivider() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        HorizontalDivider(
            modifier  = Modifier.weight(1f),
            color     = DimIvory.copy(alpha = 0.25f),
            thickness = 1.dp,
        )
        Text(
            text     = "◆",
            color    = Gold.copy(alpha = 0.5f),
            fontSize = 8.sp,
            modifier = Modifier.padding(horizontal = 8.dp).clearAndSetSemantics {},
        )
        HorizontalDivider(
            modifier  = Modifier.weight(1f),
            color     = DimIvory.copy(alpha = 0.25f),
            thickness = 1.dp,
        )
    }
}

// ── Celestial rosette: rotating zodiac tick ring with lunar glyphs ────────────

@Composable
private fun CelestialRosette() {
    val transition = rememberInfiniteTransition(label = "rosette")
    val rotation by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(60_000, easing = LinearEasing), RepeatMode.Restart,
        ),
        label = "rotation",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(130.dp),
    ) {
        Canvas(modifier = Modifier.size(130.dp)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Soft radial glow behind everything
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Gold.copy(alpha = 0.20f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )

            // Middle hairline ring (static)
            drawCircle(
                color  = Gold.copy(alpha = 0.35f),
                radius = radius * 0.72f,
                center = center,
                style  = Stroke(0.5.dp.toPx()),
            )

            // Rotating outer ring with 12 zodiac tick marks
            rotate(rotation, pivot = center) {
                drawCircle(
                    color  = Gold.copy(alpha = 0.5f),
                    radius = radius - 1.dp.toPx(),
                    center = center,
                    style  = Stroke(1.dp.toPx()),
                )
                val tickOuter = radius - 1.dp.toPx()
                val tickInner = radius - 7.dp.toPx()
                for (i in 0 until 12) {
                    val angle = Math.toRadians(i * 30.0)
                    val cosA  = kotlin.math.cos(angle).toFloat()
                    val sinA  = kotlin.math.sin(angle).toFloat()
                    drawLine(
                        color = Gold.copy(alpha = 0.7f),
                        start = Offset(center.x + cosA * tickInner, center.y + sinA * tickInner),
                        end   = Offset(center.x + cosA * tickOuter, center.y + sinA * tickOuter),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
        }
        // Sized in dp, not sp: this is a picture, and must stay inside its ring when the
        // reader has large text turned on.
        Text(
            "☽ ✦ ☾",
            fontSize = with(LocalDensity.current) { 28.dp.toSp() },
            color = Gold,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}
