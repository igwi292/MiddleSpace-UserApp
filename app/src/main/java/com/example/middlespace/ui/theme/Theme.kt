package com.example.middlespace.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MiddleSpaceColors = darkColorScheme(
    primary = OrbitBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF263C78),
    onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = MintSignal,
    onSecondary = SpaceBlack,
    secondaryContainer = Color(0xFF123D36),
    onSecondaryContainer = Color(0xFFB7F7E5),
    tertiary = WarmSignal,
    background = SpaceBlack,
    onBackground = TextPrimary,
    surface = SpaceNavy,
    onSurface = TextPrimary,
    surfaceVariant = SpaceSurface,
    onSurfaceVariant = TextSecondary,
    outline = SpaceBorder,
    outlineVariant = Color(0xFF1E2B40),
    error = ErrorSignal,
    errorContainer = Color(0xFF481A27),
    onErrorContainer = Color(0xFFFFD9DF),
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
