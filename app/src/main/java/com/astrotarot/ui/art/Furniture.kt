package com.astrotarot.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.astrotarot.ui.theme.Brick
import com.astrotarot.ui.theme.Cream
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.GoldFrameBrush
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.Ivory
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.SkyMist

// ── Grounds and frames ────────────────────────────────────────────────────────

/** Peacock blue lit from behind the wheel, falling to midnight at the foot. */
fun Modifier.peacockGround(): Modifier = drawBehind {
    val u = size.width / PAGE
    drawRect(
        Brush.radialGradient(
            0f to Color(0xFF1F5A60), .38f to Color(0xFF143C4B), 1f to Color(0xFF0D1428),
            center = Offset(412 * u, 480 * u),
            radius = maxOf(1150 * u, size.height * .64f),
        )
    )
}

private val FRAME_INSET = 11.dp
private val FRAME_CORNER = 13.dp

/** A single gold line round the page, over whatever scrolls beneath it. */
fun Modifier.goldFrame(): Modifier = drawWithContent {
    drawContent()
    val inset = FRAME_INSET.toPx()
    drawRoundRect(
        GoldFrameBrush,
        Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2),
        CornerRadius(FRAME_CORNER.toPx()), style = Stroke(2.5.dp.toPx()),
    )
}

/**
 * A framed, scrolling page. [content] is given the width of one design unit (see [PAGE])
 * and fills at least the height of the screen, so a weighted spacer reaches the bottom.
 */
@Composable
fun ArtPage(
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.(unit: Dp) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().peacockGround().systemBarsPadding().goldFrame()) {
        val unit = maxWidth / PAGE
        val pageHeight = maxHeight - FRAME_INSET * 2
        Box(Modifier.fillMaxSize().padding(vertical = FRAME_INSET).clip(RoundedCornerShape(FRAME_CORNER))) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().verticalScroll(scroll).heightIn(min = pageHeight),
            ) { content(unit) }
        }
    }
}

/** The foot of a page: a lily in each corner, with [content] between and above them. */
@Composable
fun LilyFoot(
    unit: Dp,
    modifier: Modifier = Modifier,
    lilies: Art = CORNER_LILIES,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = unit * CORNER_HEIGHT)
            .drawBehind {
                val u = size.width / PAGE
                withTransform({
                    translate(0f, size.height - CORNER_HEIGHT * u)
                    scale(u, u, Offset.Zero)
                }) { lilies.drawOn(this) }
            },
        content = content,
    )
}

// ── Panels ────────────────────────────────────────────────────────────────────

/** A sheet of cream paper with an ink edge and a gold rule. Text on it is [Ink]. */
@Composable
fun PaperPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Cream, RoundedCornerShape(11.dp))
            .border(3.5.dp, Ink, RoundedCornerShape(11.dp))
            .padding(4.5.dp)
            .border(1.25.dp, Gold, RoundedCornerShape(7.5.dp)),
        content = content,
    )
}

/** A short gold flourish, used to part two passages of text. */
@Composable
fun Wave(modifier: Modifier = Modifier, width: Dp = 112.dp) {
    Canvas(modifier.width(width).height(12.dp)) {
        val y = size.height / 2
        val lift = 7.dp.toPx()
        val m = size.width / 2
        val d = size.width / 8
        drawPath(
            Path().apply {
                moveTo(0f, y)
                cubicTo(d, y - lift, m - d, y + lift, m, y)
                cubicTo(m + d, y - lift, size.width - d, y + lift, size.width, y)
            },
            Gold, style = Stroke(1.5.dp.toPx()),
        )
    }
}

// ── Buttons ───────────────────────────────────────────────────────────────────

/** The whiplash outline of the buttons, stretched to fit. */
object CartoucheShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // The curve is drawn 148 tall, with ends that bulge 26 past the straight part.
        val v = size.height / 148f
        val half = size.width / 2
        val h = half - 26 * v
        val cy = size.height / 2
        return Outline.Generic(Path().apply {
            moveTo(half - h, cy - 50 * v)
            cubicTo(half - h * .74f, cy - 84 * v, half - h * .38f, cy - 58 * v, half, cy - 74 * v)
            cubicTo(half + h * .38f, cy - 58 * v, half + h * .74f, cy - 84 * v, half + h, cy - 50 * v)
            cubicTo(half + h + 34 * v, cy - 30 * v, half + h + 34 * v, cy + 30 * v, half + h, cy + 50 * v)
            cubicTo(half + h * .74f, cy + 84 * v, half + h * .38f, cy + 58 * v, half, cy + 74 * v)
            cubicTo(half - h * .38f, cy + 58 * v, half - h * .74f, cy + 84 * v, half - h, cy + 50 * v)
            cubicTo(half - h - 34 * v, cy + 30 * v, half - h - 34 * v, cy - 30 * v, half - h, cy - 50 * v)
            close()
        })
    }
}

/**
 * The app's button. [strong] is the one thing a screen is for; the rest are outlined.
 */
@Composable
fun CartoucheButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    strong: Boolean = true,
    enabled: Boolean = true,
    minHeight: Dp = 60.dp,
    style: TextStyle = MaterialTheme.typography.titleLarge,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .drawBehind {
                val outline = CartoucheShape.createOutline(size, layoutDirection, this) as Outline.Generic
                if (strong && enabled) drawPath(outline.path, Ink, style = Stroke(6.dp.toPx()))
                drawPath(outline.path, if (strong && enabled) Brick else Night)
                drawPath(outline.path, GoldFrameBrush, if (enabled) 1f else .45f, Stroke(2.25.dp.toPx()))
            }
            .clip(CartoucheShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = PaleGold),
                enabled = enabled, role = Role.Button, onClick = onClick,
            )
            .heightIn(min = minHeight)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            text,
            style = style,
            fontWeight = FontWeight.Bold,
            color = when {
                !enabled -> SkyMist
                strong   -> Ivory
                else     -> PaleGold
            },
            textAlign = TextAlign.Center,
        )
    }
}

/** A line of text that can be tapped. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = PaleGold,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    fontWeight: FontWeight = FontWeight.Bold,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(text, style = style, color = color, fontWeight = fontWeight, textAlign = TextAlign.Center)
    }
}

/** A screen's title. */
@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.displaySmall,
        color = PaleGold,
        textAlign = TextAlign.Center,
        modifier = modifier.semantics { heading() },
    )
}

/**
 * Holds type inside [content] to 1.3 times its normal size. Only for lettering that is
 * part of a picture and would run over it, and only where the same words can be read at
 * full size elsewhere.
 */
@Composable
fun PictureType(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, minOf(density.fontScale, 1.3f)), content = content,
    )
}

// ── Cards ─────────────────────────────────────────────────────────────────────

/** Rounds a card's corners and gives it an ink edge inside a gold one. */
fun Modifier.cardFrame(): Modifier = this
    .clip(RoundedCornerShape(7.dp))
    .drawWithContent {
        drawContent()
        val gold = 2.dp.toPx()
        val ink = 2.dp.toPx()
        fun edge(inset: Float, width: Float, corner: Float, brush: Brush) = drawRoundRect(
            brush, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2),
            CornerRadius(corner), style = Stroke(width),
        )
        edge(gold + ink / 2, ink, 5.dp.toPx(), SolidColor(Ink))
        edge(gold / 2, gold, 6.dp.toPx(), GoldFrameBrush)
    }

/** The back of a card, filling whatever space it is given. */
fun DrawScope.drawCardBack() {
    val u = size.width / BACK_WIDTH
    withTransform({ scale(u, u, Offset.Zero) }) { CARD_BACK.drawOn(this) }
}
