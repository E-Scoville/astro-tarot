package com.astrotarot.ui.theme

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush

val GoldFrameBrush = Brush.linearGradient(listOf(PaleGold, Gold, DeepGold))

/** The same gilding, lit from the top left corner of [bounds]. */
fun goldBrush(bounds: Rect): Brush =
    Brush.linearGradient(listOf(PaleGold, Gold, DeepGold), bounds.topLeft, bounds.bottomRight)
