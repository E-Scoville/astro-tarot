package com.astrotarot.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.astrotarot.R

// Cinzel Decorative — classical Roman caps with ornate serifs; headings
val CinzelDecorativeFamily = FontFamily(
    Font(R.font.cinzel_decorative_regular, FontWeight.Normal),
    Font(R.font.cinzel_decorative_bold,    FontWeight.Bold),
)

// Cormorant Garamond — high-contrast elegant serif; body and labels
val CormorantGaramondFamily = FontFamily(
    Font(R.font.cormorant_garamond_regular, FontWeight.Normal),
    Font(R.font.cormorant_garamond_medium,  FontWeight.Medium),
    Font(R.font.cormorant_garamond_bold,    FontWeight.Bold),
)

// The zodiac, planet and aspect signs, plus the four-pointed star. Phones swap many of these for
// colored emoji or lack them altogether, so the app carries its own. Each sign sits in the
// middle of its box, so centring the text centres the drawing. (See licenses/.)
val AstroSymbolsFamily = FontFamily(Font(R.font.astro_symbols, FontWeight.Normal))

// Cinzel Decorative joins some letter pairs into ornaments that are hard to read in a
// card's name, so its ligatures are off.
private const val NO_LIGATURES = "liga 0, dlig 0, clig 0"

// Cinzel is for titles and card names only. Everything to be read as text is Cormorant,
// which is small for its point size: 14sp of it looks like about 11sp of a plain font, so
// nothing goes below 14, and the lighter Regular cut is not used for text.
val Typography = Typography(
    displaySmall = TextStyle(
        fontFamily    = CinzelDecorativeFamily,
        fontWeight    = FontWeight.Bold,
        fontSize      = 28.sp,
        lineHeight    = 34.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = NO_LIGATURES,
    ),
    titleLarge = TextStyle(
        fontFamily    = CinzelDecorativeFamily,
        fontWeight    = FontWeight.Bold,
        fontSize      = 18.sp,
        lineHeight    = 24.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = NO_LIGATURES,
    ),
    titleMedium = TextStyle(
        fontFamily    = CinzelDecorativeFamily,
        fontWeight    = FontWeight.Normal,
        fontSize      = 15.sp,
        lineHeight    = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = NO_LIGATURES,
    ),
    labelLarge = TextStyle(
        fontFamily    = CormorantGaramondFamily,
        fontWeight    = FontWeight.Bold,
        fontSize      = 16.sp,
        lineHeight    = 20.sp,
        letterSpacing = 0.5.sp,
    ),
    labelMedium = TextStyle(
        fontFamily    = CormorantGaramondFamily,
        fontWeight    = FontWeight.Medium,
        fontSize      = 15.sp,
        lineHeight    = 19.sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontFamily    = CormorantGaramondFamily,
        fontWeight    = FontWeight.Medium,
        fontSize      = 14.sp,
        lineHeight    = 18.sp,
        letterSpacing = 0.3.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily    = CormorantGaramondFamily,
        fontWeight    = FontWeight.Medium,
        fontSize      = 20.sp,
        lineHeight    = 28.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily    = CormorantGaramondFamily,
        fontWeight    = FontWeight.Medium,
        fontSize      = 18.sp,
        lineHeight    = 25.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontFamily    = CormorantGaramondFamily,
        fontWeight    = FontWeight.Medium,
        fontSize      = 16.sp,
        lineHeight    = 22.sp,
        letterSpacing = 0.sp,
    ),
)
