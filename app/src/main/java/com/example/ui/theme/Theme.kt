package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SkyDashColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = SkyNavy,
    primaryContainer = SkyNavyCard,
    onPrimaryContainer = SoftWhite,
    secondary = WarmGold,
    onSecondary = SkyNavy,
    secondaryContainer = SkyNavyElevated,
    onSecondaryContainer = WarmGold,
    tertiary = ArcadeMint,
    onTertiary = SkyNavy,
    background = SkyNavy,
    onBackground = SoftWhite,
    surface = SkyNavyElevated,
    onSurface = SoftWhite,
    surfaceVariant = SkyNavyCard,
    onSurfaceVariant = MutedSlate,
    error = ObstacleRed,
    onError = SoftWhite,
    outline = DeepOutline
)

private val SkyDashShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkyDashTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SkyDashColorScheme,
        typography = SkyDashTypography,
        shapes = SkyDashShapes,
        content = content
    )
}
