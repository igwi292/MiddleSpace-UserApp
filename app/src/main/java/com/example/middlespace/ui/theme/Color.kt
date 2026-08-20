package com.example.middlespace.ui.theme

import androidx.compose.ui.graphics.Color

// Middle Space / shared light cafe palette.
val OatmealBackground = Color(0xFFF7F0E6)
val CreamSurface = Color(0xFFFFFDFC)
val SoftOatSurface = Color(0xFFF2E7DA)
val EspressoText = Color(0xFF2B211C)
val CafeBrown = Color(0xFF8C5A3C)
val DeepSage = Color(0xFF397C68)
val CaramelAccent = Color(0xFFD69A5D)
val LatteBorder = Color(0xFFE1D4C5)
val TerracottaWarning = Color(0xFFE88361)
val WarmSecondaryText = Color(0xFF6E5B50)

// Camera surfaces deliberately stay dark so QR and AR tracking remain legible.
val EspressoOverlay = Color(0xFF2B211C)

// Compatibility aliases used by the existing QR/AR implementation.
val SpaceBlack = EspressoOverlay
val SpaceNavy = CreamSurface
val SpaceSurface = CreamSurface
val OrbitBlue = CaramelAccent
val MintSignal = DeepSage
val WarmSignal = TerracottaWarning
val ErrorSignal = TerracottaWarning
val TextPrimary = EspressoText
val TextSecondary = WarmSecondaryText
