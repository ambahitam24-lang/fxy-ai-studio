package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FxyDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = TextPrimary,
    primaryContainer = ElectricPurpleSoft,
    onPrimaryContainer = TextPrimary,
    secondary = NeonCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = CyanSoft,
    onSecondaryContainer = NeonCyan,
    tertiary = CyanDeep,
    onTertiary = TextPrimary,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = MidnightNavy,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = DeepSlate,
    surfaceContainerHigh = GlassSurface,
    surfaceContainerHighest = GlassSurfaceElevated,
    outline = GlassBorder,
    outlineVariant = GlassBorder.copy(alpha = 0.55f),
    error = StatusError,
    onError = ObsidianVoid,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

private val FxyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FxyAiStudioTheme(
    content: @Composable () -> Unit
) {
    // Dark mode is intentionally the primary luxury SaaS appearance of FXY AI Studio.
    MaterialTheme(
        colorScheme = FxyDarkColorScheme,
        typography = Typography,
        shapes = FxyShapes,
        content = content
    )
}
