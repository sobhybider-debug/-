package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val IqDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001F2A),
    primaryContainer = Color(0xFF0A3352),
    onPrimaryContainer = Color(0xFFB6EEFF),
    secondary = NeonViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2D1B5E),
    onSecondaryContainer = Color(0xFFE9D8FD),
    tertiary = ChampionGold,
    onTertiary = Color(0xFF231600),
    background = ArenaMidnight,
    onBackground = DarkTextPrimary,
    surface = ArenaSurfaceDark,
    onSurface = DarkTextPrimary,
    surfaceVariant = ArenaCardDark,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerHigh = ArenaCardElevatedDark,
    outline = Color(0xFF2E3C5C),
    error = CoralWrong,
    onError = Color.White
)

private val IqLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDF3FF),
    onPrimaryContainer = Color(0xFF063752),
    secondary = RoyalViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerHigh = Color(0xFFEFF4FB),
    outline = Color(0xFFCBD5E1),
    error = CoralWrong,
    onError = Color.White
)

val IqShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IqChallengeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) IqDarkColorScheme else IqLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = IqTypography,
        shapes = IqShapes,
        content = content
    )
}
