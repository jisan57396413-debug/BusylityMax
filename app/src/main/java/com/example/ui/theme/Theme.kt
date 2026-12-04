package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BusylityDarkColorScheme = darkColorScheme(
    primary = FlameOrange,
    onPrimary = NightNavy,
    primaryContainer = BlazeAmber,
    onPrimaryContainer = NightNavy,
    secondary = DiamondCyan,
    onSecondary = NightNavy,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = TextPrimary,
    tertiary = BooyahCrimson,
    onTertiary = TextPrimary,
    background = NightNavy,
    onBackground = TextPrimary,
    surface = TacticalSlate,
    onSurface = TextPrimary,
    surfaceVariant = CardSlate,
    onSurfaceVariant = TextSecondary,
    outline = BorderGlow
)

val BusylityShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BusylityMaxTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BusylityDarkColorScheme,
        typography = BusylityTypography,
        shapes = BusylityShapes,
        content = content
    )
}
