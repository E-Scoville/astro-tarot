package com.astrotarot.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.engine.domain.model.SpreadPosition
import com.astrotarot.engine.domain.model.WeightedCard
import com.astrotarot.ui.ASPECT_LORE
import com.astrotarot.ui.Lore
import com.astrotarot.ui.PLANET_LORE
import com.astrotarot.ui.art.ArtPage
import com.astrotarot.ui.art.CartoucheButton
import com.astrotarot.ui.art.DETAIL_LILIES
import com.astrotarot.ui.art.LilyFoot
import com.astrotarot.ui.art.PageTitle
import com.astrotarot.ui.art.PaperPanel
import com.astrotarot.ui.art.TextLink
import com.astrotarot.ui.art.Wave
import com.astrotarot.ui.art.drawPlanet
import com.astrotarot.ui.art.drawZodiacRing
import com.astrotarot.ui.art.onPage
import com.astrotarot.ui.art.rememberSymbols
import com.astrotarot.ui.cardReason
import com.astrotarot.ui.markerLore
import com.astrotarot.ui.namedPlanet
import com.astrotarot.ui.positionName
import com.astrotarot.ui.positionTheme
import com.astrotarot.ui.shareCard
import com.astrotarot.ui.theme.Cream
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.Peacock
import com.astrotarot.ui.theme.ReversedText
import com.astrotarot.ui.theme.Rust

/** One card at full size: its place, why it came, what it means, and a question. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardDetailScreen(
    wc: WeightedCard,
    position: SpreadPosition?,
    positions: List<PlanetPosition>,
    ascendant: Double,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val symbols = rememberSymbols()
    val label = position?.label ?: ""
    val prompt = position?.prompt ?: ""

    var showLore by rememberSaveable { mutableStateOf(false) }
    val lores = remember(wc) { loresFor(wc) }
    if (showLore) LoreDialog(lores = lores, onDismiss = { showLore = false })

    ArtPage(modifier) { unit ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().drawBehind {
                onPage {
                    // The page is drawn from the top of the screen; this starts at the frame.
                    withTransform({ translate(0f, -22f) }) {
                        val center = Offset(412f, 396f)
                        drawCircle(Night, 316f, center, .85f)
                        drawZodiacRing(symbols, center, 270f, 318f, ascendant)
                        DETAIL_LILIES.drawOn(this)
                    }
                }
            },
        ) {
            Spacer(Modifier.height(unit * 74))
            CardFace(wc, Modifier.width(unit * 404))
            Spacer(Modifier.height(unit * 24))
            Text(
                listOf(positionName(label), positionTheme(label)).filter { it.isNotBlank() }.joinToString("  ·  "),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Cream,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = unit * 170),
            )
            PageTitle(wc.card.name, Modifier.padding(horizontal = unit * 110))
            if (wc.reversed) {
                Text(
                    "Reversed",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = ReversedText,
                )
            }
        }

        Spacer(Modifier.height(unit * 26))
        ReasonPanel(wc, positions, Modifier.padding(horizontal = unit * 46))

        Spacer(Modifier.height(20.dp))
        Text(
            if (wc.reversed) wc.card.reversedDescription else wc.card.baseDescription,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 25.sp),
            color = Ivory,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = unit * 90),
        )
        if (prompt.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Wave()
            Spacer(Modifier.height(8.dp))
            Text(
                prompt,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 24.sp),
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                color = PaleGold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = unit * 110),
            )
        }
        Spacer(Modifier.height(20.dp))
        Spacer(Modifier.weight(1f))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) {
            val wide = Modifier.widthIn(min = maxOf(unit * 252, 124.dp))
            CartoucheButton("Share", { shareCard(context, wc) }, wide, minHeight = 56.dp)
            CartoucheButton("Close", onClose, wide, strong = false, minHeight = 56.dp)
        }
        LilyFoot(unit) {
            if (lores.isNotEmpty()) {
                TextLink(
                    "About ${lores.first().title}  ›", { showLore = true },
                    color = Cream,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
        }
    }
}

/** Something to read about each planet and angle that the card's reason names, in that order. */
private fun loresFor(wc: WeightedCard): List<Lore> {
    val natal = wc.natalContact
    return if (natal != null) {
        listOfNotNull(PLANET_LORE[natal.transiting], ASPECT_LORE[natal.type], PLANET_LORE[natal.natal]).distinct()
    } else {
        listOfNotNull(
            wc.primaryInfluence?.let { PLANET_LORE[it] },
            if (wc.reversed) markerLore(wc.reversalMarker) else null,
        )
    }
}

/**
 * The signature payoff: why this card came up. Every card gets one. When no planet can
 * honestly be named, [cardReason] says so instead of the panel going missing.
 */
@Composable
private fun ReasonPanel(wc: WeightedCard, positions: List<PlanetPosition>, modifier: Modifier) {
    val reason = cardReason(wc, positions)
    val planet = wc.namedPlanet
    val symbols = rememberSymbols()
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        PaperPanel(Modifier.padding(top = if (planet != null) 18.dp else 0.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 14.dp),
            ) {
                Text(
                    "Why this card",
                    style = MaterialTheme.typography.titleLarge,
                    color = Peacock,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    reason.headline + ".",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 24.sp),
                    fontWeight = FontWeight.Bold,
                    color = Rust,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    reason.detail,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                    color = Ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (planet != null) {
            Canvas(Modifier.size(36.dp)) {
                drawPlanet(symbols, planet, center, 16.5.dp.toPx(), lit = true, line = 1.5.dp.toPx())
            }
        }
    }
}
