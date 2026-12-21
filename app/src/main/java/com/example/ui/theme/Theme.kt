package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val TiviDeckShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TiviDeckTheme(
    accentPreset: AccentPreset = AccentPreset.CYAN,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentPreset.primary,
        onPrimary = OnAccentDark,
        primaryContainer = accentPreset.container,
        onPrimaryContainer = TextPrimary,
        secondary = StadiumEmerald,
        onSecondary = OnAccentDark,
        secondaryContainer = StadiumEmeraldContainer,
        onSecondaryContainer = TextPrimary,
        tertiary = TrophyAmber,
        onTertiary = OnAccentDark,
        tertiaryContainer = TrophyAmberContainer,
        onTertiaryContainer = TextPrimary,
        background = BroadcastObsidian,
        onBackground = TextPrimary,
        surface = BroadcastNavy,
        onSurface = TextPrimary,
        surfaceVariant = BroadcastSurface,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = BroadcastObsidian,
        surfaceContainerLow = BroadcastNavy,
        surfaceContainer = BroadcastSurface,
        surfaceContainerHigh = BroadcastSurfaceElevated,
        surfaceContainerHighest = BroadcastSurfaceHighest,
        outline = BroadcastOutline,
        outlineVariant = BroadcastOutlineSubtle,
        error = LiveCrimson,
        onError = TextPrimary,
        errorContainer = LiveCrimsonContainer,
        onErrorContainer = TextPrimary
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TiviDeckTypography,
        shapes = TiviDeckShapes,
        content = content
    )
}
