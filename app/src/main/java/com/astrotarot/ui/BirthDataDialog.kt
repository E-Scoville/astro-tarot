package com.astrotarot.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.location.Address
import android.location.Geocoder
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrotarot.R
import com.astrotarot.data.BirthData
import com.astrotarot.ui.theme.DimIvory
import com.astrotarot.ui.theme.Gold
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

private val BIRTH_DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm")

// A compact curated timezone list, so the birth time can be pinned to the zone it
// was recorded in. Kept local to this dialog rather than reaching into WelcomeScreen.
private val BIRTH_ZONES = listOf(
    "Pacific/Honolulu"    to "Honolulu",
    "America/Anchorage"   to "Anchorage",
    "America/Los_Angeles" to "Los Angeles / Seattle",
    "America/Denver"      to "Denver / Salt Lake City",
    "America/Phoenix"     to "Phoenix (no DST)",
    "America/Chicago"     to "Chicago / Dallas",
    "America/New_York"    to "New York / Miami",
    "America/Halifax"     to "Halifax / Atlantic",
    "America/Sao_Paulo"   to "São Paulo / Buenos Aires",
    "UTC"                 to "UTC",
    "Europe/London"       to "London / Dublin",
    "Europe/Paris"        to "Paris / Berlin / Rome",
    "Europe/Athens"       to "Athens / Helsinki / Cairo",
    "Europe/Moscow"       to "Moscow",
    "Asia/Dubai"          to "Dubai / Muscat",
    "Asia/Kolkata"        to "India",
    "Asia/Bangkok"        to "Bangkok / Jakarta",
    "Asia/Shanghai"       to "Beijing / Singapore",
    "Asia/Tokyo"          to "Tokyo / Seoul",
    "Australia/Sydney"    to "Sydney / Melbourne",
    "Pacific/Auckland"    to "Auckland",
)

private fun ZoneId.birthOffsetLabel(): String {
    val offset = ZonedDateTime.now(this).offset
    return if (offset == ZoneOffset.UTC) "UTC" else "UTC$offset"
}

private fun ZoneId.birthFriendlyLabel(): String =
    BIRTH_ZONES.find { ZoneId.of(it.first) == this }?.second ?: id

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

    var selectedZone by remember {
        mutableStateOf(
            initial?.zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
        )
    }
    var birthDateTime by remember {
        mutableStateOf(
            initial?.let {
                Instant.ofEpochMilli(it.birthUtcMillis).atZone(
                    runCatching { ZoneId.of(it.zoneId) }.getOrNull() ?: ZoneId.systemDefault()
                ).toLocalDateTime()
            }
        )
    }
    var showZonePicker by remember { mutableStateOf(false) }

    // Location: a place search plus an editable lat/lon, so a place with no geocoder
    // hit can still be entered by hand.
    var searchQuery   by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
    var isSearching   by remember { mutableStateOf(false) }
    var searchError   by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf(initial?.latitude?.toString() ?: "") }
    var lonText by remember { mutableStateOf(initial?.longitude?.toString() ?: "") }
    var label   by remember { mutableStateOf(initial?.label ?: "") }

    fun showDateTimePicker() {
        val base = birthDateTime ?: LocalDateTime.now(selectedZone)
        val cal = Calendar.getInstance().apply {
            set(base.year, base.monthValue - 1, base.dayOfMonth, base.hour, base.minute)
        }
        DatePickerDialog(
            context,
            R.style.AstroPickerDialog,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    R.style.AstroPickerDialog,
                    { _, hour, minute ->
                        birthDateTime = LocalDateTime.of(year, month + 1, day, hour, minute)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true,
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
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
                if (results.isEmpty()) searchError = "No places found — try a different name, or enter coordinates below."
                else searchResults = results
            } catch (e: Exception) {
                searchError = "Search unavailable. Check your connection, or enter coordinates below."
            }
            isSearching = false
        }
    }

    if (showZonePicker) {
        BirthZonePickerDialog(
            currentZone = selectedZone,
            onSelect    = { selectedZone = it },
            onDismiss   = { showZonePicker = false },
        )
    }

    val lat = latText.trim().toDoubleOrNull()
    val lon = lonText.trim().toDoubleOrNull()
    val canSave = birthDateTime != null &&
        lat != null && lat in -90.0..90.0 &&
        lon != null && lon in -180.0..180.0

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor   = Gold,
        unfocusedBorderColor = DimIvory,
        focusedLabelColor    = Gold,
        unfocusedLabelColor  = DimIvory,
        cursorColor          = Gold,
        focusedTextColor     = MaterialTheme.colorScheme.onBackground,
        unfocusedTextColor   = MaterialTheme.colorScheme.onBackground,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = IndigoSurface,
        shape            = RoundedCornerShape(8.dp),
        modifier         = Modifier.border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
        title = {
            Text("✦  Your Sky  ✦", style = MaterialTheme.typography.titleMedium, color = Gold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "Your birth moment and place, used to weight each draw against your own chart.",
                    color = DimIvory,
                    style = MaterialTheme.typography.bodySmall,
                )

                Spacer(Modifier.height(14.dp))

                // ── Birth date & time ─────────────────────────────────
                Text("Birth date & time", color = Ivory, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = ::showDateTimePicker,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, if (birthDateTime != null) Gold else DimIvory.copy(alpha = 0.4f),
                    ),
                ) {
                    Text(
                        text = birthDateTime?.let {
                            "${it.format(BIRTH_DATE_TIME_FMT)}  ${selectedZone.birthOffsetLabel()}"
                        } ?: "Select birth date & time",
                        color = if (birthDateTime != null) Gold else DimIvory,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Spacer(Modifier.height(6.dp))

                // ── Birth timezone ────────────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showZonePicker = true }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                ) {
                    Text("Birth timezone", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${selectedZone.birthFriendlyLabel()}  (${selectedZone.birthOffsetLabel()})",
                            color = Gold.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text("  ›", color = DimIvory, style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider(color = DimIvory.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 8.dp))

                // ── Birth place ───────────────────────────────────────
                Text("Birth place", color = Ivory, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it; searchError = "" },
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
                                    if (isSelected) IndigoCard else IndigoCard.copy(alpha = 0.5f),
                                    RoundedCornerShape(8.dp),
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) Gold else DimIvory.copy(alpha = 0.2f),
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable {
                                    latText = address.latitude.toString()
                                    lonText = address.longitude.toString()
                                    label = name
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(if (isSelected) "✦  " else "    ", color = Gold, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = name,
                                color = if (isSelected) Gold else DimIvory,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                    label = { Text("Place label (for your reference)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    "🔒  Private and on-device. Your birth data is stored only on this phone and is never uploaded or shared.",
                    color = DimIvory,
                    style = MaterialTheme.typography.labelSmall,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 15.sp,
                )

                if (initial != null) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { onClear(); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "✕  Forget my birth data",
                            color = ReversedRed,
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
                    val dt = birthDateTime ?: return@TextButton
                    val la = lat ?: return@TextButton
                    val lo = lon ?: return@TextButton
                    val resolvedLabel = label.trim().ifBlank {
                        // Fall back to the coordinates so a saved entry always reads back.
                        "%.3f, %.3f".format(la, lo)
                    }
                    onSave(
                        BirthData(
                            latitude       = la,
                            longitude      = lo,
                            birthUtcMillis = dt.atZone(selectedZone).toInstant().toEpochMilli(),
                            zoneId         = selectedZone.id,
                            label          = resolvedLabel,
                        )
                    )
                    onDismiss()
                },
            ) {
                Text(
                    "Save",
                    color = if (canSave) Gold else DimIvory.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DimIvory, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}

@Composable
private fun BirthZonePickerDialog(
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
            Text("Birth Timezone", style = MaterialTheme.typography.titleMedium, color = Gold)
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                items(BIRTH_ZONES) { (zoneIdStr, friendly) ->
                    val zoneId = ZoneId.of(zoneIdStr)
                    val isSelected = zoneId == currentZone
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(zoneId); onDismiss() }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                    ) {
                        Text(
                            text = if (isSelected) "✦  " else "     ",
                            color = Gold,
                            fontSize = 10.sp,
                        )
                        Column {
                            Text(
                                text = friendly,
                                color = if (isSelected) Gold else Ivory,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            )
                            Text(
                                text = zoneId.birthOffsetLabel(),
                                color = DimIvory,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    if (zoneIdStr != BIRTH_ZONES.last().first) {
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
