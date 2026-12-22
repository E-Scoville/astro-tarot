package com.astrotarot.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrotarot.data.ReadingRecord
import com.astrotarot.engine.data.LocalEphemerisCalculator
import com.astrotarot.engine.domain.AspectCalculator
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.PlanetPosition
import com.astrotarot.ui.DrawChoices
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.art.Art
import com.astrotarot.ui.art.CartoucheButton
import com.astrotarot.ui.art.HOME_TENDRILS
import com.astrotarot.ui.art.PAGE
import com.astrotarot.ui.art.Symbols
import com.astrotarot.ui.art.TextLink
import com.astrotarot.ui.art.Wave
import com.astrotarot.ui.art.art
import com.astrotarot.ui.art.drawPlanet
import com.astrotarot.ui.art.drawStars
import com.astrotarot.ui.art.drawZodiacRing
import com.astrotarot.ui.art.homeLilies
import com.astrotarot.ui.art.moon
import com.astrotarot.ui.art.onPage
import com.astrotarot.ui.art.onWheel
import com.astrotarot.ui.art.peacockGround
import com.astrotarot.ui.art.rememberSymbols
import com.astrotarot.ui.clockWords
import com.astrotarot.ui.dayWords
import com.astrotarot.ui.moonAge
import com.astrotarot.ui.shortPlace
import com.astrotarot.ui.skyLine
import com.astrotarot.ui.skyMoment
import com.astrotarot.ui.spreadApart
import com.astrotarot.ui.theme.Cream
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.Night
import java.time.Instant
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

// ── Free-tier gates (see docs/monetization.md) ────────────────────────────────
// Display/restore-only limit — never a storage limit (nothing is ever deleted
// to enforce this; see FileReadingHistoryStore). Lifts immediately, with no
// re-fetch, the moment fullSkyUnlocked flips true.
//
// Note there is deliberately no date-range gate alongside this one: the date
// picker below is unrestricted for everyone. "Readings across time" (any
// past/present/future date, no bound) is promised without qualification in
// the in-app info screen, the store listing, and the README — capping it
// behind the paywall would contradict what the app itself tells users it
// does, which is worse than the missing-messaging problem that prompted this
// gate to be reconsidered. See docs/monetization.md for the full reasoning.

/** How many of the most recent saved readings stay visible/restorable for free. */
private const val FREE_HISTORY_WINDOW = 8

/** Where the wheel sits on the page, in design units. */
private val WHEEL = Offset(412f, 480f)
private const val WHEEL_OUTER = 318f
private const val WHEEL_INNER = 262f
private const val PLANET_RING = 226f

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    state: ReadingUiState,
    // The spread, place and time for the next draw. Owned by ReadingViewModel, so they
    // outlive this screen; every control here reads and writes them through these two.
    choices: DrawChoices,
    onChoicesChange: (DrawChoices) -> Unit,
    /** Draws with [choices]. The caller asks for location access if the draw needs it. */
    onDraw: () -> Unit,
    /** Casts a single card for this moment. The daily reminder opens the same draw. */
    onTodaysCard: () -> Unit,
    onShowInfo: () -> Unit,
    onShowSettings: () -> Unit,
    modifier: Modifier = Modifier,
    history: List<ReadingRecord> = emptyList(),
    onRestoreReading: (ReadingRecord) -> Unit = {},
    onDeleteReading: (ReadingRecord) -> Unit = {},
    // "Full Sky" one-time unlock (see docs/monetization.md). Anything locked here opens
    // the Full Sky page, which says what it holds and what it costs before any payment.
    fullSkyUnlocked: Boolean = false,
    onUnlockRequested: () -> Unit = {},
) {
    // Free tier shows only the most recent readings; nothing is ever deleted
    // to enforce this (see FREE_HISTORY_WINDOW doc comment above).
    val visibleHistory = if (fullSkyUnlocked) history else history.take(FREE_HISTORY_WINDOW)
    val hiddenHistoryCount = (history.size - visibleHistory.size).coerceAtLeast(0)

    var showChoices by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }

    // An error has to be seen to be any use, so it is brought into view beside the button.
    val errorInView = remember { BringIntoViewRequester() }
    LaunchedEffect(state) {
        if (state is ReadingUiState.Error) errorInView.bringIntoView()
    }

    if (showHistory) {
        HistoryPickerDialog(
            history            = visibleHistory,
            hiddenCount        = hiddenHistoryCount,
            onSelect           = onRestoreReading,
            onDelete           = onDeleteReading,
            onUnlockRequested  = { showHistory = false; onUnlockRequested() },
            onDismiss          = { showHistory = false },
        )
    }

    if (showChoices) {
        DrawChoicesDialog(
            choices           = choices,
            onChoicesChange   = onChoicesChange,
            fullSkyUnlocked   = fullSkyUnlocked,
            onUnlockRequested = { showChoices = false; onUnlockRequested() },
            onDismiss         = { showChoices = false },
        )
    }

    val sky = rememberSky(choices)
    val symbols = rememberSymbols()
    val moon = remember(sky) { moon(WHEEL, 128f, moonAge(sky.positions), sky.south) }
    // Large type needs the width the lilies take up, so they step back behind it.
    val largeType = LocalDensity.current.fontScale > 1.3f

    BoxWithConstraints(modifier.fillMaxSize().peacockGround().systemBarsPadding()) {
        val unit = maxWidth / PAGE
        val pageHeight = maxHeight
        // On a short screen the page starts a little lower down the picture, so that the
        // Draw button is still in view without scrolling.
        val crop = (1830f - pageHeight / unit).coerceIn(0f, 110f)
        var foot by remember { mutableFloatStateOf(1830f) }
        val lilies = remember(foot) { homeLilies(foot - 50f) }
        val frame = remember(foot, crop) { homeFrame(top = 34f + crop, bottom = foot - 34f) }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = pageHeight)
                .onSizeChanged { foot = it.height * PAGE / it.width + crop }
                .drawBehind {
                    onPage {
                        withTransform({ translate(0f, -crop) }) {
                            drawRays()
                            frame.drawOn(this)
                            withTransform({ translate(0f, crop) }) { HOME_TENDRILS.drawOn(this) }
                            drawHomeWheel(symbols, sky)
                            moon.drawOn(this)
                            lilies.drawOn(this, alpha = if (largeType) .3f else 1f)
                        }
                    }
                }
                .padding(horizontal = if (largeType) unit * 70 else unit * 112),
        ) {
            Spacer(Modifier.height(unit * (936f - crop)))

            AppName(unit)

            Spacer(Modifier.height(unit * 14))
            Text(
                "The sky sets the odds.",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Cream,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(unit * 8))
            Text(
                sky.line,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp, lineBreak = LineBreak.Heading),
                color = Cream,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = if (largeType) 0.dp else unit * 50),
            )

            if (state is ReadingUiState.Error) {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .padding(horizontal = if (largeType) 0.dp else unit * 40)
                        .bringIntoViewRequester(errorInView)
                        .semantics { liveRegion = LiveRegionMode.Assertive },
                )
                if (state.needsPlace) {
                    TextLink("Choose your city  ›", onClick = { showChoices = true })
                }
            }

            Spacer(Modifier.height(unit * 40))
            CartoucheButton(
                "Draw a reading",
                onClick = onDraw,
                minHeight = 74.dp,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, lineHeight = 26.sp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = if (largeType || unit * PAGE < 390.dp) 0.dp else unit * 44),
            )

            Spacer(Modifier.height(unit * 22))
            TextLink(
                "${choices.spread.name} · ${whereAndWhen(choices)}  ›",
                onClick = { showChoices = true },
            )
            Wave()
            TextLink("Today's single card  ›", onClick = onTodaysCard)

            Spacer(Modifier.weight(1f))
            FlowRow(horizontalArrangement = Arrangement.Center) {
                TextLink("Saved", { showHistory = true }, color = Cream, fontWeight = FontWeight.Medium)
                TextLink("Help", onShowInfo, color = Cream, fontWeight = FontWeight.Medium)
                TextLink("Settings", onShowSettings, color = Cream, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(unit * 80))
        }
    }
}

/** "New York, now", or whatever place and time have been chosen. */
@Composable
private fun whereAndWhen(choices: DrawChoices): String {
    val where = choices.place?.let { shortPlace(it.name) } ?: "here"
    val moment = choices.moment ?: return "$where, now"
    val use24Hour = DateFormat.is24HourFormat(LocalContext.current)
    return "$where, ${dayWords(moment, LocalDateTime.now().year)}, ${clockWords(moment, use24Hour)}"
}

/** The name in gilded, ink-edged letters. It is a picture, so it does not grow with the type size. */
@Composable
private fun AppName(unit: Dp) {
    val size = with(LocalDensity.current) { (unit * 74).toSp() }
    val line = with(LocalDensity.current) { (unit * 76).toSp() }
    val edge = with(LocalDensity.current) { (unit * 10).toPx() }
    val style = MaterialTheme.typography.displaySmall.copy(
        fontSize = size, lineHeight = line, textAlign = TextAlign.Center,
    )
    Box {
        Text(
            "Astro\nTarot",
            style = style.copy(drawStyle = Stroke(edge, join = StrokeJoin.Round)),
            color = Ink,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            "Astro\nTarot",
            style = style.copy(brush = GoldFrameBrush),
            modifier = Modifier.semantics { heading(); contentDescription = "Astro Tarot" },
        )
    }
}

// ── The sky over the page ─────────────────────────────────────────────────────

private class HomeSky(
    val positions: List<PlanetPosition>,
    val ascendant: Double,
    val south: Boolean,
    val line: String,
)

/**
 * The sky for the chosen moment. The planets stand in the same signs the world over, so
 * the phone's location is not needed for them, and is not asked for. Only the turn of the
 * wheel depends on the place: until one is chosen, it is estimated from the timezone.
 */
@Composable
private fun rememberSky(choices: DrawChoices): HomeSky {
    // Kept up to date while the screen is open.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }
    return remember(choices, now) {
        val at = choices.timestamp(now)
        val offset = choices.zone.rules.getOffset(Instant.ofEpochMilli(at)).totalSeconds
        val sky = LocalEphemerisCalculator.calculate(
            choices.place?.latitude ?: 40.0, choices.place?.longitude ?: (offset / 240.0), at,
        )
        val local = Instant.ofEpochMilli(at).atZone(choices.zone).toLocalDateTime()
        val localNow = Instant.ofEpochMilli(now).atZone(choices.zone).toLocalDateTime()
        HomeSky(
            positions = sky.positions,
            ascendant = sky.ascendantDegree,
            south     = (choices.place?.latitude ?: 0.0) < 0,
            line      = skyLine(sky.positions, AspectCalculator.calculate(sky.positions), skyMoment(local, localNow)),
        )
    }
}

private fun DrawScope.drawRays() {
    for (i in 0 until 72) {
        val a = i * 5 * PI / 180
        val way = Offset(cos(a).toFloat(), sin(a).toFloat())
        drawLine(Gold, WHEEL + way * 350f, WHEEL + way * 1500f, 1.5f, alpha = .1f)
    }
}

/** The gold frame, whose shoulders draw in to hold the wheel. */
private fun homeFrame(top: Float, bottom: Float): Art = art {
    shape(
        "M34 ${top}H790V400C790 452 768 480 742 480M34 ${top}V400C34 452 56 480 82 480" +
            "M34 ${bottom}V900C34 820 82 760 82 640C78 590 80 520 82 480" +
            "M790 ${bottom}V900C790 820 742 760 742 640C746 590 744 520 742 480M34 ${bottom}H790",
        lineWidth = 6f, gilded = true,
    )
    shape(
        "M48 ${bottom - 14}V910M776 ${bottom - 14}V910M48 ${bottom - 14}H776" +
            "M48 ${top + 14}H776M48 ${top + 14}V390M776 ${top + 14}V390",
        line = Gold, lineWidth = 2f, alpha = .7f,
    )
}

private fun DrawScope.drawHomeWheel(symbols: Symbols, sky: HomeSky) {
    drawCircle(Night, WHEEL_OUTER, WHEEL)
    drawStars(WHEEL, 250f, clear = 135f, alpha = .7f)
    drawZodiacRing(symbols, WHEEL, WHEEL_INNER, WHEEL_OUTER, sky.ascendant)
    // The Moon has the middle of the wheel to herself, so she is not in the ring as well.
    val ring = sky.positions.filter { it.planet != CelestialBody.MOON }
    val spots = spreadApart(ring.map { it.longitude }, gap = 11.5)
    ring.forEachIndexed { i, p ->
        drawPlanet(symbols, p.planet, onWheel(WHEEL, PLANET_RING, spots[i], sky.ascendant), r = 20f)
    }
}
