package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

private val EncodalDarkColorScheme =
  darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianSurfaceHighlight,
    onPrimaryContainer = ElectricCyan,
    secondary = CobaltBlue,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF172B57),
    onSecondaryContainer = CobaltSoft,
    tertiary = MintAccent,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighlight,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1D2944),
    error = RoseDanger,
    onError = TextPrimary,
  )

private val EncodalLightColorScheme =
  lightColorScheme(
    primary = CobaltBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = ElectricCyanDim,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = MintAccent,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0xFFCBD5E1),
    error = RoseDanger,
    onError = Color.White,
  )

val EncodalShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

/** Re-tints the primary roles of [base] with a user-picked [accent] colour. */
private fun androidx.compose.material3.ColorScheme.withAccent(accent: Color, dark: Boolean) =
  if (dark) {
    copy(
      primary = accent,
      onPrimary = Color(0xFF0B1020),
      primaryContainer = lerp(surface, accent, 0.28f),
      onPrimaryContainer = accent,
      secondary = accent,
    )
  } else {
    copy(
      primary = accent,
      onPrimary = Color.White,
      primaryContainer = lerp(Color.White, accent, 0.18f),
      onPrimaryContainer = lerp(accent, Color.Black, 0.45f),
      secondary = accent,
    )
  }

@Composable
fun EncodalPlayerTheme(
  darkTheme: Boolean = true,
  accent: Color? = null,
  content: @Composable () -> Unit,
) {
  val base = if (darkTheme) EncodalDarkColorScheme else EncodalLightColorScheme
  val colorScheme = if (accent != null) base.withAccent(accent, darkTheme) else base

  MaterialTheme(
    colorScheme = colorScheme,
    typography = EncodalTypography,
    shapes = EncodalShapes,
    content = content,
  )
}
