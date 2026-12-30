package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

val LocalTraomIsDark = compositionLocalOf { true }

private val TraomDarkColorScheme =
  darkColorScheme(
    primary = TraomDarkPalette.gold,
    onPrimary = TraomDarkPalette.onGold,
    primaryContainer = TraomDarkPalette.goldSoft,
    onPrimaryContainer = TraomDarkPalette.gold,
    secondary = TraomDarkPalette.gold,
    onSecondary = TraomDarkPalette.onGold,
    background = TraomDarkPalette.liquidObsidian,
    onBackground = TraomDarkPalette.textPrimary,
    surface = TraomDarkPalette.surface,
    onSurface = TraomDarkPalette.textPrimary,
    surfaceVariant = TraomDarkPalette.surfaceElevated,
    onSurfaceVariant = TraomDarkPalette.textSecondary,
    outline = TraomDarkPalette.border,
    outlineVariant = TraomDarkPalette.border,
    error = TraomDarkPalette.error,
    onError = TraomDarkPalette.textPrimary,
  )

private val TraomLightColorScheme =
  lightColorScheme(
    primary = TraomLightPalette.gold,
    onPrimary = TraomLightPalette.onGold,
    primaryContainer = TraomLightPalette.goldSoft,
    onPrimaryContainer = TraomLightPalette.gold,
    secondary = TraomLightPalette.gold,
    onSecondary = TraomLightPalette.onGold,
    background = TraomLightPalette.liquidObsidian,
    onBackground = TraomLightPalette.textPrimary,
    surface = TraomLightPalette.surface,
    onSurface = TraomLightPalette.textPrimary,
    surfaceVariant = TraomLightPalette.surfaceElevated,
    onSurfaceVariant = TraomLightPalette.textSecondary,
    outline = TraomLightPalette.border,
    outlineVariant = TraomLightPalette.border,
    error = TraomLightPalette.error,
    onError = TraomLightPalette.onGold,
  )

private val TraomShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun TraomTheme(
  darkTheme: Boolean = TraomThemeState.isDark,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) TraomDarkColorScheme else TraomLightColorScheme
  CompositionLocalProvider(LocalTraomIsDark provides darkTheme) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = TraomTypography,
      shapes = TraomShapes,
      content = content,
    )
  }
}
