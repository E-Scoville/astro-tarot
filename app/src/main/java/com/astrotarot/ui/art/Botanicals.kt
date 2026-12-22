package com.astrotarot.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.astrotarot.ui.theme.Cream
import com.astrotarot.ui.theme.Gold
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.Olive
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.Sage
import com.astrotarot.ui.theme.SkyMist
import com.astrotarot.ui.theme.Vermilion

// ── Lilies, leaves and tendrils ───────────────────────────────────────────────
// Each is drawn growing upward from (0, 0).

private val PetalBack  = Color(0xFFD8C08E)
private val PetalFront = Color(0xFFF8EFD6)
private val Vein       = Color(0xFFB98A5A)

private fun Art.Builder.petal(l: Float, w: Float, tip: Float, fill: Color) {
    shape(
        "M0 0C${-w} ${-l * .3f} ${-w * .9f} ${-l * .75f} $tip ${-l}" +
            "C${w * .75f} ${-l * .78f} $w ${-l * .32f} 0 0Z",
        fill, Ink, 3f,
    )
    shape("M0 ${-l * .1f}C${-w * .15f} ${-l * .4f} ${-w * .05f} ${-l * .7f} ${tip * .8f} ${-l * .9f}",
        line = Vein, lineWidth = 1.6f)
    shape("M${-w * .18f} ${-l * .18f}Q${-w * .45f} ${-l * .45f} ${-w * .25f} ${-l * .7f}" +
        "M${w * .18f} ${-l * .18f}Q${w * .45f} ${-l * .45f} ${w * .3f} ${-l * .68f}",
        line = Vein, lineWidth = 1f, alpha = .7f)
}

fun Art.Builder.lily() {
    at(0f, 0f, turn = -52f) { petal(92f, 24f, -16f, PetalBack) }
    at(0f, 0f, turn = 52f) { petal(92f, 24f, 16f, PetalBack) }
    at(0f, 0f, turn = -27f) { petal(108f, 27f, -12f, Cream) }
    at(0f, 0f, turn = 27f) { petal(108f, 27f, 12f, Cream) }
    for (a in listOf(-16f, -6f, 6f, 16f)) at(0f, 0f, turn = a) {
        shape("M0 -20Q${a / 3} -80 0 -122", line = Olive, lineWidth = 2.4f)
        shape("M-7 -125A7 3.6 0 1 1 7 -125A7 3.6 0 1 1 -7 -125Z", Vermilion, Ink, 1.5f)
    }
    petal(88f, 27f, 5f, PetalFront)
    shape("M-9 -8Q0 -20 9 -8Q8 16 0 22Q-8 16 -9 -8Z", Sage, Ink, 2.5f)
}

fun Art.Builder.bud() {
    shape("M0 0C-17 -18 -13 -52 3 -76C16 -50 16 -18 0 0Z", Cream, Ink, 3f)
    shape("M0 -4C-4 -26 -2 -46 3 -68", line = Vein, lineWidth = 1.5f)
    shape("M-9 -12Q0 -24 9 -12Q7 6 0 10Q-7 6 -9 -12Z", Sage, Ink, 2.5f)
}

fun Art.Builder.leaf(l: Float, w: Float, lean: Float = 0f, fill: Color = Olive) {
    shape(
        "M0 0C${-w} ${-l * .35f} ${-w * .5f + lean} ${-l * .75f} ${lean * 2} ${-l}" +
            "C${w * .6f + lean} ${-l * .7f} $w ${-l * .3f} 0 0Z",
        fill, Ink, 3f,
    )
    shape("M0 -6Q${lean * .4f} ${-l * .5f} ${lean * 1.8f} ${-l * .9f}", line = Sage, lineWidth = 1.8f)
}

private fun points(vararg xy: Float) = List(xy.size / 2) { Offset(xy[2 * it], xy[2 * it + 1]) }

/**
 * The home screen's tall lilies, one up each side. They are rooted at [foot], so on a
 * page longer than the design's the stems simply start lower down.
 */
fun homeLilies(foot: Float): Art = art {
    bothSides {
        val long = foot > 1930f
        if (long) {
            // Extra stem, swaying a little to either side, with a leaf at each sway.
            val sways = ((foot - 1780f) / 210f).toInt().coerceAtLeast(1)
            val step = (foot - 1780f) / sways
            stem(
                List(sways + 1) { i -> Offset(if (i % 2 == sways % 2) 70f else 46f, foot - step * i) } +
                    Offset(62f, 1740f),
                18f, 17f, Olive,
            )
            for (i in 1 until sways) at(56f, foot - step * i, turn = if (i % 2 == 0) -14f else 24f) {
                leaf(150f, 26f, if (i % 2 == 0) -8f else 8f)
            }
        }
        val root = if (long) 1780f else foot
        stem(points(70f, root, 40f, 1560f, 96f, 1330f, 60f, 1120f, 44f, 980f, 84f, 900f, 104f, 858f), 17f, 7f, Olive)
        stem(points(62f, 1130f, 120f, 1040f, 180f, 1006f) + curl(196f, 956f, 42f, 60f, 1.6f, clockwise = false),
            9f, 2f, Sage, 2.5f)
        stem(points(86f, 1372f, 120f, 1300f, 104f, 1210f, 132f, 1160f), 9f, 5f, Olive, 2.5f)
        if (root > 1700f) {
            stem(points(52f, 1620f, 96f, 1606f) + curl(128f, 1650f, 42f, -90f, 1.7f), 10f, 2f, Sage, 2.5f)
        }
        at(66f, 1190f, turn = -22f) { leaf(170f, 26f, -8f) }
        at(84f, 1330f, turn = 35f, scale = .9f) { leaf(130f, 26f, 10f) }
        at(56f, 1560f, turn = -14f) { leaf(190f, 30f, -8f) }
        at(132f, 1164f, turn = 18f) { bud() }
        at(108f, 852f, turn = 16f, scale = 1.12f) { lily() }
    }
}

/** How tall [CORNER_LILIES] stands. */
const val CORNER_HEIGHT = 190f

/** A lily curling in from each lower corner, on a strip [CORNER_HEIGHT] units tall. */
val CORNER_LILIES: Art by lazy {
    art {
        at(0f, CORNER_HEIGHT - 1800f) {
            bothSides {
                stem(points(24f, 1800f, 60f, 1710f, 140f, 1700f) + curl(172f, 1674f, 30f, 110f, 1.6f, clockwise = false),
                    12f, 2.5f, Sage, 2.5f)
                at(56f, 1716f, turn = 8f, scale = .6f) { lily() }
            }
        }
    }
}

/** The wider corner lilies of the reveal, on a strip of the same height. */
val REVEAL_LILIES: Art by lazy {
    art {
        at(0f, CORNER_HEIGHT - 1800f) {
            bothSides {
                stem(points(24f, 1800f, 70f, 1690f, 180f, 1690f, 250f, 1716f) +
                    curl(284f, 1690f, 36f, 110f, 1.7f, clockwise = false), 13f, 2.5f, Sage, 2.5f)
                at(110f, 1688f, turn = 60f, scale = .8f) { leaf(100f, 24f, 8f) }
                at(60f, 1716f, turn = 8f, scale = .72f) { lily() }
            }
        }
    }
}

/** Lilies that rise on either side of the big card in the card details. */
val DETAIL_LILIES: Art by lazy {
    art {
        bothSides {
            stem(points(24f, 1010f, 70f, 900f, 60f, 780f, 108f, 700f), 14f, 6f, Olive)
            stem(points(62f, 820f, 110f, 812f) + curl(140f, 846f, 28f, -90f, 1.6f), 8f, 2f, Sage, 2.5f)
            at(64f, 880f, turn = -24f, scale = .8f) { leaf(120f, 24f, -8f) }
            at(112f, 694f, turn = 14f, scale = .9f) { lily() }
        }
    }
}

/** The gold tendrils in the home screen's upper corners. */
val HOME_TENDRILS: Art by lazy {
    art {
        bothSides {
            stem(points(50f, 300f, 56f, 170f, 90f, 92f, 150f, 70f) + curl(170f, 112f, 42f, -90f, 1.6f), 9f, 2f, Gold, 2f)
            stem(points(58f, 170f, 84f, 196f) + curl(92f, 232f, 30f, -80f, 1.5f), 8f, 2f, Gold, 2f)
        }
    }
}

// ── The back of the cards ─────────────────────────────────────────────────────

const val BACK_WIDTH = 240f
private const val BACK_HEIGHT = BACK_WIDTH * 809f / 452f

val CARD_BACK: Art by lazy {
    art {
        val mid = BACK_HEIGHT / 2
        shape("M1.5 1.5H${BACK_WIDTH - 1.5f}V${BACK_HEIGHT - 1.5f}H1.5Z", line = Ink, lineWidth = 3f)
        shape("M17 9H223A8 8 0 0 1 231 17V${BACK_HEIGHT - 17}A8 8 0 0 1 223 ${BACK_HEIGHT - 9}" +
            "H17A8 8 0 0 1 9 ${BACK_HEIGHT - 17}V17A8 8 0 0 1 17 9Z", lineWidth = 3.5f, gilded = true)

        fun Art.Builder.half() {
            for (mirror in listOf(false, true)) at(120f, 0f, mirror = mirror) {
                stem(points(0f, mid - 52, -30f, mid - 72, -78f, mid - 78, -90f, mid - 116, -74f, mid - 152,
                    -34f, mid - 150, -10f, mid - 112, 0f, mid - 98), 8f, 1.5f, Gold, 1.5f)
                stem(points(-88f, mid - 100, -99f, mid - 70, -96f, mid - 30, -98f, mid + 2), 2f, 6f, Gold, 1.2f)
                at(-84f, mid - 112, turn = -28f, scale = .42f) { leaf(80f, 22f, 6f, Sage) }
                at(-62f, mid - 77, turn = 150f, scale = .42f) { leaf(70f, 20f, -5f, Sage) }
            }
            at(120f, mid - 108, scale = .62f) { lily() }
        }
        half()
        at(240f, BACK_HEIGHT, turn = 180f) { half() }

        circle(120f, mid, 52f, Night, Gold, 5f)
        for (i in 0 until 16) at(120f, mid, turn = i * 22.5f) {
            val odd = i % 2 == 1
            shape("M-5 -24L0 ${if (odd) -36 else -46}L5 -24Z", if (odd) Vermilion else Gold)
        }
        circle(120f, mid, 25f, PaleGold, Ink, 2.5f)
        shape("M120 ${mid - 25}A25 25 0 0 1 120 ${mid + 25}A34 34 0 0 0 120 ${mid - 25}Z",
            SkyMist, Ink, 2f)
    }
}
