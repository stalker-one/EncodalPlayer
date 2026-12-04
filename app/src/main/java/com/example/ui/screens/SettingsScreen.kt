package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicVideo
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ListViewMode
import com.example.player.PlayerSessionBridge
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
  onDecoderModeChange: (DecoderMode) -> Unit,
  onOpenFolderPicker: () -> Unit,
  onRescanFolders: () -> Unit,
  onUnlinkFolder: (String) -> Unit,
  onUpdateGithubRepo: (String) -> Unit,
  onCheckForUpdates: () -> Unit,
  section: SettingsSection,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  onSkipSilenceChange: (Boolean) -> Unit = {},
  onListViewModeChange: (ListViewMode) -> Unit = {},
  onShowLengthChange: (Boolean) -> Unit = {},
  onShowHiddenChange: (Boolean) -> Unit = {},
  onRecognizeNoMediaChange: (Boolean) -> Unit = {},
  onFieldsChange: (Boolean, Boolean, Boolean) -> Unit = { _, _, _ -> },
) {
  val context = LocalContext.current
  var repoInput by remember(settings.githubRepo) { mutableStateOf(settings.githubRepo) }

  Column(modifier = modifier.fillMaxSize()) {
  ScreenTopBar(title = section.title, onBack = onBack)
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.weight(1f).fillMaxWidth(),
  ) {
        if (section == SettingsSection.DECODER) {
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
          "Takes effect the next time playback starts.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    }
    if (section == SettingsSection.GENERAL) {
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

    }
    if (section == SettingsSection.LIST) {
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

    }
    if (section == SettingsSection.PLAYER) {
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

    }
    if (section == SettingsSection.PLAYER) {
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

    }
    if (section == SettingsSection.SUBTITLE) {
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

    if (section == SettingsSection.PLAYER) {
      item {
        SettingsCard(title = "Resume") {
          SettingsSwitchRow(
            title = "Resume Playback",
            subtitle = "Continue videos from last position",
            checked = settings.resumePlayback,
            onCheckedChange = onResumePlaybackChange,
          )
        }
      }
    }

    if (section == SettingsSection.LIST) {
      item {
        SettingsCard(title = "Folders view") {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ListViewMode.entries.forEach { mode ->
              FilterChip(
                selected = settings.listViewMode == mode,
                onClick = { onListViewModeChange(mode) },
                label = { Text(mode.label) },
              )
            }
          }
          SettingsSwitchRow(
            title = "Display length over thumbnail",
            subtitle = "Show the duration badge on video thumbnails",
            checked = settings.showLengthOnThumbnail,
            onCheckedChange = onShowLengthChange,
          )
          SettingsSwitchRow(
            title = "Show hidden files and folders",
            subtitle = "Include names that start with a dot",
            checked = settings.showHiddenFiles,
            onCheckedChange = onShowHiddenChange,
          )
          SettingsSwitchRow(
            title = "Recognize .nomedia",
            subtitle = "Saved for the scanner; Android's media index already skips .nomedia folders",
            checked = settings.recognizeNoMedia,
            onCheckedChange = onRecognizeNoMediaChange,
          )
          SettingsSwitchRow(
            title = "Show size",
            subtitle = "File size on each row",
            checked = settings.fieldShowSize,
            onCheckedChange = { onFieldsChange(it, settings.fieldShowResolution, settings.fieldShowNewTag) },
          )
          SettingsSwitchRow(
            title = "Show resolution",
            subtitle = "720p / 1080p / 4K tag on each row",
            checked = settings.fieldShowResolution,
            onCheckedChange = { onFieldsChange(settings.fieldShowSize, it, settings.fieldShowNewTag) },
          )
          SettingsSwitchRow(
            title = "Show NEW tag",
            subtitle = "Mark recently added videos",
            checked = settings.fieldShowNewTag,
            onCheckedChange = { onFieldsChange(settings.fieldShowSize, settings.fieldShowResolution, it) },
          )
        }
      }
    }

    if (section == SettingsSection.AUDIO) {
      item {
        SettingsCard(title = "Audio") {
          SettingsSwitchRow(
            title = "Background Audio Play",
            subtitle = "Keep playing audio when screen turns off",
            checked = settings.backgroundPlayEnabled,
            onCheckedChange = onBackgroundPlayChange,
          )
          SettingsSwitchRow(
            title = "Skip silence",
            subtitle = "Trim silent gaps in audio. Applies the next time playback starts.",
            checked = settings.skipSilence,
            onCheckedChange = onSkipSilenceChange,
          )
        }
      }
    }

    if (section == SettingsSection.DEVELOPMENT) {
      item {
        val decoder by PlayerSessionBridge.videoDecoderName.collectAsStateWithLifecycle()
        SettingsCard(title = "Playback engine") {
          InfoLine("Active video decoder", decoder)
          InfoLine("Decoder mode", settings.decoderMode.label)
          InfoLine("Device", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
          InfoLine("Android", "${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
          InfoLine("Build", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        }
      }
    }

    if (section == SettingsSection.APP_LANGUAGE) {
      item {
        SettingsCard(title = "App Language") {
          Text(
            "Encodal Player follows your system language. On Android 13 and newer you can pick a different language for this app only in system settings.",
            style = MaterialTheme.typography.bodyMedium,
          )
          if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            Button(
              onClick = {
                runCatching {
                  context.startActivity(
                    Intent(android.provider.Settings.ACTION_APP_LOCALE_SETTINGS)
                      .setData(Uri.parse("package:${context.packageName}"))
                  )
                }
              }
            ) {
              Text("Open app language settings")
            }
          }
        }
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

// ---------------------------------------------------------------------------------------------
// Settings home (the list of sections) and shared pieces
// ---------------------------------------------------------------------------------------------

enum class SettingsSection(val title: String, val icon: ImageVector) {
  LIST("List", Icons.AutoMirrored.Outlined.ViewList),
  PLAYER("Player", Icons.Outlined.Hexagon),
  DECODER("Decoder", Icons.Outlined.Memory),
  AUDIO("Audio", Icons.Outlined.MusicVideo),
  SUBTITLE("Subtitle", Icons.Outlined.Subtitles),
  GENERAL("General", Icons.Outlined.ErrorOutline),
  DEVELOPMENT("Development", Icons.Outlined.DeveloperMode),
  APP_LANGUAGE("App Language", Icons.Outlined.Translate),
}

@Composable
fun SettingsHomeScreen(
  onOpenSection: (SettingsSection) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize()) {
    ScreenTopBar(title = "Settings", onBack = onBack)
    SettingsSection.entries.forEach { section ->
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable { onOpenSection(section) }
            .padding(horizontal = 20.dp, vertical = 17.dp)
            .testTag("settings_section_${section.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Icon(section.icon, contentDescription = null, modifier = Modifier.size(26.dp))
        Text(section.title, style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}

/** Back arrow + title; used by every sub-page so each page has a top bar. */
@Composable
fun ScreenTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = if (onBack != null) 4.dp else 20.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (onBack != null) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
      }
      Spacer(modifier = Modifier.width(6.dp))
    }
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.weight(1f),
    )
    actions()
  }
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun InfoLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
  }
}
