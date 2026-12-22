package com.astrotarot.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.art.ArtPage
import com.astrotarot.ui.art.CartoucheButton
import com.astrotarot.ui.art.LilyFoot
import com.astrotarot.ui.art.drawStars
import com.astrotarot.ui.art.drawZodiacRing
import com.astrotarot.ui.art.rememberSymbols
import com.astrotarot.ui.theme.Night
import com.astrotarot.ui.theme.PaleGold

@Composable
fun LoadingScreen(
    state: ReadingUiState,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = when (state) {
        is ReadingUiState.FetchingLocation -> "Finding where you are…"
        is ReadingUiState.Calculating      -> "Reading the sky…"
        else                               -> "Working…"
    }

    val turning = rememberInfiniteTransition(label = "wheel")
    val angle by turning.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing)),
        label = "angle",
    )
    val symbols = rememberSymbols()

    ArtPage(modifier) { unit ->
        Spacer(Modifier.weight(1f))
        // Turned as a layer, so the wheel is drawn once and only rotated after that.
        Canvas(Modifier.size(unit * 660).graphicsLayer { rotationZ = angle }) {
            withTransform({ scale(size.width / 660f, size.width / 660f, Offset.Zero) }) {
                val middle = Offset(330f, 330f)
                drawCircle(Night, 312f, middle)
                drawStars(middle, 246f)
                drawZodiacRing(symbols, middle, 256f, 312f, CREST_ASCENDANT)
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.titleLarge,
            color = PaleGold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(20.dp))
        // GPS can take up to ~15s; a stuck user should never have to resort to
        // quitting the app to get out of this screen.
        CartoucheButton("Cancel", onCancel, strong = false, minHeight = 52.dp)
        Spacer(Modifier.weight(1f))
        LilyFoot(unit)
    }
}
