package com.astrotarot.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.astrotarot.data.ReadingRecord
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.ui.historyRowText
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.ReversedText
import com.astrotarot.ui.theme.SkyMist
import java.time.ZoneId

// ── Saved readings ────────────────────────────────────────────────────────────

@Composable
fun HistoryPickerDialog(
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
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = {
            Text(
                "Saved readings",
                style = MaterialTheme.typography.titleLarge,
                color = PaleGold,
            )
        },
        text = {
            Column {
            if (history.isEmpty()) {
                Text(
                    "Nothing saved yet. After a reading, choose Save reading and it will wait for you here.",
                    color = SkyMist,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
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
                                color = SkyMist,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            rowText.drawnLine?.let { drawn ->
                                Text(
                                    text  = drawn,
                                    color = SkyMist,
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
                            Text("Delete", color = SkyMist, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (record !== history.last()) {
                        HorizontalDivider(color = SkyMist.copy(alpha = 0.08f))
                    }
                }
            }
            // Older readings are never deleted to enforce this — they're just
            // not shown/restorable here until the Full Sky unlock lifts the cap.
            if (hiddenCount > 0) {
                HorizontalDivider(color = SkyMist.copy(alpha = 0.12f))
                Text(
                    text = "$hiddenCount earlier reading${if (hiddenCount == 1) "" else "s"} not shown.",
                    color = SkyMist,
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
                Text("Close", color = SkyMist, style = MaterialTheme.typography.bodySmall)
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
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = {
            Text("Delete this reading?", style = MaterialTheme.typography.titleLarge, color = PaleGold)
        },
        text = {
            Column {
                Text(
                    text  = record.spread?.name ?: Spreads.byId(record.spreadId).name,
                    color = Ivory,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(rowText.castLine, color = SkyMist, style = MaterialTheme.typography.labelSmall)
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
                Text("Keep", color = SkyMist, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}
