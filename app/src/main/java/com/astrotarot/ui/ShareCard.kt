package com.astrotarot.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.astrotarot.engine.domain.model.CelestialBody
import com.astrotarot.engine.domain.model.WeightedCard
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * "Why this card" headline + shareable-image generation for a revealed card.
 *
 * This is the app's signature moment: the transiting sky pulled a specific
 * card into the reading, and that fact should be both felt on-screen and
 * shareable outside the app. [influenceHeadline] is the single source of
 * truth for the headline wording so the on-screen reveal (ReadingScreen) and
 * the generated share image/text never drift apart.
 */

private val SHARE_PLANET_GLYPHS: Map<CelestialBody, String> = mapOf(
    CelestialBody.SUN to "☉",
    CelestialBody.MOON to "☽",
    CelestialBody.MERCURY to "☿",
    CelestialBody.VENUS to "♀",
    CelestialBody.MARS to "♂",
    CelestialBody.JUPITER to "♃",
    CelestialBody.SATURN to "♄",
    CelestialBody.URANUS to "♅",
    CelestialBody.NEPTUNE to "♆",
    CelestialBody.PLUTO to "♇",
)

// Marker -> adjective for the reversed headline: "℞" retrograde, "□" square
// tension, "☍" opposition; any other/unknown marker reads as generic tension.
private fun adjectiveForMarker(marker: String?): String = when (marker) {
    "℞" -> "retrograde"
    "□" -> "square-crossed"
    "☍" -> "opposed"
    else -> "tension-crossed"
}

private fun planetTitleCase(planet: CelestialBody): String =
    planet.name.lowercase().replaceFirstChar { it.uppercase() }

/**
 * The prominent one-line "why this card" payoff.
 *
 * Sky-only (free) reading, e.g. "☿ Mercury retrograde pulled this card".
 *
 * "Your Sky" (natal) reading — when the card carries a transit-to-natal contact, the
 * payoff becomes personal and the natal chart is finally visible at the moment it paid
 * for it, e.g. "☿ Mercury retrograde, crossing your natal Moon" (or the upright
 * "☿ Mercury, crossing your natal Moon"). The named planet is the one already driving
 * the card; the natal body is the birth-chart planet it is contacting right now.
 *
 * Returns null only when the engine attached neither a primary influence nor a natal
 * contact to this card.
 */
fun influenceHeadline(wc: WeightedCard): String? {
    val natal = wc.natalContact
    val planet = wc.primaryInfluence ?: natal?.transiting ?: return null
    val glyph = SHARE_PLANET_GLYPHS[planet] ?: ""
    val name = planetTitleCase(planet)

    if (natal != null) {
        val natalName = planetTitleCase(natal.natal)
        // Only qualify with the reversed adjective when the named planet is the actual
        // resisting influence (a genuine reversal), so the fallback path reads cleanly.
        return if (wc.reversed && wc.primaryInfluence != null) {
            "$glyph $name ${adjectiveForMarker(wc.reversalMarker)}, crossing your natal $natalName"
        } else {
            "$glyph $name, crossing your natal $natalName"
        }
    }

    // Sky-only headline (unchanged when there's no natal contact).
    return if (wc.reversed) {
        "$glyph $name ${adjectiveForMarker(wc.reversalMarker)} pulled this card"
    } else {
        "$glyph $name pulled this card"
    }
}

private const val SHARE_IMAGE_SUBDIR = "shared_images"
private const val SHARE_AUTHORITY = "com.astrotarot.fileprovider"

/**
 * Renders a small shareable card image (card name, upright/reversed, the
 * influence headline, and the app signature) and fires an ACTION_SEND
 * image/png intent through the FileProvider declared at [SHARE_AUTHORITY].
 * If bitmap creation, writing, or the image intent fails for any reason,
 * falls back to a plain-text share (card + influence + app name) so the
 * user always gets *something* to share.
 */
fun shareCard(context: Context, wc: WeightedCard) {
    val headline = influenceHeadline(wc)
    try {
        val bitmap = renderShareBitmap(wc, headline)
        val file = writeBitmapToCache(context, bitmap)
        val uri = FileProvider.getUriForFile(context, SHARE_AUTHORITY, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startShareIntent(context, intent)
    } catch (_: Throwable) {
        // Bitmap render/write or the image share intent failed (e.g. low
        // memory, storage issue, no app can handle image/png) — fall back
        // to a text share so the moment isn't lost.
        shareCardAsText(context, wc, headline)
    }
}

private fun shareCardAsText(context: Context, wc: WeightedCard, headline: String?) {
    val body = buildString {
        append(wc.card.name)
        if (wc.reversed) append(" (reversed)")
        if (headline != null) {
            append("\n")
            append(headline)
        }
        append("\n\n✦ Astro Tarot ✦")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        startShareIntent(context, intent)
    } catch (_: Throwable) {
        // No app available to handle even a plain-text share; nothing more
        // we can do gracefully, so give up silently rather than crash.
    }
}

private fun startShareIntent(context: Context, intent: Intent) {
    val chooser = Intent.createChooser(intent, "Share your card")
    if (context !is Activity) {
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}

private fun writeBitmapToCache(context: Context, bitmap: Bitmap): File {
    val dir = File(context.cacheDir, SHARE_IMAGE_SUBDIR)
    if (!dir.exists() && !dir.mkdirs()) {
        throw IOException("Could not create share-image cache dir")
    }
    val file = File(dir, "astro_tarot_card_${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { out ->
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
            throw IOException("Failed to compress share bitmap")
        }
    }
    return file
}

// ── Bitmap rendering ────────────────────────────────────────────────────────
// Colors mirror app/src/main/java/com/astrotarot/ui/theme/Color.kt; duplicated
// as plain android.graphics.Color ints here since Canvas drawing sits outside
// Compose and this file must not depend on ReadingScreen/theme internals.

private const val BG_MIDNIGHT = "#0D1428"
private const val ACCENT_GOLD = "#D4AF37"
private const val TEXT_DIM_IVORY = "#8E93A8"
private const val ACCENT_REVERSED = "#9E3040"
private const val ACCENT_TENSION_ROSE = "#C48A7A"

private fun renderShareBitmap(wc: WeightedCard, headline: String?): Bitmap {
    val width = 800
    val height = 1000
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val centerX = width / 2f

    canvas.drawColor(Color.parseColor(BG_MIDNIGHT))

    // Outer + inner border frame, echoing the app's ornate-frame motif.
    val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor(ACCENT_GOLD)
        strokeWidth = 3f
    }
    canvas.drawRoundRect(RectF(24f, 24f, width - 24f, height - 24f), 28f, 28f, framePaint)
    framePaint.alpha = 90
    framePaint.strokeWidth = 1.5f
    canvas.drawRoundRect(RectF(40f, 40f, width - 40f, height - 40f), 18f, 18f, framePaint)

    val reversed = wc.reversed
    val nameColor = if (reversed) Color.parseColor(ACCENT_REVERSED) else Color.parseColor(ACCENT_GOLD)

    var y = height * 0.32f
    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = nameColor
        textSize = 54f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        typeface = Typeface.SERIF
    }
    drawWrappedText(canvas, wc.card.name.uppercase(), centerX, y, width - 160f, namePaint)

    if (reversed) {
        y += 80f
        val reversedPaint = Paint(namePaint).apply {
            textSize = 26f
            color = Color.parseColor(ACCENT_REVERSED)
        }
        canvas.drawText("REVERSED", centerX, y, reversedPaint)
    }

    y += 90f
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(ACCENT_GOLD)
        alpha = 140
        strokeWidth = 2f
    }
    canvas.drawLine(centerX - 90f, y, centerX + 90f, y, dividerPaint)

    if (headline != null) {
        y += 70f
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (reversed) Color.parseColor(ACCENT_TENSION_ROSE) else Color.parseColor(ACCENT_GOLD)
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        y = drawWrappedText(canvas, headline, centerX, y, width - 140f, headlinePaint)
    }

    val signaturePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(TEXT_DIM_IVORY)
        textSize = 26f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("✦ Astro Tarot ✦", centerX, height - 60f, signaturePaint)

    return bitmap
}

/** Draws word-wrapped, center-aligned text starting at [startY]; returns the y of the last line drawn. */
private fun drawWrappedText(
    canvas: Canvas,
    text: String,
    cx: Float,
    startY: Float,
    maxWidth: Float,
    paint: Paint,
): Float {
    val words = text.split(" ")
    var line = StringBuilder()
    var y = startY
    for (word in words) {
        val candidate = if (line.isEmpty()) word else "$line $word"
        if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
            canvas.drawText(line.toString(), cx, y, paint)
            line = StringBuilder(word)
            y += paint.textSize * 1.3f
        } else {
            line = StringBuilder(candidate)
        }
    }
    if (line.isNotEmpty()) {
        canvas.drawText(line.toString(), cx, y, paint)
    }
    return y
}
