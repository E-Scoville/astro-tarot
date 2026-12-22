package com.astrotarot.ui.theme

import androidx.compose.ui.graphics.Color

// Deep velvety blue backgrounds
val MidnightVelvet = Color(0xFF0D1428)   // background — deep midnight blue
val IndigoSurface  = Color(0xFF1A2340)   // surface — indigo panel
val IndigoCard     = Color(0xFF232D4F)   // card/panel surface (raised)
val CardBack       = Color(0xFF0A0F1E)   // card back — near-black blue

// Metallic gold accents
val Gold           = Color(0xFFD4AF37)   // classic metallic gold (primary)
val PaleGold       = Color(0xFFF0DCA0)   // highlight — for gradient shimmer
val DeepGold       = Color(0xFF8A6D1F)   // shadow gold / containers

// Velvety red secondary
val Oxblood        = Color(0xFF6B1F2A)   // deep oxblood (secondary, reversal accent)
val RoseGold       = Color(0xFFC48A7A)   // soft rose metallic (tension aspects)

// Text
val Ivory          = Color(0xFFF2EBDD)   // primary text — warm ivory
val DimIvory       = Color(0xFFA9AEC2)   // secondary text — cool muted ivory-blue

// Aspect indicators
val HarmonyTeal    = Color(0xFF6FA08F)   // muted teal-green (harmonious aspects)
val TensionRose    = Color(0xFFC48A7A)   // same as RoseGold (tense aspects)

// Reversed card tint
val ReversedRed    = Color(0xFF9E3040)   // rich crimson-oxblood — frames and lines only
// The same red, light enough to read: 6.4:1 on MidnightVelvet, 5.4:1 on IndigoSurface.
// (ReversedRed manages 2.6:1, under the 4.5:1 that small text needs.)
val ReversedText   = Color(0xFFE07A86)
