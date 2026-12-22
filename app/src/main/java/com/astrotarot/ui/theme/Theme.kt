package com.astrotarot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AstroColorScheme = darkColorScheme(
    primary             = Gold,
    onPrimary           = Midnight,
    primaryContainer    = DeepGold,
    onPrimaryContainer  = Ivory,
    secondary           = Brick,
    onSecondary         = Ivory,
    secondaryContainer  = PeacockRaised,
    onSecondaryContainer = TensionRose,
    background          = Midnight,
    onBackground        = Ivory,
    surface             = Night,
    onSurface           = Ivory,
    surfaceVariant      = PeacockRaised,
    onSurfaceVariant    = SkyMist,
    error               = ReversedText,
    onError             = Midnight,
)

@Composable
fun AstroTarotTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AstroColorScheme,
        typography  = Typography,
        content     = content
    )
}
