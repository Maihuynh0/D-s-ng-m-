package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val TacticalDarkColorScheme =
  darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = ObsidianBg,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldAccent,
    secondary = AmberGold,
    onSecondary = ObsidianBg,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberGold,
    tertiary = TacticalBlue,
    onTertiary = TextPrimary,
    tertiaryContainer = BlueContainer,
    onTertiaryContainer = TacticalBlue,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfacePanel,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSlate,
    outlineVariant = SurfaceInput,
    error = CoralDanger,
    onError = TextPrimary,
    errorContainer = DangerContainer,
    onErrorContainer = CoralDanger,
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

@Composable
fun AutoQuestTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = TacticalDarkColorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
