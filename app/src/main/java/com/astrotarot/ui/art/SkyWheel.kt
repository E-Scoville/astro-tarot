package com.astrotarot.ui.art

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.ui.glyph
import com.astrotarot.ui.theme.AstroSymbolsFamily
import com.astrotarot.ui.theme.Cream
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.Olive
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.Straw
import com.astrotarot.ui.theme.Teal
import com.astrotarot.ui.theme.Vermilion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// ── The zodiac wheel ──────────────────────────────────────────────────────────
// A chart of the real sky. As on any birth chart, the sign rising in the east sits at the
// left, and the zodiac runs counterclockwise from there.

private const val SIGNS = "♈♉♊♋♌♍♎♏♐♑♒♓"
private val ELEMENT_COLORS = listOf(Vermilion, Olive, Straw, Teal)   // fire, earth, air, water

/** Draws astrological signs as pictures, always from the app's own font. */
class Symbols(private val measurer: TextMeasurer) {
    fun draw(scope: DrawScope, symbol: String, at: Offset, size: Float, color: Color) = with(scope) {
        val laid = measurer.measure(
            symbol,
            TextStyle(fontFamily = AstroSymbolsFamily, fontSize = size.sp),
            density = Density(1f),
        )
        drawText(laid, color, at - Offset(laid.size.width / 2f, laid.size.height / 2f))
    }
}

@Composable
fun rememberSymbols(): Symbols {
    val measurer = rememberTextMeasurer(cacheSize = 64)
    return remember(measurer) { Symbols(measurer) }
}

/** Where ecliptic [longitude] falls on a circle of radius [r], with [ascendant] at the left. */
fun onWheel(center: Offset, r: Float, longitude: Double, ascendant: Double): Offset {
    val a = (180 + longitude - ascendant) * PI / 180
    return Offset(center.x + r * cos(a).toFloat(), center.y - r * sin(a).toFloat())
}

private class Star(val x: Float, val y: Float, val r: Float)

// Scattered once with a fixed seed, so they do not jump about between screens.
private val STARS = Random(7).let { rnd ->
    List(130) {
        val r = sqrt(rnd.nextFloat())
        val a = 2 * PI.toFloat() * rnd.nextFloat()
        Star(r * cos(a), r * sin(a), .7f + 1.6f * rnd.nextFloat())
    }
}

/** The night sky inside the wheel, leaving the middle [clear] units empty. */
fun DrawScope.drawStars(center: Offset, r: Float, clear: Float = 0f, alpha: Float = .6f) {
    for (s in STARS) {
        val at = Offset(center.x + s.x * r, center.y + s.y * r)
        if ((at - center).getDistance() > clear) drawCircle(PaleGold, s.r, at, alpha)
    }
}

/** The ring of twelve signs, from [inner] to [outer]. */
fun DrawScope.drawZodiacRing(symbols: Symbols, center: Offset, inner: Float, outer: Float, ascendant: Double) {
    val mid = (inner + outer) / 2
    val band = outer - inner
    val box = Offset(center.x - mid, center.y - mid)
    val ringSize = Size(mid * 2, mid * 2)
    for (i in 0 until 12) {
        // Compose measures angles clockwise from the right; the zodiac runs the other way.
        val start = -(180 + i * 30 - ascendant).toFloat()
        drawArc(ELEMENT_COLORS[i % 4], start, -30f, false, box, ringSize, style = Stroke(band))
    }
    for (i in 0 until 12) {
        drawLine(Ink, onWheel(center, inner, i * 30.0, ascendant), onWheel(center, outer, i * 30.0, ascendant), 3f)
        symbols.draw(this, SIGNS[i].toString(), onWheel(center, mid, i * 30.0 + 15, ascendant),
            band * .72f, if (i % 4 == 2) Ink else Cream)
    }
    drawCircle(Ink, outer, center, style = Stroke(3f))
    drawCircle(Ink, inner, center, style = Stroke(3f))
    drawCircle(Gold, outer + 5, center, style = Stroke(5f))
    drawCircle(Gold, inner - 4, center, style = Stroke(4f))
    drawCircle(Ink, outer + 9.5f, center, style = Stroke(3f))
}

/** A planet's sign in a small gold-rimmed disc; [lit] when it is the one being spoken of. */
fun DrawScope.drawPlanet(
    symbols: Symbols, body: CelestialBody, at: Offset,
    r: Float = 22f, lit: Boolean = false, line: Float = 3f,
) {
    drawCircle(if (lit) PaleGold else Ink, r, at)
    drawCircle(Gold, r, at, style = Stroke(line))
    symbols.draw(this, body.glyph, at, r * 1.38f, if (lit) Ink else PaleGold)
}

/** A soft light around [at], brightest at its center. */
fun DrawScope.drawGlow(at: Offset, r: Float, strength: Float = 1f) =
    drawCircle(
        Brush.radialGradient(
            listOf(GLOW.copy(alpha = .85f * strength), GLOW.copy(alpha = .3f * strength), GLOW.copy(alpha = 0f)),
            at, r,
        ),
        r, at,
    )

val GLOW = Color(0xFFFFE9A8)

// ── The Moon ──────────────────────────────────────────────────────────────────

private val MoonShade = Color(0xFF26405A)
private val MoonLine  = Color(0xFFB99A5E)

/**
 * The sleeping Moon at her real phase, inside a sunburst.
 *
 * @param age   see [com.astrotarot.ui.moonAge]
 * @param south true below the equator, where she is lit from the other side
 */
fun moon(center: Offset, r: Float, age: Double, south: Boolean): Art = art {
    at(center.x, center.y) {
        for (i in 0 until 48) at(0f, 0f, turn = i * 7.5f) {
            val odd = i % 2 == 1
            shape("M-3 ${-r - 18}L0 ${-r - if (odd) 34 else 54}L3 ${-r - 18}Z", Gold, alpha = if (odd) .55f else .9f)
        }
        circle(0f, 0f, r, MoonShade)
        val waxing = age < 180
        val litWidth = abs(cos(age * PI / 180)).toFloat() * r
        val gibbous = age in 90.0..270.0
        at(0f, 0f, mirror = waxing == south) {
            shape("M0 ${-r}A$r $r 0 0 1 0 ${r}A${litWidth.coerceAtLeast(.5f)} $r 0 0 ${if (gibbous) 1 else 0} 0 ${-r}Z",
                light = Brush.radialGradient(
                    listOf(Color(0xFFFFF8E2), Color(0xFFE3CD9A)), center + Offset(r * .2f, -r * .2f), r * 1.3f,
                ))
        }
        at(0f, 0f, scale = r / 128f) {
            at(-412f, -480f) {
                shape("M352 462q24 22 50 2M432 464q24 20 48-2M424 440q-2 40 8 58q-4 12-20 8" +
                    "M388 538q26 14 50-2M396 537q18-8 34 0M346 436q26-18 54-4M434 432q26-14 50 2",
                    line = MoonLine, lineWidth = 2.4f, alpha = .75f)
            }
        }
        circle(0f, 0f, r, line = Ink, lineWidth = 4f)
        circle(0f, 0f, r + 5, line = Gold, lineWidth = 3f)
    }
}
