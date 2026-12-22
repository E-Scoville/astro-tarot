package com.astrotarot.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.astrotarot.engine.domain.model.Aspect
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.engine.domain.model.WeightedCard
import com.astrotarot.engine.domain.model.ZodiacSign
import com.astrotarot.ui.ASPECT_LORE
import com.astrotarot.ui.LocalSoundManager
import com.astrotarot.ui.Lore
import com.astrotarot.ui.PLANET_LORE
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.artNouveauBackground
import com.astrotarot.ui.cardImageRes
import com.astrotarot.ui.cardInfluenceCaption
import com.astrotarot.ui.cardReason
import com.astrotarot.ui.displayName
import com.astrotarot.ui.glyph
import com.astrotarot.ui.markerLore
import com.astrotarot.ui.shareCard
import com.astrotarot.ui.theme.CardBack
import com.astrotarot.ui.theme.DimIvory
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.GoldTextBrush
import com.astrotarot.ui.theme.HarmonyTeal
import com.astrotarot.ui.theme.IndigoCard
import com.astrotarot.ui.theme.IndigoSurface
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.ReversedRed
import com.astrotarot.ui.theme.ReversedText
import com.astrotarot.ui.theme.TensionRose
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm zzz")

// The card scans' own proportions (452 × 809), so the art fills its frame exactly.
private const val CARD_ASPECT = 452f / 809f

@Composable
fun ReadingScreen(
    state: ReadingUiState.Success,
    onNewReading: () -> Unit,
    onKeepReading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val castTime     = Instant.ofEpochMilli(state.timestamp)
        .atZone(ZoneId.systemDefault())
        .format(TIME_FMT)
    val soundManager = LocalSoundManager.current
    // The manager remembers the setting between readings, so start from what it says.
    var soundOn      by remember { mutableStateOf(!(soundManager?.muted ?: false)) }

    // How many cards have been turned over. Kept here and not in each card, so scrolling
    // away and back, or rotating the phone, does not deal them all again.
    val cardCount = state.reading.size
    var revealedCount by rememberSaveable(state.timestamp) { mutableIntStateOf(0) }
    LaunchedEffect(state.timestamp) {
        if (revealedCount >= cardCount) return@LaunchedEffect
        // For larger spreads (e.g. the Twelve Houses) a shorter per-card stagger keeps
        // the full reveal from taking forever; 3-card spreads keep the original pacing.
        val staggerMs = if (cardCount > 3) 200L else 500L
        delay(300L)
        while (revealedCount < cardCount) {
            soundManager?.playFlip()   // swoosh as the card begins to turn
            revealedCount++
            launch {
                delay(FLIP_MS / 2L)    // the face comes round halfway through the flip
                soundManager?.playReveal()
            }
            delay(staggerMs)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .artNouveauBackground()
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        // ── Header ────────────────────────────────────────────
        item {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "YOUR READING",
                    style = MaterialTheme.typography.titleLarge.copy(brush = GoldTextBrush),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                TextButton(
                    onClick = {
                        soundOn = !soundOn
                        soundManager?.muted = !soundOn
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = "Sound"
                        role = Role.Switch
                        toggleableState = ToggleableState(soundOn)
                        onClick {
                            soundOn = !soundOn
                            soundManager?.muted = !soundOn
                            true
                        }
                    },
                ) {
                    Text(
                        text = if (soundOn) "♪ on" else "♪ off",
                        color = if (soundOn) Gold else DimIvory,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Text(
                text = state.spread.name,
                style = MaterialTheme.typography.bodyMedium,
                color = Ivory,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = "$castTime  ·  ${"%.2f".format(state.lat)}°, ${"%.2f".format(state.lon)}°",
                style = MaterialTheme.typography.labelSmall,
                color = DimIvory,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(24.dp))
        }

        // ── Spread ──────────────────────────────────────────────
        item {
            // Grid of up to 3 cards per row; partial rows are centered. With large text on,
            // two to a row, so that names are not broken in the middle of a word.
            val perRow = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
            // A single-card spread gets a larger, centered presentation.
            state.reading.chunked(perRow).forEachIndexed { rowIdx, rowCards ->
                if (rowIdx > 0) Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val sidePad = if (cardCount == 1) 0f else (perRow - rowCards.size) / 2f
                    if (cardCount == 1) Spacer(Modifier.weight(1f))
                    if (sidePad > 0f) Spacer(Modifier.weight(sidePad))
                    rowCards.forEachIndexed { j, wc ->
                        val i = rowIdx * perRow + j
                        FlippingTarotCard(
                            weightedCard   = wc,
                            positionLabel  = state.spread.positions.getOrNull(i)?.label ?: "",
                            prompt         = state.spread.positions.getOrNull(i)?.prompt ?: "",
                            revealed       = i < revealedCount,
                            // A lone card has the screen to itself, so let it be seen.
                            large          = cardCount == 1,
                            modifier       = if (cardCount == 1) Modifier.widthIn(max = 220.dp)
                                             else Modifier.weight(1f),
                        )
                    }
                    if (cardCount == 1) Spacer(Modifier.weight(1f))
                    if (sidePad > 0f) Spacer(Modifier.weight(sidePad))
                }
            }
            Text(
                text = if (cardCount == 1) "Tap the card to read it" else "Tap any card to read it",
                style = MaterialTheme.typography.bodySmall,
                color = Gold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
            Spacer(Modifier.height(24.dp))
        }

        // ── Active Aspects ─────────────────────────────────────
        item {
            ExpandableSection(title = "How the planets meet (${state.aspects.size})") {
                if (state.aspects.isNotEmpty()) {
                    Text(
                        text = "Tap a row to learn what it means.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DimIvory,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                state.aspects.forEach { AspectRow(it) }
            }
            Spacer(Modifier.height(12.dp))
        }

        // ── Planet Positions ───────────────────────────────────
        item {
            ExpandableSection(title = "Where the planets are") {
                state.positions.forEach { PlanetRow(it) }
                Text(
                    text = "Rising: ${signAndDegree(state.ascendantDegree)}" +
                            "\nMidheaven: ${signAndDegree(state.midheavenDegree)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DimIvory,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.height(32.dp))
        }

        // ── Keep ───────────────────────────────────────────────
        item {
            // Readings are not kept unless asked for, so this is the only way one
            // enters the collection. Once kept it stays kept; the control becomes a
            // statement rather than a second action.
            androidx.compose.material3.OutlinedButton(
                onClick = onKeepReading,
                enabled = !state.isSaved,
                shape  = RoundedCornerShape(4.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (state.isSaved) DimIvory.copy(alpha = 0.25f) else Gold,
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = IndigoSurface.copy(alpha = 0.25f),
                    contentColor   = Gold,
                    disabledContentColor = DimIvory,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Text(
                    text = if (state.isSaved) "✦  SAVED  ✦" else "SAVE THIS READING",
                    letterSpacing = 2.sp,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Text(
                text = when {
                    state.isSaved    -> "You'll find it under Saved readings on the first screen."
                    state.saveFailed -> "It couldn't be saved. Your phone may be out of space. Try again."
                    else             -> "A reading you don't save is gone once you leave it."
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (state.saveFailed) MaterialTheme.colorScheme.error else DimIvory,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(16.dp))
        }

        // ── New Reading ────────────────────────────────────────
        item {
            androidx.compose.material3.OutlinedButton(
                onClick = onNewReading,
                shape  = RoundedCornerShape(4.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldFrameBrush),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = IndigoSurface.copy(alpha = 0.4f),
                    contentColor   = Gold,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            ) {
                Text("✦  NEW READING  ✦", fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ── Flipping card ─────────────────────────────────────────────────────────────

private const val FLIP_MS = 700

@Composable
fun FlippingTarotCard(
    weightedCard: WeightedCard,
    positionLabel: String,
    prompt: String,
    revealed: Boolean,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val context = LocalContext.current
    var showDetail by rememberSaveable { mutableStateOf(false) }

    val imageResId = remember(weightedCard.card.name) { cardImageRes(context, weightedCard.card.name) }

    val rotation by animateFloatAsState(
        targetValue    = if (revealed) 0f else 180f,
        animationSpec  = tween(FLIP_MS, easing = FastOutSlowInEasing),
        label          = "cardFlip",
    )
    val faceUp = rotation <= 90f

    if (showDetail) {
        CardDetailDialog(weightedCard, imageResId, positionLabel, prompt, onDismiss = { showDetail = false })
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.then(
            if (faceUp) Modifier.clickable(onClickLabel = "Read this card") { showDetail = true }
            else Modifier
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CARD_ASPECT)
                .graphicsLayer {
                    rotationY      = rotation
                    cameraDistance = 12f * density
                },
        ) {
            if (faceUp) {
                if (imageResId != 0) {
                    CardImageFace(imageResId, weightedCard.card.name, weightedCard.reversed)
                } else {
                    CardTextFace(weightedCard)
                }
            } else {
                Box(Modifier.graphicsLayer { rotationY = 180f }) { CardBackFace() }
            }
        }

        Spacer(Modifier.height(8.dp))

        // The caption appears with the face, never before it. Its space is taken up from
        // the start, so nothing below jumps as the cards turn.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = if (faceUp) Modifier else Modifier.alpha(0f).clearAndSetSemantics {},
        ) {
            Text(
                text       = weightedCard.card.name,
                style      = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color      = if (weightedCard.reversed) ReversedText else Gold,
                textAlign  = TextAlign.Center,
                lineHeight = if (large) 24.sp else 18.sp,
            )
            if (weightedCard.reversed) {
                Text(
                    text  = "reversed",
                    style = MaterialTheme.typography.labelSmall,
                    color = ReversedText,
                )
            }
            cardInfluenceCaption(weightedCard)?.let { caption ->
                Text(
                    text      = caption,
                    style     = MaterialTheme.typography.labelSmall,
                    color     = if (weightedCard.reversed) TensionRose else PaleGold,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Text(
            text      = positionLabel,
            style     = MaterialTheme.typography.labelSmall,
            color     = DimIvory,
            textAlign = TextAlign.Center,
            modifier  = Modifier.padding(top = 4.dp),
        )
    }
}

// ── Ornate card frame ─────────────────────────────────────────────────────────
// Draws a double border + L-shaped corner flourishes over the card content.

private fun Modifier.ornateFrame(accentColor: Color): Modifier = this
    .clip(RoundedCornerShape(6.dp))
    .drawWithContent {
        drawContent()
        val sw   = 1.dp.toPx()
        val r    = 6.dp.toPx()
        val ins  = 5.dp.toPx()   // inner border inset
        val cl   = 11.dp.toPx()  // corner L-mark length
        val lsw  = 1.5f * sw     // L-mark stroke width
        val w = size.width
        val h = size.height

        // Outer border
        drawRoundRect(color = accentColor, style = Stroke(sw), cornerRadius = CornerRadius(r))
        // Inner border
        drawRoundRect(
            color     = accentColor.copy(alpha = 0.35f),
            topLeft   = Offset(ins, ins),
            size      = Size(w - ins * 2, h - ins * 2),
            style     = Stroke(sw * 0.6f),
            cornerRadius = CornerRadius(r * 0.5f),
        )
        // Corner L-marks at inner border corners
        listOf(
            Offset(ins, ins) to Pair( 1f,  1f),
            Offset(w - ins, ins) to Pair(-1f,  1f),
            Offset(ins, h - ins) to Pair( 1f, -1f),
            Offset(w - ins, h - ins) to Pair(-1f, -1f),
        ).forEach { (corner, dir) ->
            drawLine(accentColor, corner, corner.copy(x = corner.x + dir.first  * cl), lsw)
            drawLine(accentColor, corner, corner.copy(y = corner.y + dir.second * cl), lsw)
        }
    }

// ── Card faces ────────────────────────────────────────────────────────────────

@Composable
private fun CardImageFace(resId: Int, cardName: String, reversed: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .ornateFrame(if (reversed) ReversedRed else Gold),
    ) {
        Image(
            painter = painterResource(resId),
            contentDescription = if (reversed) "$cardName, reversed" else cardName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .rotate(if (reversed) 180f else 0f),
        )
    }
}

@Composable
private fun CardTextFace(wc: WeightedCard) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IndigoCard)
            .ornateFrame(if (wc.reversed) ReversedRed else Gold)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text       = wc.card.name.uppercase(),
            style      = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color      = if (wc.reversed) ReversedText else Gold,
            textAlign  = TextAlign.Center,
            lineHeight = 16.sp,
            maxLines   = 2,
            overflow   = TextOverflow.Ellipsis,
        )
        if (wc.reversed) {
            Text("REVERSED", style = MaterialTheme.typography.labelSmall,
                color = ReversedText)
        } else {
            Spacer(Modifier.height(12.dp))
        }
        Text(
            text      = if (wc.reversed) wc.card.reversedDescription else wc.card.baseDescription,
            style     = MaterialTheme.typography.labelSmall,
            color     = Ivory,
            textAlign = TextAlign.Center,
            maxLines  = 6,
            overflow  = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CardBackFace() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Clip first: the pattern's diagonals run past the card's edges.
            .clip(RoundedCornerShape(6.dp))
            .background(CardBack)
            .drawWithContent {
                drawContent()
                drawArtNouveauPattern()
            }
            .ornateFrame(Gold.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Text("✦", fontSize = 24.sp, color = Gold.copy(alpha = 0.50f))
    }
}

// ── Art Nouveau card-back pattern ─────────────────────────────────────────────

private fun DrawScope.drawArtNouveauPattern() {
    val w    = size.width
    val h    = size.height
    val cx   = w / 2f
    val cy   = h / 2f
    val ss   = minOf(w, h)
    val hair = 0.5.dp.toPx()
    val fine = 0.8.dp.toPx()
    val g    = Gold

    // ── Micro crosshatch background texture ──────────────────────────────
    val spacing = 10.dp.toPx()
    var pos = -h
    while (pos < w + h) {
        drawLine(g.copy(alpha = 0.055f), Offset(pos, 0f), Offset(pos + h, h), hair)
        drawLine(g.copy(alpha = 0.055f), Offset(pos, 0f), Offset(pos - h, h), hair)
        pos += spacing
    }

    // ── Corner vine brackets ─────────────────────────────────────────────
    // Each corner: two nested bezier arcs + a leaf bud at the midpoint
    val ins    = 10.dp.toPx()   // inset from card edge (inside ornateFrame)
    val vLen   = ss * 0.20f     // vine length
    listOf(
        Offset(ins, ins)         to Pair( 1f,  1f),   // TL
        Offset(w - ins, ins)     to Pair(-1f,  1f),   // TR
        Offset(ins, h - ins)     to Pair( 1f, -1f),   // BL
        Offset(w - ins, h - ins) to Pair(-1f, -1f),   // BR
    ).forEach { (c, d) ->
        val (dx, dy) = d
        // Outer arc
        drawPath(Path().apply {
            moveTo(c.x + dx * vLen, c.y)
            cubicTo(
                c.x + dx * vLen * 0.55f, c.y,
                c.x,                      c.y + dy * vLen * 0.55f,
                c.x,                      c.y + dy * vLen,
            )
        }, g.copy(alpha = 0.26f), style = Stroke(hair))
        // Inner echo arc
        val gap = 4.dp.toPx()
        drawPath(Path().apply {
            moveTo(c.x + dx * (vLen - gap), c.y + dy * gap)
            cubicTo(
                c.x + dx * (vLen - gap) * 0.55f, c.y + dy * gap,
                c.x + dx * gap,                   c.y + dy * (vLen - gap) * 0.55f,
                c.x + dx * gap,                   c.y + dy * (vLen - gap),
            )
        }, g.copy(alpha = 0.14f), style = Stroke(hair * 0.7f))
        // Leaf bud at arc midpoint
        val lx = c.x + dx * vLen * 0.46f
        val ly = c.y + dy * vLen * 0.46f
        val lr = 2.2.dp.toPx()
        withTransform({
            rotate(if (dx == dy) 45f else -45f, pivot = Offset(lx, ly))
        }) {
            drawOval(g.copy(alpha = 0.30f),
                topLeft = Offset(lx - lr * 0.55f, ly - lr * 1.1f),
                size    = Size(lr * 1.1f, lr * 2.2f),
                style   = Stroke(hair))
        }
    }

    // ── Mid-edge diamond accents ──────────────────────────────────────────
    val ds = 3.8.dp.toPx()
    listOf(
        Offset(cx, ins),         // top
        Offset(cx, h - ins),     // bottom
        Offset(ins, cy),         // left
        Offset(w - ins, cy),     // right
    ).forEach { pt ->
        drawPath(Path().apply {
            moveTo(pt.x,        pt.y - ds)
            lineTo(pt.x + ds * 0.55f, pt.y)
            lineTo(pt.x,        pt.y + ds)
            lineTo(pt.x - ds * 0.55f, pt.y)
            close()
        }, g.copy(alpha = 0.38f))
    }

    // ── Central Art Nouveau medallion ─────────────────────────────────────
    val R  = ss * 0.29f          // outer petal ring radius
    val r1 = ss * 0.17f          // inner ring / petal base radius
    val r2 = ss * 0.08f          // center circle radius

    // Outer guide circle (hairline)
    drawCircle(g.copy(alpha = 0.18f), R, Offset(cx, cy), style = Stroke(hair))

    // 8 petal ovals — each is an oval centred on the mid-ring, rotated outward
    val petalRingR = (R + r1) / 2f
    val petalH     = (R - r1) * 0.88f
    val petalW     = petalH * 0.38f
    for (i in 0..7) {
        val angle = (2.0 * PI * i / 8).toFloat()
        val px    = cx + petalRingR * cos(angle)
        val py    = cy + petalRingR * sin(angle)
        withTransform({
            rotate(degrees = angle * (180f / PI.toFloat()) + 90f, pivot = Offset(px, py))
        }) {
            drawOval(g.copy(alpha = 0.22f),
                topLeft = Offset(px - petalW / 2f, py - petalH / 2f),
                size    = Size(petalW, petalH),
                style   = Stroke(hair))
        }
    }

    // 8 tiny dots on the inner ring between petals
    for (i in 0..7) {
        val angle = (2.0 * PI * (i + 0.5) / 8).toFloat()
        drawCircle(g.copy(alpha = 0.38f),
            radius = 1.1.dp.toPx(),
            center = Offset(cx + r1 * cos(angle), cy + r1 * sin(angle)))
    }

    // Inner ring
    drawCircle(g.copy(alpha = 0.28f), r1, Offset(cx, cy), style = Stroke(fine))

    // 4-line cross through the inner ring
    drawLine(g.copy(alpha = 0.22f), Offset(cx, cy - r1), Offset(cx, cy + r1), hair)
    drawLine(g.copy(alpha = 0.22f), Offset(cx - r1, cy), Offset(cx + r1, cy), hair)

    // 45° diagonal cross (lighter)
    val diag = r1 * 0.70f
    drawLine(g.copy(alpha = 0.12f), Offset(cx - diag, cy - diag), Offset(cx + diag, cy + diag), hair)
    drawLine(g.copy(alpha = 0.12f), Offset(cx + diag, cy - diag), Offset(cx - diag, cy + diag), hair)

    // Center circle
    drawCircle(g.copy(alpha = 0.48f), r2, Offset(cx, cy), style = Stroke(fine))

    // Tiny filled center dot
    drawCircle(g.copy(alpha = 0.40f), r2 * 0.32f, Offset(cx, cy))
}

// ── Card detail dialog ────────────────────────────────────────────────────────

@Composable
private fun CardDetailDialog(
    wc: WeightedCard,
    imageResId: Int,
    positionLabel: String,
    prompt: String,
    onDismiss: () -> Unit,
) {
    val nameColor = if (wc.reversed) ReversedText else Gold
    val description = if (wc.reversed) wc.card.reversedDescription else wc.card.baseDescription
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape  = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = IndigoSurface),
            border = BorderStroke(1.dp, Gold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            // The text scrolls and the buttons do not, so Close is always in reach however
            // small the phone or large the type.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp),
            ) {
                if (positionLabel.isNotBlank()) {
                    Text(
                        text      = positionLabel,
                        style     = MaterialTheme.typography.bodySmall,
                        color     = DimIvory,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (imageResId != 0) {
                    Image(
                        painter = painterResource(imageResId),
                        // The name follows as text, so reading it here too would say it twice.
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(300.dp)
                            .aspectRatio(CARD_ASPECT)
                            .ornateFrame(if (wc.reversed) ReversedRed else Gold)
                            .rotate(if (wc.reversed) 180f else 0f),
                    )
                    Spacer(Modifier.height(14.dp))
                }

                Text(
                    text       = wc.card.name,
                    style      = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color      = nameColor,
                    textAlign  = TextAlign.Center,
                    modifier   = Modifier.semantics { heading() },
                )
                if (wc.reversed) {
                    Text(
                        text  = "Reversed",
                        color = ReversedText,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text      = description,
                    style     = MaterialTheme.typography.bodyMedium,
                    color     = Ivory,
                    textAlign = TextAlign.Center,
                )

                if (prompt.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text      = prompt,
                        style     = MaterialTheme.typography.bodyMedium,
                        color     = PaleGold,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center,
                    )
                }

                CardReasonPanel(wc)

                Spacer(Modifier.height(10.dp))
            }

            // Share fires off a generated card image (falling back to a
            // text share if image generation fails); see ShareCard.kt.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            ) {
                TextButton(onClick = { shareCard(context, wc) }) {
                    Text("Share", color = Gold)
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = Ivory)
                }
            }
        }
    }
}

// ── Why this card ─────────────────────────────────────────────────────────────

/**
 * The signature payoff: why this card came up. Every card gets one. When no planet can
 * honestly be named, [cardReason] says so instead of the panel going missing.
 */
@Composable
private fun CardReasonPanel(wc: WeightedCard) {
    val reason = cardReason(wc)
    val natal = wc.natalContact
    // The same planets the wording names, in the order it names them.
    val lores = if (natal != null) {
        listOfNotNull(PLANET_LORE[natal.transiting], ASPECT_LORE[natal.type], PLANET_LORE[natal.natal]).distinct()
    } else {
        listOfNotNull(
            wc.primaryInfluence?.let { PLANET_LORE[it] },
            if (wc.reversed) markerLore(wc.reversalMarker) else null,
        )
    }

    var showLore by remember { mutableStateOf(false) }
    if (showLore) LoreDialog(lores = lores, onDismiss = { showLore = false })

    val accentColor = if (wc.reversed) TensionRose else Gold
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accentColor.copy(alpha = 0.08f))
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .then(
                if (lores.isEmpty()) Modifier
                else Modifier.clickable(onClickLabel = "What this influence means") { showLore = true }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text  = "Why this card",
            color = DimIvory,
            style = MaterialTheme.typography.labelSmall,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text       = reason.headline,
            color      = accentColor,
            style      = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            textAlign  = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text      = reason.detail,
            color     = Ivory,
            style     = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
        if (lores.isNotEmpty()) {
            Text(
                text     = "Tap to learn more",
                color    = accentColor,
                style    = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

// ── Expandable section ────────────────────────────────────────────────────────

@Composable
private fun ExpandableSection(title: String, content: @Composable () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surface)
            .ornateFrame(Gold.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = if (expanded) "Close" else "Open") { expanded = !expanded }
                .semantics {
                    heading()
                    stateDescription = if (expanded) "Open" else "Closed"
                }
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically,
        ) {
            // Decorative ruled title: line ✦ TITLE ✦ line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                HorizontalDivider(
                    modifier = Modifier.width(12.dp),
                    color    = Gold.copy(alpha = 0.5f),
                    thickness = 0.5.dp,
                )
                Text(
                    " ✦ ",
                    color    = Gold.copy(alpha = 0.6f),
                    fontSize = 8.sp,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Text(
                    title,
                    style        = MaterialTheme.typography.labelLarge,
                    color        = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                if (expanded) "▲" else "▼",
                color = DimIvory,
                fontSize = 12.sp,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                HorizontalDivider(color = Gold.copy(alpha = 0.2f), thickness = 0.5.dp)
                Spacer(Modifier.height(10.dp))
                content()
            }
        }
    }
}

// ── Aspect row ────────────────────────────────────────────────────────────────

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
            "${aspect.planet1.displayName} ${aspect.type.symbol} ${aspect.planet2.displayName}",
            style = MaterialTheme.typography.bodySmall, color = Ivory,
            modifier = Modifier.weight(1f),
        )
        Text(aspect.type.label, style = MaterialTheme.typography.bodySmall, color = color)
        Text("ⓘ", style = MaterialTheme.typography.bodySmall, color = DimIvory,
            modifier = Modifier.clearAndSetSemantics {})
    }
}

// ── Lore dialog ───────────────────────────────────────────────────────────────
// Tap-to-reveal plain-language explanation of a planet or aspect influence.

@Composable
private fun LoreDialog(lores: List<Lore>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = IndigoSurface,
        shape            = RoundedCornerShape(8.dp),
        modifier         = Modifier.border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                lores.forEachIndexed { i, lore ->
                    if (i > 0) {
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = Gold.copy(alpha = 0.2f), thickness = 0.5.dp)
                        Spacer(Modifier.height(14.dp))
                    }
                    Text(
                        text  = "${lore.glyph}  ${lore.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Gold,
                        letterSpacing = 1.sp,
                    )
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
                Text("Close", color = DimIvory, style = MaterialTheme.typography.bodySmall)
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
        containerColor   = IndigoSurface,
        shape            = RoundedCornerShape(8.dp),
        modifier         = Modifier.border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
        title = {
            Text(
                text = "Leave without saving?",
                color = Gold,
                style = MaterialTheme.typography.titleMedium,
                letterSpacing = 1.sp,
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

// ── Planet row ────────────────────────────────────────────────────────────────

/** "Capricorn 15°": where a planet stands as astrologers say it, not 285° round the circle. */
private fun signAndDegree(longitude: Double): String {
    val along = ((longitude % 360.0) + 360.0) % 360.0
    val sign = ZodiacSign.entries[(along / 30.0).toInt().coerceIn(0, 11)]
    return "${sign.name.lowercase().replaceFirstChar { it.uppercase() }} ${(along % 30.0).toInt()}°"
}

@Composable
private fun PlanetRow(pos: PlanetPosition) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "${pos.planet.glyph} ${pos.planet.displayName}" + if (pos.isRetrograde) " ℞" else "",
            style = MaterialTheme.typography.bodySmall,
            color = if (pos.isRetrograde) TensionRose else Ivory,
            modifier = Modifier.weight(1f),
        )
        Text(
            signAndDegree(pos.longitude),
            style = MaterialTheme.typography.bodySmall,
            color = DimIvory,
            modifier = Modifier.weight(1f),
        )
        Text("House ${pos.house}", style = MaterialTheme.typography.bodySmall, color = Gold)
    }
}
