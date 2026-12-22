package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AhxanDarkColorScheme = darkColorScheme(
    primary = GoldAmber,
    onPrimary = AsphaltDeep,
    primaryContainer = RacingCrimsonDark,
    onPrimaryContainer = PlatinumText,
    secondary = TelemetryCyan,
    onSecondary = AsphaltDeep,
    secondaryContainer = AsphaltSurfaceHigh,
    onSecondaryContainer = PlatinumText,
    tertiary = RacingCrimson,
    onTertiary = PlatinumText,
    background = AsphaltDeep,
    onBackground = PlatinumText,
    surface = AsphaltDark,
    onSurface = PlatinumText,
    surfaceVariant = AsphaltSurface,
    onSurfaceVariant = SteelMuted,
    surfaceContainerLowest = AsphaltDeep,
    surfaceContainerLow = AsphaltDark,
    surfaceContainer = AsphaltSurface,
    surfaceContainerHigh = AsphaltSurfaceHigh,
    surfaceContainerHighest = AsphaltBorder,
    outline = AsphaltBorder,
    outlineVariant = AsphaltSurfaceHigh,
    error = RacingCrimson,
    onError = PlatinumText
)

val AhxanShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun AhxanDriveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AhxanDarkColorScheme,
        typography = AhxanTypography,
        shapes = AhxanShapes,
        content = content
    )
}
