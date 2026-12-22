package com.astrotarot.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.astrotarot.ui.art.CartoucheButton
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.SkyMist

private val CONTENTS = listOf(
    "Your birth chart" to "Your own chart weighs on every draw, and each card names the contact that brought it.",
    "The Seven Planets" to "A seven-card spread with one card for each planet the ancients knew.",
    "The Twelve Houses" to "A twelve-card spread that covers every part of life.",
    "All your saved readings" to "Every reading you save stays in reach, not only the latest eight.",
)

/**
 * The page behind every locked feature: what the Full Sky holds and what it costs, with
 * buying and restoring in one place, and the outcome of either shown in [message].
 *
 * @param price the live price from Google Play, or null while it is unknown
 */
@Composable
fun FullSkyDialog(
    unlocked: Boolean,
    price: String?,
    busy: Boolean,
    message: String?,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = {
            Text("The Full Sky", style = MaterialTheme.typography.titleLarge, color = PaleGold)
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                CONTENTS.forEach { (name, what) ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Text(
                            name,
                            color = Ivory,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(what, color = SkyMist, style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (message != null) {
                    Text(
                        message,
                        color = Gold,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                if (!unlocked) {
                    CartoucheButton(
                        when {
                            busy          -> "One moment…"
                            price != null -> "Unlock for $price"
                            else          -> "Unlock"
                        },
                        onBuy,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (price != null) "One payment. No subscription."
                        else "One payment, no subscription. Google Play shows the price before you pay.",
                        color = SkyMist,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = onRestore, enabled = !busy) {
                        Text("Restore purchase", color = Gold, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    if (unlocked) "Done" else "Not now",
                    color = SkyMist,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
    )
}
