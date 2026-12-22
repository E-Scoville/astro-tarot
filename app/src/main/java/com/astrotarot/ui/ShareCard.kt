package com.astrotarot.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.astrotarot.R
import com.astrotarot.engine.domain.model.WeightedCard
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

/** The bundled art for a card, e.g. "The Fool" → R.drawable.card_the_fool; 0 if there is none. */
fun cardImageRes(context: Context, cardName: String): Int = context.resources.getIdentifier(
    "card_" + cardName.lowercase(Locale.ROOT).replace(" ", "_"), "drawable", context.packageName,
)

private const val SHARE_IMAGE_SUBDIR = "shared_images"
private const val SHARE_AUTHORITY = "com.astrotarot.fileprovider"

/**
 * Renders a shareable image (the card's art, its name, why it came, and the app
 * signature; the wording is [cardReason]'s, as on screen) and fires an ACTION_SEND
 * image/png intent through the FileProvider declared at [SHARE_AUTHORITY].
 * If bitmap creation, writing, or the image intent fails for any reason,
 * falls back to a plain-text share (card + influence + app name) so the
 * user always gets *something* to share.
 */
fun shareCard(context: Context, wc: WeightedCard) {
    val headline = cardReason(wc).headline
    try {
        val bitmap = renderShareBitmap(context, wc, headline)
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

private fun shareCardAsText(context: Context, wc: WeightedCard, headline: String) {
    val body = buildString {
        append(wc.card.name)
        if (wc.reversed) append(" (reversed)")
        append("\n")
        append(headline)
        append("\n\nAstro Tarot")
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
private const val BG_PEACOCK = "#1F5A60"
private const val INK = "#0A1220"
private const val PALE_GOLD = "#F0DCA0"
private const val ACCENT_GOLD = "#D4AF37"
private const val TEXT_IVORY = "#FFF4D6"
private const val TEXT_MIST = "#A8C9CB"
private const val TEXT_REVERSED = "#F0A58C"

private fun renderShareBitmap(context: Context, wc: WeightedCard, headline: String): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val centerX = width / 2f
    val reversed = wc.reversed

    // Peacock blue lit from behind the card, falling to midnight, as in the app.
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply {
        shader = RadialGradient(
            centerX, 480f, 1000f,
            Color.parseColor(BG_PEACOCK), Color.parseColor(BG_MIDNIGHT), Shader.TileMode.CLAMP,
        )
    })

    // Outer + inner border frame, echoing the app's ornate-frame motif.
    val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor(ACCENT_GOLD)
        strokeWidth = 4f
    }
    canvas.drawRoundRect(RectF(30f, 30f, width - 30f, height - 30f), 34f, 34f, framePaint)
    framePaint.alpha = 110
    framePaint.strokeWidth = 2f
    canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 22f, 22f, framePaint)

    // The card itself, turned over when it is reversed.
    val artTop = 96f
    val artHeight = 800f
    val resId = cardImageRes(context, wc.card.name)
    val art = if (resId != 0) BitmapFactory.decodeResource(context.resources, resId) else null
    if (art != null) {
        val artWidth = artHeight * art.width / art.height
        val box = RectF(centerX - artWidth / 2f, artTop, centerX + artWidth / 2f, artTop + artHeight)
        canvas.save()
        if (reversed) canvas.rotate(180f, box.centerX(), box.centerY())
        canvas.drawBitmap(art, null, box, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        framePaint.alpha = 255
        framePaint.strokeWidth = 16f
        framePaint.color = Color.parseColor(INK)
        canvas.drawRoundRect(box, 14f, 14f, framePaint)
        framePaint.strokeWidth = 7f
        framePaint.color = Color.parseColor(ACCENT_GOLD)
        canvas.drawRoundRect(RectF(box.left - 7f, box.top - 7f, box.right + 7f, box.bottom + 7f), 20f, 20f, framePaint)
    }

    // Every line starts from where the one above it ended, so a name that wraps onto a
    // second line pushes the rest down instead of landing on it.
    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(PALE_GOLD)
        textSize = 58f
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.cinzel_decorative_bold)
        fontFeatureSettings = "'liga' 0"
    }
    var y = if (art != null) artTop + artHeight + 84f else height * 0.36f
    y = drawWrappedText(canvas, wc.card.name, centerX, y, width - 160f, namePaint)

    if (reversed) {
        y += 50f
        val reversedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(TEXT_REVERSED)
            textSize = 40f
            textAlign = Paint.Align.CENTER
            typeface = ResourcesCompat.getFont(context, R.font.cormorant_garamond_bold)
        }
        canvas.drawText("reversed", centerX, y, reversedPaint)
    }

    y += 76f
    val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(TEXT_IVORY)
        textSize = 46f
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.cormorant_garamond_bold)
    }
    drawWrappedText(canvas, headline, centerX, y, width - 180f, headlinePaint)

    val signaturePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(TEXT_MIST)
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.cormorant_garamond_medium)
    }
    canvas.drawText("Astro Tarot", centerX, height - 80f, signaturePaint)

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
