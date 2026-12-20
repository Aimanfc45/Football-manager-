package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TaktikDarkColorScheme = darkColorScheme(
    primary = FloodlightEmerald,
    onPrimary = OnEmerald,
    primaryContainer = FloodlightEmeraldContainer,
    onPrimaryContainer = FloodlightEmerald,
    secondary = TrophyGold,
    onSecondary = OnGold,
    secondaryContainer = TrophyGoldContainer,
    onSecondaryContainer = TrophyGold,
    tertiary = TacticalSky,
    onTertiary = ObsidianPitch,
    tertiaryContainer = TacticalSkyContainer,
    onTertiaryContainer = TacticalSky,
    background = ObsidianPitch,
    onBackground = ChalkWhite,
    surface = DugoutSurface,
    onSurface = ChalkWhite,
    surfaceVariant = DugoutElevated,
    onSurfaceVariant = ChalkMuted,
    surfaceContainerLowest = ObsidianPitch,
    surfaceContainerLow = DugoutSurface,
    surfaceContainer = DugoutElevated,
    surfaceContainerHigh = DugoutHighest,
    surfaceContainerHighest = PitchLineBorder,
    outline = PitchLineBorder,
    outlineVariant = PitchLineSubtle,
    error = WhistleCrimson,
    onError = ChalkWhite,
    errorContainer = WhistleCrimsonContainer,
    onErrorContainer = WhistleCrimson
)

val TaktikShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TaktikTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TaktikDarkColorScheme,
        typography = TaktikTypography,
        shapes = TaktikShapes,
        content = content
    )
}
