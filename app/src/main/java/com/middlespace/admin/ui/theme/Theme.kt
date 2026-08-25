package com.middlespace.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CafeColorScheme = lightColorScheme(
    primary = CafeBrown,
    onPrimary = CreamSurface,
    primaryContainer = CafeBrownSoft,
    onPrimaryContainer = EspressoText,
    secondary = DeepSage,
    onSecondary = CreamSurface,
    secondaryContainer = SageSoft,
    onSecondaryContainer = EspressoText,
    tertiary = CaramelAccent,
    onTertiary = EspressoText,
    background = OatmealBackground,
    onBackground = EspressoText,
    surface = CreamSurface,
    onSurface = EspressoText,
    surfaceVariant = SoftOatSurface,
    onSurfaceVariant = WarmSecondaryText,
    outline = LatteBorder,
    outlineVariant = LatteBorder,
    error = TerracottaWarning,
    errorContainer = TerracottaSoft,
    onErrorContainer = OnTerracottaSoft,
)

private val CafeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun MiddleSpaceOwnerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CafeColorScheme,
        typography = CafeTypography,
        shapes = CafeShapes,
        content = content,
    )
}

