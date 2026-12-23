package com.astrotarot.ui.screens

import android.content.Context
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrotarot.engine.domain.model.WeightedCard
import com.astrotarot.ui.LocalSoundManager
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.SoundManager
import com.astrotarot.ui.art.ArtPage
import com.astrotarot.ui.art.CartoucheButton
import com.astrotarot.ui.art.LilyFoot
import com.astrotarot.ui.art.PAGE
import com.astrotarot.ui.art.PageTitle
import com.astrotarot.ui.art.PaperPanel
import com.astrotarot.ui.art.PictureType
import com.astrotarot.ui.art.TextLink
import com.astrotarot.ui.art.cardFrame
import com.astrotarot.ui.art.drawPlanet
import com.astrotarot.ui.art.drawStars
import com.astrotarot.ui.art.drawZodiacRing
import com.astrotarot.ui.art.onPage
import com.astrotarot.ui.art.onWheel
import com.astrotarot.ui.art.rememberSymbols
import com.astrotarot.ui.cardImageRes
import com.astrotarot.ui.cardInfluenceCaption
import com.astrotarot.ui.clockWords
import com.astrotarot.ui.closeness
import com.astrotarot.ui.dayWords
import com.astrotarot.ui.inWords
import com.astrotarot.ui.namedPlanet
import com.astrotarot.ui.positionName
import com.astrotarot.ui.spreadApart
import com.astrotarot.ui.theme.Cream
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.Peacock
import com.astrotarot.ui.theme.PeacockRaised
import com.astrotarot.ui.theme.ReversedText
import com.astrotarot.ui.theme.Rust
import com.astrotarot.ui.theme.SkyMist
import com.astrotarot.ui.whereWords
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

// The card scans' own proportions (452 × 809), so the art fills its frame exactly.
internal const val CARD_ASPECT = 452f / 809f

/**
 * A reading, from the first card turning over to the last word about it: the reveal
 * ([RevealScreen]), then the spread, then any one card ([CardDetailScreen]).
 */
@Composable
fun ReadingScreen(
    state: ReadingUiState.Success,
    onNewReading: () -> Unit,
    onKeepReading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A saved reading has had its reveal, so it opens on the finished spread. Someone who
    // has turned animations off in their phone's settings goes straight there too.
    val context = LocalContext.current
    var revealed by rememberSaveable(state.timestamp) {
        mutableStateOf(state.isSaved || !animationsOn(context))
    }
    // Which card is open, or -1.
    var openCard by rememberSaveable(state.timestamp) { mutableIntStateOf(-1) }
    val scroll = rememberScrollState()

    BackHandler(enabled = openCard >= 0) { openCard = -1 }

    val sound = LocalSoundManager.current
    LaunchedEffect(sound, revealed) { sound?.enter(if (revealed) SoundManager.Scene.READING else SoundManager.Scene.DRAWING) }
    DisposableEffect(sound) { onDispose { sound?.enter(SoundManager.Scene.BROWSING) } }

    val page = if (!revealed) -2 else openCard
    Crossfade(page, animationSpec = tween(400), label = "reading") { shown ->
        when {
            shown == -2 -> RevealScreen(state, onDone = { revealed = true }, modifier)
            shown >= 0 && shown < state.reading.size -> CardDetailScreen(
                wc        = state.reading[shown],
                position  = state.spread.positions.getOrNull(shown),
                positions = state.positions,
                ascendant = state.ascendantDegree,
                onClose   = { openCard = -1 },
                modifier  = modifier,
            )
            else -> FinishedReading(state, { openCard = it }, onNewReading, onKeepReading, scroll, modifier)
        }
    }
}

private fun animationsOn(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

/** "New York  ·  22 Dec, 4:15 pm" */
@Composable
internal fun whereAndWhen(state: ReadingUiState.Success): String {
    val at = castAt(state)
    val use24Hour = DateFormat.is24HourFormat(LocalContext.current)
    return whereWords(state.placeName, state.lat, state.lon) + "  ·  " +
        "${dayWords(at, LocalDateTime.now().year)}, ${clockWords(at, use24Hour)}"
}

internal fun castAt(state: ReadingUiState.Success): LocalDateTime =
    Instant.ofEpochMilli(state.timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()

// ── The finished reading ──────────────────────────────────────────────────────

@Composable
private fun FinishedReading(
    state: ReadingUiState.Success,
    onOpenCard: (Int) -> Unit,
    onNewReading: () -> Unit,
    onKeepReading: () -> Unit,
    scroll: ScrollState,
    modifier: Modifier,
) {
    ArtPage(modifier, scroll) { unit ->
        PictureType { Crest(state, unit) }
        Spacer(Modifier.height(unit * 30))
        Spread(state, unit, onOpenCard)
        Text(
            text = if (state.reading.size == 1) "Tap the card to read its meaning" else "Tap a card to read its meaning",
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            color = Cream,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
        )
        SkyPanel(state, Modifier.padding(horizontal = unit * 46))

        Spacer(Modifier.height(14.dp))
        // Readings are not kept unless asked for, so this is the only way one enters the
        // collection. Once kept it stays kept, and the button only says so.
        CartoucheButton(
            text = if (state.isSaved) "Saved" else "Save reading",
            onClick = onKeepReading,
            enabled = !state.isSaved,
            modifier = Modifier.widthIn(min = unit * 452),
        )
        Text(
            text = when {
                state.isSaved    -> "You'll find it under Saved on the first screen."
                state.saveFailed -> "It couldn't be saved. Your phone may be out of space. Try again."
                else             -> "A reading you don't save is gone once you leave it."
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (state.saveFailed) MaterialTheme.colorScheme.error else SkyMist,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 40.dp, vertical = 5.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.weight(1f))
        LilyFoot(unit) {
            CartoucheButton(
                "New reading", onNewReading,
                strong = false,
                minHeight = 52.dp,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                modifier = Modifier.widthIn(min = unit * 372),
            )
        }
    }
}

/** The lower half of the wheel, holding the reading's title. */
@Composable
private fun Crest(state: ReadingUiState.Success, unit: Dp) {
    val symbols = rememberSymbols()
    val named = remember(state) { state.reading.mapNotNull { it.namedPlanet }.toSet() }
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = unit * 442)
            .drawBehind {
                onPage {
                    // Hung from the bottom edge, so large type makes room without the ring
                    // cutting through it.
                    val center = Offset(412f, size.height * PAGE / size.width - 368f)
                    drawCircle(Night, 352f, center)
                    drawStars(center, 285f, alpha = .55f)
                    drawZodiacRing(symbols, center, 298f, 352f, state.ascendantDegree)
                    val spots = spreadApart(state.positions.map { it.longitude }, gap = 11.5)
                    state.positions.forEachIndexed { i, p ->
                        val at = onWheel(center, 256f, spots[i], state.ascendantDegree)
                        // Only the lower part of the ring is clear of the title.
                        if (at.y > center.y + 128f) drawPlanet(symbols, p.planet, at, lit = p.planet in named)
                    }
                }
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = unit * 124)
                .padding(top = unit * 48, bottom = unit * 186),
        ) {
            PageTitle("Your reading")
            Text(
                state.spread.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Cream,
                textAlign = TextAlign.Center,
            )
            Text(
                whereAndWhen(state),
                style = MaterialTheme.typography.labelMedium,
                color = SkyMist,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Spread(state: ReadingUiState.Success, unit: Dp, onOpenCard: (Int) -> Unit) {
    val count = state.reading.size
    // Up to three to a row, with partial rows centered. With large text on, two to a row,
    // so that names are not broken in the middle of a word.
    val perRow = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(horizontal = unit * 32),
    ) {
        state.reading.chunked(perRow).forEachIndexed { row, cards ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(unit * 18, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // A lone card has the screen to itself, so let it be seen.
                if (count == 1) {
                    SpreadCard(state, 0, onOpenCard, Modifier.width(unit * 400), large = true)
                } else {
                    val side = (perRow - cards.size) / 2f
                    if (side > 0f) Spacer(Modifier.weight(side))
                    cards.indices.forEach { SpreadCard(state, row * perRow + it, onOpenCard, Modifier.weight(1f)) }
                    if (side > 0f) Spacer(Modifier.weight(side))
                }
            }
        }
    }
}

@Composable
private fun SpreadCard(
    state: ReadingUiState.Success, index: Int, onOpenCard: (Int) -> Unit, modifier: Modifier, large: Boolean = false,
) {
    val wc = state.reading[index]
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClickLabel = "Read this card") { onOpenCard(index) },
    ) {
        CardFace(wc, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text(
            positionName(state.spread.positions.getOrNull(index)?.label ?: ""),
            style = MaterialTheme.typography.labelSmall,
            color = SkyMist,
            textAlign = TextAlign.Center,
        )
        Text(
            wc.card.name,
            style = if (large) MaterialTheme.typography.titleLarge
                    else MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            fontWeight = FontWeight.Bold,
            color = PaleGold,
            textAlign = TextAlign.Center,
        )
        Text(
            cardInfluenceCaption(wc),
            style = MaterialTheme.typography.labelSmall,
            color = if (wc.reversed) ReversedText else Cream,
            textAlign = TextAlign.Center,
        )
    }
}

/** The picture side of a card, turned over when it is reversed. */
@Composable
internal fun CardFace(wc: WeightedCard, modifier: Modifier = Modifier, describe: Boolean = false) {
    val context = LocalContext.current
    val image = remember(wc.card.name) { cardImageRes(context, wc.card.name) }
    Box(modifier.aspectRatio(CARD_ASPECT).cardFrame()) {
        if (image != 0) {
            Image(
                painter = painterResource(image),
                // The name is written beside every card, so by default it is not said twice.
                contentDescription = if (describe) wc.card.name + (if (wc.reversed) ", reversed" else "") else null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().rotate(if (wc.reversed) 180f else 0f),
            )
        } else {
            Box(Modifier.fillMaxSize().background(PeacockRaised).padding(8.dp), Alignment.Center) {
                Text(wc.card.name, style = MaterialTheme.typography.titleMedium, color = Ivory, textAlign = TextAlign.Center)
            }
        }
    }
}

// ── The sky behind it ─────────────────────────────────────────────────────────

/** The three closest meetings of planets, and the way to all the rest. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkyPanel(state: ReadingUiState.Success, modifier: Modifier) {
    var showAspects by rememberSaveable { mutableStateOf(false) }
    var showPositions by rememberSaveable { mutableStateOf(false) }
    if (showAspects) AspectsDialog(state.aspects, onDismiss = { showAspects = false })
    if (showPositions) PositionsDialog(state, onDismiss = { showPositions = false })

    val symbols = rememberSymbols()
    PaperPanel(modifier) {
        Text(
            "The sky behind it",
            style = MaterialTheme.typography.titleLarge,
            color = Peacock,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp).semantics { heading() },
        )
        state.aspects.sortedBy { it.orb }.take(3).forEach { aspect ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                Canvas(Modifier.size(width = 50.dp, height = 24.dp)) {
                    val r = 10.5.dp.toPx()
                    val y = size.height / 2
                    drawPlanet(symbols, aspect.planet1, Offset(r + 1.5.dp.toPx(), y), r, line = 1.5.dp.toPx())
                    drawPlanet(symbols, aspect.planet2, Offset(r + 27.5.dp.toPx(), y), r, line = 1.5.dp.toPx())
                }
                Text(
                    aspect.inWords,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                Text(aspect.closeness, style = MaterialTheme.typography.labelMedium, color = Rust)
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        ) {
            val style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.sp)
            TextLink("All ${state.aspects.size} aspects  ›", { showAspects = true }, color = Peacock, style = style)
            TextLink("Planet positions  ›", { showPositions = true }, color = Peacock, style = style)
        }
    }
}
