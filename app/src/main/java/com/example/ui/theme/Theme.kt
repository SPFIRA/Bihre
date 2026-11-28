package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BihreLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = OnTealContainer,
    tertiary = OchreTertiary,
    onTertiary = Color.White,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OnOchreContainer,
    background = StoneCanvas,
    onBackground = InkPrimary,
    surface = StoneSurface,
    onSurface = InkPrimary,
    surfaceVariant = StoneSurfaceLow,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = StoneSurface,
    surfaceContainerLow = StoneSurfaceLow,
    surfaceContainer = StoneSurfaceContainer,
    surfaceContainerHigh = StoneOutlineVariant,
    outline = StoneOutline,
    outlineVariant = StoneOutlineVariant,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E0B)
)

private val BihreDarkColorScheme = darkColorScheme(
    primary = DarkTerracottaPrimary,
    onPrimary = Color(0xFF3E150A),
    primaryContainer = DarkTerracottaContainer,
    onPrimaryContainer = TerracottaContainer,
    secondary = DarkTealSecondary,
    onSecondary = Color(0xFF062524),
    secondaryContainer = DarkTealContainer,
    onSecondaryContainer = TealContainer,
    tertiary = DarkOchreTertiary,
    onTertiary = Color(0xFF362505),
    tertiaryContainer = DarkOchreContainer,
    onTertiaryContainer = OchreContainer,
    background = DarkStoneCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkStoneSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkStoneSurfaceLow,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = DarkStoneCanvas,
    surfaceContainerLow = DarkStoneSurface,
    surfaceContainer = DarkStoneSurfaceLow,
    surfaceContainerHigh = DarkStoneSurfaceContainer,
    outline = DarkStoneOutline,
    outlineVariant = DarkStoneSurfaceContainer,
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val BihreShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BihreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isAmharic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BihreDarkColorScheme else BihreLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = bihreTypography(isAmharic = isAmharic),
        shapes = BihreShapes,
        content = content
    )
}
