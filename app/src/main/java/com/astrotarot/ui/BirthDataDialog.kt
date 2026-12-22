package com.astrotarot.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.location.Address
import android.location.Geocoder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.astrotarot.R
import com.astrotarot.data.BirthData
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Midnight
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.PeacockRaised
import com.astrotarot.ui.theme.ReversedText
import com.astrotarot.ui.theme.SkyMist
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BIRTH_DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm")

private val BIRTH_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")

/** Every timezone in a country (ISO code), by the names java.time uses. */
private fun zonesOfCountry(countryCode: String?): List<ZoneId> {
    if (countryCode.isNullOrBlank()) return emptyList()
    return android.icu.util.TimeZone.getAvailableIDs(
        android.icu.util.TimeZone.SystemTimeZoneType.CANONICAL_LOCATION, countryCode, null,
    )
        // ICU still says "Asia/Calcutta"; the two names are the same zone.
        .map { if (it == "Asia/Calcutta") "Asia/Kolkata" else it }
        .mapNotNull { runCatching { ZoneId.of(it) }.getOrNull() }
}

private fun Address.birthDisplayName(): String = listOfNotNull(
    locality ?: featureName,
    adminArea,
    countryName,
).joinToString(", ")

/**
 * Art-Nouveau dialog for entering (or editing) the reader's birth data for "Your Sky".
 *
 * Reuses the same building blocks as the Welcome screen: the styled
 * [DatePickerDialog]/[TimePickerDialog] ([R.style.AstroPickerDialog]) for the birth
 * moment, and a [Geocoder] place search (with a manual lat/lon fallback) for the place.
 *
 * The birth data is stored only on this device — the dialog says so plainly — and is
 * consumed to build a natal chart at draw time; nothing is transmitted.
 *
 * @param initial   existing birth data to edit, or null for a fresh entry
 * @param onSave    called with the assembled [BirthData] when the user confirms
 * @param onClear   called when the user chooses to forget their saved birth data
 * @param onDismiss called to close without changes
 */
@Composable
fun BirthDataDialog(
    initial: BirthData?,
    onSave: (BirthData) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Everything typed here is saveable, so turning the phone does not lose it.
    // No zone until one is known: starting from the phone's own would quietly be wrong for
    // anyone born somewhere else.
    var zoneId by rememberSaveable { mutableStateOf(initial?.zoneId) }
    val zone = zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() }
    var birthDate by rememberSaveable {
        mutableStateOf(
            initial?.let {
                val z = runCatching { ZoneId.of(it.zoneId) }.getOrDefault(ZoneId.systemDefault())
                Instant.ofEpochMilli(it.birthUtcMillis).atZone(z).toLocalDateTime()
            }
        )
    }
    var timeUnknown by rememberSaveable { mutableStateOf(initial?.timeUnknown ?: false) }
    // Midday is the least wrong guess when the time is unknown. See natalChartFor.
    val birthMoment = birthDate?.let { if (timeUnknown) it.toLocalDate().atTime(12, 0) else it }
    var showZonePicker by rememberSaveable { mutableStateOf(false) }

    // Location: a place search plus an editable lat/lon, so a place with no geocoder
    // hit can still be entered by hand.
    var searchQuery   by rememberSaveable { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
    var isSearching   by remember { mutableStateOf(false) }
    var searchError   by rememberSaveable { mutableStateOf("") }
    var latText by rememberSaveable { mutableStateOf(initial?.latitude?.toString() ?: "") }
    var lonText by rememberSaveable { mutableStateOf(initial?.longitude?.toString() ?: "") }
    var label   by rememberSaveable { mutableStateOf(initial?.label ?: "") }
    var countryCode by rememberSaveable { mutableStateOf<String?>(null) }
    val countryZones = remember(countryCode) { zonesOfCountry(countryCode) }

    // Once the birthplace is known its country often settles the timezone. Where it does
    // not, a zone from some other country is certainly wrong, so ask again.
    fun settleZone(zones: List<ZoneId>, at: LocalDateTime?) {
        if (zones.isEmpty()) return
        val settled = zoneForPlace(zones, at)
        if (settled != null) zoneId = settled.id
        else if (zones.none { it.id == zoneId }) zoneId = null
    }

    fun pickTime(date: LocalDate) {
        val start = birthDate?.toLocalTime() ?: LocalTime.NOON
        TimePickerDialog(
            context,
            R.style.AstroPickerDialog,
            { _, hour, minute ->
                birthDate = date.atTime(hour, minute)
                settleZone(countryZones, birthDate)
            },
            start.hour,
            start.minute,
            true,
        ).show()
    }

    fun showDateTimePicker() {
        // Opening on today would mean scrolling back through decades of months.
        val base = birthDate?.toLocalDate() ?: LocalDate.now().minusYears(30).withDayOfYear(1)
        DatePickerDialog(
            context,
            R.style.AstroPickerDialog,
            { _, year, month, day ->
                val date = LocalDate.of(year, month + 1, day)
                if (timeUnknown) {
                    birthDate = date.atTime(12, 0)
                    settleZone(countryZones, birthDate)
                } else {
                    pickTime(date)
                }
            },
            base.year,
            base.monthValue - 1,
            base.dayOfMonth,
        ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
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
                if (results.isEmpty()) searchError = "No places found. Try a different name, or enter coordinates below."
                else searchResults = results
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                searchError = "The search isn't available right now. Check your connection, or enter coordinates below."
            }
            isSearching = false
        }
    }

    if (showZonePicker) {
        ZonePickerDialog(
            title       = "Birth timezone",
            currentZone = zone,
            at          = birthMoment,
            onSelect    = { zoneId = it.id },
            onDismiss   = { showZonePicker = false },
            zones       = countryZones.takeIf { it.isNotEmpty() }?.map { it.id to it.friendlyLabel() }
                ?: ALL_ZONES,
        )
    }

    val lat = latText.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
    val lon = lonText.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
    // What is still missing, in words, so a Save that cannot be pressed says why.
    val missing = listOfNotNull(
        "your birth date".takeIf { birthMoment == null },
        "your birthplace".takeIf { lat == null || lon == null },
        "the timezone there".takeIf { zone == null },
    )
    val canSave = missing.isEmpty()

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor   = Gold,
        unfocusedBorderColor = SkyMist,
        focusedLabelColor    = Gold,
        unfocusedLabelColor  = SkyMist,
        cursorColor          = Gold,
        focusedTextColor     = MaterialTheme.colorScheme.onBackground,
        unfocusedTextColor   = MaterialTheme.colorScheme.onBackground,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = {
            Text("Your birth chart", style = MaterialTheme.typography.titleLarge, color = PaleGold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "When and where you were born. Your own chart then weighs on every draw.",
                    color = SkyMist,
                    style = MaterialTheme.typography.bodySmall,
                )

                Spacer(Modifier.height(14.dp))

                // ── Birth date & time ─────────────────────────────────
                Text("Birth date and time", color = Ivory, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = ::showDateTimePicker,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(
                        1.dp, if (birthMoment != null) Gold else SkyMist.copy(alpha = 0.4f),
                    ),
                ) {
                    Text(
                        text = when {
                            birthMoment == null -> if (timeUnknown) "Select birth date" else "Select birth date and time"
                            timeUnknown         -> birthMoment.format(BIRTH_DATE_FMT)
                            else                -> birthMoment.format(BIRTH_DATE_TIME_FMT)
                        },
                        color = if (birthMoment != null) Gold else Ivory,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = timeUnknown, role = Role.Checkbox) { timeUnknown = it }
                        .heightIn(min = 48.dp),
                ) {
                    Checkbox(
                        checked = timeUnknown,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = Gold, uncheckedColor = SkyMist, checkmarkColor = Midnight,
                        ),
                    )
                    Text(
                        "I don't know the time",
                        color = Ivory,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
                if (timeUnknown) {
                    Text(
                        "That's fine. Your chart will leave out the Moon, which moves too fast to place without a time.",
                        color = SkyMist,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }

                HorizontalDivider(color = SkyMist.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 8.dp))

                // ── Birth place ───────────────────────────────────────
                Text("Birthplace", color = Ivory, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it; searchError = "" },
                        label = { Text("City or town") },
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
                        else Text("Search")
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
                        val name = address.birthDisplayName()
                        val isSelected = name == label
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .background(
                                    if (isSelected) PeacockRaised else PeacockRaised.copy(alpha = 0.5f),
                                    RoundedCornerShape(8.dp),
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) Gold else SkyMist.copy(alpha = 0.2f),
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable {
                                    latText = address.latitude.toString()
                                    lonText = address.longitude.toString()
                                    label = name
                                    countryCode = address.countryCode
                                    settleZone(zonesOfCountry(address.countryCode), birthMoment)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(if (isSelected) "✦  " else "    ", color = Gold, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = name,
                                color = if (isSelected) Gold else Ivory,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = { lonText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Name for this place") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(8.dp))

                // ── Birth timezone ────────────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { showZonePicker = true }
                        .heightIn(min = 48.dp)
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                ) {
                    Text("Timezone there", color = Ivory, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = (zone?.let { "${it.friendlyLabel()} (${it.offsetLabel(birthMoment)})" } ?: "Choose") + "  ›",
                        color = Gold,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (zone == null && countryZones.size > 1) {
                    Text(
                        "That country has more than one timezone. Choose the one for your birthplace.",
                        color = SkyMist,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }

                if (missing.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Still needed: ${missing.joinToString(", ")}.",
                        color = Gold,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    "Your birth details stay on this phone. They are never uploaded or shared.",
                    color = SkyMist,
                    style = MaterialTheme.typography.labelSmall,
                )

                if (initial != null) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { onClear(); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Delete my birth details",
                            color = ReversedText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val dt = birthMoment ?: return@TextButton
                    val z = zone ?: return@TextButton
                    val la = lat ?: return@TextButton
                    val lo = lon ?: return@TextButton
                    val resolvedLabel = label.trim().ifBlank {
                        // Fall back to the coordinates so a saved entry always reads back.
                        "%.3f, %.3f".format(Locale.ROOT, la, lo)
                    }
                    onSave(
                        BirthData(
                            latitude       = la,
                            longitude      = lo,
                            birthUtcMillis = dt.atZone(z).toInstant().toEpochMilli(),
                            zoneId         = z.id,
                            label          = resolvedLabel,
                            timeUnknown    = timeUnknown,
                        )
                    )
                    onDismiss()
                },
            ) {
                Text(
                    "Save",
                    color = if (canSave) Gold else SkyMist.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkyMist, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}
