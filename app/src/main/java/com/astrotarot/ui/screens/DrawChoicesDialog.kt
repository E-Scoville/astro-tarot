package com.astrotarot.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrotarot.R
import com.astrotarot.engine.domain.model.Spread
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.ui.ChosenPlace
import com.astrotarot.ui.DrawChoices
import com.astrotarot.ui.ZonePickerDialog
import com.astrotarot.ui.art.Wave
import com.astrotarot.ui.displayName
import com.astrotarot.ui.friendlyLabel
import com.astrotarot.ui.offsetLabel
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.PeacockRaised
import com.astrotarot.ui.theme.SkyMist
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm")

private fun Address.displayName(): String = listOfNotNull(
    locality ?: featureName,
    adminArea,
    countryName,
).joinToString(", ")

/**
 * Everything the next draw depends on, in one place: the spread, where and when.
 * Changes take effect as they are made, so there is nothing to confirm.
 */
@Composable
fun DrawChoicesDialog(
    choices: DrawChoices,
    onChoicesChange: (DrawChoices) -> Unit,
    fullSkyUnlocked: Boolean,
    onUnlockRequested: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    var showZonePicker   by rememberSaveable { mutableStateOf(false) }
    var showSpreadPicker by rememberSaveable { mutableStateOf(false) }

    var searchQuery   by rememberSaveable { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
    var isSearching   by remember { mutableStateOf(false) }
    var searchError   by rememberSaveable { mutableStateOf("") }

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

    if (showZonePicker) {
        ZonePickerDialog(
            title       = "Timezone",
            currentZone = choices.zone,
            at          = choices.moment,
            onSelect    = { onChoicesChange(choices.copy(zoneId = it.id)) },
            onDismiss   = { showZonePicker = false },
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = {
            Text("Your next reading", style = MaterialTheme.typography.titleLarge, color = PaleGold)
        },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                SettingRow(
                    label = "Spread",
                    value = choices.spread.name,
                    onClick = { showSpreadPicker = true },
                )
                Wave(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp))

                Text(
                    "Place: ${choices.place?.name ?: "wherever you are"}",
                    color = Ivory,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = Gold,
                    unfocusedBorderColor = SkyMist,
                    focusedLabelColor    = Gold,
                    unfocusedLabelColor  = SkyMist,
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
                                .background(if (isSelected) PeacockRaised else PeacockRaised.copy(alpha = 0.5f))
                                .border(1.dp, if (isSelected) Gold else SkyMist.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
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
                            "Use where I am instead",
                            color = SkyMist,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Wave(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp))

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
                        1.dp, if (choices.moment != null) Gold else SkyMist.copy(alpha = 0.4f),
                    ),
                ) {
                    Text(
                        text = choices.moment?.format(DATE_TIME_FMT) ?: "Select date & time",
                        color = if (choices.moment != null) Gold else SkyMist,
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = PaleGold, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }
        },
    )
}

// ── Rows ──────────────────────────────────────────────────────────────────────

/** A label on the left, its current value on the right, and a tap that changes it. */
@Composable
internal fun SettingRow(label: String, value: String, onClick: () -> Unit) {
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
        Text(label, color = SkyMist, style = MaterialTheme.typography.bodySmall)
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
internal fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
        ArtSwitch(checked)
    }
}

// ── Spread picker ─────────────────────────────────────────────────────────────

@Composable
fun SpreadPickerDialog(
    currentSpread: Spread,
    fullSkyUnlocked: Boolean,
    onSelect: (Spread) -> Unit,
    onUnlockRequested: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = {
            Text(
                "Choose a spread",
                style = MaterialTheme.typography.titleLarge,
                color = PaleGold,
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
                                        isLocked   -> SkyMist
                                        else       -> Ivory
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                                if (isLocked) {
                                    Text(
                                        text  = "  ✧ Full Sky",
                                        color = SkyMist,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                            Text(
                                text  = spread.tagline,
                                color = SkyMist,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        Text(
                            text  = "${spread.positions.size} card${if (spread.positions.size == 1) "" else "s"}",
                            color = SkyMist,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                    if (spread.id != Spreads.ALL.last().id) {
                        HorizontalDivider(color = SkyMist.copy(alpha = 0.08f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SkyMist, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}
