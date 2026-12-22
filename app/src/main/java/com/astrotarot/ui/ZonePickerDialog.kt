package com.astrotarot.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.SkyMist
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * A searchable list of timezones, each shown with its offset at [at] (or now).
 *
 * @param zones the zones to offer, as id and name; narrowed to a birthplace's country
 *              where that is known, otherwise all of them
 */
@Composable
fun ZonePickerDialog(
    title: String,
    currentZone: ZoneId?,
    at: LocalDateTime?,
    onSelect: (ZoneId) -> Unit,
    onDismiss: () -> Unit,
    zones: List<Pair<String, String>> = ALL_ZONES,
) {
    var query by rememberSaveable { mutableStateOf("") }
    // Searching always looks through every zone, so a narrowed list is never a dead end.
    val shown = remember(query, zones) {
        if (query.isBlank()) zones else matchingZones(query)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge, color = PaleGold)
        },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search by city") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = Gold,
                        unfocusedBorderColor = SkyMist,
                        focusedLabelColor    = Gold,
                        unfocusedLabelColor  = SkyMist,
                        cursorColor          = Gold,
                        focusedTextColor     = Ivory,
                        unfocusedTextColor   = Ivory,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                if (shown.isEmpty()) {
                    Text(
                        "No timezone by that name. Try the nearest large city.",
                        color = SkyMist,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                    items(shown, key = { it.first }) { (id, name) ->
                        val zone = ZoneId.of(id)
                        val isSelected = zone == currentZone
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = isSelected, role = Role.RadioButton) {
                                    onSelect(zone)
                                    onDismiss()
                                }
                                .heightIn(min = 48.dp)
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                name,
                                color = if (isSelected) Gold else Ivory,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            Text(
                                zone.offsetLabel(at),
                                color = SkyMist,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        HorizontalDivider(color = SkyMist.copy(alpha = 0.12f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkyMist, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}
