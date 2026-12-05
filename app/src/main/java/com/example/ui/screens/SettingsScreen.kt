package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.AspectMode
import com.example.data.local.DecoderMode
import com.example.data.local.PlayerSettings
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintAccent
import com.example.ui.theme.ObsidianBg
import com.example.util.UpdateCheckResult
import java.util.Locale

@Composable
fun SettingsScreen(
  settings: PlayerSettings,
  updateState: UpdateCheckResult,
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
  onDecoderModeChange: (DecoderMode) -> Unit,
  onOpenTransfer: () -> Unit,
  onOpenFolderPicker: () -> Unit,
  onRescanFolders: () -> Unit,
  onUnlinkFolder: (String) -> Unit,
  onUpdateGithubRepo: (String) -> Unit,
  onCheckForUpdates: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var repoInput by remember(settings.githubRepo) { mutableStateOf(settings.githubRepo) }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize(),
  ) {
    item(contentType = "profile_header") {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(CobaltBlue, ElectricCyan)))
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Text("EP", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Encodal User", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("Pro Hardware Acceleration Active", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
          }
          Surface(
            color = Color.White.copy(alpha = 0.22f),
            shape = RoundedCornerShape(50),
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .clickable { onDarkThemeChange(!settings.useDarkTheme) }
                .testTag("theme_toggle_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                if (settings.useDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Text("Theme", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }

    item(contentType = "quick_actions") {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          QuickAction("File Share", Icons.Default.Share, MintAccent, onOpenTransfer)
          QuickAction("Link Folder", Icons.Default.CreateNewFolder, Color(0xFFA78BFA), onOpenFolderPicker)
          QuickAction("Rescan", Icons.Default.Sync, Color(0xFFFBBF24), onRescanFolders)
          QuickAction("Updates", Icons.Default.CloudDownload, ElectricCyan) {
            onUpdateGithubRepo(repoInput)
            onCheckForUpdates()
          }
        }
      }
    }

    item(contentType = "decoder_mode") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "DECODER ENGINE MODE",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Bold,
        )
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        ) {
          Row(modifier = Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DecoderMode.entries.forEach { mode ->
              val selected = settings.decoderMode == mode
              Surface(
                color = if (selected) ElectricCyan else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onDecoderModeChange(mode) }
                    .testTag("decoder_mode_${mode.name.lowercase()}"),
              ) {
                Box(modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp), contentAlignment = Alignment.Center) {
                  Text(
                    text = mode.label.replace(" (", "\n("),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                  )
                }
              }
            }
          }
        }
        Text(
          "Switches active hardware or SW+ (FFmpeg) decoder immediately during playback.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      SettingsCard(title = "Preferences") {
        SettingsSwitchRow(
          title = "Dark Mode Theme",
          subtitle = "AMOLED Pitch Black & Electric Blue",
          checked = settings.useDarkTheme,
          onCheckedChange = onDarkThemeChange,
        )
        SettingsSwitchRow(
          title = "Resume Playback",
          subtitle = "Continue videos from last position",
          checked = settings.resumePlayback,
          onCheckedChange = onResumePlaybackChange,
        )
        SettingsSwitchRow(
          title = "Background Audio Play",
          subtitle = "Keep playing audio when screen turns off",
          checked = settings.backgroundPlayEnabled,
          onCheckedChange = onBackgroundPlayChange,
        )
      }
    }

    item {
      SettingsCard(title = "App Updates (GitHub Releases)") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("Installed Version", style = MaterialTheme.typography.titleSmall)
            Text(
              "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.labelMedium,
              color = ElectricCyan,
            )
          }
          Button(
            onClick = {
              onUpdateGithubRepo(repoInput)
              onCheckForUpdates()
            },
            enabled = updateState !is UpdateCheckResult.Checking,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianBg,
              ),
            modifier = Modifier.testTag("check_updates_btn"),
          ) {
            if (updateState is UpdateCheckResult.Checking) {
              CircularProgressIndicator(
                color = ObsidianBg,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Checking...", fontWeight = FontWeight.Bold)
            } else {
              Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Check Update", fontWeight = FontWeight.Bold)
            }
          }
        }

        OutlinedTextField(
          value = repoInput,
          onValueChange = {
            repoInput = it
            onUpdateGithubRepo(it)
          },
          label = { Text("GitHub Repository (owner/repo)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("github_repo_input"),
        )

        when (updateState) {
          is UpdateCheckResult.UpToDate -> {
            Surface(
              color = MintAccent.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Default.CheckCircle, null, tint = MintAccent)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "You are on the latest release (${updateState.latestTag})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MintAccent,
                  )
                }
              }
            }
          }
          is UpdateCheckResult.UpdateAvailable -> {
            Surface(
              color = ElectricCyan.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  "Update Available: ${updateState.releaseTitle}",
                  style = MaterialTheme.typography.titleSmall,
                  color = ElectricCyan,
                )
                if (updateState.releaseNotes.isNotBlank()) {
                  Text(
                    updateState.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  val targetUrl = updateState.apkDownloadUrl ?: updateState.releaseUrl
                  Button(
                    onClick = {
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                      }
                    },
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = ObsidianBg,
                      ),
                    modifier = Modifier.testTag("download_release_btn"),
                  ) {
                    Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download APK", fontWeight = FontWeight.Bold)
                  }
                  OutlinedButton(
                    onClick = {
                      runCatching {
                        context.startActivity(
                          Intent(Intent.ACTION_VIEW, Uri.parse(updateState.releaseUrl))
                        )
                      }
                    },
                  ) {
                    Icon(Icons.Default.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Release Page")
                  }
                }
                Text(
                  text = "Tip: If upgrading from a very old build shows a package conflict, uninstall the old version once; all new builds share the same signing key.",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          is UpdateCheckResult.Error -> {
            Text(
              text = updateState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
          UpdateCheckResult.Idle,
          UpdateCheckResult.Checking -> {}
        }
      }
    }

    item {
      SettingsCard(title = "Device Video Folders") {
        Text(
          "Link your device folders (Movies, Downloads, DCIM) once via Android's folder picker to auto-display all video & audio files.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onOpenFolderPicker,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianBg,
              ),
            modifier = Modifier.testTag("settings_link_folder_btn"),
          ) {
            Icon(Icons.Default.CreateNewFolder, null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Link Folder", fontWeight = FontWeight.Bold)
          }
          if (settings.linkedFolderUris.isNotEmpty()) {
            OutlinedButton(
              onClick = onRescanFolders,
              modifier = Modifier.testTag("settings_rescan_btn"),
            ) {
              Icon(Icons.Default.Sync, null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Scan Now")
            }
          }
        }
        settings.linkedFolderUris.forEach { uriStr ->
          val label = Uri.parse(uriStr).lastPathSegment?.substringAfterLast(':') ?: uriStr
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              IconButton(onClick = { onUnlinkFolder(uriStr) }, modifier = Modifier.size(36.dp)) {
                Icon(
                  Icons.Default.DeleteOutline,
                  contentDescription = "Unlink folder",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }

    item {
      SettingsCard(title = "Playback") {
        SettingsSwitchRow(
          title = "Auto-Play Next in Queue",
          subtitle = "Automatically advance to the next video or track",
          checked = settings.autoPlayNext,
          onCheckedChange = onAutoPlayNextChange,
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text("Default Playback Speed", style = MaterialTheme.typography.titleSmall)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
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
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AspectMode.entries.forEach { mode ->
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
      SettingsCard(title = "Subtitles") {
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

@Composable
private fun QuickAction(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 2.dp),
  ) {
    Box(
      modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
  }
}
