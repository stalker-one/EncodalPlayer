package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/** Shared look for every page header: accent blended towards violet, like the app logo. */
@Composable
fun heroBrush(): Brush {
  val primary = MaterialTheme.colorScheme.primary
  return Brush.linearGradient(listOf(primary, lerp(primary, Color(0xFF6D28D9), 0.55f)))
}

/** White text on a dark accent, dark text on a very light one. */
@Composable
fun heroContentColor(): Color {
  val p = MaterialTheme.colorScheme.primary
  val luminance = 0.299f * p.red + 0.587f * p.green + 0.114f * p.blue
  return if (luminance > 0.62f) Color(0xFF111827) else Color.White
}

/** The Encodal logo as a round badge. */
@Composable
fun BrandLogo(size: Dp = 48.dp, modifier: Modifier = Modifier) {
  Image(
    painter = painterResource(R.drawable.encodal_logo_full),
    contentDescription = "Encodal Player",
    contentScale = ContentScale.Crop,
    modifier = modifier.size(size).clip(CircleShape),
  )
}
