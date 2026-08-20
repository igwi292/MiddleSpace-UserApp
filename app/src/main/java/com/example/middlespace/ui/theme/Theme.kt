package com.example.middlespace.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MiddleSpaceColors = lightColorScheme(
    primary = CafeBrown,
    onPrimary = CreamSurface,
    primaryContainer = Color(0xFFF2D7B6),
    onPrimaryContainer = EspressoText,
    secondary = DeepSage,
    onSecondary = CreamSurface,
    secondaryContainer = Color(0xFFDDEBE5),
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
    errorContainer = Color(0xFFFFE3D9),
    onErrorContainer = Color(0xFF6D2D1E),
)

private val MiddleSpaceShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun MiddleSpaceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MiddleSpaceColors,
        typography = Typography,
        shapes = MiddleSpaceShapes,
        content = content,
    )
}
