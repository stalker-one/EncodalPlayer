package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AspectMode
import com.example.data.local.PlayerSettings
import com.example.ui.theme.ElectricCyan
import java.util.Locale

@Composable
fun SettingsScreen(
  settings: PlayerSettings,
  onDoubleTapSeekChange: (Int) -> Unit,
  onDefaultSpeedChange: (Float) -> Unit,
  onDefaultAspectChange: (AspectMode) -> Unit,
  onResumePlaybackChange: (Boolean) -> Unit,
  onBrightnessGestureChange: (Boolean) -> Unit,
  onVolumeGestureChange: (Boolean) -> Unit,
  onSeekGestureChange: (Boolean) -> Unit,
  onBackgroundPlayChange: (Boolean) -> Unit,
  onAutoPlayNextChange: (Boolean) -> Unit,
  onSubtitleFontSizeChange: (Float) -> Unit,
  onDarkThemeChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize(),
  ) {
    item {
      Text("Player Settings", style = MaterialTheme.typography.headlineSmall)
      Text(
        "Customize MX-style gestures, decoding, subtitles, and playback",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    item {
      SettingsCard(title = "Playback & Decoder") {
        SettingsSwitchRow(
          title = "Resume Playback",
          subtitle = "Remember timestamp position for local videos & streams",
          checked = settings.resumePlayback,
          onCheckedChange = onResumePlaybackChange,
        )
        SettingsSwitchRow(
          title = "Auto-Play Next in Queue",
          subtitle = "Automatically advance to the next video or track",
          checked = settings.autoPlayNext,
          onCheckedChange = onAutoPlayNextChange,
        )
        SettingsSwitchRow(
          title = "Background Audio Playback",
          subtitle = "Keep audio playing via MediaSession when leaving player",
          checked = settings.backgroundPlayEnabled,
          onCheckedChange = onBackgroundPlayChange,
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text("Default Playback Speed", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
            val selected = kotlin.math.abs(settings.defaultPlaybackSpeed - spd) < 0.05f
            FilterChip(
              selected = selected,
              onClick = { onDefaultSpeedChange(spd) },
              label = { Text(String.format(Locale.US, "%.2fx", spd).replace(".00", ".0")) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                  selectedLabelColor = ElectricCyan,
                ),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text("Default Aspect Ratio", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(AspectMode.entries) { mode ->
            FilterChip(
              selected = settings.defaultAspectMode == mode,
              onClick = { onDefaultAspectChange(mode) },
              label = { Text(mode.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                  selectedLabelColor = ElectricCyan,
                ),
            )
          }
        }
      }
    }

    item {
      SettingsCard(title = "MX Touch Gestures") {
        SettingsSwitchRow(
          title = "Brightness Swipe (Left)",
          subtitle = "Drag vertically on left half of video to adjust brightness",
          checked = settings.brightnessGestureEnabled,
          onCheckedChange = onBrightnessGestureChange,
        )
        SettingsSwitchRow(
          title = "Volume Swipe (Right)",
          subtitle = "Drag vertically on right half of video to adjust volume",
          checked = settings.volumeGestureEnabled,
          onCheckedChange = onVolumeGestureChange,
        )
        SettingsSwitchRow(
          title = "Horizontal Seek Scrubbing",
          subtitle = "Drag left or right anywhere on video to seek smoothly",
          checked = settings.seekGestureEnabled,
          onCheckedChange = onSeekGestureChange,
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text("Double-Tap Seek Step", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(5, 10, 15, 30).forEach { sec ->
            FilterChip(
              selected = settings.doubleTapSeekSeconds == sec,
              onClick = { onDoubleTapSeekChange(sec) },
              label = { Text("${sec}s") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                  selectedLabelColor = ElectricCyan,
                ),
            )
          }
        }
      }
    }

    item {
      SettingsCard(title = "Subtitles & Theme") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Subtitle Font Size", style = MaterialTheme.typography.titleSmall)
          Text(
            "${settings.subtitleFontSizeSp.toInt()} sp",
            style = MaterialTheme.typography.labelMedium,
            color = ElectricCyan,
          )
        }
        Slider(
          value = settings.subtitleFontSizeSp,
          onValueChange = onSubtitleFontSizeChange,
          valueRange = 14f..28f,
          colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
        )
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Color.Black.copy(alpha = 0.78f))
              .padding(vertical = 10.dp, horizontal = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Sample Subtitle Preview • Encodal Player",
            fontSize = settings.subtitleFontSizeSp.sp,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingsSwitchRow(
          title = "Dark Cinema Theme",
          subtitle = "Obsidian & Electric Cyan palette optimized for OLED screens",
          checked = settings.useDarkTheme,
          onCheckedChange = onDarkThemeChange,
        )
      }
    }
  }
}

@Composable
private fun SettingsCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(18.dp),
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = ElectricCyan,
      )
      content()
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
