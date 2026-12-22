package com.astrotarot.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.goldBrush
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ── The drawing kit ───────────────────────────────────────────────────────────
//
// Every ornament in the app is a flat, ink-outlined shape on a page 824 units wide, the
// size the design was drawn at. A picture is put together once, as a list of shapes, and
// then drawn at whatever size the screen needs, so nothing blurs and nothing is rebuilt
// from one frame to the next.

/** How wide the design's page is. One unit is the screen's width divided by this. */
const val PAGE = 824f

/** Runs [block] with one unit equal to 1/[PAGE] of the width of whatever is being drawn. */
inline fun DrawScope.onPage(crossinline block: DrawScope.() -> Unit) =
    withTransform({ scale(size.width / PAGE, size.width / PAGE, Offset.Zero) }) { block() }

internal class Mark(
    val path: Path,
    val fill: Color?,
    val line: Color?,
    val lineWidth: Float,
    val gilded: Boolean,
    val alpha: Float,
    val light: Brush?,
) {
    val bounds: Rect = path.getBounds()
}

/** A finished picture, made with [art]. */
class Art internal constructor(private val marks: List<Mark>) {

    fun drawOn(scope: DrawScope, alpha: Float = 1f) = with(scope) {
        for (m in marks) {
            val a = m.alpha * alpha
            if (m.light != null) drawPath(m.path, m.light, a)
            else m.fill?.let { drawPath(m.path, it, a) }
            if (m.lineWidth > 0f) {
                val stroke = Stroke(m.lineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                if (m.gilded) drawPath(m.path, goldBrush(m.bounds), a, stroke)
                else m.line?.let { drawPath(m.path, it, a, stroke) }
            }
        }
    }

    class Builder internal constructor() {
        private val marks = mutableListOf<Mark>()
        private var place = Matrix()
        private var placeScale = 1f

        /** Draws [block] moved to ([x], [y]), then turned, then resized. */
        fun at(
            x: Float, y: Float,
            turn: Float = 0f, scale: Float = 1f, mirror: Boolean = false,
            block: Builder.() -> Unit,
        ) {
            val outer = place
            val outerScale = placeScale
            place = Matrix(outer.values.copyOf()).apply {
                translate(x, y)
                rotateZ(turn)
                scale(if (mirror) -scale else scale, scale)
            }
            placeScale = outerScale * scale
            block()
            place = outer
            placeScale = outerScale
        }

        /** Draws [block] twice, the second time as a mirror image across the page. */
        fun bothSides(width: Float = PAGE, block: Builder.() -> Unit) {
            block()
            at(width, 0f, mirror = true, block = block)
        }

        /**
         * @param light a brush to fill with in place of [fill], placed on the finished page
         *              and so not moved by [at]
         */
        fun shape(
            path: Path,
            fill: Color? = null, line: Color? = null, lineWidth: Float = 0f,
            gilded: Boolean = false, alpha: Float = 1f, light: Brush? = null,
        ) {
            path.transform(place)
            marks += Mark(path, fill, line, lineWidth * placeScale, gilded, alpha, light)
        }

        /** The same, from SVG path text. */
        fun shape(
            svg: String,
            fill: Color? = null, line: Color? = null, lineWidth: Float = 0f,
            gilded: Boolean = false, alpha: Float = 1f, light: Brush? = null,
        ) = shape(PathParser().parsePathString(svg).toPath(), fill, line, lineWidth, gilded, alpha, light)

        fun circle(
            x: Float, y: Float, r: Float,
            fill: Color? = null, line: Color? = null, lineWidth: Float = 0f,
            alpha: Float = 1f,
        ) = shape(Path().apply { addOval(Rect(Offset(x, y), r)) }, fill, line, lineWidth, alpha = alpha)

        /** A stem through [points] that is [from] wide at its root and [to] wide at its tip. */
        fun stem(points: List<Offset>, from: Float, to: Float, fill: Color, lineWidth: Float = 3f) =
            shape(taperedPath(smooth(points), from, to), fill, Ink, lineWidth)

        internal fun finish() = Art(marks)
    }
}

fun art(block: Art.Builder.() -> Unit): Art = Art.Builder().apply(block).finish()

// ── Curves ────────────────────────────────────────────────────────────────────

/** Points along a smooth curve through all of [through] (Catmull-Rom). */
fun smooth(through: List<Offset>, steps: Int = 18): List<Offset> {
    val out = ArrayList<Offset>(through.size * steps)
    for (i in 0 until through.lastIndex) {
        val b = through[i]
        val c = through[i + 1]
        val a = through.getOrElse(i - 1) { b }
        val d = through.getOrElse(i + 2) { c }
        for (k in 0 until steps) {
            val t = k / steps.toFloat()
            out += (b * 2f + (c - a) * t + (a * 2f - b * 5f + c * 4f - d) * (t * t) +
                (b * 3f - a - c * 3f + d) * (t * t * t)) * 0.5f
        }
    }
    out += through.last()
    return out
}

/** The outline of a line along [points] whose width runs from [from] to [to]. */
fun taperedPath(points: List<Offset>, from: Float, to: Float): Path {
    val path = Path()
    if (points.size < 2) return path
    val last = points.lastIndex
    val left = ArrayList<Offset>(points.size)
    val right = ArrayList<Offset>(points.size)
    points.forEachIndexed { i, p ->
        val d = points[minOf(i + 1, last)] - points[maxOf(i - 1, 0)]
        val length = hypot(d.x, d.y).takeIf { it > 0f } ?: 1f
        val half = (from + (to - from) * i / last) / 2f
        val side = Offset(-d.y / length * half, d.x / length * half)
        left += p + side
        right += p - side
    }
    path.moveTo(left[0].x, left[0].y)
    for (i in 1..last) path.lineTo(left[i].x, left[i].y)
    for (i in last downTo 0) path.lineTo(right[i].x, right[i].y)
    path.close()
    return path
}

/** Points that wind in from the edge of a circle: the curl at the end of a tendril. */
fun curl(x: Float, y: Float, r: Float, startDegrees: Float, turns: Float, clockwise: Boolean = true): List<Offset> {
    val count = (turns * 10).toInt()
    return List(count + 1) { i ->
        val radius = r * (1f - 0.82f * i / (turns * 10))
        val angle = (startDegrees + (if (clockwise) 36 else -36) * i) * PI / 180
        Offset(x + radius * cos(angle).toFloat(), y + radius * sin(angle).toFloat())
    }
}
