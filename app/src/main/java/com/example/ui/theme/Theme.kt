package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorContainerBlue = androidx.compose.ui.graphics.Color(0xFF142E4C)
private val ColorContainerViolet = androidx.compose.ui.graphics.Color(0xFF282046)

private val PtsiboardDarkScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = VoidBackground,
    primaryContainer = ColorContainerBlue,
    onPrimaryContainer = TextPrimary,
    secondary = PiViolet,
    onSecondary = VoidBackground,
    secondaryContainer = ColorContainerViolet,
    onSecondaryContainer = TextPrimary,
    tertiary = AuroraMint,
    onTertiary = VoidBackground,
    background = VoidBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = GlassSurface,
    surfaceContainerHigh = GlassSurfaceElevated,
    outline = GlassStroke,
    outlineVariant = GlassStrokeStrong,
    error = CoralError,
    onError = VoidBackground
)

val OneUiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PtsiboardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PtsiboardDarkScheme,
        typography = AppTypography,
        shapes = OneUiShapes,
        content = content
    )
}
