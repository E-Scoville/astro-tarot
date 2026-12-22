package com.astrotarot.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrotarot.engine.domain.model.Aspect
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.ui.ASPECT_LORE
import com.astrotarot.ui.Lore
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.closeness
import com.astrotarot.ui.displayName
import com.astrotarot.ui.glyph
import com.astrotarot.ui.inWords
import com.astrotarot.ui.signAndDegree
import com.astrotarot.ui.theme.AstroSymbolsFamily
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.HarmonyTeal
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.ReversedText
import com.astrotarot.ui.theme.SkyMist
import com.astrotarot.ui.theme.TensionRose

// ── The sky in full ───────────────────────────────────────────────────────────

@Composable
internal fun AspectsDialog(aspects: List<Aspect>, onDismiss: () -> Unit) {
    SkyDialog("How the planets meet", onDismiss) {
        Text(
            if (aspects.isEmpty()) "No two planets were at a telling angle."
            else "Tap a row to learn what it means.",
            style = MaterialTheme.typography.labelMedium,
            color = SkyMist,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        aspects.sortedBy { it.orb }.forEach { AspectRow(it) }
    }
}

@Composable
internal fun PositionsDialog(state: ReadingUiState.Success, onDismiss: () -> Unit) {
    SkyDialog("Where the planets are", onDismiss) {
        state.positions.forEach { PlanetRow(it) }
        Text(
            text = "Rising: ${signAndDegree(state.ascendantDegree)}" +
                "\nMidheaven: ${signAndDegree(state.midheavenDegree)}",
            style = MaterialTheme.typography.bodySmall,
            color = SkyMist,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun SkyDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = PaleGold) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), content = content) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SkyMist, style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}

@Composable
private fun AspectRow(aspect: Aspect) {
    val color = if (aspect.type.isHarmonious) HarmonyTeal else TensionRose
    var showLore by remember { mutableStateOf(false) }
    if (showLore) {
        ASPECT_LORE[aspect.type]?.let { lore ->
            LoreDialog(lores = listOf(lore), onDismiss = { showLore = false })
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "What this means") { showLore = true }
            .heightIn(min = 48.dp)
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment     = Alignment.CenterVertically,
    ) {
        Text(
            aspect.inWords,
            style = MaterialTheme.typography.bodySmall, color = Ivory,
            modifier = Modifier.weight(1f),
        )
        Text(aspect.closeness, style = MaterialTheme.typography.bodySmall, color = color)
        Text("ⓘ", style = MaterialTheme.typography.bodySmall, color = SkyMist,
            modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
private fun PlanetRow(pos: PlanetPosition) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol(pos.planet.glyph, PaleGold)
        Text(
            pos.planet.displayName + if (pos.isRetrograde) ", retrograde" else "",
            style = MaterialTheme.typography.bodySmall,
            color = if (pos.isRetrograde) TensionRose else Ivory,
            modifier = Modifier.weight(1f),
        )
        Text(
            signAndDegree(pos.longitude),
            style = MaterialTheme.typography.bodySmall,
            color = SkyMist,
            modifier = Modifier.weight(1f),
        )
        Text("House ${pos.house}", style = MaterialTheme.typography.bodySmall, color = Gold)
    }
}

/** A planet or aspect sign beside its name, which is what gets read out. */
@Composable
internal fun Symbol(symbol: String, color: Color) {
    Text(
        symbol,
        fontFamily = AstroSymbolsFamily,
        fontSize = 20.sp,
        color = color,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

// ── Lore dialog ───────────────────────────────────────────────────────────────
// Tap-to-reveal plain-language explanation of a planet or aspect influence.

@Composable
internal fun LoreDialog(lores: List<Lore>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                lores.forEachIndexed { i, lore ->
                    if (i > 0) {
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = Gold.copy(alpha = 0.2f), thickness = 0.5.dp)
                        Spacer(Modifier.height(14.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Symbol(lore.glyph, PaleGold)
                        Text(
                            lore.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = PaleGold,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text  = lore.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ivory,
                    )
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

// ── Discard confirmation ─────────────────────────────────────────────────────
// Fires when leaving a reading that hasn't been kept — mirrors the confirmation
// already required to delete a *saved* reading, so an unsaved one gets the same
// courtesy instead of vanishing silently.

@Composable
fun DiscardReadingDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Night,
        shape            = RoundedCornerShape(14.dp),
        modifier         = Modifier.border(2.dp, GoldFrameBrush, RoundedCornerShape(14.dp)),
        title = {
            Text(
                text = "Leave without saving?",
                color = PaleGold,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = "This reading hasn't been saved. If you leave now, it's gone for good.",
                color = Ivory,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Leave", color = ReversedText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Stay", color = Ivory)
            }
        },
    )
}
