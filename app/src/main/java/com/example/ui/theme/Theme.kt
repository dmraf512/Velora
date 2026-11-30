package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalVeloraDarkTheme = staticCompositionLocalOf { true }

private val VeloraDarkColorScheme = darkColorScheme(
    primary = VeloraGoldChampagne,
    onPrimary = ObsidianBg,
    primaryContainer = CardSurfaceDark,
    onPrimaryContainer = VeloraGoldLight,
    secondary = ElectricCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF0E2936),
    onSecondaryContainer = ElectricCyan,
    tertiary = EmeraldIncome,
    onTertiary = ObsidianBg,
    tertiaryContainer = Color(0xFF0E2A22),
    onTertiaryContainer = EmeraldIncome,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = CardSurfaceDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = CardSurfaceDark,
    surfaceContainerHighest = Color(0xFF21293A),
    outline = CardBorderDark,
    outlineVariant = CardBorderDark.copy(alpha = 0.72f),
    error = CrimsonExpense,
    onError = Color.White
)

private val VeloraLightColorScheme = lightColorScheme(
    primary = VeloraGoldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6EED7),
    onPrimaryContainer = VeloraGoldDark,
    secondary = ElectricCyanDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = ElectricCyanDeep,
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF047857),
    background = PlatinumBg,
    onBackground = TextPrimaryLight,
    surface = CleanWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = CardSurfaceLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = CleanWhite,
    surfaceContainerLow = CleanWhite,
    surfaceContainer = CleanWhite,
    surfaceContainerHigh = CardSurfaceLight,
    surfaceContainerHighest = Color(0xFFE5E1D6),
    outline = CardBorderLight,
    outlineVariant = CardBorderLight.copy(alpha = 0.85f),
    error = CrimsonExpense,
    onError = Color.White
)

val VeloraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VeloraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VeloraDarkColorScheme else VeloraLightColorScheme
    CompositionLocalProvider(LocalVeloraDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VeloraShapes,
            content = content
        )
    }
}
