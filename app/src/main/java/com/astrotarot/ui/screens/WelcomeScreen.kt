package com.astrotarot.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.astrotarot.R
import com.astrotarot.data.BirthData
import com.astrotarot.data.ReadingRecord
import com.astrotarot.data.ReminderTime
import com.astrotarot.engine.domain.model.Spread
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.ui.BirthDataDialog
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.artNouveauBackground
import com.astrotarot.ui.historyRowText
import com.astrotarot.ui.theme.DimIvory
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.GoldTextBrush
import com.astrotarot.ui.theme.IndigoCard
import com.astrotarot.ui.theme.IndigoSurface
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.ReversedRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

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

// Curated list of major timezone IDs with friendly labels
private val COMMON_ZONES = listOf(
    "Pacific/Honolulu"    to "Honolulu",
    "America/Anchorage"   to "Anchorage",
    "America/Los_Angeles" to "Los Angeles / Seattle",
    "America/Denver"      to "Denver / Salt Lake City",
    "America/Phoenix"     to "Phoenix (no DST)",
    "America/Chicago"     to "Chicago / Dallas",
    "America/New_York"    to "New York / Miami",
    "America/Halifax"     to "Halifax / Atlantic",
    "America/Sao_Paulo"   to "São Paulo / Buenos Aires",
    "Atlantic/Azores"     to "Azores",
    "UTC"                 to "UTC",
    "Europe/London"       to "London / Dublin",
    "Europe/Paris"        to "Paris / Berlin / Rome",
    "Europe/Athens"       to "Athens / Helsinki / Cairo",
    "Europe/Moscow"       to "Moscow",
    "Asia/Dubai"          to "Dubai / Muscat",
    "Asia/Karachi"        to "Karachi / Islamabad",
    "Asia/Kolkata"        to "India",
    "Asia/Dhaka"          to "Dhaka",
    "Asia/Bangkok"        to "Bangkok / Jakarta",
    "Asia/Shanghai"       to "Beijing / Singapore / Perth",
    "Asia/Tokyo"          to "Tokyo / Seoul",
    "Australia/Adelaide"  to "Adelaide",
    "Australia/Sydney"    to "Sydney / Melbourne",
    "Pacific/Auckland"    to "Auckland",
)

private fun ZoneId.friendlyLabel(): String =
    COMMON_ZONES.find { ZoneId.of(it.first) == this }?.second ?: id

private fun ZoneId.utcOffsetLabel(): String {
    val offset = ZonedDateTime.now(this).offset
    return if (offset == ZoneOffset.UTC) "UTC" else "UTC$offset"
}

@Composable
fun WelcomeScreen(
    state: ReadingUiState,
    onReadingRequested: (timestamp: Long, spread: Spread) -> Unit,
    onManualCoordinates: (lat: Double, lon: Double, timestamp: Long, spread: Spread) -> Unit,
    onShowInfo: () -> Unit,
    modifier: Modifier = Modifier,
    history: List<ReadingRecord> = emptyList(),
    onRestoreReading: (ReadingRecord) -> Unit = {},
    onDeleteReading: (ReadingRecord) -> Unit = {},
    // "Full Sky" one-time unlock (see docs/monetization.md). fullSkyUnlocked
    // mirrors EntitlementStore; the two callbacks route a tap on a locked
    // spread / the unlock affordance to BillingManager.purchaseFullSky(), and
    // "Restore purchases" to BillingManager.restorePurchases() — both stay
    // reachable near the paywall per the ethical guardrails in that doc.
    fullSkyUnlocked: Boolean = false,
    onUnlockRequested: () -> Unit = {},
    onRestorePurchasesRequested: () -> Unit = {},
    // "Your Sky" (premium natal weighting, see NatalStore). natalEnabled mirrors the
    // "read against my birth chart" toggle; birthData is the saved chart (or null).
    // The section is gated behind fullSkyUnlocked exactly like the premium spreads:
    // while locked, its only tap routes to onUnlockRequested.
    natalEnabled: Boolean = false,
    onNatalEnabledChange: (Boolean) -> Unit = {},
    birthData: BirthData? = null,
    onSaveBirthData: (BirthData) -> Unit = {},
    onClearBirthData: () -> Unit = {},
    // "The Daily Sky" (free retention feature). onTodaysSky casts the once-a-day
    // single-card draw (natal-weighted if eligible). The reminder settings mirror
    // DailySkyStore: dailySkyEnabled is the opt-in toggle (off by default), and
    // dailySkyTime is the local time-of-day it fires. dailySkyPermissionDenied is
    // true only when the reader enabled it but denied the notification permission.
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

    var showLocation  by remember { mutableStateOf(false) }
    var locationDenied by remember { mutableStateOf(false) }
    var showTime      by remember { mutableStateOf(false) }
    var showZonePicker by remember { mutableStateOf(false) }
    var showSpreadPicker by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showBirthDialog by remember { mutableStateOf(false) }
    var selectedSpread by remember { mutableStateOf(Spreads.ANGLES) }

    // Location search state
    var searchQuery     by remember { mutableStateOf("") }
    var searchResults   by remember { mutableStateOf<List<Address>>(emptyList()) }
    var selectedAddress by remember { mutableStateOf<Address?>(null) }
    var isSearching     by remember { mutableStateOf(false) }
    var searchError     by remember { mutableStateOf("") }

    // Custom time state — null means "now"
    var customTime    by remember { mutableStateOf<LocalDateTime?>(null) }
    var useCustomTime by remember { mutableStateOf(false) }
    var selectedZone  by remember { mutableStateOf(ZoneId.systemDefault()) }

    fun resolvedTimestamp(): Long =
        if (useCustomTime && customTime != null)
            customTime!!.atZone(selectedZone).toInstant().toEpochMilli()
        else
            System.currentTimeMillis()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) onReadingRequested(resolvedTimestamp(), selectedSpread)
        else {
            showLocation = true
            locationDenied = true
        }
    }

    // Today's Sky uses the same GPS/last-known location flow as a normal draw, but
    // always casts the single-card spread regardless of the selected spread.
    val todaysSkyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) onTodaysSky()
        else {
            showLocation = true
            locationDenied = true
        }
    }

    fun onTodaysSkyTapped() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) onTodaysSky()
        else todaysSkyPermissionLauncher.launch(LOCATION_PERMISSIONS)
    }

    fun onGpsButtonTapped() {
        // Defensive gate: the spread picker already routes taps on a locked
        // spread to the unlock flow instead of selecting it, so this should
        // be unreachable in practice — but a reading is never cast for a
        // premium spread while locked, full stop.
        if (selectedSpread.premium && !fullSkyUnlocked) {
            onUnlockRequested()
            return
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) onReadingRequested(resolvedTimestamp(), selectedSpread)
        else permissionLauncher.launch(LOCATION_PERMISSIONS)
    }

    fun onSearch() {
        if (searchQuery.isBlank()) return
        scope.launch {
            isSearching = true
            searchError = ""
            searchResults = emptyList()
            selectedAddress = null
            try {
                val geocoder = Geocoder(context)
                val results = withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocationName(searchQuery.trim(), 5) ?: emptyList()
                }
                if (results.isEmpty()) searchError = "No places found — try a different name"
                else searchResults = results
            } catch (e: Exception) {
                searchError = "Search unavailable. Check your connection."
            }
            isSearching = false
        }
    }

    fun showDateTimePicker() {
        val base = customTime ?: LocalDateTime.now(selectedZone)
        val cal = Calendar.getInstance().apply {
            set(base.year, base.monthValue - 1, base.dayOfMonth, base.hour, base.minute)
        }
        val dialog = DatePickerDialog(
            context,
            R.style.AstroPickerDialog,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    R.style.AstroPickerDialog,
                    { _, hour, minute ->
                        customTime = LocalDateTime.of(year, month + 1, day, hour, minute)
                        useCustomTime = true
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true,
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        )
        // The full historical/future date range is available to everyone — see
        // the "Date range: not gated" note in docs/monetization.md for why this
        // was deliberately kept free rather than reintroduced as a paywall lever.
        dialog.show()
    }

    // Reuses the styled 24-hour TimePickerDialog for the Daily Sky reminder time.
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
            currentZone = selectedZone,
            onSelect    = { selectedZone = it },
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
            currentSpread     = selectedSpread,
            fullSkyUnlocked   = fullSkyUnlocked,
            onSelect          = { selectedSpread = it },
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
        ) {
            CelestialRosette()

            Spacer(Modifier.height(36.dp))

            Text(
                text = "ASTRO TAROT",
                style = MaterialTheme.typography.displaySmall.copy(brush = GoldTextBrush),
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "The positions of the planets\nat this exact moment determine\nwhich cards appear.",
                style = MaterialTheme.typography.bodyMedium,
                color = DimIvory,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "The sky sets the odds.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Gold.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )

            Row {
                TextButton(onClick = onShowInfo) {
                    Text(
                        text = "How does this work?",
                        color = Gold.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (history.isNotEmpty()) {
                    TextButton(onClick = { showHistory = true }) {
                        Text(
                            text = "Saved readings",
                            color = Gold.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Spacer(Modifier.height(40.dp))

            // ── Spread selector row ───────────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showSpreadPicker = true }
                    .padding(vertical = 8.dp, horizontal = 2.dp),
            ) {
                Text("Spread", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = selectedSpread.name,
                        color = Gold.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("  ›", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                }
            }

            // ── Full Sky unlock affordance ─────────────────────────────
            // A single honest "unlock" tap plus an always-reachable restore
            // path — no scarcity, no badges beyond a plain lock glyph (see
            // Ethical guardrails in docs/monetization.md).
            if (!fullSkyUnlocked) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(onClick = onUnlockRequested) {
                        Text(
                            "🔒  Unlock the Full Sky",
                            color = Gold.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text("·", color = DimIvory.copy(alpha = 0.4f))
                    TextButton(onClick = onRestorePurchasesRequested) {
                        Text(
                            "Restore purchases",
                            color = DimIvory,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = ::onGpsButtonTapped,
                shape  = RoundedCornerShape(4.dp),
                border = BorderStroke(1.5.dp, GoldFrameBrush),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = IndigoSurface.copy(alpha = 0.4f),
                    contentColor   = Gold,
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("✦  DRAW A READING  ✦", fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            }

            Spacer(Modifier.height(10.dp))

            // ── Today's Sky: the free daily draw ──────────────────────
            // A one-tap single card drawn from the sky as it stands now (natal-
            // weighted for Full Sky readers). The same draw the daily reminder opens,
            // reachable here without waiting for a notification.
            TextButton(onClick = ::onTodaysSkyTapped) {
                Text(
                    "✦  Today's Sky  ✦",
                    color = Gold.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
            }

            Spacer(Modifier.height(8.dp))

            // ── Location search toggle ────────────────────────────────
            TextButton(onClick = { showLocation = !showLocation }) {
                Text(
                    text = if (showLocation) "⌃ Hide location search"
                           else "⌄ Choose a different location",
                    color = DimIvory,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                )
            }

            AnimatedVisibility(visible = showLocation, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    if (locationDenied) {
                        Text(
                            text = "Location access was denied — search for a place or enter a location manually below.",
                            color = DimIvory,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        )
                    }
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
                                if (selectedAddress != null) selectedAddress = null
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
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    if (searchResults.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        searchResults.forEach { address ->
                            val isSelected = address == selectedAddress
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) IndigoCard else IndigoCard.copy(alpha = 0.5f))
                                    .border(1.dp, if (isSelected) Gold else DimIvory.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .clickable { selectedAddress = address }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(if (isSelected) "✦  " else "    ", color = Gold, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = address.displayName(),
                                    color = if (isSelected) Gold else DimIvory,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (selectedAddress != null) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                if (selectedSpread.premium && !fullSkyUnlocked) {
                                    onUnlockRequested()
                                    return@OutlinedButton
                                }
                                val a = selectedAddress ?: return@OutlinedButton
                                onManualCoordinates(a.latitude, a.longitude, resolvedTimestamp(), selectedSpread)
                            },
                            shape  = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, GoldFrameBrush),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = IndigoSurface.copy(alpha = 0.4f),
                                contentColor   = Gold,
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(
                                "✦  DRAW FOR ${selectedAddress!!.displayName().uppercase()}  ✦",
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                    fontStyle = FontStyle.Italic,
                )
            }

            AnimatedVisibility(visible = showTime, enter = expandVertically(), exit = shrinkVertically()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                ) {
                    // ── Use current time toggle ───────────────────────
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Use current time", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = !useCustomTime,
                            onCheckedChange = { nowSelected ->
                                useCustomTime = !nowSelected
                                if (!nowSelected && customTime == null) showDateTimePicker()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor   = MaterialTheme.colorScheme.primary,
                                checkedTrackColor   = MaterialTheme.colorScheme.primaryContainer,
                                uncheckedThumbColor = DimIvory,
                                uncheckedTrackColor = DimIvory.copy(alpha = 0.3f),
                            ),
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // ── Date / time picker button ─────────────────────
                    val zoneOffset = selectedZone.utcOffsetLabel()
                    OutlinedButton(
                        onClick = ::showDateTimePicker,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(
                            1.dp, if (useCustomTime) Gold else DimIvory.copy(alpha = 0.4f),
                        ),
                    ) {
                        Text(
                            text = if (useCustomTime && customTime != null)
                                "${customTime!!.format(DATE_TIME_FMT)}  $zoneOffset"
                            else
                                "Select date & time",
                            color = if (useCustomTime) Gold else DimIvory,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    // ── Timezone selector row ─────────────────────────
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showZonePicker = true }
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                    ) {
                        Text("Timezone", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${selectedZone.friendlyLabel()}  ($zoneOffset)",
                                color = Gold.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text("  ›", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (useCustomTime && customTime != null) {
                        Spacer(Modifier.height(2.dp))
                        TextButton(onClick = { useCustomTime = false; customTime = null }) {
                            Text("✕  Clear — use current time", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // ── Your Sky: premium natal weighting ─────────────────────
            OrnamentalDivider()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "✦  Your Sky  ✦",
                    color = Gold.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Weight each draw against your own birth chart.",
                    color = DimIvory,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))

                if (!fullSkyUnlocked) {
                    // Premium gate — an honest preview of what natal weighting actually
                    // does, so the locked upsell shows its value instead of a bare lock.
                    // The only tap here still routes to the unlock flow, consistent with
                    // how locked spreads and hidden history behave.
                    Text(
                        "Unlock to weigh each reading against your own birth chart — so a card " +
                            "can arrive because Saturn is crossing your natal Sun right now, not " +
                            "just because it's in today's sky. Each card then shows the contact " +
                            "that drew it.",
                        color = DimIvory,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onUnlockRequested) {
                        Text(
                            "🔒  Unlock the Full Sky to read against your chart",
                            color = Gold.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Read against my birth chart",
                            color = DimIvory,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Switch(
                            checked = natalEnabled,
                            onCheckedChange = onNatalEnabledChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor   = MaterialTheme.colorScheme.primary,
                                checkedTrackColor   = MaterialTheme.colorScheme.primaryContainer,
                                uncheckedThumbColor = DimIvory,
                                uncheckedTrackColor = DimIvory.copy(alpha = 0.3f),
                            ),
                        )
                    }

                    if (birthData != null) {
                        val zone = runCatching { ZoneId.of(birthData.zoneId) }.getOrNull()
                            ?: ZoneId.systemDefault()
                        val castLine = Instant.ofEpochMilli(birthData.birthUtcMillis)
                            .atZone(zone).format(DATE_TIME_FMT)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = birthData.label,
                            color = Ivory,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$castLine  ${zone.utcOffsetLabel()}",
                            color = DimIvory,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                        )
                        if (natalEnabled) {
                            Text(
                                text = "Applied to every draw.",
                                color = Gold.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                        TextButton(onClick = { showBirthDialog = true }) {
                            Text(
                                "Edit birth data",
                                color = Gold.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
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
                            Text("✦  Set your birth data  ✦", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        if (natalEnabled) {
                            Text(
                                text = "Set your birth data to apply it.",
                                color = DimIvory,
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            // ── The Daily Sky: opt-in daily reminder ──────────────────
            OrnamentalDivider()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "✦  The Daily Sky  ✦",
                    color = Gold.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "A calm once-a-day note on the sky, inviting you back to draw Today's Sky.",
                    color = DimIvory,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Daily Sky reminder",
                        color = DimIvory,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Switch(
                        checked = dailySkyEnabled,
                        onCheckedChange = onDailySkyEnabledChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor   = MaterialTheme.colorScheme.primary,
                            checkedTrackColor   = MaterialTheme.colorScheme.primaryContainer,
                            uncheckedThumbColor = DimIvory,
                            uncheckedTrackColor = DimIvory.copy(alpha = 0.3f),
                        ),
                    )
                }

                // The time-of-day row: only meaningful while the reminder is on.
                if (dailySkyEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showDailySkyTimePicker() }
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                    ) {
                        Text("Remind me at", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = String.format("%02d:%02d", dailySkyTime.hour, dailySkyTime.minute),
                                color = Gold.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text("  ›", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        text = "Arrives around this time each day. It's free — the daily draw always is.",
                        color = DimIvory.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                    )
                }

                // Shown only when the reader turned it on but declined the permission.
                if (dailySkyPermissionDenied) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Notifications are off, so the reminder stays off. You can allow " +
                            "notifications for AstroTarot in Settings, then turn this on again.",
                        color = DimIvory,
                        style = MaterialTheme.typography.labelSmall,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }

            // ── Error message ─────────────────────────────────────────
            if (state is ReadingUiState.Error) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "⚠  ${state.message}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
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
                "Saved Readings",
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
                                    color = DimIvory.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                        // Deletion is irreversible and sits beside the tap target that
                        // opens the reading, so it asks first.
                        TextButton(
                            onClick = { pendingDelete = record },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("✕", color = DimIvory.copy(alpha = 0.5f), fontSize = 14.sp)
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
                    text = "$hiddenCount earlier reading${if (hiddenCount == 1) "" else "s"} hidden.",
                    color = DimIvory,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
                )
                TextButton(onClick = onUnlockRequested, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(
                        "🔒  Unlock the Full Sky to see your full history",
                        color = Gold.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DimIvory, style = MaterialTheme.typography.bodySmall)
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
            Text("Release this reading?", style = MaterialTheme.typography.titleMedium, color = Gold)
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
                    "It cannot be recovered.",
                    color = DimIvory.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Release", color = ReversedRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep", color = DimIvory, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}

// ── Timezone picker dialog ────────────────────────────────────────────────────

@Composable
private fun ZonePickerDialog(
    currentZone: ZoneId,
    onSelect: (ZoneId) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = IndigoSurface,
        shape            = RoundedCornerShape(8.dp),
        modifier         = Modifier.border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
        title = {
            Text(
                "Select Timezone",
                style = MaterialTheme.typography.titleMedium,
                color = Gold,
            )
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                items(COMMON_ZONES) { (zoneIdStr, label) ->
                    val zoneId     = ZoneId.of(zoneIdStr)
                    val isSelected = zoneId == currentZone
                    val offset     = zoneId.utcOffsetLabel()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(zoneId); onDismiss() }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                    ) {
                        Text(
                            text  = if (isSelected) "✦  " else "     ",
                            color = Gold,
                            fontSize = 10.sp,
                        )
                        Column {
                            Text(
                                text  = label,
                                color = if (isSelected) Gold else Ivory,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            )
                            Text(
                                text  = offset,
                                color = DimIvory,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    if (zoneIdStr != COMMON_ZONES.last().first) {
                        HorizontalDivider(color = DimIvory.copy(alpha = 0.08f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DimIvory, style = MaterialTheme.typography.bodySmall)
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
                "Select Spread",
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
                                        text  = "  🔒",
                                        color = DimIvory,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                            Text(
                                text  = if (isLocked) "Unlock the Full Sky to use this spread."
                                        else spread.tagline,
                                color = DimIvory,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        Text(
                            text  = "${spread.positions.size} card${if (spread.positions.size == 1) "" else "s"}",
                            color = DimIvory,
                            style = MaterialTheme.typography.labelSmall,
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
                Text("Cancel", color = DimIvory, style = MaterialTheme.typography.bodySmall)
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
            modifier = Modifier.padding(horizontal = 8.dp),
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
        Text("☽ ✦ ☾", fontSize = 28.sp, color = Gold)
    }
}
