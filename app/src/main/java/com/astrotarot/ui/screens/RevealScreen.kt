package com.astrotarot.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.WeightedCard
import com.astrotarot.ui.LocalSoundManager
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.art.GLOW
import com.astrotarot.ui.art.LilyFoot
import com.astrotarot.ui.art.PAGE
import com.astrotarot.ui.art.PictureType
import com.astrotarot.ui.art.REVEAL_LILIES
import com.astrotarot.ui.art.drawCardBack
import com.astrotarot.ui.art.drawGlow
import com.astrotarot.ui.art.drawPlanet
import com.astrotarot.ui.art.drawStars
import com.astrotarot.ui.art.drawZodiacRing
import com.astrotarot.ui.art.goldFrame
import com.astrotarot.ui.art.onWheel
import com.astrotarot.ui.art.peacockGround
import com.astrotarot.ui.art.rememberSymbols
import com.astrotarot.ui.art.smooth
import com.astrotarot.ui.art.taperedPath
import com.astrotarot.ui.cardReason
import com.astrotarot.ui.clockWords
import com.astrotarot.ui.dayWords
import com.astrotarot.ui.namedPlanet
import com.astrotarot.ui.positionName
import com.astrotarot.ui.shortPlace
import com.astrotarot.ui.spreadApart
import com.astrotarot.ui.theme.Cream
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.HarmonyTeal
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.Peacock
import com.astrotarot.ui.theme.SkyMist
import com.astrotarot.ui.theme.TensionRose
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val FLIP_MS = 700

/** The wheel fills a square this many units across, leaving a little room round its edge. */
private const val WHEEL_PAGE = 740f
private val MIDDLE = Offset(WHEEL_PAGE / 2, WHEEL_PAGE / 2)
private const val RING_OUTER = 356f
private const val RING_INNER = 298f
private const val PLANETS_AT = 256f

/**
 * The reveal. For each card in turn, the planet that brought it lights up on the wheel, a
 * gold thread runs from it down to the card, and the card turns over. A card that no
 * single planet brought turns over without a thread. A tap anywhere skips to the end.
 */
@Composable
internal fun RevealScreen(state: ReadingUiState.Success, onDone: () -> Unit, modifier: Modifier = Modifier) =
    PictureType { Reveal(state, onDone, modifier) }

@Composable
private fun Reveal(state: ReadingUiState.Success, onDone: () -> Unit, modifier: Modifier) {
    val sound = LocalSoundManager.current
    val count = state.reading.size
    // Kept across a rotation, so the phone turning does not deal the cards again.
    var current by rememberSaveable { mutableIntStateOf(0) }
    var turned by rememberSaveable { mutableIntStateOf(0) }
    val thread = remember { Animatable(0f) }
    val spots = remember(state) { planetSpots(state) }

    LaunchedEffect(state.timestamp) {
        // Three cards can take their time. Seven or twelve go quicker, or it would drag.
        val brisk = count > 3
        delay(500)
        // Slower or faster when the phone's animation speed has been changed.
        val pace = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        for (i in current until count) {
            current = i
            thread.snapTo(0f)
            val planet = state.reading[i].namedPlanet
            val threadMs = if (planet == null) 0 else if (brisk) 350 else 750
            launch { sound?.playVoice(i, count, planet, state.reading[i].reversed, (threadMs * pace).toLong()) }
            if (planet != null) {
                sound?.playThread(i, brisk)
                thread.animateTo(1f, tween(threadMs, easing = FastOutSlowInEasing))
            }
            sound?.playFlip(i)
            turned = i + 1
            launch {
                delay(FLIP_MS / 2L)   // the face comes round halfway through the turn
                sound?.playReveal(i, count)
            }
            val rowEnds = i % 3 == 2 || i == count - 1
            delay(if (!brisk) FLIP_MS + 1100L else if (rowEnds) FLIP_MS + 300L else 450L)
        }
        onDone()
    }

    // Seven and twelve card spreads are shown three cards at a time.
    val row = current / 3
    val shown = (row * 3 until minOf(row * 3 + 3, count)).toList()
    val wc = state.reading[current]
    val isTurned = turned > current

    // Where things have landed on the page, so the thread can join them up.
    var page by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var wheel by remember { mutableStateOf(Rect.Zero) }
    val cards = remember { mutableStateMapOf<Int, Rect>() }

    val use24Hour = DateFormat.is24HourFormat(LocalContext.current)
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .peacockGround()
            .systemBarsPadding()
            .goldFrame()
            .onGloballyPositioned { page = it }
            .clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClickLabel = "Skip to the finished reading", onClick = onDone,
            ),
    ) {
        val unit = maxWidth / PAGE
        LilyFoot(unit, Modifier.align(Alignment.BottomCenter).padding(bottom = 11.dp), REVEAL_LILIES)

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(24.dp))
            Text(
                "The sky at ${clockWords(castAt(state), use24Hour)}",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                color = PaleGold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
            )
            Box(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp), Alignment.TopCenter) {
                RevealWheel(
                    state, spots, if (thread.value > 0f) wc.namedPlanet else null,
                    Modifier
                        .padding(bottom = 44.dp)
                        .sizeIn(maxWidth = unit * WHEEL_PAGE)
                        .aspectRatio(1f)
                        .onGloballyPositioned { at -> page?.let { wheel = it.localBoundingBoxOf(at) } },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(unit * 20)) {
                shown.forEach { i ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(unit * 240)) {
                        TurningCard(
                            state.reading[i], faceUp = i < turned, glowing = i == current && isTurned,
                            modifier = Modifier.onGloballyPositioned { at ->
                                page?.let { cards[i] = it.localBoundingBoxOf(at) }
                            },
                        )
                        Text(
                            positionName(state.spread.positions.getOrNull(i)?.label ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (i == current) FontWeight.Bold else FontWeight.Medium,
                            color = if (i == current) PaleGold else SkyMist,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
            // Its space is held from the start, so the wheel does not shift as words appear.
            val words by animateFloatAsState(if (isTurned) 1f else 0f, tween(300), label = "words")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(top = 14.dp)
                    .padding(horizontal = 28.dp)
                    .alpha(words)
                    .then(
                        if (isTurned) Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                        else Modifier.clearAndSetSemantics {}
                    ),
            ) {
                Text(
                    wc.card.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = PaleGold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                val reason = cardReason(wc, state.positions).headline + "."
                Text(
                    reason,
                    // The longest ones step down a size, to stay on one line.
                    style = if (reason.length > 38) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Cream,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            Text(
                "tap to hurry the sky",
                style = MaterialTheme.typography.labelMedium,
                fontStyle = FontStyle.Italic,
                color = SkyMist,
                modifier = Modifier.padding(top = 44.dp, bottom = 26.dp),
            )
        }

        // Last, so the thread lies over the wheel and the cards alike.
        val target = cards[current]
        val planet = wc.namedPlanet
        if (planet != null && target != null && wheel.width > 0f && thread.value > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                val scale = wheel.width / WHEEL_PAGE
                val from = wheel.topLeft + (spots.getValue(planet) + Offset(0f, 30f)) * scale
                drawThread(from, target.topCenter, size.width / PAGE, thread.value)
            }
        }
    }
}

/** Where each planet stands on the wheel, nudged apart where they crowd together. */
private fun planetSpots(state: ReadingUiState.Success): Map<CelestialBody, Offset> {
    val apart = spreadApart(state.positions.map { it.longitude }, gap = 11.0)
    return state.positions.mapIndexed { i, p ->
        p.planet to onWheel(MIDDLE, PLANETS_AT, apart[i], state.ascendantDegree)
    }.toMap()
}

/** The chart of the moment: planets, and the angles that join them. [lit] is the one at work. */
@Composable
private fun RevealWheel(
    state: ReadingUiState.Success, spots: Map<CelestialBody, Offset>, lit: CelestialBody?, modifier: Modifier,
) {
    val symbols = rememberSymbols()
    val now = LocalDateTime.now().year
    Box(modifier, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            withTransform({ scale(size.width / WHEEL_PAGE, size.width / WHEEL_PAGE, Offset.Zero) }) {
                drawCircle(Night, RING_OUTER, MIDDLE)
                drawStars(MIDDLE, 290f)
                for (i in 0 until 12) {
                    drawLine(
                        Gold,
                        onWheel(MIDDLE, 292f, i * 30.0, state.ascendantDegree),
                        onWheel(MIDDLE, 96f, i * 30.0, state.ascendantDegree),
                        1.2f, alpha = .28f,
                    )
                }
                drawZodiacRing(symbols, MIDDLE, RING_INNER, RING_OUTER, state.ascendantDegree)
                for (a in state.aspects) {
                    val from = spots[a.planet1] ?: continue
                    val to = spots[a.planet2] ?: continue
                    val strong = lit == a.planet1 || lit == a.planet2
                    // Each line bows toward the middle, so that crossing lines can be told apart.
                    val bend = (from + to) / 2f * .55f + MIDDLE * .45f
                    drawPath(
                        Path().apply { moveTo(from.x, from.y); quadraticTo(bend.x, bend.y, to.x, to.y) },
                        if (a.type.isHarmonious) HarmonyTeal else TensionRose,
                        alpha = if (strong) .95f else .4f,
                        style = Stroke(if (strong) 4f else 2f),
                    )
                }
                for ((planet, at) in spots) if (planet != lit) drawPlanet(symbols, planet, at, 23f)
                lit?.let {
                    val at = spots.getValue(it)
                    drawGlow(at, 76f)
                    drawPlanet(symbols, it, at, 36f, lit = true)
                }
                drawCircle(Ink, 66f, MIDDLE)
                drawCircle(Gold, 66f, MIDDLE, style = Stroke(3f))
            }
        }
        // Part of the picture: the page's title has the time, and the finished reading the place.
        BoxWithConstraints(Modifier.fillMaxSize().clearAndSetSemantics {}, Alignment.Center) {
            val unit = with(LocalDensity.current) { (maxWidth / WHEEL_PAGE).toSp() }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(maxWidth * (124f / WHEEL_PAGE))) {
                state.placeName?.let {
                    val name = shortPlace(it)
                    Text(
                        name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.sp, fontSize = unit * (if (name.length > 9) 21 else 28), lineHeight = unit * 30,
                        ),
                        fontWeight = FontWeight.Bold, color = Cream, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    dayWords(castAt(state), now),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.sp, fontSize = unit * (if (state.placeName == null) 30 else 23), lineHeight = unit * 30,
                    ),
                    color = SkyMist, maxLines = 1,
                )
            }
        }
    }
}

/** A gold thread that sways from [from] down to [to], drawn as far as [progress]. */
private fun DrawScope.drawThread(from: Offset, to: Offset, unit: Float, progress: Float) {
    val drop = to.y - from.y
    // Out to one side first, then across just above the cards, then in.
    val sway = if (from.x <= to.x) -30f * unit else 30f * unit
    val bank = minOf(96f * unit, drop * .4f)
    val whole = smooth(
        listOf(
            from,
            Offset(from.x + sway, from.y + (drop - bank) * .45f),
            Offset(from.x + sway * .5f, from.y + (drop - bank) * .85f),
            Offset(from.x + (to.x - from.x) * .3f, to.y - bank * .98f),
            Offset(from.x + (to.x - from.x) * .8f - sway * .2f, to.y - bank * .9f),
            Offset(to.x - sway * .35f, to.y - bank * .5f),
            to,
        ),
    )
    val drawn = whole.take((whole.size * progress).toInt().coerceAtLeast(2))
    // A few wide, faint passes make the glow; a blur is not available on older phones.
    for (w in listOf(34f, 26f, 19f)) {
        drawPath(taperedPath(drawn, w * unit * .7f, w * unit), GLOW, alpha = .14f)
    }
    val body = taperedPath(drawn, 5f * unit, 11f * unit)
    drawPath(body, Gold, style = Stroke(2.5f * unit))
    drawPath(body, Color(0xFFFFF1C4))
}

/** A card that turns from its back to its face, and glows while it is being spoken of. */
@Composable
private fun TurningCard(wc: WeightedCard, faceUp: Boolean, glowing: Boolean, modifier: Modifier) {
    val turn by animateFloatAsState(
        if (faceUp) 0f else 180f, tween(FLIP_MS, easing = FastOutSlowInEasing), label = "turn",
    )
    val glow by animateFloatAsState(if (glowing) 1f else 0f, tween(400), label = "glow")
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(CARD_ASPECT)
            .drawBehind {
                for (i in 1..5) {
                    val out = i * 2.2.dp.toPx()
                    drawRoundRect(
                        GLOW, Offset(-out, -out), Size(size.width + out * 2, size.height + out * 2),
                        CornerRadius(7.dp.toPx() + out), alpha = .2f * glow,
                    )
                }
            }
            .graphicsLayer {
                rotationY = turn
                cameraDistance = 12f * density
            },
    ) {
        if (turn <= 90f) CardFace(wc, Modifier.fillMaxSize())
        else Canvas(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.clip(RoundedCornerShape(6.dp)).background(Peacock)) {
            drawCardBack()
        }
    }
}
