package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PlayerSettings
import com.example.data.local.ThemeMode

private data class Swatch(val accent: Long, val mode: ThemeMode)

private val SolidAccents =
  listOf(
    0xFFFB6350, 0xFFFF9950, 0xFFFFC431, 0xFFA0654C, 0xFFCFD818, 0xFFA0DA4F,
    0xFF4FCE60, 0xFF1BC48C, 0xFF4DB0E5, 0xFF5489E0, 0xFF5368E8, 0xFF9966EC,
    0xFFD955E5, 0xFFFF4D8D, 0xFFE84393,
  )

/** Light swatches first (plus a neutral grey), then the same accents on a dark base. */
private val ClassicSwatches: List<Swatch> =
  SolidAccents.map { Swatch(it, ThemeMode.LIGHT) } +
    Swatch(0xFF8A94A6, ThemeMode.LIGHT) +
    SolidAccents.map { Swatch(it, ThemeMode.DARK) }

private data class ArtTheme(val name: String, val accent: Long, val mode: ThemeMode, val top: Color, val bottom: Color)

// Original gradient themes (no third-party artwork): a name, an accent and two background colours.
private val ArtThemes =
  listOf(
    ArtTheme("Aurora", 0xFF2DD4BF, ThemeMode.LIGHT, Color(0xFFB8F3E6), Color(0xFF8EC5FC)),
    ArtTheme("Aurora", 0xFF2DD4BF, ThemeMode.DARK, Color(0xFF0B3B3C), Color(0xFF1B2A5C)),
    ArtTheme("Sunset", 0xFFFF7A59, ThemeMode.LIGHT, Color(0xFFFFD6A5), Color(0xFFFF9AA2)),
    ArtTheme("Sunset", 0xFFFF7A59, ThemeMode.DARK, Color(0xFF3A1C3F), Color(0xFF7A2E3B)),
    ArtTheme("Ocean", 0xFF38BDF8, ThemeMode.LIGHT, Color(0xFFBDE6FF), Color(0xFF5BC0EB)),
    ArtTheme("Ocean", 0xFF38BDF8, ThemeMode.DARK, Color(0xFF0A1F44), Color(0xFF0E5A8A)),
    ArtTheme("Forest", 0xFF4ADE80, ThemeMode.LIGHT, Color(0xFFD4F5C4), Color(0xFF8FD694)),
    ArtTheme("Forest", 0xFF4ADE80, ThemeMode.DARK, Color(0xFF0F2A1D), Color(0xFF1F5B3A)),
    ArtTheme("Violet", 0xFFA78BFA, ThemeMode.LIGHT, Color(0xFFE4D9FF), Color(0xFFB9A4F7)),
  )

@Composable
fun ThemeScreen(
  settings: PlayerSettings,
  onChoose: (ThemeMode, Long) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val usingMode = settings.themeMode
  val usingAccent = settings.accentColor

  Column(modifier = modifier.fillMaxSize()) {
    ScreenTopBar(title = "App Theme", subtitle = "Choose colors and accent style", onBack = onBack)
    Column(
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Adaptive / Light / Dark
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        ModeCard(
          label = "Adaptive",
          brush = Brush.linearGradient(listOf(Color(0xFFB3D4FF), Color(0xFFC9E3FF))),
          textColor = Color(0xFF1B2A4A),
          badge = if (usingMode == ThemeMode.ADAPTIVE && usingAccent == 0L) "Using" else null,
          badgeColor = Color(0xFF2ECC71),
          modifier = Modifier.weight(1f),
        ) {
          onChoose(ThemeMode.ADAPTIVE, 0L)
        }
        ModeCard(
          label = "Light\nTheme",
          brush = Brush.linearGradient(listOf(Color(0xFFE8F1FB), Color(0xFFDDEBF7))),
          textColor = Color(0xFF1B2A4A),
          badge = if (usingMode == ThemeMode.LIGHT && usingAccent == 0L) "Using" else null,
          badgeColor = Color(0xFF2ECC71),
          modifier = Modifier.weight(1f),
        ) {
          onChoose(ThemeMode.LIGHT, 0L)
        }
        ModeCard(
          label = "Dark Theme",
          brush = Brush.linearGradient(listOf(Color(0xFF1A1A1A), Color(0xFF0A0A0A))),
          textColor = Color.White,
          badge = if (usingMode == ThemeMode.DARK && usingAccent == 0L) "Using" else "NEW",
          badgeColor = if (usingMode == ThemeMode.DARK && usingAccent == 0L) Color(0xFF2ECC71) else Color(0xFFEF4565),
          modifier = Modifier.weight(1f),
        ) {
          onChoose(ThemeMode.DARK, 0L)
        }
      }

      Spacer(Modifier.height(6.dp))
      Text("Classic Themes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

      ClassicSwatches.chunked(6).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          row.forEach { sw ->
            SwatchTile(
              swatch = sw,
              selected = usingAccent == sw.accent && usingMode == sw.mode,
              modifier = Modifier.weight(1f),
            ) {
              onChoose(sw.mode, sw.accent)
            }
          }
          repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
        }
      }

      Spacer(Modifier.height(6.dp))
      Text("Other Themes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

      ArtThemes.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          row.forEach { theme ->
            ArtTile(
              theme = theme,
              selected = usingAccent == theme.accent && usingMode == theme.mode,
              modifier = Modifier.weight(1f),
            ) {
              onChoose(theme.mode, theme.accent)
            }
          }
          repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
      }
      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun ModeCard(
  label: String,
  brush: Brush,
  textColor: Color,
  badge: String?,
  badgeColor: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      modifier
        .aspectRatio(2.0f)
        .clip(RoundedCornerShape(10.dp))
        .background(brush)
        .clickable(onClick = onClick)
        .testTag("theme_mode_${label.replace("\n", "_").lowercase()}"),
  ) {
    Text(
      text = label,
      color = textColor,
      fontSize = 17.sp,
      fontWeight = FontWeight.Medium,
      modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp),
    )
    if (badge != null) {
      Text(
        text = badge,
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier =
          Modifier.align(Alignment.TopEnd)
            .background(badgeColor, RoundedCornerShape(bottomStart = 8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
      )
    }
  }
}

@Composable
private fun SwatchTile(swatch: Swatch, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
  val color = Color(swatch.accent.toInt())
  val shape = RoundedCornerShape(10.dp)
  Box(
    modifier =
      modifier
        .aspectRatio(1f)
        .clip(shape)
        .clickable(onClick = onClick)
        .then(if (selected) Modifier.border(BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface), shape) else Modifier),
    contentAlignment = Alignment.Center,
  ) {
    val base = if (swatch.mode == ThemeMode.DARK) Color(0xFF2C2F3B) else Color(0xFFF1F3F8)
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            androidx.compose.ui.graphics.Brush.linearGradient(
              0.0f to color,
              0.5f to color,
              0.5f to base,
              1.0f to base,
            )
          )
    )
    if (selected) {
      Box(
        modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Default.Check, contentDescription = "Using", tint = Color(0xFF1B2A4A), modifier = Modifier.size(16.dp))
      }
    }
  }
}

@Composable
private fun ArtTile(theme: ArtTheme, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
  val shape = RoundedCornerShape(12.dp)
  val dark = theme.mode == ThemeMode.DARK
  Box(
    modifier =
      modifier
        .aspectRatio(0.72f)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(theme.top, theme.bottom)))
        .clickable(onClick = onClick)
        .then(if (selected) Modifier.border(BorderStroke(3.dp, Color(theme.accent.toInt())), shape) else Modifier),
  ) {
    Text(
      text = theme.name,
      color = if (dark) Color.White else Color(0xFF1B2A4A),
      fontSize = 24.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
    )
    Box(
      modifier =
        Modifier.align(Alignment.Center)
          .size(64.dp)
          .clip(CircleShape)
          .background(Color(theme.accent.toInt()).copy(alpha = 0.55f)),
    )
    Text(
      text = if (dark) "Dark Theme" else "Light Theme",
      color = Color.White,
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth()
          .background(Color.Black.copy(alpha = 0.28f))
          .padding(vertical = 8.dp),
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
  }
}
